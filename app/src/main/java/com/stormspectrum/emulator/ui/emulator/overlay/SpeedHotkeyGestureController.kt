package com.stormspectrum.emulator.ui.emulator.overlay

const val SPEED_HOTKEY_HOLD_THRESHOLD_MS = 260L
const val SPEED_HOTKEY_DOUBLE_TAP_WINDOW_MS = 450L

enum class SpeedHotkeyDownAction {
    NONE,
    OPEN_RADIAL_WHEEL,
}

enum class SpeedHotkeyUpAction {
    NONE,
    TOGGLE,
    END_MOMENTARY_OFF,
    FINISH_RADIAL_DRAG,
}

/**
 * Shared 3-gesture state machine for BOTH Fast-Forward and Rewind hotkeys:
 * - Single short tap (< 260ms) -> Toggle ON / OFF
 * - Hold (>= 260ms) -> Momentary active while held, turns OFF on release (never opens radial wheel)
 * - Fast Double-Tap (2nd down <= 280ms after 1st short tap up) -> Restores pre-tap state and opens radial wheel
 */
class SpeedHotkeyGestureController(
    val holdThresholdMs: Long = SPEED_HOTKEY_HOLD_THRESHOLD_MS,
    val doubleTapWindowMs: Long = SPEED_HOTKEY_DOUBLE_TAP_WINDOW_MS,
) {
    var isPointerDown: Boolean = false
        private set
    var holdTriggered: Boolean = false
        private set
    var openedRadialOnThisGesture: Boolean = false
        private set
    var preTapActive: Boolean = false
        private set
    var preTapActiveBeforeFirstTap: Boolean = false
        private set

    private var downTimestampMs: Long = -1L
    private var lastShortTapUpMs: Long = -1L

    fun onPointerDown(nowMs: Long, currentlyActive: Boolean): SpeedHotkeyDownAction {
        val elapsedSinceLastTap = if (lastShortTapUpMs >= 0L) nowMs - lastShortTapUpMs else Long.MAX_VALUE
        if (lastShortTapUpMs >= 0L && elapsedSinceLastTap in 0L..doubleTapWindowMs) {
            isPointerDown = true
            holdTriggered = false
            openedRadialOnThisGesture = true
            downTimestampMs = nowMs
            lastShortTapUpMs = -1L
            return SpeedHotkeyDownAction.OPEN_RADIAL_WHEEL
        }
        isPointerDown = true
        holdTriggered = false
        openedRadialOnThisGesture = false
        preTapActive = currentlyActive
        downTimestampMs = nowMs
        lastShortTapUpMs = -1L
        return SpeedHotkeyDownAction.NONE
    }

    fun onHoldThresholdReached(): Boolean {
        if (!isPointerDown || openedRadialOnThisGesture || holdTriggered) return false
        holdTriggered = true
        lastShortTapUpMs = -1L
        return true
    }

    fun onPointerUp(nowMs: Long): SpeedHotkeyUpAction {
        if (!isPointerDown) return SpeedHotkeyUpAction.NONE
        isPointerDown = false
        if (openedRadialOnThisGesture) {
            openedRadialOnThisGesture = false
            return SpeedHotkeyUpAction.FINISH_RADIAL_DRAG
        }
        val heldDuration = if (downTimestampMs >= 0L) nowMs - downTimestampMs else 0L
        if (holdTriggered || heldDuration >= holdThresholdMs) {
            holdTriggered = false
            lastShortTapUpMs = -1L
            return SpeedHotkeyUpAction.END_MOMENTARY_OFF
        }
        lastShortTapUpMs = nowMs
        preTapActiveBeforeFirstTap = preTapActive
        return SpeedHotkeyUpAction.TOGGLE
    }

    fun onPointerCancel(): SpeedHotkeyUpAction {
        if (!isPointerDown) return SpeedHotkeyUpAction.NONE
        val wasHold = holdTriggered
        val wasRadial = openedRadialOnThisGesture
        isPointerDown = false
        holdTriggered = false
        openedRadialOnThisGesture = false
        lastShortTapUpMs = -1L
        return when {
            wasRadial -> SpeedHotkeyUpAction.FINISH_RADIAL_DRAG
            wasHold -> SpeedHotkeyUpAction.END_MOMENTARY_OFF
            else -> SpeedHotkeyUpAction.NONE
        }
    }

    fun reset() {
        isPointerDown = false
        holdTriggered = false
        openedRadialOnThisGesture = false
        preTapActive = false
        preTapActiveBeforeFirstTap = false
        downTimestampMs = -1L
        lastShortTapUpMs = -1L
    }
}
