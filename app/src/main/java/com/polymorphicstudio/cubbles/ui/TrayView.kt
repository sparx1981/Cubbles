package com.polymorphicstudio.cubbles.ui

import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.graphics.ColorUtils
import com.polymorphicstudio.cubbles.GameController
import com.polymorphicstudio.cubbles.Phase
import com.polymorphicstudio.cubbles.cube3d.Camera
import com.polymorphicstudio.cubbles.cube3d.CubeRenderer
import com.polymorphicstudio.cubbles.cube3d.FaceSheet
import com.polymorphicstudio.cubbles.cube3d.HALF
import com.polymorphicstudio.cubbles.cube3d.TraySim
import com.polymorphicstudio.cubbles.engine.CELLS
import com.polymorphicstudio.cubbles.engine.CUBE_SET
import com.polymorphicstudio.cubbles.engine.GRID
import com.polymorphicstudio.cubbles.engine.asText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * The tray of cubes: draws it, and turns touches and remote-control presses into cells.
 * [buttons] is where a remote goes on leaving the lower half of the tray to the right.
 */
@Composable
fun TrayView(game: GameController, skins: CubeSkins?, focus: FocusRequester, buttons: FocusRequester?, modifier: Modifier = Modifier) {
    val style = LocalStyle.current
    val painter = remember(style) { TrayPainter(style) }
    var cursor by remember { mutableIntStateOf(5) } // screen position, not cell
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()

    fun cursorCell() = TraySim.cellShownAt(cursor / GRID, cursor % GRID, game.sim.turns)

    Canvas(
        modifier
            .focusRequester(focus)
            .semantics {
                contentDescription = if (game.phase == Phase.PLAYING) {
                    val board = game.round?.board
                    "Letters: " + (0 until CELLS).joinToString(" ") {
                        board?.letter(TraySim.cellShownAt(it / GRID, it % GRID, game.sim.turns))?.asText().orEmpty()
                    }
                } else "Tray of letter cubes"
            }
            .onKeyEvent { e ->
                if (game.phase != Phase.PLAYING) return@onKeyEvent false
                val row = cursor / GRID
                val column = cursor % GRID
                val down = e.type == KeyEventType.KeyDown
                when (e.key) {
                    // At the edge the press is left alone, so focus moves on to the buttons.
                    Key.DirectionLeft -> (column > 0).also { if (it && down) cursor -= 1 }
                    Key.DirectionRight -> (column < GRID - 1).also { if (it && down) cursor += 1 }
                    Key.DirectionUp -> (row > 0).also { if (it && down) cursor -= GRID }
                    Key.DirectionDown -> (row < GRID - 1).also { if (it && down) cursor += GRID }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter, Key.ButtonA -> {
                        if (down && e.nativeKeyEvent.repeatCount == 0) { game.press(cursorCell()); game.release() }
                        true
                    }
                    Key.ButtonX, Key.MediaPlayPause, Key.Spacebar -> { if (down) game.submit(); true }
                    Key.ButtonY -> { if (down) game.turn(); true }
                    else -> false
                }
            }
            .focusProperties { if (buttons != null && cursor / GRID >= GRID / 2) right = buttons }
            .focusable(interactionSource = source)
            .pointerInput(game) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val first = painter.cellAt(game.sim, down.position.x, down.position.y, 0.60f)
                    if (first < 0) return@awaitEachGesture
                    down.consume()
                    game.press(first)
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        // Fast swipes report several points per frame; look at all of them.
                        for (old in change.historical) {
                            val cell = painter.cellAt(game.sim, old.position.x, old.position.y, 0.40f)
                            if (cell >= 0) game.dragTo(cell)
                        }
                        val cell = painter.cellAt(game.sim, change.position.x, change.position.y, 0.40f)
                        if (cell >= 0) game.dragTo(cell)
                        if (!change.pressed) break
                    }
                    game.release()
                }
            },
    ) {
        game.frame // Redraw on every animation frame.
        painter.layout(size.width, size.height)
        drawIntoCanvas {
            painter.draw(it.nativeCanvas, game, skins, if (focused && game.phase == Phase.PLAYING) cursorCell() else -1)
        }
    }
}

