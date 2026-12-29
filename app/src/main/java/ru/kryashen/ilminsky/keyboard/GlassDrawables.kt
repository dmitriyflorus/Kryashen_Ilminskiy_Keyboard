package ru.kryashen.ilminsky.keyboard

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable

object GlassDrawables {

    fun drawOpaqueGlassBackdrop(
        canvas: Canvas,
        width: Float,
        height: Float,
        palette: GlassPalette,
        paint: Paint
    ) {
        if (width <= 0f || height <= 0f) return

        // 1. Opaque deep base gradient (alpha 255 -> prevents any black-square compositor bugs)
        paint.reset()
        paint.isAntiAlias = true
        paint.style = Paint.Style.FILL
        paint.shader = LinearGradient(
            0f, 0f, 0f, height,
            intArrayOf(palette.backdropTop, palette.backdropMid, palette.backdropBottom),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)

        // 2. Soft ambient aurora/specular glass glow pools behind keys
        val rLeft = maxOf(width, height) * 0.65f
        paint.shader = RadialGradient(
            width * 0.18f, height * 0.18f, rLeft,
            intArrayOf(palette.backdropGlowLeft, 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)

        val rRight = maxOf(width, height) * 0.62f
        paint.shader = RadialGradient(
            width * 0.86f, height * 0.82f, rRight,
            intArrayOf(palette.backdropGlowRight, 0x00000000),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, paint)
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
        // 1. Soft bottom drop shadow (drawn on Canvas, zero hardware elevation black boxes)
        fillPaint.reset()
        fillPaint.isAntiAlias = true
        fillPaint.style = Paint.Style.FILL
        fillPaint.color = palette.keyShadow
        val shadowRect = RectF(
            rect.left + 0.4f * dp,
            rect.top + 1.5f * dp,
            rect.right - 0.4f * dp,
            rect.bottom + 1.8f * dp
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

        // 3. Subtle upper-half specular glass sheen
        if (!isPressed) {
            val sheenHeight = rect.height() * 0.44f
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
            canvas.drawRoundRect(sheenRect, (radius - 1f * dp).coerceAtLeast(2f), (radius - 1f * dp).coerceAtLeast(2f), fillPaint)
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
