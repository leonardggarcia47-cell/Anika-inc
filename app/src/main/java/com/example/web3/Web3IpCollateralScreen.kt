package com.example.web3

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.export.RoyaltyProfitExportCard
import com.example.export.RoyaltyProfitExportPayload
import com.example.lending.IpValuationEngine
import com.example.ui.theme.LocalAnikaBrandColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun Web3IpCollateralScreen(
    viewModel: Web3IpCollateralViewModel,
    onBack: () -> Unit,
    baseExportPayload: RoyaltyProfitExportPayload? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val brand = LocalAnikaBrandColors.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var titleInput by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(IpCollateralCategory.PATENT) }
    var selectedStandard by rememberSaveable { mutableStateOf(IpTokenStandard.ERC1155) }
    var contractInput by rememberSaveable { mutableStateOf("") }
    var tokenIdInput by rememberSaveable { mutableStateOf("1") }
    var symbolInput by rememberSaveable { mutableStateOf("ANIKA-IP") }
    var decimalsInput by rememberSaveable { mutableStateOf("0") }
    var valuationInput by rememberSaveable { mutableStateOf("") }
    var notesInput by rememberSaveable { mutableStateOf("") }

    BackHandler(onBack = onBack)

    val parsedValuation = valuationInput.replace(",", "").trim().toDoubleOrNull()
    val previewBorrowingBase = parsedValuation?.takeIf { it.isFinite() && it > 0.0 }
        ?.times(IpValuationEngine.BORROWING_BASE_ADVANCE_RATE)

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            viewModel.setStatusMessage("Unable to open browser link: $url")
        }
    }

    val copyText: (String, String) -> Unit = { label, value ->
        clipboardManager.setText(AnnotatedString(value))
        viewModel.setStatusMessage("Copied $label to clipboard.")
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .testTag("web3_ip_collateral_screen"),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, brand.cardBorder),
            ) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("web3_ip_back_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Casino",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Web3 IP Collateral Wallet",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Base Mainnet (${state.chainId}) • Live RPC & Wallet Bridge",
                                style = MaterialTheme.typography.labelSmall,
                                color = brand.cyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Badge(
                            containerColor = brand.cyanContainer,
                            modifier = Modifier.padding(end = 4.dp),
                        ) {
                            Text(
                                text = "BASE ${state.chainId}",
                                color = brand.cyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        IconButton(
                            onClick = { viewModel.refreshWalletTelemetry() },
                            enabled = !state.isBusy,
                            modifier = Modifier.testTag("web3_ip_refresh_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh Base RPC telemetry",
                                tint = brand.cyan,
                            )
                        }
                    }
                    if (state.isBusy) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = brand.cyan,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .testTag("web3_ip_list"),
            ) {
                item(key = "status_banner") {
                    StatusBannerCard(
                        statusMessage = state.statusMessage,
                        errorMessage = state.errorMessage,
                        onDismissError = { viewModel.clearError() },
                    )
                }

                item(key = "wallet_connection") {
                    WalletConnectionCard(
                        state = state,
                        onConnect = { viewModel.connectCoinbaseWallet() },
                        onDisconnect = { viewModel.disconnectWallet() },
                        onWatchAddressChange = { viewModel.setWatchAddress(it) },
                        onVerifyRpc = { viewModel.refreshWalletTelemetry() },
                        onCopyAddress = { addr -> copyText("wallet address", addr) },
                    )
                }

                item(key = "automation_hub") {
                    Web3AutomationHubCard(
                        state = state,
                        onRunPipeline = { viewModel.runFullAutomationPipeline(baseExportPayload) },
                        onToggleAutoPolling = { enabled ->
                            viewModel.setAutoReceiptPolling(enabled)
                            if (enabled) {
                                Web3AutomationScheduler.schedulePeriodicSync(context)
                            } else {
                                Web3AutomationScheduler.cancelPeriodicSync(context)
                            }
                        },
                        onRunBackgroundSyncNow = {
                            Web3AutomationScheduler.enqueueOneTimeSync(context)
                            viewModel.setStatusMessage("Queued background Base RPC & receipt sync worker.")
                        },
                        onToggleAutoSelectGas = { viewModel.setAutoSelectGasRail(it) },
                        onCustomRpcChange = { viewModel.setCustomRpcUrl(it) },
                        onWebhookUrlChange = { viewModel.setWebhookUrl(it) },
                        onPushWebhook = { viewModel.pushBundleToWebhook(baseExportPayload) },
                        onSwitchToBase = { viewModel.switchWalletToBaseChain() },
                        onBuildUserOpDraft = { viewModel.generateUserOpDraft() },
                        onCopyUserOpDraft = { draft -> copyText("ERC-4337 UserOperation draft JSON", draft) },
                        onOpenWalletDeepLink = { deepLink -> openUrl(deepLink) },
                    )
                }

                item(key = "gas_payment_options") {
                    GasPaymentOptionsCard(
                        state = state,
                        onSelectMode = { viewModel.selectGasMode(it) },
                        onRefreshGas = { viewModel.refreshGasAndTokenBalances() },
                        onPaymasterUrlChange = { viewModel.setPaymasterUrl(it) },
                        onProbePaymaster = { viewModel.probePaymasterEndpoint() },
                        onCustomTokenChange = { addr, sym -> viewModel.setCustomGasToken(addr, sym) },
                        onSignGasPermit = { viewModel.signGasPermitAuthorization() },
                        onCopyApproveEip681 = {
                            copyText("ERC-20 gas approve EIP-681 URI", viewModel.buildGasApproveEip681Uri())
                        },
                        onCopyPermitMessage = { msg ->
                            copyText("gas permit authorization message", msg)
                        },
                    )
                }

                item(key = "kpi_row") {
                    CollateralSummaryRow(
                        totalValuationUsd = state.totalValuationUsd,
                        totalBorrowingBaseUsd = state.totalBorrowingBaseUsd,
                        verifiedCount = state.verifiedOnChainCount,
                        totalCount = state.records.size,
                    )
                }

                item(key = "presets") {
                    PresetsSection(
                        presets = state.presets,
                        onApplyPreset = { preset ->
                            titleInput = preset.title
                            selectedCategory = preset.category
                            selectedStandard = preset.tokenStandard
                            contractInput = preset.contractAddress
                            tokenIdInput = preset.tokenId
                            symbolInput = preset.symbol
                            decimalsInput = preset.decimals.toString()
                            if (valuationInput.isBlank()) {
                                valuationInput = "100000"
                            }
                            viewModel.setStatusMessage("Loaded preset '${preset.title}' (${preset.tokenStandard.code}) on Base.")
                        },
                    )
                }

                item(key = "add_form") {
                    AddCollateralFormCard(
                        title = titleInput,
                        onTitleChange = { titleInput = it },
                        category = selectedCategory,
                        onCategoryChange = { selectedCategory = it },
                        standard = selectedStandard,
                        onStandardChange = { std ->
                            selectedStandard = std
                            if (std == IpTokenStandard.ERC20 && decimalsInput == "0") {
                                decimalsInput = "18"
                            } else if (std != IpTokenStandard.ERC20 && decimalsInput == "18") {
                                decimalsInput = "0"
                            }
                        },
                        contractAddress = contractInput,
                        onContractChange = { contractInput = it },
                        tokenId = tokenIdInput,
                        onTokenIdChange = { tokenIdInput = it },
                        symbol = symbolInput,
                        onSymbolChange = { symbolInput = it },
                        decimals = decimalsInput,
                        onDecimalsChange = { decimalsInput = it.filter(Char::isDigit).take(2) },
                        valuationUsd = valuationInput,
                        onValuationChange = { valuationInput = it },
                        previewBorrowingBase = previewBorrowingBase,
                        notes = notesInput,
                        onNotesChange = { notesInput = it },
                        onSubmit = {
                            val ok = viewModel.addIpCollateralAndVerify(
                                title = titleInput,
                                category = selectedCategory,
                                contractAddress = contractInput,
                                tokenStandard = selectedStandard,
                                tokenId = tokenIdInput,
                                symbol = symbolInput,
                                decimals = decimalsInput.toIntOrNull() ?: if (selectedStandard == IpTokenStandard.ERC20) 18 else 0,
                                valuationUsd = valuationInput.replace(",", "").trim().toDoubleOrNull() ?: 0.0,
                                notes = notesInput,
                            )
                            if (ok) {
                                titleInput = ""
                                notesInput = ""
                                valuationInput = ""
                            }
                        },
                    )
                }

                item(key = "records_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Wallet-Linked IP Collateral (${state.records.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }

                if (state.records.isEmpty()) {
                    item(key = "empty_records") {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp),
                                )
                                Text(
                                    text = "No IP collateral assets attached yet",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Tap a Base contract preset or enter an ERC-721 / ERC-1155 / ERC-20 IP contract above to verify bytecode on-chain and prepare wallet signing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(state.records, key = { it.id }) { record ->
                        CollateralRecordCard(
                            record = record,
                            isBusy = state.isBusy,
                            onVerifyRpc = { viewModel.verifyRecordOnBase(record.id) },
                            onCheckReceipt = { viewModel.verifyTransactionReceipt(record.id) },
                            onWatchAsset = { viewModel.watchAssetInCoinbaseWallet(record.id) },
                            onSignAttestation = { viewModel.signCollateralAttestation(record.id) },
                            onSendAnchorTx = { viewModel.sendAnchorTxToWallet(record.id) },
                            onCopyEip681 = { copyText("EIP-681 anchor URI", record.eip681Uri.ifBlank { Web3IpCollateralProtocol.buildEip681AnchorUri(record) }) },
                            onOpenBaseScan = { openUrl(record.baseScanTxUrl ?: record.baseScanContractUrl) },
                            onRemove = { viewModel.removeRecord(record.id) },
                        )
                    }
                }

                item(key = "combined_export") {
                    val combinedPayload = viewModel.buildCombinedExportPayload(baseExportPayload)
                    RoyaltyProfitExportCard(
                        payload = combinedPayload,
                        filePrefix = "anika_ip_collateral_royalty_bundle",
                        testTagPrefix = "web3_export",
                        onStatusMessage = { msg -> viewModel.setStatusMessage(msg) },
                    )
                }

                item(key = "honest_state_footer") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = "Security and honest-state notice",
                                tint = brand.amber,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Honest-state notice: Bytecode, balances, and ownerOf checks come directly from Base Mainnet RPC. On-chain signing (EIP-191), wallet_watchAsset, and zero-value anchor transactions require approval inside Coinbase Wallet (org.toshi). No transaction hashes, balances, or settlements are fabricated.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusBannerCard(
    statusMessage: String,
    errorMessage: String?,
    onDismissError: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val isError = !errorMessage.isNullOrBlank()
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
        ),
        border = BorderStroke(
            1.dp,
            if (isError) MaterialTheme.colorScheme.error else brand.cyan.copy(alpha = 0.5f),
        ),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (isError) errorMessage.orEmpty() else statusMessage,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("web3_ip_status_text"),
            )
            if (isError) {
                IconButton(
                    onClick = onDismissError,
                    modifier = Modifier.testTag("web3_ip_dismiss_error_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss error",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun WalletConnectionCard(
    state: Web3IpCollateralUiState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onWatchAddressChange: (String) -> Unit,
    onVerifyRpc: () -> Unit,
    onCopyAddress: (String) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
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
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = "Blockchain Wallet",
                        tint = brand.cyan,
                    )
                    Text(
                        text = "Blockchain Wallet Connection",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Badge(
                    containerColor = when {
                        state.isWalletConnected -> brand.emeraldContainer
                        state.isCoinbaseWalletInstalled -> brand.amberContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                ) {
                    Text(
                        text = when {
                            state.isWalletConnected -> "CONNECTED"
                            state.isCoinbaseWalletInstalled -> "READY"
                            else -> "RPC WATCH"
                        },
                        color = when {
                            state.isWalletConnected -> brand.emerald
                            state.isCoinbaseWalletInstalled -> brand.amber
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.isWalletConnected) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("web3_disconnect_wallet_btn"),
                    ) {
                        Icon(Icons.Filled.LinkOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Disconnect", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Button(
                        onClick = onConnect,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("web3_connect_coinbase_btn"),
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Connect Coinbase Wallet", fontWeight = FontWeight.Bold)
                    }
                }
            }

            OutlinedTextField(
                value = state.watchAddressInput,
                onValueChange = onWatchAddressChange,
                label = { Text("Active / Watch Base Wallet Address (0x...)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                trailingIcon = {
                    IconButton(
                        onClick = { onCopyAddress(state.activeWalletAddress) },
                        modifier = Modifier.testTag("web3_copy_wallet_addr_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy wallet address",
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web3_watch_address_input"),
            )

            OutlinedButton(
                onClick = onVerifyRpc,
                enabled = !state.isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("web3_verify_wallet_rpc_btn"),
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Verify Live Base RPC", fontWeight = FontWeight.SemiBold)
            }

            if (state.ethBalanceFormatted != null || state.txCount != null || state.eip7702Delegate != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Live Telemetry • ${state.activeRpcEndpoint}",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.cyan,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Balance: ${state.ethBalanceFormatted ?: "—"}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Tx Count: ${state.txCount?.toString() ?: "—"}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (!state.eip7702Delegate.isNullOrBlank()) {
                            Text(
                                text = "EIP-7702 Delegate: ${state.eip7702Delegate}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = brand.amber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollateralSummaryRow(
    totalValuationUsd: Double,
    totalBorrowingBaseUsd: Double,
    verifiedCount: Int,
    totalCount: Int,
) {
    val brand = LocalAnikaBrandColors.current
    val usd = NumberFormat.getCurrencyInstance(Locale.US)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        KpiMiniCard(
            label = "Declared IP",
            value = usd.format(totalValuationUsd),
            accent = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .testTag("web3_kpi_valuation"),
        )
        KpiMiniCard(
            label = "50% Base Line",
            value = usd.format(totalBorrowingBaseUsd),
            accent = brand.emerald,
            modifier = Modifier
                .weight(1f)
                .testTag("web3_kpi_borrowing_base"),
        )
        KpiMiniCard(
            label = "RPC Verified",
            value = "$verifiedCount / $totalCount",
            accent = brand.cyan,
            modifier = Modifier
                .weight(0.85f)
                .testTag("web3_kpi_verified"),
        )
    }
}

@Composable
private fun KpiMiniCard(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = accent,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PresetsSection(
    presets: List<IpCollateralPreset>,
    onApplyPreset: (IpCollateralPreset) -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Quick Base Mainnet Presets",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            presets.forEach { preset ->
                OutlinedButton(
                    onClick = { onApplyPreset(preset) },
                    border = BorderStroke(1.dp, brand.violet.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("web3_preset_${preset.id}"),
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${preset.tokenStandard.code} • ${preset.symbol}",
                            style = MaterialTheme.typography.labelSmall,
                            color = brand.violet,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCollateralFormCard(
    title: String,
    onTitleChange: (String) -> Unit,
    category: IpCollateralCategory,
    onCategoryChange: (IpCollateralCategory) -> Unit,
    standard: IpTokenStandard,
    onStandardChange: (IpTokenStandard) -> Unit,
    contractAddress: String,
    onContractChange: (String) -> Unit,
    tokenId: String,
    onTokenIdChange: (String) -> Unit,
    symbol: String,
    onSymbolChange: (String) -> Unit,
    decimals: String,
    onDecimalsChange: (String) -> Unit,
    valuationUsd: String,
    onValuationChange: (String) -> Unit,
    previewBorrowingBase: Double?,
    notes: String,
    onNotesChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val usd = NumberFormat.getCurrencyInstance(Locale.US)

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, brand.cardBorder),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.AddCircleOutline,
                    contentDescription = "Add IP Collateral",
                    tint = brand.emerald,
                )
                Text(
                    text = "Add IP Collateral to Wallet",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                label = { Text("IP Collateral Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web3_input_title"),
            )

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IpCollateralCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { onCategoryChange(cat) },
                        label = { Text(cat.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.violetContainer,
                            selectedLabelColor = brand.violet,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("web3_cat_${cat.name}"),
                    )
                }
            }

            Text(
                text = "Token Standard",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IpTokenStandard.entries.forEach { std ->
                    FilterChip(
                        selected = standard == std,
                        onClick = { onStandardChange(std) },
                        label = { Text(std.displayLabel, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = brand.cyanContainer,
                            selectedLabelColor = brand.cyan,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("web3_std_${std.name}"),
                    )
                }
            }

            OutlinedTextField(
                value = contractAddress,
                onValueChange = onContractChange,
                label = { Text("Base Contract Address (0x...)") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web3_input_contract"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = tokenId,
                    onValueChange = onTokenIdChange,
                    label = { Text("Token ID") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("web3_input_token_id"),
                )
                OutlinedTextField(
                    value = symbol,
                    onValueChange = onSymbolChange,
                    label = { Text("Symbol") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("web3_input_symbol"),
                )
                if (standard == IpTokenStandard.ERC20) {
                    OutlinedTextField(
                        value = decimals,
                        onValueChange = onDecimalsChange,
                        label = { Text("Dec") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(0.7f)
                            .testTag("web3_input_decimals"),
                    )
                }
            }

            OutlinedTextField(
                value = valuationUsd,
                onValueChange = onValuationChange,
                label = { Text("Declared IP Valuation (USD)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = {
                    val text = if (previewBorrowingBase != null) {
                        "50% Borrowing Base Preview: ${usd.format(previewBorrowingBase)}"
                    } else {
                        "Enter a positive USD valuation to calculate the 50% borrowing base."
                    }
                    Text(
                        text = text,
                        color = if (previewBorrowingBase != null) brand.emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web3_input_valuation"),
            )

            OutlinedTextField(
                value = notes,
                onValueChange = onNotesChange,
                label = { Text("Docket / Deed Reference (optional)") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("web3_input_notes"),
            )

            Button(
                onClick = onSubmit,
                colors = ButtonDefaults.buttonColors(
                    containerColor = brand.emerald,
                    contentColor = brand.onEmerald,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("web3_add_verify_btn"),
            ) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add & Verify on Base", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CollateralRecordCard(
    record: IpCollateralWalletRecord,
    isBusy: Boolean,
    onVerifyRpc: () -> Unit,
    onCheckReceipt: () -> Unit,
    onWatchAsset: () -> Unit,
    onSignAttestation: () -> Unit,
    onSendAnchorTx: () -> Unit,
    onCopyEip681: () -> Unit,
    onOpenBaseScan: () -> Unit,
    onRemove: () -> Unit,
) {
    val brand = LocalAnikaBrandColors.current
    val usd = NumberFormat.getCurrencyInstance(Locale.US)

    val (badgeBg, badgeFg) = when (record.status) {
        IpCollateralWalletStatus.TX_CONFIRMED -> brand.emeraldContainer to brand.emerald
        IpCollateralWalletStatus.TX_REVERTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        IpCollateralWalletStatus.TX_SUBMITTED -> brand.emeraldContainer to brand.emerald
        IpCollateralWalletStatus.SIGNED_ATTESTATION -> brand.emeraldContainer to brand.emerald
        IpCollateralWalletStatus.WATCHED_IN_WALLET -> brand.cyanContainer to brand.cyan
        IpCollateralWalletStatus.RPC_VERIFIED -> brand.cyanContainer to brand.cyan
        IpCollateralWalletStatus.RPC_NO_CODE -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        IpCollateralWalletStatus.STAGED_LOCAL -> brand.amberContainer to brand.amber
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.testTag("web3_record_${record.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${record.category.label} • ${record.tokenStandard.code} #${record.tokenId} • ${record.symbol}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Badge(containerColor = badgeBg) {
                    Text(
                        text = record.status.label,
                        color = badgeFg,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                text = "Contract: ${record.contractAddress}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "Wallet: ${record.walletAddress}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Value: ${usd.format(record.valuationUsd)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${record.advanceRatePercent}% Base Line: ${usd.format(record.borrowingBaseUsd)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = brand.emerald,
                )
            }

            if (record.contractHasBytecode != null || record.onChainBalanceRaw != null || record.ownerOfAddress != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Bytecode: ${if (record.contractHasBytecode == true) "Deployed" else "Not found"} • Holder Verified: ${if (record.isVerifiedHolder) "Yes" else "No"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (record.contractHasBytecode == true) brand.cyan else brand.amber,
                        )
                        Text(
                            text = "Balance raw: ${record.onChainBalanceRaw ?: "—"}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!record.ownerOfAddress.isNullOrBlank()) {
                            Text(
                                text = "ownerOf: ${record.ownerOfAddress}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (record.eip191SignatureHex != null) {
                Text(
                    text = "EIP-191 Signature (${if (record.signatureVerified) "Verified" else "Unverified"}): ${record.eip191SignatureHex.take(18)}...",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = if (record.signatureVerified) brand.emerald else brand.amber,
                )
            }

            if (record.walletTxHash != null) {
                Text(
                    text = "Tx Hash (${record.gasPaymentMode.shortLabel} / ${record.gasTokenSymbol}): ${record.walletTxHash}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                    color = if (record.status == IpCollateralWalletStatus.TX_REVERTED) MaterialTheme.colorScheme.error else brand.emerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (record.txReceiptStatus != null || record.txBlockNumber != null || record.txGasUsed != null) {
                    val blockLabel = record.txBlockNumber?.let { " • Block $it" }.orEmpty()
                    val gasLabel = record.txGasUsed?.let { " • Gas $it" }.orEmpty()
                    Text(
                        text = "Receipt: ${record.txReceiptStatus ?: "PENDING"}$blockLabel$gasLabel",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = when (record.txReceiptStatus) {
                            "CONFIRMED" -> brand.emerald
                            "REVERTED" -> MaterialTheme.colorScheme.error
                            else -> brand.amber
                        },
                        modifier = Modifier.testTag("web3_receipt_${record.id}"),
                    )
                }
            } else {
                Text(
                    text = "Gas Rail: ${record.gasPaymentMode.shortLabel} (${record.gasTokenSymbol})",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.amber,
                )
            }

            if (record.notes.isNotBlank()) {
                Text(
                    text = "Ref: ${record.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onVerifyRpc,
                    enabled = !isBusy,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("web3_verify_${record.id}"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Verify RPC")
                }

                if (record.walletTxHash != null) {
                    Button(
                        onClick = onCheckReceipt,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = brand.cyan,
                            contentColor = brand.onCyan,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("web3_check_receipt_${record.id}"),
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Check Receipt")
                    }
                }

                if (record.tokenStandard == IpTokenStandard.ERC20) {
                    OutlinedButton(
                        onClick = onWatchAsset,
                        enabled = !isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("web3_watch_${record.id}"),
                    ) {
                        Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Watch Token")
                    }
                }

                Button(
                    onClick = onSignAttestation,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = brand.violet,
                        contentColor = brand.onViolet,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("web3_sign_${record.id}"),
                ) {
                    Icon(Icons.Filled.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sign EIP-191")
                }

                Button(
                    onClick = onSendAnchorTx,
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("web3_anchor_${record.id}"),
                ) {
                    Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Anchor Tx")
                }

                OutlinedButton(
                    onClick = onCopyEip681,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("web3_copy_eip681_${record.id}"),
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy EIP-681")
                }

                OutlinedButton(
                    onClick = onOpenBaseScan,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("web3_basescan_${record.id}"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("BaseScan")
                }

                OutlinedButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("web3_remove_${record.id}"),
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Remove")
                }
            }
        }
    }
}
