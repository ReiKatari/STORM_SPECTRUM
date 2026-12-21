@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.stormspectrum.emulator.ui.romdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.PerGameSpectrumConfig
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore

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
    var activeDialog by remember { mutableStateOf<RomConfigDialog?>(null) }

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

    val jitSummary = RomConfigOptions.jitSummary(perGame.jitMode, cfg.jitMode)
    val turboSummary = RomConfigOptions.turboSummary(perGame.cpuTurboMhz, cfg.cpuTurboMhz)
    val joySummary = RomConfigOptions.summaryForOption(
        overrideVal = perGame.joystickType,
        globalVal = cfg.joystickType,
        options = RomConfigOptions.joyOptions,
        fallbackRes = R.string.joy_kempston,
    )
    val filterSummary = RomConfigOptions.filterSummary(perGame.videoFilter, cfg.videoFilter)
    val borderSummary = RomConfigOptions.summaryForOption(
        overrideVal = perGame.borderMode,
        globalVal = cfg.borderMode,
        options = RomConfigOptions.borderOptions,
        fallbackRes = R.string.border_normal,
    )
    val paletteSummary = RomConfigOptions.summaryForOption(
        overrideVal = perGame.paletteMode,
        globalVal = cfg.paletteMode,
        options = RomConfigOptions.paletteOptions,
        fallbackRes = R.string.pal_rgb_accurate,
    )
    val aspectSummary = RomConfigOptions.summaryForOption(
        overrideVal = perGame.aspectMode,
        globalVal = cfg.aspectMode,
        options = RomConfigOptions.aspectOptions,
        fallbackRes = R.string.vid_aspect_orig,
    )
    val ayStereoSummary = RomConfigOptions.summaryForOption(
        overrideVal = perGame.ayStereoMode,
        globalVal = cfg.ayStereoMode,
        options = RomConfigOptions.ayStereoOptions,
        fallbackRes = R.string.ay_stereo_abc,
    )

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

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),) {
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
            if (!rom.isCloudSgw) {
                StormDsPreferenceCard(
                    title = stringResource(R.string.rom_config_custom_name),
                    summary = rom.customName.ifBlank { rom.displayTitle },
                    onClick = { activeDialog = RomConfigDialog.RENAME },
                )
            }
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
                onClick = { activeDialog = RomConfigDialog.SUBMODEL },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.pause_core),
                summary = "STORM CORE | $jitSummary",
                onClick = { activeDialog = RomConfigDialog.JIT },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.opt_cpu_turbo),
                summary = turboSummary,
                onClick = { activeDialog = RomConfigDialog.TURBO },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.opt_joystick_type),
                summary = joySummary,
                onClick = { activeDialog = RomConfigDialog.JOY },
            )
            if (rom.spectrumSystem.hasTapeDeck) {
                StormDsPreferenceCard(
                    title = stringResource(R.string.tape_fast_load),
                    summary = RomConfigOptions.boolTriStateLabel(perGame.tapeFastLoad, cfg.tapeFastLoad),
                    onClick = { activeDialog = RomConfigDialog.TAPE_FAST },
                )
            }
            if (!rom.isCloudSgw) {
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
        }

        if (showVideo) {
            StormDsPreferenceCategory(title = stringResource(R.string.set_video_title))
            StormDsPreferenceCard(
                title = stringResource(R.string.vid_builtin_filter),
                summary = filterSummary,
                onClick = { activeDialog = RomConfigDialog.VIDEO_FILTER },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.opt_border_mode),
                summary = borderSummary,
                onClick = { activeDialog = RomConfigDialog.BORDER },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.opt_palette_mode),
                summary = paletteSummary,
                onClick = { activeDialog = RomConfigDialog.PALETTE },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.vid_aspect),
                summary = aspectSummary,
                onClick = { activeDialog = RomConfigDialog.ASPECT },
            )
        }

        if (showScreens) {
            StormDsPreferenceCategory(title = stringResource(R.string.rom_config_cat_screens))
            StormDsPreferenceCard(
                title = stringResource(R.string.ctrl_skin_fmt, rom.spectrumSystem.label),
                summary = stringResource(R.string.skin_subtitle),
                onClick = { activeDialog = RomConfigDialog.SKIN_PICKER },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.ctrl_overlay_fmt, rom.spectrumSystem.label),
                summary = stringResource(R.string.overlay_subtitle),
                onClick = { activeDialog = RomConfigDialog.OVERLAY_PICKER },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_config_auto_controls_title),
                summary = detectedScheme.schemeName,
                onClick = { activeDialog = RomConfigDialog.OVERLAY_PICKER },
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
                onClick = { activeDialog = RomConfigDialog.MAGIC_STUDIO },
            )
        }

        if (showAudio) {
            StormDsPreferenceCategory(title = stringResource(R.string.rom_config_cat_audio))
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_config_sound_chip),
                summary = RomConfigOptions.boolTriStateLabel(perGame.ayEnabled, cfg.ayEnabled),
                onClick = { activeDialog = RomConfigDialog.AY },
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_config_ay_stereo),
                summary = ayStereoSummary,
                onClick = { activeDialog = RomConfigDialog.AY_STEREO },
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
                onClick = { activeDialog = RomConfigDialog.RESET_STATS },
            )
        }

        if (activeOverridesCount > 0 || selectedCategory == RomConfigCategory.ALL) {
            StormDsPreferenceCategory(title = stringResource(R.string.reset))
            StormDsPreferenceCard(
                title = stringResource(R.string.rom_config_reset_all),
                summary = stringResource(R.string.rom_config_reset_all_confirm),
                enabled = activeOverridesCount > 0,
                onClick = { activeDialog = RomConfigDialog.RESET_CONFIG },
            )
        }

        Spacer(Modifier.height(16.dp))
    }

    RomConfigDialogsHost(
        activeDialog = activeDialog,
        rom = rom,
        romKey = romKey,
        cfg = cfg,
        perGame = perGame,
        effectiveSubmodelOverride = effectiveSubmodelOverride,
        detectedSchemeName = detectedScheme.schemeName,
        onDismiss = { activeDialog = null },
        onSwitchDialog = { activeDialog = it },
        onSavePerGame = ::savePerGame,
        onResetAllPerGame = { perGame = PerGameSpectrumConfig() },
        onSetCustomName = onSetCustomName,
        onSetSubmodelOverride = onSetSubmodelOverride,
        onClearSoftPatch = onClearSoftPatch,
        onResetPlayStats = onResetPlayStats,
    )
}
