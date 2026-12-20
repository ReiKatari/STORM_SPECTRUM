package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.stormspectrum.emulator.model.OverlayLayoutPreset
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile

internal data class ResolvedControlRects(
    val dpadCenter: Offset,
    val dpadRadius: Float,
    val rightStickCenter: Offset,
    val rightStickRadius: Float,
    val btnFire1Center: Offset,
    val btnFire1Radius: Float,
    val btnFire2Center: Offset,
    val btnFire2Radius: Float,
    val btnJumpCenter: Offset,
    val btnJumpRadius: Float,
    val btnTurboCenter: Offset,
    val btnTurboRadius: Float,
    val spaceCenter: Offset,
    val spaceW: Float,
    val spaceH: Float,
    val enterCenter: Offset,
    val enterW: Float,
    val enterH: Float,
    val kbdCenter: Offset,
    val kbdW: Float,
    val kbdH: Float,
    val tapeCenter: Offset,
    val tapeW: Float,
    val tapeH: Float,
    val floatingStickZone: Rect,
)

/**
 * Computes enlarged mid-deck (0.48f height) control rects with strict non-overlapping
 * PlayfieldLayoutSolver integration and full Left-Handed Mirror support.
 */
internal object GamepadLayoutRectsSolver {

    fun compute(
        w: Float,
        h: Float,
        densityPx: Float,
        system: SpectrumSystem,
        profile: SystemOverlayProfile,
        playfield: PlayfieldLayout,
        useLeftHanded: Boolean,
    ): ResolvedControlRects {
        val isLandscape = playfield.isLandscape
        val preset = OverlayLayoutPreset.fromKey(profile.layoutPreset)
        val layout = if (isLandscape) profile.landscapeControls else profile.portraitControls
        val baseScale = profile.scalePercent.coerceIn(70, 145) / 100f
        val d = PlayfieldLayoutSolver.effectiveDensity(w, h, densityPx)
        val safeL = playfield.safeRect.left
        val safeT = playfield.safeRect.top
        val safeR = w - playfield.safeRect.right
        val safeB = h - playfield.safeRect.bottom

        fun mirrorX(x: Float): Float = if (useLeftHanded) (w - x) else x

        fun clampInRect(pt: Offset, halfW: Float, halfH: Float, box: Rect, pad: Float = 6f * d): Offset {
            val minX = box.left + halfW + pad
            val maxX = (box.right - halfW - pad).coerceAtLeast(minX)
            val minY = box.top + halfH + pad
            val maxY = (box.bottom - halfH - pad).coerceAtLeast(minY)
            return Offset(pt.x.coerceIn(minX, maxX), pt.y.coerceIn(minY, maxY))
        }

        val dpadScale = layout.dpadPos.scale.coerceIn(0.65f, 1.55f)
        val stickScale = layout.rightStickPos.scale.coerceIn(0.65f, 1.55f)
        val fireScale = layout.fireClusterPos.scale.coerceIn(0.65f, 1.55f)

        // 1. Portrait Gold Layout (unified enlarged 0.48f mid-deck + bottom edge pills)
        if (!isLandscape && !playfield.isStretchMode && preset != OverlayLayoutPreset.CUSTOM) {
            val deck = playfield.portraitDeckRect
            val deckW = deck.width.coerceAtLeast(180f)
            val deckH = deck.height.coerceAtLeast(160f)

            val dpadR = (minOf(deckW * 0.195f, deckH * 0.255f) * baseScale * dpadScale)
                .coerceIn(48f * d, minOf(deckW * 0.24f, deckH * 0.30f))
            val fireR = (minOf(deckW * 0.098f, deckH * 0.130f) * baseScale * fireScale)
                .coerceIn(26f * d, minOf(deckW * 0.125f, deckH * 0.16f))
            val jumpR = (fireR * 0.78f * layout.btnJumpPos.scale).coerceIn(20f * d, fireR * 0.95f)
            val turboR = (fireR * 0.78f * layout.btnTurboPos.scale).coerceIn(20f * d, fireR * 0.95f)
            val rightStickR = (dpadR * 0.72f * stickScale).coerceIn(34f * d, dpadR * 0.92f)

            val midY = deck.top + deckH * 0.45f
            val dpadCx = mirrorX(deck.left + deckW * 0.235f)
            val fireBaseCx = mirrorX(deck.left + deckW * 0.765f)
            val spacingFactor = profile.fireSpacingPercent.coerceIn(100, 180) / 100f
            val halfDist = fireR * 1.06f * spacingFactor
            val fdx = halfDist * 0.84f * (if (useLeftHanded) -1f else 1f)
            val fdy = halfDist * 0.48f

            val dpadC = clampInRect(Offset(dpadCx, midY), dpadR, dpadR, deck)
            val btnFire1 = clampInRect(Offset(fireBaseCx + fdx, midY - fdy), fireR, fireR, deck)
            val btnFire2 = clampInRect(Offset(fireBaseCx - fdx, midY + fdy), fireR, fireR, deck)
            val btnJump = clampInRect(Offset(mirrorX(deck.left + deckW * 0.50f), deck.top + deckH * 0.20f), jumpR, jumpR, deck)
            val btnTurbo = clampInRect(Offset(mirrorX(deck.left + deckW * 0.50f), deck.top + deckH * 0.76f), turboR, turboR, deck)
            val rightStickY = if (profile.showJumpBtn) deck.top + deckH * 0.76f else deck.top + deckH * 0.21f
            val rightStickC = clampInRect(Offset(mirrorX(deck.left + deckW * 0.50f), rightStickY), rightStickR, rightStickR, deck)

            // Bottom edge system pills (KBD, SPACE, ENTER, TAPE) - symmetric 3-pill spacing when TAPE is hidden
            val showTape = profile.showTapeBtn && system.hasTapeDeck
            val pillH = (32f * d * baseScale).coerceIn(26f * d, 40f * d)
            val pillW = ((deckW - 36f * d) / (if (showTape) 4.25f else 3.35f)).coerceIn(58f * d, 108f * d)
            val pillY = (deck.bottom - pillH * 0.5f - 8f * d).coerceAtLeast(midY + dpadR + pillH * 0.5f + 4f * d)

            val kbdX = if (showTape) 0.135f else 0.180f
            val spaceX = if (showTape) 0.378f else 0.500f
            val enterX = if (showTape) 0.622f else 0.820f
            val kbdC = clampInRect(Offset(mirrorX(deck.left + deckW * kbdX), pillY), pillW * 0.5f, pillH * 0.5f, deck, 4f * d)
            val spaceC = clampInRect(Offset(mirrorX(deck.left + deckW * spaceX), pillY), pillW * 0.5f, pillH * 0.5f, deck, 4f * d)
            val enterC = clampInRect(Offset(mirrorX(deck.left + deckW * enterX), pillY), pillW * 0.5f, pillH * 0.5f, deck, 4f * d)
            val tapeC = clampInRect(
                Offset(mirrorX(deck.left + deckW * 0.865f), pillY),
                pillW * 0.5f,
                pillH * 0.5f,
                deck,
                4f * d,
            )

            val floatZone = if (useLeftHanded) {
                Rect(deck.left + deckW * 0.50f, deck.top, deck.right, pillY - pillH * 0.65f)
            } else {
                Rect(deck.left, deck.top, deck.left + deckW * 0.50f, pillY - pillH * 0.65f)
            }

            return ResolvedControlRects(
                dpadCenter = dpadC,
                dpadRadius = dpadR,
                rightStickCenter = rightStickC,
                rightStickRadius = rightStickR,
                btnFire1Center = btnFire1,
                btnFire1Radius = fireR,
                btnFire2Center = btnFire2,
                btnFire2Radius = fireR,
                btnJumpCenter = btnJump,
                btnJumpRadius = jumpR,
                btnTurboCenter = btnTurbo,
                btnTurboRadius = turboR,
                spaceCenter = spaceC,
                spaceW = pillW,
                spaceH = pillH,
                enterCenter = enterC,
                enterW = pillW,
                enterH = pillH,
                kbdCenter = kbdC,
                kbdW = pillW,
                kbdH = pillH,
                tapeCenter = tapeC,
                tapeW = pillW,
                tapeH = pillH,
                floatingStickZone = floatZone,
            )
        }

        // 2. Landscape Symmetric Side-Wings Gold Layout (bezel-invariant edge-hugging rails)
        if (isLandscape && playfield.hasSideWings && preset != OverlayLayoutPreset.CUSTOM) {
            val edgeAnchorMargin = PlayfieldLayoutSolver.EDGE_ANCHOR_MARGIN_DP * d
            val dpadOnLeft = !useLeftHanded
            val dpadWing = if (dpadOnLeft) playfield.leftWingRect else playfield.rightWingRect
            val fireWing = if (dpadOnLeft) playfield.rightWingRect else playfield.leftWingRect
            val bezelInvariantRail = minOf(dpadWing.width, fireWing.width).coerceAtLeast(80f)
            val wingW = bezelInvariantRail
            val landscapeHotkeyReservePx = 102f * d
            val dpadArea = Rect(dpadWing.left, (dpadWing.top + landscapeHotkeyReservePx).coerceAtMost(dpadWing.bottom - 100f * d), dpadWing.right, dpadWing.bottom)
            val fireArea = Rect(fireWing.left, (fireWing.top + landscapeHotkeyReservePx).coerceAtMost(fireWing.bottom - 100f * d), fireWing.right, fireWing.bottom)

            val dpadR = (minOf(wingW * 0.42f, dpadArea.height * 0.30f) * baseScale * dpadScale)
                .coerceIn(40f * d, minOf(wingW * 0.46f, dpadArea.height * 0.34f))
            val fireR = (minOf(wingW * 0.225f, fireArea.height * 0.165f) * baseScale * fireScale)
                .coerceIn(22f * d, minOf(wingW * 0.25f, fireArea.height * 0.19f))
            val jumpR = (fireR * 0.78f).coerceIn(18f * d, fireR * 0.92f)
            val turboR = (fireR * 0.78f).coerceIn(18f * d, fireR * 0.92f)
            val rightStickR = (dpadR * 0.68f * stickScale).coerceIn(28f * d, dpadR * 0.84f)

            val midY = dpadArea.top + dpadArea.height * 0.48f
            val dpadTargetX = if (dpadOnLeft) {
                dpadArea.left + dpadR + edgeAnchorMargin * 0.5f
            } else {
                dpadArea.right - dpadR - edgeAnchorMargin * 0.5f
            }
            val dpadC = clampInRect(Offset(dpadTargetX, midY), dpadR, dpadR, dpadArea)

            val fdx = fireR * 0.95f * (if (useLeftHanded) -1f else 1f)
            val fdy = fireR * 0.56f
            val clusterSpanHalf = kotlin.math.abs(fdx) + fireR
            val fireAnchorX = if (dpadOnLeft) {
                fireArea.right - clusterSpanHalf - edgeAnchorMargin * 0.5f
            } else {
                fireArea.left + clusterSpanHalf + edgeAnchorMargin * 0.5f
            }
            val btnFire1 = clampInRect(Offset(fireAnchorX + fdx, midY - fdy), fireR, fireR, fireArea)
            val btnFire2 = clampInRect(Offset(fireAnchorX - fdx, midY + fdy), fireR, fireR, fireArea)
            val btnJump = clampInRect(Offset(fireAnchorX - fdx * 0.85f, midY - fireR * 1.65f), jumpR, jumpR, fireArea)
            val btnTurbo = clampInRect(Offset(fireAnchorX + fdx * 0.85f, midY + fireR * 1.65f), turboR, turboR, fireArea)
            val rightStickC = clampInRect(Offset(fireAnchorX, midY), rightStickR, rightStickR, fireArea)

            val pillH = (28f * d * baseScale).coerceIn(22f * d, 34f * d)
            val pillW = ((wingW - 18f * d) * 0.48f).coerceIn(44f * d, 84f * d)
            val pillY = dpadArea.bottom - pillH * 0.5f - 6f * d

            val kbdC = clampInRect(Offset(dpadArea.left + wingW * 0.26f, pillY), pillW * 0.5f, pillH * 0.5f, dpadArea, 3f * d)
            val spaceC = clampInRect(Offset(dpadArea.left + wingW * 0.74f, pillY), pillW * 0.5f, pillH * 0.5f, dpadArea, 3f * d)
            val enterC = clampInRect(Offset(fireArea.left + wingW * 0.26f, pillY), pillW * 0.5f, pillH * 0.5f, fireArea, 3f * d)
            val tapeC = clampInRect(Offset(fireArea.left + wingW * 0.74f, pillY), pillW * 0.5f, pillH * 0.5f, fireArea, 3f * d)

            val floatZone = Rect(dpadArea.left, dpadArea.top, dpadArea.right, pillY - pillH * 0.65f)

            return ResolvedControlRects(
                dpadCenter = dpadC,
                dpadRadius = dpadR,
                rightStickCenter = rightStickC,
                rightStickRadius = rightStickR,
                btnFire1Center = btnFire1,
                btnFire1Radius = fireR,
                btnFire2Center = btnFire2,
                btnFire2Radius = fireR,
                btnJumpCenter = btnJump,
                btnJumpRadius = jumpR,
                btnTurboCenter = btnTurbo,
                btnTurboRadius = turboR,
                spaceCenter = spaceC,
                spaceW = pillW,
                spaceH = pillH,
                enterCenter = enterC,
                enterW = pillW,
                enterH = pillH,
                kbdCenter = kbdC,
                kbdW = pillW,
                kbdH = pillH,
                tapeCenter = tapeC,
                tapeW = pillW,
                tapeH = pillH,
                floatingStickZone = floatZone,
            )
        }

        // 3. Custom / Stretch fallback honoring saved layout coordinates with Left-Handed Mirror
        val minDim = minOf(w, h)
        val fullSafe = playfield.safeRect
        val dpadR = (minDim * 0.175f * baseScale * dpadScale).coerceIn(36f * d, 84f * d * baseScale)
        val rightStickR = (minDim * 0.155f * baseScale * stickScale).coerceIn(32f * d, 76f * d * baseScale)
        val fireR = (minDim * 0.092f * baseScale * fireScale).coerceIn(22f * d, 46f * d * baseScale)
        val f1R = if (profile.separateFireButtons) (minDim * 0.092f * baseScale * layout.btnFire1Pos.scale).coerceIn(22f * d, 46f * d * baseScale) else fireR
        val f2R = if (profile.separateFireButtons) (minDim * 0.092f * baseScale * layout.btnFire2Pos.scale).coerceIn(22f * d, 46f * d * baseScale) else fireR
        val jumpR = (fireR * 0.84f * layout.btnJumpPos.scale).coerceIn(18f * d, 38f * d * baseScale)
        val turboR = (fireR * 0.84f * layout.btnTurboPos.scale).coerceIn(18f * d, 38f * d * baseScale)
        val pillW = (minDim * 0.165f * baseScale).coerceIn(48f * d, 88f * d * baseScale)
        val pillH = pillW * 0.42f

        val dpadC = clampInRect(Offset(mirrorX(w * layout.dpadPos.xFraction), h * layout.dpadPos.yFraction), dpadR, dpadR, fullSafe)
        val rightStickC = clampInRect(Offset(mirrorX(w * layout.rightStickPos.xFraction), h * layout.rightStickPos.yFraction), rightStickR, rightStickR, fullSafe)
        val (btnFire1, btnFire2) = if (profile.separateFireButtons) {
            clampInRect(Offset(mirrorX(w * layout.btnFire1Pos.xFraction), h * layout.btnFire1Pos.yFraction), f1R, f1R, fullSafe) to
                clampInRect(Offset(mirrorX(w * layout.btnFire2Pos.xFraction), h * layout.btnFire2Pos.yFraction), f2R, f2R, fullSafe)
        } else {
            val fireBaseX = mirrorX(w * layout.fireClusterPos.xFraction)
            val fireBaseY = h * layout.fireClusterPos.yFraction
            val halfDist = fireR * 1.12f * (profile.fireSpacingPercent.coerceIn(100, 180) / 100f)
            val fdx = halfDist * 0.86f * (if (useLeftHanded) -1f else 1f)
            val fdy = halfDist * 0.51f
            clampInRect(Offset(fireBaseX + fdx, fireBaseY - fdy), fireR, fireR, fullSafe) to
                clampInRect(Offset(fireBaseX - fdx, fireBaseY + fdy), fireR, fireR, fullSafe)
        }

        val floatZone = if (useLeftHanded) {
            Rect(w * 0.5f, safeT, w - safeR, h - safeB)
        } else {
            Rect(safeL, safeT, w * 0.5f, h - safeB)
        }

        return ResolvedControlRects(
            dpadCenter = dpadC,
            dpadRadius = dpadR,
            rightStickCenter = rightStickC,
            rightStickRadius = rightStickR,
            btnFire1Center = btnFire1,
            btnFire1Radius = f1R,
            btnFire2Center = btnFire2,
            btnFire2Radius = f2R,
            btnJumpCenter = clampInRect(Offset(mirrorX(w * layout.btnJumpPos.xFraction), h * layout.btnJumpPos.yFraction), jumpR, jumpR, fullSafe),
            btnJumpRadius = jumpR,
            btnTurboCenter = clampInRect(Offset(mirrorX(w * layout.btnTurboPos.xFraction), h * layout.btnTurboPos.yFraction), turboR, turboR, fullSafe),
            btnTurboRadius = turboR,
            spaceCenter = clampInRect(Offset(mirrorX(w * layout.spacePos.xFraction), h * layout.spacePos.yFraction), pillW * 0.5f, pillH * 0.5f, fullSafe),
            spaceW = pillW,
            spaceH = pillH,
            enterCenter = clampInRect(Offset(mirrorX(w * layout.enterPos.xFraction), h * layout.enterPos.yFraction), pillW * 0.5f, pillH * 0.5f, fullSafe),
            enterW = pillW,
            enterH = pillH,
            kbdCenter = clampInRect(Offset(mirrorX(w * layout.keyboardTogglePos.xFraction), h * layout.keyboardTogglePos.yFraction), pillW * 0.5f, pillH * 0.5f, fullSafe),
            kbdW = pillW,
            kbdH = pillH,
            tapeCenter = clampInRect(Offset(mirrorX(w * layout.tapeQuickPos.xFraction), h * layout.tapeQuickPos.yFraction), pillW * 0.5f, pillH * 0.5f, fullSafe),
            tapeW = pillW,
            tapeH = pillH,
            floatingStickZone = floatZone,
        )
    }
}
