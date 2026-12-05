package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import com.example.wallet.GoogleWeeklySettlementEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import java.util.UUID

data class DecodedAudioMetadata(
    val mimeType: String,
    val sampleRateHz: Int,
    val channelCount: Int,
    val durationMs: Long,
)

interface PcmChunkSink {
    fun onFormatDetermined(sampleRateHz: Int, channelCount: Int)
    fun onPcm16Chunk(samples: ShortArray, sampleCount: Int, presentationTimeUs: Long)
    fun onPcmFloatChunk(samples: FloatArray, sampleCount: Int, presentationTimeUs: Long)
}

interface AudioDecoderSource {
    suspend fun inspectMetadata(context: Context, input: ImportedAudioFileInfo): DecodedAudioMetadata
    suspend fun decodeToPcmStream(
        context: Context,
        input: ImportedAudioFileInfo,
        sink: PcmChunkSink,
        onProgress: (Float) -> Unit,
    )
}

/**
 * Production Android MediaExtractor + MediaCodec streaming decoder.
 * Decodes compressed MP3/MPEG audio frames in bounded DMA buffers without loading entire files into RAM.
 */
class MediaCodecAudioDecoderSource : AudioDecoderSource {

    override suspend fun inspectMetadata(
        context: Context,
        input: ImportedAudioFileInfo,
    ): DecodedAudioMetadata = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        try {
            configureExtractorDataSource(context, extractor, input)
            val audioTrackIndex = findAudioTrackIndex(extractor)
            val format = extractor.getTrackFormat(audioTrackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            validateSupportedMime(mime, input.displayName)
            val sampleRate = format.takeIf { it.containsKey(MediaFormat.KEY_SAMPLE_RATE) }
                ?.getInteger(MediaFormat.KEY_SAMPLE_RATE) ?: 44_100
            val channels = format.takeIf { it.containsKey(MediaFormat.KEY_CHANNEL_COUNT) }
                ?.getInteger(MediaFormat.KEY_CHANNEL_COUNT) ?: 2
            val durationUs = format.takeIf { it.containsKey(MediaFormat.KEY_DURATION) }
                ?.getLong(MediaFormat.KEY_DURATION) ?: 0L
            DecodedAudioMetadata(
                mimeType = mime,
                sampleRateHz = sampleRate,
                channelCount = channels,
                durationMs = (durationUs / 1000L).coerceAtLeast(0L),
            )
        } catch (e: AudioConversionException) {
            throw e
        } catch (e: Exception) {
            throw AudioConversionException.InvalidInput(
                "Unable to read audio container for '${input.displayName}': ${e.localizedMessage ?: "corrupt or unreadable file"}",
                e,
            )
        } finally {
            runCatching { extractor.release() }
        }
    }

    override suspend fun decodeToPcmStream(
        context: Context,
        input: ImportedAudioFileInfo,
        sink: PcmChunkSink,
        onProgress: (Float) -> Unit,
    ) = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            configureExtractorDataSource(context, extractor, input)
            val trackIndex = findAudioTrackIndex(extractor)
            extractor.selectTrack(trackIndex)
            val format = extractor.getTrackFormat(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
            validateSupportedMime(mime, input.displayName)

            var currentSampleRate = format.takeIf { it.containsKey(MediaFormat.KEY_SAMPLE_RATE) }
                ?.getInteger(MediaFormat.KEY_SAMPLE_RATE) ?: 44_100
            var currentChannels = format.takeIf { it.containsKey(MediaFormat.KEY_CHANNEL_COUNT) }
                ?.getInteger(MediaFormat.KEY_CHANNEL_COUNT) ?: 2
            var currentPcmEncoding = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                format.containsKey(MediaFormat.KEY_PCM_ENCODING)
            ) {
                format.getInteger(MediaFormat.KEY_PCM_ENCODING)
            } else {
                AudioFormat.ENCODING_PCM_16BIT
            }
            val durationUs = format.takeIf { it.containsKey(MediaFormat.KEY_DURATION) }
                ?.getLong(MediaFormat.KEY_DURATION)?.coerceAtLeast(1L)
                ?: (input.durationMs.coerceAtLeast(1L) * 1000L)

            sink.onFormatDetermined(currentSampleRate, currentChannels)

