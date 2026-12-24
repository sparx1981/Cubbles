package com.polymorphicstudio.cubbles.cube3d

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import androidx.core.graphics.createBitmap
import kotlin.math.max
import kotlin.math.roundToInt

/** How a cube looks in one state: a sheet with every face it can show, plus its lighting. */
class CubeSkin(val sheet: Bitmap, private val shadeColor: Int, val outline: Int) {
    val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
        sheet.setHasMipMap(true)
        shader = BitmapShader(sheet, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }

    /** Full light leaves the sheet alone; less light tints towards [shadeColor]. */
    fun light(amount: Float): Int {
        fun mix(shift: Int): Int {
            val dark = shadeColor shr shift and 0xff
            return (dark + (255 - dark) * amount).roundToInt().coerceIn(0, 255) shl shift
        }
        return 0xff shl 24 or mix(16) or mix(8) or mix(0)
    }
}

/**
 * Draws lit, textured cubes on an ordinary [Canvas]. Keeping to Canvas means the same picture on
 * phones, TVs and cars with no separate GL surface to line up with the rest of the screen.
 */
class CubeRenderer {
    private val screen = FloatArray(CubeMesh.vertexCount * 2)
    private val texture = FloatArray(CubeMesh.vertexCount * 2)
    private val colors = IntArray(CubeMesh.vertexCount * 2)
    private val indices = ShortArray(CubeMesh.triangles.size)
    private val m = FloatArray(9)
    private val outline = Outline(CubeMesh.vertexCount)
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL_AND_STROKE
        strokeJoin = Paint.Join.ROUND
    }

    // Hardware canvases only draw triangles from Android 10; before that they go through a bitmap.
    private var layer: Bitmap? = null
    private var layerCanvas: Canvas? = null

    fun begin(canvas: Canvas, width: Int, height: Int): Canvas {
        if (Build.VERSION.SDK_INT >= 29 || !canvas.isHardwareAccelerated) return canvas
        val current = layer?.takeIf { it.width == width && it.height == height }
        val bitmap = current ?: createBitmap(max(1, width), max(1, height)).also { layer = it; layerCanvas = Canvas(it) }
        bitmap.eraseColor(0)
        return layerCanvas!!
    }

    fun end(canvas: Canvas, drawnOn: Canvas) {
        if (drawnOn !== canvas) canvas.drawBitmap(layer!!, 0f, 0f, null)
    }

    /** [cells] gives the sheet cell shown on each of the six faces. */
    fun draw(
        canvas: Canvas, camera: Camera, skin: CubeSkin, cells: IntArray,
        x: Float, y: Float, z: Float, rotation: Rotation, scale: Float = 1f,
    ) {
        rotation.toMatrix(m)
        val pos = CubeMesh.position
        val nor = CubeMesh.normal
        val cell = skin.sheet.width.toFloat() / FaceSheet.COLUMNS
        for (i in 0 until CubeMesh.vertexCount) {
            val a = pos[i * 3] * scale; val b = pos[i * 3 + 1] * scale; val c = pos[i * 3 + 2] * scale
            camera.project(
                x + m[0] * a + m[1] * b + m[2] * c,
                y + m[3] * a + m[4] * b + m[5] * c,
                z + m[6] * a + m[7] * b + m[8] * c,
            )
            screen[i * 2] = camera.px
            screen[i * 2 + 1] = camera.py

            val na = nor[i * 3]; val nb = nor[i * 3 + 1]; val nc = nor[i * 3 + 2]
            val nx = m[0] * na + m[1] * nb + m[2] * nc
            val ny = m[3] * na + m[4] * nb + m[5] * nc
            val nz = m[6] * na + m[7] * nb + m[8] * nc
            val lit = nx * -0.37f + ny * 0.56f + nz * 0.74f
            colors[i] = skin.light(0.36f + 0.12f * nz + 0.60f * max(0f, lit))

            val sheetCell = cells[i / CubeMesh.vertsPerFace]
            texture[i * 2] = (sheetCell % FaceSheet.COLUMNS + 0.01f + 0.98f * CubeMesh.uv[i * 2]) * cell
            texture[i * 2 + 1] = (sheetCell / FaceSheet.COLUMNS + 0.01f + 0.98f * CubeMesh.uv[i * 2 + 1]) * cell
        }

        // Keep only triangles facing the viewer. A cube is convex, so those never overlap.
        var count = 0
        val tris = CubeMesh.triangles
        for (t in tris.indices step 3) {
            val p = tris[t] * 2; val q = tris[t + 1] * 2; val r = tris[t + 2] * 2
            val area = (screen[q] - screen[p]) * (screen[r + 1] - screen[p + 1]) -
                (screen[r] - screen[p]) * (screen[q + 1] - screen[p + 1])
            if (area < 0) {
                indices[count++] = tris[t]; indices[count++] = tris[t + 1]; indices[count++] = tris[t + 2]
            }
        }

        // Triangles are drawn without smoothing, so a smooth outline behind them hides the steps.
        outlinePaint.color = skin.outline
        outlinePaint.strokeWidth = max(1.5f, camera.unit(y, z) * 0.022f)
        canvas.drawPath(outline.around(screen, CubeMesh.vertexCount), outlinePaint)
        canvas.drawVertices(
            Canvas.VertexMode.TRIANGLES, CubeMesh.vertexCount * 2, screen, 0, texture, 0, colors, 0, indices, 0, count, skin.paint,
        )
    }

    private val shadowPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val shadowRect = RectF()

    /** A soft shadow on the table: tighter and darker the nearer the cube is to it. */
    fun shadow(canvas: Canvas, camera: Camera, strength: Float, x: Float, y: Float, height: Float) {
        val lift = max(0f, height)
        camera.project(x + 0.06f + lift * 0.18f, y - 0.10f - lift * 0.22f, 0f)
        val r = camera.unit(y, 0f) * (0.80f + lift * 0.14f)
        shadowRect.set(camera.px - r, camera.py - r, camera.px + r, camera.py + r)
        shadowPaint.alpha = (255 * strength / (1 + lift * 0.9f)).roundToInt().coerceIn(0, 255)
        canvas.drawBitmap(SHADOW, null, shadowRect, shadowPaint)
    }

    private companion object {
        val SHADOW: Bitmap by lazy {
            val n = 96
            val pixels = IntArray(n * n) { i ->
                // Distance outside a rounded square, turned into a soft falloff.
                val dx = max(0f, kotlin.math.abs(i % n + 0.5f - n / 2f) / (n / 2f) - 0.42f)
                val dy = max(0f, kotlin.math.abs(i / n + 0.5f - n / 2f) / (n / 2f) - 0.42f)
                val t = (1 - kotlin.math.hypot(dx, dy) / 0.58f).coerceIn(0f, 1f)
                (255 * t * t * (3 - 2 * t)).roundToInt() shl 24
            }
            Bitmap.createBitmap(pixels, n, n, Bitmap.Config.ARGB_8888)
        }
    }
}

