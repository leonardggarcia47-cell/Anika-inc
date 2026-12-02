package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhonelinkSetup
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TradingSkill
import com.example.ui.CloudCollectionState
import com.example.ui.CoinbaseInfraUiState
import com.example.ui.SkillGenUiState
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

@Composable
fun CoinbaseInfraTelemetryCard(
    infraState: CoinbaseInfraUiState,
    onRefresh: () -> Unit,
    onDismissError: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val snap = infraState.snapshot

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coinbase_infra_card"),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(brand.amberContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ShowChart,
                            contentDescription = "Coinbase & Base Infrastructure",
                            tint = brand.amber,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "COINBASE SPOT + BASE MAINNET L2",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.amber,
                        )
                        Text(
                            text = "Real-World Coinbase Infrastructure",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !infraState.isLoading,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("refresh_coinbase_infra_button"),
                ) {
                    if (infraState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = brand.amber,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh Coinbase & Base Telemetry",
                            tint = brand.amber,
                        )
                    }
                }
            }

            if (snap != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    InfraMetricPill("ETH-USD", String.format(Locale.US, "$%,.2f", snap.ethQuote.spotUsd))
                    if (snap.btcSpotUsd > 0.0) {
                        InfraMetricPill("BTC-USD", String.format(Locale.US, "$%,.0f", snap.btcSpotUsd))
                    }
                    if (snap.solSpotUsd > 0.0) {
                        InfraMetricPill("SOL-USD", String.format(Locale.US, "$%,.2f", snap.solSpotUsd))
                    }
                    InfraMetricPill("BASE BLOCK", "#${snap.baseBlockNumber}")
                    InfraMetricPill("GAS", String.format(Locale.US, "%.4f gwei", snap.baseGasGwei))
                }

                val lowHighLine = if (snap.ethQuote.low24hUsd != null && snap.ethQuote.high24hUsd != null) {
                    val pct = snap.ethQuote.change24hPercent?.let {
                        String.format(Locale.US, " • 24h %+.2f%%", it)
                    }.orEmpty()
                    String.format(
                        Locale.US,
                        "Coinbase ETH 24h Range: $%,.2f – $%,.2f%s",
                        snap.ethQuote.low24hUsd,
                        snap.ethQuote.high24hUsd,
                        pct,
                    )
                } else {
                    "Live feed: api.coinbase.com & mainnet.base.org"
                }

                Text(
                    text = "$lowHighLine\nUpdated UTC: ${snap.fetchedAtUtc}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = "Tap Sync Coinbase Feed to pull live ETH/BTC/SOL spot rates, 24h Exchange range, and Base L2 block/gas for Gen-5 skill training.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = onRefresh,
                    enabled = !infraState.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("sync_coinbase_feed_cta"),
                ) {
                    Text(if (infraState.isLoading) "Fetching Coinbase & Base..." else "Sync Live Coinbase + Base Feed")
                }
            }

            if (!infraState.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = infraState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissError,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss Coinbase error",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InfraMetricPill(label: String, value: String) {
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.cardBorder),
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = brand.emerald,
            )
        }
    }
}

@Composable
fun Gen5TradingSkillsCard(
    skillsState: CloudCollectionState<TradingSkill>,
    skillGenState: SkillGenUiState,
    onGenerateSkill: (String) -> Unit,
    onToggleConvey: (TradingSkill, Boolean) -> Unit,
    onRunInAgent: (TradingSkill) -> Unit,
    onDeleteSkill: (String) -> Unit,
    onDismissGenError: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var goalInput by remember { mutableStateOf("") }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gen5_skills_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brand.cyanContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Anika Gen-5 Coinbase Skill Engine",
                        tint = brand.cyan,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GEMINI ANIKA INC 7.9 • COINBASE SKILL ENGINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = brand.cyan,
                    )
                    Text(
                        text = "Trading Skills & Phone Auto-Convey",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Text(
                text = "Synthesizes policy-safe Base trading skills via zero-key Firebase AI Logic using live Coinbase telemetry, and syncs active skills across your signed-in phones via Firestore.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AssistChip(
                    onClick = { goalInput = "Accumulate ETH on dips under 24h average using low Base L2 gas." },
                    label = { Text("ETH Dip Accumulator") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("skill_preset_momentum"),
                )
                AssistChip(
                    onClick = { goalInput = "Rebalance USDC to cbETH conservatively with <= 50 bps slippage." },
                    label = { Text("Conservative cbETH") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("skill_preset_lowgas"),
                )
                AssistChip(
                    onClick = {
                        goalInput = "Deploy a smart contract on Base 8453 (GarciaAudioIPNft or AnikaEcosystemToken) with gas <= 0.05 gwei."
                    },
                    label = { Text("Deploy Smart Contract") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("skill_preset_deploy_contract"),
                )
            }

            OutlinedTextField(
                value = goalInput,
                onValueChange = { goalInput = it },
                label = { Text("Skill Objective") },
                placeholder = { Text("e.g. Build ETH/USDC momentum rule from Coinbase 24h range") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("skill_goal_input"),
            )

            Button(
                onClick = { onGenerateSkill(goalInput) },
                enabled = !skillGenState.isGenerating,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("synthesize_skill_button"),
            ) {
                if (skillGenState.isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Training Gen-5 Skill...")
                } else {
                    Icon(
                        imageVector = Icons.Filled.PhonelinkSetup,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Synthesize & Sync Skill")
                }
            }

            if (!skillGenState.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = skillGenState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = onDismissGenError,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Dismiss skill error",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = brand.cardBorder)

            when (skillsState) {
                is CloudCollectionState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("Listening to Firestore skills...", style = MaterialTheme.typography.bodySmall)
                    }
                }
                is CloudCollectionState.Error -> {
                    Text(
                        text = skillsState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                is CloudCollectionState.Ready -> {
                    if (skillsState.items.isEmpty()) {
                        Text(
                            text = "No cloud-synced trading skills yet. Generate one above to auto-convey to your phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            skillsState.items.forEach { skill ->
                                TradingSkillItemCard(
                                    skill = skill,
                                    onToggleConvey = { checked -> onToggleConvey(skill, checked) },
                                    onRunInAgent = { onRunInAgent(skill) },
                                    onDelete = { onDeleteSkill(skill.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TradingSkillItemCard(
    skill: TradingSkill,
    onToggleConvey: (Boolean) -> Unit,
    onRunInAgent: () -> Unit,
    onDelete: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val highlightColor = if (skill.conveyedToPhone) brand.emerald else brand.cyan

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, highlightColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("skill_card_${skill.id}"),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${skill.pair} • ${skill.riskLevel} • $${String.format(Locale.US, "%.0f", skill.maxTradeUsd)} cap",
                        style = MaterialTheme.typography.labelSmall,
                        color = highlightColor,
                    )
                    Text(
                        text = skill.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_skill_${skill.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete trading skill",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Text(
                text = skill.strategySummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(
                text = "Coinbase Trigger: ${skill.coinbaseTriggerRule}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = "Base Check: ${skill.baseChainCondition}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Switch(
                        checked = skill.conveyedToPhone,
                        onCheckedChange = onToggleConvey,
                        modifier = Modifier.testTag("convey_skill_switch_${skill.id}"),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (skill.conveyedToPhone) "Conveyed to Phone" else "Auto-Convey to Phone",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (skill.conveyedToPhone) brand.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                OutlinedButton(
                    onClick = onRunInAgent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("run_skill_agent_${skill.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Run")
                }
            }
        }
    }
}
