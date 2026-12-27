package ru.kryashen.ilminsky.keyboard

import java.util.Locale

enum class Language {
    KRYASHEN,
    ENGLISH
}

enum class KeyboardMode {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2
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
    val isNumberRow: Boolean = false,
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

    fun toUpper(value: String): String {
        return ilminskyUpperMap[value] ?: value.uppercase(Locale.ROOT)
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

    private val numberRow = RowSpec(
        isNumberRow = true,
        keys = listOf(
            charKey("1", listOf("!", "¹"), showHint = false),
            charKey("2", listOf("\"", "²", "«", "»"), showHint = false),
            charKey("3", listOf("№", "³"), showHint = false),
            charKey("4", listOf(";", "$"), showHint = false),
            charKey("5", listOf("%", "‰"), showHint = false),
            charKey("6", listOf(":"), showHint = false),
            charKey("7", listOf("?"), showHint = false),
            charKey("8", listOf("*", "\u20bd"), showHint = false), // * and ₽
            charKey("9", listOf("("), showHint = false),
            charKey("0", listOf(")", "°"), showHint = false)
        )
    )

    private fun bottomRow(
        language: Language,
        mode: KeyboardMode,
        enterLabel: String
    ): RowSpec {
        val leftKey = if (mode == KeyboardMode.LETTERS) {
            KeySpec(label = "1#?", type = KeyType.MODE_SYMBOLS, weight = 1.45f)
        } else {
            val lettersLabel = if (language == Language.KRYASHEN) "АБВ" else "ABC"
            KeySpec(label = lettersLabel, type = KeyType.MODE_LETTERS, weight = 1.45f)
        }

        val spaceLabel = if (language == Language.KRYASHEN) "Кряшенский" else "English"

        return RowSpec(
            keys = listOf(
                leftKey,
                KeySpec(label = "🌐", type = KeyType.LANG_SWITCH, weight = 1.0f),
                charKey(",", listOf(";", "«", "»", "—"), showHint = false, weight = 0.85f),
                KeySpec(label = spaceLabel, output = " ", type = KeyType.SPACE, weight = 4.35f),
                charKey(".", listOf("?", "!", ",", ":", "…", "—", "«", "»"), showHint = false, weight = 0.85f),
                KeySpec(label = enterLabel, type = KeyType.ENTER, weight = 1.5f)
            )
        )
    }

    fun getRows(
        language: Language,
        mode: KeyboardMode,
        enterLabel: String
    ): List<RowSpec> {
        return when (mode) {
            KeyboardMode.LETTERS -> when (language) {
                Language.KRYASHEN -> getKryashenRows(enterLabel)
                Language.ENGLISH -> getEnglishRows(enterLabel)
            }
            KeyboardMode.SYMBOLS_1 -> getSymbols1Rows(language, enterLabel)
            KeyboardMode.SYMBOLS_2 -> getSymbols2Rows(language, enterLabel)
        }
    }

    private fun getKryashenRows(enterLabel: String): List<RowSpec> {
        val row1 = RowSpec(
            keys = listOf(
                charKey("й"),
                charKey("ц"),
                charKey("у", listOf("\u04f1")),            // ӱ
                charKey("к"),
                charKey("е", listOf("\u0463", "\u0451")), // ѣ, ё
                charKey("н", listOf("\u04a5")),            // ҥ
                charKey("г"),
                charKey("ш"),
                charKey("щ"),
                charKey("з"),
                charKey("х")
            )
        )

        val row2 = RowSpec(
            keys = listOf(
                charKey("ф", listOf("\u0473")),            // ѳ
                charKey("ы", listOf("\u04f9")),            // ӹ
                charKey("в", listOf("\u0475")),            // ѵ
                charKey("а", listOf("\u04d3")),            // ӓ
                charKey("п"),
                charKey("р"),
                charKey("о", listOf("\u04e7")),            // ӧ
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
                charKey("и", listOf("\u0456")),            // і
                charKey("т"),
                charKey("ь", listOf("ъ")),
                charKey("б"),
                charKey("ю"),
                KeySpec(label = "⌫", type = KeyType.BACKSPACE, weight = 1.35f)
            )
        )

        return listOf(numberRow, row1, row2, row3, bottomRow(Language.KRYASHEN, KeyboardMode.LETTERS, enterLabel))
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

        return listOf(numberRow, row1, row2, row3, bottomRow(Language.ENGLISH, KeyboardMode.LETTERS, enterLabel))
    }

    private fun getSymbols1Rows(language: Language, enterLabel: String): List<RowSpec> {
        val row1 = RowSpec(
            keys = listOf(
                charKey("@"),
                charKey("#"),
                charKey("\u20bd", listOf("$", "€", "£", "¥"), showHint = true), // ₽
                charKey("_"),
                charKey("&"),
                charKey("-", listOf("—", "–"), showHint = true),
                charKey("+", listOf("±"), showHint = false),
                charKey("("),
                charKey(")"),
                charKey("/", listOf("\\"), showHint = false)
            )
        )

        val row2 = RowSpec(
            keys = listOf(
                charKey("*"),
                charKey("\"", listOf("«", "»", "„", "“"), showHint = true),
                charKey("'"),
                charKey(":"),
                charKey(";"),
                charKey("!", listOf("¡"), showHint = false),
                charKey("?", listOf("¿"), showHint = false),
                charKey("%"),
                charKey("№"),
                charKey("=")
            )
        )

        val row3 = RowSpec(
            keys = listOf(
                KeySpec(label = "=\\<", type = KeyType.MODE_SYMBOLS_ALT, weight = 1.5f),
                charKey("«"),
                charKey("»"),
                charKey("—"),
                charKey("…"),
                charKey("\\"),
                charKey("["),
                charKey("]"),
                KeySpec(label = "⌫", type = KeyType.BACKSPACE, weight = 1.5f)
            )
        )

        return listOf(numberRow, row1, row2, row3, bottomRow(language, KeyboardMode.SYMBOLS_1, enterLabel))
    }

    private fun getSymbols2Rows(language: Language, enterLabel: String): List<RowSpec> {
        val row1 = RowSpec(
            keys = listOf(
                charKey("~"),
                charKey("`"),
                charKey("|"),
                charKey("•"),
                charKey("√"),
                charKey("π"),
                charKey("÷"),
                charKey("×"),
                charKey("§"),
                charKey("Δ")
            )
        )

        val row2 = RowSpec(
            keys = listOf(
                charKey("$"),
                charKey("€"),
                charKey("£"),
                charKey("¥"),
                charKey("^"),
                charKey("°"),
                charKey("{"),
                charKey("}"),
                charKey("<"),
                charKey(">")
            )
        )

        val row3 = RowSpec(
            keys = listOf(
                KeySpec(label = "1#?", type = KeyType.MODE_SYMBOLS, weight = 1.5f),
                charKey("©"),
                charKey("®"),
                charKey("™"),
                charKey("✓"),
                charKey("±"),
                charKey("≠"),
                charKey("≈"),
                KeySpec(label = "⌫", type = KeyType.BACKSPACE, weight = 1.5f)
            )
        )

        return listOf(numberRow, row1, row2, row3, bottomRow(language, KeyboardMode.SYMBOLS_2, enterLabel))
    }
}
