package com.stormspectrum.emulator.ui.emulator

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.common.bouncingClickable
import com.stormspectrum.emulator.ui.emulator.overlay.STORM_FF_SPEED_PRESETS
import com.stormspectrum.emulator.ui.emulator.overlay.STORM_RW_SPEED_PRESETS
import com.stormspectrum.emulator.ui.emulator.overlay.formatFastForwardSpeedLabel
import com.stormspectrum.emulator.ui.emulator.overlay.formatRewindSpeedLabel
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlin.math.abs

@Composable
internal fun PauseQuickTouchControlsRow(
    coreCfg: SpectrumCoreConfig,
    horizontalEdge: Dp,
    onOpenMultiplayer: () -> Unit = {},
    onToggleSwapPlayers: () -> Unit = {},
) {
    val colors = watermelon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalEdge, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val touchActive = coreCfg.showTouchControls
        QuickTouchToggleChip(
            label = stringResource(R.string.pause_quick_touch_controls),
            icon = if (touchActive) Icons.Filled.TouchApp else Icons.Filled.Block,
            background = if (!touchActive) colors.red.copy(alpha = 0.16f) else colors.surface2,
            borderColor = if (!touchActive) colors.red else colors.line,
            iconTint = if (!touchActive) colors.red else colors.green,
            textColor = if (!touchActive) colors.red else colors.text,
            modifier = Modifier.weight(1f),
            onClick = {
                SpectrumPrefs.updateCoreConfig { it.copy(showTouchControls = !it.showTouchControls) }
            },
        )

        val autoHide = coreCfg.hideTouchOnGamepad
        QuickTouchToggleChip(
            label = stringResource(R.string.pause_quick_auto_hide_gamepad),
            icon = Icons.Filled.Gamepad,
            background = if (autoHide) colors.green.copy(alpha = 0.16f) else colors.surface2,
            borderColor = if (autoHide) colors.green else colors.line,
            iconTint = if (autoHide) colors.green else colors.text2,
            textColor = if (autoHide) colors.green else colors.text,
            modifier = Modifier.weight(1f),
            onClick = {
                SpectrumPrefs.updateCoreConfig { it.copy(hideTouchOnGamepad = !it.hideTouchOnGamepad) }
            },
        )

        if (autoHide) {
            val keepHk = coreCfg.keepHotkeysOnGamepad
            QuickTouchToggleChip(
                label = stringResource(R.string.pause_quick_keep_hotkeys),
                icon = Icons.Filled.Bolt,
                background = if (keepHk) colors.green.copy(alpha = 0.16f) else colors.surface2,
                borderColor = if (keepHk) colors.green else colors.line,
                iconTint = if (keepHk) colors.green else colors.text2,
                textColor = if (keepHk) colors.green else colors.text,
                modifier = Modifier.weight(1f),
                onClick = {
                    SpectrumPrefs.updateCoreConfig { it.copy(keepHotkeysOnGamepad = !it.keepHotkeysOnGamepad) }
                },
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalEdge, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuickTouchToggleChip(
            label = stringResource(R.string.np4_hub_title),
            icon = Icons.Filled.Wifi,
            background = colors.surface2,
            borderColor = Color(0xFF00E5FF).copy(alpha = 0.65f),
            iconTint = Color(0xFF00E5FF),
            textColor = colors.text,
            modifier = Modifier.weight(1f),
            onClick = onOpenMultiplayer,
        )

        val swapped = coreCfg.swapPlayers
        val swapAccent = if (swapped) Color(0xFF22C55E) else colors.text2
        QuickTouchToggleChip(
            label = stringResource(R.string.gamepad_swap_players),
            icon = Icons.Filled.SwapHoriz,
            background = if (swapped) Color(0xFF22C55E).copy(alpha = 0.16f) else colors.surface2,
            borderColor = if (swapped) Color(0xFF22C55E) else colors.line,
            iconTint = swapAccent,
            textColor = if (swapped) Color(0xFF22C55E) else colors.text,
            modifier = Modifier.weight(1f),
            onClick = onToggleSwapPlayers,
        )
    }
}

@Composable
private fun QuickTouchToggleChip(
    label: String,
    icon: ImageVector,
    background: Color,
    borderColor: Color,
    iconTint: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(background)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .bouncingClickable(onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            color = textColor,
            fontFamily = Manrope,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun PauseBottomControlsRow(
    isLandscape: Boolean,
    horizontalEdge: Dp,
    quickSlot: Int,
    extendedMode: Boolean,
    onOpenSlots: () -> Unit,
    onToggleExtended: (Boolean) -> Unit,
    onOpenCustomizer: () -> Unit,
) {
    val colors = watermelon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalEdge, vertical = if (isLandscape) 2.dp else 3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isLandscape) {
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                    .clickable(onClick = onOpenSlots)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(R.string.pause_quick_slot_fmt, quickSlot),
                    color = colors.green,
                    fontFamily = Manrope,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .height(if (isLandscape) 38.dp else 40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                .clickable { onToggleExtended(!extendedMode) }
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                Icon(
                    imageVector = Icons.Filled.DashboardCustomize,
                    contentDescription = null,
                    tint = if (extendedMode) colors.green else colors.text2,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(R.string.pause_extended_menu),
                    color = colors.text,
                    fontFamily = Manrope,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            StormDsSwitch(
                checked = extendedMode,
                onCheckedChange = onToggleExtended,
            )
        }

        Box(
            modifier = Modifier
                .height(if (isLandscape) 38.dp else 40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                .bouncingClickable(onClick = onOpenCustomizer)
                .padding(horizontal = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(R.string.pause_customize),
                    color = colors.text,
                    fontFamily = Manrope,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun PauseLandscapeSpeedAndPerfBars(
    coreCfg: SpectrumCoreConfig,
    fastForward: Boolean,
    raHardcore: Boolean,
    onToggleFastForward: () -> Unit,
    onRewindStep: () -> Unit,
    onApplyConfig: () -> Unit,
) {
    val colors = watermelon
    val optLabel = when (coreCfg.optimizationProfile) {
        0 -> stringResource(R.string.opt_lite)
        1 -> stringResource(R.string.opt_balanced)
        2 -> stringResource(R.string.opt_performance)
        3 -> stringResource(R.string.opt_accuracy)
        else -> stringResource(R.string.compiler_profile_auto)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // PerfLock / Optimization Profile Quick Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                .bouncingClickable {
                    val order = listOf(-1, 0, 1, 2, 3)
                    val curIdx = order.indexOf(coreCfg.optimizationProfile).let { if (it >= 0) it else 0 }
                    val nextProf = order[(curIdx + 1) % order.size]
                    SpectrumPrefs.updateCoreConfig { it.copy(optimizationProfile = nextProf) }
                    onApplyConfig()
                }
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Filled.Speed,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.opt_profile_title),
                    color = colors.text,
                    fontFamily = Manrope,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = optLabel,
                color = colors.green,
                fontFamily = Manrope,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Fast-Forward Speed Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface2)
                .border(1.dp, if (fastForward) Color(0xFFEF4444).copy(alpha = 0.7f) else colors.line, RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleFastForward() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(
                        imageVector = Icons.Filled.FastForward,
                        contentDescription = null,
                        tint = if (fastForward) Color(0xFFEF4444) else colors.text2,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(if (fastForward) R.string.pause_ff_on else R.string.pause_ff_off),
                        color = if (fastForward) Color(0xFFEF4444) else colors.text,
                        fontFamily = Manrope,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                Text(
                    text = formatFastForwardSpeedLabel(coreCfg.fastForwardMultiplier, stringResource(R.string.ff_speed_unlimited)),
                    color = Color(0xFFEF4444),
                    fontFamily = WatermelonMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                STORM_FF_SPEED_PRESETS.chunked(4).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rowPresets.forEach { preset ->
                            val selected = abs(coreCfg.fastForwardMultiplier - preset) < 0.1f
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(24.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (selected) Color(0xFFEF4444).copy(alpha = 0.22f) else colors.surface3)
                                    .border(
                                        1.dp,
                                        if (selected) Color(0xFFEF4444) else colors.line,
                                        RoundedCornerShape(6.dp),
                                    )
                                    .clickable {
                                        SpectrumPrefs.updateCoreConfig { it.copy(fastForwardMultiplier = preset) }
                                        onApplyConfig()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = formatFastForwardSpeedLabel(preset, stringResource(R.string.ff_speed_unlimited)),
                                    color = if (selected) Color(0xFFEF4444) else colors.text2,
                                    fontFamily = WatermelonMono,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Rewind Speed Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !raHardcore) { onRewindStep() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = if (raHardcore) colors.text3 else Color(0xFF00E5FF),
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.pause_rewind),
                        color = if (raHardcore) colors.text3 else colors.text,
                        fontFamily = Manrope,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                Text(
                    text = if (raHardcore) "HC" else formatRewindSpeedLabel(coreCfg.rewindSpeedMultiplier),
                    color = if (raHardcore) Color(0xFFFACC15) else Color(0xFF00E5FF),
                    fontFamily = WatermelonMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                STORM_RW_SPEED_PRESETS.forEach { preset ->
                    val selected = abs(coreCfg.rewindSpeedMultiplier - preset) < 0.1f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) Color(0xFF00E5FF).copy(alpha = 0.20f) else colors.surface3)
                            .border(
                                1.dp,
                                if (selected) Color(0xFF00E5FF) else colors.line,
                                RoundedCornerShape(6.dp),
                            )
                            .clickable(enabled = !raHardcore) {
                                SpectrumPrefs.updateCoreConfig { it.copy(rewindSpeedMultiplier = preset) }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = formatRewindSpeedLabel(preset),
                            color = if (selected) Color(0xFF00E5FF) else colors.text2,
                            fontFamily = WatermelonMono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
