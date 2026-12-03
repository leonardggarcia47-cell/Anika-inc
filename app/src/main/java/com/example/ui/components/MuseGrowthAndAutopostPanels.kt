package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bridge.GrowthResearchBlueprint
import com.example.bridge.GrowthResearchUiState
import com.example.bridge.MuseAutoPostCodeGenerator
import com.example.bridge.MuseCodeTarget
import com.example.data.model.FacebookConnectionStatus
import com.example.data.model.FacebookConnectionTarget
import com.example.data.model.SocialFollowerDashboardState
import com.example.ui.theme.LocalAnikaBrandColors
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun GrowthResearch2MSection(
    state: SocialFollowerDashboardState,
    onUpdateObjective: (String) -> Unit,
    onRunResearch: (String) -> Unit,
    onInjectPlanToQueue: (GrowthResearchBlueprint) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val followerProgress = (state.metaCombinedFollowers.toFloat() / 2_000_000f).coerceIn(0f, 1f)
    val viewProgress = (state.metaCombinedViews.toFloat() / 2_000_000f).coerceIn(0f, 1f)
    val isStreaming = state.growthResearchState is GrowthResearchUiState.Streaming

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 2M Meta + Messenger Progress Card
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("growth_2m_progress_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "ANIKA INC • 2M FOLLOWERS & 2M VIEWS (FB + IG + MESSENGER)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = brand.cyan,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${formatSocialNum(state.metaCombinedFollowers)} / 2,000,000",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.emerald,
                        )
                        Text(
                            text = "Followers + Messenger VIP (${formatSocialNum(state.messengerSubscribers)} subs)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LinearProgressIndicator(
                            progress = { followerProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = brand.emerald,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${formatSocialNum(state.metaCombinedViews)} / 2,000,000",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = brand.cyan,
                        )
                        Text(
                            text = "FB + IG + Messenger Views",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LinearProgressIndicator(
                            progress = { viewProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = brand.cyan,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                    }
                }
            }
        }

        // Gemini Growth Research Card
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("growth_research_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = brand.violet,
                    )
                    Text(
                        text = "Gemini 2M Audience & Messenger Research",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "Uses Firebase AI Logic to generate a structured growth playbook across Facebook Page, Instagram @anika_inc_, Messenger keyword 'ANIKA' loops, and new Facebook connections.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "2M Reels + Messenger Loop" to "Hit 2M followers and 2M views across Facebook, Instagram @anika_inc_, and Messenger keyword ANIKA stem drops.",
                        "FB Collaborator Network" to "Create 25 high-reach Facebook Page & Group connections for crossposted 432 Hz music Reels.",
                        "Music Release Launch" to "Convert 2M short-form views into Spotify, Suno @anikainc, and Messenger VIP subscribers.",
                    ).forEach { (chipLabel, promptText) ->
                        FilterChip(
                            selected = state.growthObjectiveInput == promptText,
                            onClick = { onUpdateObjective(promptText) },
                            label = { Text(chipLabel) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }

                OutlinedTextField(
                    value = state.growthObjectiveInput,
                    onValueChange = onUpdateObjective,
                    label = { Text("2M Growth Research Objective") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("growth_objective_input"),
                )

                Button(
                    onClick = { onRunResearch(state.growthObjectiveInput) },
                    enabled = !isStreaming,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("run_2m_growth_research_btn"),
                ) {
                    if (isStreaming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Researching 2M Growth Plan…")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Research 2M Plan (Gemini)")
                    }
                }

                when (val ui = state.growthResearchState) {
                    GrowthResearchUiState.Idle -> {
                        Text(
                            text = "Tap 'Research 2M Plan (Gemini)' to stream a custom Facebook + Instagram + Messenger roadmap grounded in your current follower & queue metrics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is GrowthResearchUiState.Streaming -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("growth_research_streaming_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Streaming live blueprint…",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.cyan,
                                )
                                Text(
                                    text = ui.partialJson.ifBlank { "Connecting to Firebase AI Logic…" },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 8,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    is GrowthResearchUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("growth_research_error_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "2M Growth Research Error",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    text = ui.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }

                    is GrowthResearchUiState.Success -> {
                        val bp = ui.blueprint
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("growth_research_result_card"),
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
                                        text = bp.headline,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = brand.emerald,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Badge(containerColor = brand.violetContainer) {
                                        Text(
                                            text = bp.modelUsed,
                                            color = brand.violet,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(text = bp.executiveThesis, style = MaterialTheme.typography.bodySmall)

                                BlueprintBulletBlock("Facebook Growth Playbook", bp.facebookPlaybook, brand.cyan)
                                BlueprintBulletBlock("Instagram @anika_inc_ Reels", bp.instagramReelsPlaybook, brand.violet)
                                BlueprintBulletBlock("Messenger VIP Funnel", bp.messengerFunnelPlaybook, brand.emerald)
                                BlueprintBulletBlock("New Facebook Connections", bp.newFacebookConnectionTactics, brand.cyan)
                                BlueprintBulletBlock("Daily Cadence Targets", bp.dailyCadenceTargets, brand.emerald)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = { onInjectPlanToQueue(bp) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("inject_2m_plan_btn"),
                                    ) {
                                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Inject Plan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val text = buildString {
                                                appendLine(bp.headline)
                                                appendLine(bp.executiveThesis)
                                                appendLine("\nFacebook:\n" + bp.facebookPlaybook.joinToString("\n• ", "• "))
                                                appendLine("\nInstagram:\n" + bp.instagramReelsPlaybook.joinToString("\n• ", "• "))
                                                appendLine("\nMessenger:\n" + bp.messengerFunnelPlaybook.joinToString("\n• ", "• "))
                                                appendLine("\nNew FB Connections:\n" + bp.newFacebookConnectionTactics.joinToString("\n• ", "• "))
                                            }
                                            onCopyText("2M Growth Blueprint", text)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy Plan", maxLines = 1, overflow = TextOverflow.Ellipsis)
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

@Composable
private fun BlueprintBulletBlock(
    title: String,
    bullets: List<String>,
    accent: androidx.compose.ui.graphics.Color,
) {
    if (bullets.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
        bullets.forEach { item ->
            Text(
                text = "• $item",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun FacebookConnectionsSection(
    connections: List<FacebookConnectionTarget>,
    onAddConnection: (String, String, String, String, String) -> Unit,
    onAdvanceConnectionStatus: (String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var nameInput by remember { mutableStateOf("") }
    var typeInput by remember { mutableStateOf("Creator Collab") }
    var urlInput by remember { mutableStateOf("") }
    var reachInput by remember { mutableStateOf("") }
    var introInput by remember { mutableStateOf("") }

    val connectedCount = connections.count { it.status == FacebookConnectionStatus.CONNECTED }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Add New Facebook Connection Form
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fb_connections_section"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.People, contentDescription = null, tint = brand.cyan)
                        Text(
                            text = "Create New Connections on Facebook",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Badge(containerColor = brand.emeraldContainer) {
                        Text(
                            text = "$connectedCount/${connections.size} Connected",
                            color = brand.emerald,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                Text(
                    text = "Build collaborator Pages, Facebook Music Groups, and Messenger VIP connections. Advancing a target to Connected automatically saves it to Anika Hub.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("Creator Collab", "Facebook Group", "Messenger VIP", "Music Curator", "Brand Partner").forEach { kind ->
                        FilterChip(
                            selected = typeInput == kind,
                            onClick = { typeInput = kind },
                            label = { Text(kind) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }

                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Creator, Page, or Group Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fb_conn_name_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Facebook / m.me URL") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fb_conn_url_input"),
                    )
                    OutlinedTextField(
                        value = reachInput,
                        onValueChange = { reachInput = it },
                        label = { Text("Audience Reach") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fb_conn_reach_input"),
                    )
                }

                OutlinedTextField(
                    value = introInput,
                    onValueChange = { introInput = it },
                    label = { Text("Intro DM / Collab Pitch") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fb_conn_intro_input"),
                )

                Button(
                    onClick = {
                        onAddConnection(nameInput, typeInput, urlInput, reachInput, introInput)
                        nameInput = ""
                        urlInput = ""
                        reachInput = ""
                        introInput = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("add_fb_connection_btn"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create Facebook Connection")
                }
            }
        }

        // Existing Facebook Connections List
        connections.forEach { conn ->
            val isConnected = conn.status == FacebookConnectionStatus.CONNECTED
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (isConnected) brand.emerald else brand.cardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fb_conn_card_${conn.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = conn.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = "${conn.connectionType} • ${conn.audienceReachEstimate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                            )
                        }
                        Badge(
                            containerColor = if (isConnected) brand.emeraldContainer else brand.violetContainer,
                        ) {
                            Text(
                                text = conn.status.label,
                                color = if (isConnected) brand.emerald else brand.violet,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Text(
                        text = conn.introMessageDraft,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = conn.facebookUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.emerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val nextLabel = when (conn.status) {
                            FacebookConnectionStatus.DISCOVERED -> "Stage DM"
                            FacebookConnectionStatus.DM_STAGED -> "Mark Invited"
                            FacebookConnectionStatus.REQUEST_SENT -> "Connect & Save"
                            FacebookConnectionStatus.CONNECTED -> "Connected"
                        }
                        Button(
                            onClick = { onAdvanceConnectionStatus(conn.id) },
                            enabled = !isConnected,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("advance_fb_conn_${conn.id}"),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(nextLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = { onCopyText("Facebook Intro DM", conn.introMessageDraft) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("copy_fb_dm_${conn.id}"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy DM", modifier = Modifier.size(16.dp))
                        }

                        OutlinedButton(
                            onClick = { onOpenExternalUrl(conn.facebookUrl) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("open_fb_conn_${conn.id}"),
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = "Open Facebook", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MuseAutoPosterSection(
    state: SocialFollowerDashboardState,
    onUpdatePageIdInput: (String) -> Unit,
    onSelectMuseCodeTarget: (MuseCodeTarget) -> Unit,
    onApproveAllReadyPosts: () -> Unit,
    onRunMuseBatchPublish: (String, String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var runtimePageToken by remember { mutableStateOf("") }
    val approvedCount = state.queueItems.count { it.status.equals("Approved", ignoreCase = true) }
    val readyCount = state.queueItems.count { it.status.equals("Ready", ignoreCase = true) }
    val postedCount = state.queueItems.count { it.status.equals("Posted", ignoreCase = true) }

    val generatedCode = remember(
        state.selectedMuseCodeTarget,
        state.facebookPagePackage,
        state.queueItems,
        state.museTargetPageIdInput,
    ) {
        MuseAutoPostCodeGenerator.generateMuseCode(
            target = state.selectedMuseCodeTarget,
            pkg = state.facebookPagePackage,
            queue = state.queueItems,
            pageIdHint = state.museTargetPageIdInput,
        )
    }

    val liveManifestJson = remember(state.facebookPagePackage, state.queueItems) {
        MuseAutoPostCodeGenerator.buildLiveQueueManifestJson(
            pkg = state.facebookPagePackage,
            queue = state.queueItems,
            onlyApproved = false,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Muse Batch Auto-Poster Runner
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("muse_autoposter_section"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "MUSE AUTO-POSTER • BATCH QUEUE PUBLISHER",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = brand.emerald,
                )
                Text(
                    text = "Sign off your Ready posts to Approved, then let Muse publish all Approved posts across Facebook, Instagram, and Messenger using your runtime Meta Page token or generated Muse scripts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MuseQueueStatPill("APPROVED", approvedCount, brand.emerald, Modifier.weight(1f))
                    MuseQueueStatPill("READY", readyCount, brand.cyan, Modifier.weight(1f))
                    MuseQueueStatPill("POSTED", postedCount, brand.violet, Modifier.weight(1f))
                }

                OutlinedButton(
                    onClick = onApproveAllReadyPosts,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("approve_all_muse_btn"),
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Approve All Ready ($readyCount) for Muse")
                }

                HorizontalDivider(color = brand.cardBorder)

                OutlinedTextField(
                    value = state.museTargetPageIdInput,
                    onValueChange = onUpdatePageIdInput,
                    label = { Text("Facebook Page ID (optional for safe staging)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("muse_page_id_input"),
                )

                OutlinedTextField(
                    value = runtimePageToken,
                    onValueChange = { runtimePageToken = it },
                    label = { Text("Runtime Meta Page Access Token (never stored)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("muse_page_token_input"),
                )

                Button(
                    onClick = { onRunMuseBatchPublish(state.museTargetPageIdInput, runtimePageToken) },
                    enabled = !state.isRunningMuseBatch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("run_muse_autopost_btn"),
                ) {
                    if (state.isRunningMuseBatch) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Muse Publishing Approved Queue…")
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Let Muse Post All Approved ($approvedCount)")
                    }
                }

                state.lastMuseBatchReport?.let { report ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (report.publishedCount > 0) brand.emerald else brand.cyan,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("muse_batch_report_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "${report.modeLabel} • ${report.executedAtUtc}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (report.publishedCount > 0) brand.emerald else brand.cyan,
                            )
                            Text(
                                text = report.summary,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Attempted: ${report.attemptedCount} • Published: ${report.publishedCount} • Staged/Blocked: ${report.blockedOrFailedCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            report.perPostLogs.forEach { logLine ->
                                Text(
                                    text = "• $logLine",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }
            }
        }

        // New Muse Code Generator Card
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("muse_code_generator_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Code, contentDescription = null, tint = brand.cyan)
                    Text(
                        text = "New Muse Auto-Post Code (${state.selectedMuseCodeTarget.fileName})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("muse_code_header_title"),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MuseCodeTarget.entries.forEach { target ->
                        FilterChip(
                            selected = state.selectedMuseCodeTarget == target,
                            onClick = { onSelectMuseCodeTarget(target) },
                            label = { Text(target.label) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("muse_code_target_${target.name}"),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("muse_generated_code_card"),
                ) {
                    Text(
                        text = generatedCode,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onCopyText(state.selectedMuseCodeTarget.fileName, generatedCode) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("copy_muse_code_btn"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Code", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onCopyText("anika-muse-queue.json", liveManifestJson) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("copy_muse_manifest_btn"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy Queue JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun MuseQueueStatPill(
    label: String,
    count: Int,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
    }
}

private fun formatSocialNum(n: Long): String {
    return NumberFormat.getNumberInstance(Locale.US).format(n)
}
