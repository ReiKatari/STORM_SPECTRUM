package com.stormspectrum.emulator.ui.settings

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.PhysicalAction
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

private val JOYSTICK_ACTIONS = listOf(
    PhysicalAction.UP,
    PhysicalAction.DOWN,
    PhysicalAction.LEFT,
    PhysicalAction.RIGHT,
    PhysicalAction.FIRE1,
    PhysicalAction.FIRE2,
    PhysicalAction.FIRE3,
    PhysicalAction.ENTER,
    PhysicalAction.SPACE,
)

private val HOTKEY_ACTIONS = listOf(
    PhysicalAction.KEYBOARD,
    PhysicalAction.TAPE_TOGGLE,
    PhysicalAction.FAST_FORWARD,
    PhysicalAction.REWIND,
    PhysicalAction.QUICK_SAVE,
    PhysicalAction.QUICK_LOAD,
)

@Composable
fun PhysicalInputSetupContent(
    capturingAction: PhysicalAction?,
    onStartCapture: (PhysicalAction) -> Unit,
    onMappingsChanged: () -> Unit = {},
) {
    val colors = watermelon
    var refreshTick by remember { mutableIntStateOf(0) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.input_mapping_hint),
            color = colors.text2,
            fontSize = 12.sp,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .clickable {
                        SpectrumPrefs.resetKeyMappings()
                        refreshTick++
                        onMappingsChanged()
                    }
                    .padding(vertical = 9.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Restore, contentDescription = null, tint = colors.green, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.input_reset_defaults), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                    .clickable {
                        SpectrumPrefs.clearAllKeyMappings()
                        refreshTick++
                        onMappingsChanged()
                    }
                    .padding(vertical = 9.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.input_clear_all), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        SectionCaption(stringResource(R.string.input_section_joystick))
        JOYSTICK_ACTIONS.forEach { action ->
            MappingRow(
                action = action,
                refreshTick = refreshTick,
                capturing = capturingAction == action,
                onTap = { onStartCapture(action) },
                onClear = {
                    SpectrumPrefs.clearKeyCodeForAction(action)
                    refreshTick++
                    onMappingsChanged()
                },
            )
        }

        Spacer(Modifier.height(4.dp))
        SectionCaption(stringResource(R.string.input_section_hotkeys))
        HOTKEY_ACTIONS.forEach { action ->
            MappingRow(
                action = action,
                refreshTick = refreshTick,
                capturing = capturingAction == action,
                onTap = { onStartCapture(action) },
                onClear = {
                    SpectrumPrefs.clearKeyCodeForAction(action)
                    refreshTick++
                    onMappingsChanged()
                },
            )
        }
    }
}

@Composable
private fun SectionCaption(text: String) {
    Text(
        text = text.uppercase(),
        color = watermelon.text2,
        fontFamily = WatermelonMono,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun MappingRow(
    action: PhysicalAction,
    @Suppress("UNUSED_PARAMETER") refreshTick: Int,
    capturing: Boolean,
    onTap: () -> Unit,
    onClear: () -> Unit,
) {
    val colors = watermelon
    val keyCode = SpectrumPrefs.getKeyCodeForAction(action)
    val keyLabel = if (capturing) {
        stringResource(R.string.input_press_key)
    } else if (keyCode <= 0) {
        stringResource(R.string.input_unassigned)
    } else {
        KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (capturing) colors.greenDim else colors.surface2)
            .border(1.dp, if (capturing) colors.green else colors.line, RoundedCornerShape(10.dp))
            .clickable(onClick = onTap)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Icon(action.iconVector(), contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(action.labelRes()),
            color = colors.text,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = keyLabel,
            color = if (capturing) colors.green else colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        if (keyCode > 0 && !capturing) {
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.Clear,
                contentDescription = null,
                tint = colors.text2,
                modifier = Modifier
                    .size(16.dp)
                    .clickable(onClick = onClear),
            )
        }
    }
}

private fun PhysicalAction.labelRes(): Int = when (this) {
    PhysicalAction.UP -> R.string.act_up
    PhysicalAction.DOWN -> R.string.act_down
    PhysicalAction.LEFT -> R.string.act_left
    PhysicalAction.RIGHT -> R.string.act_right
    PhysicalAction.FIRE1 -> R.string.act_fire1
    PhysicalAction.FIRE2 -> R.string.act_fire2
    PhysicalAction.FIRE3 -> R.string.act_fire3
    PhysicalAction.ENTER -> R.string.act_enter
    PhysicalAction.SPACE -> R.string.act_space
    PhysicalAction.KEYBOARD -> R.string.act_keyboard
    PhysicalAction.TAPE_TOGGLE -> R.string.act_tape
    PhysicalAction.FAST_FORWARD -> R.string.act_fast_forward
    PhysicalAction.REWIND -> R.string.act_rewind
    PhysicalAction.QUICK_SAVE -> R.string.act_quick_save
    PhysicalAction.QUICK_LOAD -> R.string.act_quick_load
}

private fun PhysicalAction.iconVector(): ImageVector = when (this) {
    PhysicalAction.UP -> Icons.Filled.KeyboardArrowUp
    PhysicalAction.DOWN -> Icons.Filled.KeyboardArrowDown
    PhysicalAction.LEFT -> Icons.Filled.KeyboardArrowLeft
    PhysicalAction.RIGHT -> Icons.Filled.KeyboardArrowRight
    PhysicalAction.FIRE1, PhysicalAction.FIRE2, PhysicalAction.FIRE3 -> Icons.Filled.SportsEsports
    PhysicalAction.ENTER, PhysicalAction.SPACE -> Icons.Filled.Gamepad
    PhysicalAction.KEYBOARD -> Icons.Filled.Keyboard
    PhysicalAction.TAPE_TOGGLE -> Icons.Filled.Album
    PhysicalAction.FAST_FORWARD -> Icons.Filled.FastForward
    PhysicalAction.REWIND -> Icons.Filled.History
    PhysicalAction.QUICK_SAVE -> Icons.Filled.Save
    PhysicalAction.QUICK_LOAD -> Icons.Filled.Upload
}
