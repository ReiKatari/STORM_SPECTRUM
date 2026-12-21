@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Mouse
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import kotlinx.coroutines.coroutineScope
import ru.stormgames.spectrum.NativeCore
import kotlin.math.roundToInt

/**
 * Authentic hardware-specific virtual keyboard for every STORM SPECTRUM platform
 * (ZX Spectrum 48K/128K/+2/+3, Next, ZX80/ZX81 membrane, Sinclair QL + QL Mouse touch pad,
 * Jupiter Ace Forth, SAM Coupe, Timex TS2068, Pentagon/Scorpion/ATM Turbo).
 */
@Composable
fun VirtualKeyboardOverlay(
    system: SpectrumSystem,
    submodel: Int = system.defaultSubmodel,
    onSetKey: (vkey: Int, pressed: Boolean) -> Unit,
    onTypeText: (String) -> Unit,
    onMouseInput: (dx: Int, dy: Int, buttons: Int) -> Unit = { _, _, _ -> },
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = remember(system, submodel) { HardwareKeyboardLayouts.resolve(system, submodel) }
    var compactMode by remember { mutableStateOf(false) }
    var qlMouseMode by remember { mutableStateOf(false) }
    var capsSticky by remember { mutableStateOf(false) }
    var symbolSticky by remember { mutableStateOf(false) }
    var ctrlSticky by remember { mutableStateOf(false) }
    var altSticky by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
            .background(theme.chassisBg)
            .border(1.dp, theme.borderCol.copy(alpha = 0.55f), RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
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
        // Hardware Badge + Authentic Sinclair Rainbow Accent + Quick Macro Strip + Controls
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(bottom = 5.dp),
        ) {
            if (theme.showRainbowStripe) {
                SinclairRainbowRibbon(modifier = Modifier.width(34.dp).height(20.dp))
                Spacer(Modifier.width(5.dp))
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp),) {
                theme.quickMacros.forEach { macro ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(theme.keyBg.copy(alpha = 0.92f))
                            .border(0.8.dp, theme.borderCol.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .clickable {
                                when (macro) {
                                    "F1" -> { onSetKey(NativeCore.VKEY_F1, true); onSetKey(NativeCore.VKEY_F1, false) }
                                    "F2" -> { onSetKey(NativeCore.VKEY_F2, true); onSetKey(NativeCore.VKEY_F2, false) }
                                    else -> onTypeText(macro)
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = macro,
                            color = theme.macroTextColor,
                            fontFamily = WatermelonMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Dedicated Sinclair QL Touch Mouse toggle
            if (theme.hasQlMousePad) {
                Spacer(Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (qlMouseMode) theme.activeBg else theme.keyAccentBg)
                        .border(0.8.dp, theme.borderCol.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .clickable { qlMouseMode = !qlMouseMode }
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Mouse,
                            contentDescription = stringResource(R.string.kbd_ql_mouse_mode),
                            tint = if (qlMouseMode) theme.activeText else theme.keyText,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = stringResource(R.string.kbd_ql_mouse_mode),
                            color = if (qlMouseMode) theme.activeText else theme.keyText,
                            fontFamily = WatermelonMono,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(theme.keyBg)
                    .clickable { compactMode = !compactMode },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (compactMode) Icons.Filled.UnfoldMore else Icons.Filled.UnfoldLess,
                    contentDescription = stringResource(R.string.kbd_toggle_compact),
                    tint = theme.keyText,
                    modifier = Modifier.size(16.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFEF4444).copy(alpha = 0.28f))
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Close, contentDescription = null, tint = Color(0xFFF87171), modifier = Modifier.size(15.dp))
            }
        }

        if (theme.hasQlMousePad && qlMouseMode) {
            QlTouchMousePad(theme = theme, onMouseInput = onMouseInput)
            return
        }

        fun handleKeyTouch(k: VKeyDef, down: Boolean) {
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
                        NativeCore.VKEY_ALT -> {
                            altSticky = !altSticky
                            onSetKey(k.vkey, altSticky)
                        }
                    }
                }
            } else {
                onSetKey(k.vkey, down)
                if (!down) {
                    if (capsSticky) { capsSticky = false; onSetKey(NativeCore.VKEY_CAPS_SHIFT, false) }
                    if (symbolSticky) { symbolSticky = false; onSetKey(NativeCore.VKEY_SYMBOL_SHIFT, false) }
                    if (ctrlSticky) { ctrlSticky = false; onSetKey(NativeCore.VKEY_CTRL, false) }
                    if (altSticky) { altSticky = false; onSetKey(NativeCore.VKEY_ALT, false) }
                }
            }
        }

        if (!compactMode) {
            KeyboardMatrixRow(
                keys = theme.extendedRow,
                theme = theme,
                capsActive = capsSticky,
                symActive = symbolSticky,
                ctrlActive = ctrlSticky,
                altActive = altSticky,
                onKeyTouch = ::handleKeyTouch,
            )
            Spacer(Modifier.height(4.dp))
        }

        val rows = if (compactMode) {
            listOf(theme.digitRow, theme.asdfRow)
        } else {
            listOf(theme.digitRow, theme.qwertyRow, theme.asdfRow, theme.zxcvRow)
        }
        rows.forEachIndexed { idx, rowKeys ->
            KeyboardMatrixRow(
                keys = rowKeys,
                theme = theme,
                capsActive = capsSticky,
                symActive = symbolSticky,
                ctrlActive = ctrlSticky,
                altActive = altSticky,
                onKeyTouch = ::handleKeyTouch,
            )
            if (idx < rows.lastIndex) {
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun SinclairRainbowRibbon(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stripes = listOf(Color(0xFFEF4444), Color(0xFFFACC15), Color(0xFF22C55E), Color(0xFF06B6D4))
        val sw = size.width / 4.8f
        val slant = size.height * 0.42f
        stripes.forEachIndexed { idx, col ->
            val x0 = idx * sw
            val p = Path().apply {
                moveTo(x0, size.height)
                lineTo(x0 + sw * 0.92f, size.height)
                lineTo(x0 + sw * 0.92f + slant, 0f)
                lineTo(x0 + slant, 0f)
                close()
            }
            drawPath(p, col)
        }
    }
}

@Composable
private fun QlTouchMousePad(
    theme: HardwareKeyboardTheme,
    onMouseInput: (dx: Int, dy: Int, buttons: Int) -> Unit,
) {
    val latestMouse by rememberUpdatedState(onMouseInput)
    var leftDown by remember { mutableStateOf(false) }
    var rightDown by remember { mutableStateOf(false) }
    fun currentBtnMask(): Int = (if (leftDown) 1 else 0) or (if (rightDown) 2 else 0)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF181920))
                .border(1.dp, theme.borderCol.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val dx = (dragAmount.x * 0.85f).roundToInt()
                        val dy = (dragAmount.y * 0.85f).roundToInt()
                        if (dx != 0 || dy != 0) {
                            latestMouse(dx, dy, currentBtnMask())
                        }
                    }
                },
        ) {
            Text(
                text = stringResource(R.string.kbd_ql_mouse_hint),
                color = theme.keyText.copy(alpha = 0.65f),
                fontFamily = WatermelonMono,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            QlMouseButton(
                label = "L",
                pressed = leftDown,
                theme = theme,
                modifier = Modifier.weight(1f),
                onPressedChange = { down ->
                    leftDown = down
                    latestMouse(0, 0, currentBtnMask())
                },
            )
            QlMouseButton(
                label = "R",
                pressed = rightDown,
                theme = theme,
                modifier = Modifier.weight(1f),
                onPressedChange = { down ->
                    rightDown = down
                    latestMouse(0, 0, currentBtnMask())
                },
            )
        }
    }
}

