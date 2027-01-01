package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.WindowCompat
import androidx.core.widget.CompoundButtonCompat

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: Prefs
    private lateinit var wordSuggester: WordSuggester
    private lateinit var uiPalette: GlassPalette
    private var statusBadge: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        wordSuggester = WordSuggester(this)
        uiPalette = GlassThemes.resolve(this, GlassThemeId.KRYASHEN)
        applySystemBars()
        setContentView(buildUi())
    }

    override fun onResume() {
        super.onResume()
        updateImeStatus()
    }

    private fun applySystemBars() {
        try {
            window.statusBarColor = uiPalette.backdropTop
            window.navigationBarColor = uiPalette.backdropBottom
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        } catch (_: Exception) {
        }
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).toInt()
    private fun dpf(v: Float): Float = v * resources.displayMetrics.density

    private fun buildUi(): View {
        val backdrop = KryashenBackdropLayout(this, uiPalette)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            isVerticalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16f), dp(18f), dp(16f), dp(28f))
        }

        // --- Header Card ---
        val headerCard = makeGlassCard(featured = true)
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val iconView = ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        titleRow.addView(
            iconView,
            LinearLayout.LayoutParams(dp(44f), dp(44f)).apply {
                marginEnd = dp(12f)
            }
        )

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val title = TextView(this).apply {
            text = "Кряшенская"
            setTextColor(uiPalette.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD))
        }
        val subtitle = TextView(this).apply {
            text = "Алфавит Н. И. Ильминского"
            setTextColor(uiPalette.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setPadding(0, dp(1f), 0, 0)
        }
        titleCol.addView(title)
        titleCol.addView(subtitle)
        titleRow.addView(titleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val ver = TextView(this).apply {
            text = "v2.8"
            setTextColor(uiPalette.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTypeface(Typeface.DEFAULT_BOLD)
            setPadding(dp(10f), dp(4f), dp(10f), dp(4f))
            background = GlassDrawables.makeGlassCardDrawable(
                Color.parseColor("#44C81E3E"),
                Color.parseColor("#C8F5C469"),
                dpf(10f),
                dp(1f).coerceAtLeast(1)
            )
        }
        titleRow.addView(ver)
        headerCard.addView(titleRow)

        val badge = TextView(this).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(10f), 0, dp(12f))
        }
        statusBadge = badge
        headerCard.addView(badge)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val btnEnable = makeActionButton("1. Включить", primary = true) {
            startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        val btnSelect = makeActionButton("2. Выбрать", primary = false) {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showInputMethodPicker()
        }
        btnRow.addView(
            btnEnable,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(8f)
            }
        )
        btnRow.addView(btnSelect, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        headerCard.addView(btnRow)
        root.addView(headerCard, cardLp())

        // --- Test Field Card ---
        val testCard = makeGlassCard()
        testCard.addView(makeSectionTitle("Проверка клавиатуры"))
        val edit = EditText(this).apply {
            hint = "Введите текст для проверки..."
            setTextColor(uiPalette.textPrimary)
            setHintTextColor(Color.parseColor("#8CE4CFD5"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setPadding(dp(12f), dp(11f), dp(12f), dp(11f))
            background = GlassDrawables.makeGlassCardDrawable(
                Color.parseColor("#3812060B"),
                Color.parseColor("#66F5C469"),
                dpf(12f),
                dp(1f).coerceAtLeast(1)
            )
        }
        testCard.addView(
            edit,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(8f)
            }
        )
        root.addView(testCard, cardLp())

        // --- Long Press Order Card ---
        val orderCard = makeGlassCard()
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

        // --- Glass Theme Card ---
        val themeCard = makeGlassCard()
        themeCard.addView(makeSectionTitle("Стеклянная тема клавиатуры"))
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

        // --- Input & Suggestions Card ---
        val inputCard = makeGlassCard()
        inputCard.addView(makeSectionTitle("Ввод и подсказки"))
        val switches = listOf(
            Triple("Цифровой ряд сверху", prefs.showNumberRow) { v: Boolean -> prefs.showNumberRow = v },
            Triple("Подсказки слов (Trie)", prefs.suggestionsEnabled) { v: Boolean -> prefs.suggestionsEnabled = v },
            Triple("Автозамена опечаток по пробелу", prefs.autoCorrectEnabled) { v: Boolean -> prefs.autoCorrectEnabled = v },
            Triple("Умные зоны нажатия (Trie)", prefs.smartHitboxesEnabled) { v: Boolean -> prefs.smartHitboxesEnabled = v },
            Triple("Автозаглавные в начале предложений", prefs.autoCapEnabled) { v: Boolean -> prefs.autoCapEnabled = v },
            Triple("Точка по двойному пробелу", prefs.doubleSpacePeriod) { v: Boolean -> prefs.doubleSpacePeriod = v },
            Triple("Виброотклик клавиш", prefs.hapticEnabled) { v: Boolean -> prefs.hapticEnabled = v }
        )
        switches.forEachIndexed { idx, (label, initial, setter) ->
            inputCard.addView(makeSwitchRow(label, initial, setter))
            if (idx < switches.lastIndex) {
                inputCard.addView(makeSubtleDivider())
            }
        }
        root.addView(inputCard, cardLp())

        // --- Ergonomics Card (Segmented Glass Pills — zero text wrapping!) ---
        val ergoCard = makeGlassCard()
        ergoCard.addView(makeSectionTitle("Эргономика"))

        ergoCard.addView(makeHintText("Высота клавиш:").apply { setPadding(0, dp(4f), 0, dp(6f)) })
        val heightOpts = listOf(0.90f to "Компакт", 1.0f to "Стандарт", 1.12f to "Высокая")
        val initialHeightIdx = heightOpts.indexOfFirst { kotlin.math.abs(prefs.keyHeightScale - it.first) < 0.04f }
            .let { if (it >= 0) it else 1 }
        ergoCard.addView(
            makeSegmentedGlassRow(
                labels = heightOpts.map { it.second },
                initialIndex = initialHeightIdx
            ) { idx ->
                prefs.keyHeightScale = heightOpts[idx].first
            }
        )

        ergoCard.addView(makeHintText("Задержка зажатия клавиши:").apply { setPadding(0, dp(12f), 0, dp(6f)) })
        val delayOpts = listOf(220L to "220 мс", 300L to "300 мс", 420L to "420 мс")
        val initialDelayIdx = delayOpts.indexOfFirst { kotlin.math.abs(prefs.longPressDelayMs - it.first) < 35L }
            .let { if (it >= 0) it else 1 }
        ergoCard.addView(
            makeSegmentedGlassRow(
                labels = delayOpts.map { it.second },
                initialIndex = initialDelayIdx
            ) { idx ->
                prefs.longPressDelayMs = delayOpts[idx].first
            }
        )
        root.addView(ergoCard, cardLp())

        // --- Reference Card ---
        val refCard = makeGlassCard()
        refCard.addView(makeSectionTitle("Дополнительные буквы"))
        refCard.addView(
            makeHintText(
                "Кряшенские (Ильминский) идут первыми, татарские — сразу после них:\n" +
                    "а → ӓ, ә   •   о → ӧ, ө   •   у → ӱ, ү   •   н → ҥ, ң\n" +
                    "ы → ӹ   •   е → ѣ, ё   •   и → і   •   ф → ѳ   •   в → ѵ\n" +
                    "х → һ   •   ж → җ   •   ь → ъ\n\n" +
                    "Жесты: свайп по пробелу двигает курсор, свайп влево от ⌫ удаляет слово."
            ).apply {
                setPadding(0, dp(2f), 0, 0)
            }
        )
        val clearDictBtn = makeActionButton("Очистить личный словарь", primary = false) {
            wordSuggester.clearUserWords()
            Toast.makeText(this, "Личный словарь очищен", Toast.LENGTH_SHORT).show()
        }
        refCard.addView(
            clearDictBtn,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12f)
            }
        )
        root.addView(refCard, cardLp())

        scroll.addView(root)
        backdrop.addView(
            scroll,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        )
        updateImeStatus()
        return backdrop
    }

    private fun updateImeStatus() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val enabled = imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
        statusBadge?.apply {
            if (enabled) {
                text = "Статус: клавиатура включена в системе"
                setTextColor(Color.parseColor("#86EFAC"))
            } else {
                text = "Статус: не включена — нажми «1. Включить»"
                setTextColor(uiPalette.accent)
            }
        }
    }

    private fun cardLp(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(12f)
        }

    private fun makeGlassCard(featured: Boolean = false): LinearLayout =
        KryashenGlassCard(this, uiPalette, featured).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15f), dp(14f), dp(15f), dp(14f))
        }

    private fun makeSectionTitle(textStr: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(5f))
        }
        val marker = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(uiPalette.accent, uiPalette.actionFillTop)
            ).apply {
                cornerRadius = dpf(2f)
            }
        }
        row.addView(
            marker,
            LinearLayout.LayoutParams(dp(3f), dp(15f)).apply {
                marginEnd = dp(8f)
            }
        )
        val tv = TextView(this).apply {
            text = textStr
            setTextColor(uiPalette.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD))
        }
        row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        return row
    }

    private fun makeHintText(textStr: String): TextView = TextView(this).apply {
        text = textStr
        setTextColor(uiPalette.textSecondary)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
        setLineSpacing(dpf(2.5f), 1f)
    }

    private fun makeSubtleDivider(): View = View(this).apply {
        setBackgroundColor(Color.parseColor("#1EF5C469"))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1f).coerceAtLeast(1))
    }

    private fun makeRadioButton(label: String): RadioButton = RadioButton(this).apply {
        id = View.generateViewId()
        text = label
        setTextColor(uiPalette.textPrimary)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
        setPadding(dp(6f), dp(7f), dp(4f), dp(7f))
        val tint = ColorStateList(
            arrayOf(
                intArrayOf(android.R.attr.state_checked),
                intArrayOf(-android.R.attr.state_checked)
            ),
            intArrayOf(
                uiPalette.accent,
                Color.parseColor("#90E4CFD5")
            )
        )
        CompoundButtonCompat.setButtonTintList(this, tint)
    }

    private fun makeSegmentedGlassRow(
        labels: List<String>,
        initialIndex: Int,
        onSelected: (Int) -> Unit
    ): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val views = mutableListOf<TextView>()
        val strokePx = dp(1f).coerceAtLeast(1)

        fun applySelection(selectedIdx: Int) {
            views.forEachIndexed { idx, tv ->
                val active = idx == selectedIdx
                if (active) {
                    tv.setTextColor(uiPalette.textPrimary)
                    tv.setTypeface(Typeface.DEFAULT_BOLD)
                    tv.background = GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        intArrayOf(Color.parseColor("#D8C81E3E"), Color.parseColor("#CC88122C"))
                    ).apply {
                        cornerRadius = dpf(11f)
                        setStroke(strokePx, Color.parseColor("#E0F5C469"))
                    }
                } else {
                    tv.setTextColor(uiPalette.textSecondary)
                    tv.setTypeface(Typeface.DEFAULT)
                    tv.background = GlassDrawables.makeGlassCardDrawable(
                        Color.parseColor("#1CFFF0F3"),
                        Color.parseColor("#3AF5C469"),
                        dpf(11f),
                        strokePx
                    )
                }
            }
        }

        labels.forEachIndexed { idx, label ->
            val pill = TextView(this).apply {
                text = label
                maxLines = 1
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(dp(6f), dp(9f), dp(6f), dp(9f))
                setOnClickListener {
                    applySelection(idx)
                    onSelected(idx)
                }
            }
            views.add(pill)
            row.addView(
                pill,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx < labels.lastIndex) marginEnd = dp(6f)
                }
            )
        }
        applySelection(initialIndex)
        return row
    }

    private fun makeActionButton(label: String, primary: Boolean, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        setTextColor(uiPalette.textPrimary)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        setTypeface(Typeface.DEFAULT_BOLD)
        gravity = Gravity.CENTER
        setPadding(dp(12f), dp(11f), dp(12f), dp(11f))
        val strokePx = dp(1f).coerceAtLeast(1)
        background = if (primary) {
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(uiPalette.actionFillTop, uiPalette.actionFillBottom)
            ).apply {
                cornerRadius = dpf(12f)
                setStroke(strokePx, uiPalette.actionBorder)
            }
        } else {
            GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#389F2A44"), Color.parseColor("#225E1426"))
            ).apply {
                cornerRadius = dpf(12f)
                setStroke(strokePx, Color.parseColor("#78F5C469"))
            }
        }
        setOnClickListener { onClick() }
    }

    private fun makeSwitchRow(label: String, initial: Boolean, onChanged: (Boolean) -> Unit): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(7f), 0, dp(7f))
        }
        val tv = TextView(this).apply {
            text = label
            setTextColor(uiPalette.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        }
        val sw = SwitchCompat(this).apply {
            isChecked = initial
            thumbTintList = ColorStateList(
                arrayOf(
                    intArrayOf(android.R.attr.state_checked),
                    intArrayOf(-android.R.attr.state_checked)
                ),
                intArrayOf(
                    Color.parseColor("#FFFDE68A"),
                    Color.parseColor("#FFD6C2C8")
                )
            )
            trackTintList = ColorStateList(
                arrayOf(
                    intArrayOf(android.R.attr.state_checked),
                    intArrayOf(-android.R.attr.state_checked)
                ),
                intArrayOf(
                    Color.parseColor("#C4D62848"),
                    Color.parseColor("#38FFF0F3")
                )
            )
            setOnCheckedChangeListener { _, isChecked -> onChanged(isChecked) }
        }
        row.addView(tv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            marginEnd = dp(8f)
        })
        row.addView(sw)
        return row
    }

    private class KryashenBackdropLayout(
        context: Context,
        private val palette: GlassPalette
    ) : FrameLayout(context) {
        private val dp = resources.displayMetrics.density
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val trimPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        init {
            setWillNotDraw(false)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            GlassDrawables.drawOpaqueGlassBackdrop(
                canvas,
                width.toFloat(),
                height.toFloat(),
                palette,
                bgPaint,
                dp
            )
            GlassDrawables.drawKryashenTopTrim(
                canvas,
                width.toFloat(),
                palette,
                dp,
                trimPaint
            )
        }
    }

    private class KryashenGlassCard(
        context: Context,
        private val palette: GlassPalette,
        private val featured: Boolean
    ) : LinearLayout(context) {
        private val dp = resources.displayMetrics.density
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val shadowRect = RectF()
        private val sheenRect = RectF()

        init {
            setWillNotDraw(false)
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            if (w > 0f && h > 0f) {
                val radius = 16f * dp
                val padBottom = 1.5f * dp
                rect.set(0.5f * dp, 0.5f * dp, w - 0.5f * dp, h - padBottom)

                // Soft Canvas shadow
                fillPaint.reset()
                fillPaint.isAntiAlias = true
                fillPaint.style = Paint.Style.FILL
                fillPaint.color = palette.keyShadow
                shadowRect.set(rect.left + 0.5f * dp, rect.top + 1.5f * dp, rect.right - 0.5f * dp, rect.bottom + 1.5f * dp)
                canvas.drawRoundRect(shadowRect, radius, radius, fillPaint)

                // Frosted glass body gradient
                val topCol = if (featured) Color.parseColor("#32FFF0F3") else Color.parseColor("#24FFF2F4")
                val botCol = if (featured) Color.parseColor("#1E6A142A") else Color.parseColor("#14420E1D")
                fillPaint.shader = LinearGradient(
                    rect.left, rect.top, rect.left, rect.bottom,
                    topCol, botCol, Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(rect, radius, radius, fillPaint)
                fillPaint.shader = null

                // Subtle upper specular sheen
                val sheenH = (rect.height() * 0.30f).coerceAtMost(44f * dp)
                sheenRect.set(rect.left + 1f * dp, rect.top + 1f * dp, rect.right - 1f * dp, rect.top + sheenH)
                fillPaint.shader = LinearGradient(
                    sheenRect.left, sheenRect.top, sheenRect.left, sheenRect.bottom,
                    Color.parseColor("#18FFF8EE"), 0x00FFFFFF, Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(sheenRect, (radius - 1f * dp).coerceAtLeast(2f), (radius - 1f * dp).coerceAtLeast(2f), fillPaint)
                fillPaint.shader = null

                // Silver-to-gold rim stroke
                strokePaint.reset()
                strokePaint.isAntiAlias = true
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = 1.05f * dp
                val rimTop = if (featured) Color.parseColor("#9CF5D08A") else Color.parseColor("#58F3E8EC")
                val rimBot = if (featured) Color.parseColor("#44E09F5A") else Color.parseColor("#2CE09F5A")
                strokePaint.shader = LinearGradient(
                    rect.left, rect.top, rect.left, rect.bottom,
                    rimTop, rimBot, Shader.TileMode.CLAMP
                )
                val inset = strokePaint.strokeWidth * 0.5f
                canvas.drawRoundRect(
                    RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset),
                    radius, radius, strokePaint
                )
                strokePaint.shader = null

                // Top gold catchlight line
                strokePaint.strokeWidth = 0.9f * dp
                val margin = radius * 0.75f
                val catchlight = ColorUtils.setAlphaComponent(palette.ornamentPrimary, if (featured) 195 else 115)
                strokePaint.shader = LinearGradient(
                    rect.left + margin, rect.top, rect.right - margin, rect.top,
                    intArrayOf(0x00FFFFFF, catchlight, 0x00FFFFFF),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawLine(
                    rect.left + margin,
                    rect.top + 1.0f * dp,
                    rect.right - margin,
                    rect.top + 1.0f * dp,
                    strokePaint
                )
                strokePaint.shader = null
            }
            super.onDraw(canvas)
        }
    }
}
