package com.example.ui.components

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Token
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.BASE_MAINNET_CHAIN_ID
import com.example.wallet.BaseContractDeployRecord
import com.example.wallet.BaseIpContractKind
import com.example.wallet.BaseIpRoyaltyContractEngine
import com.example.wallet.BaseLiveRpcSnapshot
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.RoyaltyRecipient
import com.example.wallet.SmartContractDeploySkillEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.BigInteger
import java.util.Locale

data class BaseIpRoyaltyUiState(
    val selectedKind: BaseIpContractKind = BaseIpContractKind.ERC721_IP_ROYALTY,
    val contractName: String = "AnikaBaseIpToken",
    val symbol: String = "ANIKAIP",
    val deployerAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    val deployedAddress: String = "",
    val txHash: String = "",
    val royaltyBpsText: String = "1000",
    val salePriceEthText: String = "1.0",
    val ethUsdPriceText: String = "2500",
    val nonceText: String = "0",
    val mintRecipientAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    val mintMetadataUri: String = "ipfs://bafybeianikaipasset/metadata.json",
    val linkedPermissionId: String = "",
    val recipients: List<RoyaltyRecipient> = BaseIpRoyaltyContractEngine.defaultRoyaltyRecipients(),
    val newRecipientLabel: String = "",
    val newRecipientAddress: String = "",
    val newRecipientBps: String = "1000",
    val isInspectingRpc: Boolean = false,
    val liveSnapshot: BaseLiveRpcSnapshot? = null,
    val rpcError: String? = null,
    val records: List<BaseContractDeployRecord> = emptyList(),
    val chainSummary: ChainVerificationSummary = ChainVerificationSummary(
        0, true, null, "0000", "No Base 8453 IP contract deployments yet.",
    ),
)

fun createInitialBaseIpRoyaltyState(context: Context): BaseIpRoyaltyUiState = BaseIpRoyaltyUiState(
    recipients = BaseIpRoyaltyContractEngine.loadRoyaltyRecipients(context),
    records = BaseIpRoyaltyContractEngine.loadDeploymentRecords(context),
    chainSummary = BaseIpRoyaltyContractEngine.verifyDeployChain(context),
)

