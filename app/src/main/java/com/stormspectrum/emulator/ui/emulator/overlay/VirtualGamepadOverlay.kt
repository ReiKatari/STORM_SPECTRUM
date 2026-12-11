package com.stormspectrum.emulator.ui.emulator.overlay
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SwapVert
import com.stormspectrum.emulator.data.SpectrumPrefs

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.MotionEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.data.ResolvedControlScheme
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.model.MagicActionType
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicControlProfile
import com.stormspectrum.emulator.model.MagicEmulatorAction
import com.stormspectrum.emulator.model.MagicWidgetShape
import com.stormspectrum.emulator.model.OverlayLayoutPreset
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import kotlinx.coroutines.delay
import ru.stormgames.spectrum.NativeCore
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import androidx.compose.animation.core.tween

private const val MASK_UP = 1 shl 0
private const val MASK_DOWN = 1 shl 1
private const val MASK_LEFT = 1 shl 2
private const val MASK_RIGHT = 1 shl 3
private const val MASK_FIRE1 = 1 shl 4
private const val MASK_FIRE2 = 1 shl 5
private const val MASK_JUMP = 1 shl 6
private const val MASK_TURBO = 1 shl 7
private const val MASK_ENTER = 1 shl 8
private const val MASK_SPACE = 1 shl 9
private const val MASK_KBD = 1 shl 10
private const val MASK_TAPE = 1 shl 11
private const val MASK_RS_UP = 1 shl 12
private const val MASK_RS_DOWN = 1 shl 13
private const val MASK_RS_LEFT = 1 shl 14
private const val MASK_RS_RIGHT = 1 shl 15
private const val DPAD_DIRECTION_MASK = MASK_UP or MASK_DOWN or MASK_LEFT or MASK_RIGHT
private const val RIGHT_STICK_DIRECTION_MASK = MASK_RS_UP or MASK_RS_DOWN or MASK_RS_LEFT or MASK_RS_RIGHT

private fun resolveVibrator(context: Context): Vibrator? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
}.getOrNull()

private fun triggerHapticTick(vibrator: Vibrator?, enabled: Boolean) {
    if (!enabled || vibrator == null) return
    runCatching {
        if (vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createOneShot(14L, 90))
        }
    }
}

private enum class QuickActionId {
    REWIND,
    FAST_FORWARD,
    QUICK_SAVE,
    QUICK_LOAD,
    MENU,
    SCREENSHOT,
    RESET,
}

