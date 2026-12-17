package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.ui.geometry.Rect
import com.stormspectrum.emulator.model.CustomControlPos
import com.stormspectrum.emulator.model.OrientationControlsLayout
import com.stormspectrum.emulator.model.SystemOverlayProfile
import kotlin.math.abs
import kotlin.math.round

internal enum class EditorControlTarget(val displayTag: String) {
    DPAD("D-PAD"),
    RIGHT_STICK("R-STICK"),
    FIRE_CLUSTER("F1+F2"),
    FIRE1("F1"),
    FIRE2("F2"),
    JUMP("JMP"),
    TURBO("TRB"),
    SPACE("SPACE"),
    ENTER("ENTER"),
    KBD("KBD"),
    TAPE("TAPE"),
    REWIND("RW"),
    FAST_FORWARD("FF"),
    QUICK_SAVE("QS"),
    QUICK_LOAD("QL"),
    SCREENSHOT("SHOT"),
    MENU("MENU"),
}

internal enum class GridSnapMode(val stepFraction: Float, val label: String) {
    OFF(0f, "Off"),
    PCT_2(0.02f, "2%"),
    PCT_4(0.04f, "4%"),
    PCT_5(0.05f, "5%"),
    PCT_8(0.08f, "8%");

    fun next(): GridSnapMode = entries[(ordinal + 1) % entries.size]
}

internal enum class SnapGuideKind {
    CENTER_SYMMETRY,
    WING_CENTER,
    EDGE_MAGNET,
    SIBLING_ALIGN,
    MIRROR_SYMMETRY,
}

internal data class ActiveSnapGuide(
    val isVertical: Boolean,
    val fraction: Float,
    val kind: SnapGuideKind,
)

internal data class SnapResult(
    val xFraction: Float,
    val yFraction: Float,
    val guides: List<ActiveSnapGuide>,
)

/**
 * Magnetic snap grid, sibling alignment, viewport edge magnets & mirror symmetry engine
 * for STORM SPECTRUM Layout Editor (matching STORM NES / SNES / N64 / MEGA gold standard).
 */
internal object LayoutEditorSnapEngine {

    fun getPosition(lay: OrientationControlsLayout, target: EditorControlTarget): CustomControlPos = when (target) {
        EditorControlTarget.DPAD -> lay.dpadPos
        EditorControlTarget.RIGHT_STICK -> lay.rightStickPos
        EditorControlTarget.FIRE_CLUSTER -> lay.fireClusterPos
        EditorControlTarget.FIRE1 -> lay.btnFire1Pos
        EditorControlTarget.FIRE2 -> lay.btnFire2Pos
        EditorControlTarget.JUMP -> lay.btnJumpPos
        EditorControlTarget.TURBO -> lay.btnTurboPos
        EditorControlTarget.SPACE -> lay.spacePos
        EditorControlTarget.ENTER -> lay.enterPos
        EditorControlTarget.KBD -> lay.keyboardTogglePos
        EditorControlTarget.TAPE -> lay.tapeQuickPos
        EditorControlTarget.REWIND -> lay.rewindBtnPos
        EditorControlTarget.FAST_FORWARD -> lay.fastForwardBtnPos
        EditorControlTarget.QUICK_SAVE -> lay.quickSaveBtnPos
        EditorControlTarget.QUICK_LOAD -> lay.quickLoadBtnPos
        EditorControlTarget.SCREENSHOT -> lay.screenshotBtnPos
        EditorControlTarget.MENU -> lay.menuBtnPos
    }

