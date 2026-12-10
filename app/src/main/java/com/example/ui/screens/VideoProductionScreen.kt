package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AudioConversionRecord
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.video.RenderedVideoArtifact
import com.example.video.VideoAspectPreset
import com.example.video.VideoGradePreset
import com.example.video.VideoProductionConfig
import com.example.video.VideoProductionEngine
import com.example.video.VideoStoryboardSlide
import com.example.video.VideoTransitionEffect
import java.io.File
import java.util.Locale

data class VideoProductionUiState(
    val config: VideoProductionConfig = VideoProductionConfig(),
    val slides: List<VideoStoryboardSlide> = listOf(
        VideoStoryboardSlide(
            id = "slide-intro-seed",
            displayName = "Anika Intro Title",
            titleOverlay = "ANIKA INCORPORATED",
            subtitleOverlay = "Base 8453 • GarciaSound Studio Production",
            durationSec = 3,
            transition = VideoTransitionEffect.KEN_BURNS_ZOOM,
        ),
        VideoStoryboardSlide(
            id = "slide-feature-seed",
            displayName = "Feature Scene",
            titleOverlay = "SOVEREIGN CREATOR SUITE",
            subtitleOverlay = "On-Device 432/528 Hz Audio & H.264 Video",
            durationSec = 3,
            transition = VideoTransitionEffect.CROSSFADE,
        ),
    ),
    val isRendering: Boolean = false,
    val renderProgress: Float = 0f,
    val renderStageLabel: String = "Idle",
    val renderedVideos: List<RenderedVideoArtifact> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

@Composable
fun VideoProductionScreen(
    state: VideoProductionUiState,
    latestConvertedWav: AudioConversionRecord? = null,
    onUpdateProjectTitle: (String) -> Unit = {},
    onSelectAspectPreset: (VideoAspectPreset) -> Unit = {},
    onSelectGradePreset: (VideoGradePreset) -> Unit = {},
    onSelectFps: (Int) -> Unit = {},
    onImportImageUris: (List<Uri>) -> Unit = {},
    onAddTitleSlide: () -> Unit = {},
    onUpdateSlide: (VideoStoryboardSlide) -> Unit = {},
    onMoveSlide: (index: Int, delta: Int) -> Unit = { _, _ -> },
    onRemoveSlide: (String) -> Unit = {},
    onAttachAudioUri: (Uri) -> Unit = {},
    onAttachConvertedWav: (AudioConversionRecord) -> Unit = {},
    onClearAudio: () -> Unit = {},
    onRenderMp4: () -> Unit = {},
    onCancelRender: () -> Unit = {},
    onExportMp4ToUri: (RenderedVideoArtifact, Uri) -> Unit = { _, _ -> },
    onClearMessages: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val timeline = remember(state.slides, state.config) {
        VideoProductionEngine.computeTimelineSummary(state.slides, state.config)
    }

    var scrubProgress by remember { mutableFloatStateOf(0.25f) }
    var pendingExportArtifact by remember { mutableStateOf<RenderedVideoArtifact?>(null) }

    val pickVisualsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(12),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportImageUris(uris)
        }
    }

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onAttachAudioUri(uri)
        }
    }

    val exportMp4Launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("video/mp4"),
    ) { destUri ->
        val artifact = pendingExportArtifact
        pendingExportArtifact = null
        if (destUri != null && artifact != null) {
            onExportMp4ToUri(artifact, destUri)
        }
    }

    // Live frame preview bitmap (480px wide proportional aspect)
    val previewBitmap = remember(state.slides, state.config.aspectPreset, state.config.gradePreset, scrubProgress) {
        val previewW = when (state.config.aspectPreset) {
            VideoAspectPreset.HD_16_9 -> 480
            VideoAspectPreset.VERTICAL_9_16 -> 270
            VideoAspectPreset.SQUARE_1_1 -> 360
        }
        val previewH = when (state.config.aspectPreset) {
            VideoAspectPreset.HD_16_9 -> 270
            VideoAspectPreset.VERTICAL_9_16 -> 480
            VideoAspectPreset.SQUARE_1_1 -> 360
        }
        val bmp = Bitmap.createBitmap(previewW, previewH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (state.slides.isNotEmpty() && timeline.totalDurationSec > 0) {
            val targetSec = scrubProgress.coerceIn(0f, 1f) * timeline.totalDurationSec.toFloat()
            var acc = 0f
            var activeSlide = state.slides.first()
            var localProg = 0f
            for (s in state.slides) {
                val dur = s.durationSec.coerceIn(1, 15).toFloat()
                if (targetSec <= acc + dur || s == state.slides.last()) {
                    activeSlide = s
                    localProg = ((targetSec - acc) / dur).coerceIn(0f, 1f)
                    break
                }
                acc += dur
            }
            VideoProductionEngine.drawStoryboardFrame(
                canvas = canvas,
                width = previewW,
                height = previewH,
                slide = activeSlide,
                slideBitmap = null,
                nextSlideBitmap = null,
                slideProgress = localProg,
                grade = state.config.gradePreset,
                globalTimeSec = targetSec,
                totalDurationSec = timeline.totalDurationSec,
            )
        }
        bmp
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .testTag("video_production_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header & Timeline Summary
            item(key = "vp_header") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "ANIKA STUDIO • ON-DEVICE MP4 ENCODER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Video Production Maker",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Badge(containerColor = brand.emeraldContainer) {
                                Text(
                                    text = "H.264 LOCAL",
                                    color = brand.emerald,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "${timeline.slideCount} slide(s) • ${timeline.totalDurationSec}s (${timeline.totalFrameCount} frames) • ${timeline.width}×${timeline.height} @ ${timeline.fps}fps • Audio: ${if (timeline.hasAudioAttached) "Attached" else "Silent"}",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = brand.cyan,
                            modifier = Modifier.testTag("vp_timeline_summary"),
                        )
                    }
                }
            }

            // Status / Error Banner
            state.errorMessage?.let { err ->
                item(key = "vp_error") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vp_error_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = err,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onClearMessages) { Text("Dismiss") }
                        }
                    }
                }
            }

            state.statusMessage?.let { ok ->
                item(key = "vp_status") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.emeraldContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vp_status_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = ok,
                                color = brand.emerald,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onClearMessages) { Text("OK") }
                        }
                    }
                }
            }

            // Live Canvas Preview & Timeline Scrubber
            item(key = "vp_preview") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "LIVE STORYBOARD MONITOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "Live Video Frame Preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(
                                        when (state.config.aspectPreset) {
                                            VideoAspectPreset.HD_16_9 -> 16f / 9f
                                            VideoAspectPreset.VERTICAL_9_16 -> 9f / 16f
                                            VideoAspectPreset.SQUARE_1_1 -> 1f
                                        },
                                    )
                                    .testTag("vp_canvas_preview"),
                            )
                        }
                        Slider(
                            value = scrubProgress,
                            onValueChange = { scrubProgress = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vp_timeline_scrubber"),
                        )
                    }
                }
            }

            // Project Settings & Media/Audio Pickers
            item(key = "vp_config") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("1. Production Settings & Media", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                        OutlinedTextField(
                            value = state.config.projectTitle,
                            onValueChange = onUpdateProjectTitle,
                            label = { Text("Production Title") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vp_project_title_input"),
                        )

                        Text("Aspect Ratio & Resolution", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VideoAspectPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = state.config.aspectPreset == preset,
                                    onClick = { onSelectAspectPreset(preset) },
                                    label = { Text(preset.label) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("vp_aspect_${preset.name}"),
                                )
                            }
                        }

                        Text("Visual Grade", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VideoGradePreset.entries.forEach { grade ->
                                FilterChip(
                                    selected = state.config.gradePreset == grade,
                                    onClick = { onSelectGradePreset(grade) },
                                    label = { Text(grade.label) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("vp_grade_${grade.name}"),
                                )
                            }
                        }

                        Text("Frame Rate", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(15, 24, 30).forEach { fps ->
                                FilterChip(
                                    selected = state.config.fps == fps,
                                    onClick = { onSelectFps(fps) },
                                    label = { Text("$fps FPS") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("vp_fps_$fps"),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    pickVisualsLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                enabled = !state.isRendering,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("vp_pick_photos_btn"),
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Photos")
                            }
                            OutlinedButton(
                                onClick = onAddTitleSlide,
                                enabled = !state.isRendering,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("vp_add_title_slide_btn"),
                            ) {
                                Icon(Icons.Filled.PostAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Title Slide")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                                enabled = !state.isRendering,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("vp_pick_audio_btn"),
                            ) {
                                Icon(Icons.Filled.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(state.config.audioDisplayName ?: "Attach Audio Track")
                            }
                            if (timeline.hasAudioAttached) {
                                IconButton(
                                    onClick = onClearAudio,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("vp_clear_audio_btn"),
                                ) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear attached audio")
                                }
                            }
                        }

                        if (latestConvertedWav != null) {
                            OutlinedButton(
                                onClick = { onAttachConvertedWav(latestConvertedWav) },
                                enabled = !state.isRendering,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("vp_attach_latest_wav_btn"),
                            ) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Use Converted WAV: ${latestConvertedWav.outputFileName}")
                            }
                        }
                    }
                }
            }

            // Storyboard Slides Editor
            item(key = "vp_slides_header") {
                Text(
                    text = "2. Storyboard Timeline (${state.slides.size} Slides)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            itemsIndexed(state.slides, key = { _, s -> s.id }) { index, slide ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vp_slide_${slide.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "#${index + 1} • ${slide.displayName} (${slide.durationSec}s)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row {
                                IconButton(
                                    onClick = { onMoveSlide(index, -1) },
                                    enabled = index > 0 && !state.isRendering,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move slide up")
                                }
                                IconButton(
                                    onClick = { onMoveSlide(index, 1) },
                                    enabled = index < state.slides.lastIndex && !state.isRendering,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move slide down")
                                }
                                IconButton(
                                    onClick = { onRemoveSlide(slide.id) },
                                    enabled = state.slides.size > 1 && !state.isRendering,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete slide")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = slide.titleOverlay,
                            onValueChange = { onUpdateSlide(slide.copy(titleOverlay = it)) },
                            label = { Text("Headline Overlay") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = slide.subtitleOverlay,
                            onValueChange = { onUpdateSlide(slide.copy(subtitleOverlay = it)) },
                            label = { Text("Subtitle / Lower Third") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(2, 3, 5, 8).forEach { sec ->
                                FilterChip(
                                    selected = slide.durationSec == sec,
                                    onClick = { onUpdateSlide(slide.copy(durationSec = sec)) },
                                    label = { Text("${sec}s") },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                            VideoTransitionEffect.entries.forEach { fx ->
                                FilterChip(
                                    selected = slide.transition == fx,
                                    onClick = { onUpdateSlide(slide.copy(transition = fx)) },
                                    label = { Text(fx.label) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }
                    }
                }
            }

            // Render Controls
            item(key = "vp_render_card") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onRenderMp4,
                            enabled = timeline.readyToRender && !state.isRendering,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("vp_render_mp4_btn"),
                        ) {
                            Icon(Icons.Filled.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Render Local MP4 (${timeline.totalDurationSec}s)")
                        }

                        if (state.isRendering) {
                            LinearProgressIndicator(
                                progress = { state.renderProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("vp_render_progress_bar"),
                            )
                            Text(
                                text = "${(state.renderProgress * 100).toInt()}% • ${state.renderStageLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            OutlinedButton(
                                onClick = onCancelRender,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("vp_cancel_render_btn"),
                            ) {
                                Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Cancel MP4 Render")
                            }
                        }
                    }
                }
            }

            // Rendered MP4 Library
            if (state.renderedVideos.isNotEmpty()) {
                item(key = "vp_outputs_header") {
                    Text(
                        text = "Rendered MP4 Productions (${state.renderedVideos.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                itemsIndexed(state.renderedVideos, key = { _, v -> v.id }) { _, artifact ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("vp_rendered_${artifact.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Filled.Videocam, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = artifact.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (artifact.verifiedByExtractor) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = "Verified MP4", tint = brand.emerald, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                text = "${artifact.width}×${artifact.height} • ${artifact.fps}fps • ${artifact.durationMs / 1000L}s • ${String.format(Locale.US, "%.2f MB", artifact.fileSizeBytes / (1024.0 * 1024.0))} • ${if (artifact.hasAudioTrack) "H.264 + AAC" else "H.264 Video"}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            Text(
                                text = artifact.outputFilePath,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            OutlinedButton(
                                onClick = {
                                    pendingExportArtifact = artifact
                                    val defaultName = File(artifact.outputFilePath).name.ifBlank { "${artifact.title}.mp4" }
                                    exportMp4Launcher.launch(defaultName)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("vp_export_mp4_${artifact.id}"),
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export MP4 via SAF")
                            }
                        }
                    }
                }
            }
        }
    }
}
