package ru.kryashen.ilminsky.keyboard

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.PriorityQueue
import kotlin.math.hypot
import kotlin.math.ln

class WordSuggester(context: Context) {

    data class Suggestion(
        val text: String,
        val cost: Double,
        val isAutocorrect: Boolean
    )

    private class TrieNode {
        val children = HashMap<Char, TrieNode>()
        var freq: Int = 0
        var maxSubtreeFreq: Int = 0
        var word: String? = null
    }

    private class FuzzyCandidate(
        val word: String,
        val cost: Double,
        val freq: Int,
        val score: Double
    )

    private class DictionaryTrie(
        private val coords: Map<Char, Pair<Float, Float>>
    ) {
        private val root = TrieNode()

        fun insert(rawWord: String, frequency: Int) {
            val word = KeyboardLayouts.toLower(rawWord.trim())
            if (word.isEmpty() || word.any { it.isWhitespace() }) return
            val freq = frequency.coerceAtLeast(1)
            var node = root
            if (freq > node.maxSubtreeFreq) node.maxSubtreeFreq = freq
            for (ch in word) {
                var next = node.children[ch]
                if (next == null) {
                    next = TrieNode()
                    node.children[ch] = next
                }
                node = next
                if (freq > node.maxSubtreeFreq) node.maxSubtreeFreq = freq
            }
            if (freq > node.freq) node.freq = freq
            node.word = word
        }

        fun suggest(queryLower: String, limit: Int): List<Suggestion> {
            val n = queryLower.length
            if (n == 0 || limit <= 0) return emptyList()

            val prefixNode = findNode(queryLower)
            val isExactMatch = prefixNode != null && prefixNode.freq > 0

            // Phase 1: Bounded best-first Trie prefix completion
            val prefixResults = ArrayList<Pair<String, Int>>()
            if (prefixNode != null) {
                val queue = PriorityQueue<TrieNode>(compareByDescending { it.maxSubtreeFreq })
                queue.add(prefixNode)
                var visited = 0
                while (queue.isNotEmpty() && prefixResults.size < limit + 4 && visited < MAX_PREFIX_VISITS) {
                    val node = queue.poll() ?: break
                    visited++
                    val w = node.word
                    if (node.freq > 0 && w != null && w != queryLower) {
                        prefixResults.add(w to node.freq)
                    }
                    for (child in node.children.values) {
                        queue.add(child)
                    }
                }
                prefixResults.sortByDescending { it.second }
            }

            // Phase 2: Trie-pruned weighted Damerau-Levenshtein fuzzy search
            val fuzzyResults = ArrayList<FuzzyCandidate>()
            val hasSpecial = queryLower.any { it in SPECIAL_CHARS }
            var maxAutoCost = 0.0
            if (n >= 2) {
                val maxCost = when {
                    n == 2 -> 0.45
                    n <= 4 -> 1.05
                    n <= 6 -> 1.65
                    else -> 2.0
                }
                maxAutoCost = if (n <= 5) 1.05 else 1.25

                val initRow = DoubleArray(n + 1) { it.toDouble() }
                val visitedCounter = IntArray(1)
                fuzzyDfs(
                    node = root,
                    parentChar = null,
                    query = queryLower,
                    curRow = initRow,
                    prevRow = null,
                    maxCost = maxCost,
                    visited = visitedCounter,
                    out = fuzzyResults
                )
                fuzzyResults.sortBy { it.score }
            }

            val output = ArrayList<Suggestion>(limit)
            val seen = HashSet<String>()

            if (isExactMatch) {
                output.add(Suggestion(text = queryLower, cost = 0.0, isAutocorrect = false))
                seen.add(queryLower)
                for ((w, _) in prefixResults) {
                    if (output.size >= limit) break
                    if (seen.add(w)) {
                        output.add(Suggestion(text = w, cost = 0.0, isAutocorrect = false))
                    }
                }
                // Surface close Ilminsky / pre-1918 variants in remaining slots (without autocorrect)
                for (cand in fuzzyResults) {
                    if (output.size >= limit) break
                    if (cand.cost <= 0.75 && isPureVariantMatch(queryLower, cand.word) && seen.add(cand.word)) {
                        output.add(Suggestion(text = cand.word, cost = cand.cost, isAutocorrect = false))
                    }
                }
            } else if (prefixResults.isNotEmpty()) {
                for ((w, _) in prefixResults) {
                    if (output.size >= limit) break
                    if (seen.add(w)) {
                        output.add(Suggestion(text = w, cost = 0.0, isAutocorrect = false))
                    }
                }
                for (cand in fuzzyResults) {
                    if (output.size >= limit) break
                    if (seen.add(cand.word)) {
                        output.add(Suggestion(text = cand.word, cost = cand.cost, isAutocorrect = false))
                    }
                }
            } else {
                var idx = 0
                for (cand in fuzzyResults) {
                    if (output.size >= limit) break
                    if (seen.add(cand.word)) {
                        val auto = idx == 0 && n >= 3 && cand.cost <= maxAutoCost && !hasSpecial
                        output.add(Suggestion(text = cand.word, cost = cand.cost, isAutocorrect = auto))
                        idx++
                    }
                }
            }

            return output
        }

        private fun findNode(prefix: String): TrieNode? {
            var node = root
            for (ch in prefix) {
                node = node.children[ch] ?: return null
            }
            return node
        }

        private fun fuzzyDfs(
            node: TrieNode,
            parentChar: Char?,
            query: String,
            curRow: DoubleArray,
            prevRow: DoubleArray?,
            maxCost: Double,
            visited: IntArray,
            out: MutableList<FuzzyCandidate>
        ) {
            val n = query.length
            for ((nextChar, nextNode) in node.children) {
                if (visited[0] >= MAX_FUZZY_VISITS) return
                visited[0]++

                val row = DoubleArray(n + 1)
                row[0] = curRow[0] + 1.0
                var minInRow = row[0]

                for (j in 1..n) {
                    val sub = substitutionCost(query[j - 1], nextChar)
                    var best = minOf(
                        curRow[j] + 1.0,
                        row[j - 1] + 1.0,
                        curRow[j - 1] + sub
                    )
                    if (
                        prevRow != null &&
                        parentChar != null &&
                        j >= 2 &&
                        query[j - 1] == parentChar &&
                        query[j - 2] == nextChar
                    ) {
                        val swapCost = prevRow[j - 2] + TRANSPOSITION_COST
                        if (swapCost < best) best = swapCost
                    }
                    row[j] = best
                    if (best < minInRow) minInRow = best
                }

                val word = nextNode.word
                if (nextNode.freq > 0 && word != null && word != query && row[n] <= maxCost) {
                    val score = row[n] * 10.0 - ln(1.0 + nextNode.freq.toDouble()) * 0.45
                    out.add(FuzzyCandidate(word = word, cost = row[n], freq = nextNode.freq, score = score))
                }

                if (minInRow <= maxCost) {
                    fuzzyDfs(
                        node = nextNode,
                        parentChar = nextChar,
                        query = query,
                        curRow = row,
                        prevRow = curRow,
                        maxCost = maxCost,
                        visited = visited,
                        out = out
                    )
                }
            }
        }

        private fun substitutionCost(a: Char, b: Char): Double {
            if (a == b) return 0.0
            if (isVariantPair(a, b)) return VARIANT_SUB_COST
            val ca = coords[a]
            val cb = coords[b]
            if (ca != null && cb != null) {
                val dist = hypot((ca.first - cb.first).toDouble(), (ca.second - cb.second).toDouble())
                if (dist <= NEIGHBOR_DISTANCE_THRESHOLD) return NEIGHBOR_SUB_COST
            }
            return OTHER_SUB_COST
        }
    }

