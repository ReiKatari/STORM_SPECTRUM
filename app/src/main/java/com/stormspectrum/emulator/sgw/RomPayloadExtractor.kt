package com.stormspectrum.emulator.sgw

import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipInputStream

internal fun prepareRomPayload(partFile: File, suggestedName: String?, entry: SgwGameEntry): Pair<File, String> {
    val isZip = isZipFile(partFile) || (suggestedName?.endsWith(".zip", ignoreCase = true) == true)
    if (isZip) {
        ZipInputStream(FileInputStream(partFile).buffered()).use { zis ->
            var zipEntry = zis.nextEntry
            while (zipEntry != null) {
                if (!zipEntry.isDirectory) {
                    val cleanName = sanitizeArchiveRomEntryName(zipEntry.name.orEmpty())
                    if (cleanName != null) {
                        val ext = cleanName.substringAfterLast('.').lowercase(Locale.ROOT)
                        val outTemp = File(partFile.parentFile, "extracted_${entry.id}_${entry.translationReleaseId ?: 0}.$ext")
                        FileOutputStream(outTemp, false).use { out ->
                            zis.copyTo(out)
                            out.flush()
                        }
                        if (outTemp.length() > 0L) {
                            return outTemp to cleanName
                        }
                    }
                }
                zipEntry = zis.nextEntry
            }
        }
        throw IllegalStateException(StormSpectrumApplication.appString(R.string.err_zip_no_rom))
    }

    val is7z = isSevenZFile(partFile) || (suggestedName?.endsWith(".7z", ignoreCase = true) == true)
    if (is7z) {
        SevenZFile.builder().setFile(partFile).get().use { sevenZ ->
            var sevenZEntry = sevenZ.nextEntry
            while (sevenZEntry != null) {
                if (!sevenZEntry.isDirectory) {
                    val cleanName = sanitizeArchiveRomEntryName(sevenZEntry.name.orEmpty())
                    if (cleanName != null) {
                        val ext = cleanName.substringAfterLast('.').lowercase(Locale.ROOT)
                        val outTemp = File(partFile.parentFile, "extracted_${entry.id}_${entry.translationReleaseId ?: 0}.$ext")
                        sevenZ.getInputStream(sevenZEntry).use { input ->
                            FileOutputStream(outTemp, false).use { out ->
                                input.copyTo(out)
                                out.flush()
                            }
                        }
                        if (outTemp.length() > 0L) {
                            return outTemp to cleanName
                        }
                    }
                }
                sevenZEntry = sevenZ.nextEntry
            }
        }
        throw IllegalStateException(StormSpectrumApplication.appString(R.string.err_7z_no_rom))
    }

    val isRar = isRarFile(partFile) || (suggestedName?.endsWith(".rar", ignoreCase = true) == true)
    if (isRar) {
        extractRarPayloadIfSupported(partFile, entry)?.let { return it }
        throw IllegalStateException(StormSpectrumApplication.appString(R.string.err_rar_unsupported))
    }

    val defaultExt = defaultExtFor(entry.platform)
    val rawCandidate = suggestedName?.trim()?.takeIf { it.isNotBlank() }
        ?: entry.fileName?.trim()?.takeIf { it.isNotBlank() }
        ?: "${entry.title}.$defaultExt"
    val cleanTargetName = normalizeRomFilename(rawCandidate, defaultExt)
    return partFile to cleanTargetName
}

private fun extractRarPayloadIfSupported(partFile: File, entry: SgwGameEntry): Pair<File, String>? {
    return runCatching {
        val archiveClass = Class.forName("com.github.junrar.Archive")
        val archive = archiveClass.getConstructor(File::class.java).newInstance(partFile)
        try {
            val nextMethod = archiveClass.getMethod("nextFileHeader")
            val extractMethod = archiveClass.getMethod(
                "extractFile",
                Class.forName("com.github.junrar.rarfile.FileHeader"),
                java.io.OutputStream::class.java,
            )
            while (true) {
                val header = nextMethod.invoke(archive) ?: break
                val isDir = header.javaClass.getMethod("isDirectory").invoke(header) as? Boolean ?: false
                if (isDir) continue
                val rawName = (header.javaClass.getMethod("getFileName").invoke(header) as? String).orEmpty()
                val cleanName = sanitizeArchiveRomEntryName(rawName) ?: continue
                val ext = cleanName.substringAfterLast('.').lowercase(Locale.ROOT)
                val outTemp = File(partFile.parentFile, "extracted_${entry.id}_${entry.translationReleaseId ?: 0}.$ext")
                FileOutputStream(outTemp, false).use { out ->
                    extractMethod.invoke(archive, header, out)
                    out.flush()
                }
                if (outTemp.length() > 0L) {
                    return@runCatching outTemp to cleanName
                }
            }
            null
        } finally {
            runCatching { archiveClass.getMethod("close").invoke(archive) }
        }
    }.getOrNull()
}

