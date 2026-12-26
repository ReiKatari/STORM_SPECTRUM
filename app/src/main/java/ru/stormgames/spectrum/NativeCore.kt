package ru.stormgames.spectrum

import android.view.Surface
import java.security.MessageDigest
import java.util.zip.CRC32

data class MediaInfo(
    val system: Int,
    val submodel: Int,
    val title: String,
    val format: String,
    val engineName: String,
    val crc32: Long,
    val md5: String,
    val mediaSize: Long,
)

data class CompilerStats(
    val mode: Int,
    val nativeJitActive: Boolean,
    val compiledBlocks: Long,
    val nativeJitBlocks: Long,
    val cacheHits: Long,
    val smcInvalidations: Long,
    val codeCacheUsedBytes: Long,
    val estimatedMhz: Float,
) {
    fun modeLabel(): String = when (mode) {
        NativeCore.JIT_INTERPRETER -> "Interpreter"
        NativeCore.JIT_CACHED_BLOCK -> "Cached Block"
        NativeCore.JIT_THREADED_SUPER -> "Threaded Super"
        else -> "STORM COMPILER"
    }
}

data class VkProbeInfo(
    val supported: Boolean,
    val deviceName: String,
    val deviceApiVersion: String,
    val instanceApiVersion: String,
    val driverInfo: String = "",
)

object NativeCore {
    init {
        System.loadLibrary("storm_spectrum_core")
    }

    // 10 Target Systems (matches storm_spectrum_core.h)
    const val SYS_ZX_SPECTRUM = 0
    const val SYS_ZX_SPECTRUM_NEXT = 1
    const val SYS_PENTAGON = 2
    const val SYS_SCORPION = 3
    const val SYS_ATM_TURBO = 4
    const val SYS_ZX80 = 5
    const val SYS_ZX81 = 6
    const val SYS_SINCLAIR_QL = 7
    const val SYS_SAM_COUPE = 8
    const val SYS_JUPITER_ACE = 9
    const val SYS_COUNT = 10

    // Hardware Submodels (matches storm_spectrum_core.h)
    const val MODEL_AUTO = 0

    // Sinclair ZX Spectrum (10..21)
    const val MODEL_SPEC_16K = 10
    const val MODEL_SPEC_48K = 11
    const val MODEL_SPEC_48K_NTSC = 12
    const val MODEL_SPEC_128K = 13
    const val MODEL_SPEC_PLUS2 = 14
    const val MODEL_SPEC_PLUS2A = 15
    const val MODEL_SPEC_PLUS3 = 16
    const val MODEL_SPEC_PLUS3E = 17
    const val MODEL_SPEC_SE = 18
    const val MODEL_SPEC_TC2048 = 19
    const val MODEL_SPEC_TC2068 = 20
    const val MODEL_SPEC_TS2068 = 21

    // ZX Spectrum Next (30..31)
    const val MODEL_NEXT_ISSUE2 = 30
    const val MODEL_NEXT_ISSUE4 = 31

    // Pentagon (40..42)
    const val MODEL_PENTAGON_128 = 40
    const val MODEL_PENTAGON_512 = 41
    const val MODEL_PENTAGON_1024 = 42

    // Scorpion (50..51)
    const val MODEL_SCORPION_ZS256 = 50
    const val MODEL_SCORPION_TURBO = 51

    // ATM Turbo (60..62)
    const val MODEL_ATM_TURBO_1 = 60
    const val MODEL_ATM_TURBO_2 = 61
    const val MODEL_ATM_TURBO_2PLUS = 62

    // ZX80 (70..72)
    const val MODEL_ZX80_1K = 70
    const val MODEL_ZX80_16K = 71
    const val MODEL_ZX80_64K = 72

    // ZX81 (80..84)
    const val MODEL_ZX81_1K = 80
    const val MODEL_ZX81_16K = 81
    const val MODEL_ZX81_64K = 82
    const val MODEL_ZX81_TS1500 = 83
    const val MODEL_ZX81_WRX = 84

    // Sinclair QL (90..92)
    const val MODEL_QL_128K = 90
    const val MODEL_QL_640K = 91
    const val MODEL_QL_4MB = 92

