package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.example.data.model.AnikaSeedData
import com.example.data.model.FrequencyTrack
import com.example.ui.SoundLabState
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.AnikaIntegrationToolkit
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SoundLabScreen(
    soundLab: SoundLabState,
    onSelectFrequency: (Int) -> Unit,
    onTogglePulse: () -> Unit,
    onTogglePlayback: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onCopySnippet: (label: String, content: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "wave_anim")
    val phaseShift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (soundLab.isPlaying) 1400 else 3600,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
                .testTag("sound_lab_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "sound_header") {
                Column {
                    Text(
                        text = "SOUND & FREQUENCY CATALOG",
                        style = MaterialTheme.typography.labelMedium,
                        color = brand.cyan,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "92 BPM House • 432 Hz / 528 Hz",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Harmonic resonance generator, Suno dual feeds, and Spotify singles by Anika Incorporated.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "frequency_synthesizer") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (soundLab.isPlaying) brand.cyan.copy(alpha = 0.65f) else brand.cardBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "${soundLab.selectedHz} Hz Resonance Lab",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (soundLab.selectedHz == 432) {
                                        "Harmonic Earth Tuning • Warm Sub-Bass"
                                    } else {
                                        "Solfeggio 528 Hz • Clarity & Lift"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brand.cyan,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (soundLab.isPlaying) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = if (soundLab.isPlaying) "ACTIVE" else "STANDBY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (soundLab.isPlaying) brand.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val primaryWaveColor = MaterialTheme.colorScheme.primary
                        val secondaryWaveColor = brand.cyan
                        val tertiaryWaveColor = brand.violet

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surfaceContainerLowest,
                                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                                        )
                                    )
                                ),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val midY = size.height / 2f
                                val amplitude = if (soundLab.isPlaying) size.height * 0.34f else size.height * 0.14f
                                val cycles = if (soundLab.selectedHz == 528) 4.4f else 3.2f

                                val path1 = Path()
                                val path2 = Path()
                                val steps = 90
                                for (i in 0..steps) {
                                    val x = (i.toFloat() / steps) * size.width
                                    val norm = (i.toFloat() / steps) * cycles * 2f * PI.toFloat()
                                    val y1 = midY + sin(norm + phaseShift) * amplitude
                                    val y2 = midY + sin(norm * 1.5f - phaseShift * 1.2f) * (amplitude * 0.58f)
                                    if (i == 0) {
                                        path1.moveTo(x, y1)
                                        path2.moveTo(x, y2)
                                    } else {
                                        path1.lineTo(x, y1)
                                        path2.lineTo(x, y2)
                                    }
                                }
                                drawLine(
                                    color = tertiaryWaveColor.copy(alpha = 0.25f),
                                    start = Offset(0f, midY),
                                    end = Offset(size.width, midY),
                                    strokeWidth = 1.5f,
                                )
                                drawPath(
                                    path = path2,
                                    color = primaryWaveColor.copy(alpha = 0.65f),
                                    style = Stroke(width = 4f, cap = StrokeCap.Round),
                                )
                                drawPath(
                                    path = path1,
                                    color = secondaryWaveColor,
                                    style = Stroke(width = 5.5f, cap = StrokeCap.Round),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FilterChip(
                                selected = soundLab.selectedHz == 432,
                                onClick = { onSelectFrequency(432) },
                                label = { Text("432 Hz") },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("freq_432_chip"),
                            )
                            FilterChip(
                                selected = soundLab.selectedHz == 528,
                                onClick = { onSelectFrequency(528) },
                                label = { Text("528 Hz") },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("freq_528_chip"),
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "92 BPM House Groove Pulse",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Modulates amplitude at 92 beats per minute",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = soundLab.pulse92BpmEnabled,
                                onCheckedChange = { onTogglePulse() },
                                modifier = Modifier.testTag("pulse_92bpm_switch"),
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = onTogglePlayback,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (soundLab.isPlaying) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("tone_play_button"),
                        ) {
                            Icon(
                                imageVector = if (soundLab.isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (soundLab.isPlaying) {
                                    "Stop ${soundLab.selectedHz} Hz Tone"
                                } else {
                                    "Play ${soundLab.selectedHz} Hz Resonance"
                                },
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            item(key = "spotify_revolution_feature") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = brand.emeraldContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable { onOpenUrl("https://open.spotify.com/search/Anika%20Inc%20Revolution") }
                        .testTag("spotify_revolution_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(brand.emerald),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayCircle,
                                contentDescription = "Spotify Revolution",
                                tint = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Spotify — \"Revolution\"",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Anika Inc • Streaming & Singles",
                                style = MaterialTheme.typography.bodyMedium,
                                color = brand.emerald,
                            )
                            Text(
                                text = "92 BPM House • 432 Hz Master",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open Spotify",
                            tint = brand.emerald,
                        )
                    }
                }
            }

            item(key = "suno_dual_card") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("suno_dual_card"),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(brand.amberContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bolt,
                                    contentDescription = "Suno Catalog",
                                    tint = brand.amber,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Suno Catalog",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "@anikainc • @anikaai",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = brand.amber,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onOpenUrl("https://suno.com/@anikainc") },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("suno_anikainc_button"),
                            ) {
                                Text("@anikainc")
                            }
                            OutlinedButton(
                                onClick = { onOpenUrl("https://suno.com/@anikaai") },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("suno_anikaai_button"),
                            ) {
                                Text("@anikaai")
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = brand.cardBorder)
                        Spacer(modifier = Modifier.height(12.dp))

                        var showSunoMcpCode by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Terminal,
                                    contentDescription = null,
                                    tint = brand.cyan,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Suno MCP + Gemini Node.js Client",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "https://api.suno.com/mcp • OAuth PKCE + mcpToTool",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.cyan,
                                    )
                                }
                            }
                            TextButton(
                                onClick = { showSunoMcpCode = !showSunoMcpCode },
                                modifier = Modifier.testTag("toggle_suno_mcp_code_btn"),
                            ) {
                                Text(if (showSunoMcpCode) "Hide" else "Setup")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onCopySnippet(
                                        "package.json",
                                        AnikaIntegrationToolkit.sunoMcpPackageJson(),
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_suno_mcp_pkg_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("package.json", maxLines = 1)
                            }
                            Button(
                                onClick = {
                                    onCopySnippet(
                                        "suno-mcp-gemini.mjs",
                                        AnikaIntegrationToolkit.sunoMcpScriptMjs(),
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_suno_mcp_mjs_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("suno-mcp.mjs", maxLines = 1)
                            }
                        }

                        AnimatedVisibility(visible = showSunoMcpCode) {
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, brand.cardBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "Install & Run:\nnpm install\nexport GEMINI_API_KEY=\"your_ai_studio_api_key\"\nnpm start",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = brand.emerald,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = AnikaIntegrationToolkit.sunoMcpScriptMjs().lines().take(24).joinToString("\n"),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "releases_header") {
                Text(
                    text = "Music Releases",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            items(
                items = AnikaSeedData.frequencyTracks,
                key = { it.id },
            ) { track ->
                FrequencyTrackCard(
                    track = track,
                    onClick = { onOpenUrl(track.url) },
                )
            }
        }
    }
}

@Composable
private fun FrequencyTrackCard(
    track: FrequencyTrack,
    onClick: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("track_card_${track.id}"),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brand.cyanContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = track.title,
                    tint = brand.cyan,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = track.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "${track.bpm} BPM",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = brand.cyanContainer,
                    ) {
                        Text(
                            text = "${track.frequencyHz} Hz",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = track.platform,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open ${track.title}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
