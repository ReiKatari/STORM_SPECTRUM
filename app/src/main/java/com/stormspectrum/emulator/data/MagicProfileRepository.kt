package com.stormspectrum.emulator.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.preference.PreferenceManager
import com.stormspectrum.emulator.model.MagicActionType
import com.stormspectrum.emulator.model.MagicButtonWidget
import com.stormspectrum.emulator.model.MagicControlProfile
import com.stormspectrum.emulator.model.MagicEmulatorAction
import com.stormspectrum.emulator.model.MagicWidgetShape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ru.stormgames.spectrum.NativeCore
import java.util.UUID

object MagicProfileRepository {
    private const val PREF_PROFILES_JSON = "magic_profiles_json"
    private const val PREF_ROM_BINDINGS_JSON = "magic_rom_bindings_json"

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    private val _profilesFlow = MutableStateFlow<List<MagicControlProfile>>(emptyList())
    val profilesFlow: StateFlow<List<MagicControlProfile>> = _profilesFlow.asStateFlow()

    private val _romBindingsFlow = MutableStateFlow<Map<String, String>>(emptyMap())
    val romBindingsFlow: StateFlow<Map<String, String>> = _romBindingsFlow.asStateFlow()

    private val _profilesState = mutableStateOf<List<MagicControlProfile>>(emptyList())
    val profilesState: State<List<MagicControlProfile>> = _profilesState

