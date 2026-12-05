package com.example.audio

import android.net.Uri
import java.io.File

enum class AudioOutputFormat(val label: String, val extension: String, val mimeType: String) {
    WAV_PCM("WAV (RIFF PCM)", "wav", "audio/wav"),
}

enum class SampleRateOption(val hz: Int, val label: String) {
    RATE_44100(44_100, "44.1 kHz"),
    RATE_48000(48_000, "48 kHz"),
}

enum class BitDepthOption(val bits: Int, val label: String) {
    PCM_16(16, "16-bit PCM"),
    PCM_24(24, "24-bit PCM"),
}

enum class ChannelOption(val count: Int, val label: String) {
    MONO(1, "Mono"),
    STEREO(2, "Stereo"),
}

enum class ConversionStatus(val label: String) {
    COMPLETED("COMPLETED"),
    CANCELLED("CANCELLED"),
    FAILED("FAILED"),
}

data class AudioConversionConfig(
    val outputFormat: AudioOutputFormat = AudioOutputFormat.WAV_PCM,
    val sampleRate: SampleRateOption = SampleRateOption.RATE_44100,
    val bitDepth: BitDepthOption = BitDepthOption.PCM_16,
    val channels: ChannelOption = ChannelOption.STEREO,
)

data class ImportedAudioFileInfo(
    val id: String,
    val sourceUri: Uri? = null,
    val localFilePath: String? = null,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long,
    val sourceSampleRateHz: Int,
    val sourceChannelCount: Int,
    val codecMime: String,
) {
    val durationFormatted: String
        get() {
            val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
            val mins = totalSeconds / 60L
            val secs = totalSeconds % 60L
            return "%d:%02d".format(mins, secs)
        }
}

data class WavHeaderInfo(
    val riffTag: String,
    val waveTag: String,
    val fmtTag: String,
    val dataTag: String,
    val audioFormatCode: Int,
    val channels: Int,
    val sampleRateHz: Int,
    val byteRate: Int,
    val blockAlign: Int,
    val bitsPerSample: Int,
    val declaredRiffSize: Int,
    val declaredDataSize: Int,
    val actualFileSizeBytes: Long,
    val computedDurationMs: Long,
)

data class WavValidationResult(
    val isValid: Boolean,
    val header: WavHeaderInfo? = null,
    val failureReason: String? = null,
)

data class ConversionProgressState(
    val isConverting: Boolean = false,
    val currentFileIndex: Int = 0,
    val totalFiles: Int = 0,
    val currentFileName: String = "",
    val progressFraction: Float = 0f,
    val stageLabel: String = "Idle",
)

data class AudioConversionRecord(
    val id: String,
    val sourceFileName: String,
    val outputFileName: String,
    val outputFilePath: String,
    val sampleRateHz: Int,
    val bitDepth: Int,
    val channels: Int,
    val durationMs: Long,
    val outputSizeBytes: Long,
    val status: ConversionStatus,
    val validatedWav: Boolean,
    val timestampUtc: String,
    val auditTxId: String,
    val errorMessage: String? = null,
) {
    val outputFile: File
        get() = File(outputFilePath)
}

sealed class AudioConversionException(message: String, cause: Throwable? = null) :
    Exception(message, cause) {
    class InvalidInput(message: String, cause: Throwable? = null) :
        AudioConversionException(message, cause)

    class UnsupportedCodec(message: String, cause: Throwable? = null) :
        AudioConversionException(message, cause)

    class InsufficientStorage(message: String, cause: Throwable? = null) :
        AudioConversionException(message, cause)

    class WavValidationFailed(message: String, cause: Throwable? = null) :
        AudioConversionException(message, cause)
}
