package com.stormspectrum.emulator.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import com.stormspectrum.emulator.netplay.UnifiedNetplay4ModeSection
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tv
import androidx.compose.runtime.Composable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.focusGroup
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.BuildConfig
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RetroArchShaderPreset
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.PhysicalAction
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormBottomBackBar
import com.stormspectrum.emulator.ui.common.StormHintTrigger
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.ra.RetroAchievementsSettingsContent
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.StormBlockFocusCycle
import com.stormspectrum.emulator.ui.theme.StormTvCalibrationBackgroundLayer
import com.stormspectrum.emulator.ui.theme.TvCalibrationMode
import com.stormspectrum.emulator.ui.theme.rememberStormBlockFocusCycle
import com.stormspectrum.emulator.ui.theme.stormBlockFocusCycle
import com.stormspectrum.emulator.ui.theme.watermelon
import com.stormspectrum.emulator.update.DualMirrorUpdateBundle
import com.stormspectrum.emulator.update.StormUpdateInfoMode
import com.stormspectrum.emulator.update.StormUpdateMirrorClient
import com.stormspectrum.emulator.update.StormUpdateSession
import com.stormspectrum.emulator.update.UpdateCheckResult
import com.stormspectrum.emulator.vulkandriver.GraphicsTelemetry
import com.stormspectrum.emulator.vulkandriver.VulkanDriverRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.stormgames.spectrum.CompilerStats
import ru.stormgames.spectrum.NativeCore


