package com.polymorphicstudio.cubbles

import com.polymorphicstudio.cubbles.engine.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import kotlin.random.Random

class EngineTest {
    private val words = WordList.read(File("src/main/assets/words.txt").inputStream())

    /** Builds a board showing [letters], or fails if the cube set cannot show them. */
    private fun boardOf(letters: String): Board {
        val cubes = IntArray(CELLS) { -1 }
        fun place(cell: Int): Boolean = cell == CELLS || CUBE_SET.indices.any { c ->
            if (c in cubes || letters[cell] !in CUBE_SET[c].faces) return@any false
            cubes[cell] = c
            place(cell + 1).also { if (!it) cubes[cell] = -1 }
        }
        check(place(0)) { "$letters cannot be made" }
        return Board(cubes.toList(), cubes.mapIndexed { i, c -> CUBE_SET[c].faces.indexOf(letters[i]) })
    }

    private fun roundOf(letters: String, mode: Mode = Mode.SOLO, bonus: Int = 15, spelling: Spelling = Spelling.BOTH) = Round.restore(
        RoundSnapshot(mode, spelling, 120, boardOf(letters), bonus, false, 120_000, emptyList(), emptyList()), words, Random(1),
    )

    @Test fun cubeSetIsSixteenCubesWithoutRepeatedFaces() {
        assertEquals(16, CUBE_SET.size)
        assertTrue(CUBE_SET.all { it.faces.length == 6 && it.faces.toSet().size == 6 })
    }

    @Test fun wordListHonoursSpelling() {
        assertTrue(words.contains("COLOUR", Spelling.UK)); assertFalse(words.contains("COLOUR", Spelling.US))
        assertTrue(words.contains("COLOR", Spelling.US)); assertFalse(words.contains("COLOR", Spelling.UK))
        assertTrue(words.contains("COLOUR", Spelling.BOTH) && words.contains("COLOR", Spelling.BOTH))
        assertFalse(words.contains("COLO", Spelling.BOTH)); assertFalse(words.contains("ZZZZ", Spelling.BOTH))
    }

    @Test fun everyListedWordCanBeLookedUp() {
        for (i in 0 until words.size) assertTrue(words.word(i), words.contains(words.word(i), Spelling.BOTH))
    }

    @Test fun solverFindsOnlyRealTraceableWords() {
        val random = Random(7)
        repeat(50) {
            val board = Board.roll(random)
            for ((word, path) in solve(board, words, Spelling.BOTH).paths) {
                assertEquals(word, board.word(path))
                assertEquals(path.size, path.toSet().size)
                assertTrue(path.zipWithNext().all { (a, b) -> areNeighbours(a, b) })
                assertTrue(words.contains(word, Spelling.BOTH))
            }
        }
    }

    @Test fun solverMissesNothing() {
        // Compare with an independent check: can each dictionary word be traced on the board?
        val board = boardOf("STREOANPLIMEDGHU")
        val solution = solve(board, words, Spelling.BOTH)
        fun trace(word: String, cell: Int, used: Set<Int>): Boolean {
            val text = board.letter(cell).asText()
            if (cell in used || !word.startsWith(text)) return false
            return word == text || (0 until CELLS).any { areNeighbours(cell, it) && trace(word.drop(text.length), it, used + cell) }
        }
        val expected = (0 until words.size).map(words::word).filter { w -> (0 until CELLS).any { trace(w, it, emptySet()) } }.toSet()
        assertEquals(expected, solution.paths.keys)
    }

    @Test fun quFaceCountsAsTwoLetters() {
        val board = boardOf("QITEAOANPLIMEDGH")
        assertTrue("QUIT" in solve(board, words, Spelling.BOTH).paths)
        assertEquals("QUIT", board.word(listOf(0, 1, 2)))
    }

    @Test fun rolledBoardsArePlayable() {
        val random = Random(3)
        repeat(100) {
            val (_, solution) = rollPlayableBoard(words, Spelling.UK, random)
            assertTrue(solution.everyday.size >= 70)
        }
    }

