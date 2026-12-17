package com.stormspectrum.emulator.ui.emulator

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun SaveSlotsDialog(
    rom: RomEntry,
    activeSlot: Int,
    raHardcoreActive: Boolean,
    onSelectActive: (Int) -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onHardcoreBlocked: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val dateFmt = remember { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()) }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.pause_slots),
        subtitle = stringResource(R.string.pause_quick_slot_fmt, activeSlot),
        icon = Icons.Filled.Save,
        maxWidth = 820.dp,
        maxHeightFraction = 0.85f,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(),
        ) {
            items((1..10).toList(), key = { it }) { slot ->
                val stateFile = remember(rom.uriString, slot) { RomRepository.getStateFile(context, rom, slot) }
                val thumbFile = remember(rom.uriString, slot) { RomRepository.getStateThumbFile(context, rom, slot) }
                val exists = stateFile.isFile
                val thumbBitmap = remember(thumbFile.absolutePath, exists, thumbFile.lastModified()) {
                    if (thumbFile.isFile) BitmapFactory.decodeFile(thumbFile.absolutePath)?.asImageBitmap() else null
                }
                val isActive = slot == activeSlot
                val timeLabel = remember(exists, stateFile.lastModified()) {
                    if (exists) dateFmt.format(Date(stateFile.lastModified())) else context.getString(R.string.empty_slot)
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isActive) colors.greenDim else colors.surface2)
                        .border(if (isActive) 1.5.dp else 1.dp, if (isActive) colors.green else colors.line, RoundedCornerShape(14.dp))
                        .clickable { onSelectActive(slot) }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF0A0D14)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (thumbBitmap != null) {
                            Image(
                                bitmap = thumbBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = if (exists) "SAV #$slot" else stringResource(R.string.empty_slot),
                                color = colors.text3,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.7f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "#$slot",
                                color = if (isActive) colors.green else Color.White,
                                fontFamily = WatermelonMono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Text(
                        text = timeLabel,
                        color = colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                                .clickable {
                                    onSelectActive(slot)
                                    onSaveSlot(slot)
                                }
                                .padding(vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.save),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        !exists -> colors.surface
                                        raHardcoreActive -> WatermelonColors.gold.copy(alpha = 0.16f)
                                        else -> colors.green
                                    },
                                )
                                .border(
                                    1.dp,
                                    when {
                                        !exists -> colors.line
                                        raHardcoreActive -> WatermelonColors.gold.copy(alpha = 0.55f)
                                        else -> colors.green
                                    },
                                    RoundedCornerShape(8.dp),
                                )
                                .clickable(enabled = exists) {
                                    if (raHardcoreActive) {
                                        onHardcoreBlocked(context.getString(R.string.ra_hardcore_blocked_load_state))
                                    } else {
                                        onSelectActive(slot)
                                        onLoadSlot(slot)
                                    }
                                }
                                .padding(vertical = 6.dp),
                        ) {
                            Text(
                                text = if (raHardcoreActive) "HC" else stringResource(R.string.load),
                                color = when {
                                    !exists -> colors.text3
                                    raHardcoreActive -> WatermelonColors.gold
                                    else -> colors.onAccent
                                },
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
