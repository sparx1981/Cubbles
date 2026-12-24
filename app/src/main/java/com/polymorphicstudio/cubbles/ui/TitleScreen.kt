package com.polymorphicstudio.cubbles.ui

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.polymorphicstudio.cubbles.AppModel
import com.polymorphicstudio.cubbles.Screen
import com.polymorphicstudio.cubbles.engine.Mode

@Composable
fun TitleScreen(model: AppModel, space: Space, canShake: Boolean) {
    val style = LocalStyle.current
    val first = remember { FocusRequester() }
    FocusOn(first, Unit)

    val name: @Composable ColumnScope.() -> Unit = {
        Wordmark(model.skins, model.animate, Modifier.fillMaxWidth().height(if (space.short) 84.dp else 112.dp))
        Label(
            if (canShake) "Shake. Roll. Find the words." else "Roll the cubes. Find the words.",
            style.text, Modifier.fillMaxWidth(), size = 17.sp, align = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Panel(padding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Glyph(Icons.Trophy, style.figure, size = 18.dp)
                Spacer(Modifier.width(6.dp))
                Label("Level ${model.level.level}", style.onPanel, bold = true)
            }
        }
    }
    val menu: @Composable ColumnScope.() -> Unit = {
        val gap = if (space.short) 8.dp else 12.dp
        if (model.canContinue) {
            GameButton("Continue round", { model.click(); model.continueRound() }, Modifier.fillMaxWidth().focusRequester(first), Icons.Play, Weight.PRIMARY, large = true, center = false)
            Spacer(Modifier.height(gap))
        }
        GameButton(
            "Solo", { model.click(); model.play(Mode.SOLO) }, Modifier.fillMaxWidth().then(if (model.canContinue) Modifier else Modifier.focusRequester(first)),
            Icons.Solo, if (model.canContinue) Weight.SECONDARY else Weight.PRIMARY, large = true, center = false,
        )
        Spacer(Modifier.height(gap))
        GameButton("Practice", { model.click(); model.play(Mode.PRACTICE) }, Modifier.fillMaxWidth(), Icons.Practice, large = true, center = false)
        Spacer(Modifier.height(gap))
        GameButton("Best scores", { model.click(); model.open(Screen.SCORES) }, Modifier.fillMaxWidth(), Icons.Trophy, Weight.QUIET, large = true, center = false)
        Spacer(Modifier.height(gap))
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            GameButton("How to play", { model.click(); model.open(Screen.HELP) }, Modifier.weight(1f), Icons.Help, Weight.QUIET)
            GameButton("Settings", { model.click(); model.open(Screen.SETTINGS) }, Modifier.weight(1f), Icons.Settings, Weight.QUIET)
        }
    }
    val credit: @Composable () -> Unit = {
        Label("Made by Polymorphic Studio", style.text, Modifier.fillMaxWidth(), size = 14.sp, bold = true, align = TextAlign.Center)
    }

    if (space.wide) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.weight(1f).fillMaxWidth(), Arrangement.spacedBy(36.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                Column(Modifier.weight(1.15f, fill = false).widthIn(max = 520.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!space.short) Cubbles(model.skins, model.animate, happy = false, Modifier.fillMaxWidth().height(116.dp))
                    name()
                }
                Column(
                    Modifier.weight(1f, fill = false).widthIn(max = 380.dp).verticalScroll(rememberScrollState()).padding(8.dp),
                    verticalArrangement = Arrangement.Center,
                ) { menu() }
            }
            credit()
        }
    } else {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.weight(1f).widthIn(max = 460.dp).verticalScroll(rememberScrollState()).padding(8.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Cubbles(model.skins, model.animate, happy = false, Modifier.fillMaxWidth().height(104.dp))
                name()
                Spacer(Modifier.height(26.dp))
                Column(Modifier.widthIn(max = 340.dp)) { menu() }
            }
            Spacer(Modifier.height(10.dp))
            credit()
        }
    }
}
