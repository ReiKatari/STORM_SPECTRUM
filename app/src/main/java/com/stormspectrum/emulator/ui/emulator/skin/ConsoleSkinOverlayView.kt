package com.stormspectrum.emulator.ui.emulator.skin

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import com.stormspectrum.emulator.model.ScreenRectConfig
import com.stormspectrum.emulator.model.SpectrumSystem

enum class SpectrumSkinId(
    val key: String,
    val system: SpectrumSystem?,
    @StringRes val labelRes: Int,
) {
    NONE("none", null, R.string.skin_none),

    // ZX Spectrum (10 skins)
    ZX_48K_RUBBER("zx_48k_rubber", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_48k_rubber),
    ZX_48K_PLUS_BLACK("zx_48k_plus", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_48k_plus),
    ZX_128K_TOASTRACK("zx_128k_toastrack", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_128k_toastrack),
    ZX_PLUS2_GREY("zx_plus2_grey", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_plus2_grey),
    ZX_PLUS3_DARK("zx_plus3_dark", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_plus3_dark),
    ZX_TIMEX_SILVER("zx_timex_silver", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_timex_silver),
    ZX_SMOKE_CLEAR("zx_smoke_clear", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_smoke_clear),
    ZX_GOLD_BOX("zx_gold_box", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_gold_box),
    ZX_CYBERPUNK("zx_cyberpunk", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_cyberpunk),
    ZX_STORM_AURORA("zx_storm_aurora", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_storm_aurora),

    // ZX Spectrum Next (4 skins)
    NEXT_ISSUE4_BLACK("next_issue4_black", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_issue4_black),
    NEXT_ISSUE2_CYAN("next_issue2_cyan", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_issue2_cyan),
    NEXT_NEON("next_neon", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_neon),
    NEXT_OBSIDIAN("next_obsidian", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_obsidian),

    // Pentagon 128 (3 skins)
    PENTAGON_CLASSIC("pentagon_classic", SpectrumSystem.PENTAGON, R.string.skin_pentagon_classic),
    PENTAGON_SOVIET_BEIGE("pentagon_soviet_beige", SpectrumSystem.PENTAGON, R.string.skin_pentagon_soviet_beige),
    PENTAGON_1024_OBSIDIAN("pentagon_1024_obsidian", SpectrumSystem.PENTAGON, R.string.skin_pentagon_1024_obsidian),

    // Scorpion ZS-256 (3 skins)
    SCORPION_ZS256("scorpion_zs256", SpectrumSystem.SCORPION, R.string.skin_scorpion_zs256),
    SCORPION_TURBO_PLUS("scorpion_turbo_plus", SpectrumSystem.SCORPION, R.string.skin_scorpion_turbo_plus),
    SCORPION_NEON("scorpion_neon", SpectrumSystem.SCORPION, R.string.skin_scorpion_neon),

    // ATM Turbo (3 skins)
    ATM_TURBO_1("atm_turbo_1", SpectrumSystem.ATM_TURBO, R.string.skin_atm_turbo_1),
    ATM_TURBO_2PLUS("atm_turbo_2plus", SpectrumSystem.ATM_TURBO, R.string.skin_atm_turbo_2plus),
    ATM_CYBERPUNK("atm_cyberpunk", SpectrumSystem.ATM_TURBO, R.string.skin_atm_cyberpunk),

    // Sinclair ZX80 (2 skins)
    ZX80_WHITE_WEDGE("zx80_wedge", SpectrumSystem.ZX80, R.string.skin_zx80_wedge),
    ZX80_CLEAR_ICE("zx80_clear_ice", SpectrumSystem.ZX80, R.string.skin_zx80_clear_ice),

    // Sinclair ZX81 (2 skins)
    ZX81_BLACK("zx81_black", SpectrumSystem.ZX81, R.string.skin_zx81_black),
    ZX81_TS1500_SILVER("zx81_ts1500_silver", SpectrumSystem.ZX81, R.string.skin_zx81_ts1500_silver),

    // Sinclair QL (2 skins)
    QL_CORPORATE("ql_corporate", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_corporate),
    QL_OBSIDIAN_PRO("ql_obsidian_pro", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_obsidian_pro),

    // MGT SAM Coupe (2 skins)
    SAM_CHARCOAL("sam_charcoal", SpectrumSystem.SAM_COUPE, R.string.skin_sam_charcoal),
    SAM_NEON("sam_neon", SpectrumSystem.SAM_COUPE, R.string.skin_sam_neon),

    // Jupiter Ace (2 skins)
    ACE_IVORY("ace_ivory", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_ivory),
    ACE_GOLD_EDITION("ace_gold_edition", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_gold_edition);

    fun localizedLabel(@Suppress("UNUSED_PARAMETER") context: Context): String =
        StormSpectrumApplication.appString(labelRes)

    @Composable
    fun localizedLabel(): String = stringResource(labelRes)

    companion object {
        fun forSystem(system: SpectrumSystem): List<SpectrumSkinId> =
            entries.filter { it.system == system } + listOf(NONE)

        fun fromKey(key: String?, system: SpectrumSystem): SpectrumSkinId {
            val found = entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
            if (found == NONE) return NONE
            if (found != null && found.system == system) return found
            return entries.firstOrNull { it.system == system } ?: ZX_48K_RUBBER
        }
    }
}

