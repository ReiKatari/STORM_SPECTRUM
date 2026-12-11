package com.stormspectrum.emulator.ui.emulator

import android.content.Context
import android.content.SharedPreferences
import android.graphics.BitmapFactory
import android.os.BatteryManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.DisplaySettings
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VideogameAsset
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
import androidx.preference.PreferenceManager
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.BoxArtRepository
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CheatItem
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormChoiceOption
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.common.StormSettingsChoiceDialog
import com.stormspectrum.emulator.ui.common.StormShaderGalleryDialog
import com.stormspectrum.emulator.ui.common.UnifiedBackButton
import com.stormspectrum.emulator.ui.common.bouncingClickable
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.ra.GameAchievementsDialog
import com.stormspectrum.emulator.ui.ra.RaMeasuredProgress
import com.stormspectrum.emulator.ui.settings.InterlockInlineHint
import com.stormspectrum.emulator.ui.settings.VideoInterlockBanner
import com.stormspectrum.emulator.ui.settings.applyBalancedProfile
import com.stormspectrum.emulator.ui.settings.computeVideoInterlockState
import com.stormspectrum.emulator.ui.settings.readDisplayRefreshHz
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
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
    RAM_FINDER,
}

private enum class PauseConfirmTarget {
    RESET,
    EXIT,
}

