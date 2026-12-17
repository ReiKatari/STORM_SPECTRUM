package com.stormspectrum.emulator.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.sgw.deleteDocumentSafely
import java.io.File
import java.util.Locale

sealed class RomDeleteResult {
    data class Deleted(val deletedCompanions: Int = 0) : RomDeleteResult()
    data object PermissionDenied : RomDeleteResult()
    data class Failed(val reason: String) : RomDeleteResult()
}

object RomDeletionHelper {

    fun deleteLocalRom(context: Context, rom: RomEntry): RomDeleteResult {
        if (rom.isCloudSgw) {
            return RomDeleteResult.Failed("Cloud SGW entry cannot be deleted")
        }
        val uri = runCatching { Uri.parse(rom.uriString) }.getOrNull()
            ?: return RomDeleteResult.Failed("Invalid ROM URI")

        var companionCount = 0
        val deletedMain = if (uri.scheme == "file" || uri.scheme == null) {
            val file = uri.path?.let(::File) ?: File(rom.uriString)
            val ext = file.extension.lowercase(Locale.ROOT)
            val companions = if (ext == "m3u" || ext == "cue") collectSafeLocalCompanions(file) else emptyList()
            val mainOk = !file.exists() || file.delete()
            if (!mainOk) {
                return RomDeleteResult.Failed("Unable to delete ${file.name}")
            }
            for (comp in companions) {
                if (comp.isFile && runCatching { comp.delete() }.getOrDefault(false)) {
                    companionCount++
                }
            }
            true
        } else {
            val safDeleted = deleteDocumentSafely(context, uri)
            if (!safDeleted) {
                val hasWrite = hasPersistedWritePermission(context, uri)
                return if (!hasWrite) {
                    RomDeleteResult.PermissionDenied
                } else {
                    RomDeleteResult.Failed("Unable to delete ${rom.fileName}")
                }
            }
            true
        }

        if (!deletedMain) {
            return RomDeleteResult.Failed("Unable to delete ${rom.fileName}")
        }

        cleanupLibraryAndCaches(context, rom)
        return RomDeleteResult.Deleted(companionCount)
    }

    internal fun collectSafeLocalCompanions(descriptorFile: File): List<File> {
        val parent = descriptorFile.parentFile ?: return emptyList()
        val ext = descriptorFile.extension.lowercase(Locale.ROOT)
        val ownRefs = parseDescriptorRefs(ext, runCatching { descriptorFile.readLines(Charsets.UTF_8) }.getOrDefault(emptyList()))
        if (ownRefs.isEmpty()) return emptyList()

        val otherRefsLower = HashSet<String>()
        parent.listFiles()?.forEach { sibling ->
            if (!sibling.isFile || sibling.absolutePath.equals(descriptorFile.absolutePath, ignoreCase = true)) return@forEach
            val sExt = sibling.extension.lowercase(Locale.ROOT)
            if (sExt == "m3u" || sExt == "cue") {
                val sLines = runCatching { sibling.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
                parseDescriptorRefs(sExt, sLines).forEach { rel ->
                    otherRefsLower += rel.lowercase(Locale.ROOT)
                    otherRefsLower += rel.substringAfterLast('/').lowercase(Locale.ROOT)
                }
            }
        }

        val toDelete = ArrayList<File>()
        val parentCanon = runCatching { parent.canonicalPath }.getOrDefault(parent.absolutePath)
        for (rel in ownRefs) {
            val lowerRel = rel.lowercase(Locale.ROOT)
            val lowerLeaf = rel.substringAfterLast('/').lowercase(Locale.ROOT)
            if (lowerRel in otherRefsLower || lowerLeaf in otherRefsLower) continue
            val target = File(parent, rel)
            val targetCanon = runCatching { target.canonicalPath }.getOrDefault(target.absolutePath)
            if (targetCanon.startsWith(parentCanon, ignoreCase = true) && target.isFile) {
                toDelete += target
            }
        }
        return toDelete
    }

    private fun parseDescriptorRefs(ext: String, lines: List<String>): List<String> {
        val out = ArrayList<String>()
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            if (ext == "cue") {
                if (line.startsWith("FILE ", ignoreCase = true)) {
                    val fq = line.indexOf('"')
                    val lq = line.lastIndexOf('"')
                    val ref = if (fq >= 0 && lq > fq) line.substring(fq + 1, lq) else line.split(Regex("\\s+")).getOrNull(1)
                    if (!ref.isNullOrBlank()) out += ref.replace('\\', '/')
                }
            } else {
                out += line.replace('\\', '/')
            }
        }
        return out.distinct()
    }

    private fun hasPersistedWritePermission(context: Context, uri: Uri): Boolean {
        val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
        val persisted = runCatching { context.contentResolver.persistedUriPermissions }.getOrDefault(emptyList())
        return persisted.any { perm ->
            if (!perm.isWritePermission) return@any false
            if (perm.uri == uri) return@any true
            val treeId = runCatching { DocumentsContract.getTreeDocumentId(perm.uri) }.getOrNull()
            if (treeId != null && docId != null) {
                val prefix = if (treeId.endsWith(':')) treeId else "$treeId/"
                docId == treeId || docId.startsWith(prefix, ignoreCase = true)
            } else {
                false
            }
        }
    }

    internal fun cleanupLibraryAndCaches(context: Context, rom: RomEntry) {
        val updated = SpectrumPrefs.getCachedRoms().filterNot { it.uriString == rom.uriString }
        SpectrumPrefs.saveCachedRoms(updated)
        SpectrumPrefs.removeSgwInstalledMeta(rom.uriString)

        val safeBase = rom.fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val activeDir = File(context.cacheDir, "active_roms")
        if (activeDir.isDirectory && safeBase.isNotBlank()) {
            File(activeDir, safeBase).takeIf { it.exists() }?.deleteRecursively()
        }
        val stageDir = File(context.cacheDir, "sgw_stage")
        if (stageDir.isDirectory && safeBase.isNotBlank()) {
            File(stageDir, safeBase).takeIf { it.exists() }?.delete()
        }
    }
}