    @Test fun pointsGrowWithLength() = assertEquals(listOf(0, 2, 4, 7, 11, 16, 22), (2..8).map(::basePoints))

    @Test fun bonusCubeDoublesAndThenMoves() {
        val round = roundOf("STREOANPLIMEDGHU", bonus = 0)
        val scored = round.submit(listOf(0, 1, 2, 3)) as? Outcome.Scored
        assertNull("STRE is not a word", scored)
        // S-O-A-T: 0, 4, 5, 1
        val soat = round.submit(listOf(1, 5, 6)) as Outcome.Scored // TAN
        assertEquals(2, soat.points); assertFalse(soat.bonus)
        val sot = round.submit(listOf(0, 4, 1)) as Outcome.Scored // SOT
        assertEquals(4, sot.points); assertTrue(sot.bonus)
        assertFalse(round.bonusCell in listOf(0, 4, 1))
    }

    @Test fun streakBuildsAndExpires() {
        val round = roundOf("STREOANPLIMEDGHU")
        val paths = round.solution.paths.filter { it.key.length == 3 && 15 !in it.value }.values.take(7)
        val scored = paths.mapNotNull { round.submit(it) as? Outcome.Scored }
        assertEquals(7, scored.size)
        assertEquals(listOf(1, 1, 2, 2, 2, 3, 3), scored.map { it.multiplier })
        assertEquals(listOf(2, 5), scored.indices.filter { scored[it].streakUp })
        round.advance(STREAK_WINDOW_MS)
        assertEquals(0, round.streak)
    }

    @Test fun rejectsShortRepeatedAndUnknown() {
        val round = roundOf("STREOANPLIMEDGHU")
        assertTrue(round.submit(listOf(1, 5)) is Outcome.TooShort)
        assertTrue(round.submit(listOf(1, 5, 6)) is Outcome.Scored)
        assertTrue(round.submit(listOf(1, 5, 6)) is Outcome.AlreadyFound)
        assertTrue(round.submit(listOf(12, 13, 14)) is Outcome.NotAWord)
        assertEquals(2, round.score)
    }

    @Test fun rerollChangesOneLetterOncePerTimedRound() {
        val round = roundOf("STREOANPLIMEDGHU")
        val before = round.board
        assertTrue(round.reroll(5))
        assertNotEquals(before.letter(5), round.board.letter(5))
        assertEquals((0 until CELLS).filter { it != 5 }.map(before::letter), (0 until CELLS).filter { it != 5 }.map(round.board::letter))
        assertFalse(round.reroll(5))
        val practice = roundOf("STREOANPLIMEDGHU", Mode.PRACTICE)
        assertTrue(practice.reroll(5) && practice.reroll(6))
    }

    @Test fun timerEndsSoloButNotPractice() {
        val solo = roundOf("STREOANPLIMEDGHU").apply { advance(119_999) }
        assertFalse(solo.finished); solo.advance(50); assertTrue(solo.finished); assertEquals(0, solo.remainingMs)
        assertFalse(roundOf("STREOANPLIMEDGHU", Mode.PRACTICE).apply { advance(9_999_999) }.finished)
    }

    @Test fun hintsAreUnfoundWords() {
        val round = roundOf("STREOANPLIMEDGHU", Mode.PRACTICE)
        repeat(20) { assertTrue(round.submit(round.hint()!!) is Outcome.Scored) }
    }

    @Test fun snapshotRoundTrip() {
        val round = roundOf("STREOANPLIMEDGHU").apply { submit(listOf(1, 5, 6)); reroll(9); advance(5000) }
        assertEquals(round.snapshot(), Round.restore(round.snapshot(), words).snapshot())
        assertEquals(round.missed(), Round.restore(round.snapshot(), words).missed())
    }

    @Test fun levels() {
        assertEquals(LevelProgress(1, 0, 120), LevelProgress.of(0))
        assertEquals(LevelProgress(1, 119, 120), LevelProgress.of(119))
        assertEquals(LevelProgress(2, 0, 180), LevelProgress.of(120))
        assertEquals(LevelProgress(3, 1, 240), LevelProgress.of(301))
    }
}
