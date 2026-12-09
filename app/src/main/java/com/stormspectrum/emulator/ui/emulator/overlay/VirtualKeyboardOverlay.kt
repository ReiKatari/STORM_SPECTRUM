package com.stormspectrum.emulator.ui.emulator.overlay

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.coroutineScope
import ru.stormgames.spectrum.NativeCore

internal data class VKeyDef(
    val label: String,
    val vkey: Int,
    val weight: Float = 1f,
    val isStickyModifier: Boolean = false,
    val accent: Boolean = false,
)

@Composable
fun VirtualKeyboardOverlay(
    system: SpectrumSystem,
    onSetKey: (vkey: Int, pressed: Boolean) -> Unit,
    onTypeText: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    var compactMode by remember { mutableStateOf(false) }
    var capsSticky by remember { mutableStateOf(false) }
    var symbolSticky by remember { mutableStateOf(false) }
    var ctrlSticky by remember { mutableStateOf(false) }

    val quickMacros = remember(system) {
        when (system) {
            SpectrumSystem.SINCLAIR_QL -> listOf("DIR mdv1_", "LOAD mdv1_", "RUN", "LIST", "F1", "F2")
            SpectrumSystem.JUPITER_ACE -> listOf("VLIST", "LIST", "100 ", "LOAD ", "FORTH")
            SpectrumSystem.ZX80, SpectrumSystem.ZX81 -> listOf("LOAD \"\"", "RUN", "LIST", "GOTO ", "PRINT ")
            else -> listOf("LOAD \"\"", "RUN", "LIST", "POKE ", "CLS", "RANDOMIZE USR ")
        }
    }

    val digitRow = remember {
        listOf(
            VKeyDef("1", NativeCore.VKEY_1),
            VKeyDef("2", NativeCore.VKEY_2),
            VKeyDef("3", NativeCore.VKEY_3),
            VKeyDef("4", NativeCore.VKEY_4),
            VKeyDef("5", NativeCore.VKEY_5),
            VKeyDef("6", NativeCore.VKEY_6),
            VKeyDef("7", NativeCore.VKEY_7),
            VKeyDef("8", NativeCore.VKEY_8),
            VKeyDef("9", NativeCore.VKEY_9),
            VKeyDef("0", NativeCore.VKEY_0),
            VKeyDef("BS", NativeCore.VKEY_BACKSPACE, weight = 1.2f, accent = true),
        )
    }

    val qwertyRow = remember {
        listOf(
            VKeyDef("Q", NativeCore.VKEY_Q),
            VKeyDef("W", NativeCore.VKEY_W),
            VKeyDef("E", NativeCore.VKEY_E),
            VKeyDef("R", NativeCore.VKEY_R),
            VKeyDef("T", NativeCore.VKEY_T),
            VKeyDef("Y", NativeCore.VKEY_Y),
            VKeyDef("U", NativeCore.VKEY_U),
            VKeyDef("I", NativeCore.VKEY_I),
            VKeyDef("O", NativeCore.VKEY_O),
            VKeyDef("P", NativeCore.VKEY_P),
        )
    }

    val asdfRow = remember {
        listOf(
            VKeyDef("A", NativeCore.VKEY_A),
            VKeyDef("S", NativeCore.VKEY_S),
            VKeyDef("D", NativeCore.VKEY_D),
            VKeyDef("F", NativeCore.VKEY_F),
            VKeyDef("G", NativeCore.VKEY_G),
            VKeyDef("H", NativeCore.VKEY_H),
            VKeyDef("J", NativeCore.VKEY_J),
            VKeyDef("K", NativeCore.VKEY_K),
            VKeyDef("L", NativeCore.VKEY_L),
            VKeyDef("ENT", NativeCore.VKEY_ENTER, weight = 1.5f, accent = true),
        )
    }

    val zxcvRow = remember {
        listOf(
            VKeyDef("CAPS", NativeCore.VKEY_CAPS_SHIFT, weight = 1.4f, isStickyModifier = true, accent = true),
            VKeyDef("Z", NativeCore.VKEY_Z),
            VKeyDef("X", NativeCore.VKEY_X),
            VKeyDef("C", NativeCore.VKEY_C),
            VKeyDef("V", NativeCore.VKEY_V),
            VKeyDef("B", NativeCore.VKEY_B),
            VKeyDef("N", NativeCore.VKEY_N),
            VKeyDef("M", NativeCore.VKEY_M),
            VKeyDef("SYM", NativeCore.VKEY_SYMBOL_SHIFT, weight = 1.3f, isStickyModifier = true, accent = true),
            VKeyDef("SPC", NativeCore.VKEY_SPACE, weight = 1.6f, accent = true),
        )
    }

    val extendedRow = remember(system) {
        if (system == SpectrumSystem.SINCLAIR_QL || system == SpectrumSystem.ZX_SPECTRUM_NEXT) {
            listOf(
                VKeyDef("ESC", NativeCore.VKEY_ESC),
                VKeyDef("TAB", NativeCore.VKEY_TAB),
                VKeyDef("CTRL", NativeCore.VKEY_CTRL, isStickyModifier = true),
                VKeyDef("F1", NativeCore.VKEY_F1),
                VKeyDef("F2", NativeCore.VKEY_F2),
                VKeyDef("F3", NativeCore.VKEY_F3),
                VKeyDef("F4", NativeCore.VKEY_F4),
                VKeyDef("F5", NativeCore.VKEY_F5),
                VKeyDef("UP", NativeCore.VKEY_UP),
                VKeyDef("DN", NativeCore.VKEY_DOWN),
                VKeyDef("LT", NativeCore.VKEY_LEFT),
                VKeyDef("RT", NativeCore.VKEY_RIGHT),
            )
        } else {
            listOf(
                VKeyDef("EDIT", NativeCore.VKEY_EDIT),
                VKeyDef("EXT", NativeCore.VKEY_EXTEND),
                VKeyDef("GRPH", NativeCore.VKEY_GRAPH),
                VKeyDef("BRK", NativeCore.VKEY_BREAK, accent = true),
                VKeyDef(",", NativeCore.VKEY_COMMA),
                VKeyDef(".", NativeCore.VKEY_PERIOD),
                VKeyDef("\"", NativeCore.VKEY_QUOTE),
                VKeyDef("-", NativeCore.VKEY_MINUS),
                VKeyDef("=", NativeCore.VKEY_EQUAL),
                VKeyDef("UP", NativeCore.VKEY_UP),
                VKeyDef("DN", NativeCore.VKEY_DOWN),
                VKeyDef("LT", NativeCore.VKEY_LEFT),
                VKeyDef("RT", NativeCore.VKEY_RIGHT),
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(Color(0xEB0B0F1A))
            .border(1.dp, colors.green.copy(alpha = 0.45f), RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent()
                        ev.changes.forEach { it.consume() }
                    }
                }
            }
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        // Header + Quick BASIC/Forth Macro Strip + Compact Toggle + Close
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            ) {
                quickMacros.forEach { macro ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.surface2.copy(alpha = 0.9f))
                            .border(0.8.dp, colors.line, RoundedCornerShape(6.dp))
                            .clickable {
                                when (macro) {
                                    "F1" -> { onSetKey(NativeCore.VKEY_F1, true); onSetKey(NativeCore.VKEY_F1, false) }
                                    "F2" -> { onSetKey(NativeCore.VKEY_F2, true); onSetKey(NativeCore.VKEY_F2, false) }
                                    else -> onTypeText(macro)
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(macro, color = colors.green, fontFamily = WatermelonMono, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.surface2)
                    .clickable { compactMode = !compactMode },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (compactMode) Icons.Filled.UnfoldMore else Icons.Filled.UnfoldLess,
                    contentDescription = stringResource(R.string.kbd_toggle_compact),
                    tint = colors.text,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.red.copy(alpha = 0.25f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Close, contentDescription = null, tint = colors.red, modifier = Modifier.size(15.dp))
            }
        }

        if (!compactMode) {
            KeyboardMatrixRow(
                keys = extendedRow,
                capsActive = capsSticky,
                symActive = symbolSticky,
                ctrlActive = ctrlSticky,
                onKeyTouch = { k, down ->
                    if (k.isStickyModifier && k.vkey == NativeCore.VKEY_CTRL) {
                        if (down) {
                            ctrlSticky = !ctrlSticky
                            onSetKey(k.vkey, ctrlSticky)
                        }
                    } else {
                        onSetKey(k.vkey, down)
                    }
                },
            )
            Spacer(Modifier.height(4.dp))
        }

        val rows = if (compactMode) listOf(digitRow, asdfRow) else listOf(digitRow, qwertyRow, asdfRow, zxcvRow)
        rows.forEachIndexed { idx, rowKeys ->
            KeyboardMatrixRow(
                keys = rowKeys,
                capsActive = capsSticky,
                symActive = symbolSticky,
                ctrlActive = ctrlSticky,
                onKeyTouch = { k, down ->
                    if (k.isStickyModifier) {
                        if (down) {
                            when (k.vkey) {
                                NativeCore.VKEY_CAPS_SHIFT -> {
                                    capsSticky = !capsSticky
                                    onSetKey(k.vkey, capsSticky)
                                }
                                NativeCore.VKEY_SYMBOL_SHIFT -> {
                                    symbolSticky = !symbolSticky
                                    onSetKey(k.vkey, symbolSticky)
                                }
                                NativeCore.VKEY_CTRL -> {
                                    ctrlSticky = !ctrlSticky
                                    onSetKey(k.vkey, ctrlSticky)
                                }
                            }
                        }
                    } else {
                        onSetKey(k.vkey, down)
                        if (!down) {
                            if (capsSticky) {
                                capsSticky = false
                                onSetKey(NativeCore.VKEY_CAPS_SHIFT, false)
                            }
                            if (symbolSticky) {
                                symbolSticky = false
                                onSetKey(NativeCore.VKEY_SYMBOL_SHIFT, false)
                            }
                            if (ctrlSticky) {
                                ctrlSticky = false
                                onSetKey(NativeCore.VKEY_CTRL, false)
                            }
                        }
                    }
                },
            )
            if (idx < rows.lastIndex) {
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun KeyboardMatrixRow(
    keys: List<VKeyDef>,
    capsActive: Boolean,
    symActive: Boolean,
    ctrlActive: Boolean,
    onKeyTouch: (VKeyDef, Boolean) -> Unit,
) {
    val colors = watermelon
    val latestOnKeyTouch by rememberUpdatedState(onKeyTouch)
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        keys.forEach { keyDef ->
            var pressed by remember { mutableStateOf(false) }
            val stickyOn = (keyDef.vkey == NativeCore.VKEY_CAPS_SHIFT && capsActive) ||
                (keyDef.vkey == NativeCore.VKEY_SYMBOL_SHIFT && symActive) ||
                (keyDef.vkey == NativeCore.VKEY_CTRL && ctrlActive)
            val active = pressed || stickyOn
            val bg = when {
                active -> colors.green
                keyDef.accent -> Color(0xFF2B1C2E)
                else -> Color(0xFF1A2030)
            }
            val fg = if (active) Color(0xFF050811) else Color(0xFFF1F5F9)

            Box(
                modifier = Modifier
                    .weight(keyDef.weight)
                    .height(34.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(bg)
                    .border(0.8.dp, if (active) colors.green else Color(0xFF334155), RoundedCornerShape(6.dp))
                    .pointerInput(keyDef.vkey) {
                        coroutineScope {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val anyDown = event.changes.any { it.pressed }
                                    if (anyDown && !pressed) {
                                        pressed = true
                                        latestOnKeyTouch(keyDef, true)
                                    } else if (!anyDown && pressed) {
                                        pressed = false
                                        latestOnKeyTouch(keyDef, false)
                                    }
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = keyDef.label,
                    color = fg,
                    fontFamily = WatermelonMono,
                    fontSize = if (keyDef.label.length > 2) 9.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}
