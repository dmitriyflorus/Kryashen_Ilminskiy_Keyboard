package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import java.util.Locale
import kotlin.math.abs

enum class ShiftMode {
    LOWER,
    UPPER_ONCE,
    CAPS_LOCK
}

interface KeyboardListener {
    fun onTextInput(text: String)
    fun onBackspace()
    fun onDeleteWord()
    fun onSpace()
    fun onEnter()
    fun onSwitchLanguage()
    fun onLongPressLanguage()
    fun onCursorMove(deltaChars: Int)
    fun onShiftChanged(mode: ShiftMode)
    fun onHapticTick(strong: Boolean = false)
}

class GlassKeyboardView(context: Context) : View(context) {

    private val dp = resources.displayMetrics.density
    private val sp = resources.displayMetrics.scaledDensity
    private val handler = Handler(Looper.getMainLooper())

    var listener: KeyboardListener? = null
    var overlayView: KeyboardOverlayView? = null

    private var palette: GlassPalette = GlassThemes.resolve(context, GlassThemeId.OBSIDIAN)
    private var longPressOrder: LongPressOrder = LongPressOrder.LETTERS_FIRST
    private var longPressDelayMs: Long = 300L
    private var keyHeightScale: Float = 1.0f
    private var showNumberRow: Boolean = true
    private var language: String = "kryashen"
    private var symbolPage: Int = 0
    var shiftMode: ShiftMode = ShiftMode.LOWER
        private set
    private var enterKind: EnterKind = EnterKind.NEWLINE

    private data class KeyBox(
        val spec: KeySpec,
        val rect: RectF,
        val rowIndex: Int,
        val colIndex: Int
    )

