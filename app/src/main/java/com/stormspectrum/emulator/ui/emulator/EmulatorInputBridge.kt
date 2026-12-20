package com.stormspectrum.emulator.ui.emulator

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.GamepadAxisBinding
import com.stormspectrum.emulator.model.PhysicalAction
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import ru.stormgames.spectrum.NativeCore
import kotlin.math.abs

/**
 * Physical gamepad, analog stick/hat, hardware keyboard & Sinclair QL/Kempston mouse
 * input bridge for EmulatorActivity (supports all 9 joystick modes incl. Fuller & Redefine Keys,
 * and keeps KBD/TAPE strictly as dedicated system controls).
 */
internal fun EmulatorActivity.pushCombinedJoystick() {
    val ptr = corePtr
    if (ptr == 0L) return
    // Touch overlay is strictly Single-Player ONLY (always drives Port 0 / P1).
    val p1Touch = touchJoyMask
    val p1PhysMask = gamepadJoyMask or dpadJoyMask
    val p2CombinedMask = gamepadP2JoyMask or dpadP2JoyMask

    val mode = currentEffectiveJoyMode
    val scheme = when (mode) {
        SpectrumJoystickMode.AUTO -> currentResolvedScheme
        SpectrumJoystickMode.CUSTOM_KEYS -> SpectrumGameControlDb.customScheme(SpectrumPrefs.getOverlayProfile(activeSystem))
        else -> SpectrumGameControlDb.schemeForMode(mode) ?: currentResolvedScheme
    }

    val isPortJoy = mode == SpectrumJoystickMode.KEMPSTON || mode == SpectrumJoystickMode.FULLER
    val p1PortMask = if (isPortJoy) {
        p1Touch or p1PhysMask
    } else if (scheme.useKempston) {
        val raw = p1Touch or p1PhysMask
        var m = raw and (NativeCore.JOY_UP or NativeCore.JOY_DOWN or NativeCore.JOY_LEFT or NativeCore.JOY_RIGHT or NativeCore.JOY_FIRE1)
        if ((raw and NativeCore.JOY_FIRE2) != 0) m = m or NativeCore.JOY_FIRE2
        m
    } else {
        0
    }

    val desiredVkeys = buildSet {
        if (!isPortJoy) {
            if ((p1PhysMask and NativeCore.JOY_LEFT) != 0 && scheme.leftVkey != 0) add(scheme.leftVkey)
            if ((p1PhysMask and NativeCore.JOY_RIGHT) != 0 && scheme.rightVkey != 0) add(scheme.rightVkey)
            if ((p1PhysMask and NativeCore.JOY_UP) != 0 && scheme.upVkey != 0) add(scheme.upVkey)
            if ((p1PhysMask and NativeCore.JOY_DOWN) != 0 && scheme.downVkey != 0) add(scheme.downVkey)
            if ((p1PhysMask and NativeCore.JOY_FIRE1) != 0 && scheme.fire1Vkey != 0) add(scheme.fire1Vkey)
            if ((p1PhysMask and NativeCore.JOY_FIRE2) != 0 && scheme.fire2Vkey != 0) add(scheme.fire2Vkey)
            if (p1Touch != 0) {
                if ((p1Touch and NativeCore.JOY_LEFT) != 0 && scheme.leftVkey != 0) add(scheme.leftVkey)
                if ((p1Touch and NativeCore.JOY_RIGHT) != 0 && scheme.rightVkey != 0) add(scheme.rightVkey)
                if ((p1Touch and NativeCore.JOY_UP) != 0 && scheme.upVkey != 0) add(scheme.upVkey)
                if ((p1Touch and NativeCore.JOY_DOWN) != 0 && scheme.downVkey != 0) add(scheme.downVkey)
                if ((p1Touch and NativeCore.JOY_FIRE1) != 0 && scheme.fire1Vkey != 0) add(scheme.fire1Vkey)
                if ((p1Touch and NativeCore.JOY_FIRE2) != 0 && scheme.fire2Vkey != 0) add(scheme.fire2Vkey)
            }
        }
    }

    // Sinclair Port 2 fallback key mapping when running keyboard-mapped modes
    val desiredP2Vkeys = buildSet {
        if (!isPortJoy && p2CombinedMask != 0) {
            val useS1 = mode == SpectrumJoystickMode.SINCLAIR_2
            if ((p2CombinedMask and NativeCore.JOY_LEFT) != 0) add(if (useS1) NativeCore.VKEY_6 else NativeCore.VKEY_1)
            if ((p2CombinedMask and NativeCore.JOY_RIGHT) != 0) add(if (useS1) NativeCore.VKEY_7 else NativeCore.VKEY_2)
            if ((p2CombinedMask and NativeCore.JOY_DOWN) != 0) add(if (useS1) NativeCore.VKEY_8 else NativeCore.VKEY_3)
            if ((p2CombinedMask and NativeCore.JOY_UP) != 0) add(if (useS1) NativeCore.VKEY_9 else NativeCore.VKEY_4)
            if ((p2CombinedMask and (NativeCore.JOY_FIRE1 or NativeCore.JOY_FIRE2)) != 0) add(if (useS1) NativeCore.VKEY_0 else NativeCore.VKEY_5)
        }
    }

    val readLock = coreLifecycleLock.readLock()
    readLock.lock()
    try {
        val curPtr = corePtr
        if (curPtr == 0L) return
        NativeCore.setJoystick(curPtr, 0, p1PortMask)
        NativeCore.setPlayerKeysSafe(curPtr, 1, p2CombinedMask)
        for (vk in activePhysicalMappedVkeys) {
            if (vk !in desiredVkeys && vk !in desiredP2Vkeys) NativeCore.setKey(curPtr, vk, false)
        }
        for (vk in activePhysicalP2Vkeys) {
            if (vk !in desiredP2Vkeys && vk !in desiredVkeys) NativeCore.setKey(curPtr, vk, false)
        }
        for (vk in desiredVkeys) {
            if (vk !in activePhysicalMappedVkeys) NativeCore.setKey(curPtr, vk, true)
        }
        for (vk in desiredP2Vkeys) {
            if (vk !in activePhysicalP2Vkeys) NativeCore.setKey(curPtr, vk, true)
        }
        activePhysicalMappedVkeys.clear()
        activePhysicalMappedVkeys.addAll(desiredVkeys)
        activePhysicalP2Vkeys.clear()
        activePhysicalP2Vkeys.addAll(desiredP2Vkeys)
    } finally {
        readLock.unlock()
    }
}

