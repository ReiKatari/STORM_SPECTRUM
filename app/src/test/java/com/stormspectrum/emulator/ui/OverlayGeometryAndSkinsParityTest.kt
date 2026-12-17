package com.stormspectrum.emulator.ui

import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.emulator.overlay.OverlayLayoutGeometry
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Verifies STORM SPECTRUM Phase 2 invariants:
 * 1. >= 10 unique 3D hardware skins per platform across BOTH Android and Windows.
 * 2. Tailored per-platform portrait (1080x2400) & landscape (2400x1080) default overlays have
 *    0 pairwise overlaps, 0 out-of-bounds controls, and 0 viewport/top-bar collisions.
 * 3. Custom overlay add-button placement (findFreeWidgetSpot) never overlaps existing buttons,
 *    standard controls, top bar, or screen viewport.
 * 4. Zero upstream engine names or forbidden dashes in UI/localization resources.
 */
class OverlayGeometryAndSkinsParityTest {

    private val forbiddenDashes = listOf('\u2014', '\u2013', '\u2012', '\u2015')

    private fun resolveRepoRoot(): File {
        var cur: File? = File(".").canonicalFile
        while (cur != null) {
            if (File(cur, "app/src/main/res/values/strings.xml").isFile) {
                return cur
            }
            cur = cur.parentFile
        }
        error("Could not locate STORM SPECTRUM repository root from ${File(".").canonicalPath}")
    }

    @Test
    fun androidHasAtLeast10SkinsPerSystemAndPerAll10HardwarePlatforms() {
        for (system in SpectrumSystem.entries) {
            val hardwareShells = SpectrumSkinId.forSystem(system)
                .filter { !it.isStudioBezel && it != SpectrumSkinId.NONE && it != SpectrumSkinId.CUSTOM_BEZEL }
            assertTrue(
                "Android system ${system.name} must have >= 10 3D hardware skins, found ${hardwareShells.size}",
                hardwareShells.size >= 10,
            )
        }

        val platformPrefixes = listOf(
            "ZX_",
            "NEXT_",
            "PENTAGON_",
            "SCORPION_",
            "ATM_",
            "ZX80_",
            "ZX81_",
            "QL_",
            "SAM_",
            "ACE_",
        )
        val nonBezelIds = SpectrumSkinId.entries
            .filter { !it.isStudioBezel && it != SpectrumSkinId.NONE && it != SpectrumSkinId.CUSTOM_BEZEL }
        for (prefix in platformPrefixes) {
            val count = nonBezelIds.count { it.name.startsWith(prefix) }
            assertTrue(
                "Android platform prefix '$prefix' must have >= 10 unique 3D skins, found $count",
                count >= 10,
            )
        }
    }

    @Test
    fun windowsHasAtLeast10SkinsPerAll10Platforms() {
        val root = resolveRepoRoot()
        val rendererFile = File(root, "windows/src/StormSpectrum.UI/Views/Emulation/SpectrumConsoleSkinRenderer.cs")
        assertTrue("Missing Windows SpectrumConsoleSkinRenderer.cs", rendererFile.isFile)
        val src = rendererFile.readText(Charsets.UTF_8)

        val platforms = listOf(
            "ZxSpectrum",
            "ZxSpectrumNext",
            "Pentagon",
            "Scorpion",
            "AtmTurbo",
            "Zx80",
            "Zx81",
            "SinclairQl",
            "SamCoupe",
            "JupiterAce",
        )
        val paletteRegex = Regex("""new\(\s*SpectrumConsoleSkin\.([A-Za-z0-9_]+)\s*,\s*"([^"]+)"\s*,\s*StormSpectrumSystem\.([A-Za-z0-9_]+)""")
        val countsBySystem = HashMap<String, MutableSet<String>>()
        paletteRegex.findAll(src).forEach { m ->
            val enumName = m.groupValues[1]
            val sysName = m.groupValues[3]
            if (!enumName.contains("Bezel")) {
                countsBySystem.getOrPut(sysName) { LinkedHashSet() }.add(enumName)
            }
        }
        for (sys in platforms) {
            val count = countsBySystem[sys]?.size ?: 0
            assertTrue(
                "Windows StormSpectrumSystem.$sys must have >= 10 3D hardware skins, found $count",
                count >= 10,
            )
        }
    }

    @Test
    fun tailoredOverlaysHaveZeroOverlapsAndZeroOutOfBoundsInPortraitAndLandscape() {
        val configs = listOf(
            "portrait_1080x2400" to (1080f to 2400f),
            "landscape_2400x1080" to (2400f to 1080f),
        )
        for (system in SpectrumSystem.entries) {
            val profile = SpectrumPrefs.defaultOverlayFor(system)
            for ((label, dims) in configs) {
                val (w, h) = dims
                val boxes = OverlayLayoutGeometry.computeControlBoxes(
                    system = system,
                    profile = profile,
                    screenW = w,
                    screenH = h,
                )
                val oob = OverlayLayoutGeometry.findOutOfBounds(boxes, w, h)
                assertEquals(
                    "Out-of-bounds controls for ${system.name} [$label]: ${oob.map { it.id }}",
                    emptyList<OverlayLayoutGeometry.GeoRect>(),
                    oob,
                )
                val overlaps = OverlayLayoutGeometry.findOverlaps(boxes)
                assertEquals(
                    "Pairwise overlaps for ${system.name} [$label]: ${overlaps.map { "${it.first.id}<->${it.second.id}" }}",
                    emptyList<Pair<OverlayLayoutGeometry.GeoRect, OverlayLayoutGeometry.GeoRect>>(),
                    overlaps,
                )

                val viewport = OverlayLayoutGeometry.computeDefaultViewportRect(w, h)
                val vpHits = boxes.filter { it.overlaps(viewport, tolerancePx = 2f) }
                assertEquals(
                    "Controls overlap screen viewport for ${system.name} [$label]: ${vpHits.map { it.id }}",
                    emptyList<OverlayLayoutGeometry.GeoRect>(),
                    vpHits,
                )
            }
        }
    }

