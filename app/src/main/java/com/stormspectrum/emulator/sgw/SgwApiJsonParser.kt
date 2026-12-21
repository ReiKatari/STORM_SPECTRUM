package com.stormspectrum.emulator.sgw

import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLDecoder
import java.util.Locale

private val REGION_TAG_REGEX = Regex("""\[(US|EU|JP|WW|AU|RU)\]""", RegexOption.IGNORE_CASE)
private val COVER_BRACKET_GROUP_REGEX = Regex("""\[([^\]]+)\]""")
private val FULL_PAREN_META_REGEX = Regex(
    """\([^()]*?\s-\s((?:DMG|CGB|AGB|SGB|NTR|TWL|USG)-[A-Za-z0-9]{3,5}(?:-[A-Za-z0-9]{2,4})?)\s-\s([0-9A-Fa-f]{4,16})\)""",
    RegexOption.IGNORE_CASE,
)
private val CODE_NAME_REGEX = Regex(
    """\b((?:DMG|CGB|AGB|SGB|NTR|TWL|USG)-[A-Za-z0-9]{3,5}(?:-[A-Za-z0-9]{2,4})?)\b""",
    RegexOption.IGNORE_CASE,
)
private val PAREN_SERIAL_HEX_REGEX = Regex(
    """\([^()]*-\s*([0-9A-Fa-f]{6,16})\s*\)""",
    RegexOption.IGNORE_CASE,
)
private val HTML_LINE_BREAK_REGEX = Regex("""(?i)<\s*(?:br\s*/?|/p|/div|/li)\s*>""")
private val HTML_LIST_ITEM_REGEX = Regex("""(?i)<\s*li(?:\s[^>]*)?>""")
private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
private val NUMERIC_ENTITY_DEC_REGEX = Regex("""&#(\d+);""")
private val NUMERIC_ENTITY_HEX_REGEX = Regex("""&#[xX]([0-9A-Fa-f]+);""")

private data class ParsedTranslationRelease(
    val release: SgwTranslationRelease,
    val isCurrent: Boolean,
    val internalBuild: Int,
)

internal fun isCoverConflictingWithRegionsImpl(coverUrl: String, regions: List<String>): Boolean {
    if (coverUrl.isBlank() || regions.isEmpty()) return false
    val entryRegions = normalizeRegionSet(regions)
    if (entryRegions.isEmpty() || "WW" in entryRegions) return false

    val rawTail = coverUrl.substringBefore('?').substringBefore('#').substringAfterLast('/')
    val fileName = runCatching { URLDecoder.decode(rawTail, "UTF-8") }.getOrDefault(rawTail)
    val coverRegions = LinkedHashSet<String>()
    for (match in COVER_BRACKET_GROUP_REGEX.findAll(fileName)) {
        val tokens = match.groupValues[1].split(Regex("""[,/|]+"""))
        for (tok in tokens) {
            mapExplicitBracketRegionToken(tok)?.let(coverRegions::add)
        }
    }
    if (coverRegions.isEmpty() || "WW" in coverRegions) return false
    return coverRegions.none { it in entryRegions }
}

private fun normalizeRegionSet(regions: List<String>): Set<String> {
    val out = LinkedHashSet<String>()
    for (r in regions) {
        for (part in r.split(Regex("""[,/|]+"""))) {
            mapExplicitBracketRegionToken(part)?.let(out::add)
        }
    }
    return out
}

private fun mapExplicitBracketRegionToken(raw: String): String? {
    return when (raw.trim().uppercase(Locale.ROOT)) {
        "US", "USA", "U" -> "US"
        "EU", "EUR", "EUROPE", "E" -> "EU"
        "JP", "JPN", "JAPAN", "J" -> "JP"
        "WW", "WORLD", "W" -> "WW"
        "AU", "AUS", "AUSTRALIA" -> "AU"
        "RU", "RUSSIA" -> "RU"
        else -> null
    }
}

