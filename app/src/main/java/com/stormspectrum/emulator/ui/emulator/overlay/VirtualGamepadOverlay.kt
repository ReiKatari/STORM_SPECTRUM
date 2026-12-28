package com.stormspectrum.emulator.ui.emulator.overlay

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.MotionEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.data.ResolvedControlScheme
import com.stormspectrum.emulator.model.MagicActionType
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicControlProfile
import com.stormspectrum.emulator.model.MagicEmulatorAction
import com.stormspectrum.emulator.model.OverlayLayoutPreset
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.emulator.skin.Skin3DRepository
import com.stormspectrum.emulator.ui.emulator.skin.Skin3DTouchAlignmentMapper
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import kotlinx.coroutines.delay
import kotlin.math.abs

private fun resolveOverlayVibrator(context: Context): Vibrator? =
    GamepadTouchHaptic.resolveVibrator(context)

private fun triggerOverlayHaptic(vibrator: Vibrator?, enabled: Boolean) {
    GamepadTouchHaptic.trigger(vibrator, enabled)
}

/**
 * Unified STORM Gold Virtual Gamepad Overlay:
 * - ZERO floating/top-right Reset button (Reset lives cleanly inside Pause Menu before Exit!).
 * - Edge-to-edge full-width rectangular Portrait DockBar + symmetric 2x2 Landscape wings (8 hotkeys).
 * - Long-press circular radial Fast-Forward Speed Wheel (1.5x, 2x, 3x, 4x, 8x, MAX).
 * - 3-mode Left Control: Crisp recessed `+` Cross D-Pad / Virtual Stick / Invisible Floating Stick.
 * - Full Left-Handed Mirror symmetry without ever overlapping the game viewport.
 * - Dedicated KBD & TAPE system pills (never remapped into game keys).
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun VirtualGamepadOverlay(
    system: SpectrumSystem,
    submodel: Int,
    profile: SystemOverlayProfile,
    playfield: PlayfieldLayout,
    fastForwardActive: Boolean,
    fastForwardSpeed: Float,
    rewindActive: Boolean,
    rewindSpeed: Float = 1.0f,
    keyboardVisible: Boolean,
    onJoystickMaskChanged: (Int) -> Unit,
    onKeyEvent: (vkey: Int, pressed: Boolean) -> Unit,
    onToggleKeyboard: () -> Unit,
    onOpenTapeDeck: () -> Unit,
    onMenuClick: () -> Unit,
    onRewindHoldChanged: (Boolean) -> Unit,
    onRewindToggle: () -> Unit = { onRewindHoldChanged(!rewindActive) },
    onRewindRestoreState: (Boolean) -> Unit = onRewindHoldChanged,
    onSelectRewindSpeed: (Float) -> Unit = {},
    onFastForwardToggle: () -> Unit,
    onFastForwardHoldChanged: (Boolean) -> Unit,
    onFastForwardRestoreState: (Boolean) -> Unit = onFastForwardHoldChanged,
    onSelectFastForwardSpeed: (Float) -> Unit,
    onQuickSaveClick: () -> Unit,
    onQuickLoadClick: () -> Unit,
    onScreenshotClick: () -> Unit,
    onCycleLeftControlMode: () -> Unit,
    onToggleLeftHanded: () -> Unit,
    activeMagicProfile: MagicControlProfile? = null,
    resolvedControlScheme: ResolvedControlScheme? = null,
    onTypeMacro: (String) -> Unit = {},
    onEmulatorAction: (MagicEmulatorAction) -> Unit = {},
    modifier: Modifier = Modifier,
    hideGameplayControls: Boolean = false,
    skinId: SpectrumSkinId = SpectrumSkinId.NONE,
) {
    val context = LocalContext.current
    val vibrator = remember(context) { resolveOverlayVibrator(context) }
    val style = remember(system, submodel, profile.buttonStyle, profile.customAccentColorHex) {
        OverlayCustomizationKit.applyAccentTint(
            ButtonThemeManager.resolveForPlatform(system, submodel, profile.buttonStyle),
            profile.customAccentColorHex,
        )
    }
    val preset = OverlayLayoutPreset.fromKey(profile.layoutPreset)
    val baseAlpha = profile.opacityPercent.coerceIn(20, 100) / 100f
    val effectiveAlpha = if (preset == OverlayLayoutPreset.FLOATING_GLASS) {
        (baseAlpha * 0.84f).coerceIn(0.20f, 0.92f)
    } else {
        baseAlpha
    }
    val baseScale = profile.scalePercent.coerceIn(70, 145) / 100f
    val leftControlMode = profile.effectiveLeftControlMode(system.isArcadePlatform)
    val useLeftHanded = profile.leftHandedMirror
    val showTapeButton = profile.showTapeBtn && system.hasTapeDeck
    val effectiveShowFire2 = when (system) {
        SpectrumSystem.ZX80, SpectrumSystem.ZX81 -> false
        SpectrumSystem.JUPITER_ACE -> false
        else -> profile.showFire2Btn
    }
    val effectiveShowJump = when (system) {
        SpectrumSystem.ZX_SPECTRUM_NEXT -> true
        SpectrumSystem.JUPITER_ACE, SpectrumSystem.ZX80, SpectrumSystem.ZX81 -> false
        else -> profile.showJumpBtn
    }
    val hideStandardPad = (activeMagicProfile?.hideDefaultGamepad == true) || hideGameplayControls
    val magicWidgets = if (hideGameplayControls) emptyList() else activeMagicProfile?.widgets.orEmpty()

    var rawTouchMask by remember { mutableIntStateOf(0) }
    val pointerButtons = remember { mutableMapOf<Int, Int>() }
    val magicBounds = remember { mutableStateMapOf<String, Rect>() }
    val pointerMagicWidgets = remember { mutableMapOf<Int, String>() }
    val heldMagicIds = remember { mutableStateMapOf<String, Boolean>() }
    val toggledMagicIds = remember { mutableStateMapOf<String, Boolean>() }
    var magicStateEpoch by remember { mutableIntStateOf(0) }

    var stickDx by remember { mutableFloatStateOf(0f) }
    var stickDy by remember { mutableFloatStateOf(0f) }
    var stickPointerId by remember { mutableIntStateOf(-1) }
    var floatingStickOrigin by remember { mutableStateOf<Offset?>(null) }
    val stickDxProvider = remember { { stickDx } }
    val stickDyProvider = remember { { stickDy } }

    var rightStickDx by remember { mutableFloatStateOf(0f) }
    var rightStickDy by remember { mutableFloatStateOf(0f) }
    var rightStickPointerId by remember { mutableIntStateOf(-1) }
    val rightStickDxProvider = remember { { rightStickDx } }
    val rightStickDyProvider = remember { { rightStickDy } }

    val radialState = remember { StormFastForwardRadialState() }
    val rewindRadialState = remember { StormRewindRadialState() }

    LaunchedEffect(activeMagicProfile?.id, hideStandardPad, leftControlMode) {
        toggledMagicIds.clear()
        heldMagicIds.clear()
        pointerMagicWidgets.clear()
        floatingStickOrigin = null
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

    val latestOnJoy by rememberUpdatedState(onJoystickMaskChanged)
    val latestOnKey by rememberUpdatedState(onKeyEvent)
    val latestOnTypeMacro by rememberUpdatedState(onTypeMacro)
    val latestOnEmulatorAction by rememberUpdatedState(onEmulatorAction)
    val latestOnToggleKeyboard by rememberUpdatedState(onToggleKeyboard)
    val latestOnOpenTapeDeck by rememberUpdatedState(onOpenTapeDeck)

    var lastSentJoyMask by remember { mutableIntStateOf(0) }
    val lastSentVkeys = remember { mutableSetOf<Int>() }

    LaunchedEffect(
        rawTouchMask,
        turboActive,
        turboPulseOn,
        magicTurboPulseOn,
        magicStateEpoch,
        profile,
        activeMagicProfile,
        resolvedControlScheme,
        system,
    ) {
        val resolved = GamepadInputRouter.computeOutput(
            rawTouchMask = rawTouchMask,
            turboActive = turboActive,
            turboPulseOn = turboPulseOn,
            magicTurboPulseOn = magicTurboPulseOn,
            profile = profile,
            system = system,
            activeMagicProfile = activeMagicProfile,
            resolvedControlScheme = resolvedControlScheme,
            magicWidgets = magicWidgets,
            heldMagicIds = heldMagicIds,
            toggledMagicIds = toggledMagicIds,
        )
        if (resolved.joyMask != lastSentJoyMask) {
            lastSentJoyMask = resolved.joyMask
            latestOnJoy(resolved.joyMask)
        }
        for (vk in lastSentVkeys) {
            if (vk !in resolved.vkeys) latestOnKey(vk, false)
        }
        for (vk in resolved.vkeys) {
            if (vk !in lastSentVkeys) latestOnKey(vk, true)
        }
        lastSentVkeys.clear()
        lastSentVkeys.addAll(resolved.vkeys)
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
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val safeCutout = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        val safeLeftPx = safeCutout.getLeft(density, layoutDirection).toFloat()
        val safeTopPx = safeCutout.getTop(density).toFloat()
        val safeRightPx = safeCutout.getRight(density, layoutDirection).toFloat()
        val safeBottomPx = safeCutout.getBottom(density).toFloat()
        val wheelRadiusPx = with(density) { STORM_FF_WHEEL_RADIUS_DP.toPx() }

        val rawRects = remember(w, h, density.density, system, profile, playfield, useLeftHanded) {
            GamepadLayoutRectsSolver.compute(w, h, density.density, system, profile, playfield, useLeftHanded)
        }
        val rects = remember(
            rawRects, context, skinId, system, preset, playfield,
            w, h, safeLeftPx, safeTopPx, safeRightPx, safeBottomPx, useLeftHanded, profile.showJumpBtn,
        ) {
            alignSpectrumRectsWithSkin3D(
                context = context,
                rects = rawRects,
                system = system,
                skinId = skinId,
                preset = preset,
                playfield = playfield,
                containerW = w,
                containerH = h,
                safeLeftPx = safeLeftPx,
                safeTopPx = safeTopPx,
                safeRightPx = safeRightPx,
                safeBottomPx = safeBottomPx,
                useLeftHanded = useLeftHanded,
                alignJumpButton = profile.showJumpBtn,
            )
        }

        fun resolveNonDpadMaskAt(pt: Offset): Int {
            fun distSq(c: Offset): Float = (pt.x - c.x) * (pt.x - c.x) + (pt.y - c.y) * (pt.y - c.y)
            val f1R2 = (rects.btnFire1Radius * 1.18f) * (rects.btnFire1Radius * 1.18f)
            val f2R2 = (rects.btnFire2Radius * 1.18f) * (rects.btnFire2Radius * 1.18f)
            val d1 = if (profile.showFire1Btn) distSq(rects.btnFire1Center) else Float.MAX_VALUE
            val d2 = if (effectiveShowFire2) distSq(rects.btnFire2Center) else Float.MAX_VALUE
            if (d1 <= f1R2 && d2 <= f2R2) return if (d1 <= d2) MASK_FIRE1 else MASK_FIRE2
            if (d1 <= f1R2) return MASK_FIRE1
            if (d2 <= f2R2) return MASK_FIRE2
            if (effectiveShowJump && distSq(rects.btnJumpCenter) <= (rects.btnJumpRadius * 1.16f).let { it * it }) return MASK_JUMP
            if (profile.showTurboBtn && distSq(rects.btnTurboCenter) <= (rects.btnTurboRadius * 1.16f).let { it * it }) return MASK_TURBO
            fun inPill(c: Offset, rw: Float, rh: Float): Boolean = abs(pt.x - c.x) <= rw * 0.56f && abs(pt.y - c.y) <= rh * 0.78f
            if (profile.showSpaceBtn && inPill(rects.spaceCenter, rects.spaceW, rects.spaceH)) return MASK_SPACE
            if (profile.showEnterBtn && inPill(rects.enterCenter, rects.enterW, rects.enterH)) return MASK_ENTER
            if (profile.showKeyboardBtn && inPill(rects.kbdCenter, rects.kbdW, rects.kbdH)) return MASK_KBD
            if (showTapeButton && inPill(rects.tapeCenter, rects.tapeW, rects.tapeH)) return MASK_TAPE
            return 0
        }

        fun isInsideLeftControlHitArea(pt: Offset, mult: Float = 1.26f): Boolean {
            if (hideStandardPad || !profile.showDpad) return false
            if (leftControlMode == 2) return rects.floatingStickZone.contains(pt)
            val dx = pt.x - rects.dpadCenter.x
            val dy = pt.y - rects.dpadCenter.y
            val r = rects.dpadRadius * mult
            return dx * dx + dy * dy <= r * r
        }

        fun isInsideRightStickArea(pt: Offset, mult: Float = 1.25f): Boolean {
            if (hideStandardPad || !profile.showRightStick) return false
            val dx = pt.x - rects.rightStickCenter.x
            val dy = pt.y - rects.rightStickCenter.y
            val r = rects.rightStickRadius * mult
            return dx * dx + dy * dy <= r * r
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

        // Gameplay touch capture layer (strictly below DockBar & Radial Speed Wheel!)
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
                            val magicHit = resolveMagicWidgetAt(pt)
                            if (magicHit != null) {
                                triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                                when {
                                    magicHit.actionType == MagicActionType.TEXT_MACRO -> {
                                        latestOnTypeMacro(magicHit.macroText)
                                        pointerMagicWidgets[pid] = magicHit.id
                                        refreshMagicHeldState()
                                    }
                                    magicHit.actionType == MagicActionType.EMULATOR_ACTION -> {
                                        latestOnEmulatorAction(magicHit.emuAction)
                                        pointerMagicWidgets[pid] = magicHit.id
                                        refreshMagicHeldState()
                                    }
                                    magicHit.toggleMode -> {
                                        toggledMagicIds[magicHit.id] = !(toggledMagicIds[magicHit.id] ?: false)
                                        magicStateEpoch++
                                        pointerMagicWidgets[pid] = "__toggle_${magicHit.id}"
                                    }
                                    else -> {
                                        pointerMagicWidgets[pid] = magicHit.id
                                        refreshMagicHeldState()
                                    }
                                }
                            } else if (!hideStandardPad) {
                                val nonDpad = resolveNonDpadMaskAt(pt)
                                if (nonDpad != 0) {
                                    pointerButtons[pid] = nonDpad
                                    if (nonDpad == MASK_KBD) {
                                        triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                                        latestOnToggleKeyboard()
                                    } else if (nonDpad == MASK_TAPE) {
                                        triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                                        latestOnOpenTapeDeck()
                                    }
                                    changed = true
                                } else if (stickPointerId == -1 && isInsideLeftControlHitArea(pt, 1.26f)) {
                                    stickPointerId = pid
                                    val anchor = if (leftControlMode == 2) {
                                        floatingStickOrigin = pt
                                        pt
                                    } else {
                                        rects.dpadCenter
                                    }
                                    val dx = pt.x - anchor.x
                                    val dy = pt.y - anchor.y
                                    val disp = GamepadInputRouter.clampStickDisplacement(dx, dy, rects.dpadRadius * 0.46f)
                                    stickDx = disp.x
                                    stickDy = disp.y
                                    pointerButtons[pid] = GamepadInputRouter.resolveLeftDirectionalMask(dx, dy, rects.dpadRadius, leftControlMode)
                                    changed = true
                                } else if (rightStickPointerId == -1 && isInsideRightStickArea(pt, 1.25f)) {
                                    rightStickPointerId = pid
                                    val dx = pt.x - rects.rightStickCenter.x
                                    val dy = pt.y - rects.rightStickCenter.y
                                    val disp = GamepadInputRouter.clampStickDisplacement(dx, dy, rects.rightStickRadius * 0.44f)
                                    rightStickDx = disp.x
                                    rightStickDy = disp.y
                                    pointerButtons[pid] = GamepadInputRouter.resolveAnalogAngleMask(
                                        dx, dy, rects.rightStickRadius, MASK_RS_UP, MASK_RS_DOWN, MASK_RS_LEFT, MASK_RS_RIGHT,
                                    )
                                    changed = true
                                }
                            }
                        }

                        MotionEvent.ACTION_MOVE -> {
                            for (i in 0 until ev.pointerCount) {
                                val pid = ev.getPointerId(i)
                                if (pid in pointerMagicWidgets) continue
                                val pt = Offset(ev.getX(i), ev.getY(i))
                                if (pid == stickPointerId) {
                                    val anchor = if (leftControlMode == 2) (floatingStickOrigin ?: rects.dpadCenter) else rects.dpadCenter
                                    val dx = pt.x - anchor.x
                                    val dy = pt.y - anchor.y
                                    val disp = GamepadInputRouter.clampStickDisplacement(dx, dy, rects.dpadRadius * 0.46f)
                                    stickDx = disp.x
                                    stickDy = disp.y
                                    val mask = GamepadInputRouter.resolveLeftDirectionalMask(dx, dy, rects.dpadRadius, leftControlMode)
                                    if (mask != (pointerButtons[pid] ?: 0)) {
                                        pointerButtons[pid] = mask
                                        changed = true
                                    }
                                } else if (pid == rightStickPointerId) {
                                    val dx = pt.x - rects.rightStickCenter.x
                                    val dy = pt.y - rects.rightStickCenter.y
                                    val disp = GamepadInputRouter.clampStickDisplacement(dx, dy, rects.rightStickRadius * 0.44f)
                                    rightStickDx = disp.x
                                    rightStickDy = disp.y
                                    val mask = GamepadInputRouter.resolveAnalogAngleMask(
                                        dx, dy, rects.rightStickRadius, MASK_RS_UP, MASK_RS_DOWN, MASK_RS_LEFT, MASK_RS_RIGHT,
                                    )
                                    if (mask != (pointerButtons[pid] ?: 0)) {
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
                            if (pointerMagicWidgets.remove(pid) != null) refreshMagicHeldState()
                            if (pid == stickPointerId) {
                                stickPointerId = -1
                                stickDx = 0f
                                stickDy = 0f
                                floatingStickOrigin = null
                            }
                            if (pid == rightStickPointerId) {
                                rightStickPointerId = -1
                                rightStickDx = 0f
                                rightStickDy = 0f
                            }
                            if (pointerButtons.remove(pid) != null) changed = true
                        }

                        MotionEvent.ACTION_CANCEL -> {
                            if (pointerMagicWidgets.isNotEmpty()) {
                                pointerMagicWidgets.clear()
                                refreshMagicHeldState()
                            }
                            stickPointerId = -1
                            stickDx = 0f
                            stickDy = 0f
                            floatingStickOrigin = null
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
                        if (combined != rawTouchMask) {
                            val newlyPressed = (combined and rawTouchMask.inv()) and (MASK_KBD or MASK_TAPE).inv()
                            if (newlyPressed != 0) triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                            rawTouchMask = combined
                        }
                    }
                    pointerButtons.isNotEmpty() || stickPointerId != -1 || rightStickPointerId != -1 || pointerMagicWidgets.isNotEmpty()
                },
        ) {
            GamepadStandardPadLayer(
                system = system,
                profile = profile,
                style = style,
                rects = rects,
                leftControlMode = leftControlMode,
                hideStandardPad = hideStandardPad,
                showTapeButton = showTapeButton,
                keyboardVisible = keyboardVisible,
                effectiveAlpha = effectiveAlpha,
                floatingStickOrigin = floatingStickOrigin,
                stickDx = stickDx,
                stickDy = stickDy,
                stickDxProvider = stickDxProvider,
                stickDyProvider = stickDyProvider,
                rightStickDxProvider = rightStickDxProvider,
                rightStickDyProvider = rightStickDyProvider,
                touchMaskProvider = touchMaskProvider,
            )

            // Custom Magic Studio widgets
            magicWidgets.forEach { widget ->
                MagicOverlayWidgetNode(
                    widget = widget,
                    screenW = w,
                    screenH = h,
                    baseScale = baseScale,
                    isLandscape = playfield.isLandscape,
                    useLeftHanded = useLeftHanded,
                    held = heldMagicIds[widget.id] == true,
                    toggled = toggledMagicIds[widget.id] == true,
                    onBoundsChanged = { b -> magicBounds[widget.id] = b },
                )
            }
        }

        // Edge-to-Edge Portrait DockBar & Symmetric 2x2 Landscape Hotkey Wings
        GamepadDockBarHost(
            isArcadePlatform = system.isArcadePlatform,
            profile = profile,
            playfield = playfield,
            style = style,
            alpha = effectiveAlpha,
            fastForwardActive = fastForwardActive,
            rewindActive = rewindActive,
            useLeftHanded = useLeftHanded,
            onMenuClick = onMenuClick,
            onRewindToggle = {
                triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                onRewindToggle()
            },
            onRewindRestoreState = onRewindRestoreState,
            onRewindHoldChanged = onRewindHoldChanged,
            onRewindRadialStart = { anchor ->
                triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                rewindRadialState.openFromDoubleTap(anchor)
            },
            onRewindRadialMove = { rootPt ->
                rewindRadialState.updateDragPointer(rootPt, wheelRadiusPx) {
                    triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                }
            },
            onRewindRadialEnd = {
                rewindRadialState.finishDragRelease { speed ->
                    triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                    onSelectRewindSpeed(speed)
                }
            },
            onFastForwardClick = {
                triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                onFastForwardToggle()
            },
            onFastForwardRestoreState = onFastForwardRestoreState,
            onFastForwardHoldChanged = onFastForwardHoldChanged,
            onLongPressRadialStart = { anchor ->
                triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                radialState.openFromDoubleTap(anchor)
            },
            onLongPressRadialMove = { rootPt ->
                radialState.updateDragPointer(rootPt, wheelRadiusPx) {
                    triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                }
            },
            onLongPressRadialEnd = {
                radialState.finishDragRelease { speed ->
                    triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                    onSelectFastForwardSpeed(speed)
                }
            },
            onQuickSave = onQuickSaveClick,
            onQuickLoad = onQuickLoadClick,
            onScreenshot = onScreenshotClick,
            onCycleLeftControlMode = {
                triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                onCycleLeftControlMode()
            },
            onToggleLeftHanded = {
                triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                onToggleLeftHanded()
            },
        )

        // Circular Fast-Forward Radial Speed Wheel (0.5x, 1x, 2x, 3x, 4x, 5x, 6x, MAX)
        StormFastForwardRadialMenu(
            state = radialState,
            currentSpeed = fastForwardSpeed,
            accentColor = style.glow,
            viewportW = w,
            viewportH = h,
            safeLeftPx = safeLeftPx,
            safeTopPx = safeTopPx,
            safeRightPx = safeRightPx,
            safeBottomPx = safeBottomPx,
            onSelectSpeed = { speed ->
                triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                onSelectFastForwardSpeed(speed)
            },
        )

        // Circular Rewind Radial Speed Wheel (0.5x, 1x, 1.5x, 2x, 3x, 4x)
        StormRewindRadialMenu(
            state = rewindRadialState,
            currentSpeed = rewindSpeed,
            accentColor = style.glow,
            viewportW = w,
            viewportH = h,
            safeLeftPx = safeLeftPx,
            safeTopPx = safeTopPx,
            safeRightPx = safeRightPx,
            safeBottomPx = safeBottomPx,
            onSelectSpeed = { speed ->
                triggerOverlayHaptic(vibrator, profile.hapticsEnabled)
                onSelectRewindSpeed(speed)
            },
        )
    }
}

private fun alignSpectrumRectsWithSkin3D(
    context: Context,
    rects: ResolvedControlRects,
    system: SpectrumSystem,
    skinId: SpectrumSkinId,
    preset: OverlayLayoutPreset,
    playfield: PlayfieldLayout,
    containerW: Float,
    containerH: Float,
    safeLeftPx: Float,
    safeTopPx: Float,
    safeRightPx: Float,
    safeBottomPx: Float,
    useLeftHanded: Boolean,
    alignJumpButton: Boolean,
): ResolvedControlRects {
    if (skinId == SpectrumSkinId.NONE || skinId.isStudioBezel || skinId == SpectrumSkinId.CUSTOM_BEZEL) return rects
    if (preset == OverlayLayoutPreset.CUSTOM) return rects

    val isLandscape = playfield.isLandscape
    val platKey = (skinId.system ?: system).name.lowercase()
    val styleKey = Skin3DRepository.resolveStyleKey(skinId)
    val regions = Skin3DTouchAlignmentMapper.resolveComposeRegions(
        context = context,
        skinAssetPathOrId = "${platKey}__${styleKey}",
        isLandscape = isLandscape,
        containerWidth = containerW,
        containerHeight = containerH,
    )
    if (regions.isEmpty()) return rects

    val dockRect = playfield.dockBarRect
    val minYFloor = if (!isLandscape && !dockRect.isEmpty) {
        maxOf(safeTopPx, dockRect.bottom + 4f, playfield.gameRect.bottom + 4f)
    } else {
        safeTopPx
    }
    fun alignedCenter(key: String, halfW: Float, halfH: Float, fallback: Offset): Offset {
        val reg = regions[key] ?: return fallback
        val cxRaw = if (useLeftHanded) (containerW - reg.center.x) else reg.center.x
        val minX = safeLeftPx + halfW + 2f
        val maxX = (containerW - safeRightPx - halfW - 2f).coerceAtLeast(minX)
        val minY = minYFloor + halfH + 2f
        val maxY = (containerH - safeBottomPx - halfH - 2f).coerceAtLeast(minY)
        return Offset(cxRaw.coerceIn(minX, maxX), reg.center.y.coerceIn(minY, maxY))
    }

    return rects.copy(
        dpadCenter = alignedCenter("dpad", rects.dpadRadius, rects.dpadRadius, rects.dpadCenter),
        btnFire1Center = alignedCenter("a", rects.btnFire1Radius, rects.btnFire1Radius, rects.btnFire1Center),
        btnFire2Center = alignedCenter("b", rects.btnFire2Radius, rects.btnFire2Radius, rects.btnFire2Center),
        btnJumpCenter = if (alignJumpButton) alignedCenter("l", rects.btnJumpRadius, rects.btnJumpRadius, rects.btnJumpCenter) else rects.btnJumpCenter,
    )
}
