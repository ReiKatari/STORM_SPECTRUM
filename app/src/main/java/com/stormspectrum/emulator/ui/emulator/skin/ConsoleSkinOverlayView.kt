package com.stormspectrum.emulator.ui.emulator.skin

import android.content.Context
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import com.stormspectrum.emulator.data.BezelRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.ScreenRectConfig
import com.stormspectrum.emulator.model.SpectrumSystem

enum class StudioBezelStyle {
    NONE,
    HARDWARE,
    CRT_ARCADE,
    NEON_PILLAR,
}

enum class SpectrumSkinId(
    val key: String,
    val system: SpectrumSystem?,
    @StringRes val labelRes: Int,
    val bezelStyle: StudioBezelStyle = StudioBezelStyle.NONE,
) {
    NONE("none", null, R.string.skin_none),

    // ZX Spectrum (10 3D shells)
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

    // ZX Spectrum Next (4 3D shells)
    NEXT_ISSUE4_BLACK("next_issue4_black", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_issue4_black),
    NEXT_ISSUE2_CYAN("next_issue2_cyan", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_issue2_cyan),
    NEXT_NEON("next_neon", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_neon),
    NEXT_OBSIDIAN("next_obsidian", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_obsidian),

    // Pentagon 128 (3 3D shells mapped under ZX Spectrum)
    PENTAGON_CLASSIC("pentagon_classic", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_classic),
    PENTAGON_SOVIET_BEIGE("pentagon_soviet_beige", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_soviet_beige),
    PENTAGON_1024_OBSIDIAN("pentagon_1024_obsidian", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_1024_obsidian),

    // Scorpion ZS-256 (3 3D shells mapped under ZX Spectrum)
    SCORPION_ZS256("scorpion_zs256", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_zs256),
    SCORPION_TURBO_PLUS("scorpion_turbo_plus", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_turbo_plus),
    SCORPION_NEON("scorpion_neon", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_neon),

    // ATM Turbo (3 3D shells mapped under ZX Spectrum)
    ATM_TURBO_1("atm_turbo_1", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_turbo_1),
    ATM_TURBO_2PLUS("atm_turbo_2plus", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_turbo_2plus),
    ATM_CYBERPUNK("atm_cyberpunk", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_cyberpunk),

    // Sinclair ZX80 (2 3D shells)
    ZX80_WHITE_WEDGE("zx80_wedge", SpectrumSystem.ZX80, R.string.skin_zx80_wedge),
    ZX80_CLEAR_ICE("zx80_clear_ice", SpectrumSystem.ZX80, R.string.skin_zx80_clear_ice),

    // Sinclair ZX81 (2 3D shells)
    ZX81_BLACK("zx81_black", SpectrumSystem.ZX81, R.string.skin_zx81_black),
    ZX81_TS1500_SILVER("zx81_ts1500_silver", SpectrumSystem.ZX81, R.string.skin_zx81_ts1500_silver),

    // Sinclair QL (2 3D shells)
    QL_CORPORATE("ql_corporate", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_corporate),
    QL_OBSIDIAN_PRO("ql_obsidian_pro", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_obsidian_pro),

    // MGT SAM Coupe (2 3D shells)
    SAM_CHARCOAL("sam_charcoal", SpectrumSystem.SAM_COUPE, R.string.skin_sam_charcoal),
    SAM_NEON("sam_neon", SpectrumSystem.SAM_COUPE, R.string.skin_sam_neon),

    // Jupiter Ace (2 3D shells)
    ACE_IVORY("ace_ivory", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_ivory),
    ACE_GOLD_EDITION("ace_gold_edition", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_gold_edition),


    // Expanded 3D Hardware + STORM STYLE Editions (10+ per platform)
    NEXT_NGO_PURPLE("next_ngo_purple", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_ngo_purple),
    NEXT_ISSUE1_WHITE("next_issue1_white", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_issue1_white),
    NEXT_DEVELOPER_AMBER("next_developer_amber", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_developer_amber),
    NEXT_CRYSTAL_TEAL("next_crystal_teal", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_crystal_teal),
    NEXT_STEALTH_CARBON("next_stealth_carbon", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_stealth_carbon),
    NEXT_STORM_STYLE("next_storm_style", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_storm_style),
    PENTAGON_512_SLATE("pentagon_512_slate", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_512_slate),
    PENTAGON_48_EMERALD("pentagon_48_emerald", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_48_emerald),
    PENTAGON_PROFI_COBALT("pentagon_profi_cobalt", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_profi_cobalt),
    PENTAGON_LENINGRAD_GREY("pentagon_leningrad_grey", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_leningrad_grey),
    PENTAGON_AMBER_CRT("pentagon_amber_crt", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_amber_crt),
    PENTAGON_TRANSLUCENT_ICE("pentagon_translucent_ice", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_translucent_ice),
    PENTAGON_STORM_STYLE("pentagon_storm_style", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_storm_style),
    SCORPION_MOA_BLUE("scorpion_moa_blue", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_moa_blue),
    SCORPION_GMX_GRAPHITE("scorpion_gmx_graphite", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_gmx_graphite),
    SCORPION_PROF_RED("scorpion_prof_red", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_prof_red),
    SCORPION_SILVER_256("scorpion_silver_256", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_silver_256),
    SCORPION_AMBER_TURBO("scorpion_amber_turbo", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_amber_turbo),
    SCORPION_SMOKE_CLEAR("scorpion_smoke_clear", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_smoke_clear),
    SCORPION_STORM_STYLE("scorpion_storm_style", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_storm_style),
    ATM_TURBO_450_SLATE("atm_450_slate", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_450_slate),
    ATM_TURBO_710_EMERALD("atm_710_emerald", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_710_emerald),
    ATM_TURBO_GOLD_DAC("atm_gold_dac", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_gold_dac),
    ATM_TURBO_COVOX_AMBER("atm_covox_amber", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_covox_amber),
    ATM_TURBO_COBALT_EGA("atm_cobalt_ega", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_cobalt_ega),
    ATM_TURBO_SMOKE_CLEAR("atm_smoke_clear", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_smoke_clear),
    ATM_STORM_STYLE("atm_storm_style", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_storm_style),
    ZX80_STUDIO_BLUE("zx80_studio_blue", SpectrumSystem.ZX80, R.string.skin_zx80_studio_blue),
    ZX80_CLASSIC_GREY("zx80_classic_grey", SpectrumSystem.ZX80, R.string.skin_zx80_classic_grey),
    ZX80_GOLD_PROMO("zx80_gold_promo", SpectrumSystem.ZX80, R.string.skin_zx80_gold_promo),
    ZX80_SMOKE_FROST("zx80_smoke_frost", SpectrumSystem.ZX80, R.string.skin_zx80_smoke_frost),
    ZX80_ATOMIC_TEAL("zx80_atomic_teal", SpectrumSystem.ZX80, R.string.skin_zx80_atomic_teal),
    ZX80_CRIMSON_SPEC("zx80_crimson_spec", SpectrumSystem.ZX80, R.string.skin_zx80_crimson_spec),
    ZX80_CARBON_PRO("zx80_carbon_pro", SpectrumSystem.ZX80, R.string.skin_zx80_carbon_pro),
    ZX80_STORM_STYLE("zx80_storm_style", SpectrumSystem.ZX80, R.string.skin_zx80_storm_style),
    ZX81_TS1000_CHARCOAL("zx81_ts1000_charcoal", SpectrumSystem.ZX81, R.string.skin_zx81_ts1000_charcoal),
    ZX81_16K_RAMPACK("zx81_16k_rampack", SpectrumSystem.ZX81, R.string.skin_zx81_16k_rampack),
    ZX81_ATOMIC_AMBER("zx81_atomic_amber", SpectrumSystem.ZX81, R.string.skin_zx81_atomic_amber),
    ZX81_SMOKE_CLEAR("zx81_smoke_clear", SpectrumSystem.ZX81, R.string.skin_zx81_smoke_clear),
    ZX81_COBALT_MOD("zx81_cobalt_mod", SpectrumSystem.ZX81, R.string.skin_zx81_cobalt_mod),
    ZX81_CRIMSON_KEY("zx81_crimson_key", SpectrumSystem.ZX81, R.string.skin_zx81_crimson_key),
    ZX81_EMERALD_16K("zx81_emerald_16k", SpectrumSystem.ZX81, R.string.skin_zx81_emerald_16k),
    ZX81_STORM_STYLE("zx81_storm_style", SpectrumSystem.ZX81, R.string.skin_zx81_storm_style),
    QL_GOLD_CARD("ql_gold_card", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_gold_card),
    QL_CST_THOR("ql_cst_thor", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_cst_thor),
    QL_SANDY_QBOARD("ql_sandy_qboard", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_sandy_qboard),
    QL_SILVER_CORPORATE("ql_silver_corporate", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_silver_corporate),
    QL_TRUMP_CARD_BLUE("ql_trump_card_blue", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_trump_card_blue),
    QL_AURORA_GREEN("ql_aurora_green", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_aurora_green),
    QL_MIRACLE_TITANIUM("ql_miracle_titanium", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_miracle_titanium),
    QL_STORM_STYLE("ql_storm_style", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_storm_style),
    SAM_512K_CLASSIC("sam_512k_classic", SpectrumSystem.SAM_COUPE, R.string.skin_sam_512k_classic),
    SAM_ELITE_GOLD("sam_elite_gold", SpectrumSystem.SAM_COUPE, R.string.skin_sam_elite_gold),
    SAM_TRANSLUCENT_PURPLE("sam_translucent_purple", SpectrumSystem.SAM_COUPE, R.string.skin_sam_translucent_purple),
    SAM_WHITE_EDITION("sam_white_edition", SpectrumSystem.SAM_COUPE, R.string.skin_sam_white_edition),
    SAM_ATOM_HARDDISK("sam_atom_harddisk", SpectrumSystem.SAM_COUPE, R.string.skin_sam_atom_harddisk),
    SAM_TRINITY_TEAL("sam_trinity_teal", SpectrumSystem.SAM_COUPE, R.string.skin_sam_trinity_teal),
    SAM_CRIMSON_TRACK("sam_crimson_track", SpectrumSystem.SAM_COUPE, R.string.skin_sam_crimson_track),
    SAM_STORM_STYLE("sam_storm_style", SpectrumSystem.SAM_COUPE, R.string.skin_sam_storm_style),
    ACE_4000_PRO("ace_4000_pro", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_4000_pro),
    ACE_BLACK_RUBBER("ace_black_rubber", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_black_rubber),
    ACE_CLEAR_ACRYLIC("ace_clear_acrylic", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_clear_acrylic),
    ACE_FORTH_COBALT("ace_forth_cobalt", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_forth_cobalt),
    ACE_AMBER_TERMINAL("ace_amber_terminal", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_amber_terminal),
    ACE_TITANIUM_SLATE("ace_titanium_slate", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_titanium_slate),
    ACE_EMERALD_16K("ace_emerald_16k", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_emerald_16k),
    ACE_STORM_STYLE("ace_storm_style", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_storm_style),

    // Studio Bezels (30 total: 3 per system x 10 systems)
    ZX_BEZEL_HARDWARE("zx_bezel_hardware", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_bezel_hardware, StudioBezelStyle.HARDWARE),
    ZX_BEZEL_CRT_ARCADE("zx_bezel_crt_arcade", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_bezel_crt_arcade, StudioBezelStyle.CRT_ARCADE),
    ZX_BEZEL_NEON_PILLAR("zx_bezel_neon_pillar", SpectrumSystem.ZX_SPECTRUM, R.string.skin_zx_bezel_neon_pillar, StudioBezelStyle.NEON_PILLAR),

    NEXT_BEZEL_HARDWARE("next_bezel_hardware", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_bezel_hardware, StudioBezelStyle.HARDWARE),
    NEXT_BEZEL_CRT_ARCADE("next_bezel_crt_arcade", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_bezel_crt_arcade, StudioBezelStyle.CRT_ARCADE),
    NEXT_BEZEL_NEON_PILLAR("next_bezel_neon_pillar", SpectrumSystem.ZX_SPECTRUM_NEXT, R.string.skin_next_bezel_neon_pillar, StudioBezelStyle.NEON_PILLAR),

    PENTAGON_BEZEL_HARDWARE("pentagon_bezel_hardware", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_bezel_hardware, StudioBezelStyle.HARDWARE),
    PENTAGON_BEZEL_CRT_ARCADE("pentagon_bezel_crt_arcade", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_bezel_crt_arcade, StudioBezelStyle.CRT_ARCADE),
    PENTAGON_BEZEL_NEON_PILLAR("pentagon_bezel_neon_pillar", SpectrumSystem.ZX_SPECTRUM, R.string.skin_pentagon_bezel_neon_pillar, StudioBezelStyle.NEON_PILLAR),

    SCORPION_BEZEL_HARDWARE("scorpion_bezel_hardware", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_bezel_hardware, StudioBezelStyle.HARDWARE),
    SCORPION_BEZEL_CRT_ARCADE("scorpion_bezel_crt_arcade", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_bezel_crt_arcade, StudioBezelStyle.CRT_ARCADE),
    SCORPION_BEZEL_NEON_PILLAR("scorpion_bezel_neon_pillar", SpectrumSystem.ZX_SPECTRUM, R.string.skin_scorpion_bezel_neon_pillar, StudioBezelStyle.NEON_PILLAR),

    ATM_BEZEL_HARDWARE("atm_bezel_hardware", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_bezel_hardware, StudioBezelStyle.HARDWARE),
    ATM_BEZEL_CRT_ARCADE("atm_bezel_crt_arcade", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_bezel_crt_arcade, StudioBezelStyle.CRT_ARCADE),
    ATM_BEZEL_NEON_PILLAR("atm_bezel_neon_pillar", SpectrumSystem.ZX_SPECTRUM, R.string.skin_atm_bezel_neon_pillar, StudioBezelStyle.NEON_PILLAR),

    ZX80_BEZEL_HARDWARE("zx80_bezel_hardware", SpectrumSystem.ZX80, R.string.skin_zx80_bezel_hardware, StudioBezelStyle.HARDWARE),
    ZX80_BEZEL_CRT_ARCADE("zx80_bezel_crt_arcade", SpectrumSystem.ZX80, R.string.skin_zx80_bezel_crt_arcade, StudioBezelStyle.CRT_ARCADE),
    ZX80_BEZEL_NEON_PILLAR("zx80_bezel_neon_pillar", SpectrumSystem.ZX80, R.string.skin_zx80_bezel_neon_pillar, StudioBezelStyle.NEON_PILLAR),

    ZX81_BEZEL_HARDWARE("zx81_bezel_hardware", SpectrumSystem.ZX81, R.string.skin_zx81_bezel_hardware, StudioBezelStyle.HARDWARE),
    ZX81_BEZEL_CRT_ARCADE("zx81_bezel_crt_arcade", SpectrumSystem.ZX81, R.string.skin_zx81_bezel_crt_arcade, StudioBezelStyle.CRT_ARCADE),
    ZX81_BEZEL_NEON_PILLAR("zx81_bezel_neon_pillar", SpectrumSystem.ZX81, R.string.skin_zx81_bezel_neon_pillar, StudioBezelStyle.NEON_PILLAR),

    QL_BEZEL_HARDWARE("ql_bezel_hardware", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_bezel_hardware, StudioBezelStyle.HARDWARE),
    QL_BEZEL_CRT_ARCADE("ql_bezel_crt_arcade", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_bezel_crt_arcade, StudioBezelStyle.CRT_ARCADE),
    QL_BEZEL_NEON_PILLAR("ql_bezel_neon_pillar", SpectrumSystem.SINCLAIR_QL, R.string.skin_ql_bezel_neon_pillar, StudioBezelStyle.NEON_PILLAR),

    SAM_BEZEL_HARDWARE("sam_bezel_hardware", SpectrumSystem.SAM_COUPE, R.string.skin_sam_bezel_hardware, StudioBezelStyle.HARDWARE),
    SAM_BEZEL_CRT_ARCADE("sam_bezel_crt_arcade", SpectrumSystem.SAM_COUPE, R.string.skin_sam_bezel_crt_arcade, StudioBezelStyle.CRT_ARCADE),
    SAM_BEZEL_NEON_PILLAR("sam_bezel_neon_pillar", SpectrumSystem.SAM_COUPE, R.string.skin_sam_bezel_neon_pillar, StudioBezelStyle.NEON_PILLAR),

    ACE_BEZEL_HARDWARE("ace_bezel_hardware", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_bezel_hardware, StudioBezelStyle.HARDWARE),
    ACE_BEZEL_CRT_ARCADE("ace_bezel_crt_arcade", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_bezel_crt_arcade, StudioBezelStyle.CRT_ARCADE),
    ACE_BEZEL_NEON_PILLAR("ace_bezel_neon_pillar", SpectrumSystem.JUPITER_ACE, R.string.skin_ace_bezel_neon_pillar, StudioBezelStyle.NEON_PILLAR),

    // Custom PNG/WebP Bezel
    CUSTOM_BEZEL(BezelRepository.CUSTOM_BEZEL_KEY, null, R.string.skin_custom_bezel);

    val isStudioBezel: Boolean get() = bezelStyle != StudioBezelStyle.NONE

    fun localizedLabel(@Suppress("UNUSED_PARAMETER") context: Context): String =
        StormSpectrumApplication.appString(labelRes)

    @Composable
    fun localizedLabel(): String = stringResource(labelRes)

    companion object {
        fun forSystem(system: SpectrumSystem): List<SpectrumSkinId> =
            entries.filter { it.system == system } + listOf(CUSTOM_BEZEL, NONE)

        fun studioHardwareBezelFor(system: SpectrumSystem): SpectrumSkinId = when (system) {
            SpectrumSystem.ZX_SPECTRUM -> ZX_BEZEL_HARDWARE
            SpectrumSystem.ZX_SPECTRUM_NEXT -> NEXT_BEZEL_HARDWARE
            SpectrumSystem.ZX80 -> ZX80_BEZEL_HARDWARE
            SpectrumSystem.ZX81 -> ZX81_BEZEL_HARDWARE
            SpectrumSystem.SINCLAIR_QL -> QL_BEZEL_HARDWARE
            SpectrumSystem.SAM_COUPE -> SAM_BEZEL_HARDWARE
            SpectrumSystem.JUPITER_ACE -> ACE_BEZEL_HARDWARE
        }

        fun fromKey(key: String?, system: SpectrumSystem): SpectrumSkinId {
            val found = entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
            if (found == NONE) return NONE
            if (found == CUSTOM_BEZEL) return CUSTOM_BEZEL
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

private fun resolveSystemBasePalette(system: SpectrumSystem): SkinColors = when (system) {
    SpectrumSystem.ZX_SPECTRUM -> SkinColors(Color(0xFF1B1F27), Color(0xFF0A0C10), Color(0xFF6B7280), Color(0xFF14171E), Color(0xFF38BDF8), Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFFFF2442), HardwareShellForm.SINCLAIR_RAINBOW, false, true, true, "sinclair ZX Spectrum", "48K / 128K", true)
    SpectrumSystem.ZX_SPECTRUM_NEXT -> SkinColors(Color(0xFF151923), Color(0xFF080A0F), Color(0xFF00E5FF), Color(0xFF0D1119), Color(0xFF00E5FF), Color(0xFFEC4899), Color(0xFFE0F2FE), Color(0xFF00E5FF), HardwareShellForm.NEXT_PRISM, false, true, true, "ZX Spectrum Next", "Z80N 28MHz", true)
    SpectrumSystem.ZX80 -> SkinColors(Color(0xFFEAECEF), Color(0xFFC5CBD4), Color(0xFF2563EB), Color(0xFF1E293B), Color(0xFF2563EB), Color(0xFF64748B), Color(0xFF0F172A), Color(0xFFEF4444), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, true, false, "SINCLAIR ZX80", "1980 WEDGE", false)
    SpectrumSystem.ZX81 -> SkinColors(Color(0xFF1B1D23), Color(0xFF0A0B0E), Color(0xFF475569), Color(0xFF111318), Color(0xFFEF4444), Color(0xFFE2E8F0), Color(0xFFF8FAFC), Color(0xFFFF2442), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, true, false, "SINCLAIR ZX81", "1981 MEMBRANE", true)
    SpectrumSystem.SINCLAIR_QL -> SkinColors(Color(0xFF181A1F), Color(0xFF08090C), Color(0xFF4B5563), Color(0xFF101216), Color(0xFFE5E7EB), Color(0xFFDC2626), Color(0xFFF9FAFB), Color(0xFF22C55E), HardwareShellForm.QL_MICRODRIVE, false, true, false, "sinclair QL", "68008 MICRODRIVE", true)
    SpectrumSystem.SAM_COUPE -> SkinColors(Color(0xFF242833), Color(0xFF101319), Color(0xFF3B82F6), Color(0xFF141720), Color(0xFF3B82F6), Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFF22C55E), HardwareShellForm.SAM_COUPE, false, true, true, "SAM COUPE", "MGT 512K", true)
    SpectrumSystem.JUPITER_ACE -> SkinColors(Color(0xFFE6E0D0), Color(0xFFBDB39B), Color(0xFF1E2026), Color(0xFF111317), Color(0xFFDC2626), Color(0xFF334155), Color(0xFF111827), Color(0xFFEF4444), HardwareShellForm.JUPITER_ACE, false, true, false, "JUPITER ACE", "FORTH COMPUTER", false)
}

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

    // Expanded 3D Hardware + STORM STYLE Editions
    SpectrumSkinId.NEXT_NGO_PURPLE -> SkinColors(Color(0xFF4C1D95), Color(0xFF230D4A), Color(0xFFA855F7), Color(0xFF140829), Color(0xFFC084FC), Color(0xFF22D3EE), Color(0xFFF3E8FF), Color(0xFF22D3EE), HardwareShellForm.NEXT_PRISM, true, false, true, "ZX NEXT N-GO", "FPGA BOARD", true)
    SpectrumSkinId.NEXT_ISSUE1_WHITE -> SkinColors(Color(0xFFE2E8F0), Color(0xFFB4BECB), Color(0xFF0EA5E9), Color(0xFF1A2230), Color(0xFF0284C7), Color(0xFFEC4899), Color(0xFF0F172A), Color(0xFF0284C7), HardwareShellForm.NEXT_PRISM, false, false, true, "ZX NEXT ISSUE 1", "CLASSIC WHITE", false)
    SpectrumSkinId.NEXT_DEVELOPER_AMBER -> SkinColors(Color(0xFF292117), Color(0xFF120D08), Color(0xFFF59E0B), Color(0xFF1A140B), Color(0xFFF59E0B), Color(0xFFFDE047), Color(0xFFFEF3C7), Color(0xFFF59E0B), HardwareShellForm.NEXT_PRISM, false, true, false, "ZX NEXT DEVKIT", "AMBER Z80N", true)
    SpectrumSkinId.NEXT_CRYSTAL_TEAL -> SkinColors(Color(0xFF134E4A), Color(0xFF072523), Color(0xFF2DD4BF), Color(0xFF0A1E1C), Color(0xFF14B8A6), Color(0xFF38BDF8), Color(0xFFCCFBF1), Color(0xFF2DD4BF), HardwareShellForm.NEXT_PRISM, true, false, true, "ZX NEXT CRYSTAL", "FPGA TEAL", true)
    SpectrumSkinId.NEXT_STEALTH_CARBON -> SkinColors(Color(0xFF1C1E22), Color(0xFF090A0C), Color(0xFF525866), Color(0xFF0D0F12), Color(0xFF94A3B8), Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFFEF4444), HardwareShellForm.NEXT_PRISM, false, true, false, "ZX NEXT STEALTH", "CARBON CNC", true)
    SpectrumSkinId.NEXT_STORM_STYLE -> SkinColors(Color(0xFF0E1528), Color(0xFF050812), Color(0xFF00E5FF), Color(0xFF070B16), Color(0xFF00E5FF), Color(0xFFA855F7), Color(0xFFE0F2FE), Color(0xFF00E5FF), HardwareShellForm.AURORA_NEON, false, false, true, "STORM NEXT STYLE", "Z80N AURORA", true)
    SpectrumSkinId.PENTAGON_512_SLATE -> SkinColors(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF64748B), Color(0xFF0F172A), Color(0xFF38BDF8), Color(0xFFF59E0B), Color(0xFFF1F5F9), Color(0xFF38BDF8), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "PENTAGON 512", "512K AY-3-8910", true)
    SpectrumSkinId.PENTAGON_48_EMERALD -> SkinColors(Color(0xFF163026), Color(0xFF091611), Color(0xFF10B981), Color(0xFF0D1D17), Color(0xFF34D399), Color(0xFFFACC15), Color(0xFFECFDF5), Color(0xFF10B981), HardwareShellForm.SOVIET_INDUSTRIAL, false, false, false, "PENTAGON 128", "EMERALD BOARD", true)
    SpectrumSkinId.PENTAGON_PROFI_COBALT -> SkinColors(Color(0xFF1E3A5F), Color(0xFF0D1A2B), Color(0xFF60A5FA), Color(0xFF101F33), Color(0xFF38BDF8), Color(0xFFEC4899), Color(0xFFE0F2FE), Color(0xFF38BDF8), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "PENTAGON PROFI", "COBALT CHASSIS", true)
    SpectrumSkinId.PENTAGON_LENINGRAD_GREY -> SkinColors(Color(0xFF8C929E), Color(0xFF565B66), Color(0xFF334155), Color(0xFF1A1D24), Color(0xFFEF4444), Color(0xFF1E293B), Color(0xFFF8FAFC), Color(0xFFEF4444), HardwareShellForm.SOVIET_INDUSTRIAL, false, false, false, "PENTAGON CLASSIC", "LENINGRAD REV", false)
    SpectrumSkinId.PENTAGON_AMBER_CRT -> SkinColors(Color(0xFF2B2112), Color(0xFF120D06), Color(0xFFD97706), Color(0xFF1A1409), Color(0xFFF59E0B), Color(0xFFFDE047), Color(0xFFFEF3C7), Color(0xFFF59E0B), HardwareShellForm.SOVIET_INDUSTRIAL, false, false, false, "PENTAGON AMBER", "MONO CRT", true)
    SpectrumSkinId.PENTAGON_TRANSLUCENT_ICE -> SkinColors(Color(0xFF334155), Color(0xFF141B26), Color(0xFF7DD3FC), Color(0xFF0C121D), Color(0xFF38BDF8), Color(0xFFE2E8F0), Color(0xFFF0F9FF), Color(0xFF38BDF8), HardwareShellForm.SOVIET_INDUSTRIAL, true, false, false, "PENTAGON ICE", "TRANSLUCENT", true)
    SpectrumSkinId.PENTAGON_STORM_STYLE -> SkinColors(Color(0xFF11162B), Color(0xFF060914), Color(0xFF00E5FF), Color(0xFF090D1A), Color(0xFF00E5FF), Color(0xFFEC4899), Color(0xFFE0F2FE), Color(0xFF00E5FF), HardwareShellForm.AURORA_NEON, false, false, true, "STORM PENTAGON", "AURORA 1024", true)
    SpectrumSkinId.SCORPION_MOA_BLUE -> SkinColors(Color(0xFF1E293B), Color(0xFF0B1120), Color(0xFF3B82F6), Color(0xFF0F172A), Color(0xFF60A5FA), Color(0xFFF59E0B), Color(0xFFEFF6FF), Color(0xFF3B82F6), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "SCORPION ZS-256", "MOA EDITION", true)
    SpectrumSkinId.SCORPION_GMX_GRAPHITE -> SkinColors(Color(0xFF2D3139), Color(0xFF121418), Color(0xFF94A3B8), Color(0xFF16181D), Color(0xFFF97316), Color(0xFF38BDF8), Color(0xFFF8FAFC), Color(0xFFF97316), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "SCORPION GMX", "640x200 GRAPHITE", true)
    SpectrumSkinId.SCORPION_PROF_RED -> SkinColors(Color(0xFF2C1519), Color(0xFF120709), Color(0xFFEF4444), Color(0xFF190B0E), Color(0xFFF87171), Color(0xFFFBBF24), Color(0xFFFEF2F2), Color(0xFFEF4444), HardwareShellForm.SOVIET_INDUSTRIAL, false, false, false, "SCORPION PROFROM", "CRIMSON 256K", true)
    SpectrumSkinId.SCORPION_SILVER_256 -> SkinColors(Color(0xFFC8CED8), Color(0xFF8E96A4), Color(0xFF475569), Color(0xFF1E2430), Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFFF59E0B), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "SCORPION 256", "SILVER ALLOY", false)
    SpectrumSkinId.SCORPION_AMBER_TURBO -> SkinColors(Color(0xFF2E2212), Color(0xFF130E06), Color(0xFFF59E0B), Color(0xFF1B140A), Color(0xFFFBBF24), Color(0xFFFB923C), Color(0xFFFEF3C7), Color(0xFFF59E0B), HardwareShellForm.SOVIET_INDUSTRIAL, false, false, false, "SCORPION 7MHz", "AMBER TURBO", true)
    SpectrumSkinId.SCORPION_SMOKE_CLEAR -> SkinColors(Color(0xFF373D4A), Color(0xFF171A22), Color(0xFFFB923C), Color(0xFF0E1016), Color(0xFFFB923C), Color(0xFF94A3B8), Color(0xFFF8FAFC), Color(0xFFFB923C), HardwareShellForm.SOVIET_INDUSTRIAL, true, false, false, "SCORPION CLEAR", "TRANSLUCENT PCB", true)
    SpectrumSkinId.SCORPION_STORM_STYLE -> SkinColors(Color(0xFF141126), Color(0xFF070512), Color(0xFFFB923C), Color(0xFF090814), Color(0xFF00E5FF), Color(0xFFFB923C), Color(0xFFFFEDD5), Color(0xFF00E5FF), HardwareShellForm.AURORA_NEON, false, false, true, "STORM SCORPION", "AURORA ZS-256", true)
    SpectrumSkinId.ATM_TURBO_450_SLATE -> SkinColors(Color(0xFF334155), Color(0xFF171F2C), Color(0xFF10B981), Color(0xFF111824), Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFECFDF5), Color(0xFF10B981), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "ATM TURBO 4.50", "SLATE EDITION", true)
    SpectrumSkinId.ATM_TURBO_710_EMERALD -> SkinColors(Color(0xFF14332B), Color(0xFF071612), Color(0xFF34D399), Color(0xFF0A1B16), Color(0xFF10B981), Color(0xFF2DD4BF), Color(0xFFDCFCE7), Color(0xFF34D399), HardwareShellForm.SOVIET_INDUSTRIAL, false, false, false, "ATM TURBO 7.10", "EMERALD 1MB", true)
    SpectrumSkinId.ATM_TURBO_GOLD_DAC -> SkinColors(Color(0xFF362D18), Color(0xFF171209), Color(0xFFFACC15), Color(0xFF1C170B), Color(0xFFFACC15), Color(0xFF10B981), Color(0xFFFEF9C3), Color(0xFFFACC15), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "ATM TURBO DAC", "GOLD AUDIO", true)
    SpectrumSkinId.ATM_TURBO_COVOX_AMBER -> SkinColors(Color(0xFF2D2315), Color(0xFF130E08), Color(0xFFF59E0B), Color(0xFF19130A), Color(0xFFF59E0B), Color(0xFF34D399), Color(0xFFFEF3C7), Color(0xFFF59E0B), HardwareShellForm.SOVIET_INDUSTRIAL, false, false, false, "ATM COVOX", "AMBER STEREO", true)
    SpectrumSkinId.ATM_TURBO_COBALT_EGA -> SkinColors(Color(0xFF1E2D45), Color(0xFF0B121E), Color(0xFF38BDF8), Color(0xFF0F1826), Color(0xFF38BDF8), Color(0xFF10B981), Color(0xFFE0F2FE), Color(0xFF38BDF8), HardwareShellForm.SOVIET_INDUSTRIAL, false, true, false, "ATM EGA 640x200", "COBALT EDITION", true)
    SpectrumSkinId.ATM_TURBO_SMOKE_CLEAR -> SkinColors(Color(0xFF283735), Color(0xFF101918), Color(0xFF2DD4BF), Color(0xFF0B1211), Color(0xFF2DD4BF), Color(0xFF6EE7B7), Color(0xFFCCFBF1), Color(0xFF2DD4BF), HardwareShellForm.SOVIET_INDUSTRIAL, true, false, false, "ATM CLEAR", "TRANSLUCENT PCB", true)
    SpectrumSkinId.ATM_STORM_STYLE -> SkinColors(Color(0xFF0B181A), Color(0xFF040A0B), Color(0xFF00FF99), Color(0xFF061012), Color(0xFF00E5FF), Color(0xFF00FF99), Color(0xFFDCFCE7), Color(0xFF00FF99), HardwareShellForm.AURORA_NEON, false, false, true, "STORM ATM STYLE", "AURORA TURBO", true)
    SpectrumSkinId.ZX80_STUDIO_BLUE -> SkinColors(Color(0xFF1E3A8A), Color(0xFF0F172A), Color(0xFF60A5FA), Color(0xFF0F1B3D), Color(0xFF38BDF8), Color(0xFFE2E8F0), Color(0xFFEFF6FF), Color(0xFF38BDF8), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, true, false, "SINCLAIR ZX80", "BLUE MEMBRANE", true)
    SpectrumSkinId.ZX80_CLASSIC_GREY -> SkinColors(Color(0xFFD6D3D1), Color(0xFFA8A29E), Color(0xFF2563EB), Color(0xFF1C1917), Color(0xFF2563EB), Color(0xFF44403C), Color(0xFFF5F5F4), Color(0xFFEF4444), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, false, false, "SINCLAIR ZX80", "WARM GREY", false)
    SpectrumSkinId.ZX80_GOLD_PROMO -> SkinColors(Color(0xFFD9B24C), Color(0xFF8A6518), Color(0xFF1E293B), Color(0xFF181307), Color(0xFFFEF08A), Color(0xFF1D4ED8), Color(0xFFFEF9C3), Color(0xFFFACC15), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, true, false, "SINCLAIR ZX80", "GOLD EDITION", false)
    SpectrumSkinId.ZX80_SMOKE_FROST -> SkinColors(Color(0xFF64748B), Color(0xFF334155), Color(0xFF93C5FD), Color(0xFF111827), Color(0xFF60A5FA), Color(0xFFE2E8F0), Color(0xFFF8FAFC), Color(0xFF60A5FA), HardwareShellForm.ZX_MEMBRANE_WEDGE, true, false, false, "ZX80 FROST", "SMOKE WEDGE", true)
    SpectrumSkinId.ZX80_ATOMIC_TEAL -> SkinColors(Color(0xFF115E59), Color(0xFF042F2E), Color(0xFF2DD4BF), Color(0xFF0A2422), Color(0xFF2DD4BF), Color(0xFF99F6E4), Color(0xFFCCFBF1), Color(0xFF2DD4BF), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, false, false, "SINCLAIR ZX80", "ATOMIC TEAL", true)
    SpectrumSkinId.ZX80_CRIMSON_SPEC -> SkinColors(Color(0xFF7F1D1D), Color(0xFF3B0D0D), Color(0xFFFCA5A5), Color(0xFF1F0909), Color(0xFFEF4444), Color(0xFFFEE2E2), Color(0xFFFEF2F2), Color(0xFFF87171), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, false, false, "SINCLAIR ZX80", "CRIMSON EDITION", true)
    SpectrumSkinId.ZX80_CARBON_PRO -> SkinColors(Color(0xFF1F232B), Color(0xFF0B0D11), Color(0xFF3B82F6), Color(0xFF101318), Color(0xFF60A5FA), Color(0xFF94A3B8), Color(0xFFF8FAFC), Color(0xFF3B82F6), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, true, false, "SINCLAIR ZX80", "CARBON 16K", true)
    SpectrumSkinId.ZX80_STORM_STYLE -> SkinColors(Color(0xFF0F182D), Color(0xFF050914), Color(0xFF00E5FF), Color(0xFF070C18), Color(0xFF00E5FF), Color(0xFF60A5FA), Color(0xFFE0F2FE), Color(0xFF00E5FF), HardwareShellForm.AURORA_NEON, false, false, true, "STORM ZX80 STYLE", "AURORA WEDGE", true)
    SpectrumSkinId.ZX81_TS1000_CHARCOAL -> SkinColors(Color(0xFF2A2D35), Color(0xFF13151A), Color(0xFF64748B), Color(0xFF16181F), Color(0xFF94A3B8), Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFFEF4444), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, false, false, "TIMEX TS1000", "CHARCOAL 2KB", true)
    SpectrumSkinId.ZX81_16K_RAMPACK -> SkinColors(Color(0xFF22242B), Color(0xFF0D0F14), Color(0xFFEF4444), Color(0xFF14161B), Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFFF8FAFC), Color(0xFFEF4444), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, true, false, "ZX81 + 16K RAM", "MEMBRANE PRO", true)
    SpectrumSkinId.ZX81_ATOMIC_AMBER -> SkinColors(Color(0xFF261E13), Color(0xFF0F0B06), Color(0xFFF59E0B), Color(0xFF16110A), Color(0xFFF59E0B), Color(0xFFFDE047), Color(0xFFFEF3C7), Color(0xFFF59E0B), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, false, false, "SINCLAIR ZX81", "AMBER MONITOR", true)
    SpectrumSkinId.ZX81_SMOKE_CLEAR -> SkinColors(Color(0xFF393E4A), Color(0xFF161920), Color(0xFF94A3B8), Color(0xFF0D0F15), Color(0xFF38BDF8), Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFF38BDF8), HardwareShellForm.ZX_MEMBRANE_WEDGE, true, false, false, "ZX81 CLEAR", "TRANSLUCENT CASE", true)
    SpectrumSkinId.ZX81_COBALT_MOD -> SkinColors(Color(0xFF1E293B), Color(0xFF0A1120), Color(0xFF38BDF8), Color(0xFF0E1626), Color(0xFF38BDF8), Color(0xFF818CF8), Color(0xFFE0F2FE), Color(0xFF38BDF8), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, true, false, "ZX81 CHROMA 81", "COBALT EDITION", true)
    SpectrumSkinId.ZX81_CRIMSON_KEY -> SkinColors(Color(0xFF2A1418), Color(0xFF100709), Color(0xFFEF4444), Color(0xFF160B0D), Color(0xFFF87171), Color(0xFFFCA5A5), Color(0xFFFEF2F2), Color(0xFFEF4444), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, false, false, "SINCLAIR ZX81", "CRIMSON 1981", true)
    SpectrumSkinId.ZX81_EMERALD_16K -> SkinColors(Color(0xFF112922), Color(0xFF07120F), Color(0xFF10B981), Color(0xFF0A1A15), Color(0xFF34D399), Color(0xFF2DD4BF), Color(0xFFECFDF5), Color(0xFF10B981), HardwareShellForm.ZX_MEMBRANE_WEDGE, false, false, false, "SINCLAIR ZX81", "EMERALD 16K", true)
    SpectrumSkinId.ZX81_STORM_STYLE -> SkinColors(Color(0xFF150E26), Color(0xFF060410), Color(0xFFEC4899), Color(0xFF0B0714), Color(0xFF00E5FF), Color(0xFFEC4899), Color(0xFFFDF2F8), Color(0xFF00E5FF), HardwareShellForm.AURORA_NEON, false, false, true, "STORM ZX81 STYLE", "AURORA 1981", true)
    SpectrumSkinId.QL_GOLD_CARD -> SkinColors(Color(0xFF242018), Color(0xFF0F0D09), Color(0xFFD4AF37), Color(0xFF15120B), Color(0xFFF59E0B), Color(0xFF3B82F6), Color(0xFFFEF3C7), Color(0xFFF59E0B), HardwareShellForm.QL_MICRODRIVE, false, true, false, "SINCLAIR QL GOLD", "GOLD CARD 68K", true)
    SpectrumSkinId.QL_CST_THOR -> SkinColors(Color(0xFF333945), Color(0xFF161920), Color(0xFF94A3B8), Color(0xFF11141A), Color(0xFF38BDF8), Color(0xFFE2E8F0), Color(0xFFF8FAFC), Color(0xFF22C55E), HardwareShellForm.QL_MICRODRIVE, false, true, false, "CST THOR QL", "WORKSTATION", true)
    SpectrumSkinId.QL_SANDY_QBOARD -> SkinColors(Color(0xFF2D343E), Color(0xFF13171D), Color(0xFF60A5FA), Color(0xFF10141B), Color(0xFF60A5FA), Color(0xFF34D399), Color(0xFFEFF6FF), Color(0xFF34D399), HardwareShellForm.QL_MICRODRIVE, false, true, false, "SANDY QBOARD", "SUPERBASIC 68K", true)
    SpectrumSkinId.QL_SILVER_CORPORATE -> SkinColors(Color(0xFFD2D7DF), Color(0xFF929AA8), Color(0xFF334155), Color(0xFF181C24), Color(0xFFDC2626), Color(0xFF1E293B), Color(0xFFF8FAFC), Color(0xFF22C55E), HardwareShellForm.QL_MICRODRIVE, false, true, false, "sinclair QL", "SILVER EXEC", false)
    SpectrumSkinId.QL_TRUMP_CARD_BLUE -> SkinColors(Color(0xFF172540), Color(0xFF090F1D), Color(0xFF3B82F6), Color(0xFF0D1628), Color(0xFF60A5FA), Color(0xFF22D3EE), Color(0xFFE0F2FE), Color(0xFF22D3EE), HardwareShellForm.QL_MICRODRIVE, false, false, false, "QL TRUMP CARD", "768K MICRODRIVE", true)
    SpectrumSkinId.QL_AURORA_GREEN -> SkinColors(Color(0xFF102A22), Color(0xFF06130F), Color(0xFF10B981), Color(0xFF091A15), Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFECFDF5), Color(0xFF10B981), HardwareShellForm.QL_MICRODRIVE, false, true, false, "QL AURORA", "HIRES 256-COL", true)
    SpectrumSkinId.QL_MIRACLE_TITANIUM -> SkinColors(Color(0xFF3F3F46), Color(0xFF18181B), Color(0xFFA1A1AA), Color(0xFF121215), Color(0xFFF43F5E), Color(0xFFE4E4E7), Color(0xFFFAFAFA), Color(0xFF22C55E), HardwareShellForm.QL_MICRODRIVE, false, true, false, "QL Q40 TITANIUM", "32-BIT TURBO", true)
    SpectrumSkinId.QL_STORM_STYLE -> SkinColors(Color(0xFF0D1426), Color(0xFF040710), Color(0xFF00E5FF), Color(0xFF060A14), Color(0xFF00E5FF), Color(0xFFDC2626), Color(0xFFE0F2FE), Color(0xFF00E5FF), HardwareShellForm.AURORA_NEON, false, false, true, "STORM QL STYLE", "AURORA 68008", true)
    SpectrumSkinId.SAM_512K_CLASSIC -> SkinColors(Color(0xFF3A3D4A), Color(0xFF1E2028), Color(0xFF6366F1), Color(0xFF14161D), Color(0xFF818CF8), Color(0xFFF43F5E), Color(0xFFF8FAFC), Color(0xFF22C55E), HardwareShellForm.SAM_COUPE, false, false, true, "MGT SAM COUPE", "512K SAA1099", true)
    SpectrumSkinId.SAM_ELITE_GOLD -> SkinColors(Color(0xFF332916), Color(0xFF141008), Color(0xFFFACC15), Color(0xFF181409), Color(0xFFF59E0B), Color(0xFF8B5CF6), Color(0xFFFEF9C3), Color(0xFFF59E0B), HardwareShellForm.SAM_COUPE, false, true, true, "SAM COUPE ELITE", "1MB GOLD", true)
    SpectrumSkinId.SAM_TRANSLUCENT_PURPLE -> SkinColors(Color(0xFF3B1E66), Color(0xFF190B2E), Color(0xFFA855F7), Color(0xFF110720), Color(0xFFC084FC), Color(0xFF22D3EE), Color(0xFFF3E8FF), Color(0xFFA855F7), HardwareShellForm.SAM_COUPE, true, false, true, "SAM COUPE VIOLET", "TRANSLUCENT", true)
    SpectrumSkinId.SAM_WHITE_EDITION -> SkinColors(Color(0xFFE5E7EB), Color(0xFFB5BCC7), Color(0xFF4F46E5), Color(0xFF181C26), Color(0xFF6366F1), Color(0xFFEC4899), Color(0xFF111827), Color(0xFF22C55E), HardwareShellForm.SAM_COUPE, false, false, true, "SAM COUPE WHITE", "6MHz Z80B", false)
    SpectrumSkinId.SAM_ATOM_HARDDISK -> SkinColors(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF38BDF8), Color(0xFF0F172A), Color(0xFF38BDF8), Color(0xFFF43F5E), Color(0xFFF1F5F9), Color(0xFF38BDF8), HardwareShellForm.SAM_COUPE, false, true, false, "SAM ATOM IDE", "HARD DISK ROM", true)
    SpectrumSkinId.SAM_TRINITY_TEAL -> SkinColors(Color(0xFF134144), Color(0xFF071C1E), Color(0xFF2DD4BF), Color(0xFF0A1D1F), Color(0xFF2DD4BF), Color(0xFF818CF8), Color(0xFFCCFBF1), Color(0xFF2DD4BF), HardwareShellForm.SAM_COUPE, false, false, true, "SAM TRINITY SD", "TEAL CHASSIS", true)
    SpectrumSkinId.SAM_CRIMSON_TRACK -> SkinColors(Color(0xFF3B1520), Color(0xFF16070B), Color(0xFFF43F5E), Color(0xFF1B090F), Color(0xFFFB7185), Color(0xFF38BDF8), Color(0xFFFFF1F2), Color(0xFFF43F5E), HardwareShellForm.SAM_COUPE, false, false, true, "SAM CRIMSON", "SAA1099 AUDIO", true)
    SpectrumSkinId.SAM_STORM_STYLE -> SkinColors(Color(0xFF150E2B), Color(0xFF060312), Color(0xFFA855F7), Color(0xFF090616), Color(0xFF00E5FF), Color(0xFFA855F7), Color(0xFFF3E8FF), Color(0xFF00E5FF), HardwareShellForm.AURORA_NEON, false, false, true, "STORM SAM STYLE", "AURORA 512K", true)
    SpectrumSkinId.ACE_4000_PRO -> SkinColors(Color(0xFFC9C3B4), Color(0xFF918A79), Color(0xFF475569), Color(0xFF1C1E22), Color(0xFF0EA5E9), Color(0xFF14B8A6), Color(0xFFF8FAFC), Color(0xFF22C55E), HardwareShellForm.JUPITER_ACE, false, true, false, "JUPITER ACE 4000", "RUGGED FORTH", false)
    SpectrumSkinId.ACE_BLACK_RUBBER -> SkinColors(Color(0xFF1F2229), Color(0xFF0D0F13), Color(0xFF14B8A6), Color(0xFF101318), Color(0xFF2DD4BF), Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFF14B8A6), HardwareShellForm.JUPITER_ACE, false, false, false, "JUPITER ACE", "STEALTH FORTH", true)
    SpectrumSkinId.ACE_CLEAR_ACRYLIC -> SkinColors(Color(0xFFCBD5E1), Color(0xFF8E9DB2), Color(0xFF14B8A6), Color(0xFF0F172A), Color(0xFF14B8A6), Color(0xFF38BDF8), Color(0xFFF0FDFA), Color(0xFF14B8A6), HardwareShellForm.JUPITER_ACE, true, false, false, "JUPITER ACE", "CLEAR ACRYLIC", false)
    SpectrumSkinId.ACE_FORTH_COBALT -> SkinColors(Color(0xFF1D3557), Color(0xFF0B1628), Color(0xFF38BDF8), Color(0xFF0E1B30), Color(0xFF38BDF8), Color(0xFF14B8A6), Color(0xFFE0F2FE), Color(0xFF38BDF8), HardwareShellForm.JUPITER_ACE, false, true, false, "JUPITER ACE", "FORTH COBALT", true)
    SpectrumSkinId.ACE_AMBER_TERMINAL -> SkinColors(Color(0xFF2B2214), Color(0xFF120D07), Color(0xFFF59E0B), Color(0xFF181209), Color(0xFFF59E0B), Color(0xFFFDE047), Color(0xFFFEF3C7), Color(0xFFF59E0B), HardwareShellForm.JUPITER_ACE, false, false, false, "JUPITER ACE", "AMBER TERMINAL", true)
    SpectrumSkinId.ACE_TITANIUM_SLATE -> SkinColors(Color(0xFF4B5563), Color(0xFF1F2937), Color(0xFF9CA3AF), Color(0xFF111827), Color(0xFF14B8A6), Color(0xFFE5E7EB), Color(0xFFF9FAFB), Color(0xFF14B8A6), HardwareShellForm.JUPITER_ACE, false, true, false, "JUPITER ACE", "TITANIUM SLATE", true)
    SpectrumSkinId.ACE_EMERALD_16K -> SkinColors(Color(0xFF12362D), Color(0xFF071713), Color(0xFF34D399), Color(0xFF0A1D18), Color(0xFF34D399), Color(0xFF14B8A6), Color(0xFFECFDF5), Color(0xFF34D399), HardwareShellForm.JUPITER_ACE, false, false, false, "JUPITER ACE 16K", "EMERALD EXPANSION", true)
    SpectrumSkinId.ACE_STORM_STYLE -> SkinColors(Color(0xFF0B191E), Color(0xFF040A0D), Color(0xFF14B8A6), Color(0xFF071115), Color(0xFF00E5FF), Color(0xFF14B8A6), Color(0xFFCCFBF1), Color(0xFF00E5FF), HardwareShellForm.AURORA_NEON, false, false, true, "STORM ACE STYLE", "AURORA FORTH", true)

    // Studio Bezels & Custom Bezel fallback
    else -> resolveSystemBasePalette(id.system ?: SpectrumSystem.ZX_SPECTRUM)
}

