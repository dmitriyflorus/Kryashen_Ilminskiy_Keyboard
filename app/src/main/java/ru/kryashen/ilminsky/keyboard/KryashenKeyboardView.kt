package ru.kryashen.ilminsky.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import kotlin.math.abs

class KryashenKeyboardView(context: Context) : LinearLayout(context) {

    interface Listener {
        fun onCommitText(text: String)
        fun onBackspace()
        fun onEnter()
        fun onLanguageChanged(language: Language)
        fun onOpenImePicker()
        fun onMoveCursor(delta: Int)
    }

    private data class BoundKeyView(
        val spec: KeySpec,
        val container: FrameLayout,
        val mainLabel: TextView,
        val hintLabel: TextView?
    )

    var listener: Listener? = null

    private var language: Language = Language.KRYASHEN
    private var mode: KeyboardMode = KeyboardMode.LETTERS
    private var shiftState: ShiftState = ShiftState.OFF
    private var enterLabel: String = "↵"

    private val handler = Handler(Looper.getMainLooper())
    private val popupHelper = KeyboardPopupHelper(context)
    private val boundKeys = mutableListOf<BoundKeyView>()

    private var lastShiftTapTime = 0L
    private var activeLongPressRunnable: Runnable? = null
    private var activeBackspaceRunnable: Runnable? = null

    init {
        orientation = VERTICAL
        setBackgroundColor(ContextCompat.getColor(context, R.color.kb_background))
        val padH = dp(2)
        val padTop = dp(5)
        val padBottom = dp(6)
        setPadding(padH, padTop, padH, padBottom)
        rebuildLayout()
    }

    fun getLanguage(): Language = language
    fun getMode(): KeyboardMode = mode
    fun getShiftState(): ShiftState = shiftState

    fun setLanguage(newLanguage: Language) {
        if (language != newLanguage) {
            language = newLanguage
            mode = KeyboardMode.LETTERS
            rebuildLayout()
        }
    }

    fun setShiftState(newShift: ShiftState) {
        if (shiftState != newShift) {
            shiftState = newShift
            updateShiftVisuals()
        }
    }

    fun setEnterLabel(label: String) {
        if (enterLabel != label) {
            enterLabel = label
            boundKeys.firstOrNull { it.spec.type == KeyType.ENTER }?.mainLabel?.text = label
        }
    }

    fun dismissPopups() {
        cancelTimers()
        popupHelper.dismissAll()
    }

    private fun dp(value: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    private fun isShifted(): Boolean {
        return mode == KeyboardMode.LETTERS && shiftState != ShiftState.OFF
    }

    private fun formatKeyText(raw: String, isLetterKey: Boolean): String {
        return if (isLetterKey && isShifted()) KeyboardLayouts.toUpper(raw) else raw
    }

    private fun rebuildLayout() {
        dismissPopups()
        removeAllViews()
        boundKeys.clear()

        val rows = KeyboardLayouts.getRows(language, mode, enterLabel)
        val keyMarginH = dp(2)
        val rowGapV = dp(4)

        for (rowSpec in rows) {
            val rowHeight = if (rowSpec.isNumberRow) dp(38) else dp(47)
            val rowLayout = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, rowHeight).apply {
                    topMargin = rowGapV
                }
            }

            if (rowSpec.horizontalInsetFraction > 0f) {
                val insetPx = (resources.displayMetrics.widthPixels * rowSpec.horizontalInsetFraction).toInt()
                rowLayout.setPadding(insetPx, 0, insetPx, 0)
            }

            for (spec in rowSpec.keys) {
                val bound = createKeyView(spec, rowSpec.isNumberRow, keyMarginH)
                boundKeys.add(bound)
                rowLayout.addView(bound.container)
            }

            addView(rowLayout)
        }

