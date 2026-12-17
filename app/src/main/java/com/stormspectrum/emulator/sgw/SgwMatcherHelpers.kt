package com.stormspectrum.emulator.sgw

import com.stormspectrum.emulator.model.RomEntry
import java.util.Locale

internal val REGION_SPLIT_REGEX = Regex("""[,/|+;]+""")
internal val FOUR_CHAR_GAME_CODE_REGEX = Regex("""(?:^|-)\s*([A-Z0-9]{4})\s*(?:-|$)""")

private val STORM_TEAM_TAG_REGEX = Regex(
    """(?i)(?:^|[\s._\-\[\(\{+,/])storm[\s._-]*team(?:$|[\s._\-\]\)\}+,/])"""
)

private val KNOWN_THIRD_PARTY_TEAMS: List<Pair<Regex, String>> = listOf(
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])shedevr(?:$|[\s._\-\]\)\}+,/])""") to "Shedevr",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])chief[\s._-]*net(?:$|[\s._\-\]\)\}+,/])""") to "Chief-NET",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])magic[\s._-]*team(?:$|[\s._\-\]\)\}+,/])""") to "Magic Team",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])kudos(?:$|[\s._\-\]\)\}+,/])""") to "Kudos",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])vector(?:$|[\s._\-\]\)\}+,/])""") to "Vector",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])paradox(?:$|[\s._\-\]\)\}+,/])""") to "Paradox",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])rgr(?:$|[\s._\-\]\)\}+,/])""") to "RGR",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])lupus(?:$|[\s._\-\]\)\}+,/])""") to "Lupus",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])griever(?:$|[\s._\-\]\)\}+,/])""") to "Griever",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])golden[\s._-]*leon(?:$|[\s._\-\]\)\}+,/])""") to "Golden Leon",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])new[\s._-]*game(?:$|[\s._\-\]\)\}+,/])""") to "NewGame",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])russian[\s._-]*studio(?:$|[\s._\-\]\)\}+,/])""") to "Russian Studio",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])pilgrim(?:$|[\s._\-\]\)\}+,/])""") to "Pilgrim",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])siberian(?:$|[\s._\-\]\)\}+,/])""") to "Siberian",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])guyver(?:$|[\s._\-\]\)\}+,/])""") to "Guyver",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])gbatemp(?:$|[\s._\-\]\)\}+,/])""") to "GBAtemp",
    Regex("""(?i)(?:^|[\s._\-\[\(\{+,/])exclusive(?:$|[\s._\-\]\)\}+,/])""") to "Exclusive",
)

internal fun matchesExactFileHash(rom: RomEntry, remote: SgwGameEntry): Boolean {
    val localMd5 = rom.md5.trim().lowercase(Locale.ROOT)
    val remoteMd5 = remote.md5?.trim()?.lowercase(Locale.ROOT).orEmpty()
    if (localMd5.isNotBlank() && remoteMd5.isNotBlank() && localMd5 == remoteMd5) {
        return true
    }
    val remoteCrc = remote.crc?.trim()?.lowercase(Locale.ROOT)?.padStart(8, '0').orEmpty()
    val localCrc = romCrcHex(rom)
    if (localCrc.isNotBlank() && remoteCrc.isNotBlank() && remoteCrc != "00000000" && localCrc == remoteCrc) {
        return true
    }
    return false
}

internal fun matchesIdentity(rom: RomEntry, entry: SgwGameEntry): Boolean {
    val localNorm = SgwVersionMatcher.normalizeTitle(rom.fileName)
        .ifBlank { SgwVersionMatcher.normalizeTitle(rom.displayTitle) }
        .ifBlank { SgwVersionMatcher.normalizeTitle(rom.internalTitle) }
    if (localNorm.isNotBlank() && localNorm == entry.normalizedTitle) {
        return true
    }
    val localCode = "".trim().uppercase(Locale.ROOT)
    if (localCode.length == 4 && entry.codeName?.contains(localCode, ignoreCase = true) == true) {
        return true
    }
    val localCrc = romCrcHex(rom)
    val localMd5 = rom.md5.trim().lowercase(Locale.ROOT)
    val serial = entry.serialId?.trim()?.lowercase(Locale.ROOT).orEmpty()
    if (serial.isNotBlank()) {
        if (localCrc.isNotBlank() && serial.padStart(8, '0') == localCrc) return true
        if (localMd5.isNotBlank() && serial == localMd5) return true
    }
    return matchesExactFileHash(rom, entry)
}

internal fun regionsCompatibleForExactMatch(localRegions: List<String>, entryRegions: List<String>): Boolean {
    if (entryRegions == listOf("WW") && localRegions.any { it != "WW" }) {
        return false
    }
    if (localRegions.isNotEmpty() && entryRegions.isNotEmpty()) {
        return localRegions.any { it in entryRegions }
    }
    return true
}

internal fun isRomTranslated(rom: RomEntry, meta: SgwInstalledMeta?): Boolean {
    return (meta?.isTranslated == true) ||
        (meta?.isRussian == true) ||
        (meta?.isStormTeam == true) ||
        rom.region.equals("Russia", ignoreCase = true) ||
        SgwVersionMatcher.hasTranslationMarker(rom.fileName) ||
        SgwVersionMatcher.hasTranslationMarker(rom.displayTitle) ||
        SgwVersionMatcher.hasTranslationMarker(rom.internalTitle) ||
        rom.softPatchUri.isNotBlank()
}

private fun mentionsStormTeam(vararg sources: String?): Boolean {
    return sources.any { !it.isNullOrBlank() && STORM_TEAM_TAG_REGEX.containsMatchIn(it) }
}

