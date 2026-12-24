package com.polymorphicstudio.cubbles

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.polymorphicstudio.cubbles.audio.Sound
import com.polymorphicstudio.cubbles.cube3d.TraySim
import com.polymorphicstudio.cubbles.data.Settings
import com.polymorphicstudio.cubbles.device.Buzz
import com.polymorphicstudio.cubbles.device.ShakeDetector
import com.polymorphicstudio.cubbles.engine.FoundWord
import com.polymorphicstudio.cubbles.engine.MIN_WORD
import com.polymorphicstudio.cubbles.engine.Mode
import com.polymorphicstudio.cubbles.engine.Outcome
import com.polymorphicstudio.cubbles.engine.Round
import com.polymorphicstudio.cubbles.engine.RoundSnapshot
import com.polymorphicstudio.cubbles.engine.STREAK_WINDOW_MS
import com.polymorphicstudio.cubbles.engine.Spelling
import com.polymorphicstudio.cubbles.engine.areNeighbours
import com.polymorphicstudio.cubbles.engine.streakMultiplier
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi

enum class Phase { READY, SHAKING, ROLLING, PLAYING, PAUSED }

enum class Tone { PLAIN, GOOD, GREAT, BAD }

data class Notice(val text: String, val tone: Tone, val id: Int)

/** What the score panel shows. */
data class Hud(
    val score: Int = 0,
    val found: List<FoundWord> = emptyList(),
    val secondsLeft: Int = 0,
    val multiplier: Int = 1,
    val rerollUsed: Boolean = false,
    val wordsLeft: Int = 0,
)

