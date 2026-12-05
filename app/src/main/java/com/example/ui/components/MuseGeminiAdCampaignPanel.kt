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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.bridge.AdCampaignBlueprint
import com.example.bridge.AdCampaignUiState
import com.example.bridge.AdCodeTarget
import com.example.bridge.MuseAdCodeGenerator
import com.example.data.model.SocialFollowerDashboardState
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
internal fun MuseGeminiAdCampaignSection(
    state: SocialFollowerDashboardState,
    onUpdateAdTopic: (String) -> Unit,
    onUpdateAdBudget: (Double) -> Unit,
    onRunAdCampaign: (String, Double) -> Unit,
    onSelectAdCodeTarget: (AdCodeTarget) -> Unit,
    onInjectAdToQueue: (AdCampaignBlueprint) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isStreaming = state.adCampaignState is AdCampaignUiState.Streaming
    var budgetInput by remember(state.adBudgetInput) { mutableStateOf(state.adBudgetInput.toString()) }

    val generatedCode = remember(state.selectedAdCodeTarget, state.adCampaignState) {
        val blueprint = (state.adCampaignState as? AdCampaignUiState.Success)?.blueprint
        if (blueprint != null) {
            MuseAdCodeGenerator.generateAdCode(state.selectedAdCodeTarget, blueprint)
        } else {
            "// Generate an ad campaign above to view deployable code & JSON manifests."
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                    text = "Build high-converting multi-platform ad creatives, 3-second hold hooks, and budget allocation models for Anika Inc music releases ('feazer burn', 'one time') and Visual Worlds toward 2M views.",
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
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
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
                                        color = brand.violet,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Badge(containerColor = brand.emeraldContainer) {
                                        Text(
                                            text = "\$${bp.dailyBudgetUsd}/day • ${bp.estimatedReach}",
                                            color = brand.emerald,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }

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

                                Text(
                                    text = "Approval Gate: Staged campaigns default to PAUSED with zero silent spend until Leonard approves in Meta Ads Manager.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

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
