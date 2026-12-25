package com.polymorphicstudio.cubbles.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.createBitmap
import com.polymorphicstudio.cubbles.R
import com.polymorphicstudio.cubbles.cube3d.CubeSkin
import com.polymorphicstudio.cubbles.cube3d.FaceSheet
import com.polymorphicstudio.cubbles.engine.asFace
import kotlin.random.Random

/** The three looks a cube can have in one style. */
class CubeSkins(val normal: CubeSkin, val chosen: CubeSkin, val bonus: CubeSkin)

/** Paints every cube face for a style: 26 letters, a blank, a pause sign and the moods of the Cubble characters. */
fun paintSkins(context: Context, style: GameStyle): CubeSkins {
    val font = ResourcesCompat.getFont(
        context,
        when (style.finish) {
            Finish.PAPER -> R.font.fredoka_semibold
            Finish.NEON -> R.font.orbitron_bold
            Finish.PIXEL -> R.font.press_start
            Finish.WOOD -> R.font.bree_regular
            Finish.GLASS -> R.font.sora_bold
        },
    ) ?: Typeface.DEFAULT_BOLD
    fun skin(colors: CubeColors) =
        CubeSkin(paintSheet(style, colors, font), colors.shade.toArgb(), ColorUtils.blendARGB(colors.edge.toArgb(), colors.shade.toArgb(), 0.35f))
    return CubeSkins(skin(style.cube), skin(style.cubeChosen), skin(style.cubeBonus))
}

private const val CELL = 176

private fun paintSheet(style: GameStyle, colors: CubeColors, font: Typeface): Bitmap {
    val sheet = createBitmap(CELL * FaceSheet.COLUMNS, CELL * FaceSheet.COLUMNS)
    val canvas = Canvas(sheet)
    for (cell in 0 until FaceSheet.COLUMNS * FaceSheet.COLUMNS) {
        canvas.save()
        canvas.translate((cell % FaceSheet.COLUMNS * CELL).toFloat(), (cell / FaceSheet.COLUMNS * CELL).toFloat())
        canvas.clipRect(0, 0, CELL, CELL)
        paintBlank(canvas, style, colors, Random(cell))
        when (cell) {
            in 0..25 -> paintLetter(canvas, style, colors, font, 'A' + cell)
            in FaceSheet.SMILE..FaceSheet.OOPS -> paintMood(canvas, colors, cell)
            FaceSheet.PAUSE -> paintPause(canvas, colors)
        }
        canvas.restore()
    }
    return sheet
}

private fun paintBlank(canvas: Canvas, style: GameStyle, colors: CubeColors, random: Random) {
    val n = CELL.toFloat()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(0f, 0f, 0f, n, colors.top.toArgb(), colors.bottom.toArgb(), Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, n, n, paint)
    paint.shader = null
    val edge = colors.edge.toArgb()
    when (style.finish) {
        Finish.PAPER -> repeat(5) {
            // Uneven washes, as if brushed on.
            paint.color = ColorUtils.setAlphaComponent(edge, 13)
            val w = n * (0.3f + random.nextFloat() * 0.5f)
            val x = random.nextFloat() * n - w / 2
            val y = random.nextFloat() * n - w / 2
            canvas.drawOval(x, y, x + w, y + w * 0.7f, paint)
        }
        Finish.WOOD -> {
            paint.style = Paint.Style.STROKE
            val tilt = random.nextFloat() * 14 - 7
            for (i in 0..11) {
                val y = n * (i + random.nextFloat() * 0.7f) / 11.5f
                paint.strokeWidth = 1f + random.nextFloat() * 2.2f
                paint.color = ColorUtils.setAlphaComponent(edge, 26 + random.nextInt(34))
                val path = Path()
                path.moveTo(0f, y)
                path.cubicTo(n * 0.3f, y + tilt, n * 0.7f, y - tilt, n, y + random.nextFloat() * 6 - 3)
                canvas.drawPath(path, paint)
            }
        }
        Finish.PIXEL -> {
            // Stepped highlight and shadow, like an old sprite.
            val u = n / 22
            paint.isAntiAlias = false
            paint.color = 0x99FFFFFF.toInt()
            canvas.drawRect(u * 2.5f, u * 2.5f, n - u * 3.5f, u * 3.5f, paint)
            canvas.drawRect(u * 2.5f, u * 2.5f, u * 3.5f, n - u * 3.5f, paint)
            paint.color = ColorUtils.setAlphaComponent(edge, 120)
            canvas.drawRect(u * 3.5f, n - u * 3.5f, n - u * 2.5f, n - u * 2.5f, paint)
            canvas.drawRect(n - u * 3.5f, u * 3.5f, n - u * 2.5f, n - u * 2.5f, paint)
        }
        Finish.NEON -> {
            paint.style = Paint.Style.STROKE
            val frame = RectF(n * 0.12f, n * 0.12f, n * 0.88f, n * 0.88f)
            for ((width, alpha) in listOf(20f to 34, 11f to 70, 4f to 255)) {
                paint.strokeWidth = width
                paint.color = ColorUtils.setAlphaComponent(edge, alpha)
                canvas.drawRoundRect(frame, n * 0.12f, n * 0.12f, paint)
            }
        }
        Finish.GLASS -> {
            paint.shader = LinearGradient(0f, 0f, n * 0.8f, n, 0x38FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP)
            canvas.drawRoundRect(n * 0.1f, n * 0.1f, n * 0.9f, n * 0.9f, n * 0.1f, n * 0.1f, paint)
        }
    }
}

