package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.sin
import java.util.Random

object AudioSynth {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(Dispatchers.Default)
    private var volume = 0.8f

    fun setVolume(vol: Float) {
        this.volume = vol.coerceIn(0f, 1f)
    }

    private fun playPcm(pcm: ShortArray) {
        if (volume <= 0f) return
        scope.launch {
            try {
                // Apply current master volume to short buffer
                val adjustedPcm = ShortArray(pcm.size)
                for (i in pcm.indices) {
                    adjustedPcm[i] = (pcm[i] * volume).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }

                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(adjustedPcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(adjustedPcm, 0, adjustedPcm.size)
                audioTrack.play()
                
                // Release tracker asynchronously after finishing playback
                scope.launch {
                    val durationMs = (adjustedPcm.size * 1000L) / SAMPLE_RATE
                    kotlinx.coroutines.delay(durationMs + 100)
                    audioTrack.stop()
                    audioTrack.release()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun playLaser() {
        val duration = 0.12f // seconds
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val pcm = ShortArray(numSamples)
        
        val startFreq = 900.0
        val endFreq = 250.0
        
        var phase = 0.0
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = t / duration
            val freq = startFreq - (startFreq - endFreq) * progress
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE
            val sampleVal = sin(phase)
            // Volume decay envelope
            val env = 1.0 - progress
            pcm[i] = (sampleVal * env * 12000).toInt().toShort()
        }
        playPcm(pcm)
    }

    fun playExplosion() {
        val duration = 0.35f
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val pcm = ShortArray(numSamples)
        val rand = Random()
        
        for (i in 0 until numSamples) {
            val progress = i.toFloat() / numSamples
            // Noise values
            val noise = rand.nextDouble() * 2.0 - 1.0
            // Low-pass-like filter simulation and quick linear decay
            val env = (1.0 - progress) * (1.0 - progress)
            pcm[i] = (noise * env * 9000).toInt().toShort()
        }
        playPcm(pcm)
    }

    fun playHit() {
        val duration = 0.07f
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val pcm = ShortArray(numSamples)
        val rand = Random()
        
        for (i in 0 until numSamples) {
            val progress = i.toFloat() / numSamples
            val noise = rand.nextDouble() * 2.0 - 1.0
            val env = 1.0 - progress
            pcm[i] = (noise * env * 11000).toInt().toShort()
        }
        playPcm(pcm)
    }

    fun playUpgrade() {
        // High melody sound: two separate beeps in sequence
        val duration = 0.25f
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val pcm = ShortArray(numSamples)
        
        var phase = 0.0
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = t / duration
            // Tone shift half-way
            val freq = if (progress < 0.4) 480.0 else 680.0
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE
            val sampleVal = sin(phase)
            val env = 1.0 - progress
            pcm[i] = (sampleVal * env * 8000).toInt().toShort()
        }
        playPcm(pcm)
    }

    fun playClick() {
        val duration = 0.03f
        val numSamples = (SAMPLE_RATE * duration).toInt()
        val pcm = ShortArray(numSamples)
        
        var phase = 0.0
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = t / duration
            val freq = 1200.0
            phase += 2.0 * Math.PI * freq / SAMPLE_RATE
            val env = 1.0 - progress
            pcm[i] = (sin(phase) * env * 9000).toInt().toShort()
        }
        playPcm(pcm)
    }
}
