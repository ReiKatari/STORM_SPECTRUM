package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile

@Composable
internal fun GamepadStandardPadLayer(
    system: SpectrumSystem,
    profile: SystemOverlayProfile,
    style: SpectrumButtonStyle,
    rects: ResolvedControlRects,
    leftControlMode: Int,
    hideStandardPad: Boolean,
    showTapeButton: Boolean,
    keyboardVisible: Boolean,
    effectiveAlpha: Float,
    floatingStickOrigin: Offset?,
    stickDx: Float,
    stickDy: Float,
    stickDxProvider: () -> Float,
    stickDyProvider: () -> Float,
    rightStickDxProvider: () -> Float,
    rightStickDyProvider: () -> Float,
    touchMaskProvider: () -> Int,
) {
    val standardPadAlpha by animateFloatAsState(
        targetValue = if (hideStandardPad) 0f else 1f,
        animationSpec = tween(200),
        label = "standardPadFade",
    )
    if (standardPadAlpha > 0.01f) {
        Box(modifier = Modifier.fillMaxSize().alpha(standardPadAlpha)) {
            if (profile.showDpad) {
                when (leftControlMode) {
                    1 -> ModernAnalogStick(
                        center = rects.dpadCenter,
                        radius = rects.dpadRadius,
                        stickDxProvider = stickDxProvider,
                        stickDyProvider = stickDyProvider,
                        style = style,
                        touchMaskProvider = touchMaskProvider,
                        stickStyle = profile.stickStyle,
                        directionMaskBitMask = DPAD_DIRECTION_MASK,
                    )
                    2 -> FloatingInvisibleAnalogStick(
                        origin = floatingStickOrigin,
                        knobOffset = Offset(stickDx, stickDy),
                        radiusPx = rects.dpadRadius,
                        style = style,
                        alpha = effectiveAlpha,
                    )
                    else -> Modern3DDpad(
                        center = rects.dpadCenter,
                        radius = rects.dpadRadius,
                        style = style,
                        touchMaskProvider = touchMaskProvider,
                        dpadStyle = profile.dpadStyle,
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
                    centerLabel = "R",
                )
            }

            val showFire2 = when (system) {
                SpectrumSystem.ZX80, SpectrumSystem.ZX81, SpectrumSystem.JUPITER_ACE -> false
                else -> profile.showFire2Btn
            }
            val showJump = when (system) {
                SpectrumSystem.ZX_SPECTRUM_NEXT -> true
                SpectrumSystem.ZX80, SpectrumSystem.ZX81, SpectrumSystem.JUPITER_ACE -> false
                else -> profile.showJumpBtn
            }
            val fire1Label = when (system) {
                SpectrumSystem.ZX_SPECTRUM_NEXT -> "A"
                SpectrumSystem.JUPITER_ACE -> "ACT"
                else -> "F1"
            }
            val fire2Label = when (system) {
                SpectrumSystem.ZX_SPECTRUM_NEXT -> "B"
                SpectrumSystem.SAM_COUPE -> "F2"
                else -> "F2"
            }
            val jumpLabel = if (system == SpectrumSystem.ZX_SPECTRUM_NEXT) "C" else "JMP"

            if (showFire2) {
                ConcaveCircleButton(
                    label = fire2Label,
                    center = rects.btnFire2Center,
                    radius = rects.btnFire2Radius,
                    topColor = style.fire2Top,
                    bottomColor = style.fire2Bottom,
                    borderGlow = style.glow,
                    textColor = style.labelColor,
                    keyBit = MASK_FIRE2,
                    touchMaskProvider = touchMaskProvider,
                    fontSize = 17.5.sp,
                    system = system,
                )
            }
            if (profile.showFire1Btn) {
                ConcaveCircleButton(
                    label = fire1Label,
                    center = rects.btnFire1Center,
                    radius = rects.btnFire1Radius,
                    topColor = style.fire1Top,
                    bottomColor = style.fire1Bottom,
                    borderGlow = style.glow,
                    textColor = style.labelColor,
                    keyBit = MASK_FIRE1,
                    touchMaskProvider = touchMaskProvider,
                    fontSize = 18.5.sp,
                    system = system,
                )
            }
            if (showJump) {
                ConcaveCircleButton(
                    label = jumpLabel,
                    center = rects.btnJumpCenter,
                    radius = rects.btnJumpRadius,
                    topColor = style.jumpTop,
                    bottomColor = style.jumpBottom,
                    borderGlow = style.glow,
                    textColor = style.labelColor,
                    keyBit = MASK_JUMP,
                    touchMaskProvider = touchMaskProvider,
                    fontSize = 12.5.sp,
                    system = system,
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
                    system = system,
                )
            }

            val rainbowPills = system == SpectrumSystem.ZX_SPECTRUM
            if (profile.showSpaceBtn) {
                SystemPillButton(
                    label = "SPACE",
                    center = rects.spaceCenter,
                    widthPx = rects.spaceW,
                    heightPx = rects.spaceH,
                    topColor = style.auxTop,
                    bottomColor = style.pillBg,
                    borderColor = style.dpadBorder,
                    glowColor = style.glow,
                    textColor = style.labelColor,
                    keyBit = MASK_SPACE,
                    touchMaskProvider = touchMaskProvider,
                )
            }
            if (profile.showEnterBtn) {
                SystemPillButton(
                    label = "ENTER",
                    center = rects.enterCenter,
                    widthPx = rects.enterW,
                    heightPx = rects.enterH,
                    topColor = style.auxTop,
                    bottomColor = style.pillBg,
                    borderColor = style.dpadBorder,
                    glowColor = style.glow,
                    textColor = style.labelColor,
                    keyBit = MASK_ENTER,
                    touchMaskProvider = touchMaskProvider,
                )
            }
            if (profile.showKeyboardBtn) {
                SystemPillButton(
                    label = "KBD",
                    center = rects.kbdCenter,
                    widthPx = rects.kbdW,
                    heightPx = rects.kbdH,
                    topColor = style.auxTop,
                    bottomColor = style.auxBottom,
                    borderColor = style.dpadBorder,
                    glowColor = style.glow,
                    textColor = style.labelColor,
                    keyBit = MASK_KBD,
                    touchMaskProvider = touchMaskProvider,
                    isActiveGlow = keyboardVisible,
                    showRainbowAccent = rainbowPills,
                )
            }
            if (showTapeButton) {
                SystemPillButton(
                    label = "TAPE",
                    center = rects.tapeCenter,
                    widthPx = rects.tapeW,
                    heightPx = rects.tapeH,
                    topColor = style.auxTop,
                    bottomColor = style.auxBottom,
                    borderColor = style.dpadBorder,
                    glowColor = style.glow,
                    textColor = style.labelColor,
                    keyBit = MASK_TAPE,
                    touchMaskProvider = touchMaskProvider,
                )
            }
        }
    }

}
