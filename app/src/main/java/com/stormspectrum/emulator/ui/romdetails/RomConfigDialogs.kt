package com.stormspectrum.emulator.ui.romdetails

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.PerGameSpectrumConfig
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.ui.common.StormChoiceOption
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormSettingsChoiceDialog
import com.stormspectrum.emulator.ui.emulator.overlay.LayoutEditorActivity
import com.stormspectrum.emulator.ui.emulator.overlay.MagicControlsStudioDialog
import com.stormspectrum.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinPickerDialog
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore

@Composable
internal fun RomConfigDialogsHost(
    activeDialog: RomConfigDialog?,
    rom: RomEntry,
    romKey: String,
    cfg: SpectrumCoreConfig,
    perGame: PerGameSpectrumConfig,
    effectiveSubmodelOverride: Int,
    detectedSchemeName: String,
    onDismiss: () -> Unit,
    onSwitchDialog: (RomConfigDialog) -> Unit,
    onSavePerGame: ((PerGameSpectrumConfig) -> PerGameSpectrumConfig) -> Unit,
    onResetAllPerGame: () -> Unit,
    onSetCustomName: (String) -> Unit,
    onSetSubmodelOverride: (Int) -> Unit,
    onClearSoftPatch: () -> Unit,
    onResetPlayStats: () -> Unit,
) {
    val context = LocalContext.current
    val romTitle = rom.formattedTitle(cfg.romDisplayNameMode == 1)
    val boolOptions = listOf(
        null to StormChoiceOption(stringResource(R.string.use_global_setting)),
        true to StormChoiceOption(stringResource(R.string.enabled)),
        false to StormChoiceOption(stringResource(R.string.disabled)),
    )

    when (activeDialog) {
        null -> Unit
        RomConfigDialog.SKIN_PICKER -> {
            ConsoleSkinPickerDialog(
                initialSystem = rom.spectrumSystem,
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.OVERLAY_PICKER -> {
            OverlayPickerDialog(
                initialSystem = rom.spectrumSystem,
                romUri = rom.uriString,
                romTitle = rom.displayTitle,
                onOpenMagicStudio = { onSwitchDialog(RomConfigDialog.MAGIC_STUDIO) },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.MAGIC_STUDIO -> {
            MagicControlsStudioDialog(
                system = rom.spectrumSystem,
                romKey = rom.uriString,
                gameTitle = rom.displayTitle,
                detectedSchemeName = detectedSchemeName,
                onOpenPositionEditor = { _ ->
                    onDismiss()
                    context.startActivity(LayoutEditorActivity.createIntent(context, rom.spectrumSystem, rom.uriString))
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.RENAME -> {
            RomRenameDialog(
                rom = rom,
                onSetCustomName = { name ->
                    onSetCustomName(name)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.SUBMODEL -> {
            val subOptions = listOf(NativeCore.MODEL_AUTO to StormChoiceOption(stringResource(R.string.use_global_setting))) +
                rom.spectrumSystem.submodels.map { it.id to StormChoiceOption(it.label) }
            ConfigChoiceDialog(
                title = stringResource(R.string.rom_details_hardware_override),
                subtitle = rom.spectrumSystem.label,
                icon = Icons.Filled.Devices,
                options = subOptions,
                selectedValue = effectiveSubmodelOverride,
                onSelect = { chosen ->
                    onSavePerGame { it.copy(submodelOverride = chosen.takeIf { id -> id != NativeCore.MODEL_AUTO }) }
                    onSetSubmodelOverride(chosen)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.JIT -> {
            ConfigChoiceDialog(
                title = stringResource(R.string.pause_core),
                subtitle = romTitle,
                icon = Icons.Filled.Memory,
                options = RomConfigOptions.jitOptions.map { (value, titleRes, descRes) ->
                    value to StormChoiceOption(
                        title = stringResource(titleRes),
                        subtitle = descRes?.let { stringResource(it) },
                    )
                },
                selectedValue = perGame.jitMode,
                onSelect = { chosen ->
                    onSavePerGame { it.copy(jitMode = chosen) }
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.TURBO -> {
            ConfigChoiceDialog(
                title = stringResource(R.string.opt_cpu_turbo),
                subtitle = romTitle,
                icon = Icons.Filled.Speed,
                options = RomConfigOptions.turboOptions.map { (mhz, titleRes, descRes) ->
                    mhz to StormChoiceOption(
                        title = when {
                            mhz == null && titleRes != null -> stringResource(titleRes)
                            mhz != null -> RomConfigOptions.turboLabelFor(mhz)
                            else -> ""
                        },
                        subtitle = descRes?.let { stringResource(it) },
                    )
                },
                selectedValue = perGame.cpuTurboMhz,
                onSelect = { chosen ->
                    onSavePerGame { it.copy(cpuTurboMhz = chosen) }
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.JOY -> {
            ConfigChoiceDialog(
                title = stringResource(R.string.opt_joystick_type),
                subtitle = romTitle,
                icon = Icons.Filled.Gamepad,
                options = RomConfigOptions.joyOptions.map { it.first to StormChoiceOption(stringResource(it.second)) },
                selectedValue = perGame.joystickType,
                onSelect = { chosen ->
                    onSavePerGame { it.copy(joystickType = chosen) }
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.TAPE_FAST -> {
            ConfigChoiceDialog(
                title = stringResource(R.string.tape_fast_load),
                icon = Icons.Filled.Album,
                options = boolOptions,
                selectedValue = perGame.tapeFastLoad,
                onSelect = { chosen ->
                    onSavePerGame { it.copy(tapeFastLoad = chosen) }
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.VIDEO_FILTER -> {
            ConfigChoiceDialog(
                title = stringResource(R.string.vid_builtin_filter),
                subtitle = romTitle,
                icon = Icons.Filled.Palette,
                options = RomConfigOptions.filterOptions.map { (value, titleRes, descRes) ->
                    value to StormChoiceOption(
                        title = stringResource(titleRes),
                        subtitle = descRes?.let { stringResource(it) },
                    )
                },
                selectedValue = perGame.videoFilter,
                onSelect = { chosen ->
                    onSavePerGame { it.copy(videoFilter = chosen) }
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.BORDER -> {
            ConfigChoiceDialog(
                title = stringResource(R.string.opt_border_mode),
                icon = Icons.Filled.AspectRatio,
                options = RomConfigOptions.borderOptions.map { it.first to StormChoiceOption(stringResource(it.second)) },
                selectedValue = perGame.borderMode,
                onSelect = { chosen ->
                    onSavePerGame { it.copy(borderMode = chosen) }
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.PALETTE -> {
            ConfigChoiceDialog(
                title = stringResource(R.string.opt_palette_mode),
                icon = Icons.Filled.Palette,
                options = RomConfigOptions.paletteOptions.map { it.first to StormChoiceOption(stringResource(it.second)) },
                selectedValue = perGame.paletteMode,
                onSelect = { chosen ->
                    onSavePerGame { it.copy(paletteMode = chosen) }
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.ASPECT -> {
            ConfigChoiceDialog(
                title = stringResource(R.string.vid_aspect),
                subtitle = romTitle,
                icon = Icons.Filled.AspectRatio,
                options = RomConfigOptions.aspectOptions.map { it.first to StormChoiceOption(stringResource(it.second)) },
                selectedValue = perGame.aspectMode,
                onSelect = { chosen ->
                    onSavePerGame { it.copy(aspectMode = chosen) }
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.AY -> {
            ConfigChoiceDialog(
                title = stringResource(R.string.rom_config_sound_chip),
                icon = Icons.Filled.VolumeUp,
                options = boolOptions,
                selectedValue = perGame.ayEnabled,
                onSelect = { chosen ->
                    onSavePerGame { it.copy(ayEnabled = chosen) }
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.AY_STEREO -> {
            ConfigChoiceDialog(
                title = stringResource(R.string.rom_config_ay_stereo),
                icon = Icons.Filled.GraphicEq,
                options = RomConfigOptions.ayStereoOptions.map { it.first to StormChoiceOption(stringResource(it.second)) },
                selectedValue = perGame.ayStereoMode,
                onSelect = { chosen ->
                    onSavePerGame { it.copy(ayStereoMode = chosen) }
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.RESET_STATS -> {
            ConfirmActionDialog(
                title = stringResource(R.string.rom_config_reset_stats),
                message = stringResource(R.string.rom_config_reset_stats_confirm),
                confirmLabel = stringResource(R.string.reset),
                onConfirm = {
                    onResetPlayStats()
                    onDismiss()
                    Toast.makeText(context, context.getString(R.string.rom_config_stats_reset_done), Toast.LENGTH_SHORT).show()
                },
                onDismiss = onDismiss,
            )
        }
        RomConfigDialog.RESET_CONFIG -> {
            ConfirmActionDialog(
                title = stringResource(R.string.rom_config_reset_all),
                message = stringResource(R.string.rom_config_reset_all_confirm),
                confirmLabel = stringResource(R.string.reset),
                onConfirm = {
                    SpectrumPrefs.clearPerGameConfig(romKey)
                    onResetAllPerGame()
                    onSetSubmodelOverride(NativeCore.MODEL_AUTO)
                    onClearSoftPatch()
                    onSetCustomName("")
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
    }
}

@Composable
private fun <T> ConfigChoiceDialog(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    options: List<Pair<T, StormChoiceOption>>,
    selectedValue: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    StormSettingsChoiceDialog(
        title = title,
        subtitle = subtitle,
        icon = icon,
        options = options.map { it.second },
        selectedIndex = options.indexOfFirst { it.first == selectedValue }.coerceAtLeast(0),
        onSelect = { idx ->
            val chosen = options.getOrElse(idx) { options.first() }.first
            onSelect(chosen)
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun RomRenameDialog(
    rom: RomEntry,
    onSetCustomName: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    var draftName by remember(rom.customName) { mutableStateOf(rom.customName.ifBlank { rom.displayTitle }) }
    val onAccent = if (colors.green.luminance() > 0.45f) Color(0xFF0B0F14) else Color.White
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.rom_config_custom_name),
        icon = Icons.Filled.Edit,
        maxWidth = 520.dp,
        maxHeightFraction = 0.65f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface2)
                    .border(1.2.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 13.dp),
            ) {
                if (draftName.isEmpty()) {
                    Text(
                        text = stringResource(R.string.rom_config_custom_name_hint),
                        color = colors.text3,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                    )
                }
                BasicTextField(
                    value = draftName,
                    onValueChange = { draftName = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    cursorBrush = SolidColor(colors.green),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable { onSetCustomName("") }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.rom_config_reset_name),
                        color = colors.text2,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.green)
                        .clickable {
                            val clean = draftName.trim()
                            onSetCustomName(if (clean == rom.displayTitle) "" else clean)
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.save),
                        color = onAccent,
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
private fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = title,
        icon = Icons.Filled.RestartAlt,
        iconTint = colors.red,
        maxWidth = 480.dp,
        maxHeightFraction = 0.65f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = message,
                color = colors.text2,
                fontFamily = Manrope,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable(onClick = onDismiss)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.text2,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.red)
                        .clickable(onClick = onConfirm)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = confirmLabel,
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
