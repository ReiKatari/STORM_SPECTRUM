package com.stormspectrum.emulator.ui.library

import android.content.Context
import com.stormspectrum.emulator.data.BoxArtRepository
import com.stormspectrum.emulator.data.RetroAchievementsClient
import com.stormspectrum.emulator.data.RomRepository
import com.stormspectrum.emulator.data.SpectrumPrefs
import com.stormspectrum.emulator.model.RomEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

internal data class LibrarySavesSnapshot(
    val savedUris: Set<String>,
    val quickResumeHasSave: Boolean,
    val quickResumeTimestampMs: Long?,
)

internal suspend fun scanLibrarySavesAndQuickResume(
    context: Context,
    allRoms: List<RomEntry>,
    continuePlayingRoms: List<RomEntry>,
): LibrarySavesSnapshot = withContext(Dispatchers.IO) {
    val set = allRoms.filter { rom ->
        RomRepository.getSramFile(context, rom).exists() ||
            (0..10).any { slot -> RomRepository.getStateFile(context, rom, slot).exists() }
    }.mapTo(HashSet()) { it.uriString }

    val topRom = continuePlayingRoms.firstOrNull()
    var hasQuickSave = false
    var quickTs: Long? = null
    if (topRom != null) {
        val activeSlot = SpectrumPrefs.getActiveQuickSlot()
        val newest = listOf(
            RomRepository.getStateFile(context, topRom, 0),
            RomRepository.getStateFile(context, topRom, activeSlot),
        ).filter { it.isFile && it.length() > 0L }.maxByOrNull { it.lastModified() }
        if (newest != null) {
            hasQuickSave = true
            quickTs = newest.lastModified()
        } else {
            val sram = RomRepository.getSramFile(context, topRom)
            if (sram.isFile && sram.length() > 0L) {
                hasQuickSave = true
                quickTs = sram.lastModified()
            }
        }
    }
    LibrarySavesSnapshot(set, hasQuickSave, quickTs)
}

internal suspend fun preloadLibraryCovers(
    context: Context,
    roms: List<RomEntry>,
    useLibretro: Boolean,
    useRa: Boolean,
    onBatchCached: (Map<String, String>) -> Unit,
    onSingleFetched: (uriString: String, coverPath: String) -> Unit,
) {
    if (roms.isEmpty()) return
    val cached = withContext(Dispatchers.IO) {
        buildMap {
            for (rom in roms) {
                val path = BoxArtRepository.getCachedBoxArtPath(
                    context,
                    rom,
                    allowLibretro = useLibretro && !rom.isCloudSgw,
                    allowRa = useRa && !rom.isCloudSgw,
                )
                if (path != null) put(rom.uriString, path)
            }
        }
    }
    if (cached.isNotEmpty()) onBatchCached(cached)
    val missing = roms.filter { rom ->
        !cached.containsKey(rom.uriString) &&
            ((rom.isCloudSgw && !rom.sgwCoverUrl.isNullOrBlank()) || (!rom.isCloudSgw && (useLibretro || useRa)))
    }
    if (missing.isEmpty()) return
    val sem = Semaphore(4)
    coroutineScope {
        for (rom in missing) {
            launch(Dispatchers.IO) {
                sem.withPermit {
                    val fetched = if (rom.isCloudSgw && !rom.sgwCoverUrl.isNullOrBlank()) {
                        com.stormspectrum.emulator.sgw.SgwDirectPlayManager.resolveOrFetchCloudCover(context, rom)
                    } else {
                        BoxArtRepository.fetchOrGetBoxArt(
                            context = context,
                            rom = rom,
                            useLibretro = useLibretro,
                            useRa = useRa,
                            forceRefresh = false,
                        )
                    }
                    if (fetched != null) {
                        withContext(Dispatchers.Main) { onSingleFetched(rom.uriString, fetched) }
                    }
                }
            }
        }
    }
}

internal suspend fun verifyLibraryRaBadges(
    roms: List<RomEntry>,
    onInitialConfirmed: (Set<String>) -> Unit,
    onUpdatedConfirmed: (Set<String>) -> Unit,
) {
    val (initialConfirmed, toCheck) = withContext(Dispatchers.IO) {
        val cached = SpectrumPrefs.getCachedRaGameIds()
        val confirmed = HashSet<String>()
        for ((hash, id) in cached) {
            if (id > 0) confirmed.add(hash)
        }
        val missing = roms.map { it.md5.trim().lowercase() }
            .filter { it.length == 32 && !cached.containsKey(it) }
            .distinct()
        confirmed.toSet() to missing
    }
    onInitialConfirmed(initialConfirmed)
    if (toCheck.isEmpty()) return
    val sem = Semaphore(4)
    val newlyConfirmed = ConcurrentHashMap.newKeySet<String>()
    coroutineScope {
        toCheck.forEach { hash ->
            launch(Dispatchers.IO) {
                sem.withPermit {
                    if (RetroAchievementsClient.verifyRomHasAchievements(hash)) newlyConfirmed.add(hash)
                }
            }
        }
    }
    if (newlyConfirmed.isNotEmpty()) {
        onUpdatedConfirmed(initialConfirmed + newlyConfirmed)
    }
}
