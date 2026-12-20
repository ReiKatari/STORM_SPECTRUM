package com.stormspectrum.emulator.ui.emulator.skin

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.BezelRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.ui.common.StormDropdownOption
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormDsSwitch
import com.stormspectrum.emulator.ui.common.WatermelonSwitch
import com.stormspectrum.emulator.ui.common.StormPlatformDropdown
import com.stormspectrum.emulator.ui.common.StormSystemDropdown
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.WatermelonMono
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.launch

enum class SkinFilterCategory(@StringRes val labelRes: Int) {
    ALL(R.string.skin_cat_all),
    STUDIO_BEZELS(R.string.skin_cat_studio_bezels),
    SHELLS_3D(R.string.skin_cat_3d_shells),
    CUSTOM_BEZEL(R.string.skin_cat_custom_bezel),
}

@Composable
fun UnifiedSkinBezelDialog(
    initialSystem: SpectrumSystem,
    onDismiss: () -> Unit,
) {
    ConsoleSkinPickerDialog(
        initialSystem = initialSystem,
        onDismiss = onDismiss,
        initialCategory = SkinFilterCategory.ALL,
    )
}

@Composable
fun BezelPickerDialog(
    initialSystem: SpectrumSystem,
    onDismiss: () -> Unit,
) {
    UnifiedSkinBezelDialog(
        initialSystem = initialSystem,
        onDismiss = onDismiss,
    )
}

