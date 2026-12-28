package com.stormspectrum.emulator.ui.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RetroArchShaderPreset
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormChoiceOption
import com.stormspectrum.emulator.ui.common.StormSettingsChoiceDialog
import com.stormspectrum.emulator.ui.common.StormShaderGalleryDialog
import com.stormspectrum.emulator.ui.emulator.MultiplayerHubOverlay
import com.stormspectrum.emulator.ui.emulator.overlay.MagicControlsStudioDialog
import com.stormspectrum.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinPickerDialog
import com.stormspectrum.emulator.ui.theme.findComponentActivity
import com.stormspectrum.emulator.update.DualMirrorUpdateBundle
import com.stormspectrum.emulator.update.StormUpdateDialog
import com.stormspectrum.emulator.update.StormUpdateInfoDialog
import com.stormspectrum.emulator.update.StormUpdateInfoMode
import com.stormspectrum.emulator.update.StormUpdateMirrorClient
import com.stormspectrum.emulator.update.StormUpdateProgressDialog
import com.stormspectrum.emulator.update.StormUpdateSession
import com.stormspectrum.emulator.update.UpdateDownloadState
import ru.stormgames.spectrum.NativeCore
import java.io.File


@Composable
internal fun SettingsOverlayDialogs(
    cfg: SpectrumCoreConfig,
    activeSys: SpectrumSystem,
    vkSupported: Boolean,
    cleanAppVer: String,
    dlg: SettingsDialogFlags,
    searchOpen: Boolean,
    searchQuery: String,
    searchIndex: List<SettingsSearchEntry>,
    onSearchQueryChange: (String) -> Unit,
    onNavigateToPage: (SettingsPage) -> Unit,
    onCloseSearch: () -> Unit,
    skinDialogSystem: SpectrumSystem?,
    onDismissSkinDialog: () -> Unit,
    showMultiplayerDialog: Boolean,
    onDismissMultiplayer: () -> Unit,
    overlayDialogSystem: SpectrumSystem?,
    onDismissOverlayDialog: () -> Unit,
    magicStudioSystem: SpectrumSystem?,
    onDismissMagicStudio: () -> Unit,
    onOpenLayoutEditor: (SpectrumSystem) -> Unit,
    shaderTabSystem: SpectrumSystem,
    selectedControlSystem: SpectrumSystem,
    shaderPresets: List<RetroArchShaderPreset>,
    shaderPassRefresh: Int,
    onBumpShaderPassRefresh: () -> Unit,
    biosTick: Int,
    onImportBios: () -> Unit,
    foundUpdate: DualMirrorUpdateBundle?,
    onClearFoundUpdate: () -> Unit,
    activeProgressVersion: String?,
    onSetActiveProgressVersion: (String?) -> Unit,
    sessionDownloadState: UpdateDownloadState,
    sessionBackgrounded: Boolean,
    updateInfoDialog: Pair<StormUpdateInfoMode, String?>?,
    onClearUpdateInfoDialog: () -> Unit,
    runManualUpdateCheck: () -> Unit,
) {
    val context = LocalContext.current
    if (searchOpen) {
        SettingsSearchModalDialog(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            entries = searchIndex,
            onSelectEntry = { entry ->
                onNavigateToPage(entry.page)
                onCloseSearch()
                onSearchQueryChange("")
            },
            onDismiss = {
                onCloseSearch()
                onSearchQueryChange("")
            },
        )
    }

    skinDialogSystem?.let { sys ->
        ConsoleSkinPickerDialog(initialSystem = sys, onDismiss = { onDismissSkinDialog() })
    }

    if (dlg.showBiosManagerDialog) {
        SpectrumBiosManagerDialog(
            biosTick = biosTick,
            onImportBios = onImportBios,
            onDismiss = { dlg.showBiosManagerDialog = false },
        )
    }

    if (showMultiplayerDialog) {
        MultiplayerHubOverlay(onDismiss = { onDismissMultiplayer() })
    }

    overlayDialogSystem?.let { sys ->
        OverlayPickerDialog(initialSystem = sys, onDismiss = { onDismissOverlayDialog() })
    }

    magicStudioSystem?.let { sys ->
        val detectedScheme = remember(sys) {
            SpectrumGameControlDb.resolveForGame("", sys, 0, SpectrumJoystickMode.AUTO)
        }
        MagicControlsStudioDialog(
            system = sys,
            romKey = "",
            gameTitle = sys.fullName,
            detectedSchemeName = detectedScheme.schemeName,
            onOpenPositionEditor = { _ ->
                onDismissMagicStudio()
                onOpenLayoutEditor(sys)
            },
            onDismiss = { onDismissMagicStudio() },
        )
    }

    if (dlg.showShaderPresetChoice) {
        val activeShaderPath = SpectrumPrefs.getOverlayProfile(shaderTabSystem).retroArchShaderPath
        StormShaderGalleryDialog(
            activeShaderPath = activeShaderPath,
            initialPresets = shaderPresets,
            onApply = { chosen ->
                SpectrumPrefs.updateOverlayProfile(shaderTabSystem) { it.copy(retroArchShaderPath = chosen.path) }
                runCatching { NativeCore.setLibrashaderPreset(chosen.path) }
                dlg.showShaderPresetChoice = false
            },
            onDismiss = { dlg.showShaderPresetChoice = false },
        )
    }

    if (dlg.showVirtualJoyModeChoice) {
        val modes = SpectrumJoystickMode.entries
        val curProtocol = SpectrumPrefs.getOverlayProfile(selectedControlSystem).joystickProtocol
        val curMode = SpectrumJoystickMode.fromId(curProtocol)
        val selIdx = modes.indexOf(curMode).coerceAtLeast(0)
        val modeLabels = modes.map { mode ->
            when (mode) {
                SpectrumJoystickMode.AUTO -> stringResource(R.string.joy_auto_smart)
                SpectrumJoystickMode.KEMPSTON -> stringResource(R.string.joy_kempston)
                SpectrumJoystickMode.SINCLAIR_1 -> stringResource(R.string.joy_sinclair1)
                SpectrumJoystickMode.SINCLAIR_2 -> stringResource(R.string.joy_sinclair2)
                SpectrumJoystickMode.CURSOR -> stringResource(R.string.joy_cursor)
                SpectrumJoystickMode.QAOP_SPACE -> stringResource(R.string.joy_qaop_space)
                SpectrumJoystickMode.ZX_KM_ENTER -> stringResource(R.string.joy_zx_km_enter)
                    SpectrumJoystickMode.FULLER -> stringResource(R.string.joy_fuller)
                    SpectrumJoystickMode.CUSTOM_KEYS -> stringResource(R.string.joy_custom_redefine)
            }
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.overlay_section_joy_protocol),
            subtitle = modeLabels[selIdx],
            icon = Icons.Filled.Gamepad,
            options = modeLabels.map { StormChoiceOption(title = it) },
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = modes.getOrElse(idx) { SpectrumJoystickMode.AUTO }
                SpectrumPrefs.updateOverlayProfile(selectedControlSystem) { it.copy(joystickProtocol = chosen.id) }
            },
            onDismiss = { dlg.showVirtualJoyModeChoice = false },
        )
    }

    if (dlg.showRightStickModeChoice) {
        val rsModes = RightStickMode.entries
        val curRsMode = RightStickMode.fromId(SpectrumPrefs.getOverlayProfile(selectedControlSystem).rightStickMode)
        val selIdx = rsModes.indexOf(curRsMode).coerceAtLeast(0)
        val opts = rsModes.map { mode ->
            val titleRes = when (mode) {
                RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston
                RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1
                RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2
                RightStickMode.CURSOR -> R.string.rstick_mode_cursor
                RightStickMode.MOUSE -> R.string.rstick_mode_mouse
                RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom
            }
            val descRes = when (mode) {
                RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston_desc
                RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1_desc
                RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2_desc
                RightStickMode.CURSOR -> R.string.rstick_mode_cursor_desc
                RightStickMode.MOUSE -> R.string.rstick_mode_mouse_desc
                RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom_desc
            }
            StormChoiceOption(
                title = stringResource(titleRes),
                subtitle = stringResource(descRes),
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.right_stick_mode_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Gamepad,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = rsModes.getOrElse(idx) { RightStickMode.KEMPSTON }
                SpectrumPrefs.updateOverlayProfile(selectedControlSystem) { it.copy(rightStickMode = chosen.id) }
            },
            onDismiss = { dlg.showRightStickModeChoice = false },
        )
    }

    val activeShaderPathForDialog = SpectrumPrefs.getOverlayProfile(shaderTabSystem).retroArchShaderPath
    if (dlg.showShaderPassFilterChoice && activeShaderPathForDialog.isNotBlank()) {
        val pass0 = remember(activeShaderPathForDialog, shaderPassRefresh) {
            ShaderRepository.readPresetPass0Options(activeShaderPathForDialog)
        }
        val opts = listOf(
            false to stringResource(R.string.shader_filter_nearest),
            true to stringResource(R.string.shader_filter_linear),
        )
        val selIdx = if (pass0.filterLinear) 1 else 0
        StormSettingsChoiceDialog(
            title = stringResource(R.string.shader_pass0_filter_card_title),
            subtitle = opts[selIdx].second,
            icon = Icons.Filled.Tune,
            options = opts.map { StormChoiceOption(title = it.second) },
            selectedIndex = selIdx,
            onSelect = { idx ->
                val linearVal = opts.getOrElse(idx) { opts.first() }.first
                val newPath = ShaderRepository.updatePresetPass0Options(
                    presetPath = activeShaderPathForDialog,
                    filterLinear = linearVal,
                    scaleType = pass0.scaleType,
                    scale = pass0.scale,
                    context = context,
                )
                SpectrumPrefs.updateOverlayProfile(shaderTabSystem) { it.copy(retroArchShaderPath = newPath) }
                runCatching { NativeCore.setLibrashaderPreset(newPath) }
                onBumpShaderPassRefresh()
            },
            onDismiss = { dlg.showShaderPassFilterChoice = false },
        )
    }

    if (dlg.showShaderPassScaleChoice && activeShaderPathForDialog.isNotBlank()) {
        val pass0 = remember(activeShaderPathForDialog, shaderPassRefresh) {
            ShaderRepository.readPresetPass0Options(activeShaderPathForDialog)
        }
        val isCustomClone = activeShaderPathForDialog.endsWith("_custom.slangp")
        val scaleChoices = listOf(
            Triple(stringResource(R.string.shader_scale_default), "viewport", "1.0") to true,
            Triple("1x", "source", "1.0") to false,
            Triple("2x", "source", "2.0") to false,
            Triple("3x", "source", "3.0") to false,
            Triple("4x", "source", "4.0") to false,
            Triple(stringResource(R.string.shader_scale_viewport), "viewport", "1.0") to false,
        )
        val selIdx = scaleChoices.indexOfFirst { (spec, isDefaultBtn) ->
            val (_, st, sc) = spec
            when {
                isDefaultBtn -> !isCustomClone && pass0.scaleType == "viewport"
                st == "viewport" -> (isCustomClone || !File(activeShaderPathForDialog).parentFile?.name.equals("shaders", true)) && pass0.scaleType == "viewport"
                else -> pass0.scaleType == "source" && pass0.scale.startsWith(sc.substringBefore('.'))
            }
        }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.shader_pass0_scale_card_title),
            subtitle = scaleChoices[selIdx].first.first,
            icon = Icons.Filled.AspectRatio,
            options = scaleChoices.map { StormChoiceOption(title = it.first.first) },
            selectedIndex = selIdx,
            onSelect = { idx ->
                val (spec, isDefaultBtn) = scaleChoices.getOrElse(idx) { scaleChoices.first() }
                val (_, st, sc) = spec
                val curFile = File(activeShaderPathForDialog)
                val builtInOrig = if (isDefaultBtn && isCustomClone) {
                    File(ShaderRepository.shadersDir(context), curFile.name.removeSuffix("_custom.slangp") + ".slangp")
                        .takeIf { it.isFile }
                } else {
                    null
                }
                val newPath = if (builtInOrig != null) {
                    builtInOrig.absolutePath
                } else {
                    ShaderRepository.updatePresetPass0Options(
                        presetPath = activeShaderPathForDialog,
                        filterLinear = pass0.filterLinear,
                        scaleType = st,
                        scale = sc,
                        context = context,
                    )
                }
                SpectrumPrefs.updateOverlayProfile(shaderTabSystem) { it.copy(retroArchShaderPath = newPath) }
                runCatching { NativeCore.setLibrashaderPreset(newPath) }
                onBumpShaderPassRefresh()
            },
            onDismiss = { dlg.showShaderPassScaleChoice = false },
        )
    }
    SettingsSystemVideoDialogs(
        cfg = cfg,
        activeSys = activeSys,
        vkSupported = vkSupported,
        dlg = dlg,
    )
    SettingsAudioGeneralDialogs(
        cfg = cfg,
        cleanAppVer = cleanAppVer,
        dlg = dlg,
    )

    val hostActivity = remember(context) { context.findComponentActivity() }
    val showProgModal = activeProgressVersion != null &&
        !sessionBackgrounded &&
        sessionDownloadState !is UpdateDownloadState.Idle

    if (showProgModal) {
        StormUpdateProgressDialog(
            version = activeProgressVersion ?: foundUpdate?.primary?.version.orEmpty(),
            downloadState = sessionDownloadState,
            onMoveToBackground = { StormUpdateSession.moveToBackground() },
            onCancelDownload = {
                StormUpdateSession.cancelDownload()
                onSetActiveProgressVersion(null)
            },
            onInstallApk = { apk ->
                val act = hostActivity
                if (act != null) {
                    StormUpdateMirrorClient.installApkWithPermissionCheck(act, apk)
                } else {
                    StormUpdateMirrorClient.installApk(context, apk)
                }
            },
        )
    } else {
        foundUpdate?.let { res ->
            StormUpdateDialog(
                release = res.primary,
                stormRelease = res.stormRelease,
                githubRelease = res.githubRelease,
                preferredSource = cfg.updateSourcePref,
                downloadState = sessionDownloadState,
                onStartDownload = { selectedRel ->
                    onSetActiveProgressVersion(selectedRel.version)
                    onClearFoundUpdate()
                    StormUpdateSession.startDownload(context, res, selectedRel)
                },
                onInstallApk = { apk ->
                    val act = hostActivity
                    if (act != null) {
                        StormUpdateMirrorClient.installApkWithPermissionCheck(act, apk)
                    } else {
                        StormUpdateMirrorClient.installApk(context, apk)
                    }
                },
                onSkipVersion = {
                    SpectrumPrefs.setSkippedUpdateVersion(res.primary.version)
                    onClearFoundUpdate()
                },
                onDismiss = { onClearFoundUpdate() },
            )
        }
    }

    updateInfoDialog?.let { (infoMode, infoMsg) ->
        StormUpdateInfoDialog(
            mode = infoMode,
            message = infoMsg,
            onRetry = if (infoMode == StormUpdateInfoMode.ERROR) runManualUpdateCheck else null,
            onDismiss = { onClearUpdateInfoDialog() },
        )
    }
    if (dlg.showChangelogDialog) {
        com.stormspectrum.emulator.update.StormAppChangelogDialog(
            onDismiss = { dlg.showChangelogDialog = false },
        )
    }
}
