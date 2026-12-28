package com.stormspectrum.emulator.ui.emulator.overlay
import androidx.compose.material.IconButton

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.SystemOverlayProfile
import kotlin.math.roundToInt

/**
 * Edge-to-Edge Full-Width Rectangular Portrait Hotkey DockBar (left = 0f, right = fullW,
 * sharp rectangle with 0.8.dp border, strictly hotkey-ONLY, ZERO FPS/status/platform pills,
 * ZERO floating Reset button!) & Symmetric 2x2 Landscape Hotkey Wings (8 hotkeys including
 * Left-Handed Mirror).
 */
@Composable
internal fun GamepadDockBarHost(
    isArcadePlatform: Boolean = false,
    profile: SystemOverlayProfile,
    playfield: PlayfieldLayout,
    style: SpectrumButtonStyle,
    alpha: Float,
    fastForwardActive: Boolean,
    rewindActive: Boolean,
    useLeftHanded: Boolean,
    onMenuClick: () -> Unit,
    onRewindHoldChanged: (Boolean) -> Unit,
    onRewindToggle: () -> Unit = { onRewindHoldChanged(!rewindActive) },
    onRewindRestoreState: (Boolean) -> Unit = onRewindHoldChanged,
    onRewindRadialStart: (Offset) -> Unit = {},
    onRewindRadialMove: (Offset) -> Unit = {},
    onRewindRadialEnd: () -> Unit = {},
    onFastForwardClick: () -> Unit,
    onFastForwardHoldChanged: (Boolean) -> Unit,
    onFastForwardRestoreState: (Boolean) -> Unit = onFastForwardHoldChanged,
    onLongPressRadialStart: (Offset) -> Unit,
    onLongPressRadialMove: (Offset) -> Unit,
    onLongPressRadialEnd: () -> Unit,
    onQuickSave: () -> Unit,
    onQuickLoad: () -> Unit,
    onScreenshot: () -> Unit,
    onCycleLeftControlMode: () -> Unit,
    onToggleLeftHanded: () -> Unit,
) {
    if (!profile.showQuickStrip) return
    val density = LocalDensity.current
    val curLeftMode = profile.effectiveLeftControlMode(isArcadePlatform)
    val stickNonDefaultActive = if (isArcadePlatform) curLeftMode == 2 else curLeftMode != 0
    val overrides = profile.buttonIconOverrides

    val nesCrimson = Color(0xFFEF4444)
    val hotkeys = buildList {
        if (profile.showMenuBtn || !profile.showQuickStrip) {
            add(
                DockHotkeySpec(
                    id = DockHotkeyId.MENU,
                    icon = OverlayCustomizationKit.resolveIconOverride(overrides, "MENU", resolveDockDefaultIcon(DockHotkeyId.MENU, curLeftMode)),
                    contentDesc = stringResource(R.string.hotkey_menu),
                    accent = Color.White,
                    onClick = onMenuClick,
                ),
            )
        }
        if (profile.showQuickSaveBtn) {
            add(
                DockHotkeySpec(
                    id = DockHotkeyId.QUICK_SAVE,
                    icon = OverlayCustomizationKit.resolveIconOverride(overrides, "QUICK_SAVE", resolveDockDefaultIcon(DockHotkeyId.QUICK_SAVE, curLeftMode)),
                    contentDesc = stringResource(R.string.hotkey_quick_save),
                    accent = Color(0xFF38BDF8),
                    onClick = onQuickSave,
                ),
            )
        }
        if (profile.showQuickLoadBtn) {
            add(
                DockHotkeySpec(
                    id = DockHotkeyId.QUICK_LOAD,
                    icon = OverlayCustomizationKit.resolveIconOverride(overrides, "QUICK_LOAD", resolveDockDefaultIcon(DockHotkeyId.QUICK_LOAD, curLeftMode)),
                    contentDesc = stringResource(R.string.hotkey_quick_load),
                    accent = Color(0xFFA855F7),
                    onClick = onQuickLoad,
                ),
            )
        }
        if (profile.showFastForwardBtn) {
            add(
                DockHotkeySpec(
                    id = DockHotkeyId.FAST_FORWARD,
                    icon = OverlayCustomizationKit.resolveIconOverride(overrides, "FAST_FORWARD", resolveDockDefaultIcon(DockHotkeyId.FAST_FORWARD, curLeftMode)),
                    contentDesc = stringResource(R.string.hotkey_fast_forward),
                    accent = nesCrimson,
                    active = fastForwardActive,
                    pulseGlow = true,
                    isFastForwardTrigger = true,
                    onClick = onFastForwardClick,
                ),
            )
        }
        if (profile.showRewindBtn) {
            add(
                DockHotkeySpec(
                    id = DockHotkeyId.REWIND,
                    icon = OverlayCustomizationKit.resolveIconOverride(overrides, "REWIND", resolveDockDefaultIcon(DockHotkeyId.REWIND, curLeftMode)),
                    contentDesc = stringResource(R.string.hotkey_rewind),
                    accent = Color(0xFFA855F7),
                    active = rewindActive,
                    pulseGlow = true,
                    isRewindHold = true,
                ),
            )
        }
        if (profile.showScreenshotBtn) {
            add(
                DockHotkeySpec(
                    id = DockHotkeyId.SCREENSHOT,
                    icon = OverlayCustomizationKit.resolveIconOverride(overrides, "SCREENSHOT", resolveDockDefaultIcon(DockHotkeyId.SCREENSHOT, curLeftMode)),
                    contentDesc = stringResource(R.string.hotkey_screenshot),
                    accent = Color(0xFF00E5FF),
                    onClick = onScreenshot,
                ),
            )
        }
        add(
            DockHotkeySpec(
                id = DockHotkeyId.CONTROL_MODE,
                icon = resolveLeftControlModeIcon(curLeftMode),
                contentDesc = stringResource(R.string.hotkey_left_control_mode),
                accent = nesCrimson,
                active = stickNonDefaultActive,
                onClick = onCycleLeftControlMode,
            ),
        )
        add(
            DockHotkeySpec(
                id = DockHotkeyId.LEFT_HANDED,
                icon = resolveDockDefaultIcon(DockHotkeyId.LEFT_HANDED, curLeftMode),
                contentDesc = stringResource(R.string.hotkey_left_handed_mirror),
                accent = nesCrimson,
                active = useLeftHanded,
                onClick = onToggleLeftHanded,
            ),
        )
    }

    if (hotkeys.isEmpty()) return

    val hotkeyScale = (profile.scalePercent.coerceIn(70, 145) / 100f).coerceIn(0.85f, 1.15f)

    // Portrait: Edge-to-Edge Full-Width Rectangular Hotkey DockBar (sharp rectangle, 0.8.dp border)
    if (!playfield.isLandscape && !playfield.isStretchMode) {
        val dock = playfield.dockBarRect
        val dockW = with(density) { dock.width.toDp() }
        val dockH = with(density) { dock.height.toDp() }
        val ordered = (if (useLeftHanded) hotkeys.reversed() else hotkeys).take(8)
        val gapDp = if (ordered.size >= 8) 3.dp else 5.dp
        val desiredBtnDp = (44.dp * hotkeyScale).coerceIn(36.dp, 46.dp)
        val maxBtnByW = ((dockW - 12.dp - gapDp * (ordered.size - 1)) / ordered.size).coerceAtLeast(34.dp)
        val maxBtnByH = (dockH - 4.dp).coerceAtLeast(34.dp)
        val btnSizeDp = minOf(desiredBtnDp, maxBtnByW, maxBtnByH).coerceIn(34.dp, 46.dp)
        val shape = OverlayCustomizationKit.resolveHotkeyShape(profile.hotkeyStyle)

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset(dock.left.roundToInt(), dock.top.roundToInt()) }
                .size(dockW, dockH)
                .background(Color(0xEB0B0F1A))
                .drawBehind {
                    val hairline = 0.8.dp.toPx()
                    val strokeColor = nesCrimson.copy(alpha = 0.28f)
                    drawLine(strokeColor, Offset(0f, hairline * 0.5f), Offset(size.width, hairline * 0.5f), strokeWidth = hairline)
                    drawLine(strokeColor, Offset(0f, size.height - hairline * 0.5f), Offset(size.width, size.height - hairline * 0.5f), strokeWidth = hairline)
                }
                .windowInsetsPadding(
                    WindowInsets.safeDrawing
                        .only(WindowInsetsSides.Horizontal)
                        .union(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                )
                .padding(horizontal = 6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(gapDp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ordered.forEach { item ->
                    StormDrawerIconButton(
                        icon = item.icon,
                        contentDescription = item.contentDesc,
                        sizeDp = btnSizeDp,
                        shape = shape,
                        accentColor = item.accent,
                        borderGlow = nesCrimson,
                        active = item.active,
                        pulseGlow = item.pulseGlow,
                        alpha = alpha,
                        isRewindHold = item.isRewindHold,
                        isFastForwardTrigger = item.isFastForwardTrigger,
                        onClick = item.onClick,
                        onRewindToggle = onRewindToggle,
                        onRewindRestoreState = onRewindRestoreState,
                        onRewindHoldChanged = onRewindHoldChanged,
                        onRewindRadialStart = onRewindRadialStart,
                        onRewindRadialMove = onRewindRadialMove,
                        onRewindRadialEnd = onRewindRadialEnd,
                        onFastForwardPressChanged = onFastForwardHoldChanged,
                        onFastForwardRestoreState = onFastForwardRestoreState,
                        onLongPressRadialStart = onLongPressRadialStart,
                        onLongPressRadialMove = onLongPressRadialMove,
                        onLongPressRadialEnd = onLongPressRadialEnd,
                    )
                }
            }
        }
        return
    }

    // Landscape: Symmetric 2x2 Hotkey Wings (4 left + 4 right = 8 hotkeys)
    if (playfield.isLandscape && playfield.hasSideWings) {
        val splitIdx = (hotkeys.size + 1) / 2
        val leftList = if (useLeftHanded) hotkeys.drop(splitIdx).reversed() else hotkeys.take(splitIdx)
        val rightList = if (useLeftHanded) hotkeys.take(splitIdx).reversed() else hotkeys.drop(splitIdx)
        val wingShape = OverlayCustomizationKit.resolveHotkeyShape(profile.hotkeyStyle)

        LandscapeWingHotkeyGrid(
            wingRect = playfield.leftWingRect,
            isRightWing = false,
            items = leftList,
            hotkeyScale = hotkeyScale,
            shape = wingShape,
            accentColor = nesCrimson,
            alpha = alpha,
            onRewindToggle = onRewindToggle,
            onRewindRestoreState = onRewindRestoreState,
            onRewindHoldChanged = onRewindHoldChanged,
            onRewindRadialStart = onRewindRadialStart,
            onRewindRadialMove = onRewindRadialMove,
            onRewindRadialEnd = onRewindRadialEnd,
            onFastForwardRestoreState = onFastForwardRestoreState,
            onFastForwardHoldChanged = onFastForwardHoldChanged,
            onLongPressRadialStart = onLongPressRadialStart,
            onLongPressRadialMove = onLongPressRadialMove,
            onLongPressRadialEnd = onLongPressRadialEnd,
        )
        LandscapeWingHotkeyGrid(
            wingRect = playfield.rightWingRect,
            isRightWing = true,
            items = rightList,
            hotkeyScale = hotkeyScale,
            shape = wingShape,
            accentColor = nesCrimson,
            alpha = alpha,
            onRewindToggle = onRewindToggle,
            onRewindRestoreState = onRewindRestoreState,
            onRewindHoldChanged = onRewindHoldChanged,
            onRewindRadialStart = onRewindRadialStart,
            onRewindRadialMove = onRewindRadialMove,
            onRewindRadialEnd = onRewindRadialEnd,
            onFastForwardRestoreState = onFastForwardRestoreState,
            onFastForwardHoldChanged = onFastForwardHoldChanged,
            onLongPressRadialStart = onLongPressRadialStart,
            onLongPressRadialMove = onLongPressRadialMove,
            onLongPressRadialEnd = onLongPressRadialEnd,
        )
        return
    }

    // Stretch/Fullscreen compact edge hotkey strip
    val edge = playfield.edgeHandleRect
    val edgeSzDp = with(density) { edge.width.toDp() }.coerceIn(32.dp, 40.dp)
    val shape = OverlayCustomizationKit.resolveHotkeyShape(profile.hotkeyStyle)
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.offset { IntOffset(edge.left.roundToInt(), edge.top.roundToInt()) },
    ) {
        hotkeys.take(4).forEach { item ->
            StormDrawerIconButton(
                icon = item.icon,
                contentDescription = item.contentDesc,
                sizeDp = edgeSzDp,
                shape = shape,
                accentColor = item.accent,
                borderGlow = nesCrimson,
                active = item.active,
                pulseGlow = item.pulseGlow,
                alpha = alpha * 0.85f,
                isRewindHold = item.isRewindHold,
                isFastForwardTrigger = item.isFastForwardTrigger,
                onClick = item.onClick,
                onRewindToggle = onRewindToggle,
                onRewindRestoreState = onRewindRestoreState,
                onRewindHoldChanged = onRewindHoldChanged,
                onRewindRadialStart = onRewindRadialStart,
                onRewindRadialMove = onRewindRadialMove,
                onRewindRadialEnd = onRewindRadialEnd,
                onFastForwardPressChanged = onFastForwardHoldChanged,
                onFastForwardRestoreState = onFastForwardRestoreState,
                onLongPressRadialStart = onLongPressRadialStart,
                onLongPressRadialMove = onLongPressRadialMove,
                onLongPressRadialEnd = onLongPressRadialEnd,
            )
        }
    }
}

