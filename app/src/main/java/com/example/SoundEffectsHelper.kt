package com.example

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

object SoundEffectsHelper {
    private val scope = CoroutineScope(Dispatchers.Default)

    fun playHorn(muted: Boolean) {
        if (muted) return
        playTone(listOf(340.0 to 220, 425.0 to 220), volume = 0.25)
    }

    fun playPass(muted: Boolean) {
        if (muted) return
        playTone(listOf(523.0 to 90, 659.0 to 90, 784.0 to 160), sequential = true, volume = 0.22)
    }

    fun playFail(muted: Boolean) {
        if (muted) return
        playTone(listOf(180.0 to 280), volume = 0.28)
    }

    private fun playTone(
        notes: List<Pair<Double, Int>>,
        sequential: Boolean = false,
        volume: Double = 0.2
    ) {
        scope.launch {
            try {
                val sampleRate = 22050
                val totalMs = if (sequential) notes.sumOf { it.second } else (notes.maxOfOrNull { it.second } ?: 200)
                val totalSamples = (sampleRate * totalMs) / 1000
                val buffer = ShortArray(totalSamples)

                if (sequential) {
                    var offset = 0
                    for ((freq, ms) in notes) {
                        val count = (sampleRate * ms) / 1000
                        for (i in 0 until count) {
                            if (offset + i >= totalSamples) break
                            val env = 1.0 - (i.toDouble() / count)
                            val sample = sin(2.0 * PI * freq * i / sampleRate) * volume * env * Short.MAX_VALUE
                            buffer[offset + i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        }
                        offset += count
                    }
                } else {
                    for (i in 0 until totalSamples) {
                        val env = 1.0 - (i.toDouble() / totalSamples) * 0.6
                        var sum = 0.0
                        for ((freq, _) in notes) {
                            sum += sin(2.0 * PI * freq * i / sampleRate)
                        }
                        val sample = (sum / notes.size) * volume * env * Short.MAX_VALUE
                        buffer[i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                }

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
                kotlinx.coroutines.delay(totalMs.toLong() + 60L)
                track.stop()
                track.release()
            } catch (_: Exception) {}
        }
    }
}
