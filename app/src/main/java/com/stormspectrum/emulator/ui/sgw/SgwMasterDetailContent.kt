package com.stormspectrum.emulator.ui.sgw

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.sgw.SgwCatalogSnapshot
import com.stormspectrum.emulator.sgw.SgwDownloadProgress
import com.stormspectrum.emulator.sgw.SgwEntryStatus
import com.stormspectrum.emulator.sgw.SgwGameEntry
import com.stormspectrum.emulator.sgw.SgwPlatform
import com.stormspectrum.emulator.sgw.SgwUpdateCandidate
import com.stormspectrum.emulator.ui.common.StormPillPalette
import com.stormspectrum.emulator.ui.theme.watermelon
import java.io.File

@Composable
internal fun SgwMasterDetailContent(
    isLoading: Boolean,
    totalCatalogCount: Int,
    snapshot: SgwCatalogSnapshot,
    selectedTab: SgwStoreTab,
    hasActiveFilter: Boolean,
    filteredAndSortedItems: List<SgwDisplayItem>,
    selectedItem: SgwDisplayItem?,
    selectedItemKey: String?,
    onSelectItemKey: (String?) -> Unit,
    highlightedRomUri: String?,
    downloadProgress: SgwDownloadProgress?,
    isBusy: Boolean,
    pills: StormPillPalette,
    imageLoader: ImageLoader,
    coverFilesByKey: Map<String, File?>,
    listState: LazyListState,
    onResolveCover: (SgwGameEntry) -> Unit,
    onRefresh: () -> Unit,
    onDownloadEntry: (SgwGameEntry) -> Unit,
    onUpdateRom: (SgwUpdateCandidate) -> Unit,
    onCancelDownload: () -> Unit,
    platformPill: @Composable (SgwPlatform) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    Box(modifier = modifier.fillMaxWidth()) {
        when {
            isLoading && totalCatalogCount == 0 && snapshot.translations.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.green)
                }
            }
            !snapshot.errorMessage.isNullOrBlank() && totalCatalogCount == 0 && snapshot.translations.isEmpty() -> {
                SgwEmptyState(
                    text = snapshot.errorMessage,
                    showRetry = true,
                    onRetry = onRefresh,
                )
            }
            filteredAndSortedItems.isEmpty() -> {
                val emptyText = if (selectedTab == SgwStoreTab.UPDATES && !hasActiveFilter) {
                    stringResource(R.string.sgw_no_updates_found)
                } else {
                    stringResource(R.string.sgw_empty_catalog)
                }
                SgwEmptyState(
                    text = emptyText,
                    showRetry = selectedTab != SgwStoreTab.UPDATES,
                    onRetry = onRefresh,
                )
            }
            else -> {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isSplitLandscape = maxWidth >= 680.dp
                    if (isSplitLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SgwCatalogItemsList(
                                listState = listState,
                                items = filteredAndSortedItems,
                                selectedItemKey = selectedItemKey,
                                highlightedRomUri = highlightedRomUri,
                                downloadProgress = downloadProgress,
                                isBusy = isBusy,
                                pills = pills,
                                imageLoader = imageLoader,
                                coverFilesByKey = coverFilesByKey,
                                toggleDeselectOnReclick = false,
                                onSelectItemKey = onSelectItemKey,
                                onResolveCover = onResolveCover,
                                onDownloadEntry = onDownloadEntry,
                                onUpdateRom = onUpdateRom,
                                platformPill = platformPill,
                                contentPadding = PaddingValues(bottom = 10.dp),
                                modifier = Modifier
                                    .weight(0.56f)
                                    .fillMaxHeight(),
                            )

                            if (selectedItem != null) {
                                SgwSelectedDetailsCard(
                                    item = selectedItem,
                                    isBusy = isBusy,
                                    downloadProgress = downloadProgress,
                                    pills = pills,
                                    imageLoader = imageLoader,
                                    coverFile = coverFilesByKey[selectedItem.entry.entryKey],
                                    onResolveCover = { onResolveCover(selectedItem.entry) },
                                    showCloseButton = false,
                                    onClose = { onSelectItemKey(null) },
                                    onDownloadEntry = onDownloadEntry,
                                    onUpdateRom = onUpdateRom,
                                    onCancelDownload = onCancelDownload,
                                    platformPill = platformPill,
                                    modifier = Modifier
                                        .weight(0.44f)
                                        .fillMaxHeight()
                                        .padding(bottom = 10.dp),
                                )
                            } else {
                                SgwDetailsPlaceholderCard(
                                    modifier = Modifier
                                        .weight(0.44f)
                                        .fillMaxHeight()
                                        .padding(bottom = 10.dp),
                                )
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            AnimatedVisibility(visible = selectedItem != null) {
                                selectedItem?.let { sel ->
                                    SgwSelectedDetailsCard(
                                        item = sel,
                                        isBusy = isBusy,
                                        downloadProgress = downloadProgress,
                                        pills = pills,
                                        imageLoader = imageLoader,
                                        coverFile = coverFilesByKey[sel.entry.entryKey],
                                        onResolveCover = { onResolveCover(sel.entry) },
                                        showCloseButton = true,
                                        onClose = { onSelectItemKey(null) },
                                        onDownloadEntry = onDownloadEntry,
                                        onUpdateRom = onUpdateRom,
                                        onCancelDownload = onCancelDownload,
                                        platformPill = platformPill,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                            .heightIn(max = 310.dp),
                                    )
                                }
                            }

                            SgwCatalogItemsList(
                                listState = listState,
                                items = filteredAndSortedItems,
                                selectedItemKey = selectedItemKey,
                                highlightedRomUri = highlightedRomUri,
                                downloadProgress = downloadProgress,
                                isBusy = isBusy,
                                pills = pills,
                                imageLoader = imageLoader,
                                coverFilesByKey = coverFilesByKey,
                                toggleDeselectOnReclick = true,
                                onSelectItemKey = onSelectItemKey,
                                onResolveCover = onResolveCover,
                                onDownloadEntry = onDownloadEntry,
                                onUpdateRom = onUpdateRom,
                                platformPill = platformPill,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SgwCatalogItemsList(
    listState: LazyListState,
    items: List<SgwDisplayItem>,
    selectedItemKey: String?,
    highlightedRomUri: String?,
    downloadProgress: SgwDownloadProgress?,
    isBusy: Boolean,
    pills: StormPillPalette,
    imageLoader: ImageLoader,
    coverFilesByKey: Map<String, File?>,
    toggleDeselectOnReclick: Boolean,
    onSelectItemKey: (String?) -> Unit,
    onResolveCover: (SgwGameEntry) -> Unit,
    onDownloadEntry: (SgwGameEntry) -> Unit,
    onUpdateRom: (SgwUpdateCandidate) -> Unit,
    platformPill: @Composable (SgwPlatform) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items, key = { it.key }) { item ->
            val isHighlighted = !highlightedRomUri.isNullOrBlank() &&
                item.updateCandidate?.localRom?.uriString == highlightedRomUri
            SgwGameCard(
                entry = item.entry,
                installStatus = item.installStatus,
                updateCandidate = item.updateCandidate,
                isSelected = selectedItemKey == item.key,
                highlighted = isHighlighted,
                downloadingThis = downloadProgress?.entryId == item.entry.id,
                busy = isBusy,
                pills = pills,
                imageLoader = imageLoader,
                coverFile = coverFilesByKey[item.entry.entryKey],
                onResolveCover = { onResolveCover(item.entry) },
                onSelect = {
                    if (toggleDeselectOnReclick && selectedItemKey == item.key) {
                        onSelectItemKey(null)
                    } else {
                        onSelectItemKey(item.key)
                    }
                },
                onActionClick = {
                    if (item.installStatus == SgwEntryStatus.UPDATE_AVAILABLE) {
                        item.updateCandidate?.let(onUpdateRom)
                    } else if (item.installStatus == SgwEntryStatus.NOT_INSTALLED) {
                        onDownloadEntry(item.entry)
                    }
                },
                platformPill = platformPill,
            )
        }
    }
}
