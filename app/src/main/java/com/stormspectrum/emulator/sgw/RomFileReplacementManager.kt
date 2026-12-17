package com.stormspectrum.emulator.sgw

import android.content.Context
import android.net.Uri
import android.util.Log
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

object RomFileReplacementManager {
    internal const val TAG = "RomFileReplacement"
    internal const val MIN_VALID_ROM_BYTES = 512L
    internal val romExtensions = RomRepository.ROM_EXTENSIONS

    suspend fun downloadNewRom(
        context: Context,
        entry: SgwGameEntry,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        isCancelled: () -> Boolean,
    ): SgwReplaceResult = withContext(Dispatchers.IO) {
        val targetDirDoc = resolveInstallDirectoryDoc(context)
            ?: return@withContext SgwReplaceResult(
                success = false,
                errorMessage = StormSpectrumApplication.appString(R.string.err_no_writable_rom_dir),
            )

        val workDir = File(context.cacheDir, "sgw_stage").apply { mkdirs() }
        val partFile = File(workDir, "entry_${entry.id}_${entry.translationReleaseId ?: 0}.part")
        var extractedTempFile: File? = null

        try {
            val outcome = SgwApiClient.downloadWithResume(entry, partFile, onProgress, isCancelled)
            if (!outcome.success) {
                return@withContext SgwReplaceResult(
                    success = false,
                    httpStatusCode = outcome.httpStatusCode,
                    errorMessage = if (outcome.httpStatusCode == 404) {
                        StormSpectrumApplication.appString(R.string.sgw_err_file_missing_on_server)
                    } else {
                        outcome.errorMessage ?: StormSpectrumApplication.appString(R.string.err_download_failed)
                    },
                )
            }

            if (isCancelled() || !currentCoroutineContext().isActive) {
                return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormSpectrumApplication.appString(R.string.err_cancelled),
                )
            }

            val (romPayload, cleanTargetName) = prepareRomPayload(partFile, outcome.suggestedFileName, entry)
            extractedTempFile = if (romPayload.absolutePath != partFile.absolutePath) romPayload else null
            verifyRomPayload(romPayload)

            val inspectedPayload = RomRepository.inspectUri(context, Uri.fromFile(romPayload), cleanTargetName)
                ?: return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormSpectrumApplication.appString(R.string.err_invalid_rom),
                )

