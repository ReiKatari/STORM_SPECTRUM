package com.stormspectrum.emulator.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.stormspectrum.emulator.ui.emulator.skin.UnifiedSkinBezelDialog
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.ui.theme.StormTvCalibrationFullscreenDialog
import com.stormspectrum.emulator.ui.theme.TvCalibrationMode
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RetroArchShaderPreset
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.vulkandriver.VulkanDriverMetaHelper
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSeekBarPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.common.StormSystemDropdown
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import com.stormspectrum.emulator.vulkandriver.GraphicsTelemetry
import com.stormspectrum.emulator.vulkandriver.VulkanDriverManager
import ru.stormgames.spectrum.NativeCore
import java.io.File
import kotlin.math.roundToInt


@Composable
internal fun SettingsVideoPageContent(
    cfg: SpectrumCoreConfig,
    gfxTelemetry: GraphicsTelemetry,
    vkSupported: Boolean,
    vkGpuName: String,
    displayRefreshHz: Float,
    librashaderReady: Boolean,
    shaderPresets: List<RetroArchShaderPreset>,
    shaderTabSystem: SpectrumSystem,
    shaderPassRefresh: Int,
    onShaderTabSystemChange: (SpectrumSystem) -> Unit,
    onImportShader: (SpectrumSystem) -> Unit,
    dlg: SettingsDialogFlags,
) {
    val colors = watermelon
    StormDsPreferenceCategory(stringResource(R.string.vid_renderer_section))
    val activeRendererSummary = if (cfg.graphicsBackend == 1 && vkSupported) "Vulkan" else "OpenGL"
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_renderer_title),
        summary = activeRendererSummary,
        onClick = { dlg.showRendererChoice = true },
    )

    val vkVer = gfxTelemetry.vulkanDeviceApi.ifBlank { gfxTelemetry.vulkanInstanceApi }.ifBlank { "1.0" }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(13.dp))
            .padding(horizontal = 15.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.vid_gpu_info_title),
            color = colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
        )
        if (vkGpuName.isNotBlank()) {
            Text(
                text = vkGpuName,
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = stringResource(R.string.vid_min_gles_fmt, gfxTelemetry.glesVersion),
            color = colors.green,
            fontFamily = WatermelonMono,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = if (vkSupported) {
                listOf(stringResource(R.string.vid_min_vk_fmt, vkVer), gfxTelemetry.driverInfo.takeIf { it.isNotBlank() }).filterNotNull().joinToString(" \u2022 ")
            } else {
                stringResource(R.string.vid_vk_not_supported)
            },
            color = if (vkSupported) Color(0xFF22C55E) else colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }

    StormDsPreferenceCard(
        title = stringResource(R.string.vid_scale),
        summary = stringResource(R.string.vid_scale_native_fmt, cfg.resolutionScale),
        onClick = { dlg.showResolutionScaleChoice = true },
    )

    val borderRes = when (cfg.borderMode.coerceIn(0, 2)) {
        0 -> R.string.border_none
        2 -> R.string.border_full
        else -> R.string.border_normal
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.opt_border_mode),
        summary = stringResource(borderRes),
        onClick = { dlg.showBorderModeChoice = true },
    )

    val paletteNames = listOf(
        stringResource(R.string.pal_rgb_accurate),
        stringResource(R.string.pal_pal_composite),
        stringResource(R.string.pal_ulaplus),
        stringResource(R.string.pal_mono_white),
        stringResource(R.string.pal_mono_green),
        stringResource(R.string.pal_mono_amber),
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.opt_palette_mode),
        summary = paletteNames.getOrElse(cfg.paletteMode.coerceIn(0, 5)) { paletteNames.first() },
        onClick = { dlg.showPaletteChoice = true },
    )

    val aspectLabel = stringResource(
        when (cfg.aspectMode) {
            1 -> R.string.vid_aspect_int
            2 -> R.string.vid_aspect_full
            else -> R.string.vid_aspect_orig
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_aspect),
        summary = aspectLabel,
        onClick = { dlg.showAspectModeChoice = true },
    )

    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.video_show_fps),
        checked = cfg.showFps,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showFps = c) } },
    )
    val fpsPosLabel = stringResource(
        when (cfg.fpsPosition.coerceIn(0, 3)) {
            1 -> R.string.fps_pos_top_right
            2 -> R.string.fps_pos_bottom_left
            3 -> R.string.fps_pos_bottom_right
            else -> R.string.fps_pos_top_left
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.fps_position_title),
        summary = fpsPosLabel,
        enabled = cfg.showFps,
        onClick = { dlg.showFpsPositionChoice = true },
    )

    val autoOrient by SpectrumPrefs.autoSkinBezelState
    val activeBezelKey = SpectrumPrefs.skinStates[shaderTabSystem] ?: SpectrumPrefs.defaultSkinFor(shaderTabSystem)
    val activeSkinBezelLabel = if (cfg.showConsoleSkin) {
        val skinTitle = stringResource(SpectrumSkinId.fromKey(activeBezelKey, shaderTabSystem).labelRes)
        if (autoOrient) "$skinTitle (${stringResource(R.string.auto_skin_bezel_title)})" else skinTitle
    } else {
        stringResource(R.string.off_label)
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.skin_bezel_unified_title),
        summary = activeSkinBezelLabel,
        onClick = { dlg.showUnifiedSkinBezelDialog = true },
    )
    if (dlg.showUnifiedSkinBezelDialog) {
        UnifiedSkinBezelDialog(
            initialSystem = shaderTabSystem,
            onDismiss = { dlg.showUnifiedSkinBezelDialog = false },
        )
    }

    val tvLabelContext = LocalContext.current
    val tvMode = TvCalibrationMode.fromId(cfg.tvCalibrationMode)
    val tvModeLabel = stormTvCalibrationModeLabel(tvMode)
    StormDsPreferenceCard(
        title = stringResource(R.string.tv_calibration_title),
        summary = if (tvMode == TvCalibrationMode.OFF) {
            stringResource(R.string.tv_calibration_desc)
        } else {
            tvModeLabel
        },
        onClick = { dlg.showTvCalibrationDialog = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.tv_calibration_bg_toggle),
        summary = stringResource(R.string.tv_calibration_bg_desc),
        checked = cfg.tvCalibrationAsBackground,
        onCheckedChange = { checked ->
            SpectrumPrefs.updateCoreConfig {
                val nextMode = if (checked && TvCalibrationMode.fromId(it.tvCalibrationMode) == TvCalibrationMode.OFF) {
                    TvCalibrationMode.WHITE_SNOW.id
                } else {
                    it.tvCalibrationMode
                }
                it.copy(tvCalibrationAsBackground = checked, tvCalibrationMode = nextMode)
            }
        },
    )
    if (dlg.showTvCalibrationDialog) {
        StormTvCalibrationFullscreenDialog(
            initialMode = tvMode,
            backgroundEnabled = cfg.tvCalibrationAsBackground,
            onSelectMode = { mode ->
                SpectrumPrefs.updateCoreConfig { it.copy(tvCalibrationMode = mode.id) }
            },
            onToggleBackground = { enabled ->
                SpectrumPrefs.updateCoreConfig {
                    val nextMode = if (enabled && TvCalibrationMode.fromId(it.tvCalibrationMode) == TvCalibrationMode.OFF) {
                        TvCalibrationMode.WHITE_SNOW.id
                    } else {
                        it.tvCalibrationMode
                    }
                    it.copy(tvCalibrationAsBackground = enabled, tvCalibrationMode = nextMode)
                }
            },
            onDismiss = { dlg.showTvCalibrationDialog = false },
            modeLabel = { m -> stormTvCalibrationModeLabelText(tvLabelContext, m) },
            titleText = stringResource(R.string.tv_calibration_title),
            backgroundToggleLabel = stringResource(R.string.tv_calibration_bg_toggle),
            hudHintText = stringResource(R.string.tv_calibration_hud_hint),
            closeLabel = stringResource(R.string.close),
        )
    }

    // AMD FSR 1/3 & Frame Generation
    val activeTabSlangp = SpectrumPrefs.getOverlayProfile(shaderTabSystem).retroArchShaderPath
    val anySlangpPath = activeTabSlangp.ifBlank {
        SpectrumSystem.entries
            .map { SpectrumPrefs.getOverlayProfile(it).retroArchShaderPath }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
    }
    val clearAllSlangp: () -> Unit = {
        SpectrumSystem.entries.forEach { sys ->
            SpectrumPrefs.updateOverlayProfile(sys) { it.copy(retroArchShaderPath = "") }
        }
        runCatching { NativeCore.setLibrashaderPreset("") }
    }
    val interlock = computeVideoInterlockState(
        cfg = cfg,
        activeSlangpPath = anySlangpPath,
        effectiveFilter = cfg.videoFilter,
        isVulkan = cfg.graphicsBackend == 1,
        displayRefreshHz = displayRefreshHz,
        fsrQualityMode = cfg.fsrQualityMode,
        fsrSharpness = cfg.fsrSharpness,
        autoSkinBezelOrientation = autoOrient,
    )

    StormDsPreferenceCategory(stringResource(R.string.vid_fsr_section))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VideoInterlockBanner(
            state = interlock,
            onClearSlangp = clearAllSlangp,
            onSwitchToBalanced = { applyBalancedProfile() },
        )
        if (interlock.builtinFiltersLocked) {
            InterlockInlineHint(
                message = stringResource(R.string.video_interlock_locked_by_slangp),
                actionLabel = stringResource(R.string.video_interlock_clear_slangp),
                isWarning = true,
                onAction = clearAllSlangp,
            )
        }
    }

    val builtinFilters = listOf(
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
    val activeFilterRes = builtinFilters.firstOrNull { it.first == cfg.videoFilter }?.second
        ?: builtinFilters.first().second
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_builtin_filter),
        summary = stringResource(activeFilterRes),
        enabled = !interlock.builtinFiltersLocked,
        onClick = { dlg.showVideoFilterChoice = true },
    )

    val fsrQualities = listOf(
        0 to R.string.vid_fsr_q_native,
        1 to R.string.vid_fsr_q_super,
        2 to R.string.vid_fsr_q_quality,
        3 to R.string.vid_fsr_q_balanced,
        4 to R.string.vid_fsr_q_performance,
        5 to R.string.vid_fsr_q_ultra_perf,
    )
    val activeFsrQualityLabel = stringResource(
        fsrQualities.getOrElse(cfg.fsrQualityMode.coerceIn(0, 5)) { fsrQualities.first() }.second,
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_fsr_quality),
        summary = if (interlock.fsrParamsLocked && !interlock.isFsrFilter) {
            "$activeFsrQualityLabel (${stringResource(R.string.fsr_interlock_requires_fsr)})"
        } else {
            activeFsrQualityLabel
        },
        enabled = !interlock.fsrParamsLocked,
        onClick = { dlg.showFsrQualityChoice = true },
    )

    StormDsSeekBarPreferenceCard(
        title = stringResource(R.string.vid_fsr_sharpness),
        valueText = "${cfg.fsrSharpness.coerceIn(0, 100)}%",
        value = cfg.fsrSharpness.toFloat(),
        valueRange = 0f..100f,
        formatValue = { "${it.roundToInt().coerceIn(0, 100)}%" },
        enabled = !interlock.fsrParamsLocked,
        onValueChangeFinished = { v ->
            SpectrumPrefs.updateCoreConfig { it.copy(fsrSharpness = v.roundToInt().coerceIn(0, 100)) }
        },
    )

    val frameGenEnabled = !interlock.frameGenLocked
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.vid_frame_gen_title),
        summary = stringResource(
            if (interlock.frameGenLocked) R.string.video_interlock_frame_gen_locked_max_perf
            else R.string.vid_frame_gen_sub,
        ),
        checked = cfg.frameGenEnabled && frameGenEnabled,
        enabled = frameGenEnabled,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(frameGenEnabled = c) } },
    )
    if (interlock.showVulkanLowHzWarning) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            InterlockInlineHint(
                message = stringResource(R.string.video_interlock_frame_gen_vulkan_hz_warn),
                isWarning = true,
            )
        }
    }

    // 3D Depth
    val depthModeResList = listOf(
        R.string.vid_depth3d_mode_off,
        R.string.vid_depth3d_mode_gyro,
        R.string.vid_depth3d_mode_anaglyph,
        R.string.vid_depth3d_mode_sbs,
    )
    StormDsPreferenceCategory(stringResource(R.string.vid_depth3d_section))
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_depth3d_mode_title),
        summary = stringResource(depthModeResList[cfg.depth3dMode.coerceIn(0, 3)]),
        onClick = { dlg.showDepth3dModeChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_depth3d_strength_title),
        summary = "${cfg.depth3dStrength}%",
        enabled = cfg.depth3dMode != 0,
        onClick = { dlg.showDepth3dStrengthChoice = true },
    )

    // Vulkan Driver Manager category
    if (vkSupported || cfg.graphicsBackend == 1) {
        StormDsPreferenceCategory(stringResource(R.string.vid_vulkan_driver_cat))
        val installedDrivers = SpectrumPrefs.installedVulkanDriversState.value
        val activeDriverObj = cfg.customVulkanDriverPath.takeIf { it.isNotBlank() }?.let { path ->
            VulkanDriverMetaHelper.findInstalledDriverByPath(path, installedDrivers)
        }
        val hasValidCustomDriver = cfg.customVulkanDriverPath.isNotBlank() && File(cfg.customVulkanDriverPath).isFile
        val activeDriverSub = if (!hasValidCustomDriver) {
            stringResource(R.string.vid_driver_active_system)
        } else {
            val name = activeDriverObj?.formattedDetailedLabel() ?: File(cfg.customVulkanDriverPath).name
            stringResource(R.string.vid_driver_active_custom_fmt, name)
        }
        StormDsPreferenceCard(
            title = stringResource(R.string.vk_mgr_title),
            summary = activeDriverSub,
            onClick = { dlg.showVulkanDriverSheet = true },
            trailing = if (hasValidCustomDriver) {
                {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.red.copy(alpha = 0.2f))
                            .clickable { VulkanDriverManager.setSystemDriver() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(R.string.reset), color = colors.red, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                null
            },
        )
    }

    // RetroArch Shaders
    StormDsPreferenceCategory(stringResource(R.string.vid_shaders))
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
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (librashaderReady) R.string.set_librashader_active else R.string.set_librashader_fallback),
                    color = if (librashaderReady) Color(0xFF22C55E) else colors.text2,
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                )
                Text(
                    text = stringResource(R.string.shader_import_formats_hint),
                    color = colors.text3,
                    fontFamily = WatermelonMono,
                    fontSize = 9.5.sp,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.greenDim)
                    .border(1.dp, colors.green, RoundedCornerShape(8.dp))
                    .clickable { onImportShader(shaderTabSystem) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(stringResource(R.string.shader_import_btn), color = colors.green, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        StormSystemDropdown(
            selectedSystem = shaderTabSystem,
            onSelectSystem = onShaderTabSystemChange,
            highlighted = true,
            modifier = Modifier.fillMaxWidth(),
        )

        val activeShaderPath = SpectrumPrefs.getOverlayProfile(shaderTabSystem).retroArchShaderPath
        val shaderTabInterlock = computeVideoInterlockState(
            cfg = cfg,
            activeSlangpPath = activeShaderPath,
            effectiveFilter = cfg.videoFilter,
            isVulkan = cfg.graphicsBackend == 1,
            displayRefreshHz = displayRefreshHz,
            fsrQualityMode = cfg.fsrQualityMode,
            fsrSharpness = cfg.fsrSharpness,
        )
        VideoInterlockBanner(
            state = shaderTabInterlock,
            compact = true,
            onClearSlangp = {
                SpectrumPrefs.updateOverlayProfile(shaderTabSystem) { it.copy(retroArchShaderPath = "") }
                runCatching { NativeCore.setLibrashaderPreset("") }
            },
            onSwitchToBalanced = { applyBalancedProfile() },
        )
        val matchedPreset = shaderPresets.firstOrNull { it.path == activeShaderPath }
        val activePresetLabel = when {
            matchedPreset != null && matchedPreset.displayNameRes != 0 -> stringResource(matchedPreset.displayNameRes)
            matchedPreset != null -> matchedPreset.displayName
            activeShaderPath.isNotBlank() -> java.io.File(activeShaderPath).nameWithoutExtension
            else -> stringResource(R.string.off_label)
        }
        StormDsPreferenceCard(
            title = stringResource(R.string.vid_shaders),
            summary = "$activePresetLabel (${shaderPresets.size})",
            onClick = { dlg.showShaderPresetChoice = true },
        )
    }

    val activeShaderPath = SpectrumPrefs.getOverlayProfile(shaderTabSystem).retroArchShaderPath
    if (activeShaderPath.isNotBlank()) {
        val pass0 = remember(activeShaderPath, shaderPassRefresh) {
            ShaderRepository.readPresetPass0Options(activeShaderPath)
        }
        val isCustomClone = activeShaderPath.endsWith("_custom.slangp")
        val filterSummary = stringResource(
            if (pass0.filterLinear) R.string.shader_filter_linear else R.string.shader_filter_nearest,
        )
        val scaleSummary = when {
            !isCustomClone && pass0.scaleType == "viewport" -> stringResource(R.string.shader_scale_default)
            pass0.scaleType == "viewport" -> stringResource(R.string.shader_scale_viewport)
            pass0.scale.startsWith("2") -> "2x"
            pass0.scale.startsWith("3") -> "3x"
            pass0.scale.startsWith("4") -> "4x"
            else -> "1x"
        }
        StormDsPreferenceCard(
            title = stringResource(R.string.shader_pass0_filter_card_title),
            summary = filterSummary,
            onClick = { dlg.showShaderPassFilterChoice = true },
        )
        StormDsPreferenceCard(
            title = stringResource(R.string.shader_pass0_scale_card_title),
            summary = scaleSummary,
            onClick = { dlg.showShaderPassScaleChoice = true },
        )
    }
}

@Composable
private fun stormTvCalibrationModeLabel(mode: TvCalibrationMode): String {
    return stringResource(tvCalibrationModeResId(mode))
}

private fun stormTvCalibrationModeLabelText(context: android.content.Context, mode: TvCalibrationMode): String {
    return context.getString(tvCalibrationModeResId(mode))
}

private fun tvCalibrationModeResId(mode: TvCalibrationMode): Int {
    return when (mode) {
        TvCalibrationMode.OFF -> R.string.tv_mode_off
        TvCalibrationMode.WHITE_SNOW -> R.string.tv_mode_white_snow
        TvCalibrationMode.UEIT -> R.string.tv_mode_ueit
        TvCalibrationMode.TIT_0249 -> R.string.tv_mode_tit_0249
        TvCalibrationMode.SMPTE -> R.string.tv_mode_smpte
        TvCalibrationMode.PM5544 -> R.string.tv_mode_pm5544
        TvCalibrationMode.EBU -> R.string.tv_mode_ebu
        TvCalibrationMode.FUBK -> R.string.tv_mode_fubk
        TvCalibrationMode.INDIAN_HEAD -> R.string.tv_mode_indian_head
    }
}

