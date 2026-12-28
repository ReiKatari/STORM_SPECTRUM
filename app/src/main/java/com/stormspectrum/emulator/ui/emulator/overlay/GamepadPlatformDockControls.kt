package com.stormspectrum.emulator.ui.emulator.overlay
import androidx.compose.material.IconButton

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ControlCamera
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stormspectrum.emulator.ui.common.stormTvFocusRing
import kotlinx.coroutines.withTimeoutOrNull

enum class DockHotkeyId {
    MENU,
    REWIND,
    FAST_FORWARD,
    QUICK_SAVE,
    QUICK_LOAD,
    SCREENSHOT,
    CONTROL_MODE,
    LEFT_HANDED,
}

internal data class DockHotkeySpec(
    val id: DockHotkeyId,
    val icon: ImageVector,
    val contentDesc: String,
    val accent: Color,
    val active: Boolean = false,
    val pulseGlow: Boolean = false,
    val isRewindHold: Boolean = false,
    val isFastForwardTrigger: Boolean = false,
    val onClick: () -> Unit = {},
)

/**
 * Gold-standard hotkey button with smooth dynamic 220ms toggle highlight,
 * pulsing glow halo when Fast-Forward or Rewind is active, zero residual highlight when OFF,
 * and unified 3-gesture support (Tap=Toggle, Hold>=260ms=Momentary, Double-Tap<=280ms=Radial Wheel).
 */
