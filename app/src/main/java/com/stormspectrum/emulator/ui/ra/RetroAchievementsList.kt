package com.stormspectrum.emulator.ui.ra

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Leaderboard
import com.stormspectrum.emulator.ui.common.StormBottomBackBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.data.RaAchievementBadge
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.RaLeaderboard
import com.stormspectrum.emulator.data.RaLeaderboardEntry
import com.stormspectrum.emulator.data.RetroAchievementsClient
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.launch


internal enum class RaTypeFilter(val labelRes: Int) {
    ALL(R.string.ra_tab_all),
    CORE(R.string.ra_filter_core),
    LEADERBOARDS(R.string.ra_tab_leaderboards),
    UNOFFICIAL(R.string.rom_ra_type_unofficial),
}

internal enum class RaStateFilter(val labelRes: Int) {
    ALL(R.string.ra_tab_all),
    UNLOCKED(R.string.ra_tab_unlocked),
    LOCKED(R.string.ra_tab_locked),
}

@Composable
fun WatermelonAchievementList(
    session: RaGameSession,
    modifier: Modifier = Modifier,
    raHardcoreActive: Boolean = SpectrumPrefs.isRaHardcore(),
    primedIds: Set<Int> = emptySet(),
    measuredMap: Map<Int, RaMeasuredProgress> = emptyMap(),
    onAchievementSelected: (RaAchievementBadge) -> Unit,
    onOpenWeb: (() -> Unit)? = null,
    onBackHandlingChanged: ((() -> Unit)?) -> Unit = {},
) {
    val colors = watermelon
    val scope = rememberCoroutineScope()

    var selectedTypeFilter by rememberSaveable { mutableStateOf(RaTypeFilter.ALL) }
    var selectedStateFilter by rememberSaveable { mutableStateOf(RaStateFilter.ALL) }
    var missableOnly by rememberSaveable { mutableStateOf(false) }

    var selectedLb by remember { mutableStateOf<RaLeaderboard?>(null) }
    var lbEntries by remember { mutableStateOf<List<RaLeaderboardEntry>>(emptyList()) }
    var lbLoading by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedLb != null) {
        selectedLb = null
    }
    DisposableEffect(selectedLb) {
        onBackHandlingChanged(if (selectedLb != null) ({ selectedLb = null }) else null)
        onDispose { onBackHandlingChanged(null) }
    }

    val activeLb = selectedLb
    if (activeLb != null) {
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Leaderboard,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activeLb.title,
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (activeLb.description.isNotBlank()) {
                        Text(
                            text = activeLb.description,
                            color = colors.text3,
                            fontSize = 11.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (onOpenWeb != null) {
                    IconButton(onClick = onOpenWeb) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.ra_open_web),
                            tint = colors.green,
                        )
                    }
                }
            }
            Divider(color = colors.line)
            if (lbLoading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.green)
                }
            } else if (lbEntries.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.ra_no_leaderboards), color = colors.text2, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(lbEntries) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface2)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "#${entry.rank}",
                                color = WatermelonColors.gold,
                                fontFamily = WatermelonMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.width(44.dp),
                            )
                            Text(
                                text = entry.user,
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = entry.scoreFormatted,
                                color = colors.green,
                                fontFamily = WatermelonMono,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
            StormBottomBackBar(
                onBack = { selectedLb = null },
                backgroundColor = colors.bg,
                showDivider = true,
                applyNavigationBarPadding = true,
            )
        }
        return
    }

    val availableTypeFilters = remember(session) {
        buildList {
            add(RaTypeFilter.ALL)
            add(RaTypeFilter.CORE)
            if (session.leaderboards.isNotEmpty()) {
                add(RaTypeFilter.LEADERBOARDS)
            }
            if (session.achievements.any { it.isUnofficial }) {
                add(RaTypeFilter.UNOFFICIAL)
            }
        }
    }
    LaunchedEffect(availableTypeFilters) {
        if (selectedTypeFilter !in availableTypeFilters) {
            selectedTypeFilter = RaTypeFilter.ALL
        }
    }

    val filteredAchievements = remember(session.achievements, selectedTypeFilter, selectedStateFilter, missableOnly) {
        if (selectedTypeFilter == RaTypeFilter.LEADERBOARDS) {
            emptyList()
        } else {
            session.achievements.filter { ach ->
                val unlocked = ach.unlocked || ach.unlockedCasual || ach.unlockedHardcore
                val stateOk = when (selectedStateFilter) {
                    RaStateFilter.ALL -> true
                    RaStateFilter.UNLOCKED -> unlocked
                    RaStateFilter.LOCKED -> !unlocked
                }
                val typeOk = when (selectedTypeFilter) {
                    RaTypeFilter.ALL -> true
                    RaTypeFilter.CORE -> !ach.isUnofficial
                    RaTypeFilter.UNOFFICIAL -> ach.isUnofficial
                    RaTypeFilter.LEADERBOARDS -> false
                }
                val missOk = !missableOnly || ach.type.equals("missable", ignoreCase = true)
                stateOk && typeOk && missOk
            }
        }
    }

    val primingBucket = remember(filteredAchievements, primedIds) {
        filteredAchievements.filter { ach ->
            val unlocked = ach.unlocked || ach.unlockedCasual || ach.unlockedHardcore
            !unlocked && primedIds.contains(ach.id)
        }
    }
    val unlockedBucket = remember(filteredAchievements) {
        filteredAchievements.filter { it.unlocked || it.unlockedCasual || it.unlockedHardcore }
    }
    val lockedBucket = remember(filteredAchievements, primedIds) {
        filteredAchievements.filter { ach ->
            val unlocked = ach.unlocked || ach.unlockedCasual || ach.unlockedHardcore
            !unlocked && !primedIds.contains(ach.id)
        }
    }
    val showLeaderboards = session.leaderboards.isNotEmpty() &&
        (selectedTypeFilter == RaTypeFilter.LEADERBOARDS || (selectedTypeFilter == RaTypeFilter.ALL && session.achievements.isEmpty()))

    Column(modifier = modifier.fillMaxSize()) {
        AchievementsHeader(
            session = session,
            raHardcoreActive = raHardcoreActive,
            typeFilter = selectedTypeFilter,
            availableTypeFilters = availableTypeFilters,
            onTypeFilterChanged = { selectedTypeFilter = it },
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
        ) {
            if (selectedTypeFilter != RaTypeFilter.LEADERBOARDS) {
                item(key = "state_filters") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        ConsoleChipRow(
                            options = RaStateFilter.entries,
                            selected = selectedStateFilter,
                            onSelected = { selectedStateFilter = it },
                            label = { stringResource(it.labelRes) },
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(5.dp))
                        MissableToggleChip(
                            active = missableOnly,
                            onToggle = { missableOnly = !missableOnly },
                        )
                    }
                }
            }

            if (filteredAchievements.isEmpty() && !showLeaderboards) {
                item(key = "empty_filtered") {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        text = stringResource(R.string.ra_not_found_title),
                        textAlign = TextAlign.Center,
                        color = colors.text3,
                        fontFamily = Manrope,
                        fontSize = 13.sp,
                    )
                }
            }

            if (primingBucket.isNotEmpty()) {
                item(key = "bucket_priming") {
                    BucketLabel(stringResource(R.string.ra_bucket_priming))
                }
                items(primingBucket, key = { "prime_${it.id}" }) { ach ->
                    WatermelonAchievementCard(
                        achievement = ach,
                        measured = measuredMap[ach.id],
                        onClick = { onAchievementSelected(ach) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    )
                }
            }

            if (unlockedBucket.isNotEmpty()) {
                item(key = "bucket_unlocked") {
                    BucketLabel(stringResource(R.string.ra_tab_unlocked))
                }
                items(unlockedBucket, key = { "unl_${it.id}" }) { ach ->
                    WatermelonAchievementCard(
                        achievement = ach,
                        measured = measuredMap[ach.id],
                        onClick = { onAchievementSelected(ach) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    )
                }
            }

            if (lockedBucket.isNotEmpty()) {
                item(key = "bucket_locked") {
                    BucketLabel(stringResource(R.string.ra_tab_locked))
                }
                items(lockedBucket, key = { "loc_${it.id}" }) { ach ->
                    WatermelonAchievementCard(
                        achievement = ach,
                        measured = measuredMap[ach.id],
                        onClick = { onAchievementSelected(ach) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    )
                }
            }

            if (showLeaderboards) {
                item(key = "bucket_leaderboards") {
                    BucketLabel(stringResource(R.string.ra_tab_leaderboards))
                }
                items(session.leaderboards, key = { "lb_${it.id}" }) { lb ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(colors.surface2)
                            .clickable {
                                selectedLb = lb
                                lbEntries = emptyList()
                                lbLoading = true
                                scope.launch {
                                    lbEntries = RetroAchievementsClient.fetchLeaderboardEntries(lb.id)
                                    lbLoading = false
                                }
                            }
                            .padding(horizontal = 13.dp, vertical = 11.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface3)
                                .border(1.dp, colors.line, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Leaderboard,
                                contentDescription = null,
                                tint = WatermelonColors.gold,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lb.title,
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (lb.description.isNotBlank()) {
                                Text(
                                    text = lb.description,
                                    color = colors.text3,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