    // MGT SAM Coupe (100..101)
    const val MODEL_SAM_256K = 100
    const val MODEL_SAM_512K = 101

    // Jupiter Ace (110..112)
    const val MODEL_ACE_3K = 110
    const val MODEL_ACE_19K = 111
    const val MODEL_ACE_51K = 112

    // STORM COMPILER Unified 5-Profile Execution Modes
    const val JIT_INTERPRETER = 0
    const val JIT_COMPATIBILITY = 0
    const val JIT_CACHED_BLOCK = 1
    const val JIT_BALANCED = 1
    const val JIT_THREADED_SUPER = 2
    const val JIT_PERFORMANCE = 2
    const val JIT_STORM_COMPILER = 3
    const val JIT_ULTRA = 3
    const val JIT_AUTO = 4

    const val COMPILER_PROFILE_AUTO = "auto"
    const val COMPILER_PROFILE_COMPATIBILITY = "compatibility"
    const val COMPILER_PROFILE_BALANCED = "balanced"
    const val COMPILER_PROFILE_PERFORMANCE = "performance"
    const val COMPILER_PROFILE_ULTRA = "ultra"

    fun normalizeCompilerProfile(profile: String?): String = when (profile?.trim()?.lowercase()) {
        COMPILER_PROFILE_COMPATIBILITY, "compat", "interpreter", "off", "0" -> COMPILER_PROFILE_COMPATIBILITY
        COMPILER_PROFILE_BALANCED, "cached", "1" -> COMPILER_PROFILE_BALANCED
        COMPILER_PROFILE_PERFORMANCE, "turbo", "threaded", "2" -> COMPILER_PROFILE_PERFORMANCE
        COMPILER_PROFILE_ULTRA, "max", "maximum", "storm_compiler", "3" -> COMPILER_PROFILE_ULTRA
        else -> COMPILER_PROFILE_AUTO
    }

    fun profileToJitMode(profile: String?): Int = when (normalizeCompilerProfile(profile)) {
        COMPILER_PROFILE_COMPATIBILITY -> JIT_COMPATIBILITY
        COMPILER_PROFILE_BALANCED -> JIT_BALANCED
        COMPILER_PROFILE_PERFORMANCE -> JIT_PERFORMANCE
        COMPILER_PROFILE_ULTRA -> JIT_ULTRA
        else -> JIT_AUTO
    }

    fun jitModeToProfile(mode: Int): String = when (mode) {
        JIT_COMPATIBILITY -> COMPILER_PROFILE_COMPATIBILITY
        JIT_BALANCED -> COMPILER_PROFILE_BALANCED
        JIT_PERFORMANCE -> COMPILER_PROFILE_PERFORMANCE
        JIT_ULTRA -> COMPILER_PROFILE_ULTRA
        else -> COMPILER_PROFILE_AUTO
    }

    // Joystick bitmask
    const val JOY_UP = 1 shl 0
    const val JOY_DOWN = 1 shl 1
    const val JOY_LEFT = 1 shl 2
    const val JOY_RIGHT = 1 shl 3
    const val JOY_FIRE1 = 1 shl 4
    const val JOY_FIRE2 = 1 shl 5
    const val JOY_FIRE3 = 1 shl 6

    // Joystick emulation protocols
    const val JOY_TYPE_KEMPSTON = 0
    const val JOY_TYPE_SINCLAIR_1 = 1
    const val JOY_TYPE_SINCLAIR_2 = 2
    const val JOY_TYPE_CURSOR = 3
    const val JOY_TYPE_FULLER = 4
    const val JOY_TYPE_MD_3BTN = 5

