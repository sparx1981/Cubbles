package com.polymorphicstudio.cubbles.cube3d

import com.polymorphicstudio.cubbles.engine.Board
import com.polymorphicstudio.cubbles.engine.CELLS
import com.polymorphicstudio.cubbles.engine.GRID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Sixteen cubes in a tray. While loose they tumble under simple physics; to finish, each one hops
 * to its own slot and turns the face chosen by the [Board] up. The letters are decided by the
 * board, never by the physics, so every roll is fair however the phone is shaken.
 */
class TraySim(private val random: Random = Random.Default) {
    class Body {
        var x = 0f; var y = 0f; var z = HALF
        var vx = 0f; var vy = 0f; var vz = 0f
        var wx = 0f; var wy = 0f; var wz = 0f
        val rotation = Rotation()
        var lift = 0f

        internal var hop: Hop? = null
    }

    /** A scripted move to a slot, used for settling and for re-rolling one cube. */
    internal class Hop(
        val fromX: Float, val fromY: Float, val fromZ: Float, val from: Rotation, val to: Rotation,
        val delay: Float, val seconds: Float, val height: Float, val spin: Float, val ax: Float, val ay: Float,
    ) {
        var time = 0f
    }

    enum class Phase { STILL, LOOSE, SETTLING }

    val bodies = List(CELLS) { Body() }
    var phase = Phase.STILL
        private set

    /** Cube index in each cell. */
    var cubeAt: List<Int> = (0 until CELLS).toList()
        private set

    /** Quarter turns clockwise the whole tray has been given. */
    var turns = 0
        private set
    private var turnTime = 1f
    val turning get() = turnTime < 1f

    /** Called with 0..1 when cubes knock hard enough to hear. */
    var onKnock: (Float) -> Unit = {}
    var onSettled: () -> Unit = {}
    private var sinceKnock = 0f
    private var leftover = 0f

    /** Puts every cube in a slot at once with a random face up: the look before a round starts. */
    fun scatter() {
        phase = Phase.STILL
        turns = 0
        cubeAt = (0 until CELLS).shuffled(random)
        for (cell in 0 until CELLS) bodies[cubeAt[cell]].apply {
            hop = null
            x = slotX(cell); y = slotY(cell); z = HALF
            vx = 0f; vy = 0f; vz = 0f
            rotation.set(Rotation.faceUp(random.nextInt(6)))
            rotation.turn(random.nextFloat() * 0.5f - 0.25f, 0f, 0f, 1f)
        }
    }

    /** Puts the board in place with no animation. */
    fun place(board: Board) {
        phase = Phase.STILL
        cubeAt = board.cubeAt
        for (cell in 0 until CELLS) bodies[cubeAt[cell]].apply {
            hop = null
            x = slotX(cell); y = slotY(cell); z = HALF
            rotation.set(Rotation.faceUp(board.faceAt[cell]))
        }
    }

    /** Tosses everything in the air. */
    fun toss() {
        phase = Phase.LOOSE
        for (b in bodies) {
            b.hop = null
            b.vx += swing(7f); b.vy += swing(7f); b.vz = 7f + random.nextFloat() * 6f
            b.wx = swing(16f); b.wy = swing(16f); b.wz = swing(8f)
        }
    }

    /** Pushes the loose cubes around as the phone moves. Units are m/s2 with gravity removed. */
    fun shake(ax: Float, ay: Float, az: Float) {
        if (phase == Phase.SETTLING) return
        phase = Phase.LOOSE
        val push = sqrt(ax * ax + ay * ay + az * az)
        for (b in bodies) {
            b.vx = (b.vx - ax * 0.22f + swing(push * 0.08f)).coerceIn(-14f, 14f)
            b.vy = (b.vy - ay * 0.22f + swing(push * 0.08f)).coerceIn(-14f, 14f)
            if (b.z < 1.4f) b.vz = (b.vz + abs(az) * 0.15f + random.nextFloat() * push * 0.16f).coerceAtMost(11f)
            b.wx += swing(push * 0.5f); b.wy += swing(push * 0.5f)
        }
    }

