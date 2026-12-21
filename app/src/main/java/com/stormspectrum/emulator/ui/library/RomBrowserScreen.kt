@file:OptIn(ExperimentalMaterialApi::class, ExperimentalFoundationApi::class)

package com.stormspectrum.emulator.ui.library

import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.foundation.ExperimentalFoundationApi

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.RomFilter
import com.stormspectrum.emulator.model.RomModFilter
import com.stormspectrum.emulator.model.RomModFilterOption
import com.stormspectrum.emulator.model.RomSortMode
import com.stormspectrum.emulator.model.RomViewMode
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import com.stormspectrum.emulator.sgw.SgwUpdateCandidate
import com.stormspectrum.emulator.ui.common.StormRequestInitialFocus
import com.stormspectrum.emulator.ui.common.stormAllSystemBarsPadding
import com.stormspectrum.emulator.ui.romdetails.FullScreenCoverDialog
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.StormBlockFocusCycle
import com.stormspectrum.emulator.ui.theme.StormTvCalibrationBackgroundLayer
import com.stormspectrum.emulator.ui.theme.TvCalibrationMode
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.rememberStormBlockFocusCycle
import com.stormspectrum.emulator.ui.theme.stormBlockFocusCycle
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.launch


@Composable
fun RomBrowserScreen(
    roms: List<RomEntry>,
    allRoms: List<RomEntry> = roms,
    continuePlayingRoms: List<RomEntry> = emptyList(),
    quickResumeHasSave: Boolean = false,
    quickResumeSaveTimestampMs: Long? = null,
    boxArtMap: Map<String, String>,
    installedMetaByUri: Map<String, SgwInstalledMeta> = emptyMap(),
    confirmedRaHashes: Set<String> = emptySet(),
    gameUpdatesMap: Map<String, SgwUpdateCandidate> = emptyMap(),
    filter: RomFilter,
    modFilter: RomModFilter = RomModFilter.NONE,
    availableModOptions: List<RomModFilterOption> = emptyList(),
    totalModRomsCount: Int = 0,
    sortMode: RomSortMode,
    sortAscending: Boolean = true,
    viewMode: RomViewMode,
    searchQuery: String,
    isScanning: Boolean,
    hasConfiguredFolders: Boolean = false,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (RomFilter) -> Unit,
    onModFilterChange: (RomModFilter) -> Unit = {},
    onSortChange: (RomSortMode) -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenCatalog: (openUpdates: Boolean) -> Unit = {},
    onUpdateRomFromSgw: (SgwUpdateCandidate) -> Unit = {},
    onAddFolder: () -> Unit,
    onPickStorageVolume: (com.stormspectrum.emulator.data.StorageVolumeDescriptor) -> Unit = { _ -> onAddFolder() },
    onOpenSingleFile: () -> Unit,
    onRefresh: () -> Unit,
    onCheckUpdates: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenMultiplayer: () -> Unit = {},
    onLaunchRom: (RomEntry) -> Unit,
    onOpenRomDetails: (RomEntry) -> Unit = {},
    onToggleFavorite: (RomEntry) -> Unit,
    onSendSaveFile: (RomEntry) -> Unit = {},
    onImportSaveFile: (RomEntry) -> Unit = {},
    onPickCustomCover: (RomEntry) -> Unit,
    onClearCustomCover: (RomEntry) -> Unit = {},
    hasCustomCover: (RomEntry) -> Boolean = { false },
    onReportProblem: (() -> Unit)? = null,
    onDeleteRom: (RomEntry) -> Unit = {},
    onRegisterBlockCycle: (StormBlockFocusCycle) -> Unit = {},
) {
    val colors = watermelon
    val context = LocalContext.current
    val cfg by SpectrumPrefs.coreConfigState
    val tvCalMode = TvCalibrationMode.fromId(cfg.tvCalibrationMode)
    val tvBgEnabled = cfg.tvCalibrationAsBackground && tvCalMode != TvCalibrationMode.OFF
    val useHeaderTitle = cfg.romDisplayNameMode == 1
    var searchOpen by remember { mutableStateOf(false) }
    var contextRom by remember { mutableStateOf<RomEntry?>(null) }
    var deleteConfirmRom by remember { mutableStateOf<RomEntry?>(null) }
    var fullscreenCoverRom by remember { mutableStateOf<RomEntry?>(null) }
    var infoRom by remember { mutableStateOf<RomEntry?>(null) }
    var showPlayerStatsDialog by remember { mutableStateOf(false) }
    var showReportProblemDialog by remember { mutableStateOf(false) }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val alphabetIndex = remember(roms, sortMode, sortAscending, useHeaderTitle) {
        if (sortMode == RomSortMode.TITLE && roms.isNotEmpty()) {
            buildAlphabetIndex(
                titles = roms.map { it.formattedTitle(useHeaderTitle) },
                ascending = sortAscending,
            )
        } else {
            emptyMap()
        }
    }
    val showAlphabetBar = sortMode == RomSortMode.TITLE && roms.isNotEmpty() && alphabetIndex.isNotEmpty()

    LaunchedEffect(filter, modFilter, sortMode, sortAscending, searchQuery) {
        gridState.scrollToItem(0)
        listState.scrollToItem(0)
    }

    val showContinueShelf = !searchOpen && searchQuery.isBlank() && filter == RomFilter.ALL &&
        modFilter == RomModFilter.NONE && continuePlayingRoms.isNotEmpty()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val homeBlockCycle = rememberStormBlockFocusCycle(3)
    LaunchedEffect(homeBlockCycle) {
        onRegisterBlockCycle(homeBlockCycle)
    }
    StormRequestInitialFocus(focusRequester = homeBlockCycle.blocks[0])

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .stormBlockFocusCycle(homeBlockCycle),
    ) {
        StormTvCalibrationBackgroundLayer(
            mode = tvCalMode,
            enabled = tvBgEnabled,
            isDarkTheme = colors.isDark,
        )
        Surface(color = if (tvBgEnabled) Color.Transparent else colors.bg, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .stormAllSystemBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(homeBlockCycle.blocks[0])
                    .focusGroup(),
            ) {
                WatermelonLibraryHeader(
                    searchOpen = searchOpen,
                    searchQuery = searchQuery,
                    sgwUpdateCount = gameUpdatesMap.size,
                    onSearchOpenChange = { open ->
                        searchOpen = open
                        if (!open) onSearchQueryChange("")
                    },
                    onSearchQueryChange = onSearchQueryChange,
                    onOpenSingleRom = onOpenSingleFile,
                    onAddFolder = onAddFolder,
                    onRefresh = onRefresh,
                    onCheckUpdates = onCheckUpdates,
                    onOpenSettings = onOpenSettings,
                    onOpenMultiplayer = onOpenMultiplayer,
                    onOpenSgwStore = onOpenCatalog,
                    onLaunchRandomRom = {
                        val pool = if (roms.isNotEmpty()) roms else allRoms
                        val picked = pool.randomOrNull()
                        if (picked != null) {
                            onLaunchRom(picked)
                        } else {
                            Toast.makeText(context, context.getString(R.string.no_roms_found), Toast.LENGTH_SHORT).show()
                        }
                    },
                    onShowPlayerStats = {
                        context.startActivity(com.stormspectrum.emulator.ui.stats.PlayerStatsActivity.createIntent(context))
                    },
                    onReportProblem = {
                        if (onReportProblem != null) onReportProblem() else showReportProblemDialog = true
                    },
                    tvBgEnabled = tvBgEnabled,
                )
            }

            if (searchQuery.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.rom_browser_search_results),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "(${roms.size})",
                        color = colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 12.sp,
                    )
                }
            }

            if (isScanning) {
                LinearProgressIndicator(
                    color = colors.green,
                    backgroundColor = colors.surface2,
                    modifier = Modifier.fillMaxWidth().height(2.5.dp),
                )
            }

            // Top SGW updates banner removed per E272: cloud header icon already renders the red numeric badge.

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    // Left 38%: Continue Playing or Compact Library Sidebar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .fillMaxHeight()
                            .focusRequester(homeBlockCycle.blocks[1])
                            .focusGroup()
                            .padding(start = 16.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                    ) {
                        ContinuePlayingLandscapeColumn(
                            roms = continuePlayingRoms,
                            boxArtMap = boxArtMap,
                            quickResumeHasSave = quickResumeHasSave,
                            quickResumeSaveTimestampMs = quickResumeSaveTimestampMs,
                            onRomClicked = onLaunchRom,
                            onRomLongPressed = { contextRom = it },
                        )
                    }

                    // Vertical Gradient Divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .padding(vertical = 8.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        colors.line.copy(alpha = 0.6f),
                                        colors.red.copy(alpha = 0.5f),
                                        colors.line.copy(alpha = 0.6f),
                                        Color.Transparent,
                                    ),
                                ),
                            ),
                    )

                    // Right 62%: Filters, Section Header, and Game List + AlphabetIndexBar
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .focusRequester(homeBlockCycle.blocks[2])
                            .focusGroup()
                            .padding(start = 10.dp, end = 8.dp),
                    ) {
                        FilterChipsRow(
                            selected = filter,
                            onFilterSelected = onFilterChange,
                            hasActiveModFilter = modFilter != RomModFilter.NONE,
                            modSelected = modFilter,
                            totalModCount = totalModRomsCount,
                            modOptions = availableModOptions,
                            onModFilterSelected = onModFilterChange,
                            contentPadding = PaddingValues(start = 6.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                        )
                        if (!searchOpen) {
                            LibrarySectionHeader(
                                title = stringResource(R.string.rom_all_games),
                                sortMode = sortMode,
                                sortAscending = sortAscending,
                                gamesCount = roms.size,
                                viewMode = viewMode,
                                onToggleViewMode = onToggleViewMode,
                                onSortSelected = onSortChange,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                        }
                        LibraryItemsArea(
                            roms = roms,
                            boxArtMap = boxArtMap,
                            installedMetaByUri = installedMetaByUri,
                            confirmedRaHashes = confirmedRaHashes,
                            gameUpdatesMap = gameUpdatesMap,
                            viewMode = viewMode,
                            gridState = gridState,
                            listState = listState,
                            showAlphabetBar = showAlphabetBar,
                            alphabetIndex = alphabetIndex,
                            isScanning = isScanning,
                            hasActiveSearchOrFilter = searchQuery.isNotBlank() || filter != RomFilter.ALL || modFilter != RomModFilter.NONE,
                            hasConfiguredFolders = hasConfiguredFolders,
                            emptyModFilterActive = modFilter != RomModFilter.NONE && filter == RomFilter.ALL && searchQuery.isBlank(),
                            onRefresh = onRefresh,
                            onLaunchRom = onLaunchRom,
                            onLongPressRom = { contextRom = it },
                            onUpdateRomFromSgw = onUpdateRomFromSgw,
                            onAddFolder = onAddFolder,
                            onPickStorageVolume = onPickStorageVolume,
                            onOpenSingleFile = onOpenSingleFile,
                            onOpenCatalog = onOpenCatalog,
                            onJumpToIndex = { targetIdx ->
                                coroutineScope.launch {
                                    when (viewMode) {
                                        RomViewMode.GRID -> gridState.scrollToItem(targetIdx)
                                        RomViewMode.LIST -> listState.scrollToItem(targetIdx)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                        )
                    }
                }
            } else {
                // Portrait layout
                Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(homeBlockCycle.blocks[1])
                            .focusGroup(),
                    ) {
                        AnimatedVisibility(
                            visible = showContinueShelf,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            ContinuePlayingShelf(
                                roms = continuePlayingRoms,
                                boxArtMap = boxArtMap,
                                quickResumeHasSave = quickResumeHasSave,
                                quickResumeSaveTimestampMs = quickResumeSaveTimestampMs,
                                onRomClicked = onLaunchRom,
                                onRomLongPressed = { contextRom = it },
                            )
                        }

                        FilterChipsRow(
                            selected = filter,
                            onFilterSelected = onFilterChange,
                            hasActiveModFilter = modFilter != RomModFilter.NONE,
                            modSelected = modFilter,
                            totalModCount = totalModRomsCount,
                            modOptions = availableModOptions,
                            onModFilterSelected = onModFilterChange,
                        )
                    }

                    if (!searchOpen) {
                        LibrarySectionHeader(
                            title = stringResource(R.string.rom_all_games),
                            sortMode = sortMode,
                            sortAscending = sortAscending,
                            gamesCount = roms.size,
                            viewMode = viewMode,
                            onToggleViewMode = onToggleViewMode,
                            onSortSelected = onSortChange,
                        )
                    }

                    LibraryItemsArea(
                        roms = roms,
                        boxArtMap = boxArtMap,
                        installedMetaByUri = installedMetaByUri,
                        confirmedRaHashes = confirmedRaHashes,
                        gameUpdatesMap = gameUpdatesMap,
                        viewMode = viewMode,
                        gridState = gridState,
                        listState = listState,
                        showAlphabetBar = showAlphabetBar,
                        alphabetIndex = alphabetIndex,
                        isScanning = isScanning,
                        hasActiveSearchOrFilter = searchQuery.isNotBlank() || filter != RomFilter.ALL || modFilter != RomModFilter.NONE,
                        hasConfiguredFolders = hasConfiguredFolders,
                        emptyModFilterActive = modFilter != RomModFilter.NONE && filter == RomFilter.ALL && searchQuery.isBlank(),
                        onRefresh = onRefresh,
                        onLaunchRom = onLaunchRom,
                        onLongPressRom = { contextRom = it },
                        onUpdateRomFromSgw = onUpdateRomFromSgw,
                        onAddFolder = onAddFolder,
                        onPickStorageVolume = onPickStorageVolume,
                        onOpenSingleFile = onOpenSingleFile,
                        onOpenCatalog = onOpenCatalog,
                        onJumpToIndex = { targetIdx ->
                            coroutineScope.launch {
                                when (viewMode) {
                                    RomViewMode.GRID -> gridState.scrollToItem(targetIdx)
                                    RomViewMode.LIST -> listState.scrollToItem(targetIdx)
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .focusRequester(homeBlockCycle.blocks[2])
                            .focusGroup(),
                    )
                }
            }
        }
        }
    }

    contextRom?.let { rom ->
        val upd = gameUpdatesMap[rom.uriString]
        val liveRom = allRoms.firstOrNull { it.uriString == rom.uriString } ?: rom
        val artPath = boxArtMap[liveRom.uriString]
        RomContextDialog(
            rom = liveRom,
            boxArtPath = artPath,
            hasCustomCover = hasCustomCover(liveRom),
            gameUpdate = upd,
            onDismiss = { contextRom = null },
            onLaunch = {
                contextRom = null
                onLaunchRom(liveRom)
            },
            onUpdateFromSgw = {
                contextRom = null
                if (upd != null) onUpdateRomFromSgw(upd)
            },
            onToggleFavorite = {
                onToggleFavorite(liveRom)
                contextRom = null
            },
            onOpenDetails = {
                contextRom = null
                onOpenRomDetails(liveRom)
            },
            onSendSaveFile = {
                contextRom = null
                onSendSaveFile(liveRom)
            },
            onImportSaveFile = {
                contextRom = null
                onImportSaveFile(liveRom)
            },
            onPickCustomCover = {
                contextRom = null
                onPickCustomCover(liveRom)
            },
            onClearCustomCover = {
                contextRom = null
                onClearCustomCover(liveRom)
            },
            onViewCover = {
                if (!artPath.isNullOrBlank()) {
                    contextRom = null
                    fullscreenCoverRom = liveRom
                }
            },
            onShowInfo = {
                contextRom = null
                infoRom = liveRom
            },
            onDeleteGame = {
                contextRom = null
                if (!liveRom.isCloudSgw) deleteConfirmRom = liveRom
            },
        )
    }

    deleteConfirmRom?.let { rom ->
        RomDeleteConfirmDialog(
            rom = rom,
            onDismiss = { deleteConfirmRom = null },
            onConfirm = {
                deleteConfirmRom = null
                onDeleteRom(rom)
            },
        )
    }

    fullscreenCoverRom?.let { rom ->
        val artPath = boxArtMap[rom.uriString]
        if (!artPath.isNullOrBlank()) {
            FullScreenCoverDialog(
                coverPath = artPath,
                title = rom.formattedTitle(useHeaderTitle),
                onDismiss = { fullscreenCoverRom = null },
            )
        } else {
            fullscreenCoverRom = null
        }
    }

    infoRom?.let { rom ->
        RomTechnicalInfoDialog(
            rom = rom,
            onDismiss = { infoRom = null },
        )
    }

    if (showPlayerStatsDialog) {
        PlayerStatsDialog(
            roms = allRoms,
            boxArtMap = boxArtMap,
            onDismiss = { showPlayerStatsDialog = false },
        )
    }

    if (showReportProblemDialog) {
        ReportProblemDialog(
            romsCount = allRoms.size,
            onDismiss = { showReportProblemDialog = false },
        )
    }
}

