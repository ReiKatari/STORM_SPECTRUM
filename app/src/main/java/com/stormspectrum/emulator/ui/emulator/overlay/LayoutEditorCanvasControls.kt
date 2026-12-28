package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CustomControlPos
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.OrientationControlsLayout
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.ScreenRectConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlin.math.abs
import kotlin.math.round
import kotlin.math.roundToInt

private fun snapScreenFraction(value: Float, gridMode: GridSnapMode, min: Float, max: Float): Float {
    val snapped = if (gridMode != GridSnapMode.OFF && gridMode.stepFraction > 0f) {
        round(value / gridMode.stepFraction) * gridMode.stepFraction
    } else {
        value
    }
    return snapped.coerceIn(min, max)
}

@Composable
internal fun BoxScope.LayoutEditorScreenFrame(
    activeSystem: SpectrumSystem,
    isLandscape: Boolean,
    containerW: Float,
    containerH: Float,
    viewportRect: Rect,
    currentScreenCfg: ScreenRectConfig,
    gridMode: GridSnapMode,
    liveTestMode: Boolean,
    onPushUndo: () -> Unit,
    onUpdateScreenCfg: (Boolean, (ScreenRectConfig) -> ScreenRectConfig) -> Unit,
    onOpenElements: () -> Unit,
) {
    val colors = watermelon
    val density = LocalDensity.current
    val vpWidthDp = with(density) { viewportRect.width.toDp() }
    val vpHeightDp = with(density) { viewportRect.height.toDp() }
    val latestW by rememberUpdatedState(containerW)
    val latestH by rememberUpdatedState(containerH)
    val latestViewportRect by rememberUpdatedState(viewportRect)
    val latestScreenCfg by rememberUpdatedState(currentScreenCfg)
    val latestGridMode by rememberUpdatedState(gridMode)
    val latestLiveTest by rememberUpdatedState(liveTestMode)
    val latestPushUndo by rememberUpdatedState(onPushUndo)
    val latestUpdateScreenCfg by rememberUpdatedState(onUpdateScreenCfg)

    if (currentScreenCfg.visible) {
        Box(
            modifier = Modifier
                .offset { IntOffset(viewportRect.left.roundToInt(), viewportRect.top.roundToInt()) }
                .size(width = vpWidthDp, height = vpHeightDp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xBB0F172A))
                .border(2.dp, colors.green, RoundedCornerShape(8.dp))
                .pointerInput(activeSystem, isLandscape, liveTestMode) {
                    if (latestLiveTest || SpectrumPrefs.coreConfigState.value.screenViewLocked) return@pointerInput
                    detectDragGestures(
                        onDragStart = { latestPushUndo() },
                    ) { change, dragAmount ->
                        change.consume()
                        val cw = latestW
                        val ch = latestH
                        val vr = latestViewportRect
                        val curCx = (vr.left + vr.width / 2f) / cw
                        val curCy = (vr.top + vr.height / 2f) / ch
                        val curWf = vr.width / cw
                        val curHf = vr.height / ch
                        var nx = snapScreenFraction(curCx + dragAmount.x / cw, latestGridMode, 0.05f, 0.95f)
                        val ny = snapScreenFraction(curCy + dragAmount.y / ch, latestGridMode, 0.05f, 0.95f)
                        if (abs(nx - 0.5f) < 0.018f) nx = 0.5f
                        latestUpdateScreenCfg(false) {
                            it.copy(
                                useCustom = true,
                                screenPreset = 4,
                                centerX = nx,
                                centerY = ny,
                                widthFraction = if (it.useCustom) it.widthFraction else curWf.coerceIn(0.20f, 1.0f),
                                heightFraction = if (it.useCustom) it.heightFraction else curHf.coerceIn(0.20f, 1.0f),
                            )
                        }
                    }
                },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
            ) {
                Icon(Icons.Filled.OpenWith, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.layout_screen_title_fmt,
                        activeSystem.label,
                        stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                    ),
                    color = Color.White,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${viewportRect.width.roundToInt()}x${viewportRect.height.roundToInt()} px | ${currentScreenCfg.rotationDeg}°",
                    color = colors.green,
                    fontFamily = WatermelonMono,
                    fontSize = 10.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(R.string.layout_drag_hint),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 9.5.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (!liveTestMode) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(36.dp)
                        .clip(RoundedCornerShape(topStart = 10.dp))
                        .background(colors.green)
                        .pointerInput(activeSystem, isLandscape) {
                            detectDragGestures(
                                onDragStart = { latestPushUndo() },
                            ) { change, dragAmount ->
                                change.consume()
                                val cw = latestW
                                val ch = latestH
                                val vr = latestViewportRect
                                val cfgSnap = latestScreenCfg
                                val curWf = if (cfgSnap.useCustom) cfgSnap.widthFraction else (vr.width / cw)
                                val curHf = if (cfgSnap.useCustom) cfgSnap.heightFraction else (vr.height / ch)
                                val nwf = snapScreenFraction(curWf + (dragAmount.x * 1.6f) / cw, latestGridMode, 0.20f, 1.0f)
                                val nhf = snapScreenFraction(curHf + (dragAmount.y * 1.6f) / ch, latestGridMode, 0.20f, 1.0f)
                                latestUpdateScreenCfg(false) {
                                    it.copy(
                                        useCustom = true,
                                        screenPreset = 4,
                                        widthFraction = nwf,
                                        heightFraction = nhf,
                                    )
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("⤡", color = colors.onAccent, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                }
            }
        }
    } else {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface2.copy(alpha = 0.90f))
                .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenElements)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.layout_screen_hidden_hint,
                    stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                ),
                color = colors.text2,
                fontFamily = Manrope,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun LayoutEditorCanvasControls(
    activeSystem: SpectrumSystem,
    isLandscape: Boolean,
    profile: SystemOverlayProfile,
    currentControls: OrientationControlsLayout,
    viewportRect: Rect,
    containerW: Float,
    containerH: Float,
    gridMode: GridSnapMode,
    liveTestMode: Boolean,
    livePressedLabel: String?,
    selectedTarget: EditorControlTarget,
    selectedMagicWidgetId: String?,
    magicWidgets: List<MagicButtonWidget>,
    hideDefaultGamepad: Boolean,
    onLivePressedChange: (String, Boolean) -> Unit,
    onSelectTarget: (EditorControlTarget) -> Unit,
    onDragStartTarget: (EditorControlTarget) -> Unit,
    onMoveTarget: (EditorControlTarget, CustomControlPos) -> Unit,
    onSelectMagicWidget: (String) -> Unit,
    onMoveMagicWidget: (String, Float, Float) -> Unit,
    onGuidesChange: (List<ActiveSnapGuide>) -> Unit,
) {
    val colors = watermelon
    val activeTargets = remember(profile, activeSystem) {
        LayoutEditorSnapEngine.activeTargetsFor(profile, profile.showTapeBtn && activeSystem.hasTapeDeck)
    }
    val gameRectFrac = remember(viewportRect, containerW, containerH) {
        val cw = containerW.coerceAtLeast(1f)
        val ch = containerH.coerceAtLeast(1f)
        Rect(
            left = (viewportRect.left / cw).coerceIn(0f, 1f),
            top = (viewportRect.top / ch).coerceIn(0f, 1f),
            right = (viewportRect.right / cw).coerceIn(0f, 1f),
            bottom = (viewportRect.bottom / ch).coerceIn(0f, 1f),
        )
    }

    @Composable
    fun StandardSlot(
        target: EditorControlTarget,
        label: String,
        pos: CustomControlPos,
        baseSizeDp: Int,
        accent: Color,
    ) {
        DraggableNode(
            target = target,
            label = label,
            pos = pos,
            lay = currentControls,
            activeTargets = activeTargets,
            gameRectFrac = gameRectFrac,
            gridMode = gridMode,
            containerW = containerW,
            containerH = containerH,
            baseSizeDp = baseSizeDp,
            accent = accent,
            selected = selectedMagicWidgetId == null && selectedTarget == target,
            liveTestMode = liveTestMode,
            isLivePressed = livePressedLabel == label,
            onLivePressChange = { pressed -> onLivePressedChange(label, pressed) },
            onSelect = { onSelectTarget(target) },
            onDragStart = { onDragStartTarget(target) },
            onGuidesChange = onGuidesChange,
            onMove = { next -> onMoveTarget(target, next) },
        )
    }

    @Composable
    fun QuickIconSlot(
        target: EditorControlTarget,
        icon: ImageVector,
        label: String,
        pos: CustomControlPos,
        accent: Color,
    ) {
        DraggableIconNode(
            target = target,
            icon = icon,
            label = label,
            pos = pos,
            lay = currentControls,
            activeTargets = activeTargets,
            gameRectFrac = gameRectFrac,
            gridMode = gridMode,
            containerW = containerW,
            containerH = containerH,
            accent = accent,
            selected = selectedMagicWidgetId == null && selectedTarget == target,
            liveTestMode = liveTestMode,
            isLivePressed = livePressedLabel == label,
            onLivePressChange = { pressed -> onLivePressedChange(label, pressed) },
            onSelect = { onSelectTarget(target) },
            onDragStart = { onDragStartTarget(target) },
            onGuidesChange = onGuidesChange,
            onMove = { next -> onMoveTarget(target, next) },
        )
    }

    if (!hideDefaultGamepad) {
        if (profile.showDpad) {
            val dpadLabel = if (profile.useAnalogStick) "STICK" else "D-PAD"
            StandardSlot(EditorControlTarget.DPAD, dpadLabel, currentControls.dpadPos, 98, colors.green)
        }
        if (profile.showRightStick) {
            DraggableRightStickNode(
                mode = RightStickMode.fromId(profile.rightStickMode),
                pos = currentControls.rightStickPos,
                lay = currentControls,
                activeTargets = activeTargets,
                gameRectFrac = gameRectFrac,
                gridMode = gridMode,
                containerW = containerW,
                containerH = containerH,
                accent = Color(0xFF38BDF8),
                selected = selectedMagicWidgetId == null && selectedTarget == EditorControlTarget.RIGHT_STICK,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == "R-STICK",
                onLivePressChange = { pressed -> onLivePressedChange("R-STICK", pressed) },
                onSelect = { onSelectTarget(EditorControlTarget.RIGHT_STICK) },
                onDragStart = { onDragStartTarget(EditorControlTarget.RIGHT_STICK) },
                onGuidesChange = onGuidesChange,
                onMove = { next -> onMoveTarget(EditorControlTarget.RIGHT_STICK, next) },
            )
        }
        if (profile.separateFireButtons) {
            if (profile.showFire1Btn) {
                StandardSlot(EditorControlTarget.FIRE1, "F1", currentControls.btnFire1Pos, 64, colors.green)
            }
            if (profile.showFire2Btn) {
                StandardSlot(EditorControlTarget.FIRE2, "F2", currentControls.btnFire2Pos, 64, colors.red)
            }
        } else if (profile.showFire1Btn || profile.showFire2Btn) {
            val clusterLabel = when {
                profile.showFire1Btn && profile.showFire2Btn -> "F1 / F2"
                profile.showFire1Btn -> "F1"
                else -> "F2"
            }
            StandardSlot(EditorControlTarget.FIRE_CLUSTER, clusterLabel, currentControls.fireClusterPos, 98, colors.red)
        }
        if (profile.showJumpBtn) {
            StandardSlot(EditorControlTarget.JUMP, stringResource(R.string.qbtn_jump), currentControls.btnJumpPos, 56, Color(0xFF22C55E))
        }
        if (profile.showTurboBtn) {
            StandardSlot(EditorControlTarget.TURBO, stringResource(R.string.qbtn_turbo), currentControls.btnTurboPos, 56, Color(0xFFF59E0B))
        }
        if (profile.showSpaceBtn) {
            StandardSlot(EditorControlTarget.SPACE, stringResource(R.string.qbtn_space), currentControls.spacePos, 66, colors.green)
        }
        if (profile.showEnterBtn) {
            StandardSlot(EditorControlTarget.ENTER, stringResource(R.string.qbtn_enter), currentControls.enterPos, 66, colors.green)
        }
        if (profile.showKeyboardBtn) {
            StandardSlot(EditorControlTarget.KBD, stringResource(R.string.qbtn_kbd), currentControls.keyboardTogglePos, 74, Color(0xFF38BDF8))
        }
        if (profile.showTapeBtn && activeSystem.hasTapeDeck) {
            StandardSlot(EditorControlTarget.TAPE, stringResource(R.string.qbtn_tape), currentControls.tapeQuickPos, 74, Color(0xFFA855F7))
        }
    }

    magicWidgets.forEach { mWidget ->
        DraggableMagicWidgetNode(
            widget = mWidget,
            isLandscape = isLandscape,
            lay = currentControls,
            activeTargets = activeTargets,
            gameRectFrac = gameRectFrac,
            gridMode = gridMode,
            containerW = containerW,
            containerH = containerH,
            selected = selectedMagicWidgetId == mWidget.id,
            liveTestMode = liveTestMode,
            isLivePressed = livePressedLabel == mWidget.label,
            onLivePressChange = { pressed -> onLivePressedChange(mWidget.label, pressed) },
            onSelect = { onSelectMagicWidget(mWidget.id) },
            onGuidesChange = onGuidesChange,
            onMove = { nx, ny -> onMoveMagicWidget(mWidget.id, nx, ny) },
        )
    }

    if (profile.showQuickStrip && profile.showRewindBtn) {
        QuickIconSlot(EditorControlTarget.REWIND, Icons.Filled.History, stringResource(R.string.qbtn_rewind), currentControls.rewindBtnPos, Color(0xFF94A3B8))
    }
    if (profile.showQuickStrip && profile.showFastForwardBtn) {
        QuickIconSlot(EditorControlTarget.FAST_FORWARD, Icons.Filled.FastForward, stringResource(R.string.qbtn_ff), currentControls.fastForwardBtnPos, colors.green)
    }
    if (profile.showQuickStrip && profile.showQuickSaveBtn) {
        QuickIconSlot(EditorControlTarget.QUICK_SAVE, Icons.Filled.Save, stringResource(R.string.qbtn_qsave), currentControls.quickSaveBtnPos, Color(0xFF38BDF8))
    }
    if (profile.showQuickStrip && profile.showQuickLoadBtn) {
        QuickIconSlot(EditorControlTarget.QUICK_LOAD, Icons.Filled.Upload, stringResource(R.string.qbtn_qload), currentControls.quickLoadBtnPos, Color(0xFFA855F7))
    }
    if (profile.showScreenshotBtn) {
        QuickIconSlot(EditorControlTarget.SCREENSHOT, Icons.Filled.CameraAlt, stringResource(R.string.qbtn_shot), currentControls.screenshotBtnPos, Color(0xFF22C55E))
    }
    if (profile.showMenuBtn || !profile.showQuickStrip) {
        QuickIconSlot(EditorControlTarget.MENU, Icons.Filled.Menu, stringResource(R.string.qbtn_menu), currentControls.menuBtnPos, Color.White)
    }
}
