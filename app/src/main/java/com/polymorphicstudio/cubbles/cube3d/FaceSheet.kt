package com.polymorphicstudio.cubbles.cube3d

/** Where each face lives on a sheet: letters A to Z first, then the extras. */
object FaceSheet {
    const val COLUMNS = 6
    const val BLANK = 26
    const val SMILE = 27
    const val BLINK = 28
    const val JOY = 29
    const val OOPS = 30
    const val PAUSE = 31

    fun cell(letter: Char) = letter - 'A'
}
