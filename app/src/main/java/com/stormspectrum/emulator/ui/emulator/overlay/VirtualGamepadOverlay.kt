package com.stormspectrum.emulator.ui.emulator.overlay

import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import com.stormspectrum.emulator.model.OrientationControlsLayout
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import ru.stormgames.spectrum.NativeCore
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class HitTarget {
    NONE,
    DPAD,
    FIRE1,
    FIRE2,
    ENTER,
    SPACE,
    KEYBOARD_TOGGLE,
    TAPE_QUICK,
    MENU,
    REWIND,
    FAST_FORWARD,
    QUICK_SAVE,
    QUICK_LOAD,
}

private data class ControlRects(
    val dpadCenter: Offset,
    val dpadRadius: Float,
    val fire1Center: Offset,
    val fire2Center: Offset,
    val fireRadius: Float,
    val enterCenter: Offset,
    val spaceCenter: Offset,
    val pillW: Float,
    val pillH: Float,
    val kbdToggleCenter: Offset,
    val tapeQuickCenter: Offset,
    val auxW: Float,
    val auxH: Float,
    val menuCenter: Offset,
    val rewindCenter: Offset,
    val ffCenter: Offset,
    val qsCenter: Offset,
    val qlCenter: Offset,
    val quickRadius: Float,
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun VirtualGamepadOverlay(
    system: SpectrumSystem,
    profile: SystemOverlayProfile,
    fastForwardActive: Boolean,
    keyboardVisible: Boolean,
    onJoystickMaskChanged: (Int) -> Unit,
    onKeyEvent: (vkey: Int, pressed: Boolean) -> Unit,
    onToggleKeyboard: () -> Unit,
    onOpenTapeDeck: () -> Unit,
    onMenuClick: () -> Unit,
    onRewindClick: () -> Unit,
    onFastForwardToggle: () -> Unit,
    onQuickSaveClick: () -> Unit,
    onQuickLoadClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = remember(profile.buttonStyle) { ButtonThemeManager.resolve(profile.buttonStyle) }
    val alpha = (profile.opacityPercent.coerceIn(15, 100) / 100f)
    val baseScale = (profile.scalePercent.coerceIn(65, 145) / 100f)
    val view = LocalView.current
    val density = LocalDensity.current

    var activeJoyMask by remember { mutableIntStateOf(0) }
    var activeAuxKeys by remember { mutableIntStateOf(0) } // bit 0=ENTER, bit 1=SPACE
    var stickVector by remember { mutableStateOf(Offset.Zero) }
    val pointerTargets = remember { HashMap<Int, HitTarget>() }
    val pointerStickVecs = remember { HashMap<Int, Offset>() }

    BoxWithConstraints(modifier = modifier) {
        val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val isLandscape = wPx > hPx
        val layout: OrientationControlsLayout = if (isLandscape) profile.landscapeControls else profile.portraitControls

        val rects = remember(wPx, hPx, isLandscape, layout, baseScale, profile.separateFireButtons, profile.fireSpacingPercent) {
            val minDim = minOf(wPx, hPx)
            val dpadRadius = (minDim * 0.165f * baseScale * layout.dpadPos.scale).coerceIn(58f, 180f)
            val fireRadius = (minDim * 0.082f * baseScale * layout.fireClusterPos.scale).coerceIn(30f, 92f)
            val pillW = (minDim * 0.175f * baseScale).coerceIn(62f, 145f)
            val pillH = (pillW * 0.42f).coerceIn(28f, 56f)
            val auxW = (minDim * 0.155f * baseScale).coerceIn(54f, 128f)
            val auxH = (auxW * 0.46f).coerceIn(26f, 52f)
            val quickRadius = (minDim * 0.045f * baseScale).coerceIn(19f, 40f)

            val (f1Center, f2Center) = if (profile.separateFireButtons) {
                Offset(wPx * layout.btnFire1Pos.xFraction, hPx * layout.btnFire1Pos.yFraction) to
                    Offset(wPx * layout.btnFire2Pos.xFraction, hPx * layout.btnFire2Pos.yFraction)
            } else {
                val cluster = Offset(wPx * layout.fireClusterPos.xFraction, hPx * layout.fireClusterPos.yFraction)
                val spacingMul = (profile.fireSpacingPercent.coerceIn(100, 180) / 100f)
                val offX = fireRadius * 1.15f * spacingMul
                val offY = fireRadius * 0.62f * spacingMul
                Offset(cluster.x + offX, cluster.y - offY) to Offset(cluster.x - offX, cluster.y + offY)
            }

            ControlRects(
                dpadCenter = Offset(wPx * layout.dpadPos.xFraction, hPx * layout.dpadPos.yFraction),
                dpadRadius = dpadRadius,
                fire1Center = f1Center,
                fire2Center = f2Center,
                fireRadius = fireRadius,
                enterCenter = Offset(wPx * layout.enterPos.xFraction, hPx * layout.enterPos.yFraction),
                spaceCenter = Offset(wPx * layout.spacePos.xFraction, hPx * layout.spacePos.yFraction),
                pillW = pillW,
                pillH = pillH,
                kbdToggleCenter = Offset(wPx * layout.keyboardTogglePos.xFraction, hPx * layout.keyboardTogglePos.yFraction),
                tapeQuickCenter = Offset(wPx * layout.tapeQuickPos.xFraction, hPx * layout.tapeQuickPos.yFraction),
                auxW = auxW,
                auxH = auxH,
                menuCenter = Offset(wPx * layout.menuBtnPos.xFraction, hPx * layout.menuBtnPos.yFraction),
                rewindCenter = Offset(wPx * layout.rewindBtnPos.xFraction, hPx * layout.rewindBtnPos.yFraction),
                ffCenter = Offset(wPx * layout.fastForwardBtnPos.xFraction, hPx * layout.fastForwardBtnPos.yFraction),
                qsCenter = Offset(wPx * layout.quickSaveBtnPos.xFraction, hPx * layout.quickSaveBtnPos.yFraction),
                qlCenter = Offset(wPx * layout.quickLoadBtnPos.xFraction, hPx * layout.quickLoadBtnPos.yFraction),
                quickRadius = quickRadius,
            )
        }

        fun hitTest(pt: Offset): HitTarget {
            if (hypot(pt.x - rects.dpadCenter.x, pt.y - rects.dpadCenter.y) <= rects.dpadRadius * 1.25f) return HitTarget.DPAD
            if (hypot(pt.x - rects.fire1Center.x, pt.y - rects.fire1Center.y) <= rects.fireRadius * 1.22f) return HitTarget.FIRE1
            if (hypot(pt.x - rects.fire2Center.x, pt.y - rects.fire2Center.y) <= rects.fireRadius * 1.22f) return HitTarget.FIRE2
            if (kotlin.math.abs(pt.x - rects.enterCenter.x) <= rects.pillW * 0.62f && kotlin.math.abs(pt.y - rects.enterCenter.y) <= rects.pillH * 0.72f) return HitTarget.ENTER
            if (kotlin.math.abs(pt.x - rects.spaceCenter.x) <= rects.pillW * 0.62f && kotlin.math.abs(pt.y - rects.spaceCenter.y) <= rects.pillH * 0.72f) return HitTarget.SPACE
            if (profile.showKeyboardBtn && kotlin.math.abs(pt.x - rects.kbdToggleCenter.x) <= rects.auxW * 0.62f && kotlin.math.abs(pt.y - rects.kbdToggleCenter.y) <= rects.auxH * 0.72f) return HitTarget.KEYBOARD_TOGGLE
            if (profile.showTapeBtn && system.hasTapeDeck && kotlin.math.abs(pt.x - rects.tapeQuickCenter.x) <= rects.auxW * 0.62f && kotlin.math.abs(pt.y - rects.tapeQuickCenter.y) <= rects.auxH * 0.72f) return HitTarget.TAPE_QUICK
            if (profile.showQuickStrip) {
                if (profile.showMenuBtn && hypot(pt.x - rects.menuCenter.x, pt.y - rects.menuCenter.y) <= rects.quickRadius * 1.45f) return HitTarget.MENU
                if (profile.showRewindBtn && hypot(pt.x - rects.rewindCenter.x, pt.y - rects.rewindCenter.y) <= rects.quickRadius * 1.45f) return HitTarget.REWIND
                if (profile.showFastForwardBtn && hypot(pt.x - rects.ffCenter.x, pt.y - rects.ffCenter.y) <= rects.quickRadius * 1.45f) return HitTarget.FAST_FORWARD
                if (profile.showQuickSaveBtn && hypot(pt.x - rects.qsCenter.x, pt.y - rects.qsCenter.y) <= rects.quickRadius * 1.45f) return HitTarget.QUICK_SAVE
                if (profile.showQuickLoadBtn && hypot(pt.x - rects.qlCenter.x, pt.y - rects.qlCenter.y) <= rects.quickRadius * 1.45f) return HitTarget.QUICK_LOAD
            }
            return HitTarget.NONE
        }

        fun recomputeInputs(event: MotionEvent) {
            var nextJoy = 0
            var nextAux = 0
            var newStick = Offset.Zero

            for (i in 0 until event.pointerCount) {
                val pid = event.getPointerId(i)
                val target = pointerTargets[pid] ?: continue
                val pt = Offset(event.getX(i), event.getY(i))
                when (target) {
                    HitTarget.DPAD -> {
                        val dx = pt.x - rects.dpadCenter.x
                        val dy = pt.y - rects.dpadCenter.y
                        val dist = hypot(dx, dy)
                        if (dist > rects.dpadRadius * 0.18f) {
                            val clamped = (dist / rects.dpadRadius).coerceAtMost(1f)
                            val ang = atan2(dy, dx)
                            newStick = Offset(cos(ang) * clamped, sin(ang) * clamped)
                            val deg = Math.toDegrees(ang.toDouble())
                            if (deg in -67.5..67.5) nextJoy = nextJoy or NativeCore.JOY_RIGHT
                            if (deg >= 112.5 || deg <= -112.5) nextJoy = nextJoy or NativeCore.JOY_LEFT
                            if (deg in 22.5..157.5) nextJoy = nextJoy or NativeCore.JOY_DOWN
                            if (deg in -157.5..-22.5) nextJoy = nextJoy or NativeCore.JOY_UP
                        }
                    }
                    HitTarget.FIRE1 -> nextJoy = nextJoy or NativeCore.JOY_FIRE1
                    HitTarget.FIRE2 -> nextJoy = nextJoy or NativeCore.JOY_FIRE2
                    HitTarget.ENTER -> nextAux = nextAux or 1
                    HitTarget.SPACE -> nextAux = nextAux or 2
                    else -> Unit
                }
            }

            if (nextJoy != activeJoyMask) {
                activeJoyMask = nextJoy
                onJoystickMaskChanged(nextJoy)
            }
            if ((nextAux and 1) != (activeAuxKeys and 1)) {
                onKeyEvent(NativeCore.VKEY_ENTER, (nextAux and 1) != 0)
            }
            if ((nextAux and 2) != (activeAuxKeys and 2)) {
                onKeyEvent(NativeCore.VKEY_SPACE, (nextAux and 2) != 0)
            }
            activeAuxKeys = nextAux
            stickVector = newStick
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInteropFilter { event ->
                    val action = event.actionMasked
                    val idx = event.actionIndex
                    when (action) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                            val pid = event.getPointerId(idx)
                            val pt = Offset(event.getX(idx), event.getY(idx))
                            val target = hitTest(pt)
                            if (target == HitTarget.NONE) {
                                return@pointerInteropFilter false
                            }
                            pointerTargets[pid] = target
                            if (profile.hapticsEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                            when (target) {
                                HitTarget.KEYBOARD_TOGGLE -> onToggleKeyboard()
                                HitTarget.TAPE_QUICK -> onOpenTapeDeck()
                                HitTarget.MENU -> onMenuClick()
                                HitTarget.REWIND -> onRewindClick()
                                HitTarget.FAST_FORWARD -> onFastForwardToggle()
                                HitTarget.QUICK_SAVE -> onQuickSaveClick()
                                HitTarget.QUICK_LOAD -> onQuickLoadClick()
                                else -> recomputeInputs(event)
                            }
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (pointerTargets.isEmpty()) return@pointerInteropFilter false
                            recomputeInputs(event)
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                            val pid = event.getPointerId(idx)
                            val had = pointerTargets.remove(pid) != null
                            pointerStickVecs.remove(pid)
                            if (had) {
                                val remaining = MotionEvent.obtain(event)
                                pointerTargets.keys.toList()
                                // Recompute excluding lifted pointer
                                var nextJoy = 0
                                var nextAux = 0
                                var newStick = Offset.Zero
                                for (i in 0 until event.pointerCount) {
                                    if (i == idx) continue
                                    val opid = event.getPointerId(i)
                                    val t = pointerTargets[opid] ?: continue
                                    val pt = Offset(event.getX(i), event.getY(i))
                                    when (t) {
                                        HitTarget.DPAD -> {
                                            val dx = pt.x - rects.dpadCenter.x
                                            val dy = pt.y - rects.dpadCenter.y
                                            val dist = hypot(dx, dy)
                                            if (dist > rects.dpadRadius * 0.18f) {
                                                val ang = atan2(dy, dx)
                                                val clamped = (dist / rects.dpadRadius).coerceAtMost(1f)
                                                newStick = Offset(cos(ang) * clamped, sin(ang) * clamped)
                                                val deg = Math.toDegrees(ang.toDouble())
                                                if (deg in -67.5..67.5) nextJoy = nextJoy or NativeCore.JOY_RIGHT
                                                if (deg >= 112.5 || deg <= -112.5) nextJoy = nextJoy or NativeCore.JOY_LEFT
                                                if (deg in 22.5..157.5) nextJoy = nextJoy or NativeCore.JOY_DOWN
                                                if (deg in -157.5..-22.5) nextJoy = nextJoy or NativeCore.JOY_UP
                                            }
                                        }
                                        HitTarget.FIRE1 -> nextJoy = nextJoy or NativeCore.JOY_FIRE1
                                        HitTarget.FIRE2 -> nextJoy = nextJoy or NativeCore.JOY_FIRE2
                                        HitTarget.ENTER -> nextAux = nextAux or 1
                                        HitTarget.SPACE -> nextAux = nextAux or 2
                                        else -> Unit
                                    }
                                }
                                remaining.recycle()
                                if (nextJoy != activeJoyMask) {
                                    activeJoyMask = nextJoy
                                    onJoystickMaskChanged(nextJoy)
                                }
                                if ((nextAux and 1) != (activeAuxKeys and 1)) {
                                    onKeyEvent(NativeCore.VKEY_ENTER, (nextAux and 1) != 0)
                                }
                                if ((nextAux and 2) != (activeAuxKeys and 2)) {
                                    onKeyEvent(NativeCore.VKEY_SPACE, (nextAux and 2) != 0)
                                }
                                activeAuxKeys = nextAux
                                stickVector = newStick
                            }
                            had
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            pointerTargets.clear()
                            pointerStickVecs.clear()
                            if (activeJoyMask != 0) {
                                activeJoyMask = 0
                                onJoystickMaskChanged(0)
                            }
                            if ((activeAuxKeys and 1) != 0) onKeyEvent(NativeCore.VKEY_ENTER, false)
                            if ((activeAuxKeys and 2) != 0) onKeyEvent(NativeCore.VKEY_SPACE, false)
                            activeAuxKeys = 0
                            stickVector = Offset.Zero
                            true
                        }
                        else -> false
                    }
                },
        ) {
            // 1. D-Pad or Analog Stick
            if (profile.useAnalogStick) {
                drawCircle(
                    color = style.dpadBgBottom.copy(alpha = alpha * 0.72f),
                    radius = rects.dpadRadius,
                    center = rects.dpadCenter,
                )
                drawCircle(
                    color = style.dpadBorder.copy(alpha = alpha),
                    radius = rects.dpadRadius,
                    center = rects.dpadCenter,
                    style = Stroke(width = 2.5f),
                )
                val knobCenter = Offset(
                    rects.dpadCenter.x + stickVector.x * rects.dpadRadius * 0.45f,
                    rects.dpadCenter.y + stickVector.y * rects.dpadRadius * 0.45f,
                )
                drawCircle(
                    brush = Brush.verticalGradient(listOf(style.dpadBgTop.copy(alpha = alpha), style.dpadBgBottom.copy(alpha = alpha))),
                    radius = rects.dpadRadius * 0.46f,
                    center = knobCenter,
                )
                drawCircle(
                    color = style.glow.copy(alpha = alpha),
                    radius = rects.dpadRadius * 0.46f,
                    center = knobCenter,
                    style = Stroke(width = 2f),
                )
            } else {
                drawDpadCross(rects.dpadCenter, rects.dpadRadius, activeJoyMask, style, alpha)
            }

            // 2. Fire 1 & Fire 2 Buttons
            drawActionCircle(
                center = rects.fire1Center,
                radius = rects.fireRadius,
                pressed = (activeJoyMask and NativeCore.JOY_FIRE1) != 0,
                topColor = style.fire1Top,
                bottomColor = style.fire1Bottom,
                borderColor = style.glow,
                label = "F1",
                labelColor = style.labelColor,
                alpha = alpha,
            )
            drawActionCircle(
                center = rects.fire2Center,
                radius = rects.fireRadius * 0.90f,
                pressed = (activeJoyMask and NativeCore.JOY_FIRE2) != 0,
                topColor = style.fire2Top,
                bottomColor = style.fire2Bottom,
                borderColor = style.glow,
                label = "F2",
                labelColor = style.labelColor,
                alpha = alpha,
            )

            // 3. Space & Enter Pills
            drawPillButton(
                center = rects.spaceCenter,
                w = rects.pillW,
                h = rects.pillH,
                pressed = (activeAuxKeys and 2) != 0,
                bgColor = style.pillBg,
                borderColor = style.dpadBorder,
                label = "SPACE",
                labelColor = style.labelColor,
                alpha = alpha,
            )
            drawPillButton(
                center = rects.enterCenter,
                w = rects.pillW,
                h = rects.pillH,
                pressed = (activeAuxKeys and 1) != 0,
                bgColor = style.pillBg,
                borderColor = style.dpadBorder,
                label = "ENTER",
                labelColor = style.labelColor,
                alpha = alpha,
            )

            // 4. Keyboard Toggle & Tape Quick
            if (profile.showKeyboardBtn) {
                drawPillButton(
                    center = rects.kbdToggleCenter,
                    w = rects.auxW,
                    h = rects.auxH,
                    pressed = keyboardVisible,
                    bgColor = if (keyboardVisible) style.fire1Top else style.auxTop,
                    borderColor = style.glow,
                    label = "KBD",
                    labelColor = style.labelColor,
                    alpha = alpha,
                )
            }
            if (profile.showTapeBtn && system.hasTapeDeck) {
                drawPillButton(
                    center = rects.tapeQuickCenter,
                    w = rects.auxW,
                    h = rects.auxH,
                    pressed = false,
                    bgColor = style.auxTop,
                    borderColor = style.dpadBorder,
                    label = "TAPE",
                    labelColor = style.labelColor,
                    alpha = alpha,
                )
            }

            // 5. Top Quick Action Strip
            if (profile.showQuickStrip) {
                if (profile.showRewindBtn) drawQuickBadge(rects.rewindCenter, rects.quickRadius, "RW", false, style, alpha)
                if (profile.showFastForwardBtn) drawQuickBadge(rects.ffCenter, rects.quickRadius, "FF", fastForwardActive, style, alpha)
                if (profile.showMenuBtn) drawQuickBadge(rects.menuCenter, rects.quickRadius, "MENU", false, style, alpha)
                if (profile.showQuickSaveBtn) drawQuickBadge(rects.qsCenter, rects.quickRadius, "QS", false, style, alpha)
                if (profile.showQuickLoadBtn) drawQuickBadge(rects.qlCenter, rects.quickRadius, "QL", false, style, alpha)
            }
        }
    }
}

