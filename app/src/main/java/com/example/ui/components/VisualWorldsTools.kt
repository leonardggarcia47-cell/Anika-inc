package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.model.AnimatedVisualWorld
import com.example.data.model.FirebaseStorageCdnStatus
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.ui.util.CoilImageLoaderFactory
import kotlin.math.sin

@Composable
fun FirebaseStorageSyncToolCard(
    cdnStatus: FirebaseStorageCdnStatus,
    isSyncing: Boolean,
    syncNotice: String?,
    onSyncCdn: () -> Unit,
    onAddCustomAsset: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var showAddDialog by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("firebase_storage_sync_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brand.emeraldContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = "Firebase Storage CDN Sync",
                        tint = brand.emerald,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FIREBASE STORAGE CDN • COIL ASSET PIPELINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Remote Asset Sync & Health Monitor",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Badge(containerColor = if (cdnStatus.isConnected) brand.emeraldContainer else MaterialTheme.colorScheme.errorContainer) {
                    Text(
                        text = if (cdnStatus.isConnected) "LIVE CDN" else "DISCONNECTED",
                        color = if (cdnStatus.isConnected) brand.emerald else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Text(
                text = "Stream animated GIFs and keyframes via Coil 2.7 with persistent disk caching (100MB) from gs://${cdnStatus.bucketName}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StorageKpiTile(
                    label = "REMOTE ASSETS",
                    value = "${cdnStatus.remoteAssetCount} ITEMS",
                    accent = brand.emerald,
                    modifier = Modifier.weight(1f),
                )
                StorageKpiTile(
                    label = "DISK CACHE",
                    value = "${"%.1f".format(cdnStatus.cachedAssetBytes / 1_048_576.0)} MB",
                    accent = brand.cyan,
                    modifier = Modifier.weight(1f),
                )
                StorageKpiTile(
                    label = "CDN LATENCY",
                    value = "${cdnStatus.averageLatencyMs} ms",
                    accent = brand.violet,
                    modifier = Modifier.weight(1f),
                )
            }

            syncNotice?.let { notice ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.emeraldContainer.copy(alpha = 0.5f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cdn_sync_notice_banner"),
                ) {
                    Text(
                        text = notice,
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onSyncCdn,
                    enabled = !isSyncing,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("sync_firebase_storage_btn"),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Verifying CDN...")
                    } else {
                        Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sync Remote CDN")
                    }
                }

                OutlinedButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("add_custom_storage_uri_btn"),
                ) {
                    Icon(Icons.Filled.Storage, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Media URI")
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustomStorageAssetDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { title, url ->
                onAddCustomAsset(title, url)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun StorageKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = accent,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SolfeggioFrequencyTunerCard(
    tunedFrequency: String?,
    onTuneFrequency: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val frequencies = listOf("432 Hz", "528 Hz", "639 Hz", "741 Hz", "852 Hz", "963 Hz")

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("frequency_tuner_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brand.violetContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Solfeggio Frequency Tuner",
                        tint = brand.violet,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SOLFEGGIO ACOUSTIC TUNER • HARMONIC WAVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.violet,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (tunedFrequency != null) "Tuned to $tunedFrequency Realm" else "All Resonant Frequencies",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (tunedFrequency != null) {
                    OutlinedButton(
                        onClick = { onTuneFrequency(null) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_frequency_tuning_btn"),
                    ) {
                        Text("Reset")
                    }
                }
            }

            Text(
                text = "Filter visual worlds by acoustic solfeggio frequency to align animation pacing with natural 432 Hz / 528 Hz harmonics.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Animated frequency wave canvas
            val infiniteTransition = rememberInfiniteTransition(label = "freqWave")
            val wavePhase by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 6.28318f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "wavePhase",
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .testTag("frequency_wave_canvas"),
            ) {
                val width = size.width
                val height = size.height
                val midY = height / 2f
                val freqMultiplier = when (tunedFrequency) {
                    "432 Hz" -> 3f
                    "528 Hz" -> 4f
                    "639 Hz" -> 5f
                    "741 Hz" -> 6f
                    "852 Hz" -> 7f
                    "963 Hz" -> 8f
                    else -> 3.5f
                }
                val path = Path()
                path.moveTo(0f, midY)
                for (x in 0..width.toInt() step 4) {
                    val angle = (x / width) * 3.14159f * freqMultiplier + wavePhase
                    val y = midY + sin(angle).toFloat() * (height * 0.35f)
                    path.lineTo(x.toFloat(), y)
                }
                drawPath(
                    path = path,
                    color = brand.cyan,
                    style = Stroke(width = 3.dp.toPx()),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                frequencies.forEach { freq ->
                    FilterChip(
                        selected = tunedFrequency == freq,
                        onClick = { onTuneFrequency(if (tunedFrequency == freq) null else freq) },
                        label = { Text(freq) },
                        leadingIcon = if (tunedFrequency == freq) {
                            { Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("frequency_chip_${freq.replace(" ", "_").lowercase()}"),
                    )
                }
            }
        }
    }
}

@Composable
fun VisualWorldPlayerDialog(
    world: AnimatedVisualWorld,
    isPlaying: Boolean,
    playbackSpeed: Float,
    onTogglePlay: () -> Unit,
    onChangeSpeed: (Float) -> Unit,
    onCopyText: (String, String) -> Unit,
    onDismiss: () -> Unit,
    refreshNonce: Int = 0,
) {
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val imageLoader = remember { CoilImageLoaderFactory.getLoader(context) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, brand.cardBorder),
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .testTag("visual_world_player_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = world.arcLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = world.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("close_player_dialog_btn"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Visual World Player")
                    }
                }

                // Media Showcase View via Coil
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(world.aspectRatio.coerceIn(0.75f, 1.77f))
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = world.fallbackGradient.map { Color(it) },
                            ),
                        )
                        .testTag("player_media_container"),
                    contentAlignment = Alignment.Center,
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(world.firebaseStorageUrl)
                            .memoryCacheKey("${world.id}_player_$refreshNonce")
                            .setParameter("refresh", refreshNonce)
                            .crossfade(true)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = world.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .testTag("player_async_image"),
                        loading = {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .background(Color.Black.copy(alpha = 0.35f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(36.dp),
                                        color = brand.emerald,
                                        strokeWidth = 3.dp,
                                    )
                                    Text(
                                        text = "Loading from Firebase Storage...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                        },
                        error = {
                            // Artistic fallback banner with kinetic energy rings
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = brand.cyan,
                                        modifier = Modifier.size(48.dp),
                                    )
                                    Text(
                                        text = world.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                    Text(
                                        text = "${world.harmonicFrequency} • ${world.solfeggioBenefit}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f),
                                    )
                                }
                            }
                        },
                    )

                    // Overlay Badges
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Black.copy(alpha = 0.75f),
                        ) {
                            Text(
                                text = world.mediaType.badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.cyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Black.copy(alpha = 0.75f),
                        ) {
                            Text(
                                text = world.harmonicFrequency,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.emerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Playback Controls
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            IconButton(
                                onClick = onTogglePlay,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(brand.emerald)
                                    .testTag("toggle_play_pause_btn"),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause Loop" else "Play Loop",
                                    tint = Color.Black,
                                )
                            }
                            Column {
                                Text(
                                    text = if (isPlaying) "Looping ${world.durationSec}s" else "Paused",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${world.resolution} • ${world.formattedFileSize}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                            listOf(0.5f, 1.0f, 1.5f, 2.0f).forEach { spd ->
                                FilterChip(
                                    selected = playbackSpeed == spd,
                                    onClick = { onChangeSpeed(spd) },
                                    label = { Text("${spd}x") },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("speed_chip_${spd}"),
                                )
                            }
                        }
                    }
                }

                // Synopsis and Lore
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Worldbuilding & Acoustic Lore",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.violet,
                    )
                    Text(
                        text = world.synopsis,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                // Harmonic & Solfeggio Benefit
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = brand.violetContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = brand.violet)
                        Column {
                            Text(
                                text = "Acoustic Benefit (${world.harmonicFrequency})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.violet,
                            )
                            Text(
                                text = world.solfeggioBenefit,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                HorizontalDivider(color = brand.cardBorder)

                // Actions: Copy Firebase Storage URL & Proof
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onCopyText("Firebase Storage URL", world.firebaseStorageUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("copy_firebase_storage_url_btn"),
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy GS URL")
                    }

                    OutlinedButton(
                        onClick = { onCopyText("Base Vault Proof", world.baseVaultProof) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("copy_base_vault_proof_btn"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Base IP Proof")
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCustomStorageAssetDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("https://firebasestorage.googleapis.com/v0/b/anika-inc-unified.appspot.com/o/visual_worlds%2F") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .testTag("add_custom_storage_asset_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Add Firebase Storage Media Asset",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Input a direct Firebase Storage media URL to add to your animated visual worlds catalog.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("World Title") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_asset_title_input"),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Firebase Storage Download URL") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_asset_url_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutlinedButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onAdd(title, url) },
                        enabled = title.isNotBlank() && url.isNotBlank(),
                        modifier = Modifier.testTag("confirm_add_custom_asset_btn"),
                    ) {
                        Text("Add Asset")
                    }
                }
            }
        }
    }
}