class TrayPainter(private val style: GameStyle) {
    private val camera = Camera(tilt = 0.12f, distance = 22f)
    private val cubes = CubeRenderer()
    private var width = 0f
    private var height = 0f

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val soft = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val cells = IntArray(6)

    fun layout(w: Float, h: Float) {
        if (w == width && h == height) return
        width = w
        height = h
        val margin = w * 0.015f
        camera.fit(OUTER, OUTER, RIM, margin, margin, w - 2 * margin, h - 2 * margin)
        soft.maskFilter = BlurMaskFilter(max(1f, w * 0.02f), BlurMaskFilter.Blur.NORMAL)
        soft.color = ColorUtils.setAlphaComponent(0xFF000000.toInt(), (255 * style.shadow * 0.6f).toInt())
    }

    /** The cell whose top is within [reach] cubes of a point, or -1. */
    fun cellAt(sim: TraySim, x: Float, y: Float, reach: Float): Int {
        var best = -1
        var nearest = reach
        for (cell in 0 until CELLS) {
            camera.project(sim.slotX(cell), sim.slotY(cell), 1f)
            val d = hypot(camera.px - x, camera.py - y) / camera.unit(sim.slotY(cell), 1f)
            if (d < nearest) { nearest = d; best = cell }
        }
        return best
    }

    fun draw(target: Canvas, game: GameController, skins: CubeSkins?, cursor: Int) {
        drawTray(target)
        if (skins == null) return
        val sim = game.sim
        val hidden = game.phase == Phase.PAUSED
        val lit = game.path.ifEmpty { game.flash }
        val pulse = 0.5f + 0.5f * sin(game.clock * 3.4f)

        val canvas = cubes.begin(target, width.toInt(), height.toInt())
        for (b in sim.bodies) cubes.shadow(canvas, camera, style.shadow, b.x, b.y, b.z - HALF + b.lift)
        if (game.bonusCell >= 0 && !hidden) drawGlow(canvas, sim, game.bonusCell, pulse)

        // Far to near, so nearer cubes cover the ones behind.
        val order = (0 until CELLS).sortedBy { sim.bodies[it].let { b -> camera.depth(b.y, b.z) } }
        for (cube in order) {
            val cell = sim.cubeAt.indexOf(cube)
            val b = sim.bodies[cube]
            val skin = when {
                hidden -> skins.normal
                cell in lit -> skins.chosen
                cell == game.bonusCell -> skins.bonus
                else -> skins.normal
            }
            for (f in 0..5) cells[f] = if (hidden) FaceSheet.PAUSE else FaceSheet.cell(CUBE_SET[cube].faces[f])
            cubes.draw(canvas, camera, skin, cells, b.x, b.y, b.z + b.lift, b.rotation)
        }
        if (!hidden) {
            game.bonusCell.takeIf { it >= 0 && it !in lit }?.let {
                drawRing(canvas, sim, it, ColorUtils.setAlphaComponent(style.glow.toArgb(), (110 + 145 * pulse).toInt()), 0.05f + 0.03f * pulse)
            }
            for ((a, b) in lit.zipWithNext()) drawLink(canvas, sim, a, b, style.link.toArgb())
            for (cell in game.hint) drawRing(canvas, sim, cell, style.glow.toArgb(), 0.09f)
            if (game.hint.size > 1) for ((a, b) in game.hint.zipWithNext()) drawLink(canvas, sim, a, b, style.glow.toArgb())
            if (game.picking) for (cell in 0 until CELLS) drawRing(canvas, sim, cell, ColorUtils.setAlphaComponent(style.primary.toArgb(), (90 + 150 * pulse).toInt()), 0.06f)
            if (cursor >= 0) {
                drawRing(canvas, sim, cursor, 0xFF000000.toInt(), 0.15f)
                drawRing(canvas, sim, cursor, 0xFFFFFFFF.toInt(), 0.08f)
            }
        }
        cubes.end(target, canvas)
    }