@Volatile
private var lastCustomBezelSystem: SpectrumSystem? = null

fun computeGameViewportRect(
    containerW: Int,
    containerH: Int,
    system: SpectrumSystem,
    skinId: SpectrumSkinId,
    aspectMode: Int,
    nativeW: Int,
    nativeH: Int,
    customScreen: ScreenRectConfig? = null,
    safeLeftPx: Float = 0f,
    safeTopPx: Float = 0f,
    safeRightPx: Float = 0f,
    safeBottomPx: Float = 0f,
    controlsVisible: Boolean = true,
    hotkeysVisible: Boolean = true,
): Rect {
    if (skinId == SpectrumSkinId.CUSTOM_BEZEL) {
        lastCustomBezelSystem = system
    }

    val rotated = customScreen != null && (customScreen.rotationDeg == 90 || customScreen.rotationDeg == 270)
    val srcW = (if (rotated) nativeH else nativeW).coerceAtLeast(64).toFloat()
    val srcH = (if (rotated) nativeW else nativeH).coerceAtLeast(64).toFloat()
    val srcAspect = srcW / srcH
    val cw = containerW.toFloat().coerceAtLeast(1f)
    val ch = containerH.toFloat().coerceAtLeast(1f)
    val isLandscape = containerW > containerH
    val safeL = safeLeftPx.coerceIn(0f, cw * 0.30f)
    val safeR = safeRightPx.coerceIn(0f, cw * 0.30f)
    val safeT = safeTopPx.coerceIn(0f, ch * 0.30f)
    val safeB = safeBottomPx.coerceIn(0f, ch * 0.30f)

    if (customScreen != null && (customScreen.useCustom || customScreen.screenPreset == 4)) {
        val usableW = (cw - safeL - safeR).coerceAtLeast(64f)
        val usableH = (ch - safeT - safeB).coerceAtLeast(64f)
        val boxW = usableW * customScreen.widthFraction.coerceIn(0.20f, 1.0f)
        val boxH = usableH * customScreen.heightFraction.coerceIn(0.20f, 1.0f)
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
        val cx = safeL + usableW * customScreen.centerX.coerceIn(0.05f, 0.95f)
        val cy = safeT + usableH * customScreen.centerY.coerceIn(0.05f, 0.95f)
        val left = (cx - targetW / 2f).coerceIn(safeL, (cw - safeR - targetW).coerceAtLeast(safeL))
        val top = (cy - targetH / 2f).coerceIn(safeT, (ch - safeB - targetH).coerceAtLeast(safeT))
        return Rect(left, top, left + targetW, top + targetH)
    }

    val preset = customScreen?.screenPreset ?: 0
    val effAspect = customScreen?.aspectMode ?: aspectMode

    if (preset == 2 || (skinId == SpectrumSkinId.NONE && effAspect == 2)) {
        return Rect(0f, 0f, cw, ch)
    }

    if (preset == 1 || skinId == SpectrumSkinId.NONE) {
        val topReserve = safeT + (if (hotkeysVisible) maxOf(48f, ch * 0.085f) else 6f)
        val availLeft: Float
        val availRight: Float
        val availTop: Float
        val availBottom: Float
        if (isLandscape) {
            val sideRes = if (controlsVisible && preset != 1) (cw * 0.185f) else 6f
            availLeft = (safeL + sideRes).coerceAtMost(cw * 0.35f)
            availRight = (cw - safeR - sideRes).coerceAtLeast(availLeft + 64f)
            availTop = (if (preset == 1) safeT + 6f else topReserve).coerceAtMost(ch * 0.25f)
            availBottom = (ch - safeB - 6f).coerceAtLeast(availTop + 64f)
        } else {
            availLeft = safeL + 6f
            availRight = (cw - safeR - 6f).coerceAtLeast(availLeft + 64f)
            availTop = topReserve.coerceAtMost(ch * 0.22f)
            availBottom = if (controlsVisible && preset != 1) {
                minOf(ch - safeB - 6f, ch * 0.505f).coerceAtLeast(availTop + 64f)
            } else {
                (ch - safeB - 6f).coerceAtLeast(availTop + 64f)
            }
        }
        val maxW = (availRight - availLeft).coerceAtLeast(64f)
        val maxH = (availBottom - availTop).coerceAtLeast(64f)
        var targetW: Float
        var targetH: Float
        if (maxW / maxH > srcAspect) {
            targetH = maxH
            targetW = targetH * srcAspect
        } else {
            targetW = maxW
            targetH = targetW / srcAspect
        }
        if (effAspect == 1) {
            val intScale = minOf((targetW / srcW).toInt(), (targetH / srcH).toInt()).coerceAtLeast(1)
            targetW = srcW * intScale
            targetH = srcH * intScale
        }
        val left = availLeft + (maxW - targetW) / 2f
        val top = availTop + (maxH - targetH) / 2f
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

    // Custom PNG/WebP bezel with auto-detected transparent cutout
    if (skinId == SpectrumSkinId.CUSTOM_BEZEL) {
        val cutout: RectF? = runCatching {
            val appCtx = StormSpectrumApplication.instance
            BezelRepository.getCachedOrLoadCutout(appCtx, system, isLandscape)
        }.getOrNull()
        if (cutout != null) {
            val boxL = cutout.left * cw
            val boxT = cutout.top * ch
            val boxW = (cutout.width() * cw).coerceAtLeast(32f)
            val boxH = (cutout.height() * ch).coerceAtLeast(32f)
            if (effAspect == 2) {
                return Rect(boxL, boxT, boxL + boxW, boxT + boxH)
            }
            var targetW: Float
            var targetH: Float
            if (boxW / boxH > srcAspect) {
                targetH = boxH
                targetW = targetH * srcAspect
            } else {
                targetW = boxW
                targetH = targetW / srcAspect
            }
            if (effAspect == 1) {
                val intScale = minOf((targetW / srcW).toInt(), (targetH / srcH).toInt()).coerceAtLeast(1)
                targetW = srcW * intScale
                targetH = srcH * intScale
            }
            val left = boxL + (boxW - targetW) / 2f
            val top = boxT + (boxH - targetH) / 2f
            return Rect(left, top, left + targetW, top + targetH)
        }
    }

    // Studio Bezels (and Custom Bezel fallback): maximize 4:3 playable viewport in Landscape (96% height)
    // and place clean 4:3 viewport in upper half for Portrait below Top Marquee Header
    if (skinId.isStudioBezel || skinId == SpectrumSkinId.CUSTOM_BEZEL) {
        val availW = cw * (if (isLandscape) 0.62f else 0.94f)
        val availH = ch * (if (isLandscape) 0.94f else 0.40f)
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
            (ch * 0.092f).coerceAtLeast(32f).coerceAtMost((ch * 0.495f - targetH).coerceAtLeast(24f))
        }
        return Rect(left, top, left + targetW, top + targetH)
    }

    // Classic 3D Hardware Shells
    val availW = cw * (if (isLandscape) 0.58f else 0.92f)
    val availH = ch * (if (isLandscape) 0.88f else 0.39f)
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
        (ch * 0.095f).coerceAtLeast(32f).coerceAtMost((ch * 0.495f - targetH).coerceAtLeast(24f))
    }
    return Rect(left, top, left + targetW, top + targetH)
}

