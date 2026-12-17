package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CustomControlPos
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicWidgetShape
import com.stormspectrum.emulator.model.OrientationControlsLayout
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import kotlin.math.roundToInt

@Composable
private fun Modifier.layoutDraggableControl(
    key: Any,
    xFraction: Float,
    yFraction: Float,
    target: EditorControlTarget?,
    lay: OrientationControlsLayout,
    activeTargets: List<EditorControlTarget>,
    gameRectFrac: Rect,
    gridMode: GridSnapMode,
    containerW: Float,
    containerH: Float,
    liveTestMode: Boolean,
    onLivePressChange: (Boolean) -> Unit,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onGuidesChange: (List<ActiveSnapGuide>) -> Unit,
    onMoveFraction: (Float, Float) -> Unit,
): Modifier {
    val densityPx = LocalDensity.current.density
    val latestX by rememberUpdatedState(xFraction)
    val latestY by rememberUpdatedState(yFraction)
    val latestTarget by rememberUpdatedState(target)
    val latestLay by rememberUpdatedState(lay)
    val latestActiveTargets by rememberUpdatedState(activeTargets)
    val latestGameRectFrac by rememberUpdatedState(gameRectFrac)
    val latestGridMode by rememberUpdatedState(gridMode)
    val latestW by rememberUpdatedState(containerW)
    val latestH by rememberUpdatedState(containerH)
    val latestOnLivePress by rememberUpdatedState(onLivePressChange)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnGuides by rememberUpdatedState(onGuidesChange)
    val latestOnMove by rememberUpdatedState(onMoveFraction)

    return this
        .pointerInput(key, liveTestMode) {
            if (liveTestMode) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    latestOnSelect()
                    latestOnLivePress(true)
                    waitForUpOrCancellation()
                    latestOnLivePress(false)
                }
            } else {
                var rawX = latestX
                var rawY = latestY
                detectDragGestures(
                    onDragStart = {
                        rawX = latestX
                        rawY = latestY
                        latestOnDragStart()
                    },
                    onDragEnd = { latestOnGuides(emptyList()) },
                    onDragCancel = { latestOnGuides(emptyList()) },
                ) { change, dragAmount ->
                    change.consume()
                    val cw = latestW.coerceAtLeast(1f)
                    val ch = latestH.coerceAtLeast(1f)
                    rawX = (rawX + dragAmount.x / cw).coerceIn(0.03f, 0.97f)
                    rawY = (rawY + dragAmount.y / ch).coerceIn(0.03f, 0.97f)
                    val snap = LayoutEditorSnapEngine.computeMagneticSnap(
                        target = latestTarget,
                        rawX = rawX,
                        rawY = rawY,
                        lay = latestLay,
                        activeTargets = latestActiveTargets,
                        gameRectFrac = latestGameRectFrac,
                        gridMode = latestGridMode,
                        densityPx = densityPx,
                        safeW = cw,
                        safeH = ch,
                    )
                    latestOnGuides(snap.guides)
                    latestOnMove(snap.xFraction, snap.yFraction)
                }
            }
        }
        .clickable(enabled = !liveTestMode) { latestOnSelect() }
}

