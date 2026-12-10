package com.stormspectrum.emulator.sgw

import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.RomModFilter
import com.stormspectrum.emulator.model.RomModTagExtractor
import com.stormspectrum.emulator.model.SpectrumSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SgwVersionMatcherAndModTagTest {

    private fun makeRom(
        fileName: String,
        systemId: Int = SpectrumSystem.ZX_SPECTRUM.sysId,
        region: String = "World",
        crc32: Long = 0L,
        md5: String = "",
        romSize: Long = 0L,
        internalTitle: String = "",
    ): RomEntry {
        return RomEntry(
            uriString = "file:///roms/$fileName",
            fileName = fileName,
            internalTitle = internalTitle,
            systemId = systemId,
            region = region,
            crc32 = crc32,
            md5 = md5,
            romSize = romSize,
        )
    }

    private fun makeEntry(
        id: Int,
        title: String,
        platform: SgwPlatform = SgwPlatform.ZX_SPECTRUM,
        version: String = "1.0",
        gameVersion: String? = version,
        sourceKind: SgwSourceKind = SgwSourceKind.MAIN_CATALOG,
        hasTranslation: Boolean = false,
        translatorTeam: String? = null,
        translationReleaseId: Int? = null,
        isStormTeam: Boolean = false,
        regions: List<String> = emptyList(),
        codeName: String? = null,
        translationVersion: String? = null,
        md5: String? = null,
        crc: String? = null,
        fileName: String? = null,
    ): SgwGameEntry {
        return SgwGameEntry(
            id = id,
            title = title,
            normalizedTitle = SgwVersionMatcher.normalizeTitle(title),
            platform = platform,
            version = version,
            releaseYear = 1987,
            fileSizeBytes = 65_536L,
            coverUrl = null,
            downloadUrl = "https://stormgamesworld.ru/api/games/$id/download",
            fallbackDownloadUrl = null,
            sourceKind = sourceKind,
            hasTranslation = hasTranslation,
            translatorTeam = translatorTeam,
            translationReleaseId = translationReleaseId,
            isStormTeam = isStormTeam,
            regions = regions,
            codeName = codeName,
            serialId = null,
            translationVersion = translationVersion,
            md5 = md5,
            crc = crc,
            fileName = fileName,
            gameVersion = gameVersion,
        )
    }

    @Test
    fun `translated local spectrum tap without literal storm team in filename detects update 1_0 to 1_6`() {
        val localRom = makeRom(
            fileName = "Saboteur II - Avenging Angel (1987) [EU] [MOD - M. RUS] (1.0).tap",
            systemId = SpectrumSystem.ZX_SPECTRUM.sysId,
            md5 = "00000000000000000000000000000001",
            romSize = 65_536L,
        )
        val mainEntry = makeEntry(
            id = 4101,
            title = "Saboteur II - Avenging Angel",
            version = "1.0",
            hasTranslation = false,
            regions = listOf("EU"),
        )
        val transEntry = makeEntry(
            id = 4102,
            title = "Saboteur II - Avenging Angel",
            version = "1.0",
            sourceKind = SgwSourceKind.TRANSLATION,
            hasTranslation = true,
            translatorTeam = "STORM TEAM",
            translationReleaseId = 9101,
            isStormTeam = true,
            regions = listOf("EU"),
            translationVersion = "1.6",
            md5 = "1FAB205484F1A2B20493C9ED7DBCF107",
        )

        val updates = SgwVersionMatcher.findUpdates(
            localRoms = listOf(localRom),
            mainEntries = listOf(mainEntry),
            translationEntries = listOf(transEntry),
        )
        assertEquals(1, updates.size)
        val cand = updates.first()
        assertEquals(4102, cand.remoteEntry.id)
        assertEquals("1.0", cand.localVersion)
        assertEquals(SgwUpdateReason.TRANSLATION_UPDATE, cand.updateReason)

        val status = SgwVersionMatcher.evaluateEntryStatus(transEntry, listOf(localRom), emptyMap(), updates)
        assertEquals(SgwEntryStatus.UPDATE_AVAILABLE, status)
    }

    @Test
    fun `translated local rom with exact server md5 reports installed and no update`() {
        val localRom = makeRom(
            fileName = "Saboteur II - Avenging Angel (1987) [EU] [MOD - M. RUS] (1.0).tap",
            md5 = "1FAB205484F1A2B20493C9ED7DBCF107",
            romSize = 65_536L,
        )
        val transEntry = makeEntry(
            id = 4102,
            title = "Saboteur II - Avenging Angel",
            version = "1.0",
            sourceKind = SgwSourceKind.TRANSLATION,
            hasTranslation = true,
            translatorTeam = "STORM TEAM",
            translationReleaseId = 9101,
            isStormTeam = true,
            regions = listOf("EU"),
            translationVersion = "1.6",
            md5 = "1FAB205484F1A2B20493C9ED7DBCF107",
        )

        val updates = SgwVersionMatcher.findUpdates(
            localRoms = listOf(localRom),
            mainEntries = emptyList(),
            translationEntries = listOf(transEntry),
        )
        assertTrue(updates.isEmpty())

        val status = SgwVersionMatcher.evaluateEntryStatus(transEntry, listOf(localRom), emptyMap(), updates)
        assertEquals(SgwEntryStatus.INSTALLED, status)
    }

    @Test
    fun `untranslated original rom stays isolated from translated entry and never offers 1_0 to 1_6`() {
        val localOriginal = makeRom(
            fileName = "Saboteur II - Avenging Angel (Europe).tap",
            md5 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
        )
        val mainEntry = makeEntry(
            id = 4101,
            title = "Saboteur II - Avenging Angel",
            version = "1.0",
            hasTranslation = false,
            regions = listOf("EU"),
        )
        val transEntry = makeEntry(
            id = 4102,
            title = "Saboteur II - Avenging Angel",
            version = "1.0",
            sourceKind = SgwSourceKind.TRANSLATION,
            hasTranslation = true,
            translatorTeam = "STORM TEAM",
            translationReleaseId = 9101,
            isStormTeam = true,
            regions = listOf("EU"),
            translationVersion = "1.6",
        )

        val updates = SgwVersionMatcher.findUpdates(
            localRoms = listOf(localOriginal),
            mainEntries = listOf(mainEntry),
            translationEntries = listOf(transEntry),
        )
        assertTrue(updates.isEmpty())

        assertEquals(
            SgwEntryStatus.INSTALLED,
            SgwVersionMatcher.evaluateEntryStatus(mainEntry, listOf(localOriginal), emptyMap(), updates),
        )
        assertEquals(
            SgwEntryStatus.NOT_INSTALLED,
            SgwVersionMatcher.evaluateEntryStatus(transEntry, listOf(localOriginal), emptyMap(), updates),
        )
    }

    @Test
    fun `explicit rival team in filename or meta is rejected against storm team entry`() {
        val rivalByFile = makeRom(
            fileName = "Dizzy - The Ultimate Cartoon Adventure [EU] [RUS Shedevr] (1.0).tap",
        )
        val rivalByMetaRom = makeRom(
            fileName = "Dizzy - The Ultimate Cartoon Adventure [EU] [RUS] (1.0).tap",
        )
        val rivalMeta = mapOf(
            rivalByMetaRom.uriString to SgwInstalledMeta(
                uriString = rivalByMetaRom.uriString,
                gameId = 888,
                platform = SgwPlatform.ZX_SPECTRUM,
                version = "1.0",
                translationVersion = "1.0",
                isRussian = true,
                isTranslated = true,
                isStormTeam = false,
                translatorTeam = "Shedevr",
                fileName = rivalByMetaRom.fileName,
            )
        )
        val stormEntry = makeEntry(
            id = 4203,
            title = "Dizzy - The Ultimate Cartoon Adventure",
            version = "1.0",
            sourceKind = SgwSourceKind.TRANSLATION,
            hasTranslation = true,
            translatorTeam = "STORM TEAM",
            translationReleaseId = 9001,
            isStormTeam = true,
            regions = listOf("EU"),
            translationVersion = "1.6",
        )

        val updatesFile = SgwVersionMatcher.findUpdates(
            localRoms = listOf(rivalByFile),
            mainEntries = emptyList(),
            translationEntries = listOf(stormEntry),
        )
        assertTrue(updatesFile.isEmpty())
        assertEquals(
            SgwEntryStatus.NOT_INSTALLED,
            SgwVersionMatcher.evaluateEntryStatus(stormEntry, listOf(rivalByFile), emptyMap(), updatesFile),
        )

        val updatesMeta = SgwVersionMatcher.findUpdates(
            localRoms = listOf(rivalByMetaRom),
            mainEntries = emptyList(),
            translationEntries = listOf(stormEntry),
            installedMetaByUri = rivalMeta,
        )
        assertTrue(updatesMeta.isEmpty())
        assertEquals(
            SgwEntryStatus.NOT_INSTALLED,
            SgwVersionMatcher.evaluateEntryStatus(stormEntry, listOf(rivalByMetaRom), rivalMeta, updatesMeta),
        )
    }

    @Test
    fun `multi-region rom and apostrophe ampersand normalization work across spectrum entries`() {
        val localMulti = makeRom(
            fileName = "Target Renegade (1988) [US, EU] [MOD - M. RUS] (1.0).tzx",
        )
        assertEquals(listOf("US", "EU"), SgwVersionMatcher.extractRegionsFromRom("", localMulti.fileName, localMulti.displayTitle))

        val entryMulti = makeEntry(
            id = 4301,
            title = "Target Renegade",
            version = "1.0",
            sourceKind = SgwSourceKind.TRANSLATION,
            hasTranslation = true,
            translatorTeam = "STORM TEAM",
            translationReleaseId = 9002,
            isStormTeam = true,
            regions = listOf("US, EU"),
            translationVersion = "1.1",
        )
        val updates = SgwVersionMatcher.findUpdates(
            localRoms = listOf(localMulti),
            mainEntries = emptyList(),
            translationEntries = listOf(entryMulti),
        )
        assertEquals(1, updates.size)
        assertEquals(4301, updates.first().remoteEntry.id)
        assertEquals(
            SgwEntryStatus.UPDATE_AVAILABLE,
            SgwVersionMatcher.evaluateEntryStatus(entryMulti, listOf(localMulti), emptyMap(), updates),
        )

        assertEquals(
            SgwVersionMatcher.normalizeTitle("Jet Set Willy"),
            SgwVersionMatcher.normalizeTitle("Jet Set Willy (Europe).z80"),
        )
        assertEquals(
            SgwVersionMatcher.normalizeTitle("Manic Miner & Friends"),
            SgwVersionMatcher.normalizeTitle("Manic Miner and Friends"),
        )
    }

    @Test
    fun `deduplicateCatalogEntries keeps original and translated separated and drops bare stubs`() {
        val original = makeEntry(
            id = 4502,
            title = "Elite",
            version = "1.0",
            hasTranslation = false,
            regions = listOf("EU"),
        )
        val bareStub = makeEntry(
            id = 4500,
            title = "Elite",
            version = "1.0",
            hasTranslation = true,
            translatorTeam = null,
            translationReleaseId = null,
            translationVersion = null,
            regions = listOf("EU"),
        )
        val stormTrans = makeEntry(
            id = 4503,
            title = "Elite",
            version = "1.0",
            sourceKind = SgwSourceKind.TRANSLATION,
            hasTranslation = true,
            translatorTeam = "STORM TEAM",
            translationReleaseId = 9001,
            isStormTeam = true,
            regions = listOf("EU"),
            translationVersion = "1.6",
        )
        val duplicateStormTrans = stormTrans.copy(
            id = 4504,
            coverUrl = "https://stormgamesworld.ru/covers/elite.jpg",
            fileSizeBytes = 0L,
        )

        val deduped = SgwCatalogRepository.deduplicateCatalogEntries(
            listOf(original, bareStub, stormTrans, duplicateStormTrans)
        )
        assertEquals(2, deduped.size)
        val origOut = deduped.firstOrNull { !SgwVersionMatcher.isTranslatedCatalogEntry(it) }
        val transOut = deduped.firstOrNull { SgwVersionMatcher.isTranslatedCatalogEntry(it) }
        assertNotNull(origOut)
        assertNotNull(transOut)
        assertEquals(4502, origOut!!.id)
        assertEquals(4503, transOut!!.id)
        assertEquals("https://stormgamesworld.ru/covers/elite.jpg", transOut.coverUrl)
    }

    @Test
    fun `rom mod tag extractor extracts sorts prioritizes russian tags and filters`() {
        val saboteurRus = makeRom("Saboteur II (1987) [EU] [MOD - M. RUS] (1.0).tap")
        val dizzyRus = makeRom("Dizzy (MOD - RUS 1.4) [128K - MOD].tzx")
        val ayOnly = makeRom("R-Type [AY - MOD].z80")
        val cleanRom = makeRom("Jetpac (1983).sna")

        val sabTags = RomModTagExtractor.extractModTags(saboteurRus)
        assertTrue(sabTags.isNotEmpty())
        assertTrue(sabTags.any { RomModTagExtractor.isRussianModTag(it) })
        assertNotNull(RomModTagExtractor.primaryModTag(saboteurRus))
        assertTrue(RomModTagExtractor.isRussianModTag(RomModTagExtractor.primaryModTag(saboteurRus)!!))

        val dizzyTags = RomModTagExtractor.extractModTags(dizzyRus)
        assertTrue(dizzyTags.size >= 2)
        assertTrue(RomModTagExtractor.isRussianModTag(dizzyTags.first()))
        assertTrue(dizzyTags.any { it.contains("128K", ignoreCase = true) })

        val ayTags = RomModTagExtractor.extractModTags(ayOnly)
        assertEquals(1, ayTags.size)
        assertFalse(RomModTagExtractor.isRussianModTag(ayTags.first()))
        assertTrue(ayTags.first().contains("AY", ignoreCase = true))

        assertTrue(RomModTagExtractor.extractModTags(cleanRom).isEmpty())
        assertNull(RomModTagExtractor.primaryModTag(cleanRom))

        val (options, totalMods) = RomModTagExtractor.collectAvailableModOptions(
            listOf(saboteurRus, dizzyRus, ayOnly, cleanRom)
        )
        assertEquals(3, totalMods)
        assertTrue(options.isNotEmpty())
        assertTrue(RomModTagExtractor.isRussianModTag(options.first().tag))

        assertTrue(RomModTagExtractor.matchesModFilter(cleanRom, RomModFilter.NONE))
        assertTrue(RomModTagExtractor.matchesModFilter(saboteurRus, RomModFilter.ANY_MOD))
        assertFalse(RomModTagExtractor.matchesModFilter(cleanRom, RomModFilter.ANY_MOD))
        val ayOptionTag = ayTags.first()
        assertTrue(RomModTagExtractor.matchesModFilter(ayOnly, RomModFilter.SPECIFIC(ayOptionTag)))
        assertFalse(RomModTagExtractor.matchesModFilter(saboteurRus, RomModFilter.SPECIFIC(ayOptionTag)))
    }

    @Test
    fun `two duplicate local copies of AlphaBounce v1_2 against remote v1_3 produce only one update card`() {
        val copy1 = makeRom(fileName = "AlphaBounce (USA) (v1.2).tap")
            .copy(uriString = "file:///roms/dir1/AlphaBounce.tap")
        val copy2 = makeRom(fileName = "AlphaBounce (USA) (v1.2).tap")
            .copy(uriString = "file:///roms/dir2/AlphaBounce.tap")
        val remote = makeEntry(
            id = 5120,
            title = "AlphaBounce",
            version = "1.3",
            hasTranslation = false,
            regions = listOf("US"),
        )

        val updates = SgwVersionMatcher.findUpdates(
            localRoms = listOf(copy1, copy2),
            mainEntries = listOf(remote),
            translationEntries = emptyList(),
        )
        assertEquals(1, updates.size)
        assertEquals(5120, updates.first().remoteEntry.id)
        assertEquals(
            SgwEntryStatus.UPDATE_AVAILABLE,
            SgwVersionMatcher.evaluateEntryStatus(remote, listOf(copy1, copy2), emptyMap(), updates),
        )
    }

    @Test
    fun `one AlphaBounce v1_2 copy and one v1_3 copy produce zero update cards and installed status`() {
        val oldCopy = makeRom(fileName = "AlphaBounce (USA) (v1.2).tap")
            .copy(uriString = "file:///roms/dir1/AlphaBounce_v1.2.tap")
        val curCopy = makeRom(fileName = "AlphaBounce (USA) (v1.3).tap")
            .copy(uriString = "file:///roms/dir2/AlphaBounce_v1.3.tap")
        val remote = makeEntry(
            id = 5120,
            title = "AlphaBounce",
            version = "1.3",
            hasTranslation = false,
            regions = listOf("US"),
        )

        val updates = SgwVersionMatcher.findUpdates(
            localRoms = listOf(oldCopy, curCopy),
            mainEntries = listOf(remote),
            translationEntries = emptyList(),
        )
        assertTrue(updates.isEmpty())
        assertEquals(
            SgwEntryStatus.INSTALLED,
            SgwVersionMatcher.evaluateEntryStatus(remote, listOf(oldCopy, curCopy), emptyMap(), updates),
        )
    }

    @Test
    fun `removing local AlphaBounce copy transitions status to not installed`() {
        val localCopy = makeRom(fileName = "AlphaBounce (USA) (v1.3).tap")
        val remote = makeEntry(
            id = 5120,
            title = "AlphaBounce",
            version = "1.3",
            hasTranslation = false,
            regions = listOf("US"),
        )

        val beforeUpdates = SgwVersionMatcher.findUpdates(
            localRoms = listOf(localCopy),
            mainEntries = listOf(remote),
            translationEntries = emptyList(),
        )
        assertEquals(
            SgwEntryStatus.INSTALLED,
            SgwVersionMatcher.evaluateEntryStatus(remote, listOf(localCopy), emptyMap(), beforeUpdates),
        )

        val afterUpdates = SgwVersionMatcher.findUpdates(
            localRoms = emptyList(),
            mainEntries = listOf(remote),
            translationEntries = emptyList(),
        )
        assertTrue(afterUpdates.isEmpty())
        assertEquals(
            SgwEntryStatus.NOT_INSTALLED,
            SgwVersionMatcher.evaluateEntryStatus(remote, emptyList(), emptyMap(), afterUpdates),
        )
    }
}
