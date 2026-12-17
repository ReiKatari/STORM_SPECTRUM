package com.stormspectrum.emulator.sgw

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import com.stormspectrum.emulator.data.BoxArtRepository
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import java.io.File
import java.io.FileOutputStream

internal fun deleteMatchingFilesIgnoreCase(context: Context, dirDoc: DocumentFile, fileName: String) {
    val dirPath = dirDoc.uri.path?.takeIf { it.isNotBlank() }
    if (dirDoc.uri.scheme == "file" && dirPath != null) {
        val dir = File(dirPath)
        dir.listFiles()
            ?.filter { !it.isDirectory && it.name.equals(fileName, ignoreCase = true) }
            ?.forEach { file ->
                if (!file.delete()) {
                    Log.w(RomFileReplacementManager.TAG, "Failed to delete pre-existing local file: ${file.absolutePath}")
                }
            }
        return
    }
    runCatching {
        dirDoc.listFiles()
            .filter { !it.isDirectory && it.name?.equals(fileName, ignoreCase = true) == true }
            .forEach { existing ->
                if (!existing.delete()) {
                    deleteDocumentSafely(context, existing.uri)
                }
            }
    }
}

internal fun writeVerifiedFileDirectly(
    context: Context,
    dirDoc: DocumentFile,
    source: File,
    fileName: String,
): DocumentFile? {
    val expectedLength = source.length()
    if (expectedLength < RomFileReplacementManager.MIN_VALID_ROM_BYTES) return null

    val dirPath = dirDoc.uri.path?.takeIf { it.isNotBlank() }
    if (dirDoc.uri.scheme == "file" && dirPath != null) {
        val dest = File(dirPath, fileName)
        source.inputStream().use { input ->
            FileOutputStream(dest, false).use { output ->
                val copied = input.copyTo(output)
                output.flush()
                if (copied != expectedLength) {
                    runCatching { dest.delete() }
                    return null
                }
            }
        }
        if (!dest.isFile || dest.length() != expectedLength) {
            runCatching { dest.delete() }
            return null
        }
        return DocumentFile.fromFile(dest)
    }

    val created = dirDoc.createFile("application/octet-stream", fileName) ?: return null
    val outStream = runCatching { context.contentResolver.openOutputStream(created.uri, "wt") }.getOrNull()
        ?: runCatching { context.contentResolver.openOutputStream(created.uri, "w") }.getOrNull()
        ?: runCatching { context.contentResolver.openOutputStream(created.uri, "rwt") }.getOrNull()

    if (outStream == null) {
        runCatching { created.delete() }
        return null
    }

    val writtenBytes = outStream.use { out ->
        source.inputStream().use { input ->
            val copied = input.copyTo(out)
            out.flush()
            copied
        }
    }
    if (writtenBytes != expectedLength) {
        runCatching { created.delete() }
        return null
    }

    val reportedLength = created.length().takeIf { it > 0L }
        ?: runCatching {
            context.contentResolver.openAssetFileDescriptor(created.uri, "r")?.use { it.length }
        }.getOrNull()?.takeIf { it > 0L }
    if (reportedLength != null && reportedLength != expectedLength) {
        runCatching { created.delete() }
        return null
    }
    return created
}

internal fun resolveInstallDirectoryDoc(context: Context): DocumentFile? {
    for (folderStr in SpectrumPrefs.getRomFoldersList()) {
        val dirUri = runCatching { Uri.parse(folderStr) }.getOrNull() ?: continue
        val doc = resolveDirectoryDocumentAccurately(context, dirUri)
        if (doc != null && doc.exists() && doc.canWrite()) return doc
    }
    val fallbackDir = RomRepository.getDefaultFallbackRomsDir(context)
    if (fallbackDir.isDirectory && fallbackDir.canWrite()) {
        return DocumentFile.fromFile(fallbackDir)
    }
    val internalFallback = File(context.filesDir, "roms").apply { mkdirs() }
    return if (internalFallback.isDirectory && internalFallback.canWrite()) {
        DocumentFile.fromFile(internalFallback)
    } else {
        null
    }
}

internal fun resolveParentDirectoryForRom(context: Context, oldUri: Uri?): DocumentFile? {
    if (oldUri != null) {
        if (oldUri.scheme == "file") {
            val parent = oldUri.path?.let(::File)?.parentFile
            if (parent != null && parent.isDirectory && parent.canWrite()) {
                return DocumentFile.fromFile(parent)
            }
        } else if (oldUri.scheme == "content") {
            val safParent = findSafParentDirectory(context, oldUri)
            if (safParent != null && safParent.exists() && safParent.canWrite()) {
                return safParent
            }
        }
    }
    return resolveInstallDirectoryDoc(context)
}