    // Unified Key Codes (matches storm_spectrum_core.h)
    const val VKEY_NONE = 0
    const val VKEY_0 = 1
    const val VKEY_1 = 2
    const val VKEY_2 = 3
    const val VKEY_3 = 4
    const val VKEY_4 = 5
    const val VKEY_5 = 6
    const val VKEY_6 = 7
    const val VKEY_7 = 8
    const val VKEY_8 = 9
    const val VKEY_9 = 10
    const val VKEY_A = 11
    const val VKEY_B = 12
    const val VKEY_C = 13
    const val VKEY_D = 14
    const val VKEY_E = 15
    const val VKEY_F = 16
    const val VKEY_G = 17
    const val VKEY_H = 18
    const val VKEY_I = 19
    const val VKEY_J = 20
    const val VKEY_K = 21
    const val VKEY_L = 22
    const val VKEY_M = 23
    const val VKEY_N = 24
    const val VKEY_O = 25
    const val VKEY_P = 26
    const val VKEY_Q = 27
    const val VKEY_R = 28
    const val VKEY_S = 29
    const val VKEY_T = 30
    const val VKEY_U = 31
    const val VKEY_V = 32
    const val VKEY_W = 33
    const val VKEY_X = 34
    const val VKEY_Y = 35
    const val VKEY_Z = 36
    const val VKEY_ENTER = 37
    const val VKEY_SPACE = 38
    const val VKEY_CAPS_SHIFT = 39
    const val VKEY_SYMBOL_SHIFT = 40
    const val VKEY_BACKSPACE = 41
    const val VKEY_BREAK = 42
    const val VKEY_UP = 43
    const val VKEY_DOWN = 44
    const val VKEY_LEFT = 45
    const val VKEY_RIGHT = 46
    const val VKEY_CTRL = 47
    const val VKEY_ALT = 48
    const val VKEY_TAB = 49
    const val VKEY_ESC = 50
    const val VKEY_F1 = 51
    const val VKEY_F2 = 52
    const val VKEY_F3 = 53
    const val VKEY_F4 = 54
    const val VKEY_F5 = 55
    const val VKEY_COMMA = 56
    const val VKEY_PERIOD = 57
    const val VKEY_SLASH = 58
    const val VKEY_SEMICOLON = 59
    const val VKEY_QUOTE = 60
    const val VKEY_MINUS = 61
    const val VKEY_EQUAL = 62
    const val VKEY_LBRACKET = 63
    const val VKEY_RBRACKET = 64
    const val VKEY_BACKSLASH = 65
    const val VKEY_EDIT = 66
    const val VKEY_EXTEND = 67
    const val VKEY_GRAPH = 68

    // Palette & CRT profiles
    const val PALETTE_RGB_ACCURATE = 0
    const val PALETTE_PAL_COMPOSITE = 1
    const val PALETTE_ULAPLUS = 2
    const val PALETTE_MONO_WHITE = 3
    const val PALETTE_MONO_GREEN = 4
    const val PALETTE_MONO_AMBER = 5

    // Video filter modes
    const val FILTER_NEAREST = 0
    const val FILTER_BILINEAR = 1
    const val FILTER_LCD_GRID = 2
    const val FILTER_RGB_SUBPIXEL = 3
    const val FILTER_XBRZ_LITE = 4
    const val FILTER_CRT_SCANLINES = 5
    const val FILTER_SHARP_BILINEAR = 6
    const val FILTER_FSR1 = 7
    const val FILTER_FSR3 = 8

    // Audio AY Stereo modes
    const val AY_STEREO_ABC = 0
    const val AY_STEREO_ACB = 1
    const val AY_STEREO_MONO = 2

    // Audio highpass & interp
    const val HIGHPASS_OFF = 0
    const val HIGHPASS_ACCURATE = 1
    const val HIGHPASS_REMOVE_DC = 2

    const val INTERP_NEAREST = 0
    const val INTERP_LINEAR = 1
    const val INTERP_HERMITE = 2

    // Memory regions
    const val MEM_MAIN_RAM = 0
    const val MEM_ROM = 1
    const val MEM_VRAM = 2
    const val MEM_EXT_RAM = 3
    const val MEM_SYSTEM_BUS = 4

    // RAM Cheat Finder operators
    const val SEARCH_EQ = 0
    const val SEARCH_NEQ = 1
    const val SEARCH_GT = 2
    const val SEARCH_LT = 3
    const val SEARCH_CHANGED = 4
    const val SEARCH_UNCHANGED = 5
    const val SEARCH_INCREASED = 6
    const val SEARCH_DECREASED = 7

