package com.stormspectrum.emulator.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.stormspectrum.emulator.BuildConfig
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.vulkandriver.GraphicsTelemetry
import ru.stormgames.spectrum.NativeCore

import androidx.compose.material.icons.filled.BarChart

@Composable
internal fun SettingsAboutPageContent(
    cfg: SpectrumCoreConfig,
    dlg: SettingsDialogFlags,
    cleanAppVer: String,
    updateStatus: String?,
    gfxTelemetry: GraphicsTelemetry,
    vkSupported: Boolean,
    vkGpuName: String,
    librashaderReady: Boolean,
    rendererShort: String,
    onManualUpdateCheck: () -> Unit,
) {
    val context = LocalContext.current
    val cleanCoreVer = runCatching { NativeCore.version() }
        .getOrDefault(cleanAppVer)
        .trim()
        .removePrefix("v")
        .removePrefix("V")

    StormDsPreferenceCategory(stringResource(R.string.set_about_title))
    StormDsPreferenceCard(
        title = "STORM SPECTRUM",
        summary = stringResource(R.string.about_tagline),
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.about_version_title),
        summary = "$cleanAppVer (${BuildConfig.VERSION_CODE}) | Core $cleanCoreVer",
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.about_changelog_title),
        summary = stringResource(R.string.about_changelog_sub),
        icon = Icons.Filled.SystemUpdate,
        onClick = { dlg.showChangelogDialog = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.about_player_stats_title),
        summary = stringResource(R.string.about_player_stats_sub),
        icon = Icons.Filled.BarChart,
        onClick = {
            context.startActivity(com.stormspectrum.emulator.ui.stats.PlayerStatsActivity.createIntent(context))
        },
    )
    val aboutVkVer = gfxTelemetry.vulkanDeviceApi.ifBlank { gfxTelemetry.vulkanInstanceApi }.ifBlank { "1.0" }
    val aboutVkLine = if (vkSupported) {
        stringResource(R.string.vid_min_vk_fmt, aboutVkVer)
    } else {
        stringResource(R.string.vid_vk_not_supported)
    }
    val aboutGlLine = stringResource(R.string.vid_min_gles_fmt, gfxTelemetry.glesVersion)
    StormDsPreferenceCard(
        title = stringResource(R.string.about_device_info_title),
        summary = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) | ${SpectrumPrefs.detectedPrimaryAbi} | ${SpectrumPrefs.detectedTotalRamMb} MB",
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.about_graphics_api_title),
        summary = "${vkGpuName.ifBlank { rendererShort }} | $aboutGlLine | $aboutVkLine",
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.about_copy_diagnostics),
        summary = stringResource(R.string.about_copy_diagnostics_sub),
        onClick = {
            val diag = buildString {
                appendLine("App: STORM SPECTRUM $cleanAppVer (${BuildConfig.VERSION_CODE})")
                appendLine("Core: $cleanCoreVer")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
                appendLine("ABI: ${SpectrumPrefs.detectedPrimaryAbi}, RAM: ${SpectrumPrefs.detectedTotalRamMb} MB")
                appendLine("GPU: ${vkGpuName.ifBlank { "Unknown" }}")
                appendLine("OpenGL: ${gfxTelemetry.glesVersion} (min 3.0)")
                appendLine("Vulkan: ${if (vkSupported) "$aboutVkVer (min 1.0)" else "Not supported (min 1.0)"}")
                appendLine("Renderer: $rendererShort, Shaders: $librashaderReady")
            }.trim()
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("STORM SPECTRUM Diagnostics", diag))
            Toast.makeText(context, context.getString(R.string.about_diagnostics_copied), Toast.LENGTH_SHORT).show()
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.about_github_title),
        summary = "github.com/ReiKatari/STORM_SPECTRUM",
        onClick = {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/ReiKatari/STORM_SPECTRUM")))
            }
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.about_sgw_title),
        summary = stringResource(R.string.about_sgw_sub),
        onClick = {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://stormgamesworld.ru")))
            }
        },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.about_privacy_policy),
        summary = stringResource(R.string.about_privacy_policy_sub),
        onClick = {
            runCatching {
                context.startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/ReiKatari/STORM_SPECTRUM/blob/main/PRIVACY_POLICY.md"),
                    ),
                )
            }
        },
    )

    StormDsPreferenceCategory(stringResource(R.string.pref_cat_updates))
    val updateSourceLabel = when (cfg.updateSourcePref) {
        "storm" -> "STORM GAMES WORLD"
        "github" -> stringResource(R.string.update_source_github)
        else -> stringResource(R.string.update_source_auto)
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.update_check_now),
        summary = updateStatus ?: stringResource(R.string.check_updates_summary),
        onClick = onManualUpdateCheck,
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.update_auto_check),
        summary = stringResource(R.string.auto_check_updates_summary),
        checked = cfg.autoCheckUpdates,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(autoCheckUpdates = c) } },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.update_source_default),
        summary = updateSourceLabel,
        onClick = { dlg.showUpdateSourceChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.update_auto_games),
        summary = stringResource(R.string.auto_check_game_updates_sub),
        checked = cfg.autoCheckGameUpdates,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(autoCheckGameUpdates = c) } },
    )

    StormDsPreferenceCategory(stringResource(R.string.about_cat_credits))
    THIRD_PARTY_CREDITS.forEach { (libName, desc) ->
        StormDsPreferenceCard(
            title = libName,
            summary = desc,
            onClick = { dlg.showLicensesDialog = true },
        )
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.about_third_party_licenses),
        summary = stringResource(R.string.about_third_party_licenses_sub),
        onClick = { dlg.showLicensesDialog = true },
    )
}
