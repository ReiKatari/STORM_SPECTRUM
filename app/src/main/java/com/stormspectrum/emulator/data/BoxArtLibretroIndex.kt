package com.stormspectrum.emulator.data

import android.content.Context
import android.util.Log
import com.stormspectrum.emulator.model.RomEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale

internal data class BoxArtIndexEntry(
    val folder: String,
    val fileName: String,
    val normalized: String,
    val tokens: Set<String>,
    val regionScore: Int,
)

private const val FUZZY_MATCH_THRESHOLD = 0.56
private const val INDEX_TTL_MS = 7L * 24 * 60 * 60 * 1000

internal suspend fun BoxArtRepository.downloadToFile(
    url: String,
    dest: File,
    httpClient: OkHttpClient = client,
): Boolean {
    return coverDownloadSemaphore.withPermit {
        val maxAttempts = 2
        for (attempt in 0 until maxAttempts) {
            var retryable = false
            val ok = runCatching {
                val req = Request.Builder().url(url).header("User-Agent", BoxArtRepository.USER_AGENT).build()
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
                Log.d(BoxArtRepository.TAG, "Cover download failed for $url: ${err.message}")
                false
            }
            if (ok) return@withPermit true
            if (!retryable || attempt + 1 >= maxAttempts) break
            delay(220L * (attempt + 1))
        }
        false
    }
}

internal fun isValidImageBytes(bytes: ByteArray): Boolean {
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

internal suspend fun BoxArtRepository.ensureRepoIndex(
    context: Context,
    repo: String,
    forceRefresh: Boolean,
): List<BoxArtIndexEntry> {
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
            BoxArtRepository.REPO_ZX_SPECTRUM -> "boxart_index/zx.txt"
            else -> null
        }

        val rawLines: List<String> = if (!forceRefresh && isFresh) {
            runCatching { file.readLines() }.getOrDefault(emptyList())
        } else {
            val assetLines = if (!forceRefresh && bundledAsset != null) {
                runCatching {
                    context.assets.open(bundledAsset).bufferedReader(Charsets.UTF_8).use { it.readLines() }
                }.onFailure { Log.w(BoxArtRepository.TAG, "Bundled index missing for $repo: ${it.message}") }.getOrNull()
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

internal suspend fun BoxArtRepository.ensureOnlineRepoIndex(
    context: Context,
    repo: String,
): List<BoxArtIndexEntry> {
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

private fun parseIndexLines(rawLines: List<String>): Pair<List<BoxArtIndexEntry>, Map<String, List<BoxArtIndexEntry>>> {
    val parsed = ArrayList<BoxArtIndexEntry>(rawLines.size)
    val exactMap = HashMap<String, MutableList<BoxArtIndexEntry>>(rawLines.size)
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
        val norm = normalizeBoxArtTitle(fileName.substringBeforeLast('.'))
        if (norm.isBlank()) continue
        val entry = BoxArtIndexEntry(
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

internal fun BoxArtRepository.fetchGithubRepoTree(repo: String): List<String> {
    val thumbnailsRepo = repo.replace("_", "%20")
    val folders = listOf("Named_Boxarts", "Named_Titles", "Named_Snaps")

    // 1. Try jsDelivr package tree API (fast CDN mirror without GitHub API rate limits)
    runCatching {
        val jsdUrl = "https://data.jsdelivr.com/v1/packages/gh/libretro-thumbnails/$repo@master?structure=flat"
        val req = Request.Builder()
            .url(jsdUrl)
            .header("User-Agent", BoxArtRepository.USER_AGENT)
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
    }.onFailure { Log.d(BoxArtRepository.TAG, "jsDelivr tree fetch failed for $repo: ${it.message}") }

    // 2. Try thumbnails.libretro.com HTML directory listing
    runCatching {
        val results = ArrayList<String>()
        val hrefRegex = Regex("href=\"([^\"]+\\.png)\"", RegexOption.IGNORE_CASE)
        val url = "https://thumbnails.libretro.com/$thumbnailsRepo/Named_Boxarts/"
        val req = Request.Builder().url(url).header("User-Agent", BoxArtRepository.USER_AGENT).build()
        client.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) {
                val html = resp.body?.string().orEmpty()
                for (m in hrefRegex.findAll(html)) {
                    val rawHref = m.groupValues[1].substringAfterLast('/').substringBefore('?')
                    val decoded = runCatching { URLDecoder.decode(rawHref, "UTF-8") }.getOrDefault(rawHref)
                    if (decoded.endsWith(".png", ignoreCase = true)) {
                        results += "Named_Boxarts/$decoded"
                    }
                }
            }
        }
        if (results.isNotEmpty()) return results
    }.onFailure { Log.d(BoxArtRepository.TAG, "Libretro directory fetch failed for $repo: ${it.message}") }

    // 3. GitHub API tree fallback
    val url = "https://api.github.com/repos/libretro-thumbnails/$repo/git/trees/master?recursive=1"
    return runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", BoxArtRepository.USER_AGENT)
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
        Log.d(BoxArtRepository.TAG, "GitHub tree fetch failed for $repo: ${it.message}")
        emptyList()
    }
}

internal fun BoxArtRepository.findTopIndexMatches(
    repo: String,
    candidates: List<String>,
    entries: List<BoxArtIndexEntry>,
    preferredRegions: List<String>,
    limit: Int = 4,
    exactMapOverride: Map<String, List<BoxArtIndexEntry>>? = null,
): List<BoxArtIndexEntry> {
    val exactMap = exactMapOverride ?: exactIndexMap[repo].orEmpty()
    val normCandidates = candidates.map { normalizeBoxArtTitle(it) }.filter { it.isNotBlank() }.distinct()
    val exactMatches = LinkedHashSet<BoxArtIndexEntry>()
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

    val scored = ArrayList<Pair<BoxArtIndexEntry, Double>>()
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

internal fun buildBoxArtTitleCandidatesForQuery(rawTitle: String): List<String> {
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

internal fun buildBoxArtDirectProbeNames(candidates: List<String>): List<String> {
    val out = LinkedHashSet<String>()
    for (base in candidates.take(3)) {
        out += base
        out += "$base (Europe)"
        out += "$base (USA)"
        out += "$base (World)"
    }
    return out.toList()
}

internal fun buildBoxArtTitleCandidates(rom: RomEntry): List<String> {
    val list = ArrayList<String>(6)
    val clean = rom.cleanTitleBeforeYear.trim()
    val display = rom.displayTitle.trim()
    val stripped = BoxArtRepository.cleanSearchQuery(rom.displayTitle)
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

private fun normalizeBoxArtTitle(raw: String): String {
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

internal fun sanitizeLibretroBoxArtFileName(name: String): String =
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

internal fun encodeBoxArtPathSegment(name: String): String {
    return runCatching {
        URI(null, null, "/$name", null).rawPath.removePrefix("/")
    }.getOrElse {
        URLEncoder.encode(Normalizer.normalize(name, Normalizer.Form.NFC), "UTF-8")
            .replace("+", "%20")
            .replace("%28", "(")
            .replace("%29", ")")
    }
}
