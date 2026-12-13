package com.charnagea.cwpractice.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DrillsTest {

    @Test
    fun everythingDrillsProduceIsSendable() {
        val random = Random(42)
        for (kind in DrillKind.values()) {
            repeat(200) {
                val item = Drills.next(kind, 5, random)
                assertTrue("$kind: '$item'", item.isNotEmpty())
                assertTrue("$kind: '$item'", item.all { Morse.encode(it) != null })
            }
        }
    }

    @Test
    fun groupsHaveTheRequestedLength() {
        assertEquals(7, Drills.next(DrillKind.LETTERS, 7, Random(1)).length)
        assertTrue(Drills.next(DrillKind.LETTERS, 5, Random(1)).all { it in 'A'..'Z' })
    }

    @Test
    fun callsignsLookLikeCallsigns() {
        val random = Random(7)
        repeat(100) {
            val call = Drills.callsign(random)
            assertTrue(call, Regex("^[A-Z0-9]{1,3}[0-9][A-Z]{1,3}$").matches(call))
        }
    }

    @Test
    fun compareMarksEachCharacter() {
        assertEquals(listOf(true, false, true, false), Drills.compare("ABCD", "axc"))
        assertEquals(listOf(true, true), Drills.compare("CQ", " cq "))
    }
}
