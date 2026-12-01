package com.stormspectrum.emulator.ui.emulator.overlay

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication

data class SpectrumButtonStyle(
    val key: String,
    @StringRes val labelRes: Int,
    val dpadBgTop: Color,
    val dpadBgBottom: Color,
    val dpadBorder: Color,
    val fire1Top: Color,
    val fire1Bottom: Color,
    val fire2Top: Color,
    val fire2Bottom: Color,
    val auxTop: Color,
    val auxBottom: Color,
    val pillBg: Color,
    val labelColor: Color,
    val glow: Color,
) {
    fun localizedLabel(@Suppress("UNUSED_PARAMETER") context: Context): String =
        StormSpectrumApplication.appString(labelRes)

    @Composable
    fun localizedLabel(): String = stringResource(labelRes)
}

object ButtonThemeManager {
    val STYLES: List<SpectrumButtonStyle> = listOf(
        SpectrumButtonStyle(
            key = "storm_neon",
            labelRes = R.string.btn_style_storm_neon,
            dpadBgTop = Color(0xFF151E2E), dpadBgBottom = Color(0xFF090D16), dpadBorder = Color(0xFF00E5FF),
            fire1Top = Color(0xFF00E5FF), fire1Bottom = Color(0xFF0284C7),
            fire2Top = Color(0xFFA855F7), fire2Bottom = Color(0xFF6B21A8),
            auxTop = Color(0xFF1E293B), auxBottom = Color(0xFF0F172A),
            pillBg = Color(0xFF111827), labelColor = Color.White, glow = Color(0xFF00E5FF),
        ),
        SpectrumButtonStyle(
            key = "sinclair_rainbow",
            labelRes = R.string.btn_style_sinclair_rainbow,
            dpadBgTop = Color(0xFF23262E), dpadBgBottom = Color(0xFF101216), dpadBorder = Color(0xFFEF4444),
            fire1Top = Color(0xFFEF4444), fire1Bottom = Color(0xFF991B1B),
            fire2Top = Color(0xFF0EA5E9), fire2Bottom = Color(0xFF0369A1),
            auxTop = Color(0xFF374151), auxBottom = Color(0xFF1F2937),
            pillBg = Color(0xFF181B22), labelColor = Color(0xFFF8FAFC), glow = Color(0xFFEF4444),
        ),
        SpectrumButtonStyle(
            key = "spectrum_next",
            labelRes = R.string.btn_style_spectrum_next,
            dpadBgTop = Color(0xFF181C26), dpadBgBottom = Color(0xFF090B10), dpadBorder = Color(0xFF22D3EE),
            fire1Top = Color(0xFF22D3EE), fire1Bottom = Color(0xFF0E7490),
            fire2Top = Color(0xFFEC4899), fire2Bottom = Color(0xFF9D174D),
            auxTop = Color(0xFF1E293B), auxBottom = Color(0xFF0F172A),
            pillBg = Color(0xFF111827), labelColor = Color.White, glow = Color(0xFF22D3EE),
        ),
        SpectrumButtonStyle(
            key = "pentagon_soviet",
            labelRes = R.string.btn_style_pentagon_soviet,
            dpadBgTop = Color(0xFFD6CEBC), dpadBgBottom = Color(0xFF9E9480), dpadBorder = Color(0xFF6E6759),
            fire1Top = Color(0xFFDC2626), fire1Bottom = Color(0xFF7F1D1D),
            fire2Top = Color(0xFF22C55E), fire2Bottom = Color(0xFF14532D),
            auxTop = Color(0xFF78716C), auxBottom = Color(0xFF44403C),
            pillBg = Color(0xFF44403C), labelColor = Color(0xFFFAFAF9), glow = Color(0xFFEF4444),
        ),
        SpectrumButtonStyle(
            key = "matte_dark",
            labelRes = R.string.btn_style_matte_dark,
            dpadBgTop = Color(0xFF27272A), dpadBgBottom = Color(0xFF18181B), dpadBorder = Color(0xFF52525B),
            fire1Top = Color(0xFF3F3F46), fire1Bottom = Color(0xFF18181B),
            fire2Top = Color(0xFF3F3F46), fire2Bottom = Color(0xFF18181B),
            auxTop = Color(0xFF27272A), auxBottom = Color(0xFF18181B),
            pillBg = Color(0xFF18181B), labelColor = Color(0xFFF4F4F5), glow = Color(0xFF71717A),
        ),
        SpectrumButtonStyle(
            key = "crystal_glass",
            labelRes = R.string.btn_style_crystal_glass,
            dpadBgTop = Color(0x99334155), dpadBgBottom = Color(0x660F172A), dpadBorder = Color(0xCCBAE6FD),
            fire1Top = Color(0xAA7DD3FC), fire1Bottom = Color(0x880284C7),
            fire2Top = Color(0xAA7DD3FC), fire2Bottom = Color(0x880284C7),
            auxTop = Color(0x99475569), auxBottom = Color(0x661E293B),
            pillBg = Color(0x881E293B), labelColor = Color(0xFFE0F2FE), glow = Color(0xFF7DD3FC),
        ),
        SpectrumButtonStyle(
            key = "cyberpunk",
            labelRes = R.string.btn_style_cyberpunk,
            dpadBgTop = Color(0xFF2E1065), dpadBgBottom = Color(0xFF090612), dpadBorder = Color(0xFFFF007F),
            fire1Top = Color(0xFFFF007F), fire1Bottom = Color(0xFF881337),
            fire2Top = Color(0xFF22D3EE), fire2Bottom = Color(0xFF0E7490),
            auxTop = Color(0xFF1E1B4B), auxBottom = Color(0xFF0F172A),
            pillBg = Color(0xFF1E1638), labelColor = Color(0xFFFDF2F8), glow = Color(0xFFFF007F),
        ),
        SpectrumButtonStyle(
            key = "matrix",
            labelRes = R.string.btn_style_matrix,
            dpadBgTop = Color(0xFF064E3B), dpadBgBottom = Color(0xFF022C22), dpadBorder = Color(0xFF00FF66),
            fire1Top = Color(0xFF10B981), fire1Bottom = Color(0xFF064E3B),
            fire2Top = Color(0xFF34D399), fire2Bottom = Color(0xFF047857),
            auxTop = Color(0xFF065F46), auxBottom = Color(0xFF022C22),
            pillBg = Color(0xFF022C22), labelColor = Color(0xFFE6FFF0), glow = Color(0xFF00FF66),
        ),
        SpectrumButtonStyle(
            key = "solar",
            labelRes = R.string.btn_style_solar_amber,
            dpadBgTop = Color(0xFF451A03), dpadBgBottom = Color(0xFF1C0A00), dpadBorder = Color(0xFFF59E0B),
            fire1Top = Color(0xFFFBBF24), fire1Bottom = Color(0xFFB45309),
            fire2Top = Color(0xFFFB923C), fire2Bottom = Color(0xFFC2410C),
            auxTop = Color(0xFF78350F), auxBottom = Color(0xFF451A03),
            pillBg = Color(0xFF451A03), labelColor = Color(0xFFFFFBEB), glow = Color(0xFFF59E0B),
        ),
        SpectrumButtonStyle(
            key = "aurora_glass",
            labelRes = R.string.btn_style_aurora_glass,
            dpadBgTop = Color(0xAA0F172A), dpadBgBottom = Color(0x881E1B4B), dpadBorder = Color(0xFF2DD4BF),
            fire1Top = Color(0xCC2DD4BF), fire1Bottom = Color(0xAA0D9488),
            fire2Top = Color(0xCCA855F7), fire2Bottom = Color(0xAA6D28D9),
            auxTop = Color(0xAA1E293B), auxBottom = Color(0x880F172A),
            pillBg = Color(0x991E1B4B), labelColor = Color.White, glow = Color(0xFF2DD4BF),
        ),
    )

    fun resolve(key: String?): SpectrumButtonStyle =
        STYLES.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: STYLES.first()
}
