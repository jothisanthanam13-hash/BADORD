package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Offline pure-PCM sine-wave oscillator beep synthesizer (Android equivalent of Web Audio API oscillator).
 * Generates clean minimalist audio cues for Drill Interval Timer countdown, work, rest, and completion
 * with zero external audio assets or network calls.
 */
class ToneBeepEngine {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    fun playCountdownBeep() {
        playTone(frequencyHz = 660.0, durationMs = 100, volume = 0.35f)
    }

    fun playWorkStartBeep() {
        playTone(frequencyHz = 1046.5, durationMs = 230, volume = 0.45f)
    }

    fun playRestStartBeep() {
        playTone(frequencyHz = 523.25, durationMs = 210, volume = 0.40f)
    }

    fun playCompleteChime() {
        scope.launch {
            playToneBlocking(frequencyHz = 783.99, durationMs = 140, volume = 0.42f)
            playToneBlocking(frequencyHz = 1046.5, durationMs = 260, volume = 0.45f)
        }
    }

    fun release() {
        scope.cancel()
    }

    private fun playTone(frequencyHz: Double, durationMs: Int, volume: Float) {
        scope.launch {
            playToneBlocking(frequencyHz, durationMs, volume)
        }
    }

    private fun playToneBlocking(frequencyHz: Double, durationMs: Int, volume: Float) {
        runCatching {
            val numSamples = (sampleRate * durationMs / 1000).coerceAtLeast(1)
            val samples = ShortArray(numSamples)
            val fadeSamples = (sampleRate * 0.012).toInt().coerceAtMost(numSamples / 3)

            for (i in 0 until numSamples) {
                val env = when {
                    i < fadeSamples -> i.toFloat() / fadeSamples.coerceAtLeast(1)
                    i > numSamples - fadeSamples -> (numSamples - i).toFloat() / fadeSamples.coerceAtLeast(1)
                    else -> 1f
                }
                val angle = 2.0 * PI * i * frequencyHz / sampleRate
                val sampleVal = (sin(angle) * Short.MAX_VALUE * volume * env).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                samples[i] = sampleVal.toShort()
            }

            val bufferBytes = samples.size * 2
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufferBytes)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
                .setBufferSizeInBytes(minBuffer)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            try {
                track.write(samples, 0, samples.size)
                track.play()
                Thread.sleep(durationMs.toLong() + 30L)
            } finally {
                runCatching {
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                }
            }
        }
    }
}
