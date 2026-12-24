package com.polymorphicstudio.cubbles.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** The scenery behind every screen, drawn in code so it fits any shape of display. */
@Composable
fun Backdrop(style: GameStyle, modifier: Modifier = Modifier) {
    Spacer(
        modifier.drawWithCache {
            val paint: DrawScope.() -> Unit = when (style.finish) {
                Finish.PAPER -> paper(style, size)
                Finish.NEON -> neon(style, size)
                Finish.PIXEL -> pixel(style, size, 6.dp.toPx())
                Finish.WOOD -> wood(style, size, 150.dp.toPx())
                Finish.GLASS -> glass(style, size, 64.dp.toPx())
            }
            onDrawBehind(paint)
        },
    )
}

private fun blob(center: Offset, radius: Float, random: Random): Path {
    val points = 9
    val spots = List(points) { i ->
        val a = 2 * PI.toFloat() * i / points
        val r = radius * (0.78f + random.nextFloat() * 0.4f)
        Offset(center.x + r * cos(a), center.y + r * sin(a))
    }
    fun mid(i: Int) = (spots[i % points] + spots[(i + 1) % points]) / 2f
    return Path().apply {
        moveTo(mid(0).x, mid(0).y)
        for (i in 1..points) quadraticTo(spots[i % points].x, spots[i % points].y, mid(i).x, mid(i).y)
        close()
    }
}

private fun paper(style: GameStyle, size: Size): DrawScope.() -> Unit {
    val random = Random(4)
    val m = size.minDimension
    val washes = listOf(
        Triple(Offset(0f, 0f), 0.62f, Color(0xFFBFD6BD)),
        Triple(Offset(size.width, size.height * 0.06f), 0.46f, Color(0xFFF3C0B2)),
        Triple(Offset(size.width * 1.02f, size.height * 0.60f), 0.40f, Color(0xFFBBD7E4)),
        Triple(Offset(0f, size.height * 0.66f), 0.36f, Color(0xFFF8D79C)),
        Triple(Offset(size.width * 0.84f, size.height * 1.02f), 0.52f, Color(0xFFF3BFB0)),
        Triple(Offset(size.width * 0.12f, size.height * 1.04f), 0.40f, Color(0xFFC3DABF)),
    ).flatMap { (at, r, color) ->
        // Layered see-through shapes pool at the edges the way wet paint does.
        List(3) { blob(at, m * r * (1f - 0.09f * it), random) to color }
    }
    val flecks = List(150) { Triple(Offset(random.nextFloat() * size.width, random.nextFloat() * size.height), random.nextFloat(), random.nextBoolean()) }
    return {
        drawRect(Brush.verticalGradient(listOf(style.background, style.backgroundEnd)))
        for ((path, color) in washes) {
            drawPath(path, color.copy(alpha = 0.26f))
            drawPath(path, color.copy(alpha = 0.30f), style = Stroke(1.2.dp.toPx()))
        }
        for ((at, r, light) in flecks) drawCircle(if (light) Color(0x66FFFFFF) else Color(0x146B4A2A), (0.5f + r).dp.toPx(), at)
    }
}

