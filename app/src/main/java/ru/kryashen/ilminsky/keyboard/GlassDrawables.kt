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
