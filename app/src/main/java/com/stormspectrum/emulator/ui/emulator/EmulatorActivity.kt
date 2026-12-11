package com.stormspectrum.emulator.ui.emulator

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.hardware.input.InputManager
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.ResolvedControlScheme
import com.stormspectrum.emulator.data.RetroAchievementsClient
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.data.StormSpectrumStorage
import com.stormspectrum.emulator.model.CheatItem
import com.stormspectrum.emulator.model.MagicEmulatorAction
import com.stormspectrum.emulator.model.PerGameSpectrumConfig
import com.stormspectrum.emulator.model.PhysicalAction
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.emulator.overlay.LayoutEditorActivity
import com.stormspectrum.emulator.ui.emulator.overlay.MagicControlsStudioDialog
import com.stormspectrum.emulator.ui.emulator.overlay.OverlayPickerDialog
import com.stormspectrum.emulator.ui.emulator.overlay.VirtualGamepadOverlay
import com.stormspectrum.emulator.ui.emulator.overlay.VirtualKeyboardOverlay
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinOverlayView
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinPickerDialog
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.ui.emulator.skin.computeGameViewportRect
import com.stormspectrum.emulator.ui.ra.RaActiveLeaderboardData
import com.stormspectrum.emulator.ui.ra.RaChallengeOverlayStrip
import com.stormspectrum.emulator.ui.ra.RaLeaderboardTrackerPill
import com.stormspectrum.emulator.ui.ra.RaMeasuredProgress
import com.stormspectrum.emulator.ui.ra.RaStartupSessionBanner
import com.stormspectrum.emulator.ui.ra.RaSwitchToHardcoreConfirmDialog
import com.stormspectrum.emulator.ui.ra.RaUnlockToastCard
import com.stormspectrum.emulator.ui.ra.RaUnlockToastData
import com.stormspectrum.emulator.ui.ra.RetroAchievementsAccountDialog
import com.stormspectrum.emulator.ui.settings.SettingsActivity
import com.stormspectrum.emulator.ui.splash.Console3DBootScreen
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import com.stormspectrum.emulator.ui.theme.Theme
import com.stormspectrum.emulator.vulkandriver.VulkanDriverManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.stormgames.spectrum.CompilerStats
import ru.stormgames.spectrum.NativeCore
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.LockSupport
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import androidx.compose.animation.core.tween

class EmulatorActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_ROM_JSON = "extra_rom_json"
        private const val FRAME_DURATION_NS = 20_000_000L // 50.00 Hz Sinclair PAL frame pacing

        fun createIntent(context: Context, rom: RomEntry): Intent {
            val ser = Json { encodeDefaults = true; ignoreUnknownKeys = true }
            return Intent(context, EmulatorActivity::class.java).apply {
                putExtra(EXTRA_ROM_JSON, ser.encodeToString(rom))
            }
        }
    }

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var corePtr: Long = 0L
    private lateinit var romEntry: RomEntry
    private var activeSystem: SpectrumSystem = SpectrumSystem.ZX_SPECTRUM
    private var activeSubmodel: Int = NativeCore.MODEL_SPEC_128K
    private var shaderSource: String = ""

    private var glView: GLSurfaceView? = null
    private var vkView: SurfaceView? = null
    private val useVulkanState = mutableStateOf(false)
    private val pausedState = mutableStateOf(false)
    private val fastForwardState = mutableStateOf(false)
    private val isGamepadConnectedState = mutableStateOf(false)
    private var inputManagerRef: InputManager? = null
    private var inputDeviceListener: InputManager.InputDeviceListener? = null
    private val keyboardVisibleState = mutableStateOf(false)
    private val showTapeDeckState = mutableStateOf(false)
    private val showSkinsDialogState = mutableStateOf(false)
    private val showOverlayDialogState = mutableStateOf(false)
    private val showMagicStudioState = mutableStateOf(false)
    private val showBootSplashState = mutableStateOf(false)
    private val detectedCoreSchemeState = mutableIntStateOf(SpectrumGameControlDb.CORE_SCHEME_NONE)
    private val compilerStatsState = mutableStateOf(CompilerStats(3, false, 0L, 0L, 0L, 0L, 0L, 3.5f))
    private val videoWidthState = mutableIntStateOf(320)
    private val videoHeightState = mutableIntStateOf(240)
    private val fpsState = mutableIntStateOf(50)

    private val raSessionState = mutableStateOf<RaGameSession?>(null)
    private val raUnlockToastState = mutableStateOf<RaUnlockToastData?>(null)
    private val showStartupRaBannerState = mutableStateOf(false)
    private val raPrimedIdsState = mutableStateOf<Set<Int>>(emptySet())
    private val raMeasuredState = mutableStateOf<Map<Int, RaMeasuredProgress>>(emptyMap())
    private val raActiveLbState = mutableStateOf<RaActiveLeaderboardData?>(null)
    private val showRaLoginDialogState = mutableStateOf(false)
    private val showHardcoreConfirmState = mutableStateOf(false)

    private val coreLock = Any()
    private val runningFlag = AtomicBoolean(false)
    private val rewindActiveFlag = AtomicBoolean(false)
    @Volatile private var lastFastForwardMult = 1.0f
    private val vulkanReady = AtomicBoolean(false)
    private var vulkanThread: Thread? = null
    private var vkSurfaceRef: Surface? = null
    private var vkSurfaceWidth = 1
    private var vkSurfaceHeight = 1

    @Volatile private var touchJoyMask = 0
    @Volatile private var gamepadJoyMask = 0
    @Volatile private var dpadJoyMask = 0
    @Volatile private var currentEffectiveJoyMode = SpectrumJoystickMode.AUTO
    @Volatile private var currentResolvedScheme = SpectrumGameControlDb.resolveForGame(
        title = "",
        system = SpectrumSystem.ZX_SPECTRUM,
        detectedCoreScheme = 0,
        userMode = SpectrumJoystickMode.AUTO,
    )
    private val activePhysicalMappedVkeys = mutableSetOf<Int>()
    private var schemePollFrames = 0
    private data class ViewportSnapshot(
        val system: SpectrumSystem,
        val skinId: SpectrumSkinId,
        val aspectMode: Int,
        val nativeW: Int,
        val nativeH: Int,
        val safeLeftPx: Float,
        val safeTopPx: Float,
        val safeRightPx: Float,
        val safeBottomPx: Float,
        val controlsVisible: Boolean,
        val hotkeysVisible: Boolean,
    )

    @Volatile private var glVpX = 0
    @Volatile private var glVpY = 0
    @Volatile private var vkVpY = 0
    @Volatile private var glVpW = 1
    @Volatile private var glVpH = 1
    @Volatile private var glSurfaceW = 1
    @Volatile private var glSurfaceH = 1
    @Volatile private var activeContainerW = 0
    @Volatile private var activeContainerH = 0
    @Volatile private var activeVpRect: Rect? = null
    @Volatile private var activeViewportSnapshot: ViewportSnapshot? = null

    private var sessionStartMs = 0L
    private var vibrator: Vibrator? = null
    private var telemetryJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        SpectrumPrefs.init(this)
        MagicProfileRepository.init(this)
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyEdgeToEdgeTheme(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        AppThemeManager.applyImmersiveFullscreen(this)

        val rawJson = intent.getStringExtra(EXTRA_ROM_JSON)
        val parsed = rawJson?.let { runCatching { json.decodeFromString<RomEntry>(it) }.getOrNull() }
        if (parsed == null) {
            Toast.makeText(this, getString(R.string.toast_open_rom_fail), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        romEntry = parsed
        activeSystem = romEntry.spectrumSystem
        val perGameInit = SpectrumPrefs.getPerGameConfig(RomRepository.getRomStorageKey(romEntry))
        val initSubmodel = perGameInit.submodelOverride ?: romEntry.submodelOverride
        activeSubmodel = if (initSubmodel != NativeCore.MODEL_AUTO) {
            initSubmodel
        } else {
            val cfg = SpectrumPrefs.coreConfigState.value
            if (cfg.activeSystem == activeSystem.sysId) cfg.activeSubmodel else activeSystem.defaultSubmodel
        }
        videoWidthState.intValue = activeSystem.defaultWidth
        videoHeightState.intValue = activeSystem.defaultHeight

        ShaderRepository.ensureExtracted(this)
        shaderSource = runCatching {
            assets.open("storm_spectrum_crt.glsl").bufferedReader().use { it.readText() }
        }.getOrDefault("")

        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        val initCfg = SpectrumPrefs.coreConfigState.value
        showBootSplashState.value = initCfg.showBootSplash
        useVulkanState.value = (initCfg.graphicsBackend == 1)

        corePtr = NativeCore.create()
        if (corePtr == 0L) {
            Toast.makeText(this, getString(R.string.toast_core_init_fail), Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        applyNativeConfig()
        applyPostProcessParams()
        val im = getSystemService(Context.INPUT_SERVICE) as? InputManager
        inputManagerRef = im
        fun refreshGp() {
            val has = InputDevice.getDeviceIds().any { id ->
                val d = InputDevice.getDevice(id) ?: return@any false
                if (d.isVirtual) return@any false
                val src = d.sources
                val isPad = (src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                    (src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                if (!isPad) return@any false
                d.hasKeys(
                    KeyEvent.KEYCODE_BUTTON_A,
                    KeyEvent.KEYCODE_BUTTON_B,
                    KeyEvent.KEYCODE_BUTTON_X,
                    KeyEvent.KEYCODE_BUTTON_Y,
                    KeyEvent.KEYCODE_BUTTON_START,
                    KeyEvent.KEYCODE_DPAD_CENTER,
                ).any { it } || (src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
            }
            isGamepadConnectedState.value = has
        }
        refreshGp()
        val gpListener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) = refreshGp()
            override fun onInputDeviceRemoved(deviceId: Int) = refreshGp()
            override fun onInputDeviceChanged(deviceId: Int) = refreshGp()
        }
        inputDeviceListener = gpListener
        im?.registerInputDeviceListener(gpListener, android.os.Handler(android.os.Looper.getMainLooper()))
        val overlayInit = SpectrumPrefs.getOverlayProfile(activeSystem)
        NativeCore.setLibrashaderPreset(overlayInit.retroArchShaderPath)

        glView = createGlSurfaceView()
        vkView = createVulkanSurfaceView()

        loadActiveMedia()

        setContent {
            val overlayProfile = SpectrumPrefs.overlayStates[activeSystem] ?: SpectrumPrefs.defaultOverlayFor(activeSystem)
            val magicProfiles by MagicProfileRepository.profilesState
            val magicBindings by MagicProfileRepository.romBindingsState
            val activeMagicProfile = remember(magicProfiles, magicBindings, romEntry.uriString) {
                magicBindings[romEntry.uriString]?.let { id -> magicProfiles.firstOrNull { it.id == id } }
            }
            val effectiveJoyMode = remember(overlayProfile.joystickProtocol, activeMagicProfile) {
                SpectrumJoystickMode.fromId(activeMagicProfile?.baseJoystickMode ?: overlayProfile.joystickProtocol)
            }
            val detectedCoreScheme by detectedCoreSchemeState
            val resolvedScheme = remember(romEntry.displayTitle, activeSystem, detectedCoreScheme, effectiveJoyMode) {
                SpectrumGameControlDb.resolveForGame(
                    title = romEntry.displayTitle,
                    system = activeSystem,
                    detectedCoreScheme = detectedCoreScheme,
                    userMode = effectiveJoyMode,
                )
            }
            SideEffect {
                currentEffectiveJoyMode = effectiveJoyMode
                currentResolvedScheme = resolvedScheme
            }
            val themeOverride = remember(overlayProfile.uiThemeKey) {
                overlayProfile.uiThemeKey.takeIf { it.isNotBlank() }?.let { Theme.fromPreference(it) }
            }
            StormWatermelonTheme(themeOverride = themeOverride) {
                BackHandler(enabled = !pausedState.value) {
                    togglePause(true)
                }

                val coreCfg = SpectrumPrefs.coreConfigState.value
                val skinKey = SpectrumPrefs.skinStates[activeSystem] ?: SpectrumPrefs.defaultSkinFor(activeSystem)
                val skinDim = SpectrumPrefs.skinDimmingStates[activeSystem] ?: 100
                val rawSkinId = remember(skinKey, activeSystem) { SpectrumSkinId.fromKey(skinKey, activeSystem) }
                val skinId = if (coreCfg.showConsoleSkin) rawSkinId else SpectrumSkinId.NONE
                val isVulkan by useVulkanState
                val isPaused by pausedState
                val isFastForward by fastForwardState
                val isKbdVisible by keyboardVisibleState

                val configScreen = if (resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
                    overlayProfile.landscapeScreen
                } else {
                    overlayProfile.portraitScreen
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black),
                ) {
                    val density = LocalDensity.current
                    val layoutDirection = LocalLayoutDirection.current
                    val safeInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    val safeLeftPx = safeInsets.getLeft(density, layoutDirection).toFloat()
                    val safeTopPx = safeInsets.getTop(density).toFloat()
                    val safeRightPx = safeInsets.getRight(density, layoutDirection).toFloat()
                    val safeBottomPx = safeInsets.getBottom(density).toFloat()
                    val wPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
                    val hPx = with(density) { maxHeight.toPx() }.toInt().coerceAtLeast(1)
                    val vW by videoWidthState
                    val vH by videoHeightState

                    val hideGameplayForGamepad = coreCfg.hideTouchOnGamepad && isGamepadConnectedState.value
                    val touchVisible = coreCfg.showTouchControls && (!hideGameplayForGamepad || coreCfg.keepHotkeysOnGamepad)
                    val vp = remember(
                        wPx, hPx, activeSystem, skinId, coreCfg.aspectMode, vW, vH, configScreen,
                        safeLeftPx, safeTopPx, safeRightPx, safeBottomPx, touchVisible, hideGameplayForGamepad, isKbdVisible,
                    ) {
                        computeGameViewportRect(
                            containerW = wPx,
                            containerH = hPx,
                            system = activeSystem,
                            skinId = skinId,
                            aspectMode = coreCfg.aspectMode,
                            nativeW = vW,
                            nativeH = vH,
                            customScreen = configScreen,
                            safeLeftPx = safeLeftPx,
                            safeTopPx = safeTopPx,
                            safeRightPx = safeRightPx,
                            safeBottomPx = safeBottomPx,
                            controlsVisible = touchVisible && !hideGameplayForGamepad && !isKbdVisible,
                            hotkeysVisible = touchVisible,
                        )
                    }

                    SideEffect {
                        activeContainerW = wPx
                        activeContainerH = hPx
                        activeVpRect = vp
                        activeViewportSnapshot = ViewportSnapshot(
                            system = activeSystem,
                            skinId = skinId,
                            aspectMode = coreCfg.aspectMode,
                            nativeW = vW,
                            nativeH = vH,
                            safeLeftPx = safeLeftPx,
                            safeTopPx = safeTopPx,
                            safeRightPx = safeRightPx,
                            safeBottomPx = safeBottomPx,
                            controlsVisible = touchVisible && !hideGameplayForGamepad && !isKbdVisible,
                            hotkeysVisible = touchVisible,
                        )
                        glVpX = vp.left.toInt()
                        glVpW = vp.width.toInt().coerceAtLeast(1)
                        glVpH = vp.height.toInt().coerceAtLeast(1)
                        vkVpY = vp.top.toInt()
                        glVpY = (hPx - vp.bottom.toInt()).coerceAtLeast(0)
                    }

                    // Render surface
                    val surfaceVis = if (configScreen.visible) android.view.View.VISIBLE else android.view.View.INVISIBLE
                    if (isVulkan) {
                        AndroidView(
                            factory = { vkView!! },
                            update = { it.visibility = surfaceVis },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        AndroidView(
                            factory = { glView!! },
                            update = { it.visibility = surfaceVis },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // 3D Console Bezel Skin
                    if (configScreen.visible && skinId != SpectrumSkinId.NONE && !(configScreen.screenPreset == 2 && configScreen.hideSkinInFullscreen)) {
                        ConsoleSkinOverlayView(
                            skinId = skinId,
                            screenRect = vp,
                            dimmingPercent = skinDim,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Touch Gamepad Overlay (N1: explicit disable + auto-hide on physical gamepad + optional keep hotkeys)
                    AnimatedVisibility(
                        visible = touchVisible,
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(200)),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                    VirtualGamepadOverlay(
                        system = activeSystem,
                        profile = overlayProfile,
                        fastForwardActive = isFastForward,
                        keyboardVisible = isKbdVisible,
                        onJoystickMaskChanged = { mask ->
                            touchJoyMask = mask
                            pushCombinedJoystick()
                        },
                        onKeyEvent = { vkey, pressed ->
                            if (corePtr != 0L) NativeCore.setKey(corePtr, vkey, pressed)
                        },
                        onToggleKeyboard = {
                            keyboardVisibleState.value = !keyboardVisibleState.value
                        },
                        onOpenTapeDeck = {
                            showTapeDeckState.value = true
                            togglePause(true)
                        },
                        onMenuClick = { togglePause(!pausedState.value) },
                        onRewindClick = { performRewindStep() },
                        onFastForwardToggle = { applyFastForwardState(!fastForwardState.value) },
                        onQuickSaveClick = { saveToSlot(SpectrumPrefs.getActiveQuickSlot()) },
                        onQuickLoadClick = { loadFromSlot(SpectrumPrefs.getActiveQuickSlot()) },
                        onScreenshotClick = { captureScreenshot() },
                        onResetClick = {
                            synchronized(coreLock) {
                                if (corePtr != 0L) NativeCore.reset(corePtr, false)
                            }
                        },
                        activeMagicProfile = activeMagicProfile,
                        resolvedControlScheme = resolvedScheme,
                        onTypeMacro = { macro ->
                            val expanded = macro.replace("\\n", "\n")
                            if (expanded.isNotEmpty()) {
                                synchronized(coreLock) {
                                    if (corePtr != 0L) NativeCore.typeText(corePtr, expanded)
                                }
                            }
                        },
                        onEmulatorAction = { action ->
                            when (action) {
                                MagicEmulatorAction.PAUSE -> togglePause(!pausedState.value)
                                MagicEmulatorAction.QUICK_SAVE -> saveToSlot(SpectrumPrefs.getActiveQuickSlot())
                                MagicEmulatorAction.QUICK_LOAD -> loadFromSlot(SpectrumPrefs.getActiveQuickSlot())
                                MagicEmulatorAction.REWIND -> performRewindStep()
                                MagicEmulatorAction.FAST_FORWARD -> applyFastForwardState(!fastForwardState.value)
                                MagicEmulatorAction.TOGGLE_KEYBOARD -> keyboardVisibleState.value = !keyboardVisibleState.value
                                MagicEmulatorAction.TAPE_DECK -> {
                                    showTapeDeckState.value = true
                                    togglePause(true)
                                }
                                MagicEmulatorAction.SCREENSHOT -> captureScreenshot()
                                MagicEmulatorAction.RESET -> synchronized(coreLock) {
                                    if (corePtr != 0L) NativeCore.reset(corePtr, false)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        hideGameplayControls = hideGameplayForGamepad,
                    )
                    }

                    // Interactive Spectrum/QL/ZX81/SAM/Ace Matrix Keyboard
                    AnimatedVisibility(
                        visible = isKbdVisible && !isPaused,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter),
                    ) {
                        VirtualKeyboardOverlay(
                            system = activeSystem,
                            onSetKey = { vkey, pressed ->
                                if (corePtr != 0L) NativeCore.setKey(corePtr, vkey, pressed)
                            },
                            onTypeText = { text ->
                                if (corePtr != 0L) NativeCore.typeText(corePtr, text)
                            },
                            onClose = { keyboardVisibleState.value = false },
                        )
                    }

                    // RA Banners
                    raSessionState.value?.let { sess ->
                        AnimatedVisibility(
                            visible = showStartupRaBannerState.value,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .stormTopSystemBarPadding()
                                .padding(top = 14.dp),
                        ) {
                            RaStartupSessionBanner(sess, SpectrumPrefs.isRaHardcore())
                        }
                    }
                    raUnlockToastState.value?.let { toast ->
                        RaUnlockToastCard(
                            toast = toast,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .stormTopSystemBarPadding()
                                .padding(top = 14.dp),
                        )
                    }
                    raSessionState.value?.let { sess ->
                        val primedList = sess.achievements.filter { raPrimedIdsState.value.contains(it.id) }
                        if (primedList.isNotEmpty() && !isPaused) {
                            RaChallengeOverlayStrip(
                                primed = primedList,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .stormHorizontalSafePadding()
                                    .padding(start = 12.dp, bottom = 14.dp),
                            )
                        }
                    }
                    raActiveLbState.value?.let { lbData ->
                        if (!isPaused) {
                            RaLeaderboardTrackerPill(
                                lb = lbData,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .stormHorizontalSafePadding()
                                    .padding(end = 12.dp, bottom = 14.dp),
                            )
                        }
                    }

                    // Pause Menu
                    if (isPaused && !showTapeDeckState.value) {
                        PauseMenuOverlay(
                            rom = romEntry,
                            system = activeSystem,
                            submodel = activeSubmodel,
                            fastForward = isFastForward,
                            keyboardVisible = isKbdVisible,
                            isVulkanActive = isVulkan,
                            sessionStartMs = sessionStartMs,
                            compilerStats = compilerStatsState.value,
                            raSession = raSessionState.value,
                            raHardcore = SpectrumPrefs.raHardcoreState.value,
                            raPrimedIds = raPrimedIdsState.value,
                            raMeasuredMap = raMeasuredState.value,
                            onResume = { togglePause(false) },
                            onReset = { hard ->
                                synchronized(coreLock) {
                                    if (corePtr != 0L) NativeCore.reset(corePtr, hard)
                                }
                            },
                            onSaveSlot = { slot -> saveToSlot(slot) },
                            onLoadSlot = { slot -> loadFromSlot(slot) },
                            onRewindStep = { performRewindStep() },
                            onToggleFastForward = { applyFastForwardState(!fastForwardState.value) },
                            onToggleKeyboard = { keyboardVisibleState.value = !keyboardVisibleState.value },
                            onOpenTapeDeck = { showTapeDeckState.value = true },
                            onCaptureScreenshot = { captureScreenshot() },
                            onOpenConsoleSkins = { showSkinsDialogState.value = true },
                            onOpenOverlayManager = { showOverlayDialogState.value = true },
                            onOpenMagicStudio = { showMagicStudioState.value = true },
                            onOpenLayoutEditor = {
                                startActivity(LayoutEditorActivity.createIntent(this@EmulatorActivity, activeSystem, romEntry.uriString))
                            },
                            onOpenSettings = {
                                startActivity(Intent(this@EmulatorActivity, SettingsActivity::class.java))
                            },
                            onOpenRaLogin = { showRaLoginDialogState.value = true },
                            onToggleHardcoreMode = { wantHardcore ->
                                if (wantHardcore) {
                                    showHardcoreConfirmState.value = true
                                } else {
                                    SpectrumPrefs.setRaHardcore(false)
                                    applyCheatsToCore(SpectrumPrefs.getCheatsForRom(RomRepository.getRomStorageKey(romEntry)))
                                }
                            },
                            onSelectSystemAndModel = { sys, sub ->
                                activeSystem = sys
                                activeSubmodel = sub
                                synchronized(coreLock) {
                                    if (corePtr != 0L) {
                                        NativeCore.selectSystem(corePtr, sys.sysId, sub)
                                        applyNativeConfig()
                                    }
                                }
                            },
                            onSetCompilerMode = { mode ->
                                SpectrumPrefs.updateCoreConfig {
                                    it.copy(
                                        jitMode = mode,
                                        compilerProfile = NativeCore.jitModeToProfile(mode),
                                    )
                                }
                                synchronized(coreLock) {
                                    if (corePtr != 0L) NativeCore.setCompilerMode(corePtr, mode)
                                }
                                refreshTelemetryNow()
                            },
                            onApplyConfig = {
                                applyNativeConfig()
                                applyPostProcessParams()
                                val ov = SpectrumPrefs.getOverlayProfile(activeSystem)
                                NativeCore.setLibrashaderPreset(ov.retroArchShaderPath)
                                requestVideoRender()
                            },
                            onCheatsUpdated = { list -> applyCheatsToCore(list) },
                            onRamResetSearch = { reg, sz ->
                                synchronized(coreLock) {
                                    if (corePtr != 0L) NativeCore.memSearchReset(corePtr, reg, sz) else 0
                                }
                            },
                            onRamFilterSearch = { op, target ->
                                synchronized(coreLock) {
                                    if (corePtr != 0L) NativeCore.memSearchFilter(corePtr, op, target) else 0
                                }
                            },
                            onRamFetchResults = {
                                val raw = synchronized(coreLock) {
                                    if (corePtr != 0L) NativeCore.memSearchResults(corePtr, 60) else IntArray(0)
                                }
                                val out = ArrayList<RamSearchHit>(raw.size / 2)
                                var i = 0
                                while (i + 1 < raw.size) {
                                    out.add(RamSearchHit(raw[i], raw[i + 1]))
                                    i += 2
                                }
                                out
                            },
                            onExitGame = { finish() },
                        )
                    }

                    if (showTapeDeckState.value) {
                        TapeDeckDialog(
                            mediaFileName = romEntry.fileName,
                            onTapePlay = {
                                synchronized(coreLock) { if (corePtr != 0L) NativeCore.tapePlay(corePtr) }
                            },
                            onTapeStop = {
                                synchronized(coreLock) { if (corePtr != 0L) NativeCore.tapeStop(corePtr) }
                            },
                            onTapeRewind = {
                                synchronized(coreLock) { if (corePtr != 0L) NativeCore.tapeRewind(corePtr) }
                            },
                            onTypeLoadMacro = {
                                synchronized(coreLock) {
                                    if (corePtr != 0L) {
                                        NativeCore.typeText(corePtr, "LOAD \"\"\r")
                                    }
                                }
                            },
                            onConfigChanged = { applyNativeConfig() },
                            onDismiss = {
                                showTapeDeckState.value = false
                                togglePause(false)
                            },
                        )
                    }

                    if (showSkinsDialogState.value) {
                        ConsoleSkinPickerDialog(
                            initialSystem = activeSystem,
                            onDismiss = { showSkinsDialogState.value = false },
                        )
                    }

                    if (showOverlayDialogState.value) {
                        OverlayPickerDialog(
                            initialSystem = activeSystem,
                            romUri = romEntry.uriString,
                            romTitle = romEntry.displayTitle,
                            onOpenMagicStudio = {
                                showOverlayDialogState.value = false
                                showMagicStudioState.value = true
                            },
                            onShaderChanged = { sys, path ->
                                if (sys == activeSystem) {
                                    NativeCore.setLibrashaderPreset(path)
                                    requestVideoRender()
                                }
                            },
                            onDismiss = { showOverlayDialogState.value = false },
                        )
                    }

                    if (showMagicStudioState.value) {
                        MagicControlsStudioDialog(
                            system = activeSystem,
                            romKey = romEntry.uriString,
                            gameTitle = romEntry.displayTitle,
                            detectedSchemeName = resolvedScheme.schemeName,
                            onOpenPositionEditor = { _ ->
                                showMagicStudioState.value = false
                                startActivity(LayoutEditorActivity.createIntent(this@EmulatorActivity, activeSystem, romEntry.uriString))
                            },
                            onDismiss = { showMagicStudioState.value = false },
                        )
                    }

                    if (showBootSplashState.value) {
                        Console3DBootScreen(
                            statusText = "STORM CORE · ${activeSystem.findSubmodel(activeSubmodel).label}",
                            onFinished = { showBootSplashState.value = false },
                        )
                    }

                    if (showRaLoginDialogState.value) {
                        RetroAchievementsAccountDialog(
                            onHardcoreChanged = { wantHc ->
                                if (wantHc) {
                                    showHardcoreConfirmState.value = true
                                } else {
                                    SpectrumPrefs.setRaHardcore(false)
                                    applyCheatsToCore(SpectrumPrefs.getCheatsForRom(RomRepository.getRomStorageKey(romEntry)))
                                }
                            },
                            onDismiss = { showRaLoginDialogState.value = false },
                        )
                    }

                    if (showHardcoreConfirmState.value) {
                        RaSwitchToHardcoreConfirmDialog(
                            onConfirm = {
                                SpectrumPrefs.setRaHardcore(true)
                                synchronized(coreLock) {
                                    if (corePtr != 0L) {
                                        NativeCore.cheatsClear(corePtr)
                                        NativeCore.reset(corePtr, true)
                                    }
                                }
                                showHardcoreConfirmState.value = false
                                togglePause(false)
                            },
                            onDismiss = { showHardcoreConfirmState.value = false },
                        )
                    }
                }
            }
        }

        telemetryJob = ioScope.launch {
            while (isActive) {
                delay(750L)
                refreshTelemetryNow()
            }
        }
    }

    private fun loadActiveMedia() {
        ioScope.launch {
            val loadedFile = RomRepository.materializeRomToCache(this@EmulatorActivity, romEntry)
            if (loadedFile == null) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@EmulatorActivity, getString(R.string.toast_open_rom_fail), Toast.LENGTH_LONG).show()
                    finish()
                }
                return@launch
            }
            val ok = synchronized(coreLock) {
                if (corePtr == 0L) return@synchronized false
                NativeCore.selectSystem(corePtr, activeSystem.sysId, activeSubmodel)
                val res = NativeCore.loadFile(corePtr, loadedFile.absolutePath)
                if (res) {
                    val dims = NativeCore.getVideoSize(corePtr)
                    if (dims.size >= 2 && dims[0] > 0 && dims[1] > 0) {
                        videoWidthState.intValue = dims[0]
                        videoHeightState.intValue = dims[1]
                    }
                    val romKey = RomRepository.getRomStorageKey(romEntry)
                    applyCheatsToCore(SpectrumPrefs.getCheatsForRom(romKey))
                    NativeCore.audioStart(corePtr)
                    if (shouldMuteAudio()) NativeCore.audioPause(true)
                }
                res
            }
            if (!ok) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@EmulatorActivity, getString(R.string.toast_open_rom_fail), Toast.LENGTH_LONG).show()
                    finish()
                }
                return@launch
            }
            sessionStartMs = System.currentTimeMillis()
            RomRepository.updateRomInCache(romEntry.uriString) {
                it.copy(lastPlayedEpochMs = sessionStartMs)
            }
            if (RetroAchievementsClient.isLoggedIn() && romEntry.md5.isNotBlank()) {
                val sess = RetroAchievementsClient.lookupGameSession(romEntry.md5)
                if (sess != null) {
                    RetroAchievementsClient.startSession(sess.gameId, romEntry.md5, SpectrumPrefs.isRaHardcore())
                    raSessionState.value = sess
                    showStartupRaBannerState.value = true
                    delay(3500L)
                    showStartupRaBannerState.value = false
                }
            }
        }
    }

    private fun applyNativeConfig() {
        val cfg = SpectrumPrefs.coreConfigState.value
        val perGame = if (::romEntry.isInitialized) {
            SpectrumPrefs.getPerGameConfig(RomRepository.getRomStorageKey(romEntry))
        } else {
            PerGameSpectrumConfig()
        }
        val effectiveMuted = perGame.audioMuted ?: cfg.audioMuted
        val effectiveMasterVol = perGame.masterVolume ?: cfg.masterVolume
        val vol = if (effectiveMuted) 0f else effectiveMasterVol
        synchronized(coreLock) {
            if (corePtr == 0L) return
            NativeCore.setConfig(
                corePtr,
                activeSystem.sysId,
                activeSubmodel,
                perGame.jitMode ?: cfg.jitMode,
                perGame.cpuTurboMhz ?: cfg.cpuTurboMhz,
                perGame.joystickType ?: cfg.joystickType,
                perGame.borderMode ?: cfg.borderMode,
                perGame.paletteMode ?: cfg.paletteMode,
                perGame.videoFilter ?: cfg.videoFilter,
                if (perGame.ayEnabled ?: cfg.ayEnabled) 1 else 0,
                perGame.ayStereoMode ?: cfg.ayStereoMode,
                if (perGame.turbosoundEnabled ?: cfg.turbosoundEnabled) 1 else 0,
                if (perGame.covoxEnabled ?: cfg.covoxEnabled) 1 else 0,
                cfg.audioHighpassMode,
                cfg.audioInterpMode,
                cfg.beeperVolume,
                cfg.ayVolume,
                vol,
                if (cfg.dynamicRateControl) 1 else 0,
                if (perGame.tapeFastLoad ?: cfg.tapeFastLoad) 1 else 0,
                perGame.runAheadFrames ?: cfg.runAheadFrames,
                if (perGame.rewindEnabled ?: cfg.rewindEnabled) 1 else 0,
                cfg.biosDir.ifBlank {
                    StormSpectrumStorage.getBiosDir(this).also {
                        SpectrumPrefs.ensureEmbeddedBiosExtracted(this, it)
                    }.absolutePath
                },
            )
            val ffMult = if (fastForwardState.value) {
                cfg.fastForwardMultiplier.toInt().coerceIn(2, 6).toFloat()
            } else {
                1.0f
            }
            NativeCore.setUpscale(corePtr, cfg.resolutionScale.coerceIn(1, 4), 0)
            lastFastForwardMult = ffMult
            NativeCore.setFastForward(corePtr, ffMult)
        }
        NativeCore.audioPause(shouldMuteAudio())
    }

    private fun applyCheatsToCore(cheats: List<CheatItem>) {
        val hardcore = SpectrumPrefs.isRaHardcore()
        synchronized(coreLock) {
            if (corePtr == 0L) return
            NativeCore.cheatsClear(corePtr)
            if (!hardcore) {
                cheats.filter { it.enabled }.forEach { ch ->
                    NativeCore.cheatAdd(corePtr, ch.name, ch.code, true)
                }
            }
        }
    }

    private fun refreshTelemetryNow() {
        val raw = synchronized(coreLock) {
            if (corePtr != 0L) NativeCore.getCompilerStats(corePtr) else ""
        }
        if (raw.isNotBlank()) {
            NativeCore.parseCompilerStats(raw)?.let { compilerStatsState.value = it }
        }
    }

    private fun shouldMuteAudio(): Boolean {
        val cfg = SpectrumPrefs.coreConfigState.value
        val perGame = if (::romEntry.isInitialized) {
            SpectrumPrefs.getPerGameConfig(RomRepository.getRomStorageKey(romEntry))
        } else {
            PerGameSpectrumConfig()
        }
        val effectiveMuted = perGame.audioMuted ?: cfg.audioMuted
        return pausedState.value || effectiveMuted || rewindActiveFlag.get() || (fastForwardState.value && cfg.muteOnFastForward)
    }

    private fun applyFastForwardState(enabled: Boolean) {
        fastForwardState.value = enabled
        val mult = if (enabled) SpectrumPrefs.coreConfigState.value.fastForwardMultiplier.toInt().coerceIn(2, 6).toFloat() else 1.0f
        lastFastForwardMult = mult
        synchronized(coreLock) {
            if (corePtr != 0L) NativeCore.setFastForward(corePtr, mult)
        }
        NativeCore.audioPause(shouldMuteAudio())
    }

    private fun performRewindStep() {
        synchronized(coreLock) {
            if (corePtr != 0L) {
                NativeCore.flushRewindAudio(corePtr)
                NativeCore.rewindStep(corePtr)
            }
        }
    }

    private fun togglePause(pause: Boolean) {
        pausedState.value = pause
        NativeCore.audioPause(shouldMuteAudio())
    }

    private fun saveToSlot(slot: Int) {
        val f = RomRepository.getStateFile(this, romEntry, slot)
        f.parentFile?.mkdirs()
        val ok = synchronized(coreLock) {
            corePtr != 0L && NativeCore.saveState(corePtr, f.absolutePath)
        }
        if (ok) {
            saveSlotThumbnail(slot)
        }
        Toast.makeText(
            this,
            if (ok) getString(R.string.toast_state_saved, slot) else getString(R.string.toast_state_save_fail),
            Toast.LENGTH_SHORT,
        ).show()
    }

    private fun loadFromSlot(slot: Int) {
        if (SpectrumPrefs.isRaHardcore()) {
            Toast.makeText(this, getString(R.string.ra_hardcore_load_blocked), Toast.LENGTH_SHORT).show()
            return
        }
        val f = RomRepository.getStateFile(this, romEntry, slot)
        if (!f.isFile) {
            Toast.makeText(this, getString(R.string.toast_state_missing, slot), Toast.LENGTH_SHORT).show()
            return
        }
        val res = synchronized(coreLock) {
            if (corePtr != 0L) NativeCore.loadState(corePtr, f.absolutePath) else -1
        }
        Toast.makeText(
            this,
            if (res == 0) getString(R.string.toast_state_loaded, slot) else getString(R.string.toast_state_load_fail),
            Toast.LENGTH_SHORT,
        ).show()
    }

    private fun saveSlotThumbnail(slot: Int) {
        val dims = synchronized(coreLock) {
            if (corePtr != 0L) NativeCore.getVideoSize(corePtr) else intArrayOf(0, 0)
        }
        val w = dims.getOrNull(0) ?: 0
        val h = dims.getOrNull(1) ?: 0
        if (w <= 0 || h <= 0) return
        val pixels = IntArray(w * h)
        val ok = synchronized(coreLock) {
            corePtr != 0L && NativeCore.copyFrame(corePtr, pixels, w)
        }
        if (!ok) return
        val thumbFile = RomRepository.getStateThumbFile(this, romEntry, slot)
        ioScope.launch {
            runCatching {
                val bmp = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
                FileOutputStream(thumbFile).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 85, out) }
                bmp.recycle()
            }
        }
    }

    private fun captureScreenshot() {
        val dims = synchronized(coreLock) {
            if (corePtr != 0L) NativeCore.getVideoSize(corePtr) else intArrayOf(0, 0)
        }
        val w = dims.getOrNull(0) ?: 0
        val h = dims.getOrNull(1) ?: 0
        if (w <= 0 || h <= 0) return
        val pixels = IntArray(w * h)
        val ok = synchronized(coreLock) {
            corePtr != 0L && NativeCore.copyFrame(corePtr, pixels, w)
        }
        if (!ok) return
        ioScope.launch {
            val dir = RomRepository.getScreenshotDir(this@EmulatorActivity).apply { mkdirs() }
            val safeName = romEntry.cleanTitleBeforeYear.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val file = java.io.File(dir, "${safeName}_${System.currentTimeMillis()}.png")
            val saved = runCatching {
                val bmp = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
                FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
                bmp.recycle()
                true
            }.getOrDefault(false)
            withContext(Dispatchers.Main) {
                Toast.makeText(
                    this@EmulatorActivity,
                    if (saved) getString(R.string.toast_screenshot_saved, file.name) else getString(R.string.toast_screenshot_fail),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    private fun stepEmulationFrame() {
        val ff = fastForwardState.value
        val steps = if (ff) SpectrumPrefs.coreConfigState.value.fastForwardMultiplier.toInt().coerceIn(2, 6) else 1
        val effMult = if (ff) steps.toFloat() else 1.0f
        synchronized(coreLock) {
            if (corePtr == 0L) return
            if (effMult != lastFastForwardMult) {
                lastFastForwardMult = effMult
                NativeCore.setFastForward(corePtr, effMult)
            }
            for (i in 0 until steps) {
                NativeCore.runFrame(corePtr)
            }
            val dims = NativeCore.getVideoSize(corePtr)
            if (dims.size >= 2 && dims[0] > 0 && dims[1] > 0) {
                if (dims[0] != videoWidthState.intValue) videoWidthState.intValue = dims[0]
                if (dims[1] != videoHeightState.intValue) videoHeightState.intValue = dims[1]
            }
            schemePollFrames += steps
            if (schemePollFrames >= 30) {
                schemePollFrames = 0
                val detected = NativeCore.getDetectedControlScheme(corePtr)
                if (detected != detectedCoreSchemeState.intValue) {
                    detectedCoreSchemeState.intValue = detected
                }
            }
        }
    }

    private fun activeFilterMode(): Int {
        val cfg = SpectrumPrefs.coreConfigState.value
        val perGame = if (::romEntry.isInitialized) {
            SpectrumPrefs.getPerGameConfig(RomRepository.getRomStorageKey(romEntry))
        } else {
            PerGameSpectrumConfig()
        }
        return perGame.videoFilter ?: cfg.videoFilter
    }

    private fun resolveActiveViewport(surfaceW: Int, surfaceH: Int, isOpenGl: Boolean): IntArray {
        val sw = surfaceW.coerceAtLeast(1)
        val sh = surfaceH.coerceAtLeast(1)
        val cachedRect = activeVpRect
        val rect = if (sw == activeContainerW && sh == activeContainerH && cachedRect != null && cachedRect.width > 1f && cachedRect.height > 1f) {
            cachedRect
        } else {
            val snap = activeViewportSnapshot
            if (snap != null) {
                val prof = SpectrumPrefs.getOverlayProfile(snap.system)
                val cfg = if (sw > sh) prof.landscapeScreen else prof.portraitScreen
                computeGameViewportRect(
                    containerW = sw,
                    containerH = sh,
                    system = snap.system,
                    skinId = snap.skinId,
                    aspectMode = snap.aspectMode,
                    nativeW = videoWidthState.intValue.coerceAtLeast(snap.nativeW),
                    nativeH = videoHeightState.intValue.coerceAtLeast(snap.nativeH),
                    customScreen = cfg,
                    safeLeftPx = snap.safeLeftPx,
                    safeTopPx = snap.safeTopPx,
                    safeRightPx = snap.safeRightPx,
                    safeBottomPx = snap.safeBottomPx,
                    controlsVisible = snap.controlsVisible,
                    hotkeysVisible = snap.hotkeysVisible,
                )
            } else {
                return intArrayOf(0, 0, sw, sh)
            }
        }
        val left = rect.left.toInt().coerceIn(0, (sw - 1).coerceAtLeast(0))
        val right = rect.right.toInt().coerceIn(left + 1, sw)
        val top = rect.top.toInt().coerceIn(0, (sh - 1).coerceAtLeast(0))
        val bottom = rect.bottom.toInt().coerceIn(top + 1, sh)
        val vpW = (right - left).coerceAtLeast(1)
        val vpH = (bottom - top).coerceAtLeast(1)
        val vpY = if (isOpenGl) (sh - bottom).coerceIn(0, (sh - vpH).coerceAtLeast(0)) else top
        return intArrayOf(left, vpY, vpW, vpH)
    }

    private fun requestVideoRender() {
        runCatching { glView?.requestRender() }
    }

    private fun fallbackVulkanToGles() {
        runningFlag.set(false)
        if (vulkanReady.getAndSet(false)) {
            runCatching { NativeCore.vkDestroy() }
        }
        runOnUiThread {
            if (useVulkanState.value) {
                useVulkanState.value = false
                Toast.makeText(this, getString(R.string.toast_vulkan_fallback_gles), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun createGlSurfaceView(): GLSurfaceView = GLSurfaceView(this).apply {
        setEGLContextClientVersion(3)
        preserveEGLContextOnPause = true
        setRenderer(object : GLSurfaceView.Renderer {
            private var framesCount = 0
            private var lastFpsMs = System.currentTimeMillis()
            private var nextFrameNs = System.nanoTime()

            override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
                val glesCache = java.io.File(cacheDir, "gles_pipeline").apply { mkdirs() }.absolutePath
                NativeCore.glesSetCacheDir(glesCache)
                NativeCore.glesInit(shaderSource)
                nextFrameNs = System.nanoTime()
            }

            override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
                glSurfaceW = width.coerceAtLeast(1)
                glSurfaceH = height.coerceAtLeast(1)
                NativeCore.glesResize(glSurfaceW, glSurfaceH)
                requestVideoRender()
            }

            override fun onDrawFrame(gl: GL10?) {
                if (!pausedState.value && !showBootSplashState.value) {
                    stepEmulationFrame()
                }
                val mode = activeFilterMode()
                val linear = mode != NativeCore.FILTER_NEAREST
                val vp = resolveActiveViewport(glSurfaceW, glSurfaceH, isOpenGl = true)
                synchronized(coreLock) {
                    if (corePtr != 0L) {
                        NativeCore.glesRender(corePtr, vp[0], vp[1], vp[2], vp[3], linear, mode)
                    }
                }
                framesCount++
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastFpsMs >= 1000L) {
                    fpsState.intValue = framesCount
                    framesCount = 0
                    lastFpsMs = nowMs
                }
                nextFrameNs += FRAME_DURATION_NS
                val wait = nextFrameNs - System.nanoTime()
                if (wait > 0 && !fastForwardState.value) {
                    LockSupport.parkNanos(wait)
                } else if (wait < -FRAME_DURATION_NS * 3) {
                    nextFrameNs = System.nanoTime()
                }
            }
        })
        renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
    }

    private fun createVulkanSurfaceView(): SurfaceView = SurfaceView(this).apply {
        holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                vkSurfaceRef = holder.surface
                val frame = holder.surfaceFrame
                if (frame != null && frame.width() > 0 && frame.height() > 0) {
                    vkSurfaceWidth = frame.width()
                    vkSurfaceHeight = frame.height()
                    startVulkanRenderLoop(holder.surface)
                }
            }

            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                vkSurfaceWidth = width.coerceAtLeast(1)
                vkSurfaceHeight = height.coerceAtLeast(1)
                if (!vulkanReady.get() && useVulkanState.value && width > 0 && height > 0) {
                    vkSurfaceRef = holder.surface
                    startVulkanRenderLoop(holder.surface)
                } else if (vulkanReady.get()) {
                    NativeCore.vkResize(vkSurfaceWidth, vkSurfaceHeight)
                }
            }

            override fun surfaceDestroyed(holder: SurfaceHolder) {
                stopVulkanRenderLoop()
                vkSurfaceRef = null
            }
        })
    }

    private fun startVulkanRenderLoop(surface: Surface) {
        stopVulkanRenderLoop()
        runningFlag.set(true)
        val rawDriver = SpectrumPrefs.coreConfigState.value.customVulkanDriverPath.trim()
        val resolvedDriver = if (rawDriver.isNotBlank() && java.io.File(rawDriver).isFile) rawDriver else ""
        val vkCacheDir = java.io.File(cacheDir, "vulkan_pipeline").apply { mkdirs() }.absolutePath
        val ok = NativeCore.vkInitWithCache(surface, resolvedDriver, vkCacheDir, applicationInfo.nativeLibraryDir)
        if (!ok) {
            fallbackVulkanToGles()
            return
        }
        vulkanReady.set(true)
        NativeCore.vkResize(vkSurfaceWidth.coerceAtLeast(1), vkSurfaceHeight.coerceAtLeast(1))
        vulkanThread = Thread({
            var framesCount = 0
            var lastFpsMs = System.currentTimeMillis()
            var nextFrameNs = System.nanoTime()
            var consecutiveVkFailures = 0
            while (runningFlag.get() && vulkanReady.get()) {
                if (!pausedState.value && !showBootSplashState.value) {
                    stepEmulationFrame()
                }
                val mode = activeFilterMode()
                val linear = mode != NativeCore.FILTER_NEAREST
                val vp = resolveActiveViewport(vkSurfaceWidth, vkSurfaceHeight, isOpenGl = false)
                var rendered = true
                synchronized(coreLock) {
                    if (corePtr != 0L) {
                        rendered = NativeCore.vkRender(corePtr, vp[0], vp[1], vp[2], vp[3], linear, mode)
                    }
                }
                if (!rendered) {
                    consecutiveVkFailures++
                    if (consecutiveVkFailures >= 20) {
                        fallbackVulkanToGles()
                        break
                    }
                } else {
                    consecutiveVkFailures = 0
                }
                framesCount++
                val nowMs = System.currentTimeMillis()
                if (nowMs - lastFpsMs >= 1000L) {
                    fpsState.intValue = framesCount
                    framesCount = 0
                    lastFpsMs = nowMs
                }
                nextFrameNs += FRAME_DURATION_NS
                val wait = nextFrameNs - System.nanoTime()
                if (wait > 0 && !fastForwardState.value) {
                    LockSupport.parkNanos(wait)
                } else if (wait < -FRAME_DURATION_NS * 3) {
                    nextFrameNs = System.nanoTime()
                }
            }
        }, "StormSpectrumVulkanLoop").apply { start() }
    }

    private fun stopVulkanRenderLoop() {
        runningFlag.set(false)
        runCatching { vulkanThread?.join(500) }
        vulkanThread = null
        if (vulkanReady.getAndSet(false)) {
            NativeCore.vkDestroy()
        }
    }

    private fun applyPostProcessParams() {
        val c = SpectrumPrefs.coreConfigState.value
        runCatching {
            NativeCore.setPostProcessParams(c.fsrEnabled, c.fsrQualityMode, c.fsrSharpness, c.frameGenEnabled, c.depth3dMode, c.depth3dStrength)
        }
    }

    private fun pushCombinedJoystick() {
        val ptr = corePtr
        if (ptr == 0L) return
        val physMask = gamepadJoyMask or dpadJoyMask
        val mode = currentEffectiveJoyMode
        val scheme = if (mode == SpectrumJoystickMode.AUTO) {
            currentResolvedScheme
        } else {
            SpectrumGameControlDb.schemeForMode(mode) ?: currentResolvedScheme
        }

        val physKempston = if (mode == SpectrumJoystickMode.KEMPSTON) {
            physMask
        } else if (scheme.useKempston) {
            var m = physMask and (NativeCore.JOY_UP or NativeCore.JOY_DOWN or NativeCore.JOY_LEFT or NativeCore.JOY_RIGHT or NativeCore.JOY_FIRE1)
            if ((physMask and NativeCore.JOY_FIRE2) != 0) {
                m = m or NativeCore.JOY_FIRE2
            }
            m
        } else {
            0
        }

        val desiredVkeys = buildSet {
            if (mode != SpectrumJoystickMode.KEMPSTON) {
                if ((physMask and NativeCore.JOY_LEFT) != 0 && scheme.leftVkey != 0) add(scheme.leftVkey)
                if ((physMask and NativeCore.JOY_RIGHT) != 0 && scheme.rightVkey != 0) add(scheme.rightVkey)
                if ((physMask and NativeCore.JOY_UP) != 0 && scheme.upVkey != 0) add(scheme.upVkey)
                if ((physMask and NativeCore.JOY_DOWN) != 0 && scheme.downVkey != 0) add(scheme.downVkey)
                if ((physMask and NativeCore.JOY_FIRE1) != 0 && scheme.fire1Vkey != 0) add(scheme.fire1Vkey)
                if ((physMask and NativeCore.JOY_FIRE2) != 0 && scheme.fire2Vkey != 0) add(scheme.fire2Vkey)
            }
        }

        synchronized(coreLock) {
            if (corePtr == 0L) return
            NativeCore.setJoystick(corePtr, 0, touchJoyMask or physKempston)
            for (vk in activePhysicalMappedVkeys) {
                if (vk !in desiredVkeys) NativeCore.setKey(corePtr, vk, false)
            }
            for (vk in desiredVkeys) {
                if (vk !in activePhysicalMappedVkeys) NativeCore.setKey(corePtr, vk, true)
            }
            activePhysicalMappedVkeys.clear()
            activePhysicalMappedVkeys.addAll(desiredVkeys)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        val down = event.action == KeyEvent.ACTION_DOWN
        if (event.action == KeyEvent.ACTION_DOWN || event.action == KeyEvent.ACTION_UP) {
            if (code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_BUTTON_MODE) {
                if (down && event.repeatCount == 0) togglePause(!pausedState.value)
                return true
            }
            for (action in PhysicalAction.entries) {
                if (SpectrumPrefs.getKeyCodeForAction(action) == code) {
                    if (action.coreJoyMask != 0) {
                        gamepadJoyMask = if (down) (gamepadJoyMask or action.coreJoyMask) else (gamepadJoyMask and action.coreJoyMask.inv())
                        pushCombinedJoystick()
                        return true
                    } else if (down) {
                        if (event.repeatCount > 0) {
                            if (action == PhysicalAction.ENTER && corePtr != 0L) NativeCore.setKey(corePtr, NativeCore.VKEY_ENTER, true)
                            if (action == PhysicalAction.SPACE && corePtr != 0L) NativeCore.setKey(corePtr, NativeCore.VKEY_SPACE, true)
                            return true
                        }
                        val ffModeHold = SpectrumPrefs.coreConfigState.value.fastForwardMode.equals("hold", ignoreCase = true)
                        when (action) {
                            PhysicalAction.ENTER -> if (corePtr != 0L) NativeCore.setKey(corePtr, NativeCore.VKEY_ENTER, true)
                            PhysicalAction.SPACE -> if (corePtr != 0L) NativeCore.setKey(corePtr, NativeCore.VKEY_SPACE, true)
                            PhysicalAction.KEYBOARD -> keyboardVisibleState.value = !keyboardVisibleState.value
                            PhysicalAction.TAPE_TOGGLE -> {
                                togglePause(true)
                                showTapeDeckState.value = true
                            }
                            PhysicalAction.FAST_FORWARD -> applyFastForwardState(if (ffModeHold) true else !fastForwardState.value)
                            PhysicalAction.HOLD_FAST_FORWARD -> applyFastForwardState(true)
                            PhysicalAction.OPEN_MENU -> togglePause(!pausedState.value)
                            PhysicalAction.REWIND -> {
                                rewindActiveFlag.set(true)
                                if (corePtr != 0L) NativeCore.setRewindActive(corePtr, true)
                                NativeCore.audioPause(shouldMuteAudio())
                                performRewindStep()
                            }
                            PhysicalAction.QUICK_SAVE -> saveToSlot(SpectrumPrefs.getActiveQuickSlot())
                            PhysicalAction.QUICK_LOAD -> loadFromSlot(SpectrumPrefs.getActiveQuickSlot())
                            else -> Unit
                        }
                        return true
                    } else if (!down) {
                        if (action == PhysicalAction.ENTER && corePtr != 0L) NativeCore.setKey(corePtr, NativeCore.VKEY_ENTER, false)
                        if (action == PhysicalAction.SPACE && corePtr != 0L) NativeCore.setKey(corePtr, NativeCore.VKEY_SPACE, false)
                        if (action == PhysicalAction.HOLD_FAST_FORWARD) applyFastForwardState(false)
                        if (action == PhysicalAction.FAST_FORWARD && SpectrumPrefs.coreConfigState.value.fastForwardMode.equals("hold", ignoreCase = true)) {
                            applyFastForwardState(false)
                        }
                        if (action == PhysicalAction.REWIND) {
                            rewindActiveFlag.set(false)
                            if (corePtr != 0L) NativeCore.setRewindActive(corePtr, false)
                            NativeCore.audioPause(shouldMuteAudio())
                        }
                        return true
                    }
                }
            }
            val directVkey = mapAndroidKeyToVkey(code)
            if (directVkey != 0 && corePtr != 0L && !pausedState.value) {
                NativeCore.setKey(corePtr, directVkey, down)
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if ((event.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK &&
            event.action == MotionEvent.ACTION_MOVE
        ) {
            val x = event.getAxisValue(MotionEvent.AXIS_X)
            val y = event.getAxisValue(MotionEvent.AXIS_Y)
            val hx = event.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hy = event.getAxisValue(MotionEvent.AXIS_HAT_Y)
            var mask = 0
            if (x < -0.35f || hx < -0.5f) mask = mask or NativeCore.JOY_LEFT
            if (x > 0.35f || hx > 0.5f) mask = mask or NativeCore.JOY_RIGHT
            if (y < -0.35f || hy < -0.5f) mask = mask or NativeCore.JOY_UP
            if (y > 0.35f || hy > 0.5f) mask = mask or NativeCore.JOY_DOWN
            if (abs(x) < 0.2f && abs(hx) < 0.2f && abs(y) < 0.2f && abs(hy) < 0.2f) mask = 0
            dpadJoyMask = mask
            pushCombinedJoystick()
            return true
        }
        return super.onGenericMotionEvent(event)
    }

    private fun mapAndroidKeyToVkey(code: Int): Int = when (code) {
        KeyEvent.KEYCODE_0 -> NativeCore.VKEY_0
        KeyEvent.KEYCODE_1 -> NativeCore.VKEY_1
        KeyEvent.KEYCODE_2 -> NativeCore.VKEY_2
        KeyEvent.KEYCODE_3 -> NativeCore.VKEY_3
        KeyEvent.KEYCODE_4 -> NativeCore.VKEY_4
        KeyEvent.KEYCODE_5 -> NativeCore.VKEY_5
        KeyEvent.KEYCODE_6 -> NativeCore.VKEY_6
        KeyEvent.KEYCODE_7 -> NativeCore.VKEY_7
        KeyEvent.KEYCODE_8 -> NativeCore.VKEY_8
        KeyEvent.KEYCODE_9 -> NativeCore.VKEY_9
        KeyEvent.KEYCODE_A -> NativeCore.VKEY_A
        KeyEvent.KEYCODE_B -> NativeCore.VKEY_B
        KeyEvent.KEYCODE_C -> NativeCore.VKEY_C
        KeyEvent.KEYCODE_D -> NativeCore.VKEY_D
        KeyEvent.KEYCODE_E -> NativeCore.VKEY_E
        KeyEvent.KEYCODE_F -> NativeCore.VKEY_F
        KeyEvent.KEYCODE_G -> NativeCore.VKEY_G
        KeyEvent.KEYCODE_H -> NativeCore.VKEY_H
        KeyEvent.KEYCODE_I -> NativeCore.VKEY_I
        KeyEvent.KEYCODE_J -> NativeCore.VKEY_J
        KeyEvent.KEYCODE_K -> NativeCore.VKEY_K
        KeyEvent.KEYCODE_L -> NativeCore.VKEY_L
        KeyEvent.KEYCODE_M -> NativeCore.VKEY_M
        KeyEvent.KEYCODE_N -> NativeCore.VKEY_N
        KeyEvent.KEYCODE_O -> NativeCore.VKEY_O
        KeyEvent.KEYCODE_P -> NativeCore.VKEY_P
        KeyEvent.KEYCODE_Q -> NativeCore.VKEY_Q
        KeyEvent.KEYCODE_R -> NativeCore.VKEY_R
        KeyEvent.KEYCODE_S -> NativeCore.VKEY_S
        KeyEvent.KEYCODE_T -> NativeCore.VKEY_T
        KeyEvent.KEYCODE_U -> NativeCore.VKEY_U
        KeyEvent.KEYCODE_V -> NativeCore.VKEY_V
        KeyEvent.KEYCODE_W -> NativeCore.VKEY_W
        KeyEvent.KEYCODE_X -> NativeCore.VKEY_X
        KeyEvent.KEYCODE_Y -> NativeCore.VKEY_Y
        KeyEvent.KEYCODE_Z -> NativeCore.VKEY_Z
        KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> NativeCore.VKEY_CAPS_SHIFT
        KeyEvent.KEYCODE_ALT_LEFT, KeyEvent.KEYCODE_ALT_RIGHT -> NativeCore.VKEY_SYMBOL_SHIFT
        KeyEvent.KEYCODE_ENTER -> NativeCore.VKEY_ENTER
        KeyEvent.KEYCODE_SPACE -> NativeCore.VKEY_SPACE
        KeyEvent.KEYCODE_DEL -> NativeCore.VKEY_BACKSPACE
        KeyEvent.KEYCODE_ESCAPE -> NativeCore.VKEY_BREAK
        KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT -> NativeCore.VKEY_CTRL
        KeyEvent.KEYCODE_TAB -> NativeCore.VKEY_TAB
        KeyEvent.KEYCODE_DPAD_UP -> NativeCore.VKEY_UP
        KeyEvent.KEYCODE_DPAD_DOWN -> NativeCore.VKEY_DOWN
        KeyEvent.KEYCODE_DPAD_LEFT -> NativeCore.VKEY_LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> NativeCore.VKEY_RIGHT
        KeyEvent.KEYCODE_COMMA -> NativeCore.VKEY_COMMA
        KeyEvent.KEYCODE_PERIOD -> NativeCore.VKEY_PERIOD
        KeyEvent.KEYCODE_SLASH -> NativeCore.VKEY_SLASH
        KeyEvent.KEYCODE_SEMICOLON -> NativeCore.VKEY_SEMICOLON
        KeyEvent.KEYCODE_APOSTROPHE -> NativeCore.VKEY_QUOTE
        KeyEvent.KEYCODE_MINUS -> NativeCore.VKEY_MINUS
        KeyEvent.KEYCODE_EQUALS -> NativeCore.VKEY_EQUAL
        KeyEvent.KEYCODE_LEFT_BRACKET -> NativeCore.VKEY_LBRACKET
        KeyEvent.KEYCODE_RIGHT_BRACKET -> NativeCore.VKEY_RBRACKET
        KeyEvent.KEYCODE_BACKSLASH -> NativeCore.VKEY_BACKSLASH
        KeyEvent.KEYCODE_F1 -> NativeCore.VKEY_F1
        KeyEvent.KEYCODE_F2 -> NativeCore.VKEY_F2
        KeyEvent.KEYCODE_F3 -> NativeCore.VKEY_F3
        KeyEvent.KEYCODE_F4 -> NativeCore.VKEY_F4
        KeyEvent.KEYCODE_F5 -> NativeCore.VKEY_F5
        else -> 0
    }

    override fun onResume() {
        super.onResume()
        AppThemeManager.applyImmersiveFullscreen(this)
        glView?.onResume()
        NativeCore.audioPause(shouldMuteAudio())
        applyNativeConfig()
        applyPostProcessParams()
        val overlayResume = SpectrumPrefs.getOverlayProfile(activeSystem)
        NativeCore.setLibrashaderPreset(overlayResume.retroArchShaderPath)
        requestVideoRender()
    }

    override fun onPause() {
        super.onPause()
        glView?.onPause()
        NativeCore.audioPause(true)
        if (sessionStartMs > 0L) {
            val deltaSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceAtLeast(0L)
            sessionStartMs = System.currentTimeMillis()
            if (deltaSec > 0L) {
                RomRepository.updateRomInCache(romEntry.uriString) {
                    it.copy(totalPlaySeconds = it.totalPlaySeconds + deltaSec)
                }
            }
        }
    }

    override fun onDestroy() {
        inputDeviceListener?.let { listener ->
            runCatching { inputManagerRef?.unregisterInputDeviceListener(listener) }
        }
        inputDeviceListener = null
        inputManagerRef = null
        telemetryJob?.cancel()
        stopVulkanRenderLoop()
        NativeCore.audioStop()
        NativeCore.glesDestroy()
        synchronized(coreLock) {
            if (corePtr != 0L) {
                NativeCore.unload(corePtr)
                NativeCore.destroy(corePtr)
                corePtr = 0L
            }
        }
        ioScope.cancel()
        super.onDestroy()
    }
}
