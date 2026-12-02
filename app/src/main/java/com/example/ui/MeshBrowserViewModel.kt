package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.OnchainDeploymentRecord
import com.example.data.model.TradingSkill
import com.example.data.repository.AnikaRepository
import com.example.wallet.BaseMeshTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BellevueLamborghiniVehicle
import com.example.wallet.ContractPreflightReport
import com.example.wallet.ContractTemplateType
import com.example.wallet.ContractVerificationSnapshot
import com.example.wallet.EtherscanAndMeshClient
import com.example.wallet.EtherscanTxSummary
import com.example.wallet.FirebaseMeshAiConciergeClient
import com.example.wallet.FirebaseSmartContractSkillGenerator
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.HttpEtherscanAndMeshClient
import com.example.wallet.IntegratedTokenSpec
import com.example.wallet.InventoryFilterGroup
import com.example.wallet.LeonardContractSpec
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.MeshAiConciergeClient
import com.example.wallet.MeshKeyPrefsStore
import com.example.wallet.MeshNodeConfig
import com.example.wallet.SidebarAiMessage
import com.example.wallet.SmartContractDeploySkill
import com.example.wallet.SmartContractDeploySkillEngine
import com.example.wallet.SmartContractSkillGeneratorClient
import com.example.wallet.TokenBalanceSnapshot
import com.example.wallet.WalletVerificationClient
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

data class BrowserWalletUiState(
    val activeAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    val isRefreshingPortfolio: Boolean = false,
    val tokenBalances: List<TokenBalanceSnapshot> = emptyList(),
    val contractVerifications: List<ContractVerificationSnapshot> = emptyList(),
    val etherscanTxs: List<EtherscanTxSummary> = emptyList(),
    val isFetchingEtherscanTxs: Boolean = false,
    val inspectedContractTitle: String? = null,
    val inspectedContractAbi: String? = null,
    val isDeployingOrSending: Boolean = false,
    val lastActionMessage: String? = null,
    val errorMessage: String? = null,
    val currentBrowserUrl: String = "https://basescan.org/address/${LeonardGarciaRegistry.VALIDATOR_ADDRESS}",
)

data class AutomotiveRwaUiState(
    val selectedFilter: InventoryFilterGroup = InventoryFilterGroup.ALL,
    val selectedVehicle: BellevueLamborghiniVehicle = LeonardGarciaRegistry.bellevueInventory.first(),
    val depositEthInput: String = "0.005",
    val targetSettlementAddress: String = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    val buyerNoteInput: String = "Anika Incorporated — Leonard Joseph Garcia (leonardg.base.eth) | Bellevue Showroom Allocation",
    val electricLamborghiniContract: String = "UNBOUND_DEPLOY_READY",
    val coordinateRegistryContract: String = "UNBOUND_DEPLOY_READY",
    val livePayloadJson: String = LeonardGarciaRegistry.buildAutomotiveIntentJson(
        vehicle = LeonardGarciaRegistry.bellevueInventory.first(),
        depositEth = "0.005",
        targetContractOrTreasury = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        electricLamborghiniContract = "UNBOUND_DEPLOY_READY",
        coordinateRegistryContract = "UNBOUND_DEPLOY_READY",
        buyerNote = "Anika Incorporated — Leonard Joseph Garcia (leonardg.base.eth) | Bellevue Showroom Allocation",
    ),
    val isLoggingIntent: Boolean = false,
    val isAskingAiConcierge: Boolean = false,
    val aiConciergeDispatchText: String? = null,
    val errorMessage: String? = null,
)

data class SidebarAiUiState(
    val messages: List<SidebarAiMessage> = emptyList(),
    val isThinking: Boolean = false,
    val errorMessage: String? = null,
)

data class SmartContractSkillUiState(
    val selectedTemplate: ContractTemplateType = ContractTemplateType.ANIKA_ERC20_TOKEN,
    val contractNameInput: String = ContractTemplateType.ANIKA_ERC20_TOKEN.defaultContractName,
    val symbolOrTagInput: String = ContractTemplateType.ANIKA_ERC20_TOKEN.defaultSymbolOrTag,
    val customBytecodeInput: String = ContractTemplateType.ANIKA_ERC20_TOKEN.defaultBytecodeHex,
    val maxGasGweiInput: String = "0.05",
    val goalInput: String = "",
    val activeSkill: SmartContractDeploySkill = SmartContractDeploySkillEngine.fromTemplate(
        template = ContractTemplateType.ANIKA_ERC20_TOKEN,
        ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    ),
    val savedSkills: List<SmartContractDeploySkill> = SmartContractDeploySkillEngine.builtInPresets(
        ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
    ),
    val preflightReport: ContractPreflightReport = SmartContractDeploySkillEngine.runPreflight(
        skill = SmartContractDeploySkillEngine.fromTemplate(
            template = ContractTemplateType.ANIKA_ERC20_TOKEN,
            ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        ),
        deployerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        deployerNonce = 0L,
        currentGasGwei = 0.02,
        ethUsdPrice = 2500.0,
    ),
    val deployerNonce: Long = 0L,
    val isRunningPreflight: Boolean = false,
    val isSynthesizing: Boolean = false,
    val isDeploying: Boolean = false,
    val lastActionMessage: String? = null,
    val errorMessage: String? = null,
)

