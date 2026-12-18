package com.stormspectrum.emulator.ui.emulator

import android.content.Context
import android.content.SharedPreferences
import android.os.BatteryManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.BoxArtRepository
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CheatItem
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.UnifiedBackButton
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.ra.GameAchievementsDialog
import com.stormspectrum.emulator.ui.ra.RaMeasuredProgress
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import ru.stormgames.spectrum.CompilerStats
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

internal enum class PauseSubDialog {
    NONE,
    SLOTS,
    VIDEO,
    AUDIO,
    CHEATS,
    ACHIEVEMENTS,
    RAM_FINDER,
}

internal enum class PauseConfirmTarget {
    RESET,
    EXIT,
}

internal data class PauseTileEntry(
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
    onOpenMultiplayer: () -> Unit = {},
    onToggleSwapPlayers: () -> Unit = {},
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
    var quickSlot by SpectrumPrefs.activeQuickSlotState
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
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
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
            if (h > 0L) "${h}${context.getString(R.string.unit_hours_short)} ${m}${context.getString(R.string.unit_minutes_short)}"
            else "${m}${context.getString(R.string.unit_minutes_short)}"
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
        buildPauseTileEntries(
            context = context,
            system = system,
            fastForward = fastForward,
            keyboardVisible = keyboardVisible,
            raHardcore = raHardcore,
            quickSlot = quickSlot,
            onSaveSlot = onSaveSlot,
            onLoadSlot = onLoadSlot,
            onResume = onResume,
            onOpenTapeDeck = onOpenTapeDeck,
            onToggleKeyboard = onToggleKeyboard,
            onOpenConsoleSkins = onOpenConsoleSkins,
            onOpenOverlayManager = onOpenOverlayManager,
            onOpenMagicStudio = onOpenMagicStudio,
            onToggleFastForward = onToggleFastForward,
            onRewindStep = onRewindStep,
            onOpenSettings = onOpenSettings,
            onCaptureScreenshot = onCaptureScreenshot,
            onOpenLayoutEditor = onOpenLayoutEditor,
            onOpenSubDialog = { subDialog = it },
            onOpenConfirm = { confirmingTarget = it },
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
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = panelMaxWidth)
                .fillMaxWidth()
                .let { if (isLandscape) it.fillMaxHeight() else it }
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .navigationBarsPadding()
                .padding(top = if (isLandscape) 4.dp else 0.dp, bottom = if (isLandscape) 4.dp else 6.dp)
                .focusProperties { canFocus = false }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { /* consume clicks inside panel */ },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val horizontalEdge = if (isLandscape) 16.dp else 12.dp

            PauseTopInfoCard(
                rom = rom,
                useCleanTitle = coreCfg.romDisplayNameMode == 1,
                system = system,
                boxArtFile = boxArtFile,
                isLandscape = isLandscape,
                horizontalEdge = horizontalEdge,
                currentTimeStr = currentTimeStr,
                batteryLevel = batteryLevelState,
                formattedSession = formattedSession,
                totalPlayLabel = totalPlayLabel,
                raSession = raSession,
                raHardcore = raHardcore,
                onResume = onResume,
            )

            if (!isLandscape) {
                PausePortraitQuickSlotStrip(
                    quickSlot = quickSlot,
                    horizontalEdge = horizontalEdge,
                    onOpenSlots = { subDialog = PauseSubDialog.SLOTS },
                )
            }

            val compactHeight = displayedTiles.size > 12

            LazyVerticalGrid(
                columns = GridCells.Fixed(gridColumns),
                horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 7.dp),
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = isLandscape)
                    .padding(horizontal = horizontalEdge, vertical = if (isLandscape) 2.dp else 4.dp),
            ) {
                items(displayedTiles, key = { it.def.key }) { tile ->
                    PauseOptionTile(
                        tileKey = tile.def.key,
                        label = tile.labelOverride ?: stringResource(tile.def.labelRes),
                        icon = tile.def.icon,
                        badge = tile.badge,
                        isLandscape = isLandscape,
                        compactHeight = compactHeight,
                        destructive = tile.destructive,
                        lockedInHardcore = raHardcore && tile.def.key in setOf("load_state", "rewind", "cheats", "ram_finder"),
                        enabled = tile.enabled,
                        focusRequester = if (tile == displayedTiles.firstOrNull()) resumeFocusRequester else null,
                        onClick = tile.onClick,
                    )
                }
            }

            PauseQuickTouchControlsRow(
                coreCfg = coreCfg,
                horizontalEdge = horizontalEdge,
                onOpenMultiplayer = onOpenMultiplayer,
                onToggleSwapPlayers = onToggleSwapPlayers,
            )

            PauseBottomControlsRow(
                isLandscape = isLandscape,
                horizontalEdge = horizontalEdge,
                quickSlot = quickSlot,
                extendedMode = extendedMode,
                onOpenSlots = { subDialog = PauseSubDialog.SLOTS },
                onToggleExtended = { next ->
                    extendedMode = next
                    SpectrumPrefs.updateCoreConfig { it.copy(extendedPauseMenu = next) }
                },
                onOpenCustomizer = { showCustomizer = true },
            )

            Spacer(Modifier.height(4.dp))
            UnifiedBackButton(
                onClick = onResume,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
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

    PauseSubDialogHost(
        subDialog = subDialog,
        rom = rom,
        romKey = romKey,
        useCleanTitle = coreCfg.romDisplayNameMode == 1,
        system = system,
        submodel = submodel,
        isVulkanActive = isVulkanActive,
        quickSlot = quickSlot,
        cheats = cheats,
        compilerStats = compilerStats,
        raSession = raSession,
        raHardcore = raHardcore,
        raPrimedIds = raPrimedIds,
        raMeasuredMap = raMeasuredMap,
        onQuickSlotSelected = {
            quickSlot = it
            SpectrumPrefs.setActiveQuickSlot(it)
        },
        onSaveSlot = onSaveSlot,
        onLoadSlot = onLoadSlot,
        onResume = onResume,
        onApplyConfig = onApplyConfig,
        onCheatsUpdated = { next ->
            cheats = next
            SpectrumPrefs.saveCheatsForRom(romKey, next)
            onCheatsUpdated(next)
        },
        onSelectSystemAndModel = onSelectSystemAndModel,
        onSetCompilerMode = onSetCompilerMode,
        onToggleHardcoreMode = onToggleHardcoreMode,
        onOpenRaLogin = onOpenRaLogin,
        onRamResetSearch = onRamResetSearch,
        onRamFilterSearch = onRamFilterSearch,
        onRamFetchResults = onRamFetchResults,
        onChangeSubDialog = { subDialog = it },
    )
}

