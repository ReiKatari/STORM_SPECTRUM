package com.stormspectrum.emulator.ui.emulator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormChoiceOption
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.common.StormSettingsChoiceDialog
import com.stormspectrum.emulator.ui.common.StormShaderGalleryDialog
import com.stormspectrum.emulator.ui.settings.InterlockInlineHint
import com.stormspectrum.emulator.ui.settings.VideoInterlockBanner
import com.stormspectrum.emulator.ui.settings.applyBalancedProfile
import com.stormspectrum.emulator.ui.settings.computeVideoInterlockState
import com.stormspectrum.emulator.ui.settings.readDisplayRefreshHz
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore
import kotlin.math.roundToInt

@Composable
internal fun VideoSettingsDialog(
    system: SpectrumSystem,
    isVulkanActive: Boolean,
    onConfigApplied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val coreCfg = SpectrumPrefs.coreConfigState.value
    val overlayProf = SpectrumPrefs.overlayStates[system] ?: SpectrumPrefs.defaultOverlayFor(system)
    val activeFilter = overlayProf.shaderOverlay
    val displayRefreshHz = remember { readDisplayRefreshHz(context) }
    val interlock = computeVideoInterlockState(
        cfg = coreCfg,
        activeSlangpPath = overlayProf.retroArchShaderPath,
        effectiveFilter = activeFilter,
        isVulkan = isVulkanActive,
        displayRefreshHz = displayRefreshHz,
        fsrQualityMode = coreCfg.fsrQualityMode,
        fsrSharpness = coreCfg.fsrSharpness,
    )
    val clearSlangp: () -> Unit = {
        SpectrumPrefs.updateOverlayProfile(system) { it.copy(retroArchShaderPath = "") }
        runCatching { NativeCore.setLibrashaderPreset("") }
        onConfigApplied()
    }
    val filterModes = listOf(
        Triple(NativeCore.FILTER_RGB_SUBPIXEL, R.string.filter_rgb_subpixel, R.string.filter_rgb_subpixel_desc),
        Triple(NativeCore.FILTER_LCD_GRID, R.string.filter_lcd_grid, R.string.filter_lcd_grid_desc),
        Triple(NativeCore.FILTER_SHARP_BILINEAR, R.string.filter_sharp_bilinear, R.string.filter_sharp_bilinear_desc),
        Triple(NativeCore.FILTER_CRT_SCANLINES, R.string.filter_crt_scanlines, R.string.filter_crt_scanlines_desc),
        Triple(NativeCore.FILTER_XBRZ_LITE, R.string.filter_xbrz_lite, R.string.filter_xbrz_lite_desc),
        Triple(NativeCore.FILTER_NEAREST, R.string.filter_nearest, R.string.filter_nearest_desc),
        Triple(NativeCore.FILTER_BILINEAR, R.string.filter_bilinear, R.string.filter_bilinear_desc),
        Triple(NativeCore.FILTER_FSR1, R.string.filter_fsr1, R.string.filter_fsr1_desc),
        Triple(NativeCore.FILTER_FSR3, R.string.filter_fsr3, R.string.filter_fsr3_desc),
    )
    val fsrQualities = listOf(
        0 to R.string.vid_fsr_q_native,
        1 to R.string.vid_fsr_q_super,
        2 to R.string.vid_fsr_q_quality,
        3 to R.string.vid_fsr_q_balanced,
        4 to R.string.vid_fsr_q_performance,
        5 to R.string.vid_fsr_q_ultra_perf,
    )
    val depth3dModes = listOf(
        0 to R.string.vid_depth3d_mode_off,
        1 to R.string.vid_depth3d_mode_sbs,
        2 to R.string.vid_depth3d_mode_anaglyph,
    )
    var showFsrQualityChoice by remember { mutableStateOf(false) }
    var showDepth3dModeChoice by remember { mutableStateOf(false) }
    var showShaderGallery by remember { mutableStateOf(false) }
    var showFpsPosChoice by remember { mutableStateOf(false) }
    val shaderPresets = remember(overlayProf.retroArchShaderPath, showShaderGallery) {
        ShaderRepository.listPresets(context)
    }
    val activeShaderSummary = remember(shaderPresets, overlayProf.retroArchShaderPath) {
        shaderPresets.firstOrNull { it.path == overlayProf.retroArchShaderPath }?.localizedName(context)
            ?: overlayProf.retroArchShaderPath.takeIf { it.isNotBlank() }?.substringAfterLast('/')
            ?: context.getString(R.string.off_label)
    }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.set_video_title),
        icon = Icons.Filled.DisplaySettings,
        maxWidth = 760.dp,
        maxHeightFraction = 0.85f,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VideoInterlockBanner(
                state = interlock,
                compact = true,
                onClearSlangp = clearSlangp,
                onSwitchToBalanced = {
                    applyBalancedProfile()
                    onConfigApplied()
                },
            )

            StormDsPreferenceCategory(title = stringResource(R.string.vid_builtin_filter))

            filterModes.forEach { (id, titleRes, descRes) ->
                val sel = activeFilter == id && !interlock.hasActiveSlangp
                val isFsr3 = id == NativeCore.FILTER_FSR3
                val lockedByMaxPerf = isFsr3 && interlock.isMaxPerformance
                val rowEnabled = !interlock.builtinFiltersLocked && !lockedByMaxPerf
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (rowEnabled) 1f else 0.48f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (sel) colors.greenDim else colors.surface2)
                        .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                        .clickable(enabled = rowEnabled) {
                            SpectrumPrefs.updateOverlayProfile(system) { it.copy(shaderOverlay = id, retroArchShaderPath = "") }
                            SpectrumPrefs.updateCoreConfig { it.copy(videoFilter = id) }
                            runCatching { NativeCore.setLibrashaderPreset("") }
                            onConfigApplied()
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(titleRes),
                            color = if (sel) colors.green else colors.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(descRes),
                            color = colors.text3,
                            fontSize = 10.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (lockedByMaxPerf && !interlock.builtinFiltersLocked) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFFF59E0B).copy(alpha = 0.2f))
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(10.dp))
                            Text(
                                text = stringResource(R.string.video_interlock_locked_by_max_perf_tag),
                                color = Color(0xFFF59E0B),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            StormDsPreferenceCard(
                title = stringResource(R.string.vid_shaders),
                summary = activeShaderSummary,
                icon = Icons.Filled.AutoAwesome,
                horizontalPadding = 0.dp,
                onClick = { showShaderGallery = true },
            )

            if (interlock.hasActiveSlangp) {
                InterlockInlineHint(
                    message = stringResource(R.string.video_interlock_locked_by_slangp),
                    actionLabel = stringResource(R.string.video_interlock_clear_slangp),
                    isWarning = true,
                    onAction = clearSlangp,
                )
            } else if (!interlock.isFsrFilter) {
                InterlockInlineHint(message = stringResource(R.string.fsr_interlock_requires_fsr))
            }

            val activeFsrPill = stringResource(
                fsrQualities.getOrElse(coreCfg.fsrQualityMode.coerceIn(0, 5)) { fsrQualities.first() }.second,
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.vid_fsr_quality),
                summary = activeFsrPill,
                enabled = !interlock.fsrParamsLocked,
                horizontalPadding = 0.dp,
                onClick = { showFsrQualityChoice = true },
            )

            var fsrSharpnessSlider by remember(coreCfg.fsrSharpness) {
                mutableFloatStateOf(coreCfg.fsrSharpness.toFloat())
            }
            Column(modifier = Modifier.fillMaxWidth().alpha(if (interlock.fsrParamsLocked) 0.48f else 1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.vid_fsr_sharpness), color = colors.text, fontSize = 12.sp)
                    Text("${fsrSharpnessSlider.roundToInt().coerceIn(0, 100)}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp)
                }
                Slider(
                    value = fsrSharpnessSlider,
                    onValueChange = { fsrSharpnessSlider = it },
                    onValueChangeFinished = {
                        val clamped = fsrSharpnessSlider.roundToInt().coerceIn(0, 100)
                        fsrSharpnessSlider = clamped.toFloat()
                        SpectrumPrefs.updateCoreConfig { it.copy(fsrSharpness = clamped) }
                        onConfigApplied()
                    },
                    enabled = !interlock.fsrParamsLocked,
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                )
            }

            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.vid_frame_gen_title),
                summary = if (interlock.frameGenLocked) {
                    stringResource(R.string.video_interlock_frame_gen_locked_max_perf)
                } else {
                    stringResource(R.string.vid_frame_gen_sub)
                },
                checked = coreCfg.frameGenEnabled,
                onCheckedChange = { checked ->
                    SpectrumPrefs.updateCoreConfig { it.copy(frameGenEnabled = checked) }
                    onConfigApplied()
                },
                enabled = !interlock.frameGenLocked,
                horizontalPadding = 0.dp,
            )
            if (interlock.showVulkanLowHzWarning && coreCfg.frameGenEnabled) {
                InterlockInlineHint(
                    message = stringResource(R.string.video_interlock_frame_gen_vulkan_hz_warn),
                    isWarning = true,
                )
            }

            StormDsPreferenceCategory(title = stringResource(R.string.vid_depth3d_section))
            val curDepthLabel = stringResource(
                depth3dModes.firstOrNull { it.first == coreCfg.depth3dMode }?.second ?: R.string.vid_depth3d_mode_off,
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.vid_depth3d_mode_title),
                summary = curDepthLabel,
                horizontalPadding = 0.dp,
                onClick = { showDepth3dModeChoice = true },
            )
            if (coreCfg.depth3dMode != 0) {
                var strengthSlider by remember(coreCfg.depth3dStrength) { mutableFloatStateOf(coreCfg.depth3dStrength.toFloat()) }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.vid_depth3d_strength_title), color = colors.text, fontSize = 12.sp)
                        Text("${strengthSlider.roundToInt()}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp)
                    }
                    Slider(
                        value = strengthSlider,
                        onValueChange = { strengthSlider = it },
                        onValueChangeFinished = {
                            val clamped = strengthSlider.roundToInt().coerceIn(0, 100)
                            SpectrumPrefs.updateCoreConfig { it.copy(depth3dStrength = clamped) }
                            onConfigApplied()
                        },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                    )
                }
            }

            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.opt_show_console_skin),
                summary = stringResource(R.string.opt_show_console_skin_desc),
                checked = coreCfg.showConsoleSkin,
                onCheckedChange = { c ->
                    SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = c) }
                    onConfigApplied()
                },
                horizontalPadding = 0.dp,
            )

            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.video_show_fps),
                checked = coreCfg.showFps,
                onCheckedChange = { checked ->
                    SpectrumPrefs.updateCoreConfig { it.copy(showFps = checked) }
                    onConfigApplied()
                },
                horizontalPadding = 0.dp,
            )

            val fpsPosOpts = listOf(
                0 to R.string.fps_pos_top_left,
                1 to R.string.fps_pos_top_right,
                2 to R.string.fps_pos_bottom_left,
                3 to R.string.fps_pos_bottom_right,
            )
            val activeFpsPosLabel = stringResource(
                fpsPosOpts.getOrElse(coreCfg.fpsPosition.coerceIn(0, 3)) { fpsPosOpts.first() }.second,
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.fps_position_title),
                summary = activeFpsPosLabel,
                enabled = coreCfg.showFps,
                horizontalPadding = 0.dp,
                onClick = { showFpsPosChoice = true },
            )

            StormDsPreferenceCategory(title = stringResource(R.string.vid_sinclair_display))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(1, 2, 3, 4).forEach { scale ->
                    val sel = coreCfg.resolutionScale == scale
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) colors.green else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                            .clickable {
                                SpectrumPrefs.updateCoreConfig { it.copy(resolutionScale = scale) }
                                onConfigApplied()
                            }
                            .padding(vertical = 8.dp),
                    ) {
                        Text("${scale}x", color = if (sel) colors.onAccent else colors.text, fontFamily = WatermelonMono, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    0 to R.string.vid_aspect_orig,
                    1 to R.string.vid_aspect_int,
                    2 to R.string.vid_aspect_full,
                ).forEach { (aspectId, labelRes) ->
                    val sel = coreCfg.aspectMode == aspectId
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) colors.greenDim else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                            .clickable {
                                SpectrumPrefs.updateCoreConfig { it.copy(aspectMode = aspectId) }
                                onConfigApplied()
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                    ) {
                        Text(stringResource(labelRes), color = if (sel) colors.green else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    0 to R.string.border_none,
                    1 to R.string.border_normal,
                    2 to R.string.border_full,
                ).forEach { (bMode, labelRes) ->
                    val sel = coreCfg.borderMode == bMode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) colors.greenDim else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                            .clickable {
                                SpectrumPrefs.updateCoreConfig { it.copy(borderMode = bMode) }
                                onConfigApplied()
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                    ) {
                        Text(stringResource(labelRes), color = if (sel) colors.green else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    if (showShaderGallery) {
        StormShaderGalleryDialog(
            activeShaderPath = overlayProf.retroArchShaderPath,
            initialPresets = shaderPresets,
            onApply = { chosen ->
                SpectrumPrefs.updateOverlayProfile(system) { it.copy(retroArchShaderPath = chosen.path) }
                runCatching { NativeCore.setLibrashaderPreset(chosen.path) }
                onConfigApplied()
                showShaderGallery = false
            },
            onDismiss = { showShaderGallery = false },
        )
    }

    if (showFsrQualityChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_fsr_quality),
            icon = Icons.Filled.Tune,
            options = fsrQualities.map { StormChoiceOption(stringResource(it.second)) },
            selectedIndex = coreCfg.fsrQualityMode.coerceIn(0, 5),
            onSelect = { idx ->
                SpectrumPrefs.updateCoreConfig { it.copy(fsrQualityMode = idx) }
                onConfigApplied()
                showFsrQualityChoice = false
            },
            onDismiss = { showFsrQualityChoice = false },
        )
    }

    if (showDepth3dModeChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_depth3d_mode_title),
            icon = Icons.Filled.ViewInAr,
            options = depth3dModes.map { StormChoiceOption(stringResource(it.second)) },
            selectedIndex = depth3dModes.indexOfFirst { it.first == coreCfg.depth3dMode }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = depth3dModes.getOrElse(idx) { depth3dModes.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(depth3dMode = chosen) }
                onConfigApplied()
                showDepth3dModeChoice = false
            },
            onDismiss = { showDepth3dModeChoice = false },
        )
    }

    if (showFpsPosChoice) {
        val fpsPosChoices = listOf(
            0 to R.string.fps_pos_top_left,
            1 to R.string.fps_pos_top_right,
            2 to R.string.fps_pos_bottom_left,
            3 to R.string.fps_pos_bottom_right,
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.fps_position_title),
            icon = Icons.Filled.DisplaySettings,
            options = fpsPosChoices.map { StormChoiceOption(stringResource(it.second)) },
            selectedIndex = coreCfg.fpsPosition.coerceIn(0, 3),
            onSelect = { idx ->
                SpectrumPrefs.updateCoreConfig { it.copy(fpsPosition = idx.coerceIn(0, 3)) }
                onConfigApplied()
                showFpsPosChoice = false
            },
            onDismiss = { showFpsPosChoice = false },
        )
    }
}
