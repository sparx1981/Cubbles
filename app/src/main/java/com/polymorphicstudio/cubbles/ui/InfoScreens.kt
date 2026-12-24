package com.polymorphicstudio.cubbles.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polymorphicstudio.cubbles.AppModel
import com.polymorphicstudio.cubbles.data.Settings
import com.polymorphicstudio.cubbles.engine.basePoints
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
private fun Page(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp)) {
        TopBar(title, onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), Arrangement.spacedBy(12.dp)) { content() }
        }
    }
}

@Composable
fun ScoresScreen(model: AppModel) {
    val style = LocalStyle.current
    var seconds by remember { mutableStateOf(model.settings.roundSeconds) }
    Page("Best scores", model::back) {
        Panel(Modifier.fillMaxWidth()) {
            Choices(Settings.ROUND_LENGTHS.map { it to if (it % 60 == 0) "${it / 60} min" else "$it sec" }, seconds, { seconds = it })
        }
        Panel(Modifier.fillMaxWidth()) {
            val scores = remember(seconds) { model.scores(seconds) }
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                if (scores.isEmpty()) Label("No scores yet. Finish a ${lengthText(seconds)} solo round to set one.", style.onPanelSoft)
                scores.forEachIndexed { i, s ->
                    Row(Modifier.fillMaxWidth().focusable(), verticalAlignment = Alignment.CenterVertically) {
                        Heading("${i + 1}", 18.sp, style.onPanelSoft, Modifier.width(34.dp))
                        Column(Modifier.weight(1f)) {
                            Label("${s.words} words, longest ${s.longest}", style.onPanel)
                            Label(DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(s.at)), style.onPanelSoft, size = 13.sp)
                        }
                        Heading("${s.score}", 22.sp, style.figure, align = TextAlign.End)
                    }
                }
            }
        }
    }
}

@Composable
fun HelpScreen(model: AppModel, tv: Boolean) {
    val style = LocalStyle.current
    @Composable
    fun part(title: String, vararg lines: String) = Panel(Modifier.fillMaxWidth().focusable()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Heading(title, 19.sp, style.onPanel)
            for (l in lines) Label(l, style.onPanel)
        }
    }
    Page("How to play", model::back) {
        part(
            "Find words",
            "Roll sixteen letter cubes, then link touching letters in any direction, corners included, to spell words.",
            "Use each cube once per word. Words need three letters or more.",
        )
        part(
            "Three extras",
            "Glowing cube: use it in a word for double points. The glow then jumps somewhere else.",
            "Streaks: find words within 8 seconds of each other. Three in a row scores ×2, and six in a row ×3.",
            "Re-roll: once a round, pick one cube and roll it for a new letter.",
        )
        part("Points", (3..8).joinToString("   ") { "$it letters: ${basePoints(it)}" })
        part(
            "Controls",
            if (tv) "Move with the arrows and press OK on each letter. Press OK on the last letter again, or Play/Pause, to enter the word. Back clears it."
            else "Swipe through the letters and lift your finger. Or tap them one at a time, then tap the last one again.",
            "Turn spins the tray, which often makes new words jump out.",
        )
        part("Practice", "No clock and no scores. Ask for a hint, then ask again to see the whole word.")
    }
}

@Composable
fun AboutScreen(model: AppModel) {
    val style = LocalStyle.current
    val context = LocalContext.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
    val names = remember { context.assets.list("")!!.filter { it.endsWith(".txt") && it != "words.txt" }.sorted() }
    var open by remember { mutableStateOf<String?>(null) }
    Page("About", model::back) {
        Panel(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Heading("Cubbles", 22.sp, style.onPanel)
                Label("Made by Polymorphic Studio", style.onPanel, bold = true)
                Label("Version $version", style.onPanelSoft)
                Label("Scores and settings stay on this device. Cubbles collects nothing about you.", style.onPanelSoft)
                Label("Music and sound effects made with ElevenLabs.", style.onPanelSoft)
            }
        }
        for (name in names) {
            GameButton(name.removeSuffix(".txt").replace('-', ' '), { open = if (open == name) null else name }, Modifier.fillMaxWidth(), weight = Weight.QUIET)
            if (open == name) Panel(Modifier.fillMaxWidth()) {
                val text by produceState("", name) { value = withContext(Dispatchers.IO) { context.assets.open(name).bufferedReader().readText() } }
                // Paragraph by paragraph, so that a remote can move down through it.
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (part in text.trim().split("\n\n")) Label(part, style.onPanel, Modifier.focusable(), size = 12.sp)
                }
            }
        }
    }
}
