@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.stormspectrum.emulator.ui.emulator.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.MagicActionType
import com.stormspectrum.emulator.model.MagicEmulatorAction
import com.stormspectrum.emulator.model.MagicWidgetShape
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

@Composable
internal fun MagicButtonPreviewCard(
    label: String,
    iconId: String,
    colorHex: Long,
    shape: MagicWidgetShape,
    sizeDp: Int,
    opacityPercent: Int,
    toggleMode: Boolean,
    showIcon: Boolean,
    showLabel: Boolean,
) {
    val colors = watermelon
    StudioSectionHeader(stringResource(R.string.magic_builder_preview))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(14.dp))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        val previewColor = Color(colorHex)
        val contentTint = if (previewColor.luminance() > 0.55f) Color(0xFF0A0A0F) else Color.White
        val previewShape = shape.toComposeShape()
        val baseDp = sizeDp.coerceIn(40, 88)
        val previewW = if (shape == MagicWidgetShape.PILL) (baseDp * 1.45f).dp else baseDp.dp
        val previewH = if (shape == MagicWidgetShape.PILL) (baseDp * 0.78f).dp else baseDp.dp

        Box(
            modifier = Modifier
                .size(width = previewW, height = previewH)
                .alpha((opacityPercent / 100f).coerceIn(0.25f, 1f))
                .clip(previewShape)
                .background(previewColor)
                .border(if (toggleMode) 2.5.dp else 1.5.dp, Color.White.copy(alpha = 0.65f), previewShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                if (showIcon) {
                    MagicButtonIcon(
                        iconId = iconId,
                        tint = contentTint,
                        size = (baseDp * 0.40f).dp,
                    )
                }
                if (showLabel && label.isNotBlank()) {
                    Text(
                        text = label.take(8),
                        color = contentTint,
                        fontFamily = SpaceGrotesk,
                        fontSize = if (showIcon) 9.5.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun MagicIconPickerSection(
    iconId: String,
    selectedCategory: MagicIconCategory?,
    onSelectCategory: (MagicIconCategory?) -> Unit,
    onSelectIcon: (String) -> Unit,
) {
    val colors = watermelon
    val filteredIcons = remember(selectedCategory) {
        if (selectedCategory == null) ALL_MAGIC_ICONS
        else ALL_MAGIC_ICONS.filter { it.category == selectedCategory }
    }
    StudioSectionHeader(stringResource(R.string.magic_icon_picker_fmt, ALL_MAGIC_ICONS.size))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp),) {
        StudioChip(
            text = stringResource(R.string.magic_icon_cat_all),
            selected = selectedCategory == null,
            onClick = { onSelectCategory(null) },
        )
        MagicIconCategory.entries.forEach { cat ->
            StudioChip(
                text = stringResource(cat.labelRes),
                selected = selectedCategory == cat,
                onClick = { onSelectCategory(cat) },
            )
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .padding(8.dp),
    ) {
        filteredIcons.chunked(6).forEach { rowIcons ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowIcons.forEach { item ->
                    val selected = item.id == iconId
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) colors.greenDim else colors.surface3)
                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(9.dp))
                            .clickable { onSelectIcon(item.id) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    ) {
                        MagicButtonIcon(
                            iconId = item.id,
                            tint = if (selected) colors.green else colors.text,
                            size = 20.dp,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.localizedLabel(),
                            color = if (selected) colors.green else colors.text3,
                            fontFamily = WatermelonMono,
                            fontSize = 8.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat(6 - rowIcons.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun MagicActionPayloadSection(
    actionType: MagicActionType,
    onActionTypeChange: (MagicActionType) -> Unit,
    selectedKeyGroup: String,
    onSelectKeyGroup: (String) -> Unit,
    primaryKeyCode: Int,
    onPickPrimaryKey: (Int) -> Unit,
    comboKeyCodes: List<Int>,
    onComboKeyCodesChange: (List<Int>) -> Unit,
    joyMask: Int,
    onJoyMaskChange: (Int) -> Unit,
    macroText: String,
    onMacroTextChange: (String) -> Unit,
    emuAction: MagicEmulatorAction,
    onEmuActionChange: (MagicEmulatorAction) -> Unit,
) {
    val colors = watermelon
    StudioSectionHeader(stringResource(R.string.magic_action_type_section))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        MagicActionType.entries.chunked(3).forEach { rowTypes ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowTypes.forEach { t ->
                    val selected = actionType == t
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.green else colors.surface2)
                            .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                            .clickable { onActionTypeChange(t) }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(t.labelRes()),
                            color = if (selected) colors.onAccent else colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat(3 - rowTypes.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    when (actionType) {
        MagicActionType.KEY,
        MagicActionType.TURBO_KEY -> {
            StudioSectionHeader(stringResource(R.string.magic_select_key))
            VkeyGridPicker(
                selectedGroup = selectedKeyGroup,
                onSelectGroup = onSelectKeyGroup,
                isSelected = { it == primaryKeyCode },
                onPick = onPickPrimaryKey,
            )
        }

        MagicActionType.KEY_COMBO -> {
            StudioSectionHeader(stringResource(R.string.magic_select_combo_fmt, comboKeyCodes.size))
            if (comboKeyCodes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp),) {
                    comboKeyCodes.forEach { code ->
                        StudioChip(
                            text = "${vkeyLabel(code)} x",
                            selected = true,
                            onClick = { onComboKeyCodesChange(comboKeyCodes.filterNot { it == code }) },
                        )
                    }
                }
            }
            VkeyGridPicker(
                selectedGroup = selectedKeyGroup,
                onSelectGroup = onSelectKeyGroup,
                isSelected = { it in comboKeyCodes },
                onPick = { code ->
                    val next = if (code in comboKeyCodes) {
                        comboKeyCodes.filterNot { it == code }
                    } else if (comboKeyCodes.size < 4) {
                        comboKeyCodes + code
                    } else {
                        comboKeyCodes.drop(1) + code
                    }
                    onComboKeyCodesChange(next)
                },
            )
        }

        MagicActionType.JOYSTICK -> {
            StudioSectionHeader(stringResource(R.string.magic_select_joy_mask))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                JOY_FLAG_OPTIONS.chunked(4).forEach { rowFlags ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowFlags.forEach { (flag, title) ->
                            val active = (joyMask and flag) != 0
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) colors.green else colors.surface2)
                                    .border(1.dp, if (active) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable {
                                        onJoyMaskChange(if (active) (joyMask and flag.inv()) else (joyMask or flag))
                                    }
                                    .padding(horizontal = 8.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = title,
                                    color = if (active) colors.onAccent else colors.text,
                                    fontFamily = WatermelonMono,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        repeat(4 - rowFlags.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        MagicActionType.TEXT_MACRO -> {
            OutlinedTextField(
                value = macroText,
                onValueChange = onMacroTextChange,
                label = { Text(stringResource(R.string.magic_macro_input_label), fontSize = 12.sp) },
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
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp),) {
                listOf("LOAD \"\"\n", "RUN\n", "LIST\n", "CAT\n", "LOOK\n", "TAKE ", "USE ", "INV\n").forEach { preset ->
                    StudioChip(
                        text = preset.replace("\n", " [ENT]"),
                        selected = macroText == preset,
                        onClick = { onMacroTextChange(preset) },
                    )
                }
            }
        }

        MagicActionType.EMULATOR_ACTION -> {
            StudioSectionHeader(stringResource(R.string.magic_select_emu_action))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MagicEmulatorAction.entries.chunked(3).forEach { rowActs ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowActs.forEach { act ->
                            val selected = emuAction == act
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.green else colors.surface2)
                                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                                    .clickable { onEmuActionChange(act) }
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(act.labelRes()),
                                    color = if (selected) colors.onAccent else colors.text,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        repeat(3 - rowActs.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MagicAppearanceSection(
    shape: MagicWidgetShape,
    onShapeChange: (MagicWidgetShape) -> Unit,
    colorHex: Long,
    onColorChange: (Long) -> Unit,
    sizeDp: Int,
    onSizeChange: (Int) -> Unit,
    opacityPercent: Int,
    onOpacityChange: (Int) -> Unit,
) {
    val colors = watermelon
    StudioSectionHeader(stringResource(R.string.magic_shape_section))
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp),) {
        MagicWidgetShape.entries.forEach { s ->
            val selected = shape == s
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) colors.greenDim else colors.surface2)
                    .border(1.dp, if (selected) colors.green else colors.line, RoundedCornerShape(10.dp))
                    .clickable { onShapeChange(s) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = if (s == MagicWidgetShape.PILL) 22.dp else 16.dp, height = 16.dp)
                        .clip(s.toComposeShape())
                        .background(if (selected) colors.green else colors.text2),
                )
                Text(
                    text = stringResource(s.labelRes()),
                    color = if (selected) colors.green else colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }

    StudioSectionHeader(stringResource(R.string.magic_color_section))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MAGIC_COLOR_SWATCHES.chunked(6).forEach { rowColors ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowColors.forEach { hex ->
                    val selected = colorHex == hex
                    val swatch = Color(hex)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(swatch)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) Color.White else colors.line,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onColorChange(hex) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (swatch.luminance() > 0.55f) Color(0xFF0A0A0F) else Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    StudioSliderCard(
        label = stringResource(R.string.magic_size_dp),
        valueText = "$sizeDp dp",
        value = sizeDp.toFloat(),
        range = 40f..88f,
        onChange = { onSizeChange(it.toInt().coerceIn(40, 88)) },
    )
    StudioSliderCard(
        label = stringResource(R.string.magic_opacity_pct),
        valueText = "$opacityPercent%",
        value = opacityPercent.toFloat(),
        range = 25f..100f,
        onChange = { onOpacityChange(it.toInt().coerceIn(25, 100)) },
    )
}
