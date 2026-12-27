package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class KryashenImeService : InputMethodService(), KryashenKeyboardView.Listener {

    private var keyboardView: KryashenKeyboardView? = null

    override fun onCreateInputView(): View {
        val kbView = KryashenKeyboardView(this).apply {
            listener = this@KryashenImeService
        }
        keyboardView = kbView

        val root = FrameLayout(this).apply {
            setBackgroundColor(ContextCompat.getColor(context, R.color.kb_background))
            addView(
                kbView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val navBarBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            v.setPadding(0, 0, 0, navBarBottom)
            insets
        }

        syncLanguageFromSubtype()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        updateEnterLabel(info)
        updateAutoCapitalization(info)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        keyboardView?.dismissPopups()
        super.onFinishInputView(finishingInput)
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
}
