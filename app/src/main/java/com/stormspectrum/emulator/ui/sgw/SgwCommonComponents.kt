package com.stormspectrum.emulator.ui.sgw

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.sgw.SgwDownloadProgress
import com.stormspectrum.emulator.sgw.SgwGameEntry
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.io.File
import java.util.Locale

@Composable
internal fun SgwDetailsPlaceholderCard(modifier: Modifier = Modifier) {
    val colors = watermelon
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.CloudDownload,
            contentDescription = null,
            tint = colors.green.copy(alpha = 0.7f),
            modifier = Modifier.size(34.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.sgw_select_game_hint),
            color = colors.text2,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun SgwInlineDownloadProgress(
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
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface2)
            .border(1.dp, colors.green, RoundedCornerShape(8.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${downloadProgress.statusText} ($dlStr$totStr)",
                color = colors.green,
                fontFamily = WatermelonMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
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
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        } else {
            LinearProgressIndicator(
                color = colors.green,
                backgroundColor = colors.surface3,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
        }
    }
}

@Composable
internal fun SgwEntryCoverBox(
    entry: SgwGameEntry,
    imageLoader: ImageLoader,
    coverFile: File?,
    onResolveCover: () -> Unit,
    isUpdate: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val remoteUrl = entry.coverUrl?.takeIf { it.isNotBlank() }
    var remoteFailed by remember(entry.entryKey, remoteUrl) { mutableStateOf(false) }

    LaunchedEffect(entry.entryKey, remoteUrl, remoteFailed) {
        if (remoteUrl == null || remoteFailed) {
            onResolveCover()
        }
    }

    val modelData: Any? = when {
        coverFile != null && coverFile.exists() && coverFile.length() > 128L -> coverFile
        remoteUrl != null && !remoteFailed -> remoteUrl
        else -> null
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (modelData != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(modelData)
                    .crossfade(true)
                    .build(),
                imageLoader = imageLoader,
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                onError = {
                    if (modelData == remoteUrl) {
                        remoteFailed = true
                    }
                    if (coverFile == null) {
                        onResolveCover()
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val fallbackIcon = when {
                isUpdate -> Icons.Filled.SystemUpdateAlt
                entry.hasTranslation -> Icons.Filled.Language
                else -> Icons.Filled.CloudDownload
            }
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = if (isUpdate || entry.isStormTeam) colors.green else colors.text3,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
internal fun SgwEmptyState(
    text: String,
    showRetry: Boolean,
    onRetry: () -> Unit,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.CloudDownload,
            contentDescription = null,
            tint = colors.text3,
            modifier = Modifier.size(40.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = text,
            color = colors.text2,
            fontSize = 13.5.sp,
            textAlign = TextAlign.Center,
        )
        if (showRetry) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.greenDim)
                    .border(1.dp, colors.green, RoundedCornerShape(10.dp))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(
                    text = stringResource(R.string.retry),
                    color = colors.green,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
internal fun formatTranslationType(raw: String): String {
    val normalized = raw.trim().uppercase(Locale.ROOT).replace('-', '_').replace(' ', '_')
    return when (normalized) {
        "TEXT_AND_TEXTURES" -> stringResource(R.string.sgw_trans_type_text_and_textures)
        "TEXT_ONLY", "TEXT" -> stringResource(R.string.sgw_trans_type_text_only)
        "TEXT_AND_VOICE" -> stringResource(R.string.sgw_trans_type_text_and_voice)
        "FULL", "TEXT_TEXTURES_VOICE" -> stringResource(R.string.sgw_trans_type_full)
        "VOICE", "VOICE_ONLY" -> stringResource(R.string.sgw_trans_type_voice)
        "SUBTITLES" -> stringResource(R.string.sgw_trans_type_subtitles)
        else -> {
            val locale = Locale.getDefault()
            raw.trim()
                .replace('_', ' ')
                .lowercase(locale)
                .split(Regex("""\s+"""))
                .filter { it.isNotBlank() }
                .joinToString(" ") { word ->
                    word.replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
                    }
                }
        }
    }
}