    fun withPosition(lay: OrientationControlsLayout, target: EditorControlTarget, pos: CustomControlPos): OrientationControlsLayout {
        val clamped = pos.copy(
            xFraction = pos.xFraction.coerceIn(0.03f, 0.97f),
            yFraction = pos.yFraction.coerceIn(0.03f, 0.97f),
            scale = pos.scale.coerceIn(0.60f, 1.60f),
        )
        return when (target) {
            EditorControlTarget.DPAD -> lay.copy(dpadPos = clamped)
            EditorControlTarget.RIGHT_STICK -> lay.copy(rightStickPos = clamped)
            EditorControlTarget.FIRE_CLUSTER -> lay.copy(fireClusterPos = clamped)
            EditorControlTarget.FIRE1 -> lay.copy(btnFire1Pos = clamped)
            EditorControlTarget.FIRE2 -> lay.copy(btnFire2Pos = clamped)
            EditorControlTarget.JUMP -> lay.copy(btnJumpPos = clamped)
            EditorControlTarget.TURBO -> lay.copy(btnTurboPos = clamped)
            EditorControlTarget.SPACE -> lay.copy(spacePos = clamped)
            EditorControlTarget.ENTER -> lay.copy(enterPos = clamped)
            EditorControlTarget.KBD -> lay.copy(keyboardTogglePos = clamped)
            EditorControlTarget.TAPE -> lay.copy(tapeQuickPos = clamped)
            EditorControlTarget.REWIND -> lay.copy(rewindBtnPos = clamped)
            EditorControlTarget.FAST_FORWARD -> lay.copy(fastForwardBtnPos = clamped)
            EditorControlTarget.QUICK_SAVE -> lay.copy(quickSaveBtnPos = clamped)
            EditorControlTarget.QUICK_LOAD -> lay.copy(quickLoadBtnPos = clamped)
            EditorControlTarget.SCREENSHOT -> lay.copy(screenshotBtnPos = clamped)
            EditorControlTarget.MENU -> lay.copy(menuBtnPos = clamped)
        }
    }

    fun mirrorPartner(target: EditorControlTarget): EditorControlTarget? = when (target) {
        EditorControlTarget.DPAD -> EditorControlTarget.FIRE_CLUSTER
        EditorControlTarget.FIRE_CLUSTER -> EditorControlTarget.DPAD
        EditorControlTarget.SPACE -> EditorControlTarget.ENTER
        EditorControlTarget.ENTER -> EditorControlTarget.SPACE
        EditorControlTarget.KBD -> EditorControlTarget.TAPE
        EditorControlTarget.TAPE -> EditorControlTarget.KBD
        EditorControlTarget.REWIND -> EditorControlTarget.FAST_FORWARD
        EditorControlTarget.FAST_FORWARD -> EditorControlTarget.REWIND
        EditorControlTarget.QUICK_SAVE -> EditorControlTarget.QUICK_LOAD
        EditorControlTarget.QUICK_LOAD -> EditorControlTarget.QUICK_SAVE
        EditorControlTarget.MENU -> EditorControlTarget.SCREENSHOT
        EditorControlTarget.SCREENSHOT -> EditorControlTarget.MENU
        else -> null
    }

    fun applyMirrorSymmetry(
        lay: OrientationControlsLayout,
        target: EditorControlTarget,
        newPos: CustomControlPos,
    ): OrientationControlsLayout {
        val partner = mirrorPartner(target) ?: return lay
        val mirrored = CustomControlPos(
            xFraction = (1f - newPos.xFraction).coerceIn(0.03f, 0.97f),
            yFraction = newPos.yFraction.coerceIn(0.03f, 0.97f),
            scale = newPos.scale.coerceIn(0.60f, 1.60f),
        )
        return withPosition(lay, partner, mirrored)
    }

    fun snapToGrid(value: Float, gridMode: GridSnapMode): Float {
        if (gridMode == GridSnapMode.OFF || gridMode.stepFraction <= 0f) return value.coerceIn(0.03f, 0.97f)
        return (round(value / gridMode.stepFraction) * gridMode.stepFraction).coerceIn(0.03f, 0.97f)
    }

