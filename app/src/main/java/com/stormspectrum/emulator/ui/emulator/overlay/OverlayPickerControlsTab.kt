@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.runtime.Composable
import com.stormspectrum.emulator.ui.common.StormDropdownOption
import com.stormspectrum.emulator.ui.common.StormPlatformDropdown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

@StringRes
private fun SpectrumJoystickMode.labelRes(): Int = when (this) {
    SpectrumJoystickMode.AUTO -> R.string.joy_auto_smart
    SpectrumJoystickMode.KEMPSTON -> R.string.joy_kempston
    SpectrumJoystickMode.SINCLAIR_1 -> R.string.joy_sinclair1
    SpectrumJoystickMode.SINCLAIR_2 -> R.string.joy_sinclair2
    SpectrumJoystickMode.CURSOR -> R.string.joy_cursor
    SpectrumJoystickMode.QAOP_SPACE -> R.string.joy_qaop_space
    SpectrumJoystickMode.ZX_KM_ENTER -> R.string.joy_zx_km_enter
    SpectrumJoystickMode.FULLER -> R.string.joy_fuller
    SpectrumJoystickMode.CUSTOM_KEYS -> R.string.joy_custom_redefine
}

@StringRes
private fun RightStickMode.labelRes(): Int = when (this) {
    RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston
    RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1
    RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2
    RightStickMode.CURSOR -> R.string.rstick_mode_cursor
    RightStickMode.MOUSE -> R.string.rstick_mode_mouse
    RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom
}

@StringRes
private fun RightStickMode.descRes(): Int = when (this) {
    RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston_desc
    RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1_desc
    RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2_desc
    RightStickMode.CURSOR -> R.string.rstick_mode_cursor_desc
    RightStickMode.MOUSE -> R.string.rstick_mode_mouse_desc
    RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom_desc
}

private data class CustomKeySlot(
    val id: String,
    @StringRes val labelRes: Int,
    val currentVkey: Int,
    val applyVkey: (SystemOverlayProfile, Int) -> SystemOverlayProfile,
)

private data class VisibilityToggleSpec(
    @StringRes val titleRes: Int,
    val checked: Boolean,
    val apply: (SystemOverlayProfile, Boolean) -> SystemOverlayProfile,
)

@Composable
internal fun OverlayPickerControlsTab(
    activeTab: SpectrumSystem,
    profile: SystemOverlayProfile,
    coreCfg: SpectrumCoreConfig,
) {
    val colors = watermelon
    val selectedJoyMode = SpectrumJoystickMode.fromId(profile.joystickProtocol)

    // 3-Mode Left Control Selector (0 = D-Pad, 1 = Virtual Stick, 2 = Floating Stick)
    LeftControlModeSection(activeTab = activeTab, profile = profile)

    // Left-Handed Mirror Toggle
    ToggleLine(
        title = stringResource(R.string.overlay_left_handed_mode),
        checked = profile.leftHandedMirror,
        onToggle = { c ->
            SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(leftHandedMirror = c) }
        },
    )

    // Touch Joystick Protocol Dropdown Selector
    SectionTitle(stringResource(R.string.overlay_section_joy_protocol))
    val joyOptions = SpectrumJoystickMode.entries.map { mode ->
        StormDropdownOption(
            key = mode,
            label = stringResource(mode.labelRes()),
            vectorIcon = Icons.Filled.SportsEsports,
        )
    }
    StormPlatformDropdown(
        options = joyOptions,
        selectedKey = selectedJoyMode,
        onSelect = { mode ->
            SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(joystickProtocol = mode.id) }
        },
        highlighted = selectedJoyMode != SpectrumJoystickMode.AUTO,
        modifier = Modifier.fillMaxWidth(),
    )

    // Compact Redefine Keys Editor for Custom Keys Mode
    if (profile.joystickProtocol == SpectrumJoystickMode.CUSTOM_KEYS.id) {
        RedefineKeysSection(activeTab = activeTab, profile = profile)
    }

    // Sliders: Scale, Opacity, Fire Spacing
    SectionTitle(stringResource(R.string.overlay_section_tuning))
    SliderRow(
        label = stringResource(R.string.overlay_button_scale),
        valueText = "${profile.scalePercent}%",
        value = profile.scalePercent.toFloat(),
        range = 70f..145f,
        onChange = { v ->
            SpectrumPrefs.updateOverlayProfile(activeTab) {
                it.copy(scalePercent = v.toInt().coerceIn(70, 145))
            }
        },
    )
    SliderRow(
        label = stringResource(R.string.overlay_opacity),
        valueText = "${profile.opacityPercent}%",
        value = profile.opacityPercent.toFloat(),
        range = 20f..100f,
        onChange = { v ->
            SpectrumPrefs.updateOverlayProfile(activeTab) {
                it.copy(opacityPercent = v.toInt().coerceIn(20, 100))
            }
        },
    )
    if (!profile.separateFireButtons) {
        SliderRow(
            label = stringResource(R.string.overlay_fire_spacing),
            valueText = "${profile.fireSpacingPercent}%",
            value = profile.fireSpacingPercent.toFloat(),
            range = 100f..180f,
            onChange = { v ->
                SpectrumPrefs.updateOverlayProfile(activeTab) {
                    it.copy(fireSpacingPercent = v.toInt().coerceIn(100, 180))
                }
            },
        )
    }

    // Behavior Toggles
    BehaviorTogglesSection(activeTab = activeTab, profile = profile, coreCfg = coreCfg)

    // Button Visibility Toggles
    ButtonVisibilitySection(activeTab = activeTab, profile = profile)
}

