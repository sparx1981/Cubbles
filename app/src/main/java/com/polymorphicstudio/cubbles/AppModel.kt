package com.polymorphicstudio.cubbles

import android.animation.ValueAnimator
import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.polymorphicstudio.cubbles.audio.GameAudio
import com.polymorphicstudio.cubbles.audio.Sound
import com.polymorphicstudio.cubbles.data.BestScore
import com.polymorphicstudio.cubbles.data.Settings
import com.polymorphicstudio.cubbles.data.Store
import com.polymorphicstudio.cubbles.device.Buzz
import com.polymorphicstudio.cubbles.device.Haptics
import com.polymorphicstudio.cubbles.engine.FoundWord
import com.polymorphicstudio.cubbles.engine.LevelProgress
import com.polymorphicstudio.cubbles.engine.Mode
import com.polymorphicstudio.cubbles.engine.Round
import com.polymorphicstudio.cubbles.engine.WordList
import com.polymorphicstudio.cubbles.ui.CubeSkins
import com.polymorphicstudio.cubbles.ui.paintSkins
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Screen { TITLE, GAME, RESULTS, SETTINGS, SCORES, HELP, ABOUT }

data class Result(
    val mode: Mode,
    val score: Int,
    val found: List<FoundWord>,
    val missed: List<String>,
    val seconds: Int,
    val newBest: Boolean,
    val best: Int,
    val before: LevelProgress,
    val after: LevelProgress,
)

class AppModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)
    val haptics = Haptics(app)
    private val audio = GameAudio(app)
    private val words = viewModelScope.async(Dispatchers.Default) { WordList.read(app.assets.open("words.txt")) }

    var settings by mutableStateOf(store.loadSettings()); private set
    var skins by mutableStateOf<CubeSkins?>(null); private set
    private var screens by mutableStateOf(listOf(Screen.TITLE))
    val screen get() = screens.last()
    var game by mutableStateOf<GameController?>(null); private set
    var result by mutableStateOf<Result?>(null); private set
    var level by mutableStateOf(LevelProgress.of(store.xp)); private set
    var canContinue by mutableStateOf(store.savedRound != null); private set

    /** False when the player has turned animations off in Android's settings. */
    val animate get() = ValueAnimator.areAnimatorsEnabled()

    private var painting: Job? = null
    private var foreground = false

    init {
        apply(settings)
        paint()
    }

    // ---- Settings ----

    fun change(new: Settings) {
        val old = settings
        settings = new
        store.saveSettings(new)
        apply(new)
        if (new.style != old.style) paint()
    }

    fun resetSettings() = change(Settings())

    private fun apply(s: Settings) {
        audio.soundVolume = s.soundVolume
        audio.setMusic(s.music.resolve(s.style)?.tune, s.musicVolume)
        haptics.enabled = s.haptics
        haptics.strength = s.hapticStrength
    }

    private fun paint() {
        val style = settings.style
        painting?.cancel()
        painting = viewModelScope.launch {
            skins = withContext(Dispatchers.Default) { paintSkins(getApplication(), style) }
        }
    }

    fun testSound() = audio.play(Sound.GOOD)

    fun testHaptics() = haptics.play(Buzz.TEST)

    fun click() {
        audio.play(Sound.TAP, 0.7f)
        haptics.play(Buzz.TAP)
    }

    // ---- Moving about ----

    fun open(next: Screen) {
        screens = screens + next
    }

    fun back() {
        if (screen == Screen.GAME) keepRound()
        if (screen == Screen.RESULTS || screen == Screen.GAME) home() else screens = screens.dropLast(1)
    }

    fun home() {
        game = null
        screens = listOf(Screen.TITLE)
    }

    fun play(mode: Mode) {
        game = newGame(mode)
        screens = listOf(Screen.TITLE, Screen.GAME)
    }

    fun continueRound() {
        val saved = store.savedRound ?: return
        viewModelScope.launch {
            val list = words.await()
            val round = withContext(Dispatchers.Default) { Round.restore(saved, list) }
            game = newGame(saved.mode).apply { resume(round) }
            screens = listOf(Screen.TITLE, Screen.GAME)
        }
    }

    private fun newGame(mode: Mode) = GameController(
        mode = mode,
        settings = ::settings,
        rollRound = { m, s ->
            viewModelScope.async {
                val list = words.await()
                withContext(Dispatchers.Default) { Round.start(m, s.spelling, s.roundSeconds, list) }
            }
        },
        sound = audio::play,
        rattle = audio::rattle,
        buzz = haptics::play,
        animate = animate,
        onFinished = ::finish,
    ).also { it.foreground = foreground }

    private fun finish(round: Round) {
        val solo = round.mode == Mode.SOLO
        val best = store.scores(round.lengthSeconds).firstOrNull()?.score ?: 0
        val before = LevelProgress.of(store.xp)
        if (solo && round.score > 0) {
            store.xp += round.score
            store.addScore(
                BestScore(
                    round.score, round.found.size, round.found.maxByOrNull { it.word.length }!!.word,
                    round.lengthSeconds, System.currentTimeMillis(),
                ),
            )
        }
        level = LevelProgress.of(store.xp)
        result = Result(
            round.mode, round.score, round.found.sortedWith(compareBy({ -it.points }, { it.word })), round.missed(),
            round.lengthSeconds, solo && round.score > best, maxOf(best, if (solo) round.score else 0), before, level,
        )
        if (solo && (round.score > best || level.level > before.level)) audio.play(Sound.LEVEL_UP)
        store.savedRound = null
        canContinue = false
        game = null
        screens = listOf(Screen.TITLE, Screen.RESULTS)
    }

    fun scores(seconds: Int) = store.scores(seconds)

    // ---- Coming and going ----

    fun onForeground() {
        foreground = true
        game?.foreground = true
        audio.resume()
    }

    fun onBackground() {
        foreground = false
        game?.leaveForeground()
        keepRound()
        audio.pause()
        haptics.stop()
    }

    private fun keepRound() {
        val snapshot = game?.snapshot() ?: return
        store.savedRound = snapshot
        canContinue = true
    }

    override fun onCleared() = audio.release()
}
