package com.example.web3

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalAnikaBrandColors

@Composable
fun Web3AutomationHubCard(
    state: Web3IpCollateralUiState,
    onRunPipeline: () -> Unit,
    onToggleAutoPolling: (Boolean) -> Unit,
    onRunBackgroundSyncNow: () -> Unit,
    onToggleAutoSelectGas: (Boolean) -> Unit,
    onCustomRpcChange: (String) -> Unit,
    onWebhookUrlChange: (String) -> Unit,
    onPushWebhook: () -> Unit,
    onSwitchToBase: () -> Unit,
    onBuildUserOpDraft: () -> Unit,
    onCopyUserOpDraft: (String) -> Unit,
    onOpenWalletDeepLink: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val cfg = state.automationConfig
    val explorerTarget = state.records.firstOrNull()?.let { it.baseScanTxUrl ?: it.baseScanContractUrl }
        ?: "https://basescan.org/address/${state.activeWalletAddress}"

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.5.dp, brand.emerald.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("web3_automation_hub_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoMode,
                        contentDescription = "Full Automation & Connectors",
                        tint = brand.emerald,
                    )
                    Column {
                        Text(
                            text = "Automation & Extension Hub",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Multi-RPC failover • Auto gas rail • WorkManager • Webhook • Multi-wallet",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Button(
                onClick = onRunPipeline,
                enabled = !state.isPipelineRunning && !state.isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = brand.emerald,
                    contentColor = brand.onEmerald,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("web3_auto_run_pipeline_btn"),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (state.isPipelineRunning) "Running Pipeline..." else "Auto-Run Full Pipeline",
                    fontWeight = FontWeight.Bold,
                )
            }

            state.rpcFailoverSummary?.let { summary ->
                Text(
                    text = "Active RPC: $summary",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = brand.cyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (state.pipelineSteps.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("web3_pipeline_steps_panel"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.pipelineSteps.forEach { step ->
                            val (icon, color) = when (step.state) {
                                PipelineStepState.DONE -> Icons.Filled.CheckCircle to brand.emerald
                                PipelineStepState.FAILED -> Icons.Filled.ErrorOutline to MaterialTheme.colorScheme.error
                                PipelineStepState.AWAITING_WALLET -> Icons.Filled.HourglassTop to brand.amber
                                PipelineStepState.RUNNING -> Icons.Filled.AutoMode to brand.cyan
                                PipelineStepState.SKIPPED,
                                PipelineStepState.PENDING,
                                -> Icons.Filled.Schedule to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(icon, contentDescription = step.state.label, tint = color, modifier = Modifier.size(16.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${step.label} • ${step.state.label}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = color,
                                    )
                                    Text(
                                        text = step.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto Background Receipt Sync (15 min)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Uses WorkManager to verify bytecode & poll tx receipts automatically",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = cfg.autoReceiptPollingEnabled,
                    onCheckedChange = onToggleAutoPolling,
                    modifier = Modifier.testTag("web3_auto_poll_switch"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Select Lowest-Friction Gas Rail",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Prefers Sponsored → USDC → ANIKA → Custom ERC-20 → ETH → Permit",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = cfg.autoSelectGasRail,
                    onCheckedChange = onToggleAutoSelectGas,
                    modifier = Modifier.testTag("web3_auto_gas_switch"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onRunBackgroundSyncNow,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("web3_bg_sync_now_btn"),
                ) {
                    Text("Sync Worker Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onSwitchToBase,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("web3_switch_base_btn"),
                ) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Base 8453", maxLines = 1)
                }
            }

            // Custom RPC & Webhook Connectors
            OutlinedTextField(
                value = cfg.customRpcUrl,
                onValueChange = onCustomRpcChange,
                label = { Text("Custom Base RPC URL (optional failover priority)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web3_custom_rpc_input"),
            )

            OutlinedTextField(
                value = cfg.webhookUrl,
                onValueChange = onWebhookUrlChange,
                label = { Text("Automation Webhook URL (https:// Zapier/Make/n8n/Cloud)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web3_webhook_url_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onPushWebhook,
                    enabled = !state.isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("web3_push_webhook_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Push Webhook", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onBuildUserOpDraft,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("web3_build_userop_btn"),
                ) {
                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("UserOp Draft", maxLines = 1)
                }
            }

            state.lastWebhookResult?.let { hook ->
                Badge(
                    containerColor = if (hook.success) brand.emeraldContainer else MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        text = hook.detail,
                        color = if (hook.success) brand.emerald else MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            state.userOpDraftJson?.let { draft ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("web3_userop_draft_panel"),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Unsigned ERC-4337 v0.7 UserOp Draft",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = brand.amber,
                            )
                            OutlinedButton(
                                onClick = { onCopyUserOpDraft(draft) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("web3_copy_userop_btn"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy JSON")
                            }
                        }
                        Text(
                            text = draft,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "External Wallet & Browser Connectors",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onOpenWalletDeepLink(Web3WalletConnectorRouter.coinbaseDappUrl(explorerTarget)) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("web3_open_cb_dapp_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Coinbase DApp")
                }
                OutlinedButton(
                    onClick = { onOpenWalletDeepLink(Web3WalletConnectorRouter.metamaskDappUrl(explorerTarget)) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("web3_open_metamask_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("MetaMask")
                }
                OutlinedButton(
                    onClick = { onOpenWalletDeepLink(Web3WalletConnectorRouter.trustWalletDappUrl(explorerTarget)) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("web3_open_trust_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Trust Wallet")
                }
            }
        }
    }
}
