package com.stormspectrum.emulator.ui.emulator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.MagicEmulatorAction
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.ui.emulator.overlay.PlayfieldLayoutSolver
import com.stormspectrum.emulator.ui.emulator.overlay.VirtualGamepadOverlay
import com.stormspectrum.emulator.ui.emulator.overlay.VirtualKeyboardOverlay
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinOverlayView
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import com.stormspectrum.emulator.ui.theme.Theme
import ru.stormgames.spectrum.NativeCore

@Composable
internal fun EmulatorScreenContent(activity: EmulatorActivity) = with(activity) {
    val overlayProfile = SpectrumPrefs.overlayStates[activeSystem] ?: SpectrumPrefs.defaultOverlayFor(activeSystem)
    val magicProfiles by MagicProfileRepository.profilesState
    val magicBindings by MagicProfileRepository.romBindingsState
    val activeMagicProfile = remember(magicProfiles, magicBindings, romEntry.uriString) {
        magicBindings[romEntry.uriString]?.let { id -> magicProfiles.firstOrNull { it.id == id } }
    }
    val effectiveJoyMode = remember(overlayProfile.joystickProtocol, activeMagicProfile) {
        SpectrumJoystickMode.fromId(activeMagicProfile?.baseJoystickMode ?: overlayProfile.joystickProtocol)
    }
    val detectedCoreScheme by detectedCoreSchemeState
    val resolvedScheme = remember(romEntry.displayTitle, activeSystem, detectedCoreScheme, effectiveJoyMode, overlayProfile) {
        if (effectiveJoyMode == SpectrumJoystickMode.CUSTOM_KEYS) {
            SpectrumGameControlDb.customScheme(overlayProfile)
        } else {
            SpectrumGameControlDb.resolveForGame(romEntry.displayTitle, activeSystem, detectedCoreScheme, effectiveJoyMode)
        }
    }
    SideEffect {
        val prevMode = currentEffectiveJoyMode
        currentEffectiveJoyMode = effectiveJoyMode
        currentResolvedScheme = resolvedScheme
        if (prevMode != effectiveJoyMode) applyNativeConfig()
    }

    val themeOverride = remember(overlayProfile.uiThemeKey) {
        overlayProfile.uiThemeKey.takeIf { it.isNotBlank() }?.let { Theme.fromPreference(it) }
    }
    StormWatermelonTheme(themeOverride = themeOverride) {
        val coreCfg = SpectrumPrefs.coreConfigState.value
        val skinKey = SpectrumPrefs.skinStates[activeSystem] ?: SpectrumPrefs.defaultSkinFor(activeSystem)
        val skinDim = SpectrumPrefs.skinDimmingStates[activeSystem] ?: 100
        val autoOrient by SpectrumPrefs.autoSkinBezelState
        val isLandOrient = resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val rawSkinId = remember(skinKey, activeSystem) { SpectrumSkinId.fromKey(skinKey, activeSystem) }
        val skinId = if (autoOrient) {
            if (isLandOrient) SpectrumPrefs.resolveLandscapeBezel(activeSystem) else SpectrumPrefs.resolvePortrait3dSkin(activeSystem)
        } else if (coreCfg.showConsoleSkin) {
            rawSkinId
        } else {
            SpectrumSkinId.NONE
        }
        val isVulkan by useVulkanState
        val showPauseMenu by showPauseMenuState
        val isFastForward by fastForwardState
        val isRewindActive by rewindActiveState
        val isKbdVisible by keyboardVisibleState

        val configScreen = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
            overlayProfile.landscapeScreen
        } else {
            overlayProfile.portraitScreen
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            val density = LocalDensity.current
            val layoutDirection = LocalLayoutDirection.current
            val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
            val safeLeftPx = safeInsets.getLeft(density, layoutDirection).toFloat()
            val safeTopPx = safeInsets.getTop(density).toFloat()
            val safeRightPx = safeInsets.getRight(density, layoutDirection).toFloat()
            val safeBottomPx = safeInsets.getBottom(density).toFloat()
            val wPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
            val hPx = with(density) { maxHeight.toPx() }.toInt().coerceAtLeast(1)
            val vW by videoWidthState
            val vH by videoHeightState

            val hideGameplayForGamepad = coreCfg.hideTouchOnGamepad && isGamepadConnectedState.value
            val touchVisible = coreCfg.showTouchControls && (!hideGameplayForGamepad || coreCfg.keepHotkeysOnGamepad)
            val playfield = remember(
                wPx, hPx, activeSystem, skinId, coreCfg.aspectMode, vW, vH, configScreen,
                safeLeftPx, safeTopPx, safeRightPx, safeBottomPx, density.density,
            ) {
                PlayfieldLayoutSolver.solve(
                    containerW = wPx, containerH = hPx, system = activeSystem, skinId = skinId,
                    aspectMode = coreCfg.aspectMode, nativeW = vW, nativeH = vH,
                    customScreen = configScreen, safeLeftPx = safeLeftPx, safeTopPx = safeTopPx,
                    safeRightPx = safeRightPx, safeBottomPx = safeBottomPx, densityPx = density.density,
                )
            }
            val vp = playfield.gameRect

            SideEffect {
                activeContainerW = wPx
                activeContainerH = hPx
                activeVpRect = vp
                activeViewportSnapshot = ViewportSnapshot(
                    system = activeSystem, skinId = skinId, aspectMode = coreCfg.aspectMode,
                    nativeW = vW, nativeH = vH, safeLeftPx = safeLeftPx, safeTopPx = safeTopPx,
                    safeRightPx = safeRightPx, safeBottomPx = safeBottomPx,
                )
            }

            // Video Render Surface (null-safe lazy creation)
            val surfaceVis = if (configScreen.visible) android.view.View.VISIBLE else android.view.View.INVISIBLE
            if (isVulkan) {
                AndroidView(
                    factory = { vkView ?: createVulkanSurfaceView().also { vkView = it } },
                    update = { it.visibility = surfaceVis },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AndroidView(
                    factory = { glView ?: createGlSurfaceView().also { glView = it } },
                    update = { it.visibility = surfaceVis },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            val effectiveSkinId = if (configScreen.visible && skinId != SpectrumSkinId.NONE && !(configScreen.screenPreset == 2 && configScreen.hideSkinInFullscreen)) {
                skinId
            } else {
                SpectrumSkinId.NONE
            }

            // 3D Console Bezel Skin
            if (effectiveSkinId != SpectrumSkinId.NONE) {
                ConsoleSkinOverlayView(
                    skinId = effectiveSkinId,
                    screenRect = vp,
                    dimmingPercent = skinDim,
                    system = activeSystem,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Touch Gamepad Overlay (ZERO floating Reset button; full DockBar + Radial Speed Wheel!)
            AnimatedVisibility(
                visible = touchVisible,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(200)),
                modifier = Modifier.fillMaxSize(),
            ) {
                VirtualGamepadOverlay(
                    system = activeSystem,
                    submodel = activeSubmodel,
                    profile = overlayProfile,
                    playfield = playfield,
                    fastForwardActive = isFastForward,
                    fastForwardSpeed = coreCfg.fastForwardMultiplier,
                    rewindActive = isRewindActive,
                    rewindSpeed = coreCfg.rewindSpeedMultiplier,
                    keyboardVisible = isKbdVisible,
                    onJoystickMaskChanged = { mask ->
                        touchJoyMask = mask
                        pushCombinedJoystick()
                    },
                    onKeyEvent = { vkey, pressed -> safeSetKey(vkey, pressed) },
                    onToggleKeyboard = { keyboardVisibleState.value = !keyboardVisibleState.value },
                    onOpenTapeDeck = { openTapeDeckOnly() },
                    onMenuClick = { togglePauseMenu(!showPauseMenuState.value) },
                    onRewindToggle = { setRewindHold(!rewindActiveState.value) },
                    onRewindRestoreState = { prev -> setRewindHold(prev) },
                    onRewindHoldChanged = { held -> setRewindHold(held) },
                    onSelectRewindSpeed = { speed -> selectRewindSpeed(speed) },
                    onFastForwardToggle = { applyFastForwardState(!fastForwardState.value, showBanner = true) },
                    onFastForwardRestoreState = { prev -> applyFastForwardState(prev, showBanner = false) },
                    onFastForwardHoldChanged = { held -> applyFastForwardState(held, showBanner = false) },
                    onSelectFastForwardSpeed = { speed -> selectFastForwardSpeed(speed) },
                    onQuickSaveClick = { saveToSlot(SpectrumPrefs.getActiveQuickSlot()) },
                    onQuickLoadClick = { loadFromSlot(SpectrumPrefs.getActiveQuickSlot()) },
                    onScreenshotClick = { captureScreenshot() },
                    onCycleLeftControlMode = { cycleLeftControlMode() },
                    onToggleLeftHanded = { toggleLeftHandedMirror() },
                    activeMagicProfile = activeMagicProfile,
                    resolvedControlScheme = resolvedScheme,
                    onTypeMacro = { macro ->
                        val expanded = macro.replace("\\n", "\n")
                        if (expanded.isNotEmpty()) safeTypeText(expanded)
                    },
                    onEmulatorAction = { action ->
                        when (action) {
                            MagicEmulatorAction.PAUSE -> togglePauseMenu(!showPauseMenuState.value)
                            MagicEmulatorAction.QUICK_SAVE -> saveToSlot(SpectrumPrefs.getActiveQuickSlot())
                            MagicEmulatorAction.QUICK_LOAD -> loadFromSlot(SpectrumPrefs.getActiveQuickSlot())
                            MagicEmulatorAction.REWIND -> performRewindStep()
                            MagicEmulatorAction.FAST_FORWARD -> applyFastForwardState(!fastForwardState.value, showBanner = true)
                            MagicEmulatorAction.TOGGLE_KEYBOARD -> keyboardVisibleState.value = !keyboardVisibleState.value
                            MagicEmulatorAction.TAPE_DECK -> openTapeDeckOnly()
                            MagicEmulatorAction.SCREENSHOT -> captureScreenshot()
                            MagicEmulatorAction.RESET -> synchronized(coreLock) {
                                if (corePtr != 0L) NativeCore.reset(corePtr, false)
                                showTopToast(getString(R.string.toast_reset_soft))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    hideGameplayControls = hideGameplayForGamepad,
                    skinId = effectiveSkinId,
                )
            }

            // Authentic Hardware-Specific Virtual Keyboard (+ Sinclair QL Touch Mouse)
            AnimatedVisibility(
                visible = isKbdVisible && !isCorePaused(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                VirtualKeyboardOverlay(
                    system = activeSystem,
                    submodel = activeSubmodel,
                    onSetKey = { vkey, pressed -> safeSetKey(vkey, pressed) },
                    onTypeText = { text -> safeTypeText(text) },
                    onMouseInput = { dx, dy, buttons -> safeSetMouse(dx, dy, buttons) },
                    onClose = { keyboardVisibleState.value = false },
                )
            }

            // Top-Center Toasts, Optional FPS Counter (OFF by default), and RA Banners
            EmulatorFpsAndBanners(
                showFpsCounter = coreCfg.showFps,
                fpsPosition = coreCfg.fpsPosition,
                currentFps = fpsState.intValue,
                frameTimeMs = frameTimeMsState.floatValue,
                isPaused = isCorePaused(),
                toastMessage = toastMessageState.value,
                raSession = raSessionState.value,
                showStartupRaBanner = showStartupRaBannerState.value,
                raUnlockToast = raUnlockToastState.value,
                raPrimedIds = raPrimedIdsState.value,
                raActiveLb = raActiveLbState.value,
            )


                    // Wave 2: Floating In-Game SGW Walkthrough Overlay (never pauses gameplay)
                    StormWalkthroughHudHost(
                        gameTitle = romEntry.displayTitle,
                        platformName = "ZX Spectrum 48K",
                        sgwPlatformId = 267,
                        isRaHardcore = false,
                        onApplyCheat = null,
                    )

            EmulatorDialogsHost(
                activity = activity,
                showPauseMenu = showPauseMenu,
                isFastForward = isFastForward,
                isKbdVisible = isKbdVisible,
                isVulkan = isVulkan,
                resolvedScheme = resolvedScheme,
            )
        }
    }
}
