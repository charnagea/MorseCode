package com.charnagea.cwpractice.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Process
import com.charnagea.cwpractice.core.Segment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Sidetone generator. A background thread streams a sine wave to a low-latency
 * AudioTrack, gated either by [keyDown] (live keying) or by a queue of timed
 * [Segment]s (playing text). Edges are shaped over a few milliseconds so the
 * tone starts and stops without clicks.
 */
class ToneEngine {

    @Volatile var frequencyHz: Double = 600.0
    @Volatile var volume: Float = 0.7f
    @Volatile var keyDown: Boolean = false

    private class Queued(val generation: Int, val segment: Segment)

    private val queue = ConcurrentLinkedQueue<Queued>()
    /** Bumped by [stopPlayback]; queued segments from an older generation are dropped. */
    @Volatile private var generation = 0
    @Volatile private var running = false
    private var thread: Thread? = null

    private val _playingTag = MutableStateFlow(-1)

    /** Tag of the queued segment now sounding, or -1 when nothing is queued. */
    val playingTag: StateFlow<Int> = _playingTag.asStateFlow()

    val isPlayingQueue: Boolean get() = _playingTag.value >= 0 || queue.isNotEmpty()

    fun enqueue(segments: List<Segment>) {
        val g = generation
        for (s in segments) queue.add(Queued(g, s))
    }

    /** Stop queued playback straight away (call from the main thread). */
    fun stopPlayback() {
        generation += 1
        queue.clear()
    }

    @Synchronized
    fun start() {
        if (running) return
        running = true
        thread = Thread({ runLoop() }, "sidetone").also { it.start() }
    }

    @Synchronized
    fun stop() {
        running = false
        keyDown = false
        thread?.join(500)
        thread = null
        queue.clear()
        _playingTag.value = -1
    }

    private fun runLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val sampleRate = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC).takeIf { it > 0 } ?: 48000
        val minBytes = AudioTrack.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(1024)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(minBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
        } catch (e: Exception) {
            running = false
            return
        }

        val chunk = 128
        val buffer = ShortArray(chunk)
        val rampStep = 1.0 / (sampleRate * RAMP_SECONDS)
        var phase = 0.0
        var envelope = 0.0
        var segment: Queued? = null
        var segmentLeft = 0L
        var lastTag = -1

        try {
            track.play()
            while (running) {
                val gen = generation
                if (segment != null && segment.generation != gen) {
                    segment = null
                    segmentLeft = 0
                }
                val step = 2.0 * PI * frequencyHz / sampleRate
                val vol = volume.toDouble().coerceIn(0.0, 1.0)
                for (i in 0 until chunk) {
                    if (segment != null && segmentLeft <= 0) segment = null
                    if (segment == null) {
                        var next = queue.poll()
                        while (next != null && next.generation != gen) next = queue.poll()
                        if (next != null) {
                            segment = next
                            segmentLeft = (next.segment.ms * sampleRate / 1000.0).toLong()
                            if (next.segment.tag != lastTag) {
                                lastTag = next.segment.tag
                                _playingTag.value = next.segment.tag
                            }
                        } else if (lastTag != -1) {
                            lastTag = -1
                            _playingTag.value = -1
                        }
                    }
                    val seg = segment
                    val on = if (seg != null) {
                        segmentLeft--
                        seg.segment.on
                    } else {
                        keyDown
                    }
                    envelope = if (on) min(1.0, envelope + rampStep) else max(0.0, envelope - rampStep)
                    // Smoothstep keeps the edges soft (no key clicks).
                    val shaped = envelope * envelope * (3 - 2 * envelope)
                    buffer[i] = (sin(phase) * shaped * vol * 32000).toInt().toShort()
                    phase += step
                    if (phase > 2 * PI) phase -= 2 * PI
                }
                track.write(buffer, 0, chunk)
            }
        } catch (e: Exception) {
            // Audio device went away; just stop.
        } finally {
            try { track.stop() } catch (e: Exception) {}
            track.release()
            _playingTag.value = -1
        }
    }

    private companion object {
        const val RAMP_SECONDS = 0.005
    }
}
