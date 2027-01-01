package ru.kryashen.ilminsky.keyboard

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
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
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.util.Locale

class KryashenImeService : InputMethodService(), KeyboardListener {

    private lateinit var prefs: Prefs
    private lateinit var clipboardStore: ClipboardStore
    private lateinit var wordSuggester: WordSuggester
    private var clipboardManager: ClipboardManager? = null

    private var rootLayout: ImeRootLayout? = null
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

    private data class AutoCorrectionRecord(
        val original: String,
        val replacement: String,
        val separator: String
    )
    private var lastAutoCorrection: AutoCorrectionRecord? = null
    private var suppressedAutoWord: String? = null

    private enum class ActivePanel { KEYBOARD, CLIPBOARD, EMOJI }
    private var activePanel: ActivePanel = ActivePanel.KEYBOARD

    private var lastCapturedClipKey: String? = null

    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureCurrentClipboard()
    }

    private fun captureCurrentClipboard() {
        val cm = clipboardManager ?: return
        val clip = try {
            cm.primaryClip
        } catch (_: Exception) {
            null
        } ?: return
        if (clip.itemCount <= 0) return

        val item = clip.getItemAt(0)
        val desc = clip.description
        val ts = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) desc?.timestamp ?: 0L else 0L
        val uri = item.uri

        if (uri != null) {
            val mime = resolveImageMimeType(desc, uri)
            if (mime != null) {
                val key = "img|${uri}|$ts"
                if (key == lastCapturedClipKey) return
                lastCapturedClipKey = key
                clipboardStore.addImageAsync(uri, mime) { saved ->
                    if (saved && activePanel == ActivePanel.CLIPBOARD) {
                        clipboardPanel?.refresh()
                    }
                }
                return
            }
        }

        val rawText = if (uri != null && item.text.isNullOrBlank()) {
            null
        } else {
            item.coerceToText(this)?.toString()
        }
        if (!rawText.isNullOrBlank()) {
            val key = "txt|${rawText.hashCode()}|${rawText.length}|$ts"
            if (key == lastCapturedClipKey) return
            lastCapturedClipKey = key
            clipboardStore.add(rawText)
            if (activePanel == ActivePanel.CLIPBOARD) {
                clipboardPanel?.refresh()
            }
        }
    }

    private fun resolveImageMimeType(description: ClipDescription?, uri: Uri): String? {
        val crType = try {
            contentResolver.getType(uri)
        } catch (_: Exception) {
            null
        }
        if (crType != null && crType.startsWith("image/", ignoreCase = true)) {
            return crType.lowercase(Locale.ROOT)
        }
        if (description != null) {
            for (i in 0 until description.mimeTypeCount) {
                val mt = description.getMimeType(i)
                if (mt != null && mt.startsWith("image/", ignoreCase = true)) {
                    return mt.lowercase(Locale.ROOT)
                }
            }
        }
        return null
    }

    private fun commitClipboardImage(item: ClipItem): Boolean {
        val ic = currentInputConnection ?: return false
        val info = currentInputEditorInfo ?: return false

        val supportedMimes = EditorInfoCompat.getContentMimeTypes(info)
        if (supportedMimes.isEmpty()) {
            Toast.makeText(this, "Это поле не поддерживает вставку изображений", Toast.LENGTH_SHORT).show()
            return false
        }

        var file = clipboardStore.getImageFile(item)
        if (file == null || !file.exists()) {
            clipboardStore.delete(item.id)
            clipboardPanel?.refresh()
            return false
        }

        var commitMime = item.mimeType ?: "image/png"
        val directMatch = supportedMimes.any { ClipDescription.compareMimeTypes(commitMime, it) }
        if (!directMatch) {
            val pngOk = supportedMimes.any { ClipDescription.compareMimeTypes("image/png", it) }
            val jpgOk = supportedMimes.any { ClipDescription.compareMimeTypes("image/jpeg", it) }
            if (pngOk || jpgOk) {
                val targetMime = if (pngOk) "image/png" else "image/jpeg"
                val converted = clipboardStore.createConvertedCopy(file, targetMime)
                if (converted != null) {
                    file = converted
                    commitMime = targetMime
                } else {
                    Toast.makeText(this, "Не удалось подготовить изображение", Toast.LENGTH_SHORT).show()
                    return false
                }
            } else {
                Toast.makeText(this, "Это поле не поддерживает формат изображения", Toast.LENGTH_SHORT).show()
                return false
            }
        }

        return try {
            val authority = "${packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(this, authority, file)
            val targetPkg = info.packageName
            if (!targetPkg.isNullOrBlank()) {
                try {
                    grantUriPermission(targetPkg, contentUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: Exception) {
                }
            }
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
            } else {
                0
            }
            val description = ClipDescription("Clipboard image", arrayOf(commitMime))
            val contentInfo = InputContentInfoCompat(contentUri, description, null)
            val committed = InputConnectionCompat.commitContent(ic, info, contentInfo, flags, null)
            if (!committed) {
                Toast.makeText(this, "Это поле не поддерживает вставку изображений", Toast.LENGTH_SHORT).show()
            }
            committed
        } catch (_: Exception) {
            Toast.makeText(this, "Ошибка вставки изображения", Toast.LENGTH_SHORT).show()
            false
        }
    }

    /**
     * Root layout that strictly locks IME height to the compact keyboard column height
     * and forces the overlay to match exact (w, h) so the IME window NEVER expands to full screen.
     */
    private class ImeRootLayout(context: Context) : FrameLayout(context) {
        var contentView: View? = null
        var overlayView: View? = null

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val content = contentView
            if (content == null) {
                super.onMeasure(widthMeasureSpec, heightMeasureSpec)
                return
            }
            val wSize = MeasureSpec.getSize(widthMeasureSpec)
            val childWSpec = MeasureSpec.makeMeasureSpec(wSize, MeasureSpec.EXACTLY)
            val childHSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            content.measure(childWSpec, childHSpec)

            val w = content.measuredWidth
            val h = content.measuredHeight
            overlayView?.measure(
                MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)
            )
            setMeasuredDimension(w, h)
        }

        override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
            val w = right - left
            val h = bottom - top
            contentView?.layout(0, 0, w, h)
            overlayView?.layout(0, 0, w, h)
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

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

        val frame = ImeRootLayout(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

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
        column.addView(topBar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (42 * dp).toInt()))

        val stack = FrameLayout(this)

        val kb = GlassKeyboardView(this).apply {
            listener = this@KryashenImeService
        }
        val initialKbH = kb.computeDesiredHeightPx()
        stack.addView(kb, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val clipPanel = ClipboardPanelView(
            context = this,
            store = clipboardStore,
            onPasteItem = { item ->
                if (item.kind == ClipKind.IMAGE) {
                    if (commitClipboardImage(item)) {
                        lastAutoCorrection = null
                        suppressedAutoWord = null
                        showPanel(ActivePanel.KEYBOARD)
                    }
                } else {
                    currentInputConnection?.commitText(item.text, 1)
                    lastAutoCorrection = null
                    suppressedAutoWord = null
                    showPanel(ActivePanel.KEYBOARD)
                    refreshSuggestions()
                }
            },
            onClose = { showPanel(ActivePanel.KEYBOARD) },
            onHaptic = { onHapticTick(false) }
        ).apply {
            visibility = View.GONE
        }
        stack.addView(clipPanel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, initialKbH))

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
        stack.addView(emPanel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, initialKbH))

        column.addView(stack, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        frame.addView(column, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val overlay = KeyboardOverlayView(this)
        frame.addView(overlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        frame.contentView = column
        frame.overlayView = overlay
        kb.overlayView = overlay

        rootLayout = frame
        topBarView = topBar
        contentStack = stack
        keyboardView = kb
        clipboardPanel = clipPanel
        emojiPanel = emPanel
        overlayView = overlay

        reloadThemeAndConfig()
        return frame
    }

    override fun onWindowShown() {
        super.onWindowShown()
        captureCurrentClipboard()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        captureCurrentClipboard()
        lastAutoCorrection = null
        suppressedAutoWord = null
        showPanel(ActivePanel.KEYBOARD)

        val inputClass = (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
        if (inputClass == InputType.TYPE_CLASS_NUMBER || inputClass == InputType.TYPE_CLASS_PHONE) {
            keyboardView?.setSymbolsMode()
        } else {
            keyboardView?.setLettersMode()
        }

        reloadThemeAndConfig()
        allowSuggestionsInField = shouldEnableSuggestions(info)
        keyboardView?.setEnterKind(resolveEnterKind(info))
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

    private fun syncSystemNavigationBar(resolved: GlassPalette) {
        try {
            val win = window?.window ?: return
            win.navigationBarColor = resolved.backdropBottom
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                win.isNavigationBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(win, win.decorView).isAppearanceLightNavigationBars = !resolved.isDark
        } catch (_: Exception) {
        }
    }

    private fun reloadThemeAndConfig() {
        val resolved = GlassThemes.resolve(this, prefs.glassTheme)
        palette = resolved
        syncSystemNavigationBar(resolved)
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
            language = prefs.currentLanguage,
            smartHitboxesEnabled = prefs.smartHitboxesEnabled
        )
        val kbH = keyboardView?.computeDesiredHeightPx() ?: return
        clipboardPanel?.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kbH)
        emojiPanel?.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kbH)
        rootLayout?.requestLayout()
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
        val kbH = keyboardView?.computeDesiredHeightPx()
        if (kbH != null) {
            clipboardPanel?.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kbH)
            emojiPanel?.layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, kbH)
        }
        keyboardView?.visibility = if (panel == ActivePanel.KEYBOARD) View.VISIBLE else View.INVISIBLE
        clipboardPanel?.visibility = if (panel == ActivePanel.CLIPBOARD) View.VISIBLE else View.GONE
        emojiPanel?.visibility = if (panel == ActivePanel.EMOJI) View.VISIBLE else View.GONE
        if (panel == ActivePanel.CLIPBOARD) {
            captureCurrentClipboard()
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

    private fun resolveEnterKind(info: EditorInfo?): EnterKind {
        val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        return when (action) {
            EditorInfo.IME_ACTION_SEARCH -> EnterKind.SEARCH
            EditorInfo.IME_ACTION_SEND -> EnterKind.SEND
            EditorInfo.IME_ACTION_GO -> EnterKind.GO
            EditorInfo.IME_ACTION_NEXT -> EnterKind.NEXT
            EditorInfo.IME_ACTION_DONE -> EnterKind.DONE
            else -> EnterKind.NEWLINE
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

    private fun updateSmartHitboxes(word: String) {
        if (!prefs.smartHitboxesEnabled || !allowSuggestionsInField || word.isEmpty()) {
            keyboardView?.setSmartNextLetterWeights(emptyMap())
            return
        }
        val weights = wordSuggester.nextLetterWeights(word, prefs.currentLanguage)
        keyboardView?.setSmartNextLetterWeights(weights)
    }

    private fun refreshSuggestions() {
        val word = if (allowSuggestionsInField) currentWordBeforeCursor() else ""
        updateSmartHitboxes(word)
        if (!prefs.suggestionsEnabled || !allowSuggestionsInField) {
            currentSuggestions = emptyList()
            topBarView?.showToolbar()
            return
        }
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

        wordSuggester.learnWord(suggestion.text)
        if (suggestion.isVerbatim) {
            suppressedAutoWord = null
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
    }

    override fun onHapticTick(strong: Boolean) {
        if (!prefs.hapticEnabled) return
        val ms = if (strong) 14L else 6L
        val amp = if (strong) 120 else 55
        try {
            val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator ?: return
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effectId = if (strong) VibrationEffect.EFFECT_CLICK else VibrationEffect.EFFECT_TICK
                val predefinedSupported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    vibrator.areAllEffectsSupported(effectId) != Vibrator.VIBRATION_EFFECT_SUPPORT_NO
                } else {
                    true
                }
                if (predefinedSupported) {
                    vibrator.vibrate(VibrationEffect.createPredefined(effectId))
                } else {
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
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

    private class GlassIconButton(
        context: Context,
        private val kind: ToolbarIconKind,
        private val paletteProvider: () -> GlassPalette
    ) : View(context) {
        private val dp = resources.displayMetrics.density
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val p = paletteProvider()
            val inset = 0.5f * dp
            rect.set(inset, inset, width - inset, height - inset)
            val radius = 10f * dp

            paint.reset()
            paint.isAntiAlias = true
            paint.style = Paint.Style.FILL
            paint.color = if (isPressed) p.chipAutoFill else p.chipFill
            canvas.drawRoundRect(rect, radius, radius, paint)

            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f * dp
            paint.color = if (isPressed) p.chipAutoBorder else p.topBarBorder
            canvas.drawRoundRect(rect, radius, radius, paint)

            GlassIcons.drawToolbarIcon(
                canvas,
                width * 0.5f,
                height * 0.5f,
                dp,
                p.textPrimary,
                kind,
                paint
            )
        }

        override fun setPressed(pressed: Boolean) {
            super.setPressed(pressed)
            invalidate()
        }
    }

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

            val buttons = listOf(
                ToolbarIconKind.EMOJI to onEmojiClick,
                ToolbarIconKind.CLIPBOARD to onClipboardClick,
                ToolbarIconKind.THEME to onThemeCycleClick,
                ToolbarIconKind.SETTINGS to onSettingsClick
            )
            for ((kind, action) in buttons) {
                val btn = GlassIconButton(context, kind) { palette }.apply {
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

            val toolsBtn = GlassIconButton(context, ToolbarIconKind.TOOLS_GRID) { palette }.apply {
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
            bgPaint.reset()
            bgPaint.color = palette.backdropTop
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            bgPaint.color = palette.topBarBg
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

            if (palette.ornamentStyle == GlassOrnamentStyle.KRYASHEN_WEAVE) {
                GlassDrawables.drawKryashenTopTrim(canvas, width.toFloat(), palette, dp, borderPaint)
            } else {
                borderPaint.reset()
                borderPaint.color = palette.topBarBorder
                borderPaint.strokeWidth = 1f * dp
                canvas.drawLine(0f, 0.5f * dp, width.toFloat(), 0.5f * dp, borderPaint)
            }
        }
    }
}
