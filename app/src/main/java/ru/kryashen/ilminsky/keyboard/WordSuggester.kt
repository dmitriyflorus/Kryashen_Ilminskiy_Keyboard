package ru.kryashen.ilminsky.keyboard

import android.content.Context
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale
import java.util.PriorityQueue
import java.util.concurrent.Executors
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.min

data class Suggestion(
    val text: String,
    val isAutoCorrect: Boolean = false,
    val isVerbatim: Boolean = false
)

class WordSuggester(context: Context) {
    private val appContext = context.applicationContext
    private val userSp = appContext.getSharedPreferences("kryashen_user_dict", Context.MODE_PRIVATE)
    private val executor = Executors.newSingleThreadExecutor()

    private class TrieNode {
        val children = HashMap<Char, TrieNode>(4)
        var freq: Int = 0
        var maxSub: Int = 0
        var word: String? = null
    }

    private class Trie {
        val root = TrieNode()

        fun insert(word: String, freq: Int) {
            if (word.isEmpty()) return
            var node = root
            if (freq > node.maxSub) node.maxSub = freq
            for (ch in word) {
                var nxt = node.children[ch]
                if (nxt == null) {
                    nxt = TrieNode()
                    node.children[ch] = nxt
                }
                node = nxt
                if (freq > node.maxSub) node.maxSub = freq
            }
            if (freq > node.freq) node.freq = freq
            node.word = word
        }

        fun prefixNode(prefix: String): TrieNode? {
            var node = root
            for (ch in prefix) {
                node = node.children[ch] ?: return null
            }
            return node
        }
    }

    private val ruTrie = Trie()
    private val enTrie = Trie()
    @Volatile
    private var loaded = false

    private val specialLetters = setOf(
        'ӓ', 'ӧ', 'ӱ', 'ҥ', 'ӹ', 'ѣ', 'і', 'ѳ', 'ѵ',
        'ә', 'ө', 'ү', 'һ', 'ң', 'җ'
    )

    private val variantPairs: Set<Int> = buildSet {
        val pairs = listOf(
            'а' to 'ӓ', 'а' to 'ә', 'ӓ' to 'ә',
            'о' to 'ӧ', 'о' to 'ө', 'ӧ' to 'ө',
            'у' to 'ӱ', 'у' to 'ү', 'ӱ' to 'ү',
            'н' to 'ҥ', 'н' to 'ң', 'ҥ' to 'ң',
            'ы' to 'ӹ',
            'е' to 'ѣ', 'е' to 'ё', 'ѣ' to 'ё',
            'и' to 'і',
            'ф' to 'ѳ',
            'в' to 'ѵ',
            'х' to 'һ',
            'ж' to 'җ',
            'ь' to 'ъ'
        )
        for ((a, b) in pairs) {
            add(pairKey(a, b))
            add(pairKey(b, a))
        }
    }

    private val ruBaseAliases: Map<Char, Char> = mapOf(
        'ӓ' to 'а', 'ә' to 'а',
        'ӧ' to 'о', 'ө' to 'о',
        'ӱ' to 'у', 'ү' to 'у',
        'ҥ' to 'н', 'ң' to 'н',
        'ӹ' to 'ы',
        'ѣ' to 'е', 'ё' to 'е',
        'і' to 'и',
        'ѳ' to 'ф',
        'ѵ' to 'в',
        'һ' to 'х',
        'җ' to 'ж',
        'ъ' to 'ь'
    )

    private val enBaseAliases: Map<Char, Char> = mapOf(
        'é' to 'e', 'è' to 'e', 'ê' to 'e', 'ë' to 'e',
        'ü' to 'u', 'ú' to 'u', 'ù' to 'u',
        'í' to 'i', 'ï' to 'i', 'î' to 'i',
        'ö' to 'o', 'ó' to 'o', 'ô' to 'o',
        'ä' to 'a', 'á' to 'a', 'à' to 'a',
        'ß' to 's', 'ç' to 'c', 'ñ' to 'n'
    )

