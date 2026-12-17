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

internal fun DrawScope.drawStudioBezel(
    skinId: SpectrumSkinId,
    p: SkinColors,
    sr: Rect,
) {
    val w = size.width
    val h = size.height
    val isLandscape = w > h

    val holePath = Path().apply {
        addRoundRect(RoundRect(sr, CornerRadius(4f, 4f)))
    }

    clipPath(holePath, clipOp = ClipOp.Difference) {
        when (skinId.bezelStyle) {
            StudioBezelStyle.HARDWARE -> drawStudioHardwareBezel(p, sr, w, h, isLandscape)
            StudioBezelStyle.CRT_ARCADE -> drawStudioCrtArcadeBezel(p, sr, w, h, isLandscape)
            StudioBezelStyle.NEON_PILLAR -> drawStudioNeonPillarBezel(p, sr, w, h, isLandscape)
            StudioBezelStyle.NONE -> drawHardwareShell(p, sr)
        }
    }
}

private fun DrawScope.drawStudioHardwareBezel(
    p: SkinColors,
    sr: Rect,
    w: Float,
    h: Float,
    isLandscape: Boolean,
) {
    // Base brushed metallic / chassis gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.bodyTop, p.bodyBottom, Color(0xFF06080D)),
            startY = 0f,
            endY = h,
        ),
    )

    // Subtle metallic horizontal brush texture
    var by = 4f
    while (by < h) {
        drawLine(
            color = Color.White.copy(alpha = if (p.isDark) 0.018f else 0.04f),
            start = Offset(0f, by),
            end = Offset(w, by),
            strokeWidth = 1f,
        )
        by += 5f
    }

    // Crisp recessed viewport bezel frame
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.85f),
        topLeft = Offset(sr.left - 4f, sr.top - 4f),
        size = Size(sr.width + 8f, sr.height + 8f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 4f),
    )
    drawRoundRect(
        color = p.bezelOuter.copy(alpha = 0.72f),
        topLeft = Offset(sr.left - 5.5f, sr.top - 5.5f),
        size = Size(sr.width + 11f, sr.height + 11f),
        cornerRadius = CornerRadius(7f, 7f),
        style = Stroke(width = 1.6f),
    )

    if (isLandscape) {
        val leftW = sr.left
        val rightW = w - sr.right

        // Inner vertical accent rails along viewport edges
        if (leftW > 12f) {
            drawLine(
                brush = Brush.verticalGradient(listOf(p.accent.copy(alpha = 0.15f), p.accent, p.secondaryTrim, p.accent.copy(alpha = 0.15f))),
                start = Offset(sr.left - 8f, 8f),
                end = Offset(sr.left - 8f, h - 8f),
                strokeWidth = 2.2f,
            )
        }
        if (rightW > 12f) {
            drawLine(
                brush = Brush.verticalGradient(listOf(p.secondaryTrim.copy(alpha = 0.15f), p.secondaryTrim, p.accent, p.secondaryTrim.copy(alpha = 0.15f))),
                start = Offset(sr.right + 8f, 8f),
                end = Offset(sr.right + 8f, h - 8f),
                strokeWidth = 2.2f,
            )
        }

        // Left Side Pillar: Kempston Joystick + Glossy Vertical Nameplate + Power LED + Rainbow Accent
        if (leftW >= 28f) {
            val lcx = (leftW - 8f) * 0.5f

            // Angled Kempston Joystick illustration in upper-mid left pillar
            if (leftW >= 46f && h >= 120f) {
                val joyCenter = Offset(lcx, h * 0.25f)
                val joySize = (minOf(leftW * 0.68f, h * 0.24f)).coerceIn(22f, 74f)
                drawKempstonJoystickGraphic(joyCenter, joySize, p)
            }

            // Glossy vertical metallic nameplate
            val plateW = (leftW * 0.62f).coerceIn(16f, 44f)
            val plateH = (h * 0.38f).coerceIn(50f, 200f)
            val plateLeft = lcx - plateW * 0.5f
            val plateTop = h * 0.44f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF1F2430), Color(0xFF3A4254), Color(0xFF161A23)),
                    startX = plateLeft,
                    endX = plateLeft + plateW,
                ),
                topLeft = Offset(plateLeft, plateTop),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawRoundRect(
                color = p.accent.copy(alpha = 0.55f),
                topLeft = Offset(plateLeft, plateTop),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 1.2f),
            )

            // Power LED above plate
            drawCircle(p.powerLed.copy(alpha = 0.30f), radius = 7f, center = Offset(lcx, plateTop - 14f))
            drawCircle(p.powerLed, radius = 3.2f, center = Offset(lcx, plateTop - 14f))

            // Vertical rotated nameplate text
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.rotate(-90f, lcx, plateTop + plateH * 0.5f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.White.toArgb()
                    textSize = (plateW * 0.44f).coerceIn(8f, 16f)
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    letterSpacing = 0.08f
                    textAlign = Paint.Align.CENTER
                }
                // Text-free studio hardware finish (zero baked brand text)
                nc.restore()
            }

            // Diagonal rainbow / brand stripe near bottom of left pillar
            drawDiagonalBrandStripes(
                p = p,
                xStart = 10f,
                yBottom = h - 14f,
                stripeW = (leftW * 0.08f).coerceIn(4f, 9f),
                stripeH = (h * 0.08f).coerceIn(14f, 34f),
            )
        }

        // Right Side Pillar: Angled Hardware Chassis / Media Silhouette + Vertical Nameplate + Rainbow Accent
        if (rightW >= 28f) {
            val rcx = sr.right + 8f + (rightW - 8f) * 0.5f

            if (rightW >= 46f && h >= 120f) {
                val hwCenter = Offset(rcx, h * 0.25f)
                val hwSize = (minOf(rightW * 0.72f, h * 0.24f)).coerceIn(24f, 80f)
                drawHardwareSilhouetteGraphic(hwCenter, hwSize, p)
            }

            // Vertical metallic submodel badge
            val plateW = (rightW * 0.60f).coerceIn(16f, 42f)
            val plateH = (h * 0.36f).coerceIn(50f, 190f)
            val plateLeft = rcx - plateW * 0.5f
            val plateTop = h * 0.45f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF161A23), Color(0xFF333B4C), Color(0xFF1A1E28)),
                    startX = plateLeft,
                    endX = plateLeft + plateW,
                ),
                topLeft = Offset(plateLeft, plateTop),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawRoundRect(
                color = p.secondaryTrim.copy(alpha = 0.55f),
                topLeft = Offset(plateLeft, plateTop),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 1.2f),
            )

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.rotate(90f, rcx, plateTop + plateH * 0.5f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color(0xFFE2E8F0).toArgb()
                    textSize = (plateW * 0.40f).coerceIn(8f, 14f)
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    letterSpacing = 0.10f
                    textAlign = Paint.Align.CENTER
                }
                // Text-free studio hardware finish (zero baked brand text)
                nc.restore()
            }

            drawDiagonalBrandStripes(
                p = p,
                xStart = (sr.right + 14f).coerceAtMost(w - 44f),
                yBottom = h - 14f,
                stripeW = (rightW * 0.08f).coerceIn(4f, 9f),
                stripeH = (h * 0.08f).coerceIn(14f, 34f),
            )
        }
    } else {
        // Portrait Mode: Top Marquee Header + Narrow Side Rails + Bottom Console Control Deck Strip
        val headerH = (sr.top - 6f).coerceAtLeast(18f)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF11151E), Color(0xFF232A38), Color(0xFF10131B)),
                startY = 0f,
                endY = headerH,
            ),
            topLeft = Offset.Zero,
            size = Size(w, headerH),
        )
        drawLine(p.accent, Offset(10f, headerH - 1.5f), Offset(w - 10f, headerH - 1.5f), strokeWidth = 2f)

        // Power LED & Marquee title
        val ledY = headerH * 0.52f
        drawCircle(p.powerLed.copy(alpha = 0.32f), radius = 6.5f, center = Offset(18f, ledY))
        drawCircle(p.powerLed, radius = 3f, center = Offset(18f, ledY))

        drawDiagonalBrandStripes(
            p = p,
            xStart = (w - 58f).coerceAtLeast(w * 0.65f),
            yBottom = headerH - 4f,
            stripeW = 6f,
            stripeH = (headerH * 0.58f).coerceIn(12f, 26f),
        )

        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.White.toArgb()
                textSize = (headerH * 0.38f).coerceIn(10f, 17f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.06f
                textAlign = Paint.Align.LEFT
            }
            // Text-free studio hardware finish (zero baked brand text)
        }

        // Narrow side edge accent pinstripes
        if (sr.left > 8f) {
            drawLine(p.accent.copy(alpha = 0.7f), Offset(sr.left - 4f, sr.top), Offset(sr.left - 4f, sr.bottom), strokeWidth = 1.6f)
        }
        if (w - sr.right > 8f) {
            drawLine(p.secondaryTrim.copy(alpha = 0.7f), Offset(sr.right + 4f, sr.top), Offset(sr.right + 4f, sr.bottom), strokeWidth = 1.6f)
        }

        // Bottom Console Control Deck Strip right below viewport
        val deckTop = sr.bottom + 6f
        val deckH = (h - deckTop).coerceAtMost(56f)
        if (deckH >= 20f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF202634), Color(0xFF121620), Color(0xFF07090E)),
                    startY = deckTop,
                    endY = deckTop + deckH,
                ),
                topLeft = Offset(0f, deckTop),
                size = Size(w, deckH),
            )
            drawLine(p.bezelOuter.copy(alpha = 0.5f), Offset(0f, deckTop), Offset(w, deckTop), strokeWidth = 1.4f)

            // Left mini joystick icon + Center subtitle badge + Right speaker slots
            val iconR = (deckH * 0.30f).coerceIn(6f, 14f)
            drawKempstonJoystickGraphic(Offset(sr.left + iconR + 10f, deckTop + deckH * 0.5f), iconR * 2f, p)
            drawHardwareSilhouetteGraphic(Offset(sr.right - iconR - 10f, deckTop + deckH * 0.5f), iconR * 2.1f, p)

            drawIntoCanvas { canvas ->
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color(0xFFCBD5E1).toArgb()
                    textSize = (deckH * 0.30f).coerceIn(8.5f, 12.5f)
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    letterSpacing = 0.10f
                    textAlign = Paint.Align.CENTER
                }
                // Text-free studio hardware finish (zero baked brand text)
            }
        }
    }
}

