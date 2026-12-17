package com.stormspectrum.emulator.ui.emulator

/**
 * Tracks connected external gamepad device IDs and routes input events + touch controls
 * to Player 1 (port 0) or Player 2 (port 1) with instant Swap P1 <-> P2 support.
 */
class PlayerPortRouter {
    var primaryDeviceId: Int? = null
        private set
    var secondaryDeviceId: Int? = null
        private set
    var playersSwapped: Boolean = false
    var activeVirtualPort: Int = 0
        set(value) {
            field = if (value == 1) 1 else 0
        }

    fun syncConnectedDevices(connectedGamepadIds: List<Int>) {
        if (primaryDeviceId != null && primaryDeviceId !in connectedGamepadIds) {
            primaryDeviceId = secondaryDeviceId
            secondaryDeviceId = null
        }
        if (secondaryDeviceId != null && secondaryDeviceId !in connectedGamepadIds) {
            secondaryDeviceId = null
        }
        for (id in connectedGamepadIds) {
            if (id == primaryDeviceId || id == secondaryDeviceId) continue
            if (primaryDeviceId == null) {
                primaryDeviceId = id
            } else if (secondaryDeviceId == null) {
                secondaryDeviceId = id
            }
        }
    }

    fun resolvePortForDevice(deviceId: Int, isGamepadSource: Boolean): Int {
        if (!isGamepadSource || deviceId <= 0) {
            return if (playersSwapped) 1 else 0
        }
        if (primaryDeviceId == null) {
            primaryDeviceId = deviceId
        } else if (primaryDeviceId != deviceId && secondaryDeviceId == null) {
            secondaryDeviceId = deviceId
        }
        val logicalSlot = when (deviceId) {
            secondaryDeviceId -> 1
            else -> 0
        }
        return if (playersSwapped) 1 - logicalSlot else logicalSlot
    }

    fun toggleSwapPlayers(): Boolean {
        playersSwapped = !playersSwapped
        return playersSwapped
    }
}
