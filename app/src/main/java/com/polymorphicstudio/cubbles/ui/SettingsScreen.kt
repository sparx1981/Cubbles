package com.polymorphicstudio.cubbles.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polymorphicstudio.cubbles.AppModel
import com.polymorphicstudio.cubbles.Screen
import com.polymorphicstudio.cubbles.data.MusicChoice
import com.polymorphicstudio.cubbles.data.Settings
import com.polymorphicstudio.cubbles.engine.Spelling

@Composable
fun SettingsScreen(model: AppModel, space: Space, canShake: Boolean) {
    val s = model.settings
    val change = model::change
    val first = remember { FocusRequester() }
    FocusOn(first, Unit)
    var confirm by remember { mutableStateOf(false) }

    val look: @Composable () -> Unit = {
        Section("Style") { StylePicker(s.style, { model.click(); change(s.copy(style = it)) }, Modifier.focusRequester(first)) }
    }
    val sound: @Composable () -> Unit = {
        Section("Music and sound") {
            Choices(
                listOf<Pair<MusicChoice, String>>(MusicChoice.MatchStyle to "Match the style", MusicChoice.None to "None") +
                    GameStyle.entries.map { MusicChoice.Tune(it) to it.tuneName },
                s.music, { change(s.copy(music = it)) },
            )
            Slider("Music", s.musicVolume, { change(model.settings.copy(musicVolume = it)) }, enabled = s.music != MusicChoice.None)
            Slider("Sounds", s.soundVolume, { change(model.settings.copy(soundVolume = it)) }, onDone = model::testSound)
        }
    }
    val touch: @Composable () -> Unit = {
        Section("Vibration") {
            if (!model.haptics.available) {
                Label("This device can't vibrate.", LocalStyle.current.onPanelSoft)
            } else {
                Toggle("Vibration", "Feel cubes knock, words land and time run out", s.haptics, { change(s.copy(haptics = it)) })
                Slider("Strength", s.hapticStrength, { change(model.settings.copy(hapticStrength = it)) }, onDone = model::testHaptics, enabled = s.haptics)
                GameButton("Test vibration", model::testHaptics, enabled = s.haptics)
            }
        }
    }
    val shake: @Composable () -> Unit = {
        Section("Shake to start") {
            if (!canShake) {
                Label("This device has no motion sensor, so use the Start button to roll.", LocalStyle.current.onPanelSoft)
            } else {
                Toggle("Shake to start", "Shake to roll the cubes. The Start button always works too.", s.shakeToStart, { change(s.copy(shakeToStart = it)) })
                Slider("Sensitivity", s.shakeSensitivity, { change(model.settings.copy(shakeSensitivity = it)) }, enabled = s.shakeToStart)
            }
        }
    }
    val rules: @Composable () -> Unit = {
        Section("Rounds") {
            if (model.game != null) Label("Changes here start with your next round.", LocalStyle.current.onPanelSoft, size = 13.sp)
            Label("Solo round length", LocalStyle.current.onPanel, bold = true)
            Choices(Settings.ROUND_LENGTHS.map { it to if (it % 60 == 0) "${it / 60} min" else "$it sec" }, s.roundSeconds, { change(s.copy(roundSeconds = it)) })
            Label("Spelling", LocalStyle.current.onPanel, bold = true)
            Choices(listOf(Spelling.BOTH to "UK and US", Spelling.UK to "UK only", Spelling.US to "US only"), s.spelling, { change(s.copy(spelling = it)) })
        }
    }
    val rest: @Composable () -> Unit = {
        Section("Everything else") {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                GameButton("Reset to defaults", { confirm = true }, Modifier.weight(1f), Icons.Restart)
                GameButton("About", { model.click(); model.open(Screen.ABOUT) }, Modifier.weight(1f), Icons.Help)
            }
            if (confirm) {
                Label("Put every setting back to how it started? Your scores and level stay.", LocalStyle.current.onPanel)
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                    GameButton("Reset", { model.resetSettings(); confirm = false }, Modifier.weight(1f), weight = Weight.PRIMARY)
                    GameButton("Keep mine", { confirm = false }, Modifier.weight(1f))
                }
            }
        }
    }

    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp)) {
        TopBar("Settings", model::back)
        if (space.wide && space.width > 720.dp) {
            Row(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp), Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(14.dp)) { look(); sound() }
                Column(Modifier.weight(1f), Arrangement.spacedBy(14.dp)) { rules(); touch(); shake(); rest() }
            }
        } else {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(Modifier.widthIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(4.dp), Arrangement.spacedBy(14.dp)) {
                    look(); sound(); touch(); shake(); rules(); rest()
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    val style = LocalStyle.current
    Panel(Modifier.fillMaxWidth(), PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Heading(title, 19.sp, style.onPanel, Modifier.semantics { heading() })
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StylePicker(selected: GameStyle, onSelect: (GameStyle) -> Unit, modifier: Modifier) {
    val outer = LocalStyle.current
    FlowRow(modifier.fillMaxWidth().selectableGroup(), Arrangement.spacedBy(10.dp), Arrangement.spacedBy(10.dp), maxItemsInEachRow = 3) {
        for (option in GameStyle.entries) {
            val source = remember { MutableInteractionSource() }
            val focused by source.collectIsFocusedAsState()
            val on = option == selected
            Column(
                Modifier.weight(1f).selectable(on, source, null, role = Role.RadioButton) { onSelect(option) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(Modifier.fillMaxWidth().height(66.dp).clip(RoundedCornerShape(12.dp))) {
                    drawRect(Brush.verticalGradient(listOf(option.background, option.backgroundEnd)))
                    // Three small cubes: plain, chosen and glowing.
                    val side = size.height * 0.42f
                    listOf(option.cube, option.cubeChosen, option.cubeBonus).forEachIndexed { i, c ->
                        val at = Offset(size.width / 2 + (i - 1.5f) * side * 1.12f + side * 0.06f, (size.height - side) / 2)
                        drawRoundRect(c.shade, at + Offset(0f, side * 0.10f), Size(side, side), CornerRadius(side * 0.2f))
                        drawRoundRect(Brush.verticalGradient(listOf(c.top, c.bottom), at.y, at.y + side), at, Size(side, side), CornerRadius(side * 0.2f))
                    }
                    if (on || focused) {
                        drawRoundRect(
                            if (focused) outer.onPanel else outer.primary, cornerRadius = CornerRadius(12.dp.toPx()),
                            style = androidx.compose.ui.graphics.drawscope.Stroke((if (focused) 8 else 6).dp.toPx()),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (on) { Glyph(Icons.Check, outer.onPanel, size = 16.dp); Spacer(Modifier.width(3.dp)) }
                    Label(option.label, outer.onPanel, size = 13.sp, bold = on, align = TextAlign.Center, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.weight(1f)) // Keeps the second row the same size as the first.
    }
}
