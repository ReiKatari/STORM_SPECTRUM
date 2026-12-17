package com.stormspectrum.emulator.ui.settings

import android.content.Context
import android.hardware.input.InputManager
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.PhysicalAction
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDsSeekBarPreferenceCard
import com.stormspectrum.emulator.ui.emulator.ConnectedGamepadInfo
import com.stormspectrum.emulator.ui.emulator.PhysicalGamepadDetector
import com.stormspectrum.emulator.ui.emulator.PlayerPortRouter
import com.stormspectrum.emulator.ui.emulator.overlay.ButtonThemeManager
import com.stormspectrum.emulator.ui.emulator.overlay.SpectrumButtonStyle
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon


internal val JOYSTICK_ACTIONS = listOf(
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

internal val HOTKEY_ACTIONS = listOf(
    PhysicalAction.KEYBOARD,
    PhysicalAction.TAPE_TOGGLE,
    PhysicalAction.FAST_FORWARD,
    PhysicalAction.HOLD_FAST_FORWARD,
    PhysicalAction.REWIND,
    PhysicalAction.QUICK_SAVE,
    PhysicalAction.QUICK_LOAD,
    PhysicalAction.OPEN_MENU,
)

private val P1_CYAN_ACCENT = Color(0xFF00E5FF)
private val P2_EMERALD_ACCENT = Color(0xFF22C55E)

private fun scanConnectedGamepads(): List<ConnectedGamepadInfo> =
    PhysicalGamepadDetector.scanConnected()

@Composable
fun PhysicalInputSetupContent(
    awaitingAction: PhysicalAction?,
    awaitingPlayerPort: Int = 0,
    initialPlayerPort: Int = 0,
    onStartBind: (Int, PhysicalAction) -> Unit,
    onCancelBind: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val coreCfg by SpectrumPrefs.coreConfigState
    var refreshTick by remember { mutableIntStateOf(0) }
    var selectedPlayerPort by remember(initialPlayerPort) { mutableIntStateOf(initialPlayerPort.coerceIn(0, 1)) }
    var connectedDevices by remember { mutableStateOf(scanConnectedGamepads()) }

    DisposableEffect(context) {
        val im = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) { connectedDevices = scanConnectedGamepads() }
            override fun onInputDeviceRemoved(deviceId: Int) { connectedDevices = scanConnectedGamepads() }
            override fun onInputDeviceChanged(deviceId: Int) { connectedDevices = scanConnectedGamepads() }
        }
        im?.registerInputDeviceListener(listener, Handler(Looper.getMainLooper()))
        onDispose { im?.unregisterInputDeviceListener(listener) }
    }

    val routerPreview = remember(connectedDevices, coreCfg.swapPlayers) {
        PlayerPortRouter().apply {
            playersSwapped = coreCfg.swapPlayers
            syncConnectedDevices(connectedDevices.map { it.deviceId })
        }
    }

    val activeSys = SpectrumSystem.fromSysId(coreCfg.activeSystem)
    val buttonStyleKey = SpectrumPrefs.overlayStates[activeSys]?.buttonStyle ?: "storm_neon"
    val activeStyle = remember(buttonStyleKey) {
        ButtonThemeManager.resolve(buttonStyleKey)
    }

    val mappedCount = remember(refreshTick, awaitingAction, selectedPlayerPort) {
        if (selectedPlayerPort == 1) {
            JOYSTICK_ACTIONS.count { SpectrumPrefs.getP2KeyCodeForAction(it) != 0 }
        } else {
            PhysicalAction.entries.count { SpectrumPrefs.getKeyCodeForAction(it) != 0 }
        }
    }
    val totalCountForTab = if (selectedPlayerPort == 1) JOYSTICK_ACTIONS.size else PhysicalAction.entries.size

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Connected Bluetooth/USB Controllers & One-Tap Player Swap
        ConnectedGamepadsCard(
            devices = connectedDevices,
            router = routerPreview,
            swapped = coreCfg.swapPlayers,
            onToggleSwap = {
                SpectrumPrefs.updateCoreConfig { it.copy(swapPlayers = !it.swapPlayers) }
            },
        )

        // Stylized Player 1 (Cyan) / Player 2 (Emerald) Selector Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlayerSlotCard(
                label = stringResource(R.string.player_1),
                subtitle = stringResource(R.string.gamepad_p1_port_sub),
                accent = P1_CYAN_ACCENT,
                selected = selectedPlayerPort == 0,
                connected = connectedDevices.any { routerPreview.resolvePortForDevice(it.deviceId, true) == 0 },
                modifier = Modifier.weight(1f),
                onClick = { selectedPlayerPort = 0 },
            )
            PlayerSlotCard(
                label = stringResource(R.string.player_2),
                subtitle = stringResource(R.string.gamepad_p2_port_sub),
                accent = P2_EMERALD_ACCENT,
                selected = selectedPlayerPort == 1,
                connected = connectedDevices.any { routerPreview.resolvePortForDevice(it.deviceId, true) == 1 },
                modifier = Modifier.weight(1f),
                onClick = { selectedPlayerPort = 1 },
            )
        }

        StormDsSeekBarPreferenceCard(
            title = stringResource(R.string.gamepad_deadzone),
            summary = stringResource(R.string.gamepad_deadzone_sub),
            valueText = "${coreCfg.gamepadDeadzonePercent}%",
            value = coreCfg.gamepadDeadzonePercent.toFloat(),
            valueRange = 5f..45f,
            steps = 7,
            horizontalPadding = 0.dp,
            onValueChangeFinished = { v ->
                SpectrumPrefs.updateCoreConfig {
                    it.copy(gamepadDeadzonePercent = v.toInt().coerceIn(5, 45))
                }
            },
        )

        if (awaitingAction != null) {
            val bindAccent = if (awaitingPlayerPort == 1) P2_EMERALD_ACCENT else P1_CYAN_ACCENT
            val playerTag = stringResource(if (awaitingPlayerPort == 1) R.string.player_2 else R.string.player_1)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bindAccent.copy(alpha = 0.14f))
                    .border(1.5.dp, bindAccent, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                ConsoleButtonCap3D(
                    action = awaitingAction,
                    style = activeStyle,
                    size = 38.dp,
                    isHighlighted = true,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$playerTag - ${actionLabel(awaitingAction)}: ${stringResource(R.string.input_press_any)}",
                        color = bindAccent,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = stringResource(R.string.input_waiting_sub),
                        color = colors.text2,
                        fontSize = 11.sp,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                        .clickable(onClick = onCancelBind)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(stringResource(R.string.cancel), color = colors.text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        InputSummaryCard3D(
            mappedCount = mappedCount,
            totalCount = totalCountForTab,
            style = activeStyle,
            onAutoMap = {
                if (selectedPlayerPort == 1) {
                    SpectrumPrefs.clearAllP2KeyMappings()
                } else {
                    SpectrumPrefs.resetKeyMappings()
                }
                refreshTick++
            },
            onClearAll = {
                if (selectedPlayerPort == 1) {
                    SpectrumPrefs.clearAllP2KeyMappings()
                } else {
                    SpectrumPrefs.clearAllKeyMappings()
                }
                refreshTick++
            },
        )

        if (selectedPlayerPort == 1) {
            InputSectionHeader(
                title = stringResource(R.string.gamepad_p2_section_title),
                icon = Icons.Filled.SportsEsports,
                accent = P2_EMERALD_ACCENT,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(P2_EMERALD_ACCENT.copy(alpha = 0.08f))
                    .border(1.dp, P2_EMERALD_ACCENT.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = stringResource(R.string.gamepad_p2_auto_assigned),
                    color = colors.text2,
                    fontSize = 11.5.sp,
                )
            }
            JOYSTICK_ACTIONS.forEach { action ->
                val keyCode = remember(refreshTick, awaitingAction, awaitingPlayerPort) {
                    SpectrumPrefs.getP2KeyCodeForAction(action)
                }
                InputRow3D(
                    action = action,
                    keyCode = keyCode,
                    style = activeStyle,
                    isBeingConfigured = awaitingAction == action && awaitingPlayerPort == 1,
                    onClick = { onStartBind(1, action) },
                    onClearClick = {
                        SpectrumPrefs.clearP2KeyCodeForAction(action)
                        refreshTick++
                    },
                )
            }
        } else {
            InputSectionHeader(
                title = stringResource(R.string.input_section_joystick),
                icon = Icons.Filled.SportsEsports,
                accent = P1_CYAN_ACCENT,
            )
            JOYSTICK_ACTIONS.forEach { action ->
                val keyCode = remember(refreshTick, awaitingAction, awaitingPlayerPort) {
                    SpectrumPrefs.getKeyCodeForAction(action)
                }
                InputRow3D(
                    action = action,
                    keyCode = keyCode,
                    style = activeStyle,
                    isBeingConfigured = awaitingAction == action && awaitingPlayerPort == 0,
                    onClick = { onStartBind(0, action) },
                    onClearClick = {
                        SpectrumPrefs.clearKeyCodeForAction(action)
                        refreshTick++
                    },
                )
            }

            Spacer(Modifier.height(4.dp))

            InputSectionHeader(
                title = stringResource(R.string.input_section_hotkeys),
                icon = Icons.Filled.Bolt,
                accent = colors.green,
            )
            HOTKEY_ACTIONS.forEach { action ->
                val keyCode = remember(refreshTick, awaitingAction, awaitingPlayerPort) {
                    SpectrumPrefs.getKeyCodeForAction(action)
                }
                InputRow3D(
                    action = action,
                    keyCode = keyCode,
                    style = activeStyle,
                    isBeingConfigured = awaitingAction == action && awaitingPlayerPort == 0,
                    onClick = { onStartBind(0, action) },
                    onClearClick = {
                        SpectrumPrefs.clearKeyCodeForAction(action)
                        refreshTick++
                    },
                )
            }
        }
    }
}

@Composable
private fun ConnectedGamepadsCard(
    devices: List<ConnectedGamepadInfo>,
    router: PlayerPortRouter,
    swapped: Boolean,
    onToggleSwap: () -> Unit,
) {
    val colors = watermelon
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.surface2, colors.surface)))
            .border(1.dp, colors.line, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Filled.BluetoothConnected,
                    contentDescription = null,
                    tint = P1_CYAN_ACCENT,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.gamepad_connected_devices_title),
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (swapped) P2_EMERALD_ACCENT.copy(alpha = 0.22f) else P1_CYAN_ACCENT.copy(alpha = 0.14f))
                    .border(1.dp, if (swapped) P2_EMERALD_ACCENT else P1_CYAN_ACCENT.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                    .clickable(onClick = onToggleSwap)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.SwapHoriz,
                    contentDescription = null,
                    tint = if (swapped) P2_EMERALD_ACCENT else P1_CYAN_ACCENT,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = stringResource(R.string.gamepad_swap_players),
                    color = if (swapped) P2_EMERALD_ACCENT else P1_CYAN_ACCENT,
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        if (devices.isEmpty()) {
            Text(
                text = stringResource(R.string.gamepad_no_devices_detected),
                color = colors.text2,
                fontSize = 11.5.sp,
            )
        } else {
            devices.forEach { dev ->
                val port = router.resolvePortForDevice(dev.deviceId, isGamepadSource = true)
                val badgeAccent = if (port == 1) P2_EMERALD_ACCENT else P1_CYAN_ACCENT
                val portTag = stringResource(if (port == 1) R.string.gamepad_port_2p_short else R.string.gamepad_port_1p_short)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface3)
                        .border(1.dp, badgeAccent.copy(alpha = 0.40f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.SportsEsports,
                        contentDescription = null,
                        tint = badgeAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = dev.name,
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeAccent.copy(alpha = 0.18f))
                            .border(1.dp, badgeAccent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = portTag,
                            color = badgeAccent,
                            fontFamily = WatermelonMono,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerSlotCard(
    label: String,
    subtitle: String,
    accent: Color,
    selected: Boolean,
    connected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.18f) else colors.surface2)
            .border(if (selected) 1.8.dp else 1.dp, if (selected) accent else colors.line, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (connected) accent else colors.text3),
                )
                Text(
                    text = label,
                    color = if (selected) accent else colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = subtitle,
                color = colors.text2,
                fontFamily = WatermelonMono,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun InputSummaryCard3D(
    mappedCount: Int,
    totalCount: Int,
    style: SpectrumButtonStyle,
    onAutoMap: () -> Unit,
    onClearAll: () -> Unit,
) {
    val colors = watermelon
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.45f else 0.14f))
            .padding(bottom = 3.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(colors.surface2, colors.surface)))
                .border(1.2.dp, style.glow.copy(alpha = 0.45f), shape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Mini3DCap("F1", style.fire1Top to style.fire1Bottom, style.glow)
                    Mini3DCap("F2", style.fire2Top to style.fire2Bottom, style.glow)
                    Mini3DCap("F3", style.auxTop to style.auxBottom, style.glow)
                    Mini3DCap("KB", style.dpadBgTop to style.dpadBgBottom, style.glow)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.ctrl_gamepad),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.green.copy(alpha = 0.40f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.input_mapped_count_fmt, mappedCount, totalCount),
                            color = colors.green,
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Elevated3DActionButton(
                    label = stringResource(R.string.input_auto_map),
                    icon = Icons.Filled.AutoFixHigh,
                    accent = colors.green,
                    onClick = onAutoMap,
                    modifier = Modifier.weight(1f),
                )
                Elevated3DActionButton(
                    label = stringResource(R.string.input_clear_all),
                    icon = Icons.Filled.DeleteOutline,
                    accent = colors.red,
                    onClick = onClearAll,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun Elevated3DActionButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(accent.copy(alpha = if (colors.isDark) 0.25f else 0.16f))
            .padding(bottom = 2.5.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.18f), colors.surface2)))
                .border(1.1.dp, accent.copy(alpha = 0.55f), shape)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun Mini3DCap(
    letter: String,
    capColors: Pair<Color, Color>,
    borderGlow: Color,
) {
    val labelColor = if (capColors.first.luminance() > 0.62f) Color(0xFF0F172A) else Color(0xFFF8FAFC)
    Box(
        modifier = Modifier
            .size(25.dp)
            .clip(CircleShape)
            .background(capColors.second.copy(alpha = 0.78f))
            .padding(bottom = 1.5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(capColors.first, capColors.second)))
                .border(1.2.dp, borderGlow.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.75f)
                    .fillMaxHeight(0.42f)
                    .padding(top = 1.5.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.Transparent))),
            )
            Text(
                text = letter,
                color = labelColor,
                fontFamily = SpaceGrotesk,
                fontSize = if (letter.length > 1) 8.5.sp else 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
    }
}

@Composable
internal fun InputSectionHeader(
    title: String,
    icon: ImageVector,
    accent: Color,
) {
    val colors = watermelon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
        }
        Text(
            text = title,
            color = colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.45f), Color.Transparent))),
        )
    }
}

