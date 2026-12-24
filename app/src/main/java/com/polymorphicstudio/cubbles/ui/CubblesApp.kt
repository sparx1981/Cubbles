package com.polymorphicstudio.cubbles.ui

import android.app.UiModeManager
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.polymorphicstudio.cubbles.AppModel
import com.polymorphicstudio.cubbles.Screen

/** The room there is to draw in, after bars, cut-outs and TV edges are taken off. */
@Immutable
class Space(val width: Dp, val height: Dp) {
    /** Tray on one side, everything else on the other. */
    val wide get() = width > height * 1.15f
    val short get() = height < 420.dp
}

@Composable
fun CubblesApp(model: AppModel, canShake: Boolean) {
    val context = LocalContext.current
    val tv = remember {
        context.getSystemService(UiModeManager::class.java).currentModeType == Configuration.UI_MODE_TYPE_TELEVISION
    }
    CompositionLocalProvider(LocalStyle provides model.settings.style) {
        Box(Modifier.fillMaxSize()) {
            Backdrop(model.settings.style, Modifier.fillMaxSize())
            BackHandler(enabled = model.screen != Screen.TITLE) {
                val game = model.game
                if (model.screen == Screen.GAME && game != null) game.onBack(model::back) else model.back()
            }
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    // Older TVs crop the edges of the picture.
                    .padding(if (tv) PaddingValues(horizontal = 40.dp, vertical = 24.dp) else PaddingValues(horizontal = 16.dp, vertical = 10.dp)),
            ) {
                val space = Space(maxWidth, maxHeight)
                when (model.screen) {
                    Screen.TITLE -> TitleScreen(model, space, canShake)
                    Screen.GAME -> model.game?.let { GameScreen(model, it, space, canShake) }
                    Screen.RESULTS -> model.result?.let { ResultsScreen(model, it, space) }
                    Screen.SETTINGS -> SettingsScreen(model, space, canShake)
                    Screen.SCORES -> ScoresScreen(model)
                    Screen.HELP -> HelpScreen(model, tv)
                    Screen.ABOUT -> AboutScreen(model)
                }
            }
        }
    }
}

/**
 * Gives a control focus when [key] changes, but only for people using a remote, pad or keyboard.
 * Picking one up part way through a screen counts too.
 */
@Composable
fun FocusOn(target: FocusRequester, key: Any?) {
    val input = LocalInputModeManager.current
    LaunchedEffect(key, input.inputMode) {
        if (input.inputMode != InputMode.Keyboard) return@LaunchedEffect
        // On the very first screen the window may not be ready to take focus for a few frames.
        repeat(30) {
            withFrameNanos { }
            if (runCatching { target.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
        }
    }
}