@Composable
fun ConsoleSkinOverlayView(
    skinId: SpectrumSkinId,
    screenRect: Rect,
    dimmingPercent: Int,
    modifier: Modifier = Modifier,
    system: SpectrumSystem? = null,
    refreshKey: Int = 0,
) {
    if (skinId == SpectrumSkinId.NONE) return
    val context = LocalContext.current
    val dimAlpha = 1f - (dimmingPercent.coerceIn(30, 100) / 100f)
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current

    val resolvedSystem = system
        ?: skinId.system
        ?: lastCustomBezelSystem
        ?: SpectrumPrefs.skinStates.entries.firstOrNull {
            it.value.equals(BezelRepository.CUSTOM_BEZEL_KEY, ignoreCase = true)
        }?.key
        ?: SpectrumSystem.ZX_SPECTRUM

    BoxWithConstraints(modifier = modifier) {
        val wPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
        val hPx = with(density) { maxHeight.toPx() }.toInt().coerceAtLeast(1)
        val isLandscape = wPx > hPx

        val customBezelBitmap = remember(skinId, resolvedSystem, isLandscape, refreshKey) {
            when {
                skinId == SpectrumSkinId.CUSTOM_BEZEL -> runCatching {
                    BezelRepository.loadCachedBitmapAndCutout(context, resolvedSystem, isLandscape)?.first?.asImageBitmap()
                }.getOrNull()
                skinId.isStudioBezel -> runCatching {
                    val baseStyle = when (skinId.bezelStyle) {
                        StudioBezelStyle.CRT_ARCADE -> "super_border"
                        StudioBezelStyle.NEON_PILLAR -> "cyber_arcade"
                        else -> "hardware_art"
                    }
                    val assetRel = if (isLandscape) "bezels/${baseStyle}.webp" else "bezels/${baseStyle}_portrait.webp"
                    context.assets.open(assetRel).use { android.graphics.BitmapFactory.decodeStream(it)?.asImageBitmap() }
                }.getOrNull()
                else -> null
            }
        }

        val effectiveSkinId = if (skinId == SpectrumSkinId.CUSTOM_BEZEL && customBezelBitmap == null) {
            SpectrumSkinId.studioHardwareBezelFor(resolvedSystem)
        } else {
            skinId
        }

        if (customBezelBitmap != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val holePath = Path().apply {
                    addRect(screenRect)
                }
                clipPath(holePath, clipOp = ClipOp.Difference) {
                    drawImage(
                        image = customBezelBitmap,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(wPx, hPx),
                    )
                    if (dimAlpha > 0.01f) {
                        drawRect(Color.Black.copy(alpha = dimAlpha * 0.72f))
                    }
                }
            }
        } else {
            val palette = remember(effectiveSkinId) { resolvePalette(effectiveSkinId) }
            val srLeft = screenRect.left.toInt()
            val srTop = screenRect.top.toInt()
            val srRight = screenRect.right.toInt()
            val srBottom = screenRect.bottom.toInt()
            val cachedBitmap by produceState<ImageBitmap?>(
                initialValue = null,
                effectiveSkinId, wPx, hPx, srLeft, srTop, srRight, srBottom,
            ) {
                delay(48L)
                val rendered = withContext(Dispatchers.Default) {
                    val bmp = ImageBitmap(wPx, hPx, ImageBitmapConfig.Argb8888)
                    val canvas = ComposeCanvas(bmp)
                    val drawScope = CanvasDrawScope()
                    drawScope.draw(
                        density = density,
                        layoutDirection = layoutDirection,
                        canvas = canvas,
                        size = Size(wPx.toFloat(), hPx.toFloat()),
                    ) {
                        if (effectiveSkinId.isStudioBezel) {
                            drawStudioBezel(effectiveSkinId, palette, screenRect)
                        } else {
                            drawHardwareShell(palette, screenRect)
                        }
                    }
                    bmp.prepareToDraw()
                    bmp
                }
                value = rendered
            }

            cachedBitmap?.let { bmp ->
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawImage(bmp)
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
    }
}

private fun DrawScope.drawStudioBezel(
    skinId: SpectrumSkinId,
    p: SkinColors,
    sr: Rect,
) {
    val w = size.width
    val h = size.height
    val isLandscape = w > h

    val holePath = Path().apply {
        addRoundRect(RoundRect(sr, CornerRadius(4f, 4f)))
    }

    clipPath(holePath, clipOp = ClipOp.Difference) {
        when (skinId.bezelStyle) {
            StudioBezelStyle.HARDWARE -> drawStudioHardwareBezel(p, sr, w, h, isLandscape)
            StudioBezelStyle.CRT_ARCADE -> drawStudioCrtArcadeBezel(p, sr, w, h, isLandscape)
            StudioBezelStyle.NEON_PILLAR -> drawStudioNeonPillarBezel(p, sr, w, h, isLandscape)
            StudioBezelStyle.NONE -> drawHardwareShell(p, sr)
        }
    }
}

private fun DrawScope.drawStudioHardwareBezel(
    p: SkinColors,
    sr: Rect,
    w: Float,
    h: Float,
    isLandscape: Boolean,
) {
    // Base brushed metallic / chassis gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(p.bodyTop, p.bodyBottom, Color(0xFF06080D)),
            startY = 0f,
            endY = h,
        ),
    )

    // Subtle metallic horizontal brush texture
    var by = 4f
    while (by < h) {
        drawLine(
            color = Color.White.copy(alpha = if (p.isDark) 0.018f else 0.04f),
            start = Offset(0f, by),
            end = Offset(w, by),
            strokeWidth = 1f,
        )
        by += 5f
    }

    // Crisp recessed viewport bezel frame
    drawRoundRect(
        color = Color.Black.copy(alpha = 0.85f),
        topLeft = Offset(sr.left - 4f, sr.top - 4f),
        size = Size(sr.width + 8f, sr.height + 8f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 4f),
    )
    drawRoundRect(
        color = p.bezelOuter.copy(alpha = 0.72f),
        topLeft = Offset(sr.left - 5.5f, sr.top - 5.5f),
        size = Size(sr.width + 11f, sr.height + 11f),
        cornerRadius = CornerRadius(7f, 7f),
        style = Stroke(width = 1.6f),
    )

    if (isLandscape) {
        val leftW = sr.left
        val rightW = w - sr.right

        // Inner vertical accent rails along viewport edges
        if (leftW > 12f) {
            drawLine(
                brush = Brush.verticalGradient(listOf(p.accent.copy(alpha = 0.15f), p.accent, p.secondaryTrim, p.accent.copy(alpha = 0.15f))),
                start = Offset(sr.left - 8f, 8f),
                end = Offset(sr.left - 8f, h - 8f),
                strokeWidth = 2.2f,
            )
        }
        if (rightW > 12f) {
            drawLine(
                brush = Brush.verticalGradient(listOf(p.secondaryTrim.copy(alpha = 0.15f), p.secondaryTrim, p.accent, p.secondaryTrim.copy(alpha = 0.15f))),
                start = Offset(sr.right + 8f, 8f),
                end = Offset(sr.right + 8f, h - 8f),
                strokeWidth = 2.2f,
            )
        }

        // Left Side Pillar: Kempston Joystick + Glossy Vertical Nameplate + Power LED + Rainbow Accent
        if (leftW >= 28f) {
            val lcx = (leftW - 8f) * 0.5f

            // Angled Kempston Joystick illustration in upper-mid left pillar
            if (leftW >= 46f && h >= 120f) {
                val joyCenter = Offset(lcx, h * 0.25f)
                val joySize = (minOf(leftW * 0.68f, h * 0.24f)).coerceIn(22f, 74f)
                drawKempstonJoystickGraphic(joyCenter, joySize, p)
            }

            // Glossy vertical metallic nameplate
            val plateW = (leftW * 0.62f).coerceIn(16f, 44f)
            val plateH = (h * 0.38f).coerceIn(50f, 200f)
            val plateLeft = lcx - plateW * 0.5f
            val plateTop = h * 0.44f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF1F2430), Color(0xFF3A4254), Color(0xFF161A23)),
                    startX = plateLeft,
                    endX = plateLeft + plateW,
                ),
                topLeft = Offset(plateLeft, plateTop),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawRoundRect(
                color = p.accent.copy(alpha = 0.55f),
                topLeft = Offset(plateLeft, plateTop),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 1.2f),
            )

            // Power LED above plate
            drawCircle(p.powerLed.copy(alpha = 0.30f), radius = 7f, center = Offset(lcx, plateTop - 14f))
            drawCircle(p.powerLed, radius = 3.2f, center = Offset(lcx, plateTop - 14f))

            // Vertical rotated nameplate text
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.rotate(-90f, lcx, plateTop + plateH * 0.5f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.White.toArgb()
                    textSize = (plateW * 0.44f).coerceIn(8f, 16f)
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    letterSpacing = 0.08f
                    textAlign = Paint.Align.CENTER
                }
                nc.drawText(p.title.uppercase(), lcx, plateTop + plateH * 0.5f + paint.textSize * 0.34f, paint)
                nc.restore()
            }

            // Diagonal rainbow / brand stripe near bottom of left pillar
            drawDiagonalBrandStripes(
                p = p,
                xStart = 10f,
                yBottom = h - 14f,
                stripeW = (leftW * 0.08f).coerceIn(4f, 9f),
                stripeH = (h * 0.08f).coerceIn(14f, 34f),
            )
        }

        // Right Side Pillar: Angled Hardware Chassis / Media Silhouette + Vertical Nameplate + Rainbow Accent
        if (rightW >= 28f) {
            val rcx = sr.right + 8f + (rightW - 8f) * 0.5f

            if (rightW >= 46f && h >= 120f) {
                val hwCenter = Offset(rcx, h * 0.25f)
                val hwSize = (minOf(rightW * 0.72f, h * 0.24f)).coerceIn(24f, 80f)
                drawHardwareSilhouetteGraphic(hwCenter, hwSize, p)
            }

            // Vertical metallic submodel badge
            val plateW = (rightW * 0.60f).coerceIn(16f, 42f)
            val plateH = (h * 0.36f).coerceIn(50f, 190f)
            val plateLeft = rcx - plateW * 0.5f
            val plateTop = h * 0.45f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF161A23), Color(0xFF333B4C), Color(0xFF1A1E28)),
                    startX = plateLeft,
                    endX = plateLeft + plateW,
                ),
                topLeft = Offset(plateLeft, plateTop),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f),
            )
            drawRoundRect(
                color = p.secondaryTrim.copy(alpha = 0.55f),
                topLeft = Offset(plateLeft, plateTop),
                size = Size(plateW, plateH),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 1.2f),
            )

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.rotate(90f, rcx, plateTop + plateH * 0.5f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color(0xFFE2E8F0).toArgb()
                    textSize = (plateW * 0.40f).coerceIn(8f, 14f)
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    letterSpacing = 0.10f
                    textAlign = Paint.Align.CENTER
                }
                nc.drawText(p.subtitle.uppercase(), rcx, plateTop + plateH * 0.5f + paint.textSize * 0.34f, paint)
                nc.restore()
            }

            drawDiagonalBrandStripes(
                p = p,
                xStart = (sr.right + 14f).coerceAtMost(w - 44f),
                yBottom = h - 14f,
                stripeW = (rightW * 0.08f).coerceIn(4f, 9f),
                stripeH = (h * 0.08f).coerceIn(14f, 34f),
            )
        }
    } else {
        // Portrait Mode: Top Marquee Header + Narrow Side Rails + Bottom Console Control Deck Strip
        val headerH = (sr.top - 6f).coerceAtLeast(18f)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF11151E), Color(0xFF232A38), Color(0xFF10131B)),
                startY = 0f,
                endY = headerH,
            ),
            topLeft = Offset.Zero,
            size = Size(w, headerH),
        )
        drawLine(p.accent, Offset(10f, headerH - 1.5f), Offset(w - 10f, headerH - 1.5f), strokeWidth = 2f)

        // Power LED & Marquee title
        val ledY = headerH * 0.52f
        drawCircle(p.powerLed.copy(alpha = 0.32f), radius = 6.5f, center = Offset(18f, ledY))
        drawCircle(p.powerLed, radius = 3f, center = Offset(18f, ledY))

        drawDiagonalBrandStripes(
            p = p,
            xStart = (w - 58f).coerceAtLeast(w * 0.65f),
            yBottom = headerH - 4f,
            stripeW = 6f,
            stripeH = (headerH * 0.58f).coerceIn(12f, 26f),
        )

        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.White.toArgb()
                textSize = (headerH * 0.38f).coerceIn(10f, 17f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.06f
                textAlign = Paint.Align.LEFT
            }
            canvas.nativeCanvas.drawText(p.title.uppercase(), 32f, ledY + paint.textSize * 0.35f, paint)
        }

        // Narrow side edge accent pinstripes
        if (sr.left > 8f) {
            drawLine(p.accent.copy(alpha = 0.7f), Offset(sr.left - 4f, sr.top), Offset(sr.left - 4f, sr.bottom), strokeWidth = 1.6f)
        }
        if (w - sr.right > 8f) {
            drawLine(p.secondaryTrim.copy(alpha = 0.7f), Offset(sr.right + 4f, sr.top), Offset(sr.right + 4f, sr.bottom), strokeWidth = 1.6f)
        }

        // Bottom Console Control Deck Strip right below viewport
        val deckTop = sr.bottom + 6f
        val deckH = (h - deckTop).coerceAtMost(56f)
        if (deckH >= 20f) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF202634), Color(0xFF121620), Color(0xFF07090E)),
                    startY = deckTop,
                    endY = deckTop + deckH,
                ),
                topLeft = Offset(0f, deckTop),
                size = Size(w, deckH),
            )
            drawLine(p.bezelOuter.copy(alpha = 0.5f), Offset(0f, deckTop), Offset(w, deckTop), strokeWidth = 1.4f)

            // Left mini joystick icon + Center subtitle badge + Right speaker slots
            val iconR = (deckH * 0.30f).coerceIn(6f, 14f)
            drawKempstonJoystickGraphic(Offset(sr.left + iconR + 10f, deckTop + deckH * 0.5f), iconR * 2f, p)
            drawHardwareSilhouetteGraphic(Offset(sr.right - iconR - 10f, deckTop + deckH * 0.5f), iconR * 2.1f, p)

            drawIntoCanvas { canvas ->
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color(0xFFCBD5E1).toArgb()
                    textSize = (deckH * 0.30f).coerceIn(8.5f, 12.5f)
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    letterSpacing = 0.10f
                    textAlign = Paint.Align.CENTER
                }
                canvas.nativeCanvas.drawText(p.subtitle.uppercase(), w * 0.5f, deckTop + deckH * 0.58f, paint)
            }
        }
    }
}

