package com.stormspectrum.emulator

import com.stormspectrum.emulator.data.RemovableStorageHelper
import com.stormspectrum.emulator.data.RomDeletionHelper
import com.stormspectrum.emulator.data.UnreachableFolderScope
import com.stormspectrum.emulator.model.RomEntry
import ru.stormgames.spectrum.NativeCore
import com.stormspectrum.emulator.sgw.SgwCatalogSnapshot
import com.stormspectrum.emulator.sgw.SgwDirectPlayManager
import com.stormspectrum.emulator.sgw.SgwGameEntry
import com.stormspectrum.emulator.sgw.SgwPlatform
import com.stormspectrum.emulator.sgw.SgwSourceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class SgwStorageDeleteTest {

    private fun resolveRepoRoot(): File {
        var cur: File? = File(".").canonicalFile
        while (cur != null) {
            if (File(cur, "app/src/main/res/values/strings.xml").isFile) return cur
            cur = cur.parentFile
        }
        error("Could not locate STORM SPECTRUM repository root")
    }

    @Test
    fun safeVolumeUuidFallsBackWithoutDroppingUsbOtg() {
        assertEquals("ABCD-1234", RemovableStorageHelper.resolveSafeVolumeUuid("ABCD-1234", "abcd", "dir", 0))
        assertEquals("usb_vol", RemovableStorageHelper.resolveSafeVolumeUuid(null, "usb_vol", "dir", 1))
        assertEquals("otg_dir", RemovableStorageHelper.resolveSafeVolumeUuid("", null, "otg_dir", 2))
        assertEquals("usb_otg_3", RemovableStorageHelper.resolveSafeVolumeUuid(null, null, null, 3))
    }

    @Test
    fun unreachableFolderMatchesDisconnectedUsbPaths() {
        val scopes = listOf(
            UnreachableFolderScope(
                rawFolderUri = "/storage/USB-1234/Spectrum",
                filePathPrefix = "/storage/USB-1234/Spectrum",
            ),
            UnreachableFolderScope(
                rawFolderUri = "content://com.android.externalstorage.documents/tree/USB-1234%3ASpectrum",
                safTreePrefix = "content://com.android.externalstorage.documents/tree/USB-1234%3ASpectrum",
                safTreeDocIdPrefix = "USB-1234:Spectrum",
            ),
        )
        assertTrue(RemovableStorageHelper.isUriUnderUnreachableFolder("file:///storage/USB-1234/Spectrum/Dizzy.tap", scopes))
        assertTrue(RemovableStorageHelper.isUriUnderUnreachableFolder("/storage/USB-1234/Spectrum/Sub/Jetpac.tzx", scopes))
        assertFalse(RemovableStorageHelper.isUriUnderUnreachableFolder("/storage/emulated/0/ROMs/Dizzy.tap", scopes))
        assertTrue(
            RemovableStorageHelper.isUriUnderUnreachableFolder(
                "content://com.android.externalstorage.documents/tree/USB-1234%3ASpectrum/document/USB-1234%3ASpectrum%2FDizzy.tap",
                scopes,
            ),
        )
    }

    @Test
    fun collectSafeLocalCompanionsKeepsSharedTracksAndDeletesExclusiveOnes() {
        val tmpDir = Files.createTempDirectory("storm_spectrum_del_test").toFile()
        try {
            val cueA = File(tmpDir, "GameA.cue").apply {
                writeText("FILE \"GameA_Track1.bin\" BINARY\n  TRACK 01 MODE1/2352\nFILE \"SharedAudio.bin\" BINARY\n")
            }
            File(tmpDir, "GameB.cue").apply {
                writeText("FILE \"SharedAudio.bin\" BINARY\n  TRACK 01 AUDIO\n")
            }
            val exclusiveBin = File(tmpDir, "GameA_Track1.bin").apply { writeBytes(ByteArray(32)) }
            val sharedBin = File(tmpDir, "SharedAudio.bin").apply { writeBytes(ByteArray(32)) }

            val toDelete = RomDeletionHelper.collectSafeLocalCompanions(cueA)
            val names = toDelete.map { it.name }.toSet()
            assertTrue("Exclusive track must be collected for deletion", exclusiveBin.name in names)
            assertFalse("Shared track referenced by GameB.cue must NOT be deleted", sharedBin.name in names)
        } finally {
            tmpDir.deleteRecursively()
        }
    }

    @Test
    fun mergeCloudCatalogDeduplicatesInstalledAndMarksCloudEntries() {
        val local = listOf(
            RomEntry(
                uriString = "file:///roms/Dizzy.tap",
                fileName = "Dizzy (Europe).tap",
                internalTitle = "Dizzy",
                systemId = NativeCore.SYS_ZX_SPECTRUM,
                region = "EUR",
                crc32 = 0x12345678L,
                md5 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                romSize = 4096L,
            ),
        )
        val sgwInstalled = SgwGameEntry(
            id = 101,
            title = "Dizzy",
            normalizedTitle = "dizzy",
            platform = SgwPlatform.ZX_SPECTRUM,
            version = "1.0",
            releaseYear = 1987,
            fileSizeBytes = 4096L,
            coverUrl = "https://stormgamesworld.ru/covers/101.png",
            downloadUrl = "https://stormgamesworld.ru/api/games/101/download",
            fallbackDownloadUrl = null,
            sourceKind = SgwSourceKind.MAIN_CATALOG,
            hasTranslation = false,
            translatorTeam = null,
            md5 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
        )
        val sgwCloud = SgwGameEntry(
            id = 202,
            title = "Next Lander",
            normalizedTitle = "nextlander",
            platform = SgwPlatform.ZX_SPECTRUM_NEXT,
            version = "1.2",
            releaseYear = 2023,
            fileSizeBytes = 65536L,
            coverUrl = "https://stormgamesworld.ru/covers/202.png",
            downloadUrl = "https://stormgamesworld.ru/api/games/202/download",
            fallbackDownloadUrl = null,
            sourceKind = SgwSourceKind.TRANSLATION,
            hasTranslation = true,
            translatorTeam = "STORM TEAM",
            translationReleaseId = 55,
            isStormTeam = true,
            regions = listOf("RUS"),
        )
        val snapshot = SgwCatalogSnapshot(
            gamesByPlatform = mapOf(SgwPlatform.ZX_SPECTRUM to listOf(sgwInstalled)),
            translations = listOf(sgwCloud),
            updates = emptyList(),
        )
        val merged = SgwDirectPlayManager.mergeCloudCatalogIntoLibrary(
            localRoms = local,
            snapshot = snapshot,
            installedMetaByUri = emptyMap(),
            favoriteUris = setOf(SgwDirectPlayManager.buildCloudUri(sgwCloud)),
        )
        assertEquals(2, merged.size)
        assertFalse(merged[0].isCloudSgw)
        assertTrue(merged[1].isCloudSgw)
        assertTrue(merged[1].isFavorite)
        assertEquals(202, merged[1].sgwGameId)
        assertTrue(merged[1].uriString.startsWith("sgw://"))
    }

    @Test
    fun streamCacheLruEvictsOldestAndProtectsActiveDir() {
        val root = Files.createTempDirectory("storm_spectrum_lru_test").toFile()
        try {
            val oldDir = File(root, "zx_spectrum_1_0").apply { mkdirs() }
            val oldFile = File(oldDir, "a.tap").apply { writeBytes(ByteArray(400)); setLastModified(1_000L) }
            oldDir.setLastModified(1_000L)

            val midDir = File(root, "zx_spectrum_2_0").apply { mkdirs() }
            File(midDir, "b.tap").apply { writeBytes(ByteArray(400)); setLastModified(2_000L) }
            midDir.setLastModified(2_000L)

            val protectedDir = File(root, "zx_spectrum_3_0").apply { mkdirs() }
            File(protectedDir, "c.tap").apply { writeBytes(ByteArray(400)); setLastModified(500L) }
            protectedDir.setLastModified(500L)

            SgwDirectPlayManager.enforceLruQuota(root, maxBytes = 850L, protectedDir = protectedDir)
            assertFalse("Oldest unprotected cache dir should be evicted", oldFile.exists())
            assertTrue("Newer cache dir should remain", midDir.exists())
            assertTrue("Protected active dir must never be evicted", protectedDir.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun windowsAndAndroidContractsForStorageIconsAndDirectPlayHold() {
        val root = resolveRepoRoot()
        val libRs = File(root, "windows/src/library.rs").readText(Charsets.UTF_8)
        assertTrue("library.rs must skip symlinks during scan", libRs.contains("follow_links(false)"))
        assertTrue("library.rs must track missing files", libRs.contains("r.missing = !Path::new(&r.path).exists()"))
        assertTrue("library.rs must support remove_by_id", libRs.contains("pub fn remove_by_id"))

        val webRs = File(root, "windows/src/web.rs").readText(Charsets.UTF_8)
        assertTrue("web.rs must expose /api/library/remove", webRs.contains("/api/library/remove"))
        assertTrue("web.rs must expose /api/sgw/catalog", webRs.contains("/api/sgw/catalog"))

        val appJs = File(root, "windows/ui/app.js").readText(Charsets.UTF_8)
        assertTrue("app.js must wire /api/library/remove", appJs.contains("/api/library/remove"))
        assertTrue("app.js must render SGW view", appJs.contains("paintSgwView"))

        val sgwScreenKt = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/sgw/StormGamesWorldScreen.kt").readText(Charsets.UTF_8)
        val platDropKt = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/common/StormPlatformDropdown.kt").readText(Charsets.UTF_8)
        assertTrue("StormGamesWorldScreen must use platform icon dropdown", sgwScreenKt.contains("StormIconDropdown") || sgwScreenKt.contains("sgwPlatformIconRes") || sgwScreenKt.contains("R.drawable.ic_plat_zx_spectrum"))
        assertTrue("StormPlatformDropdown must map SGW platform drawables", platDropKt.contains("R.drawable.ic_plat_zx_spectrum"))
    }
}
