package ru.kryashen.ilminsky.keyboard

object KeyboardLayouts {

    private fun numberRow(): List<KeySpec> = listOf(
        KeySpec("1", extraLetters = emptyList(), gboardSymbol = "¹"),
        KeySpec("2", extraLetters = emptyList(), gboardSymbol = "²"),
        KeySpec("3", extraLetters = emptyList(), gboardSymbol = "³"),
        KeySpec("4", extraLetters = emptyList(), gboardSymbol = "⁴"),
        KeySpec("5", extraLetters = emptyList(), gboardSymbol = "½"),
        KeySpec("6"),
        KeySpec("7"),
        KeySpec("8"),
        KeySpec("9"),
        KeySpec("0", extraLetters = emptyList(), gboardSymbol = "°")
    )

    /**
     * Kryashen (Ilminsky) + Russian + Tatar extra letters + Gboard special symbols.
     * Order of extra letters on every key: Kryashen (Ilminsky) letters FIRST, Tatar letters AFTER.
     *   а -> ӓ, ә   |  о -> ӧ, ө   |  у -> ӱ, ү   |  н -> ҥ, ң
     *   х -> һ      |  ж -> җ      |  ы -> ӹ      |  е -> ѣ, ё
     *   и -> і      |  ф -> ѳ      |  в -> ѵ      |  ь -> ъ
     * Gboard symbols match the standard Russian Gboard key layout:
     *   ф(@) ы(#) в(₽) а(%) п(&) р(-) о(+) л(() д()) ж(/) э(~)
     *   я(*) ч(") с(') м(:) и(;) т(!) ь(ъ) б(?) ю(_)
     */
    fun kryashenRows(showNumberRow: Boolean): List<List<KeySpec>> {
        val rows = mutableListOf<List<KeySpec>>()
        if (showNumberRow) {
            rows += numberRow()
        }

        // Row 1 (if number row is hidden, digits 1..0 sit on й..з as Gboard symbols)
        rows += listOf(
            KeySpec("й", gboardSymbol = if (!showNumberRow) "1" else null),
            KeySpec("ц", gboardSymbol = if (!showNumberRow) "2" else null),
            KeySpec("у", extraLetters = listOf("ӱ", "ү"), gboardSymbol = if (!showNumberRow) "3" else null),
            KeySpec("к", gboardSymbol = if (!showNumberRow) "4" else null),
            KeySpec("е", extraLetters = listOf("ѣ", "ё"), gboardSymbol = if (!showNumberRow) "5" else null),
            KeySpec("н", extraLetters = listOf("ҥ", "ң"), gboardSymbol = if (!showNumberRow) "6" else null),
            KeySpec("г", gboardSymbol = if (!showNumberRow) "7" else null),
            KeySpec("ш", gboardSymbol = if (!showNumberRow) "8" else null),
            KeySpec("щ", gboardSymbol = if (!showNumberRow) "9" else null),
            KeySpec("з", gboardSymbol = if (!showNumberRow) "0" else null),
            KeySpec("х", extraLetters = listOf("һ"))
        )

        // Row 2
        rows += listOf(
            KeySpec("ф", extraLetters = listOf("ѳ"), gboardSymbol = "@"),
            KeySpec("ы", extraLetters = listOf("ӹ"), gboardSymbol = "#"),
            KeySpec("в", extraLetters = listOf("ѵ"), gboardSymbol = "₽"),
            KeySpec("а", extraLetters = listOf("ӓ", "ә"), gboardSymbol = "%"),
            KeySpec("п", gboardSymbol = "&"),
            KeySpec("р", gboardSymbol = "-"),
            KeySpec("о", extraLetters = listOf("ӧ", "ө"), gboardSymbol = "+"),
            KeySpec("л", gboardSymbol = "("),
            KeySpec("д", gboardSymbol = ")"),
            KeySpec("ж", extraLetters = listOf("җ"), gboardSymbol = "/"),
            KeySpec("э", gboardSymbol = "~")
        )

        // Row 3
        rows += listOf(
            KeySpec("⇧", action = KeyAction.SHIFT, weight = 1.35f, isFunction = true),
            KeySpec("я", gboardSymbol = "*"),
            KeySpec("ч", gboardSymbol = "\""),
            KeySpec("с", gboardSymbol = "'"),
            KeySpec("м", gboardSymbol = ":"),
            KeySpec("и", extraLetters = listOf("і"), gboardSymbol = ";"),
            KeySpec("т", gboardSymbol = "!"),
            KeySpec("ь", extraLetters = listOf("ъ")),
            KeySpec("б", gboardSymbol = "?"),
            KeySpec("ю", gboardSymbol = "_"),
            KeySpec("⌫", action = KeyAction.BACKSPACE, weight = 1.35f, isFunction = true)
        )

        // Bottom row
        rows += listOf(
            KeySpec("?123", action = KeyAction.MODE_SYMBOLS, weight = 1.45f, isFunction = true),
            KeySpec(",", gboardSymbol = "!", extraLetters = listOf("?", ";", ":"), weight = 0.95f, isFunction = true),
            KeySpec("🌐", action = KeyAction.SWITCH_LANG, weight = 1.0f, isFunction = true),
            KeySpec("Кряшенский", output = " ", action = KeyAction.SPACE, weight = 4.2f, isFunction = false),
            KeySpec(".", gboardSymbol = ",", extraLetters = listOf("!", "?", "…", "—", "«", "»"), weight = 0.95f, isFunction = true),
            KeySpec("⏎", action = KeyAction.ENTER, weight = 1.45f, isFunction = true)
        )

        return rows
    }