    private var rows: List<List<KeySpec>> = emptyList()
    private val keyBoxes = mutableListOf<KeyBox>()

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val mainTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }
    private val fnTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val hintTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private var activePointerId: Int = MotionEvent.INVALID_POINTER_ID
    private var activeKey: KeyBox? = null
    private var downX: Float = 0f
    private var downY: Float = 0f
    private var lastShiftTapTime: Long = 0L

    private var spaceTrackpadActive: Boolean = false
    private var spaceLastStepX: Float = 0f

    private var backspaceSwipeConsumed: Boolean = false
    private var backspaceRepeating: Boolean = false
    private var backspaceRepeatCount: Int = 0

    private val longPressRunnable = Runnable {
        val key = activeKey ?: return@Runnable
        when (key.spec.action) {
            KeyAction.BACKSPACE -> {
                backspaceRepeating = true
                backspaceRepeatCount = 0
                handler.post(backspaceRepeatRunnable)
            }
            KeyAction.SWITCH_LANG -> {
                listener?.onHapticTick(true)
                listener?.onLongPressLanguage()
                activeKey = null
                activePointerId = MotionEvent.INVALID_POINTER_ID
                invalidate()
            }
            KeyAction.CHAR -> {
                val upper = isUppercaseActive()
                val items = key.spec.buildPopupItems(longPressOrder, upper)
                if (items.isNotEmpty()) {
                    listener?.onHapticTick(true)
                    overlayView?.showLongPressPopup(items, mapKeyRectToOverlay(key.rect))
                }
            }
            else -> {}
        }
    }

    private val backspaceRepeatRunnable = object : Runnable {
        override fun run() {
            if (!backspaceRepeating || activeKey?.spec?.action != KeyAction.BACKSPACE) return
            backspaceRepeatCount++
            if (backspaceRepeatCount > 14) {
                listener?.onDeleteWord()
            } else {
                listener?.onBackspace()
            }
            listener?.onHapticTick(false)
            val delay = if (backspaceRepeatCount > 8) 45L else 68L
            handler.postDelayed(this, delay)
        }
    }

    init {
        rebuildRows()
    }

    fun applyConfig(
        palette: GlassPalette,
        longPressOrder: LongPressOrder,
        longPressDelayMs: Long,
        keyHeightScale: Float,
        showNumberRow: Boolean,
        language: String
    ) {
        val layoutChanged = this.showNumberRow != showNumberRow ||
            this.language != language ||
            this.keyHeightScale != keyHeightScale
        this.palette = palette
        this.longPressOrder = longPressOrder
        this.longPressDelayMs = longPressDelayMs
        this.keyHeightScale = keyHeightScale
        this.showNumberRow = showNumberRow
        this.language = language
        overlayView?.updatePalette(palette)
        if (layoutChanged) {
            rebuildRows()
            requestLayout()
        } else {
            invalidate()
        }
    }

    fun setEnterKind(kind: EnterKind) {
        if (enterKind != kind) {
            enterKind = kind
            invalidate()
        }
    }

    fun setShift(mode: ShiftMode) {
        if (shiftMode != mode) {
            shiftMode = mode
            invalidate()
        }
    }

    fun isInLettersMode(): Boolean = symbolPage == 0

    fun setLettersMode() {
        if (symbolPage != 0) {
            symbolPage = 0
            rebuildRows()
            requestLayout()
        }
    }

    fun setSymbolsMode() {
        if (symbolPage != 1) {
            symbolPage = 1
            rebuildRows()
            requestLayout()
        }
    }

    private fun isUppercaseActive(): Boolean =
        symbolPage == 0 && (shiftMode == ShiftMode.UPPER_ONCE || shiftMode == ShiftMode.CAPS_LOCK)

    private fun rebuildRows() {
        rows = when (symbolPage) {
            1 -> KeyboardLayouts.symbolsPage1Rows()
            2 -> KeyboardLayouts.symbolsPage2Rows()
            else -> if (language == "en") {
                KeyboardLayouts.englishRows(showNumberRow)
            } else {
                KeyboardLayouts.kryashenRows(showNumberRow)
            }
        }
        computeKeyRects(width, height)
        invalidate()
    }

    fun computeDesiredHeightPx(): Int {
        val baseRowDp = when {
            symbolPage == 0 && showNumberRow -> 45f
            else -> 51f
        } * keyHeightScale
        val numRowDp = if (symbolPage == 0 && showNumberRow) 36f * keyHeightScale else 0f
        val letterRowsCount = if (symbolPage == 0 && showNumberRow) rows.size - 1 else rows.size
        val verticalPadDp = 12f
        val rowGapDp = 6f * (rows.size - 1).coerceAtLeast(0)
        return ((numRowDp + letterRowsCount * baseRowDp + rowGapDp + verticalPadDp) * dp).toInt()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = computeDesiredHeightPx()
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        computeKeyRects(w, h)
    }

    private fun computeKeyRects(w: Int, h: Int) {
        keyBoxes.clear()
        if (w <= 0 || h <= 0 || rows.isEmpty()) return

        val padH = 4.2f * dp
        val padTop = 5f * dp
        val padBottom = 7f * dp
        val gapX = 3.8f * dp
        val gapY = 6.0f * dp

        val hasSeparateNumberRow = symbolPage == 0 && showNumberRow
        val availH = h - padTop - padBottom - gapY * (rows.size - 1).coerceAtLeast(0)
        val rowWeights = rows.indices.map { idx ->
            if (hasSeparateNumberRow && idx == 0) 0.78f else 1.0f
        }
        val sumRowWeights = rowWeights.sum()

        var y = padTop
        for (rIdx in rows.indices) {
            val row = rows[rIdx]
            val rowH = availH * (rowWeights[rIdx] / sumRowWeights)
            val totalWeight = row.sumOf { it.weight.toDouble() }.toFloat()
            val availW = w - padH * 2f - gapX * (row.size - 1).coerceAtLeast(0)
            var x = padH
            for (cIdx in row.indices) {
                val spec = row[cIdx]
                val kw = availW * (spec.weight / totalWeight)
                keyBoxes.add(KeyBox(spec, RectF(x, y, x + kw, y + rowH), rIdx, cIdx))
                x += kw + gapX
            }
            y += rowH + gapY
        }
    }

    private fun findKeyAt(x: Float, y: Float): KeyBox? {
        for (box in keyBoxes) {
            if (box.rect.contains(x, y)) return box
        }
        var best: KeyBox? = null
        var bestDist = Float.MAX_VALUE
        for (box in keyBoxes) {
            val dx = when {
                x < box.rect.left -> box.rect.left - x
                x > box.rect.right -> x - box.rect.right
                else -> 0f
            }
            val dy = when {
                y < box.rect.top -> box.rect.top - y
                y > box.rect.bottom -> y - box.rect.bottom
                else -> 0f
            }
            val d = dx * dx + dy * dy
            if (d < bestDist) {
                bestDist = d
                best = box
            }
        }
        return if (bestDist <= (26f * dp) * (26f * dp)) best else null
    }

    private fun mapKeyRectToOverlay(keyRect: RectF): RectF {
        val ov = overlayView ?: return RectF(keyRect)
        val myLoc = IntArray(2)
        val ovLoc = IntArray(2)
        getLocationInWindow(myLoc)
        ov.getLocationInWindow(ovLoc)
        val dx = (myLoc[0] - ovLoc[0]).toFloat()
        val dy = (myLoc[1] - ovLoc[1]).toFloat()
        return RectF(keyRect.left + dx, keyRect.top + dy, keyRect.right + dx, keyRect.bottom + dy)
    }

    private fun mapXToOverlay(x: Float): Float {
        val ov = overlayView ?: return x
        val myLoc = IntArray(2)
        val ovLoc = IntArray(2)
        getLocationInWindow(myLoc)
        ov.getLocationInWindow(ovLoc)
        return x + (myLoc[0] - ovLoc[0])
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val id = event.getPointerId(0)
                handlePointerDown(id, event.x, event.y)
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                val prevKey = activeKey
                if (prevKey != null && overlayView?.isLongPressPopupActive() != true && !spaceTrackpadActive && !backspaceRepeating) {
                    cancelTimers()
                    overlayView?.hideKeyPreview()
                    commitKeyTap(prevKey)
                    activeKey = null
                }
                val idx = event.actionIndex
                val id = event.getPointerId(idx)
                handlePointerDown(id, event.getX(idx), event.getY(idx))
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val idx = event.findPointerIndex(activePointerId)
                if (idx >= 0) {
                    handlePointerMove(event.getX(idx), event.getY(idx))
                }
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val idx = event.actionIndex
                val id = event.getPointerId(idx)
                if (id == activePointerId) {
                    handlePointerUp()
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                handlePointerUp()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                cancelAllInteractions()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun handlePointerDown(pointerId: Int, x: Float, y: Float) {
        cancelTimers()
        activePointerId = pointerId
        downX = x
        downY = y
        spaceTrackpadActive = false
        spaceLastStepX = x
        backspaceSwipeConsumed = false
        backspaceRepeating = false
        backspaceRepeatCount = 0

        val hit = findKeyAt(x, y)
        activeKey = hit
        if (hit == null) {
            invalidate()
            return
        }

        listener?.onHapticTick(false)

        if (hit.spec.action == KeyAction.CHAR && !hit.spec.isFunction) {
            overlayView?.showKeyPreview(displayLabel(hit.spec), mapKeyRectToOverlay(hit.rect))
        }

        when (hit.spec.action) {
            KeyAction.CHAR -> {
                if (hit.spec.hasLongPressItems()) {
                    handler.postDelayed(longPressRunnable, longPressDelayMs)
                }
            }
            KeyAction.BACKSPACE -> handler.postDelayed(longPressRunnable, 340L)
            KeyAction.SWITCH_LANG -> handler.postDelayed(longPressRunnable, 420L)
            else -> {}
        }

        invalidate()
    }

    private fun handlePointerMove(x: Float, y: Float) {
        val key = activeKey ?: return
        val ov = overlayView

        if (ov != null && ov.isLongPressPopupActive()) {
            val newIdx = ov.updateLongPressSelection(mapXToOverlay(x))
            if (newIdx >= 0) {
                listener?.onHapticTick(false)
            }
            return
        }

        if (key.spec.action == KeyAction.SPACE) {
            val dxTotal = x - downX
            if (!spaceTrackpadActive && abs(dxTotal) > 18f * dp) {
                spaceTrackpadActive = true
                spaceLastStepX = x
            }
            if (spaceTrackpadActive) {
                val stepPx = 15f * dp
                val delta = x - spaceLastStepX
                if (abs(delta) >= stepPx) {
                    val steps = (delta / stepPx).toInt()
                    spaceLastStepX += steps * stepPx
                    listener?.onCursorMove(steps)
                    listener?.onHapticTick(false)
                }
            }
            return
        }

        if (key.spec.action == KeyAction.BACKSPACE && !backspaceRepeating && !backspaceSwipeConsumed) {
            if (downX - x > 46f * dp) {
                cancelTimers()
                backspaceSwipeConsumed = true
                listener?.onHapticTick(true)
                listener?.onDeleteWord()
            }
            return
        }

        if (key.spec.action == KeyAction.CHAR && !key.rect.contains(x, y)) {
            val over = findKeyAt(x, y)
            if (over != null && over != key && over.spec.action == KeyAction.CHAR) {
                cancelTimers()
                activeKey = over
                downX = x
                downY = y
                if (!over.spec.isFunction) {
                    overlayView?.showKeyPreview(displayLabel(over.spec), mapKeyRectToOverlay(over.rect))
                } else {
                    overlayView?.hideKeyPreview()
                }
                if (over.spec.hasLongPressItems()) {
                    handler.postDelayed(longPressRunnable, longPressDelayMs)
                }
                invalidate()
            }
        }
    }

    private fun handlePointerUp() {
        val key = activeKey
        val ov = overlayView
        cancelTimers()

        if (ov != null && ov.isLongPressPopupActive()) {
            val chosen = ov.getSelectedPopupItem()
            ov.dismissAll()
            if (chosen != null) {
                listener?.onTextInput(chosen)
                consumeOneShotShift()
            }
        } else if (key != null) {
            ov?.hideKeyPreview()
            val suppressTap = spaceTrackpadActive || backspaceSwipeConsumed || backspaceRepeating
            if (!suppressTap) {
                commitKeyTap(key)
            }
        }

        activeKey = null
        activePointerId = MotionEvent.INVALID_POINTER_ID
        spaceTrackpadActive = false
        backspaceSwipeConsumed = false
        backspaceRepeating = false
        invalidate()
    }

    private fun commitKeyTap(key: KeyBox) {
        when (key.spec.action) {
            KeyAction.CHAR -> {
                val out = if (isUppercaseActive()) {
                    key.spec.output.uppercase(Locale.ROOT)
                } else {
                    key.spec.output
                }
                listener?.onTextInput(out)
                consumeOneShotShift()
            }
            KeyAction.SHIFT -> {
                val now = System.currentTimeMillis()
                shiftMode = when (shiftMode) {
                    ShiftMode.LOWER -> {
                        lastShiftTapTime = now
                        ShiftMode.UPPER_ONCE
                    }
                    ShiftMode.UPPER_ONCE -> {
                        if (now - lastShiftTapTime < 380L) {
                            ShiftMode.CAPS_LOCK
                        } else {
                            ShiftMode.LOWER
                        }
                    }
                    ShiftMode.CAPS_LOCK -> ShiftMode.LOWER
                }
                listener?.onShiftChanged(shiftMode)
                invalidate()
            }
            KeyAction.BACKSPACE -> listener?.onBackspace()
            KeyAction.SPACE -> listener?.onSpace()
            KeyAction.ENTER -> listener?.onEnter()
            KeyAction.MODE_SYMBOLS -> {
                symbolPage = 1
                rebuildRows()
                requestLayout()
            }
            KeyAction.MODE_SYMBOLS_EXT -> {
                symbolPage = 2
                rebuildRows()
                requestLayout()
            }
            KeyAction.MODE_LETTERS -> {
                symbolPage = 0
                rebuildRows()
                requestLayout()
            }
            KeyAction.SWITCH_LANG -> {
                symbolPage = 0
                listener?.onSwitchLanguage()
            }
        }
    }

    private fun consumeOneShotShift() {
        if (shiftMode == ShiftMode.UPPER_ONCE) {
            shiftMode = ShiftMode.LOWER
            listener?.onShiftChanged(shiftMode)
            invalidate()
        }
    }

    private fun cancelTimers() {
        handler.removeCallbacks(longPressRunnable)
        handler.removeCallbacks(backspaceRepeatRunnable)
    }

    private fun cancelAllInteractions() {
        cancelTimers()
        overlayView?.dismissAll()
        activeKey = null
        activePointerId = MotionEvent.INVALID_POINTER_ID
        spaceTrackpadActive = false
        backspaceSwipeConsumed = false
        backspaceRepeating = false
        invalidate()
    }

    private fun displayLabel(spec: KeySpec): String {
        return when (spec.action) {
            KeyAction.SPACE -> when {
                spaceTrackpadActive -> "◀   Курсор   ▶"
                symbolPage != 0 -> "Пробел"
                language == "en" -> "English"
                else -> "Кряшенский"
            }
            KeyAction.CHAR -> {
                if (isUppercaseActive()) spec.label.uppercase(Locale.ROOT) else spec.label
            }
            else -> spec.label
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        GlassDrawables.drawOpaqueGlassBackdrop(canvas, width.toFloat(), height.toFloat(), palette, bgPaint, dp)

        val upper = isUppercaseActive()

        for (box in keyBoxes) {
            val spec = box.spec
            val isPressed = activeKey == box
            val isAction = spec.action == KeyAction.ENTER
            val isActiveShift = spec.action == KeyAction.SHIFT && shiftMode != ShiftMode.LOWER
            val keyRadius = when (spec.action) {
                KeyAction.SPACE, KeyAction.ENTER -> 13.5f * dp
                else -> 11.5f * dp
            }

            GlassDrawables.drawGlassKey(
                canvas = canvas,
                rect = box.rect,
                radius = keyRadius,
                palette = palette,
                isFunction = spec.isFunction,
                isAction = isAction,
                isPressed = isPressed,
                isActiveToggle = isActiveShift,
                dp = dp,
                fillPaint = fillPaint,
                strokePaint = strokePaint
            )

            if (spec.action == KeyAction.SPACE && !isPressed) {
                GlassDrawables.drawKryashenSpaceAccent(canvas, box.rect, palette, dp, strokePaint)
            }

            // Draw clean vector icons for special control keys (no colored emojis!)
            when (spec.action) {
                KeyAction.SHIFT -> {
                    GlassIcons.drawShift(canvas, box.rect.centerX(), box.rect.centerY(), dp, palette.textPrimary, shiftMode, iconPaint)
                    continue
                }
                KeyAction.BACKSPACE -> {
                    GlassIcons.drawBackspace(canvas, box.rect.centerX(), box.rect.centerY(), dp, palette.textPrimary, iconPaint)
                    continue
                }
                KeyAction.SWITCH_LANG -> {
                    GlassIcons.drawGlobe(canvas, box.rect.centerX(), box.rect.centerY(), dp, palette.textPrimary, iconPaint)
                    continue
                }
                KeyAction.ENTER -> {
                    GlassIcons.drawEnter(canvas, box.rect.centerX(), box.rect.centerY(), dp, palette.actionText, enterKind, iconPaint)
                    continue
                }
                else -> {}
            }

            // Hints on character keys (non-overlapping spacing even on 11-key rows)
            val hasHints = spec.action == KeyAction.CHAR && !spec.isFunction &&
                spec.hasLongPressItems()
            if (hasHints) {
                drawKeyHints(canvas, box.rect, spec, upper)
            }

            // Main glyph
            val label = displayLabel(spec)
            val paint = if (spec.isFunction) fnTextPaint else mainTextPaint
            paint.color = when {
                spec.action == KeyAction.SPACE -> palette.textSecondary
                else -> palette.textPrimary
            }
            paint.textSize = when {
                spec.action == KeyAction.SPACE -> 13f * sp
                spec.label.length >= 3 -> 13f * sp
                box.rowIndex == 0 && symbolPage == 0 && showNumberRow -> 16.5f * sp
                hasHints -> 19.8f * sp
                else -> 21.0f * sp
            }

            val fm = paint.fontMetrics
            val yOffset = if (hasHints) 3.2f * dp else 0f
            val ty = box.rect.centerY() - (fm.ascent + fm.descent) * 0.5f + yOffset
            canvas.drawText(label, box.rect.centerX(), ty, paint)
        }
    }

    private fun drawKeyHints(canvas: Canvas, rect: RectF, spec: KeySpec, upper: Boolean) {
        val letterHint = spec.primaryLetterHint(upper)
        val symbolHint = spec.primarySymbolHint()
        if (letterHint == null && symbolHint == null) return

        val padX = 2.8f * dp
        val padY = 9.8f * dp

        if (letterHint != null && symbolHint != null) {
            val letterFirst = longPressOrder == LongPressOrder.LETTERS_FIRST

            // Left-top: extra letter
            hintTextPaint.textAlign = Paint.Align.LEFT
            hintTextPaint.textSize = (if (letterFirst) 8.4f else 7.4f) * sp
            hintTextPaint.color = if (letterFirst) palette.textHintPriority else palette.textHintMuted
            canvas.drawText(letterHint, rect.left + padX, rect.top + padY, hintTextPaint)

            // Right-top: Gboard special symbol
            hintTextPaint.textAlign = Paint.Align.RIGHT
            hintTextPaint.textSize = (if (!letterFirst) 8.4f else 7.4f) * sp
            hintTextPaint.color = if (!letterFirst) palette.textHintPriority else palette.textHintMuted
            canvas.drawText(symbolHint, rect.right - padX, rect.top + padY, hintTextPaint)
        } else if (symbolHint != null) {
            hintTextPaint.textAlign = Paint.Align.RIGHT
            hintTextPaint.textSize = 8.4f * sp
            hintTextPaint.color = palette.textHintMuted
            canvas.drawText(symbolHint, rect.right - padX, rect.top + padY, hintTextPaint)
        } else if (letterHint != null) {
            hintTextPaint.textAlign = Paint.Align.RIGHT
            hintTextPaint.textSize = 8.4f * sp
            hintTextPaint.color = palette.textHintPriority
            canvas.drawText(letterHint, rect.right - padX, rect.top + padY, hintTextPaint)
        }
    }
}