private data class ResolvedControlRects(
    val dpadCenter: Offset,
    val dpadRadius: Float,
    val rightStickCenter: Offset,
    val rightStickRadius: Float,
    val btnFire1Center: Offset,
    val btnFire1Radius: Float,
    val btnFire2Center: Offset,
    val btnFire2Radius: Float,
    val btnJumpCenter: Offset,
    val btnJumpRadius: Float,
    val btnTurboCenter: Offset,
    val btnTurboRadius: Float,
    val spaceCenter: Offset,
    val spaceW: Float,
    val spaceH: Float,
    val enterCenter: Offset,
    val enterW: Float,
    val enterH: Float,
    val kbdCenter: Offset,
    val kbdW: Float,
    val kbdH: Float,
    val tapeCenter: Offset,
    val tapeW: Float,
    val tapeH: Float,
    val menuCenter: Offset,
    val menuBtnRadius: Float,
    val rewindCenter: Offset,
    val rewindBtnRadius: Float,
    val fastForwardCenter: Offset,
    val fastForwardBtnRadius: Float,
    val quickSaveCenter: Offset,
    val quickSaveBtnRadius: Float,
    val quickLoadCenter: Offset,
    val quickLoadBtnRadius: Float,
    val screenshotCenter: Offset,
    val screenshotBtnRadius: Float,
)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun VirtualGamepadOverlay(
    system: SpectrumSystem,
    profile: SystemOverlayProfile,
    fastForwardActive: Boolean,
    keyboardVisible: Boolean,
    onJoystickMaskChanged: (Int) -> Unit,
    onKeyEvent: (vkey: Int, pressed: Boolean) -> Unit,
    onToggleKeyboard: () -> Unit,
    onOpenTapeDeck: () -> Unit,
    onMenuClick: () -> Unit,
    onRewindClick: () -> Unit,
    onFastForwardToggle: () -> Unit,
    onQuickSaveClick: () -> Unit,
    onQuickLoadClick: () -> Unit,
    onScreenshotClick: () -> Unit = {},
    onResetClick: () -> Unit = {},
    activeMagicProfile: MagicControlProfile? = null,
    resolvedControlScheme: ResolvedControlScheme? = null,
    onTypeMacro: (String) -> Unit = {},
    onEmulatorAction: (MagicEmulatorAction) -> Unit = {},
    modifier: Modifier = Modifier,
    hideGameplayControls: Boolean = false,
) {
    val context = LocalContext.current
    val vibrator = remember(context) { resolveVibrator(context) }
    val style = remember(profile.buttonStyle, profile.customAccentColorHex) { OverlayCustomizationKit.applyAccentTint(ButtonThemeManager.resolve(profile.buttonStyle), profile.customAccentColorHex) }
    val preset = OverlayLayoutPreset.fromKey(profile.layoutPreset)
    val baseAlpha = (profile.opacityPercent.coerceIn(20, 100) / 100f)
    val effectiveAlpha = if (preset == OverlayLayoutPreset.FLOATING_GLASS) {
        (baseAlpha * 0.84f).coerceIn(0.20f, 0.92f)
    } else {
        baseAlpha
    }
    val baseScale = (profile.scalePercent.coerceIn(70, 145) / 100f)
    val showTapeButton = profile.showTapeBtn && system.hasTapeDeck
    val hideStandardPad = (activeMagicProfile?.hideDefaultGamepad == true) || hideGameplayControls
    val magicWidgets = if (hideGameplayControls) emptyList() else activeMagicProfile?.widgets.orEmpty()

    var rawTouchMask by remember { mutableIntStateOf(0) }
    val pointerButtons = remember { mutableMapOf<Int, Int>() }
    val quickBounds = remember { mutableStateMapOf<QuickActionId, Rect>() }
    val pointerQuickButtons = remember { mutableMapOf<Int, QuickActionId>() }
    val quickCallbacks = remember { mutableMapOf<QuickActionId, () -> Unit>() }

    // Magic custom buttons touch/toggle state
    val magicBounds = remember { mutableStateMapOf<String, Rect>() }
    val pointerMagicWidgets = remember { mutableMapOf<Int, String>() }
    val heldMagicIds = remember { mutableStateMapOf<String, Boolean>() }
    val toggledMagicIds = remember { mutableStateMapOf<String, Boolean>() }
    var magicStateEpoch by remember { mutableIntStateOf(0) }

    var stickDx by remember { mutableFloatStateOf(0f) }
    var stickDy by remember { mutableFloatStateOf(0f) }
    var stickPointerId by remember { mutableIntStateOf(-1) }
    val stickDxProvider = remember { { stickDx } }
    val stickDyProvider = remember { { stickDy } }

    var rightStickDx by remember { mutableFloatStateOf(0f) }
    var rightStickDy by remember { mutableFloatStateOf(0f) }
    var rightStickPointerId by remember { mutableIntStateOf(-1) }
    val rightStickDxProvider = remember { { rightStickDx } }
    val rightStickDyProvider = remember { { rightStickDy } }

    LaunchedEffect(activeMagicProfile?.id, hideStandardPad) {
        toggledMagicIds.clear()
        heldMagicIds.clear()
        pointerMagicWidgets.clear()
        if (hideStandardPad) {
            pointerButtons.clear()
            rawTouchMask = 0
            stickPointerId = -1
            stickDx = 0f
            stickDy = 0f
            rightStickPointerId = -1
            rightStickDx = 0f
            rightStickDy = 0f
        }
        magicStateEpoch++
    }

    // Turbo Fire Auto-Pulse (~15 Hz) without blocking touch tracking
    val turboButtonHeld = (rawTouchMask and MASK_TURBO) != 0
    val fire1Held = (rawTouchMask and MASK_FIRE1) != 0
    val turboActive = turboButtonHeld || (profile.turboFireEnabled && fire1Held)
    var turboPulseOn by remember { mutableStateOf(false) }

    LaunchedEffect(turboActive) {
        if (!turboActive) {
            turboPulseOn = false
            return@LaunchedEffect
        }
        while (true) {
            turboPulseOn = true
            delay(33L)
            turboPulseOn = false
            delay(33L)
        }
    }

    val anyMagicTurboActive = remember(magicWidgets, magicStateEpoch) {
        magicWidgets.any { w ->
            w.actionType == MagicActionType.TURBO_KEY &&
                ((heldMagicIds[w.id] == true) || (toggledMagicIds[w.id] == true))
        }
    }
    var magicTurboPulseOn by remember { mutableStateOf(false) }
    LaunchedEffect(anyMagicTurboActive) {
        if (!anyMagicTurboActive) {
            magicTurboPulseOn = false
            return@LaunchedEffect
        }
        while (true) {
            magicTurboPulseOn = true
            delay(33L)
            magicTurboPulseOn = false
            delay(33L)
        }
    }

    val visualMask = if (turboActive) {
        if (turboPulseOn) rawTouchMask or MASK_FIRE1 else rawTouchMask and MASK_FIRE1.inv()
    } else {
        rawTouchMask
    }
    val visualMaskProvider = rememberUpdatedState(visualMask)
    val touchMaskProvider = remember { { visualMaskProvider.value } }

    // Sync joystick protocol, Smart Auto scheme, magic widgets & keyboard keys to NativeCore cleanly
    val latestOnJoy by rememberUpdatedState(onJoystickMaskChanged)
    val latestOnKey by rememberUpdatedState(onKeyEvent)
    val latestOnTypeMacro by rememberUpdatedState(onTypeMacro)
    val latestOnEmulatorAction by rememberUpdatedState(onEmulatorAction)
    var lastSentJoyMask by remember { mutableIntStateOf(0) }
    val lastSentVkeys = remember { mutableSetOf<Int>() }

    LaunchedEffect(
        rawTouchMask,
        turboActive,
        turboPulseOn,
        magicTurboPulseOn,
        magicStateEpoch,
        profile.joystickProtocol,
        profile.showRightStick,
        profile.rightStickMode,
        profile.rightStickUpVkey,
        profile.rightStickDownVkey,
        profile.rightStickLeftVkey,
        profile.rightStickRightVkey,
        activeMagicProfile,
        resolvedControlScheme,
        system,
    ) {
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
            SpectrumJoystickMode.KEMPSTON -> {
                var m = 0
                if (upOrJumpPressed) m = m or NativeCore.JOY_UP
                if (downPressed) m = m or NativeCore.JOY_DOWN
                if (leftPressed) m = m or NativeCore.JOY_LEFT
                if (rightPressed) m = m or NativeCore.JOY_RIGHT
                if (fire1Pressed) m = m or NativeCore.JOY_FIRE1
                if (fire2Pressed) m = m or NativeCore.JOY_FIRE2
                m
            }
            SpectrumJoystickMode.AUTO -> {
                val scheme = autoScheme!!
                if (scheme.useKempston) {
                    var m = 0
                    if (rawUpPressed || jumpPressed) m = m or NativeCore.JOY_UP
                    if (downPressed) m = m or NativeCore.JOY_DOWN
                    if (leftPressed) m = m or NativeCore.JOY_LEFT
                    if (rightPressed) m = m or NativeCore.JOY_RIGHT
                    if (fire1Pressed) m = m or NativeCore.JOY_FIRE1
                    if (fire2Pressed) m = m or NativeCore.JOY_FIRE2
                    m
                } else {
                    0
                }
            }
            else -> 0
        }

        val desiredVkeys = buildSet {
            if ((rawTouchMask and MASK_ENTER) != 0) add(NativeCore.VKEY_ENTER)
            if ((rawTouchMask and MASK_SPACE) != 0) add(NativeCore.VKEY_SPACE)
            when (mode) {
                SpectrumJoystickMode.AUTO -> {
                    val scheme = autoScheme!!
                    if (!scheme.useKempston) {
                        if (leftPressed && scheme.leftVkey != 0) add(scheme.leftVkey)
                        if (rightPressed && scheme.rightVkey != 0) add(scheme.rightVkey)
                        if (rawUpPressed && scheme.upVkey != 0) add(scheme.upVkey)
                        if (downPressed && scheme.downVkey != 0) add(scheme.downVkey)
                        if (fire1Pressed && scheme.fire1Vkey != 0) add(scheme.fire1Vkey)
                        if (fire2Pressed && scheme.fire2Vkey != 0) add(scheme.fire2Vkey)
                        if (jumpPressed) {
                            val jvk = if (scheme.jumpVkey != 0) scheme.jumpVkey else scheme.upVkey
                            if (jvk != 0) add(jvk)
                        }
                    } else {
                        // Mirror D-Pad & Fire to Sinclair Interface II keys when no custom key is bound so REDEFINE KEYS always responds
                        if (leftPressed) add(if (scheme.leftVkey != 0) scheme.leftVkey else NativeCore.VKEY_6)
                        if (rightPressed) add(if (scheme.rightVkey != 0) scheme.rightVkey else NativeCore.VKEY_7)
                        if (downPressed) add(if (scheme.downVkey != 0) scheme.downVkey else NativeCore.VKEY_8)
                        if (rawUpPressed) add(if (scheme.upVkey != 0) scheme.upVkey else NativeCore.VKEY_9)
                        if (fire1Pressed) add(if (scheme.fire1Vkey != 0) scheme.fire1Vkey else NativeCore.VKEY_0)
                        if (fire2Pressed) add(if (scheme.fire2Vkey != 0) scheme.fire2Vkey else NativeCore.VKEY_SPACE)
                        if (jumpPressed) add(if (scheme.jumpVkey != 0) scheme.jumpVkey else NativeCore.VKEY_9)
                    }
                }
                SpectrumJoystickMode.KEMPSTON -> {
                    if (leftPressed) add(NativeCore.VKEY_6)
                    if (rightPressed) add(NativeCore.VKEY_7)
                    if (downPressed) add(NativeCore.VKEY_8)
                    if (upOrJumpPressed) add(NativeCore.VKEY_9)
                    if (fire1Pressed) add(NativeCore.VKEY_0)
                    if (fire2Pressed) add(NativeCore.VKEY_SPACE)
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
            }

            // Merge Right Stick directional output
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

            // Merge active MagicButtonWidgets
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

        if (desiredJoyMask != lastSentJoyMask) {
            lastSentJoyMask = desiredJoyMask
            latestOnJoy(desiredJoyMask)
        }
        for (vk in lastSentVkeys) {
            if (vk !in desiredVkeys) latestOnKey(vk, false)
        }
        for (vk in desiredVkeys) {
            if (vk !in lastSentVkeys) latestOnKey(vk, true)
        }
        lastSentVkeys.clear()
        lastSentVkeys.addAll(desiredVkeys)
    }

    // Fast-Forward Hold vs Toggle tracking
    val latestFastForwardActive by rememberUpdatedState(fastForwardActive)
    val latestHoldMode by rememberUpdatedState(profile.fastForwardHoldMode)
    val latestOnFfToggle by rememberUpdatedState(onFastForwardToggle)
    var ffHeldLocally by remember { mutableStateOf(false) }

    fun handleFfPressStart() {
        triggerHapticTick(vibrator, profile.hapticsEnabled)
        if (latestHoldMode) {
            ffHeldLocally = true
            if (!latestFastForwardActive) latestOnFfToggle()
        } else {
            latestOnFfToggle()
        }
    }

    fun handleFfPressEnd() {
        if (ffHeldLocally) {
            ffHeldLocally = false
            if (latestHoldMode && latestFastForwardActive) latestOnFfToggle()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (lastSentJoyMask != 0) {
                lastSentJoyMask = 0
                latestOnJoy(0)
            }
            if (lastSentVkeys.isNotEmpty()) {
                for (vk in lastSentVkeys) latestOnKey(vk, false)
                lastSentVkeys.clear()
            }
            if (ffHeldLocally && latestFastForwardActive) {
                ffHeldLocally = false
                latestOnFfToggle()
            }
        }
    }

    val latestOnToggleKeyboard by rememberUpdatedState(onToggleKeyboard)
    val latestOnOpenTapeDeck by rememberUpdatedState(onOpenTapeDeck)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val isLandscape = w > h
        val layout = if (isLandscape) profile.landscapeControls else profile.portraitControls

        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val safeCutout = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        val safeLeftPx = safeCutout.getLeft(density, layoutDirection).toFloat()
        val safeTopPx = safeCutout.getTop(density).toFloat()
        val safeRightPx = safeCutout.getRight(density, layoutDirection).toFloat()
        val safeBottomPx = safeCutout.getBottom(density).toFloat()

        val rects = remember(
            w, h, isLandscape, preset, profile, baseScale, layout,
            safeLeftPx, safeTopPx, safeRightPx, safeBottomPx,
        ) {
            val minDim = minOf(w, h)
            fun dpToPx(dp: Float): Float = dp * density.density
            val dpadScale = layout.dpadPos.scale.coerceIn(0.6f, 1.8f)
            val stickScale = layout.rightStickPos.scale.coerceIn(0.6f, 1.8f)
            val fireScale = layout.fireClusterPos.scale.coerceIn(0.6f, 1.8f)
            val dpadR = (minDim * 0.175f * baseScale * dpadScale)
                .coerceIn(dpToPx(24f), dpToPx(72f) * baseScale.coerceAtLeast(1f) * dpadScale.coerceAtLeast(1f))
            val rightStickR = (minDim * 0.160f * baseScale * stickScale)
                .coerceIn(dpToPx(22f), dpToPx(68f) * baseScale.coerceAtLeast(1f) * stickScale.coerceAtLeast(1f))
            val fireR = (minDim * 0.092f * baseScale * fireScale)
                .coerceIn(dpToPx(16f), dpToPx(38f) * baseScale.coerceAtLeast(1f) * fireScale.coerceAtLeast(1f))
            val f1R = if (profile.separateFireButtons) {
                val s = layout.btnFire1Pos.scale.coerceIn(0.6f, 1.8f)
                (minDim * 0.092f * baseScale * s)
                    .coerceIn(dpToPx(16f), dpToPx(38f) * baseScale.coerceAtLeast(1f) * s.coerceAtLeast(1f))
            } else {
                fireR
            }
            val f2R = if (profile.separateFireButtons) {
                val s = layout.btnFire2Pos.scale.coerceIn(0.6f, 1.8f)
                (minDim * 0.092f * baseScale * s)
                    .coerceIn(dpToPx(16f), dpToPx(38f) * baseScale.coerceAtLeast(1f) * s.coerceAtLeast(1f))
            } else {
                fireR
            }
            val basePillW = (minDim * 0.165f * baseScale).coerceIn(dpToPx(34f), dpToPx(68f) * baseScale.coerceAtLeast(1f))
            val spaceW = (basePillW * layout.spacePos.scale.coerceIn(0.70f, 1.40f))
                .coerceIn(dpToPx(26f), dpToPx(92f) * baseScale.coerceAtLeast(1f))
            val spaceH = spaceW * 0.40f
            val enterW = (basePillW * layout.enterPos.scale.coerceIn(0.70f, 1.40f))
                .coerceIn(dpToPx(26f), dpToPx(92f) * baseScale.coerceAtLeast(1f))
            val enterH = enterW * 0.40f
            val baseShW = (minDim * 0.240f * baseScale).coerceIn(dpToPx(44f), dpToPx(96f) * baseScale.coerceAtLeast(1f))
            val kbdW = (baseShW * layout.keyboardTogglePos.scale.coerceIn(0.70f, 1.40f))
                .coerceIn(dpToPx(32f), dpToPx(120f) * baseScale.coerceAtLeast(1f))
            val kbdH = kbdW * 0.40f
            val tapeW = (baseShW * layout.tapeQuickPos.scale.coerceIn(0.70f, 1.40f))
                .coerceIn(dpToPx(32f), dpToPx(120f) * baseScale.coerceAtLeast(1f))
            val tapeH = tapeW * 0.40f
            val jumpR = (fireR * 0.84f * layout.btnJumpPos.scale)
                .coerceIn(dpToPx(14f), dpToPx(34f) * baseScale.coerceAtLeast(1f))
            val turboR = (fireR * 0.84f * layout.btnTurboPos.scale)
                .coerceIn(dpToPx(14f), dpToPx(34f) * baseScale.coerceAtLeast(1f))
            val qBaseR = (minDim * 0.052f * baseScale).coerceIn(dpToPx(12f), dpToPx(23f) * baseScale.coerceAtLeast(1f))
            fun qScaledR(pos: com.stormspectrum.emulator.model.CustomControlPos): Float =
                (qBaseR * pos.scale.coerceIn(0.70f, 1.40f)).coerceIn(dpToPx(10f), dpToPx(32f) * baseScale.coerceAtLeast(1f))
            val menuR = qScaledR(layout.menuBtnPos)
            val rewindR = qScaledR(layout.rewindBtnPos)
            val ffR = qScaledR(layout.fastForwardBtnPos)
            val qSaveR = qScaledR(layout.quickSaveBtnPos)
            val qLoadR = qScaledR(layout.quickLoadBtnPos)
            val shotR = qScaledR(layout.screenshotBtnPos)

            val dpadC: Offset
            val rightStickC = Offset(w * layout.rightStickPos.xFraction, h * layout.rightStickPos.yFraction)
            val fireBase: Offset
            val spaceC: Offset
            val enterC: Offset
            val kbdC: Offset
            val tapeC: Offset

            when (preset) {
                OverlayLayoutPreset.CUSTOM, OverlayLayoutPreset.CLASSIC_ARCADE -> {
                    dpadC = Offset(w * layout.dpadPos.xFraction, h * layout.dpadPos.yFraction)
                    fireBase = Offset(w * layout.fireClusterPos.xFraction, h * layout.fireClusterPos.yFraction)
                    spaceC = Offset(w * layout.spacePos.xFraction, h * layout.spacePos.yFraction)
                    enterC = Offset(w * layout.enterPos.xFraction, h * layout.enterPos.yFraction)
                    kbdC = Offset(w * layout.keyboardTogglePos.xFraction, h * layout.keyboardTogglePos.yFraction)
                    tapeC = Offset(w * layout.tapeQuickPos.xFraction, h * layout.tapeQuickPos.yFraction)
                }
                OverlayLayoutPreset.WIDE_GRIP -> {
                    dpadC = Offset(w * (if (isLandscape) 0.095f else 0.170f), h * (if (isLandscape) 0.605f else 0.740f))
                    fireBase = Offset(w * (if (isLandscape) 0.905f else 0.830f), h * (if (isLandscape) 0.605f else 0.740f))
                    spaceC = Offset(w * (if (isLandscape) 0.095f else 0.330f), h * (if (isLandscape) 0.905f else 0.922f))
                    enterC = Offset(w * (if (isLandscape) 0.905f else 0.670f), h * (if (isLandscape) 0.905f else 0.922f))
                    kbdC = Offset(w * (if (isLandscape) 0.095f else 0.170f), h * (if (isLandscape) 0.335f else 0.560f))
                    tapeC = Offset(w * (if (isLandscape) 0.905f else 0.830f), h * (if (isLandscape) 0.335f else 0.560f))
                }
                OverlayLayoutPreset.COMPACT_MINIMAL -> {
                    dpadC = Offset(w * (if (isLandscape) 0.105f else 0.185f), h * (if (isLandscape) 0.635f else 0.760f))
                    fireBase = Offset(w * (if (isLandscape) 0.895f else 0.815f), h * (if (isLandscape) 0.635f else 0.760f))
                    spaceC = Offset(w * (if (isLandscape) 0.105f else 0.340f), h * (if (isLandscape) 0.915f else 0.930f))
                    enterC = Offset(w * (if (isLandscape) 0.895f else 0.660f), h * (if (isLandscape) 0.915f else 0.930f))
                    kbdC = Offset(w * (if (isLandscape) 0.105f else 0.185f), h * (if (isLandscape) 0.365f else 0.580f))
                    tapeC = Offset(w * (if (isLandscape) 0.895f else 0.815f), h * (if (isLandscape) 0.365f else 0.580f))
                }
                OverlayLayoutPreset.FLOATING_GLASS -> {
                    dpadC = Offset(w * (if (isLandscape) 0.110f else 0.190f), h * (if (isLandscape) 0.610f else 0.745f))
                    fireBase = Offset(w * (if (isLandscape) 0.890f else 0.810f), h * (if (isLandscape) 0.610f else 0.745f))
                    spaceC = Offset(w * (if (isLandscape) 0.110f else 0.335f), h * (if (isLandscape) 0.900f else 0.920f))
                    enterC = Offset(w * (if (isLandscape) 0.890f else 0.665f), h * (if (isLandscape) 0.900f else 0.920f))
                    kbdC = Offset(w * (if (isLandscape) 0.110f else 0.190f), h * (if (isLandscape) 0.340f else 0.565f))
                    tapeC = Offset(w * (if (isLandscape) 0.890f else 0.810f), h * (if (isLandscape) 0.340f else 0.565f))
                }
            }

            fun clampCircle(pt: Offset, r: Float, pad: Float = 8f): Offset {
                val minX = safeLeftPx + r + pad
                val maxX = (w - safeRightPx - r - pad).coerceAtLeast(minX)
                val minY = safeTopPx + r + pad
                val maxY = (h - safeBottomPx - r - pad).coerceAtLeast(minY)
                return Offset(pt.x.coerceIn(minX, maxX), pt.y.coerceIn(minY, maxY))
            }

            fun clampBox(pt: Offset, halfW: Float, halfH: Float, pad: Float = 8f): Offset {
                val minX = safeLeftPx + halfW + pad
                val maxX = (w - safeRightPx - halfW - pad).coerceAtLeast(minX)
                val minY = safeTopPx + halfH + pad
                val maxY = (h - safeBottomPx - halfH - pad).coerceAtLeast(minY)
                return Offset(pt.x.coerceIn(minX, maxX), pt.y.coerceIn(minY, maxY))
            }

            val btnFire1: Offset
            val btnFire2: Offset
            if (profile.separateFireButtons) {
                btnFire1 = clampCircle(Offset(w * layout.btnFire1Pos.xFraction, h * layout.btnFire1Pos.yFraction), f1R)
                btnFire2 = clampCircle(Offset(w * layout.btnFire2Pos.xFraction, h * layout.btnFire2Pos.yFraction), f2R)
            } else {
                val spacingFactor = (profile.fireSpacingPercent.coerceIn(100, 180) / 100f)
                val halfDist = fireR * 1.12f * spacingFactor
                val dx = halfDist * 0.86f
                val dy = halfDist * 0.51f
                val minBaseX = safeLeftPx + fireR + dx + 10f
                val maxBaseX = (w - safeRightPx - fireR - dx - 10f).coerceAtLeast(minBaseX)
                val clampedBaseX = fireBase.x.coerceIn(minBaseX, maxBaseX)
                btnFire2 = clampCircle(Offset(clampedBaseX - dx, fireBase.y + dy), fireR)
                btnFire1 = clampCircle(Offset(clampedBaseX + dx, fireBase.y - dy), fireR)
            }

            fun clampQuick(xf: Float, yf: Float, r: Float): Offset = clampCircle(Offset(w * xf, h * yf), r, 6f)

        val effDpadSwap = if (profile.swapDpadAndStick) Offset(dpadC.x, (safeTopPx + (h - safeTopPx - safeBottomPx) * (if (isLandscape) 0.56f else 0.64f)).coerceIn(safeTopPx + dpadR + 8f, (h - safeBottomPx - dpadR - 8f).coerceAtLeast(safeTopPx + dpadR + 8f))) else dpadC
            ResolvedControlRects(
                dpadCenter = clampCircle(effDpadSwap, dpadR),
                dpadRadius = dpadR,
                rightStickCenter = clampCircle(rightStickC, rightStickR),
                rightStickRadius = rightStickR,
                btnFire1Center = btnFire1,
                btnFire1Radius = f1R,
                btnFire2Center = btnFire2,
                btnFire2Radius = f2R,
                btnJumpCenter = clampCircle(Offset(w * layout.btnJumpPos.xFraction, h * layout.btnJumpPos.yFraction), jumpR),
                btnJumpRadius = jumpR,
                btnTurboCenter = clampCircle(Offset(w * layout.btnTurboPos.xFraction, h * layout.btnTurboPos.yFraction), turboR),
                btnTurboRadius = turboR,
                spaceCenter = clampBox(spaceC, spaceW * 0.55f, spaceH, 6f),
                spaceW = spaceW,
                spaceH = spaceH,
                enterCenter = clampBox(enterC, enterW * 0.55f, enterH, 6f),
                enterW = enterW,
                enterH = enterH,
                kbdCenter = clampBox(kbdC, kbdW * 0.50f, kbdH * 0.50f, 8f),
                kbdW = kbdW,
                kbdH = kbdH,
                tapeCenter = clampBox(tapeC, tapeW * 0.50f, tapeH * 0.50f, 8f),
                tapeW = tapeW,
                tapeH = tapeH,
                menuCenter = clampQuick(layout.menuBtnPos.xFraction, layout.menuBtnPos.yFraction, menuR),
                menuBtnRadius = menuR,
                rewindCenter = clampQuick(layout.rewindBtnPos.xFraction, layout.rewindBtnPos.yFraction, rewindR),
                rewindBtnRadius = rewindR,
                fastForwardCenter = clampQuick(layout.fastForwardBtnPos.xFraction, layout.fastForwardBtnPos.yFraction, ffR),
                fastForwardBtnRadius = ffR,
                quickSaveCenter = clampQuick(layout.quickSaveBtnPos.xFraction, layout.quickSaveBtnPos.yFraction, qSaveR),
                quickSaveBtnRadius = qSaveR,
                quickLoadCenter = clampQuick(layout.quickLoadBtnPos.xFraction, layout.quickLoadBtnPos.yFraction, qLoadR),
                quickLoadBtnRadius = qLoadR,
                screenshotCenter = clampQuick(layout.screenshotBtnPos.xFraction, layout.screenshotBtnPos.yFraction, shotR),
                screenshotBtnRadius = shotR,
            )
        }

        fun resolveAnalogAngleMask(dx: Float, dy: Float, radius: Float, upBit: Int, downBit: Int, leftBit: Int, rightBit: Int): Int {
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

        fun resolveDirectionalMask(dx: Float, dy: Float): Int {
            if (profile.useAnalogStick) {
                return resolveAnalogAngleMask(dx, dy, rects.dpadRadius, MASK_UP, MASK_DOWN, MASK_LEFT, MASK_RIGHT)
            }
            val dead = rects.dpadRadius * 0.22f
            var mask = 0
            if (dx < -dead) mask = mask or MASK_LEFT
            if (dx > dead) mask = mask or MASK_RIGHT
            if (dy < -dead) mask = mask or MASK_UP
            if (dy > dead) mask = mask or MASK_DOWN
            return mask
        }

        fun resolveRightStickMask(dx: Float, dy: Float): Int =
            resolveAnalogAngleMask(dx, dy, rects.rightStickRadius, MASK_RS_UP, MASK_RS_DOWN, MASK_RS_LEFT, MASK_RS_RIGHT)

        fun updateStickDisplacement(dx: Float, dy: Float) {
            val maxTravel = rects.dpadRadius * 0.44f
            val dist = hypot(dx, dy)
            if (dist > maxTravel && dist > 0.001f) {
                val s = maxTravel / dist
                stickDx = dx * s
                stickDy = dy * s
            } else {
                stickDx = dx
                stickDy = dy
            }
        }

        fun updateRightStickDisplacement(dx: Float, dy: Float) {
            val maxTravel = rects.rightStickRadius * 0.44f
            val dist = hypot(dx, dy)
            if (dist > maxTravel && dist > 0.001f) {
                val s = maxTravel / dist
                rightStickDx = dx * s
                rightStickDy = dy * s
            } else {
                rightStickDx = dx
                rightStickDy = dy
            }
        }

        fun resolveNonDpadMaskAt(pt: Offset): Int {
            fun distSqTo(c: Offset): Float {
                val cx = pt.x - c.x
                val cy = pt.y - c.y
                return cx * cx + cy * cy
            }
            val f1HitR2 = (rects.btnFire1Radius * 1.16f) * (rects.btnFire1Radius * 1.16f)
            val f2HitR2 = (rects.btnFire2Radius * 1.16f) * (rects.btnFire2Radius * 1.16f)
            val d1 = if (profile.showFire1Btn) distSqTo(rects.btnFire1Center) else Float.MAX_VALUE
            val d2 = if (profile.showFire2Btn) distSqTo(rects.btnFire2Center) else Float.MAX_VALUE
            if (d1 <= f1HitR2 && d2 <= f2HitR2) {
                return if (d1 <= d2) MASK_FIRE1 else MASK_FIRE2
            }
            if (d1 <= f1HitR2) return MASK_FIRE1
            if (d2 <= f2HitR2) return MASK_FIRE2

            if (profile.showJumpBtn) {
                val jR2 = (rects.btnJumpRadius * 1.16f) * (rects.btnJumpRadius * 1.16f)
                if (distSqTo(rects.btnJumpCenter) <= jR2) return MASK_JUMP
            }
            if (profile.showTurboBtn) {
                val tR2 = (rects.btnTurboRadius * 1.16f) * (rects.btnTurboRadius * 1.16f)
                if (distSqTo(rects.btnTurboCenter) <= tR2) return MASK_TURBO
            }

            fun insideRect(c: Offset, rw: Float, rh: Float): Boolean =
                abs(pt.x - c.x) <= rw * 0.60f && abs(pt.y - c.y) <= rh * 0.85f

            if (profile.showSpaceBtn && insideRect(rects.spaceCenter, rects.spaceW, rects.spaceH)) return MASK_SPACE
            if (profile.showEnterBtn && insideRect(rects.enterCenter, rects.enterW, rects.enterH)) return MASK_ENTER
            if (profile.showKeyboardBtn && insideRect(rects.kbdCenter, rects.kbdW, rects.kbdH)) return MASK_KBD
            if (showTapeButton && insideRect(rects.tapeCenter, rects.tapeW, rects.tapeH)) return MASK_TAPE
            return 0
        }

        fun isInsideDpadArea(pt: Offset, radiusMultiplier: Float = 1.25f): Boolean {
            if (hideStandardPad || !profile.showDpad) return false
            val dx = pt.x - rects.dpadCenter.x
            val dy = pt.y - rects.dpadCenter.y
            val hitR = rects.dpadRadius * radiusMultiplier
            return dx * dx + dy * dy <= hitR * hitR
        }

        fun isInsideRightStickArea(pt: Offset, radiusMultiplier: Float = 1.25f): Boolean {
            if (hideStandardPad || !profile.showRightStick) return false
            val dx = pt.x - rects.rightStickCenter.x
            val dy = pt.y - rects.rightStickCenter.y
            val hitR = rects.rightStickRadius * radiusMultiplier
            return dx * dx + dy * dy <= hitR * hitR
        }

        fun dispatchQuickActionAt(pt: Offset): QuickActionId? {
            for ((id, rect) in quickBounds) {
                if (rect.contains(pt)) {
                    if (id == QuickActionId.FAST_FORWARD && latestHoldMode) {
                        handleFfPressStart()
                    } else {
                        quickCallbacks[id]?.invoke()
                    }
                    return id
                }
            }
            return null
        }

        fun resolveMagicWidgetAt(pt: Offset): MagicButtonWidget? {
            for (i in magicWidgets.indices.reversed()) {
                val widget = magicWidgets[i]
                val rect = magicBounds[widget.id] ?: continue
                if (rect.inflate(6f).contains(pt)) return widget
            }
            return null
        }

        fun refreshMagicHeldState() {
            val activeIds = pointerMagicWidgets.values.toSet()
            var dirty = false
            for (k in heldMagicIds.keys.toList()) {
                if (k !in activeIds) {
                    heldMagicIds.remove(k)
                    dirty = true
                }
            }
            for (id in activeIds) {
                if (heldMagicIds[id] != true) {
                    heldMagicIds[id] = true
                    dirty = true
                }
            }
            if (dirty) magicStateEpoch++
        }

        // Multi-touch surface capturing all physical-style virtual buttons & custom Magic widgets
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(effectiveAlpha)
                .pointerInteropFilter { ev ->
                    val action = ev.actionMasked
                    val idx = ev.actionIndex
                    var changed = false
                    when (action) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                            val pid = ev.getPointerId(idx)
                            val pt = Offset(ev.getX(idx), ev.getY(idx))
                            val quickId = dispatchQuickActionAt(pt)
                            val magicHit = if (quickId == null) resolveMagicWidgetAt(pt) else null
                            if (quickId != null) {
                                pointerQuickButtons[pid] = quickId
                            } else if (magicHit != null) {
                                triggerHapticTick(vibrator, profile.hapticsEnabled)
                                if (magicHit.actionType == MagicActionType.TEXT_MACRO) {
                                    latestOnTypeMacro(magicHit.macroText)
                                    pointerMagicWidgets[pid] = magicHit.id
                                    refreshMagicHeldState()
                                } else if (magicHit.actionType == MagicActionType.EMULATOR_ACTION) {
                                    latestOnEmulatorAction(magicHit.emuAction)
                                    pointerMagicWidgets[pid] = magicHit.id
                                    refreshMagicHeldState()
                                } else if (magicHit.toggleMode) {
                                    toggledMagicIds[magicHit.id] = !(toggledMagicIds[magicHit.id] ?: false)
                                    magicStateEpoch++
                                    pointerMagicWidgets[pid] = "__toggle_${magicHit.id}"
                                } else {
                                    pointerMagicWidgets[pid] = magicHit.id
                                    refreshMagicHeldState()
                                }
                            } else if (stickPointerId == -1 && isInsideDpadArea(pt, 1.25f)) {
                                stickPointerId = pid
                                val dx = pt.x - rects.dpadCenter.x
                                val dy = pt.y - rects.dpadCenter.y
                                updateStickDisplacement(dx, dy)
                                pointerButtons[pid] = resolveDirectionalMask(dx, dy)
                                changed = true
                            } else if (rightStickPointerId == -1 && isInsideRightStickArea(pt, 1.25f)) {
                                rightStickPointerId = pid
                                val dx = pt.x - rects.rightStickCenter.x
                                val dy = pt.y - rects.rightStickCenter.y
                                updateRightStickDisplacement(dx, dy)
                                pointerButtons[pid] = resolveRightStickMask(dx, dy)
                                changed = true
                            } else if (!hideStandardPad) {
                                val mask = resolveNonDpadMaskAt(pt)
                                if (mask != 0) {
                                    pointerButtons[pid] = mask
                                    if (mask == MASK_KBD) {
                                        triggerHapticTick(vibrator, profile.hapticsEnabled)
                                        latestOnToggleKeyboard()
                                    } else if (mask == MASK_TAPE) {
                                        triggerHapticTick(vibrator, profile.hapticsEnabled)
                                        latestOnOpenTapeDeck()
                                    }
                                    changed = true
                                }
                            }
                        }
                        MotionEvent.ACTION_MOVE -> {
                            for (i in 0 until ev.pointerCount) {
                                val pid = ev.getPointerId(i)
                                if (pid in pointerQuickButtons || pid in pointerMagicWidgets) continue
                                val pt = Offset(ev.getX(i), ev.getY(i))
                                if (pid == stickPointerId) {
                                    val dx = pt.x - rects.dpadCenter.x
                                    val dy = pt.y - rects.dpadCenter.y
                                    if (profile.useAnalogStick || isInsideDpadArea(pt, 1.32f)) {
                                        updateStickDisplacement(dx, dy)
                                        val mask = resolveDirectionalMask(dx, dy)
                                        val prev = pointerButtons[pid] ?: 0
                                        if (mask != prev) {
                                            pointerButtons[pid] = mask
                                            changed = true
                                        }
                                    } else {
                                        stickPointerId = -1
                                        stickDx = 0f
                                        stickDy = 0f
                                        val mask = if (hideStandardPad) 0 else resolveNonDpadMaskAt(pt)
                                        val prev = pointerButtons[pid] ?: 0
                                        if (mask != prev) {
                                            if (mask == 0) pointerButtons.remove(pid) else pointerButtons[pid] = mask
                                            changed = true
                                        }
                                    }
                                } else if (pid == rightStickPointerId) {
                                    val dx = pt.x - rects.rightStickCenter.x
                                    val dy = pt.y - rects.rightStickCenter.y
                                    updateRightStickDisplacement(dx, dy)
                                    val mask = resolveRightStickMask(dx, dy)
                                    val prev = pointerButtons[pid] ?: 0
                                    if (mask != prev) {
                                        pointerButtons[pid] = mask
                                        changed = true
                                    }
                                } else if (stickPointerId == -1 && isInsideDpadArea(pt, 1.25f)) {
                                    stickPointerId = pid
                                    val dx = pt.x - rects.dpadCenter.x
                                    val dy = pt.y - rects.dpadCenter.y
                                    updateStickDisplacement(dx, dy)
                                    val mask = resolveDirectionalMask(dx, dy)
                                    val prev = pointerButtons[pid] ?: 0
                                    if (mask != prev) {
                                        pointerButtons[pid] = mask
                                        changed = true
                                    }
                                } else if (rightStickPointerId == -1 && isInsideRightStickArea(pt, 1.25f)) {
                                    rightStickPointerId = pid
                                    val dx = pt.x - rects.rightStickCenter.x
                                    val dy = pt.y - rects.rightStickCenter.y
                                    updateRightStickDisplacement(dx, dy)
                                    val mask = resolveRightStickMask(dx, dy)
                                    val prev = pointerButtons[pid] ?: 0
                                    if (mask != prev) {
                                        pointerButtons[pid] = mask
                                        changed = true
                                    }
                                } else if (!hideStandardPad) {
                                    val prev = pointerButtons[pid] ?: 0
                                    if (prev == MASK_KBD || prev == MASK_TAPE) continue
                                    val mask = resolveNonDpadMaskAt(pt)
                                    val sanitized = if (mask == MASK_KBD || mask == MASK_TAPE) 0 else mask
                                    if (sanitized != prev) {
                                        if (sanitized == 0) pointerButtons.remove(pid) else pointerButtons[pid] = sanitized
                                        changed = true
                                    }
                                }
                            }
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                            val pid = ev.getPointerId(idx)
                            val removedQuick = pointerQuickButtons.remove(pid)
                            if (removedQuick == QuickActionId.FAST_FORWARD) {
                                handleFfPressEnd()
                            }
                            if (pointerMagicWidgets.remove(pid) != null) {
                                refreshMagicHeldState()
                            }
                            if (pid == stickPointerId) {
                                stickPointerId = -1
                                stickDx = 0f
                                stickDy = 0f
                            }
                            if (pid == rightStickPointerId) {
                                rightStickPointerId = -1
                                rightStickDx = 0f
                                rightStickDy = 0f
                            }
                            if (pointerButtons.remove(pid) != null) changed = true
                        }
                        MotionEvent.ACTION_CANCEL -> {
                            if (pointerQuickButtons.values.any { it == QuickActionId.FAST_FORWARD }) {
                                handleFfPressEnd()
                            }
                            pointerQuickButtons.clear()
                            if (pointerMagicWidgets.isNotEmpty()) {
                                pointerMagicWidgets.clear()
                                refreshMagicHeldState()
                            }
                            stickPointerId = -1
                            stickDx = 0f
                            stickDy = 0f
                            rightStickPointerId = -1
                            rightStickDx = 0f
                            rightStickDy = 0f
                            if (pointerButtons.isNotEmpty()) {
                                pointerButtons.clear()
                                changed = true
                            }
                        }
                    }
                    if (changed) {
                        var combined = 0
                        for (m in pointerButtons.values) combined = combined or m
                        val prevCombined = rawTouchMask
                        if (combined != prevCombined) {
                            val newlyPressed = (combined and prevCombined.inv()) and (MASK_KBD or MASK_TAPE).inv()
                            if (newlyPressed != 0) {
                                triggerHapticTick(vibrator, profile.hapticsEnabled)
                            }
                            rawTouchMask = combined
                        }
                    }
                    pointerButtons.isNotEmpty() || stickPointerId != -1 || rightStickPointerId != -1 || pointerQuickButtons.isNotEmpty() || pointerMagicWidgets.isNotEmpty()
                },
        ) {
            val standardPadAlpha by animateFloatAsState(
                targetValue = if (hideStandardPad) 0f else 1f,
                animationSpec = tween(200),
                label = "standardPadFade",
            )
            if (standardPadAlpha > 0.01f) {
                Box(modifier = Modifier.fillMaxSize().alpha(standardPadAlpha)) {
                if (profile.showDpad) {
                    if (profile.useAnalogStick) {
                        ModernAnalogStick(
                            center = rects.dpadCenter,
                            radius = rects.dpadRadius,
                            stickDxProvider = stickDxProvider,
                            stickDyProvider = stickDyProvider,
                            style = style,
                            touchMaskProvider = touchMaskProvider,
                        stickStyle = profile.stickStyle,
                            directionMaskBitMask = DPAD_DIRECTION_MASK,
                            stickId = "left",
                        )
                    } else {
                        Modern3DDpad(
                            center = rects.dpadCenter,
                            radius = rects.dpadRadius,
                            style = style,
                            touchMaskProvider = touchMaskProvider,
                        )
                    }
                }

                if (profile.showRightStick) {
                    ModernAnalogStick(
                        center = rects.rightStickCenter,
                        radius = rects.rightStickRadius,
                        stickDxProvider = rightStickDxProvider,
                        stickDyProvider = rightStickDyProvider,
                        style = style,
                        touchMaskProvider = touchMaskProvider,
                        stickStyle = profile.stickStyle,
                        directionMaskBitMask = RIGHT_STICK_DIRECTION_MASK,
                        stickId = "right",
                        centerLabel = "R",
                    )
                }

                if (profile.showFire2Btn) {
                    ConcaveCircleButton(
                        label = "F2",
                        center = rects.btnFire2Center,
                        radius = rects.btnFire2Radius,
                        topColor = style.fire2Top,
                        bottomColor = style.fire2Bottom,
                        borderGlow = style.glow,
                        textColor = style.labelColor,
                        keyBit = MASK_FIRE2,
                        touchMaskProvider = touchMaskProvider,
                        fontSize = 16.sp,
                    )
                }
                if (profile.showFire1Btn) {
                    ConcaveCircleButton(
                        label = "F1",
                        center = rects.btnFire1Center,
                        radius = rects.btnFire1Radius,
                        topColor = style.fire1Top,
                        bottomColor = style.fire1Bottom,
                        borderGlow = style.glow,
                        textColor = style.labelColor,
                        keyBit = MASK_FIRE1,
                        touchMaskProvider = touchMaskProvider,
                        fontSize = 17.sp,
                    )
                }

                if (profile.showJumpBtn) {
                    ConcaveCircleButton(
                        label = "JMP",
                        center = rects.btnJumpCenter,
                        radius = rects.btnJumpRadius,
                        topColor = style.jumpTop,
                        bottomColor = style.jumpBottom,
                        borderGlow = style.glow,
                        textColor = style.labelColor,
                        keyBit = MASK_JUMP,
                        touchMaskProvider = touchMaskProvider,
                        fontSize = 12.5.sp,
                    )
                }

                if (profile.showTurboBtn) {
                    ConcaveCircleButton(
                        label = "TRB",
                        center = rects.btnTurboCenter,
                        radius = rects.btnTurboRadius,
                        topColor = style.turboTop,
                        bottomColor = style.turboBottom,
                        borderGlow = style.glow,
                        textColor = style.labelColor,
                        keyBit = MASK_TURBO,
                        touchMaskProvider = touchMaskProvider,
                        fontSize = 12.5.sp,
                    )
                }

                if (profile.showSpaceBtn) {
                    PillButton(
                        label = "SPACE",
                        center = rects.spaceCenter,
                        widthPx = rects.spaceW,
                        heightPx = rects.spaceH,
                        bgColor = style.pillBg,
                        borderColor = style.dpadBorder,
                        glowColor = style.glow,
                        textColor = style.labelColor,
                        keyBit = MASK_SPACE,
                        touchMaskProvider = touchMaskProvider,
                    )
                }
                if (profile.showEnterBtn) {
                    PillButton(
                        label = "ENTER",
                        center = rects.enterCenter,
                        widthPx = rects.enterW,
                        heightPx = rects.enterH,
                        bgColor = style.pillBg,
                        borderColor = style.dpadBorder,
                        glowColor = style.glow,
                        textColor = style.labelColor,
                        keyBit = MASK_ENTER,
                        touchMaskProvider = touchMaskProvider,
                    )
                }

                if (profile.showKeyboardBtn) {
                    ShoulderButton(
                        label = "KBD",
                        isLeft = true,
                        center = rects.kbdCenter,
                        widthPx = rects.kbdW,
                        heightPx = rects.kbdH,
                        topColor = style.auxTop,
                        bottomColor = style.auxBottom,
                        borderGlow = style.glow,
                        textColor = style.labelColor,
                        keyBit = MASK_KBD,
                        isActiveGlow = keyboardVisible,
                        touchMaskProvider = touchMaskProvider,
                    )
                }
                if (showTapeButton) {
                    ShoulderButton(
                        label = "TAPE",
                        isLeft = false,
                        center = rects.tapeCenter,
                        widthPx = rects.tapeW,
                        heightPx = rects.tapeH,
                        topColor = style.auxTop,
                        bottomColor = style.auxBottom,
                        borderGlow = style.glow,
                        textColor = style.labelColor,
                        keyBit = MASK_TAPE,
                        isActiveGlow = false,
                        touchMaskProvider = touchMaskProvider,
                    )
                }
                }
            }

            // Custom Magic Buttons
            val activeWidgetIds = magicWidgets.mapTo(HashSet()) { it.id }
            LaunchedEffect(activeWidgetIds) {
                for (stale in magicBounds.keys.toList()) {
                    if (stale !in activeWidgetIds) magicBounds.remove(stale)
                }
            }
            magicWidgets.forEach { widget ->
                val xf = if (isLandscape) widget.landscapeX else widget.portraitX
                val yf = if (isLandscape) widget.landscapeY else widget.portraitY
                val sizePx = with(density) { widget.sizeDp.coerceIn(36, 112).dp.toPx() }
                val wPx = if (widget.shape == MagicWidgetShape.PILL) sizePx * 1.65f else sizePx
                val hPx = if (widget.shape == MagicWidgetShape.PILL) sizePx * 0.78f else sizePx
                val minX = safeLeftPx + wPx * 0.5f + 6f
                val maxX = (w - safeRightPx - wPx * 0.5f - 6f).coerceAtLeast(minX)
                val minY = safeTopPx + hPx * 0.5f + 6f
                val maxY = (h - safeBottomPx - hPx * 0.5f - 6f).coerceAtLeast(minY)
                val cx = (w * xf).coerceIn(minX, maxX)
                val cy = (h * yf).coerceIn(minY, maxY)
                val isPressed = (heldMagicIds[widget.id] == true) || (toggledMagicIds[widget.id] == true)
                MagicOverlayButton(
                    widget = widget,
                    center = Offset(cx, cy),
                    widthPx = wPx,
                    heightPx = hPx,
                    isPressed = isPressed,
                    isToggled = toggledMagicIds[widget.id] == true,
                    onBoundsChanged = { magicBounds[widget.id] = it },
                )
            }
        }

        // Independent Floating Quick Action Buttons
        // Unified Collapsible Top Hotkey Drawer (hidden by default like STORM SATURN, wrapped into 2 rows)
        quickBounds.clear()
        quickCallbacks.clear()
        var hotkeysExpanded by remember { mutableStateOf(false) }
        val showAnyQuick = profile.showQuickStrip
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 6.dp, start = 12.dp, end = 12.dp)
                .alpha(effectiveAlpha.coerceIn(0.45f, 1.0f)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (profile.showMenuBtn || !showAnyQuick) {
                    StormDrawerIconButton(
                        icon = OverlayCustomizationKit.resolveIcon(profile.buttonIconOverrides["MENU"]) ?: Icons.Filled.Menu,
                        accent = Color.White,
                        borderGlow = style.glow,
                        active = false,
                        sizeDp = 38.dp,
                        onClick = {
                            triggerHapticTick(vibrator, profile.hapticsEnabled)
                            onMenuClick()
                        },
                    )
                }
                if (showAnyQuick) {
                    StormDrawerIconButton(
                        icon = if (hotkeysExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        accent = if (hotkeysExpanded) style.glow else Color(0xFFCBD5E1),
                        borderGlow = style.glow,
                        active = hotkeysExpanded,
                        sizeDp = 38.dp,
                        onClick = {
                            triggerHapticTick(vibrator, profile.hapticsEnabled)
                            hotkeysExpanded = !hotkeysExpanded
                        },
                    )
                }
            }
            if (showAnyQuick && hotkeysExpanded) {
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xD80A0E18))
                        .border(1.2.dp, style.glow.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (profile.showRewindBtn) {
                            StormDrawerIconButton(
                                icon = OverlayCustomizationKit.resolveIcon(profile.buttonIconOverrides["REWIND"]) ?: Icons.Filled.History,
                                accent = Color(0xFF94A3B8),
                                borderGlow = style.glow,
                                active = false,
                                onClick = { triggerHapticTick(vibrator, profile.hapticsEnabled); onRewindClick() },
                            )
                        }
                        if (profile.showFastForwardBtn) {
                            StormDrawerIconButton(
                                icon = OverlayCustomizationKit.resolveIcon(profile.buttonIconOverrides["FAST_FORWARD"]) ?: Icons.Filled.FastForward,
                                accent = style.glow,
                                borderGlow = style.glow,
                                active = fastForwardActive,
                                onClick = { triggerHapticTick(vibrator, profile.hapticsEnabled); onFastForwardToggle() },
                            )
                        }
                        if (profile.showQuickSaveBtn) {
                            StormDrawerIconButton(
                                icon = OverlayCustomizationKit.resolveIcon(profile.buttonIconOverrides["QUICK_SAVE"]) ?: Icons.Filled.Save,
                                accent = Color(0xFF38BDF8),
                                borderGlow = style.glow,
                                active = false,
                                onClick = { triggerHapticTick(vibrator, profile.hapticsEnabled); onQuickSaveClick() },
                            )
                        }
                        if (profile.showQuickLoadBtn) {
                            StormDrawerIconButton(
                                icon = OverlayCustomizationKit.resolveIcon(profile.buttonIconOverrides["QUICK_LOAD"]) ?: Icons.Filled.Upload,
                                accent = Color(0xFFA855F7),
                                borderGlow = style.glow,
                                active = false,
                                onClick = { triggerHapticTick(vibrator, profile.hapticsEnabled); onQuickLoadClick() },
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (profile.showScreenshotBtn) {
                            StormDrawerIconButton(
                                icon = OverlayCustomizationKit.resolveIcon(profile.buttonIconOverrides["SCREENSHOT"]) ?: Icons.Filled.CameraAlt,
                                accent = Color(0xFF00E5FF),
                                borderGlow = style.glow,
                                active = false,
                                onClick = { triggerHapticTick(vibrator, profile.hapticsEnabled); onScreenshotClick() },
                            )
                        }
                        StormDrawerIconButton(
                            icon = Icons.Filled.SportsEsports,
                            accent = if (profile.useAnalogStick) style.glow else Color(0xFFE2E8F0),
                            borderGlow = style.glow,
                            active = profile.useAnalogStick,
                            onClick = {
                                triggerHapticTick(vibrator, profile.hapticsEnabled)
                                SpectrumPrefs.saveOverlayProfile(system, profile.copy(useAnalogStick = !profile.useAnalogStick))
                            },
                        )
                        StormDrawerIconButton(
                            icon = Icons.Filled.SwapVert,
                            accent = if (profile.swapDpadAndStick) style.glow else Color(0xFFE2E8F0),
                            borderGlow = style.glow,
                            active = profile.swapDpadAndStick,
                            onClick = {
                                triggerHapticTick(vibrator, profile.hapticsEnabled)
                                SpectrumPrefs.saveOverlayProfile(system, profile.copy(swapDpadAndStick = !profile.swapDpadAndStick))
                            },
                        )

                    }
                }
            }
        }
    }
}