@Composable
private fun LeftControlModeSection(
    activeTab: SpectrumSystem,
    profile: SystemOverlayProfile,
) {
    val colors = watermelon
    val isArcade = activeTab.isArcadePlatform
    val activeMode = profile.effectiveLeftControlMode(isArcade)
    val allowedModes = SystemOverlayProfile.allowedLeftControlModes(isArcade)
    val modes = allowedModes.map { mode ->
        val labelRes = when (mode) {
            1 -> R.string.overlay_left_ctrl_stick
            2 -> R.string.overlay_left_ctrl_floating
            else -> R.string.overlay_left_ctrl_dpad
        }
        mode to labelRes
    }

    SectionTitle(stringResource(R.string.overlay_left_ctrl_mode))
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
    ) {
        modes.forEach { (mode, labelRes) ->
            val selected = activeMode == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) colors.green else colors.surface2)
                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                    .clickable {
                        SpectrumPrefs.updateOverlayProfile(activeTab) {
                            it.copy(leftControlMode = mode, useAnalogStick = (mode == 1))
                        }
                    }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(labelRes),
                    color = if (selected) colors.onAccent else colors.text,
                    fontSize = 11.sp,
                    lineHeight = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    softWrap = true,
                )
            }
        }
    }
}

@Composable
private fun RedefineKeysSection(
    activeTab: SpectrumSystem,
    profile: SystemOverlayProfile,
) {
    val colors = watermelon
    var activeSlotId by remember { mutableStateOf<String?>(null) }
    var selectedGroup by remember { mutableStateOf("ABC") }
    val groups = remember { listOf("Core", "ABC", "Num", "Nav", "Fn", "Sym") }

    val slots = listOf(
        CustomKeySlot("UP", R.string.act_up, profile.customUpVkey) { p, k -> p.copy(customUpVkey = k) },
        CustomKeySlot("DOWN", R.string.act_down, profile.customDownVkey) { p, k -> p.copy(customDownVkey = k) },
        CustomKeySlot("LEFT", R.string.act_left, profile.customLeftVkey) { p, k -> p.copy(customLeftVkey = k) },
        CustomKeySlot("RIGHT", R.string.act_right, profile.customRightVkey) { p, k -> p.copy(customRightVkey = k) },
        CustomKeySlot("FIRE1", R.string.act_fire1, profile.customFire1Vkey) { p, k -> p.copy(customFire1Vkey = k) },
        CustomKeySlot("FIRE2", R.string.act_fire2, profile.customFire2Vkey) { p, k -> p.copy(customFire2Vkey = k) },
        CustomKeySlot("JUMP", R.string.qbtn_jump, profile.customJumpVkey) { p, k -> p.copy(customJumpVkey = k) },
    )

    SectionTitle(stringResource(R.string.overlay_redefine_keys_title))
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
            .padding(8.dp),
    ) {
        slots.chunked(4).forEach { rowSlots ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
            ) {
                rowSlots.forEach { slot ->
                    val selected = activeSlotId == slot.id
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) colors.greenDim else colors.surface)
                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(8.dp))
                            .clickable {
                                if (selected) {
                                    activeSlotId = null
                                } else {
                                    activeSlotId = slot.id
                                    selectedGroup = VKEY_CATALOG.firstOrNull { it.code == slot.currentVkey }?.group ?: "ABC"
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = stringResource(slot.labelRes),
                            color = colors.text2,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            softWrap = true,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = vkeyLabel(slot.currentVkey),
                            color = if (selected) colors.green else colors.text,
                            fontFamily = WatermelonMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            softWrap = true,
                        )
                    }
                }
                repeat(4 - rowSlots.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        val activeSlot = slots.firstOrNull { it.id == activeSlotId }
        if (activeSlot != null) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(6.dp),) {
                groups.forEach { grp ->
                    val grpSelected = selectedGroup == grp
                    Box(
                        modifier = Modifier
                                                        .clip(RoundedCornerShape(7.dp))
                            .background(if (grpSelected) colors.green else colors.surface3)
                            .border(1.dp, if (grpSelected) colors.green else colors.line, RoundedCornerShape(7.dp))
                            .clickable { selectedGroup = grp }
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = grp,
                            color = if (grpSelected) colors.onAccent else colors.text2,
                            fontFamily = WatermelonMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            softWrap = true,
                        )
                    }
                }
            }

            val groupKeys = remember(selectedGroup) { VKEY_CATALOG.filter { it.group == selectedGroup } }
            groupKeys.chunked(6).forEach { rowKeys ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                ) {
                    rowKeys.forEach { entry ->
                        val active = activeSlot.currentVkey == entry.code
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .heightIn(min = 32.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) colors.green else colors.surface3)
                                .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(7.dp))
                                .clickable {
                                    SpectrumPrefs.updateOverlayProfile(activeTab) { p ->
                                        activeSlot.applyVkey(p, entry.code)
                                    }
                                }
                                .padding(horizontal = 3.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = entry.shortLabel,
                                color = if (active) colors.onAccent else colors.text,
                                fontFamily = WatermelonMono,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                softWrap = true,
                            )
                        }
                    }
                    repeat(6 - rowKeys.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun BehaviorTogglesSection(
    activeTab: SpectrumSystem,
    profile: SystemOverlayProfile,
    coreCfg: SpectrumCoreConfig,
) {
    val colors = watermelon
    ToggleLine(
        title = stringResource(R.string.layout_comp_right_stick),
        checked = profile.showRightStick,
        onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showRightStick = c) } },
    )
    if (profile.showRightStick) {
        val activeRsMode = RightStickMode.fromId(profile.rightStickMode)
        SectionTitle(stringResource(R.string.right_stick_mode_title))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp),) {
            RightStickMode.entries.forEach { mode ->
                val selected = activeRsMode == mode
                Box(
                    modifier = Modifier
                                                .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.green else colors.surface2)
                        .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                        .clickable {
                            SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(rightStickMode = mode.id) }
                        }
                        .padding(start = 11.dp, end = 11.dp, top = 8.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(mode.labelRes()),
                        color = if (selected) colors.onAccent else colors.text,
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        softWrap = true,
                    )
                }
            }
        }
        Text(
            text = stringResource(activeRsMode.descRes()),
            color = colors.text2,
            fontSize = 11.sp,
        )
    }

    val behaviorSpecs = listOf(
        VisibilityToggleSpec(R.string.overlay_separate_fire, profile.separateFireButtons) { p, c -> p.copy(separateFireButtons = c) },
        VisibilityToggleSpec(R.string.overlay_turbo_fire, profile.turboFireEnabled) { p, c -> p.copy(turboFireEnabled = c) },
        VisibilityToggleSpec(R.string.overlay_ff_hold_mode, profile.fastForwardHoldMode) { p, c -> p.copy(fastForwardHoldMode = c) },
        VisibilityToggleSpec(R.string.overlay_haptics, profile.hapticsEnabled) { p, c -> p.copy(hapticsEnabled = c) },
    )
    behaviorSpecs.forEach { spec ->
        ToggleLine(
            title = stringResource(spec.titleRes),
            checked = spec.checked,
            onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { p -> spec.apply(p, c) } },
        )
    }

    ToggleLine(
        title = stringResource(R.string.ctrl_hide_touch_gamepad),
        checked = coreCfg.hideTouchOnGamepad,
        onToggle = { c -> SpectrumPrefs.updateCoreConfig { it.copy(hideTouchOnGamepad = c) } },
    )
    if (coreCfg.hideTouchOnGamepad) {
        ToggleLine(
            title = stringResource(R.string.ctrl_keep_hotkeys_gamepad),
            checked = coreCfg.keepHotkeysOnGamepad,
            onToggle = { c -> SpectrumPrefs.updateCoreConfig { it.copy(keepHotkeysOnGamepad = c) } },
        )
    }
}

