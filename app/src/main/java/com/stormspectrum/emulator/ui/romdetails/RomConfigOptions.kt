package com.stormspectrum.emulator.ui.romdetails

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.stormspectrum.emulator.R
import ru.stormgames.spectrum.NativeCore

internal enum class RomConfigDialog {
    RENAME,
    SUBMODEL,
    JIT,
    TURBO,
    JOY,
    TAPE_FAST,
    VIDEO_FILTER,
    BORDER,
    PALETTE,
    ASPECT,
    AY,
    AY_STEREO,
    RESET_STATS,
    RESET_CONFIG,
    SKIN_PICKER,
    OVERLAY_PICKER,
    MAGIC_STUDIO,
}

internal object RomConfigOptions {
    val jitOptions = listOf(
        Triple(null, R.string.use_global_setting, null),
        Triple(NativeCore.JIT_AUTO, R.string.compiler_profile_auto, R.string.compiler_profile_auto_desc),
        Triple(NativeCore.JIT_COMPATIBILITY, R.string.compiler_profile_compatibility, R.string.compiler_profile_compatibility_desc),
        Triple(NativeCore.JIT_BALANCED, R.string.compiler_profile_balanced, R.string.compiler_profile_balanced_desc),
        Triple(NativeCore.JIT_PERFORMANCE, R.string.compiler_profile_performance, R.string.compiler_profile_performance_desc),
        Triple(NativeCore.JIT_ULTRA, R.string.compiler_profile_ultra, R.string.compiler_profile_ultra_desc),
    )

    val turboOptions = listOf(
        Triple(null, R.string.use_global_setting, null),
        Triple(0, R.string.cpu_turbo_native, R.string.cpu_turbo_native_desc),
        Triple(7, null, R.string.cpu_turbo_7_desc),
        Triple(14, null, R.string.cpu_turbo_14_desc),
        Triple(28, null, R.string.cpu_turbo_28_desc),
        Triple(56, null, R.string.cpu_turbo_56_desc),
    )

    val joyOptions = listOf(
        null to R.string.use_global_setting,
        NativeCore.JOY_TYPE_KEMPSTON to R.string.joy_kempston,
        NativeCore.JOY_TYPE_SINCLAIR_1 to R.string.joy_sinclair1,
        NativeCore.JOY_TYPE_SINCLAIR_2 to R.string.joy_sinclair2,
        NativeCore.JOY_TYPE_CURSOR to R.string.joy_cursor,
        NativeCore.JOY_TYPE_FULLER to R.string.joy_fuller,
    )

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

    val borderOptions = listOf(
        null to R.string.use_global_setting,
        0 to R.string.border_none,
        1 to R.string.border_normal,
        2 to R.string.border_full,
    )

    val paletteOptions = listOf(
        null to R.string.use_global_setting,
        NativeCore.PALETTE_RGB_ACCURATE to R.string.pal_rgb_accurate,
        NativeCore.PALETTE_PAL_COMPOSITE to R.string.pal_pal_composite,
        NativeCore.PALETTE_ULAPLUS to R.string.pal_ulaplus,
        NativeCore.PALETTE_MONO_WHITE to R.string.pal_mono_white,
        NativeCore.PALETTE_MONO_GREEN to R.string.pal_mono_green,
        NativeCore.PALETTE_MONO_AMBER to R.string.pal_mono_amber,
    )

    val aspectOptions = listOf(
        null to R.string.use_global_setting,
        0 to R.string.vid_aspect_orig,
        1 to R.string.vid_aspect_int,
        2 to R.string.vid_aspect_full,
    )

    val ayStereoOptions = listOf(
        null to R.string.use_global_setting,
        NativeCore.AY_STEREO_ABC to R.string.ay_stereo_abc,
        NativeCore.AY_STEREO_ACB to R.string.ay_stereo_acb,
        NativeCore.AY_STEREO_MONO to R.string.ay_stereo_mono,
    )

    @Composable
    fun turboLabelFor(mhz: Int): String =
        if (mhz <= 0) stringResource(R.string.cpu_turbo_native) else "$mhz MHz"

    fun turboDescFor(mhz: Int): Int = when (mhz) {
        7 -> R.string.cpu_turbo_7_desc
        14 -> R.string.cpu_turbo_14_desc
        28 -> R.string.cpu_turbo_28_desc
        56 -> R.string.cpu_turbo_56_desc
        else -> R.string.cpu_turbo_native_desc
    }

    @Composable
    fun boolTriStateLabel(ov: Boolean?, globalVal: Boolean): String = when (ov) {
        true -> stringResource(R.string.enabled)
        false -> stringResource(R.string.disabled)
        null -> stringResource(
            R.string.use_global_with_value_fmt,
            if (globalVal) stringResource(R.string.enabled) else stringResource(R.string.disabled),
        )
    }

    @Composable
    fun summaryForOption(
        overrideVal: Int?,
        globalVal: Int,
        options: List<Pair<Int?, Int>>,
        fallbackRes: Int,
    ): String {
        val globalRes = options.firstOrNull { it.first == globalVal }?.second ?: fallbackRes
        return overrideVal?.let { value ->
            stringResource(options.firstOrNull { it.first == value }?.second ?: globalRes)
        } ?: stringResource(R.string.use_global_with_value_fmt, stringResource(globalRes))
    }

    @Composable
    fun jitSummary(overrideVal: Int?, globalVal: Int): String {
        val globalRes = jitOptions.firstOrNull { it.first == globalVal }?.second ?: R.string.compiler_profile_auto
        val globalLabel = stringResource(globalRes)
        return overrideVal?.let { mode ->
            val entry = jitOptions.firstOrNull { it.first == mode }
            if (entry != null) {
                val t = stringResource(entry.second)
                val d = entry.third?.let { stringResource(it) }
                if (d != null) "$t - $d" else t
            } else {
                globalLabel
            }
        } ?: stringResource(R.string.use_global_with_value_fmt, globalLabel)
    }

    @Composable
    fun turboSummary(overrideVal: Int?, globalVal: Int): String =
        overrideVal?.let { mhz ->
            "${turboLabelFor(mhz)} - ${stringResource(turboDescFor(mhz))}"
        } ?: stringResource(R.string.use_global_with_value_fmt, turboLabelFor(globalVal))

    @Composable
    fun filterSummary(overrideVal: Int?, globalVal: Int): String {
        val globalRes = filterOptions.firstOrNull { it.first == globalVal }?.second ?: R.string.filter_crt_scanlines
        return overrideVal?.let { fid ->
            stringResource(filterOptions.firstOrNull { it.first == fid }?.second ?: globalRes)
        } ?: stringResource(R.string.use_global_with_value_fmt, stringResource(globalRes))
    }
}