internal fun stripHtmlTagsAndEntitiesImpl(raw: String): String {
    if (raw.isBlank()) return ""
    var text = HTML_LINE_BREAK_REGEX.replace(raw, "\n")
    text = HTML_LIST_ITEM_REGEX.replace(text, "- ")
    text = HTML_TAG_REGEX.replace(text, "")
    text = text
        .replace("&nbsp;", " ", ignoreCase = true)
        .replace("&amp;", "&", ignoreCase = true)
        .replace("&lt;", "<", ignoreCase = true)
        .replace("&gt;", ">", ignoreCase = true)
        .replace("&quot;", "\"", ignoreCase = true)
        .replace("&apos;", "'", ignoreCase = true)
        .replace("&#39;", "'")
        .replace("&ndash;", "-", ignoreCase = true)
        .replace("&mdash;", "-", ignoreCase = true)
    text = NUMERIC_ENTITY_DEC_REGEX.replace(text) { match ->
        val code = match.groupValues[1].toIntOrNull()
        if (code != null && code in 1..0x10FFFF) {
            if (code in 0x2012..0x2015) "-" else String(Character.toChars(code))
        } else {
            match.value
        }
    }
    text = NUMERIC_ENTITY_HEX_REGEX.replace(text) { match ->
        val code = match.groupValues[1].toIntOrNull(16)
        if (code != null && code in 1..0x10FFFF) {
            if (code in 0x2012..0x2015) "-" else String(Character.toChars(code))
        } else {
            match.value
        }
    }
    return text
        .replace(Regex("""[\u2012\u2013\u2014\u2015]"""), "-")
        .lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString("\n")
}

internal fun extractCodeNameAndSerialIdImpl(finalTitle: String): Pair<String?, String?> {
    if (finalTitle.isBlank()) return null to null
    val fullMatch = FULL_PAREN_META_REGEX.find(finalTitle)
    if (fullMatch != null) {
        val code = fullMatch.groupValues[1].trim().uppercase()
        val hex = fullMatch.groupValues[2].trim().uppercase()
        return code to hex
    }
    val code = CODE_NAME_REGEX.find(finalTitle)?.groupValues?.getOrNull(1)?.trim()?.uppercase()
    val serial = PAREN_SERIAL_HEX_REGEX.find(finalTitle)?.groupValues?.getOrNull(1)?.trim()?.uppercase()
    return code to serial
}

internal fun parseTranslatedArray(arr: JSONArray, forcedPlatform: SgwPlatform?): List<SgwGameEntry> {
    val out = ArrayList<SgwGameEntry>(arr.length())
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        val platform = forcedPlatform ?: SgwPlatform.fromPlatformId(o.optInt("platformId", 0)) ?: continue
        val baseGame = parseGameObject(o, platform, SgwSourceKind.TRANSLATION) ?: continue
        val relArr = o.optJSONArray("translationReleases")
        val fingerprints = collectReleaseFingerprints(relArr)
        val best = pickBestTranslationRelease(relArr, baseGame.id)
        val resolvedEntry = if (best != null) {
            val orderedUrls = listOfNotNull(
                best.id.takeIf { it > 0 }?.let { "${SgwApiClient.BASE_URL}/dl/$it" },
                best.fileUrl.takeIf { it.isNotBlank() }?.let(::resolveUrl),
                "${SgwApiClient.BASE_URL}/dl/game/${baseGame.id}",
                "${SgwApiClient.BASE_URL}/api/games/${baseGame.id}/download",
            ).distinct()
            val primaryDl = orderedUrls.first()
            val combinedFallbacks = (orderedUrls.drop(1) + baseGame.fallbackDownloadUrls)
                .filter { it.isNotBlank() && it != primaryDl }
                .distinct()
            val bestVersion = SgwApiClient.stripVersionPrefix(best.version)
            val resolvedTranslator = best.translatorTeam.ifBlank { baseGame.translatorTeam.orEmpty() }
                .takeIf { it.isNotBlank() }
            val preservedGameVersion = baseGame.gameVersion?.takeIf { it.isNotBlank() }
                ?: baseGame.version.takeIf { it.isNotBlank() }
            baseGame.copy(
                version = preservedGameVersion ?: baseGame.version,
                gameVersion = preservedGameVersion,
                fileSizeBytes = if (best.fileSizeBytes > 0L) best.fileSizeBytes else baseGame.fileSizeBytes,
                downloadUrl = primaryDl,
                fallbackDownloadUrl = combinedFallbacks.firstOrNull(),
                fallbackDownloadUrls = combinedFallbacks,
                hasTranslation = true,
                translatorTeam = resolvedTranslator,
                translationReleaseId = best.id.takeIf { it > 0 } ?: baseGame.translationReleaseId,
                isStormTeam = (resolvedTranslator?.contains("STORM", ignoreCase = true) == true) || baseGame.isStormTeam,
                translationVersion = bestVersion.ifBlank { baseGame.translationVersion.orEmpty() }
                    .takeIf { it.isNotBlank() },
                translationType = best.translationType?.takeIf { it.isNotBlank() } ?: baseGame.translationType,
                translationProgress = best.progress ?: baseGame.translationProgress,
                translationNotes = best.notes.takeIf { it.isNotBlank() } ?: baseGame.translationNotes,
                fileName = best.fileName?.takeIf { it.isNotBlank() } ?: baseGame.fileName,
                md5 = best.md5?.takeIf { it.isNotBlank() } ?: baseGame.md5,
                crc = best.crc?.takeIf { it.isNotBlank() } ?: baseGame.crc,
                chdSha1 = best.chdSha1?.takeIf { it.isNotBlank() } ?: baseGame.chdSha1,
                releaseFingerprints = fingerprints.ifEmpty { baseGame.releaseFingerprints },
            )
        } else if (fingerprints.isNotEmpty()) {
            baseGame.copy(releaseFingerprints = fingerprints)
        } else {
            baseGame
        }
        out.add(resolvedEntry)
    }
    return out
}

