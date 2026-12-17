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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
    val pressed by remember { derivedStateOf { (touchMaskProvider() and keyBit) != 0 } }
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 900f, dampingRatio = 0.72f),
        label = "btn_$label",
    )
    val boxHalf = radius * 1.12f
    val boxDp = with(density) { (boxHalf * 2f).toDp() }
    val resolvedTextColor = remember(topColor, bottomColor, textColor) {
        val midLum = lerp(topColor, bottomColor, 0.5f).luminance()
        if (midLum > 0.58f && textColor.luminance() > 0.58f) Color(0xFF0A0D14) else textColor
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset { IntOffset((center.x - boxHalf).roundToInt(), (center.y - boxHalf).roundToInt()) }
            .size(boxDp)
            .graphicsLayer {
                val s = 1f - 0.065f * pressAnim
                scaleX = s
                scaleY = s
                translationY = 2.4f * pressAnim
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(boxHalf, boxHalf)
            val r = radius * 0.96f
            // Drop shadow
            drawCircle(Color.Black.copy(alpha = 0.48f * (1f - 0.45f * pressAnim)), r * 1.02f, Offset(c.x, c.y + 3.5f))
            // Active halo
            if (pressAnim > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(borderGlow.copy(alpha = 0.48f * pressAnim), Color.Transparent),
                        center = c,
                        radius = r * 1.24f,
                    ),
                    radius = r * 1.24f,
                    center = c,
                )
            }
            // Concave molded body
            drawCircle(
                brush = Brush.verticalGradient(
                    listOf(lerp(topColor, Color.White, 0.16f), topColor, bottomColor),
                    startY = c.y - r,
                    endY = c.y + r,
                ),
                radius = r,
                center = c,
            )
            // Inner concave dish
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        lerp(bottomColor, Color.Black, 0.16f).copy(alpha = 0.45f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.14f),
                    ),
                    center = Offset(c.x, c.y + r * 0.12f),
                    radius = r * 0.84f,
                ),
                radius = r * 0.84f,
                center = c,
            )
            // Subtle hardware-authentic rim accent (Sinclair rainbow arc on ZX Spectrum)
            if (system == SpectrumSystem.ZX_SPECTRUM && keyBit == MASK_FIRE1) {
                val arcRect = Size(r * 1.84f, r * 1.84f)
                val arcTL = Offset(c.x - r * 0.92f, c.y - r * 0.92f)
                val stripeColors = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF06B6D4))
                stripeColors.forEachIndexed { idx, col ->
                    drawArc(
                        color = col.copy(alpha = 0.72f),
                        startAngle = 215f + idx * 14f,
                        sweepAngle = 12f,
                        useCenter = false,
                        topLeft = arcTL,
                        size = arcRect,
                        style = Stroke(width = 2.6f),
                    )
                }
            }
            // Outer rim border
            drawCircle(
                color = lerp(Color.White.copy(alpha = 0.24f), borderGlow, 0.35f + 0.65f * pressAnim),
                radius = r,
                center = c,
                style = Stroke(width = 1.6f + 1.0f * pressAnim),
            )
        }

        Text(
            text = label,
            color = resolvedTextColor,
            fontFamily = WatermelonMono,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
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
    val pressed by remember { derivedStateOf { (touchMaskProvider() and keyBit) != 0 } }
    val active = pressed || isActiveGlow
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 850f, dampingRatio = 0.74f),
        label = "pill_$label",
    )
    val wDp = with(density) { widthPx.toDp() }
    val hDp = with(density) { heightPx.toDp() }
    val resolvedText = remember(topColor, bottomColor, textColor, isActiveGlow, glowColor) {
        if (isActiveGlow) glowColor else {
            val midLum = lerp(topColor, bottomColor, 0.5f).luminance()
            if (midLum > 0.62f && textColor.luminance() > 0.62f) Color(0xFF0A0D14) else textColor
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset { IntOffset((center.x - widthPx * 0.5f).roundToInt(), (center.y - heightPx * 0.5f).roundToInt()) }
            .size(wDp, hDp)
            .graphicsLayer {
                val s = 1f - 0.045f * pressAnim
                scaleX = s
                scaleY = s
                translationY = 1.8f * pressAnim
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cr = CornerRadius(size.height * 0.36f, size.height * 0.36f)
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.44f),
                topLeft = Offset(0f, 2.5f),
                size = size,
                cornerRadius = cr,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    if (active) {
                        listOf(lerp(topColor, glowColor, 0.28f), lerp(bottomColor, glowColor, 0.16f))
                    } else {
                        listOf(topColor, bottomColor)
                    },
                ),
                cornerRadius = cr,
            )
            if (showRainbowAccent) {
                val stripeW = (size.width * 0.045f).coerceIn(3f, 6f)
                val colors = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF06B6D4))
                colors.forEachIndexed { idx, col ->
                    val x0 = size.width - stripeW * (4 - idx) - 8f
                    val p = Path().apply {
                        moveTo(x0, size.height)
                        lineTo(x0 + stripeW, size.height)
                        lineTo(x0 + stripeW + 6f, 0f)
                        lineTo(x0 + 6f, 0f)
                        close()
                    }
                    drawPath(p, col.copy(alpha = 0.72f))
                }
            }
            drawRoundRect(
                color = if (active) glowColor.copy(alpha = 0.92f) else borderColor.copy(alpha = 0.56f),
                cornerRadius = cr,
                style = Stroke(width = if (active) 1.8f else 1.15f),
            )
        }
        Text(
            text = label,
            color = resolvedText,
            fontFamily = WatermelonMono,
            fontSize = if (label.length >= 5) 10.sp else 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Clip,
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
