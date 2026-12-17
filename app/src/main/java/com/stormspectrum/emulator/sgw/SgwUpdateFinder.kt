package com.stormspectrum.emulator.sgw

import com.stormspectrum.emulator.model.RomEntry
import java.util.Locale

private data class RemoteTargetKey(
    val platform: SgwPlatform,
    val targetIdKey: String,
    val isTranslated: Boolean,
    val translationReleaseId: Int,
)

private data class UpdateObservation(
    val rom: RomEntry,
    val localMeta: SgwInstalledMeta?,
    val localVer: String?,
    val remoteEntry: SgwGameEntry,
    val isAlreadyUpToDate: Boolean,
    val candidate: SgwUpdateCandidate?,
)

private fun remoteTargetKey(entry: SgwGameEntry): RemoteTargetKey {
    val translated = SgwVersionMatcher.isTranslatedCatalogEntry(entry)
    val targetIdKey = if (entry.id > 0) {
        "id:${entry.id}"
    } else {
        "title:${entry.normalizedTitle.ifBlank { SgwVersionMatcher.normalizeTitle(entry.title) }}"
    }
    return RemoteTargetKey(
        platform = entry.platform,
        targetIdKey = targetIdKey,
        isTranslated = translated,
        translationReleaseId = if (translated) (entry.translationReleaseId ?: 0) else 0,
    )
}

internal fun findUpdatesImpl(
    localRoms: List<RomEntry>,
    mainEntries: List<SgwGameEntry>,
    translationEntries: List<SgwGameEntry>,
    installedMetaByUri: Map<String, SgwInstalledMeta>,
): List<SgwUpdateCandidate> {
    if (localRoms.isEmpty()) return emptyList()

    val allTransPool = (translationEntries + mainEntries.filter(SgwVersionMatcher::isTranslatedCatalogEntry))
        .distinctBy { it.entryKey }

    val mainByPlatformId = mainEntries.groupBy { it.platform to it.id }
    val mainByPlatformTitle = mainEntries.groupBy { it.platform to it.normalizedTitle }
    val mainByPlatformCode = indexByCode(mainEntries)
    val mainByPlatformHash = indexByHash(mainEntries)

    val transByPlatformId = allTransPool.groupBy { it.platform to it.id }
    val transByPlatformTitle = allTransPool.groupBy { it.platform to it.normalizedTitle }
    val transByPlatformCode = indexByCode(allTransPool)
    val transByPlatformHash = indexByHash(allTransPool)

    val metaByFileName = buildMetaByFileName(installedMetaByUri)
    val observationsByTarget = LinkedHashMap<RemoteTargetKey, MutableList<UpdateObservation>>()

    for (rom in localRoms) {
        val platform = SgwPlatform.fromNativeSystem(rom.systemId)
        val exactMeta = installedMetaByUri[rom.uriString]
        val localMeta = (exactMeta ?: metaByFileName[rom.fileName.lowercase(Locale.ROOT)])
            ?.takeIf { it.platform == null || it.platform == platform }

        val localVer = localVersionForRom(rom, localMeta)
        val localTranslated = isRomTranslated(rom, localMeta)
        val localRegions = resolveLocalRegions(rom, localMeta)
        val localCode = "".trim().uppercase(Locale.ROOT)
        val key = SgwVersionMatcher.normalizeTitle(rom.fileName)
            .ifBlank { SgwVersionMatcher.normalizeTitle(rom.displayTitle) }
            .ifBlank { SgwVersionMatcher.normalizeTitle(rom.internalTitle) }

        val hasMetaId = localMeta != null && localMeta.gameId > 0
        if (key.length < 2 && localCode.length != 4 && !hasMetaId) continue

        val transCandidates = if (localTranslated) {
            gatherCandidates(
                rom = rom,
                platform = platform,
                key = key,
                localCode = localCode,
                localMeta = localMeta,
                localRegions = localRegions,
                byId = transByPlatformId,
                byTitle = transByPlatformTitle,
                byCode = transByPlatformCode,
                byHash = transByPlatformHash,
            ).filter { entry ->
                SgwVersionMatcher.isTranslatedCatalogEntry(entry) && translatorsCompatible(rom, localMeta, entry)
            }
        } else {
            emptyList()
        }
        val mainCandidates = if (!localTranslated) {
            gatherCandidates(
                rom = rom,
                platform = platform,
                key = key,
                localCode = localCode,
                localMeta = localMeta,
                localRegions = localRegions,
                byId = mainByPlatformId,
                byTitle = mainByPlatformTitle,
                byCode = mainByPlatformCode,
                byHash = mainByPlatformHash,
            ).filter { entry -> !SgwVersionMatcher.isTranslatedCatalogEntry(entry) }
        } else {
            emptyList()
        }

        val transMatch = pickBestMatchingEntry(transCandidates, rom, localMeta, localRegions)
        val mainMatch = pickBestMatchingEntry(mainCandidates, rom, localMeta, localRegions)

        val observation = evaluateUpdateObservation(
            rom = rom,
            localMeta = localMeta,
            localVer = localVer,
            localTranslated = localTranslated,
            mainMatch = mainMatch,
            transMatch = transMatch,
        )
        if (observation != null) {
            val targetKey = remoteTargetKey(observation.remoteEntry)
            observationsByTarget.getOrPut(targetKey) { ArrayList(2) }.add(observation)
        }
    }

    val updates = ArrayList<SgwUpdateCandidate>(observationsByTarget.size)
    for (group in observationsByTarget.values) {
        if (group.any { it.isAlreadyUpToDate }) continue
        pickBestUpdateObservation(group)?.let(updates::add)
    }
    return updates
}

