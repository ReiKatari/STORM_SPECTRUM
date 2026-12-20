package com.stormspectrum.emulator.ui.emulator

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.bouncingClickable
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

internal fun buildPauseTileEntries(
    context: Context,
    system: SpectrumSystem,
    fastForward: Boolean,
    keyboardVisible: Boolean,
    raHardcore: Boolean,
    quickSlot: Int,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onResume: () -> Unit,
    onOpenTapeDeck: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onOpenConsoleSkins: () -> Unit,
    onOpenOverlayManager: () -> Unit,
    onOpenMagicStudio: () -> Unit,
    onToggleFastForward: () -> Unit,
    onRewindStep: () -> Unit,
    onOpenSettings: () -> Unit,
    onCaptureScreenshot: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onOpenSubDialog: (PauseSubDialog) -> Unit,
    onOpenConfirm: (PauseConfirmTarget) -> Unit,
): List<PauseTileEntry> = listOf(
    // Normal tiles
    PauseTileEntry(
        def = PauseTileDefinition("save_state", R.string.pause_save_state, Icons.Filled.Download, isExtended = false),
        badge = "#$quickSlot",
        onClick = { onSaveSlot(quickSlot) },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("load_state", R.string.pause_load_state, Icons.Filled.Upload, isExtended = false),
        badge = if (raHardcore) "HC" else "#$quickSlot",
        onClick = {
            if (raHardcore) {
                Toast.makeText(context, context.getString(R.string.ra_hardcore_blocked_load_state), Toast.LENGTH_SHORT).show()
            } else {
                onLoadSlot(quickSlot)
                onResume()
            }
        },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("tape", R.string.pause_tape_deck, Icons.Filled.Album, isExtended = false),
        enabled = system.hasTapeDeck,
        onClick = onOpenTapeDeck,
    ),
    PauseTileEntry(
        def = PauseTileDefinition("keyboard", R.string.pause_keyboard, Icons.Filled.Keyboard, isExtended = false),
        badge = if (keyboardVisible) "ON" else null,
        onClick = {
            onToggleKeyboard()
            onResume()
        },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("skins", R.string.skin_bezel_unified_title, Icons.Filled.Devices, isExtended = false),
        onClick = onOpenConsoleSkins,
    ),
    PauseTileEntry(
        def = PauseTileDefinition("overlay", R.string.pause_overlay, Icons.Filled.Gamepad, isExtended = false),
        onClick = onOpenOverlayManager,
    ),
    PauseTileEntry(
        def = PauseTileDefinition("magic_controls", R.string.pause_magic_controls, Icons.Filled.AutoAwesome, isExtended = false),
        onClick = onOpenMagicStudio,
    ),
    PauseTileEntry(
        def = PauseTileDefinition("fast_forward", R.string.pause_ff_off, Icons.Filled.FastForward, isExtended = false),
        labelOverride = context.getString(if (fastForward) R.string.pause_ff_on else R.string.pause_ff_off),
        badge = if (fastForward) "ON" else null,
        onClick = onToggleFastForward,
    ),
    PauseTileEntry(
        def = PauseTileDefinition("rewind", R.string.pause_rewind, Icons.Filled.History, isExtended = false),
        badge = if (raHardcore) "HC" else null,
        onClick = {
            if (raHardcore) {
                Toast.makeText(context, context.getString(R.string.ra_hardcore_blocked_rewind), Toast.LENGTH_SHORT).show()
            } else {
                onRewindStep()
            }
        },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("cheats", R.string.pause_cheats, Icons.Filled.Bolt, isExtended = false),
        badge = if (raHardcore) "HC" else null,
        onClick = { onOpenSubDialog(PauseSubDialog.CHEATS) },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("achievements", R.string.pause_achievements, Icons.Filled.EmojiEvents, isExtended = false),
        onClick = { onOpenSubDialog(PauseSubDialog.ACHIEVEMENTS) },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("settings", R.string.pause_settings, Icons.Filled.Settings, isExtended = false),
        onClick = onOpenSettings,
    ),
    PauseTileEntry(
        def = PauseTileDefinition("reset", R.string.pause_reset, Icons.Filled.RestartAlt, isExtended = false),
        destructive = true,
        onClick = { onOpenConfirm(PauseConfirmTarget.RESET) },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("exit", R.string.pause_exit, Icons.AutoMirrored.Filled.Logout, isExtended = false),
        destructive = true,
        onClick = { onOpenConfirm(PauseConfirmTarget.EXIT) },
    ),
    // Extended tiles
    PauseTileEntry(
        def = PauseTileDefinition("slots", R.string.pause_slots, Icons.Filled.Layers, isExtended = true),
        onClick = { onOpenSubDialog(PauseSubDialog.SLOTS) },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("video", R.string.pause_video, Icons.Filled.DisplaySettings, isExtended = true),
        onClick = { onOpenSubDialog(PauseSubDialog.VIDEO) },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("audio", R.string.pause_audio, Icons.Filled.VolumeUp, isExtended = true),
        onClick = { onOpenSubDialog(PauseSubDialog.AUDIO) },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("ram_finder", R.string.pause_ram_finder, Icons.Filled.Search, isExtended = true),
        badge = if (raHardcore) "HC" else null,
        onClick = {
            if (raHardcore) {
                Toast.makeText(context, context.getString(R.string.ra_hardcore_blocked_ram_finder), Toast.LENGTH_SHORT).show()
            } else {
                onOpenSubDialog(PauseSubDialog.RAM_FINDER)
            }
        },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("screenshot", R.string.pause_screenshot, Icons.Filled.CameraAlt, isExtended = true),
        onClick = {
            onCaptureScreenshot()
            onResume()
        },
    ),
    PauseTileEntry(
        def = PauseTileDefinition("layout_editor", R.string.pause_layout_editor, Icons.Filled.OpenWith, isExtended = true),
        onClick = onOpenLayoutEditor,
    ),
)