@Composable
internal fun StormDrawerIconButton(
    icon: ImageVector,
    contentDescription: String,
    sizeDp: Dp,
    shape: Shape,
    accentColor: Color,
    borderGlow: Color = accentColor,
    active: Boolean,
    pulseGlow: Boolean = false,
    alpha: Float = 0.92f,
    isRewindHold: Boolean = false,
    isFastForwardTrigger: Boolean = false,
    onClick: () -> Unit,
    onRewindToggle: (() -> Unit)? = null,
    onRewindRestoreState: ((Boolean) -> Unit)? = null,
    onRewindHoldChanged: ((Boolean) -> Unit)? = null,
    onRewindRadialStart: ((Offset) -> Unit)? = null,
    onRewindRadialMove: ((Offset) -> Unit)? = null,
    onRewindRadialEnd: (() -> Unit)? = null,
    onFastForwardPressChanged: ((Boolean) -> Unit)? = null,
    onFastForwardRestoreState: ((Boolean) -> Unit)? = null,
    onLongPressRadialStart: ((Offset) -> Unit)? = null,
    onLongPressRadialMove: ((Offset) -> Unit)? = null,
    onLongPressRadialEnd: (() -> Unit)? = null,
) {
    val curActive by rememberUpdatedState(active)
    val haptic = LocalHapticFeedback.current
    val curOnClick by rememberUpdatedState(onClick)
    val curRewindToggle by rememberUpdatedState(onRewindToggle)
    val curRewindRestore by rememberUpdatedState(onRewindRestoreState)
    val curRewindHold by rememberUpdatedState(onRewindHoldChanged)
    val curRewindRadialStart by rememberUpdatedState(onRewindRadialStart)
    val curRewindRadialMove by rememberUpdatedState(onRewindRadialMove)
    val curRewindRadialEnd by rememberUpdatedState(onRewindRadialEnd)
    val curFfPress by rememberUpdatedState(onFastForwardPressChanged)
    val curFfRestore by rememberUpdatedState(onFastForwardRestoreState)
    val curRadialStart by rememberUpdatedState(onLongPressRadialStart)
    val curRadialMove by rememberUpdatedState(onLongPressRadialMove)
    val curRadialEnd by rememberUpdatedState(onLongPressRadialEnd)

    var boundsInRoot by remember { mutableStateOf(Rect.Zero) }
    var pressedLocally by remember { mutableStateOf(false) }
    val ffController = remember { SpeedHotkeyGestureController() }
    val rwController = remember { SpeedHotkeyGestureController() }

    val clickInteraction = remember { MutableInteractionSource() }
    val isPressedByClick by clickInteraction.collectIsPressedAsState()
    val isPressed = pressedLocally || isPressedByClick
    val highlighted = active || isPressed
    val engagedAccent = if (isRewindHold && highlighted) Color(0xFF00E5FF) else borderGlow
    val activeAccent = lerp(engagedAccent, accentColor, 0.35f)
    val idleBg = Color(0xCC111827)

    val animDuration = 220
    val bgColor by animateColorAsState(
        targetValue = if (highlighted) lerp(idleBg, activeAccent, 0.30f) else idleBg,
        animationSpec = tween(animDuration),
        label = "hk_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) activeAccent else borderGlow.copy(alpha = 0.44f),
        animationSpec = tween(animDuration),
        label = "hk_border",
    )
    val iconTint by animateColorAsState(
        targetValue = if (highlighted) lerp(activeAccent, Color.White, 0.25f) else accentColor,
        animationSpec = tween(animDuration),
        label = "hk_tint",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (highlighted) 1f else 0f,
        animationSpec = tween(animDuration),
        label = "hk_glow_alpha",
    )
    val scaleAnim by animateFloatAsState(
        targetValue = when {
            isPressed -> 1.08f
            active -> 1.05f
            else -> 1.0f
        },
        animationSpec = tween(animDuration),
        label = "hk_scale",
    )

    val pulseFactor = if (pulseGlow && active) {
        val infinite = rememberInfiniteTransition(label = "ff_pulse")
        val p by infinite.animateFloat(
            initialValue = 0.55f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ff_pulse_val",
        )
        p
    } else {
        1.0f
    }

    val gestureMod = when {
        isFastForwardTrigger -> Modifier
            .focusable(interactionSource = clickInteraction)
            .then(speedHotkeyGestureModifier(
            controller = ffController,
            getBoundsInRoot = { boundsInRoot },
            isCurrentlyActive = { curActive },
            onPressedChange = {
                if (it && !pressedLocally) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                pressedLocally = it
            },
            onToggle = { curOnClick() },
            onMomentaryChanged = { held -> curFfPress?.invoke(held) },
            onRestoreState = { prev -> curFfRestore?.invoke(prev) ?: curFfPress?.invoke(prev) },
            onRadialStart = { anchor -> curRadialStart?.invoke(anchor) },
            onRadialMove = { rootPt -> curRadialMove?.invoke(rootPt) },
            onRadialEnd = { curRadialEnd?.invoke() },
        ))

        isRewindHold -> Modifier
            .focusable(interactionSource = clickInteraction)
            .then(speedHotkeyGestureModifier(
            controller = rwController,
            getBoundsInRoot = { boundsInRoot },
            isCurrentlyActive = { curActive },
            onPressedChange = {
                if (it && !pressedLocally) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                pressedLocally = it
            },
            onToggle = { (curRewindToggle ?: curOnClick).invoke() },
            onMomentaryChanged = { held -> curRewindHold?.invoke(held) },
            onRestoreState = { prev -> curRewindRestore?.invoke(prev) ?: curRewindHold?.invoke(prev) },
            onRadialStart = { anchor -> curRewindRadialStart?.invoke(anchor) },
            onRadialMove = { rootPt -> curRewindRadialMove?.invoke(rootPt) },
            onRadialEnd = { curRewindRadialEnd?.invoke() },
        ))

        else -> Modifier.clickable(
            interactionSource = clickInteraction,
            indication = null,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                curOnClick()
            },
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp)
            .onGloballyPositioned { coords -> boundsInRoot = coords.boundsInRoot() }
            .drawBehind {
                if (glowAlpha > 0.01f) {
                    val haloR = size.minDimension * 0.72f
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                activeAccent.copy(alpha = 0.44f * glowAlpha * pulseFactor),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = haloR,
                        ),
                        radius = haloR,
                        center = center,
                    )
                }
            }
            .graphicsLayer {
                scaleX = scaleAnim
                scaleY = scaleAnim
                this.alpha = alpha.coerceIn(0.25f, 1f)
            }
            .clip(shape)
            .background(bgColor)
            .border(width = if (active) 1.6.dp else 1.0.dp, color = borderColor, shape = shape)
            .hoverable(clickInteraction)
            .stormTvFocusRing(clickInteraction, shape = shape)
            .then(gestureMod),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size((sizeDp * 0.53f).coerceIn(13.dp, 26.dp)),
        )
    }
}

