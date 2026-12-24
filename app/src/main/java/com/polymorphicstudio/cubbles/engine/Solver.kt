package com.polymorphicstudio.cubbles.engine

import kotlin.random.Random

/** Every word on a board, each with one way to trace it. */
class Solution(val paths: Map<String, List<Int>>, val everyday: Set<String>)

fun solve(board: Board, words: WordList, spelling: Spelling): Solution {
    val paths = HashMap<String, List<Int>>()
    val everyday = HashSet<String>()
    val letters = CharArray(CELLS) { board.letter(it).lowercaseChar() }
    val used = BooleanArray(CELLS)
    val path = ArrayList<Int>(CELLS)

    fun visit(cell: Int, low: Int, high: Int, depth: Int) {
        var lo = words.firstAtLeast(low, high, depth, letters[cell])
        var hi = words.firstAtLeast(lo, high, depth, letters[cell] + 1)
        var length = depth + 1
        if (letters[cell] == 'q') {
            lo = words.firstAtLeast(lo, hi, length, 'u')
            hi = words.firstAtLeast(lo, hi, length, 'v')
            length++
        }
        if (lo >= hi) return
        used[cell] = true
        path += cell
        if (words.isWholeWord(lo, length) && words.allows(lo, spelling)) {
            val word = words.word(lo)
            if (word !in paths) paths[word] = path.toList()
            if (words.isEveryday(lo)) everyday += word
        }
        for (next in NEIGHBOURS[cell]) if (!used[next]) visit(next, lo, hi, length)
        path.removeAt(path.lastIndex)
        used[cell] = false
    }

    for (cell in 0 until CELLS) visit(cell, 0, words.size, 0)
    return Solution(paths, everyday)
}

/** Rolls until the board is worth playing: plenty of everyday words and at least one long one. */
fun rollPlayableBoard(words: WordList, spelling: Spelling, random: Random): Pair<Board, Solution> {
    var best: Pair<Board, Solution>? = null
    repeat(60) {
        val board = Board.roll(random)
        val solution = solve(board, words, spelling)
        if (solution.everyday.size >= 70 && solution.everyday.any { it.length >= 6 }) return board to solution
        if (solution.everyday.size > (best?.second?.everyday?.size ?: -1)) best = board to solution
    }
    return best!!
}
