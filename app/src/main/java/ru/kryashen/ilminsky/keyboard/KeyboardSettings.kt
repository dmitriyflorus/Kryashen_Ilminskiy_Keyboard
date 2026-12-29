package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.content.SharedPreferences

data class KeyboardConfig(
    val keyHeightPercent: Int = 100,
    val longPressDelayMs: Long = 240L,
    val hapticEnabled: Boolean = true,
    val swipeUpForAccent: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val showToolbar: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val autocorrectEnabled: Boolean = true,
    val materialYouEnabled: Boolean = true,
    val yatFirstOnE: Boolean = true
)

class KeyboardSettings(context: Context) {

    val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): KeyboardConfig {
        return KeyboardConfig(
            keyHeightPercent = prefs.getInt(KEY_HEIGHT_PERCENT, 100).coerceIn(80, 130),
            longPressDelayMs = prefs.getLong(KEY_LONG_PRESS_MS, 240L).coerceIn(150L, 500L),
            hapticEnabled = prefs.getBoolean(KEY_HAPTIC, true),
            swipeUpForAccent = prefs.getBoolean(KEY_SWIPE_UP, true),
            doubleSpacePeriod = prefs.getBoolean(KEY_DOUBLE_SPACE, true),
            showToolbar = prefs.getBoolean(KEY_TOOLBAR, true),
            suggestionsEnabled = prefs.getBoolean(KEY_SUGGESTIONS, true),
            autocorrectEnabled = prefs.getBoolean(KEY_AUTOCORRECT, true),
            materialYouEnabled = prefs.getBoolean(KEY_MATERIAL_YOU, true),
            yatFirstOnE = prefs.getBoolean(KEY_YAT_FIRST, true)
        )
    }

    fun setKeyHeightPercent(value: Int) {
        prefs.edit().putInt(KEY_HEIGHT_PERCENT, value.coerceIn(80, 130)).apply()
    }

    fun setLongPressDelayMs(value: Long) {
        prefs.edit().putLong(KEY_LONG_PRESS_MS, value.coerceIn(150L, 500L)).apply()
    }

    fun setHapticEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
    }

    fun setSwipeUpForAccent(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SWIPE_UP, enabled).apply()
    }

    fun setDoubleSpacePeriod(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DOUBLE_SPACE, enabled).apply()
    }

    fun setShowToolbar(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_TOOLBAR, enabled).apply()
    }

    fun setSuggestionsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SUGGESTIONS, enabled).apply()
    }

    fun setAutocorrectEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTOCORRECT, enabled).apply()
    }

    fun setMaterialYouEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MATERIAL_YOU, enabled).apply()
    }

    fun setYatFirstOnE(yatFirst: Boolean) {
        prefs.edit().putBoolean(KEY_YAT_FIRST, yatFirst).apply()
    }

    companion object {
        private const val PREFS_NAME = "kryashen_keyboard_prefs"
        private const val KEY_HEIGHT_PERCENT = "key_height_percent"
        private const val KEY_LONG_PRESS_MS = "long_press_ms"
        private const val KEY_HAPTIC = "haptic_enabled"
        private const val KEY_SWIPE_UP = "swipe_up_accent"
        private const val KEY_DOUBLE_SPACE = "double_space_period"
        private const val KEY_TOOLBAR = "show_toolbar"
        private const val KEY_SUGGESTIONS = "suggestions_enabled"
        private const val KEY_AUTOCORRECT = "autocorrect_enabled"
        private const val KEY_MATERIAL_YOU = "material_you_enabled"
        private const val KEY_YAT_FIRST = "yat_first_on_e"
    }
}
