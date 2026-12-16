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

/**
 * Procedural zero-dependency 16-bit PCM synthesizer for tactile Sum Break sound effects.
 * All audio synthesis runs asynchronously on [Dispatchers.Default] and degrades safely if
 * the host device/emulator lacks an audio mixer.
 */
class SoundEffectsManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    var isEnabled: Boolean = true

    private val sampleRate = 22050

    fun playTilePickup() {
        if (!isEnabled) return
        playTone(baseFreq = 520.0, endFreq = 660.0, durationMs = 55, volume = 0.25f)
    }

    fun playMerge(resultValue: Int, combo: Int, isWildcard: Boolean) {
        if (!isEnabled) return
        scope.launch {
            if (isWildcard) {
                playSynthesizedChord(doubleArrayOf(523.25, 659.25, 783.99, 1046.50), durationMs = 230, volume = 0.34f)
            } else {
                // Ascend along a warm pentatonic scale with combo & tile tier
                val scale = doubleArrayOf(261.63, 293.66, 329.63, 392.00, 440.00, 523.25, 587.33, 659.25, 783.99, 880.00, 1046.50)
                val tierIndex = (Integer.numberOfTrailingZeros(resultValue.coerceAtLeast(1)) + combo - 1)
                    .coerceIn(0, scale.lastIndex)
                val root = scale[tierIndex]
                playSynthesizedChord(doubleArrayOf(root, root * 1.5), durationMs = 155, volume = 0.30f)
            }
        }
    }

    fun playUndo() {
        if (!isEnabled) return
        playTone(baseFreq = 460.0, endFreq = 290.0, durationMs = 95, volume = 0.22f)
    }

    fun playInvalidDrop() {
        if (!isEnabled) return
        playTone(baseFreq = 165.0, endFreq = 115.0, durationMs = 110, volume = 0.24f)
    }

    fun playHintPing() {
        if (!isEnabled) return
        scope.launch {
            playSynthesizedChord(doubleArrayOf(659.25, 987.77, 1318.51), durationMs = 200, volume = 0.26f)
        }
    }

    fun playDeadEnd() {
        if (!isEnabled) return
        scope.launch {
            playSynthesizedChord(doubleArrayOf(220.0, 207.65), durationMs = 240, volume = 0.24f)
        }
    }

    fun playVictoryFanfare() {
        if (!isEnabled) return
        scope.launch {
            val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
            val stepSamples = (sampleRate * 0.09).toInt()
            val tailSamples = (sampleRate * 0.45).toInt()
            val totalSamples = stepSamples * notes.size + tailSamples
            val buffer = ShortArray(totalSamples)

            notes.forEachIndexed { idx, freq ->
                val start = idx * stepSamples
                val len = if (idx == notes.lastIndex) tailSamples else (sampleRate * 0.18).toInt()
                for (i in 0 until len) {
                    val pos = start + i
                    if (pos >= totalSamples) break
                    val t = i.toDouble() / sampleRate
                    val env = exp(-t * 6.5) * (1.0 - exp(-t * 120.0))
                    val wave = (sin(2.0 * PI * freq * t) + 0.35 * sin(2.0 * PI * freq * 2.0 * t)) * env
                    val mixed = buffer[pos] + (wave * 0.28 * Short.MAX_VALUE).toInt()
                    buffer[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            playPcmBuffer(buffer)
        }
    }

    private fun playTone(baseFreq: Double, endFreq: Double, durationMs: Int, volume: Float) {
        scope.launch {
            val numSamples = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(128)
            val buffer = ShortArray(numSamples)
            var phase = 0.0
            for (i in 0 until numSamples) {
                val progress = i.toDouble() / numSamples
                val freq = baseFreq + (endFreq - baseFreq) * progress
                phase += 2.0 * PI * freq / sampleRate
                val attack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
                val decay = (1.0 - progress).pow(1.6)
                val sample = sin(phase) * attack * decay * volume
                buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            playPcmBuffer(buffer)
        }
    }

    private fun playSynthesizedChord(freqs: DoubleArray, durationMs: Int, volume: Float) {
        val numSamples = (sampleRate * (durationMs / 1000.0)).toInt().coerceAtLeast(128)
        val buffer = ShortArray(numSamples)
        val norm = volume / freqs.size.coerceAtLeast(1)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / sampleRate
            val progress = i.toDouble() / numSamples
            val attack = (1.0 - exp(-t * 140.0))
            val decay = (1.0 - progress).pow(1.4) * exp(-t * 5.0)
            var sum = 0.0
            for (f in freqs) {
                sum += sin(2.0 * PI * f * t) + 0.2 * sin(2.0 * PI * f * 2.0 * t)
            }
            val sample = sum * attack * decay * norm
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        playPcmBuffer(buffer)
    }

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
            val sleepMs = ((buffer.size.toDouble() / sampleRate) * 1000.0).toLong() + 30L
            Thread.sleep(sleepMs)
            track.stop()
            track.release()
        }
    }
}
