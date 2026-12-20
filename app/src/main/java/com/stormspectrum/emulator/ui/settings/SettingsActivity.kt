package com.stormspectrum.emulator.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.lifecycleScope
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.DirectoryPickerContract
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.data.StormSpectrumStorage
import com.stormspectrum.emulator.model.GamepadAxisBinding
import com.stormspectrum.emulator.model.PhysicalAction
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.ProvideStormTvMode
import com.stormspectrum.emulator.ui.common.StormFolderPickerDialog
import com.stormspectrum.emulator.ui.common.StormFolderPickerLogic
import com.stormspectrum.emulator.ui.common.StormPickerMode
import com.stormspectrum.emulator.ui.common.StormTvInputDispatcher
import com.stormspectrum.emulator.ui.common.StormTvMode
import com.stormspectrum.emulator.ui.common.isSoftwareKeyboardVisible
import com.stormspectrum.emulator.ui.emulator.overlay.LayoutEditorActivity
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.StormBlockFocusCycle
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import com.stormspectrum.emulator.ui.theme.cycleFocusBlock
import com.stormspectrum.emulator.update.StormUpdateSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.stormgames.spectrum.NativeCore
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

private enum class SettingsTvPickerTarget { NONE, ROM_FOLDER, BIOS_FILE, SHADER_FILE }

class SettingsActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_INITIAL_SECTION = "extra_initial_section"
        const val EXTRA_IN_GAME = "extra_in_game"
        private const val AXIS_CAPTURE_THRESHOLD = 0.55f
    }

    private val awaitingActionState = mutableStateOf<PhysicalAction?>(null)
    private val awaitingPlayerPortState = mutableIntStateOf(0)
    private val captureAxisBaselines = mutableMapOf<Pair<Int, Int>, Float>()
    private var pendingShaderSystem: SpectrumSystem = SpectrumSystem.ZX_SPECTRUM
    private val shaderRefreshTick = mutableIntStateOf(0)
    private val biosRefreshTick = mutableIntStateOf(0)
    private val tvPickerTargetState = mutableStateOf(SettingsTvPickerTarget.NONE)
    private var activeFocusManager: FocusManager? = null
    private var settingsBlockCycleRef: StormBlockFocusCycle? = null

    private val tvInputDispatcher = StormTvInputDispatcher(
        focusManagerProvider = { activeFocusManager },
        imeVisibleProvider = { isSoftwareKeyboardVisible(window.decorView) },
        isGameplayPassthrough = { awaitingActionState.value != null },
        onBack = {
            if (tvPickerTargetState.value != SettingsTvPickerTarget.NONE) {
                tvPickerTargetState.value = SettingsTvPickerTarget.NONE
                true
            } else {
                onBackPressedDispatcher.onBackPressed()
                true
            }
        },
        onPrevTab = {
            val cycle = settingsBlockCycleRef
            cycle != null && cycleFocusBlock(cycle, forward = false)
        },
        onNextTab = {
            val cycle = settingsBlockCycleRef
            cycle != null && cycleFocusBlock(cycle, forward = true)
        },
    )

    private fun handleAddRomFolderUri(uri: Uri) {
        DirectoryPickerContract.takePersistableUriPermissionSafe(contentResolver, uri)
        SpectrumPrefs.addRomFolder(uri.toString())
        lifecycleScope.launch {
            RomRepository.scanFolders(this@SettingsActivity)
        }
        Toast.makeText(this, getString(R.string.add_rom_folder), Toast.LENGTH_SHORT).show()
    }

    private fun handleImportShaderUri(uri: Uri) {
        lifecycleScope.launch {
            val docName = runCatching { DocumentFile.fromSingleUri(this@SettingsActivity, uri)?.name }.getOrNull()
                ?: uri.lastPathSegment
            val imported = ShaderRepository.importCustomShader(this@SettingsActivity, uri, docName)
            if (imported != null) {
                SpectrumPrefs.updateOverlayProfile(pendingShaderSystem) { it.copy(retroArchShaderPath = imported.path) }
                runCatching { NativeCore.setLibrashaderPreset(imported.path) }
                shaderRefreshTick.intValue++
                Toast.makeText(this@SettingsActivity, getString(R.string.shader_import_success, imported.name), Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@SettingsActivity, getString(R.string.shader_import_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun exportBackupFallbackLocally() {
        runCatching {
            val outDir = getExternalFilesDir(null) ?: filesDir
            val outFile = File(outDir, "storm_spectrum_backup.json")
            outFile.writeText(SpectrumPrefs.exportAllPrefsJson())
            Toast.makeText(this, "${getString(R.string.export_backup)}: ${outFile.absolutePath}", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(this, getString(R.string.tv_picker_no_saf), Toast.LENGTH_SHORT).show()
        }
    }

    private val biosFilePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importBiosFile(uri)
    }

    private val shaderImportPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) handleImportShaderUri(uri)
    }

    private val backupExportPicker = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                contentResolver.openOutputStream(uri)?.use { it.write(SpectrumPrefs.exportAllPrefsJson().toByteArray()) }
                Toast.makeText(this, getString(R.string.export_backup), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private val romFolderPicker = registerForActivityResult(DirectoryPickerContract()) { uri ->
        if (uri != null) handleAddRomFolderUri(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SpectrumPrefs.init(this)
        MagicProfileRepository.init(this)
        AppThemeManager.init(this)
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyEdgeToEdgeTheme(this)
        AppThemeManager.applyImmersiveFullscreen(this)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (awaitingActionState.value != null) {
                        awaitingActionState.value = null
                    } else {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            },
        )

        val launchedInGame = intent.getBooleanExtra("in_game", false) ||
            intent.getBooleanExtra(EXTRA_IN_GAME, false)
        val initialPage = when (intent.getStringExtra(EXTRA_INITIAL_SECTION)?.uppercase()) {
            "SYSTEM", "SYSTEM_CORE" -> SettingsPage.SYSTEM
            "VIDEO", "VIDEO_SHADERS" -> SettingsPage.VIDEO
            "AUDIO" -> SettingsPage.AUDIO
            "CONTROLS" -> SettingsPage.CONTROLS
            "GAMEPAD" -> SettingsPage.GAMEPAD
            "SAVE_FILES" -> SettingsPage.SAVE_FILES
            "RETRO_ACHIEVEMENTS", "ACHIEVEMENTS" -> SettingsPage.RETRO_ACHIEVEMENTS
            "MULTIPLAYER", "NETPLAY" -> SettingsPage.MULTIPLAYER
            "LIBRARY" -> SettingsPage.LIBRARY
            "BIOS_STORAGE" -> SettingsPage.SYSTEM
            "GENERAL", "APPEARANCE" -> SettingsPage.GENERAL
            "ABOUT", "ABOUT_UPDATES" -> SettingsPage.ABOUT
            else -> SettingsPage.HOME
        }

        setContent {
            ProvideStormTvMode {
                StormWatermelonTheme {
                    val fm = LocalFocusManager.current
                    SideEffect { activeFocusManager = fm }

                    SettingsScreen(
                        initialPage = initialPage,
                        awaitingAction = awaitingActionState.value,
                        awaitingPlayerPort = awaitingPlayerPortState.intValue,
                        shaderTick = shaderRefreshTick.intValue,
                        biosTick = biosRefreshTick.intValue,
                        launchedInGame = launchedInGame,
                        onReturnToGame = {
                            setResult(RESULT_OK, Intent().putExtra("return_direct_to_game", true))
                            finish()
                        },
                        onCloseActivity = { finish() },
                        onImportBios = {
                            if (StormTvMode.isTv(this@SettingsActivity)) {
                                tvPickerTargetState.value = SettingsTvPickerTarget.BIOS_FILE
                            } else {
                                StormFolderPickerLogic.safeLaunchSaf(biosFilePicker, arrayOf("*/*")) {
                                    tvPickerTargetState.value = SettingsTvPickerTarget.BIOS_FILE
                                }
                            }
                        },
                        onImportShader = { sys ->
                            pendingShaderSystem = sys
                            if (StormTvMode.isTv(this@SettingsActivity)) {
                                tvPickerTargetState.value = SettingsTvPickerTarget.SHADER_FILE
                            } else {
                                StormFolderPickerLogic.safeLaunchSaf(shaderImportPicker, arrayOf("*/*")) {
                                    tvPickerTargetState.value = SettingsTvPickerTarget.SHADER_FILE
                                }
                            }
                        },
                        onOpenLayoutEditor = { sys ->
                            startActivity(LayoutEditorActivity.createIntent(this@SettingsActivity, sys))
                        },
                        onStartBindKey = { port, action ->
                            captureAxisBaselines.clear()
                            awaitingPlayerPortState.intValue = port
                            awaitingActionState.value = action
                        },
                        onCancelBindKey = { captureAxisBaselines.clear(); awaitingActionState.value = null },
                        onExportBackup = {
                            StormFolderPickerLogic.safeLaunchSaf(backupExportPicker, "storm_spectrum_backup.json") {
                                exportBackupFallbackLocally()
                            }
                        },
                        onAddRomFolder = {
                            if (StormTvMode.isTv(this@SettingsActivity)) {
                                tvPickerTargetState.value = SettingsTvPickerTarget.ROM_FOLDER
                            } else {
                                StormFolderPickerLogic.safeLaunchSaf(
                                    romFolderPicker,
                                    DirectoryPickerContract.defaultGamesInitialUri(),
                                ) {
                                    tvPickerTargetState.value = SettingsTvPickerTarget.ROM_FOLDER
                                }
                            }
                        },
                        onRegisterBlockCycle = { settingsBlockCycleRef = it },
                    )

                    when (tvPickerTargetState.value) {
                        SettingsTvPickerTarget.ROM_FOLDER -> StormFolderPickerDialog(
                            mode = StormPickerMode.FOLDER,
                            onSelectUri = ::handleAddRomFolderUri,
                            onOpenSystemPicker = {
                                StormFolderPickerLogic.safeLaunchSaf(
                                    romFolderPicker,
                                    DirectoryPickerContract.defaultGamesInitialUri(),
                                ) {
                                    Toast.makeText(this@SettingsActivity, getString(R.string.tv_picker_no_saf), Toast.LENGTH_SHORT).show()
                                }
                            },
                            onDismiss = { tvPickerTargetState.value = SettingsTvPickerTarget.NONE },
                        )
                        SettingsTvPickerTarget.BIOS_FILE -> StormFolderPickerDialog(
                            mode = StormPickerMode.FILE,
                            allowedExtensions = setOf("rom", "bin", "szx", "sbt", "zip"),
                            onSelectUri = ::importBiosFile,
                            onDismiss = { tvPickerTargetState.value = SettingsTvPickerTarget.NONE },
                        )
                        SettingsTvPickerTarget.SHADER_FILE -> StormFolderPickerDialog(
                            mode = StormPickerMode.FILE,
                            allowedExtensions = setOf("slangp", "slang", "glslp", "glsl", "zip"),
                            onSelectUri = ::handleImportShaderUri,
                            onDismiss = { tvPickerTargetState.value = SettingsTvPickerTarget.NONE },
                        )
                        SettingsTvPickerTarget.NONE -> {}
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AppThemeManager.applyImmersiveFullscreen(this)
        StormUpdateSession.retryPendingInstallIfPermitted(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) AppThemeManager.applyImmersiveFullscreen(this)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isSoftwareKeyboardVisible(window.decorView)) {
            return super.dispatchKeyEvent(event)
        }
        val target = awaitingActionState.value
        if (target != null) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (event.isSystem) return super.dispatchKeyEvent(event)
                if (event.repeatCount > 0 || event.keyCode == KeyEvent.KEYCODE_UNKNOWN) return true
                if (event.keyCode != KeyEvent.KEYCODE_BACK) {
                    bindCapturedKeyCode(target, event.keyCode)
                }
                captureAxisBaselines.clear()
                awaitingActionState.value = null
            }
            return true
        }
        return tvInputDispatcher.dispatchKeyEvent(event) { super.dispatchKeyEvent(it) }
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (isSoftwareKeyboardVisible(window.decorView)) {
            return super.dispatchGenericMotionEvent(ev)
        }
        val target = awaitingActionState.value
        if (target != null &&
            ((ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) &&
            ev.actionMasked == MotionEvent.ACTION_MOVE
        ) {
            val dev = ev.device
            val encoded = GamepadAxisBinding.detectCapture(
                deviceId = ev.deviceId,
                baselines = captureAxisBaselines,
                axisValues = { axis -> ev.getAxisValue(axis) },
                rangeMinProvider = { axis -> dev?.getMotionRange(axis, ev.source)?.min ?: 0f },
            )
            if (encoded != null) {
                bindCapturedKeyCode(target, encoded)
                captureAxisBaselines.clear()
                awaitingActionState.value = null
                return true
            }
        }
        return tvInputDispatcher.dispatchGenericMotionEvent(ev) { super.dispatchGenericMotionEvent(it) }
    }

    private fun bindCapturedKeyCode(target: PhysicalAction, keyCode: Int) {
        val port = awaitingPlayerPortState.intValue
        if (port == 1) {
            SpectrumPrefs.setP2KeyCodeForAction(target, keyCode)
        } else {
            SpectrumPrefs.setKeyCodeForAction(target, keyCode)
        }
        val cleanKey = if (GamepadAxisBinding.isAxis(keyCode)) {
            GamepadAxisBinding.label(keyCode)
        } else {
            KeyEvent.keyCodeToString(keyCode)
                .replace("KEYCODE_", "")
                .replace("BUTTON_", "")
                .replace("_", " ")
                .trim()
        }
        val prefix = getString(if (port == 1) R.string.player_2 else R.string.player_1)
        Toast.makeText(this, "$prefix - ${target.name}: $cleanKey", Toast.LENGTH_SHORT).show()
    }

    private fun importBiosFile(uri: Uri) {
        lifecycleScope.launch(Dispatchers.IO) {
            val doc = DocumentFile.fromSingleUri(this@SettingsActivity, uri)
            val rawName = doc?.name ?: uri.lastPathSegment ?: "firmware.rom"
            val name = rawName.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_")
            val biosDir = StormSpectrumStorage.getBiosDir(this@SettingsActivity).apply { mkdirs() }
            val dst = File(biosDir, name)
            val ok = runCatching {
                contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dst).use { out -> input.copyTo(out) }
                }
                true
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                biosRefreshTick.intValue++
                Toast.makeText(
                    this@SettingsActivity,
                    if (ok) getString(R.string.bios_imported_fmt, name) else getString(R.string.bios_import_fail),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }
}
