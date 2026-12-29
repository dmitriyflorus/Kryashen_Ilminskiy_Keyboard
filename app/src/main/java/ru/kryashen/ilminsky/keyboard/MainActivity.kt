package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var wordSuggester: WordSuggester
    private var statusBadge: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        wordSuggester = WordSuggester(this)
        setContentView(buildUi())
    }

    override fun onResume() {
        super.onResume()
        updateImeStatus()
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).toInt()

    private fun buildUi(): View {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B0F17"))
            isVerticalScrollBarEnabled = false
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16f), dp(20f), dp(16f), dp(28f))
        }

        // Header card
        val headerCard = makeCard()
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = TextView(this).apply {
            text = "Кряшенская (Ильминский)"
            setTextColor(Color.parseColor("#F4F7FC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(Typeface.DEFAULT_BOLD)
        }
        titleRow.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val ver = TextView(this).apply {
            text = "v2.2"
            setTextColor(Color.parseColor("#7CC4FF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTypeface(Typeface.DEFAULT_BOLD)
            setPadding(dp(9f), dp(3f), dp(9f), dp(3f))
            background = GlassDrawables.makeGlassCardDrawable(
                Color.parseColor("#2A3B82F6"), Color.parseColor("#777CC4FF"), dp(10f).toFloat(), dp(1f)
            )
        }
        titleRow.addView(ver)
        headerCard.addView(titleRow)

        val badge = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(6f), 0, dp(12f))
        }
        statusBadge = badge
        headerCard.addView(badge)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val btnEnable = makeActionButton("1. Включить") {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        val btnSelect = makeActionButton("2. Выбрать") {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        }
        btnRow.addView(btnEnable, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(8f)
        })
        btnRow.addView(btnSelect, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        headerCard.addView(btnRow)
        root.addView(headerCard, cardLp())

        // Test input box
        val testCard = makeCard()
        testCard.addView(makeSectionTitle("Проверка клавиатуры"))
        val edit = EditText(this).apply {
            hint = "Набери текст, проверь стекло, зажатие клавиш и «моли»..."
            setTextColor(Color.parseColor("#F4F7FC"))
            setHintTextColor(Color.parseColor("#7A8BA6"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(dp(12f), dp(10f), dp(12f), dp(10f))
            background = GlassDrawables.makeGlassCardDrawable(
                Color.parseColor("#18FFFFFF"), Color.parseColor("#35FFFFFF"), dp(12f).toFloat(), dp(1f)
            )
        }
        testCard.addView(edit, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8f)
        })
        root.addView(testCard, cardLp())

        // Long-press order card
        val orderCard = makeCard()
        orderCard.addView(makeSectionTitle("Порядок при зажатии клавиши"))
        orderCard.addView(makeHintText("Например, на клавише «а» доступны кряшенская ӓ, татарская ә и спецсимвол Gboard %:"))
        val orderGroup = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
            setPadding(0, dp(6f), 0, 0)
        }
        val rbLettersFirst = makeRadioButton("Сначала допбуквы (ӓ, ә), потом спецсимвол (%)")
        val rbSymbolFirst = makeRadioButton("Сначала спецсимвол (%), потом допбуквы (ӓ, ә)")
        orderGroup.addView(rbLettersFirst)
        orderGroup.addView(rbSymbolFirst)
        if (prefs.longPressOrder == LongPressOrder.SYMBOL_FIRST) {
            rbSymbolFirst.isChecked = true
        } else {
            rbLettersFirst.isChecked = true
        }
        orderGroup.setOnCheckedChangeListener { _, checkedId ->
            prefs.longPressOrder = if (checkedId == rbSymbolFirst.id) {
                LongPressOrder.SYMBOL_FIRST
            } else {
                LongPressOrder.LETTERS_FIRST
            }
        }
        orderCard.addView(orderGroup)
        root.addView(orderCard, cardLp())

        // Glass theme card
        val themeCard = makeCard()
        themeCard.addView(makeSectionTitle("Стеклянная тема"))
        themeCard.addView(makeHintText("Отрисовка слоями без аппаратного размытия — без чёрных квадратов на любых экранах."))
        val themeGroup = RadioGroup(this).apply {
            orientation = RadioGroup.VERTICAL
            setPadding(0, dp(6f), 0, 0)
        }
        val themeRadios = LinkedHashMap<Int, GlassThemeId>()
        for (t in GlassThemeId.entries) {
            val rb = makeRadioButton(t.title)
            themeGroup.addView(rb)
            themeRadios[rb.id] = t
            if (prefs.glassTheme == t) rb.isChecked = true
        }
        themeGroup.setOnCheckedChangeListener { _, checkedId ->
            themeRadios[checkedId]?.let { prefs.glassTheme = it }
        }
        themeCard.addView(themeGroup)
        root.addView(themeCard, cardLp())

        // Input toggles card
        val inputCard = makeCard()
        inputCard.addView(makeSectionTitle("Ввод и подсказки"))
        inputCard.addView(makeSwitchRow("Цифровой ряд сверху", prefs.showNumberRow) { prefs.showNumberRow = it })
        inputCard.addView(makeSwitchRow("Подсказки слов (Trie)", prefs.suggestionsEnabled) { prefs.suggestionsEnabled = it })
        inputCard.addView(makeSwitchRow("Автозамена опечаток по пробелу", prefs.autoCorrectEnabled) { prefs.autoCorrectEnabled = it })
        inputCard.addView(makeSwitchRow("Автозаглавные в начале предложений", prefs.autoCapEnabled) { prefs.autoCapEnabled = it })
        inputCard.addView(makeSwitchRow("Точка по двойному пробелу", prefs.doubleSpacePeriod) { prefs.doubleSpacePeriod = it })
        inputCard.addView(makeSwitchRow("Виброотклик клавиш", prefs.hapticEnabled) { prefs.hapticEnabled = it })
        root.addView(inputCard, cardLp())

        // Ergonomics card (height + delay)
        val ergoCard = makeCard()
        ergoCard.addView(makeSectionTitle("Эргономика"))

        ergoCard.addView(makeHintText("Высота клавиш:"))
        val heightGroup = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            setPadding(0, dp(4f), 0, dp(10f))
        }
        val heightOpts = listOf(0.90f to "Компакт", 1.0f to "Стандарт", 1.12f to "Высокая")
        val heightMap = LinkedHashMap<Int, Float>()
        for ((scale, label) in heightOpts) {
            val rb = makeRadioButton(label)
            heightGroup.addView(rb, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            heightMap[rb.id] = scale
            if (kotlin.math.abs(prefs.keyHeightScale - scale) < 0.04f) rb.isChecked = true
        }
        heightGroup.setOnCheckedChangeListener { _, checkedId ->
            heightMap[checkedId]?.let { prefs.keyHeightScale = it }
        }
        ergoCard.addView(heightGroup)

        ergoCard.addView(makeHintText("Задержка зажатия клавиши:"))
        val delayGroup = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            setPadding(0, dp(4f), 0, 0)
        }
        val delayOpts = listOf(220L to "220 мс", 300L to "300 мс", 420L to "420 мс")
        val delayMap = LinkedHashMap<Int, Long>()
        for ((ms, label) in delayOpts) {
            val rb = makeRadioButton(label)
            delayGroup.addView(rb, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            delayMap[rb.id] = ms
            if (kotlin.math.abs(prefs.longPressDelayMs - ms) < 35L) rb.isChecked = true
        }
        delayGroup.setOnCheckedChangeListener { _, checkedId ->
            delayMap[checkedId]?.let { prefs.longPressDelayMs = it }
        }
        ergoCard.addView(delayGroup)
        root.addView(ergoCard, cardLp())

        // Reference card for extra letters + dictionary reset
        val refCard = makeCard()
        refCard.addView(makeSectionTitle("Дополнительные буквы"))
        refCard.addView(
            makeHintText(
                "Кряшенские (Ильминский) идут первыми, татарские — сразу после них:\n" +
                    "а → ӓ, ә   •   о → ӧ, ө   •   у → ӱ, ү   •   н → ҥ, ң\n" +
                    "ы → ӹ   •   е → ѣ, ё   •   и → і   •   ф → ѳ   •   в → ѵ\n" +
                    "х → һ   •   ж → җ   •   ь → ъ\n\n" +
                    "Жесты: свайп по пробелу двигает курсор, свайп влево от ⌫ удаляет слово."
            )
        )
        val clearDictBtn = makeActionButton("Очистить личный словарь") {
            wordSuggester.clearUserWords()
            Toast.makeText(this, "Личный словарь очищен", Toast.LENGTH_SHORT).show()
        }
        refCard.addView(clearDictBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(10f)
        })
        root.addView(refCard, cardLp())

        scroll.addView(root)
        updateImeStatus()
        return scroll
    }

    private fun updateImeStatus() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val enabled = imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
        statusBadge?.apply {
            if (enabled) {
                text = "Статус: клавиатура включена в системе"
                setTextColor(Color.parseColor("#5EEAD4"))
            } else {
                text = "Статус: не включена — нажми «1. Включить»"
                setTextColor(Color.parseColor("#FBBF24"))
            }
        }
    }

    private fun cardLp(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(12f)
        }

    private fun makeCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14f), dp(14f), dp(14f), dp(14f))
        background = GlassDrawables.makeGlassCardDrawable(
            Color.parseColor("#16FFFFFF"),
            Color.parseColor("#2EFFFFFF"),
            dp(16f).toFloat(),
            dp(1f)
        )
    }

    private fun makeSectionTitle(textStr: String): TextView = TextView(this).apply {
        text = textStr
        setTextColor(Color.parseColor("#F4F7FC"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
        setTypeface(Typeface.DEFAULT_BOLD)
        setPadding(0, 0, 0, dp(4f))
    }

    private fun makeHintText(textStr: String): TextView = TextView(this).apply {
        text = textStr
        setTextColor(Color.parseColor("#9DB0CA"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
        setLineSpacing(dp(2f).toFloat(), 1f)
    }

    private fun makeRadioButton(label: String): RadioButton = RadioButton(this).apply {
        id = View.generateViewId()
        text = label
        setTextColor(Color.parseColor("#E2E8F0"))
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
        setPadding(dp(6f), dp(6f), dp(4f), dp(6f))
    }

    private fun makeActionButton(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        setTypeface(Typeface.DEFAULT_BOLD)
        gravity = Gravity.CENTER
        setPadding(dp(12f), dp(11f), dp(12f), dp(11f))
        background = GlassDrawables.makeGlassCardDrawable(
            Color.parseColor("#CC2563EB"),
            Color.parseColor("#8893C5FD"),
            dp(12f).toFloat(),
            dp(1f)
        )
        setOnClickListener { onClick() }
    }

    private fun makeSwitchRow(label: String, initial: Boolean, onChanged: (Boolean) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6f), 0, dp(6f))
        }
        val tv = TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#E2E8F0"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        }
        val sw = SwitchCompat(this).apply {
            isChecked = initial
            setOnCheckedChangeListener { _, isChecked -> onChanged(isChecked) }
        }
        row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(sw)
        return row
    }
}
