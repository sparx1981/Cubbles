package com.polymorphicstudio.cubbles.cube3d

import kotlin.math.cos
import kotlin.math.sin

/**
 * Looks down on the table with a little tilt. World x is right, y is up the screen and z comes
 * towards the viewer; one unit is one cube.
 */
class Camera(tilt: Float, private val distance: Float) {
    private val c = cos(tilt)
    private val s = sin(tilt)
    private var focal = 1f
    private var cx = 0f
    private var cy = 0f

    var px = 0f; private set
    var py = 0f; private set

    /** Nearness to the viewer: larger is nearer. */
    fun depth(y: Float, z: Float) = z * c - y * s

    /** Leaves the result in [px], [py] so the inner loop allocates nothing. */
    fun project(x: Float, y: Float, z: Float) {
        val k = focal / (distance - depth(y, z))
        px = cx + x * k
        py = cy - (y * c + z * s) * k
    }

    fun unit(y: Float, z: Float) = focal / (distance - depth(y, z))

    /** Frames the box [-hx, hx] x [-hy, hy] x [0, top] centred in the given rectangle. */
    fun fit(hx: Float, hy: Float, top: Float, left: Float, upper: Float, width: Float, height: Float) {
        focal = 1f; cx = 0f; cy = 0f
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        for (i in 0 until 8) {
            project(if (i and 1 == 0) -hx else hx, if (i and 2 == 0) -hy else hy, if (i and 4 == 0) 0f else top)
            minX = minOf(minX, px); maxX = maxOf(maxX, px)
            minY = minOf(minY, py); maxY = maxOf(maxY, py)
        }
        focal = minOf(width / (maxX - minX), height / (maxY - minY))
        cx = left + width / 2 - (minX + maxX) / 2 * focal
        cy = upper + height / 2 - (minY + maxY) / 2 * focal
    }
}
