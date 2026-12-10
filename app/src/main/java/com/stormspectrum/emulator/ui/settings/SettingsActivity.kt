package com.stormspectrum.emulator.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import com.stormspectrum.emulator.BuildConfig
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.BoxArtRepository
import com.stormspectrum.emulator.data.RetroArchShaderPreset
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.data.StormSpectrumStorage
import com.stormspectrum.emulator.model.AppOrientation
import com.stormspectrum.emulator.model.PhysicalAction
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormBottomBackBar
import com.stormspectrum.emulator.ui.common.StormChoiceOption
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSeekBarPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.common.StormSettingsChoiceDialog
import com.stormspectrum.emulator.ui.common.StormShaderGalleryDialog
import com.stormspectrum.emulator.ui.common.stormBottomSystemBarPadding
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.emulator.MultiplayerHubOverlay
import com.stormspectrum.emulator.ui.emulator.overlay.ButtonThemeManager
import com.stormspectrum.emulator.ui.emulator.overlay.LayoutEditorActivity
import com.stormspectrum.emulator.ui.emulator.overlay.MagicControlsStudioDialog
import com.stormspectrum.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinPickerDialog
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.ui.ra.RetroAchievementsSettingsContent
import com.stormspectrum.emulator.ui.theme.ACCENT_PRESETS
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import com.stormspectrum.emulator.ui.theme.Theme
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.findComponentActivity
import com.stormspectrum.emulator.ui.theme.watermelon
import com.stormspectrum.emulator.update.DualMirrorUpdateBundle
import com.stormspectrum.emulator.update.StormUpdateDialog
import com.stormspectrum.emulator.update.StormUpdateInfoDialog
import com.stormspectrum.emulator.update.StormUpdateInfoMode
import com.stormspectrum.emulator.update.StormUpdateMirrorClient
import com.stormspectrum.emulator.update.StormUpdateProgressDialog
import com.stormspectrum.emulator.update.StormUpdateSession
import com.stormspectrum.emulator.update.UpdateCheckResult
import com.stormspectrum.emulator.update.UpdateDownloadState
import com.stormspectrum.emulator.vulkandriver.GraphicsTelemetry
import com.stormspectrum.emulator.vulkandriver.VulkanDriverManager
import com.stormspectrum.emulator.vulkandriver.VulkanDriverManagerSheet
import com.stormspectrum.emulator.vulkandriver.VulkanDriverRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.stormgames.spectrum.CompilerStats
import ru.stormgames.spectrum.NativeCore
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

private enum class SettingsPage {
    HOME,
    SYSTEM,
    VIDEO,
    AUDIO,
    CONTROLS,
    GAMEPAD,
    SAVE_FILES,
    RETRO_ACHIEVEMENTS,
    LIBRARY,
    GENERAL,
    ABOUT,
}

private data class SettingsSearchEntry(
    val title: String,
    val categoryTitle: String,
    val page: SettingsPage,
    val icon: ImageVector,
)

class SettingsActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_INITIAL_SECTION = "extra_initial_section"
        const val EXTRA_IN_GAME = "extra_in_game"
    }

    private val awaitingActionState = mutableStateOf<PhysicalAction?>(null)
    private var pendingShaderSystem: SpectrumSystem = SpectrumSystem.ZX_SPECTRUM
    private val shaderRefreshTick = mutableIntStateOf(0)
    private val biosRefreshTick = mutableIntStateOf(0)

    private val biosFilePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importBiosFile(uri)
        }
    }

    private val shaderImportPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                val docName = runCatching { DocumentFile.fromSingleUri(this@SettingsActivity, uri)?.name }.getOrNull()
                val imported = ShaderRepository.importCustomShader(this@SettingsActivity, uri, docName)
                if (imported != null) {
                    SpectrumPrefs.updateOverlayProfile(pendingShaderSystem) { it.copy(retroArchShaderPath = imported.path) }
                    runCatching { NativeCore.setLibrashaderPreset(imported.path) }
                    shaderRefreshTick.intValue++
                    Toast.makeText(this@SettingsActivity, getString(R.string.shader_import_success, imported.name), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@SettingsActivity, getString(R.string.shader_import_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private val backupExportPicker = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.openOutputStream(uri)?.use { it.write(SpectrumPrefs.exportAllPrefsJson().toByteArray()) }
                Toast.makeText(this, getString(R.string.export_backup), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val romFolderPicker = registerForActivityResult(
        com.stormspectrum.emulator.data.DirectoryPickerContract()
    ) { uri ->
        if (uri != null) {
            com.stormspectrum.emulator.data.DirectoryPickerContract.takePersistableUriPermissionSafe(
                contentResolver,
                uri,
            )
            SpectrumPrefs.addRomFolder(uri.toString())
            lifecycleScope.launch {
                RomRepository.scanFolders(this@SettingsActivity)
            }
            Toast.makeText(this, getString(R.string.add_rom_folder), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SpectrumPrefs.init(this)
        MagicProfileRepository.init(this)
        AppThemeManager.init(this)
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyEdgeToEdgeTheme(this)
        AppThemeManager.applyImmersiveFullscreen(this)

        val launchedInGame = intent.getBooleanExtra("in_game", false) ||
            intent.getBooleanExtra(EXTRA_IN_GAME, false)
        val initialPage = when (intent.getStringExtra(EXTRA_INITIAL_SECTION)?.uppercase()) {
            "SYSTEM", "SYSTEM_CORE" -> SettingsPage.SYSTEM
            "VIDEO", "VIDEO_SHADERS" -> SettingsPage.VIDEO
            "AUDIO" -> SettingsPage.AUDIO
            "CONTROLS" -> SettingsPage.CONTROLS
            "GAMEPAD" -> SettingsPage.GAMEPAD
            "SAVE_FILES" -> SettingsPage.SAVE_FILES
            "RETRO_ACHIEVEMENTS", "ACHIEVEMENTS" -> SettingsPage.RETRO_ACHIEVEMENTS
            "LIBRARY" -> SettingsPage.LIBRARY
            "BIOS_STORAGE" -> SettingsPage.SYSTEM
            "GENERAL", "APPEARANCE" -> SettingsPage.GENERAL
            "ABOUT", "ABOUT_UPDATES" -> SettingsPage.ABOUT
            else -> SettingsPage.HOME
        }

        setContent {
            StormWatermelonTheme {
                SettingsScreen(
                    initialPage = initialPage,
                    awaitingAction = awaitingActionState.value,
                    shaderTick = shaderRefreshTick.intValue,
                    biosTick = biosRefreshTick.intValue,
                    launchedInGame = launchedInGame,
                    onReturnToGame = {
                        setResult(RESULT_OK, Intent().putExtra("return_direct_to_game", true))
                        finish()
                    },
                    onCloseActivity = { finish() },
                    onImportBios = { biosFilePicker.launch(arrayOf("*/*")) },
                    onImportShader = { sys ->
                        pendingShaderSystem = sys
                        shaderImportPicker.launch(arrayOf("*/*"))
                    },
                    onOpenLayoutEditor = { sys ->
                        startActivity(LayoutEditorActivity.createIntent(this@SettingsActivity, sys))
                    },
                    onStartBindKey = { action -> awaitingActionState.value = action },
                    onCancelBindKey = { awaitingActionState.value = null },
                    onExportBackup = { backupExportPicker.launch("storm_spectrum_backup.json") },
                    onAddRomFolder = {
                        romFolderPicker.launch(
                            com.stormspectrum.emulator.data.DirectoryPickerContract.defaultGamesInitialUri(),
                        )
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppThemeManager.applyImmersiveFullscreen(this)
        StormUpdateSession.retryPendingInstallIfPermitted(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            AppThemeManager.applyImmersiveFullscreen(this)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val target = awaitingActionState.value
        if (target != null && event.action == KeyEvent.ACTION_DOWN) {
            if (event.keyCode != KeyEvent.KEYCODE_BACK) {
                SpectrumPrefs.setKeyCodeForAction(target, event.keyCode)
            }
            awaitingActionState.value = null
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun importBiosFile(uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            val doc = DocumentFile.fromSingleUri(this@SettingsActivity, uri)
            val name = (doc?.name ?: "firmware.rom").replace(Regex("[^A-Za-z0-9._-]"), "_")
            val biosDir = StormSpectrumStorage.getBiosDir(this@SettingsActivity).apply { mkdirs() }
            val dst = File(biosDir, name)
            val ok = runCatching {
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dst).use { out -> input.copyTo(out) }
                }
                true
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                biosRefreshTick.intValue++
                Toast.makeText(
                    this@SettingsActivity,
                    if (ok) getString(R.string.bios_imported_fmt, name) else getString(R.string.bios_import_fail),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
}

private class SettingsDialogFlags {
    var showVulkanDriverSheet by mutableStateOf(false)
    var showActiveSystemChoice by mutableStateOf(false)
    var showSubmodelChoice by mutableStateOf(false)
    var showJitModeChoice by mutableStateOf(false)
    var showCpuTurboChoice by mutableStateOf(false)
    var showJoystickChoice by mutableStateOf(false)
    var showFastForwardChoice by mutableStateOf(false)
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
    var showAudioInterpChoice by mutableStateOf(false)
    var showAudioHighpassChoice by mutableStateOf(false)
    var showAyStereoChoice by mutableStateOf(false)
    var showPeriodicSaveChoice by mutableStateOf(false)
    var showCardStyleChoice by mutableStateOf(false)
    var showDisplayNameChoice by mutableStateOf(false)
    var showThemeChoice by mutableStateOf(false)
    var showAccentChoice by mutableStateOf(false)
    var showLanguageChoice by mutableStateOf(false)
    var showOrientationChoice by mutableStateOf(false)
    var showUpdateChannelChoice by mutableStateOf(false)
    var showUpdateSourceChoice by mutableStateOf(false)
    var showResetAllConfirm by mutableStateOf(false)
    var showLicensesDialog by mutableStateOf(false)
    var showShaderPassFilterChoice by mutableStateOf(false)
    var showShaderPassScaleChoice by mutableStateOf(false)
    var showShaderPresetChoice by mutableStateOf(false)
    var showFastForwardModeChoice by mutableStateOf(false)
    var showVirtualJoyModeChoice by mutableStateOf(false)
    var showRightStickModeChoice by mutableStateOf(false)
}

@Composable
private fun SettingsScreen(
    initialPage: SettingsPage,
    awaitingAction: PhysicalAction?,
    shaderTick: Int,
    biosTick: Int,
    launchedInGame: Boolean,
    onReturnToGame: () -> Unit,
    onCloseActivity: () -> Unit,
    onImportBios: () -> Unit,
    onImportShader: (SpectrumSystem) -> Unit,
    onOpenLayoutEditor: (SpectrumSystem) -> Unit,
    onStartBindKey: (PhysicalAction) -> Unit,
    onCancelBindKey: () -> Unit,
    onExportBackup: () -> Unit,
    onAddRomFolder: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cfg by SpectrumPrefs.coreConfigState
    val configuration = LocalConfiguration.current
    val isTabletTwoCol = configuration.screenWidthDp >= 600

    var currentPageName by rememberSaveable { mutableStateOf(initialPage.name) }
    val currentPage = runCatching { SettingsPage.valueOf(currentPageName) }.getOrDefault(SettingsPage.HOME)
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var shaderTabSystem by remember { mutableStateOf(SpectrumSystem.fromSysId(cfg.activeSystem)) }
    var selectedControlSystem by rememberSaveable { mutableStateOf(SpectrumSystem.fromSysId(cfg.activeSystem)) }
    var skinDialogSystem by remember { mutableStateOf<SpectrumSystem?>(null) }
    var overlayDialogSystem by remember { mutableStateOf<SpectrumSystem?>(null) }
    var magicStudioSystem by remember { mutableStateOf<SpectrumSystem?>(null) }
    var showMultiplayerDialog by remember { mutableStateOf(false) }
    var shaderPassRefresh by remember { mutableIntStateOf(0) }
    val dlg = remember { SettingsDialogFlags() }
    var foundUpdate by remember { mutableStateOf<DualMirrorUpdateBundle?>(null) }
    var activeProgressVersion by remember { mutableStateOf<String?>(null) }
    var updateInfoDialog by remember { mutableStateOf<Pair<StormUpdateInfoMode, String?>?>(null) }
    var updateStatus by remember { mutableStateOf<String?>(null) }
    val sessionDownloadState by StormUpdateSession.state.collectAsState()
    val sessionBackgrounded by StormUpdateSession.isBackgrounded.collectAsState()
    val cleanAppVer = remember {
        val raw = BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V")
        if (raw.isBlank()) "1.6.0" else raw
    }

    val runManualUpdateCheck: () -> Unit = {
        updateStatus = context.getString(R.string.update_checking)
        scope.launch {
            when (
                val res = StormUpdateMirrorClient.checkLatestUpdateDetailed(
                    preferredSource = SpectrumPrefs.coreConfigState.value.updateSourcePref,
                    updateChannel = SpectrumPrefs.coreConfigState.value.updateChannel,
                )
            ) {
                is UpdateCheckResult.Available -> {
                    foundUpdate = res.bundle
                    val cleanRelVer = res.bundle.primary.version.trim().removePrefix("v").removePrefix("V")
                    updateStatus = context.getString(R.string.update_available_fmt, cleanRelVer)
                }
                is UpdateCheckResult.UpToDate -> {
                    updateStatus = context.getString(R.string.update_latest, cleanAppVer)
                    updateInfoDialog = StormUpdateInfoMode.UP_TO_DATE to null
                }
                is UpdateCheckResult.Error -> {
                    updateStatus = context.getString(R.string.update_error_title)
                    updateInfoDialog = StormUpdateInfoMode.ERROR to res.message
                }
            }
        }
    }

    var gfxTelemetry by remember {
        mutableStateOf(
            GraphicsTelemetry(
                vulkanSupported = false,
                gpuName = "",
                vulkanDeviceApi = "",
                vulkanInstanceApi = "",
                glesVersion = "3.0",
            ),
        )
    }
    var compilerProbeStats by remember { mutableStateOf<CompilerStats?>(null) }
    var shaderPresets by remember { mutableStateOf<List<RetroArchShaderPreset>>(emptyList()) }

    LaunchedEffect(cfg.activeSystem, cfg.activeSubmodel, cfg.jitMode) {
        val (tel, probe) = withContext(Dispatchers.IO) {
            val t = VulkanDriverRepository.readGraphicsTelemetry(context)
            val p = runCatching {
                val ptr = NativeCore.create()
                if (ptr != 0L) {
                    NativeCore.selectSystem(ptr, cfg.activeSystem, cfg.activeSubmodel)
                    NativeCore.setCompilerMode(ptr, cfg.jitMode)
                    val raw = NativeCore.getCompilerStats(ptr)
                    NativeCore.destroy(ptr)
                    NativeCore.parseCompilerStats(raw)
                } else {
                    null
                }
            }.getOrNull()
            t to p
        }
        gfxTelemetry = tel
        compilerProbeStats = probe
    }

    LaunchedEffect(shaderTick) {
        shaderPresets = withContext(Dispatchers.IO) {
            ShaderRepository.listPresets(context)
        }
    }

    val vkSupported = gfxTelemetry.vulkanSupported
    val vkGpuName = gfxTelemetry.gpuName
    val librashaderReady = shaderPresets.isNotEmpty()
    val displayRefreshHz = remember { readDisplayRefreshHz(context) }

    val handleBack: () -> Unit = {
        if (awaitingAction != null) {
            onCancelBindKey()
        } else if (searchOpen) {
            searchOpen = false
            searchQuery = ""
        } else if (currentPage == SettingsPage.GAMEPAD) {
            currentPageName = SettingsPage.CONTROLS.name
        } else if (currentPage == SettingsPage.HOME) {
            onCloseActivity()
        } else {
            currentPageName = SettingsPage.HOME.name
        }
    }

    BackHandler(onBack = handleBack)

    val activeSys = SpectrumSystem.fromSysId(cfg.activeSystem)
    val submodelLabel = if (cfg.activeSubmodel == NativeCore.MODEL_AUTO) {
        stringResource(R.string.submodel_auto)
    } else {
        activeSys.findSubmodel(cfg.activeSubmodel).label
    }
    val compilerProfile = NativeCore.normalizeCompilerProfile(cfg.compilerProfile.ifBlank { NativeCore.jitModeToProfile(cfg.jitMode) })
    val jitLabel = when (compilerProfile) {
        NativeCore.COMPILER_PROFILE_COMPATIBILITY -> stringResource(R.string.compiler_profile_compatibility)
        NativeCore.COMPILER_PROFILE_BALANCED -> stringResource(R.string.compiler_profile_balanced)
        NativeCore.COMPILER_PROFILE_PERFORMANCE -> stringResource(R.string.compiler_profile_performance)
        NativeCore.COMPILER_PROFILE_ULTRA -> stringResource(R.string.compiler_profile_ultra)
        else -> stringResource(R.string.compiler_profile_auto)
    }
    val jitDesc = when (compilerProfile) {
        NativeCore.COMPILER_PROFILE_COMPATIBILITY -> stringResource(R.string.compiler_profile_compatibility_desc)
        NativeCore.COMPILER_PROFILE_BALANCED -> stringResource(R.string.compiler_profile_balanced_desc)
        NativeCore.COMPILER_PROFILE_PERFORMANCE -> stringResource(R.string.compiler_profile_performance_desc)
        NativeCore.COMPILER_PROFILE_ULTRA -> stringResource(R.string.compiler_profile_ultra_desc)
        else -> stringResource(R.string.compiler_profile_auto_desc)
    }
    val cpuTurboLabel = if (cfg.cpuTurboMhz <= 0) stringResource(R.string.cpu_turbo_native) else "${cfg.cpuTurboMhz} MHz"
    val cpuTurboDesc = when (cfg.cpuTurboMhz) {
        7 -> stringResource(R.string.cpu_turbo_7_desc)
        14 -> stringResource(R.string.cpu_turbo_14_desc)
        28 -> stringResource(R.string.cpu_turbo_28_desc)
        56 -> stringResource(R.string.cpu_turbo_56_desc)
        else -> stringResource(R.string.cpu_turbo_native_desc)
    }

    val rendererShort = if (cfg.graphicsBackend == 1 && vkSupported) "Vulkan" else "OpenGL"
    val audioLatencyMs = when (cfg.audioLatency.coerceIn(0, 3)) {
        0 -> 16
        1 -> 32
        2 -> 48
        else -> 64
    }
    val audioInterpShort = stringResource(
        when (cfg.audioInterpMode) {
            NativeCore.INTERP_NEAREST -> R.string.aud_interp_nearest
            NativeCore.INTERP_HERMITE -> R.string.aud_interp_hermite
            else -> R.string.aud_interp_linear
        },
    )
    val periodicIntervalMin = (cfg.autoSaveIntervalSec / 60).coerceAtLeast(1)
    val periodicSub = if (cfg.autoSaveIntervalSec <= 0) {
        stringResource(R.string.off_label)
    } else if (cfg.autoSaveIntervalSec < 60) {
        "${cfg.autoSaveIntervalSec}s"
    } else {
        stringResource(R.string.save_periodic_min_fmt, periodicIntervalMin)
    }
    val folderCount = SpectrumPrefs.romFoldersState.value.size
    val cardStyleLabel = when (AppThemeManager.cardStyleState.value) {
        "3d_boxart" -> stringResource(R.string.card_style_3d)
        "flat_minimal" -> stringResource(R.string.card_style_minimal)
        else -> stringResource(R.string.card_style_glass)
    }
    val activeThemeName = themeOptionLabel(AppThemeManager.themeState.value)
    val langTagLabel = when (cfg.appLanguage) {
        "system", "" -> stringResource(R.string.lang_system)
        else -> cfg.appLanguage
    }
    val channelLabel = stringResource(if (cfg.updateChannel == "beta") R.string.update_channel_beta else R.string.update_channel_stable)
    val raUser = SpectrumPrefs.getRaUsername()

    val systemLiveSub = "STORM CORE • STORM COMPILER • ${activeSys.label} • $submodelLabel • $cpuTurboLabel"
    val videoLiveSub = "$rendererShort · ${stringResource(R.string.vid_scale_native_fmt, cfg.resolutionScale)}"
    val audioStateLabel = if (cfg.audioMuted) stringResource(R.string.off_label) else stringResource(R.string.aud_latency_ms_fmt, audioLatencyMs)
    val audioLiveSub = "$audioStateLabel · $audioInterpShort"
    val controlsLiveSub = "${stringResource(R.string.ctrl_gamepad)} · ${stringResource(R.string.skin_title)}"
    val saveFilesLiveSub = "${if (cfg.autoSaveOnExit) stringResource(R.string.save_auto_exit_title) else stringResource(R.string.off_label)} · $periodicSub"
    val libraryLiveSub = "${stringResource(R.string.rom_folders_count_fmt, folderCount)} · $cardStyleLabel"
    val generalLiveSub = "$activeThemeName · $langTagLabel"
    val aboutLiveSub = "STORM SPECTRUM $cleanAppVer · $channelLabel"
    val raLiveSub = if (raUser.isNotBlank() && SpectrumPrefs.getRaToken().isNotBlank()) {
        stringResource(R.string.ra_connected_as, "$raUser (${stringResource(R.string.unit_pts_fmt, SpectrumPrefs.getRaPoints())})")
    } else {
        stringResource(R.string.ra_not_connected)
    }

    val pageTitle = when (currentPage) {
        SettingsPage.HOME -> stringResource(R.string.settings)
        SettingsPage.SYSTEM -> stringResource(R.string.set_system_title)
        SettingsPage.VIDEO -> stringResource(R.string.set_video_title)
        SettingsPage.AUDIO -> stringResource(R.string.set_audio_title)
        SettingsPage.CONTROLS -> stringResource(R.string.set_controls_title)
        SettingsPage.GAMEPAD -> stringResource(R.string.ctrl_gamepad)
        SettingsPage.SAVE_FILES -> stringResource(R.string.set_save_files)
        SettingsPage.RETRO_ACHIEVEMENTS -> stringResource(R.string.set_ra_title)
        SettingsPage.LIBRARY -> stringResource(R.string.set_library_title)
        SettingsPage.GENERAL -> stringResource(R.string.set_general_title)
        SettingsPage.ABOUT -> stringResource(R.string.set_about_title)
    }
    val pageSubtitle = when (currentPage) {
        SettingsPage.HOME -> stringResource(R.string.settings_sub_home)
        SettingsPage.SYSTEM -> stringResource(R.string.settings_sub_system)
        SettingsPage.VIDEO -> stringResource(R.string.settings_sub_video)
        SettingsPage.AUDIO -> stringResource(R.string.settings_sub_audio)
        SettingsPage.CONTROLS -> stringResource(R.string.settings_sub_controls)
        SettingsPage.GAMEPAD -> stringResource(R.string.settings_sub_gamepad)
        SettingsPage.SAVE_FILES -> stringResource(R.string.settings_sub_save_files)
        SettingsPage.RETRO_ACHIEVEMENTS -> stringResource(R.string.settings_sub_ra)
        SettingsPage.LIBRARY -> stringResource(R.string.settings_sub_library)
        SettingsPage.GENERAL -> stringResource(R.string.settings_sub_general)
        SettingsPage.ABOUT -> stringResource(R.string.settings_sub_about)
    }
    val pageIcon = when (currentPage) {
        SettingsPage.HOME -> Icons.Filled.Settings
        SettingsPage.SYSTEM -> Icons.Filled.Memory
        SettingsPage.VIDEO -> Icons.Filled.Tv
        SettingsPage.AUDIO -> Icons.Filled.GraphicEq
        SettingsPage.CONTROLS, SettingsPage.GAMEPAD -> Icons.Filled.Gamepad
        SettingsPage.SAVE_FILES -> Icons.Filled.Save
        SettingsPage.RETRO_ACHIEVEMENTS -> Icons.Filled.EmojiEvents
        SettingsPage.LIBRARY -> Icons.Filled.Folder
        SettingsPage.GENERAL -> Icons.Filled.Palette
        SettingsPage.ABOUT -> Icons.Filled.Info
    }

    val searchIndex = listOf(
        SettingsSearchEntry(stringResource(R.string.opt_profile_title), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.opt_system_model), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.sys_storm_compiler_mode), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Speed),
        SettingsSearchEntry(stringResource(R.string.opt_cpu_turbo), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Speed),
        SettingsSearchEntry(stringResource(R.string.sys_frame_skip), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.sys_run_ahead), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.opt_rewind_enabled), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.sys_rewind_buffer_title), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.tape_fast_load), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Album),
        SettingsSearchEntry(stringResource(R.string.bios_manager_section), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.vid_renderer_title), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Tv),
        SettingsSearchEntry(stringResource(R.string.vk_mgr_title), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Tv),
        SettingsSearchEntry(stringResource(R.string.vid_scale), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.AspectRatio),
        SettingsSearchEntry(stringResource(R.string.opt_border_mode), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.AspectRatio),
        SettingsSearchEntry(stringResource(R.string.opt_palette_mode), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Palette),
        SettingsSearchEntry(stringResource(R.string.vid_aspect), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.AspectRatio),
        SettingsSearchEntry(stringResource(R.string.vid_builtin_filter), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Tune),
        SettingsSearchEntry(stringResource(R.string.vid_shaders), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Tune),
        SettingsSearchEntry(stringResource(R.string.vid_depth3d_mode_title), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.GridView),
        SettingsSearchEntry(stringResource(R.string.opt_show_console_skin), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Devices),
        SettingsSearchEntry(stringResource(R.string.aud_enable), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.aud_master), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.aud_latency_title), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.audio_ay_enabled), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.opt_ay_stereo), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.audio_turbosound), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.audio_covox), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.ctrl_gamepad), stringResource(R.string.set_controls_title), SettingsPage.GAMEPAD, Icons.Filled.Gamepad),
        SettingsSearchEntry(stringResource(R.string.opt_joystick_type), stringResource(R.string.set_controls_title), SettingsPage.CONTROLS, Icons.Filled.SportsEsports),
        SettingsSearchEntry(stringResource(R.string.right_stick_mode_title), stringResource(R.string.set_controls_title), SettingsPage.CONTROLS, Icons.Filled.Gamepad),
        SettingsSearchEntry(stringResource(R.string.ctrl_per_system_profile), stringResource(R.string.set_controls_title), SettingsPage.CONTROLS, Icons.Filled.Devices),
        SettingsSearchEntry(stringResource(R.string.skin_title), stringResource(R.string.set_controls_title), SettingsPage.CONTROLS, Icons.Filled.Devices),
        SettingsSearchEntry(stringResource(R.string.save_auto_exit_title), stringResource(R.string.set_save_files), SettingsPage.SAVE_FILES, Icons.Filled.Save),
        SettingsSearchEntry(stringResource(R.string.set_ra_title), stringResource(R.string.cat_features_tools), SettingsPage.RETRO_ACHIEVEMENTS, Icons.Filled.EmojiEvents),
        SettingsSearchEntry(stringResource(R.string.rom_folders_section), stringResource(R.string.set_library_title), SettingsPage.LIBRARY, Icons.Filled.Folder),
        SettingsSearchEntry(stringResource(R.string.card_style_title), stringResource(R.string.set_library_title), SettingsPage.LIBRARY, Icons.Filled.Palette),
        SettingsSearchEntry(stringResource(R.string.theme_section), stringResource(R.string.set_general_title), SettingsPage.GENERAL, Icons.Filled.Palette),
        SettingsSearchEntry(stringResource(R.string.accent_section), stringResource(R.string.set_general_title), SettingsPage.GENERAL, Icons.Filled.Palette),
        SettingsSearchEntry(stringResource(R.string.language_section), stringResource(R.string.set_general_title), SettingsPage.GENERAL, Icons.Filled.Language),
        SettingsSearchEntry(stringResource(R.string.orientation_section), stringResource(R.string.set_general_title), SettingsPage.GENERAL, Icons.Filled.AspectRatio),
        SettingsSearchEntry(stringResource(R.string.update_check_now), stringResource(R.string.set_about_title), SettingsPage.ABOUT, Icons.Filled.Refresh),
        SettingsSearchEntry(stringResource(R.string.about_third_party_licenses), stringResource(R.string.set_about_title), SettingsPage.ABOUT, Icons.Filled.Info),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        // STORM DS Identical Header (64.dp, 24.dp icon, Return to Game pill, Search on HOME)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.bg)
                .stormTopSystemBarPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .stormHorizontalSafePadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = pageIcon,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = pageTitle,
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = pageSubtitle,
                        color = colors.text2,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (launchedInGame) {
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.green, RoundedCornerShape(8.dp))
                            .clickable(onClick = onReturnToGame)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(R.string.settings_return_to_game),
                            color = colors.green,
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (currentPage == SettingsPage.HOME) {
                    Spacer(Modifier.width(4.dp))
                    IconButton(
                        onClick = { searchOpen = true },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.settings_search_title),
                            tint = colors.text2,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
        }

        // Scrollable vertical body (1:1 STORM DS standalone preference cards)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .stormHorizontalSafePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
        ) {
            when (currentPage) {
                SettingsPage.HOME -> {
                    val renderCategory: @Composable (
                        title: String,
                        items: List<Triple<ImageVector, String, Pair<String, () -> Unit>>>,
                    ) -> Unit = { catTitle, items ->
                        StormDsPreferenceCategory(catTitle)
                        if (isTabletTwoCol) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                            ) {
                                items.chunked(2).forEach { pair ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        pair.forEach { (icon, title, subAndClick) ->
                                            Box(modifier = Modifier.weight(1f)) {
                                                StormDsPreferenceCard(
                                                    title = title,
                                                    summary = subAndClick.first,
                                                    icon = icon,
                                                    horizontalPadding = 0.dp,
                                                    onClick = subAndClick.second,
                                                )
                                            }
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        } else {
                            items.forEach { (icon, title, subAndClick) ->
                                StormDsPreferenceCard(
                                    title = title,
                                    summary = subAndClick.first,
                                    icon = icon,
                                    onClick = subAndClick.second,
                                )
                            }
                        }
                    }

                    renderCategory(
                        stringResource(R.string.cat_emulation_hardware),
                        listOf(
                            Triple(Icons.Filled.Memory, stringResource(R.string.set_system_title), systemLiveSub to { currentPageName = SettingsPage.SYSTEM.name }),
                            Triple(Icons.Filled.Videocam, stringResource(R.string.set_video_title), videoLiveSub to { currentPageName = SettingsPage.VIDEO.name }),
                            Triple(Icons.Filled.GraphicEq, stringResource(R.string.set_audio_title), audioLiveSub to { currentPageName = SettingsPage.AUDIO.name }),
                            Triple(Icons.Filled.Gamepad, stringResource(R.string.set_controls_title), controlsLiveSub to { currentPageName = SettingsPage.CONTROLS.name }),
                        ),
                    )
                    renderCategory(
                        stringResource(R.string.cat_features_tools),
                        listOf(
                            Triple(Icons.Filled.EmojiEvents, stringResource(R.string.set_ra_title), raLiveSub to { currentPageName = SettingsPage.RETRO_ACHIEVEMENTS.name }),
                            Triple(Icons.Rounded.Groups, stringResource(R.string.mp_title), stringResource(R.string.mp_settings_subtitle) to { showMultiplayerDialog = true }),
                        ),
                    )
                    renderCategory(
                        stringResource(R.string.cat_library_saves),
                        listOf(
                            Triple(Icons.Filled.Folder, stringResource(R.string.set_library_title), libraryLiveSub to { currentPageName = SettingsPage.LIBRARY.name }),
                            Triple(Icons.Filled.Save, stringResource(R.string.set_save_files), saveFilesLiveSub to { currentPageName = SettingsPage.SAVE_FILES.name }),
                        ),
                    )
                    renderCategory(
                        stringResource(R.string.cat_interface_info),
                        listOf(
                            Triple(Icons.Filled.Palette, stringResource(R.string.set_general_title), generalLiveSub to { currentPageName = SettingsPage.GENERAL.name }),
                            Triple(Icons.Filled.Info, stringResource(R.string.set_about_title), aboutLiveSub to { currentPageName = SettingsPage.ABOUT.name }),
                        ),
                    )
                }

                SettingsPage.SYSTEM -> {
                    // 1. STORM CORE & Performance
                    StormDsPreferenceCategory(stringResource(R.string.sys_cat_core_performance))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(13.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val recLabel = if (SpectrumPrefs.isLowEndDevice) stringResource(R.string.opt_lite) else stringResource(R.string.opt_balanced)
                        Text(
                            text = stringResource(R.string.opt_device_info_fmt, SpectrumPrefs.detectedPrimaryAbi, SpectrumPrefs.detectedTotalRamMb, recLabel),
                            color = colors.green,
                            fontFamily = WatermelonMono,
                            fontSize = 11.sp,
                        )
                        val activeOpt = SpectrumPrefs.getEffectiveOptimizationProfile()
                        val optChoices = listOf(
                            NativeCore.OPT_LITE to stringResource(R.string.opt_lite),
                            NativeCore.OPT_BALANCED to stringResource(R.string.opt_balanced),
                            NativeCore.OPT_PERFORMANCE to stringResource(R.string.opt_performance),
                            NativeCore.OPT_HIGH_ACCURACY to stringResource(R.string.opt_accuracy),
                        )
                        optChoices.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { (id, label) ->
                                    GridSelectChip(label, activeOpt == id, Modifier.weight(1f)) {
                                        if (id == NativeCore.OPT_PERFORMANCE) {
                                            applyMaxPerformanceProfile()
                                        } else {
                                            SpectrumPrefs.updateCoreConfig { c ->
                                                when (id) {
                                                    NativeCore.OPT_LITE -> c.copy(
                                                        optimizationProfile = id,
                                                        rewindBufferMb = 4,
                                                        rewindInterval = 2,
                                                        runAheadFrames = 0,
                                                        audioInterpMode = NativeCore.INTERP_NEAREST,
                                                    )
                                                    NativeCore.OPT_HIGH_ACCURACY -> c.copy(
                                                        optimizationProfile = id,
                                                        rewindBufferMb = 32,
                                                        rewindInterval = 1,
                                                        audioInterpMode = NativeCore.INTERP_HERMITE,
                                                    )
                                                    else -> c.copy(
                                                        optimizationProfile = NativeCore.OPT_BALANCED,
                                                        rewindBufferMb = 16,
                                                        rewindInterval = 1,
                                                        audioInterpMode = NativeCore.INTERP_LINEAR,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        val activeOptDesc = when (activeOpt) {
                            NativeCore.OPT_LITE -> stringResource(R.string.opt_lite_desc)
                            NativeCore.OPT_PERFORMANCE -> stringResource(R.string.opt_performance_desc)
                            NativeCore.OPT_HIGH_ACCURACY -> stringResource(R.string.opt_accuracy_desc)
                            else -> stringResource(R.string.opt_balanced_desc)
                        }
                        Text(
                            text = activeOptDesc,
                            color = colors.text2,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                        )
                    }

                    StormDsPreferenceCard(
                        title = stringResource(R.string.sys_storm_compiler_mode),
                        summary = "$jitLabel\n$jitDesc",
                        onClick = { dlg.showJitModeChoice = true },
                    )
                    compilerProbeStats?.let { stats ->
                        val modeText = stats.modeLabel().replace("STORM-Compiler", "STORM COMPILER")
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(13.dp))
                                .padding(horizontal = 15.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "STORM CORE | $modeText | JIT: ${if (stats.nativeJitActive) "ACTIVE" else "READY"} | Blocks: ${stats.compiledBlocks} | Est: ${stats.estimatedMhz} MHz",
                                color = colors.green,
                                fontFamily = WatermelonMono,
                                fontSize = 10.5.sp,
                            )
                        }
                    }
                    StormDsPreferenceCard(
                        title = stringResource(R.string.opt_cpu_turbo),
                        summary = "$cpuTurboLabel\n$cpuTurboDesc",
                        onClick = { dlg.showCpuTurboChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.sys_frame_skip),
                        summary = if (cfg.frameskip == 0) stringResource(R.string.off_label) else "${cfg.frameskip}",
                        onClick = { dlg.showFrameSkipChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.sys_run_ahead),
                        summary = if (cfg.runAheadFrames == 0) stringResource(R.string.off_label) else stringResource(R.string.unit_frames_short, cfg.runAheadFrames),
                        onClick = { dlg.showRunAheadChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.sys_ff_speed),
                        summary = "${cfg.fastForwardMultiplier.toInt()}x",
                        onClick = { dlg.showFastForwardChoice = true },
                    )

                    // 2. Hardware Machine
                    StormDsPreferenceCategory(stringResource(R.string.sys_cat_hardware))
                    StormDsPreferenceCard(
                        title = stringResource(R.string.opt_system_model),
                        summary = activeSys.fullName,
                        onClick = { dlg.showActiveSystemChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.rom_details_hardware_override),
                        summary = submodelLabel,
                        onClick = { dlg.showSubmodelChoice = true },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.opt_boot_splash),
                        checked = cfg.showBootSplash,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showBootSplash = c) } },
                    )

                    // 3. Rewind & Tape Deck
                    StormDsPreferenceCategory(stringResource(R.string.sys_cat_rewind_tape))
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.opt_rewind_enabled),
                        summary = stringResource(R.string.sys_rewind_sub, cfg.rewindBufferMb),
                        checked = cfg.rewindEnabled,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(rewindEnabled = c) } },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.sys_rewind_buffer_title),
                        summary = "${cfg.rewindBufferMb} MB",
                        enabled = cfg.rewindEnabled,
                        onClick = { dlg.showRewindBufferChoice = true },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.tape_fast_load),
                        summary = stringResource(R.string.tape_fast_load_sub),
                        checked = cfg.tapeFastLoad,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(tapeFastLoad = c) } },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.tape_auto_play),
                        summary = stringResource(R.string.tape_auto_play_sub),
                        checked = cfg.tapeAutoPlay,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(tapeAutoPlay = c) } },
                    )

                    // 4. BIOS & Firmware
                    StormDsPreferenceCategory(stringResource(R.string.bios_manager_section))
                    val biosFiles = remember(biosTick, cfg.biosDir) {
                        val dir = if (cfg.biosDir.isNotBlank()) File(cfg.biosDir) else StormSpectrumStorage.getBiosDir(context)
                        dir.listFiles()?.filter { it.isFile }?.sortedBy { it.name.lowercase() }.orEmpty()
                    }
                    StormDsPreferenceCard(
                        title = stringResource(R.string.bios_import_btn),
                        summary = if (biosFiles.isEmpty()) stringResource(R.string.bios_builtin_open_roms) else biosFiles.joinToString(", ") { it.name },
                        onClick = onImportBios,
                    )
                }

                SettingsPage.VIDEO -> {
                    SettingsVideoPageContent(
                        cfg = cfg,
                        gfxTelemetry = gfxTelemetry,
                        vkSupported = vkSupported,
                        vkGpuName = vkGpuName,
                        displayRefreshHz = displayRefreshHz,
                        librashaderReady = librashaderReady,
                        shaderPresets = shaderPresets,
                        shaderTabSystem = shaderTabSystem,
                        shaderPassRefresh = shaderPassRefresh,
                        onShaderTabSystemChange = { shaderTabSystem = it },
                        onImportShader = onImportShader,
                        dlg = dlg,
                    )
                }

                SettingsPage.AUDIO -> {
                    StormDsPreferenceCategory(stringResource(R.string.aud_cat_output))
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.aud_enable),
                        checked = !cfg.audioMuted,
                        onCheckedChange = { enabled -> SpectrumPrefs.updateCoreConfig { it.copy(audioMuted = !enabled) } },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.aud_mute_ff),
                        checked = cfg.muteOnFastForward,
                        enabled = !cfg.audioMuted,
                        onCheckedChange = { m -> SpectrumPrefs.updateCoreConfig { it.copy(muteOnFastForward = m) } },
                    )
                    StormDsSeekBarPreferenceCard(
                        title = stringResource(R.string.audio_master_vol),
                        valueText = "${(cfg.masterVolume * 100).roundToInt()}%",
                        value = cfg.masterVolume * 100f,
                        valueRange = 0f..150f,
                        formatValue = { "${it.roundToInt()}%" },
                        enabled = !cfg.audioMuted,
                        onValueChangeFinished = { v ->
                            SpectrumPrefs.updateCoreConfig { it.copy(masterVolume = (v / 100f).coerceIn(0f, 1.5f)) }
                        },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.aud_latency_title),
                        summary = stringResource(R.string.aud_latency_ms_fmt, audioLatencyMs),
                        enabled = !cfg.audioMuted,
                        onClick = { dlg.showAudioLatencyChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.aud_interp_title),
                        summary = audioInterpShort,
                        enabled = !cfg.audioMuted,
                        onClick = { dlg.showAudioInterpChoice = true },
                    )
                    val hpLabel = stringResource(
                        when (cfg.audioHighpassMode) {
                            NativeCore.HIGHPASS_ACCURATE -> R.string.aud_hp_accurate
                            NativeCore.HIGHPASS_REMOVE_DC -> R.string.aud_hp_dc
                            else -> R.string.off_label
                        },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.aud_highpass),
                        summary = hpLabel,
                        enabled = !cfg.audioMuted,
                        onClick = { dlg.showAudioHighpassChoice = true },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.audio_drc),
                        checked = cfg.dynamicRateControl,
                        enabled = !cfg.audioMuted,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(dynamicRateControl = c) } },
                    )

                    StormDsPreferenceCategory(stringResource(R.string.aud_cat_chips))
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.audio_ay_enabled),
                        checked = cfg.ayEnabled,
                        enabled = !cfg.audioMuted,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(ayEnabled = c) } },
                    )
                    val ayStereoLabel = when (cfg.ayStereoMode) {
                        NativeCore.AY_STEREO_ACB -> "ACB Stereo"
                        NativeCore.AY_STEREO_MONO -> stringResource(R.string.ay_stereo_mono)
                        else -> "ABC Stereo"
                    }
                    StormDsPreferenceCard(
                        title = stringResource(R.string.opt_ay_stereo),
                        summary = ayStereoLabel,
                        enabled = !cfg.audioMuted && cfg.ayEnabled,
                        onClick = { dlg.showAyStereoChoice = true },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.audio_turbosound),
                        checked = cfg.turbosoundEnabled,
                        enabled = !cfg.audioMuted,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(turbosoundEnabled = c) } },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.audio_covox),
                        checked = cfg.covoxEnabled,
                        enabled = !cfg.audioMuted,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(covoxEnabled = c) } },
                    )
                    StormDsSeekBarPreferenceCard(
                        title = stringResource(R.string.audio_beeper_vol),
                        valueText = "${(cfg.beeperVolume * 100).roundToInt()}%",
                        value = cfg.beeperVolume * 100f,
                        valueRange = 0f..150f,
                        formatValue = { "${it.roundToInt()}%" },
                        enabled = !cfg.audioMuted,
                        onValueChangeFinished = { v ->
                            SpectrumPrefs.updateCoreConfig { it.copy(beeperVolume = (v / 100f).coerceIn(0f, 1.5f)) }
                        },
                    )
                    StormDsSeekBarPreferenceCard(
                        title = stringResource(R.string.audio_ay_vol),
                        valueText = "${(cfg.ayVolume * 100).roundToInt()}%",
                        value = cfg.ayVolume * 100f,
                        valueRange = 0f..150f,
                        formatValue = { "${it.roundToInt()}%" },
                        enabled = !cfg.audioMuted && cfg.ayEnabled,
                        onValueChangeFinished = { v ->
                            SpectrumPrefs.updateCoreConfig { it.copy(ayVolume = (v / 100f).coerceIn(0f, 1.5f)) }
                        },
                    )
                }

                SettingsPage.CONTROLS -> {
                    StormDsPreferenceCategory(stringResource(R.string.ctrl_gamepad))
                    StormDsPreferenceCard(
                        title = stringResource(R.string.ctrl_gamepad),
                        summary = stringResource(R.string.ctrl_gamepad_sub),
                        onClick = { currentPageName = SettingsPage.GAMEPAD.name },
                    )
                    val joyNames = listOf(
                        stringResource(R.string.joy_kempston),
                        stringResource(R.string.joy_sinclair1),
                        stringResource(R.string.joy_sinclair2),
                        stringResource(R.string.joy_cursor),
                        stringResource(R.string.joy_fuller),
                        stringResource(R.string.joy_md3),
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.opt_joystick_type),
                        summary = joyNames.getOrElse(cfg.joystickType.coerceIn(0, 5)) { joyNames.first() },
                        onClick = { dlg.showJoystickChoice = true },
                    )

                    StormDsPreferenceCategory(stringResource(R.string.ctrl_per_system_profile))
                    val accentColor = Color(AppThemeManager.getAccentColor())
                    val onSelectedText = if (accentColor.luminance() > 0.55f) Color(0xFF0A0A0F) else Color.White
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(SpectrumSystem.entries) { sys ->
                            val selected = sys == selectedControlSystem
                            val chipShape = RoundedCornerShape(20.dp)
                            val chipLabel = when (sys) {
                                SpectrumSystem.ZX_SPECTRUM -> "\uD83C\uDF08 ZX Spectrum"
                                SpectrumSystem.ZX_SPECTRUM_NEXT -> "\u26A1 ZX Spectrum Next"
                                SpectrumSystem.ZX80 -> "\uD83D\uDCDF ZX80"
                                SpectrumSystem.ZX81 -> "\uD83D\uDCFC ZX81"
                                SpectrumSystem.SINCLAIR_QL -> "\uD83D\uDCBC Sinclair QL"
                                SpectrumSystem.SAM_COUPE -> "\uD83C\uDFA8 SAM Coupe"
                                SpectrumSystem.JUPITER_ACE -> "\uD83E\uDDEE Jupiter Ace"
                            }
                            Box(
                                modifier = Modifier
                                    .clip(chipShape)
                                    .background(if (selected) accentColor else if (colors.isDark) colors.surface2 else colors.surface3)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) accentColor else colors.line,
                                        shape = chipShape,
                                    )
                                    .clickable { selectedControlSystem = sys }
                                    .padding(horizontal = 13.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = chipLabel,
                                    color = if (selected) onSelectedText else colors.text2,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 10.5.sp,
                                    lineHeight = 10.5.sp,
                                    letterSpacing = 0.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    val ov = SpectrumPrefs.getOverlayProfile(selectedControlSystem)
                    val joyMode = SpectrumJoystickMode.fromId(ov.joystickProtocol)
                    val joyModeLabel = when (joyMode) {
                        SpectrumJoystickMode.AUTO -> stringResource(R.string.joy_auto_smart)
                        SpectrumJoystickMode.KEMPSTON -> stringResource(R.string.joy_kempston)
                        SpectrumJoystickMode.SINCLAIR_1 -> stringResource(R.string.joy_sinclair1)
                        SpectrumJoystickMode.SINCLAIR_2 -> stringResource(R.string.joy_sinclair2)
                        SpectrumJoystickMode.CURSOR -> stringResource(R.string.joy_cursor)
                        SpectrumJoystickMode.QAOP_SPACE -> stringResource(R.string.joy_qaop_space)
                        SpectrumJoystickMode.ZX_KM_ENTER -> stringResource(R.string.joy_zx_km_enter)
                    }
                    StormDsPreferenceCard(
                        title = stringResource(R.string.overlay_section_joy_protocol),
                        summary = joyModeLabel,
                        onClick = { dlg.showVirtualJoyModeChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.magic_studio_title),
                        summary = stringResource(R.string.magic_studio_subtitle),
                        onClick = { magicStudioSystem = selectedControlSystem },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.ctrl_screen_fmt, selectedControlSystem.label),
                        summary = if (ov.portraitScreen.useCustom || ov.landscapeScreen.useCustom) stringResource(R.string.preset_custom) else stringResource(R.string.auto),
                        onClick = { onOpenLayoutEditor(selectedControlSystem) },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.opt_show_console_skin),
                        summary = stringResource(R.string.opt_show_console_skin_desc),
                        checked = cfg.showConsoleSkin,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = c) } },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.ctrl_skin_fmt, selectedControlSystem.label),
                        summary = if (!cfg.showConsoleSkin) {
                            stringResource(R.string.skin_disabled_status)
                        } else {
                            "${SpectrumSkinId.fromKey(SpectrumPrefs.getSkinKey(selectedControlSystem), selectedControlSystem).localizedLabel()} (${SpectrumPrefs.getSkinDimming(selectedControlSystem)}%)"
                        },
                        onClick = { skinDialogSystem = selectedControlSystem },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.ctrl_overlay_fmt, selectedControlSystem.label),
                        summary = ButtonThemeManager.resolve(ov.buttonStyle).localizedLabel(),
                        onClick = { overlayDialogSystem = selectedControlSystem },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.overlay_analog_stick),
                        checked = ov.useAnalogStick,
                        onCheckedChange = { c -> SpectrumPrefs.updateOverlayProfile(selectedControlSystem) { it.copy(useAnalogStick = c) } },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.layout_comp_right_stick),
                        summary = stringResource(R.string.layout_comp_right_stick_desc),
                        checked = ov.showRightStick,
                        onCheckedChange = { c -> SpectrumPrefs.updateOverlayProfile(selectedControlSystem) { it.copy(showRightStick = c) } },
                    )
                    if (ov.showRightStick) {
                        val rsMode = RightStickMode.fromId(ov.rightStickMode)
                        val rsModeLabel = stringResource(
                            when (rsMode) {
                                RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston
                                RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1
                                RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2
                                RightStickMode.CURSOR -> R.string.rstick_mode_cursor
                                RightStickMode.MOUSE -> R.string.rstick_mode_mouse
                                RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom
                            },
                        )
                        val rsModeDesc = stringResource(
                            when (rsMode) {
                                RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston_desc
                                RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1_desc
                                RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2_desc
                                RightStickMode.CURSOR -> R.string.rstick_mode_cursor_desc
                                RightStickMode.MOUSE -> R.string.rstick_mode_mouse_desc
                                RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom_desc
                            },
                        )
                        StormDsPreferenceCard(
                            title = stringResource(R.string.right_stick_mode_title),
                            summary = "$rsModeLabel\n$rsModeDesc",
                            onClick = { dlg.showRightStickModeChoice = true },
                        )
                    }
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.ctrl_show_touch),
                        summary = stringResource(R.string.ctrl_show_touch_sub),
                        checked = cfg.showTouchControls,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showTouchControls = c) } },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.ctrl_hide_touch_gamepad),
                        checked = cfg.hideTouchOnGamepad,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(hideTouchOnGamepad = c) } },
                    )
                    if (cfg.hideTouchOnGamepad) {
                        StormDsSwitchPreferenceCard(
                            title = stringResource(R.string.ctrl_keep_hotkeys_gamepad),
                            summary = stringResource(R.string.ctrl_keep_hotkeys_gamepad_sub),
                            checked = cfg.keepHotkeysOnGamepad,
                            onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(keepHotkeysOnGamepad = c) } },
                        )
                    }
                    StormDsPreferenceCard(
                        title = stringResource(R.string.ctrl_ff_mode),
                        summary = stringResource(if (cfg.fastForwardMode.equals("hold", ignoreCase = true)) R.string.ctrl_ff_hold else R.string.ctrl_ff_toggle),
                        onClick = { dlg.showFastForwardModeChoice = true },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.vid_lock_screen_view),
                        summary = stringResource(R.string.vid_lock_screen_view_sub),
                        checked = cfg.screenViewLocked,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(screenViewLocked = c) } },
                    )
                }

                SettingsPage.GAMEPAD -> {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        PhysicalInputSetupContent(
                            awaitingAction = awaitingAction,
                            onStartBind = onStartBindKey,
                            onCancelBind = onCancelBindKey,
                        )
                    }
                }

                SettingsPage.SAVE_FILES -> {
                    StormDsPreferenceCategory(stringResource(R.string.set_save_files))
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.save_auto_exit_title),
                        summary = stringResource(R.string.save_auto_exit_sub),
                        checked = cfg.autoSaveOnExit,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(autoSaveOnExit = c) } },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.save_auto_load_title),
                        summary = stringResource(R.string.save_auto_load_sub),
                        checked = cfg.autoLoadOnStart,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(autoLoadOnStart = c) } },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.save_periodic_title),
                        summary = periodicSub,
                        onClick = { dlg.showPeriodicSaveChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.save_sram_info_title),
                        summary = stringResource(R.string.save_sram_info_sub),
                    )
                }

                SettingsPage.RETRO_ACHIEVEMENTS -> {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        RetroAchievementsSettingsContent()
                    }
                }

                SettingsPage.LIBRARY -> {
                    val romFolders = SpectrumPrefs.romFoldersState.value
                    StormDsPreferenceCategory(stringResource(R.string.rom_folders_section))
                    if (romFolders.isNotEmpty()) {
                        val internalStorageLabel = stringResource(R.string.set_storage_internal)
                        val sdStorageLabel = stringResource(R.string.set_storage_sd)
                        romFolders.forEach { uriStr ->
                            val (folderTitle, folderSubtitle) = remember(uriStr, internalStorageLabel, sdStorageLabel) {
                                formatSafFolderLabel(uriStr, internalStorageLabel, sdStorageLabel)
                            }
                            StormDsPreferenceCard(
                                title = folderTitle,
                                summary = folderSubtitle,
                                trailing = {
                                    IconButton(
                                        onClick = {
                                            runCatching {
                                                context.contentResolver.releasePersistableUriPermission(
                                                    Uri.parse(uriStr),
                                                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                                                )
                                            }
                                            SpectrumPrefs.removeRomFolder(uriStr)
                                        },
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = stringResource(R.string.remove_rom_folder),
                                            tint = colors.red,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                },
                            )
                        }
                    }
                    StormDsPreferenceCard(
                        title = stringResource(R.string.add_rom_folder),
                        summary = if (romFolders.isEmpty()) {
                            stringResource(R.string.rom_folders_empty)
                        } else {
                            stringResource(R.string.rom_folders_count_fmt, romFolders.size)
                        },
                        onClick = onAddRomFolder,
                    )

                    StormDsPreferenceCategory(stringResource(R.string.sec_covers))
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.toggle_libretro_covers),
                        summary = stringResource(R.string.toggle_libretro_covers_sub),
                        checked = cfg.showLibretroCovers,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showLibretroCovers = c) } },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.toggle_ra_covers),
                        summary = stringResource(R.string.toggle_ra_covers_sub),
                        checked = cfg.showRaCovers,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showRaCovers = c) } },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.clear_cover_cache),
                        summary = stringResource(R.string.clear_cover_cache_sub),
                        onClick = {
                            scope.launch(Dispatchers.IO) {
                                BoxArtRepository.clearAllCache(context)
                                File(context.cacheDir, "active_roms").deleteRecursively()
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, context.getString(R.string.cache_cleared), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    )

                    StormDsPreferenceCategory(stringResource(R.string.sec_library_cards))
                    StormDsPreferenceCard(
                        title = stringResource(R.string.card_style_title),
                        summary = cardStyleLabel,
                        onClick = { dlg.showCardStyleChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.display_name_mode),
                        summary = stringResource(if (cfg.romDisplayNameMode == 1) R.string.display_name_header else R.string.display_name_file),
                        onClick = { dlg.showDisplayNameChoice = true },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.toggle_platform_badge),
                        checked = cfg.showPlatformBadge,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showPlatformBadge = c) } },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.toggle_region_badge),
                        checked = cfg.showRegionBadge,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showRegionBadge = c) } },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.toggle_hw_badges),
                        checked = cfg.showHardwareBadges,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showHardwareBadges = c) } },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.toggle_ra_badge),
                        checked = cfg.showRaBadge,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showRaBadge = c) } },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.toggle_mod_badge),
                        checked = cfg.showModBadge,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showModBadge = c) } },
                    )
                }

                SettingsPage.GENERAL -> {
                    val langDisplayOptions = listOf(
                        Triple("system", "\uD83C\uDF10", stringResource(R.string.lang_system)),
                        Triple("en", "\uD83C\uDDFA\uD83C\uDDF8", "English"),
                        Triple("ru", "\uD83C\uDDF7\uD83C\uDDFA", "\u0420\u0443\u0441\u0441\u043a\u0438\u0439"),
                        Triple("de", "\uD83C\uDDE9\uD83C\uDDEA", "Deutsch"),
                        Triple("fr", "\uD83C\uDDEB\uD83C\uDDF7", "Fran\u00e7ais"),
                        Triple("es", "\uD83C\uDDEA\uD83C\uDDF8", "Espa\u00f1ol"),
                        Triple("it", "\uD83C\uDDEE\uD83C\uDDF9", "Italiano"),
                        Triple("pt-BR", "\uD83C\uDDE7\uD83C\uDDF7", "Portugu\u00eas (BR)"),
                        Triple("id", "\uD83C\uDDEE\uD83C\uDDE9", "Bahasa Indonesia"),
                        Triple("ja", "\uD83C\uDDEF\uD83C\uDDF5", "\u65e5\u672c\u8a9e"),
                        Triple("zh-Hans", "\uD83C\uDDE8\uD83C\uDDF3", "\u7b80\u4f53\u4e2d\u6587"),
                        Triple("ko", "\uD83C\uDDF0\uD83C\uDDF7", "\ud55c\uad6d\uc5b4"),
                        Triple("hi", "\uD83C\uDDEE\uD83C\uDDF3", "\u0939\u093f\u0928\u094d\u0926\u0940"),
                    )
                    val activeLangTriple = langDisplayOptions.firstOrNull { it.first == cfg.appLanguage }
                        ?: langDisplayOptions.first()
                    val currentOrientation = AppOrientation.fromPrefValue(cfg.appOrientation)
                    val orientationLabel = stringResource(
                        when (currentOrientation) {
                            AppOrientation.PORTRAIT -> R.string.app_orientation_portrait
                            AppOrientation.LANDSCAPE -> R.string.app_orientation_landscape
                            AppOrientation.AUTO -> R.string.app_orientation_auto
                        },
                    )

                    val activeAccent = ACCENT_PRESETS.firstOrNull { it.key == AppThemeManager.accentColorState.value }
                        ?: ACCENT_PRESETS.first()
                    StormDsPreferenceCategory(stringResource(R.string.gen_cat_appearance))
                    StormDsPreferenceCard(
                        title = stringResource(R.string.theme_section),
                        summary = themeOptionLabel(AppThemeManager.themeState.value),
                        onClick = { dlg.showThemeChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.accent_section),
                        summary = activeAccent.localizedLabel(),
                        onClick = { dlg.showAccentChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.orientation_section),
                        summary = orientationLabel,
                        onClick = { dlg.showOrientationChoice = true },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.language_section),
                        summary = "${activeLangTriple.second} ${activeLangTriple.third}",
                        onClick = { dlg.showLanguageChoice = true },
                    )

                    StormDsPreferenceCategory(stringResource(R.string.gen_cat_pause))
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.pause_extended_menu),
                        summary = stringResource(R.string.general_extended_pause_sub),
                        checked = cfg.extendedPauseMenu,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(extendedPauseMenu = c) } },
                    )

                    StormDsPreferenceCategory(stringResource(R.string.gen_cat_backup))
                    StormDsPreferenceCard(
                        title = stringResource(R.string.export_backup),
                        summary = stringResource(R.string.export_backup_sub),
                        onClick = onExportBackup,
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.reset_all_settings),
                        summary = stringResource(R.string.reset_all_settings_sub),
                        onClick = { dlg.showResetAllConfirm = true },
                    )
                }

                SettingsPage.ABOUT -> {
                    val cleanCoreVer = runCatching { NativeCore.version() }
                        .getOrDefault(cleanAppVer)
                        .trim()
                        .removePrefix("v")
                        .removePrefix("V")

                    // 1. ABOUT section
                    StormDsPreferenceCategory(stringResource(R.string.set_about_title))
                    StormDsPreferenceCard(
                        title = "STORM SPECTRUM",
                        summary = stringResource(R.string.about_tagline),
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.about_version_title),
                        summary = "$cleanAppVer (${BuildConfig.VERSION_CODE}) | STORM CORE $cleanCoreVer",
                    )
                    val aboutVkVer = gfxTelemetry.vulkanDeviceApi.ifBlank { gfxTelemetry.vulkanInstanceApi }.ifBlank { "1.1" }
                    val aboutVkLine = if (vkSupported) {
                        stringResource(R.string.vid_min_vk_fmt, aboutVkVer)
                    } else {
                        stringResource(R.string.vid_vk_not_supported)
                    }
                    val aboutGlLine = stringResource(R.string.vid_min_gles_fmt, gfxTelemetry.glesVersion)
                    StormDsPreferenceCard(
                        title = stringResource(R.string.about_device_info_title),
                        summary = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) | ${SpectrumPrefs.detectedPrimaryAbi} | ${SpectrumPrefs.detectedTotalRamMb} MB",
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.about_graphics_api_title),
                        summary = "${vkGpuName.ifBlank { rendererShort }} | $aboutGlLine | $aboutVkLine",
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.about_copy_diagnostics),
                        summary = stringResource(R.string.about_copy_diagnostics_sub),
                        onClick = {
                            val diag = buildString {
                                appendLine("App: STORM SPECTRUM $cleanAppVer (${BuildConfig.VERSION_CODE})")
                                appendLine("Core: STORM CORE $cleanCoreVer")
                                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
                                appendLine("ABI: ${SpectrumPrefs.detectedPrimaryAbi}, RAM: ${SpectrumPrefs.detectedTotalRamMb} MB")
                                appendLine("GPU: ${vkGpuName.ifBlank { "Unknown" }}")
                                appendLine("OpenGL: ${gfxTelemetry.glesVersion} (min 3.0)")
                                appendLine("Vulkan: ${if (vkSupported) "$aboutVkVer (min 1.1)" else "Not supported (min 1.1)"}")
                                appendLine("Renderer: $rendererShort, Shaders: $librashaderReady")
                            }.trim()
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("STORM SPECTRUM Diagnostics", diag))
                            Toast.makeText(context, context.getString(R.string.about_diagnostics_copied), Toast.LENGTH_SHORT).show()
                        },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.about_github_title),
                        summary = "github.com/ReiKatari/STORM_SPECTRUM",
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/ReiKatari/STORM_SPECTRUM")))
                            }
                        },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.about_sgw_title),
                        summary = stringResource(R.string.about_sgw_sub),
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://stormgamesworld.ru")))
                            }
                        },
                    )
                    StormDsPreferenceCard(
                        title = stringResource(R.string.about_privacy_policy),
                        summary = stringResource(R.string.about_privacy_policy_sub),
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/ReiKatari/STORM_SPECTRUM/blob/main/PRIVACY_POLICY.md"),
                                    ),
                                )
                            }
                        },
                    )

                    // 2. UPDATES section
                    StormDsPreferenceCategory(stringResource(R.string.pref_cat_updates))
                    val updateSourceLabel = when (cfg.updateSourcePref) {
                        "storm" -> "STORM GAMES WORLD"
                        "github" -> stringResource(R.string.update_source_github)
                        else -> stringResource(R.string.update_source_auto)
                    }
                    StormDsPreferenceCard(
                        title = stringResource(R.string.update_check_now),
                        summary = updateStatus ?: stringResource(R.string.check_updates_summary),
                        onClick = { runManualUpdateCheck() },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.update_auto_check),
                        summary = stringResource(R.string.auto_check_updates_summary),
                        checked = cfg.autoCheckUpdates,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(autoCheckUpdates = c) } },
                    )
                    if (cfg.autoCheckUpdates) {
                        StormDsPreferenceCard(
                            title = stringResource(R.string.update_channel_title),
                            summary = stringResource(if (cfg.updateChannel == "beta") R.string.update_channel_beta else R.string.update_channel_stable),
                            onClick = { dlg.showUpdateChannelChoice = true },
                        )
                    }
                    StormDsPreferenceCard(
                        title = stringResource(R.string.update_source_default),
                        summary = updateSourceLabel,
                        onClick = { dlg.showUpdateSourceChoice = true },
                    )
                    StormDsSwitchPreferenceCard(
                        title = stringResource(R.string.update_auto_games),
                        summary = stringResource(R.string.auto_check_game_updates_sub),
                        checked = cfg.autoCheckGameUpdates,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(autoCheckGameUpdates = c) } },
                    )

                    // 3. CREDITS section
                    StormDsPreferenceCategory(stringResource(R.string.about_cat_credits))
                    val creditsList = listOf(
                        "STORM CORE - Z80 / Z80N Architecture" to "GPLv2+ - ZX Spectrum 16K/48K/128K/+2/+2A/+3, ZX Spectrum Next, Pentagon, Scorpion, ATM Turbo",
                        "STORM CORE - Sinclair Micro & Forth Architecture" to "GPLv3 - Sinclair ZX80, ZX81 and Jupiter Ace emulation engine",
                        "STORM CORE - MGT SAM Architecture" to "GPLv2+ - MGT SAM Coupe and SAA1099 / SID audio synthesis",
                        "STORM CORE - MC68008 Architecture" to "GPLv3 - Sinclair QL 32-bit emulation engine",
                        "AY-3-8910 / YM2149 / TurboSound / Covox" to "Cycle-accurate chiptune and DAC audio synthesis",
                        "rcheevos" to "MIT - RetroAchievements runtime and memory evaluation",
                        "Oboe" to "Apache-2.0 - Low-latency Android C++ audio engine",
                        "librashader" to "MPL-2.0/GPL-3.0 - RetroArch .slangp shader runtime",
                        "Coil" to "Apache-2.0 - Asynchronous box art image loading",
                        "Jetpack Compose" to "Apache-2.0 - Declarative Material UI toolkit",
                    )
                    creditsList.forEach { (libName, desc) ->
                        StormDsPreferenceCard(
                            title = libName,
                            summary = desc,
                            onClick = { dlg.showLicensesDialog = true },
                        )
                    }
                    StormDsPreferenceCard(
                        title = stringResource(R.string.about_third_party_licenses),
                        summary = stringResource(R.string.about_third_party_licenses_sub),
                        onClick = { dlg.showLicensesDialog = true },
                    )
                }
            }
        }

        // STORM DS Identical Bottom-Centered Circular Back Button Footer (NO divider above it)
        StormBottomBackBar(
            onBack = handleBack,
            backgroundColor = colors.bg,
            showDivider = false,
            applyNavigationBarPadding = true,
        )
    }

    if (searchOpen) {
        SettingsSearchModalDialog(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            entries = searchIndex,
            onSelectEntry = { entry ->
                currentPageName = entry.page.name
                searchOpen = false
                searchQuery = ""
            },
            onDismiss = {
                searchOpen = false
                searchQuery = ""
            },
        )
    }

    skinDialogSystem?.let { sys ->
        ConsoleSkinPickerDialog(initialSystem = sys, onDismiss = { skinDialogSystem = null })
    }

    if (showMultiplayerDialog) {
        MultiplayerHubOverlay(onDismiss = { showMultiplayerDialog = false })
    }

    overlayDialogSystem?.let { sys ->
        OverlayPickerDialog(initialSystem = sys, onDismiss = { overlayDialogSystem = null })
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
                magicStudioSystem = null
                onOpenLayoutEditor(sys)
            },
            onDismiss = { magicStudioSystem = null },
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
                shaderPassRefresh++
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
                shaderPassRefresh++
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
                activeProgressVersion = null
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
                    activeProgressVersion = selectedRel.version
                    foundUpdate = null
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
                    foundUpdate = null
                },
                onDismiss = { foundUpdate = null },
            )
        }
    }

    updateInfoDialog?.let { (infoMode, infoMsg) ->
        StormUpdateInfoDialog(
            mode = infoMode,
            message = infoMsg,
            onRetry = if (infoMode == StormUpdateInfoMode.ERROR) runManualUpdateCheck else null,
            onDismiss = { updateInfoDialog = null },
        )
    }
}

