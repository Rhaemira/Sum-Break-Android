package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Low-latency 44.1 kHz polyphonic PCM synthesizer backed by a persistent streaming AudioTrack
 * mixer. Overlapping tile taps, magnetic hover detents, Rhodes/marimba merge chords, and victory
 * arpeggios mix cleanly in float headroom with raised-cosine attack envelopes and soft clipping.
 */
class SoundEffectsManager {

    @Volatile
    var isEnabled: Boolean = true

    private val sampleRate = 44100
    private val voices = CopyOnWriteArrayList<SynthVoice>()
    private val engineLock = Any()

    @Volatile
    private var workerThread: Thread? = null

    @Volatile
    private var lastActivityMs: Long = 0L

    private interface SynthVoice {
        val totalSamples: Int
        var cursor: Int
        fun nextSample(): Double
    }

    private class ToneVoice(
        private val sampleRate: Int,
        durationSec: Double,
        private val startFreq: Double,
        private val endFreq: Double,
        private val amplitude: Double,
        private val harmonic2: Double = 0.24,
        private val harmonic3: Double = 0.08,
        private val attackMs: Double = 4.0,
        private val decayRate: Double = 9.5,
        private val chorusDetune: Double = 0.0,
        private val delaySamples: Int = 0,
    ) : SynthVoice {
        override val totalSamples: Int = delaySamples + (sampleRate * durationSec).toInt().coerceAtLeast(128)
        override var cursor: Int = 0

        private val activeLength = (totalSamples - delaySamples).coerceAtLeast(1)
        private val attackSamples = ((sampleRate * attackMs) / 1000.0).coerceAtLeast(1.0)
        private var phase1 = 0.0
        private var phase2 = 0.0

        override fun nextSample(): Double {
            val idx = cursor++
            if (idx < delaySamples) return 0.0
            val local = idx - delaySamples
            val t = local.toDouble() / sampleRate
            val progress = local.toDouble() / activeLength
            val freq = startFreq + (endFreq - startFreq) * progress
            val delta1 = (2.0 * PI * freq) / sampleRate
            phase1 += delta1

            val attackEnv = if (local < attackSamples) {
                0.5 * (1.0 - kotlin.math.cos(PI * local / attackSamples))
            } else {
                1.0
            }
            val fadeOut = if (local > activeLength - 180) {
                ((activeLength - local).toDouble() / 180.0).coerceIn(0.0, 1.0)
            } else {
                1.0
            }
            val decayEnv = exp(-t * decayRate)
            val env = attackEnv * decayEnv * fadeOut

            var wave = sin(phase1) +
                harmonic2 * sin(phase1 * 2.0) * exp(-t * (decayRate * 1.45)) +
                harmonic3 * sin(phase1 * 3.0) * exp(-t * (decayRate * 2.2))

            if (chorusDetune > 0.0) {
                phase2 += delta1 * (1.0 + chorusDetune)
                wave = (wave + 0.42 * sin(phase2)) * 0.78
            }
            return wave * env * amplitude
        }
    }

