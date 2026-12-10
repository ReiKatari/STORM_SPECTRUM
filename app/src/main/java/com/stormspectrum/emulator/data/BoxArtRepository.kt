package com.stormspectrum.emulator.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.sgw.SgwApiClient
import com.stormspectrum.emulator.sgw.SgwCatalogRepository
import com.stormspectrum.emulator.sgw.SgwGameEntry
import com.stormspectrum.emulator.sgw.SgwSmartDns
import com.stormspectrum.emulator.sgw.SgwVersionMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Multi-source boxart repository (STORM DS 2.2.0 parity):
 * 1. Libretro Thumbnails via cached GitHub directory tree index + fuzzy title match
 *    across Sinclair ZX Spectrum, +3, ZX81, QL, MGT SAM Coupe (jsDelivr -> Fastly -> Libretro -> Raw CDNs).
 * 2. RetroAchievements official boxart / title art via independent toggle.
 * 3. Custom user-selected cover image & STORM GAMES WORLD cached covers.
 */
object BoxArtRepository {
    private const val TAG = "BoxArtRepository"
    private const val USER_AGENT = "STORM-SPECTRUM/1.8.1 (Android)"
    private const val FUZZY_MATCH_THRESHOLD = 0.56
    private const val INDEX_TTL_MS = 7L * 24 * 60 * 60 * 1000
    private const val MAX_CONCURRENT_COVER_DOWNLOADS = 6

    private const val REPO_ZX_SPECTRUM = "Sinclair_-_ZX_Spectrum"
    private const val REPO_ZX_SPECTRUM_PLUS3 = "Sinclair_-_ZX_Spectrum"
    private const val REPO_ZX81 = "Sinclair_-_ZX_81"
    private const val REPO_QL = "Sinclair_-_ZX_Spectrum"
    private const val REPO_SAM_COUPE = "Sinclair_-_ZX_Spectrum"

    private data class IndexEntry(
        val folder: String,
        val fileName: String,
        val normalized: String,
        val tokens: Set<String>,
        val regionScore: Int,
    )

    private val client: OkHttpClient by lazy {
        SgwSmartDns.createFastHttpClient(
            connectTimeoutSec = 8L,
            readTimeoutSec = 15L,
            writeTimeoutSec = 15L,
            callTimeoutSec = 20L,
            maxRequestsPerHost = 12,
        )
    }
    private val coverDownloadSemaphore = Semaphore(MAX_CONCURRENT_COVER_DOWNLOADS)

    private val repoMutexes = ConcurrentHashMap<String, Mutex>()
    private val repoIndexCache = ConcurrentHashMap<String, List<IndexEntry>>()
    private val exactIndexMap = ConcurrentHashMap<String, Map<String, List<IndexEntry>>>()
    private val onlineRepoIndexCache = ConcurrentHashMap<String, List<IndexEntry>>()
    private val onlineExactIndexMap = ConcurrentHashMap<String, Map<String, List<IndexEntry>>>()
    private val failedRepoFetch = ConcurrentHashMap<String, Long>()
    private val failedLibretro = ConcurrentHashMap<String, Long>()
    private val failedRa = ConcurrentHashMap<String, Long>()
    private val failedSgw = ConcurrentHashMap<String, Long>()
    private val sgwCatalogWarmupMutex = Mutex()
    @Volatile
    private var sgwCatalogWarmupAtMs: Long = 0L

    private fun libretroCacheDir(context: Context): File =
        File(context.filesDir, "boxart").apply { mkdirs() }

    private fun sgwCoverCacheDir(context: Context): File =
        File(context.cacheDir, "sgw_covers").apply { mkdirs() }

    private fun raCacheDir(context: Context): File =
        File(context.filesDir, "ra_boxart").apply { mkdirs() }

    private fun customDir(context: Context): File =
        File(context.filesDir, "custom_covers").apply { mkdirs() }

    private fun indexFileForRepo(context: Context, repo: String): File {
        val safe = repo.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(libretroCacheDir(context), "gh_tree_$safe.txt")
    }

    private fun coverKey(rom: RomEntry): String {
        val base = rom.md5.ifBlank { rom.crc32.toString(16) }.ifBlank { rom.fileName.hashCode().toString() }
        return "${rom.spectrumSystem.name.lowercase()}_${base.replace(Regex("[^a-zA-Z0-9_-]"), "_")}"
    }

    private fun reposForSystem(system: SpectrumSystem): List<String> = when (system) {
        SpectrumSystem.ZX80, SpectrumSystem.ZX81 -> listOf(REPO_ZX81, REPO_ZX_SPECTRUM)
        SpectrumSystem.SINCLAIR_QL -> listOf(REPO_QL, REPO_ZX_SPECTRUM)
        SpectrumSystem.SAM_COUPE -> listOf(REPO_SAM_COUPE, REPO_ZX_SPECTRUM)
        SpectrumSystem.JUPITER_ACE -> listOf(REPO_ZX81, REPO_ZX_SPECTRUM)
        SpectrumSystem.ZX_SPECTRUM,
        SpectrumSystem.ZX_SPECTRUM_NEXT -> listOf(REPO_ZX_SPECTRUM, REPO_ZX_SPECTRUM_PLUS3)
    }

