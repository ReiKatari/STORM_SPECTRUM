package com.stormspectrum.emulator.ui.emulator.overlay

import com.stormspectrum.emulator.model.CustomControlPos
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.OverlayLayoutPreset
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin geometry helpers for STORM SPECTRUM touch overlays and custom Magic widgets.
 * Usable directly from both Compose runtime and JVM unit tests.
 */
object OverlayLayoutGeometry {

    data class GeoRect(
        val id: String,
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
    ) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top

        fun overlaps(other: GeoRect, tolerancePx: Float = 0f): Boolean {
            return left < other.right - tolerancePx &&
                right > other.left + tolerancePx &&
                top < other.bottom - tolerancePx &&
                bottom > other.top + tolerancePx
        }
    }

    fun computeDefaultViewportRect(
        screenW: Float,
        screenH: Float,
        srcAspect: Float = 4f / 3f,
        isStudioBezel: Boolean = false,
    ): GeoRect {
        val isLandscape = screenW > screenH
        val availW = screenW * if (isStudioBezel) {
            if (isLandscape) 0.56f else 0.94f
        } else {
            if (isLandscape) 0.56f else 0.92f
        }
        val availH = screenH * if (isStudioBezel) {
            if (isLandscape) 0.94f else 0.40f
        } else {
            if (isLandscape) 0.90f else 0.39f
        }
        val targetW: Float
        val targetH: Float
        if (availW / availH > srcAspect) {
            targetH = availH
            targetW = targetH * srcAspect
        } else {
            targetW = availW
            targetH = targetW / srcAspect
        }
        val left = (screenW - targetW) / 2f
        val top = if (isLandscape) {
            (screenH - targetH) / 2f
        } else {
            (screenH * 0.092f).coerceAtLeast(32f).coerceAtMost((screenH * 0.495f - targetH).coerceAtLeast(24f))
        }
        return GeoRect("viewport", left, top, left + targetW, top + targetH)
    }

    fun computeControlBoxes(
        system: SpectrumSystem,
        profile: SystemOverlayProfile,
        screenW: Float,
        screenH: Float,
        safeLeftPx: Float = 0f,
        safeTopPx: Float = 0f,
        safeRightPx: Float = 0f,
        safeBottomPx: Float = 0f,
        includeAllOptionalControls: Boolean = false,
    ): List<GeoRect> {
        val w = screenW.coerceAtLeast(1f)
        val h = screenH.coerceAtLeast(1f)
        val isLandscape = w > h
        val layout = if (isLandscape) profile.landscapeControls else profile.portraitControls
        val preset = OverlayLayoutPreset.fromKey(profile.layoutPreset)
        val baseScale = profile.scalePercent.coerceIn(70, 145) / 100f
        val minDim = min(w, h)

        val dpadR = (minDim * 0.175f * baseScale * layout.dpadPos.scale).coerceIn(72f, 235f)
        val rightStickR = (minDim * 0.160f * baseScale * layout.rightStickPos.scale).coerceIn(66f, 220f)
        val fireR = (minDim * 0.092f * baseScale * layout.fireClusterPos.scale).coerceIn(44f, 128f)
        val f1R = if (profile.separateFireButtons) {
            (minDim * 0.092f * baseScale * layout.btnFire1Pos.scale).coerceIn(44f, 128f)
        } else {
            fireR
        }
        val f2R = if (profile.separateFireButtons) {
            (minDim * 0.092f * baseScale * layout.btnFire2Pos.scale).coerceIn(44f, 128f)
        } else {
            fireR
        }
        val basePillW = (minDim * 0.165f * baseScale).coerceIn(96f, 200f)
        val spaceW = (basePillW * layout.spacePos.scale.coerceIn(0.70f, 1.40f)).coerceIn(72f, 270f)
        val spaceH = spaceW * 0.40f
        val enterW = (basePillW * layout.enterPos.scale.coerceIn(0.70f, 1.40f)).coerceIn(72f, 270f)
        val enterH = enterW * 0.40f
        val baseShW = (minDim * 0.240f * baseScale).coerceIn(128f, 285f)
        val kbdW = (baseShW * layout.keyboardTogglePos.scale.coerceIn(0.70f, 1.40f)).coerceIn(92f, 360f)
        val kbdH = kbdW * 0.40f
        val tapeW = (baseShW * layout.tapeQuickPos.scale.coerceIn(0.70f, 1.40f)).coerceIn(92f, 360f)
        val tapeH = tapeW * 0.40f
        val jumpR = (fireR * 0.84f * layout.btnJumpPos.scale).coerceIn(38f, 108f)
        val turboR = (fireR * 0.84f * layout.btnTurboPos.scale).coerceIn(38f, 108f)
        val qBaseR = (minDim * 0.052f * baseScale).coerceIn(34f, 66f)
        fun qScaledR(pos: CustomControlPos): Float =
            (qBaseR * pos.scale.coerceIn(0.70f, 1.40f)).coerceIn(24f, 92f)

        val menuR = qScaledR(layout.menuBtnPos)
        val rewindR = qScaledR(layout.rewindBtnPos)
        val ffR = qScaledR(layout.fastForwardBtnPos)
        val qSaveR = qScaledR(layout.quickSaveBtnPos)
        val qLoadR = qScaledR(layout.quickLoadBtnPos)
        val shotR = qScaledR(layout.screenshotBtnPos)

        fun clampPt(x: Float, y: Float, halfW: Float, halfH: Float, pad: Float): Pair<Float, Float> {
            val minX = safeLeftPx + halfW + pad
            val maxX = (w - safeRightPx - halfW - pad).coerceAtLeast(minX)
            val minY = safeTopPx + halfH + pad
            val maxY = (h - safeBottomPx - halfH - pad).coerceAtLeast(minY)
            return x.coerceIn(minX, maxX) to y.coerceIn(minY, maxY)
        }

        val dpadRaw = when (preset) {
            OverlayLayoutPreset.CUSTOM, OverlayLayoutPreset.CLASSIC_ARCADE -> w * layout.dpadPos.xFraction to h * layout.dpadPos.yFraction
            OverlayLayoutPreset.WIDE_GRIP -> w * (if (isLandscape) 0.095f else 0.170f) to h * (if (isLandscape) 0.605f else 0.720f)
            OverlayLayoutPreset.COMPACT_MINIMAL -> w * (if (isLandscape) 0.105f else 0.185f) to h * (if (isLandscape) 0.635f else 0.740f)
            OverlayLayoutPreset.FLOATING_GLASS -> w * (if (isLandscape) 0.110f else 0.190f) to h * (if (isLandscape) 0.610f else 0.725f)
        }
        val fireRaw = when (preset) {
            OverlayLayoutPreset.CUSTOM, OverlayLayoutPreset.CLASSIC_ARCADE -> w * layout.fireClusterPos.xFraction to h * layout.fireClusterPos.yFraction
            OverlayLayoutPreset.WIDE_GRIP -> w * (if (isLandscape) 0.905f else 0.830f) to h * (if (isLandscape) 0.605f else 0.720f)
            OverlayLayoutPreset.COMPACT_MINIMAL -> w * (if (isLandscape) 0.895f else 0.815f) to h * (if (isLandscape) 0.635f else 0.740f)
            OverlayLayoutPreset.FLOATING_GLASS -> w * (if (isLandscape) 0.890f else 0.810f) to h * (if (isLandscape) 0.610f else 0.725f)
        }
        val spaceRaw = when (preset) {
            OverlayLayoutPreset.CUSTOM, OverlayLayoutPreset.CLASSIC_ARCADE -> w * layout.spacePos.xFraction to h * layout.spacePos.yFraction
            OverlayLayoutPreset.WIDE_GRIP -> w * (if (isLandscape) 0.095f else 0.220f) to h * (if (isLandscape) 0.905f else 0.935f)
            OverlayLayoutPreset.COMPACT_MINIMAL -> w * (if (isLandscape) 0.105f else 0.240f) to h * (if (isLandscape) 0.915f else 0.935f)
            OverlayLayoutPreset.FLOATING_GLASS -> w * (if (isLandscape) 0.110f else 0.230f) to h * (if (isLandscape) 0.900f else 0.935f)
        }
        val enterRaw = when (preset) {
            OverlayLayoutPreset.CUSTOM, OverlayLayoutPreset.CLASSIC_ARCADE -> w * layout.enterPos.xFraction to h * layout.enterPos.yFraction
            OverlayLayoutPreset.WIDE_GRIP -> w * (if (isLandscape) 0.905f else 0.780f) to h * (if (isLandscape) 0.905f else 0.935f)
            OverlayLayoutPreset.COMPACT_MINIMAL -> w * (if (isLandscape) 0.895f else 0.760f) to h * (if (isLandscape) 0.915f else 0.935f)
            OverlayLayoutPreset.FLOATING_GLASS -> w * (if (isLandscape) 0.890f else 0.770f) to h * (if (isLandscape) 0.900f else 0.935f)
        }
        val kbdRaw = when (preset) {
            OverlayLayoutPreset.CUSTOM, OverlayLayoutPreset.CLASSIC_ARCADE -> w * layout.keyboardTogglePos.xFraction to h * layout.keyboardTogglePos.yFraction
            OverlayLayoutPreset.WIDE_GRIP -> w * (if (isLandscape) 0.095f else 0.170f) to h * (if (isLandscape) 0.305f else 0.515f)
            OverlayLayoutPreset.COMPACT_MINIMAL -> w * (if (isLandscape) 0.105f else 0.185f) to h * (if (isLandscape) 0.335f else 0.525f)
            OverlayLayoutPreset.FLOATING_GLASS -> w * (if (isLandscape) 0.110f else 0.190f) to h * (if (isLandscape) 0.310f else 0.520f)
        }
        val tapeRaw = when (preset) {
            OverlayLayoutPreset.CUSTOM, OverlayLayoutPreset.CLASSIC_ARCADE -> w * layout.tapeQuickPos.xFraction to h * layout.tapeQuickPos.yFraction
            OverlayLayoutPreset.WIDE_GRIP -> w * (if (isLandscape) 0.905f else 0.830f) to h * (if (isLandscape) 0.285f else 0.515f)
            OverlayLayoutPreset.COMPACT_MINIMAL -> w * (if (isLandscape) 0.895f else 0.815f) to h * (if (isLandscape) 0.315f else 0.525f)
            OverlayLayoutPreset.FLOATING_GLASS -> w * (if (isLandscape) 0.890f else 0.810f) to h * (if (isLandscape) 0.295f else 0.520f)
        }

        val out = ArrayList<GeoRect>(18)
        fun addCircle(id: String, cx: Float, cy: Float, r: Float) {
            out.add(GeoRect(id, cx - r, cy - r, cx + r, cy + r))
        }
        fun addBox(id: String, cx: Float, cy: Float, bw: Float, bh: Float) {
            out.add(GeoRect(id, cx - bw * 0.5f, cy - bh * 0.5f, cx + bw * 0.5f, cy + bh * 0.5f))
        }

        if (profile.showDpad || includeAllOptionalControls) {
            val (cx, cy) = clampPt(dpadRaw.first, dpadRaw.second, dpadR, dpadR, 8f)
            addCircle("dpad", cx, cy, dpadR)
        }
        if (profile.showRightStick || includeAllOptionalControls) {
            val (cx, cy) = clampPt(w * layout.rightStickPos.xFraction, h * layout.rightStickPos.yFraction, rightStickR, rightStickR, 8f)
            addCircle("right_stick", cx, cy, rightStickR)
        }
        val (f1c, f2c) = if (profile.separateFireButtons) {
            clampPt(w * layout.btnFire1Pos.xFraction, h * layout.btnFire1Pos.yFraction, f1R, f1R, 8f) to
                clampPt(w * layout.btnFire2Pos.xFraction, h * layout.btnFire2Pos.yFraction, f2R, f2R, 8f)
        } else {
            val spacingFactor = profile.fireSpacingPercent.coerceIn(100, 180) / 100f
            val halfDist = fireR * 1.12f * spacingFactor
            val dx = halfDist * 0.86f
            val dy = halfDist * 0.51f
            val minBaseX = safeLeftPx + fireR + dx + 10f
            val maxBaseX = (w - safeRightPx - fireR - dx - 10f).coerceAtLeast(minBaseX)
            val clampedBaseX = fireRaw.first.coerceIn(minBaseX, maxBaseX)
            clampPt(clampedBaseX + dx, fireRaw.second - dy, fireR, fireR, 8f) to
                clampPt(clampedBaseX - dx, fireRaw.second + dy, fireR, fireR, 8f)
        }
        if (profile.showFire1Btn || includeAllOptionalControls) addCircle("fire1", f1c.first, f1c.second, f1R)
        if (profile.showFire2Btn || includeAllOptionalControls) addCircle("fire2", f2c.first, f2c.second, f2R)
        if (profile.showJumpBtn || includeAllOptionalControls) {
            val (cx, cy) = clampPt(w * layout.btnJumpPos.xFraction, h * layout.btnJumpPos.yFraction, jumpR, jumpR, 8f)
            addCircle("jump", cx, cy, jumpR)
        }
        if (profile.showTurboBtn || includeAllOptionalControls) {
            val (cx, cy) = clampPt(w * layout.btnTurboPos.xFraction, h * layout.btnTurboPos.yFraction, turboR, turboR, 8f)
            addCircle("turbo", cx, cy, turboR)
        }
        if (profile.showSpaceBtn || includeAllOptionalControls) {
            val (cx, cy) = clampPt(spaceRaw.first, spaceRaw.second, spaceW * 0.55f, spaceH, 6f)
            addBox("space", cx, cy, spaceW, spaceH)
        }
        if (profile.showEnterBtn || includeAllOptionalControls) {
            val (cx, cy) = clampPt(enterRaw.first, enterRaw.second, enterW * 0.55f, enterH, 6f)
            addBox("enter", cx, cy, enterW, enterH)
        }
        if (profile.showKeyboardBtn || includeAllOptionalControls) {
            val (cx, cy) = clampPt(kbdRaw.first, kbdRaw.second, kbdW * 0.50f, kbdH * 0.50f, 8f)
            addBox("keyboard", cx, cy, kbdW, kbdH)
        }
        if ((profile.showTapeBtn && system.hasTapeDeck) || includeAllOptionalControls) {
            val (cx, cy) = clampPt(tapeRaw.first, tapeRaw.second, tapeW * 0.50f, tapeH * 0.50f, 8f)
            addBox("tape", cx, cy, tapeW, tapeH)
        }
        if (profile.showQuickStrip || includeAllOptionalControls) {
            if (profile.showMenuBtn || includeAllOptionalControls) {
                val (cx, cy) = clampPt(w * layout.menuBtnPos.xFraction, h * layout.menuBtnPos.yFraction, menuR, menuR, 6f)
                addCircle("menu", cx, cy, menuR)
            }
            if (profile.showRewindBtn || includeAllOptionalControls) {
                val (cx, cy) = clampPt(w * layout.rewindBtnPos.xFraction, h * layout.rewindBtnPos.yFraction, rewindR, rewindR, 6f)
                addCircle("rewind", cx, cy, rewindR)
            }
            if (profile.showFastForwardBtn || includeAllOptionalControls) {
                val (cx, cy) = clampPt(w * layout.fastForwardBtnPos.xFraction, h * layout.fastForwardBtnPos.yFraction, ffR, ffR, 6f)
                addCircle("fast_forward", cx, cy, ffR)
            }
            if (profile.showQuickSaveBtn || includeAllOptionalControls) {
                val (cx, cy) = clampPt(w * layout.quickSaveBtnPos.xFraction, h * layout.quickSaveBtnPos.yFraction, qSaveR, qSaveR, 6f)
                addCircle("quick_save", cx, cy, qSaveR)
            }
            if (profile.showQuickLoadBtn || includeAllOptionalControls) {
                val (cx, cy) = clampPt(w * layout.quickLoadBtnPos.xFraction, h * layout.quickLoadBtnPos.yFraction, qLoadR, qLoadR, 6f)
                addCircle("quick_load", cx, cy, qLoadR)
            }
            if (profile.showScreenshotBtn || includeAllOptionalControls) {
                val (cx, cy) = clampPt(w * layout.screenshotBtnPos.xFraction, h * layout.screenshotBtnPos.yFraction, shotR, shotR, 6f)
                addCircle("screenshot", cx, cy, shotR)
            }
        }
        return out
    }

    fun findOverlaps(boxes: List<GeoRect>, tolerancePx: Float = 0.5f): List<Pair<GeoRect, GeoRect>> {
        val pairs = ArrayList<Pair<GeoRect, GeoRect>>()
        for (i in boxes.indices) {
            for (j in (i + 1) until boxes.size) {
                if (boxes[i].overlaps(boxes[j], tolerancePx)) {
                    pairs.add(boxes[i] to boxes[j])
                }
            }
        }
        return pairs
    }

    fun findOutOfBounds(boxes: List<GeoRect>, screenW: Float, screenH: Float, marginPx: Float = 0f): List<GeoRect> =
        boxes.filter { it.left < -marginPx || it.top < -marginPx || it.right > screenW + marginPx || it.bottom > screenH + marginPx }

    fun findFreeWidgetSpot(
        system: SpectrumSystem,
        profile: SystemOverlayProfile,
        existing: List<MagicButtonWidget>,
        isLandscape: Boolean,
        newWidgetScale: Float = 1.0f,
        screenW: Float = if (isLandscape) 2400f else 1080f,
        screenH: Float = if (isLandscape) 1080f else 2400f,
        viewport: GeoRect? = computeDefaultViewportRect(screenW, screenH),
    ): Pair<Float, Float> {
        val minDim = min(screenW, screenH)
        val baseScale = profile.scalePercent.coerceIn(70, 145) / 100f
        val widgetR = (minDim * 0.062f * baseScale * newWidgetScale.coerceIn(0.6f, 1.5f)).coerceIn(28f, 84f)
        val pad = 8f

        val occupied = ArrayList<GeoRect>(24 + existing.size)
        occupied.addAll(computeControlBoxes(system, profile, screenW, screenH))
        viewport?.let { occupied.add(it) }
        // Reserve top quick-bar safety corridor so added Magic buttons never sit over top action row
        occupied.add(GeoRect("top_bar_safe", 0f, 0f, screenW, if (isLandscape) screenH * 0.14f else screenH * 0.11f))

        existing.forEach { w ->
            val wx = screenW * (if (isLandscape) w.landscapeX else w.portraitX)
            val wy = screenH * (if (isLandscape) w.landscapeY else w.portraitY)
            val wr = (minDim * 0.062f * baseScale * (w.sizeDp / 58f).coerceIn(0.6f, 1.5f)).coerceIn(28f, 84f)
            occupied.add(GeoRect("magic_${w.id}", wx - wr, wy - wr, wx + wr, wy + wr))
        }

        val candidatesX = if (isLandscape) {
            floatArrayOf(0.21f, 0.79f, 0.17f, 0.83f, 0.14f, 0.86f, 0.06f, 0.94f, 0.50f, 0.35f, 0.65f)
        } else {
            floatArrayOf(0.50f, 0.36f, 0.64f, 0.16f, 0.84f, 0.50f, 0.38f, 0.62f, 0.25f, 0.75f, 0.44f, 0.56f)
        }
        val candidatesY = if (isLandscape) {
            floatArrayOf(0.22f, 0.45f, 0.72f, 0.88f, 0.32f, 0.58f, 0.18f)
        } else {
            floatArrayOf(0.64f, 0.52f, 0.76f, 0.86f, 0.46f, 0.93f)
        }

        fun fitsCleanly(xf: Float, yf: Float, margin: Float): Boolean {
            val cx = screenW * xf
            val cy = screenH * yf
            val r = widgetR + margin
            val box = GeoRect("candidate", cx - r, cy - r, cx + r, cy + r)
            if (box.left < 2f || box.top < 2f || box.right > screenW - 2f || box.bottom > screenH - 2f) return false
            return occupied.none { it.overlaps(box, 0f) }
        }

        for (y in candidatesY) {
            for (x in candidatesX) {
                if (fitsCleanly(x, y, pad)) return x to y
            }
        }
        // Dense grid fallback if curated slots are full
        val startY = if (isLandscape) 15 else 44
        for (m in floatArrayOf(2f, 0f)) {
            for (yi in startY..94 step 2) {
                val y = yi / 100f
                for (xi in 4..96 step 2) {
                    val x = xi / 100f
                    if (fitsCleanly(x, y, m)) return x to y
                }
            }
        }
        return (if (isLandscape) 0.21f else 0.50f) to (if (isLandscape) 0.45f else 0.64f)
    }
}
