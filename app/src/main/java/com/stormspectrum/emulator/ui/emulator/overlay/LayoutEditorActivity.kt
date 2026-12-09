package com.stormspectrum.emulator.ui.emulator.overlay

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CustomControlPos
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicControlProfile
import com.stormspectrum.emulator.model.MagicWidgetShape
import com.stormspectrum.emulator.model.OrientationControlsLayout
import com.stormspectrum.emulator.model.OverlayLayoutPreset
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.ScreenRectConfig
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.ui.common.StormBackButtonBottomPadding
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.common.StormModalBackBarReservedHeight
import com.stormspectrum.emulator.ui.common.UnifiedBackButton
import com.stormspectrum.emulator.ui.common.stormBottomSystemBarPadding
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinOverlayView
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.ui.emulator.skin.computeGameViewportRect
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class EditorControlTarget(val displayTag: String) {
    DPAD("D-PAD"),
    RIGHT_STICK("R-STICK"),
    FIRE_CLUSTER("F1 / F2"),
    FIRE1("F1"),
    FIRE2("F2"),
    JUMP("JMP"),
    TURBO("TRB"),
    SPACE("SPACE"),
    ENTER("ENTER"),
    KBD("KBD"),
    TAPE("TAPE"),
    REWIND("REWIND"),
    FAST_FORWARD("FF"),
    QUICK_SAVE("QSAVE"),
    QUICK_LOAD("QLOAD"),
    SCREENSHOT("SHOT"),
    MENU("MENU"),
}

class LayoutEditorActivity : AppCompatActivity() {
    companion object {
        private const val EXTRA_SYS_ID = "extra_sys_id"
        const val EXTRA_ROM_URI = "extra_rom_uri"

        fun createIntent(context: Context, system: SpectrumSystem, romUri: String = ""): Intent =
            Intent(context, LayoutEditorActivity::class.java).apply {
                putExtra(EXTRA_SYS_ID, system.sysId)
                putExtra("system", system.name)
                if (romUri.isNotBlank()) putExtra(EXTRA_ROM_URI, romUri)
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.hide()
        SpectrumPrefs.init(this)
        MagicProfileRepository.init(this)
        AppThemeManager.init(this)
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyEdgeToEdgeTheme(this)

        val sysByName = intent.getStringExtra("system")?.let { name ->
            runCatching { SpectrumSystem.valueOf(name) }.getOrNull()
        }
        val initialSystem = sysByName ?: SpectrumSystem.fromSysId(
            intent.getIntExtra(EXTRA_SYS_ID, SpectrumSystem.ZX_SPECTRUM.sysId),
        )
        val romUri = intent.getStringExtra(EXTRA_ROM_URI).orEmpty()

        setContent {
            StormWatermelonTheme {
                LayoutEditorScreen(
                    initialSystem = initialSystem,
                    romUri = romUri,
                    onDone = { finish() },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (AppOrientationManager.isLocked()) {
            AppOrientationManager.applyToActivity(this)
        }
        AppThemeManager.applyImmersiveFullscreen(this)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) AppThemeManager.applyImmersiveFullscreen(this)
    }
}

private const val GRID_SNAP_STEP = 0.025f

private fun snapFraction(v: Float, enabled: Boolean, min: Float, max: Float): Float {
    val snapped = if (enabled) (v / GRID_SNAP_STEP).roundToInt() * GRID_SNAP_STEP else v
    return snapped.coerceIn(min, max)
}

@Composable
private fun LayoutEditorScreen(
    initialSystem: SpectrumSystem,
    romUri: String,
    onDone: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        MagicProfileRepository.init(context)
    }
    var activeSystem by remember { mutableStateOf(initialSystem) }
    val allMagicProfiles by MagicProfileRepository.profilesState
    val allMagicBindings by MagicProfileRepository.romBindingsState
    val initialSnapshots = remember {
        SpectrumSystem.entries.associateWith { SpectrumPrefs.getOverlayProfile(it) }
    }
    var draftProfiles by remember { mutableStateOf(initialSnapshots) }
    val undoStack = remember { mutableStateListOf<Pair<SpectrumSystem, SystemOverlayProfile>>() }
    var panelExpanded by remember { mutableStateOf(false) }
    var toolbarAtBottom by remember { mutableStateOf(false) }
    var snapToGrid by remember { mutableStateOf(false) }
    val coreCfg by SpectrumPrefs.coreConfigState
    var liveTestMode by remember { mutableStateOf(false) }
    var livePressedLabel by remember { mutableStateOf<String?>(null) }
    var selectedTarget by remember { mutableStateOf(EditorControlTarget.DPAD) }
    var selectedMagicWidgetId by remember { mutableStateOf<String?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showResetAllConfirm by remember { mutableStateOf(false) }
    var showElementsDialog by remember { mutableStateOf(false) }
    var showMagicStudio by remember { mutableStateOf(false) }
    var showAddMagicButtonDialog by remember { mutableStateOf(false) }
    var editingMagicWidget by remember { mutableStateOf<MagicButtonWidget?>(null) }

    var initialMagicProfile by remember {
        mutableStateOf(
            if (romUri.isNotBlank()) {
                allMagicBindings[romUri]?.let { id -> allMagicProfiles.firstOrNull { it.id == id } }
            } else {
                allMagicProfiles.lastOrNull { it.systemId == initialSystem.sysId } ?: allMagicProfiles.lastOrNull()
            },
        )
    }
    var draftMagicProfile by remember { mutableStateOf(initialMagicProfile) }
    var createdNewProfileForRom by remember { mutableStateOf(false) }

    val selectedMagicWidget = remember(draftMagicProfile, selectedMagicWidgetId) {
        val sid = selectedMagicWidgetId ?: return@remember null
        draftMagicProfile?.widgets?.firstOrNull { it.id == sid }
    }

    val profile = draftProfiles[activeSystem] ?: SpectrumPrefs.getOverlayProfile(activeSystem)
    val hasUnsavedChanges = remember(draftProfiles, initialSnapshots, draftMagicProfile, initialMagicProfile) {
        SpectrumSystem.entries.any { draftProfiles[it] != initialSnapshots[it] } ||
            draftMagicProfile != initialMagicProfile
    }

    fun pushUndoSnapshot() {
        if (undoStack.size >= 40) undoStack.removeAt(0)
        undoStack.add(activeSystem to profile)
    }

    fun setDraftProfile(next: SystemOverlayProfile, recordUndo: Boolean = true) {
        if (next == profile) return
        if (recordUndo) pushUndoSnapshot()
        draftProfiles = draftProfiles + (activeSystem to next)
    }

    fun saveAllAndExit() {
        SpectrumSystem.entries.forEach { sys ->
            val draft = draftProfiles[sys]
            if (draft != null && draft != initialSnapshots[sys]) {
                SpectrumPrefs.saveOverlayProfile(sys, draft)
            }
        }
        val magicDraft = draftMagicProfile
        if (magicDraft != null && (magicDraft != initialMagicProfile || createdNewProfileForRom)) {
            val saved = MagicProfileRepository.saveProfile(magicDraft, context)
            if (romUri.isNotBlank() && MagicProfileRepository.getBoundProfileIdForRom(romUri) != saved.id) {
                MagicProfileRepository.bindProfileToRom(romUri, saved.id, context)
            }
        }
        onDone()
    }

    fun requestExit() {
        if (hasUnsavedChanges) {
            showExitConfirm = true
        } else {
            onDone()
        }
    }

    BackHandler(onBack = ::requestExit)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05070E)),
    ) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val isLandscape = w > h
        val density = LocalDensity.current

        val currentScreenCfg = if (isLandscape) profile.landscapeScreen else profile.portraitScreen
        val currentControls = if (isLandscape) profile.landscapeControls else profile.portraitControls

        fun updateScreenCfg(recordUndo: Boolean = true, transform: (ScreenRectConfig) -> ScreenRectConfig) {
            val nextCfg = transform(currentScreenCfg)
            val next = if (isLandscape) {
                profile.copy(landscapeScreen = nextCfg)
            } else {
                profile.copy(portraitScreen = nextCfg)
            }
            setDraftProfile(next, recordUndo = recordUndo)
        }

        fun updateControls(recordUndo: Boolean = true, transform: (OrientationControlsLayout) -> OrientationControlsLayout) {
            val nextCtrl = transform(currentControls)
            val next = if (isLandscape) {
                profile.copy(layoutPreset = OverlayLayoutPreset.CUSTOM.key, landscapeControls = nextCtrl)
            } else {
                profile.copy(layoutPreset = OverlayLayoutPreset.CUSTOM.key, portraitControls = nextCtrl)
            }
            setDraftProfile(next, recordUndo = recordUndo)
        }

        fun getTargetPos(t: EditorControlTarget): CustomControlPos = when (t) {
            EditorControlTarget.DPAD -> currentControls.dpadPos
            EditorControlTarget.RIGHT_STICK -> currentControls.rightStickPos
            EditorControlTarget.FIRE_CLUSTER -> currentControls.fireClusterPos
            EditorControlTarget.FIRE1 -> currentControls.btnFire1Pos
            EditorControlTarget.FIRE2 -> currentControls.btnFire2Pos
            EditorControlTarget.JUMP -> currentControls.btnJumpPos
            EditorControlTarget.TURBO -> currentControls.btnTurboPos
            EditorControlTarget.SPACE -> currentControls.spacePos
            EditorControlTarget.ENTER -> currentControls.enterPos
            EditorControlTarget.KBD -> currentControls.keyboardTogglePos
            EditorControlTarget.TAPE -> currentControls.tapeQuickPos
            EditorControlTarget.REWIND -> currentControls.rewindBtnPos
            EditorControlTarget.FAST_FORWARD -> currentControls.fastForwardBtnPos
            EditorControlTarget.QUICK_SAVE -> currentControls.quickSaveBtnPos
            EditorControlTarget.QUICK_LOAD -> currentControls.quickLoadBtnPos
            EditorControlTarget.SCREENSHOT -> currentControls.screenshotBtnPos
            EditorControlTarget.MENU -> currentControls.menuBtnPos
        }

