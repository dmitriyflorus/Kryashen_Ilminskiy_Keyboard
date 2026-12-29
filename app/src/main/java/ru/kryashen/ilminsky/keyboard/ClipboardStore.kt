package ru.kryashen.ilminsky.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ClipboardEntry(
    val id: Long,
    val text: String,
    val pinned: Boolean,
    val timestamp: Long
)

class ClipboardStore(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val entries = mutableListOf<ClipboardEntry>()
    private var nextId = 1L

    init {
        load()
    }

    fun getAll(): List<ClipboardEntry> = entries.toList()

    fun add(text: String): List<ClipboardEntry> {
        if (text.isBlank()) return getAll()
        val now = System.currentTimeMillis()
        val existingIdx = entries.indexOfFirst { it.text == text }
        if (existingIdx >= 0) {
            val prev = entries.removeAt(existingIdx)
            entries.add(prev.copy(timestamp = now))
        } else {
            entries.add(ClipboardEntry(id = nextId++, text = text, pinned = false, timestamp = now))
        }
        sortAndTrim()
        save()
        return getAll()
    }

    fun togglePin(id: Long): List<ClipboardEntry> {
        val idx = entries.indexOfFirst { it.id == id }
        if (idx < 0) return getAll()
        val entry = entries[idx]
        entries[idx] = entry.copy(pinned = !entry.pinned, timestamp = System.currentTimeMillis())
        sortAndTrim()
        save()
        return getAll()
    }

    fun delete(id: Long): List<ClipboardEntry> {
        val removed = entries.removeAll { it.id == id }
        if (removed) save()
        return getAll()
    }

    fun clearUnpinned(): List<ClipboardEntry> {
        val removed = entries.removeAll { !it.pinned }
        if (removed) save()
        return getAll()
    }

    private fun sortAndTrim() {
        entries.sortWith(
            compareByDescending<ClipboardEntry> { it.pinned }
                .thenByDescending { it.timestamp }
        )
        var unpinnedSeen = 0
        val it = entries.iterator()
        while (it.hasNext()) {
            val entry = it.next()
            if (!entry.pinned) {
                unpinnedSeen++
                if (unpinnedSeen > MAX_UNPINNED_ITEMS) {
                    it.remove()
                }
            }
        }
    }

    private fun load() {
        entries.clear()
        val raw = prefs.getString(KEY_ITEMS_JSON, null) ?: return
        try {
            val arr = JSONArray(raw)
            var maxId = 0L
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optLong("id", 0L)
                val text = obj.optString("text", "")
                if (id <= 0L || text.isBlank()) continue
                val pinned = obj.optBoolean("pinned", false)
                val timestamp = obj.optLong("ts", 0L)
                entries.add(ClipboardEntry(id = id, text = text, pinned = pinned, timestamp = timestamp))
                if (id > maxId) maxId = id
            }
            nextId = maxId + 1L
            sortAndTrim()
        } catch (_: Exception) {
            entries.clear()
            nextId = 1L
        }
    }

    private fun save() {
        val arr = JSONArray()
        for (entry in entries) {
            val obj = JSONObject().apply {
                put("id", entry.id)
                put("text", entry.text)
                put("pinned", entry.pinned)
                put("ts", entry.timestamp)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_ITEMS_JSON, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "kryashen_clipboard_store"
        private const val KEY_ITEMS_JSON = "entries_json"
        private const val MAX_UNPINNED_ITEMS = 20
    }
}
