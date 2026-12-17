package com.stormspectrum.emulator.ui.emulator

import android.content.Context
import com.stormspectrum.emulator.netplay.UnifiedNetplay4ModeSection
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Router
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.netplay.StormInternetRelayClient
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.NetworkInterface

private fun resolveLocalIpv4Address(context: Context): String {
    return runCatching {
        val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching "127.0.0.1"
        for (intf in interfaces) {
            if (!intf.isUp || intf.isLoopback) continue
            for (addr in intf.inetAddresses) {
                if (!addr.isLoopbackAddress && addr is Inet4Address) {
                    val ip = addr.hostAddress ?: continue
                    if (ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")) {
                        return@runCatching ip
                    }
                }
            }
        }
        "127.0.0.1"
    }.getOrDefault(context.getString(R.string.mp_status_disconnected))
}

@Composable
fun MultiplayerHubOverlay(
    nativeHandle: Long = 0L,
    romTitle: String = "ZX Spectrum",
    sharedRelayClient: StormInternetRelayClient? = null,
    sharedRelayScope: kotlinx.coroutines.CoroutineScope? = null,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    var localIp by remember { mutableStateOf("...") }
    var selectedMode by remember { mutableIntStateOf(0) }
    var roomName by remember { mutableStateOf("STORM-SPECTRUM-01") }
    var hostIp by remember { mutableStateOf("127.0.0.1") }
    var portStr by remember { mutableStateOf("55435") }
    var connected by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        localIp = withContext(Dispatchers.IO) { resolveLocalIpv4Address(context) }
    }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.mp_title),
        subtitle = "LAN Netplay - $localIp",
        icon = Icons.Filled.Wifi,
        maxWidth = 720.dp,
        maxHeightFraction = 0.88f,
        showBottomBackButton = true,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface2)
                    .border(1.dp, if (connected) colors.green else colors.line, RoundedCornerShape(12.dp))
                    .padding(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = if (connected) Icons.Filled.Groups else Icons.Filled.LinkOff,
                        contentDescription = null,
                        tint = if (connected) colors.green else colors.text2,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = if (connected) {
                                stringResource(R.string.mp_status_connected_fmt, roomName, hostIp, portStr)
                            } else {
                                stringResource(R.string.mp_status_disconnected)
                            },
                            color = if (connected) colors.green else colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "IP: $localIp",
                            color = colors.text2,
                            fontFamily = WatermelonMono,
                            fontSize = 11.sp,
                        )
                    }
                }
            }

            UnifiedNetplay4ModeSection(
                nativeHandle = nativeHandle,
                romTitle = romTitle,
                sharedRelayClient = sharedRelayClient,
                sharedRelayScope = sharedRelayScope,
            )

            StormDsPreferenceCategory(stringResource(R.string.mp_mode_section))
            val modes = listOf(
                stringResource(R.string.mp_mode_lan_host),
                stringResource(R.string.mp_mode_lan_client),
                stringResource(R.string.mp_mode_loopback),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                modes.forEachIndexed { idx, label ->
                    val sel = selectedMode == idx
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) colors.green else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable { selectedMode = idx }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                    ) {
                        Text(
                            text = label,
                            color = if (sel) colors.onAccent else colors.text2,
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }

            StormDsPreferenceCategory(stringResource(R.string.mp_room_section))
            MpFieldRow(stringResource(R.string.mp_room_label), roomName) { roomName = it }
            MpFieldRow(stringResource(R.string.mp_host_ip_label), hostIp) { hostIp = it }
            MpFieldRow(stringResource(R.string.mp_port_label), portStr) { portStr = it }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.green)
                        .clickable { connected = true }
                        .padding(vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Router, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.mp_btn_connect), color = colors.onAccent, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .clickable { connected = false }
                        .padding(vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Radar, contentDescription = null, tint = colors.text2, modifier = Modifier.size(16.dp))
                        Text(stringResource(R.string.mp_btn_disconnect), color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun MpFieldRow(label: String, value: String, onValueChange: (String) -> Unit) {
    val colors = watermelon
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            color = colors.text2,
            fontFamily = SpaceGrotesk,
            fontSize = 12.sp,
            modifier = Modifier.width(120.dp),
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = colors.text,
                fontFamily = WatermelonMono,
                fontSize = 12.5.sp,
            ),
            cursorBrush = SolidColor(colors.green),
            modifier = Modifier.weight(1f),
        )
    }
}
