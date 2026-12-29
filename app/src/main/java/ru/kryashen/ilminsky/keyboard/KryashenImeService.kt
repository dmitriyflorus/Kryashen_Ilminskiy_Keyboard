package ru.kryashen.ilminsky.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Locale

class KryashenImeService : InputMethodService(), KeyboardListener {

    private lateinit var prefs: Prefs
    private lateinit var clipboardStore: ClipboardStore
    private lateinit var wordSuggester: WordSuggester
    private var clipboardManager: ClipboardManager? = null

    private var rootFrame: FrameLayout? = null
    private var topBarView: TopGlassBarView? = null
    private var contentStack: FrameLayout? = null
    private var keyboardView: GlassKeyboardView? = null
    private var clipboardPanel: ClipboardPanelView? = null
    private var emojiPanel: EmojiPanelView? = null
    private var overlayView: KeyboardOverlayView? = null

    private var palette: GlassPalette? = null
    private var currentSuggestions: List<Suggestion> = emptyList()
    private var allowSuggestionsInField: Boolean = true
    private var lastSpaceTapTime: Long = 0L

    // Fixed autocorrect undo state:
    // When user presses Backspace right after autocorrect, revert to `original` and remember
    // `suppressedAutoWord` so pressing Space again does NOT loop back into the unwanted replacement.
    private data class AutoCorrectionRecord(
        val original: String,
        val replacement: String,
        val separator: String
    )
    private var lastAutoCorrection: AutoCorrectionRecord? = null
    private var suppressedAutoWord: String? = null

