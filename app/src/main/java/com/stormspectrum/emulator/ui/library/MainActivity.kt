package com.stormspectrum.emulator.ui.library

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.stormspectrum.emulator.model.RomSortMode
import com.stormspectrum.emulator.model.RomViewMode
import com.stormspectrum.emulator.sgw.SgwCatalogRepository
import com.stormspectrum.emulator.sgw.SgwVersionMatcher
import com.stormspectrum.emulator.ui.emulator.EmulatorActivity
import com.stormspectrum.emulator.ui.ra.RetroAchievementsAccountDialog
import com.stormspectrum.emulator.ui.romdetails.RomDetailsActivity
import com.stormspectrum.emulator.ui.settings.SettingsActivity
import com.stormspectrum.emulator.ui.sgw.SgwStoreTab
import com.stormspectrum.emulator.ui.sgw.StormGamesWorldActivity
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import com.stormspectrum.emulator.update.DualMirrorUpdateBundle
import com.stormspectrum.emulator.update.StormUpdateDialog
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

class MainActivity : AppCompatActivity() {
    private val romsState = mutableStateOf<List<RomEntry>>(emptyList())
    private val romsWithSavesState = mutableStateOf<Set<String>>(emptySet())
    private val boxArtMap = mutableStateMapOf<String, String>()
    private val confirmedRaHashesState = mutableStateOf<Set<String>>(emptySet())
    private val filterState = mutableStateOf(RomFilter.ALL)
    private val sortModeState = mutableStateOf(RomSortMode.TITLE)
    private val viewModeState = mutableStateOf(RomViewMode.GRID)
    private val searchQueryState = mutableStateOf("")
    private val scanningState = mutableStateOf(false)
    private val showRaAccountDialogState = mutableStateOf(false)

    private val pendingUpdateBundleState = mutableStateOf<DualMirrorUpdateBundle?>(null)
    private val showUpdateProgressState = mutableStateOf(false)

    private var scanJob: Job? = null