private fun defaultExtFor(platform: SgwPlatform): String = when (platform) {
    SgwPlatform.ZX_SPECTRUM_NEXT -> "nex"
    SgwPlatform.ZX80 -> "o"
    SgwPlatform.ZX81 -> "p"
    SgwPlatform.SINCLAIR_QL -> "mdv"
    SgwPlatform.SAM_COUPE -> "mgt"
    SgwPlatform.JUPITER_ACE -> "ace"
    else -> "tap"
}

private fun sanitizeArchiveRomEntryName(rawEntryName: String): String? {
    val normalized = rawEntryName.replace('\\', '/')
    val segments = normalized.split('/').filter { it.isNotBlank() }
    if (segments.isEmpty() || segments.any { it == ".." || it == "." }) {
        return null
    }
    val base = segments.last().replace(Regex("""[\\/:*?"<>|]"""), "_").trim()
    if (base.isBlank()) return null
    val ext = base.substringAfterLast('.', "").lowercase(Locale.ROOT)
    return if (ext in RomFileReplacementManager.romExtensions) base else null
}

internal fun verifyRomPayload(payload: File) {
    if (!payload.isFile || payload.length() < RomFileReplacementManager.MIN_VALID_ROM_BYTES) {
        throw IllegalStateException(
            StormSpectrumApplication.appString(R.string.err_rom_too_small_fmt, RomFileReplacementManager.MIN_VALID_ROM_BYTES)
        )
    }
    if (isZipFile(payload) || isSevenZFile(payload) || isRarFile(payload)) {
        throw IllegalStateException(StormSpectrumApplication.appString(R.string.err_rom_still_archive))
    }
    val head = ByteArray(128)
    val read = FileInputStream(payload).use { it.read(head) }
    if (read > 0) {
        val headText = String(head, 0, read, Charsets.UTF_8).trimStart().lowercase(Locale.ROOT)
        if (
            headText.startsWith("<html") ||
            headText.startsWith("<!doc") ||
            headText.startsWith("<?xml") ||
            headText.startsWith("<head") ||
            headText.startsWith("<body") ||
            headText.startsWith("<script") ||
            headText.startsWith("{\"") ||
            headText.startsWith("[{")
        ) {
            throw IllegalStateException(StormSpectrumApplication.appString(R.string.err_html_instead_of_rom))
        }
    }
}

private fun isZipFile(file: File): Boolean {
    if (!file.isFile || file.length() < 4L) return false
    return runCatching {
        FileInputStream(file).use { fis ->
            val sig = ByteArray(4)
            fis.read(sig) == 4 && sig[0] == 0x50.toByte() && sig[1] == 0x4B.toByte()
        }
    }.getOrDefault(false)
}

private fun isSevenZFile(file: File): Boolean {
    if (!file.isFile || file.length() < 6L) return false
    return runCatching {
        FileInputStream(file).use { fis ->
            val sig = ByteArray(6)
            fis.read(sig) == 6 &&
                sig[0] == 0x37.toByte() &&
                sig[1] == 0x7A.toByte() &&
                sig[2] == 0xBC.toByte() &&
                sig[3] == 0xAF.toByte() &&
                sig[4] == 0x27.toByte() &&
                sig[5] == 0x1C.toByte()
        }
    }.getOrDefault(false)
}

private fun isRarFile(file: File): Boolean {
    if (!file.isFile || file.length() < 6L) return false
    return runCatching {
        FileInputStream(file).use { fis ->
            val sig = ByteArray(6)
            fis.read(sig) == 6 &&
                sig[0] == 0x52.toByte() &&
                sig[1] == 0x61.toByte() &&
                sig[2] == 0x72.toByte() &&
                sig[3] == 0x21.toByte() &&
                sig[4] == 0x1A.toByte() &&
                sig[5] == 0x07.toByte()
        }
    }.getOrDefault(false)
}

private fun normalizeRomFilename(rawName: String, fallbackExt: String): String {
    val clean = rawName
        .substringAfterLast('/')
        .substringAfterLast('\\')
        .replace("..", "_")
        .replace(Regex("""[\\/:*?"<>|]"""), "_")
        .trim()
    val ext = clean.substringAfterLast('.', "").lowercase(Locale.ROOT)
    val base = clean.substringBeforeLast('.').trim()
    return if (ext in RomFileReplacementManager.romExtensions && base.isNotBlank()) clean else "${base.ifBlank { "game" }}.$fallbackExt"
}
