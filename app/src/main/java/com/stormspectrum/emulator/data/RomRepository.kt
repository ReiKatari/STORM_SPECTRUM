package com.stormspectrum.emulator.data

import android.content.Context
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.documentfile.provider.DocumentFile
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import com.stormspectrum.emulator.model.RomEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import ru.stormgames.spectrum.NativeCore
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

object RomRepository {
    val ROM_EXTENSIONS = setOf(
        "tap", "tzx", "pzx",
        "z80", "sna", "szx", "rzx",
        "dsk", "trd", "scl", "fdi", "mgt",
        "nex", "snx",
        "o", "80",
        "p", "81", "p81", "t81",
        "ace", "sad", "sbt", "mdv",
        "win", "flp",
        "rom", "bin",
    )
    val ARCHIVE_EXTENSIONS = setOf("zip", "7z")

    fun getDefaultFallbackRomsDir(context: Context): File =
        StormSpectrumStorage.getRomsDir(context)

    fun hasLocalFallbackRoms(context: Context): Boolean {
        val dir = getDefaultFallbackRomsDir(context)
        if (!dir.isDirectory) return false
        return dir.listFiles()?.any { f ->
            f.isFile && f.extension.lowercase() in (ROM_EXTENSIONS + ARCHIVE_EXTENSIONS)
        } == true
    }

    suspend fun scanFolders(context: Context, forceRescan: Boolean = false): List<RomEntry> = withContext(Dispatchers.IO) {
        val existingByUri = SpectrumPrefs.getCachedRoms().associateBy { it.uriString }
        val result = mutableListOf<RomEntry>()
        val folders = SpectrumPrefs.getRomFolders()

        for (folderStr in folders) {
            val treeUri = runCatching { Uri.parse(folderStr) }.getOrNull() ?: continue
            if (treeUri.scheme == "file") {
                val dir = treeUri.path?.let { File(it) } ?: continue
                if (dir.isDirectory) scanLocalDir(context, dir, existingByUri, result, depth = 0, forceRescan = forceRescan)
                continue
            }
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: continue
            if (!rootDoc.exists() || !rootDoc.isDirectory) continue
            scanDocumentDir(context, rootDoc, existingByUri, result, depth = 0, forceRescan = forceRescan, folderPath = rootDoc.name ?: "")
        }

        val fallbackDir = getDefaultFallbackRomsDir(context)
        if (fallbackDir.isDirectory) {
            scanLocalDir(context, fallbackDir, existingByUri, result, depth = 0, forceRescan = forceRescan)
        }

        val appLocalRoms = File(context.getExternalFilesDir(null) ?: context.filesDir, "roms")
        if (appLocalRoms.isDirectory && appLocalRoms.canonicalPath != fallbackDir.canonicalPath) {
            scanLocalDir(context, appLocalRoms, existingByUri, result, depth = 0, forceRescan = forceRescan)
        }

        val deduped = result.distinctBy { it.uriString }
        SpectrumPrefs.saveCachedRoms(deduped)
        deduped
    }

