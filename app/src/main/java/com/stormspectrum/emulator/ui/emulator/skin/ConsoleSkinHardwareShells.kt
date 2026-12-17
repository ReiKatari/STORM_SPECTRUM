package com.stormspectrum.emulator.ui.emulator.skin

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.min

internal fun DrawScope.drawKempstonJoystickGraphic(
    center: Offset,
    sizePx: Float,
    p: SkinColors,
) {
    val half = sizePx * 0.5f
    rotate(degrees = -12f, pivot = center) {
        // Base box
        drawRoundRect(
            color = Color(0xFF14171F),
            topLeft = Offset(center.x - half * 0.85f, center.y - half * 0.45f),
            size = Size(sizePx * 0.85f, sizePx * 0.65f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = p.bezelOuter.copy(alpha = 0.7f),
            topLeft = Offset(center.x - half * 0.85f, center.y - half * 0.45f),
            size = Size(sizePx * 0.85f, sizePx * 0.65f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 1.4f),
        )
        // Fire button
        drawCircle(
            color = p.secondaryTrim,
            radius = (sizePx * 0.11f).coerceAtLeast(2.5f),
            center = Offset(center.x - half * 0.42f, center.y - half * 0.15f),
        )
        // Stick shaft + ball top
        drawLine(
            color = Color(0xFF94A3B8),
            start = Offset(center.x + half * 0.08f, center.y - half * 0.12f),
            end = Offset(center.x + half * 0.08f, center.y - half * 0.75f),
            strokeWidth = (sizePx * 0.09f).coerceAtLeast(2f),
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = p.accent,
            radius = (sizePx * 0.20f).coerceAtLeast(4f),
            center = Offset(center.x + half * 0.08f, center.y - half * 0.78f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = (sizePx * 0.07f).coerceAtLeast(1.5f),
            center = Offset(center.x + half * 0.02f, center.y - half * 0.84f),
        )
    }
}

internal fun DrawScope.drawHardwareSilhouetteGraphic(
    center: Offset,
    sizePx: Float,
    p: SkinColors,
) {
    val w = sizePx
    val h = sizePx * 0.62f
    rotate(degrees = 12f, pivot = center) {
        val topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f)
        drawRoundRect(
            color = Color(0xFF171B24),
            topLeft = topLeft,
            size = Size(w, h),
            cornerRadius = CornerRadius(5f, 5f),
        )
        drawRoundRect(
            color = p.bezelOuter.copy(alpha = 0.7f),
            topLeft = topLeft,
            size = Size(w, h),
            cornerRadius = CornerRadius(5f, 5f),
            style = Stroke(width = 1.4f),
        )
        // Mini keyboard rows / drive slot depending on system form
        when (p.form) {
            HardwareShellForm.CASSETTE_PLUS2 -> {
                val r = (h * 0.18f).coerceAtLeast(2.5f)
                drawCircle(Color(0xFF94A3B8), radius = r, center = Offset(center.x - w * 0.20f, center.y - h * 0.12f), style = Stroke(1.4f))
                drawCircle(Color(0xFF94A3B8), radius = r, center = Offset(center.x + w * 0.20f, center.y - h * 0.12f), style = Stroke(1.4f))
            }
            HardwareShellForm.FDD_PLUS3, HardwareShellForm.SOVIET_INDUSTRIAL, HardwareShellForm.QL_MICRODRIVE -> {
                drawRoundRect(
                    color = Color(0xFF090B10),
                    topLeft = Offset(topLeft.x + w * 0.14f, topLeft.y + h * 0.22f),
                    size = Size(w * 0.72f, (h * 0.16f).coerceAtLeast(3f)),
                    cornerRadius = CornerRadius(2f, 2f),
                )
                drawCircle(p.powerLed, radius = (h * 0.08f).coerceAtLeast(1.8f), center = Offset(topLeft.x + w * 0.80f, topLeft.y + h * 0.50f))
            }
            else -> Unit
        }
        // Keycap rows
        val keyAreaTop = topLeft.y + h * 0.54f
        val keyW = w * 0.76f
        val keyLeft = topLeft.x + w * 0.12f
        for (row in 0..2) {
            val ry = keyAreaTop + row * (h * 0.13f)
            drawLine(
                color = Color(0xFF64748B),
                start = Offset(keyLeft, ry),
                end = Offset(keyLeft + keyW, ry),
                strokeWidth = (h * 0.07f).coerceAtLeast(1.5f),
            )
        }
    }
}

internal fun DrawScope.drawDiagonalBrandStripes(
    p: SkinColors,
    xStart: Float,
    yBottom: Float,
    stripeW: Float,
    stripeH: Float,
) {
    val colors = when (p.form) {
        HardwareShellForm.NEXT_PRISM -> listOf(Color(0xFF00E5FF), Color(0xFFEC4899), Color(0xFFFACC15), Color(0xFF22C55E))
        HardwareShellForm.SAM_COUPE -> listOf(Color(0xFF3B82F6), Color(0xFFEF4444), Color(0xFFFACC15))
        HardwareShellForm.SOVIET_INDUSTRIAL -> listOf(p.accent, p.secondaryTrim, Color(0xFFE2E8F0))
        else -> listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF00E5FF))
    }
    val yTop = yBottom - stripeH
    colors.forEachIndexed { idx, col ->
        val sx = xStart + idx * (stripeW + 2.5f)
        val path = Path().apply {
            moveTo(sx + stripeH * 0.35f, yTop)
            lineTo(sx + stripeH * 0.35f + stripeW, yTop)
            lineTo(sx + stripeW, yBottom)
            lineTo(sx, yBottom)
            close()
        }
        drawPath(path, col)
    }
}

