package com.charnagea.cwpractice.core

/**
 * Timing for sending at [charWpm] (the speed of each character) with
 * [effectiveWpm] overall speed. When the effective speed is lower, the extra
 * time goes into the gaps between characters and words (Farnsworth spacing,
 * using the ARRL formula). Speeds are based on PARIS: 1 unit = 1200 / WPM ms.
 */
data class Timing(val charWpm: Int, val effectiveWpm: Int = charWpm) {

    val unitMs: Double = 1200.0 / charWpm.coerceAtLeast(1)

    private val farnsworth = effectiveWpm in 1 until charWpm

    /** Total extra delay per PARIS word, spread over 19 units of gaps (ARRL). */
    private val delayMs: Double =
        if (farnsworth) (60.0 * charWpm - 37.2 * effectiveWpm) / (effectiveWpm * charWpm) * 1000.0 else 0.0

    /** Silence between two characters (3 units at normal spacing). */
    val charGapMs: Double = if (farnsworth) 3.0 * delayMs / 19.0 else 3.0 * unitMs

    /** Silence between two words (7 units at normal spacing). */
    val wordGapMs: Double = if (farnsworth) 7.0 * delayMs / 19.0 else 7.0 * unitMs

    companion object {
        fun unitMsFor(wpm: Int): Double = 1200.0 / wpm.coerceAtLeast(1)
        fun wpmFor(unitMs: Double): Double = 1200.0 / unitMs
    }
}
