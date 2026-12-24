package com.polymorphicstudio.cubbles.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.polymorphicstudio.cubbles.engine.Board
import com.polymorphicstudio.cubbles.engine.FoundWord
import com.polymorphicstudio.cubbles.engine.Mode
import com.polymorphicstudio.cubbles.engine.RoundSnapshot
import com.polymorphicstudio.cubbles.engine.Spelling
import com.polymorphicstudio.cubbles.ui.GameStyle
import org.json.JSONArray
import org.json.JSONObject

data class BestScore(val score: Int, val words: Int, val longest: String, val seconds: Int, val at: Long)

/** Everything kept on the device. Nothing leaves it. */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("cubbles", Context.MODE_PRIVATE)

    fun loadSettings(): Settings {
        val d = Settings()
        return Settings(
            style = prefs.enum("style", d.style),
            music = when (val m = prefs.getString("music", null)) {
                null, "match" -> MusicChoice.MatchStyle
                "none" -> MusicChoice.None
                else -> GameStyle.entries.find { it.name == m }?.let(MusicChoice::Tune) ?: d.music
            },
            musicVolume = prefs.getFloat("musicVolume", d.musicVolume),
            soundVolume = prefs.getFloat("soundVolume", d.soundVolume),
            haptics = prefs.getBoolean("haptics", d.haptics),
            hapticStrength = prefs.getFloat("hapticStrength", d.hapticStrength),
            shakeToStart = prefs.getBoolean("shakeToStart", d.shakeToStart),
            shakeSensitivity = prefs.getFloat("shakeSensitivity", d.shakeSensitivity),
            roundSeconds = prefs.getInt("roundSeconds", d.roundSeconds),
            spelling = prefs.enum("spelling", d.spelling),
        )
    }

    fun saveSettings(s: Settings) = prefs.edit {
        putString("style", s.style.name)
        putString(
            "music",
            when (val m = s.music) {
                MusicChoice.MatchStyle -> "match"
                MusicChoice.None -> "none"
                is MusicChoice.Tune -> m.from.name
            },
        )
        putFloat("musicVolume", s.musicVolume)
        putFloat("soundVolume", s.soundVolume)
        putBoolean("haptics", s.haptics)
        putFloat("hapticStrength", s.hapticStrength)
        putBoolean("shakeToStart", s.shakeToStart)
        putFloat("shakeSensitivity", s.shakeSensitivity)
        putInt("roundSeconds", s.roundSeconds)
        putString("spelling", s.spelling.name)
    }

    var xp: Int
        get() = prefs.getInt("xp", 0)
        set(value) = prefs.edit { putInt("xp", value) }

    /** Best scores for one round length, highest first. Lengths are kept apart to be fair. */
    fun scores(seconds: Int): List<BestScore> = allScores().filter { it.seconds == seconds }

    fun addScore(score: BestScore) {
        val kept = (allScores() + score).sortedWith(compareBy({ -it.score }, { it.at }))
            .groupBy { it.seconds }.values.flatMap { it.take(10) }
        val json = JSONArray()
        for (s in kept) {
            json.put(JSONObject().put("score", s.score).put("words", s.words).put("longest", s.longest).put("seconds", s.seconds).put("at", s.at))
        }
        prefs.edit { putString("scores", json.toString()) }
    }

    private fun allScores(): List<BestScore> {
        val json = JSONArray(prefs.getString("scores", "[]"))
        return List(json.length()) { i ->
            json.getJSONObject(i).run { BestScore(getInt("score"), getInt("words"), getString("longest"), getInt("seconds"), getLong("at")) }
        }
    }

    /** The round in progress, so that closing the app or driving off never loses it. */
    var savedRound: RoundSnapshot?
        get() = prefs.getString("round", null)?.let { text -> runCatching { decode(JSONObject(text)) }.getOrNull() }
        set(value) = prefs.edit { if (value == null) remove("round") else putString("round", encode(value).toString()) }

    private fun encode(r: RoundSnapshot) = JSONObject()
        .put("mode", r.mode.name).put("spelling", r.spelling.name).put("seconds", r.lengthSeconds)
        .put("cubes", JSONArray(r.board.cubeAt)).put("faces", JSONArray(r.board.faceAt))
        .put("bonus", r.bonusCell).put("rerolled", r.rerollUsed).put("left", r.remainingMs)
        .put("words", JSONArray(r.found.map { it.word })).put("points", JSONArray(r.found.map { it.points }))
        .put("earlier", JSONArray(r.earlier))

    private fun decode(j: JSONObject): RoundSnapshot {
        fun ints(key: String) = j.getJSONArray(key).let { a -> List(a.length(), a::getInt) }
        fun strings(key: String) = j.getJSONArray(key).let { a -> List(a.length(), a::getString) }
        return RoundSnapshot(
            Mode.valueOf(j.getString("mode")), Spelling.valueOf(j.getString("spelling")), j.getInt("seconds"),
            Board(ints("cubes"), ints("faces")), j.getInt("bonus"), j.getBoolean("rerolled"), j.getLong("left"),
            strings("words").zip(ints("points"), ::FoundWord), strings("earlier"),
        )
    }

    private inline fun <reified T : Enum<T>> SharedPreferences.enum(key: String, default: T): T =
        enumValues<T>().find { it.name == getString(key, null) } ?: default
}