private fun DrawScope.drawDpadCross(
    center: Offset,
    radius: Float,
    mask: Int,
    style: SpectrumButtonStyle,
    alpha: Float,
) {
    val armW = radius * 0.62f
    val halfArm = armW * 0.5f
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(style.dpadBgTop.copy(alpha = alpha), style.dpadBgBottom.copy(alpha = alpha))),
        topLeft = Offset(center.x - radius, center.y - halfArm),
        size = Size(radius * 2f, armW),
        cornerRadius = CornerRadius(12f, 12f),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(style.dpadBgTop.copy(alpha = alpha), style.dpadBgBottom.copy(alpha = alpha))),
        topLeft = Offset(center.x - halfArm, center.y - radius),
        size = Size(armW, radius * 2f),
        cornerRadius = CornerRadius(12f, 12f),
    )
    drawRoundRect(
        color = style.dpadBorder.copy(alpha = alpha * 0.85f),
        topLeft = Offset(center.x - radius, center.y - halfArm),
        size = Size(radius * 2f, armW),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 1.8f),
    )
    drawRoundRect(
        color = style.dpadBorder.copy(alpha = alpha * 0.85f),
        topLeft = Offset(center.x - halfArm, center.y - radius),
        size = Size(armW, radius * 2f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 1.8f),
    )
    if ((mask and NativeCore.JOY_UP) != 0) drawCircle(style.glow.copy(alpha = alpha * 0.7f), radius * 0.22f, Offset(center.x, center.y - radius * 0.6f))
    if ((mask and NativeCore.JOY_DOWN) != 0) drawCircle(style.glow.copy(alpha = alpha * 0.7f), radius * 0.22f, Offset(center.x, center.y + radius * 0.6f))
    if ((mask and NativeCore.JOY_LEFT) != 0) drawCircle(style.glow.copy(alpha = alpha * 0.7f), radius * 0.22f, Offset(center.x - radius * 0.6f, center.y))
    if ((mask and NativeCore.JOY_RIGHT) != 0) drawCircle(style.glow.copy(alpha = alpha * 0.7f), radius * 0.22f, Offset(center.x + radius * 0.6f, center.y))
    drawCircle(Color.Black.copy(alpha = alpha * 0.32f), radius * 0.22f, center)
}

