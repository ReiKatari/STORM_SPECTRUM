package com.stormspectrum.emulator.ui.library

import android.app.Activity
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.RomFilter
import com.stormspectrum.emulator.model.RomModFilter
import com.stormspectrum.emulator.model.RomModTagExtractor
import com.stormspectrum.emulator.model.RomSortMode
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import com.stormspectrum.emulator.sgw.SgwVersionMatcher
import com.stormspectrum.emulator.ui.common.StormDsDialogScaffold
import com.stormspectrum.emulator.ui.common.StormFolderPickerDialog
import com.stormspectrum.emulator.ui.common.StormPickerMode
import com.stormspectrum.emulator.ui.ra.RetroAchievementsAccountDialog
import com.stormspectrum.emulator.ui.theme.Manrope
import com.stormspectrum.emulator.ui.theme.SpaceGrotesk
import com.stormspectrum.emulator.ui.theme.watermelon
import com.stormspectrum.emulator.update.DualMirrorUpdateBundle
import com.stormspectrum.emulator.update.StormUpdateDialog
import com.stormspectrum.emulator.update.StormUpdateInfoDialog
import com.stormspectrum.emulator.update.StormUpdateInfoMode
import com.stormspectrum.emulator.update.StormUpdateMirrorClient
import com.stormspectrum.emulator.update.StormUpdateProgressDialog
import com.stormspectrum.emulator.update.StormUpdateSession
import com.stormspectrum.emulator.update.UpdateDownloadState

internal enum class MainTvPickerMode { NONE, ROM_FOLDER, SINGLE_ROM_FILE }

internal fun filterAndSortLibraryRoms(
    allRoms: List<RomEntry>,
    filter: RomFilter,
    modFilter: RomModFilter,
    sortMode: RomSortMode,
    sortAscending: Boolean,
    query: String,
    savesSet: Set<String>,
    raSet: Set<String>,
    installedMetaByUri: Map<String, SgwInstalledMeta>,
    useHeader: Boolean,
): List<RomEntry> {
    val q = query.trim().lowercase()
    return allRoms
        .filter { rom ->
            val matchesFilter = when (filter) {
                RomFilter.ALL -> true
                RomFilter.FAVORITES -> rom.isFavorite
                RomFilter.RECENTLY_PLAYED -> rom.lastPlayedEpochMs > 0L
                RomFilter.UNPLAYED -> rom.lastPlayedEpochMs == 0L && rom.totalPlaySeconds == 0L
                RomFilter.HAS_SAVES -> rom.uriString in savesSet
                RomFilter.ZX_SPECTRUM,
                RomFilter.PENTAGON,
                RomFilter.SCORPION,
                RomFilter.ATM_TURBO,
                RomFilter.ZX_SPECTRUM_NEXT,
                RomFilter.ZX80,
                RomFilter.ZX81,
                RomFilter.SINCLAIR_QL,
                RomFilter.SAM_COUPE,
                RomFilter.JUPITER_ACE -> filter.matchesRom(rom)
                RomFilter.RUS_TRANSLATIONS -> SgwVersionMatcher.hasTranslationMarker(rom.fileName) ||
                    installedMetaByUri[rom.uriString]?.isRussian == true ||
                    (rom.isCloudSgw && rom.sgwHasTranslation)
                RomFilter.RETRO_ACHIEVEMENTS -> rom.md5.lowercase() in raSet
            }
            val matchesMod = RomModTagExtractor.matchesModFilter(rom, modFilter)
            val matchesQuery = q.isEmpty() ||
                rom.displayTitle.lowercase().contains(q) ||
                rom.internalTitle.lowercase().contains(q) ||
                rom.fileName.lowercase().contains(q) ||
                rom.spectrumSystem.fullName.lowercase().contains(q)
            matchesFilter && matchesMod && matchesQuery
        }
        .let { list ->
            val sorted = when (sortMode) {
                RomSortMode.TITLE -> list.sortedBy { it.formattedTitle(useHeader).lowercase() }
                RomSortMode.RECENT -> list.sortedBy { it.lastPlayedEpochMs }
                RomSortMode.PLATFORM -> list.sortedWith(
                    compareBy({ it.systemId }, { it.formattedTitle(useHeader).lowercase() }),
                )
                RomSortMode.PLAY_TIME -> list.sortedBy { it.totalPlaySeconds }
            }
            if (sortAscending) sorted else sorted.asReversed()
        }
}

