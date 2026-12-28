package com.stormspectrum.emulator.sgw

import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object SgwApiClient {
    const val BASE_URL = "https://stormgamesworld.ru"
    internal const val USER_AGENT = "STORM-SPECTRUM/1.8.1 (Android)"

    private val EM_EN_DASH_REGEX = Regex("""[\u2012\u2013\u2014\u2015]""")
    private val MOD_DIRECT_VERSION_REGEX = Regex("""(?i)^\s*(?:[vV]+\.?|ver\.?|rev\.?)?\s*(\d+(?:\.\d+)*(?:[a-zA-Z]{1,2})?)\s*$""")
    private val LEADING_TRANSLATION_PREFIX_REGEX = Regex("""(?i)^\s*(?:\u041f\u0435\u0440\u0435\u0432\u043e\u0434|\u041e\u0437\u0432\u0443\u0447\u043a\u0430)\s*:\s*""")
    private val DATE_DD_MM_YYYY_REGEX = Regex("""\b\d{2}\.\d{2}\.\d{4}\b""")

    internal data class ParsedModTranslation(
        val translator: String?,
        val version: String?,
        val rawInfo: String?,
    )

    internal data class ModEntryRaw(
        val name: String = "",
        val description: String = "",
        val type: String = "",
        val lang: String = "",
    )

    internal fun stripVersionPrefix(raw: String): String {
        return SgwVersionMatcher.stripVersionPrefix(raw)
    }

    internal fun isCoverConflictingWithRegions(coverUrl: String, regions: List<String>): Boolean {
        return isCoverConflictingWithRegionsImpl(coverUrl, regions)
    }

    internal fun stripHtmlTagsAndEntities(raw: String): String {
        return stripHtmlTagsAndEntitiesImpl(raw)
    }

    internal fun extractCodeNameAndSerialId(finalTitle: String): Pair<String?, String?> {
        return extractCodeNameAndSerialIdImpl(finalTitle)
    }

    internal fun parseModsTranslationInfo(modsArray: JSONArray?): ParsedModTranslation {
        if (modsArray == null || modsArray.length() == 0) {
            return ParsedModTranslation(null, null, null)
        }
        val entries = ArrayList<ModEntryRaw>(modsArray.length())
        for (i in 0 until modsArray.length()) {
            val modObj = modsArray.optJSONObject(i) ?: continue
            entries.add(
                ModEntryRaw(
                    name = optCleanStringStatic(modObj, "name"),
                    description = optCleanStringStatic(modObj, "description"),
                    type = optCleanStringStatic(modObj, "type"),
                    lang = optCleanStringStatic(modObj, "lang"),
                )
            )
        }
        return parseModsTranslationInfo(entries)
    }

    internal fun parseModsTranslationInfo(entries: List<ModEntryRaw>): ParsedModTranslation {
        if (entries.isEmpty()) {
            return ParsedModTranslation(null, null, null)
        }

        var legacyStubInfo: String? = null

        for (entry in entries) {
            val name = entry.name.trim()
            val desc = EM_EN_DASH_REGEX.replace(entry.description, "-").trim()
            val type = entry.type.trim()
            val lang = entry.lang.trim()

            val nameRelevant = name.contains("RUS", ignoreCase = true) ||
                name.contains("MOD", ignoreCase = true) ||
                name.contains("\u041f\u0435\u0440\u0435\u0432\u043e\u0434", ignoreCase = true) ||
                name.contains("\u041e\u0437\u0432\u0443\u0447\u043a\u0430", ignoreCase = true)
            val isLegacyRusStub = lang.equals("RUS", ignoreCase = true) ||
                lang.equals("RU", ignoreCase = true)

            if (!nameRelevant && desc.isBlank() && !isLegacyRusStub) {
                continue
            }

            if (desc.isBlank()) {
                if (isLegacyRusStub || nameRelevant) {
                    val stubLabel = name.ifBlank {
                        listOf(type, lang).filter { it.isNotBlank() }.joinToString(" ")
                    }
                    if (legacyStubInfo == null && stubLabel.isNotBlank()) {
                        legacyStubInfo = stubLabel
                    }
                }
                continue
            }

            val cleaned = LEADING_TRANSLATION_PREFIX_REGEX.replace(desc, "").trim()
            if (cleaned.isBlank()) continue

            val sep = when {
                cleaned.contains(" - ") -> " - "
                cleaned.contains("-") -> "-"
                else -> null
            }

            if (sep != null) {
                val sepIdx = cleaned.indexOf(sep)
                val translator = cleaned.substring(0, sepIdx).trim().takeIf { it.isNotBlank() }
                val afterSep = cleaned.substring(sepIdx + sep.length).trim()
                val openParenIdx = afterSep.indexOf('(')
                val middleText = (if (openParenIdx >= 0) afterSep.substring(0, openParenIdx) else afterSep).trim()
                val parenText = if (openParenIdx >= 0) {
                    afterSep.substring(openParenIdx + 1).substringBefore(')').trim()
                } else {
                    ""
                }

                val version = when {
                    DATE_DD_MM_YYYY_REGEX.containsMatchIn(middleText) -> {
                        extractModVersionToken(parenText)
                    }
                    middleText.isNotBlank() -> {
                        extractModVersionToken(middleText) ?: extractModVersionToken(parenText)
                    }
                    else -> {
                        extractModVersionToken(parenText)
                    }
                }
                return ParsedModTranslation(
                    translator = translator,
                    version = version,
                    rawInfo = desc,
                )
            }

            val openParenIdx = cleaned.indexOf('(')
            if (openParenIdx >= 0) {
                val translator = cleaned.substring(0, openParenIdx).trim().takeIf { it.isNotBlank() }
                val parenText = cleaned.substring(openParenIdx + 1).substringBefore(')').trim()
                val version = extractModVersionToken(parenText)
                return ParsedModTranslation(
                    translator = translator,
                    version = version,
                    rawInfo = desc,
                )
            }

            return ParsedModTranslation(
                translator = cleaned,
                version = null,
                rawInfo = desc,
            )
        }

        if (legacyStubInfo != null) {
            return ParsedModTranslation(
                translator = null,
                version = null,
                rawInfo = legacyStubInfo,
            )
        }

        return ParsedModTranslation(null, null, null)
    }

    private fun extractModVersionToken(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isBlank() || DATE_DD_MM_YYYY_REGEX.containsMatchIn(trimmed)) return null
        val direct = MOD_DIRECT_VERSION_REGEX.matchEntire(trimmed)
        if (direct != null) {
            return stripVersionPrefix(direct.groupValues[1]).takeIf { it.isNotBlank() }
        }
        return SgwVersionMatcher.extractVersion(trimmed)?.let(::stripVersionPrefix)?.takeIf { it.isNotBlank() }
    }

    internal fun optCleanStringStatic(obj: JSONObject, key: String, fallback: String = ""): String {
        if (!obj.has(key) || obj.isNull(key)) return fallback
        val value = EM_EN_DASH_REGEX.replace(obj.optString(key, ""), "-").trim()
        return if (value.isEmpty() || value.equals("null", ignoreCase = true)) fallback else value
    }

    private val jsonClient: OkHttpClient by lazy {
        SgwSmartDns.createHttpClient()
            .newBuilder()
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    val downloadClient: OkHttpClient by lazy { SgwSmartDns.createHttpClient() }

    val imageHttpClient: OkHttpClient by lazy {
        SgwSmartDns.createFastHttpClient(
            connectTimeoutSec = 10L,
            readTimeoutSec = 20L,
            writeTimeoutSec = 15L,
            callTimeoutSec = 25L,
            maxRequestsPerHost = 12,
        )
    }

    suspend fun fetchGames(platform: SgwPlatform): Result<List<SgwGameEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val collected = ArrayList<SgwGameEntry>()
            var cursor: String? = null
            val seenCursors = HashSet<String>()
            for (page in 0 until 25) {
                val url = buildString {
                    append("$BASE_URL/api/games?platformId=${platform.platformId}")
                    if (!cursor.isNullOrBlank()) {
                        append("&cursor=")
                        append(URLEncoder.encode(cursor, "UTF-8"))
                    }
                }
                val body = executeGetString(url)
                val (pageEntries, nextCursor) = parseGamesPageResponse(body, platform, SgwSourceKind.MAIN_CATALOG)
                collected.addAll(pageEntries)
                if (nextCursor.isNullOrBlank() || !seenCursors.add(nextCursor)) {
                    break
                }
                cursor = nextCursor
            }
            collected
        }
    }

    suspend fun fetchTranslatedGames(platform: SgwPlatform): Result<List<SgwGameEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$BASE_URL/api/translations?mode=games&platformId=${platform.platformId}&onlyTranslated=true"
            val body = executeGetString(url)
            val arr = extractArray(body, "games", "items", "data")
            parseTranslatedArray(arr, forcedPlatform = platform)
        }
    }

    suspend fun fetchTranslationsOverview(): Result<List<SgwGameEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "$BASE_URL/api/translations?mode=overview"
            val body = executeGetString(url)
            val arr = extractArray(body, "translatedGames", "games", "items", "data")
            parseTranslatedArray(arr, forcedPlatform = null)
        }
    }

    data class DownloadOutcome(
        val success: Boolean,
        val file: File? = null,
        val suggestedFileName: String? = null,
        val httpStatusCode: Int? = null,
        val errorMessage: String? = null,
    )

    suspend fun downloadWithResume(
        entry: SgwGameEntry,
        partFile: File,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
        isCancelled: () -> Boolean,
    ): DownloadOutcome = downloadWithResumeImpl(entry, partFile, onProgress, isCancelled)

    private suspend fun executeGetString(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        val call = jsonClient.newCall(request)
        val completionHandle = currentCoroutineContext()[Job]?.invokeOnCompletion {
            call.cancel()
        }
        return try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("${StormSpectrumApplication.appString(R.string.err_http_fmt, response.code)} ($url)")
                }
                response.body?.string().orEmpty()
            }
        } finally {
            completionHandle?.dispose()
        }
    }
}