fun LazyListScope.baseIpRoyaltyItems(
    state: BaseIpRoyaltyUiState,
    onStateChange: (BaseIpRoyaltyUiState) -> Unit,
    scope: CoroutineScope,
    onCopyText: (String, String) -> Unit,
    onBanner: (String) -> Unit,
    onSendToWebsiteBuilder: (contractAddress: String, royaltySummary: String, permissionId: String) -> Unit,
) {
    item(key = "bip_header_card") {
        val brand = LocalAnikaBrandColors.current
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Token,
                        contentDescription = "Base Mainnet IP tokens and royalties",
                        tint = brand.emerald,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Base Mainnet (Chain ID $BASE_MAINNET_CHAIN_ID) IP & Royalty Contracts",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Text(
                    text = BaseIpRoyaltyContractEngine.NOTICE,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    item(key = "bip_config_card") {
        val context = LocalContext.current
        val brand = LocalAnikaBrandColors.current
        val safeDeployer = BaseIpRoyaltyContractEngine.normalizeAddress(state.deployerAddress)
        val safeNonce = state.nonceText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        val predictedAddr = remember(safeDeployer, safeNonce) {
            SmartContractDeploySkillEngine.predictCreateAddress(safeDeployer, safeNonce)
        }
        val activeContractAddr = state.deployedAddress.trim().ifBlank { predictedAddr }
        val royaltyBps = (state.royaltyBpsText.toIntOrNull() ?: 1000).coerceIn(0, 2500)
        val salePriceEth = state.salePriceEthText.toBigDecimalOrNull() ?: BigDecimal.ONE
        val ethUsdPrice = state.ethUsdPriceText.toDoubleOrNull() ?: 2500.0
        val solidityPreview = remember(
            state.selectedKind,
            state.contractName,
            state.symbol,
            safeDeployer,
            royaltyBps,
            state.recipients,
        ) {
            BaseIpRoyaltyContractEngine.buildSoliditySource(
                kind = state.selectedKind,
                contractName = state.contractName,
                symbol = state.symbol,
                ownerAddress = safeDeployer,
                royaltyBps = royaltyBps,
                recipients = state.recipients,
            )
        }

        val saveSolLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("text/plain"),
        ) { uri ->
            if (uri != null) {
                val ok = runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(solidityPreview.toByteArray(Charsets.UTF_8))
                    } != null
                }.getOrDefault(false)
                onBanner(if (ok) "Exported ${state.selectedKind.fileName} via Storage Access Framework." else "Unable to save Solidity file.")
            }
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. Contract Template & Deployment Parameters",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BaseIpContractKind.entries.forEach { kind ->
                        FilterChip(
                            selected = state.selectedKind == kind,
                            onClick = {
                                onStateChange(
                                    state.copy(
                                        selectedKind = kind,
                                        contractName = kind.fileName.removeSuffix(".sol"),
                                        symbol = kind.defaultSymbol,
                                    ),
                                )
                            },
                            label = { Text(kind.shortCode) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chip_bip_kind_${kind.shortCode.lowercase(Locale.US)}"),
                        )
                    }
                }
                Text(
                    text = "${state.selectedKind.label} · ${state.selectedKind.standardLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.cyan,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.contractName,
                        onValueChange = { onStateChange(state.copy(contractName = it)) },
                        label = { Text("Contract Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f).testTag("input_bip_contract_name"),
                    )
                    OutlinedTextField(
                        value = state.symbol,
                        onValueChange = { onStateChange(state.copy(symbol = it.uppercase(Locale.US).take(12))) },
                        label = { Text("Symbol") },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f),
                    )
                }
                OutlinedTextField(
                    value = state.deployerAddress,
                    onValueChange = { onStateChange(state.copy(deployerAddress = it)) },
                    label = { Text("Deployer / Owner Wallet (0x...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_bip_deployer"),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.royaltyBpsText,
                        onValueChange = { onStateChange(state.copy(royaltyBpsText = it.filter { c -> c.isDigit() }.take(4))) },
                        label = { Text("Royalty bps (0–2500)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = state.nonceText,
                        onValueChange = { onStateChange(state.copy(nonceText = it.filter { c -> c.isDigit() }.take(8))) },
                        label = { Text("Deploy Nonce") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f),
                    )
                }
                OutlinedTextField(
                    value = state.deployedAddress,
                    onValueChange = { onStateChange(state.copy(deployedAddress = it)) },
                    label = { Text("Deployed Contract Address (optional after broadcast)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.txHash,
                        onValueChange = { onStateChange(state.copy(txHash = it)) },
                        label = { Text("Tx Hash (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                    )
                    OutlinedTextField(
                        value = state.linkedPermissionId,
                        onValueChange = { onStateChange(state.copy(linkedPermissionId = it)) },
                        label = { Text("Permission ID") },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f),
                    )
                }
                Text(
                    text = "Predicted CREATE Address: $predictedAddr",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.emerald,
                )
                Button(
                    onClick = {
                        if (state.isInspectingRpc) return@Button
                        onStateChange(state.copy(isInspectingRpc = true, rpcError = null))
                        scope.launch {
                            val res = BaseIpRoyaltyContractEngine.inspectBaseMainnetLive(
                                deployerAddress = state.deployerAddress,
                                targetContractAddress = state.deployedAddress.takeIf { it.isNotBlank() },
                            )
                            res.onSuccess { snap ->
                                onStateChange(
                                    state.copy(
                                        isInspectingRpc = false,
                                        liveSnapshot = snap,
                                        nonceText = snap.deployerNonce.toString(),
                                        rpcError = null,
                                    ),
                                )
                                onBanner("Live Base 8453 RPC inspected — nonce ${snap.deployerNonce}, gas ${String.format(Locale.US, "%.4f", snap.gasGwei)} gwei.")
                            }.onFailure { err ->
                                onStateChange(
                                    state.copy(
                                        isInspectingRpc = false,
                                        rpcError = err.message ?: err.javaClass.simpleName,
                                    ),
                                )
                                onBanner("Base RPC check failed: ${err.javaClass.simpleName}")
                            }
                        }
                    },
                    enabled = !state.isInspectingRpc,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("btn_bip_inspect_rpc"),
                ) {
                    if (state.isInspectingRpc) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Filled.Hub, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = if (state.isInspectingRpc) "Inspecting Base Mainnet (8453)…" else "Inspect Live Base Mainnet (8453) RPC",
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }

                state.liveSnapshot?.let { snap ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = brand.emeraldContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Base 8453 Live: ${snap.deployerBalanceEth} ETH · Gas ${String.format(Locale.US, "%.4f", snap.gasGwei)} gwei · Nonce ${snap.deployerNonce}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = brand.emerald,
                            )
                            Text(
                                text = "Bytecode at target: ${if (snap.contractHasBytecode) "VERIFIED ON-CHAIN" else "Not deployed / none checked"} · ${snap.rpcEndpoint}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                state.rpcError?.let { err ->
                    Text("RPC notice: $err", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onCopyText(state.selectedKind.fileName, solidityPreview)
                            onBanner("Copied ${state.selectedKind.fileName} (Solidity ^0.8.24).")
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_bip_copy_sol"),
                    ) {
                        Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Copy .sol", modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching { saveSolLauncher.launch(state.selectedKind.fileName) }
                                .onFailure { onBanner("Document picker unavailable.") }
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Export .sol", modifier = Modifier.padding(start = 6.dp))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val abi = BaseIpRoyaltyContractEngine.buildAbiJson(state.selectedKind, state.contractName, state.symbol)
                            onCopyText("${state.contractName}.abi.json", abi)
                            onBanner("Copied ABI JSON for ${state.contractName}.")
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Copy ABI", modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            val txJson = BaseIpRoyaltyContractEngine.buildWalletSendTxPayload(
                                fromAddress = safeDeployer,
                                toAddress = null,
                                dataHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
                            )
                            onCopyText("Base 8453 Deploy Tx JSON", txJson)
                            onBanner("Copied eth_sendTransaction payload locked to Chain ID 0x2105 (8453).")
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_bip_copy_tx"),
                    ) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Copy Tx JSON", modifier = Modifier.padding(start = 6.dp))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val url = BaseIpRoyaltyContractEngine.baseScanAddressUrl(activeContractAddr)
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("BaseScan", modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            val pct = String.format(Locale.US, "%.2f%% ERC-2981", royaltyBps / 100.0)
                            onSendToWebsiteBuilder(activeContractAddr, pct, state.linkedPermissionId)
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("btn_bip_send_to_web"),
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Build Site", modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }

    item(key = "bip_save_deploy_btn") {
        val context = LocalContext.current
        val safeDeployer = BaseIpRoyaltyContractEngine.normalizeAddress(state.deployerAddress)
        val safeNonce = state.nonceText.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        val royaltyBps = (state.royaltyBpsText.toIntOrNull() ?: 1000).coerceIn(0, 2500)
        Button(
            onClick = {
                val (rec, all) = BaseIpRoyaltyContractEngine.saveDeploymentRecord(
                    context = context,
                    kind = state.selectedKind,
                    contractName = state.contractName,
                    symbol = state.symbol,
                    deployerAddress = safeDeployer,
                    nonce = safeNonce,
                    royaltyBps = royaltyBps,
                    recipients = state.recipients,
                    linkedPermissionId = state.linkedPermissionId,
                    deployedAddress = state.deployedAddress,
                    txHash = state.txHash,
                )
                val chain = BaseIpRoyaltyContractEngine.verifyDeployChain(context)
                onStateChange(state.copy(records = all, chainSummary = chain))
                onBanner("Saved ${rec.recordId} (${rec.contractName}) to Base 8453 SHA-256 ledger.")
            },
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("btn_bip_save_deploy"),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Text("Record Base 8453 Contract Spec & Deploy Ledger", modifier = Modifier.padding(start = 6.dp))
        }
    }

    item(key = "bip_solidity_preview_card") {
        val safeDeployer = BaseIpRoyaltyContractEngine.normalizeAddress(state.deployerAddress)
        val royaltyBps = (state.royaltyBpsText.toIntOrNull() ?: 1000).coerceIn(0, 2500)
        val solidityPreview = remember(
            state.selectedKind,
            state.contractName,
            state.symbol,
            safeDeployer,
            royaltyBps,
            state.recipients,
        ) {
            BaseIpRoyaltyContractEngine.buildSoliditySource(
                kind = state.selectedKind,
                contractName = state.contractName,
                symbol = state.symbol,
                ownerAddress = safeDeployer,
                royaltyBps = royaltyBps,
                recipients = state.recipients,
            )
        }
        val previewLines = remember(solidityPreview) { solidityPreview.take(900) }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = previewLines,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                ),
                modifier = Modifier.padding(10.dp),
            )
        }
    }

    item(key = "bip_royalty_and_calldata_card") {
        val context = LocalContext.current
        val brand = LocalAnikaBrandColors.current
        val royaltyBps = (state.royaltyBpsText.toIntOrNull() ?: 1000).coerceIn(0, 2500)
        val saleEth = state.salePriceEthText.toBigDecimalOrNull() ?: BigDecimal.ONE
        val ethUsd = state.ethUsdPriceText.toDoubleOrNull() ?: 2500.0
        val preview = remember(saleEth, royaltyBps, ethUsd, state.recipients) {
            BaseIpRoyaltyContractEngine.calculateRoyaltyDistribution(saleEth, royaltyBps, ethUsd, state.recipients)
        }
        val safeTarget = state.deployedAddress.trim()
            .ifBlank { SmartContractDeploySkillEngine.predictCreateAddress(BaseIpRoyaltyContractEngine.normalizeAddress(state.deployerAddress), state.nonceText.toLongOrNull() ?: 0L) }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, if (preview.isBalanced) brand.emerald.copy(alpha = 0.5f) else MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "2. ERC-2981 Royalty Splits & ABI Calldata Encoder",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.salePriceEthText,
                        onValueChange = { onStateChange(state.copy(salePriceEthText = it)) },
                        label = { Text("Sale Price (ETH)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = state.ethUsdPriceText,
                        onValueChange = { onStateChange(state.copy(ethUsdPriceText = it)) },
                        label = { Text("ETH / USD") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = String.format(
                        Locale.US,
                        "Royalty Pool (%.2f%%): %s ETH ($%,.2f) · Split Check: %d/10,000 bps (%s)",
                        royaltyBps / 100.0,
                        preview.royaltyPoolEth.stripTrailingZeros().toPlainString(),
                        preview.royaltyPoolUsd,
                        preview.totalSplitBps,
                        if (preview.isBalanced) "BALANCED" else "ADJUST TO 10,000",
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (preview.isBalanced) brand.emerald else MaterialTheme.colorScheme.error,
                )
                preview.lines.forEachIndexed { idx, line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${line.label} (${String.format(Locale.US, "%.2f%%", line.shareBps / 100.0)})",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%s ETH ($%,.2f) · %s",
                                    line.payoutEth.stripTrailingZeros().toPlainString(),
                                    line.payoutUsd,
                                    line.walletAddress.take(10) + "…" + line.walletAddress.takeLast(6),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (state.recipients.size > 1) {
                            IconButton(onClick = {
                                val next = state.recipients.filterIndexed { i, _ -> i != idx }
                                BaseIpRoyaltyContractEngine.saveRoyaltyRecipients(context, next)
                                onStateChange(state.copy(recipients = next))
                            }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove ${line.label}", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = state.newRecipientLabel,
                        onValueChange = { onStateChange(state.copy(newRecipientLabel = it)) },
                        label = { Text("Payee Label") },
                        singleLine = true,
                        modifier = Modifier.weight(1.2f),
                    )
                    OutlinedTextField(
                        value = state.newRecipientBps,
                        onValueChange = { onStateChange(state.copy(newRecipientBps = it.filter { c -> c.isDigit() }.take(5))) },
                        label = { Text("bps") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.6f),
                    )
                }
                OutlinedTextField(
                    value = state.newRecipientAddress,
                    onValueChange = { onStateChange(state.copy(newRecipientAddress = it)) },
                    label = { Text("Payee Wallet Address (0x...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val bps = state.newRecipientBps.toIntOrNull() ?: 0
                            if (state.newRecipientLabel.isNotBlank() && bps > 0) {
                                val next = state.recipients + RoyaltyRecipient(
                                    label = state.newRecipientLabel.trim(),
                                    walletAddress = BaseIpRoyaltyContractEngine.normalizeAddress(state.newRecipientAddress),
                                    shareBps = bps,
                                )
                                BaseIpRoyaltyContractEngine.saveRoyaltyRecipients(context, next)
                                onStateChange(state.copy(recipients = next, newRecipientLabel = "", newRecipientAddress = ""))
                            }
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                        Text("Add Payee")
                    }
                    OutlinedButton(
                        onClick = {
                            val defaults = BaseIpRoyaltyContractEngine.defaultRoyaltyRecipients(state.deployerAddress)
                            BaseIpRoyaltyContractEngine.saveRoyaltyRecipients(context, defaults)
                            onStateChange(state.copy(recipients = defaults))
                        },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                    ) {
                        Text("Reset Splits")
                    }
                }
                OutlinedTextField(
                    value = state.mintRecipientAddress,
                    onValueChange = { onStateChange(state.copy(mintRecipientAddress = it)) },
                    label = { Text("Mint / Transfer Recipient (0x...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.mintMetadataUri,
                    onValueChange = { onStateChange(state.copy(mintMetadataUri = it)) },
                    label = { Text("IP Metadata URI (ipfs:// or https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val data = BaseIpRoyaltyContractEngine.encodeMintIpAssetCalldata(
                                state.mintRecipientAddress, state.mintMetadataUri, royaltyBps,
                            )
                            val payload = BaseIpRoyaltyContractEngine.buildWalletSendTxPayload(
                                state.deployerAddress, safeTarget, data,
                            )
                            onCopyText("mintIpAsset calldata", payload)
                            onBanner("Copied Base 8453 mintIpAsset calldata payload.")
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_bip_copy_mint"),
                    ) {
                        Text("mintIpAsset")
                    }
                    OutlinedButton(
                        onClick = {
                            val data = BaseIpRoyaltyContractEngine.encodeSetDefaultRoyaltyCalldata(
                                state.mintRecipientAddress, royaltyBps,
                            )
                            onCopyText("setDefaultRoyalty calldata", data)
                            onBanner("Copied setDefaultRoyalty ABI calldata.")
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("setDefaultRoyalty")
                    }
                    OutlinedButton(
                        onClick = {
                            val wei = saleEth.multiply(BigDecimal("1000000000000000000")).toBigInteger()
                            val data = BaseIpRoyaltyContractEngine.encodeRoyaltyInfoCalldata(BigInteger.ONE, wei)
                            onCopyText("royaltyInfo calldata", data)
                            onBanner("Copied ERC-2981 royaltyInfo(1, saleWei) calldata.")
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("royaltyInfo")
                    }
                    OutlinedButton(
                        onClick = {
                            val data = BaseIpRoyaltyContractEngine.encodeConfigureSplitsCalldata(state.recipients)
                            onCopyText("configureSplits calldata", data)
                            onBanner("Copied configureSplits(address[],uint256[]) calldata.")
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("configureSplits")
                    }
                    OutlinedButton(
                        onClick = {
                            val units = saleEth.multiply(BigDecimal("1000000000000000000")).toBigInteger()
                            val data = BaseIpRoyaltyContractEngine.encodeErc20TransferCalldata(state.mintRecipientAddress, units)
                            onCopyText("ERC-20 transfer calldata", data)
                            onBanner("Copied ERC-20 transfer(address,uint256) calldata.")
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text("transfer (ERC-20)")
                    }
                }
            }
        }
    }

    item(key = "bip_chain_card") {
        val context = LocalContext.current
        val brand = LocalAnikaBrandColors.current
        val accent = if (state.chainSummary.isIntact) brand.emerald else MaterialTheme.colorScheme.error
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = if (state.chainSummary.isIntact) Icons.Filled.VerifiedUser else Icons.Filled.ErrorOutline,
                        contentDescription = "Base IP contract chain status",
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = state.chainSummary.message,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                    )
                }
                Text(
                    text = "Head: ${state.chainSummary.headHash}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        val verified = BaseIpRoyaltyContractEngine.verifyDeployChain(context)
                        onStateChange(state.copy(chainSummary = verified))
                        onBanner(verified.message)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("btn_bip_verify_chain"),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("Verify Base 8453 Ledger", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }

    items(state.records.reversed(), key = { "bip_rec_${it.recordId}" }) { rec ->
        BaseDeployRecordCard(
            record = rec,
            onCopySol = {
                onCopyText(rec.kind.fileName, rec.soliditySource)
                onBanner("Copied ${rec.recordId} Solidity source.")
            },
            onCopyTx = {
                onCopyText("${rec.recordId} Tx JSON", rec.callPayloadJson)
                onBanner("Copied ${rec.recordId} deploy transaction payload.")
            },
            onShare = { context ->
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Base 8453 IP Contract — ${rec.contractName}")
                    putExtra(Intent.EXTRA_TEXT, rec.soliditySource)
                }
                runCatching { context.startActivity(Intent.createChooser(share, "Share ${rec.contractName}")) }
            },
        )
    }
}

@Composable
private fun BaseDeployRecordCard(
    record: BaseContractDeployRecord,
    onCopySol: () -> Unit,
    onCopyTx: () -> Unit,
    onShare: (Context) -> Unit,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${record.recordId} · ${record.contractName} (${record.symbol})",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = brand.emerald,
                    modifier = Modifier.weight(1f),
                )
                Row {
                    IconButton(onClick = onCopySol) {
                        Icon(Icons.Filled.Code, contentDescription = "Copy ${record.recordId} Solidity", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onCopyTx) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ${record.recordId} Tx JSON", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onShare(context) }) {
                        Icon(Icons.Filled.Share, contentDescription = "Share ${record.recordId}", modifier = Modifier.size(18.dp))
                    }
                }
            }
            Text(
                text = "${record.kind.standardLabel} · Chain ${record.chainId} · Royalty ${String.format(Locale.US, "%.2f%%", record.royaltyBps / 100.0)}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "Predicted: ${record.predictedAddress}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (record.deployedAddress.isNotBlank()) {
                Text(
                    text = "Deployed: ${record.deployedAddress}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = brand.cyan,
                )
            }
            if (record.linkedPermissionId.isNotBlank()) {
                Text(
                    text = "Linked Permission: ${record.linkedPermissionId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = brand.cyan,
                )
            }
            Text(
                text = "SHA-256: ${record.recordSha256}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
