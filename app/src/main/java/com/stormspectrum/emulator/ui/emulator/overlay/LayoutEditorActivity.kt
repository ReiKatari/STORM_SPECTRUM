package com.stormspectrum.emulator.ui.emulator.overlay

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.SpectrumGameControlDb
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicControlProfile
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormBackButtonBottomPadding
import com.stormspectrum.emulator.ui.common.UnifiedBackButton
import com.stormspectrum.emulator.ui.common.stormBottomSystemBarPadding
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.emulator.skin.ConsoleSkinOverlayView
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.ui.emulator.skin.computeGameViewportRect
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.StormWatermelonTheme
import java.util.UUID
import kotlin.math.roundToInt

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

@Composable
private fun LayoutEditorScreen(
    initialSystem: SpectrumSystem,
    romUri: String,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { MagicProfileRepository.init(context) }

    val allMagicProfiles by MagicProfileRepository.profilesState
    val allMagicBindings by MagicProfileRepository.romBindingsState
    val coreCfg by SpectrumPrefs.coreConfigState
    val state = remember {
        val initialSnapshots = SpectrumSystem.entries.associateWith { SpectrumPrefs.getOverlayProfile(it) }
        val initialMagic = if (romUri.isNotBlank()) {
            allMagicBindings[romUri]?.let { id -> allMagicProfiles.firstOrNull { it.id == id } }
        } else {
            allMagicProfiles.lastOrNull { it.systemId == initialSystem.sysId } ?: allMagicProfiles.lastOrNull()
        }
        LayoutEditorState(initialSystem, romUri, initialSnapshots, initialMagic, onDone)
    }

    BackHandler(onBack = state::requestExit)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05070E)),
    ) {
        val w = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val h = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val isLandscape = w > h
        val profile = state.profile
        val currentScreenCfg = if (isLandscape) profile.landscapeScreen else profile.portraitScreen
        val currentControls = if (isLandscape) profile.landscapeControls else profile.portraitControls

        val rawSkinId = SpectrumSkinId.fromKey(SpectrumPrefs.getSkinKey(state.activeSystem), state.activeSystem)
        val skinId = if (coreCfg.showConsoleSkin) rawSkinId else SpectrumSkinId.NONE
        val viewportRect = computeGameViewportRect(
            containerW = w.roundToInt(),
            containerH = h.roundToInt(),
            system = state.activeSystem,
            skinId = skinId,
            aspectMode = currentScreenCfg.aspectMode,
            nativeW = state.activeSystem.defaultWidth,
            nativeH = state.activeSystem.defaultHeight,
            customScreen = currentScreenCfg,
        )

        if (currentScreenCfg.visible && skinId != SpectrumSkinId.NONE && !(currentScreenCfg.screenPreset == 2 && currentScreenCfg.hideSkinInFullscreen)) {
            ConsoleSkinOverlayView(
                skinId = skinId,
                screenRect = viewportRect,
                dimmingPercent = SpectrumPrefs.getSkinDimming(state.activeSystem),
                modifier = Modifier.fillMaxSize(),
            )
        }

        LayoutEditorRulersAndGridCanvas(
            showRulers = state.showRulers,
            gridMode = state.gridMode,
            gameRect = viewportRect,
            safeRect = Rect(0f, 0f, w, h),
            activeGuides = state.activeGuides,
            modifier = Modifier.fillMaxSize(),
        )

        LayoutEditorScreenFrame(
            activeSystem = state.activeSystem,
            isLandscape = isLandscape,
            containerW = w,
            containerH = h,
            viewportRect = viewportRect,
            currentScreenCfg = currentScreenCfg,
            gridMode = state.gridMode,
            liveTestMode = state.liveTestMode,
            onPushUndo = state::pushUndoSnapshot,
            onUpdateScreenCfg = { rec, tr -> state.updateScreenCfg(isLandscape, rec, tr) },
            onOpenElements = { state.showElementsDialog = true },
        )

        LayoutEditorCanvasControls(
            activeSystem = state.activeSystem,
            isLandscape = isLandscape,
            profile = profile,
            currentControls = currentControls,
            viewportRect = viewportRect,
            containerW = w,
            containerH = h,
            gridMode = state.gridMode,
            liveTestMode = state.liveTestMode,
            livePressedLabel = state.livePressedLabel,
            selectedTarget = state.selectedTarget,
            selectedMagicWidgetId = state.selectedMagicWidgetId,
            magicWidgets = state.draftMagicProfile?.widgets.orEmpty(),
            hideDefaultGamepad = state.draftMagicProfile?.hideDefaultGamepad == true,
            onLivePressedChange = { lbl, pressed ->
                state.livePressedLabel = if (pressed) lbl else if (state.livePressedLabel == lbl) null else state.livePressedLabel
            },
            onSelectTarget = { t ->
                state.selectedMagicWidgetId = null
                state.selectedTarget = t
            },
            onDragStartTarget = { t ->
                state.selectedMagicWidgetId = null
                state.selectedTarget = t
                state.pushUndoSnapshot()
            },
            onMoveTarget = { t, next -> state.moveTargetPos(isLandscape, t, next) },
            onSelectMagicWidget = { id -> state.selectedMagicWidgetId = id },
            onMoveMagicWidget = { id, nx, ny ->
                val curProf = state.draftMagicProfile ?: return@LayoutEditorCanvasControls
                val updatedWidgets = curProf.widgets.map { item ->
                    if (item.id == id) {
                        if (isLandscape) item.copy(landscapeX = nx, landscapeY = ny) else item.copy(portraitX = nx, portraitY = ny)
                    } else {
                        item
                    }
                }
                state.draftMagicProfile = curProf.copy(widgets = updatedWidgets)
            },
            onGuidesChange = { state.activeGuides = it },
        )

        val selectedPos = LayoutEditorSnapEngine.getPosition(currentControls, state.selectedTarget)
        LayoutEditorToolbar(
            activeSystem = state.activeSystem,
            panelExpanded = state.panelExpanded,
            showElementsDialog = state.showElementsDialog,
            toolbarAtBottom = state.toolbarAtBottom,
            canUndo = state.undoStack.isNotEmpty(),
            gridMode = state.gridMode,
            showRulers = state.showRulers,
            mirrorSymmetry = state.mirrorSymmetry,
            liveTestMode = state.liveTestMode,
            livePressedLabel = state.livePressedLabel,
            hasMagicProfile = state.draftMagicProfile != null,
            selectedMagicWidget = state.selectedMagicWidget,
            selectedTarget = state.selectedTarget,
            selectedTargetPos = selectedPos,
            rightStickMode = RightStickMode.fromId(profile.rightStickMode),
            canHideSelectedTarget = state.canHideTarget(state.selectedTarget),
            onSelectSystem = { state.activeSystem = it },
            onTogglePanel = { state.panelExpanded = !state.panelExpanded },
            onOpenElements = { state.showElementsDialog = true },
            onToggleToolbarPosition = { state.toolbarAtBottom = !state.toolbarAtBottom },
            onUndo = state::undo,
            onCycleGridMode = { state.gridMode = state.gridMode.next() },
            onToggleRulers = { state.showRulers = !state.showRulers },
            onToggleMirror = { state.mirrorSymmetry = !state.mirrorSymmetry },
            onToggleLiveTest = {
                state.liveTestMode = !state.liveTestMode
                state.livePressedLabel = null
            },
            onResetOrientation = { state.resetOrientation(isLandscape) },
            onRequestResetAll = { state.showResetAllConfirm = true },
            onOpenAddMagicButton = { state.showAddMagicButtonDialog = true },
            onOpenMagicStudio = { state.showMagicStudio = true },
            onSaveAndExit = { state.saveAllAndExit(context) },
            onEditMagicWidget = { state.editingMagicWidget = it },
            onDeleteMagicWidget = { wid ->
                val cur = state.draftMagicProfile ?: return@LayoutEditorToolbar
                state.draftMagicProfile = cur.copy(widgets = cur.widgets.filterNot { it.id == wid })
                state.selectedMagicWidgetId = null
            },
            onStepTargetScale = { delta ->
                val nextScale = (selectedPos.scale + delta).coerceIn(0.70f, 1.40f)
                state.setTargetPos(isLandscape, state.selectedTarget, selectedPos.copy(scale = nextScale), recordUndo = true)
            },
            onStepTargetAlpha = { delta ->
                val nextAlpha = (selectedPos.alpha + delta).coerceIn(0.20f, 1.0f)
                state.setTargetPos(isLandscape, state.selectedTarget, selectedPos.copy(alpha = nextAlpha), recordUndo = true)
            },
            onHideTarget = { state.hideTarget(state.selectedTarget) },
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .stormBottomSystemBarPadding()
                .stormHorizontalSafePadding()
                .padding(bottom = StormBackButtonBottomPadding),
        ) {
            UnifiedBackButton(onClick = state::requestExit)
        }

        if (state.panelExpanded) {
            LayoutScreenGeometryDialog(
                activeSystem = state.activeSystem,
                isLandscape = isLandscape,
                containerW = w,
                containerH = h,
                skinId = skinId,
                coreCfg = coreCfg,
                profile = profile,
                currentScreenCfg = currentScreenCfg,
                selectedTarget = state.selectedTarget,
                selectedMagicWidget = state.selectedMagicWidget,
                onUpdateScreenCfg = { rec, tr -> state.updateScreenCfg(isLandscape, rec, tr) },
                onSetDraftProfile = { next -> state.setDraftProfile(next) },
                onSetTargetScale = { target, nextScale ->
                    val pos = LayoutEditorSnapEngine.getPosition(currentControls, target)
                    state.setTargetPos(isLandscape, target, pos.copy(scale = nextScale), recordUndo = false)
                },
                onUpdateMagicWidget = { updated ->
                    val cur = state.draftMagicProfile ?: return@LayoutScreenGeometryDialog
                    state.draftMagicProfile = cur.copy(widgets = cur.widgets.map { if (it.id == updated.id) updated else it })
                },
                onDismiss = { state.panelExpanded = false },
            )
        }

        if (state.showElementsDialog) {
            LayoutElementsDialog(
                system = state.activeSystem,
                isLandscape = isLandscape,
                profile = profile,
                screenVisible = currentScreenCfg.visible,
                coreCfg = coreCfg,
                onToggleScreenVisible = { vis -> state.updateScreenCfg(isLandscape) { it.copy(visible = vis) } },
                onUpdateProfile = { next -> state.setDraftProfile(next, recordUndo = true) },
                onOpenScreenGeometry = {
                    state.showElementsDialog = false
                    state.panelExpanded = true
                },
                onDismiss = { state.showElementsDialog = false },
            )
        }

        if (state.showResetAllConfirm) {
            LayoutResetAllDialog(
                systemLabel = state.activeSystem.label,
                onConfirmReset = {
                    state.showResetAllConfirm = false
                    state.setDraftProfile(SpectrumPrefs.defaultOverlayFor(state.activeSystem), recordUndo = true)
                },
                onDismiss = { state.showResetAllConfirm = false },
            )
        }

        if (state.showAddMagicButtonDialog) {
            val existingWidgets = state.draftMagicProfile?.widgets.orEmpty()
            val defaultWidget = remember(existingWidgets.size) {
                val (px, py) = findFreeMagicSlot(existingWidgets, isLandscape = false, system = state.activeSystem, profile = profile)
                val (lx, ly) = findFreeMagicSlot(existingWidgets, isLandscape = true, system = state.activeSystem, profile = profile)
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
                    val base = state.draftMagicProfile ?: MagicControlProfile(
                        id = "mp_${UUID.randomUUID().toString().take(8)}",
                        name = "${state.activeSystem.label} Custom",
                        systemId = state.activeSystem.sysId,
                    ).also { state.createdNewProfileForRom = true }
                    state.draftMagicProfile = base.copy(widgets = base.widgets + createdWidget)
                    state.selectedMagicWidgetId = createdWidget.id
                    state.showAddMagicButtonDialog = false
                },
                onDismiss = { state.showAddMagicButtonDialog = false },
            )
        }

        state.editingMagicWidget?.let { editTarget ->
            MagicButtonBuilderDialog(
                initialWidget = editTarget,
                isNew = false,
                onSave = { updatedWidget ->
                    val cur = state.draftMagicProfile
                    if (cur != null) {
                        state.draftMagicProfile = cur.copy(
                            widgets = cur.widgets.map { if (it.id == updatedWidget.id) updatedWidget else it },
                        )
                    }
                    state.editingMagicWidget = null
                },
                onDismiss = { state.editingMagicWidget = null },
            )
        }

        if (state.showMagicStudio) {
            val detected = remember(state.activeSystem) {
                SpectrumGameControlDb.resolveForGame("", state.activeSystem, 0, SpectrumJoystickMode.AUTO)
            }
            MagicControlsStudioDialog(
                system = state.activeSystem,
                romKey = romUri,
                gameTitle = state.activeSystem.fullName,
                detectedSchemeName = detected.schemeName,
                onOpenPositionEditor = { pid ->
                    val loaded = MagicProfileRepository.getProfileById(pid)
                    if (loaded != null) {
                        state.initialMagicProfile = loaded
                        state.draftMagicProfile = loaded
                        state.createdNewProfileForRom = false
                        state.selectedMagicWidgetId = null
                    }
                    state.showMagicStudio = false
                },
                onProfileChanged = { updated ->
                    if (updated != null) {
                        state.initialMagicProfile = updated
                        state.draftMagicProfile = updated
                        state.createdNewProfileForRom = false
                        state.selectedMagicWidgetId = null
                    } else if (romUri.isNotBlank()) {
                        state.initialMagicProfile = null
                        state.draftMagicProfile = null
                        state.selectedMagicWidgetId = null
                    }
                },
                onDismiss = {
                    val refreshed = if (romUri.isNotBlank()) {
                        MagicProfileRepository.getBoundProfileForRom(romUri)
                    } else {
                        state.draftMagicProfile?.id?.let { MagicProfileRepository.getProfileById(it) }
                            ?: MagicProfileRepository.profilesState.value.lastOrNull { it.systemId == state.activeSystem.sysId }
                    }
                    if (refreshed != null && refreshed.id != state.draftMagicProfile?.id) {
                        state.initialMagicProfile = refreshed
                        state.draftMagicProfile = refreshed
                        state.createdNewProfileForRom = false
                        state.selectedMagicWidgetId = null
                    }
                    state.showMagicStudio = false
                },
            )
        }

        if (state.showExitConfirm) {
            LayoutExitConfirmDialog(
                onSaveAndExit = {
                    state.showExitConfirm = false
                    state.saveAllAndExit(context)
                },
                onDiscardAndExit = {
                    state.showExitConfirm = false
                    onDone()
                },
                onDismiss = { state.showExitConfirm = false },
            )
        }
    }
}
