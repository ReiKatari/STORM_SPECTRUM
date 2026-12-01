package com.stormspectrum.emulator.ui.romdetails

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.RomModTagExtractor
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import com.stormspectrum.emulator.ui.common.StormBoxArtAspectRatio
import com.stormspectrum.emulator.ui.common.StormColorPill
import com.stormspectrum.emulator.ui.common.StormCoverModPill
import com.stormspectrum.emulator.ui.common.StormCoverPlatformPill
import com.stormspectrum.emulator.ui.common.StormPopupImmersiveEffect
import com.stormspectrum.emulator.ui.common.bouncingClickable
import com.stormspectrum.emulator.ui.common.platformCoverPillColor
import com.stormspectrum.emulator.ui.common.rememberStormPillPalette
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
fun RomDetailsCompactTopBar(
    rom: RomEntry,
    boxArtPath: String?,
    showQuickLaunch: Boolean,
    isFavorite: Boolean = rom.isFavorite,
    onToggleFavorite: (() -> Unit)? = null,
    onLaunchRom: () -> Unit,
    onOpenCover: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val cfg = SpectrumPrefs.coreConfigState.value
    val title = rom.formattedTitle(cfg.romDisplayNameMode == 1)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.bg)
            .stormTopSystemBarPadding()
            .stormHorizontalSafePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(remember(title) { fallbackCoverGradient(title) })
                    .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenCover),
                contentAlignment = Alignment.Center,
            ) {
                if (!boxArtPath.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(File(boxArtPath)).size(160, 160).build(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = rom.platformLabel,
                        color = Color.White,
                        fontFamily = WatermelonMono,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = rom.platformLabel,
                        color = colors.green,
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text("•", color = colors.text3, fontSize = 10.sp)
                    Text(
                        text = rom.fileExtension,
                        color = colors.text3,
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                    )
                }
            }

            if (onToggleFavorite != null) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = stringResource(R.string.filter_favorites),
                        tint = if (isFavorite) WatermelonColors.favoriteStar else colors.text2,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
            }

            if (showQuickLaunch) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.red)
                        .bouncingClickable(onClick = onLaunchRom)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.play),
                        color = Color.White,
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))
    }
}

