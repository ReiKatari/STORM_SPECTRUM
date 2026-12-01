package com.stormspectrum.emulator.ui.library

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdateAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.RomModTagExtractor
import com.stormspectrum.emulator.sgw.SgwUpdateCandidate
import com.stormspectrum.emulator.ui.common.StormBoxArtAspectRatio
import com.stormspectrum.emulator.ui.common.StormColorPill
import com.stormspectrum.emulator.ui.common.StormCoverModPill
import com.stormspectrum.emulator.ui.common.StormCoverPlatformPill
import com.stormspectrum.emulator.ui.common.platformCoverPillColor
import com.stormspectrum.emulator.ui.common.rememberStormPillPalette
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.io.File

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RomGridCard(
    rom: RomEntry,
    boxArtPath: String?,
    hasSaves: Boolean,
    hasRa: Boolean,
    updateCandidate: SgwUpdateCandidate?,
    onPlay: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val context = LocalContext.current
    val cfg = SpectrumPrefs.coreConfigState.value
    val palette = rememberStormPillPalette()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "rom_card_scale",
    )

    val modTags = remember(rom) { RomModTagExtractor.extractModTags(rom.fileName, rom.customName) }
    val platformColor = platformCoverPillColor(rom.systemId)

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .border(1.dp, colors.line, RoundedCornerShape(14.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onPlay,
                onLongClick = onOpenDetails,
            ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(StormBoxArtAspectRatio)
                .background(
                    Brush.linearGradient(
                        listOf(platformColor.copy(alpha = 0.25f), colors.surface2),
                    ),
                ),
        ) {
            if (!boxArtPath.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(File(boxArtPath))
                        .setParameter("gen", SpectrumPrefs.coverCacheGenState.value)
                        .crossfade(true)
                        .build(),
                    contentDescription = rom.formattedTitle(cfg.romDisplayNameMode == 1),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(10.dp),
                ) {
                    Text(
                        text = rom.spectrumSystem.label,
                        color = colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = rom.fileExtension,
                        color = platformColor,
                        fontFamily = WatermelonMono,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (cfg.showPlatformBadge) {
                StormCoverPlatformPill(
                    text = rom.platformLabel,
                    accent = platformColor,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                )
            }

            if (updateCandidate != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.green),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.SystemUpdateAlt, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(13.dp))
                }
            } else if (rom.isFavorite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = colors.amber, modifier = Modifier.size(13.dp))
                }
            }

            if (modTags.isNotEmpty()) {
                StormCoverModPill(
                    text = modTags.first(),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = rom.formattedTitle(cfg.romDisplayNameMode == 1),
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onOpenDetails,
                    modifier = Modifier.size(24.dp),
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = null, tint = colors.text2, modifier = Modifier.size(16.dp))
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (cfg.showRegionBadge) {
                    StormColorPill(
                        text = RomRepository.localizedRegion(rom.region),
                        bg = palette.blueBg,
                        textColor = palette.blueText,
                        fontSize = 9.sp,
                    )
                }
                if (hasSaves) {
                    StormColorPill(
                        text = "SAV",
                        bg = palette.emeraldBg,
                        textColor = palette.emeraldText,
                        fontSize = 9.sp,
                        mono = true,
                    )
                }
                if (hasRa && cfg.showRaBadge) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = colors.amber, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RomListRow(
    rom: RomEntry,
    boxArtPath: String?,
    hasSaves: Boolean,
    hasRa: Boolean,
    updateCandidate: SgwUpdateCandidate?,
    onPlay: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val cfg = SpectrumPrefs.coreConfigState.value
    val platformColor = platformCoverPillColor(rom.systemId)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onPlay, onLongClick = onOpenDetails)
            .padding(10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 58.dp, height = 52.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(platformColor.copy(alpha = 0.2f)),
        ) {
            if (!boxArtPath.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(context).data(File(boxArtPath)).crossfade(true).build(),
                    contentDescription = rom.formattedTitle(false),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(rom.fileExtension, color = platformColor, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = rom.formattedTitle(cfg.romDisplayNameMode == 1),
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StormColorPill(text = rom.platformLabel, bg = platformColor, textColor = Color.White, fontSize = 9.sp)
                if (hasSaves) {
                    Text("SAV", color = colors.green, fontFamily = WatermelonMono, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                if (hasRa) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = colors.amber, modifier = Modifier.size(12.dp))
                }
                if (updateCandidate != null) {
                    Icon(Icons.Filled.SystemUpdateAlt, contentDescription = null, tint = colors.green, modifier = Modifier.size(12.dp))
                }
            }
        }
        IconButton(onClick = onOpenDetails) {
            Icon(Icons.Filled.MoreVert, contentDescription = null, tint = colors.text2)
        }
    }
}
