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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

@Composable
internal fun ElementsGroupHeader(title: String) {
    Text(
        text = title.uppercase(),
        color = watermelon.green,
        fontFamily = WatermelonMono,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
internal fun LayoutElementsDialog(
    system: SpectrumSystem,
    isLandscape: Boolean,
    profile: SystemOverlayProfile,
    screenVisible: Boolean,
    coreCfg: SpectrumCoreConfig,
    onToggleScreenVisible: (Boolean) -> Unit,
    onUpdateProfile: (SystemOverlayProfile) -> Unit,
    onOpenScreenGeometry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    var bindingDir by remember { mutableStateOf<String?>(null) }
    val activeRightMode = RightStickMode.fromId(profile.rightStickMode)

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.layout_elements_title),
        subtitle = stringResource(R.string.layout_elements_subtitle),
        icon = Icons.Filled.Extension,
        iconTint = colors.green,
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ElementsGroupHeader(stringResource(R.string.layout_group_screens))
            EditorSwitchCard(
                label = stringResource(
                    R.string.layout_comp_screen,
                    stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                ),
                checked = screenVisible,
                onCheckedChange = onToggleScreenVisible,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.greenDim)
                    .border(1.dp, colors.green.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenScreenGeometry)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        R.string.layout_geometry_fmt,
                        system.label,
                        stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                    ),
                    color = colors.green,
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            ElementsGroupHeader(stringResource(R.string.layout_group_sticks))
            EditorSwitchCard(stringResource(R.string.layout_comp_dpad), profile.showDpad) { c ->
                onUpdateProfile(profile.copy(showDpad = c))
            }
            if (profile.showDpad) {
                EditorSwitchCard(
                    stringResource(R.string.overlay_analog_stick),
                    profile.effectiveLeftControlMode(system.isArcadePlatform) == 1,
                ) { c ->
                    val nextMode = if (c) 1 else if (system.isArcadePlatform) 2 else 0
                    onUpdateProfile(profile.copy(leftControlMode = nextMode, useAnalogStick = (nextMode == 1)))
                }
            }
            EditorSwitchCard(stringResource(R.string.layout_comp_right_stick), profile.showRightStick) { c ->
                onUpdateProfile(profile.copy(showRightStick = c))
            }
            if (profile.showRightStick) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.right_stick_mode_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    RightStickMode.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { mode ->
                                QuickToggleChip(
                                    label = stringResource(rightStickModeLabelRes(mode)),
                                    active = activeRightMode == mode,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUpdateProfile(profile.copy(rightStickMode = mode.id)) },
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Text(stringResource(rightStickModeDescRes(activeRightMode)), color = colors.text2, fontFamily = Manrope, fontSize = 11.sp)
                    if (activeRightMode == RightStickMode.CUSTOM_KEYS) {
                        val dirs = listOf(
                            Triple("UP", R.string.act_up, profile.rightStickUpVkey),
                            Triple("DOWN", R.string.act_down, profile.rightStickDownVkey),
                            Triple("LEFT", R.string.act_left, profile.rightStickLeftVkey),
                            Triple("RIGHT", R.string.act_right, profile.rightStickRightVkey),
                        )
                        dirs.chunked(2).forEach { rowDirs ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                rowDirs.forEach { (dirKey, labelRes, vk) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(colors.surface)
                                            .border(1.dp, colors.line, RoundedCornerShape(9.dp))
                                            .clickable { bindingDir = dirKey }
                                            .padding(horizontal = 8.dp, vertical = 7.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(stringResource(labelRes), color = colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            Text(vkeyLabel(vk), color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ElementsGroupHeader(stringResource(R.string.layout_group_gameplay))
            EditorSwitchCard(stringResource(R.string.layout_comp_fire1), profile.showFire1Btn) { onUpdateProfile(profile.copy(showFire1Btn = it)) }
            EditorSwitchCard(stringResource(R.string.layout_comp_fire2), profile.showFire2Btn) { onUpdateProfile(profile.copy(showFire2Btn = it)) }
            EditorSwitchCard(stringResource(R.string.overlay_separate_fire), profile.separateFireButtons) { onUpdateProfile(profile.copy(separateFireButtons = it)) }
            EditorSwitchCard(stringResource(R.string.layout_comp_space), profile.showSpaceBtn) { onUpdateProfile(profile.copy(showSpaceBtn = it)) }
            EditorSwitchCard(stringResource(R.string.layout_comp_enter), profile.showEnterBtn) { onUpdateProfile(profile.copy(showEnterBtn = it)) }
            EditorSwitchCard(stringResource(R.string.overlay_show_jump_btn), profile.showJumpBtn) { onUpdateProfile(profile.copy(showJumpBtn = it)) }
            EditorSwitchCard(stringResource(R.string.overlay_show_turbo_btn), profile.showTurboBtn) { onUpdateProfile(profile.copy(showTurboBtn = it)) }
            EditorSwitchCard(stringResource(R.string.layout_comp_kbd), profile.showKeyboardBtn) { onUpdateProfile(profile.copy(showKeyboardBtn = it)) }
            if (system.hasTapeDeck) {
                EditorSwitchCard(stringResource(R.string.layout_comp_tape), profile.showTapeBtn) { onUpdateProfile(profile.copy(showTapeBtn = it)) }
            }

            ElementsGroupHeader(stringResource(R.string.layout_group_hotkeys))
            EditorSwitchCard(stringResource(R.string.overlay_quick_strip), profile.showQuickStrip) { onUpdateProfile(profile.copy(showQuickStrip = it)) }
            EditorSwitchCard(stringResource(R.string.qbtn_menu), profile.showMenuBtn) { onUpdateProfile(profile.copy(showMenuBtn = it)) }
            EditorSwitchCard(stringResource(R.string.act_rewind), profile.showRewindBtn) { onUpdateProfile(profile.copy(showRewindBtn = it)) }
            EditorSwitchCard(stringResource(R.string.act_fast_forward), profile.showFastForwardBtn) { onUpdateProfile(profile.copy(showFastForwardBtn = it)) }
            EditorSwitchCard(stringResource(R.string.act_quick_save), profile.showQuickSaveBtn) { onUpdateProfile(profile.copy(showQuickSaveBtn = it)) }
            EditorSwitchCard(stringResource(R.string.act_quick_load), profile.showQuickLoadBtn) { onUpdateProfile(profile.copy(showQuickLoadBtn = it)) }
            EditorSwitchCard(stringResource(R.string.pause_screenshot), profile.showScreenshotBtn) { onUpdateProfile(profile.copy(showScreenshotBtn = it)) }

            ElementsGroupHeader(stringResource(R.string.layout_group_gamepad))
            EditorSwitchCard(stringResource(R.string.ctrl_show_touch), coreCfg.showTouchControls) { c ->
                SpectrumPrefs.updateCoreConfig { it.copy(showTouchControls = c) }
            }
            EditorSwitchCard(stringResource(R.string.ctrl_hide_touch_gamepad), coreCfg.hideTouchOnGamepad) { c ->
                SpectrumPrefs.updateCoreConfig { it.copy(hideTouchOnGamepad = c) }
            }
            if (coreCfg.hideTouchOnGamepad) {
                EditorSwitchCard(stringResource(R.string.ctrl_keep_hotkeys_gamepad), coreCfg.keepHotkeysOnGamepad) { c ->
                    SpectrumPrefs.updateCoreConfig { it.copy(keepHotkeysOnGamepad = c) }
                }
            }
        }
    }

    bindingDir?.let { dirKey ->
        val dirLabel = when (dirKey) {
            "UP" -> stringResource(R.string.act_up)
            "DOWN" -> stringResource(R.string.act_down)
            "LEFT" -> stringResource(R.string.act_left)
            else -> stringResource(R.string.act_right)
        }
        val currentVk = when (dirKey) {
            "UP" -> profile.rightStickUpVkey
            "DOWN" -> profile.rightStickDownVkey
            "LEFT" -> profile.rightStickLeftVkey
            else -> profile.rightStickRightVkey
        }
        RightStickKeyPickerDialog(
            directionLabel = dirLabel,
            selectedVkey = currentVk,
            onSelect = { vk ->
                val updated = when (dirKey) {
                    "UP" -> profile.copy(rightStickUpVkey = vk)
                    "DOWN" -> profile.copy(rightStickDownVkey = vk)
                    "LEFT" -> profile.copy(rightStickLeftVkey = vk)
                    else -> profile.copy(rightStickRightVkey = vk)
                }
                onUpdateProfile(updated)
                bindingDir = null
            },
            onDismiss = { bindingDir = null },
        )
    }
}

@Composable
internal fun RightStickKeyPickerDialog(
    directionLabel: String,
    selectedVkey: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.rstick_bind_dir_title, directionLabel),
        icon = Icons.Filled.Edit,
        iconTint = colors.green,
        maxWidth = 480.dp,
        maxHeightFraction = 0.85f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VKEY_CATALOG.chunked(4).forEach { rowKeys ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    rowKeys.forEach { entry ->
                        val sel = entry.code == selectedVkey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) colors.green else colors.surface2)
                                .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                                .clickable { onSelect(entry.code) }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = entry.shortLabel,
                                color = if (sel) colors.onAccent else colors.text,
                                fontFamily = WatermelonMono,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    repeat(4 - rowKeys.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