@Composable
internal fun SettingsScreen(
    initialPage: SettingsPage,
    awaitingAction: PhysicalAction?,
    awaitingPlayerPort: Int,
    shaderTick: Int,
    biosTick: Int,
    launchedInGame: Boolean,
    onReturnToGame: () -> Unit,
    onCloseActivity: () -> Unit,
    onImportBios: () -> Unit,
    onImportShader: (SpectrumSystem) -> Unit,
    onOpenLayoutEditor: (SpectrumSystem) -> Unit,
    onStartBindKey: (Int, PhysicalAction) -> Unit,
    onCancelBindKey: () -> Unit,
    onExportBackup: () -> Unit,
    onAddRomFolder: () -> Unit,
    onRegisterBlockCycle: (StormBlockFocusCycle) -> Unit = {},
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
    var lastFocusedSettingKey by rememberSaveable { mutableStateOf<String?>(null) }
    val scrollPosByPage = remember { mutableMapOf<String, Int>() }
    val settingsBlockCycle = rememberStormBlockFocusCycle(2)
    LaunchedEffect(settingsBlockCycle) {
        onRegisterBlockCycle(settingsBlockCycle)
    }
    val pageContentFocus = settingsBlockCycle.blocks[1]
    val pageScrollState = rememberScrollState()
    val settingsView = LocalView.current
    val settingsIsTv = remember(context) { (((context.getSystemService(android.content.Context.UI_MODE_SERVICE) as? android.app.UiModeManager)?.currentModeType == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION) || context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)) }
    val navigateToPageWithState: (SettingsPage) -> Unit = { target ->
        scrollPosByPage[currentPageName] = pageScrollState.value
        lastFocusedSettingKey = target.name
        currentPageName = target.name
    }
    LaunchedEffect(currentPageName, searchOpen, settingsIsTv) {
        if (searchOpen) {
            scrollPosByPage[currentPageName] = pageScrollState.value
            return@LaunchedEffect
        }
        val savedPos = scrollPosByPage[currentPageName] ?: 0
        withFrameNanos { }
        runCatching { pageScrollState.requestScrollToItem(savedPos) }
        val wantFocus = settingsIsTv || !settingsView.isInTouchMode || android.view.InputDevice.getDeviceIds().any { id -> val d = android.view.InputDevice.getDevice(id); d != null && !d.isVirtual && ((d.sources and android.view.InputDevice.SOURCE_GAMEPAD) == android.view.InputDevice.SOURCE_GAMEPAD || (d.sources and android.view.InputDevice.SOURCE_JOYSTICK) == android.view.InputDevice.SOURCE_JOYSTICK) }
        if (!wantFocus) return@LaunchedEffect
        for (attempt in 0 until 6) {
            withFrameNanos { }
            val ok = restoreFocusToPreference(pageContentFocus)
            if (ok) break
            kotlinx.coroutines.delay(30L)
        }
    }

    var shaderTabSystem by remember { mutableStateOf(SpectrumSystem.fromSysId(cfg.activeSystem)) }
    var selectedControlSystem by rememberSaveable { mutableStateOf(SpectrumSystem.fromSysId(cfg.activeSystem)) }
    var selectedGamepadPlayerPort by remember { mutableIntStateOf(0) }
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
        if (raw.isBlank()) "1.11.3" else raw
    }

    val runManualUpdateCheck: () -> Unit = {
        updateStatus = context.getString(R.string.update_checking)
        scope.launch {
            when (
                val res = StormUpdateMirrorClient.checkLatestUpdateDetailed(
                    preferredSource = SpectrumPrefs.coreConfigState.value.updateSourcePref,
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

    LaunchedEffect(cfg.customVulkanDriverPath) {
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
            navigateToPageWithState(SettingsPage.CONTROLS)
        } else if (currentPage == SettingsPage.HOME) {
            onCloseActivity()
        } else {
            navigateToPageWithState(SettingsPage.HOME)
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
    val audioLatencyMs = cfg.audioLatencyMs.takeIf { it in listOf(6, 12, 16, 32, 48, 64) } ?: 32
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
        "en" -> "English"
        "ru" -> "\u0420\u0443\u0441\u0441\u043a\u0438\u0439"
        "de" -> "Deutsch"
        "fr" -> "Fran\u00e7ais"
        "es" -> "Espa\u00f1ol"
        "it" -> "Italiano"
        "pt-BR" -> "Portugu\u00eas (BR)"
        "id" -> "Bahasa Indonesia"
        "ja" -> "\u65e5\u672c\u8a9e"
        "zh-Hans" -> "\u7b80\u4f53\u4e2d\u6587"
        "ko" -> "\ud55c\uad6d\uc5b4"
        "hi" -> "\u0939\u093f\u0928\u094d\u0926\u0940"
        else -> cfg.appLanguage
    }
    val raRev = SpectrumPrefs.raPrefsRevState.intValue
    val raUser = remember(raRev) { SpectrumPrefs.getRaUsername() }

    val systemLiveSub = "STORM CORE • STORM COMPILER • ${activeSys.label} • $submodelLabel • $cpuTurboLabel"
    val videoLiveSub = "$rendererShort · ${stringResource(R.string.vid_scale_native_fmt, cfg.resolutionScale)}"
    val audioStateLabel = if (cfg.audioMuted) stringResource(R.string.off_label) else stringResource(R.string.aud_latency_ms_fmt, audioLatencyMs)
    val audioLiveSub = "$audioStateLabel · $audioInterpShort"
    val controlsLiveSub = "${stringResource(R.string.ctrl_gamepad)} · ${stringResource(R.string.skin_title)}"
    val saveFilesLiveSub = "${if (cfg.autoSaveOnExit) stringResource(R.string.save_auto_exit_title) else stringResource(R.string.off_label)} · $periodicSub"
    val libraryLiveSub = "${stringResource(R.string.rom_folders_count_fmt, folderCount)} · $cardStyleLabel"
    val generalLiveSub = "$activeThemeName · $langTagLabel"
    val aboutLiveSub = "STORM SPECTRUM $cleanAppVer · ${stringResource(R.string.update_channel_stable)}"
    val raHasToken = remember(raRev) { SpectrumPrefs.getRaToken().isNotBlank() }
    val raPoints = remember(raRev) { SpectrumPrefs.getRaPoints() }
    val raLiveSub = if (raUser.isNotBlank() && raHasToken) {
        stringResource(R.string.ra_connected_as, "$raUser (${stringResource(R.string.unit_pts_fmt, raPoints)})")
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
        SettingsPage.MULTIPLAYER -> stringResource(R.string.mp_title)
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
        SettingsPage.MULTIPLAYER -> stringResource(R.string.mp_settings_subtitle)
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
        SettingsPage.MULTIPLAYER -> Icons.Filled.Groups
        SettingsPage.LIBRARY -> Icons.Filled.Folder
        SettingsPage.GENERAL -> Icons.Filled.Palette
        SettingsPage.ABOUT -> Icons.Filled.Info
    }

    val searchIndex = rememberSettingsSearchIndex()
    val tvCalMode = TvCalibrationMode.fromId(cfg.tvCalibrationMode)
    val tvBgEnabled = cfg.tvCalibrationAsBackground && tvCalMode != TvCalibrationMode.OFF
    val panelBg = if (tvBgEnabled) androidx.compose.ui.graphics.Color.Transparent else colors.bg

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .stormBlockFocusCycle(settingsBlockCycle),
    ) {
        StormTvCalibrationBackgroundLayer(
            mode = tvCalMode,
            enabled = tvBgEnabled,
            isDarkTheme = colors.isDark,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(if (tvBgEnabled) androidx.compose.ui.graphics.Color.Transparent else colors.bg),
        ) {
            // STORM DS Identical Header (64.dp, 24.dp icon, Return to Game pill, Search on HOME)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(panelBg)
                    .focusRequester(settingsBlockCycle.blocks[0])
                    .focusGroup()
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
                Spacer(Modifier.width(4.dp))
                StormHintTrigger(
                    title = pageTitle,
                    message = pageSubtitle,
                    iconTint = colors.text2,
                )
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
                .focusRequester(pageContentFocus).focusGroup().verticalScroll(pageScrollState)
                .padding(bottom = 16.dp),
        ) {
            when (currentPage) {
                SettingsPage.HOME -> SettingsHomePageContent(
                    isTabletTwoCol = isTabletTwoCol,
                    systemLiveSub = systemLiveSub,
                    videoLiveSub = videoLiveSub,
                    audioLiveSub = audioLiveSub,
                    controlsLiveSub = controlsLiveSub,
                    saveFilesLiveSub = saveFilesLiveSub,
                    libraryLiveSub = libraryLiveSub,
                    generalLiveSub = generalLiveSub,
                    aboutLiveSub = aboutLiveSub,
                    raLiveSub = raLiveSub,
                    onNavigateToPage = { navigateToPageWithState(it) },
                    onOpenMultiplayer = { navigateToPageWithState(SettingsPage.MULTIPLAYER) },
                )

                SettingsPage.SYSTEM -> SettingsSystemPageContent(
                    cfg = cfg,
                    dlg = dlg,
                    compilerProbeStats = compilerProbeStats,
                    activeSys = activeSys,
                    submodelLabel = submodelLabel,
                    jitLabel = jitLabel,
                    jitDesc = jitDesc,
                    cpuTurboLabel = cpuTurboLabel,
                    cpuTurboDesc = cpuTurboDesc,
                    biosTick = biosTick,
                    onImportBios = onImportBios,
                )

                SettingsPage.VIDEO -> SettingsVideoPageContent(
                    cfg = cfg,
                    gfxTelemetry = gfxTelemetry,
                    vkSupported = vkSupported,
                    vkGpuName = vkGpuName,
                    displayRefreshHz = displayRefreshHz,
                    librashaderReady = librashaderReady,
                    shaderTabSystem = shaderTabSystem,
                    onShaderTabSystemChange = { shaderTabSystem = it },
                    shaderPresets = shaderPresets,
                    shaderPassRefresh = shaderPassRefresh,
                    dlg = dlg,
                    onImportShader = onImportShader,
                )

                SettingsPage.AUDIO -> SettingsAudioPageContent(
                    cfg = cfg,
                    dlg = dlg,
                    audioLatencyMs = audioLatencyMs,
                    audioInterpShort = audioInterpShort,
                )

                SettingsPage.CONTROLS -> SettingsControlsPageContent(
                    cfg = cfg,
                    dlg = dlg,
                    selectedControlSystem = selectedControlSystem,
                    onSelectControlSystem = { selectedControlSystem = it },
                    onOpenGamepadPage = { slot -> selectedGamepadPlayerPort = slot; navigateToPageWithState(SettingsPage.GAMEPAD) },
                    onOpenSkinDialog = { skinDialogSystem = it },
                    onOpenOverlayDialog = { overlayDialogSystem = it },
                    onOpenMagicStudioDialog = { magicStudioSystem = it },
                    onOpenLayoutEditor = onOpenLayoutEditor,
                )

                SettingsPage.GAMEPAD -> PhysicalInputSetupContent(
                    awaitingAction = awaitingAction,
                    awaitingPlayerPort = awaitingPlayerPort,
                    initialPlayerPort = selectedGamepadPlayerPort,
                    onStartBind = onStartBindKey,
                    onCancelBind = onCancelBindKey,
                )

                SettingsPage.SAVE_FILES -> SettingsSaveFilesPageContent(
                    cfg = cfg,
                    dlg = dlg,
                    periodicSub = periodicSub,
                )

                SettingsPage.RETRO_ACHIEVEMENTS -> RetroAchievementsSettingsContent()

                SettingsPage.MULTIPLAYER -> Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    UnifiedNetplay4ModeSection(nativeHandle = 0L)
                }

                SettingsPage.LIBRARY -> SettingsLibraryPageContent(
                    cfg = cfg,
                    dlg = dlg,
                    cardStyleLabel = cardStyleLabel,
                    onAddRomFolder = onAddRomFolder,
                )

                SettingsPage.GENERAL -> SettingsGeneralPageContent(
                    cfg = cfg,
                    dlg = dlg,
                    onExportBackup = onExportBackup,
                )

                SettingsPage.ABOUT -> SettingsAboutPageContent(
                    cfg = cfg,
                    dlg = dlg,
                    cleanAppVer = cleanAppVer,
                    updateStatus = updateStatus,
                    gfxTelemetry = gfxTelemetry,
                    vkSupported = vkSupported,
                    vkGpuName = vkGpuName,
                    librashaderReady = librashaderReady,
                    rendererShort = rendererShort,
                    onManualUpdateCheck = runManualUpdateCheck,
                )
            }
        }

        StormBottomBackBar(
            onBack = handleBack,
            backgroundColor = panelBg,
            showDivider = false,
            applyNavigationBarPadding = true,
        )
        }
    }

    SettingsOverlayDialogs(
        cfg = cfg,
        activeSys = activeSys,
        vkSupported = vkSupported,
        cleanAppVer = cleanAppVer,
        dlg = dlg,
        searchOpen = searchOpen,
        searchQuery = searchQuery,
        searchIndex = searchIndex,
        onSearchQueryChange = { searchQuery = it },
        onNavigateToPage = { navigateToPageWithState(it) },
        onCloseSearch = { searchOpen = false },
        skinDialogSystem = skinDialogSystem,
        onDismissSkinDialog = { skinDialogSystem = null },
        showMultiplayerDialog = showMultiplayerDialog,
        onDismissMultiplayer = { showMultiplayerDialog = false },
        overlayDialogSystem = overlayDialogSystem,
        onDismissOverlayDialog = { overlayDialogSystem = null },
        magicStudioSystem = magicStudioSystem,
        onDismissMagicStudio = { magicStudioSystem = null },
        onOpenLayoutEditor = onOpenLayoutEditor,
        shaderTabSystem = shaderTabSystem,
        selectedControlSystem = selectedControlSystem,
        shaderPresets = shaderPresets,
        shaderPassRefresh = shaderPassRefresh,
        onBumpShaderPassRefresh = { shaderPassRefresh++ },
        biosTick = biosTick,
        onImportBios = onImportBios,
        foundUpdate = foundUpdate,
        onClearFoundUpdate = { foundUpdate = null },
        activeProgressVersion = activeProgressVersion,
        onSetActiveProgressVersion = { activeProgressVersion = it },
        sessionDownloadState = sessionDownloadState,
        sessionBackgrounded = sessionBackgrounded,
        updateInfoDialog = updateInfoDialog,
        onClearUpdateInfoDialog = { updateInfoDialog = null },
        runManualUpdateCheck = runManualUpdateCheck,
    )
}

private suspend fun androidx.compose.foundation.ScrollState.requestScrollToItem(offsetPx: Int) {
    scrollTo(offsetPx.coerceAtLeast(0))
}

private fun restoreFocusToPreference(focusRequester: FocusRequester): Boolean {
    return runCatching {
        focusRequester.requestFocus()
        true
    }.getOrDefault(false)
}