internal fun resolveLeftControlModeIcon(mode: Int): ImageVector = when (mode) {
    1 -> Icons.Filled.SportsEsports
    2 -> Icons.Filled.ControlCamera
    else -> Icons.Filled.Gamepad
}

internal fun resolveDockDefaultIcon(id: DockHotkeyId, leftMode: Int): ImageVector = when (id) {
    DockHotkeyId.MENU -> Icons.Filled.Menu
    DockHotkeyId.REWIND -> Icons.Filled.History
    DockHotkeyId.FAST_FORWARD -> Icons.Filled.FastForward
    DockHotkeyId.QUICK_SAVE -> Icons.Filled.Save
    DockHotkeyId.QUICK_LOAD -> Icons.Filled.Upload
    DockHotkeyId.SCREENSHOT -> Icons.Filled.CameraAlt
    DockHotkeyId.CONTROL_MODE -> resolveLeftControlModeIcon(leftMode)
    DockHotkeyId.LEFT_HANDED -> Icons.Filled.SwapHoriz
}

private fun speedHotkeyGestureModifier(
    controller: SpeedHotkeyGestureController,
    getBoundsInRoot: () -> Rect,
    isCurrentlyActive: () -> Boolean,
    onPressedChange: (Boolean) -> Unit,
    onToggle: () -> Unit,
    onMomentaryChanged: (Boolean) -> Unit,
    onRestoreState: (Boolean) -> Unit,
    onRadialStart: (Offset) -> Unit,
    onRadialMove: (Offset) -> Unit,
    onRadialEnd: () -> Unit,
): Modifier = Modifier.pointerInput(controller) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        onPressedChange(true)
        try {
            val downAction = controller.onPointerDown(
                nowMs = SystemClock.uptimeMillis(),
                currentlyActive = isCurrentlyActive(),
            )
            if (downAction == SpeedHotkeyDownAction.OPEN_RADIAL_WHEEL) {
                onRestoreState(controller.preTapActiveBeforeFirstTap)
                val bounds = getBoundsInRoot()
                onRadialStart(bounds.center)
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    ch.consume()
                    val rootPt = getBoundsInRoot().topLeft + ch.position
                    if (ch.pressed) {
                        onRadialMove(rootPt)
                    } else {
                        break
                    }
                }
                controller.onPointerUp(SystemClock.uptimeMillis())
                onRadialEnd()
            } else {
                val earlyUp = withTimeoutOrNull(controller.holdThresholdMs) {
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed) {
                            ch.consume()
                            return@withTimeoutOrNull true
                        }
                    }
                    false
                }
                if (earlyUp == true) {
                    when (controller.onPointerUp(SystemClock.uptimeMillis())) {
                        SpeedHotkeyUpAction.TOGGLE -> onToggle()
                        SpeedHotkeyUpAction.END_MOMENTARY_OFF -> onMomentaryChanged(false)
                        SpeedHotkeyUpAction.FINISH_RADIAL_DRAG -> onRadialEnd()
                        SpeedHotkeyUpAction.NONE -> Unit
                    }
                } else {
                    if (controller.onHoldThresholdReached()) {
                        onMomentaryChanged(true)
                    }
                    while (true) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                        ch.consume()
                        if (!ch.pressed) {
                            break
                        }
                    }
                    when (controller.onPointerUp(SystemClock.uptimeMillis())) {
                        SpeedHotkeyUpAction.END_MOMENTARY_OFF -> onMomentaryChanged(false)
                        SpeedHotkeyUpAction.TOGGLE -> onToggle()
                        SpeedHotkeyUpAction.FINISH_RADIAL_DRAG -> onRadialEnd()
                        SpeedHotkeyUpAction.NONE -> Unit
                    }
                }
            }
        } finally {
            when (controller.onPointerCancel()) {
                SpeedHotkeyUpAction.END_MOMENTARY_OFF -> onMomentaryChanged(false)
                SpeedHotkeyUpAction.FINISH_RADIAL_DRAG -> onRadialEnd()
                else -> Unit
            }
            onPressedChange(false)
        }
    }
}