@Composable
private fun SettingsVideoPageContent(
    cfg: SpectrumCoreConfig,
    gfxTelemetry: GraphicsTelemetry,
    vkSupported: Boolean,
    vkGpuName: String,
    displayRefreshHz: Float,
    librashaderReady: Boolean,
    shaderPresets: List<RetroArchShaderPreset>,
    shaderTabSystem: SpectrumSystem,
    shaderPassRefresh: Int,
    onShaderTabSystemChange: (SpectrumSystem) -> Unit,
    onImportShader: (SpectrumSystem) -> Unit,
    dlg: SettingsDialogFlags,
) {
    val colors = watermelon
    StormDsPreferenceCategory(stringResource(R.string.vid_renderer_section))
    val activeRendererSummary = if (cfg.graphicsBackend == 1 && vkSupported) "Vulkan" else "OpenGL"
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_renderer_title),
        summary = activeRendererSummary,
        onClick = { dlg.showRendererChoice = true },
    )

    val vkVer = gfxTelemetry.vulkanDeviceApi.ifBlank { gfxTelemetry.vulkanInstanceApi }.ifBlank { "1.1" }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(13.dp))
            .padding(horizontal = 15.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.vid_gpu_info_title),
            color = colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
        )
        if (vkGpuName.isNotBlank()) {
            Text(
                text = vkGpuName,
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = stringResource(R.string.vid_min_gles_fmt, gfxTelemetry.glesVersion),
            color = colors.green,
            fontFamily = WatermelonMono,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = if (vkSupported) {
                stringResource(R.string.vid_min_vk_fmt, vkVer)
            } else {
                stringResource(R.string.vid_vk_not_supported)
            },
            color = if (vkSupported) Color(0xFF22C55E) else colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }

    StormDsPreferenceCard(
        title = stringResource(R.string.vid_scale),
        summary = stringResource(R.string.vid_scale_native_fmt, cfg.resolutionScale),
        onClick = { dlg.showResolutionScaleChoice = true },
    )

    val borderRes = when (cfg.borderMode.coerceIn(0, 2)) {
        0 -> R.string.border_none
        2 -> R.string.border_full
        else -> R.string.border_normal
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.opt_border_mode),
        summary = stringResource(borderRes),
        onClick = { dlg.showBorderModeChoice = true },
    )

    val paletteNames = listOf(
        stringResource(R.string.pal_rgb_accurate),
        stringResource(R.string.pal_pal_composite),
        stringResource(R.string.pal_ulaplus),
        stringResource(R.string.pal_mono_white),
        stringResource(R.string.pal_mono_green),
        stringResource(R.string.pal_mono_amber),
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.opt_palette_mode),
        summary = paletteNames.getOrElse(cfg.paletteMode.coerceIn(0, 5)) { paletteNames.first() },
        onClick = { dlg.showPaletteChoice = true },
    )

    val aspectLabel = stringResource(
        when (cfg.aspectMode) {
            1 -> R.string.vid_aspect_int
            2 -> R.string.vid_aspect_full
            else -> R.string.vid_aspect_orig
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_aspect),
        summary = aspectLabel,
        onClick = { dlg.showAspectModeChoice = true },
    )

    // AMD FSR 1/3 & Frame Generation
    val activeTabSlangp = SpectrumPrefs.getOverlayProfile(shaderTabSystem).retroArchShaderPath
    val anySlangpPath = activeTabSlangp.ifBlank {
        SpectrumSystem.entries
            .map { SpectrumPrefs.getOverlayProfile(it).retroArchShaderPath }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
    }
    val clearAllSlangp: () -> Unit = {
        SpectrumSystem.entries.forEach { sys ->
            SpectrumPrefs.updateOverlayProfile(sys) { it.copy(retroArchShaderPath = "") }
        }
        runCatching { NativeCore.setLibrashaderPreset("") }
    }
    val interlock = computeVideoInterlockState(
        cfg = cfg,
        activeSlangpPath = anySlangpPath,
        effectiveFilter = cfg.videoFilter,
        isVulkan = cfg.graphicsBackend == 1,
        displayRefreshHz = displayRefreshHz,
        fsrQualityMode = cfg.fsrQualityMode,
        fsrSharpness = cfg.fsrSharpness,
    )

    StormDsPreferenceCategory(stringResource(R.string.vid_fsr_section))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        VideoInterlockBanner(
            state = interlock,
            onClearSlangp = clearAllSlangp,
            onSwitchToBalanced = { applyBalancedProfile() },
        )
        if (interlock.builtinFiltersLocked) {
            InterlockInlineHint(
                message = stringResource(R.string.video_interlock_locked_by_slangp),
                actionLabel = stringResource(R.string.video_interlock_clear_slangp),
                isWarning = true,
                onAction = clearAllSlangp,
            )
        }
    }

    val builtinFilters = listOf(
        NativeCore.FILTER_CRT_SCANLINES to R.string.filter_crt_scanlines,
        NativeCore.FILTER_RGB_SUBPIXEL to R.string.filter_rgb_subpixel,
        NativeCore.FILTER_LCD_GRID to R.string.filter_lcd_grid,
        NativeCore.FILTER_SHARP_BILINEAR to R.string.filter_sharp_bilinear,
        NativeCore.FILTER_XBRZ_LITE to R.string.filter_xbrz_lite,
        NativeCore.FILTER_NEAREST to R.string.filter_nearest,
        NativeCore.FILTER_BILINEAR to R.string.filter_bilinear,
        NativeCore.FILTER_FSR1 to R.string.filter_fsr1,
        NativeCore.FILTER_FSR3 to R.string.filter_fsr3,
    )
    val activeFilterRes = builtinFilters.firstOrNull { it.first == cfg.videoFilter }?.second
        ?: builtinFilters.first().second
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_builtin_filter),
        summary = stringResource(activeFilterRes),
        enabled = !interlock.builtinFiltersLocked,
        onClick = { dlg.showVideoFilterChoice = true },
    )

    val fsrQualities = listOf(
        0 to R.string.vid_fsr_q_native,
        1 to R.string.vid_fsr_q_super,
        2 to R.string.vid_fsr_q_quality,
        3 to R.string.vid_fsr_q_balanced,
        4 to R.string.vid_fsr_q_performance,
        5 to R.string.vid_fsr_q_ultra_perf,
    )
    val activeFsrQualityLabel = stringResource(
        fsrQualities.getOrElse(cfg.fsrQualityMode.coerceIn(0, 5)) { fsrQualities.first() }.second,
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_fsr_quality),
        summary = if (interlock.fsrParamsLocked && !interlock.isFsrFilter) {
            "$activeFsrQualityLabel (${stringResource(R.string.fsr_interlock_requires_fsr)})"
        } else {
            activeFsrQualityLabel
        },
        enabled = !interlock.fsrParamsLocked,
        onClick = { dlg.showFsrQualityChoice = true },
    )

    StormDsSeekBarPreferenceCard(
        title = stringResource(R.string.vid_fsr_sharpness),
        valueText = "${cfg.fsrSharpness.coerceIn(0, 100)}%",
        value = cfg.fsrSharpness.toFloat(),
        valueRange = 0f..100f,
        formatValue = { "${it.roundToInt().coerceIn(0, 100)}%" },
        enabled = !interlock.fsrParamsLocked,
        onValueChangeFinished = { v ->
            SpectrumPrefs.updateCoreConfig { it.copy(fsrSharpness = v.roundToInt().coerceIn(0, 100)) }
        },
    )

    val frameGenEnabled = !interlock.frameGenLocked
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.vid_frame_gen_title),
        summary = stringResource(
            if (interlock.frameGenLocked) R.string.video_interlock_frame_gen_locked_max_perf
            else R.string.vid_frame_gen_sub,
        ),
        checked = cfg.frameGenEnabled && frameGenEnabled,
        enabled = frameGenEnabled,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(frameGenEnabled = c) } },
    )
    if (interlock.showVulkanLowHzWarning) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            InterlockInlineHint(
                message = stringResource(R.string.video_interlock_frame_gen_vulkan_hz_warn),
                isWarning = true,
            )
        }
    }

    // 3D Depth
    val depthModeResList = listOf(
        R.string.vid_depth3d_mode_off,
        R.string.vid_depth3d_mode_gyro,
        R.string.vid_depth3d_mode_anaglyph,
        R.string.vid_depth3d_mode_sbs,
    )
    StormDsPreferenceCategory(stringResource(R.string.vid_depth3d_section))
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_depth3d_mode_title),
        summary = stringResource(depthModeResList[cfg.depth3dMode.coerceIn(0, 3)]),
        onClick = { dlg.showDepth3dModeChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.vid_depth3d_strength_title),
        summary = "${cfg.depth3dStrength}%",
        enabled = cfg.depth3dMode != 0,
        onClick = { dlg.showDepth3dStrengthChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.opt_show_console_skin),
        summary = stringResource(R.string.opt_show_console_skin_desc),
        checked = cfg.showConsoleSkin,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = c) } },
    )

    // Vulkan Driver Manager category
    if (vkSupported || cfg.graphicsBackend == 1) {
        StormDsPreferenceCategory(stringResource(R.string.vid_vulkan_driver_cat))
        val installedDrivers = SpectrumPrefs.installedVulkanDriversState.value
        val activeDriverObj = cfg.customVulkanDriverPath.takeIf { it.isNotBlank() }?.let { path ->
            installedDrivers.firstOrNull { it.soPath == path }
        }
        val activeDriverSub = if (cfg.customVulkanDriverPath.isBlank()) {
            stringResource(R.string.vid_driver_active_system)
        } else {
            val name = activeDriverObj?.displayName ?: File(cfg.customVulkanDriverPath).name
            stringResource(R.string.vid_driver_active_custom_fmt, name)
        }
        StormDsPreferenceCard(
            title = stringResource(R.string.vk_mgr_title),
            summary = activeDriverSub,
            onClick = { dlg.showVulkanDriverSheet = true },
            trailing = if (cfg.customVulkanDriverPath.isNotBlank()) {
                {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.red.copy(alpha = 0.2f))
                            .clickable { VulkanDriverManager.setSystemDriver() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(R.string.reset), color = colors.red, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                null
            },
        )
    }

    // RetroArch Shaders
    StormDsPreferenceCategory(stringResource(R.string.vid_shaders))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(13.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (librashaderReady) R.string.set_librashader_active else R.string.set_librashader_fallback),
                    color = if (librashaderReady) Color(0xFF22C55E) else colors.text2,
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                )
                Text(
                    text = stringResource(R.string.shader_import_formats_hint),
                    color = colors.text3,
                    fontFamily = WatermelonMono,
                    fontSize = 9.5.sp,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.greenDim)
                    .border(1.dp, colors.green, RoundedCornerShape(8.dp))
                    .clickable { onImportShader(shaderTabSystem) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(stringResource(R.string.shader_import_btn), color = colors.green, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        SpectrumSystem.entries.chunked(2).forEach { rowSystems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowSystems.forEach { sys ->
                    GridSelectChip(sys.label, sys == shaderTabSystem, Modifier.weight(1f)) {
                        onShaderTabSystemChange(sys)
                    }
                }
                if (rowSystems.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        val activeShaderPath = SpectrumPrefs.getOverlayProfile(shaderTabSystem).retroArchShaderPath
        val shaderTabInterlock = computeVideoInterlockState(
            cfg = cfg,
            activeSlangpPath = activeShaderPath,
            effectiveFilter = cfg.videoFilter,
            isVulkan = cfg.graphicsBackend == 1,
            displayRefreshHz = displayRefreshHz,
            fsrQualityMode = cfg.fsrQualityMode,
            fsrSharpness = cfg.fsrSharpness,
        )
        VideoInterlockBanner(
            state = shaderTabInterlock,
            compact = true,
            onClearSlangp = {
                SpectrumPrefs.updateOverlayProfile(shaderTabSystem) { it.copy(retroArchShaderPath = "") }
                runCatching { NativeCore.setLibrashaderPreset("") }
            },
            onSwitchToBalanced = { applyBalancedProfile() },
        )
        val matchedPreset = shaderPresets.firstOrNull { it.path == activeShaderPath }
        val activePresetLabel = when {
            matchedPreset != null && matchedPreset.displayNameRes != 0 -> stringResource(matchedPreset.displayNameRes)
            matchedPreset != null -> matchedPreset.displayName
            activeShaderPath.isNotBlank() -> java.io.File(activeShaderPath).nameWithoutExtension
            else -> stringResource(R.string.off_label)
        }
        StormDsPreferenceCard(
            title = stringResource(R.string.vid_shaders),
            summary = "$activePresetLabel (${shaderPresets.size})",
            onClick = { dlg.showShaderPresetChoice = true },
        )
    }

    val activeShaderPath = SpectrumPrefs.getOverlayProfile(shaderTabSystem).retroArchShaderPath
    if (activeShaderPath.isNotBlank()) {
        val pass0 = remember(activeShaderPath, shaderPassRefresh) {
            ShaderRepository.readPresetPass0Options(activeShaderPath)
        }
        val isCustomClone = activeShaderPath.endsWith("_custom.slangp")
        val filterSummary = stringResource(
            if (pass0.filterLinear) R.string.shader_filter_linear else R.string.shader_filter_nearest,
        )
        val scaleSummary = when {
            !isCustomClone && pass0.scaleType == "viewport" -> stringResource(R.string.shader_scale_default)
            pass0.scaleType == "viewport" -> stringResource(R.string.shader_scale_viewport)
            pass0.scale.startsWith("2") -> "2x"
            pass0.scale.startsWith("3") -> "3x"
            pass0.scale.startsWith("4") -> "4x"
            else -> "1x"
        }
        StormDsPreferenceCard(
            title = stringResource(R.string.shader_pass0_filter_card_title),
            summary = filterSummary,
            onClick = { dlg.showShaderPassFilterChoice = true },
        )
        StormDsPreferenceCard(
            title = stringResource(R.string.shader_pass0_scale_card_title),
            summary = scaleSummary,
            onClick = { dlg.showShaderPassScaleChoice = true },
        )
    }
}

@Composable
private fun SettingsSystemVideoDialogs(
    cfg: SpectrumCoreConfig,
    activeSys: SpectrumSystem,
    vkSupported: Boolean,
    dlg: SettingsDialogFlags,
) {
    if (dlg.showVulkanDriverSheet) {
        VulkanDriverManagerSheet(onDismiss = { dlg.showVulkanDriverSheet = false })
    }

    if (dlg.showActiveSystemChoice) {
        val systems = SpectrumSystem.entries
        val selIdx = systems.indexOfFirst { it.sysId == cfg.activeSystem }.coerceAtLeast(0)
        val opts = systems.map { sys -> StormChoiceOption(title = sys.fullName, subtitle = sys.label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_system_model),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Devices,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = systems.getOrElse(idx) { SpectrumSystem.ZX_SPECTRUM }
                SpectrumPrefs.updateCoreConfig {
                    it.copy(activeSystem = chosen.sysId, activeSubmodel = chosen.defaultSubmodel)
                }
            },
            onDismiss = { dlg.showActiveSystemChoice = false },
        )
    }

    if (dlg.showSubmodelChoice) {
        val subChoices = listOf(NativeCore.MODEL_AUTO to stringResource(R.string.submodel_auto)) +
            activeSys.submodels.map { it.id to it.label }
        val selIdx = subChoices.indexOfFirst { it.first == cfg.activeSubmodel }.coerceAtLeast(0)
        val opts = subChoices.map { (_, label) -> StormChoiceOption(title = label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.rom_details_hardware_override),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Memory,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = subChoices.getOrElse(idx) { subChoices.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(activeSubmodel = chosen) }
            },
            onDismiss = { dlg.showSubmodelChoice = false },
        )
    }

    if (dlg.showJitModeChoice) {
        val jitChoices = listOf(
            Triple(NativeCore.JIT_AUTO, R.string.compiler_profile_auto, R.string.compiler_profile_auto_desc),
            Triple(NativeCore.JIT_COMPATIBILITY, R.string.compiler_profile_compatibility, R.string.compiler_profile_compatibility_desc),
            Triple(NativeCore.JIT_BALANCED, R.string.compiler_profile_balanced, R.string.compiler_profile_balanced_desc),
            Triple(NativeCore.JIT_PERFORMANCE, R.string.compiler_profile_performance, R.string.compiler_profile_performance_desc),
            Triple(NativeCore.JIT_ULTRA, R.string.compiler_profile_ultra, R.string.compiler_profile_ultra_desc),
        )
        val selIdx = jitChoices.indexOfFirst { it.first == cfg.jitMode }.coerceAtLeast(0)
        val opts = jitChoices.map { (_, titleRes, descRes) ->
            StormChoiceOption(
                title = stringResource(titleRes),
                subtitle = stringResource(descRes),
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_storm_compiler_mode),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Speed,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = jitChoices.getOrElse(idx) { jitChoices.first() }.first
                SpectrumPrefs.updateCoreConfig {
                    it.copy(
                        jitMode = chosen,
                        compilerProfile = NativeCore.jitModeToProfile(chosen),
                    )
                }
            },
            onDismiss = { dlg.showJitModeChoice = false },
        )
    }

    if (dlg.showCpuTurboChoice) {
        val speeds = listOf(
            0 to R.string.cpu_turbo_native_desc,
            7 to R.string.cpu_turbo_7_desc,
            14 to R.string.cpu_turbo_14_desc,
            28 to R.string.cpu_turbo_28_desc,
            56 to R.string.cpu_turbo_56_desc,
        )
        val selIdx = speeds.indexOfFirst { it.first == cfg.cpuTurboMhz }.coerceAtLeast(0)
        val nativeStr = stringResource(R.string.cpu_turbo_native)
        val opts = speeds.map { (mhz, descRes) ->
            StormChoiceOption(
                title = if (mhz == 0) nativeStr else "$mhz MHz",
                subtitle = stringResource(descRes),
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_cpu_turbo),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Speed,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val mhz = speeds.getOrElse(idx) { speeds.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(cpuTurboMhz = mhz) }
            },
            onDismiss = { dlg.showCpuTurboChoice = false },
        )
    }

    if (dlg.showJoystickChoice) {
        val joys = listOf(
            NativeCore.JOY_TYPE_KEMPSTON to stringResource(R.string.joy_kempston),
            NativeCore.JOY_TYPE_SINCLAIR_1 to stringResource(R.string.joy_sinclair1),
            NativeCore.JOY_TYPE_SINCLAIR_2 to stringResource(R.string.joy_sinclair2),
            NativeCore.JOY_TYPE_CURSOR to stringResource(R.string.joy_cursor),
            NativeCore.JOY_TYPE_FULLER to stringResource(R.string.joy_fuller),
            NativeCore.JOY_TYPE_MD_3BTN to stringResource(R.string.joy_md3),
        )
        val selIdx = joys.indexOfFirst { it.first == cfg.joystickType }.coerceAtLeast(0)
        val opts = joys.map { (_, label) -> StormChoiceOption(title = label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_joystick_type),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Gamepad,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = joys.getOrElse(idx) { joys.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(joystickType = chosen) }
            },
            onDismiss = { dlg.showJoystickChoice = false },
        )
    }

    if (dlg.showFastForwardChoice) {
        val speeds = listOf(2, 3, 4, 6, 8)
        val selIdx = speeds.indexOf(cfg.fastForwardMultiplier.toInt()).coerceAtLeast(0)
        val opts = speeds.map { StormChoiceOption(title = "${it}x") }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_ff_speed),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Speed,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val speed = speeds.getOrElse(idx) { 2 }.toFloat()
                SpectrumPrefs.updateCoreConfig { it.copy(fastForwardMultiplier = speed) }
            },
            onDismiss = { dlg.showFastForwardChoice = false },
        )
    }

    if (dlg.showFrameSkipChoice) {
        val opts = (0..4).map { fs ->
            StormChoiceOption(title = if (fs == 0) stringResource(R.string.off_label) else "$fs")
        }
        val selIdx = cfg.frameskip.coerceIn(0, 4)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_frame_skip),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Tune,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(frameskip = idx) } },
            onDismiss = { dlg.showFrameSkipChoice = false },
        )
    }

    if (dlg.showRunAheadChoice) {
        val opts = (0..4).map { ra ->
            StormChoiceOption(title = if (ra == 0) stringResource(R.string.off_label) else stringResource(R.string.unit_frames_short, ra))
        }
        val selIdx = cfg.runAheadFrames.coerceIn(0, 4)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_run_ahead),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Speed,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(runAheadFrames = idx) } },
            onDismiss = { dlg.showRunAheadChoice = false },
        )
    }

    if (dlg.showRewindBufferChoice) {
        val sizes = listOf(4, 8, 16, 32, 64)
        val selIdx = sizes.indexOf(cfg.rewindBufferMb).coerceAtLeast(2)
        val opts = sizes.map { StormChoiceOption(title = "$it MB") }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.sys_rewind_buffer_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Memory,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val mb = sizes.getOrElse(idx) { 16 }
                SpectrumPrefs.updateCoreConfig { it.copy(rewindBufferMb = mb) }
            },
            onDismiss = { dlg.showRewindBufferChoice = false },
        )
    }

    if (dlg.showRendererChoice) {
        val selIdx = if (cfg.graphicsBackend == 1 && vkSupported) 1 else 0
        val opts = listOf(
            StormChoiceOption(
                title = "OpenGL",
                subtitle = stringResource(R.string.vid_renderer_opengl_desc),
            ),
            StormChoiceOption(
                title = "Vulkan",
                subtitle = if (vkSupported) {
                    stringResource(R.string.vid_renderer_vulkan_desc)
                } else {
                    stringResource(R.string.vid_vk_not_supported)
                },
                enabled = vkSupported,
            ),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_renderer_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Tv,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(graphicsBackend = idx) } },
            onDismiss = { dlg.showRendererChoice = false },
        )
    }

    if (dlg.showResolutionScaleChoice) {
        val scales = listOf(1, 2, 3, 4)
        val selIdx = (cfg.resolutionScale - 1).coerceIn(0, 3)
        val opts = scales.map { s -> StormChoiceOption(title = stringResource(R.string.vid_scale_native_fmt, s)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_scale),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.AspectRatio,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(resolutionScale = scales[idx]) } },
            onDismiss = { dlg.showResolutionScaleChoice = false },
        )
    }

    if (dlg.showBorderModeChoice) {
        val opts = listOf(
            StormChoiceOption(title = stringResource(R.string.border_none)),
            StormChoiceOption(title = stringResource(R.string.border_normal)),
            StormChoiceOption(title = stringResource(R.string.border_full)),
        )
        val selIdx = cfg.borderMode.coerceIn(0, 2)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_border_mode),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.AspectRatio,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(borderMode = idx) } },
            onDismiss = { dlg.showBorderModeChoice = false },
        )
    }

    if (dlg.showPaletteChoice) {
        val pals = listOf(
            NativeCore.PALETTE_RGB_ACCURATE to stringResource(R.string.pal_rgb_accurate),
            NativeCore.PALETTE_PAL_COMPOSITE to stringResource(R.string.pal_pal_composite),
            NativeCore.PALETTE_ULAPLUS to stringResource(R.string.pal_ulaplus),
            NativeCore.PALETTE_MONO_WHITE to stringResource(R.string.pal_mono_white),
            NativeCore.PALETTE_MONO_GREEN to stringResource(R.string.pal_mono_green),
            NativeCore.PALETTE_MONO_AMBER to stringResource(R.string.pal_mono_amber),
        )
        val selIdx = pals.indexOfFirst { it.first == cfg.paletteMode }.coerceAtLeast(0)
        val opts = pals.map { (_, name) -> StormChoiceOption(title = name) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_palette_mode),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Palette,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = pals.getOrElse(idx) { pals.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(paletteMode = chosen) }
            },
            onDismiss = { dlg.showPaletteChoice = false },
        )
    }

    if (dlg.showAspectModeChoice) {
        val opts = listOf(
            StormChoiceOption(title = stringResource(R.string.vid_aspect_orig)),
            StormChoiceOption(title = stringResource(R.string.vid_aspect_int)),
            StormChoiceOption(title = stringResource(R.string.vid_aspect_full)),
        )
        val selIdx = cfg.aspectMode.coerceIn(0, 2)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_aspect),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.AspectRatio,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(aspectMode = idx) } },
            onDismiss = { dlg.showAspectModeChoice = false },
        )
    }

    if (dlg.showVideoFilterChoice) {
        val hasSlangp = SpectrumSystem.entries.any {
            SpectrumPrefs.getOverlayProfile(it).retroArchShaderPath.isNotBlank()
        }
        val isMaxPerf = SpectrumPrefs.getEffectiveOptimizationProfile() == NativeCore.OPT_PERFORMANCE ||
            cfg.optimizationProfile == NativeCore.OPT_PERFORMANCE
        val lockedTag = stringResource(R.string.video_interlock_locked_by_max_perf_tag)
        val builtinFilters = listOf(
            Triple(NativeCore.FILTER_CRT_SCANLINES, R.string.filter_crt_scanlines, R.string.filter_crt_scanlines_desc),
            Triple(NativeCore.FILTER_RGB_SUBPIXEL, R.string.filter_rgb_subpixel, R.string.filter_rgb_subpixel_desc),
            Triple(NativeCore.FILTER_LCD_GRID, R.string.filter_lcd_grid, R.string.filter_lcd_grid_desc),
            Triple(NativeCore.FILTER_SHARP_BILINEAR, R.string.filter_sharp_bilinear, R.string.filter_sharp_bilinear_desc),
            Triple(NativeCore.FILTER_XBRZ_LITE, R.string.filter_xbrz_lite, R.string.filter_xbrz_lite_desc),
            Triple(NativeCore.FILTER_NEAREST, R.string.filter_nearest, R.string.filter_nearest_desc),
            Triple(NativeCore.FILTER_BILINEAR, R.string.filter_bilinear, R.string.filter_bilinear_desc),
            Triple(NativeCore.FILTER_FSR1, R.string.filter_fsr1, R.string.filter_fsr1_desc),
            Triple(NativeCore.FILTER_FSR3, R.string.filter_fsr3, R.string.filter_fsr3_desc),
        )
        val selIdx = builtinFilters.indexOfFirst { it.first == cfg.videoFilter }.coerceAtLeast(0)
        val opts = builtinFilters.map { (id, resId, descRes) ->
            val lockedByPerf = isMaxPerf && id == NativeCore.FILTER_FSR3
            val enabled = !hasSlangp && !lockedByPerf
            val baseTitle = stringResource(resId)
            val baseDesc = stringResource(descRes)
            StormChoiceOption(
                title = baseTitle,
                subtitle = if (lockedByPerf) "$lockedTag - $baseDesc" else baseDesc,
                enabled = enabled,
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_builtin_filter),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Tune,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val filterId = builtinFilters[idx].first
                val isFsr = filterId == NativeCore.FILTER_FSR1 || filterId == NativeCore.FILTER_FSR3
                SpectrumPrefs.updateCoreConfig { it.copy(videoFilter = filterId, fsrEnabled = isFsr) }
            },
            onDismiss = { dlg.showVideoFilterChoice = false },
        )
    }

    if (dlg.showFsrQualityChoice) {
        val fsrQualities = listOf(
            Triple(0, R.string.vid_fsr_q_native, R.string.vid_fsr_q_native_desc),
            Triple(1, R.string.vid_fsr_q_super, R.string.vid_fsr_q_super_desc),
            Triple(2, R.string.vid_fsr_q_quality, R.string.vid_fsr_q_quality_desc),
            Triple(3, R.string.vid_fsr_q_balanced, R.string.vid_fsr_q_balanced_desc),
            Triple(4, R.string.vid_fsr_q_performance, R.string.vid_fsr_q_performance_desc),
            Triple(5, R.string.vid_fsr_q_ultra_perf, R.string.vid_fsr_q_ultra_perf_desc),
        )
        val selIdx = cfg.fsrQualityMode.coerceIn(0, 5)
        val opts = fsrQualities.map { (_, resId, descRes) ->
            StormChoiceOption(
                title = stringResource(resId),
                subtitle = stringResource(descRes),
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_fsr_quality),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.GridView,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val q = fsrQualities.getOrElse(idx) { fsrQualities.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(fsrQualityMode = q) }
            },
            onDismiss = { dlg.showFsrQualityChoice = false },
        )
    }

    if (dlg.showDepth3dModeChoice) {
        val opts = listOf(
            StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_off)),
            StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_gyro)),
            StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_anaglyph)),
            StormChoiceOption(title = stringResource(R.string.vid_depth3d_mode_sbs)),
        )
        val selIdx = cfg.depth3dMode.coerceIn(0, 3)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_depth3d_mode_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.GridView,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(depth3dMode = idx) } },
            onDismiss = { dlg.showDepth3dModeChoice = false },
        )
    }

    if (dlg.showDepth3dStrengthChoice) {
        val values = listOf(25, 50, 75, 100)
        val selIdx = values.indexOf(cfg.depth3dStrength).let { if (it >= 0) it else 1 }
        val opts = values.map { StormChoiceOption(title = "$it%") }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_depth3d_strength_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.GridView,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(depth3dStrength = values[idx]) } },
            onDismiss = { dlg.showDepth3dStrengthChoice = false },
        )
    }
}

