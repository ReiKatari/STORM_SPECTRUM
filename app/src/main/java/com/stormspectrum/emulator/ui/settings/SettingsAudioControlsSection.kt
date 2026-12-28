package com.stormspectrum.emulator.ui.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSeekBarPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.common.StormHintTrigger
import com.stormspectrum.emulator.ui.common.StormSystemDropdown
import com.stormspectrum.emulator.ui.emulator.overlay.ButtonThemeManager
import com.stormspectrum.emulator.ui.emulator.overlay.formatFastForwardSpeedLabel
import com.stormspectrum.emulator.ui.emulator.overlay.formatRewindSpeedLabel
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore
import kotlin.math.roundToInt


@Composable
internal fun SettingsAudioPageContent(
    cfg: SpectrumCoreConfig,
    dlg: SettingsDialogFlags,
    audioLatencyMs: Int,
    audioInterpShort: String,
) {
    StormDsPreferenceCategory(stringResource(R.string.aud_cat_output))
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.aud_enable),
        checked = !cfg.audioMuted,
        onCheckedChange = { enabled -> SpectrumPrefs.updateCoreConfig { it.copy(audioMuted = !enabled) } },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.aud_mute_ff),
        checked = cfg.muteOnFastForward,
        enabled = !cfg.audioMuted,
        onCheckedChange = { m -> SpectrumPrefs.updateCoreConfig { it.copy(muteOnFastForward = m) } },
    )
    StormDsSeekBarPreferenceCard(
        title = stringResource(R.string.audio_master_vol),
        valueText = "${(cfg.masterVolume * 100).roundToInt()}%",
        value = cfg.masterVolume * 100f,
        valueRange = 0f..200f,
        formatValue = { "${it.roundToInt()}%" },
        enabled = !cfg.audioMuted,
        onValueChangeFinished = { v ->
            SpectrumPrefs.updateCoreConfig { it.copy(masterVolume = (v / 100f).coerceIn(0f, 2.0f)) }
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.aud_latency_title),
        summary = when (audioLatencyMs) {
            6 -> stringResource(R.string.audio_latency_6ms)
            12 -> stringResource(R.string.audio_latency_12ms)
            else -> stringResource(R.string.aud_latency_ms_fmt, audioLatencyMs)
        },
        enabled = !cfg.audioMuted,
        onClick = { dlg.showAudioLatencyChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.audio_stereo_panorama_title),
        summary = if (cfg.audioStereoPanorama <= 0) {
            stringResource(R.string.audio_stereo_panorama_off)
        } else {
            stringResource(R.string.audio_stereo_panorama_level, cfg.audioStereoPanorama)
        },
        enabled = !cfg.audioMuted,
        onClick = { dlg.showAudioStereoPanoramaChoice = true },
        trailing = {
            StormHintTrigger(
                title = stringResource(R.string.audio_stereo_panorama_title),
                message = stringResource(R.string.audio_stereo_panorama_desc),
            )
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.aud_interp_title),
        summary = audioInterpShort,
        enabled = !cfg.audioMuted,
        onClick = { dlg.showAudioInterpChoice = true },
    )
    val hpLabel = stringResource(
        when (cfg.audioHighpassMode) {
            NativeCore.HIGHPASS_ACCURATE -> R.string.aud_hp_accurate
            NativeCore.HIGHPASS_REMOVE_DC -> R.string.aud_hp_dc
            else -> R.string.off_label
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.aud_highpass),
        summary = hpLabel,
        enabled = !cfg.audioMuted,
        onClick = { dlg.showAudioHighpassChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.audio_drc),
        checked = cfg.dynamicRateControl,
        enabled = !cfg.audioMuted,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(dynamicRateControl = c) } },
    )

    StormDsPreferenceCategory(stringResource(R.string.aud_cat_chips))
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.audio_ay_enabled),
        checked = cfg.ayEnabled,
        enabled = !cfg.audioMuted,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(ayEnabled = c) } },
    )
    val ayStereoLabel = when (cfg.ayStereoMode) {
        NativeCore.AY_STEREO_ACB -> stringResource(R.string.ay_stereo_acb)
        NativeCore.AY_STEREO_MONO -> stringResource(R.string.ay_stereo_mono)
        else -> stringResource(R.string.ay_stereo_abc)
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.opt_ay_stereo),
        summary = ayStereoLabel,
        enabled = !cfg.audioMuted && cfg.ayEnabled,
        onClick = { dlg.showAyStereoChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.audio_turbosound),
        checked = cfg.turbosoundEnabled,
        enabled = !cfg.audioMuted,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(turbosoundEnabled = c) } },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.audio_covox),
        checked = cfg.covoxEnabled,
        enabled = !cfg.audioMuted,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(covoxEnabled = c) } },
    )
    StormDsSeekBarPreferenceCard(
        title = stringResource(R.string.audio_beeper_vol),
        valueText = "${(cfg.beeperVolume * 100).roundToInt()}%",
        value = cfg.beeperVolume * 100f,
        valueRange = 0f..150f,
        formatValue = { "${it.roundToInt()}%" },
        enabled = !cfg.audioMuted,
        onValueChangeFinished = { v ->
            SpectrumPrefs.updateCoreConfig { it.copy(beeperVolume = (v / 100f).coerceIn(0f, 1.5f)) }
        },
    )
    StormDsSeekBarPreferenceCard(
        title = stringResource(R.string.audio_ay_vol),
        valueText = "${(cfg.ayVolume * 100).roundToInt()}%",
        value = cfg.ayVolume * 100f,
        valueRange = 0f..150f,
        formatValue = { "${it.roundToInt()}%" },
        enabled = !cfg.audioMuted && cfg.ayEnabled,
        onValueChangeFinished = { v ->
            SpectrumPrefs.updateCoreConfig { it.copy(ayVolume = (v / 100f).coerceIn(0f, 1.5f)) }
        },
    )
}

