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
import com.example.nexus.CoinbaseControlTab
import com.example.nexus.CoinbaseControlUiState
import com.example.nexus.StagedWalletTxPreview
import com.example.ui.theme.LocalAnikaBrandColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoinbaseControlCenterScreen(
    state: CoinbaseControlUiState,
    onSelectTab: (CoinbaseControlTab) -> Unit,
    onRefreshMarkets: (String) -> Unit,
    onProbeAccountPortfolio: (String?) -> Unit,
    onStageOrderPreview: (pair: String, side: String, baseAmount: String, tokenOptional: String?) -> Unit,
    onStageUsdUsdcConversion: (amountUsd: String, usdToUsdc: Boolean) -> Unit,
    onStageInternalTransfer: (asset: String, amount: String, fromPortfolio: String, toPortfolio: String) -> Unit,
    onCancelOrder: (String) -> Unit,
    onConnectWallet: () -> Unit,
    onDisconnectWallet: () -> Unit,
    onSwitchToBase: () -> Unit,
    onSyncBaseBalances: (String) -> Unit,
    onLinkBaseAsset: (symbol: String, name: String, standard: String, contract: String, owner: String, division: String, project: String) -> Unit,
    onOpenNftStudio: () -> Unit,
    onCreateInvoice: (title: String, assetSymbol: String, amount: String, recipient: String) -> Unit,
    onPayInvoiceInWallet: (String) -> Unit,
    onAnalyzeInvoiceWithAi: (String) -> Unit,
    onReconcileInvoiceTx: (invoiceId: String?, txHash: String) -> Unit,
    onInspectContract: (contract: String, owner: String, standard: String) -> Unit,
    onBuildTxPreview: (label: String, toAddr: String, ethValue: String, calldataHex: String, estUsd: Double) -> Unit,
    onRunAiTxAnalysis: () -> Unit,
    onRunAiPortfolioAnalysis: () -> Unit,
    onSignStagedTx: (StagedWalletTxPreview) -> Unit,
    onUpdatePolicy: (maxTxUsd: Double, dailyLimitUsd: Double, enforceAllowlist: Boolean) -> Unit,
    onAddAllowedDestination: (address: String, label: String, category: String) -> Unit,
    onToggleAllowedDestination: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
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
            .testTag("coinbase_control_center_screen"),
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .align(Alignment.TopCenter)
                    .testTag("cb_control_lazy_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "hero_header") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "ANIKA DESIGN INTELLIGENCE • BASE MAINNET (8453)",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                            )
                            Text(
                                text = "ANIKA Coinbase Control Center",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Dual Integration Layer: Coinbase Account (Hosted MCP/OAuth) strictly separated from Coinbase Wallet Self-Custody (org.toshi). Human approval & AgentKit spend caps cannot be bypassed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val cap = state.securityPolicy?.maxTxUsd ?: 250.0
                            val daily = state.securityPolicy?.dailySpendLimitUsd ?: 1000.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (!state.connectedWalletAddress.isNullOrBlank()) {
                                        "Wallet: ${state.connectedWalletAddress.take(8)}…${state.connectedWalletAddress.takeLast(4)}"
                                    } else {
                                        "Wallet: Treasury Monitor Mode"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.emerald,
                                )
                                Text(
                                    text = String.format(Locale.US, "AgentKit Cap: $%.0f/tx • $%.0f/day", cap, daily),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.amber,
                                )
                            }
                        }
                    }
                }

                item(key = "tab_bar") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth().testTag("cb_control_tabs"),
                    ) {
                        CoinbaseControlTab.entries.forEach { tab ->
                            FilterChip(
                                selected = state.activeTab == tab,
                                onClick = { onSelectTab(tab) },
                                label = { Text(tab.title) },
                                modifier = Modifier.testTag("cb_tab_${tab.name.lowercase(Locale.US)}"),
                            )
                        }
                    }
                }

                item(key = "active_tab_content") {
                    when (state.activeTab) {
                        CoinbaseControlTab.ACCOUNT_MARKETS -> AccountMarketsTabSection(
                            state = state,
                            onRefreshMarkets = onRefreshMarkets,
                            onProbeAccountPortfolio = onProbeAccountPortfolio,
                            onStageOrderPreview = onStageOrderPreview,
                            onStageUsdUsdcConversion = onStageUsdUsdcConversion,
                            onStageInternalTransfer = onStageInternalTransfer,
                            onCancelOrder = onCancelOrder,
                        )
                        CoinbaseControlTab.WALLET_REGISTRY -> WalletRegistryTabSection(
                            state = state,
                            onConnectWallet = onConnectWallet,
                            onDisconnectWallet = onDisconnectWallet,
                            onSwitchToBase = onSwitchToBase,
                            onSyncBaseBalances = onSyncBaseBalances,
                            onLinkBaseAsset = onLinkBaseAsset,
                        )
                        CoinbaseControlTab.NFT_MARKETPLACES -> NftMarketplaceTabSection(
                            state = state,
                            onOpenNftStudio = onOpenNftStudio,
                        )
                        CoinbaseControlTab.PAYMENTS_CONTRACTS -> PaymentsContractsTabSection(
                            state = state,
                            onCreateInvoice = onCreateInvoice,
                            onPayInvoiceInWallet = onPayInvoiceInWallet,
                            onAnalyzeInvoiceWithAi = onAnalyzeInvoiceWithAi,
                            onReconcileInvoiceTx = onReconcileInvoiceTx,
                            onInspectContract = onInspectContract,
                            onBuildTxPreview = onBuildTxPreview,
                            onCopyText = onCopyText,
                        )
                        CoinbaseControlTab.AI_SECURITY -> AiSecurityTabSection(
                            state = state,
                            onRunAiTxAnalysis = onRunAiTxAnalysis,
                            onRunAiPortfolioAnalysis = onRunAiPortfolioAnalysis,
                            onSignStagedTx = onSignStagedTx,
                            onUpdatePolicy = onUpdatePolicy,
                            onAddAllowedDestination = onAddAllowedDestination,
                            onToggleAllowedDestination = onToggleAllowedDestination,
                        )
                    }
                }
            }
        }
    }
}
