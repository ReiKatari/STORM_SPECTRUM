package com.stormspectrum.emulator.ui.emulator

import android.content.Context
import android.os.BatteryManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.BitmapFactory
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CheatItem
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormChoiceOption
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.common.StormSettingsChoiceDialog
import com.stormspectrum.emulator.ui.common.stormBottomSystemBarPadding
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.ra.GameAchievementsDialog
import com.stormspectrum.emulator.ui.ra.RaMeasuredProgress
import com.stormspectrum.emulator.ui.settings.InterlockInlineHint
import com.stormspectrum.emulator.ui.settings.VideoInterlockBanner
import com.stormspectrum.emulator.ui.settings.VideoInterlockCompactLine
import com.stormspectrum.emulator.ui.settings.applyBalancedProfile
import com.stormspectrum.emulator.ui.settings.computeVideoInterlockState
import com.stormspectrum.emulator.ui.settings.readDisplayRefreshHz
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.CompilerStats
import ru.stormgames.spectrum.NativeCore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private enum class PauseSubDialog {
    NONE,
    SLOTS,
    VIDEO,
    AUDIO,
    CHEATS,
    CORE_ENGINE,
    ACHIEVEMENTS,
    CUSTOMIZE,
    RAM_FINDER,
    CONFIRM_RESET,
    CONFIRM_EXIT,
}

