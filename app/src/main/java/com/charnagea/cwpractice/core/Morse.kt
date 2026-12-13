package com.charnagea.cwpractice.core

/** International Morse code table, plus the prosigns hams use on the air. */
object Morse {

    private val table: Map<Char, String> = linkedMapOf(
        'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
        'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
        'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
        'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
        'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
        'Z' to "--..",
        '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
        '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.",
        '.' to ".-.-.-", ',' to "--..--", '?' to "..--..", '/' to "-..-.", '=' to "-...-",
        '+' to ".-.-.", '-' to "-....-", '\'' to ".----.", '(' to "-.--.", ')' to "-.--.-",
        '"' to ".-..-.", ':' to "---...", ';' to "-.-.-.", '@' to ".--.-.", '!' to "-.-.--",
        '&' to ".-...", '_' to "..--.-", '$' to "...-..-",
    )

    /** Patterns shown as prosigns when decoding, because that is how they are read on the air. */
    private val prosigns: Map<String, String> = mapOf(
        ".-.-." to "<AR>",
        "...-.-" to "<SK>",
        "-.--." to "<KN>",
        ".-..." to "<AS>",
        "...---..." to "<SOS>",
        "...-." to "<SN>",
    )

    private val reverse: Map<String, Char> = table.entries.associate { (k, v) -> v to k }

    /** Every character that can be encoded. */
    val characters: Set<Char> get() = table.keys

    /** Dots and dashes for [c] ('.' and '-'), or null if it has no Morse code. Case-insensitive. */
    fun encode(c: Char): String? = table[c.uppercaseChar()]

    /**
     * Text for a received [pattern] of '.' and '-'.
     * Prosigns come back as "<AR>" etc., eight or more dits as the error sign "<HH>",
     * and an unknown pattern as "*".
     */
    fun decode(pattern: String): String {
        if (pattern.isEmpty()) return ""
        prosigns[pattern]?.let { return it }
        reverse[pattern]?.let { return it.toString() }
        if (pattern.length >= 8 && pattern.all { it == '.' }) return "<HH>"
        return "*"
    }

    /** True if [c] is a space, line break or tab (a word gap when sent). */
    fun isWordBreak(c: Char): Boolean = c == ' ' || c == '\n' || c == '\t'

    /**
     * Key-down / key-up segments that sound [text], for the tone engine.
     * Each segment is tagged with the index of the character it belongs to,
     * so the screen can highlight what is being played. Characters without
     * Morse code are skipped.
     */
    fun segments(text: String, timing: Timing, tagOffset: Int = 0): List<Segment> {
        val out = ArrayList<Segment>()
        val u = timing.unitMs
        text.forEachIndexed { i, c ->
            val tag = tagOffset + i
            if (isWordBreak(c)) {
                // The previous character already left a character gap; top it up to a word gap.
                out += Segment(false, timing.wordGapMs - timing.charGapMs, tag)
                return@forEachIndexed
            }
            val code = encode(c) ?: return@forEachIndexed
            code.forEachIndexed { j, sym ->
                out += Segment(true, if (sym == '-') 3 * u else u, tag)
                if (j < code.lastIndex) out += Segment(false, u, tag)
            }
            out += Segment(false, timing.charGapMs, tag)
        }
        return out
    }
}

/** A stretch of tone ([on] = true) or silence lasting [ms] milliseconds. */
data class Segment(val on: Boolean, val ms: Double, val tag: Int)
