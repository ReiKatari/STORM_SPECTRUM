package com.stormspectrum.emulator.ui.emulator.skin

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.StormSpectrumApplication
import com.stormspectrum.emulator.data.BezelRepository
import com.stormspectrum.emulator.model.SpectrumSystem

enum class StudioBezelStyle(val bezelAssetStyle: String? = null) {
    NONE(null),
    HARDWARE("hardware_art"),
    CRT_ARCADE("super_border"),
    NEON_PILLAR("cyber_arcade"),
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

    fun studioBezelAssetCandidates(resolvedSystem: SpectrumSystem, isLandscape: Boolean): List<String> {
        val assetStyle = bezelStyle.bezelAssetStyle ?: return emptyList()
        val platformKey = (system ?: resolvedSystem).name.lowercase()
        val suffix = if (isLandscape) "" else "_portrait"
        return listOf(
            "bezels/$platformKey/$assetStyle$suffix.webp",
            "bezels/$assetStyle$suffix.webp",
        )
    }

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

internal enum class HardwareShellForm {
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

internal data class SkinColors(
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

internal fun resolvePalette(id: SpectrumSkinId): SkinColors = when (id) {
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
internal var lastCustomBezelSystem: SpectrumSystem? = null