private enum class HardwareShellForm {
    SINCLAIR_RAINBOW,
    TOASTRACK_128,
    CASSETTE_PLUS2,
    FDD_PLUS3,
    NEXT_PRISM,
    SOVIET_INDUSTRIAL,
    ZX_MEMBRANE_WEDGE,
    QL_MICRODRIVE,
    SAM_COUPE,
    JUPITER_ACE,
    AURORA_NEON,
}

private data class SkinColors(
    val bodyTop: Color,
    val bodyBottom: Color,
    val bezelOuter: Color,
    val bezelInner: Color,
    val accent: Color,
    val secondaryTrim: Color,
    val brandText: Color,
    val powerLed: Color,
    val form: HardwareShellForm,
    val translucent: Boolean = false,
    val metallic: Boolean = false,
    val rainbowStripe: Boolean = false,
    val title: String,
    val subtitle: String,
    val isDark: Boolean = true,
)

private fun resolvePalette(id: SpectrumSkinId): SkinColors = when (id) {
    // ZX Spectrum
    SpectrumSkinId.ZX_48K_RUBBER -> SkinColors(Color(0xFF1D2026), Color(0xFF0E1014), Color(0xFF6B7280), Color(0xFF16181F), Color(0xFFE5E7EB), Color(0xFFEF4444), Color(0xFFF3F4F6), Color(0xFFFF2442), HardwareShellForm.SINCLAIR_RAINBOW, false, false, true, "sinclair ZX Spectrum", "48K RUBBER KEY", true)
    SpectrumSkinId.ZX_48K_PLUS_BLACK -> SkinColors(Color(0xFF252830), Color(0xFF111318), Color(0xFF4B5563), Color(0xFF13151B), Color(0xFFD1D5DB), Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFFFF2442), HardwareShellForm.SINCLAIR_RAINBOW, false, false, true, "sinclair ZX Spectrum+", "48K PLUS", true)
    SpectrumSkinId.ZX_128K_TOASTRACK -> SkinColors(Color(0xFF1B1D24), Color(0xFF0B0C10), Color(0xFF3F4452), Color(0xFF12141A), Color(0xFFEF4444), Color(0xFF9CA3AF), Color(0xFFF8FAFC), Color(0xFFFF2442), HardwareShellForm.TOASTRACK_128, false, true, true, "sinclair ZX Spectrum 128", "TOASTRACK HEATSINK", true)
    SpectrumSkinId.ZX_PLUS2_GREY -> SkinColors(Color(0xFFB5B8BE), Color(0xFF81858E), Color(0xFF4B505B), Color(0xFF1F232B), Color(0xFFEF4444), Color(0xFF374151), Color(0xFFF9FAFB), Color(0xFF22C55E), HardwareShellForm.CASSETTE_PLUS2, false, false, true, "sinclair ZX Spectrum +2", "DATACORDER CASSETTE", false)
    SpectrumSkinId.ZX_PLUS3_DARK -> SkinColors(Color(0xFF23252C), Color(0xFF101216), Color(0xFF474C57), Color(0xFF12141A), Color(0xFF22C55E), Color(0xFF6B7280), Color(0xFFF3F4F6), Color(0xFF22C55E), HardwareShellForm.FDD_PLUS3, false, false, true, "sinclair ZX Spectrum +3", "3\" DISK DRIVE", true)
    SpectrumSkinId.ZX_TIMEX_SILVER -> SkinColors(Color(0xFFDDE2EA), Color(0xFF9EA7B6), Color(0xFF64748B), Color(0xFF1C2331), Color(0xFF0EA5E9), Color(0xFF334155), Color(0xFFF8FAFC), Color(0xFF0EA5E9), HardwareShellForm.SINCLAIR_RAINBOW, false, true, false, "TIMEX TC2048", "PORTUGAL SILVER", false)
    SpectrumSkinId.ZX_SMOKE_CLEAR -> SkinColors(Color(0xFF3B4354), Color(0xFF181D27), Color(0xFF64748B), Color(0xFF0D111A), Color(0xFF38BDF8), Color(0xFF94A3B8), Color(0xFFE2E8F0), Color(0xFF38BDF8), HardwareShellForm.SINCLAIR_RAINBOW, true, false, true, "ZX SPECTRUM CLEAR", "TRANSLUCENT PCB", true)
    SpectrumSkinId.ZX_GOLD_BOX -> SkinColors(Color(0xFFD9AE48), Color(0xFF7D5812), Color(0xFFFEF08A), Color(0xFF1A1408), Color(0xFFFACC15), Color(0xFFB45309), Color(0xFFFEF9C3), Color(0xFFFACC15), HardwareShellForm.SINCLAIR_RAINBOW, false, true, true, "ZX SPECTRUM GOLD", "COLLECTOR EDITION", false)
    SpectrumSkinId.ZX_CYBERPUNK -> SkinColors(Color(0xFF130B24), Color(0xFF070411), Color(0xFFFF007F), Color(0xFF0A0614), Color(0xFF00E5FF), Color(0xFFFF007F), Color(0xFFFDF2F8), Color(0xFFFF007F), HardwareShellForm.AURORA_NEON, false, false, false, "SPECTRUM CYBERPUNK", "NEON Z80", true)
    SpectrumSkinId.ZX_STORM_AURORA -> SkinColors(Color(0xFF0D1426), Color(0xFF040710), Color(0xFF00E5FF), Color(0xFF060A14), Color(0xFFA855F7), Color(0xFF00E5FF), Color(0xFFE0F2FE), Color(0xFF00E5FF), HardwareShellForm.AURORA_NEON, false, false, true, "STORM SPECTRUM", "AURORA OLED", true)

    // ZX Spectrum Next
    SpectrumSkinId.NEXT_ISSUE4_BLACK -> SkinColors(Color(0xFF181B22), Color(0xFF090B0F), Color(0xFF00E5FF), Color(0xFF0E1117), Color(0xFF00E5FF), Color(0xFFEC4899), Color(0xFFE0F2FE), Color(0xFF00E5FF), HardwareShellForm.NEXT_PRISM, false, true, true, "ZX Spectrum Next", "ISSUE 4 - Z80N 28MHz", true)
    SpectrumSkinId.NEXT_ISSUE2_CYAN -> SkinColors(Color(0xFF162238), Color(0xFF0A111F), Color(0xFF22D3EE), Color(0xFF0B1324), Color(0xFF38BDF8), Color(0xFFFACC15), Color(0xFFE0F2FE), Color(0xFF22D3EE), HardwareShellForm.NEXT_PRISM, false, false, true, "ZX Spectrum Next", "ISSUE 2 - CYAN", true)
    SpectrumSkinId.NEXT_NEON -> SkinColors(Color(0xFF140D29), Color(0xFF060412), Color(0xFFA855F7), Color(0xFF090714), Color(0xFF00E5FF), Color(0xFFA855F7), Color(0xFFF3E8FF), Color(0xFF00E5FF), HardwareShellForm.AURORA_NEON, false, false, false, "SPECTRUM NEXT NEON", "Z80N TURBO", true)
    SpectrumSkinId.NEXT_OBSIDIAN -> SkinColors(Color(0xFF14161A), Color(0xFF050608), Color(0xFF4B5563), Color(0xFF090A0D), Color(0xFFE5E7EB), Color(0xFF6B7280), Color(0xFFF9FAFB), Color(0xFF22C55E), HardwareShellForm.NEXT_PRISM, false, true, false, "SPECTRUM NEXT", "OBSIDIAN CNC", true)

    // Pentagon 128
    SpectrumSkinId.PENTAGON_CLASSIC -> SkinColors(Color(0xFF2E323B), Color(0xFF181B22), Color(0xFF64748B), Color(0xFF161920), Color(0xFFEF4444), Color(0xFF94A3B8), Color(0xFFF1F5F9), Color(0xFFFF2442), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "PENTAGON 128K", "BETA DISK TR-DOS", true)
    SpectrumSkinId.PENTAGON_SOVIET_BEIGE -> SkinColors(Color(0xFFD8D0BE), Color(0xFFADA38E), Color(0xFF6E685C), Color(0xFF24211C), Color(0xFF22C55E), Color(0xFF78716C), Color(0xFFF5F5F4), Color(0xFF22C55E), HardwareShellForm.SOVIET_INDUSTRIAL, false, false, false, "PENTAGON 128", "SOVIET BEIGE", false)
    SpectrumSkinId.PENTAGON_1024_OBSIDIAN -> SkinColors(Color(0xFF1A1D24), Color(0xFF090B0E), Color(0xFFDC2626), Color(0xFF0D0F14), Color(0xFFF59E0B), Color(0xFFDC2626), Color(0xFFFEF2F2), Color(0xFFF59E0B), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "PENTAGON 1024SL", "TURBO + FDD", true)

    // Scorpion ZS-256
    SpectrumSkinId.SCORPION_ZS256 -> SkinColors(Color(0xFF242830), Color(0xFF101318), Color(0xFFF59E0B), Color(0xFF12151C), Color(0xFFF59E0B), Color(0xFF94A3B8), Color(0xFFFEF3C7), Color(0xFFF59E0B), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "SCORPION ZS-256", "PROFI EDITION", true)
    SpectrumSkinId.SCORPION_TURBO_PLUS -> SkinColors(Color(0xFF374151), Color(0xFF1F2937), Color(0xFF9CA3AF), Color(0xFF111827), Color(0xFFFB923C), Color(0xFFE5E7EB), Color(0xFFF8FAFC), Color(0xFFFB923C), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "SCORPION TURBO+", "7MHz + GMX", true)
    SpectrumSkinId.SCORPION_NEON -> SkinColors(Color(0xFF111326), Color(0xFF060712), Color(0xFFFB923C), Color(0xFF0A0C18), Color(0xFF00E5FF), Color(0xFFFB923C), Color(0xFFFFEDD5), Color(0xFF00E5FF), HardwareShellForm.AURORA_NEON, false, false, false, "SCORPION NEON", "ZS-256", true)

    // ATM Turbo
    SpectrumSkinId.ATM_TURBO_1 -> SkinColors(Color(0xFF2C3648), Color(0xFF151B26), Color(0xFF60A5FA), Color(0xFF111622), Color(0xFF34D399), Color(0xFF3B82F6), Color(0xFFE0F2FE), Color(0xFF34D399), HardwareShellForm.SOVIET_INDUSTRIAL, false, false, false, "ATM TURBO 1", "MOSCOW 1991", true)
    SpectrumSkinId.ATM_TURBO_2PLUS -> SkinColors(Color(0xFF222831), Color(0xFF0E1217), Color(0xFF10B981), Color(0xFF11151B), Color(0xFF10B981), Color(0xFF6B7280), Color(0xFFECFDF5), Color(0xFF10B981), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "ATM TURBO 2+", "EGA 640x200 + COVOX", true)
    SpectrumSkinId.ATM_CYBERPUNK -> SkinColors(Color(0xFF0A1412), Color(0xFF030807), Color(0xFF00FF66), Color(0xFF070F0D), Color(0xFF00FF66), Color(0xFFFF007F), Color(0xFFDCFCE7), Color(0xFF00FF66), HardwareShellForm.AURORA_NEON, false, false, false, "ATM CYBERPUNK", "Z80 TURBO", true)

    // ZX80
    SpectrumSkinId.ZX80_WHITE_WEDGE -> SkinColors(Color(0xFFF3F4F6), Color(0xFFD1D5DB), Color(0xFF1D4ED8), Color(0xFF1E293B), Color(0xFF2563EB), Color(0xFF94A3B8), Color(0xFFEFF6FF), Color(0xFFEF4444), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, false, false, "SINCLAIR ZX80", "WHITE WEDGE", false)
    SpectrumSkinId.ZX80_CLEAR_ICE -> SkinColors(Color(0xFFC8D7EA), Color(0xFF8CA4C2), Color(0xFF3B82F6), Color(0xFF162033), Color(0xFF60A5FA), Color(0xFF93C5FD), Color(0xFFF0F9FF), Color(0xFF38BDF8), HardwareShellForm.ZX_MEMBRANE_WEDGE, true, false, false, "ZX80 CLEAR ICE", "TRANSLUCENT", false)

    // ZX81
    SpectrumSkinId.ZX81_BLACK -> SkinColors(Color(0xFF1C1E24), Color(0xFF0B0C10), Color(0xFF475569), Color(0xFF111318), Color(0xFFEF4444), Color(0xFFE2E8F0), Color(0xFFF8FAFC), Color(0xFFFF2442), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, false, false, "SINCLAIR ZX81", "MATTE BLACK", true)
    SpectrumSkinId.ZX81_TS1500_SILVER -> SkinColors(Color(0xFFD4D9E2), Color(0xFF949CA9), Color(0xFF334155), Color(0xFF141820), Color(0xFFEF4444), Color(0xFF475569), Color(0xFFF8FAFC), Color(0xFFEF4444), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, true, false, "TIMEX TS1500", "BRUSHED SILVER", false)

    // Sinclair QL
    SpectrumSkinId.QL_CORPORATE -> SkinColors(Color(0xFF191B20), Color(0xFF090A0D), Color(0xFF4B5563), Color(0xFF101216), Color(0xFFE5E7EB), Color(0xFFDC2626), Color(0xFFF9FAFB), Color(0xFF22C55E), HardwareShellForm.QL_MICRODRIVE, false, false, false, "sinclair QL", "68008 MICRODRIVE", true)
    SpectrumSkinId.QL_OBSIDIAN_PRO -> SkinColors(Color(0xFF1A1528), Color(0xFF090710), Color(0xFFA855F7), Color(0xFF0F0B19), Color(0xFFA855F7), Color(0xFF38BDF8), Color(0xFFF3E8FF), Color(0xFFA855F7), HardwareShellForm.QL_MICRODRIVE, false, true, false, "SINCLAIR QL PRO", "4MB OBSIDIAN", true)

    // MGT SAM Coupe
    SpectrumSkinId.SAM_CHARCOAL -> SkinColors(Color(0xFF2A2E37), Color(0xFF14171D), Color(0xFF3B82F6), Color(0xFF14161D), Color(0xFF3B82F6), Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFF22C55E), HardwareShellForm.SAM_COUPE, false, false, true, "SAM COUPE", "MGT 512K", true)
    SpectrumSkinId.SAM_NEON -> SkinColors(Color(0xFF161124), Color(0xFF080510), Color(0xFFEC4899), Color(0xFF0B0814), Color(0xFFEC4899), Color(0xFF00E5FF), Color(0xFFFDF2F8), Color(0xFFEC4899), HardwareShellForm.AURORA_NEON, false, false, true, "SAM COUPE NEON", "6MHz Z80B", true)

    // Jupiter Ace
    SpectrumSkinId.ACE_IVORY -> SkinColors(Color(0xFFE8E2D2), Color(0xFFC2B9A3), Color(0xFF1E2026), Color(0xFF111317), Color(0xFF1E293B), Color(0xFFDC2626), Color(0xFFF8FAFC), Color(0xFFEF4444), HardwareShellForm.JUPITER_ACE, false, false, false, "JUPITER ACE", "FORTH COMPUTER", false)
    SpectrumSkinId.ACE_GOLD_EDITION, SpectrumSkinId.NONE -> SkinColors(Color(0xFFE5C467), Color(0xFF9C7A22), Color(0xFF1C1917), Color(0xFF110F0D), Color(0xFFFEF08A), Color(0xFF78350F), Color(0xFFFEF9C3), Color(0xFF22C55E), HardwareShellForm.JUPITER_ACE, false, true, false, "JUPITER ACE GOLD", "FORTH EDITION", false)
}

