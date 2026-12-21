package com.stormspectrum.emulator.sgw

import android.net.Uri
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.SpectrumSystem
import kotlinx.serialization.Serializable

enum class SgwPlatform(
    val platformId: Int,
    val label: String,
    val system: SpectrumSystem,
    val linkedGroup: String = "",
) {
    ZX_SPECTRUM(267, "Sinclair ZX Spectrum", SpectrumSystem.ZX_SPECTRUM, "zx_spectrum_family"),
    ZX_SPECTRUM_NEXT(369, "Sinclair ZX Spectrum Next", SpectrumSystem.ZX_SPECTRUM_NEXT, "zx_next"),
    PENTAGON(761, "Pentagon 128", SpectrumSystem.ZX_SPECTRUM, "zx_spectrum_family"),
    SCORPION(762, "Scorpion ZS-256", SpectrumSystem.ZX_SPECTRUM, "zx_spectrum_family"),
    ATM_TURBO(763, "ATM Turbo", SpectrumSystem.ZX_SPECTRUM, "zx_spectrum_family"),
    ZX80(268, "Sinclair ZX80", SpectrumSystem.ZX80, "zx80"),
    ZX81(269, "Sinclair ZX81", SpectrumSystem.ZX81, "zx81"),
    SINCLAIR_QL(266, "Sinclair QL", SpectrumSystem.SINCLAIR_QL, "sinclair_ql"),
    SAM_COUPE(730, "MGT SAM Coupe", SpectrumSystem.SAM_COUPE, "sam_coupe"),
    JUPITER_ACE(119, "Jupiter Ace", SpectrumSystem.JUPITER_ACE, "jupiter_ace");

    fun toSpectrumSystem(): SpectrumSystem = system

    fun matchesFilter(filterPlatform: SgwPlatform): Boolean =
        this == filterPlatform || (linkedGroup.isNotEmpty() && linkedGroup == filterPlatform.linkedGroup)

    companion object {
        fun fromPlatformId(id: Int): SgwPlatform? = entries.firstOrNull { it.platformId == id }
        fun fromSpectrumSystem(system: SpectrumSystem): SgwPlatform =
            entries.firstOrNull { it.system == system } ?: ZX_SPECTRUM
        fun fromNativeSystem(sysId: Int): SgwPlatform =
            fromSpectrumSystem(SpectrumSystem.fromSysId(sysId))
    }
}

enum class SgwSourceKind {
    MAIN_CATALOG,
    TRANSLATION,
}

enum class SgwEntryStatus {
    NOT_INSTALLED,
    INSTALLED,
    UPDATE_AVAILABLE,
}

data class SgwTranslationRelease(
    val id: Int,
    val gameId: Int,
    val version: String,
    val translatorTeam: String,
    val notes: String,
    val fileUrl: String,
    val fileSizeBytes: Long,
    val updatedAt: String,
    val translationType: String? = null,
    val progress: Int? = null,
    val fileName: String? = null,
    val md5: String? = null,
    val crc: String? = null,
    val chdSha1: String? = null,
)

data class SgwReleaseFingerprint(
    val releaseId: Int,
    val version: String,
    val fileSizeBytes: Long,
    val md5: String? = null,
    val crc: String? = null,
    val chdSha1: String? = null,
)

data class SgwGameEntry(
    val id: Int,
    val title: String,
    val normalizedTitle: String,
    val platform: SgwPlatform,
    val version: String,
    val releaseYear: Int?,
    val fileSizeBytes: Long,
    val coverUrl: String?,
    val downloadUrl: String,
    val fallbackDownloadUrl: String?,
    val sourceKind: SgwSourceKind,
    val hasTranslation: Boolean = false,
    val translatorTeam: String? = null,
    val translationReleaseId: Int? = null,
    val isStormTeam: Boolean = false,
    val regions: List<String> = emptyList(),
    val codeName: String? = null,
    val serialId: String? = null,
    val translationVersion: String? = null,
    val translationType: String? = null,
    val translationProgress: Int? = null,
    val translationNotes: String? = null,
    val fallbackDownloadUrls: List<String> = emptyList(),
    val md5: String? = null,
    val crc: String? = null,
    val fileName: String? = null,
    val gameVersion: String? = null,
    val chdSha1: String? = null,
    val releaseFingerprints: List<SgwReleaseFingerprint> = emptyList(),
) {
    val entryKey: String
        get() = "${platform.name}_${sourceKind.name}_${id}_${translationReleaseId ?: 0}"
}

data class SgwUpdateCandidate(
    val localRom: RomEntry,
    val localVersion: String?,
    val remoteEntry: SgwGameEntry,
    val updateReason: SgwUpdateReason,
)

enum class SgwUpdateReason {
    NEWER_VERSION,
    RUSSIAN_TRANSLATION_AVAILABLE,
    TRANSLATION_UPDATE,
}

data class SgwCatalogSnapshot(
    val gamesByPlatform: Map<SgwPlatform, List<SgwGameEntry>> = emptyMap(),
    val translations: List<SgwGameEntry> = emptyList(),
    val updates: List<SgwUpdateCandidate> = emptyList(),
    val fetchedAtEpochMs: Long = 0L,
    val errorMessage: String? = null,
) {
    val allMainGames: List<SgwGameEntry>
        get() = SgwPlatform.entries.flatMap { gamesByPlatform[it].orEmpty() }
}

data class SgwDownloadProgress(
    val entryId: Int,
    val title: String,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val statusText: String,
    val isCompleted: Boolean = false,
    val isError: Boolean = false,
)

data class SgwReplaceResult(
    val success: Boolean,
    val newRomUri: Uri? = null,
    val newFileName: String? = null,
    val migratedSavesCount: Int = 0,
    val migratedStatesCount: Int = 0,
    val errorMessage: String? = null,
    val httpStatusCode: Int? = null,
)

@Serializable
data class SgwInstalledMeta(
    val uriString: String = "",
    val gameId: Int = 0,
    val releaseId: Int = 0,
    val platform: SgwPlatform? = null,
    val version: String = "",
    val translationVersion: String? = null,
    val internalBuild: Int = 0,
    val md5: String? = null,
    val crc32: String? = null,
    val isRussian: Boolean = false,
    val isTranslated: Boolean = false,
    val isStormTeam: Boolean = false,
    val translatorTeam: String? = null,
    val fileName: String = "",
    val regions: List<String> = emptyList(),
    val installedAtEpochMs: Long = 0L,
)
