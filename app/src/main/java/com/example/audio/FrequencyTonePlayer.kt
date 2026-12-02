package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

class FrequencyTonePlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playJob: Job? = null

    @Volatile
    private var activeHz: Int = 432

    @Volatile
    private var pulse92Bpm: Boolean = true

    fun start(frequencyHz: Int, with92BpmPulse: Boolean) {
        activeHz = frequencyHz
        pulse92Bpm = with92BpmPulse
        if (playJob?.isActive == true) return

        playJob = scope.launch {
            val sampleRate = 44100
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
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
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                null
            } ?: return@launch

            val buffer = ShortArray(1024)
            var phase = 0.0
            var subPhase = 0.0
            var totalSamples = 0L
            val bpmFreq = 92.0 / 60.0 // 92 BPM = 1.5333 beats/sec

            try {
                track.play()
                while (isActive) {
                    val hz = activeHz.toDouble()
                    val usePulse = pulse92Bpm
                    val phaseInc = 2.0 * PI * hz / sampleRate
                    val subInc = 2.0 * PI * (hz * 0.5) / sampleRate

                    for (i in buffer.indices) {
                        val t = totalSamples.toDouble() / sampleRate
                        val fadeIn = (t / 0.15).coerceIn(0.0, 1.0)
                        val pulseMod = if (usePulse) {
                            val beatPos = (t * bpmFreq) % 1.0
                            val kickEnv = (1.0 - beatPos).pow(2.2)
                            0.45 + 0.55 * kickEnv
                        } else {
                            0.85
                        }

                        val fundamental = sin(phase) * 0.72
                        val subHarmonic = sin(subPhase) * 0.28
                        val sample = (fundamental + subHarmonic) * fadeIn * pulseMod * 0.30
                        buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(
                            Short.MIN_VALUE.toInt(),
                            Short.MAX_VALUE.toInt(),
                        ).toShort()

                        phase += phaseInc
                        if (phase > 2.0 * PI) phase -= 2.0 * PI
                        subPhase += subInc
                        if (subPhase > 2.0 * PI) subPhase -= 2.0 * PI
                        totalSamples++
                    }
                    track.write(buffer, 0, buffer.size)
                }
            } catch (_: Throwable) {
                // Gracefully exit if audio hardware is unavailable
            } finally {
                try {
                    track.stop()
                } catch (_: Throwable) {
                }
                try {
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun updateParameters(frequencyHz: Int, with92BpmPulse: Boolean) {
        activeHz = frequencyHz
        pulse92Bpm = with92BpmPulse
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
    }
}
