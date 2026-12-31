package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.SidebarAiUiState
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.BaseMeshTelemetry
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.MeshNodeConfig

@Composable
fun SidebarAiScreen(
    aiState: SidebarAiUiState,
    meshConfig: MeshNodeConfig,
    telemetry: BaseMeshTelemetry,
    linkedWalletAddress: String?,
    onSendPrompt: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var promptInput by rememberSaveable { mutableStateOf("") }

    val quickPrompts = listOf(
        "Audit Leonard Garcia Wallet & Token Balances" to "Audit the linked wallet token balances (ETH, ANIKA, USDC, WETH, cbBTC, cbETH, USDbC, ELAMBO) and summarize settlement readiness on Base 8453.",
        "Bellevue Revuelto Wire Plan" to "Draft a concise Bellevue Lamborghini Revuelto (\$749,088) Base Mainnet wire & ElectricLamborghini.sol allocation checklist.",
        "Verify Garcia Smart Contracts" to "List all core Garcia Unified Architecture smart contracts on Base 8453 and how they connect with CoordinateRegistry.sol.",
        "Base Gas & Mesh Telemetry" to "Evaluate the current Base Mainnet block height and gas Gwei for deploying contracts via Coinbase Wallet.",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("sidebar_ai_screen"),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            shape = MaterialTheme.shapes.large,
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.SmartToy, contentDescription = null, tint = brand.cyan)
                        Column {
                            Text(
                                text = "ANIKA SIDEBAR AI CONCIERGE",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Gemini 4 Hydrogen • App Check + Failover",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    IconButton(
                        onClick = onClearHistory,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Clear AI history")
                    }
                }
                Text(
                    text = "Mesh: ${meshConfig.nodeId} • Block #${telemetry.blockNumber} • Wallet: ${linkedWalletAddress ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            quickPrompts.forEach { (title, fullPrompt) ->
                AssistChip(
                    onClick = { onSendPrompt(fullPrompt) },
                    label = { Text(title) },
                    leadingIcon = {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                )
            }
        }

        aiState.errorMessage?.let { err ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(10.dp),
                )
            }
        }

        val chatListState = rememberLazyListState()
        LaunchedEffect(aiState.messages.size) {
            if (aiState.messages.isNotEmpty()) {
                chatListState.scrollToItem(aiState.messages.lastIndex)
            }
        }

        LazyColumn(
            state = chatListState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (aiState.messages.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Ready for Garcia Unified Architecture Queries",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Ask about Leonard Garcia's Base Mainnet contracts, Coinbase Wallet token integrations, Etherscan V2 ledger lookups, or Bellevue Lamborghini RWA allocations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(aiState.messages, key = { it.id }) { msg ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (msg.isUser) brand.cyanContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (msg.isUser) brand.cyan.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (msg.isUser) "LEONARD GARCIA (${meshConfig.nodeId})" else "ANIKA AI (${msg.modelTag.uppercase()})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (msg.isUser) brand.cyan else brand.emerald,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    label = { Text("Ask Anika AI about Base, Tokens, or RWA...") },
                    maxLines = 3,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sidebar_ai_prompt_input"),
                )
                Button(
                    onClick = {
                        if (promptInput.isNotBlank()) {
                            val toSend = promptInput
                            promptInput = ""
                            onSendPrompt(toSend)
                        }
                    },
                    enabled = !aiState.isThinking,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sidebar_ai_send_btn"),
                ) {
                    if (aiState.isThinking) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send AI prompt")
                    }
                }
            }
        }
    }
}
