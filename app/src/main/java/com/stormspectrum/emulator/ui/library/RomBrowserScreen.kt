package com.stormspectrum.emulator.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.RomFilter
import com.stormspectrum.emulator.model.RomSortMode
import com.stormspectrum.emulator.model.RomViewMode
import com.stormspectrum.emulator.sgw.SgwUpdateCandidate
import com.stormspectrum.emulator.ui.common.WatermelonMark
import com.stormspectrum.emulator.ui.common.stormBottomSystemBarPadding
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.sgw.SgwStoreTab
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

@Composable
fun RomBrowserScreen(
    roms: List<RomEntry>,
    allRomCount: Int,
    boxArtMap: Map<String, String>,
    romsWithSaves: Set<String>,
    confirmedRaHashes: Set<String>,
    updateCandidatesByUri: Map<String, SgwUpdateCandidate>,
    filter: RomFilter,
    sortMode: RomSortMode,
    viewMode: RomViewMode,
    searchQuery: String,
    scanning: Boolean,
    raConnected: Boolean,
    lastPlayedRom: RomEntry?,
    onFilterSelected: (RomFilter) -> Unit,
    onSortCycle: () -> Unit,
    onViewModeToggle: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPlayRom: (RomEntry) -> Unit,
    onOpenRomDetails: (RomEntry) -> Unit,
    onOpenSgwStore: (SgwStoreTab) -> Unit,
    onImportFile: () -> Unit,
    onAddFolder: () -> Unit,
    onRescan: () -> Unit,
    onOpenRaDialog: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = watermelon

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg)
            .stormTopSystemBarPadding()
            .stormHorizontalSafePadding(),
    ) {
        // Top App Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WatermelonMark(height = 28.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "STORM SPECTRUM",
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                    )
                    Text(
                        text = stringResource(R.string.library_count_fmt, roms.size, allRomCount),
                        color = colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onOpenRaDialog) {
                    Icon(
                        Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = if (raConnected) colors.amber else colors.text2,
                    )
                }
                IconButton(onClick = onRescan) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = colors.text2)
                }
                IconButton(onClick = onViewModeToggle) {
                    Icon(
                        if (viewMode == RomViewMode.GRID) Icons.Filled.ViewList else Icons.Filled.GridView,
                        contentDescription = null,
                        tint = colors.text2,
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title), tint = colors.text)
                }
            }
        }

        // Quick Action Strip: SGW Catalog / Translations / Updates / Open File / Add Folder
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
        ) {
            ActionPill(
                label = stringResource(R.string.sgw_catalog_btn),
                icon = Icons.Filled.CloudDownload,
                accent = true,
                onClick = { onOpenSgwStore(SgwStoreTab.CATALOG) },
            )
            ActionPill(
                label = stringResource(R.string.sgw_translations_btn),
                icon = Icons.Filled.Translate,
                accent = false,
                onClick = { onOpenSgwStore(SgwStoreTab.TRANSLATIONS) },
            )
            val updCount = updateCandidatesByUri.size
            ActionPill(
                label = if (updCount > 0) stringResource(R.string.sgw_updates_badge_fmt, updCount) else stringResource(R.string.sgw_updates_btn),
                icon = Icons.Filled.SystemUpdateAlt,
                accent = updCount > 0,
                onClick = { onOpenSgwStore(SgwStoreTab.UPDATES) },
            )
            ActionPill(
                label = stringResource(R.string.open_file_btn),
                icon = Icons.Filled.Add,
                accent = false,
                onClick = onImportFile,
            )
            ActionPill(
                label = stringResource(R.string.add_rom_folder),
                icon = Icons.Filled.FolderOpen,
                accent = false,
                onClick = onAddFolder,
            )
        }

        Spacer(Modifier.height(10.dp))

        // Search + Sort Row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 9.dp),
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = colors.text2, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(stringResource(R.string.search_roms_hint), color = colors.text3, fontSize = 13.sp)
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(color = colors.text, fontSize = 13.sp),
                        cursorBrush = SolidColor(colors.green),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Clear,
                        contentDescription = null,
                        tint = colors.text2,
                        modifier = Modifier.size(16.dp).clickable { onSearchQueryChange("") },
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .clickable(onClick = onSortCycle)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
            ) {
                Text(
                    text = sortMode.name,
                    color = colors.green,
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // 10-System + Library Filter Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp),
        ) {
            filterChipList().forEach { (f, label) ->
                val selected = filter == f
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) colors.green else colors.surface)
                        .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(9.dp))
                        .clickable { onFilterSelected(f) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = label,
                        color = if (selected) colors.onAccent else colors.text2,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (scanning) {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(color = colors.green, modifier = Modifier.fillMaxWidth().height(2.dp))
        }

        // Quick Resume Card
        if (lastPlayedRom != null && searchQuery.isBlank() && filter == RomFilter.ALL) {
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.greenDim)
                    .border(1.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .clickable { onPlayRom(lastPlayedRom) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.green, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.quick_resume), color = colors.green, fontFamily = WatermelonMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(lastPlayedRom.formattedTitle(false), color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(lastPlayedRom.platformLabel, color = colors.text2, fontFamily = WatermelonMono, fontSize = 10.sp)
            }
        }

        Spacer(Modifier.height(8.dp))

        if (roms.isEmpty() && !scanning) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.empty_library_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                    )
                    Text(
                        text = stringResource(R.string.empty_library_desc),
                        color = colors.text2,
                        fontSize = 12.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionPill(stringResource(R.string.sgw_catalog_btn), Icons.Filled.CloudDownload, accent = true) {
                            onOpenSgwStore(SgwStoreTab.CATALOG)
                        }
                        ActionPill(stringResource(R.string.add_rom_folder), Icons.Filled.FolderOpen, accent = false, onClick = onAddFolder)
                    }
                }
            }
        } else if (viewMode == RomViewMode.GRID) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 144.dp),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .stormBottomSystemBarPadding(),
            ) {
                items(roms, key = { it.uriString }) { rom ->
                    RomGridCard(
                        rom = rom,
                        boxArtPath = boxArtMap[rom.uriString],
                        hasSaves = rom.uriString in romsWithSaves,
                        hasRa = rom.md5.lowercase() in confirmedRaHashes,
                        updateCandidate = updateCandidatesByUri[rom.uriString],
                        onPlay = { onPlayRom(rom) },
                        onOpenDetails = { onOpenRomDetails(rom) },
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .stormBottomSystemBarPadding(),
            ) {
                items(roms, key = { it.uriString }) { rom ->
                    RomListRow(
                        rom = rom,
                        boxArtPath = boxArtMap[rom.uriString],
                        hasSaves = rom.uriString in romsWithSaves,
                        hasRa = rom.md5.lowercase() in confirmedRaHashes,
                        updateCandidate = updateCandidatesByUri[rom.uriString],
                        onPlay = { onPlayRom(rom) },
                        onOpenDetails = { onOpenRomDetails(rom) },
                    )
                }
            }
        }
    }
}

