package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class ClipboardPanelView(
    context: Context,
    private val store: ClipboardStore,
    private val onPaste: (String) -> Unit,
    private val onClose: () -> Unit,
    private val onHaptic: () -> Unit
) : LinearLayout(context) {

    private val dp = resources.displayMetrics.density
    private var palette: GlassPalette = GlassThemes.resolve(context, GlassThemeId.OBSIDIAN)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val headerTitle = TextView(context)
    private val clearBtn = TextView(context)
    private val backBtn = TextView(context)
    private val listContainer = LinearLayout(context)

    init {
        orientation = VERTICAL
        setWillNotDraw(false)

        val header = LinearLayout(context).apply {
            orientation = HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding((10 * dp).toInt(), (8 * dp).toInt(), (10 * dp).toInt(), (6 * dp).toInt())
        }

        backBtn.apply {
            text = "←"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            gravity = Gravity.CENTER
            setPadding((12 * dp).toInt(), (5 * dp).toInt(), (12 * dp).toInt(), (5 * dp).toInt())
            setOnClickListener {
                onHaptic()
                onClose()
            }
        }
        header.addView(backBtn, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        headerTitle.apply {
            text = "Буфер обмена"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding((10 * dp).toInt(), 0, 0, 0)
        }
        header.addView(headerTitle, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

        clearBtn.apply {
            text = "Очистить"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            gravity = Gravity.CENTER
            setPadding((11 * dp).toInt(), (5 * dp).toInt(), (11 * dp).toInt(), (5 * dp).toInt())
            setOnClickListener {
                onHaptic()
                store.clearUnpinned()
                refresh()
            }
        }
        header.addView(clearBtn, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

        addView(header, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))

        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
        }
        listContainer.apply {
            orientation = VERTICAL
            setPadding((8 * dp).toInt(), (2 * dp).toInt(), (8 * dp).toInt(), (10 * dp).toInt())
        }
        scroll.addView(listContainer, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f))

        applyTheme(palette)
    }

    fun applyTheme(newPalette: GlassPalette) {
        palette = newPalette
        headerTitle.setTextColor(palette.textPrimary)
        backBtn.setTextColor(palette.textPrimary)
        backBtn.background = GlassDrawables.makeGlassCardDrawable(
            palette.chipFill, palette.panelCardBorder, 10f * dp, (1 * dp).toInt().coerceAtLeast(1)
        )
        clearBtn.setTextColor(palette.textSecondary)
        clearBtn.background = GlassDrawables.makeGlassCardDrawable(
            palette.chipFill, palette.panelCardBorder, 10f * dp, (1 * dp).toInt().coerceAtLeast(1)
        )
        refresh()
        invalidate()
    }

    fun refresh() {
        listContainer.removeAllViews()
        val items = store.getAll()
        if (items.isEmpty()) {
            val empty = TextView(context).apply {
                text = "Скопированный текст появится здесь.\nНажмите 📌 или удерживайте карточку, чтобы закрепить."
                setTextColor(palette.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                setPadding((16 * dp).toInt(), (36 * dp).toInt(), (16 * dp).toInt(), (16 * dp).toInt())
            }
            listContainer.addView(empty, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
            return
        }

        val strokePx = (1 * dp).toInt().coerceAtLeast(1)
        for (item in items) {
            val row = LinearLayout(context).apply {
                orientation = HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding((12 * dp).toInt(), (9 * dp).toInt(), (8 * dp).toInt(), (9 * dp).toInt())
                background = GlassDrawables.makeGlassCardDrawable(
                    if (item.pinned) palette.panelCardPinnedFill else palette.panelCardFill,
                    if (item.pinned) palette.accent else palette.panelCardBorder,
                    12f * dp,
                    strokePx
                )
                setOnClickListener {
                    onHaptic()
                    onPaste(item.text)
                }
                setOnLongClickListener {
                    onHaptic()
                    store.togglePin(item.id)
                    refresh()
                    true
                }
            }

            val textView = TextView(context).apply {
                text = item.text.replace('\n', ' ')
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setTextColor(palette.textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            }
            row.addView(textView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))

            val pinBtn = TextView(context).apply {
                text = if (item.pinned) "📌" else "📍"
                alpha = if (item.pinned) 1.0f else 0.55f
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER
                setPadding((8 * dp).toInt(), (4 * dp).toInt(), (8 * dp).toInt(), (4 * dp).toInt())
                setOnClickListener {
                    onHaptic()
                    store.togglePin(item.id)
                    refresh()
                }
            }
            row.addView(pinBtn, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

            val delBtn = TextView(context).apply {
                text = "✕"
                setTextColor(palette.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                setPadding((8 * dp).toInt(), (4 * dp).toInt(), (8 * dp).toInt(), (4 * dp).toInt())
                setOnClickListener {
                    onHaptic()
                    store.delete(item.id)
                    refresh()
                }
            }
            row.addView(delBtn, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))

            val lp = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = (6 * dp).toInt()
            }
            listContainer.addView(row, lp)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        GlassDrawables.drawOpaqueGlassBackdrop(canvas, width.toFloat(), height.toFloat(), palette, bgPaint, dp)
    }
}
