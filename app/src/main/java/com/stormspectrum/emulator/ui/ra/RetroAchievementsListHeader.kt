@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.stormspectrum.emulator.ui.ra

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RaGameSession
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon


@Composable
internal fun AchievementsHeader(
    session: RaGameSession,
    raHardcoreActive: Boolean,
    typeFilter: RaTypeFilter,
    availableTypeFilters: List<RaTypeFilter>,
    onTypeFilterChanged: (RaTypeFilter) -> Unit,
) {
    val colors = watermelon
    val softcoreColor = Color(0xFF38BDF8)
    val hardcoreColor = Color(0xFFFBBF24)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        ConsoleChipRow(
            options = availableTypeFilters,
            selected = typeFilter,
            onSelected = onTypeFilterChanged,
            label = { stringResource(it.labelRes) },
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.line))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Softcore Metric Card
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface)
                    .border(
                        1.dp,
                        if (!raHardcoreActive) softcoreColor.copy(alpha = 0.45f) else colors.line,
                        RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(softcoreColor),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.ra_mode_softcore),
                            fontFamily = SpaceGrotesk,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = softcoreColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${session.unlockedCount}/${session.totalCount}",
                            fontFamily = WatermelonMono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${stringResource(R.string.unit_pts_fmt, session.earnedPoints)} (${session.completionPercent}%)",
                        fontFamily = WatermelonMono,
                        fontSize = 9.sp,
                        color = colors.text3,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.surface3),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((session.completionPercent / 100f).coerceIn(0f, 1f))
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(softcoreColor),
                        )
                    }
                }
            }

            // Hardcore 2x Metric Card
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surface)
                    .border(
                        1.dp,
                        if (raHardcoreActive || session.hardcoreUnlockedCount > 0) hardcoreColor.copy(alpha = 0.60f) else colors.line,
                        RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(hardcoreColor),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${stringResource(R.string.ra_mode_hardcore)} 2x",
                            fontFamily = SpaceGrotesk,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = hardcoreColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${session.hardcoreUnlockedCount}/${session.totalCount}",
                            fontFamily = WatermelonMono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(3.dp))
                    val hcPts = session.hardcoreEarnedPoints * 2
                    Text(
                        text = "${stringResource(R.string.unit_pts_fmt, hcPts)} (${session.hardcorePercent}%)",
                        fontFamily = WatermelonMono,
                        fontSize = 9.sp,
                        color = if (session.hardcoreUnlockedCount > 0) hardcoreColor else colors.text3,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(colors.surface3),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth((session.hardcorePercent / 100f).coerceIn(0f, 1f))
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(hardcoreColor),
                        )
                    }
                }
            }
        }
        Divider(color = colors.line)
    }
}

@Composable
internal fun BucketLabel(text: String) {
    val colors = watermelon
    Text(
        text = text.uppercase(),
        color = colors.text3,
        fontFamily = WatermelonMono,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 2.dp, top = 15.dp, bottom = 8.dp),
    )
}

@Composable
internal fun <T> ConsoleChipRow(
    options: List<T>,
    selected: T,
    onSelected: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = watermelon
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Text(
                text = label(option),
                color = if (isSelected) Color.White else colors.text3,
                fontFamily = WatermelonMono,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(13.dp))
                    .background(if (isSelected) colors.red else colors.surface2)
                    .clickable { onSelected(option) }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
internal fun MissableToggleChip(active: Boolean, onToggle: () -> Unit) {
    val colors = watermelon
    val gold = Color(0xFFFACC15)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (active) gold else colors.surface2)
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = if (active) Color.Black else gold,
            modifier = Modifier.size(11.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.ra_tab_missable),
            color = if (active) Color.Black else colors.text3,
            fontFamily = WatermelonMono,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            maxLines = 1,
        )
    }
}

