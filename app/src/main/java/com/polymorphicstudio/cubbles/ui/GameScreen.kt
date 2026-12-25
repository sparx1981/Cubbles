package com.polymorphicstudio.cubbles.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polymorphicstudio.cubbles.AppModel
import com.polymorphicstudio.cubbles.GameController
import com.polymorphicstudio.cubbles.Phase
import com.polymorphicstudio.cubbles.Screen
import com.polymorphicstudio.cubbles.Tone
import com.polymorphicstudio.cubbles.engine.Mode

/** Back first drops a half-made word, then pauses, and only then leaves. */
fun GameController.onBack(leave: () -> Unit) = when {
    phase == Phase.PLAYING && (path.isNotEmpty() || picking) -> clear()
    phase == Phase.PLAYING -> pause()
    else -> leave()
}

@Composable
fun GameScreen(model: AppModel, game: GameController, space: Space, canShake: Boolean) {
    LaunchedEffect(game) {
        var last = withFrameNanos { it }
        while (true) withFrameNanos { now ->
            game.onFrame((now - last) / 1e9f)
            last = now
        }
    }
    val tray = remember { FocusRequester() }
    val action = remember { FocusRequester() }
    val buttons = remember { FocusRequester() }
    val phase = game.phase
    val stage = if (phase == Phase.PLAYING || phase == Phase.PAUSED) phase else Phase.READY
    FocusOn(if (phase == Phase.PLAYING) tray else action, stage)

    val middle: @Composable (Modifier) -> Unit = { m ->
        when (phase) {
            Phase.READY, Phase.SHAKING, Phase.ROLLING -> ReadyPanel(model, game, canShake, action, m)
            Phase.PLAYING -> FoundPanel(game, m)
            Phase.PAUSED -> PausePanel(model, game, action, compact = space.height < 700.dp, m)
        }
    }

    if (space.wide) {
        // The tray takes the full height, unless that would squeeze the panels beside it.
        val gap = 20.dp
        val panels = if (space.short) 300.dp else 360.dp
        val side = minOf(space.height, space.width - gap - panels)
        Row(Modifier.fillMaxSize(), Arrangement.spacedBy(gap, Alignment.CenterHorizontally), Alignment.CenterVertically) {
            TrayView(game, model.skins, tray, buttons.takeIf { phase == Phase.PLAYING }, Modifier.size(side))
            Column(Modifier.weight(1f, fill = false).widthIn(max = 460.dp).fillMaxHeight(), Arrangement.spacedBy(if (space.short) 8.dp else 12.dp)) {
                HudPanel(game, if (space.short) 64.dp else 92.dp, onLeave = { game.onBack(model::back) })
                if (phase != Phase.PAUSED) WordBar(game, if (space.short) 40.dp else 52.dp)
                middle(Modifier.weight(1f).fillMaxWidth())
                if (phase == Phase.PLAYING) Actions(game, buttons)
            }
        }
    } else {
        val snug = space.height < 700.dp
        Column(Modifier.fillMaxSize(), Arrangement.spacedBy(if (snug) 8.dp else 12.dp), Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 620.dp).fillMaxWidth()) {
                HudPanel(game, if (snug) 62.dp else 88.dp, onLeave = { game.onBack(model::back) })
            }
            // Always leaves room for the list, even on short phones and nearly square foldables.
            TrayView(game, model.skins, tray, null, Modifier.widthIn(max = minOf(620.dp, space.height - if (snug) 312.dp else 370.dp)).fillMaxWidth().aspectRatio(1f))
            Column(Modifier.widthIn(max = 620.dp).weight(1f), Arrangement.spacedBy(if (snug) 8.dp else 10.dp)) {
                if (phase != Phase.PAUSED) WordBar(game, if (snug) 42.dp else 50.dp)
                middle(Modifier.weight(1f).fillMaxWidth())
                if (phase == Phase.PLAYING) Actions(game, buttons)
            }
        }
    }
}