    // Optimization profiles
    const val OPT_LITE = 0
    const val OPT_BALANCED = 1
    const val OPT_PERFORMANCE = 2
    const val OPT_HIGH_ACCURACY = 3

    // Real-time detected control schemes
    const val CTRL_SCHEME_UNKNOWN = 0
    const val CTRL_SCHEME_KEMPSTON = 1
    const val CTRL_SCHEME_SINCLAIR_1 = 2
    const val CTRL_SCHEME_SINCLAIR_2 = 3
    const val CTRL_SCHEME_CURSOR = 4
    const val CTRL_SCHEME_QAOP_SPACE = 5
    const val CTRL_SCHEME_ZX_KM = 6

    // Exact JNI declarations matching core/jni/storm_spectrum_jni.cpp 1:1
    @JvmStatic external fun version(): String
    @JvmStatic external fun create(): Long
    @JvmStatic external fun destroy(ptr: Long)
    @JvmStatic external fun reset(ptr: Long, hard: Boolean)
    @JvmStatic external fun selectSystem(ptr: Long, sys: Int, submodel: Int): Boolean
    @JvmStatic external fun setConfig(
        ptr: Long,
        sys: Int,
        submodel: Int,
        jitMode: Int,
        turboMhz: Int,
        joyType: Int,
        borderMode: Int,
        paletteMode: Int,
        videoFilter: Int,
        ayEnabled: Int,
        ayStereo: Int,
        turbosound: Int,
        covox: Int,
        hpMode: Int,
        interpMode: Int,
        beeperVol: Float,
        ayVol: Float,
        masterVol: Float,
        drc: Int,
        tapeFastLoad: Int,
        runAhead: Int,
        rewindEnabled: Int,
        biosDir: String,
    )
    @JvmStatic external fun setExtendedConfig(
        ptr: Long,
        rewindBufferMb: Int,
        rewindInterval: Int,
        tapeAutoPlay: Int,
        drcMaxSkew: Float,
        optProfile: Int,
    )
    @JvmStatic external fun setMouse(ptr: Long, dx: Int, dy: Int, buttons: Int)
    @JvmStatic external fun loadFile(ptr: Long, path: String): Boolean
    @JvmStatic external fun loadBuffer(ptr: Long, data: ByteArray, name: String): Boolean
    @JvmStatic external fun unload(ptr: Long)
    @JvmStatic external fun getMediaInfo(ptr: Long): String
    @JvmStatic external fun runFrame(ptr: Long): Boolean
    @JvmStatic external fun setFastForward(ptr: Long, mult: Float)
    @JvmStatic external fun setJoystick(ptr: Long, port: Int, mask: Int)
    @JvmStatic external fun nativeSetPlayerKeys(ptr: Long, player: Int, mask: Int)

