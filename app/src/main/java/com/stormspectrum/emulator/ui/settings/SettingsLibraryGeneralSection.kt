package com.stormspectrum.emulator.ui.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.BoxArtRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.AppOrientation
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory
import com.stormspectrum.emulator.ui.common.StormDsSwitchPreferenceCard
import com.stormspectrum.emulator.ui.theme.ACCENT_PRESETS
import com.stormspectrum.emulator.ui.theme.AppThemeManager
import com.stormspectrum.emulator.ui.theme.watermelon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File


@Composable
internal fun SettingsLibraryPageContent(
    cfg: SpectrumCoreConfig,
    dlg: SettingsDialogFlags,
    cardStyleLabel: String,
    onAddRomFolder: () -> Unit,
) {
    val colors = watermelon
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val romFolders = SpectrumPrefs.romFoldersState.value
    StormDsPreferenceCategory(stringResource(R.string.rom_folders_section))
    if (romFolders.isNotEmpty()) {
        val internalStorageLabel = stringResource(R.string.set_storage_internal)
        val sdStorageLabel = stringResource(R.string.set_storage_sd)
        romFolders.forEach { uriStr ->
            val (folderTitle, folderSubtitle) = remember(uriStr, internalStorageLabel, sdStorageLabel) {
                formatSafFolderLabel(uriStr, internalStorageLabel, sdStorageLabel)
            }
            StormDsPreferenceCard(
                title = folderTitle,
                summary = folderSubtitle,
                trailing = {
                    IconButton(
                        onClick = {
                            runCatching {
                                context.contentResolver.releasePersistableUriPermission(
                                    Uri.parse(uriStr),
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                                )
                            }
                            SpectrumPrefs.removeRomFolder(uriStr)
                        },
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.remove_rom_folder),
                            tint = colors.red,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                },
            )
        }
    }
    StormDsPreferenceCard(
        title = stringResource(R.string.add_rom_folder),
        summary = if (romFolders.isEmpty()) {
            stringResource(R.string.rom_folders_empty)
        } else {
            stringResource(R.string.rom_folders_count_fmt, romFolders.size)
        },
        onClick = onAddRomFolder,
    )

    StormDsPreferenceCategory(stringResource(R.string.sgw_store_title))
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.sgw_direct_play_title),
        summary = stringResource(R.string.sgw_direct_play_sub),
        checked = cfg.sgwDirectPlayEnabled,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(sgwDirectPlayEnabled = c) } },
    )

    StormDsPreferenceCategory(stringResource(R.string.sec_covers))
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.toggle_libretro_covers),
        summary = stringResource(R.string.toggle_libretro_covers_sub),
        checked = cfg.showLibretroCovers,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showLibretroCovers = c) } },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.toggle_ra_covers),
        summary = stringResource(R.string.toggle_ra_covers_sub),
        checked = cfg.showRaCovers,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showRaCovers = c) } },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.clear_cover_cache),
        summary = stringResource(R.string.clear_cover_cache_sub),
        onClick = {
            scope.launch(Dispatchers.IO) {
                BoxArtRepository.clearAllCache(context)
                File(context.cacheDir, "active_roms").deleteRecursively()
                withContext(Dispatchers.Main) {
                    Toast.makeText(context, context.getString(R.string.cache_cleared), Toast.LENGTH_SHORT).show()
                }
            }
        },
    )

    StormDsPreferenceCategory(stringResource(R.string.sec_library_cards))
    StormDsPreferenceCard(
        title = stringResource(R.string.card_style_title),
        summary = cardStyleLabel,
        onClick = { dlg.showCardStyleChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.display_name_mode),
        summary = stringResource(if (cfg.romDisplayNameMode == 1) R.string.display_name_header else R.string.display_name_file),
        onClick = { dlg.showDisplayNameChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.toggle_platform_badge),
        checked = cfg.showPlatformBadge,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showPlatformBadge = c) } },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.toggle_region_badge),
        checked = cfg.showRegionBadge,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showRegionBadge = c) } },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.toggle_hw_badges),
        checked = cfg.showHardwareBadges,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showHardwareBadges = c) } },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.toggle_ra_badge),
        checked = cfg.showRaBadge,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showRaBadge = c) } },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.toggle_mod_badge),
        checked = cfg.showModBadge,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(showModBadge = c) } },
    )
}

