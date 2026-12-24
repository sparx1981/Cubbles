package com.polymorphicstudio.cubbles.device

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.roundToInt

enum class Buzz(val timings: LongArray, val levels: FloatArray) {
    TAP(longArrayOf(0, 12), floatArrayOf(0f, 0.45f)),
    KNOCK(longArrayOf(0, 16), floatArrayOf(0f, 0.7f)),
    GOOD(longArrayOf(0, 20, 50, 35), floatArrayOf(0f, 0.55f, 0f, 0.9f)),
    GREAT(longArrayOf(0, 20, 40, 25, 40, 60), floatArrayOf(0f, 0.5f, 0f, 0.7f, 0f, 1f)),
    BAD(longArrayOf(0, 70), floatArrayOf(0f, 0.5f)),
    TIME_UP(longArrayOf(0, 120, 80, 220), floatArrayOf(0f, 0.8f, 0f, 1f)),
    /** What the Test button plays: light, medium, then full. */
    TEST(longArrayOf(0, 40, 140, 60, 140, 120), floatArrayOf(0f, 0.4f, 0f, 0.7f, 0f, 1f)),
}

class Haptics(context: Context) {
    @Suppress("DEPRECATION")
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

    val available = vibrator?.hasVibrator() == true
    private val variable = available && vibrator?.hasAmplitudeControl() == true

    var enabled = true
    var strength = 0.6f

    fun play(buzz: Buzz, scale: Float = 1f) {
        if (!enabled || !available || strength <= 0f) return
        // Motors that are only on or off cannot be made weaker, so run them for less time instead.
        val timings = if (variable) buzz.timings else LongArray(buzz.timings.size) { i ->
            if (i % 2 == 0) buzz.timings[i] else (buzz.timings[i] * (0.4f + strength)).toLong().coerceAtLeast(8)
        }
        val levels = IntArray(buzz.levels.size) { i ->
            val level = buzz.levels[i] * scale * strength * 1.25f
            if (buzz.levels[i] == 0f) 0 else (level * 255).roundToInt().coerceIn(1, 255)
        }
        vibrator?.vibrate(
            if (variable) VibrationEffect.createWaveform(timings, levels, -1) else VibrationEffect.createWaveform(timings, -1),
        )
    }

    fun stop() {
        vibrator?.cancel()
    }
}