private data class PauseTileEntry(
    val def: PauseTileDefinition,
    val labelOverride: String? = null,
    val badge: String? = null,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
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
    onOpenMagicStudio: () -> Unit = {},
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
    StormDialogImmersiveEffect()

    val colors = watermelon
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.screenWidthDp > configuration.screenHeightDp
    val coreCfg = SpectrumPrefs.coreConfigState.value

    var subDialog by remember { mutableStateOf(PauseSubDialog.NONE) }
    var confirmingTarget by remember { mutableStateOf<PauseConfirmTarget?>(null) }
    var showCustomizer by remember { mutableStateOf(false) }
    var customizationVersion by remember { mutableIntStateOf(0) }
    var quickSlot by remember { mutableIntStateOf(SpectrumPrefs.getActiveQuickSlot()) }
    var extendedMode by remember(coreCfg.extendedPauseMenu) { mutableStateOf(coreCfg.extendedPauseMenu) }
    val resumeFocusRequester = remember { FocusRequester() }

    val store = remember(context) { PauseMenuCustomizationStore(context) }
    DisposableEffect(context) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key.startsWith("pause_menu_")) {
                customizationVersion++
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val batteryManager = remember(context) {
        context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
    }
    var batteryLevelState by remember { mutableStateOf<Int?>(null) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    var currentTimeStr by remember { mutableStateOf(timeFormatter.format(Date())) }
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(batteryManager) {
        while (true) {
            val level = withContext(Dispatchers.IO) {
                batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            }
            batteryLevelState = if (level in 0..100) level else null
            currentTimeStr = timeFormatter.format(Date())
            nowEpochMs = System.currentTimeMillis()
            delay(30_000L)
        }
    }
    val batteryLevel = batteryLevelState

    val formattedSession = remember(sessionStartMs, nowEpochMs) {
        val durationSec = if (sessionStartMs > 0L) ((nowEpochMs - sessionStartMs) / 1000L).coerceAtLeast(0L) else 0L
        val mins = (durationSec / 60L).toInt()
        val hours = mins / 60
        val remMins = mins % 60
        when {
            mins < 1 -> context.getString(R.string.pause_session_lt_min)
            hours > 0 -> "${hours}${context.getString(R.string.unit_hours_short)} ${remMins}${context.getString(R.string.unit_minutes_short)}"
            else -> "${mins}${context.getString(R.string.unit_minutes_short)}"
        }
    }

    val totalPlayLabel = remember(rom.totalPlaySeconds) {
        val totalMins = rom.totalPlaySeconds / 60L
        if (totalMins <= 0L) {
            null
        } else {
            val h = totalMins / 60L
            val m = totalMins % 60L
            if (h > 0L) {
                "${h}${context.getString(R.string.unit_hours_short)} ${m}${context.getString(R.string.unit_minutes_short)}"
            } else {
                "${m}${context.getString(R.string.unit_minutes_short)}"
            }
        }
    }

    val romKey = remember(rom) { RomRepository.getRomStorageKey(rom) }
    var cheats by remember(romKey) { mutableStateOf(SpectrumPrefs.getCheatsForRom(romKey)) }

    val coverGen = SpectrumPrefs.coverCacheGenState.value
    val boxArtFile = remember(rom.uriString, coverGen) {
        BoxArtRepository.getCachedBoxArt(context, rom)
    }

    val allTileEntries = remember(
        system,
        fastForward,
        keyboardVisible,
        raHardcore,
        quickSlot,
        context,
    ) {
        listOf(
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
                def = PauseTileDefinition("skins", R.string.pause_skins, Icons.Filled.Devices, isExtended = false),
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
                onClick = { subDialog = PauseSubDialog.CHEATS },
            ),
            PauseTileEntry(
                def = PauseTileDefinition("achievements", R.string.pause_achievements, Icons.Filled.EmojiEvents, isExtended = false),
                onClick = { subDialog = PauseSubDialog.ACHIEVEMENTS },
            ),
            PauseTileEntry(
                def = PauseTileDefinition("settings", R.string.pause_settings, Icons.Filled.Settings, isExtended = false),
                onClick = onOpenSettings,
            ),
            PauseTileEntry(
                def = PauseTileDefinition("reset", R.string.pause_reset, Icons.Filled.RestartAlt, isExtended = false),
                destructive = true,
                onClick = { confirmingTarget = PauseConfirmTarget.RESET },
            ),
            PauseTileEntry(
                def = PauseTileDefinition("exit", R.string.pause_exit, Icons.AutoMirrored.Filled.Logout, isExtended = false),
                destructive = true,
                onClick = { confirmingTarget = PauseConfirmTarget.EXIT },
            ),
            // Extended tiles
            PauseTileEntry(
                def = PauseTileDefinition("slots", R.string.pause_slots, Icons.Filled.Layers, isExtended = true),
                onClick = { subDialog = PauseSubDialog.SLOTS },
            ),
            PauseTileEntry(
                def = PauseTileDefinition("video", R.string.pause_video, Icons.Filled.DisplaySettings, isExtended = true),
                onClick = { subDialog = PauseSubDialog.VIDEO },
            ),
            PauseTileEntry(
                def = PauseTileDefinition("audio", R.string.pause_audio, Icons.Filled.VolumeUp, isExtended = true),
                onClick = { subDialog = PauseSubDialog.AUDIO },
            ),
            PauseTileEntry(
                def = PauseTileDefinition("core_engine", R.string.pause_core, Icons.Filled.Memory, isExtended = true),
                onClick = { subDialog = PauseSubDialog.CORE_ENGINE },
            ),
            PauseTileEntry(
                def = PauseTileDefinition("ram_finder", R.string.pause_ram_finder, Icons.Filled.Search, isExtended = true),
                badge = if (raHardcore) "HC" else null,
                onClick = {
                    if (raHardcore) {
                        Toast.makeText(context, context.getString(R.string.ra_hardcore_blocked_ram_finder), Toast.LENGTH_SHORT).show()
                    } else {
                        subDialog = PauseSubDialog.RAM_FINDER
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
    }

    val displayedTiles = remember(allTileEntries, extendedMode, customizationVersion) {
        store.getVisibleOrderedItems(allTileEntries, extendedMode) { it.def.key }
    }

    val gridColumns = if (isLandscape) {
        when {
            displayedTiles.size <= 9 -> 3
            displayedTiles.size <= 12 -> 4
            else -> 5
        }
    } else {
        3
    }
    val panelMaxWidth = if (isLandscape) {
        when (gridColumns) {
            3 -> 480.dp
            4 -> 560.dp
            else -> 650.dp
        }
    } else {
        460.dp
    }

    BackHandler {
        when {
            subDialog != PauseSubDialog.NONE -> subDialog = PauseSubDialog.NONE
            showCustomizer -> showCustomizer = false
            confirmingTarget != null -> confirmingTarget = null
            else -> onResume()
        }
    }

    LaunchedEffect(resumeFocusRequester) {
        runCatching { resumeFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (colors.isDark) 0.82f else 0.65f))
            .focusProperties { canFocus = false }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onResume() }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && (event.key == Key.ButtonB || event.key == Key.Back || event.key == Key.Escape)) {
                    when {
                        subDialog != PauseSubDialog.NONE -> subDialog = PauseSubDialog.NONE
                        showCustomizer -> showCustomizer = false
                        confirmingTarget != null -> confirmingTarget = null
                        else -> onResume()
                    }
                    true
                } else {
                    false
                }
            },
        contentAlignment = if (isLandscape) Alignment.Center else Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = panelMaxWidth)
                .fillMaxWidth()
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .navigationBarsPadding()
                .padding(bottom = if (isLandscape) 4.dp else 12.dp)
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { /* consume clicks inside panel */ },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val horizontalEdge = if (isLandscape) 16.dp else 12.dp

            // Top Information Card: Box Art Thumbnail, Title, Paused, Telemetry & Outlined Resume Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalEdge, vertical = if (isLandscape) 3.dp else 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.line, RoundedCornerShape(16.dp))
                    .padding(horizontal = 11.dp, vertical = if (isLandscape) 6.dp else 7.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // Box Art Thumbnail (36.dp portrait / 34.dp landscape)
                        Box(
                            modifier = Modifier
                                .size(if (isLandscape) 34.dp else 36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (boxArtFile != null) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(boxArtFile).build(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.VideogameAsset,
                                    contentDescription = null,
                                    tint = colors.green,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Spacer(Modifier.width(9.dp))

                        // Title & Paused info
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = rom.formattedTitle(coreCfg.romDisplayNameMode == 1),
                                color = colors.text,
                                fontFamily = Manrope,
                                fontSize = if (isLandscape) 13.5.sp else 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 1.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.red.copy(alpha = 0.15f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.pause_paused_label),
                                        color = colors.red,
                                        fontFamily = Manrope,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp,
                                    )
                                }
                                if (totalPlayLabel != null) {
                                    Text(
                                        text = totalPlayLabel,
                                        color = colors.text2,
                                        fontFamily = Manrope,
                                        fontSize = 9.sp,
                                        modifier = Modifier.padding(start = 6.dp),
                                    )
                                }
                                if (isLandscape) {
                                    Text(
                                        text = buildString {
                                            append(" - ")
                                            append(currentTimeStr)
                                            if (batteryLevel != null) {
                                                append(" - ")
                                                append(batteryLevel)
                                                append("%")
                                            }
                                            append(" - ")
                                            append(formattedSession)
                                            append(" - ")
                                            append(system.fullName)
                                        },
                                        color = colors.text2,
                                        fontFamily = Manrope,
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                } else {
                                    Text(
                                        text = " - ${system.fullName}",
                                        color = colors.text2,
                                        fontFamily = Manrope,
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                }
                                if (raSession != null) {
                                    Spacer(Modifier.width(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (raHardcore) WatermelonColors.gold.copy(alpha = 0.18f)
                                                else Color(0xFF38BDF8).copy(alpha = 0.18f),
                                            )
                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                    ) {
                                        Text(
                                            text = stringResource(if (raHardcore) R.string.pause_ra_hardcore else R.string.pause_ra_casual),
                                            color = if (raHardcore) WatermelonColors.gold else Color(0xFF38BDF8),
                                            fontFamily = Manrope,
                                            fontSize = 7.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        // Outlined Resume pill in the banner
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .border(1.5.dp, colors.green.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                                .bouncingClickable(onClick = onResume)
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = stringResource(R.string.pause_resume),
                                    tint = colors.green,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.pause_resume),
                                    color = colors.green,
                                    fontFamily = Manrope,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (!isLandscape) {
                        Spacer(Modifier.height(5.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AccessTime,
                                    contentDescription = null,
                                    tint = colors.text2,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = currentTimeStr,
                                    color = colors.text,
                                    fontFamily = Manrope,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            if (batteryLevel != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.BatteryStd,
                                        contentDescription = null,
                                        tint = if (batteryLevel <= 20) colors.red else colors.green,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "${batteryLevel}%",
                                        color = colors.text,
                                        fontFamily = Manrope,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.HourglassTop,
                                    contentDescription = null,
                                    tint = colors.text2,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.pause_session_duration_format, formattedSession),
                                    color = colors.text2,
                                    fontFamily = Manrope,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Portrait Quick Save Slot Strip
            if (!isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalEdge, vertical = 3.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                        .clickable { subDialog = PauseSubDialog.SLOTS }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = colors.green,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.quick_slot_carousel_title),
                            color = colors.text,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(Modifier.width(6.dp))

                    Text(
                        text = stringResource(R.string.pause_quick_slot_fmt, quickSlot),
                        color = colors.green,
                        fontFamily = Manrope,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            val compactHeight = displayedTiles.size > 12

            // Uniform Compact Customizable Tile Grid (Zero Section Headers)
            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(horizontal = horizontalEdge, vertical = 4.dp),
            ) {
                items(displayedTiles, key = { it.def.key }) { tile ->
                    PauseOptionTile(
                        label = tile.labelOverride ?: stringResource(tile.def.labelRes),
                        icon = tile.def.icon,
                        badge = tile.badge,
                        isLandscape = isLandscape,
                        compactHeight = compactHeight,
                        destructive = tile.destructive,
                        enabled = tile.enabled,
                        focusRequester = if (tile == displayedTiles.firstOrNull()) resumeFocusRequester else null,
                        onClick = tile.onClick,
                    )
                }
            }

            // Quick Touch Input Controls (1:1 STORM DS parity)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalEdge, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val touchActive = coreCfg.showTouchControls
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (!touchActive) colors.red.copy(alpha = 0.16f) else colors.surface2)
                        .border(
                            1.dp,
                            if (!touchActive) colors.red else colors.line,
                            RoundedCornerShape(10.dp),
                        )
                        .bouncingClickable {
                            SpectrumPrefs.updateCoreConfig { it.copy(showTouchControls = !it.showTouchControls) }
                        }
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (touchActive) Icons.Filled.TouchApp else Icons.Filled.Block,
                        contentDescription = null,
                        tint = if (!touchActive) colors.red else colors.green,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.pause_quick_touch_controls),
                        color = if (!touchActive) colors.red else colors.text,
                        fontFamily = Manrope,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val autoHide = coreCfg.hideTouchOnGamepad
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (autoHide) colors.green.copy(alpha = 0.16f) else colors.surface2)
                        .border(
                            1.dp,
                            if (autoHide) colors.green else colors.line,
                            RoundedCornerShape(10.dp),
                        )
                        .bouncingClickable {
                            SpectrumPrefs.updateCoreConfig { it.copy(hideTouchOnGamepad = !it.hideTouchOnGamepad) }
                        }
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Gamepad,
                        contentDescription = null,
                        tint = if (autoHide) colors.green else colors.text2,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.pause_quick_auto_hide_gamepad),
                        color = if (autoHide) colors.green else colors.text,
                        fontFamily = Manrope,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (autoHide) {
                    val keepHk = coreCfg.keepHotkeysOnGamepad
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (keepHk) colors.green.copy(alpha = 0.16f) else colors.surface2)
                            .border(
                                1.dp,
                                if (keepHk) colors.green else colors.line,
                                RoundedCornerShape(10.dp),
                            )
                            .bouncingClickable {
                                SpectrumPrefs.updateCoreConfig { it.copy(keepHotkeysOnGamepad = !it.keepHotkeysOnGamepad) }
                            }
                            .padding(horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = if (keepHk) colors.green else colors.text2,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(R.string.pause_quick_keep_hotkeys),
                            color = if (keepHk) colors.green else colors.text,
                            fontFamily = Manrope,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Bottom Controls Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalEdge, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isLandscape) {
                    UnifiedBackButton(
                        onClick = onResume,
                        size = 38.dp,
                        iconSize = 18.dp,
                    )
                    Row(
                        modifier = Modifier
                            .height(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                            .clickable { subDialog = PauseSubDialog.SLOTS }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = colors.green,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.pause_quick_slot_fmt, quickSlot),
                            color = colors.green,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Extended Pause Menu Toggle Pill
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isLandscape) 38.dp else 40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                        .clickable {
                            val next = !extendedMode
                            extendedMode = next
                            SpectrumPrefs.updateCoreConfig { it.copy(extendedPauseMenu = next) }
                        }
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f, fill = false),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DashboardCustomize,
                            contentDescription = null,
                            tint = if (extendedMode) colors.green else colors.text2,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.pause_extended_menu),
                            color = colors.text,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    StormDsSwitch(
                        checked = extendedMode,
                        onCheckedChange = { next ->
                            extendedMode = next
                            SpectrumPrefs.updateCoreConfig { it.copy(extendedPauseMenu = next) }
                        },
                    )
                }

                // Customize Pill
                Box(
                    modifier = Modifier
                        .height(if (isLandscape) 38.dp else 40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                        .bouncingClickable { showCustomizer = true }
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = colors.green,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = stringResource(R.string.pause_customize),
                            color = colors.text,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (!isLandscape) {
                Spacer(Modifier.height(4.dp))
                UnifiedBackButton(
                    onClick = onResume,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }

        if (showCustomizer) {
            PauseMenuCustomizerDialog(
                availableOptions = allTileEntries.map { it.def },
                store = store,
                isExtendedEnabled = extendedMode,
                onDismiss = { showCustomizer = false },
                onApplied = { customizationVersion++ },
            )
        }

        val currentConfirm = confirmingTarget
        if (currentConfirm != null) {
            PauseConfirmationModal(
                target = currentConfirm,
                onCancel = { confirmingTarget = null },
                onSoftReset = {
                    confirmingTarget = null
                    onReset(false)
                    onResume()
                },
                onHardReset = {
                    confirmingTarget = null
                    onReset(true)
                    onResume()
                },
                onConfirmExit = {
                    confirmingTarget = null
                    onExitGame()
                },
            )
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
    }
}

@Composable
private fun PauseOptionTile(
    label: String,
    icon: ImageVector,
    badge: String? = null,
    isLandscape: Boolean = false,
    compactHeight: Boolean = false,
    destructive: Boolean = false,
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
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(if (compactHeight) 20.dp else 22.dp),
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
private fun PauseConfirmationModal(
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
private fun ConfirmButton(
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
                                overflow = TextOverflow.Ellipsis,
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
                                overflow = TextOverflow.Ellipsis,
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
        Triple(NativeCore.FILTER_RGB_SUBPIXEL, R.string.filter_rgb_subpixel, R.string.filter_rgb_subpixel_desc),
        Triple(NativeCore.FILTER_LCD_GRID, R.string.filter_lcd_grid, R.string.filter_lcd_grid_desc),
        Triple(NativeCore.FILTER_SHARP_BILINEAR, R.string.filter_sharp_bilinear, R.string.filter_sharp_bilinear_desc),
        Triple(NativeCore.FILTER_CRT_SCANLINES, R.string.filter_crt_scanlines, R.string.filter_crt_scanlines_desc),
        Triple(NativeCore.FILTER_XBRZ_LITE, R.string.filter_xbrz_lite, R.string.filter_xbrz_lite_desc),
        Triple(NativeCore.FILTER_NEAREST, R.string.filter_nearest, R.string.filter_nearest_desc),
        Triple(NativeCore.FILTER_BILINEAR, R.string.filter_bilinear, R.string.filter_bilinear_desc),
        Triple(NativeCore.FILTER_FSR1, R.string.filter_fsr1, R.string.filter_fsr1_desc),
        Triple(NativeCore.FILTER_FSR3, R.string.filter_fsr3, R.string.filter_fsr3_desc),
    )
    val fsrQualities = listOf(
        0 to R.string.vid_fsr_q_native,
        1 to R.string.vid_fsr_q_super,
        2 to R.string.vid_fsr_q_quality,
        3 to R.string.vid_fsr_q_balanced,
        4 to R.string.vid_fsr_q_performance,
        5 to R.string.vid_fsr_q_ultra_perf,
    )
    val depth3dModes = listOf(
        0 to R.string.vid_depth3d_mode_off,
        1 to R.string.vid_depth3d_mode_sbs,
        2 to R.string.vid_depth3d_mode_anaglyph,
    )
    var showFsrQualityChoice by remember { mutableStateOf(false) }
    var showDepth3dModeChoice by remember { mutableStateOf(false) }
    var showShaderGallery by remember { mutableStateOf(false) }
    val shaderPresets = remember(overlayProf.retroArchShaderPath, showShaderGallery) {
        ShaderRepository.listPresets(context)
    }
    val activeShaderSummary = remember(shaderPresets, overlayProf.retroArchShaderPath) {
        shaderPresets.firstOrNull { it.path == overlayProf.retroArchShaderPath }?.localizedName(context)
            ?: overlayProf.retroArchShaderPath.takeIf { it.isNotBlank() }?.substringAfterLast('/')
            ?: context.getString(R.string.off_label)
    }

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

            filterModes.forEach { (id, titleRes, descRes) ->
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
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(titleRes),
                            color = if (sel) colors.green else colors.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(descRes),
                            color = colors.text3,
                            fontSize = 10.5.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            StormDsPreferenceCard(
                title = stringResource(R.string.vid_shaders),
                summary = activeShaderSummary,
                icon = Icons.Filled.AutoAwesome,
                horizontalPadding = 0.dp,
                onClick = { showShaderGallery = true },
            )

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
                fsrQualities.getOrElse(cfg.fsrQualityMode.coerceIn(0, 5)) { fsrQualities.first() }.second,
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

            StormDsSwitchPreferenceCard(
                title = stringResource(R.string.opt_show_console_skin),
                summary = stringResource(R.string.opt_show_console_skin_desc),
                checked = cfg.showConsoleSkin,
                onCheckedChange = { c ->
                    SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = c) }
                    onConfigApplied()
                },
                horizontalPadding = 0.dp,
            )

            StormDsPreferenceCategory(title = stringResource(R.string.vid_sinclair_display))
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
                    0 to R.string.border_none,
                    1 to R.string.border_normal,
                    2 to R.string.border_full,
                ).forEach { (bMode, labelRes) ->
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
                        Text(stringResource(labelRes), color = if (sel) colors.green else colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    if (showShaderGallery) {
        StormShaderGalleryDialog(
            activeShaderPath = overlayProf.retroArchShaderPath,
            initialPresets = shaderPresets,
            onApply = { chosen ->
                SpectrumPrefs.updateOverlayProfile(system) { it.copy(retroArchShaderPath = chosen.path) }
                runCatching { NativeCore.setLibrashaderPreset(chosen.path) }
                onConfigApplied()
                showShaderGallery = false
            },
            onDismiss = { showShaderGallery = false },
        )
    }

    if (showFsrQualityChoice) {
        StormSettingsChoiceDialog(
            title = stringResource(R.string.vid_fsr_quality),
            icon = Icons.Filled.Tune,
            options = fsrQualities.map { StormChoiceOption(stringResource(it.second)) },
            selectedIndex = cfg.fsrQualityMode.coerceIn(0, 5),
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
                summary = stringResource(R.string.ram_poke_generator),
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
        subtitle = "STORM CORE • ${activeSystem.label} • ${activeSystem.findSubmodel(activeSubmodel).label}",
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
            // Live STORM COMPILER Telemetry Readout
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface2)
                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                    .padding(12.dp),
            ) {
                val cleanModeLabel = compilerStats.modeLabel().replace("STORM-Compiler", "STORM COMPILER")
                Text(
                    text = "STORM CORE | $cleanModeLabel | ${stringResource(R.string.jit_active_short)}=${if (compilerStats.nativeJitActive) stringResource(R.string.enabled) else stringResource(R.string.disabled)} | ${stringResource(R.string.jit_blocks_short)}=${compilerStats.compiledBlocks} | ${stringResource(R.string.jit_hits_short)}=${compilerStats.cacheHits} | ${"%.2f".format(Locale.US, compilerStats.estimatedMhz)} MHz",
                    color = colors.green,
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                )
            }

            StormDsPreferenceCategory(title = stringResource(R.string.sys_storm_compiler_mode))
            val pauseCompilerOptions = listOf(
                Triple(NativeCore.JIT_AUTO, R.string.compiler_profile_auto, R.string.compiler_profile_auto_desc),
                Triple(NativeCore.JIT_COMPATIBILITY, R.string.compiler_profile_compatibility, R.string.compiler_profile_compatibility_desc),
                Triple(NativeCore.JIT_BALANCED, R.string.compiler_profile_balanced, R.string.compiler_profile_balanced_desc),
                Triple(NativeCore.JIT_PERFORMANCE, R.string.compiler_profile_performance, R.string.compiler_profile_performance_desc),
                Triple(NativeCore.JIT_ULTRA, R.string.compiler_profile_ultra, R.string.compiler_profile_ultra_desc),
            )
            pauseCompilerOptions.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (mode, titleRes, _) ->
                        val sel = cfg.jitMode == mode
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) colors.green else colors.surface2)
                                .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                                .clickable { onSetCompilerMode(mode) }
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                        ) {
                            Text(
                                text = stringResource(titleRes),
                                color = if (sel) colors.onAccent else colors.text2,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            val activeDescRes = pauseCompilerOptions.firstOrNull { it.first == cfg.jitMode }?.third ?: R.string.compiler_profile_auto_desc
            Text(
                text = stringResource(activeDescRes),
                color = colors.text2,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 2.dp),
            )

            StormDsPreferenceCategory(title = stringResource(R.string.opt_cpu_turbo))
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

            StormDsPreferenceCategory(title = stringResource(R.string.opt_system_model))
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
