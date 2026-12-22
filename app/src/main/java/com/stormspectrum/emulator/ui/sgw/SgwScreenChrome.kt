package com.stormspectrum.emulator.ui.sgw

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.sgw.SgwCatalogSnapshot
import com.stormspectrum.emulator.sgw.SgwDownloadProgress
import com.stormspectrum.emulator.sgw.SgwPlatform
import com.stormspectrum.emulator.sgw.SgwReplaceResult
import com.stormspectrum.emulator.ui.common.StormBottomBackBar
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.WatermelonRowSeparator
import com.stormspectrum.emulator.ui.common.bouncingClickable
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

@Composable
internal fun SgwTopHeaderBar(
    snapshot: SgwCatalogSnapshot,
    totalCatalogCount: Int,
    downloadProgress: SgwDownloadProgress?,
    isLoading: Boolean,
    refreshRotation: Float,
    onRefresh: () -> Unit,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .stormTopSystemBarPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .stormHorizontalSafePadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.CloudDownload,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.sgw_store_title),
                    color = colors.text,
                    fontFamily = Manrope,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitleText = when {
                    downloadProgress != null -> {
                        val pct = if (downloadProgress.totalBytes > 0L) {
                            ((downloadProgress.downloadedBytes * 100L) / downloadProgress.totalBytes)
                                .toInt().coerceIn(0, 100)
                        } else null
                        if (pct != null) {
                            "${downloadProgress.statusText}: $pct% (${downloadProgress.title})"
                        } else {
                            "${downloadProgress.statusText}: ${downloadProgress.title}"
                        }
                    }
                    totalCatalogCount > 0 -> {
                        val parts = SgwPlatform.entries.mapNotNull { plat ->
                            val c = snapshot.gamesByPlatform[plat]?.size ?: 0
                            if (c > 0) "${plat.label}: $c" else null
                        }.joinToString(", ")
                        if (parts.isNotEmpty()) {
                            "${stringResource(R.string.sgw_filter_all)}: $totalCatalogCount ($parts)"
                        } else {
                            stringResource(R.string.sgw_store_subtitle)
                        }
                    }
                    else -> stringResource(R.string.sgw_store_subtitle)
                }
                Text(
                    text = subtitleText,
                    color = if (downloadProgress != null) colors.green else colors.text2,
                    fontFamily = Manrope,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .bouncingClickable(enabled = !isLoading, onClick = onRefresh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.retry),
                    tint = if (isLoading) colors.green else colors.text,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = refreshRotation },
                )
            }
        }
        WatermelonRowSeparator()
    }
}

@Composable
internal fun SgwSearchBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
) {
    val colors = watermelon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = null,
            tint = colors.green,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (searchQuery.isEmpty()) {
                Text(
                    text = stringResource(R.string.sgw_search_hint),
                    color = colors.text3,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                singleLine = true,
                textStyle = TextStyle(color = colors.text, fontSize = 13.sp),
                cursorBrush = SolidColor(colors.green),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (searchQuery.isNotEmpty()) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = null,
                tint = colors.text3,
                modifier = Modifier
                    .size(18.dp)
                    .clickable { onSearchChange("") },
            )
        }
    }
}

@Composable
internal fun SgwResultFeedbackBanner(
    result: SgwReplaceResult,
    onDismissResult: () -> Unit,
) {
    val colors = watermelon
    val bgColor = if (result.success) colors.greenDim else colors.surface2
    val borderColor = if (result.success) colors.green else colors.red
    val message = if (result.success) {
        stringResource(
            R.string.sgw_operation_success,
            result.newFileName ?: "ROM",
            result.migratedSavesCount,
            result.migratedStatesCount,
        )
    } else {
        stringResource(
            R.string.sgw_operation_failed,
            result.errorMessage ?: stringResource(R.string.sgw_http_status_fmt, result.httpStatusCode ?: 0),
        )
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            color = colors.text,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = null,
            tint = colors.text2,
            modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onDismissResult),
        )
    }
}

@Composable
internal fun SgwBottomSortBar(
    sortMode: SgwSortMode,
    hasActiveFilter: Boolean,
    shownCount: Int,
    totalCount: Int,
    onOpenSortDialog: () -> Unit,
    onResetFilters: () -> Unit,
    onBack: () -> Unit,
    showBackBar: Boolean = true,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface),
    ) {
        WatermelonRowSeparator()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .stormHorizontalSafePadding()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenSortDialog)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.FilterList,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(sortMode.labelRes),
                    color = colors.green,
                    fontFamily = Manrope,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }

            if (hasActiveFilter) {
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                        .clickable(onClick = onResetFilters)
                        .padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.sgw_reset_filters),
                        color = colors.text2,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = stringResource(
                    R.string.sgw_shown_count_fmt,
                    shownCount,
                    totalCount,
                ),
                color = colors.text2,
                fontFamily = WatermelonMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (showBackBar) {
            StormBottomBackBar(
                onBack = onBack,
                backgroundColor = colors.bg,
                showDivider = false,
                applyNavigationBarPadding = true,
            )
        }
    }
}

@Composable
internal fun SgwSortModeDialog(
    sortMode: SgwSortMode,
    onSelectSortMode: (SgwSortMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.sgw_sort_title),
        icon = Icons.Filled.Tune,
        maxWidth = 420.dp,
        maxHeightFraction = 0.72f,
    ) {
        StormDialogImmersiveEffect()
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SgwSortMode.entries.forEach { mode ->
                val selected = mode == sortMode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.greenDim else colors.surface2)
                        .border(
                            1.dp,
                            if (selected) colors.green else colors.line,
                            RoundedCornerShape(10.dp),
                        )
                        .clickable {
                            onSelectSortMode(mode)
                            onDismiss()
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(mode.labelRes),
                        color = if (selected) colors.green else colors.text,
                        fontFamily = SpaceGrotesk,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f),
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = colors.green,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
