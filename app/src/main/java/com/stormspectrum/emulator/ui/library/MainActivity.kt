package com.stormspectrum.emulator.ui.library

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.lifecycleScope
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.BoxArtRepository
import com.stormspectrum.emulator.data.DirectoryPickerContract
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.RomSaveFileManager
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.data.StormSpectrumStorage
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.RomFilter
import com.stormspectrum.emulator.model.RomModFilter
import com.stormspectrum.emulator.model.RomModTagExtractor
import com.stormspectrum.emulator.model.RomSortMode
import com.stormspectrum.emulator.model.RomViewMode
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.stormspectrum.emulator.data.RemovableStorageHelper
import com.stormspectrum.emulator.data.StorageVolumeDescriptor
import com.stormspectrum.emulator.sgw.SgwCatalogRepository
import com.stormspectrum.emulator.sgw.SgwDirectPlayManager
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import com.stormspectrum.emulator.ui.common.ProvideStormTvMode
import com.stormspectrum.emulator.ui.common.StormFolderPickerLogic
import com.stormspectrum.emulator.ui.common.StormTvInputDispatcher
import com.stormspectrum.emulator.ui.common.StormTvMode
import com.stormspectrum.emulator.ui.common.isSoftwareKeyboardVisible
import com.stormspectrum.emulator.ui.theme.StormBlockFocusCycle
import com.stormspectrum.emulator.ui.theme.cycleFocusBlock
import com.stormspectrum.emulator.ui.emulator.EmulatorActivity
import com.stormspectrum.emulator.ui.romdetails.RomDetailsActivity
import com.stormspectrum.emulator.ui.settings.SettingsActivity
import com.stormspectrum.emulator.ui.sgw.SgwStoreTab
import com.stormspectrum.emulator.ui.sgw.StormGamesWorldActivity
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import com.stormspectrum.emulator.update.DualMirrorUpdateBundle
import com.stormspectrum.emulator.update.StormUpdateInfoMode
import com.stormspectrum.emulator.update.StormUpdateMirrorClient
import com.stormspectrum.emulator.update.StormUpdateSession
import com.stormspectrum.emulator.update.UpdateCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {
    private val romsState = mutableStateOf<List<RomEntry>>(emptyList())
    private val romsWithSavesState = mutableStateOf<Set<String>>(emptySet())
    private val quickResumeHasSaveState = mutableStateOf(false)
    private val quickResumeTimestampState = mutableStateOf<Long?>(null)
    private val boxArtMap = mutableStateMapOf<String, String>()
    private val installedMetaByUriState = mutableStateOf<Map<String, SgwInstalledMeta>>(emptyMap())
    private val confirmedRaHashesState = mutableStateOf<Set<String>>(emptySet())
    private val filterState = mutableStateOf(RomFilter.ALL)
    private val modFilterState = mutableStateOf<RomModFilter>(RomModFilter.NONE)
    private val sortModeState = mutableStateOf(RomSortMode.TITLE)
    private val sortAscendingState = mutableStateOf(true)
    private val viewModeState = mutableStateOf(RomViewMode.LIST)
    private val searchQueryState = mutableStateOf("")
    private val isScanningState = mutableStateOf(false)
    private val showRaAccountDialogState = mutableStateOf(false)
    private val showMultiplayerDialogState = mutableStateOf(false)
    private val tvPickerModeState = mutableStateOf(MainTvPickerMode.NONE)

    private val latestUpdateState = mutableStateOf<DualMirrorUpdateBundle?>(null)
    private val showUpdateDialogState = mutableStateOf(false)
    private val activeProgressVersionState = mutableStateOf<String?>(null)
    private val updateInfoDialogState = mutableStateOf<Pair<StormUpdateInfoMode, String?>?>(null)

    private val pendingImportSaveConfirmState = mutableStateOf<Pair<RomEntry, Uri>?>(null)
    private var pendingCoverRom: RomEntry? = null
    private var pendingImportSaveTargetRom: RomEntry? = null
    private var activeFocusManager: FocusManager? = null
    private var homeBlockCycleRef: StormBlockFocusCycle? = null

    private var scanJob: Job? = null
    private var preloadJob: Job? = null
    private var raBadgeJob: Job? = null
    private var sgwUpdateCheckJob: Job? = null
    private val topToastMessageState = mutableStateOf<String?>(null)
    private val sgwStreamState = mutableStateOf<Triple<String, Long, Long>?>(null)
    private val sgwStreamStatusState = mutableStateOf("")
    private var topToastJob: Job? = null
    private var sgwStreamJob: Job? = null
    @Volatile private var sgwStreamCancelled = false
    private var lastKnownStoragePermGranted = false
    private val showStoragePermissionPromptState = mutableStateOf(false)
    private var pendingStorageMarkPrompted: (() -> Boolean)? = null

    private val tvInputDispatcher = StormTvInputDispatcher(
        focusManagerProvider = { activeFocusManager },
        imeVisibleProvider = { isSoftwareKeyboardVisible(window.decorView) },
        onBack = {
            when {
                tvPickerModeState.value != MainTvPickerMode.NONE -> {
                    tvPickerModeState.value = MainTvPickerMode.NONE
                    true
                }
                showUpdateDialogState.value -> {
                    showUpdateDialogState.value = false
                    true
                }
                updateInfoDialogState.value != null -> {
                    updateInfoDialogState.value = null
                    true
                }
                showMultiplayerDialogState.value -> {
                    showMultiplayerDialogState.value = false
                    true
                }
                showRaAccountDialogState.value -> {
                    showRaAccountDialogState.value = false
                    true
                }
                else -> false
            }
        },
        onMenu = {
            startActivity(Intent(this, SettingsActivity::class.java))
            true
        },
        onPrevTab = {
            val cycle = homeBlockCycleRef
            cycle != null && cycleFocusBlock(cycle, forward = false)
        },
        onNextTab = {
            val cycle = homeBlockCycleRef
            cycle != null && cycleFocusBlock(cycle, forward = true)
        },
    )

    private fun handleSelectedFolderUri(uri: Uri) {
        DirectoryPickerContract.takePersistableUriPermissionSafe(contentResolver, uri)
        SpectrumPrefs.addRomFolder(uri.toString())
        rescanLibrary(forceRescan = true)
    }

    private val folderPicker = registerForActivityResult(DirectoryPickerContract()) { uri ->
        if (uri != null) handleSelectedFolderUri(uri)
    }
    private val volumeTreePicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        res.data?.data?.takeIf { res.resultCode == RESULT_OK }?.let(::handleSelectedFolderUri)
    }

    private val singleFilePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importAndLaunchSingleFile(uri)
    }

    private val coverPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val rom = pendingCoverRom
        pendingCoverRom = null
        if (uri != null && rom != null) {
            lifecycleScope.launch {
                val saved = BoxArtRepository.saveCustomCover(this@MainActivity, rom, uri)
                if (saved != null) {
                    boxArtMap[rom.uriString] = saved.absolutePath
                    Toast.makeText(this@MainActivity, getString(R.string.custom_cover_saved), Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@MainActivity, getString(R.string.custom_cover_error), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private val saveImportPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val target = pendingImportSaveTargetRom
        pendingImportSaveTargetRom = null
        if (uri != null && target != null) {
            pendingImportSaveConfirmState.value = target to uri
        }
    }

    private fun launchFolderPicker(initialUri: Uri? = DirectoryPickerContract.defaultGamesInitialUri()) {
        if (StormTvMode.isTv(this)) {
            tvPickerModeState.value = MainTvPickerMode.ROM_FOLDER
        } else {
            StormFolderPickerLogic.safeLaunchSaf(folderPicker, initialUri) {
                tvPickerModeState.value = MainTvPickerMode.ROM_FOLDER
            }
        }
    }

    private fun launchSingleFilePicker() {
        if (StormTvMode.isTv(this)) {
            tvPickerModeState.value = MainTvPickerMode.SINGLE_ROM_FILE
        } else {
            StormFolderPickerLogic.safeLaunchSaf(singleFilePicker, arrayOf("*/*")) {
                tvPickerModeState.value = MainTvPickerMode.SINGLE_ROM_FILE
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        SpectrumPrefs.init(this)
        AppThemeManager.init(this)
        setTheme(AppThemeManager.themeState.value.getThemeResId())
        super.onCreate(savedInstanceState)
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyEdgeToEdgeTheme(this)
        window?.decorView?.post { AppThemeManager.applyImmersiveFullscreen(this) }

        filterState.value = RomFilter.ALL
        modFilterState.value = SpectrumPrefs.getModFilter()
        sortModeState.value = SpectrumPrefs.getRomSortMode()
        sortAscendingState.value = sortModeState.value == RomSortMode.TITLE || sortModeState.value == RomSortMode.PLATFORM
        viewModeState.value = SpectrumPrefs.getRomViewMode()

        // Cold-start asset extraction and metadata cache load off the main thread (SPEC-001, 002, 011, 012)
        lifecycleScope.launch {
            val (cachedRoms, cachedMeta) = withContext(Dispatchers.IO) {
                StormSpectrumStorage.ensureFolderStructure(this@MainActivity)
                SpectrumPrefs.warmUpBackgroundCaches(this@MainActivity)
                ShaderRepository.ensureExtracted(this@MainActivity)
                SpectrumPrefs.getCachedRoms() to SpectrumPrefs.getSgwInstalledMeta()
            }
            romsState.value = cachedRoms
            installedMetaByUriState.value = cachedMeta
            rescanLibrary(forceRescan = false)
        }

        handleIncomingViewIntent(intent)
        maybeCheckAppUpdateOnStart()

        setContent {
            ProvideStormTvMode {
                StormWatermelonTheme {
                    val fm = LocalFocusManager.current
                    SideEffect { activeFocusManager = fm }

                    val allRoms by romsState
                    val filter by filterState
                    val modFilter by modFilterState
                    val sortMode by sortModeState
                    val sortAscending by sortAscendingState
                    val viewMode by viewModeState
                    val query by searchQueryState
                    val scanning by isScanningState
                    val savesSet by romsWithSavesState
                    val raSet by confirmedRaHashesState
                    val installedMetaByUri by installedMetaByUriState
                    val sgwSnapshot by SgwCatalogRepository.snapshot.collectAsState()
                    val sessionDownloadState by StormUpdateSession.state.collectAsState()
                    val sessionBackgrounded by StormUpdateSession.isBackgrounded.collectAsState()
                    val coreCfg by SpectrumPrefs.coreConfigState

                    val cloudFavorites = SpectrumPrefs.sgwCloudFavoritesState.value
                    LaunchedEffect(coreCfg.sgwDirectPlayEnabled) {
                        if (coreCfg.sgwDirectPlayEnabled && sgwSnapshot.allMainGames.isEmpty()) {
                            SgwCatalogRepository.refreshCatalog(allRoms, forceRefresh = false)
                        }
                    }
                    val displayRoms = remember(allRoms, coreCfg.sgwDirectPlayEnabled, sgwSnapshot, installedMetaByUri, cloudFavorites) {
                        if (coreCfg.sgwDirectPlayEnabled) {
                            SgwDirectPlayManager.mergeCloudCatalogIntoLibrary(allRoms, sgwSnapshot, installedMetaByUri, cloudFavorites)
                        } else allRoms
                    }
                    val sgwUpdatesMap = remember(sgwSnapshot.updates) { sgwSnapshot.updates.associateBy { it.localRom.uriString } }
                    val (availableModOptions, totalModRomsCount) = remember(displayRoms) { RomModTagExtractor.collectAvailableModOptions(displayRoms) }
                    val continuePlayingRoms = remember(displayRoms) { displayRoms.filter { it.lastPlayedEpochMs > 0L }.sortedByDescending { it.lastPlayedEpochMs }.take(12) }
                    val useHeader = coreCfg.romDisplayNameMode == 1
                    val filteredRoms = remember(displayRoms, filter, modFilter, sortMode, sortAscending, query, savesSet, raSet, installedMetaByUri, useHeader) {
                        filterAndSortLibraryRoms(displayRoms, filter, modFilter, sortMode, sortAscending, query, savesSet, raSet, installedMetaByUri, useHeader)
                    }
                    val coverCacheGen = SpectrumPrefs.coverCacheGenState.value
                    LaunchedEffect(displayRoms, coreCfg.showLibretroCovers, coreCfg.showRaCovers, coverCacheGen) {
                        if (coverCacheGen > 0) boxArtMap.clear()
                        preloadCovers(displayRoms, coreCfg.showLibretroCovers, coreCfg.showRaCovers)
                    }

                    LaunchedEffect(allRoms, continuePlayingRoms) {
                        val snap = scanLibrarySavesAndQuickResume(this@MainActivity, allRoms, continuePlayingRoms)
                        romsWithSavesState.value = snap.savedUris
                        quickResumeHasSaveState.value = snap.quickResumeHasSave
                        quickResumeTimestampState.value = snap.quickResumeTimestampMs
                    }

                    LaunchedEffect(allRoms, coreCfg.showRaBadge, filter) {
                        if ((coreCfg.showRaBadge || filter == RomFilter.RETRO_ACHIEVEMENTS) && allRoms.isNotEmpty()) {
                            verifyRaBadges(allRoms)
                        }
                    }

                    LaunchedEffect(allRoms, coreCfg.autoCheckGameUpdates) {
                        if (coreCfg.autoCheckGameUpdates && allRoms.isNotEmpty()) {
                            SgwCatalogRepository.refreshCatalog(allRoms, forceRefresh = false)
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                    RomBrowserScreen(
                        roms = filteredRoms,
                        allRoms = displayRoms,
                        continuePlayingRoms = continuePlayingRoms,
                        quickResumeHasSave = quickResumeHasSaveState.value,
                        quickResumeSaveTimestampMs = quickResumeTimestampState.value,
                        boxArtMap = boxArtMap,
                        installedMetaByUri = installedMetaByUri,
                        confirmedRaHashes = raSet,
                        gameUpdatesMap = sgwUpdatesMap,
                        filter = filter,
                        modFilter = modFilter,
                        availableModOptions = availableModOptions,
                        totalModRomsCount = totalModRomsCount,
                        sortMode = sortMode,
                        sortAscending = sortAscending,
                        viewMode = viewMode,
                        searchQuery = query,
                        isScanning = scanning,
                        hasConfiguredFolders = SpectrumPrefs.getRomFolders().isNotEmpty(),
                        onSearchQueryChange = { searchQueryState.value = it },
                        onFilterChange = { f ->
                            filterState.value = f
                            SpectrumPrefs.setRomFilter(f)
                            if (f == RomFilter.ALL) {
                                modFilterState.value = RomModFilter.NONE
                                SpectrumPrefs.setModFilter(RomModFilter.NONE)
                            }
                        },
                        onModFilterChange = { sel ->
                            val next = if (modFilterState.value == sel) RomModFilter.NONE else sel
                            modFilterState.value = next
                            SpectrumPrefs.setModFilter(next)
                        },
                        onSortChange = { m ->
                            if (m == sortModeState.value) {
                                sortAscendingState.value = !sortAscendingState.value
                            } else {
                                sortModeState.value = m
                                sortAscendingState.value = (m == RomSortMode.TITLE || m == RomSortMode.PLATFORM)
                                SpectrumPrefs.setRomSortMode(m)
                            }
                        },
                        onToggleViewMode = {
                            val next = if (viewModeState.value == RomViewMode.GRID) RomViewMode.LIST else RomViewMode.GRID
                            viewModeState.value = next
                            SpectrumPrefs.setRomViewMode(next)
                        },
                        onOpenCatalog = { openUpdates -> openStormGamesWorld(openUpdates = openUpdates) },
                        onUpdateRomFromSgw = { cand ->
                            openStormGamesWorld(openUpdates = true, highlightRomUri = cand.localRom.uriString)
                        },
                        onAddFolder = { launchFolderPicker() },
                        onPickStorageVolume = { vol -> launchStorageVolumePicker(vol) },
                        onOpenMultiplayer = { showMultiplayerDialogState.value = true },
                        onOpenSingleFile = { launchSingleFilePicker() },
                        onRefresh = { rescanLibrary(forceRescan = true) },
                        onCheckUpdates = { runManualUpdateCheck() },
                        onOpenSettings = { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) },
                        onLaunchRom = { rom -> launchRomOrStream(rom) },
                        onOpenRomDetails = { rom -> startActivity(RomDetailsActivity.createIntent(this@MainActivity, rom)) },
                        onToggleFavorite = { rom ->
                            if (rom.isCloudSgw) SpectrumPrefs.toggleSgwCloudFavorite(rom.uriString)
                            else {
                                val updated = romsState.value.map { if (it.uriString == rom.uriString) it.copy(isFavorite = !it.isFavorite) else it }
                                romsState.value = updated
                                SpectrumPrefs.saveCachedRoms(updated)
                            }
                        },
                        onSendSaveFile = { rom -> RomSaveFileManager.shareSaveFile(this@MainActivity, rom) },
                        onImportSaveFile = { rom ->
                            pendingImportSaveTargetRom = rom
                            StormFolderPickerLogic.safeLaunchSaf(saveImportPicker, arrayOf("*/*")) {
                                Toast.makeText(this@MainActivity, getString(R.string.tv_picker_no_saf), Toast.LENGTH_SHORT).show()
                            }
                        },
                        onPickCustomCover = { rom ->
                            pendingCoverRom = rom
                            StormFolderPickerLogic.safeLaunchSaf(coverPicker, arrayOf("image/*")) {
                                Toast.makeText(this@MainActivity, getString(R.string.tv_picker_no_saf), Toast.LENGTH_SHORT).show()
                            }
                        },
                        onClearCustomCover = { rom ->
                            lifecycleScope.launch {
                                val removed = withContext(Dispatchers.IO) {
                                    BoxArtRepository.clearCustomCover(this@MainActivity, rom)
                                }
                                val fallback = withContext(Dispatchers.IO) {
                                    BoxArtRepository.getCachedBoxArtPath(
                                        this@MainActivity, rom,
                                        allowLibretro = coreCfg.showLibretroCovers,
                                        allowRa = coreCfg.showRaCovers,
                                    )
                                }
                                if (fallback != null) boxArtMap[rom.uriString] = fallback else boxArtMap.remove(rom.uriString)
                                if (removed) {
                                    Toast.makeText(this@MainActivity, getString(R.string.custom_cover_removed), Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        hasCustomCover = { rom -> BoxArtRepository.hasCustomCover(this@MainActivity, rom) },
                        onDeleteRom = { rom ->
                            MainActivityCloudAndDelete.deleteLocalRom(
                                this@MainActivity, lifecycleScope, rom, romsState, boxArtMap, installedMetaByUriState,
                                { msg -> topToastJob = MainActivityCloudAndDelete.showAutoDismissTopToast(lifecycleScope, topToastMessageState, topToastJob, msg) },
                                { rem -> lifecycleScope.launch { SgwCatalogRepository.recomputeUpdates(rem) } },
                            )
                        },
                        onRegisterBlockCycle = { homeBlockCycleRef = it },
                    )
                    TopCenterToastBanner(message = topToastMessageState.value, modifier = Modifier.align(Alignment.TopCenter))
                    }

                    MainLibraryOverlays(
                        activity = this@MainActivity,
                        coreCfg = coreCfg,
                        pendingImportSave = pendingImportSaveConfirmState.value,
                        onDismissImportSave = { pendingImportSaveConfirmState.value = null },
                        onConfirmImportSave = { targetRom, importUri ->
                            lifecycleScope.launch {
                                val res = RomSaveFileManager.validateAndImportSaveFile(this@MainActivity, targetRom, importUri)
                                val msgRes = when (res) {
                                    RomSaveFileManager.ImportResult.SUCCESS -> {
                                        romsWithSavesState.value = romsWithSavesState.value + targetRom.uriString
                                        R.string.rom_save_imported
                                    }
                                    RomSaveFileManager.ImportResult.INVALID_FILE -> R.string.rom_save_invalid
                                    RomSaveFileManager.ImportResult.FAILED -> R.string.rom_save_import_failed
                                }
                                Toast.makeText(this@MainActivity, getString(msgRes), Toast.LENGTH_SHORT).show()
                            }
                        },
                        showMultiplayerDialog = showMultiplayerDialogState.value,
                        onDismissMultiplayer = { showMultiplayerDialogState.value = false },
                        showRaAccountDialog = showRaAccountDialogState.value,
                        onDismissRaAccount = { showRaAccountDialogState.value = false },
                        latestUpdateBundle = latestUpdateState.value,
                        showUpdateDialog = showUpdateDialogState.value,
                        onDismissUpdateDialog = { showUpdateDialogState.value = false },
                        activeProgressVersion = activeProgressVersionState.value,
                        onActiveProgressVersionChange = { activeProgressVersionState.value = it },
                        sessionDownloadState = sessionDownloadState,
                        sessionBackgrounded = sessionBackgrounded,
                        updateInfoDialog = updateInfoDialogState.value,
                        onDismissUpdateInfo = { updateInfoDialogState.value = null },
                        onRetryUpdateCheck = { runManualUpdateCheck() },
                        tvPickerMode = tvPickerModeState.value,
                        onDismissTvPicker = { tvPickerModeState.value = MainTvPickerMode.NONE },
                        onTvSelectFolderUri = ::handleSelectedFolderUri,
                        onTvSelectSingleRomUri = ::importAndLaunchSingleFile,
                        onLaunchSystemFolderPicker = {
                            StormFolderPickerLogic.safeLaunchSaf(folderPicker, DirectoryPickerContract.defaultGamesInitialUri()) {
                                Toast.makeText(this@MainActivity, getString(R.string.tv_picker_no_saf), Toast.LENGTH_SHORT).show()
                            }
                        },
                        onLaunchSystemFilePicker = {
                            StormFolderPickerLogic.safeLaunchSaf(singleFilePicker, arrayOf("*/*")) {
                                Toast.makeText(this@MainActivity, getString(R.string.tv_picker_no_saf), Toast.LENGTH_SHORT).show()
                            }
                        },
                        sgwStreamState = sgwStreamState.value,
                        sgwStreamStatus = sgwStreamStatusState.value,
                        onCancelSgwStream = { sgwStreamCancelled = true; sgwStreamJob?.cancel(); sgwStreamJob = null; sgwStreamState.value = null },
                    )
                    if (showStoragePermissionPromptState.value) {
                        com.stormspectrum.emulator.ui.common.StoragePermissionPromptDialog(
                            onAllow = {
                                pendingStorageMarkPrompted?.invoke()
                                pendingStorageMarkPrompted = null
                                showStoragePermissionPromptState.value = false
                                launchStoragePermissionRequest()
                            },
                            onLater = {
                                pendingStorageMarkPrompted?.invoke()
                                pendingStorageMarkPrompted = null
                                showStoragePermissionPromptState.value = false
                            },
                        )
                    }
                }
            }
        }
        lastKnownStoragePermGranted = com.stormspectrum.emulator.data.StormUserStorage.hasStoragePermission(this)
        checkAndRequestStoragePermission()
    }

    override fun onResume() {
        super.onResume()
        val nowGranted = com.stormspectrum.emulator.data.StormUserStorage.hasStoragePermission(this)
        com.stormspectrum.emulator.data.StormUserStorage.ensureAndMigrateAsync(this, force = true)
        if (nowGranted && !lastKnownStoragePermGranted) {
            lastKnownStoragePermGranted = true
            rescanLibrary(forceRescan = true)
        } else {
            lastKnownStoragePermGranted = nowGranted
        }
        window?.decorView?.post { AppThemeManager.applyImmersiveFullscreen(this) }
        StormUpdateSession.retryPendingInstallIfPermitted(this)
        if (SpectrumPrefs.consumeRomFoldersDirty()) {
            rescanLibrary(forceRescan = true)
        } else if (!isScanningState.value) {
            lifecycleScope.launch {
                val (pruned, meta) = withContext(Dispatchers.IO) {
                    val p = if (isScanningState.value) SpectrumPrefs.getCachedRoms() else SpectrumPrefs.pruneMissingCachedRoms(this@MainActivity)
                    p to SpectrumPrefs.getSgwInstalledMeta()
                }
                if (!isScanningState.value) {
                    romsState.value = pruned
                    installedMetaByUriState.value = meta
                    SgwCatalogRepository.recomputeUpdates(pruned)
                }
            }
        }
    }

    private fun checkAndRequestStoragePermission() {
        if (com.stormspectrum.emulator.data.StormUserStorage.hasStoragePermission(this)) return
        val prefs = getSharedPreferences("storm_storage_prefs", MODE_PRIVATE)
        if (prefs.getBoolean("storage_all_files_prompted", false)) return
        window?.decorView?.post {
            if (isFinishing || isDestroyed) return@post
            if (com.stormspectrum.emulator.data.StormUserStorage.hasStoragePermission(this)) return@post
            if (prefs.getBoolean("storage_all_files_prompted", false)) return@post
            val markPrompted = {
                prefs.edit().putBoolean("storage_all_files_prompted", true).commit()
            }
            showStoragePermissionPromptDialog(markPrompted)
        }
    }

    private fun showStoragePermissionPromptDialog(markPrompted: () -> Boolean) {
        pendingStorageMarkPrompted = markPrompted
        showStoragePermissionPromptState.value = true
    }

    private fun launchStoragePermissionRequest() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = android.net.Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
            }
            try {
                startActivity(intent)
            } catch (_: Exception) {
                runCatching {
                    startActivity(
                        Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
                        }
                    )
                }
            }
        } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            androidx.core.app.ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    android.Manifest.permission.READ_EXTERNAL_STORAGE,
                    android.Manifest.permission.WRITE_EXTERNAL_STORAGE,
                ),
                4032,
            )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) AppThemeManager.applyImmersiveFullscreen(this)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isSoftwareKeyboardVisible(window.decorView)) return super.dispatchKeyEvent(event)
        return tvInputDispatcher.dispatchKeyEvent(event) { super.dispatchKeyEvent(it) }
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (isSoftwareKeyboardVisible(window.decorView)) return super.dispatchGenericMotionEvent(event)
        return tvInputDispatcher.dispatchGenericMotionEvent(event) { super.dispatchGenericMotionEvent(it) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingViewIntent(intent)
    }

    private fun handleIncomingViewIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val uri = intent.data ?: return
            importAndLaunchSingleFile(uri)
        }
    }

    private fun launchStorageVolumePicker(vol: StorageVolumeDescriptor) {
        if (StormTvMode.isTv(this)) { tvPickerModeState.value = MainTvPickerMode.ROM_FOLDER; return }
        val intent = RemovableStorageHelper.buildOpenDocumentTreeIntent(vol.rootTreeUri, vol.openTreeIntent)
        runCatching { volumeTreePicker.launch(intent) }.onFailure { launchFolderPicker(vol.rootTreeUri) }
    }

    private fun launchRomOrStream(rom: RomEntry) {
        if (!rom.isCloudSgw) { launchRom(rom); return }
        sgwStreamCancelled = false
        MainActivityCloudAndDelete.launchCloudSgwRom(this, lifecycleScope, rom, sgwStreamState, sgwStreamStatusState, { sgwStreamJob = it }, { sgwStreamCancelled }, { launchRom(it) })
    }

    private fun launchRom(rom: RomEntry) {
        SpectrumPrefs.setLastPlayedRomUri(rom.uriString)
        startActivity(EmulatorActivity.createIntent(this, rom))
    }

    private fun importAndLaunchSingleFile(uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            val name = RomRepository.resolveFileName(this@MainActivity, uri)
                .replace(Regex("[^A-Za-z0-9._ -]"), "_")
            val romsDir = StormSpectrumStorage.getRomsDir(this@MainActivity).apply { mkdirs() }
            val dst = File(romsDir, name)
            val ok = runCatching {
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dst).use { out -> input.copyTo(out) }
                } ?: return@runCatching false
                true
            }.getOrDefault(false)
            if (!ok) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, getString(R.string.toast_open_rom_fail), Toast.LENGTH_SHORT).show()
                }
                return@launch
            }
            val list = RomRepository.scanFolders(this@MainActivity, forceRescan = false)
            val targetUri = Uri.fromFile(dst).toString()
            val entry = list.firstOrNull { it.uriString == targetUri || it.fileName == dst.name }
            withContext(Dispatchers.Main) {
                romsState.value = list
                if (entry != null) launchRom(entry)
            }
        }
    }

    private fun rescanLibrary(forceRescan: Boolean) {
        scanJob?.cancel()
        scanJob = lifecycleScope.launch {
            val hasSources = withContext(Dispatchers.IO) {
                SpectrumPrefs.getRomFolders().isNotEmpty() ||
                    RomRepository.hasLocalFallbackRoms(this@MainActivity) ||
                    RomRepository.hasAutoPlatformRoms()
            }
            if (!hasSources) {
                withContext(Dispatchers.IO) {
                    SpectrumPrefs.saveCachedRoms(emptyList())
                    SpectrumPrefs.saveSgwInstalledMetaMap(emptyMap())
                }
                installedMetaByUriState.value = emptyMap()
                romsState.value = emptyList()
                SgwCatalogRepository.recomputeUpdates(emptyList())
                isScanningState.value = false
                return@launch
            }
            isScanningState.value = true
            val list = RomRepository.scanFolders(this@MainActivity, forceRescan = forceRescan)
            val meta = withContext(Dispatchers.IO) {
                if (list.isNotEmpty()) {
                    SpectrumPrefs.pruneMissingCachedRoms(this@MainActivity)
                }
                SpectrumPrefs.getSgwInstalledMeta()
            }
            installedMetaByUriState.value = meta
            romsState.value = list
            isScanningState.value = false
            checkSgwGameUpdates(list)
        }
    }

    private fun checkSgwGameUpdates(roms: List<RomEntry>) {
        if (!SpectrumPrefs.coreConfigState.value.autoCheckGameUpdates) return
        sgwUpdateCheckJob?.cancel()
        sgwUpdateCheckJob = lifecycleScope.launch {
            if (roms.isEmpty()) {
                SgwCatalogRepository.recomputeUpdates(emptyList())
            } else {
                SgwCatalogRepository.refreshCatalog(roms, forceRefresh = false)
            }
        }
    }

    private fun openStormGamesWorld(openUpdates: Boolean = false, highlightRomUri: String? = null) {
        val intent = Intent(this, StormGamesWorldActivity::class.java).apply {
            if (openUpdates) putExtra(StormGamesWorldActivity.EXTRA_INITIAL_TAB, SgwStoreTab.UPDATES.name)
            if (!highlightRomUri.isNullOrBlank()) putExtra(StormGamesWorldActivity.EXTRA_HIGHLIGHT_ROM_URI, highlightRomUri)
        }
        startActivity(intent)
    }

    private fun preloadCovers(roms: List<RomEntry>, useLibretro: Boolean, useRa: Boolean) {
        preloadJob?.cancel()
        if (roms.isEmpty()) return
        preloadJob = lifecycleScope.launch {
            preloadLibraryCovers(
                context = this@MainActivity,
                roms = roms,
                useLibretro = useLibretro,
                useRa = useRa,
                onBatchCached = { cached -> boxArtMap.putAll(cached) },
                onSingleFetched = { uri, path -> boxArtMap[uri] = path },
            )
        }
    }

    private fun verifyRaBadges(roms: List<RomEntry>) {
        raBadgeJob?.cancel()
        raBadgeJob = lifecycleScope.launch {
            verifyLibraryRaBadges(
                roms = roms,
                onInitialConfirmed = { confirmedRaHashesState.value = it },
                onUpdatedConfirmed = { confirmedRaHashesState.value = it },
            )
        }
    }

    private fun maybeCheckAppUpdateOnStart() {
        val cfg = SpectrumPrefs.coreConfigState.value
        if (!cfg.autoCheckUpdates) return
        lifecycleScope.launch {
            val res = StormUpdateMirrorClient.checkLatestUpdateDetailed(preferredSource = cfg.updateSourcePref)
            if (res is UpdateCheckResult.Available) {
                val ver = res.bundle.primary.version
                if (ver != SpectrumPrefs.getSkippedUpdateVersion()) {
                    latestUpdateState.value = res.bundle
                    showUpdateDialogState.value = true
                }
            }
        }
    }

    private fun runManualUpdateCheck() {
        val cfg = SpectrumPrefs.coreConfigState.value
        Toast.makeText(this, getString(R.string.update_checking), Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val res = StormUpdateMirrorClient.checkLatestUpdateDetailed(preferredSource = cfg.updateSourcePref)
            when (res) {
                is UpdateCheckResult.Available -> {
                    latestUpdateState.value = res.bundle
                    showUpdateDialogState.value = true
                }
                is UpdateCheckResult.UpToDate -> {
                    updateInfoDialogState.value = StormUpdateInfoMode.UP_TO_DATE to null
                }
                is UpdateCheckResult.Error -> {
                    updateInfoDialogState.value = StormUpdateInfoMode.ERROR to res.message
                }
            }
        }
    }
}