@Composable
private fun SettingsAudioGeneralDialogs(
    cfg: SpectrumCoreConfig,
    cleanAppVer: String,
    dlg: SettingsDialogFlags,
) {
    val context = LocalContext.current
    val colors = watermelon
    if (dlg.showAudioLatencyChoice) {
        val latencies = listOf(0 to 16, 1 to 32, 2 to 48, 3 to 64)
        val selIdx = cfg.audioLatency.coerceIn(0, 3)
        val opts = latencies.map { (_, ms) -> StormChoiceOption(title = stringResource(R.string.aud_latency_ms_fmt, ms)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.aud_latency_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.GraphicEq,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(audioLatency = idx) } },
            onDismiss = { dlg.showAudioLatencyChoice = false },
        )
    }

    if (dlg.showAudioInterpChoice) {
        val interps = listOf(
            NativeCore.INTERP_NEAREST to R.string.aud_interp_nearest,
            NativeCore.INTERP_LINEAR to R.string.aud_interp_linear,
            NativeCore.INTERP_HERMITE to R.string.aud_interp_hermite,
        )
        val selIdx = interps.indexOfFirst { it.first == cfg.audioInterpMode }.coerceAtLeast(0)
        val opts = interps.map { (_, resId) -> StormChoiceOption(title = stringResource(resId)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.aud_interp_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Tune,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(audioInterpMode = interps[idx].first) } },
            onDismiss = { dlg.showAudioInterpChoice = false },
        )
    }

    if (dlg.showAudioHighpassChoice) {
        val hps = listOf(
            NativeCore.HIGHPASS_OFF to R.string.off_label,
            NativeCore.HIGHPASS_ACCURATE to R.string.aud_hp_accurate,
            NativeCore.HIGHPASS_REMOVE_DC to R.string.aud_hp_dc,
        )
        val selIdx = hps.indexOfFirst { it.first == cfg.audioHighpassMode }.coerceAtLeast(0)
        val opts = hps.map { (_, resId) -> StormChoiceOption(title = stringResource(resId)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.aud_highpass),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.GraphicEq,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(audioHighpassMode = hps[idx].first) } },
            onDismiss = { dlg.showAudioHighpassChoice = false },
        )
    }

    if (dlg.showAyStereoChoice) {
        val stereos = listOf(
            NativeCore.AY_STEREO_ABC to "ABC Stereo",
            NativeCore.AY_STEREO_ACB to "ACB Stereo",
            NativeCore.AY_STEREO_MONO to stringResource(R.string.ay_stereo_mono),
        )
        val selIdx = stereos.indexOfFirst { it.first == cfg.ayStereoMode }.coerceAtLeast(0)
        val opts = stereos.map { (_, label) -> StormChoiceOption(title = label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_ay_stereo),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Tune,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(ayStereoMode = stereos[idx].first) } },
            onDismiss = { dlg.showAyStereoChoice = false },
        )
    }

    if (dlg.showPeriodicSaveChoice) {
        val intervalsSec = listOf(0, 60, 120, 300, 600)
        val selIdx = intervalsSec.indexOf(cfg.autoSaveIntervalSec).let { if (it >= 0) it else 1 }
        val opts = intervalsSec.map { sec ->
            StormChoiceOption(
                title = if (sec == 0) stringResource(R.string.off_label) else stringResource(R.string.save_periodic_min_fmt, sec / 60),
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.save_periodic_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Save,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(autoSaveIntervalSec = intervalsSec[idx]) } },
            onDismiss = { dlg.showPeriodicSaveChoice = false },
        )
    }

    if (dlg.showCardStyleChoice) {
        val styles = listOf(
            "3d_boxart" to R.string.card_style_3d,
            "glassmorphism" to R.string.card_style_glass,
            "flat_minimal" to R.string.card_style_minimal,
        )
        val selIdx = styles.indexOfFirst { it.first == AppThemeManager.cardStyleState.value }.coerceAtLeast(0)
        val opts = styles.map { (_, resId) -> StormChoiceOption(title = stringResource(resId)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.card_style_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Palette,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = styles.getOrElse(idx) { styles.first() }.first
                AppThemeManager.updateCardStyle(context, chosen)
                SpectrumPrefs.updateCoreConfig { it.copy(cardStyle = chosen) }
            },
            onDismiss = { dlg.showCardStyleChoice = false },
        )
    }

    if (dlg.showDisplayNameChoice) {
        val selIdx = cfg.romDisplayNameMode.coerceIn(0, 1)
        val opts = listOf(
            StormChoiceOption(title = stringResource(R.string.display_name_file)),
            StormChoiceOption(title = stringResource(R.string.display_name_header)),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.display_name_mode),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Folder,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(romDisplayNameMode = idx) } },
            onDismiss = { dlg.showDisplayNameChoice = false },
        )
    }

    if (dlg.showThemeChoice) {
        val themes = Theme.entries
        val selIdx = themes.indexOf(AppThemeManager.themeState.value).coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.theme_section),
            subtitle = themeOptionLabel(AppThemeManager.themeState.value),
            icon = Icons.Filled.Palette,
            options = themes.map { t ->
                StormChoiceOption(
                    title = t.displayName,
                    subtitle = t.localizedSubtitle(),
                )
            },
            selectedIndex = selIdx,
            onSelect = { idx ->
                themes.getOrNull(idx)?.let { AppThemeManager.updateTheme(context, it) }
            },
            onDismiss = { dlg.showThemeChoice = false },
        )
    }

    if (dlg.showAccentChoice) {
        val selIdx = ACCENT_PRESETS.indexOfFirst { it.key == AppThemeManager.accentColorState.value }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.accent_section),
            subtitle = ACCENT_PRESETS[selIdx].localizedLabel(),
            icon = Icons.Filled.Palette,
            options = ACCENT_PRESETS.map { preset ->
                StormChoiceOption(
                    title = preset.localizedLabel(),
                    swatchColor = preset.previewColor,
                )
            },
            selectedIndex = selIdx,
            onSelect = { idx ->
                ACCENT_PRESETS.getOrNull(idx)?.let { preset ->
                    AppThemeManager.updateAccent(context, preset.key)
                    SpectrumPrefs.updateCoreConfig { it.copy(accentColorKey = preset.key) }
                }
            },
            onDismiss = { dlg.showAccentChoice = false },
        )
    }

    if (dlg.showFastForwardModeChoice) {
        val opts = listOf(
            "toggle" to stringResource(R.string.ctrl_ff_toggle),
            "hold" to stringResource(R.string.ctrl_ff_hold),
        )
        val selIdx = if (cfg.fastForwardMode.equals("hold", ignoreCase = true)) 1 else 0
        StormSettingsChoiceDialog(
            title = stringResource(R.string.ctrl_ff_mode),
            subtitle = opts[selIdx].second,
            icon = Icons.Filled.Tune,
            options = opts.map { StormChoiceOption(title = it.second) },
            selectedIndex = selIdx,
            onSelect = { idx ->
                val mode = opts.getOrElse(idx) { opts.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(fastForwardMode = mode) }
            },
            onDismiss = { dlg.showFastForwardModeChoice = false },
        )
    }

    if (dlg.showLanguageChoice) {
        val langs = listOf(
            "system" to "\uD83C\uDF10 ${stringResource(R.string.lang_system)}",
            "en" to "\uD83C\uDDFA\uD83C\uDDF8 English",
            "ru" to "\uD83C\uDDF7\uD83C\uDDFA \u0420\u0443\u0441\u0441\u043a\u0438\u0439",
            "de" to "\uD83C\uDDE9\uD83C\uDDEA Deutsch",
            "fr" to "\uD83C\uDDEB\uD83C\uDDF7 Fran\u00e7ais",
            "es" to "\uD83C\uDDEA\uD83C\uDDF8 Espa\u00f1ol",
            "it" to "\uD83C\uDDEE\uD83C\uDDF9 Italiano",
            "pt-BR" to "\uD83C\uDDE7\uD83C\uDDF7 Portugu\u00eas (BR)",
            "id" to "\uD83C\uDDEE\uD83C\uDDE9 Bahasa Indonesia",
            "ja" to "\uD83C\uDDEF\uD83C\uDDF5 \u65e5\u672c\u8a9e",
            "zh-Hans" to "\uD83C\uDDE8\uD83C\uDDF3 \u7b80\u4f53\u4e2d\u6587",
            "ko" to "\uD83C\uDDF0\uD83C\uDDF7 \ud55c\uad6d\uc5b4",
            "hi" to "\uD83C\uDDEE\uD83C\uDDF3 \u0939\u093f\u0928\u094d\u0926\u0940",
        )
        val selIdx = langs.indexOfFirst { it.first == cfg.appLanguage }.coerceAtLeast(0)
        val opts = langs.map { (_, label) -> StormChoiceOption(title = label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.language_section),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Language,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val tag = langs.getOrElse(idx) { langs.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(appLanguage = tag) }
                SpectrumPrefs.applyAppLanguage(tag)
            },
            onDismiss = { dlg.showLanguageChoice = false },
        )
    }

    if (dlg.showOrientationChoice) {
        val optsList = listOf(
            AppOrientation.AUTO to R.string.app_orientation_auto,
            AppOrientation.PORTRAIT to R.string.app_orientation_portrait,
            AppOrientation.LANDSCAPE to R.string.app_orientation_landscape,
        )
        val cur = AppOrientation.fromPrefValue(cfg.appOrientation)
        val selIdx = optsList.indexOfFirst { it.first == cur }.coerceAtLeast(0)
        val opts = optsList.map { (_, resId) -> StormChoiceOption(title = stringResource(resId)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.orientation_section),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.AspectRatio,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                optsList.getOrNull(idx)?.first?.let { AppOrientationManager.applyAll(it) }
            },
            onDismiss = { dlg.showOrientationChoice = false },
        )
    }

    if (dlg.showUpdateChannelChoice) {
        val selIdx = if (cfg.updateChannel == "beta") 1 else 0
        val opts = listOf(
            StormChoiceOption(title = stringResource(R.string.update_channel_stable)),
            StormChoiceOption(title = stringResource(R.string.update_channel_beta)),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.update_channel_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.SystemUpdate,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val ch = if (idx == 1) "beta" else "stable"
                SpectrumPrefs.updateCoreConfig { it.copy(updateChannel = ch) }
            },
            onDismiss = { dlg.showUpdateChannelChoice = false },
        )
    }

    if (dlg.showUpdateSourceChoice) {
        val sources = listOf(
            "auto" to stringResource(R.string.update_source_auto),
            "storm" to "STORM GAMES WORLD",
            "github" to stringResource(R.string.update_source_github),
        )
        val selIdx = sources.indexOfFirst { it.first == cfg.updateSourcePref }.coerceAtLeast(0)
        val opts = sources.map { (_, label) -> StormChoiceOption(title = label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.update_source_default),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.SystemUpdate,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = sources.getOrElse(idx) { sources.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(updateSourcePref = chosen) }
            },
            onDismiss = { dlg.showUpdateSourceChoice = false },
        )
    }

    if (dlg.showResetAllConfirm) {
        StormDsDialogScaffold(
            onDismiss = { dlg.showResetAllConfirm = false },
            title = stringResource(R.string.reset_all_settings),
            icon = Icons.Filled.RestartAlt,
            iconTint = colors.red,
            maxWidth = 420.dp,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.reset_all_settings_confirm),
                    color = colors.text2,
                    fontSize = 13.5.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                            .clickable { dlg.showResetAllConfirm = false },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.cancel), color = colors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.red)
                            .clickable {
                                SpectrumPrefs.resetAllSettings(context)
                                AppThemeManager.updateTheme(context, Theme.MIDNIGHT)
                                AppThemeManager.updateAccent(context, AppThemeManager.DEFAULT_ACCENT_KEY)
                                AppThemeManager.updateCardStyle(context, "3d_boxart")
                                dlg.showResetAllConfirm = false
                                Toast.makeText(context, context.getString(R.string.reset_all_done), Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.confirm), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    if (dlg.showLicensesDialog) {
        val onAccent = if (colors.green.luminance() > 0.5f) Color(0xFF0A0A0F) else Color.White
        StormDsDialogScaffold(
            onDismiss = { dlg.showLicensesDialog = false },
            title = stringResource(R.string.about_third_party_licenses),
            subtitle = "STORM SPECTRUM $cleanAppVer",
            icon = Icons.Filled.Info,
            maxWidth = 620.dp,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf(
                    "STORM CORE - Z80 / Z80N Architecture" to "GPLv2+ - ZX Spectrum 16K/48K/128K/+2/+2A/+3, ZX Spectrum Next, Pentagon, Scorpion, ATM Turbo",
                    "STORM CORE - Sinclair Micro & Forth Architecture" to "GPLv3 - Sinclair ZX80, ZX81 and Jupiter Ace emulation engine",
                    "STORM CORE - MGT SAM Architecture" to "GPLv2+ - MGT SAM Coupe and SAA1099 / SID audio synthesis",
                    "STORM CORE - MC68008 Architecture" to "GPLv3 - Sinclair QL 32-bit emulation engine",
                    "AY-3-8910 / YM2149 / TurboSound / Covox" to "Cycle-accurate PSG and DAC synthesis",
                    "rcheevos" to "MIT License - RetroAchievements client runtime",
                    "Oboe" to "Apache License 2.0 - Google low-latency Android audio",
                    "librashader" to "MPL-2.0 / GPL-3.0 - RetroArch .slangp shader pipeline",
                    "Coil" to "Apache License 2.0 - Kotlin-first image loading",
                    "Jetpack Compose" to "Apache License 2.0 - Android declarative UI",
                ).forEach { (title, licenseText) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                            .padding(12.dp),
                    ) {
                        Text(title, color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(3.dp))
                        Text(licenseText, color = colors.text2, fontFamily = Manrope, fontSize = 12.sp)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.green)
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/ReiKatari/STORM_SPECTRUM/blob/main/THIRD_PARTY_LICENSES.md"),
                                    ),
                                )
                            }
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.about_github_title),
                        color = onAccent,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun GridSelectChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.greenDim else colors.surface3)
            .border(1.5.dp, if (selected) colors.green else colors.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) colors.green else colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun themeOptionLabel(theme: Theme): String = "${theme.displayName} - ${theme.localizedSubtitle()}"

