package com.charnagea.cwpractice.audio

import android.os.SystemClock
import com.charnagea.cwpractice.core.IambicKeyer
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Runs an [IambicKeyer] on its own thread with real time, so element timing
 * doesn't depend on how busy the screen is.
 */
class KeyerDriver(
    listener: IambicKeyer.Listener,
    private val unitMs: () -> Double,
) {
    private val keyer = IambicKeyer(listener)
    private val lock = ReentrantLock()
    private val wake = lock.newCondition()
    @Volatile private var running = false
    private var thread: Thread? = null

    var mode: IambicKeyer.Mode
        get() = lock.withLock { keyer.mode }
        set(value) = lock.withLock { keyer.mode = value }

    fun paddle(dit: Boolean, down: Boolean) {
        lock.withLock {
            keyer.paddle(dit, down, SystemClock.uptimeMillis())
            wake.signal()
        }
    }

    fun releaseAll() {
        lock.withLock {
            keyer.releaseAll()
            wake.signal()
        }
    }

    fun start() {
        lock.withLock {
            if (running) return
            running = true
        }
        thread = Thread({ loop() }, "keyer").also {
            it.priority = Thread.MAX_PRIORITY
            it.start()
        }
    }

    fun stop() {
        lock.withLock {
            running = false
            keyer.releaseAll()
            wake.signalAll()
        }
        thread?.join(500)
        thread = null
    }

    private fun loop() {
        lock.withLock {
            while (running) {
                val now = SystemClock.uptimeMillis()
                val next = keyer.tick(now, unitMs())
                if (next == null) {
                    wake.await()
                } else {
                    val waitMs = next - now
                    if (waitMs > 0) wake.await(waitMs, TimeUnit.MILLISECONDS)
                }
            }
        }
    }
}
