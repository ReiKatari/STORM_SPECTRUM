package com.stormspectrum.emulator.ui.emulator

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.focus.FocusRequester
import com.stormspectrum.emulator.ui.common.StormRequestInitialFocus
import com.stormspectrum.emulator.ui.common.stormGamepadTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Memory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CheatItem
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.settings.InterlockInlineHint
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.CompilerStats
import ru.stormgames.spectrum.NativeCore
import java.util.Locale
import java.util.UUID

@Composable
internal fun CheatsDialog(
    cheats: List<CheatItem>,
    raHardcoreActive: Boolean,
    onOpenRamFinder: () -> Unit,
    onUpdateCheats: (List<CheatItem>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf(TextFieldValue("")) }
    val codeFocus = remember { FocusRequester() }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.pause_cheats),
        icon = Icons.Filled.Bolt,
        iconTint = Color(0xFFFF0055),
        maxWidth = 760.dp,
        maxHeightFraction = 0.85f,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (raHardcoreActive) {
                InterlockInlineHint(
                    message = stringResource(R.string.ra_hardcore_blocked_cheats),
                    isWarning = true,
                )
            }

            StormDsPreferenceCard(
                title = stringResource(R.string.pause_ram_finder),
                summary = stringResource(R.string.ram_poke_generator),
                enabled = !raHardcoreActive,
                horizontalPadding = 0.dp,
                onClick = onOpenRamFinder,
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    val nameFocus = remember { FocusRequester() }
                    StormRequestInitialFocus(nameFocus)
                    if (name.isEmpty()) {
                        Text(stringResource(R.string.rom_cheats_name_label), color = colors.text3, fontSize = 12.sp)
                    }
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.text, fontSize = 12.5.sp),
                        cursorBrush = SolidColor(colors.green),
                        modifier = Modifier.fillMaxWidth().stormGamepadTextField(nameFocus, singleLine = true),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    if (code.text.isEmpty()) {
                        Text(stringResource(R.string.cheat_code_hint), color = colors.text3, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                    }
                    BasicTextField(
                        value = code,
                        onValueChange = { code = it },
                        singleLine = false,
                        minLines = 2,
                        maxLines = 8,
                        textStyle = TextStyle(color = Color(0xFF4ADE80), fontFamily = WatermelonMono, fontSize = 12.sp),
                        cursorBrush = SolidColor(Color(0xFFFF0055)),
                        modifier = Modifier.fillMaxWidth().stormGamepadTextField(codeFocus, singleLine = false),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.green, RoundedCornerShape(10.dp))
                            .clickable {
                                val nextTxt = if (code.text.isEmpty() || code.text.endsWith("\n")) code.text else code.text + "\n"
                                code = TextFieldValue(text = nextTxt, selection = TextRange(nextTxt.length))
                                codeFocus.requestFocus()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(stringResource(R.string.cheat_add_to_code), color = colors.green, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFF0055))
                            .clickable {
                                val cleanCode = code.text.trim()
                                if (cleanCode.isNotEmpty()) {
                                    val cleanName = name.trim().ifEmpty { cleanCode.lineSequence().firstOrNull().orEmpty() }
                                    onUpdateCheats(cheats + CheatItem(UUID.randomUUID().toString(), cleanName, cleanCode, true))
                                    name = ""
                                    code = TextFieldValue("")
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(stringResource(R.string.add), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (cheats.isEmpty()) {
                Text(
                    text = stringResource(R.string.rom_cheats_empty_desc),
                    color = colors.text3,
                    fontSize = 12.sp,
                )
            } else {
                cheats.forEach { cheat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, if (cheat.enabled) Color(0xFFFF0055) else colors.line, RoundedCornerShape(12.dp))
                            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cheat.name, color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(cheat.code, color = Color(0xFF4ADE80), fontFamily = WatermelonMono, fontSize = 11.sp)
                        }
                        IconButton(
                            onClick = { onUpdateCheats(cheats.filterNot { it.id == cheat.id }) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.magic_delete), tint = colors.red, modifier = Modifier.size(16.dp))
                        }
                        StormDsSwitch(
                            checked = cheat.enabled && !raHardcoreActive,
                            enabled = !raHardcoreActive,
                            onCheckedChange = { checked ->
                                onUpdateCheats(cheats.map { if (it.id == cheat.id) it.copy(enabled = checked) else it })
                            },
                        )
                    }
                }
            }
        }
    }
}
