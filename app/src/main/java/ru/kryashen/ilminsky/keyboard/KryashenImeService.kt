package ru.kryashen.ilminsky.keyboard

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class KryashenImeService : InputMethodService(), KryashenKeyboardView.Listener {

    private lateinit var settings: KeyboardSettings
    private var rootContainer: FrameLayout? = null
    private var keyboardView: KryashenKeyboardView? = null
    private var clipboardManager: ClipboardManager? = null
    private val clipboardHistory = ArrayDeque<String>()
    private var autoSwitchedToNumpad = false

    private val prefsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        val newConfig = settings.load()
        val palette = KeyboardThemeResolver.resolve(this, newConfig.materialYouEnabled)
        rootContainer?.setBackgroundColor(palette.kbBackground)
        keyboardView?.applyConfig(newConfig)
    }

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureCurrentClipboard()
    }

    override fun onCreate() {
        super.onCreate()
        settings = KeyboardSettings(this)
        settings.prefs.registerOnSharedPreferenceChangeListener(prefsListener)
        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        try {
            clipboardManager?.addPrimaryClipChangedListener(clipboardListener)
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        try {
            settings.prefs.unregisterOnSharedPreferenceChangeListener(prefsListener)
        } catch (_: Exception) {
        }
        try {
            clipboardManager?.removePrimaryClipChangedListener(clipboardListener)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val cfg = settings.load()
        val palette = KeyboardThemeResolver.resolve(this, cfg.materialYouEnabled)

        val kbView = KryashenKeyboardView(this, cfg).apply {
            listener = this@KryashenImeService
        }
        keyboardView = kbView

        val root = FrameLayout(this).apply {
            setBackgroundColor(palette.kbBackground)
            addView(
                kbView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
        rootContainer = root

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val navBarBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            v.setPadding(0, 0, 0, navBarBottom)
            insets
        }

        syncLanguageFromSubtype()
        captureCurrentClipboard()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val cfg = settings.load()
        val palette = KeyboardThemeResolver.resolve(this, cfg.materialYouEnabled)
        rootContainer?.setBackgroundColor(palette.kbBackground)
        keyboardView?.applyConfig(cfg)

        captureCurrentClipboard()
        updateModeForInputType(info)
        updateEnterLabel(info)
        updateAutoCapitalization(info)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        keyboardView?.dismissPopups()
        super.onFinishInputView(finishingInput)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val cfg = settings.load()
        val palette = KeyboardThemeResolver.resolve(this, cfg.materialYouEnabled)
        rootContainer?.setBackgroundColor(palette.kbBackground)
        keyboardView?.refreshTheme()
    }

    @Suppress("DEPRECATION")
    override fun onCurrentInputMethodSubtypeChanged(newSubtype: InputMethodSubtype?) {
        super.onCurrentInputMethodSubtypeChanged(newSubtype)
        if (newSubtype?.locale?.startsWith("en", ignoreCase = true) == true) {
            keyboardView?.setLanguage(Language.ENGLISH)
        } else if (newSubtype != null) {
            keyboardView?.setLanguage(Language.KRYASHEN)
        }
    }

    override fun onCommitText(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
        updateAutoCapitalization(currentInputEditorInfo)
    }

    override fun onBackspace() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
        } else {
            ic.deleteSurroundingTextInCodePoints(1, 0)
        }
        updateAutoCapitalization(currentInputEditorInfo)
    }

    override fun onDeleteWord() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            updateAutoCapitalization(currentInputEditorInfo)
            return
        }

        val before = ic.getTextBeforeCursor(64, 0)?.toString()
        if (before.isNullOrEmpty()) return

        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) {
            idx--
        }
        if (idx > 0) {
            val lastIsWord = before[idx - 1].isLetterOrDigit() || before[idx - 1] == '_'
            if (lastIsWord) {
                while (idx > 0 && (before[idx - 1].isLetterOrDigit() || before[idx - 1] == '_')) {
                    idx--
                }
            } else {
                idx--
            }
        }

        val deleteChars = before.length - idx
        if (deleteChars > 0) {
            ic.deleteSurroundingText(deleteChars, 0)
        }
        updateAutoCapitalization(currentInputEditorInfo)
    }

    override fun onDoubleSpacePeriod(): Boolean {
        val ic = currentInputConnection ?: return false
        val before = ic.getTextBeforeCursor(3, 0)?.toString() ?: return false
        if (before.length < 2) return false
        val last = before[before.length - 1]
        val prev = before[before.length - 2]
        if (last == ' ' && (prev.isLetterOrDigit() || prev == ')' || prev == '»' || prev == '"')) {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(". ", 1)
            updateAutoCapitalization(currentInputEditorInfo)
            return true
        }
        return false
    }

    override fun onEnter() {
        val ic = currentInputConnection ?: return
        val info = currentInputEditorInfo
        if (info == null) {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
            return
        }

        val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
        val noEnterAction = (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val isMultiLine = (info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0

        if (!noEnterAction && !isMultiLine && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else if (isMultiLine) {
            ic.commitText("\n", 1)
            updateAutoCapitalization(info)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }

    override fun onLanguageChanged(language: Language) {
        updateAutoCapitalization(currentInputEditorInfo)
    }

    override fun onOpenImePicker() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    override fun onMoveCursor(delta: Int) {
        val keyCode = if (delta < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        sendDownUpKeyEvents(keyCode)
    }

    override fun onOpenSettings() {
        val intent = Intent(this, SetupActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
        }
    }

    override fun onClearClipboardHistory() {
        clipboardHistory.clear()
        keyboardView?.setClipboardHistory(emptyList())
    }

    private fun captureCurrentClipboard() {
        val cm = clipboardManager ?: return
        try {
            if (!cm.hasPrimaryClip()) return
            val clip = cm.primaryClip ?: return
            if (clip.itemCount <= 0) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val isSensitive = clip.description?.extras?.getBoolean(
                    ClipDescription.EXTRA_IS_SENSITIVE,
                    false
                ) == true
                if (isSensitive) return
            }

            val text = clip.getItemAt(0)?.coerceToText(this)?.toString() ?: return
            if (text.isBlank()) return

            clipboardHistory.remove(text)
            clipboardHistory.addFirst(text)
            while (clipboardHistory.size > MAX_CLIPBOARD_ITEMS) {
                clipboardHistory.removeLast()
            }
            keyboardView?.setClipboardHistory(clipboardHistory.toList())
        } catch (_: Exception) {
        }
    }

    private fun updateModeForInputType(info: EditorInfo?) {
        val kb = keyboardView ?: return
        val inputClass = (info?.inputType ?: 0) and InputType.TYPE_MASK_CLASS
        val isNumeric = inputClass == InputType.TYPE_CLASS_NUMBER ||
            inputClass == InputType.TYPE_CLASS_PHONE ||
            inputClass == InputType.TYPE_CLASS_DATETIME

        if (isNumeric) {
            autoSwitchedToNumpad = true
            kb.setMode(KeyboardMode.NUMPAD)
        } else if (autoSwitchedToNumpad) {
            autoSwitchedToNumpad = false
            kb.setMode(KeyboardMode.LETTERS)
        }
    }

    @Suppress("DEPRECATION")
    private fun syncLanguageFromSubtype() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return
        val subtype = imm.currentInputMethodSubtype ?: return
        if (subtype.locale.startsWith("en", ignoreCase = true)) {
            keyboardView?.setLanguage(Language.ENGLISH)
        }
    }

    private fun updateEnterLabel(info: EditorInfo?) {
        val action = (info?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val noEnterAction = ((info?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        val isMultiLine = ((info?.inputType ?: 0) and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0

        val label = if (noEnterAction || isMultiLine) {
            "↵"
        } else {
            when (action) {
                EditorInfo.IME_ACTION_SEARCH -> "⌕"
                EditorInfo.IME_ACTION_SEND -> "➤"
                EditorInfo.IME_ACTION_NEXT -> "⇥"
                EditorInfo.IME_ACTION_GO -> "→"
                EditorInfo.IME_ACTION_DONE -> "✓"
                else -> "↵"
            }
        }
        keyboardView?.setEnterLabel(label)
    }

    private fun updateAutoCapitalization(info: EditorInfo?) {
        val kb = keyboardView ?: return
        if (kb.getMode() != KeyboardMode.LETTERS) return
        if (kb.getShiftState() == ShiftState.CAPS_LOCK) return

        val ic = currentInputConnection ?: return
        val inputType = info?.inputType ?: return
        if ((inputType and InputType.TYPE_MASK_CLASS) != InputType.TYPE_CLASS_TEXT) {
            kb.setShiftState(ShiftState.OFF)
            return
        }

        val capsMode = ic.getCursorCapsMode(inputType)
        kb.setShiftState(if (capsMode != 0) ShiftState.ONCE else ShiftState.OFF)
    }

    companion object {
        private const val MAX_CLIPBOARD_ITEMS = 10
    }
}
