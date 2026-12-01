package com.stormspectrum.emulator.ui.romdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.ui.common.StormBoxArtAspectRatio
import com.stormspectrum.emulator.ui.common.StormColorPill
import com.stormspectrum.emulator.ui.common.UnifiedBackButton
import com.stormspectrum.emulator.ui.common.platformCoverPillColor
import com.stormspectrum.emulator.ui.common.stormBottomSystemBarPadding
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.io.File

enum class RomDetailsTab {
    OVERVIEW,
    SAVES,
    CHEATS,
    ACHIEVEMENTS,
}

@Composable
fun RomDetailsScreen(
    rom: RomEntry,
    boxArtPath: String?,
    hasCustomCover: Boolean,
    hasSaveFile: Boolean,
    initialTab: RomDetailsTab,
    raSession: RaGameSession?,
    raLoading: Boolean,
    raLoggedIn: Boolean,
    onPlay: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSelectSubmodel: (Int) -> Unit,
    onPickCustomCover: () -> Unit,
    onClearCustomCover: () -> Unit,
    onRenameRom: () -> Unit,
    onExportSave: () -> Unit,
    onImportSave: () -> Unit,
    onDeleteSlot: (Int) -> Unit,
    onOpenRaAccount: () -> Unit,
    onBack: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var fullScreenCover by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = 86.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero row
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(124.dp)
                        .aspectRatio(StormBoxArtAspectRatio)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(platformCoverPillColor(rom.systemId).copy(alpha = 0.35f), colors.surface2),
                            ),
                        )
                        .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                        .clickable(enabled = !boxArtPath.isNullOrBlank()) { fullScreenCover = true },
                ) {
                    if (!boxArtPath.isNullOrBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(File(boxArtPath))
                                .setParameter("gen", SpectrumPrefs.coverCacheGenState.value)
                                .crossfade(true)
                                .build(),
                            contentDescription = rom.formattedTitle(false),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = rom.spectrumSystem.label,
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = rom.formattedTitle(false),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StormColorPill(
                            text = rom.platformLabel,
                            bg = platformCoverPillColor(rom.systemId),
                            textColor = Color.White,
                        )
                        StormColorPill(
                            text = rom.fileExtension,
                            bg = colors.surface2,
                            textColor = colors.text2,
                            mono = true,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.green)
                                .clickable(onClick = onPlay)
                                .padding(vertical = 11.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.play_now), color = colors.onAccent, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface2)
                                .border(1.dp, if (rom.isFavorite) colors.amber else colors.line, RoundedCornerShape(12.dp))
                                .clickable(onClick = onToggleFavorite)
                                .padding(11.dp),
                        ) {
                            Icon(
                                if (rom.isFavorite) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = null,
                                tint = if (rom.isFavorite) colors.amber else colors.text2,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Tab selector
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    RomDetailsTab.OVERVIEW to R.string.tab_overview,
                    RomDetailsTab.SAVES to R.string.tab_saves,
                    RomDetailsTab.CHEATS to R.string.tab_cheats,
                    RomDetailsTab.ACHIEVEMENTS to R.string.tab_achievements,
                ).forEach { (tab, res) ->
                    val active = activeTab == tab
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) colors.green else colors.surface)
                            .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable { activeTab = tab }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(res),
                            color = if (active) colors.onAccent else colors.text2,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            when (activeTab) {
                RomDetailsTab.OVERVIEW -> RomOverviewTab(
                    rom = rom,
                    hasCustomCover = hasCustomCover,
                    onSelectSubmodel = onSelectSubmodel,
                    onPickCustomCover = onPickCustomCover,
                    onClearCustomCover = onClearCustomCover,
                    onRenameRom = onRenameRom,
                )
                RomDetailsTab.SAVES -> RomSavesTab(
                    rom = rom,
                    hasSaveFile = hasSaveFile,
                    onExportSave = onExportSave,
                    onImportSave = onImportSave,
                    onDeleteSlot = onDeleteSlot,
                )
                RomDetailsTab.CHEATS -> RomCheatsTab(rom = rom)
                RomDetailsTab.ACHIEVEMENTS -> RomAchievementsTab(
                    session = raSession,
                    loading = raLoading,
                    isLoggedIn = raLoggedIn,
                    onOpenRaAccount = onOpenRaAccount,
                )
            }
        }

        UnifiedBackButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .stormBottomSystemBarPadding()
                .padding(bottom = 14.dp),
        )
    }

    if (fullScreenCover && !boxArtPath.isNullOrBlank()) {
        FullScreenCoverDialog(
            coverPath = boxArtPath,
            title = rom.formattedTitle(false),
            onDismiss = { fullScreenCover = false },
        )
    }
}