fun computeGameViewportRect(
    containerW: Int,
    containerH: Int,
    @Suppress("UNUSED_PARAMETER") system: SpectrumSystem,
    skinId: SpectrumSkinId,
    aspectMode: Int,
    nativeW: Int,
    nativeH: Int,
    customScreen: ScreenRectConfig? = null,
): Rect {
    val rotated = customScreen != null && (customScreen.rotationDeg == 90 || customScreen.rotationDeg == 270)
    val srcW = (if (rotated) nativeH else nativeW).coerceAtLeast(64).toFloat()
    val srcH = (if (rotated) nativeW else nativeH).coerceAtLeast(64).toFloat()
    val srcAspect = srcW / srcH
    val cw = containerW.toFloat().coerceAtLeast(1f)
    val ch = containerH.toFloat().coerceAtLeast(1f)
    val isLandscape = containerW > containerH

    if (customScreen != null && (customScreen.useCustom || customScreen.screenPreset == 4)) {
        val boxW = cw * customScreen.widthFraction.coerceIn(0.20f, 1.0f)
        val boxH = ch * customScreen.heightFraction.coerceIn(0.20f, 1.0f)
        var targetW: Float
        var targetH: Float
        when (customScreen.aspectMode) {
            2, 3 -> {
                targetW = boxW
                targetH = boxH
            }
            1 -> {
                val intScale = minOf((boxW / srcW).toInt(), (boxH / srcH).toInt()).coerceAtLeast(1)
                targetW = srcW * intScale
                targetH = srcH * intScale
            }
            else -> {
                if (boxW / boxH > srcAspect) {
                    targetH = boxH
                    targetW = targetH * srcAspect
                } else {
                    targetW = boxW
                    targetH = targetW / srcAspect
                }
            }
        }
        val cx = cw * customScreen.centerX.coerceIn(0.05f, 0.95f)
        val cy = ch * customScreen.centerY.coerceIn(0.05f, 0.95f)
        val left = (cx - targetW / 2f).coerceIn(0f, (cw - targetW).coerceAtLeast(0f))
        val top = (cy - targetH / 2f).coerceIn(0f, (ch - targetH).coerceAtLeast(0f))
        return Rect(left, top, left + targetW, top + targetH)
    }

    val preset = customScreen?.screenPreset ?: 0
    val effAspect = customScreen?.aspectMode ?: aspectMode

    if (preset == 2 || (skinId == SpectrumSkinId.NONE && effAspect == 2)) {
        return Rect(0f, 0f, cw, ch)
    }

    if (preset == 1 || skinId == SpectrumSkinId.NONE) {
        var targetW: Float
        var targetH: Float
        if (cw / ch > srcAspect) {
            targetH = ch
            targetW = targetH * srcAspect
        } else {
            targetW = cw
            targetH = targetW / srcAspect
        }
        if (effAspect == 1) {
            val intScale = minOf((targetW / srcW).toInt(), (targetH / srcH).toInt()).coerceAtLeast(1)
            targetW = srcW * intScale
            targetH = srcH * intScale
        }
        val left = (cw - targetW) / 2f
        val top = if (isLandscape) (ch - targetH) / 2f else (ch * 0.105f).coerceAtMost((ch - targetH) / 2f)
        return Rect(left, top, left + targetW, top + targetH)
    }

    if (preset == 3) {
        val intScale = minOf((cw / srcW).toInt(), ((if (isLandscape) ch else ch * 0.62f) / srcH).toInt()).coerceAtLeast(1)
        val targetW = srcW * intScale
        val targetH = srcH * intScale
        val left = (cw - targetW) / 2f
        val top = if (isLandscape) (ch - targetH) / 2f else (ch * 0.115f).coerceAtLeast(24f)
        return Rect(left, top, left + targetW, top + targetH)
    }

    val availW = cw * (if (isLandscape) 0.58f else 0.80f)
    val availH = ch * (if (isLandscape) 0.74f else 0.42f)
    var targetW: Float
    var targetH: Float
    if (availW / availH > srcAspect) {
        targetH = availH
        targetW = targetH * srcAspect
    } else {
        targetW = availW
        targetH = targetW / srcAspect
    }
    if (effAspect == 1) {
        val intScale = minOf((targetW / srcW).toInt(), (targetH / srcH).toInt()).coerceAtLeast(1)
        targetW = srcW * intScale
        targetH = srcH * intScale
    }
    val left = (cw - targetW) / 2f
    val top = if (isLandscape) {
        (ch - targetH) / 2f
    } else {
        (ch * 0.115f).coerceAtLeast(28f).coerceAtMost((ch * 0.48f - targetH).coerceAtLeast(20f))
    }
    return Rect(left, top, left + targetW, top + targetH)
}