private fun pickBestTranslationRelease(arr: JSONArray?, gameId: Int): SgwTranslationRelease? {
    if (arr == null || arr.length() == 0) return null
    val candidates = ArrayList<ParsedTranslationRelease>(arr.length())
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        if (o.optBoolean("isDeleted", false) || o.optCleanString("deletedAt").isNotBlank()) {
            continue
        }
        val id = o.optInt("id", 0)
        val fileUrl = o.optCleanString("fileUrl").ifBlank { o.optCleanString("url") }
        if (fileUrl.isBlank() && id <= 0) continue

        val version = SgwApiClient.stripVersionPrefix(o.optCleanString("version"))
        val author = o.optCleanString("author")
            .ifBlank { o.optCleanString("translator") }
            .ifBlank { o.optCleanString("team") }
        val translationType = o.optCleanString("translationType")
            .ifBlank { o.optCleanString("type") }
            .takeIf { it.isNotBlank() }
        val progress = parseProgressPercent(o)
        val fileName = o.optCleanString("fileName")
            .ifBlank { o.optCleanString("filename") }
            .takeIf { it.isNotBlank() }

        val changelog = SgwApiClient.stripHtmlTagsAndEntities(o.optCleanString("changelog"))
        val fixes = SgwApiClient.stripHtmlTagsAndEntities(o.optCleanString("fixes"))
        val combinedChangelogAndFixes = listOf(changelog, fixes)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")
        val notes = combinedChangelogAndFixes.ifBlank {
            listOf(
                SgwApiClient.stripHtmlTagsAndEntities(o.optCleanString("notes")),
                SgwApiClient.stripHtmlTagsAndEntities(o.optCleanString("description")),
            ).firstOrNull { it.isNotBlank() }.orEmpty()
        }

        val sizeBytes = o.optLong("fileSizeBytes", 0L).takeIf { it > 0L }
            ?: o.optLong("fileSize", 0L).takeIf { it > 0L }
            ?: o.optLong("sizeBytes", 0L)
        val updatedAt = o.optCleanString("updatedAt").ifBlank { o.optCleanString("createdAt") }
        val isCurrent = o.optBoolean("isCurrent", false)
        val internalBuild = o.optInt("internalBuild", 0)
        val relMd5 = o.optCleanString("md5").takeIf { it.isNotBlank() }
        val relCrc = o.optCleanString("crc").takeIf { it.isNotBlank() }
        val relChdSha1 = o.optCleanString("chdSha1").ifBlank { o.optCleanString("chd_sha1") }.takeIf { it.isNotBlank() }

        candidates.add(
            ParsedTranslationRelease(
                release = SgwTranslationRelease(
                    id = id,
                    gameId = o.optInt("gameId", gameId),
                    version = version,
                    translatorTeam = author,
                    notes = notes,
                    fileUrl = fileUrl,
                    fileSizeBytes = sizeBytes,
                    updatedAt = updatedAt,
                    translationType = translationType,
                    progress = progress,
                    fileName = fileName,
                    md5 = relMd5,
                    crc = relCrc,
                    chdSha1 = relChdSha1,
                ),
                isCurrent = isCurrent,
                internalBuild = internalBuild,
            )
        )
    }
    return candidates.maxWithOrNull { a, b ->
        val currentCmp = a.isCurrent.compareTo(b.isCurrent)
        if (currentCmp != 0) return@maxWithOrNull currentCmp
        val verCmp = SgwVersionMatcher.compareVersions(a.release.version, b.release.version)
        if (verCmp != 0) return@maxWithOrNull verCmp
        val buildCmp = a.internalBuild.compareTo(b.internalBuild)
        if (buildCmp != 0) return@maxWithOrNull buildCmp
        a.release.id.compareTo(b.release.id)
    }?.release
}

