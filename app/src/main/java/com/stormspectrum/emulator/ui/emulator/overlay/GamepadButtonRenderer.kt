package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import kotlin.math.roundToInt

/**
 * Authentic per-system face buttons (with subtle Sinclair rainbow stripe accent on ZX Spectrum,
 * crisp membrane key rim on ZX80/ZX81, Forth contrast on Jupiter Ace, corporate bevel on QL),
 * bottom-edge system pills (SPACE / ENTER / KBD / TAPE), and custom Magic Studio widgets.
 */
@Composable
internal fun ConcaveCircleButton(
    label: String,
    center: Offset,
    radius: Float,
    topColor: Color,
    bottomColor: Color,
    borderGlow: Color,
    textColor: Color,
    keyBit: Int,
    touchMaskProvider: () -> Int,
    fontSize: TextUnit = 16.sp,
    system: SpectrumSystem = SpectrumSystem.ZX_SPECTRUM,
) {
    val density = LocalDensity.current
    val padPx = with(density) { 6.dp.toPx() }
    val boxR = radius + padPx
    val boxDp = with(density) { (boxR * 2f).toDp() }
    val skirtDepthPx = with(density) { 4.4.dp.toPx() }.coerceAtMost(radius * 0.20f)
    val pressed by remember(keyBit) { derivedStateOf { (touchMaskProvider() and keyBit) != 0 } }
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 780f, dampingRatio = 0.72f),
        label = "btn_$label",
    )
    val normalStrokePx = with(density) { 1.4.dp.toPx() }
    val pressedStrokePx = with(density) { 2.5.dp.toPx() }
    val skirtDark = remember(bottomColor) { lerp(bottomColor, Color.Black, 0.58f) }
    val skirtMid = remember(bottomColor) { lerp(bottomColor, Color.Black, 0.34f) }
    val resolvedTextColor = remember(topColor, bottomColor, textColor) {
        val midLum = lerp(topColor, bottomColor, 0.5f).luminance()
        if (midLum > 0.58f && textColor.luminance() > 0.58f) Color(0xFF0A0D14) else textColor
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset { IntOffset((center.x - boxR).roundToInt(), (center.y - boxR).roundToInt()) }
            .size(boxDp)
            .drawBehind {
                val c = Offset(boxR, boxR)
                val capY = c.y + skirtDepthPx * 0.80f * pressAnim
                val capR = radius * (1f - 0.032f * pressAnim)

                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xCC030509), Color(0x88070B12), Color.Transparent),
                        Offset(c.x, c.y + skirtDepthPx * 0.45f),
                        radius + padPx * 0.85f,
                    ),
                    radius = radius + padPx * 0.85f,
                    center = Offset(c.x, c.y + skirtDepthPx * 0.45f),
                )
                drawCircle(
                    lerp(Color.White.copy(alpha = 0.14f), borderGlow.copy(alpha = 0.55f), pressAnim),
                    radius + 1.8f,
                    Offset(c.x, c.y + skirtDepthPx * 0.35f),
                    style = Stroke(width = 1.6f),
                )

                if (pressAnim > 0.01f) {
                    val glowR = radius * (1.16f + 0.14f * pressAnim)
                    drawCircle(
                        Brush.radialGradient(listOf(borderGlow.copy(alpha = 0.44f * pressAnim), Color.Transparent), Offset(c.x, capY), glowR),
                        glowR,
                        Offset(c.x, capY),
                    )
                }

                val baseSkirtY = c.y + skirtDepthPx * (1f - 0.12f * pressAnim)
                drawCircle(Color.Black.copy(alpha = 0.56f), capR * 1.01f, Offset(c.x, baseSkirtY + 2f))
                for (step in 3 downTo 1) {
                    val t = step / 3f
                    drawCircle(lerp(skirtMid, skirtDark, t), capR, Offset(c.x, capY + (baseSkirtY - capY) * t))
                }

                val capCenter = Offset(c.x, capY)
                drawCircle(
                    Brush.verticalGradient(listOf(lerp(topColor, Color.White, 0.18f), bottomColor), capY - capR, capY + capR),
                    capR,
                    capCenter,
                )
                val dishR = capR * 0.78f
                drawCircle(
                    Brush.verticalGradient(listOf(lerp(bottomColor, Color.Black, 0.24f), lerp(bottomColor, topColor, 0.65f)), capY - dishR, capY + dishR),
                    dishR,
                    capCenter,
                )
                if (system == SpectrumSystem.ZX_SPECTRUM && keyBit == MASK_FIRE1) {
                    val arcRect = Size(capR * 1.84f, capR * 1.84f)
                    val arcTL = Offset(c.x - capR * 0.92f, capY - capR * 0.92f)
                    val stripeColors = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF06B6D4))
                    stripeColors.forEachIndexed { idx, col ->
                        drawArc(
                            color = col.copy(alpha = 0.72f),
                            startAngle = 215f + idx * 14f,
                            sweepAngle = 12f,
                            useCenter = false,
                            topLeft = arcTL,
                            size = arcRect,
                            style = Stroke(width = 2.4f),
                        )
                    }
                }
                drawArc(
                    color = lerp(Color.White.copy(alpha = 0.30f), borderGlow.copy(alpha = 0.75f), pressAnim),
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(c.x - capR + 2.5f, capY - capR + 2.5f),
                    size = Size((capR - 2.5f) * 2f, (capR - 2.5f) * 2f),
                    style = Stroke(width = 2.0f, cap = StrokeCap.Round),
                )
                drawCircle(
                    lerp(borderGlow.copy(alpha = 0.70f), borderGlow, pressAnim),
                    capR - 0.8f,
                    capCenter,
                    style = Stroke(width = normalStrokePx + (pressedStrokePx - normalStrokePx) * pressAnim),
                )
                if (pressAnim > 0.01f) {
                    drawCircle(borderGlow.copy(alpha = 0.42f * pressAnim), dishR, capCenter, style = Stroke(width = 1.6f))
                }
            },
    ) {
        Text(
            text = label,
            color = resolvedTextColor,
            fontFamily = WatermelonMono,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                val s = 1f - 0.032f * pressAnim
                scaleX = s
                scaleY = s
                translationY = skirtDepthPx * 0.80f * pressAnim
            },
        )
    }
}

