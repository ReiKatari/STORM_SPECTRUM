package com.stormspectrum.emulator.ui.emulator

import android.os.Build
import android.view.Choreographer
import ru.stormgames.spectrum.NativeCore
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.LockSupport
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.abs

/**
 * Symmetric lag-clamped high-precision FramePacer (SPEC-006):
 * - Authentic Sinclair 50.0801 Hz PAL (48K/128K/+2/+3/Next/ZX80/ZX81/QL/SAM/Ace),
 *   48.828 Hz Pentagon, and 59.94/60.00 Hz NTSC (48K NTSC / Timex TS2068).
 * - Syncs directly to Android Choreographer VSync on 58..62 Hz displays when running 60Hz NTSC @ 1x.
 * - Uses hybrid LockSupport.parkNanos + Thread.onSpinWait() (ZERO Thread.sleep!).
 * - Supports fractional & ultra Fast-Forward speeds (1.5x, 2x, 3x, 4x, 8x, MAX) via accumulator.
 */
class EmulatorFramePacer {

    companion object {
        const val PAL_SPECTRUM_48K_FPS = 50.0801f
        const val PAL_SPECTRUM_128K_FPS = 50.0210f
        const val PAL_PENTAGON_FPS = 48.8281f
        const val NTSC_SPECTRUM_FPS = 59.9400f
        private const val NS_PER_SEC = 1_000_000_000.0
    }

    @Volatile
    var nativeFps: Float = PAL_SPECTRUM_48K_FPS
        private set

    @Volatile
    var stepNs: Long = fpsToStepNs(PAL_SPECTRUM_48K_FPS)
        private set

    @Volatile
    var displayRefreshHz: Float = 60f

    @Volatile
    var resumed: Boolean = false

    @Volatile
    private var lastVblankNs: Long = 0L

    private var nextTickNs: Long = 0L
    private var ffFrameCredit: Float = 0f
    private val vsyncLock = ReentrantLock()
    private val vsyncCond = vsyncLock.newCondition()
    private var vsyncArrived = false

    private val frameCallback = Choreographer.FrameCallback { frameTimeNanos ->
        lastVblankNs = frameTimeNanos
        vsyncLock.withLock {
            vsyncArrived = true
            vsyncCond.signalAll()
        }
    }

    fun fpsToStepNs(fps: Float): Long {
        val safeFps = fps.coerceIn(24f, 120f)
        return (NS_PER_SEC / safeFps.toDouble()).toLong().coerceIn(8_000_000L, 42_000_000L)
    }

    fun updateTimingForSubmodel(submodel: Int) {
        val targetFps = when (submodel) {
            NativeCore.MODEL_SPEC_48K_NTSC,
            NativeCore.MODEL_SPEC_TS2068 -> NTSC_SPECTRUM_FPS
            NativeCore.MODEL_PENTAGON_128,
            NativeCore.MODEL_PENTAGON_512,
            NativeCore.MODEL_PENTAGON_1024 -> PAL_PENTAGON_FPS
            NativeCore.MODEL_SPEC_128K,
            NativeCore.MODEL_SPEC_PLUS2,
            NativeCore.MODEL_SPEC_PLUS2A,
            NativeCore.MODEL_SPEC_PLUS3,
            NativeCore.MODEL_SPEC_PLUS3E -> PAL_SPECTRUM_128K_FPS
            else -> PAL_SPECTRUM_48K_FPS
        }
        if (abs(targetFps - nativeFps) >= 0.01f) {
            nativeFps = targetFps
            stepNs = fpsToStepNs(targetFps)
        }
    }

    fun resetClock() {
        nextTickNs = 0L
        ffFrameCredit = 0f
    }

    /**
     * Computes how many emulation frames to step on this render cycle so fractional speeds
     * like 1.5x run smoothly (1, 2, 1, 2) and MAX runs rapidly without stalling UI input.
     */
    fun computeFrameSteps(fastForwardActive: Boolean, speedMultiplier: Float): Int {
        if (!fastForwardActive) {
            ffFrameCredit = 0f
            return 1
        }
        if (speedMultiplier <= 0f || speedMultiplier >= 15.5f) {
            return 8 // Unlimited MAX turbo burst per rendered frame
        }
        if (speedMultiplier < 0.98f) {
            ffFrameCredit = 0f
            return 1 // Slow-motion (e.g. 0.5x) runs 1 frame per scaled interval
        }
        val clamped = speedMultiplier.coerceIn(1.0f, 16.0f)
        ffFrameCredit += clamped
        val whole = ffFrameCredit.toInt().coerceIn(1, 8)
        ffFrameCredit -= whole.toFloat()
        return whole
    }

    fun computePacedTickNs(prevTickNs: Long, nowNs: Long, step: Long): Long {
        if (prevTickNs <= 0L) return nowNs + step
        val maxLagNs = step * 2L
        var candidate = (prevTickNs + step).coerceIn(nowNs - maxLagNs, nowNs + maxLagNs)
        val vblank = lastVblankNs
        if (vblank > 0L && step in 16_000_000L..17_500_000L) {
            val phaseDiff = ((candidate - vblank) % step + step) % step
            if (phaseDiff in 1L..(step / 6L)) {
                candidate -= phaseDiff / 2L
            }
        }
        return candidate
    }

    fun paceFrame(
        fastForwardActive: Boolean,
        speedMultiplier: Float,
        choreographer: Choreographer?,
    ) {
        if (fastForwardActive && (speedMultiplier <= 0f || speedMultiplier >= 15.5f)) {
            nextTickNs = System.nanoTime()
            return
        }
        val isSlowMo = fastForwardActive && speedMultiplier in 0.25f..0.98f
        val targetStep = if (isSlowMo) {
            (stepNs.toDouble() / speedMultiplier.toDouble()).toLong().coerceIn(stepNs, stepNs * 4L)
        } else {
            stepNs
        }
        val canUseVsync = !fastForwardActive &&
            resumed &&
            choreographer != null &&
            displayRefreshHz in 58f..62f &&
            targetStep in 16_000_000L..17_500_000L

        if (canUseVsync) {
            vsyncLock.withLock { vsyncArrived = false }
            choreographer.postFrameCallback(frameCallback)
            vsyncLock.withLock {
                if (!vsyncArrived) {
                    runCatching { vsyncCond.await(22L, TimeUnit.MILLISECONDS) }
                }
            }
            nextTickNs = System.nanoTime()
            return
        }

        val now = System.nanoTime()
        val deadline = computePacedTickNs(nextTickNs, now, targetStep)
        nextTickNs = deadline
        sleepUntilNs(deadline)
    }

    private fun sleepUntilNs(deadlineNs: Long) {
        while (true) {
            val remaining = deadlineNs - System.nanoTime()
            if (remaining <= 0L) return
            if (remaining > 2_000_000L) {
                LockSupport.parkNanos(remaining - 1_500_000L)
            } else if (remaining <= 400_000L) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Thread.onSpinWait()
                }
            } else {
                Thread.yield()
            }
        }
    }
}