    private val _romBindingsState = mutableStateOf<Map<String, String>>(emptyMap())
    val romBindingsState: State<Map<String, String>> = _romBindingsState

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val sp = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
            prefs = sp
            val loadedProfiles = loadProfilesFromPrefs(sp)
            val loadedBindings = loadBindingsFromPrefs(sp)
            _profilesFlow.value = loadedProfiles
            _profilesState.value = loadedProfiles
            _romBindingsFlow.value = loadedBindings
            _romBindingsState.value = loadedBindings
        }
    }

    private fun ensurePrefs(context: Context? = null): SharedPreferences? {
        if (prefs == null && context != null) {
            init(context)
        }
        return prefs
    }

    private fun loadProfilesFromPrefs(sp: SharedPreferences): List<MagicControlProfile> {
        val raw = sp.getString(PREF_PROFILES_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<MagicControlProfile>>(raw) }
            .getOrDefault(emptyList())
    }

    private fun loadBindingsFromPrefs(sp: SharedPreferences): Map<String, String> {
        val raw = sp.getString(PREF_ROM_BINDINGS_JSON, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }
            .getOrDefault(emptyMap())
    }

    private fun persistProfiles(list: List<MagicControlProfile>, context: Context? = null) {
        _profilesFlow.value = list
        _profilesState.value = list
        ensurePrefs(context)?.edit()?.putString(PREF_PROFILES_JSON, json.encodeToString(list))?.apply()
    }

    private fun persistBindings(map: Map<String, String>, context: Context? = null) {
        _romBindingsFlow.value = map
        _romBindingsState.value = map
        ensurePrefs(context)?.edit()?.putString(PREF_ROM_BINDINGS_JSON, json.encodeToString(map))?.apply()
    }

    fun getTemplates(): List<MagicControlProfile> = listOf(
        MagicControlProfile(
            id = "tpl_adventurer",
            name = "Adventurer (Look/Take/Use/Drop/Jump)",
            widgets = listOf(
                MagicButtonWidget(
                    id = "w_adv_look",
                    label = "LOOK",
                    iconId = "look",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "LOOK\n",
                    shape = MagicWidgetShape.PILL,
                    colorHex = 0xFF38BDF8,
                    sizeDp = 56,
                    portraitX = 0.16f,
                    portraitY = 0.56f,
                    landscapeX = 0.22f,
                    landscapeY = 0.34f,
                ),
                MagicButtonWidget(
                    id = "w_adv_take",
                    label = "TAKE",
                    iconId = "pickup",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "TAKE ",
                    shape = MagicWidgetShape.ROUNDED_SQUARE,
                    colorHex = 0xFF10B981,
                    sizeDp = 56,
                    portraitX = 0.36f,
                    portraitY = 0.56f,
                    landscapeX = 0.22f,
                    landscapeY = 0.52f,
                ),
                MagicButtonWidget(
                    id = "w_adv_use",
                    label = "USE",
                    iconId = "magic",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "USE ",
                    shape = MagicWidgetShape.ROUNDED_SQUARE,
                    colorHex = 0xFFA855F7,
                    sizeDp = 56,
                    portraitX = 0.64f,
                    portraitY = 0.56f,
                    landscapeX = 0.78f,
                    landscapeY = 0.34f,
                ),
                MagicButtonWidget(
                    id = "w_adv_drop",
                    label = "DROP",
                    iconId = "inventory",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "DROP ",
                    shape = MagicWidgetShape.ROUNDED_SQUARE,
                    colorHex = 0xFFF59E0B,
                    sizeDp = 56,
                    portraitX = 0.84f,
                    portraitY = 0.56f,
                    landscapeX = 0.78f,
                    landscapeY = 0.52f,
                ),
                MagicButtonWidget(
                    id = "w_adv_jump",
                    label = "JUMP",
                    iconId = "jump",
                    actionType = MagicActionType.KEY,
                    primaryKeyCode = NativeCore.VKEY_SPACE,
                    shape = MagicWidgetShape.CIRCLE,
                    colorHex = 0xFFEF4444,
                    sizeDp = 62,
                    portraitX = 0.84f,
                    portraitY = 0.68f,
                    landscapeX = 0.88f,
                    landscapeY = 0.70f,
                ),
            ),
        ),
        MagicControlProfile(
            id = "tpl_arcade_shooter",
            name = "Arcade Shooter (Fire/SmartBomb/Pause)",
            widgets = listOf(
                MagicButtonWidget(
                    id = "w_arc_fire",
                    label = "TURBO",
                    iconId = "target",
                    actionType = MagicActionType.TURBO_KEY,
                    primaryKeyCode = NativeCore.VKEY_SPACE,
                    shape = MagicWidgetShape.CIRCLE,
                    colorHex = 0xFFEF4444,
                    sizeDp = 64,
                    portraitX = 0.84f,
                    portraitY = 0.62f,
                    landscapeX = 0.88f,
                    landscapeY = 0.44f,
                ),
                MagicButtonWidget(
                    id = "w_arc_bomb",
                    label = "BOMB",
                    iconId = "bomb",
                    actionType = MagicActionType.KEY,
                    primaryKeyCode = NativeCore.VKEY_B,
                    shape = MagicWidgetShape.HEXAGON,
                    colorHex = 0xFFF97316,
                    sizeDp = 58,
                    portraitX = 0.66f,
                    portraitY = 0.62f,
                    landscapeX = 0.76f,
                    landscapeY = 0.52f,
                ),
                MagicButtonWidget(
                    id = "w_arc_pause",
                    label = "PAUSE",
                    iconId = "pause",
                    actionType = MagicActionType.EMULATOR_ACTION,
                    emuAction = MagicEmulatorAction.PAUSE,
                    shape = MagicWidgetShape.PILL,
                    colorHex = 0xFF64748B,
                    sizeDp = 52,
                    portraitX = 0.50f,
                    portraitY = 0.54f,
                    landscapeX = 0.50f,
                    landscapeY = 0.14f,
                ),
            ),
        ),
        MagicControlProfile(
            id = "tpl_platformer",
            name = "Platformer (Left/Right/Jump/Action)",
            hideDefaultGamepad = true,
            widgets = listOf(
                MagicButtonWidget(
                    id = "w_plt_left",
                    label = "LEFT",
                    iconId = "left",
                    actionType = MagicActionType.KEY,
                    primaryKeyCode = NativeCore.VKEY_O,
                    shape = MagicWidgetShape.ROUNDED_SQUARE,
                    colorHex = 0xFF3B82F6,
                    sizeDp = 64,
                    portraitX = 0.14f,
                    portraitY = 0.76f,
                    landscapeX = 0.10f,
                    landscapeY = 0.72f,
                ),
                MagicButtonWidget(
                    id = "w_plt_right",
                    label = "RIGHT",
                    iconId = "right",
                    actionType = MagicActionType.KEY,
                    primaryKeyCode = NativeCore.VKEY_P,
                    shape = MagicWidgetShape.ROUNDED_SQUARE,
                    colorHex = 0xFF3B82F6,
                    sizeDp = 64,
                    portraitX = 0.30f,
                    portraitY = 0.76f,
                    landscapeX = 0.22f,
                    landscapeY = 0.72f,
                ),
                MagicButtonWidget(
                    id = "w_plt_jump",
                    label = "JUMP",
                    iconId = "jump",
                    actionType = MagicActionType.KEY,
                    primaryKeyCode = NativeCore.VKEY_Q,
                    shape = MagicWidgetShape.CIRCLE,
                    colorHex = 0xFF10B981,
                    sizeDp = 66,
                    portraitX = 0.85f,
                    portraitY = 0.70f,
                    landscapeX = 0.88f,
                    landscapeY = 0.64f,
                ),
                MagicButtonWidget(
                    id = "w_plt_act",
                    label = "ACT",
                    iconId = "bolt",
                    actionType = MagicActionType.KEY,
                    primaryKeyCode = NativeCore.VKEY_SPACE,
                    shape = MagicWidgetShape.CIRCLE,
                    colorHex = 0xFFF59E0B,
                    sizeDp = 60,
                    portraitX = 0.70f,
                    portraitY = 0.80f,
                    landscapeX = 0.76f,
                    landscapeY = 0.76f,
                ),
            ),
        ),
        MagicControlProfile(
            id = "tpl_text_quest",
            name = "Text Quest (N/S/E/W/Look/Take/Inv)",
            widgets = listOf(
                MagicButtonWidget(
                    id = "w_tq_n",
                    label = "N",
                    iconId = "jump",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "N\n",
                    shape = MagicWidgetShape.DIAMOND,
                    colorHex = 0xFF10B981,
                    sizeDp = 50,
                    portraitX = 0.20f,
                    portraitY = 0.56f,
                    landscapeX = 0.14f,
                    landscapeY = 0.38f,
                ),
                MagicButtonWidget(
                    id = "w_tq_s",
                    label = "S",
                    iconId = "crouch",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "S\n",
                    shape = MagicWidgetShape.DIAMOND,
                    colorHex = 0xFF10B981,
                    sizeDp = 50,
                    portraitX = 0.20f,
                    portraitY = 0.70f,
                    landscapeX = 0.14f,
                    landscapeY = 0.60f,
                ),
                MagicButtonWidget(
                    id = "w_tq_w",
                    label = "W",
                    iconId = "left",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "W\n",
                    shape = MagicWidgetShape.DIAMOND,
                    colorHex = 0xFF10B981,
                    sizeDp = 50,
                    portraitX = 0.10f,
                    portraitY = 0.63f,
                    landscapeX = 0.07f,
                    landscapeY = 0.49f,
                ),
                MagicButtonWidget(
                    id = "w_tq_e",
                    label = "E",
                    iconId = "right",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "E\n",
                    shape = MagicWidgetShape.DIAMOND,
                    colorHex = 0xFF10B981,
                    sizeDp = 50,
                    portraitX = 0.30f,
                    portraitY = 0.63f,
                    landscapeX = 0.21f,
                    landscapeY = 0.49f,
                ),
                MagicButtonWidget(
                    id = "w_tq_look",
                    label = "LOOK",
                    iconId = "look",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "LOOK\n",
                    shape = MagicWidgetShape.PILL,
                    colorHex = 0xFF06B6D4,
                    sizeDp = 54,
                    portraitX = 0.64f,
                    portraitY = 0.56f,
                    landscapeX = 0.78f,
                    landscapeY = 0.38f,
                ),
                MagicButtonWidget(
                    id = "w_tq_take",
                    label = "TAKE",
                    iconId = "pickup",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "TAKE ",
                    shape = MagicWidgetShape.PILL,
                    colorHex = 0xFF3B82F6,
                    sizeDp = 54,
                    portraitX = 0.84f,
                    portraitY = 0.56f,
                    landscapeX = 0.90f,
                    landscapeY = 0.38f,
                ),
                MagicButtonWidget(
                    id = "w_tq_inv",
                    label = "INV",
                    iconId = "inventory",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "I\n",
                    shape = MagicWidgetShape.ROUNDED_SQUARE,
                    colorHex = 0xFFF59E0B,
                    sizeDp = 54,
                    portraitX = 0.74f,
                    portraitY = 0.68f,
                    landscapeX = 0.84f,
                    landscapeY = 0.54f,
                ),
            ),
        ),
        MagicControlProfile(
            id = "tpl_trdos_basic",
            name = "TR-DOS / BASIC Utility (RUN/LIST/BREAK/ENTER)",
            widgets = listOf(
                MagicButtonWidget(
                    id = "w_bas_run",
                    label = "RUN",
                    iconId = "play",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "RUN\n",
                    shape = MagicWidgetShape.PILL,
                    colorHex = 0xFF10B981,
                    sizeDp = 56,
                    portraitX = 0.18f,
                    portraitY = 0.56f,
                    landscapeX = 0.20f,
                    landscapeY = 0.28f,
                ),
                MagicButtonWidget(
                    id = "w_bas_list",
                    label = "LIST",
                    iconId = "code",
                    actionType = MagicActionType.TEXT_MACRO,
                    macroText = "LIST\n",
                    shape = MagicWidgetShape.PILL,
                    colorHex = 0xFF3B82F6,
                    sizeDp = 56,
                    portraitX = 0.40f,
                    portraitY = 0.56f,
                    landscapeX = 0.34f,
                    landscapeY = 0.28f,
                ),
                MagicButtonWidget(
                    id = "w_bas_break",
                    label = "BREAK",
                    iconId = "stop",
                    actionType = MagicActionType.KEY_COMBO,
                    comboKeyCodes = listOf(NativeCore.VKEY_CAPS_SHIFT, NativeCore.VKEY_SPACE),
                    shape = MagicWidgetShape.ROUNDED_SQUARE,
                    colorHex = 0xFFEF4444,
                    sizeDp = 56,
                    portraitX = 0.64f,
                    portraitY = 0.56f,
                    landscapeX = 0.68f,
                    landscapeY = 0.28f,
                ),
                MagicButtonWidget(
                    id = "w_bas_enter",
                    label = "ENTER",
                    iconId = "terminal",
                    actionType = MagicActionType.KEY,
                    primaryKeyCode = NativeCore.VKEY_ENTER,
                    shape = MagicWidgetShape.PILL,
                    colorHex = 0xFF8B5CF6,
                    sizeDp = 56,
                    portraitX = 0.84f,
                    portraitY = 0.56f,
                    landscapeX = 0.82f,
                    landscapeY = 0.28f,
                ),
            ),
        ),
        MagicControlProfile(
            id = "tpl_empty",
            name = "Empty Custom Profile",
            widgets = emptyList(),
        ),
    )

    fun createFromTemplate(
        templateId: String,
        customName: String? = null,
        systemId: Int = NativeCore.SYS_ZX_SPECTRUM,
        context: Context? = null,
    ): MagicControlProfile {
        val template = getTemplates().firstOrNull { it.id == templateId } ?: getTemplates().last()
        val now = System.currentTimeMillis()
        val created = template.copy(
            id = "mp_${UUID.randomUUID().toString().take(8)}",
            name = customName?.trim()?.takeIf { it.isNotEmpty() } ?: template.name,
            systemId = systemId,
            widgets = template.widgets.mapIndexed { idx, w ->
                w.copy(id = "mw_${now.toString(36)}_${idx}_${UUID.randomUUID().toString().take(4)}")
            },
            updatedAtEpochMs = now,
        )
        return saveProfile(created, context)
    }

    fun saveProfile(profile: MagicControlProfile, context: Context? = null): MagicControlProfile {
        val updated = profile.copy(updatedAtEpochMs = System.currentTimeMillis())
        val current = _profilesFlow.value.toMutableList()
        val idx = current.indexOfFirst { it.id == updated.id }
        if (idx >= 0) {
            current[idx] = updated
        } else {
            current.add(updated)
        }
        persistProfiles(current, context)
        return updated
    }

    fun deleteProfile(profileId: String, context: Context? = null) {
        val updated = _profilesFlow.value.filterNot { it.id == profileId }
        persistProfiles(updated, context)
        val bindings = _romBindingsFlow.value.filterValues { it != profileId }
        if (bindings.size != _romBindingsFlow.value.size) {
            persistBindings(bindings, context)
        }
    }

    fun duplicateProfile(
        profileId: String,
        copySuffix: String = "Copy",
        context: Context? = null,
    ): MagicControlProfile? {
        val source = getProfileById(profileId) ?: return null
        val now = System.currentTimeMillis()
        val dup = source.copy(
            id = "mp_${UUID.randomUUID().toString().take(8)}",
            name = "${source.name} ($copySuffix)",
            widgets = source.widgets.mapIndexed { idx, w ->
                w.copy(id = "mw_${now.toString(36)}_${idx}_${UUID.randomUUID().toString().take(4)}")
            },
            updatedAtEpochMs = now,
        )
        return saveProfile(dup, context)
    }

    fun upsertWidget(
        profileId: String,
        widget: MagicButtonWidget,
        context: Context? = null,
    ): MagicControlProfile? {
        val profile = getProfileById(profileId) ?: return null
        val widgets = profile.widgets.toMutableList()
        val idx = widgets.indexOfFirst { it.id == widget.id }
        if (idx >= 0) {
            widgets[idx] = widget
        } else {
            widgets.add(widget)
        }
        return saveProfile(profile.copy(widgets = widgets), context)
    }

    fun removeWidget(
        profileId: String,
        widgetId: String,
        context: Context? = null,
    ): MagicControlProfile? {
        val profile = getProfileById(profileId) ?: return null
        val widgets = profile.widgets.filterNot { it.id == widgetId }
        return saveProfile(profile.copy(widgets = widgets), context)
    }

    fun getProfileById(profileId: String): MagicControlProfile? =
        _profilesFlow.value.firstOrNull { it.id == profileId }

    fun bindProfileToRom(romKey: String, profileId: String, context: Context? = null) {
        if (romKey.isBlank() || profileId.isBlank()) return
        val map = _romBindingsFlow.value.toMutableMap()
        map[romKey] = profileId
        persistBindings(map, context)
    }

    fun unbindRom(romKey: String, context: Context? = null) {
        if (romKey.isBlank()) return
        val map = _romBindingsFlow.value.toMutableMap()
        if (map.remove(romKey) != null) {
            persistBindings(map, context)
        }
    }

    fun getBoundProfileIdForRom(romKey: String): String? =
        _romBindingsFlow.value[romKey]

    fun getBoundProfileForRom(romKey: String): MagicControlProfile? {
        val id = _romBindingsFlow.value[romKey] ?: return null
        return getProfileById(id)
    }

    fun exportProfilesJson(profileIds: Set<String>? = null): String {
        val list = if (profileIds == null) {
            _profilesFlow.value
        } else {
            _profilesFlow.value.filter { it.id in profileIds }
        }
        return json.encodeToString(list)
    }

    fun importProfilesJson(
        rawJson: String,
        overwriteExistingIds: Boolean = false,
        context: Context? = null,
    ): List<MagicControlProfile> {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) return emptyList()

        val parsed: List<MagicControlProfile> = runCatching {
            json.decodeFromString<List<MagicControlProfile>>(trimmed)
        }.getOrElse {
            runCatching {
                listOf(json.decodeFromString<MagicControlProfile>(trimmed))
            }.getOrDefault(emptyList())
        }
        if (parsed.isEmpty()) return emptyList()

        val current = _profilesFlow.value.toMutableList()
        val imported = mutableListOf<MagicControlProfile>()
        val now = System.currentTimeMillis()
        for (item in parsed) {
            val existingIdx = current.indexOfFirst { it.id == item.id }
            val normalized = if (existingIdx >= 0 && !overwriteExistingIds) {
                item.copy(
                    id = "mp_${UUID.randomUUID().toString().take(8)}",
                    widgets = item.widgets.mapIndexed { idx, w ->
                        w.copy(id = "mw_${now.toString(36)}_${idx}_${UUID.randomUUID().toString().take(4)}")
                    },
                    updatedAtEpochMs = now,
                )
            } else {
                item.copy(
                    id = item.id.ifBlank { "mp_${UUID.randomUUID().toString().take(8)}" },
                    updatedAtEpochMs = now,
                )
            }
            if (existingIdx >= 0 && overwriteExistingIds) {
                current[existingIdx] = normalized
            } else {
                current.add(normalized)
            }
            imported.add(normalized)
        }
        persistProfiles(current, context)
        return imported
    }
}