class MeshBrowserViewModel(
    private val repository: AnikaRepository,
    private val walletClient: WalletVerificationClient? = null,
    private val etherscanClient: EtherscanAndMeshClient = HttpEtherscanAndMeshClient(),
    private val aiConciergeClient: MeshAiConciergeClient = FirebaseMeshAiConciergeClient(),
    private val baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
    private val contractSkillGenerator: SmartContractSkillGeneratorClient = FirebaseSmartContractSkillGenerator(),
) : ViewModel() {

    private var activeEtherscanApiKey: String = MeshKeyPrefsStore.readBuildConfigEtherscanKey()

    private val _meshNodeConfig = MutableStateFlow(
        MeshNodeConfig(
            nodeId = LeonardGarciaRegistry.MESH_NODE_ID,
            customRpcUrl = "",
            etherscanKeyMasked = MeshKeyPrefsStore.maskApiKey(activeEtherscanApiKey),
            hasEtherscanKey = activeEtherscanApiKey.isNotBlank(),
        )
    )
    val meshNodeConfig: StateFlow<MeshNodeConfig> = _meshNodeConfig.asStateFlow()

    private val _baseMeshTelemetry = MutableStateFlow(BaseMeshTelemetry())
    val baseMeshTelemetry: StateFlow<BaseMeshTelemetry> = _baseMeshTelemetry.asStateFlow()

    private val _showConfigureMeshDialog = MutableStateFlow(false)
    val showConfigureMeshDialog: StateFlow<Boolean> = _showConfigureMeshDialog.asStateFlow()

    private val _browserWalletState = MutableStateFlow(BrowserWalletUiState())
    val browserWalletState: StateFlow<BrowserWalletUiState> = _browserWalletState.asStateFlow()

    private val _automotiveRwaState = MutableStateFlow(AutomotiveRwaUiState())
    val automotiveRwaState: StateFlow<AutomotiveRwaUiState> = _automotiveRwaState.asStateFlow()

    private val _sidebarAiState = MutableStateFlow(SidebarAiUiState())
    val sidebarAiState: StateFlow<SidebarAiUiState> = _sidebarAiState.asStateFlow()

    private val _contractSkillState = MutableStateFlow(SmartContractSkillUiState())
    val contractSkillState: StateFlow<SmartContractSkillUiState> = _contractSkillState.asStateFlow()

    private val _openContractsDeployNonce = MutableStateFlow(0)
    val openContractsDeployNonce: StateFlow<Int> = _openContractsDeployNonce.asStateFlow()

    val onchainDeployments: StateFlow<List<OnchainDeploymentRecord>> =
        repository.onchainDeploymentsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun initializeContext(context: Context) {
        val (cfg, rawKey) = MeshKeyPrefsStore.loadConfig(context)
        activeEtherscanApiKey = rawKey
        _meshNodeConfig.value = cfg
        refreshMeshTelemetry()
    }

    fun openConfigureMeshDialog() {
        _showConfigureMeshDialog.value = true
    }

    fun dismissConfigureMeshDialog() {
        _showConfigureMeshDialog.value = false
    }

    fun saveMeshAndKeys(
        context: Context,
        nodeId: String,
        customRpcUrl: String,
        etherscanApiKeyInput: String?,
    ) {
        val (cfg, rawKey) = MeshKeyPrefsStore.saveConfig(
            context = context,
            nodeId = nodeId,
            customRpcUrl = customRpcUrl,
            etherscanApiKeyInput = etherscanApiKeyInput,
        )
        activeEtherscanApiKey = rawKey
        _meshNodeConfig.value = cfg
        _showConfigureMeshDialog.value = false
        _messages.tryEmit("Saved Mesh Node ${cfg.nodeId} & Etherscan V2 key (${cfg.etherscanKeyMasked})")
        refreshMeshTelemetry()
    }

    fun refreshMeshTelemetry() {
        val cfg = _meshNodeConfig.value
        viewModelScope.launch {
            etherscanClient.fetchMeshTelemetry(
                nodeId = cfg.nodeId,
                customRpcUrl = cfg.customRpcUrl,
                etherscanApiKey = activeEtherscanApiKey,
            ).onSuccess { telemetry ->
                _baseMeshTelemetry.value = telemetry
            }
        }
    }

    fun syncWalletAddress(address: String?) {
        val clean = address?.trim()?.takeIf { Regex("^0x[a-fA-F0-9]{40}$").matches(it) }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        if (_browserWalletState.value.activeAddress != clean) {
            _browserWalletState.value = _browserWalletState.value.copy(activeAddress = clean)
        }
    }

    fun refreshBrowserWalletPortfolio(overrideAddress: String? = null) {
        val targetAddr = overrideAddress?.trim()?.takeIf {
            Regex("^0x[a-fA-F0-9]{40}$").matches(it)
        } ?: _browserWalletState.value.activeAddress
        val cfg = _meshNodeConfig.value

        _browserWalletState.value = _browserWalletState.value.copy(
            activeAddress = targetAddr,
            isRefreshingPortfolio = true,
            errorMessage = null,
        )

        viewModelScope.launch {
            etherscanClient.fetchTokenBalancesAndContracts(
                ownerAddress = targetAddr,
                tokens = LeonardGarciaRegistry.integratedTokens,
                contracts = LeonardGarciaRegistry.allContracts,
                customRpcUrl = cfg.customRpcUrl,
            ).fold(
                onSuccess = { (tokens, contracts) ->
                    _browserWalletState.value = _browserWalletState.value.copy(
                        isRefreshingPortfolio = false,
                        tokenBalances = tokens,
                        contractVerifications = contracts,
                        errorMessage = null,
                    )
                },
                onFailure = { err ->
                    _browserWalletState.value = _browserWalletState.value.copy(
                        isRefreshingPortfolio = false,
                        errorMessage = err.message ?: "Failed to query Base Mainnet portfolio.",
                    )
                },
            )
        }
    }

    fun fetchEtherscanV2TxHistory(address: String = _browserWalletState.value.activeAddress) {
        if (activeEtherscanApiKey.isBlank()) {
            _browserWalletState.value = _browserWalletState.value.copy(
                errorMessage = "Configure your Etherscan V2 API key via 'Configure Mesh & Keys' first.",
            )
            return
        }
        _browserWalletState.value = _browserWalletState.value.copy(
            isFetchingEtherscanTxs = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            etherscanClient.fetchEtherscanV2TxHistory(
                address = address,
                etherscanApiKey = activeEtherscanApiKey,
            ).fold(
                onSuccess = { txs ->
                    _browserWalletState.value = _browserWalletState.value.copy(
                        isFetchingEtherscanTxs = false,
                        etherscanTxs = txs,
                        lastActionMessage = "Synced ${txs.size} Base Mainnet transactions via Etherscan V2",
                    )
                },
                onFailure = { err ->
                    _browserWalletState.value = _browserWalletState.value.copy(
                        isFetchingEtherscanTxs = false,
                        errorMessage = err.message ?: "Etherscan V2 lookup failed.",
                    )
                },
            )
        }
    }

    fun inspectContractAbi(contract: LeonardContractSpec) {
        if (activeEtherscanApiKey.isBlank()) {
            _browserWalletState.value = _browserWalletState.value.copy(
                errorMessage = "Configure your Etherscan V2 API key to fetch verified ABIs.",
            )
            return
        }
        viewModelScope.launch {
            etherscanClient.fetchEtherscanV2ContractAbi(
                contractAddress = contract.address,
                etherscanApiKey = activeEtherscanApiKey,
            ).fold(
                onSuccess = { abi ->
                    _browserWalletState.value = _browserWalletState.value.copy(
                        inspectedContractTitle = "${contract.name} (${contract.address})",
                        inspectedContractAbi = abi,
                    )
                },
                onFailure = { err ->
                    _browserWalletState.value = _browserWalletState.value.copy(
                        errorMessage = err.message ?: "Unable to fetch contract ABI from Etherscan V2.",
                    )
                },
            )
        }
    }

    fun dismissInspectedAbi() {
        _browserWalletState.value = _browserWalletState.value.copy(
            inspectedContractTitle = null,
            inspectedContractAbi = null,
        )
    }

    fun updateBrowserUrl(url: String) {
        val clean = url.trim().let {
            when {
                it.startsWith("https://") || it.startsWith("http://") -> it
                it.isNotBlank() -> "https://$it"
                else -> "https://basescan.org/address/${LeonardGarciaRegistry.VALIDATOR_ADDRESS}"
            }
        }
        _browserWalletState.value = _browserWalletState.value.copy(currentBrowserUrl = clean)
    }

    fun switchCoinbaseWalletToBase() {
        val client = walletClient ?: return
        client.switchToBaseChain { result ->
            result.fold(
                onSuccess = {
                    _messages.tryEmit("Requested switch to Base Mainnet (Chain ID 8453) in Coinbase Wallet")
                },
                onFailure = { err ->
                    _browserWalletState.value = _browserWalletState.value.copy(
                        errorMessage = err.message ?: "Failed to switch chain in Coinbase Wallet.",
                    )
                },
            )
        }
    }

    fun integrateTokenOnCoinbaseWallet(token: IntegratedTokenSpec, linkedAddress: String?) {
        if (token.isNative) {
            _messages.tryEmit("ETH is native gas on Base Mainnet (Chain ID 8453).")
            return
        }
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _browserWalletState.value = _browserWalletState.value.copy(
                errorMessage = "Coinbase Wallet (org.toshi) is not installed on this device. Install it or open via Browser Wallet DApp link.",
            )
            return
        }
        _browserWalletState.value = _browserWalletState.value.copy(isDeployingOrSending = true, errorMessage = null)
        client.watchAsset(
            contractAddress = token.contractAddress,
            symbol = token.symbol,
            decimals = token.decimals,
        ) { result ->
            result.fold(
                onSuccess = {
                    viewModelScope.launch {
                        repository.saveOnchainDeploymentRecord(
                            OnchainDeploymentRecord(
                                id = "WATCH-${UUID.randomUUID().toString().take(8)}",
                                recordType = "TOKEN_WATCH",
                                title = "Integrated ${token.symbol} (${token.name})",
                                contractOrTokenAddress = token.contractAddress,
                                txHashOrSignature = "wallet_watchAsset(${linkedAddress ?: "session"})",
                                amountLabel = "${token.decimals} decimals",
                                status = "INTEGRATED_ON_COINBASE_WALLET",
                                timestampUtc = LeonardGarciaRegistry.currentUtcTimestampIso(),
                                createdAtEpochMs = System.currentTimeMillis(),
                            )
                        )
                    }
                    _browserWalletState.value = _browserWalletState.value.copy(
                        isDeployingOrSending = false,
                        lastActionMessage = "Added ${token.symbol} (${token.contractAddress.take(10)}...) to Coinbase Wallet",
                    )
                    _messages.tryEmit("${token.symbol} integrated on Coinbase Wallet")
                },
                onFailure = { err ->
                    _browserWalletState.value = _browserWalletState.value.copy(
                        isDeployingOrSending = false,
                        errorMessage = err.message ?: "Unable to add ${token.symbol} on Coinbase Wallet.",
                    )
                },
            )
        }
    }

    fun integrateAllTokensOnCoinbaseWallet(linkedAddress: String?) {
        val erc20s = LeonardGarciaRegistry.integratedTokens.filter { !it.isNative }
        val first = erc20s.firstOrNull() ?: return
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _browserWalletState.value = _browserWalletState.value.copy(
                errorMessage = "Coinbase Wallet (org.toshi) is required to watch tokens. Install Coinbase Wallet or add tokens individually.",
            )
            return
        }
        integrateTokenOnCoinbaseWallet(first, linkedAddress)
        _messages.tryEmit("Batch token prompt started (${erc20s.size} Base tokens ready via wallet_watchAsset)")
    }

    fun deployContractToCoinbaseWallet(
        contractName: String,
        bytecodeHex: String,
        fromAddress: String?,
        bindSlot: String? = null, // "ELECTRIC_LAMBO" or "COORDINATE_REGISTRY"
    ) {
        val sender = fromAddress?.takeIf { Regex("^0x[a-fA-F0-9]{40}$").matches(it) }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        val cleanBytecode = bytecodeHex.trim().let { if (it.startsWith("0x")) it else "0x$it" }
        if (!Regex("^0x[a-fA-F0-9]{8,}$").matches(cleanBytecode)) {
            _browserWalletState.value = _browserWalletState.value.copy(
                errorMessage = "Invalid EVM deployment bytecode hex.",
            )
            return
        }
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            val predictedAddr = runCatching {
                SmartContractDeploySkillEngine.predictCreateAddress(sender, _contractSkillState.value.deployerNonce)
            }.getOrDefault(sender)
            viewModelScope.launch {
                repository.saveOnchainDeploymentRecord(
                    OnchainDeploymentRecord(
                        id = "STAGE-${UUID.randomUUID().toString().take(8)}",
                        recordType = "CONTRACT_DEPLOY",
                        title = "Staged $contractName for Base Mainnet",
                        contractOrTokenAddress = predictedAddr,
                        txHashOrSignature = "AWAITING_COINBASE_WALLET_SIGNATURE",
                        amountLabel = "0 ETH (Contract Creation)",
                        status = "STAGED_CONTRACT_DEPLOY",
                        timestampUtc = LeonardGarciaRegistry.currentUtcTimestampIso(),
                        createdAtEpochMs = System.currentTimeMillis(),
                    )
                )
            }
            _browserWalletState.value = _browserWalletState.value.copy(
                errorMessage = "Coinbase Wallet (org.toshi) not installed; staged $contractName (predicted $predictedAddr) in Room Vault.",
            )
            return
        }
        _browserWalletState.value = _browserWalletState.value.copy(isDeployingOrSending = true, errorMessage = null)
        client.sendTransaction(
            fromAddress = sender,
            toAddress = null,
            valueWeiHex = "0x0",
            dataHex = cleanBytecode,
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
        ) { result ->
            result.fold(
                onSuccess = { txHash ->
                    viewModelScope.launch {
                        repository.saveOnchainDeploymentRecord(
                            OnchainDeploymentRecord(
                                id = "DEPLOY-${UUID.randomUUID().toString().take(8)}",
                                recordType = "CONTRACT_DEPLOY",
                                title = "Deployed $contractName to Base Mainnet",
                                contractOrTokenAddress = sender,
                                txHashOrSignature = txHash,
                                amountLabel = "0 ETH (Contract Creation)",
                                status = "DISPATCHED_TO_COINBASE_WALLET",
                                timestampUtc = LeonardGarciaRegistry.currentUtcTimestampIso(),
                                createdAtEpochMs = System.currentTimeMillis(),
                            )
                        )
                    }
                    _browserWalletState.value = _browserWalletState.value.copy(
                        isDeployingOrSending = false,
                        lastActionMessage = "Dispatched $contractName deployment via Coinbase Wallet • Tx: $txHash",
                    )
                    _messages.tryEmit("$contractName deployment sent to Coinbase Wallet")
                },
                onFailure = { err ->
                    _browserWalletState.value = _browserWalletState.value.copy(
                        isDeployingOrSending = false,
                        errorMessage = err.message ?: "Deployment failed in Coinbase Wallet.",
                    )
                },
            )
        }
    }

    // --- Smart Contract Deployment Skill Engine ---

    fun selectContractTemplate(
        template: ContractTemplateType,
        ownerAddress: String?,
    ) {
        val owner = SmartContractDeploySkillEngine.normalizeAddressOrDefault(ownerAddress ?: _browserWalletState.value.activeAddress)
        val cur = _contractSkillState.value
        val maxGas = cur.maxGasGweiInput.toDoubleOrNull()?.coerceIn(0.01, 0.25) ?: 0.05
        val skill = SmartContractDeploySkillEngine.fromTemplate(
            template = template,
            ownerAddress = owner,
            maxGasGwei = maxGas,
        )
        val report = SmartContractDeploySkillEngine.runPreflight(
            skill = skill,
            deployerAddress = owner,
            deployerNonce = cur.deployerNonce,
            currentGasGwei = _baseMeshTelemetry.value.gasGwei,
            ethUsdPrice = _baseMeshTelemetry.value.ethUsdPrice,
        )
        _contractSkillState.value = cur.copy(
            selectedTemplate = template,
            contractNameInput = skill.contractName,
            symbolOrTagInput = skill.symbolOrTag,
            customBytecodeInput = skill.bytecodeHex,
            activeSkill = skill,
            preflightReport = report,
            errorMessage = null,
            lastActionMessage = "Loaded ${template.displayLabel} deployment blueprint",
        )
    }

    fun updateContractSkillDraft(
        contractName: String? = null,
        symbolOrTag: String? = null,
        bytecodeHex: String? = null,
        goalInput: String? = null,
        maxGasGweiInput: String? = null,
        ownerAddress: String? = null,
    ) {
        val cur = _contractSkillState.value
        val owner = SmartContractDeploySkillEngine.normalizeAddressOrDefault(ownerAddress ?: _browserWalletState.value.activeAddress)
        val nextName = contractName ?: cur.contractNameInput
        val nextSymbol = symbolOrTag ?: cur.symbolOrTagInput
        val nextBytecode = bytecodeHex ?: cur.customBytecodeInput
        val nextGoal = goalInput ?: cur.goalInput
        val nextGasStr = maxGasGweiInput ?: cur.maxGasGweiInput
        val parsedGas = nextGasStr.toDoubleOrNull()?.coerceIn(0.01, 0.25) ?: cur.activeSkill.maxGasGwei
        val updatedSkill = SmartContractDeploySkillEngine.fromTemplate(
            template = cur.selectedTemplate,
            ownerAddress = owner,
            contractName = nextName,
            symbolOrTag = nextSymbol,
            customBytecodeHex = nextBytecode,
            maxGasGwei = parsedGas,
            userId = cur.activeSkill.userId,
        ).copy(
            id = cur.activeSkill.id,
            title = "Deploy ${nextName.ifBlank { cur.selectedTemplate.defaultContractName }} (${cur.selectedTemplate.shortCode})",
        )
        val report = SmartContractDeploySkillEngine.runPreflight(
            skill = updatedSkill,
            deployerAddress = owner,
            deployerNonce = cur.deployerNonce,
            currentGasGwei = _baseMeshTelemetry.value.gasGwei,
            ethUsdPrice = _baseMeshTelemetry.value.ethUsdPrice,
        )
        _contractSkillState.value = cur.copy(
            contractNameInput = nextName,
            symbolOrTagInput = nextSymbol,
            customBytecodeInput = nextBytecode,
            goalInput = nextGoal,
            maxGasGweiInput = nextGasStr,
            activeSkill = updatedSkill,
            preflightReport = report,
            errorMessage = null,
        )
    }

    fun synthesizeContractDeploySkill(
        goal: String,
        ownerAddress: String?,
        userId: String = "",
    ) {
        if (_contractSkillState.value.isSynthesizing) return
        val owner = SmartContractDeploySkillEngine.normalizeAddressOrDefault(ownerAddress ?: _browserWalletState.value.activeAddress)
        val cur = _contractSkillState.value
        _contractSkillState.value = cur.copy(
            goalInput = goal,
            isSynthesizing = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            contractSkillGenerator.generateDeploySkill(
                operatorGoal = goal,
                templateHint = if (cur.selectedTemplate == ContractTemplateType.CUSTOM_EVM_BYTECODE) null else cur.selectedTemplate,
                deployerAddress = owner,
                telemetry = _baseMeshTelemetry.value,
                userId = userId,
            ).fold(
                onSuccess = { generated ->
                    val report = SmartContractDeploySkillEngine.runPreflight(
                        skill = generated,
                        deployerAddress = owner,
                        deployerNonce = _contractSkillState.value.deployerNonce,
                        currentGasGwei = _baseMeshTelemetry.value.gasGwei,
                        ethUsdPrice = _baseMeshTelemetry.value.ethUsdPrice,
                    )
                    val updatedList = (listOf(generated) + _contractSkillState.value.savedSkills.filterNot { it.id == generated.id }).take(12)
                    _contractSkillState.value = _contractSkillState.value.copy(
                        selectedTemplate = generated.templateType,
                        contractNameInput = generated.contractName,
                        symbolOrTagInput = generated.symbolOrTag,
                        customBytecodeInput = generated.bytecodeHex,
                        maxGasGweiInput = String.format(Locale.US, "%.2f", generated.maxGasGwei),
                        activeSkill = generated,
                        savedSkills = updatedList,
                        preflightReport = report,
                        isSynthesizing = false,
                        lastActionMessage = "Synthesized '${generated.title}' via ${generated.modelId}",
                    )
                    _messages.tryEmit("Contract skill ready: ${generated.title}")
                },
                onFailure = { err ->
                    _contractSkillState.value = _contractSkillState.value.copy(
                        isSynthesizing = false,
                        errorMessage = err.localizedMessage ?: "Failed to synthesize smart contract deploy skill.",
                    )
                },
            )
        }
    }

    fun runContractSkillPreflight(ownerAddress: String?) {
        val owner = SmartContractDeploySkillEngine.normalizeAddressOrDefault(ownerAddress ?: _browserWalletState.value.activeAddress)
        val cur = _contractSkillState.value
        val cfg = _meshNodeConfig.value
        _contractSkillState.value = cur.copy(isRunningPreflight = true, errorMessage = null)
        viewModelScope.launch {
            val fetchedNonce = baseRpcClient.fetchAddressTelemetry(
                address = owner,
                customRpcUrl = cfg.customRpcUrl.takeIf { it.isNotBlank() },
            ).getOrNull()?.txCount?.toLong() ?: _contractSkillState.value.deployerNonce

            val telemetry = etherscanClient.fetchMeshTelemetry(
                nodeId = cfg.nodeId,
                customRpcUrl = cfg.customRpcUrl,
                etherscanApiKey = activeEtherscanApiKey,
            ).getOrNull()?.also { _baseMeshTelemetry.value = it } ?: _baseMeshTelemetry.value

            val skill = _contractSkillState.value.activeSkill
            val report = SmartContractDeploySkillEngine.runPreflight(
                skill = skill,
                deployerAddress = owner,
                deployerNonce = fetchedNonce,
                currentGasGwei = telemetry.gasGwei,
                ethUsdPrice = telemetry.ethUsdPrice,
            )
            _contractSkillState.value = _contractSkillState.value.copy(
                deployerNonce = fetchedNonce,
                preflightReport = report,
                isRunningPreflight = false,
                lastActionMessage = "${report.statusLabel} • Predicted ${report.predictedContractAddress.take(12)}...",
            )
        }
    }

    fun selectSavedContractSkill(
        skill: SmartContractDeploySkill,
        ownerAddress: String?,
    ) {
        val owner = SmartContractDeploySkillEngine.normalizeAddressOrDefault(ownerAddress ?: _browserWalletState.value.activeAddress)
        val cur = _contractSkillState.value
        val report = SmartContractDeploySkillEngine.runPreflight(
            skill = skill,
            deployerAddress = owner,
            deployerNonce = cur.deployerNonce,
            currentGasGwei = _baseMeshTelemetry.value.gasGwei,
            ethUsdPrice = _baseMeshTelemetry.value.ethUsdPrice,
        )
        _contractSkillState.value = cur.copy(
            selectedTemplate = skill.templateType,
            contractNameInput = skill.contractName,
            symbolOrTagInput = skill.symbolOrTag,
            customBytecodeInput = skill.bytecodeHex,
            maxGasGweiInput = String.format(Locale.US, "%.2f", skill.maxGasGwei),
            activeSkill = skill,
            preflightReport = report,
            errorMessage = null,
            lastActionMessage = "Activated skill '${skill.title}'",
        )
    }

    fun loadContractSkillFromCloud(
        cloudSkill: TradingSkill,
        ownerAddress: String?,
    ) {
        val owner = SmartContractDeploySkillEngine.normalizeAddressOrDefault(ownerAddress ?: _browserWalletState.value.activeAddress)
        val parsed = SmartContractDeploySkillEngine.fromCloudTradingSkill(cloudSkill, owner)
        val cur = _contractSkillState.value
        val updatedList = (listOf(parsed) + cur.savedSkills.filterNot { it.id == parsed.id }).take(12)
        val report = SmartContractDeploySkillEngine.runPreflight(
            skill = parsed,
            deployerAddress = owner,
            deployerNonce = cur.deployerNonce,
            currentGasGwei = _baseMeshTelemetry.value.gasGwei,
            ethUsdPrice = _baseMeshTelemetry.value.ethUsdPrice,
        )
        _contractSkillState.value = cur.copy(
            selectedTemplate = parsed.templateType,
            contractNameInput = parsed.contractName,
            symbolOrTagInput = parsed.symbolOrTag,
            customBytecodeInput = parsed.bytecodeHex,
            maxGasGweiInput = String.format(Locale.US, "%.2f", parsed.maxGasGwei),
            activeSkill = parsed,
            savedSkills = updatedList,
            preflightReport = report,
            errorMessage = null,
            lastActionMessage = "Loaded cloud contract skill '${parsed.title}'",
        )
        _openContractsDeployNonce.value += 1
    }

    fun executeContractDeploySkill(ownerAddress: String?) {
        val cur = _contractSkillState.value
        val owner = SmartContractDeploySkillEngine.normalizeAddressOrDefault(ownerAddress ?: _browserWalletState.value.activeAddress)
        val skill = cur.activeSkill
        val report = SmartContractDeploySkillEngine.runPreflight(
            skill = skill,
            deployerAddress = owner,
            deployerNonce = cur.deployerNonce,
            currentGasGwei = _baseMeshTelemetry.value.gasGwei,
            ethUsdPrice = _baseMeshTelemetry.value.ethUsdPrice,
        )
        if (!report.isReadyToDeploy) {
            _contractSkillState.value = cur.copy(
                preflightReport = report,
                errorMessage = report.blockingIssues.joinToString(" "),
            )
            return
        }

        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            viewModelScope.launch {
                repository.saveOnchainDeploymentRecord(
                    OnchainDeploymentRecord(
                        id = "CSKILL-${UUID.randomUUID().toString().take(8)}",
                        recordType = "CONTRACT_DEPLOY_SKILL",
                        title = "Skill Staged: ${skill.contractName} (${skill.symbolOrTag})",
                        contractOrTokenAddress = report.predictedContractAddress,
                        txHashOrSignature = "AWAITING_COINBASE_WALLET_SIGNATURE",
                        amountLabel = "${report.estimatedDeployCostEth.toPlainString()} ETH est.",
                        payloadJson = skill.abiSummaryJson,
                        status = "STAGED_SKILL_DEPLOY",
                        timestampUtc = LeonardGarciaRegistry.currentUtcTimestampIso(),
                        createdAtEpochMs = System.currentTimeMillis(),
                    )
                )
            }
            _contractSkillState.value = cur.copy(
                preflightReport = report,
                lastActionMessage = "Staged ${skill.contractName} in Room Vault • Predicted ${report.predictedContractAddress}",
                errorMessage = "Coinbase Wallet (org.toshi) not installed; staged deployment payload & predicted address in Room Vault.",
            )
            _messages.tryEmit("Staged ${skill.contractName} in Room Vault")
            return
        }

        _contractSkillState.value = cur.copy(isDeploying = true, preflightReport = report, errorMessage = null)
        client.sendTransaction(
            fromAddress = owner,
            toAddress = null,
            valueWeiHex = "0x0",
            dataHex = skill.bytecodeHex,
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
        ) { result ->
            result.fold(
                onSuccess = { txHash ->
                    viewModelScope.launch {
                        repository.saveOnchainDeploymentRecord(
                            OnchainDeploymentRecord(
                                id = "CSKILL-${UUID.randomUUID().toString().take(8)}",
                                recordType = "CONTRACT_DEPLOY_SKILL",
                                title = "Skill Deploy: ${skill.contractName} (${skill.symbolOrTag})",
                                contractOrTokenAddress = report.predictedContractAddress,
                                txHashOrSignature = txHash,
                                amountLabel = "${report.estimatedDeployCostEth.toPlainString()} ETH est.",
                                payloadJson = skill.abiSummaryJson,
                                status = "DISPATCHED_TO_COINBASE_WALLET",
                                timestampUtc = LeonardGarciaRegistry.currentUtcTimestampIso(),
                                createdAtEpochMs = System.currentTimeMillis(),
                            )
                        )
                    }
                    _contractSkillState.value = _contractSkillState.value.copy(
                        isDeploying = false,
                        deployerNonce = cur.deployerNonce + 1L,
                        lastActionMessage = "Dispatched ${skill.contractName} -> ${report.predictedContractAddress} • Tx: $txHash",
                    )
                    _messages.tryEmit("Deployed ${skill.contractName} via Coinbase Wallet")
                },
                onFailure = { err ->
                    _contractSkillState.value = _contractSkillState.value.copy(
                        isDeploying = false,
                        errorMessage = err.message ?: "Contract deployment skill rejected by Coinbase Wallet.",
                    )
                },
            )
        }
    }

    fun dismissContractSkillFeedback() {
        _contractSkillState.value = _contractSkillState.value.copy(
            errorMessage = null,
            lastActionMessage = null,
        )
    }

    fun sendNativeOrContractTxViaCoinbaseWallet(
        fromAddress: String?,
        toAddress: String,
        ethAmount: String,
        dataHex: String = "0x",
        title: String = "Base Mainnet Transfer",
    ) {
        val sender = fromAddress?.takeIf { Regex("^0x[a-fA-F0-9]{40}$").matches(it) }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        if (!Regex("^0x[a-fA-F0-9]{40}$").matches(toAddress.trim())) {
            _browserWalletState.value = _browserWalletState.value.copy(
                errorMessage = "Enter a valid 42-character 0x recipient or contract address.",
            )
            return
        }
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _browserWalletState.value = _browserWalletState.value.copy(
                errorMessage = "Coinbase Wallet (org.toshi) is not installed on this device.",
            )
            return
        }
        val valueHex = LeonardGarciaRegistry.ethDecimalToWeiHex(ethAmount)
        _browserWalletState.value = _browserWalletState.value.copy(isDeployingOrSending = true, errorMessage = null)
        client.sendTransaction(
            fromAddress = sender,
            toAddress = toAddress.trim(),
            valueWeiHex = valueHex,
            dataHex = dataHex.ifBlank { "0x" },
            chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
        ) { result ->
            result.fold(
                onSuccess = { txHash ->
                    viewModelScope.launch {
                        repository.saveOnchainDeploymentRecord(
                            OnchainDeploymentRecord(
                                id = "TX-${UUID.randomUUID().toString().take(8)}",
                                recordType = "TX_DISPATCH",
                                title = title,
                                contractOrTokenAddress = toAddress.trim(),
                                txHashOrSignature = txHash,
                                amountLabel = "$ethAmount ETH",
                                status = "SENT_VIA_COINBASE_WALLET",
                                timestampUtc = LeonardGarciaRegistry.currentUtcTimestampIso(),
                                createdAtEpochMs = System.currentTimeMillis(),
                            )
                        )
                    }
                    _browserWalletState.value = _browserWalletState.value.copy(
                        isDeployingOrSending = false,
                        lastActionMessage = "$title dispatched • Tx: $txHash",
                    )
                    _messages.tryEmit("$title sent via Coinbase Wallet")
                },
                onFailure = { err ->
                    _browserWalletState.value = _browserWalletState.value.copy(
                        isDeployingOrSending = false,
                        errorMessage = err.message ?: "Transaction rejected or failed.",
                    )
                },
            )
        }
    }

    fun openInCoinbaseWalletDappBrowser(url: String = _browserWalletState.value.currentBrowserUrl) {
        walletClient?.openCoinbaseDappBrowser(url)
    }

    // --- Automotive RWA Mesh (Bellevue / Seattle Node) ---

    fun selectInventoryFilter(filter: InventoryFilterGroup) {
        _automotiveRwaState.value = _automotiveRwaState.value.copy(selectedFilter = filter)
    }

    fun selectBellevueVehicle(vehicle: BellevueLamborghiniVehicle) {
        val cur = _automotiveRwaState.value
        val nextJson = LeonardGarciaRegistry.buildAutomotiveIntentJson(
            vehicle = vehicle,
            depositEth = cur.depositEthInput,
            targetContractOrTreasury = cur.targetSettlementAddress,
            electricLamborghiniContract = cur.electricLamborghiniContract,
            coordinateRegistryContract = cur.coordinateRegistryContract,
            buyerNote = cur.buyerNoteInput,
        )
        _automotiveRwaState.value = cur.copy(
            selectedVehicle = vehicle,
            livePayloadJson = nextJson,
            errorMessage = null,
        )
    }

    fun updateAutomotiveForm(
        depositEth: String? = null,
        targetAddress: String? = null,
        buyerNote: String? = null,
        electricLamboContract: String? = null,
        coordinateRegistryContract: String? = null,
    ) {
        val cur = _automotiveRwaState.value
        val nextDeposit = depositEth ?: cur.depositEthInput
        val nextTarget = targetAddress ?: cur.targetSettlementAddress
        val nextNote = buyerNote ?: cur.buyerNoteInput
        val nextElambo = electricLamboContract ?: cur.electricLamborghiniContract
        val nextCoord = coordinateRegistryContract ?: cur.coordinateRegistryContract
        val nextJson = LeonardGarciaRegistry.buildAutomotiveIntentJson(
            vehicle = cur.selectedVehicle,
            depositEth = nextDeposit,
            targetContractOrTreasury = nextTarget,
            electricLamborghiniContract = nextElambo,
            coordinateRegistryContract = nextCoord,
            buyerNote = nextNote,
        )
        _automotiveRwaState.value = cur.copy(
            depositEthInput = nextDeposit,
            targetSettlementAddress = nextTarget,
            buyerNoteInput = nextNote,
            electricLamborghiniContract = nextElambo,
            coordinateRegistryContract = nextCoord,
            livePayloadJson = nextJson,
        )
    }

    fun bindKnownGarciaRwaContracts() {
        updateAutomotiveForm(
            electricLamboContract = LeonardGarciaRegistry.ELECTRIC_LAMBORGHINI_DEFAULT,
            coordinateRegistryContract = LeonardGarciaRegistry.COORDINATE_REGISTRY_DEFAULT,
        )
        _messages.tryEmit("Bound ElectricLamborghini.sol & CoordinateRegistry.sol Base Mainnet addresses")
    }

    fun logOnchainAcquisitionIntent(linkedAddress: String?) {
        val cur = _automotiveRwaState.value
        val target = cur.targetSettlementAddress.trim().ifBlank { LeonardGarciaRegistry.VALIDATOR_ADDRESS }
        if (!Regex("^0x[a-fA-F0-9]{40}$").matches(target)) {
            _automotiveRwaState.value = cur.copy(
                errorMessage = "Target Settlement Contract / Treasury must be a valid 42-character 0x address.",
            )
            return
        }
        val sender = linkedAddress?.takeIf { Regex("^0x[a-fA-F0-9]{40}$").matches(it) }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        val dataHex = LeonardGarciaRegistry.encodeAcquisitionIntentDataHex(
            stockTag = cur.selectedVehicle.stockTag,
            msrpUsd = cur.selectedVehicle.msrpUsd,
            buyerNote = cur.buyerNoteInput,
        )
        val valueHex = LeonardGarciaRegistry.ethDecimalToWeiHex(cur.depositEthInput)
        val client = walletClient

        if (client != null && client.isCoinbaseWalletInstalled()) {
            _automotiveRwaState.value = cur.copy(isLoggingIntent = true, errorMessage = null)
            client.sendTransaction(
                fromAddress = sender,
                toAddress = target,
                valueWeiHex = valueHex,
                dataHex = dataHex,
                chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
            ) { result ->
                result.fold(
                    onSuccess = { txHash ->
                        viewModelScope.launch {
                            repository.saveOnchainDeploymentRecord(
                                OnchainDeploymentRecord(
                                    id = "AUTO-${UUID.randomUUID().toString().take(8)}",
                                    recordType = "AUTOMOTIVE_INTENT",
                                    title = "${cur.selectedVehicle.displayTitle} (${cur.selectedVehicle.stockTag})",
                                    contractOrTokenAddress = target,
                                    txHashOrSignature = txHash,
                                    amountLabel = "${cur.depositEthInput} ETH deposit",
                                    payloadJson = cur.livePayloadJson,
                                    status = "ONCHAIN_INTENT_DISPATCHED",
                                    timestampUtc = LeonardGarciaRegistry.currentUtcTimestampIso(),
                                    createdAtEpochMs = System.currentTimeMillis(),
                                )
                            )
                        }
                        _automotiveRwaState.value = _automotiveRwaState.value.copy(
                            isLoggingIntent = false,
                            errorMessage = null,
                        )
                        _messages.tryEmit("Logged ${cur.selectedVehicle.stockTag} intent on Base via Coinbase Wallet")
                    },
                    onFailure = { err ->
                        _automotiveRwaState.value = _automotiveRwaState.value.copy(
                            isLoggingIntent = false,
                            errorMessage = err.message ?: "Coinbase Wallet acquisition dispatch failed.",
                        )
                    },
                )
            }
        } else {
            // Persist draft intent locally in Room so user never loses payload while instructing Coinbase Wallet installation
            viewModelScope.launch {
                repository.saveOnchainDeploymentRecord(
                    OnchainDeploymentRecord(
                        id = "INTENT-${UUID.randomUUID().toString().take(8)}",
                        recordType = "AUTOMOTIVE_INTENT",
                        title = "${cur.selectedVehicle.displayTitle} (${cur.selectedVehicle.stockTag})",
                        contractOrTokenAddress = target,
                        txHashOrSignature = "AWAITING_COINBASE_WALLET_SIGNATURE",
                        amountLabel = "${cur.depositEthInput} ETH deposit",
                        payloadJson = cur.livePayloadJson,
                        status = "STAGED_IN_ROOM_VAULT",
                        timestampUtc = LeonardGarciaRegistry.currentUtcTimestampIso(),
                        createdAtEpochMs = System.currentTimeMillis(),
                    )
                )
            }
            _automotiveRwaState.value = cur.copy(
                errorMessage = "Coinbase Wallet (org.toshi) not installed; staged acquisition intent in Room Vault & prepared JSON payload.",
            )
        }
    }

    fun askAiConciergeForSelectedVehicle(linkedAddress: String?) {
        val cur = _automotiveRwaState.value
        _automotiveRwaState.value = cur.copy(isAskingAiConcierge = true, errorMessage = null)
        viewModelScope.launch {
            val prompt = "Prepare an executive Lamborghini Seattle (Bellevue, WA) showroom acquisition brief for ${cur.selectedVehicle.displayTitle} (${cur.selectedVehicle.stockTag}), deposit ${cur.depositEthInput} ETH to ${cur.targetSettlementAddress}, settled via Base Mainnet (USDC/ETH/\$ANIKA). Keep it to 3 concise sentences."
            aiConciergeClient.askConcierge(
                userPrompt = prompt,
                meshTelemetry = _baseMeshTelemetry.value,
                linkedWalletAddress = linkedAddress,
                tokenSnapshots = _browserWalletState.value.tokenBalances,
                selectedVehicle = cur.selectedVehicle,
            ).fold(
                onSuccess = { reply ->
                    _automotiveRwaState.value = _automotiveRwaState.value.copy(
                        isAskingAiConcierge = false,
                        aiConciergeDispatchText = reply,
                    )
                },
                onFailure = { err ->
                    _automotiveRwaState.value = _automotiveRwaState.value.copy(
                        isAskingAiConcierge = false,
                        errorMessage = err.message ?: "Gemini AI concierge request failed.",
                    )
                },
            )
        }
    }

    // --- Sidebar AI Tab ---

    fun sendSidebarAiPrompt(userPrompt: String, linkedAddress: String?) {
        val clean = userPrompt.trim()
        if (clean.isEmpty()) return
        val userMsg = SidebarAiMessage(
            id = "U-${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = clean,
            timestampUtc = LeonardGarciaRegistry.currentUtcTimestampIso(),
        )
        _sidebarAiState.value = _sidebarAiState.value.copy(
            messages = _sidebarAiState.value.messages + userMsg,
            isThinking = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            aiConciergeClient.askConcierge(
                userPrompt = clean,
                meshTelemetry = _baseMeshTelemetry.value,
                linkedWalletAddress = linkedAddress,
                tokenSnapshots = _browserWalletState.value.tokenBalances,
                selectedVehicle = _automotiveRwaState.value.selectedVehicle,
            ).fold(
                onSuccess = { reply ->
                    val aiMsg = SidebarAiMessage(
                        id = "A-${UUID.randomUUID().toString().take(8)}",
                        isUser = false,
                        text = reply,
                        timestampUtc = LeonardGarciaRegistry.currentUtcTimestampIso(),
                    )
                    _sidebarAiState.value = _sidebarAiState.value.copy(
                        messages = _sidebarAiState.value.messages + aiMsg,
                        isThinking = false,
                    )
                },
                onFailure = { err ->
                    _sidebarAiState.value = _sidebarAiState.value.copy(
                        isThinking = false,
                        errorMessage = err.message ?: "Gemini AI failed to respond.",
                    )
                },
            )
        }
    }

    fun clearSidebarAiHistory() {
        _sidebarAiState.value = SidebarAiUiState()
    }

    fun dismissErrors() {
        _browserWalletState.value = _browserWalletState.value.copy(errorMessage = null)
        _automotiveRwaState.value = _automotiveRwaState.value.copy(errorMessage = null)
        _sidebarAiState.value = _sidebarAiState.value.copy(errorMessage = null)
        _contractSkillState.value = _contractSkillState.value.copy(errorMessage = null)
    }

    class Factory(
        private val repository: AnikaRepository,
        private val walletClient: WalletVerificationClient? = null,
        private val etherscanClient: EtherscanAndMeshClient = HttpEtherscanAndMeshClient(),
        private val aiConciergeClient: MeshAiConciergeClient = FirebaseMeshAiConciergeClient(),
        private val baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
        private val contractSkillGenerator: SmartContractSkillGeneratorClient = FirebaseSmartContractSkillGenerator(),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MeshBrowserViewModel(
                repository = repository,
                walletClient = walletClient,
                etherscanClient = etherscanClient,
                aiConciergeClient = aiConciergeClient,
                baseRpcClient = baseRpcClient,
                contractSkillGenerator = contractSkillGenerator,
            ) as T
        }
    }
}
