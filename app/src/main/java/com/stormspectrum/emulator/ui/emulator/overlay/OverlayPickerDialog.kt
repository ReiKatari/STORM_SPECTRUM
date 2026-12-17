package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.annotation.StringRes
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RetroArchShaderPreset
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.OverlayLayoutPreset
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.StormDropdownOption
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormPlatformDropdown
import com.stormspectrum.emulator.ui.common.StormShaderGalleryDialog
import com.stormspectrum.emulator.ui.common.StormSystemDropdown
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.stormgames.spectrum.NativeCore

private enum class OverlayPickerTab(@StringRes val labelRes: Int) {
    LAYOUT(R.string.pause_overlay),
    CONTROLS(R.string.sec_controls),
    VISUALS(R.string.rom_config_cat_video),
}

@StringRes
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
    romUri: String = "",
    romTitle: String = "",
    onOpenMagicStudio: (() -> Unit)? = null,
    onShaderChanged: ((SpectrumSystem, String) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(initialSystem) }
    var selectedSectionTab by remember { mutableStateOf(OverlayPickerTab.LAYOUT) }

    val coreCfg by SpectrumPrefs.coreConfigState
    val profile = SpectrumPrefs.overlayStates[activeTab] ?: SpectrumPrefs.defaultOverlayFor(activeTab)
    val selectedStyle = remember(profile.buttonStyle) { ButtonThemeManager.resolve(profile.buttonStyle) }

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
        fullScreen = true,
    ) {
        StormDialogImmersiveEffect()
        Spacer(Modifier.height(10.dp))

        // System Selector Dropdown (with ic_plat_*.png icons)
        StormSystemDropdown(
            selectedSystem = activeTab,
            onSelectSystem = { activeTab = it },
            highlighted = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
        )

        Spacer(Modifier.height(8.dp))

        // 3-Tab Section Switcher: Layout / Controls / Visuals & Shaders
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
                .padding(horizontal = 14.dp),
        ) {
            OverlayPickerTab.entries.forEach { tab ->
                val selected = selectedSectionTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.greenDim else colors.surface2)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) colors.green else colors.line,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable { selectedSectionTab = tab }
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(tab.labelRes),
                        color = if (selected) colors.green else colors.text2,
                        fontFamily = SpaceGrotesk,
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

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (selectedSectionTab) {
                OverlayPickerTab.LAYOUT -> OverlayPickerLayoutTab(
                    activeTab = activeTab,
                    romUri = romUri,
                    profile = profile,
                    coreCfg = coreCfg,
                    selectedStyle = selectedStyle,
                    onOpenMagicStudio = {
                        if (onOpenMagicStudio != null) {
                            onOpenMagicStudio()
                        } else {
                            showLocalMagicStudio = true
                        }
                    },
                )
                OverlayPickerTab.CONTROLS -> OverlayPickerControlsTab(
                    activeTab = activeTab,
                    profile = profile,
                    coreCfg = coreCfg,
                )
                OverlayPickerTab.VISUALS -> OverlayPickerVisualsTab(
                    activeTab = activeTab,
                    profile = profile,
                    selectedStyle = selectedStyle,
                    shaderPresets = shaderPresets,
                    passOptionsTick = passOptionsTick,
                    onPassOptionsUpdated = {
                        shaderListRefresh++
                        passOptionsTick++
                    },
                    onOpenShaderGallery = { showShaderGallery = true },
                    onShaderChanged = onShaderChanged,
                )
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
private fun OverlayPickerLayoutTab(
    activeTab: SpectrumSystem,
    romUri: String,
    profile: SystemOverlayProfile,
    coreCfg: SpectrumCoreConfig,
    selectedStyle: SpectrumButtonStyle,
    onOpenMagicStudio: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val currentPreset = OverlayLayoutPreset.fromKey(profile.layoutPreset)

    ThemePreviewSwatchCard(
        style = selectedStyle,
        systemLabel = activeTab.label,
        opacityPercent = profile.opacityPercent,
    )

    // Interactive Layout Editor + Custom Buttons & Profiles (Magic Studio)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.green)
                .clickable {
                    context.startActivity(LayoutEditorActivity.createIntent(context, activeTab, romUri))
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
                    lineHeight = 14.5.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    softWrap = true,
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .heightIn(min = 46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.greenDim)
                .border(1.dp, colors.green, RoundedCornerShape(12.dp))
                .clickable { onOpenMagicStudio() }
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
                    lineHeight = 14.5.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    softWrap = true,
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
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
            ) {
                pair.forEach { (presetId, labelRes) ->
                    val selected = !curScr.useCustom && curScr.screenPreset == presetId
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.green else colors.surface2)
                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable {
                                val nextAspect = if (presetId == 2) 2 else if (presetId == 3) 1 else 0
                                SpectrumPrefs.updateOverlayProfile(activeTab) { p ->
                                    p.copy(
                                        portraitScreen = p.portraitScreen.copy(
                                            useCustom = false,
                                            screenPreset = presetId,
                                            aspectMode = nextAspect,
                                        ),
                                        landscapeScreen = p.landscapeScreen.copy(
                                            useCustom = false,
                                            screenPreset = presetId,
                                            aspectMode = nextAspect,
                                        ),
                                    )
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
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
                            softWrap = true,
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

    // Layout Preset Dropdown
    SectionTitle(stringResource(R.string.overlay_section_layout))
    val layoutOptions = OverlayLayoutPreset.entries.map { preset ->
        StormDropdownOption(
            key = preset,
            label = stringResource(preset.labelRes()),
            vectorIcon = Icons.Filled.Dashboard,
        )
    }
    StormPlatformDropdown(
        options = layoutOptions,
        selectedKey = currentPreset,
        onSelect = { preset ->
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
        },
        highlighted = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
