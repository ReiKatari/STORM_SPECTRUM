package com.stormspectrum.emulator.ui.romdetails

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CheatItem
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.util.Locale
import java.util.UUID

@Composable
fun RomCheatsTab(
    rom: RomEntry,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val romKey = remember(rom.uriString) { RomRepository.getRomStorageKey(rom) }
    var cheats by remember(romKey) { mutableStateOf(SpectrumPrefs.getCheatsForRom(romKey)) }
    var searchQuery by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var editingCheat by remember { mutableStateOf<CheatItem?>(null) }

    fun persist(next: List<CheatItem>) {
        cheats = next
        SpectrumPrefs.saveCheatsForRom(romKey, next)
    }

    val filteredCheats = remember(cheats, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) cheats
        else cheats.filter {
            it.name.lowercase(Locale.ROOT).contains(q) || it.code.lowercase(Locale.ROOT).contains(q)
        }
    }
    val activeCount = cheats.count { it.enabled }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "cheats_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF831843), Color(0xFF4C0519))))
                    .border(1.dp, Color(0xFFFF0055).copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFF0055).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color(0xFFFF6699), modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.rom_details_cheats_tab),
                                color = Color.White,
                                fontFamily = SpaceGrotesk,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = stringResource(R.string.rom_cheats_count_fmt, activeCount, cheats.size),
                                color = Color(0xFFFBCFE8),
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFF0055))
                                .clickable {
                                    editingCheat = null
                                    showEditor = true
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.rom_cheats_add),
                                color = Color.White,
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (activeCount > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.28f))
                                .border(1.dp, Color(0xFFFF0055).copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                .clickable { persist(cheats.map { it.copy(enabled = false) }) }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.rom_cheats_disable_all),
                                color = Color(0xFFFBCFE8),
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        if (cheats.isNotEmpty()) {
            item(key = "cheats_search") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = colors.text3, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.rom_cheats_search_hint),
                                color = colors.text3,
                                fontFamily = Manrope,
                                fontSize = 13.sp,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.text, fontFamily = Manrope, fontSize = 13.5.sp),
                            cursorBrush = SolidColor(Color(0xFFFF0055)),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = colors.text3,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { searchQuery = "" },
                        )
                    }
                }
            }
        }

        if (filteredCheats.isEmpty()) {
            item(key = "cheats_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.6f))
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = Color(0xFFFF0055),
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.rom_cheats_empty_title),
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = colors.text,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.rom_cheats_empty_desc),
                            fontFamily = Manrope,
                            fontSize = 12.sp,
                            color = colors.text3,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else {
            items(filteredCheats, key = { it.id }) { cheat ->
                RealCheatCard(
                    cheat = cheat,
                    onToggle = { checked ->
                        persist(cheats.map { if (it.id == cheat.id) it.copy(enabled = checked) else it })
                    },
                    onEdit = {
                        editingCheat = cheat
                        showEditor = true
                    },
                    onDelete = {
                        persist(cheats.filterNot { it.id == cheat.id })
                    },
                )
            }
        }
    }

    if (showEditor) {
        CheatEditorDialog(
            editingCheat = editingCheat,
            onSave = { cleanName, cleanCode ->
                val target = editingCheat
                val nextList = if (target == null) {
                    cheats + CheatItem(
                        id = UUID.randomUUID().toString(),
                        name = cleanName,
                        code = cleanCode,
                        enabled = true,
                    )
                } else {
                    cheats.map {
                        if (it.id == target.id) it.copy(name = cleanName, code = cleanCode) else it
                    }
                }
                persist(nextList)
                showEditor = false
            },
            onDismiss = { showEditor = false },
        )
    }
}

@Composable
private fun CheatEditorDialog(
    editingCheat: CheatItem?,
    onSave: (cleanName: String, cleanCode: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    var name by remember(editingCheat) { mutableStateOf(editingCheat?.name ?: "") }
    var code by remember(editingCheat) { mutableStateOf(TextFieldValue(editingCheat?.code ?: "")) }
    val codeFocus = remember { FocusRequester() }
    val onAccent = if (colors.green.luminance() > 0.45f) Color(0xFF0B0F14) else Color.White

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(if (editingCheat == null) R.string.rom_cheats_add else R.string.rom_cheats_edit),
        icon = Icons.Filled.Bolt,
        iconTint = Color(0xFFFF0055),
        maxWidth = 520.dp,
        maxHeightFraction = 0.78f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.rom_cheats_name_label),
                color = colors.text2,
                fontFamily = SpaceGrotesk,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                if (name.isEmpty()) {
                    Text(
                        text = "Infinite Lives",
                        color = colors.text3,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.5.sp,
                    )
                }
                BasicTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    textStyle = TextStyle(color = colors.text, fontFamily = SpaceGrotesk, fontSize = 14.sp),
                    cursorBrush = SolidColor(Color(0xFFFF0055)),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Text(
                text = stringResource(R.string.rom_cheats_code_label),
                color = colors.text2,
                fontFamily = SpaceGrotesk,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                if (code.text.isEmpty()) {
                    Text(
                        text = "POKE 35899,0",
                        color = colors.text3,
                        fontFamily = WatermelonMono,
                        fontSize = 13.sp,
                    )
                }
                BasicTextField(
                    value = code,
                    onValueChange = { code = it },
                    singleLine = false,
                    minLines = 2,
                    maxLines = 8,
                    textStyle = TextStyle(color = Color(0xFF4ADE80), fontFamily = WatermelonMono, fontSize = 13.sp),
                    cursorBrush = SolidColor(Color(0xFFFF0055)),
                    modifier = Modifier.fillMaxWidth().focusRequester(codeFocus),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.text2,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.green, RoundedCornerShape(12.dp))
                        .clickable {
                            val nextTxt = if (code.text.isEmpty() || code.text.endsWith("\n")) code.text else code.text + "\n"
                            code = TextFieldValue(text = nextTxt, selection = TextRange(nextTxt.length))
                            codeFocus.requestFocus()
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.cheat_add_to_code),
                        color = colors.green,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.green)
                        .clickable {
                            val cleanCode = code.text.trim()
                            if (cleanCode.isNotEmpty()) {
                                val cleanName = name.trim().ifEmpty { cleanCode.lineSequence().firstOrNull().orEmpty() }
                                onSave(cleanName, cleanCode)
                            }
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.save),
                        color = onAccent,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun RealCheatCard(
    cheat: CheatItem,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = watermelon
    val accent = if (cheat.enabled) Color(0xFFFF0055) else colors.line
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface2)
            .border(1.2.dp, accent, RoundedCornerShape(14.dp))
            .clickable { onToggle(!cheat.enabled) }
            .padding(start = 14.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = cheat.name,
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0B1220))
                    .border(0.8.dp, Color(0xFF1E293B), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = cheat.code,
                    color = Color(0xFF4ADE80),
                    fontFamily = WatermelonMono,
                    fontSize = 11.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.rom_cheats_edit), tint = colors.text2, modifier = Modifier.size(17.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.magic_delete), tint = colors.red, modifier = Modifier.size(17.dp))
        }
        StormDsSwitch(
            checked = cheat.enabled,
            onCheckedChange = onToggle,
        )
    }
}