@Composable
private fun SettingsSearchModalDialog(
    query: String,
    onQueryChange: (String) -> Unit,
    entries: List<SettingsSearchEntry>,
    onSelectEntry: (SettingsSearchEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val focusRequester = remember { FocusRequester() }
    val trimmed = query.trim()
    val filtered = remember(trimmed, entries) {
        if (trimmed.isEmpty()) {
            entries
        } else {
            entries.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.categoryTitle.contains(trimmed, ignoreCase = true)
            }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.settings_search_title),
        subtitle = stringResource(R.string.settings_search_results_count, filtered.size),
        icon = Icons.Filled.Search,
        maxWidth = 760.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_search_title),
                            color = colors.text3,
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        cursorBrush = SolidColor(colors.green),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }
                if (query.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.clear),
                        tint = colors.text2,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onQueryChange("") },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                filtered.forEach { entry ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                            .clickable { onSelectEntry(entry) }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            tint = colors.green,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = entry.categoryTitle,
                                color = colors.text2,
                                fontFamily = Manrope,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_roms_found),
                        color = colors.text3,
                        fontFamily = Manrope,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}

private fun formatSafFolderLabel(
    rawUri: String,
    internalStorageLabel: String,
    sdStorageLabel: String,
): Pair<String, String> {
    val decoded = runCatching { Uri.decode(rawUri) }.getOrDefault(rawUri)
    val treePart = decoded.substringAfter("/tree/", "")
    if (treePart.isBlank()) {
        val fallback = decoded.substringAfterLast('/').ifBlank { decoded }
        return fallback to rawUri
    }
    val volume = treePart.substringBefore(':', "")
    val relPath = treePart.substringAfter(':', "").trim('/')
    val storageLabel = if (volume.equals("primary", ignoreCase = true) || volume.isEmpty()) {
        internalStorageLabel
    } else {
        "$sdStorageLabel ($volume)"
    }
    val folderName = relPath.substringAfterLast('/').ifBlank { storageLabel }
    val subtitle = if (relPath.isNotBlank()) "$storageLabel / $relPath" else storageLabel
    return folderName to subtitle
}
