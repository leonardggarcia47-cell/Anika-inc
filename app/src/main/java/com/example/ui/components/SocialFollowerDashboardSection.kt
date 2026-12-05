package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bridge.AdCampaignBlueprint
import com.example.bridge.AdCodeTarget
import com.example.bridge.GrowthResearchBlueprint
import com.example.bridge.MuseCodeTarget
import com.example.data.model.ExternalConnectionLane
import com.example.data.model.FacebookPageBuildPackage
import com.example.data.model.SocialFollowerDashboardState
import com.example.data.model.SocialPlatformMetrics
import com.example.data.model.SocialPostingQueueItem
import com.example.ui.theme.LocalAnikaBrandColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun SocialFollowerDashboardSection(
    state: SocialFollowerDashboardState,
    onSaveFacebookInstagramTotals: (Long, Long) -> Unit,
    onUpdateQueueItemStatus: (String, String) -> Unit,
    onAddQueueItem: (String, String) -> Unit,
    onCopyText: (String, String) -> Unit,
    onToggleFacebookChecklistStep: (String) -> Unit = {},
    onSaveFacebookPagePackage: (String, String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onInjectFacebookPackageToHub: () -> Unit = {},
    onCheckFacebookPageAccess: () -> Unit = {},
    onOpenExternalUrl: (String) -> Unit = {},
    onRunHubBuildTool: (String) -> Unit = {},
    onSaveMetaChannelTotals: ((Long, Long, Long) -> Unit)? = null,
    onUpdateGrowthObjective: (String) -> Unit = {},
    onRun2MGrowthResearch: (String) -> Unit = {},
    onInject2MGrowthPlanToQueue: (GrowthResearchBlueprint) -> Unit = {},
    onAddFacebookConnectionTarget: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onAdvanceFacebookConnectionStatus: (String) -> Unit = {},
    onSelectMuseCodeTarget: (MuseCodeTarget) -> Unit = {},
    onUpdateMusePageIdInput: (String) -> Unit = {},
    onApproveAllReadyPostsForMuse: () -> Unit = {},
    onRunMuseBatchPublish: (String, String) -> Unit = { _, _ -> },
    onUpdateAdTopic: (String) -> Unit = {},
    onUpdateAdBudget: (Double) -> Unit = {},
    onUpdateAdAccountId: (String) -> Unit = {},
    onRunAdCampaign: (String, Double) -> Unit = { _, _ -> },
    onApproveAdCampaign: () -> Unit = {},
    onExecuteAdCampaign: (String, String) -> Unit = { _, _ -> },
    onRecordAdAttribution: (Double, Long, Long, Long, Double) -> Unit = { _, _, _, _, _ -> },
    onSelectAdCodeTarget: (AdCodeTarget) -> Unit = {},
    onInjectAdToQueue: (AdCampaignBlueprint) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    var activeSubTab by remember { mutableStateOf("OVERVIEW") }
    var fbInput by remember(state.facebookViews) { mutableStateOf(state.facebookViews.toString()) }
    var igInput by remember(state.instagramViews) { mutableStateOf(state.instagramViews.toString()) }
    var msgInput by remember(state.messengerViews) { mutableStateOf(state.messengerViews.toString()) }
    var newReelTitle by remember { mutableStateOf("") }
    var newReelKind by remember { mutableStateOf("Reel") }
    var activeToolResult by remember(state.lastInjectedHubToolOutput) { mutableStateOf(state.lastInjectedHubToolOutput) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("social_follower_dashboard_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top Header: Facebook + Instagram 10M Views Reached
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ANIKA INC • FACEBOOK + INSTAGRAM + MESSENGER",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${formatNum(state.metaCombinedViews)} Views",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${formatNum(state.metaCombinedFollowers)} / 2,000,000 Meta+Messenger followers · 2M views target",
                            style = MaterialTheme.typography.bodySmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Badge(containerColor = brand.emeraldContainer) {
                        Text(
                            text = "2M META GOAL",
                            color = brand.emerald,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                // Progress Bar toward 2M Meta+Messenger Followers
                LinearProgressIndicator(
                    progress = { (state.metaCombinedFollowers.toFloat() / 2_000_000f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = brand.emerald,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )

                // Editable Totals Rows (Facebook, Instagram, Messenger)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = fbInput,
                        onValueChange = { fbInput = it },
                        label = { Text("Facebook views") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fb_views_input"),
                    )
                    OutlinedTextField(
                        value = igInput,
                        onValueChange = { igInput = it },
                        label = { Text("Instagram views") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ig_views_input"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = msgInput,
                        onValueChange = { msgInput = it },
                        label = { Text("Messenger views (${formatNum(state.messengerSubscribers)} VIP)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("messenger_views_input"),
                    )
                    Button(
                        onClick = {
                            val fb = fbInput.toLongOrNull() ?: state.facebookViews
                            val ig = igInput.toLongOrNull() ?: state.instagramViews
                            val msg = msgInput.toLongOrNull() ?: state.messengerViews
                            if (onSaveMetaChannelTotals != null) {
                                onSaveMetaChannelTotals.invoke(fb, ig, msg)
                            } else {
                                onSaveFacebookInstagramTotals(fb, ig)
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .minimumInteractiveComponentSize()
                            .testTag("save_social_totals_btn"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save")
                    }
                }
            }
        }

        // Combined Target & KPI Board
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "ALL SOCIAL • COMBINED TARGET",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${formatNum(state.combinedReached)} People Reached",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "across every app toward ${formatNum(state.combinedTarget)} · ${formatNum(state.combinedTarget - state.combinedReached)} to go",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Milestones Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("10K ✓", "50K ✓", "100K ✓", "250K ✓", "500K ✓", "1M ✓", "2M").forEach { milestone ->
                        val isHit = milestone.contains("✓")
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isHit) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (isHit) brand.emerald else brand.cardBorder),
                        ) {
                            Text(
                                text = milestone,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isHit) brand.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                // Aggregated KPIs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SocialKpiTile(label = "FOLLOWERS", value = formatNum(state.totalFollowers), accent = brand.emerald, modifier = Modifier.weight(1f))
                    SocialKpiTile(label = "TOTAL VIEWS", value = formatNum(state.totalViews), accent = brand.cyan, modifier = Modifier.weight(1f))
                    SocialKpiTile(label = "SHARES", value = formatNum(state.totalShares), accent = brand.violet, modifier = Modifier.weight(1f))
                    SocialKpiTile(label = "COMMENTS", value = formatNum(state.totalComments), accent = brand.emerald, modifier = Modifier.weight(1f))
                    SocialKpiTile(label = "SAVES", value = formatNum(state.totalSaves), accent = brand.cyan, modifier = Modifier.weight(1f))
                }
            }
        }

        // Subtabs Navigation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "OVERVIEW" to "Follower Funnel",
                "GROWTH_2M" to "2M AI Growth",
                "CONNECTIONS" to "FB Connections",
                "MUSE_CODE" to "Muse Auto-Post",
                "FACEBOOK" to "FB Page Build",
                "APPS" to "By App Breakdown",
                "QUEUE" to "Daily Posting Queue",
                "TOOLBOX" to "6 Hub Build Tools",
                "LANES" to "11 Connection Lanes",
                "ADS" to "Gemini Ads",
            ).forEach { (key, label) ->
                FilterChip(
                    selected = activeSubTab == key,
                    onClick = { activeSubTab = key },
                    label = { Text(label) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("subtab_$key"),
                )
            }
        }

        // Content by SubTab
        when (activeSubTab) {
            "OVERVIEW" -> {
                FollowerFunnelAndDailyPlayCard()
            }
            "GROWTH_2M" -> {
                GrowthResearch2MSection(
                    state = state,
                    onUpdateObjective = onUpdateGrowthObjective,
                    onRunResearch = onRun2MGrowthResearch,
                    onInjectPlanToQueue = onInject2MGrowthPlanToQueue,
                    onCopyText = onCopyText,
                )
            }
            "ADS" -> {
                MuseGeminiAdCampaignSection(
                    state = state,
                    onUpdateAdTopic = onUpdateAdTopic,
                    onUpdateAdBudget = onUpdateAdBudget,
                    onUpdateAdAccountId = onUpdateAdAccountId,
                    onRunAdCampaign = onRunAdCampaign,
                    onApproveAdCampaign = onApproveAdCampaign,
                    onExecuteAdCampaign = onExecuteAdCampaign,
                    onRecordAdAttribution = onRecordAdAttribution,
                    onSelectAdCodeTarget = onSelectAdCodeTarget,
                    onInjectAdToQueue = onInjectAdToQueue,
                    onCopyText = onCopyText,
                )
            }
            "CONNECTIONS" -> {
                FacebookConnectionsSection(
                    connections = state.facebookConnections,
                    onAddConnection = onAddFacebookConnectionTarget,
                    onAdvanceConnectionStatus = onAdvanceFacebookConnectionStatus,
                    onOpenExternalUrl = onOpenExternalUrl,
                    onCopyText = onCopyText,
                )
            }
            "MUSE_CODE" -> {
                MuseAutoPosterSection(
                    state = state,
                    onUpdatePageIdInput = onUpdateMusePageIdInput,
                    onSelectMuseCodeTarget = onSelectMuseCodeTarget,
                    onApproveAllReadyPosts = onApproveAllReadyPostsForMuse,
                    onRunMuseBatchPublish = onRunMuseBatchPublish,
                    onCopyText = onCopyText,
                )
            }
            "FACEBOOK" -> {
                FacebookPageBuildSection(
                    pkg = state.facebookPagePackage,
                    onToggleChecklistStep = onToggleFacebookChecklistStep,
                    onSavePackage = onSaveFacebookPagePackage,
                    onInjectToHubAndQueue = onInjectFacebookPackageToHub,
                    onCheckAccess = onCheckFacebookPageAccess,
                    onOpenExternalUrl = onOpenExternalUrl,
                    onCopyText = onCopyText,
                )
            }
            "APPS" -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.platforms.forEach { platform ->
                        PlatformLaneCard(platform = platform, onCopyText = onCopyText)
                    }
                }
            }
            "QUEUE" -> {
                PostingQueueView(
                    queueItems = state.queueItems,
                    rejectedItems = state.rejectedItems,
                    newReelTitle = newReelTitle,
                    onNewReelTitleChange = { newReelTitle = it },
                    newReelKind = newReelKind,
                    onNewReelKindChange = { newReelKind = it },
                    onAddQueueItem = {
                        if (newReelTitle.isNotBlank()) {
                            onAddQueueItem(newReelTitle, newReelKind)
                            newReelTitle = ""
                        }
                    },
                    onUpdateQueueItemStatus = onUpdateQueueItemStatus,
                    onCopyText = onCopyText,
                )
            }
            "TOOLBOX" -> {
                SocialToolboxSection(
                    queue = state.queueItems,
                    facebookPagePackage = state.facebookPagePackage,
                    activeResult = activeToolResult,
                    onSetActiveResult = { activeToolResult = it },
                    onRunHubBuildTool = onRunHubBuildTool,
                    onCopyText = onCopyText,
                )
            }
            "LANES" -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.externalLanes.forEach { lane ->
                        ExternalLaneCard(lane = lane, onCopyText = onCopyText)
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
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
private fun PlatformLaneCard(
    platform: SocialPlatformMetrics,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("platform_card_${platform.id}"),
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
                Column {
                    Text(text = platform.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(text = platform.handle, style = MaterialTheme.typography.bodySmall, color = brand.cyan)
                }
                Badge(containerColor = if (platform.connectionStatus.contains("Connected")) brand.emeraldContainer else brand.violetContainer) {
                    Text(
                        text = platform.connectionStatus,
                        color = if (platform.connectionStatus.contains("Connected")) brand.emerald else brand.violet,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            // Stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SocialKpiTile(label = "REACH", value = formatNum(platform.reached), accent = brand.cyan, modifier = Modifier.weight(1f))
                SocialKpiTile(label = "FOLLOWERS", value = formatNum(platform.followers), accent = brand.emerald, modifier = Modifier.weight(1f))
                SocialKpiTile(label = "VIEWS", value = formatNum(platform.views), accent = brand.violet, modifier = Modifier.weight(1f))
                SocialKpiTile(label = "SHARES", value = formatNum(platform.shares), accent = brand.emerald, modifier = Modifier.weight(1f))
                SocialKpiTile(label = "COMMENTS", value = formatNum(platform.comments), accent = brand.cyan, modifier = Modifier.weight(1f))
            }

            Text(text = "Best content: ${platform.bestContent}", style = MaterialTheme.typography.bodySmall)
            Text(text = "Next action: ${platform.nextAction}", style = MaterialTheme.typography.bodySmall, color = brand.emerald)
            if (platform.blocker.isNotBlank()) {
                Text(text = "Note: ${platform.blocker}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PostingQueueView(
    queueItems: List<SocialPostingQueueItem>,
    rejectedItems: List<String>,
    newReelTitle: String,
    onNewReelTitleChange: (String) -> Unit,
    newReelKind: String,
    onNewReelKindChange: (String) -> Unit,
    onAddQueueItem: () -> Unit,
    onUpdateQueueItemStatus: (String, String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var showRejected by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Winner Banner if bl w job
        val winner = queueItems.firstOrNull { it.isWinner }
        winner?.let {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = brand.emeraldContainer.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, brand.emerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("winner_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "WINNER TO REPOST • ${it.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = brand.emerald)
                        Text(text = "${it.views?.let { v -> formatNum(v) }} views logged, the top performer so far. Repost with a fresh hook line once approved.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Add to Queue Card
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(text = "Add to the Queue", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newReelTitle,
                        onValueChange = onNewReelTitleChange,
                        label = { Text("e.g. trap house — new reel cut") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_reel_title_input"),
                    )
                    Button(
                        onClick = onAddQueueItem,
                        modifier = Modifier
                            .align(Alignment.CenterVertically)
                            .minimumInteractiveComponentSize()
                            .testTag("add_reel_btn"),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }
        }

        // Queue Items List
        queueItems.forEach { item ->
            QueueItemCard(
                item = item,
                onUpdateStatus = { status -> onUpdateQueueItemStatus(item.id, status) },
                onCopyText = onCopyText,
            )
        }

        // Rejected Items Drawer
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRejected = !showRejected },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Not post-ready — kept out of the queue (${rejectedItems.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Icon(
                        imageVector = if (showRejected) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                    )
                }

                AnimatedVisibility(visible = showRejected) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rejectedItems.forEach { rej ->
                            Text(text = "• $rej", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueItemCard(
    item: SocialPostingQueueItem,
    onUpdateStatus: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (item.status == "Approved") brand.emerald else brand.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("queue_item_${item.id}"),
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
                    Text(text = item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(text = "${item.kind} · Post to: ${item.postTo}", style = MaterialTheme.typography.labelSmall, color = brand.violet)
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (item.status == "Approved") brand.emeraldContainer else brand.cyanContainer,
                ) {
                    Text(
                        text = item.status,
                        color = if (item.status == "Approved") brand.emerald else brand.cyan,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(text = "Hook line (first 3s): ${item.hookLine}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = brand.emerald)
            Text(text = item.captionDraft, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            if (item.views != null || item.replies != null || item.shares != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item.views?.let { Text(text = "${formatNum(it)} views", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
                    item.replies?.let { Text(text = "${formatNum(it)} replies", style = MaterialTheme.typography.labelSmall, color = brand.cyan) }
                    item.shares?.let { Text(text = "${formatNum(it)} shares", style = MaterialTheme.typography.labelSmall, color = brand.emerald) }
                }
            }

            Text(text = "Next action: ${item.nextAction}", style = MaterialTheme.typography.bodySmall, color = brand.cyan)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        val newStatus = if (item.status == "Approved") "Ready" else "Approved"
                        onUpdateStatus(newStatus)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (item.status == "Approved") "Mark Ready" else "Approve Package")
                }
                Button(
                    onClick = {
                        val pack = buildString {
                            appendLine("${item.title} — ${item.kind}")
                            appendLine("Hook: ${item.hookLine}\n")
                            appendLine("Caption Draft:\n${item.captionDraft}")
                        }
                        onCopyText(item.title, pack)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy Package")
                }
            }
        }
    }
}

@Composable
private fun FollowerFunnelAndDailyPlayCard() {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = "The Follower Funnel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            listOf(
                "1. Hook reel" to "The first three seconds stop the scroll — one approved reel, one clear hook line, posted publicly so non-followers can find it.",
                "2. Profile visit" to "The reel sends curious viewers to the profile. The strongest performer stays pinned on top, so the first thing they meet is the best Anika Inc has.",
                "3. Follow" to "The bio says plainly what Anika Inc posts and links to where the music lives — Suno @anikainc and Spotify — so a visit can become a follow in one tap.",
                "4. Comment / share" to "Every caption asks one honest question. Leonard replies to every comment the same day, and shares carry the reel to people no algorithm would have shown it to.",
                "5. Next reel" to "Tomorrow's approved reel gives new followers a reason to stay. Winners come back with a fresh hook — the funnel feeds itself, one real post at a time.",
            ).forEach { (step, desc) ->
                Column {
                    Text(text = step, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = brand.cyan)
                    Text(text = desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            HorizontalDivider(color = brand.cardBorder)

            Text(text = "The Daily Play", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            listOf(
                "1. Post one approved reel publicly" to "One reel a day, public, on Instagram & Facebook — only a reel marked Approved with the exact video signed off.",
                "2. Pin the best performer" to "Whichever posted reel has the most views so far gets pinned to the top of the profile.",
                "3. Reply to every comment" to "Answer every comment on the day's reel the same day. Real replies, in your own voice.",
                "4. Ask one share question" to "Close the caption with one question worth sharing: who needs to hear this one?",
                "5. Log the 24-hour numbers" to "A day after posting, write views, replies, and shares into that reel's card.",
                "6. Repost winners with a new hook" to "A reel that outperforms goes back out with a fresh hook line — same video, new first three seconds.",
            ).forEach { (step, desc) ->
                Column {
                    Text(text = step, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = brand.emerald)
                    Text(text = desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun FacebookPageBuildSection(
    pkg: FacebookPageBuildPackage,
    onToggleChecklistStep: (String) -> Unit,
    onSavePackage: (String, String, String, String, String, String, String) -> Unit,
    onInjectToHubAndQueue: () -> Unit,
    onCheckAccess: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var pageName by remember(pkg.pageName) { mutableStateOf(pkg.pageName) }
    var category by remember(pkg.category) { mutableStateOf(pkg.category) }
    var shortBio by remember(pkg.shortBio) { mutableStateOf(pkg.shortBio) }
    var aboutText by remember(pkg.aboutText) { mutableStateOf(pkg.aboutText) }
    var pinnedPostDraft by remember(pkg.pinnedPostDraft) { mutableStateOf(pkg.pinnedPostDraft) }
    var firstReelCaption by remember(pkg.firstReelCaption) { mutableStateOf(pkg.firstReelCaption) }
    var firstReelHashtags by remember(pkg.firstReelHashtags) { mutableStateOf(pkg.firstReelHashtags) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Honest Access Status Banner
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (pkg.hasManageablePageAccess) brand.emeraldContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(
                1.dp,
                if (pkg.hasManageablePageAccess) brand.emerald else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fb_access_status_card"),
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
                    Text(
                        text = "ANIKA INCORPORATED — FACEBOOK PAGE BUILD",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = brand.cyan,
                    )
                    Badge(
                        containerColor = if (pkg.hasManageablePageAccess) brand.emeraldContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = if (pkg.hasManageablePageAccess) "PAGE LINKED" else "READY TO APPLY",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (pkg.hasManageablePageAccess) brand.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = pkg.accessStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Last checked: ${pkg.lastCheckedUtc} • Profile target: ${pkg.pageUrl}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onCheckAccess,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("fb_check_access_btn"),
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Re-check Page Access", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onOpenExternalUrl(pkg.pageUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("fb_open_profile_btn"),
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Open Facebook", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Page Identity, Bio, Pinned Post & First Reel Fields
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Page Identity, Pinned Post & First Reel (${pkg.firstReelTitle})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = pageName,
                        onValueChange = { pageName = it },
                        label = { Text("Page Name") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fb_page_name_input"),
                    )
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("fb_category_input"),
                    )
                }

                OutlinedTextField(
                    value = shortBio,
                    onValueChange = { shortBio = it },
                    label = { Text("Short Bio") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fb_short_bio_input"),
                )

                OutlinedTextField(
                    value = aboutText,
                    onValueChange = { aboutText = it },
                    label = { Text("About Text") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fb_about_text_input"),
                )

                OutlinedTextField(
                    value = pinnedPostDraft,
                    onValueChange = { pinnedPostDraft = it },
                    label = { Text("Pinned Post Draft") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fb_pinned_post_input"),
                )

                OutlinedTextField(
                    value = firstReelCaption,
                    onValueChange = { firstReelCaption = it },
                    label = { Text("First Reel Package (${pkg.firstReelTitle}) Caption") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fb_reel_caption_input"),
                )

                OutlinedTextField(
                    value = firstReelHashtags,
                    onValueChange = { firstReelHashtags = it },
                    label = { Text("First Reel Hashtags") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fb_reel_hashtags_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onSavePackage(
                                pageName,
                                category,
                                shortBio,
                                aboutText,
                                pinnedPostDraft,
                                firstReelCaption,
                                firstReelHashtags,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("fb_save_package_btn"),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save Package", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = {
                            onCopyText("Facebook Page Build Package", pkg.toShareableSummary())
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("fb_copy_package_btn"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Copy Package", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Button(
                    onClick = onInjectToHubAndQueue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("fb_inject_hub_btn"),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Inject to Anika Hub & Posting Queue")
                }
            }
        }

        // Interactive 6-Item Page Build Checklist
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fb_checklist_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Page Build Checklist",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${pkg.completedChecklistCount}/${pkg.checklist.size} complete",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = brand.emerald,
                        modifier = Modifier.testTag("fb_checklist_progress"),
                    )
                }

                pkg.checklist.forEach { step ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleChecklistStep(step.id) }
                            .minimumInteractiveComponentSize()
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("fb_checklist_step_${step.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = step.isCompleted,
                            onCheckedChange = { onToggleChecklistStep(step.id) },
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = step.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (step.isCompleted) brand.emerald else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (step.isCompleted) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SocialToolboxSection(
    queue: List<SocialPostingQueueItem>,
    facebookPagePackage: FacebookPageBuildPackage,
    activeResult: String?,
    onSetActiveResult: (String?) -> Unit,
    onRunHubBuildTool: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val leadReel = queue.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hub_build_tools_section"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(text = "Hub Build Tools · 6 Tools", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = "All 6 Hub Build Tools operate directly on your saved Anika Hub links, Marketplace products, Facebook Page package (${facebookPagePackage.pageName}), and Google Technology Gateway gates without external auto-posting.", style = MaterialTheme.typography.bodySmall)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onRunHubBuildTool("hook_builder")
                            val hooks = buildString {
                                appendLine("5 First-Line Hooks for '${leadReel?.title ?: facebookPagePackage.firstReelTitle}':")
                                appendLine("1. The one Leonard already called good — lead with it.")
                                appendLine("2. 432 Hz frequency hits different when you wear headphones.")
                                appendLine("3. Stop scrolling if your ears need real music today.")
                                appendLine("4. Most people miss what happens in the first three seconds.")
                                appendLine("5. ${facebookPagePackage.shortBio}")
                            }
                            onSetActiveResult(hooks)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tool_hook_builder_btn"),
                    ) {
                        Text("Hook Builder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            onRunHubBuildTool("caption_builder")
                            val captions = buildString {
                                appendLine("Captions for '${leadReel?.title ?: facebookPagePackage.firstReelTitle}':")
                                appendLine("\n[Facebook Page (${facebookPagePackage.pageName})]\n${facebookPagePackage.firstReelCaption}\n${facebookPagePackage.firstReelHashtags}")
                                appendLine("\n[Instagram]\n${leadReel?.captionDraft ?: facebookPagePackage.firstReelCaption}\n#AnikaInc #NewMusic")
                                appendLine("\n[Threads]\n${leadReel?.hookLine ?: facebookPagePackage.shortBio} Full song on Suno @anikainc.")
                                appendLine("\n[YouTube Shorts]\n${leadReel?.title ?: facebookPagePackage.firstReelTitle} | Anika Inc (Official Short)")
                                appendLine("\n[TikTok]\n${leadReel?.hookLine ?: facebookPagePackage.firstReelTitle} #AnikaInc")
                            }
                            onSetActiveResult(captions)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tool_caption_builder_btn"),
                    ) {
                        Text("Caption Builder", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onRunHubBuildTool("winner_detector")
                            val ranking = buildString {
                                appendLine("Ranked Posted Reels:")
                                val scored = queue.filter { (it.views ?: 0) > 0 }
                                    .sortedByDescending { (it.views ?: 0) + ((it.shares ?: 0) * 25) }
                                scored.forEachIndexed { idx, it ->
                                    val score = (it.views ?: 0) + ((it.shares ?: 0) * 25)
                                    appendLine("#${idx + 1}: ${it.title} — ${it.views} views, ${it.shares ?: 0} shares (Score: $score)")
                                }
                            }
                            onSetActiveResult(ranking)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tool_winner_detector_btn"),
                    ) {
                        Text("Winner Detector", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    OutlinedButton(
                        onClick = {
                            onRunHubBuildTool("post_exporter")
                            val export = buildString {
                                appendLine("=== TODAY'S APPROVED POST + FB PAGE PACKAGE ===")
                                appendLine(facebookPagePackage.toShareableSummary())
                                appendLine("Reel: ${leadReel?.title ?: facebookPagePackage.firstReelTitle}")
                                appendLine("Hook: ${leadReel?.hookLine ?: ""}")
                                appendLine("Full Caption:\n${leadReel?.captionDraft ?: facebookPagePackage.firstReelCaption}")
                            }
                            onSetActiveResult(export)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tool_post_exporter_btn"),
                    ) {
                        Text("Post Exporter", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onRunHubBuildTool("fb_page_injector") },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tool_fb_page_injector_btn"),
                    ) {
                        Text("FB Page Injector", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = { onRunHubBuildTool("hub_gateway_sync") },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("tool_hub_gateway_sync_btn"),
                    ) {
                        Text("Hub Sync & Gateway", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                activeResult?.let { res ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hub_tool_output_card"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(text = "Hub Tool Output", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = brand.cyan)
                                IconButton(
                                    onClick = { onCopyText("Hub Tool Output", res) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy Tool Output", modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(text = res, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExternalLaneCard(
    lane: ExternalConnectionLane,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(text = lane.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(text = lane.category, style = MaterialTheme.typography.labelSmall, color = brand.cyan)
                }
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (lane.status == "Active" || lane.status.contains("verified")) brand.emeraldContainer else brand.violetContainer,
                ) {
                    Text(
                        text = lane.status,
                        color = if (lane.status == "Active" || lane.status.contains("verified")) brand.emerald else brand.violet,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Text(text = "Evidence: ${lane.evidence}", style = MaterialTheme.typography.bodySmall)
            Text(text = "Blocker: ${lane.blocker}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = "Next step: ${lane.nextApprovedStep}", style = MaterialTheme.typography.bodySmall, color = brand.emerald, fontWeight = FontWeight.SemiBold)
            Text(text = "Unlocks: ${lane.unlocks}", style = MaterialTheme.typography.labelSmall, color = brand.violet)
        }
    }
}

private fun formatNum(n: Long): String {
    return NumberFormat.getNumberInstance(Locale.US).format(n)
}
