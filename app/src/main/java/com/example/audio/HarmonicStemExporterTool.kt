package com.example.audio

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

data class ExportedStemArtifact(
    val file: File,
    val frequencyHz: Int,
    val bpm: Int,
    val durationSeconds: Int,
    val sampleRate: Int,
    val fileSizeBytes: Long,
)

class HarmonicStemExporterTool(
    private val sampleRate: Int = 44_100,
) {
    suspend fun exportWavStem(
        context: Context,
        trackSlug: String,
        frequencyHz: Int = 432,
        bpm: Int = 92,
        durationSeconds: Int = 12,
        enablePulseEnvelope: Boolean = true,
    ): Result<ExportedStemArtifact> = withContext(Dispatchers.IO) {
        try {
            val safeFreq = frequencyHz.coerceIn(20, 20_000)
            val safeDuration = durationSeconds.coerceIn(1, 120)
            val totalSamples = sampleRate * safeDuration
            val pcmByteCount = totalSamples * 2

            val outDir = File(context.filesDir, "anika_stems").apply { mkdirs() }
            val cleanSlug = trackSlug.trim()
                .lowercase()
                .replace(Regex("[^a-z0-9_-]"), "_")
                .ifBlank { "anika_stem" }
            val outFile = File(outDir, "${cleanSlug}_${safeFreq}hz_${bpm}bpm.wav")

            val bpmFreq = bpm.toDouble() / 60.0
            val phaseInc = 2.0 * PI * safeFreq / sampleRate
            val subInc = 2.0 * PI * (safeFreq * 0.5) / sampleRate
            var phase = 0.0
            var subPhase = 0.0

            FileOutputStream(outFile).use { fos ->
                fos.write(buildWavHeader(pcmByteCount, sampleRate, channels = 1, bitsPerSample = 16))

                val chunkSamples = 4096
                val byteBuf = ByteBuffer.allocate(chunkSamples * 2).order(ByteOrder.LITTLE_ENDIAN)
                var sampleIndex = 0

                while (sampleIndex < totalSamples) {
                    byteBuf.clear()
                    val count = minOf(chunkSamples, totalSamples - sampleIndex)
                    for (i in 0 until count) {
                        val t = (sampleIndex + i).toDouble() / sampleRate
                        val fadeIn = (t / 0.15).coerceIn(0.0, 1.0)
                        val fadeOut = ((safeDuration - t) / 0.25).coerceIn(0.0, 1.0)
                        val pulseMod = if (enablePulseEnvelope) {
                            val beatPos = (t * bpmFreq) % 1.0
                            val kickEnv = (1.0 - beatPos).pow(2.2)
                            0.45 + 0.55 * kickEnv
                        } else {
                            0.85
                        }

                        val fundamental = sin(phase) * 0.72
                        val subHarmonic = sin(subPhase) * 0.28
                        val sample = (fundamental + subHarmonic) * fadeIn * fadeOut * pulseMod * 0.85
                        val pcm16 = (sample * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                        byteBuf.putShort(pcm16)

                        phase += phaseInc
                        if (phase > 2.0 * PI) phase -= 2.0 * PI
                        subPhase += subInc
                        if (subPhase > 2.0 * PI) subPhase -= 2.0 * PI
                    }
                    fos.write(byteBuf.array(), 0, count * 2)
                    sampleIndex += count
                }
            }

            Result.success(
                ExportedStemArtifact(
                    file = outFile,
                    frequencyHz = safeFreq,
                    bpm = bpm,
                    durationSeconds = safeDuration,
                    sampleRate = sampleRate,
                    fileSizeBytes = outFile.length(),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildWavHeader(
        pcmDataSize: Int,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int,
    ): ByteArray {
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()
        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + pcmDataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1) // AudioFormat = 1 (PCM)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmDataSize)
        }.array()
    }
}