@Composable
private fun QlMouseButton(
    label: String,
    pressed: Boolean,
    theme: HardwareKeyboardTheme,
    modifier: Modifier = Modifier,
    onPressedChange: (Boolean) -> Unit,
) {
    val latestChange by rememberUpdatedState(onPressedChange)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (pressed) theme.activeBg else theme.keyAccentBg)
            .border(1.dp, theme.borderCol.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
            .pointerInput(label) {
                coroutineScope {
                    awaitPointerEventScope {
                        var isDown = false
                        while (true) {
                            val ev = awaitPointerEvent()
                            val anyDown = ev.changes.any { it.pressed }
                            if (anyDown != isDown) {
                                isDown = anyDown
                                latestChange(isDown)
                            }
                            ev.changes.forEach { it.consume() }
                        }
                    }
                }
            },
    ) {
        Text(
            text = label,
            color = if (pressed) theme.activeText else theme.keyText,
            fontFamily = WatermelonMono,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

@Composable
private fun KeyboardMatrixRow(
    keys: List<VKeyDef>,
    theme: HardwareKeyboardTheme,
    capsActive: Boolean,
    symActive: Boolean,
    ctrlActive: Boolean,
    altActive: Boolean,
    onKeyTouch: (VKeyDef, Boolean) -> Unit,
) {
    val latestOnKeyTouch by rememberUpdatedState(onKeyTouch)
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        keys.forEach { keyDef ->
            var pressed by remember { mutableStateOf(false) }
            val stickyOn = (keyDef.vkey == NativeCore.VKEY_CAPS_SHIFT && capsActive) ||
                (keyDef.vkey == NativeCore.VKEY_SYMBOL_SHIFT && symActive) ||
                (keyDef.vkey == NativeCore.VKEY_CTRL && ctrlActive) ||
                (keyDef.vkey == NativeCore.VKEY_ALT && altActive)
            val active = pressed || stickyOn
            val bg = when {
                active -> theme.activeBg
                keyDef.accent -> theme.keyAccentBg
                else -> theme.keyBg
            }
            val fg = if (active) theme.activeText else theme.keyText

            Box(
                modifier = Modifier
                    .weight(keyDef.weight)
                    .height(36.dp)
                    .clip(RoundedCornerShape(if (theme.membraneTopStrip) 3.dp else 6.dp))
                    .background(bg)
                    .border(
                        width = if (theme.membraneTopStrip) 1.dp else 0.8.dp,
                        color = if (active) theme.activeBg else theme.borderCol.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(if (theme.membraneTopStrip) 3.dp else 6.dp),
                    )
                    .pointerInput(keyDef.vkey, keyDef.label) {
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
                if (theme.membraneTopStrip && !active) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color(0xFFE5E7EB)),
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = keyDef.label,
                        color = fg,
                        fontFamily = WatermelonMono,
                        fontSize = if (keyDef.label.length > 2) 8.5.sp else 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                    if (keyDef.subLegend.isNotEmpty()) {
                        Text(
                            text = keyDef.subLegend,
                            color = if (active) fg.copy(alpha = 0.8f) else theme.subLegendColor,
                            fontFamily = WatermelonMono,
                            fontSize = 6.2.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