        updateShiftVisuals()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createKeyView(spec: KeySpec, isNumberRow: Boolean, marginH: Int): BoundKeyView {
        val container = FrameLayout(context).apply {
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, spec.weight).apply {
                leftMargin = marginH
                rightMargin = marginH
            }
            background = getKeyBackground(spec)
            isClickable = true
        }

        val isLetterKey = spec.type == KeyType.CHAR && !isNumberRow && mode == KeyboardMode.LETTERS

        val mainText = TextView(context).apply {
            text = formatKeyText(spec.label, isLetterKey)
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(getKeyTextColor(spec))
            val spSize = when {
                isNumberRow -> 16f
                spec.type == KeyType.SPACE -> 13f
                spec.type == KeyType.MODE_SYMBOLS ||
                    spec.type == KeyType.MODE_SYMBOLS_ALT ||
                    spec.type == KeyType.MODE_LETTERS -> 14f
                spec.type == KeyType.SHIFT ||
                    spec.type == KeyType.BACKSPACE ||
                    spec.type == KeyType.ENTER -> 19f
                spec.type == KeyType.LANG_SWITCH -> 17f
                else -> 20f
            }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, spSize)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        container.addView(mainText)

        var hintText: TextView? = null
        if (spec.hint != null) {
            hintText = TextView(context).apply {
                text = formatKeyText(spec.hint, isLetterKey)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                setTextColor(ContextCompat.getColor(context, R.color.key_hint_text))
                includeFontPadding = false
                setPadding(0, dp(2), dp(4), 0)
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP or Gravity.END
                )
            }
            container.addView(hintText)
        }

        attachTouchHandler(container, spec, isNumberRow)

        return BoundKeyView(spec, container, mainText, hintText)
    }

    private fun getKeyBackground(spec: KeySpec) = when (spec.type) {
        KeyType.CHAR, KeyType.SPACE -> ContextCompat.getDrawable(context, R.drawable.key_bg_normal)
        KeyType.ENTER -> ContextCompat.getDrawable(context, R.drawable.key_bg_action)
        KeyType.SHIFT -> if (shiftState != ShiftState.OFF) {
            ContextCompat.getDrawable(context, R.drawable.key_bg_shift_active)
        } else {
            ContextCompat.getDrawable(context, R.drawable.key_bg_functional)
        }
        else -> ContextCompat.getDrawable(context, R.drawable.key_bg_functional)
    }

    private fun getKeyTextColor(spec: KeySpec): Int = when (spec.type) {
        KeyType.ENTER -> ContextCompat.getColor(context, R.color.key_action_text)
        KeyType.SHIFT -> if (shiftState != ShiftState.OFF) {
            ContextCompat.getColor(context, R.color.key_action_text)
        } else {
            ContextCompat.getColor(context, R.color.key_text)
        }
        KeyType.SPACE -> ContextCompat.getColor(context, R.color.key_hint_text)
        else -> ContextCompat.getColor(context, R.color.key_text)
    }

    private fun updateShiftVisuals() {
        val shifted = isShifted()
        for (bound in boundKeys) {
            val spec = bound.spec
            when (spec.type) {
                KeyType.CHAR -> {
                    val isLetter = mode == KeyboardMode.LETTERS && spec.label.length == 1 && spec.label[0].isLetter()
                    if (isLetter) {
                        bound.mainLabel.text = if (shifted) KeyboardLayouts.toUpper(spec.label) else spec.label
                        if (spec.hint != null) {
                            bound.hintLabel?.text = if (shifted) KeyboardLayouts.toUpper(spec.hint) else spec.hint
                        }
                    }
                }
                KeyType.SHIFT -> {
                    bound.mainLabel.text = when (shiftState) {
                        ShiftState.OFF -> "⇧"
                        ShiftState.ONCE -> "⬆"
                        ShiftState.CAPS_LOCK -> "⇪"
                    }
                    bound.container.background = getKeyBackground(spec)
                    bound.mainLabel.setTextColor(getKeyTextColor(spec))
                }
                else -> Unit
            }
        }
    }

    private fun getKeyLeftInKeyboard(keyView: View): Int {
        val parentRow = keyView.parent as? View ?: return keyView.left
        return keyView.left + parentRow.left
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachTouchHandler(view: View, spec: KeySpec, isNumberRow: Boolean) {
        when (spec.type) {
            KeyType.CHAR -> attachCharTouchHandler(view, spec, isNumberRow)
            KeyType.BACKSPACE -> attachBackspaceTouchHandler(view)
            KeyType.SPACE -> attachSpaceTouchHandler(view)
            KeyType.LANG_SWITCH -> attachLangSwitchTouchHandler(view)
            KeyType.SHIFT -> attachSimpleTapHandler(view) { handleShiftTap() }
            KeyType.MODE_SYMBOLS -> attachSimpleTapHandler(view) {
                mode = KeyboardMode.SYMBOLS_1
                rebuildLayout()
            }
            KeyType.MODE_SYMBOLS_ALT -> attachSimpleTapHandler(view) {
                mode = KeyboardMode.SYMBOLS_2
                rebuildLayout()
            }
            KeyType.MODE_LETTERS -> attachSimpleTapHandler(view) {
                mode = KeyboardMode.LETTERS
                rebuildLayout()
            }
            KeyType.ENTER -> attachSimpleTapHandler(view) {
                listener?.onEnter()
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachCharTouchHandler(view: View, spec: KeySpec, isNumberRow: Boolean) {
        val isLetter = !isNumberRow && mode == KeyboardMode.LETTERS && spec.label.length == 1 && spec.label[0].isLetter()

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    performKeyHaptic(v, HapticFeedbackConstants.KEYBOARD_TAP)

                    val displayChar = formatKeyText(spec.output, isLetter)
                    val keyLeft = getKeyLeftInKeyboard(v)
                    val kbWidth = width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels

                    popupHelper.showKeyPreview(v, keyLeft, kbWidth, displayChar)

                    if (spec.popupChars.isNotEmpty()) {
                        cancelPendingLongPress()
                        val popupList = spec.popupChars.map { formatKeyText(it, isLetter) }
                        val runnable = Runnable {
                            performKeyHaptic(v, HapticFeedbackConstants.LONG_PRESS)
                            popupHelper.showCharsPopup(v, keyLeft, kbWidth, popupList)
                        }
                        activeLongPressRunnable = runnable
                        handler.postDelayed(runnable, LONG_PRESS_DELAY_MS)
                    }
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (popupHelper.isCharsPopupShowing()) {
                        val touchXInKb = getKeyLeftInKeyboard(v) + event.x
                        popupHelper.updateSelectionByTouchX(touchXInKb)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    cancelPendingLongPress()
                    v.isPressed = false
                    val committed = if (popupHelper.isCharsPopupShowing()) {
                        popupHelper.getSelectedChar()
                    } else {
                        formatKeyText(spec.output, isLetter)
                    }
                    popupHelper.dismissAll()

                    if (!committed.isNullOrEmpty()) {
                        listener?.onCommitText(committed)
                        if (mode == KeyboardMode.LETTERS && shiftState == ShiftState.ONCE) {
                            shiftState = ShiftState.OFF
                            updateShiftVisuals()
                        }
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    cancelPendingLongPress()
                    v.isPressed = false
                    popupHelper.dismissAll()
                    true
                }

                else -> false
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachBackspaceTouchHandler(view: View) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    performKeyHaptic(v, HapticFeedbackConstants.KEYBOARD_TAP)
                    listener?.onBackspace()

                    cancelBackspaceRepeat()
                    val repeatRunnable = object : Runnable {
                        override fun run() {
                            listener?.onBackspace()
                            handler.postDelayed(this, BACKSPACE_REPEAT_INTERVAL_MS)
                        }
                    }
                    activeBackspaceRunnable = repeatRunnable
                    handler.postDelayed(repeatRunnable, BACKSPACE_REPEAT_START_MS)
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    cancelBackspaceRepeat()
                    v.isPressed = false
                    true
                }

                else -> false
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachSpaceTouchHandler(view: View) {
        val swipeStepPx = dp(18).toFloat()
        var downX = 0f
        var lastCursorX = 0f
        var swipingCursor = false

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    performKeyHaptic(v, HapticFeedbackConstants.KEYBOARD_TAP)
                    downX = event.x
                    lastCursorX = event.x
                    swipingCursor = false
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val deltaFromLast = event.x - lastCursorX
                    if (!swipingCursor && abs(event.x - downX) >= swipeStepPx) {
                        swipingCursor = true
                    }
                    if (swipingCursor && abs(deltaFromLast) >= swipeStepPx) {
                        val steps = (deltaFromLast / swipeStepPx).toInt()
                        if (steps != 0) {
                            val dir = if (steps > 0) 1 else -1
                            repeat(abs(steps)) {
                                listener?.onMoveCursor(dir)
                            }
                            performKeyHaptic(v, HapticFeedbackConstants.KEYBOARD_TAP)
                            lastCursorX += steps * swipeStepPx
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    if (!swipingCursor) {
                        listener?.onCommitText(" ")
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    true
                }

                else -> false
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachLangSwitchTouchHandler(view: View) {
        var longPressHandled = false

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    longPressHandled = false
                    performKeyHaptic(v, HapticFeedbackConstants.KEYBOARD_TAP)

                    cancelPendingLongPress()
                    val runnable = Runnable {
                        longPressHandled = true
                        v.isPressed = false
                        performKeyHaptic(v, HapticFeedbackConstants.LONG_PRESS)
                        listener?.onOpenImePicker()
                    }
                    activeLongPressRunnable = runnable
                    handler.postDelayed(runnable, IME_PICKER_HOLD_MS)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    cancelPendingLongPress()
                    v.isPressed = false
                    if (!longPressHandled) {
                        language = if (language == Language.KRYASHEN) Language.ENGLISH else Language.KRYASHEN
                        mode = KeyboardMode.LETTERS
                        listener?.onLanguageChanged(language)
                        rebuildLayout()
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    cancelPendingLongPress()
                    v.isPressed = false
                    true
                }

                else -> false
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachSimpleTapHandler(view: View, action: () -> Unit) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    performKeyHaptic(v, HapticFeedbackConstants.KEYBOARD_TAP)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    action()
                    true
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    true
                }
                else -> false
            }
        }
    }

    private fun handleShiftTap() {
        val now = System.currentTimeMillis()
        shiftState = when (shiftState) {
            ShiftState.CAPS_LOCK -> ShiftState.OFF
            ShiftState.ONCE -> if (now - lastShiftTapTime <= DOUBLE_TAP_CAPS_MS) {
                ShiftState.CAPS_LOCK
            } else {
                ShiftState.OFF
            }
            ShiftState.OFF -> {
                lastShiftTapTime = now
                ShiftState.ONCE
            }
        }
        updateShiftVisuals()
    }

    private fun performKeyHaptic(view: View, constant: Int) {
        view.performHapticFeedback(constant, HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING)
    }

    private fun cancelPendingLongPress() {
        activeLongPressRunnable?.let { handler.removeCallbacks(it) }
        activeLongPressRunnable = null
    }

    private fun cancelBackspaceRepeat() {
        activeBackspaceRunnable?.let { handler.removeCallbacks(it) }
        activeBackspaceRunnable = null
    }

    private fun cancelTimers() {
        cancelPendingLongPress()
        cancelBackspaceRepeat()
    }

    companion object {
        private const val LONG_PRESS_DELAY_MS = 280L
        private const val IME_PICKER_HOLD_MS = 420L
        private const val BACKSPACE_REPEAT_START_MS = 350L
        private const val BACKSPACE_REPEAT_INTERVAL_MS = 60L
        private const val DOUBLE_TAP_CAPS_MS = 360L
    }
}
