package com.stormspectrum.emulator.data

import android.content.Context
import android.os.Environment
import java.io.File

object StormSpectrumStorage {
    const val ROOT_FOLDER_NAME = "STORM SPECTRUM"

    val SUBFOLDERS = listOf(
        "Roms",
        "Saves",
        "Savestates",
        "Screenshots",
        "BIOS",
        "Drivers",
        "Patches",
        "Logs",
        "Backups",
    )

    fun getPreferredRootDir(context: Context): File {
        val extRoot = Environment.getExternalStorageDirectory()
        val publicRoot = File(extRoot, ROOT_FOLDER_NAME)
        if (canWriteTo(publicRoot)) {
            return publicRoot
        }
        return File(context.getExternalFilesDir(null) ?: context.filesDir, ROOT_FOLDER_NAME).apply { mkdirs() }
    }

    fun ensureFolderStructure(context: Context): File {
        val root = getPreferredRootDir(context)
        runCatching { root.mkdirs() }
        for (sub in SUBFOLDERS) {
            runCatching { File(root, sub).mkdirs() }
        }
        return root
    }

    fun getRomsDir(context: Context): File = ensureSubdir(context, "Roms")
    fun getSavesDir(context: Context): File = ensureSubdir(context, "Saves")
    fun getSavestatesDir(context: Context): File = ensureSubdir(context, "Savestates")
    fun getScreenshotsDir(context: Context): File = ensureSubdir(context, "Screenshots")
    fun getBiosDir(context: Context): File = ensureSubdir(context, "BIOS")
    fun getDriversDir(context: Context): File = ensureSubdir(context, "Drivers")
    fun getPatchesDir(context: Context): File = ensureSubdir(context, "Patches")
    fun getLogsDir(context: Context): File = ensureSubdir(context, "Logs")
    fun getBackupsDir(context: Context): File = ensureSubdir(context, "Backups")

    private fun ensureSubdir(context: Context, name: String): File {
        val root = getPreferredRootDir(context)
        return File(root, name).apply { runCatching { mkdirs() } }
    }

    private fun canWriteTo(dir: File): Boolean {
        return runCatching {
            if (!dir.exists() && !dir.mkdirs()) return@runCatching false
            dir.isDirectory && dir.canWrite()
        }.getOrDefault(false)
    }
}
