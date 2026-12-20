package com.stormspectrum.emulator.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCard
import com.stormspectrum.emulator.ui.common.StormDsPreferenceCategory

import androidx.compose.material.icons.filled.BarChart

@Composable
internal fun rememberSettingsSearchIndex(): List<SettingsSearchEntry> {
    val searchIndex = listOf(
        SettingsSearchEntry(stringResource(R.string.opt_profile_title), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.opt_system_model), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.sys_storm_compiler_mode), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Speed),
        SettingsSearchEntry(stringResource(R.string.opt_cpu_turbo), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Speed),
        SettingsSearchEntry(stringResource(R.string.sys_frame_skip), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.sys_run_ahead), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.opt_rewind_enabled), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.sys_rewind_buffer_title), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.tape_fast_load), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Album),
        SettingsSearchEntry(stringResource(R.string.bios_manager_section), stringResource(R.string.set_system_title), SettingsPage.SYSTEM, Icons.Filled.Memory),
        SettingsSearchEntry(stringResource(R.string.vid_renderer_title), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Tv),
        SettingsSearchEntry(stringResource(R.string.vk_mgr_title), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Tv),
        SettingsSearchEntry(stringResource(R.string.vid_scale), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.AspectRatio),
        SettingsSearchEntry(stringResource(R.string.opt_border_mode), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.AspectRatio),
        SettingsSearchEntry(stringResource(R.string.opt_palette_mode), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Palette),
        SettingsSearchEntry(stringResource(R.string.vid_aspect), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.AspectRatio),
        SettingsSearchEntry(stringResource(R.string.vid_builtin_filter), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Tune),
        SettingsSearchEntry(stringResource(R.string.vid_shaders), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Tune),
        SettingsSearchEntry(stringResource(R.string.vid_depth3d_mode_title), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.GridView),
        SettingsSearchEntry(stringResource(R.string.skin_bezel_unified_title), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Devices),
        SettingsSearchEntry(stringResource(R.string.tv_calibration_title), stringResource(R.string.set_video_title), SettingsPage.VIDEO, Icons.Filled.Tv),
        SettingsSearchEntry(stringResource(R.string.aud_enable), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.aud_master), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.aud_latency_title), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.audio_stereo_panorama_title), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.audio_ay_enabled), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.opt_ay_stereo), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.audio_turbosound), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.audio_covox), stringResource(R.string.set_audio_title), SettingsPage.AUDIO, Icons.Filled.GraphicEq),
        SettingsSearchEntry(stringResource(R.string.ctrl_gamepad), stringResource(R.string.set_controls_title), SettingsPage.GAMEPAD, Icons.Filled.Gamepad),
        SettingsSearchEntry(stringResource(R.string.opt_joystick_type), stringResource(R.string.set_controls_title), SettingsPage.CONTROLS, Icons.Filled.SportsEsports),
        SettingsSearchEntry(stringResource(R.string.right_stick_mode_title), stringResource(R.string.set_controls_title), SettingsPage.CONTROLS, Icons.Filled.Gamepad),
        SettingsSearchEntry(stringResource(R.string.ctrl_per_system_profile), stringResource(R.string.set_controls_title), SettingsPage.CONTROLS, Icons.Filled.Devices),
        SettingsSearchEntry(stringResource(R.string.save_auto_exit_title), stringResource(R.string.set_save_files), SettingsPage.SAVE_FILES, Icons.Filled.Save),
        SettingsSearchEntry(stringResource(R.string.set_ra_title), stringResource(R.string.cat_features_tools), SettingsPage.RETRO_ACHIEVEMENTS, Icons.Filled.EmojiEvents),
        SettingsSearchEntry(stringResource(R.string.rom_folders_section), stringResource(R.string.set_library_title), SettingsPage.LIBRARY, Icons.Filled.Folder),
        SettingsSearchEntry(stringResource(R.string.card_style_title), stringResource(R.string.set_library_title), SettingsPage.LIBRARY, Icons.Filled.Palette),
        SettingsSearchEntry(stringResource(R.string.theme_section), stringResource(R.string.set_general_title), SettingsPage.GENERAL, Icons.Filled.Palette),
        SettingsSearchEntry(stringResource(R.string.accent_section), stringResource(R.string.set_general_title), SettingsPage.GENERAL, Icons.Filled.Palette),
        SettingsSearchEntry(stringResource(R.string.language_section), stringResource(R.string.set_general_title), SettingsPage.GENERAL, Icons.Filled.Language),
        SettingsSearchEntry(stringResource(R.string.orientation_section), stringResource(R.string.set_general_title), SettingsPage.GENERAL, Icons.Filled.AspectRatio),
        SettingsSearchEntry(stringResource(R.string.update_check_now), stringResource(R.string.set_about_title), SettingsPage.ABOUT, Icons.Filled.Refresh),
        SettingsSearchEntry(stringResource(R.string.about_changelog_title), stringResource(R.string.set_about_title), SettingsPage.ABOUT, Icons.Filled.SystemUpdate),
        SettingsSearchEntry(stringResource(R.string.about_player_stats_title), stringResource(R.string.set_about_title), SettingsPage.ABOUT, Icons.Filled.BarChart),
        SettingsSearchEntry(stringResource(R.string.about_third_party_licenses), stringResource(R.string.set_about_title), SettingsPage.ABOUT, Icons.Filled.Info),
    )
    return searchIndex
}

