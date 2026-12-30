package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class EmojiPanelView(
    context: Context,
    private val onEmoji: (String) -> Unit,
    private val onBackspace: () -> Unit,
    private val onClose: () -> Unit,
    private val onHaptic: () -> Unit
) : LinearLayout(context) {

    private val dp = resources.displayMetrics.density
    private var palette: GlassPalette = GlassThemes.resolve(context, GlassThemeId.OBSIDIAN)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val categories: List<Pair<String, List<String>>> = listOf(
        "😀" to listOf(
            "😀", "😃", "😄", "😁", "😅", "😂", "🤣", "😊", "🙂", "😉",
            "😌", "😍", "🥰", "😘", "😎", "🤔", "🤨", "😐", "😑", "😶",
            "🙄", "😏", "😮", "😯", "😲", "😳", "🥺", "😢", "😭", "😤",
            "😠", "😡", "🤯", "😴", "🥳", "🤝"
        ),
        "👋" to listOf(
            "👍", "👎", "👏", "🙌", "🙏", "🤝", "👋", "👌", "✌️", "🤞",
            "🤟", "🤙", "💪", "✍️", "👀", "🧠", "🫀", "🫶", "☝️", "👆",
            "👇", "👈", "👉", "👊", "✊", "🫡", "🤦", "🤷"
        ),
        "❤" to listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💔",
            "❣️", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "✨", "⭐",
            "🌟", "💫", "🔥", "⚡", "💥", "🎉", "🎊", "🏆"
        ),
        "🌿" to listOf(
            "🌿", "🍀", "🌱", "🌲", "🌳", "🌸", "🌹", "🌻", "☀️", "🌙",
            "❄️", "🌧️", "⛈️", "🌈", "🌊", "⛰️", "☕", "🍵", "🍞", "🍯",
            "🍎", "🍒", "📚", "📖", "✒️", "📝", "🏛️", "⛪"
        ),
        "★" to listOf(
            "✅", "❌", "⚠️", "❗", "❓", "💡", "📌", "📍", "📎", "🔒",
            "🔓", "🔑", "⚙️", "📱", "💻", "⌨️", "🕒", "📅", "➡️", "⬅️",
            "⬆️", "⬇️", "🔄", "➕", "➖", "✔️", "•", "—"
        )
    )

    private var selectedCategory = 0
    private val tabsBar = LinearLayout(context)
    private val gridContainer = LinearLayout(context)
    private val backBtn = TextView(context)
    private val delBtn = TextView(context)

    init {
        orientation = VERTICAL
        setWillNotDraw(false)

        val topRow = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((8 * dp).toInt(), (6 * dp).toInt(), (8 * dp).toInt(), (4 * dp).toInt())
        }

        backBtn.apply {
            text = "←"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            gravity = Gravity.CENTER
            setPadding((11 * dp).toInt(), (5 * dp).toInt(), (11 * dp).toInt(), (5 * dp).toInt())
            setOnClickListener {
                onHaptic()
                onClose()
            }
        }
        topRow.addView(backBtn, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        tabsBar.apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER
        }
        topRow.addView(tabsBar, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        delBtn.apply {
            text = "⌫"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            gravity = Gravity.CENTER
            setPadding((11 * dp).toInt(), (5 * dp).toInt(), (11 * dp).toInt(), (5 * dp).toInt())
            setOnClickListener {
                onHaptic()
                onBackspace()
            }
        }
        topRow.addView(delBtn, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        addView(topRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
        }
        gridContainer.apply {
            orientation = VERTICAL
            setPadding((6 * dp).toInt(), (4 * dp).toInt(), (6 * dp).toInt(), (10 * dp).toInt())
        }
        scroll.addView(gridContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))

        applyTheme(palette)
    }

    fun applyTheme(newPalette: GlassPalette) {
        palette = newPalette
        val strokePx = (1 * dp).toInt().coerceAtLeast(1)
        backBtn.setTextColor(palette.textPrimary)
        backBtn.background = GlassDrawables.makeGlassCardDrawable(palette.chipFill, palette.panelCardBorder, 10f * dp, strokePx)
        delBtn.setTextColor(palette.textPrimary)
        delBtn.background = GlassDrawables.makeGlassCardDrawable(palette.chipFill, palette.panelCardBorder, 10f * dp, strokePx)
        rebuildTabs()
        rebuildGrid()
        invalidate()
    }

    private fun rebuildTabs() {
        tabsBar.removeAllViews()
        val strokePx = (1 * dp).toInt().coerceAtLeast(1)
        for (i in categories.indices) {
            val active = i == selectedCategory
            val tab = TextView(context).apply {
                text = categories[i].first
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                gravity = Gravity.CENTER
                setPadding((10 * dp).toInt(), (5 * dp).toInt(), (10 * dp).toInt(), (5 * dp).toInt())
                if (active) {
                    background = GlassDrawables.makeGlassCardDrawable(palette.chipAutoFill, palette.chipAutoBorder, 10f * dp, strokePx)
                }
                setOnClickListener {
                    onHaptic()
                    selectedCategory = i
                    rebuildTabs()
                    rebuildGrid()
                }
            }
            val lp = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginStart = (3 * dp).toInt()
                marginEnd = (3 * dp).toInt()
            }
            tabsBar.addView(tab, lp)
        }
    }

    private fun rebuildGrid() {
        gridContainer.removeAllViews()
        val list = categories[selectedCategory].second
        val cols = 7
        var idx = 0
        while (idx < list.size) {
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER
            }
            for (c in 0 until cols) {
                val emoji = list.getOrNull(idx + c)
                val cell = TextView(context).apply {
                    text = emoji ?: ""
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 23f)
                    gravity = Gravity.CENTER
                    setPadding(0, (7 * dp).toInt(), 0, (7 * dp).toInt())
                    if (emoji != null) {
                        setOnClickListener {
                            onHaptic()
                            onEmoji(emoji)
                        }
                    }
                }
                row.addView(cell, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            }
            gridContainer.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            idx += cols
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        GlassDrawables.drawOpaqueGlassBackdrop(canvas, width.toFloat(), height.toFloat(), palette, bgPaint, dp)
    }
}