            codec = try {
                MediaCodec.createDecoderByType(mime)
            } catch (e: Exception) {
                throw AudioConversionException.UnsupportedCodec(
                    "No MediaCodec decoder available for '$mime' (${input.displayName}).",
                    e,
                )
            }
            codec.configure(format, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var shortReuse = ShortArray(4096)
            var floatReuse = FloatArray(4096)

            while (!outputDone) {
                currentCoroutineContext().ensureActive()

                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(CODEC_TIMEOUT_US)
                    if (inIndex >= 0) {
                        val inBuf = codec.getInputBuffer(inIndex)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIndex,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                                )
                                inputDone = true
                            } else {
                                val ptsUs = extractor.sampleTime.coerceAtLeast(0L)
                                codec.queueInputBuffer(inIndex, 0, sampleSize, ptsUs, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIndex = codec.dequeueOutputBuffer(bufferInfo, CODEC_TIMEOUT_US)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        currentSampleRate = newFmt.takeIf { it.containsKey(MediaFormat.KEY_SAMPLE_RATE) }
                            ?.getInteger(MediaFormat.KEY_SAMPLE_RATE) ?: currentSampleRate
                        currentChannels = newFmt.takeIf { it.containsKey(MediaFormat.KEY_CHANNEL_COUNT) }
                            ?.getInteger(MediaFormat.KEY_CHANNEL_COUNT) ?: currentChannels
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                            newFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)
                        ) {
                            currentPcmEncoding = newFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                        sink.onFormatDetermined(currentSampleRate, currentChannels)
                    }
                    outIndex >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIndex)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val chunk = outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            if (currentPcmEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                                val floatCount = bufferInfo.size / 4
                                if (floatReuse.size < floatCount) floatReuse = FloatArray(floatCount)
                                chunk.asFloatBuffer().get(floatReuse, 0, floatCount)
                                sink.onPcmFloatChunk(floatReuse, floatCount, bufferInfo.presentationTimeUs)
                            } else {
                                val shortCount = bufferInfo.size / 2
                                if (shortReuse.size < shortCount) shortReuse = ShortArray(shortCount)
                                chunk.asShortBuffer().get(shortReuse, 0, shortCount)
                                sink.onPcm16Chunk(shortReuse, shortCount, bufferInfo.presentationTimeUs)
                            }
                            if (durationUs > 0L) {
                                val frac = (bufferInfo.presentationTimeUs.toDouble() / durationUs.toDouble())
                                    .toFloat()
                                    .coerceIn(0.02f, 0.96f)
                                onProgress(frac)
                            }
                        }
                        codec.releaseOutputBuffer(outIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: AudioConversionException) {
            throw e
        } catch (e: Exception) {
            throw AudioConversionException.InvalidInput(
                "Corrupt or unsupported MP3/audio stream in '${input.displayName}': ${e.localizedMessage ?: "decode failed"}",
                e,
            )
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun configureExtractorDataSource(
        context: Context,
        extractor: MediaExtractor,
        input: ImportedAudioFileInfo,
    ) {
        val localPath = input.localFilePath
        if (!localPath.isNullOrBlank()) {
            val file = File(localPath)
            if (!file.exists() || !file.isFile || file.length() <= 0L) {
                throw AudioConversionException.InvalidInput("Source file does not exist or is empty: ${input.displayName}")
            }
            extractor.setDataSource(file.absolutePath)
            return
        }
        val uri = input.sourceUri ?: throw AudioConversionException.InvalidInput(
            "No readable URI or local path provided for '${input.displayName}'.",
        )
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw AudioConversionException.InvalidInput("Unable to open SAF descriptor for '${input.displayName}'.")
        pfd.use {
            extractor.setDataSource(it.fileDescriptor)
        }
    }

    private fun findAudioTrackIndex(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val fmt = extractor.getTrackFormat(i)
            val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) return i
        }
        throw AudioConversionException.UnsupportedCodec("No audio stream found inside container.")
    }

    private fun validateSupportedMime(mime: String, fileName: String) {
        val normalized = mime.lowercase(Locale.US)
        val allowed = normalized.startsWith("audio/") && (
            normalized.contains("mpeg") ||
                normalized.contains("mp3") ||
                normalized.contains("raw") ||
                normalized.contains("wav") ||
                normalized.contains("mp4a") ||
                normalized.contains("aac") ||
                normalized.contains("flac") ||
                normalized.contains("vorbis") ||
                normalized.contains("opus")
            )
        if (!allowed) {
            throw AudioConversionException.UnsupportedCodec(
                "Unsupported audio codec '$mime' in '$fileName'. Import MP3/MPEG or standard Android audio.",
            )
        }
    }

    companion object {
        private const val CODEC_TIMEOUT_US = 10_000L
    }
}

