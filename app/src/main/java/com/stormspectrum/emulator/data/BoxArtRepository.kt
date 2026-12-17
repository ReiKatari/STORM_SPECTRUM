package com.stormspectrum.emulator.data

import android.content.Context
import android.net.Uri
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.sgw.SgwApiClient
import com.stormspectrum.emulator.sgw.SgwCatalogRepository
import com.stormspectrum.emulator.sgw.SgwGameEntry
import com.stormspectrum.emulator.sgw.SgwSmartDns
import com.stormspectrum.emulator.sgw.SgwVersionMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File
import java.io.FileOutputStream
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
    internal const val TAG = "BoxArtRepository"
    internal const val USER_AGENT = "STORM-SPECTRUM/1.8.1 (Android)"
    private const val MAX_CONCURRENT_COVER_DOWNLOADS = 6

    internal const val REPO_ZX_SPECTRUM = "Sinclair_-_ZX_Spectrum"
    private const val REPO_ZX_SPECTRUM_PLUS3 = "Sinclair_-_ZX_Spectrum"
    private const val REPO_ZX81 = "Sinclair_-_ZX_81"
    private const val REPO_QL = "Sinclair_-_ZX_Spectrum"
    private const val REPO_SAM_COUPE = "Sinclair_-_ZX_Spectrum"

    internal val client: OkHttpClient by lazy {
        SgwSmartDns.createFastHttpClient(
            connectTimeoutSec = 8L,
            readTimeoutSec = 15L,
            writeTimeoutSec = 15L,
            callTimeoutSec = 20L,
            maxRequestsPerHost = 12,
        )
    }
    internal val coverDownloadSemaphore = Semaphore(MAX_CONCURRENT_COVER_DOWNLOADS)

    internal val repoMutexes = ConcurrentHashMap<String, Mutex>()
    internal val repoIndexCache = ConcurrentHashMap<String, List<BoxArtIndexEntry>>()
    internal val exactIndexMap = ConcurrentHashMap<String, Map<String, List<BoxArtIndexEntry>>>()
    internal val onlineRepoIndexCache = ConcurrentHashMap<String, List<BoxArtIndexEntry>>()
    internal val onlineExactIndexMap = ConcurrentHashMap<String, Map<String, List<BoxArtIndexEntry>>>()
    internal val failedRepoFetch = ConcurrentHashMap<String, Long>()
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

    internal fun indexFileForRepo(context: Context, repo: String): File {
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
        val encoded = encodeBoxArtPathSegment(fileName)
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
        val titleVariants = buildBoxArtTitleCandidatesForQuery(title)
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

        val probeCandidates = buildBoxArtDirectProbeNames(titleVariants)
        for (repo in repos) {
            for (folder in listOf("Named_Boxarts", "Named_Titles", "Named_Snaps")) {
                for (name in probeCandidates) {
                    val sanitized = sanitizeLibretroBoxArtFileName(name)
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
        val romNormTitles = buildBoxArtTitleCandidates(rom)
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
        val candidates = buildBoxArtTitleCandidates(rom)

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
        val probeNames = buildBoxArtDirectProbeNames(candidates)
        for (repo in repos) {
            for (folder in listOf("Named_Boxarts", "Named_Titles", "Named_Snaps")) {
                for (title in probeNames) {
                    val sanitized = sanitizeLibretroBoxArtFileName(title)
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

    fun cleanSearchQuery(raw: String): String =
        raw.replace(Regex("""\[[^\]]*]|\([^)]*\)"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .lowercase(Locale.ROOT)
}
