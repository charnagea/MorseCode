package com.charnagea.cwpractice

import android.content.Context
import com.charnagea.cwpractice.core.DrillKind

enum class KeyType(val label: String) {
    STRAIGHT("Straight key"),
    IAMBIC_A("Paddles · Iambic A"),
    IAMBIC_B("Paddles · Iambic B"),
}

data class Settings(
    /** Keyer speed for paddles, and the starting speed for the straight key. */
    val sendWpm: Int = 15,
    /** Character speed when the app plays code (Type and Listen tabs). */
    val listenWpm: Int = 20,
    /** Overall speed for playback; lower than [listenWpm] stretches the gaps (Farnsworth). */
    val effectiveWpm: Int = 20,
    val toneHz: Int = 600,
    val volume: Float = 0.7f,
    val keyType: KeyType = KeyType.STRAIGHT,
    val adaptiveStraightKey: Boolean = true,
    val swapPaddles: Boolean = false,
    val volumeKeysAsPaddles: Boolean = false,
    val keepScreenOn: Boolean = true,
    val playAsYouType: Boolean = true,
    val drillKind: DrillKind = DrillKind.LETTERS,
    val groupLength: Int = 5,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load(): Settings {
        val d = Settings()
        return Settings(
            sendWpm = prefs.getInt("sendWpm", d.sendWpm),
            listenWpm = prefs.getInt("listenWpm", d.listenWpm),
            effectiveWpm = prefs.getInt("effectiveWpm", d.effectiveWpm),
            toneHz = prefs.getInt("toneHz", d.toneHz),
            volume = prefs.getFloat("volume", d.volume),
            keyType = enumOr(prefs.getString("keyType", null), d.keyType),
            adaptiveStraightKey = prefs.getBoolean("adaptive", d.adaptiveStraightKey),
            swapPaddles = prefs.getBoolean("swapPaddles", d.swapPaddles),
            volumeKeysAsPaddles = prefs.getBoolean("volumeKeys", d.volumeKeysAsPaddles),
            keepScreenOn = prefs.getBoolean("keepScreenOn", d.keepScreenOn),
            playAsYouType = prefs.getBoolean("playAsYouType", d.playAsYouType),
            drillKind = enumOr(prefs.getString("drillKind", null), d.drillKind),
            groupLength = prefs.getInt("groupLength", d.groupLength),
        )
    }

    fun save(s: Settings) {
        prefs.edit()
            .putInt("sendWpm", s.sendWpm)
            .putInt("listenWpm", s.listenWpm)
            .putInt("effectiveWpm", s.effectiveWpm)
            .putInt("toneHz", s.toneHz)
            .putFloat("volume", s.volume)
            .putString("keyType", s.keyType.name)
            .putBoolean("adaptive", s.adaptiveStraightKey)
            .putBoolean("swapPaddles", s.swapPaddles)
            .putBoolean("volumeKeys", s.volumeKeysAsPaddles)
            .putBoolean("keepScreenOn", s.keepScreenOn)
            .putBoolean("playAsYouType", s.playAsYouType)
            .putString("drillKind", s.drillKind.name)
            .putInt("groupLength", s.groupLength)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default
}
