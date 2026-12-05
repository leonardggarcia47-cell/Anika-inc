package com.example.audio

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * Streaming RIFF/WAVE PCM writer supporting signed 16-bit and signed 24-bit PCM
 * without buffering entire audio streams in memory.
 */
class RiffWavStreamWriter(
    private val targetFile: File,
    private val sampleRateHz: Int,
    private val channels: Int,
    private val bitsPerSample: Int,
) : AutoCloseable {

    init {
        require(sampleRateHz in 8_000..192_000) { "Unsupported sample rate: $sampleRateHz" }
        require(channels == 1 || channels == 2) { "Unsupported channel count: $channels" }
        require(bitsPerSample == 16 || bitsPerSample == 24) { "Unsupported PCM bit depth: $bitsPerSample" }
    }

    private val bytesPerSample = bitsPerSample / 8
    private val blockAlign = channels * bytesPerSample
    private val byteRate = sampleRateHz * blockAlign

    private val outStream = BufferedOutputStream(FileOutputStream(targetFile), 64 * 1024)
    private var totalDataBytesWritten: Long = 0L
    private var closed = false
    private var byteBuffer = ByteArray(16 * 1024)

    init {
        outStream.write(buildHeaderBytes(dataBytes = 0))
    }

    /**
     * Appends interleaved signed 16-bit PCM frames to the stream, encoding as 16-bit or 24-bit LE.
     */
    fun writePcm16Interleaved(samples: ShortArray, sampleCount: Int = samples.size) {
        if (closed || sampleCount <= 0) return
        val requiredBytes = sampleCount * bytesPerSample
        if (totalDataBytesWritten + requiredBytes > MAX_RIFF_DATA_BYTES) {
            throw AudioConversionException.InsufficientStorage(
                "WAV RIFF 4 GiB container limit exceeded while streaming ${targetFile.name}.",
            )
        }
        if (byteBuffer.size < requiredBytes) {
            byteBuffer = ByteArray(requiredBytes)
        }
        var offset = 0
        if (bitsPerSample == 16) {
            for (i in 0 until sampleCount) {
                val v = samples[i].toInt()
                byteBuffer[offset++] = (v and 0xFF).toByte()
                byteBuffer[offset++] = ((v ushr 8) and 0xFF).toByte()
            }
        } else {
            // Promote 16-bit normalized sample into full-range signed 24-bit little-endian PCM
            for (i in 0 until sampleCount) {
                val sample24 = samples[i].toInt() shl 8
                byteBuffer[offset++] = (sample24 and 0xFF).toByte()
                byteBuffer[offset++] = ((sample24 ushr 8) and 0xFF).toByte()
                byteBuffer[offset++] = ((sample24 ushr 16) and 0xFF).toByte()
            }
        }
        outStream.write(byteBuffer, 0, requiredBytes)
        totalDataBytesWritten += requiredBytes.toLong()
    }

    /**
     * Appends interleaved signed 32-bit PCM frames (already scaled into 24-bit or 16-bit range),
     * or normalized [-1.0, 1.0] float samples when higher dynamic precision is available from MediaCodec.
     */
    fun writePcmFloatInterleaved(samples: FloatArray, sampleCount: Int = samples.size) {
        if (closed || sampleCount <= 0) return
        val requiredBytes = sampleCount * bytesPerSample
        if (totalDataBytesWritten + requiredBytes > MAX_RIFF_DATA_BYTES) {
            throw AudioConversionException.InsufficientStorage(
                "WAV RIFF 4 GiB container limit exceeded while streaming ${targetFile.name}.",
            )
        }
        if (byteBuffer.size < requiredBytes) {
            byteBuffer = ByteArray(requiredBytes)
        }
        var offset = 0
        if (bitsPerSample == 16) {
            for (i in 0 until sampleCount) {
                val clamped = samples[i].coerceIn(-1f, 1f)
                val v = (clamped * 32767f).roundToInt().coerceIn(-32768, 32767)
                byteBuffer[offset++] = (v and 0xFF).toByte()
                byteBuffer[offset++] = ((v ushr 8) and 0xFF).toByte()
            }
        } else {
            for (i in 0 until sampleCount) {
                val clamped = samples[i].coerceIn(-1f, 1f)
                val v = (clamped * 8_388_607f).roundToInt().coerceIn(-8_388_608, 8_388_607)
                byteBuffer[offset++] = (v and 0xFF).toByte()
                byteBuffer[offset++] = ((v ushr 8) and 0xFF).toByte()
                byteBuffer[offset++] = ((v ushr 16) and 0xFF).toByte()
            }
        }
        outStream.write(byteBuffer, 0, requiredBytes)
        totalDataBytesWritten += requiredBytes.toLong()
    }

    fun finishAndValidate(expectedConfig: AudioConversionConfig): WavValidationResult {
        close()
        return WavFileValidator.validate(targetFile, expectedConfig)
    }

    override fun close() {
        if (closed) return
        closed = true
        outStream.flush()
        outStream.close()

        val dataSizeInt = totalDataBytesWritten.coerceAtMost(MAX_RIFF_DATA_BYTES).toInt()
        val riffSizeInt = 36 + dataSizeInt
        RandomAccessFile(targetFile, "rw").use { raf ->
            raf.seek(4L)
            raf.write(intToLittleEndian(riffSizeInt))
            raf.seek(40L)
            raf.write(intToLittleEndian(dataSizeInt))
        }
    }

    private fun buildHeaderBytes(dataBytes: Int): ByteArray {
        return ByteBuffer.allocate(WAV_HEADER_BYTES).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM fmt subchunk size
            putShort(1) // AudioFormat = 1 (Linear PCM)
            putShort(channels.toShort())
            putInt(sampleRateHz)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()
    }

    private fun intToLittleEndian(value: Int): ByteArray = byteArrayOf(
        (value and 0xFF).toByte(),
        ((value ushr 8) and 0xFF).toByte(),
        ((value ushr 16) and 0xFF).toByte(),
        ((value ushr 24) and 0xFF).toByte(),
    )

    companion object {
        const val WAV_HEADER_BYTES = 44
        private const val MAX_RIFF_DATA_BYTES = 0x7FFF_FFC0L // Safe signed 32-bit RIFF payload bound
    }
}

