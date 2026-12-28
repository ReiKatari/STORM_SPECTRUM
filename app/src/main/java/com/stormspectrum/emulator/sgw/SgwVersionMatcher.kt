package com.stormspectrum.emulator.sgw

import com.stormspectrum.emulator.model.RomEntry
import java.util.Locale

object SgwVersionMatcher {
    private val PAREN_OR_BRACKET = Regex("""\([^)]*\)|\[[^\]]*]""")
    private val PAREN_OR_BRACKET_CAPTURE = Regex("""\(([^)]+)\)|\[([^\]]+)\]""")
    private val EM_EN_DASH_REGEX = Regex("""[\u2012\u2013\u2014\u2015]""")
    private val APOSTROPHE_REGEX = Regex("""['\u2018\u2019`]""")
    private val LEADING_V_PREFIX_REGEX = Regex("""^[vV]+(?:\s+|\.(?=\d)|(?=\d))""")
    private val DATE_DD_MM_YYYY_REGEX = Regex("""\b\d{1,2}\.\d{1,2}\.\d{4}\b""")
    private val DATE_YYYY_MM_DD_REGEX = Regex("""\b\d{4}\.\d{2}\.\d{2}\b""")
    private val YEAR_4_DIGITS_REGEX = Regex("""^(?:19|20)\d{2}$""")
    private val EXPLICIT_VERSION_REGEX = Regex("""(?i)(?:^|[\s._\-\[\(])(?:v|ver\.?|rev\.?|build)[\s._-]*\d+(?:\.\d+)*""")
    private val EXTRACT_TRANS_VERSION_REGEX = Regex(
        """(?i)(?:^|[\s._\-\(\[])(?:rus|ru|russian|\u043f\u0435\u0440\u0435\u0432\u043e\u0434|\u0440\u0443\u0441\u0438\u0444\u0438\u043a\u0430\u0442\u043e\u0440|storm[\s._-]*team)[^)\]]{0,24}?(?:v|ver\.?|rev\.?)?[\s._-]*(\d+\.\d+(?:\.\d+)?)(?=$|[\s._\-\]\)\+,a-zA-Z])"""
    )
    private val EXTRACT_BRACKETED_VERSION_REGEX = Regex(
        """(?i)[\(\[]\s*(?:v|ver\.?)?\s*(\d+\.\d+(?:\.\d+)?)\s*[\)\]]"""
    )
    private val EXTRACT_EXPLICIT_VERSION_REGEX = Regex(
        """(?i)(?:^|[\s._\-\(\[])(?:v|ver\.?|rev\.?|build)[\s._-]*(\d+(?:\.\d+)*)(?=$|[\s._\-\]\)\+,a-zA-Z])"""
    )
    private val EXTRACT_DOTTED_VERSION_REGEX = Regex(
        """(?:^|[\s._\-\(\[])(\d+\.\d+(?:\.\d+)*)(?=$|[\s._\-\]\)\+,])"""
    )
    private val TRANSLATION_TAG_REGEX = Regex(
        """(?i)(?:^|[\s._\-\[\(\{+,/])(?:rus|ru|russian|rusub|\u043f\u0435\u0440\u0435\u0432\u043e\u0434|\u0440\u0443\u0441\u0438\u0444\u0438\u043a\u0430\u0442\u043e\u0440|storm[\s._-]*team)(?:$|[\s._\-\]\)\}+,/])"""
    )
    private val MOD_RUS_TAG_REGEX = Regex(
        """(?i)[\[\(]\s*MOD\s*-\s*(?:M\.\s*)?RUS\b"""
    )
    private val PRODUCT_CODE_REGION_REGEX = Regex(
        """(?:^|[^A-Za-z0-9])(?:DMG|CGB|AGB|SGB|NTR|TWL|USG)-[A-Za-z0-9]{3,5}-(USA|EUR|JPN|AUS|WLD)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val SUFFIX_REGION_IN_CODE_REGEX = Regex(
        """-(USA|EUR|JPN|AUS|WLD)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val CYRILLIC_REGEX = Regex("""[\u0400-\u04FF]""")

    fun stripVersionPrefix(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val noDash = EM_EN_DASH_REGEX.replace(raw, "-")
        return noDash.trim().replaceFirst(LEADING_V_PREFIX_REGEX, "").trim()
    }

    fun normalizeTitle(rawTitle: String): String {
        val withoutExt = rawTitle.replace(Regex("""(?i)\.(tap|tzx|pzx|z80|sna|szx|rzx|dsk|trd|scl|fdi|mgt|nex|snx|o|80|p|81|p81|t81|ace|sad|sbt|mdv|rom|bin|zip|7z|rar)$"""), "")
        val strippedMeta = PAREN_OR_BRACKET.replace(withoutExt, " ")
        val withoutVer = EXPLICIT_VERSION_REGEX.replace(strippedMeta, " ")
        val withoutApostrophes = APOSTROPHE_REGEX.replace(withoutVer, "")
        val normalizedAmp = withoutApostrophes.replace("&", " and ")
        return normalizedAmp
            .lowercase(Locale.ROOT)
            .replace(Regex("""[^\p{L}\p{N}]+"""), " ")
            .trim()
    }

    private val BASE_ROM_TUPLE_REGEX = Regex("""\(\s*\d+(?:\.\d+)*\s*-\s*[A-Za-z0-9]{1,8}(?:[-_][A-Za-z0-9]{1,8})*\s*-\s*[0-9A-Fa-f]{6,12}\s*\)""")

    fun readChdV5Sha1(file: java.io.File): String? {
        if (!file.isFile || !file.canRead() || file.length() < 124L) return null
        return runCatching {
            java.io.RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(124)
                raf.readFully(header)
                val magic = String(header, 0, 8, Charsets.US_ASCII)
                if (magic != "MComprHD") return@use null
                val headerLen = ((header[8].toInt() and 0xFF) shl 24) or
                    ((header[9].toInt() and 0xFF) shl 16) or
                    ((header[10].toInt() and 0xFF) shl 8) or
                    (header[11].toInt() and 0xFF)
                val version = ((header[12].toInt() and 0xFF) shl 24) or
                    ((header[13].toInt() and 0xFF) shl 16) or
                    ((header[14].toInt() and 0xFF) shl 8) or
                    (header[15].toInt() and 0xFF)
                if (version != 5 || headerLen < 124) return@use null
                val sb = StringBuilder(40)
                for (i in 84 until 104) {
                    val b = header[i].toInt() and 0xFF
                    sb.append(Character.forDigit(b ushr 4, 16))
                    sb.append(Character.forDigit(b and 0x0F, 16))
                }
                sb.toString().lowercase(Locale.ROOT)
            }
        }.getOrNull()
    }

