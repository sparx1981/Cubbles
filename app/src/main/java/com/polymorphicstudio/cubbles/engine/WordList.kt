package com.polymorphicstudio.cubbles.engine

import java.io.InputStream

enum class Spelling { BOTH, UK, US }

/**
 * The dictionary, kept as one sorted block of ASCII so lookups are binary searches with no
 * per-word objects. Built by tools/build_wordlist.py, which documents the flag digits.
 */
class WordList(private val data: ByteArray) {
    private val starts: IntArray
    val size: Int

    init {
        var count = 0
        for (b in data) if (b == NEWLINE) count++
        starts = IntArray(count + 1)
        var word = 0
        for (i in data.indices) if (data[i] == NEWLINE) starts[++word] = i + 1
        size = count
    }

    private fun length(index: Int) = starts[index + 1] - starts[index] - 2 // flag digit and newline

    private fun flags(index: Int) = data[starts[index + 1] - 2] - '0'.code.toByte()

    fun word(index: Int) = String(data, starts[index], length(index), Charsets.US_ASCII).uppercase()

    fun isEveryday(index: Int) = flags(index) and EVERYDAY != 0

    fun allows(index: Int, spelling: Spelling): Boolean = when (spelling) {
        Spelling.BOTH -> true
        Spelling.US -> flags(index) and US != 0
        Spelling.UK -> flags(index) and UK != 0
    }

    fun contains(word: String, spelling: Spelling): Boolean {
        var low = 0
        var high = size
        for (depth in word.indices) {
            low = firstAtLeast(low, high, depth, word[depth].lowercaseChar())
            high = firstAtLeast(low, high, depth, word[depth].lowercaseChar() + 1)
            if (low >= high) return false
        }
        return length(low) == word.length && allows(low, spelling)
    }

    /**
     * Within words [low, high), which share their first [depth] letters, the first whose next
     * letter is at least [letter]. Words that end at [depth] sort before all others.
     */
    fun firstAtLeast(low: Int, high: Int, depth: Int, letter: Char): Int {
        var lo = low
        var hi = high
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            val at = if (length(mid) > depth) data[starts[mid] + depth].toInt() else -1
            if (at < letter.code) lo = mid + 1 else hi = mid
        }
        return lo
    }

    fun isWholeWord(index: Int, depth: Int) = length(index) == depth

    companion object {
        private const val NEWLINE = '\n'.code.toByte()
        private const val US = 1
        private const val UK = 2
        private const val EVERYDAY = 4

        fun read(input: InputStream) = WordList(input.use { it.readBytes() })
    }
}
