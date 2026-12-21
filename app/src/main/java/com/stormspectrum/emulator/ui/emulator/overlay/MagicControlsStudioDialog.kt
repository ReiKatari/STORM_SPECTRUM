@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.MagicProfileRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.MagicActionType
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicControlProfile
import com.stormspectrum.emulator.model.SpectrumJoystickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore
import java.util.UUID

@Composable
fun MagicControlsStudioDialog(
    system: SpectrumSystem,
    romKey: String,
    gameTitle: String,
    detectedSchemeName: String? = null,
    onOpenPositionEditor: (profileId: String) -> Unit,
    onProfileChanged: ((MagicControlProfile?) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val colors = watermelon

    LaunchedEffect(Unit) {
        MagicProfileRepository.init(context)
    }

    val profiles by MagicProfileRepository.profilesState
    val romBindings by MagicProfileRepository.romBindingsState
    val overlayProfile = SpectrumPrefs.overlayStates[system] ?: SpectrumPrefs.defaultOverlayFor(system)
    val boundProfileId = romBindings[romKey]
    val boundProfile = remember(profiles, boundProfileId) {
        profiles.firstOrNull { it.id == boundProfileId }
    }

    var selectedProfileId by remember(boundProfileId, profiles) {
        mutableStateOf(
            boundProfileId?.takeIf { id -> profiles.any { it.id == id } }
                ?: profiles.firstOrNull()?.id
                ?: "",
        )
    }
    val activeProfile = remember(profiles, selectedProfileId) {
        profiles.firstOrNull { it.id == selectedProfileId } ?: profiles.firstOrNull()
    }

    var showCreateDialog by remember { mutableStateOf(false) }
    var createStartWithTemplate by remember { mutableStateOf(false) }
    var pendingDeleteProfile by remember { mutableStateOf<MagicControlProfile?>(null) }
    var editingWidget by remember { mutableStateOf<MagicButtonWidget?>(null) }
    var isCreatingWidget by remember { mutableStateOf(false) }
    var showJsonDialog by remember { mutableStateOf(false) }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.magic_studio_title),
        subtitle = stringResource(R.string.magic_studio_subtitle),
        icon = Icons.Filled.AutoAwesome,
        iconTint = colors.green,
        maxWidth = 780.dp,
        maxHeightFraction = 0.88f,
        showBottomBackButton = true,
    ) {
        StormDialogImmersiveEffect()

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MagicStudioGameInfoCard(
                system = system,
                gameTitle = gameTitle,
                boundProfile = boundProfile,
                detectedSchemeName = detectedSchemeName,
            )

            if (activeProfile != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface2)
                        .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                        .clickable {
                            val updated = MagicProfileRepository.saveProfile(
                                activeProfile.copy(hideDefaultGamepad = !activeProfile.hideDefaultGamepad),
                                context,
                            )
                            onProfileChanged?.invoke(updated)
                        }
                        .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.magic_hide_default_gamepad),
                            color = colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(R.string.magic_hide_default_gamepad_sub),
                            color = colors.text2,
                            fontFamily = Manrope,
                            fontSize = 11.5.sp,
                        )
                    }
                    StormDsSwitch(
                        checked = activeProfile.hideDefaultGamepad,
                        onCheckedChange = { checked ->
                            val updated = MagicProfileRepository.saveProfile(
                                activeProfile.copy(hideDefaultGamepad = checked),
                                context,
                            )
                            onProfileChanged?.invoke(updated)
                        },
                    )
                }
            }

            StudioSectionHeader(stringResource(R.string.magic_base_auto_scheme))
            val activeJoyId = activeProfile?.baseJoystickMode ?: overlayProfile.joystickProtocol
            val activeJoyMode = SpectrumJoystickMode.fromId(activeJoyId)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp),) {
                SpectrumJoystickMode.entries.forEach { mode ->
                    val selected = mode == activeJoyMode
                    StudioChip(
                        text = stringResource(mode.studioLabelRes()),
                        selected = selected,
                        onClick = {
                            if (activeProfile != null) {
                                val updated = MagicProfileRepository.saveProfile(
                                    activeProfile.copy(baseJoystickMode = mode.id),
                                    context,
                                )
                                onProfileChanged?.invoke(updated)
                            }
                            SpectrumPrefs.updateOverlayProfile(system) {
                                it.copy(joystickProtocol = mode.id)
                            }
                        },
                    )
                }
            }

            MagicStudioProfileSelector(
                profiles = profiles,
                activeProfile = activeProfile,
                boundProfileId = boundProfileId,
                onSelectProfile = { selectedProfileId = it },
                onNewProfile = {
                    createStartWithTemplate = false
                    showCreateDialog = true
                },
                onFromTemplate = {
                    createStartWithTemplate = true
                    showCreateDialog = true
                },
                onToggleBind = {
                    if (activeProfile != null) {
                        if (activeProfile.id == boundProfileId) {
                            MagicProfileRepository.unbindRom(romKey, context)
                            onProfileChanged?.invoke(null)
                        } else {
                            MagicProfileRepository.bindProfileToRom(romKey, activeProfile.id, context)
                            onProfileChanged?.invoke(activeProfile)
                        }
                    }
                },
                onDuplicate = {
                    if (activeProfile != null) {
                        val dup = MagicProfileRepository.duplicateProfile(activeProfile.id, context = context)
                        if (dup != null) selectedProfileId = dup.id
                    }
                },
                onDelete = { pendingDeleteProfile = activeProfile },
                onOpenJson = { showJsonDialog = true },
            )

            if (activeProfile != null) {
                MagicStudioWidgetsSection(
                    widgets = activeProfile.widgets,
                    onEditWidget = { widget ->
                        isCreatingWidget = false
                        editingWidget = widget
                    },
                    onDeleteWidget = { widget ->
                        val updated = MagicProfileRepository.removeWidget(activeProfile.id, widget.id, context)
                        onProfileChanged?.invoke(updated)
                    },
                    onAddButton = {
                        isCreatingWidget = true
                        val (px, py) = OverlayLayoutGeometry.findFreeWidgetSpot(
                            system,
                            overlayProfile,
                            activeProfile.widgets,
                            isLandscape = false,
                        )
                        val (lx, ly) = OverlayLayoutGeometry.findFreeWidgetSpot(
                            system,
                            overlayProfile,
                            activeProfile.widgets,
                            isLandscape = true,
                        )
                        editingWidget = MagicButtonWidget(
                            id = "mw_${UUID.randomUUID().toString().take(8)}",
                            label = "BTN ${activeProfile.widgets.size + 1}",
                            iconId = "bolt",
                            actionType = MagicActionType.KEY,
                            primaryKeyCode = NativeCore.VKEY_SPACE,
                            portraitX = px,
                            portraitY = py,
                            landscapeX = lx,
                            landscapeY = ly,
                        )
                    },
                    onArrangeOnScreen = {
                        if (boundProfileId != activeProfile.id) {
                            MagicProfileRepository.bindProfileToRom(romKey, activeProfile.id, context)
                            onProfileChanged?.invoke(activeProfile)
                        }
                        onOpenPositionEditor(activeProfile.id)
                    },
                )
            }
        }
    }

    if (showCreateDialog) {
        CreateProfileDialog(
            system = system,
            defaultGameName = gameTitle,
            preferTemplates = createStartWithTemplate,
            onCreated = { created ->
                selectedProfileId = created.id
                if (romKey.isNotBlank() && boundProfileId == null) {
                    MagicProfileRepository.bindProfileToRom(romKey, created.id, context)
                    onProfileChanged?.invoke(created)
                }
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
        )
    }

    val deleteTarget = pendingDeleteProfile
    if (deleteTarget != null) {
        ConfirmDeleteProfileDialog(
            profile = deleteTarget,
            onConfirm = {
                MagicProfileRepository.deleteProfile(deleteTarget.id, context)
                if (selectedProfileId == deleteTarget.id) {
                    selectedProfileId = MagicProfileRepository.profilesState.value.firstOrNull()?.id.orEmpty()
                }
                if (boundProfileId == deleteTarget.id) {
                    onProfileChanged?.invoke(null)
                }
                pendingDeleteProfile = null
            },
            onDismiss = { pendingDeleteProfile = null },
        )
    }

    val widgetToEdit = editingWidget
    if (widgetToEdit != null && activeProfile != null) {
        MagicButtonBuilderDialog(
            initialWidget = widgetToEdit,
            isNew = isCreatingWidget,
            onSave = { savedWidget ->
                val updated = MagicProfileRepository.upsertWidget(activeProfile.id, savedWidget, context)
                onProfileChanged?.invoke(updated)
                editingWidget = null
            },
            onDismiss = { editingWidget = null },
        )
    }

    if (showJsonDialog) {
        ProfileJsonTransferDialog(
            activeProfile = activeProfile,
            onImported = { imported ->
                imported.firstOrNull()?.let { first ->
                    selectedProfileId = first.id
                }
                showJsonDialog = false
            },
            onDismiss = { showJsonDialog = false },
        )
    }
}