    fun extractVersion(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val sanitized = EM_EN_DASH_REGEX.replace(raw, "-")
            .let { DATE_DD_MM_YYYY_REGEX.replace(it, " ") }
            .let { DATE_YYYY_MM_DD_REGEX.replace(it, " ") }

        // 1) Explicit translation version tag
        for (match in EXTRACT_TRANS_VERSION_REGEX.findAll(sanitized)) {
            val candidate = match.groupValues.getOrNull(1)?.trim().orEmpty()
            if (candidate.isNotBlank() && !YEAR_4_DIGITS_REGEX.matches(candidate)) {
                return candidate
            }
        }
        // 2) Standalone parenthesized/bracketed version (last match wins, e.g. "(1.0 - AGB-...) (1.4)")
        EXTRACT_BRACKETED_VERSION_REGEX.findAll(sanitized)
            .mapNotNull { it.groupValues.getOrNull(1)?.trim()?.takeIf { v -> v.isNotBlank() && !YEAR_4_DIGITS_REGEX.matches(v) } }
            .lastOrNull()
            ?.let { return it }

        // 3) Explicit v/ver/rev tags
        for (match in EXTRACT_EXPLICIT_VERSION_REGEX.findAll(sanitized)) {
            val candidate = match.groupValues.getOrNull(1)?.trim().orEmpty()
            if (candidate.isNotBlank() && !YEAR_4_DIGITS_REGEX.matches(candidate)) {
                return candidate
            }
        }
        // 4) Fallback dotted version (strip base-ROM tuples like "(1.0 - T-32094 - 1DF4ADA9)")
        val sanitizedNoBaseTuple = BASE_ROM_TUPLE_REGEX.replace(sanitized, " ")
        for (match in EXTRACT_DOTTED_VERSION_REGEX.findAll(sanitizedNoBaseTuple)) {
            val candidate = match.groupValues.getOrNull(1)?.trim().orEmpty()
            if (candidate.isNotBlank()) {
                return candidate
            }
        }
        return null
    }