private fun collectReleaseFingerprints(arr: JSONArray?): List<SgwReleaseFingerprint> {
    if (arr == null || arr.length() == 0) return emptyList()
    val out = ArrayList<SgwReleaseFingerprint>(arr.length())
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        if (o.optBoolean("isDeleted", false) || o.optCleanString("deletedAt").isNotBlank()) continue
        val id = o.optInt("id", 0)
        val ver = SgwApiClient.stripVersionPrefix(o.optCleanString("version"))
        val sz = o.optLong("fileSizeBytes", 0L).takeIf { it > 0L }
            ?: o.optLong("fileSize", 0L).takeIf { it > 0L }
            ?: o.optLong("sizeBytes", 0L)
        val md5 = o.optCleanString("md5").takeIf { it.isNotBlank() }
        val crc = o.optCleanString("crc").takeIf { it.isNotBlank() }
        val chdSha1 = o.optCleanString("chdSha1").ifBlank { o.optCleanString("chd_sha1") }.takeIf { it.isNotBlank() }
        if (id > 0 || !md5.isNullOrBlank() || !crc.isNullOrBlank() || !chdSha1.isNullOrBlank()) {
            out.add(SgwReleaseFingerprint(id, ver, sz, md5, crc, chdSha1))
        }
    }
    return out
}

private fun parseProgressPercent(o: JSONObject): Int? {
    if (!o.has("progress") || o.isNull("progress")) return null
    val raw = o.opt("progress")
    return when (raw) {
        is Number -> raw.toInt().takeIf { it in 0..100 }
        is String -> raw.trim().removeSuffix("%").trim().toIntOrNull()?.takeIf { it in 0..100 }
        else -> null
    }
}

internal fun parseGamesPageResponse(
    raw: String,
    platform: SgwPlatform,
    sourceKind: SgwSourceKind,
): Pair<List<SgwGameEntry>, String?> {
    val trimmed = raw.trim()
    val arr: JSONArray
    var nextCursor: String? = null
    if (trimmed.startsWith("[")) {
        arr = JSONArray(trimmed)
    } else if (trimmed.startsWith("{")) {
        val obj = JSONObject(trimmed)
        arr = extractArrayFromObject(obj, "games", "items", "data")
        nextCursor = obj.optCleanString("nextCursor")
            .ifBlank { obj.optJSONObject("pagination")?.optCleanString("nextCursor").orEmpty() }
            .takeIf { it.isNotBlank() }
    } else {
        throw IOException(StormSpectrumApplication.appString(R.string.err_unexpected_sgw_json))
    }
    val out = ArrayList<SgwGameEntry>(arr.length())
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        parseGameObject(o, platform, sourceKind)?.let(out::add)
    }
    return out to nextCursor
}

