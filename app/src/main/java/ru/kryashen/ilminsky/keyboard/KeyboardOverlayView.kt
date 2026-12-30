package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View

/**
 * Pure Canvas overlay measured strictly to the keyboard container's exact bounds
 * by ImeRootLayout (NEVER expands the IME window height, zero black squares).
 */
class KeyboardOverlayView(context: Context) : View(context) {

    private var palette: GlassPalette = GlassThemes.resolve(context, GlassThemeId.OBSIDIAN)
    private val dp = resources.displayMetrics.density

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }

    private var previewLabel: String? = null
    private val previewAnchor = RectF()

    private var popupItems: List<String> = emptyList()
    private var popupSelectedIndex: Int = 0
    private val popupRect = RectF()
    private var popupCellWidth: Float = 0f

    init {
        isClickable = false
        isFocusable = false
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(widthMeasureSpec)
        } else {
            0
        }
        val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(heightMeasureSpec)
        } else {
            0
        }
        setMeasuredDimension(w, h)
    }

    fun updatePalette(newPalette: GlassPalette) {
        palette = newPalette
        invalidate()
    }

    fun showKeyPreview(label: String, keyRectInOverlay: RectF) {
        if (popupItems.isNotEmpty()) return
        previewLabel = label
        previewAnchor.set(keyRectInOverlay)
        invalidate()
    }

    fun hideKeyPreview() {
        if (previewLabel != null) {
            previewLabel = null
            invalidate()
        }
    }

    fun showLongPressPopup(items: List<String>, keyRectInOverlay: RectF): Int {
        if (items.isEmpty()) return -1
        previewLabel = null
        popupItems = items
        popupSelectedIndex = 0

        val cellW = (44f * dp).coerceAtLeast(keyRectInOverlay.width() * 1.15f)
        val cellH = 46f * dp
        val pad = 5f * dp
        val totalW = cellW * items.size + pad * 2f
        val totalH = cellH + pad * 2f
        popupCellWidth = cellW

        val margin = 8f * dp
        var left = keyRectInOverlay.centerX() - pad - cellW * 0.5f
        if (left + totalW > width - margin) {
            left = (width - margin - totalW).coerceAtLeast(margin)
        }
        if (left < margin) {
            left = margin
        }

        val gapAboveKey = 6f * dp
        var top = keyRectInOverlay.top - totalH - gapAboveKey
        if (top < 3f * dp) {
            top = 3f * dp
        }
        popupRect.set(left, top, left + totalW, top + totalH)
        invalidate()
        return popupSelectedIndex
    }

    fun updateLongPressSelection(touchXInOverlay: Float): Int {
        if (popupItems.isEmpty() || popupCellWidth <= 0f) return -1
        val pad = 5f * dp
        val rel = (touchXInOverlay - (popupRect.left + pad)) / popupCellWidth
        val rawIndex = kotlin.math.floor(rel).toInt().coerceIn(0, popupItems.lastIndex)
        if (rawIndex == popupSelectedIndex) return -1

        // Small hysteresis margin (14% of cell width) to prevent thumb roll-off accidental snap-back
        val boundary = if (rawIndex > popupSelectedIndex) {
            (popupSelectedIndex + 1) + 0.14f
        } else {
            popupSelectedIndex - 0.14f
        }
        val crossed = if (rawIndex > popupSelectedIndex) rel >= boundary else rel <= boundary
        if (crossed) {
            popupSelectedIndex = rawIndex
            invalidate()
            return rawIndex
        }
        return -1
    }

    fun getSelectedPopupItem(): String? {
        if (popupItems.isEmpty()) return null
        return popupItems.getOrNull(popupSelectedIndex)
    }

    fun isLongPressPopupActive(): Boolean = popupItems.isNotEmpty()

    fun dismissAll() {
        val changed = previewLabel != null || popupItems.isNotEmpty()
        previewLabel = null
        popupItems = emptyList()
        popupSelectedIndex = 0
        if (changed) invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (popupItems.isNotEmpty()) {
            drawPopupPicker(canvas)
        } else if (previewLabel != null) {
            drawKeyPreviewBubble(canvas, previewLabel!!)
        }
    }

    private fun drawSoftMultiLayerShadow(canvas: Canvas, rect: RectF, radius: Float) {
        fillPaint.reset()
        fillPaint.isAntiAlias = true
        fillPaint.style = Paint.Style.FILL
        val layers = if (palette.isDark) 4 else 3
        for (i in layers downTo 1) {
            val spread = i * 2.0f * dp
            val yOff = i * 1.4f * dp
            val alpha = if (palette.isDark) (32 / i) else (20 / i)
            fillPaint.color = Color.argb(alpha, 0, 0, 0)
            val r = RectF(
                rect.left - spread * 0.45f,
                rect.top + yOff,
                rect.right + spread * 0.45f,
                rect.bottom + yOff + spread * 0.35f
            )
            canvas.drawRoundRect(r, radius + spread * 0.28f, radius + spread * 0.28f, fillPaint)
        }
    }

    private fun drawGlassContainer(canvas: Canvas, rect: RectF, radius: Float) {
        drawSoftMultiLayerShadow(canvas, rect, radius)

        fillPaint.reset()
        fillPaint.isAntiAlias = true
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = palette.popupBase
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        fillPaint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            palette.popupFillTop, palette.popupFillBottom, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        fillPaint.shader = null

        strokePaint.reset()
        strokePaint.isAntiAlias = true
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = 1.2f * dp
        strokePaint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            palette.popupBorderTop, palette.popupBorderBottom, Shader.TileMode.CLAMP
        )
        val inset = strokePaint.strokeWidth * 0.5f
        canvas.drawRoundRect(
            RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset),
            radius, radius, strokePaint
        )
        strokePaint.shader = null
    }

    private fun drawKeyPreviewBubble(canvas: Canvas, label: String) {
        val bubbleW = (previewAnchor.width() * 1.42f).coerceIn(44f * dp, 60f * dp)
        val bubbleH = 52f * dp
        val cx = previewAnchor.centerX().coerceIn(bubbleW * 0.5f + 6f * dp, (width - bubbleW * 0.5f - 6f * dp).coerceAtLeast(bubbleW * 0.5f))
        val top = (previewAnchor.top - bubbleH - 5f * dp).coerceAtLeast(3f * dp)
        val rect = RectF(cx - bubbleW * 0.5f, top, cx + bubbleW * 0.5f, top + bubbleH)
        val radius = 14f * dp

        drawGlassContainer(canvas, rect, radius)

        textPaint.color = palette.popupText
        textPaint.textSize = 23f * dp
        textPaint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        val fm = textPaint.fontMetrics
        val ty = rect.centerY() - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(label, rect.centerX(), ty, textPaint)
    }

    private fun drawPopupPicker(canvas: Canvas) {
        val outerRadius = 15f * dp
        drawGlassContainer(canvas, popupRect, outerRadius)

        val pad = 5f * dp
        val cellH = popupRect.height() - pad * 2f
        val innerRadius = 10f * dp

        for (i in popupItems.indices) {
            val left = popupRect.left + pad + i * popupCellWidth
            val cellRect = RectF(
                left + 1.5f * dp,
                popupRect.top + pad,
                left + popupCellWidth - 1.5f * dp,
                popupRect.top + pad + cellH
            )
            val selected = i == popupSelectedIndex
            if (selected) {
                fillPaint.reset()
                fillPaint.isAntiAlias = true
                fillPaint.style = Paint.Style.FILL
                fillPaint.color = palette.popupSelectedFill
                canvas.drawRoundRect(cellRect, innerRadius, innerRadius, fillPaint)

                strokePaint.reset()
                strokePaint.isAntiAlias = true
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = 1f * dp
                strokePaint.color = palette.popupSelectedBorder
                canvas.drawRoundRect(cellRect, innerRadius, innerRadius, strokePaint)
            }

            textPaint.color = if (selected) palette.popupSelectedText else palette.popupText
            textPaint.textSize = 21f * dp
            textPaint.typeface = Typeface.create(if (selected) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
            val fm = textPaint.fontMetrics
            val ty = cellRect.centerY() - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(popupItems[i], cellRect.centerX(), ty, textPaint)
        }
    }
}
