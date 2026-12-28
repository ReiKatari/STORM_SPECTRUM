package com.stormspectrum.emulator.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormChoiceOption
import com.stormspectrum.emulator.ui.common.StormSettingsChoiceDialog
import com.stormspectrum.emulator.ui.emulator.overlay.STORM_FF_SPEED_PRESETS
import com.stormspectrum.emulator.ui.emulator.overlay.STORM_RW_SPEED_PRESETS
import com.stormspectrum.emulator.ui.emulator.overlay.findClosestFastForwardPresetIndex
import com.stormspectrum.emulator.ui.emulator.overlay.formatFastForwardSpeedLabel
import com.stormspectrum.emulator.ui.emulator.overlay.findClosestRewindPresetIndex
import com.stormspectrum.emulator.ui.emulator.overlay.formatRewindSpeedLabel
import com.stormspectrum.emulator.vulkandriver.VulkanDriverManagerSheet
import ru.stormgames.spectrum.NativeCore


@Composable
internal fun SettingsSystemVideoDialogs(
    cfg: SpectrumCoreConfig,
    activeSys: SpectrumSystem,
    vkSupported: Boolean,
    dlg: SettingsDialogFlags,
) {
    if (dlg.showVulkanDriverSheet) {
        VulkanDriverManagerSheet(onDismiss = { dlg.showVulkanDriverSheet = false })
    }

    if (dlg.showActiveSystemChoice) {
        val systems = SpectrumSystem.entries
        val selIdx = systems.indexOfFirst { it.sysId == cfg.activeSystem }.coerceAtLeast(0)
        val opts = systems.map { sys -> StormChoiceOption(title = sys.fullName, subtitle = sys.label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_system_model),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Devices,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = systems.getOrElse(idx) { SpectrumSystem.ZX_SPECTRUM }
                SpectrumPrefs.updateCoreConfig {
                    it.copy(activeSystem = chosen.sysId, activeSubmodel = chosen.defaultSubmodel)
                }
            },
            onDismiss = { dlg.showActiveSystemChoice = false },
        )
    }

    if (dlg.showSubmodelChoice) {
        val subChoices = listOf(NativeCore.MODEL_AUTO to stringResource(R.string.submodel_auto)) +
            activeSys.submodels.map { it.id to it.label }
        val selIdx = subChoices.indexOfFirst { it.first == cfg.activeSubmodel }.coerceAtLeast(0)
        val opts = subChoices.map { (_, label) -> StormChoiceOption(title = label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_details_hardware_override),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Memory,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = subChoices.getOrElse(idx) { subChoices.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(activeSubmodel = chosen) }
            },
            onDismiss = { dlg.showSubmodelChoice = false },
        )
    }

    if (dlg.showJitModeChoice) {
        val jitChoices = listOf(
            Triple(NativeCore.JIT_AUTO, R.string.compiler_profile_auto, R.string.compiler_profile_auto_desc),
            Triple(NativeCore.JIT_COMPATIBILITY, R.string.compiler_profile_compatibility, R.string.compiler_profile_compatibility_desc),
            Triple(NativeCore.JIT_BALANCED, R.string.compiler_profile_balanced, R.string.compiler_profile_balanced_desc),
            Triple(NativeCore.JIT_PERFORMANCE, R.string.compiler_profile_performance, R.string.compiler_profile_performance_desc),
            Triple(NativeCore.JIT_ULTRA, R.string.compiler_profile_ultra, R.string.compiler_profile_ultra_desc),
        )
        val selIdx = jitChoices.indexOfFirst { it.first == cfg.jitMode }.coerceAtLeast(0)
        val opts = jitChoices.map { (_, titleRes, descRes) ->
            StormChoiceOption(
                title = stringResource(titleRes),
                subtitle = stringResource(descRes),
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_storm_compiler_mode),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Speed,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = jitChoices.getOrElse(idx) { jitChoices.first() }.first
                SpectrumPrefs.updateCoreConfig {
                    it.copy(
                        jitMode = chosen,
                        compilerProfile = NativeCore.jitModeToProfile(chosen),
                    )
                }
            },
            onDismiss = { dlg.showJitModeChoice = false },
        )
    }

    if (dlg.showCpuTurboChoice) {
        val speeds = listOf(
            0 to R.string.cpu_turbo_native_desc,
            7 to R.string.cpu_turbo_7_desc,
            14 to R.string.cpu_turbo_14_desc,
            28 to R.string.cpu_turbo_28_desc,
            56 to R.string.cpu_turbo_56_desc,
        )
        val selIdx = speeds.indexOfFirst { it.first == cfg.cpuTurboMhz }.coerceAtLeast(0)
        val nativeStr = stringResource(R.string.cpu_turbo_native)
        val opts = speeds.map { (mhz, descRes) ->
            StormChoiceOption(
                title = if (mhz == 0) nativeStr else "$mhz MHz",
                subtitle = stringResource(descRes),
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_cpu_turbo),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Speed,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val mhz = speeds.getOrElse(idx) { speeds.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(cpuTurboMhz = mhz) }
            },
            onDismiss = { dlg.showCpuTurboChoice = false },
        )
    }

    if (dlg.showJoystickChoice) {
        val joys = listOf(
            NativeCore.JOY_TYPE_KEMPSTON to stringResource(R.string.joy_kempston),
            NativeCore.JOY_TYPE_SINCLAIR_1 to stringResource(R.string.joy_sinclair1),
            NativeCore.JOY_TYPE_SINCLAIR_2 to stringResource(R.string.joy_sinclair2),
            NativeCore.JOY_TYPE_CURSOR to stringResource(R.string.joy_cursor),
            NativeCore.JOY_TYPE_FULLER to stringResource(R.string.joy_fuller),
            NativeCore.JOY_TYPE_MD_3BTN to stringResource(R.string.joy_md3),
        )
        val selIdx = joys.indexOfFirst { it.first == cfg.joystickType }.coerceAtLeast(0)
        val opts = joys.map { (_, label) -> StormChoiceOption(title = label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_joystick_type),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Gamepad,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = joys.getOrElse(idx) { joys.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(joystickType = chosen) }
            },
            onDismiss = { dlg.showJoystickChoice = false },
        )
    }

    if (dlg.showFastForwardChoice) {
        val unlimitedLabel = stringResource(R.string.ff_speed_unlimited)
        val selIdx = findClosestFastForwardPresetIndex(cfg.fastForwardMultiplier)
        val opts = STORM_FF_SPEED_PRESETS.map { StormChoiceOption(title = formatFastForwardSpeedLabel(it, unlimitedLabel)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_ff_speed),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Speed,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val speed = STORM_FF_SPEED_PRESETS.getOrElse(idx) { 2.0f }
                SpectrumPrefs.updateCoreConfig { it.copy(fastForwardMultiplier = speed) }
            },
            onDismiss = { dlg.showFastForwardChoice = false },
        )
    }

    if (dlg.showRewindSpeedChoice) {
        val selIdx = findClosestRewindPresetIndex(cfg.rewindSpeedMultiplier)
        val opts = STORM_RW_SPEED_PRESETS.map { StormChoiceOption(title = formatRewindSpeedLabel(it)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_rewind_speed),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Speed,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val speed = STORM_RW_SPEED_PRESETS.getOrElse(idx) { 1.0f }
                SpectrumPrefs.updateCoreConfig { it.copy(rewindSpeedMultiplier = speed) }
            },
            onDismiss = { dlg.showRewindSpeedChoice = false },
        )
    }

    if (dlg.showFrameSkipChoice) {
        val opts = (0..4).map { fs ->
            StormChoiceOption(title = if (fs == 0) stringResource(R.string.off_label) else "$fs")
        }
        val selIdx = cfg.frameskip.coerceIn(0, 4)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_frame_skip),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Tune,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(frameskip = idx) } },
            onDismiss = { dlg.showFrameSkipChoice = false },
        )
    }

    if (dlg.showRunAheadChoice) {
        val opts = (0..4).map { ra ->
            StormChoiceOption(title = if (ra == 0) stringResource(R.string.off_label) else stringResource(R.string.unit_frames_short, ra))
        }
        val selIdx = cfg.runAheadFrames.coerceIn(0, 4)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_run_ahead),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Speed,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(runAheadFrames = idx) } },
            onDismiss = { dlg.showRunAheadChoice = false },
        )
    }

    if (dlg.showRewindBufferChoice) {
        val sizes = listOf(4, 8, 16, 32, 64)
        val selIdx = sizes.indexOf(cfg.rewindBufferMb).coerceAtLeast(2)
        val opts = sizes.map { StormChoiceOption(title = "$it MB") }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_rewind_buffer_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Memory,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val mb = sizes.getOrElse(idx) { 16 }
                SpectrumPrefs.updateCoreConfig { it.copy(rewindBufferMb = mb) }
            },
            onDismiss = { dlg.showRewindBufferChoice = false },
        )
    }

    if (dlg.showRendererChoice) {
        val selIdx = if (cfg.graphicsBackend == 1 && vkSupported) 1 else 0
        val opts = listOf(
            StormChoiceOption(
                title = "OpenGL",
                subtitle = stringResource(R.string.vid_renderer_opengl_desc),
            ),
            StormChoiceOption(
                title = "Vulkan",
                subtitle = if (vkSupported) {
                    stringResource(R.string.vid_renderer_vulkan_desc)
                } else {
                    stringResource(R.string.vid_vk_not_supported)
                },
                enabled = vkSupported,
            ),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_renderer_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Tv,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(graphicsBackend = idx) } },
            onDismiss = { dlg.showRendererChoice = false },
        )
    }

    if (dlg.showResolutionScaleChoice) {
        val scales = listOf(1, 2, 3, 4)
        val selIdx = (cfg.resolutionScale - 1).coerceIn(0, 3)
        val opts = scales.map { s -> StormChoiceOption(title = stringResource(R.string.vid_scale_native_fmt, s)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_scale),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.AspectRatio,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(resolutionScale = scales[idx]) } },
            onDismiss = { dlg.showResolutionScaleChoice = false },
        )
    }

    if (dlg.showBorderModeChoice) {
        val opts = listOf(
            StormChoiceOption(title = stringResource(R.string.border_none)),
            StormChoiceOption(title = stringResource(R.string.border_normal)),
            StormChoiceOption(title = stringResource(R.string.border_full)),
        )
        val selIdx = cfg.borderMode.coerceIn(0, 2)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_border_mode),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.AspectRatio,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(borderMode = idx) } },
            onDismiss = { dlg.showBorderModeChoice = false },
        )
    }

    if (dlg.showPaletteChoice) {
        val pals = listOf(
            NativeCore.PALETTE_RGB_ACCURATE to stringResource(R.string.pal_rgb_accurate),
            NativeCore.PALETTE_PAL_COMPOSITE to stringResource(R.string.pal_pal_composite),
            NativeCore.PALETTE_ULAPLUS to stringResource(R.string.pal_ulaplus),
            NativeCore.PALETTE_MONO_WHITE to stringResource(R.string.pal_mono_white),
            NativeCore.PALETTE_MONO_GREEN to stringResource(R.string.pal_mono_green),
            NativeCore.PALETTE_MONO_AMBER to stringResource(R.string.pal_mono_amber),
        )
        val selIdx = pals.indexOfFirst { it.first == cfg.paletteMode }.coerceAtLeast(0)
        val opts = pals.map { (_, name) -> StormChoiceOption(title = name) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_palette_mode),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Palette,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = pals.getOrElse(idx) { pals.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(paletteMode = chosen) }
            },
            onDismiss = { dlg.showPaletteChoice = false },
        )
    }

    if (dlg.showAspectModeChoice) {
        val opts = listOf(
            StormChoiceOption(title = stringResource(R.string.vid_aspect_orig)),
            StormChoiceOption(title = stringResource(R.string.vid_aspect_int)),
            StormChoiceOption(title = stringResource(R.string.vid_aspect_full)),
        )
        val selIdx = cfg.aspectMode.coerceIn(0, 2)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_aspect),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.AspectRatio,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(aspectMode = idx) } },
            onDismiss = { dlg.showAspectModeChoice = false },
        )
    }

    if (dlg.showFpsPositionChoice) {
        val opts = listOf(
            StormChoiceOption(title = stringResource(R.string.fps_pos_top_left)),
            StormChoiceOption(title = stringResource(R.string.fps_pos_top_right)),
            StormChoiceOption(title = stringResource(R.string.fps_pos_bottom_left)),
            StormChoiceOption(title = stringResource(R.string.fps_pos_bottom_right)),
        )
        val selIdx = cfg.fpsPosition.coerceIn(0, 3)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.fps_position_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Tv,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(fpsPosition = idx.coerceIn(0, 3)) } },
            onDismiss = { dlg.showFpsPositionChoice = false },
        )
    }

    if (dlg.showVideoFilterChoice) {
        val hasSlangp = SpectrumSystem.entries.any {
            SpectrumPrefs.getOverlayProfile(it).retroArchShaderPath.isNotBlank()
        }
        val isMaxPerf = SpectrumPrefs.getEffectiveOptimizationProfile() == NativeCore.OPT_PERFORMANCE ||
            cfg.optimizationProfile == NativeCore.OPT_PERFORMANCE
        val lockedTag = stringResource(R.string.video_interlock_locked_by_max_perf_tag)
        val builtinFilters = listOf(
            Triple(NativeCore.FILTER_CRT_SCANLINES, R.string.filter_crt_scanlines, R.string.filter_crt_scanlines_desc),
            Triple(NativeCore.FILTER_RGB_SUBPIXEL, R.string.filter_rgb_subpixel, R.string.filter_rgb_subpixel_desc),
            Triple(NativeCore.FILTER_LCD_GRID, R.string.filter_lcd_grid, R.string.filter_lcd_grid_desc),
            Triple(NativeCore.FILTER_SHARP_BILINEAR, R.string.filter_sharp_bilinear, R.string.filter_sharp_bilinear_desc),
            Triple(NativeCore.FILTER_XBRZ_LITE, R.string.filter_xbrz_lite, R.string.filter_xbrz_lite_desc),
            Triple(NativeCore.FILTER_NEAREST, R.string.filter_nearest, R.string.filter_nearest_desc),
            Triple(NativeCore.FILTER_BILINEAR, R.string.filter_bilinear, R.string.filter_bilinear_desc),
            Triple(NativeCore.FILTER_FSR1, R.string.filter_fsr1, R.string.filter_fsr1_desc),
            Triple(NativeCore.FILTER_FSR3, R.string.filter_fsr3, R.string.filter_fsr3_desc),
        )
        val selIdx = builtinFilters.indexOfFirst { it.first == cfg.videoFilter }.coerceAtLeast(0)
        val opts = builtinFilters.map { (id, resId, descRes) ->
            val lockedByPerf = isMaxPerf && id == NativeCore.FILTER_FSR3
            val enabled = !hasSlangp && !lockedByPerf
            val baseTitle = stringResource(resId)
            val baseDesc = stringResource(descRes)
            StormChoiceOption(
                title = baseTitle,
                subtitle = if (lockedByPerf) "$lockedTag - $baseDesc" else baseDesc,
                enabled = enabled,
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_builtin_filter),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Tune,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val filterId = builtinFilters[idx].first
                val isFsr = filterId == NativeCore.FILTER_FSR1 || filterId == NativeCore.FILTER_FSR3
                SpectrumPrefs.updateCoreConfig { it.copy(videoFilter = filterId, fsrEnabled = isFsr) }
            },
            onDismiss = { dlg.showVideoFilterChoice = false },
        )
    }

    if (dlg.showFsrQualityChoice) {
        val fsrQualities = listOf(
            Triple(0, R.string.vid_fsr_q_native, R.string.vid_fsr_q_native_desc),
            Triple(1, R.string.vid_fsr_q_super, R.string.vid_fsr_q_super_desc),
            Triple(2, R.string.vid_fsr_q_quality, R.string.vid_fsr_q_quality_desc),
            Triple(3, R.string.vid_fsr_q_balanced, R.string.vid_fsr_q_balanced_desc),
            Triple(4, R.string.vid_fsr_q_performance, R.string.vid_fsr_q_performance_desc),
            Triple(5, R.string.vid_fsr_q_ultra_perf, R.string.vid_fsr_q_ultra_perf_desc),
        )
        val selIdx = cfg.fsrQualityMode.coerceIn(0, 5)
        val opts = fsrQualities.map { (_, resId, descRes) ->
            StormChoiceOption(
                title = stringResource(resId),
                subtitle = stringResource(descRes),
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_fsr_quality),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.GridView,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val q = fsrQualities.getOrElse(idx) { fsrQualities.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(fsrQualityMode = q) }
            },
            onDismiss = { dlg.showFsrQualityChoice = false },
        )
    }

    if (dlg.showDepth3dModeChoice) {
        val opts = listOf(
            StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_off)),
            StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_gyro)),
            StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_anaglyph)),
            StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_sbs)),
        )
        val selIdx = cfg.depth3dMode.coerceIn(0, 3)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_depth3d_mode_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.GridView,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(depth3dMode = idx) } },
            onDismiss = { dlg.showDepth3dModeChoice = false },
        )
    }

    if (dlg.showDepth3dStrengthChoice) {
        val values = listOf(25, 50, 75, 100)
        val selIdx = values.indexOf(cfg.depth3dStrength).let { if (it >= 0) it else 1 }
        val opts = values.map { StormChoiceOption(title = "$it%") }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_depth3d_strength_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.GridView,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(depth3dStrength = values[idx]) } },
            onDismiss = { dlg.showDepth3dStrengthChoice = false },
        )
    }
}

