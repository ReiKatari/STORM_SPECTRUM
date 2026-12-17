package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.ScreenRectConfig
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlin.math.roundToInt

@Composable
private fun GeometryGridButton(
    label: String,
    selected: Boolean = false,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.green else colors.surface2)
            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) colors.onAccent else colors.green,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                color = if (selected) colors.onAccent else colors.text,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun LayoutScreenGeometryDialog(
    activeSystem: SpectrumSystem,
    isLandscape: Boolean,
    containerW: Float,
    containerH: Float,
    skinId: SpectrumSkinId,
    coreCfg: SpectrumCoreConfig,
    profile: SystemOverlayProfile,
    currentScreenCfg: ScreenRectConfig,
    selectedTarget: EditorControlTarget,
    selectedMagicWidget: MagicButtonWidget?,
    onUpdateScreenCfg: (Boolean, (ScreenRectConfig) -> ScreenRectConfig) -> Unit,
    onSetDraftProfile: (SystemOverlayProfile) -> Unit,
    onSetTargetScale: (EditorControlTarget, Float) -> Unit,
    onUpdateMagicWidget: (MagicButtonWidget) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(
            R.string.layout_geometry_fmt,
            activeSystem.label,
            stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
        ),
        maxWidth = 520.dp,
        maxHeightFraction = 0.85f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            LiveMiniScreenPreviewCard(
                containerW = containerW,
                containerH = containerH,
                system = activeSystem,
                skinId = skinId,
                screenCfg = currentScreenCfg,
            )

            EditorSwitchCard(
                label = stringResource(R.string.opt_show_console_skin),
                checked = coreCfg.showConsoleSkin,
                onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = c) } },
            )
            EditorSwitchCard(
                label = stringResource(R.string.screen_hide_skin_fs),
                checked = currentScreenCfg.hideSkinInFullscreen,
                onCheckedChange = { c -> onUpdateScreenCfg(true) { it.copy(hideSkinInFullscreen = c) } },
            )

            if (selectedMagicWidget != null) {
                ScreenSliderRow(
                    label = stringResource(R.string.magic_widget_size_fmt, selectedMagicWidget.label.ifBlank { selectedMagicWidget.iconId }),
                    valueText = "${selectedMagicWidget.sizeDp}dp",
                    value = selectedMagicWidget.sizeDp.toFloat(),
                    range = 36f..110f,
                ) { nextDp ->
                    onUpdateMagicWidget(selectedMagicWidget.copy(sizeDp = nextDp.roundToInt().coerceIn(36, 110)))
                }
                ScreenSliderRow(
                    label = stringResource(R.string.overlay_opacity),
                    valueText = "${selectedMagicWidget.opacityPercent}%",
                    value = selectedMagicWidget.opacityPercent.toFloat(),
                    range = 20f..100f,
                ) { nextOp ->
                    onUpdateMagicWidget(selectedMagicWidget.copy(opacityPercent = nextOp.roundToInt().coerceIn(20, 100)))
                }
            } else {
                val lay = if (isLandscape) profile.landscapeControls else profile.portraitControls
                val selPos = LayoutEditorSnapEngine.getPosition(lay, selectedTarget)
                ScreenSliderRow(
                    label = stringResource(R.string.layout_control_scale_fmt, selectedTarget.displayTag),
                    valueText = "${String.format("%.2f", selPos.scale.coerceIn(0.70f, 1.40f))}x",
                    value = selPos.scale.coerceIn(0.70f, 1.40f),
                    range = 0.70f..1.40f,
                ) { nextScale ->
                    onSetTargetScale(selectedTarget, nextScale)
                }
            }

            listOf(
                2 to R.string.screen_preset_fullscreen,
                1 to R.string.screen_preset_max,
                0 to R.string.screen_preset_skin,
                3 to R.string.screen_preset_integer,
            ).chunked(2).forEach { rowPresets ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    rowPresets.forEach { (pid, labelRes) ->
                        GeometryGridButton(
                            label = stringResource(labelRes),
                            selected = !currentScreenCfg.useCustom && currentScreenCfg.screenPreset == pid,
                            icon = if (pid == 2) Icons.Filled.Fullscreen else null,
                            modifier = Modifier.weight(1f),
                        ) {
                            onUpdateScreenCfg(true) {
                                it.copy(
                                    useCustom = false,
                                    screenPreset = pid,
                                    aspectMode = if (pid == 2) 2 else if (pid == 3) 1 else 0,
                                    widthFraction = if (pid == 2 || pid == 1) 1.0f else it.widthFraction,
                                    heightFraction = if (pid == 2 || pid == 1) 1.0f else it.heightFraction,
                                    centerX = 0.50f,
                                    centerY = if (pid == 2 || pid == 1 || isLandscape) 0.50f else 0.32f,
                                )
                            }
                        }
                    }
                }
            }

            listOf(
                0 to R.string.vid_aspect_orig,
                1 to R.string.vid_aspect_int,
                2 to R.string.vid_aspect_full,
                3 to R.string.layout_aspect_free,
            ).chunked(2).forEach { rowModes ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    rowModes.forEach { (modeId, labelRes) ->
                        GeometryGridButton(
                            label = stringResource(labelRes),
                            selected = currentScreenCfg.aspectMode == modeId,
                            modifier = Modifier.weight(1f),
                        ) {
                            onUpdateScreenCfg(true) { it.copy(useCustom = true, screenPreset = 4, aspectMode = modeId) }
                        }
                    }
                }
            }

            listOf(
                Triple(R.string.screen_snap_top, false) { onUpdateScreenCfg(true) { it.copy(useCustom = true, screenPreset = 4, centerY = 0.24f) } },
                Triple(R.string.screen_snap_middle, false) { onUpdateScreenCfg(true) { it.copy(useCustom = true, screenPreset = 4, centerY = 0.50f) } },
                Triple(R.string.screen_snap_bottom, false) { onUpdateScreenCfg(true) { it.copy(useCustom = true, screenPreset = 4, centerY = 0.74f) } },
                Triple(R.string.layout_center_x, true) { onUpdateScreenCfg(true) { it.copy(useCustom = true, screenPreset = 4, centerX = 0.50f) } },
            ).chunked(2).forEach { rowSnaps ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    rowSnaps.forEach { (lblRes, withIcon, onTap) ->
                        GeometryGridButton(
                            label = stringResource(lblRes),
                            icon = if (withIcon) Icons.Filled.CenterFocusStrong else null,
                            modifier = Modifier.weight(1f),
                            onClick = onTap,
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .clickable { onUpdateScreenCfg(true) { it.copy(rotationDeg = (it.rotationDeg + 90) % 360) } }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("0° / 90° / 180° / 270°", color = colors.text, fontFamily = WatermelonMono, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text("${currentScreenCfg.rotationDeg}°", color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            ScreenSliderRow(stringResource(R.string.layout_width), "${(currentScreenCfg.widthFraction * 100).roundToInt()}%", currentScreenCfg.widthFraction, 0.20f..1.0f) { v ->
                onUpdateScreenCfg(true) { it.copy(useCustom = true, screenPreset = 4, widthFraction = v) }
            }
            ScreenSliderRow(stringResource(R.string.layout_height), "${(currentScreenCfg.heightFraction * 100).roundToInt()}%", currentScreenCfg.heightFraction, 0.20f..1.0f) { v ->
                onUpdateScreenCfg(true) { it.copy(useCustom = true, screenPreset = 4, heightFraction = v) }
            }
            ScreenSliderRow(stringResource(R.string.layout_pos_x), "${(currentScreenCfg.centerX * 100).roundToInt()}%", currentScreenCfg.centerX, 0.05f..0.95f) { v ->
                onUpdateScreenCfg(true) { it.copy(useCustom = true, screenPreset = 4, centerX = v) }
            }
            ScreenSliderRow(stringResource(R.string.layout_pos_y), "${(currentScreenCfg.centerY * 100).roundToInt()}%", currentScreenCfg.centerY, 0.05f..0.95f) { v ->
                onUpdateScreenCfg(true) { it.copy(useCustom = true, screenPreset = 4, centerY = v) }
            }

            EditorSwitchCard(
                label = stringResource(
                    R.string.layout_comp_screen,
                    stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                ),
                checked = currentScreenCfg.visible,
                onCheckedChange = { c -> onUpdateScreenCfg(true) { it.copy(visible = c) } },
            )
            EditorSwitchCard(stringResource(R.string.overlay_analog_stick), profile.useAnalogStick) { c ->
                onSetDraftProfile(profile.copy(useAnalogStick = c))
            }
            EditorSwitchCard(stringResource(R.string.layout_comp_right_stick), profile.showRightStick) { c ->
                onSetDraftProfile(profile.copy(showRightStick = c))
            }
            EditorSwitchCard(stringResource(R.string.overlay_separate_fire), profile.separateFireButtons) { c ->
                onSetDraftProfile(profile.copy(separateFireButtons = c))
            }
            if (!profile.separateFireButtons) {
                ScreenSliderRow(stringResource(R.string.overlay_fire_spacing), "${profile.fireSpacingPercent}%", profile.fireSpacingPercent.toFloat(), 100f..180f) { v ->
                    onSetDraftProfile(profile.copy(fireSpacingPercent = v.roundToInt().coerceIn(100, 180)))
                }
            }

            Text(
                text = stringResource(R.string.overlay_section_visibility),
                color = colors.text2,
                fontFamily = WatermelonMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            val visibilityItems = listOf(
                Triple(stringResource(R.string.layout_comp_dpad), profile.showDpad) { onSetDraftProfile(profile.copy(showDpad = !profile.showDpad)) },
                Triple("R-STICK", profile.showRightStick) { onSetDraftProfile(profile.copy(showRightStick = !profile.showRightStick)) },
                Triple("F1", profile.showFire1Btn) { onSetDraftProfile(profile.copy(showFire1Btn = !profile.showFire1Btn)) },
                Triple("F2", profile.showFire2Btn) { onSetDraftProfile(profile.copy(showFire2Btn = !profile.showFire2Btn)) },
                Triple(stringResource(R.string.qbtn_space), profile.showSpaceBtn) { onSetDraftProfile(profile.copy(showSpaceBtn = !profile.showSpaceBtn)) },
                Triple(stringResource(R.string.qbtn_enter), profile.showEnterBtn) { onSetDraftProfile(profile.copy(showEnterBtn = !profile.showEnterBtn)) },
                Triple(stringResource(R.string.overlay_quick_strip), profile.showQuickStrip) { onSetDraftProfile(profile.copy(showQuickStrip = !profile.showQuickStrip)) },
                Triple(stringResource(R.string.qbtn_menu), profile.showMenuBtn) { onSetDraftProfile(profile.copy(showMenuBtn = !profile.showMenuBtn)) },
                Triple(stringResource(R.string.act_rewind), profile.showRewindBtn) { onSetDraftProfile(profile.copy(showRewindBtn = !profile.showRewindBtn)) },
                Triple(stringResource(R.string.act_fast_forward), profile.showFastForwardBtn) { onSetDraftProfile(profile.copy(showFastForwardBtn = !profile.showFastForwardBtn)) },
                Triple(stringResource(R.string.act_quick_save), profile.showQuickSaveBtn) { onSetDraftProfile(profile.copy(showQuickSaveBtn = !profile.showQuickSaveBtn)) },
                Triple(stringResource(R.string.act_quick_load), profile.showQuickLoadBtn) { onSetDraftProfile(profile.copy(showQuickLoadBtn = !profile.showQuickLoadBtn)) },
                Triple(stringResource(R.string.pause_screenshot), profile.showScreenshotBtn) { onSetDraftProfile(profile.copy(showScreenshotBtn = !profile.showScreenshotBtn)) },
                Triple(stringResource(R.string.qbtn_kbd), profile.showKeyboardBtn) { onSetDraftProfile(profile.copy(showKeyboardBtn = !profile.showKeyboardBtn)) },
                Triple(stringResource(R.string.qbtn_tape), profile.showTapeBtn) { onSetDraftProfile(profile.copy(showTapeBtn = !profile.showTapeBtn)) },
                Triple(stringResource(R.string.qbtn_jump), profile.showJumpBtn) { onSetDraftProfile(profile.copy(showJumpBtn = !profile.showJumpBtn)) },
                Triple(stringResource(R.string.qbtn_turbo), profile.showTurboBtn) { onSetDraftProfile(profile.copy(showTurboBtn = !profile.showTurboBtn)) },
            )
            visibilityItems.chunked(3).forEach { rowChips ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    rowChips.forEach { (chipLabel, active, onToggle) ->
                        QuickToggleChip(label = chipLabel, active = active, modifier = Modifier.weight(1f), onClick = onToggle)
                    }
                    repeat(3 - rowChips.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
internal fun LayoutResetAllDialog(
    systemLabel: String,
    onConfirmReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.layout_reset_all_title),
        icon = Icons.Filled.RestartAlt,
        iconTint = colors.red,
        maxWidth = 380.dp,
        maxHeightFraction = 0.70f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.layout_reset_all_msg, systemLabel), color = colors.text2, fontSize = 13.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.cancel), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.red.copy(alpha = 0.18f))
                        .border(1.dp, colors.red.copy(alpha = 0.7f), RoundedCornerShape(11.dp))
                        .clickable(onClick = onConfirmReset)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.reset), color = colors.red, fontFamily = SpaceGrotesk, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun LayoutExitConfirmDialog(
    onSaveAndExit: () -> Unit,
    onDiscardAndExit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.layout_unsaved_title),
        icon = Icons.Filled.Save,
        maxWidth = 380.dp,
        maxHeightFraction = 0.85f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.layout_unsaved_msg), color = colors.text2, fontSize = 13.sp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.green)
                        .clickable(onClick = onSaveAndExit)
                        .padding(horizontal = 8.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.layout_save_exit), color = colors.onAccent, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.red.copy(alpha = 0.16f))
                            .border(1.dp, colors.red.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                            .clickable(onClick = onDiscardAndExit)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.layout_discard_exit), color = colors.red, fontFamily = SpaceGrotesk, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.cancel), color = colors.text, fontFamily = SpaceGrotesk, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
