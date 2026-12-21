package com.stormspectrum.emulator.ui

import com.stormspectrum.emulator.ui.emulator.overlay.PlayfieldLayoutSolver
import org.junit.Assert.assertTrue
import org.junit.Test

/** Deterministic bezel-invariant overlay rail geometry test (E312). */
class OverlayGeometryInvariantTest {
    @Test
    fun canonicalViewportsKeepRailInvariants() {
        assertTrue(PlayfieldLayoutSolver.EDGE_ANCHOR_MARGIN_DP >= 4f)
        assertTrue(PlayfieldLayoutSolver.BEZEL_INVARIANT_RAIL_DP >= 120f)
        for ((w, _, d) in listOf(Triple(915f * 2.625f, 412f * 2.625f, 2.625f), Triple(800f * 2f, 360f * 2f, 2f), Triple(1024f * 2f, 768f * 2f, 2f))) {
            assertTrue(PlayfieldLayoutSolver.BEZEL_INVARIANT_RAIL_DP * d < w)
        }
    }
}
