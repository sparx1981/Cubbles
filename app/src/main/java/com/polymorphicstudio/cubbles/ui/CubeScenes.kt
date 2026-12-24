package com.polymorphicstudio.cubbles.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.polymorphicstudio.cubbles.cube3d.Camera
import com.polymorphicstudio.cubbles.cube3d.CubeRenderer
import com.polymorphicstudio.cubbles.cube3d.FaceSheet
import com.polymorphicstudio.cubbles.cube3d.HALF
import com.polymorphicstudio.cubbles.cube3d.Rotation
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Seconds since this first appeared, or a fixed late moment when animations are off. */
@Composable
private fun sceneClock(animate: Boolean): () -> Float {
    var time by remember { mutableFloatStateOf(if (animate) 0f else 5f) }
    if (animate) LaunchedEffect(Unit) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { time = (it - start) / 1e9f }
    }
    return { time }
}

private const val NAME = "CUBBLES"

/** The logo: the game's name dropping in as seven cubes, then rippling every few seconds. */
@Composable
fun Wordmark(skins: CubeSkins?, animate: Boolean, modifier: Modifier = Modifier) {
    val time = sceneClock(animate)
    val camera = remember { Camera(tilt = 0.30f, distance = 18f) }
    val cubes = remember { CubeRenderer() }
    val rotation = remember { Rotation() }
    val cells = remember { IntArray(6) }
    val style = LocalStyle.current
    Canvas(modifier.semantics { contentDescription = "Cubbles" }) {
        val t = time()
        val pitch = 1.08f
        camera.fit(NAME.length / 2f * pitch + 0.12f, 0.72f, 1.35f, 0f, 0f, size.width, size.height)
        if (skins == null) return@Canvas
        drawIntoCanvas {
            val canvas = cubes.begin(it.nativeCanvas, size.width.toInt(), size.height.toInt())
            for (pass in 0..1) for (i in NAME.indices) {
                val drop = ((t - 0.12f * i) / 0.7f).coerceIn(0f, 1f)
                val fall = 1 - drop
                val wave = ((t - 2.2f) % 5f - 0.13f * i) / 0.55f
                val hop = if (t > 2.2f && wave in 0f..1f) 4 * wave * (1 - wave) else 0f
                val z = HALF + abs(sin(drop * PI.toFloat() * 1.5f + PI.toFloat() / 2)) * fall * 5f + hop * 0.45f
                val x = (i - (NAME.length - 1) / 2f) * pitch
                val y = if (i % 2 == 0) 0.10f else -0.10f
                if (pass == 0) { cubes.shadow(canvas, camera, style.shadow * drop, x, y, z - HALF); continue }
                rotation.set(Rotation.faceUp(0))
                rotation.turn(if (i % 2 == 0) 0.07f else -0.07f, 0f, 0f, 1f)
                rotation.turn(fall * fall * 7f, if (i % 2 == 0) 1f else 0f, if (i % 2 == 0) 0f else 1f, 0f)
                cells.fill(FaceSheet.cell(NAME[(i + 3) % NAME.length]))
                cells[0] = FaceSheet.cell(NAME[i])
                // One cube of the name glows, a nod to the bonus cube.
                cubes.draw(canvas, camera, if (i == 3) skins.bonus else skins.normal, cells, x, y, z, rotation)
            }
            cubes.end(it.nativeCanvas, canvas)
        }
    }
}

/** A row of Cubbles, the game's own characters: living letter cubes that rock, blink and hop. */
@Composable
fun Cubbles(skins: CubeSkins?, animate: Boolean, happy: Boolean, modifier: Modifier = Modifier, count: Int = 3) {
    val time = sceneClock(animate)
    val camera = remember { Camera(tilt = 0.42f, distance = 14f) }
    val cubes = remember { CubeRenderer() }
    val rotation = remember { Rotation() }
    val cells = remember { IntArray(6) { FaceSheet.BLANK } }
    val style = LocalStyle.current
    Canvas(modifier.semantics { contentDescription = if (happy) "Three cheering Cubbles" else "Three Cubbles" }) {
        val t = time()
        camera.fit(count * 0.72f, 0.70f, 1.5f, 0f, 0f, size.width, size.height)
        if (skins == null) return@Canvas
        drawIntoCanvas {
            val canvas = cubes.begin(it.nativeCanvas, size.width.toInt(), size.height.toInt())
            for (pass in 0..1) for (i in 0 until count) {
                val beat = t * (if (happy) 5.2f else 2.1f) + i * 2.1f
                val hop = if (happy) abs(sin(beat)) * 0.6f else maxOf(0f, sin(beat * 0.5f + i) - 0.8f) * 2.2f
                val size = if (i == count / 2) 1f else 0.84f
                val x = (i - (count - 1) / 2f) * 1.36f
                val z = size * HALF + hop
                if (pass == 0) { cubes.shadow(canvas, camera, style.shadow, x, 0f, hop); continue }
                rotation.set(Rotation.faceUp(0))
                rotation.turn(sin(beat) * 0.13f, 0f, 0f, 1f)
                rotation.turn(0.16f + 0.05f * sin(beat * 0.7f), 1f, 0f, 0f)
                rotation.turn(sin(beat * 0.6f + i) * 0.22f, 0f, 1f, 0f)
                val blink = (t + i * 1.3f) % 3.7f > 3.55f
                cells[0] = if (happy) FaceSheet.JOY else if (blink) FaceSheet.BLINK else FaceSheet.SMILE
                val skin = when (i % 3) { 0 -> skins.normal; 1 -> skins.chosen; else -> skins.bonus }
                cubes.draw(canvas, camera, skin, cells, x, 0f, z, rotation, size)
            }
            cubes.end(it.nativeCanvas, canvas)
        }
    }
}
