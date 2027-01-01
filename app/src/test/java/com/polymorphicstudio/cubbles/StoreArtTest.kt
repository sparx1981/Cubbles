package com.polymorphicstudio.cubbles

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import com.polymorphicstudio.cubbles.cube3d.Camera
import com.polymorphicstudio.cubbles.cube3d.CubeRenderer
import com.polymorphicstudio.cubbles.cube3d.CubeSkin
import com.polymorphicstudio.cubbles.cube3d.FaceSheet
import com.polymorphicstudio.cubbles.cube3d.HALF
import com.polymorphicstudio.cubbles.cube3d.Rotation
import com.polymorphicstudio.cubbles.ui.GameStyle
import com.polymorphicstudio.cubbles.ui.paintSkins
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Draws the launcher icon, TV banner and Play Store pictures with the game's own cubes, into
 * app/build/art. The first two are copied into res by hand when the look changes.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class StoreArtTest {
    private class Cube(val x: Float, val y: Float, val face: Int, val skin: CubeSkin, val spin: Float, val size: Float = 1f, val lean: Float = 0f, val z: Float = 0f, val sides: Int = FaceSheet.BLANK)

    private val skins by lazy { paintSkins(RuntimeEnvironment.getApplication(), GameStyle.WATERCOLOUR) }
    private val rotation = Rotation()

    private fun Canvas.cubes(camera: Camera, list: List<Cube>) {
        val renderer = CubeRenderer()
        for (c in list) renderer.shadow(this, camera, 0.4f, c.x, c.y, c.z)
        for (c in list) {
            rotation.set(Rotation.faceUp(0))
            rotation.turn(c.spin, 0f, 0f, 1f)
            rotation.turn(c.lean, 0f, 1f, 0f)
            val cells = IntArray(6) { c.sides }.also { it[0] = c.face }
            renderer.draw(this, camera, c.skin, cells, c.x, c.y, c.z + c.size * HALF, rotation, c.size)
        }
    }

    private fun save(name: String, w: Int, h: Int, draw: Canvas.() -> Unit) {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).draw()
        File("build/art").mkdirs()
        File("build/art/$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun icon() = listOf(
        Cube(-0.52f, 0.42f, FaceSheet.cell('C'), skins.normal, 0.20f, 0.92f),
        Cube(0.34f, -0.34f, FaceSheet.SMILE, skins.chosen, -0.14f, 1.12f, 0.10f, 0.25f),
    )

    private fun name(y: Float) = "CUBBLES".mapIndexed { i, letter ->
        Cube((i - 3) * 1.08f, y + if (i % 2 == 0) 0.1f else -0.1f, FaceSheet.cell(letter), if (i == 3) skins.bonus else skins.normal, if (i % 2 == 0) 0.07f else -0.07f, sides = FaceSheet.cell("CUBBLES"[(i + 3) % 7]))
    }

    private fun friends(y: Float) = listOf(
        Cube(-1.5f, y, FaceSheet.SMILE, skins.normal, 0.12f, 1.05f, -0.15f),
        Cube(0f, y, FaceSheet.JOY, skins.chosen, -0.05f, 1.3f),
        Cube(1.5f, y, FaceSheet.SMILE, skins.bonus, -0.12f, 1.05f, 0.15f),
    )

    private fun Canvas.sky(w: Int, h: Int) = drawPaint(Paint().apply {
        shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), intArrayOf(0xFF4C93AE.toInt(), 0xFF285D77.toInt()), null, Shader.TileMode.CLAMP)
    })

    @Test fun draw() {
        val tilt = 0.30f
        save("ic_launcher_foreground", 432, 432) {
            cubes(Camera(tilt, 12f).apply { fit(1.22f, 1.22f, 1f, 76f, 76f, 280f, 280f) }, icon())
        }
        save("play_icon", 512, 512) {
            sky(512, 512)
            cubes(Camera(tilt, 12f).apply { fit(1.22f, 1.22f, 1f, 46f, 46f, 420f, 420f) }, icon())
        }
        save("tv_banner", 320, 180) {
            sky(320, 180)
            cubes(Camera(tilt, 18f).apply { fit(3.8f, 1.6f, 1.2f, 4f, 8f, 312f, 164f) }, friends(0.95f) + name(-0.75f))
        }
        save("play_tv_banner", 1280, 720) {
            sky(1280, 720)
            cubes(Camera(tilt, 18f).apply { fit(3.8f, 1.6f, 1.2f, 16f, 32f, 1248f, 656f) }, friends(0.95f) + name(-0.75f))
        }
        save("play_feature", 1024, 500) {
            sky(1024, 500)
            cubes(Camera(tilt, 18f).apply { fit(3.95f, 1.6f, 1.2f, 90f, 40f, 844f, 420f) }, friends(0.95f) + name(-0.75f))
        }
    }
}