@Composable
private fun StormDrawerIconButton(
    icon: ImageVector,
    accent: Color,
    borderGlow: Color,
    active: Boolean,
    onClick: () -> Unit,
    sizeDp: androidx.compose.ui.unit.Dp = 42.dp,
) {
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = Modifier
            .size(sizeDp)
            .clip(shape)
            .background(if (active) borderGlow.copy(alpha = 0.28f) else Color(0xCC111827))
            .border(
                width = if (active) 1.6.dp else 1.1.dp,
                color = if (active) borderGlow else borderGlow.copy(alpha = 0.42f),
                shape = shape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) borderGlow else accent,
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun buildUnifiedCrossPath(
    cx: Float,
    cy: Float,
    armWidth: Float,
    armLen: Float,
    outerCornerRadius: Float,
    innerFilletRadius: Float,
): Path {
    val hw = armWidth * 0.5f
    val hl = armLen * 0.5f
    val maxCorner = (hl - hw) * 0.45f
    val rOut = outerCornerRadius.coerceIn(1f, minOf(hw * 0.85f, maxCorner))
    val rIn = innerFilletRadius.coerceIn(1f, (hl - hw - rOut).coerceAtLeast(1f))

    val x0 = cx - hl
    val x1 = cx - hw
    val x2 = cx + hw
    val x3 = cx + hl
    val y0 = cy - hl
    val y1 = cy - hw
    val y2 = cy + hw
    val y3 = cy + hl

    return Path().apply {
        moveTo(x1 + rOut, y0)
        lineTo(x2 - rOut, y0)
        quadraticTo(x2, y0, x2, y0 + rOut)
        lineTo(x2, y1 - rIn)
        quadraticTo(x2, y1, x2 + rIn, y1)
        lineTo(x3 - rOut, y1)
        quadraticTo(x3, y1, x3, y1 + rOut)
        lineTo(x3, y2 - rOut)
        quadraticTo(x3, y2, x3 - rOut, y2)
        lineTo(x2 + rIn, y2)
        quadraticTo(x2, y2, x2, y2 + rIn)
        lineTo(x2, y3 - rOut)
        quadraticTo(x2, y3, x2 - rOut, y3)
        lineTo(x1 + rOut, y3)
        quadraticTo(x1, y3, x1, y3 - rOut)
        lineTo(x1, y2 + rIn)
        quadraticTo(x1, y2, x1 - rIn, y2)
        lineTo(x0 + rOut, y2)
        quadraticTo(x0, y2, x0, y2 - rOut)
        lineTo(x0, y1 + rOut)
        quadraticTo(x0, y1, x0 + rOut, y1)
        lineTo(x1 - rIn, y1)
        quadraticTo(x1, y1, x1, y1 - rIn)
        lineTo(x1, y0 + rOut)
        quadraticTo(x1, y0, x1 + rOut, y0)
        close()
    }
}

@Composable
private fun Modern3DDpad(
    center: Offset,
    radius: Float,
    style: SpectrumButtonStyle,
    touchMaskProvider: () -> Int,
    overrideIcon: ImageVector? = null,
) {
    val density = LocalDensity.current
    val upPressed by remember { derivedStateOf { (touchMaskProvider() and MASK_UP) != 0 } }
    val downPressed by remember { derivedStateOf { (touchMaskProvider() and MASK_DOWN) != 0 } }
    val leftPressed by remember { derivedStateOf { (touchMaskProvider() and MASK_LEFT) != 0 } }
    val rightPressed by remember { derivedStateOf { (touchMaskProvider() and MASK_RIGHT) != 0 } }

    val dpadSpring = remember { spring<Float>(stiffness = 900f, dampingRatio = 0.70f) }
    val upAnim by animateFloatAsState(if (upPressed) 1f else 0f, dpadSpring, label = "dpadUp")
    val downAnim by animateFloatAsState(if (downPressed) 1f else 0f, dpadSpring, label = "dpadDown")
    val leftAnim by animateFloatAsState(if (leftPressed) 1f else 0f, dpadSpring, label = "dpadLeft")
    val rightAnim by animateFloatAsState(if (rightPressed) 1f else 0f, dpadSpring, label = "dpadRight")

    val wellR = radius * 1.04f
    val armWidth = radius * 0.56f
    val armLen = radius * 1.78f
    val outerCornerR = armWidth * 0.22f
    val innerFilletR = armWidth * 0.16f
    val centerDimpleRadius = armWidth * 0.34f
    val crossBoxHalf = radius * 1.15f
    val crossBoxDp = with(density) { (crossBoxHalf * 2f).toDp() }
    val normalStrokePx = with(density) { 1.5.dp.toPx() }
    val pressedStrokePx = with(density) { 2.4.dp.toPx() }

    val wellBrush = remember(center, wellR, style) {
        Brush.radialGradient(
            colors = listOf(
                Color(0xBB05070D),
                style.dpadBgBottom.copy(alpha = 0.56f),
                style.dpadBgBottom.copy(alpha = 0.34f),
            ),
            center = center,
            radius = wellR,
        )
    }
    val crossBodyBrush = remember(crossBoxHalf, armLen, style) {
        Brush.verticalGradient(
            colors = listOf(style.dpadBgTop, style.dpadBgBottom),
            startY = crossBoxHalf - armLen * 0.5f,
            endY = crossBoxHalf + armLen * 0.5f,
        )
    }
    val crossPathLocal = remember(crossBoxHalf, armWidth, armLen, outerCornerR, innerFilletR) {
        buildUnifiedCrossPath(
            cx = crossBoxHalf,
            cy = crossBoxHalf,
            armWidth = armWidth,
            armLen = armLen,
            outerCornerRadius = outerCornerR,
            innerFilletRadius = innerFilletR,
        )
    }
    val baseChevronColor = remember(style) { style.labelColor.copy(alpha = 0.44f) }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val tiltX = rightAnim - leftAnim
        val tiltY = downAnim - upAnim
        val press = maxOf(upAnim, downAnim, leftAnim, rightAnim)

        drawCircle(brush = wellBrush, radius = wellR, center = center)
        drawCircle(
            color = lerp(style.dpadBorder.copy(alpha = 0.48f), style.glow.copy(alpha = 0.72f), press * 0.45f),
            radius = wellR,
            center = center,
            style = Stroke(width = 2.4f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.12f),
            radius = wellR - 2.4f,
            center = center,
            style = Stroke(width = 1.2f),
        )

        val shadowOffset = Offset(
            x = -tiltX * 3.4f,
            y = 4.2f * (1f - 0.35f * press) - tiltY * 2.6f,
        )
        val shadowPath = buildUnifiedCrossPath(
            cx = center.x + shadowOffset.x,
            cy = center.y + shadowOffset.y,
            armWidth = armWidth,
            armLen = armLen,
            outerCornerRadius = outerCornerR,
            innerFilletRadius = innerFilletR,
        )
        drawPath(
            path = shadowPath,
            color = Color.Black.copy(alpha = 0.58f - 0.10f * press),
        )
    }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (center.x - crossBoxHalf).roundToInt(),
                    (center.y - crossBoxHalf).roundToInt(),
                )
            }
            .size(crossBoxDp)
            .graphicsLayer {
                val press = maxOf(upAnim, downAnim, leftAnim, rightAnim)
                // Clean straight inward-depression without perspective skew distortion
                val s = 1f - 0.022f * press
                scaleX = s
                scaleY = s
                translationX = 0f
                translationY = 1.6f * press
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(crossBoxHalf, crossBoxHalf)
            val tiltX = rightAnim - leftAnim
            val tiltY = downAnim - upAnim
            val press = maxOf(upAnim, downAnim, leftAnim, rightAnim)
            val halfArmL = armLen * 0.5f
            val armDist = armLen * 0.33f
            val chevronWidth = armWidth * 0.30f
            val chevronDepth = armWidth * 0.16f

            clipPath(crossPathLocal) {
                drawPath(path = crossPathLocal, brush = crossBodyBrush)

                if (press > 0.005f) {
                    val vecMag = hypot(tiltX, tiltY).coerceAtLeast(0.001f)
                    val nx = tiltX / vecMag
                    val ny = tiltY / vecMag
                    val span = halfArmL * 0.92f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.16f * press),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.24f * press),
                            ),
                            start = Offset(c.x - nx * span, c.y - ny * span),
                            end = Offset(c.x + nx * span, c.y + ny * span),
                        ),
                        size = size,
                    )

                    val glowCenter = Offset(
                        c.x + tiltX * halfArmL * 0.56f,
                        c.y + tiltY * halfArmL * 0.56f,
                    )
                    val glowR = armLen * 0.58f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                style.glow.copy(alpha = 0.44f * press),
                                style.glow.copy(alpha = 0.14f * press),
                                Color.Transparent,
                            ),
                            center = glowCenter,
                            radius = glowR,
                        ),
                        radius = glowR,
                        center = glowCenter,
                    )
                }

                // Per-arm inward recess depression ("sinks into housing" without skewing the cross)
                fun drawArmDepression(anim: Float, armCenter: Offset, dirX: Float, dirY: Float) {
                    if (anim <= 0.005f) return
                    val hw = armWidth * 0.5f
                    val armTopLeft = when {
                        dirY < -0.5f -> Offset(c.x - hw, c.y - halfArmL)
                        dirY > 0.5f -> Offset(c.x - hw, c.y + hw * 0.35f)
                        dirX < -0.5f -> Offset(c.x - halfArmL, c.y - hw)
                        else -> Offset(c.x + hw * 0.35f, c.y - hw)
                    }
                    val armSize = when {
                        dirY != 0f -> Size(armWidth, halfArmL - hw * 0.35f)
                        else -> Size(halfArmL - hw * 0.35f, armWidth)
                    }
                    val outerEdge = Offset(c.x + dirX * halfArmL, c.y + dirY * halfArmL)
                    val innerPivot = Offset(c.x + dirX * hw * 0.35f, c.y + dirY * hw * 0.35f)
                    // Deep sunken cavity shadow receding from outer arm edge toward center pivot
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.52f * anim),
                                Color.Black.copy(alpha = 0.28f * anim),
                                Color.Transparent,
                            ),
                            start = outerEdge,
                            end = innerPivot,
                        ),
                        topLeft = armTopLeft,
                        size = armSize,
                    )
                    // Subtle glowing recessed cavity highlight under the pressed thumb
                    val r = armWidth * 0.78f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                style.glow.copy(alpha = 0.34f * anim),
                                style.glow.copy(alpha = 0.10f * anim),
                                Color.Transparent,
                            ),
                            center = armCenter,
                            radius = r,
                        ),
                        radius = r,
                        center = armCenter,
                    )
                    // Crisp inner recessed rim shadow along the pressed outer lip
                    val px = -dirY
                    val py = dirX
                    drawLine(
                        color = Color.Black.copy(alpha = 0.55f * anim),
                        start = Offset(outerEdge.x - dirX * 3f + px * hw * 0.78f, outerEdge.y - dirY * 3f + py * hw * 0.78f),
                        end = Offset(outerEdge.x - dirX * 3f - px * hw * 0.78f, outerEdge.y - dirY * 3f - py * hw * 0.78f),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round,
                    )
                }
                drawArmDepression(upAnim, Offset(c.x, c.y - armDist), 0f, -1f)
                drawArmDepression(downAnim, Offset(c.x, c.y + armDist), 0f, 1f)
                drawArmDepression(leftAnim, Offset(c.x - armDist, c.y), -1f, 0f)
                drawArmDepression(rightAnim, Offset(c.x + armDist, c.y), 1f, 0f)

                val topRimAlpha = (0.24f + 0.12f * downAnim - 0.10f * upAnim).coerceIn(0.08f, 0.36f)
                drawLine(
                    color = Color.White.copy(alpha = topRimAlpha),
                    start = Offset(c.x - armWidth * 0.32f, c.y - halfArmL + 2f),
                    end = Offset(c.x + armWidth * 0.32f, c.y - halfArmL + 2f),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White.copy(alpha = (0.18f + 0.08f * rightAnim).coerceAtMost(0.28f)),
                    start = Offset(c.x - halfArmL + armWidth * 0.16f, c.y - armWidth * 0.5f + 2f),
                    end = Offset(c.x - armWidth * 0.5f - innerFilletR, c.y - armWidth * 0.5f + 2f),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White.copy(alpha = (0.18f + 0.08f * leftAnim).coerceAtMost(0.28f)),
                    start = Offset(c.x + armWidth * 0.5f + innerFilletR, c.y - armWidth * 0.5f + 2f),
                    end = Offset(c.x + halfArmL - armWidth * 0.16f, c.y - armWidth * 0.5f + 2f),
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round,
                )
            }

            val borderCol = lerp(style.dpadBorder.copy(alpha = 0.62f), style.glow, press)
            val borderW = normalStrokePx + (pressedStrokePx - normalStrokePx) * press
            drawPath(
                path = crossPathLocal,
                color = borderCol,
                style = Stroke(width = borderW, join = StrokeJoin.Round),
            )

            fun drawMoldedChevron(anim: Float, armCenter: Offset, dirX: Float, dirY: Float) {
                val px = -dirY
                val py = dirX
                val recessedCenter = Offset(
                    armCenter.x + dirX * (1.2f * anim),
                    armCenter.y + dirY * (1.2f * anim) + 1.1f * anim,
                )
                val tip = Offset(recessedCenter.x + dirX * chevronDepth, recessedCenter.y + dirY * chevronDepth)
                val leftWing = Offset(
                    recessedCenter.x - dirX * chevronDepth * 0.55f + px * chevronWidth * 0.5f,
                    recessedCenter.y - dirY * chevronDepth * 0.55f + py * chevronWidth * 0.5f,
                )
                val rightWing = Offset(
                    recessedCenter.x - dirX * chevronDepth * 0.55f - px * chevronWidth * 0.5f,
                    recessedCenter.y - dirY * chevronDepth * 0.55f - py * chevronWidth * 0.5f,
                )
                val ribPath = Path().apply {
                    moveTo(leftWing.x, leftWing.y)
                    lineTo(tip.x, tip.y)
                    lineTo(rightWing.x, rightWing.y)
                }
                val shadowPath = Path().apply {
                    moveTo(leftWing.x, leftWing.y + 1.2f)
                    lineTo(tip.x, tip.y + 1.2f)
                    lineTo(rightWing.x, rightWing.y + 1.2f)
                }
                drawPath(
                    path = shadowPath,
                    color = Color.Black.copy(alpha = 0.42f * (1f - 0.35f * anim)),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
                drawPath(
                    path = ribPath,
                    color = lerp(baseChevronColor, style.glow, anim),
                    style = Stroke(width = 2.1f + 0.7f * anim, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }

            drawMoldedChevron(upAnim, Offset(c.x, c.y - armDist), 0f, -1f)
            drawMoldedChevron(downAnim, Offset(c.x, c.y + armDist), 0f, 1f)
            drawMoldedChevron(leftAnim, Offset(c.x - armDist, c.y), -1f, 0f)
            drawMoldedChevron(rightAnim, Offset(c.x + armDist, c.y), 1f, 0f)

            val dimpleFocus = Offset(
                c.x - tiltX * centerDimpleRadius * 0.22f,
                c.y + 1.5f - tiltY * centerDimpleRadius * 0.22f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.48f),
                        style.dpadBgBottom.copy(alpha = 0.76f),
                    ),
                    center = dimpleFocus,
                    radius = centerDimpleRadius,
                ),
                radius = centerDimpleRadius,
                center = c,
            )
            val specOffset = Offset(
                c.x + tiltX * centerDimpleRadius * 0.26f,
                c.y - centerDimpleRadius * 0.22f + tiltY * centerDimpleRadius * 0.26f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.20f + 0.08f * press),
                        Color.Transparent,
                    ),
                    center = specOffset,
                    radius = centerDimpleRadius * 0.75f,
                ),
                radius = centerDimpleRadius,
                center = c,
            )
            drawCircle(
                color = lerp(Color.White.copy(alpha = 0.14f), style.glow.copy(alpha = 0.36f), press * 0.5f),
                radius = centerDimpleRadius,
                center = c,
                style = Stroke(width = 1.2f),
            )
        }
    }
}