    fun englishRows(showNumberRow: Boolean): List<List<KeySpec>> {
        val rows = mutableListOf<List<KeySpec>>()
        if (showNumberRow) {
            rows += numberRow()
        }

        rows += listOf(
            KeySpec("q", gboardSymbol = if (!showNumberRow) "1" else null),
            KeySpec("w", gboardSymbol = if (!showNumberRow) "2" else null),
            KeySpec("e", extraLetters = listOf("é", "è", "ê", "ë"), gboardSymbol = if (!showNumberRow) "3" else null),
            KeySpec("r", gboardSymbol = if (!showNumberRow) "4" else null),
            KeySpec("t", gboardSymbol = if (!showNumberRow) "5" else null),
            KeySpec("y", gboardSymbol = if (!showNumberRow) "6" else null),
            KeySpec("u", extraLetters = listOf("ü", "ú", "ù"), gboardSymbol = if (!showNumberRow) "7" else null),
            KeySpec("i", extraLetters = listOf("í", "ï", "î"), gboardSymbol = if (!showNumberRow) "8" else null),
            KeySpec("o", extraLetters = listOf("ö", "ó", "ô"), gboardSymbol = if (!showNumberRow) "9" else null),
            KeySpec("p", gboardSymbol = if (!showNumberRow) "0" else null)
        )

        rows += listOf(
            KeySpec("a", extraLetters = listOf("ä", "á", "à"), gboardSymbol = "@", weight = 1.05f),
            KeySpec("s", extraLetters = listOf("ß"), gboardSymbol = "#"),
            KeySpec("d", gboardSymbol = "$"),
            KeySpec("f", gboardSymbol = "_"),
            KeySpec("g", gboardSymbol = "&"),
            KeySpec("h", gboardSymbol = "-"),
            KeySpec("j", gboardSymbol = "+"),
            KeySpec("k", gboardSymbol = "("),
            KeySpec("l", gboardSymbol = ")", weight = 1.05f)
        )

        rows += listOf(
            KeySpec("⇧", action = KeyAction.SHIFT, weight = 1.45f, isFunction = true),
            KeySpec("z", gboardSymbol = "*"),
            KeySpec("x", gboardSymbol = "\""),
            KeySpec("c", extraLetters = listOf("ç"), gboardSymbol = "'"),
            KeySpec("v", gboardSymbol = ":"),
            KeySpec("b", gboardSymbol = ";"),
            KeySpec("n", extraLetters = listOf("ñ"), gboardSymbol = "!"),
            KeySpec("m", gboardSymbol = "?"),
            KeySpec("⌫", action = KeyAction.BACKSPACE, weight = 1.45f, isFunction = true)
        )

        rows += listOf(
            KeySpec("?123", action = KeyAction.MODE_SYMBOLS, weight = 1.45f, isFunction = true),
            KeySpec(",", gboardSymbol = "!", weight = 0.95f, isFunction = true),
            KeySpec("🌐", action = KeyAction.SWITCH_LANG, weight = 1.0f, isFunction = true),
            KeySpec("English", output = " ", action = KeyAction.SPACE, weight = 4.2f, isFunction = false),
            KeySpec(".", gboardSymbol = ",", extraLetters = listOf("!", "?", "…", "—"), weight = 0.95f, isFunction = true),
            KeySpec("⏎", action = KeyAction.ENTER, weight = 1.45f, isFunction = true)
        )

        return rows
    }