private fun parseGameObject(o: JSONObject, platform: SgwPlatform, sourceKind: SgwSourceKind): SgwGameEntry? {
    if (sourceKind == SgwSourceKind.MAIN_CATALOG && o.has("fileExists") && !o.optBoolean("fileExists", true)) {
        return null
    }
    val id = o.optInt("id", 0)
    val title = o.optCleanString("title")
        .ifBlank { o.optCleanString("correctTitle") }
        .ifBlank { o.optCleanString("correctTitle2") }
        .ifBlank { o.optCleanString("name") }
        .ifBlank { o.optCleanString("finalTitle") }
    if (id <= 0 || title.isBlank()) return null

    val finalTitle = o.optCleanString("finalTitle").ifBlank { title }
    val regions = extractRegions(o, finalTitle)
    val (parsedCodeName, parsedSerialId) = SgwApiClient.extractCodeNameAndSerialId(finalTitle)
    val codeName = o.optCleanString("codeName").ifBlank { parsedCodeName.orEmpty() }.takeIf { it.isNotBlank() }
    val serialId = o.optCleanString("serialId").ifBlank { parsedSerialId.orEmpty() }.takeIf { it.isNotBlank() }

    val rawCover = o.optCleanString("cover")
        .ifBlank { o.optCleanString("coverUrl") }
        .ifBlank { o.optCleanString("boxArtUrl") }
    val coverUrl = rawCover
        .takeIf { it.isNotBlank() }
        ?.let(::resolveUrl)

    val version = SgwApiClient.stripVersionPrefix(o.optCleanString("version"))
    val gameVersion = SgwApiClient.stripVersionPrefix(o.optCleanString("gameVersion"))
        .ifBlank { version }
        .takeIf { it.isNotBlank() }

    val size = o.optLong("fileSize", 0L).takeIf { it > 0L }
        ?: o.optLong("sizeBytes", 0L).takeIf { it > 0L }
        ?: o.optLong("fileSizeBytes", 0L)

    val modsArray = o.optJSONArray("mods")
    val hasMods = modsArray != null && modsArray.length() > 0
    val modTranslation = SgwApiClient.parseModsTranslationInfo(modsArray)

    val apiTranslator = o.optCleanString("translator")
        .ifBlank { o.optCleanString("team") }
        .ifBlank { o.optCleanString("author") }
        .takeIf { it.isNotBlank() }
    val translator = apiTranslator ?: modTranslation.translator

    val translationVersion = SgwApiClient.stripVersionPrefix(o.optCleanString("translationVersion"))
        .ifBlank { SgwApiClient.stripVersionPrefix(o.optCleanString("rusVersion")) }
        .takeIf { it.isNotBlank() }
        ?: modTranslation.version

    val hasRusTextLang = hasRussianTextLang(o.optJSONArray("textLangs"))
    val hasModTranslation = modTranslation.translator != null ||
        modTranslation.version != null ||
        !modTranslation.rawInfo.isNullOrBlank()
    val hasTrans = o.optBoolean("hasTranslation", false) ||
        sourceKind == SgwSourceKind.TRANSLATION ||
        translator != null ||
        hasModTranslation ||
        hasRusTextLang

    val releaseId = o.optInt("latestReleaseId", o.optInt("releaseId", 0)).takeIf { it > 0 }
    val fallbackStatic = o.optCleanString("fileUrl")
        .ifBlank { o.optCleanString("url") }
        .takeIf { it.isNotBlank() }
        ?.let(::resolveUrl)

    val primaryDl: String
    val fallbackUrls: List<String>
    if (sourceKind == SgwSourceKind.MAIN_CATALOG) {
        primaryDl = "${SgwApiClient.BASE_URL}/api/games/$id/download"
        fallbackUrls = listOfNotNull(
            fallbackStatic,
            if (hasTrans || hasMods) "${SgwApiClient.BASE_URL}/dl/game/$id" else null,
        ).filter { it.isNotBlank() && it != primaryDl }.distinct()
    } else {
        primaryDl = if (releaseId != null) {
            "${SgwApiClient.BASE_URL}/dl/$releaseId"
        } else {
            "${SgwApiClient.BASE_URL}/dl/game/$id"
        }
        fallbackUrls = listOfNotNull(
            fallbackStatic,
            "${SgwApiClient.BASE_URL}/dl/game/$id",
            "${SgwApiClient.BASE_URL}/api/games/$id/download",
        ).filter { it.isNotBlank() && it != primaryDl }.distinct()
    }

    val md5 = o.optCleanString("md5").takeIf { it.isNotBlank() }
    val crc = o.optCleanString("crc").takeIf { it.isNotBlank() }
    val chdSha1 = o.optCleanString("chdSha1").ifBlank { o.optCleanString("chd_sha1") }.takeIf { it.isNotBlank() }
    val fileName = o.optCleanString("fileName")
        .ifBlank { o.optCleanString("filename") }
        .takeIf { it.isNotBlank() }

    return SgwGameEntry(
        id = id,
        title = title,
        normalizedTitle = SgwVersionMatcher.normalizeTitle(title),
        platform = platform,
        version = version,
        releaseYear = extractReleaseYear(o, finalTitle),
        fileSizeBytes = size,
        coverUrl = coverUrl,
        downloadUrl = primaryDl,
        fallbackDownloadUrl = fallbackUrls.firstOrNull(),
        sourceKind = sourceKind,
        hasTranslation = hasTrans,
        translatorTeam = translator,
        translationReleaseId = releaseId,
        isStormTeam = translator?.contains("STORM", ignoreCase = true) == true,
        regions = regions,
        codeName = codeName,
        serialId = serialId,
        translationVersion = translationVersion,
        fallbackDownloadUrls = fallbackUrls,
        md5 = md5,
        crc = crc,
        fileName = fileName,
        gameVersion = gameVersion,
        chdSha1 = chdSha1,
    )
}

