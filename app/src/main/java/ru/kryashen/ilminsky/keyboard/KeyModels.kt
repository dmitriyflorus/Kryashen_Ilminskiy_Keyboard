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
    val extraSymbols: List<String> = emptyList(),
    val isFunction: Boolean = false
) {
    fun hasLongPressItems(): Boolean =
        extraLetters.isNotEmpty() || gboardSymbol != null || extraSymbols.isNotEmpty()

    fun buildPopupItems(order: LongPressOrder, upper: Boolean): List<String> {
        val letters = if (upper) {
            extraLetters.map { it.uppercase(Locale.ROOT) }
        } else {
            extraLetters
        }
        val symbols = when {
            extraSymbols.isNotEmpty() -> extraSymbols
            gboardSymbol != null -> listOf(gboardSymbol)
            else -> emptyList()
        }
        if (letters.isEmpty() && symbols.isEmpty()) return emptyList()
        return when (order) {
            LongPressOrder.LETTERS_FIRST -> letters + symbols
            LongPressOrder.SYMBOL_FIRST -> symbols + letters
        }
    }

    fun primaryLetterHint(upper: Boolean): String? {
        val first = extraLetters.firstOrNull() ?: return null
        return if (upper) first.uppercase(Locale.ROOT) else first
    }

    fun primarySymbolHint(): String? = gboardSymbol ?: extraSymbols.firstOrNull()
}
