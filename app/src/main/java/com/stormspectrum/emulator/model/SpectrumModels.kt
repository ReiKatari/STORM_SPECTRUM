package com.stormspectrum.emulator.model

import android.view.KeyEvent
import kotlinx.serialization.Serializable
import ru.stormgames.spectrum.NativeCore

data class SpectrumSubmodel(
    val id: Int,
    val label: String,
)

enum class SpectrumSystem(
    val sysId: Int,
    val label: String,
    val fullName: String,
    val sgwPlatformId: Int,
    val defaultSubmodel: Int,
    val submodels: List<SpectrumSubmodel>,
    val defaultWidth: Int = 320,
    val defaultHeight: Int = 240,
    val defaultFps: Float = 50.0f,
    val hasTapeDeck: Boolean = true,
    val hasDiskDrive: Boolean = false,
    val linkedGroup: String = "",
) {
    ZX_SPECTRUM(
        sysId = NativeCore.SYS_ZX_SPECTRUM,
        label = "Sinclair ZX Spectrum",
        fullName = "Sinclair ZX Spectrum",
        sgwPlatformId = 267,
        defaultSubmodel = NativeCore.MODEL_SPEC_128K,
        submodels = listOf(
            SpectrumSubmodel(NativeCore.MODEL_SPEC_16K, "ZX Spectrum 16K"),
            SpectrumSubmodel(NativeCore.MODEL_SPEC_48K, "ZX Spectrum 48K"),
            SpectrumSubmodel(NativeCore.MODEL_SPEC_48K_NTSC, "ZX Spectrum 48K+ NTSC"),
            SpectrumSubmodel(NativeCore.MODEL_SPEC_128K, "ZX Spectrum 128K"),
            SpectrumSubmodel(NativeCore.MODEL_SPEC_PLUS2, "ZX Spectrum +2"),
            SpectrumSubmodel(NativeCore.MODEL_SPEC_PLUS2A, "ZX Spectrum +2A"),
            SpectrumSubmodel(NativeCore.MODEL_SPEC_PLUS3, "ZX Spectrum +3"),
            SpectrumSubmodel(NativeCore.MODEL_SPEC_PLUS3E, "ZX Spectrum +3e"),
            SpectrumSubmodel(NativeCore.MODEL_SPEC_SE, "ZX Spectrum SE"),
            SpectrumSubmodel(NativeCore.MODEL_SPEC_TC2048, "Timex TC2048"),
            SpectrumSubmodel(NativeCore.MODEL_SPEC_TC2068, "Timex TC2068"),
            SpectrumSubmodel(NativeCore.MODEL_SPEC_TS2068, "Timex TS2068"),
            SpectrumSubmodel(NativeCore.MODEL_PENTAGON_128, "Pentagon 128K"),
            SpectrumSubmodel(NativeCore.MODEL_PENTAGON_512, "Pentagon 512K"),
            SpectrumSubmodel(NativeCore.MODEL_PENTAGON_1024, "Pentagon 1024K"),
            SpectrumSubmodel(NativeCore.MODEL_SCORPION_ZS256, "Scorpion ZS-256"),
            SpectrumSubmodel(NativeCore.MODEL_SCORPION_TURBO, "Scorpion ZS-256 Turbo+"),
            SpectrumSubmodel(NativeCore.MODEL_ATM_TURBO_1, "ATM Turbo 1"),
            SpectrumSubmodel(NativeCore.MODEL_ATM_TURBO_2, "ATM Turbo 2"),
            SpectrumSubmodel(NativeCore.MODEL_ATM_TURBO_2PLUS, "ATM Turbo 2+"),
        ),
        hasTapeDeck = true,
        hasDiskDrive = true,
    ),
    ZX_SPECTRUM_NEXT(
        sysId = NativeCore.SYS_ZX_SPECTRUM_NEXT,
        label = "Sinclair ZX Spectrum Next",
        fullName = "Sinclair ZX Spectrum Next",
        sgwPlatformId = 369,
        defaultSubmodel = NativeCore.MODEL_NEXT_ISSUE4,
        submodels = listOf(
            SpectrumSubmodel(NativeCore.MODEL_NEXT_ISSUE2, "Next Issue 2"),
            SpectrumSubmodel(NativeCore.MODEL_NEXT_ISSUE4, "Next Issue 4 (Z80N 28MHz)"),
        ),
        hasTapeDeck = true,
        hasDiskDrive = true,
    ),
    ZX80(
        sysId = NativeCore.SYS_ZX80,
        label = "Sinclair ZX80",
        fullName = "Sinclair ZX80",
        sgwPlatformId = 268,
        defaultSubmodel = NativeCore.MODEL_ZX80_16K,
        submodels = listOf(
            SpectrumSubmodel(NativeCore.MODEL_ZX80_1K, "ZX80 1K"),
            SpectrumSubmodel(NativeCore.MODEL_ZX80_16K, "ZX80 16K"),
            SpectrumSubmodel(NativeCore.MODEL_ZX80_64K, "ZX80 64K"),
        ),
        hasTapeDeck = true,
        hasDiskDrive = false,
    ),
    ZX81(
        sysId = NativeCore.SYS_ZX81,
        label = "Sinclair ZX81",
        fullName = "Sinclair ZX81",
        sgwPlatformId = 269,
        defaultSubmodel = NativeCore.MODEL_ZX81_16K,
        submodels = listOf(
            SpectrumSubmodel(NativeCore.MODEL_ZX81_1K, "ZX81 1K"),
            SpectrumSubmodel(NativeCore.MODEL_ZX81_16K, "ZX81 16K"),
            SpectrumSubmodel(NativeCore.MODEL_ZX81_64K, "ZX81 64K"),
            SpectrumSubmodel(NativeCore.MODEL_ZX81_TS1500, "Timex TS1500"),
            SpectrumSubmodel(NativeCore.MODEL_ZX81_WRX, "ZX81 WRX Hi-Res"),
        ),
        hasTapeDeck = true,
        hasDiskDrive = false,
    ),
    SINCLAIR_QL(
        sysId = NativeCore.SYS_SINCLAIR_QL,
        label = "Sinclair QL",
        fullName = "Sinclair QL",
        sgwPlatformId = 266,
        defaultSubmodel = NativeCore.MODEL_QL_640K,
        submodels = listOf(
            SpectrumSubmodel(NativeCore.MODEL_QL_128K, "Sinclair QL 128K"),
            SpectrumSubmodel(NativeCore.MODEL_QL_640K, "Sinclair QL 640K"),
            SpectrumSubmodel(NativeCore.MODEL_QL_4MB, "Sinclair QL 4MB"),
        ),
        defaultWidth = 512,
        defaultHeight = 256,
        hasTapeDeck = false,
        hasDiskDrive = true,
    ),
    SAM_COUPE(
        sysId = NativeCore.SYS_SAM_COUPE,
        label = "MGT SAM Coupe",
        fullName = "MGT SAM Coupe",
        sgwPlatformId = 730,
        defaultSubmodel = NativeCore.MODEL_SAM_512K,
        submodels = listOf(
            SpectrumSubmodel(NativeCore.MODEL_SAM_256K, "SAM Coupe 256K"),
            SpectrumSubmodel(NativeCore.MODEL_SAM_512K, "SAM Coupe 512K"),
        ),
        defaultWidth = 544,
        defaultHeight = 240,
        hasTapeDeck = true,
        hasDiskDrive = true,
    ),
    JUPITER_ACE(
        sysId = NativeCore.SYS_JUPITER_ACE,
        label = "Jupiter Ace",
        fullName = "Jupiter Ace",
        sgwPlatformId = 119,
        defaultSubmodel = NativeCore.MODEL_ACE_19K,
        submodels = listOf(
            SpectrumSubmodel(NativeCore.MODEL_ACE_3K, "Jupiter Ace 3K"),
            SpectrumSubmodel(NativeCore.MODEL_ACE_19K, "Jupiter Ace 19K"),
            SpectrumSubmodel(NativeCore.MODEL_ACE_51K, "Jupiter Ace 51K"),
        ),
        hasTapeDeck = true,
        hasDiskDrive = false,
    );

    fun findSubmodel(id: Int): SpectrumSubmodel =
        submodels.firstOrNull { it.id == id } ?: submodels.first()

    companion object {
        fun fromSysId(sysId: Int): SpectrumSystem = when (sysId) {
            NativeCore.SYS_PENTAGON,
            NativeCore.SYS_SCORPION,
            NativeCore.SYS_ATM_TURBO -> ZX_SPECTRUM
            else -> entries.firstOrNull { it.sysId == sysId } ?: ZX_SPECTRUM
        }

        fun fromSgwPlatformId(platformId: Int): SpectrumSystem? =
            entries.firstOrNull { it.sgwPlatformId == platformId }
    }
}