@Composable
fun ConsoleSkinPickerDialog(
    initialSystem: SpectrumSystem,
    onDismiss: () -> Unit,
    initialCategory: SkinFilterCategory = SkinFilterCategory.ALL,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(initialSystem) }
    var activeCategory by remember { mutableStateOf(initialCategory) }
    var bezelRefreshTick by remember { mutableIntStateOf(0) }

    val coreCfg by SpectrumPrefs.coreConfigState
    val autoOrient by SpectrumPrefs.autoSkinBezelState
    val selectedKey = SpectrumPrefs.skinStates[activeTab] ?: SpectrumPrefs.defaultSkinFor(activeTab)
    val dimming = SpectrumPrefs.skinDimmingStates[activeTab] ?: 100
    val allSystemSkins = remember(activeTab) { SpectrumSkinId.forSystem(activeTab) }

    val filteredSkins = remember(allSystemSkins, activeCategory) {
        when (activeCategory) {
            SkinFilterCategory.ALL -> allSystemSkins
            SkinFilterCategory.STUDIO_BEZELS -> allSystemSkins.filter { it.isStudioBezel || it == SpectrumSkinId.NONE }
            SkinFilterCategory.SHELLS_3D -> allSystemSkins.filter { !it.isStudioBezel && it != SpectrumSkinId.CUSTOM_BEZEL }
            SkinFilterCategory.CUSTOM_BEZEL -> listOf(SpectrumSkinId.CUSTOM_BEZEL, SpectrumSkinId.NONE)
        }
    }

    val importLandscapeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val info = BezelRepository.importCustomBezel(context, activeTab, isLandscape = true, uri = uri)
                if (info != null) {
                    SpectrumPrefs.setSkinKey(activeTab, BezelRepository.CUSTOM_BEZEL_KEY)
                    SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = true) }
                    bezelRefreshTick++
                    Toast.makeText(
                        context,
                        context.getString(R.string.bezel_import_success_fmt, activeTab.label),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.bezel_import_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val importPortraitLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val info = BezelRepository.importCustomBezel(context, activeTab, isLandscape = false, uri = uri)
                if (info != null) {
                    SpectrumPrefs.setSkinKey(activeTab, BezelRepository.CUSTOM_BEZEL_KEY)
                    SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = true) }
                    bezelRefreshTick++
                    Toast.makeText(
                        context,
                        context.getString(R.string.bezel_import_success_fmt, activeTab.label),
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    Toast.makeText(context, context.getString(R.string.bezel_import_failed), Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val hasLandscapeCustom = remember(activeTab, bezelRefreshTick) {
        BezelRepository.getCustomBezelFile(context, activeTab, isLandscape = true) != null
    }
    val hasPortraitCustom = remember(activeTab, bezelRefreshTick) {
        BezelRepository.getCustomBezelFile(context, activeTab, isLandscape = false) != null
    }

    StormDsDialogScaffold(
        onDismiss = onDismiss,
        title = stringResource(R.string.skin_bezel_unified_title),
        subtitle = stringResource(R.string.skin_bezel_unified_desc),
        icon = Icons.Filled.Devices,
        fullScreen = true,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Master Console Shell / Bezel toggle
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (coreCfg.showConsoleSkin) colors.green.copy(alpha = 0.12f) else colors.surface2)
                            .border(
                                width = 1.dp,
                                color = if (coreCfg.showConsoleSkin) colors.green.copy(alpha = 0.6f) else colors.line,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable {
                                val next = !coreCfg.showConsoleSkin
                                SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = next) }
                            }
                            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.opt_show_console_skin),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.opt_show_console_skin_desc),
                                color = colors.text2,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                            )
                        }
                        StormDsSwitch(
                            checked = coreCfg.showConsoleSkin,
                            onCheckedChange = { enabled ->
                                SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = enabled) }
                            },
                        )
                    }

                    // Auto Portrait 3D Skin <-> Landscape Bezel switch
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (autoOrient) colors.green.copy(alpha = 0.12f) else colors.surface2)
                            .border(
                                width = 1.dp,
                                color = if (autoOrient) colors.green.copy(alpha = 0.6f) else colors.line,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable { SpectrumPrefs.setAutoSkinBezelOrientation(!autoOrient) }
                            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.auto_skin_bezel_title),
                                color = colors.text,
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.auto_skin_bezel_sub),
                                color = colors.text2,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.skin_bezel_auto_cascade_hint),
                                color = colors.text3,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                            )
                        }
                        WatermelonSwitch(
                            checked = autoOrient,
                            onCheckedChange = { SpectrumPrefs.setAutoSkinBezelOrientation(it) },
                        )
                    }

                    // Platform Dropdown (ic_plat_*.png on left) + Category Filter Dropdown
                    StormSystemDropdown(
                        selectedSystem = activeTab,
                        onSelectSystem = { activeTab = it },
                        highlighted = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    val catOptions = SkinFilterCategory.entries.map { cat ->
                        val catCount = when (cat) {
                            SkinFilterCategory.ALL -> allSystemSkins.size
                            SkinFilterCategory.STUDIO_BEZELS -> allSystemSkins.count { it.isStudioBezel || it == SpectrumSkinId.NONE }
                            SkinFilterCategory.SHELLS_3D -> allSystemSkins.count { !it.isStudioBezel && it != SpectrumSkinId.CUSTOM_BEZEL }
                            SkinFilterCategory.CUSTOM_BEZEL -> 2
                        }
                        StormDropdownOption(
                            key = cat,
                            label = stringResource(cat.labelRes),
                            vectorIcon = Icons.Filled.Category,
                            countBadge = catCount,
                        )
                    }
                    StormPlatformDropdown(
                        options = catOptions,
                        selectedKey = activeCategory,
                        onSelect = { activeCategory = it },
                        highlighted = activeCategory != SkinFilterCategory.ALL,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // Custom PNG/WebP Bezel Import & Reset Card
                    if (activeCategory == SkinFilterCategory.CUSTOM_BEZEL ||
                        selectedKey.equals(BezelRepository.CUSTOM_BEZEL_KEY, ignoreCase = true)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface2)
                                .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CustomBezelActionButton(
                                    label = stringResource(R.string.bezel_import_landscape),
                                    active = hasLandscapeCustom,
                                    accentColor = colors.green,
                                    borderColor = colors.line,
                                    bgColor = colors.surface3,
                                    textColor = colors.text,
                                    onClick = {
                                        importLandscapeLauncher.launch(arrayOf("image/png", "image/webp", "image/*"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                CustomBezelActionButton(
                                    label = stringResource(R.string.bezel_import_portrait),
                                    active = hasPortraitCustom,
                                    accentColor = colors.green,
                                    borderColor = colors.line,
                                    bgColor = colors.surface3,
                                    textColor = colors.text,
                                    onClick = {
                                        importPortraitLauncher.launch(arrayOf("image/png", "image/webp", "image/*"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                            if (hasLandscapeCustom || hasPortraitCustom) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surface3)
                                        .border(1.dp, colors.line, RoundedCornerShape(8.dp))
                                        .clickable {
                                            BezelRepository.clearAllCustomBezels(context, activeTab)
                                            bezelRefreshTick++
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.bezel_reset_done),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                        .padding(start = 10.dp, end = 10.dp, top = 7.dp, bottom = 7.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = null,
                                        tint = Color(0xFFEF4444),
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.bezel_reset_custom),
                                        color = Color(0xFFEF4444),
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }

                    // Brightness slider
                    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(stringResource(R.string.skin_brightness_fmt, activeTab.label), color = colors.text2, fontSize = 12.sp)
                            Text("$dimming%", color = colors.green, fontFamily = WatermelonMono, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Slider(
                            value = dimming.toFloat(),
                            onValueChange = { SpectrumPrefs.setSkinDimming(activeTab, it.toInt()) },
                            valueRange = 30f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.green,
                                activeTrackColor = colors.green,
                                inactiveTrackColor = colors.surface3,
                            ),
                        )
                    }
                }
            }

            items(filteredSkins, key = { "${activeTab.name}_${it.key}" }) { skin ->
                val isSelected = skin.key.equals(selectedKey, ignoreCase = true)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) colors.green.copy(alpha = 0.14f) else colors.surface2)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) colors.green else colors.line,
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable {
                            SpectrumPrefs.setSkinKey(activeTab, skin.key)
                            SpectrumPrefs.updateCoreConfig { it.copy(showConsoleSkin = skin != SpectrumSkinId.NONE) }
                        }
                        .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.85f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A0E17))
                            .border(0.8.dp, colors.line, RoundedCornerShape(10.dp)),
                    ) {
                        SkinMiniPreview(
                            system = activeTab,
                            skinId = skin,
                            dimming = dimming,
                            refreshKey = bezelRefreshTick,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(colors.green),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = skin.localizedLabel(context),
                        color = if (isSelected) colors.green else colors.text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        minLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = true,
                        lineHeight = 14.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomBezelActionButton(
    label: String,
    active: Boolean,
    accentColor: Color,
    borderColor: Color,
    bgColor: Color,
    textColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) accentColor.copy(alpha = 0.14f) else bgColor)
            .border(1.dp, if (active) accentColor else borderColor, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Icon(
            imageVector = if (active) Icons.Filled.Check else Icons.Filled.AddPhotoAlternate,
            contentDescription = null,
            tint = if (active) accentColor else textColor,
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            color = if (active) accentColor else textColor,
            fontFamily = SpaceGrotesk,
            fontSize = 11.sp,
            lineHeight = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            softWrap = true,
        )
    }
}

@Composable
private fun SkinMiniPreview(
    system: SpectrumSystem,
    skinId: SpectrumSkinId,
    dimming: Int,
    refreshKey: Int,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier) {
        val wPx = with(density) { maxWidth.toPx() }.toInt().coerceAtLeast(1)
        val hPx = with(density) { maxHeight.toPx() }.toInt().coerceAtLeast(1)
        val rect = remember(wPx, hPx, system, skinId, refreshKey) {
            computeGameViewportRect(wPx, hPx, system, skinId, 0, system.defaultWidth, system.defaultHeight)
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F2B46), Color(0xFF1D4E89), Color(0xFF38BDF8)),
                    startY = rect.top,
                    endY = rect.bottom,
                ),
                topLeft = Offset(rect.left, rect.top),
                size = Size(rect.width, rect.height),
            )
        }
        ConsoleSkinOverlayView(
            skinId = skinId,
            screenRect = rect,
            dimmingPercent = dimming,
            system = system,
            refreshKey = refreshKey,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
