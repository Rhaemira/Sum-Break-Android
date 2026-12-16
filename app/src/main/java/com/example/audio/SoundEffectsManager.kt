package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh

/**
 * High-clarity 44.1 kHz procedural PCM synthesizer producing warm Apple-inspired marimba,
 * glass-celesta, and crystalline chimes with soft-clipped harmonic layering.
 */
class SoundEffectsManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var isEnabled: Boolean = true

    private val sampleRate = 44100

    fun playTilePickup() {
        if (!isEnabled) return
        scope.launch {
            // Crisp tactile glassy tap
            val len = (sampleRate * 0.055).toInt()
            val buffer = ShortArray(len)
            var phase = 0.0
            for (i in 0 until len) {
                val t = i.toDouble() / sampleRate
                val p = i.toDouble() / len
                val freq = 760.0 + 320.0 * p
                phase += 2.0 * PI * freq / sampleRate
                val env = (1.0 - exp(-t * 450.0)) * exp(-t * 58.0)
                val body = sin(phase) + 0.25 * sin(phase * 2.0)
                val sample = tanh(body * 0.85) * env * 0.24
                buffer[i] = toPcm16(sample)
            }
            playPcmBuffer(buffer)
        }
    }

    fun playTileHoverSnap() {
        if (!isEnabled) return
        scope.launch {
            val len = (sampleRate * 0.032).toInt()
            val buffer = ShortArray(len)
            for (i in 0 until len) {
                val t = i.toDouble() / sampleRate
                val env = (1.0 - exp(-t * 600.0)) * exp(-t * 95.0)
                val wave = sin(2.0 * PI * 1180.0 * t) * 0.7 + sin(2.0 * PI * 1770.0 * t) * 0.3
                buffer[i] = toPcm16(wave * env * 0.16)
            }
            playPcmBuffer(buffer)
        }
    }

    fun playMerge(resultValue: Int, combo: Int, isWildcard: Boolean) {
        if (!isEnabled) return
        scope.launch {
            if (isWildcard) {
                playArpeggio(
                    freqs = doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1046.50),
                    stepSec = 0.042,
                    noteTailSec = 0.28,
                    volume = 0.34,
                )
            } else {
                // Warm Lydian pentatonic ladder synced to tile power & combo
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
                val tierIndex = (Integer.numberOfTrailingZeros(resultValue.coerceAtLeast(1)) + (combo - 1).coerceAtLeast(0))
                    .coerceIn(0, scale.lastIndex)
                val root = scale[tierIndex]
                playMarimbaChord(
                    freqs = doubleArrayOf(root, root * 1.5, root * 2.0),
                    weights = doubleArrayOf(1.0, 0.48, 0.22),
                    durationMs = 210,
                    volume = 0.32,
                )
            }
        }
    }

    fun playUndo() {
        if (!isEnabled) return
        scope.launch {
            playArpeggio(
                freqs = doubleArrayOf(587.33, 440.00),
                stepSec = 0.045,
                noteTailSec = 0.14,
                volume = 0.22,
            )
        }
    }

    fun playInvalidDrop() {
        if (!isEnabled) return
        scope.launch {
            val len = (sampleRate * 0.12).toInt()
            val buffer = ShortArray(len)
            var phase = 0.0
            for (i in 0 until len) {
                val t = i.toDouble() / sampleRate
                val p = i.toDouble() / len
                val freq = 185.0 - 55.0 * p
                phase += 2.0 * PI * freq / sampleRate
                val env = (1.0 - exp(-t * 280.0)) * exp(-t * 26.0)
                val wave = sin(phase) + 0.3 * sin(phase * 1.5)
                buffer[i] = toPcm16(tanh(wave) * env * 0.25)
            }
            playPcmBuffer(buffer)
        }
    }

    fun playHintPing() {
        if (!isEnabled) return
        scope.launch {
            playArpeggio(
                freqs = doubleArrayOf(659.25, 987.77, 1318.51),
                stepSec = 0.055,
                noteTailSec = 0.26,
                volume = 0.26,
            )
        }
    }

    fun playSolutionFound() {
        if (!isEnabled) return
        scope.launch {
            playArpeggio(
                freqs = doubleArrayOf(587.33, 739.99, 880.00, 1174.66),
                stepSec = 0.05,
                noteTailSec = 0.34,
                volume = 0.30,
            )
        }
    }

    fun playStepTick(stepIndex: Int) {
        if (!isEnabled) return
        scope.launch {
            val notes = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.00, 1046.50)
            val freq = notes[stepIndex.coerceAtLeast(0) % notes.size]
            playMarimbaChord(
                freqs = doubleArrayOf(freq, freq * 2.0),
                weights = doubleArrayOf(1.0, 0.3),
                durationMs = 130,
                volume = 0.22,
            )
        }
    }

    fun playDeadEnd() {
        if (!isEnabled) return
        scope.launch {
            playArpeggio(
                freqs = doubleArrayOf(311.13, 233.08),
                stepSec = 0.09,
                noteTailSec = 0.28,
                volume = 0.24,
            )
        }
    }

    fun playVictoryFanfare() {
        if (!isEnabled) return
        scope.launch {
            playArpeggio(
                freqs = doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1174.66, 1567.98),
                stepSec = 0.068,
                noteTailSec = 0.58,
                volume = 0.36,
            )
        }
    }

    private fun playMarimbaChord(
        freqs: DoubleArray,
        weights: DoubleArray,
        durationMs: Int,
        volume: Double,
    ) {
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(256)
        val buffer = ShortArray(numSamples)
        val weightSum = weights.sum().coerceAtLeast(1.0)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / numSamples
            val attack = 1.0 - exp(-t * 360.0)
            val decay = (1.0 - progress).pow(1.25) * exp(-t * 8.5)
            var sum = 0.0
            for (idx in freqs.indices) {
                val f = freqs[idx]
                val w = weights.getOrElse(idx) { 0.4 }
                // Warm fundamental + slight 2nd harmonic + gentle 4th-harmonic bell shimmer at attack
                val osc = sin(2.0 * PI * f * t) +
                    0.26 * sin(2.0 * PI * f * 2.0 * t) * exp(-t * 14.0) +
                    0.08 * sin(2.0 * PI * f * 4.0 * t) * exp(-t * 32.0)
                sum += osc * w
            }
            val sample = tanh((sum / weightSum) * 1.1) * attack * decay * volume
            buffer[i] = toPcm16(sample)
        }
        playPcmBuffer(buffer)
    }

    private fun playArpeggio(
        freqs: DoubleArray,
        stepSec: Double,
        noteTailSec: Double,
        volume: Double,
    ) {
        val stepSamples = (sampleRate * stepSec).toInt()
        val tailSamples = (sampleRate * noteTailSec).toInt()
        val totalSamples = (stepSamples * (freqs.size - 1).coerceAtLeast(0)) + tailSamples
        val mix = DoubleArray(totalSamples)

        freqs.forEachIndexed { idx, freq ->
            val start = idx * stepSamples
            val len = if (idx == freqs.lastIndex) tailSamples else (sampleRate * (noteTailSec * 0.72)).toInt()
            for (i in 0 until len) {
                val pos = start + i
                if (pos >= totalSamples) break
                val t = i.toDouble() / sampleRate
                val env = (1.0 - exp(-t * 320.0)) * exp(-t * 7.2)
                val wave = sin(2.0 * PI * freq * t) +
                    0.28 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 12.0)
                mix[pos] += wave * env
            }
        }

        val buffer = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            buffer[i] = toPcm16(tanh(mix[i] * 0.65) * volume)
        }
        playPcmBuffer(buffer)
    }

    private fun toPcm16(sample: Double): Short =
        (sample * Short.MAX_VALUE).toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()

    private fun playPcmBuffer(buffer: ShortArray) {
        runCatching {
            val track = AudioTrack.Builder()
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
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()
            val sleepMs = ((buffer.size.toDouble() / sampleRate) * 1000.0).toLong() + 35L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        }
    }
}
