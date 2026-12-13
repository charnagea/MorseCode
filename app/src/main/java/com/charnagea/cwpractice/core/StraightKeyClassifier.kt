package com.charnagea.cwpractice.core

/**
 * Tells dits from dahs on a straight key by how long the key was held.
 *
 * It keeps a running average of your dit and dah lengths and splits them at the
 * midpoint, so with [adaptive] on it follows your own speed and rhythm as you
 * send. With [adaptive] off it sticks to the textbook lengths for the set speed.
 */
class StraightKeyClassifier(initialWpm: Int, var adaptive: Boolean = true) {

    var ditMs: Double = Timing.unitMsFor(initialWpm)
        private set
    var dahMs: Double = 3 * ditMs
        private set

    /** Reset to the textbook lengths for [wpm]. */
    fun reset(wpm: Int) {
        ditMs = Timing.unitMsFor(wpm)
        dahMs = 3 * ditMs
    }

    /** Key-down shorter than the midpoint is a dit. */
    val thresholdMs: Double get() = (ditMs + dahMs) / 2

    /** Length of one unit as you are actually sending it, used to time the gaps. */
    val unitMs: Double get() = (ditMs + dahMs / 3) / 2

    /** Your current sending speed in words per minute. */
    val wpm: Double get() = Timing.wpmFor(unitMs)

    /** '.' or '-' for a key press that lasted [durationMs]. */
    fun classify(durationMs: Long): Char {
        val d = durationMs.toDouble()
        val isDah = d >= thresholdMs
        if (adaptive) {
            if (isDah) dahMs = dahMs * (1 - RATE) + d * RATE
            else ditMs = ditMs * (1 - RATE) + d * RATE
            ditMs = ditMs.coerceIn(MIN_DIT_MS, MAX_DIT_MS)
            dahMs = dahMs.coerceIn(2.0 * ditMs, 5.0 * ditMs)
        }
        return if (isDah) '-' else '.'
    }

    companion object {
        private const val RATE = 0.25
        private const val MIN_DIT_MS = 1200.0 / 50 // 50 WPM
        private const val MAX_DIT_MS = 1200.0 / 4 // 4 WPM
    }
}
