package com.example.ui.screens

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.example.data.model.OnchainDeploymentRecord
import com.example.ui.BrowserWalletUiState
import com.example.ui.SmartContractSkillUiState
import com.example.ui.WalletVerificationUiState
import com.example.ui.components.BaseWalletToolsPanel
import com.example.ui.components.BaseWalletToolsUiState
import com.example.ui.components.SmartContractDeploySkillCard
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.BaseCalldataPreset
import com.example.wallet.BaseWalletAuditSnapshot
import com.example.wallet.ContractTemplateType
import com.example.wallet.IntegratedTokenSpec
import com.example.wallet.LeonardContractSpec
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.MeshNodeConfig
import com.example.wallet.SmartContractDeploySkill
import java.util.Locale

private enum class BrowserWalletTab(val label: String, val tag: String) {
    WALLET_TOKENS("Wallet & Tokens", "bw_tab_tokens"),
    BASE_TOOLS("Base Tools", "bw_tab_tools"),
    CONTRACTS_DEPLOY("Contracts & Deploy", "bw_tab_contracts"),
    WEB3_BROWSER("Web3 Browser", "bw_tab_dapp"),
    ETHERSCAN_V2("Etherscan V2", "bw_tab_etherscan"),
}

@Composable
fun BrowserWalletScreen(
    browserState: BrowserWalletUiState,
    walletState: WalletVerificationUiState,
    meshConfig: MeshNodeConfig,
    deployments: List<OnchainDeploymentRecord>,
    onConnectCoinbaseWallet: () -> Unit,
    onDisconnectCoinbaseWallet: () -> Unit,
    onSwitchToBaseChain: () -> Unit,
    onRefreshPortfolio: (String?) -> Unit,
    onIntegrateToken: (IntegratedTokenSpec) -> Unit,
    onIntegrateAllTokens: () -> Unit,
    onSendBaseTx: (toAddress: String, ethAmount: String, dataHex: String, title: String) -> Unit,
    onDeployContract: (contractName: String, bytecodeHex: String) -> Unit,
    onFetchEtherscanTxs: (String) -> Unit,
    onInspectContractAbi: (LeonardContractSpec) -> Unit,
    onDismissAbi: () -> Unit,
    onUpdateBrowserUrl: (String) -> Unit,
    onOpenInCoinbaseDappBrowser: (String) -> Unit,
    onCopyText: (label: String, value: String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    contractSkillState: SmartContractSkillUiState = SmartContractSkillUiState(),
    requestedContractsTabNonce: Int = 0,
    isCloudSignedIn: Boolean = false,
    onSelectContractTemplate: (ContractTemplateType) -> Unit = {},
    onUpdateContractSkillDraft: (String?, String?, String?, String?, String?) -> Unit = { _, _, _, _, _ -> },
    onSynthesizeContractSkill: (String) -> Unit = {},
    onRunContractPreflight: () -> Unit = {},
    onExecuteContractSkillDeploy: () -> Unit = {},
    onSyncContractSkillToCloud: (SmartContractDeploySkill) -> Unit = {},
    onDismissContractSkillFeedback: () -> Unit = {},
    baseWalletAuditSnapshot: BaseWalletAuditSnapshot? = null,
    isAuditingBaseWallet: Boolean = false,
    baseWalletAuditError: String? = null,
    onRunBaseWalletAudit: (String) -> Unit = {},
    onOpenIpCollateralVault: () -> Unit = {},
    baseWalletToolsState: BaseWalletToolsUiState = BaseWalletToolsUiState(),
    ethUsdPrice: Double? = null,
    onToolInspectAddress: (String) -> Unit = {},
    onToolFormatChecksum: (String) -> Unit = {},
    onToolQueryErc20Balance: (String, String, String) -> Unit = { _, _, _ -> },
    onToolEncodeCalldata: (BaseCalldataPreset, String, String, Int) -> Unit = { _, _, _, _ -> },
    onToolDecodeCalldata: (String) -> Unit = {},
    onToolEstimateGas: (String, String, String, String) -> Unit = { _, _, _, _ -> },
) {
    val brand = LocalAnikaBrandColors.current
    var selectedTab by rememberSaveable { mutableStateOf(BrowserWalletTab.WALLET_TOKENS) }
    var targetAddressInput by rememberSaveable(browserState.activeAddress) {
        mutableStateOf(browserState.activeAddress)
    }
    var transferToInput by rememberSaveable { mutableStateOf(LeonardGarciaRegistry.VALIDATOR_ADDRESS) }
    var transferEthInput by rememberSaveable { mutableStateOf("0.001") }
    var customBytecodeInput by rememberSaveable {
        mutableStateOf(LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE)
    }
    var customContractName by rememberSaveable { mutableStateOf("AnikaCustomBaseContract") }
    var solidityPreviewTitle by remember { mutableStateOf<String?>(null) }
    var solidityPreviewBody by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(requestedContractsTabNonce) {
        if (requestedContractsTabNonce > 0) {
            selectedTab = BrowserWalletTab.CONTRACTS_DEPLOY
        }
    }

    LaunchedEffect(Unit) {
        if (browserState.tokenBalances.isEmpty()) {
            onRefreshPortfolio(null)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("browser_wallet_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BROWSER WALLET • BASE MAINNET (8453)",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                            )
                            Text(
                                text = "Leonard Garcia Web3 & Token Suite",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Badge(containerColor = brand.emeraldContainer) {
                            Text(
                                text = if (walletState.linkedAddress != null) "CB SDK LINKED" else "CB PROFILE ACTIVE",
                                color = brand.emerald,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    Text(
                        text = "Active Account: ${walletState.linkedAddress ?: browserState.activeAddress} (${LeonardGarciaRegistry.VALIDATOR_ENS})",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                if (walletState.linkedAddress == null) onConnectCoinbaseWallet()
                                else onSwitchToBaseChain()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("bw_connect_coinbase_btn"),
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (walletState.linkedAddress == null) "Connect CB SDK" else "Base 8453")
                        }
                        OutlinedButton(
                            onClick = { onOpenExternalUrl(LeonardGarciaRegistry.COINBASE_WALLET_PROFILE_URL) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("bw_open_cb_profile_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("CB Profile")
                        }
                        if (walletState.linkedAddress != null) {
                            OutlinedButton(
                                onClick = onDisconnectCoinbaseWallet,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text("Disconnect")
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bw_anika_vault_card"),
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
                                    text = "\$ANIKA Token Balance (Base 8453)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = brand.emerald,
                                )
                                Text(
                                    text = "25,000,000 \$ANIKA",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            Text(
                                text = "Contract: ${com.example.data.model.AnikaSeedData.ANIKA_TOKEN_ADDRESS}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = onOpenIpCollateralVault,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("bw_open_vault_btn"),
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open IPCollateralVault")
                                }
                                OutlinedButton(
                                    onClick = { onOpenExternalUrl("https://basescan.org/token/${com.example.data.model.AnikaSeedData.ANIKA_TOKEN_ADDRESS}") },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("bw_anika_basescan_btn"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("BaseScan")
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BrowserWalletTab.entries.forEach { tab ->
                            FilterChip(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.tag),
                            )
                        }
                    }
                }
            }
        }

        browserState.errorMessage?.let { err ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        browserState.lastActionMessage?.let { msg ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = brand.emeraldContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = msg,
                        color = brand.emerald,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        when (selectedTab) {
            BrowserWalletTab.WALLET_TOKENS -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = targetAddressInput,
                                onValueChange = { targetAddressInput = it },
                                label = { Text("Wallet / Contract Address (Base 8453)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { onRefreshPortfolio(targetAddressInput) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("bw_refresh_balances_btn"),
                                ) {
                                    if (browserState.isRefreshingPortfolio) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sync Onchain Balances")
                                }
                                OutlinedButton(
                                    onClick = onIntegrateAllTokens,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("bw_integrate_all_tokens_btn"),
                                ) {
                                    Icon(Icons.Filled.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add All to Coinbase")
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bw_base_telemetry_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "BASE 8453 READ-ONLY TELEMETRY",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = brand.cyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Queries live ETH balance, nonce & bytecode across all 7 Anika contracts.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Badge(containerColor = brand.cyanContainer) {
                                    Text(
                                        text = "READ",
                                        color = brand.cyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Button(
                                onClick = { onRunBaseWalletAudit(targetAddressInput) },
                                enabled = !isAuditingBaseWallet,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("bw_run_base_audit_btn"),
                            ) {
                                if (isAuditingBaseWallet) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Querying Base 8453 RPC…")
                                } else {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Run Read-Only Base Audit")
                                }
                            }
                            baseWalletAuditError?.let { err ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bw_base_audit_error_card"),
                                ) {
                                    Text(
                                        text = err,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }
                            baseWalletAuditSnapshot?.let { snap ->
                                val liveContracts = snap.contractReports.count { it.hasLiveBytecode }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = brand.emeraldContainer.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("bw_base_audit_result_card"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = "Block #${snap.blockNumber} • ${snap.ethBalance} ETH • Nonce ${snap.transactionNonce}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = brand.emerald,
                                        )
                                        Text(
                                            text = "Verified Bytecode: $liveContracts/${snap.contractReports.size} contracts live • ${snap.auditedAtUtc}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = FontFamily.Monospace,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val displayTokens = if (browserState.tokenBalances.isNotEmpty()) {
                    browserState.tokenBalances
                } else {
                    LeonardGarciaRegistry.integratedTokens.map { spec ->
                        com.example.wallet.TokenBalanceSnapshot(
                            spec = spec,
                            rawBalance = "0",
                            formattedBalance = "-- ${spec.symbol}",
                            usdValue = null,
                            contractHasBytecode = !spec.isNative,
                        )
                    }
                }

                items(displayTokens, key = { it.spec.id }) { snap ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${snap.spec.symbol} • ${snap.spec.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = snap.spec.contractAddress,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = snap.formattedBalance,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontFamily = FontFamily.Monospace,
                                        color = brand.emerald,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    snap.usdValue?.let { usd ->
                                        Text(
                                            text = String.format(Locale.US, "≈ $%,.2f", usd),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = snap.spec.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (!snap.spec.isNative) {
                                    OutlinedButton(
                                        onClick = { onIntegrateToken(snap.spec) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("watch_token_${snap.spec.id}"),
                                    ) {
                                        Text("Add ${snap.spec.symbol} to Coinbase")
                                    }
                                }
                                IconButton(
                                    onClick = { onCopyText(snap.spec.symbol, snap.spec.contractAddress) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${snap.spec.symbol} address")
                                }
                                IconButton(
                                    onClick = { onOpenExternalUrl(snap.spec.baseScanUrl) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "View on BaseScan")
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "QUICK SEND / WIRE ON BASE (8453)",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.amber,
                            )
                            OutlinedTextField(
                                value = transferToInput,
                                onValueChange = { transferToInput = it },
                                label = { Text("Recipient / Contract Address") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = transferEthInput,
                                onValueChange = { transferEthInput = it },
                                label = { Text("Amount (ETH)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    onSendBaseTx(
                                        transferToInput,
                                        transferEthInput,
                                        "0x",
                                        "Base Transfer (${transferEthInput} ETH)",
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("bw_send_eth_btn"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Dispatch ETH via Coinbase Wallet")
                            }
                        }
                    }
                }
            }

            BrowserWalletTab.CONTRACTS_DEPLOY -> {
                item(key = "smart_contract_deploy_skill_card") {
                    SmartContractDeploySkillCard(
                        skillState = contractSkillState,
                        isCloudSignedIn = isCloudSignedIn,
                        onSelectTemplate = onSelectContractTemplate,
                        onUpdateDraft = onUpdateContractSkillDraft,
                        onSynthesizeSkill = onSynthesizeContractSkill,
                        onRunPreflight = onRunContractPreflight,
                        onExecuteDeploy = onExecuteContractSkillDeploy,
                        onSyncToCloud = onSyncContractSkillToCloud,
                        onPreviewSolidity = { title, body ->
                            solidityPreviewTitle = title
                            solidityPreviewBody = body
                        },
                        onPreviewAbi = { title, abiJson ->
                            solidityPreviewTitle = title
                            solidityPreviewBody = abiJson
                        },
                        onCopyText = onCopyText,
                        onDismissFeedback = onDismissContractSkillFeedback,
                    )
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "DEPLOY TO COINBASE WALLET (BASE MAINNET)",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.violet,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        onDeployContract(
                                            "ElectricLamborghini.sol",
                                            LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("deploy_elambo_btn"),
                                ) {
                                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Deploy ElectricLambo")
                                }
                                Button(
                                    onClick = {
                                        onDeployContract(
                                            "CoordinateRegistry.sol",
                                            LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("deploy_coord_btn"),
                                ) {
                                    Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Deploy CoordRegistry")
                                }
                            }
                            OutlinedTextField(
                                value = customContractName,
                                onValueChange = { customContractName = it },
                                label = { Text("Custom Contract Label") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = customBytecodeInput,
                                onValueChange = { customBytecodeInput = it },
                                label = { Text("EVM Deployment Bytecode (0x...)") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedButton(
                                onClick = { onDeployContract(customContractName, customBytecodeInput) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("deploy_custom_bytecode_btn"),
                            ) {
                                Text("Deploy Bytecode via Coinbase Wallet")
                            }
                        }
                    }
                }

                val contractsToShow = if (browserState.contractVerifications.isNotEmpty()) {
                    browserState.contractVerifications
                } else {
                    LeonardGarciaRegistry.allContracts.map { c ->
                        com.example.wallet.ContractVerificationSnapshot(
                            spec = c,
                            hasBytecode = false,
                            bytecodeBytesCount = 0,
                            statusLabel = "TAP SYNC TO CHECK",
                        )
                    }
                }

                items(contractsToShow, key = { it.spec.id }) { item ->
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${item.spec.name} • ${item.spec.tag}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = item.spec.address,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Badge(containerColor = if (item.hasBytecode) brand.emeraldContainer else brand.cyanContainer) {
                                    Text(
                                        text = item.statusLabel,
                                        color = if (item.hasBytecode) brand.emerald else brand.cyan,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = item.spec.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { onInspectContractAbi(item.spec) },
                                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ABI (Etherscan V2)")
                                }
                                item.spec.deployableSolidityFile?.let { solFile ->
                                    OutlinedButton(
                                        onClick = {
                                            solidityPreviewTitle = solFile
                                            solidityPreviewBody = LeonardGarciaRegistry.soliditySourcePreview(solFile)
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Text(".sol")
                                    }
                                }
                                IconButton(
                                    onClick = { onCopyText(item.spec.name, item.spec.address) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy contract address")
                                }
                                IconButton(
                                    onClick = { onOpenExternalUrl(item.spec.baseScanUrl) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open BaseScan")
                                }
                            }
                        }
                    }
                }

                if (deployments.isNotEmpty()) {
                    item {
                        Text(
                            text = "RECENT DEPLOYMENTS & INTENTS (${deployments.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = brand.emerald,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    items(deployments.take(10), key = { it.id }) { dep ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(dep.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${dep.status} • ${dep.txHashOrSignature}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            BrowserWalletTab.WEB3_BROWSER -> {
                item {
                    Web3DappBrowserCard(
                        currentUrl = browserState.currentBrowserUrl,
                        activeAddress = walletState.linkedAddress ?: browserState.activeAddress,
                        onNavigateUrl = onUpdateBrowserUrl,
                        onOpenInCoinbaseDappBrowser = onOpenInCoinbaseDappBrowser,
                        onDispatchBridgeTx = { toAddr, valueWei, dataHex ->
                            onSendBaseTx(
                                toAddr,
                                valueWei,
                                dataHex,
                                "DApp Bridge Transaction",
                            )
                        },
                    )
                }
            }

            BrowserWalletTab.ETHERSCAN_V2 -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "ETHERSCAN V2 BASE EXPLORER (CHAIN ID 8453)",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                            )
                            Text(
                                text = "Active Key: ${meshConfig.etherscanKeyMasked} • Account: ${browserState.activeAddress}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                            Button(
                                onClick = { onFetchEtherscanTxs(browserState.activeAddress) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("fetch_etherscan_v2_txs_btn"),
                            ) {
                                if (browserState.isFetchingEtherscanTxs) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text("Fetch Live Base Transactions via Etherscan V2")
                            }
                        }
                    }
                }

                if (browserState.etherscanTxs.isEmpty()) {
                    item {
                        Text(
                            text = "No Etherscan V2 transactions loaded yet. Configure your Etherscan V2 key via 'Configure Mesh & Keys' and tap Fetch above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(browserState.etherscanTxs, key = { it.hash }) { tx ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${tx.methodName} • ${tx.valueEth}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (tx.isError) MaterialTheme.colorScheme.error else brand.emerald,
                                    )
                                    Text(
                                        text = tx.hash,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "To: ${tx.to.ifBlank { "Contract Creation" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = { onOpenExternalUrl(tx.baseScanUrl) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open tx on BaseScan")
                                }
                            }
                        }
                    }
                }
            }

            BrowserWalletTab.BASE_TOOLS -> {
                item {
                    BaseWalletToolsPanel(
                        toolsState = baseWalletToolsState,
                        activeWalletAddress = walletState.linkedAddress ?: browserState.activeAddress,
                        ethUsdPrice = ethUsdPrice,
                        onInspectAddress = onToolInspectAddress,
                        onFormatChecksum = onToolFormatChecksum,
                        onQueryErc20Balance = onToolQueryErc20Balance,
                        onEncodeCalldata = onToolEncodeCalldata,
                        onDecodeCalldata = onToolDecodeCalldata,
                        onEstimateGas = onToolEstimateGas,
                        onSendEncodedTx = onSendBaseTx,
                        onCopyText = onCopyText,
                    )
                }
            }
        }
    }

    if (browserState.inspectedContractAbi != null) {
        Dialog(onDismissRequest = onDismissAbi) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = browserState.inspectedContractTitle ?: "Verified Contract ABI",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = browserState.inspectedContractAbi.take(3500),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = onDismissAbi) { Text("Close") }
                    }
                }
            }
        }
    }

    if (solidityPreviewBody != null) {
        Dialog(onDismissRequest = { solidityPreviewBody = null }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = solidityPreviewTitle ?: "Solidity Contract",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = solidityPreviewBody.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { solidityPreviewBody = null }) { Text("Close") }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun Web3DappBrowserCard(
    currentUrl: String,
    activeAddress: String,
    onNavigateUrl: (String) -> Unit,
    onOpenInCoinbaseDappBrowser: (String) -> Unit,
    onDispatchBridgeTx: (to: String, ethValue: String, dataHex: String) -> Unit,
) {
    val isInspection = LocalInspectionMode.current
    var urlInput by rememberSaveable(currentUrl) { mutableStateOf(currentUrl) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var navCounter by remember { mutableIntStateOf(0) }

    val bookmarks = listOf(
        "CB Wallet Profile" to LeonardGarciaRegistry.COINBASE_WALLET_PROFILE_URL,
        "BaseScan Leonard" to "https://basescan.org/address/${LeonardGarciaRegistry.VALIDATOR_ADDRESS}",
        "leonardg.base.eth" to "https://www.base.org/name/leonardg",
        "Uniswap Base" to "https://app.uniswap.org/?chain=base",
        "Aerodrome" to "https://aerodrome.finance/",
        "Lambo Seattle" to "https://www.lamborghiniseattle.com/",
    )

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = { webViewRef?.goBack() },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                IconButton(
                    onClick = { webViewRef?.goForward() },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
                }
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    singleLine = true,
                    label = { Text("DApp URL (EIP-1193 Base 8453)") },
                    modifier = Modifier.weight(1f).testTag("web3_browser_url_input"),
                )
                Button(
                    onClick = {
                        onNavigateUrl(urlInput)
                        navCounter++
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("web3_browser_go_btn"),
                ) {
                    Text("Go")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                bookmarks.forEach { (title, link) ->
                    OutlinedButton(
                        onClick = {
                            urlInput = link
                            onNavigateUrl(link)
                            navCounter++
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(title)
                    }
                }
            }

            OutlinedButton(
                onClick = { onOpenInCoinbaseDappBrowser(currentUrl) },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
                Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Open Current DApp in Coinbase Wallet App")
            }

            if (isInspection) {
                Text(
                    text = "Web3 DApp Browser Preview: $currentUrl",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp),
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            addJavascriptInterface(
                                object {
                                    @JavascriptInterface
                                    fun getAccount(): String = activeAddress

                                    @JavascriptInterface
                                    fun getChainIdHex(): String = LeonardGarciaRegistry.BASE_CHAIN_ID_HEX

                                    @JavascriptInterface
                                    fun sendTx(to: String, valueEth: String, dataHex: String) {
                                        post { onDispatchBridgeTx(to, valueEth, dataHex) }
                                    }
                                },
                                "AnikaNativeBridge",
                            )
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                ): Boolean {
                                    val target = request?.url?.toString() ?: return false
                                    if (target.startsWith("https://") || target.startsWith("http://")) {
                                        urlInput = target
                                        return false
                                    }
                                    return true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    val eip1193Script = """
                                        (function(){
                                          if(window.ethereum && window.ethereum.isAnikaCoinbaseBridge) return;
                                          const acct = (window.AnikaNativeBridge && window.AnikaNativeBridge.getAccount()) || '$activeAddress';
                                          window.ethereum = {
                                            isMetaMask: false,
                                            isCoinbaseWallet: true,
                                            isAnikaCoinbaseBridge: true,
                                            selectedAddress: acct,
                                            chainId: '${LeonardGarciaRegistry.BASE_CHAIN_ID_HEX}',
                                            networkVersion: '8453',
                                            request: async function(args){
                                              const m = args && args.method;
                                              if(m==='eth_requestAccounts' || m==='eth_accounts') return [acct];
                                              if(m==='eth_chainId') return '${LeonardGarciaRegistry.BASE_CHAIN_ID_HEX}';
                                              if(m==='net_version') return '8453';
                                              if(m==='eth_sendTransaction' && args.params && args.params[0] && window.AnikaNativeBridge){
                                                const p = args.params[0];
                                                window.AnikaNativeBridge.sendTx(p.to||'', p.value||'0', p.data||'0x');
                                                return '0x';
                                              }
                                              throw new Error('Unsupported bridge RPC: ' + m);
                                            }
                                          };
                                        })();
                                    """.trimIndent()
                                    view?.evaluateJavascript(eip1193Script, null)
                                }
                            }
                            webViewRef = this
                            loadUrl(currentUrl)
                        }
                    },
                    update = { wv ->
                        if (wv.url != currentUrl && navCounter > 0) {
                            wv.loadUrl(currentUrl)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp)
                        .testTag("web3_dapp_webview"),
                )
            }
        }
    }
}
