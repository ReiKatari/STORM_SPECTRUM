package com.stormspectrum.emulator.ui.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.AppOrientation
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.ui.common.StormChoiceOption
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormSettingsChoiceDialog
import com.stormspectrum.emulator.ui.theme.ACCENT_PRESETS
import com.stormspectrum.emulator.ui.theme.AppOrientationManager
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.Theme
import com.stormspectrum.emulator.ui.theme.watermelon
import ru.stormgames.spectrum.NativeCore


@Composable
internal fun SettingsAudioGeneralDialogs(
    cfg: SpectrumCoreConfig,
    cleanAppVer: String,
    dlg: SettingsDialogFlags,
) {
    val context = LocalContext.current
    val colors = watermelon
    if (dlg.showAudioLatencyChoice) {
        val latencies = listOf(6, 12, 16, 32, 48, 64)
        val selIdx = latencies.indexOf(cfg.audioLatencyMs).let { if (it >= 0) it else 3 }
        val opts = latencies.map { ms ->
            val title = when (ms) {
                6 -> stringResource(R.string.audio_latency_6ms)
                12 -> stringResource(R.string.audio_latency_12ms)
                else -> stringResource(R.string.aud_latency_ms_fmt, ms)
            }
            StormChoiceOption(title = title)
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.aud_latency_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.GraphicEq,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosenMs = latencies.getOrElse(idx) { 32 }
                SpectrumPrefs.updateCoreConfig { it.copy(audioLatency = idx, audioLatencyMs = chosenMs) }
            },
            onDismiss = { dlg.showAudioLatencyChoice = false },
        )
    }

    if (dlg.showAudioStereoPanoramaChoice) {
        val levels = (0..12).toList()
        val selIdx = cfg.audioStereoPanorama.coerceIn(0, 12)
        val opts = levels.map { lv ->
            StormChoiceOption(
                title = if (lv == 0) {
                    stringResource(R.string.audio_stereo_panorama_off)
                } else {
                    stringResource(R.string.audio_stereo_panorama_level, lv)
                },
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.audio_stereo_panorama_title),
            subtitle = stringResource(R.string.audio_stereo_panorama_desc),
            icon = Icons.Filled.GraphicEq,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                SpectrumPrefs.updateCoreConfig { it.copy(audioStereoPanorama = idx.coerceIn(0, 12)) }
            },
            onDismiss = { dlg.showAudioStereoPanoramaChoice = false },
        )
    }

    if (dlg.showAudioInterpChoice) {
        val interps = listOf(
            NativeCore.INTERP_NEAREST to R.string.aud_interp_nearest,
            NativeCore.INTERP_LINEAR to R.string.aud_interp_linear,
            NativeCore.INTERP_HERMITE to R.string.aud_interp_hermite,
        )
        val selIdx = interps.indexOfFirst { it.first == cfg.audioInterpMode }.coerceAtLeast(0)
        val opts = interps.map { (_, resId) -> StormChoiceOption(title = stringResource(resId)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.aud_interp_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Tune,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(audioInterpMode = interps[idx].first) } },
            onDismiss = { dlg.showAudioInterpChoice = false },
        )
    }

    if (dlg.showAudioHighpassChoice) {
        val hps = listOf(
            NativeCore.HIGHPASS_OFF to R.string.off_label,
            NativeCore.HIGHPASS_ACCURATE to R.string.aud_hp_accurate,
            NativeCore.HIGHPASS_REMOVE_DC to R.string.aud_hp_dc,
        )
        val selIdx = hps.indexOfFirst { it.first == cfg.audioHighpassMode }.coerceAtLeast(0)
        val opts = hps.map { (_, resId) -> StormChoiceOption(title = stringResource(resId)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.aud_highpass),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.GraphicEq,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(audioHighpassMode = hps[idx].first) } },
            onDismiss = { dlg.showAudioHighpassChoice = false },
        )
    }

    if (dlg.showAyStereoChoice) {
        val stereos = listOf(
            NativeCore.AY_STEREO_ABC to stringResource(R.string.ay_stereo_abc),
            NativeCore.AY_STEREO_ACB to stringResource(R.string.ay_stereo_acb),
            NativeCore.AY_STEREO_MONO to stringResource(R.string.ay_stereo_mono),
        )
        val selIdx = stereos.indexOfFirst { it.first == cfg.ayStereoMode }.coerceAtLeast(0)
        val opts = stereos.map { (_, label) -> StormChoiceOption(title = label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.opt_ay_stereo),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Tune,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(ayStereoMode = stereos[idx].first) } },
            onDismiss = { dlg.showAyStereoChoice = false },
        )
    }

    if (dlg.showPeriodicSaveChoice) {
        val intervalsSec = listOf(0, 60, 180, 300, 600, 900)
        val selIdx = intervalsSec.indexOf(cfg.autoSaveIntervalSec).let { if (it >= 0) it else 1 }
        val opts = intervalsSec.map { sec ->
            StormChoiceOption(
                title = if (sec == 0) stringResource(R.string.off_label) else stringResource(R.string.save_periodic_min_fmt, sec / 60),
            )
        }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.save_periodic_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Save,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(autoSaveIntervalSec = intervalsSec[idx]) } },
            onDismiss = { dlg.showPeriodicSaveChoice = false },
        )
    }

    if (dlg.showCardStyleChoice) {
        val styles = listOf(
            "3d_boxart" to R.string.card_style_3d,
            "glassmorphism" to R.string.card_style_glass,
            "flat_minimal" to R.string.card_style_minimal,
        )
        val selIdx = styles.indexOfFirst { it.first == AppThemeManager.cardStyleState.value }.coerceAtLeast(0)
        val opts = styles.map { (_, resId) -> StormChoiceOption(title = stringResource(resId)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.card_style_title),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Palette,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = styles.getOrElse(idx) { styles.first() }.first
                AppThemeManager.updateCardStyle(context, chosen)
                SpectrumPrefs.updateCoreConfig { it.copy(cardStyle = chosen) }
            },
            onDismiss = { dlg.showCardStyleChoice = false },
        )
    }

    if (dlg.showDisplayNameChoice) {
        val selIdx = cfg.romDisplayNameMode.coerceIn(0, 1)
        val opts = listOf(
            StormChoiceOption(title = stringResource(R.string.display_name_file)),
            StormChoiceOption(title = stringResource(R.string.display_name_header)),
        )
        StormSettingsChoiceDialog(
            title = stringResource(R.string.display_name_mode),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Folder,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx -> SpectrumPrefs.updateCoreConfig { it.copy(romDisplayNameMode = idx) } },
            onDismiss = { dlg.showDisplayNameChoice = false },
        )
    }

    if (dlg.showThemeChoice) {
        val themes = Theme.entries
        val selIdx = themes.indexOf(AppThemeManager.themeState.value).coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.theme_section),
            subtitle = themeOptionLabel(AppThemeManager.themeState.value),
            icon = Icons.Filled.Palette,
            options = themes.map { t ->
                StormChoiceOption(
                    title = t.displayName,
                    subtitle = t.localizedSubtitle(),
                )
            },
            selectedIndex = selIdx,
            onSelect = { idx ->
                themes.getOrNull(idx)?.let {
                    AppThemeManager.updateTheme(context, it)
                    com.stormspectrum.emulator.data.StormEcosystemProfileSync.writeProfile(context)
                }
            },
            onDismiss = { dlg.showThemeChoice = false },
        )
    }

    if (dlg.showAccentChoice) {
        val selIdx = ACCENT_PRESETS.indexOfFirst { it.key == AppThemeManager.accentColorState.value }.coerceAtLeast(0)
        StormSettingsChoiceDialog(
            title = stringResource(R.string.accent_section),
            subtitle = ACCENT_PRESETS[selIdx].localizedLabel(),
            icon = Icons.Filled.Palette,
            options = ACCENT_PRESETS.map { preset ->
                StormChoiceOption(
                    title = preset.localizedLabel(),
                    swatchColor = preset.previewColor,
                )
            },
            selectedIndex = selIdx,
            onSelect = { idx ->
                ACCENT_PRESETS.getOrNull(idx)?.let { preset ->
                    AppThemeManager.updateAccent(context, preset.key)
                    SpectrumPrefs.updateCoreConfig { it.copy(accentColorKey = preset.key) }
                    com.stormspectrum.emulator.data.StormEcosystemProfileSync.writeProfile(context)
                }
            },
            onDismiss = { dlg.showAccentChoice = false },
        )
    }

    if (dlg.showFastForwardModeChoice) {
        val opts = listOf(
            "toggle" to stringResource(R.string.ctrl_ff_toggle),
            "hold" to stringResource(R.string.ctrl_ff_hold),
        )
        val selIdx = if (cfg.fastForwardMode.equals("hold", ignoreCase = true)) 1 else 0
        StormSettingsChoiceDialog(
            title = stringResource(R.string.ctrl_ff_mode),
            subtitle = opts[selIdx].second,
            icon = Icons.Filled.Tune,
            options = opts.map { StormChoiceOption(title = it.second) },
            selectedIndex = selIdx,
            onSelect = { idx ->
                val mode = opts.getOrElse(idx) { opts.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(fastForwardMode = mode) }
            },
            onDismiss = { dlg.showFastForwardModeChoice = false },
        )
    }

    if (dlg.showLanguageChoice) {
        val langs = listOf(
            "system" to "\uD83C\uDF10 ${stringResource(R.string.lang_system)}",
            "en" to "\uD83C\uDDFA\uD83C\uDDF8 English",
            "ru" to "\uD83C\uDDF7\uD83C\uDDFA \u0420\u0443\u0441\u0441\u043a\u0438\u0439",
            "de" to "\uD83C\uDDE9\uD83C\uDDEA Deutsch",
            "fr" to "\uD83C\uDDEB\uD83C\uDDF7 Fran\u00e7ais",
            "es" to "\uD83C\uDDEA\uD83C\uDDF8 Espa\u00f1ol",
            "it" to "\uD83C\uDDEE\uD83C\uDDF9 Italiano",
            "pt-BR" to "\uD83C\uDDE7\uD83C\uDDF7 Portugu\u00eas (BR)",
            "id" to "\uD83C\uDDEE\uD83C\uDDE9 Bahasa Indonesia",
            "ja" to "\uD83C\uDDEF\uD83C\uDDF5 \u65e5\u672c\u8a9e",
            "zh-Hans" to "\uD83C\uDDE8\uD83C\uDDF3 \u7b80\u4f53\u4e2d\u6587",
            "ko" to "\uD83C\uDDF0\uD83C\uDDF7 \ud55c\uad6d\uc5b4",
            "hi" to "\uD83C\uDDEE\uD83C\uDDF3 \u0939\u093f\u0928\u094d\u0926\u0940",
        )
        val selIdx = langs.indexOfFirst { it.first == cfg.appLanguage }.coerceAtLeast(0)
        val opts = langs.map { (_, label) -> StormChoiceOption(title = label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.language_section),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.Language,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val tag = langs.getOrElse(idx) { langs.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(appLanguage = tag) }
                SpectrumPrefs.applyAppLanguage(tag)
                com.stormspectrum.emulator.data.StormEcosystemProfileSync.writeProfile(context)
            },
            onDismiss = { dlg.showLanguageChoice = false },
        )
    }

    if (dlg.showOrientationChoice) {
        val optsList = listOf(
            AppOrientation.AUTO to R.string.app_orientation_auto,
            AppOrientation.PORTRAIT to R.string.app_orientation_portrait,
            AppOrientation.LANDSCAPE to R.string.app_orientation_landscape,
        )
        val cur = AppOrientation.fromPrefValue(cfg.appOrientation)
        val selIdx = optsList.indexOfFirst { it.first == cur }.coerceAtLeast(0)
        val opts = optsList.map { (_, resId) -> StormChoiceOption(title = stringResource(resId)) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.orientation_section),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.AspectRatio,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                optsList.getOrNull(idx)?.first?.let { AppOrientationManager.applyAll(it) }
            },
            onDismiss = { dlg.showOrientationChoice = false },
        )
    }

    if (dlg.showUpdateSourceChoice) {
        val sources = listOf(
            "auto" to stringResource(R.string.update_source_auto),
            "storm" to "STORM GAMES WORLD",
            "github" to stringResource(R.string.update_source_github),
        )
        val selIdx = sources.indexOfFirst { it.first == cfg.updateSourcePref }.coerceAtLeast(0)
        val opts = sources.map { (_, label) -> StormChoiceOption(title = label) }
        StormSettingsChoiceDialog(
            title = stringResource(R.string.update_source_default),
            subtitle = opts[selIdx].title,
            icon = Icons.Filled.SystemUpdate,
            options = opts,
            selectedIndex = selIdx,
            onSelect = { idx ->
                val chosen = sources.getOrElse(idx) { sources.first() }.first
                SpectrumPrefs.updateCoreConfig { it.copy(updateSourcePref = chosen) }
            },
            onDismiss = { dlg.showUpdateSourceChoice = false },
        )
    }

    if (dlg.showResetAllConfirm) {
        StormDsDialogScaffold(
            onDismiss = { dlg.showResetAllConfirm = false },
            title = stringResource(R.string.reset_all_settings),
            icon = Icons.Filled.RestartAlt,
            iconTint = colors.red,
            maxWidth = 420.dp,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = stringResource(R.string.reset_all_settings_confirm),
                    color = colors.text2,
                    fontSize = 13.5.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                            .clickable { dlg.showResetAllConfirm = false },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.cancel), color = colors.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.red)
                            .clickable {
                                SpectrumPrefs.resetAllSettings(context)
                                AppThemeManager.updateTheme(context, Theme.STORM_NIGHT)
                                AppThemeManager.updateAccent(context, AppThemeManager.DEFAULT_ACCENT_KEY)
                                AppThemeManager.updateCardStyle(context, "3d_boxart")
                                dlg.showResetAllConfirm = false
                                Toast.makeText(context, context.getString(R.string.reset_all_done), Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.confirm), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    if (dlg.showLicensesDialog) {
        val onAccent = if (colors.green.luminance() > 0.5f) Color(0xFF0A0A0F) else Color.White
        StormDsDialogScaffold(
            onDismiss = { dlg.showLicensesDialog = false },
            title = stringResource(R.string.about_third_party_licenses),
            subtitle = "STORM SPECTRUM $cleanAppVer",
            icon = Icons.Filled.Info,
            maxWidth = 620.dp,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                THIRD_PARTY_CREDITS.forEach { (title, licenseText) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.surface2)
                            .border(1.dp, colors.line, RoundedCornerShape(11.dp))
                            .padding(12.dp),
                    ) {
                        Text(title, color = colors.text, fontFamily = SpaceGrotesk, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(3.dp))
                        Text(licenseText, color = colors.text2, fontFamily = Manrope, fontSize = 12.sp)
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.green)
                        .clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://github.com/ReiKatari/STORM_SPECTRUM/blob/main/THIRD_PARTY_LICENSES.md"),
                                    ),
                                )
                            }
                        }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.about_github_title),
                        color = onAccent,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