private fun DrawScope.drawStudioCrtArcadeBezel(
    p: SkinColors,
    sr: Rect,
    w: Float,
    h: Float,
    isLandscape: Boolean,
) {
    // Curved dark graphite monitor casing
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF2A2F3A), Color(0xFF14171F), Color(0xFF090B0F)),
            center = sr.center,
            radius = maxOf(w, h) * 0.85f,
        ),
    )

    // Outer recessed monitor bezel ring
    val padX = if (isLandscape) (sr.left * 0.25f).coerceIn(8f, 22f) else 10f
    val padY = if (isLandscape) 8f else (sr.top * 0.22f).coerceIn(8f, 20f)
    val monitorRect = Rect(
        left = (sr.left - padX).coerceAtLeast(4f),
        top = (sr.top - padY).coerceAtLeast(4f),
        right = (sr.right + padX).coerceAtMost(w - 4f),
        bottom = (sr.bottom + padY).coerceAtMost(h - 4f),
    )
    drawRoundRect(
        color = Color(0xFF0B0D12),
        topLeft = monitorRect.topLeft,
        size = monitorRect.size,
        cornerRadius = CornerRadius(18f, 18f),
        style = Stroke(width = 4f),
    )
    drawRoundRect(
        color = Color(0xFF475569).copy(alpha = 0.55f),
        topLeft = Offset(monitorRect.left - 2f, monitorRect.top - 2f),
        size = Size(monitorRect.width + 4f, monitorRect.height + 4f),
        cornerRadius = CornerRadius(20f, 20f),
        style = Stroke(width = 1.5f),
    )

    // Inner glass specular corner highlight
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.White.copy(alpha = 0.06f)),
            start = sr.topLeft,
            end = sr.bottomRight,
        ),
        topLeft = Offset(sr.left - 4f, sr.top - 4f),
        size = Size(sr.width + 8f, sr.height + 8f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 3.5f),
    )

    if (isLandscape) {
        val leftW = sr.left
        val rightW = w - sr.right

        // Louvered speaker grilles on left & right pillars
        if (leftW >= 30f) {
            drawSpeakerLouvers(
                left = 10f,
                top = h * 0.22f,
                width = (leftW - 24f).coerceAtLeast(12f),
                height = h * 0.42f,
                accent = p.accent,
            )
            // Power LED + CRT badge at bottom left
            val ledCenter = Offset(leftW * 0.5f, h * 0.76f)
            drawCircle(p.powerLed.copy(alpha = 0.32f), radius = 8f, center = ledCenter)
            drawCircle(p.powerLed, radius = 3.5f, center = ledCenter)
            drawIntoCanvas { canvas ->
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color(0xFFCBD5E1).toArgb()
                    textSize = (leftW * 0.14f).coerceIn(7f, 11f)
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                // Text-free studio hardware finish (zero baked brand text)
            }
        }
        if (rightW >= 30f) {
            drawSpeakerLouvers(
                left = sr.right + 14f,
                top = h * 0.22f,
                width = (rightW - 24f).coerceAtLeast(12f),
                height = h * 0.42f,
                accent = p.secondaryTrim,
            )
            // Two rotary CRT control dials (V-HOLD / BRIGHT)
            val rcx = sr.right + rightW * 0.5f
            val dialR = (rightW * 0.14f).coerceIn(6f, 14f)
            for (dy in listOf(h * 0.74f, h * 0.86f)) {
                drawCircle(Color(0xFF0A0C10), radius = dialR + 2f, center = Offset(rcx, dy))
                drawCircle(Color(0xFF334155), radius = dialR, center = Offset(rcx, dy))
                drawLine(p.accent, Offset(rcx, dy), Offset(rcx + dialR * 0.6f, dy - dialR * 0.5f), strokeWidth = 2f)
            }
        }
    } else {
        // Portrait: CRT monitor top badge + bottom louvered grille bar
        val headerH = (sr.top - 4f).coerceAtLeast(16f)
        drawCircle(p.powerLed.copy(alpha = 0.30f), radius = 6f, center = Offset(20f, headerH * 0.5f))
        drawCircle(p.powerLed, radius = 2.8f, center = Offset(20f, headerH * 0.5f))
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color(0xFFE2E8F0).toArgb()
                textSize = (headerH * 0.34f).coerceIn(9f, 15f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                letterSpacing = 0.08f
                textAlign = Paint.Align.CENTER
            }
            // Text-free studio hardware finish (zero baked brand text)
        }

        val deckTop = sr.bottom + 8f
        val deckH = (h - deckTop).coerceAtMost(48f)
        if (deckH >= 18f) {
            drawSpeakerLouvers(
                left = sr.left + 8f,
                top = deckTop + 6f,
                width = (sr.width * 0.32f).coerceAtLeast(30f),
                height = deckH - 12f,
                accent = p.accent,
            )
            drawSpeakerLouvers(
                left = sr.right - (sr.width * 0.32f).coerceAtLeast(30f) - 8f,
                top = deckTop + 6f,
                width = (sr.width * 0.32f).coerceAtLeast(30f),
                height = deckH - 12f,
                accent = p.secondaryTrim,
            )
        }
    }
}

