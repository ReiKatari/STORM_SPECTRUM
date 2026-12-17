package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.ui.common.StormDialogImmersiveEffect
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.watermelon

@Composable
fun MagicButtonBuilderDialog(
    initialWidget: MagicButtonWidget,
    isNew: Boolean,
    onSave: (MagicButtonWidget) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = watermelon
    var label by remember(initialWidget.id) { mutableStateOf(initialWidget.label) }
    var iconId by remember(initialWidget.id) { mutableStateOf(initialWidget.iconId) }
    var actionType by remember(initialWidget.id) { mutableStateOf(initialWidget.actionType) }
    var primaryKeyCode by remember(initialWidget.id) { mutableIntStateOf(initialWidget.primaryKeyCode) }
    var comboKeyCodes by remember(initialWidget.id) { mutableStateOf(initialWidget.comboKeyCodes) }
    var joyMask by remember(initialWidget.id) { mutableIntStateOf(initialWidget.joyMask) }
    var macroText by remember(initialWidget.id) { mutableStateOf(initialWidget.macroText) }
    var emuAction by remember(initialWidget.id) { mutableStateOf(initialWidget.emuAction) }
    var toggleMode by remember(initialWidget.id) { mutableStateOf(initialWidget.toggleMode) }
    var shape by remember(initialWidget.id) { mutableStateOf(initialWidget.shape) }
    var colorHex by remember(initialWidget.id) { mutableStateOf(initialWidget.colorHex) }
    var sizeDp by remember(initialWidget.id) { mutableIntStateOf(initialWidget.sizeDp) }
    var opacityPercent by remember(initialWidget.id) { mutableIntStateOf(initialWidget.opacityPercent) }
    var showIcon by remember(initialWidget.id) { mutableStateOf(initialWidget.showIcon) }
    var showLabel by remember(initialWidget.id) { mutableStateOf(initialWidget.showLabel) }

    var selectedIconCategory by remember { mutableStateOf<MagicIconCategory?>(null) }
    var selectedKeyGroup by remember { mutableStateOf("Core") }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(
            if (isNew) R.string.magic_builder_title_add else R.string.magic_builder_title_edit,
        ),
        icon = Icons.Filled.Edit,
        iconTint = colors.green,
        maxWidth = 760.dp,
        maxHeightFraction = 0.90f,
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
            MagicButtonPreviewCard(
                label = label,
                iconId = iconId,
                colorHex = colorHex,
                shape = shape,
                sizeDp = sizeDp,
                opacityPercent = opacityPercent,
                toggleMode = toggleMode,
                showIcon = showIcon,
                showLabel = showLabel,
            )

            OutlinedTextField(
                value = label,
                onValueChange = { if (it.length <= 16) label = it },
                label = { Text(stringResource(R.string.magic_button_label), fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    textColor = colors.text,
                    focusedBorderColor = colors.green,
                    unfocusedBorderColor = colors.line,
                    focusedLabelColor = colors.green,
                    unfocusedLabelColor = colors.text2,
                ),
            )

            StudioToggleRow(
                title = stringResource(R.string.magic_show_icon),
                checked = showIcon,
                onToggle = { showIcon = it },
            )
            StudioToggleRow(
                title = stringResource(R.string.magic_show_label),
                checked = showLabel,
                onToggle = { showLabel = it },
            )
            StudioToggleRow(
                title = stringResource(R.string.magic_toggle_mode),
                checked = toggleMode,
                onToggle = { toggleMode = it },
            )

            MagicIconPickerSection(
                iconId = iconId,
                selectedCategory = selectedIconCategory,
                onSelectCategory = { selectedIconCategory = it },
                onSelectIcon = { iconId = it },
            )

            MagicActionPayloadSection(
                actionType = actionType,
                onActionTypeChange = { actionType = it },
                selectedKeyGroup = selectedKeyGroup,
                onSelectKeyGroup = { selectedKeyGroup = it },
                primaryKeyCode = primaryKeyCode,
                onPickPrimaryKey = { code ->
                    primaryKeyCode = code
                    if (label.isBlank() || label.startsWith("BTN ")) {
                        label = vkeyLabel(code)
                    }
                },
                comboKeyCodes = comboKeyCodes,
                onComboKeyCodesChange = { comboKeyCodes = it },
                joyMask = joyMask,
                onJoyMaskChange = { joyMask = it },
                macroText = macroText,
                onMacroTextChange = { macroText = it },
                emuAction = emuAction,
                onEmuActionChange = { emuAction = it },
            )

            MagicAppearanceSection(
                shape = shape,
                onShapeChange = { shape = it },
                colorHex = colorHex,
                onColorChange = { colorHex = it },
                sizeDp = sizeDp,
                onSizeChange = { sizeDp = it },
                opacityPercent = opacityPercent,
                onOpacityChange = { opacityPercent = it },
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.green)
                    .clickable {
                        onSave(
                            initialWidget.copy(
                                label = label.trim().ifBlank { findMagicIcon(iconId).label },
                                iconId = iconId,
                                actionType = actionType,
                                primaryKeyCode = primaryKeyCode,
                                comboKeyCodes = comboKeyCodes,
                                joyMask = joyMask,
                                macroText = macroText.replace("\\n", "\n"),
                                emuAction = emuAction,
                                toggleMode = toggleMode,
                                shape = shape,
                                colorHex = colorHex,
                                sizeDp = sizeDp,
                                opacityPercent = opacityPercent,
                                showIcon = showIcon,
                                showLabel = showLabel,
                            ),
                        )
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
                    Text(
                        text = stringResource(R.string.magic_save_button),
                        color = colors.onAccent,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