        fun setTargetPos(t: EditorControlTarget, nextPos: CustomControlPos, recordUndo: Boolean = false) {
            updateControls(recordUndo = recordUndo) { c ->
                when (t) {
                    EditorControlTarget.DPAD -> c.copy(dpadPos = nextPos)
                    EditorControlTarget.RIGHT_STICK -> c.copy(rightStickPos = nextPos)
                    EditorControlTarget.FIRE_CLUSTER -> c.copy(fireClusterPos = nextPos)
                    EditorControlTarget.FIRE1 -> c.copy(btnFire1Pos = nextPos)
                    EditorControlTarget.FIRE2 -> c.copy(btnFire2Pos = nextPos)
                    EditorControlTarget.JUMP -> c.copy(btnJumpPos = nextPos)
                    EditorControlTarget.TURBO -> c.copy(btnTurboPos = nextPos)
                    EditorControlTarget.SPACE -> c.copy(spacePos = nextPos)
                    EditorControlTarget.ENTER -> c.copy(enterPos = nextPos)
                    EditorControlTarget.KBD -> c.copy(keyboardTogglePos = nextPos)
                    EditorControlTarget.TAPE -> c.copy(tapeQuickPos = nextPos)
                    EditorControlTarget.REWIND -> c.copy(rewindBtnPos = nextPos)
                    EditorControlTarget.FAST_FORWARD -> c.copy(fastForwardBtnPos = nextPos)
                    EditorControlTarget.QUICK_SAVE -> c.copy(quickSaveBtnPos = nextPos)
                    EditorControlTarget.QUICK_LOAD -> c.copy(quickLoadBtnPos = nextPos)
                    EditorControlTarget.SCREENSHOT -> c.copy(screenshotBtnPos = nextPos)
                    EditorControlTarget.MENU -> c.copy(menuBtnPos = nextPos)
                }
            }
        }

        fun canHideTarget(t: EditorControlTarget): Boolean = when (t) {
            EditorControlTarget.MENU -> profile.showQuickStrip
            else -> true
        }

        fun hideTarget(t: EditorControlTarget) {
            when (t) {
                EditorControlTarget.DPAD -> setDraftProfile(profile.copy(showDpad = false))
                EditorControlTarget.RIGHT_STICK -> setDraftProfile(profile.copy(showRightStick = false))
                EditorControlTarget.FIRE_CLUSTER -> setDraftProfile(profile.copy(showFire1Btn = false, showFire2Btn = false))
                EditorControlTarget.FIRE1 -> setDraftProfile(profile.copy(showFire1Btn = false))
                EditorControlTarget.FIRE2 -> setDraftProfile(profile.copy(showFire2Btn = false))
                EditorControlTarget.JUMP -> setDraftProfile(profile.copy(showJumpBtn = false))
                EditorControlTarget.TURBO -> setDraftProfile(profile.copy(showTurboBtn = false))
                EditorControlTarget.SPACE -> setDraftProfile(profile.copy(showSpaceBtn = false))
                EditorControlTarget.ENTER -> setDraftProfile(profile.copy(showEnterBtn = false))
                EditorControlTarget.KBD -> setDraftProfile(profile.copy(showKeyboardBtn = false))
                EditorControlTarget.TAPE -> setDraftProfile(profile.copy(showTapeBtn = false))
                EditorControlTarget.REWIND -> setDraftProfile(profile.copy(showRewindBtn = false))
                EditorControlTarget.FAST_FORWARD -> setDraftProfile(profile.copy(showFastForwardBtn = false))
                EditorControlTarget.QUICK_SAVE -> setDraftProfile(profile.copy(showQuickSaveBtn = false))
                EditorControlTarget.QUICK_LOAD -> setDraftProfile(profile.copy(showQuickLoadBtn = false))
                EditorControlTarget.SCREENSHOT -> setDraftProfile(profile.copy(showScreenshotBtn = false))
                EditorControlTarget.MENU -> if (profile.showQuickStrip) setDraftProfile(profile.copy(showMenuBtn = false))
            }
        }

        val rawSkinId = SpectrumSkinId.fromKey(SpectrumPrefs.getSkinKey(activeSystem), activeSystem)
        val skinId = if (coreCfg.showConsoleSkin) rawSkinId else SpectrumSkinId.NONE
        val viewportRect = computeGameViewportRect(
            containerW = w.roundToInt(),
            containerH = h.roundToInt(),
            system = activeSystem,
            skinId = skinId,
            aspectMode = currentScreenCfg.aspectMode,
            nativeW = activeSystem.defaultWidth,
            nativeH = activeSystem.defaultHeight,
            customScreen = currentScreenCfg,
        )

