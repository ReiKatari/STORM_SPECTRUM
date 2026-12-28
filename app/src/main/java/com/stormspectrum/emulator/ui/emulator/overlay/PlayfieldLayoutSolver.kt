package com.stormspectrum.emulator.ui.emulator.overlay

import android.graphics.RectF
import androidx.compose.ui.geometry.Rect
import com.stormspectrum.emulator.model.ScreenRectConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import kotlin.math.floor

data class PlayfieldLayout(
    val gameRect: Rect,
    val dockBarRect: Rect,
    val leftWingRect: Rect,
    val rightWingRect: Rect,
    val portraitDeckRect: Rect,
    val edgeHandleRect: Rect,
    val isLandscape: Boolean,
    val isStretchMode: Boolean,
    val hasSideWings: Boolean,
    val safeRect: Rect,
)

/**
 * Unified STORM Gold-standard playfield & control-zone solver (SPEC-009, SPEC-054):
 * - Landscape: 88% height non-overlapping viewport with spacious symmetric side wings.
 * - Portrait: 38% height top-aligned viewport + 48dp flush edge-to-edge rectangular
 *   hotkey-only DockBar (left = 0f, right = fullW) strictly BELOW gameRect and ABOVE
 *   the lower control deck (matching STORM NES).
 * - Zero overlap between game viewport, bezels, DockBar, and controls.
 */
object PlayfieldLayoutSolver {

    const val DOCK_BAR_DP = 48f
    const val DOCK_GAP_DP = 6f
    const val MIN_WING_DP = 56f
    const val STRETCH_WING_THRESHOLD_DP = 48f
    const val BEZEL_INVARIANT_RAIL_DP = 148f
    const val EDGE_ANCHOR_MARGIN_DP = 8f

    fun effectiveDensity(containerW: Float, containerH: Float, densityPx: Float): Float {
        val minDim = minOf(containerW, containerH).coerceAtLeast(240f)
        val clamped = densityPx.coerceIn(1.0f, 4.5f)
        return minOf(clamped, (minDim / 360f).coerceAtLeast(0.85f))
    }

