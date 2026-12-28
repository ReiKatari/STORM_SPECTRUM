package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.ui.geometry.Offset
import com.stormspectrum.emulator.data.ResolvedControlScheme
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.model.MagicActionType
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicControlProfile
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import ru.stormgames.spectrum.NativeCore
import kotlin.math.atan2
import kotlin.math.hypot

internal const val MASK_UP = 1 shl 0
internal const val MASK_DOWN = 1 shl 1
internal const val MASK_LEFT = 1 shl 2
internal const val MASK_RIGHT = 1 shl 3
internal const val MASK_FIRE1 = 1 shl 4
internal const val MASK_FIRE2 = 1 shl 5
internal const val MASK_JUMP = 1 shl 6
internal const val MASK_TURBO = 1 shl 7
internal const val MASK_ENTER = 1 shl 8
internal const val MASK_SPACE = 1 shl 9
internal const val MASK_KBD = 1 shl 10
internal const val MASK_TAPE = 1 shl 11
internal const val MASK_RS_UP = 1 shl 12
internal const val MASK_RS_DOWN = 1 shl 13
internal const val MASK_RS_LEFT = 1 shl 14
internal const val MASK_RS_RIGHT = 1 shl 15
internal const val DPAD_DIRECTION_MASK = MASK_UP or MASK_DOWN or MASK_LEFT or MASK_RIGHT
internal const val RIGHT_STICK_DIRECTION_MASK = MASK_RS_UP or MASK_RS_DOWN or MASK_RS_LEFT or MASK_RS_RIGHT

internal data class ResolvedGamepadInput(
    val joyMask: Int,
    val vkeys: Set<Int>,
)

/**
 * Pure multi-mode input router guaranteeing USER BUG 3 fix:
 * - On-screen D-Pad + 3-mode Left Control (D-Pad / Virtual Stick / Invisible Floating Stick)
 *   + face buttons cleanly emit directional Up/Down/Left/Right + Fire/Custom-Mapped keys in ALL
 *   joystick modes: AUTO, KEMPSTON, SINCLAIR_1, SINCLAIR_2, CURSOR, FULLER, QAOP_SPACE,
 *   ZX_KM_ENTER, and CUSTOM_KEYS (Redefine Keys).
 * - KBD and TAPE are dedicated system controls and are NEVER mapped into game keys.
 */
internal object GamepadTouchHaptic {
    fun resolveVibrator(context: android.content.Context): android.os.Vibrator? = runCatching {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            (context.getSystemService(android.content.Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
        }
    }.getOrNull()

    fun trigger(vibrator: android.os.Vibrator?, enabled: Boolean) {
        if (!enabled || vibrator == null) return
        runCatching {
            if (vibrator.hasVibrator()) {
                vibrator.vibrate(android.os.VibrationEffect.createOneShot(14L, 90))
            }
        }
    }
}

internal object GamepadInputRouter {

    fun resolveAnalogAngleMask(
        dx: Float,
        dy: Float,
        radius: Float,
        upBit: Int,
        downBit: Int,
        leftBit: Int,
        rightBit: Int,
    ): Int {
        val dist = hypot(dx, dy)
        val deadzone = radius * 0.14f
        if (dist < deadzone) return 0
        var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
        if (angle < 0.0) angle += 360.0
        return when {
            angle >= 337.5 || angle < 22.5 -> rightBit
            angle < 67.5 -> rightBit or downBit
            angle < 112.5 -> downBit
            angle < 157.5 -> downBit or leftBit
            angle < 202.5 -> leftBit
            angle < 247.5 -> leftBit or upBit
            angle < 292.5 -> upBit
            else -> upBit or rightBit
        }
    }

    fun resolveLeftDirectionalMask(
        dx: Float,
        dy: Float,
        radius: Float,
        leftControlMode: Int,
    ): Int {
        if (leftControlMode != 0) {
            return resolveAnalogAngleMask(dx, dy, radius, MASK_UP, MASK_DOWN, MASK_LEFT, MASK_RIGHT)
        }
        val dead = radius * 0.21f
        var mask = 0
        if (dx < -dead) mask = mask or MASK_LEFT
        if (dx > dead) mask = mask or MASK_RIGHT
        if (dy < -dead) mask = mask or MASK_UP
        if (dy > dead) mask = mask or MASK_DOWN
        return mask
    }