@Composable
private fun ModernAnalogStick(
    center: Offset,
    radius: Float,
    stickDxProvider: () -> Float,
    stickDyProvider: () -> Float,
    style: SpectrumButtonStyle,
    touchMaskProvider: () -> Int,
    directionMaskBitMask: Int = DPAD_DIRECTION_MASK,
    stickId: String = "left",
    centerLabel: String? = null,
    stickStyle: String = "classic",
    isArcadeLever: Boolean = false,
) {
    val density = LocalDensity.current
    val targetDx = stickDxProvider()
    val targetDy = stickDyProvider()
    val stickSpring = remember { spring<Float>(stiffness = 680f, dampingRatio = 0.68f) }
    val animDx by animateFloatAsState(targetDx, stickSpring, label = "${stickId}_stickDx")
    val animDy by animateFloatAsState(targetDy, stickSpring, label = "${stickId}_stickDy")

    val isDeflected by remember(radius, directionMaskBitMask) {
        derivedStateOf {
            hypot(stickDxProvider(), stickDyProvider()) > radius * 0.06f ||
                (touchMaskProvider() and directionMaskBitMask) != 0
        }
    }
    val activeGlowAnim by animateFloatAsState(
        targetValue = if (isDeflected) 1f else 0f,
        animationSpec = spring(stiffness = 680f, dampingRatio = 0.72f),
        label = "${stickId}_stickActiveGlow",
    )

    val socketR = radius * 0.98f
    val thumbR = radius * 0.52f

    val socketWellBrush = remember(center, socketR, style) {
        Brush.radialGradient(
            colors = listOf(
                Color(0xCC04060B),
                style.dpadBgBottom.copy(alpha = 0.66f),
                style.dpadBgBottom.copy(alpha = 0.34f),
            ),
            center = center,
            radius = socketR,
        )
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val isArcadeBallTop = isArcadeLever || stickStyle == "arcade_octo"
        if (isArcadeBallTop) {
            // Authentic 8-Way Arcade Lever: metallic octagonal restrictor gate + dust washer + steel shaft + 3D glossy ball-top
            drawCircle(brush = socketWellBrush, radius = socketR, center = center)
            val octo = Path().apply {
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0 + 22.5)
                    val px = center.x + (kotlin.math.cos(a) * socketR * 0.94f).toFloat()
                    val py = center.y + (kotlin.math.sin(a) * socketR * 0.94f).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(octo, color = Color(0xCC060911))
            drawPath(
                octo,
                color = lerp(style.dpadBorder.copy(alpha = 0.75f), style.glow, 0.30f + 0.70f * activeGlowAnim),
                style = Stroke(width = 3.2f, join = StrokeJoin.Round),
            )
            // 8 directional gate notches (N, NE, E, SE, S, SW, W, NW)
            val deflDist8 = hypot(animDx, animDy)
            val deflAngle = if (deflDist8 > radius * 0.10f) {
                var deg = Math.toDegrees(kotlin.math.atan2(animDy.toDouble(), animDx.toDouble()))
                if (deg < 0.0) deg += 360.0
                deg
            } else -1.0
            for (i in 0 until 8) {
                val deg = i * 45.0
                val rad = Math.toRadians(deg)
                val cosA = kotlin.math.cos(rad).toFloat()
                val sinA = kotlin.math.sin(rad).toFloat()
                val diff = if (deflAngle >= 0.0) {
                    val d = kotlin.math.abs(deflAngle - deg)
                    minOf(d, 360.0 - d)
                } else 999.0
                val gateLit = diff < 26.0
                val notchIn = socketR * (if (i % 2 == 0) 0.74f else 0.80f)
                val notchOut = socketR * 0.92f
                drawLine(
                    color = if (gateLit) style.glow else style.dpadBorder.copy(alpha = 0.55f),
                    start = Offset(center.x + cosA * notchIn, center.y + sinA * notchIn),
                    end = Offset(center.x + cosA * notchOut, center.y + sinA * notchOut),
                    strokeWidth = if (gateLit) 3.8f else 2.2f,
                    cap = StrokeCap.Round,
                )
            }

            // Dark arcade dust-washer disc sliding subtly with lever
            val washerC = Offset(center.x + animDx * 0.24f, center.y + animDy * 0.24f)
            val washerR = socketR * 0.42f
            drawCircle(color = Color(0xE00A0D16), radius = washerR, center = washerC)
            drawCircle(color = Color.White.copy(alpha = 0.14f), radius = washerR, center = washerC, style = Stroke(width = 1.6f))
            drawCircle(color = Color(0xFF030508), radius = washerR * 0.42f, center = washerC)

            // Brushed chrome steel lever shaft from center pivot to tilted ball-top
            val ballCenter = Offset(center.x + animDx * 1.08f, center.y + animDy * 1.08f)
            val ballR = radius * 0.46f
            drawLine(
                color = Color.Black.copy(alpha = 0.55f),
                start = Offset(washerC.x + 2f, washerC.y + 4f),
                end = Offset(ballCenter.x + 2f, ballCenter.y + 5f),
                strokeWidth = radius * 0.20f,
                cap = StrokeCap.Round,
            )
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF475569), Color(0xFFE2E8F0), Color(0xFF64748B)),
                    start = washerC,
                    end = ballCenter,
                ),
                start = washerC,
                end = ballCenter,
                strokeWidth = radius * 0.17f,
                cap = StrokeCap.Round,
            )

            // Drop shadow under glossy arcade ball-top
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent),
                    center = Offset(ballCenter.x + animDx * 0.15f + 2f, ballCenter.y + 6f + animDy * 0.15f),
                    radius = ballR * 1.25f,
                ),
                radius = ballR * 1.25f,
                center = Offset(ballCenter.x + animDx * 0.15f + 2f, ballCenter.y + 6f + animDy * 0.15f),
            )
            // Active neon aura behind ball-top
            if (activeGlowAnim > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(style.glow.copy(alpha = 0.52f * activeGlowAnim), Color.Transparent),
                        center = ballCenter,
                        radius = ballR * 1.32f,
                    ),
                    radius = ballR * 1.32f,
                    center = ballCenter,
                )
            }
            // Glossy 3D spherical arcade ball-top
            val ballHighlight = Offset(ballCenter.x - ballR * 0.30f, ballCenter.y - ballR * 0.32f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        lerp(style.fire1Top, Color.White, 0.35f),
                        style.fire1Top,
                        style.fire1Bottom,
                        Color(0xFF0A0D16),
                    ),
                    center = ballHighlight,
                    radius = ballR * 1.55f,
                ),
                radius = ballR,
                center = ballCenter,
            )
            // Crisp glass specular reflection dot on top-left of arcade ball
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.72f), Color.Transparent),
                    center = ballHighlight,
                    radius = ballR * 0.42f,
                ),
                radius = ballR * 0.42f,
                center = ballHighlight,
            )
            drawCircle(
                color = lerp(style.dpadBorder.copy(alpha = 0.75f), style.glow, activeGlowAnim),
                radius = ballR,
                center = ballCenter,
                style = Stroke(width = 2.0f + 1.2f * activeGlowAnim),
            )
            return@Canvas
        }
        drawCircle(brush = socketWellBrush, radius = socketR, center = center)
        drawCircle(
            color = lerp(style.dpadBorder.copy(alpha = 0.52f), style.glow.copy(alpha = 0.85f), activeGlowAnim * 0.55f),
            radius = socketR,
            center = center,
            style = Stroke(width = 2.4f),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.10f),
            radius = socketR - 3f,
            center = center,
            style = Stroke(width = 1.1f),
        )

        val tickInner = socketR * 0.82f
        val tickOuter = socketR * 0.94f
        val tickColor = style.dpadBorder.copy(alpha = 0.68f)
        drawLine(tickColor, Offset(center.x, center.y - tickInner), Offset(center.x, center.y - tickOuter), strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawLine(tickColor, Offset(center.x, center.y + tickInner), Offset(center.x, center.y + tickOuter), strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawLine(tickColor, Offset(center.x - tickInner, center.y), Offset(center.x - tickOuter, center.y), strokeWidth = 2.4f, cap = StrokeCap.Round)
        drawLine(tickColor, Offset(center.x + tickInner, center.y), Offset(center.x + tickOuter, center.y), strokeWidth = 2.4f, cap = StrokeCap.Round)

        val deflDist = hypot(animDx, animDy)
        if (activeGlowAnim > 0.02f && deflDist > 1f) {
            val nx = animDx / deflDist
            val ny = animDy / deflDist
            val rimGlowCenter = Offset(center.x + nx * socketR * 0.88f, center.y + ny * socketR * 0.88f)
            val rimGlowR = socketR * 0.62f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(style.glow.copy(alpha = 0.42f * activeGlowAnim), Color.Transparent),
                    center = rimGlowCenter,
                    radius = rimGlowR,
                ),
                radius = rimGlowR,
                center = rimGlowCenter,
            )
        }

        val thumbCenter = Offset(center.x + animDx, center.y + animDy)
        val shadowCenter = Offset(thumbCenter.x + animDx * 0.14f, thumbCenter.y + 5f + animDy * 0.14f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent),
                center = shadowCenter,
                radius = thumbR * 1.15f,
            ),
            radius = thumbR * 1.15f,
            center = shadowCenter,
        )

        if (activeGlowAnim > 0.01f) {
            val auraR = thumbR * (1.08f + 0.12f * activeGlowAnim)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(style.glow.copy(alpha = 0.40f * activeGlowAnim), Color.Transparent),
                    center = thumbCenter,
                    radius = auraR,
                ),
                radius = auraR,
                center = thumbCenter,
            )
        }

        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(style.dpadBgTop, style.dpadBgBottom),
                startY = thumbCenter.y - thumbR,
                endY = thumbCenter.y + thumbR,
            ),
            radius = thumbR,
            center = thumbCenter,
        )
        drawCircle(
            color = lerp(style.dpadBorder.copy(alpha = 0.72f), style.glow, activeGlowAnim),
            radius = thumbR,
            center = thumbCenter,
            style = Stroke(width = 2.0f + 1.0f * activeGlowAnim),
        )
        drawArc(
            color = Color.White.copy(alpha = 0.30f),
            startAngle = 210f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(thumbCenter.x - thumbR + 2f, thumbCenter.y - thumbR + 2f),
            size = Size((thumbR - 2f) * 2f, (thumbR - 2f) * 2f),
            style = Stroke(width = 2.2f, cap = StrokeCap.Round),
        )

        val dishR = thumbR * 0.66f
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(style.dpadBgBottom, style.dpadBgTop.copy(alpha = 0.92f)),
                startY = thumbCenter.y - dishR,
                endY = thumbCenter.y + dishR,
            ),
            radius = dishR,
            center = thumbCenter,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.14f),
            radius = dishR,
            center = thumbCenter,
            style = Stroke(width = 1.2f),
        )

        val gripR = thumbR * 0.24f
        drawCircle(
            color = lerp(style.dpadBorder.copy(alpha = 0.45f), style.glow.copy(alpha = 0.90f), activeGlowAnim),
            radius = gripR,
            center = thumbCenter,
            style = Stroke(width = 1.8f),
        )
    }

    if (!centerLabel.isNullOrBlank()) {
        val labelBoxPx = thumbR * 0.85f
        val labelBoxDp = with(density) { labelBoxPx.toDp() }
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (center.x + animDx - labelBoxPx * 0.5f).roundToInt(),
                        (center.y + animDy - labelBoxPx * 0.5f).roundToInt(),
                    )
                }
                .size(labelBoxDp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = centerLabel,
                color = lerp(style.labelColor.copy(alpha = 0.72f), style.glow, activeGlowAnim),
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun FloatingQuickActionButton(
    icon: ImageVector,
    center: Offset,
    radiusPx: Float,
    accent: Color,
    borderGlow: Color,
    active: Boolean,
    alpha: Float,
    holdMode: Boolean = false,
    onPressStart: (() -> Unit)? = null,
    onPressEnd: (() -> Unit)? = null,
    onBoundsChanged: (Rect) -> Unit,
    hotkeyStyle: String = "circle",
    onClick: () -> Unit,
) {
    val density = LocalDensity.current
    val diameterDp = with(density) { (radiusPx * 2f).toDp() }
    val iconDp = with(density) { (radiusPx * 1.05f).toDp() }
    val interactionSource = remember { MutableInteractionSource() }
    val clickPressed by interactionSource.collectIsPressedAsState()
    var touchHeld by remember { mutableStateOf(false) }
    val isPressed = clickPressed || touchHeld

    val pressAnim by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(stiffness = 900f, dampingRatio = 0.68f),
        label = "quickBtnPress",
    )
    val bgBrush = remember(active, accent) {
        Brush.verticalGradient(
            if (active) {
                listOf(accent.copy(alpha = 0.42f), Color(0xDD0A0E1A))
            } else {
                listOf(Color(0xCC161C2E), Color(0xCC090C14))
            },
        )
    }

    val latestPressStart by rememberUpdatedState(onPressStart)
    val latestPressEnd by rememberUpdatedState(onPressEnd)

    val touchModifier = if (holdMode && onPressStart != null && onPressEnd != null) {
        Modifier.pointerInput(holdMode) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                touchHeld = true
                latestPressStart?.invoke()
                waitForUpOrCancellation()
                touchHeld = false
                latestPressEnd?.invoke()
            }
        }
    } else {
        Modifier.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    }

    val hkShape = remember(hotkeyStyle) { OverlayCustomizationKit.resolveHotkeyShape(hotkeyStyle) }
    val isMinimalHk = hotkeyStyle == "minimal"
    Box(
        modifier = Modifier
            .offset { IntOffset((center.x - radiusPx).roundToInt(), (center.y - radiusPx).roundToInt()) }
            .size(diameterDp)
            .onGloballyPositioned { coords -> onBoundsChanged(coords.boundsInParent()) }
            .graphicsLayer {
                val s = 1f - 0.13f * pressAnim
                scaleX = s
                scaleY = s
            }
            .drawBehind {
                if (pressAnim > 0.01f) {
                    val ringR = radiusPx * (1.05f + 0.28f * pressAnim)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.42f * pressAnim), Color.Transparent),
                            center = Offset(radiusPx, radiusPx),
                            radius = ringR,
                        ),
                        radius = ringR,
                    )
                }
            }
            .alpha(if (active) 1f else alpha.coerceIn(0.45f, 0.96f))
            .shadow(if (isMinimalHk) 0.dp else if (active) 10.dp else 4.dp, hkShape, spotColor = if (active) accent else borderGlow)
            .clip(hkShape)
            .background(if (isMinimalHk && !active) Color(0x550A0E1A) else Color.Transparent)
            .then(if (isMinimalHk && !active) Modifier else Modifier.background(bgBrush))
            .border(
                width = if (active || isPressed) 1.8.dp else 1.1.dp,
                color = if (active || isPressed) accent else borderGlow.copy(alpha = 0.55f),
                shape = hkShape,
            )
            .then(touchModifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active || isPressed) accent else Color.White,
            modifier = Modifier.size(iconDp),
        )
    }
}