    private enum class ActivePanel { KEYBOARD, CLIPBOARD, EMOJI }
    private var activePanel: ActivePanel = ActivePanel.KEYBOARD

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        val cm = clipboardManager ?: return@OnPrimaryClipChangedListener
        val clip = cm.primaryClip ?: return@OnPrimaryClipChangedListener
        if (clip.itemCount > 0) {
            val txt = clip.getItemAt(0).coerceToText(this)?.toString()
            if (!txt.isNullOrBlank()) {
                clipboardStore.add(txt)
                if (activePanel == ActivePanel.CLIPBOARD) {
                    clipboardPanel?.refresh()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        clipboardStore = ClipboardStore(this)
        wordSuggester = WordSuggester(this)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        try {
            clipboardManager?.addPrimaryClipChangedListener(clipListener)
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        try {
            clipboardManager?.removePrimaryClipChangedListener(clipListener)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val dp = resources.displayMetrics.density
        val resolved = GlassThemes.resolve(this, prefs.glassTheme)
        palette = resolved

        val frame = FrameLayout(this)

        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val topBar = TopGlassBarView(
            context = this,
            onSuggestionClick = { suggestion -> applySuggestionClick(suggestion) },
            onEmojiClick = { togglePanel(ActivePanel.EMOJI) },
            onClipboardClick = { togglePanel(ActivePanel.CLIPBOARD) },
            onThemeCycleClick = {
                prefs.cycleTheme()
                reloadThemeAndConfig()
            },
            onSettingsClick = { openSettings() },
            onShowToolsClick = {
                currentSuggestions = emptyList()
                topBarView?.showToolbar()
            },
            onHaptic = { onHapticTick(false) }
        )
        column.addView(topBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (44 * dp).toInt()))

        val stack = FrameLayout(this)

        val kb = GlassKeyboardView(this).apply {
            listener = this@KryashenImeService
        }
        stack.addView(kb, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val clipPanel = ClipboardPanelView(
            context = this,
            store = clipboardStore,
            onPaste = { text ->
                currentInputConnection?.commitText(text, 1)
                lastAutoCorrection = null
                suppressedAutoWord = null
                showPanel(ActivePanel.KEYBOARD)
                refreshSuggestions()
            },
            onClose = { showPanel(ActivePanel.KEYBOARD) },
            onHaptic = { onHapticTick(false) }
        ).apply {
            visibility = View.GONE
        }
        stack.addView(clipPanel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val emPanel = EmojiPanelView(
            context = this,
            onEmoji = { emoji ->
                currentInputConnection?.commitText(emoji, 1)
                lastAutoCorrection = null
                suppressedAutoWord = null
            },
            onBackspace = { onBackspace() },
            onClose = { showPanel(ActivePanel.KEYBOARD) },
            onHaptic = { onHapticTick(false) }
        ).apply {
            visibility = View.GONE
        }
        stack.addView(emPanel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        column.addView(stack, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        frame.addView(column, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val overlay = KeyboardOverlayView(this)
        frame.addView(overlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))

        kb.overlayView = overlay

        rootFrame = frame
        topBarView = topBar
        contentStack = stack
        keyboardView = kb
        clipboardPanel = clipPanel
        emojiPanel = emPanel
        overlayView = overlay

        reloadThemeAndConfig()
        return frame
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lastAutoCorrection = null
        suppressedAutoWord = null
        showPanel(ActivePanel.KEYBOARD)
        reloadThemeAndConfig()

        allowSuggestionsInField = shouldEnableSuggestions(info)
        keyboardView?.setEnterGlyph(resolveEnterGlyph(info))
        updateAutoCap()
        refreshSuggestions()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int,
        newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        refreshSuggestions()
        if (keyboardView?.shiftMode != ShiftMode.CAPS_LOCK) {
            updateAutoCap()
        }
    }

    private fun reloadThemeAndConfig() {
        val resolved = GlassThemes.resolve(this, prefs.glassTheme)
        palette = resolved
        topBarView?.applyTheme(resolved)
        overlayView?.updatePalette(resolved)
        clipboardPanel?.applyTheme(resolved)
        emojiPanel?.applyTheme(resolved)
        keyboardView?.applyConfig(
            palette = resolved,
            longPressOrder = prefs.longPressOrder,
            longPressDelayMs = prefs.longPressDelayMs,
            keyHeightScale = prefs.keyHeightScale,
            showNumberRow = prefs.showNumberRow,
            language = prefs.currentLanguage
        )
        // Match panel heights to keyboard height cleanly
        val kbH = keyboardView?.computeDesiredHeightPx() ?: return
        clipboardPanel?.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kbH)
        emojiPanel?.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kbH)
    }

    private fun togglePanel(target: ActivePanel) {
        if (activePanel == target) {
            showPanel(ActivePanel.KEYBOARD)
        } else {
            showPanel(target)
        }
    }

    private fun showPanel(panel: ActivePanel) {
        activePanel = panel
        overlayView?.dismissAll()
        keyboardView?.visibility = if (panel == ActivePanel.KEYBOARD) View.VISIBLE else View.INVISIBLE
        clipboardPanel?.visibility = if (panel == ActivePanel.CLIPBOARD) View.VISIBLE else View.GONE
        emojiPanel?.visibility = if (panel == ActivePanel.EMOJI) View.VISIBLE else View.GONE
        if (panel == ActivePanel.CLIPBOARD) {
            clipboardPanel?.refresh()
        }
    }

    private fun openSettings() {
        try {
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun shouldEnableSuggestions(info: EditorInfo?): Boolean {
        if (info == null) return true
        val type = info.inputType
        val cls = type and InputType.TYPE_MASK_CLASS
        if (cls != InputType.TYPE_CLASS_TEXT) return false
        val variation = type and InputType.TYPE_MASK_VARIATION
        return when (variation) {
            InputType.TYPE_TEXT_VARIATION_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            InputType.TYPE_TEXT_VARIATION_URI,
            InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
            InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS -> false
            else -> (type and InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) == 0
        }
    }

    private fun resolveEnterGlyph(info: EditorInfo?): String {
        val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        return when (action) {
            EditorInfo.IME_ACTION_SEARCH -> "🔍"
            EditorInfo.IME_ACTION_SEND -> "➤"
            EditorInfo.IME_ACTION_GO -> "→"
            EditorInfo.IME_ACTION_NEXT -> "⇥"
            EditorInfo.IME_ACTION_DONE -> "✓"
            else -> "⏎"
        }
    }

    private fun currentWordBeforeCursor(): String {
        val ic = currentInputConnection ?: return ""
        val before = ic.getTextBeforeCursor(48, 0)?.toString() ?: return ""
        if (before.isEmpty()) return ""
        var i = before.length - 1
        while (i >= 0 && isWordChar(before[i])) {
            i--
        }
        return before.substring(i + 1)
    }

    private fun isWordChar(ch: Char): Boolean = ch.isLetter() || ch == '\'' || ch == '’'

    private fun refreshSuggestions() {
        if (!prefs.suggestionsEnabled || !allowSuggestionsInField) {
            currentSuggestions = emptyList()
            topBarView?.showToolbar()
            return
        }
        val word = currentWordBeforeCursor()
        if (word.isEmpty()) {
            currentSuggestions = emptyList()
            topBarView?.showToolbar()
            return
        }
        val list = wordSuggester.suggest(
            rawQuery = word,
            language = prefs.currentLanguage,
            allowAutoCorrect = prefs.autoCorrectEnabled,
            suppressedWord = suppressedAutoWord,
            limit = 3
        )
        currentSuggestions = list
        if (list.isEmpty()) {
            topBarView?.showToolbar()
        } else {
            topBarView?.showSuggestions(list)
        }
    }

    private fun applySuggestionClick(suggestion: Suggestion) {
        val ic = currentInputConnection ?: return
        val word = currentWordBeforeCursor()
        ic.beginBatchEdit()
        if (word.isNotEmpty()) {
            ic.deleteSurroundingText(word.length, 0)
        }
        ic.commitText(suggestion.text + " ", 1)
        ic.endBatchEdit()

        if (suggestion.isVerbatim) {
            // User explicitly confirmed their exact word -> remember it so autocorrect won't fight them
            wordSuggester.learnWord(suggestion.text)
            suppressedAutoWord = null
        } else {
            wordSuggester.learnWord(suggestion.text)
        }
        lastAutoCorrection = null
        lastSpaceTapTime = System.currentTimeMillis()
        updateAutoCap()
        refreshSuggestions()
    }

    private fun tryAutoCorrectBeforeSeparator(separator: String): Boolean {
        if (!prefs.suggestionsEnabled || !prefs.autoCorrectEnabled || !allowSuggestionsInField) {
            return false
        }
        val ic = currentInputConnection ?: return false
        val word = currentWordBeforeCursor()
        if (word.length < 3) return false

        // Critical fix: if the user already cancelled autocorrect for this word, NEVER replace it again!
        if (suppressedAutoWord != null && suppressedAutoWord.equals(word, ignoreCase = true)) {
            wordSuggester.learnWord(word)
            suppressedAutoWord = null
            return false
        }

        val autoCandidate = currentSuggestions.firstOrNull { it.isAutoCorrect } ?: return false
        if (autoCandidate.text.equals(word, ignoreCase = true)) return false

        ic.beginBatchEdit()
        ic.deleteSurroundingText(word.length, 0)
        ic.commitText(autoCandidate.text + separator, 1)
        ic.endBatchEdit()

        lastAutoCorrection = AutoCorrectionRecord(
            original = word,
            replacement = autoCandidate.text,
            separator = separator
        )
        return true
    }

    override fun onTextInput(text: String) {
        val ic = currentInputConnection ?: return
        lastAutoCorrection = null

        val isPunctSeparator = text.length == 1 && text[0] in charArrayOf('.', ',', '!', '?', ';', ':')
        if (isPunctSeparator) {
            val replaced = tryAutoCorrectBeforeSeparator(text)
            if (!replaced) {
                ic.commitText(text, 1)
                suppressedAutoWord = null
            }
        } else {
            // Typing a new character inside or starting a word:
            // Clear suppressedAutoWord if user moved on to a different word
            if (suppressedAutoWord != null) {
                val nextWord = currentWordBeforeCursor() + text
                if (!nextWord.equals(suppressedAutoWord, ignoreCase = true)) {
                    suppressedAutoWord = null
                }
            }
            ic.commitText(text, 1)
        }
        lastSpaceTapTime = 0L
        updateAutoCap()
        refreshSuggestions()
    }

    override fun onSpace() {
        val ic = currentInputConnection ?: return
        val now = System.currentTimeMillis()

        // Double-space -> ". "
        if (prefs.doubleSpacePeriod && now - lastSpaceTapTime in 40L..420L) {
            val before = ic.getTextBeforeCursor(3, 0)?.toString() ?: ""
            if (before.length >= 2 && before.last() == ' ' && before[before.length - 2].isLetterOrDigit()) {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(1, 0)
                ic.commitText(". ", 1)
                ic.endBatchEdit()
                lastAutoCorrection = null
                suppressedAutoWord = null
                lastSpaceTapTime = 0L
                updateAutoCap()
                refreshSuggestions()
                return
            }
        }

        val replaced = tryAutoCorrectBeforeSeparator(" ")
        if (!replaced) {
            ic.commitText(" ", 1)
            lastAutoCorrection = null
            suppressedAutoWord = null
        }
        lastSpaceTapTime = now
        updateAutoCap()
        refreshSuggestions()
    }

    override fun onBackspace() {
        val ic = currentInputConnection ?: return

        // Fixed undo of last autocorrect: revert replacement -> original AND suppress re-replacing it!
        val last = lastAutoCorrection
        if (last != null) {
            val expected = last.replacement + last.separator
            val before = ic.getTextBeforeCursor(expected.length, 0)?.toString()
            if (before == expected) {
                ic.beginBatchEdit()
                ic.deleteSurroundingText(expected.length, 0)
                ic.commitText(last.original, 1)
                ic.endBatchEdit()
                lastAutoCorrection = null
                suppressedAutoWord = last.original.lowercase(Locale.ROOT)
                // Also learn the user's original word right away if >= 3 chars
                wordSuggester.learnWord(last.original)
                refreshSuggestions()
                return
            }
            lastAutoCorrection = null
        }

        val selected = ic.getSelectedText(0)
        if (!TextUtils.isEmpty(selected)) {
            ic.commitText("", 1)
        } else {
            val before = ic.getTextBeforeCursor(2, 0)?.toString() ?: ""
            if (before.length == 2 && Character.isSurrogatePair(before[0], before[1])) {
                ic.deleteSurroundingText(2, 0)
            } else {
                ic.deleteSurroundingText(1, 0)
            }
        }
        lastSpaceTapTime = 0L
        updateAutoCap()
        refreshSuggestions()
    }

    override fun onDeleteWord() {
        val ic = currentInputConnection ?: return
        lastAutoCorrection = null
        suppressedAutoWord = null
        val before = ic.getTextBeforeCursor(64, 0)?.toString() ?: return
        if (before.isEmpty()) return
        var i = before.length - 1
        while (i >= 0 && before[i].isWhitespace()) i--
        while (i >= 0 && !before[i].isWhitespace()) i--
        val count = before.length - (i + 1)
        if (count > 0) {
            ic.deleteSurroundingText(count, 0)
        }
        updateAutoCap()
        refreshSuggestions()
    }

    override fun onEnter() {
        val ic = currentInputConnection ?: return
        lastAutoCorrection = null
        suppressedAutoWord = null
        val info = currentInputEditorInfo
        val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val multiLine = ((info?.inputType ?: 0) and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        val noEnterAction = ((info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0

        if (!multiLine && !noEnterAction && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        updateAutoCap()
        refreshSuggestions()
    }

    override fun onSwitchLanguage() {
        prefs.currentLanguage = if (prefs.currentLanguage == "en") "kryashen" else "en"
        lastAutoCorrection = null
        suppressedAutoWord = null
        reloadThemeAndConfig()
        refreshSuggestions()
    }

    override fun onLongPressLanguage() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    override fun onCursorMove(deltaChars: Int) {
        val keyCode = if (deltaChars > 0) KeyEvent.KEYCODE_DPAD_RIGHT else KeyEvent.KEYCODE_DPAD_LEFT
        val count = kotlin.math.abs(deltaChars).coerceAtMost(8)
        for (i in 0 until count) {
            sendDownUpKeyEvents(keyCode)
        }
        lastAutoCorrection = null
    }

    override fun onShiftChanged(mode: ShiftMode) {
        // State is owned by GlassKeyboardView
    }

    override fun onHapticTick(strong: Boolean) {
        if (!prefs.hapticEnabled) return
        val ms = if (strong) 22L else 11L
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                val amp = if (strong) 130 else 65
                vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                @Suppress("DEPRECATION")
                val v = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val amp = if (strong) 130 else 65
                    v.vibrate(VibrationEffect.createOneShot(ms, amp))
                } else {
                    @Suppress("DEPRECATION")
                    v.vibrate(ms)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun updateAutoCap() {
        val kb = keyboardView ?: return
        if (!kb.isInLettersMode() || kb.shiftMode == ShiftMode.CAPS_LOCK) return
        if (!prefs.autoCapEnabled || !allowSuggestionsInField) {
            kb.setShift(ShiftMode.LOWER)
            return
        }
        val ic = currentInputConnection ?: return
        val info = currentInputEditorInfo ?: return
        val caps = ic.getCursorCapsMode(info.inputType)
        if (caps != 0) {
            kb.setShift(ShiftMode.UPPER_ONCE)
        } else {
            val before = ic.getTextBeforeCursor(6, 0)?.toString() ?: ""
            val shouldCap = before.isEmpty() || before.endsWith("\n")
            kb.setShift(if (shouldCap) ShiftMode.UPPER_ONCE else ShiftMode.LOWER)
        }
    }

    /**
     * Sleek frosted glass top bar: switches cleanly between Tools row and 3-slot Trie Suggestions.
     */
    private class TopGlassBarView(
        context: Context,
        private val onSuggestionClick: (Suggestion) -> Unit,
        private val onEmojiClick: () -> Unit,
        private val onClipboardClick: () -> Unit,
        private val onThemeCycleClick: () -> Unit,
        private val onSettingsClick: () -> Unit,
        private val onShowToolsClick: () -> Unit,
        private val onHaptic: () -> Unit
    ) : LinearLayout(context) {

        private val dp = resources.displayMetrics.density
        private var palette: GlassPalette = GlassThemes.resolve(context, GlassThemeId.OBSIDIAN)
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        private var showingSuggestions = false
        private var lastSuggestions: List<Suggestion> = emptyList()

        init {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setWillNotDraw(false)
            setPadding((6 * dp).toInt(), (4 * dp).toInt(), (6 * dp).toInt(), (4 * dp).toInt())
            showToolbar()
        }

        fun applyTheme(newPalette: GlassPalette) {
            palette = newPalette
            if (showingSuggestions && lastSuggestions.isNotEmpty()) {
                showSuggestions(lastSuggestions)
            } else {
                showToolbar()
            }
            invalidate()
        }

        fun showToolbar() {
            showingSuggestions = false
            lastSuggestions = emptyList()
            removeAllViews()

            val strokePx = (1 * dp).toInt().coerceAtLeast(1)
            val buttons = listOf(
                "😊" to onEmojiClick,
                "📋" to onClipboardClick,
                "🌓" to onThemeCycleClick,
                "⚙" to onSettingsClick
            )
            for ((icon, action) in buttons) {
                val btn = TextView(context).apply {
                    text = icon
                    setTextColor(palette.textPrimary)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                    gravity = Gravity.CENTER
                    background = GlassDrawables.makeGlassCardDrawable(
                        palette.chipFill, palette.topBarBorder, 10f * dp, strokePx
                    )
                    setOnClickListener {
                        onHaptic()
                        action()
                    }
                }
                val lp = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = (4 * dp).toInt()
                    marginEnd = (4 * dp).toInt()
                }
                addView(btn, lp)
            }
        }

        fun showSuggestions(items: List<Suggestion>) {
            showingSuggestions = true
            lastSuggestions = items
            removeAllViews()

            val strokePx = (1 * dp).toInt().coerceAtLeast(1)

            val toolsBtn = TextView(context).apply {
                text = "⊞"
                setTextColor(palette.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                gravity = Gravity.CENTER
                background = GlassDrawables.makeGlassCardDrawable(
                    palette.chipFill, palette.topBarBorder, 10f * dp, strokePx
                )
                setOnClickListener {
                    onHaptic()
                    onShowToolsClick()
                }
            }
            addView(toolsBtn, LayoutParams((36 * dp).toInt(), LayoutParams.MATCH_PARENT).apply {
                marginEnd = (4 * dp).toInt()
            })

            for (s in items) {
                val chip = TextView(context).apply {
                    text = if (s.isVerbatim) "«${s.text}»" else s.text
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    setPadding((8 * dp).toInt(), 0, (8 * dp).toInt(), 0)
                    if (s.isAutoCorrect) {
                        setTextColor(palette.textPrimary)
                        setTypeface(Typeface.DEFAULT_BOLD)
                        background = GlassDrawables.makeGlassCardDrawable(
                            palette.chipAutoFill, palette.chipAutoBorder, 10f * dp, strokePx
                        )
                    } else {
                        setTextColor(if (s.isVerbatim) palette.textSecondary else palette.textPrimary)
                        background = GlassDrawables.makeGlassCardDrawable(
                            palette.chipFill, palette.topBarBorder, 10f * dp, strokePx
                        )
                    }
                    setOnClickListener {
                        onHaptic()
                        onSuggestionClick(s)
                    }
                }
                val lp = LayoutParams(0, LayoutParams.MATCH_PARENT, 1f).apply {
                    marginStart = (3 * dp).toInt()
                    marginEnd = (3 * dp).toInt()
                }
                addView(chip, lp)
            }
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            // Opaque top-edge continuation of the glass backdrop (prevents black gap above keyboard)
            bgPaint.reset()
            bgPaint.color = palette.backdropTop
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            bgPaint.color = palette.topBarBg
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            // Crisp top specular hairline
            borderPaint.reset()
            borderPaint.color = palette.topBarBorder
            borderPaint.strokeWidth = 1f * dp
            canvas.drawLine(0f, 0.5f * dp, width.toFloat(), 0.5f * dp, borderPaint)
        }
    }
}
