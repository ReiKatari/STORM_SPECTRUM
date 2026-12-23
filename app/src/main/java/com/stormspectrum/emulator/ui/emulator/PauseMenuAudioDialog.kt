package com.stormspectrum.emulator.ui.emulator

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore
import kotlin.math.roundToInt

@Composable
internal fun AudioMixerDialog(
    onConfigApplied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val cfg = SpectrumPrefs.coreConfigState.value

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.set_audio_title),
        icon = Icons.Filled.VolumeUp,
        maxWidth = 640.dp,
        maxHeightFraction = 0.85f,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.aud_enable),
                checked = !cfg.audioMuted,
                onCheckedChange = { enabled ->
                    SpectrumPrefs.updateCoreConfig { it.copy(audioMuted = !enabled) }
                    onConfigApplied()
                },
                horizontalPadding = 0.dp,
            )

            MixerVolumeSlider(
                label = stringResource(R.string.aud_master),
                value = cfg.masterVolume,
                maxVolume = 2.0f,
                onCommit = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(masterVolume = v.coerceIn(0f, 2.0f)) }
                    onConfigApplied()
                },
            )
            MixerVolumeSlider(
                label = stringResource(R.string.audio_ula_beeper),
                value = cfg.beeperVolume,
                onCommit = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(beeperVolume = v) }
                    onConfigApplied()
                },
            )
            MixerVolumeSlider(
                label = "AY-3-8912 / YM2149",
                value = cfg.ayVolume,
                onCommit = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(ayVolume = v) }
                    onConfigApplied()
                },
            )

            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.audio_ay_enabled),
                checked = cfg.ayEnabled,
                onCheckedChange = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(ayEnabled = v) }
                    onConfigApplied()
                },
                horizontalPadding = 0.dp,
            )
            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.audio_turbosound_fm),
                checked = cfg.turbosoundEnabled,
                onCheckedChange = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(turbosoundEnabled = v) }
                    onConfigApplied()
                },
                horizontalPadding = 0.dp,
            )
            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.audio_covox),
                checked = cfg.covoxEnabled,
                onCheckedChange = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(covoxEnabled = v) }
                    onConfigApplied()
                },
                horizontalPadding = 0.dp,
            )
            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.audio_drc),
                checked = cfg.dynamicRateControl,
                onCheckedChange = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(dynamicRateControl = v) }
                    onConfigApplied()
                },
                horizontalPadding = 0.dp,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    NativeCore.AY_STEREO_ABC to R.string.ay_stereo_abc,
                    NativeCore.AY_STEREO_ACB to R.string.ay_stereo_acb,
                    NativeCore.AY_STEREO_MONO to R.string.ay_stereo_mono,
                ).forEach { (mode, labelRes) ->
                    val sel = cfg.ayStereoMode == mode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) colors.greenDim else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                            .clickable {
                                SpectrumPrefs.updateCoreConfig { it.copy(ayStereoMode = mode) }
                                onConfigApplied()
                            }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(stringResource(labelRes), color = if (sel) colors.green else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun MixerVolumeSlider(
    label: String,
    value: Float,
    maxVolume: Float = 1.5f,
    onCommit: (Float) -> Unit,
) {
    val colors = watermelon
    var draft by remember(value, maxVolume) { mutableFloatStateOf(value.coerceIn(0f, maxVolume)) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("${(draft * 100f).roundToInt()}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.5.sp)
        }
        Slider(
            value = draft,
            onValueChange = { draft = it },
            onValueChangeFinished = { onCommit(draft.coerceIn(0f, maxVolume)) },
            valueRange = 0f..maxVolume,
            colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
        )
    }
}
