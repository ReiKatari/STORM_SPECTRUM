package com.stormspectrum.emulator.data

import android.app.ActivityManager
import android.content.Context
import java.io.File
import java.io.FileOutputStream
import com.stormspectrum.emulator.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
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
import com.stormspectrum.emulator.ui.emulator.skin.SpectrumSkinId
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import com.stormspectrum.emulator.vulkandriver.InstalledVulkanDriver
import kotlinx.serialization.json.Json
import ru.stormgames.spectrum.NativeCore

object SpectrumPrefs : SpectrumPrefsStorageBase() {

    fun consumeRomFoldersDirty(): Boolean {
        val d = romFoldersDirty
        romFoldersDirty = false
        return d
    }

    var detectedTotalRamMb: Long = 4096L
        private set
    var detectedPrimaryAbi: String = "arm64-v8a"
        private set

    override fun defaultSkinFor(system: SpectrumSystem): String = when (system) {
        SpectrumSystem.ZX_SPECTRUM -> "zx_48k_rubber"
        SpectrumSystem.ZX_SPECTRUM_NEXT -> "next_issue4_black"
        SpectrumSystem.ZX80 -> "zx80_wedge"
        SpectrumSystem.ZX81 -> "zx81_black"
        SpectrumSystem.SINCLAIR_QL -> "ql_corporate"
        SpectrumSystem.SAM_COUPE -> "sam_charcoal"
        SpectrumSystem.JUPITER_ACE -> "ace_ivory"
    }

    override fun defaultOverlayFor(system: SpectrumSystem): SystemOverlayProfile {
        val portrait = OrientationControlsLayout.defaultPortrait(system)
        val landscape = OrientationControlsLayout.defaultLandscape(system)
        return when (system) {
            SpectrumSystem.SINCLAIR_QL -> SystemOverlayProfile(
                layoutVersion = 7,
                buttonStyle = "zx81_membrane",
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
                layoutVersion = 7,
                buttonStyle = "spectrum_next",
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
                layoutVersion = 7,
                buttonStyle = "zx81_membrane",
                shaderOverlay = NativeCore.FILTER_NEAREST,
                showKeyboardBtn = true,
                showTapeBtn = true,
                showFire2Btn = true,
                showScreenshotBtn = true,
                portraitControls = portrait,
                landscapeControls = landscape,
            )
            SpectrumSystem.SAM_COUPE -> SystemOverlayProfile(
                layoutVersion = 7,
                buttonStyle = "sam_coupe_magenta",
                shaderOverlay = NativeCore.FILTER_NEAREST,
                showKeyboardBtn = true,
                showTapeBtn = false,
                showJumpBtn = true,
                showScreenshotBtn = true,
                portraitControls = portrait,
                landscapeControls = landscape,
            )
            SpectrumSystem.JUPITER_ACE -> SystemOverlayProfile(
                layoutVersion = 7,
                buttonStyle = "jupiter_ace_forth",
                shaderOverlay = NativeCore.FILTER_NEAREST,
                showKeyboardBtn = true,
                showTapeBtn = true,
                showScreenshotBtn = true,
                portraitControls = portrait,
                landscapeControls = landscape,
            )
            SpectrumSystem.ZX_SPECTRUM -> SystemOverlayProfile(
                layoutVersion = 7,
                buttonStyle = "sinclair_rainbow",
                shaderOverlay = NativeCore.FILTER_NEAREST,
                showKeyboardBtn = true,
                showTapeBtn = true,
                showScreenshotBtn = true,
                portraitControls = portrait,
                landscapeControls = landscape,
            )
        }
    }

    private val ioWarmupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val biosExtractedOnce = AtomicBoolean(false)
    private val cachesWarmedOnce = AtomicBoolean(false)

