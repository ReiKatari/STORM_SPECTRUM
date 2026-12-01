package com.stormspectrum.emulator.ui.emulator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormModalDialog
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore

data class RamSearchHit(
    val address: Int,
    val value: Int,
)

@Composable
fun RamCheatFinderDialog(
    system: SpectrumSystem,
    onResetSearch: (region: Int, valueSize: Int) -> Int,
    onFilterSearch: (cmpOp: Int, targetVal: Int) -> Int,
    onFetchResults: () -> List<RamSearchHit>,
    onAddAsCheat: (name: String, code: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val regions = remember(system) {
        listOf(
            NativeCore.MEM_MAIN_RAM to R.string.ram_region_main,
            NativeCore.MEM_EXT_RAM to R.string.ram_region_paged,
        )
    }
    var selectedRegion by remember { mutableIntStateOf(regions.first().first) }
    var valueSize by remember { mutableIntStateOf(1) }
    var valueInput by remember { mutableStateOf("0") }
    var pokeValueInput by remember { mutableStateOf("255") }
    var matchCount by remember { mutableIntStateOf(-1) }
    var hits by remember { mutableStateOf<List<RamSearchHit>>(emptyList()) }
    var statusText by remember { mutableStateOf(context.getString(R.string.ram_hint_initial)) }

    StormModalDialog(
        onDismissRequest = onDismiss,
        showBottomBackButton = true,
        maxWidth = 540.dp,
    ) {
        Surface(
            color = colors.bg,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 700.dp)
                .border(1.dp, colors.line, RoundedCornerShape(22.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.ram_cheat_finder_title),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${system.fullName} - POKE Cheat Generator",
                            color = colors.text2,
                            fontFamily = WatermelonMono,
                            fontSize = 10.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(stringResource(R.string.close), color = colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Region + Size selectors
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    regions.forEach { (regId, labelRes) ->
                        val active = selectedRegion == regId
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.green else colors.surface2)
                                .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(8.dp))
                                .clickable { selectedRegion = regId }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                color = if (active) colors.onAccent else colors.text2,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    listOf(1 to "8-bit", 2 to "16-bit").forEach { (sz, label) ->
                        val active = valueSize == sz
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.greenDim else colors.surface2)
                                .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(8.dp))
                                .clickable { valueSize = sz }
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = label,
                                color = if (active) colors.green else colors.text2,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Search & POKE inputs
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = valueInput,
                        onValueChange = { valueInput = it },
                        label = { Text(stringResource(R.string.ram_target_value), fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = colors.text,
                            focusedBorderColor = colors.green,
                            unfocusedBorderColor = colors.line,
                            focusedLabelColor = colors.green,
                            unfocusedLabelColor = colors.text2,
                        ),
                    )
                    OutlinedTextField(
                        value = pokeValueInput,
                        onValueChange = { pokeValueInput = it },
                        label = { Text(stringResource(R.string.ram_poke_value), fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = colors.text,
                            focusedBorderColor = colors.green,
                            unfocusedBorderColor = colors.line,
                            focusedLabelColor = colors.green,
                            unfocusedLabelColor = colors.text2,
                        ),
                    )
                }

                // Action buttons: Snapshot / == / != / < / > / Changed / Unchanged
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    RamOpBtn(stringResource(R.string.ram_btn_reset), modifier = Modifier.weight(1f)) {
                        val cnt = onResetSearch(selectedRegion, valueSize)
                        matchCount = cnt
                        hits = if (cnt in 1..60) onFetchResults() else emptyList()
                        statusText = context.getString(R.string.ram_status_matches, cnt)
                    }
                    RamOpBtn(stringResource(R.string.ram_btn_eq), modifier = Modifier.weight(0.75f)) {
                        val target = valueInput.trim().toIntOrNull() ?: 0
                        val cnt = onFilterSearch(NativeCore.SEARCH_EQ, target)
                        matchCount = cnt
                        hits = onFetchResults()
                        statusText = context.getString(R.string.ram_status_matches, cnt)
                    }
                    RamOpBtn(stringResource(R.string.ram_btn_lt), modifier = Modifier.weight(0.75f)) {
                        val cnt = onFilterSearch(NativeCore.SEARCH_DECREASED, 0)
                        matchCount = cnt
                        hits = onFetchResults()
                        statusText = context.getString(R.string.ram_status_matches, cnt)
                    }
                    RamOpBtn(stringResource(R.string.ram_btn_gt), modifier = Modifier.weight(0.75f)) {
                        val cnt = onFilterSearch(NativeCore.SEARCH_INCREASED, 0)
                        matchCount = cnt
                        hits = onFetchResults()
                        statusText = context.getString(R.string.ram_status_matches, cnt)
                    }
                    RamOpBtn(stringResource(R.string.ram_btn_changed), modifier = Modifier.weight(0.85f)) {
                        val cnt = onFilterSearch(NativeCore.SEARCH_CHANGED, 0)
                        matchCount = cnt
                        hits = onFetchResults()
                        statusText = context.getString(R.string.ram_status_matches, cnt)
                    }
                    RamOpBtn(stringResource(R.string.ram_btn_same), modifier = Modifier.weight(0.85f)) {
                        val cnt = onFilterSearch(NativeCore.SEARCH_UNCHANGED, 0)
                        matchCount = cnt
                        hits = onFetchResults()
                        statusText = context.getString(R.string.ram_status_matches, cnt)
                    }
                }

                Text(
                    text = statusText,
                    color = if (matchCount in 1..40) colors.green else colors.text2,
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 280.dp),
                ) {
                    items(hits) { hit ->
                        val addrHex = "0x${hit.address.toString(16).uppercase().padStart(4, '0')}"
                        val pokeVal = (pokeValueInput.trim().toIntOrNull() ?: 255).coerceIn(0, 65535)
                        val pokeCode = "POKE ${hit.address}, $pokeVal"
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$addrHex (${hit.address})", color = colors.text, fontFamily = WatermelonMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = stringResource(R.string.ram_current_val, hit.value),
                                    color = colors.text2,
                                    fontFamily = WatermelonMono,
                                    fontSize = 10.sp,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.greenDim)
                                    .border(1.dp, colors.green, RoundedCornerShape(8.dp))
                                    .clickable {
                                        onAddAsCheat("POKE ${hit.address}", pokeCode)
                                        statusText = context.getString(R.string.ram_cheat_added, pokeCode)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "+ $pokeCode",
                                    color = colors.green,
                                    fontFamily = WatermelonMono,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RamOpBtn(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
    ) {
        Text(label, color = colors.text, fontFamily = WatermelonMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
