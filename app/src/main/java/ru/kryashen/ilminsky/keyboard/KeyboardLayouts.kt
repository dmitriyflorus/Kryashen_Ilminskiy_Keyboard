package ru.kryashen.ilminsky.keyboard

import java.util.Locale

enum class Language {
    KRYASHEN,
    ENGLISH
}

enum class KeyboardMode {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2,
    NUMPAD
}

enum class ShiftState {
    OFF,
    ONCE,
    CAPS_LOCK
}

enum class KeyType {
    CHAR,
    SHIFT,
    BACKSPACE,
    MODE_SYMBOLS,
    MODE_SYMBOLS_ALT,
    MODE_LETTERS,
    MODE_NUMPAD,
    LANG_SWITCH,
    SPACE,
    ENTER
}

data class KeySpec(
    val label: String,
    val output: String = label,
    val popupChars: List<String> = emptyList(),
    val hint: String? = null,
    val type: KeyType = KeyType.CHAR,
    val weight: Float = 1f
)

data class RowSpec(
    val keys: List<KeySpec>,
    val isCompactRow: Boolean = false,
    val horizontalInsetFraction: Float = 0f
)

object KeyboardLayouts {

    private val ilminskyUpperMap = mapOf(
        "\u04d3" to "\u04d2", // ӓ -> Ӓ
        "\u04e7" to "\u04e6", // ӧ -> Ӧ
        "\u04f1" to "\u04f0", // ӱ -> Ӱ
        "\u04a5" to "\u04a4", // ҥ -> Ҥ
        "\u04f9" to "\u04f8", // ӹ -> Ӹ
        "\u0463" to "\u0462", // ѣ -> Ѣ
        "\u0456" to "\u0406", // і -> І
        "\u0473" to "\u0472", // ѳ -> Ѳ
        "\u0475" to "\u0474", // ѵ -> Ѵ
        "\u0451" to "\u0401"  // ё -> Ё
    )

    private val ilminskyLowerCharMap = mapOf(
        '\u04d2' to '\u04d3', // Ӓ -> ӓ
        '\u04e6' to '\u04e7', // Ӧ -> ӧ
        '\u04f0' to '\u04f1', // Ӱ -> ӱ
        '\u04a4' to '\u04a5', // Ҥ -> ҥ
        '\u04f8' to '\u04f9', // Ӹ -> ӹ
        '\u0462' to '\u0463', // Ѣ -> ѣ
        '\u0406' to '\u0456', // І -> і
        '\u0472' to '\u0473', // Ѳ -> ѳ
        '\u0474' to '\u0475', // Ѵ -> ѵ
        '\u0401' to '\u0451'  // Ё -> ё
    )

    fun toUpper(value: String): String {
        return ilminskyUpperMap[value] ?: value.uppercase(Locale.ROOT)
    }

    fun toLower(value: String): String {
        val sb = StringBuilder(value.length)
        for (ch in value) {
            sb.append(ilminskyLowerCharMap[ch] ?: ch.lowercaseChar())
        }
        return sb.toString()
    }

    private fun charKey(
        ch: String,
        popup: List<String> = emptyList(),
        showHint: Boolean = popup.isNotEmpty(),
        weight: Float = 1f
    ): KeySpec {
        return KeySpec(
            label = ch,
            output = ch,
            popupChars = popup,
            hint = if (showHint) popup.firstOrNull() else null,
            type = KeyType.CHAR,
            weight = weight
        )
    }

    private fun gboardDigitKeys(showHint: Boolean = false): List<KeySpec> {
        return listOf(
            charKey("1", listOf("¹", "½", "⅓", "¼", "⅛"), showHint = showHint),
            charKey("2", listOf("²", "⅔"), showHint = showHint),
            charKey("3", listOf("³", "¾", "⅜"), showHint = showHint),
            charKey("4", listOf("⁴"), showHint = showHint),
            charKey("5", listOf("⁵", "⅝"), showHint = showHint),
            charKey("6", listOf("⁶"), showHint = showHint),
            charKey("7", listOf("⁷", "⅞"), showHint = showHint),
            charKey("8", listOf("⁸"), showHint = showHint),
            charKey("9", listOf("⁹"), showHint = showHint),
            charKey("0", listOf("⁰", "ⁿ", "∅"), showHint = showHint)
        )
    }

