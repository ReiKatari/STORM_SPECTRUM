package com.stormspectrum.emulator

import com.stormspectrum.emulator.data.RetroArchShaderPreset
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.ui.common.sgwRegionIconRes
import com.stormspectrum.emulator.ui.common.sgwSourceIconRes
import com.stormspectrum.emulator.ui.emulator.overlay.SPEED_HOTKEY_DOUBLE_TAP_WINDOW_MS
import com.stormspectrum.emulator.ui.emulator.overlay.SPEED_HOTKEY_HOLD_THRESHOLD_MS
import com.stormspectrum.emulator.ui.emulator.overlay.SpeedHotkeyDownAction
import com.stormspectrum.emulator.ui.emulator.overlay.SpeedHotkeyGestureController
import com.stormspectrum.emulator.ui.emulator.overlay.SpeedHotkeyUpAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class Rules25To27ContractTest {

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
    fun rule25_sgwRegionAndSourceIconsAreCompleteAndWired() {
        assertEquals(R.drawable.ic_reg_all, sgwRegionIconRes(null))
        assertEquals(R.drawable.ic_reg_all, sgwRegionIconRes("ALL"))
        assertEquals(R.drawable.ic_reg_usa, sgwRegionIconRes("USA"))
        assertEquals(R.drawable.ic_reg_usa, sgwRegionIconRes("US"))
        assertEquals(R.drawable.ic_reg_eur, sgwRegionIconRes("EUR"))
        assertEquals(R.drawable.ic_reg_jpn, sgwRegionIconRes("JPN"))
        assertEquals(R.drawable.ic_reg_ww, sgwRegionIconRes("WW"))
        assertEquals(R.drawable.ic_reg_bra, sgwRegionIconRes("BRA"))
        assertEquals(R.drawable.ic_reg_kor, sgwRegionIconRes("KOR"))
        assertEquals(R.drawable.ic_reg_ww, sgwRegionIconRes("RUS"))

        assertEquals(R.drawable.ic_src_all, sgwSourceIconRes("ALL"))
        assertEquals(R.drawable.ic_src_storm_team, sgwSourceIconRes("STORM_TEAM"))
        assertEquals(R.drawable.ic_cat_translations, sgwSourceIconRes("TRANSLATIONS"))
        assertEquals(R.drawable.ic_src_installed, sgwSourceIconRes("INSTALLED"))
        assertEquals(R.drawable.ic_src_other_team, sgwSourceIconRes("OTHER_TEAM", "Shedevr"))
        assertEquals(R.drawable.ic_src_storm_team, sgwSourceIconRes("OTHER_TEAM", "STORM TEAM"))

        val root = resolveRepoRoot()
        val expectedIcons = listOf(
            "ic_reg_all.png",
            "ic_reg_usa.png",
            "ic_reg_eur.png",
            "ic_reg_jpn.png",
            "ic_reg_ww.png",
            "ic_reg_bra.png",
            "ic_reg_kor.png",
            "ic_src_all.png",
            "ic_src_storm_team.png",
            "ic_src_installed.png",
            "ic_src_other_team.png",
            "ic_cat_translations.png",
        )
        expectedIcons.forEach { icon ->
            assertTrue(
                "Missing Android icon $icon",
                File(root, "app/src/main/res/drawable-nodpi/$icon").isFile,
            )
        }
        assertTrue("Missing Windows icon.png", File(root, "windows/assets/icon.png").isFile)

        val sgwKt = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/sgw/StormGamesWorldScreen.kt").readText(Charsets.UTF_8)
        assertTrue(sgwKt.contains("sgwRegionIconRes("))
        assertTrue(sgwKt.contains("sgwSourceIconRes("))

        val winAppJs = File(root, "windows/ui/app.js").readText(Charsets.UTF_8)
        assertTrue(winAppJs.contains("sgwPlatform") && winAppJs.contains("sgwLang") && winAppJs.contains("/api/sgw/catalog"))
        val winSgwRs = File(root, "windows/src/sgw.rs").readText(Charsets.UTF_8)
        assertTrue(winSgwRs.contains("fetch_platforms") && winSgwRs.contains("fetch_games"))
    }

    @Test
    fun rule26_shaderDeduplicationAndStrictSingleRowSelection() {
        val sample = listOf(
            RetroArchShaderPreset(id = "", name = "Off", description = "", path = "", isBuiltIn = true),
            RetroArchShaderPreset(id = "dot_glsl", name = "Dot Matrix (dot.glsl)", description = "", path = "/shaders/handheld/dot.slangp", isBuiltIn = true),
            RetroArchShaderPreset(id = "dot_matrix_slang", name = "Dot Matrix (RetroArch)", description = "", path = "/shaders/handheld/dot.slangp", isBuiltIn = true),
            RetroArchShaderPreset(id = "dot.slangp", name = "RetroArch Dot Matrix", description = "", path = "/shaders/dot.slangp", isBuiltIn = true),
            RetroArchShaderPreset(id = "custom/my_crt.slangp", name = "My CRT", description = "", path = "/shaders/custom/my_crt.slangp", isBuiltIn = false),
            RetroArchShaderPreset(id = "custom/my_crt_dup.slangp", name = "My CRT Dup", description = "", path = "/shaders/custom/my_crt.slangp", isBuiltIn = false),
        )
        val deduped = ShaderRepository.deduplicateShaderPresets(sample)
        assertEquals(listOf("", "dot_glsl", "custom/my_crt.slangp"), deduped.map { it.id })

        val selectedBuiltIn = ShaderRepository.resolveSelectedShaderId(deduped, "/shaders/handheld/dot.slangp")
        assertEquals("dot_glsl", selectedBuiltIn)
        assertEquals(1, deduped.count { it.id == selectedBuiltIn })

        val selectedCustom = ShaderRepository.resolveSelectedShaderId(deduped, "/shaders/custom/my_crt.slangp")
        assertEquals("custom/my_crt.slangp", selectedCustom)
        assertEquals(1, deduped.count { it.id == selectedCustom })

        val root = resolveRepoRoot()
        val galleryKt = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/common/StormShaderGalleryDialog.kt").readText(Charsets.UTF_8)
        assertTrue(galleryKt.contains("ShaderRepository.resolveSelectedShaderId"))
        assertTrue(galleryKt.contains("preset.id == effectiveSelectedId"))

        val winShadersJs = File(root, "windows/ui/shaders.js").readText(Charsets.UTF_8)
        assertTrue(winShadersJs.contains("FRAG_PROGRAMS") && winShadersJs.contains("SHADER_LIST"))
        assertTrue(File(root, "windows/assets/shaders/shaders_catalog.json").isFile)
    }

    @Test
    fun rule27_speedHotkeyGestureControllerTapHoldAndDoubleTap() {
        assertEquals(260L, SPEED_HOTKEY_HOLD_THRESHOLD_MS)
        assertEquals(450L, SPEED_HOTKEY_DOUBLE_TAP_WINDOW_MS)

        val ctrl = SpeedHotkeyGestureController()

        // 1. Short tap (< 260ms) toggles OFF -> ON
        assertEquals(SpeedHotkeyDownAction.NONE, ctrl.onPointerDown(nowMs = 1000L, currentlyActive = false))
        assertEquals(SpeedHotkeyUpAction.TOGGLE, ctrl.onPointerUp(nowMs = 1120L))

        // 2. Fast double-tap (<= 280ms after first tap up) restores pre-tap state (false) & opens wheel
        assertEquals(SpeedHotkeyDownAction.OPEN_RADIAL_WHEEL, ctrl.onPointerDown(nowMs = 1320L, currentlyActive = true))
        assertFalse(ctrl.preTapActiveBeforeFirstTap)
        assertEquals(SpeedHotkeyUpAction.FINISH_RADIAL_DRAG, ctrl.onPointerUp(nowMs = 1390L))

        // 3. Double-tap starting from active=true restores pre-tap state=true
        ctrl.reset()
        assertEquals(SpeedHotkeyDownAction.NONE, ctrl.onPointerDown(nowMs = 2000L, currentlyActive = true))
        assertEquals(SpeedHotkeyUpAction.TOGGLE, ctrl.onPointerUp(nowMs = 2100L))
        assertEquals(SpeedHotkeyDownAction.OPEN_RADIAL_WHEEL, ctrl.onPointerDown(nowMs = 2250L, currentlyActive = false))
        assertTrue(ctrl.preTapActiveBeforeFirstTap)
        assertEquals(SpeedHotkeyUpAction.FINISH_RADIAL_DRAG, ctrl.onPointerUp(nowMs = 2310L))

        // 4. Hold (>= 260ms) triggers momentary ON and turns OFF on release (never opens radial wheel)
        ctrl.reset()
        assertEquals(SpeedHotkeyDownAction.NONE, ctrl.onPointerDown(nowMs = 3000L, currentlyActive = false))
        assertTrue(ctrl.onHoldThresholdReached())
        assertFalse(ctrl.openedRadialOnThisGesture)
        assertEquals(SpeedHotkeyUpAction.END_MOMENTARY_OFF, ctrl.onPointerUp(nowMs = 3450L))

        // 5. Slow second tap (> 450ms) is treated as a normal toggle, not double-tap
        ctrl.reset()
        assertEquals(SpeedHotkeyDownAction.NONE, ctrl.onPointerDown(nowMs = 4000L, currentlyActive = false))
        assertEquals(SpeedHotkeyUpAction.TOGGLE, ctrl.onPointerUp(nowMs = 4080L))
        assertEquals(SpeedHotkeyDownAction.NONE, ctrl.onPointerDown(nowMs = 4600L, currentlyActive = true))
        assertEquals(SpeedHotkeyUpAction.TOGGLE, ctrl.onPointerUp(nowMs = 4670L))

        // 6. Cancel during momentary hold ends momentary cleanly
        ctrl.reset()
        assertEquals(SpeedHotkeyDownAction.NONE, ctrl.onPointerDown(nowMs = 5000L, currentlyActive = false))
        assertTrue(ctrl.onHoldThresholdReached())
        assertEquals(SpeedHotkeyUpAction.END_MOMENTARY_OFF, ctrl.onPointerCancel())
    }
}
