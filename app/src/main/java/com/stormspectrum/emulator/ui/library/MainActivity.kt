package com.stormspectrum.emulator.ui.library

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.BoxArtRepository
import com.stormspectrum.emulator.data.RetroAchievementsClient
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
import com.stormspectrum.emulator.sgw.SgwCatalogRepository
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import com.stormspectrum.emulator.sgw.SgwVersionMatcher
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.emulator.EmulatorActivity
import com.stormspectrum.emulator.ui.ra.RetroAchievementsAccountDialog
import com.stormspectrum.emulator.ui.romdetails.RomDetailsActivity
import com.stormspectrum.emulator.ui.settings.SettingsActivity
import com.stormspectrum.emulator.ui.sgw.SgwStoreTab
import com.stormspectrum.emulator.ui.sgw.StormGamesWorldActivity
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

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

    private val latestUpdateState = mutableStateOf<DualMirrorUpdateBundle?>(null)
    private val showUpdateDialogState = mutableStateOf(false)
    private val activeProgressVersionState = mutableStateOf<String?>(null)
    private val updateInfoDialogState = mutableStateOf<Pair<StormUpdateInfoMode, String?>?>(null)

    private val pendingImportSaveConfirmState = mutableStateOf<Pair<RomEntry, Uri>?>(null)
    private var pendingCoverRom: RomEntry? = null
    private var pendingImportSaveTargetRom: RomEntry? = null

    private var scanJob: Job? = null
    private var preloadJob: Job? = null
    private var raBadgeJob: Job? = null
    private var sgwUpdateCheckJob: Job? = null

    private val folderPicker = registerForActivityResult(
        com.stormspectrum.emulator.data.DirectoryPickerContract()
    ) { uri ->
        if (uri != null) {
            com.stormspectrum.emulator.data.DirectoryPickerContract.takePersistableUriPermissionSafe(
                contentResolver,
                uri,
            )
            SpectrumPrefs.addRomFolder(uri.toString())
            rescanLibrary(forceRescan = true)
        }
    }

    private val singleFilePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importAndLaunchSingleFile(uri)
        }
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SpectrumPrefs.init(this)
        AppThemeManager.init(this)
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyEdgeToEdgeTheme(this)
        AppThemeManager.applyImmersiveFullscreen(this)

        filterState.value = SpectrumPrefs.getRomFilter()
        modFilterState.value = SpectrumPrefs.getModFilter()
        sortModeState.value = SpectrumPrefs.getRomSortMode()
        sortAscendingState.value = sortModeState.value == RomSortMode.TITLE || sortModeState.value == RomSortMode.PLATFORM
        viewModeState.value = SpectrumPrefs.getRomViewMode()

        lifecycleScope.launch(Dispatchers.IO) {
            StormSpectrumStorage.ensureFolderStructure(this@MainActivity)
            ShaderRepository.ensureExtracted(this@MainActivity)
        }

        handleIncomingViewIntent(intent)

        romsState.value = SpectrumPrefs.getCachedRoms()
        installedMetaByUriState.value = SpectrumPrefs.getSgwInstalledMeta()
        rescanLibrary(forceRescan = false)
        maybeCheckAppUpdateOnStart()

        setContent {
            StormWatermelonTheme {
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

                val sgwUpdatesMap = remember(sgwSnapshot.updates) {
                    sgwSnapshot.updates.associateBy { it.localRom.uriString }
                }

                val (availableModOptions, totalModRomsCount) = remember(allRoms) {
                    RomModTagExtractor.collectAvailableModOptions(allRoms)
                }

                val continuePlayingRoms = remember(allRoms) {
                    allRoms
                        .filter { it.lastPlayedEpochMs > 0L }
                        .sortedByDescending { it.lastPlayedEpochMs }
                        .take(12)
                }

                val useHeader = coreCfg.romDisplayNameMode == 1
                val filteredRoms = remember(
                    allRoms,
                    filter,
                    modFilter,
                    sortMode,
                    sortAscending,
                    query,
                    savesSet,
                    raSet,
                    installedMetaByUri,
                    useHeader,
                ) {
                    val q = query.trim().lowercase()
                    allRoms
                        .filter { rom ->
                            val matchesFilter = when (filter) {
                                RomFilter.ALL -> true
                                RomFilter.FAVORITES -> rom.isFavorite
                                RomFilter.RECENTLY_PLAYED -> rom.lastPlayedEpochMs > 0L
                                RomFilter.UNPLAYED -> rom.lastPlayedEpochMs == 0L && rom.totalPlaySeconds == 0L
                                RomFilter.HAS_SAVES -> rom.uriString in savesSet
                                RomFilter.ZX_SPECTRUM,
                                RomFilter.PENTAGON,
                                RomFilter.SCORPION,
                                RomFilter.ATM_TURBO,
                                RomFilter.ZX_SPECTRUM_NEXT,
                                RomFilter.ZX80,
                                RomFilter.ZX81,
                                RomFilter.SINCLAIR_QL,
                                RomFilter.SAM_COUPE,
                                RomFilter.JUPITER_ACE -> filter.matchesRom(rom)
                                RomFilter.RUS_TRANSLATIONS -> SgwVersionMatcher.hasTranslationMarker(rom.fileName) ||
                                    installedMetaByUri[rom.uriString]?.isRussian == true
                                RomFilter.RETRO_ACHIEVEMENTS -> rom.md5.lowercase() in raSet
                            }
                            val matchesMod = RomModTagExtractor.matchesModFilter(rom, modFilter)
                            val matchesQuery = q.isEmpty() ||
                                rom.displayTitle.lowercase().contains(q) ||
                                rom.internalTitle.lowercase().contains(q) ||
                                rom.fileName.lowercase().contains(q) ||
                                rom.spectrumSystem.fullName.lowercase().contains(q)
                            matchesFilter && matchesMod && matchesQuery
                        }
                        .let { list ->
                            val sorted = when (sortMode) {
                                RomSortMode.TITLE -> list.sortedBy { it.formattedTitle(useHeader).lowercase() }
                                RomSortMode.RECENT -> list.sortedBy { it.lastPlayedEpochMs }
                                RomSortMode.PLATFORM -> list.sortedWith(
                                    compareBy({ it.systemId }, { it.formattedTitle(useHeader).lowercase() }),
                                )
                                RomSortMode.PLAY_TIME -> list.sortedBy { it.totalPlaySeconds }
                            }
                            if (sortAscending) sorted else sorted.asReversed()
                        }
                }

                val coverCacheGen = SpectrumPrefs.coverCacheGenState.value
                LaunchedEffect(allRoms, coreCfg.showLibretroCovers, coreCfg.showRaCovers, coverCacheGen) {
                    if (coverCacheGen > 0) boxArtMap.clear()
                    preloadCovers(allRoms, coreCfg.showLibretroCovers, coreCfg.showRaCovers)
                }

                LaunchedEffect(allRoms, continuePlayingRoms) {
                    val (savedUris, qrHasSave, qrTimestamp) = withContext(Dispatchers.IO) {
                        val set = allRoms.filter { rom ->
                            RomRepository.getSramFile(this@MainActivity, rom).exists() ||
                                (0..10).any { slot -> RomRepository.getStateFile(this@MainActivity, rom, slot).exists() }
                        }.mapTo(HashSet()) { it.uriString }

                        val topRom = continuePlayingRoms.firstOrNull()
                        var hasQuickSave = false
                        var quickTs: Long? = null
                        if (topRom != null) {
                            val activeSlot = SpectrumPrefs.getActiveQuickSlot()
                            val candidateFiles = listOf(
                                RomRepository.getStateFile(this@MainActivity, topRom, 0),
                                RomRepository.getStateFile(this@MainActivity, topRom, activeSlot),
                            ).filter { it.isFile && it.length() > 0L }
                            val newest = candidateFiles.maxByOrNull { it.lastModified() }
                            if (newest != null) {
                                hasQuickSave = true
                                quickTs = newest.lastModified()
                            } else {
                                val sram = RomRepository.getSramFile(this@MainActivity, topRom)
                                if (sram.isFile && sram.length() > 0L) {
                                    hasQuickSave = true
                                    quickTs = sram.lastModified()
                                }
                            }
                        }
                        Triple(set, hasQuickSave, quickTs)
                    }
                    romsWithSavesState.value = savedUris
                    quickResumeHasSaveState.value = qrHasSave
                    quickResumeTimestampState.value = qrTimestamp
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

                RomBrowserScreen(
                    roms = filteredRoms,
                    allRoms = allRoms,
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
                    onOpenCatalog = { openUpdates ->
                        openStormGamesWorld(openUpdates = openUpdates)
                    },
                    onUpdateRomFromSgw = { cand ->
                        openStormGamesWorld(
                            openUpdates = true,
                            highlightRomUri = cand.localRom.uriString,
                        )
                    },
                    onAddFolder = {
                        folderPicker.launch(
                            com.stormspectrum.emulator.data.DirectoryPickerContract.defaultGamesInitialUri(),
                        )
                    },
                    onPickStorageVolume = { vol -> folderPicker.launch(vol.rootTreeUri) },
                    onOpenMultiplayer = { showMultiplayerDialogState.value = true },
                    onOpenSingleFile = { singleFilePicker.launch(arrayOf("*/*")) },
                    onRefresh = { rescanLibrary(forceRescan = true) },
                    onCheckUpdates = { runManualUpdateCheck() },
                    onOpenSettings = { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) },
                    onLaunchRom = { rom -> launchRom(rom) },
                    onOpenRomDetails = { rom ->
                        startActivity(RomDetailsActivity.createIntent(this@MainActivity, rom))
                    },
                    onToggleFavorite = { rom ->
                        val updated = romsState.value.map {
                            if (it.uriString == rom.uriString) it.copy(isFavorite = !it.isFavorite) else it
                        }
                        romsState.value = updated
                        SpectrumPrefs.saveCachedRoms(updated)
                    },
                    onSendSaveFile = { rom ->
                        RomSaveFileManager.shareSaveFile(this@MainActivity, rom)
                    },
                    onImportSaveFile = { rom ->
                        pendingImportSaveTargetRom = rom
                        saveImportPicker.launch(arrayOf("*/*"))
                    },
                    onPickCustomCover = { rom ->
                        pendingCoverRom = rom
                        coverPicker.launch(arrayOf("image/*"))
                    },
                    onClearCustomCover = { rom ->
                        lifecycleScope.launch {
                            val removed = withContext(Dispatchers.IO) {
                                BoxArtRepository.clearCustomCover(this@MainActivity, rom)
                            }
                            val fallback = withContext(Dispatchers.IO) {
                                BoxArtRepository.getCachedBoxArtPath(
                                    this@MainActivity,
                                    rom,
                                    allowLibretro = coreCfg.showLibretroCovers,
                                    allowRa = coreCfg.showRaCovers,
                                )
                            }
                            if (fallback != null) {
                                boxArtMap[rom.uriString] = fallback
                            } else {
                                boxArtMap.remove(rom.uriString)
                            }
                            if (removed) {
                                Toast.makeText(this@MainActivity, getString(R.string.custom_cover_removed), Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    hasCustomCover = { rom -> BoxArtRepository.hasCustomCover(this@MainActivity, rom) },
                )

                pendingImportSaveConfirmState.value?.let { (targetRom, importUri) ->
                    val colors = watermelon
                    val title = targetRom.formattedTitle(coreCfg.romDisplayNameMode == 1)
                    StormDsDialogScaffold(
                        onDismiss = { pendingImportSaveConfirmState.value = null },
                        title = stringResource(R.string.rom_save_file_import_title),
                        subtitle = title,
                        icon = Icons.Filled.Save,
                        maxWidth = 520.dp,
                        maxHeightFraction = 0.85f,
                        showBottomBackButton = true,
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = stringResource(R.string.rom_save_file_import_message, title),
                                color = colors.text2,
                                fontFamily = Manrope,
                                fontSize = 13.sp,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface2)
                                        .clickable { pendingImportSaveConfirmState.value = null }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(stringResource(R.string.cancel), color = colors.text2, fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.red)
                                        .clickable {
                                            pendingImportSaveConfirmState.value = null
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
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(stringResource(R.string.ok), color = Color.White, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                if (showMultiplayerDialogState.value) {
                    com.stormspectrum.emulator.ui.emulator.MultiplayerHubOverlay(
                        onDismiss = { showMultiplayerDialogState.value = false },
                    )
                }

                if (showRaAccountDialogState.value) {
                    RetroAchievementsAccountDialog(
                        onDismiss = { showRaAccountDialogState.value = false },
                    )
                }

                val bundle = latestUpdateState.value
                val showProgModal = activeProgressVersionState.value != null &&
                    !sessionBackgrounded &&
                    sessionDownloadState !is UpdateDownloadState.Idle

                if (showProgModal) {
                    StormUpdateProgressDialog(
                        version = activeProgressVersionState.value ?: bundle?.primary?.version.orEmpty(),
                        downloadState = sessionDownloadState,
                        onMoveToBackground = { StormUpdateSession.moveToBackground() },
                        onCancelDownload = {
                            StormUpdateSession.cancelDownload()
                            activeProgressVersionState.value = null
                        },
                        onInstallApk = { apk ->
                            StormUpdateMirrorClient.installApkWithPermissionCheck(this@MainActivity, apk)
                        },
                    )
                } else if (showUpdateDialogState.value && bundle != null) {
                    val primaryRel = bundle.primary
                    if (primaryRel != null) {
                        StormUpdateDialog(
                            release = primaryRel,
                            stormRelease = bundle.stormRelease,
                            githubRelease = bundle.githubRelease,
                            preferredSource = coreCfg.updateSourcePref,
                            downloadState = sessionDownloadState,
                            onStartDownload = { sel ->
                                activeProgressVersionState.value = sel.version
                                showUpdateDialogState.value = false
                                StormUpdateSession.startDownload(this@MainActivity, bundle, sel)
                            },
                            onInstallApk = { apk ->
                                StormUpdateMirrorClient.installApkWithPermissionCheck(this@MainActivity, apk)
                            },
                            onSkipVersion = {
                                SpectrumPrefs.setSkippedUpdateVersion(primaryRel.version)
                                showUpdateDialogState.value = false
                            },
                            onDismiss = { showUpdateDialogState.value = false },
                        )
                    }
                }

                updateInfoDialogState.value?.let { (mode, msg) ->
                    StormUpdateInfoDialog(
                        mode = mode,
                        message = msg,
                        onRetry = if (mode == StormUpdateInfoMode.ERROR) {
                            {
                                updateInfoDialogState.value = null
                                runManualUpdateCheck()
                            }
                        } else {
                            null
                        },
                        onDismiss = { updateInfoDialogState.value = null },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppThemeManager.applyImmersiveFullscreen(this)
        StormUpdateSession.retryPendingInstallIfPermitted(this)
        installedMetaByUriState.value = SpectrumPrefs.getSgwInstalledMeta()
        if (SpectrumPrefs.consumeRomFoldersDirty()) {
            rescanLibrary(forceRescan = true)
        } else {
            val currentRoms = SpectrumPrefs.getCachedRoms()
            romsState.value = currentRoms
            lifecycleScope.launch {
                val pruned = withContext(Dispatchers.IO) {
                    SpectrumPrefs.pruneMissingCachedRoms(this@MainActivity)
                }
                romsState.value = pruned
                installedMetaByUriState.value = SpectrumPrefs.getSgwInstalledMeta()
                SgwCatalogRepository.recomputeUpdates(pruned)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            AppThemeManager.applyImmersiveFullscreen(this)
        }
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
                if (entry != null) {
                    launchRom(entry)
                }
            }
        }
    }

    private fun rescanLibrary(forceRescan: Boolean) {
        if (SpectrumPrefs.getRomFolders().isEmpty() &&
            !RomRepository.hasLocalFallbackRoms(this) &&
            !RomRepository.hasAutoPlatformRoms()
        ) {
            SpectrumPrefs.saveCachedRoms(emptyList())
            SpectrumPrefs.saveSgwInstalledMetaMap(emptyMap())
            installedMetaByUriState.value = emptyMap()
            romsState.value = emptyList()
            lifecycleScope.launch { SgwCatalogRepository.recomputeUpdates(emptyList()) }
            isScanningState.value = false
            return
        }
        scanJob?.cancel()
        scanJob = lifecycleScope.launch {
            isScanningState.value = true
            val list = RomRepository.scanFolders(this@MainActivity, forceRescan = forceRescan)
            withContext(Dispatchers.IO) {
                SpectrumPrefs.pruneMissingCachedRoms(this@MainActivity)
            }
            installedMetaByUriState.value = SpectrumPrefs.getSgwInstalledMeta()
            romsState.value = list
            isScanningState.value = false
            checkSgwGameUpdates(list)
        }
    }

    private fun checkSgwGameUpdates(roms: List<RomEntry>) {
        if (!SpectrumPrefs.coreConfigState.value.autoCheckGameUpdates) {
            return
        }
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
            if (openUpdates) {
                putExtra(StormGamesWorldActivity.EXTRA_INITIAL_TAB, SgwStoreTab.UPDATES.name)
            }
            if (!highlightRomUri.isNullOrBlank()) {
                putExtra(StormGamesWorldActivity.EXTRA_HIGHLIGHT_ROM_URI, highlightRomUri)
            }
        }
        startActivity(intent)
    }

    private fun preloadCovers(roms: List<RomEntry>, useLibretro: Boolean, useRa: Boolean) {
        preloadJob?.cancel()
        if (roms.isEmpty()) return
        preloadJob = lifecycleScope.launch {
            // Instant pass for already-cached local covers
            val cached = withContext(Dispatchers.IO) {
                buildMap {
                    for (rom in roms) {
                        val path = BoxArtRepository.getCachedBoxArtPath(
                            this@MainActivity,
                            rom,
                            allowLibretro = useLibretro,
                            allowRa = useRa,
                        )
                        if (path != null) put(rom.uriString, path)
                    }
                }
            }
            if (cached.isNotEmpty()) {
                boxArtMap.putAll(cached)
            }
            if (!useLibretro && !useRa) return@launch

            val missing = roms.filter { !cached.containsKey(it.uriString) }
            if (missing.isEmpty()) return@launch

            val sem = Semaphore(4)
            coroutineScope {
                for (rom in missing) {
                    launch(Dispatchers.IO) {
                        sem.withPermit {
                            val fetched = BoxArtRepository.fetchOrGetBoxArt(
                                context = this@MainActivity,
                                rom = rom,
                                useLibretro = useLibretro,
                                useRa = useRa,
                                forceRefresh = false,
                            )
                            if (fetched != null) {
                                withContext(Dispatchers.Main) {
                                    boxArtMap[rom.uriString] = fetched
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun verifyRaBadges(roms: List<RomEntry>) {
        raBadgeJob?.cancel()
        raBadgeJob = lifecycleScope.launch {
            val (initialConfirmed, toCheck) = withContext(Dispatchers.IO) {
                val cached = SpectrumPrefs.getCachedRaGameIds()
                val confirmed = HashSet<String>()
                for ((hash, id) in cached) {
                    if (id > 0) confirmed.add(hash)
                }
                val missing = roms.map { it.md5.trim().lowercase() }
                    .filter { it.length == 32 && !cached.containsKey(it) }
                    .distinct()
                confirmed.toSet() to missing
            }
            confirmedRaHashesState.value = initialConfirmed
            if (toCheck.isEmpty()) return@launch

            val sem = Semaphore(4)
            val newlyConfirmed = ConcurrentHashMap.newKeySet<String>()
            coroutineScope {
                toCheck.forEach { hash ->
                    launch(Dispatchers.IO) {
                        sem.withPermit {
                            if (RetroAchievementsClient.verifyRomHasAchievements(hash)) {
                                newlyConfirmed.add(hash)
                            }
                        }
                    }
                }
            }
            if (newlyConfirmed.isNotEmpty()) {
                confirmedRaHashesState.value = initialConfirmed + newlyConfirmed
            }
        }
    }

    private fun maybeCheckAppUpdateOnStart() {
        val cfg = SpectrumPrefs.coreConfigState.value
        if (!cfg.autoCheckUpdates) return
        lifecycleScope.launch {
            val res = StormUpdateMirrorClient.checkLatestUpdateDetailed(
                preferredSource = cfg.updateSourcePref,
                updateChannel = cfg.updateChannel,
            )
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
            val res = StormUpdateMirrorClient.checkLatestUpdateDetailed(
                preferredSource = cfg.updateSourcePref,
                updateChannel = cfg.updateChannel,
            )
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