private fun DrawScope.drawStudioNeonPillarBezel(
    p: SkinColors,
    sr: Rect,
    w: Float,
    h: Float,
    isLandscape: Boolean,
) {
    // Deep obsidian carbon background
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF060812), Color(0xFF0B1122), Color(0xFF05070E)),
            startY = 0f,
            endY = h,
        ),
    )

    // Subtle cyber grid lines
    val gridStep = 28f
    var gx = gridStep
    while (gx < w) {
        drawLine(p.accent.copy(alpha = 0.05f), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
        gx += gridStep
    }
    var gy = gridStep
    while (gy < h) {
        drawLine(p.secondaryTrim.copy(alpha = 0.045f), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
        gy += gridStep
    }

    // Dual neon border bloom around viewport
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.accent, p.secondaryTrim, p.accent)),
        topLeft = Offset(sr.left - 3f, sr.top - 3f),
        size = Size(sr.width + 6f, sr.height + 6f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 2.8f),
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.accent.copy(alpha = 0.25f), p.secondaryTrim.copy(alpha = 0.25f))),
        topLeft = Offset(sr.left - 8f, sr.top - 8f),
        size = Size(sr.width + 16f, sr.height + 16f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 5f),
    )

    if (isLandscape) {
        val leftW = sr.left
        val rightW = w - sr.right

        // Dual glowing vertical accent rails
        if (leftW >= 20f) {
            drawLine(p.accent, Offset(10f, 16f), Offset(10f, h - 16f), strokeWidth = 2.5f)
            drawLine(p.secondaryTrim, Offset(sr.left - 12f, 16f), Offset(sr.left - 12f, h - 16f), strokeWidth = 2f)

            // Vector diamond / Z80 prism emblem
            val cx = leftW * 0.5f
            val r = (leftW * 0.24f).coerceIn(8f, 24f)
            drawNeonPrismEmblem(Offset(cx, h * 0.22f), r, p.accent, p.secondaryTrim)

            // Vertical neon title
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.rotate(-90f, cx, h * 0.62f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.accent.toArgb()
                    textSize = (leftW * 0.24f).coerceIn(8f, 15f)
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    letterSpacing = 0.14f
                    textAlign = Paint.Align.CENTER
                }
                // Text-free studio hardware finish (zero baked brand text)
                nc.restore()
            }
        }
        if (rightW >= 20f) {
            drawLine(p.secondaryTrim, Offset(w - 10f, 16f), Offset(w - 10f, h - 16f), strokeWidth = 2.5f)
            drawLine(p.accent, Offset(sr.right + 12f, 16f), Offset(sr.right + 12f, h - 16f), strokeWidth = 2f)

            val cx = sr.right + rightW * 0.5f
            val r = (rightW * 0.24f).coerceIn(8f, 24f)
            drawNeonPrismEmblem(Offset(cx, h * 0.22f), r, p.secondaryTrim, p.accent)

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.rotate(90f, cx, h * 0.62f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color(0xFFE2E8F0).toArgb()
                    textSize = (rightW * 0.20f).coerceIn(8f, 13f)
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    letterSpacing = 0.12f
                    textAlign = Paint.Align.CENTER
                }
                // Text-free studio hardware finish (zero baked brand text)
                nc.restore()
            }
        }
    } else {
        // Portrait: Neon marquee header + bottom glowing rail
        val headerH = (sr.top - 6f).coerceAtLeast(18f)
        drawNeonPrismEmblem(Offset(22f, headerH * 0.5f), (headerH * 0.28f).coerceIn(6f, 13f), p.accent, p.secondaryTrim)
        drawNeonPrismEmblem(Offset(w - 22f, headerH * 0.5f), (headerH * 0.28f).coerceIn(6f, 13f), p.secondaryTrim, p.accent)
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.accent.toArgb()
                textSize = (headerH * 0.36f).coerceIn(10f, 16f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.12f
                textAlign = Paint.Align.CENTER
            }
            // Text-free studio hardware finish (zero baked brand text)
        }
        val barY = (sr.bottom + 14f).coerceAtMost(h - 8f)
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, p.accent, p.secondaryTrim, Color.Transparent)),
            start = Offset(12f, barY),
            end = Offset(w - 12f, barY),
            strokeWidth = 2.5f,
        )
    }
}