@Composable
fun ConsoleSkinOverlayView(
    skinId: SpectrumSkinId,
    screenRect: Rect,
    dimmingPercent: Int,
    modifier: Modifier = Modifier,
) {
    if (skinId == SpectrumSkinId.NONE) return
    val palette = remember(skinId) { resolvePalette(skinId) }
    val dimAlpha = 1f - (dimmingPercent.coerceIn(30, 100) / 100f)
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    BoxWithConstraints(modifier = modifier) {
        val wPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
        val hPx = with(density) { maxHeight.toPx() }.toInt().coerceAtLeast(1)

        val cachedBitmap = remember(
            skinId,
            wPx,
            hPx,
            screenRect.left.toInt(),
            screenRect.top.toInt(),
            screenRect.right.toInt(),
            screenRect.bottom.toInt(),
        ) {
            val bmp = ImageBitmap(wPx, hPx, ImageBitmapConfig.Argb8888)
            val canvas = ComposeCanvas(bmp)
            val drawScope = CanvasDrawScope()
            drawScope.draw(
                density = density,
                layoutDirection = layoutDirection,
                canvas = canvas,
                size = Size(wPx.toFloat(), hPx.toFloat()),
            ) {
                drawHardwareShell(palette, screenRect)
            }
            bmp
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawImage(cachedBitmap)
            if (dimAlpha > 0.01f) {
                val hole = Path().apply {
                    addRect(Rect(0f, 0f, size.width, size.height))
                    addRect(screenRect)
                }
                clipPath(hole, clipOp = ClipOp.Intersect) {
                    drawRect(Color.Black.copy(alpha = dimAlpha * 0.72f))
                }
            }
        }
    }
}

