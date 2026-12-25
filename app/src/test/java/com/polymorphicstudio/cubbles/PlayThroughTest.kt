package com.polymorphicstudio.cubbles

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.KeyEvent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.polymorphicstudio.cubbles.data.MusicChoice
import com.polymorphicstudio.cubbles.data.Settings
import com.polymorphicstudio.cubbles.engine.Mode
import com.polymorphicstudio.cubbles.ui.GameStyle
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Plays the real app, screen by screen, on each kind of display. Pictures of every step go to
 * app/build/screens so the look can be checked as well.
 */
abstract class PlayThrough {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    protected val model get() = ViewModelProvider(compose.activity)[AppModel::class.java]

    @Before fun setUp() { compose.mainClock.autoAdvance = false }

    /** Lets [ms] of animation run, giving background work (word list, cube art) time to land. */
    protected fun run(ms: Long) = repeat((ms / 48).toInt() + 1) {
        shadowOf(android.os.Looper.getMainLooper()).idle()
        compose.mainClock.advanceTimeBy(48)
    }

    protected fun waitFor(what: String, check: () -> Boolean) {
        val until = System.currentTimeMillis() + 20_000
        while (!check()) {
            assertTrue("Timed out waiting for $what", System.currentTimeMillis() < until)
            Thread.sleep(10)
            run(16)
        }
    }

