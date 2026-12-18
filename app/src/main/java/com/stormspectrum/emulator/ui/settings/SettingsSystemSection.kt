package com.stormspectrum.emulator.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.data.StormSpectrumStorage
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.emulator.overlay.formatRewindSpeedLabel
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.CompilerStats
import ru.stormgames.spectrum.NativeCore
import java.io.File


@Composable
internal fun SettingsSystemPageContent(
    cfg: SpectrumCoreConfig,
    dlg: SettingsDialogFlags,
    compilerProbeStats: CompilerStats?,
    activeSys: SpectrumSystem,
    submodelLabel: String,
    jitLabel: String,
    jitDesc: String,
    cpuTurboLabel: String,
    cpuTurboDesc: String,
    biosTick: Int,
    onImportBios: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    // 1. STORM CORE & Performance
    StormDsPreferenceCategory(stringResource(R.string.sys_cat_core_performance))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(13.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val recLabel = if (SpectrumPrefs.isLowEndDevice) stringResource(R.string.opt_lite) else stringResource(R.string.opt_balanced)
        Text(
            text = stringResource(R.string.opt_device_info_fmt, SpectrumPrefs.detectedPrimaryAbi, SpectrumPrefs.detectedTotalRamMb, recLabel),
            color = colors.green,
            fontFamily = WatermelonMono,
            fontSize = 11.sp,
        )
        val activeOpt = SpectrumPrefs.getEffectiveOptimizationProfile()
        val optChoices = listOf(
            NativeCore.OPT_LITE to stringResource(R.string.opt_lite),
            NativeCore.OPT_BALANCED to stringResource(R.string.opt_balanced),
            NativeCore.OPT_PERFORMANCE to stringResource(R.string.opt_performance),
            NativeCore.OPT_HIGH_ACCURACY to stringResource(R.string.opt_accuracy),
        )
        optChoices.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { (id, label) ->
                    GridSelectChip(label, activeOpt == id, Modifier.weight(1f)) {
                        if (id == NativeCore.OPT_PERFORMANCE) {
                            applyMaxPerformanceProfile()
                        } else {
                            SpectrumPrefs.updateCoreConfig { c ->
                                when (id) {
                                    NativeCore.OPT_LITE -> c.copy(
                                        optimizationProfile = id,
                                        rewindBufferMb = 4,
                                        rewindInterval = 2,
                                        runAheadFrames = 0,
                                        audioInterpMode = NativeCore.INTERP_NEAREST,
                                    )
                                    NativeCore.OPT_HIGH_ACCURACY -> c.copy(
                                        optimizationProfile = id,
                                        rewindBufferMb = 32,
                                        rewindInterval = 1,
                                        audioInterpMode = NativeCore.INTERP_HERMITE,
                                    )
                                    else -> c.copy(
                                        optimizationProfile = NativeCore.OPT_BALANCED,
                                        rewindBufferMb = 16,
                                        rewindInterval = 1,
                                        audioInterpMode = NativeCore.INTERP_LINEAR,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        val activeOptDesc = when (activeOpt) {
            NativeCore.OPT_LITE -> stringResource(R.string.opt_lite_desc)
            NativeCore.OPT_PERFORMANCE -> stringResource(R.string.opt_performance_desc)
            NativeCore.OPT_HIGH_ACCURACY -> stringResource(R.string.opt_accuracy_desc)
            else -> stringResource(R.string.opt_balanced_desc)
        }
        Text(
            text = activeOptDesc,
            color = colors.text2,
            fontFamily = Manrope,
            fontSize = 11.5.sp,
        )
    }

    StormDsPreferenceCard(
        title = stringResource(R.string.sys_storm_compiler_mode),
        summary = "$jitLabel\n$jitDesc",
        onClick = { dlg.showJitModeChoice = true },
    )
    compilerProbeStats?.let { stats ->
        val modeText = stats.modeLabel().replace("STORM-Compiler", "STORM COMPILER")
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(13.dp))
                .padding(horizontal = 15.dp, vertical = 10.dp),
        ) {
            Text(
                text = "STORM CORE | $modeText | STORM COMPILER: ${if (stats.nativeJitActive) "ACTIVE" else "READY"} | Blocks: ${stats.compiledBlocks} | Est: ${stats.estimatedMhz} MHz",
                color = colors.green,
                fontFamily = WatermelonMono,
                fontSize = 10.5.sp,
            )
        }
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.opt_cpu_turbo),
        summary = "$cpuTurboLabel\n$cpuTurboDesc",
        onClick = { dlg.showCpuTurboChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.sys_frame_skip),
        summary = if (cfg.frameskip == 0) stringResource(R.string.off_label) else "${cfg.frameskip}",
        onClick = { dlg.showFrameSkipChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.sys_run_ahead),
        summary = if (cfg.runAheadFrames == 0) stringResource(R.string.off_label) else stringResource(R.string.unit_frames_short, cfg.runAheadFrames),
        onClick = { dlg.showRunAheadChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.sys_ff_speed),
        summary = "${cfg.fastForwardMultiplier.toInt()}x",
        onClick = { dlg.showFastForwardChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.sys_rewind_speed),
        summary = formatRewindSpeedLabel(cfg.rewindSpeedMultiplier),
        enabled = cfg.rewindEnabled,
        onClick = { dlg.showRewindSpeedChoice = true },
    )

    // 2. Hardware Machine
    StormDsPreferenceCategory(stringResource(R.string.sys_cat_hardware))
    StormDsPreferenceCard(
        title = stringResource(R.string.opt_system_model),
        summary = activeSys.fullName,
        onClick = { dlg.showActiveSystemChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.rom_details_hardware_override),
        summary = submodelLabel,
        onClick = { dlg.showSubmodelChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.opt_boot_splash),
        checked = cfg.showBootSplash,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showBootSplash = c) } },
    )

    // 3. Rewind & Tape Deck
    StormDsPreferenceCategory(stringResource(R.string.sys_cat_rewind_tape))
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.opt_rewind_enabled),
        summary = stringResource(R.string.sys_rewind_sub, cfg.rewindBufferMb),
        checked = cfg.rewindEnabled,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(rewindEnabled = c) } },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.sys_rewind_buffer_title),
        summary = "${cfg.rewindBufferMb} MB",
        enabled = cfg.rewindEnabled,
        onClick = { dlg.showRewindBufferChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.tape_fast_load),
        summary = stringResource(R.string.tape_fast_load_sub),
        checked = cfg.tapeFastLoad,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(tapeFastLoad = c) } },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.tape_auto_play),
        summary = stringResource(R.string.tape_auto_play_sub),
        checked = cfg.tapeAutoPlay,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(tapeAutoPlay = c) } },
    )

    // 4. BIOS & Firmware
    StormDsPreferenceCategory(stringResource(R.string.bios_manager_section))
    val biosFiles = remember(biosTick, cfg.biosDir) {
        val dir = if (cfg.biosDir.isNotBlank()) File(cfg.biosDir) else StormSpectrumStorage.getBiosDir(context)
        dir.listFiles()?.filter { it.isFile }?.sortedBy { it.name.lowercase() }.orEmpty()
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.bios_import_btn),
        summary = if (biosFiles.isEmpty()) stringResource(R.string.bios_builtin_open_roms) else biosFiles.joinToString(", ") { it.name },
        onClick = onImportBios,
    )
}

@Composable
internal fun SettingsSaveFilesPageContent(
    cfg: SpectrumCoreConfig,
    dlg: SettingsDialogFlags,
    periodicSub: String,
) {
    StormDsPreferenceCategory(stringResource(R.string.set_save_files))
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.save_auto_exit_title),
        summary = stringResource(R.string.save_auto_exit_sub),
        checked = cfg.autoSaveOnExit,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(autoSaveOnExit = c) } },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.save_auto_load_title),
        summary = stringResource(R.string.save_auto_load_sub),
        checked = cfg.autoLoadOnStart,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(autoLoadOnStart = c) } },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.save_periodic_title),
        summary = periodicSub,
        onClick = { dlg.showPeriodicSaveChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.save_sram_info_title),
        summary = stringResource(R.string.save_sram_info_sub),
    )
}
