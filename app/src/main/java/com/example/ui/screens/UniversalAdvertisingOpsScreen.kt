package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.analytics.AdCampaignLifecycleStatus
import com.example.analytics.UniversalAdCampaignAggregate
import com.example.analytics.UniversalAdOpsEngine
import com.example.bridge.AdCampaignUiState
import com.example.bridge.AdCodeTarget
import com.example.bridge.MuseAdCodeGenerator
import com.example.ui.AnikaViewModel
import com.example.ui.components.AnimatedAssetStatusBadge
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalAdvertisingOpsScreen(
    viewModel: AnikaViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val socialState by viewModel.socialDashboardState.collectAsStateWithLifecycle()
    var campaignList by remember { mutableStateOf(UniversalAdOpsEngine.defaultCampaignAggregates()) }
    var searchQuery by remember { mutableStateOf("") }
    var inspectedAggregate by remember { mutableStateOf<UniversalAdCampaignAggregate?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var customTopicDraft by remember { mutableStateOf(socialState.adTopicInput) }
    var customBudgetDraft by remember { mutableStateOf(socialState.adBudgetInput.toString()) }
    var ephemeralMetaToken by remember { mutableStateOf("") }
    var insightsCampaignIdDraft by remember { mutableStateOf("meta-camp-act-8849210") }

    val filteredCampaigns = remember(campaignList, searchQuery) {
        campaignList.filter { c ->
            searchQuery.isBlank() ||
                c.blueprint.campaignTitle.contains(searchQuery, ignoreCase = true) ||
                c.blueprint.targetAudience.contains(searchQuery, ignoreCase = true) ||
                c.adSet.adSetName.contains(searchQuery, ignoreCase = true)
        }
    }

    val totalSpend = campaignList.sumOf { it.attributionMetrics.trackedSpendUsd } + socialState.adAttributionMetrics.trackedSpendUsd
    val totalRevenue = campaignList.sumOf { it.attributionMetrics.attributedRevenueUsd } + socialState.adAttributionMetrics.attributedRevenueUsd
    val totalImpressions = campaignList.sumOf { it.attributionMetrics.attributedViews } + socialState.adAttributionMetrics.attributedViews
    val totalConversions = campaignList.sumOf { it.attributionMetrics.attributedConversions } + socialState.adAttributionMetrics.attributedConversions

    Scaffold(
        modifier = modifier.testTag("universal_advertising_ops_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Universal Ad Operations Center",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Muse + Gemini Creative & Meta Marketing API Hub",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ad_ops_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { campaignList = UniversalAdOpsEngine.defaultCampaignAggregates() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ad_ops_refresh_button"),
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Campaigns")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = brand.violet,
                contentColor = brand.onViolet,
                modifier = Modifier.testTag("ad_ops_fab_create"),
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Ad Campaign")
            }
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .testTag("ad_ops_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Advertising Audit & Revenue Attribution Summary
            item(key = "ad_ops_metrics_summary") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ad_ops_metrics_card"),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    ),
                    shape = RoundedCornerShape(16.dp),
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
                            Text(
                                text = "Advertising Audit & Revenue Center",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            AnimatedAssetStatusBadge(
                                label = "ROAS ${String.format(Locale.US, "%.2f", if (totalSpend > 0.0) totalRevenue / totalSpend else 0.0)}x",
                                accentColor = brand.emerald,
                                containerColor = brand.emeraldContainer,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AdStatBox(
                                label = "Tracked Spend",
                                value = "\$${String.format(Locale.US, "%,.1f", totalSpend)}",
                                modifier = Modifier.weight(1f),
                            )
                            AdStatBox(
                                label = "Attributed Revenue",
                                value = "\$${String.format(Locale.US, "%,.1f", totalRevenue)}",
                                modifier = Modifier.weight(1f),
                            )
                            AdStatBox(
                                label = "Impressions",
                                value = "${String.format(Locale.US, "%,d", totalImpressions / 1_000)}K",
                                modifier = Modifier.weight(1f),
                            )
                            AdStatBox(
                                label = "Conversions",
                                value = "${String.format(Locale.US, "%,d", totalConversions)}",
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Text(
                            text = "Note: Campaign baseline estimates are separated from live Meta Graph API v21.0 Insights.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 2. Leonard's Approval Panel & Meta Publishing / Insights Workbench
            item(key = "ad_ops_leonard_approval_panel") {
                val activeCampaign = socialState.adCampaignState
                val activeBlueprint = (activeCampaign as? AdCampaignUiState.Success)?.blueprint
                val panelBorderColor by animateColorAsState(
                    targetValue = if (activeBlueprint?.isApprovedByLeonard == true) {
                        brand.emerald
                    } else {
                        brand.violet.copy(alpha = 0.55f)
                    },
                    animationSpec = tween(durationMillis = 360),
                    label = "ad_ops_approval_border",
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, panelBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ad_ops_leonard_approval_panel"),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = brand.emerald)
                                Text(
                                    text = "Leonard Approval & Meta Insights Gate",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Badge(
                                containerColor = if (activeBlueprint?.isApprovedByLeonard == true) {
                                    brand.emeraldContainer
                                } else {
                                    brand.violetContainer
                                },
                            ) {
                                Text(
                                    text = when {
                                        activeBlueprint?.isApprovedByLeonard == true -> "LEONARD VERIFIED"
                                        activeBlueprint != null -> "AWAITING APPROVAL"
                                        else -> "GATE ARMED"
                                    },
                                    color = if (activeBlueprint?.isApprovedByLeonard == true) brand.emerald else brand.violet,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        if (activeBlueprint != null) {
                            Text(
                                text = "Active Gemini Blueprint: ${activeBlueprint.campaignTitle} (\$${activeBlueprint.dailyBudgetUsd}/day)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )

                            OutlinedButton(
                                onClick = { viewModel.approveActiveAdCampaign() },
                                enabled = !activeBlueprint.isApprovedByLeonard,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("ad_ops_approve_active_btn"),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (activeBlueprint.isApprovedByLeonard) {
                                        "Approved by Leonard Garcia"
                                    } else {
                                        "Approve Campaign (Leonard Gate)"
                                    },
                                )
                            }

                            AnimatedVisibility(
                                visible = activeBlueprint.isApprovedByLeonard,
                                enter = slideInVertically(
                                    initialOffsetY = { -it / 2 },
                                    animationSpec = tween(durationMillis = 360),
                                ) + fadeIn(animationSpec = tween(durationMillis = 360)),
                                exit = slideOutVertically(
                                    targetOffsetY = { -it / 2 },
                                    animationSpec = tween(durationMillis = 220),
                                ) + fadeOut(animationSpec = tween(durationMillis = 220)),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = brand.emeraldContainer,
                                    border = BorderStroke(1.dp, brand.emerald),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("leonard_approval_success_banner"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Verification cleared",
                                            tint = brand.emerald,
                                        )
                                        Column {
                                            Text(
                                                text = "Verification Cleared • Approved by Leonard Garcia",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = brand.emerald,
                                            )
                                            Text(
                                                text = "Campaign '${activeBlueprint.campaignTitle}' is cleared for PAUSED Meta API staging.",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Use the + button to generate a campaign via Gemini, then verify & approve spending via Leonard's Gate.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // Meta Ad Account Authorization + Live Insights Fetch (Zero token persistence)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = socialState.adAccountIdInput,
                                onValueChange = { viewModel.updateAdAccountId(it) },
                                label = { Text("Meta Ad Account (act_...)") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ad_ops_account_input"),
                            )
                            OutlinedTextField(
                                value = ephemeralMetaToken,
                                onValueChange = { ephemeralMetaToken = it },
                                label = { Text("Ephemeral Ads Token") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ad_ops_token_input"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.validateMetaAdAccountToken(
                                        adAccountId = socialState.adAccountIdInput,
                                        runtimeAdsToken = ephemeralMetaToken,
                                    )
                                },
                                enabled = !socialState.isFetchingAdInsights,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("ad_ops_verify_account_btn"),
                            ) {
                                Text("Verify Meta Account")
                            }
                            Button(
                                onClick = {
                                    viewModel.executeMetaAdCampaign(
                                        adAccountId = socialState.adAccountIdInput,
                                        runtimeAdsToken = ephemeralMetaToken,
                                    )
                                },
                                enabled = activeBlueprint != null && !socialState.isExecutingAdCampaign,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("ad_ops_stage_meta_btn"),
                            ) {
                                Text("Stage PAUSED Campaign")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = insightsCampaignIdDraft,
                                onValueChange = { insightsCampaignIdDraft = it },
                                label = { Text("Meta Campaign ID for Live Insights") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("ad_ops_insights_campaign_id_input"),
                            )
                            OutlinedButton(
                                onClick = {
                                    viewModel.fetchMetaCampaignInsights(
                                        campaignId = insightsCampaignIdDraft,
                                        runtimeAdsToken = ephemeralMetaToken,
                                    )
                                },
                                enabled = !socialState.isFetchingAdInsights,
                                modifier = Modifier
                                    .weight(0.8f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("ad_ops_fetch_insights_btn"),
                            ) {
                                Text("Live Insights")
                            }
                        }

                        socialState.adAccountAuthorization?.let { auth ->
                            Text(
                                text = "Authorized Account: ${auth.accountName} (${auth.adAccountId} • ${auth.currency}) — ${auth.statusDetail}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = brand.emerald,
                            )
                        }

                        socialState.adInsightsSnapshot?.let { ins ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ad_ops_live_insights_card"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "${ins.providerNote} (${ins.campaignId})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = brand.cyan,
                                    )
                                    Text(
                                        text = "Impressions: ${ins.impressions} • Reach: ${ins.reach} • Clicks: ${ins.clicks} • Spend: \$${ins.spendUsd}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Search Filter
            item(key = "ad_ops_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ad_ops_search_input"),
                    placeholder = { Text("Search campaigns, ad sets, or audiences...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                )
            }

            // 4. Header Row
            item(key = "ad_ops_section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Managed Ad Campaigns (${filteredCampaigns.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    AnimatedAssetStatusBadge(
                        label = if (socialState.adAccountAuthorization?.isAuthorized == true) {
                            "META AUTHORIZED"
                        } else {
                            "TOKEN REQUIRED FOR LIVE API"
                        },
                        accentColor = if (socialState.adAccountAuthorization?.isAuthorized == true) brand.emerald else brand.cyan,
                        containerColor = if (socialState.adAccountAuthorization?.isAuthorized == true) brand.emeraldContainer else brand.cyanContainer,
                    )
                }
            }

            // 5. Campaign Aggregate Cards
            itemsIndexed(filteredCampaigns, key = { idx, c -> "${c.adSet.campaignId}_$idx" }) { index, aggregate ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ad_campaign_card_$index"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (aggregate.blueprint.isApprovedByLeonard) {
                            brand.emerald.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        },
                    ),
                    onClick = { inspectedAggregate = aggregate },
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = aggregate.blueprint.campaignTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${aggregate.adSet.adSetName} • Daily Budget: \$${aggregate.blueprint.dailyBudgetUsd}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            AnimatedAssetStatusBadge(
                                label = aggregate.lifecycleStatus.label,
                                accentColor = if (aggregate.blueprint.isApprovedByLeonard) brand.emerald else brand.violet,
                                containerColor = if (aggregate.blueprint.isApprovedByLeonard) brand.emeraldContainer else brand.violetContainer,
                            )
                        }

                        Text(
                            text = aggregate.blueprint.objectiveSummary,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Ads: ${aggregate.ads.size} Variations • Spent: \$${aggregate.attributionMetrics.trackedSpendUsd}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "ROAS: ${String.format(Locale.US, "%.2f", aggregate.attributionMetrics.roasMultiplier)}x",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.emerald,
                            )
                        }
                    }
                }
            }

            // 6. Durable Audit Log Snapshot
            item(key = "ad_ops_audit_snapshot") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, brand.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ad_ops_audit_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "Advertising Governance Audit Log (${socialState.adAuditLog.size} events)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (socialState.adAuditLog.isEmpty()) {
                            Text(
                                text = "Every Gemini campaign draft, Leonard approval, Meta staging event, and Insights sync is recorded here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            socialState.adAuditLog.take(8).forEach { entry ->
                                Text(
                                    text = "[${entry.action}] ${entry.detail}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Campaign Inspection & Approval Dialog
    val currentInspected = inspectedAggregate
    if (currentInspected != null) {
        var exportedTarget by remember { mutableStateOf(AdCodeTarget.META_ADS_JSON) }
        AlertDialog(
            onDismissRequest = { inspectedAggregate = null },
            icon = { Icon(Icons.Default.Campaign, contentDescription = null, tint = brand.violet) },
            title = {
                Text(
                    text = currentInspected.blueprint.campaignTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    DetailRow("Model Used", currentInspected.blueprint.modelUsed)
                    DetailRow("Target Audience", currentInspected.blueprint.targetAudience)
                    DetailRow("Daily Budget", "\$${currentInspected.blueprint.dailyBudgetUsd} USD")
                    DetailRow("Placements", currentInspected.adSet.placements.joinToString { it.label })
                    DetailRow("Leonard Approval", if (currentInspected.blueprint.isApprovedByLeonard) "APPROVED" else "PENDING")

                    AnimatedVisibility(
                        visible = currentInspected.blueprint.isApprovedByLeonard,
                        enter = slideInVertically(initialOffsetY = { -it / 2 }, animationSpec = tween(320)) + fadeIn(tween(320)),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = brand.emeraldContainer,
                            border = BorderStroke(1.dp, brand.emerald),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Verification Cleared • Authorized by Leonard Garcia",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = brand.emerald,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "Primary Ad Copy:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = currentInspected.blueprint.primaryAdText,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AdCodeTarget.entries.forEach { target ->
                            FilterChip(
                                selected = exportedTarget == target,
                                onClick = { exportedTarget = target },
                                label = { Text(target.label) },
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = MuseAdCodeGenerator.generateAdCode(exportedTarget, currentInspected.blueprint).take(220),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
            },
            dismissButton = {
                if (!currentInspected.blueprint.isApprovedByLeonard) {
                    OutlinedButton(
                        onClick = {
                            val updated = currentInspected.copy(
                                blueprint = currentInspected.blueprint.copy(isApprovedByLeonard = true),
                                lifecycleStatus = AdCampaignLifecycleStatus.LEONARD_APPROVED,
                            )
                            campaignList = campaignList.map {
                                if (it.adSet.campaignId == updated.adSet.campaignId) updated else it
                            }
                            inspectedAggregate = updated
                        },
                        modifier = Modifier.testTag("dialog_approve_campaign_btn"),
                    ) {
                        Text("Approve (Leonard Gate)")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { inspectedAggregate = null },
                    modifier = Modifier.testTag("close_ad_dialog_button"),
                ) {
                    Text("Close")
                }
            },
        )
    }

    // Create Campaign Dialog (Integrated with Gemini Ad Generator)
    if (showCreateDialog) {
        Dialog(
            onDismissRequest = { showCreateDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.6f)),
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .testTag("create_ad_campaign_dialog"),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Generate New Ad Campaign via Gemini",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Use Muse & Gemini to generate multi-platform ad copy, 3-second hold hooks, and JSON manifests for Meta Marketing API staging.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = customTopicDraft,
                        onValueChange = { customTopicDraft = it },
                        label = { Text("Campaign Topic / Track") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = customBudgetDraft,
                        onValueChange = { customBudgetDraft = it },
                        label = { Text("Daily Budget (USD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(
                            onClick = { showCreateDialog = false },
                            modifier = Modifier.weight(0.7f).minimumInteractiveComponentSize(),
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                viewModel.runGeminiAdCampaign(
                                    customTopicDraft,
                                    customBudgetDraft.toDoubleOrNull() ?: 150.0,
                                )
                                showCreateDialog = false
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .minimumInteractiveComponentSize()
                                .testTag("trigger_gemini_ad_gen_button"),
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Generate with Gemini AI")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
        )
    }
}