    private fun drawTray(canvas: Canvas) {
        square(OUTER, 0.55f, 0f)
        canvas.save()
        canvas.translate(0f, height * 0.012f)
        canvas.drawPath(path, soft)
        canvas.restore()

        // Outer wall, then the flat top of the rim, then the inside wall and floor.
        fill.color = ColorUtils.blendARGB(style.trayRim.toArgb(), 0xFF000000.toInt(), 0.35f)
        canvas.drawPath(path, fill)
        square(OUTER, 0.55f, RIM)
        val rim = style.trayRim.toArgb()
        fill.shader = LinearGradient(
            0f, 0f, width * 0.6f, height, ColorUtils.blendARGB(rim, 0xFFFFFFFF.toInt(), 0.20f), ColorUtils.blendARGB(rim, 0xFF000000.toInt(), 0.12f), Shader.TileMode.CLAMP,
        )
        canvas.drawPath(path, fill)
        fill.shader = null
        if (style.finish == Finish.NEON) {
            line.shader = LinearGradient(0f, 0f, width, height, 0xFF39D5F2.toInt(), 0xFFFF4FD8.toInt(), Shader.TileMode.CLAMP)
            line.strokeWidth = width * 0.008f
            canvas.drawPath(path, line)
            line.shader = null
        }
        square(INNER, 0.34f, RIM)
        fill.shader = LinearGradient(
            0f, 0f, 0f, height, ColorUtils.blendARGB(style.trayWall.toArgb(), 0xFF000000.toInt(), 0.30f), style.trayWall.toArgb(), Shader.TileMode.CLAMP,
        )
        canvas.drawPath(path, fill)
        fill.shader = null
        square(INNER, 0.34f, 0f)
        fill.color = style.trayFloor.toArgb()
        canvas.drawPath(path, fill)
    }

    /** Puts a rounded square lying at height [z], centred on ([x], [y]), into [path]. */
    private fun square(half: Float, radius: Float, z: Float, x: Float = 0f, y: Float = 0f) {
        path.rewind()
        for (i in 0 until 32) {
            val angle = (i / 8) * (PI / 2).toFloat() + (i % 8) / 7f * (PI / 2).toFloat()
            val sx = if (i / 8 == 0 || i / 8 == 3) 1 else -1
            val sy = if (i / 8 < 2) 1 else -1
            camera.project(x + sx * (half - radius) + radius * cos(angle), y + sy * (half - radius) + radius * sin(angle), z)
            if (i == 0) path.moveTo(camera.px, camera.py) else path.lineTo(camera.px, camera.py)
        }
        path.close()
    }

    private fun drawGlow(canvas: Canvas, sim: TraySim, cell: Int, pulse: Float) {
        camera.project(sim.slotX(cell), sim.slotY(cell), 0.5f)
        val r = camera.unit(sim.slotY(cell), 0.5f) * (0.98f + 0.14f * pulse)
        val color = style.glow.toArgb()
        fill.shader = RadialGradient(
            camera.px, camera.py, r, intArrayOf(ColorUtils.setAlphaComponent(color, 255), ColorUtils.setAlphaComponent(color, (120 + 90 * pulse).toInt()), 0),
            floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(camera.px, camera.py, r, fill)
        fill.shader = null
    }

    private fun drawLink(canvas: Canvas, sim: TraySim, a: Int, b: Int, color: Int) {
        val top = 1.2f
        camera.project(sim.slotX(a), sim.slotY(a), top)
        val ax = camera.px; val ay = camera.py
        camera.project(sim.slotX(b), sim.slotY(b), top)
        val bx = camera.px; val by = camera.py
        val unit = camera.unit(0f, top)
        fun stroke(from: Float, w: Float, c: Int) {
            line.color = c
            line.strokeWidth = unit * w
            canvas.drawLine(ax + (bx - ax) * from, ay + (by - ay) * from, bx + (ax - bx) * from, by + (ay - by) * from, line)
        }
        stroke(0.36f, 0.20f, ColorUtils.blendARGB(color, 0xFF000000.toInt(), 0.45f))
        stroke(0.36f, 0.13f, color)
    }

    private fun drawRing(canvas: Canvas, sim: TraySim, cell: Int, color: Int, thickness: Float) {
        val x = sim.slotX(cell)
        val y = sim.slotY(cell)
        val z = 1f + sim.bodies[sim.cubeAt[cell]].lift
        square(0.46f, 0.15f, z, x, y)
        line.color = color
        line.strokeWidth = camera.unit(y, z) * thickness
        canvas.drawPath(path, line)
    }

    private companion object {
        const val INNER = 2.36f
        const val OUTER = 2.62f
        const val RIM = 0.42f
    }
}
