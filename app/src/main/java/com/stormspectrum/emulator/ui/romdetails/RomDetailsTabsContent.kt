package com.stormspectrum.emulator.ui.romdetails

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RaAchievementBadge
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.RetroAchievementsClient
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CheatItem
import com.stormspectrum.emulator.model.PerGameSpectrumConfig
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormChoiceOption
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.common.StormSettingsChoiceDialog
import com.stormspectrum.emulator.ui.emulator.overlay.LayoutEditorActivity
import com.stormspectrum.emulator.ui.emulator.overlay.MagicControlsStudioDialog
import com.stormspectrum.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinPickerDialog
import com.stormspectrum.emulator.ui.ra.AchievementDetailOverlay
import com.stormspectrum.emulator.ui.ra.WatermelonAchievementList
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.launch
import org.json.JSONArray
import ru.stormgames.spectrum.NativeCore
import java.util.Locale
import java.util.UUID

private enum class RomConfigCategory(val titleRes: Int) {
    ALL(R.string.rom_config_cat_all),
    SYSTEM(R.string.rom_config_cat_system),
    VIDEO(R.string.rom_config_cat_video),
    SCREENS_SKINS(R.string.rom_config_cat_screens),
    AUDIO_CONTROLS(R.string.rom_config_cat_audio),
}

