package com.stormspectrum.emulator.ui.emulator.overlay

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.CustomControlPos
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicControlProfile
import com.stormspectrum.emulator.model.OrientationControlsLayout
import com.stormspectrum.emulator.model.OverlayLayoutPreset
import com.stormspectrum.emulator.model.ScreenRectConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile

@Stable
internal class LayoutEditorState(
    initialSystem: SpectrumSystem,
    private val romUri: String,
    private val initialSnapshots: Map<SpectrumSystem, SystemOverlayProfile>,
    initialMagic: MagicControlProfile?,
    private val onDone: () -> Unit,
) {
    var activeSystem by mutableStateOf(initialSystem)
    var draftProfiles by mutableStateOf(initialSnapshots)
    val undoStack = mutableStateListOf<Pair<SpectrumSystem, SystemOverlayProfile>>()
    var panelExpanded by mutableStateOf(false)
    var toolbarAtBottom by mutableStateOf(false)
    var gridMode by mutableStateOf(GridSnapMode.PCT_4)
    var showRulers by mutableStateOf(true)
    var mirrorSymmetry by mutableStateOf(false)
    var activeGuides by mutableStateOf<List<ActiveSnapGuide>>(emptyList())
    var liveTestMode by mutableStateOf(false)
    var livePressedLabel by mutableStateOf<String?>(null)
    var selectedTarget by mutableStateOf(EditorControlTarget.DPAD)
    var selectedMagicWidgetId by mutableStateOf<String?>(null)
    var showExitConfirm by mutableStateOf(false)
    var showResetAllConfirm by mutableStateOf(false)
    var showElementsDialog by mutableStateOf(false)
    var showMagicStudio by mutableStateOf(false)
    var showAddMagicButtonDialog by mutableStateOf(false)
    var editingMagicWidget by mutableStateOf<MagicButtonWidget?>(null)
    var initialMagicProfile by mutableStateOf(initialMagic)
    var draftMagicProfile by mutableStateOf(initialMagic)
    var createdNewProfileForRom by mutableStateOf(false)

    val profile: SystemOverlayProfile
        get() = draftProfiles[activeSystem] ?: SpectrumPrefs.getOverlayProfile(activeSystem)

    val selectedMagicWidget: MagicButtonWidget?
        get() {
            val sid = selectedMagicWidgetId ?: return null
            return draftMagicProfile?.widgets?.firstOrNull { it.id == sid }
        }

    val hasUnsavedChanges: Boolean
        get() = SpectrumSystem.entries.any { draftProfiles[it] != initialSnapshots[it] } ||
            draftMagicProfile != initialMagicProfile

    fun pushUndoSnapshot() {
        if (undoStack.size >= 40) undoStack.removeAt(0)
        undoStack.add(activeSystem to profile)
    }

    fun setDraftProfile(next: SystemOverlayProfile, recordUndo: Boolean = true) {
        if (next == profile) return
        if (recordUndo) pushUndoSnapshot()
        draftProfiles = draftProfiles + (activeSystem to next)
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val last = undoStack.removeAt(undoStack.lastIndex)
        activeSystem = last.first
        draftProfiles = draftProfiles + (last.first to last.second)
    }

    fun updateScreenCfg(isLandscape: Boolean, recordUndo: Boolean = true, transform: (ScreenRectConfig) -> ScreenRectConfig) {
        val currentCfg = if (isLandscape) profile.landscapeScreen else profile.portraitScreen
        val nextCfg = transform(currentCfg)
        val next = if (isLandscape) profile.copy(landscapeScreen = nextCfg) else profile.copy(portraitScreen = nextCfg)
        setDraftProfile(next, recordUndo = recordUndo)
    }

    fun updateControls(isLandscape: Boolean, recordUndo: Boolean = true, transform: (OrientationControlsLayout) -> OrientationControlsLayout) {
        val currentCtrl = if (isLandscape) profile.landscapeControls else profile.portraitControls
        val nextCtrl = transform(currentCtrl)
        val next = if (isLandscape) {
            profile.copy(layoutPreset = OverlayLayoutPreset.CUSTOM.key, landscapeControls = nextCtrl)
        } else {
            profile.copy(layoutPreset = OverlayLayoutPreset.CUSTOM.key, portraitControls = nextCtrl)
        }
        setDraftProfile(next, recordUndo = recordUndo)
    }

    fun setTargetPos(isLandscape: Boolean, target: EditorControlTarget, nextPos: CustomControlPos, recordUndo: Boolean = false) {
        updateControls(isLandscape, recordUndo = recordUndo) { lay ->
            LayoutEditorSnapEngine.withPosition(lay, target, nextPos)
        }
    }

    fun moveTargetPos(isLandscape: Boolean, target: EditorControlTarget, nextPos: CustomControlPos) {
        updateControls(isLandscape, recordUndo = false) { lay ->
            val updated = LayoutEditorSnapEngine.withPosition(lay, target, nextPos)
            if (mirrorSymmetry) LayoutEditorSnapEngine.applyMirrorSymmetry(updated, target, nextPos) else updated
        }
    }

    fun resetOrientation(isLandscape: Boolean) {
        val def = SpectrumPrefs.defaultOverlayFor(activeSystem)
        val next = if (isLandscape) {
            profile.copy(
                layoutPreset = OverlayLayoutPreset.CLASSIC_ARCADE.key,
                landscapeControls = def.landscapeControls,
                landscapeScreen = def.landscapeScreen,
            )
        } else {
            profile.copy(
                layoutPreset = OverlayLayoutPreset.CLASSIC_ARCADE.key,
                portraitControls = def.portraitControls,
                portraitScreen = def.portraitScreen,
            )
        }
        setDraftProfile(next, recordUndo = true)
    }

    fun canHideTarget(target: EditorControlTarget): Boolean = when (target) {
        EditorControlTarget.MENU -> profile.showQuickStrip
        else -> true
    }

    fun hideTarget(target: EditorControlTarget) {
        when (target) {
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

    fun saveAllAndExit(context: Context) {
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
        if (hasUnsavedChanges) showExitConfirm = true else onDone()
    }
}
