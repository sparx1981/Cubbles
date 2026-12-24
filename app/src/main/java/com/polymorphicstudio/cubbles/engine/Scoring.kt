package com.polymorphicstudio.cubbles.engine

const val MIN_WORD = 3

/** Each extra letter is worth more than the last: 2, 4, 7, 11, 16, 22... */
fun basePoints(length: Int): Int = if (length < MIN_WORD) 0 else 1 + (length - 2) * (length - 1) / 2

/** Finding words back to back builds a streak: x2 from the third word, x3 from the sixth. */
fun streakMultiplier(streak: Int): Int = when {
    streak >= 6 -> 3
    streak >= 3 -> 2
    else -> 1
}

const val STREAK_WINDOW_MS = 8_000L

/** Player levels. Each one takes 60 XP more than the one before; a point is worth one XP. */
data class LevelProgress(val level: Int, val into: Int, val needed: Int) {
    val fraction get() = into.toFloat() / needed

    companion object {
        fun of(xp: Int): LevelProgress {
            var level = 1
            var left = xp
            while (left >= cost(level)) left -= cost(level++)
            return LevelProgress(level, left, cost(level))
        }

        private fun cost(level: Int) = 120 + 60 * (level - 1)
    }
}
