package com.stormspectrum.emulator.ui.emulator.overlay

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RetroArchShaderPreset
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.OverlayLayoutPreset
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.common.StormShaderGalleryDialog
import com.stormspectrum.emulator.ui.settings.InterlockInlineHint
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.Theme
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.stormgames.spectrum.NativeCore
import java.io.File

private val SHADER_OPTIONS = listOf(
    NativeCore.FILTER_CRT_SCANLINES to R.string.filter_crt_scanlines,
    NativeCore.FILTER_RGB_SUBPIXEL to R.string.filter_rgb_subpixel,
    NativeCore.FILTER_LCD_GRID to R.string.filter_lcd_grid,
    NativeCore.FILTER_SHARP_BILINEAR to R.string.filter_sharp_bilinear,
    NativeCore.FILTER_XBRZ_LITE to R.string.filter_xbrz_lite,
    NativeCore.FILTER_NEAREST to R.string.filter_nearest,
    NativeCore.FILTER_BILINEAR to R.string.filter_bilinear,
    NativeCore.FILTER_FSR1 to R.string.filter_fsr1,
    NativeCore.FILTER_FSR3 to R.string.filter_fsr3,
)

private fun OverlayLayoutPreset.labelRes(): Int = when (this) {
    OverlayLayoutPreset.CLASSIC_ARCADE -> R.string.preset_classic_arcade
    OverlayLayoutPreset.WIDE_GRIP -> R.string.preset_wide_grip
    OverlayLayoutPreset.COMPACT_MINIMAL -> R.string.preset_compact_minimal
    OverlayLayoutPreset.FLOATING_GLASS -> R.string.preset_floating_glass
    OverlayLayoutPreset.CUSTOM -> R.string.preset_custom
}

private fun SpectrumJoystickMode.labelRes(): Int = when (this) {
    SpectrumJoystickMode.AUTO -> R.string.joy_auto_smart
    SpectrumJoystickMode.KEMPSTON -> R.string.joy_kempston
    SpectrumJoystickMode.SINCLAIR_1 -> R.string.joy_sinclair1
    SpectrumJoystickMode.SINCLAIR_2 -> R.string.joy_sinclair2
    SpectrumJoystickMode.CURSOR -> R.string.joy_cursor
    SpectrumJoystickMode.QAOP_SPACE -> R.string.joy_qaop_space
    SpectrumJoystickMode.ZX_KM_ENTER -> R.string.joy_zx_km_enter
}

private fun RightStickMode.labelRes(): Int = when (this) {
    RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston
    RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1
    RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2
    RightStickMode.CURSOR -> R.string.rstick_mode_cursor
    RightStickMode.MOUSE -> R.string.rstick_mode_mouse
    RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom
}

private fun RightStickMode.descRes(): Int = when (this) {
    RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston_desc
    RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1_desc
    RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2_desc
    RightStickMode.CURSOR -> R.string.rstick_mode_cursor_desc
    RightStickMode.MOUSE -> R.string.rstick_mode_mouse_desc
    RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom_desc
}