@Composable
fun RomConfigTab(
    rom: RomEntry,
    hasCustomCover: Boolean,
    hasSaveFile: Boolean,
    onToggleFavorite: () -> Unit,
    onSetCustomName: (String) -> Unit,
    onSetSubmodelOverride: (Int) -> Unit,
    onPickSoftPatch: () -> Unit,
    onClearSoftPatch: () -> Unit,
    onPickCustomCover: () -> Unit,
    onRefreshAutoCover: () -> Unit,
    onResetCustomCover: () -> Unit,
    onSendSaveFile: () -> Unit,
    onImportSaveFile: () -> Unit,
    onResetPlayStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val cfg = SpectrumPrefs.coreConfigState.value
    val romKey = remember(rom.uriString) { RomRepository.getRomStorageKey(rom) }
    var perGame by remember(romKey) { mutableStateOf(SpectrumPrefs.getPerGameConfig(romKey)) }
    var selectedCategory by remember { mutableStateOf(RomConfigCategory.ALL) }

    var showRenameDialog by remember { mutableStateOf(false) }
    var showSubmodelDialog by remember { mutableStateOf(false) }
    var showJitDialog by remember { mutableStateOf(false) }
    var showTurboDialog by remember { mutableStateOf(false) }
    var showJoyDialog by remember { mutableStateOf(false) }
    var showTapeFastDialog by remember { mutableStateOf(false) }
    var showVideoFilterDialog by remember { mutableStateOf(false) }
    var showBorderDialog by remember { mutableStateOf(false) }
    var showPaletteDialog by remember { mutableStateOf(false) }
    var showAspectDialog by remember { mutableStateOf(false) }
    var showAyDialog by remember { mutableStateOf(false) }
    var showAyStereoDialog by remember { mutableStateOf(false) }
    var showResetStatsDialog by remember { mutableStateOf(false) }
    var showResetConfigDialog by remember { mutableStateOf(false) }
    var showSkinPicker by remember { mutableStateOf(false) }
    var showOverlayPicker by remember { mutableStateOf(false) }
    var showMagicStudio by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        MagicProfileRepository.init(context)
    }
    val magicProfiles by MagicProfileRepository.profilesState
    val magicBindings by MagicProfileRepository.romBindingsState
    val overlayProfile = SpectrumPrefs.overlayStates[rom.spectrumSystem] ?: SpectrumPrefs.defaultOverlayFor(rom.spectrumSystem)
    val detectedScheme = remember(rom.displayTitle, rom.spectrumSystem, overlayProfile.joystickProtocol) {
        SpectrumGameControlDb.resolveForGame(
            title = rom.displayTitle,
            system = rom.spectrumSystem,
            detectedCoreScheme = 0,
            userMode = SpectrumJoystickMode.fromId(overlayProfile.joystickProtocol),
        )
    }
    val boundMagicProfile = remember(magicProfiles, magicBindings, rom.uriString) {
        magicBindings[rom.uriString]?.let { id -> magicProfiles.firstOrNull { it.id == id } }
    }

    fun savePerGame(transform: (PerGameSpectrumConfig) -> PerGameSpectrumConfig) {
        val next = transform(perGame)
        perGame = next
        SpectrumPrefs.savePerGameConfig(romKey, next)
    }

    val effectiveSubmodelOverride = perGame.submodelOverride ?: rom.submodelOverride
    val globalSubmodelLabel = rom.spectrumSystem.findSubmodel(
        if (cfg.activeSystem == rom.systemId && cfg.activeSubmodel != NativeCore.MODEL_AUTO) {
            cfg.activeSubmodel
        } else {
            rom.spectrumSystem.defaultSubmodel
        },
    ).label
    val submodelSummary = if (effectiveSubmodelOverride != NativeCore.MODEL_AUTO) {
        rom.spectrumSystem.findSubmodel(effectiveSubmodelOverride).label
    } else {
        stringResource(R.string.use_global_with_value_fmt, globalSubmodelLabel)
    }

    val jitOptions = listOf(
        Triple(null, R.string.use_global_setting, null),
        Triple(NativeCore.JIT_AUTO, R.string.compiler_profile_auto, R.string.compiler_profile_auto_desc),
        Triple(NativeCore.JIT_COMPATIBILITY, R.string.compiler_profile_compatibility, R.string.compiler_profile_compatibility_desc),
        Triple(NativeCore.JIT_BALANCED, R.string.compiler_profile_balanced, R.string.compiler_profile_balanced_desc),
        Triple(NativeCore.JIT_PERFORMANCE, R.string.compiler_profile_performance, R.string.compiler_profile_performance_desc),
        Triple(NativeCore.JIT_ULTRA, R.string.compiler_profile_ultra, R.string.compiler_profile_ultra_desc),
    )
    val globalJitRes = jitOptions.firstOrNull { it.first == cfg.jitMode }?.second ?: R.string.compiler_profile_auto
    val globalJitLabel = stringResource(globalJitRes)
    val jitSummary = perGame.jitMode?.let { mode ->
        val entry = jitOptions.firstOrNull { it.first == mode }
        if (entry != null) {
            val t = stringResource(entry.second)
            val d = entry.third?.let { stringResource(it) }
            if (d != null) "$t - $d" else t
        } else globalJitLabel
    } ?: stringResource(R.string.use_global_with_value_fmt, globalJitLabel)

    val turboOptions = listOf(
        Triple(null, R.string.use_global_setting, null),
        Triple(0, R.string.cpu_turbo_native, R.string.cpu_turbo_native_desc),
        Triple(7, null, R.string.cpu_turbo_7_desc),
        Triple(14, null, R.string.cpu_turbo_14_desc),
        Triple(28, null, R.string.cpu_turbo_28_desc),
        Triple(56, null, R.string.cpu_turbo_56_desc),
    )
    val nativeTurboLabel = stringResource(R.string.cpu_turbo_native)
    val turboLabelFor: (Int) -> String = { mhz ->
        if (mhz <= 0) nativeTurboLabel else "$mhz MHz"
    }
    val turboDescFor: (Int) -> Int = { mhz ->
        when (mhz) {
            7 -> R.string.cpu_turbo_7_desc
            14 -> R.string.cpu_turbo_14_desc
            28 -> R.string.cpu_turbo_28_desc
            56 -> R.string.cpu_turbo_56_desc
            else -> R.string.cpu_turbo_native_desc
        }
    }
    val turboSummary = perGame.cpuTurboMhz?.let { mhz ->
        "${turboLabelFor(mhz)} - ${stringResource(turboDescFor(mhz))}"
    } ?: stringResource(R.string.use_global_with_value_fmt, turboLabelFor(cfg.cpuTurboMhz))

    val joyOptions = listOf(
        null to R.string.use_global_setting,
        NativeCore.JOY_TYPE_KEMPSTON to R.string.joy_kempston,
        NativeCore.JOY_TYPE_SINCLAIR_1 to R.string.joy_sinclair1,
        NativeCore.JOY_TYPE_SINCLAIR_2 to R.string.joy_sinclair2,
        NativeCore.JOY_TYPE_CURSOR to R.string.joy_cursor,
        NativeCore.JOY_TYPE_FULLER to R.string.joy_fuller,
    )
    val globalJoyRes = joyOptions.firstOrNull { it.first == cfg.joystickType }?.second ?: R.string.joy_kempston
    val globalJoyLabel = stringResource(globalJoyRes)
    val joySummary = perGame.joystickType?.let { jt ->
        stringResource(joyOptions.firstOrNull { it.first == jt }?.second ?: globalJoyRes)
    } ?: stringResource(R.string.use_global_with_value_fmt, globalJoyLabel)

    @Composable
    fun boolTriStateLabel(ov: Boolean?, globalVal: Boolean): String = when (ov) {
        true -> stringResource(R.string.enabled)
        false -> stringResource(R.string.disabled)
        null -> stringResource(
            R.string.use_global_with_value_fmt,
            if (globalVal) stringResource(R.string.enabled) else stringResource(R.string.disabled),
        )
    }

    val filterOptions = listOf(
        Triple(null, R.string.use_global_setting, null),
        Triple(NativeCore.FILTER_NEAREST, R.string.filter_nearest, R.string.filter_nearest_desc),
        Triple(NativeCore.FILTER_BILINEAR, R.string.filter_bilinear, R.string.filter_bilinear_desc),
        Triple(NativeCore.FILTER_LCD_GRID, R.string.filter_lcd_grid, R.string.filter_lcd_grid_desc),
        Triple(NativeCore.FILTER_CRT_SCANLINES, R.string.filter_crt_scanlines, R.string.filter_crt_scanlines_desc),
        Triple(NativeCore.FILTER_RGB_SUBPIXEL, R.string.filter_rgb_subpixel, R.string.filter_rgb_subpixel_desc),
        Triple(NativeCore.FILTER_XBRZ_LITE, R.string.filter_xbrz_lite, R.string.filter_xbrz_lite_desc),
        Triple(NativeCore.FILTER_SHARP_BILINEAR, R.string.filter_sharp_bilinear, R.string.filter_sharp_bilinear_desc),
        Triple(NativeCore.FILTER_FSR1, R.string.filter_fsr1, R.string.filter_fsr1_desc),
        Triple(NativeCore.FILTER_FSR3, R.string.filter_fsr3, R.string.filter_fsr3_desc),
    )
    val globalFilterRes = filterOptions.firstOrNull { it.first == cfg.videoFilter }?.second ?: R.string.filter_crt_scanlines
    val filterSummary = perGame.videoFilter?.let { fid ->
        stringResource(filterOptions.firstOrNull { it.first == fid }?.second ?: globalFilterRes)
    } ?: stringResource(R.string.use_global_with_value_fmt, stringResource(globalFilterRes))

    val borderOptions = listOf(
        null to R.string.use_global_setting,
        0 to R.string.border_none,
        1 to R.string.border_normal,
        2 to R.string.border_full,
    )
    val globalBorderRes = borderOptions.firstOrNull { it.first == cfg.borderMode }?.second ?: R.string.border_normal
    val borderSummary = perGame.borderMode?.let { bm ->
        stringResource(borderOptions.firstOrNull { it.first == bm }?.second ?: globalBorderRes)
    } ?: stringResource(R.string.use_global_with_value_fmt, stringResource(globalBorderRes))

    val paletteOptions = listOf(
        null to R.string.use_global_setting,
        NativeCore.PALETTE_RGB_ACCURATE to R.string.pal_rgb_accurate,
        NativeCore.PALETTE_PAL_COMPOSITE to R.string.pal_pal_composite,
        NativeCore.PALETTE_ULAPLUS to R.string.pal_ulaplus,
        NativeCore.PALETTE_MONO_WHITE to R.string.pal_mono_white,
        NativeCore.PALETTE_MONO_GREEN to R.string.pal_mono_green,
        NativeCore.PALETTE_MONO_AMBER to R.string.pal_mono_amber,
    )
    val globalPaletteRes = paletteOptions.firstOrNull { it.first == cfg.paletteMode }?.second ?: R.string.pal_rgb_accurate
    val paletteSummary = perGame.paletteMode?.let { pm ->
        stringResource(paletteOptions.firstOrNull { it.first == pm }?.second ?: globalPaletteRes)
    } ?: stringResource(R.string.use_global_with_value_fmt, stringResource(globalPaletteRes))

    val aspectOptions = listOf(
        null to R.string.use_global_setting,
        0 to R.string.vid_aspect_orig,
        1 to R.string.vid_aspect_int,
        2 to R.string.vid_aspect_full,
    )
    val globalAspectRes = aspectOptions.firstOrNull { it.first == cfg.aspectMode }?.second ?: R.string.vid_aspect_orig
    val aspectSummary = perGame.aspectMode?.let { am ->
        stringResource(aspectOptions.firstOrNull { it.first == am }?.second ?: globalAspectRes)
    } ?: stringResource(R.string.use_global_with_value_fmt, stringResource(globalAspectRes))

    val ayStereoOptions = listOf(
        null to R.string.use_global_setting,
        NativeCore.AY_STEREO_ABC to R.string.ay_stereo_abc,
        NativeCore.AY_STEREO_ACB to R.string.ay_stereo_acb,
        NativeCore.AY_STEREO_MONO to R.string.ay_stereo_mono,
    )
    val globalStereoRes = ayStereoOptions.firstOrNull { it.first == cfg.ayStereoMode }?.second ?: R.string.ay_stereo_abc
    val ayStereoSummary = perGame.ayStereoMode?.let { sm ->
        stringResource(ayStereoOptions.firstOrNull { it.first == sm }?.second ?: globalStereoRes)
    } ?: stringResource(R.string.use_global_with_value_fmt, stringResource(globalStereoRes))

    val activeOverridesCount = listOfNotNull(
        perGame.submodelOverride ?: rom.submodelOverride.takeIf { it != NativeCore.MODEL_AUTO },
        perGame.jitMode,
        perGame.cpuTurboMhz,
        perGame.joystickType,
        perGame.tapeFastLoad,
        perGame.videoFilter,
        perGame.borderMode,
        perGame.paletteMode,
        perGame.aspectMode,
        perGame.ayEnabled,
        perGame.ayStereoMode,
        rom.softPatchUri.takeIf { it.isNotBlank() },
        rom.customName.takeIf { it.isNotBlank() },
    ).size

    val showSystem = selectedCategory == RomConfigCategory.ALL || selectedCategory == RomConfigCategory.SYSTEM
    val showVideo = selectedCategory == RomConfigCategory.ALL || selectedCategory == RomConfigCategory.VIDEO
    val showScreens = selectedCategory == RomConfigCategory.ALL || selectedCategory == RomConfigCategory.SCREENS_SKINS
    val showAudio = selectedCategory == RomConfigCategory.ALL || selectedCategory == RomConfigCategory.AUDIO_CONTROLS

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (activeOverridesCount > 0) colors.green.copy(alpha = 0.12f) else colors.surface2)
                .border(
                    1.dp,
                    if (activeOverridesCount > 0) colors.green.copy(alpha = 0.45f) else colors.line,
                    RoundedCornerShape(14.dp),
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.line, RoundedCornerShape(9.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Tune,
                        contentDescription = null,
                        tint = if (activeOverridesCount > 0) colors.green else colors.text3,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (activeOverridesCount > 0) {
                            stringResource(R.string.rom_config_overrides_active, activeOverridesCount)
                        } else {
                            stringResource(R.string.rom_config_overrides_none)
                        },
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RomConfigCategory.entries.forEach { cat ->
                val isSelected = selectedCategory == cat
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) colors.green.copy(alpha = 0.22f) else colors.surface2)
                        .border(
                            width = if (isSelected) 1.dp else 0.5.dp,
                            color = if (isSelected) colors.green else colors.line,
                            shape = RoundedCornerShape(8.dp),
                        )
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(cat.titleRes),
                        color = if (isSelected) colors.green else colors.text2,
                        fontSize = 11.5.sp,
                        fontFamily = SpaceGrotesk,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }

        if (showSystem) {
            StormDsPreferenceCategory(title = stringResource(R.string.rom_config_section_profile))
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_config_custom_name),
                summary = rom.customName.ifBlank { rom.displayTitle },
                onClick = { showRenameDialog = true },
            )
            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.filter_favorites),
                summary = stringResource(R.string.v870_ctx_sub_pin),
                checked = rom.isFavorite,
                onCheckedChange = { onToggleFavorite() },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.custom_cover_pick),
                summary = stringResource(R.string.v870_ctx_sub_set_cover),
                onClick = onPickCustomCover,
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.ctx_refresh_cover),
                summary = stringResource(R.string.ctx_sub_refresh_cover),
                onClick = onRefreshAutoCover,
            )
            if (hasCustomCover) {
                StormDsPreferenceCard(
                    title = stringResource(R.string.custom_cover_reset),
                    summary = stringResource(R.string.v870_ctx_sub_reset_cover),
                    onClick = onResetCustomCover,
                )
            }

            StormDsPreferenceCategory(title = stringResource(R.string.rom_config_section_system))
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_details_hardware_override),
                summary = submodelSummary,
                enabled = rom.spectrumSystem.submodels.isNotEmpty(),
                onClick = { showSubmodelDialog = true },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.pause_core),
                summary = "STORM CORE | $jitSummary",
                onClick = { showJitDialog = true },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.opt_cpu_turbo),
                summary = turboSummary,
                onClick = { showTurboDialog = true },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.opt_joystick_type),
                summary = joySummary,
                onClick = { showJoyDialog = true },
            )
            if (rom.spectrumSystem.hasTapeDeck) {
                StormDsPreferenceCard(
                    title = stringResource(R.string.tape_fast_load),
                    summary = boolTriStateLabel(perGame.tapeFastLoad, cfg.tapeFastLoad),
                    onClick = { showTapeFastDialog = true },
                )
            }
            StormDsPreferenceCard(
                title = stringResource(R.string.ctx_patch),
                summary = if (rom.softPatchUri.isNotBlank()) {
                    rom.softPatchUri.substringAfterLast('/')
                } else {
                    stringResource(R.string.rom_config_patch_none)
                },
                onClick = onPickSoftPatch,
            )
            if (rom.softPatchUri.isNotBlank()) {
                StormDsPreferenceCard(
                    title = stringResource(R.string.rom_config_clear_patch),
                    summary = ".ips / .ups / .bps",
                    onClick = onClearSoftPatch,
                )
            }
        }

        if (showVideo) {
            StormDsPreferenceCategory(title = stringResource(R.string.set_video_title))
            StormDsPreferenceCard(
                title = stringResource(R.string.vid_builtin_filter),
                summary = filterSummary,
                onClick = { showVideoFilterDialog = true },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.opt_border_mode),
                summary = borderSummary,
                onClick = { showBorderDialog = true },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.opt_palette_mode),
                summary = paletteSummary,
                onClick = { showPaletteDialog = true },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.vid_aspect),
                summary = aspectSummary,
                onClick = { showAspectDialog = true },
            )
        }

        if (showScreens) {
            StormDsPreferenceCategory(title = stringResource(R.string.rom_config_cat_screens))
            StormDsPreferenceCard(
                title = stringResource(R.string.ctrl_skin_fmt, rom.spectrumSystem.label),
                summary = stringResource(R.string.skin_subtitle),
                onClick = { showSkinPicker = true },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.ctrl_overlay_fmt, rom.spectrumSystem.label),
                summary = stringResource(R.string.overlay_subtitle),
                onClick = { showOverlayPicker = true },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_config_auto_controls_title),
                summary = detectedScheme.schemeName,
                onClick = { showOverlayPicker = true },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.magic_studio_title),
                summary = if (boundMagicProfile != null) {
                    stringResource(
                        R.string.magic_rom_card_bound_fmt,
                        boundMagicProfile.name,
                        boundMagicProfile.widgets.size,
                    )
                } else {
                    stringResource(R.string.magic_rom_card_unbound_sub)
                },
                onClick = { showMagicStudio = true },
            )
        }

        if (showAudio) {
            StormDsPreferenceCategory(title = stringResource(R.string.rom_config_cat_audio))
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_config_sound_chip),
                summary = boolTriStateLabel(perGame.ayEnabled, cfg.ayEnabled),
                onClick = { showAyDialog = true },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_config_ay_stereo),
                summary = ayStereoSummary,
                onClick = { showAyStereoDialog = true },
            )

            StormDsPreferenceCategory(title = stringResource(R.string.rom_config_section_saves))
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_action_send_save_file),
                summary = stringResource(if (hasSaveFile) R.string.v870_ctx_sub_backup_sav else R.string.rom_save_file_missing),
                onClick = onSendSaveFile,
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_action_import_save_file),
                summary = stringResource(R.string.v870_ctx_sub_restore_sav),
                onClick = onImportSaveFile,
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_config_reset_stats),
                summary = stringResource(R.string.rom_config_reset_stats_confirm),
                onClick = { showResetStatsDialog = true },
            )
        }

        if (activeOverridesCount > 0 || selectedCategory == RomConfigCategory.ALL) {
            StormDsPreferenceCategory(title = stringResource(R.string.reset))
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_config_reset_all),
                summary = stringResource(R.string.rom_config_reset_all_confirm),
                enabled = activeOverridesCount > 0,
                onClick = { showResetConfigDialog = true },
            )
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showSkinPicker) {
        ConsoleSkinPickerDialog(
            initialSystem = rom.spectrumSystem,
            onDismiss = { showSkinPicker = false },
        )
    }

    if (showOverlayPicker) {
        OverlayPickerDialog(
            initialSystem = rom.spectrumSystem,
            romUri = rom.uriString,
            romTitle = rom.displayTitle,
            onOpenMagicStudio = {
                showOverlayPicker = false
                showMagicStudio = true
            },
            onDismiss = { showOverlayPicker = false },
        )
    }

    if (showMagicStudio) {
        MagicControlsStudioDialog(
            system = rom.spectrumSystem,
            romKey = rom.uriString,
            gameTitle = rom.displayTitle,
            detectedSchemeName = detectedScheme.schemeName,
            onOpenPositionEditor = { _ ->
                showMagicStudio = false
                context.startActivity(LayoutEditorActivity.createIntent(context, rom.spectrumSystem, rom.uriString))
            },
            onDismiss = { showMagicStudio = false },
        )
    }

    if (showRenameDialog) {
        var draftName by remember(rom.customName) { mutableStateOf(rom.customName.ifBlank { rom.displayTitle }) }
        val onAccent = if (colors.green.luminance() > 0.45f) Color(0xFF0B0F14) else Color.White
        StormDsDialogScaffold(
            onDismiss = { showRenameDialog = false },
            title = stringResource(R.string.rom_config_custom_name),
            icon = Icons.Filled.Edit,
            maxWidth = 520.dp,
            maxHeightFraction = 0.65f,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.2.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                ) {
                    if (draftName.isEmpty()) {
                        Text(
                            text = stringResource(R.string.rom_config_custom_name_hint),
                            color = colors.text3,
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                        )
                    }
                    BasicTextField(
                        value = draftName,
                        onValueChange = { draftName = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        cursorBrush = SolidColor(colors.green),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                            .clickable {
                                onSetCustomName("")
                                showRenameDialog = false
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.rom_config_reset_name),
                            color = colors.text2,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.green)
                            .clickable {
                                val clean = draftName.trim()
                                onSetCustomName(if (clean == rom.displayTitle) "" else clean)
                                showRenameDialog = false
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.save),
                            color = onAccent,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }

    if (showSubmodelDialog) {
        val subOptions = listOf(NativeCore.MODEL_AUTO to stringResource(R.string.use_global_setting)) +
            rom.spectrumSystem.submodels.map { it.id to it.label }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_details_hardware_override),
            subtitle = rom.spectrumSystem.label,
            icon = Icons.Filled.Devices,
            options = subOptions.map { StormChoiceOption(it.second) },
            selectedIndex = subOptions.indexOfFirst { it.first == effectiveSubmodelOverride }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = subOptions.getOrElse(idx) { subOptions.first() }.first
                savePerGame { it.copy(submodelOverride = chosen.takeIf { id -> id != NativeCore.MODEL_AUTO }) }
                onSetSubmodelOverride(chosen)
                showSubmodelDialog = false
            },
            onDismiss = { showSubmodelDialog = false },
        )
    }

    if (showJitDialog) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.pause_core),
            subtitle = rom.formattedTitle(cfg.romDisplayNameMode == 1),
            icon = Icons.Filled.Memory,
            options = jitOptions.map { (_, titleRes, descRes) ->
                StormChoiceOption(
                    title = stringResource(titleRes),
                    subtitle = descRes?.let { stringResource(it) },
                )
            },
            selectedIndex = jitOptions.indexOfFirst { it.first == perGame.jitMode }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = jitOptions.getOrElse(idx) { jitOptions.first() }.first
                savePerGame { it.copy(jitMode = chosen) }
                showJitDialog = false
            },
            onDismiss = { showJitDialog = false },
        )
    }

    if (showTurboDialog) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_cpu_turbo),
            subtitle = rom.formattedTitle(cfg.romDisplayNameMode == 1),
            icon = Icons.Filled.Speed,
            options = turboOptions.map { (mhz, titleRes, descRes) ->
                StormChoiceOption(
                    title = when {
                        mhz == null && titleRes != null -> stringResource(titleRes)
                        mhz != null -> turboLabelFor(mhz)
                        else -> ""
                    },
                    subtitle = descRes?.let { stringResource(it) },
                )
            },
            selectedIndex = turboOptions.indexOfFirst { it.first == perGame.cpuTurboMhz }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = turboOptions.getOrElse(idx) { turboOptions.first() }.first
                savePerGame { it.copy(cpuTurboMhz = chosen) }
                showTurboDialog = false
            },
            onDismiss = { showTurboDialog = false },
        )
    }

    if (showJoyDialog) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_joystick_type),
            subtitle = rom.formattedTitle(cfg.romDisplayNameMode == 1),
            icon = Icons.Filled.Gamepad,
            options = joyOptions.map { StormChoiceOption(stringResource(it.second)) },
            selectedIndex = joyOptions.indexOfFirst { it.first == perGame.joystickType }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = joyOptions.getOrElse(idx) { joyOptions.first() }.first
                savePerGame { it.copy(joystickType = chosen) }
                showJoyDialog = false
            },
            onDismiss = { showJoyDialog = false },
        )
    }

    if (showTapeFastDialog) {
        val opts = listOf(
            null to stringResource(R.string.use_global_setting),
            true to stringResource(R.string.enabled),
            false to stringResource(R.string.disabled),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.tape_fast_load),
            icon = Icons.Filled.Album,
            options = opts.map { StormChoiceOption(it.second) },
            selectedIndex = opts.indexOfFirst { it.first == perGame.tapeFastLoad }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = opts.getOrElse(idx) { opts.first() }.first
                savePerGame { it.copy(tapeFastLoad = chosen) }
                showTapeFastDialog = false
            },
            onDismiss = { showTapeFastDialog = false },
        )
    }

    if (showVideoFilterDialog) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_builtin_filter),
            subtitle = rom.formattedTitle(cfg.romDisplayNameMode == 1),
            icon = Icons.Filled.Palette,
            options = filterOptions.map { (_, titleRes, descRes) ->
                StormChoiceOption(
                    title = stringResource(titleRes),
                    subtitle = descRes?.let { stringResource(it) },
                )
            },
            selectedIndex = filterOptions.indexOfFirst { it.first == perGame.videoFilter }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = filterOptions.getOrElse(idx) { filterOptions.first() }.first
                savePerGame { it.copy(videoFilter = chosen) }
                showVideoFilterDialog = false
            },
            onDismiss = { showVideoFilterDialog = false },
        )
    }

    if (showBorderDialog) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_border_mode),
            icon = Icons.Filled.AspectRatio,
            options = borderOptions.map { StormChoiceOption(stringResource(it.second)) },
            selectedIndex = borderOptions.indexOfFirst { it.first == perGame.borderMode }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = borderOptions.getOrElse(idx) { borderOptions.first() }.first
                savePerGame { it.copy(borderMode = chosen) }
                showBorderDialog = false
            },
            onDismiss = { showBorderDialog = false },
        )
    }

    if (showPaletteDialog) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_palette_mode),
            icon = Icons.Filled.Palette,
            options = paletteOptions.map { StormChoiceOption(stringResource(it.second)) },
            selectedIndex = paletteOptions.indexOfFirst { it.first == perGame.paletteMode }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = paletteOptions.getOrElse(idx) { paletteOptions.first() }.first
                savePerGame { it.copy(paletteMode = chosen) }
                showPaletteDialog = false
            },
            onDismiss = { showPaletteDialog = false },
        )
    }

    if (showAspectDialog) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_aspect),
            subtitle = rom.formattedTitle(cfg.romDisplayNameMode == 1),
            icon = Icons.Filled.AspectRatio,
            options = aspectOptions.map { StormChoiceOption(stringResource(it.second)) },
            selectedIndex = aspectOptions.indexOfFirst { it.first == perGame.aspectMode }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = aspectOptions.getOrElse(idx) { aspectOptions.first() }.first
                savePerGame { it.copy(aspectMode = chosen) }
                showAspectDialog = false
            },
            onDismiss = { showAspectDialog = false },
        )
    }

    if (showAyDialog) {
        val opts = listOf(
            null to stringResource(R.string.use_global_setting),
            true to stringResource(R.string.enabled),
            false to stringResource(R.string.disabled),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_config_sound_chip),
            icon = Icons.Filled.VolumeUp,
            options = opts.map { StormChoiceOption(it.second) },
            selectedIndex = opts.indexOfFirst { it.first == perGame.ayEnabled }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = opts.getOrElse(idx) { opts.first() }.first
                savePerGame { it.copy(ayEnabled = chosen) }
                showAyDialog = false
            },
            onDismiss = { showAyDialog = false },
        )
    }

    if (showAyStereoDialog) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_config_ay_stereo),
            icon = Icons.Filled.GraphicEq,
            options = ayStereoOptions.map { StormChoiceOption(stringResource(it.second)) },
            selectedIndex = ayStereoOptions.indexOfFirst { it.first == perGame.ayStereoMode }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = ayStereoOptions.getOrElse(idx) { ayStereoOptions.first() }.first
                savePerGame { it.copy(ayStereoMode = chosen) }
                showAyStereoDialog = false
            },
            onDismiss = { showAyStereoDialog = false },
        )
    }

    if (showResetStatsDialog) {
        ConfirmActionDialog(
            title = stringResource(R.string.rom_config_reset_stats),
            message = stringResource(R.string.rom_config_reset_stats_confirm),
            confirmLabel = stringResource(R.string.reset),
            onConfirm = {
                onResetPlayStats()
                showResetStatsDialog = false
                Toast.makeText(context, context.getString(R.string.rom_config_stats_reset_done), Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showResetStatsDialog = false },
        )
    }

    if (showResetConfigDialog) {
        ConfirmActionDialog(
            title = stringResource(R.string.rom_config_reset_all),
            message = stringResource(R.string.rom_config_reset_all_confirm),
            confirmLabel = stringResource(R.string.reset),
            onConfirm = {
                SpectrumPrefs.clearPerGameConfig(romKey)
                perGame = PerGameSpectrumConfig()
                onSetSubmodelOverride(NativeCore.MODEL_AUTO)
                onClearSoftPatch()
                onSetCustomName("")
                showResetConfigDialog = false
            },
            onDismiss = { showResetConfigDialog = false },
        )
    }
}

