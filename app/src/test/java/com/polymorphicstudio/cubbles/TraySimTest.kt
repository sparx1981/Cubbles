package com.polymorphicstudio.cubbles

import com.polymorphicstudio.cubbles.cube3d.*
import com.polymorphicstudio.cubbles.engine.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class TraySimTest {
    /** The face pointing up and whether its letter is the right way round. */
    private fun shownFace(r: Rotation): Int {
        val m = FloatArray(9).also(r::toMatrix)
        fun apply(f: FloatArray, o: Int, row: Int) = m[row * 3] * f[o] + m[row * 3 + 1] * f[o + 1] + m[row * 3 + 2] * f[o + 2]
        return Rotation.FACES.indexOfFirst { f -> apply(f, 0, 2) > 0.999f && apply(f, 3, 0) > 0.999f && apply(f, 6, 1) > 0.999f }
    }

    private fun assertShows(sim: TraySim, board: Board) {
        for (cell in 0 until CELLS) {
            val b = sim.bodies[board.cubeAt[cell]]
            assertEquals("face in cell $cell", board.faceAt[cell], shownFace(b.rotation))
            assertEquals(sim.slotX(cell), b.x, 1e-3f); assertEquals(sim.slotY(cell), b.y, 1e-3f); assertEquals(HALF, b.z, 1e-3f)
        }
    }

    @Test fun rollStaysInTheTrayAndEndsOnTheBoard() {
        repeat(20) { seed ->
            val random = Random(seed)
            val sim = TraySim(random).apply { scatter() }
            var settled = 0
            var knocks = 0
            sim.onSettled = { settled++ }
            sim.onKnock = { knocks++ }
            sim.toss()
            repeat(70) {
                if (it % 10 == 0) sim.shake(random.nextFloat() * 60 - 30, random.nextFloat() * 60 - 30, random.nextFloat() * 60 - 30)
                sim.step(1 / 60f, emptyList())
                for (b in sim.bodies) assertTrue("$seed: ${b.x} ${b.y} ${b.z}", abs(b.x) < 2.6f && abs(b.y) < 2.6f && b.z in 0f..6f)
            }
            val board = Board.roll(random)
            sim.settle(board)
            repeat(70) { sim.step(1 / 60f, emptyList()) }
            assertEquals(1, settled)
            assertTrue(knocks > 3)
            assertEquals(TraySim.Phase.STILL, sim.phase)
            assertShows(sim, board)
        }
    }

    @Test fun rerollAndTurnKeepLettersUpright() {
        var board = Board.roll(Random(5))
        val sim = TraySim(Random(5)).apply { place(board) }
        assertShows(sim, board)
        board = board.reroll(6, Random(1))
        sim.reroll(6, board.faceAt[6])
        repeat(60) { sim.step(1 / 60f, emptyList()) }
        assertShows(sim, board)
        repeat(4) { turn ->
            sim.turn(animate = true)
            repeat(40) { sim.step(1 / 60f, emptyList()) }
            assertEquals((turn + 1) % 4, sim.turns)
            assertShows(sim, board)
            for (row in 0 until GRID) for (column in 0 until GRID) {
                val cell = TraySim.cellShownAt(row, column, sim.turns)
                assertEquals((column - 1.5f) * TraySim.PITCH, sim.slotX(cell), 1e-3f)
                assertEquals((1.5f - row) * TraySim.PITCH, sim.slotY(cell), 1e-3f)
            }
        }
    }
}
