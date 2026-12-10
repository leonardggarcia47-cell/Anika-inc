package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nexus.GarciaExchangeTab
import com.example.nexus.GarciaExchangeUiState
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GarciaExchangeScreen(
    state: GarciaExchangeUiState,
    onSelectTab: (GarciaExchangeTab) -> Unit,
    onSelectMarketPair: (String) -> Unit,
    onSyncLiveAssets: () -> Unit,
    onRunTradingAgent: (String, String) -> Unit,
    onStageBaseSwap: (tokenIn: String, tokenOut: String, amount: String, slippageBps: Int, drawdownPct: Double) -> Unit,
    onEditOrder: (String, String, Int) -> Unit,
    onCancelOrder: (String) -> Unit,
    onSignSwapInWallet: (String) -> Unit,
    onVerifySwapOnBase: (String, String) -> Unit,
    onToggleAutoStop: (String) -> Unit,
    onCreateAndTestAgent: (String, String, String, String, Double, Double) -> Unit,
    onTestAgent: (String) -> Unit,
    onExecuteSkill: (String, String) -> Unit,
    onSendAgentComms: (String, String, String, String) -> Unit,
    onBuildAppTool: (String, String, Boolean) -> Unit,
    onToggleToolPublished: (String) -> Unit,
    onRunBuiltTool: (String) -> Unit,
    onConnectWallet: () -> Unit,
    onOpenCoinbaseControl: () -> Unit,
    onOpenNexusToolbox: () -> Unit,
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onDismissMessages: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val brand = LocalAnikaBrandColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.bannerMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            onDismissMessages()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        modifier = modifier
            .fillMaxSize()
            .testTag("garcia_exchange_screen"),
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "gx_header") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "GARCIA FUTURE IS NOW • EXCHANGE & AGENT OS",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Connected Coinbase & Base 8453 Agent Platform",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onConnectWallet) { Text("Wallet") }
                                OutlinedButton(onClick = { onSelectMarketPair("ETH-USD") }) { Text(state.selectedMarketPair) }
                                OutlinedButton(onClick = { onOpenUrl("https://basescan.org") }) { Text("BaseScan") }
                            }
                        }
                    }
                }

                item(key = "gx_tabs") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        GarciaExchangeTab.entries.forEach { tab ->
                            FilterChip(
                                selected = state.activeTab == tab,
                                onClick = { onSelectTab(tab) },
                                label = { Text(tab.title) },
                                modifier = Modifier.testTag("gx_tab_${tab.name.lowercase(Locale.US)}"),
                            )
                        }
                    }
                }

                item(key = "gx_tab_body") {
                    when (state.activeTab) {
                        GarciaExchangeTab.LIVE_ASSETS_SWAP -> GarciaLiveAssetsAndSwapModule(
                            state = state,
                            onSyncLiveAssets = onSyncLiveAssets,
                            onStageBaseSwap = onStageBaseSwap,
                            onEditOrder = onEditOrder,
                            onCancelOrder = onCancelOrder,
                            onSignSwapInWallet = onSignSwapInWallet,
                            onVerifySwapOnBase = onVerifySwapOnBase,
                            onCopyText = onCopyText,
                        )
                        GarciaExchangeTab.TRADING_AGENT_EXEC -> GarciaTradingAgentModule(
                            state = state,
                            onRunTradingAgent = onRunTradingAgent,
                            onToggleAutoStop = onToggleAutoStop,
                            onSendAgentComms = onSendAgentComms,
                        )
                        GarciaExchangeTab.AGENT_DEV_SKILLS -> GarciaAgentDevAndSkillsModule(
                            state = state,
                            onCreateAndTestAgent = onCreateAndTestAgent,
                            onTestAgent = onTestAgent,
                            onExecuteSkill = onExecuteSkill,
                        )
                        GarciaExchangeTab.CDP_TOOLS_APP_BUILDER -> GarciaCdpToolsAndAppBuilderModule(
                            state = state,
                            onBuildAppTool = onBuildAppTool,
                            onToggleToolPublished = onToggleToolPublished,
                            onRunBuiltTool = onRunBuiltTool,
                            onOpenCoinbaseControl = onOpenCoinbaseControl,
                            onOpenNexusToolbox = onOpenNexusToolbox,
                        )
                    }
                }
            }
        }
    }
}
