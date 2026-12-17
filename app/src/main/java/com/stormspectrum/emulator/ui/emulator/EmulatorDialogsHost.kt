package com.stormspectrum.emulator.ui.emulator

import android.content.Intent
import androidx.compose.runtime.Composable
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.ResolvedControlScheme
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.ui.emulator.overlay.LayoutEditorActivity
import com.stormspectrum.emulator.ui.emulator.overlay.MagicControlsStudioDialog
import com.stormspectrum.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinPickerDialog
import com.stormspectrum.emulator.ui.ra.RaSwitchToHardcoreConfirmDialog
import com.stormspectrum.emulator.ui.ra.RetroAchievementsAccountDialog
import com.stormspectrum.emulator.ui.settings.SettingsActivity
import com.stormspectrum.emulator.ui.splash.Console3DBootScreen
import ru.stormgames.spectrum.NativeCore

/**
 * Modular modal dialog & Pause Menu host for EmulatorActivity.
 * Keeps Pause Menu strictly controlled by showPauseMenuState (decoupled from TapeDeckDialog!).
 */
@Composable
internal fun EmulatorDialogsHost(
    activity: EmulatorActivity,
    showPauseMenu: Boolean,
    isFastForward: Boolean,
    isKbdVisible: Boolean,
    isVulkan: Boolean,
    resolvedScheme: ResolvedControlScheme,
) {
    if (showPauseMenu) {
        PauseMenuOverlay(
            rom = activity.romEntry,
            system = activity.activeSystem,
            submodel = activity.activeSubmodel,
            fastForward = isFastForward,
            keyboardVisible = isKbdVisible,
            isVulkanActive = isVulkan,
            sessionStartMs = activity.sessionStartMs,
            compilerStats = activity.compilerStatsState.value,
            raSession = activity.raSessionState.value,
            raHardcore = SpectrumPrefs.raHardcoreState.value,
            raPrimedIds = activity.raPrimedIdsState.value,
            raMeasuredMap = activity.raMeasuredState.value,
            onResume = { activity.togglePauseMenu(false) },
            onReset = { hard ->
                synchronized(activity.coreLock) {
                    if (activity.corePtr != 0L) NativeCore.reset(activity.corePtr, hard)
                }
                activity.showTopToast(
                    activity.getString(if (hard) R.string.toast_reset_hard else R.string.toast_reset_soft),
                )
            },
            onSaveSlot = { slot -> activity.saveToSlot(slot) },
            onLoadSlot = { slot -> activity.loadFromSlot(slot) },
            onRewindStep = { activity.performRewindStep() },
            onToggleFastForward = { activity.applyFastForwardState(!activity.fastForwardState.value, showBanner = true) },
            onToggleKeyboard = { activity.keyboardVisibleState.value = !activity.keyboardVisibleState.value },
            onOpenTapeDeck = { activity.openTapeDeckOnly() },
            onCaptureScreenshot = { activity.captureScreenshot() },
            onOpenConsoleSkins = { activity.showSkinsDialogState.value = true },
            onOpenOverlayManager = { activity.showOverlayDialogState.value = true },
            onOpenMagicStudio = { activity.showMagicStudioState.value = true },
            onOpenLayoutEditor = {
                activity.startActivity(
                    LayoutEditorActivity.createIntent(activity, activity.activeSystem, activity.romEntry.uriString),
                )
            },
            onOpenSettings = { activity.startActivity(Intent(activity, SettingsActivity::class.java)) },
            onOpenRaLogin = { activity.showRaLoginDialogState.value = true },
            onToggleHardcoreMode = { wantHardcore ->
                if (wantHardcore) {
                    activity.showHardcoreConfirmState.value = true
                } else {
                    SpectrumPrefs.setRaHardcore(false)
                    activity.applyCheatsToCore(
                        SpectrumPrefs.getCheatsForRom(RomRepository.getRomStorageKey(activity.romEntry)),
                    )
                }
            },
            onSelectSystemAndModel = { sys, sub ->
                activity.activeSystem = sys
                activity.activeSubmodel = sub
                synchronized(activity.coreLock) {
                    if (activity.corePtr != 0L) {
                        NativeCore.selectSystem(activity.corePtr, sys.sysId, sub)
                        activity.applyNativeConfig()
                    }
                }
            },
            onSetCompilerMode = { mode ->
                SpectrumPrefs.updateCoreConfig {
                    it.copy(jitMode = mode, compilerProfile = NativeCore.jitModeToProfile(mode))
                }
                synchronized(activity.coreLock) {
                    if (activity.corePtr != 0L) NativeCore.setCompilerMode(activity.corePtr, mode)
                }
                activity.refreshTelemetryNow()
            },
            onApplyConfig = {
                activity.applyNativeConfig()
                activity.applyPostProcessParams()
                NativeCore.setLibrashaderPreset(SpectrumPrefs.getOverlayProfile(activity.activeSystem).retroArchShaderPath)
                activity.requestVideoRender()
            },
            onCheatsUpdated = { list -> activity.applyCheatsToCore(list) },
            onRamResetSearch = { reg, sz ->
                synchronized(activity.coreLock) {
                    if (activity.corePtr != 0L) NativeCore.memSearchReset(activity.corePtr, reg, sz) else 0
                }
            },
            onRamFilterSearch = { op, target ->
                synchronized(activity.coreLock) {
                    if (activity.corePtr != 0L) NativeCore.memSearchFilter(activity.corePtr, op, target) else 0
                }
            },
            onRamFetchResults = {
                val raw = synchronized(activity.coreLock) {
                    if (activity.corePtr != 0L) NativeCore.memSearchResults(activity.corePtr, 60) else IntArray(0)
                }
                buildList(raw.size / 2) {
                    var i = 0
                    while (i + 1 < raw.size) {
                        add(RamSearchHit(raw[i], raw[i + 1]))
                        i += 2
                    }
                }
            },
            onOpenMultiplayer = {
                activity.showMultiplayerDialogState.value = true
            },
            onToggleSwapPlayers = {
                SpectrumPrefs.updateCoreConfig { it.copy(swapPlayers = !it.swapPlayers) }
                activity.playerPortRouter.playersSwapped = SpectrumPrefs.coreConfigState.value.swapPlayers
                activity.gamepadJoyMask = 0
                activity.gamepadP2JoyMask = 0
                activity.dpadJoyMask = 0
                activity.dpadP2JoyMask = 0
                activity.pushCombinedJoystick()
                activity.showTopToast(activity.getString(R.string.toast_players_swapped))
            },
            onExitGame = { activity.finish() },
        )
    }

    // Tape Deck Modal (completely decoupled from Pause Menu!)
    if (activity.showTapeDeckState.value) {
        TapeDeckDialog(
            mediaFileName = activity.romEntry.fileName,
            onTapePlay = { synchronized(activity.coreLock) { if (activity.corePtr != 0L) NativeCore.tapePlay(activity.corePtr) } },
            onTapeStop = { synchronized(activity.coreLock) { if (activity.corePtr != 0L) NativeCore.tapeStop(activity.corePtr) } },
            onTapeRewind = { synchronized(activity.coreLock) { if (activity.corePtr != 0L) NativeCore.tapeRewind(activity.corePtr) } },
            onTypeLoadMacro = { synchronized(activity.coreLock) { if (activity.corePtr != 0L) NativeCore.typeText(activity.corePtr, "LOAD \"\"\r") } },
            onConfigChanged = { activity.applyNativeConfig() },
            onDismiss = { activity.closeTapeDeckOnly() },
        )
    }

    if (activity.showSkinsDialogState.value) {
        ConsoleSkinPickerDialog(
            initialSystem = activity.activeSystem,
            onDismiss = { activity.showSkinsDialogState.value = false },
        )
    }

    if (activity.showOverlayDialogState.value) {
        OverlayPickerDialog(
            initialSystem = activity.activeSystem,
            romUri = activity.romEntry.uriString,
            romTitle = activity.romEntry.displayTitle,
            onOpenMagicStudio = {
                activity.showOverlayDialogState.value = false
                activity.showMagicStudioState.value = true
            },
            onShaderChanged = { sys, path ->
                if (sys == activity.activeSystem) {
                    NativeCore.setLibrashaderPreset(path)
                    activity.requestVideoRender()
                }
            },
            onDismiss = { activity.showOverlayDialogState.value = false },
        )
    }

    if (activity.showMagicStudioState.value) {
        MagicControlsStudioDialog(
            system = activity.activeSystem,
            romKey = activity.romEntry.uriString,
            gameTitle = activity.romEntry.displayTitle,
            detectedSchemeName = resolvedScheme.schemeName,
            onOpenPositionEditor = { _ ->
                activity.showMagicStudioState.value = false
                activity.startActivity(
                    LayoutEditorActivity.createIntent(activity, activity.activeSystem, activity.romEntry.uriString),
                )
            },
            onDismiss = { activity.showMagicStudioState.value = false },
        )
    }

    if (activity.showBootSplashState.value) {
        Console3DBootScreen(
            statusText = "STORM CORE - ${activity.activeSystem.findSubmodel(activity.activeSubmodel).label}",
            onFinished = { activity.showBootSplashState.value = false },
        )
    }

    if (activity.showRaLoginDialogState.value) {
        RetroAchievementsAccountDialog(
            onHardcoreChanged = { wantHc ->
                if (wantHc) {
                    activity.showHardcoreConfirmState.value = true
                } else {
                    SpectrumPrefs.setRaHardcore(false)
                    activity.applyCheatsToCore(
                        SpectrumPrefs.getCheatsForRom(RomRepository.getRomStorageKey(activity.romEntry)),
                    )
                }
            },
            onDismiss = { activity.showRaLoginDialogState.value = false },
        )
    }

    if (activity.showMultiplayerDialogState.value) {
        MultiplayerHubOverlay(
            nativeHandle = activity.corePtr,
            romTitle = activity.romEntry.displayTitle,
            sharedRelayClient = activity.netplayRelayClient,
            sharedRelayScope = activity.ioScope,
            onDismiss = { activity.showMultiplayerDialogState.value = false },
        )
    }

    if (activity.showHardcoreConfirmState.value) {
        RaSwitchToHardcoreConfirmDialog(
            onConfirm = {
                SpectrumPrefs.setRaHardcore(true)
                synchronized(activity.coreLock) {
                    if (activity.corePtr != 0L) {
                        NativeCore.cheatsClear(activity.corePtr)
                        NativeCore.reset(activity.corePtr, true)
                    }
                }
                activity.showHardcoreConfirmState.value = false
                activity.togglePauseMenu(false)
            },
            onDismiss = { activity.showHardcoreConfirmState.value = false },
        )
    }
}