/** Runs one visit to the game screen: rolling the cubes, tracing words, the clock, pausing. */
class GameController(
    val mode: Mode,
    private val settings: () -> Settings,
    private val rollRound: (Mode, Settings) -> Deferred<Round>,
    private val sound: (Sound, Float, Float) -> Unit,
    private val rattle: (Boolean) -> Unit,
    private val buzz: (Buzz, Float) -> Unit,
    private val animate: Boolean,
    private val onFinished: (Round) -> Unit,
) {
    val sim = TraySim()

    var phase by mutableStateOf(Phase.READY); private set
    var hud by mutableStateOf(Hud(secondsLeft = settings().roundSeconds)); private set
    var notice by mutableStateOf<Notice?>(null); private set
    var path by mutableStateOf<List<Int>>(emptyList()); private set

    /** The last accepted word stays lit for a moment. */
    var flash by mutableStateOf<List<Int>>(emptyList()); private set
    var hint by mutableStateOf<List<Int>>(emptyList()); private set
    var picking by mutableStateOf(false); private set

    /** Bumped every animation frame; drawing code reads it so only drawing is redone. */
    var frame by mutableIntStateOf(0); private set
    var clock = 0f; private set

    var foreground = true
    var round: Round? = null; private set
    val lengthSeconds get() = round?.lengthSeconds ?: settings().roundSeconds
    val bonusCell get() = round?.bonusCell?.takeIf { phase == Phase.PLAYING || phase == Phase.PAUSED } ?: -1
    val streakFraction get() = (round?.streakLeftMs ?: 0) / STREAK_WINDOW_MS.toFloat()
    val timeFraction get() = round?.takeIf { it.timed }?.let { it.remainingMs / (it.lengthSeconds * 1000f) } ?: 1f
    val word get() = round?.board?.word(path).orEmpty()

    private var pending: Deferred<Round>? = null
    private var rollLeft = 0f
    private var unspentMs = 0.0
    private var flashLeft = 0f
    private var noticeLeft = 0f
    private var fullHint: List<Int> = emptyList()
    private var dragged = false
    private var submitOnRelease = false

    init {
        sim.scatter()
        sim.onKnock = { strength ->
            buzz(Buzz.KNOCK, strength)
            sound(Sound.TAP, strength * 0.5f, 0.75f + strength * 0.4f)
        }
        sim.onSettled = {
            sound(Sound.SETTLE, 1f, 1f)
            buzz(Buzz.KNOCK, 1f)
            begin()
        }
    }

    // ---- Starting ----

    fun start() {
        if (phase != Phase.READY) return
        roll(1.05f)
        if (animate) { sim.toss(); sound(Sound.ROLL, 1f, 1f) }
    }

    fun onShake(change: ShakeDetector.Change, push: FloatArray) {
        when {
            phase == Phase.READY && change == ShakeDetector.Change.STARTED && settings().shakeToStart -> {
                phase = Phase.SHAKING
                rattle(true)
            }
            phase != Phase.SHAKING -> return
            change == ShakeDetector.Change.STOPPED -> {
                rattle(false)
                sound(Sound.ROLL, 1f, 1f)
                roll(0.45f)
            }
        }
        if (phase == Phase.SHAKING && animate) sim.shake(push[0], push[1], push[2])
    }

    private fun roll(seconds: Float) {
        phase = Phase.ROLLING
        rollLeft = if (animate) seconds else 0f
        pending = rollRound(mode, settings())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun deal() {
        val dealt = pending?.takeIf { it.isCompleted }?.getCompleted() ?: return
        pending = null
        round = dealt
        if (animate) sim.settle(dealt.board) else { sim.place(dealt.board); begin() }
    }

    private fun begin() {
        phase = if (foreground) Phase.PLAYING else Phase.PAUSED
        sync()
    }

    /** Carries on with a saved round, paused so the player can get their bearings. */
    fun resume(saved: Round) {
        round = saved
        sim.place(saved.board)
        phase = Phase.PAUSED
        sync()
    }

    // ---- Every frame ----

    fun onFrame(seconds: Float) {
        clock += seconds
        frame++
        if (phase == Phase.ROLLING && pending != null) {
            rollLeft -= seconds
            if (rollLeft <= 0) deal()
        }
        sim.step(seconds, if (phase == Phase.PLAYING) path.ifEmpty { flash } else emptyList())
        if (flash.isNotEmpty()) { flashLeft -= seconds; if (flashLeft <= 0) flash = emptyList() }
        if (notice != null) { noticeLeft -= seconds; if (noticeLeft <= 0) notice = null }

        val r = round
        if (phase != Phase.PLAYING || r == null) return
        val before = hud
        // Carry the part of a millisecond left over, or the clock would run slow.
        val ms = seconds * 1000.0 + unspentMs
        r.advance(ms.toLong())
        unspentMs = ms - ms.toLong()
        val left = secondsLeft(r)
        if (left != before.secondsLeft || streakMultiplier(r.streak) != before.multiplier) sync()
        if (r.timed && left != before.secondsLeft && left in 1..10) {
            sound(Sound.TICK, 1f, if (left % 2 == 0) 1f else 0.9f)
            buzz(Buzz.TAP, 0.7f)
        }
        if (r.finished) finish()
    }

    private fun secondsLeft(r: Round) = ((r.remainingMs + 999) / 1000).toInt()

    private fun sync() {
        val r = round ?: return
        hud = Hud(r.score, r.found.asReversed().toList(), secondsLeft(r), streakMultiplier(r.streak), r.rerollUsed, r.everydayLeft())
    }

    // ---- Tracing words ----

    fun press(cell: Int) {
        if (phase != Phase.PLAYING) return
        if (picking) { reroll(cell); return }
        dragged = false
        submitOnRelease = false
        when {
            path.isNotEmpty() && cell == path.last() -> submitOnRelease = true
            path.isNotEmpty() && cell !in path && areNeighbours(cell, path.last()) -> extend(cell)
            path.size >= 2 && cell == path[path.lastIndex - 1] -> path = path.dropLast(1)
            else -> { path = emptyList(); extend(cell) }
        }
    }

    fun dragTo(cell: Int) {
        if (phase != Phase.PLAYING || path.isEmpty() || cell == path.last()) return
        when {
            path.size >= 2 && cell == path[path.lastIndex - 1] -> { path = path.dropLast(1); dragged = true; tap() }
            cell !in path && areNeighbours(cell, path.last()) -> { extend(cell); dragged = true }
        }
    }

    /** Lifting the finger ends a drag. After a plain tap the word stays open for the next tap. */
    fun release() {
        if (phase != Phase.PLAYING) return
        if (dragged && path.size == 1) clear() else if (dragged || submitOnRelease) submit()
        dragged = false
        submitOnRelease = false
    }

    private fun extend(cell: Int) {
        path = path + cell
        tap()
    }

    private fun tap() {
        // Climbs a little with each letter, so longer words sound more exciting.
        sound(Sound.TAP, 1f, 0.9f + 0.07f * path.size.coerceAtMost(9))
        buzz(Buzz.TAP, 1f)
    }

    fun clear() {
        path = emptyList()
        picking = false
    }

    fun submit() {
        val r = round ?: return
        if (phase != Phase.PLAYING || path.isEmpty()) return
        val traced = path
        path = emptyList()
        if (traced.size == 1 && r.board.word(traced).length < MIN_WORD) return
        when (val outcome = r.submit(traced)) {
            is Outcome.Scored -> {
                flash = traced
                flashLeft = 0.35f
                if (outcome.word == r.board.word(fullHint)) { hint = emptyList(); fullHint = emptyList() }
                val great = outcome.word.length >= 6 || outcome.bonus || outcome.streakUp
                val extras = buildList {
                    if (outcome.bonus) add("glow ×2")
                    if (outcome.multiplier > 1) add("streak ×${outcome.multiplier}")
                }
                say("${outcome.word}  +${outcome.points}" + extras.joinToString("") { "  $it" }, if (great) Tone.GREAT else Tone.GOOD)
                sound(if (outcome.word.length >= 6) Sound.GREAT else Sound.GOOD, 1f, 1f)
                if (outcome.bonus) sound(Sound.BONUS, 1f, 1f)
                if (outcome.streakUp) sound(Sound.STREAK, 0.8f, 1f)
                buzz(if (great) Buzz.GREAT else Buzz.GOOD, 1f)
            }
            is Outcome.AlreadyFound -> { say("${outcome.word} is already on your list", Tone.PLAIN); sound(Sound.REPEAT, 1f, 1f); buzz(Buzz.BAD, 0.6f) }
            is Outcome.NotAWord -> { say("${outcome.word} isn't in the word list", Tone.BAD); sound(Sound.BAD, 1f, 1f); buzz(Buzz.BAD, 1f) }
            is Outcome.TooShort -> { say("Words need at least $MIN_WORD letters", Tone.PLAIN); sound(Sound.REPEAT, 1f, 1f) }
        }
        sync()
    }

    private var notices = 0

    private fun say(text: String, tone: Tone) {
        notice = Notice(text, tone, ++notices)
        noticeLeft = 2.2f
    }

    // ---- Helpers on the button row ----

    fun turn() {
        if (phase != Phase.PLAYING || sim.turning) return
        clear()
        sim.turn(animate)
        sound(Sound.REPEAT, 0.7f, 0.8f)
        buzz(Buzz.TAP, 1f)
    }

    fun toggleReroll() {
        val r = round ?: return
        if (phase != Phase.PLAYING || (r.rerollUsed && r.timed)) return
        path = emptyList()
        picking = !picking
    }

    private fun reroll(cell: Int) {
        val r = round ?: return
        picking = false
        if (sim.turning || !r.reroll(cell)) return
        hint = emptyList()
        fullHint = emptyList()
        if (animate) sim.reroll(cell, r.board.faceAt[cell]) else sim.place(r.board)
        sound(Sound.REROLL, 1f, 1f)
        buzz(Buzz.KNOCK, 1f)
        sync()
    }

    /** First press shows where a word starts and how long it is; a second press traces it. */
    fun hint() {
        val r = round ?: return
        if (phase != Phase.PLAYING || r.timed) return
        if (fullHint.isNotEmpty() && hint.size == 1) {
            hint = fullHint
            say(r.board.word(fullHint), Tone.PLAIN)
            return
        }
        fullHint = r.hint() ?: return say("You've found every everyday word!", Tone.GREAT)
        hint = fullHint.take(1)
        say("${r.board.word(fullHint).length} letters, starting here", Tone.PLAIN)
        noticeLeft = 5f
    }

    // ---- Pausing and ending ----

    fun pause() {
        if (phase != Phase.PLAYING) return
        clear()
        phase = Phase.PAUSED
    }

    fun unpause() {
        if (phase == Phase.PAUSED) phase = Phase.PLAYING
    }

    fun leaveForeground() {
        foreground = false
        if (phase == Phase.SHAKING) { rattle(false); roll(0.45f) }
        pause()
    }

    fun snapshot(): RoundSnapshot? = round?.takeIf { !it.finished && (phase == Phase.PLAYING || phase == Phase.PAUSED) }?.snapshot()

    fun finish() {
        val r = round ?: return
        if (r.timed && r.finished) { sound(Sound.TIME_UP, 1f, 1f); buzz(Buzz.TIME_UP, 1f) }
        onFinished(r)
    }

    val spelling: Spelling get() = round?.spelling ?: settings().spelling
}
