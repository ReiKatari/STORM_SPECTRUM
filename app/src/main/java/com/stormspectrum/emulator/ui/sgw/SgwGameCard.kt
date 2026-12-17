package com.stormspectrum.emulator.ui.sgw

import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.model.RomModTagExtractor
import com.stormspectrum.emulator.sgw.SgwEntryStatus
import com.stormspectrum.emulator.sgw.SgwGameEntry
import com.stormspectrum.emulator.sgw.SgwPlatform
import com.stormspectrum.emulator.sgw.SgwUpdateCandidate
import com.stormspectrum.emulator.sgw.SgwUpdateReason
import com.stormspectrum.emulator.sgw.SgwVersionMatcher
import com.stormspectrum.emulator.ui.common.StormBoxArtAspectRatio
import com.stormspectrum.emulator.ui.common.StormColorPill
import com.stormspectrum.emulator.ui.common.StormCoverModPill
import com.stormspectrum.emulator.ui.common.StormPillPalette
import com.stormspectrum.emulator.ui.common.bouncingClickable
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SgwGameCard(
    entry: SgwGameEntry,
    installStatus: SgwEntryStatus,
    updateCandidate: SgwUpdateCandidate?,
    isSelected: Boolean,
    highlighted: Boolean,
    downloadingThis: Boolean,
    busy: Boolean,
    pills: StormPillPalette,
    imageLoader: ImageLoader,
    coverFile: File?,
    onResolveCover: () -> Unit,
    onSelect: () -> Unit,
    onActionClick: () -> Unit,
    platformPill: @Composable (SgwPlatform) -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current

    val cleanVersion = SgwVersionMatcher.stripVersionPrefix(entry.version).ifBlank { "1.0" }
    val cleanTransVer = entry.translationVersion?.let(SgwVersionMatcher::stripVersionPrefix).orEmpty()
    val localVerClean = updateCandidate?.localVersion?.let(SgwVersionMatcher::stripVersionPrefix)?.ifBlank { null }
    val remoteVerClean = SgwVersionMatcher.effectiveVersion(entry).ifBlank { "1.0" }

    val borderWidth = if (isSelected || highlighted) 1.7.dp else 1.dp
    val borderColor = when {
        isSelected || highlighted -> colors.green
        installStatus == SgwEntryStatus.UPDATE_AVAILABLE -> colors.green.copy(alpha = 0.65f)
        else -> colors.line
    }

    val modTag = remember(entry.fileName, entry.title) {
        RomModTagExtractor.extractModTags(entry.fileName, entry.title).firstOrNull()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) colors.greenDim else colors.surface)
            .border(borderWidth, borderColor, RoundedCornerShape(10.dp))
            .clickable { onSelect() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Region-matched Box Art + Mod corner pill
        Box(
            modifier = Modifier
                .width(64.dp)
                .aspectRatio(StormBoxArtAspectRatio),
        ) {
            SgwEntryCoverBox(
                entry = entry,
                imageLoader = imageLoader,
                coverFile = coverFile,
                onResolveCover = onResolveCover,
                isUpdate = installStatus == SgwEntryStatus.UPDATE_AVAILABLE,
                modifier = Modifier.fillMaxSize(),
            )
            if (!modTag.isNullOrBlank()) {
                StormCoverModPill(
                    text = modTag,
                    compact = true,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(3.dp),
                )
            }
        }

        Spacer(Modifier.width(11.dp))

        // Middle: Title + Row 1 Color Pills + Row 2 Color Pills + Update Reason + Monospace ID
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = entry.title,
                color = colors.text,
                fontFamily = Manrope,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                lineHeight = 16.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            // Row 1: Full Platform Name, Version, Translation Version / CodeName, File Size
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                platformPill(entry.platform)
                val versionBadgeText = if (updateCandidate != null && !localVerClean.isNullOrBlank()) {
                    "$localVerClean -> $remoteVerClean"
                } else {
                    cleanVersion
                }
                StormColorPill(
                    text = versionBadgeText,
                    bg = pills.cyanBg,
                    textColor = pills.cyanText,
                    fontSize = 9.5.sp,
                    mono = true,
                )

                if (cleanTransVer.isNotBlank()) {
                    StormColorPill(
                        text = stringResource(R.string.sgw_translation_ver_short, cleanTransVer),
                        bg = pills.purpleBg,
                        textColor = pills.purpleText,
                        fontSize = 9.5.sp,
                    )
                } else if (!entry.codeName.isNullOrBlank()) {
                    StormColorPill(
                        text = entry.codeName,
                        bg = pills.purpleBg,
                        textColor = pills.purpleText,
                        fontSize = 9.5.sp,
                        mono = true,
                    )
                }

                if (entry.fileSizeBytes > 0L) {
                    StormColorPill(
                        text = Formatter.formatShortFileSize(context, entry.fileSizeBytes),
                        bg = pills.amberBg,
                        textColor = pills.amberText,
                        fontSize = 9.5.sp,
                    )
                }
            }

            // Row 2: Region, Translator, Translation Type & Progress
            val hasRow2 = entry.regions.isNotEmpty() ||
                !entry.translatorTeam.isNullOrBlank() ||
                !entry.translationType.isNullOrBlank() ||
                entry.translationProgress != null

            if (hasRow2) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (entry.regions.isNotEmpty()) {
                        StormColorPill(
                            text = entry.regions.map { RomRepository.localizedRegion(it) }.distinct().joinToString(", "),
                            bg = pills.blueBg,
                            textColor = pills.blueText,
                            fontSize = 9.5.sp,
                        )
                    }
                    if (!entry.translatorTeam.isNullOrBlank()) {
                        StormColorPill(
                            text = entry.translatorTeam,
                            bg = pills.emeraldBg,
                            textColor = if (entry.isStormTeam) pills.stormTeamText else pills.emeraldText,
                            fontSize = 9.5.sp,
                        )
                    }
                    val typePart = entry.translationType?.takeIf { it.isNotBlank() }?.let { formatTranslationType(it) }
                    val progPart = entry.translationProgress?.let { "$it%" }
                    val typeProgText = listOfNotNull(typePart, progPart).joinToString(" ")
                    if (typeProgText.isNotBlank()) {
                        StormColorPill(
                            text = typeProgText,
                            bg = pills.purpleBg,
                            textColor = pills.purpleText,
                            fontSize = 9.5.sp,
                        )
                    }
                }
            }

            if (updateCandidate != null) {
                val reasonText = when (updateCandidate.updateReason) {
                    SgwUpdateReason.RUSSIAN_TRANSLATION_AVAILABLE -> stringResource(R.string.sgw_reason_rus_available)
                    SgwUpdateReason.TRANSLATION_UPDATE -> stringResource(R.string.sgw_reason_trans_update)
                    SgwUpdateReason.NEWER_VERSION -> stringResource(R.string.sgw_reason_new_version)
                }
                Text(
                    text = reasonText,
                    color = pills.emeraldText,
                    fontFamily = Manrope,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            val serialLine = listOfNotNull(
                entry.serialId?.takeIf { it.isNotBlank() },
                entry.codeName?.takeIf { it.isNotBlank() && it != entry.serialId },
            ).distinct().joinToString(" \u00B7 ")
            if (serialLine.isNotBlank()) {
                Text(
                    text = serialLine,
                    color = colors.text3,
                    fontFamily = WatermelonMono,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Right: Compact Action Pill (100% STORM DS style - Installed is non-clickable)
        when {
            downloadingThis -> {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 82.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(pills.amberBg)
                        .border(1.dp, pills.amberText.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.sgw_downloading_short),
                        color = pills.amberText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }
            installStatus == SgwEntryStatus.UPDATE_AVAILABLE -> {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 82.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (busy) colors.surface3 else colors.green)
                        .bouncingClickable(enabled = !busy, onClick = onActionClick)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.sgw_update_replace_action),
                        color = Color(0xFF07131A),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }
            installStatus == SgwEntryStatus.INSTALLED -> {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 82.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(pills.emeraldBg)
                        .border(1.dp, pills.emeraldText.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.sgw_status_installed),
                        color = pills.emeraldText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        maxLines = 1,
                    )
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 82.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (busy) colors.surface3 else colors.red)
                        .bouncingClickable(enabled = !busy, onClick = onActionClick)
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.sgw_download_action),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
