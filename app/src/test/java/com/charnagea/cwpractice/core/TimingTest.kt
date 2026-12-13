package com.charnagea.cwpractice.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TimingTest {

    @Test
    fun standardSpacing() {
        val t = Timing(20)
        assertEquals(60.0, t.unitMs, 1e-9)
        assertEquals(180.0, t.charGapMs, 1e-9)
        assertEquals(420.0, t.wordGapMs, 1e-9)
    }

    @Test
    fun farnsworthStretchesOnlyTheGaps() {
        val t = Timing(charWpm = 20, effectiveWpm = 10)
        assertEquals(60.0, t.unitMs, 1e-9)
        // ARRL: ta = (60*20 - 37.2*10) / (10*20) s = 4.14 s; char gap = 3/19 of it, word gap = 7/19.
        assertEquals(4140.0 * 3 / 19, t.charGapMs, 1e-6)
        assertEquals(4140.0 * 7 / 19, t.wordGapMs, 1e-6)
    }

    @Test
    fun parisTakesOneMinuteAtTheEffectiveSpeed() {
        // PARIS + word gap is the standard word. At 18 effective WPM, 18 of them take 60 s.
        val t = Timing(charWpm = 25, effectiveWpm = 18)
        val segs = Morse.segments("PARIS ", t)
        val totalMs = segs.sumOf { it.ms }
        assertEquals(60_000.0 / 18, totalMs, 1.0)
    }

    @Test
    fun effectiveSpeedAboveCharSpeedIsIgnored() {
        val t = Timing(charWpm = 15, effectiveWpm = 25)
        assertEquals(3 * t.unitMs, t.charGapMs, 1e-9)
    }
}