    private val ruCoords: Map<Char, Pair<Float, Float>> = buildMap {
        "йцукенгшщзх".forEachIndexed { idx, ch -> put(ch, 0f to idx.toFloat()) }
        "фывапролджэ".forEachIndexed { idx, ch -> put(ch, 1f to idx.toFloat()) }
        "ячсмитьбю".forEachIndexed { idx, ch -> put(ch, 2f to (1.35f + idx.toFloat())) }
        for ((v, base) in ruBaseAliases) {
            get(base)?.let { put(v, it) }
        }
    }

    private val enCoords: Map<Char, Pair<Float, Float>> = buildMap {
        "qwertyuiop".forEachIndexed { idx, ch -> put(ch, 0f to idx.toFloat()) }
        "asdfghjkl".forEachIndexed { idx, ch -> put(ch, 1f to (0.4f + idx.toFloat())) }
        "zxcvbnm".forEachIndexed { idx, ch -> put(ch, 2f to (1.35f + idx.toFloat())) }
    }

    private fun pairKey(a: Char, b: Char): Int = (a.code shl 16) or b.code

    init {
        executor.execute {
            loadAssetDict("dict_ru.txt", ruTrie)
            loadAssetDict("dict_kryashen.txt", ruTrie)
            loadAssetDict("dict_en.txt", enTrie)
            loadUserWords()
            loaded = true
        }
    }

