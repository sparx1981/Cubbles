package com.polymorphicstudio.cubbles.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import androidx.annotation.RawRes
import com.polymorphicstudio.cubbles.R

enum class Sound(@param:RawRes val file: Int) {
    ROLL(R.raw.sfx_roll), SHAKE(R.raw.sfx_shake), SETTLE(R.raw.sfx_settle), TAP(R.raw.sfx_tap),
    GOOD(R.raw.sfx_good), GREAT(R.raw.sfx_great), BAD(R.raw.sfx_bad), REPEAT(R.raw.sfx_repeat),
    STREAK(R.raw.sfx_streak), BONUS(R.raw.sfx_bonus), REROLL(R.raw.sfx_reroll), TICK(R.raw.sfx_tick),
    TIME_UP(R.raw.sfx_timeup), LEVEL_UP(R.raw.sfx_levelup),
}

/**
 * Sound effects and music. Only makes noise between [resume] and [pause]; the activity calls those
 * as it comes and goes, which is also what silences the game when a car starts to move.
 */
class GameAudio(private val context: Context) {
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attributes).build()
    private val loaded = Sound.entries.associateWith { pool.load(context, it.file, 1) }
    private var shaking = 0

    private val manager = context.getSystemService(AudioManager::class.java)
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            hasFocus = change == AudioManager.AUDIOFOCUS_GAIN
            refresh()
        }.build()
    private var hasFocus = false

    private var player: MediaPlayer? = null
    private var playing = 0
    private var wanted: Int? = null
    private var active = false
    var soundVolume = 0f
    private var musicVolume = 0f

    fun play(sound: Sound, volume: Float = 1f, pitch: Float = 1f) {
        val v = soundVolume * volume
        if (active && v > 0) pool.play(loaded.getValue(sound), v, v, 1, 0, pitch)
    }

    /** The rattle that loops while the phone is being shaken. */
    fun rattle(on: Boolean) {
        if (on && shaking == 0 && active && soundVolume > 0) {
            shaking = pool.play(loaded.getValue(Sound.SHAKE), soundVolume, soundVolume, 1, -1, 1f)
        } else if (!on && shaking != 0) {
            pool.stop(shaking)
            shaking = 0
        }
    }

    fun setMusic(@RawRes tune: Int?, volume: Float) {
        wanted = tune
        musicVolume = volume
        refresh()
    }

    fun resume() {
        active = true
        refresh()
    }

    fun pause() {
        active = false
        rattle(false)
        pool.autoPause()
        refresh()
    }

    fun release() {
        active = false
        refresh()
        player?.release()
        player = null
        pool.release()
    }

    private fun refresh() {
        val tune = wanted
        if (!active || tune == null || musicVolume <= 0f) {
            player?.let { if (it.isPlaying) it.pause() }
            if (hasFocus) { manager.abandonAudioFocusRequest(focus); hasFocus = false }
            return
        }
        if (!hasFocus) {
            // Refused during a phone call, or lost to another app: stay quiet until we are next resumed.
            if (player?.isPlaying == true) player?.pause()
            if (manager.mode != AudioManager.MODE_NORMAL) return
            hasFocus = manager.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            if (!hasFocus) return
        }
        if (player == null || playing != tune) {
            player?.release()
            player = MediaPlayer.create(context, tune, attributes, manager.generateAudioSessionId())?.apply { isLooping = true }
            playing = tune
        }
        // Squared, because loudness is heard on a curve: half way along should sound half as loud.
        player?.setVolume(musicVolume * musicVolume, musicVolume * musicVolume)
        player?.start()
    }
}