@Composable
private fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = title,
        icon = Icons.Filled.RestartAlt,
        iconTint = colors.red,
        maxWidth = 480.dp,
        maxHeightFraction = 0.65f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = message,
                color = colors.text2,
                fontFamily = Manrope,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.text2,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.red)
                        .clickable(onClick = onConfirm)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = confirmLabel,
                        color = Color.White,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun RomCheatsTab(
    rom: RomEntry,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val romKey = remember(rom.uriString) { RomRepository.getRomStorageKey(rom) }
    var cheats by remember(romKey) { mutableStateOf(SpectrumPrefs.getCheatsForRom(romKey)) }
    var searchQuery by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editingCheat by remember { mutableStateOf<CheatItem?>(null) }

    fun persist(next: List<CheatItem>) {
        cheats = next
        SpectrumPrefs.saveCheatsForRom(romKey, next)
    }

    val filteredCheats = remember(cheats, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) cheats
        else cheats.filter {
            it.name.lowercase(Locale.ROOT).contains(q) || it.code.lowercase(Locale.ROOT).contains(q)
        }
    }
    val activeCount = cheats.count { it.enabled }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "cheats_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF831843), Color(0xFF4C0519))))
                    .border(1.dp, Color(0xFFFF0055).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFF0055).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color(0xFFFF6699), modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.rom_details_cheats_tab),
                                color = Color.White,
                                fontFamily = SpaceGrotesk,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.rom_cheats_count_fmt, activeCount, cheats.size),
                                color = Color(0xFFFBCFE8),
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFF0055))
                                .clickable {
                                    editingCheat = null
                                    showEditor = true
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.rom_cheats_add),
                                color = Color.White,
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (activeCount > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.28f))
                                .border(1.dp, Color(0xFFFF0055).copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .clickable { persist(cheats.map { it.copy(enabled = false) }) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.rom_cheats_disable_all),
                                color = Color(0xFFFBCFE8),
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        if (cheats.isNotEmpty()) {
            item(key = "cheats_search") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = colors.text3, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.rom_cheats_search_hint),
                                color = colors.text3,
                                fontFamily = Manrope,
                                fontSize = 13.sp,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.text, fontFamily = Manrope, fontSize = 13.5.sp),
                            cursorBrush = SolidColor(Color(0xFFFF0055)),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = colors.text3,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" },
                        )
                    }
                }
            }
        }

        if (filteredCheats.isEmpty()) {
            item(key = "cheats_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.6f))
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = Color(0xFFFF0055),
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.rom_cheats_empty_title),
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = colors.text,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.rom_cheats_empty_desc),
                            fontFamily = Manrope,
                            fontSize = 12.sp,
                            color = colors.text3,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(filteredCheats, key = { it.id }) { cheat ->
                RealCheatCard(
                    cheat = cheat,
                    onToggle = { checked ->
                        persist(cheats.map { if (it.id == cheat.id) it.copy(enabled = checked) else it })
                    },
                    onEdit = {
                        editingCheat = cheat
                        showEditor = true
                    },
                    onDelete = {
                        persist(cheats.filterNot { it.id == cheat.id })
                    },
                )
            }
        }
    }

    if (showEditor) {
        var name by remember(editingCheat) { mutableStateOf(editingCheat?.name ?: "") }
        var code by remember(editingCheat) { mutableStateOf(editingCheat?.code ?: "") }
        val onAccent = if (colors.green.luminance() > 0.45f) Color(0xFF0B0F14) else Color.White

        StormDsDialogScaffold(
            onDismiss = { showEditor = false },
            title = stringResource(if (editingCheat == null) R.string.rom_cheats_add else R.string.rom_cheats_edit),
            icon = Icons.Filled.Bolt,
            iconTint = Color(0xFFFF0055),
            maxWidth = 520.dp,
            maxHeightFraction = 0.78f,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.rom_cheats_name_label),
                    color = colors.text2,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    if (name.isEmpty()) {
                        Text(
                            text = "Infinite Lives",
                            color = colors.text3,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.5.sp,
                        )
                    }
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.text, fontFamily = SpaceGrotesk, fontSize = 14.sp),
                        cursorBrush = SolidColor(Color(0xFFFF0055)),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Text(
                    text = stringResource(R.string.rom_cheats_code_label),
                    color = colors.text2,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    if (code.isEmpty()) {
                        Text(
                            text = "POKE 35899,0",
                            color = colors.text3,
                            fontFamily = WatermelonMono,
                            fontSize = 13.sp,
                        )
                    }
                    BasicTextField(
                        value = code,
                        onValueChange = { code = it },
                        textStyle = TextStyle(color = Color(0xFF4ADE80), fontFamily = WatermelonMono, fontSize = 13.sp),
                        cursorBrush = SolidColor(Color(0xFFFF0055)),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                            .clickable { showEditor = false }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.cancel),
                            color = colors.text2,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.green)
                            .clickable {
                                val cleanCode = code.trim()
                                if (cleanCode.isNotEmpty()) {
                                    val cleanName = name.trim().ifEmpty { cleanCode.lineSequence().firstOrNull().orEmpty() }
                                    val target = editingCheat
                                    val nextList = if (target == null) {
                                        cheats + CheatItem(
                                            id = UUID.randomUUID().toString(),
                                            name = cleanName,
                                            code = cleanCode,
                                            enabled = true,
                                        )
                                    } else {
                                        cheats.map {
                                            if (it.id == target.id) it.copy(name = cleanName, code = cleanCode) else it
                                        }
                                    }
                                    persist(nextList)
                                    showEditor = false
                                }
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.save),
                            color = onAccent,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RealCheatCard(
    cheat: CheatItem,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = watermelon
    val accent = if (cheat.enabled) Color(0xFFFF0055) else colors.line
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface2)
            .border(1.2.dp, accent, RoundedCornerShape(14.dp))
            .clickable { onToggle(!cheat.enabled) }
            .padding(start = 14.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = cheat.name,
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0B1220))
                    .border(0.8.dp, Color(0xFF1E293B), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = cheat.code,
                    color = Color(0xFF4ADE80),
                    fontFamily = WatermelonMono,
                    fontSize = 11.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Filled.Edit, contentDescription = null, tint = colors.text2, modifier = Modifier.size(17.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Filled.Delete, contentDescription = null, tint = colors.red, modifier = Modifier.size(17.dp))
        }
        StormDsSwitch(
            checked = cheat.enabled,
            onCheckedChange = onToggle,
        )
    }
}

