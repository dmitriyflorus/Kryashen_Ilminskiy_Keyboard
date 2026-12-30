package ru.kryashen.ilminsky.keyboard

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.ColorUtils
import kotlin.math.ceil

object GlassDrawables {

    fun drawOpaqueGlassBackdrop(
        canvas: Canvas,
        width: Float,
        height: Float,
        palette: GlassPalette,
        paint: Paint,
        dp: Float = 2.75f
    ) {
        if (width <= 0f || height <= 0f) return

        // 1. Strictly opaque deep base gradient (alpha = 255 -> zero black-square compositor bugs)
        paint.reset()
        paint.isAntiAlias = true
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 0f, 0f, height,
            intArrayOf(palette.backdropTop, palette.backdropMid, palette.backdropBottom),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)

        // 2. Three-point soft ambient mesh glow so frosted keys show real depth & tint variation
        val rLeft = maxOf(width, height) * 0.62f
        paint.shader = RadialGradient(
            width * 0.16f, height * 0.15f, rLeft,
            intArrayOf(palette.backdropGlowLeft, 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)

        val rRight = maxOf(width, height) * 0.60f
        paint.shader = RadialGradient(
            width * 0.86f, height * 0.78f, rRight,
            intArrayOf(palette.backdropGlowRight, 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)

        val rCenter = maxOf(width, height) * 0.50f
        paint.shader = RadialGradient(
            width * 0.52f, height * 0.92f, rCenter,
            intArrayOf(palette.backdropGlowCenter, 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
        paint.shader = null

        // 3. Optional etched textile glass weave behind translucent keys
        if (palette.ornamentStyle == GlassOrnamentStyle.KRYASHEN_WEAVE) {
            drawKryashenWeaveBackdrop(canvas, width, height, palette, dp, paint)
        }
    }

    /**
     * Тонкая геометрическая сетка по мотивам кряшенского браного ткачества (алача)
     * и серебряных монетных акцентов (тянкя), видимая сквозь полупрозрачное матовое стекло клавиш.
     */
    private fun drawKryashenWeaveBackdrop(
        canvas: Canvas,
        width: Float,
        height: Float,
        palette: GlassPalette,
        dp: Float,
        paint: Paint
    ) {
        val step = 36f * dp
        if (step <= 4f) return
        val half = step * 0.5f

        val goldThread = ColorUtils.setAlphaComponent(palette.ornamentPrimary, 17)
        val silverThread = ColorUtils.setAlphaComponent(palette.ornamentSecondary, 22)
        val goldCore = ColorUtils.setAlphaComponent(palette.ornamentPrimary, 30)
        val silverDot = ColorUtils.setAlphaComponent(palette.ornamentSecondary, 34)
        val coinRing = ColorUtils.setAlphaComponent(palette.ornamentSecondary, 18)

        paint.reset()
        paint.isAntiAlias = true
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.7f * dp
        paint.color = goldThread

        var start = -height
        while (start <= width + height) {
            canvas.drawLine(start, 0f, start + height, height, paint)
            canvas.drawLine(start, height, start + height, 0f, paint)
            start += step
        }

        val cols = ceil((width / step).toDouble()).toInt() + 1
        val rows = ceil((height / step).toDouble()).toInt() + 1
        val rOuter = 6.2f * dp
        val rInner = 2.8f * dp
        val rCoin = 2.1f * dp

        for (row in 0..rows) {
            val cy = row * step + half
            if (cy < -rOuter || cy > height + rOuter) continue
            for (col in 0..cols) {
                val cx = col * step + half
                if (cx < -rOuter || cx > width + rOuter) continue

                if ((col + row) % 2 == 0) {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 0.8f * dp
                    paint.color = silverThread
                    drawDiamondOutline(canvas, cx, cy, rOuter, paint)

                    paint.strokeWidth = 0.75f * dp
                    paint.color = goldCore
                    drawDiamondOutline(canvas, cx, cy, rInner, paint)

                    paint.style = Paint.Style.FILL
                    paint.color = silverDot
                    canvas.drawCircle(cx, cy, 1.05f * dp, paint)
                } else {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 0.65f * dp
                    paint.color = coinRing
                    canvas.drawCircle(cx, cy, rCoin, paint)
                }
            }
        }
    }

    private fun drawDiamondOutline(canvas: Canvas, cx: Float, cy: Float, r: Float, paint: Paint) {
        canvas.drawLine(cx, cy - r, cx + r, cy, paint)
        canvas.drawLine(cx + r, cy, cx, cy + r, paint)
        canvas.drawLine(cx, cy + r, cx - r, cy, paint)
        canvas.drawLine(cx - r, cy, cx, cy - r, paint)
    }

    /**
     * Позументная верхняя кромка в стиле налобной повязки сюрякя для верхней панели клавиатуры.
     */
    fun drawKryashenTopTrim(
        canvas: Canvas,
        width: Float,
        palette: GlassPalette,
        dp: Float,
        paint: Paint
    ) {
        if (width <= 0f) return
        val gold = ColorUtils.setAlphaComponent(palette.ornamentPrimary, 175)
        val silver = ColorUtils.setAlphaComponent(palette.ornamentSecondary, 215)
        val goldSoft = ColorUtils.setAlphaComponent(palette.ornamentPrimary, 40)

        paint.reset()
        paint.isAntiAlias = true
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.2f * dp
        paint.shader = LinearGradient(
            0f, 0f, width, 0f,
            intArrayOf(goldSoft, gold, silver, gold, goldSoft),
            floatArrayOf(0f, 0.22f, 0.50f, 0.78f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawLine(0f, 0.7f * dp, width, 0.7f * dp, paint)
        paint.shader = null

        val spacing = 18f * dp
        val margin = 20f * dp
        val r = 2.0f * dp
        val y = 3.6f * dp
        val halfW = width * 0.5f
        paint.strokeWidth = 0.75f * dp
        var x = margin
        while (x <= width - margin) {
            val edgeFactor = (1f - kotlin.math.abs(x - halfW) / halfW).coerceIn(0.15f, 1f)
            val alpha = (54 * edgeFactor).toInt().coerceIn(8, 54)
            paint.color = ColorUtils.setAlphaComponent(palette.ornamentPrimary, alpha)
            drawDiamondOutline(canvas, x, y, r, paint)
            x += spacing
        }
    }

    /**
     * Деликатные ювелирные ромбы сюрякя и нижний позументный блик на клавише пробела.
     */
    fun drawKryashenSpaceAccent(
        canvas: Canvas,
        rect: RectF,
        palette: GlassPalette,
        dp: Float,
        paint: Paint
    ) {
        if (palette.ornamentStyle != GlassOrnamentStyle.KRYASHEN_WEAVE) return
        if (rect.width() < 90f * dp) return

        val cy = rect.centerY()
        val insetX = 16f * dp
        val r = 2.5f * dp

        paint.reset()
        paint.isAntiAlias = true
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.9f * dp
        paint.color = ColorUtils.setAlphaComponent(palette.ornamentPrimary, 120)
        drawDiamondOutline(canvas, rect.left + insetX, cy, r, paint)
        drawDiamondOutline(canvas, rect.right - insetX, cy, r, paint)

        paint.style = Paint.Style.FILL
        paint.color = ColorUtils.setAlphaComponent(palette.ornamentSecondary, 125)
        canvas.drawCircle(rect.left + insetX + 6.5f * dp, cy, 1.0f * dp, paint)
        canvas.drawCircle(rect.right - insetX - 6.5f * dp, cy, 1.0f * dp, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 0.8f * dp
        val lineMargin = rect.width() * 0.24f
        paint.shader = LinearGradient(
            rect.left + lineMargin, rect.bottom, rect.right - lineMargin, rect.bottom,
            intArrayOf(0x00FFFFFF, ColorUtils.setAlphaComponent(palette.ornamentPrimary, 88), 0x00FFFFFF),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawLine(
            rect.left + lineMargin,
            rect.bottom - 1.4f * dp,
            rect.right - lineMargin,
            rect.bottom - 1.4f * dp,
            paint
        )
        paint.shader = null
    }

    fun drawGlassKey(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        palette: GlassPalette,
        isFunction: Boolean,
        isAction: Boolean,
        isPressed: Boolean,
        isActiveToggle: Boolean,
        dp: Float,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        // 1. Soft bottom drop shadow drawn directly on Canvas (zero View elevation black boxes)
        fillPaint.reset()
        fillPaint.isAntiAlias = true
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = palette.keyShadow
        val shadowRect = RectF(
            rect.left + 0.4f * dp,
            rect.top + 1.4f * dp,
            rect.right - 0.4f * dp,
            rect.bottom + 1.9f * dp
        )
        canvas.drawRoundRect(shadowRect, radius, radius, fillPaint)

        // 2. Frosted translucent body gradient
        val topCol: Int
        val botCol: Int
        val borderTop: Int
        val borderBot: Int

        when {
            isAction -> {
                topCol = if (isPressed) palette.keyPressedTop else palette.actionFillTop
                botCol = if (isPressed) palette.keyPressedBottom else palette.actionFillBottom
                borderTop = palette.actionBorder
                borderBot = palette.keyBorderBottom
            }
            isPressed || isActiveToggle -> {
                topCol = palette.keyPressedTop
                botCol = palette.keyPressedBottom
                borderTop = palette.keyPressedBorder
                borderBot = palette.keyBorderBottom
            }
            isFunction -> {
                topCol = palette.fnKeyFillTop
                botCol = palette.fnKeyFillBottom
                borderTop = palette.fnKeyBorderTop
                borderBot = palette.fnKeyBorderBottom
            }
            else -> {
                topCol = palette.keyFillTop
                botCol = palette.keyFillBottom
                borderTop = palette.keyBorderTop
                borderBot = palette.keyBorderBottom
            }
        }

        fillPaint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            topCol, botCol, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, fillPaint)
        fillPaint.shader = null

        // 3. Upper-half liquid glass specular sheen
        if (!isPressed) {
            val sheenHeight = rect.height() * 0.46f
            val sheenRect = RectF(
                rect.left + 1.0f * dp,
                rect.top + 0.8f * dp,
                rect.right - 1.0f * dp,
                rect.top + sheenHeight
            )
            fillPaint.shader = LinearGradient(
                sheenRect.left, sheenRect.top, sheenRect.left, sheenRect.bottom,
                palette.keySpecularTop, 0x00FFFFFF, Shader.TileMode.CLAMP
            )
            val innerR = (radius - 1.2f * dp).coerceAtLeast(2f)
            canvas.drawRoundRect(sheenRect, innerR, innerR, fillPaint)
            fillPaint.shader = null
        }

        // 4. Crisp 1dp glass refraction rim stroke (bright top, subtle bottom)
        strokePaint.reset()
        strokePaint.isAntiAlias = true
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = 1.05f * dp
        strokePaint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.bottom,
            borderTop, borderBot, Shader.TileMode.CLAMP
        )
        val inset = strokePaint.strokeWidth * 0.5f
        val strokeRect = RectF(
            rect.left + inset,
            rect.top + inset,
            rect.right - inset,
            rect.bottom - inset
        )
        canvas.drawRoundRect(strokeRect, radius, radius, strokePaint)
        strokePaint.shader = null

        // 4b. Refined inner gilded halo on crimson Enter key in Kryashen theme
        if (isAction && !isPressed && palette.ornamentStyle == GlassOrnamentStyle.KRYASHEN_WEAVE) {
            strokePaint.reset()
            strokePaint.isAntiAlias = true
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = 0.75f * dp
            strokePaint.color = ColorUtils.setAlphaComponent(palette.ornamentPrimary, 72)
            val innerInset = 2.6f * dp
            canvas.drawRoundRect(
                RectF(
                    rect.left + innerInset,
                    rect.top + innerInset,
                    rect.right - innerInset,
                    rect.bottom - innerInset
                ),
                (radius - 2.0f * dp).coerceAtLeast(2f),
                (radius - 2.0f * dp).coerceAtLeast(2f),
                strokePaint
            )
        }

        // 5. Delicate top-edge specular catchlight line on letter/action keys
        if (!isFunction && !isPressed && rect.width() > 22f * dp) {
            strokePaint.reset()
            strokePaint.isAntiAlias = true
            strokePaint.style = Paint.Style.STROKE
            strokePaint.strokeWidth = 0.85f * dp
            val margin = radius * 0.65f
            strokePaint.shader = LinearGradient(
                rect.left + margin, rect.top, rect.right - margin, rect.top,
                intArrayOf(0x00FFFFFF, palette.keyTopCatchlight, 0x00FFFFFF),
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
    }

    fun makeGlassCardDrawable(
        fillColor: Int,
        strokeColor: Int,
        radiusPx: Float,
        strokePx: Int
    ): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = radiusPx
        setColor(fillColor)
        setStroke(strokePx, strokeColor)
    }
}