    fun clampStickDisplacement(dx: Float, dy: Float, maxTravel: Float): Offset {
        val dist = hypot(dx, dy)
        return if (dist > maxTravel && dist > 0.001f) {
            val s = maxTravel / dist
            Offset(dx * s, dy * s)
        } else {
            Offset(dx, dy)
        }
    }

    fun computeOutput(
        rawTouchMask: Int,
        turboActive: Boolean,
        turboPulseOn: Boolean,
        magicTurboPulseOn: Boolean,
        profile: SystemOverlayProfile,
        system: SpectrumSystem,
        activeMagicProfile: MagicControlProfile?,
        resolvedControlScheme: ResolvedControlScheme?,
        magicWidgets: List<MagicButtonWidget>,
        heldMagicIds: Map<String, Boolean>,
        toggledMagicIds: Map<String, Boolean>,
    ): ResolvedGamepadInput {
        val rawUpPressed = (rawTouchMask and MASK_UP) != 0
        val jumpPressed = (rawTouchMask and MASK_JUMP) != 0
        val upOrJumpPressed = rawUpPressed || jumpPressed
        val downPressed = (rawTouchMask and MASK_DOWN) != 0
        val leftPressed = (rawTouchMask and MASK_LEFT) != 0
        val rightPressed = (rawTouchMask and MASK_RIGHT) != 0
        val fire1Pressed = if (turboActive) turboPulseOn else (rawTouchMask and MASK_FIRE1) != 0
        val fire2Pressed = (rawTouchMask and MASK_FIRE2) != 0

        val mode = SpectrumJoystickMode.fromId(activeMagicProfile?.baseJoystickMode ?: profile.joystickProtocol)
        val autoScheme = if (mode == SpectrumJoystickMode.AUTO) {
            resolvedControlScheme ?: SpectrumGameControlDb.resolveForGame("", system, 0, SpectrumJoystickMode.AUTO)
        } else {
            null
        }

        var desiredJoyMask = when (mode) {
            SpectrumJoystickMode.KEMPSTON,
            SpectrumJoystickMode.FULLER -> buildJoyMask(upOrJumpPressed, downPressed, leftPressed, rightPressed, fire1Pressed, fire2Pressed)
            SpectrumJoystickMode.AUTO -> {
                if (autoScheme != null && autoScheme.useKempston) {
                    buildJoyMask(upOrJumpPressed, downPressed, leftPressed, rightPressed, fire1Pressed, fire2Pressed)
                } else {
                    0
                }
            }
            else -> 0
        }

        val desiredVkeys = buildSet {
            // Dedicated SPACE / ENTER keys (KBD & TAPE are NEVER added here!)
            if ((rawTouchMask and MASK_ENTER) != 0) add(NativeCore.VKEY_ENTER)
            if ((rawTouchMask and MASK_SPACE) != 0) add(NativeCore.VKEY_SPACE)

            when (mode) {
                SpectrumJoystickMode.AUTO -> {
                    val scheme = autoScheme
                    if (scheme != null) {
                        if (leftPressed && scheme.leftVkey != 0) add(scheme.leftVkey)
                        if (rightPressed && scheme.rightVkey != 0) add(scheme.rightVkey)
                        if (rawUpPressed && scheme.upVkey != 0) add(scheme.upVkey)
                        if (downPressed && scheme.downVkey != 0) add(scheme.downVkey)
                        if (fire1Pressed && scheme.fire1Vkey != 0) add(scheme.fire1Vkey)
                        if (fire2Pressed && scheme.fire2Vkey != 0) add(scheme.fire2Vkey)
                        if (jumpPressed) {
                            val jvk = if (scheme.jumpVkey != 0) scheme.jumpVkey else if (!scheme.useKempston) scheme.upVkey else 0
                            if (jvk != 0) add(jvk)
                        }
                    }
                }
                SpectrumJoystickMode.KEMPSTON,
                SpectrumJoystickMode.FULLER -> {
                    // Pure port 0x1F (Kempston) / port 0x7F (Fuller): do not bleed keyboard keys
                }
                SpectrumJoystickMode.SINCLAIR_1 -> {
                    if (leftPressed) add(NativeCore.VKEY_6)
                    if (rightPressed) add(NativeCore.VKEY_7)
                    if (downPressed) add(NativeCore.VKEY_8)
                    if (upOrJumpPressed) add(NativeCore.VKEY_9)
                    if (fire1Pressed) add(NativeCore.VKEY_0)
                    if (fire2Pressed) add(NativeCore.VKEY_SPACE)
                }
                SpectrumJoystickMode.SINCLAIR_2 -> {
                    if (leftPressed) add(NativeCore.VKEY_1)
                    if (rightPressed) add(NativeCore.VKEY_2)
                    if (downPressed) add(NativeCore.VKEY_3)
                    if (upOrJumpPressed) add(NativeCore.VKEY_4)
                    if (fire1Pressed) add(NativeCore.VKEY_5)
                    if (fire2Pressed) add(NativeCore.VKEY_SPACE)
                }
                SpectrumJoystickMode.CURSOR -> {
                    if (leftPressed) add(NativeCore.VKEY_5)
                    if (downPressed) add(NativeCore.VKEY_6)
                    if (upOrJumpPressed) add(NativeCore.VKEY_7)
                    if (rightPressed) add(NativeCore.VKEY_8)
                    if (fire1Pressed) add(NativeCore.VKEY_0)
                    if (fire2Pressed) add(NativeCore.VKEY_SPACE)
                }
                SpectrumJoystickMode.QAOP_SPACE -> {
                    if (upOrJumpPressed) add(NativeCore.VKEY_Q)
                    if (downPressed) add(NativeCore.VKEY_A)
                    if (leftPressed) add(NativeCore.VKEY_O)
                    if (rightPressed) add(NativeCore.VKEY_P)
                    if (fire1Pressed) add(NativeCore.VKEY_SPACE)
                    if (fire2Pressed) add(NativeCore.VKEY_M)
                }
                SpectrumJoystickMode.ZX_KM_ENTER -> {
                    if (leftPressed) add(NativeCore.VKEY_Z)
                    if (rightPressed) add(NativeCore.VKEY_X)
                    if (upOrJumpPressed) add(NativeCore.VKEY_K)
                    if (downPressed) add(NativeCore.VKEY_M)
                    if (fire1Pressed) add(NativeCore.VKEY_SPACE)
                    if (fire2Pressed) add(NativeCore.VKEY_ENTER)
                }
                SpectrumJoystickMode.CUSTOM_KEYS -> {
                    val custom = SpectrumGameControlDb.customScheme(profile)
                    if (leftPressed && custom.leftVkey != 0) add(custom.leftVkey)
                    if (rightPressed && custom.rightVkey != 0) add(custom.rightVkey)
                    if (rawUpPressed && custom.upVkey != 0) add(custom.upVkey)
                    if (downPressed && custom.downVkey != 0) add(custom.downVkey)
                    if (fire1Pressed && custom.fire1Vkey != 0) add(custom.fire1Vkey)
                    if (fire2Pressed && custom.fire2Vkey != 0) add(custom.fire2Vkey)
                    if (jumpPressed) {
                        val jvk = if (custom.jumpVkey != 0) custom.jumpVkey else custom.upVkey
                        if (jvk != 0) add(jvk)
                    }
                }
            }

            // Right Stick directional routing
            if (profile.showRightStick) {
                val rsUp = (rawTouchMask and MASK_RS_UP) != 0
                val rsDown = (rawTouchMask and MASK_RS_DOWN) != 0
                val rsLeft = (rawTouchMask and MASK_RS_LEFT) != 0
                val rsRight = (rawTouchMask and MASK_RS_RIGHT) != 0
                when (RightStickMode.fromId(profile.rightStickMode)) {
                    RightStickMode.KEMPSTON -> {
                        if (rsUp) desiredJoyMask = desiredJoyMask or NativeCore.JOY_UP
                        if (rsDown) desiredJoyMask = desiredJoyMask or NativeCore.JOY_DOWN
                        if (rsLeft) desiredJoyMask = desiredJoyMask or NativeCore.JOY_LEFT
                        if (rsRight) desiredJoyMask = desiredJoyMask or NativeCore.JOY_RIGHT
                    }
                    RightStickMode.SINCLAIR_1 -> {
                        if (rsLeft) add(NativeCore.VKEY_6)
                        if (rsRight) add(NativeCore.VKEY_7)
                        if (rsDown) add(NativeCore.VKEY_8)
                        if (rsUp) add(NativeCore.VKEY_9)
                    }
                    RightStickMode.SINCLAIR_2 -> {
                        if (rsLeft) add(NativeCore.VKEY_1)
                        if (rsRight) add(NativeCore.VKEY_2)
                        if (rsDown) add(NativeCore.VKEY_3)
                        if (rsUp) add(NativeCore.VKEY_4)
                    }
                    RightStickMode.CURSOR -> {
                        if (rsLeft) add(NativeCore.VKEY_5)
                        if (rsDown) add(NativeCore.VKEY_6)
                        if (rsUp) add(NativeCore.VKEY_7)
                        if (rsRight) add(NativeCore.VKEY_8)
                    }
                    RightStickMode.MOUSE -> {
                        if (rsUp) add(NativeCore.VKEY_UP)
                        if (rsDown) add(NativeCore.VKEY_DOWN)
                        if (rsLeft) add(NativeCore.VKEY_LEFT)
                        if (rsRight) add(NativeCore.VKEY_RIGHT)
                    }
                    RightStickMode.CUSTOM_KEYS -> {
                        if (rsUp && profile.rightStickUpVkey != 0) add(profile.rightStickUpVkey)
                        if (rsDown && profile.rightStickDownVkey != 0) add(profile.rightStickDownVkey)
                        if (rsLeft && profile.rightStickLeftVkey != 0) add(profile.rightStickLeftVkey)
                        if (rsRight && profile.rightStickRightVkey != 0) add(profile.rightStickRightVkey)
                    }
                }
            }

            // Custom MagicButtonWidgets
            for (widget in magicWidgets) {
                val active = (heldMagicIds[widget.id] == true) || (toggledMagicIds[widget.id] == true)
                if (!active) continue
                when (widget.actionType) {
                    MagicActionType.KEY -> if (widget.primaryKeyCode != 0) add(widget.primaryKeyCode)
                    MagicActionType.KEY_COMBO -> widget.comboKeyCodes.filter { it != 0 }.forEach { add(it) }
                    MagicActionType.JOYSTICK -> desiredJoyMask = desiredJoyMask or widget.joyMask
                    MagicActionType.TURBO_KEY -> if (magicTurboPulseOn && widget.primaryKeyCode != 0) add(widget.primaryKeyCode)
                    MagicActionType.TEXT_MACRO, MagicActionType.EMULATOR_ACTION -> Unit
                }
            }
        }

        return ResolvedGamepadInput(desiredJoyMask, desiredVkeys)
    }

    private fun buildJoyMask(
        up: Boolean,
        down: Boolean,
        left: Boolean,
        right: Boolean,
        fire1: Boolean,
        fire2: Boolean,
    ): Int {
        var m = 0
        if (up) m = m or NativeCore.JOY_UP
        if (down) m = m or NativeCore.JOY_DOWN
        if (left) m = m or NativeCore.JOY_LEFT
        if (right) m = m or NativeCore.JOY_RIGHT
        if (fire1) m = m or NativeCore.JOY_FIRE1
        if (fire2) m = m or NativeCore.JOY_FIRE2
        return m
    }
}
