package com.stormspectrum.emulator.ui.emulator

import android.content.Context
import android.content.Intent
import android.hardware.input.InputManager
import android.opengl.GLSurfaceView
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Choreographer
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import android.view.SurfaceView
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.data.ResolvedControlScheme
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.ShaderRepository
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.PerGameSpectrumConfig
import com.stormspectrum.emulator.model.PhysicalAction
import com.stormspectrum.emulator.model.SpectrumBackAction
import com.stormspectrum.emulator.model.SpectrumBackNavigation
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.netplay.StormInternetRelayClient
import com.stormspectrum.emulator.ui.common.isSoftwareKeyboardVisible
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.ui.ra.RaActiveLeaderboardData
import com.stormspectrum.emulator.ui.ra.RaMeasuredProgress
import com.stormspectrum.emulator.ui.ra.RaUnlockToastData
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.stormgames.spectrum.CompilerStats
import ru.stormgames.spectrum.NativeCore
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.locks.ReentrantReadWriteLock

internal data class ViewportSnapshot(
    val system: SpectrumSystem,
    val skinId: SpectrumSkinId,
    val aspectMode: Int,
    val nativeW: Int,
    val nativeH: Int,
    val safeLeftPx: Float,
    val safeTopPx: Float,
    val safeRightPx: Float,
    val safeBottomPx: Float,
)

class EmulatorActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ROM_JSON = "extra_rom_json"

        fun createIntent(context: Context, rom: RomEntry): Intent {
            val ser = Json { encodeDefaults = true; ignoreUnknownKeys = true }
            return Intent(context, EmulatorActivity::class.java).apply {
                putExtra(EXTRA_ROM_JSON, ser.encodeToString(rom))
            }
        }
    }

    internal val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val safeExHandler = CoroutineExceptionHandler { _, _ -> }
    internal val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + safeExHandler)
    internal val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + safeExHandler)
    internal val framePacer = EmulatorFramePacer()
    internal val rewindSpeedStepper = RewindSpeedStepper()
    internal val playerPortRouter = PlayerPortRouter()
    internal var mainChoreographer: Choreographer? = null

    internal var corePtr: Long = 0L
    internal lateinit var romEntry: RomEntry
    internal var activeSystem: SpectrumSystem = SpectrumSystem.ZX_SPECTRUM
    internal var activeSubmodel: Int = NativeCore.MODEL_SPEC_128K
    internal var shaderSource: String = ""

    internal var glView: GLSurfaceView? = null
    internal var vkView: SurfaceView? = null
    internal val useVulkanState = mutableStateOf(false)

    // USER BUG 2 FIX: Strictly decoupled pause menu visibility vs Tape Deck modal visibility!
    internal val showPauseMenuState = mutableStateOf(false)
    internal val showTapeDeckState = mutableStateOf(false)
    internal val fastForwardState = mutableStateOf(false)
    internal val rewindActiveState = mutableStateOf(false)
    internal val isGamepadConnectedState = mutableStateOf(false)
    internal val connectedGamepadsState = mutableStateOf<List<ConnectedGamepadInfo>>(emptyList())
    internal val showMultiplayerDialogState = mutableStateOf(false)
    internal val netplayRelayClient = StormInternetRelayClient(defaultEmulator = "SPECTRUM")
    private var inputManagerRef: InputManager? = null
    private var inputDeviceListener: InputManager.InputDeviceListener? = null
    internal val keyboardVisibleState = mutableStateOf(false)
    internal val showSkinsDialogState = mutableStateOf(false)
    internal val showOverlayDialogState = mutableStateOf(false)
    internal val showMagicStudioState = mutableStateOf(false)
    internal val showBootSplashState = mutableStateOf(false)
    internal val detectedCoreSchemeState = mutableIntStateOf(SpectrumGameControlDb.CORE_SCHEME_NONE)
    internal val compilerStatsState = mutableStateOf(CompilerStats(3, false, 0L, 0L, 0L, 0L, 0L, 3.5f))
    internal val videoWidthState = mutableIntStateOf(320)
    internal val videoHeightState = mutableIntStateOf(240)
    internal val fpsState = mutableIntStateOf(50)
    internal val frameTimeMsState = mutableFloatStateOf(20.0f)
    internal val toastMessageState = mutableStateOf<String?>(null)
    private var toastClearJob: Job? = null

    internal val raSessionState = mutableStateOf<RaGameSession?>(null)
    internal val raUnlockToastState = mutableStateOf<RaUnlockToastData?>(null)
    internal val showStartupRaBannerState = mutableStateOf(false)
    internal val raPrimedIdsState = mutableStateOf<Set<Int>>(emptySet())
    internal val raMeasuredState = mutableStateOf<Map<Int, RaMeasuredProgress>>(emptyMap())
    internal val raActiveLbState = mutableStateOf<RaActiveLeaderboardData?>(null)
    internal val showRaLoginDialogState = mutableStateOf(false)
    internal val showHardcoreConfirmState = mutableStateOf(false)

    internal val coreLock = Any()
    internal val vkLifecycleLock = Any()
    internal val coreLifecycleLock = ReentrantReadWriteLock()
    internal val runningFlag = AtomicBoolean(false)
    internal val rewindActiveFlag = AtomicBoolean(false)
    @Volatile internal var lastFastForwardMult = 1.0f
    internal val vulkanReady = AtomicBoolean(false)
    internal var vulkanThread: Thread? = null
    internal var vkSurfaceRef: Surface? = null
    internal var vkSurfaceWidth = 1
    internal var vkSurfaceHeight = 1
    @Volatile internal var activityResumed = false
    @Volatile internal var lastActiveVkDriverPath: String = ""

    @Volatile internal var touchJoyMask = 0
    @Volatile internal var gamepadJoyMask = 0
    @Volatile internal var dpadJoyMask = 0
    @Volatile internal var lastVirtualDpadBits = 0
    @Volatile internal var gamepadP2JoyMask = 0
    @Volatile internal var dpadP2JoyMask = 0
    @Volatile internal var lastVirtualDpadP2Bits = 0
    @Volatile internal var currentEffectiveJoyMode = SpectrumJoystickMode.AUTO
    @Volatile internal var currentResolvedScheme: ResolvedControlScheme = SpectrumGameControlDb.resolveForGame(
        title = "",
        system = SpectrumSystem.ZX_SPECTRUM,
        detectedCoreScheme = 0,
        userMode = SpectrumJoystickMode.AUTO,
    )
    internal val activePhysicalMappedVkeys = mutableSetOf<Int>()
    internal val activePhysicalP2Vkeys = mutableSetOf<Int>()
    internal val cachedPhysicalBindings = IntArray(PhysicalAction.entries.size)
    internal val cachedP2Bindings = IntArray(PhysicalAction.entries.size)
    internal val activeAxisHotkeys = BooleanArray(PhysicalAction.entries.size)
    internal val activeAxisHotkeysP2 = BooleanArray(PhysicalAction.entries.size)
    internal var schemePollFrames = 0

    @Volatile internal var glSurfaceW = 1
    @Volatile internal var glSurfaceH = 1
    @Volatile internal var activeContainerW = 0
    @Volatile internal var activeContainerH = 0
    @Volatile internal var activeVpRect: Rect? = null
    @Volatile internal var activeViewportSnapshot: ViewportSnapshot? = null

    internal var sessionStartMs = 0L
    private var vibrator: Vibrator? = null
    private var telemetryJob: Job? = null
    private var autoSaveJob: Job? = null

    internal fun isRomInitialized(): Boolean = ::romEntry.isInitialized

    internal fun isCorePaused(): Boolean =
        showPauseMenuState.value || showTapeDeckState.value || showBootSplashState.value

    internal fun shouldMuteAudio(): Boolean {
        val cfg = SpectrumPrefs.coreConfigState.value
        val perGame = if (isRomInitialized()) {
            SpectrumPrefs.getPerGameConfig(RomRepository.getRomStorageKey(romEntry))
        } else {
            PerGameSpectrumConfig()
        }
        val effectiveMuted = perGame.audioMuted ?: cfg.audioMuted
        return isCorePaused() || effectiveMuted || rewindActiveFlag.get() || (fastForwardState.value && cfg.muteOnFastForward)
    }

    internal fun refreshPhysicalBindingsCache() {
        playerPortRouter.playersSwapped = SpectrumPrefs.coreConfigState.value.swapPlayers
        for (action in PhysicalAction.entries) {
            cachedPhysicalBindings[action.ordinal] = SpectrumPrefs.getKeyCodeForAction(action)
            cachedP2Bindings[action.ordinal] = SpectrumPrefs.getP2KeyCodeForAction(action)
        }
    }

    internal fun clearAxisHotkeyState() {
        activeAxisHotkeys.fill(false)
        activeAxisHotkeysP2.fill(false)
        dpadJoyMask = 0
        lastVirtualDpadBits = 0
        dpadP2JoyMask = 0
        lastVirtualDpadP2Bits = 0
        pushCombinedJoystick()
    }

    internal fun handleBackNavigation() {
        val action = SpectrumBackNavigation.resolve(
            tapeDeckOpen = showTapeDeckState.value,
            hardcoreConfirmOpen = showHardcoreConfirmState.value,
            raLoginOpen = showRaLoginDialogState.value,
            magicStudioOpen = showMagicStudioState.value,
            overlayDialogOpen = showOverlayDialogState.value,
            skinsDialogOpen = showSkinsDialogState.value,
            keyboardOpen = keyboardVisibleState.value,
            pauseMenuOpen = showPauseMenuState.value,
            multiplayerOpen = showMultiplayerDialogState.value,
        )
        when (action) {
            SpectrumBackAction.CLOSE_TAPE_DECK -> closeTapeDeckOnly()
            SpectrumBackAction.DISMISS_MULTIPLAYER_DIALOG -> showMultiplayerDialogState.value = false
            SpectrumBackAction.DISMISS_HARDCORE_CONFIRM -> showHardcoreConfirmState.value = false
            SpectrumBackAction.DISMISS_RA_LOGIN -> showRaLoginDialogState.value = false
            SpectrumBackAction.DISMISS_MAGIC_STUDIO -> showMagicStudioState.value = false
            SpectrumBackAction.DISMISS_OVERLAY_DIALOG -> showOverlayDialogState.value = false
            SpectrumBackAction.DISMISS_SKINS_DIALOG -> showSkinsDialogState.value = false
            SpectrumBackAction.CLOSE_KEYBOARD -> keyboardVisibleState.value = false
            SpectrumBackAction.RESUME_GAMEPLAY -> togglePauseMenu(false)
            SpectrumBackAction.OPEN_PAUSE_MENU -> togglePauseMenu(true)
        }
    }

    internal fun togglePauseMenu(show: Boolean) {
        showPauseMenuState.value = show
        if (show) {
            setRewindHold(false)
            clearAxisHotkeyState()
        } else {
            refreshPhysicalBindingsCache()
        }
        NativeCore.audioPause(shouldMuteAudio())
    }

    /**
     * USER BUG 2 FIX: Pauses core + audio cleanly and opens ONLY TapeDeckDialog
     * without ever modifying showPauseMenuState.
     */
    internal fun openTapeDeckOnly() {
        setRewindHold(false)
        clearAxisHotkeyState()
        showTapeDeckState.value = true
        NativeCore.audioPause(shouldMuteAudio())
    }

    internal fun closeTapeDeckOnly() {
        showTapeDeckState.value = false
        refreshPhysicalBindingsCache()
        NativeCore.audioPause(shouldMuteAudio())
    }

    internal fun showTopToast(msg: String) {
        toastClearJob?.cancel()
        toastMessageState.value = msg
        toastClearJob = uiScope.launch {
            delay(2100L)
            toastMessageState.value = null
        }
    }

    internal fun safeSetKey(vkey: Int, pressed: Boolean) {
        val readLock = coreLifecycleLock.readLock()
        readLock.lock()
        try {
            if (corePtr != 0L) NativeCore.setKey(corePtr, vkey, pressed)
        } finally {
            readLock.unlock()
        }
    }

    internal fun safeTypeText(text: String) {
        val readLock = coreLifecycleLock.readLock()
        readLock.lock()
        try {
            if (corePtr != 0L) NativeCore.typeText(corePtr, text)
        } finally {
            readLock.unlock()
        }
    }

    internal fun safeSetMouse(dx: Int, dy: Int, buttons: Int) {
        val readLock = coreLifecycleLock.readLock()
        readLock.lock()
        try {
            if (corePtr != 0L) NativeCore.setMouse(corePtr, dx, dy, buttons)
        } finally {
            readLock.unlock()
        }
    }

    internal fun safeSetRewindActive(active: Boolean) {
        val readLock = coreLifecycleLock.readLock()
        readLock.lock()
        try {
            if (corePtr != 0L) NativeCore.setRewindActive(corePtr, active)
        } finally {
            readLock.unlock()
        }
    }

    internal fun activeFilterMode(): Int {
        val cfg = SpectrumPrefs.coreConfigState.value
        val perGame = if (isRomInitialized()) {
            SpectrumPrefs.getPerGameConfig(RomRepository.getRomStorageKey(romEntry))
        } else {
            PerGameSpectrumConfig()
        }
        return perGame.videoFilter ?: cfg.videoFilter
    }

    internal fun requestVideoRender() {
        runCatching { glView?.requestRender() }
    }

    internal fun applyPostProcessParams() {
        val c = SpectrumPrefs.coreConfigState.value
        runCatching {
            NativeCore.setPostProcessParams(c.fsrEnabled, c.fsrQualityMode, c.fsrSharpness, c.frameGenEnabled, c.depth3dMode, c.depth3dStrength)
        }
    }

    internal fun cycleLeftControlMode() {
        val isArcade = activeSystem.isArcadePlatform
        val next = SpectrumPrefs.getOverlayProfile(activeSystem).nextLeftControlMode(isArcade)
        SpectrumPrefs.updateOverlayProfile(activeSystem) {
            it.copy(leftControlMode = next, useAnalogStick = (next == 1))
        }
        val resId = when (next) {
            1 -> R.string.toast_left_ctrl_stick
            2 -> R.string.toast_left_ctrl_floating
            else -> R.string.toast_left_ctrl_dpad
        }
        showTopToast(getString(resId))
    }

    internal fun toggleLeftHandedMirror() {
        val next = !SpectrumPrefs.getOverlayProfile(activeSystem).leftHandedMirror
        SpectrumPrefs.updateOverlayProfile(activeSystem) { it.copy(leftHandedMirror = next) }
        showTopToast(getString(if (next) R.string.toast_left_handed_on else R.string.toast_left_handed_off))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        SpectrumPrefs.init(this)
        MagicProfileRepository.init(this)
        if (AppOrientationManager.isLocked()) AppOrientationManager.applyToActivity(this)
        AppThemeManager.applyEdgeToEdgeTheme(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        AppThemeManager.applyImmersiveFullscreen(this)
        mainChoreographer = runCatching { Choreographer.getInstance() }.getOrNull()
        framePacer.displayRefreshHz = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display?.refreshRate else @Suppress("DEPRECATION") windowManager.defaultDisplay?.refreshRate
        }.getOrNull()?.takeIf { it in 24f..240f } ?: 60f

        val rawJson = intent.getStringExtra(EXTRA_ROM_JSON)
        val parsed = rawJson?.let { runCatching { json.decodeFromString<RomEntry>(it) }.getOrNull() }
        if (parsed == null) {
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
        shaderSource = runCatching { assets.open("storm_spectrum_crt.glsl").bufferedReader().use { it.readText() } }.getOrDefault("")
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
            finish()
            return
        }
        applyNativeConfig()
        applyPostProcessParams()
        refreshPhysicalBindingsCache()
        setupGamepadListener()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                handleBackNavigation()
            }
        })
        NativeCore.setLibrashaderPreset(SpectrumPrefs.getOverlayProfile(activeSystem).retroArchShaderPath)

        // Lazy single-surface allocation: never construct both GLES & Vulkan surfaces concurrently
        if (useVulkanState.value) {
            vkView = createVulkanSurfaceView()
        } else {
            glView = createGlSurfaceView()
        }
        loadActiveMedia()

        setContent {
            EmulatorScreenContent(this@EmulatorActivity)
        }

        telemetryJob = ioScope.launch {
            while (isActive) {
                delay(750L)
                refreshTelemetryNow()
            }
        }
        autoSaveJob = ioScope.launch {
            while (isActive) {
                val intervalSec = SpectrumPrefs.coreConfigState.value.autoSaveIntervalSec
                val waitMs = if (intervalSec > 0) (intervalSec * 1000L).coerceAtLeast(15_000L) else 30_000L
                delay(waitMs)
                if (intervalSec > 0 && !isCorePaused() && isRomInitialized() && !SpectrumPrefs.isRaHardcore()) {
                    val f = RomRepository.getStateFile(this@EmulatorActivity, romEntry, 0)
                    f.parentFile?.mkdirs()
                    synchronized(coreLock) {
                        if (corePtr != 0L) NativeCore.saveState(corePtr, f.absolutePath)
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            AppThemeManager.applyImmersiveFullscreen(this)
        }
    }

    private fun setupGamepadListener() {
        val im = getSystemService(Context.INPUT_SERVICE) as? InputManager
        inputManagerRef = im
        fun refreshGp() {
            val found = PhysicalGamepadDetector.scanConnected()
            connectedGamepadsState.value = found
            playerPortRouter.syncConnectedDevices(found.map { it.deviceId })
            isGamepadConnectedState.value = found.isNotEmpty()
        }
        refreshGp()
        val listener = object : InputManager.InputDeviceListener {
            override fun onInputDeviceAdded(deviceId: Int) = refreshGp()
            override fun onInputDeviceRemoved(deviceId: Int) = refreshGp()
            override fun onInputDeviceChanged(deviceId: Int) = refreshGp()
        }
        inputDeviceListener = listener
        im?.registerInputDeviceListener(listener, Handler(Looper.getMainLooper()))
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (isSoftwareKeyboardVisible(window.decorView)) return super.dispatchKeyEvent(event)
        return if (handlePhysicalKeyEvent(event)) true else super.dispatchKeyEvent(event)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        if (isSoftwareKeyboardVisible(window.decorView)) return super.dispatchGenericMotionEvent(event)
        return if (!isCorePaused() && handleGamepadGenericMotion(event)) true else super.dispatchGenericMotionEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean =
        if (!isCorePaused() && handleGamepadGenericMotion(event)) true else super.onGenericMotionEvent(event)

    override fun onResume() {
        super.onResume()
        activityResumed = true
        framePacer.resumed = true
        framePacer.resetClock()
        refreshPhysicalBindingsCache()
        AppThemeManager.applyImmersiveFullscreen(this)
        glView?.let { gl -> gl.post { runCatching { gl.onResume() } } }
        // SPEC-007: Restart Vulkan render thread cleanly when returning from background
        val curVkDrv = SpectrumPrefs.coreConfigState.value.customVulkanDriverPath.trim()
        val vkDrvChanged = curVkDrv != lastActiveVkDriverPath
        if (vkDrvChanged) {
            lastActiveVkDriverPath = curVkDrv
            stopVulkanRenderLoop()
        }
        if (useVulkanState.value && (vkDrvChanged || !vulkanReady.get())) {
            vkSurfaceRef?.takeIf { it.isValid }?.let { startVulkanRenderLoop(it) }
        }
        NativeCore.audioPause(shouldMuteAudio())
        applyNativeConfig()
        applyPostProcessParams()
        NativeCore.setLibrashaderPreset(SpectrumPrefs.getOverlayProfile(activeSystem).retroArchShaderPath)
        requestVideoRender()
    }

    override fun onPause() {
        super.onPause()
        activityResumed = false
        framePacer.resumed = false
        setRewindHold(false)
        clearAxisHotkeyState()
        glView?.onPause()
        // SPEC-007: Stop Vulkan render thread & release swapchain cleanly on pause
        stopVulkanRenderLoop()
        NativeCore.audioPause(true)
        if (isRomInitialized() && SpectrumPrefs.coreConfigState.value.autoSaveOnExit && !SpectrumPrefs.isRaHardcore()) {
            val f = RomRepository.getStateFile(this, romEntry, 0)
            f.parentFile?.mkdirs()
            synchronized(coreLock) {
                if (corePtr != 0L) NativeCore.saveState(corePtr, f.absolutePath)
            }
        }
        if (sessionStartMs > 0L && isRomInitialized()) {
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
        netplayRelayClient.stopRelayLoop()
        inputDeviceListener?.let { listener -> runCatching { inputManagerRef?.unregisterInputDeviceListener(listener) } }
        inputDeviceListener = null
        inputManagerRef = null
        telemetryJob?.cancel()
        autoSaveJob?.cancel()
        toastClearJob?.cancel()
        runningFlag.set(false)
        val pendingVkThread = vulkanThread
        vulkanThread = null
        pendingVkThread?.interrupt()
        NativeCore.audioStop()
        val gv = glView
        glView = null
        if (gv != null) {
            runCatching { gv.queueEvent { runCatching { NativeCore.glesDestroy() } } }
        } else {
            runCatching { NativeCore.glesDestroy() }
        }
        val ptrToDestroy = synchronized(coreLock) {
            val p = corePtr
            corePtr = 0L
            p
        }
        val hadVulkan = vulkanReady.getAndSet(false)
        uiScope.cancel()
        ioScope.cancel()
        if (pendingVkThread != null || hadVulkan || ptrToDestroy != 0L) {
            Thread({
                if (pendingVkThread != null) {
                    runCatching { pendingVkThread.join(2000L) }
                }
                if (hadVulkan) {
                    synchronized(vkLifecycleLock) {
                        runCatching { NativeCore.vkDestroy() }
                    }
                }
                if (ptrToDestroy != 0L) {
                    val writeLock = coreLifecycleLock.writeLock()
                    writeLock.lock()
                    try {
                        synchronized(coreLock) {
                            runCatching {
                                NativeCore.nativeNetplayStop(ptrToDestroy)
                                NativeCore.unload(ptrToDestroy)
                                NativeCore.destroy(ptrToDestroy)
                            }
                        }
                    } finally {
                        writeLock.unlock()
                    }
                }
            }, "StormSpectrumTeardown").start()
        }
        super.onDestroy()
    }
}