    fun settle(board: Board) {
        phase = Phase.SETTLING
        turns = 0
        turnTime = 1f
        cubeAt = board.cubeAt
        for (cell in 0 until CELLS) {
            val b = bodies[cubeAt[cell]]
            val (ax, ay) = axis()
            b.hop = Hop(
                b.x, b.y, b.z, Rotation().apply { set(b.rotation) }, Rotation.faceUp(board.faceAt[cell]),
                delay = 0.022f * cell, seconds = 0.52f, height = 1.1f, spin = 0f, ax = ax, ay = ay,
            )
        }
    }

    /** Flips one cube into the air so it lands showing [face]. */
    fun reroll(cell: Int, face: Int) {
        val b = bodies[cubeAt[cell]]
        val (ax, ay) = axis()
        b.hop = Hop(
            b.x, b.y, b.z, Rotation().apply { set(b.rotation) }, Rotation.faceUp(face),
            delay = 0f, seconds = 0.8f, height = 2.6f, spin = (4 * PI).toFloat(), ax = ax, ay = ay,
        )
    }

    /** Turns the tray a quarter clockwise. Letters stay upright and neighbours stay neighbours. */
    fun turn(animate: Boolean) {
        if (turning || phase != Phase.STILL) return
        turns = (turns + 1) % 4
        turnTime = if (animate) 0f else 1f
        if (!animate) snapToSlots()
    }

    fun step(seconds: Float, lifted: Collection<Int>) {
        leftover = minOf(leftover + seconds, 0.1f)
        while (leftover >= STEP) {
            leftover -= STEP
            sinceKnock += STEP
            if (phase == Phase.LOOSE) tumble()
            hops()
            if (turning) {
                turnTime = minOf(1f, turnTime + STEP / 0.42f)
                snapToSlots()
            }
        }
        val ease = 1 - exp(-seconds * 22)
        for (cell in 0 until CELLS) bodies[cubeAt[cell]].apply { lift += ((if (cell in lifted) 0.2f else 0f) - lift) * ease }
    }

    private fun tumble() {
        val m = FloatArray(9)
        for (b in bodies) {
            b.vz -= 34f * STEP
            b.x += b.vx * STEP; b.y += b.vy * STEP; b.z += b.vz * STEP
            b.rotation.integrate(b.wx, b.wy, b.wz, STEP)

            if (abs(b.x) > WALL) { knock(abs(b.vx)); b.x = b.x.coerceIn(-WALL, WALL); b.vx *= -0.55f; b.wy += swing(4f) }
            if (abs(b.y) > WALL) { knock(abs(b.vy)); b.y = b.y.coerceIn(-WALL, WALL); b.vy *= -0.55f; b.wx += swing(4f) }

            // Height of the centre when the lowest corner touches the table.
            b.rotation.toMatrix(m)
            val rest = HALF * (abs(m[6]) + abs(m[7]) + abs(m[8]))
            if (b.z < rest) {
                b.z = rest
                if (b.vz < 0) { knock(-b.vz); b.vz *= -0.42f }
                b.vx *= 0.97f; b.vy *= 0.97f
                // Rolling contact, plus a pull towards lying flat on the nearest face.
                b.wx += (-b.vy / HALF - b.wx) * 0.12f
                b.wy += (b.vx / HALF - b.wy) * 0.12f
                b.wz *= 0.95f
                val k = if (abs(m[6]) > abs(m[7]) && abs(m[6]) > abs(m[8])) 0 else if (abs(m[7]) > abs(m[8])) 1 else 2
                val s = if (m[6 + k] < 0) -1f else 1f
                b.wx += m[3 + k] * s * 1.6f
                b.wy -= m[k] * s * 1.6f
            }
        }
        for (i in 0 until CELLS) for (j in i + 1 until CELLS) {
            val a = bodies[i]; val b = bodies[j]
            val dx = b.x - a.x; val dy = b.y - a.y; val dz = b.z - a.z
            val d2 = dx * dx + dy * dy + dz * dz
            if (d2 >= REACH * REACH || d2 < 1e-6f) continue
            val d = sqrt(d2)
            val nx = dx / d; val ny = dy / d; val nz = dz / d
            val gap = (REACH - d) * 0.5f
            a.x -= nx * gap; a.y -= ny * gap; a.z -= nz * gap
            b.x += nx * gap; b.y += ny * gap; b.z += nz * gap
            val closing = (a.vx - b.vx) * nx + (a.vy - b.vy) * ny + (a.vz - b.vz) * nz
            if (closing > 0) {
                val push = closing * 0.72f
                a.vx -= nx * push; a.vy -= ny * push; a.vz -= nz * push
                b.vx += nx * push; b.vy += ny * push; b.vz += nz * push
                a.wx += swing(closing); a.wy += swing(closing); b.wx += swing(closing); b.wy += swing(closing)
                knock(closing)
            }
        }
    }

