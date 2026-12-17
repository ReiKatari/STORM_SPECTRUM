package com.stormspectrum.emulator

import android.view.KeyEvent
import android.view.MotionEvent
import com.stormspectrum.emulator.model.GamepadAxisBinding
import com.stormspectrum.emulator.model.PhysicalAction
import com.stormspectrum.emulator.model.SpectrumBackAction
import com.stormspectrum.emulator.model.SpectrumBackNavigation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamepadAxisAndBackNavigationTest {

    @Test
    fun axisBindingBitPackingRoundTripsAndFormatsCleanLabels() {
        val rsRight = GamepadAxisBinding.encode(MotionEvent.AXIS_Z, positive = true)
        val rsLeft = GamepadAxisBinding.encode(MotionEvent.AXIS_Z, positive = false)
        val rsDown = GamepadAxisBinding.encode(MotionEvent.AXIS_RZ, positive = true)
        val lt = GamepadAxisBinding.encode(MotionEvent.AXIS_LTRIGGER, positive = true)
        val rt = GamepadAxisBinding.encode(MotionEvent.AXIS_RTRIGGER, positive = true)

        assertTrue(GamepadAxisBinding.isAxis(rsRight))
        assertEquals(MotionEvent.AXIS_Z, GamepadAxisBinding.axisCode(rsRight))
        assertTrue(GamepadAxisBinding.isPositive(rsRight))
        assertEquals("RS ->", GamepadAxisBinding.label(rsRight))

        assertTrue(GamepadAxisBinding.isAxis(rsLeft))
        assertFalse(GamepadAxisBinding.isPositive(rsLeft))
        assertEquals("RS <-", GamepadAxisBinding.label(rsLeft))
        assertEquals("RS Down", GamepadAxisBinding.label(rsDown))
        assertEquals("LT", GamepadAxisBinding.label(lt))
        assertEquals("RT", GamepadAxisBinding.label(rt))

        assertFalse(GamepadAxisBinding.isAxis(0))
        assertFalse(GamepadAxisBinding.isAxis(KeyEvent.KEYCODE_BUTTON_B))
    }

    @Test
    fun axisCaptureSnapshotsBaselinesAndDetectsDeflectionsAcrossAllAxes() {
        val baselines = mutableMapOf<Pair<Int, Int>, Float>()
        val rest = mapOf(MotionEvent.AXIS_BRAKE to -1.0f, MotionEvent.AXIS_RX to -0.08f)
        assertNull(
            GamepadAxisBinding.detectCapture(
                deviceId = 1,
                baselines = baselines,
                axisValues = { a -> rest[a] ?: 0f },
                rangeMinProvider = { a -> if (a == MotionEvent.AXIS_BRAKE) -1.0f else -1.0f },
            ),
        )

        val deflectedRxLeft = mapOf(MotionEvent.AXIS_BRAKE to -1.0f, MotionEvent.AXIS_RX to -0.68f)
        val captured = GamepadAxisBinding.detectCapture(
            deviceId = 1,
            baselines = baselines,
            axisValues = { a -> deflectedRxLeft[a] ?: 0f },
        )
        assertEquals(GamepadAxisBinding.encode(MotionEvent.AXIS_RX, positive = false), captured)

        val immediateRsRight = GamepadAxisBinding.detectCapture(
            deviceId = 2,
            baselines = mutableMapOf(),
            axisValues = { a -> if (a == MotionEvent.AXIS_Z) 0.95f else 0f },
        )
        assertNotNull(immediateRsRight)
        assertEquals(GamepadAxisBinding.encode(MotionEvent.AXIS_Z, positive = true), immediateRsRight)
    }

    @Test
    fun axisRuntimeDeflectionAndHysteresisSupportContinuousHold() {
        var held = false
        held = GamepadAxisBinding.nextHysteresisState(held, 0.44f)
        assertFalse(held)

        held = GamepadAxisBinding.nextHysteresisState(held, 0.45f)
        assertTrue(held)

        held = GamepadAxisBinding.nextHysteresisState(held, 0.30f)
        assertTrue(held)

        held = GamepadAxisBinding.nextHysteresisState(held, 0.29f)
        assertFalse(held)
    }

    @Test
    fun backNavigationOpensPauseMenuAndClosesModalsWithoutExitingGameplay() {
        assertEquals(
            SpectrumBackAction.OPEN_PAUSE_MENU,
            SpectrumBackNavigation.resolve(
                tapeDeckOpen = false,
                hardcoreConfirmOpen = false,
                raLoginOpen = false,
                magicStudioOpen = false,
                overlayDialogOpen = false,
                skinsDialogOpen = false,
                keyboardOpen = false,
                pauseMenuOpen = false,
            ),
        )
        assertEquals(
            SpectrumBackAction.RESUME_GAMEPLAY,
            SpectrumBackNavigation.resolve(
                tapeDeckOpen = false,
                hardcoreConfirmOpen = false,
                raLoginOpen = false,
                magicStudioOpen = false,
                overlayDialogOpen = false,
                skinsDialogOpen = false,
                keyboardOpen = false,
                pauseMenuOpen = true,
            ),
        )
        assertEquals(
            SpectrumBackAction.CLOSE_TAPE_DECK,
            SpectrumBackNavigation.resolve(
                tapeDeckOpen = true,
                hardcoreConfirmOpen = false,
                raLoginOpen = false,
                magicStudioOpen = false,
                overlayDialogOpen = false,
                skinsDialogOpen = false,
                keyboardOpen = true,
                pauseMenuOpen = false,
            ),
        )
        assertEquals(
            SpectrumBackAction.CLOSE_KEYBOARD,
            SpectrumBackNavigation.resolve(
                tapeDeckOpen = false,
                hardcoreConfirmOpen = false,
                raLoginOpen = false,
                magicStudioOpen = false,
                overlayDialogOpen = false,
                skinsDialogOpen = false,
                keyboardOpen = true,
                pauseMenuOpen = false,
            ),
        )
    }

    @Test
    fun spectrumHotkeysIncludeKeyboardAndTapeToggle() {
        val hotkeys = PhysicalAction.entries.filter { it.coreJoyMask == 0 }
        assertTrue(hotkeys.contains(PhysicalAction.KEYBOARD))
        assertTrue(hotkeys.contains(PhysicalAction.TAPE_TOGGLE))
        assertTrue(hotkeys.contains(PhysicalAction.REWIND))
        assertTrue(hotkeys.contains(PhysicalAction.OPEN_MENU))
    }
}