@Composable
fun OverlayPickerDialog(
    initialSystem: SpectrumSystem,
    romUri: String = "",
    romTitle: String = "",
    onOpenMagicStudio: (() -> Unit)? = null,
    onShaderChanged: ((SpectrumSystem, String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(initialSystem) }

    val coreCfg by SpectrumPrefs.coreConfigState
    val profile = SpectrumPrefs.overlayStates[activeTab] ?: SpectrumPrefs.defaultOverlayFor(activeTab)
    val currentPreset = OverlayLayoutPreset.fromKey(profile.layoutPreset)
    val selectedStyle = remember(profile.buttonStyle) { ButtonThemeManager.resolve(profile.buttonStyle) }
    val selectedJoyMode = SpectrumJoystickMode.fromId(profile.joystickProtocol)

    var shaderListRefresh by remember { mutableIntStateOf(0) }
    var passOptionsTick by remember { mutableIntStateOf(0) }
    var shaderPresets by remember { mutableStateOf<List<RetroArchShaderPreset>>(emptyList()) }
    var showLocalMagicStudio by remember { mutableStateOf(false) }
    var showShaderGallery by remember { mutableStateOf(false) }

    LaunchedEffect(shaderListRefresh) {
        shaderPresets = withContext(Dispatchers.IO) {
            ShaderRepository.listPresets(context)
        }
    }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.overlay_title),
        subtitle = stringResource(R.string.overlay_subtitle),
        icon = Icons.Filled.Gamepad,
        iconTint = colors.green,
        maxWidth = 760.dp,
        maxHeightFraction = 0.85f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()
        Spacer(Modifier.height(10.dp))

        // Scrollable 10-System Switcher
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 14.dp, end = 14.dp, top = 0.dp, bottom = 0.dp),
        ) {
            SpectrumSystem.entries.forEach { sys ->
                val selected = sys == activeTab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.green else colors.surface2)
                        .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                        .clickable { activeTab = sys }
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = sys.label,
                        color = if (selected) colors.onAccent else colors.text,
                        fontFamily = WatermelonMono,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live Preview Swatch Card of Selected Theme
            ThemePreviewSwatchCard(
                style = selectedStyle,
                systemLabel = activeTab.label,
                opacityPercent = profile.opacityPercent,
            )

            // Interactive Layout Editor + Custom Buttons & Profiles (Magic Studio)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.green)
                        .clickable {
                            val intent = LayoutEditorActivity.createIntent(context, activeTab, romUri)
                            context.startActivity(intent)
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.OpenWith, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.overlay_open_layout_editor_desc, activeTab.label),
                            color = colors.onAccent,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.greenDim)
                        .border(1.dp, colors.green, RoundedCornerShape(12.dp))
                        .clickable {
                            if (onOpenMagicStudio != null) {
                                onOpenMagicStudio()
                            } else {
                                showLocalMagicStudio = true
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.magic_studio_open_cta),
                            color = colors.green,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // 1-Tap Screen Display Mode Presets
            SectionTitle(stringResource(R.string.ctrl_screen_fmt, activeTab.label))
            val curScr = profile.portraitScreen
            val screenPresets = listOf(
                0 to R.string.screen_preset_skin,
                1 to R.string.screen_preset_max,
                2 to R.string.screen_preset_fullscreen,
                3 to R.string.screen_preset_integer,
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                screenPresets.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { (presetId, labelRes) ->
                            val selected = !curScr.useCustom && curScr.screenPreset == presetId
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.green else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        SpectrumPrefs.updateOverlayProfile(activeTab) { p ->
                                            p.copy(
                                                portraitScreen = p.portraitScreen.copy(
                                                    useCustom = false,
                                                    screenPreset = presetId,
                                                    aspectMode = if (presetId == 2) 2 else if (presetId == 3) 1 else 0,
                                                ),
                                                landscapeScreen = p.landscapeScreen.copy(
                                                    useCustom = false,
                                                    screenPreset = presetId,
                                                    aspectMode = if (presetId == 2) 2 else if (presetId == 3) 1 else 0,
                                                ),
                                            )
                                        }
                                    }
                                    .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    color = if (selected) colors.onAccent else colors.text,
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            ToggleLine(
                title = stringResource(R.string.opt_show_console_skin),
                checked = coreCfg.showConsoleSkin,
                onToggle = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = c) } },
            )

            ToggleLine(
                title = stringResource(R.string.screen_hide_skin_fs),
                checked = curScr.hideSkinInFullscreen,
                onToggle = { c ->
                    SpectrumPrefs.updateOverlayProfile(activeTab) { p ->
                        p.copy(
                            portraitScreen = p.portraitScreen.copy(hideSkinInFullscreen = c),
                            landscapeScreen = p.landscapeScreen.copy(hideSkinInFullscreen = c),
                        )
                    }
                },
            )

            // 5 Layout Preset Chips
            SectionTitle(stringResource(R.string.overlay_section_layout))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                OverlayLayoutPreset.entries.forEach { preset ->
                    val selected = currentPreset == preset
                    Box(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.green else colors.surface2)
                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable {
                                val nextScale = when (preset) {
                                    OverlayLayoutPreset.COMPACT_MINIMAL -> 86
                                    OverlayLayoutPreset.WIDE_GRIP -> 108
                                    else -> 100
                                }
                                val nextAlpha = when (preset) {
                                    OverlayLayoutPreset.FLOATING_GLASS -> 64
                                    else -> profile.opacityPercent
                                }
                                SpectrumPrefs.updateOverlayProfile(activeTab) {
                                    it.copy(
                                        layoutPreset = preset.key,
                                        scalePercent = nextScale,
                                        opacityPercent = nextAlpha,
                                    )
                                }
                            }
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(preset.labelRes()),
                            color = if (selected) colors.onAccent else colors.text,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            // 16 Button Theme Chips
            SectionTitle(stringResource(R.string.overlay_section_button_style))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ButtonThemeManager.STYLES.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { st ->
                            val selected = profile.buttonStyle.equals(st.key, ignoreCase = true)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.greenDim else colors.surface2)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) colors.green else colors.line,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable {
                                        SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(buttonStyle = st.key) }
                                    }
                                    .padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .background(Brush.verticalGradient(listOf(st.fire1Top, st.fire1Bottom)))
                                            .border(1.dp, st.glow, CircleShape),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clip(CircleShape)
                                            .background(Brush.verticalGradient(listOf(st.fire2Top, st.fire2Bottom)))
                                            .border(1.dp, st.glow, CircleShape),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = st.localizedLabel(),
                                    color = if (selected) colors.green else colors.text,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            OverlayCustomizationSection(
                customAccentHex = profile.customAccentColorHex,
                stickStyle = profile.stickStyle,
                hotkeyStyle = profile.hotkeyStyle,
                buttonIconOverrides = profile.buttonIconOverrides,
                onAccentChanged = { hex -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(customAccentColorHex = hex) } },
                onStickStyleChanged = { st -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(stickStyle = st) } },
                onHotkeyStyleChanged = { hs -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(hotkeyStyle = hs) } },
                onButtonIconChanged = { btnId, iconKey ->
                    SpectrumPrefs.updateOverlayProfile(activeTab) { p ->
                        val next = p.buttonIconOverrides.toMutableMap()
                        if (iconKey.isBlank()) next.remove(btnId) else next[btnId] = iconKey
                        p.copy(buttonIconOverrides = next)
                    }
                },
            )

            // Touch Joystick Protocol Selector
            SectionTitle(stringResource(R.string.overlay_section_joy_protocol))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                SpectrumJoystickMode.entries.forEach { mode ->
                    val selected = selectedJoyMode == mode
                    Box(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.green else colors.surface2)
                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable {
                                SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(joystickProtocol = mode.id) }
                            }
                            .padding(start = 11.dp, end = 11.dp, top = 8.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(mode.labelRes()),
                            color = if (selected) colors.onAccent else colors.text,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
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
            ToggleLine(
                title = stringResource(R.string.overlay_analog_stick),
                checked = profile.useAnalogStick,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(useAnalogStick = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.layout_comp_right_stick),
                checked = profile.showRightStick,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showRightStick = c) } },
            )
            if (profile.showRightStick) {
                val activeRsMode = RightStickMode.fromId(profile.rightStickMode)
                SectionTitle(stringResource(R.string.right_stick_mode_title))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    RightStickMode.entries.forEach { mode ->
                        val selected = activeRsMode == mode
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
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
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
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
            ToggleLine(
                title = stringResource(R.string.overlay_separate_fire),
                checked = profile.separateFireButtons,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(separateFireButtons = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.overlay_turbo_fire),
                checked = profile.turboFireEnabled,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(turboFireEnabled = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.overlay_ff_hold_mode),
                checked = profile.fastForwardHoldMode,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(fastForwardHoldMode = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.overlay_haptics),
                checked = profile.hapticsEnabled,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(hapticsEnabled = c) } },
            )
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

            // Button Visibility Toggles
            SectionTitle(stringResource(R.string.overlay_section_visibility))
            ToggleLine(
                title = stringResource(R.string.layout_comp_dpad),
                checked = profile.showDpad,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showDpad = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.layout_comp_fire1),
                checked = profile.showFire1Btn,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showFire1Btn = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.layout_comp_fire2),
                checked = profile.showFire2Btn,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showFire2Btn = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.layout_comp_space),
                checked = profile.showSpaceBtn,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showSpaceBtn = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.layout_comp_enter),
                checked = profile.showEnterBtn,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showEnterBtn = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.overlay_quick_strip),
                checked = profile.showQuickStrip,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showQuickStrip = c) } },
            )
            if (profile.showQuickStrip) {
                ToggleLine(
                    title = stringResource(R.string.qbtn_menu),
                    checked = profile.showMenuBtn,
                    onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showMenuBtn = c) } },
                )
                ToggleLine(
                    title = stringResource(R.string.act_rewind),
                    checked = profile.showRewindBtn,
                    onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showRewindBtn = c) } },
                )
                ToggleLine(
                    title = stringResource(R.string.act_fast_forward),
                    checked = profile.showFastForwardBtn,
                    onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showFastForwardBtn = c) } },
                )
                ToggleLine(
                    title = stringResource(R.string.act_quick_save),
                    checked = profile.showQuickSaveBtn,
                    onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showQuickSaveBtn = c) } },
                )
                ToggleLine(
                    title = stringResource(R.string.act_quick_load),
                    checked = profile.showQuickLoadBtn,
                    onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showQuickLoadBtn = c) } },
                )
            }
            ToggleLine(
                title = stringResource(R.string.overlay_show_kbd_btn),
                checked = profile.showKeyboardBtn,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showKeyboardBtn = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.overlay_show_tape_btn),
                checked = profile.showTapeBtn,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showTapeBtn = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.overlay_show_jump_btn),
                checked = profile.showJumpBtn,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showJumpBtn = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.overlay_show_turbo_btn),
                checked = profile.showTurboBtn,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showTurboBtn = c) } },
            )
            ToggleLine(
                title = stringResource(R.string.overlay_show_screenshot_btn),
                checked = profile.showScreenshotBtn,
                onToggle = { c -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showScreenshotBtn = c) } },
            )

            // RetroArch librashader preset (.slangp / .glslp / .glsl / .slang / .zip)
            val activeShaderPreset = remember(shaderPresets, profile.retroArchShaderPath) {
                shaderPresets.firstOrNull { it.path == profile.retroArchShaderPath }
            }
            val activeShaderTitle = activeShaderPreset?.localizedName()
                ?: if (profile.retroArchShaderPath.isBlank()) stringResource(R.string.shader_off_name)
                else File(profile.retroArchShaderPath).nameWithoutExtension
            val activeShaderDesc = activeShaderPreset?.localizedDescription()
                ?: if (profile.retroArchShaderPath.isBlank()) stringResource(R.string.shader_off_desc)
                else profile.retroArchShaderPath

            SectionTitle(stringResource(R.string.overlay_section_slangp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (profile.retroArchShaderPath.isNotBlank()) colors.greenDim else colors.surface2)
                    .border(1.dp, if (profile.retroArchShaderPath.isNotBlank()) colors.green else colors.line, RoundedCornerShape(12.dp))
                    .clickable { showShaderGallery = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(colors.green.copy(alpha = 0.14f)),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = activeShaderTitle,
                        color = if (profile.retroArchShaderPath.isNotBlank()) colors.green else colors.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = activeShaderDesc,
                        color = colors.text2,
                        fontSize = 10.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.green)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.vid_shaders),
                        color = colors.onAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            if (profile.retroArchShaderPath.isNotBlank()) {
                val pass0 = remember(profile.retroArchShaderPath, passOptionsTick) {
                    ShaderRepository.readPresetPass0Options(profile.retroArchShaderPath)
                }
                val isCustomClone = profile.retroArchShaderPath.endsWith("_custom.slangp")
                val applyPass0: (Boolean, String, String, Boolean) -> Unit = { fl, st, sc, restoreDefault ->
                    val curFile = File(profile.retroArchShaderPath)
                    val builtInOrig = if (restoreDefault && isCustomClone) {
                        File(ShaderRepository.shadersDir(context), curFile.name.removeSuffix("_custom.slangp") + ".slangp")
                            .takeIf { it.isFile }
                    } else {
                        null
                    }
                    val newPath = if (builtInOrig != null) {
                        builtInOrig.absolutePath
                    } else {
                        ShaderRepository.updatePresetPass0Options(
                            presetPath = profile.retroArchShaderPath,
                            filterLinear = fl,
                            scaleType = st,
                            scale = sc,
                            context = context,
                        )
                    }
                    SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(retroArchShaderPath = newPath) }
                    runCatching { NativeCore.setLibrashaderPreset(newPath) }
                    onShaderChanged?.invoke(activeTab, newPath)
                    shaderListRefresh++
                    passOptionsTick++
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.shader_pass0_options_title),
                        color = colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.shader_pass0_filter_label),
                            color = colors.text2,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(56.dp),
                        )
                        listOf(
                            false to stringResource(R.string.shader_filter_nearest),
                            true to stringResource(R.string.shader_filter_linear),
                        ).forEach { (linearVal, label) ->
                            val sel = pass0.filterLinear == linearVal
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.green else colors.surface)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                                    .clickable { applyPass0(linearVal, pass0.scaleType, pass0.scale, false) }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (sel) colors.onAccent else colors.text,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = stringResource(R.string.shader_pass0_scale_label),
                            color = colors.text2,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.width(56.dp),
                        )
                        val scaleChoices = listOf(
                            Triple(stringResource(R.string.shader_scale_default), "viewport", "1.0") to true,
                            Triple("1x", "source", "1.0") to false,
                            Triple("2x", "source", "2.0") to false,
                            Triple("3x", "source", "3.0") to false,
                            Triple("4x", "source", "4.0") to false,
                            Triple(stringResource(R.string.shader_scale_viewport), "viewport", "1.0") to false,
                        )
                        scaleChoices.forEach { (spec, isDefaultBtn) ->
                            val (lbl, st, sc) = spec
                            val sel = when {
                                isDefaultBtn -> !isCustomClone && pass0.scaleType == "viewport"
                                st == "viewport" -> (isCustomClone || !File(profile.retroArchShaderPath).parentFile?.name.equals("shaders", true)) && pass0.scaleType == "viewport"
                                else -> pass0.scaleType == "source" && pass0.scale.startsWith(sc.substringBefore('.'))
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) colors.green else colors.surface)
                                    .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                                    .clickable { applyPass0(pass0.filterLinear, st, sc, isDefaultBtn) }
                                    .padding(horizontal = 9.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = lbl,
                                    color = if (sel) colors.onAccent else colors.text,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // Built-in Video Filter & Upscaler
            val slangpActive = profile.retroArchShaderPath.isNotBlank()
            val isMaxPerf = SpectrumPrefs.getEffectiveOptimizationProfile() == NativeCore.OPT_PERFORMANCE ||
                SpectrumPrefs.coreConfigState.value.optimizationProfile == NativeCore.OPT_PERFORMANCE
            SectionTitle(stringResource(R.string.overlay_section_video_filter))
            if (slangpActive) {
                InterlockInlineHint(
                    message = stringResource(R.string.video_interlock_locked_by_slangp),
                    actionLabel = stringResource(R.string.video_interlock_clear_slangp),
                    isWarning = true,
                    onAction = {
                        SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(retroArchShaderPath = "") }
                        runCatching { NativeCore.setLibrashaderPreset("") }
                        onShaderChanged?.invoke(activeTab, "")
                    },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SHADER_OPTIONS.forEach { (mode, titleRes) ->
                    val selected = profile.shaderOverlay == mode
                    val lockedByMaxPerf = mode == NativeCore.FILTER_FSR3 && isMaxPerf
                    val rowEnabled = !slangpActive && !lockedByMaxPerf
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (rowEnabled) 1f else 0.48f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.greenDim else colors.surface2)
                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable(enabled = rowEnabled) {
                                SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(shaderOverlay = mode, retroArchShaderPath = "") }
                                SpectrumPrefs.updateCoreConfig { it.copy(videoFilter = mode) }
                                runCatching { NativeCore.setLibrashaderPreset("") }
                                onShaderChanged?.invoke(activeTab, "")
                            }
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                    ) {
                        Text(stringResource(titleRes), color = if (selected) colors.green else colors.text, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                        if (lockedByMaxPerf && !slangpActive) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFFF59E0B).copy(alpha = 0.2f))
                                    .padding(start = 5.dp, end = 5.dp, top = 2.dp, bottom = 2.dp),
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(10.dp))
                                Text(
                                    text = stringResource(R.string.video_interlock_locked_by_max_perf_tag),
                                    color = Color(0xFFF59E0B),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        } else if (selected) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Per-System UI Theme Selector
            SectionTitle(stringResource(R.string.overlay_system_theme_fmt, activeTab.label))
            val themeChoices = listOf("" to stringResource(R.string.theme_follow_app)) + Theme.entries.map { it.preferenceValue to it.displayName }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                themeChoices.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { (key, label) ->
                            val selected = profile.uiThemeKey == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.green else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable { SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(uiThemeKey = key) } }
                                    .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) colors.onAccent else colors.text,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showShaderGallery) {
        StormShaderGalleryDialog(
            activeShaderPath = profile.retroArchShaderPath,
            initialPresets = shaderPresets,
            onApply = { chosen ->
                SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(retroArchShaderPath = chosen.path) }
                runCatching { NativeCore.setLibrashaderPreset(chosen.path) }
                onShaderChanged?.invoke(activeTab, chosen.path)
                shaderListRefresh++
                passOptionsTick++
                showShaderGallery = false
            },
            onImported = { shaderListRefresh++ },
            onDismiss = { showShaderGallery = false },
        )
    }

    if (showLocalMagicStudio) {
        val detectedScheme = remember(romTitle, activeTab) {
            SpectrumGameControlDb.resolveForGame(romTitle, activeTab, 0, SpectrumJoystickMode.AUTO)
        }
        MagicControlsStudioDialog(
            system = activeTab,
            romKey = romUri,
            gameTitle = romTitle.ifBlank { activeTab.fullName },
            detectedSchemeName = detectedScheme.schemeName,
            onOpenPositionEditor = { _ ->
                showLocalMagicStudio = false
                context.startActivity(LayoutEditorActivity.createIntent(context, activeTab, romUri))
            },
            onDismiss = { showLocalMagicStudio = false },
        )
    }
}

