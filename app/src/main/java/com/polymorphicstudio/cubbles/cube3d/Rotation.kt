package com.polymorphicstudio.cubbles.cube3d

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A mutable unit quaternion. Mutable because the physics updates sixteen of these many times a frame. */
class Rotation(var w: Float = 1f, var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {

    fun set(o: Rotation) { w = o.w; x = o.x; y = o.y; z = o.z }

    fun set(w: Float, x: Float, y: Float, z: Float) {
        val n = 1f / sqrt(w * w + x * x + y * y + z * z)
        this.w = w * n; this.x = x * n; this.y = y * n; this.z = z * n
    }

    /** Turns by angular velocity ([wx], [wy], [wz]) in world space for [dt] seconds. */
    fun integrate(wx: Float, wy: Float, wz: Float, dt: Float) {
        val h = dt / 2
        set(
            w - h * (wx * x + wy * y + wz * z),
            x + h * (wx * w + wy * z - wz * y),
            y + h * (wy * w + wz * x - wx * z),
            z + h * (wz * w + wx * y - wy * x),
        )
    }

    /** Applies a further turn of [angle] radians about a unit world axis. */
    fun turn(angle: Float, ax: Float, ay: Float, az: Float) {
        val s = sin(angle / 2)
        val c = cos(angle / 2)
        val bx = ax * s; val by = ay * s; val bz = az * s
        set(
            c * w - bx * x - by * y - bz * z,
            c * x + bx * w + by * z - bz * y,
            c * y + by * w + bz * x - bx * z,
            c * z + bz * w + bx * y - by * x,
        )
    }

    /** Normalised interpolation along the shorter way round. */
    fun setBetween(a: Rotation, b: Rotation, t: Float) {
        val s = if (a.w * b.w + a.x * b.x + a.y * b.y + a.z * b.z < 0) -1f else 1f
        val u = 1 - t
        set(a.w * u + b.w * t * s, a.x * u + b.x * t * s, a.y * u + b.y * t * s, a.z * u + b.z * t * s)
    }

    /** Writes the 3x3 row-major matrix into [m]. */
    fun toMatrix(m: FloatArray) {
        m[0] = 1 - 2 * (y * y + z * z); m[1] = 2 * (x * y - w * z); m[2] = 2 * (x * z + w * y)
        m[3] = 2 * (x * y + w * z); m[4] = 1 - 2 * (x * x + z * z); m[5] = 2 * (y * z - w * x)
        m[6] = 2 * (x * z - w * y); m[7] = 2 * (y * z + w * x); m[8] = 1 - 2 * (x * x + y * y)
    }

    companion object {
        /** Faces of the cube as outward normal, the letter's "right" and the letter's "up". */
        val FACES = arrayOf(
            floatArrayOf(0f, 0f, 1f, 1f, 0f, 0f, 0f, 1f, 0f),
            floatArrayOf(0f, 0f, -1f, -1f, 0f, 0f, 0f, 1f, 0f),
            floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f),
            floatArrayOf(-1f, 0f, 0f, 0f, -1f, 0f, 0f, 0f, 1f),
            floatArrayOf(0f, 1f, 0f, -1f, 0f, 0f, 0f, 0f, 1f),
            floatArrayOf(0f, -1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f),
        )

        /** The orientation that puts [face] on top with its letter the right way up. */
        fun faceUp(face: Int): Rotation = FACES[face].let { f ->
            // Rows are the images of right, up and normal, so the letter lands on x, y and z.
            fromMatrix(f[3], f[4], f[5], f[6], f[7], f[8], f[0], f[1], f[2])
        }

        private fun fromMatrix(
            a: Float, b: Float, c: Float, d: Float, e: Float, f: Float, g: Float, h: Float, i: Float,
        ): Rotation {
            val r = Rotation()
            val trace = a + e + i
            when {
                trace > 0 -> r.set(1 + trace, h - f, c - g, d - b)
                a > e && a > i -> r.set(h - f, 1 + a - e - i, b + d, c + g)
                e > i -> r.set(c - g, b + d, 1 + e - a - i, f + h)
                else -> r.set(d - b, c + g, f + h, 1 + i - a - e)
            }
            return r
        }
    }
}
