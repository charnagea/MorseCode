package com.charnagea.cwpractice.core

import org.junit.Assert.assertEquals
import org.junit.Test

class IambicKeyerTest {

    private class Recorder : IambicKeyer.Listener {
        val elements = StringBuilder()
        val tones = mutableListOf<Pair<Long, Boolean>>()
        var idleAt: Long? = null
        var now = 0L
        override fun tone(on: Boolean) { tones += now to on }
        override fun element(symbol: Char) { elements.append(symbol) }
        override fun idle(toneOffAt: Long) { idleAt = toneOffAt }
    }

    private data class Ev(val t: Long, val dit: Boolean, val down: Boolean)

    private fun dit(t: Long, down: Boolean) = Ev(t, true, down)
    private fun dah(t: Long, down: Boolean) = Ev(t, false, down)

    /** Drives the keyer through [events] with a simulated clock, ticking exactly when it asks. */
    private fun run(mode: IambicKeyer.Mode, unitMs: Double, vararg events: Ev): Recorder {
        val rec = Recorder()
        val keyer = IambicKeyer(rec).also { it.mode = mode }
        val evs = events.sortedBy { it.t }
        var i = 0
        var now = 0L
        var guard = 0
        while (guard++ < 10_000) {
            while (i < evs.size && evs[i].t <= now) {
                keyer.paddle(evs[i].dit, evs[i].down, evs[i].t)
                i++
            }
            rec.now = now
            val next = keyer.tick(now, unitMs)
            val nextEvent = evs.getOrNull(i)?.t
            now = listOfNotNull(next, nextEvent).minOrNull() ?: break
        }
        return rec
    }

    @Test
    fun quickTapSendsOneDit() {
        val r = run(IambicKeyer.Mode.B, 60.0, dit(0, true), dit(30, false))
        assertEquals(".", r.elements.toString())
        assertEquals(60L, r.idleAt)
    }

    @Test
    fun holdingDahRepeatsDahs() {
        val r = run(IambicKeyer.Mode.B, 60.0, dah(0, true), dah(400, false))
        assertEquals("--", r.elements.toString())
        assertEquals(420L, r.idleAt)
    }

    @Test
    fun toneLengthsAreExact() {
        val r = run(IambicKeyer.Mode.B, 50.0, dah(0, true), dah(10, false))
        assertEquals(listOf(0L to true, 150L to false), r.tones)
    }

    @Test
    fun squeezeReleaseInModeBAddsOneElement() {
        val r = run(IambicKeyer.Mode.B, 60.0, dit(0, true), dah(10, true), dit(290, false), dah(290, false))
        assertEquals(".-.", r.elements.toString())
    }

    @Test
    fun squeezeReleaseInModeAStops() {
        val r = run(IambicKeyer.Mode.A, 60.0, dit(0, true), dah(10, true), dit(290, false), dah(290, false))
        assertEquals(".-", r.elements.toString())
    }

    @Test
    fun squeezeForLetterCInModeB() {
        val r = run(IambicKeyer.Mode.B, 60.0, dah(0, true), dit(5, true), dah(400, false), dit(400, false))
        assertEquals("-.-.", r.elements.toString())
    }

    @Test
    fun tappingTheOtherPaddleIsRemembered() {
        val r = run(IambicKeyer.Mode.A, 60.0, dah(0, true), dit(50, true), dit(70, false), dah(150, false))
        assertEquals("-.", r.elements.toString())
    }

    @Test
    fun secondTapDuringTheGapIsNotLost() {
        val r = run(IambicKeyer.Mode.B, 60.0, dit(0, true), dit(20, false), dit(80, true), dit(90, false))
        assertEquals("..", r.elements.toString())
    }
}
