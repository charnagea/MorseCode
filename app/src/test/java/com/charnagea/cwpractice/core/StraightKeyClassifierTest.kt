package com.charnagea.cwpractice.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StraightKeyClassifierTest {

    @Test
    fun textbookTimingAtSetSpeed() {
        val k = StraightKeyClassifier(initialWpm = 20, adaptive = false) // dit 60, dah 180
        assertEquals('.', k.classify(60))
        assertEquals('.', k.classify(110))
        assertEquals('-', k.classify(130))
        assertEquals('-', k.classify(180))
        assertEquals(60.0, k.unitMs, 1e-9)
    }

    @Test
    fun adaptsToASlowerSender() {
        val k = StraightKeyClassifier(initialWpm = 20) // starts at 60 / 180
        // The operator actually sends around 12 WPM: dit 100, dah 300.
        val sent = "-.-. --.-".filter { it != ' ' } // CQ
        val heard = StringBuilder()
        repeat(4) {
            for (s in sent) heard.append(k.classify(if (s == '-') 300L else 100L))
        }
        // After the first pass it has locked on; the last pass must be perfect.
        assertEquals(sent, heard.takeLast(sent.length).toString())
        assertTrue("wpm ${k.wpm}", k.wpm in 10.0..14.0)
    }

    @Test
    fun adaptsToAFasterSender() {
        val k = StraightKeyClassifier(initialWpm = 15) // 80 / 240
        // Speeds up gradually to 25 WPM (48 / 144).
        val speeds = listOf(18, 20, 22, 25, 25, 25)
        var last = ""
        for (wpm in speeds) {
            val u = 1200 / wpm
            last = buildString { for (s in "-..-.--.") append(k.classify(if (s == '-') 3L * u else u.toLong())) }
        }
        assertEquals("-..-.--.", last)
        assertTrue("wpm ${k.wpm}", k.wpm in 22.0..28.0)
    }

    @Test
    fun resetGoesBackToTheSetSpeed() {
        val k = StraightKeyClassifier(initialWpm = 20)
        repeat(10) { k.classify(30) }
        k.reset(20)
        assertEquals(60.0, k.ditMs, 1e-9)
        assertEquals(180.0, k.dahMs, 1e-9)
    }
}