    private fun scanLocalDir(
        context: Context,
        dir: File,
        existingByUri: Map<String, RomEntry>,
        out: MutableList<RomEntry>,
        depth: Int,
        forceRescan: Boolean,
    ) {
        if (depth > 8) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.isDirectory) {
                scanLocalDir(context, child, existingByUri, out, depth + 1, forceRescan)
                continue
            }
            val name = child.name
            val ext = name.substringAfterLast('.', "").lowercase()
            if (ext !in ROM_EXTENSIONS && ext !in ARCHIVE_EXTENSIONS) continue
            val uri = Uri.fromFile(child)
            val uriStr = uri.toString()
            val isArchive = ext in ARCHIVE_EXTENSIONS
            val childSize = child.length()
            val prev = existingByUri[uriStr]
            if (!forceRescan && prev != null && prev.md5.isNotBlank() && (isArchive || childSize <= 0L || prev.romSize == childSize)) {
                out.add(prev)
                continue
            }
            val inspected = inspectUri(context, uri, name, dir.absolutePath)?.let { fresh ->
                if (prev != null) {
                    fresh.copy(
                        isFavorite = prev.isFavorite,
                        submodelOverride = prev.submodelOverride,
                        softPatchUri = prev.softPatchUri,
                        customName = prev.customName,
                        lastPlayedEpochMs = prev.lastPlayedEpochMs,
                        totalPlaySeconds = prev.totalPlaySeconds,
                    )
                } else {
                    fresh
                }
            }
            if (inspected != null) {
                out.add(inspected)
            }
        }
    }

    private fun scanDocumentDir(
        context: Context,
        dir: DocumentFile,
        existingByUri: Map<String, RomEntry>,
        out: MutableList<RomEntry>,
        depth: Int,
        forceRescan: Boolean,
        folderPath: String = "",
    ) {
        if (depth > 8) return
        val children = dir.listFiles()
        for (child in children) {
            if (child.isDirectory) {
                val subPath = if (folderPath.isBlank()) (child.name ?: "") else "$folderPath/${child.name ?: ""}"
                scanDocumentDir(context, child, existingByUri, out, depth + 1, forceRescan, subPath)
                continue
            }
            val name = child.name ?: continue
            val ext = name.substringAfterLast('.', "").lowercase()
            if (ext !in ROM_EXTENSIONS && ext !in ARCHIVE_EXTENSIONS) continue

            val uriStr = child.uri.toString()
            val isArchive = ext in ARCHIVE_EXTENSIONS
            val childSize = child.length()
            val prev = existingByUri[uriStr]
            if (!forceRescan && prev != null && prev.md5.isNotBlank() && (isArchive || childSize <= 0L || prev.romSize == childSize)) {
                out.add(prev)
                continue
            }

            val inspected = inspectUri(context, child.uri, name, folderPath)?.let { fresh ->
                if (prev != null) {
                    fresh.copy(
                        isFavorite = prev.isFavorite,
                        submodelOverride = prev.submodelOverride,
                        softPatchUri = prev.softPatchUri,
                        customName = prev.customName,
                        lastPlayedEpochMs = prev.lastPlayedEpochMs,
                        totalPlaySeconds = prev.totalPlaySeconds,
                    )
                } else {
                    fresh
                }
            }
            if (inspected != null) {
                out.add(inspected)
            }
        }
    }

    private fun inferSystemFromPathHint(pathHint: String?): Int? {
        val l = pathHint?.lowercase()?.replace('_', ' ') ?: return null
        return when {
            "spectrum next" in l || "zx next" in l -> NativeCore.SYS_ZX_SPECTRUM_NEXT
            "pentagon" in l -> NativeCore.SYS_PENTAGON
            "scorpion" in l -> NativeCore.SYS_SCORPION
            "atm turbo" in l || "atm-turbo" in l -> NativeCore.SYS_ATM_TURBO
            "zx80" in l || "zx-80" in l -> NativeCore.SYS_ZX80
            "zx81" in l || "zx-81" in l -> NativeCore.SYS_ZX81
            "sinclair ql" in l -> NativeCore.SYS_SINCLAIR_QL
            "sam coupe" in l -> NativeCore.SYS_SAM_COUPE
            "jupiter ace" in l -> NativeCore.SYS_JUPITER_ACE
            "zx spectrum" in l -> NativeCore.SYS_ZX_SPECTRUM
            else -> null
        }
    }

    fun inspectUri(context: Context, uri: Uri, fileNameHint: String? = null, pathHint: String? = null): RomEntry? {
        val name = fileNameHint ?: resolveFileName(context, uri)
        val ext = name.substringAfterLast('.', "").lowercase()
        val romBytesPair = runCatching { extractRomBytes(context, uri, name, ext) }.getOrNull() ?: return null
        val (bytes, innerName) = romBytesPair
        if (bytes.isEmpty()) return null
        val innerExt = innerName.substringAfterLast('.', "").lowercase()
        val folderSys = inferSystemFromPathHint(pathHint)
        val sysId = folderSys ?: NativeCore.detectSystemFromMedia(
            extLower = innerExt,
            bytes = bytes,
            defaultSystem = SpectrumPrefs.coreConfigState.value.activeSystem,
        )
        val md5 = NativeCore.computeMd5Hex(bytes)
        val crc32 = NativeCore.computeCrc32(bytes)

        return RomEntry(
            uriString = uri.toString(),
            fileName = name,
            internalTitle = innerName.substringBeforeLast('.').ifBlank { name.substringBeforeLast('.') },
            systemId = sysId,
            region = detectRegionFallback(name),
            crc32 = crc32,
            md5 = md5,
            romSize = bytes.size.toLong(),
        )
    }

    fun resolveFileName(context: Context, uri: Uri): String {
        DocumentFile.fromSingleUri(context, uri)?.name?.let { return it }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "game.tap"
    }

    suspend fun materializeRomToCache(context: Context, rom: RomEntry): File? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(rom.uriString)
        val ext = rom.fileName.substringAfterLast('.', "").lowercase()
        val pair = runCatching { extractRomBytes(context, uri, rom.fileName, ext) }.getOrNull() ?: return@withContext null
        val (bytes, innerName) = pair
        val cacheDir = File(context.cacheDir, "active_roms").apply { mkdirs() }
        val safeName = innerName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val outFile = File(cacheDir, safeName)
        FileOutputStream(outFile).use { it.write(bytes) }
        outFile
    }

    suspend fun materializeRomBytes(context: Context, rom: RomEntry): Pair<ByteArray, String>? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(rom.uriString)
        val ext = rom.fileName.substringAfterLast('.', "").lowercase()
        runCatching { extractRomBytes(context, uri, rom.fileName, ext) }.getOrNull()
    }

    suspend fun materializeUriToCache(context: Context, uri: Uri, prefix: String): File? = withContext(Dispatchers.IO) {
        val name = resolveFileName(context, uri).replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dir = File(context.cacheDir, prefix).apply { mkdirs() }
        val outFile = File(dir, name)
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            } ?: return@withContext null
            outFile
        }.getOrNull()
    }

    private fun extractRomBytes(context: Context, uri: Uri, name: String, ext: String): Pair<ByteArray, String>? {
        if (ext == "zip") {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ZipInputStream(stream).use { zis ->
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        if (entry.isDirectory) continue
                        val eExt = entry.name.substringAfterLast('.', "").lowercase()
                        if (eExt in ROM_EXTENSIONS) {
                            return zis.readBytes() to entry.name.substringAfterLast('/')
                        }
                    }
                }
            }
            return null
        }

        if (ext == "7z") {
            val tmpArchive = File.createTempFile("storm_spectrum_", ".7z", context.cacheDir)
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(tmpArchive).use { output -> input.copyTo(output) }
                } ?: return null
                SevenZFile.builder().setFile(tmpArchive).get().use { sz ->
                    while (true) {
                        val entry = sz.nextEntry ?: break
                        if (entry.isDirectory) continue
                        val eExt = entry.name.substringAfterLast('.', "").lowercase()
                        if (eExt in ROM_EXTENSIONS) {
                            val bytes = ByteArray(entry.size.toInt())
                            var offset = 0
                            while (offset < bytes.size) {
                                val rd = sz.read(bytes, offset, bytes.size - offset)
                                if (rd <= 0) break
                                offset += rd
                            }
                            return bytes to entry.name.substringAfterLast('/')
                        }
                    }
                }
            } finally {
                tmpArchive.delete()
            }
            return null
        }

        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        return bytes to name
    }

    fun getRomStorageKey(rom: RomEntry): String {
        val seed = if (rom.md5.isNotBlank()) rom.md5 else rom.uriString
        val md = MessageDigest.getInstance("SHA-1").digest(seed.toByteArray())
        return md.take(12).joinToString("") { "%02x".format(it) }
    }

    fun getSaveDir(context: Context): File =
        StormSpectrumStorage.getSavesDir(context)

    fun getStateDir(context: Context): File =
        StormSpectrumStorage.getSavestatesDir(context)

    fun getScreenshotDir(context: Context): File =
        StormSpectrumStorage.getScreenshotsDir(context)

    fun getSramFile(context: Context, rom: RomEntry): File =
        File(getSaveDir(context), "${getRomStorageKey(rom)}.sav")

    fun getStateFile(context: Context, rom: RomEntry, slot: Int): File =
        File(getStateDir(context), "${getRomStorageKey(rom)}_slot$slot.ss")

    fun getStateThumbFile(context: Context, rom: RomEntry, slot: Int): File =
        File(getStateDir(context), "${getRomStorageKey(rom)}_slot$slot.png")

    fun updateRomInCache(uriString: String, transform: (RomEntry) -> RomEntry): List<RomEntry> {
        val current = SpectrumPrefs.getCachedRoms()
        val updated = current.map { entry ->
            if (entry.uriString == uriString) transform(entry) else entry
        }
        SpectrumPrefs.saveCachedRoms(updated)
        return updated
    }

    @StringRes
    fun regionRes(rawRegion: String): Int? = when (rawRegion.trim().lowercase()) {
        "usa", "us", "u" -> R.string.region_usa
        "europe", "eur", "eu", "e", "uk", "gb" -> R.string.region_europe
        "japan", "jpn", "jp", "j" -> R.string.region_japan
        "russia", "rus", "ru" -> R.string.region_russia
        "world", "ww", "w", "wld" -> R.string.region_world
        else -> null
    }

    fun canonicalRegionCode(rawRegion: String): String = when (rawRegion.trim().lowercase()) {
        "usa", "us", "u" -> "USA"
        "europe", "eur", "eu", "e", "uk", "gb" -> "EUR"
        "japan", "jpn", "jp", "j" -> "JPN"
        "russia", "rus", "ru" -> "RUS"
        "australia", "aus", "au" -> "AUS"
        "korea", "kor", "kr" -> "KOR"
        "china", "chn", "cn" -> "CHN"
        "germany", "ger", "de" -> "GER"
        "france", "fra", "fr" -> "FRA"
        "italy", "ita", "it" -> "ITA"
        "spain", "spa", "es" -> "SPA"
        "taiwan", "twn", "tw" -> "TWN"
        "world", "ww", "w", "wld" -> "WW"
        else -> rawRegion.trim().uppercase().ifBlank { "WW" }
    }

    fun localizeRegion(rawRegion: String): String {
        val resId = regionRes(rawRegion)
        return if (resId != null) StormSpectrumApplication.appString(resId) else canonicalRegionCode(rawRegion)
    }

    @Composable
    fun localizedRegion(rawRegion: String): String {
        val resId = regionRes(rawRegion)
        return if (resId != null) stringResource(resId) else canonicalRegionCode(rawRegion)
    }

    private fun detectRegionFallback(fileName: String): String {
        val u = fileName.uppercase()
        return when {
            "(USA" in u || "(U)" in u || "[U]" in u || "[US]" in u -> "USA"
            "(EUR" in u || "(E)" in u || "(UK)" in u || "[E]" in u || "[EU]" in u -> "EUR"
            "(JPN" in u || "(JAPAN" in u || "(J)" in u || "[J]" in u || "[JP]" in u -> "JPN"
            "(RUS" in u || "(RUSSIA" in u || "[RU]" in u || "[RUS]" in u -> "RUS"
            else -> "WW"
        }
    }
}
