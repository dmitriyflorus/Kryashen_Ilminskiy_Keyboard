package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.content.res.Configuration
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import androidx.core.content.ContextCompat

data class KeyboardPalette(
    val kbBackground: Int,
    val toolbarBackground: Int,
    val chipBackground: Int,
    val keyBg: Int,
    val keyBgPressed: Int,
    val keyFuncBg: Int,
    val keyFuncBgPressed: Int,
    val keyActionBg: Int,
    val keyActionBgPressed: Int,
    val keyShiftActiveBg: Int,
    val keyText: Int,
    val keyHintText: Int,
    val keyActionText: Int,
    val popupBg: Int,
    val popupBorder: Int,
    val popupSelectedBg: Int,
    val popupSelectedText: Int
)

object KeyboardThemeResolver {

    fun resolve(context: Context, useMaterialYou: Boolean): KeyboardPalette {
        if (useMaterialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val nightFlags = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            val isDark = nightFlags == Configuration.UI_MODE_NIGHT_YES
            return if (isDark) resolveMaterialYouDark(context) else resolveMaterialYouLight(context)
        }
        return resolveStatic(context)
    }

    private fun resolveStatic(context: Context): KeyboardPalette {
        return KeyboardPalette(
            kbBackground = ContextCompat.getColor(context, R.color.kb_background),
            toolbarBackground = ContextCompat.getColor(context, R.color.toolbar_bg),
            chipBackground = ContextCompat.getColor(context, R.color.chip_bg),
            keyBg = ContextCompat.getColor(context, R.color.key_bg),
            keyBgPressed = ContextCompat.getColor(context, R.color.key_bg_pressed),
            keyFuncBg = ContextCompat.getColor(context, R.color.key_func_bg),
            keyFuncBgPressed = ContextCompat.getColor(context, R.color.key_func_bg_pressed),
            keyActionBg = ContextCompat.getColor(context, R.color.key_action_bg),
            keyActionBgPressed = ContextCompat.getColor(context, R.color.key_action_bg_pressed),
            keyShiftActiveBg = ContextCompat.getColor(context, R.color.key_shift_active_bg),
            keyText = ContextCompat.getColor(context, R.color.key_text),
            keyHintText = ContextCompat.getColor(context, R.color.key_hint_text),
            keyActionText = ContextCompat.getColor(context, R.color.key_action_text),
            popupBg = ContextCompat.getColor(context, R.color.popup_bg),
            popupBorder = ContextCompat.getColor(context, R.color.popup_border),
            popupSelectedBg = ContextCompat.getColor(context, R.color.popup_selected_bg),
            popupSelectedText = ContextCompat.getColor(context, R.color.popup_selected_text)
        )
    }

    private fun resolveMaterialYouLight(context: Context): KeyboardPalette {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            KeyboardPalette(
                kbBackground = ContextCompat.getColor(context, android.R.color.system_neutral2_50),
                toolbarBackground = ContextCompat.getColor(context, android.R.color.system_neutral2_100),
                chipBackground = ContextCompat.getColor(context, android.R.color.system_neutral1_0),
                keyBg = ContextCompat.getColor(context, android.R.color.system_neutral1_0),
                keyBgPressed = ContextCompat.getColor(context, android.R.color.system_accent2_100),
                keyFuncBg = ContextCompat.getColor(context, android.R.color.system_accent2_100),
                keyFuncBgPressed = ContextCompat.getColor(context, android.R.color.system_accent2_200),
                keyActionBg = ContextCompat.getColor(context, android.R.color.system_accent1_600),
                keyActionBgPressed = ContextCompat.getColor(context, android.R.color.system_accent1_700),
                keyShiftActiveBg = ContextCompat.getColor(context, android.R.color.system_accent1_600),
                keyText = ContextCompat.getColor(context, android.R.color.system_neutral1_900),
                keyHintText = ContextCompat.getColor(context, android.R.color.system_neutral2_600),
                keyActionText = ContextCompat.getColor(context, android.R.color.system_neutral1_0),
                popupBg = ContextCompat.getColor(context, android.R.color.system_neutral1_0),
                popupBorder = ContextCompat.getColor(context, android.R.color.system_neutral2_200),
                popupSelectedBg = ContextCompat.getColor(context, android.R.color.system_accent1_600),
                popupSelectedText = ContextCompat.getColor(context, android.R.color.system_neutral1_0)
            )
        } else {
            resolveStatic(context)
        }
    }

    private fun resolveMaterialYouDark(context: Context): KeyboardPalette {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            KeyboardPalette(
                kbBackground = ContextCompat.getColor(context, android.R.color.system_neutral1_900),
                toolbarBackground = ContextCompat.getColor(context, android.R.color.system_neutral2_900),
                chipBackground = ContextCompat.getColor(context, android.R.color.system_neutral2_800),
                keyBg = ContextCompat.getColor(context, android.R.color.system_neutral2_800),
                keyBgPressed = ContextCompat.getColor(context, android.R.color.system_neutral2_700),
                keyFuncBg = ContextCompat.getColor(context, android.R.color.system_accent2_800),
                keyFuncBgPressed = ContextCompat.getColor(context, android.R.color.system_accent2_700),
                keyActionBg = ContextCompat.getColor(context, android.R.color.system_accent1_200),
                keyActionBgPressed = ContextCompat.getColor(context, android.R.color.system_accent1_300),
                keyShiftActiveBg = ContextCompat.getColor(context, android.R.color.system_accent1_200),
                keyText = ContextCompat.getColor(context, android.R.color.system_neutral1_50),
                keyHintText = ContextCompat.getColor(context, android.R.color.system_neutral2_300),
                keyActionText = ContextCompat.getColor(context, android.R.color.system_accent1_900),
                popupBg = ContextCompat.getColor(context, android.R.color.system_neutral2_800),
                popupBorder = ContextCompat.getColor(context, android.R.color.system_neutral2_600),
                popupSelectedBg = ContextCompat.getColor(context, android.R.color.system_accent1_200),
                popupSelectedText = ContextCompat.getColor(context, android.R.color.system_accent1_900)
            )
        } else {
            resolveStatic(context)
        }
    }

    fun makeKeyDrawable(
        normalColor: Int,
        pressedColor: Int,
        radiusPx: Float,
        strokeWidthPx: Int = 0,
        strokeColor: Int = 0
    ): Drawable {
        val pressed = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(pressedColor)
            if (strokeWidthPx > 0) {
                setStroke(strokeWidthPx, strokeColor)
            }
        }
        val normal = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(normalColor)
            if (strokeWidthPx > 0) {
                setStroke(strokeWidthPx, strokeColor)
            }
        }
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), normal)
        }
    }

    fun makeSolidDrawable(color: Int, radiusPx: Float, strokeWidthPx: Int = 0, strokeColor: Int = 0): Drawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(color)
            if (strokeWidthPx > 0) {
                setStroke(strokeWidthPx, strokeColor)
            }
        }
    }
}