private fun DrawScope.drawStudioCrtArcadeBezel(
    p: SkinColors,
    sr: Rect,
    w: Float,
    h: Float,
    isLandscape: Boolean,
) {
    // Curved dark graphite monitor casing
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF2A2F3A), Color(0xFF14171F), Color(0xFF090B0F)),
            center = sr.center,
            radius = maxOf(w, h) * 0.85f,
        ),
    )

    // Outer recessed monitor bezel ring
    val padX = if (isLandscape) (sr.left * 0.25f).coerceIn(8f, 22f) else 10f
    val padY = if (isLandscape) 8f else (sr.top * 0.22f).coerceIn(8f, 20f)
    val monitorRect = Rect(
        left = (sr.left - padX).coerceAtLeast(4f),
        top = (sr.top - padY).coerceAtLeast(4f),
        right = (sr.right + padX).coerceAtMost(w - 4f),
        bottom = (sr.bottom + padY).coerceAtMost(h - 4f),
    )
    drawRoundRect(
        color = Color(0xFF0B0D12),
        topLeft = monitorRect.topLeft,
        size = monitorRect.size,
        cornerRadius = CornerRadius(18f, 18f),
        style = Stroke(width = 4f),
    )
    drawRoundRect(
        color = Color(0xFF475569).copy(alpha = 0.55f),
        topLeft = Offset(monitorRect.left - 2f, monitorRect.top - 2f),
        size = Size(monitorRect.width + 4f, monitorRect.height + 4f),
        cornerRadius = CornerRadius(20f, 20f),
        style = Stroke(width = 1.5f),
    )

    // Inner glass specular corner highlight
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.White.copy(alpha = 0.06f)),
            start = sr.topLeft,
            end = sr.bottomRight,
        ),
        topLeft = Offset(sr.left - 4f, sr.top - 4f),
        size = Size(sr.width + 8f, sr.height + 8f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 3.5f),
    )

    if (isLandscape) {
        val leftW = sr.left
        val rightW = w - sr.right

        // Louvered speaker grilles on left & right pillars
        if (leftW >= 30f) {
            drawSpeakerLouvers(
                left = 10f,
                top = h * 0.22f,
                width = (leftW - 24f).coerceAtLeast(12f),
                height = h * 0.42f,
                accent = p.accent,
            )
            // Power LED + CRT badge at bottom left
            val ledCenter = Offset(leftW * 0.5f, h * 0.76f)
            drawCircle(p.powerLed.copy(alpha = 0.32f), radius = 8f, center = ledCenter)
            drawCircle(p.powerLed, radius = 3.5f, center = ledCenter)
            drawIntoCanvas { canvas ->
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color(0xFFCBD5E1).toArgb()
                    textSize = (leftW * 0.14f).coerceIn(7f, 11f)
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.nativeCanvas.drawText("RGB CRT", leftW * 0.5f, h * 0.85f, paint)
            }
        }
        if (rightW >= 30f) {
            drawSpeakerLouvers(
                left = sr.right + 14f,
                top = h * 0.22f,
                width = (rightW - 24f).coerceAtLeast(12f),
                height = h * 0.42f,
                accent = p.secondaryTrim,
            )
            // Two rotary CRT control dials (V-HOLD / BRIGHT)
            val rcx = sr.right + rightW * 0.5f
            val dialR = (rightW * 0.14f).coerceIn(6f, 14f)
            for (dy in listOf(h * 0.74f, h * 0.86f)) {
                drawCircle(Color(0xFF0A0C10), radius = dialR + 2f, center = Offset(rcx, dy))
                drawCircle(Color(0xFF334155), radius = dialR, center = Offset(rcx, dy))
                drawLine(p.accent, Offset(rcx, dy), Offset(rcx + dialR * 0.6f, dy - dialR * 0.5f), strokeWidth = 2f)
            }
        }
    } else {
        // Portrait: CRT monitor top badge + bottom louvered grille bar
        val headerH = (sr.top - 4f).coerceAtLeast(16f)
        drawCircle(p.powerLed.copy(alpha = 0.30f), radius = 6f, center = Offset(20f, headerH * 0.5f))
        drawCircle(p.powerLed, radius = 2.8f, center = Offset(20f, headerH * 0.5f))
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color(0xFFE2E8F0).toArgb()
                textSize = (headerH * 0.34f).coerceIn(9f, 15f)
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                letterSpacing = 0.08f
                textAlign = Paint.Align.CENTER
            }
            canvas.nativeCanvas.drawText("${p.title.uppercase()}  CRT", w * 0.5f, headerH * 0.60f, paint)
        }

        val deckTop = sr.bottom + 8f
        val deckH = (h - deckTop).coerceAtMost(48f)
        if (deckH >= 18f) {
            drawSpeakerLouvers(
                left = sr.left + 8f,
                top = deckTop + 6f,
                width = (sr.width * 0.32f).coerceAtLeast(30f),
                height = deckH - 12f,
                accent = p.accent,
            )
            drawSpeakerLouvers(
                left = sr.right - (sr.width * 0.32f).coerceAtLeast(30f) - 8f,
                top = deckTop + 6f,
                width = (sr.width * 0.32f).coerceAtLeast(30f),
                height = deckH - 12f,
                accent = p.secondaryTrim,
            )
        }
    }
}