/** Convex outline of a set of points, by gift wrapping: a cube's outline has few corners. */
private class Outline(capacity: Int) {
    private val path = Path()
    private val used = BooleanArray(capacity)

    fun around(p: FloatArray, count: Int): Path {
        path.rewind()
        used.fill(false)
        var start = 0
        for (i in 1 until count) if (p[i * 2] < p[start * 2]) start = i
        var at = start
        path.moveTo(p[at * 2], p[at * 2 + 1])
        for (guard in 0 until 120) {
            var next = -1
            for (i in 0 until count) {
                if (used[i] || i == at) continue
                val dx = p[i * 2] - p[at * 2]
                val dy = p[i * 2 + 1] - p[at * 2 + 1]
                if (dx * dx + dy * dy < 0.25f) continue
                if (next == -1) { next = i; continue }
                val ex = p[next * 2] - p[at * 2]
                val ey = p[next * 2 + 1] - p[at * 2 + 1]
                val cross = ex * dy - ey * dx
                if (cross < 0 || (cross == 0f && dx * dx + dy * dy > ex * ex + ey * ey)) next = i
            }
            if (next == -1 || next == start) break
            used[next] = true
            at = next
            path.lineTo(p[at * 2], p[at * 2 + 1])
            val hx = p[at * 2] - p[start * 2]
            val hy = p[at * 2 + 1] - p[start * 2 + 1]
            if (guard > 2 && hx * hx + hy * hy < 0.5f) break
        }
        path.close()
        return path
    }
}
