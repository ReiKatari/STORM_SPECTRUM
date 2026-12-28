package com.stormspectrum.emulator.ui.emulator

import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RetroAchievementsClient
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.data.StormSpectrumStorage
import com.stormspectrum.emulator.model.CheatItem
import com.stormspectrum.emulator.model.PerGameSpectrumConfig
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.ui.emulator.overlay.formatFastForwardSpeedLabel
import com.stormspectrum.emulator.ui.emulator.overlay.formatRewindSpeedLabel
import com.stormspectrum.emulator.ui.emulator.skin.computeGameViewportRect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.stormgames.spectrum.NativeCore
import java.io.File
import java.io.FileOutputStream
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Runtime engine bridge: media loading, native config sync, saves/screenshots with
 * Top-Center toast feedback, GLES & Vulkan surface loops with Choreographer 50.08/60Hz
 * frame pacing (SPEC-006) and clean Vulkan onPause() teardown/resume (SPEC-007).
 */
internal fun EmulatorActivity.loadActiveMedia() {
    ioScope.launch {
        val loadedFile = RomRepository.materializeRomToCache(this@loadActiveMedia, romEntry)
        if (loadedFile == null) {
            withContext(Dispatchers.Main) {
                showTopToast(getString(R.string.toast_open_rom_fail))
                delay(900L)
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
                if (SpectrumPrefs.coreConfigState.value.autoLoadOnStart && !SpectrumPrefs.isRaHardcore()) {
                    val autoFile = RomRepository.getStateFile(this@loadActiveMedia, romEntry, 0)
                    if (autoFile.isFile) {
                        NativeCore.loadState(corePtr, autoFile.absolutePath)
                    }
                }
                val latMs = SpectrumPrefs.coreConfigState.value.audioLatencyMs.coerceIn(6, 64)
                val started = runCatching {
                    NativeCore.audioStartWithConfig(corePtr, 48000, latMs)
                }.getOrDefault(false)
                if (!started) NativeCore.audioStart(corePtr)
                if (shouldMuteAudio()) NativeCore.audioPause(true)
            }
            res
        }
        if (!ok) {
            withContext(Dispatchers.Main) {
                showTopToast(getString(R.string.toast_open_rom_fail))
                delay(900L)
                finish()
            }
            return@launch
        }
        framePacer.updateTimingForSubmodel(activeSubmodel)
        sessionStartMs = System.currentTimeMillis()
        RomRepository.updateRomInCache(romEntry.uriString) {
            it.copy(lastPlayedEpochMs = sessionStartMs)
        }
        if (RetroAchievementsClient.isLoggedIn() && romEntry.md5.isNotBlank()) {
            runCatching {
                val sess = RetroAchievementsClient.lookupGameSession(romEntry.md5)
                if (sess != null) {
                    RetroAchievementsClient.startSession(sess.gameId, romEntry.md5, SpectrumPrefs.isRaHardcore())
                    withContext(Dispatchers.Main) {
                        raSessionState.value = sess
                        showStartupRaBannerState.value = true
                    }
                    delay(3500L)
                    withContext(Dispatchers.Main) { showStartupRaBannerState.value = false }
                }
            }
        }
    }
}