private fun DrawScope.drawStudioNeonPillarBezel(
    p: SkinColors,
    sr: Rect,
    w: Float,
    h: Float,
    isLandscape: Boolean,
) {
    // Deep obsidian carbon background
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF060812), Color(0xFF0B1122), Color(0xFF05070E)),
            startY = 0f,
            endY = h,
        ),
    )

    // Subtle cyber grid lines
    val gridStep = 28f
    var gx = gridStep
    while (gx < w) {
        drawLine(p.accent.copy(alpha = 0.05f), Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
        gx += gridStep
    }
    var gy = gridStep
    while (gy < h) {
        drawLine(p.secondaryTrim.copy(alpha = 0.045f), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
        gy += gridStep
    }

    // Dual neon border bloom around viewport
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.accent, p.secondaryTrim, p.accent)),
        topLeft = Offset(sr.left - 3f, sr.top - 3f),
        size = Size(sr.width + 6f, sr.height + 6f),
        cornerRadius = CornerRadius(8f, 8f),
        style = Stroke(width = 2.8f),
    )
    drawRoundRect(
        brush = Brush.linearGradient(listOf(p.accent.copy(alpha = 0.25f), p.secondaryTrim.copy(alpha = 0.25f))),
        topLeft = Offset(sr.left - 8f, sr.top - 8f),
        size = Size(sr.width + 16f, sr.height + 16f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(width = 5f),
    )

    if (isLandscape) {
        val leftW = sr.left
        val rightW = w - sr.right

        // Dual glowing vertical accent rails
        if (leftW >= 20f) {
            drawLine(p.accent, Offset(10f, 16f), Offset(10f, h - 16f), strokeWidth = 2.5f)
            drawLine(p.secondaryTrim, Offset(sr.left - 12f, 16f), Offset(sr.left - 12f, h - 16f), strokeWidth = 2f)

            // Vector diamond / Z80 prism emblem
            val cx = leftW * 0.5f
            val r = (leftW * 0.24f).coerceIn(8f, 24f)
            drawNeonPrismEmblem(Offset(cx, h * 0.22f), r, p.accent, p.secondaryTrim)

            // Vertical neon title
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.rotate(-90f, cx, h * 0.62f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = p.accent.toArgb()
                    textSize = (leftW * 0.24f).coerceIn(8f, 15f)
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    letterSpacing = 0.14f
                    textAlign = Paint.Align.CENTER
                }
                nc.drawText(p.title.uppercase(), cx, h * 0.62f + paint.textSize * 0.34f, paint)
                nc.restore()
            }
        }
        if (rightW >= 20f) {
            drawLine(p.secondaryTrim, Offset(w - 10f, 16f), Offset(w - 10f, h - 16f), strokeWidth = 2.5f)
            drawLine(p.accent, Offset(sr.right + 12f, 16f), Offset(sr.right + 12f, h - 16f), strokeWidth = 2f)

            val cx = sr.right + rightW * 0.5f
            val r = (rightW * 0.24f).coerceIn(8f, 24f)
            drawNeonPrismEmblem(Offset(cx, h * 0.22f), r, p.secondaryTrim, p.accent)

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.rotate(90f, cx, h * 0.62f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color(0xFFE2E8F0).toArgb()
                    textSize = (rightW * 0.20f).coerceIn(8f, 13f)
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    letterSpacing = 0.12f
                    textAlign = Paint.Align.CENTER
                }
                nc.drawText(p.subtitle.uppercase(), cx, h * 0.62f + paint.textSize * 0.34f, paint)
                nc.restore()
            }
        }
    } else {
        // Portrait: Neon marquee header + bottom glowing rail
        val headerH = (sr.top - 6f).coerceAtLeast(18f)
        drawNeonPrismEmblem(Offset(22f, headerH * 0.5f), (headerH * 0.28f).coerceIn(6f, 13f), p.accent, p.secondaryTrim)
        drawNeonPrismEmblem(Offset(w - 22f, headerH * 0.5f), (headerH * 0.28f).coerceIn(6f, 13f), p.secondaryTrim, p.accent)
        drawIntoCanvas { canvas ->
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.accent.toArgb()
                textSize = (headerH * 0.36f).coerceIn(10f, 16f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.12f
                textAlign = Paint.Align.CENTER
            }
            canvas.nativeCanvas.drawText(p.title.uppercase(), w * 0.5f, headerH * 0.62f, paint)
        }
        val barY = (sr.bottom + 14f).coerceAtMost(h - 8f)
        drawLine(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, p.accent, p.secondaryTrim, Color.Transparent)),
            start = Offset(12f, barY),
            end = Offset(w - 12f, barY),
            strokeWidth = 2.5f,
        )
    }
}

