package com.stormspectrum.emulator.ui.sgw

import androidx.compose.ui.graphics.Color
import com.stormspectrum.emulator.R
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.sgw.SgwCatalogSnapshot
import com.stormspectrum.emulator.sgw.SgwEntryStatus
import com.stormspectrum.emulator.sgw.SgwGameEntry
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import com.stormspectrum.emulator.sgw.SgwPlatform
import com.stormspectrum.emulator.sgw.SgwUpdateCandidate
import com.stormspectrum.emulator.sgw.SgwVersionMatcher
import com.stormspectrum.emulator.ui.common.StormPillPalette
import java.util.Locale

internal sealed interface SgwStatusFilter {
    data object All : SgwStatusFilter
    data object StormTeam : SgwStatusFilter
    data object Translations : SgwStatusFilter
    data object Installed : SgwStatusFilter
    data class Team(val teamName: String) : SgwStatusFilter
}

internal enum class SgwRegionFilter(val code: String?) {
    ALL(null),
    US("US"),
    EU("EU"),
    JP("JP"),
    WW("WW"),
    BR("BR"),
    KR("KR"),
    RU("RU"),
}

internal enum class SgwSortMode(val labelRes: Int) {
    NAME_ASC(R.string.sgw_sort_name_asc),
    NAME_DESC(R.string.sgw_sort_name_desc),
    UPDATES_FIRST(R.string.sgw_sort_updates_first),
    TRANSLATIONS_FIRST(R.string.sgw_sort_translations_first),
    SIZE_DESC(R.string.sgw_sort_size_desc),
    SIZE_ASC(R.string.sgw_sort_size_asc),
}

internal data class SgwDisplayItem(
    val key: String,
    val entry: SgwGameEntry,
    val installStatus: SgwEntryStatus,
    val updateCandidate: SgwUpdateCandidate?,
)

internal sealed interface SgwSegmentedTabItem {
    val key: String

    data object All : SgwSegmentedTabItem {
        override val key: String = "tab_all"
    }

    data class Platform(val platform: SgwPlatform) : SgwSegmentedTabItem {
        override val key: String = "tab_plat_${platform.name}"
    }

    data object Translations : SgwSegmentedTabItem {
        override val key: String = "tab_translations"
    }

    data object Updates : SgwSegmentedTabItem {
        override val key: String = "tab_updates"
    }
}

internal fun sgwPlatformPillColors(platform: SgwPlatform, pills: StormPillPalette): Pair<Color, Color> {
    return when (platform) {
        SgwPlatform.ZX_SPECTRUM -> pills.cyanBg to pills.cyanText
        SgwPlatform.ZX_SPECTRUM_NEXT -> pills.purpleBg to pills.purpleText
        SgwPlatform.PENTAGON -> pills.emeraldBg to pills.emeraldText
        SgwPlatform.SCORPION -> pills.amberBg to pills.amberText
        SgwPlatform.ATM_TURBO -> pills.blueBg to pills.blueText
        SgwPlatform.ZX80 -> pills.blueBg to pills.blueText
        SgwPlatform.ZX81 -> pills.cyanBg to pills.cyanText
        SgwPlatform.SINCLAIR_QL -> pills.purpleBg to pills.purpleText
        SgwPlatform.SAM_COUPE -> pills.emeraldBg to pills.emeraldText
        SgwPlatform.JUPITER_ACE -> pills.amberBg to pills.amberText
    }
}

