package com.charnagea.cwpractice.core

import kotlin.random.Random

/** What the Listen tab sends for copy practice. */
enum class DrillKind(val label: String) {
    LETTERS("Letters"),
    ALPHANUMERIC("Letters + numbers"),
    ALL("Everything"),
    WORDS("Ham words"),
    CALLSIGNS("Callsigns"),
}

/** Random practice material for receiving. */
object Drills {

    private const val LETTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val DIGITS = "0123456789"
    private const val PUNCTUATION = ".,?/=+-"

    /** Common words, abbreviations and Q-codes heard in everyday CW contacts. */
    val words: List<String> = listOf(
        "CQ", "DE", "K", "KN", "BK", "R", "TU", "73", "88", "599", "5NN", "RST", "UR", "MY", "NAME", "QTH",
        "QSL", "QRZ", "QRM", "QRN", "QSB", "QRS", "QRQ", "QRL", "QSY", "QRP", "QRO", "PSE", "AGN", "TNX",
        "TKS", "FB", "OM", "YL", "XYL", "ES", "HR", "HW", "CPY", "SRI", "GM", "GA", "GE", "GN", "GL", "CUL",
        "WX", "RIG", "ANT", "PWR", "DR", "OP", "HI", "TEST", "DX", "SKED", "AGE", "YRS", "BEST", "NICE",
        "SUNNY", "RAIN", "COLD", "WARM", "THE", "AND", "YOU", "FOR", "WITH", "THIS", "THAT", "HAVE", "WILL",
        "ABOUT", "RADIO", "WATTS", "DIPOLE", "VERTICAL", "QSO", "SIGNAL", "GOOD", "VERY", "HOPE", "AGAIN",
    )

    private val prefixes: List<String> = listOf(
        "YO", "YO", "YO", "YP", "YR", "DL", "DK", "G", "M", "F", "I", "IK", "OK", "OM", "SP", "HA", "LZ",
        "UR", "UT", "ER", "YU", "9A", "S5", "OE", "HB9", "PA", "ON", "EA", "CT", "SM", "OH", "LA", "OZ",
        "K", "W", "N", "AA", "VE", "JA", "VK", "ZL", "PY", "LU",
    )

    /** A practice item of [kind]; groups of random characters are [groupLength] long. */
    fun next(kind: DrillKind, groupLength: Int, random: Random = Random.Default): String = when (kind) {
        DrillKind.LETTERS -> group(LETTERS, groupLength, random)
        DrillKind.ALPHANUMERIC -> group(LETTERS + DIGITS, groupLength, random)
        DrillKind.ALL -> group(LETTERS + DIGITS + PUNCTUATION, groupLength, random)
        DrillKind.WORDS -> words[random.nextInt(words.size)]
        DrillKind.CALLSIGNS -> callsign(random)
    }

    fun group(alphabet: String, length: Int, random: Random = Random.Default): String =
        buildString { repeat(length.coerceAtLeast(1)) { append(alphabet[random.nextInt(alphabet.length)]) } }

    fun callsign(random: Random = Random.Default): String {
        val prefix = prefixes[random.nextInt(prefixes.size)]
        val digit = DIGITS[random.nextInt(DIGITS.length)]
        val suffix = group(LETTERS, 1 + random.nextInt(3), random)
        return "$prefix$digit$suffix"
    }

    /**
     * Compare what was heard with what was sent, ignoring case and extra spaces.
     * Returns, for each sent character, whether it was copied correctly at the same position.
     */
    fun compare(sent: String, copied: String): List<Boolean> {
        val a = sent.uppercase()
        val b = copied.trim().uppercase()
        return a.mapIndexed { i, c -> i < b.length && b[i] == c }
    }
}