    fun hasTranslationMarker(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        return MOD_RUS_TAG_REGEX.containsMatchIn(raw) ||
            TRANSLATION_TAG_REGEX.containsMatchIn(raw) ||
            CYRILLIC_REGEX.containsMatchIn(raw)
    }

    fun isTranslatedCatalogEntry(entry: SgwGameEntry): Boolean {
        return entry.hasTranslation ||
            entry.sourceKind == SgwSourceKind.TRANSLATION ||
            !entry.translationVersion.isNullOrBlank() ||
            !entry.translatorTeam.isNullOrBlank()
    }

    fun baseGameVersion(entry: SgwGameEntry): String {
        return stripVersionPrefix(entry.gameVersion)
            .ifBlank { stripVersionPrefix(entry.version) }
    }

    fun effectiveVersion(entry: SgwGameEntry): String {
        return if (isTranslatedCatalogEntry(entry)) {
            stripVersionPrefix(entry.translationVersion)
                .ifBlank { stripVersionPrefix(entry.version) }
        } else {
            baseGameVersion(entry)
        }
    }

    internal fun normalizeRegionTag(raw: String): String? {
        val u = raw.trim().uppercase(Locale.ROOT)
        if (u.isBlank()) return null
        return when {
            u == "US" || u == "USA" || u == "U" || "USA" in u -> "US"
            u == "EU" || u == "EUR" || u == "EUROPE" || u == "E" || "EUROPE" in u -> "EU"
            u == "JP" || u == "JPN" || u == "JAPAN" || u == "J" || "JAPAN" in u -> "JP"
            u == "WW" || u == "WORLD" || u == "W" || u == "WLD" || "WORLD" in u -> "WW"
            u == "AU" || u == "AUS" || u == "AUSTRALIA" || "AUSTRALIA" in u -> "AU"
            u == "RU" || u == "RUS" || u == "RUSSIA" || "RUSSIA" in u -> "RU"
            u == "BR" || u == "BRA" || u == "BRAZIL" || "BRAZIL" in u -> "BR"
            u == "KR" || u == "KOR" || u == "KOREA" || "KOREA" in u -> "KR"
            else -> null
        }
    }

    fun extractRegionsFromRom(gameCode: String?, fileName: String?, displayName: String?): List<String> {
        val out = LinkedHashSet<String>()
        for (source in listOfNotNull(fileName, displayName)) {
            if (source.isBlank()) continue
            for (match in PAREN_OR_BRACKET_CAPTURE.findAll(source)) {
                val inner = match.groupValues[1].ifBlank { match.groupValues[2] }
                for (token in inner.split(REGION_SPLIT_REGEX)) {
                    val trimmedToken = token.trim()
                    if (trimmedToken.isBlank()) continue
                    mapExplicitRegionToken(trimmedToken)?.let(out::add)
                    for (codeMatch in PRODUCT_CODE_REGION_REGEX.findAll(trimmedToken)) {
                        mapExplicitRegionToken(codeMatch.groupValues[1])?.let(out::add)
                    }
                    for (suffixMatch in SUFFIX_REGION_IN_CODE_REGEX.findAll(trimmedToken)) {
                        mapExplicitRegionToken(suffixMatch.groupValues[1])?.let(out::add)
                    }
                }
            }
        }
        if (out.isEmpty()) {
            val cleanCode = gameCode?.trim()?.uppercase(Locale.ROOT).orEmpty()
            val code4 = FOUR_CHAR_GAME_CODE_REGEX.find(cleanCode)?.groupValues?.getOrNull(1)
                ?: cleanCode.takeIf { it.length == 4 }
            if (code4 != null && code4.length == 4) {
                val codeRegion = when (code4[3]) {
                    'E' -> "US"
                    'P', 'D', 'F', 'I', 'S', 'U', 'X', 'Y', 'H', 'V' -> "EU"
                    'J' -> "JP"
                    'W' -> "WW"
                    else -> null
                }
                if (codeRegion != null) {
                    out.add(codeRegion)
                }
            }
        }
        return out.toList()
    }