    fun setPlayerKeysSafe(ptr: Long, player: Int, mask: Int) {
        try {
            nativeSetPlayerKeys(ptr, player, mask)
        } catch (_: UnsatisfiedLinkError) {
            setJoystick(ptr, player, mask)
        }
    }
    @JvmStatic external fun setKey(ptr: Long, vkey: Int, pressed: Boolean)
    @JvmStatic external fun releaseAllKeys(ptr: Long)
    @JvmStatic external fun typeText(ptr: Long, text: String)
    @JvmStatic external fun nativeGetDetectedControlScheme(ptr: Long): Int
    fun getDetectedControlScheme(ptr: Long): Int = nativeGetDetectedControlScheme(ptr)
    @JvmStatic external fun getVideoSize(ptr: Long): IntArray
    @JvmStatic external fun copyFrame(ptr: Long, dst: IntArray, stride: Int): Boolean
    @JvmStatic external fun saveState(ptr: Long, path: String): Boolean
    @JvmStatic external fun loadState(ptr: Long, path: String): Int
    @JvmStatic external fun rewindStep(ptr: Long): Boolean
    @JvmStatic external fun rewindAvailable(ptr: Long): Int
    @JvmStatic external fun tapePlay(ptr: Long): Boolean
    @JvmStatic external fun tapeStop(ptr: Long): Boolean
    @JvmStatic external fun tapeRewind(ptr: Long): Boolean
    @JvmStatic external fun getCompilerStats(ptr: Long): String
    @JvmStatic external fun setCompilerMode(ptr: Long, mode: Int)
    @JvmStatic external fun cheatsClear(ptr: Long)
    @JvmStatic external fun cheatAdd(ptr: Long, name: String, code: String, enabled: Boolean): Int
    @JvmStatic external fun memSearchReset(ptr: Long, region: Int, sz: Int): Int
    @JvmStatic external fun memSearchFilter(ptr: Long, op: Int, target: Int): Int
    @JvmStatic external fun memSearchResults(ptr: Long, maxCount: Int): IntArray
    @JvmStatic external fun audioStart(ptr: Long): Boolean
    @JvmStatic external fun audioStartWithConfig(ptr: Long, sampleRate: Int, latencyMs: Int): Boolean
    @JvmStatic external fun setAudioStereoPanorama(ptr: Long, level: Int)
    @JvmStatic external fun audioStop()
    @JvmStatic external fun audioPause(paused: Boolean)
    @JvmStatic external fun setRewindActive(ptr: Long, active: Boolean)
    @JvmStatic external fun flushRewindAudio(ptr: Long)
    @JvmStatic external fun glesInit(shaderSrc: String): Boolean
    @JvmStatic external fun glesResize(w: Int, h: Int)
    @JvmStatic external fun setUpscale(ptr: Long, scale: Int, mode: Int)
    @JvmStatic external fun glesRender(ptr: Long, vpx: Int, vpy: Int, vpw: Int, vph: Int, linear: Boolean, displayMode: Int)
    @JvmStatic external fun glesDestroy()
    @JvmStatic external fun setLibrashaderPreset(path: String)
    @JvmStatic external fun vkProbeInfo(): String
    @JvmStatic external fun vkProbeInfoWithDriver(driverPath: String, nativeLibDir: String, tmpDir: String): String
    @JvmStatic external fun vkInit(surface: Surface, driverPath: String): Boolean
    @JvmStatic external fun vkInitWithCache(surface: Surface, driverPath: String, cacheDir: String, nativeLibDir: String): Boolean
    @JvmStatic external fun glesSetCacheDir(cacheDir: String)
    @JvmStatic external fun setPostProcessParams(fsrEnabled: Boolean, fsrQuality: Int, fsrSharpness: Int, frameGenEnabled: Boolean, depth3dMode: Int, depth3dStrength: Int)
    @JvmStatic external fun vkResize(w: Int, h: Int)
    @JvmStatic external fun vkRender(ptr: Long, vpx: Int, vpy: Int, vpw: Int, vph: Int, linear: Boolean, displayMode: Int): Boolean
    @JvmStatic external fun vkDestroy()