    private val numberRowCompact = RowSpec(
        isCompactRow = true,
        keys = gboardDigitKeys(showHint = false)
    )

    private fun lettersBottomRow(
        language: Language,
        enterLabel: String
    ): RowSpec {
        val spaceLabel = if (language == Language.KRYASHEN) "Кряшенский" else "English"
        return RowSpec(
            keys = listOf(
                KeySpec(label = "?123", type = KeyType.MODE_SYMBOLS, weight = 1.45f),
                KeySpec(label = "🌐", type = KeyType.LANG_SWITCH, weight = 1.0f),
                charKey(",", listOf(";", "«", "»", "—"), showHint = false, weight = 0.85f),
                KeySpec(label = spaceLabel, output = " ", type = KeyType.SPACE, weight = 4.35f),
                charKey(".", listOf("?", "!", ",", ":", "…", "—", "«", "»"), showHint = false, weight = 0.85f),
                KeySpec(label = enterLabel, type = KeyType.ENTER, weight = 1.5f)
            )
        )
    }

    private fun symbolsBottomRow(
        language: Language,
        enterLabel: String,
        leftPunct: KeySpec,
        rightPunct: KeySpec
    ): RowSpec {
        val lettersLabel = if (language == Language.KRYASHEN) "АБВ" else "ABC"
        val spaceLabel = if (language == Language.KRYASHEN) "Кряшенский" else "English"
        return RowSpec(
            keys = listOf(
                KeySpec(label = lettersLabel, type = KeyType.MODE_LETTERS, weight = 1.5f),
                leftPunct,
                KeySpec(label = "12\n34", type = KeyType.MODE_NUMPAD, weight = 1.05f),
                KeySpec(label = spaceLabel, output = " ", type = KeyType.SPACE, weight = 4.1f),
                rightPunct,
                KeySpec(label = enterLabel, type = KeyType.ENTER, weight = 1.5f)
            )
        )
    }

    fun getRows(
        language: Language,
        mode: KeyboardMode,
        enterLabel: String,
        yatFirstOnE: Boolean
    ): List<RowSpec> {
        return when (mode) {
            KeyboardMode.LETTERS -> when (language) {
                Language.KRYASHEN -> getKryashenRows(enterLabel, yatFirstOnE)
                Language.ENGLISH -> getEnglishRows(enterLabel)
            }
            KeyboardMode.SYMBOLS_1 -> getSymbols1Rows(language, enterLabel)
            KeyboardMode.SYMBOLS_2 -> getSymbols2Rows(language, enterLabel)
            KeyboardMode.NUMPAD -> getNumpadRows(language, enterLabel)
        }
    }

    private fun getKryashenRows(enterLabel: String, yatFirstOnE: Boolean): List<RowSpec> {
        val ePopup = if (yatFirstOnE) {
            listOf("\u0463", "\u0451") // ѣ, ё
        } else {
            listOf("\u0451", "\u0463") // ё, ѣ
        }

        val row1 = RowSpec(
            keys = listOf(
                charKey("й"),
                charKey("ц"),
                charKey("у", listOf("\u04f1")), // ӱ
                charKey("к"),
                charKey("е", ePopup),
                charKey("н", listOf("\u04a5")), // ҥ
                charKey("г"),
                charKey("ш"),
                charKey("щ"),
                charKey("з"),
                charKey("х")
            )
        )

        val row2 = RowSpec(
            keys = listOf(
                charKey("ф", listOf("\u0473")), // ѳ
                charKey("ы", listOf("\u04f9")), // ӹ
                charKey("в", listOf("\u0475")), // ѵ
                charKey("а", listOf("\u04d3")), // ӓ
                charKey("п"),
                charKey("р"),
                charKey("о", listOf("\u04e7")), // ӧ
                charKey("л"),
                charKey("д"),
                charKey("ж"),
                charKey("э")
            )
        )

        val row3 = RowSpec(
            keys = listOf(
                KeySpec(label = "⇧", type = KeyType.SHIFT, weight = 1.35f),
                charKey("я"),
                charKey("ч"),
                charKey("с"),
                charKey("м"),
                charKey("и", listOf("\u0456")), // і
                charKey("т"),
                charKey("ь", listOf("ъ")),
                charKey("б"),
                charKey("ю"),
                KeySpec(label = "⌫", type = KeyType.BACKSPACE, weight = 1.35f)
            )
        )

        return listOf(numberRowCompact, row1, row2, row3, lettersBottomRow(Language.KRYASHEN, enterLabel))
    }

