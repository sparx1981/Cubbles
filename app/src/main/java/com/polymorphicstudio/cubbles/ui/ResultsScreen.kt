package com.polymorphicstudio.cubbles.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polymorphicstudio.cubbles.AppModel
import com.polymorphicstudio.cubbles.Result
import com.polymorphicstudio.cubbles.Screen
import com.polymorphicstudio.cubbles.engine.Mode
import com.polymorphicstudio.cubbles.engine.basePoints
import kotlin.random.Random

@Composable
fun ResultsScreen(model: AppModel, result: Result, space: Space) {
    val style = LocalStyle.current
    val again = remember { FocusRequester() }
    FocusOn(again, Unit)
    val solo = result.mode == Mode.SOLO
    val levelUp = result.after.level > result.before.level

    val summary: @Composable ColumnScope.() -> Unit = {
        Heading(if (solo) "Time's up!" else "Practice over", 30.sp, style.text, Modifier.fillMaxWidth(), TextAlign.Center)
        if (!space.short) Cubbles(model.skins, model.animate, happy = result.found.isNotEmpty(), Modifier.fillMaxWidth().height(88.dp))
        Panel(Modifier.widthIn(max = 420.dp).fillMaxWidth()) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Label(if (result.newBest) "New best score!" else "Your score", if (result.newBest) style.figure else style.onPanelSoft, bold = result.newBest)
                Heading(result.score.toString(), 52.sp, style.figure, maxLines = 1)
                if (solo) {
                    if (!result.newBest) Label("Best for ${lengthText(result.seconds)}: ${result.best}", style.onPanelSoft, size = 14.sp)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Label(if (levelUp) "Level up!" else "Level ${result.after.level}", style.onPanel, bold = true, size = 14.sp)
                        Label("${result.after.into} / ${result.after.needed} XP", style.onPanelSoft, size = 14.sp)
                    }
                    Spacer(Modifier.height(4.dp))
                    LevelBar(if (levelUp) 0f else result.before.fraction, result.after.fraction, model.animate)
                }
            }
        }
    }
    val buttons: @Composable () -> Unit = {
        GameButton("Play again", { model.click(); model.play(result.mode) }, Modifier.fillMaxWidth().focusRequester(again), Icons.Restart, Weight.PRIMARY, large = true)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameButton("Home", { model.click(); model.home() }, Modifier.weight(1f), Icons.Home, Weight.QUIET)
            if (solo) GameButton("Best scores", { model.click(); model.open(Screen.SCORES) }, Modifier.weight(1f), Icons.Trophy, Weight.QUIET)
        }
    }

    if (result.newBest || levelUp) Confetti(model.animate, Modifier.fillMaxSize())
    if (space.wide) {
        Row(Modifier.fillMaxSize(), Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally)) {
            Column(
                Modifier.weight(1f).widthIn(max = 460.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(4.dp),
                Arrangement.spacedBy(10.dp, Alignment.CenterVertically), Alignment.CenterHorizontally,
            ) { summary(); buttons() }
            WordLists(result, Modifier.weight(1f).widthIn(max = 520.dp).fillMaxHeight())
        }
    } else {
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
            summary()
            WordLists(result, Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth())
            Column(Modifier.widthIn(max = 560.dp), Arrangement.spacedBy(10.dp)) { buttons() }
        }
    }
}

@Composable
private fun LevelBar(from: Float, to: Float, animate: Boolean) {
    val style = LocalStyle.current
    val fill = remember { Animatable(if (animate) from else to) }
    LaunchedEffect(to) { fill.animateTo(to, tween(1100, 300)) }
    Canvas(Modifier.fillMaxWidth().height(12.dp)) {
        val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
        drawRoundRect(style.onPanel.copy(alpha = 0.16f), cornerRadius = r)
        drawRoundRect(style.primary, size = Size(maxOf(size.height, size.width * fill.value), size.height), cornerRadius = r)
    }
}

@Composable
private fun WordLists(result: Result, modifier: Modifier) {
    val style = LocalStyle.current
    var missed by remember { mutableStateOf(false) }
    Panel(modifier, PaddingValues(12.dp)) {
        Column {
            Choices(listOf(false to "Found (${result.found.size})", true to "Missed (${result.missed.size})"), missed, { missed = it })
            Spacer(Modifier.height(8.dp))
            val rows = if (missed) result.missed.map { it to basePoints(it.length) } else result.found.map { it.word to it.points }
            if (rows.isEmpty()) {
                Label(if (missed) "Nothing missed. Every everyday word is yours." else "No words this time. Have a look at what was hiding under Missed.", style.onPanelSoft)
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                items(rows) { (word, points) ->
                    Row(
                        // Focusable so a remote can scroll the list.
                        Modifier.fillMaxWidth().focusable().padding(vertical = 5.dp, horizontal = 4.dp),
                        Arrangement.SpaceBetween, Alignment.CenterVertically,
                    ) {
                        Label(word, style.onPanel, size = 16.sp)
                        Label("+$points", style.figure, size = 16.sp, bold = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun Confetti(animate: Boolean, modifier: Modifier) {
    if (!animate) return
    val style = LocalStyle.current
    val time = remember { Animatable(0f) }
    LaunchedEffect(Unit) { time.animateTo(1f, tween(3600)) }
    val pieces = remember(style) {
        val random = Random(8)
        val colors = listOf(style.primary, style.glow, style.timer, style.figure, Color.White)
        List(70) { Piece(random.nextFloat(), random.nextFloat() * 0.45f, 0.5f + random.nextFloat() * 0.6f, random.nextFloat() * 720 - 360, colors[it % colors.size]) }
    }
    Canvas(modifier) {
        val t = time.value
        for (p in pieces) {
            val fall = (t - p.delay) / p.speed
            if (fall !in 0f..1f) continue
            val at = Offset(size.width * p.x + 24.dp.toPx() * kotlin.math.sin(fall * 9 + p.x * 20), size.height * (fall * 1.1f - 0.05f))
            rotate(p.spin * fall, at) { drawRect(p.color.copy(alpha = 1 - fall * fall), at, Size(7.dp.toPx(), 11.dp.toPx())) }
        }
    }
}

private class Piece(val x: Float, val delay: Float, val speed: Float, val spin: Float, val color: Color)