    protected fun picture(name: String) {
        run(48)
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val file = File("build/screens/$name.png").apply { parentFile!!.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun use(style: GameStyle) {
        waitFor("first cube art") { model.skins != null }
        val before = model.skins
        if (style == model.settings.style) return
        model.change(model.settings.copy(style = style))
        waitFor("cube art") { model.skins !== before }
    }

    protected fun walkThrough(device: String, style: GameStyle, all: Boolean = false) {
        use(style)
        run(2_200)
        compose.onNodeWithText("Made by Polymorphic Studio").assertIsDisplayed()
        picture("$device-1-title")

        compose.onNodeWithText("Solo").performClick()
        run(100)
        picture("$device-2-ready")
        compose.onNode(hasText("Start") or hasText("Or press Start")).performClick()
        run(600)
        picture("$device-3-rolling")
        waitFor("the round to start") { model.game?.phase == Phase.PLAYING }

        val game = model.game!!
        val words = game.round!!.solution.paths.entries.sortedByDescending { it.key.length }
        for ((_, path) in words.take(4) + words.takeLast(3)) { path.forEach { game.press(it); game.release() }; game.press(path.last()); game.release(); run(300) }
        assertEquals(7, game.hud.found.size)
        run(500)
        words[5].value.forEach { game.press(it); game.release() }
        run(300)
        picture("$device-4-playing")

        game.clear()
        game.pause()
        picture("$device-5-paused")
        game.unpause()
        waitFor("time to run out") { run(5_000); model.screen == Screen.RESULTS }
        run(1_800)
        picture("$device-6-results")
        assertTrue(model.result!!.newBest)
        assertEquals(1, model.scores(120).size)
        if (!all) return
        for ((i, screen) in listOf(Screen.SETTINGS, Screen.SCORES, Screen.HELP, Screen.ABOUT).withIndex()) {
            model.open(screen); picture("$device-${7 + i}-${screen.name.lowercase()}"); model.back()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class PhonePlayThroughTest : PlayThrough() {
    @Test @Config(qualifiers = "w411dp-h891dp-420dpi") fun phoneWatercolour() = walkThrough("phone-watercolour", GameStyle.WATERCOLOUR, all = true)
    @Test @Config(qualifiers = "w411dp-h891dp-420dpi") fun phoneNeon() = walkThrough("phone-neon", GameStyle.NEON)
    @Test @Config(qualifiers = "w360dp-h640dp-320dpi") fun smallPhoneArcade() = walkThrough("small-arcade", GameStyle.ARCADE)
    @Test @Config(qualifiers = "w800dp-h360dp-land-320dpi") fun phoneSidewaysWood() = walkThrough("sideways-wood", GameStyle.WOOD)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class LargeScreenPlayThroughTest : PlayThrough() {
    @Test @Config(qualifiers = "w1280dp-h800dp-land-240dpi") fun tabletWood() = walkThrough("tablet-wood", GameStyle.WOOD, all = true)
    @Test @Config(qualifiers = "w960dp-h540dp-land-television-320dpi-nokeys-dpad") fun tvMidnight() = walkThrough("tv-midnight", GameStyle.MIDNIGHT, all = true)
    @Test @Config(qualifiers = "w800dp-h480dp-land-160dpi") fun carNeon() = walkThrough("car-neon", GameStyle.NEON)
    @Test @Config(qualifiers = "w800dp-h840dp-240dpi") fun foldableWatercolour() = walkThrough("fold-watercolour", GameStyle.WATERCOLOUR)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class AppBehaviourTest : PlayThrough() {
    @Test fun leavingMidRoundKeepsIt() {
        waitFor("cube art") { model.skins != null }
        model.play(Mode.SOLO)
        run(100)
        model.game!!.start()
        waitFor("the round to start") { model.game?.phase == Phase.PLAYING }
        val path = model.game!!.round!!.solution.paths.values.first { it.size >= 3 }
        path.forEach { model.game!!.press(it); model.game!!.release() }
        model.game!!.submit()
        run(3_000)
        val left = model.game!!.round!!.remainingMs
        assertTrue("clock should have moved: $left", left in 110_000..118_500)

        // Going to the background, as when a car sets off, stops the clock.
        model.onBackground()
        assertEquals(Phase.PAUSED, model.game!!.phase)
        run(3_000)
        assertEquals(left, model.game!!.round!!.remainingMs)
        model.onForeground()
        assertEquals("must not restart by itself", Phase.PAUSED, model.game!!.phase)

        // Settings can be visited from the pause menu without losing the round.
        compose.onNodeWithText("Settings").performClick()
        run(200)
        assertEquals(Screen.SETTINGS, model.screen)
        model.back()
        run(200)
        assertEquals(Screen.GAME, model.screen)
        assertEquals(Phase.PAUSED, model.game!!.phase)
        assertEquals(left, model.game!!.round!!.remainingMs)
        picture("paused-after-settings")

        model.back()
        run(100)
        compose.onNodeWithText("Continue round").performClick()
        waitFor("the round to return") { model.game != null }
        assertEquals(left, model.game!!.round!!.remainingMs)
        assertEquals(1, model.game!!.hud.found.size)
    }

    @Test fun settingsStickAndReset() {
        val changed = Settings(GameStyle.NEON, MusicChoice.Tune(GameStyle.WOOD), 0.2f, 0.3f, false, 0.1f, false, 0.9f, 60)
        model.change(changed)
        assertEquals(changed, com.polymorphicstudio.cubbles.data.Store(compose.activity).loadSettings())
        model.resetSettings()
        assertEquals(Settings(), com.polymorphicstudio.cubbles.data.Store(compose.activity).loadSettings())
    }

    @Test fun shakingRollsTheCubes() {
        model.play(Mode.PRACTICE)
        run(100)
        val game = model.game!!
        val detector = com.polymorphicstudio.cubbles.device.ShakeDetector()
        var t = 0L
        fun feed(ms: Int, strength: Float) = repeat(ms / 20) {
            t += 20
            val change = detector.read(if (it / 3 % 2 == 0) strength else -strength, 0f, 9.8f, t)
            if (detector.shaking || change != com.polymorphicstudio.cubbles.device.ShakeDetector.Change.NONE) game.onShake(change, detector.push)
        }
        feed(1000, 1.5f)
        assertEquals("a gentle wobble is not a shake", Phase.READY, game.phase)
        feed(800, 22f)
        assertEquals(Phase.SHAKING, game.phase)
        run(200)
        picture("shaking")
        feed(800, 0f)
        assertEquals(Phase.ROLLING, game.phase)
        waitFor("the round to start") { game.phase == Phase.PLAYING }
        assertTrue(compose.onAllNodesWithText("Hint").fetchSemanticsNodes().isNotEmpty())
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w960dp-h540dp-land-television-320dpi-nokeys-dpad")
class RemoteControlTest : PlayThrough() {
    /** TVs have no touch mode. This has to be set before the app starts. */
    @get:Rule(order = -2) val noTouch = object : ExternalResource() {
        override fun before() = InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
    }

    /** A whole round with nothing but a remote control or gamepad. */
    @Test fun remoteControlPlaysARound() {
        waitFor("cube art") { model.skins != null }
        run(1_500)
        picture("remote-1-title")
        assertFalse("test set-up", compose.activity.window.decorView.isInTouchMode)
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals("the first button should already be chosen", Screen.GAME, model.screen)
        run(600)
        picture("remote-2-ready")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        waitFor("the round to start") { model.game?.phase == Phase.PLAYING }
        run(300)

        val game = model.game!!
        var at = 5
        fun goTo(cell: Int) {
            while (at % 4 < cell % 4) { press(KeyEvent.KEYCODE_DPAD_RIGHT); at++ }
            while (at % 4 > cell % 4) { press(KeyEvent.KEYCODE_DPAD_LEFT); at-- }
            while (at / 4 < cell / 4) { press(KeyEvent.KEYCODE_DPAD_DOWN); at += 4 }
            while (at / 4 > cell / 4) { press(KeyEvent.KEYCODE_DPAD_UP); at -= 4 }
        }
        val (word, path) = game.round!!.solution.paths.entries.first { it.key.length >= 4 }
        for ((i, cell) in path.withIndex()) {
            goTo(cell)
            press(KeyEvent.KEYCODE_DPAD_CENTER)
            if (i == 1) picture("remote-3-tracing")
        }
        press(KeyEvent.KEYCODE_DPAD_CENTER) // The last letter again sends the word.
        assertEquals(listOf(word), game.hud.found.map { it.word })

        // Walk off the edge of the tray to the buttons, and back again.
        while (at % 4 < 3) { press(KeyEvent.KEYCODE_DPAD_RIGHT); at++ }
        while (at / 4 < 3) { press(KeyEvent.KEYCODE_DPAD_DOWN); at += 4 }
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        picture("remote-4-buttons")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        run(1_000)
        assertEquals("the board should have turned", 1, game.sim.turns % 4)
        press(KeyEvent.KEYCODE_DPAD_LEFT)

        press(KeyEvent.KEYCODE_BACK)
        assertEquals(Phase.PAUSED, game.phase)
        run(200)
        picture("remote-5-paused")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals("Carry on should be chosen", Phase.PLAYING, game.phase)
        waitFor("time to run out") { run(5_000); model.screen == Screen.RESULTS }
        run(1_800)
        picture("remote-6-results")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        assertEquals("Play again should be chosen", Screen.GAME, model.screen)
        press(KeyEvent.KEYCODE_BACK)
        assertEquals(Screen.TITLE, model.screen)
    }

    /** Sent to the window, so it takes the same route as a real button press. */
    private fun press(code: Int) {
        for (action in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
            compose.activity.dispatchKeyEvent(KeyEvent(action, code))
        }
        run(100)
    }
}