private fun extractRegions(o: JSONObject, finalTitle: String): List<String> {
    val arr = o.optJSONArray("regions")
    if (arr != null && arr.length() > 0) {
        val fromArray = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optString(i, "").trim()
            if (item.isNotEmpty() && !item.equals("null", ignoreCase = true)) {
                item.split(Regex("""[,/|]+"""))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
                    .forEach { fromArray.add(it) }
            }
        }
        if (fromArray.isNotEmpty()) return fromArray.distinct()
    }
    val regionLabel = o.optCleanString("regionLabel")
    if (regionLabel.isNotBlank()) {
        val split = regionLabel.split(Regex("""[,/|]+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            .distinct()
        if (split.isNotEmpty()) return split
    }
    if (finalTitle.isNotBlank()) {
        val tags = REGION_TAG_REGEX.findAll(finalTitle)
            .map { it.groupValues[1].uppercase() }
            .distinct()
            .toList()
        if (tags.isNotEmpty()) return tags
    }
    return emptyList()
}

private fun JSONObject.optCleanString(key: String, fallback: String = ""): String {
    return SgwApiClient.optCleanStringStatic(this, key, fallback)
}

private fun resolveUrl(raw: String): String {
    val trimmed = raw.trim().let { u ->
        val qIdx = u.indexOf('?')
        val pathPart = if (qIdx >= 0) u.substring(0, qIdx) else u
        val queryPart = if (qIdx >= 0) u.substring(qIdx) else ""
        pathPart.replace(" ", "%20").replace("[", "%5B").replace("]", "%5D").replace("#", "%23") + queryPart.replace(" ", "%20")
    }
    return if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        trimmed
    } else {
        "${SgwApiClient.BASE_URL}${if (trimmed.startsWith("/")) trimmed else "/$trimmed"}"
    }
}

private fun hasRussianTextLang(arr: JSONArray?): Boolean {
    if (arr == null || arr.length() == 0) return false
    for (i in 0 until arr.length()) {
        val lang = arr.optString(i, "").trim().uppercase(Locale.ROOT)
        if (lang == "RUS" || lang == "RU" || lang == "RUSSIAN") {
            return true
        }
    }
    return false
}

private fun extractReleaseYear(o: JSONObject, finalTitle: String): Int? {
    val directYear = o.optInt("year", 0)
    if (directYear in 1985..2099) return directYear

    val releaseDate = o.optCleanString("releaseDate")
    if (releaseDate.isNotBlank()) {
        val m = Regex("""\b((?:19|20)\d{2})\b""").find(releaseDate)
        val parsed = m?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (parsed != null && parsed in 1985..2099) return parsed
    }

    if (finalTitle.isNotBlank()) {
        val m = Regex("""\(((?:19|20)\d{2})\)""").find(finalTitle)
            ?: Regex("""\[((?:19|20)\d{2})\]""").find(finalTitle)
        val parsed = m?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (parsed != null && parsed in 1985..2099) return parsed
    }
    return null
}

private fun extractArrayFromObject(obj: JSONObject, vararg keys: String): JSONArray {
    for (k in keys) {
        val arr = obj.optJSONArray(k)
        if (arr != null) return arr
    }
    for (nestedKey in arrayOf("data", "result")) {
        val nested = obj.optJSONObject(nestedKey) ?: continue
        for (k in keys) {
            val arr = nested.optJSONArray(k)
            if (arr != null) return arr
        }
    }
    return JSONArray()
}

internal fun extractArray(raw: String, vararg keys: String): JSONArray {
    val trimmed = raw.trim()
    if (trimmed.startsWith("[")) return JSONArray(trimmed)
    if (trimmed.startsWith("{")) {
        val obj = JSONObject(trimmed)
        return extractArrayFromObject(obj, *keys)
    }
    throw IOException(StormSpectrumApplication.appString(R.string.err_unexpected_sgw_json))
}
