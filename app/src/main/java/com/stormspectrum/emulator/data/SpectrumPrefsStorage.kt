package com.stormspectrum.emulator.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.stormspectrum.emulator.model.CheatItem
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
import com.stormspectrum.emulator.sgw.SgwInstalledMeta
import com.stormspectrum.emulator.vulkandriver.InstalledVulkanDriver
import java.io.File
import kotlinx.serialization.json.Json
import ru.stormgames.spectrum.NativeCore
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import com.stormspectrum.emulator.model.SystemOverlayProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

abstract class SpectrumPrefsStorageBase {
    internal val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    internal lateinit var prefs: SharedPreferences
    internal val romCacheLock = Any()
    internal val _cachedRomsFlow = MutableStateFlow<List<RomEntry>>(emptyList())
    val cachedRomsFlow: StateFlow<List<RomEntry>> = _cachedRomsFlow.asStateFlow()
    internal val _sgwInstalledMetaFlow = MutableStateFlow<Map<String, SgwInstalledMeta>>(emptyMap())
    val sgwInstalledMetaFlow: StateFlow<Map<String, SgwInstalledMeta>> = _sgwInstalledMetaFlow.asStateFlow()

    val coreConfigState = mutableStateOf(SpectrumCoreConfig())
    val skinStates = mutableStateMapOf<SpectrumSystem, String>()
    val skinDimmingStates = mutableStateMapOf<SpectrumSystem, Int>()
    val overlayStates = mutableStateMapOf<SpectrumSystem, SystemOverlayProfile>()
    val romFoldersState = mutableStateOf<List<String>>(emptyList())
    val raHardcoreState = mutableStateOf(false)
    val raPrefsRevState = mutableIntStateOf(0)
    val activeQuickSlotState = mutableIntStateOf(1)
    val installedVulkanDriversState = mutableStateOf<List<InstalledVulkanDriver>>(emptyList())
    val coverCacheGenState = mutableStateOf(0)
    val autoSkinBezelState = mutableStateOf(false)
    val preferred3dSkinStates = mutableStateMapOf<SpectrumSystem, String>()
    val preferredBezelStates = mutableStateMapOf<SpectrumSystem, String>()
    val sgwCloudFavoritesState = mutableStateOf<Set<String>>(emptySet())
    internal var romFoldersDirty: Boolean = false
    var isLowEndDevice: Boolean = false
        protected set

    internal fun isPrefsReady(): Boolean = ::prefs.isInitialized
    abstract fun applyAppLanguage(tag: String)

    abstract fun defaultSkinFor(system: SpectrumSystem): String
    abstract fun defaultOverlayFor(system: SpectrumSystem): SystemOverlayProfile
    internal abstract fun sanitizeCoreConfig(cfg: SpectrumCoreConfig): SpectrumCoreConfig
    internal abstract fun overlayPrefKey(system: SpectrumSystem): String

    internal fun loadRomFolders(): List<String> {
        val raw = prefs.getString("rom_folder_uris_json", null)
        if (!raw.isNullOrBlank()) {
            val parsed = runCatching { json.decodeFromString<List<String>>(raw) }.getOrNull()
            if (parsed != null) {
                return parsed.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            }
        }
        return emptyList()
    }

    internal fun saveRomFolders(list: List<String>) {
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
        val localOnly = roms.filter { !it.isCloudSgw }
        synchronized(romCacheLock) {
            prefs.edit().putString("cached_roms_json", json.encodeToString(localOnly)).apply()
            _cachedRomsFlow.value = localOnly
        }
    }

    fun loadSgwCloudFavorites(): Set<String> {
        if (!::prefs.isInitialized) return emptySet()
        val raw = prefs.getString("sgw_cloud_favorites_json", null) ?: return emptySet()
        return runCatching { json.decodeFromString<Set<String>>(raw) }.getOrDefault(emptySet())
    }

    fun toggleSgwCloudFavorite(uriString: String) {
        if (!::prefs.isInitialized || uriString.isBlank()) return
        val cur = sgwCloudFavoritesState.value
        val next = if (uriString in cur) cur - uriString else cur + uriString
        sgwCloudFavoritesState.value = next
        prefs.edit().putString("sgw_cloud_favorites_json", json.encodeToString(next)).apply()
    }

    fun pruneMissingCachedRoms(context: Context): List<RomEntry> {
        if (!::prefs.isInitialized) return emptyList()
        val cached = getCachedRoms()
        val meta = getSgwInstalledMeta()
        val unreachable = RemovableStorageHelper.findUnreachableFolderPrefixes(context, getRomFoldersList())
        val existingRoms = cached.filter { rom ->
            RemovableStorageHelper.isUriUnderUnreachableFolder(rom.uriString, unreachable) ||
                doesRomExistOnDisk(context, rom.uriString)
        }
        if (existingRoms.size != cached.size) {
            saveCachedRoms(existingRoms)
        }
        val existingUris = existingRoms.mapTo(HashSet(existingRoms.size)) { it.uriString }
        val staleMetaKeys = meta.keys.filter { key ->
            key !in existingUris &&
                !RemovableStorageHelper.isUriUnderUnreachableFolder(key, unreachable) &&
                !doesRomExistOnDisk(context, key)
        }
        if (staleMetaKeys.isNotEmpty()) {
            val cleaned = meta.toMutableMap()
            staleMetaKeys.forEach { cleaned.remove(it) }
            saveSgwInstalledMetaMap(cleaned)
        }
        return existingRoms
    }

