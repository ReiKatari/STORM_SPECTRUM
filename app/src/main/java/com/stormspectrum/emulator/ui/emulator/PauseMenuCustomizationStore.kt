package com.stormspectrum.emulator.ui.emulator

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.preference.PreferenceManager

data class PauseTileDefinition(
    val key: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
    val isExtended: Boolean = false,
)

class PauseMenuCustomizationStore(
    private val context: Context,
) {
    private val prefs by lazy { PreferenceManager.getDefaultSharedPreferences(context) }

    companion object {
        const val KEY_CUSTOM_ORDER = "pause_menu_custom_order"
        const val KEY_HIDDEN_ITEMS = "pause_menu_hidden_items"
        const val KEY_INDIVIDUALLY_PINNED = "pause_menu_individually_pinned"
        const val PROTECTED_SETTINGS_KEY = "settings"

        val DEFAULT_EXTENDED_TILE_KEYS: Set<String> = setOf(
            "slots",
            "video",
            "audio",
            "core_engine",
            "ram_finder",
            "screenshot",
            "layout_editor",
            "reset",
        )
    }

    data class CustomizationStats(
        val totalAvailable: Int,
        val visibleCount: Int,
        val hiddenCount: Int,
        val hasCustomOrder: Boolean,
    )

    fun isProtectedKey(key: String): Boolean = key == PROTECTED_SETTINGS_KEY

    fun isExtendedKey(key: String): Boolean = key in DEFAULT_EXTENDED_TILE_KEYS

    fun getCustomOrder(): List<String> {
        val raw = prefs.getString(KEY_CUSTOM_ORDER, null) ?: return emptyList()
        return raw.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    fun saveCustomOrder(order: List<String>) {
        prefs.edit().putString(KEY_CUSTOM_ORDER, order.joinToString(",")).apply()
    }

    fun getHiddenItems(): Set<String> {
        return prefs.getStringSet(KEY_HIDDEN_ITEMS, emptySet())?.toSet() ?: emptySet()
    }

    fun saveHiddenItems(hidden: Set<String>) {
        // Enforce protection: SETTINGS can never be hidden
        val safeHidden = hidden.filterNot { isProtectedKey(it) }.toSet()
        prefs.edit().putStringSet(KEY_HIDDEN_ITEMS, safeHidden).apply()
    }

    fun getIndividuallyPinned(): Set<String> {
        return prefs.getStringSet(KEY_INDIVIDUALLY_PINNED, emptySet())?.toSet() ?: emptySet()
    }

    fun saveIndividuallyPinned(pinned: Set<String>) {
        prefs.edit().putStringSet(KEY_INDIVIDUALLY_PINNED, pinned.toSet()).apply()
    }

    fun resetToDefaults() {
        prefs.edit()
            .remove(KEY_CUSTOM_ORDER)
            .remove(KEY_HIDDEN_ITEMS)
            .remove(KEY_INDIVIDUALLY_PINNED)
            .apply()
    }

    fun isKeyVisible(
        key: String,
        isExtendedEnabled: Boolean,
        hiddenItems: Set<String> = getHiddenItems(),
        individuallyPinned: Set<String> = getIndividuallyPinned(),
    ): Boolean {
        if (isProtectedKey(key)) return true
        if (key in hiddenItems) return false
        if (!isExtendedKey(key)) return true
        if (isExtendedEnabled) return true
        return key in individuallyPinned
    }

    fun <T> getVisibleOrderedItems(
        availableItems: List<T>,
        isExtendedEnabled: Boolean,
        keySelector: (T) -> String,
    ): List<T> {
        val customOrder = getCustomOrder()
        val orderMap = customOrder.mapIndexed { index, name -> name to index }.toMap()

        val sorted = if (customOrder.isNotEmpty()) {
            availableItems.sortedWith { a, b ->
                val idxA = orderMap[keySelector(a)] ?: Int.MAX_VALUE
                val idxB = orderMap[keySelector(b)] ?: Int.MAX_VALUE
                if (idxA != idxB) idxA.compareTo(idxB)
                else availableItems.indexOf(a).compareTo(availableItems.indexOf(b))
            }
        } else {
            availableItems
        }

        val hidden = getHiddenItems()
        val pinned = getIndividuallyPinned()
        return sorted.filter { isKeyVisible(keySelector(it), isExtendedEnabled, hidden, pinned) }
    }

    fun getStats(availableKeys: List<String>, isExtendedEnabled: Boolean): CustomizationStats {
        val visible = getVisibleOrderedItems(availableKeys, isExtendedEnabled) { it }
        return CustomizationStats(
            totalAvailable = availableKeys.size,
            visibleCount = visible.size,
            hiddenCount = getHiddenItems().size,
            hasCustomOrder = getCustomOrder().isNotEmpty(),
        )
    }
}