        if (currentScreenCfg.visible && skinId != SpectrumSkinId.NONE && !(currentScreenCfg.screenPreset == 2 && currentScreenCfg.hideSkinInFullscreen)) {
            ConsoleSkinOverlayView(
                skinId = skinId,
                screenRect = viewportRect,
                dimmingPercent = SpectrumPrefs.getSkinDimming(activeSystem),
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Alignment center snap guides + optional snap grid overlay
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (snapToGrid) {
                val gridStep = 0.05f
                var gx = gridStep
                while (gx < 1f) {
                    drawLine(
                        color = colors.green.copy(alpha = 0.14f),
                        start = Offset(size.width * gx, 0f),
                        end = Offset(size.width * gx, size.height),
                        strokeWidth = 1f,
                    )
                    gx += gridStep
                }
                var gy = gridStep
                while (gy < 1f) {
                    drawLine(
                        color = colors.green.copy(alpha = 0.14f),
                        start = Offset(0f, size.height * gy),
                        end = Offset(size.width, size.height * gy),
                        strokeWidth = 1f,
                    )
                    gy += gridStep
                }
            }
            val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
            drawLine(
                color = colors.green.copy(alpha = 0.24f),
                start = Offset(size.width / 2f, 0f),
                end = Offset(size.width / 2f, size.height),
                strokeWidth = 1.5f,
                pathEffect = dash,
            )
            drawLine(
                color = colors.green.copy(alpha = 0.24f),
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 1.5f,
                pathEffect = dash,
            )
        }

        // INTERACTIVE DRAGGABLE & RESIZABLE GAME SCREEN FRAME
        val vpWidthDp = with(density) { viewportRect.width.toDp() }
        val vpHeightDp = with(density) { viewportRect.height.toDp() }
        val latestW by rememberUpdatedState(w)
        val latestH by rememberUpdatedState(h)
        val latestViewportRect by rememberUpdatedState(viewportRect)
        val latestScreenCfg by rememberUpdatedState(currentScreenCfg)
        val latestSnapToGrid by rememberUpdatedState(snapToGrid)
        val latestLiveTest by rememberUpdatedState(liveTestMode)
        val latestPushUndo by rememberUpdatedState(::pushUndoSnapshot)
        val latestUpdateScreenCfg by rememberUpdatedState(::updateScreenCfg)

        if (currentScreenCfg.visible) {
        Box(
            modifier = Modifier
                .offset { IntOffset(viewportRect.left.roundToInt(), viewportRect.top.roundToInt()) }
                .size(width = vpWidthDp, height = vpHeightDp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xBB0F172A))
                .border(2.dp, colors.green, RoundedCornerShape(8.dp))
                .pointerInput(activeSystem, isLandscape, liveTestMode) {
                    if (latestLiveTest) return@pointerInput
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
                        var nx = snapFraction(curCx + dragAmount.x / cw, latestSnapToGrid, 0.05f, 0.95f)
                        val ny = snapFraction(curCy + dragAmount.y / ch, latestSnapToGrid, 0.05f, 0.95f)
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
                                val nwf = snapFraction(curWf + (dragAmount.x * 1.6f) / cw, latestSnapToGrid, 0.20f, 1.0f)
                                val nhf = snapFraction(curHf + (dragAmount.y * 1.6f) / ch, latestSnapToGrid, 0.20f, 1.0f)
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
                    .clickable { showElementsDialog = true }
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

        // Draggable Main Virtual Controls (per-orientation)
        if (draftMagicProfile?.hideDefaultGamepad != true) {
        if (profile.showDpad) {
            val dpadLabel = if (profile.useAnalogStick) "STICK" else "D-PAD"
            DraggableNode(
                label = dpadLabel,
                pos = currentControls.dpadPos,
                containerW = w,
                containerH = h,
                baseSizeDp = 98,
                accent = colors.green,
                selected = selectedTarget == EditorControlTarget.DPAD,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == dpadLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) dpadLabel else if (livePressedLabel == dpadLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.DPAD },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.DPAD
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.DPAD, next) },
            )
        }

        if (profile.showRightStick) {
            DraggableRightStickNode(
                mode = RightStickMode.fromId(profile.rightStickMode),
                pos = currentControls.rightStickPos,
                containerW = w,
                containerH = h,
                accent = Color(0xFF38BDF8),
                selected = selectedTarget == EditorControlTarget.RIGHT_STICK,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == "R-STICK",
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) "R-STICK" else if (livePressedLabel == "R-STICK") null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.RIGHT_STICK },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.RIGHT_STICK
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.RIGHT_STICK, next) },
            )
        }

        if (profile.separateFireButtons) {
            if (profile.showFire1Btn) {
                DraggableNode(
                    label = "F1",
                    pos = currentControls.btnFire1Pos,
                    containerW = w,
                    containerH = h,
                    baseSizeDp = 64,
                    accent = colors.green,
                    selected = selectedTarget == EditorControlTarget.FIRE1,
                    snapToGrid = snapToGrid,
                    liveTestMode = liveTestMode,
                    isLivePressed = livePressedLabel == "F1",
                    onLivePressChange = { pressed ->
                        livePressedLabel = if (pressed) "F1" else if (livePressedLabel == "F1") null else livePressedLabel
                    },
                    onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.FIRE1 },
                    onDragStart = {
                        selectedMagicWidgetId = null
                        selectedTarget = EditorControlTarget.FIRE1
                        pushUndoSnapshot()
                    },
                    onMove = { next -> setTargetPos(EditorControlTarget.FIRE1, next) },
                )
            }
            if (profile.showFire2Btn) {
                DraggableNode(
                    label = "F2",
                    pos = currentControls.btnFire2Pos,
                    containerW = w,
                    containerH = h,
                    baseSizeDp = 64,
                    accent = colors.red,
                    selected = selectedTarget == EditorControlTarget.FIRE2,
                    snapToGrid = snapToGrid,
                    liveTestMode = liveTestMode,
                    isLivePressed = livePressedLabel == "F2",
                    onLivePressChange = { pressed ->
                        livePressedLabel = if (pressed) "F2" else if (livePressedLabel == "F2") null else livePressedLabel
                    },
                    onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.FIRE2 },
                    onDragStart = {
                        selectedMagicWidgetId = null
                        selectedTarget = EditorControlTarget.FIRE2
                        pushUndoSnapshot()
                    },
                    onMove = { next -> setTargetPos(EditorControlTarget.FIRE2, next) },
                )
            }
        } else if (profile.showFire1Btn || profile.showFire2Btn) {
            val clusterLabel = when {
                profile.showFire1Btn && profile.showFire2Btn -> "F1 / F2"
                profile.showFire1Btn -> "F1"
                else -> "F2"
            }
            DraggableNode(
                label = clusterLabel,
                pos = currentControls.fireClusterPos,
                containerW = w,
                containerH = h,
                baseSizeDp = 98,
                accent = colors.red,
                selected = selectedTarget == EditorControlTarget.FIRE_CLUSTER,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == clusterLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) clusterLabel else if (livePressedLabel == clusterLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.FIRE_CLUSTER },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.FIRE_CLUSTER
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.FIRE_CLUSTER, next) },
            )
        }

        if (profile.showJumpBtn) {
            val jmpLabel = stringResource(R.string.qbtn_jump)
            DraggableNode(
                label = jmpLabel,
                pos = currentControls.btnJumpPos,
                containerW = w,
                containerH = h,
                baseSizeDp = 56,
                accent = Color(0xFF22C55E),
                selected = selectedTarget == EditorControlTarget.JUMP,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == jmpLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) jmpLabel else if (livePressedLabel == jmpLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.JUMP },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.JUMP
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.JUMP, next) },
            )
        }

        if (profile.showTurboBtn) {
            val trbLabel = stringResource(R.string.qbtn_turbo)
            DraggableNode(
                label = trbLabel,
                pos = currentControls.btnTurboPos,
                containerW = w,
                containerH = h,
                baseSizeDp = 56,
                accent = Color(0xFFF59E0B),
                selected = selectedTarget == EditorControlTarget.TURBO,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == trbLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) trbLabel else if (livePressedLabel == trbLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.TURBO },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.TURBO
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.TURBO, next) },
            )
        }

        if (profile.showSpaceBtn) {
            val spaceLabel = stringResource(R.string.qbtn_space)
            DraggableNode(
                label = spaceLabel,
                pos = currentControls.spacePos,
                containerW = w,
                containerH = h,
                baseSizeDp = 66,
                accent = colors.green,
                selected = selectedTarget == EditorControlTarget.SPACE,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == spaceLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) spaceLabel else if (livePressedLabel == spaceLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.SPACE },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.SPACE
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.SPACE, next) },
            )
        }

        if (profile.showEnterBtn) {
            val enterLabel = stringResource(R.string.qbtn_enter)
            DraggableNode(
                label = enterLabel,
                pos = currentControls.enterPos,
                containerW = w,
                containerH = h,
                baseSizeDp = 66,
                accent = colors.green,
                selected = selectedTarget == EditorControlTarget.ENTER,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == enterLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) enterLabel else if (livePressedLabel == enterLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.ENTER },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.ENTER
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.ENTER, next) },
            )
        }

        if (profile.showKeyboardBtn) {
            val kbdLabel = stringResource(R.string.qbtn_kbd)
            DraggableNode(
                label = kbdLabel,
                pos = currentControls.keyboardTogglePos,
                containerW = w,
                containerH = h,
                baseSizeDp = 74,
                accent = Color(0xFF38BDF8),
                selected = selectedTarget == EditorControlTarget.KBD,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == kbdLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) kbdLabel else if (livePressedLabel == kbdLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.KBD },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.KBD
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.KBD, next) },
            )
        }

        if (profile.showTapeBtn && activeSystem.hasTapeDeck) {
            val tapeLabel = stringResource(R.string.qbtn_tape)
            DraggableNode(
                label = tapeLabel,
                pos = currentControls.tapeQuickPos,
                containerW = w,
                containerH = h,
                baseSizeDp = 74,
                accent = Color(0xFFA855F7),
                selected = selectedTarget == EditorControlTarget.TAPE,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == tapeLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) tapeLabel else if (livePressedLabel == tapeLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.TAPE },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.TAPE
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.TAPE, next) },
            )
        }

        }

        // Draggable Magic Custom Buttons
        draftMagicProfile?.widgets.orEmpty().forEach { mWidget ->
            val isSel = selectedMagicWidgetId == mWidget.id
            DraggableMagicWidgetNode(
                widget = mWidget,
                isLandscape = isLandscape,
                containerW = w,
                containerH = h,
                selected = isSel,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == mWidget.label,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) mWidget.label else if (livePressedLabel == mWidget.label) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = mWidget.id },
                onMove = { nx, ny ->
                    val curProf = draftMagicProfile ?: return@DraggableMagicWidgetNode
                    val updatedWidgets = curProf.widgets.map { item ->
                        if (item.id == mWidget.id) {
                            if (isLandscape) item.copy(landscapeX = nx, landscapeY = ny)
                            else item.copy(portraitX = nx, portraitY = ny)
                        } else {
                            item
                        }
                    }
                    draftMagicProfile = curProf.copy(widgets = updatedWidgets)
                },
            )
        }

        // Separately Draggable Quick Action Buttons
        if (profile.showQuickStrip && profile.showRewindBtn) {
            val rewindLabel = stringResource(R.string.qbtn_rewind)
            DraggableIconNode(
                icon = Icons.Filled.History,
                label = rewindLabel,
                pos = currentControls.rewindBtnPos,
                containerW = w,
                containerH = h,
                accent = Color(0xFF94A3B8),
                selected = selectedTarget == EditorControlTarget.REWIND,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == rewindLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) rewindLabel else if (livePressedLabel == rewindLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.REWIND },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.REWIND
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.REWIND, next) },
            )
        }
        if (profile.showQuickStrip && profile.showFastForwardBtn) {
            val ffLabel = stringResource(R.string.qbtn_ff)
            DraggableIconNode(
                icon = Icons.Filled.FastForward,
                label = ffLabel,
                pos = currentControls.fastForwardBtnPos,
                containerW = w,
                containerH = h,
                accent = colors.green,
                selected = selectedTarget == EditorControlTarget.FAST_FORWARD,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == ffLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) ffLabel else if (livePressedLabel == ffLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.FAST_FORWARD },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.FAST_FORWARD
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.FAST_FORWARD, next) },
            )
        }
        if (profile.showQuickStrip && profile.showQuickSaveBtn) {
            val qsaveLabel = stringResource(R.string.qbtn_qsave)
            DraggableIconNode(
                icon = Icons.Filled.Save,
                label = qsaveLabel,
                pos = currentControls.quickSaveBtnPos,
                containerW = w,
                containerH = h,
                accent = Color(0xFF38BDF8),
                selected = selectedTarget == EditorControlTarget.QUICK_SAVE,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == qsaveLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) qsaveLabel else if (livePressedLabel == qsaveLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.QUICK_SAVE },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.QUICK_SAVE
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.QUICK_SAVE, next) },
            )
        }
        if (profile.showQuickStrip && profile.showQuickLoadBtn) {
            val qloadLabel = stringResource(R.string.qbtn_qload)
            DraggableIconNode(
                icon = Icons.Filled.Upload,
                label = qloadLabel,
                pos = currentControls.quickLoadBtnPos,
                containerW = w,
                containerH = h,
                accent = Color(0xFFA855F7),
                selected = selectedTarget == EditorControlTarget.QUICK_LOAD,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == qloadLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) qloadLabel else if (livePressedLabel == qloadLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.QUICK_LOAD },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.QUICK_LOAD
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.QUICK_LOAD, next) },
            )
        }
        if (profile.showScreenshotBtn) {
            val shotLabel = stringResource(R.string.qbtn_shot)
            DraggableIconNode(
                icon = Icons.Filled.CameraAlt,
                label = shotLabel,
                pos = currentControls.screenshotBtnPos,
                containerW = w,
                containerH = h,
                accent = Color(0xFF22C55E),
                selected = selectedTarget == EditorControlTarget.SCREENSHOT,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == shotLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) shotLabel else if (livePressedLabel == shotLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.SCREENSHOT },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.SCREENSHOT
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.SCREENSHOT, next) },
            )
        }
        if (profile.showMenuBtn || !profile.showQuickStrip) {
            val menuLabel = stringResource(R.string.qbtn_menu)
            DraggableIconNode(
                icon = Icons.Filled.Menu,
                label = menuLabel,
                pos = currentControls.menuBtnPos,
                containerW = w,
                containerH = h,
                accent = Color.White,
                selected = selectedTarget == EditorControlTarget.MENU,
                snapToGrid = snapToGrid,
                liveTestMode = liveTestMode,
                isLivePressed = livePressedLabel == menuLabel,
                onLivePressChange = { pressed ->
                    livePressedLabel = if (pressed) menuLabel else if (livePressedLabel == menuLabel) null else livePressedLabel
                },
                onSelect = { selectedMagicWidgetId = null; selectedTarget = EditorControlTarget.MENU },
                onDragStart = {
                    selectedMagicWidgetId = null
                    selectedTarget = EditorControlTarget.MENU
                    pushUndoSnapshot()
                },
                onMove = { next -> setTargetPos(EditorControlTarget.MENU, next) },
            )
        }

        // Floating Dockable Toolbar (Top or Bottom above UnifiedBackButton)
        val toolbarContainerModifier = if (toolbarAtBottom) {
            Modifier
                .align(Alignment.BottomCenter)
                .stormBottomSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(start = 8.dp, end = 8.dp, top = 0.dp, bottom = StormModalBackBarReservedHeight)
        } else {
            Modifier
                .align(Alignment.TopCenter)
                .stormTopSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 0.dp)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = toolbarContainerModifier,
        ) {
            if (toolbarAtBottom && liveTestMode) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface.copy(alpha = 0.92f))
                        .border(1.dp, colors.green.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(start = 12.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                ) {
                    val text = if (livePressedLabel != null) {
                        stringResource(R.string.layout_live_test_pressed_fmt, livePressedLabel!!)
                    } else {
                        stringResource(R.string.layout_live_test_hint)
                    }
                    Text(text, color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(6.dp))
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surface.copy(alpha = 0.95f))
                    .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                    .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    SpectrumSystem.entries.forEach { sys ->
                        val sel = sys == activeSystem
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) colors.green else colors.surface2)
                                .clickable { activeSystem = sys }
                                .padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                        ) {
                            Text(
                                text = sys.label,
                                color = if (sel) colors.onAccent else colors.text,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (panelExpanded) colors.greenDim else colors.surface2)
                            .border(1.dp, if (panelExpanded) colors.green else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable { panelExpanded = !panelExpanded }
                            .padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.layout_screen_btn), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Icon(
                                if (panelExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = colors.green,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (showElementsDialog) colors.greenDim else colors.surface2)
                            .border(1.dp, if (showElementsDialog) colors.green else colors.line, RoundedCornerShape(8.dp))
                            .clickable { showElementsDialog = true }
                            .padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Extension, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(stringResource(R.string.layout_elements_btn), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (toolbarAtBottom) colors.greenDim else colors.surface2)
                            .border(1.dp, if (toolbarAtBottom) colors.green else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable { toolbarAtBottom = !toolbarAtBottom }
                            .padding(start = 7.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapVert,
                            contentDescription = stringResource(R.string.layout_move_bar),
                            tint = colors.green,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    val canUndo = undoStack.isNotEmpty()
                    Box(
                        modifier = Modifier
                            .alpha(if (canUndo) 1f else 0.42f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .clickable(enabled = canUndo) {
                                val last = undoStack.removeAt(undoStack.lastIndex)
                                activeSystem = last.first
                                draftProfiles = draftProfiles + (last.first to last.second)
                            }
                            .padding(start = 7.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(stringResource(R.string.layout_undo), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (snapToGrid) colors.green else colors.surface2)
                            .clickable { snapToGrid = !snapToGrid }
                            .padding(start = 7.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.GridOn, contentDescription = null, tint = if (snapToGrid) colors.onAccent else colors.text2, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(stringResource(R.string.layout_snap_grid), color = if (snapToGrid) colors.onAccent else colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (liveTestMode) colors.green else colors.surface2)
                            .clickable {
                                liveTestMode = !liveTestMode
                                livePressedLabel = null
                            }
                            .padding(start = 7.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.TouchApp, contentDescription = null, tint = if (liveTestMode) colors.onAccent else colors.text2, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(stringResource(R.string.layout_live_test), color = if (liveTestMode) colors.onAccent else colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .clickable {
                                val def = SpectrumPrefs.defaultOverlayFor(activeSystem)
                                if (isLandscape) {
                                    setDraftProfile(
                                        profile.copy(
                                            layoutPreset = OverlayLayoutPreset.CLASSIC_ARCADE.key,
                                            landscapeControls = def.landscapeControls,
                                            landscapeScreen = def.landscapeScreen,
                                        ),
                                        recordUndo = true,
                                    )
                                } else {
                                    setDraftProfile(
                                        profile.copy(
                                            layoutPreset = OverlayLayoutPreset.CLASSIC_ARCADE.key,
                                            portraitControls = def.portraitControls,
                                            portraitScreen = def.portraitScreen,
                                        ),
                                        recordUndo = true,
                                    )
                                }
                            }
                            .padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                    ) {
                        Text(stringResource(R.string.layout_reset_orientation), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .clickable { showResetAllConfirm = true }
                            .padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = colors.red, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(stringResource(R.string.layout_reset_all), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.greenDim)
                            .border(1.dp, colors.green.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .clickable { showAddMagicButtonDialog = true }
                            .padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(stringResource(R.string.layout_add_magic_button), color = colors.green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.surface2)
                            .border(1.dp, if (draftMagicProfile != null) colors.green.copy(alpha = 0.5f) else colors.line, RoundedCornerShape(8.dp))
                            .clickable { showMagicStudio = true }
                            .padding(start = 8.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(stringResource(R.string.layout_magic_profile_btn), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(colors.green)
                            .clickable { saveAllAndExit() }
                            .padding(start = 10.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                    ) {
                        Text(stringResource(R.string.layout_done), color = colors.onAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (selectedMagicWidget != null) {
                Spacer(Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.94f))
                        .border(1.dp, colors.green.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = selectedMagicWidget.label.ifBlank { selectedMagicWidget.iconId },
                        color = colors.green,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${selectedMagicWidget.sizeDp}dp · ${selectedMagicWidget.opacityPercent}%",
                        color = colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(colors.surface2)
                            .clickable { editingMagicWidget = selectedMagicWidget }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = colors.green, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(stringResource(R.string.magic_edit_button), color = colors.text, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(colors.surface2)
                            .clickable {
                                val cur = draftMagicProfile ?: return@clickable
                                draftMagicProfile = cur.copy(widgets = cur.widgets.filterNot { it.id == selectedMagicWidget.id })
                                selectedMagicWidgetId = null
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = colors.red, modifier = Modifier.size(14.dp))
                    }
                }
            } else if (!liveTestMode) {
                val selPos = getTargetPos(selectedTarget)
                val selPct = (selPos.scale.coerceIn(0.70f, 1.40f) * 100f).roundToInt()
                Spacer(Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.94f))
                        .border(1.dp, colors.green.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = selectedTarget.displayTag,
                        color = colors.green,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "$selPct%",
                        color = colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 10.5.sp,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(colors.surface2)
                            .clickable {
                                val nextScale = (selPos.scale - 0.10f).coerceIn(0.70f, 1.40f)
                                setTargetPos(selectedTarget, selPos.copy(scale = nextScale), recordUndo = true)
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = null, tint = colors.text, modifier = Modifier.size(13.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(colors.surface2)
                            .clickable {
                                val nextScale = (selPos.scale + 0.10f).coerceIn(0.70f, 1.40f)
                                setTargetPos(selectedTarget, selPos.copy(scale = nextScale), recordUndo = true)
                            }
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = colors.green, modifier = Modifier.size(13.dp))
                    }
                    val selAlphaPct = (selPos.alpha.coerceIn(0.20f, 1.0f) * 100f).roundToInt()
                    Text(
                        text = "${stringResource(R.string.layout_opacity)} $selAlphaPct%",
                        color = Color(0xFF38BDF8),
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(colors.surface2)
                            .clickable {
                                val nextAlpha = (selPos.alpha - 0.10f).coerceIn(0.20f, 1.0f)
                                setTargetPos(selectedTarget, selPos.copy(alpha = nextAlpha), recordUndo = true)
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = null, tint = colors.text, modifier = Modifier.size(12.dp))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(colors.surface2)
                            .clickable {
                                val nextAlpha = (selPos.alpha + 0.10f).coerceIn(0.20f, 1.0f)
                                setTargetPos(selectedTarget, selPos.copy(alpha = nextAlpha), recordUndo = true)
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(12.dp))
                    }
                    if (selectedTarget == EditorControlTarget.RIGHT_STICK) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(colors.greenDim)
                                .border(1.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                                .clickable { showElementsDialog = true }
                                .padding(horizontal = 7.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(rightStickModeLabelRes(RightStickMode.fromId(profile.rightStickMode))),
                                color = colors.green,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                    if (canHideTarget(selectedTarget)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(colors.surface2)
                                .clickable { hideTarget(selectedTarget) }
                                .padding(horizontal = 7.dp, vertical = 4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = colors.red, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(stringResource(R.string.layout_hide_control), color = colors.red, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (!toolbarAtBottom && liveTestMode) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface.copy(alpha = 0.92f))
                        .border(1.dp, colors.green.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .padding(start = 12.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                ) {
                    val text = if (livePressedLabel != null) {
                        stringResource(R.string.layout_live_test_pressed_fmt, livePressedLabel!!)
                    } else {
                        stringResource(R.string.layout_live_test_hint)
                    }
                    Text(text, color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .stormBottomSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(start = 0.dp, end = 0.dp, top = 0.dp, bottom = StormBackButtonBottomPadding),
        ) {
            UnifiedBackButton(onClick = ::requestExit)
        }

        if (panelExpanded) {
            StormDsDialogScaffold(
                onDismiss = { panelExpanded = false },
                title = stringResource(
                    R.string.layout_geometry_fmt,
                    activeSystem.label,
                    stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                ),
                maxWidth = 520.dp,
                maxHeightFraction = 0.85f,
                showBottomBackButton = true,
            ) {
                StormDialogImmersiveEffect()
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    LiveMiniScreenPreviewCard(
                        containerW = w,
                        containerH = h,
                        system = activeSystem,
                        skinId = skinId,
                        screenCfg = currentScreenCfg,
                    )

                    EditorSwitchCard(
                        label = stringResource(R.string.opt_show_console_skin),
                        checked = coreCfg.showConsoleSkin,
                        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = c) } },
                    )
                    EditorSwitchCard(
                        label = stringResource(R.string.screen_hide_skin_fs),
                        checked = currentScreenCfg.hideSkinInFullscreen,
                        onCheckedChange = { c -> updateScreenCfg { it.copy(hideSkinInFullscreen = c) } },
                    )

                    if (selectedMagicWidget != null) {
                        ScreenSliderRow(
                            label = stringResource(R.string.magic_widget_size_fmt, selectedMagicWidget.label.ifBlank { selectedMagicWidget.iconId }),
                            valueText = "${selectedMagicWidget.sizeDp}dp",
                            value = selectedMagicWidget.sizeDp.toFloat(),
                            range = 36f..110f,
                        ) { nextDp ->
                            val cur = draftMagicProfile ?: return@ScreenSliderRow
                            val clamped = nextDp.roundToInt().coerceIn(36, 110)
                            draftMagicProfile = cur.copy(
                                widgets = cur.widgets.map { wItem ->
                                    if (wItem.id == selectedMagicWidget.id) wItem.copy(sizeDp = clamped) else wItem
                                },
                            )
                        }
                        ScreenSliderRow(
                            label = stringResource(R.string.overlay_opacity),
                            valueText = "${selectedMagicWidget.opacityPercent}%",
                            value = selectedMagicWidget.opacityPercent.toFloat(),
                            range = 20f..100f,
                        ) { nextOp ->
                            val cur = draftMagicProfile ?: return@ScreenSliderRow
                            val clamped = nextOp.roundToInt().coerceIn(20, 100)
                            draftMagicProfile = cur.copy(
                                widgets = cur.widgets.map { wItem ->
                                    if (wItem.id == selectedMagicWidget.id) wItem.copy(opacityPercent = clamped) else wItem
                                },
                            )
                        }
                    } else {
                        val selPos = getTargetPos(selectedTarget)
                        ScreenSliderRow(
                            label = stringResource(R.string.layout_control_scale_fmt, selectedTarget.displayTag),
                            valueText = "${String.format("%.2f", selPos.scale.coerceIn(0.70f, 1.40f))}x",
                            value = selPos.scale.coerceIn(0.70f, 1.40f),
                            range = 0.70f..1.40f,
                        ) { nextScale ->
                            setTargetPos(selectedTarget, selPos.copy(scale = nextScale), recordUndo = false)
                        }
                    }

                    // Screen Presets (2x2 grid)
                    val presets = listOf(
                        2 to R.string.screen_preset_fullscreen,
                        1 to R.string.screen_preset_max,
                        0 to R.string.screen_preset_skin,
                        3 to R.string.screen_preset_integer,
                    )
                    presets.chunked(2).forEach { rowPresets ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowPresets.forEach { (pid, labelRes) ->
                                val sel = !currentScreenCfg.useCustom && currentScreenCfg.screenPreset == pid
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) colors.green else colors.surface2)
                                        .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(10.dp))
                                        .clickable {
                                            updateScreenCfg {
                                                it.copy(
                                                    useCustom = false,
                                                    screenPreset = pid,
                                                    aspectMode = if (pid == 2) 2 else if (pid == 3) 1 else 0,
                                                    widthFraction = if (pid == 2 || pid == 1) 1.0f else it.widthFraction,
                                                    heightFraction = if (pid == 2 || pid == 1) 1.0f else it.heightFraction,
                                                    centerX = 0.50f,
                                                    centerY = if (pid == 2 || pid == 1 || isLandscape) 0.50f else 0.32f,
                                                )
                                            }
                                        }
                                        .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        if (pid == 2) {
                                            Icon(
                                                Icons.Filled.Fullscreen,
                                                contentDescription = null,
                                                tint = if (sel) colors.onAccent else colors.green,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = stringResource(labelRes),
                                            color = if (sel) colors.onAccent else colors.text,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Aspect Mode (2x2 grid)
                    listOf(
                        0 to R.string.vid_aspect_orig,
                        1 to R.string.vid_aspect_int,
                        2 to R.string.vid_aspect_full,
                        3 to R.string.layout_aspect_free,
                    ).chunked(2).forEach { rowModes ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowModes.forEach { (m, labelRes) ->
                                val sel = currentScreenCfg.aspectMode == m
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (sel) colors.green else colors.surface2)
                                        .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(10.dp))
                                        .clickable { updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, aspectMode = m) } }
                                        .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        color = if (sel) colors.onAccent else colors.text,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    // Position Snaps (2x2 grid)
                    listOf(
                        Triple(R.string.screen_snap_top, false) { updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, centerY = 0.24f) } },
                        Triple(R.string.screen_snap_middle, false) { updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, centerY = 0.50f) } },
                        Triple(R.string.screen_snap_bottom, false) { updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, centerY = 0.74f) } },
                        Triple(R.string.layout_center_x, true) { updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, centerX = 0.50f) } },
                    ).chunked(2).forEach { rowSnaps ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowSnaps.forEach { (lblRes, withIcon, onTap) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface2)
                                        .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                                        .clickable(onClick = onTap)
                                        .padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        if (withIcon) {
                                            Icon(
                                                Icons.Filled.CenterFocusStrong,
                                                contentDescription = null,
                                                tint = colors.green,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            text = stringResource(lblRes),
                                            color = colors.text,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Full-width Rotation Card Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(10.dp))
                            .clickable { updateScreenCfg { it.copy(rotationDeg = (it.rotationDeg + 90) % 360) } }
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.AutoMirrored.Filled.RotateRight,
                                    contentDescription = null,
                                    tint = colors.green,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "0° / 90° / 180° / 270°",
                                    color = colors.text,
                                    fontFamily = WatermelonMono,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Text(
                                text = "${currentScreenCfg.rotationDeg}°",
                                color = colors.green,
                                fontFamily = WatermelonMono,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    ScreenSliderRow(
                        label = stringResource(R.string.layout_width),
                        valueText = "${(currentScreenCfg.widthFraction * 100).roundToInt()}%",
                        value = currentScreenCfg.widthFraction,
                        range = 0.20f..1.0f,
                    ) { v ->
                        updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, widthFraction = v) }
                    }
                    ScreenSliderRow(
                        label = stringResource(R.string.layout_height),
                        valueText = "${(currentScreenCfg.heightFraction * 100).roundToInt()}%",
                        value = currentScreenCfg.heightFraction,
                        range = 0.20f..1.0f,
                    ) { v ->
                        updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, heightFraction = v) }
                    }
                    ScreenSliderRow(
                        label = stringResource(R.string.layout_pos_x),
                        valueText = "${(currentScreenCfg.centerX * 100).roundToInt()}%",
                        value = currentScreenCfg.centerX,
                        range = 0.05f..0.95f,
                    ) { v ->
                        updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, centerX = v) }
                    }
                    ScreenSliderRow(
                        label = stringResource(R.string.layout_pos_y),
                        valueText = "${(currentScreenCfg.centerY * 100).roundToInt()}%",
                        value = currentScreenCfg.centerY,
                        range = 0.05f..0.95f,
                    ) { v ->
                        updateScreenCfg { it.copy(useCustom = true, screenPreset = 4, centerY = v) }
                    }

                    // Control Behavior Toggles
                    EditorSwitchCard(
                        label = stringResource(
                            R.string.layout_comp_screen,
                            stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                        ),
                        checked = currentScreenCfg.visible,
                        onCheckedChange = { c -> updateScreenCfg { it.copy(visible = c) } },
                    )
                    EditorSwitchCard(
                        label = stringResource(R.string.overlay_analog_stick),
                        checked = profile.useAnalogStick,
                        onCheckedChange = { c -> setDraftProfile(profile.copy(useAnalogStick = c)) },
                    )
                    EditorSwitchCard(
                        label = stringResource(R.string.layout_comp_right_stick),
                        checked = profile.showRightStick,
                        onCheckedChange = { c -> setDraftProfile(profile.copy(showRightStick = c)) },
                    )
                    EditorSwitchCard(
                        label = stringResource(R.string.overlay_separate_fire),
                        checked = profile.separateFireButtons,
                        onCheckedChange = { c -> setDraftProfile(profile.copy(separateFireButtons = c)) },
                    )
                    if (!profile.separateFireButtons) {
                        ScreenSliderRow(
                            label = stringResource(R.string.overlay_fire_spacing),
                            valueText = "${profile.fireSpacingPercent}%",
                            value = profile.fireSpacingPercent.toFloat(),
                            range = 100f..180f,
                        ) { v ->
                            setDraftProfile(profile.copy(fireSpacingPercent = v.roundToInt().coerceIn(100, 180)))
                        }
                    }

                    // Button Visibility Chips (chunked(3))
                    Text(
                        text = stringResource(R.string.overlay_section_visibility),
                        color = colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    val visibilityItems = listOf(
                        Triple(stringResource(R.string.layout_comp_dpad), profile.showDpad) {
                            setDraftProfile(profile.copy(showDpad = !profile.showDpad))
                        },
                        Triple("R-STICK", profile.showRightStick) {
                            setDraftProfile(profile.copy(showRightStick = !profile.showRightStick))
                        },
                        Triple("F1", profile.showFire1Btn) {
                            setDraftProfile(profile.copy(showFire1Btn = !profile.showFire1Btn))
                        },
                        Triple("F2", profile.showFire2Btn) {
                            setDraftProfile(profile.copy(showFire2Btn = !profile.showFire2Btn))
                        },
                        Triple(stringResource(R.string.qbtn_space), profile.showSpaceBtn) {
                            setDraftProfile(profile.copy(showSpaceBtn = !profile.showSpaceBtn))
                        },
                        Triple(stringResource(R.string.qbtn_enter), profile.showEnterBtn) {
                            setDraftProfile(profile.copy(showEnterBtn = !profile.showEnterBtn))
                        },
                        Triple(stringResource(R.string.overlay_quick_strip), profile.showQuickStrip) {
                            setDraftProfile(profile.copy(showQuickStrip = !profile.showQuickStrip))
                        },
                        Triple(stringResource(R.string.qbtn_menu), profile.showMenuBtn) {
                            setDraftProfile(profile.copy(showMenuBtn = !profile.showMenuBtn))
                        },
                        Triple(stringResource(R.string.act_rewind), profile.showRewindBtn) {
                            setDraftProfile(profile.copy(showRewindBtn = !profile.showRewindBtn))
                        },
                        Triple(stringResource(R.string.act_fast_forward), profile.showFastForwardBtn) {
                            setDraftProfile(profile.copy(showFastForwardBtn = !profile.showFastForwardBtn))
                        },
                        Triple(stringResource(R.string.act_quick_save), profile.showQuickSaveBtn) {
                            setDraftProfile(profile.copy(showQuickSaveBtn = !profile.showQuickSaveBtn))
                        },
                        Triple(stringResource(R.string.act_quick_load), profile.showQuickLoadBtn) {
                            setDraftProfile(profile.copy(showQuickLoadBtn = !profile.showQuickLoadBtn))
                        },
                        Triple(stringResource(R.string.pause_screenshot), profile.showScreenshotBtn) {
                            setDraftProfile(profile.copy(showScreenshotBtn = !profile.showScreenshotBtn))
                        },
                        Triple(stringResource(R.string.qbtn_kbd), profile.showKeyboardBtn) {
                            setDraftProfile(profile.copy(showKeyboardBtn = !profile.showKeyboardBtn))
                        },
                        Triple(stringResource(R.string.qbtn_tape), profile.showTapeBtn) {
                            setDraftProfile(profile.copy(showTapeBtn = !profile.showTapeBtn))
                        },
                        Triple(stringResource(R.string.qbtn_jump), profile.showJumpBtn) {
                            setDraftProfile(profile.copy(showJumpBtn = !profile.showJumpBtn))
                        },
                        Triple(stringResource(R.string.qbtn_turbo), profile.showTurboBtn) {
                            setDraftProfile(profile.copy(showTurboBtn = !profile.showTurboBtn))
                        },
                    )
                    visibilityItems.chunked(3).forEach { rowChips ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            rowChips.forEach { (chipLabel, active, onToggle) ->
                                QuickToggleChip(
                                    label = chipLabel,
                                    active = active,
                                    modifier = Modifier.weight(1f),
                                    onClick = onToggle,
                                )
                            }
                            repeat(3 - rowChips.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        if (showElementsDialog) {
            LayoutElementsDialog(
                system = activeSystem,
                isLandscape = isLandscape,
                profile = profile,
                screenVisible = currentScreenCfg.visible,
                coreCfg = coreCfg,
                onToggleScreenVisible = { vis -> updateScreenCfg { it.copy(visible = vis) } },
                onUpdateProfile = { next -> setDraftProfile(next, recordUndo = true) },
                onOpenScreenGeometry = {
                    showElementsDialog = false
                    panelExpanded = true
                },
                onDismiss = { showElementsDialog = false },
            )
        }

        if (showResetAllConfirm) {
            StormDsDialogScaffold(
                onDismiss = { showResetAllConfirm = false },
                title = stringResource(R.string.layout_reset_all_title),
                icon = Icons.Filled.RestartAlt,
                iconTint = colors.red,
                maxWidth = 380.dp,
                maxHeightFraction = 0.70f,
                showBottomBackButton = true,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.layout_reset_all_msg, activeSystem.label),
                        color = colors.text2,
                        fontSize = 13.sp,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                                .clickable { showResetAllConfirm = false }
                                .padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.cancel),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(colors.red.copy(alpha = 0.18f))
                                .border(1.dp, colors.red.copy(alpha = 0.7f), RoundedCornerShape(11.dp))
                                .clickable {
                                    showResetAllConfirm = false
                                    setDraftProfile(SpectrumPrefs.defaultOverlayFor(activeSystem), recordUndo = true)
                                }
                                .padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.reset),
                                color = colors.red,
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }

        if (showAddMagicButtonDialog) {
            val existingWidgets = draftMagicProfile?.widgets.orEmpty()
            val defaultWidget = remember(existingWidgets.size) {
                val (px, py) = OverlayLayoutGeometry.findFreeWidgetSpot(activeSystem, profile, existingWidgets, isLandscape = false)
                val (lx, ly) = OverlayLayoutGeometry.findFreeWidgetSpot(activeSystem, profile, existingWidgets, isLandscape = true)
                MagicButtonWidget(
                    id = "mw_${UUID.randomUUID().toString().take(8)}",
                    label = "BTN",
                    iconId = "bolt",
                    portraitX = px,
                    portraitY = py,
                    landscapeX = lx,
                    landscapeY = ly,
                )
            }
            MagicButtonBuilderDialog(
                initialWidget = defaultWidget,
                isNew = true,
                onSave = { createdWidget ->
                    val base = draftMagicProfile ?: MagicControlProfile(
                        id = "mp_${UUID.randomUUID().toString().take(8)}",
                        name = "${activeSystem.label} Custom",
                        systemId = activeSystem.sysId,
                    ).also { createdNewProfileForRom = true }
                    draftMagicProfile = base.copy(widgets = base.widgets + createdWidget)
                    selectedMagicWidgetId = createdWidget.id
                    showAddMagicButtonDialog = false
                },
                onDismiss = { showAddMagicButtonDialog = false },
            )
        }

        editingMagicWidget?.let { editTarget ->
            MagicButtonBuilderDialog(
                initialWidget = editTarget,
                isNew = false,
                onSave = { updatedWidget ->
                    val cur = draftMagicProfile
                    if (cur != null) {
                        draftMagicProfile = cur.copy(
                            widgets = cur.widgets.map { if (it.id == updatedWidget.id) updatedWidget else it },
                        )
                    }
                    editingMagicWidget = null
                },
                onDismiss = { editingMagicWidget = null },
            )
        }

        if (showMagicStudio) {
            val detected = remember(activeSystem) {
                SpectrumGameControlDb.resolveForGame("", activeSystem, 0, SpectrumJoystickMode.AUTO)
            }
            MagicControlsStudioDialog(
                system = activeSystem,
                romKey = romUri,
                gameTitle = activeSystem.fullName,
                detectedSchemeName = detected.schemeName,
                onOpenPositionEditor = { pid ->
                    val loaded = MagicProfileRepository.getProfileById(pid)
                    if (loaded != null) {
                        initialMagicProfile = loaded
                        draftMagicProfile = loaded
                        createdNewProfileForRom = false
                        selectedMagicWidgetId = null
                    }
                    showMagicStudio = false
                },
                onProfileChanged = { updated ->
                    if (updated != null) {
                        initialMagicProfile = updated
                        draftMagicProfile = updated
                        createdNewProfileForRom = false
                        selectedMagicWidgetId = null
                    } else if (romUri.isNotBlank()) {
                        initialMagicProfile = null
                        draftMagicProfile = null
                        selectedMagicWidgetId = null
                    }
                },
                onDismiss = {
                    val refreshed = if (romUri.isNotBlank()) {
                        MagicProfileRepository.getBoundProfileForRom(romUri)
                    } else {
                        draftMagicProfile?.id?.let { MagicProfileRepository.getProfileById(it) }
                            ?: MagicProfileRepository.profilesState.value.lastOrNull { it.systemId == activeSystem.sysId }
                    }
                    if (refreshed != null && refreshed.id != draftMagicProfile?.id) {
                        initialMagicProfile = refreshed
                        draftMagicProfile = refreshed
                        createdNewProfileForRom = false
                        selectedMagicWidgetId = null
                    }
                    showMagicStudio = false
                },
            )
        }

        if (showExitConfirm) {
            StormDsDialogScaffold(
                onDismiss = { showExitConfirm = false },
                title = stringResource(R.string.layout_unsaved_title),
                icon = Icons.Filled.Save,
                maxWidth = 380.dp,
                maxHeightFraction = 0.85f,
                showBottomBackButton = true,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.layout_unsaved_msg),
                        color = colors.text2,
                        fontSize = 13.sp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(colors.green)
                                .clickable {
                                    showExitConfirm = false
                                    saveAllAndExit()
                                }
                                .padding(start = 8.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.layout_save_exit),
                                color = colors.onAccent,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(colors.red.copy(alpha = 0.16f))
                                    .border(1.dp, colors.red.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                                    .clickable {
                                        showExitConfirm = false
                                        onDone()
                                    }
                                    .padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.layout_discard_exit),
                                    color = colors.red,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(colors.surface2)
                                    .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                                    .clickable { showExitConfirm = false }
                                    .padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.cancel),
                                    color = colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveMiniScreenPreviewCard(
    containerW: Float,
    containerH: Float,
    system: SpectrumSystem,
    skinId: SpectrumSkinId,
    screenCfg: ScreenRectConfig,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.layout_preview_label),
                color = colors.text2,
                fontFamily = SpaceGrotesk,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 0.dp, end = 8.dp, top = 0.dp, bottom = 0.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${(screenCfg.widthFraction * 100).roundToInt()}%x${(screenCfg.heightFraction * 100).roundToInt()}% | ${screenCfg.rotationDeg}°",
                color = colors.green,
                fontFamily = WatermelonMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF05070E))
                .border(1.dp, colors.line, RoundedCornerShape(8.dp)),
        ) {
            val deviceAspect = (containerW / containerH).coerceIn(0.35f, 2.8f)
            var frameH = (size.height - 12f).coerceAtLeast(24f)
            var frameW = frameH * deviceAspect
            val maxFrameW = (size.width - 12f).coerceAtLeast(24f)
            if (frameW > maxFrameW) {
                frameW = maxFrameW
                frameH = frameW / deviceAspect
            }
            val frameLeft = (size.width - frameW) / 2f
            val frameTop = (size.height - frameH) / 2f

            drawRect(
                color = Color(0xFF0B1120),
                topLeft = Offset(frameLeft, frameTop),
                size = Size(frameW, frameH),
            )
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            drawLine(
                color = colors.line.copy(alpha = 0.6f),
                start = Offset(frameLeft + frameW / 2f, frameTop),
                end = Offset(frameLeft + frameW / 2f, frameTop + frameH),
                strokeWidth = 1f,
                pathEffect = dash,
            )
            drawLine(
                color = colors.line.copy(alpha = 0.6f),
                start = Offset(frameLeft, frameTop + frameH / 2f),
                end = Offset(frameLeft + frameW, frameTop + frameH / 2f),
                strokeWidth = 1f,
                pathEffect = dash,
            )

            val miniRect = computeGameViewportRect(
                containerW = frameW.roundToInt().coerceAtLeast(1),
                containerH = frameH.roundToInt().coerceAtLeast(1),
                system = system,
                skinId = skinId,
                aspectMode = screenCfg.aspectMode,
                nativeW = system.defaultWidth,
                nativeH = system.defaultHeight,
                customScreen = screenCfg,
            )
            val mLeft = frameLeft + miniRect.left
            val mTop = frameTop + miniRect.top
            val mW = miniRect.width.coerceAtLeast(6f)
            val mH = miniRect.height.coerceAtLeast(6f)
            drawRect(
                color = colors.green.copy(alpha = 0.28f),
                topLeft = Offset(mLeft, mTop),
                size = Size(mW, mH),
            )
            drawRect(
                color = colors.green,
                topLeft = Offset(mLeft, mTop),
                size = Size(mW, mH),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f),
            )
            val center = Offset(mLeft + mW / 2f, mTop + mH / 2f)
            val markerSpan = (minOf(mW, mH) * 0.28f).coerceAtLeast(4f)
            rotate(degrees = screenCfg.rotationDeg.toFloat(), pivot = center) {
                drawLine(
                    color = colors.green,
                    start = Offset(center.x - markerSpan, center.y - markerSpan * 0.55f),
                    end = Offset(center.x + markerSpan, center.y - markerSpan * 0.55f),
                    strokeWidth = 2.5f,
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.5f,
                    center = Offset(center.x, center.y - markerSpan * 0.55f),
                )
            }
            drawRect(
                color = colors.line,
                topLeft = Offset(frameLeft, frameTop),
                size = Size(frameW, frameH),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f),
            )
        }
    }
}

@Composable
private fun EditorSwitchCard(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = watermelon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = colors.text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .weight(1f)
                .padding(start = 0.dp, end = 10.dp, top = 0.dp, bottom = 0.dp),
        )
        StormDsSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun QuickToggleChip(label: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = watermelon
    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) colors.green else colors.surface2)
            .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) colors.onAccent else colors.text,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ScreenSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                color = colors.text2,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 0.dp, end = 8.dp, top = 0.dp, bottom = 0.dp),
            )
            Text(
                text = valueText,
                color = colors.green,
                fontFamily = WatermelonMono,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(4.dp))
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = colors.green,
                activeTrackColor = colors.green,
                inactiveTrackColor = colors.line,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun DraggableNode(
    label: String,
    pos: CustomControlPos,
    containerW: Float,
    containerH: Float,
    baseSizeDp: Int,
    accent: Color,
    selected: Boolean,
    snapToGrid: Boolean,
    liveTestMode: Boolean,
    isLivePressed: Boolean,
    onLivePressChange: (Boolean) -> Unit,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onMove: (CustomControlPos) -> Unit,
) {
    val density = LocalDensity.current
    val scaledSizeDp = (baseSizeDp * pos.scale.coerceIn(0.70f, 1.40f)).roundToInt()
    val sizePx = with(density) { scaledSizeDp.dp.toPx() }
    val xPx = pos.xFraction * containerW
    val yPx = pos.yFraction * containerH
    val latestPos by rememberUpdatedState(pos)
    val latestW by rememberUpdatedState(containerW)
    val latestH by rememberUpdatedState(containerH)
    val latestSnap by rememberUpdatedState(snapToGrid)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnMove by rememberUpdatedState(onMove)
    val latestOnLivePress by rememberUpdatedState(onLivePressChange)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - sizePx / 2f).roundToInt(), (yPx - sizePx / 2f).roundToInt()) }
            .size(scaledSizeDp.dp)
            .clip(CircleShape)
            .background(
                when {
                    isLivePressed -> accent.copy(alpha = 0.65f)
                    selected -> accent.copy(alpha = 0.42f)
                    else -> accent.copy(alpha = 0.25f)
                },
            )
            .border(
                width = if (isLivePressed || selected) 3.dp else 2.dp,
                color = if (isLivePressed || selected) Color.White else accent,
                shape = CircleShape,
            )
            .pointerInput(label, liveTestMode) {
                if (liveTestMode) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        latestOnSelect()
                        latestOnLivePress(true)
                        waitForUpOrCancellation()
                        latestOnLivePress(false)
                    }
                } else {
                    detectDragGestures(
                        onDragStart = { latestOnDragStart() },
                    ) { change, dragAmount ->
                        change.consume()
                        val cw = latestW
                        val ch = latestH
                        val cur = latestPos
                        val nx = snapFraction((cur.xFraction * cw + dragAmount.x) / cw, latestSnap, 0.03f, 0.97f)
                        val ny = snapFraction((cur.yFraction * ch + dragAmount.y) / ch, latestSnap, 0.05f, 0.95f)
                        latestOnMove(cur.copy(xFraction = nx, yFraction = ny))
                    }
                }
            }
            .clickable(enabled = !liveTestMode) { latestOnSelect() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun DraggableIconNode(
    icon: ImageVector,
    label: String,
    pos: CustomControlPos,
    containerW: Float,
    containerH: Float,
    accent: Color,
    selected: Boolean,
    snapToGrid: Boolean,
    liveTestMode: Boolean,
    isLivePressed: Boolean,
    onLivePressChange: (Boolean) -> Unit,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onMove: (CustomControlPos) -> Unit,
) {
    val density = LocalDensity.current
    val sizeDp = (44 * pos.scale.coerceIn(0.70f, 1.40f)).roundToInt()
    val sizePx = with(density) { sizeDp.dp.toPx() }
    val xPx = pos.xFraction * containerW
    val yPx = pos.yFraction * containerH
    val latestPos by rememberUpdatedState(pos)
    val latestW by rememberUpdatedState(containerW)
    val latestH by rememberUpdatedState(containerH)
    val latestSnap by rememberUpdatedState(snapToGrid)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnMove by rememberUpdatedState(onMove)
    val latestOnLivePress by rememberUpdatedState(onLivePressChange)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - sizePx / 2f).roundToInt(), (yPx - sizePx / 2f).roundToInt()) }
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                when {
                    isLivePressed -> accent.copy(alpha = 0.45f)
                    selected -> accent.copy(alpha = 0.30f)
                    else -> Color(0xCC0D1220)
                },
            )
            .border(
                width = if (isLivePressed || selected) 2.5.dp else 1.8.dp,
                color = if (isLivePressed || selected) Color.White else accent,
                shape = CircleShape,
            )
            .pointerInput(label, liveTestMode) {
                if (liveTestMode) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        latestOnSelect()
                        latestOnLivePress(true)
                        waitForUpOrCancellation()
                        latestOnLivePress(false)
                    }
                } else {
                    detectDragGestures(
                        onDragStart = { latestOnDragStart() },
                    ) { change, dragAmount ->
                        change.consume()
                        val cw = latestW
                        val ch = latestH
                        val cur = latestPos
                        val nx = snapFraction((cur.xFraction * cw + dragAmount.x) / cw, latestSnap, 0.03f, 0.97f)
                        val ny = snapFraction((cur.yFraction * ch + dragAmount.y) / ch, latestSnap, 0.05f, 0.95f)
                        latestOnMove(cur.copy(xFraction = nx, yFraction = ny))
                    }
                }
            }
            .clickable(enabled = !liveTestMode) { latestOnSelect() },
        contentAlignment = Alignment.Center,
    ) {
        val iconSizeDp = (20 * pos.scale.coerceIn(0.70f, 1.40f)).roundToInt().dp
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(iconSizeDp))
    }
}

