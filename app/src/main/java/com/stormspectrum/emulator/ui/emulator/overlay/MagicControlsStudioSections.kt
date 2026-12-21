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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Upload
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicControlProfile
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon

@Composable
internal fun MagicStudioGameInfoCard(
    system: SpectrumSystem,
    gameTitle: String,
    boundProfile: MagicControlProfile?,
    detectedSchemeName: String?,
) {
    val colors = watermelon
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.greenDim)
                    .border(1.dp, colors.accentLine, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.SportsEsports,
                    contentDescription = null,
                    tint = colors.green,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = gameTitle.ifBlank { system.fullName },
                    color = colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (boundProfile != null) {
                        stringResource(R.string.magic_bound_profile_fmt, boundProfile.name)
                    } else {
                        stringResource(R.string.magic_no_bound_profile)
                    },
                    color = if (boundProfile != null) colors.green else colors.text2,
                    fontFamily = Manrope,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (!detectedSchemeName.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.surface3)
                    .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stringResource(R.string.magic_detected_scheme_fmt, detectedSchemeName),
                    color = colors.text2,
                    fontFamily = WatermelonMono,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
internal fun MagicStudioProfileSelector(
    profiles: List<MagicControlProfile>,
    activeProfile: MagicControlProfile?,
    boundProfileId: String?,
    onSelectProfile: (String) -> Unit,
    onNewProfile: () -> Unit,
    onFromTemplate: () -> Unit,
    onToggleBind: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onOpenJson: () -> Unit,
) {
    val colors = watermelon
    StudioSectionHeader(stringResource(R.string.magic_saved_profiles))
    if (profiles.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp),) {
            profiles.forEach { prof ->
                val selected = prof.id == activeProfile?.id
                val isBound = prof.id == boundProfileId
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) colors.green else colors.surface2)
                        .border(
                            1.dp,
                            if (selected) colors.green else if (isBound) colors.accentLine else colors.line,
                            RoundedCornerShape(10.dp),
                        )
                        .clickable { onSelectProfile(prof.id) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    if (isBound) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = if (selected) colors.onAccent else colors.green,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = prof.name,
                        color = if (selected) colors.onAccent else colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp),) {
        StudioActionChip(
            text = stringResource(R.string.magic_new_profile),
            icon = Icons.Filled.Add,
            accent = true,
            onClick = onNewProfile,
        )
        StudioActionChip(
            text = stringResource(R.string.magic_from_template),
            icon = Icons.Filled.AutoAwesome,
            onClick = onFromTemplate,
        )
        if (activeProfile != null) {
            val isBound = activeProfile.id == boundProfileId
            StudioActionChip(
                text = if (isBound) {
                    stringResource(R.string.magic_unbind_game)
                } else {
                    stringResource(R.string.magic_bind_to_game)
                },
                icon = if (isBound) Icons.Filled.Check else Icons.Filled.Gamepad,
                accent = !isBound,
                onClick = onToggleBind,
            )
            StudioActionChip(
                text = stringResource(R.string.magic_duplicate),
                icon = Icons.Filled.ContentCopy,
                onClick = onDuplicate,
            )
            StudioActionChip(
                text = stringResource(R.string.magic_delete),
                icon = Icons.Filled.Delete,
                danger = true,
                onClick = onDelete,
            )
        }
        StudioActionChip(
            text = "${stringResource(R.string.magic_import_json)} / ${stringResource(R.string.magic_export_json)}",
            icon = Icons.Filled.Upload,
            onClick = onOpenJson,
        )
    }
}

@Composable
internal fun MagicStudioWidgetsSection(
    widgets: List<MagicButtonWidget>,
    onEditWidget: (MagicButtonWidget) -> Unit,
    onDeleteWidget: (MagicButtonWidget) -> Unit,
    onAddButton: () -> Unit,
    onArrangeOnScreen: () -> Unit,
) {
    val colors = watermelon
    StudioSectionHeader(stringResource(R.string.magic_widgets_section_fmt, widgets.size))

    if (widgets.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface2)
                .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                .padding(14.dp),
        ) {
            Text(
                text = stringResource(R.string.magic_no_widgets_hint),
                color = colors.text2,
                fontFamily = Manrope,
                fontSize = 12.5.sp,
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            widgets.forEach { widget ->
                MagicStudioWidgetRow(
                    widget = widget,
                    onEdit = { onEditWidget(widget) },
                    onDelete = { onDeleteWidget(widget) },
                )
            }
        }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.green)
                .clickable { onAddButton() }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(17.dp))
                Text(
                    text = stringResource(R.string.magic_add_button),
                    color = colors.onAccent,
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface2)
                .border(1.dp, colors.green, RoundedCornerShape(12.dp))
                .clickable { onArrangeOnScreen() }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.OpenWith, contentDescription = null, tint = colors.green, modifier = Modifier.size(17.dp))
                Text(
                    text = stringResource(R.string.magic_arrange_on_screen),
                    color = colors.green,
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MagicStudioWidgetRow(
    widget: MagicButtonWidget,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = watermelon
    val swatchColor = Color(widget.colorHex)
    val iconTint = if (swatchColor.luminance() > 0.55f) Color(0xFF0A0A0F) else Color.White
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface2)
            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
            .clickable { onEdit() }
            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(widget.shape.toComposeShape())
                .background(swatchColor.copy(alpha = (widget.opacityPercent / 100f).coerceIn(0.25f, 1f)))
                .border(1.dp, Color.White.copy(alpha = 0.35f), widget.shape.toComposeShape()),
            contentAlignment = Alignment.Center,
        ) {
            if (widget.showIcon) {
                MagicButtonIcon(
                    iconId = widget.iconId,
                    tint = iconTint,
                    size = 18.dp,
                )
            } else {
                Text(
                    text = widget.label.take(3),
                    color = iconTint,
                    fontFamily = SpaceGrotesk,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = widget.label.ifBlank { findMagicIcon(widget.iconId).label },
                color = colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.surface3)
                        .border(1.dp, colors.line, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = widget.actionBadgeText(),
                        color = colors.green,
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                Text(
                    text = "${widget.sizeDp}dp",
                    color = colors.text3,
                    fontFamily = WatermelonMono,
                    fontSize = 10.sp,
                )
            }
        }

        IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = null,
                tint = colors.text2,
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = stringResource(R.string.magic_delete),
                tint = colors.red,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
