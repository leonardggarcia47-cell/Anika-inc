package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AnikaSeedData
import com.example.data.model.FinOsRailKind
import com.example.finos.AnikaFinOsUiState
import com.example.finos.AutoBankToolKind
import com.example.finos.AutoBankToolMode
import com.example.finos.AutomatedBankingReadWriteEngine
import com.example.finos.BankSkillsAndWritePermissionsEngine
import com.example.finos.BankWritePermissionInput
import com.example.finos.BankWriteScope
import com.example.ui.theme.LocalAnikaBrandColors
import com.example.wallet.BASE_MAINNET_CHAIN_ID
import com.example.wallet.BaseIpContractKind
import com.example.wallet.BaseIpRoyaltyContractEngine
import com.example.wallet.BaseLiveRpcSnapshot
import com.example.wallet.BaseWalletConnectionUtilities
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.SmartContractDeploySkillEngine
import com.example.wallet.WalletConnectionEventType
import kotlinx.coroutines.launch
import java.math.BigInteger
import java.util.Locale

private enum class BaseDeployAutoBankSubTab(val label: String, val tag: String) {
    DEPLOY_8453("Deploy Contracts", "bdab_tab_deploy"),
    WALLET_UTILS("Wallet Connect", "bdab_tab_wallet"),
    AUTO_BANK_READ("Auto Bank (Read)", "bdab_tab_read"),
    AUTO_BANK_WRITE("Auto Bank (Write)", "bdab_tab_write"),
}