private fun rightStickModeLabelRes(mode: RightStickMode): Int = when (mode) {
    RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston
    RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1
    RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2
    RightStickMode.CURSOR -> R.string.rstick_mode_cursor
    RightStickMode.MOUSE -> R.string.rstick_mode_mouse
    RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom
}

private fun rightStickModeDescRes(mode: RightStickMode): Int = when (mode) {
    RightStickMode.KEMPSTON -> R.string.rstick_mode_kempston_desc
    RightStickMode.SINCLAIR_1 -> R.string.rstick_mode_sinclair1_desc
    RightStickMode.SINCLAIR_2 -> R.string.rstick_mode_sinclair2_desc
    RightStickMode.CURSOR -> R.string.rstick_mode_cursor_desc
    RightStickMode.MOUSE -> R.string.rstick_mode_mouse_desc
    RightStickMode.CUSTOM_KEYS -> R.string.rstick_mode_custom_desc
}

@Composable
private fun DraggableRightStickNode(
    mode: RightStickMode,
    pos: CustomControlPos,
    containerW: Float,
    containerH: Float,
    accent: Color,
    selected: Boolean,
    snapToGrid: Boolean,
    liveTestMode: Boolean,
    isLivePressed: Boolean,
    onLivePressChange: (Boolean) -> Unit,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onMove: (CustomControlPos) -> Unit,
) {
    val density = LocalDensity.current
    val scaledSizeDp = (92 * pos.scale.coerceIn(0.70f, 1.40f)).roundToInt()
    val sizePx = with(density) { scaledSizeDp.dp.toPx() }
    val xPx = pos.xFraction * containerW
    val yPx = pos.yFraction * containerH
    val latestPos by rememberUpdatedState(pos)
    val latestW by rememberUpdatedState(containerW)
    val latestH by rememberUpdatedState(containerH)
    val latestSnap by rememberUpdatedState(snapToGrid)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnMove by rememberUpdatedState(onMove)
    val latestOnLivePress by rememberUpdatedState(onLivePressChange)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - sizePx / 2f).roundToInt(), (yPx - sizePx / 2f).roundToInt()) }
            .size(scaledSizeDp.dp)
            .clip(CircleShape)
            .background(
                when {
                    isLivePressed -> accent.copy(alpha = 0.55f)
                    selected -> accent.copy(alpha = 0.36f)
                    else -> accent.copy(alpha = 0.22f)
                },
            )
            .border(
                width = if (isLivePressed || selected) 3.dp else 2.dp,
                color = if (isLivePressed || selected) Color.White else accent,
                shape = CircleShape,
            )
            .pointerInput("R-STICK", liveTestMode) {
                if (liveTestMode) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        latestOnSelect()
                        latestOnLivePress(true)
                        waitForUpOrCancellation()
                        latestOnLivePress(false)
                    }
                } else {
                    detectDragGestures(
                        onDragStart = { latestOnDragStart() },
                    ) { change, dragAmount ->
                        change.consume()
                        val cw = latestW
                        val ch = latestH
                        val cur = latestPos
                        val nx = snapFraction((cur.xFraction * cw + dragAmount.x) / cw, latestSnap, 0.03f, 0.97f)
                        val ny = snapFraction((cur.yFraction * ch + dragAmount.y) / ch, latestSnap, 0.05f, 0.95f)
                        latestOnMove(cur.copy(xFraction = nx, yFraction = ny))
                    }
                }
            }
            .clickable(enabled = !liveTestMode) { latestOnSelect() },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size((scaledSizeDp * 0.54f).roundToInt().dp)
                .clip(CircleShape)
                .background(Color(0xBB0A1120))
                .border(1.5.dp, accent.copy(alpha = 0.9f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "R",
                    color = Color.White,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
                Text(
                    text = mode.name.take(4),
                    color = accent,
                    fontFamily = WatermelonMono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 7.5.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun LayoutElementsDialog(
    system: SpectrumSystem,
    isLandscape: Boolean,
    profile: SystemOverlayProfile,
    screenVisible: Boolean,
    coreCfg: com.stormspectrum.emulator.model.SpectrumCoreConfig,
    onToggleScreenVisible: (Boolean) -> Unit,
    onUpdateProfile: (SystemOverlayProfile) -> Unit,
    onOpenScreenGeometry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    var bindingDir by remember { mutableStateOf<String?>(null) }
    val activeRightMode = RightStickMode.fromId(profile.rightStickMode)

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.layout_elements_title),
        subtitle = stringResource(R.string.layout_elements_subtitle),
        icon = Icons.Filled.Extension,
        iconTint = colors.green,
        maxWidth = 520.dp,
        maxHeightFraction = 0.85f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ElementsGroupHeader(stringResource(R.string.layout_group_screens))
            EditorSwitchCard(
                label = stringResource(
                    R.string.layout_comp_screen,
                    stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                ),
                checked = screenVisible,
                onCheckedChange = onToggleScreenVisible,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.greenDim)
                    .border(1.dp, colors.green.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenScreenGeometry)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(
                        R.string.layout_geometry_fmt,
                        system.label,
                        stringResource(if (isLandscape) R.string.layout_landscape else R.string.layout_portrait),
                    ),
                    color = colors.green,
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            ElementsGroupHeader(stringResource(R.string.layout_group_sticks))
            EditorSwitchCard(
                label = stringResource(R.string.layout_comp_dpad),
                checked = profile.showDpad,
                onCheckedChange = { c -> onUpdateProfile(profile.copy(showDpad = c)) },
            )
            if (profile.showDpad) {
                EditorSwitchCard(
                    label = stringResource(R.string.overlay_analog_stick),
                    checked = profile.useAnalogStick,
                    onCheckedChange = { c -> onUpdateProfile(profile.copy(useAnalogStick = c)) },
                )
            }
            EditorSwitchCard(
                label = stringResource(R.string.layout_comp_right_stick),
                checked = profile.showRightStick,
                onCheckedChange = { c -> onUpdateProfile(profile.copy(showRightStick = c)) },
            )
            if (profile.showRightStick) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.right_stick_mode_title),
                        color = colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    RightStickMode.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { mode ->
                                QuickToggleChip(
                                    label = stringResource(rightStickModeLabelRes(mode)),
                                    active = activeRightMode == mode,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onUpdateProfile(profile.copy(rightStickMode = mode.id)) },
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Text(
                        text = stringResource(rightStickModeDescRes(activeRightMode)),
                        color = colors.text2,
                        fontFamily = Manrope,
                        fontSize = 11.sp,
                    )
                    if (activeRightMode == RightStickMode.CUSTOM_KEYS) {
                        val dirs = listOf(
                            Triple("UP", R.string.act_up, profile.rightStickUpVkey),
                            Triple("DOWN", R.string.act_down, profile.rightStickDownVkey),
                            Triple("LEFT", R.string.act_left, profile.rightStickLeftVkey),
                            Triple("RIGHT", R.string.act_right, profile.rightStickRightVkey),
                        )
                        dirs.chunked(2).forEach { rowDirs ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                rowDirs.forEach { (dirKey, labelRes, vk) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(colors.surface)
                                            .border(1.dp, colors.line, RoundedCornerShape(9.dp))
                                            .clickable { bindingDir = dirKey }
                                            .padding(horizontal = 8.dp, vertical = 7.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(stringResource(labelRes), color = colors.text2, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            Text(vkeyLabel(vk), color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ElementsGroupHeader(stringResource(R.string.layout_group_gameplay))
            EditorSwitchCard(stringResource(R.string.layout_comp_fire1), profile.showFire1Btn) { c ->
                onUpdateProfile(profile.copy(showFire1Btn = c))
            }
            EditorSwitchCard(stringResource(R.string.layout_comp_fire2), profile.showFire2Btn) { c ->
                onUpdateProfile(profile.copy(showFire2Btn = c))
            }
            EditorSwitchCard(stringResource(R.string.overlay_separate_fire), profile.separateFireButtons) { c ->
                onUpdateProfile(profile.copy(separateFireButtons = c))
            }
            EditorSwitchCard(stringResource(R.string.layout_comp_space), profile.showSpaceBtn) { c ->
                onUpdateProfile(profile.copy(showSpaceBtn = c))
            }
            EditorSwitchCard(stringResource(R.string.layout_comp_enter), profile.showEnterBtn) { c ->
                onUpdateProfile(profile.copy(showEnterBtn = c))
            }
            EditorSwitchCard(stringResource(R.string.overlay_show_jump_btn), profile.showJumpBtn) { c ->
                onUpdateProfile(profile.copy(showJumpBtn = c))
            }
            EditorSwitchCard(stringResource(R.string.overlay_show_turbo_btn), profile.showTurboBtn) { c ->
                onUpdateProfile(profile.copy(showTurboBtn = c))
            }
            EditorSwitchCard(stringResource(R.string.layout_comp_kbd), profile.showKeyboardBtn) { c ->
                onUpdateProfile(profile.copy(showKeyboardBtn = c))
            }
            if (system.hasTapeDeck) {
                EditorSwitchCard(stringResource(R.string.layout_comp_tape), profile.showTapeBtn) { c ->
                    onUpdateProfile(profile.copy(showTapeBtn = c))
                }
            }

            ElementsGroupHeader(stringResource(R.string.layout_group_hotkeys))
            EditorSwitchCard(stringResource(R.string.overlay_quick_strip), profile.showQuickStrip) { c ->
                onUpdateProfile(profile.copy(showQuickStrip = c))
            }
            EditorSwitchCard(stringResource(R.string.qbtn_menu), profile.showMenuBtn) { c ->
                onUpdateProfile(profile.copy(showMenuBtn = c))
            }
            EditorSwitchCard(stringResource(R.string.act_rewind), profile.showRewindBtn) { c ->
                onUpdateProfile(profile.copy(showRewindBtn = c))
            }
            EditorSwitchCard(stringResource(R.string.act_fast_forward), profile.showFastForwardBtn) { c ->
                onUpdateProfile(profile.copy(showFastForwardBtn = c))
            }
            EditorSwitchCard(stringResource(R.string.act_quick_save), profile.showQuickSaveBtn) { c ->
                onUpdateProfile(profile.copy(showQuickSaveBtn = c))
            }
            EditorSwitchCard(stringResource(R.string.act_quick_load), profile.showQuickLoadBtn) { c ->
                onUpdateProfile(profile.copy(showQuickLoadBtn = c))
            }
            EditorSwitchCard(stringResource(R.string.pause_screenshot), profile.showScreenshotBtn) { c ->
                onUpdateProfile(profile.copy(showScreenshotBtn = c))
            }

            ElementsGroupHeader(stringResource(R.string.layout_group_gamepad))
            EditorSwitchCard(stringResource(R.string.ctrl_show_touch), coreCfg.showTouchControls) { c ->
                SpectrumPrefs.updateCoreConfig { it.copy(showTouchControls = c) }
            }
            EditorSwitchCard(stringResource(R.string.ctrl_hide_touch_gamepad), coreCfg.hideTouchOnGamepad) { c ->
                SpectrumPrefs.updateCoreConfig { it.copy(hideTouchOnGamepad = c) }
            }
            if (coreCfg.hideTouchOnGamepad) {
                EditorSwitchCard(stringResource(R.string.ctrl_keep_hotkeys_gamepad), coreCfg.keepHotkeysOnGamepad) { c ->
                    SpectrumPrefs.updateCoreConfig { it.copy(keepHotkeysOnGamepad = c) }
                }
            }
        }
    }

    bindingDir?.let { dirKey ->
        val dirLabel = when (dirKey) {
            "UP" -> stringResource(R.string.act_up)
            "DOWN" -> stringResource(R.string.act_down)
            "LEFT" -> stringResource(R.string.act_left)
            else -> stringResource(R.string.act_right)
        }
        val currentVk = when (dirKey) {
            "UP" -> profile.rightStickUpVkey
            "DOWN" -> profile.rightStickDownVkey
            "LEFT" -> profile.rightStickLeftVkey
            else -> profile.rightStickRightVkey
        }
        RightStickKeyPickerDialog(
            directionLabel = dirLabel,
            selectedVkey = currentVk,
            onSelect = { vk ->
                val updated = when (dirKey) {
                    "UP" -> profile.copy(rightStickUpVkey = vk)
                    "DOWN" -> profile.copy(rightStickDownVkey = vk)
                    "LEFT" -> profile.copy(rightStickLeftVkey = vk)
                    else -> profile.copy(rightStickRightVkey = vk)
                }
                onUpdateProfile(updated)
                bindingDir = null
            },
            onDismiss = { bindingDir = null },
        )
    }
}

@Composable
private fun ElementsGroupHeader(title: String) {
    Text(
        text = title.uppercase(),
        color = watermelon.green,
        fontFamily = WatermelonMono,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun RightStickKeyPickerDialog(
    directionLabel: String,
    selectedVkey: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.rstick_bind_dir_title, directionLabel),
        icon = Icons.Filled.Edit,
        iconTint = colors.green,
        maxWidth = 480.dp,
        maxHeightFraction = 0.85f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VKEY_CATALOG.chunked(4).forEach { rowKeys ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    rowKeys.forEach { entry ->
                        val sel = entry.code == selectedVkey
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (sel) colors.green else colors.surface2)
                                .border(1.dp, if (sel) colors.green else colors.line, RoundedCornerShape(9.dp))
                                .clickable { onSelect(entry.code) }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = entry.shortLabel,
                                color = if (sel) colors.onAccent else colors.text,
                                fontFamily = WatermelonMono,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    repeat(4 - rowKeys.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}


@Composable
private fun DraggableMagicWidgetNode(
    widget: MagicButtonWidget,
    isLandscape: Boolean,
    containerW: Float,
    containerH: Float,
    selected: Boolean,
    snapToGrid: Boolean,
    liveTestMode: Boolean,
    isLivePressed: Boolean,
    onLivePressChange: (Boolean) -> Unit,
    onSelect: () -> Unit,
    onMove: (Float, Float) -> Unit,
) {
    val density = LocalDensity.current
    val sizeDp = widget.sizeDp.coerceIn(36, 110)
    val wDp = if (widget.shape == MagicWidgetShape.PILL) (sizeDp * 1.65f).roundToInt().dp else sizeDp.dp
    val hDp = if (widget.shape == MagicWidgetShape.PILL) (sizeDp * 0.78f).roundToInt().dp else sizeDp.dp
    val wPx = with(density) { wDp.toPx() }
    val hPx = with(density) { hDp.toPx() }
    val xf = if (isLandscape) widget.landscapeX else widget.portraitX
    val yf = if (isLandscape) widget.landscapeY else widget.portraitY
    val xPx = xf * containerW
    val yPx = yf * containerH

    val latestXf by rememberUpdatedState(xf)
    val latestYf by rememberUpdatedState(yf)
    val latestW by rememberUpdatedState(containerW)
    val latestH by rememberUpdatedState(containerH)
    val latestSnap by rememberUpdatedState(snapToGrid)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnMove by rememberUpdatedState(onMove)
    val latestOnLivePress by rememberUpdatedState(onLivePressChange)

    val shape = widget.shape.toComposeShape()
    val baseColor = Color(widget.colorHex)
    val fgColor = if (baseColor.luminance() > 0.58f) Color(0xFF0A0F18) else Color.White
    val widgetAlpha = (widget.opacityPercent.coerceIn(20, 100) / 100f)

    Box(
        modifier = Modifier
            .offset { IntOffset((xPx - wPx / 2f).roundToInt(), (yPx - hPx / 2f).roundToInt()) }
            .size(width = wDp, height = hDp)
            .alpha(widgetAlpha)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        baseColor.copy(alpha = if (isLivePressed) 0.90f else 0.65f),
                        baseColor.copy(alpha = if (isLivePressed) 0.72f else 0.42f),
                    ),
                ),
            )
            .border(
                width = if (isLivePressed || selected) 3.dp else 1.8.dp,
                color = if (isLivePressed || selected) Color.White else baseColor,
                shape = shape,
            )
            .pointerInput(widget.id, isLandscape, liveTestMode) {
                if (liveTestMode) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        latestOnSelect()
                        latestOnLivePress(true)
                        waitForUpOrCancellation()
                        latestOnLivePress(false)
                    }
                } else {
                    detectDragGestures(
                        onDragStart = { latestOnSelect() },
                    ) { change, dragAmount ->
                        change.consume()
                        val cw = latestW
                        val ch = latestH
                        val nx = snapFraction((latestXf * cw + dragAmount.x) / cw, latestSnap, 0.05f, 0.95f)
                        val ny = snapFraction((latestYf * ch + dragAmount.y) / ch, latestSnap, 0.06f, 0.94f)
                        latestOnMove(nx, ny)
                    }
                }
            }
            .clickable(enabled = !liveTestMode) { latestOnSelect() },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (widget.showIcon) {
                MagicButtonIcon(
                    iconId = widget.iconId,
                    tint = fgColor,
                    size = (sizeDp * 0.34f).coerceIn(14f, 30f).dp,
                )
            }
            if (widget.showLabel && widget.label.isNotBlank()) {
                Text(
                    text = widget.label,
                    color = fgColor,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun findFreeMagicSlot(
    existing: List<MagicButtonWidget>,
    isLandscape: Boolean,
    system: SpectrumSystem = SpectrumSystem.ZX_SPECTRUM,
    profile: SystemOverlayProfile = SpectrumPrefs.defaultOverlayFor(system),
): Pair<Float, Float> =
    OverlayLayoutGeometry.findFreeWidgetSpot(system, profile, existing, isLandscape)