@Composable
private fun ButtonVisibilitySection(
    activeTab: SpectrumSystem,
    profile: SystemOverlayProfile,
) {
    SectionTitle(stringResource(R.string.overlay_section_visibility))
    val primarySpecs = listOf(
        VisibilityToggleSpec(R.string.layout_comp_dpad, profile.showDpad) { p, c -> p.copy(showDpad = c) },
        VisibilityToggleSpec(R.string.layout_comp_fire1, profile.showFire1Btn) { p, c -> p.copy(showFire1Btn = c) },
        VisibilityToggleSpec(R.string.layout_comp_fire2, profile.showFire2Btn) { p, c -> p.copy(showFire2Btn = c) },
        VisibilityToggleSpec(R.string.layout_comp_space, profile.showSpaceBtn) { p, c -> p.copy(showSpaceBtn = c) },
        VisibilityToggleSpec(R.string.layout_comp_enter, profile.showEnterBtn) { p, c -> p.copy(showEnterBtn = c) },
        VisibilityToggleSpec(R.string.overlay_quick_strip, profile.showQuickStrip) { p, c -> p.copy(showQuickStrip = c) },
    )
    primarySpecs.forEach { spec ->
        ToggleLine(
            title = stringResource(spec.titleRes),
            checked = spec.checked,
            onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { p -> spec.apply(p, c) } },
        )
    }
    if (profile.showQuickStrip) {
        val quickStripSpecs = listOf(
            VisibilityToggleSpec(R.string.qbtn_menu, profile.showMenuBtn) { p, c -> p.copy(showMenuBtn = c) },
            VisibilityToggleSpec(R.string.act_rewind, profile.showRewindBtn) { p, c -> p.copy(showRewindBtn = c) },
            VisibilityToggleSpec(R.string.act_fast_forward, profile.showFastForwardBtn) { p, c -> p.copy(showFastForwardBtn = c) },
            VisibilityToggleSpec(R.string.act_quick_save, profile.showQuickSaveBtn) { p, c -> p.copy(showQuickSaveBtn = c) },
            VisibilityToggleSpec(R.string.act_quick_load, profile.showQuickLoadBtn) { p, c -> p.copy(showQuickLoadBtn = c) },
        )
        quickStripSpecs.forEach { spec ->
            ToggleLine(
                title = stringResource(spec.titleRes),
                checked = spec.checked,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { p -> spec.apply(p, c) } },
            )
        }
    }
    val extraSpecs = listOf(
        VisibilityToggleSpec(R.string.overlay_show_kbd_btn, profile.showKeyboardBtn) { p, c -> p.copy(showKeyboardBtn = c) },
        VisibilityToggleSpec(R.string.overlay_show_tape_btn, profile.showTapeBtn) { p, c -> p.copy(showTapeBtn = c) },
        VisibilityToggleSpec(R.string.overlay_show_jump_btn, profile.showJumpBtn) { p, c -> p.copy(showJumpBtn = c) },
        VisibilityToggleSpec(R.string.overlay_show_turbo_btn, profile.showTurboBtn) { p, c -> p.copy(showTurboBtn = c) },
        VisibilityToggleSpec(R.string.overlay_show_screenshot_btn, profile.showScreenshotBtn) { p, c -> p.copy(showScreenshotBtn = c) },
    )
    extraSpecs.forEach { spec ->
        ToggleLine(
            title = stringResource(spec.titleRes),
            checked = spec.checked,
            onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { p -> spec.apply(p, c) } },
        )
    }
}
