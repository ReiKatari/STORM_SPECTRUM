package com.stormspectrum.emulator.ui.emulator

import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent

data class ConnectedGamepadInfo(
    val deviceId: Int,
    val name: String,
    val descriptor: String,
)

internal object PhysicalGamepadDetector {
    private val ignoredSensorTokens = listOf(
        "fingerprint",
        "uinput-fpc",
        "goodix",
        "silead",
        "touchscreen",
    )

    fun isRealPhysicalGamepad(d: InputDevice): Boolean {
        if (d.isVirtual) return false
        val src = d.sources
        val isGamePad = (src and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
        val isJoystick = (src and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
        if (!isGamePad && !isJoystick) return false
        val lowerName = d.name?.lowercase().orEmpty()
        if (!isGamePad && ignoredSensorTokens.any { lowerName.contains(it) }) return false
        if (isGamePad) return true
        val hasGamepadKeys = d.hasKeys(
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_X,
            KeyEvent.KEYCODE_BUTTON_Y,
            KeyEvent.KEYCODE_BUTTON_START,
            KeyEvent.KEYCODE_BUTTON_SELECT,
            KeyEvent.KEYCODE_BUTTON_L1,
            KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_BUTTON_THUMBL,
            KeyEvent.KEYCODE_BUTTON_THUMBR,
            KeyEvent.KEYCODE_BUTTON_1,
            KeyEvent.KEYCODE_BUTTON_2,
        ).any { it }
        val hasStickAxes = d.motionRanges.any {
            it.axis == MotionEvent.AXIS_X ||
                it.axis == MotionEvent.AXIS_Y ||
                it.axis == MotionEvent.AXIS_HAT_X
        }
        return hasGamepadKeys || hasStickAxes
    }

    fun scanConnected(): List<ConnectedGamepadInfo> {
        val result = mutableListOf<ConnectedGamepadInfo>()
        for (id in InputDevice.getDeviceIds()) {
            val d = InputDevice.getDevice(id) ?: continue
            if (!isRealPhysicalGamepad(d)) continue
            result.add(
                ConnectedGamepadInfo(
                    deviceId = id,
                    name = d.name?.takeIf { it.isNotBlank() } ?: "Controller #$id",
                    descriptor = d.descriptor ?: "$id",
                ),
            )
        }
        return result
    }
}