    internal fun doesRomExistOnDisk(context: Context, uriStr: String): Boolean {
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
            PhysicalAction.entries.forEach {
                edit.remove("key_map_${it.name}")
                edit.remove("key_map_p2_${it.name}")
            }
            edit.apply()
        }
        activeQuickSlotState.intValue = 1
        raPrefsRevState.intValue++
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

    fun getP2KeyCodeForAction(action: PhysicalAction): Int =
        prefs.getInt("key_map_p2_${action.name}", 0)

    fun setP2KeyCodeForAction(action: PhysicalAction, keyCode: Int) {
        prefs.edit().putInt("key_map_p2_${action.name}", keyCode).apply()
    }

    fun clearP2KeyCodeForAction(action: PhysicalAction) {
        prefs.edit().putInt("key_map_p2_${action.name}", 0).apply()
    }

    fun clearAllP2KeyMappings() {
        val edit = prefs.edit()
        PhysicalAction.entries.forEach { edit.putInt("key_map_p2_${it.name}", 0) }
        edit.apply()
    }

    fun getHiddenPauseTiles(): Set<String> = prefs.getStringSet("pause_menu_hidden_tiles", emptySet()) ?: emptySet()
    fun setHiddenPauseTiles(keys: Set<String>) {
        prefs.edit().putStringSet("pause_menu_hidden_tiles", keys).apply()
    }
    fun getActiveQuickSlot(): Int = activeQuickSlotState.intValue
    fun setActiveQuickSlot(slot: Int) {
        val clamped = slot.coerceIn(1, 10)
        activeQuickSlotState.intValue = clamped
        if (::prefs.isInitialized) prefs.edit().putInt("active_quick_slot", clamped).apply()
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
        raPrefsRevState.intValue++
    }
    fun setRaProfileStats(points: Int, softcorePoints: Int, rank: Int, motto: String) {
        prefs.edit()
            .putInt("ra_points", points)
            .putInt("ra_softcore_points", softcorePoints)
            .putInt("ra_rank", rank)
            .putString("ra_motto", motto)
            .apply()
        raPrefsRevState.intValue++
    }
    fun setRaEnabled(v: Boolean) { prefs.edit().putBoolean("ra_enabled", v).apply(); raPrefsRevState.intValue++ }
    fun setRaHardcore(v: Boolean) {
        raHardcoreState.value = v
        prefs.edit().putBoolean("ra_hardcore", v).apply()
        raPrefsRevState.intValue++
    }
    fun setRaRichPresence(v: Boolean) { prefs.edit().putBoolean("ra_rich_presence", v).apply(); raPrefsRevState.intValue++ }
    fun setRaEncore(v: Boolean) { prefs.edit().putBoolean("ra_encore", v).apply(); raPrefsRevState.intValue++ }
    fun setRaUnofficial(v: Boolean) { prefs.edit().putBoolean("ra_unofficial", v).apply(); raPrefsRevState.intValue++ }
    fun setRaNotifications(v: Boolean) { prefs.edit().putBoolean("ra_notifications", v).apply(); raPrefsRevState.intValue++ }
    fun setRaOfflineSoftcore(v: Boolean) { prefs.edit().putBoolean("ra_offline_softcore", v).apply(); raPrefsRevState.intValue++ }
    fun setRaChallengeIndicators(v: Boolean) { prefs.edit().putBoolean("ra_challenge_indicators", v).apply(); raPrefsRevState.intValue++ }
    fun setRaProgressIndicators(v: Boolean) { prefs.edit().putBoolean("ra_progress_indicators", v).apply(); raPrefsRevState.intValue++ }
    fun setRaLeaderboardIndicators(v: Boolean) { prefs.edit().putBoolean("ra_leaderboard_indicators", v).apply(); raPrefsRevState.intValue++ }
    fun setLeaderboardPopupsEnabled(v: Boolean) { setRaLeaderboardIndicators(v) }
    fun setRaNotifPosition(v: String) { prefs.edit().putString("ra_notif_position", v).apply(); raPrefsRevState.intValue++ }
    fun setRaNotifStyle(v: String) { prefs.edit().putString("ra_notif_style", v).apply(); raPrefsRevState.intValue++ }
    fun setRaNotifSound(v: String) { prefs.edit().putString("ra_notif_sound", v).apply(); raPrefsRevState.intValue++ }

    fun getRaPendingQueueJson(): String =
        prefs.getString("ra_pending_queue", "[]")?.takeIf { it.isNotBlank() } ?: "[]"

    fun saveRaPendingQueueJson(jsonArrayStr: String) {
        prefs.edit().putString("ra_pending_queue", jsonArrayStr).apply()
        raPrefsRevState.intValue++
    }

    fun clearRaPendingQueue() { prefs.edit().remove("ra_pending_queue").apply(); raPrefsRevState.intValue++ }

    fun clearRaAccount() {
        prefs.edit()
            .remove("ra_username")
            .remove("ra_token")
            .remove("ra_points")
            .remove("ra_softcore_points")
            .remove("ra_rank")
            .remove("ra_motto")
            .apply()
        raPrefsRevState.intValue++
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

    internal fun loadInstalledVulkanDrivers(): List<InstalledVulkanDriver> {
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
        prefs.edit().putString("installed_vulkan_drivers", json.encodeToString(drivers)).commit()
    }

    fun exportAllPrefsJson(): String = buildString {
        appendLine("{")
        appendLine("  \"coreConfig\": ${json.encodeToString(coreConfigState.value)},")
        appendLine("  \"skins\": ${json.encodeToString(skinStates.mapKeys { it.key.name })},")
        appendLine("  \"overlays\": ${json.encodeToString(overlayStates.mapKeys { it.key.name })}")
        append("}")
    }
}
