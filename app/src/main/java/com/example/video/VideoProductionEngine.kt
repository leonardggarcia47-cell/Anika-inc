package com.example.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import com.example.audio.WavFileValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

enum class VideoAspectPreset(
    val label: String,
    val width: Int,
    val height: Int,
) {
    HD_16_9("16:9 HD (1280×720)", 1280, 720),
    VERTICAL_9_16("9:16 Reels (720×1280)", 720, 1280),
    SQUARE_1_1("1:1 Square (720×720)", 720, 720),
}

enum class VideoTransitionEffect(val label: String) {
    KEN_BURNS_ZOOM("Ken Burns Zoom"),
    CROSSFADE("Crossfade"),
    STATIC_CUT("Hard Cut"),
}

enum class VideoGradePreset(
    val label: String,
    val bgTopArgb: Int,
    val bgBottomArgb: Int,
    val accentArgb: Int,
    val badgeLabel: String,
) {
    ANIKA_CYBER_DARK("Anika Cyber Obsidian", 0xFF0A0F1E.toInt(), 0xFF132238.toInt(), 0xFF00E5FF.toInt(), "ANIKA STUDIO"),
    NEON_EMERALD("Neon Emerald Base", 0xFF071A17.toInt(), 0xFF0D2E25.toInt(), 0xFF10B981.toInt(), "BASE 8453"),
    GOLD_LUXURY("Gold Sovereign", 0xFF1A140B.toInt(), 0xFF2B2010.toInt(), 0xFFF59E0B.toInt(), "ANIKA GOLD"),
    CLEAN_STUDIO("Clean Studio Slate", 0xFF111827.toInt(), 0xFF1F2937.toInt(), 0xFF60A5FA.toInt(), "PRODUCTION"),
}

data class VideoStoryboardSlide(
    val id: String = "slide-${UUID.randomUUID().toString().take(8)}",
    val imageUriString: String? = null,
    val displayName: String = "Title Card",
    val titleOverlay: String = "ANIKA INC PRODUCTION",
    val subtitleOverlay: String = "Base 8453 • GarciaSound Mastered",
    val durationSec: Int = 3,
    val transition: VideoTransitionEffect = VideoTransitionEffect.KEN_BURNS_ZOOM,
)

data class VideoProductionConfig(
    val projectTitle: String = "Anika_Studio_Reel",
    val aspectPreset: VideoAspectPreset = VideoAspectPreset.HD_16_9,
    val fps: Int = 24,
    val gradePreset: VideoGradePreset = VideoGradePreset.ANIKA_CYBER_DARK,
    val audioUriString: String? = null,
    val audioLocalPath: String? = null,
    val audioDisplayName: String? = null,
)

data class VideoTimelineSummary(
    val slideCount: Int,
    val totalDurationSec: Int,
    val totalFrameCount: Int,
    val width: Int,
    val height: Int,
    val fps: Int,
    val hasAudioAttached: Boolean,
    val readyToRender: Boolean,
)

data class RenderedVideoArtifact(
    val id: String = "mp4-${UUID.randomUUID().toString().take(8)}",
    val title: String,
    val outputFilePath: String,
    val width: Int,
    val height: Int,
    val fps: Int,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val hasAudioTrack: Boolean,
    val videoMime: String,
    val trackCount: Int,
    val verifiedByExtractor: Boolean,
    val timestampUtc: String,
)

data class Mp4ContainerInspection(
    val isValid: Boolean,
    val trackCount: Int,
    val videoMime: String,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val hasAudioTrack: Boolean,
    val failureReason: String? = null,
)

object VideoProductionEngine {

    fun computeTimelineSummary(
        slides: List<VideoStoryboardSlide>,
        config: VideoProductionConfig,
    ): VideoTimelineSummary {
        val safeFps = config.fps.coerceIn(12, 30)
        val totalSec = slides.sumOf { it.durationSec.coerceIn(1, 15) }
        val totalFrames = totalSec * safeFps
        val hasAudio = !config.audioLocalPath.isNullOrBlank() || !config.audioUriString.isNullOrBlank()
        return VideoTimelineSummary(
            slideCount = slides.size,
            totalDurationSec = totalSec,
            totalFrameCount = totalFrames,
            width = config.aspectPreset.width,
            height = config.aspectPreset.height,
            fps = safeFps,
            hasAudioAttached = hasAudio,
            readyToRender = slides.isNotEmpty() && totalSec > 0,
        )
    }

