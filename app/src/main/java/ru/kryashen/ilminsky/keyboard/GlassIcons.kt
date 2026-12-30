package ru.kryashen.ilminsky.keyboard

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.sin

enum class EnterKind {
    NEWLINE,
    DONE,
    SEARCH,
    SEND,
    GO,
    NEXT
}

enum class ToolbarIconKind {
    EMOJI,
    CLIPBOARD,
    THEME,
    SETTINGS,
    TOOLS_GRID
}

object GlassIcons {

    private fun setupStroke(paint: Paint, color: Int, strokePx: Float) {
        paint.reset()
        paint.isAntiAlias = true
        paint.color = color
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = strokePx
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeJoin = Paint.Join.ROUND
    }

    private fun setupFill(paint: Paint, color: Int) {
        paint.reset()
        paint.isAntiAlias = true
        paint.color = color
        paint.style = Paint.Style.FILL
    }

    fun drawShift(canvas: Canvas, cx: Float, cy: Float, dp: Float, color: Int, mode: ShiftMode, paint: Paint) {
        val s = 8.5f * dp
        val path = Path().apply {
            moveTo(cx, cy - s)
            lineTo(cx + s, cy + s * 0.05f)
            lineTo(cx + s * 0.42f, cy + s * 0.05f)
            lineTo(cx + s * 0.42f, cy + s * 0.78f)
            lineTo(cx - s * 0.42f, cy + s * 0.78f)
            lineTo(cx - s * 0.42f, cy + s * 0.05f)
            lineTo(cx - s, cy + s * 0.05f)
            close()
        }
        if (mode == ShiftMode.LOWER) {
            setupStroke(paint, color, 1.85f * dp)
            canvas.drawPath(path, paint)
        } else {
            setupFill(paint, color)
            canvas.drawPath(path, paint)
            if (mode == ShiftMode.CAPS_LOCK) {
                setupStroke(paint, color, 2.0f * dp)
                canvas.drawLine(cx - s * 0.58f, cy + s * 1.15f, cx + s * 0.58f, cy + s * 1.15f, paint)
            }
        }
    }

    fun drawBackspace(canvas: Canvas, cx: Float, cy: Float, dp: Float, color: Int, paint: Paint) {
        setupStroke(paint, color, 1.8f * dp)
        val w = 10.2f * dp
        val h = 7.0f * dp
        val path = Path().apply {
            moveTo(cx - w, cy)
            lineTo(cx - w * 0.42f, cy - h)
            lineTo(cx + w * 0.92f, cy - h)
            lineTo(cx + w * 0.92f, cy + h)
            lineTo(cx - w * 0.42f, cy + h)
            close()
        }
        canvas.drawPath(path, paint)

        val xOff = 2.0f * dp
        val r = 3.1f * dp
        canvas.drawLine(cx + xOff - r, cy - r, cx + xOff + r, cy + r, paint)
        canvas.drawLine(cx + xOff + r, cy - r, cx + xOff - r, cy + r, paint)
    }

    fun drawGlobe(canvas: Canvas, cx: Float, cy: Float, dp: Float, color: Int, paint: Paint) {
        setupStroke(paint, color, 1.6f * dp)
        val r = 8.4f * dp
        canvas.drawCircle(cx, cy, r, paint)
        canvas.drawOval(RectF(cx - r * 0.48f, cy - r, cx + r * 0.48f, cy + r), paint)
        canvas.drawLine(cx - r, cy, cx + r, cy, paint)
        canvas.drawLine(cx - r * 0.85f, cy - r * 0.46f, cx + r * 0.85f, cy - r * 0.46f, paint)
        canvas.drawLine(cx - r * 0.85f, cy + r * 0.46f, cx + r * 0.85f, cy + r * 0.46f, paint)
    }

