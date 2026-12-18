package com.stormspectrum.emulator.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.sgw.SgwPlatform
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import java.util.Locale

data class StormDropdownOption<T>(
    val key: T,
    val label: String,
    @DrawableRes val iconRes: Int? = null,
    val vectorIcon: ImageVector? = null,
    val countBadge: Int? = null,
)

@DrawableRes
fun SpectrumSystem.platformIconRes(): Int = when (this) {
    SpectrumSystem.ZX_SPECTRUM -> R.drawable.ic_plat_zx_spectrum
    SpectrumSystem.ZX_SPECTRUM_NEXT -> R.drawable.ic_plat_zx_spectrum_next
    SpectrumSystem.ZX80 -> R.drawable.ic_plat_zx80
    SpectrumSystem.ZX81 -> R.drawable.ic_plat_zx81
    SpectrumSystem.SINCLAIR_QL -> R.drawable.ic_plat_sinclair_ql
    SpectrumSystem.SAM_COUPE -> R.drawable.ic_plat_sam_coupe
    SpectrumSystem.JUPITER_ACE -> R.drawable.ic_plat_jupiter_ace
}

@DrawableRes
fun sgwPlatformIconRes(platform: SgwPlatform?): Int = when (platform) {
    null -> R.drawable.ic_plat_all
    SgwPlatform.ZX_SPECTRUM -> R.drawable.ic_plat_zx_spectrum
    SgwPlatform.ZX_SPECTRUM_NEXT -> R.drawable.ic_plat_zx_spectrum_next
    SgwPlatform.PENTAGON -> R.drawable.ic_plat_pentagon
    SgwPlatform.SCORPION -> R.drawable.ic_plat_scorpion
    SgwPlatform.ATM_TURBO -> R.drawable.ic_plat_atm_turbo
    SgwPlatform.ZX80 -> R.drawable.ic_plat_zx80
    SgwPlatform.ZX81 -> R.drawable.ic_plat_zx81
    SgwPlatform.SINCLAIR_QL -> R.drawable.ic_plat_sinclair_ql
    SgwPlatform.SAM_COUPE -> R.drawable.ic_plat_sam_coupe
    SgwPlatform.JUPITER_ACE -> R.drawable.ic_plat_jupiter_ace
}

@DrawableRes
fun sgwRegionIconRes(regionCode: String?): Int = when (regionCode?.trim()?.uppercase(Locale.ROOT)) {
    null, "", "ALL" -> R.drawable.ic_reg_all
    "US", "USA" -> R.drawable.ic_reg_usa
    "EU", "EUR", "EUROPE" -> R.drawable.ic_reg_eur
    "JP", "JPN", "JAPAN" -> R.drawable.ic_reg_jpn
    "WW", "WORLD", "WLD" -> R.drawable.ic_reg_ww
    "BR", "BRA", "BRAZIL" -> R.drawable.ic_reg_bra
    "KR", "KOR", "KOREA" -> R.drawable.ic_reg_kor
    else -> R.drawable.ic_reg_ww
}

@DrawableRes
fun sgwSourceIconRes(sourceKey: String?, teamName: String? = null): Int = when (sourceKey?.trim()?.uppercase(Locale.ROOT)) {
    null, "", "ALL" -> R.drawable.ic_src_all
    "STORM_TEAM", "STORM TEAM", "STORMTEAM" -> R.drawable.ic_src_storm_team
    "TRANSLATIONS", "TRANS" -> R.drawable.ic_cat_translations
    "INSTALLED" -> R.drawable.ic_src_installed
    else -> if (teamName?.contains("STORM", ignoreCase = true) == true) {
        R.drawable.ic_src_storm_team
    } else {
        R.drawable.ic_src_other_team
    }
}

/**
 * Reusable dropdown selector showing a 20.dp bespoke icon (`ic_plat_*.png` or vector) to the LEFT
 * of every platform/option label, optional count badge, and selected check mark.
 */
@Composable
fun <T> StormIconDropdown(
    selectedKey: T,
    options: List<StormDropdownOption<T>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    accentColor: Color = Color(AppThemeManager.getAccentColor()),
) = StormPlatformDropdown(
    options = options,
    selectedKey = selectedKey,
    onSelect = onSelect,
    modifier = modifier,
    highlighted = highlighted,
    accentColor = accentColor,
)

@Composable
fun <T> StormPlatformDropdown(
    options: List<StormDropdownOption<T>>,
    selectedKey: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    accentColor: Color = Color(AppThemeManager.getAccentColor()),
) {
    val colors = watermelon
    var expanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val selectedOption = remember(options, selectedKey) {
        options.firstOrNull { it.key == selectedKey } ?: options.firstOrNull()
    }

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
        else -> 1.dp
    }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(shape)
                .background(bgColor)
                .border(borderWidth, borderColor, shape)
                .hoverable(interactionSource = interactionSource)
                .clickable(interactionSource = interactionSource, indication = null) { expanded = true }
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            selectedOption?.iconRes?.let { iconRes ->
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
                Spacer(Modifier.width(8.dp))
            } ?: selectedOption?.vectorIcon?.let { vec ->
                Icon(
                    imageVector = vec,
                    contentDescription = null,
                    tint = if (highlighted) accentColor else colors.green,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
            }

            Text(
                text = selectedOption?.label ?: "",
                color = if (highlighted) accentColor else colors.text,
                fontFamily = SpaceGrotesk,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp),
            )

            selectedOption?.countBadge?.let { cnt ->
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.surface)
                        .border(0.8.dp, colors.line, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "$cnt",
                        color = if (highlighted) accentColor else colors.text2,
                        fontFamily = WatermelonMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = if (highlighted) accentColor else colors.text2,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = if (expanded) 180f else 0f },
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(colors.surface)
                .heightIn(max = 380.dp),
        ) {
            StormPopupImmersiveEffect()
            options.forEach { opt ->
                val isSelected = opt.key == selectedKey
                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onSelect(opt.key)
                    },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        opt.iconRes?.let { iconRes ->
                            Image(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                            Spacer(Modifier.width(9.dp))
                        } ?: opt.vectorIcon?.let { vec ->
                            Icon(
                                imageVector = vec,
                                contentDescription = null,
                                tint = if (isSelected) accentColor else colors.text2,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(9.dp))
                        }

                        Text(
                            text = opt.label,
                            color = if (isSelected) accentColor else colors.text,
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        )

                        opt.countBadge?.let { cnt ->
                            Text(
                                text = "($cnt)",
                                color = if (isSelected) accentColor else colors.text3,
                                fontFamily = WatermelonMono,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(end = if (isSelected) 6.dp else 0.dp),
                            )
                        }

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

@Composable
fun StormSystemDropdown(
    selectedSystem: SpectrumSystem,
    onSelectSystem: (SpectrumSystem) -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val options = SpectrumSystem.entries.map { sys ->
        StormDropdownOption(
            key = sys,
            label = sys.fullName,
            iconRes = sys.platformIconRes(),
        )
    }
    StormPlatformDropdown(
        options = options,
        selectedKey = selectedSystem,
        onSelect = onSelectSystem,
        modifier = modifier,
        highlighted = highlighted,
    )
}