@Composable
private fun PauseSubDialogHost(
    subDialog: PauseSubDialog,
    rom: RomEntry,
    romKey: String,
    useCleanTitle: Boolean,
    system: SpectrumSystem,
    submodel: Int,
    isVulkanActive: Boolean,
    quickSlot: Int,
    cheats: List<CheatItem>,
    compilerStats: CompilerStats,
    raSession: RaGameSession?,
    raHardcore: Boolean,
    raPrimedIds: Set<Int>,
    raMeasuredMap: Map<Int, RaMeasuredProgress>,
    onQuickSlotSelected: (Int) -> Unit,
    onSaveSlot: (Int) -> Unit,
    onLoadSlot: (Int) -> Unit,
    onResume: () -> Unit,
    onApplyConfig: () -> Unit,
    onCheatsUpdated: (List<CheatItem>) -> Unit,
    onSelectSystemAndModel: (SpectrumSystem, Int) -> Unit,
    onSetCompilerMode: (Int) -> Unit,
    onToggleHardcoreMode: ((Boolean) -> Unit)?,
    onOpenRaLogin: () -> Unit,
    onRamResetSearch: (region: Int, valueSize: Int) -> Int,
    onRamFilterSearch: (cmpOp: Int, targetVal: Int) -> Int,
    onRamFetchResults: () -> List<RamSearchHit>,
    onChangeSubDialog: (PauseSubDialog) -> Unit,
) {
    val context = LocalContext.current
    when (subDialog) {
        PauseSubDialog.NONE -> Unit

        PauseSubDialog.SLOTS -> SaveSlotsDialog(
            rom = rom,
            activeSlot = quickSlot,
            raHardcoreActive = raHardcore,
            onSelectActive = onQuickSlotSelected,
            onSaveSlot = onSaveSlot,
            onLoadSlot = {
                onLoadSlot(it)
                onChangeSubDialog(PauseSubDialog.NONE)
                onResume()
            },
            onHardcoreBlocked = { msg -> Toast.makeText(context, msg, Toast.LENGTH_SHORT).show() },
            onDismiss = { onChangeSubDialog(PauseSubDialog.NONE) },
        )

        PauseSubDialog.VIDEO -> VideoSettingsDialog(
            system = system,
            isVulkanActive = isVulkanActive,
            onConfigApplied = onApplyConfig,
            onDismiss = { onChangeSubDialog(PauseSubDialog.NONE) },
        )

        PauseSubDialog.AUDIO -> AudioMixerDialog(
            onConfigApplied = onApplyConfig,
            onDismiss = { onChangeSubDialog(PauseSubDialog.NONE) },
        )

        PauseSubDialog.CHEATS -> CheatsDialog(
            cheats = cheats,
            raHardcoreActive = raHardcore,
            onOpenRamFinder = {
                if (raHardcore) {
                    Toast.makeText(context, context.getString(R.string.ra_hardcore_blocked_ram_finder), Toast.LENGTH_SHORT).show()
                } else {
                    onChangeSubDialog(PauseSubDialog.RAM_FINDER)
                }
            },
            onUpdateCheats = onCheatsUpdated,
            onDismiss = { onChangeSubDialog(PauseSubDialog.NONE) },
        )

        PauseSubDialog.ACHIEVEMENTS -> GameAchievementsDialog(
            gameTitleFallback = rom.formattedTitle(useCleanTitle),
            session = raSession,
            raHardcoreActive = raHardcore,
            primedIds = raPrimedIds,
            measuredMap = raMeasuredMap,
            onToggleHardcoreMode = onToggleHardcoreMode,
            onOpenLogin = {
                onChangeSubDialog(PauseSubDialog.NONE)
                onOpenRaLogin()
            },
            onDismiss = { onChangeSubDialog(PauseSubDialog.NONE) },
        )

        PauseSubDialog.RAM_FINDER -> RamCheatFinderDialog(
            system = system,
            onResetSearch = onRamResetSearch,
            onFilterSearch = onRamFilterSearch,
            onFetchResults = onRamFetchResults,
            onAddAsCheat = { name, code ->
                onCheatsUpdated(cheats + CheatItem(UUID.randomUUID().toString(), name, code, true))
            },
            onDismiss = { onChangeSubDialog(PauseSubDialog.NONE) },
        )
    }
}
