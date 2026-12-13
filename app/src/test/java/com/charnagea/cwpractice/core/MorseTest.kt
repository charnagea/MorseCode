package com.charnagea.cwpractice.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MorseTest {

    @Test
    fun encodesLettersAndDigits() {
        assertEquals(".-", Morse.encode('A'))
        assertEquals(".-", Morse.encode('a'))
        assertEquals("...", Morse.encode('S'))
        assertEquals("---", Morse.encode('O'))
        assertEquals("-----", Morse.encode('0'))
        assertEquals("..--..", Morse.encode('?'))
        assertNull(Morse.encode('#'))
    }

    @Test
    fun everyCharacterRoundTrips() {
        for (c in Morse.characters) {
            val pattern = Morse.encode(c)!!
            val back = Morse.decode(pattern)
            // A few punctuation marks share a pattern with a prosign and decode as the prosign.
            assertTrue("$c -> $pattern -> $back", back == c.toString() || back.startsWith("<"))
        }
    }

    @Test
    fun decodesProsignsAndErrors() {
        assertEquals("<AR>", Morse.decode(".-.-."))
        assertEquals("<SK>", Morse.decode("...-.-"))
        assertEquals("<KN>", Morse.decode("-.--."))
        assertEquals("=", Morse.decode("-...-"))
        assertEquals("<HH>", Morse.decode("........"))
        assertEquals("*", Morse.decode("......-.-"))
        assertEquals("", Morse.decode(""))
    }

    @Test
    fun segmentsFollowStandardTiming() {
        val t = Timing(20) // 60 ms unit
        val segs = Morse.segments("A E", t)
        // A: dit, gap, dah, char gap | word top-up | E: dit, char gap
        assertEquals(
            listOf(
                Segment(true, 60.0, 0), Segment(false, 60.0, 0), Segment(true, 180.0, 0), Segment(false, 180.0, 0),
                Segment(false, 240.0, 1),
                Segment(true, 60.0, 2), Segment(false, 180.0, 2),
            ),
            segs,
        )
    }

    @Test
    fun segmentsSkipUnknownCharacters() {
        val segs = Morse.segments("#E", Timing(20), tagOffset = 10)
        assertEquals(listOf(Segment(true, 60.0, 11), Segment(false, 180.0, 11)), segs)
    }
}
