@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.MagicActionType
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicEmulatorAction
import com.stormspectrum.emulator.model.MagicWidgetShape
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val MAGIC_COLOR_SWATCHES: List<Long> = listOf(
    0xFF10B981, // Emerald
    0xFF06B6D4, // Cyan
    0xFF3B82F6, // Sapphire
    0xFF6366F1, // Indigo
    0xFFA855F7, // Violet
    0xFFEC4899, // Magenta
    0xFFEF4444, // Crimson
    0xFFF97316, // Orange
    0xFFF59E0B, // Amber
    0xFF84CC16, // Lime
    0xFF64748B, // Slate
    0xFFE2E8F0, // Frost
)

private val MAGIC_DIAMOND_SHAPE: Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, 0f)
    lineTo(w, h * 0.5f)
    lineTo(w * 0.5f, h)
    lineTo(0f, h * 0.5f)
    close()
}

private val MAGIC_HEXAGON_SHAPE: Shape = GenericShape { size, _ ->
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val rx = size.width * 0.5f
    val ry = size.height * 0.5f
    for (i in 0 until 6) {
        val angle = (PI / 3.0) * i - (PI / 2.0)
        val x = cx + (rx * cos(angle)).toFloat()
        val y = cy + (ry * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

fun MagicWidgetShape.toComposeShape(): Shape = when (this) {
    MagicWidgetShape.CIRCLE -> CircleShape
    MagicWidgetShape.ROUNDED_SQUARE -> RoundedCornerShape(14.dp)
    MagicWidgetShape.PILL -> RoundedCornerShape(50)
    MagicWidgetShape.DIAMOND -> MAGIC_DIAMOND_SHAPE
    MagicWidgetShape.HEXAGON -> MAGIC_HEXAGON_SHAPE
}

internal data class MagicVkeyEntry(
    val code: Int,
    val shortLabel: String,
    val group: String,
)

internal val VKEY_CATALOG: List<MagicVkeyEntry> = listOf(
    MagicVkeyEntry(NativeCore.VKEY_SPACE, "SPACE", "Core"),
    MagicVkeyEntry(NativeCore.VKEY_ENTER, "ENTER", "Core"),
    MagicVkeyEntry(NativeCore.VKEY_CAPS_SHIFT, "CAPS", "Core"),
    MagicVkeyEntry(NativeCore.VKEY_SYMBOL_SHIFT, "SYM", "Core"),
    MagicVkeyEntry(NativeCore.VKEY_BREAK, "BREAK", "Core"),
    MagicVkeyEntry(NativeCore.VKEY_BACKSPACE, "BKSP", "Core"),
    MagicVkeyEntry(NativeCore.VKEY_UP, "UP", "Nav"),
    MagicVkeyEntry(NativeCore.VKEY_DOWN, "DOWN", "Nav"),
    MagicVkeyEntry(NativeCore.VKEY_LEFT, "LEFT", "Nav"),
    MagicVkeyEntry(NativeCore.VKEY_RIGHT, "RIGHT", "Nav"),
    MagicVkeyEntry(NativeCore.VKEY_ESC, "ESC", "Nav"),
    MagicVkeyEntry(NativeCore.VKEY_TAB, "TAB", "Nav"),
    MagicVkeyEntry(NativeCore.VKEY_EDIT, "EDIT", "Nav"),
    MagicVkeyEntry(NativeCore.VKEY_EXTEND, "EXT", "Nav"),
    MagicVkeyEntry(NativeCore.VKEY_GRAPH, "GRAPH", "Nav"),
    MagicVkeyEntry(NativeCore.VKEY_CTRL, "CTRL", "Nav"),
    MagicVkeyEntry(NativeCore.VKEY_ALT, "ALT", "Nav"),
    MagicVkeyEntry(NativeCore.VKEY_F1, "F1", "Fn"),
    MagicVkeyEntry(NativeCore.VKEY_F2, "F2", "Fn"),
    MagicVkeyEntry(NativeCore.VKEY_F3, "F3", "Fn"),
    MagicVkeyEntry(NativeCore.VKEY_F4, "F4", "Fn"),
    MagicVkeyEntry(NativeCore.VKEY_F5, "F5", "Fn"),
    MagicVkeyEntry(NativeCore.VKEY_0, "0", "Num"),
    MagicVkeyEntry(NativeCore.VKEY_1, "1", "Num"),
    MagicVkeyEntry(NativeCore.VKEY_2, "2", "Num"),
    MagicVkeyEntry(NativeCore.VKEY_3, "3", "Num"),
    MagicVkeyEntry(NativeCore.VKEY_4, "4", "Num"),
    MagicVkeyEntry(NativeCore.VKEY_5, "5", "Num"),
    MagicVkeyEntry(NativeCore.VKEY_6, "6", "Num"),
    MagicVkeyEntry(NativeCore.VKEY_7, "7", "Num"),
    MagicVkeyEntry(NativeCore.VKEY_8, "8", "Num"),
    MagicVkeyEntry(NativeCore.VKEY_9, "9", "Num"),
    MagicVkeyEntry(NativeCore.VKEY_A, "A", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_B, "B", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_C, "C", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_D, "D", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_E, "E", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_F, "F", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_G, "G", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_H, "H", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_I, "I", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_J, "J", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_K, "K", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_L, "L", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_M, "M", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_N, "N", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_O, "O", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_P, "P", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_Q, "Q", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_R, "R", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_S, "S", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_T, "T", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_U, "U", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_V, "V", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_W, "W", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_X, "X", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_Y, "Y", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_Z, "Z", "ABC"),
    MagicVkeyEntry(NativeCore.VKEY_COMMA, ",", "Sym"),
    MagicVkeyEntry(NativeCore.VKEY_PERIOD, ".", "Sym"),
    MagicVkeyEntry(NativeCore.VKEY_SLASH, "/", "Sym"),
    MagicVkeyEntry(NativeCore.VKEY_SEMICOLON, ";", "Sym"),
    MagicVkeyEntry(NativeCore.VKEY_QUOTE, "\"", "Sym"),
    MagicVkeyEntry(NativeCore.VKEY_MINUS, "-", "Sym"),
    MagicVkeyEntry(NativeCore.VKEY_EQUAL, "=", "Sym"),
    MagicVkeyEntry(NativeCore.VKEY_LBRACKET, "[", "Sym"),
    MagicVkeyEntry(NativeCore.VKEY_RBRACKET, "]", "Sym"),
    MagicVkeyEntry(NativeCore.VKEY_BACKSLASH, "\\", "Sym"),
)

private val VKEY_NAME_MAP: Map<Int, String> = VKEY_CATALOG.associate { it.code to it.shortLabel }

internal fun vkeyLabel(vkey: Int): String = VKEY_NAME_MAP[vkey] ?: "NONE"

internal val JOY_FLAG_OPTIONS: List<Pair<Int, String>> = listOf(
    NativeCore.JOY_UP to "UP",
    NativeCore.JOY_DOWN to "DOWN",
    NativeCore.JOY_LEFT to "LEFT",
    NativeCore.JOY_RIGHT to "RIGHT",
    NativeCore.JOY_FIRE1 to "FIRE 1",
    NativeCore.JOY_FIRE2 to "FIRE 2",
    NativeCore.JOY_FIRE3 to "FIRE 3",
)

internal fun joyMaskSummary(mask: Int): String {
    if (mask == 0) return "NONE"
    return JOY_FLAG_OPTIONS.filter { (flag, _) -> (mask and flag) != 0 }.joinToString("+") { it.second }
}

@StringRes
internal fun SpectrumJoystickMode.studioLabelRes(): Int = when (this) {
    SpectrumJoystickMode.AUTO -> R.string.joy_auto
    SpectrumJoystickMode.KEMPSTON -> R.string.joy_kempston
    SpectrumJoystickMode.SINCLAIR_1 -> R.string.joy_sinclair1
    SpectrumJoystickMode.SINCLAIR_2 -> R.string.joy_sinclair2
    SpectrumJoystickMode.CURSOR -> R.string.joy_cursor
    SpectrumJoystickMode.QAOP_SPACE -> R.string.joy_qaop_space
    SpectrumJoystickMode.ZX_KM_ENTER -> R.string.joy_zx_km_enter
    SpectrumJoystickMode.FULLER -> R.string.joy_fuller
    SpectrumJoystickMode.CUSTOM_KEYS -> R.string.joy_custom_redefine
}

@StringRes
internal fun MagicActionType.labelRes(): Int = when (this) {
    MagicActionType.KEY -> R.string.magic_act_single_key
    MagicActionType.KEY_COMBO -> R.string.magic_act_key_combo
    MagicActionType.JOYSTICK -> R.string.magic_act_joystick
    MagicActionType.TURBO_KEY -> R.string.magic_act_turbo_key
    MagicActionType.TEXT_MACRO -> R.string.magic_act_text_macro
    MagicActionType.EMULATOR_ACTION -> R.string.magic_act_emu_action
}

@StringRes
internal fun MagicWidgetShape.labelRes(): Int = when (this) {
    MagicWidgetShape.CIRCLE -> R.string.magic_shape_circle
    MagicWidgetShape.ROUNDED_SQUARE -> R.string.magic_shape_square
    MagicWidgetShape.PILL -> R.string.magic_shape_pill
    MagicWidgetShape.DIAMOND -> R.string.magic_shape_diamond
    MagicWidgetShape.HEXAGON -> R.string.magic_shape_hexagon
}

@StringRes
internal fun MagicEmulatorAction.labelRes(): Int = when (this) {
    MagicEmulatorAction.PAUSE -> R.string.magic_emu_pause
    MagicEmulatorAction.QUICK_SAVE -> R.string.magic_emu_quick_save
    MagicEmulatorAction.QUICK_LOAD -> R.string.magic_emu_quick_load
    MagicEmulatorAction.REWIND -> R.string.magic_emu_rewind
    MagicEmulatorAction.FAST_FORWARD -> R.string.magic_emu_fast_forward
    MagicEmulatorAction.TOGGLE_KEYBOARD -> R.string.magic_emu_keyboard
    MagicEmulatorAction.TAPE_DECK -> R.string.magic_emu_tape_deck
    MagicEmulatorAction.SCREENSHOT -> R.string.magic_emu_screenshot
    MagicEmulatorAction.RESET -> R.string.magic_emu_reset
}

@Composable
internal fun MagicButtonWidget.actionBadgeText(): String = when (actionType) {
    MagicActionType.KEY -> vkeyLabel(primaryKeyCode)
    MagicActionType.TURBO_KEY -> "TURBO ${vkeyLabel(primaryKeyCode)}"
    MagicActionType.KEY_COMBO -> {
        if (comboKeyCodes.isEmpty()) "NONE"
        else comboKeyCodes.joinToString("+") { vkeyLabel(it) }
    }
    MagicActionType.JOYSTICK -> "JOY ${joyMaskSummary(joyMask)}"
    MagicActionType.TEXT_MACRO -> macroText.replace("\n", " [ENT]").replace("\\n", " [ENT]").ifBlank { "MACRO" }
    MagicActionType.EMULATOR_ACTION -> stringResource(emuAction.labelRes())
}

@Composable
internal fun VkeyGridPicker(
    selectedGroup: String,
    onSelectGroup: (String) -> Unit,
    isSelected: (Int) -> Boolean,
    onPick: (Int) -> Unit,
) {
    val colors = watermelon
    val groups = remember { listOf("Core", "ABC", "Num", "Nav", "Fn", "Sym") }
    val keys = remember(selectedGroup) { VKEY_CATALOG.filter { it.group == selectedGroup } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp),) {
            groups.forEach { g ->
                StudioChip(
                    text = g,
                    selected = selectedGroup == g,
                    onClick = { onSelectGroup(g) },
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                .padding(8.dp),
        ) {
            keys.chunked(6).forEach { rowKeys ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowKeys.forEach { k ->
                        val active = isSelected(k.code)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.green else colors.surface3)
                                .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(8.dp))
                                .clickable { onPick(k.code) }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = k.shortLabel,
                                color = if (active) colors.onAccent else colors.text,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    repeat(6 - rowKeys.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun StudioSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        color = watermelon.text2,
        fontFamily = WatermelonMono,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
internal fun StudioChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.green else colors.surface2)
            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (selected) colors.onAccent else colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
internal fun StudioActionChip(
    text: String,
    icon: ImageVector,
    accent: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = watermelon
    val bg = when {
        danger -> colors.red.copy(alpha = 0.16f)
        accent -> colors.greenDim
        else -> colors.surface2
    }
    val border = when {
        danger -> colors.red.copy(alpha = 0.55f)
        accent -> colors.green
        else -> colors.line
    }
    val fg = when {
        danger -> colors.red
        accent -> colors.green
        else -> colors.text
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
        Text(
            text = text,
            color = fg,
            fontFamily = SpaceGrotesk,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
internal fun StudioToggleRow(
    title: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
            .clickable { onToggle(!checked) }
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Text(
            text = title,
            color = colors.text,
            fontFamily = Manrope,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .padding(start = 0.dp, end = 8.dp, top = 0.dp, bottom = 0.dp),
        )
        StormDsSwitch(checked = checked, onCheckedChange = onToggle)
    }
}

@Composable
internal fun StudioSliderCard(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = label,
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 0.dp, end = 8.dp, top = 0.dp, bottom = 0.dp),
            )
            Text(
                text = valueText,
                color = colors.green,
                fontFamily = WatermelonMono,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                thumbColor = colors.green,
                activeTrackColor = colors.green,
                inactiveTrackColor = colors.surface3,
            ),
        )
    }
}
