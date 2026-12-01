package com.stormspectrum.emulator.ui.emulator.overlay

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CustomControlPos
import com.stormspectrum.emulator.model.OrientationControlsLayout
import com.stormspectrum.emulator.model.OverlayLayoutPreset
import com.stormspectrum.emulator.model.ScreenRectConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormBottomBackBar
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.stormBottomSystemBarPadding
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinOverlayView
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.ui.emulator.skin.computeGameViewportRect
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlin.math.roundToInt

private enum class DragTarget {
    DPAD,
    FIRE_CLUSTER,
    FIRE1,
    FIRE2,
    ENTER,
    SPACE,
    KBD_TOGGLE,
    TAPE_QUICK,
    MENU,
    REWIND,
    FAST_FORWARD,
    QUICK_SAVE,
    QUICK_LOAD,
}

class LayoutEditorActivity : AppCompatActivity() {
    companion object {
        private const val EXTRA_SYS_ID = "extra_sys_id"

        fun createIntent(context: Context, system: SpectrumSystem): Intent =
            Intent(context, LayoutEditorActivity::class.java).apply {
                putExtra(EXTRA_SYS_ID, system.sysId)
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SpectrumPrefs.init(this)
        AppThemeManager.init(this)
        AppOrientationManager.applyToActivity(this)
        AppThemeManager.applyEdgeToEdgeTheme(this)
        AppThemeManager.applyImmersiveFullscreen(this)
        val initialSys = SpectrumSystem.fromSysId(intent.getIntExtra(EXTRA_SYS_ID, SpectrumSystem.ZX_SPECTRUM.sysId))

        setContent {
            StormWatermelonTheme {
                LayoutEditorScreen(
                    initialSystem = initialSys,
                    onExit = { finish() },
                )
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            AppThemeManager.applyImmersiveFullscreen(this)
        }
    }
}

@Composable
private fun LayoutEditorScreen(
    initialSystem: SpectrumSystem,
    onExit: () -> Unit,
) {
    val colors = watermelon
    var activeSystem by remember { mutableStateOf(initialSystem) }
    val profile = SpectrumPrefs.overlayStates[activeSystem] ?: SpectrumPrefs.defaultOverlayFor(activeSystem)
    val skinId = SpectrumSkinId.fromKey(SpectrumPrefs.skinStates[activeSystem], activeSystem)
    val skinDimming = SpectrumPrefs.skinDimmingStates[activeSystem] ?: 100
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val undoStack = remember(activeSystem, isLandscape) { mutableStateListOf<Pair<OrientationControlsLayout, ScreenRectConfig>>() }
    var snapGrid by remember { mutableStateOf(true) }
    var selectedTarget by remember { mutableStateOf(DragTarget.DPAD) }
    var toolsCollapsed by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }

    fun requestExit() {
        if (undoStack.isNotEmpty()) {
            showExitConfirm = true
        } else {
            onExit()
        }
    }

    BackHandler(onBack = ::requestExit)

    val layout = if (isLandscape) profile.landscapeControls else profile.portraitControls
    val screenCfg = if (isLandscape) profile.landscapeScreen else profile.portraitScreen

    fun pushUndo() {
        undoStack.add(layout to screenCfg)
        if (undoStack.size > 30) undoStack.removeAt(0)
    }

    fun updateLayout(transform: (OrientationControlsLayout) -> OrientationControlsLayout) {
        SpectrumPrefs.updateOverlayProfile(activeSystem) { cur ->
            val updated = transform(if (isLandscape) cur.landscapeControls else cur.portraitControls)
            if (isLandscape) {
                cur.copy(layoutPreset = OverlayLayoutPreset.CUSTOM.key, landscapeControls = updated)
            } else {
                cur.copy(layoutPreset = OverlayLayoutPreset.CUSTOM.key, portraitControls = updated)
            }
        }
    }

    fun updateScreen(transform: (ScreenRectConfig) -> ScreenRectConfig) {
        SpectrumPrefs.updateOverlayProfile(activeSystem) { cur ->
            val updated = transform(if (isLandscape) cur.landscapeScreen else cur.portraitScreen)
            if (isLandscape) cur.copy(landscapeScreen = updated) else cur.copy(portraitScreen = updated)
        }
    }

    fun snap(v: Float): Float = if (snapGrid) (v * 40f).roundToInt() / 40f else v

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07090F)),
    ) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val vp = remember(widthPx, heightPx, activeSystem, skinId, screenCfg) {
            computeGameViewportRect(
                containerW = widthPx.toInt(),
                containerH = heightPx.toInt(),
                system = activeSystem,
                skinId = skinId,
                aspectMode = screenCfg.aspectMode,
                nativeW = activeSystem.defaultWidth,
                nativeH = activeSystem.defaultHeight,
                customScreen = screenCfg,
            )
        }

        // Background skin preview
        ConsoleSkinOverlayView(
            skinId = skinId,
            screenRect = vp,
            dimmingPercent = skinDimming,
            modifier = Modifier.fillMaxSize(),
        )

        // Viewport outline + snap grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (snapGrid) {
                val cols = 20
                val rows = 20
                for (c in 1 until cols) {
                    val x = size.width * (c / cols.toFloat())
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                }
                for (r in 1 until rows) {
                    val y = size.height * (r / rows.toFloat())
                    drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
            }
            drawRect(
                color = colors.green.copy(alpha = 0.75f),
                topLeft = Offset(vp.left, vp.top),
                size = vp.size,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f)),
                ),
            )
        }

        // Draggable controls
        fun getPos(t: DragTarget): CustomControlPos = when (t) {
            DragTarget.DPAD -> layout.dpadPos
            DragTarget.FIRE_CLUSTER -> layout.fireClusterPos
            DragTarget.FIRE1 -> layout.btnFire1Pos
            DragTarget.FIRE2 -> layout.btnFire2Pos
            DragTarget.ENTER -> layout.enterPos
            DragTarget.SPACE -> layout.spacePos
            DragTarget.KBD_TOGGLE -> layout.keyboardTogglePos
            DragTarget.TAPE_QUICK -> layout.tapeQuickPos
            DragTarget.MENU -> layout.menuBtnPos
            DragTarget.REWIND -> layout.rewindBtnPos
            DragTarget.FAST_FORWARD -> layout.fastForwardBtnPos
            DragTarget.QUICK_SAVE -> layout.quickSaveBtnPos
            DragTarget.QUICK_LOAD -> layout.quickLoadBtnPos
        }

        fun setPos(t: DragTarget, pos: CustomControlPos) {
            updateLayout { cur ->
                when (t) {
                    DragTarget.DPAD -> cur.copy(dpadPos = pos)
                    DragTarget.FIRE_CLUSTER -> cur.copy(fireClusterPos = pos)
                    DragTarget.FIRE1 -> cur.copy(btnFire1Pos = pos)
                    DragTarget.FIRE2 -> cur.copy(btnFire2Pos = pos)
                    DragTarget.ENTER -> cur.copy(enterPos = pos)
                    DragTarget.SPACE -> cur.copy(spacePos = pos)
                    DragTarget.KBD_TOGGLE -> cur.copy(keyboardTogglePos = pos)
                    DragTarget.TAPE_QUICK -> cur.copy(tapeQuickPos = pos)
                    DragTarget.MENU -> cur.copy(menuBtnPos = pos)
                    DragTarget.REWIND -> cur.copy(rewindBtnPos = pos)
                    DragTarget.FAST_FORWARD -> cur.copy(fastForwardBtnPos = pos)
                    DragTarget.QUICK_SAVE -> cur.copy(quickSaveBtnPos = pos)
                    DragTarget.QUICK_LOAD -> cur.copy(quickLoadBtnPos = pos)
                }
            }
        }

        val visibleTargets = buildList {
            add(DragTarget.DPAD)
            if (profile.separateFireButtons) {
                add(DragTarget.FIRE1)
                add(DragTarget.FIRE2)
            } else {
                add(DragTarget.FIRE_CLUSTER)
            }
            add(DragTarget.ENTER)
            add(DragTarget.SPACE)
            if (profile.showKeyboardBtn) add(DragTarget.KBD_TOGGLE)
            if (profile.showTapeBtn && activeSystem.hasTapeDeck) add(DragTarget.TAPE_QUICK)
            if (profile.showQuickStrip) {
                if (profile.showMenuBtn) add(DragTarget.MENU)
                if (profile.showRewindBtn) add(DragTarget.REWIND)
                if (profile.showFastForwardBtn) add(DragTarget.FAST_FORWARD)
                if (profile.showQuickSaveBtn) add(DragTarget.QUICK_SAVE)
                if (profile.showQuickLoadBtn) add(DragTarget.QUICK_LOAD)
            }
        }

        visibleTargets.forEach { target ->
            val pos = getPos(target)
            val currentPosState by rememberUpdatedState(pos)
            val handleSizeDp = when (target) {
                DragTarget.DPAD, DragTarget.FIRE_CLUSTER -> 90.dp
                DragTarget.FIRE1, DragTarget.FIRE2 -> 56.dp
                DragTarget.ENTER, DragTarget.SPACE, DragTarget.KBD_TOGGLE, DragTarget.TAPE_QUICK -> 52.dp
                else -> 38.dp
            }
            val handlePx = with(density) { handleSizeDp.toPx() }
            val cx = pos.xFraction * widthPx - handlePx / 2f
            val cy = pos.yFraction * heightPx - handlePx / 2f
            val selected = selectedTarget == target

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset { IntOffset(cx.roundToInt(), cy.roundToInt()) }
                    .size(handleSizeDp)
                    .clip(CircleShape)
                    .background(if (selected) colors.green.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.55f))
                    .border(2.dp, if (selected) colors.green else Color.White.copy(alpha = 0.65f), CircleShape)
                    .pointerInput(target, widthPx, heightPx, snapGrid) {
                        detectDragGestures(
                            onDragStart = {
                                selectedTarget = target
                                pushUndo()
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val nx = snap((currentPosState.xFraction + dragAmount.x / widthPx).coerceIn(0.05f, 0.95f))
                                val ny = snap((currentPosState.yFraction + dragAmount.y / heightPx).coerceIn(0.05f, 0.95f))
                                setPos(target, currentPosState.copy(xFraction = nx, yFraction = ny))
                            },
                        )
                    }
                    .clickable { selectedTarget = target },
            ) {
                val icon: ImageVector? = when (target) {
                    DragTarget.MENU -> Icons.Filled.Menu
                    DragTarget.REWIND -> Icons.Filled.History
                    DragTarget.FAST_FORWARD -> Icons.Filled.FastForward
                    DragTarget.QUICK_SAVE -> Icons.Filled.Save
                    DragTarget.QUICK_LOAD -> Icons.Filled.Upload
                    DragTarget.KBD_TOGGLE -> Icons.Filled.Keyboard
                    DragTarget.TAPE_QUICK -> Icons.Filled.Album
                    else -> null
                }
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                } else {
                    Text(
                        text = when (target) {
                            DragTarget.DPAD -> if (profile.useAnalogStick) "STICK" else "D-PAD"
                            DragTarget.FIRE_CLUSTER -> "F1/F2"
                            DragTarget.FIRE1 -> "F1"
                            DragTarget.FIRE2 -> "F2"
                            DragTarget.ENTER -> "ENT"
                            DragTarget.SPACE -> "SPC"
                            else -> ""
                        },
                        color = Color.White,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Top toolbar
        Surface(
            color = colors.surface.copy(alpha = 0.93f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .fillMaxWidth()
                .border(1.dp, colors.line, RoundedCornerShape(14.dp)),
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.layout_editor_title, activeSystem.label),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ToolbarIconBtn(
                            icon = Icons.AutoMirrored.Filled.Undo,
                            active = undoStack.isNotEmpty(),
                            onClick = {
                                val prev = undoStack.removeLastOrNull() ?: return@ToolbarIconBtn
                                SpectrumPrefs.updateOverlayProfile(activeSystem) { cur ->
                                    if (isLandscape) cur.copy(landscapeControls = prev.first, landscapeScreen = prev.second)
                                    else cur.copy(portraitControls = prev.first, portraitScreen = prev.second)
                                }
                            },
                        )
                        ToolbarIconBtn(
                            icon = Icons.Filled.GridOn,
                            active = snapGrid,
                            onClick = { snapGrid = !snapGrid },
                        )
                        ToolbarIconBtn(
                            icon = Icons.Filled.CenterFocusStrong,
                            active = false,
                            onClick = {
                                pushUndo()
                                SpectrumPrefs.updateOverlayProfile(activeSystem) { cur ->
                                    if (isLandscape) {
                                        cur.copy(
                                            layoutPreset = OverlayLayoutPreset.CLASSIC_ARCADE.key,
                                            landscapeControls = OrientationControlsLayout.defaultLandscape(),
                                        )
                                    } else {
                                        cur.copy(
                                            layoutPreset = OverlayLayoutPreset.CLASSIC_ARCADE.key,
                                            portraitControls = OrientationControlsLayout.defaultPortrait(),
                                        )
                                    }
                                }
                            },
                        )
                    }
                }

                // System tabs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    SpectrumSystem.entries.forEach { sys ->
                        val active = activeSystem == sys
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.green else colors.surface2)
                                .clickable { activeSystem = sys }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                        ) {
                            Text(sys.label, color = if (active) colors.onAccent else colors.text2, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (!toolsCollapsed) {
                    val curSelPos = getPos(selectedTarget)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${selectedTarget.name} ${(curSelPos.scale * 100).roundToInt()}%",
                            color = colors.text,
                            fontFamily = WatermelonMono,
                            fontSize = 10.sp,
                            modifier = Modifier.width(120.dp),
                        )
                        Slider(
                            value = curSelPos.scale,
                            onValueChange = { s -> setPos(selectedTarget, curSelPos.copy(scale = s)) },
                            valueRange = 0.65f..1.55f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = colors.green, activeTrackColor = colors.green),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf(
                            0 to R.string.screen_preset_skin,
                            1 to R.string.screen_preset_max,
                            2 to R.string.screen_preset_fullscreen,
                            3 to R.string.screen_preset_integer,
                        ).forEach { (presetId, labelRes) ->
                            val selected = !screenCfg.useCustom && screenCfg.screenPreset == presetId
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) colors.greenDim else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(8.dp))
                                    .clickable {
                                        pushUndo()
                                        updateScreen { it.copy(useCustom = false, screenPreset = presetId) }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                            ) {
                                Text(stringResource(labelRes), color = if (selected) colors.green else colors.text2, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.surface2)
                        .clickable { toolsCollapsed = !toolsCollapsed }
                        .padding(vertical = 3.dp),
                ) {
                    Text(
                        text = if (toolsCollapsed) stringResource(R.string.show_controls) else stringResource(R.string.hide_controls),
                        color = colors.text2,
                        fontSize = 10.sp,
                    )
                }
            }
        }

        StormBottomBackBar(
            onBack = ::requestExit,
            backgroundColor = Color.Transparent,
            showDivider = false,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (showExitConfirm) {
            StormDsDialogScaffold(
                onDismiss = { showExitConfirm = false },
                title = stringResource(R.string.layout_editor_title, activeSystem.label),
                icon = Icons.Filled.Save,
                maxWidth = 460.dp,
                maxHeightFraction = 0.70f,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.overlay_open_layout_editor_desc, activeSystem.label),
                        color = colors.text2,
                        fontSize = 13.sp,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                .clickable {
                                    val initial = undoStack.firstOrNull()
                                    if (initial != null) {
                                        SpectrumPrefs.updateOverlayProfile(activeSystem) { cur ->
                                            if (isLandscape) cur.copy(landscapeControls = initial.first, landscapeScreen = initial.second)
                                            else cur.copy(portraitControls = initial.first, portraitScreen = initial.second)
                                        }
                                    }
                                    showExitConfirm = false
                                    onExit()
                                }
                                .padding(vertical = 11.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.cancel),
                                color = colors.text2,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.green)
                                .clickable {
                                    showExitConfirm = false
                                    onExit()
                                }
                                .padding(vertical = 11.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.save),
                                color = colors.onAccent,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolbarIconBtn(
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = watermelon
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) colors.greenDim else colors.surface2)
            .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
    ) {
        Icon(icon, contentDescription = null, tint = if (active) colors.green else colors.text2, modifier = Modifier.size(16.dp))
    }
}