    fun activeTargetsFor(profile: SystemOverlayProfile, showTape: Boolean): List<EditorControlTarget> = buildList {
        if (profile.showDpad) add(EditorControlTarget.DPAD)
        if (profile.showRightStick) add(EditorControlTarget.RIGHT_STICK)
        if (profile.separateFireButtons) {
            if (profile.showFire1Btn) add(EditorControlTarget.FIRE1)
            if (profile.showFire2Btn) add(EditorControlTarget.FIRE2)
        } else if (profile.showFire1Btn || profile.showFire2Btn) {
            add(EditorControlTarget.FIRE_CLUSTER)
        }
        if (profile.showJumpBtn) add(EditorControlTarget.JUMP)
        if (profile.showTurboBtn) add(EditorControlTarget.TURBO)
        if (profile.showSpaceBtn) add(EditorControlTarget.SPACE)
        if (profile.showEnterBtn) add(EditorControlTarget.ENTER)
        if (profile.showKeyboardBtn) add(EditorControlTarget.KBD)
        if (showTape) add(EditorControlTarget.TAPE)
        if (profile.showQuickStrip) {
            if (profile.showRewindBtn) add(EditorControlTarget.REWIND)
            if (profile.showFastForwardBtn) add(EditorControlTarget.FAST_FORWARD)
            if (profile.showQuickSaveBtn) add(EditorControlTarget.QUICK_SAVE)
            if (profile.showQuickLoadBtn) add(EditorControlTarget.QUICK_LOAD)
            if (profile.showScreenshotBtn) add(EditorControlTarget.SCREENSHOT)
            if (profile.showMenuBtn) add(EditorControlTarget.MENU)
        }
    }

    fun computeMagneticSnap(
        target: EditorControlTarget?,
        rawX: Float,
        rawY: Float,
        lay: OrientationControlsLayout,
        activeTargets: List<EditorControlTarget>,
        gameRectFrac: Rect,
        gridMode: GridSnapMode,
        densityPx: Float,
        safeW: Float,
        safeH: Float,
    ): SnapResult {
        val threshX = ((8f * densityPx) / safeW.coerceAtLeast(100f)).coerceIn(0.008f, 0.045f)
        val threshY = ((8f * densityPx) / safeH.coerceAtLeast(100f)).coerceIn(0.008f, 0.045f)

        var bestX = rawX.coerceIn(0.03f, 0.97f)
        var bestXDist = threshX
        var guideX: ActiveSnapGuide? = null

        var bestY = rawY.coerceIn(0.03f, 0.97f)
        var bestYDist = threshY
        var guideY: ActiveSnapGuide? = null

        fun testX(candidate: Float, kind: SnapGuideKind) {
            val d = abs(rawX - candidate)
            if (d < bestXDist) {
                bestXDist = d
                bestX = candidate
                guideX = ActiveSnapGuide(isVertical = true, fraction = candidate, kind = kind)
            }
        }

        fun testY(candidate: Float, kind: SnapGuideKind) {
            val d = abs(rawY - candidate)
            if (d < bestYDist) {
                bestYDist = d
                bestY = candidate
                guideY = ActiveSnapGuide(isVertical = false, fraction = candidate, kind = kind)
            }
        }

        // Center symmetry & wing centers
        testX(0.50f, SnapGuideKind.CENTER_SYMMETRY)
        testY(0.50f, SnapGuideKind.CENTER_SYMMETRY)
        if (gameRectFrac.left > 0.08f) testX(gameRectFrac.left * 0.5f, SnapGuideKind.WING_CENTER)
        if (gameRectFrac.right < 0.92f) testX((gameRectFrac.right + 1f) * 0.5f, SnapGuideKind.WING_CENTER)

        // Viewport edge magnets
        testX(gameRectFrac.left, SnapGuideKind.EDGE_MAGNET)
        testX(gameRectFrac.right, SnapGuideKind.EDGE_MAGNET)
        testY(gameRectFrac.top, SnapGuideKind.EDGE_MAGNET)
        testY(gameRectFrac.bottom, SnapGuideKind.EDGE_MAGNET)

        // Sibling alignment & mirror symmetry
        activeTargets.forEach { sib ->
            if (sib == target) return@forEach
            val sp = getPosition(lay, sib)
            testX(sp.xFraction, SnapGuideKind.SIBLING_ALIGN)
            testY(sp.yFraction, SnapGuideKind.SIBLING_ALIGN)
            testX(1f - sp.xFraction, SnapGuideKind.MIRROR_SYMMETRY)
        }

        if (guideX == null) bestX = snapToGrid(bestX, gridMode)
        if (guideY == null) bestY = snapToGrid(bestY, gridMode)

        return SnapResult(bestX, bestY, listOfNotNull(guideX, guideY))
    }
}