private fun neon(style: GameStyle, size: Size): DrawScope.() -> Unit {
    val random = Random(9)
    val horizon = size.height * 0.66f
    val stars = List(70) { Triple(Offset(random.nextFloat() * size.width, random.nextFloat() * horizon * 0.95f), random.nextFloat(), random.nextInt(3)) }
    val cyan = Color(0xFF39D5F2)
    val pink = Color(0xFFFF4FD8)
    return {
        drawRect(Brush.verticalGradient(listOf(style.background, Color(0xFF1A0C3A), style.backgroundEnd), endY = horizon))
        for ((at, r, hue) in stars) drawCircle(listOf(Color.White, cyan, pink)[hue].copy(alpha = 0.25f + 0.5f * r), (0.5f + r).dp.toPx(), at)
        drawRect(
            Brush.radialGradient(listOf(pink.copy(alpha = 0.34f), Color.Transparent), Offset(size.width / 2, horizon), size.maxDimension * 0.55f),
        )
        drawRect(Color(0xFF0D0826), Offset(0f, horizon), Size(size.width, size.height - horizon))
        val lines = Brush.verticalGradient(listOf(cyan.copy(alpha = 0.55f), pink.copy(alpha = 0.22f)), horizon, size.height)
        for (i in 0..11) {
            val y = horizon + (size.height - horizon) * (i / 11f).pow(2.1f)
            drawLine(lines, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        for (i in -14..14) {
            drawLine(
                lines, Offset(size.width / 2 + i * size.width * 0.045f, horizon),
                Offset(size.width / 2 + i * size.width * 0.21f, size.height), 1.dp.toPx(),
            )
        }
        drawLine(Brush.horizontalGradient(listOf(Color.Transparent, cyan, pink, Color.Transparent)), Offset(0f, horizon), Offset(size.width, horizon), 2.dp.toPx())
    }
}

private fun pixel(style: GameStyle, size: Size, u: Float): DrawScope.() -> Unit {
    val random = Random(2)
    val bands = 12
    val stars = List(26) { Triple(random.nextInt((size.width / u).toInt() + 1), random.nextInt((size.height * 0.6f / u).toInt() + 1), random.nextInt(4)) }
    // Two ranges of stepped hills along the bottom.
    val hills = List(2) { layer ->
        var h = size.height * (0.15f - 0.06f * layer) / u
        List((size.width / u / 3).toInt() + 2) {
            h = (h + random.nextInt(-2, 3)).coerceIn(size.height * 0.03f / u, size.height * 0.2f / u)
            h
        }
    }
    return {
        for (i in 0 until bands) {
            drawRect(lerp(style.background, style.backgroundEnd, i / (bands - 1f)), Offset(0f, size.height * i / bands), Size(size.width, size.height / bands + 1))
        }
        for ((x, y, kind) in stars) {
            val color = if (kind == 0) Color(0xFFFFD766) else Color(0xFFB9B5FF)
            val at = Offset(x * u, y * u)
            drawRect(color, at, Size(u / 2, u / 2))
            if (kind == 0) for (d in listOf(Offset(-1f, 0f), Offset(1f, 0f), Offset(0f, -1f), Offset(0f, 1f))) {
                drawRect(color.copy(alpha = 0.6f), at + d * (u / 2), Size(u / 2, u / 2))
            }
        }
        hills.forEachIndexed { layer, steps ->
            val color = if (layer == 0) Color(0xFF472A8C) else Color(0xFF38227A)
            steps.forEachIndexed { i, h -> drawRect(color, Offset(i * u * 3, size.height - h.toInt() * u), Size(u * 3 + 1, h.toInt() * u + 1)) }
        }
    }
}

private fun wood(style: GameStyle, size: Size, plank: Float): DrawScope.() -> Unit {
    val random = Random(6)
    val count = (size.width / plank).toInt() + 1
    val boards = List(count) { b ->
        val left = b * plank
        lerp(style.background, style.backgroundEnd, random.nextFloat() * 0.75f) to List(11) { i ->
            val x = left + plank * (i + random.nextFloat() * 0.8f) / 11f
            val bend = plank * (0.02f + random.nextFloat() * 0.07f)
            Path().apply {
                moveTo(x, 0f)
                cubicTo(x + bend, size.height * 0.3f, x - bend, size.height * 0.65f, x + bend * 0.4f, size.height)
            } to 0.05f + random.nextFloat() * 0.13f
        }
    }
    return {
        boards.forEachIndexed { b, (color, grain) ->
            val left = b * plank
            drawRect(color, Offset(left, 0f), Size(plank + 1, size.height))
            for ((path, alpha) in grain) drawPath(path, Color(0xFF6B3F1D).copy(alpha = alpha), style = Stroke(1.4.dp.toPx()))
            drawLine(Color(0x55472610), Offset(left, 0f), Offset(left, size.height), 2.dp.toPx())
            drawLine(Color(0x33FFF3DA), Offset(left + 2.dp.toPx(), 0f), Offset(left + 2.dp.toPx(), size.height), 1.dp.toPx())
        }
        drawRect(Brush.radialGradient(listOf(Color(0x40FFF1D0), Color.Transparent, Color(0x33512C12)), Offset(size.width * 0.35f, size.height * 0.2f), size.maxDimension * 0.95f))
    }
}

private fun glass(style: GameStyle, size: Size, tile: Float): DrawScope.() -> Unit {
    val random = Random(12)
    val tiles = List(9) { Triple(Offset(random.nextFloat() * size.width - tile / 2, random.nextFloat() * size.height - tile / 2), tile * (0.5f + random.nextFloat()), random.nextFloat()) }
    return {
        drawRect(Brush.verticalGradient(listOf(style.background, style.backgroundEnd)))
        drawRect(Brush.radialGradient(listOf(Color(0x3045DDA0), Color.Transparent), Offset(size.width, 0f), size.maxDimension * 0.6f))
        drawRect(Brush.radialGradient(listOf(Color(0x1FFF6B7B), Color.Transparent), Offset(0f, size.height), size.maxDimension * 0.5f))
        for ((at, side, a) in tiles) {
            drawRoundRect(Color.White.copy(alpha = 0.012f + a * 0.02f), at, Size(side, side), CornerRadius(side * 0.2f))
            drawRoundRect(Color.White.copy(alpha = 0.03f + a * 0.04f), at, Size(side, side), CornerRadius(side * 0.2f), style = Stroke(1.dp.toPx()))
        }
    }
}