            if (isCancelled() || !currentCoroutineContext().isActive) {
                return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormSpectrumApplication.appString(R.string.err_cancelled),
                )
            }

            deleteMatchingFilesIgnoreCase(context, targetDirDoc, cleanTargetName)

            val writtenDoc = writeVerifiedFileDirectly(context, targetDirDoc, romPayload, cleanTargetName)
                ?: return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormSpectrumApplication.appString(R.string.err_write_rom_failed),
                )

            val resolvedName = writtenDoc.name ?: cleanTargetName
            val pathHint = targetDirDoc.uri.path ?: targetDirDoc.name
            val inspected = (RomRepository.inspectUri(context, writtenDoc.uri, resolvedName, pathHint) ?: inspectedPayload).copy(
                uriString = writtenDoc.uri.toString(),
                fileName = resolvedName,
            )

            val updatedCached = SpectrumPrefs.getCachedRoms().toMutableList()
            val existingIdx = updatedCached.indexOfFirst { it.uriString == inspected.uriString }
            if (existingIdx >= 0) updatedCached[existingIdx] = inspected else updatedCached.add(inspected)
            SpectrumPrefs.saveCachedRoms(updatedCached.distinctBy { it.uriString })

            saveInstalledMetaForEntry(inspected, resolvedName, entry)

            partFile.delete()
            extractedTempFile?.delete()
            RomRepository.scanFolders(context, forceRescan = true)

            SgwReplaceResult(
                success = true,
                newRomUri = writtenDoc.uri,
                newFileName = resolvedName,
            )
        } catch (t: Throwable) {
            SgwReplaceResult(success = false, errorMessage = t.message ?: t::class.java.simpleName)
        } finally {
            extractedTempFile?.takeIf { it.exists() }?.delete()
        }
    }

    suspend fun downloadAndReplaceRom(
        context: Context,
        oldRom: RomEntry,
        entry: SgwGameEntry,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        isCancelled: () -> Boolean,
    ): SgwReplaceResult = withContext(Dispatchers.IO) {
        val oldUri = runCatching { Uri.parse(oldRom.uriString) }.getOrNull()
        val parentDirDoc = resolveParentDirectoryForRom(context, oldUri)
            ?: return@withContext SgwReplaceResult(
                success = false,
                errorMessage = StormSpectrumApplication.appString(R.string.err_rom_dir_readonly),
            )

        val workDir = File(context.cacheDir, "sgw_stage").apply { mkdirs() }
        val partFile = File(workDir, "replace_${entry.id}_${entry.translationReleaseId ?: 0}.part")
        var extractedTempFile: File? = null

        try {
            // 1. Download to cacheDir/sgw_stage/...part with Range resume
            val outcome = SgwApiClient.downloadWithResume(entry, partFile, onProgress, isCancelled)
            if (!outcome.success) {
                return@withContext SgwReplaceResult(
                    success = false,
                    httpStatusCode = outcome.httpStatusCode,
                    errorMessage = if (outcome.httpStatusCode == 404) {
                        StormSpectrumApplication.appString(R.string.sgw_err_file_missing_on_server)
                    } else {
                        outcome.errorMessage ?: StormSpectrumApplication.appString(R.string.err_download_failed)
                    },
                )
            }

            if (isCancelled() || !currentCoroutineContext().isActive) {
                return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormSpectrumApplication.appString(R.string.err_cancelled),
                )
            }

            // 2. Extract archive (ZIP/7z/RAR) into cache staging file with exact clean server/archive filename
            val (romPayload, cleanTargetName) = prepareRomPayload(partFile, outcome.suggestedFileName, entry)
            extractedTempFile = if (romPayload.absolutePath != partFile.absolutePath) romPayload else null

            // 3. Verify payload (>= 128 bytes, valid Spectrum/QL/SAM/Ace media, not HTML/JSON/archive)
            verifyRomPayload(romPayload)
            val inspectedPayload = RomRepository.inspectUri(context, Uri.fromFile(romPayload), cleanTargetName)
                ?: return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormSpectrumApplication.appString(R.string.err_invalid_replacement_rom),
                )

            if (isCancelled() || !currentCoroutineContext().isActive) {
                return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormSpectrumApplication.appString(R.string.err_cancelled),
                )
            }

            // 4. BEFORE deleting oldRom, migrate saves (.sav/.srm/.rtc), save states, cheats, covers, play stats
            val stagedRom = inspectedPayload.copy(
                fileName = cleanTargetName,
                isFavorite = oldRom.isFavorite,
                submodelOverride = oldRom.submodelOverride,
                softPatchUri = if (entry.hasTranslation) "" else oldRom.softPatchUri,
                lastPlayedEpochMs = oldRom.lastPlayedEpochMs,
                totalPlaySeconds = oldRom.totalPlaySeconds,
            )
            val (migratedSaves, migratedStates) = migrateRomData(context, oldRom, stagedRom, parentDirDoc)

            if (isCancelled() || !currentCoroutineContext().isActive) {
                return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormSpectrumApplication.appString(R.string.err_cancelled),
                )
            }

            // 5. Delete oldRom AND any pre-existing file matching cleanTargetName BEFORE calling createFile
            if (oldUri != null) {
                var oldDeleted = deleteDocumentSafely(context, oldUri)
                if (!oldDeleted) {
                    oldDeleted = deleteViaParentDirectFileFallback(parentDirDoc, oldRom.fileName)
                }
                if (!oldDeleted && oldRom.fileName.equals(cleanTargetName, ignoreCase = true)) {
                    Log.w(TAG, "Primary delete failed for ${oldRom.uriString}, retrying via deleteMatchingFilesIgnoreCase")
                    deleteMatchingFilesIgnoreCase(context, parentDirDoc, cleanTargetName)
                    oldDeleted = parentDirDoc.listFiles().none {
                        !it.isDirectory && it.name?.equals(cleanTargetName, ignoreCase = true) == true
                    }
                }
                if (!oldDeleted) {
                    Log.w(TAG, "Failed to delete old ROM before replacement (removing stale entry): ${oldRom.uriString}")
                    SpectrumPrefs.removeSgwInstalledMeta(oldRom.uriString)
                    val pruned = SpectrumPrefs.getCachedRoms().filterNot { it.uriString == oldRom.uriString }
                    SpectrumPrefs.saveCachedRoms(pruned)
                }
            }
            deleteMatchingFilesIgnoreCase(context, parentDirDoc, cleanTargetName)

            // 6. Write verified payload directly into cleanTargetName and verify length == payload.length()
            val finalDoc = writeVerifiedFileDirectly(context, parentDirDoc, romPayload, cleanTargetName)
                ?: return@withContext SgwReplaceResult(
                    success = false,
                    errorMessage = StormSpectrumApplication.appString(R.string.err_write_replacement_failed),
                )

            val resolvedNewName = finalDoc.name ?: cleanTargetName
            val parentPathHint = parentDirDoc.uri.path ?: parentDirDoc.name
            val finalRom = (RomRepository.inspectUri(context, finalDoc.uri, resolvedNewName, parentPathHint) ?: inspectedPayload).copy(
                fileName = resolvedNewName,
                uriString = finalDoc.uri.toString(),
                isFavorite = oldRom.isFavorite,
                submodelOverride = oldRom.submodelOverride,
                softPatchUri = if (entry.hasTranslation) "" else oldRom.softPatchUri,
                lastPlayedEpochMs = oldRom.lastPlayedEpochMs,
                totalPlaySeconds = oldRom.totalPlaySeconds,
            )
            if (RomRepository.getRomStorageKey(finalRom) != RomRepository.getRomStorageKey(stagedRom)) {
                migrateRomData(context, stagedRom, finalRom, parentDirDoc)
            }

            // 7. Migrate URI-keyed metadata, update SpectrumPrefs SgwInstalledMeta, remove oldUri, rescan
            val existingCached = SpectrumPrefs.getCachedRoms().toMutableList()
            existingCached.removeAll { it.uriString == oldRom.uriString }
            val existingNewIdx = existingCached.indexOfFirst { it.uriString == finalRom.uriString }
            if (existingNewIdx >= 0) {
                existingCached[existingNewIdx] = finalRom
            } else {
                existingCached.add(finalRom)
            }
            SpectrumPrefs.saveCachedRoms(existingCached.distinctBy { it.uriString })
            SpectrumPrefs.removeSgwInstalledMeta(oldRom.uriString)
            saveInstalledMetaForEntry(finalRom, resolvedNewName, entry)

            partFile.delete()
            extractedTempFile?.delete()
            RomRepository.scanFolders(context, forceRescan = true)

            SgwReplaceResult(
                success = true,
                newRomUri = finalDoc.uri,
                newFileName = resolvedNewName,
                migratedSavesCount = migratedSaves,
                migratedStatesCount = migratedStates,
            )
        } catch (t: Throwable) {
            SgwReplaceResult(success = false, errorMessage = t.message ?: t::class.java.simpleName)
        } finally {
            extractedTempFile?.takeIf { it.exists() }?.delete()
        }
    }

    private fun saveInstalledMetaForEntry(rom: RomEntry, fileName: String, entry: SgwGameEntry) {
        val baseVer = SgwVersionMatcher.stripVersionPrefix(entry.version)
        val transVer = entry.translationVersion
            ?.let(SgwVersionMatcher::stripVersionPrefix)
            ?.takeIf { it.isNotBlank() }
        val crcHex = if (rom.crc32 != 0L) {
            rom.crc32.toString(16).lowercase(Locale.ROOT).padStart(8, '0')
        } else {
            entry.crc?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() }
        }
        val isTranslated = SgwVersionMatcher.isTranslatedCatalogEntry(entry)
        SpectrumPrefs.saveSgwInstalledMeta(
            SgwInstalledMeta(
                uriString = rom.uriString,
                gameId = entry.id,
                releaseId = entry.translationReleaseId ?: 0,
                platform = entry.platform,
                version = baseVer,
                translationVersion = transVer,
                internalBuild = 0,
                md5 = rom.md5.ifBlank { entry.md5.orEmpty() }.takeIf { it.isNotBlank() },
                crc32 = crcHex,
                isRussian = isTranslated,
                isTranslated = isTranslated,
                isStormTeam = entry.isStormTeam,
                translatorTeam = entry.translatorTeam?.takeIf { it.isNotBlank() },
                fileName = fileName,
                regions = entry.regions,
                installedAtEpochMs = System.currentTimeMillis(),
            )
        )
    }
}