private fun evaluateUpdateObservation(
    rom: RomEntry,
    localMeta: SgwInstalledMeta?,
    localVer: String?,
    localTranslated: Boolean,
    mainMatch: SgwGameEntry?,
    transMatch: SgwGameEntry?,
): UpdateObservation? {
    if (localTranslated) {
        if (transMatch != null &&
            SgwVersionMatcher.isTranslatedCatalogEntry(transMatch) &&
            translatorsCompatible(rom, localMeta, transMatch)
        ) {
            val remoteVer = SgwVersionMatcher.effectiveVersion(transMatch)
            val upToDate = isAlreadyUpToDate(rom, localMeta, localVer, true, transMatch) ||
                !SgwVersionMatcher.isRemoteNewer(localVer, remoteVer)
            val cand = if (!upToDate) {
                SgwUpdateCandidate(rom, localVer, transMatch, SgwUpdateReason.TRANSLATION_UPDATE)
            } else {
                null
            }
            return UpdateObservation(rom, localMeta, localVer, transMatch, upToDate, cand)
        }
        return null
    }

    if (mainMatch != null && !SgwVersionMatcher.isTranslatedCatalogEntry(mainMatch)) {
        val remoteVer = SgwVersionMatcher.effectiveVersion(mainMatch)
        val upToDate = isAlreadyUpToDate(rom, localMeta, localVer, false, mainMatch) ||
            !SgwVersionMatcher.isRemoteNewer(localVer, remoteVer)
        val cand = if (!upToDate) {
            SgwUpdateCandidate(rom, localVer, mainMatch, SgwUpdateReason.NEWER_VERSION)
        } else {
            null
        }
        return UpdateObservation(rom, localMeta, localVer, mainMatch, upToDate, cand)
    }
    return null
}

