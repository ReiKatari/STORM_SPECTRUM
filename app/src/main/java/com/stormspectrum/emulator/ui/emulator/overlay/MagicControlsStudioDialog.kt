package com.stormspectrum.emulator.ui.emulator.overlay

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.MagicActionType
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicControlProfile
import com.stormspectrum.emulator.model.MagicEmulatorAction
import com.stormspectrum.emulator.model.MagicWidgetShape
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore
import java.util.UUID
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val MAGIC_COLOR_SWATCHES: List<Long> = listOf(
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

private val JOY_FLAG_OPTIONS: List<Pair<Int, String>> = listOf(
    NativeCore.JOY_UP to "UP",
    NativeCore.JOY_DOWN to "DOWN",
    NativeCore.JOY_LEFT to "LEFT",
    NativeCore.JOY_RIGHT to "RIGHT",
    NativeCore.JOY_FIRE1 to "FIRE 1",
    NativeCore.JOY_FIRE2 to "FIRE 2",
    NativeCore.JOY_FIRE3 to "FIRE 3",
)

private fun joyMaskSummary(mask: Int): String {
    if (mask == 0) return "NONE"
    return JOY_FLAG_OPTIONS.filter { (flag, _) -> (mask and flag) != 0 }.joinToString("+") { it.second }
}

@StringRes
private fun SpectrumJoystickMode.studioLabelRes(): Int = when (this) {
    SpectrumJoystickMode.AUTO -> R.string.joy_auto
    SpectrumJoystickMode.KEMPSTON -> R.string.joy_kempston
    SpectrumJoystickMode.SINCLAIR_1 -> R.string.joy_sinclair1
    SpectrumJoystickMode.SINCLAIR_2 -> R.string.joy_sinclair2
    SpectrumJoystickMode.CURSOR -> R.string.joy_cursor
    SpectrumJoystickMode.QAOP_SPACE -> R.string.joy_qaop_space
    SpectrumJoystickMode.ZX_KM_ENTER -> R.string.joy_zx_km_enter
}

@StringRes
private fun MagicActionType.labelRes(): Int = when (this) {
    MagicActionType.KEY -> R.string.magic_act_single_key
    MagicActionType.KEY_COMBO -> R.string.magic_act_key_combo
    MagicActionType.JOYSTICK -> R.string.magic_act_joystick
    MagicActionType.TURBO_KEY -> R.string.magic_act_turbo_key
    MagicActionType.TEXT_MACRO -> R.string.magic_act_text_macro
    MagicActionType.EMULATOR_ACTION -> R.string.magic_act_emu_action
}

@StringRes
private fun MagicWidgetShape.labelRes(): Int = when (this) {
    MagicWidgetShape.CIRCLE -> R.string.magic_shape_circle
    MagicWidgetShape.ROUNDED_SQUARE -> R.string.magic_shape_square
    MagicWidgetShape.PILL -> R.string.magic_shape_pill
    MagicWidgetShape.DIAMOND -> R.string.magic_shape_diamond
    MagicWidgetShape.HEXAGON -> R.string.magic_shape_hexagon
}

@StringRes
private fun MagicEmulatorAction.labelRes(): Int = when (this) {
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
private fun MagicButtonWidget.actionBadgeText(): String = when (actionType) {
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
fun MagicControlsStudioDialog(
    system: SpectrumSystem,
    romKey: String,
    gameTitle: String,
    detectedSchemeName: String? = null,
    onOpenPositionEditor: (profileId: String) -> Unit,
    onProfileChanged: ((MagicControlProfile?) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = watermelon

    LaunchedEffect(Unit) {
        MagicProfileRepository.init(context)
    }

    val profiles by MagicProfileRepository.profilesState
    val romBindings by MagicProfileRepository.romBindingsState
    val overlayProfile = SpectrumPrefs.overlayStates[system] ?: SpectrumPrefs.defaultOverlayFor(system)
    val boundProfileId = romBindings[romKey]
    val boundProfile = remember(profiles, boundProfileId) {
        profiles.firstOrNull { it.id == boundProfileId }
    }

    var selectedProfileId by remember(boundProfileId, profiles) {
        mutableStateOf(
            boundProfileId?.takeIf { id -> profiles.any { it.id == id } }
                ?: profiles.firstOrNull()?.id
                ?: "",
        )
    }
    val activeProfile = remember(profiles, selectedProfileId) {
        profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.firstOrNull()
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var createStartWithTemplate by remember { mutableStateOf(false) }
    var pendingDeleteProfile by remember { mutableStateOf<MagicControlProfile?>(null) }
    var editingWidget by remember { mutableStateOf<MagicButtonWidget?>(null) }
    var isCreatingWidget by remember { mutableStateOf(false) }
    var showJsonDialog by remember { mutableStateOf(false) }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.magic_studio_title),
        subtitle = stringResource(R.string.magic_studio_subtitle),
        icon = Icons.Filled.AutoAwesome,
        iconTint = colors.green,
        maxWidth = 780.dp,
        maxHeightFraction = 0.88f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Active Game & Bound Profile Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.accentLine, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsEsports,
                            contentDescription = null,
                            tint = colors.green,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = gameTitle.ifBlank { system.fullName },
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (boundProfile != null) {
                                stringResource(R.string.magic_bound_profile_fmt, boundProfile.name)
                            } else {
                                stringResource(R.string.magic_no_bound_profile)
                            },
                            color = if (boundProfile != null) colors.green else colors.text2,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (!detectedSchemeName.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface3)
                            .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.magic_detected_scheme_fmt, detectedSchemeName),
                            color = colors.text2,
                            fontFamily = WatermelonMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Hide Standard Gamepad toggle (bound to active profile when present)
            if (activeProfile != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable {
                            val updated = MagicProfileRepository.saveProfile(
                                activeProfile.copy(hideDefaultGamepad = !activeProfile.hideDefaultGamepad),
                                context,
                            )
                            onProfileChanged?.invoke(updated)
                        }
                        .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.magic_hide_default_gamepad),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.magic_hide_default_gamepad_sub),
                            color = colors.text2,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                        )
                    }
                    StormDsSwitch(
                        checked = activeProfile.hideDefaultGamepad,
                        onCheckedChange = { checked ->
                            val updated = MagicProfileRepository.saveProfile(
                                activeProfile.copy(hideDefaultGamepad = checked),
                                context,
                            )
                            onProfileChanged?.invoke(updated)
                        },
                    )
                }
            }

            // Base Auto Scheme Selector
            StudioSectionHeader(stringResource(R.string.magic_base_auto_scheme))
            val activeJoyId = activeProfile?.baseJoystickMode ?: overlayProfile.joystickProtocol
            val activeJoyMode = SpectrumJoystickMode.fromId(activeJoyId)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                SpectrumJoystickMode.entries.forEach { mode ->
                    val selected = mode == activeJoyMode
                    StudioChip(
                        text = stringResource(mode.studioLabelRes()),
                        selected = selected,
                        onClick = {
                            if (activeProfile != null) {
                                val updated = MagicProfileRepository.saveProfile(
                                    activeProfile.copy(baseJoystickMode = mode.id),
                                    context,
                                )
                                onProfileChanged?.invoke(updated)
                            }
                            SpectrumPrefs.updateOverlayProfile(system) {
                                it.copy(joystickProtocol = mode.id)
                            }
                        },
                    )
                }
            }

            // Saved Profiles Switcher & Management
            StudioSectionHeader(stringResource(R.string.magic_saved_profiles))
            if (profiles.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    profiles.forEach { prof ->
                        val selected = prof.id == activeProfile?.id
                        val isBound = prof.id == boundProfileId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) colors.green else colors.surface2)
                                .border(
                                    1.dp,
                                    if (selected) colors.green else if (isBound) colors.accentLine else colors.line,
                                    RoundedCornerShape(10.dp),
                                )
                                .clickable { selectedProfileId = prof.id }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            if (isBound) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = if (selected) colors.onAccent else colors.green,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = prof.name,
                                color = if (selected) colors.onAccent else colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Profile Action Strip (New, Template, Duplicate, Delete, Bind/Unbind, JSON)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                StudioActionChip(
                    text = stringResource(R.string.magic_new_profile),
                    icon = Icons.Filled.Add,
                    accent = true,
                    onClick = {
                        createStartWithTemplate = false
                        showCreateDialog = true
                    },
                )
                StudioActionChip(
                    text = stringResource(R.string.magic_from_template),
                    icon = Icons.Filled.AutoAwesome,
                    onClick = {
                        createStartWithTemplate = true
                        showCreateDialog = true
                    },
                )
                if (activeProfile != null) {
                    val isBound = activeProfile.id == boundProfileId
                    StudioActionChip(
                        text = if (isBound) {
                            stringResource(R.string.magic_unbind_game)
                        } else {
                            stringResource(R.string.magic_bind_to_game)
                        },
                        icon = if (isBound) Icons.Filled.Check else Icons.Filled.Gamepad,
                        accent = !isBound,
                        onClick = {
                            if (isBound) {
                                MagicProfileRepository.unbindRom(romKey, context)
                                onProfileChanged?.invoke(null)
                            } else {
                                MagicProfileRepository.bindProfileToRom(romKey, activeProfile.id, context)
                                onProfileChanged?.invoke(activeProfile)
                            }
                        },
                    )
                    StudioActionChip(
                        text = stringResource(R.string.magic_duplicate),
                        icon = Icons.Filled.ContentCopy,
                        onClick = {
                            val dup = MagicProfileRepository.duplicateProfile(activeProfile.id, context = context)
                            if (dup != null) selectedProfileId = dup.id
                        },
                    )
                    StudioActionChip(
                        text = stringResource(R.string.magic_delete),
                        icon = Icons.Filled.Delete,
                        danger = true,
                        onClick = { pendingDeleteProfile = activeProfile },
                    )
                }
                StudioActionChip(
                    text = "${stringResource(R.string.magic_import_json)} / ${stringResource(R.string.magic_export_json)}",
                    icon = Icons.Filled.Upload,
                    onClick = { showJsonDialog = true },
                )
            }

            // Widgets List for Active Profile
            if (activeProfile != null) {
                StudioSectionHeader(
                    stringResource(R.string.magic_widgets_section_fmt, activeProfile.widgets.size),
                )

                if (activeProfile.widgets.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.magic_no_widgets_hint),
                            color = colors.text2,
                            fontFamily = Manrope,
                            fontSize = 12.5.sp,
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        activeProfile.widgets.forEach { widget ->
                            val swatchColor = Color(widget.colorHex)
                            val iconTint = if (swatchColor.luminance() > 0.55f) Color(0xFF0A0A0F) else Color.White
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                                    .clickable {
                                        isCreatingWidget = false
                                        editingWidget = widget
                                    }
                                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(widget.shape.toComposeShape())
                                        .background(swatchColor.copy(alpha = (widget.opacityPercent / 100f).coerceIn(0.25f, 1f)))
                                        .border(1.dp, Color.White.copy(alpha = 0.35f), widget.shape.toComposeShape()),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (widget.showIcon) {
                                        MagicButtonIcon(
                                            iconId = widget.iconId,
                                            tint = iconTint,
                                            size = 18.dp,
                                        )
                                    } else {
                                        Text(
                                            text = widget.label.take(3),
                                            color = iconTint,
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = widget.label.ifBlank { findMagicIcon(widget.iconId).label },
                                        color = colors.text,
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(colors.surface3)
                                                .border(1.dp, colors.line, RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp),
                                        ) {
                                            Text(
                                                text = widget.actionBadgeText(),
                                                color = colors.green,
                                                fontFamily = WatermelonMono,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                            )
                                        }
                                        Text(
                                            text = "${widget.sizeDp}dp",
                                            color = colors.text3,
                                            fontFamily = WatermelonMono,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        isCreatingWidget = false
                                        editingWidget = widget
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        tint = colors.text2,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val updated = MagicProfileRepository.removeWidget(activeProfile.id, widget.id, context)
                                        onProfileChanged?.invoke(updated)
                                    },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = stringResource(R.string.magic_delete),
                                        tint = colors.red,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Primary Action Row: + Add Button & Arrange on Screen
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.green)
                            .clickable {
                                isCreatingWidget = true
                                val (px, py) = OverlayLayoutGeometry.findFreeWidgetSpot(system, overlayProfile, activeProfile.widgets, isLandscape = false)
                                val (lx, ly) = OverlayLayoutGeometry.findFreeWidgetSpot(system, overlayProfile, activeProfile.widgets, isLandscape = true)
                                editingWidget = MagicButtonWidget(
                                    id = "mw_${UUID.randomUUID().toString().take(8)}",
                                    label = "BTN ${activeProfile.widgets.size + 1}",
                                    iconId = "bolt",
                                    actionType = MagicActionType.KEY,
                                    primaryKeyCode = NativeCore.VKEY_SPACE,
                                    portraitX = px,
                                    portraitY = py,
                                    landscapeX = lx,
                                    landscapeY = ly,
                                )
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(17.dp))
                            Text(
                                text = stringResource(R.string.magic_add_button),
                                color = colors.onAccent,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.green, RoundedCornerShape(12.dp))
                            .clickable {
                                if (boundProfileId != activeProfile.id) {
                                    MagicProfileRepository.bindProfileToRom(romKey, activeProfile.id, context)
                                    onProfileChanged?.invoke(activeProfile)
                                }
                                onOpenPositionEditor(activeProfile.id)
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.OpenWith, contentDescription = null, tint = colors.green, modifier = Modifier.size(17.dp))
                            Text(
                                text = stringResource(R.string.magic_arrange_on_screen),
                                color = colors.green,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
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

    if (showCreateDialog) {
        CreateProfileDialog(
            system = system,
            defaultGameName = gameTitle,
            preferTemplates = createStartWithTemplate,
            onCreated = { created ->
                selectedProfileId = created.id
                if (romKey.isNotBlank() && boundProfileId == null) {
                    MagicProfileRepository.bindProfileToRom(romKey, created.id, context)
                    onProfileChanged?.invoke(created)
                }
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    val deleteTarget = pendingDeleteProfile
    if (deleteTarget != null) {
        ConfirmDeleteProfileDialog(
            profile = deleteTarget,
            onConfirm = {
                MagicProfileRepository.deleteProfile(deleteTarget.id, context)
                if (selectedProfileId == deleteTarget.id) {
                    selectedProfileId = MagicProfileRepository.profilesState.value.firstOrNull()?.id.orEmpty()
                }
                if (boundProfileId == deleteTarget.id) {
                    onProfileChanged?.invoke(null)
                }
                pendingDeleteProfile = null
            },
            onDismiss = { pendingDeleteProfile = null },
        )
    }

    val widgetToEdit = editingWidget
    if (widgetToEdit != null && activeProfile != null) {
        MagicButtonBuilderDialog(
            initialWidget = widgetToEdit,
            isNew = isCreatingWidget,
            onSave = { savedWidget ->
                val updated = MagicProfileRepository.upsertWidget(activeProfile.id, savedWidget, context)
                onProfileChanged?.invoke(updated)
                editingWidget = null
            },
            onDismiss = { editingWidget = null },
        )
    }

    if (showJsonDialog) {
        ProfileJsonTransferDialog(
            activeProfile = activeProfile,
            onImported = { imported ->
                imported.firstOrNull()?.let { first ->
                    selectedProfileId = first.id
                }
                showJsonDialog = false
            },
            onDismiss = { showJsonDialog = false },
        )
    }
}

@Composable
private fun CreateProfileDialog(
    system: SpectrumSystem,
    defaultGameName: String,
    preferTemplates: Boolean,
    onCreated: (MagicControlProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = watermelon
    val templates = remember { MagicProfileRepository.getTemplates() }
    var selectedTemplateId by remember {
        mutableStateOf(if (preferTemplates) templates.first().id else "tpl_empty")
    }
    var nameInput by remember {
        mutableStateOf(
            defaultGameName.takeIf { it.isNotBlank() }?.let { "$it Custom" }
                ?: "${system.label} Custom",
        )
    }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.magic_create_profile_title),
        subtitle = system.fullName,
        icon = Icons.Filled.AutoAwesome,
        maxWidth = 560.dp,
        maxHeightFraction = 0.80f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it },
                label = { Text(stringResource(R.string.magic_profile_name_label), fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    textColor = colors.text,
                    focusedBorderColor = colors.green,
                    unfocusedBorderColor = colors.line,
                    focusedLabelColor = colors.green,
                    unfocusedLabelColor = colors.text2,
                ),
            )

            StudioSectionHeader(stringResource(R.string.magic_choose_template))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                templates.forEach { tpl ->
                    val selected = tpl.id == selectedTemplateId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.greenDim else colors.surface2)
                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable {
                                selectedTemplateId = tpl.id
                                if (preferTemplates) nameInput = tpl.name
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tpl.name,
                                color = if (selected) colors.green else colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.magic_widgets_section_fmt, tpl.widgets.size),
                                color = colors.text2,
                                fontFamily = WatermelonMono,
                                fontSize = 10.5.sp,
                            )
                        }
                        if (selected) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.green)
                    .clickable {
                        val created = MagicProfileRepository.createFromTemplate(
                            templateId = selectedTemplateId,
                            customName = nameInput,
                            systemId = system.sysId,
                            context = context,
                        )
                        onCreated(created)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.magic_create_action),
                    color = colors.onAccent,
                    fontFamily = SpaceGrotesk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ConfirmDeleteProfileDialog(
    profile: MagicControlProfile,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.magic_delete_profile_title),
        icon = Icons.Filled.Delete,
        iconTint = colors.red,
        maxWidth = 460.dp,
        maxHeightFraction = 0.55f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.magic_delete_profile_msg_fmt, profile.name),
                color = colors.text,
                fontFamily = Manrope,
                fontSize = 13.5.sp,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .clickable { onDismiss() }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.red)
                        .clickable { onConfirm() }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.magic_delete),
                        color = Color.White,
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
private fun ProfileJsonTransferDialog(
    activeProfile: MagicControlProfile?,
    onImported: (List<MagicControlProfile>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = watermelon
    var jsonInput by remember {
        mutableStateOf(
            if (activeProfile != null) {
                MagicProfileRepository.exportProfilesJson(setOf(activeProfile.id))
            } else {
                MagicProfileRepository.exportProfilesJson()
            },
        )
    }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.magic_import_export_title),
        icon = Icons.Filled.Download,
        maxWidth = 600.dp,
        maxHeightFraction = 0.78f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = jsonInput,
                onValueChange = { jsonInput = it },
                label = { Text(stringResource(R.string.magic_json_paste_hint), fontSize = 12.sp) },
                minLines = 5,
                maxLines = 9,
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    textColor = colors.text,
                    focusedBorderColor = colors.green,
                    unfocusedBorderColor = colors.line,
                    focusedLabelColor = colors.green,
                    unfocusedLabelColor = colors.text2,
                ),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .clickable {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("magic_profile", jsonInput))
                            Toast.makeText(context, context.getString(R.string.magic_json_copied), Toast.LENGTH_SHORT).show()
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.magic_copy_clipboard),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.green)
                        .clickable {
                            val res = MagicProfileRepository.importProfilesJson(jsonInput, context = context)
                            if (res.isEmpty()) {
                                Toast.makeText(context, context.getString(R.string.magic_json_invalid), Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.magic_json_imported_fmt, res.size),
                                    Toast.LENGTH_SHORT,
                                ).show()
                                onImported(res)
                            }
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.magic_import_action),
                        color = colors.onAccent,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun MagicButtonBuilderDialog(
    initialWidget: MagicButtonWidget,
    isNew: Boolean,
    onSave: (MagicButtonWidget) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    var label by remember(initialWidget.id) { mutableStateOf(initialWidget.label) }
    var iconId by remember(initialWidget.id) { mutableStateOf(initialWidget.iconId) }
    var actionType by remember(initialWidget.id) { mutableStateOf(initialWidget.actionType) }
    var primaryKeyCode by remember(initialWidget.id) { mutableIntStateOf(initialWidget.primaryKeyCode) }
    var comboKeyCodes by remember(initialWidget.id) { mutableStateOf(initialWidget.comboKeyCodes) }
    var joyMask by remember(initialWidget.id) { mutableIntStateOf(initialWidget.joyMask) }
    var macroText by remember(initialWidget.id) { mutableStateOf(initialWidget.macroText) }
    var emuAction by remember(initialWidget.id) { mutableStateOf(initialWidget.emuAction) }
    var toggleMode by remember(initialWidget.id) { mutableStateOf(initialWidget.toggleMode) }
    var shape by remember(initialWidget.id) { mutableStateOf(initialWidget.shape) }
    var colorHex by remember(initialWidget.id) { mutableStateOf(initialWidget.colorHex) }
    var sizeDp by remember(initialWidget.id) { mutableIntStateOf(initialWidget.sizeDp) }
    var opacityPercent by remember(initialWidget.id) { mutableIntStateOf(initialWidget.opacityPercent) }
    var showIcon by remember(initialWidget.id) { mutableStateOf(initialWidget.showIcon) }
    var showLabel by remember(initialWidget.id) { mutableStateOf(initialWidget.showLabel) }

    var selectedIconCategory by remember { mutableStateOf<MagicIconCategory?>(null) }
    var selectedKeyGroup by remember { mutableStateOf("Core") }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(
            if (isNew) R.string.magic_builder_title_add else R.string.magic_builder_title_edit,
        ),
        icon = Icons.Filled.Edit,
        iconTint = colors.green,
        maxWidth = 760.dp,
        maxHeightFraction = 0.90f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live Button Preview Card
            StudioSectionHeader(stringResource(R.string.magic_builder_preview))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                val previewColor = Color(colorHex)
                val contentTint = if (previewColor.luminance() > 0.55f) Color(0xFF0A0A0F) else Color.White
                val previewShape = shape.toComposeShape()
                val baseDp = sizeDp.coerceIn(40, 88)
                val previewW = if (shape == MagicWidgetShape.PILL) (baseDp * 1.45f).dp else baseDp.dp
                val previewH = if (shape == MagicWidgetShape.PILL) (baseDp * 0.78f).dp else baseDp.dp

                Box(
                    modifier = Modifier
                        .size(width = previewW, height = previewH)
                        .alpha((opacityPercent / 100f).coerceIn(0.25f, 1f))
                        .clip(previewShape)
                        .background(previewColor)
                        .border(if (toggleMode) 2.5.dp else 1.5.dp, Color.White.copy(alpha = 0.65f), previewShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        if (showIcon) {
                            MagicButtonIcon(
                                iconId = iconId,
                                tint = contentTint,
                                size = (baseDp * 0.40f).dp,
                            )
                        }
                        if (showLabel && label.isNotBlank()) {
                            Text(
                                text = label.take(8),
                                color = contentTint,
                                fontFamily = SpaceGrotesk,
                                fontSize = if (showIcon) 9.5.sp else 12.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Label Input + Show Icon / Show Label / Toggle Mode switches
            OutlinedTextField(
                value = label,
                onValueChange = { if (it.length <= 16) label = it },
                label = { Text(stringResource(R.string.magic_button_label), fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    textColor = colors.text,
                    focusedBorderColor = colors.green,
                    unfocusedBorderColor = colors.line,
                    focusedLabelColor = colors.green,
                    unfocusedLabelColor = colors.text2,
                ),
            )

            StudioToggleRow(
                title = stringResource(R.string.magic_show_icon),
                checked = showIcon,
                onToggle = { showIcon = it },
            )
            StudioToggleRow(
                title = stringResource(R.string.magic_show_label),
                checked = showLabel,
                onToggle = { showLabel = it },
            )
            StudioToggleRow(
                title = stringResource(R.string.magic_toggle_mode),
                checked = toggleMode,
                onToggle = { toggleMode = it },
            )

            // 72-Icon Categorized Grid Picker
            val filteredIcons = remember(selectedIconCategory) {
                if (selectedIconCategory == null) ALL_MAGIC_ICONS
                else ALL_MAGIC_ICONS.filter { it.category == selectedIconCategory }
            }
            StudioSectionHeader(stringResource(R.string.magic_icon_picker_fmt, ALL_MAGIC_ICONS.size))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                StudioChip(
                    text = stringResource(R.string.magic_icon_cat_all),
                    selected = selectedIconCategory == null,
                    onClick = { selectedIconCategory = null },
                )
                MagicIconCategory.entries.forEach { cat ->
                    StudioChip(
                        text = stringResource(cat.labelRes),
                        selected = selectedIconCategory == cat,
                        onClick = { selectedIconCategory = cat },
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
                filteredIcons.chunked(6).forEach { rowIcons ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowIcons.forEach { item ->
                            val selected = item.id == iconId
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) colors.greenDim else colors.surface3)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(9.dp))
                                    .clickable { iconId = item.id }
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                            ) {
                                MagicButtonIcon(
                                    iconId = item.id,
                                    tint = if (selected) colors.green else colors.text,
                                    size = 20.dp,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = item.label,
                                    color = if (selected) colors.green else colors.text3,
                                    fontFamily = WatermelonMono,
                                    fontSize = 8.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        repeat(6 - rowIcons.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Action Type Selector
            StudioSectionHeader(stringResource(R.string.magic_action_type_section))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MagicActionType.entries.chunked(3).forEach { rowTypes ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowTypes.forEach { t ->
                            val selected = actionType == t
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.green else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable { actionType = t }
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(t.labelRes()),
                                    color = if (selected) colors.onAccent else colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        repeat(3 - rowTypes.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Dynamic Payload Picker for Action Type
            when (actionType) {
                MagicActionType.KEY,
                MagicActionType.TURBO_KEY -> {
                    StudioSectionHeader(stringResource(R.string.magic_select_key))
                    VkeyGridPicker(
                        selectedGroup = selectedKeyGroup,
                        onSelectGroup = { selectedKeyGroup = it },
                        isSelected = { it == primaryKeyCode },
                        onPick = { code ->
                            primaryKeyCode = code
                            if (label.isBlank() || label.startsWith("BTN ")) {
                                label = vkeyLabel(code)
                            }
                        },
                    )
                }

                MagicActionType.KEY_COMBO -> {
                    StudioSectionHeader(stringResource(R.string.magic_select_combo_fmt, comboKeyCodes.size))
                    if (comboKeyCodes.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            comboKeyCodes.forEach { code ->
                                StudioChip(
                                    text = "${vkeyLabel(code)} x",
                                    selected = true,
                                    onClick = { comboKeyCodes = comboKeyCodes.filterNot { it == code } },
                                )
                            }
                        }
                    }
                    VkeyGridPicker(
                        selectedGroup = selectedKeyGroup,
                        onSelectGroup = { selectedKeyGroup = it },
                        isSelected = { it in comboKeyCodes },
                        onPick = { code ->
                            comboKeyCodes = if (code in comboKeyCodes) {
                                comboKeyCodes.filterNot { it == code }
                            } else if (comboKeyCodes.size < 4) {
                                comboKeyCodes + code
                            } else {
                                comboKeyCodes.drop(1) + code
                            }
                        },
                    )
                }

                MagicActionType.JOYSTICK -> {
                    StudioSectionHeader(stringResource(R.string.magic_select_joy_mask))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        JOY_FLAG_OPTIONS.chunked(4).forEach { rowFlags ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                rowFlags.forEach { (flag, title) ->
                                    val active = (joyMask and flag) != 0
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (active) colors.green else colors.surface2)
                                            .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(10.dp))
                                            .clickable {
                                                joyMask = if (active) (joyMask and flag.inv()) else (joyMask or flag)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 9.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = title,
                                            color = if (active) colors.onAccent else colors.text,
                                            fontFamily = WatermelonMono,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                repeat(4 - rowFlags.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                MagicActionType.TEXT_MACRO -> {
                    OutlinedTextField(
                        value = macroText,
                        onValueChange = { macroText = it },
                        label = { Text(stringResource(R.string.magic_macro_input_label), fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = colors.text,
                            focusedBorderColor = colors.green,
                            unfocusedBorderColor = colors.line,
                            focusedLabelColor = colors.green,
                            unfocusedLabelColor = colors.text2,
                        ),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        listOf("LOAD \"\"\n", "RUN\n", "LIST\n", "CAT\n", "LOOK\n", "TAKE ", "USE ", "INV\n").forEach { preset ->
                            StudioChip(
                                text = preset.replace("\n", " [ENT]"),
                                selected = macroText == preset,
                                onClick = { macroText = preset },
                            )
                        }
                    }
                }

                MagicActionType.EMULATOR_ACTION -> {
                    StudioSectionHeader(stringResource(R.string.magic_select_emu_action))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MagicEmulatorAction.entries.chunked(3).forEach { rowActs ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                rowActs.forEach { act ->
                                    val selected = emuAction == act
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) colors.green else colors.surface2)
                                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                            .clickable { emuAction = act }
                                            .padding(horizontal = 6.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(act.labelRes()),
                                            color = if (selected) colors.onAccent else colors.text,
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                repeat(3 - rowActs.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Shape Selector (5 shapes)
            StudioSectionHeader(stringResource(R.string.magic_shape_section))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                MagicWidgetShape.entries.forEach { s ->
                    val selected = shape == s
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.greenDim else colors.surface2)
                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable { shape = s }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = if (s == MagicWidgetShape.PILL) 22.dp else 16.dp, height = 16.dp)
                                .clip(s.toComposeShape())
                                .background(if (selected) colors.green else colors.text2),
                        )
                        Text(
                            text = stringResource(s.labelRes()),
                            color = if (selected) colors.green else colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // 12 Color Swatches
            StudioSectionHeader(stringResource(R.string.magic_color_section))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MAGIC_COLOR_SWATCHES.chunked(6).forEach { rowColors ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowColors.forEach { hex ->
                            val selected = colorHex == hex
                            val swatch = Color(hex)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color.White else colors.line,
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable { colorHex = hex },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = if (swatch.luminance() > 0.55f) Color(0xFF0A0A0F) else Color.White,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Natural-height Size & Opacity Slider Cards
            StudioSliderCard(
                label = stringResource(R.string.magic_size_dp),
                valueText = "${sizeDp} dp",
                value = sizeDp.toFloat(),
                range = 40f..88f,
                onChange = { sizeDp = it.toInt().coerceIn(40, 88) },
            )
            StudioSliderCard(
                label = stringResource(R.string.magic_opacity_pct),
                valueText = "$opacityPercent%",
                value = opacityPercent.toFloat(),
                range = 25f..100f,
                onChange = { opacityPercent = it.toInt().coerceIn(25, 100) },
            )

            // Save Custom Button CTA
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.green)
                    .clickable {
                        onSave(
                            initialWidget.copy(
                                label = label.trim().ifBlank { findMagicIcon(iconId).label },
                                iconId = iconId,
                                actionType = actionType,
                                primaryKeyCode = primaryKeyCode,
                                comboKeyCodes = comboKeyCodes,
                                joyMask = joyMask,
                                macroText = macroText.replace("\\n", "\n"),
                                emuAction = emuAction,
                                toggleMode = toggleMode,
                                shape = shape,
                                colorHex = colorHex,
                                sizeDp = sizeDp,
                                opacityPercent = opacityPercent,
                                showIcon = showIcon,
                                showLabel = showLabel,
                            ),
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.magic_save_button),
                        color = colors.onAccent,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun VkeyGridPicker(
    selectedGroup: String,
    onSelectGroup: (String) -> Unit,
    isSelected: (Int) -> Boolean,
    onPick: (Int) -> Unit,
) {
    val colors = watermelon
    val groups = remember { listOf("Core", "ABC", "Num", "Nav", "Fn", "Sym") }
    val keys = remember(selectedGroup) { VKEY_CATALOG.filter { it.group == selectedGroup } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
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
private fun StudioSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        color = watermelon.text2,
        fontFamily = WatermelonMono,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun StudioChip(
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
private fun StudioActionChip(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
private fun StudioToggleRow(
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
private fun StudioSliderCard(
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