internal fun EmulatorActivity.applyNativeConfig() {
    val cfg = SpectrumPrefs.coreConfigState.value
    val perGame = if (isRomInitialized()) {
        SpectrumPrefs.getPerGameConfig(RomRepository.getRomStorageKey(romEntry))
    } else {
        PerGameSpectrumConfig()
    }
    val overlayProf = SpectrumPrefs.getOverlayProfile(activeSystem)
    val effectiveJoyType = when (SpectrumJoystickMode.fromId(overlayProf.joystickProtocol)) {
        SpectrumJoystickMode.FULLER -> NativeCore.JOY_TYPE_FULLER
        SpectrumJoystickMode.KEMPSTON -> NativeCore.JOY_TYPE_KEMPSTON
        else -> perGame.joystickType ?: cfg.joystickType
    }
    val effectiveMuted = perGame.audioMuted ?: cfg.audioMuted
    val effectiveMasterVol = perGame.masterVolume ?: cfg.masterVolume
    val vol = if (effectiveMuted) 0f else effectiveMasterVol
    framePacer.updateTimingForSubmodel(activeSubmodel)
    synchronized(coreLock) {
        if (corePtr == 0L) return
        NativeCore.setConfig(
            corePtr,
            activeSystem.sysId,
            activeSubmodel,
            perGame.jitMode ?: cfg.jitMode,
            perGame.cpuTurboMhz ?: cfg.cpuTurboMhz,
            effectiveJoyType,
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
        NativeCore.setExtendedConfig(
            corePtr,
            cfg.rewindBufferMb,
            cfg.rewindInterval,
            if (cfg.tapeAutoPlay) 1 else 0,
            0.005f,
            SpectrumPrefs.getEffectiveOptimizationProfile(),
        )
        val ffMult = if (fastForwardState.value) {
            if (cfg.fastForwardMultiplier <= 0f) 16.0f else cfg.fastForwardMultiplier.coerceIn(0.5f, 16.0f)
        } else {
            1.0f
        }
        NativeCore.setUpscale(corePtr, cfg.resolutionScale.coerceIn(1, 4), 0)
        NativeCore.setAudioStereoPanorama(corePtr, cfg.audioStereoPanorama.coerceIn(0, 12))
        lastFastForwardMult = ffMult
        NativeCore.setFastForward(corePtr, ffMult)
    }
    NativeCore.audioPause(shouldMuteAudio())
}

internal fun EmulatorActivity.applyCheatsToCore(cheats: List<CheatItem>) {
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

internal fun EmulatorActivity.refreshTelemetryNow() {
    val raw = synchronized(coreLock) {
        if (corePtr != 0L) NativeCore.getCompilerStats(corePtr) else ""
    }
    if (raw.isNotBlank()) {
        NativeCore.parseCompilerStats(raw)?.let { compilerStatsState.value = it }
    }
}

internal fun EmulatorActivity.applyFastForwardState(enabled: Boolean, showBanner: Boolean = false) {
    if (enabled && rewindActiveFlag.get()) {
        setRewindHold(false)
    }
    fastForwardState.value = enabled
    val rawSpd = SpectrumPrefs.coreConfigState.value.fastForwardMultiplier
    val speed = if (rawSpd <= 0f) 16.0f else rawSpd.coerceIn(0.5f, 16.0f)
    val mult = if (enabled) speed else 1.0f
    lastFastForwardMult = mult
    synchronized(coreLock) {
        if (corePtr != 0L) NativeCore.setFastForward(corePtr, mult)
    }
    NativeCore.audioPause(shouldMuteAudio())
    if (showBanner) {
        val label = formatFastForwardSpeedLabel(speed, getString(R.string.ff_speed_unlimited))
        showTopToast(if (enabled) getString(R.string.toast_ff_on, label) else getString(R.string.toast_ff_off))
    }
}

internal fun EmulatorActivity.selectFastForwardSpeed(speed: Float) {
    val clamped = if (speed <= 0f) 16.0f else speed.coerceIn(0.5f, 16.0f)
    SpectrumPrefs.updateCoreConfig { it.copy(fastForwardMultiplier = clamped) }
    applyFastForwardState(enabled = true, showBanner = false)
    val label = formatFastForwardSpeedLabel(clamped, getString(R.string.ff_speed_unlimited))
    showTopToast(getString(R.string.toast_ff_speed_set, label))
}

internal fun EmulatorActivity.setRewindHold(active: Boolean) {
    rewindSpeedStepper.reset()
    if (active) {
        if (SpectrumPrefs.isRaHardcore()) {
            showTopToast(getString(R.string.ra_hardcore_load_blocked))
            rewindActiveState.value = false
            rewindActiveFlag.set(false)
            safeSetRewindActive(false)
            return
        }
        val avail = synchronized(coreLock) {
            if (corePtr != 0L) NativeCore.rewindAvailable(corePtr) else 0
        }
        if (avail <= 0) {
            rewindActiveState.value = false
            rewindActiveFlag.set(false)
            safeSetRewindActive(false)
            NativeCore.audioPause(shouldMuteAudio())
            return
        }
        if (fastForwardState.value) {
            applyFastForwardState(enabled = false, showBanner = false)
        }
    }
    rewindActiveState.value = active
    rewindActiveFlag.set(active)
    safeSetRewindActive(active)
    NativeCore.audioPause(shouldMuteAudio())
    if (active) {
        if (!performRewindStep()) {
            rewindActiveState.value = false
            rewindActiveFlag.set(false)
            safeSetRewindActive(false)
            NativeCore.audioPause(shouldMuteAudio())
        }
    }
}

internal fun EmulatorActivity.selectRewindSpeed(speed: Float) {
    val clamped = speed.coerceIn(0.5f, 4.0f)
    SpectrumPrefs.updateCoreConfig { it.copy(rewindSpeedMultiplier = clamped) }
    showTopToast(getString(R.string.toast_rewind_speed_set, formatRewindSpeedLabel(clamped)))
}

internal fun EmulatorActivity.performRewindStep(): Boolean {
    return synchronized(coreLock) {
        if (corePtr != 0L) {
            NativeCore.flushRewindAudio(corePtr)
            NativeCore.rewindStep(corePtr)
        } else {
            false
        }
    }
}

internal fun EmulatorActivity.saveToSlot(slot: Int) {
    val f = RomRepository.getStateFile(this, romEntry, slot)
    f.parentFile?.mkdirs()
    val ok = synchronized(coreLock) {
        corePtr != 0L && NativeCore.saveState(corePtr, f.absolutePath)
    }
    if (ok) saveSlotThumbnail(slot)
    showTopToast(if (ok) getString(R.string.toast_state_saved, slot) else getString(R.string.toast_state_save_fail))
}

internal fun EmulatorActivity.loadFromSlot(slot: Int) {
    if (SpectrumPrefs.isRaHardcore()) {
        showTopToast(getString(R.string.ra_hardcore_load_blocked))
        return
    }
    val f = RomRepository.getStateFile(this, romEntry, slot)
    if (!f.isFile) {
        showTopToast(getString(R.string.toast_state_missing, slot))
        return
    }
    val res = synchronized(coreLock) {
        if (corePtr != 0L) NativeCore.loadState(corePtr, f.absolutePath) else -1
    }
    showTopToast(if (res == 0) getString(R.string.toast_state_loaded, slot) else getString(R.string.toast_state_load_fail))
}

internal fun EmulatorActivity.saveSlotThumbnail(slot: Int) {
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

internal fun EmulatorActivity.captureScreenshot() {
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
        val dir = RomRepository.getScreenshotDir(this@captureScreenshot).apply { mkdirs() }
        val safeName = romEntry.cleanTitleBeforeYear.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val file = File(dir, "${safeName}_${System.currentTimeMillis()}.png")
        val saved = runCatching {
            val bmp = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
            FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 95, out) }
            bmp.recycle()
            true
        }.getOrDefault(false)
        withContext(Dispatchers.Main) {
            showTopToast(if (saved) getString(R.string.toast_screenshot_saved, file.name) else getString(R.string.toast_screenshot_fail))
        }
    }
}