private fun paintLetter(canvas: Canvas, style: GameStyle, colors: CubeColors, font: Typeface, letter: Char) {
    val text = letter.asFace()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = font
        color = colors.letter.toArgb()
        textAlign = Paint.Align.CENTER
        textSize = CELL * if (style.finish == Finish.PIXEL) 0.60f else 0.66f * style.displayScale
    }
    val widest = CELL * 0.64f
    val width = paint.measureText(text)
    if (width > widest) paint.textSize *= widest / width
    // Centre on capital height so every letter sits on the same line.
    val bounds = android.graphics.Rect().also { paint.getTextBounds("H", 0, 1, it) }
    val y = CELL / 2f + bounds.height() / 2f
    if (style.finish == Finish.NEON) {
        paint.setShadowLayer(CELL * 0.07f, 0f, 0f, ColorUtils.setAlphaComponent(colors.edge.toArgb(), 210))
    }
    canvas.drawText(text, CELL / 2f, y, paint)
}

private fun paintPause(canvas: Canvas, colors: CubeColors) {
    val n = CELL.toFloat()
    val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.letter.toArgb() }
    for (left in listOf(0.33f, 0.56f)) canvas.drawRoundRect(n * left, n * 0.30f, n * (left + 0.11f), n * 0.70f, n * 0.03f, n * 0.03f, ink)
}

/** The Cubbles themselves: a wide-set pair of oval eyes, freckles, and a mouth that does the acting. */
private fun paintMood(canvas: Canvas, colors: CubeColors, mood: Int) {
    val n = CELL.toFloat()
    val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.letter.toArgb(); strokeCap = Paint.Cap.ROUND }
    val line = Paint(ink).apply { style = Paint.Style.STROKE; strokeWidth = n * 0.045f }
    val freckle = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ColorUtils.setAlphaComponent(colors.edge.toArgb(), 190) }
    for (side in listOf(-1, 1)) {
        val x = n / 2 + side * n * 0.19f
        when (mood) {
            FaceSheet.BLINK -> canvas.drawLine(x - n * 0.07f, n * 0.43f, x + n * 0.07f, n * 0.43f, line)
            FaceSheet.JOY -> canvas.drawArc(x - n * 0.08f, n * 0.36f, x + n * 0.08f, n * 0.52f, 200f, 140f, false, line)
            else -> {
                canvas.drawOval(x - n * 0.065f, n * 0.31f, x + n * 0.065f, n * 0.51f, ink)
                canvas.drawCircle(x + n * 0.02f, n * 0.365f, n * 0.024f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.top.toArgb() })
            }
        }
        for (i in 0..2) canvas.drawCircle(x + side * n * (0.08f + 0.035f * (i % 2)), n * (0.575f + 0.03f * i), n * 0.013f, freckle)
    }
    when (mood) {
        FaceSheet.JOY -> {
            val mouth = Path().apply {
                moveTo(n * 0.38f, n * 0.60f)
                lineTo(n * 0.62f, n * 0.60f)
                cubicTo(n * 0.62f, n * 0.80f, n * 0.38f, n * 0.80f, n * 0.38f, n * 0.60f)
                close()
            }
            canvas.drawPath(mouth, ink)
        }
        FaceSheet.OOPS -> canvas.drawCircle(n / 2, n * 0.68f, n * 0.055f, ink)
        else -> canvas.drawArc(n * 0.39f, n * 0.54f, n * 0.61f, n * 0.72f, 25f, 130f, false, line)
    }
}