    fun solve(
        containerW: Int,
        containerH: Int,
        system: SpectrumSystem,
        skinId: SpectrumSkinId = SpectrumSkinId.NONE,
        aspectMode: Int = 0,
        nativeW: Int = system.defaultWidth,
        nativeH: Int = system.defaultHeight,
        customScreen: ScreenRectConfig? = null,
        safeLeftPx: Float = 0f,
        safeTopPx: Float = 0f,
        safeRightPx: Float = 0f,
        safeBottomPx: Float = 0f,
        densityPx: Float = 2.75f,
        customBezelCutout: RectF? = null,
    ): PlayfieldLayout {
        val fullW = containerW.coerceAtLeast(64).toFloat()
        val fullH = containerH.coerceAtLeast(64).toFloat()
        val d = effectiveDensity(fullW, fullH, densityPx)
        val isLandscape = containerW > containerH

        val safeL = safeLeftPx.coerceAtLeast(0f)
        val safeT = safeTopPx.coerceAtLeast(0f)
        val safeR = safeRightPx.coerceAtLeast(0f)
        val safeB = safeBottomPx.coerceAtLeast(0f)
        val safeW = (fullW - safeL - safeR).coerceAtLeast(64f)
        val safeH = (fullH - safeT - safeB).coerceAtLeast(64f)
        val safeRect = Rect(safeL, safeT, safeL + safeW, safeT + safeH)

        val preset = customScreen?.screenPreset ?: 0
        val effAspect = customScreen?.aspectMode?.takeIf { customScreen.useCustom } ?: aspectMode
        val rotated = customScreen != null && (customScreen.rotationDeg == 90 || customScreen.rotationDeg == 270)
        val rawSrcW = nativeW.coerceAtLeast(64).toFloat()
        val rawSrcH = nativeH.coerceAtLeast(64).toFloat()
        val baseW = if (rotated) rawSrcH else rawSrcW
        val baseH = if (rotated) rawSrcW else rawSrcH

        val baseDar = when (system) {
            SpectrumSystem.SINCLAIR_QL -> 16f / 10f
            SpectrumSystem.SAM_COUPE -> 4f / 3f
            SpectrumSystem.ZX_SPECTRUM_NEXT -> 4f / 3f
            SpectrumSystem.JUPITER_ACE -> 4f / 3f
            SpectrumSystem.ZX80, SpectrumSystem.ZX81 -> 4f / 3f
            SpectrumSystem.ZX_SPECTRUM -> 4f / 3f
        }
        val dar = if (rotated) (1f / baseDar) else baseDar
        val srcAspect = when (effAspect) {
            0 -> dar
            1 -> (baseW / baseH).coerceIn(0.5f, 2.5f)
            else -> dar
        }

        val has3DSkin = skinId != SpectrumSkinId.NONE &&
            !(customScreen?.hideSkinInFullscreen == true && (preset == 2 || effAspect == 2))

        // 1. Custom Bezel cutout override (exact transparent cutout mapping)
        if (skinId == SpectrumSkinId.CUSTOM_BEZEL && customBezelCutout != null &&
            customBezelCutout.width() > 0.1f && customBezelCutout.height() > 0.1f
        ) {
            val cutL = fullW * customBezelCutout.left.coerceIn(0f, 0.9f)
            val cutT = fullH * customBezelCutout.top.coerceIn(0f, 0.9f)
            val cutW = fullW * customBezelCutout.width().coerceIn(0.1f, 1.0f)
            val cutH = fullH * customBezelCutout.height().coerceIn(0.1f, 1.0f)
            val (tw, th) = if (effAspect == 2) {
                cutW to cutH
            } else {
                fitAspect(cutW, cutH, srcAspect, integerSnap = (effAspect == 1), baseW = baseW, baseH = baseH)
            }
            val gameRect = Rect(
                cutL + (cutW - tw) * 0.5f,
                cutT + (cutH - th) * 0.5f,
                cutL + (cutW - tw) * 0.5f + tw,
                cutT + (cutH - th) * 0.5f + th,
            )
            return buildAuxiliaryRegions(
                gameRect = gameRect,
                fullW = fullW,
                fullH = fullH,
                safeRect = safeRect,
                d = d,
                isLandscape = isLandscape,
                forceStretch = (tw >= safeW * 0.92f && th >= safeH * 0.88f),
            )
        }

        // 2. Free Custom Screen Rect mode
        if (customScreen != null && (customScreen.useCustom || preset == 4)) {
            val boxW = safeW * customScreen.widthFraction.coerceIn(0.20f, 1.0f)
            val boxH = safeH * customScreen.heightFraction.coerceIn(0.20f, 1.0f)
            val (tw, th) = if (customScreen.aspectMode == 2) {
                boxW to boxH
            } else {
                fitAspect(boxW, boxH, srcAspect, integerSnap = (customScreen.aspectMode == 1), baseW = baseW, baseH = baseH)
            }
            val cx = safeL + safeW * customScreen.centerX.coerceIn(0.05f, 0.95f)
            val cy = safeT + safeH * customScreen.centerY.coerceIn(0.05f, 0.95f)
            val left = (cx - tw * 0.5f).coerceIn(safeL, (safeRect.right - tw).coerceAtLeast(safeL))
            val top = (cy - th * 0.5f).coerceIn(safeT, (safeRect.bottom - th).coerceAtLeast(safeT))
            val gameRect = Rect(left, top, left + tw, top + th)
            return buildAuxiliaryRegions(
                gameRect = gameRect,
                fullW = fullW,
                fullH = fullH,
                safeRect = safeRect,
                d = d,
                isLandscape = isLandscape,
                forceStretch = (tw >= safeW * 0.92f && th >= safeH * 0.88f),
            )
        }

        // 3. Fullscreen Stretch mode (only when explicitly requested and no 3D skin)
        if (preset == 2 || (!has3DSkin && effAspect == 2)) {
            val stretchRect = Rect(0f, 0f, fullW, fullH)
            return buildAuxiliaryRegions(
                gameRect = stretchRect,
                fullW = fullW,
                fullH = fullH,
                safeRect = safeRect,
                d = d,
                isLandscape = isLandscape,
                forceStretch = true,
            )
        }

        // 4. Landscape Gold Layout (88% height non-overlapping viewport + spacious symmetric side wings)
        if (isLandscape) {
            val symSafeX = maxOf(safeL, safeR)
            val availW = when {
                preset == 3 -> safeW * 0.64f
                has3DSkin -> safeW * 0.72f
                else -> safeW
            }
            val availH = when {
                preset == 3 -> safeH * 0.88f
                has3DSkin -> safeH * 0.88f
                else -> fullH
            }
            val integerSnap = (effAspect == 1 || preset == 3)
            val (tw, th) = fitAspect(availW, availH, srcAspect, integerSnap = integerSnap, baseW = baseW, baseH = baseH)
            val left = if (fullW - 2f * symSafeX >= tw + 2f * (MIN_WING_DP + 8f) * d) {
                (fullW - tw) * 0.5f
            } else {
                safeL + (safeW - tw) * 0.5f
            }
            val top = if (has3DSkin || preset == 3) {
                safeT + (safeH - th) * 0.5f
            } else {
                (fullH - th) * 0.5f
            }
            val gameRect = Rect(left, top, left + tw, top + th)
            return buildAuxiliaryRegions(
                gameRect = gameRect,
                fullW = fullW,
                fullH = fullH,
                safeRect = safeRect,
                d = d,
                isLandscape = true,
                forceStretch = false,
            )
        }

        // 5. Portrait Gold Layout (viewport at top -> 48dp DockBar BELOW viewport -> lower controls deck, matching STORM NES)
        val topPad = if (has3DSkin) 10f * d else 4f * d
        val dockBarH = DOCK_BAR_DP * d
        val dockGap = DOCK_GAP_DP * d
        val minControlsHeight = (safeH * 0.48f).coerceAtLeast(250f * d)
        val maxGameHByDeck = (safeH - topPad - dockGap - dockBarH - dockGap - minControlsHeight)
            .coerceAtLeast(safeH * 0.28f)

        val availW = if (has3DSkin) safeW * 0.84f else safeW * 0.92f
        val availH = minOf(maxGameHByDeck, if (has3DSkin) safeH * 0.36f else safeH * 0.38f)
        val integerSnap = (effAspect == 1 || preset == 3)
        val (tw, th) = fitAspect(availW, availH, srcAspect, integerSnap = integerSnap, baseW = baseW, baseH = baseH)
        val left = safeL + (safeW - tw) * 0.5f
        val top = safeT + topPad
        val gameRect = Rect(left, top, left + tw, top + th)

        return buildAuxiliaryRegions(
            gameRect = gameRect,
            fullW = fullW,
            fullH = fullH,
            safeRect = safeRect,
            d = d,
            isLandscape = false,
            forceStretch = false,
        )
    }