    // Pure Kotlin parsing and inspection helpers
    fun parseMediaInfo(raw: String?): MediaInfo? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split('\t')
        if (parts.size < 8) return null
        return MediaInfo(
            system = parts[0].toIntOrNull() ?: SYS_ZX_SPECTRUM,
            submodel = parts[1].toIntOrNull() ?: MODEL_SPEC_128K,
            title = parts[2],
            format = parts[3],
            engineName = parts[4],
            crc32 = parts[5].toLongOrNull() ?: 0L,
            md5 = parts[6],
            mediaSize = parts[7].toLongOrNull() ?: 0L,
        )
    }

    fun parseCompilerStats(raw: String?): CompilerStats? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split('\t')
        if (parts.size < 8) return null
        return CompilerStats(
            mode = parts[0].toIntOrNull() ?: JIT_STORM_COMPILER,
            nativeJitActive = (parts[1].toIntOrNull() ?: 0) != 0,
            compiledBlocks = parts[2].toLongOrNull() ?: 0L,
            nativeJitBlocks = parts[3].toLongOrNull() ?: 0L,
            cacheHits = parts[4].toLongOrNull() ?: 0L,
            smcInvalidations = parts[5].toLongOrNull() ?: 0L,
            codeCacheUsedBytes = parts[6].toLongOrNull() ?: 0L,
            estimatedMhz = parts[7].toFloatOrNull() ?: 0f,
        )
    }

    fun parseVkProbeInfo(raw: String?): VkProbeInfo {
        if (raw.isNullOrBlank()) return VkProbeInfo(false, "", "", "")
        val parts = raw.split('\t')
        val supported = parts.getOrNull(0)?.trim() == "1"
        return VkProbeInfo(
            supported = supported,
            deviceName = parts.getOrNull(1)?.trim().orEmpty(),
            deviceApiVersion = parts.getOrNull(2)?.trim().orEmpty(),
            instanceApiVersion = parts.getOrNull(3)?.trim().orEmpty(),
            driverInfo = parts.getOrNull(4)?.trim().orEmpty(),
        )
    }

    fun detectSystemFromMedia(extLower: String, bytes: ByteArray, defaultSystem: Int = SYS_ZX_SPECTRUM): Int {
        return when (extLower) {
            "nex", "snx" -> SYS_ZX_SPECTRUM_NEXT
            "o", "80" -> SYS_ZX80
            "p", "81", "p81", "t81" -> SYS_ZX81
            "ace" -> SYS_JUPITER_ACE
            "mdv", "win", "flp", "img", "bas" -> SYS_SINCLAIR_QL
            "mgt", "sad", "sbt" -> SYS_SAM_COUPE
            "trd", "scl" -> SYS_ZX_SPECTRUM
            else -> {
                if (bytes.size >= 4 &&
                    bytes[0] == 'N'.code.toByte() &&
                    bytes[1] == 'e'.code.toByte() &&
                    bytes[2] == 'x'.code.toByte() &&
                    bytes[3] == 't'.code.toByte()
                ) {
                    SYS_ZX_SPECTRUM_NEXT
                } else if (bytes.size >= 4 &&
                    bytes[0] == 'E'.code.toByte() &&
                    bytes[1] == 'O'.code.toByte() &&
                    bytes[2] == '8'.code.toByte() &&
                    bytes[3] == '1'.code.toByte()
                ) {
                    SYS_ZX81
                } else {
                    if (defaultSystem in 0 until SYS_COUNT) defaultSystem else SYS_ZX_SPECTRUM
                }
            }
        }
    }

    fun computeMd5Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("MD5").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun computeCrc32(bytes: ByteArray): Long {
        val crc = CRC32()
        crc.update(bytes)
        return crc.value
    }

    // Step 1.3 Part B: Unified Netplay (Local / LAN / Internet / Local-over-Internet)
    const val NETPLAY_MODE_NONE = 0
    const val NETPLAY_MODE_LOCAL = 1
    const val NETPLAY_MODE_LAN_HOST = 2
    const val NETPLAY_MODE_LAN_CLIENT = 3
    const val NETPLAY_MODE_INTERNET_HOST = 4
    const val NETPLAY_MODE_INTERNET_CLIENT = 5
    const val NETPLAY_MODE_LOCAL_NET_HOST = 6
    const val NETPLAY_MODE_LOCAL_NET_CLIENT = 7

    @JvmStatic external fun netplayStartLocal(handle: Long, gameTitle: String): Int
    @JvmStatic external fun netplayStartLanHost(handle: Long, gameTitle: String, roomName: String, tcpPort: Int): Int
    @JvmStatic external fun netplayStartLanClient(handle: Long, hostIp: String, tcpPort: Int): Int
    @JvmStatic external fun netplayStartInternet(handle: Long, mode: Int, roomCode: String, playerSlot: Int, gameTitle: String): Int
    @JvmStatic external fun netplayDiscoverLan(timeoutMs: Int): Array<String>?
    @JvmStatic external fun netplayPushRelayPacket(handle: Long, frame: Int, channel: Int, playerSlot: Int, flags: Int, payload: ByteArray?): Int
    @JvmStatic external fun netplayPopRelayPacket(handle: Long): ByteArray?
    @JvmStatic external fun netplaySetRelayInfo(handle: Long, playerCount: Int, pingMs: Int): Int
    @JvmStatic external fun netplayGetStatus(handle: Long): String?
    @JvmStatic external fun netplayStop(handle: Long)

    // Unified non-external aliases for shared StormInternetRelayClient / MultiplayerDialog
    @JvmStatic fun nativeNetplayStartLocal(handle: Long, gameTitle: String): Int = netplayStartLocal(handle, gameTitle)
    @JvmStatic fun nativeNetplayStartLanHost(handle: Long, gameTitle: String, roomName: String, tcpPort: Int): Int = netplayStartLanHost(handle, gameTitle, roomName, tcpPort)
    @JvmStatic fun nativeNetplayStartLanClient(handle: Long, hostIp: String, tcpPort: Int): Int = netplayStartLanClient(handle, hostIp, tcpPort)
    @JvmStatic fun nativeNetplayStartInternet(handle: Long, mode: Int, roomCode: String, playerSlot: Int, gameTitle: String): Int = netplayStartInternet(handle, mode, roomCode, playerSlot, gameTitle)
    @JvmStatic fun nativeNetplayDiscoverLan(timeoutMs: Int): Array<String>? = netplayDiscoverLan(timeoutMs)
    @JvmStatic fun nativeNetplayPushRelayPacket(handle: Long, frame: Int, channel: Int, playerSlot: Int, flags: Int, payload: ByteArray?): Int = netplayPushRelayPacket(handle, frame, channel, playerSlot, flags, payload)
    @JvmStatic fun nativeNetplayPopRelayPacket(handle: Long): ByteArray? = netplayPopRelayPacket(handle)
    @JvmStatic fun nativeNetplaySetRelayInfo(handle: Long, playerCount: Int, pingMs: Int): Int = netplaySetRelayInfo(handle, playerCount, pingMs)
    @JvmStatic fun nativeNetplayGetStatus(handle: Long): String? = netplayGetStatus(handle)
    @JvmStatic fun nativeNetplayStop(handle: Long) = netplayStop(handle)

    data class NetplayStatusInfo(
        val mode: Int = NETPLAY_MODE_NONE,
        val active: Boolean = false,
        val connected: Boolean = false,
        val playerSlot: Int = 0,
        val playerCount: Int = 1,
        val pingMs: Int = 0,
        val txPackets: Long = 0L,
        val rxPackets: Long = 0L,
        val roomCode: String = "",
        val statusText: String = "",
    )

    data class NetplayLanRoomInfo(
        val hostIp: String,
        val port: Int,
        val roomName: String,
        val emulator: String,
        val gameTitle: String,
        val playerCount: Int,
    )

    fun parseNetplayStatus(raw: String?): NetplayStatusInfo {
        if (raw.isNullOrBlank()) return NetplayStatusInfo()
        val p = raw.split('|')
        if (p.size < 10) return NetplayStatusInfo(statusText = raw)
        return NetplayStatusInfo(
            mode = p[0].toIntOrNull() ?: NETPLAY_MODE_NONE,
            active = (p[1].toIntOrNull() ?: 0) != 0,
            connected = (p[2].toIntOrNull() ?: 0) != 0,
            playerSlot = p[3].toIntOrNull() ?: 0,
            playerCount = p[4].toIntOrNull() ?: 1,
            pingMs = p[5].toIntOrNull() ?: 0,
            txPackets = p[6].toLongOrNull() ?: 0L,
            rxPackets = p[7].toLongOrNull() ?: 0L,
            roomCode = p[8],
            statusText = p[9],
        )
    }

    fun parseNetplayLanRooms(arr: Array<String>?): List<NetplayLanRoomInfo> {
        if (arr == null || arr.isEmpty()) return emptyList()
        return arr.mapNotNull { line ->
            val p = line.split('|')
            if (p.size < 6) return@mapNotNull null
            NetplayLanRoomInfo(
                hostIp = p[0],
                port = p[1].toIntOrNull() ?: 55435,
                roomName = p[2],
                emulator = p[3],
                gameTitle = p[4],
                playerCount = p[5].toIntOrNull() ?: 1,
            )
        }
    }
}