    private fun buildImageUrls(repo: String, fileName: String, folder: String = "Named_Boxarts"): List<String> {
        val encoded = encodePathSegment(fileName)
        val thumbnailsRepo = repo.replace("_", "%20")
        return listOf(
            "https://raw.githubusercontent.com/libretro-thumbnails/$repo/master/$folder/$encoded",
            "https://thumbnails.libretro.com/$thumbnailsRepo/$folder/$encoded",
            "https://cdn.jsdelivr.net/gh/libretro-thumbnails/$repo@master/$folder/$encoded",
            "https://fastly.jsdelivr.net/gh/libretro-thumbnails/$repo@master/$folder/$encoded",
        )
    }

    fun getCustomCoverFile(context: Context, rom: RomEntry): File =
        File(customDir(context), "${coverKey(rom)}.png")

    fun hasCustomCover(context: Context, rom: RomEntry): Boolean {
        val f = getCustomCoverFile(context, rom)
        return f.isFile && f.length() > 0L
    }

    fun getCustomCoverPath(context: Context, rom: RomEntry): String? {
        val f = getCustomCoverFile(context, rom)
        return if (f.isFile && f.length() > 0L) f.absolutePath else null
    }

    fun clearCustomCover(context: Context, rom: RomEntry): Boolean {
        val f = getCustomCoverFile(context, rom)
        val deleted = if (f.exists()) f.delete() else false
        SpectrumPrefs.coverCacheGenState.value++
        return deleted
    }

    fun getSgwCoverFile(context: Context, rom: RomEntry): File =
        File(sgwCoverCacheDir(context), "${coverKey(rom)}.img")

    fun getCachedBoxArt(context: Context, rom: RomEntry): File? {
        val key = coverKey(rom)
        val custom = getCustomCoverFile(context, rom)
        if (custom.isFile && custom.length() > 0L) return custom

        val cfg = SpectrumPrefs.coreConfigState.value
        val sgwFile = File(sgwCoverCacheDir(context), "$key.img")
        if (sgwFile.isFile && sgwFile.length() > 0L) return sgwFile

        if (cfg.showLibretroCovers) {
            val lrFile = File(libretroCacheDir(context), "$key.png")
            if (lrFile.isFile && lrFile.length() > 0L) return lrFile
        }
        if (cfg.showRaCovers) {
            val raFile = File(raCacheDir(context), "$key.png")
            if (raFile.isFile && raFile.length() > 0L) return raFile
        }
        return null
    }

