package com.stormspectrum.emulator.data

import android.content.Context
import java.io.File

object StormSpectrumStorage {
    const val ROOT_FOLDER_NAME = StormUserStorage.ROOT_FOLDER_NAME

    val SUBFOLDERS = StormUserStorage.STANDARD_SUBDIRS

    fun getPreferredRootDir(context: Context): File =
        StormUserStorage.resolveRootDir(context)

    fun ensureFolderStructure(context: Context): File =
        StormUserStorage.ensureAndMigrateBlocking(context)

    fun getRomsDir(context: Context): File = StormUserStorage.resolveSubdir(context, "roms")
    fun getSavesDir(context: Context): File = StormUserStorage.resolveSubdir(context, "saves")
    fun getSavestatesDir(context: Context): File = StormUserStorage.resolveSubdir(context, "states")
    fun getScreenshotsDir(context: Context): File = StormUserStorage.resolveSubdir(context, "screenshots")
    fun getBiosDir(context: Context): File = StormUserStorage.resolveSubdir(context, "bios")
    fun getDriversDir(context: Context): File = StormUserStorage.resolveSubdir(context, "drivers")
    fun getPatchesDir(context: Context): File = StormUserStorage.resolveSubdir(context, "patches")
    fun getLogsDir(context: Context): File = StormUserStorage.resolveSubdir(context, "logs")
    fun getBackupsDir(context: Context): File = StormUserStorage.resolveSubdir(context, "backups")
}