@Composable
internal fun SettingsHomePageContent(
    isTabletTwoCol: Boolean,
    systemLiveSub: String,
    videoLiveSub: String,
    audioLiveSub: String,
    controlsLiveSub: String,
    saveFilesLiveSub: String,
    libraryLiveSub: String,
    generalLiveSub: String,
    aboutLiveSub: String,
    raLiveSub: String,
    onNavigateToPage: (SettingsPage) -> Unit,
    onOpenMultiplayer: () -> Unit,
) {
    val renderCategory: @Composable (
        title: String,
        items: List<Triple<ImageVector, String, Pair<String, () -> Unit>>>,
    ) -> Unit = { catTitle, items ->
        StormDsPreferenceCategory(catTitle)
        if (isTabletTwoCol) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                items.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        pair.forEach { (icon, title, subAndClick) ->
                            Box(modifier = Modifier.weight(1f)) {
                                StormDsPreferenceCard(
                                    title = title,
                                    summary = subAndClick.first,
                                    icon = icon,
                                    horizontalPadding = 0.dp,
                                    onClick = subAndClick.second,
                                )
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            items.forEach { (icon, title, subAndClick) ->
                StormDsPreferenceCard(
                    title = title,
                    summary = subAndClick.first,
                    icon = icon,
                    onClick = subAndClick.second,
                )
            }
        }
    }

    renderCategory(
        stringResource(R.string.cat_emulation_hardware),
        listOf(
            Triple(Icons.Filled.Memory, stringResource(R.string.set_system_title), systemLiveSub to { onNavigateToPage(SettingsPage.SYSTEM) }),
            Triple(Icons.Filled.Videocam, stringResource(R.string.set_video_title), videoLiveSub to { onNavigateToPage(SettingsPage.VIDEO) }),
            Triple(Icons.Filled.GraphicEq, stringResource(R.string.set_audio_title), audioLiveSub to { onNavigateToPage(SettingsPage.AUDIO) }),
            Triple(Icons.Filled.Gamepad, stringResource(R.string.set_controls_title), controlsLiveSub to { onNavigateToPage(SettingsPage.CONTROLS) }),
        ),
    )
    renderCategory(
        stringResource(R.string.cat_features_tools),
        listOf(
            Triple(Icons.Filled.EmojiEvents, stringResource(R.string.set_ra_title), raLiveSub to { onNavigateToPage(SettingsPage.RETRO_ACHIEVEMENTS) }),
            Triple(Icons.Rounded.Groups, stringResource(R.string.mp_title), stringResource(R.string.mp_settings_subtitle) to { onOpenMultiplayer() }),
        ),
    )
    renderCategory(
        stringResource(R.string.cat_library_saves),
        listOf(
            Triple(Icons.Filled.Folder, stringResource(R.string.set_library_title), libraryLiveSub to { onNavigateToPage(SettingsPage.LIBRARY) }),
            Triple(Icons.Filled.Save, stringResource(R.string.set_save_files), saveFilesLiveSub to { onNavigateToPage(SettingsPage.SAVE_FILES) }),
        ),
    )
    renderCategory(
        stringResource(R.string.cat_interface_info),
        listOf(
            Triple(Icons.Filled.Palette, stringResource(R.string.set_general_title), generalLiveSub to { onNavigateToPage(SettingsPage.GENERAL) }),
            Triple(Icons.Filled.Info, stringResource(R.string.set_about_title), aboutLiveSub to { onNavigateToPage(SettingsPage.ABOUT) }),
        ),
    )
}