@Composable
internal fun DraggableNode(
    target: EditorControlTarget,
    label: String,
    pos: CustomControlPos,
    lay: OrientationControlsLayout,
    activeTargets: List<EditorControlTarget>,
    gameRectFrac: Rect,
    gridMode: GridSnapMode,
    containerW: Float,
    containerH: Float,
    baseSizeDp: Int,
    accent: Color,
    selected: Boolean,
    liveTestMode: Boolean,
    isLivePressed: Boolean,
    onLivePressChange: (Boolean) -> Unit,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onGuidesChange: (List<ActiveSnapGuide>) -> Unit,
    onMove: (CustomControlPos) -> Unit,
) {
    val density = LocalDensity.current
    val scaledSizeDp = (baseSizeDp * pos.scale.coerceIn(0.70f, 1.40f)).roundToInt()
    val sizePx = with(density) { scaledSizeDp.dp.toPx() }
    val xPx = pos.xFraction * containerW
    val yPx = pos.yFraction * containerH
    val latestPos by rememberUpdatedState(pos)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - sizePx / 2f).roundToInt(), (yPx - sizePx / 2f).roundToInt()) }
            .size(scaledSizeDp.dp)
            .clip(CircleShape)
            .background(
                when {
                    isLivePressed -> accent.copy(alpha = 0.65f)
                    selected -> accent.copy(alpha = 0.42f)
                    else -> accent.copy(alpha = 0.25f)
                },
            )
            .border(
                width = if (isLivePressed || selected) 3.dp else 2.dp,
                color = if (isLivePressed || selected) Color.White else accent,
                shape = CircleShape,
            )
            .layoutDraggableControl(
                key = target,
                xFraction = pos.xFraction,
                yFraction = pos.yFraction,
                target = target,
                lay = lay,
                activeTargets = activeTargets,
                gameRectFrac = gameRectFrac,
                gridMode = gridMode,
                containerW = containerW,
                containerH = containerH,
                liveTestMode = liveTestMode,
                onLivePressChange = onLivePressChange,
                onSelect = onSelect,
                onDragStart = onDragStart,
                onGuidesChange = onGuidesChange,
                onMoveFraction = { nx, ny -> onMove(latestPos.copy(xFraction = nx, yFraction = ny)) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
internal fun DraggableIconNode(
    target: EditorControlTarget,
    icon: ImageVector,
    label: String,
    pos: CustomControlPos,
    lay: OrientationControlsLayout,
    activeTargets: List<EditorControlTarget>,
    gameRectFrac: Rect,
    gridMode: GridSnapMode,
    containerW: Float,
    containerH: Float,
    accent: Color,
    selected: Boolean,
    liveTestMode: Boolean,
    isLivePressed: Boolean,
    onLivePressChange: (Boolean) -> Unit,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onGuidesChange: (List<ActiveSnapGuide>) -> Unit,
    onMove: (CustomControlPos) -> Unit,
) {
    val density = LocalDensity.current
    val sizeDp = (44 * pos.scale.coerceIn(0.70f, 1.40f)).roundToInt()
    val sizePx = with(density) { sizeDp.dp.toPx() }
    val xPx = pos.xFraction * containerW
    val yPx = pos.yFraction * containerH
    val latestPos by rememberUpdatedState(pos)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - sizePx / 2f).roundToInt(), (yPx - sizePx / 2f).roundToInt()) }
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                when {
                    isLivePressed -> accent.copy(alpha = 0.45f)
                    selected -> accent.copy(alpha = 0.30f)
                    else -> Color(0xCC0D1220)
                },
            )
            .border(
                width = if (isLivePressed || selected) 2.5.dp else 1.8.dp,
                color = if (isLivePressed || selected) Color.White else accent,
                shape = CircleShape,
            )
            .layoutDraggableControl(
                key = target,
                xFraction = pos.xFraction,
                yFraction = pos.yFraction,
                target = target,
                lay = lay,
                activeTargets = activeTargets,
                gameRectFrac = gameRectFrac,
                gridMode = gridMode,
                containerW = containerW,
                containerH = containerH,
                liveTestMode = liveTestMode,
                onLivePressChange = onLivePressChange,
                onSelect = onSelect,
                onDragStart = onDragStart,
                onGuidesChange = onGuidesChange,
                onMoveFraction = { nx, ny -> onMove(latestPos.copy(xFraction = nx, yFraction = ny)) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val iconSizeDp = (20 * pos.scale.coerceIn(0.70f, 1.40f)).roundToInt().dp
        Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(iconSizeDp))
    }
}

internal fun rightStickModeLabelRes(mode: RightStickMode): Int = when (mode) {
    RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston
    RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1
    RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2
    RightStickMode.CURSOR -> R.string.rstick_mode_cursor
    RightStickMode.MOUSE -> R.string.rstick_mode_mouse
    RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom
}

internal fun rightStickModeDescRes(mode: RightStickMode): Int = when (mode) {
    RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston_desc
    RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1_desc
    RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2_desc
    RightStickMode.CURSOR -> R.string.rstick_mode_cursor_desc
    RightStickMode.MOUSE -> R.string.rstick_mode_mouse_desc
    RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom_desc
}

