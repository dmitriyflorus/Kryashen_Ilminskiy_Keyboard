package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.content.ContextCompat

class KeyboardPopupHelper(private val context: Context) {

    data class CharsPopupLayout(
        val clampedLeftInKeyboard: Int,
        val itemWidthPx: Int,
        val count: Int
    )

    private var previewPopup: PopupWindow? = null
    private var charsPopup: PopupWindow? = null
    private var charViews: List<TextView> = emptyList()
    private var currentChars: List<String> = emptyList()
    private var selectedIndex: Int = 0
    private var currentLayout: CharsPopupLayout? = null

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics
        ).toInt()
    }

    fun showKeyPreview(anchor: View, keyLeftInKeyboard: Int, keyboardWidth: Int, text: String) {
        dismissPreview()
        if (isCharsPopupShowing()) return

        val widthPx = maxOf(anchor.width + dp(12), dp(46))
        val heightPx = dp(52)
        val gapPx = dp(6)
        val marginPx = dp(4)

        val tv = TextView(context).apply {
            this.text = text
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            setTextColor(ContextCompat.getColor(context, R.color.key_text))
            background = ContextCompat.getDrawable(context, R.drawable.popup_bg)
            elevation = dp(4).toFloat()
        }

        val popup = PopupWindow(tv, widthPx, heightPx, false).apply {
            isTouchable = false
            isOutsideTouchable = false
            inputMethodMode = PopupWindow.INPUT_METHOD_NOT_NEEDED
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                isIsClippedToScreen(false)
            }
        }

        val desiredLeft = keyLeftInKeyboard + (anchor.width - widthPx) / 2
        val maxLeft = (keyboardWidth - widthPx - marginPx).coerceAtLeast(marginPx)
        val clampedLeft = desiredLeft.coerceIn(marginPx, maxLeft)
        val xOff = clampedLeft - keyLeftInKeyboard
        val yOff = -(anchor.height + heightPx + gapPx)

        try {
            popup.showAsDropDown(anchor, xOff, yOff)
            previewPopup = popup
        } catch (_: Exception) {
            // Window may be detaching
        }
    }

    fun showCharsPopup(
        anchor: View,
        keyLeftInKeyboard: Int,
        keyboardWidth: Int,
        chars: List<String>
    ): CharsPopupLayout? {
        dismissAll()
        if (chars.isEmpty()) return null

        val itemWidthPx = dp(44)
        val itemHeightPx = dp(48)
        val padPx = dp(4)
        val gapPx = dp(8)
        val marginPx = dp(4)

        val totalWidthPx = chars.size * itemWidthPx + padPx * 2
        val totalHeightPx = itemHeightPx + padPx * 2

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(padPx, padPx, padPx, padPx)
            background = ContextCompat.getDrawable(context, R.drawable.popup_bg)
            elevation = dp(6).toFloat()
        }

        val views = mutableListOf<TextView>()
        for (ch in chars) {
            val tv = TextView(context).apply {
                text = ch
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
                layoutParams = LinearLayout.LayoutParams(itemWidthPx, itemHeightPx)
            }
            views.add(tv)
            container.addView(tv)
        }

        charViews = views
        currentChars = chars
        selectedIndex = 0
        applySelectionStyles()

        val popup = PopupWindow(container, totalWidthPx, totalHeightPx, false).apply {
            isTouchable = false
            isOutsideTouchable = false
            inputMethodMode = PopupWindow.INPUT_METHOD_NOT_NEEDED
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                isIsClippedToScreen(false)
            }
        }

        val desiredLeft = keyLeftInKeyboard + (anchor.width - totalWidthPx) / 2
        val maxLeft = (keyboardWidth - totalWidthPx - marginPx).coerceAtLeast(marginPx)
        val clampedLeft = desiredLeft.coerceIn(marginPx, maxLeft)
        val xOff = clampedLeft - keyLeftInKeyboard
        val yOff = -(anchor.height + totalHeightPx + gapPx)

        return try {
            popup.showAsDropDown(anchor, xOff, yOff)
            charsPopup = popup
            CharsPopupLayout(clampedLeft + padPx, itemWidthPx, chars.size).also {
                currentLayout = it
            }
        } catch (_: Exception) {
            null
        }
    }

    fun updateSelectionByTouchX(touchXInKeyboard: Float) {
        val layout = currentLayout ?: return
        if (currentChars.isEmpty()) return
        val relX = touchXInKeyboard - layout.clampedLeftInKeyboard
        val newIndex = (relX / layout.itemWidthPx).toInt().coerceIn(0, layout.count - 1)
        if (newIndex != selectedIndex) {
            selectedIndex = newIndex
            applySelectionStyles()
        }
    }

    fun getSelectedChar(): String? {
        return currentChars.getOrNull(selectedIndex)
    }

    fun isCharsPopupShowing(): Boolean {
        return charsPopup?.isShowing == true
    }

    fun dismissPreview() {
        try {
            if (previewPopup?.isShowing == true) {
                previewPopup?.dismiss()
            }
        } catch (_: Exception) {
        }
        previewPopup = null
    }

    fun dismissAll() {
        dismissPreview()
        try {
            if (charsPopup?.isShowing == true) {
                charsPopup?.dismiss()
            }
        } catch (_: Exception) {
        }
        charsPopup = null
        charViews = emptyList()
        currentChars = emptyList()
        currentLayout = null
        selectedIndex = 0
    }

    private fun applySelectionStyles() {
        val normalColor = ContextCompat.getColor(context, R.color.key_text)
        val selectedColor = ContextCompat.getColor(context, R.color.popup_selected_text)
        val selectedBg = ContextCompat.getDrawable(context, R.drawable.popup_item_selected)

        charViews.forEachIndexed { idx, tv ->
            if (idx == selectedIndex) {
                tv.background = selectedBg?.constantState?.newDrawable()?.mutate() ?: selectedBg
                tv.setTextColor(selectedColor)
            } else {
                tv.background = null
                tv.setTextColor(normalColor)
            }
        }
    }

    private fun PopupWindow.isIsClippedToScreen(clipped: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            isClippingEnabled = clipped
        }
    }
}
