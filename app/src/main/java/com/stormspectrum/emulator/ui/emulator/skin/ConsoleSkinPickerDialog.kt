package com.stormspectrum.emulator.ui.emulator.skin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Devices
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

@Composable
fun ConsoleSkinPickerDialog(
    initialSystem: SpectrumSystem,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(initialSystem) }

    val coreCfg by SpectrumPrefs.coreConfigState
    val selectedKey = SpectrumPrefs.skinStates[activeTab] ?: SpectrumPrefs.defaultSkinFor(activeTab)
    val dimming = SpectrumPrefs.skinDimmingStates[activeTab] ?: 100
    val skins = remember(activeTab) { SpectrumSkinId.forSystem(activeTab) }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.skin_title),
        subtitle = stringResource(R.string.skin_subtitle),
        icon = Icons.Filled.Devices,
        maxWidth = 760.dp,
        maxHeightFraction = 0.85f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
        ) {
            Spacer(Modifier.height(10.dp))

            // Master 3D Console Shell toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 0.dp, bottom = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (coreCfg.showConsoleSkin) colors.green.copy(alpha = 0.12f) else colors.surface2)
                    .border(
                        width = 1.dp,
                        color = if (coreCfg.showConsoleSkin) colors.green.copy(alpha = 0.6f) else colors.line,
                        shape = RoundedCornerShape(12.dp),
                    )
                    .clickable {
                        val next = !coreCfg.showConsoleSkin
                        SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = next) }
                    }
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 0.dp, end = 10.dp, top = 0.dp, bottom = 0.dp),
                ) {
                    Text(
                        text = stringResource(R.string.opt_show_console_skin),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.opt_show_console_skin_desc),
                        color = colors.text2,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                    )
                }
                StormDsSwitch(
                    checked = coreCfg.showConsoleSkin,
                    onCheckedChange = { enabled ->
                        SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = enabled) }
                    },
                )
            }

            // All 10 Spectrum System Tabs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                ) {
                    SpectrumSystem.entries.forEach { sys ->
                        val selected = sys == activeTab
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) colors.green else colors.surface2)
                                .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                .clickable { activeTab = sys }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = sys.label,
                                color = if (selected) Color(0xFF05060A) else colors.text,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(R.string.skin_brightness_fmt, activeTab.label), color = colors.text2, fontSize = 12.sp)
                        Text("$dimming%", color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = dimming.toFloat(),
                        onValueChange = { SpectrumPrefs.setSkinDimming(activeTab, it.toInt()) },
                        valueRange = 30f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.green,
                            activeTrackColor = colors.green,
                            inactiveTrackColor = colors.surface3,
                        ),
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .heightIn(max = 420.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(skins, key = { "${activeTab.name}_${it.key}" }) { skin ->
                        val isSelected = skin.key.equals(selectedKey, ignoreCase = true)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) colors.green.copy(alpha = 0.14f) else colors.surface2)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) colors.green else colors.line,
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    SpectrumPrefs.setSkinKey(activeTab, skin.key)
                                    SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = skin != SpectrumSkinId.NONE) }
                                }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.85f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF0A0E17))
                                    .border(0.8.dp, colors.line, RoundedCornerShape(10.dp)),
                            ) {
                                SkinMiniPreview(
                                    system = activeTab,
                                    skinId = skin,
                                    dimming = dimming,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(colors.green),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = skin.localizedLabel(context),
                                color = if (isSelected) colors.green else colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                minLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 14.sp,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }

@Composable
private fun SkinMiniPreview(
    system: SpectrumSystem,
    skinId: SpectrumSkinId,
    dimming: Int,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier) {
        val wPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
        val hPx = with(density) { maxHeight.toPx() }.toInt().coerceAtLeast(1)
        val rect = remember(wPx, hPx, system, skinId) {
            computeGameViewportRect(wPx, hPx, system, skinId, 0, system.defaultWidth, system.defaultHeight)
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F2B46), Color(0xFF1D4E89), Color(0xFF38BDF8)),
                    startY = rect.top,
                    endY = rect.bottom,
                ),
                topLeft = Offset(rect.left, rect.top),
                size = Size(rect.width, rect.height),
            )
        }
        ConsoleSkinOverlayView(
            skinId = skinId,
            screenRect = rect,
            dimmingPercent = dimming,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