@Composable
internal fun SettingsControlsPageContent(
    cfg: SpectrumCoreConfig,
    dlg: SettingsDialogFlags,
    selectedControlSystem: SpectrumSystem,
    onSelectControlSystem: (SpectrumSystem) -> Unit,
    onOpenGamepadPage: (Int) -> Unit,
    onOpenSkinDialog: (SpectrumSystem) -> Unit,
    onOpenOverlayDialog: (SpectrumSystem) -> Unit,
    onOpenMagicStudioDialog: (SpectrumSystem) -> Unit,
    onOpenLayoutEditor: (SpectrumSystem) -> Unit,
) {
    StormDsPreferenceCategory(stringResource(R.string.ctrl_gamepad))
    StormDsPreferenceCard(
        title = "${stringResource(R.string.ctrl_gamepad)} - ${stringResource(R.string.player_1)}",
        summary = stringResource(R.string.ctrl_gamepad_sub),
        onClick = { onOpenGamepadPage(0) },
    )
    StormDsPreferenceCard(
        title = "${stringResource(R.string.ctrl_gamepad)} - ${stringResource(R.string.player_2)}",
        summary = stringResource(R.string.ctrl_gamepad_sub),
        onClick = { onOpenGamepadPage(1) },
    )
    val joyNames = listOf(
        stringResource(R.string.joy_kempston),
        stringResource(R.string.joy_sinclair1),
        stringResource(R.string.joy_sinclair2),
        stringResource(R.string.joy_cursor),
        stringResource(R.string.joy_fuller),
        stringResource(R.string.joy_md3),
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.opt_joystick_type),
        summary = joyNames.getOrElse(cfg.joystickType.coerceIn(0, 5)) { joyNames.first() },
        onClick = { dlg.showJoystickChoice = true },
    )

    StormDsPreferenceCategory(stringResource(R.string.ctrl_per_system_profile))
    StormSystemDropdown(
        selectedSystem = selectedControlSystem,
        onSelectSystem = onSelectControlSystem,
        highlighted = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    )

    val ov = SpectrumPrefs.getOverlayProfile(selectedControlSystem)
    val joyMode = SpectrumJoystickMode.fromId(ov.joystickProtocol)
    val joyModeLabel = when (joyMode) {
        SpectrumJoystickMode.AUTO -> stringResource(R.string.joy_auto_smart)
        SpectrumJoystickMode.KEMPSTON -> stringResource(R.string.joy_kempston)
        SpectrumJoystickMode.SINCLAIR_1 -> stringResource(R.string.joy_sinclair1)
        SpectrumJoystickMode.SINCLAIR_2 -> stringResource(R.string.joy_sinclair2)
        SpectrumJoystickMode.CURSOR -> stringResource(R.string.joy_cursor)
        SpectrumJoystickMode.QAOP_SPACE -> stringResource(R.string.joy_qaop_space)
        SpectrumJoystickMode.ZX_KM_ENTER -> stringResource(R.string.joy_zx_km_enter)
                    SpectrumJoystickMode.FULLER -> stringResource(R.string.joy_fuller)
                    SpectrumJoystickMode.CUSTOM_KEYS -> stringResource(R.string.joy_custom_redefine)
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.overlay_section_joy_protocol),
        summary = joyModeLabel,
        onClick = { dlg.showVirtualJoyModeChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.magic_studio_title),
        summary = stringResource(R.string.magic_studio_subtitle),
        onClick = { onOpenMagicStudioDialog(selectedControlSystem) },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.ctrl_screen_fmt, selectedControlSystem.label),
        summary = if (ov.portraitScreen.useCustom || ov.landscapeScreen.useCustom) stringResource(R.string.preset_custom) else stringResource(R.string.auto),
        onClick = { onOpenLayoutEditor(selectedControlSystem) },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.ctrl_overlay_fmt, selectedControlSystem.label),
        summary = ButtonThemeManager.resolve(ov.buttonStyle).localizedLabel(),
        onClick = { onOpenOverlayDialog(selectedControlSystem) },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.overlay_analog_stick),
        checked = ov.effectiveLeftControlMode(selectedControlSystem.isArcadePlatform) == 1,
        onCheckedChange = { c ->
            val nextMode = if (c) 1 else if (selectedControlSystem.isArcadePlatform) 2 else 0
            SpectrumPrefs.updateOverlayProfile(selectedControlSystem) {
                it.copy(leftControlMode = nextMode, useAnalogStick = (nextMode == 1))
            }
        },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.layout_comp_right_stick),
        summary = stringResource(R.string.layout_comp_right_stick_desc),
        checked = ov.showRightStick,
        onCheckedChange = { c -> SpectrumPrefs.updateOverlayProfile(selectedControlSystem) { it.copy(showRightStick = c) } },
    )
    if (ov.showRightStick) {
        val rsMode = RightStickMode.fromId(ov.rightStickMode)
        val rsModeLabel = stringResource(
            when (rsMode) {
                RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston
                RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1
                RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2
                RightStickMode.CURSOR -> R.string.rstick_mode_cursor
                RightStickMode.MOUSE -> R.string.rstick_mode_mouse
                RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom
            },
        )
        val rsModeDesc = stringResource(
            when (rsMode) {
                RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston_desc
                RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1_desc
                RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2_desc
                RightStickMode.CURSOR -> R.string.rstick_mode_cursor_desc
                RightStickMode.MOUSE -> R.string.rstick_mode_mouse_desc
                RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom_desc
            },
        )
        StormDsPreferenceCard(
            title = stringResource(R.string.right_stick_mode_title),
            summary = "$rsModeLabel\n$rsModeDesc",
            onClick = { dlg.showRightStickModeChoice = true },
        )
    }
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.ctrl_show_touch),
        summary = stringResource(R.string.ctrl_show_touch_sub),
        checked = cfg.showTouchControls,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showTouchControls = c) } },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.ctrl_hide_touch_gamepad),
        checked = cfg.hideTouchOnGamepad,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(hideTouchOnGamepad = c) } },
    )
    if (cfg.hideTouchOnGamepad) {
        StormDsSwitchPreferenceCard(
            title = stringResource(R.string.ctrl_keep_hotkeys_gamepad),
            summary = stringResource(R.string.ctrl_keep_hotkeys_gamepad_sub),
            checked = cfg.keepHotkeysOnGamepad,
            onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(keepHotkeysOnGamepad = c) } },
        )
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.ctrl_ff_mode),
        summary = stringResource(if (cfg.fastForwardMode.equals("hold", ignoreCase = true)) R.string.ctrl_ff_hold else R.string.ctrl_ff_toggle),
        onClick = { dlg.showFastForwardModeChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.sys_ff_speed),
        summary = formatFastForwardSpeedLabel(cfg.fastForwardMultiplier, stringResource(R.string.ff_speed_unlimited)),
        onClick = { dlg.showFastForwardChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.sys_rewind_speed),
        summary = formatRewindSpeedLabel(cfg.rewindSpeedMultiplier),
        enabled = cfg.rewindEnabled,
        onClick = { dlg.showRewindSpeedChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.vid_lock_screen_view),
        summary = stringResource(R.string.vid_lock_screen_view_sub),
        checked = cfg.screenViewLocked,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(screenViewLocked = c) } },
    )
}