    private fun hops() {
        var busy = false
        for (cell in 0 until CELLS) {
            val b = bodies[cubeAt[cell]]
            val h = b.hop ?: continue
            busy = true
            h.time += STEP
            val t = ((h.time - h.delay) / h.seconds).coerceIn(0f, 1f)
            val e = t * t * (3 - 2 * t)
            b.x = h.fromX + (slotX(cell) - h.fromX) * e
            b.y = h.fromY + (slotY(cell) - h.fromY) * e
            b.z = h.fromZ + (HALF - h.fromZ) * e + h.height * 4 * t * (1 - t)
            b.rotation.setBetween(h.from, h.to, e)
            if (h.spin != 0f) b.rotation.turn(h.spin * e, h.ax, h.ay, 0f)
            if (t >= 1f) {
                b.rotation.set(h.to)
                b.vx = 0f; b.vy = 0f; b.vz = 0f; b.wx = 0f; b.wy = 0f; b.wz = 0f
                b.hop = null
            }
        }
        if (phase == Phase.SETTLING && (!busy || bodies.all { it.hop == null })) {
            phase = Phase.STILL
            onSettled()
        }
    }

    private fun snapToSlots() {
        for (cell in 0 until CELLS) bodies[cubeAt[cell]].apply {
            if (hop != null) return@apply
            x = slotX(cell); y = slotY(cell)
            // Every other cube rises so that corners clear each other on the way round.
            val alternate = (cell / GRID + cell % GRID) % 2 == 0
            z = HALF + if (alternate) 1.1f * sin(PI.toFloat() * turnTime) else 0f
        }
    }

    fun slotX(cell: Int): Float = slot(cell) { x, y, c, s -> x * c + y * s }

    fun slotY(cell: Int): Float = slot(cell) { x, y, c, s -> y * c - x * s }

    private inline fun slot(cell: Int, pick: (Float, Float, Float, Float) -> Float): Float {
        val e = turnTime * turnTime * (3 - 2 * turnTime)
        val angle = (turns - 1 + e) * (PI / 2).toFloat()
        val x = (cell % GRID - (GRID - 1) / 2f) * PITCH
        val y = ((GRID - 1) / 2f - cell / GRID) * PITCH
        return pick(x, y, cos(angle), sin(angle))
    }

    private fun knock(speed: Float) {
        if (speed < 3.5f || sinceKnock < 0.07f) return
        sinceKnock = 0f
        onKnock(max(0.15f, minOf(1f, speed / 13f)))
    }

    private fun swing(size: Float) = (random.nextFloat() * 2 - 1) * size

    private fun axis(): Pair<Float, Float> {
        val a = random.nextFloat() * 2 * PI.toFloat()
        return cos(a) to sin(a)
    }

    companion object {
        /** Distance between neighbouring slots. */
        const val PITCH = 1.12f
        private const val STEP = 1 / 120f
        private const val WALL = 1.5f * PITCH + 0.08f
        private const val REACH = 1.08f

        /** The cell showing at a screen row and column once the tray has been turned. */
        fun cellShownAt(row: Int, column: Int, turns: Int): Int {
            var r = row
            var c = column
            repeat(turns) { val old = r; r = GRID - 1 - c; c = old }
            return r * GRID + c
        }
    }
}
