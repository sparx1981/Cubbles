package com.polymorphicstudio.cubbles.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// ---- Text ----

@Composable
fun Heading(text: String, size: TextUnit, color: Color, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start, maxLines: Int = 2) {
    val style = LocalStyle.current
    BasicText(
        text, modifier,
        style = TextStyle(color = color, fontSize = size * style.displayScale, lineHeight = size * 1.15f, fontFamily = style.display, textAlign = align),
        maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun Label(
    text: String, color: Color, modifier: Modifier = Modifier, size: TextUnit = 15.sp, bold: Boolean = false,
    align: TextAlign = TextAlign.Start, maxLines: Int = Int.MAX_VALUE,
) {
    BasicText(
        text, modifier,
        style = TextStyle(
            color = color, fontSize = size, lineHeight = size * 1.35f, fontFamily = BodyFont,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold, textAlign = align,
        ),
        maxLines = maxLines, overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun Glyph(icon: ImageVector, color: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) =
    Image(icon, null, modifier.size(size), colorFilter = ColorFilter.tint(color))

// ---- Surfaces ----

/** Corners made of square steps. */
private class PixelShape(private val step: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val u = with(density) { step.toPx() }
        val w = size.width
        val h = size.height
        return Outline.Generic(
            Path().apply {
                moveTo(2 * u, 0f); lineTo(w - 2 * u, 0f); lineTo(w - 2 * u, u); lineTo(w - u, u); lineTo(w - u, 2 * u); lineTo(w, 2 * u)
                lineTo(w, h - 2 * u); lineTo(w - u, h - 2 * u); lineTo(w - u, h - u); lineTo(w - 2 * u, h - u); lineTo(w - 2 * u, h)
                lineTo(2 * u, h); lineTo(2 * u, h - u); lineTo(u, h - u); lineTo(u, h - 2 * u); lineTo(0f, h - 2 * u)
                lineTo(0f, 2 * u); lineTo(u, 2 * u); lineTo(u, u); lineTo(2 * u, u); close()
            },
        )
    }
}

fun GameStyle.shape(): Shape = when (finish) {
    Finish.PAPER -> RoundedCornerShape(18.dp)
    Finish.NEON -> CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp)
    Finish.PIXEL -> PixelShape(3.dp)
    Finish.WOOD -> RoundedCornerShape(12.dp)
    Finish.GLASS -> RoundedCornerShape(16.dp)
}

/** Fill, edge and the small material touches that make each style feel like its own thing. */
fun Modifier.surface(style: GameStyle, fill: Color, edge: Color, raised: Boolean, focused: Boolean = false): Modifier {
    val shape = style.shape()
    return drawBehind {
        val outline = shape.createOutline(size, layoutDirection, this)
        val drop = when (style.finish) {
            Finish.PIXEL -> 4.dp
            Finish.NEON -> 0.dp
            else -> 2.5.dp
        }.toPx()
        if (raised && drop > 0) {
            val below = if (style.finish == Finish.PIXEL) lerp(fill, Color.Black, 0.45f) else Color.Black.copy(alpha = if (style.dark) 0.45f else 0.20f)
            drawContext.transform.translate(0f, drop)
            drawOutline(outline, below)
            drawContext.transform.translate(0f, -drop)
        }
        drawOutline(outline, if (raised) Brush.verticalGradient(listOf(lerp(fill, Color.White, 0.10f), fill)) else Brush.verticalGradient(listOf(fill, fill)))
        when (style.finish) {
            Finish.NEON -> {
                val brush = Brush.linearGradient(listOf(edge, Color(0xFFFF4FD8)))
                drawOutline(outline, brush, alpha = 0.22f, style = Stroke(6.dp.toPx()))
                drawOutline(outline, brush, style = Stroke(1.5.dp.toPx()))
            }
            Finish.WOOD -> {
                drawOutline(outline, edge.copy(alpha = 0.7f), style = Stroke(1.dp.toPx()))
                // A row of stitches just inside the edge.
                val i = 4.dp.toPx()
                if (size.minDimension > i * 5) inset(i) {
                    drawRoundRect(
                        if (raised) Color(0x88FFE3B5) else edge.copy(alpha = 0.55f), cornerRadius = CornerRadius(8.dp.toPx()),
                        style = Stroke(1.2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                    )
                }
            }
            Finish.PIXEL -> drawOutline(outline, edge, style = Stroke(2.dp.toPx()))
            else -> drawOutline(outline, edge, style = Stroke(1.2.dp.toPx()))
        }
    }.drawWithContent {
        drawContent()
        if (focused) {
            val gap = 4.dp.toPx()
            inset(-gap) {
                drawOutline(shape.createOutline(size, layoutDirection, this), style.text, style = Stroke(3.dp.toPx()))
            }
        }
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, padding: PaddingValues = PaddingValues(14.dp), content: @Composable BoxScope.() -> Unit) {
    val style = LocalStyle.current
    Box(modifier.surface(style, style.panel, style.panelEdge, raised = false).padding(padding), content = content)
}

// ---- Buttons ----

enum class Weight { PRIMARY, SECONDARY, QUIET }

@Composable
fun GameButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, weight: Weight = Weight.SECONDARY,
    enabled: Boolean = true, active: Boolean = false, large: Boolean = false, center: Boolean = true,
) {
    val style = LocalStyle.current
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    val primary = weight == Weight.PRIMARY || active
    val fill = when {
        primary -> style.primary
        weight == Weight.SECONDARY -> style.secondary
        else -> style.panel
    }
    val ink = when {
        primary -> style.onPrimary
        weight == Weight.SECONDARY -> style.onSecondary
        else -> style.onPanel
    }.copy(alpha = if (enabled) 1f else 0.5f)
    Row(
        modifier
            .scale(if (pressed) 0.96f else if (focused) 1.03f else 1f)
            .surface(style, if (enabled) fill else lerp(fill, style.background, 0.45f), if (primary) lerp(fill, Color.Black, 0.25f) else style.panelEdge, raised = true, focused = focused)
            .clickable(source, null, enabled = enabled, role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = if (large) 56.dp else 48.dp)
            .padding(horizontal = if (large) 20.dp else 10.dp, vertical = 6.dp),
        horizontalArrangement = if (center) Arrangement.Center else Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Glyph(icon, ink, size = if (large) 26.dp else 20.dp)
            Spacer(Modifier.width(if (large) 14.dp else 6.dp))
        }
        if (large) Heading(text, 19.sp, ink, maxLines = 1) else Label(text, ink, bold = true, size = 14.sp, maxLines = 1)
    }
}

@Composable
fun RoundButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val style = LocalStyle.current
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val pressed by source.collectIsPressedAsState()
    Box(
        modifier
            .scale(if (pressed) 0.94f else 1f)
            .size(48.dp)
            .surface(style, style.panel, style.panelEdge, raised = true, focused = focused)
            .clickable(source, null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { Glyph(icon, style.onPanel) }
}

/** Title bar with a visible back button, which cars and some TVs need. */
@Composable
fun TopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val style = LocalStyle.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundButton(Icons.Back, "Back", onBack)
        Spacer(Modifier.width(14.dp))
        Heading(title, 24.sp, style.text, Modifier.semantics { heading() }, maxLines = 1)
    }
}

// ---- Settings controls ----

private fun Modifier.focusRing(source: MutableInteractionSource, shape: Shape) = composed {
    val focused by source.collectIsFocusedAsState()
    val style = LocalStyle.current
    if (!focused) this else drawWithContent {
        drawContent()
        inset(-3.dp.toPx()) { drawOutline(shape.createOutline(size, layoutDirection, this), style.onPanel, style = Stroke(3.dp.toPx())) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> Choices(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val style = LocalStyle.current
    FlowRow(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((value, name) in options) {
            val on = value == selected
            val source = remember { MutableInteractionSource() }
            val shape = style.shape()
            Row(
                Modifier
                    .focusRing(source, shape)
                    .clip(shape)
                    .background(if (on) style.primary else style.onPanel.copy(alpha = 0.08f))
                    .selectable(on, source, null, role = Role.RadioButton) { onSelect(value) }
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (on) { Glyph(Icons.Check, style.onPrimary, size = 18.dp); Spacer(Modifier.width(6.dp)) }
                Label(name, if (on) style.onPrimary else style.onPanel, bold = on, maxLines = 1)
            }
        }
    }
}

@Composable
fun Toggle(text: String, detail: String?, on: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val style = LocalStyle.current
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .focusRing(source, RoundedCornerShape(10.dp))
            .toggleable(on, source, null, enabled, Role.Switch, onChange)
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Label(text, style.onPanel, bold = true)
            if (detail != null) Label(detail, style.onPanelSoft, size = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.size(52.dp, 30.dp).clip(CircleShape)
                .background(if (on && enabled) style.primary else style.onPanel.copy(alpha = 0.28f)).padding(3.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) { Box(Modifier.size(24.dp).clip(CircleShape).background(if (on && enabled) style.onPrimary else style.panel)) }
    }
}

/**
 * A slider that works by touch and by remote: left and right adjust it, while up and down move on
 * to the next control instead of getting stuck.
 */
@Composable
fun Slider(name: String, value: Float, onChange: (Float) -> Unit, onDone: () -> Unit = {}, enabled: Boolean = true) {
    val style = LocalStyle.current
    val source = remember { MutableInteractionSource() }
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val done by rememberUpdatedState(onDone)
    val percent = (value * 100).roundToInt()
    fun nudge(by: Int) {
        change((((current * 10).roundToInt() + by) / 10f).coerceIn(0f, 1f))
        done()
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Label(name, style.onPanel, Modifier.width(92.dp), bold = true, maxLines = 1)
        Spacer(
            Modifier
                .weight(1f)
                .height(48.dp)
                .focusRing(source, RoundedCornerShape(10.dp))
                .semantics {
                    contentDescription = name
                    progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f, 9)
                    setProgress { change(it.coerceIn(0f, 1f)); done(); true }
                }
                .onKeyEvent { e ->
                    val by = when (e.key) { Key.DirectionLeft -> -1; Key.DirectionRight -> 1; else -> return@onKeyEvent false }
                    if (enabled && e.type == KeyEventType.KeyDown) nudge(by)
                    true
                }
                .focusable(enabled, source)
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    val pad = 12.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        fun set(x: Float) = change(((x - pad) / (size.width - 2 * pad)).coerceIn(0f, 1f))
                        val start = down.position
                        var sliding = false
                        while (true) {
                            val event = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            val moved = event.position - start
                            // Mostly sideways is for us; mostly up or down is the page being scrolled.
                            if (!sliding && kotlin.math.abs(moved.x) > viewConfiguration.touchSlop && kotlin.math.abs(moved.x) > kotlin.math.abs(moved.y)) sliding = true
                            if (!event.pressed) {
                                if (sliding || !event.isConsumed) { set(event.position.x); done() }
                                break
                            }
                            if (event.isConsumed && !sliding) break
                            if (sliding) { set(event.position.x); event.consume() }
                        }
                    }
                }
                .drawBehind {
                    val pad = 12.dp.toPx()
                    val y = size.height / 2
                    val x = pad + (size.width - 2 * pad) * value
                    val color = if (enabled) style.primary else style.onPanel.copy(alpha = 0.3f)
                    drawLine(style.onPanel.copy(alpha = 0.22f), Offset(pad, y), Offset(size.width - pad, y), 8.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
                    if (value > 0) drawLine(color, Offset(pad, y), Offset(x, y), 8.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
                    drawCircle(lerp(style.primary, Color.Black, 0.25f), 12.dp.toPx(), Offset(x, y))
                    drawCircle(if (enabled) color else style.panel, 10.dp.toPx(), Offset(x, y))
                },
        )
        Label("$percent%", style.onPanelSoft, Modifier.width(48.dp), align = TextAlign.End, maxLines = 1)
    }
}