@Composable
private fun filterChipList(): List<Pair<RomFilter, String>> = listOf(
    RomFilter.ALL to stringResource(R.string.filter_all),
    RomFilter.FAVORITES to stringResource(R.string.filter_favorites),
    RomFilter.RECENTLY_PLAYED to stringResource(R.string.filter_recent),
    RomFilter.ZX_SPECTRUM to "ZX Spectrum",
    RomFilter.ZX_SPECTRUM_NEXT to "Next",
    RomFilter.PENTAGON to "Pentagon 128",
    RomFilter.SCORPION to "Scorpion",
    RomFilter.ATM_TURBO to "ATM Turbo",
    RomFilter.ZX80 to "ZX80",
    RomFilter.ZX81 to "ZX81",
    RomFilter.SINCLAIR_QL to "Sinclair QL",
    RomFilter.SAM_COUPE to "SAM Coupe",
    RomFilter.JUPITER_ACE to "Jupiter Ace",
    RomFilter.RUS_TRANSLATIONS to stringResource(R.string.filter_rus),
    RomFilter.HAS_SAVES to stringResource(R.string.filter_has_saves),
    RomFilter.RETRO_ACHIEVEMENTS to "RA",
)

@Composable
private fun ActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Boolean,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (accent) colors.green else colors.surface)
            .border(1.dp, if (accent) colors.green else colors.line, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
    ) {
        Icon(icon, contentDescription = null, tint = if (accent) colors.onAccent else colors.green, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = if (accent) colors.onAccent else colors.text,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}