    fun symbolsPage1Rows(): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("1"), KeySpec("2"), KeySpec("3"), KeySpec("4"), KeySpec("5"),
            KeySpec("6"), KeySpec("7"), KeySpec("8"), KeySpec("9"), KeySpec("0")
        ),
        listOf(
            KeySpec("@"), KeySpec("#"), KeySpec("₽", extraLetters = listOf("$", "€", "£")),
            KeySpec("_"), KeySpec("&"), KeySpec("-", extraLetters = listOf("—", "–")),
            KeySpec("+"), KeySpec("("), KeySpec(")"), KeySpec("/")
        ),
        listOf(
            KeySpec("=\\<", action = KeyAction.MODE_SYMBOLS_EXT, weight = 1.45f, isFunction = true),
            KeySpec("*"), KeySpec("\"", extraLetters = listOf("«", "»", "„", "“")),
            KeySpec("'"), KeySpec(":"), KeySpec(";"), KeySpec("!"), KeySpec("?"),
            KeySpec("⌫", action = KeyAction.BACKSPACE, weight = 1.45f, isFunction = true)
        ),
        listOf(
            KeySpec("АБВ", action = KeyAction.MODE_LETTERS, weight = 1.45f, isFunction = true),
            KeySpec(",", weight = 0.95f, isFunction = true),
            KeySpec("🌐", action = KeyAction.SWITCH_LANG, weight = 1.0f, isFunction = true),
            KeySpec("Пробел", output = " ", action = KeyAction.SPACE, weight = 4.2f),
            KeySpec(".", weight = 0.95f, isFunction = true),
            KeySpec("⏎", action = KeyAction.ENTER, weight = 1.45f, isFunction = true)
        )
    )

    fun symbolsPage2Rows(): List<List<KeySpec>> = listOf(
        listOf(
            KeySpec("~"), KeySpec("`"), KeySpec("|"), KeySpec("•"), KeySpec("√"),
            KeySpec("π"), KeySpec("÷"), KeySpec("×"), KeySpec("§"), KeySpec("№")
        ),
        listOf(
            KeySpec("£"), KeySpec("€"), KeySpec("$"), KeySpec("%"), KeySpec("^"),
            KeySpec("°"), KeySpec("="), KeySpec("{"), KeySpec("}"), KeySpec("\\")
        ),
        listOf(
            KeySpec("?123", action = KeyAction.MODE_SYMBOLS, weight = 1.45f, isFunction = true),
            KeySpec("«"), KeySpec("»"), KeySpec("["), KeySpec("]"),
            KeySpec("<"), KeySpec(">"), KeySpec("—"),
            KeySpec("⌫", action = KeyAction.BACKSPACE, weight = 1.45f, isFunction = true)
        ),
        listOf(
            KeySpec("АБВ", action = KeyAction.MODE_LETTERS, weight = 1.45f, isFunction = true),
            KeySpec("…", weight = 0.95f, isFunction = true),
            KeySpec("🌐", action = KeyAction.SWITCH_LANG, weight = 1.0f, isFunction = true),
            KeySpec("Пробел", output = " ", action = KeyAction.SPACE, weight = 4.2f),
            KeySpec("©", extraLetters = listOf("®", "™"), weight = 0.95f, isFunction = true),
            KeySpec("⏎", action = KeyAction.ENTER, weight = 1.45f, isFunction = true)
        )
    )
}
