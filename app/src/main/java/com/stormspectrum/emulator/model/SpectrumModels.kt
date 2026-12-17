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
    val isArcadePlatform: Boolean = false,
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
    ZX_KM_ENTER(6),
    FULLER(7),
    CUSTOM_KEYS(8);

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
    val isCloudSgw: Boolean = false,
    val sgwGameId: Int = 0,
    val sgwReleaseId: Int = 0,
    val sgwDownloadUrl: String = "",
    val sgwFallbackUrls: List<String> = emptyList(),
    val sgwCoverUrl: String? = null,
    val sgwFileName: String = "",
    val sgwIsStormTeam: Boolean = false,
    val sgwTranslator: String = "",
    val sgwVersion: String = "",
    val sgwFileSizeBytes: Long = 0L,
    val sgwHasTranslation: Boolean = false,
    val stagedLocalPath: String = "",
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
data class PlayStatsSnapshot(
    val totalPlaySeconds: Long = 0L,
    val totalSessions: Int = 0,
    val lastPlayedEpochMs: Long = 0L,
    val perRomPlaySeconds: Map<String, Long> = emptyMap(),
    val perSystemPlaySeconds: Map<Int, Long> = emptyMap(),
)

object GamepadAxisBinding {
    const val AXIS_FLAG: Int = 0x40000000
    const val NEGATIVE_FLAG: Int = 0x20000000
    private const val AXIS_MASK: Int = 0x0000FFFF

    const val CAPTURE_THRESHOLD: Float = 0.50f
    const val PRESS_THRESHOLD: Float = 0.45f
    const val RELEASE_THRESHOLD: Float = 0.30f

    val CANDIDATE_AXES: IntArray = intArrayOf(
        android.view.MotionEvent.AXIS_Z,
        android.view.MotionEvent.AXIS_RZ,
        android.view.MotionEvent.AXIS_RX,
        android.view.MotionEvent.AXIS_RY,
        android.view.MotionEvent.AXIS_X,
        android.view.MotionEvent.AXIS_Y,
        android.view.MotionEvent.AXIS_HAT_X,
        android.view.MotionEvent.AXIS_HAT_Y,
        android.view.MotionEvent.AXIS_LTRIGGER,
        android.view.MotionEvent.AXIS_RTRIGGER,
        android.view.MotionEvent.AXIS_BRAKE,
        android.view.MotionEvent.AXIS_GAS,
    )

    fun encode(axis: Int, positive: Boolean): Int {
        val sign = if (positive) 0 else NEGATIVE_FLAG
        return AXIS_FLAG or sign or (axis and AXIS_MASK)
    }

    fun isAxis(code: Int): Boolean = code != 0 && (code and AXIS_FLAG) != 0
    fun axisCode(code: Int): Int = code and AXIS_MASK
    fun isPositive(code: Int): Boolean = (code and NEGATIVE_FLAG) == 0

    fun isTriggerAxis(axis: Int): Boolean =
        axis == android.view.MotionEvent.AXIS_LTRIGGER ||
            axis == android.view.MotionEvent.AXIS_RTRIGGER ||
            axis == android.view.MotionEvent.AXIS_BRAKE ||
            axis == android.view.MotionEvent.AXIS_GAS

    fun readAxisDeflection(
        axis: Int,
        rawValue: Float,
        isPositive: Boolean,
        rangeMin: Float = 0f,
        rangeMax: Float = 1f,
    ): Float {
        return if (isTriggerAxis(axis)) {
            val span = rangeMax - rangeMin
            val norm = if (rangeMin < -0.1f && span > 0.1f) {
                ((rawValue - rangeMin) / span).coerceIn(0f, 1f)
            } else {
                rawValue.coerceIn(0f, 1f)
            }
            if (isPositive) norm else 0f
        } else {
            if (isPositive) rawValue else -rawValue
        }
    }

    fun nextHysteresisState(currentlyActive: Boolean, deflection: Float): Boolean =
        if (currentlyActive) deflection >= RELEASE_THRESHOLD else deflection >= PRESS_THRESHOLD

