package ru.kryashen.ilminsky.keyboard

import java.util.Locale

enum class KeyAction {
    CHAR,
    SHIFT,
    BACKSPACE,
    SPACE,
    ENTER,
    MODE_SYMBOLS,
    MODE_SYMBOLS_EXT,
    MODE_LETTERS,
    SWITCH_LANG
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val action: KeyAction = KeyAction.CHAR,
    val weight: Float = 1f,
    val extraLetters: List<String> = emptyList(),
    val gboardSymbol: String? = null,
    val isFunction: Boolean = false
) {
    fun buildPopupItems(order: LongPressOrder, upper: Boolean): List<String> {
        val letters = if (upper) {
            extraLetters.map { it.uppercase(Locale.ROOT) }
        } else {
            extraLetters
        }
        val sym = gboardSymbol
        if (letters.isEmpty() && sym == null) return emptyList()
        return when (order) {
            LongPressOrder.LETTERS_FIRST -> {
                if (sym != null) letters + sym else letters
            }
            LongPressOrder.SYMBOL_FIRST -> {
                if (sym != null) listOf(sym) + letters else letters
            }
        }
    }

    fun primaryLetterHint(upper: Boolean): String? {
        val first = extraLetters.firstOrNull() ?: return null
        return if (upper) first.uppercase(Locale.ROOT) else first
    }
}
