package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nexus.GarciaExchangeUiState
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

private val COINBASE_25_TOOLS = listOf(
    "create_order" to "Trading Orders",
    "preview_order" to "Trading Previews",
    "edit_order" to "Trading Edits",
    "cancel_orders" to "Trading Cancellations",
    "list_products" to "Market Pairs",
    "get_product" to "Pair Details",
    "get_product_book" to "Order Books",
    "get_candles" to "Price Candles",
    "get_market_trades" to "Recent Trades",
    "list_accounts" to "Coinbase Accounts",
    "get_account" to "Account Balance",
    "list_portfolios" to "Portfolios",
    "transfer_funds" to "Portfolio Transfers",
    "convert_quote" to "USD-USDC Quote",
    "commit_convert" to "USD-USDC Commit",
    "list_orders" to "Order History",
    "list_fills" to "Execution Fills",
    "get_payment_methods" to "Payment Rails",
    "create_address" to "CDP Wallet Address",
    "base_rpc_call" to "Base 8453 Read",
    "simulate_swap" to "SwapRouter02 Sim",
    "deploy_contract" to "Smart Contract Factory",
    "paymaster_sponsor" to "Gasless Sponsorship",
    "verify_receipt" to "BaseScan Receipt Check",
    "agentkit_policy" to "AgentKit Cap Gate",
)