internal fun buildSgwRawItemsForTab(
    snapshot: SgwCatalogSnapshot,
    selectedTab: SgwStoreTab,
    selectedPlatform: SgwPlatform?,
    installedRoms: List<RomEntry>,
    installedMetaByUri: Map<String, SgwInstalledMeta>,
): List<SgwDisplayItem> {
    return when (selectedTab) {
        SgwStoreTab.UPDATES -> {
            val baseUpdates = if (selectedPlatform == null) {
                snapshot.updates
            } else {
                snapshot.updates.filter { it.remoteEntry.platform == selectedPlatform }
            }
            baseUpdates
                .distinctBy { upd ->
                    val r = upd.remoteEntry
                    val tr = SgwVersionMatcher.isTranslatedCatalogEntry(r)
                    "${r.platform.name}|${if (r.id > 0) r.id else r.normalizedTitle}|$tr|${if (tr) r.translationReleaseId ?: 0 else 0}"
                }
                .map { upd ->
                    SgwDisplayItem(
                        key = "upd_${upd.remoteEntry.entryKey}",
                        entry = upd.remoteEntry,
                        installStatus = SgwEntryStatus.UPDATE_AVAILABLE,
                        updateCandidate = upd,
                    )
                }
        }
        else -> {
            val baseList = when (selectedTab) {
                SgwStoreTab.CATALOG -> if (selectedPlatform == null) snapshot.allMainGames else snapshot.gamesByPlatform[selectedPlatform].orEmpty()
                SgwStoreTab.TRANSLATIONS -> if (selectedPlatform == null) snapshot.translations else snapshot.translations.filter { it.platform == selectedPlatform }
                SgwStoreTab.UPDATES -> emptyList()
            }
            baseList.map { entry ->
                val upd = SgwVersionMatcher.findMatchingUpdate(entry, snapshot.updates)
                val st = SgwVersionMatcher.evaluateEntryStatus(entry, installedRoms, installedMetaByUri, snapshot.updates)
                SgwDisplayItem(
                    key = entry.entryKey,
                    entry = entry,
                    installStatus = st,
                    updateCandidate = upd,
                )
            }
        }
    }
}

internal fun filterAndSortSgwItems(
    rawItemsForTab: List<SgwDisplayItem>,
    query: String,
    statusFilter: SgwStatusFilter,
    regionFilter: SgwRegionFilter,
    sortMode: SgwSortMode,
): List<SgwDisplayItem> {
    val filtered = rawItemsForTab.filter { item ->
        val e = item.entry
        val queryOk = query.isBlank() ||
            e.title.lowercase(Locale.ROOT).contains(query) ||
            (e.translatorTeam?.lowercase(Locale.ROOT)?.contains(query) == true) ||
            (e.codeName?.lowercase(Locale.ROOT)?.contains(query) == true) ||
            (e.serialId?.lowercase(Locale.ROOT)?.contains(query) == true) ||
            e.regions.any { it.lowercase(Locale.ROOT).contains(query) }
        if (!queryOk) return@filter false

        val statusOk = when (statusFilter) {
            SgwStatusFilter.All -> true
            SgwStatusFilter.StormTeam -> e.isStormTeam
            SgwStatusFilter.Translations -> e.hasTranslation
            SgwStatusFilter.Installed -> item.installStatus == SgwEntryStatus.INSTALLED ||
                item.installStatus == SgwEntryStatus.UPDATE_AVAILABLE
            is SgwStatusFilter.Team -> !e.isStormTeam &&
                e.translatorTeam?.trim().equals(statusFilter.teamName, ignoreCase = true)
        }
        if (!statusOk) return@filter false

        when (val targetReg = regionFilter.code) {
            null -> true
            else -> SgwVersionMatcher.normalizeRegions(e.regions).any { it.equals(targetReg, ignoreCase = true) }
        }
    }

    return when (sortMode) {
        SgwSortMode.NAME_ASC -> filtered.sortedBy { it.entry.title.lowercase(Locale.ROOT) }
        SgwSortMode.NAME_DESC -> filtered.sortedByDescending { it.entry.title.lowercase(Locale.ROOT) }
        SgwSortMode.UPDATES_FIRST -> filtered.sortedWith(
            compareByDescending<SgwDisplayItem> { it.installStatus == SgwEntryStatus.UPDATE_AVAILABLE }
                .thenByDescending { it.installStatus == SgwEntryStatus.INSTALLED }
                .thenBy { it.entry.title.lowercase(Locale.ROOT) }
        )
        SgwSortMode.TRANSLATIONS_FIRST -> filtered.sortedWith(
            compareByDescending<SgwDisplayItem> { it.entry.isStormTeam }
                .thenByDescending { it.entry.hasTranslation }
                .thenBy { it.entry.title.lowercase(Locale.ROOT) }
        )
        SgwSortMode.SIZE_DESC -> filtered.sortedWith(
            compareByDescending<SgwDisplayItem> { it.entry.fileSizeBytes }
                .thenBy { it.entry.title.lowercase(Locale.ROOT) }
        )
        SgwSortMode.SIZE_ASC -> filtered.sortedWith(
            compareBy<SgwDisplayItem> {
                if (it.entry.fileSizeBytes > 0L) it.entry.fileSizeBytes else Long.MAX_VALUE
            }.thenBy { it.entry.title.lowercase(Locale.ROOT) }
        )
    }
}