    fun drawEnter(canvas: Canvas, cx: Float, cy: Float, dp: Float, color: Int, kind: EnterKind, paint: Paint) {
        setupStroke(paint, color, 2.0f * dp)
        when (kind) {
            EnterKind.DONE -> {
                val p = Path().apply {
                    moveTo(cx - 6.5f * dp, cy + 0.5f * dp)
                    lineTo(cx - 1.5f * dp, cy + 5.5f * dp)
                    lineTo(cx + 7.2f * dp, cy - 5.0f * dp)
                }
                canvas.drawPath(p, paint)
            }
            EnterKind.SEARCH -> {
                val r = 5.6f * dp
                canvas.drawCircle(cx - 1.8f * dp, cy - 1.8f * dp, r, paint)
                canvas.drawLine(cx + 2.4f * dp, cy + 2.4f * dp, cx + 7.2f * dp, cy + 7.2f * dp, paint)
            }
            EnterKind.SEND -> {
                val p = Path().apply {
                    moveTo(cx - 7.5f * dp, cy - 6.0f * dp)
                    lineTo(cx + 8.0f * dp, cy)
                    lineTo(cx - 7.5f * dp, cy + 6.0f * dp)
                    lineTo(cx - 4.6f * dp, cy)
                    close()
                }
                canvas.drawPath(p, paint)
            }
            EnterKind.GO -> {
                canvas.drawLine(cx - 7.5f * dp, cy, cx + 6.5f * dp, cy, paint)
                canvas.drawLine(cx + 1.5f * dp, cy - 5.2f * dp, cx + 7.0f * dp, cy, paint)
                canvas.drawLine(cx + 1.5f * dp, cy + 5.2f * dp, cx + 7.0f * dp, cy, paint)
            }
            EnterKind.NEXT -> {
                canvas.drawLine(cx - 7.5f * dp, cy, cx + 4.0f * dp, cy, paint)
                canvas.drawLine(cx - 0.5f * dp, cy - 4.8f * dp, cx + 4.5f * dp, cy, paint)
                canvas.drawLine(cx - 0.5f * dp, cy + 4.8f * dp, cx + 4.5f * dp, cy, paint)
                canvas.drawLine(cx + 7.2f * dp, cy - 5.2f * dp, cx + 7.2f * dp, cy + 5.2f * dp, paint)
            }
            EnterKind.NEWLINE -> {
                val p = Path().apply {
                    moveTo(cx + 6.5f * dp, cy - 5.2f * dp)
                    lineTo(cx + 6.5f * dp, cy + 1.8f * dp)
                    lineTo(cx - 6.5f * dp, cy + 1.8f * dp)
                }
                canvas.drawPath(p, paint)
                canvas.drawLine(cx - 2.0f * dp, cy - 2.6f * dp, cx - 6.8f * dp, cy + 1.8f * dp, paint)
                canvas.drawLine(cx - 2.0f * dp, cy + 6.2f * dp, cx - 6.8f * dp, cy + 1.8f * dp, paint)
            }
        }
    }

    fun drawToolbarIcon(canvas: Canvas, cx: Float, cy: Float, dp: Float, color: Int, kind: ToolbarIconKind, paint: Paint) {
        when (kind) {
            ToolbarIconKind.EMOJI -> {
                setupStroke(paint, color, 1.65f * dp)
                val r = 8.2f * dp
                canvas.drawCircle(cx, cy, r, paint)
                val arcRect = RectF(cx - 4.3f * dp, cy - 2.5f * dp, cx + 4.3f * dp, cy + 4.5f * dp)
                canvas.drawArc(arcRect, 15f, 150f, false, paint)
                setupFill(paint, color)
                canvas.drawCircle(cx - 2.9f * dp, cy - 2.2f * dp, 1.25f * dp, paint)
                canvas.drawCircle(cx + 2.9f * dp, cy - 2.2f * dp, 1.25f * dp, paint)
            }
            ToolbarIconKind.CLIPBOARD -> {
                setupStroke(paint, color, 1.65f * dp)
                val body = RectF(cx - 6.4f * dp, cy - 6.8f * dp, cx + 6.4f * dp, cy + 8.4f * dp)
                canvas.drawRoundRect(body, 2.2f * dp, 2.2f * dp, paint)
                val clip = RectF(cx - 3.2f * dp, cy - 8.8f * dp, cx + 3.2f * dp, cy - 5.2f * dp)
                canvas.drawRoundRect(clip, 1.4f * dp, 1.4f * dp, paint)
                canvas.drawLine(cx - 3.2f * dp, cy - 0.5f * dp, cx + 3.2f * dp, cy - 0.5f * dp, paint)
                canvas.drawLine(cx - 3.2f * dp, cy + 3.4f * dp, cx + 1.8f * dp, cy + 3.4f * dp, paint)
            }
            ToolbarIconKind.THEME -> {
                setupStroke(paint, color, 1.65f * dp)
                val r = 7.8f * dp
                canvas.drawCircle(cx, cy, r, paint)
                setupFill(paint, color)
                val rect = RectF(cx - r, cy - r, cx + r, cy + r)
                canvas.drawArc(rect, -90f, 180f, true, paint)
            }
            ToolbarIconKind.SETTINGS -> {
                setupStroke(paint, color, 1.65f * dp)
                canvas.drawCircle(cx, cy, 3.0f * dp, paint)
                canvas.drawCircle(cx, cy, 6.2f * dp, paint)
                for (i in 0 until 8) {
                    val ang = Math.toRadians(i * 45.0)
                    val x1 = cx + (6.4f * dp * cos(ang)).toFloat()
                    val y1 = cy + (6.4f * dp * sin(ang)).toFloat()
                    val x2 = cx + (8.6f * dp * cos(ang)).toFloat()
                    val y2 = cy + (8.6f * dp * sin(ang)).toFloat()
                    canvas.drawLine(x1, y1, x2, y2, paint)
                }
            }
            ToolbarIconKind.TOOLS_GRID -> {
                setupStroke(paint, color, 1.6f * dp)
                val s = 5.4f * dp
                val gap = 2.0f * dp
                val r = 1.6f * dp
                canvas.drawRoundRect(RectF(cx - gap - s, cy - gap - s, cx - gap, cy - gap), r, r, paint)
                canvas.drawRoundRect(RectF(cx + gap, cy - gap - s, cx + gap + s, cy - gap), r, r, paint)
                canvas.drawRoundRect(RectF(cx - gap - s, cy + gap, cx - gap, cy + gap + s), r, r, paint)
                canvas.drawRoundRect(RectF(cx + gap, cy + gap, cx + gap + s, cy + gap + s), r, r, paint)
            }
        }
    }
}