private fun DrawScope.drawActionCircle(
    center: Offset,
    radius: Float,
    pressed: Boolean,
    topColor: Color,
    bottomColor: Color,
    borderColor: Color,
    label: String,
    labelColor: Color,
    alpha: Float,
) {
    val drawR = if (pressed) radius * 0.92f else radius
    drawCircle(
        brush = Brush.verticalGradient(listOf(topColor.copy(alpha = alpha), bottomColor.copy(alpha = alpha))),
        radius = drawR,
        center = center,
    )
    drawCircle(
        color = if (pressed) Color.White.copy(alpha = alpha) else borderColor.copy(alpha = alpha * 0.85f),
        radius = drawR,
        center = center,
        style = Stroke(width = if (pressed) 3f else 2f),
    )
    drawCenteredText(label, center, drawR * 0.55f, labelColor.copy(alpha = alpha))
}

private fun DrawScope.drawPillButton(
    center: Offset,
    w: Float,
    h: Float,
    pressed: Boolean,
    bgColor: Color,
    borderColor: Color,
    label: String,
    labelColor: Color,
    alpha: Float,
) {
    val topLeft = Offset(center.x - w / 2f, center.y - h / 2f)
    drawRoundRect(
        color = bgColor.copy(alpha = alpha * (if (pressed) 0.98f else 0.82f)),
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f, h / 2f),
    )
    drawRoundRect(
        color = if (pressed) Color.White.copy(alpha = alpha) else borderColor.copy(alpha = alpha * 0.8f),
        topLeft = topLeft,
        size = Size(w, h),
        cornerRadius = CornerRadius(h / 2f, h / 2f),
        style = Stroke(width = if (pressed) 2.5f else 1.6f),
    )
    drawCenteredText(label, center, h * 0.42f, labelColor.copy(alpha = alpha))
}

private fun DrawScope.drawQuickBadge(
    center: Offset,
    radius: Float,
    label: String,
    active: Boolean,
    style: SpectrumButtonStyle,
    alpha: Float,
) {
    drawCircle(
        color = (if (active) style.glow else style.pillBg).copy(alpha = alpha * 0.85f),
        radius = radius,
        center = center,
    )
    drawCircle(
        color = style.glow.copy(alpha = alpha * 0.85f),
        radius = radius,
        center = center,
        style = Stroke(width = 1.5f),
    )
    drawCenteredText(label, center, radius * 0.54f, style.labelColor.copy(alpha = alpha))
}

private fun DrawScope.drawCenteredText(
    text: String,
    center: Offset,
    textSizePx: Float,
    color: Color,
) {
    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        this.color = android.graphics.Color.argb(
            (color.alpha * 255).toInt(),
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt(),
        )
        textSize = textSizePx.coerceIn(14f, 44f)
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
        textAlign = android.graphics.Paint.Align.CENTER
    }
    val fm = paint.fontMetrics
    val baseline = center.y - (fm.ascent + fm.descent) / 2f
    drawContext.canvas.nativeCanvas.drawText(text, center.x, baseline, paint)
}
