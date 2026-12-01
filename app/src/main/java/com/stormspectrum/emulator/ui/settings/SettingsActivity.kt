package com.stormspectrum.emulator.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tv
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import com.stormspectrum.emulator.BuildConfig
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.BoxArtRepository
import com.stormspectrum.emulator.data.RetroAchievementsClient
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.data.StormSpectrumStorage
import com.stormspectrum.emulator.model.AppOrientation
import com.stormspectrum.emulator.model.PhysicalAction
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.UnifiedBackButton
import com.stormspectrum.emulator.ui.common.WatermelonCard
import com.stormspectrum.emulator.ui.common.WatermelonRowSeparator
import com.stormspectrum.emulator.ui.common.WatermelonSectionLabel
import com.stormspectrum.emulator.ui.common.WatermelonSwitch
import com.stormspectrum.emulator.ui.common.stormBottomSystemBarPadding
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinPickerDialog
import com.stormspectrum.emulator.ui.ra.RetroAchievementsAccountDialog
import com.stormspectrum.emulator.ui.theme.ACCENT_PRESETS
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import com.stormspectrum.emulator.ui.theme.Theme
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import com.stormspectrum.emulator.update.DualMirrorUpdateBundle
import com.stormspectrum.emulator.update.StormUpdateDialog
import com.stormspectrum.emulator.update.StormUpdateInfoDialog
import com.stormspectrum.emulator.update.StormUpdateInfoMode
import com.stormspectrum.emulator.update.StormUpdateMirrorClient
import com.stormspectrum.emulator.update.StormUpdateProgressDialog
import com.stormspectrum.emulator.update.StormUpdateSession
import com.stormspectrum.emulator.update.UpdateCheckResult
import com.stormspectrum.emulator.update.UpdateDownloadState
import com.stormspectrum.emulator.vulkandriver.GpuVendorFamily
import com.stormspectrum.emulator.vulkandriver.SpectrumVulkanDriverSupport
import com.stormspectrum.emulator.vulkandriver.VulkanDriverManagerSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.stormgames.spectrum.CompilerStats
import ru.stormgames.spectrum.NativeCore
import java.io.File
import java.io.FileOutputStream

private enum class SettingsSection {
    SYSTEM_CORE,
    VIDEO_SHADERS,
    AUDIO,
    CONTROLS,
    BIOS_STORAGE,
    APPEARANCE,
    ACHIEVEMENTS,
    ABOUT_UPDATES,
}

private val LANGUAGE_OPTIONS = listOf(
    "system" to R.string.lang_system,
    "en" to R.string.lang_en,
    "ru" to R.string.lang_ru,
    "uk" to R.string.lang_uk,
    "de" to R.string.lang_de,
    "es" to R.string.lang_es,
    "fr" to R.string.lang_fr,
    "it" to R.string.lang_it,
    "ja" to R.string.lang_ja,
    "ko" to R.string.lang_ko,
    "pt-BR" to R.string.lang_pt_br,
    "zh-CN" to R.string.lang_zh_cn,
)

class SettingsActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_INITIAL_SECTION = "extra_initial_section"
    }

    private val capturingActionState = mutableStateOf<PhysicalAction?>(null)
    private val updateCheckBusyState = mutableStateOf(false)
    private val activeUpdateBundleState = mutableStateOf<DualMirrorUpdateBundle?>(null)
    private val updateInfoModeState = mutableStateOf<Pair<StormUpdateInfoMode, String?>?>(null)
    private val showUpdateProgressState = mutableStateOf(false)
    private val biosRefreshTickState = mutableIntStateOf(0)

    private val romFolderPicker = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            SpectrumPrefs.addRomFolder(uri.toString())
        }
    }

    private val biosFilePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            importBiosFile(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SpectrumPrefs.init(this)
        AppThemeManager.init(this)
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyEdgeToEdgeTheme(this)
        AppThemeManager.applyImmersiveFullscreen(this)

        setContent {
            StormWatermelonTheme {
                SettingsScreen()
            }
        }
    }

    private fun importBiosFile(uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            val doc = DocumentFile.fromSingleUri(this@SettingsActivity, uri)
            val name = (doc?.name ?: "firmware.rom").replace(Regex("[^A-Za-z0-9._-]"), "_")
            val biosDir = StormSpectrumStorage.getBiosDir(this@SettingsActivity).apply { mkdirs() }
            val dst = File(biosDir, name)
            val ok = runCatching {
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dst).use { out -> input.copyTo(out) }
                }
                true
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                biosRefreshTickState.intValue++
                Toast.makeText(
                    this@SettingsActivity,
                    if (ok) getString(R.string.bios_imported_fmt, name) else getString(R.string.bios_import_fail),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    private fun checkAppUpdates() {
        if (updateCheckBusyState.value) return
        updateCheckBusyState.value = true
        val cfg = SpectrumPrefs.coreConfigState.value
        lifecycleScope.launch {
            val res = StormUpdateMirrorClient.checkLatestUpdateDetailed(
                preferredSource = cfg.updateSourcePref,
                updateChannel = cfg.updateChannel,
            )
            updateCheckBusyState.value = false
            when (res) {
                is UpdateCheckResult.Available -> {
                    activeUpdateBundleState.value = res.bundle
                }
                is UpdateCheckResult.UpToDate -> {
                    updateInfoModeState.value = StormUpdateInfoMode.UP_TO_DATE to null
                }
                is UpdateCheckResult.Error -> {
                    updateInfoModeState.value = StormUpdateInfoMode.ERROR to res.message
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val target = capturingActionState.value
        if (target != null && event.action == KeyEvent.ACTION_DOWN) {
            if (event.keyCode != KeyEvent.KEYCODE_BACK) {
                SpectrumPrefs.setKeyCodeForAction(target, event.keyCode)
            }
            capturingActionState.value = null
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    @Composable
    private fun SettingsScreen() {
        val colors = watermelon
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val cfg by SpectrumPrefs.coreConfigState
        val romFolders by SpectrumPrefs.romFoldersState
        val cleanVersion = BuildConfig.VERSION_NAME.trim().removePrefix("v").removePrefix("V")

        var section by remember { mutableStateOf(SettingsSection.SYSTEM_CORE) }
        var showVulkanSheet by remember { mutableStateOf(false) }
        var showSkinsDialog by remember { mutableStateOf(false) }
        var showOverlayDialog by remember { mutableStateOf(false) }
        var showRaDialog by remember { mutableStateOf(false) }
        var gpuProfile by remember { mutableStateOf<com.stormspectrum.emulator.vulkandriver.GpuDeviceProfile?>(null) }
        var compilerProbeStats by remember { mutableStateOf<CompilerStats?>(null) }

        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) {
                val prof = SpectrumVulkanDriverSupport.detectGpuProfile(context)
                val probe = runCatching {
                    val ptr = NativeCore.create()
                    if (ptr != 0L) {
                        NativeCore.selectSystem(ptr, cfg.activeSystem, cfg.activeSubmodel)
                        NativeCore.setCompilerMode(ptr, cfg.jitMode)
                        val raw = NativeCore.getCompilerStats(ptr)
                        NativeCore.destroy(ptr)
                        NativeCore.parseCompilerStats(raw)
                    } else null
                }.getOrNull()
                withContext(Dispatchers.Main) {
                    gpuProfile = prof
                    compilerProbeStats = probe
                }
            }
        }

        BackHandler { finish() }

        val dlState by StormUpdateSession.state.collectAsState()
        val activeBundle = activeUpdateBundleState.value
        val infoPair = updateInfoModeState.value

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bg),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .stormTopSystemBarPadding()
                    .stormHorizontalSafePadding()
                    .padding(horizontal = 14.dp),
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Settings, contentDescription = null, tint = colors.green, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.settings_title),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                        )
                    }
                    Text(
                        text = "STORM SPECTRUM $cleanVersion",
                        color = colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                    )
                }

                // Section Chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(bottom = 12.dp),
                ) {
                    listOf(
                        SettingsSection.SYSTEM_CORE to (R.string.sec_system to Icons.Filled.Memory),
                        SettingsSection.VIDEO_SHADERS to (R.string.sec_video to Icons.Filled.Tv),
                        SettingsSection.AUDIO to (R.string.sec_audio to Icons.Filled.GraphicEq),
                        SettingsSection.CONTROLS to (R.string.sec_controls to Icons.Filled.Gamepad),
                        SettingsSection.BIOS_STORAGE to (R.string.sec_storage to Icons.Filled.Folder),
                        SettingsSection.APPEARANCE to (R.string.sec_appearance to Icons.Filled.Palette),
                        SettingsSection.ACHIEVEMENTS to (R.string.sec_ra to Icons.Filled.EmojiEvents),
                        SettingsSection.ABOUT_UPDATES to (R.string.sec_about to Icons.Filled.Info),
                    ).forEach { (sec, pair) ->
                        val active = section == sec
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) colors.green else colors.surface)
                                .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(10.dp))
                                .clickable { section = sec }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(pair.second, contentDescription = null, tint = if (active) colors.onAccent else colors.text2, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(pair.first),
                                color = if (active) colors.onAccent else colors.text,
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }

                // Scrollable Body
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 96.dp),
                ) {
                    when (section) {
                        SettingsSection.SYSTEM_CORE -> {
                            val activeSys = SpectrumSystem.fromSysId(cfg.activeSystem)
                            WatermelonSectionLabel(stringResource(R.string.opt_system_model))
                            WatermelonCard {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        SpectrumSystem.entries.forEach { sys ->
                                            ChoiceChip(sys.label, activeSys == sys) {
                                                SpectrumPrefs.updateCoreConfig {
                                                    it.copy(activeSystem = sys.sysId, activeSubmodel = sys.defaultSubmodel)
                                                }
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        activeSys.submodels.forEach { sm ->
                                            ChoiceChip(sm.label, cfg.activeSubmodel == sm.id) {
                                                SpectrumPrefs.updateCoreConfig { it.copy(activeSubmodel = sm.id) }
                                            }
                                        }
                                    }
                                }
                            }

                            WatermelonSectionLabel(stringResource(R.string.opt_compiler_mode))
                            WatermelonCard {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        listOf(
                                            NativeCore.JIT_INTERPRETER to R.string.jit_interpreter,
                                            NativeCore.JIT_CACHED_BLOCK to R.string.jit_bytecode,
                                            NativeCore.JIT_THREADED_SUPER to R.string.jit_storm_turbo,
                                            NativeCore.JIT_STORM_COMPILER to R.string.jit_storm_compiler,
                                        ).forEach { (id, res) ->
                                            ChoiceChip(stringResource(res), cfg.jitMode == id) {
                                                SpectrumPrefs.updateCoreConfig { it.copy(jitMode = id) }
                                            }
                                        }
                                    }
                                    compilerProbeStats?.let { st ->
                                        Text(
                                            text = "ABI: ${SpectrumPrefs.detectedPrimaryAbi} | Mode: ${st.modeLabel()} | Est: ~${"%.1f".format(st.estimatedMhz)} MHz | Native JIT: ${st.nativeJitActive}",
                                            color = colors.green,
                                            fontFamily = WatermelonMono,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                            }

                            WatermelonSectionLabel(stringResource(R.string.opt_cpu_turbo))
                            WatermelonCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp).horizontalScroll(rememberScrollState())) {
                                    listOf(0, 7, 14, 28, 56).forEach { mhz ->
                                        ChoiceChip(if (mhz == 0) stringResource(R.string.cpu_turbo_native) else "$mhz MHz", cfg.cpuTurboMhz == mhz) {
                                            SpectrumPrefs.updateCoreConfig { it.copy(cpuTurboMhz = mhz) }
                                        }
                                    }
                                }
                            }

                            WatermelonSectionLabel(stringResource(R.string.opt_joystick_type))
                            WatermelonCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp).horizontalScroll(rememberScrollState())) {
                                    listOf(
                                        NativeCore.JOY_TYPE_KEMPSTON to "Kempston",
                                        NativeCore.JOY_TYPE_SINCLAIR_1 to "Sinclair I",
                                        NativeCore.JOY_TYPE_SINCLAIR_2 to "Sinclair II",
                                        NativeCore.JOY_TYPE_CURSOR to "Cursor",
                                        NativeCore.JOY_TYPE_FULLER to "Fuller",
                                        NativeCore.JOY_TYPE_MD_3BTN to "Gamepad 3-Btn",
                                    ).forEach { (id, label) ->
                                        ChoiceChip(label, cfg.joystickType == id) {
                                            SpectrumPrefs.updateCoreConfig { it.copy(joystickType = id) }
                                        }
                                    }
                                }
                            }

                            WatermelonCard {
                                SettingsSwitchRow(stringResource(R.string.tape_fast_load), cfg.tapeFastLoad) { v ->
                                    SpectrumPrefs.updateCoreConfig { it.copy(tapeFastLoad = v) }
                                }
                                WatermelonRowSeparator()
                                SettingsSwitchRow(stringResource(R.string.tape_auto_play), cfg.tapeAutoPlay) { v ->
                                    SpectrumPrefs.updateCoreConfig { it.copy(tapeAutoPlay = v) }
                                }
                                WatermelonRowSeparator()
                                SettingsSwitchRow(stringResource(R.string.opt_rewind_enabled), cfg.rewindEnabled) { v ->
                                    SpectrumPrefs.updateCoreConfig { it.copy(rewindEnabled = v) }
                                }
                                WatermelonRowSeparator()
                                SettingsSwitchRow(stringResource(R.string.opt_boot_splash), cfg.showBootSplash) { v ->
                                    SpectrumPrefs.updateCoreConfig { it.copy(showBootSplash = v) }
                                }
                            }
                        }

                        SettingsSection.VIDEO_SHADERS -> {
                            WatermelonSectionLabel(stringResource(R.string.video_backend_section))
                            WatermelonCard {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ChoiceChip("OpenGL ES 3.0", cfg.graphicsBackend == 0, Modifier.weight(1f)) {
                                            SpectrumPrefs.updateCoreConfig { it.copy(graphicsBackend = 0) }
                                        }
                                        ChoiceChip("Vulkan", cfg.graphicsBackend == 1, Modifier.weight(1f)) {
                                            SpectrumPrefs.updateCoreConfig { it.copy(graphicsBackend = 1) }
                                        }
                                    }
                                    gpuProfile?.let { gp ->
                                        Text(
                                            text = "${gp.gpuDescription} | ${gp.driverInfo}",
                                            color = colors.text2,
                                            fontFamily = WatermelonMono,
                                            fontSize = 10.sp,
                                        )
                                        gp.panvkCompatibilityHint?.let { hint ->
                                            Text(
                                                text = hint,
                                                color = if (gp.vendorFamily == GpuVendorFamily.ARM_MALI) colors.green else colors.amber,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                            )
                                        }
                                    }
                                }
                            }

                            SettingsNavRow(
                                title = stringResource(R.string.vk_driver_manager_title),
                                subtitle = cfg.customVulkanDriverPath.substringAfterLast('/').ifBlank { stringResource(R.string.vk_system_driver) },
                                icon = Icons.Filled.Speed,
                                onClick = { showVulkanSheet = true },
                            )

                            WatermelonSectionLabel(stringResource(R.string.opt_border_mode))
                            WatermelonCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                    listOf(0 to R.string.border_none, 1 to R.string.border_normal, 2 to R.string.border_full).forEach { (b, res) ->
                                        ChoiceChip(stringResource(res), cfg.borderMode == b, Modifier.weight(1f)) {
                                            SpectrumPrefs.updateCoreConfig { it.copy(borderMode = b) }
                                        }
                                    }
                                }
                            }

                            WatermelonSectionLabel(stringResource(R.string.opt_palette_mode))
                            WatermelonCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp).horizontalScroll(rememberScrollState())) {
                                    listOf(
                                        NativeCore.PALETTE_RGB_ACCURATE to "RGB",
                                        NativeCore.PALETTE_PAL_COMPOSITE to "PAL",
                                        NativeCore.PALETTE_ULAPLUS to "ULA+",
                                        NativeCore.PALETTE_MONO_WHITE to "Mono",
                                        NativeCore.PALETTE_MONO_GREEN to "P1 Green",
                                        NativeCore.PALETTE_MONO_AMBER to "Amber",
                                    ).forEach { (id, label) ->
                                        ChoiceChip(label, cfg.paletteMode == id) {
                                            SpectrumPrefs.updateCoreConfig { it.copy(paletteMode = id) }
                                        }
                                    }
                                }
                            }

                            SettingsNavRow(
                                title = stringResource(R.string.pause_skins),
                                subtitle = stringResource(R.string.settings_skins_sub),
                                icon = Icons.Filled.Devices,
                                onClick = { showSkinsDialog = true },
                            )
                            SettingsNavRow(
                                title = stringResource(R.string.pause_overlay_shaders),
                                subtitle = stringResource(R.string.settings_overlay_sub),
                                icon = Icons.Filled.Tv,
                                onClick = { showOverlayDialog = true },
                            )
                        }

                        SettingsSection.AUDIO -> {
                            WatermelonSectionLabel(stringResource(R.string.audio_hardware_section))
                            WatermelonCard {
                                SettingsSwitchRow(stringResource(R.string.audio_ay_enabled), cfg.ayEnabled) { v ->
                                    SpectrumPrefs.updateCoreConfig { it.copy(ayEnabled = v) }
                                }
                                WatermelonRowSeparator()
                                SettingsSwitchRow(stringResource(R.string.audio_turbosound), cfg.turbosoundEnabled) { v ->
                                    SpectrumPrefs.updateCoreConfig { it.copy(turbosoundEnabled = v) }
                                }
                                WatermelonRowSeparator()
                                SettingsSwitchRow(stringResource(R.string.audio_covox), cfg.covoxEnabled) { v ->
                                    SpectrumPrefs.updateCoreConfig { it.copy(covoxEnabled = v) }
                                }
                                WatermelonRowSeparator()
                                SettingsSwitchRow(stringResource(R.string.audio_drc), cfg.dynamicRateControl) { v ->
                                    SpectrumPrefs.updateCoreConfig { it.copy(dynamicRateControl = v) }
                                }
                                WatermelonRowSeparator()
                                SettingsSwitchRow(stringResource(R.string.audio_mute), cfg.audioMuted) { v ->
                                    SpectrumPrefs.updateCoreConfig { it.copy(audioMuted = v) }
                                }
                            }

                            WatermelonSectionLabel(stringResource(R.string.opt_ay_stereo))
                            WatermelonCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                    listOf(
                                        NativeCore.AY_STEREO_ABC to "ABC",
                                        NativeCore.AY_STEREO_ACB to "ACB",
                                        NativeCore.AY_STEREO_MONO to stringResource(R.string.ay_stereo_mono),
                                    ).forEach { (id, label) ->
                                        ChoiceChip(label, cfg.ayStereoMode == id, Modifier.weight(1f)) {
                                            SpectrumPrefs.updateCoreConfig { it.copy(ayStereoMode = id) }
                                        }
                                    }
                                }
                            }

                            WatermelonCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VolumeSliderLine(stringResource(R.string.audio_master_vol), cfg.masterVolume) { v ->
                                        SpectrumPrefs.updateCoreConfig { it.copy(masterVolume = v) }
                                    }
                                    VolumeSliderLine(stringResource(R.string.audio_ay_vol), cfg.ayVolume) { v ->
                                        SpectrumPrefs.updateCoreConfig { it.copy(ayVolume = v) }
                                    }
                                    VolumeSliderLine(stringResource(R.string.audio_beeper_vol), cfg.beeperVolume) { v ->
                                        SpectrumPrefs.updateCoreConfig { it.copy(beeperVolume = v) }
                                    }
                                }
                            }
                        }

                        SettingsSection.CONTROLS -> {
                            WatermelonCard {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    PhysicalInputSetupContent(
                                        capturingAction = capturingActionState.value,
                                        onStartCapture = { capturingActionState.value = it },
                                    )
                                }
                            }
                        }

                        SettingsSection.BIOS_STORAGE -> {
                            val rootDir = remember { StormSpectrumStorage.getPreferredRootDir(context) }
                            val biosDir = remember { StormSpectrumStorage.getBiosDir(context) }
                            val biosRefresh by biosRefreshTickState
                            val biosFiles = remember(biosRefresh) {
                                biosDir.listFiles()?.filter { it.isFile }?.sortedBy { it.name } ?: emptyList()
                            }

                            WatermelonSectionLabel(stringResource(R.string.storage_root_section))
                            WatermelonCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(rootDir.absolutePath, color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp)
                                    Text(
                                        text = StormSpectrumStorage.SUBFOLDERS.joinToString(", "),
                                        color = colors.text2,
                                        fontSize = 11.sp,
                                    )
                                }
                            }

                            WatermelonSectionLabel(stringResource(R.string.bios_manager_section))
                            WatermelonCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(biosDir.absolutePath, color = colors.text2, fontFamily = WatermelonMono, fontSize = 10.sp)
                                    Text(
                                        text = if (biosFiles.isEmpty()) {
                                            stringResource(R.string.bios_builtin_open_roms)
                                        } else {
                                            biosFiles.joinToString(", ") { it.name }
                                        },
                                        color = colors.text,
                                        fontSize = 11.sp,
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.greenDim)
                                            .border(1.dp, colors.green, RoundedCornerShape(10.dp))
                                            .clickable { biosFilePicker.launch(arrayOf("*/*")) }
                                            .padding(vertical = 9.dp),
                                    ) {
                                        Text(stringResource(R.string.bios_import_btn), color = colors.green, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    }
                                }
                            }

                            WatermelonSectionLabel(stringResource(R.string.rom_folders_section))
                            WatermelonCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    romFolders.forEach { folderUri ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(colors.surface2)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                        ) {
                                            Text(folderUri, color = colors.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Icon(
                                                Icons.Filled.Delete,
                                                contentDescription = null,
                                                tint = colors.red,
                                                modifier = Modifier.size(18.dp).clickable { SpectrumPrefs.removeRomFolder(folderUri) },
                                            )
                                        }
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.green)
                                            .clickable { romFolderPicker.launch(null) }
                                            .padding(vertical = 10.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.CreateNewFolder, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(stringResource(R.string.add_rom_folder), color = colors.onAccent, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            SettingsNavRow(
                                title = stringResource(R.string.clear_cover_cache),
                                subtitle = stringResource(R.string.clear_cover_cache_sub),
                                icon = Icons.Filled.DeleteSweep,
                                onClick = {
                                    scope.launch(Dispatchers.IO) {
                                        BoxArtRepository.clearAllCache(context)
                                        File(context.cacheDir, "active_roms").deleteRecursively()
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(context, getString(R.string.cache_cleared), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                            )
                        }

                        SettingsSection.APPEARANCE -> {
                            WatermelonSectionLabel(stringResource(R.string.theme_section))
                            WatermelonCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp).horizontalScroll(rememberScrollState())) {
                                    Theme.entries.forEach { t ->
                                        val selected = AppThemeManager.themeState.value == t
                                        ChoiceChip(t.displayName, selected) {
                                            AppThemeManager.updateTheme(context, t)
                                        }
                                    }
                                }
                            }

                            WatermelonSectionLabel(stringResource(R.string.accent_section))
                            WatermelonCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(12.dp).horizontalScroll(rememberScrollState())) {
                                    ACCENT_PRESETS.forEach { preset ->
                                        val selected = AppThemeManager.accentColorState.value == preset.key
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) colors.greenDim else colors.surface2)
                                                .border(1.5.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                                .clickable { AppThemeManager.updateAccent(context, preset.key) }
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                        ) {
                                            Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(preset.previewColor))
                                            Spacer(Modifier.width(6.dp))
                                            Text(preset.localizedLabel(), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }

                            WatermelonSectionLabel(stringResource(R.string.language_section))
                            WatermelonCard {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        LANGUAGE_OPTIONS.forEach { (tag, res) ->
                                            ChoiceChip(stringResource(res), cfg.appLanguage == tag) {
                                                SpectrumPrefs.updateCoreConfig { it.copy(appLanguage = tag) }
                                                SpectrumPrefs.applyAppLanguage(tag)
                                            }
                                        }
                                    }
                                }
                            }

                            WatermelonSectionLabel(stringResource(R.string.orientation_section))
                            WatermelonCard {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(12.dp)) {
                                    AppOrientation.entries.forEach { ori ->
                                        val oriLabel = when (ori) {
                                            AppOrientation.AUTO -> "Auto"
                                            AppOrientation.PORTRAIT -> "Portrait"
                                            AppOrientation.LANDSCAPE -> "Landscape"
                                        }
                                        ChoiceChip(oriLabel, cfg.appOrientation == ori.prefValue, Modifier.weight(1f)) {
                                            SpectrumPrefs.setAppOrientation(ori)
                                            AppOrientationManager.applyAll(ori)
                                        }
                                    }
                                }
                            }
                        }

                        SettingsSection.ACHIEVEMENTS -> {
                            SettingsNavRow(
                                title = stringResource(R.string.ra_account_title),
                                subtitle = if (RetroAchievementsClient.isLoggedIn()) SpectrumPrefs.getRaUsername() else stringResource(R.string.ra_not_connected),
                                icon = Icons.Filled.EmojiEvents,
                                onClick = { showRaDialog = true },
                            )
                        }

                        SettingsSection.ABOUT_UPDATES -> {
                            WatermelonSectionLabel(stringResource(R.string.about_app_section))
                            WatermelonCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("STORM SPECTRUM $cleanVersion", color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(stringResource(R.string.about_tagline), color = colors.text2, fontSize = 12.sp)
                                    Text("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) - ${SpectrumPrefs.detectedPrimaryAbi}", color = colors.text2, fontFamily = WatermelonMono, fontSize = 10.sp)
                                }
                            }

                            WatermelonCard {
                                SettingsSwitchRow(stringResource(R.string.update_auto_check), cfg.autoCheckUpdates) { v ->
                                    SpectrumPrefs.updateCoreConfig { it.copy(autoCheckUpdates = v) }
                                }
                                WatermelonRowSeparator()
                                SettingsSwitchRow(stringResource(R.string.update_auto_games), cfg.autoCheckGameUpdates) { v ->
                                    SpectrumPrefs.updateCoreConfig { it.copy(autoCheckGameUpdates = v) }
                                }
                            }

                            SettingsNavRow(
                                title = stringResource(R.string.update_check_now),
                                subtitle = if (updateCheckBusyState.value) stringResource(R.string.update_checking) else stringResource(R.string.update_dual_mirror_desc),
                                icon = Icons.Filled.SystemUpdate,
                                onClick = { checkAppUpdates() },
                            )
                        }
                    }
                }
            }

            UnifiedBackButton(
                onClick = { finish() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .stormBottomSystemBarPadding()
                    .padding(bottom = 14.dp),
            )
        }

        if (showVulkanSheet) {
            VulkanDriverManagerSheet(onDismiss = { showVulkanSheet = false })
        }
        if (showSkinsDialog) {
            ConsoleSkinPickerDialog(
                initialSystem = SpectrumSystem.fromSysId(cfg.activeSystem),
                onDismiss = { showSkinsDialog = false },
            )
        }
        if (showOverlayDialog) {
            OverlayPickerDialog(
                initialSystem = SpectrumSystem.fromSysId(cfg.activeSystem),
                onDismiss = { showOverlayDialog = false },
            )
        }
        if (showRaDialog) {
            RetroAchievementsAccountDialog(onDismiss = { showRaDialog = false })
        }
        if (activeBundle != null) {
            val primaryRel = activeBundle.stormRelease ?: activeBundle.githubRelease
            if (primaryRel != null) {
                StormUpdateDialog(
                    release = primaryRel,
                    stormRelease = activeBundle.stormRelease,
                    githubRelease = activeBundle.githubRelease,
                    preferredSource = cfg.updateSourcePref,
                    downloadState = dlState,
                    onStartDownload = { sel ->
                        StormUpdateSession.startDownload(this@SettingsActivity, activeBundle, sel)
                        activeUpdateBundleState.value = null
                        showUpdateProgressState.value = true
                    },
                    onInstallApk = { apk ->
                        StormUpdateMirrorClient.installApkWithPermissionCheck(this@SettingsActivity, apk)
                    },
                    onSkipVersion = {
                        SpectrumPrefs.setSkippedUpdateVersion(primaryRel.version)
                        activeUpdateBundleState.value = null
                    },
                    onDismiss = { activeUpdateBundleState.value = null },
                )
            }
        }
        if (showUpdateProgressState.value && dlState !is UpdateDownloadState.Idle) {
            StormUpdateProgressDialog(
                version = activeBundle?.primary?.version ?: "",
                downloadState = dlState,
                onMoveToBackground = {
                    StormUpdateSession.moveToBackground()
                    showUpdateProgressState.value = false
                },
                onCancelDownload = {
                    StormUpdateSession.cancelDownload()
                    showUpdateProgressState.value = false
                },
                onInstallApk = { apk -> StormUpdateMirrorClient.installApkWithPermissionCheck(this@SettingsActivity, apk) },
            )
        }
        if (infoPair != null) {
            StormUpdateInfoDialog(
                mode = infoPair.first,
                message = infoPair.second,
                onRetry = {
                    updateInfoModeState.value = null
                    checkAppUpdates()
                },
                onDismiss = { updateInfoModeState.value = null },
            )
        }
    }
}

@Composable
private fun ChoiceChip(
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

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Text(title, color = watermelon.text, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        WatermelonSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val colors = watermelon
    WatermelonCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(14.dp),
        ) {
            Icon(icon, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.text, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(subtitle, color = colors.text2, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = colors.text2, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun VolumeSliderLine(
    label: String,
    value: Float,
    onChange: (Float) -> Unit,
) {
    val colors = watermelon
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text(label, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text("${(value * 100).toInt()}%", color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.coerceIn(0f, 1.5f),
            onValueChange = onChange,
            valueRange = 0f..1.5f,
            colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
        )
    }
}