private data class PauseTileItem(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val accent: Color,
    val isExtended: Boolean = false,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
fun PauseMenuOverlay(
    rom: RomEntry,
    system: SpectrumSystem,
    submodel: Int,
    fastForward: Boolean,
    keyboardVisible: Boolean,
    isVulkanActive: Boolean = false,
    sessionStartMs: Long = 0L,
    compilerStats: CompilerStats,
    raSession: RaGameSession?,
    raHardcore: Boolean,
    raPrimedIds: Set<Int> = emptySet(),
    raMeasuredMap: Map<Int, RaMeasuredProgress> = emptyMap(),
    onResume: () -> Unit,
    onReset: (hard: Boolean) -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onRewindStep: () -> Unit,
    onToggleFastForward: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onOpenTapeDeck: () -> Unit,
    onCaptureScreenshot: () -> Unit,
    onOpenConsoleSkins: () -> Unit,
    onOpenOverlayManager: () -> Unit,
    onOpenLayoutEditor: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenRaLogin: () -> Unit = {},
    onToggleHardcoreMode: ((Boolean) -> Unit)? = null,
    onSelectSystemAndModel: (SpectrumSystem, Int) -> Unit,
    onSetCompilerMode: (Int) -> Unit,
    onApplyConfig: () -> Unit,
    onCheatsUpdated: (List<CheatItem>) -> Unit,
    onRamResetSearch: (region: Int, valueSize: Int) -> Int,
    onRamFilterSearch: (cmpOp: Int, targetVal: Int) -> Int,
    onRamFetchResults: () -> List<RamSearchHit>,
    onExitGame: () -> Unit,
) {
    BackHandler(onBack = onResume)
    val colors = watermelon
    val context = LocalContext.current
    val coreCfg = SpectrumPrefs.coreConfigState.value
    val overlayProf = SpectrumPrefs.overlayStates[system] ?: SpectrumPrefs.defaultOverlayFor(system)
    var subDialog by remember { mutableStateOf(PauseSubDialog.NONE) }
    var quickSlot by remember { mutableIntStateOf(SpectrumPrefs.getActiveQuickSlot()) }
    var hiddenTiles by remember { mutableStateOf(SpectrumPrefs.getHiddenPauseTiles()) }
    var extendedMode by remember(coreCfg.extendedPauseMenu) { mutableStateOf(coreCfg.extendedPauseMenu) }

    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val batteryPct = remember {
        runCatching {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100
        }.getOrDefault(100)
    }
    val sessionLabel = remember(sessionStartMs) {
        if (sessionStartMs <= 0L) {
            "0${context.getString(R.string.unit_minutes_short)}"
        } else {
            val elapsedSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceAtLeast(0L)
            val mins = (elapsedSec / 60L).toInt()
            val hrs = mins / 60
            val rem = mins % 60
            if (hrs > 0) "${hrs}${context.getString(R.string.unit_hours_short)} ${rem}${context.getString(R.string.unit_minutes_short)}"
            else if (mins > 0) "${mins}${context.getString(R.string.unit_minutes_short)}"
            else context.getString(R.string.pause_session_lt_min)
        }
    }

    val romKey = remember(rom) { RomRepository.getRomStorageKey(rom) }
    var cheats by remember(romKey) { mutableStateOf(SpectrumPrefs.getCheatsForRom(romKey)) }

    val displayHz = remember { readDisplayRefreshHz(context) }
    val interlock = computeVideoInterlockState(
        cfg = coreCfg,
        activeSlangpPath = overlayProf.retroArchShaderPath,
        effectiveFilter = overlayProf.shaderOverlay,
        isVulkan = isVulkanActive,
        displayRefreshHz = displayHz,
    )

    val allTiles = remember(
        system,
        fastForward,
        keyboardVisible,
        raHardcore,
        cheats,
        colors,
        context,
    ) {
        buildList {
            add(
                PauseTileItem(
                    key = "slots",
                    label = context.getString(R.string.pause_slots),
                    icon = Icons.Filled.Save,
                    accent = colors.green,
                    onClick = { subDialog = PauseSubDialog.SLOTS },
                ),
            )
            add(
                PauseTileItem(
                    key = "tape",
                    label = context.getString(R.string.pause_tape_deck),
                    icon = Icons.Filled.Album,
                    accent = Color(0xFF38BDF8),
                    enabled = system.hasTapeDeck,
                    onClick = onOpenTapeDeck,
                ),
            )
            add(
                PauseTileItem(
                    key = "keyboard",
                    label = context.getString(R.string.pause_keyboard),
                    icon = Icons.Filled.Keyboard,
                    accent = if (keyboardVisible) colors.green else colors.text,
                    onClick = {
                        onToggleKeyboard()
                        onResume()
                    },
                ),
            )
            add(
                PauseTileItem(
                    key = "video",
                    label = context.getString(R.string.pause_video),
                    icon = Icons.Filled.DisplaySettings,
                    accent = colors.green,
                    onClick = { subDialog = PauseSubDialog.VIDEO },
                ),
            )
            add(
                PauseTileItem(
                    key = "audio",
                    label = context.getString(R.string.pause_audio),
                    icon = Icons.Filled.VolumeUp,
                    accent = colors.green,
                    onClick = { subDialog = PauseSubDialog.AUDIO },
                ),
            )
            add(
                PauseTileItem(
                    key = "cheats",
                    label = context.getString(R.string.pause_cheats),
                    icon = Icons.Filled.Bolt,
                    accent = if (raHardcore) WatermelonColors.gold else Color(0xFFFF0055),
                    onClick = { subDialog = PauseSubDialog.CHEATS },
                ),
            )
            add(
                PauseTileItem(
                    key = "skins",
                    label = context.getString(R.string.pause_skins),
                    icon = Icons.Filled.Devices,
                    accent = colors.green,
                    onClick = onOpenConsoleSkins,
                ),
            )
            add(
                PauseTileItem(
                    key = "overlay",
                    label = context.getString(R.string.pause_overlay),
                    icon = Icons.Filled.Gamepad,
                    accent = colors.green,
                    onClick = onOpenOverlayManager,
                ),
            )
            add(
                PauseTileItem(
                    key = "fast_forward",
                    label = context.getString(if (fastForward) R.string.pause_ff_on else R.string.pause_ff_off),
                    icon = Icons.Filled.FastForward,
                    accent = if (fastForward) Color(0xFFF59E0B) else colors.text,
                    onClick = onToggleFastForward,
                ),
            )
            add(
                PauseTileItem(
                    key = "rewind",
                    label = context.getString(R.string.pause_rewind),
                    icon = Icons.Filled.History,
                    accent = if (raHardcore) WatermelonColors.gold else Color(0xFF38BDF8),
                    onClick = {
                        if (raHardcore) {
                            Toast.makeText(context, context.getString(R.string.ra_hardcore_blocked_rewind), Toast.LENGTH_SHORT).show()
                        } else {
                            onRewindStep()
                        }
                    },
                ),
            )
            add(
                PauseTileItem(
                    key = "achievements",
                    label = context.getString(R.string.pause_achievements),
                    icon = Icons.Filled.EmojiEvents,
                    accent = WatermelonColors.gold,
                    onClick = { subDialog = PauseSubDialog.ACHIEVEMENTS },
                ),
            )
            add(
                PauseTileItem(
                    key = "core_engine",
                    label = context.getString(R.string.pause_core),
                    icon = Icons.Filled.Memory,
                    accent = colors.green,
                    onClick = { subDialog = PauseSubDialog.CORE_ENGINE },
                ),
            )
            add(
                PauseTileItem(
                    key = "ram_finder",
                    label = context.getString(R.string.pause_ram_finder),
                    icon = Icons.Filled.Memory,
                    accent = if (raHardcore) WatermelonColors.gold else colors.green,
                    isExtended = true,
                    onClick = {
                        if (raHardcore) {
                            Toast.makeText(context, context.getString(R.string.ra_hardcore_blocked_ram_finder), Toast.LENGTH_SHORT).show()
                        } else {
                            subDialog = PauseSubDialog.RAM_FINDER
                        }
                    },
                ),
            )
            add(
                PauseTileItem(
                    key = "screenshot",
                    label = context.getString(R.string.pause_screenshot),
                    icon = Icons.Filled.CameraAlt,
                    accent = colors.green,
                    isExtended = true,
                    onClick = {
                        onCaptureScreenshot()
                        onResume()
                    },
                ),
            )
            add(
                PauseTileItem(
                    key = "layout_editor",
                    label = context.getString(R.string.pause_layout_editor),
                    icon = Icons.Filled.OpenWith,
                    accent = colors.green,
                    isExtended = true,
                    onClick = onOpenLayoutEditor,
                ),
            )
            add(
                PauseTileItem(
                    key = "settings",
                    label = context.getString(R.string.settings),
                    icon = Icons.Filled.Settings,
                    accent = colors.text,
                    isExtended = true,
                    onClick = onOpenSettings,
                ),
            )
            add(
                PauseTileItem(
                    key = "reset",
                    label = context.getString(R.string.pause_reset),
                    icon = Icons.Filled.RestartAlt,
                    accent = Color(0xFFF59E0B),
                    isExtended = true,
                    onClick = { subDialog = PauseSubDialog.CONFIRM_RESET },
                ),
            )
            add(
                PauseTileItem(
                    key = "exit",
                    label = context.getString(R.string.pause_exit),
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    accent = colors.red,
                    onClick = { subDialog = PauseSubDialog.CONFIRM_EXIT },
                ),
            )
        }
    }

    val visibleTiles = remember(allTiles, hiddenTiles, extendedMode) {
        allTiles.filter { tile ->
            !hiddenTiles.contains(tile.key) && (extendedMode || !tile.isExtended)
        }
    }

    val isLandscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val gridCols = if (isLandscape) 4 else 3

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC805070C))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .stormTopSystemBarPadding()
            .stormBottomSystemBarPadding()
            .stormHorizontalSafePadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Surface(
            color = colors.surface,
            shape = RoundedCornerShape(22.dp),
            elevation = 24.dp,
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .heightIn(max = 740.dp)
                .border(1.2.dp, colors.line, RoundedCornerShape(22.dp)),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                // Header: Title + Telemetry + Resume Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = rom.formattedTitle(coreCfg.romDisplayNameMode == 1),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        ) {
                            TelemetryPill(
                                text = "${system.label} • ${system.findSubmodel(submodel).label}",
                                color = colors.green,
                            )
                            TelemetryPill(
                                text = "${compilerStats.modeLabel()} • ${"%.1f".format(Locale.US, compilerStats.estimatedMhz)}MHz",
                                color = colors.text2,
                            )
                            TelemetryPill(
                                text = "$sessionLabel • $timeStr • $batteryPct%",
                                color = colors.text3,
                            )
                            if (raSession != null) {
                                TelemetryPill(
                                    text = stringResource(if (raHardcore) R.string.pause_ra_hardcore else R.string.pause_ra_casual),
                                    color = if (raHardcore) WatermelonColors.gold else Color(0xFF38BDF8),
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.green)
                            .clickable(onClick = onResume)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.pause_resume),
                            color = colors.onAccent,
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Quick Save Slot Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.pause_quick_slot_fmt, quickSlot),
                        color = colors.text,
                        fontFamily = WatermelonMono,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { subDialog = PauseSubDialog.SLOTS }
                            .weight(1f),
                    )
                    QuickBarPill(
                        label = stringResource(R.string.pause_save_state),
                        accent = colors.green,
                        onClick = { onSaveSlot(quickSlot) },
                    )
                    QuickBarPill(
                        label = if (raHardcore) "HC" else stringResource(R.string.pause_load_state),
                        accent = if (raHardcore) WatermelonColors.gold else Color(0xFF38BDF8),
                        onClick = {
                            if (raHardcore) {
                                Toast.makeText(context, context.getString(R.string.ra_hardcore_blocked_load_state), Toast.LENGTH_SHORT).show()
                            } else {
                                onLoadSlot(quickSlot)
                                onResume()
                            }
                        },
                    )
                }

                Spacer(Modifier.height(8.dp))

                VideoInterlockCompactLine(
                    state = interlock,
                    onClick = { subDialog = PauseSubDialog.VIDEO },
                )

                Spacer(Modifier.height(10.dp))

                // Pause Action Tile Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridCols),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                ) {
                    items(visibleTiles, key = { it.key }) { tile ->
                        PauseTileCard(tile = tile)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Footer: Extended Menu Toggle + Customize Tiles
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (extendedMode) colors.greenDim else colors.surface2)
                            .border(1.dp, if (extendedMode) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable {
                                val next = !extendedMode
                                extendedMode = next
                                SpectrumPrefs.updateCoreConfig { it.copy(extendedPauseMenu = next) }
                            }
                            .padding(vertical = 9.dp, horizontal = 10.dp),
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = null, tint = if (extendedMode) colors.green else colors.text2, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.pause_extended_menu),
                            color = if (extendedMode) colors.green else colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                            .clickable { subDialog = PauseSubDialog.CUSTOMIZE }
                            .padding(vertical = 9.dp, horizontal = 10.dp),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = colors.text2, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.pause_customize),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    when (subDialog) {
        PauseSubDialog.NONE -> Unit

        PauseSubDialog.SLOTS -> SaveSlotsDialog(
            rom = rom,
            activeSlot = quickSlot,
            raHardcoreActive = raHardcore,
            onSelectActive = {
                quickSlot = it
                SpectrumPrefs.setActiveQuickSlot(it)
            },
            onSaveSlot = { onSaveSlot(it) },
            onLoadSlot = {
                onLoadSlot(it)
                subDialog = PauseSubDialog.NONE
                onResume()
            },
            onHardcoreBlocked = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )

        PauseSubDialog.VIDEO -> VideoSettingsDialog(
            system = system,
            isVulkanActive = isVulkanActive,
            onConfigApplied = onApplyConfig,
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )

        PauseSubDialog.AUDIO -> AudioMixerDialog(
            onConfigApplied = onApplyConfig,
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )

        PauseSubDialog.CHEATS -> CheatsDialog(
            cheats = cheats,
            raHardcoreActive = raHardcore,
            onOpenRamFinder = {
                if (raHardcore) {
                    Toast.makeText(context, context.getString(R.string.ra_hardcore_blocked_ram_finder), Toast.LENGTH_SHORT).show()
                } else {
                    subDialog = PauseSubDialog.RAM_FINDER
                }
            },
            onUpdateCheats = { next ->
                cheats = next
                SpectrumPrefs.saveCheatsForRom(romKey, next)
                onCheatsUpdated(next)
            },
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )

        PauseSubDialog.CORE_ENGINE -> CoreEngineDialog(
            activeSystem = system,
            activeSubmodel = submodel,
            compilerStats = compilerStats,
            onSelectSystemAndModel = onSelectSystemAndModel,
            onSetCompilerMode = onSetCompilerMode,
            onConfigApplied = onApplyConfig,
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )

        PauseSubDialog.ACHIEVEMENTS -> GameAchievementsDialog(
            gameTitleFallback = rom.formattedTitle(coreCfg.romDisplayNameMode == 1),
            session = raSession,
            raHardcoreActive = raHardcore,
            primedIds = raPrimedIds,
            measuredMap = raMeasuredMap,
            onToggleHardcoreMode = onToggleHardcoreMode,
            onOpenLogin = {
                subDialog = PauseSubDialog.NONE
                onOpenRaLogin()
            },
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )

        PauseSubDialog.CUSTOMIZE -> PauseCustomizerDialog(
            allTiles = allTiles,
            hiddenTiles = hiddenTiles,
            onToggleTile = { key, visible ->
                val next = if (visible) hiddenTiles - key else hiddenTiles + key
                hiddenTiles = next
                SpectrumPrefs.setHiddenPauseTiles(next)
            },
            onResetDefaults = {
                hiddenTiles = emptySet()
                SpectrumPrefs.setHiddenPauseTiles(emptySet())
            },
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )

        PauseSubDialog.RAM_FINDER -> RamCheatFinderDialog(
            system = system,
            onResetSearch = onRamResetSearch,
            onFilterSearch = onRamFilterSearch,
            onFetchResults = onRamFetchResults,
            onAddAsCheat = { name, code ->
                val next = cheats + CheatItem(UUID.randomUUID().toString(), name, code, true)
                cheats = next
                SpectrumPrefs.saveCheatsForRom(romKey, next)
                onCheatsUpdated(next)
            },
            onDismiss = { subDialog = PauseSubDialog.NONE },
        )

        PauseSubDialog.CONFIRM_RESET -> StormDsDialogScaffold(
            onDismiss = { subDialog = PauseSubDialog.NONE },
            title = stringResource(R.string.pause_confirm_reset),
            subtitle = "${system.label} • ${system.findSubmodel(submodel).label}",
            icon = Icons.Filled.RestartAlt,
            iconTint = Color(0xFFF59E0B),
            maxWidth = 480.dp,
            maxHeightFraction = 0.70f,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StormDsPreferenceCard(
                    title = stringResource(R.string.pause_reset_soft),
                    icon = Icons.Filled.RestartAlt,
                    horizontalPadding = 0.dp,
                    onClick = {
                        onReset(false)
                        subDialog = PauseSubDialog.NONE
                        onResume()
                    },
                )
                StormDsPreferenceCard(
                    title = stringResource(R.string.pause_reset),
                    summary = rom.formattedTitle(coreCfg.romDisplayNameMode == 1),
                    icon = Icons.Filled.RestartAlt,
                    iconTint = colors.red,
                    horizontalPadding = 0.dp,
                    onClick = {
                        onReset(true)
                        subDialog = PauseSubDialog.NONE
                        onResume()
                    },
                )
            }
        }

        PauseSubDialog.CONFIRM_EXIT -> StormDsDialogScaffold(
            onDismiss = { subDialog = PauseSubDialog.NONE },
            title = stringResource(R.string.pause_exit),
            subtitle = rom.formattedTitle(coreCfg.romDisplayNameMode == 1),
            icon = Icons.AutoMirrored.Filled.ExitToApp,
            iconTint = colors.red,
            maxWidth = 460.dp,
            maxHeightFraction = 0.65f,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(R.string.pause_confirm_exit),
                    color = colors.text2,
                    fontSize = 13.5.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                            .clickable { subDialog = PauseSubDialog.NONE }
                            .padding(vertical = 11.dp),
                    ) {
                        Text(stringResource(R.string.cancel), color = colors.text2, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.red)
                            .clickable {
                                subDialog = PauseSubDialog.NONE
                                onExitGame()
                            }
                            .padding(vertical = 11.dp),
                    ) {
                        Text(stringResource(R.string.confirm), color = Color.White, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(watermelon.surface2)
            .border(0.8.dp, watermelon.line, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = color,
            fontFamily = WatermelonMono,
            fontSize = 9.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun QuickBarPill(
    label: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            color = accent,
            fontFamily = SpaceGrotesk,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun PauseTileCard(tile: PauseTileItem) {
    val colors = watermelon
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .alpha(if (tile.enabled) 1f else 0.42f)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(14.dp))
            .clickable(enabled = tile.enabled, onClick = tile.onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
    ) {
        Icon(
            imageVector = tile.icon,
            contentDescription = tile.label,
            tint = tile.accent,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = tile.label,
            color = colors.text,
            fontFamily = SpaceGrotesk,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 13.sp,
        )
    }
}

@Composable
private fun PauseCustomizerDialog(
    allTiles: List<PauseTileItem>,
    hiddenTiles: Set<String>,
    onToggleTile: (String, Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit,
) {
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.pause_customize),
        icon = Icons.Filled.Tune,
        maxWidth = 760.dp,
        maxHeightFraction = 0.85f,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            allTiles.forEach { tile ->
                val visible = !hiddenTiles.contains(tile.key)
                StormDsSwitchPreferenceCard(
                    title = tile.label,
                    checked = visible,
                    onCheckedChange = { onToggleTile(tile.key, it) },
                    icon = tile.icon,
                )
            }
            Spacer(Modifier.height(4.dp))
            StormDsPreferenceCard(
                title = stringResource(R.string.reset),
                icon = Icons.Filled.RestartAlt,
                iconTint = watermelon.red,
                onClick = onResetDefaults,
            )
        }
    }
}

@Composable
private fun SaveSlotsDialog(
    rom: RomEntry,
    activeSlot: Int,
    raHardcoreActive: Boolean,
    onSelectActive: (Int) -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onHardcoreBlocked: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val dateFmt = remember { SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()) }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.pause_slots),
        subtitle = stringResource(R.string.pause_quick_slot_fmt, activeSlot),
        icon = Icons.Filled.Save,
        maxWidth = 820.dp,
        maxHeightFraction = 0.85f,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            contentPadding = PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth(),
        ) {
            items((1..10).toList(), key = { it }) { slot ->
                val stateFile = remember(rom.uriString, slot) { RomRepository.getStateFile(context, rom, slot) }
                val thumbFile = remember(rom.uriString, slot) { RomRepository.getStateThumbFile(context, rom, slot) }
                val exists = stateFile.isFile
                val thumbBitmap = remember(thumbFile.absolutePath, exists, thumbFile.lastModified()) {
                    if (thumbFile.isFile) BitmapFactory.decodeFile(thumbFile.absolutePath)?.asImageBitmap() else null
                }
                val isActive = slot == activeSlot
                val timeLabel = remember(exists, stateFile.lastModified()) {
                    if (exists) dateFmt.format(Date(stateFile.lastModified())) else context.getString(R.string.empty_slot)
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isActive) colors.greenDim else colors.surface2)
                        .border(if (isActive) 1.5.dp else 1.dp, if (isActive) colors.green else colors.line, RoundedCornerShape(14.dp))
                        .clickable { onSelectActive(slot) }
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF0A0D14)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (thumbBitmap != null) {
                            Image(
                                bitmap = thumbBitmap,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = if (exists) "SAV #$slot" else stringResource(R.string.empty_slot),
                                color = colors.text3,
                                fontFamily = WatermelonMono,
                                fontSize = 11.sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.7f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "#$slot",
                                color = if (isActive) colors.green else Color.White,
                                fontFamily = WatermelonMono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    Text(
                        text = timeLabel,
                        color = colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                                .clickable {
                                    onSelectActive(slot)
                                    onSaveSlot(slot)
                                }
                                .padding(vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.save),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        !exists -> colors.surface
                                        raHardcoreActive -> WatermelonColors.gold.copy(alpha = 0.16f)
                                        else -> colors.green
                                    },
                                )
                                .border(
                                    1.dp,
                                    when {
                                        !exists -> colors.line
                                        raHardcoreActive -> WatermelonColors.gold.copy(alpha = 0.55f)
                                        else -> colors.green
                                    },
                                    RoundedCornerShape(8.dp),
                                )
                                .clickable(enabled = exists) {
                                    if (raHardcoreActive) {
                                        onHardcoreBlocked(context.getString(R.string.ra_hardcore_blocked_load_state))
                                    } else {
                                        onSelectActive(slot)
                                        onLoadSlot(slot)
                                    }
                                }
                                .padding(vertical = 6.dp),
                        ) {
                            Text(
                                text = if (raHardcoreActive) "HC" else stringResource(R.string.load),
                                color = when {
                                    !exists -> colors.text3
                                    raHardcoreActive -> WatermelonColors.gold
                                    else -> colors.onAccent
                                },
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoSettingsDialog(
    system: SpectrumSystem,
    isVulkanActive: Boolean,
    onConfigApplied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val cfg = SpectrumPrefs.coreConfigState.value
    val overlayProf = SpectrumPrefs.overlayStates[system] ?: SpectrumPrefs.defaultOverlayFor(system)
    val activeFilter = overlayProf.shaderOverlay
    val displayRefreshHz = remember { readDisplayRefreshHz(context) }
    val interlock = computeVideoInterlockState(
        cfg = cfg,
        activeSlangpPath = overlayProf.retroArchShaderPath,
        effectiveFilter = activeFilter,
        isVulkan = isVulkanActive,
        displayRefreshHz = displayRefreshHz,
        fsrQualityMode = cfg.fsrQualityMode,
        fsrSharpness = cfg.fsrSharpness,
    )
    val clearSlangp: () -> Unit = {
        SpectrumPrefs.updateOverlayProfile(system) { it.copy(retroArchShaderPath = "") }
        runCatching { NativeCore.setLibrashaderPreset("") }
        onConfigApplied()
    }
    val filterModes = listOf(
        NativeCore.FILTER_RGB_SUBPIXEL to R.string.filter_rgb_subpixel,
        NativeCore.FILTER_LCD_GRID to R.string.filter_lcd_grid,
        NativeCore.FILTER_SHARP_BILINEAR to R.string.filter_sharp_bilinear,
        NativeCore.FILTER_CRT_SCANLINES to R.string.filter_crt_scanlines,
        NativeCore.FILTER_XBRZ_LITE to R.string.filter_xbrz_lite,
        NativeCore.FILTER_NEAREST to R.string.filter_nearest,
        NativeCore.FILTER_BILINEAR to R.string.filter_bilinear,
        NativeCore.FILTER_FSR1 to R.string.filter_fsr1,
        NativeCore.FILTER_FSR3 to R.string.filter_fsr3,
    )
    val fsrQualities = listOf(
        0 to R.string.vid_fsr_q_quality,
        1 to R.string.vid_fsr_q_balanced,
        2 to R.string.vid_fsr_q_performance,
        3 to R.string.vid_fsr_q_ultra,
    )
    val depth3dModes = listOf(
        0 to R.string.vid_depth3d_mode_off,
        1 to R.string.vid_depth3d_mode_sbs,
        2 to R.string.vid_depth3d_mode_anaglyph,
    )
    var showFsrQualityChoice by remember { mutableStateOf(false) }
    var showDepth3dModeChoice by remember { mutableStateOf(false) }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.set_video_title),
        icon = Icons.Filled.DisplaySettings,
        maxWidth = 760.dp,
        maxHeightFraction = 0.85f,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VideoInterlockBanner(
                state = interlock,
                compact = true,
                onClearSlangp = clearSlangp,
                onSwitchToBalanced = {
                    applyBalancedProfile()
                    onConfigApplied()
                },
            )

            StormDsPreferenceCategory(title = stringResource(R.string.vid_builtin_filter))

            filterModes.forEach { (id, titleRes) ->
                val sel = activeFilter == id && !interlock.hasActiveSlangp
                val isFsr3 = id == NativeCore.FILTER_FSR3
                val lockedByMaxPerf = isFsr3 && interlock.isMaxPerformance
                val rowEnabled = !interlock.builtinFiltersLocked && !lockedByMaxPerf
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (rowEnabled) 1f else 0.48f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (sel) colors.greenDim else colors.surface2)
                        .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                        .clickable(enabled = rowEnabled) {
                            SpectrumPrefs.updateOverlayProfile(system) { it.copy(shaderOverlay = id, retroArchShaderPath = "") }
                            SpectrumPrefs.updateCoreConfig { it.copy(videoFilter = id) }
                            runCatching { NativeCore.setLibrashaderPreset("") }
                            onConfigApplied()
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = stringResource(titleRes),
                        color = if (sel) colors.green else colors.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    if (lockedByMaxPerf && !interlock.builtinFiltersLocked) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(Color(0xFFF59E0B).copy(alpha = 0.2f))
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(10.dp))
                            Text(
                                text = stringResource(R.string.video_interlock_locked_by_max_perf_tag),
                                color = Color(0xFFF59E0B),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (interlock.hasActiveSlangp) {
                InterlockInlineHint(
                    message = stringResource(R.string.video_interlock_locked_by_slangp),
                    actionLabel = stringResource(R.string.video_interlock_clear_slangp),
                    isWarning = true,
                    onAction = clearSlangp,
                )
            } else if (!interlock.isFsrFilter) {
                InterlockInlineHint(message = stringResource(R.string.fsr_interlock_requires_fsr))
            }

            val activeFsrPill = stringResource(
                fsrQualities.getOrElse(cfg.fsrQualityMode.coerceIn(0, 3)) { fsrQualities.first() }.second,
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.vid_fsr_quality),
                summary = activeFsrPill,
                enabled = !interlock.fsrParamsLocked,
                horizontalPadding = 0.dp,
                onClick = { showFsrQualityChoice = true },
            )

            var fsrSharpnessSlider by remember(cfg.fsrSharpness) {
                mutableFloatStateOf(cfg.fsrSharpness.toFloat())
            }
            Column(modifier = Modifier.fillMaxWidth().alpha(if (interlock.fsrParamsLocked) 0.48f else 1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.vid_fsr_sharpness), color = colors.text, fontSize = 12.sp)
                    Text("${fsrSharpnessSlider.roundToInt().coerceIn(0, 100)}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp)
                }
                Slider(
                    value = fsrSharpnessSlider,
                    onValueChange = { fsrSharpnessSlider = it },
                    onValueChangeFinished = {
                        val clamped = fsrSharpnessSlider.roundToInt().coerceIn(0, 100)
                        fsrSharpnessSlider = clamped.toFloat()
                        SpectrumPrefs.updateCoreConfig { it.copy(fsrSharpness = clamped) }
                        onConfigApplied()
                    },
                    enabled = !interlock.fsrParamsLocked,
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                )
            }

            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.vid_frame_gen_title),
                summary = if (interlock.frameGenLocked) {
                    stringResource(R.string.video_interlock_frame_gen_locked_max_perf)
                } else {
                    stringResource(R.string.vid_frame_gen_sub)
                },
                checked = cfg.frameGenEnabled,
                onCheckedChange = { checked ->
                    SpectrumPrefs.updateCoreConfig { it.copy(frameGenEnabled = checked) }
                    onConfigApplied()
                },
                enabled = !interlock.frameGenLocked,
                horizontalPadding = 0.dp,
            )
            if (interlock.showVulkanLowHzWarning && cfg.frameGenEnabled) {
                InterlockInlineHint(
                    message = stringResource(R.string.video_interlock_frame_gen_vulkan_hz_warn),
                    isWarning = true,
                )
            }

            StormDsPreferenceCategory(title = stringResource(R.string.vid_depth3d_section))
            val curDepthLabel = stringResource(
                depth3dModes.firstOrNull { it.first == cfg.depth3dMode }?.second ?: R.string.vid_depth3d_mode_off,
            )
            StormDsPreferenceCard(
                title = stringResource(R.string.vid_depth3d_mode_title),
                summary = curDepthLabel,
                icon = Icons.Filled.ViewInAr,
                horizontalPadding = 0.dp,
                onClick = { showDepth3dModeChoice = true },
            )
            if (cfg.depth3dMode != 0) {
                var strengthSlider by remember(cfg.depth3dStrength) { mutableFloatStateOf(cfg.depth3dStrength.toFloat()) }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(R.string.vid_depth3d_strength_title), color = colors.text, fontSize = 12.sp)
                        Text("${strengthSlider.roundToInt()}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp)
                    }
                    Slider(
                        value = strengthSlider,
                        onValueChange = { strengthSlider = it },
                        onValueChangeFinished = {
                            val clamped = strengthSlider.roundToInt().coerceIn(0, 100)
                            SpectrumPrefs.updateCoreConfig { it.copy(depth3dStrength = clamped) }
                            onConfigApplied()
                        },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                    )
                }
            }

            StormDsPreferenceCategory(title = "Sinclair Display")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(1, 2, 3, 4).forEach { scale ->
                    val sel = cfg.resolutionScale == scale
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) colors.green else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                            .clickable {
                                SpectrumPrefs.updateCoreConfig { it.copy(resolutionScale = scale) }
                                onConfigApplied()
                            }
                            .padding(vertical = 8.dp),
                    ) {
                        Text("${scale}x", color = if (sel) colors.onAccent else colors.text, fontFamily = WatermelonMono, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    0 to R.string.vid_aspect_orig,
                    1 to R.string.vid_aspect_int,
                    2 to R.string.vid_aspect_full,
                ).forEach { (aspectId, labelRes) ->
                    val sel = cfg.aspectMode == aspectId
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) colors.greenDim else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                            .clickable {
                                SpectrumPrefs.updateCoreConfig { it.copy(aspectMode = aspectId) }
                                onConfigApplied()
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                    ) {
                        Text(stringResource(labelRes), color = if (sel) colors.green else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    0 to "No Border",
                    1 to "Normal",
                    2 to "Full Overscan",
                ).forEach { (bMode, label) ->
                    val sel = cfg.borderMode == bMode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) colors.greenDim else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(8.dp))
                            .clickable {
                                SpectrumPrefs.updateCoreConfig { it.copy(borderMode = bMode) }
                                onConfigApplied()
                            }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                    ) {
                        Text(label, color = if (sel) colors.green else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    if (showFsrQualityChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_fsr_quality),
            icon = Icons.Filled.Tune,
            options = fsrQualities.map { StormChoiceOption(stringResource(it.second)) },
            selectedIndex = cfg.fsrQualityMode.coerceIn(0, 3),
            onSelect = { idx ->
                SpectrumPrefs.updateCoreConfig { it.copy(fsrQualityMode = idx) }
                onConfigApplied()
                showFsrQualityChoice = false
            },
            onDismiss = { showFsrQualityChoice = false },
        )
    }

    if (showDepth3dModeChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_depth3d_mode_title),
            icon = Icons.Filled.ViewInAr,
            options = depth3dModes.map { StormChoiceOption(stringResource(it.second)) },
            selectedIndex = depth3dModes.indexOfFirst { it.first == cfg.depth3dMode }.coerceAtLeast(0),
            onSelect = { idx ->
                val chosen = depth3dModes.getOrElse(idx) { depth3dModes.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(depth3dMode = chosen) }
                onConfigApplied()
                showDepth3dModeChoice = false
            },
            onDismiss = { showDepth3dModeChoice = false },
        )
    }
}

