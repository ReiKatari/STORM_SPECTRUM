package com.stormspectrum.emulator.data

import android.app.ActivityManager
import android.content.Context
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.documentfile.provider.DocumentFile
import android.provider.DocumentsContract
import android.net.Uri
import android.content.SharedPreferences
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.os.LocaleListCompat
import androidx.preference.PreferenceManager
import com.stormspectrum.emulator.model.AppOrientation
import com.stormspectrum.emulator.model.CheatItem
import com.stormspectrum.emulator.model.OrientationControlsLayout
import com.stormspectrum.emulator.model.OverlayLayoutPreset
import com.stormspectrum.emulator.model.PerGameSpectrumConfig
import com.stormspectrum.emulator.model.PhysicalAction
import com.stormspectrum.emulator.model.PlayStatsSnapshot
import com.stormspectrum.emulator.model.RomEntry
import com.stormspectrum.emulator.model.RomFilter
import com.stormspectrum.emulator.model.RomModFilter
import com.stormspectrum.emulator.model.RomSortMode
import com.stormspectrum.emulator.model.RomViewMode
import com.stormspectrum.emulator.model.SpectrumCoreConfig
import com.stormspectrum.emulator.model.SpectrumSystem
import com.stormspectrum.emulator.model.SystemOverlayProfile
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import com.stormspectrum.emulator.vulkandriver.InstalledVulkanDriver
import kotlinx.serialization.json.Json
import ru.stormgames.spectrum.NativeCore

object SpectrumPrefs {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private lateinit var prefs: SharedPreferences
    private val romCacheLock = Any()
    private val _cachedRomsFlow = MutableStateFlow<List<RomEntry>>(emptyList())
    val cachedRomsFlow: StateFlow<List<RomEntry>> = _cachedRomsFlow.asStateFlow()
    private val _sgwInstalledMetaFlow = MutableStateFlow<Map<String, SgwInstalledMeta>>(emptyMap())
    val sgwInstalledMetaFlow: StateFlow<Map<String, SgwInstalledMeta>> = _sgwInstalledMetaFlow.asStateFlow()

    val coreConfigState = mutableStateOf(SpectrumCoreConfig())
    val skinStates = mutableStateMapOf<SpectrumSystem, String>()
    val skinDimmingStates = mutableStateMapOf<SpectrumSystem, Int>()
    val overlayStates = mutableStateMapOf<SpectrumSystem, SystemOverlayProfile>()
    val romFoldersState = mutableStateOf<List<String>>(emptyList())
    val raHardcoreState = mutableStateOf(false)
    val installedVulkanDriversState = mutableStateOf<List<InstalledVulkanDriver>>(emptyList())
    val coverCacheGenState = mutableStateOf(0)
    private var romFoldersDirty: Boolean = false

    fun consumeRomFoldersDirty(): Boolean {
        val d = romFoldersDirty
        romFoldersDirty = false
        return d
    }

    var detectedTotalRamMb: Long = 4096L
        private set
    var detectedPrimaryAbi: String = "arm64-v8a"
        private set
    var isLowEndDevice: Boolean = false
        private set

    fun defaultSkinFor(system: SpectrumSystem): String = when (system) {
        SpectrumSystem.ZX_SPECTRUM -> "zx_48k_rubber"
        SpectrumSystem.ZX_SPECTRUM_NEXT -> "next_issue4_black"
        SpectrumSystem.ZX80 -> "zx80_wedge"
        SpectrumSystem.ZX81 -> "zx81_black"
        SpectrumSystem.SINCLAIR_QL -> "ql_corporate"
        SpectrumSystem.SAM_COUPE -> "sam_charcoal"
        SpectrumSystem.JUPITER_ACE -> "ace_ivory"
    }