/**
 * Bottom-edge hardware system pill (SPACE, ENTER, KBD, TAPE).
 */
@Composable
internal fun SystemPillButton(
    label: String,
    center: Offset,
    widthPx: Float,
    heightPx: Float,
    topColor: Color,
    bottomColor: Color,
    borderColor: Color,
    glowColor: Color,
    textColor: Color,
    keyBit: Int,
    touchMaskProvider: () -> Int,
    isActiveGlow: Boolean = false,
    showRainbowAccent: Boolean = false,
) {
    val density = LocalDensity.current
    val padPx = with(density) { 4.dp.toPx() }
    val boxW = widthPx + padPx * 2f
    val boxH = heightPx + padPx * 2f
    val pressed by remember { derivedStateOf { (touchMaskProvider() and keyBit) != 0 } }
    val active = pressed || isActiveGlow
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 780f, dampingRatio = 0.72f),
        label = "pill_$label",
    )
    val wDp = with(density) { boxW.toDp() }
    val hDp = with(density) { boxH.toDp() }
    val skirtPx = with(density) { 2.6.dp.toPx() }.coerceAtMost(heightPx * 0.22f)
    val corner = remember(heightPx) { CornerRadius(heightPx * 0.36f, heightPx * 0.36f) }
    val normalStroke = with(density) { 1.2.dp.toPx() }
    val pressedStroke = with(density) { 2.1.dp.toPx() }
    val skirtDark = remember(bottomColor) { lerp(bottomColor, Color.Black, 0.58f) }
    val skirtMid = remember(bottomColor) { lerp(bottomColor, Color.Black, 0.34f) }
    val resolvedText = remember(topColor, bottomColor, textColor, isActiveGlow, glowColor) {
        if (isActiveGlow) glowColor else {
            val midLum = lerp(topColor, bottomColor, 0.5f).luminance()
            if (midLum > 0.62f && textColor.luminance() > 0.62f) Color(0xFF0A0D14) else textColor
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset { IntOffset((center.x - boxW * 0.5f).roundToInt(), (center.y - boxH * 0.5f).roundToInt()) }
            .size(wDp, hDp)
            .drawBehind {
                val capLeft = padPx
                val capTop = padPx + skirtPx * 0.80f * pressAnim
                val baseTop = padPx + skirtPx * (1f - 0.12f * pressAnim)

                drawRoundRect(
                    color = Color(0xCC030509),
                    topLeft = Offset(capLeft - 1.5f, padPx + skirtPx * 0.40f),
                    size = Size(widthPx + 3f, heightPx + skirtPx * 0.55f),
                    cornerRadius = corner,
                )
                drawRoundRect(
                    color = lerp(Color.White.copy(alpha = 0.12f), glowColor.copy(alpha = 0.45f), if (active) 1f else 0f),
                    topLeft = Offset(capLeft - 1.5f, padPx + skirtPx * 0.35f),
                    size = Size(widthPx + 3f, heightPx + skirtPx * 0.55f),
                    cornerRadius = corner,
                    style = Stroke(width = 1.4f),
                )
                if (active) {
                    val glowR = widthPx * 0.62f
                    val gAlpha = if (pressed) 0.40f * pressAnim else 0.28f
                    drawCircle(
                        Brush.radialGradient(listOf(glowColor.copy(alpha = gAlpha), Color.Transparent), Offset(boxW * 0.5f, capTop + heightPx * 0.5f), glowR),
                        glowR,
                        Offset(boxW * 0.5f, capTop + heightPx * 0.5f),
                    )
                }
                drawRoundRect(Color.Black.copy(alpha = 0.54f), Offset(capLeft, baseTop + 1.5f), Size(widthPx, heightPx), corner)
                for (step in 3 downTo 1) {
                    val t = step / 3f
                    drawRoundRect(lerp(skirtMid, skirtDark, t), Offset(capLeft, capTop + (baseTop - capTop) * t), Size(widthPx, heightPx), corner)
                }
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        if (active) {
                            listOf(lerp(topColor, glowColor, 0.28f), lerp(bottomColor, glowColor, 0.16f))
                        } else {
                            listOf(lerp(topColor, Color.White, 0.12f), bottomColor)
                        },
                        startY = capTop,
                        endY = capTop + heightPx,
                    ),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(widthPx, heightPx),
                    cornerRadius = corner,
                )
                if (showRainbowAccent) {
                    val stripeW = (widthPx * 0.045f).coerceIn(3f, 6f)
                    val colors = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF06B6D4))
                    colors.forEachIndexed { idx, col ->
                        val x0 = capLeft + widthPx - stripeW * (4 - idx) - 8f
                        val p = Path().apply {
                            moveTo(x0, capTop + heightPx)
                            lineTo(x0 + stripeW, capTop + heightPx)
                            lineTo(x0 + stripeW + 6f, capTop)
                            lineTo(x0 + 6f, capTop)
                            close()
                        }
                        drawPath(p, col.copy(alpha = 0.72f))
                    }
                }
                drawLine(
                    color = lerp(Color.White.copy(alpha = 0.22f), glowColor.copy(alpha = 0.65f), if (active) 1f else 0f),
                    start = Offset(capLeft + heightPx * 0.36f, capTop + 1.8f),
                    end = Offset(capLeft + widthPx - heightPx * 0.36f, capTop + 1.8f),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Round,
                )
                drawRoundRect(
                    color = if (active) glowColor.copy(alpha = 0.92f) else borderColor.copy(alpha = 0.56f),
                    topLeft = Offset(capLeft, capTop),
                    size = Size(widthPx, heightPx),
                    cornerRadius = corner,
                    style = Stroke(width = normalStroke + (pressedStroke - normalStroke) * (if (active) 1f else 0f)),
                )
            },
    ) {
        Text(
            text = label,
            color = resolvedText,
            fontFamily = WatermelonMono,
            fontSize = if (label.length >= 5) 10.sp else 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            modifier = Modifier.graphicsLayer {
                val s = 1f - 0.032f * pressAnim
                scaleX = s
                scaleY = s
                translationY = skirtPx * 0.80f * pressAnim
            },
        )
    }
}