@Composable
internal fun DraggableRightStickNode(
    mode: RightStickMode,
    pos: CustomControlPos,
    lay: OrientationControlsLayout,
    activeTargets: List<EditorControlTarget>,
    gameRectFrac: Rect,
    gridMode: GridSnapMode,
    containerW: Float,
    containerH: Float,
    accent: Color,
    selected: Boolean,
    liveTestMode: Boolean,
    isLivePressed: Boolean,
    onLivePressChange: (Boolean) -> Unit,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onGuidesChange: (List<ActiveSnapGuide>) -> Unit,
    onMove: (CustomControlPos) -> Unit,
) {
    val density = LocalDensity.current
    val scaledSizeDp = (92 * pos.scale.coerceIn(0.70f, 1.40f)).roundToInt()
    val sizePx = with(density) { scaledSizeDp.dp.toPx() }
    val xPx = pos.xFraction * containerW
    val yPx = pos.yFraction * containerH
    val latestPos by rememberUpdatedState(pos)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - sizePx / 2f).roundToInt(), (yPx - sizePx / 2f).roundToInt()) }
            .size(scaledSizeDp.dp)
            .clip(CircleShape)
            .background(
                when {
                    isLivePressed -> accent.copy(alpha = 0.55f)
                    selected -> accent.copy(alpha = 0.36f)
                    else -> accent.copy(alpha = 0.22f)
                },
            )
            .border(
                width = if (isLivePressed || selected) 3.dp else 2.dp,
                color = if (isLivePressed || selected) Color.White else accent,
                shape = CircleShape,
            )
            .layoutDraggableControl(
                key = EditorControlTarget.RIGHT_STICK,
                xFraction = pos.xFraction,
                yFraction = pos.yFraction,
                target = EditorControlTarget.RIGHT_STICK,
                lay = lay,
                activeTargets = activeTargets,
                gameRectFrac = gameRectFrac,
                gridMode = gridMode,
                containerW = containerW,
                containerH = containerH,
                liveTestMode = liveTestMode,
                onLivePressChange = onLivePressChange,
                onSelect = onSelect,
                onDragStart = onDragStart,
                onGuidesChange = onGuidesChange,
                onMoveFraction = { nx, ny -> onMove(latestPos.copy(xFraction = nx, yFraction = ny)) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size((scaledSizeDp * 0.54f).roundToInt().dp)
                .clip(CircleShape)
                .background(Color(0xBB0A1120))
                .border(1.5.dp, accent.copy(alpha = 0.9f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "R",
                    color = Color.White,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
                Text(
                    text = mode.name.take(4),
                    color = accent,
                    fontFamily = WatermelonMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.5.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun DraggableMagicWidgetNode(
    widget: MagicButtonWidget,
    isLandscape: Boolean,
    lay: OrientationControlsLayout,
    activeTargets: List<EditorControlTarget>,
    gameRectFrac: Rect,
    gridMode: GridSnapMode,
    containerW: Float,
    containerH: Float,
    selected: Boolean,
    liveTestMode: Boolean,
    isLivePressed: Boolean,
    onLivePressChange: (Boolean) -> Unit,
    onSelect: () -> Unit,
    onGuidesChange: (List<ActiveSnapGuide>) -> Unit,
    onMove: (Float, Float) -> Unit,
) {
    val density = LocalDensity.current
    val sizeDp = widget.sizeDp.coerceIn(36, 110)
    val wDp = if (widget.shape == MagicWidgetShape.PILL) (sizeDp * 1.65f).roundToInt().dp else sizeDp.dp
    val hDp = if (widget.shape == MagicWidgetShape.PILL) (sizeDp * 0.78f).roundToInt().dp else sizeDp.dp
    val wPx = with(density) { wDp.toPx() }
    val hPx = with(density) { hDp.toPx() }
    val xf = if (isLandscape) widget.landscapeX else widget.portraitX
    val yf = if (isLandscape) widget.landscapeY else widget.portraitY
    val xPx = xf * containerW
    val yPx = yf * containerH

    val shape = widget.shape.toComposeShape()
    val baseColor = Color(widget.colorHex)
    val fgColor = if (baseColor.luminance() > 0.58f) Color(0xFF0A0F18) else Color.White
    val widgetAlpha = widget.opacityPercent.coerceIn(20, 100) / 100f

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - wPx / 2f).roundToInt(), (yPx - hPx / 2f).roundToInt()) }
            .size(width = wDp, height = hDp)
            .alpha(widgetAlpha)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        baseColor.copy(alpha = if (isLivePressed) 0.90f else 0.65f),
                        baseColor.copy(alpha = if (isLivePressed) 0.72f else 0.42f),
                    ),
                ),
            )
            .border(
                width = if (isLivePressed || selected) 3.dp else 1.8.dp,
                color = if (isLivePressed || selected) Color.White else baseColor,
                shape = shape,
            )
            .layoutDraggableControl(
                key = widget.id to isLandscape,
                xFraction = xf,
                yFraction = yf,
                target = null,
                lay = lay,
                activeTargets = activeTargets,
                gameRectFrac = gameRectFrac,
                gridMode = gridMode,
                containerW = containerW,
                containerH = containerH,
                liveTestMode = liveTestMode,
                onLivePressChange = onLivePressChange,
                onSelect = onSelect,
                onDragStart = onSelect,
                onGuidesChange = onGuidesChange,
                onMoveFraction = onMove,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (widget.showIcon) {
                MagicButtonIcon(
                    iconId = widget.iconId,
                    tint = fgColor,
                    size = (sizeDp * 0.34f).coerceIn(14f, 30f).dp,
                )
            }
            if (widget.showLabel && widget.label.isNotBlank()) {
                Text(
                    text = widget.label,
                    color = fgColor,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal fun findFreeMagicSlot(
    existing: List<MagicButtonWidget>,
    isLandscape: Boolean,
    system: SpectrumSystem = SpectrumSystem.ZX_SPECTRUM,
    profile: SystemOverlayProfile = SpectrumPrefs.defaultOverlayFor(system),
): Pair<Float, Float> =
    OverlayLayoutGeometry.findFreeWidgetSpot(system, profile, existing, isLandscape)
