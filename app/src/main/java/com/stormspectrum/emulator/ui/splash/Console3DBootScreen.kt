package com.stormspectrum.emulator.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.ui.common.stormAllSystemBarsPadding
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import kotlinx.coroutines.delay

@Composable
fun Console3DBootScreen(
    statusText: String = stringResource(R.string.boot_initializing),
    onFinished: () -> Unit,
) {
    val revealAnim = remember { Animatable(0f) }
    val fadeOutAnim = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        revealAnim.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
        delay(850)
        fadeOutAnim.animateTo(0f, animationSpec = tween(320, easing = FastOutSlowInEasing))
        onFinished()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "spectrum_3d_boot")
    val spinY by infiniteTransition.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "spin_y",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF141B30), Color(0xFF070A12)),
                ),
            )
            .alpha(fadeOutAnim.value)
            .stormAllSystemBarsPadding()
            .clickable(onClick = onFinished),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.padding(24.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(210.dp)
                    .graphicsLayer {
                        rotationY = spinY
                        rotationX = 8f
                        cameraDistance = 12f * density
                        scaleX = 0.85f + 0.15f * revealAnim.value
                        scaleY = 0.85f + 0.15f * revealAnim.value
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // 3D ZX Spectrum Wedge Chassis
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFF282C37), Color(0xFF12141B), Color(0xFF08090D)),
                        ),
                        topLeft = Offset(w * 0.08f, h * 0.16f),
                        size = Size(w * 0.84f, h * 0.68f),
                        cornerRadius = CornerRadius(18f, 18f),
                    )
                    drawRoundRect(
                        color = Color(0xFF64748B),
                        topLeft = Offset(w * 0.08f, h * 0.16f),
                        size = Size(w * 0.84f, h * 0.68f),
                        cornerRadius = CornerRadius(18f, 18f),
                        style = Stroke(width = 2.5f),
                    )
                    // 4-Color Sinclair Rainbow Diagonal Ribbon
                    val stripes = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF00E5FF))
                    stripes.forEachIndexed { idx, col ->
                        val sx = w * (0.58f + idx * 0.068f)
                        val p = Path().apply {
                            moveTo(sx, h * 0.17f)
                            lineTo(sx + w * 0.055f, h * 0.17f)
                            lineTo(sx - w * 0.12f, h * 0.83f)
                            lineTo(sx - w * 0.175f, h * 0.83f)
                            close()
                        }
                        drawPath(p, col)
                    }
                    // Rubber keys simulation
                    for (r in 0..3) {
                        val y = h * (0.44f + r * 0.088f)
                        val count = if (r == 3) 8 else 10
                        for (c in 0 until count) {
                            val x = w * (0.13f + c * 0.072f)
                            drawRoundRect(
                                color = if (r == 3 && (c == 0 || c == count - 1)) Color(0xFFEF4444) else Color(0xFF334155),
                                topLeft = Offset(x, y),
                                size = Size(w * 0.056f, h * 0.056f),
                                cornerRadius = CornerRadius(4f, 4f),
                            )
                        }
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "STORM SPECTRUM",
                    color = Color.White,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    letterSpacing = 2.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "(C) 1982 SINCLAIR RESEARCH / STORM-COMPILER Z80",
                    color = Color(0xFF00E5FF),
                    fontFamily = WatermelonMono,
                    fontSize = 10.sp,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(240.dp),
            ) {
                LinearProgressIndicator(
                    color = Color(0xFF00E5FF),
                    backgroundColor = Color(0xFF1E293B),
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = statusText,
                    color = Color(0xFF94A3B8),
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                )
            }
        }
    }
}