    fun init(context: Context) {
        if (isPrefsReady()) return
        val appCtx = context.applicationContext
        prefs = PreferenceManager.getDefaultSharedPreferences(appCtx)

        detectDeviceCapabilities(appCtx)

        var loaded = loadCoreConfig()
        var configChanged = false
        val defaultBiosDir = StormSpectrumStorage.getBiosDir(appCtx)
        val currentBiosDir = loaded.biosDir.takeIf { it.isNotBlank() }?.let(::File)
        val targetBiosDir = if (currentBiosDir != null && currentBiosDir.isDirectory) {
            currentBiosDir
        } else {
            loaded = loaded.copy(biosDir = defaultBiosDir.absolutePath)
            configChanged = true
            defaultBiosDir
        }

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
        if (loaded.updateChannel != "stable") {
            loaded = loaded.copy(updateChannel = "stable")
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
            val savedSkin = prefs.getString("skin_${sys.name.lowercase()}", defSkin) ?: defSkin
            skinStates[sys] = savedSkin
            val parsedSkin = SpectrumSkinId.fromKey(savedSkin, sys)
            val defBezel = SpectrumSkinId.studioHardwareBezelFor(sys).key
            val saved3d = prefs.getString("skin3d_${sys.name.lowercase()}", null)
            val savedBezel = prefs.getString("bezel_${sys.name.lowercase()}", null)
            preferred3dSkinStates[sys] = saved3d ?: if (!parsedSkin.isStudioBezel && parsedSkin != SpectrumSkinId.NONE && parsedSkin != SpectrumSkinId.CUSTOM_BEZEL) savedSkin else defSkin
            preferredBezelStates[sys] = savedBezel ?: if (parsedSkin.isStudioBezel || parsedSkin == SpectrumSkinId.CUSTOM_BEZEL) savedSkin else defBezel
            skinDimmingStates[sys] = prefs.getInt("skin_dimming_${sys.name.lowercase()}", 100).coerceIn(30, 100)
            overlayStates[sys] = loadOverlayProfile(sys)
        }

        romFoldersState.value = loadRomFolders()
        installedVulkanDriversState.value = loadInstalledVulkanDrivers()
        raHardcoreState.value = prefs.getBoolean("ra_hardcore", false)
        activeQuickSlotState.intValue = prefs.getInt("active_quick_slot", 1).coerceIn(1, 10)
        autoSkinBezelState.value = prefs.getBoolean("auto_skin_bezel_orientation", false)

        // Move heavy BIOS extraction and JSON cache hydration off the main thread (SPEC-001, 002, 011, 012)
        ioWarmupScope.launch {
            warmUpBackgroundCaches(appCtx, targetBiosDir)
        }
    }

    fun warmUpBackgroundCaches(
        context: Context,
        targetBiosDir: File = coreConfigState.value.biosDir.takeIf { it.isNotBlank() }?.let(::File)
            ?: StormSpectrumStorage.getBiosDir(context),
    ) {
        if (!isPrefsReady()) return
        ensureEmbeddedBiosExtracted(context, targetBiosDir)
        if (cachesWarmedOnce.compareAndSet(false, true)) {
            installedVulkanDriversState.value = loadInstalledVulkanDrivers()
            _cachedRomsFlow.value = getCachedRoms()
            _sgwInstalledMetaFlow.value = getSgwInstalledMeta()
            sgwCloudFavoritesState.value = loadSgwCloudFavorites()
        }
    }