private fun pickBestUpdateObservation(observations: List<UpdateObservation>): SgwUpdateCandidate? {
    val candidates = observations.mapNotNull { obs -> obs.candidate?.let { obs to it } }
    if (candidates.isEmpty()) return null
    if (candidates.size == 1) return candidates[0].second
    return candidates.maxWithOrNull { (obsA, candA), (obsB, candB) ->
        val metaIdA = if (obsA.localMeta?.gameId == candA.remoteEntry.id && candA.remoteEntry.id > 0) 1 else 0
        val metaIdB = if (obsB.localMeta?.gameId == candB.remoteEntry.id && candB.remoteEntry.id > 0) 1 else 0
        if (metaIdA != metaIdB) return@maxWithOrNull metaIdA.compareTo(metaIdB)

        val platA = if (SgwPlatform.fromNativeSystem(obsA.rom.systemId) == candA.remoteEntry.platform) 1 else 0
        val platB = if (SgwPlatform.fromNativeSystem(obsB.rom.systemId) == candB.remoteEntry.platform) 1 else 0
        if (platA != platB) return@maxWithOrNull platA.compareTo(platB)

        val verCmp = SgwVersionMatcher.compareVersions(obsA.localVer ?: "1.0", obsB.localVer ?: "1.0")
        if (verCmp != 0) return@maxWithOrNull verCmp

        val hasMetaA = if (obsA.localMeta != null) 1 else 0
        val hasMetaB = if (obsB.localMeta != null) 1 else 0
        hasMetaA.compareTo(hasMetaB)
    }?.second
}

private fun gatherCandidates(
    rom: RomEntry,
    platform: SgwPlatform,
    key: String,
    localCode: String,
    localMeta: SgwInstalledMeta?,
    localRegions: List<String>,
    byId: Map<Pair<SgwPlatform, Int>, List<SgwGameEntry>>,
    byTitle: Map<Pair<SgwPlatform, String>, List<SgwGameEntry>>,
    byCode: Map<Pair<SgwPlatform, String>, List<SgwGameEntry>>,
    byHash: Map<Pair<SgwPlatform, String>, List<SgwGameEntry>>,
): List<SgwGameEntry> {
    val raw = LinkedHashMap<String, SgwGameEntry>()
    if (localMeta != null && localMeta.gameId > 0) {
        byId[platform to localMeta.gameId].orEmpty().forEach { raw[it.entryKey] = it }
    }
    val exactTitleHits = if (key.length >= 2) byTitle[platform to key].orEmpty() else emptyList()
    exactTitleHits.forEach { raw[it.entryKey] = it }
    if (exactTitleHits.isEmpty() && localCode.length == 4) {
        val variantKeys = linkedSetOf(
            SgwVersionMatcher.normalizeTitle(rom.cleanTitleBeforeYear),
            key.replace(Regex("""\s+(?:19|20)\d{2}$"""), "").trim(),
            SgwVersionMatcher.normalizeTitle(rom.displayTitle.substringBefore(" - ")),
            SgwVersionMatcher.normalizeTitle(rom.displayTitle.substringBefore(": ")),
        )
        for (variant in variantKeys) {
            if (variant.length >= 2 && variant != key) {
                byTitle[platform to variant].orEmpty().forEach { entry ->
                    if (entry.codeName.isNullOrBlank() || entry.codeName.contains(localCode, ignoreCase = true)) {
                        raw[entry.entryKey] = entry
                    }
                }
            }
        }
    }
    if (localCode.length == 4) {
        byCode[platform to localCode].orEmpty().forEach { raw[it.entryKey] = it }
    }
    val localCrc = romCrcHex(rom)
    if (localCrc.isNotBlank()) {
        byHash[platform to localCrc].orEmpty().forEach { raw[it.entryKey] = it }
    }
    val localMd5 = rom.md5.trim().lowercase(Locale.ROOT)
    if (localMd5.isNotBlank()) {
        byHash[platform to localMd5].orEmpty().forEach { raw[it.entryKey] = it }
    }

    return raw.values.filter { entry ->
        val idMatch = localMeta != null && localMeta.gameId > 0 && localMeta.gameId == entry.id
        if (idMatch) {
            true
        } else {
            val entryRegions = SgwVersionMatcher.normalizeRegions(entry.regions)
            regionsCompatibleForExactMatch(localRegions, entryRegions)
        }
    }
}

