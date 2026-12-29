package ru.kryashen.ilminsky.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.abs
import kotlin.math.roundToInt

class KryashenKeyboardView(
    context: Context,
    initialConfig: KeyboardConfig
) : LinearLayout(context) {

    interface Listener {
        fun onCommitText(text: String)
        fun onBackspace()
        fun onDeleteWord()
        fun onDoubleSpacePeriod(): Boolean
        fun onEnter()
        fun onLanguageChanged(language: Language)
        fun onOpenImePicker()
        fun onMoveCursor(delta: Int)
        fun onOpenSettings()
        fun onClearClipboardHistory()
    }

    private data class BoundKeyView(
        val spec: KeySpec,
        val container: FrameLayout,
        val mainLabel: TextView,
        val hintLabel: TextView?
    )

    var listener: Listener? = null

    private var config: KeyboardConfig = initialConfig
    private var palette: KeyboardPalette = KeyboardThemeResolver.resolve(context, initialConfig.materialYouEnabled)
    private var language: Language = Language.KRYASHEN
    private var mode: KeyboardMode = KeyboardMode.LETTERS
    private var shiftState: ShiftState = ShiftState.OFF
    private var enterLabel: String = "↵"
    private var showingClipboardPanel: Boolean = false
    private var clipboardHistory: List<String> = emptyList()

    private val handler = Handler(Looper.getMainLooper())
    private val popupHelper = KeyboardPopupHelper(context, palette)
    private val boundKeys = mutableListOf<BoundKeyView>()

    private var lastShiftTapTime = 0L
    private var lastSpaceTapTime = 0L
    private var activeLongPressRunnable: Runnable? = null
    private var activeBackspaceRunnable: Runnable? = null

    init {
        orientation = VERTICAL
        setBackgroundColor(palette.kbBackground)
        setPadding(dp(2), dp(2), dp(2), dp(6))
        rebuildView()
    }

    fun getLanguage(): Language = language
    fun getMode(): KeyboardMode = mode
    fun getShiftState(): ShiftState = shiftState

    fun applyConfig(newConfig: KeyboardConfig) {
        config = newConfig
        palette = KeyboardThemeResolver.resolve(context, config.materialYouEnabled)
        popupHelper.setPalette(palette)
        setBackgroundColor(palette.kbBackground)
        rebuildView()
    }

    fun refreshTheme() {
        palette = KeyboardThemeResolver.resolve(context, config.materialYouEnabled)
        popupHelper.setPalette(palette)
        setBackgroundColor(palette.kbBackground)
        rebuildView()
    }

    fun setClipboardHistory(items: List<String>) {
        if (clipboardHistory != items) {
            clipboardHistory = items
            if (config.showToolbar || showingClipboardPanel) {
                rebuildView()
            }
        }
    }

    fun setLanguage(newLanguage: Language) {
        if (language != newLanguage) {
            language = newLanguage
            if (mode != KeyboardMode.NUMPAD) {
                mode = KeyboardMode.LETTERS
            }
            showingClipboardPanel = false
            rebuildView()
        }
    }

    fun setMode(newMode: KeyboardMode) {
        if (mode != newMode || showingClipboardPanel) {
            mode = newMode
            showingClipboardPanel = false
            rebuildView()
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

    private fun scaledDp(baseDp: Int): Int {
        return dp((baseDp * config.keyHeightPercent / 100f).roundToInt())
    }

    private fun isShifted(): Boolean {
        return mode == KeyboardMode.LETTERS && shiftState != ShiftState.OFF
    }

    private fun formatKeyText(raw: String, isLetterKey: Boolean): String {
        return if (isLetterKey && isShifted()) KeyboardLayouts.toUpper(raw) else raw
    }

    private fun rebuildView() {
        dismissPopups()
        removeAllViews()
        boundKeys.clear()

        if (config.showToolbar) {
            addView(buildToolbarView())
        }

        if (showingClipboardPanel) {
            addView(buildClipboardPanelView())
            return
        }

        val rows = KeyboardLayouts.getRows(language, mode, enterLabel, config.yatFirstOnE)
        val keyMarginH = dp(2)
        val rowGapV = dp(4)
        val isFourRowMode = rows.size == 4

        for (rowSpec in rows) {
            val baseHeight = when {
                rowSpec.isCompactRow -> 38
                isFourRowMode -> 52
                else -> 47
            }
            val rowHeight = scaledDp(baseHeight)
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
                val bound = createKeyView(spec, rowSpec.isCompactRow, keyMarginH)
                boundKeys.add(bound)
                rowLayout.addView(bound.container)
            }

            addView(rowLayout)
        }

        updateShiftVisuals()
    }

    private fun buildToolbarView(): View {
        val bar = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(palette.toolbarBackground)
            setPadding(dp(4), dp(3), dp(4), dp(3))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(38))
        }

        val clipBtn = createToolbarButton(
            text = if (showingClipboardPanel) "⌨" else "📋",
            active = showingClipboardPanel
        ) {
            showingClipboardPanel = !showingClipboardPanel
            rebuildView()
        }
        bar.addView(clipBtn)

        val scroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply {
                leftMargin = dp(4)
                rightMargin = dp(4)
            }
        }

        val strip = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val latestClip = clipboardHistory.firstOrNull()
        if (!latestClip.isNullOrBlank()) {
            val preview = latestClip.replace(Regex("\\s+"), " ").trim()
            val chip = TextView(context).apply {
                text = preview
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                maxWidth = dp(170)
                gravity = Gravity.CENTER_VERTICAL
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                setTextColor(palette.keyText)
                setPadding(dp(10), dp(4), dp(10), dp(4))
                background = KeyboardThemeResolver.makeKeyDrawable(
                    palette.chipBackground,
                    palette.keyBgPressed,
                    dp(14).toFloat()
                )
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, dp(30)).apply {
                    rightMargin = dp(5)
                }
                setOnClickListener {
                    performKeyHaptic(it, HapticFeedbackConstants.KEYBOARD_TAP)
                    lastSpaceTapTime = 0L
                    listener?.onCommitText(latestClip)
                }
            }
            strip.addView(chip)
        }

        val quickSymbols = listOf("—", "«", "»", "…", "№")
        for (sym in quickSymbols) {
            val symView = TextView(context).apply {
                text = sym
                gravity = Gravity.CENTER
                minWidth = dp(32)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(palette.keyText)
                setPadding(dp(8), dp(2), dp(8), dp(2))
                background = KeyboardThemeResolver.makeKeyDrawable(
                    palette.chipBackground,
                    palette.keyBgPressed,
                    dp(8).toFloat()
                )
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, dp(30)).apply {
                    rightMargin = dp(4)
                }
                setOnClickListener {
                    performKeyHaptic(it, HapticFeedbackConstants.KEYBOARD_TAP)
                    lastSpaceTapTime = 0L
                    listener?.onCommitText(sym)
                }
            }
            strip.addView(symView)
        }

        scroll.addView(strip)
        bar.addView(scroll)

        val settingsBtn = createToolbarButton(text = "⚙", active = false) {
            listener?.onOpenSettings()
        }
        bar.addView(settingsBtn)

        return bar
    }

    private fun createToolbarButton(text: String, active: Boolean, onClick: () -> Unit): TextView {
        val bg = if (active) {
            KeyboardThemeResolver.makeSolidDrawable(palette.keyActionBg, dp(8).toFloat())
        } else {
            KeyboardThemeResolver.makeKeyDrawable(palette.keyFuncBg, palette.keyFuncBgPressed, dp(8).toFloat())
        }
        val txtColor = if (active) palette.keyActionText else palette.keyText
        return TextView(context).apply {
            this.text = text
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(txtColor)
            background = bg
            layoutParams = LayoutParams(dp(36), dp(30))
            setOnClickListener {
                performKeyHaptic(it, HapticFeedbackConstants.KEYBOARD_TAP)
                onClick()
            }
        }
    }

    private fun buildClipboardPanelView(): View {
        val panelHeight = scaledDp(230)
        val wrapper = LinearLayout(context).apply {
            orientation = VERTICAL
            setPadding(dp(6), dp(6), dp(6), dp(4))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, panelHeight)
        }

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, dp(34))
        }

        val title = TextView(context).apply {
            text = context.getString(R.string.clipboard_title)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.keyText)
            layoutParams = LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
        }
        header.addView(title)

        if (clipboardHistory.isNotEmpty()) {
            val clearBtn = TextView(context).apply {
                text = context.getString(R.string.clipboard_clear)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                setTextColor(palette.keyHintText)
                setPadding(dp(10), dp(4), dp(10), dp(4))
                background = KeyboardThemeResolver.makeKeyDrawable(
                    palette.keyFuncBg,
                    palette.keyFuncBgPressed,
                    dp(8).toFloat()
                )
                layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                    rightMargin = dp(6)
                }
                setOnClickListener {
                    performKeyHaptic(it, HapticFeedbackConstants.KEYBOARD_TAP)
                    listener?.onClearClipboardHistory()
                }
            }
            header.addView(clearBtn)
        }

        val backBtn = TextView(context).apply {
            text = context.getString(R.string.clipboard_back)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTextColor(palette.keyActionText)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            background = KeyboardThemeResolver.makeKeyDrawable(
                palette.keyActionBg,
                palette.keyActionBgPressed,
                dp(8).toFloat()
            )
            setOnClickListener {
                performKeyHaptic(it, HapticFeedbackConstants.KEYBOARD_TAP)
                showingClipboardPanel = false
                rebuildView()
            }
        }
        header.addView(backBtn)
        wrapper.addView(header)

        if (clipboardHistory.isEmpty()) {
            val emptyTv = TextView(context).apply {
                text = context.getString(R.string.clipboard_empty)
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(palette.keyHintText)
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
            }
            wrapper.addView(emptyTv)
        } else {
            val scrollView = ScrollView(context).apply {
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f).apply {
                    topMargin = dp(6)
                }
            }
            val listLayout = LinearLayout(context).apply {
                orientation = VERTICAL
            }
            for (clip in clipboardHistory) {
                val itemView = TextView(context).apply {
                    text = clip.trim()
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setTextColor(palette.keyText)
                    setPadding(dp(12), dp(9), dp(12), dp(9))
                    background = KeyboardThemeResolver.makeKeyDrawable(
                        palette.keyBg,
                        palette.keyBgPressed,
                        dp(8).toFloat()
                    )
                    layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                        bottomMargin = dp(5)
                    }
                    setOnClickListener {
                        performKeyHaptic(it, HapticFeedbackConstants.KEYBOARD_TAP)
                        lastSpaceTapTime = 0L
                        listener?.onCommitText(clip)
                        showingClipboardPanel = false
                        rebuildView()
                    }
                }
                listLayout.addView(itemView)
            }
            scrollView.addView(listLayout)
            wrapper.addView(scrollView)
        }

        return wrapper
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createKeyView(spec: KeySpec, isCompactRow: Boolean, marginH: Int): BoundKeyView {
        val container = FrameLayout(context).apply {
            layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, spec.weight).apply {
                leftMargin = marginH
                rightMargin = marginH
            }
            background = getKeyBackground(spec)
            isClickable = true
        }

        val isLetterKey = spec.type == KeyType.CHAR && !isCompactRow && mode == KeyboardMode.LETTERS

        val mainText = TextView(context).apply {
            text = formatKeyText(spec.label, isLetterKey)
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(getKeyTextColor(spec))
            val spSize = when {
                isCompactRow -> 16f
                mode == KeyboardMode.NUMPAD && spec.type == KeyType.CHAR -> 22f
                spec.type == KeyType.MODE_NUMPAD -> 11.5f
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
            if (spec.type == KeyType.MODE_NUMPAD) {
                setLineSpacing(0f, 0.9f)
            }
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
                setTextColor(palette.keyHintText)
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

        attachTouchHandler(container, spec, isCompactRow)

        return BoundKeyView(spec, container, mainText, hintText)
    }

    private fun getKeyBackground(spec: KeySpec) = when (spec.type) {
        KeyType.CHAR, KeyType.SPACE -> KeyboardThemeResolver.makeKeyDrawable(
            palette.keyBg, palette.keyBgPressed, dp(6).toFloat()
        )
        KeyType.ENTER -> KeyboardThemeResolver.makeKeyDrawable(
            palette.keyActionBg, palette.keyActionBgPressed, dp(6).toFloat()
        )
        KeyType.SHIFT -> if (shiftState != ShiftState.OFF) {
            KeyboardThemeResolver.makeSolidDrawable(palette.keyShiftActiveBg, dp(6).toFloat())
        } else {
            KeyboardThemeResolver.makeKeyDrawable(palette.keyFuncBg, palette.keyFuncBgPressed, dp(6).toFloat())
        }
        else -> KeyboardThemeResolver.makeKeyDrawable(
            palette.keyFuncBg, palette.keyFuncBgPressed, dp(6).toFloat()
        )
    }

    private fun getKeyTextColor(spec: KeySpec): Int = when (spec.type) {
        KeyType.ENTER -> palette.keyActionText
        KeyType.SHIFT -> if (shiftState != ShiftState.OFF) palette.keyActionText else palette.keyText
        KeyType.SPACE -> if (mode == KeyboardMode.NUMPAD) palette.keyText else palette.keyHintText
        else -> palette.keyText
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
    private fun attachTouchHandler(view: View, spec: KeySpec, isCompactRow: Boolean) {
        when (spec.type) {
            KeyType.CHAR -> attachCharTouchHandler(view, spec, isCompactRow)
            KeyType.BACKSPACE -> attachBackspaceTouchHandler(view)
            KeyType.SPACE -> attachSpaceTouchHandler(view)
            KeyType.LANG_SWITCH -> attachLangSwitchTouchHandler(view)
            KeyType.SHIFT -> attachSimpleTapHandler(view) { handleShiftTap() }
            KeyType.MODE_SYMBOLS -> attachSimpleTapHandler(view) {
                mode = KeyboardMode.SYMBOLS_1
                rebuildView()
            }
            KeyType.MODE_SYMBOLS_ALT -> attachSimpleTapHandler(view) {
                mode = KeyboardMode.SYMBOLS_2
                rebuildView()
            }
            KeyType.MODE_LETTERS -> attachSimpleTapHandler(view) {
                mode = KeyboardMode.LETTERS
                rebuildView()
            }
            KeyType.MODE_NUMPAD -> attachSimpleTapHandler(view) {
                mode = KeyboardMode.NUMPAD
                rebuildView()
            }
            KeyType.ENTER -> attachSimpleTapHandler(view) {
                lastSpaceTapTime = 0L
                listener?.onEnter()
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachCharTouchHandler(view: View, spec: KeySpec, isCompactRow: Boolean) {
        val isLetter = !isCompactRow && mode == KeyboardMode.LETTERS && spec.label.length == 1 && spec.label[0].isLetter()
        val swipeUpThresholdPx = dp(26).toFloat()
        var downX = 0f
        var downY = 0f
        var swipedUpActive = false

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    downX = event.x
                    downY = event.y
                    swipedUpActive = false
                    performKeyHaptic(v, HapticFeedbackConstants.KEYBOARD_TAP)

                    val displayChar = formatKeyText(spec.output, isLetter)
                    val keyLeft = getKeyLeftInKeyboard(v)
                    val kbWidth = width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels

                    popupHelper.showKeyPreview(v, keyLeft, kbWidth, displayChar)

                    if (spec.popupChars.isNotEmpty()) {
                        cancelPendingLongPress()
                        val popupList = spec.popupChars.map { formatKeyText(it, isLetter) }
                        val runnable = Runnable {
                            if (!swipedUpActive) {
                                performKeyHaptic(v, HapticFeedbackConstants.LONG_PRESS)
                                popupHelper.showCharsPopup(v, keyLeft, kbWidth, popupList)
                            }
                        }
                        activeLongPressRunnable = runnable
                        handler.postDelayed(runnable, config.longPressDelayMs)
                    }
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    if (popupHelper.isCharsPopupShowing()) {
                        val touchXInKb = getKeyLeftInKeyboard(v) + event.x
                        popupHelper.updateSelectionByTouchX(touchXInKb)
                    } else if (config.swipeUpForAccent && spec.popupChars.isNotEmpty()) {
                        val dy = downY - event.y
                        val dx = abs(event.x - downX)
                        val shouldBeSwipedUp = dy >= swipeUpThresholdPx && dy > dx
                        if (shouldBeSwipedUp != swipedUpActive) {
                            swipedUpActive = shouldBeSwipedUp
                            if (swipedUpActive) {
                                cancelPendingLongPress()
                                performKeyHaptic(v, HapticFeedbackConstants.KEYBOARD_TAP)
                                val accentChar = formatKeyText(spec.popupChars.first(), isLetter)
                                popupHelper.updateKeyPreview(accentChar, highlighted = true)
                            } else {
                                val baseChar = formatKeyText(spec.output, isLetter)
                                popupHelper.updateKeyPreview(baseChar, highlighted = false)
                            }
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    cancelPendingLongPress()
                    v.isPressed = false
                    val committed = when {
                        popupHelper.isCharsPopupShowing() -> popupHelper.getSelectedChar()
                        swipedUpActive && spec.popupChars.isNotEmpty() -> formatKeyText(spec.popupChars.first(), isLetter)
                        else -> formatKeyText(spec.output, isLetter)
                    }
                    swipedUpActive = false
                    popupHelper.dismissAll()

                    if (!committed.isNullOrEmpty()) {
                        lastSpaceTapTime = 0L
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
                    swipedUpActive = false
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
        val wordSwipeStartPx = dp(26).toFloat()
        val wordSwipeStepPx = dp(32).toFloat()
        var downX = 0f
        var lastWordSwipeX = 0f
        var swipingWords = false
        var didRepeat = false

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    downX = event.x
                    lastWordSwipeX = event.x
                    swipingWords = false
                    didRepeat = false
                    lastSpaceTapTime = 0L
                    performKeyHaptic(v, HapticFeedbackConstants.KEYBOARD_TAP)

                    cancelBackspaceRepeat()
                    val repeatRunnable = object : Runnable {
                        override fun run() {
                            if (!swipingWords) {
                                didRepeat = true
                                listener?.onBackspace()
                                handler.postDelayed(this, BACKSPACE_REPEAT_INTERVAL_MS)
                            }
                        }
                    }
                    activeBackspaceRunnable = repeatRunnable
                    handler.postDelayed(repeatRunnable, BACKSPACE_REPEAT_START_MS)
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val movedLeft = downX - event.x
                    if (!swipingWords && movedLeft >= wordSwipeStartPx) {
                        swipingWords = true
                        cancelBackspaceRepeat()
                        performKeyHaptic(v, HapticFeedbackConstants.LONG_PRESS)
                        listener?.onDeleteWord()
                        lastWordSwipeX = event.x
                    } else if (swipingWords) {
                        val stepLeft = lastWordSwipeX - event.x
                        if (stepLeft >= wordSwipeStepPx) {
                            val steps = (stepLeft / wordSwipeStepPx).toInt()
                            repeat(steps) {
                                listener?.onDeleteWord()
                            }
                            performKeyHaptic(v, HapticFeedbackConstants.KEYBOARD_TAP)
                            lastWordSwipeX -= steps * wordSwipeStepPx
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    cancelBackspaceRepeat()
                    v.isPressed = false
                    if (!swipingWords && !didRepeat) {
                        listener?.onBackspace()
                    }
                    swipingWords = false
                    didRepeat = false
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    cancelBackspaceRepeat()
                    swipingWords = false
                    didRepeat = false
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
                    if (mode == KeyboardMode.NUMPAD) return@setOnTouchListener true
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
                        val now = System.currentTimeMillis()
                        val didPeriod = if (
                            config.doubleSpacePeriod &&
                            mode == KeyboardMode.LETTERS &&
                            now - lastSpaceTapTime <= DOUBLE_SPACE_PERIOD_MS
                        ) {
                            listener?.onDoubleSpacePeriod() == true
                        } else {
                            false
                        }

                        if (didPeriod) {
                            lastSpaceTapTime = 0L
                        } else {
                            lastSpaceTapTime = now
                            listener?.onCommitText(" ")
                        }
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
                        rebuildView()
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
        if (!config.hapticEnabled) return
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
        private const val IME_PICKER_HOLD_MS = 420L
        private const val BACKSPACE_REPEAT_START_MS = 320L
        private const val BACKSPACE_REPEAT_INTERVAL_MS = 55L
        private const val DOUBLE_TAP_CAPS_MS = 360L
        private const val DOUBLE_SPACE_PERIOD_MS = 360L
    }
}