internal fun EmulatorActivity.stepEmulationFrame() {
    if (rewindActiveFlag.get()) {
        val rwCfg = SpectrumPrefs.coreConfigState.value
        val rwSpeed = rwCfg.rewindSpeedMultiplier.coerceIn(0.5f, 4.0f)
        val rwSteps = rewindSpeedStepper.computeSteps(rwSpeed, rwCfg.rewindInterval)
        var anyStepped = false
        var exhausted = false
        for (i in 0 until rwSteps) {
            if (performRewindStep()) {
                anyStepped = true
            } else {
                exhausted = true
                break
            }
        }
        val avail = synchronized(coreLock) {
            if (corePtr != 0L) NativeCore.rewindAvailable(corePtr) else 0
        }
        if (exhausted || (!anyStepped && rwSteps > 0) || avail <= 0) {
            rewindActiveFlag.set(false)
            safeSetRewindActive(false)
            runOnUiThread { setRewindHold(false) }
        }
        return
    }
    val ff = fastForwardState.value
    val rawSpd = SpectrumPrefs.coreConfigState.value.fastForwardMultiplier
    val speed = if (rawSpd <= 0f) 16.0f else rawSpd.coerceIn(0.5f, 16.0f)
    val steps = framePacer.computeFrameSteps(ff, speed)
    val effMult = if (ff) speed else 1.0f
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

internal fun EmulatorActivity.resolveActiveViewport(surfaceW: Int, surfaceH: Int, isOpenGl: Boolean): IntArray {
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
                densityPx = resources.displayMetrics.density,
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

internal fun EmulatorActivity.fallbackVulkanToGles() {
    runningFlag.set(false)
    if (vulkanReady.getAndSet(false)) {
        synchronized(vkLifecycleLock) {
            runCatching { NativeCore.vkDestroy() }
        }
    }
    runOnUiThread {
        if (useVulkanState.value) {
            useVulkanState.value = false
            showTopToast(getString(R.string.toast_vulkan_fallback_gles))
        }
    }
}

internal fun EmulatorActivity.createGlSurfaceView(): GLSurfaceView = object : GLSurfaceView(this) {
    override fun surfaceDestroyed(holder: SurfaceHolder) {
        queueEvent { runCatching { NativeCore.glesDestroy() } }
        super.surfaceDestroyed(holder)
    }
}.apply {
    setEGLContextClientVersion(3)
    preserveEGLContextOnPause = true
    setRenderer(object : GLSurfaceView.Renderer {
        private var framesCount = 0
        private var lastFpsMs = System.currentTimeMillis()
        private var renderCycle = 0

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            val glesCache = File(cacheDir, "gles_pipeline").apply { mkdirs() }.absolutePath
            NativeCore.glesSetCacheDir(glesCache)
            NativeCore.glesInit(shaderSource)
            framePacer.resetClock()
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            glSurfaceW = width.coerceAtLeast(1)
            glSurfaceH = height.coerceAtLeast(1)
            NativeCore.glesResize(glSurfaceW, glSurfaceH)
            requestVideoRender()
        }

        override fun onDrawFrame(gl: GL10?) {
            val t0 = System.nanoTime()
            if (!isCorePaused()) {
                stepEmulationFrame()
            }
            val skip = SpectrumPrefs.coreConfigState.value.frameskip.coerceIn(0, 4)
            val shouldRender = skip == 0 || fastForwardState.value || (renderCycle % (skip + 1)) == 0
            renderCycle++
            if (shouldRender) {
                val mode = activeFilterMode()
                val linear = mode != NativeCore.FILTER_NEAREST
                val vp = resolveActiveViewport(glSurfaceW, glSurfaceH, isOpenGl = true)
                synchronized(coreLock) {
                    if (corePtr != 0L) {
                        NativeCore.glesRender(corePtr, vp[0], vp[1], vp[2], vp[3], linear, mode)
                    }
                }
            }
            val lastFrameMs = ((System.nanoTime() - t0) / 1_000_000f).coerceIn(0.1f, 99.9f)
            framesCount++
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastFpsMs >= 1000L) {
                val snapFps = framesCount
                runOnUiThread { fpsState.intValue = snapFps; frameTimeMsState.floatValue = lastFrameMs }
                framesCount = 0
                lastFpsMs = nowMs
            }
            val speed = SpectrumPrefs.coreConfigState.value.fastForwardMultiplier
            framePacer.paceFrame(fastForwardState.value, speed, mainChoreographer)
        }
    })
    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
}

