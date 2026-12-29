package ru.kryashen.ilminsky.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ClipItem(
    val id: String,
    val text: String,
    val pinned: Boolean,
    val timestamp: Long
)

class ClipboardStore(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("kryashen_clipboard_store", Context.MODE_PRIVATE)
    private val keyData = "items_json"
    private val maxUnpinned = 20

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

    @Synchronized
    fun add(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || text.length > 4000) return

        val existingIndex = items.indexOfFirst { it.text == text }
        if (existingIndex >= 0) {
            val old = items.removeAt(existingIndex)
            items.add(0, old.copy(timestamp = System.currentTimeMillis()))
        } else {
            items.add(
                0,
                ClipItem(
                    id = UUID.randomUUID().toString(),
                    text = text,
                    pinned = false,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
        trimUnpinned()
        save()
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
        if (items.removeAll { it.id == id }) {
            save()
        }
    }

    @Synchronized
    fun clearUnpinned() {
        if (items.removeAll { !it.pinned }) {
            save()
        }
    }

    private fun trimUnpinned() {
        val unpinned = items.filter { !it.pinned }.sortedByDescending { it.timestamp }
        if (unpinned.size > maxUnpinned) {
            val keepIds = unpinned.take(maxUnpinned).map { it.id }.toSet()
            items.removeAll { !it.pinned && it.id !in keepIds }
        }
    }

    private fun load() {
        items.clear()
        val raw = sp.getString(keyData, null) ?: return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id", UUID.randomUUID().toString())
                val text = o.optString("text", "")
                if (text.isNotEmpty()) {
                    items.add(
                        ClipItem(
                            id = id,
                            text = text,
                            pinned = o.optBoolean("pinned", false),
                            timestamp = o.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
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
            o.put("text", item.text)
            o.put("pinned", item.pinned)
            o.put("timestamp", item.timestamp)
            arr.put(o)
        }
        sp.edit().putString(keyData, arr.toString()).apply()
    }
}