@Composable
fun RomRetroAchievementsTab(
    isLoggedIn: Boolean,
    isLoading: Boolean,
    session: RaGameSession?,
    onOpenLogin: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    var selectedAchievement by remember { mutableStateOf<RaAchievementBadge?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            !isLoggedIn -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(colors.greenDim)
                            .border(1.dp, colors.green.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = colors.green, modifier = Modifier.size(32.dp))
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.ra_not_logged_in),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.ra_connect_prompt),
                        color = colors.text2,
                        fontFamily = Manrope,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.green)
                            .clickable(onClick = onOpenLogin)
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.ra_sign_in),
                            color = colors.onAccent,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.green)
                }
            }
            session == null || session.achievements.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = colors.text3, modifier = Modifier.size(44.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.rom_ra_no_set),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                            .clickable(onClick = onRetry)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.refresh),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            else -> {
                WatermelonAchievementList(
                    session = session,
                    raHardcoreActive = SpectrumPrefs.isRaHardcore(),
                    onAchievementSelected = { selectedAchievement = it },
                    onOpenWeb = if (session.webUrl.isNotBlank()) {
                        {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(session.webUrl))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        }
                    } else null,
                )
            }
        }

        selectedAchievement?.let { badge ->
            AchievementDetailOverlay(
                achievement = badge,
                onClose = { selectedAchievement = null },
            )
        }
    }
}

