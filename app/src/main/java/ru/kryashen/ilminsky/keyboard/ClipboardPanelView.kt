package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.media.ExifInterface
import android.text.TextUtils
import android.util.LruCache
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.util.Locale

class ClipboardPanelView(
    context: Context,
    private val store: ClipboardStore,
    private val onPasteItem: (ClipItem) -> Unit,
    private val onClose: () -> Unit,
    private val onHaptic: () -> Unit
) : LinearLayout(context) {

    private val dp = resources.displayMetrics.density
    private var palette: GlassPalette = GlassThemes.resolve(context, GlassThemeId.OBSIDIAN)
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private data class ThumbInfo(val bitmap: Bitmap, val width: Int, val height: Int)
    private val thumbCache = LruCache<String, ThumbInfo>(24)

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
                thumbCache.evictAll()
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
                text = "Скопированный текст и изображения появятся здесь.\nНажмите 📌 или удерживайте карточку, чтобы закрепить."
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
                setPadding((10 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt())
                background = GlassDrawables.makeGlassCardDrawable(
                    if (item.pinned) palette.panelCardPinnedFill else palette.panelCardFill,
                    if (item.pinned) palette.accent else palette.panelCardBorder,
                    12f * dp,
                    strokePx
                )
                setOnClickListener {
                    onHaptic()
                    onPasteItem(item)
                }
                setOnLongClickListener {
                    onHaptic()
                    store.togglePin(item.id)
                    refresh()
                    true
                }
            }

            if (item.kind == ClipKind.IMAGE) {
                addImageRowContent(row, item)
            } else {
                val textView = TextView(context).apply {
                    text = item.text.replace('\n', ' ')
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(palette.textPrimary)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                    setPadding((2 * dp).toInt(), 0, 0, 0)
                }
                row.addView(textView, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
            }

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
                    item.imageFileName?.let { thumbCache.remove(it) }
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

    private fun addImageRowContent(row: LinearLayout, item: ClipItem) {
        val file = store.getImageFile(item)
        val thumbInfo = if (file != null && file.exists()) loadThumbnail(file) else null

        val thumbW = (84 * dp).toInt()
        val thumbH = (54 * dp).toInt()
        val cornerPx = 8f * dp

        val imageView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(palette.chipFill)
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, cornerPx)
                }
            }
            clipToOutline = true
            if (thumbInfo != null) {
                setImageBitmap(thumbInfo.bitmap)
            }
        }
        row.addView(imageView, LayoutParams(thumbW, thumbH).apply {
            marginEnd = (10 * dp).toInt()
        })

        val metaCol = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(context).apply {
            text = "Изображение"
            setTextColor(palette.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            maxLines = 1
        }
        metaCol.addView(title)

        val fmt = (item.mimeType ?: "image/png")
            .substringAfter('/', "img")
            .uppercase(Locale.ROOT)
            .replace("JPEG", "JPG")
        val dimStr = if (thumbInfo != null && thumbInfo.width > 0 && thumbInfo.height > 0) {
            "$fmt • ${thumbInfo.width}×${thumbInfo.height}"
        } else {
            fmt
        }
        val subtitle = TextView(context).apply {
            text = dimStr
            setTextColor(palette.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            maxLines = 1
            setPadding(0, (2 * dp).toInt(), 0, 0)
        }
        metaCol.addView(subtitle)

        row.addView(metaCol, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    }

    private fun loadThumbnail(file: File): ThumbInfo? {
        val key = file.name
        thumbCache.get(key)?.let { return it }

        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val origW = bounds.outWidth
            val origH = bounds.outHeight
            if (origW <= 0 || origH <= 0) return null

            val targetPx = (168 * dp).toInt().coerceAtLeast(160)
            var sample = 1
            while (origW / (sample * 2) >= targetPx && origH / (sample * 2) >= targetPx) {
                sample *= 2
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val rawBmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
            val rotated = applyExifRotation(file.absolutePath, rawBmp)
            val info = ThumbInfo(rotated, origW, origH)
            thumbCache.put(key, info)
            info
        } catch (_: Exception) {
            null
        }
    }

    private fun applyExifRotation(path: String, bmp: Bitmap): Bitmap {
        val degrees = try {
            when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } catch (_: Exception) {
            0f
        }
        if (degrees == 0f) return bmp
        val m = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
        if (rotated !== bmp) bmp.recycle()
        return rotated
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        GlassDrawables.drawOpaqueGlassBackdrop(canvas, width.toFloat(), height.toFloat(), palette, bgPaint, dp)
    }
}