private fun DrawScope.drawHardwareShell(
    p: SkinColors,
    sr: Rect,
) {
    val w = size.width
    val h = size.height
    val isLandscape = w > h

    val holePath = Path().apply {
        addRoundRect(RoundRect(sr, CornerRadius(6f, 6f)))
    }

    clipPath(holePath, clipOp = ClipOp.Difference) {
        // 1. 3D Chassis Body Gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(p.bodyTop, p.bodyBottom),
                startY = 0f,
                endY = h,
            ),
        )

        // 2. Brushed Metallic Sheens
        if (p.metallic) {
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.09f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.06f),
                        Color.Black.copy(alpha = 0.14f),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h),
                ),
            )
            var y = 6f
            while (y < h) {
                drawLine(
                    color = Color.White.copy(alpha = 0.025f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f,
                )
                y += 4f
            }
        }

        // 3. Translucent PCB traces & Z80 silicon outline
        if (p.translucent) {
            val traceColor = Color.White.copy(alpha = 0.14f)
            val step = (minOf(w, h) * 0.07f).coerceAtLeast(24f)
            var x = step
            while (x < w) {
                drawLine(traceColor, Offset(x, 0f), Offset(x, h * 0.85f), strokeWidth = 1.1f)
                drawCircle(traceColor, radius = 3.2f, center = Offset(x, h * 0.85f))
                x += step * 1.45f
            }
            val chipSize = minOf(w, h) * 0.11f
            drawRoundRect(
                color = Color(0xFF0A0F18).copy(alpha = 0.45f),
                topLeft = Offset(w * 0.10f, h * 0.72f),
                size = Size(chipSize * 1.5f, chipSize * 0.85f),
                cornerRadius = CornerRadius(4f, 4f),
            )
        }

        // 4. Form-specific 3D hardware details
        when (p.form) {
            HardwareShellForm.TOASTRACK_128 -> {
                // Iconic right-side heatsink cooling fins on ZX Spectrum 128K Toastrack
                val finLeft = sr.right + 12f
                val finW = (w - finLeft - 10f).coerceAtLeast(8f)
                var fy = sr.top + 8f
                while (fy < sr.bottom - 8f && finW > 10f) {
                    drawRoundRect(
                        color = Color(0xFF090A0D),
                        topLeft = Offset(finLeft, fy),
                        size = Size(finW, 5f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                    fy += 11f
                }
            }
            HardwareShellForm.CASSETTE_PLUS2 -> {
                // Integrated Datacorder cassette deck bay below/beside screen
                val deckTop = if (isLandscape) sr.top + 12f else sr.bottom + 26f
                val deckLeft = if (isLandscape) sr.right + 16f else sr.left + 20f
                val deckW = if (isLandscape) (w - sr.right - 28f).coerceAtLeast(36f) else (sr.width - 40f)
                val deckH = if (isLandscape) (sr.height * 0.55f) else 44f
                if (deckW > 30f && deckTop + deckH < h) {
                    drawRoundRect(
                        color = Color(0xFF1C1F26),
                        topLeft = Offset(deckLeft, deckTop),
                        size = Size(deckW, deckH),
                        cornerRadius = CornerRadius(8f, 8f),
                    )
                    drawRoundRect(
                        color = p.bezelOuter,
                        topLeft = Offset(deckLeft, deckTop),
                        size = Size(deckW, deckH),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(width = 1.5f),
                    )
                    val reelR = (minOf(deckW, deckH) * 0.22f).coerceIn(5f, 12f)
                    val cy = deckTop + deckH * 0.5f
                    drawCircle(Color(0xFF9CA3AF), radius = reelR, center = Offset(deckLeft + deckW * 0.34f, cy), style = Stroke(2f))
                    drawCircle(Color(0xFF9CA3AF), radius = reelR, center = Offset(deckLeft + deckW * 0.66f, cy), style = Stroke(2f))
                }
            }
            HardwareShellForm.FDD_PLUS3, HardwareShellForm.SOVIET_INDUSTRIAL -> {
                // 3" / 5.25" FDD drive slot & LEDs
                val slotW = (sr.width * 0.34f).coerceAtLeast(60f)
                val slotX = sr.right - slotW - 8f
                val slotY = (sr.bottom + 24f).coerceAtMost(h - 24f)
                drawRoundRect(
                    color = Color(0xFF0A0C10),
                    topLeft = Offset(slotX, slotY),
                    size = Size(slotW, 10f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                drawCircle(color = p.accent, radius = 3.5f, center = Offset(slotX - 10f, slotY + 5f))
            }
            HardwareShellForm.QL_MICRODRIVE -> {
                // Twin Microdrive slots on Sinclair QL
                val mdW = (sr.width * 0.22f).coerceAtLeast(34f)
                val mdY = (sr.bottom + 22f).coerceAtMost(h - 20f)
                drawRoundRect(Color(0xFF090A0D), Offset(sr.center.x - mdW - 6f, mdY), Size(mdW, 8f), CornerRadius(2f, 2f))
                drawRoundRect(Color(0xFF090A0D), Offset(sr.center.x + 6f, mdY), Size(mdW, 8f), CornerRadius(2f, 2f))
            }
            HardwareShellForm.AURORA_NEON -> {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(p.accent.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(w * 0.5f, sr.center.y),
                        radius = maxOf(w, h) * 0.65f,
                    ),
                )
            }
            else -> Unit
        }

        // 5. Top chassis edge highlight + bottom shadow
        drawLine(
            color = Color.White.copy(alpha = if (p.isDark) 0.16f else 0.45f),
            start = Offset(0f, 1.5f),
            end = Offset(w, 1.5f),
            strokeWidth = 3f,
        )
        drawLine(
            color = Color.Black.copy(alpha = 0.40f),
            start = Offset(0f, h - 2f),
            end = Offset(w, h - 2f),
            strokeWidth = 4f,
        )

        // 6. Outer & Inner CRT/Display Bezel Frame
        val padX = (w * 0.048f).coerceIn(14f, 36f)
        val padTop = (h * 0.028f).coerceIn(10f, 24f)
        val padBot = (h * 0.068f).coerceIn(22f, 50f)
        val bezelRect = Rect(
            left = (sr.left - padX).coerceAtLeast(6f),
            top = (sr.top - padTop).coerceAtLeast(6f),
            right = (sr.right + padX).coerceAtMost(w - 6f),
            bottom = (sr.bottom + padBot).coerceAtMost(h - 6f),
        )
        val bezelRadius = if (p.form == HardwareShellForm.AURORA_NEON) 18f else 14f

        drawRoundRect(
            color = p.bezelOuter,
            topLeft = Offset(bezelRect.left - 2f, bezelRect.top - 2f),
            size = Size(bezelRect.width + 4f, bezelRect.height + 4f),
            cornerRadius = CornerRadius(bezelRadius + 2f, bezelRadius + 2f),
            style = Stroke(width = 2.4f),
        )
        drawRoundRect(
            color = p.bezelInner,
            topLeft = Offset(bezelRect.left, bezelRect.top),
            size = Size(bezelRect.width, bezelRect.height),
            cornerRadius = CornerRadius(bezelRadius, bezelRadius),
        )
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.80f),
            topLeft = Offset(sr.left - 3f, sr.top - 3f),
            size = Size(sr.width + 6f, sr.height + 6f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 4f),
        )

        // 7. Signature Sinclair 4-Color Diagonal Rainbow Stripe (Right corner of bezel)
        if (p.rainbowStripe) {
            val rainbow = if (p.form == HardwareShellForm.NEXT_PRISM) {
                listOf(Color(0xFF00E5FF), Color(0xFFEC4899), Color(0xFFFACC15), Color(0xFF22C55E))
            } else if (p.form == HardwareShellForm.SAM_COUPE) {
                listOf(Color(0xFF3B82F6), Color(0xFFEF4444), Color(0xFFFACC15))
            } else {
                listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF00E5FF))
            }
            val stripeW = (padBot * 0.24f).coerceIn(5f, 11f)
            val baseX = bezelRect.right - 20f - rainbow.size * (stripeW + 2f)
            val yTop = bezelRect.bottom - padBot + 4f
            val yBot = bezelRect.bottom - 4f
            rainbow.forEachIndexed { idx, col ->
                val sx = baseX + idx * (stripeW + 2f)
                val stripe = Path().apply {
                    moveTo(sx + 8f, yTop)
                    lineTo(sx + 8f + stripeW, yTop)
                    lineTo(sx + stripeW, yBot)
                    lineTo(sx, yBot)
                    close()
                }
                drawPath(stripe, col)
            }
        }

        // 8. Power LED indicator
        val ledX = bezelRect.left + (padX * 0.55f).coerceAtLeast(14f)
        val ledY = sr.top + sr.height * 0.22f
        drawCircle(color = p.powerLed.copy(alpha = 0.30f), radius = 8f, center = Offset(ledX, ledY))
        drawCircle(color = p.powerLed, radius = 3.5f, center = Offset(ledX, ledY))

        // 9. Bottom Brand & Submodel Nameplate
        val textSizePx = (padBot * 0.36f).coerceIn(10f, 18f)
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.brandText.toArgb()
                textSize = textSizePx
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.08f
                textAlign = if (p.rainbowStripe) Paint.Align.LEFT else Paint.Align.CENTER
            }
            val ty = bezelRect.bottom - (padBot * 0.38f)
            val tx = if (p.rainbowStripe) bezelRect.left + 16f else bezelRect.center.x
            canvas.nativeCanvas.drawText(p.title, tx, ty, paint)
        }

        // 10. Stereo speaker grille dots on lower corners (in portrait)
        if (!isLandscape && h - bezelRect.bottom > 56f) {
            val spX = w - 26f
            val spY = h - 30f
            for (r in 0..2) {
                for (c in 0..2) {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.45f),
                        radius = 2.0f,
                        center = Offset(spX - c * 7f, spY - r * 7f),
                    )
                }
            }
        }

        // 11. Aurora neon outer glow
        if (p.form == HardwareShellForm.AURORA_NEON) {
            drawRoundRect(
                brush = Brush.linearGradient(listOf(p.accent, p.secondaryTrim, p.accent)),
                topLeft = Offset(bezelRect.left - 1f, bezelRect.top - 1f),
                size = Size(bezelRect.width + 2f, bezelRect.height + 2f),
                cornerRadius = CornerRadius(bezelRadius + 1f, bezelRadius + 1f),
                style = Stroke(width = 2.6f, cap = StrokeCap.Round),
            )
        }
    }
}