@Composable
fun RomOfflineAchievementsTab(
    isRaLoggedIn: Boolean,
    hasCachedAchievements: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var offlineSoftcore by remember { mutableStateOf(SpectrumPrefs.isRaOfflineSoftcore()) }
    var queueCount by remember { mutableIntStateOf(SpectrumPrefs.getRaPendingQueueCount()) }
    var queueRaw by remember { mutableStateOf(SpectrumPrefs.getRaPendingQueueJson()) }
    var syncing by remember { mutableStateOf(false) }

    val queueEntries = remember(queueRaw) {
        val arr = runCatching { JSONArray(queueRaw) }.getOrDefault(JSONArray())
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    Triple(
                        obj.optString("kind", "achievement"),
                        obj.optInt("id", 0),
                        obj.optBoolean("hardcore", false),
                    ),
                )
            }
        }
    }
    val softcoreQueuedCount = queueEntries.count { !it.third }
    val hardcoreQueuedCount = queueEntries.count { it.third }

    val statusText = when {
        !isRaLoggedIn -> stringResource(R.string.offline_ach_status_not_logged_in)
        !hasCachedAchievements -> stringResource(R.string.offline_ach_status_no_cache)
        else -> stringResource(R.string.offline_ach_status_enabled)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                .padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.greenDim)
                        .border(1.dp, colors.green.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.CloudOff, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.rom_offline_queue_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = statusText,
                        color = colors.text2,
                        fontFamily = Manrope,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, Color(0xFF0284C7).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF38BDF8)),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.ra_mode_softcore),
                            fontFamily = SpaceGrotesk,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF38BDF8),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = softcoreQueuedCount.toString(),
                        fontFamily = WatermelonMono,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                    )
                    Text(
                        text = stringResource(R.string.ra_softcore_badge),
                        fontFamily = WatermelonMono,
                        fontSize = 8.5.sp,
                        color = colors.text3,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, Color(0xFFD97706).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFFFBBF24)),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.ra_mode_hardcore),
                            fontFamily = SpaceGrotesk,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFBBF24),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = hardcoreQueuedCount.toString(),
                        fontFamily = WatermelonMono,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.text,
                    )
                    Text(
                        text = stringResource(R.string.ra_mode_hardcore).uppercase(),
                        fontFamily = WatermelonMono,
                        fontSize = 8.5.sp,
                        color = colors.text3,
                    )
                }
            }
        }

        StormDsSwitchPreferenceCard(
            title = stringResource(R.string.ra_offline_softcore),
            summary = if (queueCount == 0) {
                stringResource(R.string.rom_offline_queue_empty)
            } else {
                stringResource(R.string.rom_offline_queue_count, queueCount)
            },
            checked = offlineSoftcore,
            onCheckedChange = {
                offlineSoftcore = it
                SpectrumPrefs.setRaOfflineSoftcore(it)
            },
            horizontalPadding = 0.dp,
        )

        if (queueEntries.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                queueEntries.forEachIndexed { idx, (kind, id, hc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val kindLabel = if (kind.equals("leaderboard", ignoreCase = true)) {
                            stringResource(R.string.ra_kind_leaderboard)
                        } else {
                            stringResource(R.string.ra_kind_achievement)
                        }
                        Text(
                            text = "${idx + 1}. $kindLabel #$id",
                            color = colors.text,
                            fontFamily = WatermelonMono,
                            fontSize = 11.5.sp,
                        )
                        Text(
                            text = stringResource(if (hc) R.string.ra_mode_hardcore else R.string.ra_softcore_badge),
                            color = if (hc) WatermelonColors.gold else colors.green,
                            fontFamily = WatermelonMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        if (syncing) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFFFF0055),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.horizontalGradient(listOf(Color(0xFFFF0055), Color(0xFFBE123C))))
                .clickable(enabled = !syncing) {
                    scope.launch {
                        syncing = true
                        val flushed = RetroAchievementsClient.syncPendingSubmissions()
                        queueCount = SpectrumPrefs.getRaPendingQueueCount()
                        queueRaw = SpectrumPrefs.getRaPendingQueueJson()
                        syncing = false
                        val msg = if (flushed > 0) {
                            context.getString(R.string.rom_offline_sync_done, flushed)
                        } else {
                            context.getString(R.string.rom_offline_sync_none)
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (syncing) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (syncing) "..." else stringResource(R.string.rom_offline_sync_now),
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = Color.White,
                )
            }
        }
    }
}