@Composable
internal fun MainLibraryOverlays(
    activity: Activity,
    coreCfg: SpectrumCoreConfig,
    pendingImportSave: Pair<RomEntry, Uri>?,
    onDismissImportSave: () -> Unit,
    onConfirmImportSave: (RomEntry, Uri) -> Unit,
    showMultiplayerDialog: Boolean,
    onDismissMultiplayer: () -> Unit,
    showRaAccountDialog: Boolean,
    onDismissRaAccount: () -> Unit,
    latestUpdateBundle: DualMirrorUpdateBundle?,
    showUpdateDialog: Boolean,
    onDismissUpdateDialog: () -> Unit,
    activeProgressVersion: String?,
    onActiveProgressVersionChange: (String?) -> Unit,
    sessionDownloadState: UpdateDownloadState,
    sessionBackgrounded: Boolean,
    updateInfoDialog: Pair<StormUpdateInfoMode, String?>?,
    onDismissUpdateInfo: () -> Unit,
    onRetryUpdateCheck: () -> Unit,
    tvPickerMode: MainTvPickerMode,
    onDismissTvPicker: () -> Unit,
    onTvSelectFolderUri: (Uri) -> Unit,
    onTvSelectSingleRomUri: (Uri) -> Unit,
    onLaunchSystemFolderPicker: () -> Unit,
    onLaunchSystemFilePicker: () -> Unit,
    sgwStreamState: Triple<String, Long, Long>? = null,
    sgwStreamStatus: String = "",
    onCancelSgwStream: () -> Unit = {},
) {
    sgwStreamState?.let { (streamTitle, dlBytes, totBytes) ->
        SgwStreamDownloadDialog(
            title = streamTitle,
            downloadedBytes = dlBytes,
            totalBytes = totBytes,
            statusText = sgwStreamStatus,
            onCancel = onCancelSgwStream,
        )
    }

    pendingImportSave?.let { (targetRom, importUri) ->
        val colors = watermelon
        val title = targetRom.formattedTitle(coreCfg.romDisplayNameMode == 1)
        StormDsDialogScaffold(
            onDismiss = onDismissImportSave,
            title = stringResource(R.string.rom_save_file_import_title),
            subtitle = title,
            icon = Icons.Filled.Save,
            maxWidth = 520.dp,
            maxHeightFraction = 0.85f,
            showBottomBackButton = true,
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.rom_save_file_import_message, title),
                    color = colors.text2,
                    fontFamily = Manrope,
                    fontSize = 13.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface2)
                            .clickable(onClick = onDismissImportSave)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.cancel), color = colors.text2, fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.red)
                            .clickable {
                                onDismissImportSave()
                                onConfirmImportSave(targetRom, importUri)
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(stringResource(R.string.ok), color = Color.White, fontFamily = SpaceGrotesk, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showMultiplayerDialog) {
        com.stormspectrum.emulator.ui.emulator.MultiplayerHubOverlay(
            onDismiss = onDismissMultiplayer,
        )
    }

    if (showRaAccountDialog) {
        RetroAchievementsAccountDialog(
            onDismiss = onDismissRaAccount,
        )
    }

    val showProgModal = activeProgressVersion != null &&
        !sessionBackgrounded &&
        sessionDownloadState !is UpdateDownloadState.Idle

    if (showProgModal) {
        StormUpdateProgressDialog(
            version = activeProgressVersion ?: latestUpdateBundle?.primary?.version.orEmpty(),
            downloadState = sessionDownloadState,
            onMoveToBackground = { StormUpdateSession.moveToBackground() },
            onCancelDownload = {
                StormUpdateSession.cancelDownload()
                onActiveProgressVersionChange(null)
            },
            onInstallApk = { apk ->
                StormUpdateMirrorClient.installApkWithPermissionCheck(activity, apk)
            },
        )
    } else if (showUpdateDialog && latestUpdateBundle != null) {
        val primaryRel = latestUpdateBundle.primary
        StormUpdateDialog(
            release = primaryRel,
            stormRelease = latestUpdateBundle.stormRelease,
            githubRelease = latestUpdateBundle.githubRelease,
            preferredSource = coreCfg.updateSourcePref,
            downloadState = sessionDownloadState,
            onStartDownload = { sel ->
                onActiveProgressVersionChange(sel.version)
                onDismissUpdateDialog()
                StormUpdateSession.startDownload(activity, latestUpdateBundle, sel)
            },
            onInstallApk = { apk ->
                StormUpdateMirrorClient.installApkWithPermissionCheck(activity, apk)
            },
            onSkipVersion = {
                SpectrumPrefs.setSkippedUpdateVersion(primaryRel.version)
                onDismissUpdateDialog()
            },
            onDismiss = onDismissUpdateDialog,
        )
    }

    updateInfoDialog?.let { (mode, msg) ->
        StormUpdateInfoDialog(
            mode = mode,
            message = msg,
            onRetry = if (mode == StormUpdateInfoMode.ERROR) {
                {
                    onDismissUpdateInfo()
                    onRetryUpdateCheck()
                }
            } else {
                null
            },
            onDismiss = onDismissUpdateInfo,
        )
    }

    when (tvPickerMode) {
        MainTvPickerMode.ROM_FOLDER -> StormFolderPickerDialog(
            mode = StormPickerMode.FOLDER,
            onSelectUri = onTvSelectFolderUri,
            onOpenSystemPicker = onLaunchSystemFolderPicker,
            onDismiss = onDismissTvPicker,
        )
        MainTvPickerMode.SINGLE_ROM_FILE -> StormFolderPickerDialog(
            mode = StormPickerMode.FILE,
            allowedExtensions = setOf(
                "tap", "tzx", "pzx", "z80", "sna", "szx", "rzx",
                "dsk", "trd", "scl", "fdi", "mgt", "nex", "snx",
                "o", "80", "p", "81", "p81", "t81", "ace",
                "sad", "sbt", "mdv", "zip", "7z", "rom", "bin",
            ),
            onSelectUri = onTvSelectSingleRomUri,
            onOpenSystemPicker = onLaunchSystemFilePicker,
            onDismiss = onDismissTvPicker,
        )
        MainTvPickerMode.NONE -> {}
    }
}