enum class RomFilter(
    val sysId: Int? = null,
    val linkedGroup: String? = null,
) {
    ALL,
    FAVORITES,
    RECENTLY_PLAYED,
    UNPLAYED,
    HAS_SAVES,
    ZX_SPECTRUM(NativeCore.SYS_ZX_SPECTRUM, "zx_spectrum_family"),
    PENTAGON(NativeCore.SYS_PENTAGON, "zx_spectrum_family"),
    SCORPION(NativeCore.SYS_SCORPION, "zx_spectrum_family"),
    ATM_TURBO(NativeCore.SYS_ATM_TURBO, "zx_spectrum_family"),
    ZX_SPECTRUM_NEXT(NativeCore.SYS_ZX_SPECTRUM_NEXT),
    ZX80(NativeCore.SYS_ZX80),
    ZX81(NativeCore.SYS_ZX81),
    SINCLAIR_QL(NativeCore.SYS_SINCLAIR_QL),
    SAM_COUPE(NativeCore.SYS_SAM_COUPE),
    JUPITER_ACE(NativeCore.SYS_JUPITER_ACE),
    RUS_TRANSLATIONS,
    RETRO_ACHIEVEMENTS;

    fun matchesRom(rom: RomEntry): Boolean {
        if (linkedGroup == "zx_spectrum_family") {
            return rom.systemId == NativeCore.SYS_ZX_SPECTRUM ||
                rom.systemId == NativeCore.SYS_PENTAGON ||
                rom.systemId == NativeCore.SYS_SCORPION ||
                rom.systemId == NativeCore.SYS_ATM_TURBO
        }
        return sysId != null && rom.systemId == sysId
    }
}