    fun ensureEmbeddedBiosExtracted(context: Context, targetDir: File = StormSpectrumStorage.getBiosDir(context)) {
        if (biosExtractedOnce.get() && targetDir.isDirectory &&
            isPrefsReady() && prefs.getInt("bios_assets_ver", 0) == BuildConfig.VERSION_CODE
        ) {
            return
        }
        runCatching {
            targetDir.mkdirs()
            val markerUpToDate = isPrefsReady() &&
                prefs.getInt("bios_assets_ver", 0) == BuildConfig.VERSION_CODE &&
                File(targetDir, "48.rom").isFile &&
                File(targetDir, "128-0.rom").isFile
            if (markerUpToDate) {
                biosExtractedOnce.set(true)
                return
            }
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
            if (isPrefsReady()) {
                prefs.edit().putInt("bios_assets_ver", BuildConfig.VERSION_CODE).apply()
            }
            biosExtractedOnce.set(true)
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
        "en", "ru", "de", "fr", "es", "it", "pt-BR", "id", "ja", "zh-Hans", "ko", "hi",
    )

    fun normalizeLanguageTag(tag: String): String = when (tag.trim()) {
        "", "system" -> "system"
        "in", "id", "id-ID", "id_ID" -> "id"
        "zh", "zh-CN", "zh_CN", "zh-Hans" -> "zh-Hans"
        "pt", "pt-BR", "pt_BR" -> "pt-BR"
        else -> {
            val trimmed = tag.trim()
            if (trimmed in SUPPORTED_LANGUAGE_TAGS) trimmed else "en"
        }
    }

    override fun applyAppLanguage(tag: String) {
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
        if (!isPrefsReady()) return AppOrientation.AUTO
        return AppOrientation.fromPrefValue(coreConfigState.value.appOrientation)
    }

    fun setAppOrientation(orientation: AppOrientation) {
        if (!isPrefsReady()) return
        updateCoreConfig { it.copy(appOrientation = orientation.prefValue) }
    }

    fun getEffectiveOptimizationProfile(): Int {
        val p = coreConfigState.value.optimizationProfile
        return if (p in 0..3) p else if (isLowEndDevice) NativeCore.OPT_LITE else NativeCore.OPT_BALANCED
    }

    override fun sanitizeCoreConfig(cfg: SpectrumCoreConfig): SpectrumCoreConfig {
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
            joystickType = cfg.joystickType.coerceIn(0, 8),
            masterVolume = cfg.masterVolume.coerceIn(0f, 2.0f),
            rewindSpeedMultiplier = cfg.rewindSpeedMultiplier.coerceIn(0.5f, 4.0f),
            fastForwardMultiplier = if (cfg.fastForwardMultiplier <= 0f) 0f else cfg.fastForwardMultiplier.coerceIn(0.5f, 16.0f),
            resolutionScale = cfg.resolutionScale.coerceIn(1, 4),
            fsrQualityMode = cfg.fsrQualityMode.coerceIn(0, 5),
            fsrSharpness = cfg.fsrSharpness.coerceIn(0, 100),
            depth3dMode = cfg.depth3dMode.coerceIn(0, 3),
            depth3dStrength = validStrength,
            frameskip = cfg.frameskip.coerceIn(0, 4),
            audioLatency = cfg.audioLatency.coerceIn(0, 5),
            audioLatencyMs = if (cfg.audioLatencyMs in listOf(6, 12, 16, 32, 48, 64)) {
                cfg.audioLatencyMs
            } else {
                when (cfg.audioLatency.coerceIn(0, 3)) {
                    0 -> 16
                    1 -> 32
                    2 -> 48
                    else -> 64
                }
            },
            audioStereoPanorama = cfg.audioStereoPanorama.coerceIn(0, 12),
            tvCalibrationMode = cfg.tvCalibrationMode.ifBlank { "off" },
            autoSaveIntervalSec = if (cfg.autoSaveIntervalSec <= 0) 0 else cfg.autoSaveIntervalSec.coerceIn(60, 900),
            gamepadDeadzonePercent = cfg.gamepadDeadzonePercent.coerceIn(5, 45),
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
        if (isPrefsReady()) {
            prefs.edit().putString("core_config_json", json.encodeToString(next)).commit()
        }
    }

    fun getSkinKey(system: SpectrumSystem): String =
        skinStates[system] ?: defaultSkinFor(system)

    fun isAutoSkinBezelOrientation(): Boolean = autoSkinBezelState.value

    fun setAutoSkinBezelOrientation(enabled: Boolean) {
        autoSkinBezelState.value = enabled
        if (isPrefsReady()) {
            prefs.edit().putBoolean("auto_skin_bezel_orientation", enabled).apply()
        }
        if (!enabled) {
            val skinEnabled = false
            val bezelEnabled = false
            for (sys in SpectrumSystem.entries) {
                setSkinKey(sys, SpectrumSkinId.NONE.key)
                preferred3dSkinStates[sys] = "off"
                preferredBezelStates[sys] = "off"
                if (isPrefsReady()) {
                    prefs.edit()
                        .putString("skin3d_${sys.name.lowercase()}", "off")
                        .putString("bezel_${sys.name.lowercase()}", "off")
                        .apply()
                }
            }
            updateCoreConfig { it.copy(showConsoleSkin = skinEnabled || bezelEnabled) }
            return
        }
        for (sys in SpectrumSystem.entries) {
            val cur3d = preferred3dSkinStates[sys]
            if (cur3d.isNullOrBlank() || cur3d.equals("none", ignoreCase = true) || cur3d.equals("off", ignoreCase = true)) {
                preferred3dSkinStates[sys] = defaultSkinFor(sys)
            }
            val curBezel = preferredBezelStates[sys]
            if (curBezel.isNullOrBlank() || curBezel.equals("none", ignoreCase = true) || curBezel.equals("off", ignoreCase = true)) {
                preferredBezelStates[sys] = SpectrumSkinId.studioHardwareBezelFor(sys).key
            }
        }
        updateCoreConfig { it.copy(showConsoleSkin = true, aspectMode = if (it.aspectMode == 2) 0 else it.aspectMode) }
    }

    fun resolvePortrait3dSkin(system: SpectrumSystem): SpectrumSkinId {
        val key = preferred3dSkinStates[system] ?: defaultSkinFor(system)
        val parsed = SpectrumSkinId.fromKey(key, system)
        return if (!parsed.isStudioBezel && parsed != SpectrumSkinId.NONE && parsed != SpectrumSkinId.CUSTOM_BEZEL) {
            parsed
        } else {
            SpectrumSkinId.fromKey(defaultSkinFor(system), system)
        }
    }

    fun resolveLandscapeBezel(system: SpectrumSystem): SpectrumSkinId {
        val key = preferredBezelStates[system] ?: SpectrumSkinId.studioHardwareBezelFor(system).key
        val parsed = SpectrumSkinId.fromKey(key, system)
        return if (parsed.isStudioBezel || parsed == SpectrumSkinId.CUSTOM_BEZEL) {
            parsed
        } else {
            SpectrumSkinId.studioHardwareBezelFor(system)
        }
    }

    fun setSkinKey(system: SpectrumSystem, key: String) {
        skinStates[system] = key
        val parsed = SpectrumSkinId.fromKey(key, system)
        val editor = if (isPrefsReady()) prefs.edit().putString("skin_${system.name.lowercase()}", key) else null
        if (parsed.isStudioBezel || parsed == SpectrumSkinId.CUSTOM_BEZEL) {
            preferredBezelStates[system] = key
            editor?.putString("bezel_${system.name.lowercase()}", key)
        } else if (parsed != SpectrumSkinId.NONE) {
            preferred3dSkinStates[system] = key
            editor?.putString("skin3d_${system.name.lowercase()}", key)
        }
        editor?.apply()
    }

    fun getSkinDimming(system: SpectrumSystem): Int =
        skinDimmingStates[system] ?: 100

    fun setSkinDimming(system: SpectrumSystem, percent: Int) {
        val clamped = percent.coerceIn(30, 100)
        skinDimmingStates[system] = clamped
        if (isPrefsReady()) {
            prefs.edit().putInt("skin_dimming_${system.name.lowercase()}", clamped).apply()
        }
    }

    private fun migrateLegacyStyle(rawStyle: String, systemDefault: String): String = when (rawStyle.lowercase()) {
        "", "sinclair_black", "next_cyan", "sam_violet", "soviet_ivory", "storm_neon" -> systemDefault
        else -> rawStyle
    }

    override fun overlayPrefKey(system: SpectrumSystem): String =
        "overlay_profile_${system.name.lowercase()}_v1"

    private fun loadOverlayProfile(system: SpectrumSystem): SystemOverlayProfile {
        val raw = prefs.getString(overlayPrefKey(system), null)
        if (!raw.isNullOrBlank()) {
            val decoded = runCatching { json.decodeFromString<SystemOverlayProfile>(raw) }.getOrNull()
            if (decoded != null) {
                if (decoded.layoutVersion < 7) {
                    val isCustomPreset = decoded.layoutPreset.equals(OverlayLayoutPreset.CUSTOM.key, ignoreCase = true)
                    val tailDef = defaultOverlayFor(system)
                    val migrated = if (decoded.layoutVersion < 5) {
                        val migratedShader = if (decoded.shaderOverlay == NativeCore.FILTER_CRT_SCANLINES) {
                            NativeCore.FILTER_SHARP_BILINEAR
                        } else {
                            decoded.shaderOverlay
                        }
                        if (!isCustomPreset) {
                            decoded.copy(
                                layoutVersion = 7,
                                buttonStyle = migrateLegacyStyle(decoded.buttonStyle, tailDef.buttonStyle),
                                leftControlMode = decoded.effectiveLeftControlMode(),
                                shaderOverlay = migratedShader,
                                showScreenshotBtn = true,
                                showTapeBtn = tailDef.showTapeBtn,
                                showRightStick = if (system == SpectrumSystem.SINCLAIR_QL) true else decoded.showRightStick,
                                rightStickMode = if (system == SpectrumSystem.SINCLAIR_QL) tailDef.rightStickMode else decoded.rightStickMode,
                                separateFireButtons = if (system == SpectrumSystem.SINCLAIR_QL) true else decoded.separateFireButtons,
                                showJumpBtn = if (system == SpectrumSystem.ZX_SPECTRUM_NEXT || system == SpectrumSystem.SAM_COUPE) true else decoded.showJumpBtn,
                                showTurboBtn = false,
                                portraitControls = OrientationControlsLayout.defaultPortrait(system),
                                landscapeControls = OrientationControlsLayout.defaultLandscape(system),
                            )
                        } else {
                            decoded.copy(
                                layoutVersion = 7,
                                buttonStyle = migrateLegacyStyle(decoded.buttonStyle, tailDef.buttonStyle),
                                leftControlMode = decoded.effectiveLeftControlMode(),
                                shaderOverlay = migratedShader,
                                showScreenshotBtn = true,
                                showTurboBtn = false,
                            )
                        }
                    } else {
                        decoded.copy(
                            layoutVersion = 7,
                            showTurboBtn = false,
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
        if (isPrefsReady()) {
            prefs.edit().putString(overlayPrefKey(system), json.encodeToString(profile)).apply()
        }
    }

    fun updateOverlayProfile(system: SpectrumSystem, transform: (SystemOverlayProfile) -> SystemOverlayProfile) {
        val next = transform(getOverlayProfile(system))
        saveOverlayProfile(system, next)
    }
}
