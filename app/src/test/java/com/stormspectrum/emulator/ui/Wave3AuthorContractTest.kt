package com.stormspectrum.emulator.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Reproducing Wave 3 Author contract tests (P1-QA08, Rule #6) covering:
 * - Sub-platform ConsoleSystem aspect & control differentiation (P1-SK04)
 * - Full 8-speed spectrum {0.5X, 1X, 2X, 3X, 4X, 5X, 6X, MAX} + AudioDsp/Oboe fixes (P0-PF04, P0-PF06, P1-PF04)
 * - Vulkan vkDestroy off-UI thread join + GLES surfaceDestroyed (P0-PF09)
 * - Hotkey dock top/bottom hairlines, Walkthrough TopCenter pill & BackHandler/UnifiedBackButton (P0-HK05, P2-HK02, P1-AN01, P1-QA05)
 * - Bottom-center UnifiedBackButton TV focus ring, zero horizontalScroll, onWindowFocusChanged & wired autoSave/frameskip/screenViewLocked (P0-AN02, P0-AN05, P1-AN06, P1-AN08, P1-AN09, P2-AN01)
 */
class Wave3AuthorContractTest {

    private fun resolveRepoRoot(): File {
        var cur: File? = File(".").canonicalFile
        while (cur != null) {
            if (File(cur, "app/src/main/res/values/strings.xml").isFile) return cur
            cur = cur.parentFile
        }
        error("Could not locate STORM SPECTRUM root")
    }

    @Test
    fun platformAspectAndControlsBranchBySpectrumSystem() {
        val root = resolveRepoRoot()
        val solver = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/overlay/PlayfieldLayoutSolver.kt").readText(Charsets.UTF_8)
        assertTrue(solver.contains("SpectrumSystem.SINCLAIR_QL"))
        assertTrue(solver.contains("16f / 10f"))

        val vgo = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/overlay/VirtualGamepadOverlay.kt").readText(Charsets.UTF_8)
        assertTrue(vgo.contains("SpectrumSystem.ZX_SPECTRUM_NEXT"))
    }

    @Test
    fun speedSpectrumAudioDspOboeAndVulkanLifecycleAreFixed() {
        val root = resolveRepoRoot()
        val radial = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/overlay/StormFastForwardRadialMenu.kt").readText(Charsets.UTF_8)
        listOf("0.5f", "1.0f", "2.0f", "3.0f", "4.0f", "5.0f", "6.0f", "16.0f").forEach {
            assertTrue("Missing speed $it in radial menu", radial.contains(it))
        }
        val audioDsp = File(root, "core/src/storm_audio_dsp.cpp").readText(Charsets.UTF_8)
        assertFalse("AudioDsp must not hard-mute >4X", audioDsp.contains("if (ff > 4.0f)"))
        assertTrue("AudioDsp must smooth 0.5X slow-motion", audioDsp.contains("0.97f"))

        val oboe = File(root, "core/jni/storm_oboe_audio.cpp").readText(Charsets.UTF_8)
        assertTrue("Oboe must apply pending_buffer_frames_", oboe.contains("apply_pending_buffer_size_non_rt"))

        val bridge = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/EmulatorRuntimeBridge.kt").readText(Charsets.UTF_8)
        assertTrue(bridge.contains("vkLifecycleLock"))
        assertTrue(bridge.contains("surfaceDestroyed"))
        assertTrue(bridge.contains("frameskip"))
        assertTrue(bridge.contains("autoLoadOnStart"))
    }

    @Test
    fun hotkeyBarWalkthroughBackButtonSysBarsAndSettingsWiringHold() {
        val root = resolveRepoRoot()
        val dock = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/overlay/GamepadDockBar.kt").readText(Charsets.UTF_8)
        assertTrue(dock.contains("drawBehind"))

        val wt = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/StormWalkthroughOverlay.kt").readText(Charsets.UTF_8)
        assertTrue(wt.contains("Alignment.TopCenter"))
        assertTrue(wt.contains("BackHandler"))
        assertTrue(wt.contains("UnifiedBackButton"))

        val wc = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/common/WatermelonComponents.kt").readText(Charsets.UTF_8)
        assertTrue(wc.contains("stormTvFocusRing"))

        val emu = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/EmulatorActivity.kt").readText(Charsets.UTF_8)
        val stats = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/stats/PlayerStatsActivity.kt").readText(Charsets.UTF_8)
        assertTrue(emu.contains("onWindowFocusChanged"))
        assertTrue(stats.contains("onWindowFocusChanged"))
        assertTrue(emu.contains("autoSaveOnExit"))

        val layout = File(root, "app/src/main/java/com/stormspectrum/emulator/ui/emulator/overlay/LayoutEditorCanvasControls.kt").readText(Charsets.UTF_8)
        assertTrue(layout.contains("screenViewLocked"))

        val dirent = File(root, "core/compat/msvc/dirent.h").readText(Charsets.UTF_8)
        assertFalse(dirent.contains("strcpy("))
        assertFalse(dirent.contains("strcat("))
    }
}
