package com.stormspectrum.emulator

import com.stormspectrum.emulator.model.SpectrumBackAction
import com.stormspectrum.emulator.model.SpectrumBackNavigation
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.emulator.PlayerPortRouter
import com.stormspectrum.emulator.ui.emulator.RewindSpeedStepper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RewindSpeedAndPlayer2Test {

    @Test
    fun rewindSpeedHalfAdvancesEveryFifthFrameForPrecision() {
        val stepper = RewindSpeedStepper()
        val steps = (1..10).map { stepper.computeSteps(0.5f) }
        assertEquals(1, steps.sum())
    }

    @Test
    fun rewindSpeed15xStepsCalibratedFullSpeed() {
        val stepper = RewindSpeedStepper()
        val steps = (1..4).map { stepper.computeSteps(1.5f) }
        assertEquals(listOf(0, 1, 0, 1), steps)
    }

    @Test
    fun rewindSpeedMultipliersStepExactCountsAndClampBounds() {
        val stepper = RewindSpeedStepper()
        assertEquals(2, (1..10).sumOf { stepper.computeSteps(1.0f) })
        stepper.reset()
        assertEquals(10, (1..10).sumOf { stepper.computeSteps(2.0f) })
        stepper.reset()
        assertEquals(20, (1..10).sumOf { stepper.computeSteps(3.0f) })
        stepper.reset()
        assertEquals(3, stepper.computeSteps(4.0f))
        assertEquals(4, stepper.computeSteps(9.0f))

        stepper.reset()
        assertEquals(1, (1..10).sumOf { stepper.computeSteps(0.1f) })

        stepper.reset()
        assertEquals(2, (1..10).sumOf { stepper.computeSteps(Float.NaN) })
        assertEquals(0.5f, stepper.accum, 0.0001f)
    }

    @Test
    fun playerPortRouterAssignsAndSwapsTwoControllers() {
        val router = PlayerPortRouter()
        router.syncConnectedDevices(listOf(101, 202))

        assertEquals(101, router.primaryDeviceId)
        assertEquals(202, router.secondaryDeviceId)
        assertEquals(0, router.resolvePortForDevice(101, isGamepadSource = true))
        assertEquals(1, router.resolvePortForDevice(202, isGamepadSource = true))

        assertTrue(router.toggleSwapPlayers())
        assertEquals(1, router.resolvePortForDevice(101, isGamepadSource = true))
        assertEquals(0, router.resolvePortForDevice(202, isGamepadSource = true))

        assertFalse(router.toggleSwapPlayers())
        router.syncConnectedDevices(listOf(202))
        assertEquals(202, router.primaryDeviceId)
        assertNull(router.secondaryDeviceId)
        assertEquals(0, router.resolvePortForDevice(202, isGamepadSource = true))
    }

    @Test
    fun playerPortRouterClampsActiveVirtualPort() {
        val router = PlayerPortRouter()
        router.activeVirtualPort = 1
        assertEquals(1, router.activeVirtualPort)
        router.activeVirtualPort = 99
        assertEquals(0, router.activeVirtualPort)
        router.activeVirtualPort = -2
        assertEquals(0, router.activeVirtualPort)
    }

    @Test
    fun leftControlModeCyclesHomeAndArcadePlatformsProperly() {
        assertEquals(listOf(0, 1, 2), SystemOverlayProfile.allowedLeftControlModes(isArcade = false))
        assertEquals(listOf(1, 2), SystemOverlayProfile.allowedLeftControlModes(isArcade = true))

        val home0 = SystemOverlayProfile(leftControlMode = 0, useAnalogStick = false)
        assertEquals(1, home0.nextLeftControlMode(isArcade = false))
        assertEquals(2, home0.copy(leftControlMode = 1).nextLeftControlMode(isArcade = false))
        assertEquals(0, home0.copy(leftControlMode = 2).nextLeftControlMode(isArcade = false))

        // Arcade skips D-Pad (0) and alternates 8-Way Lever (1) <-> Floating Stick (2)
        assertEquals(1, home0.effectiveLeftControlMode(isArcade = true))
        assertEquals(2, home0.copy(leftControlMode = 1).nextLeftControlMode(isArcade = true))
        assertEquals(1, home0.copy(leftControlMode = 2).nextLeftControlMode(isArcade = true))
        assertFalse(SpectrumSystem.ZX_SPECTRUM.isArcadePlatform)
    }

    @Test
    fun autoHideTouchOnGamepadDefaultsToTrueAndBackHandlesMultiplayer() {
        val cfg = SpectrumCoreConfig()
        assertTrue(cfg.hideTouchOnGamepad)
        assertEquals(20, cfg.gamepadDeadzonePercent)
        assertEquals(
            SpectrumBackAction.DISMISS_MULTIPLAYER_DIALOG,
            SpectrumBackNavigation.resolve(
                tapeDeckOpen = false,
                hardcoreConfirmOpen = false,
                raLoginOpen = false,
                magicStudioOpen = false,
                overlayDialogOpen = false,
                skinsDialogOpen = false,
                keyboardOpen = false,
                pauseMenuOpen = false,
                multiplayerOpen = true,
            ),
        )
    }
}