@Composable
private fun ThemePreviewSwatchCard(
    style: SpectrumButtonStyle,
    systemLabel: String,
    opacityPercent: Int,
) {
    val colors = watermelon
    val previewAlpha = (opacityPercent.coerceIn(20, 100) / 100f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF0A0F1D), Color(0xFF05070D))))
            .border(1.2.dp, style.glow.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "${stringResource(R.string.overlay_theme_preview)} - $systemLabel",
                color = Color(0xFF94A3B8),
                fontFamily = WatermelonMono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = style.localizedLabel(),
                color = style.glow,
                fontFamily = SpaceGrotesk,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(previewAlpha),
        ) {
            // Mini D-Pad + KBD preview
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(style.dpadBgTop, style.dpadBgBottom)))
                        .border(1.5.dp, style.dpadBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("+", color = style.labelColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.verticalGradient(listOf(style.auxTop, style.auxBottom)))
                        .border(1.dp, style.glow.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .padding(start = 10.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("KBD", color = style.labelColor, fontFamily = WatermelonMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Mini SPACE / ENTER pills
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("SPC", "ENT").forEach { pill ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(style.pillBg)
                            .border(1.dp, style.dpadBorder, RoundedCornerShape(20.dp))
                            .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        Text(pill, color = style.labelColor, fontFamily = WatermelonMono, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Mini F2 / F1 buttons
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(style.fire2Top, style.fire2Bottom)))
                        .border(1.3.dp, style.glow, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("F2", color = style.labelColor, fontFamily = SpaceGrotesk, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(style.fire1Top, style.fire1Bottom)))
                        .border(1.5.dp, style.glow, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("F1", color = style.labelColor, fontFamily = SpaceGrotesk, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(colors.green.copy(alpha = 0.2f), style.glow, colors.green.copy(alpha = 0.2f)))),
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        color = watermelon.text2,
        fontFamily = WatermelonMono,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = label,
                color = colors.text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 0.dp, end = 8.dp, top = 0.dp, bottom = 0.dp),
            )
            Text(
                text = valueText,
                color = colors.green,
                fontFamily = WatermelonMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = colors.green,
                activeTrackColor = colors.green,
                inactiveTrackColor = colors.surface3,
            ),
        )
    }
}

@Composable
private fun ToggleLine(
    title: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(watermelon.surface2)
            .border(1.dp, watermelon.line, RoundedCornerShape(10.dp))
            .clickable { onToggle(!checked) }
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Text(
            text = title,
            color = watermelon.text,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .padding(start = 0.dp, end = 8.dp, top = 0.dp, bottom = 0.dp),
        )
        StormDsSwitch(checked = checked, onCheckedChange = onToggle)
    }
}
