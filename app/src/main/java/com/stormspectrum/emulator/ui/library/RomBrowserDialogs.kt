@file:OptIn(ExperimentalMaterialApi::class, ExperimentalFoundationApi::class)

package com.stormspectrum.emulator.ui.library

import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.foundation.ExperimentalFoundationApi

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.sgw.SgwUpdateCandidate
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.watermelon
import java.io.File


@Composable
internal fun RomContextDialog(
    rom: RomEntry,
    boxArtPath: String?,
    hasCustomCover: Boolean,
    gameUpdate: SgwUpdateCandidate? = null,
    onDismiss: () -> Unit,
    onLaunch: () -> Unit,
    onUpdateFromSgw: () -> Unit = {},
    onToggleFavorite: () -> Unit,
    onOpenDetails: () -> Unit,
    onSendSaveFile: () -> Unit,
    onImportSaveFile: () -> Unit,
    onPickCustomCover: () -> Unit,
    onClearCustomCover: () -> Unit,
    onViewCover: () -> Unit,
    onShowInfo: () -> Unit,
    onDeleteGame: () -> Unit = {},
) {
    val colors = watermelon
    val context = LocalContext.current
    val cfg = SpectrumPrefs.coreConfigState.value
    val title = rom.formattedTitle(cfg.romDisplayNameMode == 1)
    val hoursUnit = stringResource(R.string.unit_hours_short)
    val minutesUnit = stringResource(R.string.unit_minutes_short)
    val pt = formatPlayTime(rom.totalPlaySeconds, hoursUnit, minutesUnit)
    val metaLine = listOfNotNull(
        rom.platformLabel,
        rom.region.takeIf { it.isNotBlank() }?.let { RomRepository.localizedRegion(it) },
        pt.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = title,
        subtitle = metaLine,
        icon = Icons.Filled.SportsEsports,
        maxWidth = 420.dp,
        headerAction = if (!boxArtPath.isNullOrBlank()) {
            {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                        .clickable(onClick = onViewCover),
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(File(boxArtPath)).build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
        ) {
            // Group 1: Launch and Game Profile
            ContextMenuGroup(title = stringResource(R.string.v870_ctx_group_launch)) {
                ContextMenuItem(
                    icon = Icons.Filled.PlayArrow,
                    iconTint = colors.red,
                    label = stringResource(R.string.play_now),
                    subtitle = stringResource(R.string.v870_ctx_sub_launch),
                    onClick = onLaunch,
                )
                if (gameUpdate != null && !rom.isCloudSgw) {
                    ContextMenuItem(
                        icon = Icons.Filled.SystemUpdateAlt,
                        iconTint = colors.green,
                        label = stringResource(R.string.ctx_update_sgw),
                        subtitle = stringResource(R.string.sgw_reason_new_version),
                        onClick = onUpdateFromSgw,
                    )
                }
                ContextMenuItem(
                    icon = if (rom.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    iconTint = if (rom.isFavorite) WatermelonColors.favoriteStar else colors.text2,
                    label = stringResource(if (rom.isFavorite) R.string.rom_action_unfavorite else R.string.rom_action_favorite),
                    subtitle = stringResource(R.string.v870_ctx_sub_pin),
                    onClick = onToggleFavorite,
                )
                ContextMenuItem(
                    icon = Icons.Filled.Info,
                    iconTint = colors.green,
                    label = stringResource(R.string.rom_action_details),
                    subtitle = stringResource(R.string.v870_ctx_sub_config),
                    onClick = onOpenDetails,
                )
            }

            Spacer(Modifier.height(4.dp))

            // Group 2: Cover and Save Data
            ContextMenuGroup(title = stringResource(R.string.v870_ctx_group_data)) {
                ContextMenuItem(
                    icon = Icons.Filled.Share,
                    iconTint = colors.text2,
                    label = stringResource(R.string.rom_export_save),
                    subtitle = stringResource(R.string.v870_ctx_sub_backup_sav),
                    onClick = onSendSaveFile,
                )
                ContextMenuItem(
                    icon = Icons.Filled.Download,
                    iconTint = colors.text2,
                    label = stringResource(R.string.rom_import_save),
                    subtitle = stringResource(R.string.v870_ctx_sub_restore_sav),
                    onClick = onImportSaveFile,
                )
                ContextMenuItem(
                    icon = Icons.Filled.Image,
                    iconTint = colors.text2,
                    label = stringResource(R.string.rom_custom_cover_btn),
                    subtitle = stringResource(R.string.v870_ctx_sub_set_cover),
                    onClick = onPickCustomCover,
                )
                if (hasCustomCover) {
                    ContextMenuItem(
                        icon = Icons.Filled.Delete,
                        iconTint = colors.red,
                        label = stringResource(R.string.rom_clear_cover_btn),
                        subtitle = stringResource(R.string.v870_ctx_sub_reset_cover),
                        onClick = onClearCustomCover,
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Group 3: Technical Specs
            ContextMenuGroup(title = stringResource(R.string.v870_ctx_group_tech)) {
                ContextMenuItem(
                    icon = Icons.Filled.Info,
                    iconTint = colors.green,
                    label = stringResource(R.string.rom_technical_info_title),
                    subtitle = stringResource(R.string.v870_ctx_sub_tech),
                    onClick = onShowInfo,
                )
                if (!rom.isCloudSgw) {
                    ContextMenuItem(
                        icon = Icons.Filled.Delete,
                        iconTint = colors.red,
                        label = stringResource(R.string.rom_action_delete),
                        subtitle = rom.fileName,
                        onClick = onDeleteGame,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ContextMenuGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = title.uppercase(),
            color = colors.text3,
            fontFamily = SpaceGrotesk,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
        content()
    }
}

@Composable
internal fun ContextMenuItem(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = colors.text3,
                    fontFamily = Manrope,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

