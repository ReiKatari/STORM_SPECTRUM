package com.stormspectrum.emulator.vulkandriver

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.OutlinedButton
import androidx.compose.material.RadioButton
import androidx.compose.material.RadioButtonDefaults
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.ui.theme.WatermelonColors
import com.stormspectrum.emulator.ui.theme.watermelon


@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun InstalledDriversTabContent(
    profile: GpuDeviceProfile,
    installedDrivers: List<InstalledVulkanDriver>,
    activeDriverPath: String,
    isBusy: Boolean,
    onSelectSystem: () -> Unit,
    onSelectDriver: (InstalledVulkanDriver) -> Unit,
    onDeleteDriver: (InstalledVulkanDriver) -> Unit,
    onInstallStorm: () -> Unit,
    onImportZip: () -> Unit,
    onClearCache: () -> Unit,
) {
    val colors = watermelon
    val isSystemActive = activeDriverPath.isBlank() || !java.io.File(activeDriverPath).isFile
    val isSystemRecommended = !profile.isAdrenoTurnipCapable && !profile.isMalisx2Supported
    val stormInstalled = installedDrivers.any {
        it.sourceRepo == "storm_driver" || it.displayName.contains("STORM", ignoreCase = true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (profile.isAdrenoTurnipCapable) {
            item {
                StormQuickInstallCard(isInstalled = stormInstalled, isBusy = isBusy, onClick = onInstallStorm)
            }
        } else if (profile.isMalisx2Supported) {
            item {
                Malisx2CompatibilityCard(profile = profile)
            }
        } else {
            item {
                NonAdrenoCompatibilityCard(profile = profile)
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onSelectSystem() },
                shape = RoundedCornerShape(12.dp),
                backgroundColor = colors.surface,
                border = BorderStroke(
                    width = if (isSystemActive) 1.5.dp else 1.dp,
                    color = when {
                        isSystemActive -> colors.green
                        isSystemRecommended -> WatermelonColors.gold
                        else -> colors.line
                    },
                ),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = isSystemActive,
                        onClick = onSelectSystem,
                        colors = RadioButtonDefaults.colors(selectedColor = colors.green, unselectedColor = colors.text3),
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.vk_mgr_system_title),
                                color = colors.text,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (isSystemRecommended) {
                                Spacer(Modifier.width(6.dp))
                                TelemetryPill(
                                    text = stringResource(R.string.vk_mgr_recommended_badge),
                                    bg = WatermelonColors.gold.copy(alpha = 0.2f),
                                    fg = WatermelonColors.gold,
                                )
                            }
                        }
                        Text(stringResource(R.string.vk_mgr_system_sub), color = colors.text2, fontSize = 12.sp)
                    }
                    if (isSystemActive) {
                        TelemetryPill(stringResource(R.string.vk_mgr_active_badge), colors.greenDim, colors.green)
                    }
                }
            }
        }

        if (installedDrivers.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    backgroundColor = colors.surface,
                    border = BorderStroke(1.dp, colors.line),
                ) {
                    Text(stringResource(R.string.vk_mgr_no_installed), color = colors.text3, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
                }
            }
        } else {
            items(installedDrivers, key = { it.id }) { drv ->
                val isActive = activeDriverPath == drv.soPath
                val isCompatible = VulkanDriverRepository.isDriverCompatibleWithCurrentGpu(
                    driverName = "${drv.displayName} ${drv.soFileName}",
                    description = drv.description,
                    version = drv.driverVersion,
                    sourceRepo = drv.sourceRepo ?: drv.assetFileName,
                    profile = profile,
                )
                val sizeLabel = remember(drv.id, drv.driverDir) { VulkanDriverManager.computeInstalledDriverSize(drv) }
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onSelectDriver(drv) },
                    shape = RoundedCornerShape(12.dp),
                    backgroundColor = colors.surface,
                    border = BorderStroke(
                        if (isActive) 1.5.dp else 1.dp,
                        when {
                            isActive -> colors.green
                            !isCompatible -> WatermelonColors.gold.copy(alpha = 0.65f)
                            else -> colors.line
                        },
                    ),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = isActive,
                                onClick = { onSelectDriver(drv) },
                                colors = RadioButtonDefaults.colors(selectedColor = colors.green, unselectedColor = colors.text3),
                            )
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(drv.displayName, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                drv.description?.takeIf { it.isNotBlank() }?.let { desc ->
                                    Text(desc, color = colors.text2, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            IconButton(onClick = { onDeleteDriver(drv) }) {
                                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.vk_mgr_delete), tint = colors.red)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (isActive) {
                                TelemetryPill(stringResource(R.string.vk_mgr_active_badge), colors.greenDim, colors.green)
                            }
                            if (!isCompatible) {
                                TelemetryPill(stringResource(R.string.vk_mgr_incompatible_badge), colors.redGlow, colors.red)
                            }
                            TelemetryPill(drv.soFileName, colors.surface2, colors.text2)
                            sizeLabel?.let { TelemetryPill(it, colors.surface2, colors.text3) }
                            drv.driverVersion?.takeIf { it.isNotBlank() }?.let { ver ->
                                TelemetryPill(stringResource(R.string.vk_mgr_meta_version_fmt, ver), colors.surface3, colors.text2)
                            }
                            drv.author?.takeIf { it.isNotBlank() }?.let { auth ->
                                TelemetryPill(stringResource(R.string.vk_mgr_meta_author_fmt, auth), colors.surface3, colors.text3)
                            }
                        }
                    }
                }
            }
        }

        // Bottom dual action buttons: Import ZIP + Clear shader cache (1:1 STORM DS)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = onImportZip,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.line),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Filled.FileOpen, contentDescription = null, tint = colors.green, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.vk_mgr_import_zip), color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    enabled = !isBusy,
                    onClick = onClearCache,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, colors.line),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = colors.text2, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.vk_mgr_clear_cache), color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
internal fun Malisx2CompatibilityCard(profile: GpuDeviceProfile) {
    val colors = watermelon
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        backgroundColor = colors.surface,
        border = BorderStroke(1.5.dp, colors.green.copy(alpha = 0.75f)),
        elevation = 4.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = colors.green, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.vk_mgr_malisx2_title, profile.maliArchFamily.localizedName()),
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.vk_mgr_malisx2_desc),
                color = colors.text2,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
internal fun NonAdrenoCompatibilityCard(
    profile: GpuDeviceProfile,
    showEmptyReposNotice: Boolean = false,
) {
    val colors = watermelon
    val gpuLabel = profile.gpuDescription.ifBlank { profile.vendorFamily.localizedName() }
    val baseDescription = if (profile.vendorFamily == GpuVendorFamily.ARM_MALI) {
        stringResource(R.string.vk_mgr_non_adreno_mali_desc)
    } else {
        stringResource(R.string.vk_mgr_non_adreno_other_desc_fmt, gpuLabel)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        backgroundColor = colors.surface,
        border = BorderStroke(1.dp, WatermelonColors.gold.copy(alpha = 0.65f)),
        elevation = 3.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = WatermelonColors.gold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.vk_mgr_non_adreno_title_fmt, profile.vendorFamily.localizedName()),
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(text = baseDescription, color = colors.text2, fontSize = 12.sp, lineHeight = 17.sp)
            if (profile.hasPanfrostKernel) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.vk_mgr_non_adreno_panfrost),
                    color = colors.green,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (showEmptyReposNotice) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.vk_mgr_non_adreno_no_repos),
                    color = colors.text3,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