@Composable
private fun HudPanel(game: GameController, dial: Dp, onLeave: () -> Unit) {
    val style = LocalStyle.current
    val hud = game.hud
    val solo = game.mode == Mode.SOLO
    val small = dial < 80.dp
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        val playing = game.phase == Phase.PLAYING
        RoundButton(if (playing) Icons.Pause else Icons.Back, if (playing) "Pause" else "Back", onLeave)
        Panel(Modifier.weight(1f), PaddingValues(horizontal = 14.dp, vertical = if (small) 2.dp else 6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Figure("Score", hud.score.toString(), Modifier.weight(1f))
                if (solo) Dial(game, dial) else Glyph(Icons.Practice, style.timer, Modifier.padding(horizontal = 10.dp, vertical = (dial - 36.dp) / 2), 36.dp)
                Figure("Words", hud.found.size.toString(), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Figure(name: String, value: String, modifier: Modifier) {
    val style = LocalStyle.current
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Label(name, style.onPanelSoft, size = 13.sp, maxLines = 1)
        Heading(value, 25.sp, style.figure, maxLines = 1)
    }
}

@Composable
private fun Dial(game: GameController, size: Dp) {
    val style = LocalStyle.current
    val left = game.hud.secondsLeft
    val hurry = game.phase == Phase.PLAYING && left <= 10
    Box(Modifier.size(size).semantics { contentDescription = "$left seconds left" }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            game.frame // Sweep smoothly rather than once a second.
            val w = 6.dp.toPx()
            val area = Size(this.size.width - w, this.size.height - w)
            drawArc(style.onPanel.copy(alpha = 0.14f), 0f, 360f, false, Offset(w / 2, w / 2), area, style = Stroke(w))
            drawArc(if (hurry) style.warning else style.timer, -90f, 360f * game.timeFraction, false, Offset(w / 2, w / 2), area, style = Stroke(w, cap = StrokeCap.Round))
        }
        Heading("%d:%02d".format(left / 60, left % 60), if (size < 80.dp) 17.sp else 21.sp, if (hurry) style.warning else style.onPanel, maxLines = 1)
    }
}

/** Shows the word being traced, or what just happened, with the streak running down beneath. */
@Composable
private fun WordBar(game: GameController, height: Dp) {
    val style = LocalStyle.current
    val notice = game.notice
    val word = game.word
    val (text, color) = when {
        game.phase != Phase.PLAYING -> (if (game.mode == Mode.SOLO) "Solo round" else "Practice") to style.onPanel
        game.picking -> "Pick a cube to re-roll" to style.onPanel
        word.isNotEmpty() -> word to style.onPanel
        notice != null -> notice.text to when (notice.tone) {
            Tone.GOOD, Tone.GREAT -> style.figure
            Tone.BAD -> style.warning
            Tone.PLAIN -> style.onPanel
        }
        else -> "Swipe or tap letters" to style.onPanelSoft
    }
    Panel(Modifier.fillMaxWidth().height(height), PaddingValues(horizontal = 12.dp)) {
        Heading(
            text, if (text.length > 24) 15.sp else 20.sp, color,
            Modifier.align(Alignment.Center).semantics { if (word.isEmpty()) liveRegion = LiveRegionMode.Polite },
            TextAlign.Center, maxLines = 1,
        )
        if (game.mode == Mode.SOLO && game.phase == Phase.PLAYING) {
            if (game.hud.multiplier > 1) Heading("×${game.hud.multiplier}", 18.sp, style.figure, Modifier.align(Alignment.CenterEnd))
            Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(4.dp).padding(bottom = 1.dp)) {
                game.frame
                drawRect(style.figure, size = Size(size.width * game.streakFraction, size.height))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoundPanel(game: GameController, modifier: Modifier) {
    val style = LocalStyle.current
    val hud = game.hud
    Panel(modifier, PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
        Column {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Label("Found words", style.onPanel, bold = true)
                if (game.mode == Mode.PRACTICE) Label("${hud.wordsLeft} to go", style.onPanelSoft, size = 13.sp)
            }
            Spacer(Modifier.height(6.dp))
            if (hud.found.isEmpty()) {
                Label("Three letters or more. Use the glowing cube for double points.", style.onPanelSoft, size = 14.sp)
            } else {
                // Newest first, and back at the top each time one is added.
                key(hud.found.size) {
                    FlowRow(
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) { for (f in hud.found) Label(f.word, style.onPanel, size = 15.sp, bold = f === hud.found.first()) }
                }
            }
        }
    }
}

@Composable
private fun Actions(game: GameController, first: FocusRequester) {
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        val m = Modifier.weight(1f)
        GameButton("Turn", game::turn, m.focusRequester(first), Icons.Turn, Weight.QUIET)
        if (game.mode == Mode.SOLO) {
            GameButton(if (game.hud.rerollUsed) "Used" else "Re-roll", game::toggleReroll, m, Icons.Reroll, Weight.QUIET, enabled = !game.hud.rerollUsed, active = game.picking)
            GameButton("Clear", game::clear, m, Icons.Close, Weight.QUIET)
        } else {
            GameButton("Re-roll", game::toggleReroll, m, Icons.Reroll, Weight.QUIET, active = game.picking)
            GameButton("Hint", game::hint, m, Icons.Hint, Weight.QUIET)
        }
    }
}

@Composable
private fun ReadyPanel(model: AppModel, game: GameController, canShake: Boolean, focus: FocusRequester, modifier: Modifier) {
    val style = LocalStyle.current
    val shake = canShake && model.settings.shakeToStart
    Column(modifier, Arrangement.spacedBy(10.dp)) {
        Panel(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
                when (game.phase) {
                    Phase.SHAKING -> Heading("Keep shaking…", 22.sp, style.onPanel, align = TextAlign.Center)
                    Phase.ROLLING -> Heading("Rolling…", 22.sp, style.onPanel, align = TextAlign.Center)
                    else -> {
                        Heading(if (shake) "Shake your device to roll" else "Ready to roll?", 22.sp, style.onPanel, align = TextAlign.Center)
                        Label(
                            when {
                                game.mode == Mode.PRACTICE -> "No clock, and hints whenever you like."
                                else -> "${lengthText(game.lengthSeconds)} on the clock. Quick finds build a streak."
                            },
                            style.onPanelSoft, align = TextAlign.Center,
                        )
                    }
                }
            }
        }
        GameButton(if (shake) "Or press Start" else "Start", game::start, Modifier.fillMaxWidth().focusRequester(focus), Icons.Play, Weight.PRIMARY, enabled = game.phase == Phase.READY, large = true)
    }
}

fun lengthText(seconds: Int): String = when {
    seconds < 60 || seconds % 60 != 0 -> "$seconds seconds"
    seconds == 60 -> "1 minute"
    else -> "${seconds / 60} minutes"
}

@Composable
private fun PausePanel(model: AppModel, game: GameController, focus: FocusRequester, compact: Boolean, modifier: Modifier) {
    val style = LocalStyle.current
    Column(modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(if (compact) 6.dp else 10.dp, Alignment.CenterVertically)) {
        Panel(Modifier.fillMaxWidth(), PaddingValues(horizontal = 12.dp, vertical = if (compact) 4.dp else 8.dp)) {
            Label("No peeking! Letters are hidden while you're paused, to keep the game fair.", style.onPanel, Modifier.fillMaxWidth(), size = 13.sp, align = TextAlign.Center)
        }
        GameButton("Carry on", game::unpause, Modifier.fillMaxWidth().focusRequester(focus), Icons.Play, Weight.PRIMARY, large = !compact)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GameButton("Settings", { model.click(); model.open(Screen.SETTINGS) }, Modifier.weight(1f), Icons.Settings, Weight.QUIET)
            GameButton("End round", game::finish, Modifier.weight(1f), Icons.Check, Weight.QUIET)
        }
        GameButton("Save and leave", model::back, Modifier.fillMaxWidth(), Icons.Home, Weight.QUIET)
    }
}
