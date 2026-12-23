package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Mode 0: Canonical 3D Volumetric `+` Cross D-Pad (recessed cross socket housing,
 * 5-step extruded skirt, 4 per-direction spring animations, and 3D rocking top cap).
 */
@Composable
internal fun Modern3DDpad(
    center: Offset,
    radius: Float,
    style: SpectrumButtonStyle,
    touchMaskProvider: () -> Int,
    dpadStyle: String = "sculpted",
) {
    val density = LocalDensity.current
    val upPressed by remember { derivedStateOf { (touchMaskProvider() and MASK_UP) != 0 } }
    val downPressed by remember { derivedStateOf { (touchMaskProvider() and MASK_DOWN) != 0 } }
    val leftPressed by remember { derivedStateOf { (touchMaskProvider() and MASK_LEFT) != 0 } }
    val rightPressed by remember { derivedStateOf { (touchMaskProvider() and MASK_RIGHT) != 0 } }

    val dpadSpring = remember { spring<Float>(stiffness = 780f, dampingRatio = 0.72f) }
    val upAnim by animateFloatAsState(if (upPressed) 1f else 0f, dpadSpring, label = "dpadUp")
    val downAnim by animateFloatAsState(if (downPressed) 1f else 0f, dpadSpring, label = "dpadDown")
    val leftAnim by animateFloatAsState(if (leftPressed) 1f else 0f, dpadSpring, label = "dpadLeft")
    val rightAnim by animateFloatAsState(if (rightPressed) 1f else 0f, dpadSpring, label = "dpadRight")

    val resolvedStyle = remember(dpadStyle) { OverlayCustomizationKit.resolveDpadStyle(dpadStyle) }
    val skirtDepthPx = with(density) { 5.5.dp.toPx() }
    val armWidth = radius * 0.56f
    val armLen = radius * 1.80f
    val outerCornerR = armWidth * 0.21f
    val innerFilletR = armWidth * 0.16f
    val bevelInsetPx = with(density) { 2.8.dp.toPx() }
    val boxHalf = radius * 1.18f
    val boxDp = with(density) { (boxHalf * 2f).toDp() }
    val normalStrokePx = with(density) { 1.4.dp.toPx() }
    val pressedStrokePx = with(density) { 2.3.dp.toPx() }

    val crossPathLocal = remember(boxHalf, armWidth, armLen, outerCornerR, innerFilletR) {
        buildUnifiedCrossPath(boxHalf, boxHalf, armWidth, armLen, outerCornerR, innerFilletR)
    }
    val innerCrossPathLocal = remember(boxHalf, armWidth, armLen, outerCornerR, innerFilletR, bevelInsetPx) {
        buildUnifiedCrossPath(
            cx = boxHalf,
            cy = boxHalf,
            armWidth = (armWidth - bevelInsetPx * 2f).coerceAtLeast(8f),
            armLen = (armLen - bevelInsetPx * 2f).coerceAtLeast(16f),
            outerCornerRadius = (outerCornerR - bevelInsetPx * 0.4f).coerceAtLeast(1f),
            innerFilletRadius = (innerFilletR + bevelInsetPx * 0.3f).coerceAtLeast(1f),
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val tiltX = rightAnim - leftAnim
        val tiltY = downAnim - upAnim
        val press = maxOf(upAnim, downAnim, leftAnim, rightAnim)

        drawCrossSocketHousing(center, armWidth, armLen, outerCornerR, innerFilletR, style, press)

        if (resolvedStyle == "classic") {
            val shadowPath = buildUnifiedCrossPath(
                center.x - tiltX * 2f,
                center.y + 3.2f * (1f - 0.4f * press) - tiltY * 1.5f,
                armWidth, armLen, outerCornerR, innerFilletR,
            )
            drawPath(shadowPath, Color.Black.copy(alpha = 0.52f))
        } else {
            val capAnchor = Offset(
                center.x + tiltX * skirtDepthPx * 0.14f,
                center.y + press * skirtDepthPx * 0.36f + tiltY * skirtDepthPx * 0.22f,
            )
            val skirtBase = Offset(
                center.x - tiltX * skirtDepthPx * 0.24f,
                center.y + skirtDepthPx * (1f - 0.30f * downAnim + 0.22f * upAnim),
            )
            val skirtDark = lerp(style.dpadBgBottom, Color.Black, 0.62f)
            val skirtMid = lerp(style.dpadBgBottom, Color.Black, 0.38f)

            drawPath(buildUnifiedCrossPath(skirtBase.x, skirtBase.y + 3f, armWidth, armLen, outerCornerR, innerFilletR), Color.Black.copy(alpha = 0.56f))
            for (step in 5 downTo 1) {
                val t = step / 5f
                val lx = skirtBase.x + (capAnchor.x - skirtBase.x) * (1f - t)
                val ly = skirtBase.y + (capAnchor.y - skirtBase.y) * (1f - t)
                drawPath(buildUnifiedCrossPath(lx, ly, armWidth, armLen, outerCornerR, innerFilletR), lerp(skirtMid, skirtDark, t))
            }
        }
    }

    Box(
        modifier = Modifier
            .offset { IntOffset((center.x - boxHalf).roundToInt(), (center.y - boxHalf).roundToInt()) }
            .size(boxDp)
            .graphicsLayer {
                val tiltX = rightAnim - leftAnim
                val tiltY = downAnim - upAnim
                val press = maxOf(upAnim, downAnim, leftAnim, rightAnim)
                if (resolvedStyle == "classic") {
                    val s = 1f - 0.020f * press
                    scaleX = s
                    scaleY = s
                    translationY = 2.0f * press
                } else {
                    rotationX = -tiltY * 8.5f
                    rotationY = tiltX * 8.5f
                    cameraDistance = 28f * density.density
                    scaleX = 1f - 0.015f * press
                    scaleY = 1f - 0.015f * press
                    translationX = tiltX * skirtDepthPx * 0.14f
                    translationY = press * skirtDepthPx * 0.36f + tiltY * skirtDepthPx * 0.22f
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(boxHalf, boxHalf)
            val tiltX = rightAnim - leftAnim
            val tiltY = downAnim - upAnim
            val press = maxOf(upAnim, downAnim, leftAnim, rightAnim)
            val strokeW = normalStrokePx + (pressedStrokePx - normalStrokePx) * press
            if (resolvedStyle == "classic") {
                drawClassicCrossCap(c, crossPathLocal, armWidth, armLen, style, upAnim, downAnim, leftAnim, rightAnim, press, strokeW)
            } else {
                drawSculptedCrossCap(c, crossPathLocal, innerCrossPathLocal, armWidth, armLen, style, upAnim, downAnim, leftAnim, rightAnim, tiltX, tiltY, press, strokeW)
            }
        }
    }
}

/**
 * Mode 1: Tactile Virtual Analog / Arcade Stick (also used for Right Stick).
 */
@Composable
internal fun ModernAnalogStick(
    center: Offset,
    radius: Float,
    stickDxProvider: () -> Float,
    stickDyProvider: () -> Float,
    style: SpectrumButtonStyle,
    touchMaskProvider: () -> Int,
    stickStyle: String = "classic",
    directionMaskBitMask: Int = DPAD_DIRECTION_MASK,
    centerLabel: String = "",
) {
    val density = LocalDensity.current
    val active by remember { derivedStateOf { (touchMaskProvider() and directionMaskBitMask) != 0 } }
    val glowAnim by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = spring(stiffness = 650f, dampingRatio = 0.78f),
        label = "stickGlow",
    )
    val boxHalf = radius * 1.14f
    val boxDp = with(density) { (boxHalf * 2f).toDp() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset { IntOffset((center.x - boxHalf).roundToInt(), (center.y - boxHalf).roundToInt()) }
            .size(boxDp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(boxHalf, boxHalf)
            val dx = stickDxProvider()
            val dy = stickDyProvider()
            val wellR = radius * 0.96f
            val knobR = radius * 0.44f
            val knobCenter = Offset(c.x + dx, c.y + dy)

            // Outer housing well
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xE0060910), lerp(style.dpadBgBottom, Color.Black, 0.35f)),
                    center = c,
                    radius = wellR,
                ),
                radius = wellR,
                center = c,
            )

            // Octagonal arcade gate when arcade_octo selected
            if (stickStyle.equals("arcade_octo", ignoreCase = true)) {
                val gatePath = Path().apply {
                    for (i in 0 until 8) {
                        val a = Math.toRadians(22.5 + i * 45.0)
                        val px = c.x + (wellR * 0.86f) * cos(a).toFloat()
                        val py = c.y + (wellR * 0.86f) * sin(a).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(gatePath, color = style.glow.copy(alpha = 0.28f + 0.42f * glowAnim), style = Stroke(width = 2.0f))
            }

            drawCircle(
                color = lerp(style.dpadBorder.copy(alpha = 0.55f), style.glow, glowAnim),
                radius = wellR,
                center = c,
                style = Stroke(width = if (stickStyle.equals("neon_ring", ignoreCase = true)) 2.8f else 1.8f),
            )

            // Stem line + shadow
            drawLine(
                color = Color.Black.copy(alpha = 0.55f),
                start = c,
                end = Offset(knobCenter.x, knobCenter.y + 3f),
                strokeWidth = knobR * 0.36f,
            )
            drawCircle(Color.Black.copy(alpha = 0.48f), knobR * 1.04f, Offset(knobCenter.x, knobCenter.y + 4f))

            // Thumbstick cap
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        lerp(style.dpadBgTop, Color.White, 0.22f),
                        style.dpadBgTop,
                        style.dpadBgBottom,
                    ),
                    center = Offset(knobCenter.x - knobR * 0.26f, knobCenter.y - knobR * 0.28f),
                    radius = knobR * 1.3f,
                ),
                radius = knobR,
                center = knobCenter,
            )
            drawCircle(
                color = lerp(style.dpadBorder.copy(alpha = 0.72f), style.glow, glowAnim),
                radius = knobR,
                center = knobCenter,
                style = Stroke(width = 2.0f),
            )
        }

        if (centerLabel.isNotEmpty()) {
            Text(
                text = centerLabel,
                color = style.labelColor.copy(alpha = 0.75f),
                fontFamily = WatermelonMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Mode 2: Invisible Floating Stick.
 * Completely invisible at rest; materializes smoothly at the finger touch origin while dragging.
 */
@Composable
internal fun FloatingInvisibleAnalogStick(
    origin: Offset?,
    knobOffset: Offset,
    radiusPx: Float,
    style: SpectrumButtonStyle,
    alpha: Float,
) {
    if (origin == null) return
    val density = LocalDensity.current
    val outerR = radiusPx * 1.12f
    val sizeDp = with(density) { (outerR * 2f).toDp() }
    val effAlpha = (alpha * 0.72f).coerceIn(0.28f, 0.78f)

    Box(
        modifier = Modifier
            .offset { IntOffset((origin.x - outerR).roundToInt(), (origin.y - outerR).roundToInt()) }
            .size(sizeDp),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val r = radiusPx * 0.88f
            drawCircle(
                color = style.dpadBgBottom.copy(alpha = 0.44f * effAlpha),
                radius = r,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = style.glow.copy(alpha = 0.76f * effAlpha),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 2.0f),
            )
            val nubCenter = Offset(cx + knobOffset.x, cy + knobOffset.y)
            val nubR = r * 0.42f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        style.glow.copy(alpha = 0.92f * effAlpha),
                        style.dpadBgTop.copy(alpha = 0.85f * effAlpha),
                    ),
                    center = Offset(nubCenter.x - nubR * 0.25f, nubCenter.y - nubR * 0.25f),
                    radius = nubR * 1.2f,
                ),
                radius = nubR,
                center = nubCenter,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.82f * effAlpha),
                radius = nubR,
                center = nubCenter,
                style = Stroke(width = 1.6f),
            )
        }
    }
}
