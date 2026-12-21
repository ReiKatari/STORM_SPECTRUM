@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.stormspectrum.emulator.ui.emulator.overlay

import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RetroArchShaderPreset
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.settings.InterlockInlineHint
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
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

@Composable
internal fun OverlayPickerShadersSection(
    activeTab: SpectrumSystem,
    profile: SystemOverlayProfile,
    shaderPresets: List<RetroArchShaderPreset>,
    passOptionsTick: Int,
    context: Context,
    onPassOptionsUpdated: () -> Unit,
    onOpenShaderGallery: () -> Unit,
    onShaderChanged: ((SpectrumSystem, String) -> Unit)?,
) {
    ShaderPresetSection(
        activeTab = activeTab,
        profile = profile,
        shaderPresets = shaderPresets,
        passOptionsTick = passOptionsTick,
        context = context,
        onPassOptionsUpdated = onPassOptionsUpdated,
        onOpenShaderGallery = onOpenShaderGallery,
        onShaderChanged = onShaderChanged,
    )
    BuiltInVideoFilterSection(
        activeTab = activeTab,
        profile = profile,
        onShaderChanged = onShaderChanged,
    )
}

@Composable
private fun ShaderPresetSection(
    activeTab: SpectrumSystem,
    profile: SystemOverlayProfile,
    shaderPresets: List<RetroArchShaderPreset>,
    passOptionsTick: Int,
    context: Context,
    onPassOptionsUpdated: () -> Unit,
    onOpenShaderGallery: () -> Unit,
    onShaderChanged: ((SpectrumSystem, String) -> Unit)?,
) {
    val colors = watermelon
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
            .clickable { onOpenShaderGallery() }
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
            onPassOptionsUpdated()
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
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp),) {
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
}

@Composable
private fun BuiltInVideoFilterSection(
    activeTab: SpectrumSystem,
    profile: SystemOverlayProfile,
    onShaderChanged: ((SpectrumSystem, String) -> Unit)?,
) {
    val colors = watermelon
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
}