internal fun EmulatorActivity.createVulkanSurfaceView(): SurfaceView = SurfaceView(this).apply {
    holder.addCallback(object : SurfaceHolder.Callback {
        override fun surfaceCreated(holder: SurfaceHolder) {
            vkSurfaceRef = holder.surface
            val frame = holder.surfaceFrame
            if (frame != null && frame.width() > 0 && frame.height() > 0) {
                vkSurfaceWidth = frame.width()
                vkSurfaceHeight = frame.height()
                if (activityResumed && useVulkanState.value) {
                    startVulkanRenderLoop(holder.surface)
                }
            }
        }

        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            vkSurfaceWidth = width.coerceAtLeast(1)
            vkSurfaceHeight = height.coerceAtLeast(1)
            if (!vulkanReady.get() && activityResumed && useVulkanState.value && width > 0 && height > 0) {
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

internal fun EmulatorActivity.startVulkanRenderLoop(surface: Surface) {
    stopVulkanRenderLoop()
    if (!surface.isValid) return
    runningFlag.set(true)
    val rawDriver = SpectrumPrefs.coreConfigState.value.customVulkanDriverPath.trim()
    val resolvedDriver = if (rawDriver.isNotBlank() && File(rawDriver).isFile) rawDriver else ""
    val vkCacheDir = File(cacheDir, "vulkan_pipeline").apply { mkdirs() }.absolutePath
    val ok = NativeCore.vkInitWithCache(surface, resolvedDriver, vkCacheDir, applicationInfo.nativeLibraryDir)
    if (!ok) {
        fallbackVulkanToGles()
        return
    }
    vulkanReady.set(true)
    framePacer.resetClock()
    NativeCore.vkResize(vkSurfaceWidth.coerceAtLeast(1), vkSurfaceHeight.coerceAtLeast(1))
    vulkanThread = Thread({
        var framesCount = 0
        var lastFpsMs = System.currentTimeMillis()
        var consecutiveVkFailures = 0
        while (runningFlag.get() && vulkanReady.get()) {
            val t0 = System.nanoTime()
            if (!isCorePaused()) {
                stepEmulationFrame()
            }
            val mode = activeFilterMode()
            val linear = mode != NativeCore.FILTER_NEAREST
            val vp = resolveActiveViewport(vkSurfaceWidth, vkSurfaceHeight, isOpenGl = false)
            val skip = SpectrumPrefs.coreConfigState.value.frameskip.coerceIn(0, 4)
            val shouldVkRender = skip == 0 || fastForwardState.value || (framesCount % (skip + 1)) == 0
            var rendered = true
            if (shouldVkRender) {
                synchronized(vkLifecycleLock) {
                    if (runningFlag.get() && vulkanReady.get()) {
                        synchronized(coreLock) {
                            if (corePtr != 0L) {
                                rendered = NativeCore.vkRender(corePtr, vp[0], vp[1], vp[2], vp[3], linear, mode)
                            }
                        }
                    }
                }
            }
            if (!rendered) {
                consecutiveVkFailures++
                if (consecutiveVkFailures >= 45) {
                    fallbackVulkanToGles()
                    break
                }
            } else {
                consecutiveVkFailures = 0
            }
            val lastVkMs = ((System.nanoTime() - t0) / 1_000_000f).coerceIn(0.1f, 99.9f)
            framesCount++
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastFpsMs >= 1000L) {
                val snapFps = framesCount
                runOnUiThread { fpsState.intValue = snapFps; frameTimeMsState.floatValue = lastVkMs }
                framesCount = 0
                lastFpsMs = nowMs
            }
            val speed = SpectrumPrefs.coreConfigState.value.fastForwardMultiplier
            framePacer.paceFrame(fastForwardState.value, speed, mainChoreographer)
        }
    }, "StormSpectrumVulkanLoop").apply { start() }
}

internal fun EmulatorActivity.stopVulkanRenderLoop() {
    runningFlag.set(false)
    val t = vulkanThread
    vulkanThread = null
    if (t != null) {
        t.interrupt()
        if (android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
            runCatching { t.join(2000L) }
            if (vulkanReady.getAndSet(false)) {
                synchronized(vkLifecycleLock) {
                    runCatching { NativeCore.vkDestroy() }
                }
            }
        } else {
            ioScope.launch {
                runCatching { t.join(2000L) }
                if (!t.isAlive && vulkanReady.getAndSet(false)) {
                    synchronized(vkLifecycleLock) {
                        runCatching { NativeCore.vkDestroy() }
                    }
                }
            }
            return
        }
    } else if (vulkanReady.getAndSet(false)) {
        synchronized(vkLifecycleLock) {
            runCatching { NativeCore.vkDestroy() }
        }
    }
}