@Composable
fun RomOverviewTab(
    rom: RomEntry,
    boxArtPath: String?,
    installedMeta: SgwInstalledMeta?,
    hasSaveFile: Boolean,
    isLandscape: Boolean,
    initialFocusRequester: FocusRequester,
    onLaunchRom: () -> Unit,
    onOpenQuickControls: () -> Unit,
    onSendSaveFile: () -> Unit,
    onImportSaveFile: () -> Unit,
    onOpenCover: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HeroShowcaseCard(
                    rom = rom,
                    boxArtPath = boxArtPath,
                    installedMeta = installedMeta,
                    coverWidth = 104.dp,
                    onOpenCover = onOpenCover,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1.05f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OverviewActionDeck(
                    initialFocusRequester = initialFocusRequester,
                    onLaunchRom = onLaunchRom,
                    onOpenQuickControls = onOpenQuickControls,
                    onSendSaveFile = onSendSaveFile,
                    onImportSaveFile = onImportSaveFile,
                    onOpenCover = onOpenCover,
                )
                RomTechPassportCard(
                    rom = rom,
                    hasSaveFile = hasSaveFile,
                    onOpenCover = onOpenCover,
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HeroShowcaseCard(
                rom = rom,
                boxArtPath = boxArtPath,
                installedMeta = installedMeta,
                coverWidth = 118.dp,
                onOpenCover = onOpenCover,
            )
            OverviewActionDeck(
                initialFocusRequester = initialFocusRequester,
                onLaunchRom = onLaunchRom,
                onOpenQuickControls = onOpenQuickControls,
                onSendSaveFile = onSendSaveFile,
                onImportSaveFile = onImportSaveFile,
                onOpenCover = onOpenCover,
            )
            RomTechPassportCard(
                rom = rom,
                hasSaveFile = hasSaveFile,
                onOpenCover = onOpenCover,
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroShowcaseCard(
    rom: RomEntry,
    boxArtPath: String?,
    installedMeta: SgwInstalledMeta?,
    coverWidth: Dp,
    onOpenCover: () -> Unit,
) {
    val colors = watermelon
    val pillPalette = rememberStormPillPalette()
    val context = LocalContext.current
    val cfg = SpectrumPrefs.coreConfigState.value
    val title = rom.formattedTitle(cfg.romDisplayNameMode == 1)
    val modTag = remember(rom) { RomModTagExtractor.primaryModTag(rom) }
    val localizedRegion = remember(rom.region, context) {
        RomRepository.localizeRegion(rom.region).ifBlank { rom.region }
    }
    val playTimeLabel = remember(rom.totalPlaySeconds) {
        formatOverviewPlayTime(rom.totalPlaySeconds, context)
    }

    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, colors.line, shape),
    ) {
        Box(modifier = Modifier.matchParentSize()) {
            if (!boxArtPath.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(File(boxArtPath)).size(480, 480).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.78f,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(remember(title) { fallbackCoverGradient(title) }),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x66090C12), Color(0xCC090C12), Color(0xEE090C12)),
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .width(coverWidth)
                    .aspectRatio(StormBoxArtAspectRatio)
                    .shadow(12.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(remember(title) { fallbackCoverGradient(title) })
                    .clickable(onClick = onOpenCover),
                contentAlignment = Alignment.Center,
            ) {
                if (!boxArtPath.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(File(boxArtPath)).size(480, 480).build(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = rom.platformLabel,
                        color = Color.White.copy(alpha = 0.78f),
                        fontFamily = SpaceGrotesk,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                    )
                }
                ScanlinesOverlay()
            }

            Spacer(Modifier.height(14.dp))

            Text(
                text = title,
                color = Color.White,
                fontFamily = SpaceGrotesk,
                fontSize = 19.sp,
                lineHeight = 23.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.95f),
            )

            Spacer(Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                StormCoverPlatformPill(
                    text = rom.platformLabel,
                    accent = platformCoverPillColor(rom.systemId),
                )
                if (localizedRegion.isNotBlank()) {
                    StormColorPill(
                        text = localizedRegion,
                        bg = Color(0x30FFFFFF),
                        textColor = Color.White,
                        borderColor = Color(0x3DFFFFFF),
                        fontSize = 10.sp,
                    )
                }
                if (!modTag.isNullOrBlank()) {
                    StormCoverModPill(text = modTag)
                }
                if (installedMeta?.isTranslated == true) {
                    StormColorPill(
                        text = stringResource(R.string.sgw_badge_rus),
                        bg = pillPalette.emeraldBg,
                        textColor = pillPalette.emeraldText,
                        fontSize = 10.sp,
                        mono = true,
                    )
                }
                if (playTimeLabel.isNotBlank()) {
                    StormColorPill(
                        text = "${stringResource(R.string.rom_info_play_time_label)}: $playTimeLabel",
                        bg = Color(0x28FFFFFF),
                        textColor = Color(0xFFE5E7EB),
                        borderColor = Color(0x33FFFFFF),
                        fontSize = 10.sp,
                    )
                }
            }

            if (rom.fileName != title) {
                Text(
                    text = rom.fileName,
                    color = Color(0xB8E5E7EB),
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun OverviewActionDeck(
    initialFocusRequester: FocusRequester,
    onLaunchRom: () -> Unit,
    onOpenQuickControls: () -> Unit,
    onSendSaveFile: () -> Unit,
    onImportSaveFile: () -> Unit,
    onOpenCover: () -> Unit,
) {
    val colors = watermelon
    var savesExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val playInteraction = remember { MutableInteractionSource() }
        val playFocused by playInteraction.collectIsFocusedAsState()
        val playShape = RoundedCornerShape(13.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .shadow(if (playFocused) 16.dp else 8.dp, playShape, spotColor = colors.redGlow)
                .clip(playShape)
                .background(colors.red)
                .focusRequester(initialFocusRequester)
                .clickable(interactionSource = playInteraction, indication = null, onClick = onLaunchRom),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(9.dp))
            Text(
                text = stringResource(R.string.play).uppercase(),
                color = Color.White,
                fontFamily = SpaceGrotesk,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(modifier = Modifier.weight(1f)) {
                QuickActionTile(
                    icon = Icons.Filled.Save,
                    iconTint = colors.green,
                    label = stringResource(R.string.v870_rom_header_saves_label),
                    onClick = { savesExpanded = true },
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownMenu(
                    expanded = savesExpanded,
                    onDismissRequest = { savesExpanded = false },
                ) {
                    StormPopupImmersiveEffect()
                    DropdownMenuItem(onClick = { savesExpanded = false; onSendSaveFile() }) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.rom_action_send_save_file))
                    }
                    DropdownMenuItem(onClick = { savesExpanded = false; onImportSaveFile() }) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.rom_action_import_save_file))
                    }
                }
            }

            QuickActionTile(
                icon = Icons.Filled.Tune,
                iconTint = colors.text,
                label = stringResource(R.string.rom_details_configuration_tab),
                onClick = onOpenQuickControls,
                modifier = Modifier.weight(1f),
            )

            QuickActionTile(
                icon = Icons.Filled.Image,
                iconTint = colors.text,
                label = stringResource(R.string.v870_rom_header_cover_label),
                onClick = onOpenCover,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(colors.surface)
            .border(
                width = if (isFocused) 1.5.dp else 1.dp,
                color = if (isFocused) colors.green else colors.line,
                shape = shape,
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RomTechPassportCard(
    rom: RomEntry,
    hasSaveFile: Boolean,
    onOpenCover: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(true) }
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    val lastPlayed = remember(rom.lastPlayedEpochMs) {
        if (rom.lastPlayedEpochMs > 0L) dateFormat.format(Date(rom.lastPlayedEpochMs))
        else context.getString(R.string.rom_info_never_played)
    }

    val formattedSize = if (rom.romSize <= 0L) {
        "-"
    } else {
        val mb = rom.romSize / (1024.0 * 1024.0)
        if (mb >= 1.0) stringResource(R.string.unit_mb_fmt, mb)
        else stringResource(R.string.unit_kb_fmt, rom.romSize / 1024.0)
    }
    val crcHex = remember(rom.crc32) {
        if (rom.crc32 != 0L) rom.crc32.toString(16).uppercase(Locale.ROOT).padStart(8, '0') else "-"
    }
    val mediaKindLabel = remember(rom) {
        when {
            rom.isTapeMedia -> "Tape Image"
            rom.isDiskMedia -> "Floppy Disk"
            rom.isSnapshotMedia -> "Memory Snapshot"
            else -> "ROM / Cartridge"
        }
    }
    val effectiveSubmodelId = if (rom.submodelOverride != NativeCore.MODEL_AUTO) {
        rom.submodelOverride
    } else {
        rom.spectrumSystem.defaultSubmodel
    }
    val submodelLabel = remember(rom.systemId, effectiveSubmodelId) {
        rom.spectrumSystem.findSubmodel(effectiveSubmodelId).label
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surface)
            .border(1.dp, colors.line, RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(colors.green),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.v870_rom_header_passport),
                color = colors.text2,
                fontFamily = SpaceGrotesk,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.text3,
                modifier = Modifier.size(18.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    RomInfoChip(stringResource(R.string.v870_rom_header_platform), rom.spectrumSystem.label, Modifier.weight(1f))
                    RomInfoChip(stringResource(R.string.v870_rom_header_format), rom.fileExtension, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    RomInfoChip(
                        stringResource(R.string.rom_info_system),
                        submodelLabel,
                        Modifier.weight(1f),
                        accentValue = rom.submodelOverride != NativeCore.MODEL_AUTO,
                    )
                    RomInfoChip(
                        stringResource(R.string.v870_rom_header_sav_status),
                        stringResource(if (hasSaveFile) R.string.v870_rom_header_sav_found else R.string.v870_rom_header_sav_none),
                        Modifier.weight(1f),
                        accentValue = hasSaveFile,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    RomInfoChip(stringResource(R.string.info_size), formattedSize, Modifier.weight(1f))
                    RomInfoChip("CRC32", crcHex, Modifier.weight(1f))
                }

                PassportTextRow(stringResource(R.string.rom_info_engine_label), "STORM CORE · STORM COMPILER")
                PassportTextRow(stringResource(R.string.rom_info_hardware_label), mediaKindLabel)
                PassportTextRow(stringResource(R.string.rom_info_last_played_label), lastPlayed)
                PassportTextRow(stringResource(R.string.info_filename), rom.fileName)
                if (rom.md5.isNotBlank()) {
                    PassportTextRow("MD5", rom.md5.uppercase(Locale.ROOT), mono = true)
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenCover)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.v870_rom_header_view_cover),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun RomInfoChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accentValue: Boolean = false,
) {
    val colors = watermelon
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (accentValue) colors.green.copy(alpha = 0.10f) else colors.surface2)
            .border(1.dp, if (accentValue) colors.green.copy(alpha = 0.45f) else colors.line, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label.uppercase(Locale.ROOT),
            color = colors.text3,
            fontFamily = SpaceGrotesk,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = if (accentValue) colors.green else colors.text,
            fontFamily = WatermelonMono,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PassportTextRow(
    label: String,
    value: String,
    mono: Boolean = false,
) {
    val colors = watermelon
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            color = colors.text3,
            fontFamily = SpaceGrotesk,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = value,
            color = colors.text2,
            fontFamily = if (mono) WatermelonMono else Manrope,
            fontSize = if (mono) 10.5.sp else 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ScanlinesOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val step = 4.dp.toPx()
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = Color.Black.copy(alpha = 0.14f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
            )
            y += step
        }
    }
}

private fun fallbackCoverGradient(seed: String): Brush {
    val palettes = listOf(
        listOf(Color(0xFF134E4A), Color(0xFF0F172A)),
        listOf(Color(0xFF312E81), Color(0xFF0F172A)),
        listOf(Color(0xFF701A75), Color(0xFF111827)),
        listOf(Color(0xFF7C2D12), Color(0xFF0F172A)),
        listOf(Color(0xFF1E3A8A), Color(0xFF090D16)),
        listOf(Color(0xFF065F46), Color(0xFF0B1120)),
    )
    val idx = abs(seed.hashCode()) % palettes.size
    return Brush.linearGradient(palettes[idx])
}

private fun formatOverviewPlayTime(totalSeconds: Long, context: android.content.Context): String {
    if (totalSeconds <= 0L) return ""
    val mins = (totalSeconds / 60L).toInt()
    val hours = mins / 60
    val remMins = mins % 60
    return if (hours > 0) {
        "${hours}${context.getString(R.string.unit_hours_short)} ${remMins}${context.getString(R.string.unit_minutes_short)}"
    } else {
        "${mins.coerceAtLeast(1)}${context.getString(R.string.unit_minutes_short)}"
    }
}
