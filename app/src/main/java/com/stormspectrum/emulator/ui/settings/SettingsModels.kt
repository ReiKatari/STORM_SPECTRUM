package com.stormspectrum.emulator.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector

internal enum class SettingsPage {
    HOME,
    SYSTEM,
    VIDEO,
    AUDIO,
    CONTROLS,
    GAMEPAD,
    SAVE_FILES,
    RETRO_ACHIEVEMENTS,
    MULTIPLAYER,
    LIBRARY,
    GENERAL,
    ABOUT,
}

internal data class SettingsSearchEntry(
    val title: String,
    val categoryTitle: String,
    val page: SettingsPage,
    val icon: ImageVector,
)

internal val THIRD_PARTY_CREDITS: List<Pair<String, String>> = listOf(
    "Fuse (Free Unix Spectrum Emulator)" to "GPLv2+ - Sinclair ZX Spectrum 16K/48K/128K/+2/+2A/+3, Timex, Pentagon & Scorpion emulation core",
    "libspectrum" to "GPLv2+ - ZX Spectrum snapshot, tape (TAP/TZX/PZX), disk and RZX media library",
    "EightyOne" to "GPLv2+ - Sinclair ZX80, ZX81 (Timex TS1500 / WRX Hi-Res) and Jupiter Ace emulation core",
    "sQLux" to "UQLX / BSD / Zlib - Sinclair QL Motorola 68008 emulation engine",
    "SimCoupe" to "GPLv2+ / BSD - MGT SAM Coupe emulation core with SAASound (SAA 1099) & reSID synthesis",
    "rcheevos" to "MIT - RetroAchievements runtime, memory evaluation and leaderboards",
    "Oboe" to "Apache-2.0 - Low-latency Android C++ audio engine",
    "librashader" to "MPL-2.0 / GPL-3.0 - RetroArch .slangp shader pipeline runtime",
    "libadrenotools" to "MIT - Custom Adreno and Turnip Vulkan driver loader",
    "Duimon / Mega Bezel" to "GPL-3.0 - Studio CRT monitors and console hardware bezels",
    "Coil" to "Apache-2.0 - Kotlin asynchronous box art and image loader",
    "OkHttp" to "Apache-2.0 - HTTP/2 networking client and mirror failover",
    "Jetpack Compose" to "Apache-2.0 - Android declarative UI toolkit",
)

internal class SettingsDialogFlags {
    var showVulkanDriverSheet by mutableStateOf(false)
    var showActiveSystemChoice by mutableStateOf(false)
    var showSubmodelChoice by mutableStateOf(false)
    var showJitModeChoice by mutableStateOf(false)
    var showCpuTurboChoice by mutableStateOf(false)
    var showJoystickChoice by mutableStateOf(false)
    var showFastForwardChoice by mutableStateOf(false)
    var showRewindSpeedChoice by mutableStateOf(false)
    var showFrameSkipChoice by mutableStateOf(false)
    var showRunAheadChoice by mutableStateOf(false)
    var showRewindBufferChoice by mutableStateOf(false)
    var showRendererChoice by mutableStateOf(false)
    var showResolutionScaleChoice by mutableStateOf(false)
    var showBorderModeChoice by mutableStateOf(false)
    var showPaletteChoice by mutableStateOf(false)
    var showAspectModeChoice by mutableStateOf(false)
    var showVideoFilterChoice by mutableStateOf(false)
    var showFsrQualityChoice by mutableStateOf(false)
    var showDepth3dModeChoice by mutableStateOf(false)
    var showDepth3dStrengthChoice by mutableStateOf(false)
    var showAudioLatencyChoice by mutableStateOf(false)
    var showAudioStereoPanoramaChoice by mutableStateOf(false)
    var showAudioInterpChoice by mutableStateOf(false)
    var showUnifiedSkinBezelDialog by mutableStateOf(false)
    var showTvCalibrationDialog by mutableStateOf(false)
    var showAudioHighpassChoice by mutableStateOf(false)
    var showAyStereoChoice by mutableStateOf(false)
    var showPeriodicSaveChoice by mutableStateOf(false)
    var showCardStyleChoice by mutableStateOf(false)
    var showDisplayNameChoice by mutableStateOf(false)
    var showThemeChoice by mutableStateOf(false)
    var showAccentChoice by mutableStateOf(false)
    var showLanguageChoice by mutableStateOf(false)
    var showOrientationChoice by mutableStateOf(false)
    var showUpdateSourceChoice by mutableStateOf(false)
    var showResetAllConfirm by mutableStateOf(false)
    var showLicensesDialog by mutableStateOf(false)
    var showChangelogDialog by mutableStateOf(false)
    var showShaderPassFilterChoice by mutableStateOf(false)
    var showShaderPassScaleChoice by mutableStateOf(false)
    var showShaderPresetChoice by mutableStateOf(false)
    var showFastForwardModeChoice by mutableStateOf(false)
    var showVirtualJoyModeChoice by mutableStateOf(false)
    var showRightStickModeChoice by mutableStateOf(false)
    var showFpsPositionChoice by mutableStateOf(false)
    var showBiosManagerDialog by mutableStateOf(false)
}

