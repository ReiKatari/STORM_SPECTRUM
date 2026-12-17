package com.stormspectrum.emulator.ui.settings

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.Theme
import com.stormspectrum.emulator.ui.theme.watermelon


@Composable
internal fun GridSelectChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.greenDim else colors.surface3)
            .border(1.5.dp, if (selected) colors.green else colors.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) colors.green else colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun themeOptionLabel(theme: Theme): String = "${theme.displayName} - ${theme.localizedSubtitle()}"

@Composable
internal fun SettingsSearchModalDialog(
    query: String,
    onQueryChange: (String) -> Unit,
    entries: List<SettingsSearchEntry>,
    onSelectEntry: (SettingsSearchEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val focusRequester = remember { FocusRequester() }
    val trimmed = query.trim()
    val filtered = remember(trimmed, entries) {
        if (trimmed.isEmpty()) {
            entries
        } else {
            entries.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.categoryTitle.contains(trimmed, ignoreCase = true)
            }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.settings_search_title),
        subtitle = stringResource(R.string.settings_search_results_count, filtered.size),
        icon = Icons.Filled.Search,
        maxWidth = 760.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.settings_search_title),
                            color = colors.text3,
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = TextStyle(
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        cursorBrush = SolidColor(colors.green),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }
                if (query.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.clear),
                        tint = colors.text2,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onQueryChange("") },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                filtered.forEach { entry ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                            .clickable { onSelectEntry(entry) }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    ) {
                        Icon(
                            imageVector = entry.icon,
                            contentDescription = null,
                            tint = colors.green,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = entry.categoryTitle,
                                color = colors.text2,
                                fontFamily = Manrope,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_roms_found),
                        color = colors.text3,
                        fontFamily = Manrope,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}

internal fun formatSafFolderLabel(
    rawUri: String,
    internalStorageLabel: String,
    sdStorageLabel: String,
): Pair<String, String> {
    val decoded = runCatching { Uri.decode(rawUri) }.getOrDefault(rawUri)
    val treePart = decoded.substringAfter("/tree/", "")
    if (treePart.isBlank()) {
        val fallback = decoded.substringAfterLast('/').ifBlank { decoded }
        return fallback to rawUri
    }
    val volume = treePart.substringBefore(':', "")
    val relPath = treePart.substringAfter(':', "").trim('/')
    val storageLabel = if (volume.equals("primary", ignoreCase = true) || volume.isEmpty()) {
        internalStorageLabel
    } else {
        "$sdStorageLabel ($volume)"
    }
    val folderName = relPath.substringAfterLast('/').ifBlank { storageLabel }
    val subtitle = if (relPath.isNotBlank()) "$storageLabel / $relPath" else storageLabel
    return folderName to subtitle
}
