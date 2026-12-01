package com.stormspectrum.emulator.ui.emulator.overlay

import android.content.Intent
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
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gamepad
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RetroArchShaderPreset
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.OverlayLayoutPreset
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormModalDialog
import com.stormspectrum.emulator.ui.common.WatermelonSwitch
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.stormgames.spectrum.NativeCore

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

@Composable
fun OverlayPickerDialog(
    initialSystem: SpectrumSystem,
    onShaderChanged: ((SpectrumSystem, String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(initialSystem) }

    val profile = SpectrumPrefs.overlayStates[activeTab] ?: SpectrumPrefs.defaultOverlayFor(activeTab)
    val currentPreset = OverlayLayoutPreset.fromKey(profile.layoutPreset)
    var shaderListRefresh by remember { mutableIntStateOf(0) }
    val shaderPresets = remember(shaderListRefresh) { ShaderRepository.listPresets(context) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { ShaderRepository.ensureExtracted(context) }
        shaderListRefresh++
    }

    val importShaderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val doc = DocumentFile.fromSingleUri(context, uri)
                val name = doc?.name ?: "custom.slangp"
                val imported = ShaderRepository.importCustomShader(context, uri, name)
                if (imported != null) {
                    shaderListRefresh++
                    Toast.makeText(context, context.getString(R.string.shader_import_success, name), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.shader_import_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    StormModalDialog(onDismissRequest = onDismiss, showBottomBackButton = true, maxWidth = 560.dp) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            elevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.line, RoundedCornerShape(18.dp)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Gamepad, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.overlay_title),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.overlay_subtitle),
                            color = colors.text2,
                            fontSize = 11.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = colors.text2, modifier = Modifier.size(16.dp))
                    }
                }

                // 10-System Switcher
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    SpectrumSystem.entries.forEach { sys ->
                        val active = activeTab == sys
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.green else colors.surface2)
                                .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(10.dp))
                                .clickable { activeTab = sys }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = sys.label,
                                color = if (active) colors.onAccent else colors.text2,
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 510.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                ) {
                    // Button Theme Style
                    SectionTitle(stringResource(R.string.overlay_section_button_style))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        ButtonThemeManager.STYLES.forEach { st ->
                            val selected = profile.buttonStyle == st.key
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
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
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(st.fire1Top, st.fire2Top)))
                                        .border(1.dp, st.dpadBorder, CircleShape),
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = st.localizedLabel(),
                                    color = if (selected) colors.green else colors.text,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }

                    // Layout Presets + Editor launch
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.green else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        val nextScale = when (preset) {
                                            OverlayLayoutPreset.COMPACT_MINIMAL -> 85
                                            OverlayLayoutPreset.WIDE_GRIP -> 110
                                            else -> 100
                                        }
                                        val nextAlpha = when (preset) {
                                            OverlayLayoutPreset.FLOATING_GLASS -> 62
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
                                    .padding(horizontal = 11.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = stringResource(preset.labelRes()),
                                    color = if (selected) colors.onAccent else colors.text2,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.green.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable {
                                val intent = LayoutEditorActivity.createIntent(context, activeTab)
                                context.startActivity(intent)
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    ) {
                        Icon(Icons.Filled.OpenWith, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.overlay_open_layout_editor),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = stringResource(R.string.overlay_open_layout_editor_desc, activeTab.label),
                                color = colors.text2,
                                fontSize = 11.sp,
                            )
                        }
                    }

                    // Geometry & Behavior
                    SectionTitle(stringResource(R.string.overlay_section_tuning))
                    SliderRow(
                        label = stringResource(R.string.overlay_opacity),
                        valueText = "${profile.opacityPercent}%",
                        value = profile.opacityPercent.toFloat(),
                        range = 15f..100f,
                        onChange = { v -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(opacityPercent = v.toInt()) } },
                    )
                    SliderRow(
                        label = stringResource(R.string.overlay_button_scale),
                        valueText = "${profile.scalePercent}%",
                        value = profile.scalePercent.toFloat(),
                        range = 65f..145f,
                        onChange = { v -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(scalePercent = v.toInt()) } },
                    )
                    ToggleLine(
                        title = stringResource(R.string.overlay_analog_stick),
                        checked = profile.useAnalogStick,
                        onToggle = { v -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(useAnalogStick = v) } },
                    )
                    ToggleLine(
                        title = stringResource(R.string.overlay_separate_fire),
                        checked = profile.separateFireButtons,
                        onToggle = { v -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(separateFireButtons = v) } },
                    )
                    if (!profile.separateFireButtons) {
                        SliderRow(
                            label = stringResource(R.string.overlay_fire_spacing),
                            valueText = "${profile.fireSpacingPercent}%",
                            value = profile.fireSpacingPercent.toFloat(),
                            range = 110f..220f,
                            onChange = { v -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(fireSpacingPercent = v.toInt()) } },
                        )
                    }
                    ToggleLine(
                        title = stringResource(R.string.overlay_show_kbd_btn),
                        checked = profile.showKeyboardBtn,
                        onToggle = { v -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showKeyboardBtn = v) } },
                    )
                    ToggleLine(
                        title = stringResource(R.string.overlay_show_tape_btn),
                        checked = profile.showTapeBtn,
                        onToggle = { v -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(showTapeBtn = v) } },
                    )
                    ToggleLine(
                        title = stringResource(R.string.overlay_haptics),
                        checked = profile.hapticsEnabled,
                        onToggle = { v -> SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(hapticsEnabled = v) } },
                    )

                    // Built-in Shader & Video Filter
                    SectionTitle(stringResource(R.string.overlay_section_video_filter))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        SHADER_OPTIONS.forEach { (filterId, labelRes) ->
                            val selected = profile.shaderOverlay == filterId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.green else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(shaderOverlay = filterId) }
                                        SpectrumPrefs.updateCoreConfig { it.copy(videoFilter = filterId) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    color = if (selected) colors.onAccent else colors.text2,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    // RetroArch librashader preset (.slangp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SectionTitle(stringResource(R.string.overlay_section_slangp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                                .clickable { importShaderLauncher.launch(arrayOf("*/*")) }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.shader_import_btn), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        shaderPresets.forEach { preset: RetroArchShaderPreset ->
                            val selected = profile.retroArchShaderPath == preset.path
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        SpectrumPrefs.updateOverlayProfile(activeTab) { it.copy(retroArchShaderPath = preset.path) }
                                        onShaderChanged?.invoke(activeTab, preset.path)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.localizedName(), color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text(preset.localizedDescription(), color = colors.text2, fontSize = 10.sp)
                                }
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        color = watermelon.text2,
        fontFamily = WatermelonMono,
        fontSize = 10.sp,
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
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(label, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(valueText, color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.green,
                activeTrackColor = colors.green,
                inactiveTrackColor = colors.surface2,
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
            .clip(RoundedCornerShape(10.dp))
            .background(watermelon.surface2)
            .border(1.dp, watermelon.line, RoundedCornerShape(10.dp))
            .clickable { onToggle(!checked) }
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(title, color = watermelon.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        WatermelonSwitch(checked = checked, onCheckedChange = onToggle)
    }
}