interface Mp3ToWavConverterClient {
    suspend fun inspectSafUri(context: Context, uri: Uri): Result<ImportedAudioFileInfo>
    suspend fun inspectLocalFile(context: Context, file: File): Result<ImportedAudioFileInfo>
    suspend fun convertSingleFile(
        context: Context,
        input: ImportedAudioFileInfo,
        config: AudioConversionConfig,
        outputDirectory: File? = null,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): Result<AudioConversionRecord>

    suspend fun exportWavToSafUri(
        context: Context,
        sourceWavFile: File,
        destinationUri: Uri,
    ): Result<Long>
}

class Mp3ToWavConversionEngine(
    private val decoderSource: AudioDecoderSource = MediaCodecAudioDecoderSource(),
    private val minFreeStorageMarginBytes: Long = 2 * 1024L * 1024L,
) : Mp3ToWavConverterClient {

    override suspend fun inspectSafUri(
        context: Context,
        uri: Uri,
    ): Result<ImportedAudioFileInfo> = withContext(Dispatchers.IO) {
        try {
            var displayName = "imported_audio.mp3"
            var sizeBytes = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            val mimeType = context.contentResolver.getType(uri) ?: "audio/mpeg"
            val initial = ImportedAudioFileInfo(
                id = "imp-${UUID.randomUUID().toString().take(8)}",
                sourceUri = uri,
                displayName = displayName,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                durationMs = 0L,
                sourceSampleRateHz = 44_100,
                sourceChannelCount = 2,
                codecMime = mimeType,
            )
            val meta = decoderSource.inspectMetadata(context, initial)
            Result.success(
                initial.copy(
                    durationMs = meta.durationMs,
                    sourceSampleRateHz = meta.sampleRateHz,
                    sourceChannelCount = meta.channelCount,
                    codecMime = meta.mimeType,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun inspectLocalFile(
        context: Context,
        file: File,
    ): Result<ImportedAudioFileInfo> = withContext(Dispatchers.IO) {
        try {
            if (!file.exists() || !file.isFile || file.length() <= 0L) {
                return@withContext Result.failure(
                    AudioConversionException.InvalidInput("File not found or empty: ${file.name}"),
                )
            }
            val mimeGuess = if (file.extension.equals("wav", ignoreCase = true)) "audio/wav" else "audio/mpeg"
            val initial = ImportedAudioFileInfo(
                id = "imp-${UUID.randomUUID().toString().take(8)}",
                localFilePath = file.absolutePath,
                displayName = file.name,
                mimeType = mimeGuess,
                sizeBytes = file.length(),
                durationMs = 0L,
                sourceSampleRateHz = 44_100,
                sourceChannelCount = 2,
                codecMime = mimeGuess,
            )
            val meta = decoderSource.inspectMetadata(context, initial)
            Result.success(
                initial.copy(
                    durationMs = meta.durationMs,
                    sourceSampleRateHz = meta.sampleRateHz,
                    sourceChannelCount = meta.channelCount,
                    codecMime = meta.mimeType,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun convertSingleFile(
        context: Context,
        input: ImportedAudioFileInfo,
        config: AudioConversionConfig,
        outputDirectory: File?,
        onProgress: (Float, String) -> Unit,
    ): Result<AudioConversionRecord> = withContext(Dispatchers.IO) {
        val outDir = (outputDirectory ?: File(context.filesDir, "anika_converted_wav")).apply { mkdirs() }
        val baseSlug = input.displayName
            .substringBeforeLast('.')
            .trim()
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_-]"), "_")
            .ifBlank { "anika_audio" }
        val channelTag = if (config.channels == ChannelOption.MONO) "mono" else "stereo"
        val outName = "${baseSlug}_${config.sampleRate.hz}hz_${config.bitDepth.bits}bit_${channelTag}.wav"
        val finalFile = resolveUniqueOutputFile(outDir, outName)
        val tempFile = File(outDir, ".${finalFile.name}.tmp")

        var writer: RiffWavStreamWriter? = null
        try {
            verifyStorageCapacity(outDir, input, config)
            onProgress(0.05f, "Decoding ${input.displayName}…")

            val activeWriter = RiffWavStreamWriter(
                targetFile = tempFile,
                sampleRateHz = config.sampleRate.hz,
                channels = config.channels.count,
                bitsPerSample = config.bitDepth.bits,
            )
            writer = activeWriter

            var processor: StreamingPcmProcessor? = null
            var framesWritten = false

            val sink = object : PcmChunkSink {
                override fun onFormatDetermined(sampleRateHz: Int, channelCount: Int) {
                    processor = StreamingPcmProcessor(
                        sourceSampleRateHz = sampleRateHz.coerceAtLeast(8_000),
                        sourceChannels = channelCount.coerceAtLeast(1),
                        targetSampleRateHz = config.sampleRate.hz,
                        targetChannels = config.channels.count,
                    )
                }

                override fun onPcm16Chunk(samples: ShortArray, sampleCount: Int, presentationTimeUs: Long) {
                    if (sampleCount <= 0) return
                    val proc = processor ?: StreamingPcmProcessor(
                        sourceSampleRateHz = input.sourceSampleRateHz.coerceAtLeast(8_000),
                        sourceChannels = input.sourceChannelCount.coerceAtLeast(1),
                        targetSampleRateHz = config.sampleRate.hz,
                        targetChannels = config.channels.count,
                    ).also { processor = it }
                    proc.processInterleavedPcm16(samples, sampleCount, activeWriter)
                    framesWritten = true
                }

                override fun onPcmFloatChunk(samples: FloatArray, sampleCount: Int, presentationTimeUs: Long) {
                    if (sampleCount <= 0) return
                    val proc = processor ?: StreamingPcmProcessor(
                        sourceSampleRateHz = input.sourceSampleRateHz.coerceAtLeast(8_000),
                        sourceChannels = input.sourceChannelCount.coerceAtLeast(1),
                        targetSampleRateHz = config.sampleRate.hz,
                        targetChannels = config.channels.count,
                    ).also { processor = it }
                    proc.processInterleavedFloat(samples, sampleCount, activeWriter)
                    framesWritten = true
                }
            }

            decoderSource.decodeToPcmStream(
                context = context,
                input = input,
                sink = sink,
                onProgress = { decodeFraction ->
                    onProgress(decodeFraction, "Streaming PCM -> WAV (${(decodeFraction * 100).toInt()}%)")
                },
            )

            currentCoroutineContext().ensureActive()
            processor?.flushRemaining(activeWriter)

            if (!framesWritten) {
                throw AudioConversionException.InvalidInput(
                    "Decoded 0 PCM audio frames from '${input.displayName}'.",
                )
            }

            onProgress(0.98f, "Validating RIFF/WAV header…")
            val validation = activeWriter.finishAndValidate(config)
            writer = null

            if (!validation.isValid || validation.header == null) {
                throw AudioConversionException.WavValidationFailed(
                    validation.failureReason ?: "WAV validation failed after encoding.",
                )
            }

            if (finalFile.exists()) finalFile.delete()
            if (!tempFile.renameTo(finalFile)) {
                tempFile.copyTo(finalFile, overwrite = true)
                tempFile.delete()
            }

            // Re-validate final destination path before declaring COMPLETED
            val finalCheck = WavFileValidator.validate(finalFile, config)
            if (!finalCheck.isValid || finalCheck.header == null) {
                throw AudioConversionException.WavValidationFailed(
                    finalCheck.failureReason ?: "Final WAV verification failed.",
                )
            }

            onProgress(1f, "Validated WAV ready")
            val header = finalCheck.header
            Result.success(
                AudioConversionRecord(
                    id = "wav-${UUID.randomUUID().toString().take(8)}",
                    sourceFileName = input.displayName,
                    outputFileName = finalFile.name,
                    outputFilePath = finalFile.absolutePath,
                    sampleRateHz = header.sampleRateHz,
                    bitDepth = header.bitsPerSample,
                    channels = header.channels,
                    durationMs = header.computedDurationMs,
                    outputSizeBytes = finalFile.length(),
                    status = ConversionStatus.COMPLETED,
                    validatedWav = true,
                    timestampUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                    auditTxId = "anika-wav-${UUID.randomUUID().toString().take(10)}",
                ),
            )
        } catch (e: CancellationException) {
            runCatching { writer?.close() }
            runCatching { tempFile.delete() }
            runCatching { if (finalFile.exists() && !WavFileValidator.validate(finalFile, config).isValid) finalFile.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { writer?.close() }
            runCatching { tempFile.delete() }
            Result.failure(e)
        }
    }

    override suspend fun exportWavToSafUri(
        context: Context,
        sourceWavFile: File,
        destinationUri: Uri,
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val validation = WavFileValidator.validate(sourceWavFile)
            if (!validation.isValid) {
                return@withContext Result.failure(
                    AudioConversionException.WavValidationFailed(
                        validation.failureReason ?: "Cannot export invalid WAV file.",
                    ),
                )
            }
            val out = context.contentResolver.openOutputStream(destinationUri, "w")
                ?: return@withContext Result.failure(
                    AudioConversionException.InvalidInput("Unable to open SAF export destination."),
                )
            var bytesCopied = 0L
            out.use { outputStream ->
                FileInputStream(sourceWavFile).use { inputStream ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = inputStream.read(buffer)
                        if (read <= 0) break
                        outputStream.write(buffer, 0, read)
                        bytesCopied += read
                    }
                    outputStream.flush()
                }
            }
            Result.success(bytesCopied)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun verifyStorageCapacity(
        outDir: File,
        input: ImportedAudioFileInfo,
        config: AudioConversionConfig,
    ) {
        val estimatedSeconds = (input.durationMs / 1000.0).coerceAtLeast(1.0)
        val estimatedWavBytes = (
            estimatedSeconds *
                config.sampleRate.hz *
                config.channels.count *
                (config.bitDepth.bits / 8)
            ).toLong() + 44L
        val requiredBytes = estimatedWavBytes + minFreeStorageMarginBytes
        val usableBytes = outDir.usableSpace
        if (usableBytes in 1 until requiredBytes) {
            throw AudioConversionException.InsufficientStorage(
                "Insufficient storage for WAV output (${requiredBytes / (1024 * 1024)} MB needed, ${usableBytes / (1024 * 1024)} MB free).",
            )
        }
    }

    private fun resolveUniqueOutputFile(outDir: File, desiredName: String): File {
        val candidate = File(outDir, desiredName)
        if (!candidate.exists()) return candidate
        val stem = desiredName.substringBeforeLast('.')
        var index = 1
        while (true) {
            val next = File(outDir, "${stem}_$index.wav")
            if (!next.exists()) return next
            index++
        }
    }
}

/**
 * Streaming local WAV file preview player reading PCM chunks from disk without loading full files into RAM.
 * Supports signed 16-bit and 24-bit WAV preview with clean cancellation and audio-hardware safety.
 */
class ConvertedWavPreviewPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var playJob: Job? = null

    fun play(
        wavFile: File,
        onFinished: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        stop()
        val validation = WavFileValidator.validate(wavFile)
        val header = validation.header
        if (!validation.isValid || header == null) {
            onError(validation.failureReason ?: "Cannot preview invalid WAV file.")
            return
        }
        playJob = scope.launch {
            var track: AudioTrack? = null
            try {
                val channelMask = if (header.channels == 1) {
                    AudioFormat.CHANNEL_OUT_MONO
                } else {
                    AudioFormat.CHANNEL_OUT_STEREO
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    header.sampleRateHz,
                    channelMask,
                    AudioFormat.ENCODING_PCM_16BIT,
                ).coerceAtLeast(8192)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(header.sampleRateHz)
                            .setChannelMask(channelMask)
                            .build(),
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                FileInputStream(wavFile).use { fis ->
                    fis.skip(RiffWavStreamWriter.WAV_HEADER_BYTES.toLong())
                    val readChunk = ByteArray(12 * 1024) // divisible by both 2, 3, 4, and 6 byte frames
                    while (isActive) {
                        val n = fis.read(readChunk)
                        if (n <= 0) break
                        if (header.bitsPerSample == 16) {
                            track.write(readChunk, 0, n)
                        } else {
                            // Down-convert 24-bit LE samples to 16-bit LE chunks for universal AudioTrack output
                            val aligned = n - (n % 3)
                            val sampleCount = aligned / 3
                            val pcm16 = ShortArray(sampleCount)
                            for (i in 0 until sampleCount) {
                                val b1 = readChunk[i * 3 + 1].toInt() and 0xFF
                                val b2 = readChunk[i * 3 + 2].toInt()
                                pcm16[i] = ((b2 shl 8) or b1).toShort()
                            }
                            track.write(pcm16, 0, sampleCount)
                        }
                    }
                }
                withContext(Dispatchers.Main) { onFinished() }
            } catch (_: CancellationException) {
                // Normal stop
            } catch (_: Throwable) {
                withContext(Dispatchers.Main) { onFinished() }
            } finally {
                runCatching { track?.stop() }
                runCatching { track?.release() }
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
    }
}