    fun compareVersions(a: String?, b: String?): Int {
        val aParts = parseVersionParts(a)
        val bParts = parseVersionParts(b)
        if (aParts.isEmpty() && bParts.isEmpty()) return 0
        if (aParts.isEmpty()) return -1
        if (bParts.isEmpty()) return 1

        val len = maxOf(aParts.size, bParts.size)
        for (i in 0 until len) {
            val av = aParts.getOrElse(i) { 0 }
            val bv = bParts.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    fun isRemoteNewer(localVer: String?, remoteVer: String?): Boolean {
        if (parseVersionParts(remoteVer).isEmpty()) return false
        if (localVer.isNullOrBlank()) {
            return compareVersions("1.0", remoteVer) < 0
        }
        return compareVersions(localVer, remoteVer) < 0
    }

    private fun parseVersionParts(ver: String?): List<Int> {
        if (ver.isNullOrBlank()) return emptyList()
        val clean = stripVersionPrefix(ver)
        return Regex("""\d+""").findAll(clean).mapNotNull { it.value.toIntOrNull() }.toList()
    }

    fun findMatchingUpdate(entry: SgwGameEntry, updates: List<SgwUpdateCandidate>): SgwUpdateCandidate? {
        val entryTranslated = isTranslatedCatalogEntry(entry)
        return updates.firstOrNull { candidate ->
            val remote = candidate.remoteEntry
            if (remote.platform != entry.platform || remote.id != entry.id) {
                return@firstOrNull false
            }
            if (isTranslatedCatalogEntry(remote) != entryTranslated) {
                return@firstOrNull false
            }
            if (entryTranslated &&
                entry.translationReleaseId != null &&
                remote.translationReleaseId != null &&
                remote.translationReleaseId != entry.translationReleaseId
            ) {
                return@firstOrNull false
            }
            true
        }
    }

    fun findInstalledRomForEntry(
        entry: SgwGameEntry,
        localRoms: List<RomEntry>,
        installedMetaByUri: Map<String, SgwInstalledMeta>,
    ): RomEntry? {
        if (localRoms.isEmpty()) return null

        val isTranslatedEntry = isTranslatedCatalogEntry(entry)
        val entryTargetVer = effectiveVersion(entry)
        val entryRegions = normalizeRegions(entry.regions)
        val metaByFileName = buildMetaByFileName(installedMetaByUri)
        val remoteMd5 = entry.md5?.trim()?.lowercase(Locale.ROOT).orEmpty()

        for (rom in localRoms) {
            val romPlatform = SgwPlatform.fromNativeSystem(rom.systemId)
            if (romPlatform != entry.platform) continue

            // Exact MD5 match proves identical ROM payload
            val localMd5 = rom.md5.trim().lowercase(Locale.ROOT)
            if (localMd5.isNotBlank() && remoteMd5.isNotBlank() && localMd5 == remoteMd5) {
                return rom
            }

            val exactMeta = installedMetaByUri[rom.uriString]
            val meta = (exactMeta ?: metaByFileName[rom.fileName.lowercase(Locale.ROOT)])
                ?.takeIf { it.platform == null || it.platform == entry.platform }

            // Check A: recorded SgwInstalledMeta
            if (meta != null && meta.gameId > 0) {
                if (meta.gameId == entry.id && meta.isTranslated == isTranslatedEntry) {
                    val sameRelease = !isTranslatedEntry ||
                        meta.releaseId <= 0 ||
                        entry.translationReleaseId == null ||
                        entry.translationReleaseId <= 0 ||
                        meta.releaseId == entry.translationReleaseId
                    if (sameRelease) {
                        val metaEffectiveVer = if (isTranslatedEntry) {
                            metaEffectiveVersion(meta)
                        } else {
                            stripVersionPrefix(meta.version)
                        }
                        if (!isRemoteNewer(metaEffectiveVer, entryTargetVer)) {
                            return rom
                        }
                    }
                }
                if (exactMeta != null && exactMeta.gameId > 0 && exactMeta.gameId != entry.id) {
                    continue
                }
            }

            // Check B: pre-existing local ROM without matching SGW meta
            val localTranslated = isRomTranslated(rom, meta)
            if (localTranslated != isTranslatedEntry) continue
            if (localTranslated && !translatorsCompatible(rom, meta, entry)) continue

            // Exact downloadable file hash match (md5 or crc, never serialId)
            if (matchesExactFileHash(rom, entry)) {
                return rom
            }

            // Otherwise require strict identity + compatible region + exact version match
            if (!matchesIdentity(rom, entry)) continue

            val localRegions = resolveLocalRegions(rom, meta)
            if (!regionsCompatibleForExactMatch(localRegions, entryRegions)) continue

            val localVer = localVersionForRom(rom, meta)
            if (isRemoteNewer(localVer, entryTargetVer)) continue
            if (compareVersions(localVer ?: "1.0", entryTargetVer.ifBlank { "1.0" }) != 0) continue

            return rom
        }
        return null
    }

    fun findExistingRomForReplacement(
        entry: SgwGameEntry,
        localRoms: List<RomEntry>,
        installedMetaByUri: Map<String, SgwInstalledMeta>,
        updates: List<SgwUpdateCandidate> = emptyList(),
    ): RomEntry? {
        findMatchingUpdate(entry, updates)?.localRom?.let { return it }
        findInstalledRomForEntry(entry, localRoms, installedMetaByUri)?.let { return it }
        if (localRoms.isEmpty()) return null

        val isTranslatedEntry = isTranslatedCatalogEntry(entry)
        val entryRegions = normalizeRegions(entry.regions)
        val targetFileName = entry.fileName?.trim().orEmpty()
        val metaByFileName = buildMetaByFileName(installedMetaByUri)

        if (targetFileName.isNotBlank()) {
            for (rom in localRoms) {
                if (SgwPlatform.fromNativeSystem(rom.systemId) != entry.platform) continue
                if (rom.fileName.equals(targetFileName, ignoreCase = true)) {
                    return rom
                }
            }
        }

        for (rom in localRoms) {
            if (SgwPlatform.fromNativeSystem(rom.systemId) != entry.platform) continue
            val exactMeta = installedMetaByUri[rom.uriString]
            val meta = (exactMeta ?: metaByFileName[rom.fileName.lowercase(Locale.ROOT)])
                ?.takeIf { it.platform == null || it.platform == entry.platform }
            val sameGameId = meta != null && meta.gameId > 0 && meta.gameId == entry.id
            if (!sameGameId && !matchesIdentity(rom, entry)) continue

            val localRegions = resolveLocalRegions(rom, meta)
            if (!regionsCompatibleForExactMatch(localRegions, entryRegions)) continue

            val localTranslated = isRomTranslated(rom, meta)
            if (localTranslated != isTranslatedEntry) continue
            if (localTranslated && !translatorsCompatible(rom, meta, entry)) continue
            return rom
        }
        return null
    }

    fun evaluateEntryStatus(
        entry: SgwGameEntry,
        localRoms: List<RomEntry>,
        installedMetaByUri: Map<String, SgwInstalledMeta>,
        updates: List<SgwUpdateCandidate>,
    ): SgwEntryStatus {
        if (findMatchingUpdate(entry, updates) != null) {
            return SgwEntryStatus.UPDATE_AVAILABLE
        }
        if (findInstalledRomForEntry(entry, localRoms, installedMetaByUri) != null) {
            return SgwEntryStatus.INSTALLED
        }
        return SgwEntryStatus.NOT_INSTALLED
    }

    fun findUpdates(
        localRoms: List<RomEntry>,
        mainEntries: List<SgwGameEntry>,
        translationEntries: List<SgwGameEntry>,
        installedMetaByUri: Map<String, SgwInstalledMeta> = emptyMap(),
    ): List<SgwUpdateCandidate> {
        return findUpdatesImpl(localRoms, mainEntries, translationEntries, installedMetaByUri)
    }

    internal fun normalizeRegions(regions: List<String>): List<String> {
        val out = LinkedHashSet<String>()
        for (item in regions) {
            for (part in item.split(REGION_SPLIT_REGEX)) {
                mapExplicitRegionToken(part)?.let(out::add)
            }
        }
        return out.toList()
    }
}