internal fun DrawScope.drawSpeakerLouvers(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    accent: Color,
) {
    drawRoundRect(
        color = Color(0xFF0D1017),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(5f, 5f),
    )
    val slotStep = 7f
    var y = top + 6f
    while (y < top + height - 5f) {
        drawLine(
            color = Color(0xFF334155),
            start = Offset(left + 4f, y),
            end = Offset(left + width - 4f, y),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round,
        )
        y += slotStep
    }
    drawRoundRect(
        color = accent.copy(alpha = 0.35f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(5f, 5f),
        style = Stroke(width = 1f),
    )
}

internal fun DrawScope.drawNeonPrismEmblem(
    center: Offset,
    radius: Float,
    c1: Color,
    c2: Color,
) {
    val diamond = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(diamond, c1.copy(alpha = 0.20f))
    drawPath(diamond, c1, style = Stroke(width = 2f))
    drawCircle(c2, radius = radius * 0.28f, center = center)
}

internal fun DrawScope.drawHardwareShell(
    p: SkinColors,
    sr: Rect,
) {
    val w = size.width
    val h = size.height
    val isLandscape = w > h

    val holePath = Path().apply {
        addRoundRect(RoundRect(sr, CornerRadius(6f, 6f)))
    }

    clipPath(holePath, clipOp = ClipOp.Difference) {
        // 1. 3D Chassis Body Gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(p.bodyTop, p.bodyBottom),
                startY = 0f,
                endY = h,
            ),
        )

        // 2. Brushed Metallic Sheens
        if (p.metallic) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.09f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.06f),
                        Color.Black.copy(alpha = 0.14f),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                ),
            )
            var y = 6f
            while (y < h) {
                drawLine(
                    color = Color.White.copy(alpha = 0.025f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f,
                )
                y += 4f
            }
        }

        // 3. Translucent PCB traces & Z80 silicon outline
        if (p.translucent) {
            val traceColor = Color.White.copy(alpha = 0.14f)
            val step = (minOf(w, h) * 0.07f).coerceAtLeast(24f)
            var x = step
            while (x < w) {
                drawLine(traceColor, Offset(x, 0f), Offset(x, h * 0.85f), strokeWidth = 1.1f)
                drawCircle(traceColor, radius = 3.2f, center = Offset(x, h * 0.85f))
                x += step * 1.45f
            }
            val chipSize = minOf(w, h) * 0.11f
            drawRoundRect(
                color = Color(0xFF0A0F18).copy(alpha = 0.45f),
                topLeft = Offset(w * 0.10f, h * 0.72f),
                size = Size(chipSize * 1.5f, chipSize * 0.85f),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }

        // 4. Form-specific 3D hardware details
        when (p.form) {
            HardwareShellForm.TOASTRACK_128 -> {
                val finLeft = sr.right + 12f
                val finW = (w - finLeft - 10f).coerceAtLeast(8f)
                var fy = sr.top + 8f
                while (fy < sr.bottom - 8f && finW > 10f) {
                    drawRoundRect(
                        color = Color(0xFF090A0D),
                        topLeft = Offset(finLeft, fy),
                        size = Size(finW, 5f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                    fy += 11f
                }
            }
            HardwareShellForm.CASSETTE_PLUS2 -> {
                val deckTop = if (isLandscape) sr.top + 12f else sr.bottom + 26f
                val deckLeft = if (isLandscape) sr.right + 16f else sr.left + 20f
                val deckW = if (isLandscape) (w - sr.right - 28f).coerceAtLeast(36f) else (sr.width - 40f)
                val deckH = if (isLandscape) (sr.height * 0.55f) else 44f
                if (deckW > 30f && deckTop + deckH < h) {
                    drawRoundRect(
                        color = Color(0xFF1C1F26),
                        topLeft = Offset(deckLeft, deckTop),
                        size = Size(deckW, deckH),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawRoundRect(
                        color = p.bezelOuter,
                        topLeft = Offset(deckLeft, deckTop),
                        size = Size(deckW, deckH),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(width = 1.5f),
                    )
                    val reelR = (minOf(deckW, deckH) * 0.22f).coerceIn(5f, 12f)
                    val cy = deckTop + deckH * 0.5f
                    drawCircle(Color(0xFF9CA3AF), radius = reelR, center = Offset(deckLeft + deckW * 0.34f, cy), style = Stroke(2f))
                    drawCircle(Color(0xFF9CA3AF), radius = reelR, center = Offset(deckLeft + deckW * 0.66f, cy), style = Stroke(2f))
                }
            }
            HardwareShellForm.FDD_PLUS3, HardwareShellForm.SOVIET_INDUSTRIAL -> {
                val slotW = (sr.width * 0.34f).coerceAtLeast(60f)
                val slotX = sr.right - slotW - 8f
                val slotY = (sr.bottom + 24f).coerceAtMost(h - 24f)
                drawRoundRect(
                    color = Color(0xFF0A0C10),
                    topLeft = Offset(slotX, slotY),
                    size = Size(slotW, 10f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                drawCircle(color = p.accent, radius = 3.5f, center = Offset(slotX - 10f, slotY + 5f))
            }
            HardwareShellForm.QL_MICRODRIVE -> {
                val mdW = (sr.width * 0.22f).coerceAtLeast(34f)
                val mdY = (sr.bottom + 22f).coerceAtMost(h - 20f)
                drawRoundRect(Color(0xFF090A0D), Offset(sr.center.x - mdW - 6f, mdY), Size(mdW, 8f), CornerRadius(2f, 2f))
                drawRoundRect(Color(0xFF090A0D), Offset(sr.center.x + 6f, mdY), Size(mdW, 8f), CornerRadius(2f, 2f))
            }
            HardwareShellForm.AURORA_NEON -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(p.accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(w * 0.5f, sr.center.y),
                        radius = maxOf(w, h) * 0.65f,
                    ),
                )
            }
            else -> Unit
        }

        // 5. Top chassis edge highlight + bottom shadow
        drawLine(
            color = Color.White.copy(alpha = if (p.isDark) 0.16f else 0.45f),
            start = Offset(0f, 1.5f),
            end = Offset(w, 1.5f),
            strokeWidth = 3f,
        )
        drawLine(
            color = Color.Black.copy(alpha = 0.40f),
            start = Offset(0f, h - 2f),
            end = Offset(w, h - 2f),
            strokeWidth = 4f,
        )

        // 6. Outer & Inner CRT/Display Bezel Frame
        val padX = (w * 0.048f).coerceIn(14f, 36f)
        val padTop = (h * 0.028f).coerceIn(10f, 24f)
        val padBot = (h * 0.068f).coerceIn(22f, 50f)
        val bezelRect = Rect(
            left = (sr.left - padX).coerceAtLeast(6f),
            top = (sr.top - padTop).coerceAtLeast(6f),
            right = (sr.right + padX).coerceAtMost(w - 6f),
            bottom = (sr.bottom + padBot).coerceAtMost(h - 6f),
        )
        val bezelRadius = if (p.form == HardwareShellForm.AURORA_NEON) 18f else 14f

        drawRoundRect(
            color = p.bezelOuter,
            topLeft = Offset(bezelRect.left - 2f, bezelRect.top - 2f),
            size = Size(bezelRect.width + 4f, bezelRect.height + 4f),
            cornerRadius = CornerRadius(bezelRadius + 2f, bezelRadius + 2f),
            style = Stroke(width = 2.4f),
        )
        drawRoundRect(
            color = p.bezelInner,
            topLeft = Offset(bezelRect.left, bezelRect.top),
            size = Size(bezelRect.width, bezelRect.height),
            cornerRadius = CornerRadius(bezelRadius, bezelRadius),
        )
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.80f),
            topLeft = Offset(sr.left - 3f, sr.top - 3f),
            size = Size(sr.width + 6f, sr.height + 6f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 4f),
        )

        // 7. Signature Sinclair 4-Color Diagonal Rainbow Stripe
        if (p.rainbowStripe) {
            val rainbow = if (p.form == HardwareShellForm.NEXT_PRISM) {
                listOf(Color(0xFF00E5FF), Color(0xFFEC4899), Color(0xFFFACC15), Color(0xFF22C55E))
            } else if (p.form == HardwareShellForm.SAM_COUPE) {
                listOf(Color(0xFF3B82F6), Color(0xFFEF4444), Color(0xFFFACC15))
            } else {
                listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF00E5FF))
            }
            val stripeW = (padBot * 0.24f).coerceIn(5f, 11f)
            val baseX = bezelRect.right - 20f - rainbow.size * (stripeW + 2f)
            val yTop = bezelRect.bottom - padBot + 4f
            val yBot = bezelRect.bottom - 4f
            rainbow.forEachIndexed { idx, col ->
                val sx = baseX + idx * (stripeW + 2f)
                val stripe = Path().apply {
                    moveTo(sx + 8f, yTop)
                    lineTo(sx + 8f + stripeW, yTop)
                    lineTo(sx + stripeW, yBot)
                    lineTo(sx, yBot)
                    close()
                }
                drawPath(stripe, col)
            }
        }

        // 8. Power LED indicator
        val ledX = bezelRect.left + (padX * 0.55f).coerceAtLeast(14f)
        val ledY = sr.top + sr.height * 0.22f
        drawCircle(color = p.powerLed.copy(alpha = 0.30f), radius = 8f, center = Offset(ledX, ledY))
        drawCircle(color = p.powerLed, radius = 3.5f, center = Offset(ledX, ledY))

        // 9. Bottom Brand & Submodel Nameplate
        val textSizePx = (padBot * 0.36f).coerceIn(10f, 18f)
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.brandText.toArgb()
                textSize = textSizePx
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.08f
                textAlign = if (p.rainbowStripe) Paint.Align.LEFT else Paint.Align.CENTER
            }
            val ty = bezelRect.bottom - (padBot * 0.38f)
            val tx = if (p.rainbowStripe) bezelRect.left + 16f else bezelRect.center.x
            // Text-free studio hardware finish (zero baked brand text)
        }

        // 10. Stereo speaker grille dots on lower corners (in portrait)
        if (!isLandscape && h - bezelRect.bottom > 56f) {
            val spX = w - 26f
            val spY = h - 30f
            for (r in 0..2) {
                for (c in 0..2) {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.45f),
                        radius = 2.0f,
                        center = Offset(spX - c * 7f, spY - r * 7f),
                    )
                }
            }
        }

        // 11. Aurora neon outer glow
        if (p.form == HardwareShellForm.AURORA_NEON) {
            drawRoundRect(
                brush = Brush.linearGradient(listOf(p.accent, p.secondaryTrim, p.accent)),
                topLeft = Offset(bezelRect.left - 1f, bezelRect.top - 1f),
                size = Size(bezelRect.width + 2f, bezelRect.height + 2f),
                cornerRadius = CornerRadius(bezelRadius + 1f, bezelRadius + 1f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round),
            )
        }
    }
}