    private val appContext = context.applicationContext

    @Volatile
    private var kryashenTrie: DictionaryTrie? = null

    @Volatile
    private var englishTrie: DictionaryTrie? = null

    @Volatile
    private var loaded: Boolean = false

    fun loadAsync(onLoaded: () -> Unit) {
        if (loaded) {
            onLoaded()
            return
        }
        Thread {
            val krTrie = DictionaryTrie(buildKryashenCoords())
            loadAssetIntoTrie("dict_ru.txt", krTrie)
            loadAssetIntoTrie("dict_kryashen.txt", krTrie)

            val enTrie = DictionaryTrie(buildEnglishCoords())
            loadAssetIntoTrie("dict_en.txt", enTrie)

            kryashenTrie = krTrie
            englishTrie = enTrie
            loaded = true
            onLoaded()
        }.apply {
            isDaemon = true
            name = "KryashenDictLoader"
            start()
        }
    }

    fun suggest(rawWord: String, language: Language, limit: Int = 3): List<Suggestion> {
        if (!loaded || rawWord.isBlank()) return emptyList()
        val trie = if (language == Language.KRYASHEN) kryashenTrie else englishTrie
        trie ?: return emptyList()

        val lower = KeyboardLayouts.toLower(rawWord)
        val rawSuggestions = trie.suggest(lower, limit)
        if (rawSuggestions.isEmpty()) return emptyList()

        val casing = detectCasing(rawWord)
        return rawSuggestions.map { s ->
            s.copy(text = applyCasing(s.text, casing))
        }
    }

