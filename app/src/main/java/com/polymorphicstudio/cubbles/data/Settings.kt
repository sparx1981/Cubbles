package com.polymorphicstudio.cubbles.data

import com.polymorphicstudio.cubbles.engine.Spelling
import com.polymorphicstudio.cubbles.ui.GameStyle

/** Which tune plays: the current style's own, one chosen tune whatever the style, or nothing. */
sealed interface MusicChoice {
    data object MatchStyle : MusicChoice
    data object None : MusicChoice
    data class Tune(val from: GameStyle) : MusicChoice

    fun resolve(style: GameStyle): GameStyle? = when (this) {
        MatchStyle -> style
        None -> null
        is Tune -> from
    }
}

/** Every setting, with its default. "Reset to defaults" is simply a new one of these. */
data class Settings(
    val style: GameStyle = GameStyle.WATERCOLOUR,
    val music: MusicChoice = MusicChoice.MatchStyle,
    val musicVolume: Float = 0.6f,
    val soundVolume: Float = 0.8f,
    val haptics: Boolean = true,
    val hapticStrength: Float = 0.6f,
    val shakeToStart: Boolean = true,
    /** 0 needs a hard shake, 1 reacts to a gentle one. */
    val shakeSensitivity: Float = 0.5f,
    val roundSeconds: Int = 120,
    val spelling: Spelling = Spelling.BOTH,
) {
    companion object {
        val ROUND_LENGTHS = listOf(60, 90, 120, 180, 300)
    }
}
