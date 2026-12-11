package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bridge.AdCampaignBlueprint
import com.example.bridge.AdCampaignUiState
import com.example.bridge.AdCodeTarget
import com.example.bridge.MuseAdCodeGenerator
import com.example.data.model.SocialFollowerDashboardState
import com.example.ui.theme.LocalAnikaBrandColors
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun MuseGeminiAdCampaignSection(
    state: SocialFollowerDashboardState,
    onUpdateAdTopic: (String) -> Unit,
    onUpdateAdBudget: (Double) -> Unit,
    onUpdateAdAccountId: (String) -> Unit,
    onRunAdCampaign: (String, Double) -> Unit,
    onApproveAdCampaign: () -> Unit,
    onExecuteAdCampaign: (String, String) -> Unit,
    onRecordAdAttribution: (Double, Long, Long, Long, Double) -> Unit,
    onSelectAdCodeTarget: (AdCodeTarget) -> Unit,
    onInjectAdToQueue: (AdCampaignBlueprint) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isStreaming = state.adCampaignState is AdCampaignUiState.Streaming
    var budgetInput by remember(state.adBudgetInput) { mutableStateOf(state.adBudgetInput.toString()) }
    var runtimeAdsToken by remember { mutableStateOf("") }

    val generatedCode = remember(state.selectedAdCodeTarget, state.adCampaignState) {
        val blueprint = (state.adCampaignState as? AdCampaignUiState.Success)?.blueprint
        if (blueprint != null) {
            MuseAdCodeGenerator.generateAdCode(state.selectedAdCodeTarget, blueprint)
        } else {
            "// Generate an ad campaign above to view deployable code & JSON manifests."
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Gemini Campaign Builder & Meta Execution Card
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("muse_gemini_ad_campaign_section"),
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
                        Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = brand.violet)
                        Text(
                            text = "Muse & Gemini Ad Campaign Generator",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Badge(containerColor = brand.violetContainer) {
                        Text(
                            text = "META & TIKTOK ADS",
                            color = brand.violet,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                Text(
                    text = "Build high-converting multi-platform ad creatives, 3-second hold hooks, and PAUSED-safe Meta Marketing API staging for Anika Inc music releases ('feazer burn', 'one time') and Visual Worlds.",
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
                        "Feazer Burn 432 Hz Ad" to "Run high-retention ad campaign for 'feazer burn' 432 Hz track targeting music producers & audio enthusiasts on Instagram Reels & Facebook Feed.",
                        "One Time Single Ad" to "Promote 'one time' single across Meta and Messenger sponsored broadcasts with a 3-second hook and direct Suno streaming CTA.",
                        "Visual Worlds 2M Ad" to "Scale Visual Worlds animated 9:16 reels across Facebook & Instagram Ads to accelerate toward the 2,000,000 views milestone.",
                    ).forEach { (chipLabel, promptText) ->
                        FilterChip(
                            selected = state.adTopicInput == promptText,
                            onClick = { onUpdateAdTopic(promptText) },
                            label = { Text(chipLabel) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }

                OutlinedTextField(
                    value = state.adTopicInput,
                    onValueChange = onUpdateAdTopic,
                    label = { Text("Ad Campaign Premise / Track / Offer") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ad_topic_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = budgetInput,
                        onValueChange = {
                            budgetInput = it
                            val parsed = it.toDoubleOrNull() ?: 50.0
                            onUpdateAdBudget(parsed)
                        },
                        label = { Text("Daily Budget (USD)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ad_budget_input"),
                    )
                    Button(
                        onClick = {
                            val budget = budgetInput.toDoubleOrNull() ?: state.adBudgetInput
                            onRunAdCampaign(state.adTopicInput, budget)
                        },
                        enabled = !isStreaming,
                        modifier = Modifier
                            .weight(1.2f)
                            .align(Alignment.CenterVertically)
                            .minimumInteractiveComponentSize()
                            .testTag("run_ad_campaign_btn"),
                    ) {
                        if (isStreaming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generating Ad…")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate Ad (Gemini)")
                        }
                    }
                }

                when (val ui = state.adCampaignState) {
                    AdCampaignUiState.Idle -> {
                        Text(
                            text = "Tap 'Generate Ad (Gemini)' to stream a custom multi-platform ad campaign blueprint with hooks, primary text, and budget metrics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    is AdCampaignUiState.Streaming -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Streaming ad campaign blueprint…",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.violet,
                                )
                                Text(
                                    text = ui.partialJson.ifBlank { "Connecting to Firebase AI Logic…" },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 6,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    is AdCampaignUiState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Ad Generation Error",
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

                    is AdCampaignUiState.Success -> {
                        val bp = ui.blueprint
                        val cardBorderColor by animateColorAsState(
                            targetValue = if (bp.isApprovedByLeonard) brand.emerald else brand.violet.copy(alpha = 0.5f),
                            animationSpec = tween(durationMillis = 360),
                            label = "leonard_approval_border",
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, cardBorderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ad_campaign_result_card"),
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
                                        text = bp.campaignTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (bp.isApprovedByLeonard) brand.emerald else brand.violet,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Badge(
                                        containerColor = if (bp.isApprovedByLeonard) brand.emeraldContainer else brand.violetContainer,
                                    ) {
                                        Text(
                                            text = if (bp.isApprovedByLeonard) "LEONARD APPROVED" else "NEEDS APPROVAL",
                                            color = if (bp.isApprovedByLeonard) brand.emerald else brand.violet,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                .testTag("ad_approval_status_badge"),
                                        )
                                    }
                                }

                                Text(
                                    text = "\$${bp.dailyBudgetUsd}/day • ${bp.estimatedReach}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = brand.cyan,
                                )
                                Text(text = bp.objectiveSummary, style = MaterialTheme.typography.bodySmall)

                                AdBulletBlock("3-Second Hold Hooks", bp.hookOptions, brand.cyan)
                                AdBulletBlock("Placements", bp.placementAllocations, brand.violet)

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "Headline: ${bp.adHeadline}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = bp.primaryAdText,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        Text(
                                            text = "CTA Button: [ ${bp.callToAction} ]",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = brand.emerald,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }

                                // Leonard Approval Gate & Meta Marketing API Runner
                                HorizontalDivider(color = brand.cardBorder)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = brand.emerald, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "Leonard Approval Gate & Campaign Execution",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                OutlinedButton(
                                    onClick = onApproveAdCampaign,
                                    enabled = !bp.isApprovedByLeonard,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("approve_ad_campaign_btn"),
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (bp.isApprovedByLeonard) "Approved by Leonard Garcia" else "Approve Campaign (Leonard Gate)")
                                }

                                AnimatedVisibility(
                                    visible = bp.isApprovedByLeonard,
                                    enter = slideInVertically(
                                        initialOffsetY = { -it / 2 },
                                        animationSpec = tween(durationMillis = 360),
                                    ) + fadeIn(animationSpec = tween(durationMillis = 360)),
                                    exit = slideOutVertically(
                                        targetOffsetY = { -it / 2 },
                                        animationSpec = tween(durationMillis = 240),
                                    ) + fadeOut(animationSpec = tween(durationMillis = 240)),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = brand.emeraldContainer,
                                        border = BorderStroke(1.dp, brand.emerald),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("leonard_approval_success_banner"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = "Verification cleared",
                                                tint = brand.emerald,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Verification Cleared • Approved by Leonard Garcia",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = brand.emerald,
                                                )
                                                Text(
                                                    text = "Spend cap \$${bp.dailyBudgetUsd}/day authorized for PAUSED Meta Ads staging.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedTextField(
                                        value = state.adAccountIdInput,
                                        onValueChange = onUpdateAdAccountId,
                                        label = { Text("Ad Account ID (act_...)") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ad_account_id_input"),
                                    )
                                    OutlinedTextField(
                                        value = runtimeAdsToken,
                                        onValueChange = { runtimeAdsToken = it },
                                        label = { Text("Runtime Ads Token") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("ad_token_input"),
                                    )
                                }

                                Button(
                                    onClick = { onExecuteAdCampaign(state.adAccountIdInput, runtimeAdsToken) },
                                    enabled = !state.isExecutingAdCampaign,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("execute_ad_campaign_btn"),
                                ) {
                                    if (state.isExecutingAdCampaign) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Executing Meta Ads Runner…")
                                    } else {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Stage / Execute PAUSED Campaign")
                                    }
                                }

                                val execReport = state.lastAdExecutionReport
                                AnimatedVisibility(
                                    visible = execReport != null,
                                    enter = slideInVertically(
                                        initialOffsetY = { it / 3 },
                                        animationSpec = tween(durationMillis = 320),
                                    ) + fadeIn(animationSpec = tween(durationMillis = 320)),
                                    exit = fadeOut(animationSpec = tween(durationMillis = 200)),
                                ) {
                                    execReport?.let { exec ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(
                                                1.dp,
                                                when (exec.status) {
                                                    "EXECUTED_PAUSED" -> brand.emerald
                                                    "BLOCKED_UNAPPROVED", "FAILED" -> MaterialTheme.colorScheme.error
                                                    else -> brand.cyan
                                                },
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("ad_execution_report_card"),
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Text(
                                                    text = "${exec.modeLabel} • ${exec.status}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (exec.status == "BLOCKED_UNAPPROVED" || exec.status == "FAILED") {
                                                        MaterialTheme.colorScheme.error
                                                    } else {
                                                        brand.emerald
                                                    },
                                                )
                                                Text(text = exec.summary, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }

                                // Code Target Selector
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    AdCodeTarget.entries.forEach { target ->
                                        FilterChip(
                                            selected = state.selectedAdCodeTarget == target,
                                            onClick = { onSelectAdCodeTarget(target) },
                                            label = { Text(target.label) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("ad_code_target_${target.name}"),
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ad_generated_code_card"),
                                ) {
                                    Text(
                                        text = generatedCode,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Button(
                                        onClick = { onInjectAdToQueue(bp) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("inject_ad_to_queue_btn"),
                                    ) {
                                        Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Inject to Queue", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    OutlinedButton(
                                        onClick = { onCopyText(state.selectedAdCodeTarget.fileName, generatedCode) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("copy_ad_code_btn"),
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy Code", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Analytics & Revenue Attribution Card (Phase 5)
        val attr = state.adAttributionMetrics
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ad_attribution_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Analytics, contentDescription = null, tint = brand.emerald)
                    Text(
                        text = "Ad Analytics & Revenue Attribution",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AttributionMetricPill("SPEND", formatUsd(attr.trackedSpendUsd), brand.cyan, Modifier.weight(1f))
                    AttributionMetricPill(
                        "VIEWS",
                        NumberFormat.getNumberInstance(Locale.US).format(attr.attributedViews),
                        brand.violet,
                        Modifier.weight(1f),
                    )
                    AttributionMetricPill("REVENUE", formatUsd(attr.attributedRevenueUsd), brand.emerald, Modifier.weight(1f))
                    AttributionMetricPill("ROAS", "${"%.2f".format(Locale.US, attr.roasMultiplier)}x", brand.emerald, Modifier.weight(1f))
                }

                Text(
                    text = "CPM: ${formatUsd(attr.cpmUsd)} • CTR: ${"%.2f".format(Locale.US, attr.ctrPercent)}% • Clicks: ${attr.attributedClicks} • Conversions: ${attr.attributedConversions}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedButton(
                    onClick = { onRecordAdAttribution(25.0, 10_000L, 420L, 18L, 60.0) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("record_ad_attribution_btn"),
                ) {
                    Text("Log Campaign Batch (\$25 Spend • 10K Views • \$60 Revenue)")
                }
            }
        }

        // 3. Security & Audit Log Feed (Phase 6)
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ad_audit_log_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = brand.cyan)
                    Text(
                        text = "Ad Governance & Security Audit Log (${state.adAuditLog.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (state.adAuditLog.isEmpty()) {
                    Text(
                        text = "Zero tokens stored on disk. Actions (Gemini generation, Leonard approval, PAUSED staging, attribution) are logged here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    state.adAuditLog.take(6).forEach { entry ->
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

@Composable
private fun AttributionMetricPill(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AdBulletBlock(
    title: String,
    items: List<String>,
    accent: androidx.compose.ui.graphics.Color,
) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
        items.forEach { item ->
            Text(
                text = "• $item",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatUsd(amount: Double): String {
    return NumberFormat.getCurrencyInstance(Locale.US).format(amount)
}
