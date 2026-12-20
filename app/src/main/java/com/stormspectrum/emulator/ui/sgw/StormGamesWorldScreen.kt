package com.stormspectrum.emulator.ui.sgw

import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Update
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.sgw.SgwApiClient
import com.stormspectrum.emulator.sgw.SgwCatalogSnapshot
import com.stormspectrum.emulator.sgw.SgwDownloadProgress
import com.stormspectrum.emulator.sgw.SgwGameEntry
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import com.stormspectrum.emulator.sgw.SgwPlatform
import com.stormspectrum.emulator.sgw.SgwReplaceResult
import com.stormspectrum.emulator.sgw.SgwUpdateCandidate
import com.stormspectrum.emulator.ui.common.StormColorPill
import com.stormspectrum.emulator.ui.common.StormDropdownOption
import com.stormspectrum.emulator.ui.common.StormPlatformDropdown
import com.stormspectrum.emulator.ui.common.rememberStormPillPalette
import com.stormspectrum.emulator.ui.common.sgwPlatformIconRes as commonSgwPlatformIconRes
import com.stormspectrum.emulator.ui.common.sgwRegionIconRes
import com.stormspectrum.emulator.ui.common.sgwSourceIconRes
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.StormTvCalibrationBackgroundLayer
import com.stormspectrum.emulator.ui.theme.TvCalibrationMode
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.io.File
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StormGamesWorldScreen(
    snapshot: SgwCatalogSnapshot,
    isLoading: Boolean,
    selectedTab: SgwStoreTab,
    selectedPlatform: SgwPlatform?,
    searchQuery: String,
    downloadProgress: SgwDownloadProgress?,
    isBusy: Boolean = downloadProgress != null,
    highlightedRomUri: String? = null,
    lastReplaceResult: SgwReplaceResult?,
    installedRoms: List<RomEntry> = emptyList(),
    installedMetaByUri: Map<String, SgwInstalledMeta> = emptyMap(),
    coverFilesByKey: Map<String, File?> = emptyMap(),
    onResolveCover: (SgwGameEntry) -> Unit = {},
    onBack: () -> Unit,
    onSelectTab: (SgwStoreTab) -> Unit,
    onSelectPlatform: (SgwPlatform?) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onDownloadEntry: (SgwGameEntry) -> Unit,
    onUpdateRom: (SgwUpdateCandidate) -> Unit,
    onCancelDownload: () -> Unit,
    onDismissResult: () -> Unit,
) {
    val colors = watermelon
    val pills = rememberStormPillPalette()
    val context = LocalContext.current
    val sgwImageLoader = remember(context) {
        ImageLoader.Builder(context)
            .okHttpClient(SgwApiClient.imageHttpClient)
            .crossfade(true)
            .build()
    }

    var statusFilter by remember { mutableStateOf<SgwStatusFilter>(SgwStatusFilter.All) }
    var regionFilter by remember { mutableStateOf(SgwRegionFilter.ALL) }
    var sortMode by remember { mutableStateOf(SgwSortMode.NAME_ASC) }
    var showSortDialog by remember { mutableStateOf(false) }
    var selectedItemKey by remember { mutableStateOf<String?>(null) }

    val refreshRotation by if (isLoading) {
        rememberInfiniteTransition(label = "sgw_refresh_spin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "sgw_refresh_rot",
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    val totalCatalogCount = snapshot.allMainGames.size
    val q = searchQuery.trim().lowercase(Locale.ROOT)

    val rawItemsForTab = remember(snapshot, selectedTab, selectedPlatform, installedRoms, installedMetaByUri) {
        buildSgwRawItemsForTab(
            snapshot = snapshot,
            selectedTab = selectedTab,
            selectedPlatform = selectedPlatform,
            installedRoms = installedRoms,
            installedMetaByUri = installedMetaByUri,
        )
    }

    val filteredAndSortedItems = remember(rawItemsForTab, q, statusFilter, regionFilter, sortMode) {
        filterAndSortSgwItems(
            rawItemsForTab = rawItemsForTab,
            query = q,
            statusFilter = statusFilter,
            regionFilter = regionFilter,
            sortMode = sortMode,
        )
    }

    val selectedItem = remember(filteredAndSortedItems, selectedItemKey) {
        filteredAndSortedItems.firstOrNull { it.key == selectedItemKey }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(selectedTab, highlightedRomUri, filteredAndSortedItems) {
        if (selectedTab == SgwStoreTab.UPDATES && !highlightedRomUri.isNullOrBlank()) {
            val idx = filteredAndSortedItems.indexOfFirst { it.updateCandidate?.localRom?.uriString == highlightedRomUri }
            if (idx >= 0) {
                selectedItemKey = filteredAndSortedItems[idx].key
                listState.animateScrollToItem(idx)
            }
        }
    }

    val hasActiveFilter = statusFilter != SgwStatusFilter.All ||
        regionFilter != SgwRegionFilter.ALL ||
        searchQuery.isNotBlank() ||
        sortMode != SgwSortMode.NAME_ASC
    val cfg by SpectrumPrefs.coreConfigState
    val tvCalMode = TvCalibrationMode.fromId(cfg.tvCalibrationMode)
    val tvBgEnabled = cfg.tvCalibrationAsBackground && tvCalMode != TvCalibrationMode.OFF

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        StormTvCalibrationBackgroundLayer(
            mode = tvCalMode,
            enabled = tvBgEnabled,
            isDarkTheme = colors.isDark,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(if (tvBgEnabled) Color.Transparent else colors.bg),
        ) {
        // 1. Top Header Bar (100% STORM DS header style + guaranteed system bar / cutout padding)
        SgwTopHeaderBar(
            snapshot = snapshot,
            totalCatalogCount = totalCatalogCount,
            downloadProgress = downloadProgress,
            isLoading = isLoading,
            refreshRotation = refreshRotation,
            onRefresh = onRefresh,
        )

        // 2. Main Interactive Area
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .stormHorizontalSafePadding(),
        ) {
            SgwSearchBar(
                searchQuery = searchQuery,
                onSearchChange = onSearchChange,
            )

            // Row 1: Catalog / Translations / Updates Dropdown + Platform Dropdown with ic_plat_*.png icons on the LEFT
            val sectionOptions = listOf(
                StormDropdownOption(
                    key = SgwStoreTab.CATALOG,
                    label = stringResource(R.string.sgw_filter_all),
                    vectorIcon = Icons.Filled.CloudDownload,
                    countBadge = totalCatalogCount,
                ),
                StormDropdownOption(
                    key = SgwStoreTab.TRANSLATIONS,
                    label = stringResource(R.string.sgw_tab_translations),
                    vectorIcon = Icons.Filled.Translate,
                    countBadge = snapshot.translations.size,
                ),
                StormDropdownOption(
                    key = SgwStoreTab.UPDATES,
                    label = stringResource(R.string.sgw_tab_updates, snapshot.updates.size),
                    vectorIcon = Icons.Filled.Update,
                    countBadge = snapshot.updates.size,
                ),
            )
            val platformOptions = buildList<StormDropdownOption<SgwPlatform?>> {
                add(
                    StormDropdownOption(
                        key = null,
                        label = stringResource(R.string.sgw_filter_all),
                        iconRes = commonSgwPlatformIconRes(null),
                        countBadge = totalCatalogCount,
                    ),
                )
                SgwPlatform.entries.forEach { plat ->
                    add(
                        StormDropdownOption(
                            key = plat,
                            label = plat.label,
                            iconRes = commonSgwPlatformIconRes(plat),
                            countBadge = snapshot.gamesByPlatform[plat]?.size ?: 0,
                        ),
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StormPlatformDropdown(
                    options = sectionOptions,
                    selectedKey = selectedTab,
                    onSelect = { tab ->
                        selectedItemKey = null
                        onSelectTab(tab)
                        if (tab != SgwStoreTab.CATALOG) {
                            onSelectPlatform(null)
                        }
                    },
                    highlighted = selectedTab != SgwStoreTab.CATALOG,
                    modifier = Modifier.weight(0.92f),
                )
                StormPlatformDropdown(
                    options = platformOptions,
                    selectedKey = selectedPlatform,
                    onSelect = { plat ->
                        selectedItemKey = null
                        onSelectTab(SgwStoreTab.CATALOG)
                        onSelectPlatform(plat)
                    },
                    highlighted = selectedTab == SgwStoreTab.CATALOG && selectedPlatform != null,
                    modifier = Modifier.weight(1.18f),
                )
            }

            // Row 2: Source/Team Filter Dropdown + Region Filter Dropdown with bespoke icons on LEFT
            val otherTranslationTeams = remember(rawItemsForTab) {
                rawItemsForTab.asSequence()
                    .mapNotNull { item ->
                        val team = item.entry.translatorTeam?.trim()
                        if (!team.isNullOrBlank() &&
                            !item.entry.isStormTeam &&
                            !team.equals("STORM TEAM", ignoreCase = true)
                        ) {
                            team
                        } else {
                            null
                        }
                    }
                    .distinctBy { it.lowercase(Locale.ROOT) }
                    .sortedBy { it.lowercase(Locale.ROOT) }
                    .toList()
            }
            LaunchedEffect(otherTranslationTeams, statusFilter) {
                val cur = statusFilter
                if (cur is SgwStatusFilter.Team &&
                    otherTranslationTeams.none { it.equals(cur.teamName, ignoreCase = true) }
                ) {
                    statusFilter = SgwStatusFilter.All
                }
            }
            val statusOptions = buildList<StormDropdownOption<SgwStatusFilter>> {
                add(
                    StormDropdownOption(
                        key = SgwStatusFilter.All,
                        label = stringResource(R.string.sgw_filter_all),
                        iconRes = sgwSourceIconRes("ALL"),
                    ),
                )
                add(
                    StormDropdownOption(
                        key = SgwStatusFilter.StormTeam,
                        label = "STORM TEAM",
                        iconRes = sgwSourceIconRes("STORM_TEAM"),
                    ),
                )
                add(
                    StormDropdownOption(
                        key = SgwStatusFilter.Translations,
                        label = stringResource(R.string.sgw_filter_translations),
                        iconRes = sgwSourceIconRes("TRANSLATIONS"),
                    ),
                )
                add(
                    StormDropdownOption(
                        key = SgwStatusFilter.Installed,
                        label = stringResource(R.string.sgw_filter_installed),
                        iconRes = sgwSourceIconRes("INSTALLED"),
                    ),
                )
                otherTranslationTeams.forEach { team ->
                    add(
                        StormDropdownOption(
                            key = SgwStatusFilter.Team(team),
                            label = team,
                            iconRes = sgwSourceIconRes("OTHER_TEAM", team),
                        ),
                    )
                }
            }
            val regionOptions = SgwRegionFilter.entries.map { reg ->
                val lbl = when (reg) {
                    SgwRegionFilter.ALL -> stringResource(R.string.sgw_filter_region_all)
                    SgwRegionFilter.US -> stringResource(R.string.region_usa)
                    SgwRegionFilter.EU -> stringResource(R.string.region_europe)
                    SgwRegionFilter.JP -> stringResource(R.string.region_japan)
                    SgwRegionFilter.WW -> stringResource(R.string.region_world)
                    SgwRegionFilter.BR -> "BRA"
                    SgwRegionFilter.KR -> "KOR"
                    SgwRegionFilter.RU -> stringResource(R.string.region_russia)
                }
                StormDropdownOption(
                    key = reg,
                    label = lbl,
                    iconRes = sgwRegionIconRes(reg.code),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StormPlatformDropdown(
                    options = statusOptions,
                    selectedKey = statusFilter,
                    onSelect = { statusFilter = it },
                    highlighted = statusFilter != SgwStatusFilter.All,
                    modifier = Modifier.weight(1f),
                )
                StormPlatformDropdown(
                    options = regionOptions,
                    selectedKey = regionFilter,
                    onSelect = { regionFilter = it },
                    highlighted = regionFilter != SgwRegionFilter.ALL,
                    modifier = Modifier.weight(1f),
                )
            }

            // Active Download Progress Card
            AnimatedVisibility(visible = downloadProgress != null) {
                downloadProgress?.let { dl ->
                    SgwGlobalDownloadBar(
                        downloadProgress = dl,
                        onCancelDownload = onCancelDownload,
                    )
                }
            }

            // Result Feedback Banner
            AnimatedVisibility(visible = lastReplaceResult != null) {
                lastReplaceResult?.let { res ->
                    SgwResultFeedbackBanner(
                        result = res,
                        onDismissResult = onDismissResult,
                    )
                }
            }

            // 3. Content Area: Responsive Master-Detail (STORM DS layout WITH region-matched covers)
            SgwMasterDetailContent(
                isLoading = isLoading,
                totalCatalogCount = totalCatalogCount,
                snapshot = snapshot,
                selectedTab = selectedTab,
                hasActiveFilter = hasActiveFilter,
                filteredAndSortedItems = filteredAndSortedItems,
                selectedItem = selectedItem,
                selectedItemKey = selectedItemKey,
                onSelectItemKey = { selectedItemKey = it },
                highlightedRomUri = highlightedRomUri,
                downloadProgress = downloadProgress,
                isBusy = isBusy,
                pills = pills,
                imageLoader = sgwImageLoader,
                coverFilesByKey = coverFilesByKey,
                listState = listState,
                onResolveCover = onResolveCover,
                onRefresh = onRefresh,
                onDownloadEntry = onDownloadEntry,
                onUpdateRom = onUpdateRom,
                onCancelDownload = onCancelDownload,
                platformPill = { SgwFullPlatformPill(it) },
                modifier = Modifier.weight(1f),
            )
        }

        // 4. Bottom Sort & Count Bar + UnifiedBackButton Bar (100% STORM DS parity)
        SgwBottomSortBar(
            sortMode = sortMode,
            hasActiveFilter = hasActiveFilter,
            shownCount = filteredAndSortedItems.size,
            totalCount = rawItemsForTab.size,
            onOpenSortDialog = { showSortDialog = true },
            onResetFilters = {
                statusFilter = SgwStatusFilter.All
                regionFilter = SgwRegionFilter.ALL
                sortMode = SgwSortMode.NAME_ASC
                onSearchChange("")
            },
            onBack = onBack,
        )
        }
    }

    if (showSortDialog) {
        SgwSortModeDialog(
            sortMode = sortMode,
            onSelectSortMode = { sortMode = it },
            onDismiss = { showSortDialog = false },
        )
    }
}

@DrawableRes
internal fun sgwPlatformIconRes(platform: SgwPlatform?): Int = commonSgwPlatformIconRes(platform)

@Composable
private fun SgwGlobalDownloadBar(
    downloadProgress: SgwDownloadProgress,
    onCancelDownload: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val dlStr = Formatter.formatShortFileSize(context, downloadProgress.downloadedBytes)
    val totStr = if (downloadProgress.totalBytes > 0L) {
        " / ${Formatter.formatShortFileSize(context, downloadProgress.totalBytes)}"
    } else ""
    val frac = if (downloadProgress.totalBytes > 0L) {
        (downloadProgress.downloadedBytes.toFloat() / downloadProgress.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else null

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface2)
            .border(1.dp, colors.green, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${downloadProgress.statusText}: ${downloadProgress.title}",
                color = colors.text,
                fontFamily = Manrope,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(android.R.string.cancel),
                color = colors.red,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                modifier = Modifier.clickable(onClick = onCancelDownload),
            )
        }
        if (frac != null) {
            LinearProgressIndicator(
                progress = frac,
                color = colors.green,
                backgroundColor = colors.surface3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        } else {
            LinearProgressIndicator(
                color = colors.green,
                backgroundColor = colors.surface3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }
        Text(
            text = "$dlStr$totStr",
            color = colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 10.5.sp,
        )
    }
}

@Composable
private fun SgwFullPlatformPill(platform: SgwPlatform) {
    val pills = rememberStormPillPalette()
    val (platBg, platText) = sgwPlatformPillColors(platform, pills)
    StormColorPill(
        text = platform.label,
        bg = platBg,
        textColor = platText,
        fontSize = 9.5.sp,
    )
}