private fun extractKnownThirdPartyTeam(vararg sources: String?): String? {
    for (source in sources) {
        if (source.isNullOrBlank()) continue
        for ((regex, canonical) in KNOWN_THIRD_PARTY_TEAMS) {
            if (regex.containsMatchIn(source)) {
                return canonical
            }
        }
    }
    return null
}

internal fun translatorsCompatible(rom: RomEntry, meta: SgwInstalledMeta?, entry: SgwGameEntry): Boolean {
    if (!SgwVersionMatcher.isTranslatedCatalogEntry(entry)) return false

    if (meta != null && (meta.isStormTeam || !meta.translatorTeam.isNullOrBlank())) {
        val localStorm = meta.isStormTeam || meta.translatorTeam?.contains("STORM", ignoreCase = true) == true
        if (localStorm != entry.isStormTeam) return false
        if (!localStorm && !meta.translatorTeam.isNullOrBlank() && !entry.translatorTeam.isNullOrBlank()) {
            return meta.translatorTeam.trim().equals(entry.translatorTeam.trim(), ignoreCase = true)
        }
        return true
    }

    if (mentionsStormTeam(rom.fileName, rom.displayTitle, rom.internalTitle)) {
        return entry.isStormTeam || entry.translatorTeam.isNullOrBlank()
    }

    val rivalTeam = extractKnownThirdPartyTeam(rom.fileName, rom.displayTitle, rom.internalTitle)
    if (rivalTeam != null) {
        if (entry.isStormTeam) return false
        val remoteTeam = entry.translatorTeam?.trim().orEmpty()
        if (remoteTeam.isNotBlank()) {
            return remoteTeam.contains(rivalTeam, ignoreCase = true) ||
                rivalTeam.contains(remoteTeam, ignoreCase = true)
        }
        return true
    }

    return true
}

internal fun metaEffectiveVersion(meta: SgwInstalledMeta): String {
    return SgwVersionMatcher.stripVersionPrefix(meta.translationVersion)
        .ifBlank { SgwVersionMatcher.stripVersionPrefix(meta.version) }
}

internal fun localVersionForRom(rom: RomEntry, meta: SgwInstalledMeta?): String? {
    val fromMeta = meta?.let(::metaEffectiveVersion)?.takeIf { it.isNotBlank() }
    if (fromMeta != null) return fromMeta
    return SgwVersionMatcher.extractVersion(rom.fileName) ?: SgwVersionMatcher.extractVersion(rom.internalTitle)
}

internal fun resolveLocalRegions(rom: RomEntry, meta: SgwInstalledMeta?): List<String> {
    val extracted = SgwVersionMatcher.extractRegionsFromRom("", rom.fileName, rom.displayTitle)
    if (extracted.isNotEmpty()) return SgwVersionMatcher.normalizeRegions(extracted)
    return SgwVersionMatcher.normalizeRegions(meta?.regions.orEmpty())
}

internal fun buildMetaByFileName(installedMetaByUri: Map<String, SgwInstalledMeta>): Map<String, SgwInstalledMeta> {
    val map = HashMap<String, SgwInstalledMeta>()
    for (meta in installedMetaByUri.values) {
        val name = meta.fileName.trim().lowercase(Locale.ROOT)
        if (name.isNotBlank()) {
            map[name] = meta
        }
    }
    return map
}

internal fun indexByCode(entries: List<SgwGameEntry>): Map<Pair<SgwPlatform, String>, List<SgwGameEntry>> {
    val map = HashMap<Pair<SgwPlatform, String>, MutableList<SgwGameEntry>>()
    for (entry in entries) {
        val codeName = entry.codeName?.uppercase(Locale.ROOT).orEmpty()
        if (codeName.isBlank()) continue
        val m = FOUR_CHAR_GAME_CODE_REGEX.find(codeName)
        val code4 = m?.groupValues?.getOrNull(1) ?: codeName.takeIf { it.length == 4 }
        if (!code4.isNullOrBlank()) {
            map.getOrPut(entry.platform to code4) { ArrayList() }.add(entry)
        }
    }
    return map
}

internal fun indexByHash(entries: List<SgwGameEntry>): Map<Pair<SgwPlatform, String>, List<SgwGameEntry>> {
    val map = HashMap<Pair<SgwPlatform, String>, MutableList<SgwGameEntry>>()
    for (entry in entries) {
        val serial = entry.serialId?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (serial.isNotBlank()) {
            val normSerial = if (serial.length <= 8) serial.padStart(8, '0') else serial
            map.getOrPut(entry.platform to normSerial) { ArrayList() }.add(entry)
        }
        val crc = entry.crc?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (crc.isNotBlank() && crc != "00000000") {
            map.getOrPut(entry.platform to crc.padStart(8, '0')) { ArrayList() }.add(entry)
        }
        val md5 = entry.md5?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (md5.isNotBlank()) {
            map.getOrPut(entry.platform to md5) { ArrayList() }.add(entry)
        }
    }
    return map
}

internal fun romCrcHex(rom: RomEntry): String {
    if (rom.crc32 == 0L) return ""
    return rom.crc32.toString(16).lowercase(Locale.ROOT).padStart(8, '0')
}

internal fun mapExplicitRegionToken(raw: String): String? {
    return when (raw.trim().uppercase(Locale.ROOT)) {
        "US", "USA", "U" -> "US"
        "EU", "EUR", "EUROPE", "E" -> "EU"
        "JP", "JPN", "JAPAN", "J" -> "JP"
        "WW", "WORLD", "W", "WLD" -> "WW"
        "AU", "AUS", "AUSTRALIA" -> "AU"
        "RU", "RUS", "RUSSIA" -> "RU"
        "BR", "BRA", "BRAZIL" -> "BR"
        "KR", "KOR", "KOREA" -> "KR"
        else -> null
    }
}