/**
 * Validates RIFF/WAVE PCM headers, sample alignment, and file byte integrity before reporting success.
 */
object WavFileValidator {
    fun validate(file: File, expectedConfig: AudioConversionConfig? = null): WavValidationResult {
        if (!file.exists() || !file.isFile) {
            return WavValidationResult(isValid = false, failureReason = "Output WAV file does not exist.")
        }
        val actualLength = file.length()
        if (actualLength <= RiffWavStreamWriter.WAV_HEADER_BYTES) {
            return WavValidationResult(
                isValid = false,
                failureReason = "WAV output is empty or missing PCM audio frames ($actualLength bytes).",
            )
        }
        val headerBytes = ByteArray(RiffWavStreamWriter.WAV_HEADER_BYTES)
        FileInputStream(file).use { ins ->
            val read = ins.read(headerBytes)
            if (read < RiffWavStreamWriter.WAV_HEADER_BYTES) {
                return WavValidationResult(
                    isValid = false,
                    failureReason = "Incomplete WAV header ($read bytes).",
                )
            }
        }

        val buf = ByteBuffer.wrap(headerBytes).order(ByteOrder.LITTLE_ENDIAN)
        val riffTag = String(headerBytes, 0, 4, Charsets.US_ASCII)
        val declaredRiffSize = buf.getInt(4)
        val waveTag = String(headerBytes, 8, 4, Charsets.US_ASCII)
        val fmtTag = String(headerBytes, 12, 4, Charsets.US_ASCII)
        val fmtChunkSize = buf.getInt(16)
        val audioFormat = buf.getShort(20).toInt() and 0xFFFF
        val channels = buf.getShort(22).toInt() and 0xFFFF
        val sampleRate = buf.getInt(24)
        val byteRate = buf.getInt(28)
        val blockAlign = buf.getShort(32).toInt() and 0xFFFF
        val bitsPerSample = buf.getShort(34).toInt() and 0xFFFF
        val dataTag = String(headerBytes, 36, 4, Charsets.US_ASCII)
        val declaredDataSize = buf.getInt(40)

        val expectedBlockAlign = channels * (bitsPerSample / 8)
        val expectedByteRate = sampleRate * expectedBlockAlign
        val actualDataSize = actualLength - RiffWavStreamWriter.WAV_HEADER_BYTES
        val durationMs = if (expectedByteRate > 0) {
            (actualDataSize * 1000L) / expectedByteRate
        } else {
            0L
        }

        val info = WavHeaderInfo(
            riffTag = riffTag,
            waveTag = waveTag,
            fmtTag = fmtTag,
            dataTag = dataTag,
            audioFormatCode = audioFormat,
            channels = channels,
            sampleRateHz = sampleRate,
            byteRate = byteRate,
            blockAlign = blockAlign,
            bitsPerSample = bitsPerSample,
            declaredRiffSize = declaredRiffSize,
            declaredDataSize = declaredDataSize,
            actualFileSizeBytes = actualLength,
            computedDurationMs = durationMs,
        )

        val failure = when {
            riffTag != "RIFF" -> "Invalid RIFF signature: $riffTag"
            waveTag != "WAVE" -> "Invalid WAVE signature: $waveTag"
            fmtTag != "fmt " || fmtChunkSize != 16 -> "Invalid PCM fmt chunk ($fmtTag, size=$fmtChunkSize)"
            audioFormat != 1 -> "WAV audioFormat is $audioFormat, expected PCM (1)."
            dataTag != "data" -> "Missing data chunk header: $dataTag"
            blockAlign != expectedBlockAlign -> "WAV blockAlign mismatch ($blockAlign != $expectedBlockAlign)."
            byteRate != expectedByteRate -> "WAV byteRate mismatch ($byteRate != $expectedByteRate)."
            declaredDataSize.toLong() != actualDataSize ->
                "WAV data size mismatch: header=$declaredDataSize vs actual=$actualDataSize."
            declaredRiffSize.toLong() != (actualLength - 8L) ->
                "RIFF chunk size mismatch: header=$declaredRiffSize vs actual=${actualLength - 8L}."
            actualDataSize % expectedBlockAlign.toLong() != 0L ->
                "PCM data is not aligned to blockAlign ($expectedBlockAlign bytes)."
            expectedConfig != null && sampleRate != expectedConfig.sampleRate.hz ->
                "Sample rate mismatch: $sampleRate != ${expectedConfig.sampleRate.hz}"
            expectedConfig != null && bitsPerSample != expectedConfig.bitDepth.bits ->
                "Bit depth mismatch: $bitsPerSample != ${expectedConfig.bitDepth.bits}"
            expectedConfig != null && channels != expectedConfig.channels.count ->
                "Channel count mismatch: $channels != ${expectedConfig.channels.count}"
            else -> null
        }

        return WavValidationResult(
            isValid = failure == null,
            header = info,
            failureReason = failure,
        )
    }
}

