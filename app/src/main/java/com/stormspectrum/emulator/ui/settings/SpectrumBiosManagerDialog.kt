package com.stormspectrum.emulator.ui.settings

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Memory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.data.StormSpectrumStorage
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.io.File

private data class SpectrumFirmwareSlot(
    val systemLabel: String,
    val expectedNames: List<String>,
)

private val EXPECTED_FIRMWARE_SLOTS = listOf(
    SpectrumFirmwareSlot("ZX Spectrum 48K / 128K / +3e", listOf("48.rom", "128-0.rom", "128-1.rom", "plus3-0.rom", "plus3e.rom")),
    SpectrumFirmwareSlot("Sinclair QL (Minerva 1.98a1 / JS)", listOf("minerva.rom", "ql_js.rom", "tk2.rom")),
    SpectrumFirmwareSlot("MGT SAM Coupe", listOf("samcoupe.rom", "samdos2.rom")),
    SpectrumFirmwareSlot("Sinclair ZX80 / ZX81 / Jupiter Ace", listOf("zx80.rom", "zx81.rom", "ace.rom")),
    SpectrumFirmwareSlot("Pentagon / Scorpion / TR-DOS", listOf("trdos.rom", "pentagon.rom", "scorpion.rom")),
)

@Composable
internal fun SpectrumBiosManagerDialog(
    biosTick: Int,
    onImportBios: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val onAccent = if (colors.green.luminance() > 0.5f) Color(0xFF0A0A0F) else Color.White
    var localRefresh by remember { mutableIntStateOf(0) }
    val cfg = SpectrumPrefs.coreConfigState.value
    val biosDir = remember(cfg.biosDir) {
        if (cfg.biosDir.isNotBlank()) File(cfg.biosDir) else StormSpectrumStorage.getBiosDir(context)
    }
    val files = remember(biosTick, localRefresh, biosDir) {
        biosDir.listFiles()?.filter { it.isFile }?.sortedBy { it.name.lowercase() }.orEmpty()
    }
    val fileNamesLower = remember(files) { files.map { it.name.lowercase() }.toSet() }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.bios_mgr_open),
        subtitle = stringResource(R.string.bios_mgr_subtitle),
        icon = Icons.Filled.Memory,
        maxWidth = 640.dp,
        maxHeightFraction = 0.85f,
        showBottomBackButton = true,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EXPECTED_FIRMWARE_SLOTS.forEach { slot ->
                val matched = slot.expectedNames.filter { it.lowercase() in fileNamesLower }
                val hasCustom = matched.isNotEmpty()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, if (hasCustom) colors.green.copy(alpha = 0.6f) else colors.line, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = if (hasCustom) colors.green else Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slot.systemLabel, color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (hasCustom) "${stringResource(R.string.bios_status_installed)}: ${matched.joinToString(", ")}" else "${stringResource(R.string.bios_status_builtin)} (${slot.expectedNames.joinToString(", ")})",
                            color = colors.text2,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }

            if (files.isNotEmpty()) {
                files.forEach { f ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.name, color = colors.text, fontFamily = WatermelonMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${(f.length() / 1024L).coerceAtLeast(1L)} KB", color = colors.text3, fontFamily = WatermelonMono, fontSize = 10.5.sp)
                        }
                        IconButton(
                            onClick = {
                                if (f.delete()) {
                                    localRefresh++
                                }
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.vk_mgr_delete),
                                tint = colors.red,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.green)
                    .clickable { onImportBios() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.bios_import_btn),
                    color = onAccent,
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