@Composable
fun GarciaLiveAssetsAndSwapModule(
    state: GarciaExchangeUiState,
    onSyncLiveAssets: () -> Unit,
    onStageBaseSwap: (tokenIn: String, tokenOut: String, amount: String, slippageBps: Int, drawdownPct: Double) -> Unit,
    onEditOrder: (String, String, Int) -> Unit,
    onCancelOrder: (String) -> Unit,
    onSignSwapInWallet: (String) -> Unit,
    onVerifySwapOnBase: (String, String) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var amountInput by remember { mutableStateOf("25.0") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("LIVE BASE ASSETS (${state.liveAssets.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = brand.cyan)
                state.orderBookSnapshot?.let { book ->
                    Text(
                        text = "${book.pair} Bid $${book.bestBidUsd} / Ask $${book.bestAskUsd} (Spread $${book.spreadUsd})",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Button(onClick = onSyncLiveAssets) { Text("Sync Base RPC & Coinbase") }
                state.liveAssets.forEach { asset ->
                    Row(
                        modifier = Modifier.fillMaxWidth().testTag("gx_asset_row_${asset.symbol.lowercase(Locale.US)}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${asset.symbol} • ${asset.name}", fontWeight = FontWeight.SemiBold)
                            Text("${asset.deploymentStatus} • ${asset.contractAddress.take(12)}…", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                        }
                        Text(String.format(Locale.US, "$%.2f", asset.holdingValueUsd), color = brand.emerald, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("BASE SWAPROUTER02 STAGING", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { amountInput = it },
                    label = { Text("USDC Amount to Swap -> WETH") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = { onStageBaseSwap("USDC", "WETH", amountInput, 50, 0.0) }) {
                    Text("Stage Bounded Swap")
                }
                state.executionRecords.forEach { rec ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${rec.pairOrRoute} • ${rec.amountInLabel} [${rec.status}]", fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onSignSwapInWallet(rec.id) }) { Text("Sign") }
                                OutlinedButton(onClick = { onEditOrder(rec.id, "20.0", 50) }) { Text("Edit") }
                                OutlinedButton(onClick = { onCancelOrder(rec.id) }) { Text("Cancel") }
                                OutlinedButton(onClick = { onVerifySwapOnBase(rec.id, rec.txHashOrOrderId) }) { Text("Verify") }
                                OutlinedButton(onClick = { onCopyText("Calldata", rec.calldataHex) }) { Text("Copy") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GarciaTradingAgentModule(
    state: GarciaExchangeUiState,
    onRunTradingAgent: (String, String) -> Unit,
    onToggleAutoStop: (String) -> Unit,
    onSendAgentComms: (String, String, String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var promptInput by remember { mutableStateOf("Analyze ETH-USD depth and propose bounded USDC->WETH execution.") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("gx_trading_agent_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AUTONOMOUS TRADING AGENT EXECUTION", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = brand.emerald)
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    label = { Text("Trading Objective") },
                    modifier = Modifier.fillMaxWidth(),
                )
                val firstAgent = state.agents.firstOrNull()
                if (firstAgent != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { onRunTradingAgent(firstAgent.id, promptInput) }) { Text("Run Plan") }
                        OutlinedButton(onClick = { onToggleAutoStop(firstAgent.id) }) {
                            Text(if (firstAgent.isKillSwitchTripped) "Reset Auto-Stop" else "Toggle Auto-Stop")
                        }
                    }
                }
                state.lastTradePlan?.let { plan ->
                    Text("${plan.recommendedSide} ${plan.recommendedPair} (~$${plan.suggestedAmountUsd}): ${plan.marketThesis}")
                }
                state.agentComms.take(4).forEach { msg ->
                    Text("• ${msg.topic}: ${msg.messagePayload}", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedButton(onClick = {
                    onSendAgentComms("agent-trading-alpha", "agent-contract-builder", "SYNC_STATUS", "Verified Base RPC & AgentKit guardrails.")
                }) {
                    Text("Broadcast Agent Comms")
                }
            }
        }
    }
}

@Composable
fun GarciaAgentDevAndSkillsModule(
    state: GarciaExchangeUiState,
    onCreateAndTestAgent: (String, String, String, String, Double, Double) -> Unit,
    onTestAgent: (String) -> Unit,
    onExecuteSkill: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var nameInput by remember { mutableStateOf("Base Alpha Monitor") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("gx_agent_dev_center_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AGENT DEVELOPMENT CENTER & SKILLS REGISTRY", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = brand.cyan)
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("New Agent Name") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = {
                    onCreateAndTestAgent(nameInput, "Market Monitor", "Monitor Base 8453 swaps cleanly.", "coinbase-agent-trading", 150.0, 4.0)
                }) { Text("Create & Test Agent") }
                Spacer(modifier = Modifier.height(4.dp))
                state.agents.forEach { ag ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${ag.name} (${ag.status})", modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { onTestAgent(ag.id) }) { Text("Test") }
                    }
                }
                state.skills.forEach { sk ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${sk.skillKey} (${sk.executionCount} runs)", modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { onExecuteSkill(sk.id, "") }) { Text("Run Skill") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GarciaCdpToolsAndAppBuilderModule(
    state: GarciaExchangeUiState,
    onBuildAppTool: (String, String, Boolean) -> Unit,
    onToggleToolPublished: (String) -> Unit,
    onRunBuiltTool: (String) -> Unit,
    onOpenCoinbaseControl: () -> Unit,
    onOpenNexusToolbox: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var toolPrompt by remember { mutableStateOf("Build Base 8453 Liquidity Spread Monitor") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("gx_25_tools_matrix_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("COINBASE 25-TOOL CAPABILITY MATRIX", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = brand.violet)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    COINBASE_25_TOOLS.forEach { (id, desc) ->
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = "$id ($desc)",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onOpenCoinbaseControl) { Text("Coinbase Control") }
                    OutlinedButton(onClick = onOpenNexusToolbox) { Text("Nexus Toolbox") }
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("APPLICATION BUILDER (${state.builtTools.size} BUILT)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = toolPrompt,
                    onValueChange = { toolPrompt = it },
                    label = { Text("New Exchange Tool Specification") },
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = { onBuildAppTool(toolPrompt, "EXCHANGE_TOOL", true) }) { Text("Build & Test Tool") }
                state.builtTools.forEach { tool ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${tool.title} (${tool.testStatus})", modifier = Modifier.weight(1f))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onRunBuiltTool(tool.id) }) { Text("Run") }
                            OutlinedButton(onClick = { onToggleToolPublished(tool.id) }) {
                                Text(if (tool.isPublishedToLauncher) "Unpublish" else "Publish")
                            }
                        }
                    }
                }
            }
        }
    }
}
