@file:OptIn(ExperimentalMaterialApi::class, ExperimentalFoundationApi::class)

package com.stormspectrum.emulator.ui.library

import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.foundation.ExperimentalFoundationApi

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.platformCoverPillColor
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


internal enum class PlayerStatsTab {
    OVERVIEW,
    ANALYTICS,
    BY_GAME,
}


@Composable
internal fun PlayerStatsDialog(
    roms: List<RomEntry>,
    boxArtMap: Map<String, String>,
    onDismiss: () -> Unit,
) {
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.menu_player_stats),
        subtitle = stringResource(R.string.library_count_fmt, roms.size),
        icon = Icons.Filled.BarChart,
        maxWidth = 840.dp,
        maxHeightFraction = 0.86f,
    ) {
        PlayerStatsBodyContent(
            roms = roms,
            boxArtMap = boxArtMap,
            modifier = Modifier.weight(1f, fill = false).fillMaxWidth(),
        )
    }
}

@Composable
fun PlayerStatsBodyContent(
    roms: List<RomEntry>,
    boxArtMap: Map<String, String>,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val cfg = SpectrumPrefs.coreConfigState.value
    val useHeaderTitle = cfg.romDisplayNameMode == 1
    var activeTab by remember { mutableStateOf(PlayerStatsTab.OVERVIEW) }

    val totalGames = roms.size
    val favoriteCount = roms.count { it.isFavorite }
    val playedGames = roms.count { it.totalPlaySeconds > 0L || it.lastPlayedEpochMs > 0L }
    val totalSeconds = roms.sumOf { it.totalPlaySeconds.coerceAtLeast(0L) }
    val hoursUnit = stringResource(R.string.unit_hours_short)
    val minutesUnit = stringResource(R.string.unit_minutes_short)
    val formattedPlayTime = formatPlayTime(totalSeconds, hoursUnit, minutesUnit).ifBlank { "0$minutesUnit" }

    val systemRows = SpectrumSystem.entries.map { sys ->
        Triple(sys.label, sys.sysId, roms.filter { it.systemId == sys.sysId })
    }
    val sortedByPlayTime = remember(roms, useHeaderTitle) {
        roms.sortedWith(
            compareByDescending<RomEntry> { it.totalPlaySeconds }
                .thenByDescending { it.lastPlayedEpochMs }
                .thenBy { it.formattedTitle(useHeaderTitle).lowercase() },
        )
    }
    val topPlayedRoms = remember(sortedByPlayTime) {
        sortedByPlayTime.filter { it.totalPlaySeconds > 0L }.take(7)
    }
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatsTabChip(
                label = stringResource(R.string.tab_overview),
                selected = activeTab == PlayerStatsTab.OVERVIEW,
                onClick = { activeTab = PlayerStatsTab.OVERVIEW },
                modifier = Modifier.weight(1f),
            )
            StatsTabChip(
                label = stringResource(R.string.stats_tab_analytics),
                selected = activeTab == PlayerStatsTab.ANALYTICS,
                onClick = { activeTab = PlayerStatsTab.ANALYTICS },
                modifier = Modifier.weight(1f),
            )
            StatsTabChip(
                label = stringResource(R.string.stats_tab_by_game),
                selected = activeTab == PlayerStatsTab.BY_GAME,
                onClick = { activeTab = PlayerStatsTab.BY_GAME },
                modifier = Modifier.weight(1f),
            )
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (activeTab) {
                PlayerStatsTab.OVERVIEW -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatsKpiTile(
                            icon = Icons.Filled.SportsEsports,
                            label = stringResource(R.string.stats_total_games),
                            value = totalGames.toString(),
                            accent = colors.green,
                            modifier = Modifier.weight(1f),
                        )
                        StatsKpiTile(
                            icon = Icons.Filled.Schedule,
                            label = stringResource(R.string.stats_total_playtime),
                            value = formattedPlayTime,
                            accent = colors.red,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatsKpiTile(
                            icon = Icons.Filled.Star,
                            label = stringResource(R.string.stats_favorites),
                            value = favoriteCount.toString(),
                            accent = WatermelonColors.favoriteStar,
                            modifier = Modifier.weight(1f),
                        )
                        StatsKpiTile(
                            icon = Icons.Filled.PlayArrow,
                            label = stringResource(R.string.stats_played_games),
                            value = "$playedGames / $totalGames",
                            accent = colors.green,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.stats_systems),
                            color = colors.green,
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        val maxCount = systemRows.maxOfOrNull { it.third.size }?.coerceAtLeast(1) ?: 1
                        systemRows.forEach { (label, sysId, list) ->
                            val pillColor = platformCoverPillColor(sysId)
                            val sysSec = list.sumOf { it.totalPlaySeconds.coerceAtLeast(0L) }
                            val sysPt = formatPlayTime(sysSec, hoursUnit, minutesUnit)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = label,
                                        color = colors.text,
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = if (sysPt.isNotBlank()) "${list.size} · $sysPt" else "${list.size}",
                                        color = colors.text2,
                                        fontFamily = WatermelonMono,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(colors.surface3),
                                ) {
                                    val frac = if (list.isEmpty()) 0f else (list.size.toFloat() / maxCount.toFloat()).coerceIn(0.05f, 1f)
                                    if (frac > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(frac)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(pillColor),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PlayerStatsTab.ANALYTICS -> {
                    val chartItems = if (topPlayedRoms.isNotEmpty()) {
                        topPlayedRoms.map { rom ->
                            rom.formattedTitle(useHeaderTitle) to rom.totalPlaySeconds.coerceAtLeast(0L)
                        }
                    } else {
                        systemRows.map { (label, _, list) ->
                            label to list.size.toLong()
                        }
                    }
                    val chartIsPlaytime = topPlayedRoms.isNotEmpty()
                    val maxBarVal = (chartItems.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(1L)
                    var selectedBarIdx by remember(activeTab, chartItems) { mutableIntStateOf(-1) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.BarChart,
                                contentDescription = null,
                                tint = colors.green,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(if (chartIsPlaytime) R.string.stats_most_played else R.string.stats_systems),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        if (selectedBarIdx in chartItems.indices) {
                            Spacer(Modifier.height(8.dp))
                            val (selName, selVal) = chartItems[selectedBarIdx]
                            val selFormatted = if (chartIsPlaytime) {
                                formatPlayTime(selVal, hoursUnit, minutesUnit).ifBlank { "0$minutesUnit" }
                            } else {
                                stringResource(R.string.library_count_fmt, selVal.toInt())
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.greenDim)
                                    .border(1.dp, colors.green.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = selName,
                                    color = colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = selFormatted,
                                    color = colors.green,
                                    fontFamily = WatermelonMono,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        val barColor = colors.green
                        val gridLineColor = colors.line.copy(alpha = 0.45f)
                        val emptyBarColor = colors.surface3
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .pointerInput(chartItems) {
                                    detectTapGestures { offset ->
                                        if (chartItems.isNotEmpty()) {
                                            val stepX = size.width.toFloat() / chartItems.size.toFloat()
                                            val idx = (offset.x / stepX).toInt().coerceIn(0, chartItems.size - 1)
                                            selectedBarIdx = if (selectedBarIdx == idx) -1 else idx
                                        }
                                    }
                                },
                        ) {
                            val topPad = 8.dp.toPx()
                            val bottomPad = 8.dp.toPx()
                            val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                            for (step in 0..3) {
                                val y = topPad + (chartH * step / 3f)
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                )
                            }
                            if (chartItems.isEmpty()) return@Canvas
                            val stepX = size.width / chartItems.size.toFloat()
                            val barW = (stepX * 0.58f).coerceIn(8.dp.toPx(), 30.dp.toPx())
                            chartItems.forEachIndexed { i, (_, rawVal) ->
                                val cx = (i + 0.5f) * stepX
                                val ratio = (rawVal.toFloat() / maxBarVal.toFloat()).coerceIn(0.05f, 1f)
                                val barH = ratio * chartH
                                val top = size.height - bottomPad - barH
                                val isSel = i == selectedBarIdx
                                val brush = if (rawVal > 0L) {
                                    Brush.verticalGradient(
                                        listOf(barColor, barColor.copy(alpha = if (isSel) 0.95f else 0.45f)),
                                        startY = top,
                                        endY = size.height - bottomPad,
                                    )
                                } else {
                                    SolidColor(emptyBarColor)
                                }
                                drawRoundRect(
                                    brush = brush,
                                    topLeft = Offset(cx - barW / 2f, top),
                                    size = Size(barW, barH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                                )
                            }
                        }
                    }
                }

                PlayerStatsTab.BY_GAME -> {
                    if (sortedByPlayTime.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(stringResource(R.string.no_roms_found), color = colors.text3)
                        }
                    } else {
                        val maxSec = sortedByPlayTime.firstOrNull()?.totalPlaySeconds?.coerceAtLeast(1L) ?: 1L
                        sortedByPlayTime.forEach { rom ->
                            val title = rom.formattedTitle(useHeaderTitle)
                            val pt = formatPlayTime(rom.totalPlaySeconds, hoursUnit, minutesUnit).ifBlank { "0$minutesUnit" }
                            val shareFrac = if (rom.totalPlaySeconds > 0L) {
                                (rom.totalPlaySeconds.toFloat() / maxSec.toFloat()).coerceIn(0.05f, 1f)
                            } else {
                                0f
                            }
                            val artPath = boxArtMap[rom.uriString]
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                                    .padding(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 44.dp, height = 40.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(remember(title) { fallbackGradient(title) }),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (!artPath.isNullOrBlank()) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context).data(File(artPath)).size(120, 120).build(),
                                            contentDescription = title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Text(
                                            text = rom.platformLabel,
                                            color = Color.White,
                                            fontFamily = WatermelonMono,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = title,
                                            color = colors.text,
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        PlatformBadge(systemId = rom.systemId, label = rom.platformLabel, fontSize = 8.sp)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.5.dp)
                                            .clip(RoundedCornerShape(2.5.dp))
                                            .background(colors.surface3),
                                    ) {
                                        if (shareFrac > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(shareFrac)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(2.5.dp))
                                                    .background(colors.green),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = pt,
                                            color = colors.green,
                                            fontFamily = WatermelonMono,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = if (rom.lastPlayedEpochMs > 0L) dateFormat.format(Date(rom.lastPlayedEpochMs)) else stringResource(R.string.rom_info_never_played),
                                            color = colors.text3,
                                            fontFamily = WatermelonMono,
                                            fontSize = 9.sp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun StatsTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val onAccent = if (colors.green.luminance() > 0.5f) Color(0xFF0A0A0F) else Color.White
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.green else colors.surface2)
            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) onAccent else colors.text2,
            fontFamily = SpaceGrotesk,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun StatsKpiTile(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(13.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(13.dp))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                color = colors.text3,
                fontFamily = SpaceGrotesk,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            color = colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