private fun isGamepadSource(source: Int): Boolean =
    (source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
        (source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK

private fun EmulatorActivity.updatePlayerJoyBit(port: Int, coreJoyMask: Int, down: Boolean) {
    if (port == 1) {
        gamepadP2JoyMask = if (down) (gamepadP2JoyMask or coreJoyMask) else (gamepadP2JoyMask and coreJoyMask.inv())
    } else {
        gamepadJoyMask = if (down) (gamepadJoyMask or coreJoyMask) else (gamepadJoyMask and coreJoyMask.inv())
    }
    pushCombinedJoystick()
}

internal fun EmulatorActivity.handlePhysicalKeyEvent(event: KeyEvent): Boolean {
    val code = event.keyCode
    val down = event.action == KeyEvent.ACTION_DOWN
    if (event.action != KeyEvent.ACTION_DOWN && event.action != KeyEvent.ACTION_UP) return false

    if (isCorePaused()) {
        if (code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_BUTTON_MODE) {
            if (down && event.repeatCount == 0) togglePauseMenu(!showPauseMenuState.value)
            return true
        }
        return false
    }

    val fromGamepad = isGamepadSource(event.source)
    val devicePort = playerPortRouter.resolvePortForDevice(event.deviceId, isGamepadSource = fromGamepad)

    // 1. Check explicit Player 2 custom keybindings first (keyboard split or P2 controller overrides)
    for (action in PhysicalAction.entries) {
        val p2Bound = cachedP2Bindings[action.ordinal]
        if (p2Bound != 0 && !GamepadAxisBinding.isAxis(p2Bound) && p2Bound == code) {
            if (action.coreJoyMask != 0) {
                updatePlayerJoyBit(port = 1, coreJoyMask = action.coreJoyMask, down = down)
                return true
            }
        }
    }

    // 2. Check main/P1 action bindings (automatically routed to P2 when originating from 2nd gamepad)
    for (action in PhysicalAction.entries) {
        val bound = cachedPhysicalBindings[action.ordinal]
        if (bound == 0 || GamepadAxisBinding.isAxis(bound) || bound != code) continue
        if (action.coreJoyMask != 0) {
            updatePlayerJoyBit(port = if (fromGamepad) devicePort else 0, coreJoyMask = action.coreJoyMask, down = down)
            return true
        }
        if (down) {
            if (event.repeatCount > 0) {
                if (action == PhysicalAction.ENTER) safeSetKey(NativeCore.VKEY_ENTER, true)
                if (action == PhysicalAction.SPACE) safeSetKey(NativeCore.VKEY_SPACE, true)
                return true
            }
            val ffModeHold = SpectrumPrefs.coreConfigState.value.fastForwardMode.equals("hold", ignoreCase = true)
            when (action) {
                PhysicalAction.ENTER -> safeSetKey(NativeCore.VKEY_ENTER, true)
                PhysicalAction.SPACE -> safeSetKey(NativeCore.VKEY_SPACE, true)
                PhysicalAction.KEYBOARD -> keyboardVisibleState.value = !keyboardVisibleState.value
                PhysicalAction.TAPE_TOGGLE -> {
                    if (showTapeDeckState.value) closeTapeDeckOnly() else openTapeDeckOnly()
                }
                PhysicalAction.FAST_FORWARD -> applyFastForwardState(if (ffModeHold) true else !fastForwardState.value)
                PhysicalAction.HOLD_FAST_FORWARD -> applyFastForwardState(true)
                PhysicalAction.OPEN_MENU -> togglePauseMenu(!showPauseMenuState.value)
                PhysicalAction.REWIND -> setRewindHold(true)
                PhysicalAction.QUICK_SAVE -> saveToSlot(SpectrumPrefs.getActiveQuickSlot())
                PhysicalAction.QUICK_LOAD -> loadFromSlot(SpectrumPrefs.getActiveQuickSlot())
                else -> Unit
            }
            return true
        } else {
            if (action == PhysicalAction.ENTER) safeSetKey(NativeCore.VKEY_ENTER, false)
            if (action == PhysicalAction.SPACE) safeSetKey(NativeCore.VKEY_SPACE, false)
            if (action == PhysicalAction.HOLD_FAST_FORWARD) applyFastForwardState(false)
            if (action == PhysicalAction.FAST_FORWARD && SpectrumPrefs.coreConfigState.value.fastForwardMode.equals("hold", ignoreCase = true)) {
                applyFastForwardState(false)
            }
            if (action == PhysicalAction.REWIND) setRewindHold(false)
            return true
        }
    }

    if (code == KeyEvent.KEYCODE_MENU || code == KeyEvent.KEYCODE_BUTTON_MODE) {
        if (down && event.repeatCount == 0) togglePauseMenu(!showPauseMenuState.value)
        return true
    }

    val directVkey = mapAndroidKeyToVkey(code)
    if (directVkey != 0 && !isCorePaused()) {
        safeSetKey(directVkey, down)
        return true
    }
    return false
}

private fun EmulatorActivity.dispatchAxisOrDpadAction(action: PhysicalAction, isNowDown: Boolean) {
    when (action) {
        PhysicalAction.ENTER -> safeSetKey(NativeCore.VKEY_ENTER, isNowDown)
        PhysicalAction.SPACE -> safeSetKey(NativeCore.VKEY_SPACE, isNowDown)
        PhysicalAction.KEYBOARD -> if (isNowDown) keyboardVisibleState.value = !keyboardVisibleState.value
        PhysicalAction.TAPE_TOGGLE -> if (isNowDown) {
            if (showTapeDeckState.value) closeTapeDeckOnly() else openTapeDeckOnly()
        }
        PhysicalAction.HOLD_FAST_FORWARD -> applyFastForwardState(isNowDown)
        PhysicalAction.FAST_FORWARD -> {
            val ffHold = SpectrumPrefs.coreConfigState.value.fastForwardMode.equals("hold", ignoreCase = true)
            if (ffHold) applyFastForwardState(isNowDown) else if (isNowDown) applyFastForwardState(!fastForwardState.value)
        }
        PhysicalAction.REWIND -> setRewindHold(isNowDown)
        PhysicalAction.QUICK_SAVE -> if (isNowDown) saveToSlot(SpectrumPrefs.getActiveQuickSlot())
        PhysicalAction.QUICK_LOAD -> if (isNowDown) loadFromSlot(SpectrumPrefs.getActiveQuickSlot())
        PhysicalAction.OPEN_MENU -> if (isNowDown) togglePauseMenu(!showPauseMenuState.value)
        else -> Unit
    }
}

private fun EmulatorActivity.isAxisDirectionBound(bindings: IntArray, axis: Int, positive: Boolean): Boolean {
    for (action in PhysicalAction.entries) {
        val code = bindings[action.ordinal]
        if (GamepadAxisBinding.isAxis(code) &&
            GamepadAxisBinding.axisCode(code) == axis &&
            GamepadAxisBinding.isPositive(code) == positive
        ) {
            return true
        }
    }
    return false
}

internal fun EmulatorActivity.handleGamepadGenericMotion(event: MotionEvent): Boolean {
    val src = event.source
    val isJoyOrPad = isGamepadSource(src)
    if (!isJoyOrPad || event.actionMasked != MotionEvent.ACTION_MOVE || isCorePaused()) return false

    val dev = event.device
    val port = playerPortRouter.resolvePortForDevice(event.deviceId, isGamepadSource = true)
    val isP2 = port == 1
    val bindings = if (isP2) cachedP2Bindings else cachedPhysicalBindings
    val axisHotkeys = if (isP2) activeAxisHotkeysP2 else activeAxisHotkeys
    var resolvedJoyMask = 0

    // 1. Evaluate ALL explicit GamepadAxisBinding actions across sticks, hat, and triggers
    for (action in PhysicalAction.entries) {
        val code = if (isP2 && bindings[action.ordinal] == 0) cachedPhysicalBindings[action.ordinal] else bindings[action.ordinal]
        if (!GamepadAxisBinding.isAxis(code)) continue
        val axis = GamepadAxisBinding.axisCode(code)
        val pos = GamepadAxisBinding.isPositive(code)
        val rawVal = event.getAxisValue(axis)
        val range = dev?.getMotionRange(axis, src)
        val deflection = GamepadAxisBinding.readAxisDeflection(
            axis = axis,
            rawValue = rawVal,
            isPositive = pos,
            rangeMin = range?.min ?: 0f,
            rangeMax = range?.max ?: 1f,
        )
        val wasActive = axisHotkeys[action.ordinal]
        val nowActive = GamepadAxisBinding.nextHysteresisState(wasActive, deflection)
        axisHotkeys[action.ordinal] = nowActive
        if (action.coreJoyMask != 0) {
            if (nowActive) resolvedJoyMask = resolvedJoyMask or action.coreJoyMask
        } else if (nowActive != wasActive) {
            dispatchAxisOrDpadAction(action, nowActive)
        }
    }

    // 2. Fallback Left Stick / Hat -> virtual DPAD directions for unbound directions
    val x = event.getAxisValue(MotionEvent.AXIS_X)
    val y = event.getAxisValue(MotionEvent.AXIS_Y)
    val hx = event.getAxisValue(MotionEvent.AXIS_HAT_X)
    val hy = event.getAxisValue(MotionEvent.AXIS_HAT_Y)

    val effectiveBindings = if (isP2) {
        IntArray(PhysicalAction.entries.size) { i ->
            val p2c = cachedP2Bindings[i]
            if (p2c != 0) p2c else cachedPhysicalBindings[i]
        }
    } else {
        cachedPhysicalBindings
    }

    val stickDeadzone = (SpectrumPrefs.coreConfigState.value.gamepadDeadzonePercent.coerceIn(5, 45) / 100f)
    val leftDown = (x < -stickDeadzone && !isAxisDirectionBound(effectiveBindings, MotionEvent.AXIS_X, false)) ||
        (hx < -0.5f && !isAxisDirectionBound(effectiveBindings, MotionEvent.AXIS_HAT_X, false))
    val rightDown = (x > stickDeadzone && !isAxisDirectionBound(effectiveBindings, MotionEvent.AXIS_X, true)) ||
        (hx > 0.5f && !isAxisDirectionBound(effectiveBindings, MotionEvent.AXIS_HAT_X, true))
    val upDown = (y < -stickDeadzone && !isAxisDirectionBound(effectiveBindings, MotionEvent.AXIS_Y, false)) ||
        (hy < -0.5f && !isAxisDirectionBound(effectiveBindings, MotionEvent.AXIS_HAT_Y, false))
    val downDown = (y > stickDeadzone && !isAxisDirectionBound(effectiveBindings, MotionEvent.AXIS_Y, true)) ||
        (hy > 0.5f && !isAxisDirectionBound(effectiveBindings, MotionEvent.AXIS_HAT_Y, true))

    val newBits = (if (upDown) 1 else 0) or
        (if (downDown) 2 else 0) or
        (if (leftDown) 4 else 0) or
        (if (rightDown) 8 else 0)
    val prevBits = if (isP2) lastVirtualDpadP2Bits else lastVirtualDpadBits
    if (isP2) lastVirtualDpadP2Bits = newBits else lastVirtualDpadBits = newBits

    val dirSpecs = arrayOf(
        Triple(1, KeyEvent.KEYCODE_DPAD_UP, NativeCore.JOY_UP),
        Triple(2, KeyEvent.KEYCODE_DPAD_DOWN, NativeCore.JOY_DOWN),
        Triple(4, KeyEvent.KEYCODE_DPAD_LEFT, NativeCore.JOY_LEFT),
        Triple(8, KeyEvent.KEYCODE_DPAD_RIGHT, NativeCore.JOY_RIGHT),
    )
    for ((bit, virtualKeyCode, defaultJoyBit) in dirSpecs) {
        val isNowDown = (newBits and bit) != 0
        val wasDown = (prevBits and bit) != 0
        var matchedCustom = false
        for (action in PhysicalAction.entries) {
            val bound = effectiveBindings[action.ordinal]
            if (!GamepadAxisBinding.isAxis(bound) && bound == virtualKeyCode) {
                matchedCustom = true
                if (action.coreJoyMask != 0) {
                    if (isNowDown) resolvedJoyMask = resolvedJoyMask or action.coreJoyMask
                } else if (isNowDown != wasDown) {
                    dispatchAxisOrDpadAction(action, isNowDown)
                }
            }
        }
        if (!matchedCustom && isNowDown) {
            resolvedJoyMask = resolvedJoyMask or defaultJoyBit
        }
    }
    if (isP2) {
        dpadP2JoyMask = resolvedJoyMask
    } else {
        dpadJoyMask = resolvedJoyMask
    }
    pushCombinedJoystick()
    return true
}

internal fun mapAndroidKeyToVkey(code: Int): Int = when (code) {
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