    fun getCachedBoxArtPath(
        context: Context,
        rom: RomEntry,
        allowLibretro: Boolean = SpectrumPrefs.coreConfigState.value.showLibretroCovers,
        allowRa: Boolean = SpectrumPrefs.coreConfigState.value.showRaCovers,
    ): String? {
        val key = coverKey(rom)
        getCustomCoverPath(context, rom)?.let { return it }

        val sgwFile = File(sgwCoverCacheDir(context), "$key.img")
        if (sgwFile.isFile && sgwFile.length() > 0L) return sgwFile.absolutePath

        if (allowLibretro) {
            val lrFile = File(libretroCacheDir(context), "$key.png")
            if (lrFile.isFile && lrFile.length() > 0L) return lrFile.absolutePath
        }
        if (allowRa) {
            val raFile = File(raCacheDir(context), "$key.png")
            if (raFile.isFile && raFile.length() > 0L) return raFile.absolutePath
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
        val safeKey = "${system.name.lowercase()}_${cleanSearchQuery(title).hashCode()}_${regions.joinToString("_")}"
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val dest = File(sgwCoverCacheDir(context), "sgw_$safeKey.img")
        if (dest.isFile && dest.length() > 128L) return@withContext dest

        if (!explicitCoverUrl.isNullOrBlank()) {
            if (downloadToFile(explicitCoverUrl, dest, SgwApiClient.imageHttpClient)) {
                return@withContext dest
            }
        }

        // Fallback to Libretro Thumbnails (Named_Boxarts -> Named_Titles -> Named_Snaps),
        // preserving [US]/[EU] boxarts on [RU]/[WW] entries rather than dropping them.
        val titleVariants = buildTitleCandidatesForQuery(title)
        if (titleVariants.isEmpty()) return@withContext null
        val repos = reposForSystem(system)
        val libretroDest = File(sgwCoverCacheDir(context), "sgw_lr_$safeKey.png")
        if (libretroDest.isFile && libretroDest.length() > 128L) return@withContext libretroDest

        for (repo in repos) {
            val entries = ensureRepoIndex(context, repo, forceRefresh = false)
            if (entries.isNotEmpty()) {
                val matches = findTopIndexMatches(repo, titleVariants, entries, regions, limit = 4)
                for (match in matches) {
                    for (url in buildImageUrls(repo, match.fileName, match.folder)) {
                        if (downloadToFile(url, libretroDest)) return@withContext libretroDest
                    }
                }
            }
            if (repo == REPO_ZX_SPECTRUM) {
                val onlineEntries = ensureOnlineRepoIndex(context, repo)
                if (onlineEntries.isNotEmpty()) {
                    val onlineMatches = findTopIndexMatches(
                        repo = repo,
                        candidates = titleVariants,
                        entries = onlineEntries,
                        preferredRegions = regions,
                        limit = 4,
                        exactMapOverride = onlineExactIndexMap[repo].orEmpty(),
                    )
                    for (match in onlineMatches) {
                        for (url in buildImageUrls(repo, match.fileName, match.folder)) {
                            if (downloadToFile(url, libretroDest)) return@withContext libretroDest
                        }
                    }
                }
            }
        }

        val probeCandidates = buildDirectProbeNames(titleVariants)
        for (repo in repos) {
            for (folder in listOf("Named_Boxarts", "Named_Titles", "Named_Snaps")) {
                for (name in probeCandidates) {
                    val sanitized = sanitizeLibretroFileName(name)
                    if (sanitized.isBlank()) continue
                    for (url in buildImageUrls(repo, "$sanitized.png", folder)) {
                        if (downloadToFile(url, libretroDest)) return@withContext libretroDest
                    }
                }
            }
        }
        null
    }

    suspend fun cacheSgwCoverForRom(context: Context, rom: RomEntry, coverUrl: String): File? = withContext(Dispatchers.IO) {
        if (coverUrl.isBlank()) return@withContext null
        val dest = getSgwCoverFile(context, rom)
        if (dest.isFile && dest.length() > 128L) return@withContext dest
        if (downloadToFile(coverUrl, dest, SgwApiClient.imageHttpClient)) dest else null
    }

    suspend fun saveCustomCover(context: Context, rom: RomEntry, uri: Uri): File? = withContext(Dispatchers.IO) {
        val dest = getCustomCoverFile(context, rom)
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
            if (!forceRefresh) {
                getCachedBoxArt(context, rom)?.let { return@withContext it }
            }
            val cfg = SpectrumPrefs.coreConfigState.value
            val path = fetchOrGetBoxArt(
                context = context,
                rom = rom,
                useLibretro = cfg.showLibretroCovers,
                useRa = cfg.showRaCovers,
                forceRefresh = forceRefresh,
            ) ?: return@withContext null
            File(path).takeIf { it.isFile && it.length() > 0L }
        }

    suspend fun fetchOrGetBoxArt(
        context: Context,
        rom: RomEntry,
        useLibretro: Boolean = SpectrumPrefs.coreConfigState.value.showLibretroCovers,
        useRa: Boolean = SpectrumPrefs.coreConfigState.value.showRaCovers,
        forceRefresh: Boolean = false,
    ): String? = withContext(Dispatchers.IO) {
        val key = coverKey(rom)
        getCustomCoverPath(context, rom)?.let { return@withContext it }

        if (!forceRefresh) {
            getCachedBoxArtPath(context, rom, allowLibretro = useLibretro, allowRa = useRa)?.let {
                return@withContext it
            }
        } else {
            failedLibretro.remove(key)
            failedRa.remove(key)
            failedSgw.remove(key)
        }

        if (!useLibretro && !useRa) return@withContext null

        if (useLibretro) {
            fetchLibretroBoxArt(context, rom, key, forceRefresh)?.let { return@withContext it }
        }
        if (useRa) {
            fetchRaBoxArt(context, rom, key, forceRefresh)?.let { return@withContext it }
            if (!useLibretro) {
                fetchLibretroBoxArt(context, rom, key, forceRefresh)?.let { return@withContext it }
            }
        }
        fetchSgwCoverForRom(context, rom, key, forceRefresh)?.let { return@withContext it }
        null
    }

    private suspend fun fetchSgwCoverForRom(
        context: Context,
        rom: RomEntry,
        key: String,
        forceRefresh: Boolean,
    ): String? {
        if (!forceRefresh) {
            val failAt = failedSgw[key]
            if (failAt != null && (System.currentTimeMillis() - failAt) < 10L * 60 * 1000) {
                return null
            }
        }

        var snapshot = SgwCatalogRepository.snapshot.value
        if (snapshot.allMainGames.isEmpty() && snapshot.translations.isEmpty()) {
            val now = System.currentTimeMillis()
            if (forceRefresh || now - sgwCatalogWarmupAtMs > 10L * 60 * 1000) {
                sgwCatalogWarmupMutex.withLock {
                    snapshot = SgwCatalogRepository.snapshot.value
                    val checkNow = System.currentTimeMillis()
                    if (snapshot.allMainGames.isEmpty() && snapshot.translations.isEmpty() &&
                        (forceRefresh || checkNow - sgwCatalogWarmupAtMs > 10L * 60 * 1000)
                    ) {
                        sgwCatalogWarmupAtMs = checkNow
                        runCatching {
                            snapshot = SgwCatalogRepository.refreshCatalog(
                                localRoms = SpectrumPrefs.getCachedRoms(),
                                forceRefresh = false,
                            )
                        }
                    }
                }
            }
        }

        val allEntries = (snapshot.allMainGames + snapshot.translations)
            .filter { !it.coverUrl.isNullOrBlank() }
        if (allEntries.isEmpty()) {
            failedSgw[key] = System.currentTimeMillis()
            return null
        }

        val installedMeta = SpectrumPrefs.getSgwInstalledMeta()[rom.uriString]
        val romMd5 = rom.md5.trim().lowercase(Locale.ROOT)
        val romCrcHex = if (rom.crc32 != 0L) String.format(Locale.ROOT, "%08x", rom.crc32 and 0xFFFFFFFFL) else ""
        val romNormTitles = buildTitleCandidates(rom)
            .map { SgwVersionMatcher.normalizeTitle(it) }
            .filter { it.isNotBlank() }
            .toSet()

        val matched: SgwGameEntry? = installedMeta?.gameId?.takeIf { it > 0 }?.let { gid ->
            allEntries.firstOrNull { it.id == gid }
        } ?: romMd5.takeIf { it.isNotBlank() }?.let { md5 ->
            allEntries.firstOrNull { it.md5?.trim()?.lowercase(Locale.ROOT) == md5 }
        } ?: romCrcHex.takeIf { it.isNotBlank() }?.let { crc ->
            allEntries.firstOrNull { it.crc?.trim()?.lowercase(Locale.ROOT) == crc }
        } ?: romNormTitles.takeIf { it.isNotEmpty() }?.let { norms ->
            allEntries.firstOrNull {
                it.platform.toSpectrumSystem() == rom.spectrumSystem && it.normalizedTitle in norms
            } ?: allEntries.firstOrNull { it.normalizedTitle in norms }
        }

        val coverUrl = matched?.coverUrl?.takeIf { it.isNotBlank() }
        if (coverUrl != null) {
            val file = cacheSgwCoverForRom(context, rom, coverUrl)
            if (file != null && file.isFile && file.length() > 128L) {
                return file.absolutePath
            }
        }

        failedSgw[key] = System.currentTimeMillis()
        return null
    }

    private suspend fun fetchLibretroBoxArt(
        context: Context,
        rom: RomEntry,
        key: String,
        forceRefresh: Boolean,
    ): String? {
        if (!forceRefresh) {
            val failAt = failedLibretro[key]
            if (failAt != null && (System.currentTimeMillis() - failAt) < 10L * 60 * 1000) {
                return null
            }
        }
        val dest = File(libretroCacheDir(context), "$key.png")
        val repos = reposForSystem(rom.spectrumSystem)
        val candidates = buildTitleCandidates(rom)

        for (repo in repos) {
            val indexEntries = ensureRepoIndex(context, repo, forceRefresh)
            if (indexEntries.isNotEmpty()) {
                val matches = findTopIndexMatches(repo, candidates, indexEntries, emptyList(), limit = 4)
                for (match in matches) {
                    for (url in buildImageUrls(repo, match.fileName, match.folder)) {
                        if (downloadToFile(url, dest)) return dest.absolutePath
                    }
                }
            }
            if (!forceRefresh && repo == REPO_ZX_SPECTRUM) {
                val onlineEntries = ensureOnlineRepoIndex(context, repo)
                if (onlineEntries.isNotEmpty()) {
                    val onlineMatches = findTopIndexMatches(
                        repo = repo,
                        candidates = candidates,
                        entries = onlineEntries,
                        preferredRegions = emptyList(),
                        limit = 4,
                        exactMapOverride = onlineExactIndexMap[repo].orEmpty(),
                    )
                    for (match in onlineMatches) {
                        for (url in buildImageUrls(repo, match.fileName, match.folder)) {
                            if (downloadToFile(url, dest)) return dest.absolutePath
                        }
                    }
                }
            }
        }

        // Direct fast CDN probe if GitHub index wasn't available or didn't contain title
        val probeNames = buildDirectProbeNames(candidates)
        for (repo in repos) {
            for (folder in listOf("Named_Boxarts", "Named_Titles", "Named_Snaps")) {
                for (title in probeNames) {
                    val sanitized = sanitizeLibretroFileName(title)
                    if (sanitized.isBlank()) continue
                    for (url in buildImageUrls(repo, "$sanitized.png", folder)) {
                        if (downloadToFile(url, dest)) return dest.absolutePath
                    }
                }
            }
        }

        failedLibretro[key] = System.currentTimeMillis()
        return null
    }

    private suspend fun fetchRaBoxArt(
        context: Context,
        rom: RomEntry,
        key: String,
        forceRefresh: Boolean,
    ): String? {
        if (rom.md5.isBlank()) return null
        if (!forceRefresh) {
            val failAt = failedRa[key]
            if (failAt != null && (System.currentTimeMillis() - failAt) < 15L * 60 * 1000) {
                return null
            }
        }
        val raUrl = RetroAchievementsClient.resolveGameBoxArtUrl(context, rom.md5)
        if (!raUrl.isNullOrBlank()) {
            val dest = File(raCacheDir(context), "$key.png")
            if (downloadToFile(raUrl, dest)) {
                return dest.absolutePath
            }
        }
        failedRa[key] = System.currentTimeMillis()
        return null
    }

    private suspend fun downloadToFile(
        url: String,
        dest: File,
        httpClient: OkHttpClient = client,
    ): Boolean {
        return coverDownloadSemaphore.withPermit {
            val maxAttempts = 2
            for (attempt in 0 until maxAttempts) {
                var retryable = false
                val ok = runCatching {
                    val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
                    httpClient.newCall(req).execute().use { resp ->
                        val code = resp.code
                        if (code == 404 || code == 410) {
                            return@use false
                        }
                        if (code == 408 || code == 429 || code in 500..599) {
                            retryable = true
                            return@use false
                        }
                        if (!resp.isSuccessful) return@use false
                        val ctype = resp.header("Content-Type").orEmpty().lowercase(Locale.ROOT)
                        if ("text/html" in ctype || "application/json" in ctype) {
                            return@use false
                        }
                        val bytes = resp.body?.bytes() ?: return@use false
                        if (!isValidImageBytes(bytes)) return@use false
                        dest.parentFile?.mkdirs()
                        val tmp = File(dest.parentFile, "${dest.name}.tmp")
                        FileOutputStream(tmp).use { it.write(bytes) }
                        if (!tmp.renameTo(dest)) {
                            tmp.copyTo(dest, overwrite = true)
                            tmp.delete()
                        }
                        true
                    }
                }.getOrElse { err ->
                    retryable = err is IOException
                    Log.d(TAG, "Cover download failed for $url: ${err.message}")
                    false
                }
                if (ok) return@withPermit true
                if (!retryable || attempt + 1 >= maxAttempts) break
                delay(220L * (attempt + 1))
            }
            false
        }
    }

    private fun isValidImageBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 64) return false
        val b0 = bytes[0].toInt() and 0xFF
        val b1 = bytes[1].toInt() and 0xFF
        val b2 = bytes[2].toInt() and 0xFF
        val b3 = bytes[3].toInt() and 0xFF
        val isPng = (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47)
        val isJpg = (b0 == 0xFF && b1 == 0xD8 && b2 == 0xFF)
        val isGif = (b0 == 0x47 && b1 == 0x49 && b2 == 0x46 && b3 == 0x38)
        val isWebp = bytes.size >= 12 &&
            b0 == 0x52 && b1 == 0x49 && b2 == 0x46 && b3 == 0x46 &&
            (bytes[8].toInt() and 0xFF) == 0x57 && (bytes[9].toInt() and 0xFF) == 0x45 &&
            (bytes[10].toInt() and 0xFF) == 0x42 && (bytes[11].toInt() and 0xFF) == 0x50
        return isPng || isJpg || isGif || isWebp
    }

    private suspend fun ensureRepoIndex(
        context: Context,
        repo: String,
        forceRefresh: Boolean,
    ): List<IndexEntry> {
        if (!forceRefresh) {
            repoIndexCache[repo]?.let { return it }
        }
        val mutex = repoMutexes.getOrPut(repo) { Mutex() }
        return mutex.withLock {
            if (!forceRefresh) {
                repoIndexCache[repo]?.let { return@withLock it }
            }
            val file = indexFileForRepo(context, repo)
            val isFresh = file.isFile && file.length() > 64L &&
                (System.currentTimeMillis() - file.lastModified() < INDEX_TTL_MS)

            val bundledAsset = when (repo) {
                REPO_ZX_SPECTRUM -> "boxart_index/zx.txt"
                else -> null
            }

            val rawLines: List<String> = if (!forceRefresh && isFresh) {
                runCatching { file.readLines() }.getOrDefault(emptyList())
            } else {
                val assetLines = if (!forceRefresh && bundledAsset != null) {
                    runCatching {
                        context.assets.open(bundledAsset).bufferedReader(Charsets.UTF_8).use { it.readLines() }
                    }.onFailure { Log.w(TAG, "Bundled index missing for $repo: ${it.message}") }.getOrNull()
                } else {
                    null
                }
                if (!assetLines.isNullOrEmpty()) {
                    assetLines
                } else {
                    val lastFail = failedRepoFetch[repo]
                    if (!forceRefresh && lastFail != null && (System.currentTimeMillis() - lastFail) < 10L * 60 * 1000) {
                        runCatching { if (file.isFile) file.readLines() else emptyList() }.getOrDefault(emptyList())
                    } else {
                        val fetched = fetchGithubRepoTree(repo)
                        if (fetched.isNotEmpty()) {
                            runCatching { file.writeText(fetched.joinToString("\n")) }
                            fetched
                        } else {
                            failedRepoFetch[repo] = System.currentTimeMillis()
                            val fallbackFile = runCatching { if (file.isFile) file.readLines() else emptyList() }.getOrDefault(emptyList())
                            if (fallbackFile.isNotEmpty() || bundledAsset == null) {
                                fallbackFile
                            } else {
                                runCatching {
                                    context.assets.open(bundledAsset).bufferedReader(Charsets.UTF_8).use { it.readLines() }
                                }.getOrDefault(emptyList())
                            }
                        }
                    }
                }
            }

            if (rawLines.isEmpty()) return@withLock emptyList()

            val (parsed, exactMap) = parseIndexLines(rawLines)
            repoIndexCache[repo] = parsed
            exactIndexMap[repo] = exactMap
            parsed
        }
    }

    private suspend fun ensureOnlineRepoIndex(
        context: Context,
        repo: String,
    ): List<IndexEntry> {
        onlineRepoIndexCache[repo]?.let { return it }
        val mutex = repoMutexes.getOrPut("online_$repo") { Mutex() }
        return mutex.withLock {
            onlineRepoIndexCache[repo]?.let { return@withLock it }
            val file = indexFileForRepo(context, repo)
            val isFresh = file.isFile && file.length() > 64L &&
                (System.currentTimeMillis() - file.lastModified() < INDEX_TTL_MS)

            val rawLines: List<String> = if (isFresh) {
                runCatching { file.readLines() }.getOrDefault(emptyList())
            } else {
                val lastFail = failedRepoFetch[repo]
                if (lastFail != null && (System.currentTimeMillis() - lastFail) < 10L * 60 * 1000) {
                    runCatching { if (file.isFile) file.readLines() else emptyList() }.getOrDefault(emptyList())
                } else {
                    val fetched = fetchGithubRepoTree(repo)
                    if (fetched.isNotEmpty()) {
                        runCatching { file.writeText(fetched.joinToString("\n")) }
                        fetched
                    } else {
                        failedRepoFetch[repo] = System.currentTimeMillis()
                        runCatching { if (file.isFile) file.readLines() else emptyList() }.getOrDefault(emptyList())
                    }
                }
            }

            if (rawLines.isEmpty()) return@withLock emptyList()
            val (parsed, exactMap) = parseIndexLines(rawLines)
            onlineRepoIndexCache[repo] = parsed
            onlineExactIndexMap[repo] = exactMap
            parsed
        }
    }

    private fun parseIndexLines(rawLines: List<String>): Pair<List<IndexEntry>, Map<String, List<IndexEntry>>> {
        val parsed = ArrayList<IndexEntry>(rawLines.size)
        val exactMap = HashMap<String, MutableList<IndexEntry>>(rawLines.size)
        for (rawLine in rawLines) {
            val line = rawLine.trim()
            if (line.isEmpty() || !line.endsWith(".png", ignoreCase = true)) continue
            val sep = line.indexOf('/')
            val folder: String
            val fileName: String
            if (sep > 0 && sep < line.length - 1) {
                folder = line.substring(0, sep)
                fileName = line.substring(sep + 1)
            } else {
                folder = "Named_Boxarts"
                fileName = line
            }
            val norm = normalizeTitle(fileName.substringBeforeLast('.'))
            if (norm.isBlank()) continue
            val entry = IndexEntry(
                folder = folder,
                fileName = fileName,
                normalized = norm,
                tokens = norm.split(' ').filter { it.isNotBlank() }.toSet(),
                regionScore = scoreFolderAndFile(folder, fileName),
            )
            parsed += entry
            exactMap.getOrPut(norm) { ArrayList(2) }.add(entry)
        }
        return parsed to exactMap
    }

    private fun fetchGithubRepoTree(repo: String): List<String> {
        val thumbnailsRepo = repo.replace("_", "%20")
        val folders = listOf("Named_Boxarts", "Named_Titles", "Named_Snaps")

        // 1. Try jsDelivr package tree API (fast CDN mirror without GitHub API rate limits)
        runCatching {
            val jsdUrl = "https://data.jsdelivr.com/v1/packages/gh/libretro-thumbnails/$repo@master?structure=flat"
            val req = Request.Builder()
                .url(jsdUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string()
                    val tree = body?.let { JSONObject(it).optJSONArray("files") }
                    if (tree != null) {
                        val results = ArrayList<String>(tree.length() / 2)
                        for (i in 0 until tree.length()) {
                            val p = tree.optJSONObject(i)?.optString("name", "").orEmpty().removePrefix("/")
                            if (folders.any { p.startsWith("$it/") } && p.endsWith(".png", ignoreCase = true)) {
                                results += p
                            }
                        }
                        if (results.isNotEmpty()) return results
                    }
                }
            }
        }.onFailure { Log.d(TAG, "jsDelivr tree fetch failed for $repo: ${it.message}") }

        // 2. Try thumbnails.libretro.com HTML directory listing
        runCatching {
            val results = ArrayList<String>()
            val hrefRegex = Regex("""href="([^"]+\.png)"""", RegexOption.IGNORE_CASE)
            val url = "https://thumbnails.libretro.com/$thumbnailsRepo/Named_Boxarts/"
            val req = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val html = resp.body?.string().orEmpty()
                    for (m in hrefRegex.findAll(html)) {
                        val rawHref = m.groupValues[1].substringAfterLast('/').substringBefore('?')
                        val decoded = runCatching { java.net.URLDecoder.decode(rawHref, "UTF-8") }.getOrDefault(rawHref)
                        if (decoded.endsWith(".png", ignoreCase = true)) {
                            results += "Named_Boxarts/$decoded"
                        }
                    }
                }
            }
            if (results.isNotEmpty()) return results
        }.onFailure { Log.d(TAG, "Libretro directory fetch failed for $repo: ${it.message}") }

        // 3. GitHub API tree fallback
        val url = "https://api.github.com/repos/libretro-thumbnails/$repo/git/trees/master?recursive=1"
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/vnd.github.v3+json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string() ?: return@use emptyList()
                val root = JSONObject(body)
                val tree = root.optJSONArray("tree") ?: return@use emptyList()
                val results = ArrayList<String>(tree.length() / 2)
                for (i in 0 until tree.length()) {
                    val obj = tree.optJSONObject(i) ?: continue
                    val path = obj.optString("path", "")
                    if ((path.startsWith("Named_Boxarts/") ||
                            path.startsWith("Named_Titles/") ||
                            path.startsWith("Named_Snaps/")) &&
                        path.endsWith(".png", ignoreCase = true)
                    ) {
                        results += path
                    }
                }
                results
            }
        }.getOrElse {
            Log.d(TAG, "GitHub tree fetch failed for $repo: ${it.message}")
            emptyList()
        }
    }

    private fun findTopIndexMatches(
        repo: String,
        candidates: List<String>,
        entries: List<IndexEntry>,
        preferredRegions: List<String>,
        limit: Int = 4,
        exactMapOverride: Map<String, List<IndexEntry>>? = null,
    ): List<IndexEntry> {
        val exactMap = exactMapOverride ?: exactIndexMap[repo].orEmpty()
        val normCandidates = candidates.map { normalizeTitle(it) }.filter { it.isNotBlank() }.distinct()
        val exactMatches = LinkedHashSet<IndexEntry>()
        for (norm in normCandidates) {
            val bucket = exactMap[norm]
            if (!bucket.isNullOrEmpty()) {
                bucket.sortedByDescending {
                    it.regionScore + regionBonusForSgw(it.fileName, preferredRegions)
                }.forEach { exactMatches.add(it) }
            }
        }
        if (exactMatches.isNotEmpty()) {
            return exactMatches.take(limit)
        }

        val queryTokensList = normCandidates.map { it.split(' ').filter { t -> t.isNotBlank() }.toSet() }
            .filter { it.isNotEmpty() }
        if (queryTokensList.isEmpty()) return emptyList()

        val scored = ArrayList<Pair<IndexEntry, Double>>()
        for (entry in entries) {
            if (entry.tokens.isEmpty()) continue
            var maxForEntry = 0.0
            for (qTokens in queryTokensList) {
                val intersection = qTokens.intersect(entry.tokens).size
                if (intersection == 0) continue
                val union = qTokens.union(entry.tokens).size
                val jaccard = intersection.toDouble() / union.toDouble()
                val bonus = ((entry.regionScore + regionBonusForSgw(entry.fileName, preferredRegions)) * 0.005)
                    .coerceAtMost(0.08)
                val total = jaccard + bonus
                if (total > maxForEntry) {
                    maxForEntry = total
                }
            }
            if (maxForEntry > FUZZY_MATCH_THRESHOLD) {
                scored += entry to maxForEntry
            }
        }
        return scored.sortedByDescending { it.second }.map { it.first }.distinct().take(limit)
    }

    private fun regionBonusForSgw(fileName: String, preferredRegions: List<String>): Int {
        if (preferredRegions.isEmpty()) return 0
        val upperRegions = preferredRegions.map { it.trim().uppercase(Locale.ROOT) }
        var bonus = 0
        for (reg in upperRegions) {
            when {
                reg in setOf("US", "USA") && fileName.contains("(USA", ignoreCase = true) -> bonus += 4
                reg in setOf("EU", "EUR") && fileName.contains("(Europe", ignoreCase = true) -> bonus += 4
                reg in setOf("JP", "JPN") && fileName.contains("(Japan", ignoreCase = true) -> bonus += 4
                reg in setOf("RU", "RUS", "WW", "WORLD") -> {
                    // Never drop [US]/[EU] boxarts for [RU]/[WW] entries; boost available Western/World releases
                    if (fileName.contains("(Europe", ignoreCase = true)) bonus += 3
                    else if (fileName.contains("(World", ignoreCase = true)) bonus += 3
                    else if (fileName.contains("(USA", ignoreCase = true)) bonus += 2
                }
            }
        }
        return bonus
    }

    private fun buildTitleCandidatesForQuery(rawTitle: String): List<String> {
        val list = ArrayList<String>(6)
        val trimmed = rawTitle.trim()
        val stripped = rawTitle.replace(Regex("""\[[^]]*]|\([^)]*\)"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (stripped.isNotBlank()) list += stripped
        if (trimmed.isNotBlank() && trimmed != stripped) list += trimmed
        if (stripped.contains(" - ")) list += stripped.substringBefore(" - ").trim()
        if (stripped.contains(": ")) list += stripped.replace(": ", " - ")
        for (base in list.toList()) {
            if (base.startsWith("The ", ignoreCase = true)) {
                list += "${base.substring(4).trim()}, The"
            } else if (base.endsWith(", The", ignoreCase = true)) {
                list += "The ${base.dropLast(5).trim()}"
            }
        }
        return list.filter { it.isNotBlank() }.distinct()
    }

    private fun buildDirectProbeNames(candidates: List<String>): List<String> {
        val out = LinkedHashSet<String>()
        for (base in candidates.take(3)) {
            out += base
            out += "$base (Europe)"
            out += "$base (USA)"
            out += "$base (World)"
        }
        return out.toList()
    }

    private fun buildTitleCandidates(rom: RomEntry): List<String> {
        val list = ArrayList<String>(6)
        val clean = rom.cleanTitleBeforeYear.trim()
        val display = rom.displayTitle.trim()
        val stripped = cleanSearchQuery(rom.displayTitle)
        if (clean.isNotBlank()) list += clean
        if (display.isNotBlank() && display != clean) list += display
        if (stripped.isNotBlank()) list += stripped
        // Move trailing ", The" / ", A"
        for (base in list.toList()) {
            if (base.startsWith("The ", ignoreCase = true)) {
                list += "${base.substring(4).trim()}, The"
            } else if (base.endsWith(", The", ignoreCase = true)) {
                list += "The ${base.dropLast(5).trim()}"
            }
        }
        return list.distinct()
    }

    private fun scoreFolderAndFile(folder: String, fileName: String): Int {
        var score = when (folder) {
            "Named_Boxarts" -> 10
            "Named_Titles" -> 6
            "Named_Snaps" -> 3
            else -> 1
        }
        if (fileName.contains("(Europe)", ignoreCase = true) || fileName.contains("(World)", ignoreCase = true)) {
            score += 3
        } else if (fileName.contains("(USA)", ignoreCase = true)) {
            score += 2
        }
        return score
    }

    private fun normalizeTitle(raw: String): String {
        val noBrackets = raw.replace(Regex("""\[[^\]]*]|\([^)]*\)"""), " ")
        val deAccented = Normalizer.normalize(noBrackets, Normalizer.Form.NFD)
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
        return deAccented
            .lowercase(Locale.ROOT)
            .replace('&', ' ')
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun sanitizeLibretroFileName(name: String): String =
        name.replace('&', '_')
            .replace('/', '_')
            .replace(':', '_')
            .replace('*', '_')
            .replace('?', '_')
            .replace('"', '_')
            .replace('<', '_')
            .replace('>', '_')
            .replace('|', '_')
            .trim()

    fun clearAllCache(context: Context): Int {
        var count = 0
        listOf(libretroCacheDir(context), raCacheDir(context), sgwCoverCacheDir(context)).forEach { dir ->
            dir.listFiles()?.forEach { f ->
                if (f.isFile && f.delete()) count++
            }
        }
        repoIndexCache.clear()
        exactIndexMap.clear()
        onlineRepoIndexCache.clear()
        onlineExactIndexMap.clear()
        failedRepoFetch.clear()
        failedLibretro.clear()
        failedRa.clear()
        failedSgw.clear()
        SpectrumPrefs.coverCacheGenState.value++
        return count
    }

    fun clearAllCachedCovers(context: Context): Int = clearAllCache(context)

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
