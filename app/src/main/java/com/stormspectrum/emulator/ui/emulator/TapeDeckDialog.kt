package com.stormspectrum.emulator.ui.emulator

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.common.WatermelonRowSeparator
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

@Composable
fun TapeDeckDialog(
    mediaFileName: String,
    onTapePlay: () -> Unit,
    onTapeStop: () -> Unit,
    onTapeRewind: () -> Unit,
    onTypeLoadMacro: () -> Unit,
    onConfigChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val cfg = SpectrumPrefs.coreConfigState.value

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.tape_deck_title),
        subtitle = mediaFileName,
        icon = Icons.Filled.Album,
        maxWidth = 480.dp,
        maxHeightFraction = 0.85f,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TapeTransportButton(
                        label = stringResource(R.string.tape_play),
                        icon = Icons.Filled.PlayArrow,
                        tint = colors.green,
                        modifier = Modifier.weight(1f),
                        onClick = onTapePlay,
                    )
                    TapeTransportButton(
                        label = stringResource(R.string.tape_stop),
                        icon = Icons.Filled.Stop,
                        tint = colors.red,
                        modifier = Modifier.weight(1f),
                        onClick = onTapeStop,
                    )
                    TapeTransportButton(
                        label = stringResource(R.string.tape_rewind),
                        icon = Icons.Filled.FastRewind,
                        tint = colors.text,
                        modifier = Modifier.weight(1f),
                        onClick = onTapeRewind,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.greenDim)
                        .border(1.dp, colors.green.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .clickable {
                            onTypeLoadMacro()
                            onDismiss()
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.tape_auto_load_macro),
                        color = colors.green,
                        fontFamily = WatermelonMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(Modifier.height(14.dp))
                WatermelonRowSeparator()
                Spacer(Modifier.height(10.dp))

            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.tape_fast_load),
                summary = stringResource(R.string.tape_fast_load_sub),
                checked = cfg.tapeFastLoad,
                onCheckedChange = { checked ->
                    SpectrumPrefs.updateCoreConfig { it.copy(tapeFastLoad = checked) }
                    onConfigChanged()
                },
                horizontalPadding = 0.dp,
            )

            Spacer(Modifier.height(8.dp))

            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.tape_auto_play),
                summary = stringResource(R.string.tape_auto_play_sub),
                checked = cfg.tapeAutoPlay,
                onCheckedChange = { checked ->
                    SpectrumPrefs.updateCoreConfig { it.copy(tapeAutoPlay = checked) }
                    onConfigChanged()
                },
                horizontalPadding = 0.dp,
            )
        }
    }
}

@Composable
private fun TapeTransportButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            color = colors.text,
            fontFamily = WatermelonMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
