package com.polymorphicstudio.cubbles.engine

import kotlin.math.abs
import kotlin.random.Random

const val GRID = 4
const val CELLS = GRID * GRID

/** One cube: six letters. 'Q' stands for the "Qu" face, so Q never needs a neighbouring U. */
@JvmInline
value class Cube(val faces: String)

/** The letter mix is Cubbles' own: tuned to English letter frequency, 36 vowels in 96 faces. */
val CUBE_SET: List<Cube> = listOf(
    "IMAOLQ", "LAITSN", "IZFEDR", "KAYEMN", "IOPVST", "AOEPTL", "ASDRCU", "XOLEND",
    "TCJIEG", "DRNUAE", "AGWEYH", "SRHEOB", "TRUIEW", "LINFRE", "HGEOBC", "MTSPOA",
).map(::Cube)

/**
 * Which cube sits in each cell and which of its faces is up.
 * Cells are numbered left to right, top to bottom.
 */
data class Board(val cubeAt: List<Int>, val faceAt: List<Int>) {
    init {
        require(cubeAt.size == CELLS && faceAt.size == CELLS)
        require(cubeAt.toSet() == (0 until CELLS).toSet())
        require(faceAt.all { it in 0..5 })
    }

    fun letter(cell: Int): Char = CUBE_SET[cubeAt[cell]].faces[faceAt[cell]]

    fun word(path: List<Int>): String = buildString {
        for (cell in path) append(letter(cell).asText())
    }

    /** The same cubes with one of them showing a different letter. */
    fun reroll(cell: Int, random: Random): Board {
        val faces = CUBE_SET[cubeAt[cell]].faces
        val next = (0..5).filter { faces[it] != letter(cell) }.random(random)
        return copy(faceAt = faceAt.toMutableList().also { it[cell] = next })
    }

    companion object {
        fun roll(random: Random) = Board(
            cubeAt = (0 until CELLS).shuffled(random),
            faceAt = List(CELLS) { random.nextInt(6) },
        )
    }
}

fun Char.asText(): String = if (this == 'Q') "QU" else toString()

fun Char.asFace(): String = if (this == 'Q') "Qu" else toString()

fun areNeighbours(a: Int, b: Int): Boolean =
    a != b && abs(a / GRID - b / GRID) <= 1 && abs(a % GRID - b % GRID) <= 1

val NEIGHBOURS: List<IntArray> = List(CELLS) { a -> (0 until CELLS).filter { areNeighbours(a, it) }.toIntArray() }
