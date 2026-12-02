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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import com.example.data.model.AgentTradeProposal
import com.example.ui.AgentWalletUiState
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.AgentVolumeTier
import java.util.Locale

@Composable
fun AgentWalletTradeCard(
    agentState: AgentWalletUiState,
    proposals: List<AgentTradeProposal>,
    ethUsdPrice: Double?,
    onToggleLiveMode: (Boolean) -> Unit,
    onRunAgent: (String) -> Unit,
    onApproveProposal: (String) -> Unit,
    onRejectProposal: (String) -> Unit,
    onDeleteProposal: (String) -> Unit,
    onDismissError: () -> Unit,
    linkedWalletAddress: String? = null,
    onSelectVolumeTier: ((AgentVolumeTier) -> Unit)? = null,
    onSyncCoinbasePayout: (() -> Unit)? = null,
) {
    val brand = LocalAnikaBrandColors.current
    var instructionInput by remember { mutableStateOf("") }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agent_wallet_trade_card"),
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
                            .background(brand.cyanContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "AI Trade Agent",
                            tint = brand.cyan,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "FIREBASE AI LOGIC • BASE AGENTWALLET",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                        )
                        Text(
                            text = "AI Trade Agent (propose_trade)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = brand.emeraldContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Zero-key guardrail",
                            tint = brand.emerald,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Zero-Key",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.emerald,
                        )
                    }
                }
            }

            Text(
                text = "Gemini Anika Inc 7.9 (gemini-3.8-flash) queries Coinbase quotes, Base wallet telemetry, and tx verification tools before calling propose_trade against deterministic Base policy limits—zero private keys.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PolicyChip(
                    text = String.format(
                        Locale.US,
                        "Spent $%,.0f / $%,.0f",
                        agentState.spentTodayUsd,
                        agentState.policy.dailySpendLimitUsd,
                    ),
                )
                PolicyChip(
                    text = String.format(
                        Locale.US,
                        "Max Trade $%,.0f",
                        agentState.policy.maxTradeUsd,
                    ),
                )
                PolicyChip(
                    text = String.format(
                        Locale.US,
                        "Hold > $%,.0f",
                        agentState.policy.humanApprovalThresholdUsd,
                    ),
                )
                PolicyChip(
                    text = "Slippage ≤ ${agentState.policy.maxSlippageBps} bps",
                )
                PolicyChip(
                    text = ethUsdPrice?.let {
                        String.format(Locale.US, "Ref ETH $%,.2f", it)
                    } ?: "Ref ETH $2,500.00",
                )
                PolicyChip(
                    text = if (agentState.policy.payoutAddress.equals(com.example.data.model.AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)) {
                        "CB Profile Payout: ${agentState.policy.payoutAddress.take(6)}…${agentState.policy.payoutAddress.takeLast(4)}"
                    } else {
                        "CB Payout: ${agentState.policy.payoutAddress.take(6)}…${agentState.policy.payoutAddress.takeLast(4)}"
                    },
                )
            }

            if (onSelectVolumeTier != null || onSyncCoinbasePayout != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onSelectVolumeTier != null) {
                        AgentVolumeTier.entries.forEach { tier ->
                            val selected = agentState.policy.volumeTier == tier
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectVolumeTier(tier) },
                                label = { Text(tier.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = brand.emeraldContainer,
                                    selectedLabelColor = brand.emerald,
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            )
                        }
                    }
                    if (onSyncCoinbasePayout != null) {
                        AssistChip(
                            onClick = onSyncCoinbasePayout,
                            label = {
                                Text(
                                    if (linkedWalletAddress.isNullOrBlank()) "Connect CB Payout" else "Sync CB Payout"
                                )
                            },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Execution Mode (--live)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (agentState.liveMode) {
                            "--live active: every valid proposal waits for human approval"
                        } else {
                            "Dry-run mode: simulates 0x Base quotes (≤ $100 autonomous)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = agentState.liveMode,
                    onCheckedChange = onToggleLiveMode,
                    modifier = Modifier.testTag("agent_live_mode_switch"),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AssistChip(
                    onClick = { instructionInput = "Swap 50 USDC for ETH via 0x Settler with 50 bps slippage" },
                    label = { Text("Swap 50 USDC → ETH") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("agent_preset_small_swap"),
                )
                AssistChip(
                    onClick = { instructionInput = "Swap 180 USDC for WETH on Base with 50 bps slippage" },
                    label = { Text("Swap 180 USDC (Hold)") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("agent_preset_hold_swap"),
                )
                AssistChip(
                    onClick = { instructionInput = "Swap 500 USDC for DOGE with 300 bps slippage" },
                    label = { Text("Over-Cap DOGE (Deny)") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("agent_preset_denied_swap"),
                )
                AssistChip(
                    onClick = {
                        instructionInput =
                            "Fetch live Coinbase ETH-USD quote, verify leonardg.base.eth wallet status on Base, and swap 50 USDC for ETH with 50 bps slippage"
                    },
                    label = { Text("4-Tool Live Check + Swap") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("agent_preset_multi_tool"),
                )
            }

            OutlinedTextField(
                value = instructionInput,
                onValueChange = { instructionInput = it },
                label = { Text("Trade Instruction (Base 8453)") },
                placeholder = { Text("e.g. Swap 50 USDC for ETH with 50 bps slippage") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("agent_instruction_input"),
            )

            Button(
                onClick = { onRunAgent(instructionInput) },
                enabled = !agentState.isRunning && instructionInput.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("run_trade_agent_button"),
            ) {
                if (agentState.isRunning) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Evaluating Policy & Gemini...")
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Run Agent (propose_trade)")
                }
            }

            if (!agentState.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agent_error_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = agentState.errorMessage,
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
                                contentDescription = "Dismiss agent error",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            if (!agentState.lastSummary.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agent_last_summary"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "GEMINI 3.8 FLASH REPORT",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                        )
                        if (agentState.lastToolsUsed.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .testTag("agent_tools_used_row"),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                agentState.lastToolsUsed.forEach { toolName ->
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = brand.cyanContainer,
                                    ) {
                                        Text(
                                            text = "tool:$toolName",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = brand.cyan,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = agentState.lastSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            if (proposals.isNotEmpty()) {
                HorizontalDivider(color = brand.cardBorder)
                Text(
                    text = "Proposal & Approval Ledger (${proposals.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    proposals.forEach { proposal ->
                        AgentProposalItemCard(
                            proposal = proposal,
                            onApprove = { onApproveProposal(proposal.id) },
                            onReject = { onRejectProposal(proposal.id) },
                            onDelete = { onDeleteProposal(proposal.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicyChip(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun AgentProposalItemCard(
    proposal: AgentTradeProposal,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDelete: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val (badgeColor, badgeBg) = when (proposal.status) {
        "DENIED" -> MaterialTheme.colorScheme.error to MaterialTheme.colorScheme.errorContainer
        "HELD_FOR_APPROVAL" -> brand.amber to brand.amberContainer
        "APPROVED_LIVE" -> brand.emerald to brand.emeraldContainer
        "SIMULATED_DRY_RUN" -> brand.cyan to brand.cyanContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant to MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("agent_proposal_card_${proposal.id}"),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeBg,
                    ) {
                        Text(
                            text = proposal.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            text = proposal.executionMode,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = String.format(Locale.US, "$%,.2f", proposal.estimatedUsd),
                        style = MaterialTheme.typography.labelLarge,
                        color = badgeColor,
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_proposal_${proposal.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete trade proposal",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Text(
                text = "${proposal.amountIn} ${proposal.tokenIn} → ${proposal.tokenOut} • ${proposal.slippageBps} bps",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = "Router: ${proposal.routerTo}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = proposal.policyVerdict,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (proposal.status == "HELD_FOR_APPROVAL") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("reject_proposal_${proposal.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reject")
                    }
                    Button(
                        onClick = onApprove,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("approve_proposal_${proposal.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Approve")
                    }
                }
            }
        }
    }
}