@Composable
internal fun PauseOptionTile(
    tileKey: String,
    label: String,
    icon: ImageVector,
    badge: String? = null,
    isLandscape: Boolean = false,
    compactHeight: Boolean = false,
    destructive: Boolean = false,
    lockedInHardcore: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    focusRequester: FocusRequester? = null,
) {
    val colors = watermelon
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(14.dp)

    val bg = when {
        isFocused -> colors.surface3
        destructive -> lerp(colors.surface2, colors.red, if (colors.isDark) 0.16f else 0.12f)
        else -> colors.surface2
    }
    val border = when {
        isFocused -> colors.green
        destructive -> colors.red.copy(alpha = if (colors.isDark) 0.45f else 0.55f)
        else -> colors.line
    }
    val iconColor = if (destructive) colors.red else colors.green
    val textColor = if (destructive) colors.red else colors.text
    val tileHeight = when {
        isLandscape && compactHeight -> 60.dp
        isLandscape -> 66.dp
        compactHeight -> 62.dp
        else -> 68.dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(tileHeight)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(shape)
            .background(bg)
            .border(if (isFocused) 1.5.dp else 1.dp, border, shape)
            .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
            .bouncingClickable(enabled = enabled, interactionSource = interactionSource, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            StormPauseTileIcon(
                tileKey = tileKey,
                fallback = icon,
                destructive = destructive,
                locked = lockedInHardcore || !enabled,
                badgeSize = if (compactHeight) 28.dp else 32.dp,
                iconSize = if (compactHeight) 16.dp else 18.dp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                color = textColor,
                fontFamily = Manrope,
                fontSize = 11.sp,
                lineHeight = 12.5.sp,
                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (badge != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(5.dp))
                    .background(colors.greenDim)
                    .border(1.dp, colors.green.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badge,
                    color = colors.green,
                    fontFamily = WatermelonMono,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
internal fun PauseConfirmationModal(
    target: PauseConfirmTarget,
    onCancel: () -> Unit,
    onSoftReset: () -> Unit,
    onHardReset: () -> Unit,
    onConfirmExit: () -> Unit,
) {
    StormDialogImmersiveEffect()
    val colors = watermelon
    val isReset = target == PauseConfirmTarget.RESET
    val title = stringResource(if (isReset) R.string.pause_confirm_reset_title else R.string.pause_confirm_exit_title)
    val message = stringResource(if (isReset) R.string.pause_confirm_reset else R.string.pause_confirm_exit)
    val confirmFocusRequester = remember { FocusRequester() }

    BackHandler { onCancel() }

    LaunchedEffect(confirmFocusRequester) {
        runCatching { confirmFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .focusProperties { canFocus = false }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onCancel() }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && (event.key == Key.Escape || event.key == Key.Back || event.key == Key.ButtonB)) {
                    onCancel()
                    true
                } else {
                    false
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(28.dp)
                .widthIn(max = 330.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.line, RoundedCornerShape(20.dp))
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { }
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 16.dp),
        ) {
            Icon(
                imageVector = if (isReset) Icons.Filled.RestartAlt else Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                tint = colors.red,
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = title,
                color = colors.text,
                fontFamily = Manrope,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                text = message,
                color = colors.text3,
                fontFamily = Manrope,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (isReset) {
                ConfirmButton(
                    label = stringResource(R.string.pause_soft_reset),
                    background = colors.surface2,
                    textColor = colors.text,
                    borderColor = colors.red.copy(alpha = 0.45f),
                    onClick = onSoftReset,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 9.dp),
                ) {
                    ConfirmButton(
                        label = stringResource(R.string.cancel),
                        background = colors.surface2,
                        textColor = colors.text,
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(9.dp))
                    ConfirmButton(
                        label = stringResource(R.string.pause_hard_reset),
                        background = colors.red,
                        textColor = Color.White,
                        onClick = onHardReset,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(confirmFocusRequester),
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                ) {
                    ConfirmButton(
                        label = stringResource(R.string.cancel),
                        background = colors.surface2,
                        textColor = colors.text,
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(9.dp))
                    ConfirmButton(
                        label = stringResource(R.string.pause_exit),
                        background = colors.red,
                        textColor = Color.White,
                        onClick = onConfirmExit,
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(confirmFocusRequester),
                    )
                }
            }
        }
    }
}

@Composable
internal fun ConfirmButton(
    label: String,
    background: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
) {
    val colors = watermelon
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .height(42.dp)
            .clip(shape)
            .background(background)
            .let {
                when {
                    isFocused -> it.border(2.dp, colors.green, shape)
                    borderColor != null -> it.border(1.dp, borderColor, shape)
                    else -> it
                }
            }
            .bouncingClickable(interactionSource = interactionSource, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontFamily = Manrope,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
