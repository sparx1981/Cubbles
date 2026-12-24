package com.polymorphicstudio.cubbles.cube3d

import kotlin.math.sqrt

const val HALF = 0.5f

/** A unit cube with rounded edges. Each face is its own grid so it can carry its own letter. */
object CubeMesh {
    private const val RADIUS = 0.15f

    /** Grid lines across a face: close together over the rounded edges, sparse over the flat middle. */
    private val LINES = floatArrayOf(-0.5f, -0.465f, -0.415f, -0.35f, 0f, 0.35f, 0.415f, 0.465f, 0.5f)
    private val N = LINES.size

    val vertsPerFace = N * N
    val vertexCount = vertsPerFace * 6
    val position = FloatArray(vertexCount * 3)
    val normal = FloatArray(vertexCount * 3)

    /** Where each vertex falls on its face, 0..1, with v running down as in a bitmap. */
    val uv = FloatArray(vertexCount * 2)
    val triangles: ShortArray

    init {
        var v = 0
        val tris = ArrayList<Short>()
        for (f in Rotation.FACES) {
            val base = v
            for (j in 0 until N) for (i in 0 until N) {
                val a = LINES[i]
                val b = LINES[j]
                var length = 0f
                for (k in 0..2) {
                    val p = f[k] * HALF + f[3 + k] * a + f[6 + k] * b
                    val inner = p.coerceIn(-HALF + RADIUS, HALF - RADIUS)
                    position[v * 3 + k] = inner
                    normal[v * 3 + k] = p - inner
                    length += (p - inner) * (p - inner)
                }
                length = sqrt(length)
                for (k in 0..2) {
                    normal[v * 3 + k] /= length
                    position[v * 3 + k] += normal[v * 3 + k] * RADIUS
                }
                uv[v * 2] = a + 0.5f
                uv[v * 2 + 1] = 0.5f - b
                v++
            }
            for (j in 0 until N - 1) for (i in 0 until N - 1) {
                val p = base + j * N + i
                for (q in intArrayOf(p, p + 1, p + N + 1, p, p + N + 1, p + N)) tris += q.toShort()
            }
        }
        triangles = tris.toShortArray()
    }
}