enum class RomSortMode {
    TITLE,
    RECENT,
    PLATFORM,
    PLAY_TIME,
}

enum class RomViewMode {
    GRID,
    LIST,
}

enum class SpectrumJoystickMode(val id: Int) {
    AUTO(0),
    KEMPSTON(1),
    SINCLAIR_1(2),
    SINCLAIR_2(3),
    CURSOR(4),
    QAOP_SPACE(5),
    ZX_KM_ENTER(6);

    companion object {
        fun fromId(id: Int): SpectrumJoystickMode =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class RightStickMode(val id: Int) {
    KEMPSTON(0),
    SINCLAIR_1(1),
    SINCLAIR_2(2),
    CURSOR(3),
    MOUSE(4),
    CUSTOM_KEYS(5);

    companion object {
        fun fromId(id: Int): RightStickMode =
            entries.firstOrNull { it.id == id } ?: KEMPSTON
    }
}

enum class OverlayLayoutPreset(val key: String) {
    CLASSIC_ARCADE("classic_arcade"),
    WIDE_GRIP("wide_grip"),
    COMPACT_MINIMAL("compact_minimal"),
    FLOATING_GLASS("floating_glass"),
    CUSTOM("custom");

    companion object {
        fun fromKey(key: String?): OverlayLayoutPreset =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CLASSIC_ARCADE
    }
}

@Serializable
data class CustomControlPos(
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float = 1.0f,
    val alpha: Float = 1.0f,
)

@Serializable
data class OrientationControlsLayout(
    val dpadPos: CustomControlPos,
    val fireClusterPos: CustomControlPos,
    val btnFire1Pos: CustomControlPos,
    val btnFire2Pos: CustomControlPos,
    val enterPos: CustomControlPos,
    val spacePos: CustomControlPos,
    val keyboardTogglePos: CustomControlPos,
    val tapeQuickPos: CustomControlPos,
    val menuBtnPos: CustomControlPos,
    val rewindBtnPos: CustomControlPos,
    val fastForwardBtnPos: CustomControlPos,
    val quickSaveBtnPos: CustomControlPos,
    val quickLoadBtnPos: CustomControlPos,
    val btnJumpPos: CustomControlPos = CustomControlPos(0.500f, 0.515f, 1.0f),
    val btnTurboPos: CustomControlPos = CustomControlPos(0.500f, 0.655f, 1.0f),
    val screenshotBtnPos: CustomControlPos = CustomControlPos(0.900f, 0.055f, 1.0f),
    val rightStickPos: CustomControlPos = CustomControlPos(0.500f, 0.875f, 0.72f),
) {
    companion object {
        fun defaultPortrait(system: SpectrumSystem = SpectrumSystem.ZX_SPECTRUM): OrientationControlsLayout {
            val qy = 0.055f
            val base = OrientationControlsLayout(
                dpadPos = CustomControlPos(0.190f, 0.705f, 1.0f),
                fireClusterPos = CustomControlPos(0.810f, 0.705f, 1.0f),
                btnFire1Pos = CustomControlPos(0.900f, 0.665f, 1.0f),
                btnFire2Pos = CustomControlPos(0.690f, 0.750f, 1.0f),
                enterPos = CustomControlPos(0.800f, 0.945f, 1.0f),
                spacePos = CustomControlPos(0.200f, 0.945f, 1.0f),
                keyboardTogglePos = CustomControlPos(0.185f, 0.515f, 1.0f),
                tapeQuickPos = CustomControlPos(0.815f, 0.515f, 1.0f),
                rewindBtnPos = CustomControlPos(0.100f, qy, 1.0f),
                fastForwardBtnPos = CustomControlPos(0.260f, qy, 1.0f),
                menuBtnPos = CustomControlPos(0.420f, qy, 1.0f),
                quickSaveBtnPos = CustomControlPos(0.580f, qy, 1.0f),
                quickLoadBtnPos = CustomControlPos(0.740f, qy, 1.0f),
                btnJumpPos = CustomControlPos(0.500f, 0.515f, 1.0f),
                btnTurboPos = CustomControlPos(0.500f, 0.655f, 1.0f),
                screenshotBtnPos = CustomControlPos(0.900f, qy, 1.0f),
                rightStickPos = CustomControlPos(0.500f, 0.875f, 0.72f),
            )
            return when (system) {
                SpectrumSystem.SINCLAIR_QL -> base.copy(
                    btnFire1Pos = CustomControlPos(0.675f, 0.525f, 0.90f),
                    btnFire2Pos = CustomControlPos(0.880f, 0.525f, 0.90f),
                    rightStickPos = CustomControlPos(0.790f, 0.725f, 0.90f),
                    dpadPos = CustomControlPos(0.205f, 0.725f, 0.95f),
                    keyboardTogglePos = CustomControlPos(0.210f, 0.525f, 1.0f),
                )
                SpectrumSystem.ZX80, SpectrumSystem.ZX81 -> base.copy(
                    keyboardTogglePos = CustomControlPos(0.200f, 0.515f, 1.0f),
                    tapeQuickPos = CustomControlPos(0.800f, 0.515f, 1.0f),
                )
                SpectrumSystem.JUPITER_ACE -> base.copy(
                    keyboardTogglePos = CustomControlPos(0.195f, 0.515f, 1.0f),
                    tapeQuickPos = CustomControlPos(0.805f, 0.515f, 1.0f),
                )
                SpectrumSystem.SAM_COUPE -> base.copy(
                    keyboardTogglePos = CustomControlPos(0.190f, 0.515f, 1.0f),
                    btnJumpPos = CustomControlPos(0.810f, 0.515f, 1.0f),
                )
                SpectrumSystem.ZX_SPECTRUM_NEXT -> base.copy(
                    btnJumpPos = CustomControlPos(0.500f, 0.515f, 1.0f),
                )
                SpectrumSystem.ZX_SPECTRUM -> base
            }
        }

        fun defaultLandscape(system: SpectrumSystem = SpectrumSystem.ZX_SPECTRUM): OrientationControlsLayout {
            val qy = 0.068f
            val base = OrientationControlsLayout(
                dpadPos = CustomControlPos(0.095f, 0.600f, 1.0f),
                fireClusterPos = CustomControlPos(0.905f, 0.610f, 1.0f),
                btnFire1Pos = CustomControlPos(0.950f, 0.525f, 1.0f),
                btnFire2Pos = CustomControlPos(0.840f, 0.690f, 1.0f),
                enterPos = CustomControlPos(0.905f, 0.905f, 1.0f),
                spacePos = CustomControlPos(0.095f, 0.905f, 1.0f),
                keyboardTogglePos = CustomControlPos(0.100f, 0.300f, 1.0f),
                tapeQuickPos = CustomControlPos(0.900f, 0.285f, 1.0f),
                menuBtnPos = CustomControlPos(0.055f, qy, 1.0f),
                rewindBtnPos = CustomControlPos(0.120f, qy, 1.0f),
                fastForwardBtnPos = CustomControlPos(0.185f, qy, 1.0f),
                quickSaveBtnPos = CustomControlPos(0.880f, qy, 1.0f),
                quickLoadBtnPos = CustomControlPos(0.945f, qy, 1.0f),
                btnJumpPos = CustomControlPos(0.840f, 0.460f, 1.0f),
                btnTurboPos = CustomControlPos(0.765f, 0.855f, 1.0f),
                screenshotBtnPos = CustomControlPos(0.815f, qy, 1.0f),
                rightStickPos = CustomControlPos(0.230f, 0.790f, 0.68f),
            )
            return when (system) {
                SpectrumSystem.SINCLAIR_QL -> base.copy(
                    btnFire1Pos = CustomControlPos(0.845f, 0.310f, 0.90f),
                    btnFire2Pos = CustomControlPos(0.945f, 0.310f, 0.90f),
                    rightStickPos = CustomControlPos(0.895f, 0.600f, 0.86f),
                    dpadPos = CustomControlPos(0.095f, 0.600f, 0.95f),
                    keyboardTogglePos = CustomControlPos(0.100f, 0.300f, 1.0f),
                )
                SpectrumSystem.SAM_COUPE -> base.copy(
                    btnJumpPos = CustomControlPos(0.900f, 0.310f, 0.95f),
                )
                SpectrumSystem.ZX_SPECTRUM_NEXT,
                SpectrumSystem.ZX80,
                SpectrumSystem.ZX81,
                SpectrumSystem.JUPITER_ACE,
                SpectrumSystem.ZX_SPECTRUM -> base
            }
        }
    }
}

@Serializable
data class ScreenRectConfig(
    val useCustom: Boolean = false,
    val screenPreset: Int = 0, // 0=Inside 3D Skin, 1=Max Aspect Fit, 2=Fullscreen Edge-to-Edge, 3=Integer Pixel-Perfect, 4=Free Custom
    val hideSkinInFullscreen: Boolean = true,
    val centerX: Float = 0.50f,
    val centerY: Float = 0.32f,
    val widthFraction: Float = 0.94f,
    val heightFraction: Float = 0.46f,
    val aspectMode: Int = 0,
    val rotationDeg: Int = 0,
    val visible: Boolean = true,
)

@Serializable
data class SystemOverlayProfile(
    val layoutVersion: Int = 4,
    val layoutPreset: String = OverlayLayoutPreset.CLASSIC_ARCADE.key,
    val buttonStyle: String = "storm_neon",
    val customAccentColorHex: String = "",
    val stickStyle: String = "classic",
    val hotkeyStyle: String = "circle",
    val buttonIconOverrides: Map<String, String> = emptyMap(),
    val uiThemeKey: String = "",
    val shaderOverlay: Int = NativeCore.FILTER_NEAREST,
    val retroArchShaderPath: String = "",
    val opacityPercent: Int = 78,
    val scalePercent: Int = 100,
    val hapticsEnabled: Boolean = true,
    val showQuickStrip: Boolean = true,
    val showMenuBtn: Boolean = true,
    val showRewindBtn: Boolean = true,
    val showFastForwardBtn: Boolean = true,
    val showQuickSaveBtn: Boolean = true,
    val showQuickLoadBtn: Boolean = true,
    val showKeyboardBtn: Boolean = true,
    val showTapeBtn: Boolean = true,
    val showDpad: Boolean = true,
    val showFire1Btn: Boolean = true,
    val showFire2Btn: Boolean = true,
    val showSpaceBtn: Boolean = true,
    val showEnterBtn: Boolean = true,
    val separateFireButtons: Boolean = false,
    val fireSpacingPercent: Int = 150,
    val useAnalogStick: Boolean = false,
    val swapDpadAndStick: Boolean = false,
    val showRightStick: Boolean = false,
    val rightStickMode: Int = RightStickMode.KEMPSTON.id,
    val rightStickUpVkey: Int = NativeCore.VKEY_Q,
    val rightStickDownVkey: Int = NativeCore.VKEY_A,
    val rightStickLeftVkey: Int = NativeCore.VKEY_O,
    val rightStickRightVkey: Int = NativeCore.VKEY_P,
    val joystickProtocol: Int = 0,
    val turboFireEnabled: Boolean = false,
    val showJumpBtn: Boolean = false,
    val showTurboBtn: Boolean = false,
    val showScreenshotBtn: Boolean = true,
    val fastForwardHoldMode: Boolean = false,
    val portraitScreen: ScreenRectConfig = ScreenRectConfig(
        useCustom = false, screenPreset = 0, hideSkinInFullscreen = true, centerX = 0.50f, centerY = 0.275f, widthFraction = 0.96f, heightFraction = 0.40f, aspectMode = 0, rotationDeg = 0, visible = true,
    ),
    val landscapeScreen: ScreenRectConfig = ScreenRectConfig(
        useCustom = false, screenPreset = 0, hideSkinInFullscreen = true, centerX = 0.50f, centerY = 0.50f, widthFraction = 0.60f, heightFraction = 0.92f, aspectMode = 0, rotationDeg = 0, visible = true,
    ),
    val portraitControls: OrientationControlsLayout = OrientationControlsLayout.defaultPortrait(),
    val landscapeControls: OrientationControlsLayout = OrientationControlsLayout.defaultLandscape(),
)

@Serializable
data class CheatItem(
    val id: String,
    val name: String,
    val code: String,
    val enabled: Boolean = true,
)

private val YEAR_TAG_REGEX = Regex("""\s*[\(\[]\s*(?:19|20)\d{2}\b.*""")
private val BRACKET_TAG_REGEX = Regex("""\s*[\(\[].*""")

@Serializable
data class RomEntry(
    val uriString: String,
    val fileName: String,
    val internalTitle: String,
    val systemId: Int,
    val submodelOverride: Int = NativeCore.MODEL_AUTO,
    val region: String = "World",
    val crc32: Long = 0L,
    val md5: String = "",
    val romSize: Long = 0L,
    val isFavorite: Boolean = false,
    val softPatchUri: String = "",
    val customName: String = "",
    val lastPlayedEpochMs: Long = 0L,
    val totalPlaySeconds: Long = 0L,
) {
    val spectrumSystem: SpectrumSystem get() = SpectrumSystem.fromSysId(systemId)

    val platformLabel: String
        get() {
            if (systemId == NativeCore.SYS_PENTAGON) return "Pentagon 128"
            if (systemId == NativeCore.SYS_SCORPION) return "Scorpion ZS-256"
            if (systemId == NativeCore.SYS_ATM_TURBO) return "ATM Turbo"
            if (systemId == NativeCore.SYS_ZX_SPECTRUM) {
                when (submodelOverride) {
                    NativeCore.MODEL_PENTAGON_128,
                    NativeCore.MODEL_PENTAGON_512,
                    NativeCore.MODEL_PENTAGON_1024 -> return "Pentagon 128"
                    NativeCore.MODEL_SCORPION_ZS256,
                    NativeCore.MODEL_SCORPION_TURBO -> return "Scorpion ZS-256"
                    NativeCore.MODEL_ATM_TURBO_1,
                    NativeCore.MODEL_ATM_TURBO_2,
                    NativeCore.MODEL_ATM_TURBO_2PLUS -> return "ATM Turbo"
                }
            }
            return spectrumSystem.fullName
        }

    val fileExtension: String get() {
        val ext = fileName.substringAfterLast('.', "").trim()
        return if (ext.isNotBlank() && ext.length <= 8) ".${ext.uppercase()}" else "-"
    }

    val displayTitle: String get() {
        val base = fileName.substringBeforeLast('.').replace('_', ' ').replace(Regex("""\s+"""), " ").trim()
        return if (base.isNotBlank()) base else internalTitle.ifBlank { fileName.replace('_', ' ') }
    }

    val cleanTitleBeforeYear: String get() {
        val raw = displayTitle
        val yearMatch = YEAR_TAG_REGEX.find(raw)
        val cut = if (yearMatch != null) {
            raw.substring(0, yearMatch.range.first)
        } else {
            raw.replace(BRACKET_TAG_REGEX, "")
        }
        val trimmed = cut.trim().trimEnd('-', '_').trim()
        return trimmed.ifBlank { raw }
    }

    fun formattedTitle(useInternalTitle: Boolean): String =
        customName.trim().ifBlank {
            if (useInternalTitle && internalTitle.isNotBlank()) internalTitle else displayTitle
        }

    val isTapeMedia: Boolean get() = fileExtension.lowercase() in setOf(".tap", ".tzx", ".pzx", ".o", ".80", ".p", ".81", ".p81", ".t81")
    val isDiskMedia: Boolean get() = fileExtension.lowercase() in setOf(".dsk", ".trd", ".scl", ".fdi", ".mgt", ".sad", ".sbt", ".mdv")
    val isSnapshotMedia: Boolean get() = fileExtension.lowercase() in setOf(".z80", ".sna", ".szx", ".nex", ".snx")
}

@Serializable
data class SpectrumCoreConfig(
    val activeSystem: Int = NativeCore.SYS_ZX_SPECTRUM,
    val activeSubmodel: Int = NativeCore.MODEL_SPEC_128K,
    val jitMode: Int = NativeCore.JIT_AUTO,
    val compilerProfile: String = "",
    val cpuTurboMhz: Int = 0, // 0 = Native, 7 / 14 / 28 / 56
    val joystickType: Int = NativeCore.JOY_TYPE_KEMPSTON,
    val borderMode: Int = 1, // 0 = None, 1 = Normal, 2 = Full Overscan
    val paletteMode: Int = NativeCore.PALETTE_RGB_ACCURATE,
    val videoFilter: Int = NativeCore.FILTER_CRT_SCANLINES,
    val aspectMode: Int = 0, // 0 = Fit Aspect, 1 = Integer, 2 = Stretch
    val ayEnabled: Boolean = true,
    val ayStereoMode: Int = NativeCore.AY_STEREO_ABC, // 0 = ABC, 1 = ACB, 2 = None/Mono
    val turbosoundEnabled: Boolean = true,
    val covoxEnabled: Boolean = true,
    val audioHighpassMode: Int = NativeCore.HIGHPASS_REMOVE_DC,
    val audioInterpMode: Int = NativeCore.INTERP_HERMITE,
    val beeperVolume: Float = 1.0f,
    val ayVolume: Float = 1.0f,
    val masterVolume: Float = 1.0f,
    val audioMuted: Boolean = false,
    val dynamicRateControl: Boolean = true,
    val tapeFastLoad: Boolean = true,
    val tapeAutoPlay: Boolean = true,
    val runAheadFrames: Int = 0,
    val rewindEnabled: Boolean = true,
    val rewindBufferMb: Int = 16,
    val rewindInterval: Int = 1,
    val biosDir: String = "",
    val fastForwardMultiplier: Float = 2.0f,
    val showBootSplash: Boolean = false,

    // Cover & Badge toggles
    val showLibretroCovers: Boolean = true,
    val showRaCovers: Boolean = false,
    val showPlatformBadge: Boolean = true,
    val showRegionBadge: Boolean = true,
    val showHardwareBadges: Boolean = true,
    val showRaBadge: Boolean = true,
    val romDisplayNameMode: Int = 0,

    // Graphics, Vulkan, Resolution & Device Optimization
    val graphicsBackend: Int = 1, // 0 = OpenGL, 1 = Vulkan (default with safe OpenGL fallback)
    val customVulkanDriverPath: String = "",
    val optimizationProfile: Int = -1, // -1=Auto, 0=Lite, 1=Balanced, 2=Performance, 3=High Accuracy

    // App language, Orientation, Pause Menu, Auto-Update
    val appLanguage: String = "system",
    val appOrientation: String = "auto",
    val extendedPauseMenu: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val updateChannel: String = "stable",
    val updateSourcePref: String = "auto",
    val autoCheckGameUpdates: Boolean = true,

    // Extended Video, Audio, Save & UI Customization (STORM DS 2.2.0 parity)
    val resolutionScale: Int = 1,
    val fsrEnabled: Boolean = false,
    val fsrQualityMode: Int = 1,
    val fsrSharpness: Int = 65,
    val frameGenEnabled: Boolean = false,
    val depth3dMode: Int = 0,
    val depth3dStrength: Int = 50,
    val frameskip: Int = 0,
    val audioLatency: Int = 1,
    val muteOnFastForward: Boolean = false,
    val autoSaveIntervalSec: Int = 60,
    val autoSaveOnExit: Boolean = true,
    val autoLoadOnStart: Boolean = false,
    val cardStyle: String = "3d_boxart",
    val showModBadge: Boolean = true,
    val accentColorKey: String = "storm_green",
    val showConsoleSkin: Boolean = false,
    val showTouchControls: Boolean = true,
    val hideTouchOnGamepad: Boolean = true,
    val keepHotkeysOnGamepad: Boolean = false,
    val fastForwardMode: String = "toggle",
    val screenViewLocked: Boolean = false,
)

@Serializable
data class PerGameSpectrumConfig(
    val submodelOverride: Int? = null,
    val jitMode: Int? = null,
    val cpuTurboMhz: Int? = null,
    val joystickType: Int? = null,
    val borderMode: Int? = null,
    val paletteMode: Int? = null,
    val videoFilter: Int? = null,
    val aspectMode: Int? = null,
    val resolutionScale: Int? = null,
    val fsrEnabled: Boolean? = null,
    val fsrQualityMode: Int? = null,
    val fsrSharpness: Int? = null,
    val frameGenEnabled: Boolean? = null,
    val depth3dMode: Int? = null,
    val depth3dStrength: Int? = null,
    val frameskip: Int? = null,
    val runAheadFrames: Int? = null,
    val rewindEnabled: Boolean? = null,
    val tapeFastLoad: Boolean? = null,
    val ayEnabled: Boolean? = null,
    val ayStereoMode: Int? = null,
    val turbosoundEnabled: Boolean? = null,
    val covoxEnabled: Boolean? = null,
    val audioMuted: Boolean? = null,
    val masterVolume: Float? = null,
    val customSlangpPath: String? = null,
    val skinKey: String? = null,
) {
    fun hasCustomOverrides(): Boolean =
        submodelOverride != null ||
            jitMode != null ||
            cpuTurboMhz != null ||
            joystickType != null ||
            borderMode != null ||
            paletteMode != null ||
            videoFilter != null ||
            aspectMode != null ||
            resolutionScale != null ||
            fsrEnabled != null ||
            fsrQualityMode != null ||
            fsrSharpness != null ||
            frameGenEnabled != null ||
            depth3dMode != null ||
            depth3dStrength != null ||
            frameskip != null ||
            runAheadFrames != null ||
            rewindEnabled != null ||
            tapeFastLoad != null ||
            ayEnabled != null ||
            ayStereoMode != null ||
            turbosoundEnabled != null ||
            covoxEnabled != null ||
            audioMuted != null ||
            masterVolume != null ||
            !customSlangpPath.isNullOrBlank() ||
            !skinKey.isNullOrBlank()
}

@Serializable
data class PlayStatsSnapshot(
    val totalPlaySeconds: Long = 0L,
    val totalSessions: Int = 0,
    val lastPlayedEpochMs: Long = 0L,
    val perRomPlaySeconds: Map<String, Long> = emptyMap(),
    val perSystemPlaySeconds: Map<Int, Long> = emptyMap(),
)

enum class PhysicalAction(val defaultKeyCode: Int, val coreJoyMask: Int = 0) {
    UP(KeyEvent.KEYCODE_DPAD_UP, NativeCore.JOY_UP),
    DOWN(KeyEvent.KEYCODE_DPAD_DOWN, NativeCore.JOY_DOWN),
    LEFT(KeyEvent.KEYCODE_DPAD_LEFT, NativeCore.JOY_LEFT),
    RIGHT(KeyEvent.KEYCODE_DPAD_RIGHT, NativeCore.JOY_RIGHT),
    FIRE1(KeyEvent.KEYCODE_BUTTON_A, NativeCore.JOY_FIRE1),
    FIRE2(KeyEvent.KEYCODE_BUTTON_B, NativeCore.JOY_FIRE2),
    FIRE3(KeyEvent.KEYCODE_BUTTON_X, NativeCore.JOY_FIRE3),
    ENTER(KeyEvent.KEYCODE_BUTTON_START),
    SPACE(KeyEvent.KEYCODE_BUTTON_SELECT),
    KEYBOARD(KeyEvent.KEYCODE_BUTTON_L1),
    TAPE_TOGGLE(KeyEvent.KEYCODE_BUTTON_R1),
    FAST_FORWARD(KeyEvent.KEYCODE_BUTTON_R2),
    REWIND(KeyEvent.KEYCODE_BUTTON_L2),
    QUICK_SAVE(KeyEvent.KEYCODE_BUTTON_Y),
    QUICK_LOAD(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE),
    HOLD_FAST_FORWARD(KeyEvent.KEYCODE_BUTTON_THUMBR),
    OPEN_MENU(KeyEvent.KEYCODE_BUTTON_MODE),
}
