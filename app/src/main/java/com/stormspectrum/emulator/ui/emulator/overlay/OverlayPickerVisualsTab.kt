package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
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
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RetroArchShaderPreset
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.Theme
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

@Composable
internal fun OverlayPickerVisualsTab(
    activeTab: SpectrumSystem,
    profile: SystemOverlayProfile,
    selectedStyle: SpectrumButtonStyle,
    shaderPresets: List<RetroArchShaderPreset>,
    passOptionsTick: Int,
    onPassOptionsUpdated: () -> Unit,
    onOpenShaderGallery: () -> Unit,
    onShaderChanged: ((SpectrumSystem, String) -> Unit)?,
) {
    val colors = watermelon
    val context = LocalContext.current

    ThemePreviewSwatchCard(
        style = selectedStyle,
        systemLabel = activeTab.label,
        opacityPercent = profile.opacityPercent,
    )

    // Button Theme Chips
    SectionTitle(stringResource(R.string.overlay_section_button_style))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ButtonThemeManager.STYLES.chunked(2).forEach { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
            ) {
                pair.forEach { st ->
                    val selected = profile.buttonStyle.equals(st.key, ignoreCase = true)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 44.dp)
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
                            lineHeight = 14.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 2,
                            softWrap = true,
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

    OverlayPickerShadersSection(
        activeTab = activeTab,
        profile = profile,
        shaderPresets = shaderPresets,
        passOptionsTick = passOptionsTick,
        context = context,
        onPassOptionsUpdated = onPassOptionsUpdated,
        onOpenShaderGallery = onOpenShaderGallery,
        onShaderChanged = onShaderChanged,
    )

    // Per-System UI Theme Selector
    SectionTitle(stringResource(R.string.overlay_system_theme_fmt, activeTab.label))
    val themeChoices = listOf("" to stringResource(R.string.theme_follow_app)) + Theme.entries.map { it.preferenceValue to it.displayName }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        themeChoices.chunked(2).forEach { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
            ) {
                pair.forEach { (key, label) ->
                    val selected = profile.uiThemeKey == key
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 40.dp)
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
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            softWrap = true,
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun ThemePreviewSwatchCard(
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
internal fun SectionTitle(text: String) {
    Text(
        text = text.uppercase(),
        color = watermelon.text2,
        fontFamily = WatermelonMono,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
internal fun SliderRow(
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
                    .padding(end = 8.dp),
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
internal fun ToggleLine(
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
                .padding(end = 8.dp),
        )
        StormDsSwitch(checked = checked, onCheckedChange = onToggle)
    }
}