@Composable
private fun LandscapeWingHotkeyGrid(
    wingRect: Rect,
    isRightWing: Boolean,
    items: List<DockHotkeySpec>,
    hotkeyScale: Float,
    shape: Shape,
    accentColor: Color,
    alpha: Float,
    onRewindToggle: () -> Unit,
    onRewindRestoreState: (Boolean) -> Unit,
    onRewindHoldChanged: (Boolean) -> Unit,
    onRewindRadialStart: (Offset) -> Unit,
    onRewindRadialMove: (Offset) -> Unit,
    onRewindRadialEnd: () -> Unit,
    onFastForwardRestoreState: (Boolean) -> Unit,
    onFastForwardHoldChanged: (Boolean) -> Unit,
    onLongPressRadialStart: (Offset) -> Unit,
    onLongPressRadialMove: (Offset) -> Unit,
    onLongPressRadialEnd: () -> Unit,
) {
    if (items.isEmpty() || wingRect.width < 44f) return
    val density = LocalDensity.current
    val wingWDp = with(density) { wingRect.width.toDp() }
    val cols = if (items.size > 2) 2 else items.size
    val gapDp = 6.dp
    val rows = items.chunked(2)
    val wingHDp = with(density) { (wingRect.height * 0.40f).coerceAtLeast(80f).toDp() }
    val desiredBtnDp = (46.dp * hotkeyScale).coerceIn(44.dp, 54.dp)
    val maxBtnW: Dp = ((wingWDp - 12.dp - gapDp * (cols - 1)) / cols).coerceAtLeast(36.dp)
    val maxBtnH: Dp = ((wingHDp - 12.dp - gapDp * (rows.size - 1)) / rows.size.coerceAtLeast(1)).coerceAtLeast(34.dp)
    val symmetricBtnDp = minOf(desiredBtnDp, maxBtnW, maxBtnH).coerceIn(34.dp, 54.dp)
    val btnSizeDp = symmetricBtnDp

    Box(
        contentAlignment = if (isRightWing) Alignment.TopEnd else Alignment.TopStart,
        modifier = Modifier
            .offset { IntOffset(wingRect.left.roundToInt(), (wingRect.top + 6.dp.toPx()).roundToInt()) }
            .size(width = wingWDp, height = btnSizeDp * rows.size + gapDp * (rows.size + 1)),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(gapDp),
            horizontalAlignment = if (isRightWing) Alignment.End else Alignment.Start,
            modifier = Modifier.fillMaxSize(),
        ) {
            rows.forEach { rowItems ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(gapDp, if (isRightWing) Alignment.End else Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    rowItems.forEach { item ->
                        StormDrawerIconButton(
                            icon = item.icon,
                            contentDescription = item.contentDesc,
                            sizeDp = btnSizeDp,
                            shape = shape,
                            accentColor = item.accent,
                            borderGlow = accentColor,
                            active = item.active,
                            pulseGlow = item.pulseGlow,
                            alpha = alpha,
                            isRewindHold = item.isRewindHold,
                            isFastForwardTrigger = item.isFastForwardTrigger,
                            onClick = item.onClick,
                            onRewindToggle = onRewindToggle,
                            onRewindRestoreState = onRewindRestoreState,
                            onRewindHoldChanged = onRewindHoldChanged,
                            onRewindRadialStart = onRewindRadialStart,
                            onRewindRadialMove = onRewindRadialMove,
                            onRewindRadialEnd = onRewindRadialEnd,
                            onFastForwardPressChanged = onFastForwardHoldChanged,
                            onFastForwardRestoreState = onFastForwardRestoreState,
                            onLongPressRadialStart = onLongPressRadialStart,
                            onLongPressRadialMove = onLongPressRadialMove,
                            onLongPressRadialEnd = onLongPressRadialEnd,
                        )
                    }
                }
            }
        }
    }
}