/**
 * Stateful streaming PCM channel-router & linear resampler.
 * Preserves playback duration accurately across sample-rate changes (e.g. 44.1 kHz <-> 48 kHz)
 * while holding only a single frame of lookback history in memory.
 */
class StreamingPcmProcessor(
    private val sourceSampleRateHz: Int,
    private val sourceChannels: Int,
    private val targetSampleRateHz: Int,
    private val targetChannels: Int,
) {
    private val stepRatio = sourceSampleRateHz.toDouble() / targetSampleRateHz.toDouble()
    private var prevFrame = FloatArray(targetChannels)
    private var hasPrevFrame = false
    private var fracCursor = 0.0
    private var outputBuffer = FloatArray(8192)

    fun processInterleavedPcm16(
        srcSamples: ShortArray,
        srcSampleCount: Int,
        writer: RiffWavStreamWriter,
    ) {
        val frameCount = srcSampleCount / sourceChannels
        if (frameCount <= 0) return
        val normalized = FloatArray(frameCount * targetChannels)
        for (f in 0 until frameCount) {
            val base = f * sourceChannels
            writeTargetFrame(
                frameIdx = f,
                normalizedOut = normalized,
                sampleAtChannel = { ch -> srcSamples[base + ch] / 32768f },
            )
        }
        emitResampledFrames(normalized, frameCount, writer)
    }

    fun processInterleavedFloat(
        srcSamples: FloatArray,
        srcSampleCount: Int,
        writer: RiffWavStreamWriter,
    ) {
        val frameCount = srcSampleCount / sourceChannels
        if (frameCount <= 0) return
        val normalized = FloatArray(frameCount * targetChannels)
        for (f in 0 until frameCount) {
            val base = f * sourceChannels
            writeTargetFrame(
                frameIdx = f,
                normalizedOut = normalized,
                sampleAtChannel = { ch -> srcSamples[base + ch].coerceIn(-1f, 1f) },
            )
        }
        emitResampledFrames(normalized, frameCount, writer)
    }

    fun flushRemaining(writer: RiffWavStreamWriter) {
        if (!hasPrevFrame || sourceSampleRateHz == targetSampleRateHz) return
        // Emit tail frame only if cursor sits within the final fractional sample interval
        if (fracCursor < 0.9999) {
            writer.writePcmFloatInterleaved(prevFrame, targetChannels)
        }
    }

    private inline fun writeTargetFrame(
        frameIdx: Int,
        normalizedOut: FloatArray,
        sampleAtChannel: (Int) -> Float,
    ) {
        val outBase = frameIdx * targetChannels
        when {
            sourceChannels == 1 && targetChannels == 1 -> {
                normalizedOut[outBase] = sampleAtChannel(0)
            }
            sourceChannels == 1 && targetChannels == 2 -> {
                val s = sampleAtChannel(0)
                normalizedOut[outBase] = s
                normalizedOut[outBase + 1] = s
            }
            sourceChannels >= 2 && targetChannels == 1 -> {
                var sum = 0f
                for (ch in 0 until sourceChannels) {
                    sum += sampleAtChannel(ch)
                }
                normalizedOut[outBase] = (sum / sourceChannels.toFloat()).coerceIn(-1f, 1f)
            }
            else -> {
                normalizedOut[outBase] = sampleAtChannel(0)
                normalizedOut[outBase + 1] = sampleAtChannel(1)
            }
        }
    }

    private fun emitResampledFrames(
        chunkFrames: FloatArray,
        frameCount: Int,
        writer: RiffWavStreamWriter,
    ) {
        if (sourceSampleRateHz == targetSampleRateHz) {
            writer.writePcmFloatInterleaved(chunkFrames, frameCount * targetChannels)
            return
        }

        if (!hasPrevFrame) {
            for (ch in 0 until targetChannels) {
                prevFrame[ch] = chunkFrames[ch]
            }
            hasPrevFrame = true
        }

        // Virtual stream for this chunk has index 0 = prevFrame, indices 1..frameCount = chunkFrames
        // Cursor starts in [0.0, frameCount) where 0.0 == prevFrame, 1.0 == chunkFrames[0], etc.
        var outCount = 0
        val maxSamplesCapacity = outputBuffer.size
        while (fracCursor < frameCount.toDouble()) {
            val idx0 = fracCursor.toInt()
            val alpha = (fracCursor - idx0).toFloat()
            val idx1 = (idx0 + 1).coerceAtMost(frameCount)

            if (outCount + targetChannels > maxSamplesCapacity) {
                writer.writePcmFloatInterleaved(outputBuffer, outCount)
                outCount = 0
            }

            for (ch in 0 until targetChannels) {
                val s0 = if (idx0 == 0) prevFrame[ch] else chunkFrames[(idx0 - 1) * targetChannels + ch]
                val s1 = if (idx1 == 0) prevFrame[ch] else chunkFrames[(idx1 - 1) * targetChannels + ch]
                outputBuffer[outCount++] = s0 + (s1 - s0) * alpha
            }
            fracCursor += stepRatio
        }
        if (outCount > 0) {
            writer.writePcmFloatInterleaved(outputBuffer, outCount)
        }

        // Advance cursor relative to the new tail frame (frameCount)
        fracCursor -= frameCount.toDouble()
        val lastBase = (frameCount - 1) * targetChannels
        for (ch in 0 until targetChannels) {
            prevFrame[ch] = chunkFrames[lastBase + ch]
        }
    }
}
