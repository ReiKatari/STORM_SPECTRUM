package com.stormspectrum.emulator.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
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
import java.util.Locale
import java.util.zip.ZipInputStream

object RomRepository {
    const val AUTO_PLATFORM_BASE_PATH = "/storage/emulated/0/GAMES/PERSONAL COMPUTERS"

    val AUTO_PLATFORM_FOLDER_NAMES = listOf(
        "Sinclair ZX Spectrum",
        "Sinclair ZX Spectrum Next",
        "Sinclair ZX80",
        "Sinclair ZX81",
        "Sinclair QL",
        "MGT SAM Coupe",
        "Jupiter Ace",
    )

    val ROM_EXTENSIONS = setOf(
        "tap", "tzx", "pzx",
        "z80", "sna", "szx", "rzx",
        "dsk", "trd", "scl", "fdi", "mgt",
        "nex", "snx",
        "o", "80",
        "p", "81", "p81", "t81",
        "ace", "sad", "sbt", "mdv",
        "win", "flp", "img", "bas",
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

    fun getAutoPlatformDirs(): List<File> {
        val baseCandidates = listOfNotNull(
            File(AUTO_PLATFORM_BASE_PATH),
            runCatching { File(Environment.getExternalStorageDirectory(), "GAMES/PERSONAL COMPUTERS") }.getOrNull(),
        ).distinctBy { runCatching { it.canonicalPath }.getOrDefault(it.absolutePath) }

        val out = mutableListOf<File>()
        val seen = HashSet<String>()
        for (base in baseCandidates) {
            if (!base.isDirectory || !base.canRead()) continue
            for (folderName in AUTO_PLATFORM_FOLDER_NAMES) {
                val dir = File(base, folderName)
                if (dir.isDirectory && dir.canRead()) {
                    val key = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
                    if (seen.add(key)) {
                        out.add(dir)
                    }
                }
            }
        }
        return out
    }

    fun hasAutoPlatformRoms(): Boolean {
        return getAutoPlatformDirs().any { dir ->
            dir.walkTopDown().maxDepth(8).any { f ->
                f.isFile && f.extension.lowercase() in (ROM_EXTENSIONS + ARCHIVE_EXTENSIONS)
            }
        }
    }

    private fun resolvePrimaryExternalPath(treeUri: Uri): String? {
        if (treeUri.authority != "com.android.externalstorage.documents") return null
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return null
        if (!docId.startsWith("primary:", ignoreCase = true)) return null
        val rel = docId.substringAfter(':').trimStart('/')
        val base = Environment.getExternalStorageDirectory()?.absolutePath ?: "/storage/emulated/0"
        val resolved = if (rel.isEmpty()) File(base) else File(base, rel)
        return runCatching { resolved.canonicalPath }.getOrDefault(resolved.absolutePath)
    }

    private fun isCoveredByScannedRoots(dir: File, scannedRoots: Set<String>): Boolean {
        val canon = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
        return scannedRoots.any { root ->
            canon == root || canon.startsWith("$root${File.separator}")
        }
    }

    suspend fun scanFolders(context: Context, forceRescan: Boolean = false): List<RomEntry> = withContext(Dispatchers.IO) {
        val cachedRoms = SpectrumPrefs.getCachedRoms()
        val existingByUri = cachedRoms.associateBy { it.uriString }
        val result = mutableListOf<RomEntry>()
        val folders = SpectrumPrefs.getRomFolders()
        val unreachableFolders = RemovableStorageHelper.findUnreachableFolderPrefixes(context, folders)
        val scannedRoots = HashSet<String>()

        for (folderStr in folders) {
            val treeUri = runCatching { Uri.parse(folderStr) }.getOrNull() ?: continue
            if (treeUri.scheme == "file" || treeUri.scheme == null) {
                val dir = (treeUri.path ?: folderStr).let { File(it) }
                if (dir.isDirectory && dir.canRead()) {
                    val key = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
                    if (scannedRoots.add(key)) {
                        scanLocalDir(context, dir, existingByUri, result, depth = 0, forceRescan = forceRescan)
                    }
                }
                continue
            }
            val rootDoc = runCatching { DocumentFile.fromTreeUri(context, treeUri) }.getOrNull() ?: continue
            if (!runCatching { rootDoc.exists() && rootDoc.isDirectory }.getOrDefault(false)) continue
            resolvePrimaryExternalPath(treeUri)?.let { scannedRoots.add(it) }
            scanDocumentDir(context, rootDoc, existingByUri, result, depth = 0, forceRescan = forceRescan, folderPath = runCatching { rootDoc.name }.getOrNull() ?: "")
        }

        val fallbackDir = getDefaultFallbackRomsDir(context)
        if (fallbackDir.isDirectory && fallbackDir.canRead()) {
            val key = runCatching { fallbackDir.canonicalPath }.getOrDefault(fallbackDir.absolutePath)
            if (scannedRoots.add(key)) {
                scanLocalDir(context, fallbackDir, existingByUri, result, depth = 0, forceRescan = forceRescan)
            }
        }

        val appLocalRoms = File(context.getExternalFilesDir(null) ?: context.filesDir, "roms")
        if (appLocalRoms.isDirectory && appLocalRoms.canRead()) {
            val key = runCatching { appLocalRoms.canonicalPath }.getOrDefault(appLocalRoms.absolutePath)
            if (scannedRoots.add(key)) {
                scanLocalDir(context, appLocalRoms, existingByUri, result, depth = 0, forceRescan = forceRescan)
            }
        }

        for (platformDir in getAutoPlatformDirs()) {
            if (!isCoveredByScannedRoots(platformDir, scannedRoots)) {
                val key = runCatching { platformDir.canonicalPath }.getOrDefault(platformDir.absolutePath)
                if (scannedRoots.add(key)) {
                    scanLocalDir(context, platformDir, existingByUri, result, depth = 0, forceRescan = forceRescan)
                }
            }
        }

        if (unreachableFolders.isNotEmpty()) {
            for (prev in cachedRoms) {
                if (RemovableStorageHelper.isUriUnderUnreachableFolder(prev.uriString, unreachableFolders)) {
                    result.add(prev)
                }
            }
        }

        val dedupedByUri = result.distinctBy { it.uriString }
        val seenLogical = HashSet<String>()
        val deduped = dedupedByUri.filter { entry ->
            val key = if (entry.md5.isNotBlank()) {
                "md5:${entry.systemId}:${entry.fileName.lowercase(Locale.ROOT)}:${entry.md5}"
            } else {
                "name:${entry.systemId}:${entry.fileName.lowercase(Locale.ROOT)}:${entry.romSize}"
            }
            seenLogical.add(key)
        }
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
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return ?: return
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

    internal fun inferSystemFromPathHint(pathHint: String?): Int? {
        val l = pathHint?.lowercase()
            ?.replace('_', ' ')
            ?.replace('-', ' ')
            ?.replace('é', 'e')
            ?: return null
        return when {
            "spectrum next" in l || "zx next" in l -> NativeCore.SYS_ZX_SPECTRUM_NEXT
            "pentagon" in l -> NativeCore.SYS_ZX_SPECTRUM
            "scorpion" in l -> NativeCore.SYS_ZX_SPECTRUM
            "atm turbo" in l -> NativeCore.SYS_ZX_SPECTRUM
            "zx80" in l || "zx 80" in l -> NativeCore.SYS_ZX80
            "zx81" in l || "zx 81" in l -> NativeCore.SYS_ZX81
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

    private fun readBoundedStreamBytes(input: java.io.InputStream, maxBytes: Int = 8 * 1024 * 1024): ByteArray {
        val outBuf = java.io.ByteArrayOutputStream()
        val chunk = ByteArray(65536)
        var total = 0
        while (total < maxBytes) {
            val rd = input.read(chunk, 0, minOf(chunk.size, maxBytes - total))
            if (rd <= 0) break
            outBuf.write(chunk, 0, rd)
            total += rd
        }
        return outBuf.toByteArray()
    }

    suspend fun materializeRomToCache(context: Context, rom: RomEntry): File? = withContext(Dispatchers.IO) {
        if (rom.isCloudSgw) {
            return@withContext com.stormspectrum.emulator.sgw.SgwDirectPlayManager.findCachedPlayableFile(context, rom)
        }
        val uri = Uri.parse(rom.uriString)
        val ext = rom.fileName.substringAfterLast('.', "").lowercase()
        if (uri.scheme == "file" && ext != "zip" && ext != "7z") {
            val direct = uri.path?.let { File(it) }
            if (direct != null && direct.isFile && direct.canRead()) {
                return@withContext direct
            }
        }
        val cacheDir = File(context.cacheDir, "active_roms").apply { mkdirs() }
        if (ext != "zip" && ext != "7z") {
            val safeName = rom.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "game.tzx" }
            val outFile = File(cacheDir, safeName)
            return@withContext runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output -> input.copyTo(output, 65536) }
                } ?: return@runCatching null
                outFile
            }.getOrNull()
        }
        val pair = runCatching { extractRomBytes(context, uri, rom.fileName, ext) }.getOrNull() ?: return@withContext null
        val (bytes, innerName) = pair
        val safeName = innerName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val outFile = File(cacheDir, safeName)
        FileOutputStream(outFile).use { it.write(bytes) }
        outFile
    }

    suspend fun materializeRomBytes(context: Context, rom: RomEntry): Pair<ByteArray, String>? = withContext(Dispatchers.IO) {
        if (rom.isCloudSgw) {
            val f = com.stormspectrum.emulator.sgw.SgwDirectPlayManager.findCachedPlayableFile(context, rom) ?: return@withContext null
            return@withContext runCatching {
                java.io.FileInputStream(f).use { readBoundedStreamBytes(it) } to f.name
            }.getOrNull()
        }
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
                            return readBoundedStreamBytes(zis) to entry.name.substringAfterLast('/')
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

        val bytes = context.contentResolver.openInputStream(uri)?.use { readBoundedStreamBytes(it) } ?: return null
        if (bytes.isEmpty()) return null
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
