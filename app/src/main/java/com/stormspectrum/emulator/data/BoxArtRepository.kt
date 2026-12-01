package com.stormspectrum.emulator.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.sgw.SgwApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object BoxArtRepository {
    private const val TAG = "BoxArtRepository"
    private const val USER_AGENT = "STORM-SPECTRUM/1.0.0 (Android)"

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val failedLibretro = ConcurrentHashMap<String, Long>()
    private val failedRa = ConcurrentHashMap<String, Long>()

    private fun libretroCacheDir(context: Context): File =
        File(context.filesDir, "boxart").apply { mkdirs() }

    private fun sgwCoverCacheDir(context: Context): File =
        File(context.cacheDir, "sgw_covers").apply { mkdirs() }

    private fun raCacheDir(context: Context): File =
        File(context.filesDir, "ra_boxart").apply { mkdirs() }

    private fun customDir(context: Context): File =
        File(context.filesDir, "custom_covers").apply { mkdirs() }

    private fun coverKey(rom: RomEntry): String {
        val base = rom.md5.ifBlank { rom.crc32.toString(16) }.ifBlank { rom.fileName.hashCode().toString() }
        return "${rom.spectrumSystem.name.lowercase()}_${base.replace(Regex("[^a-zA-Z0-9_-]"), "_")}"
    }

    private fun repoNameFor(system: SpectrumSystem): String = when (system) {
        SpectrumSystem.ZX81, SpectrumSystem.ZX80 -> "Sinclair_-_ZX_81"
        SpectrumSystem.SINCLAIR_QL -> "Sinclair_-_QL"
        SpectrumSystem.SAM_COUPE -> "MGT_-_SAM_Coupe"
        else -> "Sinclair_-_ZX_Spectrum"
    }

    fun getCustomCoverFile(context: Context, rom: RomEntry): File =
        File(customDir(context), "${coverKey(rom)}.png")

    fun getCachedBoxArt(context: Context, rom: RomEntry): File? {
        val key = coverKey(rom)
        val custom = getCustomCoverFile(context, rom)
        if (custom.isFile && custom.length() > 0) return custom

        val cfg = SpectrumPrefs.coreConfigState.value
        val sgwFile = File(sgwCoverCacheDir(context), "$key.img")
        if (sgwFile.isFile && sgwFile.length() > 0) return sgwFile

        if (cfg.showLibretroCovers) {
            val lrFile = File(libretroCacheDir(context), "$key.png")
            if (lrFile.isFile && lrFile.length() > 0) return lrFile
        }
        if (cfg.showRaCovers) {
            val raFile = File(raCacheDir(context), "$key.png")
            if (raFile.isFile && raFile.length() > 0) return raFile
        }
        return null
    }

    suspend fun resolveCoverFileForSgw(
        context: Context,
        title: String,
        system: SpectrumSystem,
        regions: List<String>,
        explicitCoverUrl: String?,
    ): File? = withContext(Dispatchers.IO) {
        if (!explicitCoverUrl.isNullOrBlank()) {
            val safeKey = "${system.name.lowercase()}_${cleanSearchQuery(title).hashCode()}_${regions.joinToString("_")}".replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val dest = File(sgwCoverCacheDir(context), "sgw_$safeKey.img")
            if (dest.isFile && dest.length() > 128L) return@withContext dest
            val ok = runCatching {
                val req = Request.Builder().url(explicitCoverUrl).header("User-Agent", USER_AGENT).build()
                SgwApiClient.imageHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use false
                    val bytes = resp.body?.bytes() ?: return@use false
                    if (bytes.size < 128) return@use false
                    FileOutputStream(dest).use { it.write(bytes) }
                    true
                }
            }.getOrDefault(false)
            if (ok) return@withContext dest
        }
        null
    }

    fun getSgwCoverFile(context: Context, rom: RomEntry): File =
        File(sgwCoverCacheDir(context), "${coverKey(rom)}.img")

    suspend fun cacheSgwCoverForRom(context: Context, rom: RomEntry, coverUrl: String): File? = withContext(Dispatchers.IO) {
        if (coverUrl.isBlank()) return@withContext null
        val dest = getSgwCoverFile(context, rom)
        if (dest.isFile && dest.length() > 0) return@withContext dest
        runCatching {
            val req = Request.Builder().url(coverUrl).header("User-Agent", USER_AGENT).build()
            SgwApiClient.imageHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val bytes = resp.body?.bytes() ?: return@use null
                if (bytes.size < 128) return@use null
                FileOutputStream(dest).use { it.write(bytes) }
                dest
            }
        }.getOrNull()
    }

    suspend fun saveCustomCover(context: Context, rom: RomEntry, uri: Uri): File? = withContext(Dispatchers.IO) {
        val dest = File(customDir(context), "${coverKey(rom)}.png")
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return@withContext null
            SpectrumPrefs.coverCacheGenState.value++
            dest
        }.getOrNull()
    }

    suspend fun resolveCoverFile(context: Context, rom: RomEntry, forceRefresh: Boolean = false): File? =
        withContext(Dispatchers.IO) {
            getCachedBoxArt(context, rom)?.takeIf { !forceRefresh }?.let { return@withContext it }

            val cfg = SpectrumPrefs.coreConfigState.value
            val key = coverKey(rom)

            if (cfg.showLibretroCovers) {
                val failAt = failedLibretro[key]
                if (forceRefresh || failAt == null || System.currentTimeMillis() - failAt > 3600_000L) {
                    val file = fetchLibretroBoxArt(context, rom, key)
                    if (file != null) return@withContext file
                    failedLibretro[key] = System.currentTimeMillis()
                }
            }

            if (cfg.showRaCovers && rom.md5.isNotBlank()) {
                val failAt = failedRa[key]
                if (forceRefresh || failAt == null || System.currentTimeMillis() - failAt > 3600_000L) {
                    val raUrl = RetroAchievementsClient.resolveGameBoxArtUrl(context, rom.md5)
                    if (!raUrl.isNullOrBlank()) {
                        val dest = File(raCacheDir(context), "$key.png")
                        if (downloadToFile(raUrl, dest)) {
                            return@withContext dest
                        }
                    }
                    failedRa[key] = System.currentTimeMillis()
                }
            }
            null
        }

    private fun fetchLibretroBoxArt(context: Context, rom: RomEntry, key: String): File? {
        val repo = repoNameFor(rom.spectrumSystem)
        val candidateNames = listOf(
            "${rom.cleanTitleBeforeYear}.png",
            "${rom.displayTitle}.png",
        ).distinct()
        val dest = File(libretroCacheDir(context), "$key.png")
        for (name in candidateNames) {
            val encoded = encodePathSegment(name)
            val urls = listOf(
                "https://raw.githubusercontent.com/libretro-thumbnails/$repo/master/Named_Boxarts/$encoded",
                "https://cdn.jsdelivr.net/gh/libretro-thumbnails/$repo@master/Named_Boxarts/$encoded",
                "https://raw.githubusercontent.com/libretro-thumbnails/$repo/master/Named_Titles/$encoded",
            )
            for (u in urls) {
                if (downloadToFile(u, dest)) return dest
            }
        }
        return null
    }

    private fun downloadToFile(url: String, dest: File): Boolean {
        return runCatching {
            val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use false
                val bytes = resp.body?.bytes() ?: return@use false
                if (bytes.size < 128) return@use false
                dest.parentFile?.mkdirs()
                FileOutputStream(dest).use { it.write(bytes) }
                true
            }
        }.getOrElse {
            Log.d(TAG, "Cover download failed for $url: ${it.message}")
            false
        }
    }

    fun clearAllCache(context: Context): Int {
        var count = 0
        listOf(libretroCacheDir(context), raCacheDir(context), sgwCoverCacheDir(context)).forEach { dir ->
            dir.listFiles()?.forEach { f ->
                if (f.isFile && f.delete()) count++
            }
        }
        failedLibretro.clear()
        failedRa.clear()
        SpectrumPrefs.coverCacheGenState.value++
        return count
    }

    private fun encodePathSegment(name: String): String {
        return runCatching {
            URI(null, null, "/$name", null).rawPath.removePrefix("/")
        }.getOrElse {
            URLEncoder.encode(Normalizer.normalize(name, Normalizer.Form.NFC), "UTF-8")
                .replace("+", "%20")
                .replace("%28", "(")
                .replace("%29", ")")
        }
    }

    fun cleanSearchQuery(raw: String): String =
        raw.replace(Regex("""\[[^\]]*]|\([^)]*\)"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .lowercase(Locale.ROOT)
}