private fun resolveDirectoryDocumentAccurately(context: Context, uri: Uri): DocumentFile? {
    if (uri.scheme == "file" || uri.scheme == null) {
        val dir = uri.path?.let(::File)
        return if (dir != null && dir.isDirectory) DocumentFile.fromFile(dir) else null
    }
    val treeRoot = runCatching { DocumentFile.fromTreeUri(context, uri) }.getOrNull()
    val treeDocId = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
    val docId = if (DocumentsContract.isDocumentUri(context, uri)) {
        runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
    } else {
        null
    }
    if (treeRoot != null && treeDocId != null && docId != null && docId != treeDocId && docId.startsWith(treeDocId)) {
        val rel = docId.removePrefix(treeDocId).trimStart('/', ':')
        var current: DocumentFile? = treeRoot
        for (segment in rel.split('/').filter { it.isNotEmpty() }) {
            current = current?.findFile(segment)?.takeIf { it.isDirectory }
            if (current == null) break
        }
        if (current != null && current.exists()) {
            return current
        }
    }
    return treeRoot
}

private fun findSafParentDirectory(context: Context, childUri: Uri): DocumentFile? {
    val childId = runCatching { DocumentsContract.getDocumentId(childUri) }.getOrNull()
    for (folderStr in SpectrumPrefs.getRomFoldersList()) {
        val treeUri = runCatching { Uri.parse(folderStr) }.getOrNull() ?: continue
        if (treeUri.scheme == "file") continue
        val rootDoc = runCatching { DocumentFile.fromTreeUri(context, treeUri) }.getOrNull() ?: continue
        if (!rootDoc.exists() || !rootDoc.isDirectory) continue
        val found = findParentInTree(rootDoc, childUri, childId, depth = 0)
        if (found != null) return found
    }
    return null
}

private fun findParentInTree(
    dir: DocumentFile,
    targetUri: Uri,
    targetDocId: String?,
    depth: Int,
): DocumentFile? {
    if (depth > 8) return null
    for (child in dir.listFiles()) {
        if (child.isDirectory) {
            findParentInTree(child, targetUri, targetDocId, depth + 1)?.let { return it }
        } else {
            if (child.uri == targetUri) return dir
            if (targetDocId != null) {
                val cId = runCatching { DocumentsContract.getDocumentId(child.uri) }.getOrNull()
                if (cId == targetDocId) return dir
            }
        }
    }
    return null
}