private fun DrawScope.drawKempstonJoystickGraphic(
    center: Offset,
    sizePx: Float,
    p: SkinColors,
) {
    val half = sizePx * 0.5f
    rotate(degrees = -12f, pivot = center) {
        // Base box
        drawRoundRect(
            color = Color(0xFF14171F),
            topLeft = Offset(center.x - half * 0.85f, center.y - half * 0.45f),
            size = Size(sizePx * 0.85f, sizePx * 0.65f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = p.bezelOuter.copy(alpha = 0.7f),
            topLeft = Offset(center.x - half * 0.85f, center.y - half * 0.45f),
            size = Size(sizePx * 0.85f, sizePx * 0.65f),
            cornerRadius = CornerRadius(6f, 6f),
            style = Stroke(width = 1.4f),
        )
        // Fire button
        drawCircle(
            color = p.secondaryTrim,
            radius = (sizePx * 0.11f).coerceAtLeast(2.5f),
            center = Offset(center.x - half * 0.42f, center.y - half * 0.15f),
        )
        // Stick shaft + ball top
        drawLine(
            color = Color(0xFF94A3B8),
            start = Offset(center.x + half * 0.08f, center.y - half * 0.12f),
            end = Offset(center.x + half * 0.08f, center.y - half * 0.75f),
            strokeWidth = (sizePx * 0.09f).coerceAtLeast(2f),
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = p.accent,
            radius = (sizePx * 0.20f).coerceAtLeast(4f),
            center = Offset(center.x + half * 0.08f, center.y - half * 0.78f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = (sizePx * 0.07f).coerceAtLeast(1.5f),
            center = Offset(center.x + half * 0.02f, center.y - half * 0.84f),
        )
    }
}

private fun DrawScope.drawHardwareSilhouetteGraphic(
    center: Offset,
    sizePx: Float,
    p: SkinColors,
) {
    val w = sizePx
    val h = sizePx * 0.62f
    rotate(degrees = 12f, pivot = center) {
        val topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f)
        drawRoundRect(
            color = Color(0xFF171B24),
            topLeft = topLeft,
            size = Size(w, h),
            cornerRadius = CornerRadius(5f, 5f),
        )
        drawRoundRect(
            color = p.bezelOuter.copy(alpha = 0.7f),
            topLeft = topLeft,
            size = Size(w, h),
            cornerRadius = CornerRadius(5f, 5f),
            style = Stroke(width = 1.4f),
        )
        // Mini keyboard rows / drive slot depending on system form
        when (p.form) {
            HardwareShellForm.CASSETTE_PLUS2 -> {
                val r = (h * 0.18f).coerceAtLeast(2.5f)
                drawCircle(Color(0xFF94A3B8), radius = r, center = Offset(center.x - w * 0.20f, center.y - h * 0.12f), style = Stroke(1.4f))
                drawCircle(Color(0xFF94A3B8), radius = r, center = Offset(center.x + w * 0.20f, center.y - h * 0.12f), style = Stroke(1.4f))
            }
            HardwareShellForm.FDD_PLUS3, HardwareShellForm.SOVIET_INDUSTRIAL, HardwareShellForm.QL_MICRODRIVE -> {
                drawRoundRect(
                    color = Color(0xFF090B10),
                    topLeft = Offset(topLeft.x + w * 0.14f, topLeft.y + h * 0.22f),
                    size = Size(w * 0.72f, (h * 0.16f).coerceAtLeast(3f)),
                    cornerRadius = CornerRadius(2f, 2f),
                )
                drawCircle(p.powerLed, radius = (h * 0.08f).coerceAtLeast(1.8f), center = Offset(topLeft.x + w * 0.80f, topLeft.y + h * 0.50f))
            }
            else -> Unit
        }
        // Keycap rows
        val keyAreaTop = topLeft.y + h * 0.54f
        val keyW = w * 0.76f
        val keyLeft = topLeft.x + w * 0.12f
        for (row in 0..2) {
            val ry = keyAreaTop + row * (h * 0.13f)
            drawLine(
                color = Color(0xFF64748B),
                start = Offset(keyLeft, ry),
                end = Offset(keyLeft + keyW, ry),
                strokeWidth = (h * 0.07f).coerceAtLeast(1.5f),
            )
        }
    }
}

private fun DrawScope.drawDiagonalBrandStripes(
    p: SkinColors,
    xStart: Float,
    yBottom: Float,
    stripeW: Float,
    stripeH: Float,
) {
    val colors = when (p.form) {
        HardwareShellForm.NEXT_PRISM -> listOf(Color(0xFF00E5FF), Color(0xFFEC4899), Color(0xFFFACC15), Color(0xFF22C55E))
        HardwareShellForm.SAM_COUPE -> listOf(Color(0xFF3B82F6), Color(0xFFEF4444), Color(0xFFFACC15))
        HardwareShellForm.SOVIET_INDUSTRIAL -> listOf(p.accent, p.secondaryTrim, Color(0xFFE2E8F0))
        else -> listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF00E5FF))
    }
    val yTop = yBottom - stripeH
    colors.forEachIndexed { idx, col ->
        val sx = xStart + idx * (stripeW + 2.5f)
        val path = Path().apply {
            moveTo(sx + stripeH * 0.35f, yTop)
            lineTo(sx + stripeH * 0.35f + stripeW, yTop)
            lineTo(sx + stripeW, yBottom)
            lineTo(sx, yBottom)
            close()
        }
        drawPath(path, col)
    }
}

private fun DrawScope.drawSpeakerLouvers(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    accent: Color,
) {
    drawRoundRect(
        color = Color(0xFF0D1017),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(5f, 5f),
    )
    val slotStep = 7f
    var y = top + 6f
    while (y < top + height - 5f) {
        drawLine(
            color = Color(0xFF334155),
            start = Offset(left + 4f, y),
            end = Offset(left + width - 4f, y),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round,
        )
        y += slotStep
    }
    drawRoundRect(
        color = accent.copy(alpha = 0.35f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(5f, 5f),
        style = Stroke(width = 1f),
    )
}

private fun DrawScope.drawNeonPrismEmblem(
    center: Offset,
    radius: Float,
    c1: Color,
    c2: Color,
) {
    val diamond = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(diamond, c1.copy(alpha = 0.20f))
    drawPath(diamond, c1, style = Stroke(width = 2f))
    drawCircle(c2, radius = radius * 0.28f, center = center)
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

        // 7. Signature Sinclair 4-Color Diagonal Rainbow Stripe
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