    @Test
    fun findFreeWidgetSpotAvoidsAllStandardControlsViewportAndExistingWidgets() {
        val configs = listOf(false to (1080f to 2400f), true to (2400f to 1080f))
        for (system in SpectrumSystem.entries) {
            val profile = SpectrumPrefs.defaultOverlayFor(system)
            for ((isLandscape, dims) in configs) {
                val (w, h) = dims
                val minDim = minOf(w, h)
                val widgetR = (minDim * 0.062f).coerceIn(28f, 84f)
                val viewport = OverlayLayoutGeometry.computeDefaultViewportRect(w, h)
                val stdBoxes = OverlayLayoutGeometry.computeControlBoxes(system, profile, w, h)
                val added = mutableListOf<MagicButtonWidget>()

                for (i in 0 until 5) {
                    val (fx, fy) = OverlayLayoutGeometry.findFreeWidgetSpot(
                        system = system,
                        profile = profile,
                        existing = added,
                        isLandscape = isLandscape,
                        screenW = w,
                        screenH = h,
                        viewport = viewport,
                    )
                    val cx = w * fx
                    val cy = h * fy
                    val cand = OverlayLayoutGeometry.GeoRect(
                        "magic_$i",
                        cx - widgetR,
                        cy - widgetR,
                        cx + widgetR,
                        cy + widgetR,
                    )
                    assertTrue(
                        "Candidate out of bounds for ${system.name} (land=$isLandscape): $cand",
                        cand.left >= 0f && cand.top >= 0f && cand.right <= w && cand.bottom <= h,
                    )
                    val hitStd = stdBoxes.firstOrNull { it.overlaps(cand) }
                    assertTrue(
                        "Added Magic widget #$i overlaps standard control ${hitStd?.id} on ${system.name} (land=$isLandscape)",
                        hitStd == null,
                    )
                    assertFalse(
                        "Added Magic widget #$i overlaps viewport on ${system.name} (land=$isLandscape)",
                        cand.overlaps(viewport),
                    )
                    added.forEachIndexed { prevIdx, prev ->
                        val px = w * (if (isLandscape) prev.landscapeX else prev.portraitX)
                        val py = h * (if (isLandscape) prev.landscapeY else prev.portraitY)
                        val prevBox = OverlayLayoutGeometry.GeoRect(
                            "magic_$prevIdx",
                            px - widgetR,
                            py - widgetR,
                            px + widgetR,
                            py + widgetR,
                        )
                        assertFalse(
                            "Added Magic widget #$i overlaps Magic widget #$prevIdx on ${system.name} (land=$isLandscape)",
                            cand.overlaps(prevBox),
                        )
                    }
                    added += MagicButtonWidget(
                        id = "mw_$i",
                        label = "B$i",
                        portraitX = if (isLandscape) 0.50f else fx,
                        portraitY = if (isLandscape) 0.64f else fy,
                        landscapeX = if (isLandscape) fx else 0.22f,
                        landscapeY = if (isLandscape) fy else 0.45f,
                    )
                }
            }
        }
    }

    @Test
    fun noUpstreamCoreNamesOrForbiddenDashesInUiOrLocalization() {
        val root = resolveRepoRoot()
        val upstreamRegex = Regex("""\b(Fuse|libspectrum|EightyOne|SimCoupe|sQLux)\b""")
        val files = listOf(
            File(root, "app/src/main/java/com/stormspectrum/emulator/ui/settings/SettingsActivity.kt"),
            File(root, "app/src/main/java/com/stormspectrum/emulator/ui/sgw/StormGamesWorldScreen.kt"),
            File(root, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/skin/ConsoleSkinOverlayView.kt"),
            File(root, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/overlay/OverlayLayoutGeometry.kt"),
            File(root, "windows/src/StormSpectrum.Core/Localization/SpectrumLocalization.cs"),
            File(root, "windows/src/StormSpectrum.UI/Views/Emulation/SpectrumConsoleSkinRenderer.cs"),
        )
        files.forEach { file ->
            assertTrue("Missing file ${file.path}", file.isFile)
            val txt = file.readText(Charsets.UTF_8)
            val nonCreditTxt = txt.lines().filterNot { it.contains("\"AboutCreditsBody\"") }.joinToString("\n")
            assertFalse("Upstream core name leaked in ${file.name}", upstreamRegex.containsMatchIn(nonCreditTxt))
            forbiddenDashes.forEach { ch ->
                assertFalse("Forbidden dash U+${ch.code.toString(16)} in ${file.name}", txt.contains(ch))
            }
        }
    }
}