@Composable
internal fun SettingsGeneralPageContent(
    cfg: SpectrumCoreConfig,
    dlg: SettingsDialogFlags,
    onExportBackup: () -> Unit,
) {
    val context = LocalContext.current
    val langDisplayOptions = listOf(
        Triple("system", "\uD83C\uDF10", stringResource(R.string.lang_system)),
        Triple("en", "\uD83C\uDDFA\uD83C\uDDF8", "English"),
        Triple("ru", "\uD83C\uDDF7\uD83C\uDDFA", "\u0420\u0443\u0441\u0441\u043a\u0438\u0439"),
        Triple("de", "\uD83C\uDDE9\uD83C\uDDEA", "Deutsch"),
        Triple("fr", "\uD83C\uDDEB\uD83C\uDDF7", "Fran\u00e7ais"),
        Triple("es", "\uD83C\uDDEA\uD83C\uDDF8", "Espa\u00f1ol"),
        Triple("it", "\uD83C\uDDEE\uD83C\uDDF9", "Italiano"),
        Triple("pt-BR", "\uD83C\uDDE7\uD83C\uDDF7", "Portugu\u00eas (BR)"),
        Triple("id", "\uD83C\uDDEE\uD83C\uDDE9", "Bahasa Indonesia"),
        Triple("ja", "\uD83C\uDDEF\uD83C\uDDF5", "\u65e5\u672c\u8a9e"),
        Triple("zh-Hans", "\uD83C\uDDE8\uD83C\uDDF3", "\u7b80\u4f53\u4e2d\u6587"),
        Triple("ko", "\uD83C\uDDF0\uD83C\uDDF7", "\ud55c\uad6d\uc5b4"),
        Triple("hi", "\uD83C\uDDEE\uD83C\uDDF3", "\u0939\u093f\u0928\u094d\u0926\u0940"),
    )
    val activeLangTriple = langDisplayOptions.firstOrNull { it.first == cfg.appLanguage }
        ?: langDisplayOptions.first()
    val currentOrientation = AppOrientation.fromPrefValue(cfg.appOrientation)
    val orientationLabel = stringResource(
        when (currentOrientation) {
            AppOrientation.PORTRAIT -> R.string.app_orientation_portrait
            AppOrientation.LANDSCAPE -> R.string.app_orientation_landscape
            AppOrientation.AUTO -> R.string.app_orientation_auto
        },
    )

    val activeAccent = ACCENT_PRESETS.firstOrNull { it.key == AppThemeManager.accentColorState.value }
        ?: ACCENT_PRESETS.first()
    StormDsPreferenceCategory(stringResource(R.string.gen_cat_appearance))
    StormDsPreferenceCard(
        title = stringResource(R.string.theme_section),
        summary = themeOptionLabel(AppThemeManager.themeState.value),
        onClick = { dlg.showThemeChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.accent_section),
        summary = activeAccent.localizedLabel(),
        onClick = { dlg.showAccentChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.orientation_section),
        summary = orientationLabel,
        onClick = { dlg.showOrientationChoice = true },
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.language_section),
        summary = "${activeLangTriple.second} ${activeLangTriple.third}",
        onClick = { dlg.showLanguageChoice = true },
    )
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.ecosystem_sync_title),
        summary = stringResource(R.string.ecosystem_sync_sub),
        checked = cfg.ecosystemSync,
        onCheckedChange = { c ->
            SpectrumPrefs.updateCoreConfig { it.copy(ecosystemSync = c) }
            if (c) {
                com.stormspectrum.emulator.data.StormEcosystemProfileSync.writeProfile(context)
            }
        },
    )

    StormDsPreferenceCategory(stringResource(R.string.gen_cat_pause))
    StormDsSwitchPreferenceCard(
        title = stringResource(R.string.pause_extended_menu),
        summary = stringResource(R.string.general_extended_pause_sub),
        checked = cfg.extendedPauseMenu,
        onCheckedChange = { c -> SpectrumPrefs.updateCoreConfig { it.copy(extendedPauseMenu = c) } },
    )

    StormDsPreferenceCategory(stringResource(R.string.gen_cat_backup))
    StormDsPreferenceCard(
        title = stringResource(R.string.export_backup),
        summary = stringResource(R.string.export_backup_sub),
        onClick = onExportBackup,
    )
    StormDsPreferenceCard(
        title = stringResource(R.string.reset_all_settings),
        summary = stringResource(R.string.reset_all_settings_sub),
        onClick = { dlg.showResetAllConfirm = true },
    )
}
