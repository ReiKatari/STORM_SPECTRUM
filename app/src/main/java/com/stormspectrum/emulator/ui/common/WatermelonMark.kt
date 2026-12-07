package com.stormspectrum.emulator.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun WatermelonMark(
    modifier: Modifier = Modifier,
    height: Dp = 24.dp,
) {
    Canvas(modifier = modifier.size(width = height * 22f / 24f, height = height)) {
        val u = size.width / 24f
        val fullW = 24f * u
        val fullH = 22f * u
        val topOffset = (size.height - fullH) / 2f

        translate(top = topOffset) {
            val shellBrush = Brush.linearGradient(
                colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF090D16)),
                start = Offset(0f, 0f),
                end = Offset(fullW, fullH),
            )
            // ZX Spectrum Wedge Computer Case
            drawRoundRect(
                brush = shellBrush,
                topLeft = Offset(0.6f * u, 1.0f * u),
                size = Size(fullW - 1.2f * u, fullH - 2.0f * u),
                cornerRadius = CornerRadius(2.4f * u, 2.4f * u),
            )
            drawRoundRect(
                color = Color(0xFF475569),
                topLeft = Offset(0.6f * u, 1.0f * u),
                size = Size(fullW - 1.2f * u, fullH - 2.0f * u),
                cornerRadius = CornerRadius(2.4f * u, 2.4f * u),
                style = Stroke(width = 0.75f * u),
            )

            // Iconic 4-Color Spectrum Diagonal Rainbow Ribbon (Red, Yellow, Green, Cyan)
            val rainbowColors = listOf(
                Color(0xFFEF4444),
                Color(0xFFFACC15),
                Color(0xFF22C55E),
                Color(0xFF00E5FF),
            )
            rainbowColors.forEachIndexed { idx, col ->
                val sx = (15.0f + idx * 1.6f) * u
                val stripe = Path().apply {
                    moveTo(sx, 1.2f * u)
                    lineTo(sx + 1.35f * u, 1.2f * u)
                    lineTo(sx - 2.5f * u, 8.2f * u)
                    lineTo(sx - 3.85f * u, 8.2f * u)
                    close()
                }
                drawPath(stripe, col)
            }

            // Recessed CRT Display / Status Plate
            drawRoundRect(
                color = Color(0xFF050811),
                topLeft = Offset(2.4f * u, 2.8f * u),
                size = Size(10.5f * u, 6.2f * u),
                cornerRadius = CornerRadius(1.1f * u, 1.1f * u),
            )
            drawRoundRect(
                color = Color(0xFFA855F7),
                topLeft = Offset(2.4f * u, 2.8f * u),
                size = Size(10.5f * u, 6.2f * u),
                cornerRadius = CornerRadius(1.1f * u, 1.1f * u),
                style = Stroke(width = 0.6f * u),
            )

            // Rubber-Key Matrix Rows
            val keyW = 1.65f * u
            val keyH = 1.6f * u
            for (row in 0..3) {
                val y = 10.4f * u + row * 2.2f * u
                val cols = if (row == 3) 8 else 10
                for (col in 0 until cols) {
                    val x = 2.2f * u + col * 2.0f * u
                    val keyCol = if (row == 3 && (col == 0 || col == cols - 1)) Color(0xFFDC2626) else Color(0xFF334155)
                    drawRoundRect(
                        color = keyCol,
                        topLeft = Offset(x, y),
                        size = Size(if (row == 3 && col == 4) keyW * 2.2f else keyW, keyH),
                        cornerRadius = CornerRadius(0.35f * u, 0.35f * u),
                    )
                }
            }
        }
    }
}