private fun pickBestMatchingEntry(
    candidates: List<SgwGameEntry>,
    rom: RomEntry,
    localMeta: SgwInstalledMeta?,
    localRegions: List<String>,
): SgwGameEntry? {
    if (candidates.isEmpty()) return null
    if (candidates.size == 1) return candidates[0]

    val localCode = "".trim().uppercase(Locale.ROOT)

    return candidates.maxWithOrNull { a, b ->
        val aIdMatch = if (localMeta != null && localMeta.gameId > 0 && localMeta.gameId == a.id) 1 else 0
        val bIdMatch = if (localMeta != null && localMeta.gameId > 0 && localMeta.gameId == b.id) 1 else 0
        if (aIdMatch != bIdMatch) return@maxWithOrNull aIdMatch.compareTo(bIdMatch)

        val aHashMatch = if (matchesExactFileHash(rom, a)) 1 else 0
        val bHashMatch = if (matchesExactFileHash(rom, b)) 1 else 0
        if (aHashMatch != bHashMatch) return@maxWithOrNull aHashMatch.compareTo(bHashMatch)

        val aCodeMatch = if (localCode.length == 4 && a.codeName?.contains(localCode, ignoreCase = true) == true) 1 else 0
        val bCodeMatch = if (localCode.length == 4 && b.codeName?.contains(localCode, ignoreCase = true) == true) 1 else 0
        if (aCodeMatch != bCodeMatch) return@maxWithOrNull aCodeMatch.compareTo(bCodeMatch)

        val aRegs = SgwVersionMatcher.normalizeRegions(a.regions)
        val bRegs = SgwVersionMatcher.normalizeRegions(b.regions)
        val aRegScore = regionMatchScore(localRegions, aRegs)
        val bRegScore = regionMatchScore(localRegions, bRegs)
        if (aRegScore != bRegScore) return@maxWithOrNull aRegScore.compareTo(bRegScore)

        val aStorm = if (a.isStormTeam) 1 else 0
        val bStorm = if (b.isStormTeam) 1 else 0
        if (aStorm != bStorm) return@maxWithOrNull aStorm.compareTo(bStorm)

        SgwVersionMatcher.compareVersions(
            SgwVersionMatcher.effectiveVersion(a),
            SgwVersionMatcher.effectiveVersion(b),
        )
    }
}

private fun regionMatchScore(localRegions: List<String>, entryRegions: List<String>): Int {
    if (localRegions.isNotEmpty() && entryRegions.isNotEmpty()) {
        if (localRegions.any { it in entryRegions }) return 2
        return 0
    }
    return if (entryRegions.isEmpty()) 1 else 0
}

private fun isAlreadyUpToDate(
    rom: RomEntry,
    localMeta: SgwInstalledMeta?,
    localVer: String?,
    localTranslated: Boolean,
    match: SgwGameEntry,
): Boolean {
    val matchTranslated = SgwVersionMatcher.isTranslatedCatalogEntry(match)
    val targetVer = SgwVersionMatcher.effectiveVersion(match)
    if (localMeta != null && localMeta.gameId == match.id && localMeta.isTranslated == matchTranslated &&
        (!matchTranslated || localMeta.releaseId <= 0 || match.translationReleaseId == null || match.translationReleaseId <= 0 || localMeta.releaseId == match.translationReleaseId)
    ) {
        val metaEffectiveVer = if (matchTranslated) {
            metaEffectiveVersion(localMeta)
        } else {
            SgwVersionMatcher.stripVersionPrefix(localMeta.version)
        }
        if (!SgwVersionMatcher.isRemoteNewer(metaEffectiveVer, targetVer)) {
            return true
        }
    }
    if (localVer.isNullOrBlank() && (targetVer.isBlank() || SgwVersionMatcher.compareVersions("1.0", targetVer) == 0)) {
        return true
    }
    if (rom.romSize > 0L && match.fileSizeBytes > 0L && rom.romSize == match.fileSizeBytes &&
        SgwVersionMatcher.compareVersions(localVer ?: "1.0", targetVer.ifBlank { "1.0" }) == 0 &&
        localTranslated == matchTranslated
    ) {
        return true
    }
    if (localTranslated == matchTranslated && matchesExactFileHash(rom, match)) {
        return true
    }
    return false
}