/**
 * Custom Magic Studio overlay button widget.
 */
@Composable
internal fun MagicOverlayWidgetNode(
    widget: MagicButtonWidget,
    screenW: Float,
    screenH: Float,
    baseScale: Float,
    isLandscape: Boolean,
    useLeftHanded: Boolean,
    held: Boolean,
    toggled: Boolean,
    onBoundsChanged: (Rect) -> Unit,
) {
    val density = LocalDensity.current
    val rawXf = if (isLandscape) widget.landscapeX else widget.portraitX
    val xf = if (useLeftHanded) 1f - rawXf else rawXf
    val yf = if (isLandscape) widget.landscapeY else widget.portraitY
    val sizeDp = (widget.sizeDp.coerceIn(34, 96) * baseScale).dp
    val sizePx = with(density) { sizeDp.toPx() }
    val shape = remember(widget.shape) { widget.shape.toComposeShape() }
    val fillCol = remember(widget.colorHex) { Color(widget.colorHex) }
    val active = held || toggled
    val pressAnim by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = spring(stiffness = 850f, dampingRatio = 0.74f),
        label = "magic_${widget.id}",
    )
    val textCol = remember(fillCol) {
        if (fillCol.luminance() > 0.58f) Color(0xFF050811) else Color.White
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset {
                IntOffset(
                    (screenW * xf - sizePx * 0.5f).roundToInt(),
                    (screenH * yf - sizePx * 0.5f).roundToInt(),
                )
            }
            .size(sizeDp)
            .onGloballyPositioned { coords -> onBoundsChanged(coords.boundsInParent()) }
            .graphicsLayer {
                val s = 1f - 0.055f * pressAnim
                scaleX = s
                scaleY = s
                alpha = (widget.opacityPercent.coerceIn(25, 100) / 100f)
            }
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (active) {
                        listOf(lerp(fillCol, Color.White, 0.22f), fillCol)
                    } else {
                        listOf(fillCol.copy(alpha = 0.85f), lerp(fillCol, Color.Black, 0.35f).copy(alpha = 0.90f))
                    },
                ),
            )
            .border(if (active) 2.dp else 1.2.dp, if (active) Color.White else fillCol, shape),
    ) {
        if (widget.showIcon && (widget.label.isBlank() || !widget.showLabel)) {
            MagicButtonIcon(iconId = widget.iconId, tint = textCol, size = sizeDp * 0.48f)
        } else {
            Text(
                text = widget.label.ifBlank { "?" },
                color = textCol,
                fontFamily = WatermelonMono,
                fontSize = if (widget.label.length > 3) 10.sp else 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
            )
        }
    }
}
