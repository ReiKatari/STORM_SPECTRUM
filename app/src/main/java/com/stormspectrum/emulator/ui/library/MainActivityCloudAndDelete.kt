package com.stormspectrum.emulator.ui.library

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.MutableState
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.data.RomDeleteResult
import com.stormspectrum.emulator.data.RomDeletionHelper
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.sgw.SgwDirectPlayManager
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal object MainActivityCloudAndDelete {

    fun deleteLocalRom(
        context: Context,
        scope: CoroutineScope,
        rom: RomEntry,
        romsState: MutableState<List<RomEntry>>,
        boxArtMap: MutableMap<String, String>,
        installedMetaState: MutableState<Map<String, SgwInstalledMeta>>,
        onShowTopToast: (String) -> Unit,
        onRecomputeUpdates: (List<RomEntry>) -> Unit,
    ) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                RomDeletionHelper.deleteLocalRom(context, rom)
            }
            when (res) {
                is RomDeleteResult.Deleted -> {
                    val remaining = SpectrumPrefs.getCachedRoms()
                    romsState.value = remaining
                    boxArtMap.remove(rom.uriString)
                    installedMetaState.value = SpectrumPrefs.getSgwInstalledMeta()
                    onRecomputeUpdates(remaining)
                    val title = rom.formattedTitle(SpectrumPrefs.coreConfigState.value.romDisplayNameMode == 1)
                    onShowTopToast(context.getString(R.string.rom_delete_success, title))
                }
                RomDeleteResult.PermissionDenied -> {
                    Toast.makeText(
                        context,
                        context.getString(R.string.rom_delete_permission_denied),
                        Toast.LENGTH_LONG,
                    ).show()
                }
                is RomDeleteResult.Failed -> {
                    Toast.makeText(
                        context,
                        context.getString(R.string.rom_delete_failed, res.reason),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
    }

    fun launchCloudSgwRom(
        context: Context,
        scope: CoroutineScope,
        rom: RomEntry,
        streamProgressState: MutableState<Triple<String, Long, Long>?>,
        streamStatusState: MutableState<String>,
        activeJobSetter: (Job?) -> Unit,
        isCancelled: () -> Boolean,
        onReadyToLaunch: (RomEntry) -> Unit,
    ) {
        val title = rom.formattedTitle(SpectrumPrefs.coreConfigState.value.romDisplayNameMode == 1)
        streamStatusState.value = context.getString(R.string.sgw_stream_preparing)
        streamProgressState.value = Triple(title, 0L, rom.sgwFileSizeBytes)
        val job = scope.launch {
            val res = SgwDirectPlayManager.streamAndPrepareRom(
                context = context,
                rom = rom,
                onProgress = { dl, total ->
                    streamStatusState.value = context.getString(R.string.sgw_stream_downloading)
                    streamProgressState.value = Triple(title, dl, total)
                },
                isCancelled = isCancelled,
            )
            streamProgressState.value = null
            activeJobSetter(null)
            res.onSuccess { playable ->
                onReadyToLaunch(rom.copy(stagedLocalPath = playable.absolutePath))
            }.onFailure { err ->
                if (!isCancelled()) {
                    Toast.makeText(
                        context,
                        err.message ?: context.getString(R.string.err_download_failed),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
        }
        activeJobSetter(job)
    }

    fun showAutoDismissTopToast(
        scope: CoroutineScope,
        state: MutableState<String?>,
        previousJob: Job?,
        message: String,
    ): Job {
        previousJob?.cancel()
        state.value = message
        return scope.launch {
            delay(2500L)
            state.value = null
        }
    }
}
