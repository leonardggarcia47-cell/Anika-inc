package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.AudioConversionConfig
import com.example.audio.AudioConversionRecord
import com.example.audio.AudioOutputFormat
import com.example.audio.BitDepthOption
import com.example.audio.ChannelOption
import com.example.audio.ConversionProgressState
import com.example.audio.ConversionStatus
import com.example.audio.ExportedStemArtifact
import com.example.audio.ImportedAudioFileInfo
import com.example.audio.SampleRateOption
import com.example.audio.WavMasterAnalysisReport
import com.example.audio.WavMasterProcessConfig
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.AnikaOperatorTools
import java.util.Locale

data class AudioConverterUiState(
    val importedFiles: List<ImportedAudioFileInfo> = emptyList(),
    val config: AudioConversionConfig = AudioConversionConfig(),
    val progress: ConversionProgressState = ConversionProgressState(),
    val conversionHistory: List<AudioConversionRecord> = emptyList(),
    val activePreviewRecordId: String? = null,
    val lastError: String? = null,
    val statusMessage: String? = null,
    val lastRoyaltySummary: String? = null,
    val isProcessingDsp: Boolean = false,
    val lastDspReport: WavMasterAnalysisReport? = null,
) {
    val latestCompletedRecord: AudioConversionRecord?
        get() = conversionHistory.firstOrNull { it.status == ConversionStatus.COMPLETED && it.validatedWav }
}