@Composable
fun BaseDeployAndAutoBankSection(
    finOsState: AnikaFinOsUiState,
    onCopyText: (String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onExecuteTreasuryTransfer: (String, String, Double, String) -> Unit,
    onExecutePayment: (String, String, String, Double, FinOsRailKind, String, String) -> Unit,
    onPayGarciaRoyalty: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val brand = LocalAnikaBrandColors.current
    val scope = rememberCoroutineScope()

    var activeSubTab by remember { mutableStateOf(BaseDeployAutoBankSubTab.DEPLOY_8453) }
    var bannerMsg by remember { mutableStateOf<String?>(null) }

    // --- Tab 1: Base 8453 Contract Deploy state ---
    var selectedContractKind by remember { mutableStateOf(BaseIpContractKind.ERC721_IP_ROYALTY) }
    var contractName by remember { mutableStateOf("AnikaBaseIpToken") }
    var contractSymbol by remember { mutableStateOf("ANIKAIP") }
    var deployerAddr by remember { mutableStateOf(LeonardGarciaRegistry.VALIDATOR_ADDRESS) }
    var nonceInput by remember { mutableStateOf("0") }
    var saltLabelInput by remember { mutableStateOf("anika-ip-8453-v1") }
    var royaltyBpsInput by remember { mutableStateOf("1000") }
    var isInspectingRpc by remember { mutableStateOf(false) }
    var rpcSnapshot by remember { mutableStateOf<BaseLiveRpcSnapshot?>(null) }
    var deployBundlePreview by remember { mutableStateOf<String?>(null) }
    var calldataPreview by remember { mutableStateOf<String?>(null) }
    var deployRecords by remember { mutableStateOf(BaseIpRoyaltyContractEngine.loadDeploymentRecords(context)) }
    var deployChainSummary by remember { mutableStateOf(BaseIpRoyaltyContractEngine.verifyDeployChain(context)) }

    // --- Tab 2: Wallet Connection Utilities state ---
    var walletAddrInput by remember { mutableStateOf(LeonardGarciaRegistry.VALIDATOR_ADDRESS) }
    var connectedChainIdInput by remember { mutableStateOf("8453") }
    var walletInstalledSwitch by remember { mutableStateOf(true) }
    var walletConnectedSwitch by remember { mutableStateOf(true) }
    var siweNonceInput by remember { mutableStateOf("anika8453session01") }
    var signatureHexInput by remember { mutableStateOf("") }
    var siweMessagePreview by remember { mutableStateOf<String?>(null) }
    var eip681UriPreview by remember { mutableStateOf<String?>(null) }
    var switchJsonPreview by remember { mutableStateOf<String?>(null) }
    var walletSigStatus by remember { mutableStateOf<String?>(null) }
    var walletEvents by remember { mutableStateOf(BaseWalletConnectionUtilities.loadWalletConnectionEvents(context)) }
    var walletChainSummary by remember { mutableStateOf(BaseWalletConnectionUtilities.verifyWalletConnectionChain(context)) }

    // --- Tab 3: Auto Bank READ state ---
    var readRoutingInput by remember { mutableStateOf("021000021") }
    var readCounterpartyInput by remember { mutableStateOf("Garcia Sounds Distribution LLC") }
    var readCountryInput by remember { mutableStateOf("US") }
    var camtCsvInput by remember { mutableStateOf("12500.00, 4500.00, 3000.00") }
    var camtExpectedInput by remember { mutableStateOf("20000.00") }
    var railAmountInput by remember { mutableStateOf("25000.00") }
    var railUrgent by remember { mutableStateOf(true) }
    var readSummaryJson by remember { mutableStateOf<String?>(null) }

    // --- Tab 4: Auto Bank WRITE state ---
    var grants by remember { mutableStateOf(BankSkillsAndWritePermissionsEngine.loadWritePermissions(context)) }
    var selectedGrantId by remember { mutableStateOf(grants.firstOrNull { it.status == "ACTIVE" }?.grantId ?: "") }
    val writeTools = remember { AutoBankToolKind.entries.filter { it.mode == AutoBankToolMode.WRITE } }
    var selectedWriteTool by remember { mutableStateOf(AutoBankToolKind.WRITE_TREASURY_LIQUIDITY_SWEEP) }
    var writeAmountInput by remember { mutableStateOf("1500.00") }
    var writeCounterpartyInput by remember { mutableStateOf("Garcia Sounds Royalty Pool") }
    var writeCountryInput by remember { mutableStateOf("US") }
    var writeDestInput by remember { mutableStateOf("121000358") }
    var writeArtifactPreview by remember { mutableStateOf<String?>(null) }
    var writeOutcomeLabel by remember { mutableStateOf<String?>(null) }
    var writeAuthorized by remember { mutableStateOf<Boolean?>(null) }
    var autoBankHistory by remember { mutableStateOf(AutomatedBankingReadWriteEngine.loadExecutionHistory(context)) }
    var autoBankChainSummary by remember { mutableStateOf(AutomatedBankingReadWriteEngine.verifyAutomatedBankingChain(context)) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("base_deploy_auto_bank_section"),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RocketLaunch,
                        contentDescription = "Base Mainnet Deploy and Automated Banking Console",
                        tint = brand.cyan,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Base 8453 Deploy, Wallet & Automated Banking (R/W)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BaseDeployAutoBankSubTab.entries.forEach { tab ->
                        FilterChip(
                            selected = activeSubTab == tab,
                            onClick = { activeSubTab = tab },
                            label = { Text(tab.label, maxLines = 1) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag(tab.tag),
                        )
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("bdab_lazy_list"),
        ) {
            bannerMsg?.let { msg ->
                item(key = "bdab_banner") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = brand.emeraldContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bdab_status_banner"),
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

            when (activeSubTab) {
                BaseDeployAutoBankSubTab.DEPLOY_8453 -> {
                    val safeNonce = nonceInput.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                    val safeBps = royaltyBpsInput.toIntOrNull()?.coerceIn(0, 2500) ?: 1000
                    val safeDeployer = BaseIpRoyaltyContractEngine.normalizeAddress(deployerAddr)
                    val initCode = BaseIpRoyaltyContractEngine.appendOwnerRoyaltyConstructorArgs(
                        baseInitCodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
                        ownerAddress = safeDeployer,
                        royaltyBps = safeBps,
                    )
                    val createAddr = SmartContractDeploySkillEngine.predictCreateAddress(safeDeployer, safeNonce)
                    val create2Pred = BaseIpRoyaltyContractEngine.predictCreate2Address(
                        deployerAddress = safeDeployer,
                        saltLabelOrHex = saltLabelInput,
                        initCodeHex = initCode,
                    )
                    val feeEstimate = BaseIpRoyaltyContractEngine.estimateDeploymentCost(initCode)

                    item(key = "bdab_deploy_kind_row") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "BASE MAINNET (8453) • SMART CONTRACT DEPLOYER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    BaseIpContractKind.entries.forEach { k ->
                                        FilterChip(
                                            selected = selectedContractKind == k,
                                            onClick = {
                                                selectedContractKind = k
                                                contractName = k.fileName.removeSuffix(".sol")
                                                contractSymbol = k.defaultSymbol
                                            },
                                            label = { Text(k.shortCode) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("bdab_kind_${k.name}"),
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = contractName,
                                    onValueChange = { contractName = it },
                                    label = { Text("Contract Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bdab_contract_name_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = contractSymbol,
                                        onValueChange = { contractSymbol = it },
                                        label = { Text("Symbol") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("bdab_contract_symbol_input"),
                                    )
                                    OutlinedTextField(
                                        value = royaltyBpsInput,
                                        onValueChange = { royaltyBpsInput = it },
                                        label = { Text("Royalty BPS") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("bdab_royalty_bps_input"),
                                    )
                                }
                                OutlinedTextField(
                                    value = deployerAddr,
                                    onValueChange = { deployerAddr = it },
                                    label = { Text("Deployer Address (Base 8453)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bdab_deployer_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = nonceInput,
                                        onValueChange = { nonceInput = it },
                                        label = { Text("Nonce") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.38f).testTag("bdab_nonce_input"),
                                    )
                                    OutlinedTextField(
                                        value = saltLabelInput,
                                        onValueChange = { saltLabelInput = it },
                                        label = { Text("CREATE2 Salt Label") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.62f).testTag("bdab_salt_input"),
                                    )
                                }
                            }
                        }
                    }

                    item(key = "bdab_deploy_predictions") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth().testTag("bdab_deploy_predictions_card"),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "DETERMINISTIC ADDRESSES & EIP-1559 GAS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.emerald,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text("CREATE ($safeNonce): $createAddr", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                Text("CREATE2: ${create2Pred.predictedAddress}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                Text("Salt32: ${create2Pred.saltHex32}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                Text(feeEstimate.summary, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    item(key = "bdab_deploy_actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    isInspectingRpc = true
                                    scope.launch {
                                        val res = BaseIpRoyaltyContractEngine.inspectBaseMainnetLive(safeDeployer)
                                        isInspectingRpc = false
                                        res.fold(
                                            onSuccess = { snap ->
                                                rpcSnapshot = snap
                                                nonceInput = snap.deployerNonce.toString()
                                                bannerMsg = "Live Base 8453 RPC OK: gas=${snap.gasGwei} gwei, nonce=${snap.deployerNonce}"
                                            },
                                            onFailure = { err ->
                                                bannerMsg = "Base RPC check note: ${err.message ?: "offline fallback active"}"
                                            },
                                        )
                                    }
                                },
                                enabled = !isInspectingRpc,
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bdab_deploy_rpc_btn"),
                            ) {
                                if (isInspectingRpc) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Text("  Inspect Base Mainnet (8453) RPC")
                            }

                            Button(
                                onClick = {
                                    val recipients = BaseIpRoyaltyContractEngine.loadRoyaltyRecipients(context)
                                    val (rec, all) = BaseIpRoyaltyContractEngine.saveDeploymentRecord(
                                        context = context,
                                        kind = selectedContractKind,
                                        contractName = contractName,
                                        symbol = contractSymbol,
                                        deployerAddress = safeDeployer,
                                        nonce = safeNonce,
                                        royaltyBps = safeBps,
                                        recipients = recipients,
                                        linkedPermissionId = selectedGrantId.ifBlank { "BASE_DEPLOY_OPS" },
                                        deployedAddress = create2Pred.predictedAddress,
                                    )
                                    deployRecords = all
                                    deployChainSummary = BaseIpRoyaltyContractEngine.verifyDeployChain(context)
                                    deployBundlePreview = BaseIpRoyaltyContractEngine.buildBaseDeploymentPackageJson(
                                        kind = selectedContractKind,
                                        contractName = contractName,
                                        symbol = contractSymbol,
                                        deployerAddress = safeDeployer,
                                        nonce = safeNonce,
                                        saltLabel = saltLabelInput,
                                        royaltyBps = safeBps,
                                        recipients = recipients,
                                    )
                                    bannerMsg = "Staged ${rec.contractName} (${rec.recordId}) for Base 8453."
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bdab_deploy_stage_btn"),
                            ) {
                                Icon(Icons.Filled.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  Stage & Export Base 8453 Deploy Bundle")
                            }

                            OutlinedButton(
                                onClick = {
                                    calldataPreview = when (selectedContractKind) {
                                        BaseIpContractKind.ERC721_IP_ROYALTY ->
                                            BaseIpRoyaltyContractEngine.encodeMintIpAssetCalldata(
                                                recipient = safeDeployer,
                                                metadataUri = "ipfs://anika-ip-8453/asset.json",
                                                royaltyBps = safeBps,
                                            )
                                        BaseIpContractKind.ERC20_IP_UTILITY ->
                                            BaseIpRoyaltyContractEngine.encodeErc20TransferCalldata(
                                                to = safeDeployer,
                                                amountUnits = BigInteger("100000000000000000000"),
                                            )
                                        BaseIpContractKind.ROYALTY_SPLITTER ->
                                            BaseIpRoyaltyContractEngine.encodeDistributeRoyaltiesCalldata()
                                    }
                                    onCopyText("Base 8453 Calldata", calldataPreview.orEmpty())
                                    bannerMsg = "Generated & copied ${selectedContractKind.shortCode} Base 8453 calldata."
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bdab_deploy_calldata_btn"),
                            ) {
                                Icon(Icons.Filled.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  Generate & Copy IP/Royalty Calldata")
                            }
                        }
                    }

                    rpcSnapshot?.let { snap ->
                        item(key = "bdab_rpc_snap") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth().testTag("bdab_rpc_snap_card"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("RPC Live (${snap.rpcEndpoint})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    Text("Gas=${snap.gasGwei} gwei • Nonce=${snap.deployerNonce} • Bal=${snap.deployerBalanceEth} ETH", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }

                    deployBundlePreview?.let { bundle ->
                        item(key = "bdab_deploy_bundle_card") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth().testTag("bdab_deploy_bundle_card"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("BASE 8453 DEPLOYMENT PACKAGE", style = MaterialTheme.typography.labelSmall, color = brand.cyan, fontWeight = FontWeight.Bold)
                                        IconButton(
                                            onClick = { onCopyText("Base Deploy Bundle", bundle) },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy deploy bundle JSON")
                                        }
                                    }
                                    Text(bundle.take(550), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }
                    }

                    calldataPreview?.let { cd ->
                        item(key = "bdab_calldata_card") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth().testTag("bdab_calldata_card"),
                            ) {
                                Text(
                                    text = "ABI Calldata: $cd",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }

                    item(key = "bdab_deploy_chain_card") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth().testTag("bdab_deploy_chain_card"),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Base 8453 Deployment Audit (${deployRecords.size} records)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                Text(deployChainSummary.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                BaseDeployAutoBankSubTab.WALLET_UTILS -> {
                    val chainIdLong = connectedChainIdInput.toLongOrNull() ?: 0L
                    val readiness = BaseWalletConnectionUtilities.evaluateWalletSessionReadiness(
                        walletAddress = walletAddrInput,
                        connectedChainId = chainIdLong,
                        coinbaseWalletInstalled = walletInstalledSwitch,
                        walletConnected = walletConnectedSwitch,
                    )

                    item(key = "bdab_wallet_card") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.cyan.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "NON-CUSTODIAL BASE 8453 WALLET UTILITIES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.cyan,
                                    fontWeight = FontWeight.Bold,
                                )
                                OutlinedTextField(
                                    value = walletAddrInput,
                                    onValueChange = { walletAddrInput = it },
                                    label = { Text("Connected Base Wallet Address (0x...)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bdab_wallet_addr_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = connectedChainIdInput,
                                        onValueChange = { connectedChainIdInput = it },
                                        label = { Text("Chain ID") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.45f).testTag("bdab_wallet_chain_input"),
                                    )
                                    OutlinedTextField(
                                        value = siweNonceInput,
                                        onValueChange = { siweNonceInput = it },
                                        label = { Text("SIWE Nonce") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.55f).testTag("bdab_wallet_nonce_input"),
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Coinbase Wallet (org.toshi) Installed", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = walletInstalledSwitch, onCheckedChange = { walletInstalledSwitch = it })
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Active Signer Session Linked", style = MaterialTheme.typography.bodySmall)
                                    Switch(checked = walletConnectedSwitch, onCheckedChange = { walletConnectedSwitch = it })
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (readiness.readyScorePct >= 85) brand.emeraldContainer else brand.amberContainer,
                                    modifier = Modifier.fillMaxWidth().testTag("bdab_wallet_readiness_card"),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "Readiness Score: ${readiness.readyScorePct}% • On Base 8453: ${readiness.isOnBaseMainnet}",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                        Text(readiness.summary, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bdab_wallet_actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val (_, all) = BaseWalletConnectionUtilities.recordWalletConnectionEvent(
                                        context = context,
                                        eventType = WalletConnectionEventType.SESSION_CHECK,
                                        walletAddress = walletAddrInput,
                                        chainId = chainIdLong,
                                        detail = readiness.summary,
                                    )
                                    walletEvents = all
                                    walletChainSummary = BaseWalletConnectionUtilities.verifyWalletConnectionChain(context)
                                    bannerMsg = "Wallet diagnostic logged (Score ${readiness.readyScorePct}%)."
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bdab_wallet_check_btn"),
                            ) {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  Run Session Check & Record Audit")
                            }

                            Button(
                                onClick = {
                                    val siwe = BaseWalletConnectionUtilities.buildEip4361SiweMessage(
                                        walletAddress = walletAddrInput,
                                        nonce = siweNonceInput,
                                        chainId = BASE_MAINNET_CHAIN_ID,
                                    )
                                    val uri = BaseWalletConnectionUtilities.buildEip681Uri(
                                        targetContractOrRecipient = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                                        chainId = BASE_MAINNET_CHAIN_ID,
                                        erc20Recipient = walletAddrInput,
                                        tokenAmountUnits = BigInteger("10000000000000000000"),
                                    )
                                    siweMessagePreview = siwe
                                    eip681UriPreview = uri
                                    val (_, all) = BaseWalletConnectionUtilities.recordWalletConnectionEvent(
                                        context = context,
                                        eventType = WalletConnectionEventType.EIP681_URI_GENERATED,
                                        walletAddress = walletAddrInput,
                                        chainId = BASE_MAINNET_CHAIN_ID,
                                        detail = uri,
                                        payloadContent = "$siwe\n$uri",
                                    )
                                    walletEvents = all
                                    walletChainSummary = BaseWalletConnectionUtilities.verifyWalletConnectionChain(context)
                                    bannerMsg = "Generated Base 8453 SIWE challenge & EIP-681 URI."
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bdab_wallet_siwe_eip681_btn"),
                            ) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  Build EIP-4361 SIWE & EIP-681 URI")
                            }

                            OutlinedButton(
                                onClick = {
                                    val switchJson = BaseWalletConnectionUtilities.buildSwitchOrAddBaseChainRpcJson()
                                    val watchJson = BaseWalletConnectionUtilities.buildWatchAssetRpcJson(
                                        contractAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                                        symbol = "ANIKA",
                                    )
                                    switchJsonPreview = "$switchJson\n\n$watchJson"
                                    onCopyText("Base 8453 Wallet RPC", switchJsonPreview.orEmpty())
                                    bannerMsg = "Built & copied Base 8453 switchChain + watchAsset JSON."
                                },
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bdab_wallet_switch_json_btn"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("  Build Switch-Base-8453 & Watch \$ANIKA JSON")
                            }
                        }
                    }

                    item(key = "bdab_wallet_sig_verify_box") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = signatureHexInput,
                                    onValueChange = { signatureHexInput = it },
                                    label = { Text("Paste EIP-191 65-Byte Hex Signature (0x...)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bdab_wallet_sig_input"),
                                )
                                Button(
                                    onClick = {
                                        val msgToVerify = siweMessagePreview ?: BaseWalletConnectionUtilities.buildEip4361SiweMessage(
                                            walletAddress = walletAddrInput,
                                            nonce = siweNonceInput,
                                        )
                                        val res = BaseWalletConnectionUtilities.verifySiwePersonalSignature(
                                            message = msgToVerify,
                                            signatureHex = signatureHexInput,
                                            expectedAddress = walletAddrInput,
                                        )
                                        walletSigStatus = if (res.isValid) {
                                            "VERIFIED Signer=${res.recoveredAddress} (TreasuryMatch=${res.matchesAnikaTreasury})"
                                        } else {
                                            "FAILED: ${res.errorMessage}"
                                        }
                                        bannerMsg = walletSigStatus
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bdab_wallet_verify_sig_btn"),
                                ) {
                                    Text("Verify EIP-191 Wallet Signature")
                                }
                                walletSigStatus?.let { st ->
                                    Text(st, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("bdab_wallet_sig_result"))
                                }
                            }
                        }
                    }

                    siweMessagePreview?.let { siwe ->
                        item(key = "bdab_wallet_siwe_preview") {
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().testTag("bdab_wallet_siwe_card")) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("EIP-4361 SIWE Challenge (Base 8453)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                                    Text(siwe, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                    eip681UriPreview?.let { uri ->
                                        Text("EIP-681 URI: $uri", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                        }
                    }

                    switchJsonPreview?.let { sj ->
                        item(key = "bdab_wallet_switch_preview") {
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth().testTag("bdab_wallet_switch_card")) {
                                Text(sj.take(650), style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace, modifier = Modifier.padding(12.dp))
                            }
                        }
                    }

                    item(key = "bdab_wallet_audit_footer") {
                        Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Wallet Session Chain (${walletEvents.size} events)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                Text(walletChainSummary.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                BaseDeployAutoBankSubTab.AUTO_BANK_READ -> {
                    item(key = "bdab_read_header") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.emerald.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "AUTOMATED BANKING • SAFE READ TOOLS (ZERO MUTATION)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.emerald,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(AutomatedBankingReadWriteEngine.NOTICE, style = MaterialTheme.typography.bodySmall)
                                Button(
                                    onClick = {
                                        val res = AutomatedBankingReadWriteEngine.readLiquidityAndCashflow(context, finOsState)
                                        readSummaryJson = res.summaryReport
                                        autoBankHistory = res.updatedHistory
                                        autoBankChainSummary = AutomatedBankingReadWriteEngine.verifyAutomatedBankingChain(context)
                                        bannerMsg = "Liquidity Read OK: $${String.format(Locale.US, "%,.2f", res.liquidityTotalUsd)}"
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bdab_read_liquidity_btn"),
                                ) {
                                    Text("1. Read FinOS Liquidity & Cashflow Snapshot")
                                }
                            }
                        }
                    }

                    item(key = "bdab_read_compliance") {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("2. Routing (ABA/IBAN/BIC) & OFAC Compliance Dossier", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                OutlinedTextField(
                                    value = readRoutingInput,
                                    onValueChange = { readRoutingInput = it },
                                    label = { Text("ABA Routing / IBAN / BIC") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bdab_read_routing_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = readCounterpartyInput,
                                        onValueChange = { readCounterpartyInput = it },
                                        label = { Text("Counterparty") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.7f).testTag("bdab_read_counterparty_input"),
                                    )
                                    OutlinedTextField(
                                        value = readCountryInput,
                                        onValueChange = { readCountryInput = it },
                                        label = { Text("Country") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.3f).testTag("bdab_read_country_input"),
                                    )
                                }
                                Button(
                                    onClick = {
                                        val res = AutomatedBankingReadWriteEngine.readRoutingAndComplianceDossier(
                                            context = context,
                                            routingOrIbanOrBic = readRoutingInput,
                                            counterpartyName = readCounterpartyInput,
                                            countryCode = readCountryInput,
                                        )
                                        readSummaryJson = res.summaryReport
                                        autoBankHistory = res.updatedHistory
                                        autoBankChainSummary = AutomatedBankingReadWriteEngine.verifyAutomatedBankingChain(context)
                                        bannerMsg = res.record.outcomeLabel
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bdab_read_compliance_btn"),
                                ) {
                                    Text("Read Routing & OFAC Dossier")
                                }
                            }
                        }
                    }

                    item(key = "bdab_read_camt_and_rails") {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("3. CAMT.053 Reconcile & 4. Optimal Rail Router", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                OutlinedTextField(
                                    value = camtCsvInput,
                                    onValueChange = { camtCsvInput = it },
                                    label = { Text("Statement Line Amounts CSV") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bdab_read_camt_csv_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = camtExpectedInput,
                                        onValueChange = { camtExpectedInput = it },
                                        label = { Text("Expected USD") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("bdab_read_camt_expected_input"),
                                    )
                                    OutlinedTextField(
                                        value = railAmountInput,
                                        onValueChange = { railAmountInput = it },
                                        label = { Text("Rail Quote USD") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("bdab_read_rail_amount_input"),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = {
                                            val exp = camtExpectedInput.toDoubleOrNull() ?: 0.0
                                            val res = AutomatedBankingReadWriteEngine.readCamt053ReconciliationAudit(
                                                context = context,
                                                statementAmountsCsv = camtCsvInput,
                                                expectedTotalUsd = exp,
                                            )
                                            readSummaryJson = res.summaryReport
                                            autoBankHistory = res.updatedHistory
                                            autoBankChainSummary = AutomatedBankingReadWriteEngine.verifyAutomatedBankingChain(context)
                                            bannerMsg = res.record.targetSummary
                                        },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bdab_read_camt_btn"),
                                    ) {
                                        Text("Reconcile CAMT.053")
                                    }
                                    Button(
                                        onClick = {
                                            val amt = railAmountInput.toDoubleOrNull() ?: 25_000.0
                                            val res = AutomatedBankingReadWriteEngine.readOptimalPaymentRailQuotes(
                                                context = context,
                                                amountUsd = amt,
                                                urgent = railUrgent,
                                            )
                                            readSummaryJson = res.summaryReport
                                            autoBankHistory = res.updatedHistory
                                            autoBankChainSummary = AutomatedBankingReadWriteEngine.verifyAutomatedBankingChain(context)
                                            bannerMsg = res.record.targetSummary
                                        },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bdab_read_rail_btn"),
                                    ) {
                                        Text("Quote Best Rail")
                                    }
                                }
                            }
                        }
                    }

                    readSummaryJson?.let { json ->
                        item(key = "bdab_read_report_card") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth().testTag("bdab_read_report_card"),
                            ) {
                                Text(
                                    text = json.take(800),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }

                BaseDeployAutoBankSubTab.AUTO_BANK_WRITE -> {
                    item(key = "bdab_write_grant_bar") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, brand.amber.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "WRITE PERMISSION GATE (ESIGN + CAPS + OFAC)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brand.amber,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "Active Grants: ${grants.count { it.status == "ACTIVE" }} • Selected: ${selectedGrantId.ifBlank { "NONE" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.testTag("bdab_write_grant_status"),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    grants.forEach { g ->
                                        FilterChip(
                                            selected = selectedGrantId == g.grantId,
                                            onClick = { selectedGrantId = g.grantId },
                                            label = { Text("${g.grantId} (${g.status})") },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            val issued = BankSkillsAndWritePermissionsEngine.createWritePermission(
                                                context = context,
                                                input = BankWritePermissionInput(
                                                    grantorName = "Leonard Garcia (CEO)",
                                                    granteeOrAgentName = "ANIKA Auto Banking Agent",
                                                    allowedScopes = setOf(
                                                        BankWriteScope.TREASURY_TRANSFER_WRITE,
                                                        BankWriteScope.FEDNOW_ISO_WRITE,
                                                        BankWriteScope.NACHA_ACH_WRITE,
                                                        BankWriteScope.ROYALTY_DISBURSAL_WRITE,
                                                        BankWriteScope.BASE_USDC_WRITE,
                                                    ),
                                                    maxSingleTransferUsd = 50_000.0,
                                                    dailyLimitUsd = 200_000.0,
                                                    esignIntentConfirmed = true,
                                                    dualControlRequired = false,
                                                    memoNote = "Full Automated Banking R/W Mandate",
                                                ),
                                            )
                                            issued.onSuccess { grant ->
                                                grants = BankSkillsAndWritePermissionsEngine.loadWritePermissions(context)
                                                selectedGrantId = grant.grantId
                                                bannerMsg = "Issued active write grant ${grant.grantId}."
                                            }
                                        },
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bdab_write_quick_grant_btn"),
                                    ) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text("  Authorize Grant")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (selectedGrantId.isNotBlank()) {
                                                grants = BankSkillsAndWritePermissionsEngine.revokeWritePermission(context, selectedGrantId)
                                                bannerMsg = "Revoked write grant $selectedGrantId."
                                            }
                                        },
                                        enabled = selectedGrantId.isNotBlank(),
                                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("bdab_write_revoke_btn"),
                                    ) {
                                        Text("Revoke Selected")
                                    }
                                }
                            }
                        }
                    }

                    item(key = "bdab_write_executor") {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("SELECT AUTOMATED WRITE TOOL", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    writeTools.forEach { wt ->
                                        FilterChip(
                                            selected = selectedWriteTool == wt,
                                            onClick = { selectedWriteTool = wt },
                                            label = { Text(wt.shortLabel) },
                                            modifier = Modifier.minimumInteractiveComponentSize().testTag("bdab_write_tool_${wt.name}"),
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = writeAmountInput,
                                    onValueChange = { writeAmountInput = it },
                                    label = { Text("Amount (USD)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bdab_write_amount_input"),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = writeCounterpartyInput,
                                        onValueChange = { writeCounterpartyInput = it },
                                        label = { Text("Counterparty") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.7f).testTag("bdab_write_counterparty_input"),
                                    )
                                    OutlinedTextField(
                                        value = writeCountryInput,
                                        onValueChange = { writeCountryInput = it },
                                        label = { Text("Country") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.3f).testTag("bdab_write_country_input"),
                                    )
                                }
                                OutlinedTextField(
                                    value = writeDestInput,
                                    onValueChange = { writeDestInput = it },
                                    label = { Text("Destination ABA / Account / 0x Wallet") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("bdab_write_dest_input"),
                                )
                                Button(
                                    onClick = {
                                        val amt = writeAmountInput.toDoubleOrNull() ?: 0.0
                                        val res = AutomatedBankingReadWriteEngine.executeAutomatedWriteTool(
                                            context = context,
                                            tool = selectedWriteTool,
                                            grantId = selectedGrantId.ifBlank { null },
                                            amountUsd = amt,
                                            destinationRoutingOrBic = writeDestInput,
                                            destinationAccountOrWallet = writeDestInput,
                                            counterpartyName = writeCounterpartyInput,
                                            countryCode = writeCountryInput,
                                        )
                                        writeAuthorized = res.authorized
                                        writeOutcomeLabel = res.record.outcomeLabel
                                        writeArtifactPreview = buildString {
                                            appendLine(res.artifactBody)
                                            res.eip681Uri?.let { appendLine("EIP-681: $it") }
                                            res.calldataHex?.let { appendLine("Calldata: $it") }
                                        }
                                        grants = res.updatedGrants
                                        autoBankHistory = res.updatedHistory
                                        autoBankChainSummary = AutomatedBankingReadWriteEngine.verifyAutomatedBankingChain(context)
                                        if (res.authorized) {
                                            when (selectedWriteTool) {
                                                AutoBankToolKind.WRITE_TREASURY_LIQUIDITY_SWEEP -> {
                                                    val src = finOsState.treasuryAccounts.firstOrNull()?.accountId
                                                    val dst = finOsState.treasuryAccounts.drop(1).firstOrNull()?.accountId
                                                    if (src != null && dst != null) {
                                                        onExecuteTreasuryTransfer(src, dst, amt, "AutoBank ${res.record.execId}")
                                                    }
                                                }
                                                AutoBankToolKind.WRITE_PROFIT_ROYALTY_WATERFALL -> {
                                                    finOsState.royaltyStatements.firstOrNull { !it.payoutStatus.equals("PAID", true) }?.let {
                                                        onPayGarciaRoyalty(it.statementId)
                                                    }
                                                }
                                                else -> {
                                                    val acctId = finOsState.treasuryAccounts.firstOrNull()?.accountId
                                                    if (acctId != null) {
                                                        onExecutePayment(
                                                            "anika_operating",
                                                            acctId,
                                                            writeCounterpartyInput,
                                                            amt,
                                                            if (selectedWriteTool == AutoBankToolKind.WRITE_BASE_8453_USDC_INTENT) FinOsRailKind.BASE_CHAIN_8453 else FinOsRailKind.EXTERNAL_BANK_RAIL,
                                                            selectedWriteTool.shortLabel,
                                                            "AutoBank ${res.record.execId}",
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        bannerMsg = res.record.outcomeLabel
                                    },
                                    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("bdab_write_execute_btn"),
                                ) {
                                    Text("Execute Guarded Automated Write Tool")
                                }
                            }
                        }
                    }

                    writeOutcomeLabel?.let { lbl ->
                        item(key = "bdab_write_outcome_card") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (writeAuthorized == true) brand.emeraldContainer else MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth().testTag("bdab_write_outcome_card"),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(lbl, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                                    writeArtifactPreview?.let { art ->
                                        Text(art.take(700), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(autoBankHistory.take(4), key = { it.execId }) { item ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth().testTag("bdab_history_${item.execId}"),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${item.mode.name} • ${item.tool.shortLabel} (${item.outcomeLabel})",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Text(item.targetSummary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item(key = "bdab_chain_footer") {
                Text(
                    text = "Audit Integrity: ${autoBankChainSummary.message}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.testTag("bdab_chain_footer"),
                )
            }
        }
    }
}