    fun defaultOverlayFor(system: SpectrumSystem): SystemOverlayProfile {
        val portrait = OrientationControlsLayout.defaultPortrait(system)
        val landscape = OrientationControlsLayout.defaultLandscape(system)
        return when (system) {
            SpectrumSystem.SINCLAIR_QL -> SystemOverlayProfile(
                layoutVersion = 4,
                buttonStyle = "sinclair_black",
                shaderOverlay = NativeCore.FILTER_NEAREST,
                showKeyboardBtn = true,
                showTapeBtn = false,
                showDpad = true,
                showFire1Btn = true,
                showFire2Btn = true,
                separateFireButtons = true,
                showSpaceBtn = true,
                showEnterBtn = true,
                showRightStick = true,
                rightStickMode = com.stormspectrum.emulator.model.RightStickMode.MOUSE.id,
                showScreenshotBtn = true,
                portraitControls = portrait,
                landscapeControls = landscape,
            )
            SpectrumSystem.ZX_SPECTRUM_NEXT -> SystemOverlayProfile(
                layoutVersion = 4,
                buttonStyle = "next_cyan",
                shaderOverlay = NativeCore.FILTER_NEAREST,
                showKeyboardBtn = true,
                showTapeBtn = true,
                showJumpBtn = true,
                fireSpacingPercent = 155,
                showScreenshotBtn = true,
                portraitControls = portrait,
                landscapeControls = landscape,
            )
            SpectrumSystem.ZX80, SpectrumSystem.ZX81 -> SystemOverlayProfile(
                layoutVersion = 4,
                buttonStyle = "sinclair_black",
                shaderOverlay = NativeCore.FILTER_NEAREST,
                showKeyboardBtn = true,
                showTapeBtn = true,
                showFire2Btn = true,
                showScreenshotBtn = true,
                portraitControls = portrait,
                landscapeControls = landscape,
            )
            SpectrumSystem.SAM_COUPE -> SystemOverlayProfile(
                layoutVersion = 4,
                buttonStyle = "sam_violet",
                shaderOverlay = NativeCore.FILTER_NEAREST,
                showKeyboardBtn = true,
                showTapeBtn = false,
                showJumpBtn = true,
                showScreenshotBtn = true,
                portraitControls = portrait,
                landscapeControls = landscape,
            )
            SpectrumSystem.JUPITER_ACE -> SystemOverlayProfile(
                layoutVersion = 4,
                buttonStyle = "soviet_ivory",
                shaderOverlay = NativeCore.FILTER_NEAREST,
                showKeyboardBtn = true,
                showTapeBtn = true,
                showScreenshotBtn = true,
                portraitControls = portrait,
                landscapeControls = landscape,
            )
            SpectrumSystem.ZX_SPECTRUM -> SystemOverlayProfile(
                layoutVersion = 4,
                buttonStyle = "storm_neon",
                shaderOverlay = NativeCore.FILTER_NEAREST,
                showKeyboardBtn = true,
                showTapeBtn = true,
                showScreenshotBtn = true,
                portraitControls = portrait,
                landscapeControls = landscape,
            )
        }
    }

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        val appCtx = context.applicationContext
        prefs = PreferenceManager.getDefaultSharedPreferences(appCtx)

        detectDeviceCapabilities(appCtx)

        var loaded = loadCoreConfig()
        var configChanged = false
        val defaultBiosDir = StormSpectrumStorage.getBiosDir(appCtx)
        val currentBiosDir = loaded.biosDir.takeIf { it.isNotBlank() }?.let(::File)
        val targetBiosDir = if (currentBiosDir != null && (currentBiosDir.isDirectory || runCatching { currentBiosDir.mkdirs() }.getOrDefault(false))) {
            currentBiosDir
        } else {
            loaded = loaded.copy(biosDir = defaultBiosDir.absolutePath)
            configChanged = true
            defaultBiosDir
        }
        ensureEmbeddedBiosExtracted(appCtx, targetBiosDir)

        if (loaded.optimizationProfile < 0) {
            val autoProfile = if (isLowEndDevice) NativeCore.OPT_LITE else NativeCore.OPT_BALANCED
            loaded = if (autoProfile == NativeCore.OPT_LITE) {
                loaded.copy(
                    optimizationProfile = NativeCore.OPT_LITE,
                    rewindBufferMb = 4,
                    rewindInterval = 2,
                    audioInterpMode = NativeCore.INTERP_NEAREST,
                    runAheadFrames = 0,
                )
            } else {
                loaded.copy(optimizationProfile = NativeCore.OPT_BALANCED)
            }
            configChanged = true
        }
        if (configChanged) {
            prefs.edit().putString("core_config_json", json.encodeToString(loaded)).apply()
        }
        if (prefs.getInt("ui_cover_defaults_version", 0) < 1) {
            loaded = loaded.copy(showLibretroCovers = true)
            prefs.edit()
                .putString("core_config_json", json.encodeToString(loaded))
                .putInt("ui_cover_defaults_version", 1)
                .apply()
        }
        coreConfigState.value = loaded

        applyAppLanguage(loaded.appLanguage)

        for (sys in SpectrumSystem.entries) {
            val defSkin = defaultSkinFor(sys)
            skinStates[sys] = prefs.getString("skin_${sys.name.lowercase()}", defSkin) ?: defSkin
            skinDimmingStates[sys] = prefs.getInt("skin_dimming_${sys.name.lowercase()}", 100).coerceIn(30, 100)
            overlayStates[sys] = loadOverlayProfile(sys)
        }

