package com.charnagea.cwpractice.core

import kotlin.math.roundToLong

/**
 * Iambic paddle keyer, written as a plain state machine so it can be tested
 * without real time. Feed it paddle presses with [paddle] and call [tick] at
 * (or soon after) the time it asks for. It reports the tone and each element
 * it sends through [Listener]. All times are milliseconds on one clock.
 *
 * - Hold the dit paddle: dits. Hold the dah paddle: dahs.
 * - Squeeze both: alternating dit-dah (or dah-dit, depending which came first).
 * - Tapping the other paddle while an element is sounding queues it (paddle memory).
 * - [Mode.B]: letting go of a squeeze adds one more opposite element; [Mode.A] stops at once.
 */
class IambicKeyer(private val listener: Listener) {

    interface Listener {
        fun tone(on: Boolean)
        fun element(symbol: Char)
        /** The keyer has gone quiet; the last tone ended at [toneOffAt]. */
        fun idle(toneOffAt: Long)
    }

    enum class Mode { A, B }

    var mode: Mode = Mode.B

    private var ditDown = false
    private var dahDown = false
    private var ditPressedAt = 0L
    private var dahPressedAt = 0L
    private var ditLatch = false
    private var dahLatch = false

    private enum class Phase { IDLE, TONE, SPACE }

    private var phase = Phase.IDLE
    private var current = '.'
    private var squeezedAtStart = false
    private var toneEndsAt = 0L
    private var spaceEndsAt = 0L

    val isIdle: Boolean get() = phase == Phase.IDLE

    /** A paddle went down or up at time [at]. */
    fun paddle(dit: Boolean, down: Boolean, at: Long) {
        if (dit) {
            ditDown = down
            if (down) { ditPressedAt = at; ditLatch = true }
        } else {
            dahDown = down
            if (down) { dahPressedAt = at; dahLatch = true }
        }
    }

    /** Forget all paddle state (e.g. when switching screens). */
    fun releaseAll() {
        ditDown = false; dahDown = false; ditLatch = false; dahLatch = false
    }

    /**
     * Run the keyer up to time [now], sending elements [unitMs] long.
     * Returns when it next needs a tick, or null when it is idle and waiting for a paddle.
     */
    fun tick(now: Long, unitMs: Double): Long? {
        while (true) {
            when (phase) {
                Phase.IDLE -> {
                    val first = firstElement() ?: return null
                    start(first, now, unitMs)
                }
                Phase.TONE -> {
                    if (now < toneEndsAt) return toneEndsAt
                    listener.tone(false)
                    phase = Phase.SPACE
                }
                Phase.SPACE -> {
                    if (now < spaceEndsAt) return spaceEndsAt
                    if (mode == Mode.A && squeezedAtStart && !ditDown && !dahDown) {
                        ditLatch = false; dahLatch = false
                    }
                    val next = nextAfter(current)
                    if (next == null) {
                        phase = Phase.IDLE
                        ditLatch = false; dahLatch = false
                        listener.idle(toneEndsAt)
                        return null
                    }
                    // Keep the rhythm exactly, unless we were woken very late.
                    val startAt = if (now - spaceEndsAt < unitMs) spaceEndsAt else now
                    start(next, startAt, unitMs)
                }
            }
        }
    }

    private fun firstElement(): Char? {
        val dit = ditDown || ditLatch
        val dah = dahDown || dahLatch
        return when {
            dit && dah -> if (ditPressedAt <= dahPressedAt) '.' else '-'
            dit -> '.'
            dah -> '-'
            else -> null
        }
    }

    private fun nextAfter(e: Char): Char? {
        val oppositeWanted = if (e == '.') dahLatch || dahDown else ditLatch || ditDown
        if (oppositeWanted) return if (e == '.') '-' else '.'
        val sameWanted = if (e == '.') ditLatch || ditDown else dahLatch || dahDown
        if (sameWanted) return e
        return null
    }

    private fun start(e: Char, at: Long, unitMs: Double) {
        current = e
        val oppositeDown = if (e == '.') dahDown else ditDown
        squeezedAtStart = oppositeDown
        if (e == '.') {
            ditLatch = false
            if (oppositeDown) dahLatch = true
        } else {
            dahLatch = false
            if (oppositeDown) ditLatch = true
        }
        val len = if (e == '-') 3 * unitMs else unitMs
        toneEndsAt = at + len.roundToLong()
        spaceEndsAt = toneEndsAt + unitMs.roundToLong()
        phase = Phase.TONE
        listener.element(e)
        listener.tone(true)
    }
}