@Composable
fun AudioConverterScreen(
    state: AudioConverterUiState,
    activeHarmonicStem: ExportedStemArtifact? = null,
    onImportSafUris: (List<Uri>) -> Unit = {},
    onImportHarmonicStem: (ExportedStemArtifact) -> Unit = {},
    onRemoveImportedFile: (String) -> Unit = {},
    onClearImportedQueue: () -> Unit = {},
    onSelectOutputFormat: (AudioOutputFormat) -> Unit = {},
    onSelectSampleRate: (SampleRateOption) -> Unit = {},
    onSelectBitDepth: (BitDepthOption) -> Unit = {},
    onSelectChannels: (ChannelOption) -> Unit = {},
    onStartConversion: () -> Unit = {},
    onCancelConversion: () -> Unit = {},
    onPreviewRecord: (AudioConversionRecord) -> Unit = {},
    onStopPreview: () -> Unit = {},
    onExportWavToUri: (AudioConversionRecord, Uri) -> Unit = { _, _ -> },
    onSendToSunoAudit: (AudioConversionRecord) -> Unit = {},
    onComputeOperatorRoyaltySplit: (AudioConversionRecord) -> Unit = {},
    onAnalyzeWav: (AudioConversionRecord) -> Unit = {},
    onMasterWavDsp: (AudioConversionRecord, WavMasterProcessConfig) -> Unit = { _, _ -> },
    onSendWavToVideoMaker: (AudioConversionRecord) -> Unit = {},
    onClearHistory: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var pendingExportRecord by remember { mutableStateOf<AudioConversionRecord?>(null) }

    val openAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportSafUris(uris)
        }
    }

    val createWavLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/wav"),
    ) { destUri ->
        val record = pendingExportRecord
        pendingExportRecord = null
        if (destUri != null && record != null) {
            onExportWavToUri(record, destUri)
        }
    }

    val totalQueuedDurationMs = state.importedFiles.sumOf { it.durationMs.coerceAtLeast(1000L) }
    val estimatedOutputBytes = if (state.importedFiles.isEmpty()) {
        0L
    } else {
        AnikaOperatorTools.estimateWavMasterOutputSizeBytes(
            durationMs = totalQueuedDurationMs,
            sampleRateHz = state.config.sampleRate.hz,
            bitDepth = state.config.bitDepth.bits,
            channels = state.config.channels.count,
        )
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .testTag("audio_converter_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            item(key = "converter_header") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SOUND LAB • LOCAL NATIVE TRANSCODER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "MP3-to-WAV Audio Converter",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Badge(containerColor = brand.emeraldContainer) {
                                Text(
                                    text = "LOCAL • NO UPLOAD",
                                    color = brand.emerald,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = "MediaExtractor + MediaCodec streaming decoder with RIFF/WAV 16-bit & 24-bit PCM validation. Source files stay untouched.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 1. Import Audio + Input File Information
            item(key = "import_and_input_info") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("converter_input_info_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "1. Import Audio & Input Info (${state.importedFiles.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            if (state.importedFiles.isNotEmpty()) {
                                TextButton(
                                    onClick = onClearImportedQueue,
                                    enabled = !state.progress.isConverting,
                                    modifier = Modifier.testTag("clear_queue_btn"),
                                ) {
                                    Text("Clear Queue")
                                }
                            }
                        }

                        Button(
                            onClick = {
                                openAudioLauncher.launch(arrayOf("audio/mpeg", "audio/mp3", "audio/*"))
                            },
                            enabled = !state.progress.isConverting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("import_audio_btn"),
                        ) {
                            Icon(Icons.Filled.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Import Audio (MP3 Single / Batch via SAF)")
                        }

                        if (activeHarmonicStem != null && activeHarmonicStem.file.exists()) {
                            OutlinedButton(
                                onClick = { onImportHarmonicStem(activeHarmonicStem) },
                                enabled = !state.progress.isConverting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("import_harmonic_stem_btn"),
                            ) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Load Sound Lab Stem: ${activeHarmonicStem.file.name}")
                            }
                        }

                        if (state.importedFiles.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Filled.AudioFile, contentDescription = null, tint = brand.cyan)
                                    Text(
                                        text = "Select one or multiple MP3 files from device storage to inspect codec, sample rate, channels, and duration.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            state.importedFiles.forEach { file ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("imported_file_${file.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = file.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${file.codecMime} • ${file.sourceSampleRateHz} Hz • ${if (file.sourceChannelCount == 1) "Mono" else "${file.sourceChannelCount}ch"} • ${file.durationFormatted} • ${formatBytes(file.sizeBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRemoveImportedFile(file.id) },
                                            enabled = !state.progress.isConverting,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("remove_imported_${file.id}"),
                                        ) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Remove ${file.displayName}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Output Format, Sample-Rate, Bit-Depth, Channel Selection
            item(key = "conversion_settings") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("converter_settings_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "2. Output Mastering Configuration",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )

                        Text("Output Format", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AudioOutputFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = state.config.outputFormat == fmt,
                                    onClick = { onSelectOutputFormat(fmt) },
                                    label = { Text(fmt.label) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("format_wav_chip"),
                                )
                            }
                        }

                        Text("Sample Rate", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SampleRateOption.entries.forEach { rate ->
                                FilterChip(
                                    selected = state.config.sampleRate == rate,
                                    onClick = { onSelectSampleRate(rate) },
                                    label = { Text(rate.label) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("sample_rate_${rate.hz}_chip"),
                                )
                            }
                        }

                        Text("Bit Depth (Linear PCM)", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BitDepthOption.entries.forEach { depth ->
                                FilterChip(
                                    selected = state.config.bitDepth == depth,
                                    onClick = { onSelectBitDepth(depth) },
                                    label = { Text(depth.label) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("bit_depth_${depth.bits}_chip"),
                                )
                            }
                        }

                        Text("Channel Layout", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ChannelOption.entries.forEach { ch ->
                                FilterChip(
                                    selected = state.config.channels == ch,
                                    onClick = { onSelectChannels(ch) },
                                    label = { Text(ch.label) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("channel_${ch.name.lowercase(Locale.US)}_chip"),
                                )
                            }
                        }

                        if (estimatedOutputBytes > 0L) {
                            Text(
                                text = "Estimated output size: ~${formatBytes(estimatedOutputBytes)} (streaming disk write)",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = brand.emerald,
                            )
                        }
                    }
                }
            }

            // 3. Convert Button, Progress, Cancel Operation, Error / Status
            item(key = "convert_controls") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onStartConversion,
                            enabled = state.importedFiles.isNotEmpty() && !state.progress.isConverting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("convert_audio_btn"),
                        ) {
                            Icon(Icons.Filled.Transform, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (state.importedFiles.size > 1) {
                                    "Convert Batch (${state.importedFiles.size} Files to WAV)"
                                } else {
                                    "Convert to WAV"
                                },
                            )
                        }

                        if (state.progress.isConverting) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("conversion_progress_card"),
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
                                            text = "Converting ${state.progress.currentFileIndex}/${state.progress.totalFiles}: ${state.progress.currentFileName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${(state.progress.progressFraction * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = FontFamily.Monospace,
                                            color = brand.cyan,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { state.progress.progressFraction.coerceIn(0f, 1f) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("conversion_progress_bar"),
                                    )
                                    Text(
                                        text = state.progress.stageLabel,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutlinedButton(
                                        onClick = onCancelConversion,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("cancel_conversion_btn"),
                                    ) {
                                        Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cancel Conversion")
                                    }
                                }
                            }
                        }

                        state.lastError?.let { err ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("converter_error_card"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                    Text(
                                        text = err,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }

                        state.statusMessage?.let { status ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = brand.emeraldContainer.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("converter_status_card"),
                            ) {
                                Text(
                                    text = status,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.emerald,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 4. Audio Preview & Export WAV for latest validated output
            state.latestCompletedRecord?.let { latest ->
                item(key = "preview_and_export_latest") {
                    val isPreviewing = state.activePreviewRecordId == latest.id
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("converter_latest_output_card"),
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
                                        text = "LATEST VALIDATED WAV OUTPUT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.emerald,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = latest.outputFileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Validated WAV", tint = brand.emerald)
                            }
                            Text(
                                text = "${latest.sampleRateHz} Hz • ${latest.bitDepth}-bit PCM • ${if (latest.channels == 1) "Mono" else "Stereo"} • ${formatDurationMs(latest.durationMs)} • ${formatBytes(latest.outputSizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        if (isPreviewing) onStopPreview() else onPreviewRecord(latest)
                                    },
                                    colors = if (isPreviewing) {
                                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                                    } else {
                                        ButtonDefaults.buttonColors()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag(if (isPreviewing) "stop_preview_wav_btn" else "preview_wav_btn"),
                                ) {
                                    Icon(
                                        imageVector = if (isPreviewing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isPreviewing) "Stop Preview" else "Preview WAV")
                                }
                                OutlinedButton(
                                    onClick = {
                                        pendingExportRecord = latest
                                        createWavLauncher.launch(latest.outputFileName)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("export_converted_wav_btn"),
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Export WAV")
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onAnalyzeWav(latest) },
                                    enabled = !state.isProcessingDsp,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("analyze_wav_btn"),
                                ) {
                                    Text("Measure Peak/RMS")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onMasterWavDsp(
                                            latest,
                                            WavMasterProcessConfig(
                                                normalizeToTargetDbfs = true,
                                                targetPeakDbfs = -1.0,
                                                fadeInMs = 250,
                                                fadeOutMs = 500,
                                                trackTitle = latest.outputFileName.substringBeforeLast('.'),
                                            ),
                                        )
                                    },
                                    enabled = !state.isProcessingDsp,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("master_wav_btn"),
                                ) {
                                    Text("Master -1 dBFS + Fades")
                                }
                                Button(
                                    onClick = { onSendWavToVideoMaker(latest) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("send_wav_to_video_btn"),
                                ) {
                                    Text("Use in Video Maker")
                                }
                            }

                            state.lastDspReport?.let { dsp ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("wav_dsp_report_card"),
                                ) {
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "PCM DSP (%s): Peak %.2f dBFS • RMS %.2f dBFS • Clipped %d • DC %.4f",
                                            dsp.fileName,
                                            dsp.peakDbfs,
                                            dsp.rmsDbfs,
                                            dsp.clippedSamplesCount,
                                            dsp.dcOffsetNorm,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = brand.cyan,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Conversion History & Downstream Integrations (Suno + AnikaOperatorTools)
            item(key = "conversion_history_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Conversion History (${state.conversionHistory.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    if (state.conversionHistory.isNotEmpty()) {
                        TextButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("clear_conversion_history_btn"),
                        ) {
                            Text("Clear History")
                        }
                    }
                }
            }

            state.lastRoyaltySummary?.let { royalty ->
                item(key = "royalty_split_banner") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = brand.violetContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("converter_royalty_summary_card"),
                    ) {
                        Text(
                            text = royalty,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            if (state.conversionHistory.isEmpty()) {
                item(key = "empty_history") {
                    Text(
                        text = "No WAV conversions recorded yet. Converted masters are logged here and anchored to the Anika Room audit ledger.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(state.conversionHistory, key = { it.id }) { record ->
                    val statusColor = when (record.status) {
                        ConversionStatus.COMPLETED -> brand.emerald
                        ConversionStatus.CANCELLED -> brand.amber
                        ConversionStatus.FAILED -> MaterialTheme.colorScheme.error
                    }
                    val isPreviewing = state.activePreviewRecordId == record.id
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("conversion_history_${record.id}"),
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
                                Text(
                                    text = record.outputFileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Badge(containerColor = statusColor.copy(alpha = 0.16f)) {
                                    Text(
                                        text = if (record.validatedWav) "${record.status.label} • RIFF OK" else record.status.label,
                                        color = statusColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Source: ${record.sourceFileName} • ${record.sampleRateHz} Hz • ${record.bitDepth}-bit • ${if (record.channels == 1) "Mono" else "Stereo"} • ${formatDurationMs(record.durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            Text(
                                text = "${record.timestampUtc} • Audit ${record.auditTxId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (record.outputFilePath.isNotBlank()) {
                                Text(
                                    text = record.outputFilePath,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            record.errorMessage?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }

                            if (record.status == ConversionStatus.COMPLETED && record.validatedWav) {
                                HorizontalDivider(color = brand.cardBorder)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (isPreviewing) onStopPreview() else onPreviewRecord(record)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("preview_history_${record.id}"),
                                    ) {
                                        Text(if (isPreviewing) "Stop" else "Preview")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            pendingExportRecord = record
                                            createWavLauncher.launch(record.outputFileName)
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("export_history_${record.id}"),
                                    ) {
                                        Text("Export WAV")
                                    }
                                    OutlinedButton(
                                        onClick = { onSendToSunoAudit(record) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("suno_audit_history_${record.id}"),
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Suno Audit")
                                    }
                                    OutlinedButton(
                                        onClick = { onComputeOperatorRoyaltySplit(record) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("royalty_history_${record.id}"),
                                    ) {
                                        Text("Royalty Split")
                                    }
                                    OutlinedButton(
                                        onClick = { onSendWavToVideoMaker(record) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("video_maker_history_${record.id}"),
                                    ) {
                                        Text("Video Maker")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.2f MB", mb)
}

private fun formatDurationMs(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}