    private fun getEnglishRows(enterLabel: String): List<RowSpec> {
        val row1 = RowSpec(
            keys = listOf(
                charKey("q"),
                charKey("w"),
                charKey("e", listOf("é", "è", "ê", "ë"), showHint = false),
                charKey("r"),
                charKey("t"),
                charKey("y"),
                charKey("u", listOf("ü", "ú", "ù", "û"), showHint = false),
                charKey("i", listOf("í", "ì", "î", "ï"), showHint = false),
                charKey("o", listOf("ö", "ó", "ò", "ô"), showHint = false),
                charKey("p")
            )
        )

        val row2 = RowSpec(
            horizontalInsetFraction = 0.05f,
            keys = listOf(
                charKey("a", listOf("ä", "á", "à", "â"), showHint = false),
                charKey("s", listOf("ß"), showHint = false),
                charKey("d"),
                charKey("f"),
                charKey("g"),
                charKey("h"),
                charKey("j"),
                charKey("k"),
                charKey("l")
            )
        )

        val row3 = RowSpec(
            keys = listOf(
                KeySpec(label = "⇧", type = KeyType.SHIFT, weight = 1.5f),
                charKey("z"),
                charKey("x"),
                charKey("c", listOf("ç"), showHint = false),
                charKey("v"),
                charKey("b"),
                charKey("n", listOf("ñ"), showHint = false),
                charKey("m"),
                KeySpec(label = "⌫", type = KeyType.BACKSPACE, weight = 1.5f)
            )
        )

        return listOf(numberRowCompact, row1, row2, row3, lettersBottomRow(Language.ENGLISH, enterLabel))
    }

    private fun getSymbols1Rows(language: Language, enterLabel: String): List<RowSpec> {
        val row1 = RowSpec(keys = gboardDigitKeys(showHint = false))

        val row2 = RowSpec(
            keys = listOf(
                charKey("@"),
                charKey("#", listOf("№"), showHint = false),
                charKey("\u20bd", listOf("$", "€", "£", "¥", "¢", "₴", "₸", "₿"), showHint = false),
                charKey("_"),
                charKey("&"),
                charKey("-", listOf("—", "–", "·"), showHint = false),
                charKey("+", listOf("±"), showHint = false),
                charKey("(", listOf("<", "{", "["), showHint = false),
                charKey(")", listOf(">", "}", "]"), showHint = false),
                charKey("/", listOf("\\"), showHint = false)
            )
        )

        val row3 = RowSpec(
            keys = listOf(
                KeySpec(label = "=\\<", type = KeyType.MODE_SYMBOLS_ALT, weight = 1.5f),
                charKey("*", listOf("†", "‡", "★"), showHint = false),
                charKey("\"", listOf("«", "»", "„", "“", "”"), showHint = false),
                charKey("'", listOf("‘", "’", "‚", "‹", "›"), showHint = false),
                charKey(":"),
                charKey(";"),
                charKey("!", listOf("¡"), showHint = false),
                charKey("?", listOf("¿"), showHint = false),
                KeySpec(label = "⌫", type = KeyType.BACKSPACE, weight = 1.5f)
            )
        )

        val bottom = symbolsBottomRow(
            language = language,
            enterLabel = enterLabel,
            leftPunct = charKey(",", listOf(";", "«", "»"), showHint = false, weight = 0.92f),
            rightPunct = charKey(".", listOf("…", "?", "!", "—"), showHint = false, weight = 0.92f)
        )

        return listOf(row1, row2, row3, bottom)
    }