internal fun migrateRomData(
    context: Context,
    oldRom: RomEntry,
    newRom: RomEntry,
    parentDirDoc: DocumentFile? = null,
): Pair<Int, Int> {
    var migratedSaves = 0
    var migratedStates = 0
    val oldKey = RomRepository.getRomStorageKey(oldRom)
    val newKey = RomRepository.getRomStorageKey(newRom)

    if (oldKey != newKey) {
        val saveDir = RomRepository.getSaveDir(context)
        for (ext in listOf("sav", "srm", "rtc", "sav.rtc")) {
            val oldSave = File(saveDir, "$oldKey.$ext")
            val newSave = File(saveDir, "$newKey.$ext")
            if (oldSave.isFile && oldSave.length() > 0L) {
                if (runCatching { oldSave.copyTo(newSave, overwrite = true) }.isSuccess) {
                    if (ext == "sav" || ext == "srm") migratedSaves++
                }
            }
        }

        val stateDir = RomRepository.getStateDir(context)
        for (slot in 0..10) {
            val oldSs = File(stateDir, "${oldKey}_slot$slot.ss")
            val newSs = File(stateDir, "${newKey}_slot$slot.ss")
            if (oldSs.isFile && oldSs.length() > 0L) {
                if (runCatching { oldSs.copyTo(newSs, overwrite = true) }.isSuccess) {
                    migratedStates++
                }
            }
            val oldPng = File(stateDir, "${oldKey}_slot$slot.png")
            val newPng = File(stateDir, "${newKey}_slot$slot.png")
            if (oldPng.isFile) {
                runCatching { oldPng.copyTo(newPng, overwrite = true) }
            }
            val oldRaProg = File(stateDir, "${oldKey}_slot$slot.ss.raprog")
            val newRaProg = File(stateDir, "${newKey}_slot$slot.ss.raprog")
            if (oldRaProg.isFile) {
                runCatching { oldRaProg.copyTo(newRaProg, overwrite = true) }
            }
        }

        val oldCheats = SpectrumPrefs.getCheatsForRom(oldKey)
        if (oldCheats.isNotEmpty()) {
            SpectrumPrefs.saveCheatsForRom(newKey, oldCheats)
        }

        val oldCover = BoxArtRepository.getCustomCoverFile(context, oldRom)
        val newCover = BoxArtRepository.getCustomCoverFile(context, newRom)
        if (oldCover.isFile && oldCover.length() > 128L && oldCover.absolutePath != newCover.absolutePath) {
            runCatching { oldCover.copyTo(newCover, overwrite = true) }
        }
    }

    // Migrate sidecar save files in ROM folder (local file:// or SAF content://) if basename changed
    val oldBase = oldRom.fileName.substringBeforeLast('.').trim()
    val newBase = newRom.fileName.substringBeforeLast('.').trim()
    if (oldBase.isNotBlank() && newBase.isNotBlank() && oldBase != newBase && parentDirDoc != null) {
        val parentPath = parentDirDoc.uri.path?.takeIf { it.isNotBlank() }
        if (parentDirDoc.uri.scheme == "file" && parentPath != null) {
            val dir = File(parentPath)
            for (ext in listOf("sav", "srm", "rtc")) {
                val oldSidecar = File(dir, "$oldBase.$ext")
                val newSidecar = File(dir, "$newBase.$ext")
                if (oldSidecar.isFile && oldSidecar.length() > 0L && oldSidecar.absolutePath != newSidecar.absolutePath) {
                    if (runCatching { oldSidecar.copyTo(newSidecar, overwrite = true) }.isSuccess) {
                        if (ext == "sav" || ext == "srm") migratedSaves++
                    }
                }
            }
        } else {
            val children = runCatching { parentDirDoc.listFiles().toList() }.getOrDefault(emptyList())
            for (ext in listOf("sav", "srm", "rtc")) {
                val oldName = "$oldBase.$ext"
                val newName = "$newBase.$ext"
                val oldSidecar = children.firstOrNull {
                    !it.isDirectory && it.name?.equals(oldName, ignoreCase = true) == true
                } ?: continue
                val bytes = runCatching {
                    context.contentResolver.openInputStream(oldSidecar.uri)?.use { it.readBytes() }
                }.getOrNull() ?: continue
                if (bytes.isEmpty()) continue
                deleteMatchingFilesIgnoreCase(context, parentDirDoc, newName)
                val newSidecar = parentDirDoc.createFile("application/octet-stream", newName) ?: continue
                val out = runCatching { context.contentResolver.openOutputStream(newSidecar.uri, "wt") }.getOrNull()
                    ?: runCatching { context.contentResolver.openOutputStream(newSidecar.uri, "w") }.getOrNull()
                    ?: runCatching { context.contentResolver.openOutputStream(newSidecar.uri, "rwt") }.getOrNull()
                val copied = out?.use { stream ->
                    runCatching {
                        stream.write(bytes)
                        stream.flush()
                        true
                    }.getOrDefault(false)
                } ?: false
                if (copied) {
                    if (ext == "sav" || ext == "srm") migratedSaves++
                } else {
                    runCatching { newSidecar.delete() }
                }
            }
        }
    }

    return migratedSaves to migratedStates
}

private fun resolvePrimaryExternalFile(uri: Uri): File? {
    if (uri.scheme == "file") return uri.path?.let(::File)
    if (uri.scheme == "content" && uri.authority == "com.android.externalstorage.documents") {
        val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull() ?: return null
        if (docId.startsWith("primary:", ignoreCase = true)) {
            val rel = docId.substringAfter(':').trimStart('/')
            val base = Environment.getExternalStorageDirectory()?.absolutePath ?: "/storage/emulated/0"
            return if (rel.isEmpty()) File(base) else File(base, rel)
        }
    }
    return null
}

internal fun deleteViaParentDirectFileFallback(parentDirDoc: DocumentFile, fileName: String): Boolean {
    val parentFile = resolvePrimaryExternalFile(parentDirDoc.uri) ?: return false
    if (!parentFile.isDirectory) return false
    val exact = File(parentFile, fileName)
    if (exact.exists() && exact.delete()) return true
    val match = parentFile.listFiles()?.firstOrNull { !it.isDirectory && it.name.equals(fileName, ignoreCase = true) }
    return match != null && match.delete()
}

internal fun deleteDocumentSafely(context: Context, uri: Uri): Boolean {
    return runCatching {
        if (uri.scheme == "file") {
            val f = uri.path?.let(::File) ?: return false
            return !f.exists() || f.delete()
        }
        val singleDoc = DocumentFile.fromSingleUri(context, uri)
        if (singleDoc?.delete() == true) return true
        if (runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }.getOrDefault(false)) {
            return true
        }
        val parent = findSafParentDirectory(context, uri)
        val targetId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
        val matchedChild = parent?.listFiles()?.firstOrNull { c ->
            c.uri == uri || (targetId != null && runCatching { DocumentsContract.getDocumentId(c.uri) }.getOrNull() == targetId)
        }
        if (matchedChild?.delete() == true) return true
        val directFile = resolvePrimaryExternalFile(uri)
        if (directFile != null && (!directFile.exists() || directFile.delete())) {
            return true
        }
        DocumentFile.fromSingleUri(context, uri)?.exists() != true
    }.getOrDefault(false)
}
