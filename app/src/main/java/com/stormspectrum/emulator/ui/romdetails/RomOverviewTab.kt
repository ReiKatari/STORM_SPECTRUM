package com.stormspectrum.emulator.ui.romdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Restore
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.ui.common.WatermelonCard
import com.stormspectrum.emulator.ui.common.WatermelonRowSeparator
import com.stormspectrum.emulator.ui.common.WatermelonSectionLabel
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore

@Composable
fun RomOverviewTab(
    rom: RomEntry,
    hasCustomCover: Boolean,
    onSelectSubmodel: (Int) -> Unit,
    onPickCustomCover: () -> Unit,
    onClearCustomCover: () -> Unit,
    onRenameRom: () -> Unit,
) {
    val colors = watermelon
    val sys = rom.spectrumSystem
    val sizeKb = (rom.romSize / 1024L).coerceAtLeast(1L)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        WatermelonSectionLabel(stringResource(R.string.rom_details_hardware_override))
        WatermelonCard {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp),
            ) {
                val autoSelected = rom.submodelOverride == NativeCore.MODEL_AUTO
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (autoSelected) colors.green else colors.surface2)
                        .border(1.dp, if (autoSelected) colors.green else colors.line, RoundedCornerShape(8.dp))
                        .clickable { onSelectSubmodel(NativeCore.MODEL_AUTO) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(stringResource(R.string.submodel_auto), color = if (autoSelected) colors.onAccent else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                sys.submodels.forEach { sm ->
                    val active = rom.submodelOverride == sm.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) colors.green else colors.surface2)
                            .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(8.dp))
                            .clickable { onSelectSubmodel(sm.id) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(sm.label, color = if (active) colors.onAccent else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        WatermelonSectionLabel(stringResource(R.string.rom_details_info_section))
        WatermelonCard {
            InfoRow(stringResource(R.string.rom_info_system), sys.fullName)
            WatermelonRowSeparator()
            InfoRow(stringResource(R.string.rom_info_format), rom.fileExtension)
            WatermelonRowSeparator()
            InfoRow(stringResource(R.string.rom_info_region), RomRepository.localizedRegion(rom.region))
            WatermelonRowSeparator()
            InfoRow(stringResource(R.string.rom_info_size), "$sizeKb KB")
            WatermelonRowSeparator()
            InfoRow("CRC32", "0x${rom.crc32.toString(16).uppercase()}")
            if (rom.md5.isNotBlank()) {
                WatermelonRowSeparator()
                InfoRow("MD5", rom.md5.uppercase())
            }
        }

        WatermelonSectionLabel(stringResource(R.string.rom_details_customization))
        WatermelonCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onRenameRom).padding(14.dp),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.rom_rename_btn), color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            WatermelonRowSeparator()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onPickCustomCover).padding(14.dp),
            ) {
                Icon(Icons.Filled.Image, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.rom_custom_cover_btn), color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            if (hasCustomCover) {
                WatermelonRowSeparator()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onClearCustomCover).padding(14.dp),
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, tint = colors.red, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.rom_clear_cover_btn), color = colors.red, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = watermelon
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(label, color = colors.text2, fontSize = 12.sp)
        Text(value, color = colors.text, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}
