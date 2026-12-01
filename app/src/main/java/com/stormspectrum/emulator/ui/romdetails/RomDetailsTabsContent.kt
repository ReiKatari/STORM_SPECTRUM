package com.stormspectrum.emulator.ui.romdetails

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.RomSaveFileManager
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CheatItem
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.ui.common.WatermelonCard
import com.stormspectrum.emulator.ui.common.WatermelonSectionLabel
import com.stormspectrum.emulator.ui.common.WatermelonSwitch
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@Composable
fun RomSavesTab(
    rom: RomEntry,
    hasSaveFile: Boolean,
    onExportSave: () -> Unit,
    onImportSave: () -> Unit,
    onDeleteSlot: (Int) -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        WatermelonSectionLabel(stringResource(R.string.rom_saves_battery_section))
        WatermelonCard {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().padding(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (hasSaveFile) colors.greenDim else colors.surface2)
                        .border(1.dp, if (hasSaveFile) colors.green else colors.line, RoundedCornerShape(10.dp))
                        .clickable(enabled = hasSaveFile, onClick = onExportSave)
                        .padding(vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = if (hasSaveFile) colors.green else colors.text2, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.rom_export_save), color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .clickable(onClick = onImportSave)
                        .padding(vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Upload, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.rom_import_save), color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        WatermelonSectionLabel(stringResource(R.string.rom_savestates_section))
        (1..10).forEach { slot ->
            val stateFile = remember(rom, slot) { RomRepository.getStateFile(context, rom, slot) }
            val thumbFile = remember(rom, slot) { RomRepository.getStateThumbFile(context, rom, slot) }
            var exists by remember(stateFile) { mutableStateOf(stateFile.isFile && stateFile.length() > 0L) }
            val thumb by produceState<ImageBitmap?>(null, thumbFile, exists) {
                value = withContext(Dispatchers.IO) {
                    if (exists && thumbFile.isFile) android.graphics.BitmapFactory.decodeFile(thumbFile.absolutePath)?.asImageBitmap() else null
                }
            }

            WatermelonCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 64.dp, height = 44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black),
                    ) {
                        if (thumb != null) {
                            Image(bitmap = thumb!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        } else {
                            Text("#$slot", color = colors.text2, fontFamily = WatermelonMono, fontSize = 12.sp)
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.save_slot_label, slot), color = colors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            text = if (exists) {
                                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(stateFile.lastModified()))
                            } else {
                                stringResource(R.string.save_slot_empty)
                            },
                            color = colors.text2,
                            fontFamily = WatermelonMono,
                            fontSize = 10.sp,
                        )
                    }
                    if (exists) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = null,
                            tint = colors.red,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    onDeleteSlot(slot)
                                    exists = false
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RomCheatsTab(rom: RomEntry) {
    val colors = watermelon
    val romKey = remember(rom) { RomRepository.getRomStorageKey(rom) }
    var cheats by remember(romKey) { mutableStateOf(SpectrumPrefs.getCheatsForRom(romKey)) }
    var newName by remember { mutableStateOf("") }
    var newCode by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = newName,
            onValueChange = { newName = it },
            label = { Text(stringResource(R.string.cheat_name_hint), fontSize = 11.sp) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = TextFieldDefaults.outlinedTextFieldColors(textColor = colors.text, focusedBorderColor = colors.green, unfocusedBorderColor = colors.line),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = newCode,
                onValueChange = { newCode = it },
                label = { Text("POKE 40000, 255", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = TextFieldDefaults.outlinedTextFieldColors(textColor = colors.text, focusedBorderColor = colors.green, unfocusedBorderColor = colors.line),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (newCode.isNotBlank()) colors.green else colors.surface2)
                    .clickable(enabled = newCode.isNotBlank()) {
                        val next = cheats + CheatItem(UUID.randomUUID().toString(), newName.trim().ifBlank { newCode.trim() }, newCode.trim(), true)
                        cheats = next
                        SpectrumPrefs.saveCheatsForRom(romKey, next)
                        newName = ""
                        newCode = ""
                    }
                    .padding(horizontal = 14.dp, vertical = 14.dp),
            ) {
                Text(stringResource(R.string.add), color = if (newCode.isNotBlank()) colors.onAccent else colors.text2, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        cheats.forEach { item ->
            WatermelonCard {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    WatermelonSwitch(
                        checked = item.enabled,
                        onCheckedChange = { en ->
                            val next = cheats.map { if (it.id == item.id) it.copy(enabled = en) else it }
                            cheats = next
                            SpectrumPrefs.saveCheatsForRom(romKey, next)
                        },
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(item.code, color = colors.text2, fontFamily = WatermelonMono, fontSize = 10.sp)
                    }
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = null,
                        tint = colors.red,
                        modifier = Modifier.size(20.dp).clickable {
                            val next = cheats.filterNot { it.id == item.id }
                            cheats = next
                            SpectrumPrefs.saveCheatsForRom(romKey, next)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun RomAchievementsTab(
    session: RaGameSession?,
    loading: Boolean,
    isLoggedIn: Boolean,
    onOpenRaAccount: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        if (!isLoggedIn) {
            WatermelonCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenRaAccount).padding(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = colors.amber, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.ra_connect_prompt), color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(stringResource(R.string.ra_sign_in), color = colors.green, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        } else if (loading) {
            LinearProgressIndicator(color = colors.green, modifier = Modifier.fillMaxWidth())
        } else if (session == null) {
            Text(stringResource(R.string.ra_no_achievements_for_rom), color = colors.text2, fontSize = 13.sp)
        } else {
            WatermelonCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(session.gameTitle, color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        "${session.unlockedCount}/${session.totalCount} (${session.completionPercent}%)",
                        color = colors.green,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                    )
                }
            }
            session.achievements.forEach { badge ->
                val unlocked = badge.unlocked || badge.unlockedHardcore
                WatermelonCard {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                        if (badge.badgeUrl.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(badge.badgeUrl).crossfade(true).build(),
                                contentDescription = badge.title,
                                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(badge.title, color = if (unlocked) colors.green else colors.text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(badge.description, color = colors.text2, fontSize = 11.sp)
                        }
                        Text("${badge.points}p", color = colors.amber, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
