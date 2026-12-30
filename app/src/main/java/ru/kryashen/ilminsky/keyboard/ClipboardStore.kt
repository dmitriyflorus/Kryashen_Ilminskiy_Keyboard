package ru.kryashen.ilminsky.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors

enum class ClipKind {
    TEXT,
    IMAGE
}

data class ClipItem(
    val id: String,
    val kind: ClipKind = ClipKind.TEXT,
    val text: String = "",
    val imageFileName: String? = null,
    val mimeType: String? = null,
    val contentHash: String? = null,
    val pinned: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

class ClipboardStore(context: Context) {
    private val appContext = context.applicationContext
    private val sp = appContext.getSharedPreferences("kryashen_clipboard_store", Context.MODE_PRIVATE)
    private val imagesDir = File(appContext.filesDir, "clipboard_images").apply { mkdirs() }
    private val keyData = "items_json"
    private val maxUnpinned = 20
    private val maxImageBytes = 16L * 1024L * 1024L

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val items = mutableListOf<ClipItem>()

    init {
        load()
    }

    @Synchronized
    fun getAll(): List<ClipItem> {
        return items.sortedWith(
            compareByDescending<ClipItem> { it.pinned }
                .thenByDescending { it.timestamp }
        )
    }

    fun getImageFile(item: ClipItem): File? {
        val name = item.imageFileName ?: return null
        return File(imagesDir, name)
    }

    @Synchronized
    fun add(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || text.length > 4000) return

        val existingIndex = items.indexOfFirst { it.kind == ClipKind.TEXT && it.text == text }
        if (existingIndex >= 0) {
            val old = items.removeAt(existingIndex)
            items.add(0, old.copy(timestamp = System.currentTimeMillis()))
        } else {
            items.add(
                0,
                ClipItem(
                    id = UUID.randomUUID().toString(),
                    kind = ClipKind.TEXT,
                    text = text,
                    pinned = false,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        trimUnpinned()
        save()
    }

    fun addImageAsync(uri: Uri, rawMimeType: String, onDone: (Boolean) -> Unit) {
        ioExecutor.execute {
            val result = saveImageFromUri(uri, rawMimeType)
            mainHandler.post { onDone(result) }
        }
    }

    private fun saveImageFromUri(uri: Uri, rawMimeType: String): Boolean {
        if (!imagesDir.exists()) imagesDir.mkdirs()

        val id = UUID.randomUUID().toString()
        val tempFile = File(imagesDir, "tmp_$id")
        val digest = MessageDigest.getInstance("SHA-256")
        var totalBytes = 0L

        try {
            val input = appContext.contentResolver.openInputStream(uri) ?: return false
            input.use { stream ->
                FileOutputStream(tempFile).use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = stream.read(buf)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > maxImageBytes) {
                            tempFile.delete()
                            return false
                        }
                        digest.update(buf, 0, read)
                        out.write(buf, 0, read)
                    }
                }
            }
        } catch (_: Exception) {
            tempFile.delete()
            return false
        }

        if (totalBytes <= 0L) {
            tempFile.delete()
            return false
        }

        val hash = digest.digest().joinToString("") { "%02x".format(it) }

        val lowered = rawMimeType.lowercase(Locale.ROOT)
        var finalMime = when (lowered) {
            "image/jpg" -> "image/jpeg"
            "image/png", "image/jpeg", "image/webp", "image/gif" -> lowered
            else -> "image/png"
        }

        val needsTranscode = lowered !in setOf("image/png", "image/jpeg", "image/jpg", "image/webp", "image/gif")
        val ext = when (finalMime) {
            "image/jpeg" -> "jpg"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "png"
        }
        val finalName = "img_${id}.$ext"
        val finalFile = File(imagesDir, finalName)

        if (needsTranscode) {
            val bmp = try {
                BitmapFactory.decodeFile(tempFile.absolutePath)
            } catch (_: Exception) {
                null
            }
            tempFile.delete()
            if (bmp == null) return false
            try {
                FileOutputStream(finalFile).use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                finalMime = "image/png"
            } catch (_: Exception) {
                finalFile.delete()
                return false
            } finally {
                bmp.recycle()
            }
        } else {
            if (!tempFile.renameTo(finalFile)) {
                try {
                    tempFile.copyTo(finalFile, overwrite = true)
                } catch (_: Exception) {
                    tempFile.delete()
                    finalFile.delete()
                    return false
                } finally {
                    tempFile.delete()
                }
            }
        }

        synchronized(this) {
            val existingIdx = items.indexOfFirst {
                it.kind == ClipKind.IMAGE && it.contentHash != null && it.contentHash == hash
            }
            if (existingIdx >= 0) {
                finalFile.delete()
                val old = items.removeAt(existingIdx)
                items.add(0, old.copy(timestamp = System.currentTimeMillis()))
            } else {
                items.add(
                    0,
                    ClipItem(
                        id = id,
                        kind = ClipKind.IMAGE,
                        text = "",
                        imageFileName = finalName,
                        mimeType = finalMime,
                        contentHash = hash,
                        pinned = false,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
            trimUnpinned()
            save()
        }
        return true
    }

    fun createConvertedCopy(sourceFile: File, targetMime: String): File? {
        if (!sourceFile.exists()) return null
        val bmp = try {
            BitmapFactory.decodeFile(sourceFile.absolutePath)
        } catch (_: Exception) {
            null
        } ?: return null

        val isJpeg = targetMime.equals("image/jpeg", ignoreCase = true)
        val outFile = File(imagesDir, if (isJpeg) "converted_commit.jpg" else "converted_commit.png")
        return try {
            FileOutputStream(outFile).use { out ->
                if (isJpeg) {
                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                } else {
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
            }
            outFile
        } catch (_: Exception) {
            outFile.delete()
            null
        } finally {
            bmp.recycle()
        }
    }

    @Synchronized
    fun togglePin(id: String) {
        val idx = items.indexOfFirst { it.id == id }
        if (idx >= 0) {
            val cur = items[idx]
            items[idx] = cur.copy(pinned = !cur.pinned, timestamp = System.currentTimeMillis())
            trimUnpinned()
            save()
        }
    }

    @Synchronized
    fun delete(id: String) {
        val toRemove = items.filter { it.id == id }
        if (toRemove.isNotEmpty()) {
            items.removeAll { it.id == id }
            toRemove.forEach { deleteImageFile(it) }
            save()
        }
    }

    @Synchronized
    fun clearUnpinned() {
        val toRemove = items.filter { !it.pinned }
        if (toRemove.isNotEmpty()) {
            items.removeAll { !it.pinned }
            toRemove.forEach { deleteImageFile(it) }
            save()
        }
    }

    private fun deleteImageFile(item: ClipItem) {
        val name = item.imageFileName ?: return
        try {
            File(imagesDir, name).delete()
        } catch (_: Exception) {
        }
    }

    private fun trimUnpinned() {
        val unpinned = items.filter { !it.pinned }.sortedByDescending { it.timestamp }
        if (unpinned.size > maxUnpinned) {
            val keepIds = unpinned.take(maxUnpinned).map { it.id }.toSet()
            val toRemove = items.filter { !it.pinned && it.id !in keepIds }
            items.removeAll { !it.pinned && it.id !in keepIds }
            toRemove.forEach { deleteImageFile(it) }
        }
    }

    private fun load() {
        items.clear()
        val raw = sp.getString(keyData, null)
        if (raw != null) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", UUID.randomUUID().toString())
                    val kindName = o.optString("kind", ClipKind.TEXT.name)
                    val kind = if (kindName == ClipKind.IMAGE.name) ClipKind.IMAGE else ClipKind.TEXT
                    val pinned = o.optBoolean("pinned", false)
                    val ts = o.optLong("timestamp", System.currentTimeMillis())

                    if (kind == ClipKind.IMAGE) {
                        val fileName = o.optString("imageFileName", "")
                        val mime = o.optString("mimeType", "image/png")
                        val hash = o.optString("contentHash", "").ifEmpty { null }
                        if (fileName.isNotEmpty() && File(imagesDir, fileName).exists()) {
                            items.add(
                                ClipItem(
                                    id = id,
                                    kind = ClipKind.IMAGE,
                                    text = "",
                                    imageFileName = fileName,
                                    mimeType = mime,
                                    contentHash = hash,
                                    pinned = pinned,
                                    timestamp = ts
                                )
                            )
                        }
                    } else {
                        val text = o.optString("text", "")
                        if (text.isNotEmpty()) {
                            items.add(
                                ClipItem(
                                    id = id,
                                    kind = ClipKind.TEXT,
                                    text = text,
                                    pinned = pinned,
                                    timestamp = ts
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
        cleanupOrphanFiles()
    }

    private fun cleanupOrphanFiles() {
        try {
            val activeNames = items.mapNotNull { it.imageFileName }.toSet()
            imagesDir.listFiles()?.forEach { file ->
                if (file.name !in activeNames) {
                    file.delete()
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun save() {
        val arr = JSONArray()
        for (item in items) {
            val o = JSONObject()
            o.put("id", item.id)
            o.put("kind", item.kind.name)
            o.put("text", item.text)
            if (item.imageFileName != null) o.put("imageFileName", item.imageFileName)
            if (item.mimeType != null) o.put("mimeType", item.mimeType)
            if (item.contentHash != null) o.put("contentHash", item.contentHash)
            o.put("pinned", item.pinned)
            o.put("timestamp", item.timestamp)
            arr.put(o)
        }
        sp.edit().putString(keyData, arr.toString()).apply()
    }
}