    private fun fitAspect(
        availW: Float,
        availH: Float,
        aspect: Float,
        integerSnap: Boolean,
        baseW: Float,
        baseH: Float,
    ): Pair<Float, Float> {
        val safeAvailW = availW.coerceAtLeast(32f)
        val safeAvailH = availH.coerceAtLeast(32f)
        var targetW = safeAvailW
        var targetH = targetW / aspect
        if (targetH > safeAvailH) {
            targetH = safeAvailH
            targetW = targetH * aspect
        }
        if (integerSnap && baseW > 0f && baseH > 0f) {
            val scale = minOf(floor(targetW / baseW), floor(targetH / baseH)).toInt().coerceAtLeast(1)
            val snapW = baseW * scale
            val snapH = baseH * scale
            if (snapW <= safeAvailW + 1f && snapH <= safeAvailH + 1f) {
                return snapW to snapH
            }
        }
        return targetW to targetH
    }

    private fun buildAuxiliaryRegions(
        gameRect: Rect,
        fullW: Float,
        fullH: Float,
        safeRect: Rect,
        d: Float,
        isLandscape: Boolean,
        forceStretch: Boolean,
    ): PlayfieldLayout {
        val dockBarH = DOCK_BAR_DP * d
        val dockGap = DOCK_GAP_DP * d
        val edgeSz = 36f * d
        val edgeHandleRect = Rect(
            safeRect.left + 4f * d,
            safeRect.top + 4f * d,
            safeRect.left + 4f * d + edgeSz,
            safeRect.top + 4f * d + edgeSz,
        )

        if (isLandscape) {
            val edgeAnchorMargin = EDGE_ANCHOR_MARGIN_DP * d
            val leftStart = safeRect.left + edgeAnchorMargin
            val rightEnd = safeRect.right - edgeAnchorMargin
            val availLeftW = (gameRect.left - leftStart).coerceAtLeast(0f)
            val availRightW = (rightEnd - gameRect.right).coerceAtLeast(0f)
            val isStretch = forceStretch || availLeftW < STRETCH_WING_THRESHOLD_DP * d || availRightW < STRETCH_WING_THRESHOLD_DP * d
            val hasSideWings = !isStretch && availLeftW >= MIN_WING_DP * d && availRightW >= MIN_WING_DP * d

            // Bezel-invariant landscape rail width & outer edge hugging:
            // Controls always hug outer safe edges with fixed sizing independent of 3D-Skin/Bezel/cutout.
            val baselineDarW = minOf(safeRect.width, fullH * (4f / 3f))
            val baselineSideRailW = ((safeRect.width - baselineDarW) * 0.5f - edgeAnchorMargin)
                .coerceAtLeast(MIN_WING_DP * d)
            val bezelInvariantRail = minOf(BEZEL_INVARIANT_RAIL_DP * d, baselineSideRailW)
            val leftWingW = bezelInvariantRail
            val rightWingW = bezelInvariantRail
            val leftWingRect = Rect(leftStart, safeRect.top, leftStart + leftWingW, safeRect.bottom)
            val rightWingRect = Rect(rightEnd - rightWingW, safeRect.top, rightEnd, safeRect.bottom)
            return PlayfieldLayout(
                gameRect = gameRect,
                dockBarRect = Rect.Zero,
                leftWingRect = leftWingRect,
                rightWingRect = rightWingRect,
                portraitDeckRect = Rect.Zero,
                edgeHandleRect = edgeHandleRect,
                isLandscape = true,
                isStretchMode = isStretch,
                hasSideWings = hasSideWings,
                safeRect = safeRect,
            )
        }

        // Flush edge-to-edge rectangular Portrait DockBar strictly BELOW gameRect and ABOVE portraitDeckRect (matching STORM NES)
        val dockTop = (gameRect.bottom + dockGap)
            .coerceAtMost(safeRect.bottom - dockBarH - 80f * d)
            .coerceAtLeast(gameRect.bottom + 1f)
        val dockBot = (dockTop + dockBarH)
            .coerceAtMost(safeRect.bottom - 40f * d)
            .coerceAtLeast(dockTop + 24f * d)
        val dockBarRect = Rect(
            left = 0f,
            top = dockTop,
            right = fullW,
            bottom = dockBot,
        )
        val deckTop = (dockBarRect.bottom + dockGap)
            .coerceAtLeast(dockBarRect.bottom + 1f)
            .coerceAtMost(safeRect.bottom - 60f * d)
        val portraitDeckRect = Rect(
            left = safeRect.left,
            top = deckTop,
            right = safeRect.right,
            bottom = safeRect.bottom,
        )
        return PlayfieldLayout(
            gameRect = gameRect,
            dockBarRect = dockBarRect,
            leftWingRect = Rect.Zero,
            rightWingRect = Rect.Zero,
            portraitDeckRect = portraitDeckRect,
            edgeHandleRect = edgeHandleRect,
            isLandscape = false,
            isStretchMode = forceStretch,
            hasSideWings = false,
            safeRect = safeRect,
        )
    }
}