    private fun loadAssetIntoTrie(assetName: String, trie: DictionaryTrie) {
        try {
            appContext.assets.open(assetName).use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).useLines { lines ->
                    var defaultFreq = 100
                    for (line in lines) {
                        val trimmed = line.trim()
                        if (trimmed.isEmpty() || trimmed.startsWith("#")) continue
                        val parts = trimmed.split(SPLIT_REGEX, limit = 2)
                        val word = parts[0].trim()
                        if (word.isEmpty()) continue
                        val freq = if (parts.size > 1) {
                            parts[1].trim().toIntOrNull() ?: defaultFreq
                        } else {
                            defaultFreq
                        }
                        trie.insert(word, freq)
                        if (defaultFreq > 1) defaultFreq--
                    }
                }
            }
        } catch (_: Exception) {
            // Optional or missing asset dictionary
        }
    }

    private enum class CasingMode {
        LOWER,
        TITLE,
        UPPER
    }

    private fun detectCasing(word: String): CasingMode {
        val letters = word.filter { it.isLetter() }
        if (letters.isEmpty()) return CasingMode.LOWER
        if (letters.length >= 2 && letters.all { it.isUpperCase() }) return CasingMode.UPPER
        if (letters.first().isUpperCase()) return CasingMode.TITLE
        return CasingMode.LOWER
    }

    private fun applyCasing(word: String, mode: CasingMode): String {
        return when (mode) {
            CasingMode.LOWER -> word
            CasingMode.UPPER -> word.map { KeyboardLayouts.toUpper(it.toString()) }.joinToString("")
            CasingMode.TITLE -> {
                if (word.isEmpty()) word
                else KeyboardLayouts.toUpper(word.substring(0, 1)) + word.substring(1)
            }
        }
    }

    companion object {
        private const val NEIGHBOR_DISTANCE_THRESHOLD = 1.45
        private const val VARIANT_SUB_COST = 0.35
        private const val NEIGHBOR_SUB_COST = 0.6
        private const val OTHER_SUB_COST = 1.0
        private const val TRANSPOSITION_COST = 0.65
        private const val MAX_PREFIX_VISITS = 90
        private const val MAX_FUZZY_VISITS = 4500

        private val SPLIT_REGEX = Regex("[;,\\t\\s]+")
        private val SPECIAL_CHARS = setOf('ӓ', 'ӧ', 'ӱ', 'ҥ', 'ӹ', 'ѣ', 'і', 'ѳ', 'ѵ')

        private val VARIANT_GROUPS = listOf(
            setOf('а', 'ӓ'),
            setOf('о', 'ӧ'),
            setOf('у', 'ӱ'),
            setOf('н', 'ҥ'),
            setOf('ы', 'ӹ'),
            setOf('е', 'ѣ', 'ё'),
            setOf('и', 'і'),
            setOf('ф', 'ѳ'),
            setOf('в', 'ѵ'),
            setOf('ь', 'ъ')
        )

        private fun isVariantPair(a: Char, b: Char): Boolean {
            return VARIANT_GROUPS.any { a in it && b in it }
        }

        private fun isPureVariantMatch(a: String, b: String): Boolean {
            if (a.length != b.length) return false
            for (i in a.indices) {
                if (a[i] != b[i] && !isVariantPair(a[i], b[i])) return false
            }
            return true
        }

        private fun buildKryashenCoords(): Map<Char, Pair<Float, Float>> {
            val map = HashMap<Char, Pair<Float, Float>>()
            "йцукенгшщзх".forEachIndexed { c, ch -> map[ch] = 0f to c.toFloat() }
            "фывапролджэ".forEachIndexed { c, ch -> map[ch] = 1f to c.toFloat() }
            "ячсмитьбю".forEachIndexed { c, ch -> map[ch] = 2f to (1.35f + c.toFloat()) }

            val basePairs = listOf(
                'ӓ' to 'а',
                'ӧ' to 'о',
                'ӱ' to 'у',
                'ҥ' to 'н',
                'ӹ' to 'ы',
                'ѣ' to 'е',
                'ё' to 'е',
                'і' to 'и',
                'ѳ' to 'ф',
                'ѵ' to 'в',
                'ъ' to 'ь'
            )
            for ((variant, base) in basePairs) {
                map[base]?.let { map[variant] = it }
            }
            return map
        }

        private fun buildEnglishCoords(): Map<Char, Pair<Float, Float>> {
            val map = HashMap<Char, Pair<Float, Float>>()
            "qwertyuiop".forEachIndexed { c, ch -> map[ch] = 0f to c.toFloat() }
            "asdfghjkl".forEachIndexed { c, ch -> map[ch] = 1f to (0.5f + c.toFloat()) }
            "zxcvbnm".forEachIndexed { c, ch -> map[ch] = 2f to (1.5f + c.toFloat()) }
            return map
        }
    }
}
