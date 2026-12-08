package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AnikaSeedData
import com.example.nexus.CoinbaseControlCenterEngine
import com.example.nexus.CoinbaseControlUiState
import com.example.nexus.StagedWalletTxPreview
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.LeonardGarciaRegistry
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountMarketsTabSection(
    state: CoinbaseControlUiState,
    onRefreshMarkets: (String) -> Unit,
    onProbeAccountPortfolio: (String?) -> Unit,
    onStageOrderPreview: (pair: String, side: String, baseAmount: String, tokenOptional: String?) -> Unit,
    onStageUsdUsdcConversion: (amountUsd: String, usdToUsdc: Boolean) -> Unit,
    onStageInternalTransfer: (asset: String, amount: String, fromPortfolio: String, toPortfolio: String) -> Unit,
    onCancelOrder: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var pairsInput by remember { mutableStateOf("ETH-USD,ETH-USDC,BTC-USD,SOL-USD,USDC-USD") }
    var bearerTokenInput by remember { mutableStateOf("") }
    var orderPairInput by remember { mutableStateOf("ETH-USD") }
    var orderSide by remember { mutableStateOf("BUY") }
    var orderAmountInput by remember { mutableStateOf("0.02") }
    var conversionAmountInput by remember { mutableStateOf("50.0") }
    var transferAssetInput by remember { mutableStateOf("USDC") }
    var transferAmountInput by remember { mutableStateOf("25.0") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("cb_account_portfolio_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("1. COINBASE ACCOUNT CONNECTOR (HOSTED MCP / OAUTH)", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                Text(
                    text = "Strict auth isolation: Coinbase Account bearer/CDP OAuth tokens never access Coinbase Wallet self-custody keys. Hosted balances are never fabricated.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = bearerTokenInput,
                    onValueChange = { bearerTokenInput = it },
                    label = { Text("Optional In-Session Coinbase OAuth/CDP Bearer Token") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("cb_account_token_input"),
                )
                Button(
                    onClick = { onProbeAccountPortfolio(bearerTokenInput.ifBlank { null }) },
                    enabled = !state.isLoadingMarkets,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_probe_portfolio_btn"),
                ) {
                    Text(if (state.isLoadingMarkets) "Probing Account..." else "Check Coinbase Account Portfolio")
                }
                state.accountPortfolio?.let { snap ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth().testTag("cb_portfolio_status_box"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Status: ${snap.authStatus}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            Text(snap.rawMessage, style = MaterialTheme.typography.bodySmall)
                            snap.accountRows.forEach { row ->
                                Text("• $row", style = MaterialTheme.typography.bodySmall, color = brand.emerald)
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().testTag("cb_markets_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CRYPTO MARKET DATA & TRADING PAIRS", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                OutlinedTextField(
                    value = pairsInput,
                    onValueChange = { pairsInput = it },
                    label = { Text("Trading Pairs (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onRefreshMarkets(pairsInput) },
                    enabled = !state.isLoadingMarkets,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_sync_markets_btn"),
                ) {
                    Text(if (state.isLoadingMarkets) "Syncing Markets..." else "Sync Live Coinbase Quotes")
                }
                state.marketQuotes.forEach { q ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(q.pair, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        val deltaStr = q.change24hPercent?.let {
                            String.format(Locale.US, " (%+.2f%%)", it)
                        }.orEmpty()
                        Text(
                            text = String.format(Locale.US, "$%,.2f%s", q.spotUsd, deltaStr),
                            style = MaterialTheme.typography.bodyMedium,
                            color = brand.emerald,
                        )
                    }
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().testTag("cb_order_preview_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ORDER PREVIEW, USD/USDC & TRANSFERS", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = orderPairInput,
                        onValueChange = { orderPairInput = it },
                        label = { Text("Pair") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = orderAmountInput,
                        onValueChange = { orderAmountInput = it },
                        label = { Text("Base Qty") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = orderSide == "BUY",
                        onClick = { orderSide = "BUY" },
                        label = { Text("BUY") },
                    )
                    FilterChip(
                        selected = orderSide == "SELL",
                        onClick = { orderSide = "SELL" },
                        label = { Text("SELL") },
                    )
                    Button(
                        onClick = { onStageOrderPreview(orderPairInput, orderSide, orderAmountInput, bearerTokenInput.ifBlank { null }) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_stage_order_btn"),
                    ) {
                        Text("Stage Order Preview")
                    }
                }

                HorizontalDivider()

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = conversionAmountInput,
                        onValueChange = { conversionAmountInput = it },
                        label = { Text("USD/USDC Amount") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = { onStageUsdUsdcConversion(conversionAmountInput, true) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_convert_usdc_btn"),
                    ) {
                        Text("USD -> USDC")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = transferAssetInput,
                        onValueChange = { transferAssetInput = it },
                        label = { Text("Asset") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f),
                    )
                    OutlinedTextField(
                        value = transferAmountInput,
                        onValueChange = { transferAmountInput = it },
                        label = { Text("Qty") },
                        singleLine = true,
                        modifier = Modifier.weight(0.9f),
                    )
                    OutlinedButton(
                        onClick = { onStageInternalTransfer(transferAssetInput, transferAmountInput, "Primary", "Anika Treasury") },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_internal_transfer_btn"),
                    ) {
                        Text("Transfer")
                    }
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().testTag("cb_order_history_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ACCOUNT ORDER & CONVERSION HISTORY (${state.accountOrders.size})", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                state.accountOrders.forEach { ord ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${ord.side} ${ord.productPair} • ${ord.amountLabel}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(ord.status, style = MaterialTheme.typography.labelSmall, color = brand.amber)
                            }
                            Text(ord.authBoundaryNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (ord.status != "CANCELLED") {
                                OutlinedButton(
                                    onClick = { onCancelOrder(ord.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cancel_order_${ord.id}"),
                                ) {
                                    Text("Cancel Preview")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletRegistryTabSection(
    state: CoinbaseControlUiState,
    onConnectWallet: () -> Unit,
    onDisconnectWallet: () -> Unit,
    onSwitchToBase: () -> Unit,
    onSyncBaseBalances: (String) -> Unit,
    onLinkBaseAsset: (symbol: String, name: String, standard: String, contract: String, owner: String, division: String, project: String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var addressInput by remember(state.connectedWalletAddress) {
        mutableStateOf(state.connectedWalletAddress ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS)
    }
    var linkSymbol by remember { mutableStateOf("WETH") }
    var linkName by remember { mutableStateOf("Wrapped Ether (Base)") }
    var linkContract by remember { mutableStateOf(CoinbaseControlCenterEngine.BASE_WETH_ADDRESS) }
    var linkDivision by remember { mutableStateOf("ANIKA Finance & Treasury") }
    var linkProject by remember { mutableStateOf("Base Liquidity Pool Reserve") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().testTag("cb_wallet_manager_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("2. COINBASE WALLET MANAGER (SELF-CUSTODY BASE 8453)", style = MaterialTheme.typography.labelMedium, color = brand.emerald)
                Text(
                    text = "Self-custody status: ${if (!state.connectedWalletAddress.isNullOrBlank()) "Connected (${state.connectedWalletAddress})" else "Disconnected • Monitoring Treasury"} | Chain ID: ${state.connectedWalletChainId}",
                    style = MaterialTheme.typography.bodySmall,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = onConnectWallet,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_connect_wallet_btn"),
                    ) {
                        Text(if (state.connectedWalletAddress.isNullOrBlank()) "Connect Coinbase Wallet" else "Reconnect Wallet")
                    }
                    if (!state.connectedWalletAddress.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = onDisconnectWallet,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text("Disconnect")
                        }
                    }
                    OutlinedButton(
                        onClick = onSwitchToBase,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_switch_base_btn"),
                    ) {
                        Text("Switch to Base (8453)")
                    }
                }
                OutlinedTextField(
                    value = addressInput,
                    onValueChange = { addressInput = it },
                    label = { Text("Base Wallet Address to Verify & Sync") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onSyncBaseBalances(addressInput) },
                    enabled = !state.isSyncingWallet,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_sync_wallet_balances_btn"),
                ) {
                    Text(if (state.isSyncingWallet) "Syncing Base RPC..." else "Verify Address & Sync ETH / USDC / \$ANIKA")
                }
                state.walletTelemetry?.let { tel ->
                    Text(
                        text = "Live Base RPC (${tel.rpcEndpoint}): ${tel.ethBalanceFormatted} • Nonce ${tel.txCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.cyan,
                    )
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().testTag("cb_base_asset_registry_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("BASE ASSET REGISTRY (${state.baseAssetLinks.size})", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                state.baseAssetLinks.forEach { link ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${link.assetSymbol} • ${link.assetName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(link.verificationStatus, style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                            }
                            Text("Balance: ${link.balanceLabel} | Std: ${link.standard}", style = MaterialTheme.typography.bodySmall)
                            Text("Linked to: ${link.linkedDivision} — ${link.linkedProjectOrIpTitle}", style = MaterialTheme.typography.bodySmall, color = brand.amber)
                        }
                    }
                }
                HorizontalDivider()
                Text("Link Base Contract to ANIKA Project / IP", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = linkSymbol, onValueChange = { linkSymbol = it }, label = { Text("Symbol") }, singleLine = true, modifier = Modifier.weight(0.7f))
                    OutlinedTextField(value = linkName, onValueChange = { linkName = it }, label = { Text("Asset Name") }, singleLine = true, modifier = Modifier.weight(1.3f))
                }
                OutlinedTextField(value = linkContract, onValueChange = { linkContract = it }, label = { Text("Contract 0x Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = linkDivision, onValueChange = { linkDivision = it }, label = { Text("Division") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = linkProject, onValueChange = { linkProject = it }, label = { Text("IP / Project") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = { onLinkBaseAsset(linkSymbol, linkName, "ERC-20", linkContract, addressInput, linkDivision, linkProject) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_link_asset_btn"),
                ) {
                    Text("Link Asset in Base Registry")
                }
            }
        }
    }
}

@Composable
fun NftMarketplaceTabSection(
    state: CoinbaseControlUiState,
    onOpenNftStudio: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth().testTag("cb_nft_marketplace_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("3 & 4. NFT STUDIO & MARKETPLACE GATEWAY", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                Text(
                    text = "Integrated with ANIKA AI NFT Agent Suite & Command Center: ERC-721/1155 Base minting, Music NFTs, OpenSea, Magic Eden, Rarible adapter, and GitHub App PR agents.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = "Active Connectors: ${state.nftConnectors.size} | Marketplace Profiles: ${state.marketplaceConnectors.size} | Listings: ${state.marketplaceListings.size} | Audit Records: ${state.nftAuditCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.emerald,
                )
                Button(
                    onClick = onOpenNftStudio,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_open_nft_studio_btn"),
                ) {
                    Text("Open NFT Studio & Marketplace Command Center")
                }
                HorizontalDivider()
                state.marketplaceConnectors.forEach { mp ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${mp.displayName} (${mp.adapterStatus})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(mp.lastDiscoverySummary.take(44), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaymentsContractsTabSection(
    state: CoinbaseControlUiState,
    onCreateInvoice: (title: String, assetSymbol: String, amount: String, recipient: String) -> Unit,
    onPayInvoiceInWallet: (String) -> Unit,
    onAnalyzeInvoiceWithAi: (String) -> Unit,
    onReconcileInvoiceTx: (invoiceId: String?, txHash: String) -> Unit,
    onInspectContract: (contract: String, owner: String, standard: String) -> Unit,
    onBuildTxPreview: (label: String, toAddr: String, ethValue: String, calldataHex: String, estUsd: Double) -> Unit,
    onCopyText: (String, String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    var invTitle by remember { mutableStateOf("ANIKA Catalog Royalty Settlement") }
    var invAsset by remember { mutableStateOf("USDC") }
    var invAmount by remember { mutableStateOf("25.0") }
    var invRecipient by remember { mutableStateOf(LeonardGarciaRegistry.VALIDATOR_ADDRESS) }
    var verifyTxHash by remember { mutableStateOf("") }

    var contractAddr by remember { mutableStateOf(CoinbaseControlCenterEngine.BASE_USDC_ADDRESS) }
    var contractStd by remember { mutableStateOf("ERC20") }
    var txLabel by remember { mutableStateOf("ERC-20 Approve / Transfer Preview") }
    var txValueEth by remember { mutableStateOf("0.0") }
    var txCalldata by remember { mutableStateOf("0x") }
    var txEstUsd by remember { mutableStateOf("25.0") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().testTag("cb_payment_engine_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("5. BASE PAYMENT ENGINE (USDC / ETH / \$ANIKA)", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                OutlinedTextField(value = invTitle, onValueChange = { invTitle = it }, label = { Text("Invoice Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("USDC", "ETH", "\$ANIKA").forEach { sym ->
                        FilterChip(selected = invAsset == sym, onClick = { invAsset = sym }, label = { Text(sym) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = invAmount, onValueChange = { invAmount = it }, label = { Text("Amount") }, singleLine = true, modifier = Modifier.weight(0.8f))
                    OutlinedTextField(value = invRecipient, onValueChange = { invRecipient = it }, label = { Text("Recipient 0x") }, singleLine = true, modifier = Modifier.weight(1.4f))
                }
                Button(
                    onClick = { onCreateInvoice(invTitle, invAsset, invAmount, invRecipient) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_create_invoice_btn"),
                ) {
                    Text("Create EIP-681 Base Invoice")
                }

                state.paymentInvoices.forEach { inv ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${inv.title} (${inv.amountDecimal} ${inv.assetSymbol})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(inv.status, style = MaterialTheme.typography.labelSmall, color = brand.amber)
                            }
                            Text("EIP-681: ${inv.eip681Uri.take(64)}...", style = MaterialTheme.typography.bodySmall)
                            inv.txHash?.let { hash ->
                                Text("Tx: $hash ${inv.verifiedBlockNumber?.let { b -> "(Block $b)" }.orEmpty()}", style = MaterialTheme.typography.labelSmall, color = brand.emerald)
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(onClick = { onCopyText("EIP-681 URI", inv.eip681Uri) }, modifier = Modifier.minimumInteractiveComponentSize()) { Text("Copy URI") }
                                OutlinedButton(onClick = { onAnalyzeInvoiceWithAi(inv.id) }, modifier = Modifier.minimumInteractiveComponentSize().testTag("ai_review_${inv.id}")) { Text("AI Analyst") }
                                Button(onClick = { onPayInvoiceInWallet(inv.id) }, modifier = Modifier.minimumInteractiveComponentSize().testTag("pay_inv_${inv.id}")) { Text("Pay in Wallet") }
                            }
                        }
                    }
                }

                HorizontalDivider()
                OutlinedTextField(
                    value = verifyTxHash,
                    onValueChange = { verifyTxHash = it },
                    label = { Text("Reconcile Base Mainnet Tx Hash (0x...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onReconcileInvoiceTx(state.paymentInvoices.firstOrNull()?.id, verifyTxHash) },
                    enabled = !state.isVerifyingTx,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_verify_tx_btn"),
                ) {
                    Text(if (state.isVerifyingTx) "Checking Base RPC..." else "Verify Tx Receipt on Base Mainnet")
                }
                state.verifiedTxResult?.let { res ->
                    Text("Receipt ${res.txHash.take(12)}...: ${res.statusLabel} (Block=${res.blockNumber ?: "pending"})", style = MaterialTheme.typography.bodySmall, color = brand.emerald)
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().testTag("cb_contract_workbench_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("6. SMART CONTRACT WORKBENCH (BASE 8453)", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    FilterChip(selected = contractAddr.equals(CoinbaseControlCenterEngine.BASE_USDC_ADDRESS, true), onClick = { contractAddr = CoinbaseControlCenterEngine.BASE_USDC_ADDRESS; contractStd = "ERC20" }, label = { Text("Base USDC") })
                    FilterChip(selected = contractAddr.equals(CoinbaseControlCenterEngine.BASE_WETH_ADDRESS, true), onClick = { contractAddr = CoinbaseControlCenterEngine.BASE_WETH_ADDRESS; contractStd = "ERC20" }, label = { Text("WETH") })
                    FilterChip(selected = contractAddr.equals(AnikaSeedData.ANIKA_TOKEN_ADDRESS, true), onClick = { contractAddr = AnikaSeedData.ANIKA_TOKEN_ADDRESS; contractStd = "ERC20" }, label = { Text("\$ANIKA") })
                }
                OutlinedTextField(value = contractAddr, onValueChange = { contractAddr = it }, label = { Text("Base Contract Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { onInspectContract(contractAddr, state.connectedWalletAddress ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS, contractStd) },
                    enabled = !state.isVerifyingTx,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_inspect_contract_btn"),
                ) {
                    Text("Inspect Bytecode & Live Balance")
                }
                state.inspectedContract?.let { chk ->
                    Text(
                        text = "Bytecode Deployed: ${chk.contractHasBytecode} | Raw Balance: ${chk.balanceRaw} | RPC: ${chk.rpcEndpoint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = brand.emerald,
                    )
                }
                HorizontalDivider()
                OutlinedTextField(value = txLabel, onValueChange = { txLabel = it }, label = { Text("Transaction Action Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = txValueEth, onValueChange = { txValueEth = it }, label = { Text("ETH Value") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = txEstUsd, onValueChange = { txEstUsd = it }, label = { Text("Est. USD") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = txCalldata, onValueChange = { txCalldata = it }, label = { Text("Calldata Hex (0x...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { onBuildTxPreview(txLabel, contractAddr, txValueEth, txCalldata, txEstUsd.toDoubleOrNull() ?: 0.0) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_build_tx_preview_btn"),
                ) {
                    Text("Build Unsigned Tx Preview (Human Approval Required)")
                }
            }
        }
    }
}

@Composable
fun AiSecurityTabSection(
    state: CoinbaseControlUiState,
    onRunAiTxAnalysis: () -> Unit,
    onRunAiPortfolioAnalysis: () -> Unit,
    onSignStagedTx: (StagedWalletTxPreview) -> Unit,
    onUpdatePolicy: (maxTxUsd: Double, dailyLimitUsd: Double, enforceAllowlist: Boolean) -> Unit,
    onAddAllowedDestination: (address: String, label: String, category: String) -> Unit,
    onToggleAllowedDestination: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val policy = state.securityPolicy
    var maxTxInput by remember(policy?.maxTxUsd) { mutableStateOf((policy?.maxTxUsd ?: 250.0).toString()) }
    var dailyLimitInput by remember(policy?.dailySpendLimitUsd) { mutableStateOf((policy?.dailySpendLimitUsd ?: 1000.0).toString()) }
    var enforceAllowlist by remember(policy?.enforceAllowlist) { mutableStateOf(policy?.enforceAllowlist ?: true) }
    var destAddrInput by remember { mutableStateOf("") }
    var destLabelInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().testTag("cb_ai_analyst_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("7. ANIKA AI TRANSACTION ANALYST & VALUATION", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                state.stagedTxPreview?.let { txp ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Staged Tx: ${txp.label}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Text("To: ${txp.toAddress} | Chain: ${txp.chainId} | Value: ${txp.valueEthDecimal} ETH (~$${String.format(Locale.US, "%.2f", txp.estimatedUsd)})", style = MaterialTheme.typography.bodySmall)
                            Text("Allowlisted: ${txp.isAllowlisted} | ${txp.policyVerdict}", style = MaterialTheme.typography.labelSmall, color = brand.amber)
                        }
                    }
                } ?: Text(
                    text = "Stage an invoice or contract call in Payments & Contracts to inspect fees, destination risk, and effects before signing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onRunAiTxAnalysis,
                        enabled = !state.isAnalyzingAi && state.stagedTxPreview != null,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cb_run_ai_tx_analyst_btn"),
                    ) {
                        Text(if (state.isAnalyzingAi) "Analyzing..." else "Analyze Staged Tx")
                    }
                    OutlinedButton(
                        onClick = onRunAiPortfolioAnalysis,
                        enabled = !state.isAnalyzingAi,
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("cb_run_ai_portfolio_btn"),
                    ) {
                        Text("AI Portfolio & IP")
                    }
                }

                state.aiTxAnalysis?.let { rep ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth().testTag("cb_ai_tx_report_box"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Risk: ${rep.riskLevel} • ${rep.modelUsed} • Human Approval Mandatory", style = MaterialTheme.typography.labelMedium, color = brand.amber)
                            Text(rep.summary, style = MaterialTheme.typography.bodySmall)
                            Text("Gas/Fee: ${rep.estimatedFeeAssessment}", style = MaterialTheme.typography.bodySmall)
                            Text("Network: ${rep.networkCheck}", style = MaterialTheme.typography.bodySmall)
                            Text("Destination Risk: ${rep.destinationRisk}", style = MaterialTheme.typography.bodySmall)
                            rep.transactionEffects.forEach { eff ->
                                Text("• $eff", style = MaterialTheme.typography.bodySmall, color = brand.emerald)
                            }
                        }
                    }
                }

                state.stagedTxPreview?.let { txp ->
                    Button(
                        onClick = { onSignStagedTx(txp) },
                        colors = ButtonDefaults.buttonColors(containerColor = brand.emerald),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("cb_sign_staged_tx_btn"),
                    ) {
                        Text("Approve & Sign in Coinbase Wallet (Human Gate)")
                    }
                }

                state.aiPortfolioReport?.let { port ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth().testTag("cb_ai_portfolio_report_box"),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("INDICATIVE PORTFOLIO & IP ANALYSIS (${port.modelUsed})", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                            Text(port.executiveSummary, style = MaterialTheme.typography.bodySmall)
                            port.portfolioSignals.forEach { s -> Text("• $s", style = MaterialTheme.typography.bodySmall) }
                            port.ipSynergyNotes.forEach { n -> Text("• IP: $n", style = MaterialTheme.typography.bodySmall, color = brand.emerald) }
                            Text(port.disclaimerNote, style = MaterialTheme.typography.labelSmall, color = brand.amber)
                        }
                    }
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().testTag("cb_security_audit_card"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("8. AGENTKIT GUARDRAILS, ALLOWLIST & AUDIT CENTER", style = MaterialTheme.typography.labelMedium, color = brand.amber)
                Text(
                    text = "Non-bypassable invariants: Human Approval = LOCKED ON • Account/Wallet Auth = ISOLATED • Private Keys Stored = ZERO",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.emerald,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = maxTxInput, onValueChange = { maxTxInput = it }, label = { Text("Max Tx USD") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = dailyLimitInput, onValueChange = { dailyLimitInput = it }, label = { Text("Daily Cap USD") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Enforce Destination Allowlist", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enforceAllowlist, onCheckedChange = { enforceAllowlist = it })
                }
                Button(
                    onClick = { onUpdatePolicy(maxTxInput.toDoubleOrNull() ?: 250.0, dailyLimitInput.toDoubleOrNull() ?: 1000.0, enforceAllowlist) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_save_policy_btn"),
                ) {
                    Text("Save AgentKit Guardrails")
                }

                HorizontalDivider()
                Text("Destination Allowlist (${state.allowedDestinations.size})", style = MaterialTheme.typography.labelMedium)
                state.allowedDestinations.forEach { dest ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dest.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("${dest.address.take(14)}... • ${dest.category}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = dest.isAllowed, onCheckedChange = { onToggleAllowedDestination(dest.id) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = destLabelInput, onValueChange = { destLabelInput = it }, label = { Text("Label") }, singleLine = true, modifier = Modifier.weight(0.9f))
                    OutlinedTextField(value = destAddrInput, onValueChange = { destAddrInput = it }, label = { Text("0x Address") }, singleLine = true, modifier = Modifier.weight(1.2f))
                }
                OutlinedButton(
                    onClick = { onAddAllowedDestination(destAddrInput, destLabelInput, "CONTRACT"); destAddrInput = ""; destLabelInput = "" },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("cb_add_allowlist_btn"),
                ) {
                    Text("Add Allowlisted Base Address")
                }

                HorizontalDivider()
                Text("Audit Ledger (${state.auditEvents.size})", style = MaterialTheme.typography.labelMedium, color = brand.cyan)
                state.auditEvents.take(12).forEach { ev ->
                    Text(
                        text = "[${ev.sourceLayer}] ${ev.actionType} (${ev.status}) • ${ev.detailSummary}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
