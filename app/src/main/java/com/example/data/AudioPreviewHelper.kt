package com.example.data

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object AudioPreviewHelper {
    suspend fun playBeatPreview(track: MusicTrack, durationMs: Int = 2200) =
        withContext(Dispatchers.IO) {
            val sampleRate = 22050
            val numSamples = (sampleRate * (durationMs / 1000.0)).toInt()
            val samples = ShortArray(numSamples)
            val beatPeriodSec = 60.0 / track.bpm.coerceIn(60, 180)
            for (i in 0 until numSamples) {
                val t = i.toDouble() / sampleRate
                val posInBeat = t % beatPeriodSec
                val kickEnv = exp(-posInBeat * 14.0)
                val kick = sin(2.0 * PI * (60.0 + 70.0 * exp(-posInBeat * 22.0)) * posInBeat) * kickEnv
                val chord = (sin(2.0 * PI * track.baseFreqHz * t) +
                    sin(2.0 * PI * (track.baseFreqHz * 1.25) * t) +
                    sin(2.0 * PI * (track.baseFreqHz * 1.5) * t)) * 0.14
                val fadeOut = ((numSamples - i).toDouble() / (sampleRate * 0.25)).coerceIn(0.0, 1.0)
                val sample = ((kick * 0.45 + chord) * fadeOut).coerceIn(-0.95, 0.95)
                samples[i] = (sample * Short.MAX_VALUE).toInt().toShort()
            }

            try {
                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(samples.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(samples, 0, samples.size)
                audioTrack.play()
                Thread.sleep(durationMs.toLong() + 100L)
                audioTrack.stop()
                audioTrack.release()
            } catch (_: Exception) {
                // Silent fail on headless/muted audio environments
            }
        }
}
