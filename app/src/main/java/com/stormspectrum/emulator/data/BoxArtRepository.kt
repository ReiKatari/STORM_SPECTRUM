package com.stormspectrum.emulator.data

import android.content.Context
import android.net.Uri
import android.util.Log
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.sgw.SgwApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Multi-source boxart repository (STORM DS 2.2.0 parity):
 * 1. Libretro Thumbnails via cached GitHub directory tree index + fuzzy title match
 *    across Sinclair ZX Spectrum, +3, ZX81, QL, MGT SAM Coupe (raw + jsDelivr + Fastly CDNs).
 * 2. RetroAchievements official boxart / title art via independent toggle.
 * 3. Custom user-selected cover image & STORM GAMES WORLD cached covers.
 */
object BoxArtRepository {
    private const val TAG = "BoxArtRepository"
    private const val USER_AGENT = "STORM-SPECTRUM/1.4.0 (Android)"
    private const val FUZZY_MATCH_THRESHOLD = 0.56
    private const val INDEX_TTL_MS = 7L * 24 * 60 * 60 * 1000

    private const val REPO_ZX_SPECTRUM = "Sinclair_-_ZX_Spectrum"
    private const val REPO_ZX_SPECTRUM_PLUS3 = "Sinclair_-_ZX_Spectrum_+3"
    private const val REPO_ZX81 = "Sinclair_-_ZX_81"
    private const val REPO_QL = "Sinclair_-_QL"
    private const val REPO_SAM_COUPE = "MGT_-_SAM_Coupe"

    private data class IndexEntry(
        val folder: String,
        val fileName: String,
        val normalized: String,
        val tokens: Set<String>,
        val regionScore: Int,
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val repoMutexes = ConcurrentHashMap<String, Mutex>()
    private val repoIndexCache = ConcurrentHashMap<String, List<IndexEntry>>()
    private val exactIndexMap = ConcurrentHashMap<String, Map<String, List<IndexEntry>>>()
    private val failedRepoFetch = ConcurrentHashMap<String, Long>()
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
        SpectrumSystem.SINCLAIR_QL -> listOf(REPO_QL)
        SpectrumSystem.SAM_COUPE -> listOf(REPO_SAM_COUPE, REPO_ZX_SPECTRUM)
        SpectrumSystem.JUPITER_ACE -> listOf(REPO_ZX81, REPO_ZX_SPECTRUM)
        SpectrumSystem.ZX_SPECTRUM,
        SpectrumSystem.ZX_SPECTRUM_NEXT,
        SpectrumSystem.PENTAGON,
        SpectrumSystem.SCORPION,
        SpectrumSystem.ATM_TURBO -> listOf(REPO_ZX_SPECTRUM, REPO_ZX_SPECTRUM_PLUS3)
    }

    private fun buildImageUrls(repo: String, fileName: String, folder: String = "Named_Boxarts"): List<String> {
        val encoded = encodePathSegment(fileName)
        return listOf(
            "https://cdn.jsdelivr.net/gh/libretro-thumbnails/$repo@master/$folder/$encoded",
            "https://fastly.jsdelivr.net/gh/libretro-thumbnails/$repo@master/$folder/$encoded",
            "https://raw.githubusercontent.com/libretro-thumbnails/$repo/master/$folder/$encoded",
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
        if (!explicitCoverUrl.isNullOrBlank()) {
            val safeKey = "${system.name.lowercase()}_${cleanSearchQuery(title).hashCode()}_${regions.joinToString("_")}"
                .replace(Regex("[^a-zA-Z0-9_-]"), "_")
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

    suspend fun cacheSgwCoverForRom(context: Context, rom: RomEntry, coverUrl: String): File? = withContext(Dispatchers.IO) {
        if (coverUrl.isBlank()) return@withContext null
        val dest = getSgwCoverFile(context, rom)
        if (dest.isFile && dest.length() > 0L) return@withContext dest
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
        null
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
                val match = findBestIndexMatch(repo, candidates, indexEntries)
                if (match != null) {
                    for (url in buildImageUrls(repo, match.fileName, match.folder)) {
                        if (downloadToFile(url, dest)) return dest.absolutePath
                    }
                }
            }
        }

        // Direct fast CDN probe if GitHub index wasn't available or didn't contain title
        val primaryRepo = repos.first()
        for (title in candidates.take(3)) {
            val sanitized = sanitizeLibretroFileName(title)
            for (folder in listOf("Named_Boxarts", "Named_Titles")) {
                for (url in buildImageUrls(primaryRepo, "$sanitized.png", folder)) {
                    if (downloadToFile(url, dest)) return dest.absolutePath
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

            val rawLines: List<String> = if (!forceRefresh && isFresh) {
                runCatching { file.readLines() }.getOrDefault(emptyList())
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
                        runCatching { if (file.isFile) file.readLines() else emptyList() }.getOrDefault(emptyList())
                    }
                }
            }

            if (rawLines.isEmpty()) return@withLock emptyList()

            val parsed = ArrayList<IndexEntry>(rawLines.size)
            val exactMap = HashMap<String, MutableList<IndexEntry>>(rawLines.size)
            for (line in rawLines) {
                val sep = line.indexOf('/')
                if (sep <= 0 || sep >= line.length - 1) continue
                val folder = line.substring(0, sep)
                val fileName = line.substring(sep + 1)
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
            repoIndexCache[repo] = parsed
            exactIndexMap[repo] = exactMap
            parsed
        }
    }

    private fun fetchGithubRepoTree(repo: String): List<String> {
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

    private fun findBestIndexMatch(
        repo: String,
        candidates: List<String>,
        entries: List<IndexEntry>,
    ): IndexEntry? {
        val exactMap = exactIndexMap[repo].orEmpty()
        val normCandidates = candidates.map { normalizeTitle(it) }.filter { it.isNotBlank() }.distinct()
        for (norm in normCandidates) {
            val exact = exactMap[norm]
            if (!exact.isNullOrEmpty()) {
                return exact.maxByOrNull { it.regionScore }
            }
        }

        val queryTokensList = normCandidates.map { it.split(' ').filter { t -> t.isNotBlank() }.toSet() }
            .filter { it.isNotEmpty() }
        if (queryTokensList.isEmpty()) return null

        var bestEntry: IndexEntry? = null
        var bestScore = FUZZY_MATCH_THRESHOLD
        for (entry in entries) {
            if (entry.tokens.isEmpty()) continue
            for (qTokens in queryTokensList) {
                val intersection = qTokens.intersect(entry.tokens).size
                if (intersection == 0) continue
                val union = qTokens.union(entry.tokens).size
                val jaccard = intersection.toDouble() / union.toDouble()
                val bonus = (entry.regionScore * 0.005).coerceAtMost(0.06)
                val total = jaccard + bonus
                if (total > bestScore) {
                    bestScore = total
                    bestEntry = entry
                }
            }
        }
        return bestEntry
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
        failedRepoFetch.clear()
        failedLibretro.clear()
        failedRa.clear()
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
