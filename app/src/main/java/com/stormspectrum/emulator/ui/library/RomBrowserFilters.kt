package com.stormspectrum.emulator.ui.library

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.RomFilter
import com.stormspectrum.emulator.model.RomModFilter
import com.stormspectrum.emulator.model.RomModFilterOption
import com.stormspectrum.emulator.model.RomModTagExtractor
import com.stormspectrum.emulator.ui.common.StormPopupImmersiveEffect
import com.stormspectrum.emulator.ui.common.stormTvFocusRing
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.watermelon

@Composable
internal fun WatermelonChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedBg: Color = watermelon.red,
    unselectedBorderColor: Color? = null,
    fontSize: TextUnit = 10.5.sp,
    cornerRadius: Dp = 20.dp,
    horizontalPadding: Dp = 13.dp,
    verticalPadding: Dp = 7.dp,
) {
    val colors = watermelon
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "chip_press",
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) selectedBg else colors.surface2,
        animationSpec = tween(160),
        label = "chip_bg",
    )
    val selectedTextColor = if (selectedBg.luminance() > 0.52f) Color(0xFF0A0A0F) else Color.White
    val textColor by animateColorAsState(
        targetValue = if (selected) selectedTextColor else colors.text2,
        animationSpec = tween(160),
        label = "chip_text",
    )
    val borderColor = when {
        isFocused -> Color(0xFF00E5FF)
        selected -> selectedBg
        unselectedBorderColor != null -> unselectedBorderColor
        else -> colors.line
    }

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clip(shape)
            .background(bgColor)
            .border(if (isFocused) 2.dp else 1.dp, borderColor, shape)
            .stormTvFocusRing(interactionSource, shape = shape, focusScale = 1.02f)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = textColor,
            fontFamily = SpaceGrotesk,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun FilterChipsRow(
    selected: RomFilter,
    onFilterSelected: (RomFilter) -> Unit,
    hasActiveModFilter: Boolean = false,
    modSelected: RomModFilter = RomModFilter.NONE,
    totalModCount: Int = 0,
    modOptions: List<RomModFilterOption> = emptyList(),
    onModFilterSelected: (RomModFilter) -> Unit = {},
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
) {
    val categoryItems = remember {
        listOf(
            RomFilter.ALL,
            RomFilter.FAVORITES,
            RomFilter.RECENTLY_PLAYED,
            RomFilter.UNPLAYED,
            RomFilter.HAS_SAVES,
            RomFilter.RUS_TRANSLATIONS,
            RomFilter.RETRO_ACHIEVEMENTS,
        )
    }
    val platformItems = remember {
        listOf(
            RomFilter.ZX_SPECTRUM,
            RomFilter.ZX_SPECTRUM_NEXT,
            RomFilter.PENTAGON,
            RomFilter.SCORPION,
            RomFilter.ATM_TURBO,
            RomFilter.ZX80,
            RomFilter.ZX81,
            RomFilter.SINCLAIR_QL,
            RomFilter.SAM_COUPE,
            RomFilter.JUPITER_ACE,
        )
    }

    @Composable
    fun categoryLabel(filter: RomFilter): String = when (filter) {
        RomFilter.ALL -> stringResource(R.string.rom_filter_all)
        RomFilter.FAVORITES -> stringResource(R.string.rom_filter_favorites)
        RomFilter.RECENTLY_PLAYED -> stringResource(R.string.library_filter_recent)
        RomFilter.UNPLAYED -> stringResource(R.string.library_filter_unplayed)
        RomFilter.HAS_SAVES -> stringResource(R.string.library_filter_has_saves)
        RomFilter.RUS_TRANSLATIONS -> stringResource(R.string.library_filter_rus)
        RomFilter.RETRO_ACHIEVEMENTS -> stringResource(R.string.library_filter_ra)
        else -> stringResource(R.string.rom_filter_all)
    }

    @Composable
    fun platformLabel(filter: RomFilter?): String = when (filter) {
        null -> "${stringResource(R.string.info_platform)}: ${stringResource(R.string.filter_all)}"
        RomFilter.ZX_SPECTRUM -> stringResource(R.string.plat_zx_spectrum)
        RomFilter.ZX_SPECTRUM_NEXT -> stringResource(R.string.plat_zx_spectrum_next)
        RomFilter.PENTAGON -> stringResource(R.string.plat_pentagon)
        RomFilter.SCORPION -> stringResource(R.string.plat_scorpion)
        RomFilter.ATM_TURBO -> stringResource(R.string.plat_atm_turbo)
        RomFilter.ZX80 -> stringResource(R.string.plat_zx80)
        RomFilter.ZX81 -> stringResource(R.string.plat_zx81)
        RomFilter.SINCLAIR_QL -> stringResource(R.string.plat_sinclair_ql)
        RomFilter.SAM_COUPE -> stringResource(R.string.plat_sam_coupe)
        RomFilter.JUPITER_ACE -> stringResource(R.string.plat_jupiter_ace)
        else -> "${stringResource(R.string.info_platform)}: ${stringResource(R.string.filter_all)}"
    }

    @DrawableRes
    fun categoryIcon(filter: RomFilter): Int = when (filter) {
        RomFilter.ALL -> R.drawable.ic_cat_all_games
        RomFilter.FAVORITES -> R.drawable.ic_cat_favorites
        RomFilter.RECENTLY_PLAYED -> R.drawable.ic_cat_recent
        RomFilter.UNPLAYED -> R.drawable.ic_cat_unplayed
        RomFilter.HAS_SAVES -> R.drawable.ic_cat_saves
        RomFilter.RUS_TRANSLATIONS -> R.drawable.ic_cat_translations
        RomFilter.RETRO_ACHIEVEMENTS -> R.drawable.ic_cat_achievements
        else -> R.drawable.ic_cat_all_games
    }

    @DrawableRes
    fun platformIcon(filter: RomFilter?): Int = when (filter) {
        null -> R.drawable.ic_plat_all
        RomFilter.ZX_SPECTRUM -> R.drawable.ic_plat_zx_spectrum
        RomFilter.ZX_SPECTRUM_NEXT -> R.drawable.ic_plat_zx_spectrum_next
        RomFilter.PENTAGON -> R.drawable.ic_plat_pentagon
        RomFilter.SCORPION -> R.drawable.ic_plat_scorpion
        RomFilter.ATM_TURBO -> R.drawable.ic_plat_atm_turbo
        RomFilter.ZX80 -> R.drawable.ic_plat_zx80
        RomFilter.ZX81 -> R.drawable.ic_plat_zx81
        RomFilter.SINCLAIR_QL -> R.drawable.ic_plat_sinclair_ql
        RomFilter.SAM_COUPE -> R.drawable.ic_plat_sam_coupe
        RomFilter.JUPITER_ACE -> R.drawable.ic_plat_jupiter_ace
        else -> R.drawable.ic_plat_all
    }

    val isPlatformSelected = selected in platformItems
    val activeCategory = if (selected in categoryItems) selected else RomFilter.ALL
    val activePlatform = if (isPlatformSelected) selected else null
    val categoryHighlighted = activeCategory != RomFilter.ALL || (!isPlatformSelected && !hasActiveModFilter)
    val platformHighlighted = isPlatformSelected
    val accentColor = Color(AppThemeManager.getAccentColor())
    val colors = watermelon

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StormFilterDropdownBox(
            label = categoryLabel(activeCategory),
            selectedIconRes = categoryIcon(activeCategory),
            highlighted = categoryHighlighted && activeCategory != RomFilter.ALL,
            accentColor = accentColor,
            options = categoryItems.map { Triple(it, categoryLabel(it), categoryIcon(it)) },
            selectedKey = activeCategory,
            onSelect = { onFilterSelected(it) },
            iconOnly = true,
            modifier = Modifier.weight(1f),
        )
        StormFilterDropdownBox(
            label = platformLabel(activePlatform),
            selectedIconRes = platformIcon(activePlatform),
            highlighted = platformHighlighted,
            accentColor = accentColor,
            options = listOf(Triple(null, platformLabel(null), R.drawable.ic_plat_all)) +
                platformItems.map { Triple(it, platformLabel(it), platformIcon(it)) },
            selectedKey = activePlatform,
            onSelect = { onFilterSelected(it ?: RomFilter.ALL) },
            iconOnly = true,
            modifier = Modifier.weight(1f),
        )
        if (modOptions.isNotEmpty()) {
            val allModsLabel = stringResource(R.string.rom_filter_mods_all)
            val modDropdownOptions = buildList {
                add(Triple<RomModFilter, String, Int>(RomModFilter.NONE, "$allModsLabel ($totalModCount)", R.drawable.ic_mod_all))
                modOptions.forEach { opt ->
                    add(Triple<RomModFilter, String, Int>(RomModFilter.SPECIFIC(opt.tag), "${opt.tag} (${opt.count})", modTagIconRes(opt.tag)))
                }
            }
            val activeModKey: RomModFilter = when (modSelected) {
                is RomModFilter.SPECIFIC -> modOptions.firstOrNull { it.tag.equals(modSelected.tag, ignoreCase = true) }?.let { RomModFilter.SPECIFIC(it.tag) } ?: RomModFilter.NONE
                else -> RomModFilter.NONE
            }
            val activeModTriple = modDropdownOptions.firstOrNull { it.first == activeModKey } ?: modDropdownOptions.first()
            StormFilterDropdownBox(
                label = activeModTriple.second,
                selectedIconRes = activeModTriple.third,
                highlighted = activeModKey != RomModFilter.NONE,
                accentColor = colors.green,
                options = modDropdownOptions,
                selectedKey = activeModKey,
                onSelect = { chosen -> if (chosen != modSelected) onModFilterSelected(chosen) },
                iconOnly = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun <T> StormFilterDropdownBox(
    label: String,
    @DrawableRes selectedIconRes: Int,
    highlighted: Boolean,
    accentColor: Color,
    options: List<Triple<T, String, Int>>,
    selectedKey: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    iconOnly: Boolean = false,
) {
    val colors = watermelon
    var expanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val shape = RoundedCornerShape(12.dp)
    val bgColor = when {
        highlighted -> accentColor.copy(alpha = if (colors.isDark) 0.16f else 0.14f)
        isHovered -> colors.surface3
        colors.isDark -> colors.surface2
        else -> colors.surface3
    }
    val borderColor = when {
        isFocused -> Color(0xFF00E5FF)
        isHovered -> Color(0x6600E5FF)
        highlighted -> accentColor
        else -> colors.line
    }
    val borderWidth = when {
        isFocused -> 2.dp
        isHovered -> 1.5.dp
        highlighted -> 1.25.dp
        else -> 0.85.dp
    }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(shape)
                .background(bgColor)
                .border(borderWidth, borderColor, shape)
                .hoverable(interactionSource = interactionSource)
                .clickable(interactionSource = interactionSource, indication = null) { expanded = true }
                .padding(horizontal = if (iconOnly) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (iconOnly) Arrangement.Center else Arrangement.SpaceBetween,
        ) {
            Image(
                painter = painterResource(selectedIconRes),
                contentDescription = if (iconOnly) label else null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(if (iconOnly) 24.dp else 20.dp),
            )
            if (iconOnly) {
                Spacer(Modifier.width(4.dp))
            } else {
                Spacer(Modifier.width(7.dp))
                Text(
                    text = label,
                    color = if (highlighted) accentColor else colors.text,
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 4.dp),
                )
            }
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = if (highlighted) accentColor else colors.text2,
                modifier = Modifier
                    .size(if (iconOnly) 16.dp else 18.dp)
                    .graphicsLayer { rotationZ = if (expanded) 180f else 0f },
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(colors.surface)
                .heightIn(max = 360.dp),
        ) {
            StormPopupImmersiveEffect()
            options.forEach { (key, optionLabel, optionIconRes) ->
                val isSelected = key == selectedKey
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onSelect(key)
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Image(
                            painter = painterResource(optionIconRes),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(
                            text = optionLabel,
                            color = if (isSelected) accentColor else colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}


@androidx.annotation.DrawableRes
internal fun modTagIconRes(tag: String?): Int {
    val norm = tag?.trim()?.uppercase(java.util.Locale.ROOT)?.replace(Regex("""[\s_\-]+"""), " ").orEmpty()
    if (norm.isEmpty()) return R.drawable.ic_mod_all
    val isMachine = Regex("""\bM\.?(?:\s|$)""").containsMatchIn(norm) || "MACHINE" in norm || "AUTO" in norm
    val isVoice = "VOICE" in norm || ("DUB" in norm && "UNDUB" !in norm)
    return when {
        "UNDUB" in norm -> R.drawable.ic_mod_undub
        "60FPS" in norm || "60 FPS" in norm || "WIDESCREEN" in norm || "16:9" in norm || "FPS" in norm -> R.drawable.ic_mod_60fps
        ("RUS" in norm || "RU " in norm || norm.endsWith(" RU")) && isVoice -> R.drawable.ic_mod_rus_voice
        ("ENG" in norm || "EN " in norm || norm.endsWith(" EN")) && isVoice -> R.drawable.ic_mod_eng_voice
        ("RUS" in norm || "RU " in norm || norm.endsWith(" RU")) && isMachine -> R.drawable.ic_mod_m_rus
        ("RUS" in norm || "RU " in norm || norm.endsWith(" RU")) -> R.drawable.ic_mod_rus
        ("ENG" in norm || "EN " in norm || norm.endsWith(" EN")) && isMachine -> R.drawable.ic_mod_m_eng
        ("ENG" in norm || "EN " in norm || norm.endsWith(" EN")) -> R.drawable.ic_mod_eng
        else -> R.drawable.ic_mod_other
    }
}

@Composable
internal fun ModFilterChipsRow(
    selected: RomModFilter,
    totalModCount: Int,
    options: List<RomModFilterOption>,
    onModFilterSelected: (RomModFilter) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 6.dp),
) {
    if (options.isEmpty()) return
    val colors = watermelon
    val allModsLabel = stringResource(R.string.rom_filter_mods_all)
    val dropdownOptions = buildList {
        add(Triple<RomModFilter, String, Int>(RomModFilter.NONE, "$allModsLabel ($totalModCount)", R.drawable.ic_mod_all))
        options.forEach { opt ->
            add(Triple<RomModFilter, String, Int>(RomModFilter.SPECIFIC(opt.tag), "${opt.tag} (${opt.count})", modTagIconRes(opt.tag)))
        }
    }
    val activeKey: RomModFilter = when (selected) {
        is RomModFilter.SPECIFIC -> options.firstOrNull { it.tag.equals(selected.tag, ignoreCase = true) }?.let { RomModFilter.SPECIFIC(it.tag) } ?: RomModFilter.NONE
        else -> RomModFilter.NONE
    }
    val activeTriple = dropdownOptions.firstOrNull { it.first == activeKey } ?: dropdownOptions.first()
    Row(
        modifier = modifier.fillMaxWidth().padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StormFilterDropdownBox(
            label = activeTriple.second,
            selectedIconRes = activeTriple.third,
            highlighted = activeKey != RomModFilter.NONE,
            accentColor = colors.green,
            options = dropdownOptions,
            selectedKey = activeKey,
            onSelect = { chosen -> if (chosen != selected) onModFilterSelected(chosen) },
            modifier = Modifier.fillMaxWidth(0.58f),
        )
    }
}
