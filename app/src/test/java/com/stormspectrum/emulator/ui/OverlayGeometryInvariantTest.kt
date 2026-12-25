package com.stormspectrum.emulator.ui

import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.emulator.overlay.PlayfieldLayoutSolver
import org.junit.Assert.assertTrue
import org.junit.Test

/** Deterministic bezel-invariant overlay rail & portrait dock geometry test (E312). */
class OverlayGeometryInvariantTest {
    @Test
    fun canonicalViewportsKeepRailInvariants() {
        assertTrue(PlayfieldLayoutSolver.EDGE_ANCHOR_MARGIN_DP >= 4f)
        assertTrue(PlayfieldLayoutSolver.BEZEL_INVARIANT_RAIL_DP >= 120f)
        for ((w, _, d) in listOf(Triple(915f * 2.625f, 412f * 2.625f, 2.625f), Triple(800f * 2f, 360f * 2f, 2f), Triple(1024f * 2f, 768f * 2f, 2f))) {
            assertTrue(PlayfieldLayoutSolver.BEZEL_INVARIANT_RAIL_DP * d < w)
        }
    }

    @Test
    fun portraitDockBarSitsBelowViewportAndAboveControlsDeck() {
        assertTrue("DockBar height must fit >= 44dp base buttons", PlayfieldLayoutSolver.DOCK_BAR_DP >= 44f)
        val viewports = listOf(
            Triple(1080, 2400, 2.75f),
            Triple(1080, 1920, 2.75f),
            Triple(720, 1600, 2.0f),
        )
        for ((w, h, d) in viewports) {
            val layout = PlayfieldLayoutSolver.solve(
                containerW = w,
                containerH = h,
                system = SpectrumSystem.ZX_SPECTRUM,
                densityPx = d,
            )
            assertTrue(
                "Dock top (${layout.dockBarRect.top}) must be strictly below gameRect bottom (${layout.gameRect.bottom}) for ${w}x${h}",
                layout.dockBarRect.top >= layout.gameRect.bottom,
            )
            assertTrue(
                "Portrait deck top (${layout.portraitDeckRect.top}) must be strictly below dockBarRect bottom (${layout.dockBarRect.bottom}) for ${w}x${h}",
                layout.portraitDeckRect.top >= layout.dockBarRect.bottom,
            )
            assertTrue(
                "DockBar height must be >= 44dp (${layout.dockBarRect.height} vs ${44f * d})",
                layout.dockBarRect.height >= 44f * d - 0.5f,
            )
        }
    }
}