@Composable
private fun AudioMixerDialog(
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
                icon = Icons.Filled.VolumeUp,
                horizontalPadding = 0.dp,
            )

            MixerVolumeSlider(
                label = stringResource(R.string.aud_master),
                value = cfg.masterVolume,
                onCommit = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(masterVolume = v) }
                    onConfigApplied()
                },
            )
            MixerVolumeSlider(
                label = "ULA Beeper",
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
                title = "AY-3-8912 / YM2149 Sound Chip",
                checked = cfg.ayEnabled,
                onCheckedChange = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(ayEnabled = v) }
                    onConfigApplied()
                },
                icon = Icons.Filled.GraphicEq,
                horizontalPadding = 0.dp,
            )
            StormDsSwitchPreferenceCard(
                title = "TurboSound FM (Dual AY)",
                checked = cfg.turbosoundEnabled,
                onCheckedChange = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(turbosoundEnabled = v) }
                    onConfigApplied()
                },
                horizontalPadding = 0.dp,
            )
            StormDsSwitchPreferenceCard(
                title = "Covox 8-bit DAC",
                checked = cfg.covoxEnabled,
                onCheckedChange = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(covoxEnabled = v) }
                    onConfigApplied()
                },
                horizontalPadding = 0.dp,
            )
            StormDsSwitchPreferenceCard(
                title = "Dynamic Rate Control",
                checked = cfg.dynamicRateControl,
                onCheckedChange = { v ->
                    SpectrumPrefs.updateCoreConfig { it.copy(dynamicRateControl = v) }
                    onConfigApplied()
                },
                horizontalPadding = 0.dp,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    NativeCore.AY_STEREO_ABC to "ABC Stereo",
                    NativeCore.AY_STEREO_ACB to "ACB Stereo",
                    NativeCore.AY_STEREO_MONO to "Mono",
                ).forEach { (mode, label) ->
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
                        Text(label, color = if (sel) colors.green else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MixerVolumeSlider(
    label: String,
    value: Float,
    onCommit: (Float) -> Unit,
) {
    val colors = watermelon
    var draft by remember(value) { mutableFloatStateOf(value.coerceIn(0f, 1.5f)) }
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
            onValueChangeFinished = { onCommit(draft) },
            valueRange = 0f..1.5f,
            colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
        )
    }
}

