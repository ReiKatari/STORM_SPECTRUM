package com.stormspectrum.emulator.ui.emulator.overlay

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import com.stormspectrum.emulator.model.SpectrumSystem
import ru.stormgames.spectrum.NativeCore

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
    val jumpTop: Color = fire1Top,
    val jumpBottom: Color = fire1Bottom,
    val turboTop: Color = fire2Top,
    val turboBottom: Color = fire2Bottom,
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
            jumpTop = Color(0xFF22C55E), jumpBottom = Color(0xFF15803D),
            turboTop = Color(0xFFF59E0B), turboBottom = Color(0xFFB45309),
        ),
        SpectrumButtonStyle(
            key = "sinclair_rainbow",
            labelRes = R.string.btn_style_sinclair_rainbow,
            dpadBgTop = Color(0xFF23262E), dpadBgBottom = Color(0xFF101216), dpadBorder = Color(0xFFEF4444),
            fire1Top = Color(0xFFEF4444), fire1Bottom = Color(0xFF991B1B),
            fire2Top = Color(0xFF0EA5E9), fire2Bottom = Color(0xFF0369A1),
            auxTop = Color(0xFF374151), auxBottom = Color(0xFF1F2937),
            pillBg = Color(0xFF181B22), labelColor = Color(0xFFF8FAFC), glow = Color(0xFFEF4444),
            jumpTop = Color(0xFF22C55E), jumpBottom = Color(0xFF15803D),
            turboTop = Color(0xFFFACC15), turboBottom = Color(0xFFCA8A04),
        ),
        SpectrumButtonStyle(
            key = "spectrum_next",
            labelRes = R.string.btn_style_spectrum_next,
            dpadBgTop = Color(0xFF181C26), dpadBgBottom = Color(0xFF090B10), dpadBorder = Color(0xFF22D3EE),
            fire1Top = Color(0xFF22D3EE), fire1Bottom = Color(0xFF0E7490),
            fire2Top = Color(0xFFEC4899), fire2Bottom = Color(0xFF9D174D),
            auxTop = Color(0xFF1E293B), auxBottom = Color(0xFF0F172A),
            pillBg = Color(0xFF111827), labelColor = Color.White, glow = Color(0xFF22D3EE),
            jumpTop = Color(0xFF4ADE80), jumpBottom = Color(0xFF16A34A),
            turboTop = Color(0xFFFBBF24), turboBottom = Color(0xFFD97706),
        ),
        SpectrumButtonStyle(
            key = "pentagon_soviet",
            labelRes = R.string.btn_style_pentagon_soviet,
            dpadBgTop = Color(0xFFD6CEBC), dpadBgBottom = Color(0xFF9E9480), dpadBorder = Color(0xFF6E6759),
            fire1Top = Color(0xFFDC2626), fire1Bottom = Color(0xFF7F1D1D),
            fire2Top = Color(0xFF22C55E), fire2Bottom = Color(0xFF14532D),
            auxTop = Color(0xFF78716C), auxBottom = Color(0xFF44403C),
            pillBg = Color(0xFF44403C), labelColor = Color(0xFFFAFAF9), glow = Color(0xFFEF4444),
            jumpTop = Color(0xFF2563EB), jumpBottom = Color(0xFF1E3A8A),
            turboTop = Color(0xFFD97706), turboBottom = Color(0xFF78350F),
        ),
        SpectrumButtonStyle(
            key = "spectrum_48k_rubber",
            labelRes = R.string.btn_style_spectrum_48k_rubber,
            dpadBgTop = Color(0xFF3E4452), dpadBgBottom = Color(0xFF1E222B), dpadBorder = Color(0xFF94A3B8),
            fire1Top = Color(0xFFCBD5E1), fire1Bottom = Color(0xFF64748B),
            fire2Top = Color(0xFFDC2626), fire2Bottom = Color(0xFF7F1D1D),
            auxTop = Color(0xFF475569), auxBottom = Color(0xFF1E293B),
            pillBg = Color(0xFF272B36), labelColor = Color(0xFFF8FAFC), glow = Color(0xFF38BDF8),
            jumpTop = Color(0xFF16A34A), jumpBottom = Color(0xFF14532D),
            turboTop = Color(0xFFEAB308), turboBottom = Color(0xFF854D0E),
        ),
        SpectrumButtonStyle(
            key = "spectrum_128_toast",
            labelRes = R.string.btn_style_spectrum_128_toast,
            dpadBgTop = Color(0xFF2D313B), dpadBgBottom = Color(0xFF12141A), dpadBorder = Color(0xFFEF4444),
            fire1Top = Color(0xFFEF4444), fire1Bottom = Color(0xFF7F1D1D),
            fire2Top = Color(0xFF64748B), fire2Bottom = Color(0xFF334155),
            auxTop = Color(0xFF334155), auxBottom = Color(0xFF1E293B),
            pillBg = Color(0xFF1C1F26), labelColor = Color(0xFFF8FAFC), glow = Color(0xFFF87171),
            jumpTop = Color(0xFF22D3EE), jumpBottom = Color(0xFF0E7490),
            turboTop = Color(0xFFF59E0B), turboBottom = Color(0xFFB45309),
        ),
        SpectrumButtonStyle(
            key = "scorpion_steel",
            labelRes = R.string.btn_style_scorpion_steel,
            dpadBgTop = Color(0xFF475569), dpadBgBottom = Color(0xFF1E293B), dpadBorder = Color(0xFFE2E8F0),
            fire1Top = Color(0xFFF59E0B), fire1Bottom = Color(0xFF92400E),
            fire2Top = Color(0xFF94A3B8), fire2Bottom = Color(0xFF475569),
            auxTop = Color(0xFF334155), auxBottom = Color(0xFF0F172A),
            pillBg = Color(0xFF1E293B), labelColor = Color(0xFFF8FAFC), glow = Color(0xFFFBBF24),
            jumpTop = Color(0xFF38BDF8), jumpBottom = Color(0xFF0369A1),
            turboTop = Color(0xFFEF4444), turboBottom = Color(0xFF991B1B),
        ),
        SpectrumButtonStyle(
            key = "ql_microdrive",
            labelRes = R.string.btn_style_ql_microdrive,
            dpadBgTop = Color(0xFF262626), dpadBgBottom = Color(0xFF0A0A0A), dpadBorder = Color(0xFFDC2626),
            fire1Top = Color(0xFF525252), fire1Bottom = Color(0xFF262626),
            fire2Top = Color(0xFFDC2626), fire2Bottom = Color(0xFF7F1D1D),
            auxTop = Color(0xFF404040), auxBottom = Color(0xFF171717),
            pillBg = Color(0xFF171717), labelColor = Color(0xFFFAFAFA), glow = Color(0xFFEF4444),
            jumpTop = Color(0xFF3B82F6), jumpBottom = Color(0xFF1D4ED8),
            turboTop = Color(0xFFF59E0B), turboBottom = Color(0xFFB45309),
        ),
        SpectrumButtonStyle(
            key = "sam_coupe_magenta",
            labelRes = R.string.btn_style_sam_coupe_magenta,
            dpadBgTop = Color(0xFF3B1D4A), dpadBgBottom = Color(0xFF1B0B24), dpadBorder = Color(0xFFF43F5E),
            fire1Top = Color(0xFFEC4899), fire1Bottom = Color(0xFF9D174D),
            fire2Top = Color(0xFF3B82F6), fire2Bottom = Color(0xFF1E40AF),
            auxTop = Color(0xFF4C1D95), auxBottom = Color(0xFF2E1065),
            pillBg = Color(0xFF2A1238), labelColor = Color(0xFFFDF2F8), glow = Color(0xFFF472B6),
            jumpTop = Color(0xFF22C55E), jumpBottom = Color(0xFF15803D),
            turboTop = Color(0xFFFACC15), turboBottom = Color(0xFFCA8A04),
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
            jumpTop = Color(0xFFFACC15), jumpBottom = Color(0xFFCA8A04),
            turboTop = Color(0xFFA855F7), turboBottom = Color(0xFF6B21A8),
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
        SpectrumButtonStyle(
            key = "sakura",
            labelRes = R.string.btn_style_sakura,
            dpadBgTop = Color(0xFFFBCFE8), dpadBgBottom = Color(0xFFEC4899), dpadBorder = Color(0xFFBE123C),
            fire1Top = Color(0xFFFB7185), fire1Bottom = Color(0xFFBE123C),
            fire2Top = Color(0xFFF472B6), fire2Bottom = Color(0xFF9D174D),
            auxTop = Color(0xFFF9A8D4), auxBottom = Color(0xFFDB2777),
            pillBg = Color(0xFF881337), labelColor = Color.White, glow = Color(0xFFF472B6),
        ),
        SpectrumButtonStyle(
            key = "zx81_membrane",
            labelRes = R.string.btn_style_zx81_membrane,
            dpadBgTop = Color(0xFF1F2229), dpadBgBottom = Color(0xFF0A0B0E), dpadBorder = Color(0xFFE5E7EB),
            fire1Top = Color(0xFFF3F4F6), fire1Bottom = Color(0xFFD1D5DB),
            fire2Top = Color(0xFFDC2626), fire2Bottom = Color(0xFF991B1B),
            auxTop = Color(0xFF27272A), auxBottom = Color(0xFF09090B),
            pillBg = Color(0xFF111216), labelColor = Color(0xFFF8FAFC), glow = Color(0xFFE5E7EB),
            jumpTop = Color(0xFF9CA3AF), jumpBottom = Color(0xFF4B5563),
            turboTop = Color(0xFFEF4444), turboBottom = Color(0xFF991B1B),
        ),
        SpectrumButtonStyle(
            key = "jupiter_ace_forth",
            labelRes = R.string.btn_style_jupiter_ace_forth,
            dpadBgTop = Color(0xFFF5F3EC), dpadBgBottom = Color(0xFFD6D1C4), dpadBorder = Color(0xFF18181B),
            fire1Top = Color(0xFF27272A), fire1Bottom = Color(0xFF09090B),
            fire2Top = Color(0xFF0F766E), fire2Bottom = Color(0xFF134E4A),
            auxTop = Color(0xFFE7E2D5), auxBottom = Color(0xFFC9C2B2),
            pillBg = Color(0xFF18181B), labelColor = Color(0xFFFAFAFA), glow = Color(0xFF14B8A6),
            jumpTop = Color(0xFF0284C7), jumpBottom = Color(0xFF0C4A6E),
            turboTop = Color(0xFFD97706), turboBottom = Color(0xFF78350F),
        ),
        SpectrumButtonStyle(
            key = "timex_ts2068",
            labelRes = R.string.btn_style_timex_ts2068,
            dpadBgTop = Color(0xFF94A3B8), dpadBgBottom = Color(0xFF475569), dpadBorder = Color(0xFF38BDF8),
            fire1Top = Color(0xFF2563EB), fire1Bottom = Color(0xFF1E3A8A),
            fire2Top = Color(0xFFDC2626), fire2Bottom = Color(0xFF7F1D1D),
            auxTop = Color(0xFF64748B), auxBottom = Color(0xFF334155),
            pillBg = Color(0xFF1E293B), labelColor = Color(0xFFF8FAFC), glow = Color(0xFF38BDF8),
            jumpTop = Color(0xFF10B981), jumpBottom = Color(0xFF065F46),
            turboTop = Color(0xFFF59E0B), turboBottom = Color(0xFF92400E),
        ),
    )

    fun resolve(key: String?): SpectrumButtonStyle {
        val norm = when (key?.lowercase()) {
            "sinclair_black" -> "zx81_membrane"
            "next_cyan" -> "spectrum_next"
            "sam_violet" -> "sam_coupe_magenta"
            "soviet_ivory" -> "jupiter_ace_forth"
            else -> key
        }
        return STYLES.firstOrNull { it.key.equals(norm, ignoreCase = true) } ?: STYLES.first()
    }

    fun resolveForPlatform(system: SpectrumSystem, submodel: Int, profileStyleKey: String?): SpectrumButtonStyle {
        if (!profileStyleKey.isNullOrBlank() && profileStyleKey != "sinclair_rainbow") {
            return resolve(profileStyleKey)
        }
        val key = when (system) {
            SpectrumSystem.ZX_SPECTRUM_NEXT -> "spectrum_next"
            SpectrumSystem.ZX80, SpectrumSystem.ZX81 -> "zx81_membrane"
            SpectrumSystem.SINCLAIR_QL -> "ql_microdrive"
            SpectrumSystem.SAM_COUPE -> "sam_coupe_magenta"
            SpectrumSystem.JUPITER_ACE -> "jupiter_ace_forth"
            SpectrumSystem.ZX_SPECTRUM -> when (submodel) {
                NativeCore.MODEL_SPEC_TC2048,
                NativeCore.MODEL_SPEC_TC2068,
                NativeCore.MODEL_SPEC_TS2068 -> "timex_ts2068"
                NativeCore.MODEL_PENTAGON_128,
                NativeCore.MODEL_PENTAGON_512,
                NativeCore.MODEL_PENTAGON_1024 -> "pentagon_soviet"
                NativeCore.MODEL_SCORPION_ZS256,
                NativeCore.MODEL_SCORPION_TURBO,
                NativeCore.MODEL_ATM_TURBO_1,
                NativeCore.MODEL_ATM_TURBO_2,
                NativeCore.MODEL_ATM_TURBO_2PLUS -> "scorpion_steel"
                NativeCore.MODEL_SPEC_128K,
                NativeCore.MODEL_SPEC_PLUS2,
                NativeCore.MODEL_SPEC_PLUS2A,
                NativeCore.MODEL_SPEC_PLUS3,
                NativeCore.MODEL_SPEC_PLUS3E -> "sinclair_rainbow"
                else -> "spectrum_48k_rubber"
            }
        }
        return resolve(key)
    }
}
