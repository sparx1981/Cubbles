package com.polymorphicstudio.cubbles.engine

import kotlin.random.Random

enum class Mode { SOLO, PRACTICE }

data class FoundWord(val word: String, val points: Int)

sealed interface Outcome {
    /** Accepted. [multiplier] is the streak multiplier; [bonus] means the glowing cube doubled it. */
    data class Scored(val word: String, val points: Int, val multiplier: Int, val bonus: Boolean, val streakUp: Boolean) : Outcome
    data class TooShort(val word: String) : Outcome
    data class AlreadyFound(val word: String) : Outcome
    data class NotAWord(val word: String) : Outcome
}

/** Everything needed to carry on with a round after the app was closed. */
data class RoundSnapshot(
    val mode: Mode,
    val spelling: Spelling,
    val lengthSeconds: Int,
    val board: Board,
    val bonusCell: Int,
    val rerollUsed: Boolean,
    val remainingMs: Long,
    val found: List<FoundWord>,
    val earlier: List<String>,
)

/** The rules of one round. Knows nothing about screens, clocks or sound: callers feed it time. */
class Round private constructor(
    val mode: Mode,
    val spelling: Spelling,
    val lengthSeconds: Int,
    board: Board,
    solution: Solution,
    private val words: WordList,
    private val random: Random,
) {
    var board = board
        private set
    var solution = solution
        private set
    var bonusCell = random.nextInt(CELLS)
        private set
    var rerollUsed = false
        private set
    var streak = 0
        private set
    var streakLeftMs = 0L
        private set
    var remainingMs = lengthSeconds * 1000L
        private set

    private val _found = ArrayList<FoundWord>()
    val found: List<FoundWord> get() = _found

    /** Everyday words that were on the board before a cube was re-rolled. */
    private val earlier = LinkedHashSet<String>()

    val timed get() = mode == Mode.SOLO
    val score get() = _found.sumOf { it.points }
    val finished get() = timed && remainingMs <= 0

    /** Everyday words not found, longest first. */
    fun missed(): List<String> {
        val have = _found.mapTo(HashSet()) { it.word }
        return (solution.everyday + earlier).filter { it !in have }.sortedWith(compareBy({ -it.length }, { it }))
    }

    fun everydayLeft(): Int {
        val have = _found.mapTo(HashSet()) { it.word }
        return solution.everyday.count { it !in have }
    }

    fun advance(ms: Long) {
        if (timed) remainingMs = (remainingMs - ms).coerceAtLeast(0)
        if (streakLeftMs > 0) {
            streakLeftMs = (streakLeftMs - ms).coerceAtLeast(0)
            if (streakLeftMs == 0L) streak = 0
        }
    }

    fun submit(path: List<Int>): Outcome {
        require(path.zipWithNext().all { (a, b) -> areNeighbours(a, b) } && path.toSet().size == path.size)
        val word = board.word(path)
        if (word.length < MIN_WORD) return Outcome.TooShort(word)
        if (_found.any { it.word == word }) return Outcome.AlreadyFound(word)
        if (!words.contains(word, spelling)) return Outcome.NotAWord(word)

        val before = streakMultiplier(streak)
        if (timed) {
            streak++
            streakLeftMs = STREAK_WINDOW_MS
        }
        val multiplier = streakMultiplier(streak)
        val bonus = bonusCell in path
        val points = basePoints(word.length) * multiplier * (if (bonus) 2 else 1)
        if (bonus) bonusCell = (0 until CELLS).filter { it !in path }.random(random)
        _found += FoundWord(word, points)
        return Outcome.Scored(word, points, multiplier, bonus, multiplier > before)
    }

    /** Rolls one cube again. Once per timed round; as often as you like in practice. */
    fun reroll(cell: Int): Boolean {
        if (rerollUsed && timed) return false
        rerollUsed = true
        earlier += solution.everyday
        board = board.reroll(cell, random)
        solution = solve(board, words, spelling)
        return true
    }

    /** A word still to be found, for practice mode. Shorter words come first. */
    fun hint(): List<Int>? {
        val have = _found.mapTo(HashSet()) { it.word }
        val left = solution.everyday.filter { it !in have }
        val shortest = left.minOfOrNull { it.length } ?: return null
        return solution.paths[left.filter { it.length <= shortest + 1 }.random(random)]
    }

    fun snapshot() = RoundSnapshot(
        mode, spelling, lengthSeconds, board, bonusCell, rerollUsed, remainingMs, _found.toList(), earlier.toList(),
    )

    companion object {
        fun start(mode: Mode, spelling: Spelling, lengthSeconds: Int, words: WordList, random: Random = Random.Default): Round {
            val (board, solution) = rollPlayableBoard(words, spelling, random)
            return Round(mode, spelling, lengthSeconds, board, solution, words, random)
        }

        fun restore(s: RoundSnapshot, words: WordList, random: Random = Random.Default) =
            Round(s.mode, s.spelling, s.lengthSeconds, s.board, solve(s.board, words, s.spelling), words, random).apply {
                bonusCell = s.bonusCell
                rerollUsed = s.rerollUsed
                remainingMs = s.remainingMs
                _found += s.found
                earlier += s.earlier
            }
    }
}
