package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.content.SharedPreferences

enum class LongPressOrder(val id: String) {
    LETTERS_FIRST("letters_first"),
    SYMBOL_FIRST("symbol_first");

    companion object {
        fun fromId(id: String?): LongPressOrder =
            entries.firstOrNull { it.id == id } ?: LETTERS_FIRST
    }
}

enum class GlassThemeId(val id: String, val title: String) {
    OBSIDIAN("obsidian", "Тёмное стекло (Obsidian)"),
    KRYASHEN("kryashen", "Кряшенское стекло (Сюрякя)"),
    FROST("frost", "Светлое стекло (Frost)"),
    AURORA("aurora", "Аврора (Глубокое стекло)"),
    MATERIAL_YOU("material_you", "Системное стекло (Material You)");

    companion object {
        fun fromId(id: String?): GlassThemeId =
            entries.firstOrNull { it.id == id } ?: OBSIDIAN
    }
}

class Prefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences("kryashen_kb_prefs", Context.MODE_PRIVATE)

    var glassTheme: GlassThemeId
        get() = GlassThemeId.fromId(sp.getString("glass_theme", GlassThemeId.KRYASHEN.id))
        set(value) = sp.edit().putString("glass_theme", value.id).apply()

    var longPressOrder: LongPressOrder
        get() = LongPressOrder.fromId(sp.getString("long_press_order", LongPressOrder.LETTERS_FIRST.id))
        set(value) = sp.edit().putString("long_press_order", value.id).apply()

    var showNumberRow: Boolean
        get() = sp.getBoolean("show_number_row", true)
        set(value) = sp.edit().putBoolean("show_number_row", value).apply()

    var suggestionsEnabled: Boolean
        get() = sp.getBoolean("suggestions_enabled", true)
        set(value) = sp.edit().putBoolean("suggestions_enabled", value).apply()

    var autoCorrectEnabled: Boolean
        get() = sp.getBoolean("autocorrect_enabled", true)
        set(value) = sp.edit().putBoolean("autocorrect_enabled", value).apply()

    var smartHitboxesEnabled: Boolean
        get() = sp.getBoolean("smart_hitboxes_enabled", true)
        set(value) = sp.edit().putBoolean("smart_hitboxes_enabled", value).apply()

    var hapticEnabled: Boolean
        get() = sp.getBoolean("haptic_enabled", true)
        set(value) = sp.edit().putBoolean("haptic_enabled", value).apply()

    var doubleSpacePeriod: Boolean
        get() = sp.getBoolean("double_space_period", true)
        set(value) = sp.edit().putBoolean("double_space_period", value).apply()

    var autoCapEnabled: Boolean
        get() = sp.getBoolean("autocap_enabled", true)
        set(value) = sp.edit().putBoolean("autocap_enabled", value).apply()

    var keyHeightScale: Float
        get() = sp.getFloat("key_height_scale", 1.0f).coerceIn(0.85f, 1.20f)
        set(value) = sp.edit().putFloat("key_height_scale", value.coerceIn(0.85f, 1.20f)).apply()

    var longPressDelayMs: Long
        get() = sp.getLong("long_press_delay_ms", 300L).coerceIn(180L, 600L)
        set(value) = sp.edit().putLong("long_press_delay_ms", value.coerceIn(180L, 600L)).apply()

    var currentLanguage: String
        get() = sp.getString("current_language", "kryashen") ?: "kryashen"
        set(value) = sp.edit().putString("current_language", value).apply()

    fun cycleTheme(): GlassThemeId {
        val list = GlassThemeId.entries
        val next = list[(list.indexOf(glassTheme) + 1) % list.size]
        glassTheme = next
        return next
    }
}
