package com.stormspectrum.emulator.ui.emulator

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.BatteryManager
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Switch
import androidx.compose.material.SwitchDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CheatItem
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormModalDialog
import com.stormspectrum.emulator.ui.common.WatermelonSwitch
import com.stormspectrum.emulator.ui.common.stormBottomSystemBarPadding
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.ra.GameAchievementsDialog
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ru.stormgames.spectrum.CompilerStats
import ru.stormgames.spectrum.NativeCore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private enum class PauseSubSheet {
    MAIN,
    SAVES,
    CHEATS,
    OPTIONS,
}

@Composable
fun PauseMenuOverlay(
    rom: RomEntry,
    system: SpectrumSystem,
    submodel: Int,
    fastForward: Boolean,
    keyboardVisible: Boolean,
    compilerStats: CompilerStats,
    raSession: RaGameSession?,
    raHardcore: Boolean,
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
    var subSheet by remember { mutableStateOf(PauseSubSheet.MAIN) }
    var showAchievementsDialog by remember { mutableStateOf(false) }
    var showRamFinder by remember { mutableStateOf(false) }
    var quickSlot by remember { mutableIntStateOf(SpectrumPrefs.getActiveQuickSlot()) }

    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val batteryPct = remember {
        runCatching {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100
        }.getOrDefault(100)
    }

    val romKey = remember(rom) { RomRepository.getRomStorageKey(rom) }
    var cheats by remember(romKey) { mutableStateOf(SpectrumPrefs.getCheatsForRom(romKey)) }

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
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .heightIn(max = 720.dp)
                .border(1.dp, colors.line, RoundedCornerShape(22.dp)),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = rom.formattedTitle(false),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${system.findSubmodel(submodel).label} - ${compilerStats.modeLabel()} (~${"%.1f".format(compilerStats.estimatedMhz)} MHz)",
                            color = colors.green,
                            fontFamily = WatermelonMono,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(timeStr, color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp)
                        Icon(Icons.Filled.BatteryStd, contentDescription = null, tint = colors.text2, modifier = Modifier.size(14.dp))
                        Text("$batteryPct%", color = colors.text2, fontFamily = WatermelonMono, fontSize = 11.sp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                                .clickable(onClick = onResume),
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.close), tint = colors.text2, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Subsheet switcher strip
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    PauseTabChip(stringResource(R.string.pause_tab_main), subSheet == PauseSubSheet.MAIN, Modifier.weight(1f)) { subSheet = PauseSubSheet.MAIN }
                    PauseTabChip(stringResource(R.string.pause_tab_saves), subSheet == PauseSubSheet.SAVES, Modifier.weight(1f)) { subSheet = PauseSubSheet.SAVES }
                    PauseTabChip(stringResource(R.string.pause_tab_cheats), subSheet == PauseSubSheet.CHEATS, Modifier.weight(1f)) { subSheet = PauseSubSheet.CHEATS }
                    PauseTabChip(stringResource(R.string.pause_tab_options), subSheet == PauseSubSheet.OPTIONS, Modifier.weight(1f)) { subSheet = PauseSubSheet.OPTIONS }
                }

                Spacer(Modifier.height(12.dp))

                when (subSheet) {
                    PauseSubSheet.MAIN -> {
                        val tiles = listOf(
                            Triple(stringResource(R.string.pause_resume), Icons.Filled.PlayArrow, onResume),
                            Triple(
                                if (fastForward) stringResource(R.string.pause_ff_on) else stringResource(R.string.pause_ff_off),
                                Icons.Filled.FastForward,
                                onToggleFastForward,
                            ),
                            Triple(stringResource(R.string.pause_keyboard), Icons.Filled.Keyboard) {
                                onToggleKeyboard()
                                onResume()
                            },
                            Triple(stringResource(R.string.pause_tape_deck), Icons.Filled.Album, onOpenTapeDeck),
                            Triple(stringResource(R.string.pause_quick_save, quickSlot), Icons.Filled.Download) {
                                onSaveSlot(quickSlot)
                                onResume()
                            },
                            Triple(stringResource(R.string.pause_quick_load, quickSlot), Icons.Filled.Upload) {
                                onLoadSlot(quickSlot)
                                onResume()
                            },
                            Triple(stringResource(R.string.pause_rewind), Icons.Filled.History) {
                                onRewindStep()
                                onResume()
                            },
                            Triple(stringResource(R.string.pause_screenshot), Icons.Filled.CameraAlt) {
                                onCaptureScreenshot()
                            },
                            Triple(stringResource(R.string.pause_skins), Icons.Filled.Devices, onOpenConsoleSkins),
                            Triple(stringResource(R.string.pause_overlay_shaders), Icons.Filled.Layers, onOpenOverlayManager),
                            Triple(stringResource(R.string.pause_layout_editor), Icons.Filled.DashboardCustomize, onOpenLayoutEditor),
                            Triple(stringResource(R.string.pause_achievements), Icons.Filled.EmojiEvents) { showAchievementsDialog = true },
                            Triple(stringResource(R.string.pause_reset_soft), Icons.Filled.RestartAlt) {
                                onReset(false)
                                onResume()
                            },
                            Triple(stringResource(R.string.pause_settings), Icons.Filled.Settings, onOpenSettings),
                            Triple(stringResource(R.string.pause_exit), Icons.AutoMirrored.Filled.Logout, onExitGame),
                        )

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(max = 520.dp),
                        ) {
                            items(tiles) { (label, icon, action) ->
                                val highlighted = (label == stringResource(R.string.pause_resume)) ||
                                    (fastForward && label == stringResource(R.string.pause_ff_on)) ||
                                    (keyboardVisible && label == stringResource(R.string.pause_keyboard))
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (highlighted) colors.greenDim else colors.surface2)
                                        .border(1.dp, if (highlighted) colors.green else colors.line, RoundedCornerShape(12.dp))
                                        .clickable(onClick = action)
                                        .padding(horizontal = 8.dp, vertical = 12.dp),
                                ) {
                                    Icon(icon, contentDescription = null, tint = if (highlighted) colors.green else colors.text, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = label,
                                        color = colors.text,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    PauseSubSheet.SAVES -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 500.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            (1..10).forEach { slot ->
                                val stateFile = remember(rom, slot) { RomRepository.getStateFile(context, rom, slot) }
                                val thumbFile = remember(rom, slot) { RomRepository.getStateThumbFile(context, rom, slot) }
                                val exists = stateFile.isFile && stateFile.length() > 0L
                                val thumb by produceState<ImageBitmap?>(null, thumbFile) {
                                    value = withContext(Dispatchers.IO) {
                                        if (thumbFile.isFile) BitmapFactory.decodeFile(thumbFile.absolutePath)?.asImageBitmap() else null
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (quickSlot == slot) colors.greenDim else colors.surface2)
                                        .border(1.dp, if (quickSlot == slot) colors.green else colors.line, RoundedCornerShape(12.dp))
                                        .clickable {
                                            quickSlot = slot
                                            SpectrumPrefs.setActiveQuickSlot(slot)
                                        }
                                        .padding(10.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(width = 64.dp, height = 44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black),
                                    ) {
                                        if (thumb != null) {
                                            Image(bitmap = thumb!!, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Text("#$slot", color = colors.text2, fontFamily = WatermelonMono, fontSize = 12.sp)
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stringResource(R.string.save_slot_label, slot), color = colors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            text = if (exists) {
                                                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(stateFile.lastModified()))
                                            } else {
                                                stringResource(R.string.save_slot_empty)
                                            },
                                            color = colors.text2,
                                            fontFamily = WatermelonMono,
                                            fontSize = 10.sp,
                                        )
                                    }
                                    SmallActionPill(stringResource(R.string.btn_save), accent = true) {
                                        quickSlot = slot
                                        SpectrumPrefs.setActiveQuickSlot(slot)
                                        onSaveSlot(slot)
                                        onResume()
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    SmallActionPill(stringResource(R.string.btn_load), accent = false, enabled = exists && !raHardcore) {
                                        quickSlot = slot
                                        SpectrumPrefs.setActiveQuickSlot(slot)
                                        onLoadSlot(slot)
                                        onResume()
                                    }
                                }
                            }
                        }
                    }

                    PauseSubSheet.CHEATS -> {
                        var newName by remember { mutableStateOf("") }
                        var newCode by remember { mutableStateOf("") }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 500.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            if (raHardcore) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.amber.copy(alpha = 0.14f))
                                        .border(1.dp, colors.amber.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .padding(10.dp),
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.amber, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.ra_hardcore_cheats_blocked), color = colors.amber, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                SmallActionPill(stringResource(R.string.ram_cheat_finder_title), accent = true, enabled = !raHardcore, modifier = Modifier.weight(1f)) {
                                    showRamFinder = true
                                }
                            }

                            OutlinedTextField(
                                value = newName,
                                onValueChange = { newName = it },
                                label = { Text(stringResource(R.string.cheat_name_hint), fontSize = 11.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = TextFieldDefaults.outlinedTextFieldColors(textColor = colors.text, focusedBorderColor = colors.green, unfocusedBorderColor = colors.line),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = newCode,
                                    onValueChange = { newCode = it },
                                    label = { Text("POKE 40000, 255", fontSize = 11.sp) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    colors = TextFieldDefaults.outlinedTextFieldColors(textColor = colors.text, focusedBorderColor = colors.green, unfocusedBorderColor = colors.line),
                                )
                                SmallActionPill(stringResource(R.string.add), accent = true, enabled = !raHardcore && newCode.isNotBlank()) {
                                    val item = CheatItem(
                                        id = UUID.randomUUID().toString(),
                                        name = newName.trim().ifBlank { newCode.trim() },
                                        code = newCode.trim(),
                                        enabled = true,
                                    )
                                    val next = cheats + item
                                    cheats = next
                                    SpectrumPrefs.saveCheatsForRom(romKey, next)
                                    onCheatsUpdated(next)
                                    newName = ""
                                    newCode = ""
                                }
                            }

                            cheats.forEach { cheat ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    WatermelonSwitch(
                                        checked = cheat.enabled && !raHardcore,
                                        enabled = !raHardcore,
                                        onCheckedChange = { en ->
                                            val next = cheats.map { if (it.id == cheat.id) it.copy(enabled = en) else it }
                                            cheats = next
                                            SpectrumPrefs.saveCheatsForRom(romKey, next)
                                            onCheatsUpdated(next)
                                        },
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cheat.name, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Text(cheat.code, color = colors.text2, fontFamily = WatermelonMono, fontSize = 10.sp)
                                    }
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = null,
                                        tint = colors.red,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable {
                                                val next = cheats.filterNot { it.id == cheat.id }
                                                cheats = next
                                                SpectrumPrefs.saveCheatsForRom(romKey, next)
                                                onCheatsUpdated(next)
                                            },
                                    )
                                }
                            }
                        }
                    }

                    PauseSubSheet.OPTIONS -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 520.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            // Live STORM-Compiler Mode 0..3 + Telemetry
                            OptionHeader(stringResource(R.string.opt_compiler_mode))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf(
                                    NativeCore.JIT_INTERPRETER to R.string.jit_interpreter,
                                    NativeCore.JIT_CACHED_BLOCK to R.string.jit_bytecode,
                                    NativeCore.JIT_THREADED_SUPER to R.string.jit_storm_turbo,
                                    NativeCore.JIT_STORM_COMPILER to R.string.jit_storm_compiler,
                                ).forEach { (modeId, labelRes) ->
                                    OptionChip(stringResource(labelRes), coreCfg.jitMode == modeId) {
                                        onSetCompilerMode(modeId)
                                    }
                                }
                            }
                            Text(
                                text = "JIT Blocks: ${compilerStats.nativeJitBlocks}/${compilerStats.compiledBlocks} | Hits: ${compilerStats.cacheHits} | SMC: ${compilerStats.smcInvalidations}",
                                color = colors.green,
                                fontFamily = WatermelonMono,
                                fontSize = 10.sp,
                            )

                            // System & Submodel selector
                            OptionHeader(stringResource(R.string.opt_system_model))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                SpectrumSystem.entries.forEach { sys ->
                                    OptionChip(sys.label, system == sys) {
                                        onSelectSystemAndModel(sys, sys.defaultSubmodel)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                system.submodels.forEach { sm ->
                                    OptionChip(sm.label, submodel == sm.id) {
                                        onSelectSystemAndModel(system, sm.id)
                                    }
                                }
                            }

                            // CPU Turbo MHz
                            OptionHeader(stringResource(R.string.opt_cpu_turbo))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf(0, 7, 14, 28, 56).forEach { mhz ->
                                    OptionChip(if (mhz == 0) stringResource(R.string.cpu_turbo_native) else "$mhz MHz", coreCfg.cpuTurboMhz == mhz) {
                                        SpectrumPrefs.updateCoreConfig { it.copy(cpuTurboMhz = mhz) }
                                        onApplyConfig()
                                    }
                                }
                            }

                            // Joystick Type
                            OptionHeader(stringResource(R.string.opt_joystick_type))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf(
                                    NativeCore.JOY_TYPE_KEMPSTON to "Kempston",
                                    NativeCore.JOY_TYPE_SINCLAIR_1 to "Sinclair I",
                                    NativeCore.JOY_TYPE_SINCLAIR_2 to "Sinclair II",
                                    NativeCore.JOY_TYPE_CURSOR to "Cursor",
                                    NativeCore.JOY_TYPE_FULLER to "Fuller",
                                    NativeCore.JOY_TYPE_MD_3BTN to "Gamepad 3-Btn",
                                ).forEach { (jId, label) ->
                                    OptionChip(label, coreCfg.joystickType == jId) {
                                        SpectrumPrefs.updateCoreConfig { it.copy(joystickType = jId) }
                                        onApplyConfig()
                                    }
                                }
                            }

                            // Border Mode
                            OptionHeader(stringResource(R.string.opt_border_mode))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    0 to R.string.border_none,
                                    1 to R.string.border_normal,
                                    2 to R.string.border_full,
                                ).forEach { (bMode, labelRes) ->
                                    OptionChip(stringResource(labelRes), coreCfg.borderMode == bMode, Modifier.weight(1f)) {
                                        SpectrumPrefs.updateCoreConfig { it.copy(borderMode = bMode) }
                                        onApplyConfig()
                                    }
                                }
                            }

                            // AY Stereo Mode
                            OptionHeader(stringResource(R.string.opt_ay_stereo))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    NativeCore.AY_STEREO_ABC to "ABC",
                                    NativeCore.AY_STEREO_ACB to "ACB",
                                    NativeCore.AY_STEREO_MONO to stringResource(R.string.ay_stereo_mono),
                                ).forEach { (sMode, label) ->
                                    OptionChip(label, coreCfg.ayStereoMode == sMode, Modifier.weight(1f)) {
                                        SpectrumPrefs.updateCoreConfig { it.copy(ayStereoMode = sMode) }
                                        onApplyConfig()
                                    }
                                }
                            }

                            // Palette Preset
                            OptionHeader(stringResource(R.string.opt_palette_mode))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                listOf(
                                    NativeCore.PALETTE_RGB_ACCURATE to "RGB",
                                    NativeCore.PALETTE_PAL_COMPOSITE to "PAL",
                                    NativeCore.PALETTE_ULAPLUS to "ULA+",
                                    NativeCore.PALETTE_MONO_WHITE to "Mono",
                                    NativeCore.PALETTE_MONO_GREEN to "P1 Green",
                                    NativeCore.PALETTE_MONO_AMBER to "Amber",
                                ).forEach { (pId, label) ->
                                    OptionChip(label, coreCfg.paletteMode == pId) {
                                        SpectrumPrefs.updateCoreConfig { it.copy(paletteMode = pId) }
                                        onApplyConfig()
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAchievementsDialog) {
        GameAchievementsDialog(
            session = raSession,
            romTitle = rom.formattedTitle(false),
            hardcore = raHardcore,
            loading = false,
            onDismiss = { showAchievementsDialog = false },
        )
    }

    if (showRamFinder) {
        RamCheatFinderDialog(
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
            onDismiss = { showRamFinder = false },
        )
    }
}

@Composable
private fun PauseTabChip(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) colors.green else colors.surface2)
            .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
    ) {
        Text(
            text = label,
            color = if (active) colors.onAccent else colors.text2,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun SmallActionPill(
    label: String,
    accent: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(8.dp))
            .background(if (accent) colors.green else colors.surface)
            .border(1.dp, if (accent) colors.green else colors.line, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = if (accent) colors.onAccent else colors.text,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun OptionHeader(title: String) {
    Text(
        text = title.uppercase(),
        color = watermelon.text2,
        fontFamily = WatermelonMono,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) colors.green else colors.surface2)
            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = if (selected) colors.onAccent else colors.text2,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