    private fun loadAssetDict(assetName: String, trie: Trie) {
        try {
            appContext.assets.open(assetName).use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).useLines { lines ->
                    lines.forEach { raw ->
                        val line = raw.trim()
                        if (line.isEmpty() || line.startsWith("#")) return@forEach
                        val sep = line.indexOf(';')
                        val word = if (sep > 0) line.substring(0, sep).trim() else line
                        val freq = if (sep > 0) line.substring(sep + 1).trim().toIntOrNull() ?: 100 else 100
                        if (word.isNotEmpty()) {
                            synchronized(trie) {
                                trie.insert(word.lowercase(Locale.ROOT), freq)
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun loadUserWords() {
        val raw = userSp.getString("words_json", null) ?: return
        try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val w = keys.next()
                val f = obj.optInt(w, 600)
                val target = if (w.any { it in 'a'..'z' }) enTrie else ruTrie
                synchronized(target) {
                    target.insert(w, f)
                }
            }
        } catch (_: Exception) {
        }
    }

    fun learnWord(rawWord: String) {
        val w = rawWord.trim().lowercase(Locale.ROOT)
        if (w.length < 2 || w.length > 36) return
        if (!w.all { it.isLetter() || it == '-' }) return
        executor.execute {
            val target = if (w.any { it in 'a'..'z' }) enTrie else ruTrie
            val obj = try {
                JSONObject(userSp.getString("words_json", "{}") ?: "{}")
            } catch (_: Exception) {
                JSONObject()
            }
            val nextFreq = (obj.optInt(w, 600) + 150).coerceAtMost(8000)
            obj.put(w, nextFreq)
            userSp.edit().putString("words_json", obj.toString()).apply()
            synchronized(target) {
                target.insert(w, nextFreq)
            }
        }
    }

    fun clearUserWords() {
        userSp.edit().remove("words_json").apply()
    }

    private fun subCost(a: Char, b: Char, isEn: Boolean): Double {
        if (a == b) return 0.0
        if (!isEn && variantPairs.contains(pairKey(a, b))) return 0.35
        val coords = if (isEn) enCoords else ruCoords
        val ca = coords[a]
        val cb = coords[b]
        if (ca != null && cb != null) {
            val d = hypot((ca.first - cb.first).toDouble(), (ca.second - cb.second).toDouble())
            if (d <= 1.45) return 0.6
        }
        return 1.0
    }

    private data class FuzzyCand(
        val word: String,
        val cost: Double,
        val freq: Int,
        val score: Double
    )

    fun suggest(
        rawQuery: String,
        language: String,
        allowAutoCorrect: Boolean,
        suppressedWord: String? = null,
        limit: Int = 3
    ): List<Suggestion> {
        if (!loaded) return emptyList()
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return emptyList()

        val q = trimmed.lowercase(Locale.ROOT)
        val n = q.length
        val isEn = language == "en"
        val trie = if (isEn) enTrie else ruTrie

        val isAllUpper = trimmed.length > 1 && trimmed.all { !it.isLetter() || it.isUpperCase() }
        val isTitle = !isAllUpper && trimmed.first().isUpperCase()

        fun matchCase(w: String): String = when {
            isAllUpper -> w.uppercase(Locale.ROOT)
            isTitle -> w.replaceFirstChar { it.uppercase(Locale.ROOT) }
            else -> w
        }

        val prefixCands = mutableListOf<Pair<String, Int>>()
        val fuzzyCands = mutableListOf<FuzzyCand>()
        var exact = false
        var maxAuto = 0.0

        synchronized(trie) {
            val pnode = trie.prefixNode(q)
            exact = pnode != null && pnode.freq > 0

            if (pnode != null) {
                val pq = PriorityQueue<TrieNode>(compareByDescending { it.maxSub })
                pq.add(pnode)
                var visited = 0
                while (pq.isNotEmpty() && prefixCands.size < limit + 4 && visited < 90) {
                    val cur = pq.poll() ?: break
                    visited++
                    val w = cur.word
                    if (cur.freq > 0 && w != null && w != q) {
                        prefixCands.add(w to cur.freq)
                    }
                    for (child in cur.children.values) {
                        pq.add(child)
                    }
                }
                prefixCands.sortByDescending { it.second }
            }

            if (n >= 2) {
                val maxCost = when {
                    n == 2 -> 0.45
                    n <= 4 -> 1.05
                    n <= 6 -> 1.65
                    else -> 2.0
                }
                maxAuto = when {
                    n <= 4 -> 0.75
                    n == 5 -> 1.05
                    else -> 1.25
                }

                var visited = 0
                val initRow = DoubleArray(n + 1) { it.toDouble() }

                fun dfs(node: TrieNode, parentCh: Char?, curRow: DoubleArray, prevRow: DoubleArray?) {
                    for ((nxtCh, nxtNode) in node.children) {
                        if (visited > 4500) return
                        visited++
                        val row = DoubleArray(n + 1)
                        row[0] = curRow[0] + 1.0
                        var minVal = row[0]
                        for (j in 1..n) {
                            val sc = subCost(q[j - 1], nxtCh, isEn)
                            var v = min(curRow[j] + 1.0, min(row[j - 1] + 1.0, curRow[j - 1] + sc))
                            if (prevRow != null && parentCh != null && j >= 2 &&
                                q[j - 1] == parentCh && q[j - 2] == nxtCh
                            ) {
                                v = min(v, prevRow[j - 2] + 0.65)
                            }
                            row[j] = v
                            if (v < minVal) minVal = v
                        }
                        val w = nxtNode.word
                        if (nxtNode.freq > 0 && row[n] <= maxCost && w != null && w != q) {
                            val score = row[n] * 10.0 - ln(1.0 + nxtNode.freq) * 0.45
                            fuzzyCands.add(FuzzyCand(w, row[n], nxtNode.freq, score))
                        }
                        if (minVal <= maxCost) {
                            dfs(nxtNode, nxtCh, row, curRow)
                        }
                    }
                }
                dfs(trie.root, null, initRow, null)
                fuzzyCands.sortBy { it.score }
            }
        }

        val out = mutableListOf<Suggestion>()
        val seen = HashSet<String>()
        val hasSpecial = q.any { it in specialLetters }
        val isSuppressed = suppressedWord != null && suppressedWord.equals(q, ignoreCase = true)

        if (exact) {
            out.add(Suggestion(matchCase(q), isAutoCorrect = false, isVerbatim = false))
            seen.add(q)
            for ((w, _) in prefixCands) {
                if (out.size >= limit) break
                if (seen.add(w)) out.add(Suggestion(matchCase(w)))
            }
        } else if (prefixCands.isNotEmpty()) {
            for ((w, _) in prefixCands) {
                if (out.size >= limit) break
                if (seen.add(w)) out.add(Suggestion(matchCase(w)))
            }
            for (fc in fuzzyCands) {
                if (out.size >= limit) break
                if (seen.add(fc.word)) out.add(Suggestion(matchCase(fc.word)))
            }
        } else {
            val topAuto = allowAutoCorrect &&
                !isSuppressed &&
                !hasSpecial &&
                n >= 3 &&
                fuzzyCands.isNotEmpty() &&
                fuzzyCands[0].cost <= maxAuto

            if (topAuto) {
                out.add(Suggestion(trimmed, isAutoCorrect = false, isVerbatim = true))
                seen.add(q)
                val best = fuzzyCands[0]
                out.add(Suggestion(matchCase(best.word), isAutoCorrect = true, isVerbatim = false))
                seen.add(best.word)
                for (i in 1 until fuzzyCands.size) {
                    if (out.size >= limit) break
                    val fc = fuzzyCands[i]
                    if (seen.add(fc.word)) out.add(Suggestion(matchCase(fc.word)))
                }
            } else {
                if (n >= 2 && fuzzyCands.isNotEmpty()) {
                    out.add(Suggestion(trimmed, isAutoCorrect = false, isVerbatim = true))
                    seen.add(q)
                }
                for (fc in fuzzyCands) {
                    if (out.size >= limit) break
                    if (seen.add(fc.word)) out.add(Suggestion(matchCase(fc.word)))
                }
            }
        }

        return out
    }

    /**
     * Returns normalized [0..1] next-key continuation weights for the current word prefix,
     * mapped to physical base keys on the keyboard (e.g. 'ӓ'/'ә' -> 'а', 'ӧ'/'ө' -> 'о').
     * Returns emptyMap() if the prefix is not in the Trie so unknown/rare words are never biased.
     */
    fun nextLetterWeights(rawPrefix: String, language: String): Map<Char, Float> {
        if (!loaded) return emptyMap()
        val q = rawPrefix.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return emptyMap()

        val isEn = language == "en"
        val trie = if (isEn) enTrie else ruTrie
        val aliases = if (isEn) enBaseAliases else ruBaseAliases

        val rawFreq = HashMap<Char, Int>()
        synchronized(trie) {
            val node = trie.prefixNode(q) ?: return emptyMap()
            if (node.children.isEmpty()) return emptyMap()
            for ((ch, child) in node.children) {
                val base = aliases[ch] ?: ch
                if (!base.isLetter()) continue
                val sub = child.maxSub
                if (sub <= 0) continue
                val prev = rawFreq[base] ?: 0
                if (sub > prev) rawFreq[base] = sub
            }
        }
        if (rawFreq.isEmpty()) return emptyMap()

        var maxLog = 0.0
        val logs = HashMap<Char, Double>(rawFreq.size)
        for ((ch, freq) in rawFreq) {
            val lg = ln(1.0 + freq.toDouble())
            logs[ch] = lg
            if (lg > maxLog) maxLog = lg
        }
        if (maxLog <= 0.0) return emptyMap()

        val lengthScale = if (q.length == 1) 0.65f else 1.0f
        val result = HashMap<Char, Float>(logs.size)
        for ((ch, lg) in logs) {
            val norm = (lg / maxLog).toFloat().coerceIn(0f, 1f)
            val weight = ((0.40f + 0.60f * norm) * lengthScale).coerceIn(0.20f, 1.0f)
            result[ch] = weight
        }
        return result
    }
}