@Composable
private fun CheatsDialog(
    cheats: List<CheatItem>,
    raHardcoreActive: Boolean,
    onOpenRamFinder: () -> Unit,
    onUpdateCheats: (List<CheatItem>) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.pause_cheats),
        icon = Icons.Filled.Bolt,
        iconTint = Color(0xFFFF0055),
        maxWidth = 760.dp,
        maxHeightFraction = 0.85f,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (raHardcoreActive) {
                InterlockInlineHint(
                    message = stringResource(R.string.ra_hardcore_blocked_cheats),
                    isWarning = true,
                )
            }

            StormDsPreferenceCard(
                title = stringResource(R.string.pause_ram_finder),
                summary = "POKE Cheat Generator",
                icon = Icons.Filled.Memory,
                enabled = !raHardcoreActive,
                horizontalPadding = 0.dp,
                onClick = onOpenRamFinder,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    if (name.isEmpty()) {
                        Text(stringResource(R.string.rom_cheats_name_label), color = colors.text3, fontSize = 12.sp)
                    }
                    BasicTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        textStyle = TextStyle(color = colors.text, fontSize = 12.5.sp),
                        cursorBrush = SolidColor(colors.green),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    if (code.isEmpty()) {
                        Text(stringResource(R.string.cheat_code_hint), color = colors.text3, fontFamily = WatermelonMono, fontSize = 11.5.sp)
                    }
                    BasicTextField(
                        value = code,
                        onValueChange = { code = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color(0xFF4ADE80), fontFamily = WatermelonMono, fontSize = 12.sp),
                        cursorBrush = SolidColor(Color(0xFFFF0055)),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFF0055))
                        .clickable {
                            val cleanCode = code.trim()
                            if (cleanCode.isNotEmpty()) {
                                val cleanName = name.trim().ifEmpty { cleanCode }
                                onUpdateCheats(cheats + CheatItem(UUID.randomUUID().toString(), cleanName, cleanCode, true))
                                name = ""
                                code = ""
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            if (cheats.isEmpty()) {
                Text(
                    text = stringResource(R.string.rom_cheats_empty_desc),
                    color = colors.text3,
                    fontSize = 12.sp,
                )
            } else {
                cheats.forEach { cheat ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, if (cheat.enabled) Color(0xFFFF0055) else colors.line, RoundedCornerShape(12.dp))
                            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cheat.name, color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(cheat.code, color = Color(0xFF4ADE80), fontFamily = WatermelonMono, fontSize = 11.sp)
                        }
                        IconButton(
                            onClick = { onUpdateCheats(cheats.filterNot { it.id == cheat.id }) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = colors.red, modifier = Modifier.size(16.dp))
                        }
                        StormDsSwitch(
                            checked = cheat.enabled && !raHardcoreActive,
                            enabled = !raHardcoreActive,
                            onCheckedChange = { checked ->
                                onUpdateCheats(cheats.map { if (it.id == cheat.id) it.copy(enabled = checked) else it })
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoreEngineDialog(
    activeSystem: SpectrumSystem,
    activeSubmodel: Int,
    compilerStats: CompilerStats,
    onSelectSystemAndModel: (SpectrumSystem, Int) -> Unit,
    onSetCompilerMode: (Int) -> Unit,
    onConfigApplied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    val cfg = SpectrumPrefs.coreConfigState.value

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.pause_core),
        subtitle = "${activeSystem.label} • ${activeSystem.findSubmodel(activeSubmodel).label}",
        icon = Icons.Filled.Memory,
        maxWidth = 780.dp,
        maxHeightFraction = 0.85f,
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Live STORM-Compiler Telemetry Readout
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                    .padding(12.dp),
            ) {
                Text(
                    text = "JIT: ${compilerStats.modeLabel()} | Native=${compilerStats.nativeJitActive} | Blocks=${compilerStats.compiledBlocks} | Hits=${compilerStats.cacheHits} | ${"%.2f".format(Locale.US, compilerStats.estimatedMhz)} MHz",
                    color = colors.green,
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                )
            }

            StormDsPreferenceCategory(title = "STORM-Compiler Mode")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    NativeCore.JIT_INTERPRETER to "Interp",
                    NativeCore.JIT_CACHED_BLOCK to "Cached",
                    NativeCore.JIT_THREADED_SUPER to "Threaded",
                    NativeCore.JIT_STORM_COMPILER to "STORM JIT",
                ).forEach { (mode, label) ->
                    val sel = cfg.jitMode == mode
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (sel) colors.green else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                            .clickable { onSetCompilerMode(mode) }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(label, color = if (sel) colors.onAccent else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            StormDsPreferenceCategory(title = "CPU Turbo MHz")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(0 to "3.5", 7 to "7", 14 to "14", 28 to "28", 56 to "56").forEach { (mhz, label) ->
                    val sel = cfg.cpuTurboMhz == mhz
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (sel) colors.greenDim else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                            .clickable {
                                SpectrumPrefs.updateCoreConfig { it.copy(cpuTurboMhz = mhz) }
                                onConfigApplied()
                            }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(label, color = if (sel) colors.green else colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            StormDsPreferenceCategory(title = "System & Submodel")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                SpectrumSystem.entries.forEach { sys ->
                    val sel = sys == activeSystem
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (sel) colors.green else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                            .clickable { onSelectSystemAndModel(sys, sys.defaultSubmodel) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(sys.label, color = if (sel) colors.onAccent else colors.text, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                activeSystem.submodels.forEach { sub ->
                    val sel = sub.id == activeSubmodel
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (sel) colors.greenDim else colors.surface2)
                            .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                            .clickable { onSelectSystemAndModel(activeSystem, sub.id) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(sub.label, color = if (sel) colors.green else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