        romFoldersState.value = loadRomFolders()
        raHardcoreState.value = prefs.getBoolean("ra_hardcore", false)
        installedVulkanDriversState.value = loadInstalledVulkanDrivers()
        _cachedRomsFlow.value = getCachedRoms()
        _sgwInstalledMetaFlow.value = getSgwInstalledMeta()
    }

    fun ensureEmbeddedBiosExtracted(context: Context, targetDir: File = StormSpectrumStorage.getBiosDir(context)) {
        runCatching {
            targetDir.mkdirs()
            fun copyAssetTree(assetRelDir: String, dstDir: File) {
                val entries = context.assets.list(assetRelDir) ?: return
                for (name in entries) {
                    val childRel = "$assetRelDir/$name"
                    val childDst = File(dstDir, name)
                    val subEntries = context.assets.list(childRel)
                    if (!subEntries.isNullOrEmpty()) {
                        childDst.mkdirs()
                        copyAssetTree(childRel, childDst)
                    } else if (!childDst.isFile || childDst.length() == 0L) {
                        childDst.parentFile?.mkdirs()
                        context.assets.open(childRel).use { input ->
                            FileOutputStream(childDst).use { output -> input.copyTo(output) }
                        }
                    }
                }
            }
            copyAssetTree("bios", targetDir)
        }
    }

    private fun detectDeviceCapabilities(context: Context) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        if (am != null) {
            am.getMemoryInfo(mi)
            detectedTotalRamMb = (mi.totalMem / (1024L * 1024L)).coerceAtLeast(512L)
        }
        detectedPrimaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
        val is32BitOnly = Build.SUPPORTED_64_BIT_ABIS.isEmpty()
        isLowEndDevice = is32BitOnly || detectedTotalRamMb < 3200L || (am?.isLowRamDevice == true)
    }

    val SUPPORTED_LANGUAGE_TAGS = setOf(
        "en", "ru", "de", "fr", "es", "it", "pt-BR", "ja", "zh-Hans", "ko", "hi",
    )

    fun normalizeLanguageTag(tag: String): String = when (tag.trim()) {
        "", "system" -> "system"
        "zh", "zh-CN", "zh_CN", "zh-Hans" -> "zh-Hans"
        "pt", "pt-BR", "pt_BR" -> "pt-BR"
        else -> {
            val trimmed = tag.trim()
            if (trimmed in SUPPORTED_LANGUAGE_TAGS) trimmed else "en"
        }
    }

    fun applyAppLanguage(tag: String) {
        val normalized = normalizeLanguageTag(tag)
        val locales = if (normalized == "system") {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(normalized)
        }
        if (AppCompatDelegate.getApplicationLocales() != locales) {
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }

    fun getAppOrientation(): AppOrientation {
        if (!::prefs.isInitialized) return AppOrientation.AUTO
        return AppOrientation.fromPrefValue(coreConfigState.value.appOrientation)
    }

    fun setAppOrientation(orientation: AppOrientation) {
        if (!::prefs.isInitialized) return
        updateCoreConfig { it.copy(appOrientation = orientation.prefValue) }
    }

    fun getEffectiveOptimizationProfile(): Int {
        val p = coreConfigState.value.optimizationProfile
        return if (p in 0..3) p else if (isLowEndDevice) NativeCore.OPT_LITE else NativeCore.OPT_BALANCED
    }

    private fun sanitizeCoreConfig(cfg: SpectrumCoreConfig): SpectrumCoreConfig {
        val sys = SpectrumSystem.fromSysId(cfg.activeSystem)
        val validSub = if (cfg.activeSubmodel == NativeCore.MODEL_AUTO || sys.submodels.any { it.id == cfg.activeSubmodel }) {
            cfg.activeSubmodel
        } else {
            sys.defaultSubmodel
        }
        val validStrength = when (cfg.depth3dStrength) {
            in 0..37 -> 25
            in 38..62 -> 50
            in 63..87 -> 75
            else -> 100
        }
        val resolvedProfile = if (cfg.compilerProfile.isNotBlank()) {
            NativeCore.normalizeCompilerProfile(cfg.compilerProfile)
        } else {
            NativeCore.jitModeToProfile(cfg.jitMode)
        }
        return cfg.copy(
            activeSystem = sys.sysId,
            activeSubmodel = validSub,
            jitMode = NativeCore.profileToJitMode(resolvedProfile),
            compilerProfile = resolvedProfile,
            borderMode = cfg.borderMode.coerceIn(0, 2),
            paletteMode = cfg.paletteMode.coerceIn(0, 5),
            ayStereoMode = cfg.ayStereoMode.coerceIn(0, 2),
            joystickType = cfg.joystickType.coerceIn(0, 5),
            resolutionScale = cfg.resolutionScale.coerceIn(1, 4),
            fsrQualityMode = cfg.fsrQualityMode.coerceIn(0, 5),
            fsrSharpness = cfg.fsrSharpness.coerceIn(0, 100),
            depth3dMode = cfg.depth3dMode.coerceIn(0, 3),
            depth3dStrength = validStrength,
            frameskip = cfg.frameskip.coerceIn(0, 4),
            audioLatency = cfg.audioLatency.coerceIn(0, 3),
            autoSaveIntervalSec = cfg.autoSaveIntervalSec.coerceIn(15, 600),
            appLanguage = normalizeLanguageTag(cfg.appLanguage),
            cardStyle = cfg.cardStyle.takeIf { it in setOf("3d_boxart", "glassmorphism", "flat_minimal") } ?: "3d_boxart",
            accentColorKey = cfg.accentColorKey.ifBlank { "storm_green" },
        )
    }

    private fun loadCoreConfig(): SpectrumCoreConfig {
        val raw = prefs.getString("core_config_json", null)
        if (!raw.isNullOrBlank()) {
            runCatching {
                val parsed = json.decodeFromString<SpectrumCoreConfig>(raw)
                // Backward-compatible migration: if compilerProfile wasn't stored in legacy JSON, derive from jitMode
                return sanitizeCoreConfig(parsed)
            }
        }
        return SpectrumCoreConfig(
            jitMode = NativeCore.JIT_AUTO,
            compilerProfile = NativeCore.COMPILER_PROFILE_AUTO,
        )
    }

    fun updateCoreConfig(transform: (SpectrumCoreConfig) -> SpectrumCoreConfig) {
        val next = sanitizeCoreConfig(transform(coreConfigState.value))
        coreConfigState.value = next
        if (::prefs.isInitialized) {
            prefs.edit().putString("core_config_json", json.encodeToString(next)).apply()
        }
    }

    fun getSkinKey(system: SpectrumSystem): String =
        skinStates[system] ?: defaultSkinFor(system)

    fun setSkinKey(system: SpectrumSystem, key: String) {
        skinStates[system] = key
        if (::prefs.isInitialized) {
            prefs.edit().putString("skin_${system.name.lowercase()}", key).apply()
        }
    }

    fun getSkinDimming(system: SpectrumSystem): Int =
        skinDimmingStates[system] ?: 100

    fun setSkinDimming(system: SpectrumSystem, percent: Int) {
        val clamped = percent.coerceIn(30, 100)
        skinDimmingStates[system] = clamped
        if (::prefs.isInitialized) {
            prefs.edit().putInt("skin_dimming_${system.name.lowercase()}", clamped).apply()
        }
    }

    private fun overlayPrefKey(system: SpectrumSystem): String =
        "overlay_profile_${system.name.lowercase()}_v1"

    private fun loadOverlayProfile(system: SpectrumSystem): SystemOverlayProfile {
        val raw = prefs.getString(overlayPrefKey(system), null)
        if (!raw.isNullOrBlank()) {
            val decoded = runCatching { json.decodeFromString<SystemOverlayProfile>(raw) }.getOrNull()
            if (decoded != null) {
                if (decoded.layoutVersion < 4) {
                    val isCustomPreset = decoded.layoutPreset.equals(OverlayLayoutPreset.CUSTOM.key, ignoreCase = true)
                    val migratedShader = if (decoded.shaderOverlay == NativeCore.FILTER_CRT_SCANLINES) {
                        NativeCore.FILTER_SHARP_BILINEAR
                    } else {
                        decoded.shaderOverlay
                    }
                    val tailDef = defaultOverlayFor(system)
                    val migrated = if (!isCustomPreset) {
                        decoded.copy(
                            layoutVersion = 4,
                            shaderOverlay = migratedShader,
                            showScreenshotBtn = true,
                            showTapeBtn = tailDef.showTapeBtn,
                            showRightStick = if (system == SpectrumSystem.SINCLAIR_QL) true else decoded.showRightStick,
                            rightStickMode = if (system == SpectrumSystem.SINCLAIR_QL) tailDef.rightStickMode else decoded.rightStickMode,
                            separateFireButtons = if (system == SpectrumSystem.SINCLAIR_QL) true else decoded.separateFireButtons,
                            showJumpBtn = if (system == SpectrumSystem.ZX_SPECTRUM_NEXT || system == SpectrumSystem.SAM_COUPE) true else decoded.showJumpBtn,
                            portraitControls = OrientationControlsLayout.defaultPortrait(system),
                            landscapeControls = OrientationControlsLayout.defaultLandscape(system),
                        )
                    } else {
                        decoded.copy(
                            layoutVersion = 4,
                            shaderOverlay = migratedShader,
                            showScreenshotBtn = true,
                        )
                    }
                    prefs.edit().putString(overlayPrefKey(system), json.encodeToString(migrated)).apply()
                    return migrated
                }
                return decoded
            }
        }
        return defaultOverlayFor(system)
    }

    fun getOverlayProfile(system: SpectrumSystem): SystemOverlayProfile =
        overlayStates[system] ?: defaultOverlayFor(system)

    fun saveOverlayProfile(system: SpectrumSystem, profile: SystemOverlayProfile) {
        overlayStates[system] = profile
        if (::prefs.isInitialized) {
            prefs.edit().putString(overlayPrefKey(system), json.encodeToString(profile)).apply()
        }
    }

    fun updateOverlayProfile(system: SpectrumSystem, transform: (SystemOverlayProfile) -> SystemOverlayProfile) {
        val next = transform(getOverlayProfile(system))
        saveOverlayProfile(system, next)
    }

    private fun loadRomFolders(): List<String> {
        val raw = prefs.getString("rom_folder_uris_json", null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching { json.decodeFromString<List<String>>(raw) }.getOrNull()
            if (parsed != null) {
                return parsed.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            }
        }
        return emptyList()
    }

    private fun saveRomFolders(list: List<String>) {
        val clean = list.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        prefs.edit()
            .putString("rom_folder_uris_json", json.encodeToString(clean))
            .apply()
    }

    fun getRomFolders(): Set<String> = romFoldersState.value.toSet()
    fun getRomFoldersList(): List<String> = romFoldersState.value

    fun addRomFolder(uriString: String) {
        val trimmed = uriString.trim()
        if (trimmed.isBlank()) return
        val current = romFoldersState.value
        if (trimmed in current) return
        val next = current + trimmed
        saveRomFolders(next)
        romFoldersState.value = next
        romFoldersDirty = true
    }

    fun removeRomFolder(uriString: String) {
        val current = romFoldersState.value
        if (uriString !in current) return
        val next = current.filterNot { it == uriString }
        saveRomFolders(next)
        romFoldersState.value = next
        romFoldersDirty = true
    }

    fun getCachedRoms(): List<RomEntry> {
        if (!::prefs.isInitialized) return emptyList()
        synchronized(romCacheLock) {
            val raw = prefs.getString("cached_roms_json", null) ?: return emptyList()
            return runCatching { json.decodeFromString<List<RomEntry>>(raw) }.getOrDefault(emptyList())
        }
    }

    fun saveCachedRoms(roms: List<RomEntry>) {
        if (!::prefs.isInitialized) return
        synchronized(romCacheLock) {
            prefs.edit().putString("cached_roms_json", json.encodeToString(roms)).apply()
            _cachedRomsFlow.value = roms
        }
    }

    fun pruneMissingCachedRoms(context: Context): List<RomEntry> {
        if (!::prefs.isInitialized) return emptyList()
        val cached = getCachedRoms()
        val meta = getSgwInstalledMeta()
        val existingRoms = cached.filter { doesRomExistOnDisk(context, it.uriString) }
        if (existingRoms.size != cached.size) {
            saveCachedRoms(existingRoms)
        }
        val existingUris = existingRoms.mapTo(HashSet(existingRoms.size)) { it.uriString }
        val staleMetaKeys = meta.keys.filter { key ->
            key !in existingUris && !doesRomExistOnDisk(context, key)
        }
        if (staleMetaKeys.isNotEmpty()) {
            val cleaned = meta.toMutableMap()
            staleMetaKeys.forEach { cleaned.remove(it) }
            saveSgwInstalledMetaMap(cleaned)
        }
        return existingRoms
    }

    private fun doesRomExistOnDisk(context: Context, uriStr: String): Boolean {
        if (uriStr.isBlank()) return false
        val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: return false
        val scheme = uri.scheme
        if (scheme == null || scheme == "file") {
            val path = uri.path ?: uriStr
            val f = File(path)
            return f.exists() && f.isFile && f.length() > 0L
        }
        val docExists = runCatching {
            DocumentFile.fromSingleUri(context, uri)?.let { it.exists() && it.isFile }
        }.getOrNull()
        if (docExists == true) return true
        val fdExists = runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { it.statSize > 0L } ?: false
        }.getOrDefault(false)
        if (fdExists) return true
        if (scheme == "content" && uri.authority == "com.android.externalstorage.documents") {
            val docId = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
            if (docId != null && docId.startsWith("primary:")) {
                val rel = docId.removePrefix("primary:").trimStart('/')
                val f = File("/storage/emulated/0", rel)
                return f.exists() && f.isFile && f.length() > 0L
            }
        }
        return false
    }

    fun getCachedRaGameIds(): MutableMap<String, Int> {
        val raw = prefs.getString("ra_hash_gameid_cache_v1", null) ?: return mutableMapOf()
        return runCatching { json.decodeFromString<Map<String, Int>>(raw).toMutableMap() }.getOrDefault(mutableMapOf())
    }

    fun saveCachedRaGameIds(map: Map<String, Int>) {
        prefs.edit().putString("ra_hash_gameid_cache_v1", json.encodeToString(map)).apply()
    }

    fun getCheatsForRom(romKey: String): List<CheatItem> {
        val raw = prefs.getString("cheats_$romKey", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<CheatItem>>(raw) }.getOrDefault(emptyList())
    }

    fun saveCheatsForRom(romKey: String, cheats: List<CheatItem>) {
        prefs.edit().putString("cheats_$romKey", json.encodeToString(cheats)).apply()
    }

    fun getRomFilter(): RomFilter {
        val name = prefs.getString("rom_filter", RomFilter.ALL.name) ?: RomFilter.ALL.name
        return runCatching { RomFilter.valueOf(name) }.getOrDefault(RomFilter.ALL)
    }

    fun setRomFilter(filter: RomFilter) {
        prefs.edit().putString("rom_filter", filter.name).apply()
    }

    fun getRomSortMode(): RomSortMode {
        val name = prefs.getString("rom_sort_mode", RomSortMode.TITLE.name) ?: RomSortMode.TITLE.name
        return runCatching { RomSortMode.valueOf(name) }.getOrDefault(RomSortMode.TITLE)
    }

    fun setRomSortMode(mode: RomSortMode) {
        prefs.edit().putString("rom_sort_mode", mode.name).apply()
    }

    fun getRomViewMode(): RomViewMode {
        val name = prefs.getString("rom_view_mode", RomViewMode.LIST.name) ?: RomViewMode.LIST.name
        return runCatching { RomViewMode.valueOf(name) }.getOrDefault(RomViewMode.LIST)
    }

    fun setRomViewMode(mode: RomViewMode) {
        prefs.edit().putString("rom_view_mode", mode.name).apply()
    }

    fun getModFilter(): RomModFilter {
        if (!::prefs.isInitialized) return RomModFilter.NONE
        val raw = prefs.getString("rom_mod_filter_v2", null) ?: return RomModFilter.NONE
        return when {
            raw == "ANY_MOD" -> RomModFilter.ANY_MOD
            raw.startsWith("SPECIFIC:") -> RomModFilter.SPECIFIC(raw.removePrefix("SPECIFIC:"))
            else -> RomModFilter.NONE
        }
    }

    fun setModFilter(filter: RomModFilter) {
        if (!::prefs.isInitialized) return
        val encoded = when (filter) {
            RomModFilter.NONE -> "NONE"
            RomModFilter.ANY_MOD -> "ANY_MOD"
            is RomModFilter.SPECIFIC -> "SPECIFIC:${filter.tag}"
        }
        prefs.edit().putString("rom_mod_filter_v2", encoded).apply()
    }

    fun getPerGameConfig(romKey: String): PerGameSpectrumConfig {
        if (!::prefs.isInitialized || romKey.isBlank()) return PerGameSpectrumConfig()
        val raw = prefs.getString("per_game_cfg_$romKey", null) ?: return PerGameSpectrumConfig()
        return runCatching { json.decodeFromString<PerGameSpectrumConfig>(raw) }
            .getOrDefault(PerGameSpectrumConfig())
    }

    fun savePerGameConfig(romKey: String, config: PerGameSpectrumConfig) {
        if (!::prefs.isInitialized || romKey.isBlank()) return
        if (!config.hasCustomOverrides()) {
            clearPerGameConfig(romKey)
            return
        }
        prefs.edit().putString("per_game_cfg_$romKey", json.encodeToString(config)).apply()
    }

    fun clearPerGameConfig(romKey: String) {
        if (!::prefs.isInitialized || romKey.isBlank()) return
        prefs.edit().remove("per_game_cfg_$romKey").apply()
    }

    fun getPlayStats(): PlayStatsSnapshot {
        if (!::prefs.isInitialized) return PlayStatsSnapshot()
        val raw = prefs.getString("play_stats_snapshot_v1", null) ?: return PlayStatsSnapshot()
        return runCatching { json.decodeFromString<PlayStatsSnapshot>(raw) }
            .getOrDefault(PlayStatsSnapshot())
    }

    fun recordPlaySession(rom: RomEntry, durationSeconds: Long) {
        if (!::prefs.isInitialized || durationSeconds <= 0L) return
        val romKey = RomRepository.getRomStorageKey(rom)
        recordPlaySession(romKey, rom.systemId, durationSeconds)
        setLastPlayedRomUri(rom.uriString)
    }

    fun recordPlaySession(romKey: String, systemId: Int, durationSeconds: Long) {
        if (!::prefs.isInitialized || durationSeconds <= 0L) return
        val cur = getPlayStats()
        val nextPerRom = cur.perRomPlaySeconds.toMutableMap()
        if (romKey.isNotBlank()) {
            nextPerRom[romKey] = (nextPerRom[romKey] ?: 0L) + durationSeconds
        }
        val nextPerSystem = cur.perSystemPlaySeconds.toMutableMap()
        nextPerSystem[systemId] = (nextPerSystem[systemId] ?: 0L) + durationSeconds
        val updated = cur.copy(
            totalPlaySeconds = cur.totalPlaySeconds + durationSeconds,
            totalSessions = cur.totalSessions + 1,
            lastPlayedEpochMs = System.currentTimeMillis(),
            perRomPlaySeconds = nextPerRom,
            perSystemPlaySeconds = nextPerSystem,
        )
        prefs.edit().putString("play_stats_snapshot_v1", json.encodeToString(updated)).apply()
    }

    fun getLastPlayedRomUri(): String {
        if (!::prefs.isInitialized) return ""
        return prefs.getString("last_played_rom_uri", "") ?: ""
    }

    fun setLastPlayedRomUri(uri: String) {
        if (!::prefs.isInitialized) return
        prefs.edit().putString("last_played_rom_uri", uri).apply()
    }

    fun getFsrSharpness(): Int = coreConfigState.value.fsrSharpness.coerceIn(0, 100)
    fun getFsrQualityMode(): Int = coreConfigState.value.fsrQualityMode.coerceIn(0, 5)
    fun isFrameGenerationEnabled(): Boolean = coreConfigState.value.frameGenEnabled

    fun resetAllSettings(context: Context? = null) {
        val biosPath = context?.let { StormSpectrumStorage.getBiosDir(it).absolutePath }
            ?: coreConfigState.value.biosDir
        val defaultProfile = if (isLowEndDevice) NativeCore.OPT_LITE else NativeCore.OPT_BALANCED
        val fresh = sanitizeCoreConfig(
            SpectrumCoreConfig(
                biosDir = biosPath,
                optimizationProfile = defaultProfile,
            ),
        )
        coreConfigState.value = fresh
        if (::prefs.isInitialized) {
            val edit = prefs.edit()
            edit.putString("core_config_json", json.encodeToString(fresh))
            for (sys in SpectrumSystem.entries) {
                val defSkin = defaultSkinFor(sys)
                val defOverlay = defaultOverlayFor(sys)
                skinStates[sys] = defSkin
                skinDimmingStates[sys] = 100
                overlayStates[sys] = defOverlay
                edit.remove("skin_${sys.name.lowercase()}")
                edit.remove("skin_dimming_${sys.name.lowercase()}")
                edit.remove(overlayPrefKey(sys))
            }
            PhysicalAction.entries.forEach { edit.remove("key_map_${it.name}") }
            edit.apply()
        }
        applyAppLanguage(fresh.appLanguage)
    }

    fun getKeyCodeForAction(action: PhysicalAction): Int =
        prefs.getInt("key_map_${action.name}", action.defaultKeyCode)

    fun setKeyCodeForAction(action: PhysicalAction, keyCode: Int) {
        prefs.edit().putInt("key_map_${action.name}", keyCode).apply()
    }

    fun clearKeyCodeForAction(action: PhysicalAction) {
        prefs.edit().putInt("key_map_${action.name}", 0).apply()
    }

    fun clearAllKeyMappings() {
        val edit = prefs.edit()
        PhysicalAction.entries.forEach { edit.putInt("key_map_${it.name}", 0) }
        edit.apply()
    }

    fun resetKeyMappings() {
        val edit = prefs.edit()
        PhysicalAction.entries.forEach { edit.remove("key_map_${it.name}") }
        edit.apply()
    }

    fun getHiddenPauseTiles(): Set<String> = prefs.getStringSet("pause_menu_hidden_tiles", emptySet()) ?: emptySet()
    fun setHiddenPauseTiles(keys: Set<String>) {
        prefs.edit().putStringSet("pause_menu_hidden_tiles", keys).apply()
    }
    fun getActiveQuickSlot(): Int = prefs.getInt("active_quick_slot", 1).coerceIn(1, 10)
    fun setActiveQuickSlot(slot: Int) {
        prefs.edit().putInt("active_quick_slot", slot.coerceIn(1, 10)).apply()
    }

    fun getRaUsername(): String = prefs.getString("ra_username", "") ?: ""
    fun getRaToken(): String = prefs.getString("ra_token", "") ?: ""
    fun isRaEnabled(): Boolean = prefs.getBoolean("ra_enabled", true)
    fun isRaHardcore(): Boolean = prefs.getBoolean("ra_hardcore", false)
    fun isRaRichPresence(): Boolean = prefs.getBoolean("ra_rich_presence", true)
    fun isRaEncore(): Boolean = prefs.getBoolean("ra_encore", false)
    fun isRaUnofficial(): Boolean = prefs.getBoolean("ra_unofficial", false)
    fun isRaNotifications(): Boolean = prefs.getBoolean("ra_notifications", true)
    fun isRaOfflineSoftcore(): Boolean = prefs.getBoolean("ra_offline_softcore", true)
    fun isRaChallengeIndicators(): Boolean = prefs.getBoolean("ra_challenge_indicators", true)
    fun isRaProgressIndicators(): Boolean = prefs.getBoolean("ra_progress_indicators", true)
    fun isRaLeaderboardIndicators(): Boolean = prefs.getBoolean("ra_leaderboard_indicators", true)
    fun isLeaderboardPopupsEnabled(): Boolean = isRaLeaderboardIndicators()
    fun getRaNotifPosition(): String = prefs.getString("ra_notif_position", "top") ?: "top"
    fun getRaNotifStyle(): String = prefs.getString("ra_notif_style", "detailed") ?: "detailed"
    fun getRaNotifSound(): String = prefs.getString("ra_notif_sound", "chime") ?: "chime"
    fun getRaPendingQueueCount(): Int {
        val raw = getRaPendingQueueJson()
        return runCatching { org.json.JSONArray(raw).length() }.getOrDefault(0)
    }
    fun getRaPoints(): Int = prefs.getInt("ra_points", 0)
    fun getRaSoftcorePoints(): Int = prefs.getInt("ra_softcore_points", 0)
    fun getRaRank(): Int = prefs.getInt("ra_rank", 0)
    fun getRaMotto(): String = prefs.getString("ra_motto", "") ?: ""

    fun setRaCredentials(username: String, token: String) {
        prefs.edit().putString("ra_username", username).putString("ra_token", token).apply()
    }
    fun setRaProfileStats(points: Int, softcorePoints: Int, rank: Int, motto: String) {
        prefs.edit()
            .putInt("ra_points", points)
            .putInt("ra_softcore_points", softcorePoints)
            .putInt("ra_rank", rank)
            .putString("ra_motto", motto)
            .apply()
    }
    fun setRaEnabled(v: Boolean) { prefs.edit().putBoolean("ra_enabled", v).apply() }
    fun setRaHardcore(v: Boolean) {
        raHardcoreState.value = v
        prefs.edit().putBoolean("ra_hardcore", v).apply()
    }
    fun setRaRichPresence(v: Boolean) { prefs.edit().putBoolean("ra_rich_presence", v).apply() }
    fun setRaEncore(v: Boolean) { prefs.edit().putBoolean("ra_encore", v).apply() }
    fun setRaUnofficial(v: Boolean) { prefs.edit().putBoolean("ra_unofficial", v).apply() }
    fun setRaNotifications(v: Boolean) { prefs.edit().putBoolean("ra_notifications", v).apply() }
    fun setRaOfflineSoftcore(v: Boolean) { prefs.edit().putBoolean("ra_offline_softcore", v).apply() }
    fun setRaChallengeIndicators(v: Boolean) { prefs.edit().putBoolean("ra_challenge_indicators", v).apply() }
    fun setRaProgressIndicators(v: Boolean) { prefs.edit().putBoolean("ra_progress_indicators", v).apply() }
    fun setRaLeaderboardIndicators(v: Boolean) { prefs.edit().putBoolean("ra_leaderboard_indicators", v).apply() }
    fun setLeaderboardPopupsEnabled(v: Boolean) { setRaLeaderboardIndicators(v) }
    fun setRaNotifPosition(v: String) { prefs.edit().putString("ra_notif_position", v).apply() }
    fun setRaNotifStyle(v: String) { prefs.edit().putString("ra_notif_style", v).apply() }
    fun setRaNotifSound(v: String) { prefs.edit().putString("ra_notif_sound", v).apply() }

    fun getRaPendingQueueJson(): String =
        prefs.getString("ra_pending_queue", "[]")?.takeIf { it.isNotBlank() } ?: "[]"

    fun saveRaPendingQueueJson(jsonArrayStr: String) {
        prefs.edit().putString("ra_pending_queue", jsonArrayStr).apply()
    }

    fun clearRaPendingQueue() { prefs.edit().remove("ra_pending_queue").apply() }

    fun clearRaAccount() {
        prefs.edit()
            .remove("ra_username")
            .remove("ra_token")
            .remove("ra_points")
            .remove("ra_softcore_points")
            .remove("ra_rank")
            .remove("ra_motto")
            .apply()
    }

    fun getSkippedUpdateVersion(): String = prefs.getString("skipped_update_version", "") ?: ""
    fun setSkippedUpdateVersion(ver: String) {
        prefs.edit().putString("skipped_update_version", ver).apply()
    }

    fun getSgwInstalledMeta(): Map<String, SgwInstalledMeta> {
        if (!::prefs.isInitialized) return emptyMap()
        synchronized(romCacheLock) {
            val raw = prefs.getString("sgw_installed_meta_v1", null) ?: return emptyMap()
            return runCatching { json.decodeFromString<Map<String, SgwInstalledMeta>>(raw) }.getOrDefault(emptyMap())
        }
    }

    fun putSgwInstalledMeta(meta: SgwInstalledMeta) {
        saveSgwInstalledMeta(meta)
    }

    fun saveSgwInstalledMeta(meta: SgwInstalledMeta) {
        if (!::prefs.isInitialized) return
        synchronized(romCacheLock) {
            val map = getSgwInstalledMeta().toMutableMap()
            map[meta.uriString] = meta
            prefs.edit().putString("sgw_installed_meta_v1", json.encodeToString(map)).apply()
            _sgwInstalledMetaFlow.value = map.toMap()
        }
    }

    fun saveSgwInstalledMetaMap(map: Map<String, SgwInstalledMeta>) {
        if (!::prefs.isInitialized) return
        synchronized(romCacheLock) {
            val copy = map.toMap()
            prefs.edit().putString("sgw_installed_meta_v1", json.encodeToString(copy)).apply()
            _sgwInstalledMetaFlow.value = copy
        }
    }

    fun removeSgwInstalledMeta(uriString: String) {
        if (!::prefs.isInitialized) return
        synchronized(romCacheLock) {
            val map = getSgwInstalledMeta().toMutableMap()
            if (map.remove(uriString) != null) {
                prefs.edit().putString("sgw_installed_meta_v1", json.encodeToString(map)).apply()
                _sgwInstalledMetaFlow.value = map.toMap()
            }
        }
    }

    private fun loadInstalledVulkanDrivers(): List<InstalledVulkanDriver> {
        val raw = prefs.getString("installed_vulkan_drivers", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<InstalledVulkanDriver>>(raw) }
            .getOrDefault(emptyList())
            .filter { java.io.File(it.soPath).isFile }
    }

    fun getInstalledVulkanDrivers(): List<InstalledVulkanDriver> {
        if (!::prefs.isInitialized) return emptyList()
        return installedVulkanDriversState.value
    }

    fun saveInstalledVulkanDrivers(drivers: List<InstalledVulkanDriver>) {
        installedVulkanDriversState.value = drivers
        prefs.edit().putString("installed_vulkan_drivers", json.encodeToString(drivers)).apply()
    }

    fun exportAllPrefsJson(): String = buildString {
        appendLine("{")
        appendLine("  \"coreConfig\": ${json.encodeToString(coreConfigState.value)},")
        appendLine("  \"skins\": ${json.encodeToString(skinStates.mapKeys { it.key.name })},")
        appendLine("  \"overlays\": ${json.encodeToString(overlayStates.mapKeys { it.key.name })}")
        append("}")
    }
}