    private val folderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            SpectrumPrefs.addRomFolder(uri.toString())
            rescanLibrary(force = true)
        }
    }

    private val singleFilePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importAndLaunchSingleFile(uri)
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
        sortModeState.value = SpectrumPrefs.getRomSortMode()
        viewModeState.value = SpectrumPrefs.getRomViewMode()

        lifecycleScope.launch(Dispatchers.IO) {
            StormSpectrumStorage.ensureFolderStructure(this@MainActivity)
            ShaderRepository.ensureExtracted(this@MainActivity)
        }

        handleIncomingViewIntent(intent)

        romsState.value = SpectrumPrefs.getCachedRoms()
        rescanLibrary(force = false)
        maybeCheckAppUpdateOnStart()

        setContent {
            StormWatermelonTheme {
                val allRoms by romsState
                val filter by filterState
                val sortMode by sortModeState
                val viewMode by viewModeState
                val query by searchQueryState
                val scanning by scanningState
                val savesSet by romsWithSavesState
                val raSet by confirmedRaHashesState
                val sgwSnapshot by SgwCatalogRepository.snapshot.collectAsState()
                val dlState by StormUpdateSession.state.collectAsState()
                val cfg by SpectrumPrefs.coreConfigState

                val updateCandidatesByUri = remember(sgwSnapshot.updates) {
                    sgwSnapshot.updates.associateBy { it.localRom.uriString }
                }

                val filteredRoms = remember(allRoms, filter, sortMode, query, savesSet, raSet) {
                    applyFilterAndSort(allRoms, filter, sortMode, query, savesSet, raSet)
                }

                val lastPlayed = remember(allRoms) {
                    allRoms.filter { it.lastPlayedEpochMs > 0L }.maxByOrNull { it.lastPlayedEpochMs }
                }

                LaunchedEffect(allRoms) {
                    if (cfg.autoCheckGameUpdates && allRoms.isNotEmpty()) {
                        SgwCatalogRepository.refreshCatalog(allRoms, forceRefresh = false)
                    }
                }

                RomBrowserScreen(
                    roms = filteredRoms,
                    allRomCount = allRoms.size,
                    boxArtMap = boxArtMap,
                    romsWithSaves = savesSet,
                    confirmedRaHashes = raSet,
                    updateCandidatesByUri = updateCandidatesByUri,
                    filter = filter,
                    sortMode = sortMode,
                    viewMode = viewMode,
                    searchQuery = query,
                    scanning = scanning,
                    raConnected = RetroAchievementsClient.isLoggedIn(),
                    lastPlayedRom = lastPlayed,
                    onFilterSelected = { next ->
                        filterState.value = next
                        SpectrumPrefs.setRomFilter(next)
                    },
                    onSortCycle = {
                        val allModes = RomSortMode.entries
                        val next = allModes[(sortMode.ordinal + 1) % allModes.size]
                        sortModeState.value = next
                        SpectrumPrefs.setRomSortMode(next)
                    },
                    onViewModeToggle = {
                        val next = if (viewMode == RomViewMode.GRID) RomViewMode.LIST else RomViewMode.GRID
                        viewModeState.value = next
                        SpectrumPrefs.setRomViewMode(next)
                    },
                    onSearchQueryChange = { searchQueryState.value = it },
                    onPlayRom = { rom ->
                        startActivity(EmulatorActivity.createIntent(this, rom))
                    },
                    onOpenRomDetails = { rom ->
                        startActivity(RomDetailsActivity.createIntent(this, rom))
                    },
                    onOpenSgwStore = { tab ->
                        startActivity(
                            Intent(this, StormGamesWorldActivity::class.java).apply {
                                putExtra(StormGamesWorldActivity.EXTRA_INITIAL_TAB, tab.name)
                            },
                        )
                    },
                    onImportFile = { singleFilePicker.launch(arrayOf("*/*")) },
                    onAddFolder = { folderPicker.launch(null) },
                    onRescan = { rescanLibrary(force = true) },
                    onOpenRaDialog = { showRaAccountDialogState.value = true },
                    onOpenSettings = {
                        startActivity(Intent(this, SettingsActivity::class.java))
                    },
                )

                if (showRaAccountDialogState.value) {
                    RetroAchievementsAccountDialog(onDismiss = { showRaAccountDialogState.value = false })
                }

                val bundle = pendingUpdateBundleState.value
                if (bundle != null) {
                    val primaryRel = bundle.stormRelease ?: bundle.githubRelease
                    if (primaryRel != null) {
                        StormUpdateDialog(
                            release = primaryRel,
                            stormRelease = bundle.stormRelease,
                            githubRelease = bundle.githubRelease,
                            preferredSource = cfg.updateSourcePref,
                            downloadState = dlState,
                            onStartDownload = { sel ->
                                StormUpdateSession.startDownload(this@MainActivity, bundle, sel)
                                pendingUpdateBundleState.value = null
                                showUpdateProgressState.value = true
                            },
                            onInstallApk = { apk ->
                                StormUpdateMirrorClient.installApkWithPermissionCheck(this@MainActivity, apk)
                            },
                            onSkipVersion = {
                                SpectrumPrefs.setSkippedUpdateVersion(primaryRel.version)
                                pendingUpdateBundleState.value = null
                            },
                            onDismiss = { pendingUpdateBundleState.value = null },
                        )
                    }
                }

                if (showUpdateProgressState.value && dlState !is UpdateDownloadState.Idle) {
                    StormUpdateProgressDialog(
                        version = bundle?.primary?.version ?: "",
                        downloadState = dlState,
                        onMoveToBackground = {
                            StormUpdateSession.moveToBackground()
                            showUpdateProgressState.value = false
                        },
                        onCancelDownload = {
                            StormUpdateSession.cancelDownload()
                            showUpdateProgressState.value = false
                        },
                        onInstallApk = { apk -> StormUpdateMirrorClient.installApkWithPermissionCheck(this@MainActivity, apk) },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppThemeManager.applyImmersiveFullscreen(this)
        StormUpdateSession.retryPendingInstallIfPermitted(this)
        if (SpectrumPrefs.consumeRomFoldersDirty()) {
            rescanLibrary(force = true)
        } else {
            romsState.value = SpectrumPrefs.getCachedRoms()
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
                    startActivity(EmulatorActivity.createIntent(this@MainActivity, entry))
                }
            }
        }
    }

    private fun rescanLibrary(force: Boolean) {
        scanJob?.cancel()
        scanJob = lifecycleScope.launch {
            scanningState.value = true
            val list = RomRepository.scanFolders(this@MainActivity, forceRescan = force)
            romsState.value = list
            scanningState.value = false

            val saves = withContext(Dispatchers.IO) {
                list.filter { RomSaveFileManager.hasSaveFile(this@MainActivity, it) }
                    .map { it.uriString }
                    .toSet()
            }
            romsWithSavesState.value = saves

            val raCached = SpectrumPrefs.getCachedRaGameIds()
            confirmedRaHashesState.value = raCached.filterValues { it > 0 }.keys.map { it.lowercase() }.toSet()

            // Background boxart pre-resolution (throttled)
            withContext(Dispatchers.IO) {
                val sem = Semaphore(3)
                coroutineScope {
                    list.forEach { rom ->
                        launch {
                            sem.withPermit {
                                val file = BoxArtRepository.resolveCoverFile(this@MainActivity, rom)
                                if (file != null) {
                                    withContext(Dispatchers.Main) {
                                        boxArtMap[rom.uriString] = file.absolutePath
                                    }
                                }
                            }
                        }
                    }
                }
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
                val latestVer = res.bundle.primary.version
                if (SpectrumPrefs.getSkippedUpdateVersion() != latestVer) {
                    pendingUpdateBundleState.value = res.bundle
                }
            }
        }
    }

    private fun applyFilterAndSort(
        allRoms: List<RomEntry>,
        filter: RomFilter,
        sortMode: RomSortMode,
        query: String,
        savesSet: Set<String>,
        raSet: Set<String>,
    ): List<RomEntry> {
        val q = query.trim().lowercase()
        val cfg = SpectrumPrefs.coreConfigState.value
        val useInternal = cfg.romDisplayNameMode == 1
        val filtered = allRoms.filter { rom ->
            if (q.isNotEmpty()) {
                val matchTitle = rom.formattedTitle(useInternal).lowercase().contains(q)
                val matchFile = rom.fileName.lowercase().contains(q)
                if (!matchTitle && !matchFile) return@filter false
            }
            when (filter) {
                RomFilter.ALL -> true
                RomFilter.FAVORITES -> rom.isFavorite
                RomFilter.RECENTLY_PLAYED -> rom.lastPlayedEpochMs > 0L
                RomFilter.UNPLAYED -> rom.lastPlayedEpochMs == 0L
                RomFilter.HAS_SAVES -> rom.uriString in savesSet
                RomFilter.RUS_TRANSLATIONS -> SgwVersionMatcher.hasTranslationMarker(rom.fileName) || rom.region.equals("Russia", ignoreCase = true)
                RomFilter.RETRO_ACHIEVEMENTS -> rom.md5.lowercase() in raSet
                else -> filter.sysId == null || rom.systemId == filter.sysId
            }
        }
        return when (sortMode) {
            RomSortMode.TITLE -> filtered.sortedBy { it.formattedTitle(useInternal).lowercase() }
            RomSortMode.RECENT -> filtered.sortedByDescending { it.lastPlayedEpochMs }
            RomSortMode.PLATFORM -> filtered.sortedWith(compareBy({ it.systemId }, { it.formattedTitle(useInternal).lowercase() }))
            RomSortMode.PLAY_TIME -> filtered.sortedByDescending { it.totalPlaySeconds }
        }
    }
}