@Composable
private fun ConcaveCircleButton(
    label: String,
    center: Offset,
    radius: Float,
    topColor: Color,
    bottomColor: Color,
    borderGlow: Color,
    textColor: Color,
    keyBit: Int,
    touchMaskProvider: () -> Int,
    fontSize: TextUnit = 16.sp,
    overrideIcon: ImageVector? = null,
) {
    val density = LocalDensity.current
    val diameterDp = with(density) { (radius * 2f).toDp() }
    val pressed by remember(keyBit) { derivedStateOf { (touchMaskProvider() and keyBit) != 0 } }
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 900f, dampingRatio = 0.70f),
        label = "circlePress_$label",
    )
    val normalStrokePx = with(density) { 1.6.dp.toPx() }
    val pressedStrokePx = with(density) { 2.7.dp.toPx() }

    Box(
        modifier = Modifier
            .offset { IntOffset((center.x - radius).roundToInt(), (center.y - radius).roundToInt()) }
            .size(diameterDp)
            .graphicsLayer {
                val s = 1f - 0.11f * pressAnim
                scaleX = s
                scaleY = s
                translationY = 3.5f * pressAnim
            }
            .drawBehind {
                val glowR = radius * (1.16f + 0.16f * pressAnim)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(borderGlow.copy(alpha = 0.22f + 0.34f * pressAnim), Color.Transparent),
                        center = Offset(radius, radius),
                        radius = glowR,
                    ),
                    radius = glowR,
                )
                val gradTop = lerp(topColor, bottomColor, pressAnim * 0.72f)
                val gradBottom = lerp(bottomColor, topColor, pressAnim * 0.50f)
                drawCircle(
                    brush = Brush.verticalGradient(listOf(gradTop, gradBottom), startY = 0f, endY = radius * 2f),
                    radius = radius,
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.28f * (1f - 0.45f * pressAnim)),
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(3f, 3f),
                    size = Size((radius - 3f) * 2f, (radius - 3f) * 2f),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round),
                )
                val borderCol = lerp(borderGlow.copy(alpha = 0.72f), borderGlow, pressAnim)
                val strokeW = normalStrokePx + (pressedStrokePx - normalStrokePx) * pressAnim
                drawCircle(
                    color = borderCol,
                    radius = radius - 1f,
                    style = Stroke(width = strokeW),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (overrideIcon != null) {
            Icon(
                imageVector = overrideIcon,
                contentDescription = label,
                tint = textColor,
                modifier = Modifier.size(with(density) { (radius * 0.92f).toDp() }),
            )
        } else Text(
            text = label,
            color = textColor,
            fontFamily = SpaceGrotesk,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun PillButton(
    label: String,
    center: Offset,
    widthPx: Float,
    heightPx: Float,
    bgColor: Color,
    borderColor: Color,
    glowColor: Color,
    textColor: Color,
    keyBit: Int,
    touchMaskProvider: () -> Int,
    overrideIcon: ImageVector? = null,
) {
    val density = LocalDensity.current
    val wDp = with(density) { widthPx.toDp() }
    val hDp = with(density) { heightPx.toDp() }
    val pressed by remember(keyBit) { derivedStateOf { (touchMaskProvider() and keyBit) != 0 } }
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 900f, dampingRatio = 0.70f),
        label = "pillPress_$label",
    )
    val corner = remember(heightPx) { CornerRadius(heightPx / 2f, heightPx / 2f) }
    val normalStroke = with(density) { 1.2.dp.toPx() }
    val pressedStroke = with(density) { 2.0.dp.toPx() }

    Box(
        modifier = Modifier
            .offset { IntOffset((center.x - widthPx / 2f).roundToInt(), (center.y - heightPx / 2f).roundToInt()) }
            .size(wDp, hDp)
            .rotate(-10f)
            .graphicsLayer {
                val s = 1f - 0.10f * pressAnim
                scaleX = s
                scaleY = s
                translationY = 2.5f * pressAnim
            }
            .drawBehind {
                if (pressAnim > 0.01f) {
                    val glowR = widthPx * 0.62f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor.copy(alpha = 0.34f * pressAnim), Color.Transparent),
                            center = Offset(widthPx * 0.5f, heightPx * 0.5f),
                            radius = glowR,
                        ),
                        radius = glowR,
                    )
                }
                val fillCol = lerp(bgColor, glowColor.copy(alpha = 0.55f), pressAnim)
                val strokeCol = lerp(borderColor.copy(alpha = 0.85f), glowColor, pressAnim)
                drawRoundRect(color = fillCol, cornerRadius = corner)
                drawRoundRect(
                    color = strokeCol,
                    cornerRadius = corner,
                    style = Stroke(width = normalStroke + (pressedStroke - normalStroke) * pressAnim),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (overrideIcon != null) {
            Icon(
                imageVector = overrideIcon,
                contentDescription = label,
                tint = textColor,
                modifier = Modifier.size(with(density) { (minOf(widthPx, heightPx) * 0.65f).toDp() }),
            )
        } else Text(
            text = label,
            color = textColor,
            fontFamily = WatermelonMono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun ShoulderButton(
    label: String,
    isLeft: Boolean,
    center: Offset,
    widthPx: Float,
    heightPx: Float,
    topColor: Color,
    bottomColor: Color,
    borderGlow: Color,
    textColor: Color,
    keyBit: Int,
    isActiveGlow: Boolean,
    touchMaskProvider: () -> Int,
    overrideIcon: ImageVector? = null,
) {
    val density = LocalDensity.current
    val wDp = with(density) { widthPx.toDp() }
    val hDp = with(density) { heightPx.toDp() }
    val pressed by remember(keyBit) { derivedStateOf { (touchMaskProvider() and keyBit) != 0 } }
    val pressAnim by animateFloatAsState(
        targetValue = if (pressed) 1f else 0f,
        animationSpec = spring(stiffness = 900f, dampingRatio = 0.70f),
        label = "shoulderPress_$label",
    )
    val normalStrokePx = with(density) { 1.5.dp.toPx() }
    val pressedStrokePx = with(density) { 2.5.dp.toPx() }

    val bumperPath = remember(isLeft, widthPx, heightPx) {
        val outerTopR = heightPx * 0.72f
        val innerTopR = heightPx * 0.28f
        val bottomR = heightPx * 0.26f
        val tl = if (isLeft) outerTopR else innerTopR
        val tr = if (isLeft) innerTopR else outerTopR
        Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, widthPx, heightPx),
                    topLeft = CornerRadius(tl, tl),
                    topRight = CornerRadius(tr, tr),
                    bottomRight = CornerRadius(bottomR, bottomR),
                    bottomLeft = CornerRadius(bottomR, bottomR),
                ),
            )
        }
    }

    Box(
        modifier = Modifier
            .offset { IntOffset((center.x - widthPx / 2f).roundToInt(), (center.y - heightPx / 2f).roundToInt()) }
            .size(wDp, hDp)
            .graphicsLayer {
                val s = 1f - 0.08f * pressAnim
                scaleX = s
                scaleY = s
                translationY = 4f * pressAnim
            }
            .drawBehind {
                val glowFactor = if (isActiveGlow) maxOf(pressAnim, 0.55f) else pressAnim
                if (glowFactor > 0.01f) {
                    val glowR = widthPx * 0.60f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(borderGlow.copy(alpha = 0.36f * glowFactor), Color.Transparent),
                            center = Offset(widthPx * 0.5f, heightPx * 0.5f),
                            radius = glowR,
                        ),
                        radius = glowR,
                    )
                }
                val gradTop = lerp(topColor, bottomColor, pressAnim * 0.65f)
                val gradBottom = lerp(bottomColor, borderGlow.copy(alpha = 0.45f), glowFactor * 0.40f)
                drawPath(
                    path = bumperPath,
                    brush = Brush.verticalGradient(listOf(gradTop, gradBottom), startY = 0f, endY = heightPx),
                )
                val lipLeft = if (isLeft) heightPx * 0.48f else heightPx * 0.22f
                val lipRight = widthPx - (if (isLeft) heightPx * 0.22f else heightPx * 0.48f)
                drawLine(
                    color = Color.White.copy(alpha = 0.26f * (1f - 0.4f * pressAnim)),
                    start = Offset(lipLeft, 2.5f),
                    end = Offset(lipRight, 2.5f),
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round,
                )
                drawPath(
                    path = bumperPath,
                    color = lerp(borderGlow.copy(alpha = 0.72f), borderGlow, glowFactor),
                    style = Stroke(
                        width = normalStrokePx + (pressedStrokePx - normalStrokePx) * glowFactor,
                        join = StrokeJoin.Round,
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (overrideIcon != null) {
            Icon(
                imageVector = overrideIcon,
                contentDescription = label,
                tint = textColor,
                modifier = Modifier.size(with(density) { (minOf(widthPx, heightPx) * 0.65f).toDp() }),
            )
        } else Text(
            text = label,
            color = textColor,
            fontFamily = SpaceGrotesk,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}


@Composable
private fun MagicOverlayButton(
    widget: MagicButtonWidget,
    center: Offset,
    widthPx: Float,
    heightPx: Float,
    isPressed: Boolean,
    isToggled: Boolean,
    onBoundsChanged: (Rect) -> Unit,
) {
    val density = LocalDensity.current
    val wDp = with(density) { widthPx.toDp() }
    val hDp = with(density) { heightPx.toDp() }
    val shape = widget.shape.toComposeShape()
    val baseColor = Color(widget.colorHex)
    val fgColor = if (baseColor.luminance() > 0.58f) Color(0xFF0A0F18) else Color.White
    val widgetAlpha = (widget.opacityPercent.coerceIn(15, 100) / 100f)
    val scaleAnim by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(stiffness = 700f),
        label = "magic_btn_scale",
    )
    val bgTop = if (isPressed) lerp(baseColor, Color.White, 0.22f) else lerp(baseColor, Color.Black, 0.16f)
    val bgBottom = if (isPressed) baseColor else lerp(baseColor, Color.Black, 0.44f)
    val borderColor = if (isToggled || isPressed) Color.White.copy(alpha = 0.92f) else baseColor.copy(alpha = 0.85f)

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (center.x - widthPx * 0.5f).roundToInt(),
                    (center.y - heightPx * 0.5f).roundToInt(),
                )
            }
            .size(width = wDp, height = hDp)
            .onGloballyPositioned { coords ->
                onBoundsChanged(coords.boundsInParent())
            }
            .graphicsLayer {
                scaleX = scaleAnim
                scaleY = scaleAnim
                alpha = widgetAlpha
            }
            .clip(shape)
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
            .border(if (isPressed || isToggled) 2.dp else 1.2.dp, borderColor, shape)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        val iconSize = (widget.sizeDp * if (widget.showLabel && widget.label.isNotBlank()) 0.34f else 0.48f)
            .coerceIn(14f, 34f).dp
        if (widget.shape == MagicWidgetShape.PILL && widget.showIcon && widget.showLabel && widget.label.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                MagicButtonIcon(iconId = widget.iconId, tint = fgColor, size = iconSize)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = widget.label,
                    color = fgColor,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (widget.showIcon) {
                    MagicButtonIcon(iconId = widget.iconId, tint = fgColor, size = iconSize)
                }
                if (widget.showLabel && widget.label.isNotBlank()) {
                    if (widget.showIcon) Spacer(Modifier.height(1.dp))
                    Text(
                        text = widget.label,
                        color = fgColor,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (widget.showIcon) 9.sp else 11.sp,
                        lineHeight = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