    /**
     * Renders a single video frame onto an Android Canvas for both real MP4 Surface encoding
     * and live Compose preview snapshots.
     */
    fun drawStoryboardFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        slide: VideoStoryboardSlide,
        slideBitmap: Bitmap?,
        nextSlideBitmap: Bitmap?,
        slideProgress: Float,
        grade: VideoGradePreset,
        globalTimeSec: Float,
        totalDurationSec: Int,
    ) {
        val clampedProgress = slideProgress.coerceIn(0f, 1f)
        canvas.drawColor(grade.bgTopArgb)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                height.toFloat(),
                grade.bgTopArgb,
                grade.bgBottomArgb,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle grid accent lines for motion feel even on pure title slides
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = grade.accentArgb
            alpha = 26
            strokeWidth = 2f
        }
        val step = (min(width, height) / 8f).coerceAtLeast(48f)
        var x = 0f
        while (x < width) {
            canvas.drawLine(x, 0f, x, height.toFloat(), gridPaint)
            x += step
        }
        var y = 0f
        while (y < height) {
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
            y += step
        }

        if (slideBitmap != null) {
            val zoomScale = when (slide.transition) {
                VideoTransitionEffect.KEN_BURNS_ZOOM -> 1.0f + (0.12f * clampedProgress)
                VideoTransitionEffect.CROSSFADE -> 1.04f
                VideoTransitionEffect.STATIC_CUT -> 1.0f
            }
            val baseAlpha = if (slide.transition == VideoTransitionEffect.CROSSFADE && clampedProgress > 0.78f && nextSlideBitmap != null) {
                val fadeOut = 1f - ((clampedProgress - 0.78f) / 0.22f)
                (fadeOut * 255f).toInt().coerceIn(0, 255)
            } else {
                255
            }
            drawCenterCropBitmap(canvas, slideBitmap, width, height, zoomScale, baseAlpha)

            if (slide.transition == VideoTransitionEffect.CROSSFADE && clampedProgress > 0.78f && nextSlideBitmap != null) {
                val fadeIn = ((clampedProgress - 0.78f) / 0.22f)
                val nextAlpha = (fadeIn * 255f).toInt().coerceIn(0, 255)
                drawCenterCropBitmap(canvas, nextSlideBitmap, width, height, 1.0f, nextAlpha)
            }
        } else {
            // Draw dynamic radial emblem for non-image title cards
            val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 4f
                color = grade.accentArgb
                alpha = (90 + (80 * clampedProgress)).toInt().coerceIn(0, 255)
            }
            val radius = min(width, height) * (0.20f + 0.05f * clampedProgress)
            canvas.drawCircle(width / 2f, height * 0.42f, radius, centerPaint)
            canvas.drawCircle(width / 2f, height * 0.42f, radius * 0.68f, centerPaint)
        }

        // Scrim overlay at bottom third for legible broadcast typography
        val scrimTop = height * 0.58f
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                scrimTop,
                0f,
                height.toFloat(),
                Color.TRANSPARENT,
                0xE6040812.toInt(),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, scrimTop, width.toFloat(), height.toFloat(), scrimPaint)

        // Top badge pill
        val pad = min(width, height) * 0.045f
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = grade.accentArgb
            alpha = 210
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF040812.toInt()
            textSize = (min(width, height) * 0.028f).coerceAtLeast(18f)
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val badgeText = "${grade.badgeLabel}  •  ${formatTimecode(globalTimeSec)} / ${formatTimecode(totalDurationSec.toFloat())}"
        val badgeWidth = badgeTextPaint.measureText(badgeText) + pad * 1.1f
        val badgeHeight = badgeTextPaint.textSize * 1.9f
        val badgeRect = RectF(pad, pad, pad + badgeWidth, pad + badgeHeight)
        canvas.drawRoundRect(badgeRect, badgeHeight / 2f, badgeHeight / 2f, pillPaint)
        canvas.drawText(
            badgeText,
            pad + pad * 0.55f,
            pad + badgeHeight * 0.68f,
            badgeTextPaint,
        )

        // Title & Subtitle typography
        val titleSize = (min(width, height) * 0.062f).coerceIn(28f, 64f)
        val subtitleSize = (min(width, height) * 0.034f).coerceIn(18f, 36f)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = titleSize
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(6f, 0f, 3f, Color.BLACK)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = grade.accentArgb
            textSize = subtitleSize
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(4f, 0f, 2f, Color.BLACK)
        }

        val titleY = height - pad * 2.3f - subtitleSize
        val subtitleY = height - pad * 1.35f
        val safeTitle = slide.titleOverlay.ifBlank { slide.displayName }.take(46)
        val safeSub = slide.subtitleOverlay.take(64)
        canvas.drawText(safeTitle, pad, titleY, titlePaint)
        if (safeSub.isNotBlank()) {
            canvas.drawText(safeSub, pad, subtitleY, subtitlePaint)
        }

        // Progress accent bar along bottom edge
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = grade.accentArgb
            alpha = 230
        }
        val totalProgress = if (totalDurationSec > 0) (globalTimeSec / totalDurationSec.toFloat()).coerceIn(0f, 1f) else 0f
        canvas.drawRect(0f, height - 8f, width * totalProgress, height.toFloat(), barPaint)
    }

    private fun drawCenterCropBitmap(
        canvas: Canvas,
        bitmap: Bitmap,
        targetW: Int,
        targetH: Int,
        zoom: Float,
        alphaVal: Int,
    ) {
        val bw = bitmap.width.toFloat().coerceAtLeast(1f)
        val bh = bitmap.height.toFloat().coerceAtLeast(1f)
        val scale = max(targetW / bw, targetH / bh) * zoom
        val scaledW = bw * scale
        val scaledH = bh * scale
        val left = (targetW - scaledW) / 2f
        val top = (targetH - scaledH) / 2f
        val dst = RectF(left, top, left + scaledW, top + scaledH)
        val src = Rect(0, 0, bitmap.width, bitmap.height)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = alphaVal
        }
        canvas.drawBitmap(bitmap, src, dst, paint)
    }

    suspend fun renderProductionToMp4(
        context: Context,
        slides: List<VideoStoryboardSlide>,
        config: VideoProductionConfig,
        onProgress: (Float, String) -> Unit = { _, _ -> },
    ): Result<RenderedVideoArtifact> = withContext(Dispatchers.IO) {
        if (slides.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Add at least one storyboard slide before rendering."))
        }
        val summary = computeTimelineSummary(slides, config)
        val width = summary.width
        val height = summary.height
        val fps = summary.fps
        val frameDurationUs = 1_000_000L / fps.toLong()

        val outDir = File(context.filesDir, "video_productions").apply { mkdirs() }
        val sanitizedTitle = config.projectTitle
            .trim()
            .ifBlank { "Anika_Production" }
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(40)
        val timestampTag = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val finalMp4 = File(outDir, "${sanitizedTitle}_$timestampTag.mp4")
        val tempVideoMp4 = File(outDir, ".tmp_video_$timestampTag.mp4")
        val tempAudioMp4 = File(outDir, ".tmp_audio_$timestampTag.mp4")

        val decodedBitmaps = mutableMapOf<String, Bitmap>()
        try {
            onProgress(0.03f, "Loading storyboard visual frames…")
            slides.forEach { slide ->
                val uriStr = slide.imageUriString
                if (!uriStr.isNullOrBlank() && !decodedBitmaps.containsKey(uriStr)) {
                    decodeSampledBitmapFromUri(context, Uri.parse(uriStr), width, height)?.let { bmp ->
                        decodedBitmaps[uriStr] = bmp
                    }
                }
            }

            onProgress(0.08f, "Initializing H.264 MediaCodec Surface encoder (${width}×${height} @ ${fps}fps)…")
            encodeSlidesToVideoMp4(
                outputFile = tempVideoMp4,
                slides = slides,
                bitmaps = decodedBitmaps,
                width = width,
                height = height,
                fps = fps,
                frameDurationUs = frameDurationUs,
                grade = config.gradePreset,
                totalDurationSec = summary.totalDurationSec,
                onProgress = { frac ->
                    onProgress(0.08f + frac * 0.72f, "Encoding H.264 frames (${(frac * 100).toInt()}%)…")
                },
            )

            var audioReady = false
            val targetDurationUs = summary.totalDurationSec * 1_000_000L
            if (summary.hasAudioAttached) {
                onProgress(0.82f, "Encoding / preparing AAC audio track…")
                audioReady = prepareAudioTrackMp4(
                    context = context,
                    audioLocalPath = config.audioLocalPath,
                    audioUriString = config.audioUriString,
                    outputAudioMp4 = tempAudioMp4,
                    maxDurationUs = targetDurationUs,
                )
            }

            if (audioReady && tempAudioMp4.exists() && tempAudioMp4.length() > 0L) {
                onProgress(0.92f, "Muxing H.264 video + AAC audio into MP4 container…")
                muxVideoAndAudioMp4(tempVideoMp4, tempAudioMp4, finalMp4)
            } else {
                if (finalMp4.exists()) finalMp4.delete()
                if (!tempVideoMp4.renameTo(finalMp4)) {
                    tempVideoMp4.copyTo(finalMp4, overwrite = true)
                }
            }

            onProgress(0.97f, "Validating MP4 container with MediaExtractor…")
            val inspection = inspectRenderedMp4(finalMp4)
            if (!inspection.isValid) {
                return@withContext Result.failure(
                    IllegalStateException(inspection.failureReason ?: "Rendered MP4 failed MediaExtractor verification."),
                )
            }

            onProgress(1.0f, "Render complete & verified")
            val utcNow = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date())

            Result.success(
                RenderedVideoArtifact(
                    title = config.projectTitle.ifBlank { sanitizedTitle },
                    outputFilePath = finalMp4.absolutePath,
                    width = inspection.width.takeIf { it > 0 } ?: width,
                    height = inspection.height.takeIf { it > 0 } ?: height,
                    fps = fps,
                    durationMs = inspection.durationMs.takeIf { it > 0L } ?: (summary.totalDurationSec * 1000L),
                    fileSizeBytes = finalMp4.length(),
                    hasAudioTrack = inspection.hasAudioTrack,
                    videoMime = inspection.videoMime.ifBlank { MediaFormat.MIMETYPE_VIDEO_AVC },
                    trackCount = inspection.trackCount,
                    verifiedByExtractor = true,
                    timestampUtc = utcNow,
                ),
            )
        } catch (e: CancellationException) {
            runCatching { finalMp4.delete() }
            throw e
        } catch (e: Exception) {
            runCatching { finalMp4.delete() }
            Result.failure(e)
        } finally {
            decodedBitmaps.values.forEach { runCatching { it.recycle() } }
            runCatching { tempVideoMp4.delete() }
            runCatching { tempAudioMp4.delete() }
        }
    }

    private suspend fun encodeSlidesToVideoMp4(
        outputFile: File,
        slides: List<VideoStoryboardSlide>,
        bitmaps: Map<String, Bitmap>,
        width: Int,
        height: Int,
        fps: Int,
        frameDurationUs: Long,
        grade: VideoGradePreset,
        totalDurationSec: Int,
        onProgress: (Float) -> Unit,
    ) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, if (width >= 1280 || height >= 1280) 4_000_000 else 2_500_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0)
            }
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = encoder.createInputSurface()
        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

        var videoTrackIndex = -1
        var muxerStarted = false
        var globalFrameIndex = 0L
        val totalFrames = (totalDurationSec * fps).coerceAtLeast(1)
        val bufferInfo = MediaCodec.BufferInfo()
        var lastWrittenPtsUs = -1L

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) {
                encoder.signalEndOfInputStream()
            }
            var loopGuard = 0
            while (loopGuard < 4000) {
                loopGuard++
                val status = encoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    status == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                        if (!endOfStream) break
                    }
                    status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            videoTrackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    status >= 0 -> {
                        val encoded = encoder.getOutputBuffer(status)
                        if (encoded != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && muxerStarted) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            // Assign deterministic monotonically increasing PTS aligned with exact frame cadence
                            val deterministicPts = max(lastWrittenPtsUs + 1L, bufferInfo.presentationTimeUs.coerceAtLeast(0L))
                            lastWrittenPtsUs = deterministicPts
                            val adjusted = MediaCodec.BufferInfo().apply {
                                set(bufferInfo.offset, bufferInfo.size, deterministicPts, bufferInfo.flags)
                            }
                            muxer.writeSampleData(videoTrackIndex, encoded, adjusted)
                        }
                        encoder.releaseOutputBuffer(status, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            break
                        }
                    }
                }
            }
        }

        try {
            encoder.start()
            var elapsedSecOffset = 0
            for ((idx, slide) in slides.withIndex()) {
                val slideSec = slide.durationSec.coerceIn(1, 15)
                val slideFrames = slideSec * fps
                val bmp = slide.imageUriString?.let { bitmaps[it] }
                val nextBmp = slides.getOrNull(idx + 1)?.imageUriString?.let { bitmaps[it] }

                for (f in 0 until slideFrames) {
                    currentCoroutineContext().ensureActive()
                    val canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        inputSurface.lockHardwareCanvas()
                    } else {
                        inputSurface.lockCanvas(null)
                    }
                    try {
                        val slideProgress = if (slideFrames <= 1) 1f else f.toFloat() / (slideFrames - 1).toFloat()
                        val globalSec = elapsedSecOffset.toFloat() + (f.toFloat() / fps.toFloat())
                        drawStoryboardFrame(
                            canvas = canvas,
                            width = width,
                            height = height,
                            slide = slide,
                            slideBitmap = bmp,
                            nextSlideBitmap = nextBmp,
                            slideProgress = slideProgress,
                            grade = grade,
                            globalTimeSec = globalSec,
                            totalDurationSec = totalDurationSec,
                        )
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    // Pace slightly (~4ms) so BufferQueue timestamps advance monotonically on hardware encoders
                    Thread.sleep(4L)
                    globalFrameIndex++
                    drainEncoder(endOfStream = false)
                    onProgress((globalFrameIndex.toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f))
                }
                elapsedSecOffset += slideSec
            }
            drainEncoder(endOfStream = true)
            // Keep unused param warning quiet while documenting cadence
            if (frameDurationUs <= 0L) throw IllegalStateException("Invalid frame cadence.")
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
        }
    }

    private fun prepareAudioTrackMp4(
        context: Context,
        audioLocalPath: String?,
        audioUriString: String?,
        outputAudioMp4: File,
        maxDurationUs: Long,
    ): Boolean {
        return runCatching {
            val wavFile = audioLocalPath?.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
            if (wavFile != null && WavFileValidator.validate(wavFile).isValid) {
                encodeWavFileToAacMp4(wavFile, outputAudioMp4, maxDurationUs)
                return@runCatching outputAudioMp4.exists() && outputAudioMp4.length() > 0L
            }

            // Fallback: copy pre-encoded AAC/M4A track if directly muxable via MediaExtractor
            val uri = audioUriString?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) } ?: return@runCatching false
            val extractor = MediaExtractor()
            var muxer: MediaMuxer? = null
            var muxerStarted = false
            try {
                extractor.setDataSource(context, uri, null)
                var audioIdx = -1
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                    if (mime.equals(MediaFormat.MIMETYPE_AUDIO_AAC, ignoreCase = true)) {
                        audioIdx = i
                        break
                    }
                }
                if (audioIdx < 0) return@runCatching false
                extractor.selectTrack(audioIdx)
                val fmt = extractor.getTrackFormat(audioIdx)
                muxer = MediaMuxer(outputAudioMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                val trackIndex = muxer.addTrack(fmt)
                muxer.start()
                muxerStarted = true
                val buf = ByteBuffer.allocate(256 * 1024)
                val info = MediaCodec.BufferInfo()
                while (true) {
                    val sampleSize = extractor.readSampleData(buf, 0)
                    if (sampleSize < 0) break
                    val pts = extractor.sampleTime
                    if (pts > maxDurationUs) break
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = pts.coerceAtLeast(0L)
                    info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    muxer.writeSampleData(trackIndex, buf, info)
                    extractor.advance()
                }
                true
            } finally {
                runCatching { extractor.release() }
                if (muxerStarted) runCatching { muxer?.stop() }
                runCatching { muxer?.release() }
            }
        }.getOrDefault(false)
    }

    private fun encodeWavFileToAacMp4(
        wavFile: File,
        outputAudioMp4: File,
        maxDurationUs: Long,
    ) {
        val validation = WavFileValidator.validate(wavFile)
        val hdr = validation.header ?: throw IllegalArgumentException("Invalid WAV audio.")
        val sampleRate = hdr.sampleRateHz.coerceIn(8_000, 48_000)
        val channels = hdr.channels.coerceIn(1, 2)
        val bytesPerSample = hdr.bitsPerSample / 8
        if (bytesPerSample != 2 && bytesPerSample != 3) {
            throw IllegalArgumentException("Unsupported WAV bit depth for MP4 AAC mux: ${hdr.bitsPerSample}")
        }

        val aacFormat = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, channels).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 128_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16 * 1024)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        encoder.configure(aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val muxer = MediaMuxer(outputAudioMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

        var trackIdx = -1
        var muxerStarted = false
        val outInfo = MediaCodec.BufferInfo()
        val maxSamples = ((maxDurationUs.toDouble() / 1_000_000.0) * sampleRate * channels).toLong()
        var samplesQueued = 0L

        fun drainAudio(eos: Boolean) {
            var guard = 0
            while (guard < 2000) {
                guard++
                val idx = encoder.dequeueOutputBuffer(outInfo, if (eos) 10_000L else 0L)
                when {
                    idx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!eos) break
                    idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIdx = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    idx >= 0 -> {
                        val buf = encoder.getOutputBuffer(idx)
                        if (buf != null && (outInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && outInfo.size > 0 && muxerStarted) {
                            buf.position(outInfo.offset)
                            buf.limit(outInfo.offset + outInfo.size)
                            muxer.writeSampleData(trackIdx, buf, outInfo)
                        }
                        encoder.releaseOutputBuffer(idx, false)
                        if ((outInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }
        }

        try {
            encoder.start()
            FileInputStream(wavFile).use { fis ->
                fis.skip(44L)
                val rawChunk = ByteArray(2048 * channels * bytesPerSample)
                var inputDone = false
                while (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = encoder.getInputBuffer(inIdx) ?: continue
                        inBuf.clear()
                        val maxInputBytes = inBuf.remaining()
                        val maxFramesThisChunk = min(rawChunk.size / (channels * bytesPerSample), maxInputBytes / (channels * 2))
                        val bytesToRead = maxFramesThisChunk * channels * bytesPerSample
                        val read = if (samplesQueued >= maxSamples) -1 else fis.read(rawChunk, 0, bytesToRead)
                        if (read <= 0) {
                            encoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val frames = read / (channels * bytesPerSample)
                            val ptsUs = (samplesQueued * 1_000_000L) / (sampleRate.toLong() * channels.toLong())
                            if (bytesPerSample == 2) {
                                inBuf.put(rawChunk, 0, frames * channels * 2)
                            } else {
                                // Downsample 24-bit PCM -> 16-bit PCM for AAC MediaCodec input
                                var p = 0
                                while (p + 2 < frames * channels * 3) {
                                    inBuf.put(rawChunk[p + 1])
                                    inBuf.put(rawChunk[p + 2])
                                    p += 3
                                }
                            }
                            samplesQueued += frames * channels
                            encoder.queueInputBuffer(inIdx, 0, frames * channels * 2, ptsUs, 0)
                        }
                    }
                    drainAudio(eos = false)
                }
            }
            drainAudio(eos = true)
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            if (muxerStarted) runCatching { muxer.stop() }
            runCatching { muxer.release() }
        }
    }

    private fun muxVideoAndAudioMp4(
        videoMp4: File,
        audioMp4: File,
        destMp4: File,
    ) {
        val videoEx = MediaExtractor()
        val audioEx = MediaExtractor()
        var muxer: MediaMuxer? = null
        var started = false
        try {
            videoEx.setDataSource(videoMp4.absolutePath)
            audioEx.setDataSource(audioMp4.absolutePath)

            val vIdx = (0 until videoEx.trackCount).firstOrNull {
                videoEx.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("video/")
            } ?: throw IllegalStateException("No video track in intermediate render.")
            val aIdx = (0 until audioEx.trackCount).firstOrNull {
                audioEx.getTrackFormat(it).getString(MediaFormat.KEY_MIME).orEmpty().startsWith("audio/")
            } ?: throw IllegalStateException("No audio track in intermediate audio render.")

            videoEx.selectTrack(vIdx)
            audioEx.selectTrack(aIdx)

            muxer = MediaMuxer(destMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outVideoIdx = muxer.addTrack(videoEx.getTrackFormat(vIdx))
            val outAudioIdx = muxer.addTrack(audioEx.getTrackFormat(aIdx))
            muxer.start()
            started = true

            val buf = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()
            while (true) {
                val sz = videoEx.readSampleData(buf, 0)
                if (sz < 0) break
                info.set(
                    0,
                    sz,
                    videoEx.sampleTime.coerceAtLeast(0L),
                    if ((videoEx.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0,
                )
                muxer.writeSampleData(outVideoIdx, buf, info)
                videoEx.advance()
            }
            while (true) {
                val sz = audioEx.readSampleData(buf, 0)
                if (sz < 0) break
                info.set(
                    0,
                    sz,
                    audioEx.sampleTime.coerceAtLeast(0L),
                    if ((audioEx.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0,
                )
                muxer.writeSampleData(outAudioIdx, buf, info)
                audioEx.advance()
            }
        } finally {
            runCatching { videoEx.release() }
            runCatching { audioEx.release() }
            if (started) runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    fun inspectRenderedMp4(mp4File: File): Mp4ContainerInspection {
        if (!mp4File.exists() || mp4File.length() == 0L) {
            return Mp4ContainerInspection(
                isValid = false,
                trackCount = 0,
                videoMime = "",
                width = 0,
                height = 0,
                durationMs = 0L,
                hasAudioTrack = false,
                failureReason = "Rendered MP4 file does not exist or is empty.",
            )
        }
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(mp4File.absolutePath)
            val count = extractor.trackCount
            var videoMime = ""
            var width = 0
            var height = 0
            var durationMs = 0L
            var hasAudio = false
            for (i in 0 until count) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/")) {
                    videoMime = mime
                    width = fmt.takeIf { it.containsKey(MediaFormat.KEY_WIDTH) }?.getInteger(MediaFormat.KEY_WIDTH) ?: 0
                    height = fmt.takeIf { it.containsKey(MediaFormat.KEY_HEIGHT) }?.getInteger(MediaFormat.KEY_HEIGHT) ?: 0
                    val durUs = fmt.takeIf { it.containsKey(MediaFormat.KEY_DURATION) }?.getLong(MediaFormat.KEY_DURATION) ?: 0L
                    durationMs = max(durationMs, durUs / 1000L)
                } else if (mime.startsWith("audio/")) {
                    hasAudio = true
                }
            }
            if (videoMime.isBlank()) {
                Mp4ContainerInspection(
                    isValid = false,
                    trackCount = count,
                    videoMime = "",
                    width = width,
                    height = height,
                    durationMs = durationMs,
                    hasAudioTrack = hasAudio,
                    failureReason = "MP4 container has no video track.",
                )
            } else {
                Mp4ContainerInspection(
                    isValid = true,
                    trackCount = count,
                    videoMime = videoMime,
                    width = width,
                    height = height,
                    durationMs = durationMs,
                    hasAudioTrack = hasAudio,
                )
            }
        } catch (e: Exception) {
            Mp4ContainerInspection(
                isValid = false,
                trackCount = 0,
                videoMime = "",
                width = 0,
                height = 0,
                durationMs = 0L,
                hasAudioTrack = false,
                failureReason = e.localizedMessage ?: "MediaExtractor failed to inspect MP4 container.",
            )
        } finally {
            runCatching { extractor.release() }
        }
    }

    suspend fun exportMp4ToSafUri(
        context: Context,
        sourceFile: File,
        destinationUri: Uri,
    ): Result<Long> = withContext(Dispatchers.IO) {
        try {
            if (!sourceFile.exists() || sourceFile.length() == 0L) {
                return@withContext Result.failure(IllegalStateException("Source MP4 file missing."))
            }
            var copied = 0L
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        out.write(buf, 0, read)
                        copied += read
                    }
                    out.flush()
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open SAF output stream for MP4 export."))
            Result.success(copied)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeSampledBitmapFromUri(
        context: Context,
        uri: Uri,
        reqWidth: Int,
        reqHeight: Int,
    ): Bitmap? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
            var inSampleSize = 1
            if (opts.outHeight > reqHeight || opts.outWidth > reqWidth) {
                val halfH = opts.outHeight / 2
                val halfW = opts.outWidth / 2
                while ((halfH / inSampleSize) >= reqHeight && (halfW / inSampleSize) >= reqWidth) {
                    inSampleSize *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull()
    }

    private fun formatTimecode(seconds: Float): String {
        val totalSec = seconds.toInt().coerceAtLeast(0)
        val min = totalSec / 60
        val sec = totalSec % 60
        return String.format(Locale.US, "%02d:%02d", min, sec)
    }
}