    private fun getSymbols2Rows(language: Language, enterLabel: String): List<RowSpec> {
        val row1 = RowSpec(
            keys = listOf(
                charKey("~"),
                charKey("`"),
                charKey("|"),
                charKey("•", listOf("♪", "♥", "♠", "♦", "♣", "★"), showHint = false),
                charKey("√"),
                charKey("π", listOf("Π"), showHint = false),
                charKey("÷"),
                charKey("×"),
                charKey("§", listOf("¶"), showHint = false),
                charKey("Δ", listOf("δ"), showHint = false)
            )
        )

        val row2 = RowSpec(
            keys = listOf(
                charKey("£"),
                charKey("€"),
                charKey("$"),
                charKey("¢"),
                charKey("^", listOf("↑", "↓", "←", "→"), showHint = false),
                charKey("°"),
                charKey("=", listOf("≠", "≈", "∞"), showHint = false),
                charKey("{"),
                charKey("}"),
                charKey("\\")
            )
        )

        val row3 = RowSpec(
            keys = listOf(
                KeySpec(label = "?123", type = KeyType.MODE_SYMBOLS, weight = 1.5f),
                charKey("%", listOf("‰"), showHint = false),
                charKey("©"),
                charKey("®"),
                charKey("™"),
                charKey("✓"),
                charKey("["),
                charKey("]"),
                KeySpec(label = "⌫", type = KeyType.BACKSPACE, weight = 1.5f)
            )
        )

        val bottom = symbolsBottomRow(
            language = language,
            enterLabel = enterLabel,
            leftPunct = charKey("<", listOf("≤", "«", "‹"), showHint = false, weight = 0.92f),
            rightPunct = charKey(">", listOf("≥", "»", "›"), showHint = false, weight = 0.92f)
        )

        return listOf(row1, row2, row3, bottom)
    }

    private fun getNumpadRows(language: Language, enterLabel: String): List<RowSpec> {
        val lettersLabel = if (language == Language.KRYASHEN) "АБВ" else "ABC"
        val row1 = RowSpec(
            keys = listOf(
                charKey("1", listOf("¹", "½", "⅓", "¼"), showHint = false, weight = 1.25f),
                charKey("2", listOf("²", "⅔"), showHint = false, weight = 1.25f),
                charKey("3", listOf("³", "¾"), showHint = false, weight = 1.25f),
                charKey("-", listOf("+", "*", "#", "/", "(", ")"), showHint = true, weight = 0.95f)
            )
        )

        val row2 = RowSpec(
            keys = listOf(
                charKey("4", listOf("⁴"), showHint = false, weight = 1.25f),
                charKey("5", listOf("⁵"), showHint = false, weight = 1.25f),
                charKey("6", listOf("⁶"), showHint = false, weight = 1.25f),
                KeySpec(label = "␣", output = " ", type = KeyType.SPACE, weight = 0.95f)
            )
        )

        val row3 = RowSpec(
            keys = listOf(
                charKey("7", listOf("⁷"), showHint = false, weight = 1.25f),
                charKey("8", listOf("⁸"), showHint = false, weight = 1.25f),
                charKey("9", listOf("⁹"), showHint = false, weight = 1.25f),
                KeySpec(label = "⌫", type = KeyType.BACKSPACE, weight = 0.95f)
            )
        )

        val row4 = RowSpec(
            keys = listOf(
                KeySpec(label = lettersLabel, type = KeyType.MODE_LETTERS, weight = 1.05f),
                charKey(",", listOf("*", "#", ";"), showHint = false, weight = 0.8f),
                charKey("0", listOf("+", "°", "⁰"), showHint = true, weight = 1.1f),
                charKey(".", listOf(":", "/", "(", ")"), showHint = false, weight = 0.8f),
                KeySpec(label = enterLabel, type = KeyType.ENTER, weight = 0.95f)
            )
        )

        return listOf(row1, row2, row3, row4)
    }
}