    fun playTilePickup() {
        if (!isEnabled) return
        // Crisp damped wood/glass tap + soft air transient
        enqueue(
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.065,
                startFreq = 320.0,
                endFreq = 540.0,
                amplitude = 0.22,
                harmonic2 = 0.18,
                harmonic3 = 0.05,
                attackMs = 2.0,
                decayRate = 55.0,
            ),
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.045,
                startFreq = 1480.0,
                endFreq = 1640.0,
                amplitude = 0.09,
                harmonic2 = 0.0,
                harmonic3 = 0.0,
                attackMs = 1.5,
                decayRate = 85.0,
            ),
        )
    }

    fun playTileHoverSnap() {
        if (!isEnabled) return
        // Precision iPhone-style magnetic detent tick
        enqueue(
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.028,
                startFreq = 1850.0,
                endFreq = 1320.0,
                amplitude = 0.11,
                harmonic2 = 0.12,
                harmonic3 = 0.0,
                attackMs = 1.0,
                decayRate = 120.0,
            ),
        )
    }

    fun playMerge(resultValue: Int, combo: Int, isWildcard: Boolean) {
        if (!isEnabled) return
        if (isWildcard) {
            val chord = doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1174.66)
            val batch = chord.mapIndexed { idx, f ->
                ToneVoice(
                    sampleRate = sampleRate,
                    durationSec = 0.34,
                    startFreq = f,
                    endFreq = f,
                    amplitude = 0.18,
                    harmonic2 = 0.30,
                    harmonic3 = 0.10,
                    attackMs = 4.0,
                    decayRate = 7.2,
                    chorusDetune = 0.0032,
                    delaySamples = (idx * 0.034 * sampleRate).toInt(),
                )
            }
            enqueue(*batch.toTypedArray())
            return
        }

        // Warm D-major9 / Lydian pentatonic ladder mapped to tile tier + combo chain
        val scale = doubleArrayOf(
            293.66, // D4
            329.63, // E4
            369.99, // F#4
            440.00, // A4
            493.88, // B4
            587.33, // D5
            659.25, // E5
            739.99, // F#5
            880.00, // A5
            987.77, // B5
            1174.66, // D6
        )
        val tierIdx = (Integer.numberOfTrailingZeros(resultValue.coerceAtLeast(1)) + (combo - 1).coerceAtLeast(0))
            .coerceIn(0, scale.lastIndex)
        val root = scale[tierIdx]
        val fifth = root * 1.4983
        val octave = root * 2.0

        enqueue(
            // Tactile mallet body
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.055,
                startFreq = 190.0,
                endFreq = 115.0,
                amplitude = 0.16,
                harmonic2 = 0.0,
                harmonic3 = 0.0,
                attackMs = 1.5,
                decayRate = 65.0,
            ),
            // Warm Rhodes/Marimba root
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.28,
                startFreq = root,
                endFreq = root,
                amplitude = 0.24,
                harmonic2 = 0.28,
                harmonic3 = 0.10,
                attackMs = 3.5,
                decayRate = 8.2,
                chorusDetune = 0.0028,
            ),
            // Harmonic fifth bloom
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.24,
                startFreq = fifth,
                endFreq = fifth,
                amplitude = 0.12,
                harmonic2 = 0.15,
                harmonic3 = 0.0,
                attackMs = 5.0,
                decayRate = 9.8,
                delaySamples = (0.012 * sampleRate).toInt(),
            ),
            // Glass octave shimmer
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.20,
                startFreq = octave,
                endFreq = octave,
                amplitude = 0.08,
                harmonic2 = 0.0,
                harmonic3 = 0.0,
                attackMs = 4.0,
                decayRate = 12.5,
                delaySamples = (0.018 * sampleRate).toInt(),
            ),
        )
    }

    fun playUndo() {
        if (!isEnabled) return
        enqueue(
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.12,
                startFreq = 587.33,
                endFreq = 587.33,
                amplitude = 0.16,
                attackMs = 3.0,
                decayRate = 16.0,
            ),
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.15,
                startFreq = 440.00,
                endFreq = 440.00,
                amplitude = 0.16,
                attackMs = 3.0,
                decayRate = 13.0,
                delaySamples = (0.038 * sampleRate).toInt(),
            ),
        )
    }

    fun playInvalidDrop() {
        if (!isEnabled) return
        enqueue(
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.11,
                startFreq = 165.0,
                endFreq = 92.0,
                amplitude = 0.20,
                harmonic2 = 0.22,
                harmonic3 = 0.0,
                attackMs = 2.5,
                decayRate = 28.0,
            ),
        )
    }

    fun playHintPing() {
        if (!isEnabled) return
        enqueue(
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.22,
                startFreq = 659.25,
                endFreq = 659.25,
                amplitude = 0.16,
                harmonic2 = 0.20,
                attackMs = 4.0,
                decayRate = 9.5,
                chorusDetune = 0.0025,
            ),
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.28,
                startFreq = 987.77,
                endFreq = 987.77,
                amplitude = 0.17,
                harmonic2 = 0.22,
                attackMs = 4.0,
                decayRate = 8.0,
                chorusDetune = 0.0025,
                delaySamples = (0.055 * sampleRate).toInt(),
            ),
        )
    }

    fun playSolutionFound() {
        if (!isEnabled) return
        val notes = doubleArrayOf(587.33, 739.99, 880.00, 1174.66)
        val batch = notes.mapIndexed { idx, f ->
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.32,
                startFreq = f,
                endFreq = f,
                amplitude = 0.17,
                harmonic2 = 0.24,
                attackMs = 4.0,
                decayRate = 7.8,
                chorusDetune = 0.003,
                delaySamples = (idx * 0.045 * sampleRate).toInt(),
            )
        }
        enqueue(*batch.toTypedArray())
    }

    fun playStepTick(stepIndex: Int) {
        if (!isEnabled) return
        val notes = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50)
        val f = notes[stepIndex.coerceAtLeast(0) % notes.size]
        enqueue(
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.15,
                startFreq = f,
                endFreq = f,
                amplitude = 0.16,
                harmonic2 = 0.22,
                attackMs = 3.0,
                decayRate = 14.0,
            ),
        )
    }

    fun playDeadEnd() {
        if (!isEnabled) return
        enqueue(
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.20,
                startFreq = 329.63,
                endFreq = 329.63,
                amplitude = 0.16,
                harmonic2 = 0.18,
                attackMs = 5.0,
                decayRate = 10.0,
            ),
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = 0.28,
                startFreq = 246.94,
                endFreq = 246.94,
                amplitude = 0.17,
                harmonic2 = 0.18,
                attackMs = 5.0,
                decayRate = 8.0,
                delaySamples = (0.08 * sampleRate).toInt(),
            ),
        )
    }

    fun playVictoryFanfare() {
        if (!isEnabled) return
        // Lush Dmaj9 celebratory arpeggio with sustained celesta tail
        val notes = doubleArrayOf(587.33, 739.99, 880.00, 1108.73, 1318.51, 1760.00)
        val batch = notes.mapIndexed { idx, f ->
            ToneVoice(
                sampleRate = sampleRate,
                durationSec = if (idx == notes.lastIndex) 0.65 else 0.42,
                startFreq = f,
                endFreq = f,
                amplitude = if (idx == notes.lastIndex) 0.22 else 0.17,
                harmonic2 = 0.26,
                harmonic3 = 0.08,
                attackMs = 4.5,
                decayRate = if (idx == notes.lastIndex) 4.8 else 6.8,
                chorusDetune = 0.0035,
                delaySamples = (idx * 0.062 * sampleRate).toInt(),
            )
        }
        enqueue(*batch.toTypedArray())
    }

    private fun enqueue(vararg newVoices: SynthVoice) {
        if (voices.size > 32) {
            voices.clear()
        }
        voices.addAll(newVoices)
        lastActivityMs = System.currentTimeMillis()
        ensureMixerRunning()
    }

    private fun ensureMixerRunning() {
        val current = workerThread
        if (current != null && current.isAlive) return
        synchronized(engineLock) {
            val existing = workerThread
            if (existing != null && existing.isAlive) return
            val t = Thread({
                runMixerLoop()
            }, "SumBreakAudioMixer").apply {
                isDaemon = true
                priority = Thread.MAX_PRIORITY - 1
            }
            workerThread = t
            t.start()
        }
    }

    private fun runMixerLoop() {
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)
            val chunkSamples = min(1024, (minBuf / 2).coerceAtLeast(512))
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, chunkSamples * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) return
            track.play()

            val pcm = ShortArray(chunkSamples)
            while (true) {
                val now = System.currentTimeMillis()
                if (voices.isEmpty() && now - lastActivityMs > 1800L) {
                    break
                }
                if (voices.isEmpty()) {
                    pcm.fill(0)
                    track.write(pcm, 0, chunkSamples)
                    continue
                }

                val active = voices.toList()
                val completed = mutableListOf<SynthVoice>()
                for (i in 0 until chunkSamples) {
                    var sum = 0.0
                    for (v in active) {
                        if (v.cursor < v.totalSamples) {
                            sum += v.nextSample()
                        }
                    }
                    val limited = tanh(sum)
                    pcm[i] = (limited * Short.MAX_VALUE)
                        .toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                }
                for (v in active) {
                    if (v.cursor >= v.totalSamples) {
                        completed.add(v)
                    }
                }
                if (completed.isNotEmpty()) {
                    voices.removeAll(completed.toSet())
                }
                lastActivityMs = System.currentTimeMillis()
                track.write(pcm, 0, chunkSamples)
            }
        } catch (_: Throwable) {
            // Audio device unavailable (e.g., Robolectric/headless JVM)
        } finally {
            runCatching { track?.pause() }
            runCatching { track?.flush() }
            runCatching { track?.stop() }
            runCatching { track?.release() }
            synchronized(engineLock) {
                workerThread = null
                if (voices.isNotEmpty()) {
                    ensureMixerRunning()
                }
            }
        }
    }

    fun release() {
        isEnabled = false
        voices.clear()
        lastActivityMs = 0L
        synchronized(engineLock) {
            workerThread?.interrupt()
        }
    }
}
