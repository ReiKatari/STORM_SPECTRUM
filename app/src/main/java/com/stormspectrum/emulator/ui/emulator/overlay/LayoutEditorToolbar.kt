@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.CustomControlPos
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.RightStickMode
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormModalBackBarReservedHeight
import com.stormspectrum.emulator.ui.common.stormBottomSystemBarPadding
import com.stormspectrum.emulator.ui.common.stormHorizontalSafePadding
import com.stormspectrum.emulator.ui.common.stormTopSystemBarPadding
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlin.math.roundToInt

@Composable
internal fun BoxScope.LayoutEditorToolbar(
    activeSystem: SpectrumSystem,
    panelExpanded: Boolean,
    showElementsDialog: Boolean,
    toolbarAtBottom: Boolean,
    canUndo: Boolean,
    gridMode: GridSnapMode,
    showRulers: Boolean,
    mirrorSymmetry: Boolean,
    liveTestMode: Boolean,
    livePressedLabel: String?,
    hasMagicProfile: Boolean,
    selectedMagicWidget: MagicButtonWidget?,
    selectedTarget: EditorControlTarget,
    selectedTargetPos: CustomControlPos,
    rightStickMode: RightStickMode,
    canHideSelectedTarget: Boolean,
    onSelectSystem: (SpectrumSystem) -> Unit,
    onTogglePanel: () -> Unit,
    onOpenElements: () -> Unit,
    onToggleToolbarPosition: () -> Unit,
    onUndo: () -> Unit,
    onCycleGridMode: () -> Unit,
    onToggleRulers: () -> Unit,
    onToggleMirror: () -> Unit,
    onToggleLiveTest: () -> Unit,
    onResetOrientation: () -> Unit,
    onRequestResetAll: () -> Unit,
    onOpenAddMagicButton: () -> Unit,
    onOpenMagicStudio: () -> Unit,
    onSaveAndExit: () -> Unit,
    onEditMagicWidget: (MagicButtonWidget) -> Unit,
    onDeleteMagicWidget: (String) -> Unit,
    onStepTargetScale: (Float) -> Unit,
    onStepTargetAlpha: (Float) -> Unit,
    onHideTarget: () -> Unit,
) {
    val colors = watermelon
    val toolbarContainerModifier = if (toolbarAtBottom) {
        Modifier
            .align(Alignment.BottomCenter)
            .stormBottomSystemBarPadding()
            .stormHorizontalSafePadding()
            .padding(start = 8.dp, end = 8.dp, bottom = StormModalBackBarReservedHeight)
    } else {
        Modifier
            .align(Alignment.TopCenter)
            .stormTopSystemBarPadding()
            .stormHorizontalSafePadding()
            .padding(start = 8.dp, end = 8.dp, top = 8.dp)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = toolbarContainerModifier,
    ) {
        if (toolbarAtBottom && liveTestMode) {
            LiveTestStatusPill(livePressedLabel)
            Spacer(Modifier.height(6.dp))
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface.copy(alpha = 0.95f))
                .border(1.dp, colors.line, RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier, verticalArrangement = Arrangement.spacedBy(6.dp),) {
                SpectrumSystem.entries.forEach { sys ->
                    val sel = sys == activeSystem
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) colors.green else colors.surface2)
                            .clickable { onSelectSystem(sys) }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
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

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier, verticalArrangement = Arrangement.spacedBy(6.dp),) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (panelExpanded) colors.greenDim else colors.surface2)
                        .border(1.dp, if (panelExpanded) colors.green else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable(onClick = onTogglePanel)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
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
                ToolbarActionChip(
                    label = stringResource(R.string.layout_elements_btn),
                    icon = Icons.Filled.Extension,
                    active = false,
                    highlightBorder = showElementsDialog,
                    tint = colors.green,
                    onClick = onOpenElements,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (toolbarAtBottom) colors.greenDim else colors.surface2)
                        .border(1.dp, if (toolbarAtBottom) colors.green else Color.Transparent, RoundedCornerShape(8.dp))
                        .clickable(onClick = onToggleToolbarPosition)
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.SwapVert, contentDescription = stringResource(R.string.layout_move_bar), tint = colors.green, modifier = Modifier.size(15.dp))
                }
                Box(
                    modifier = Modifier
                        .alpha(if (canUndo) 1f else 0.42f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface2)
                        .clickable(enabled = canUndo, onClick = onUndo)
                        .padding(horizontal = 7.dp, vertical = 5.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = colors.green, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(stringResource(R.string.layout_undo), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                ToolbarActionChip(
                    label = if (gridMode == GridSnapMode.OFF) {
                        stringResource(R.string.layout_grid_off)
                    } else {
                        stringResource(R.string.layout_grid_fmt, gridMode.label)
                    },
                    icon = Icons.Filled.GridOn,
                    active = gridMode != GridSnapMode.OFF,
                    onClick = onCycleGridMode,
                )
                ToolbarActionChip(
                    label = stringResource(R.string.layout_rulers),
                    icon = Icons.Filled.AspectRatio,
                    active = showRulers,
                    onClick = onToggleRulers,
                )
                ToolbarActionChip(
                    label = stringResource(R.string.layout_mirror_snap),
                    icon = Icons.Filled.SwapHoriz,
                    active = mirrorSymmetry,
                    onClick = onToggleMirror,
                )
                ToolbarActionChip(
                    label = stringResource(R.string.layout_live_test),
                    icon = Icons.Filled.TouchApp,
                    active = liveTestMode,
                    onClick = onToggleLiveTest,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface2)
                        .clickable(onClick = onResetOrientation)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    Text(stringResource(R.string.layout_reset_orientation), color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                ToolbarActionChip(
                    label = stringResource(R.string.layout_reset_all),
                    icon = Icons.Filled.RestartAlt,
                    active = false,
                    tint = colors.red,
                    onClick = onRequestResetAll,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.greenDim)
                        .border(1.dp, colors.green.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenAddMagicButton)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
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
                        .border(1.dp, if (hasMagicProfile) colors.green.copy(alpha = 0.5f) else colors.line, RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenMagicStudio)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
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
                        .clickable(onClick = onSaveAndExit)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(stringResource(R.string.layout_done), color = colors.onAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (selectedMagicWidget != null) {
            Spacer(Modifier.height(5.dp))
            SelectedMagicWidgetInspector(
                widget = selectedMagicWidget,
                onEdit = { onEditMagicWidget(selectedMagicWidget) },
                onDelete = { onDeleteMagicWidget(selectedMagicWidget.id) },
            )
        } else if (!liveTestMode) {
            Spacer(Modifier.height(5.dp))
            SelectedControlInspector(
                target = selectedTarget,
                pos = selectedTargetPos,
                rightStickMode = rightStickMode,
                canHide = canHideSelectedTarget,
                onStepScale = onStepTargetScale,
                onStepAlpha = onStepTargetAlpha,
                onOpenElements = onOpenElements,
                onHide = onHideTarget,
            )
        }

        if (!toolbarAtBottom && liveTestMode) {
            Spacer(Modifier.height(6.dp))
            LiveTestStatusPill(livePressedLabel)
        }
    }
}

@Composable
private fun ToolbarActionChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    highlightBorder: Boolean = false,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    val colors = watermelon
    val bg = when {
        active -> colors.green
        highlightBorder -> colors.greenDim
        else -> colors.surface2
    }
    val borderColor = if (highlightBorder) colors.green else Color.Transparent
    val iconTint = when {
        active -> colors.onAccent
        tint != null -> tint
        else -> colors.text2
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(3.dp))
            Text(
                text = label,
                color = if (active) colors.onAccent else colors.text,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LiveTestStatusPill(livePressedLabel: String?) {
    val colors = watermelon
    val pressedLbl = livePressedLabel
    val text = if (pressedLbl != null) {
        stringResource(R.string.layout_live_test_pressed_fmt, pressedLbl)
    } else {
        stringResource(R.string.layout_live_test_hint)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface.copy(alpha = 0.92f))
            .border(1.dp, colors.green.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(text, color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SelectedMagicWidgetInspector(
    widget: MagicButtonWidget,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = watermelon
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
            text = widget.label.ifBlank { widget.iconId },
            color = colors.green,
            fontFamily = WatermelonMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "${widget.sizeDp}dp · ${widget.opacityPercent}%",
            color = colors.text2,
            fontFamily = WatermelonMono,
            fontSize = 10.sp,
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(colors.surface2)
                .clickable(onClick = onEdit)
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
                .clickable(onClick = onDelete)
                .padding(horizontal = 7.dp, vertical = 4.dp),
        ) {
            Icon(Icons.Filled.Delete, contentDescription = null, tint = colors.red, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun SelectedControlInspector(
    target: EditorControlTarget,
    pos: CustomControlPos,
    rightStickMode: RightStickMode,
    canHide: Boolean,
    onStepScale: (Float) -> Unit,
    onStepAlpha: (Float) -> Unit,
    onOpenElements: () -> Unit,
    onHide: () -> Unit,
) {
    val colors = watermelon
    val selPct = (pos.scale.coerceIn(0.70f, 1.40f) * 100f).roundToInt()
    val selAlphaPct = (pos.alpha.coerceIn(0.20f, 1.0f) * 100f).roundToInt()
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface.copy(alpha = 0.94f))
            .border(1.dp, colors.green.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(target.displayTag, color = colors.green, fontFamily = WatermelonMono, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text("$selPct%", color = colors.text2, fontFamily = WatermelonMono, fontSize = 10.5.sp)
        InspectorStepButton(Icons.Filled.Remove, colors.text, 13, 7) { onStepScale(-0.10f) }
        InspectorStepButton(Icons.Filled.Add, colors.green, 13, 7) { onStepScale(0.10f) }
        Text("${stringResource(R.string.layout_opacity)} $selAlphaPct%", color = Color(0xFF38BDF8), fontFamily = WatermelonMono, fontSize = 10.sp)
        InspectorStepButton(Icons.Filled.Remove, colors.text, 12, 6) { onStepAlpha(-0.10f) }
        InspectorStepButton(Icons.Filled.Add, Color(0xFF38BDF8), 12, 6) { onStepAlpha(0.10f) }
        if (target == EditorControlTarget.RIGHT_STICK) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(colors.greenDim)
                    .border(1.dp, colors.green.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                    .clickable(onClick = onOpenElements)
                    .padding(horizontal = 7.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(rightStickModeLabelRes(rightStickMode)),
                    color = colors.green,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
        if (canHide) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(colors.surface2)
                    .clickable(onClick = onHide)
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

@Composable
private fun InspectorStepButton(
    icon: ImageVector,
    tint: Color,
    iconSizeDp: Int,
    hPadDp: Int,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(watermelon.surface2)
            .clickable(onClick = onClick)
            .padding(horizontal = hPadDp.dp, vertical = 4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSizeDp.dp))
    }
}
