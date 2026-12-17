package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.ScreenRectConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.ui.emulator.skin.computeGameViewportRect
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlin.math.roundToInt

@Composable
internal fun LiveMiniScreenPreviewCard(
    containerW: Float,
    containerH: Float,
    system: SpectrumSystem,
    skinId: SpectrumSkinId,
    screenCfg: ScreenRectConfig,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.layout_preview_label),
                color = colors.text2,
                fontFamily = SpaceGrotesk,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${(screenCfg.widthFraction * 100).roundToInt()}%x${(screenCfg.heightFraction * 100).roundToInt()}% | ${screenCfg.rotationDeg}°",
                color = colors.green,
                fontFamily = WatermelonMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF05070E))
                .border(1.dp, colors.line, RoundedCornerShape(8.dp)),
        ) {
            val deviceAspect = (containerW / containerH).coerceIn(0.35f, 2.8f)
            var frameH = (size.height - 12f).coerceAtLeast(24f)
            var frameW = frameH * deviceAspect
            val maxFrameW = (size.width - 12f).coerceAtLeast(24f)
            if (frameW > maxFrameW) {
                frameW = maxFrameW
                frameH = frameW / deviceAspect
            }
            val frameLeft = (size.width - frameW) / 2f
            val frameTop = (size.height - frameH) / 2f

            drawRect(
                color = Color(0xFF0B1120),
                topLeft = Offset(frameLeft, frameTop),
                size = Size(frameW, frameH),
            )
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            drawLine(
                color = colors.line.copy(alpha = 0.6f),
                start = Offset(frameLeft + frameW / 2f, frameTop),
                end = Offset(frameLeft + frameW / 2f, frameTop + frameH),
                strokeWidth = 1f,
                pathEffect = dash,
            )
            drawLine(
                color = colors.line.copy(alpha = 0.6f),
                start = Offset(frameLeft, frameTop + frameH / 2f),
                end = Offset(frameLeft + frameW, frameTop + frameH / 2f),
                strokeWidth = 1f,
                pathEffect = dash,
            )

            val miniRect = computeGameViewportRect(
                containerW = frameW.roundToInt().coerceAtLeast(1),
                containerH = frameH.roundToInt().coerceAtLeast(1),
                system = system,
                skinId = skinId,
                aspectMode = screenCfg.aspectMode,
                nativeW = system.defaultWidth,
                nativeH = system.defaultHeight,
                customScreen = screenCfg,
            )
            val mLeft = frameLeft + miniRect.left
            val mTop = frameTop + miniRect.top
            val mW = miniRect.width.coerceAtLeast(6f)
            val mH = miniRect.height.coerceAtLeast(6f)
            drawRect(
                color = colors.green.copy(alpha = 0.28f),
                topLeft = Offset(mLeft, mTop),
                size = Size(mW, mH),
            )
            drawRect(
                color = colors.green,
                topLeft = Offset(mLeft, mTop),
                size = Size(mW, mH),
                style = Stroke(width = 2f),
            )
            val center = Offset(mLeft + mW / 2f, mTop + mH / 2f)
            val markerSpan = (minOf(mW, mH) * 0.28f).coerceAtLeast(4f)
            rotate(degrees = screenCfg.rotationDeg.toFloat(), pivot = center) {
                drawLine(
                    color = colors.green,
                    start = Offset(center.x - markerSpan, center.y - markerSpan * 0.55f),
                    end = Offset(center.x + markerSpan, center.y - markerSpan * 0.55f),
                    strokeWidth = 2.5f,
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.5f,
                    center = Offset(center.x, center.y - markerSpan * 0.55f),
                )
            }
            drawRect(
                color = colors.line,
                topLeft = Offset(frameLeft, frameTop),
                size = Size(frameW, frameH),
                style = Stroke(width = 1f),
            )
        }
    }
}

@Composable
internal fun EditorSwitchCard(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = watermelon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = colors.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp),
        )
        StormDsSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
internal fun QuickToggleChip(
    label: String,
    active: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) colors.green else colors.surface2)
            .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) colors.onAccent else colors.text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun ScreenSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = colors.text2,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
            )
            Text(
                text = valueText,
                color = colors.green,
                fontFamily = WatermelonMono,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(4.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.green,
                activeTrackColor = colors.green,
                inactiveTrackColor = colors.line,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
