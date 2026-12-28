package com.stormspectrum.emulator.model

import kotlinx.serialization.Serializable
import ru.stormgames.spectrum.NativeCore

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
                dpadPos = CustomControlPos(0.200f, 0.720f, 1.08f),
                fireClusterPos = CustomControlPos(0.800f, 0.720f, 1.08f),
                btnFire1Pos = CustomControlPos(0.885f, 0.680f, 1.06f),
                btnFire2Pos = CustomControlPos(0.700f, 0.760f, 1.06f),
                enterPos = CustomControlPos(0.620f, 0.935f, 1.0f),
                spacePos = CustomControlPos(0.380f, 0.935f, 1.0f),
                keyboardTogglePos = CustomControlPos(0.145f, 0.935f, 0.95f),
                tapeQuickPos = CustomControlPos(0.855f, 0.935f, 0.95f),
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
                btnTurboPos = CustomControlPos(0.823f, 0.894f, 1.0f),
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
    val layoutVersion: Int = 7,
    val layoutPreset: String = OverlayLayoutPreset.CLASSIC_ARCADE.key,
    val buttonStyle: String = "sinclair_rainbow",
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
    val leftControlMode: Int = 0, // 0 = Cross D-Pad, 1 = Virtual Stick, 2 = Invisible Floating Stick
    val dpadStyle: String = "sculpted",
    val leftHandedMirror: Boolean = false,
    val customUpVkey: Int = NativeCore.VKEY_Q,
    val customDownVkey: Int = NativeCore.VKEY_A,
    val customLeftVkey: Int = NativeCore.VKEY_O,
    val customRightVkey: Int = NativeCore.VKEY_P,
    val customFire1Vkey: Int = NativeCore.VKEY_SPACE,
    val customFire2Vkey: Int = NativeCore.VKEY_M,
    val customJumpVkey: Int = NativeCore.VKEY_Q,
    val portraitScreen: ScreenRectConfig = ScreenRectConfig(
        useCustom = false, screenPreset = 0, hideSkinInFullscreen = true, centerX = 0.50f, centerY = 0.275f, widthFraction = 0.96f, heightFraction = 0.40f, aspectMode = 0, rotationDeg = 0, visible = true,
    ),
    val landscapeScreen: ScreenRectConfig = ScreenRectConfig(
        useCustom = false, screenPreset = 0, hideSkinInFullscreen = true, centerX = 0.50f, centerY = 0.50f, widthFraction = 0.60f, heightFraction = 0.92f, aspectMode = 0, rotationDeg = 0, visible = true,
    ),
    val portraitControls: OrientationControlsLayout = OrientationControlsLayout.defaultPortrait(),
    val landscapeControls: OrientationControlsLayout = OrientationControlsLayout.defaultLandscape(),
) {
    fun effectiveLeftControlMode(isArcade: Boolean = false): Int {
        val raw = when {
            leftControlMode in 1..2 -> leftControlMode
            leftControlMode == 0 && useAnalogStick -> 1
            else -> 0
        }
        return if (isArcade && raw == 0) 1 else raw
    }

    fun nextLeftControlMode(isArcade: Boolean = false): Int {
        val cur = effectiveLeftControlMode(isArcade)
        return if (isArcade) {
            if (cur == 1) 2 else 1
        } else {
            (cur + 1) % 3
        }
    }

    companion object {
        fun allowedLeftControlModes(isArcade: Boolean): List<Int> =
            if (isArcade) listOf(1, 2) else listOf(0, 1, 2)
    }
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
    val rewindSpeedMultiplier: Float = 1.0f,
    val biosDir: String = "",
    val fastForwardMultiplier: Float = 2.0f,
    val swapPlayers: Boolean = false,
    val showBootSplash: Boolean = false,

    // Cover & Badge toggles
    val showLibretroCovers: Boolean = true,
    val showRaCovers: Boolean = false,
    val showPlatformBadge: Boolean = false,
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
    val sgwDirectPlayEnabled: Boolean = false,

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
    val audioLatencyMs: Int = 32,
    val audioStereoPanorama: Int = 0,
    val muteOnFastForward: Boolean = false,
    val tvCalibrationMode: String = "off",
    val tvCalibrationAsBackground: Boolean = false,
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
    val gamepadDeadzonePercent: Int = 20,
    val fastForwardMode: String = "toggle",
    val screenViewLocked: Boolean = false,
    val showFps: Boolean = false,
    val fpsPosition: Int = 0,
    val ecosystemSync: Boolean = true,
) {
    val periodicAutoSaveMin: Int
        get() = if (autoSaveIntervalSec <= 0) 0 else (autoSaveIntervalSec / 60).coerceAtLeast(1)
}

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