    fun detectCapture(
        deviceId: Int,
        baselines: MutableMap<Pair<Int, Int>, Float>,
        axisValues: (Int) -> Float,
        rangeMinProvider: (Int) -> Float = { 0f },
    ): Int? {
        for (axis in CANDIDATE_AXES) {
            val current = axisValues(axis)
            val key = deviceId to axis
            val isTrig = isTriggerAxis(axis)
            val baseline = baselines[key]
            if (baseline == null) {
                val rMin = rangeMinProvider(axis)
                val inferredRest = when {
                    isTrig && current < -0.5f -> if (rMin < -0.5f) rMin else -1.0f
                    isTrig && current <= 0.25f -> current
                    !isTrig && kotlin.math.abs(current) < 0.25f -> current
                    else -> 0.0f
                }
                baselines[key] = inferredRest
                val delta = current - inferredRest
                val triggered = if (isTrig) delta >= CAPTURE_THRESHOLD else kotlin.math.abs(delta) >= CAPTURE_THRESHOLD
                if (triggered) {
                    return encode(axis, isTrig || delta >= 0f)
                }
            } else {
                val delta = current - baseline
                val triggered = if (isTrig) delta >= CAPTURE_THRESHOLD else kotlin.math.abs(delta) >= CAPTURE_THRESHOLD
                if (triggered) {
                    return encode(axis, isTrig || delta >= 0f)
                }
            }
        }
        return null
    }

    fun label(code: Int): String {
        if (!isAxis(code)) return ""
        val axis = axisCode(code)
        val pos = isPositive(code)
        return when (axis) {
            android.view.MotionEvent.AXIS_Z -> if (pos) "RS ->" else "RS <-"
            android.view.MotionEvent.AXIS_RZ -> if (pos) "RS Down" else "RS Up"
            android.view.MotionEvent.AXIS_RX -> if (pos) "RX ->" else "RX <-"
            android.view.MotionEvent.AXIS_RY -> if (pos) "RY Down" else "RY Up"
            android.view.MotionEvent.AXIS_X -> if (pos) "LS ->" else "LS <-"
            android.view.MotionEvent.AXIS_Y -> if (pos) "LS Down" else "LS Up"
            android.view.MotionEvent.AXIS_HAT_X -> if (pos) "HAT ->" else "HAT <-"
            android.view.MotionEvent.AXIS_HAT_Y -> if (pos) "HAT Down" else "HAT Up"
            android.view.MotionEvent.AXIS_LTRIGGER,
            android.view.MotionEvent.AXIS_BRAKE -> "LT"
            android.view.MotionEvent.AXIS_RTRIGGER,
            android.view.MotionEvent.AXIS_GAS -> "RT"
            else -> {
                val raw = runCatching { android.view.MotionEvent.axisToString(axis) }.getOrNull()
                    ?.takeIf { it.isNotBlank() && !it.startsWith("0x") }
                    ?: "AXIS_$axis"
                val name = raw.removePrefix("AXIS_")
                if (pos) "$name +" else "$name -"
            }
        }
    }

    fun formatAxisChip(code: Int): String = label(code)
}

enum class SpectrumBackAction {
    CLOSE_TAPE_DECK,
    DISMISS_MULTIPLAYER_DIALOG,
    DISMISS_HARDCORE_CONFIRM,
    DISMISS_RA_LOGIN,
    DISMISS_MAGIC_STUDIO,
    DISMISS_OVERLAY_DIALOG,
    DISMISS_SKINS_DIALOG,
    CLOSE_KEYBOARD,
    RESUME_GAMEPLAY,
    OPEN_PAUSE_MENU,
}

object SpectrumBackNavigation {
    fun resolve(
        tapeDeckOpen: Boolean,
        hardcoreConfirmOpen: Boolean,
        raLoginOpen: Boolean,
        magicStudioOpen: Boolean,
        overlayDialogOpen: Boolean,
        skinsDialogOpen: Boolean,
        keyboardOpen: Boolean,
        pauseMenuOpen: Boolean,
        multiplayerOpen: Boolean = false,
    ): SpectrumBackAction = when {
        tapeDeckOpen -> SpectrumBackAction.CLOSE_TAPE_DECK
        multiplayerOpen -> SpectrumBackAction.DISMISS_MULTIPLAYER_DIALOG
        hardcoreConfirmOpen -> SpectrumBackAction.DISMISS_HARDCORE_CONFIRM
        raLoginOpen -> SpectrumBackAction.DISMISS_RA_LOGIN
        magicStudioOpen -> SpectrumBackAction.DISMISS_MAGIC_STUDIO
        overlayDialogOpen -> SpectrumBackAction.DISMISS_OVERLAY_DIALOG
        skinsDialogOpen -> SpectrumBackAction.DISMISS_SKINS_DIALOG
        keyboardOpen -> SpectrumBackAction.CLOSE_KEYBOARD
        pauseMenuOpen -> SpectrumBackAction.RESUME_GAMEPLAY
        else -> SpectrumBackAction.OPEN_PAUSE_MENU
    }
}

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
