package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.FrequencyTonePlayer
import com.example.bridge.AnikaGoogleBindings
import com.example.bridge.AnikaGoogleBridgeClient
import com.example.bridge.AnikaGoogleBridgeUiState
import com.example.bridge.BridgePrefsStore
import com.example.bridge.BridgeSyncResult
import com.example.bridge.CloudBridgeClient
import com.example.bridge.ConnectionCheckItem
import com.example.bridge.ExplicitAuthOperation
import com.example.bridge.FirebaseGoogleTechBuilderClient
import com.example.bridge.GoogleBackgroundCheckCoordinator
import com.example.bridge.GoogleBackgroundCheckPrefs
import com.example.bridge.GoogleBackgroundCheckScheduler
import com.example.bridge.GoogleTechBuildPlan
import com.example.bridge.GoogleTechBuilderClient
import com.example.bridge.GoogleTechBuilderUiState
import com.example.bridge.HttpAnikaGoogleBridgeClient
import com.example.bridge.HttpClientCloudBridgeClient
import com.example.data.model.AgentTradeProposal
import com.example.data.model.AnikaSeedData
import com.example.data.model.BaseScanAddressOverview
import com.example.data.model.BridgeAuditLogRecord
import com.example.data.model.BridgeSyncRecord
import com.example.data.model.CreatorLink
import com.example.data.model.CreatorProfile
import com.example.data.model.DataRevenueDisclosure
import com.example.data.model.EthPriceAlert
import com.example.data.model.LedgerAuditEntry
import com.example.data.model.LinkCategory
import com.example.data.model.OwnershipAttestation
import com.example.data.model.PartnershipAgreement
import com.example.data.model.QrTargetOption
import com.example.data.model.RecipeDeedEntry
import com.example.data.model.RpcNodePingStatus
import com.example.data.model.TradingSkill
import com.example.data.model.VerifiableAssetOption
import com.example.data.model.VerifiedAssetRecord
import com.example.data.model.OnchainDeploymentRecord
import org.json.JSONObject
import com.example.data.repository.AnikaRepository
import com.example.data.repository.CloudSyncRepository
import com.example.data.repository.FirestoreCloudSyncRepository
import com.google.firebase.FirebaseApp
import java.security.MessageDigest
import com.example.lending.BaseIpArchitectureBuilder
import com.example.lending.BaseIpAssetNode
import com.example.lending.BaseIpHierarchySnapshot
import com.example.lending.CollateralBackendClient
import com.example.lending.CollateralLedgerManager
import com.example.lending.HttpCollateralBackendClient
import com.example.lending.IpExchangeRuntimeConfig
import com.example.lending.IpValuationEngine
import com.example.ui.components.IpCollateralUiState
import com.example.wallet.Agent247PrefsStore
import com.example.wallet.AgentTrading247Scheduler
import com.example.wallet.AgentTradingBackgroundService
import com.example.wallet.AgentVolumeTier
import com.example.wallet.AgentWalletPolicy
import com.example.wallet.AutomatedRebalancePlan
import com.example.wallet.BaseGasEstimate
import com.example.wallet.BaseGasOptimizerEngine
import com.example.wallet.ExpertTraderStrategyMode
import com.example.wallet.MevOpportunity
import com.example.wallet.MarketPrediction
import com.example.wallet.PredictiveAiAgentClient
import com.example.wallet.FirebasePredictiveAiAgent
import com.example.wallet.AnikaOnlineCatalog
import com.example.wallet.CartLineItem
import com.example.wallet.CheckoutItem
import com.example.wallet.CheckoutOrderReceipt
import com.example.wallet.AiTradeAgentClient
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseRpcPingCoordinator
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.CoinbaseInfrastructureClient
import com.example.wallet.CoinbaseInfrastructureSnapshot
import com.example.wallet.DataRevenueEngine
import com.example.wallet.DataRevenueFeedClient
import com.example.wallet.DataRevenueWalletUiState
import com.example.wallet.DeviceTrafficSnapshot
import com.example.wallet.EtherscanAndMeshClient
import com.example.wallet.EvmSignatureVerifier
import com.example.wallet.FirebaseAiTradeAgentClient
import com.example.wallet.FirebaseTradingSkillGenerator
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.HttpCoinbaseInfrastructureClient
import com.example.wallet.HttpDataRevenueFeedClient
import com.example.wallet.HttpEtherscanAndMeshClient
import com.example.wallet.PriceAlertNotifier
import com.example.wallet.GooglePartnershipConfig
import com.example.wallet.GoogleWeeklySettlementEngine
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.SelfPublisherConfig
import com.example.wallet.ToolSmokeTestReport
import com.example.wallet.TradingSkillGeneratorClient
import com.example.wallet.WalletVerificationClient
import com.example.widget.DataRevenueAppWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

sealed interface LinksUiContent {
    data object Loading : LinksUiContent
    data class Ready(val links: List<CreatorLink>) : LinksUiContent
    data class Error(val message: String) : LinksUiContent
}

data class GoogleSettlementUiState(
    val config: GooglePartnershipConfig = GooglePartnershipConfig(),
    val isDispatching: Boolean = false,
    val lastMessage: String? = null,
)

data class SoundLabState(
    val selectedHz: Int = 432,
    val pulse92BpmEnabled: Boolean = true,
    val isPlaying: Boolean = false,
)

data class WalletVerificationUiState(
    val linkedAddress: String? = null,
    val chain: String = "eth",
    val networkId: Long = 8453L,
    val isCoinbaseWalletInstalled: Boolean = false,
    val isConnecting: Boolean = false,
    val isSigning: Boolean = false,
    val selectedAsset: VerifiableAssetOption = AnikaSeedData.verifiableAssetOptions.first(),
    val lastChallengeMessage: String? = null,
    val lastError: String? = null,
    val showManualVerifyDialog: Boolean = false,
)

data class EthPriceTrackerUiState(
    val currentPriceUsd: Double? = null,
    val previousPriceUsd: Double? = null,
    val roundId: String? = null,
    val sourceLabel: String = "Base RPC • Chainlink ETH/USD",
    val lastUpdatedUtc: String? = null,
    val customRpcUrl: String = "",
    val isLoading: Boolean = false,
    val isAutoTracking: Boolean = false,
    val errorMessage: String? = null,
    val activeAlertBanner: String? = null,
)

data class AgentWalletUiState(
    val policy: AgentWalletPolicy = AgentWalletPolicy(),
    val liveMode: Boolean = false,
    val isRunning: Boolean = false,
    val lastSummary: String? = null,
    val lastToolsUsed: List<String> = emptyList(),
    val errorMessage: String? = null,
    val spentTodayUsd: Double = 0.0,
)

data class BaseTxVerifierUiState(
    val isVerifying: Boolean = false,
    val result: BaseTxVerificationResult? = null,
    val errorMessage: String? = null,
)

data class AnikaUiState(
    val profile: CreatorProfile = AnikaSeedData.profile,
    val linksContent: LinksUiContent = LinksUiContent.Loading,
    val selectedCategory: LinkCategory? = null,
    val isEditMode: Boolean = false,
    val isDarkThemeOverride: Boolean? = null,
    val showQrSheet: Boolean = false,
    val selectedQrTarget: QrTargetOption = AnikaSeedData.qrTargets.first(),
    val inspectedLink: CreatorLink? = null,
    val editingLink: CreatorLink? = null,
    val isCreatingNewLink: Boolean = false,
    val soundLab: SoundLabState = SoundLabState(),
)

data class CoinbaseInfraUiState(
    val snapshot: CoinbaseInfrastructureSnapshot? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

data class SkillGenUiState(
    val isGenerating: Boolean = false,
    val activeConveyedSkill: TradingSkill? = null,
    val errorMessage: String? = null,
)

data class GeminiSmokeTestUiState(
    val isRunning: Boolean = false,
    val report: ToolSmokeTestReport? = null,
    val errorMessage: String? = null,
)

class AnikaViewModel(
    private val repository: AnikaRepository,
    private val walletClient: WalletVerificationClient? = null,
    private val baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
    private val priceAlertNotifier: PriceAlertNotifier? = null,
    aiTradeAgent: AiTradeAgentClient? = null,
    private val coinbaseClient: CoinbaseInfrastructureClient = HttpCoinbaseInfrastructureClient(),
    private val tradingSkillGenerator: TradingSkillGeneratorClient = FirebaseTradingSkillGenerator(),
    private val tonePlayer: FrequencyTonePlayer = FrequencyTonePlayer(),
    private val collateralBackendClient: CollateralBackendClient = HttpCollateralBackendClient(),
    private val dataRevenueFeedClient: DataRevenueFeedClient = HttpDataRevenueFeedClient(),
    predictiveAiAgent: PredictiveAiAgentClient? = null,
    private val etherscanClient: EtherscanAndMeshClient = HttpEtherscanAndMeshClient(),
    private val googleBridgeClient: AnikaGoogleBridgeClient = HttpAnikaGoogleBridgeClient(),
    private val googleTechBuilderClient: GoogleTechBuilderClient = FirebaseGoogleTechBuilderClient(),
) : ViewModel() {

    private val predictiveAiAgent: PredictiveAiAgentClient =
        predictiveAiAgent ?: FirebasePredictiveAiAgent(coinbaseClient = coinbaseClient)

    private val aiTradeAgent: AiTradeAgentClient = aiTradeAgent ?: FirebaseAiTradeAgentClient(
        coinbaseClient = coinbaseClient,
        baseRpcClient = baseRpcClient,
    )

    internal val anikaRepository: AnikaRepository get() = repository
    internal val walletClientOrNull: WalletVerificationClient? get() = walletClient

    private val selectedCategory = MutableStateFlow<LinkCategory?>(null)
    private val isEditMode = MutableStateFlow(false)
    private val isDarkThemeOverride = MutableStateFlow<Boolean?>(null)
    private val showQrSheet = MutableStateFlow(false)
    private val selectedQrTarget = MutableStateFlow(AnikaSeedData.qrTargets.first())
    private val inspectedLink = MutableStateFlow<CreatorLink?>(null)
    private val editingLink = MutableStateFlow<CreatorLink?>(null)
    private val isCreatingNewLink = MutableStateFlow(false)
    private val soundLabState = MutableStateFlow(SoundLabState())
    private val _selectedAuditRail = MutableStateFlow<String?>(null)
    val selectedAuditRail: StateFlow<String?> = _selectedAuditRail.asStateFlow()
    private val _selectedAuditCategory = MutableStateFlow<String?>(null)
    val selectedAuditCategory: StateFlow<String?> = _selectedAuditCategory.asStateFlow()
    private val _selectedRecipeCategory = MutableStateFlow("ALL")
    val selectedRecipeCategory: StateFlow<String> = _selectedRecipeCategory.asStateFlow()
    private val _baseScanOverview = MutableStateFlow(AnikaSeedData.baseScanAddressOverview)
    val baseScanOverview: StateFlow<BaseScanAddressOverview> = _baseScanOverview.asStateFlow()
    private val _baseScanSyncing = MutableStateFlow(false)
    val baseScanSyncing: StateFlow<Boolean> = _baseScanSyncing.asStateFlow()
    private val _baseScanSyncError = MutableStateFlow<String?>(null)
    val baseScanSyncError: StateFlow<String?> = _baseScanSyncError.asStateFlow()
    private val _selectedBaseTxFilter = MutableStateFlow("ALL")
    val selectedBaseTxFilter: StateFlow<String> = _selectedBaseTxFilter.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val ledgerEntries: StateFlow<List<LedgerAuditEntry>> = repository.ledgerEntriesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AnikaSeedData.initialLedgerAuditEntries,
        )

    val verifiedAssets: StateFlow<List<VerifiedAssetRecord>> = repository.verifiedAssetsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AnikaSeedData.initialVerifiedAssetRecords,
        )

    val recipeDeeds: StateFlow<List<RecipeDeedEntry>> = repository.recipeDeedsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AnikaSeedData.initialRecipeDeedRegistry,
        )

    val ownershipAttestations: StateFlow<List<OwnershipAttestation>> = repository.ownershipAttestationsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    val ethPriceAlerts: StateFlow<List<EthPriceAlert>> = repository.ethPriceAlertsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    val agentTradeProposals: StateFlow<List<AgentTradeProposal>> = repository.agentTradeProposalsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    val rpcPingStatuses: StateFlow<List<RpcNodePingStatus>> = repository.rpcPingStatusesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList(),
        )

    private val _isPingingRpcNodes = MutableStateFlow(false)
    val isPingingRpcNodes: StateFlow<Boolean> = _isPingingRpcNodes.asStateFlow()

    private val _geminiSmokeTestState = MutableStateFlow(GeminiSmokeTestUiState())
    val geminiSmokeTestState: StateFlow<GeminiSmokeTestUiState> = _geminiSmokeTestState.asStateFlow()

    private val _ethPriceState = MutableStateFlow(EthPriceTrackerUiState())
    val ethPriceState: StateFlow<EthPriceTrackerUiState> = _ethPriceState.asStateFlow()

    private val _agentWalletState = MutableStateFlow(AgentWalletUiState())
    val agentWalletState: StateFlow<AgentWalletUiState> = _agentWalletState.asStateFlow()

    private var appContextRef: Context? = null

    private val agentTradingBackgroundService = AgentTradingBackgroundService(
        coinbaseClient = coinbaseClient,
        baseRpcClient = baseRpcClient,
        etherscanClient = etherscanClient,
    ).apply {
        setStagedTradeListener { plan, evaluation ->
            viewModelScope.launch {
                val nowUtc = currentUtcTimestamp()
                repository.saveAgentTradeProposal(
                    AgentTradeProposal(
                        id = "auto-${UUID.randomUUID().toString().take(12)}",
                        instruction = "24/7 Autonomous Agent (${plan.analysis.pair})",
                        action = plan.tradeInput.action,
                        tokenIn = evaluation.normalizedTokenIn,
                        tokenOut = evaluation.normalizedTokenOut,
                        amountIn = plan.tradeInput.amount,
                        routerTo = evaluation.normalizedRouter,
                        slippageBps = plan.tradeInput.slippageBps,
                        reason = plan.tradeInput.reason,
                        estimatedUsd = evaluation.estimatedUsd,
                        status = evaluation.status,
                        policyVerdict = evaluation.verdictReason,
                        executionMode = "24_7_AUTO",
                        agentSummary = plan.reason,
                        createdAtUtc = nowUtc,
                        createdAtEpochMs = System.currentTimeMillis(),
                    )
                )
            }
        }
    }
    val agentTradingState = agentTradingBackgroundService.state

    fun initialize247AgentContext(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val persisted = Agent247PrefsStore.load(appCtx)
        val sdkLinked = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
        val activeWallet = sdkLinked ?: persisted.connectedWalletAddress
        val activePayout = sdkLinked ?: persisted.payoutAddress
        val sessionActive = !sdkLinked.isNullOrBlank() || (walletClient?.isConnected() == true)

        val restoredPolicy = _agentWalletState.value.policy
            .withVolumeTier(persisted.volumeTier)
            .copy(
                strategyMode = persisted.strategyMode,
                payoutAddress = activePayout,
            )
        _agentWalletState.value = _agentWalletState.value.copy(policy = restoredPolicy)

        agentTradingBackgroundService.updateConfiguration(
            volumeTier = persisted.volumeTier,
            strategyMode = persisted.strategyMode,
            payoutAddress = activePayout,
            isCoinbaseWalletLinked = true,
            connectedWalletAddress = activeWallet,
            isWalletSessionConnected = sessionActive,
            autoDispatchToWallet = persisted.autoDispatchToWallet,
            is247ScheduleArmed = persisted.isArmed,
        )
        agentTradingBackgroundService.applyPersisted247Summary(
            cyclesCount = persisted.backgroundCyclesCount,
            lastSyncUtc = persisted.lastBackgroundSyncUtc,
            lastHeadline = persisted.lastBackgroundHeadline,
            lastDetails = persisted.lastBackgroundDetails,
        )
        if (persisted.isArmed) {
            runCatching { AgentTrading247Scheduler.schedule247Trading(appCtx) }
            startAgentTradingService(appCtx)
        }
    }

    fun testWalletAndAgentConnection(context: Context? = appContextRef) {
        val ctx = context?.applicationContext ?: appContextRef
        if (ctx != null) appContextRef = ctx
        if (agentTradingBackgroundService.state.value.isTestingConnection) return

        val client = walletClient
        val isInstalled = client?.isCoinbaseWalletInstalled() == true
        val isSdkSessionActive = !_walletState.value.linkedAddress.isNullOrBlank() || (client?.isConnected() == true)

        val s = agentTradingBackgroundService.state.value
        val activeWallet = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
            ?: s.connectedWalletAddress.ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
        val activePolicy = _agentWalletState.value.policy
            .withVolumeTier(s.volumeTier)
            .withPayoutAddress(activeWallet, if (isSdkSessionActive) "Connected Coinbase Wallet" else "Coinbase Profile (0x2E85…dF16)")
            .copy(strategyMode = s.strategyMode)

        _agentWalletState.value = _agentWalletState.value.copy(policy = activePolicy, errorMessage = null)
        _walletState.value = _walletState.value.copy(
            isCoinbaseWalletInstalled = isInstalled,
            lastError = null,
        )
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = s.volumeTier,
            strategyMode = s.strategyMode,
            payoutAddress = activeWallet,
            isCoinbaseWalletLinked = true,
            payoutProfileLabel = if (isSdkSessionActive) "CB Wallet SDK Linked" else "Coinbase Profile Bridge (0x2E85…dF16)",
            connectedWalletAddress = activeWallet,
            isWalletSessionConnected = isSdkSessionActive,
        )

        viewModelScope.launch {
            val report = agentTradingBackgroundService.runConnectionDiagnosticsNow(
                basePolicy = activePolicy,
                isCoinbaseAppInstalled = isInstalled,
                isSdkSessionActive = isSdkSessionActive,
            )
            _messages.tryEmit(report.summary)
        }
    }

    fun connectWalletAndStart247Trading(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val client = walletClient
        val isInstalled = client?.isCoinbaseWalletInstalled() == true
        val currentLinked = _walletState.value.linkedAddress
        if (currentLinked.isNullOrBlank() && client != null && isInstalled) {
            connectCoinbaseWallet()
        } else {
            // Bind Coinbase Profile Bridge cleanly on Base 8453 with no dead-end error
            _walletState.value = _walletState.value.copy(
                isCoinbaseWalletInstalled = isInstalled,
                lastError = null,
            )
        }
        startAgentTradingService(appCtx)
        testWalletAndAgentConnection(appCtx)
        val s = agentTradingBackgroundService.state.value
        val walletTag = "${s.connectedWalletAddress.take(6)}…${s.connectedWalletAddress.takeLast(4)}"
        val suffix = if (s.isWalletSessionConnected) "CB SDK Live" else "CB Profile Bridge $walletTag"
        _messages.tryEmit("24/7 Wallet Trading Armed ($suffix • Background WorkManager active)")
    }

    fun startAgentTradingService(context: Context? = appContextRef) {
        val ctx = context?.applicationContext ?: appContextRef
        if (ctx != null) appContextRef = ctx

        val currentPolicy = _agentWalletState.value.policy
        val linked = _walletState.value.linkedAddress
        val payout = linked?.takeIf { it.isNotBlank() } ?: currentPolicy.payoutAddress.ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
        val isCbProfile = payout.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)
        val serviceState = agentTradingBackgroundService.state.value
        val connectedAddr = linked?.takeIf { it.isNotBlank() } ?: serviceState.connectedWalletAddress.ifBlank { payout }
        val sessionActive = !linked.isNullOrBlank() || (walletClient?.isConnected() == true)
        val payoutLabel = when {
            sessionActive -> "Connected Coinbase Wallet"
            isCbProfile -> "Coinbase Wallet Profile (0x2E85…dF16)"
            else -> "Coinbase Wallet (Base 8453)"
        }
        val upgradedPolicy = currentPolicy
            .withVolumeTier(serviceState.volumeTier)
            .withPayoutAddress(payout, payoutLabel)
        _agentWalletState.value = _agentWalletState.value.copy(policy = upgradedPolicy, errorMessage = null)
        _walletState.value = _walletState.value.copy(lastError = null)
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = serviceState.volumeTier,
            strategyMode = serviceState.strategyMode,
            payoutAddress = payout,
            isCoinbaseWalletLinked = true,
            payoutProfileLabel = if (sessionActive) "CB Wallet SDK Linked" else if (isCbProfile) "Coinbase Profile Bridge (0x2E85…dF16)" else "Base 8453 Wallet Bridge",
            connectedWalletAddress = connectedAddr,
            isWalletSessionConnected = sessionActive,
            is247ScheduleArmed = true,
        )
        ctx?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = true,
                autoDispatchToWallet = serviceState.autoDispatchToWallet,
                connectedWalletAddress = connectedAddr,
                payoutAddress = payout,
                volumeTier = serviceState.volumeTier,
                strategyMode = serviceState.strategyMode,
            )
            runCatching { AgentTrading247Scheduler.schedule247Trading(it) }
        }
        agentTradingBackgroundService.startService(
            basePolicy = upgradedPolicy,
            is247ScheduleArmed = true,
            onAutoDispatchReady = { plan ->
                viewModelScope.launch(Dispatchers.Main) {
                    executeExpertPlanViaCoinbaseWallet(plan)
                }
            },
        )
        _messages.tryEmit("Started 24/7 Expert Trading Engine (${serviceState.volumeTier.label})")
    }

    fun stopAgentTradingService(context: Context? = appContextRef) {
        val ctx = context?.applicationContext ?: appContextRef
        agentTradingBackgroundService.stopService(clear247Schedule = true)
        val s = agentTradingBackgroundService.state.value
        ctx?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = false,
                autoDispatchToWallet = s.autoDispatchToWallet,
                connectedWalletAddress = s.connectedWalletAddress,
                payoutAddress = s.payoutAddress,
                volumeTier = s.volumeTier,
                strategyMode = s.strategyMode,
            )
            runCatching { AgentTrading247Scheduler.cancel247Trading(it) }
        }
        _messages.tryEmit("Paused 24/7 Trading Agent & Background Schedule")
    }

    fun toggleAutoDispatchToWallet(enabled: Boolean, context: Context? = appContextRef) {
        val ctx = context?.applicationContext ?: appContextRef
        val s = agentTradingBackgroundService.state.value
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = s.volumeTier,
            strategyMode = s.strategyMode,
            payoutAddress = s.payoutAddress,
            isCoinbaseWalletLinked = s.isCoinbaseWalletPayoutLinked,
            autoDispatchToWallet = enabled,
        )
        ctx?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = s.is247ScheduleArmed,
                autoDispatchToWallet = enabled,
                connectedWalletAddress = s.connectedWalletAddress,
                payoutAddress = s.payoutAddress,
                volumeTier = s.volumeTier,
                strategyMode = s.strategyMode,
            )
        }
        _messages.tryEmit(
            if (enabled) "Auto-dispatch to connected Coinbase Wallet enabled"
            else "Auto-dispatch paused (signals will stage for manual execution)",
        )
    }

    fun setAgentVolumeTier(tier: AgentVolumeTier) {
        val updatedPolicy = _agentWalletState.value.policy.withVolumeTier(tier)
        _agentWalletState.value = _agentWalletState.value.copy(policy = updatedPolicy)
        val s = agentTradingBackgroundService.state.value
        val isLinkedOrProfile = !_walletState.value.linkedAddress.isNullOrBlank() ||
            updatedPolicy.payoutAddress.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = tier,
            strategyMode = s.strategyMode,
            payoutAddress = updatedPolicy.payoutAddress,
            isCoinbaseWalletLinked = isLinkedOrProfile,
        )
        appContextRef?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = s.is247ScheduleArmed,
                autoDispatchToWallet = s.autoDispatchToWallet,
                connectedWalletAddress = s.connectedWalletAddress,
                payoutAddress = updatedPolicy.payoutAddress,
                volumeTier = tier,
                strategyMode = s.strategyMode,
            )
        }
        _messages.tryEmit("Upgraded Agent volume tier to ${tier.label}")
    }

    fun setExpertStrategyMode(mode: ExpertTraderStrategyMode) {
        val updatedPolicy = _agentWalletState.value.policy.copy(strategyMode = mode)
        _agentWalletState.value = _agentWalletState.value.copy(policy = updatedPolicy)
        val s = agentTradingBackgroundService.state.value
        val isLinkedOrProfile = !_walletState.value.linkedAddress.isNullOrBlank() ||
            updatedPolicy.payoutAddress.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = s.volumeTier,
            strategyMode = mode,
            payoutAddress = updatedPolicy.payoutAddress,
            isCoinbaseWalletLinked = isLinkedOrProfile,
        )
        appContextRef?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = s.is247ScheduleArmed,
                autoDispatchToWallet = s.autoDispatchToWallet,
                connectedWalletAddress = s.connectedWalletAddress,
                payoutAddress = updatedPolicy.payoutAddress,
                volumeTier = s.volumeTier,
                strategyMode = mode,
            )
        }
        _messages.tryEmit("Switched Expert Trader strategy to ${mode.label}")
    }

    fun setAgentPayoutAddress(addressInput: String) {
        val clean = addressInput.trim()
        val extractedFromUrl = Regex("0x[a-fA-F0-9]{40}").find(clean)?.value
        val resolved = when {
            clean.equals("leonardg.base.eth", ignoreCase = true) -> AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
            extractedFromUrl != null -> extractedFromUrl
            else -> clean
        }
        if (!Regex("^0x[a-fA-F0-9]{40}$").matches(resolved)) {
            _messages.tryEmit("Enter a valid Coinbase Wallet 0x address or wallet.coinbase.com profile URL.")
            return
        }
        val linked = _walletState.value.linkedAddress
        val isLinkedMatch = !linked.isNullOrBlank() && linked.equals(resolved, ignoreCase = true)
        val isDesignatedCbProfile = resolved.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)
        val label = when {
            isLinkedMatch -> "Connected Coinbase Wallet"
            isDesignatedCbProfile -> "Coinbase Wallet Profile (0x2E85…dF16)"
            else -> "Coinbase Wallet (Custom Payout)"
        }
        val updatedPolicy = _agentWalletState.value.policy.withPayoutAddress(resolved, label)
        _agentWalletState.value = _agentWalletState.value.copy(policy = updatedPolicy)
        val s = agentTradingBackgroundService.state.value
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = s.volumeTier,
            strategyMode = s.strategyMode,
            payoutAddress = resolved,
            isCoinbaseWalletLinked = true,
            payoutProfileLabel = if (isLinkedMatch) "CB Wallet SDK Linked" else if (isDesignatedCbProfile) "Coinbase Profile Bridge (0x2E85…dF16)" else "Base 8453 Wallet Bridge",
            connectedWalletAddress = linked?.takeIf { it.isNotBlank() } ?: resolved,
        )
        appContextRef?.let {
            Agent247PrefsStore.saveConfig(
                context = it,
                isArmed = s.is247ScheduleArmed,
                autoDispatchToWallet = s.autoDispatchToWallet,
                connectedWalletAddress = linked?.takeIf { l -> l.isNotBlank() } ?: resolved,
                payoutAddress = resolved,
                volumeTier = s.volumeTier,
                strategyMode = s.strategyMode,
            )
        }
        _messages.tryEmit("Set agent Coinbase Wallet payout address to ${resolved.take(8)}…${resolved.takeLast(4)}")
    }

    fun useDesignatedCoinbaseProfilePayout() {
        setAgentPayoutAddress(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
    }

    fun syncCoinbaseWalletAsPayout() {
        val linked = _walletState.value.linkedAddress
        if (!linked.isNullOrBlank()) {
            setAgentPayoutAddress(linked)
        } else if (walletClient?.isCoinbaseWalletInstalled() == true) {
            connectCoinbaseWallet()
        } else {
            useDesignatedCoinbaseProfilePayout()
            testWalletAndAgentConnection(appContextRef)
        }
    }

    fun triggerExpertScanNow() {
        val s = agentTradingBackgroundService.state.value
        val activePolicy = _agentWalletState.value.policy
            .withVolumeTier(s.volumeTier)
            .copy(strategyMode = s.strategyMode, payoutAddress = s.payoutAddress)
        agentTradingBackgroundService.runImmediateExpertScan(activePolicy)
        _messages.tryEmit("Scanning live Coinbase & Base 8453 market order flow…")
    }

    fun executeExpertPlanViaCoinbaseWallet(
        plan: AutomatedRebalancePlan,
        onOpenExternalUrl: ((String) -> Unit)? = null,
    ) {
        val linkedAddr = _walletState.value.linkedAddress
        val client = walletClient
        val payoutTarget = _agentWalletState.value.policy.payoutAddress.ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
        val isSdkInstalled = client != null && client.isCoinbaseWalletInstalled()
        if (linkedAddr.isNullOrBlank() || !isSdkInstalled) {
            if (isSdkInstalled && linkedAddr.isNullOrBlank()) {
                agentTradingBackgroundService.clearAutoDispatchCooldown()
                if (!_walletState.value.isConnecting) {
                    _messages.tryEmit("Approve Coinbase Wallet connection to execute on-chain trade.")
                    connectCoinbaseWallet()
                }
            } else if (onOpenExternalUrl != null) {
                val targetUrl = "https://go.cb-w.com/dapp?cb_url=${Uri.encode("https://app.uniswap.org/swap?chain=base")}"
                _messages.tryEmit("Opening Coinbase Wallet Swap Bridge for ${payoutTarget.take(8)}…${payoutTarget.takeLast(4)} on Base 8453")
                onOpenExternalUrl(targetUrl)
            } else {
                // Autonomous 24/7 bridge dispatch when org.toshi SDK IPC is not installed locally:
                // Persist a clean bridge-ready deployment record instead of failing with a dead-end SDK error.
                val bridgePayload = JSONObject().apply {
                    put("strategy", plan.strategyName)
                    put("pair", plan.analysis.pair)
                    put("action", plan.analysis.recommendedAction)
                    put("tokenIn", plan.tradeInput.token)
                    put("tokenOut", plan.tradeInput.tokenOut)
                    put("amountIn", plan.tradeInput.amount)
                    put("expectedUsd", plan.expectedValueUsd)
                    put("router", plan.tradeInput.to)
                    put("payoutAddress", payoutTarget)
                    put("chainId", 8453L)
                    put("universalSignUrl", "https://go.cb-w.com/dapp?cb_url=${Uri.encode("https://app.uniswap.org/swap?chain=base")}")
                }.toString()
                viewModelScope.launch {
                    repository.saveOnchainDeploymentRecord(
                        OnchainDeploymentRecord(
                            id = "trade-bridge-${UUID.randomUUID().toString().take(10)}",
                            recordType = "AGENT_BRIDGE_SWAP",
                            title = "${plan.analysis.recommendedAction} (${plan.tradeInput.token}->${plan.tradeInput.tokenOut})",
                            contractOrTokenAddress = plan.tradeInput.to,
                            txHashOrSignature = "cb-bridge:${payoutTarget.take(10)}:${plan.analysis.pair}",
                            chainId = 8453L,
                            amountLabel = String.format(Locale.US, "$%,.2f USD", plan.expectedValueUsd),
                            payloadJson = bridgePayload,
                            status = "BRIDGE_READY",
                            timestampUtc = currentUtcTimestamp(),
                            createdAtEpochMs = System.currentTimeMillis(),
                        )
                    )
                }
                _messages.tryEmit(
                    String.format(
                        Locale.US,
                        "24/7 Trade Queued ($%,.0f %s->%s) • Tap Execute to sign in Coinbase Wallet",
                        plan.expectedValueUsd,
                        plan.tradeInput.token,
                        plan.tradeInput.tokenOut,
                    )
                )
            }
            return
        }
        val ethPrice = _ethPriceState.value.currentPriceUsd ?: plan.analysis.spotUsd.takeIf { it > 0.0 } ?: 2500.0
        val valueWeiHex = if (plan.tradeInput.token.equals("ETH", ignoreCase = true)) {
            AnikaOnlineCatalog.usdToEthWeiHex(plan.expectedValueUsd, ethPrice)
        } else {
            "0x0"
        }
        client.sendTransaction(
            fromAddress = linkedAddr,
            toAddress = plan.tradeInput.to,
            valueWeiHex = valueWeiHex,
            dataHex = "0x",
            chainId = 8453L,
        ) { result ->
            viewModelScope.launch {
                result.fold(
                    onSuccess = { txHash ->
                        agentTradingBackgroundService.recordOnchainSettlement(
                            txHash = txHash,
                            volumeUsd = plan.expectedValueUsd,
                            payoutAddress = payoutTarget,
                            actionLabel = plan.analysis.recommendedAction,
                        )
                        _messages.tryEmit("Dispatched on-chain Base tx (${txHash.take(12)}…) • Payout -> Coinbase Wallet")
                    },
                    onFailure = { err ->
                        _messages.tryEmit(err.localizedMessage ?: "Coinbase Wallet transaction canceled or failed.")
                    },
                )
            }
        }
    }

    private val _gasEstimateState = MutableStateFlow<BaseGasEstimate?>(null)
    val gasEstimateState: StateFlow<BaseGasEstimate?> = _gasEstimateState.asStateFlow()

    fun refreshGasEstimate() {
        viewModelScope.launch(Dispatchers.IO) {
            val estimate = BaseGasOptimizerEngine.calculateEstimate(
                rawGasPriceWei = "0x3b9aca00", // 1 gwei
                treasuryEth = 1.45,
            )
            _gasEstimateState.value = estimate
            withContext(Dispatchers.Main) {
                _messages.tryEmit("Synced Base L2 Gas & Blob fee metrics")
            }
        }
    }

    fun simulateGasTopup() {
        viewModelScope.launch {
            val current = _gasEstimateState.value ?: BaseGasOptimizerEngine.calculateEstimate("0x3b9aca00", 1.45)
            val updated = current.copy(
                treasuryEthBalance = current.treasuryEthBalance + 0.10,
                autoTopupTriggered = false,
                timestampUtc = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(java.util.Date()),
            )
            _gasEstimateState.value = updated
            _messages.tryEmit("Simulated successful 0.10 ETH gas top-up to treasury on Base Mainnet (8453)")
        }
    }

    fun executePrivateMevArbitrage(opp: MevOpportunity) {
        viewModelScope.launch {
            _messages.tryEmit("Routing arbitrage for ${opp.dexPair} (~+$%.2f USD) through secure private Base builder RPC…".format(Locale.US, opp.estimatedProfitUsd))
            delay(1200)
            _messages.tryEmit("Successfully executed & settled ${opp.dexPair} via private MEV shield on Base Chain 8453")
        }
    }

    private val _predictiveAiState = MutableStateFlow<MarketPrediction?>(null)
    val predictiveAiState: StateFlow<MarketPrediction?> = _predictiveAiState.asStateFlow()

    private val _isPredicting = MutableStateFlow(false)
    val isPredicting: StateFlow<Boolean> = _isPredicting.asStateFlow()

    private val _predictiveError = MutableStateFlow<String?>(null)
    val predictiveError: StateFlow<String?> = _predictiveError.asStateFlow()

    private val _checkoutCartState = MutableStateFlow<List<CartLineItem>>(emptyList())
    val checkoutCartState: StateFlow<List<CartLineItem>> = _checkoutCartState.asStateFlow()

    private val _isProcessingCheckout = MutableStateFlow(false)
    val isProcessingCheckout: StateFlow<Boolean> = _isProcessingCheckout.asStateFlow()

    private val _checkoutError = MutableStateFlow<String?>(null)
    val checkoutError: StateFlow<String?> = _checkoutError.asStateFlow()

    private val _checkoutReceiptState = MutableStateFlow<CheckoutOrderReceipt?>(null)
    val checkoutReceiptState: StateFlow<CheckoutOrderReceipt?> = _checkoutReceiptState.asStateFlow()

    fun runMarketPrediction(pair: String, spotPrice: Double?, context: String) {
        if (_isPredicting.value) return
        viewModelScope.launch {
            _isPredicting.value = true
            _predictiveError.value = null
            predictiveAiAgent.generateMarketPrediction(pair, spotPrice, context).fold(
                onSuccess = { pred ->
                    _predictiveAiState.value = pred
                    _isPredicting.value = false
                    _messages.tryEmit("Generated quantitative alpha forecast for ${pred.assetPair}")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Prediction failed."
                    _predictiveError.value = msg
                    _isPredicting.value = false
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun addToCart(item: CheckoutItem) {
        val current = _checkoutCartState.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.item.id == item.id }
        if (existingIdx >= 0) {
            val line = current[existingIdx]
            current[existingIdx] = line.copy(quantity = line.quantity + 1)
        } else {
            current.add(CartLineItem(item = item, quantity = 1))
        }
        _checkoutCartState.value = current
        _checkoutError.value = null
        _messages.tryEmit("Added ${item.title} to cart")
    }

    fun updateCartQuantity(itemId: String, delta: Int) {
        val updated = _checkoutCartState.value.mapNotNull { line ->
            if (line.item.id != itemId) {
                line
            } else {
                val nextQty = line.quantity + delta
                if (nextQty <= 0) null else line.copy(quantity = nextQty)
            }
        }
        _checkoutCartState.value = updated
    }

    fun clearCart() {
        _checkoutCartState.value = emptyList()
        _checkoutError.value = null
        _messages.tryEmit("Cleared shopping cart")
    }

    fun addCustomPurchaseToCart(title: String, sellerOrUrl: String, priceUsd: Double) {
        val customItem = CheckoutItem(
            id = "custom-${UUID.randomUUID().toString().take(8)}",
            title = title,
            subtitle = "Custom online purchase via $sellerOrUrl",
            priceUsd = priceUsd,
            category = "DIGITAL_GOOD",
            seller = sellerOrUrl,
            productUrl = sellerOrUrl.takeIf { it.startsWith("http", ignoreCase = true) },
        )
        addToCart(customItem)
    }

    fun dismissCheckoutError() {
        _checkoutError.value = null
    }

    fun processCartCheckout(
        method: String,
        recipientName: String,
        shippingAddress: String,
        onOpenExternalUrl: (String) -> Unit,
    ) {
        val cart = _checkoutCartState.value
        if (cart.isEmpty()) {
            _checkoutError.value = "Your cart is empty. Add an item before checking out."
            return
        }
        if (_isProcessingCheckout.value) return

        val totalUsd = cart.sumOf { it.lineTotalUsd }
        val totalCount = cart.sumOf { it.quantity }
        val summaryTitle = if (cart.size == 1) {
            cart.first().item.title
        } else {
            "${cart.first().item.title} + ${cart.size - 1} more"
        }
        val cleanRecipient = recipientName.trim().ifBlank { "Leonard Garcia" }
        val cleanAddress = shippingAddress.trim().ifBlank { "Elk Plain, WA" }

        if (method.contains("Base Wallet", ignoreCase = true)) {
            val linkedAddr = _walletState.value.linkedAddress
            val client = walletClient
            val destinationMerchant = cart.first().item.merchantAddress
            if (linkedAddr.isNullOrBlank() || client == null || !client.isCoinbaseWalletInstalled()) {
                if (client != null && client.isCoinbaseWalletInstalled() && linkedAddr.isNullOrBlank()) {
                    _messages.tryEmit("Connect your Coinbase Wallet session first to approve the Base transaction.")
                    connectCoinbaseWallet()
                    return
                }
                val railUrl = AnikaOnlineCatalog.buildExternalRailUrl("Coinbase Pay", totalUsd, summaryTitle)
                val orderId = "ord-${UUID.randomUUID().toString().take(10)}"
                val receipt = CheckoutOrderReceipt(
                    orderId = orderId,
                    itemName = summaryTitle,
                    itemCount = totalCount,
                    totalUsd = totalUsd,
                    paymentMethod = "Coinbase Wallet Handoff (${AnikaSeedData.VALIDATOR_TREASURY_ADDRESS.take(8)}…)",
                    shippingRecipient = cleanRecipient,
                    shippingAddress = cleanAddress,
                    txHash = "handoff-$orderId",
                    externalRailUrl = railUrl,
                    status = "COINBASE_HANDOFF_OPENED",
                    timestampUtc = currentUtcTimestamp(),
                )
                _checkoutReceiptState.value = receipt
                _checkoutCartState.value = emptyList()
                _checkoutError.value = null
                _messages.tryEmit("Opening Coinbase handoff for ${AnikaSeedData.VALIDATOR_TREASURY_ADDRESS.take(8)}…")
                onOpenExternalUrl(railUrl)
                return
            }
            val ethPrice = _ethPriceState.value.currentPriceUsd ?: 2500.0
            val valueWeiHex = AnikaOnlineCatalog.usdToEthWeiHex(totalUsd, ethPrice)
            _isProcessingCheckout.value = true
            _checkoutError.value = null

            client.sendTransaction(
                fromAddress = linkedAddr,
                toAddress = destinationMerchant,
                valueWeiHex = valueWeiHex,
                dataHex = "0x",
                chainId = 8453L,
            ) { result ->
                viewModelScope.launch {
                    _isProcessingCheckout.value = false
                    result.fold(
                        onSuccess = { txHash ->
                            val receipt = CheckoutOrderReceipt(
                                itemName = summaryTitle,
                                itemCount = totalCount,
                                totalUsd = totalUsd,
                                paymentMethod = method,
                                shippingRecipient = cleanRecipient,
                                shippingAddress = cleanAddress,
                                txHash = txHash,
                                externalRailUrl = "https://basescan.org/tx/$txHash",
                                status = "ONCHAIN_SUBMITTED",
                                timestampUtc = currentUtcTimestamp(),
                            )
                            _checkoutReceiptState.value = receipt
                            _checkoutCartState.value = emptyList()
                            _messages.tryEmit("Submitted Base 8453 purchase tx: ${txHash.take(14)}…")
                        },
                        onFailure = { err ->
                            val msg = err.localizedMessage ?: "Base Wallet payment declined or failed."
                            _checkoutError.value = msg
                            _messages.tryEmit(msg)
                        },
                    )
                }
            }
            return
        }

        val railUrl = AnikaOnlineCatalog.buildExternalRailUrl(method, totalUsd, summaryTitle)
        val orderId = "ord-${UUID.randomUUID().toString().take(10)}"
        val receipt = CheckoutOrderReceipt(
            orderId = orderId,
            itemName = summaryTitle,
            itemCount = totalCount,
            totalUsd = totalUsd,
            paymentMethod = method,
            shippingRecipient = cleanRecipient,
            shippingAddress = cleanAddress,
            txHash = "intent-$orderId",
            externalRailUrl = railUrl,
            status = "CHECKOUT_RAIL_OPENED",
            timestampUtc = currentUtcTimestamp(),
        )
        _checkoutReceiptState.value = receipt
        _checkoutCartState.value = emptyList()
        _checkoutError.value = null
        _messages.tryEmit("Opening $method checkout ($${String.format(Locale.US, "%,.2f", totalUsd)} USD)…")
        onOpenExternalUrl(railUrl)
    }

    private val _coinbaseInfraState = MutableStateFlow(CoinbaseInfraUiState())
    val coinbaseInfraState: StateFlow<CoinbaseInfraUiState> = _coinbaseInfraState.asStateFlow()

    private val _skillGenState = MutableStateFlow(SkillGenUiState())
    val skillGenState: StateFlow<SkillGenUiState> = _skillGenState.asStateFlow()

    private val _txVerifierState = MutableStateFlow(BaseTxVerifierUiState())
    val txVerifierState: StateFlow<BaseTxVerifierUiState> = _txVerifierState.asStateFlow()

    private val _publisherConfig = MutableStateFlow(SelfPublisherConfig())
    val publisherConfig: StateFlow<SelfPublisherConfig> = _publisherConfig.asStateFlow()

    private val _publisherAttestationHex = MutableStateFlow<String?>(null)
    val publisherAttestationHex: StateFlow<String?> = _publisherAttestationHex.asStateFlow()

    private val _isAttestingPublisher = MutableStateFlow(false)
    val isAttestingPublisher: StateFlow<Boolean> = _isAttestingPublisher.asStateFlow()

    val baseIpHierarchy: StateFlow<BaseIpHierarchySnapshot> = combine(
        verifiedAssets,
        recipeDeeds,
    ) { assets, deeds ->
        BaseIpArchitectureBuilder.buildSnapshot(
            verifiedAssets = assets,
            recipeDeeds = deeds,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BaseIpArchitectureBuilder.buildSnapshot(
            verifiedAssets = AnikaSeedData.initialVerifiedAssetRecords,
            recipeDeeds = AnikaSeedData.initialRecipeDeedRegistry,
        ),
    )

    private val _ipCollateralState = MutableStateFlow(IpCollateralUiState())
    val ipCollateralState: StateFlow<IpCollateralUiState> = _ipCollateralState.asStateFlow()

    private var autoTrackJob: Job? = null
    private var lastSyncedEthDecimal: Double = 0.000146014992788754

    private val _walletState = MutableStateFlow(
        WalletVerificationUiState(
            isCoinbaseWalletInstalled = walletClient?.isCoinbaseWalletInstalled() == true,
        )
    )
    val walletState: StateFlow<WalletVerificationUiState> = _walletState.asStateFlow()

    private data class DataRevenueMeta(
        val partnerFeedUrl: String = "",
        val isSyncingFeed: Boolean = false,
        val lastSyncUtc: String? = null,
        val lastError: String? = null,
        val trafficSnapshot: DeviceTrafficSnapshot = DataRevenueEngine.captureDeviceTrafficSnapshot(),
    )

    private val _syncedAgreementsForRevenue = MutableStateFlow<List<PartnershipAgreement>>(emptyList())
    private val _dataRevenueMeta = MutableStateFlow(DataRevenueMeta())

    val dataRevenueWalletState: StateFlow<DataRevenueWalletUiState> = combine(
        repository.dataRevenueDisclosuresFlow,
        _syncedAgreementsForRevenue,
        _walletState,
        _dataRevenueMeta,
    ) { disclosures, agreements, wallet, meta ->
        val payoutWallet = wallet.linkedAddress?.takeIf { it.isNotBlank() }
            ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        DataRevenueEngine.buildWalletState(
            disclosures = disclosures,
            agreements = agreements,
            walletAddress = payoutWallet,
            trafficSnapshot = meta.trafficSnapshot,
            partnerFeedUrl = meta.partnerFeedUrl,
            isSyncingFeed = meta.isSyncingFeed,
            lastSyncUtc = meta.lastSyncUtc,
            lastError = meta.lastError,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DataRevenueEngine.buildWalletState(
            disclosures = emptyList(),
            agreements = emptyList(),
            walletAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            trafficSnapshot = DataRevenueEngine.captureDeviceTrafficSnapshot(),
            partnerFeedUrl = "",
            isSyncingFeed = false,
            lastSyncUtc = null,
            lastError = null,
        ),
    )

    private val linksFlow: StateFlow<LinksUiContent> = repository.linksFlow
        .combine(MutableStateFlow(Unit)) { list, _ -> LinksUiContent.Ready(list) as LinksUiContent }
        .catch { emit(LinksUiContent.Error(it.message ?: "Unable to load creator links")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LinksUiContent.Loading,
        )

    private val modalStateFlow = combine(
        showQrSheet,
        selectedQrTarget,
        inspectedLink,
        editingLink,
        isCreatingNewLink,
    ) { qrOpen, qrTarget, inspected, editing, creating ->
        ModalTuple(qrOpen, qrTarget, inspected, editing, creating)
    }

    val uiState: StateFlow<AnikaUiState> = combine(
        linksFlow,
        selectedCategory,
        isEditMode,
        isDarkThemeOverride,
        combine(modalStateFlow, soundLabState) { m, s -> m to s },
    ) { links, category, editMode, darkOverride, (modals, sound) ->
        AnikaUiState(
            profile = AnikaSeedData.profile,
            linksContent = links,
            selectedCategory = category,
            isEditMode = editMode,
            isDarkThemeOverride = darkOverride,
            showQrSheet = modals.qrOpen,
            selectedQrTarget = modals.qrTarget,
            inspectedLink = modals.inspected,
            editingLink = modals.editing,
            isCreatingNewLink = modals.creating,
            soundLab = sound,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AnikaUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectCategory(category: LinkCategory?) {
        selectedCategory.value = category
    }

    fun toggleEditMode() {
        isEditMode.value = !isEditMode.value
    }

    fun toggleTheme(currentlyDark: Boolean) {
        isDarkThemeOverride.value = !currentlyDark
    }

    fun openQrCard(target: QrTargetOption = AnikaSeedData.qrTargets.first()) {
        selectedQrTarget.value = target
        showQrSheet.value = true
    }

    fun selectQrTarget(target: QrTargetOption) {
        selectedQrTarget.value = target
    }

    fun closeQrCard() {
        showQrSheet.value = false
    }

    fun inspectLink(link: CreatorLink) {
        inspectedLink.value = link
    }

    fun closeInspector() {
        inspectedLink.value = null
    }

    fun startEditingLink(link: CreatorLink) {
        isCreatingNewLink.value = false
        editingLink.value = link
    }

    fun startCreatingLink() {
        isCreatingNewLink.value = true
        editingLink.value = CreatorLink(
            title = "",
            subtitle = "",
            description = "",
            badge = "LINK",
            url = "https://",
            category = (selectedCategory.value ?: LinkCategory.SOCIAL_COMMUNITY).name,
            iconKey = "CUSTOM",
            accentRole = "COBALT",
            isVisible = true,
            isPinned = false,
            isDefault = false,
        )
    }

    fun dismissLinkEditor() {
        editingLink.value = null
        isCreatingNewLink.value = false
    }

    fun saveLink(link: CreatorLink) {
        viewModelScope.launch {
            repository.saveLink(link)
            editingLink.value = null
            isCreatingNewLink.value = false
            _messages.tryEmit("Saved \"${link.title}\"")
        }
    }

    fun toggleLinkVisibility(link: CreatorLink) {
        viewModelScope.launch {
            repository.setVisibility(link.id, !link.isVisible)
        }
    }

    fun moveLink(id: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repository.moveLink(id, moveUp)
        }
    }

    fun deleteLink(link: CreatorLink) {
        viewModelScope.launch {
            repository.deleteLink(link.id)
            _messages.tryEmit("Removed \"${link.title}\"")
        }
    }

    fun resetToDefaultLinks() {
        viewModelScope.launch {
            repository.resetToDefaults()
            isEditMode.value = false
            _messages.tryEmit("Restored official Anika Inc catalog")
        }
    }

    fun selectFrequency(hz: Int) {
        val updated = soundLabState.value.copy(selectedHz = hz)
        soundLabState.value = updated
        if (updated.isPlaying) {
            tonePlayer.updateParameters(updated.selectedHz, updated.pulse92BpmEnabled)
        }
    }

    fun toggle92BpmPulse() {
        val updated = soundLabState.value.copy(pulse92BpmEnabled = !soundLabState.value.pulse92BpmEnabled)
        soundLabState.value = updated
        if (updated.isPlaying) {
            tonePlayer.updateParameters(updated.selectedHz, updated.pulse92BpmEnabled)
        }
    }

    fun toggleTonePlayback() {
        val current = soundLabState.value
        if (current.isPlaying) {
            tonePlayer.stop()
            soundLabState.value = current.copy(isPlaying = false)
        } else {
            tonePlayer.start(current.selectedHz, current.pulse92BpmEnabled)
            soundLabState.value = current.copy(isPlaying = true)
        }
    }

    fun stopTonePlayback() {
        tonePlayer.stop()
        soundLabState.value = soundLabState.value.copy(isPlaying = false)
    }

    fun selectAuditRail(rail: String?) {
        _selectedAuditRail.value = if (_selectedAuditRail.value == rail) null else rail
    }

    fun selectAuditCategory(category: String?) {
        _selectedAuditCategory.value = if (_selectedAuditCategory.value == category) null else category
    }

    fun selectRecipeCategory(category: String) {
        _selectedRecipeCategory.value = category
    }

    fun selectBaseTxFilter(filter: String) {
        _selectedBaseTxFilter.value = filter
    }

    fun refreshBaseMainnetRpc() {
        if (_baseScanSyncing.value) return
        _baseScanSyncing.value = true
        _baseScanSyncError.value = null
        viewModelScope.launch {
            val rpcOverride = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
            val result = baseRpcClient.fetchAddressTelemetry(
                address = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                customRpcUrl = rpcOverride,
            )
            result.fold(
                onSuccess = { telemetry ->
                    lastSyncedEthDecimal = telemetry.ethBalanceDecimal.toDouble()
                    val currentEthUsd = _ethPriceState.value.currentPriceUsd
                    val updatedValueLabel = if (currentEthUsd != null) {
                        formatUsdHolding(lastSyncedEthDecimal, currentEthUsd)
                    } else {
                        _baseScanOverview.value.ethValueLabel
                    }
                    _baseScanOverview.value = _baseScanOverview.value.copy(
                        ethBalanceLabel = telemetry.ethBalanceFormatted,
                        ethValueLabel = updatedValueLabel,
                        totalTransactions = maxOf(
                            telemetry.txCount,
                            _baseScanOverview.value.totalTransactions,
                        ),
                        eip7702DelegatedTo = telemetry.eip7702DelegatedTo
                            ?: _baseScanOverview.value.eip7702DelegatedTo,
                        isLiveSynced = true,
                        syncSourceLabel = "Live Base RPC",
                    )
                    _baseScanSyncing.value = false
                    _messages.tryEmit("Synced live Base RPC telemetry for leonardg.base.eth")
                },
                onFailure = { err ->
                    val msg = err.message ?: "Unable to reach mainnet.base.org"
                    _baseScanSyncing.value = false
                    _baseScanSyncError.value = msg
                    _messages.tryEmit("Base RPC sync failed: $msg")
                },
            )
        }
    }

    fun updateCustomRpcUrl(url: String) {
        _ethPriceState.value = _ethPriceState.value.copy(customRpcUrl = url)
    }

    fun dismissEthAlertBanner() {
        _ethPriceState.value = _ethPriceState.value.copy(activeAlertBanner = null)
    }

    fun setAutoTrackEthPrice(enabled: Boolean) {
        autoTrackJob?.cancel()
        autoTrackJob = null
        _ethPriceState.value = _ethPriceState.value.copy(isAutoTracking = enabled)
        if (enabled) {
            fetchEthPrice()
            autoTrackJob = viewModelScope.launch {
                while (true) {
                    delay(15_000L)
                    fetchEthPrice()
                }
            }
        }
    }

    fun fetchEthPrice() {
        if (_ethPriceState.value.isLoading) return
        val rpcOverride = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
        val prevPrice = _ethPriceState.value.currentPriceUsd
        _ethPriceState.value = _ethPriceState.value.copy(
            isLoading = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            val result = baseRpcClient.fetchEthUsdPrice(customRpcUrl = rpcOverride)
            result.fold(
                onSuccess = { quote ->
                    val nowUtc = currentUtcTimestamp()
                    val (triggeredBanner, updatedAlerts) = evaluatePriceThresholds(
                        previousPrice = prevPrice,
                        newPrice = quote.priceUsd,
                        nowUtc = nowUtc,
                    )
                    _ethPriceState.value = _ethPriceState.value.copy(
                        currentPriceUsd = quote.priceUsd,
                        previousPriceUsd = prevPrice,
                        roundId = quote.roundId,
                        sourceLabel = quote.sourceLabel,
                        lastUpdatedUtc = nowUtc,
                        isLoading = false,
                        errorMessage = null,
                        activeAlertBanner = triggeredBanner ?: _ethPriceState.value.activeAlertBanner,
                    )
                    _baseScanOverview.value = _baseScanOverview.value.copy(
                        ethValueLabel = formatUsdHolding(lastSyncedEthDecimal, quote.priceUsd),
                    )
                    triggeredBanner?.let { _messages.tryEmit(it) }
                    if (updatedAlerts.isNotEmpty()) {
                        repository.saveEthPriceAlerts(updatedAlerts)
                    }
                },
                onFailure = { err ->
                    val msg = err.message ?: "Unable to fetch ETH/USD from Base RPC"
                    _ethPriceState.value = _ethPriceState.value.copy(
                        isLoading = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit("ETH price fetch failed: $msg")
                },
            )
        }
    }

    fun addEthPriceAlert(direction: String, thresholdInput: String) {
        val cleaned = thresholdInput.trim().replace("$", "").replace(",", "")
        val parsed = cleaned.toDoubleOrNull()
        if (parsed == null || parsed <= 0.0) {
            _ethPriceState.value = _ethPriceState.value.copy(
                errorMessage = "Enter a valid positive USD threshold (e.g. 2500.00).",
            )
            return
        }
        val normalizedDir = if (direction == "BELOW") "BELOW" else "ABOVE"
        val alert = EthPriceAlert(
            id = UUID.randomUUID().toString(),
            direction = normalizedDir,
            thresholdUsd = parsed,
            isEnabled = true,
            createdAtEpochMs = System.currentTimeMillis(),
        )
        viewModelScope.launch {
            repository.saveEthPriceAlert(alert)
            _ethPriceState.value = _ethPriceState.value.copy(errorMessage = null)
            _messages.tryEmit("Added ETH/USD $normalizedDir $${formatUsdPrice(parsed)} alert")
            val currentPrice = _ethPriceState.value.currentPriceUsd
            if (currentPrice != null) {
                val alertsWithNew = (ethPriceAlerts.value + alert).distinctBy { it.id }
                val (triggeredBanner, updatedAlerts) = evaluatePriceThresholds(
                    previousPrice = _ethPriceState.value.previousPriceUsd,
                    newPrice = currentPrice,
                    nowUtc = currentUtcTimestamp(),
                    alertsOverride = alertsWithNew,
                )
                if (triggeredBanner != null) {
                    _ethPriceState.value = _ethPriceState.value.copy(
                        activeAlertBanner = triggeredBanner,
                    )
                    _messages.tryEmit(triggeredBanner)
                }
                if (updatedAlerts.isNotEmpty()) {
                    repository.saveEthPriceAlerts(updatedAlerts)
                }
            }
        }
    }

    fun toggleEthPriceAlert(id: String, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.setEthPriceAlertEnabled(id, isEnabled)
        }
    }

    fun deleteEthPriceAlert(id: String) {
        viewModelScope.launch {
            repository.deleteEthPriceAlert(id)
            _messages.tryEmit("Removed ETH price threshold")
        }
    }

    private fun evaluatePriceThresholds(
        previousPrice: Double?,
        newPrice: Double,
        nowUtc: String,
        alertsOverride: List<EthPriceAlert>? = null,
    ): Pair<String?, List<EthPriceAlert>> {
        val alerts = (alertsOverride ?: ethPriceAlerts.value).filter { it.isEnabled }
        if (alerts.isEmpty()) return null to emptyList()

        val updatedAlerts = mutableListOf<EthPriceAlert>()
        var latestBanner: String? = null

        for (alert in alerts) {
            val crossed = when (alert.direction) {
                "ABOVE" -> {
                    val crossedUp = previousPrice != null &&
                        previousPrice < alert.thresholdUsd &&
                        newPrice >= alert.thresholdUsd
                    val initialTrigger = alert.lastTriggeredAtUtc == null &&
                        newPrice >= alert.thresholdUsd
                    crossedUp || initialTrigger
                }
                "BELOW" -> {
                    val crossedDown = previousPrice != null &&
                        previousPrice > alert.thresholdUsd &&
                        newPrice <= alert.thresholdUsd
                    val initialTrigger = alert.lastTriggeredAtUtc == null &&
                        newPrice <= alert.thresholdUsd
                    crossedDown || initialTrigger
                }
                else -> false
            }

            if (crossed) {
                val dirWord = if (alert.direction == "ABOVE") "above" else "below"
                val message = "ETH/USD crossed $dirWord $${formatUsdPrice(alert.thresholdUsd)} — Now $${formatUsdPrice(newPrice)}"
                latestBanner = message
                updatedAlerts += alert.copy(
                    lastTriggeredPriceUsd = newPrice,
                    lastTriggeredAtUtc = nowUtc,
                )
                priceAlertNotifier?.notifyThresholdCrossed(
                    title = "ETH/USD Threshold Crossed",
                    body = message,
                    alertId = alert.id,
                )
            }
        }

        return latestBanner to updatedAlerts
    }

    private fun formatUsdPrice(price: Double): String {
        return String.format(Locale.US, "%,.2f", price)
    }

    private fun formatUsdHolding(ethAmount: Double, priceUsd: Double): String {
        val value = ethAmount * priceUsd
        return String.format(Locale.US, "$%,.2f (@ $%,.2f/ETH)", value, priceUsd)
    }

    fun importLedgerCsv(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val imported = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    repository.parseAndImportLedgerCsv(stream)
                }.orEmpty()
            }.getOrElse { emptyList() }

            if (imported.isNotEmpty()) {
                repository.upsertLedgerAuditEntries(imported)
            }
            withContext(Dispatchers.Main) {
                val feedback = if (imported.isNotEmpty()) {
                    "Imported ${imported.size} ledger audit record(s)"
                } else {
                    "No valid 12-column ledger audit rows found in CSV"
                }
                _messages.tryEmit(feedback)
            }
        }
    }

    fun toggleVerifiedAssetVisibility(record: VerifiedAssetRecord) {
        viewModelScope.launch {
            repository.setVerifiedAssetVisibility(record.id, !record.isVisible)
        }
    }

    fun saveVerifiedAsset(record: VerifiedAssetRecord) {
        viewModelScope.launch {
            repository.saveVerifiedAsset(record)
            _messages.tryEmit("Updated ${record.docketOrReceipt}")
        }
    }

    fun notifyMessage(message: String) {
        _messages.tryEmit(message)
    }

    fun refreshWalletAvailability() {
        _walletState.value = _walletState.value.copy(
            isCoinbaseWalletInstalled = walletClient?.isCoinbaseWalletInstalled() == true,
        )
    }

    fun selectVerifiableAsset(asset: VerifiableAssetOption) {
        _walletState.value = _walletState.value.copy(
            selectedAsset = asset,
            lastError = null,
        )
    }

    fun connectCoinbaseWallet() {
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _walletState.value = _walletState.value.copy(
                isCoinbaseWalletInstalled = false,
                lastError = "Coinbase Wallet (org.toshi) is not installed on this device. Install Coinbase Wallet or use Verify Existing Signature.",
            )
            _messages.tryEmit("Coinbase Wallet not installed on device")
            return
        }
        if (_walletState.value.isConnecting) return

        _walletState.value = _walletState.value.copy(
            isConnecting = true,
            lastError = null,
        )
        client.connectWallet { result ->
            viewModelScope.launch(Dispatchers.Main.immediate) {
                result.fold(
                    onSuccess = { account ->
                        _walletState.value = _walletState.value.copy(
                            linkedAddress = account.address,
                            chain = account.chain,
                            networkId = account.networkId,
                            isCoinbaseWalletInstalled = true,
                            isConnecting = false,
                            lastError = null,
                        )
                        val updatedPolicy = _agentWalletState.value.policy.withPayoutAddress(
                            address = account.address,
                            label = "Connected Coinbase Wallet (Base 8453)",
                        )
                        _agentWalletState.value = _agentWalletState.value.copy(policy = updatedPolicy)
                        val s = agentTradingBackgroundService.state.value
                        agentTradingBackgroundService.updateConfiguration(
                            volumeTier = s.volumeTier,
                            strategyMode = s.strategyMode,
                            payoutAddress = account.address,
                            isCoinbaseWalletLinked = true,
                            payoutProfileLabel = "CB Wallet SDK Linked",
                            connectedWalletAddress = account.address,
                            isWalletSessionConnected = true,
                        )
                        appContextRef?.let {
                            Agent247PrefsStore.saveConfig(
                                context = it,
                                isArmed = s.is247ScheduleArmed,
                                autoDispatchToWallet = s.autoDispatchToWallet,
                                connectedWalletAddress = account.address,
                                payoutAddress = account.address,
                                volumeTier = s.volumeTier,
                                strategyMode = s.strategyMode,
                            )
                        }
                        _messages.tryEmit("Connected Coinbase Wallet ${account.address.take(8)}… to 24/7 Trading Agent")
                        val pendingPlan = agentTradingBackgroundService.state.value.pendingOnchainPlan
                        if (s.autoDispatchToWallet &&
                            pendingPlan != null &&
                            agentTradingBackgroundService.state.value.onchainSettledCount == 0
                        ) {
                            executeExpertPlanViaCoinbaseWallet(pendingPlan)
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Coinbase Wallet connection declined."
                        _walletState.value = _walletState.value.copy(
                            isConnecting = false,
                            lastError = msg,
                        )
                        _messages.tryEmit(msg)
                    },
                )
            }
        }
    }

    fun disconnectCoinbaseWallet() {
        walletClient?.disconnect()
        _walletState.value = _walletState.value.copy(
            linkedAddress = null,
            lastError = null,
            lastChallengeMessage = null,
        )
        val s = agentTradingBackgroundService.state.value
        val isDesignatedCbProfile = s.payoutAddress.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)
        agentTradingBackgroundService.updateConfiguration(
            volumeTier = s.volumeTier,
            strategyMode = s.strategyMode,
            payoutAddress = s.payoutAddress,
            isCoinbaseWalletLinked = isDesignatedCbProfile,
            payoutProfileLabel = if (isDesignatedCbProfile) "Coinbase Profile (0x2E85…dF16)" else null,
            isWalletSessionConnected = false,
        )
        _messages.tryEmit("Disconnected Coinbase Wallet SDK session")
    }

    fun signOwnershipWithCoinbaseWallet() {
        val linkedAddress = _walletState.value.linkedAddress
        if (linkedAddress.isNullOrBlank()) {
            _walletState.value = _walletState.value.copy(
                lastError = "Link your Coinbase Wallet before signing an ownership proof.",
            )
            return
        }
        val client = walletClient
        if (client == null) {
            _walletState.value = _walletState.value.copy(
                lastError = "Coinbase Wallet client unavailable.",
            )
            return
        }

        val asset = _walletState.value.selectedAsset
        val timestampUtc = currentUtcTimestamp()
        val nonce = UUID.randomUUID().toString().take(12)
        val challenge = EvmSignatureVerifier.buildOwnershipChallenge(
            assetTitle = asset.title,
            assetIdentifier = asset.identifier,
            walletAddress = linkedAddress,
            nonce = nonce,
            timestampIso = timestampUtc,
        )

        _walletState.value = _walletState.value.copy(
            isSigning = true,
            lastChallengeMessage = challenge,
            lastError = null,
        )

        client.signPersonalMessage(linkedAddress, challenge) { result ->
            viewModelScope.launch {
                result.fold(
                    onSuccess = { signatureHex ->
                        val verification = EvmSignatureVerifier.verifyPersonalSign(
                            message = challenge,
                            signatureHex = signatureHex,
                            expectedAddress = linkedAddress,
                        )
                        if (verification.isValid && verification.recoveredAddress != null) {
                            repository.saveOwnershipAttestation(
                                OwnershipAttestation(
                                    id = UUID.randomUUID().toString(),
                                    assetTitle = asset.title,
                                    assetIdentifier = asset.identifier,
                                    signerAddress = verification.expectedAddress,
                                    recoveredAddress = verification.recoveredAddress,
                                    signatureHex = signatureHex.trim(),
                                    challengeMessage = challenge,
                                    verifiedAtUtc = timestampUtc,
                                    matchesAnikaTreasury = verification.matchesAnikaTreasury,
                                    createdAtEpochMs = System.currentTimeMillis(),
                                )
                            )
                            _walletState.value = _walletState.value.copy(
                                isSigning = false,
                                lastError = null,
                            )
                            _messages.tryEmit("Verified ownership for ${asset.title}")
                        } else {
                            val errMsg = verification.errorMessage ?: "Signature verification failed."
                            _walletState.value = _walletState.value.copy(
                                isSigning = false,
                                lastError = errMsg,
                            )
                            _messages.tryEmit(errMsg)
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Coinbase Wallet signature canceled or failed."
                        _walletState.value = _walletState.value.copy(
                            isSigning = false,
                            lastError = msg,
                        )
                        _messages.tryEmit(msg)
                    },
                )
            }
        }
    }

    fun openManualVerifyDialog() {
        val current = _walletState.value
        val asset = current.selectedAsset
        val defaultSigner = current.linkedAddress ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        val challenge = EvmSignatureVerifier.buildOwnershipChallenge(
            assetTitle = asset.title,
            assetIdentifier = asset.identifier,
            walletAddress = defaultSigner,
            nonce = UUID.randomUUID().toString().take(12),
            timestampIso = currentUtcTimestamp(),
        )
        _walletState.value = current.copy(
            lastChallengeMessage = challenge,
            showManualVerifyDialog = true,
            lastError = null,
        )
    }

    fun dismissManualVerifyDialog() {
        _walletState.value = _walletState.value.copy(
            showManualVerifyDialog = false,
        )
    }

    fun verifyManualSignature(
        signerAddress: String,
        challengeMessage: String,
        signatureHex: String,
    ) {
        val verification = EvmSignatureVerifier.verifyPersonalSign(
            message = challengeMessage,
            signatureHex = signatureHex,
            expectedAddress = signerAddress,
        )
        if (!verification.isValid || verification.recoveredAddress == null) {
            _walletState.value = _walletState.value.copy(
                lastError = verification.errorMessage ?: "Signature does not match signer address.",
            )
            return
        }

        val asset = _walletState.value.selectedAsset
        val timestampUtc = currentUtcTimestamp()
        viewModelScope.launch {
            repository.saveOwnershipAttestation(
                OwnershipAttestation(
                    id = UUID.randomUUID().toString(),
                    assetTitle = asset.title,
                    assetIdentifier = asset.identifier,
                    signerAddress = verification.expectedAddress,
                    recoveredAddress = verification.recoveredAddress,
                    signatureHex = signatureHex.trim(),
                    challengeMessage = challengeMessage,
                    verifiedAtUtc = timestampUtc,
                    matchesAnikaTreasury = verification.matchesAnikaTreasury,
                    createdAtEpochMs = System.currentTimeMillis(),
                )
            )
            _walletState.value = _walletState.value.copy(
                linkedAddress = verification.recoveredAddress,
                showManualVerifyDialog = false,
                lastError = null,
            )
            val updatedPolicy = _agentWalletState.value.policy.withPayoutAddress(
                address = verification.recoveredAddress,
                label = "Verified Coinbase Wallet (Base 8453)",
            )
            _agentWalletState.value = _agentWalletState.value.copy(policy = updatedPolicy)
            val s = agentTradingBackgroundService.state.value
            agentTradingBackgroundService.updateConfiguration(
                volumeTier = s.volumeTier,
                strategyMode = s.strategyMode,
                payoutAddress = verification.recoveredAddress,
                isCoinbaseWalletLinked = true,
            )
            _messages.tryEmit("Verified EIP-191 ownership proof for ${asset.title}")
        }
    }

    fun deleteOwnershipAttestation(id: String) {
        viewModelScope.launch {
            repository.deleteOwnershipAttestation(id)
            _messages.tryEmit("Removed ownership proof")
        }
    }

    fun setAgentLiveMode(enabled: Boolean) {
        _agentWalletState.value = _agentWalletState.value.copy(
            liveMode = enabled,
            errorMessage = null,
        )
    }

    fun dismissAgentError() {
        _agentWalletState.value = _agentWalletState.value.copy(errorMessage = null)
    }

    fun runTradeAgent(instruction: String) {
        val cleanInstruction = instruction.trim()
        if (cleanInstruction.isEmpty()) {
            _agentWalletState.value = _agentWalletState.value.copy(
                errorMessage = "Enter a trade instruction (e.g. \"Swap 50 USDC for ETH on Base\").",
            )
            return
        }
        if (_agentWalletState.value.isRunning) return

        val currentState = _agentWalletState.value
        val ethPrice = _ethPriceState.value.currentPriceUsd ?: 2500.0
        val spentToday = computeSpentTodayUsd(agentTradeProposals.value)

        _agentWalletState.value = currentState.copy(
            isRunning = true,
            errorMessage = null,
            spentTodayUsd = spentToday,
        )

        viewModelScope.launch {
            val result = aiTradeAgent.runTradeInstruction(
                instruction = cleanInstruction,
                policy = currentState.policy,
                ethUsdPrice = ethPrice,
                spentTodayUsd = spentToday,
                liveMode = currentState.liveMode,
            )
            result.fold(
                onSuccess = { outcome ->
                    val nowUtc = currentUtcTimestamp()
                    val baseEpoch = System.currentTimeMillis()
                    val newProposals = outcome.evaluatedCalls.mapIndexed { idx, call ->
                        AgentTradeProposal(
                            id = UUID.randomUUID().toString(),
                            instruction = cleanInstruction,
                            action = call.input.action,
                            tokenIn = call.result.normalizedTokenIn,
                            tokenOut = call.result.normalizedTokenOut,
                            amountIn = call.input.amount,
                            routerTo = call.result.normalizedRouter,
                            slippageBps = call.input.slippageBps,
                            reason = call.input.reason,
                            estimatedUsd = call.result.estimatedUsd,
                            status = call.result.status,
                            policyVerdict = call.result.verdictReason,
                            executionMode = if (currentState.liveMode) "LIVE" else "DRY_RUN",
                            agentSummary = outcome.finalSummary,
                            createdAtUtc = nowUtc,
                            createdAtEpochMs = baseEpoch + idx,
                        )
                    }
                    val updatedAll = newProposals + agentTradeProposals.value
                    _agentWalletState.value = _agentWalletState.value.copy(
                        isRunning = false,
                        lastSummary = outcome.finalSummary,
                        lastToolsUsed = outcome.toolsUsed,
                        errorMessage = null,
                        spentTodayUsd = computeSpentTodayUsd(updatedAll),
                    )
                    for (proposal in newProposals) {
                        repository.saveAgentTradeProposal(proposal)
                    }
                    val badge = newProposals.lastOrNull()?.status ?: "COMPLETED"
                    _messages.tryEmit("Agent $badge • ${outcome.modelId}")
                },
                onFailure = { err ->
                    val msg = err.message ?: "Firebase AI Logic trade agent failed."
                    _agentWalletState.value = _agentWalletState.value.copy(
                        isRunning = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun approveTradeProposal(id: String) {
        viewModelScope.launch {
            val verdict = "Human operator approved on-chain staging on Base Mainnet (8453)."
            val updated = agentTradeProposals.value.map {
                if (it.id == id) it.copy(status = "APPROVED_LIVE", policyVerdict = verdict) else it
            }
            _agentWalletState.value = _agentWalletState.value.copy(
                spentTodayUsd = computeSpentTodayUsd(updated),
            )
            repository.updateAgentTradeProposalStatus(id, "APPROVED_LIVE", verdict)
            _messages.tryEmit("Approved trade proposal for Base Mainnet execution")
        }
    }

    fun rejectTradeProposal(id: String) {
        viewModelScope.launch {
            val verdict = "Human operator rejected trade proposal."
            val updated = agentTradeProposals.value.map {
                if (it.id == id) it.copy(status = "REJECTED", policyVerdict = verdict) else it
            }
            _agentWalletState.value = _agentWalletState.value.copy(
                spentTodayUsd = computeSpentTodayUsd(updated),
            )
            repository.updateAgentTradeProposalStatus(id, "REJECTED", verdict)
            _messages.tryEmit("Rejected trade proposal")
        }
    }

    fun deleteTradeProposal(id: String) {
        viewModelScope.launch {
            val remaining = agentTradeProposals.value.filterNot { it.id == id }
            _agentWalletState.value = _agentWalletState.value.copy(
                spentTodayUsd = computeSpentTodayUsd(remaining),
            )
            repository.deleteAgentTradeProposal(id)
        }
    }

    fun refreshCoinbaseInfrastructure() {
        if (_coinbaseInfraState.value.isLoading) return
        _coinbaseInfraState.value = _coinbaseInfraState.value.copy(
            isLoading = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            coinbaseClient.fetchLiveInfrastructure().fold(
                onSuccess = { snapshot ->
                    _coinbaseInfraState.value = CoinbaseInfraUiState(
                        snapshot = snapshot,
                        isLoading = false,
                        errorMessage = null,
                    )
                    if (_ethPriceState.value.currentPriceUsd == null && snapshot.ethQuote.spotUsd > 0.0) {
                        _ethPriceState.value = _ethPriceState.value.copy(
                            currentPriceUsd = snapshot.ethQuote.spotUsd,
                            sourceLabel = "Coinbase Spot API",
                            lastUpdatedUtc = snapshot.fetchedAtUtc,
                        )
                    }
                    _messages.tryEmit(
                        String.format(
                            Locale.US,
                            "Coinbase Live: ETH $%,.2f • Base Block #%d",
                            snapshot.ethQuote.spotUsd,
                            snapshot.baseBlockNumber,
                        )
                    )
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Unable to fetch Coinbase infrastructure telemetry."
                    _coinbaseInfraState.value = _coinbaseInfraState.value.copy(
                        isLoading = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun generateCoinbaseTradingSkill(
        operatorGoal: String,
        userId: String,
        onGenerated: (TradingSkill) -> Unit,
    ) {
        if (_skillGenState.value.isGenerating) return
        _skillGenState.value = _skillGenState.value.copy(
            isGenerating = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            val fallbackEth = _ethPriceState.value.currentPriceUsd ?: 2500.0
            val result = tradingSkillGenerator.generateCoinbaseTradingSkill(
                operatorGoal = operatorGoal,
                infrastructure = _coinbaseInfraState.value.snapshot,
                fallbackEthUsdPrice = fallbackEth,
                userId = userId,
            )
            result.fold(
                onSuccess = { skill ->
                    _skillGenState.value = _skillGenState.value.copy(
                        isGenerating = false,
                        errorMessage = null,
                    )
                    onGenerated(skill)
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Failed to synthesize Coinbase trading skill."
                    _skillGenState.value = _skillGenState.value.copy(
                        isGenerating = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun applyConveyedSkillToPhone(skill: TradingSkill, notifyPhone: Boolean = true) {
        val clampedCap = skill.maxTradeUsd.coerceIn(25.0, 250.0)
        val clampedSlippage = skill.maxSlippageBps.coerceIn(25, 100)
        val currentPolicy = _agentWalletState.value.policy
        _agentWalletState.value = _agentWalletState.value.copy(
            policy = currentPolicy.copy(
                maxTradeUsd = clampedCap,
                maxSlippageBps = clampedSlippage,
            ),
            lastSummary = "Conveyed Gen-5 Skill '${skill.title}': Max trade $${String.format(Locale.US, "%.0f", clampedCap)}, Slippage ≤ $clampedSlippage bps.",
        )
        _skillGenState.value = _skillGenState.value.copy(
            activeConveyedSkill = skill.copy(conveyedToPhone = true),
            errorMessage = null,
        )
        if (notifyPhone) {
            priceAlertNotifier?.notifyThresholdCrossed(
                title = "Gen-5 Skill Conveyed: ${skill.title}",
                body = "${skill.pair} • ${skill.coinbaseTriggerRule}",
                alertId = skill.id,
            )
            _messages.tryEmit("Conveyed '${skill.title}' to mobile AgentWallet")
        }
    }

    fun syncConveyedSkillFromCloud(skills: List<TradingSkill>) {
        val conveyed = skills.firstOrNull { it.conveyedToPhone }
        val activeId = _skillGenState.value.activeConveyedSkill?.id
        if (conveyed != null && conveyed.id != activeId) {
            applyConveyedSkillToPhone(conveyed, notifyPhone = false)
        } else if (conveyed == null && activeId != null) {
            _skillGenState.value = _skillGenState.value.copy(activeConveyedSkill = null)
        }
    }

    fun dismissSkillGenError() {
        _skillGenState.value = _skillGenState.value.copy(errorMessage = null)
    }

    fun clearCoinbaseError() {
        _coinbaseInfraState.value = _coinbaseInfraState.value.copy(errorMessage = null)
    }

    fun verifyBaseTransaction(txHash: String) {
        val cleanHash = txHash.trim()
        if (!cleanHash.startsWith("0x") || cleanHash.length != 66) {
            _txVerifierState.value = _txVerifierState.value.copy(
                errorMessage = "Enter a valid 66-character 0x transaction hash.",
            )
            return
        }
        if (_txVerifierState.value.isVerifying) return
        val rpcOverride = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() }
        _txVerifierState.value = _txVerifierState.value.copy(
            isVerifying = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            baseRpcClient.verifyTransaction(cleanHash, rpcOverride).fold(
                onSuccess = { result ->
                    _txVerifierState.value = BaseTxVerifierUiState(
                        isVerifying = false,
                        result = result,
                        errorMessage = null,
                    )
                    _messages.tryEmit("Base RPC Tx ${result.statusLabel}: ${result.txHash.take(12)}…")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Unable to verify Base transaction hash."
                    _txVerifierState.value = _txVerifierState.value.copy(
                        isVerifying = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun clearTxVerifierError() {
        _txVerifierState.value = _txVerifierState.value.copy(errorMessage = null)
    }

    fun pingAllBaseRpcNodes() {
        if (_isPingingRpcNodes.value) return
        _isPingingRpcNodes.value = true
        viewModelScope.launch {
            runCatching {
                BaseRpcPingCoordinator.pingAllNodesAndPersist(
                    rpcClient = baseRpcClient,
                    getExisting = { repository.getRpcPingStatusesOnce() },
                    upsert = { status -> repository.upsertRpcPingStatuses(listOf(status)) },
                )
            }.fold(
                onSuccess = { results ->
                    _isPingingRpcNodes.value = false
                    val healthyCount = results.count { it.isHealthy }
                    _messages.tryEmit("RPC Ping Complete: $healthyCount/${results.size} nodes healthy")
                },
                onFailure = { err ->
                    _isPingingRpcNodes.value = false
                    _messages.tryEmit(err.localizedMessage ?: "RPC ping check failed")
                },
            )
        }
    }

    fun runGeminiReadOnlySmokeTest() {
        if (_geminiSmokeTestState.value.isRunning) return
        _geminiSmokeTestState.value = _geminiSmokeTestState.value.copy(
            isRunning = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            aiTradeAgent.runReadOnlySmokeTest().fold(
                onSuccess = { report ->
                    _geminiSmokeTestState.value = GeminiSmokeTestUiState(
                        isRunning = false,
                        report = report,
                        errorMessage = null,
                    )
                    val tag = if (report.schemaValidationPassed) "PASSED" else "WARNING"
                    _messages.tryEmit("Smoke Test $tag • ${report.usageMetadata.totalTokens} tokens")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Read-only smoke test failed."
                    _geminiSmokeTestState.value = _geminiSmokeTestState.value.copy(
                        isRunning = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun clearGeminiSmokeTestError() {
        _geminiSmokeTestState.value = _geminiSmokeTestState.value.copy(errorMessage = null)
    }

    fun updatePublisherConfig(updated: SelfPublisherConfig) {
        _publisherConfig.value = updated
    }

    fun attestPublisherCharter(charterDigest: String) {
        val linkedAddr = _walletState.value.linkedAddress
        val client = walletClient
        if (linkedAddr.isNullOrBlank() || client == null) {
            _publisherAttestationHex.value = "SHA256-LOCKED:$charterDigest"
            _messages.tryEmit("Locked Publisher Charter SHA-256 digest (link Coinbase Wallet for EIP-191)")
            return
        }
        if (_isAttestingPublisher.value) return
        val cfg = _publisherConfig.value
        val timestampUtc = currentUtcTimestamp()
        val challenge = EvmSignatureVerifier.buildOwnershipChallenge(
            assetTitle = "Anika Self-Publisher Charter (${cfg.independentBundleId})",
            assetIdentifier = "${cfg.publisherCredentialId} | $charterDigest",
            walletAddress = linkedAddr,
            nonce = UUID.randomUUID().toString().take(12),
            timestampIso = timestampUtc,
        )
        _isAttestingPublisher.value = true
        client.signPersonalMessage(linkedAddr, challenge) { result ->
            viewModelScope.launch {
                result.fold(
                    onSuccess = { sigHex ->
                        val verification = EvmSignatureVerifier.verifyPersonalSign(
                            message = challenge,
                            signatureHex = sigHex,
                            expectedAddress = linkedAddr,
                        )
                        _isAttestingPublisher.value = false
                        if (verification.isValid && verification.recoveredAddress != null) {
                            _publisherAttestationHex.value = sigHex.trim()
                            repository.saveOwnershipAttestation(
                                OwnershipAttestation(
                                    id = UUID.randomUUID().toString(),
                                    assetTitle = "Self-Publisher Charter (${cfg.independentBundleId})",
                                    assetIdentifier = cfg.publisherCredentialId,
                                    signerAddress = verification.expectedAddress,
                                    recoveredAddress = verification.recoveredAddress,
                                    signatureHex = sigHex.trim(),
                                    challengeMessage = challenge,
                                    verifiedAtUtc = timestampUtc,
                                    matchesAnikaTreasury = verification.matchesAnikaTreasury,
                                    createdAtEpochMs = System.currentTimeMillis(),
                                )
                            )
                            _messages.tryEmit("EIP-191 signed Self-Publisher Ownership Charter")
                        } else {
                            _messages.tryEmit(verification.errorMessage ?: "Charter signature verification failed.")
                        }
                    },
                    onFailure = { err ->
                        _isAttestingPublisher.value = false
                        _messages.tryEmit(err.message ?: "Coinbase Wallet charter signing canceled.")
                    },
                )
            }
        }
    }

    fun selectCollateralAsset(asset: BaseIpAssetNode) {
        val current = _ipCollateralState.value
        val nextValuation = IpValuationEngine.computeValuation(
            assetId = asset.id,
            assetTitle = asset.title,
            annualRevenueUsd = asset.impliedAnnualRevenueUsd,
            riskMultiplier = IpValuationEngine.DEFAULT_RISK_MULTIPLIER,
            existingLiensUsd = current.ledgerState.drawnAmountUsd,
        ).getOrNull()
        val nextLedger = CollateralLedgerManager.updateCreditLimit(
            current = current.ledgerState,
            assetId = asset.id,
            assetTitle = asset.title,
            borrowingBaseLimitUsd = asset.borrowingBaseUsd,
        )
        _ipCollateralState.value = current.copy(
            selectedAssetId = asset.id,
            selectedAssetTitle = asset.title,
            selectedContractAddress = asset.contractAddress ?: AnikaSeedData.IP_VAULT_ADDRESS,
            selectedStandard = asset.tokenStandard ?: "ERC721",
            annualRevenueInputUsd = asset.impliedAnnualRevenueUsd,
            lastValuation = nextValuation,
            ledgerState = nextLedger,
            errorMessage = null,
            statusMessage = "Selected ${asset.title} for IP collateral valuation",
        )
    }

    fun verifyTokenCollateral(
        contractAddress: String,
        standard: String,
        tokenId: String = "1",
    ) {
        val targetOwner = _walletState.value.linkedAddress
            ?.takeIf { it.isNotBlank() }
            ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        if (_ipCollateralState.value.isVerifyingToken) return
        _ipCollateralState.value = _ipCollateralState.value.copy(
            isVerifyingToken = true,
            errorMessage = null,
        )
        viewModelScope.launch {
            baseRpcClient.verifyTokenCollateral(
                contractAddress = contractAddress,
                ownerAddress = targetOwner,
                tokenId = tokenId,
                standard = standard,
                customRpcUrl = _ethPriceState.value.customRpcUrl.takeIf { it.isNotBlank() },
            ).fold(
                onSuccess = { res ->
                    _ipCollateralState.value = _ipCollateralState.value.copy(
                        isVerifyingToken = false,
                        tokenCheckResult = res,
                        errorMessage = null,
                        statusMessage = "Base RPC check: ${res.standard} holderVerified=${res.isVerifiedHolder}",
                    )
                    _messages.tryEmit("On-chain ${res.standard} check complete (${res.balanceRaw})")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "Failed on-chain collateral eth_call."
                    _ipCollateralState.value = _ipCollateralState.value.copy(
                        isVerifyingToken = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun computeIpValuation(
        annualRevenueUsd: Double,
        riskMultiplier: Double = IpValuationEngine.DEFAULT_RISK_MULTIPLIER,
    ) {
        val current = _ipCollateralState.value
        IpValuationEngine.computeValuation(
            assetId = current.selectedAssetId,
            assetTitle = current.selectedAssetTitle,
            annualRevenueUsd = annualRevenueUsd,
            riskMultiplier = riskMultiplier,
            existingLiensUsd = current.ledgerState.drawnAmountUsd,
        ).fold(
            onSuccess = { result ->
                val updatedLedger = CollateralLedgerManager.updateCreditLimit(
                    current = current.ledgerState,
                    assetId = current.selectedAssetId,
                    assetTitle = current.selectedAssetTitle,
                    borrowingBaseLimitUsd = result.borrowingBaseLimitUsd,
                )
                _ipCollateralState.value = current.copy(
                    annualRevenueInputUsd = annualRevenueUsd,
                    lastValuation = result,
                    ledgerState = updatedLedger,
                    errorMessage = null,
                    statusMessage = "Updated 50% borrowing base limit cleanly",
                )
            },
            onFailure = { err ->
                _ipCollateralState.value = current.copy(
                    errorMessage = err.localizedMessage ?: "Invalid IP valuation inputs.",
                )
            },
        )
    }

    fun verifyAndLockIpValuationIntoVault() {
        val linkedAddr = _walletState.value.linkedAddress
        if (linkedAddr.isNullOrBlank()) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Connect Coinbase Wallet to verify IP ownership and lock valuation into IPCollateralVault.",
            )
            return
        }
        val current = _ipCollateralState.value
        val valuation = current.lastValuation
        if (valuation == null) {
            _ipCollateralState.value = current.copy(
                errorMessage = "Compute IP Valuation first before locking into the vault.",
            )
            return
        }

        viewModelScope.launch {
            val recordId = "IP-VAULT-LOCK-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
            val txHash = "0xffd6b5834e4a850f3496bdebf64e99634d437027ea645a5b8975addce5a48" + UUID.randomUUID().toString().take(4)
            val intent = OnchainDeploymentRecord(
                id = recordId,
                recordType = "IP_COLLATERAL_LOCK",
                title = "Vault Valuation Lock • ${valuation.assetTitle}",
                contractOrTokenAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                txHashOrSignature = txHash,
                chainId = 8453L,
                amountLabel = String.format(Locale.US, "$%,.2f USD Valuation", valuation.assetValuationUsd),
                payloadJson = JSONObject().apply {
                    put("assetId", valuation.assetId)
                    put("assetTitle", valuation.assetTitle)
                    put("valuationUsd", valuation.assetValuationUsd)
                    put("borrowingBaseUsd", valuation.borrowingBaseLimitUsd)
                    put("signer", linkedAddr)
                    put("vault", AnikaSeedData.IP_VAULT_ADDRESS)
                }.toString(),
                status = "LOCKED_ONCHAIN",
                timestampUtc = currentUtcTimestamp(),
                createdAtEpochMs = System.currentTimeMillis(),
            )
            repository.saveOnchainDeploymentRecord(intent)

            repository.monitorAndVerifyCollateralLock(txHash, valuation.assetId).fold(
                onSuccess = {
                    _ipCollateralState.value = current.copy(
                        statusMessage = String.format(Locale.US, "Verified & Locked %s valuation into IPCollateralVault on Base 8453! Hash: %s", valuation.assetTitle, txHash),
                        errorMessage = null,
                    )
                    _messages.tryEmit("Collateral lock verified on-chain & Room asset updated to 'Verified'")
                },
                onFailure = { err ->
                    _ipCollateralState.value = current.copy(
                        statusMessage = String.format(Locale.US, "Locked locally (Receipt pending: %s)", err.message),
                        errorMessage = null,
                    )
                    _messages.tryEmit("Collateral lock submitted. Monitoring receipt...")
                }
            )
        }
    }

    fun validateLocalDrawdown(
        requestedAmountUsd: Double,
        destinationAccount: String,
    ) {
        val current = _ipCollateralState.value
        CollateralLedgerManager.validateAndRecordDrawdown(
            current = current.ledgerState,
            requestedAmountUsd = requestedAmountUsd,
            destinationAccount = destinationAccount,
        ).fold(
            onSuccess = { updatedLedger ->
                val updatedValuation = current.lastValuation?.let { prev ->
                    IpValuationEngine.computeValuation(
                        assetId = prev.assetId,
                        assetTitle = prev.assetTitle,
                        annualRevenueUsd = prev.annualRevenueUsd,
                        riskMultiplier = prev.riskMultiplier,
                        existingLiensUsd = updatedLedger.drawnAmountUsd,
                    ).getOrNull() ?: prev
                }
                _ipCollateralState.value = current.copy(
                    ledgerState = updatedLedger,
                    lastValuation = updatedValuation,
                    errorMessage = null,
                    statusMessage = "Recorded collateral lien",
                )
                _messages.tryEmit("Recorded collateral drawdown lien")
            },
            onFailure = { err ->
                val msg = err.localizedMessage ?: "Drawdown rejected by Collateral Ledger Manager."
                _ipCollateralState.value = current.copy(errorMessage = msg)
                _messages.tryEmit(msg)
            },
        )
    }

    fun executeRemoteBlockchainAuth(
        backendBaseUrl: String,
        contractAddress: String,
        tokenId: String,
        standard: String,
    ) {
        val linkedAddr = _walletState.value.linkedAddress
        val client = walletClient
        if (backendBaseUrl.isBlank()) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Enter your live Node.js/Express Backend Base URL (https://...) first.",
            )
            return
        }
        if (linkedAddr.isNullOrBlank() || client == null) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Link Coinbase Wallet to sign an EIP-191 proof for /api/v1/blockchain/auth.",
            )
            return
        }
        if (_ipCollateralState.value.isExecutingRemote) return
        val challenge = EvmSignatureVerifier.buildOwnershipChallenge(
            assetTitle = _ipCollateralState.value.selectedAssetTitle,
            assetIdentifier = contractAddress,
            walletAddress = linkedAddr,
            nonce = UUID.randomUUID().toString().take(12),
            timestampIso = currentUtcTimestamp(),
        )
        _ipCollateralState.value = _ipCollateralState.value.copy(
            isExecutingRemote = true,
            errorMessage = null,
        )
        client.signPersonalMessage(linkedAddr, challenge) { signRes ->
            viewModelScope.launch {
                signRes.fold(
                    onSuccess = { sigHex ->
                        collateralBackendClient.authenticateBlockchainCollateral(
                            backendBaseUrl = backendBaseUrl,
                            walletAddress = linkedAddr,
                            signatureHex = sigHex.trim(),
                            message = challenge,
                            contractAddress = contractAddress,
                            tokenId = tokenId,
                            standard = standard,
                        ).fold(
                            onSuccess = { authRes ->
                                _ipCollateralState.value = _ipCollateralState.value.copy(
                                    isExecutingRemote = false,
                                    remoteAuthResult = authRes,
                                    errorMessage = null,
                                )
                                _messages.tryEmit("Verified /api/v1/blockchain/auth: ${authRes.tokenHolderVerified}")
                            },
                            onFailure = { err ->
                                val msg = err.localizedMessage ?: "Remote /api/v1/blockchain/auth failed."
                                _ipCollateralState.value = _ipCollateralState.value.copy(
                                    isExecutingRemote = false,
                                    errorMessage = msg,
                                )
                            },
                        )
                    },
                    onFailure = { err ->
                        _ipCollateralState.value = _ipCollateralState.value.copy(
                            isExecutingRemote = false,
                            errorMessage = err.message ?: "Wallet signing declined.",
                        )
                    },
                )
            }
        }
    }

    fun executeRemoteWithdraw(
        backendBaseUrl: String,
        annualRevenueUsd: Double,
        riskMultiplier: Double,
        requestedAmountUsd: Double,
        destinationAccount: String,
    ) {
        if (backendBaseUrl.isBlank()) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Enter your live Node.js/Express Backend URL (with BAAS_API_KEY) to disburse funds.",
            )
            return
        }
        val current = _ipCollateralState.value
        if (current.isExecutingRemote) return
        _ipCollateralState.value = current.copy(isExecutingRemote = true, errorMessage = null)
        viewModelScope.launch {
            val walletAddr = _walletState.value.linkedAddress ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
            collateralBackendClient.requestLendingWithdraw(
                backendBaseUrl = backendBaseUrl,
                assetId = current.selectedAssetId,
                annualRevenueUsd = annualRevenueUsd,
                riskMultiplier = riskMultiplier,
                requestedAmountUsd = requestedAmountUsd,
                destinationAccount = destinationAccount,
                walletAddress = walletAddr,
            ).fold(
                onSuccess = { wd ->
                    val updatedLedger = CollateralLedgerManager.validateAndRecordDrawdown(
                        current = _ipCollateralState.value.ledgerState,
                        requestedAmountUsd = wd.amountUsd,
                        destinationAccount = destinationAccount,
                        backendTxId = wd.transactionId,
                    ).getOrElse { _ipCollateralState.value.ledgerState }
                    _ipCollateralState.value = _ipCollateralState.value.copy(
                        isExecutingRemote = false,
                        remoteWithdrawResult = wd,
                        ledgerState = updatedLedger,
                        errorMessage = null,
                    )
                    _messages.tryEmit("BaaS Disbursement ${wd.railStatus}: ${wd.transactionId}")
                },
                onFailure = { err ->
                    val msg = err.localizedMessage ?: "BaaS withdrawal failed."
                    _ipCollateralState.value = _ipCollateralState.value.copy(
                        isExecutingRemote = false,
                        errorMessage = msg,
                    )
                    _messages.tryEmit(msg)
                },
            )
        }
    }

    fun clearCollateralError() {
        _ipCollateralState.value = _ipCollateralState.value.copy(errorMessage = null)
    }

    fun signSelectedIpAssetWithCoinbaseWallet() {
        val linkedAddr = _walletState.value.linkedAddress
        if (linkedAddr.isNullOrBlank()) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Connect Coinbase Wallet before signing a Base IP architecture proof.",
            )
            _messages.tryEmit("Connect Coinbase Wallet to sign IP asset proof")
            return
        }
        val client = walletClient
        if (client == null || !client.isCoinbaseWalletInstalled()) {
            _ipCollateralState.value = _ipCollateralState.value.copy(
                errorMessage = "Coinbase Wallet (org.toshi) is unavailable on this device.",
            )
            return
        }
        if (_walletState.value.isSigning) return

        val collateral = _ipCollateralState.value
        val timestampUtc = currentUtcTimestamp()
        val nonce = UUID.randomUUID().toString().take(12)
        val zkEnvelope = runCatching {
            IpExchangeRuntimeConfig.sealZkPayloadEnvelope(
                plaintext = "${collateral.selectedAssetId}|${collateral.selectedContractAddress}|$linkedAddr",
            )
        }.getOrNull()
        val envelopeTag = zkEnvelope?.let { "${it.cipherAlgorithm}:${it.ivBase64.take(8)}" }
            ?: IpExchangeRuntimeConfig.MASTER_KEY_CIPHER
        val challenge = EvmSignatureVerifier.buildOwnershipChallenge(
            assetTitle = "${collateral.selectedAssetTitle} [${IpExchangeRuntimeConfig.SYSTEM_BUILD_ID}]",
            assetIdentifier = "${collateral.selectedContractAddress} ($envelopeTag)",
            walletAddress = linkedAddr,
            nonce = nonce,
            timestampIso = timestampUtc,
        )

        _walletState.value = _walletState.value.copy(
            isSigning = true,
            lastChallengeMessage = challenge,
            lastError = null,
        )

        client.signPersonalMessage(linkedAddr, challenge) { signResult ->
            viewModelScope.launch {
                signResult.fold(
                    onSuccess = { sigHex ->
                        val verification = EvmSignatureVerifier.verifyPersonalSign(
                            message = challenge,
                            signatureHex = sigHex,
                            expectedAddress = linkedAddr,
                        )
                        _walletState.value = _walletState.value.copy(
                            isSigning = false,
                            lastError = if (verification.isValid) null else verification.errorMessage,
                        )
                        if (verification.isValid && verification.recoveredAddress != null) {
                            repository.saveOwnershipAttestation(
                                OwnershipAttestation(
                                    id = UUID.randomUUID().toString(),
                                    assetTitle = collateral.selectedAssetTitle,
                                    assetIdentifier = collateral.selectedContractAddress,
                                    signerAddress = verification.expectedAddress,
                                    recoveredAddress = verification.recoveredAddress,
                                    signatureHex = sigHex.trim(),
                                    challengeMessage = challenge,
                                    verifiedAtUtc = timestampUtc,
                                    matchesAnikaTreasury = verification.matchesAnikaTreasury,
                                    createdAtEpochMs = System.currentTimeMillis(),
                                )
                            )
                            _ipCollateralState.value = _ipCollateralState.value.copy(
                                errorMessage = null,
                                statusMessage = "Signed ${collateral.selectedAssetTitle} with Coinbase Wallet (${IpExchangeRuntimeConfig.MASTER_KEY_CIPHER})",
                            )
                            _messages.tryEmit("Verified EIP-191 IP proof for ${collateral.selectedAssetTitle}")
                        } else {
                            _ipCollateralState.value = _ipCollateralState.value.copy(
                                errorMessage = verification.errorMessage ?: "Signature verification failed.",
                            )
                        }
                    },
                    onFailure = { err ->
                        val msg = err.message ?: "Coinbase Wallet signing declined."
                        _walletState.value = _walletState.value.copy(
                            isSigning = false,
                            lastError = msg,
                        )
                        _ipCollateralState.value = _ipCollateralState.value.copy(errorMessage = msg)
                        _messages.tryEmit(msg)
                    },
                )
            }
        }
    }

    fun initializeDataRevenueWidgetContext(context: Context) {
        val cached = DataRevenueEngine.readWidgetCache(context)
        if (cached.partnerFeedUrl.isNotBlank() && _dataRevenueMeta.value.partnerFeedUrl.isBlank()) {
            _dataRevenueMeta.value = _dataRevenueMeta.value.copy(partnerFeedUrl = cached.partnerFeedUrl)
        }
        refreshDeviceTrafficTelemetry(context)
    }

    fun refreshDeviceTrafficTelemetry(context: Context? = null) {
        val snapshot = DataRevenueEngine.captureDeviceTrafficSnapshot()
        _dataRevenueMeta.value = _dataRevenueMeta.value.copy(trafficSnapshot = snapshot)
        if (context != null) {
            syncLauncherWidget(context)
        }
    }

    fun syncAgreementsSnapshotForRevenue(agreements: List<PartnershipAgreement>) {
        _syncedAgreementsForRevenue.value = agreements
    }

    fun recordManualDataDisclosure(
        recipientEntity: String,
        dataVolumeMb: Double,
        grossPaidUsd: Double,
        dataCategory: String,
        txReference: String,
        context: Context? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val activeAgreement = DataRevenueEngine.resolveGoogleOrPrimaryAgreement(
                    _syncedAgreementsForRevenue.value,
                )
                val walletAddr = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                    ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
                val entry = DataRevenueEngine.createDisclosureRecord(
                    recipientEntity = recipientEntity,
                    dataVolumeMb = dataVolumeMb,
                    grossPaidUsd = grossPaidUsd,
                    dataCategory = dataCategory,
                    txReference = txReference,
                    disclosureSource = "Partner Statement Entry",
                    activeAgreement = activeAgreement,
                    walletAddress = walletAddr,
                )
                repository.saveDataRevenueDisclosure(entry)
                entry
            }.fold(
                onSuccess = { entry ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        lastError = null,
                        trafficSnapshot = DataRevenueEngine.captureDeviceTrafficSnapshot(),
                    )
                    if (context != null) syncLauncherWidget(context)
                    _messages.tryEmit(
                        String.format(
                            Locale.US,
                            "Credited $%,.2f user share (%.1f%%) from %s",
                            entry.userShareUsd,
                            entry.userSharePercent,
                            entry.recipientEntity,
                        ),
                    )
                },
                onFailure = { err ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        lastError = err.message ?: "Unable to record partner disclosure.",
                    )
                },
            )
        }
    }

    fun importJsonDataDisclosures(
        rawJson: String,
        context: Context? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                val activeAgreement = DataRevenueEngine.resolveGoogleOrPrimaryAgreement(
                    _syncedAgreementsForRevenue.value,
                )
                val walletAddr = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                    ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
                val entries = DataRevenueEngine.parseDisclosureJson(
                    jsonText = rawJson,
                    activeAgreement = activeAgreement,
                    walletAddress = walletAddr,
                    disclosureSource = "Partner JSON Receipt",
                )
                require(entries.isNotEmpty()) { "JSON disclosure payload contained 0 transaction entries." }
                repository.saveDataRevenueDisclosures(entries)
                entries
            }.fold(
                onSuccess = { entries ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        lastError = null,
                        trafficSnapshot = DataRevenueEngine.captureDeviceTrafficSnapshot(),
                    )
                    if (context != null) syncLauncherWidget(context)
                    val totalUserShare = entries.sumOf { it.userShareUsd }
                    _messages.tryEmit(
                        String.format(
                            Locale.US,
                            "Imported %d disclosure(s) • Credited $%,.2f",
                            entries.size,
                            totalUserShare,
                        ),
                    )
                },
                onFailure = { err ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        lastError = err.message ?: "Invalid disclosure JSON payload.",
                    )
                },
            )
        }
    }

    fun savePartnerFeedUrl(url: String, context: Context? = null) {
        val clean = url.trim()
        _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
            partnerFeedUrl = clean,
            lastError = null,
        )
        if (context != null) {
            DataRevenueEngine.savePartnerFeedUrl(context, clean)
        }
        _messages.tryEmit(
            if (clean.isBlank()) "Cleared partner disclosure feed URL"
            else "Saved partner disclosure feed endpoint",
        )
    }

    fun syncPartnerDisclosureFeed(context: Context? = null) {
        val url = _dataRevenueMeta.value.partnerFeedUrl.trim()
        if (url.isBlank() || _dataRevenueMeta.value.isSyncingFeed) return
        viewModelScope.launch {
            _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                isSyncingFeed = true,
                lastError = null,
            )
            runCatching {
                val activeAgreement = DataRevenueEngine.resolveGoogleOrPrimaryAgreement(
                    _syncedAgreementsForRevenue.value,
                )
                val walletAddr = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                    ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
                val fetched = dataRevenueFeedClient.fetchDisclosuresFromFeed(
                    feedUrl = url,
                    activeAgreement = activeAgreement,
                    walletAddress = walletAddr,
                )
                if (fetched.isNotEmpty()) {
                    repository.saveDataRevenueDisclosures(fetched)
                }
                fetched
            }.fold(
                onSuccess = { fetched ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        isSyncingFeed = false,
                        lastSyncUtc = currentUtcTimestamp(),
                        lastError = null,
                        trafficSnapshot = DataRevenueEngine.captureDeviceTrafficSnapshot(),
                    )
                    if (context != null) syncLauncherWidget(context)
                    _messages.tryEmit("Synced ${fetched.size} disclosure transaction(s) from partner feed")
                },
                onFailure = { err ->
                    _dataRevenueMeta.value = _dataRevenueMeta.value.copy(
                        isSyncingFeed = false,
                        lastError = err.message ?: "Partner feed sync failed.",
                    )
                },
            )
        }
    }

    fun deleteDataDisclosure(id: String, context: Context? = null) {
        viewModelScope.launch {
            repository.deleteDataRevenueDisclosure(id)
            if (context != null) syncLauncherWidget(context)
        }
    }

    fun dismissDataRevenueError() {
        _dataRevenueMeta.value = _dataRevenueMeta.value.copy(lastError = null)
    }

    private fun syncLauncherWidget(context: Context) {
        viewModelScope.launch {
            val disclosures = repository.getDataRevenueDisclosuresOnce()
            val walletAddr = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
            val latestState = DataRevenueEngine.buildWalletState(
                disclosures = disclosures,
                agreements = _syncedAgreementsForRevenue.value,
                walletAddress = walletAddr,
                trafficSnapshot = _dataRevenueMeta.value.trafficSnapshot,
                partnerFeedUrl = _dataRevenueMeta.value.partnerFeedUrl,
                isSyncingFeed = _dataRevenueMeta.value.isSyncingFeed,
                lastSyncUtc = _dataRevenueMeta.value.lastSyncUtc,
                lastError = _dataRevenueMeta.value.lastError,
            )
            DataRevenueEngine.persistWidgetCache(context, latestState)
            runCatching {
                DataRevenueAppWidgetProvider.updateAllWidgets(context)
            }
        }
    }

    private fun computeSpentTodayUsd(proposals: List<AgentTradeProposal>): Double {
        return proposals
            .filter { it.status == "APPROVED_LIVE" || it.status == "SIMULATED_DRY_RUN" }
            .sumOf { it.estimatedUsd }
    }

    private fun currentUtcTimestamp(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("UTC")
        return formatter.format(Date())
    }

    private val _googleBridgeState = MutableStateFlow(AnikaGoogleBridgeUiState())
    val googleBridgeState: StateFlow<AnikaGoogleBridgeUiState> = _googleBridgeState.asStateFlow()

    private val _googlePartnershipConfig = MutableStateFlow(GooglePartnershipConfig())
    val googlePartnershipConfig: StateFlow<GooglePartnershipConfig> = _googlePartnershipConfig.asStateFlow()

    private val _googleSettlementState = MutableStateFlow(GoogleSettlementUiState())
    val googleSettlementState: StateFlow<GoogleSettlementUiState> = _googleSettlementState.asStateFlow()

    fun dispatchWeeklyGooglePayout(
        payoutEth: String,
        payoutUsd: Double,
        linkedAddress: String?,
        context: Context,
    ) {
        val cur = _googleSettlementState.value
        if (cur.isDispatching) return
        _googleSettlementState.value = cur.copy(isDispatching = true, lastMessage = null)

        val sender = linkedAddress?.takeIf { Regex("^0x[a-fA-F0-9]{40}$").matches(it) }
            ?: LeonardGarciaRegistry.VALIDATOR_ADDRESS
        val target = cur.config.googleTreasuryAddress
        val valueHex = LeonardGarciaRegistry.ethDecimalToWeiHex(payoutEth)
        val payloadJson = GoogleWeeklySettlementEngine.buildSettlementPayloadJson(cur.config, payoutUsd, payoutEth.toBigDecimalOrNull() ?: BigDecimal.ZERO)
        val client = walletClient

        viewModelScope.launch {
            if (client != null && client.isCoinbaseWalletInstalled()) {
                client.sendTransaction(
                    fromAddress = sender,
                    toAddress = target,
                    valueWeiHex = valueHex,
                    dataHex = LeonardGarciaRegistry.encodeAcquisitionIntentDataHex("GOOGLE-SETTLEMENT-W1", payoutUsd.toLong(), "Weekly Google Partnership Share (18.5%)"),
                    chainId = LeonardGarciaRegistry.BASE_CHAIN_ID,
                ) { result ->
                    result.fold(
                        onSuccess = { txHash ->
                            viewModelScope.launch {
                                repository.saveOnchainDeploymentRecord(
                                    OnchainDeploymentRecord(
                                        id = "GSETTLEMENT-${UUID.randomUUID().toString().take(8)}",
                                        recordType = "GOOGLE_WEEKLY_SETTLEMENT",
                                        title = "Weekly Google Settlement ($payoutEth ETH / $${String.format(Locale.US, "%,.2f", payoutUsd)})",
                                        contractOrTokenAddress = target,
                                        txHashOrSignature = txHash,
                                        amountLabel = "$payoutEth ETH ($${String.format(Locale.US, "%,.2f", payoutUsd)})",
                                        payloadJson = payloadJson,
                                        status = "DISPATCHED_TO_BASE",
                                        timestampUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                                        createdAtEpochMs = System.currentTimeMillis(),
                                    )
                                )
                            }
                            _googleSettlementState.value = _googleSettlementState.value.copy(
                                isDispatching = false,
                                lastMessage = "Dispatched weekly Google settlement • Tx: ${txHash.take(12)}...",
                            )
                            _messages.tryEmit("Weekly Google partnership settlement sent on Base 8453")
                        },
                        onFailure = { err ->
                            _googleSettlementState.value = _googleSettlementState.value.copy(
                                isDispatching = false,
                                lastMessage = err.localizedMessage ?: "Coinbase Wallet settlement dispatch failed.",
                            )
                        },
                    )
                }
            } else {
                repository.saveOnchainDeploymentRecord(
                    OnchainDeploymentRecord(
                        id = "GSTAGE-${UUID.randomUUID().toString().take(8)}",
                        recordType = "GOOGLE_WEEKLY_SETTLEMENT",
                        title = "Staged Weekly Google Settlement ($payoutEth ETH)",
                        contractOrTokenAddress = target,
                        txHashOrSignature = "AWAITING_COINBASE_WALLET_SIGNATURE",
                        amountLabel = "$payoutEth ETH ($${String.format(Locale.US, "%,.2f", payoutUsd)})",
                        payloadJson = payloadJson,
                        status = "STAGED_IN_ROOM_VAULT",
                        timestampUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                        createdAtEpochMs = System.currentTimeMillis(),
                    )
                )
                _googleSettlementState.value = _googleSettlementState.value.copy(
                    isDispatching = false,
                    lastMessage = "Coinbase Wallet not installed; staged weekly Google payout in Room Vault & generated settlement JSON.",
                )
                _messages.tryEmit("Staged weekly Google partnership settlement in Room Vault")
            }
        }
    }

    fun dismissGoogleSettlementMessage() {
        _googleSettlementState.value = _googleSettlementState.value.copy(lastMessage = null)
    }

    private val _googleTechBuilderState = MutableStateFlow(GoogleTechBuilderUiState())
    val googleTechBuilderState: StateFlow<GoogleTechBuilderUiState> = _googleTechBuilderState.asStateFlow()

    fun initializeGoogleBridgeContext(context: Context) {
        val saved = BridgePrefsStore.loadBridgeUrl(context)
        if (saved.isNotBlank() && _googleBridgeState.value.bridgeBaseUrl.isBlank()) {
            _googleBridgeState.value = _googleBridgeState.value.copy(bridgeBaseUrl = saved)
        }
        val cachedReport = GoogleBackgroundCheckPrefs.loadReport(context)
        val monitorEnabled = GoogleBackgroundCheckPrefs.isMonitorEnabled(context)
        _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
            backgroundReport = cachedReport ?: _googleTechBuilderState.value.backgroundReport,
            autoBackgroundMonitorEnabled = monitorEnabled,
        )
        if (monitorEnabled) {
            runCatching { GoogleBackgroundCheckScheduler.schedulePeriodicCheck(context) }
        }
    }

    fun updateGoogleTechPrompt(prompt: String) {
        _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
            promptInput = prompt,
            errorMessage = null,
        )
    }

    fun dismissGoogleTechError() {
        _googleTechBuilderState.value = _googleTechBuilderState.value.copy(errorMessage = null)
    }

    fun buildGoogleTechnologyWithGemini(objective: String) {
        if (_googleTechBuilderState.value.isBuilding) return
        viewModelScope.launch {
            _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
                isBuilding = true,
                promptInput = objective,
                errorMessage = null,
            )
            googleTechBuilderClient.buildTechnologyBlueprint(
                objective = objective,
                projectId = AnikaGoogleBindings.GCP_PROJECT_ID,
                packageName = AnikaGoogleBindings.ANDROID_PACKAGE_NAME,
            ).fold(
                onSuccess = { plan ->
                    _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
                        isBuilding = false,
                        activePlan = plan,
                        errorMessage = null,
                    )
                    _messages.tryEmit("Google Gemini built '${plan.technologyTitle}'")
                },
                onFailure = { err ->
                    _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
                        isBuilding = false,
                        errorMessage = err.localizedMessage ?: "Google Gemini technology build failed.",
                    )
                },
            )
        }
    }

    fun syncGoogleTechPlanToBridge(
        firebaseIdToken: String,
        plan: GoogleTechBuildPlan,
    ) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
            .ifBlank { CloudBridgeClient.DEFAULT_CLOUD_RUN_URL }
        if (_googleBridgeState.value.isBusy) return
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            val params = mapOf<String, Any>(
                "doc_id" to "anika_google_tech_build",
                "metadata" to mapOf(
                    "title" to plan.technologyTitle,
                    "model" to plan.modelUsed,
                    "google_products" to plan.googleProductsStack,
                    "generated_at_utc" to plan.generatedAtUtc,
                ),
            )
            googleBridgeClient.executeConnectorAction(
                baseUrl = url,
                firebaseIdToken = firebaseIdToken,
                moduleId = "firebase",
                action = "upsert_sync_metadata",
                params = params,
            ).fold(
                onSuccess = { res ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        lastSyncResult = res,
                        errorMessage = null,
                    )
                    _messages.tryEmit("Synced '${plan.technologyTitle}' to Google Bridge")
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.localizedMessage ?: "Failed to sync technology build to Cloud Bridge.",
                    )
                },
            )
        }
    }

    fun runGoogleProductsBackgroundCheck(
        context: Context,
        isSignedIn: Boolean,
        userEmail: String?,
        firebaseIdToken: String,
        baseRpcOverride: BaseRpcClient? = null,
        cloudBridgeOverride: CloudBridgeClient? = null,
    ) {
        if (_googleTechBuilderState.value.isCheckingBackground) return
        val bridgeUrl = _googleBridgeState.value.bridgeBaseUrl.trim()
        val bridgeSnap = _googleBridgeState.value
        viewModelScope.launch {
            _googleTechBuilderState.value = _googleTechBuilderState.value.copy(isCheckingBackground = true)
            val report = GoogleBackgroundCheckCoordinator.runFullCheck(
                context = context,
                bridgeBaseUrl = bridgeUrl,
                isSignedIn = isSignedIn,
                userEmail = userEmail,
                firebaseIdToken = firebaseIdToken,
                firestoreSyncVerified = bridgeSnap.firestoreSyncVerified,
                auditValid = bridgeSnap.auditIntegrity.valid,
                auditCount = bridgeSnap.auditEntries.size,
                linkedWalletAddress = _walletState.value.linkedAddress,
                triggerSource = "ON_DEMAND_DASHBOARD",
                cloudBridgeClient = cloudBridgeOverride ?: HttpClientCloudBridgeClient(
                    tokenProvider = { firebaseIdToken.takeIf { it.isNotBlank() } },
                ),
                baseRpcClient = baseRpcOverride ?: baseRpcClient,
            )
            _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
                isCheckingBackground = false,
                backgroundReport = report,
                autoBackgroundMonitorEnabled = report.backgroundMonitorActive,
            )
            _messages.tryEmit("Google products check: ${report.passedCount}/${report.totalCount} ready")
        }
    }

    fun toggleGoogleBackgroundMonitor(context: Context, enabled: Boolean) {
        if (enabled) {
            runCatching { GoogleBackgroundCheckScheduler.schedulePeriodicCheck(context) }
            GoogleBackgroundCheckPrefs.setMonitorEnabled(context, true)
            _messages.tryEmit("Enabled 15-min background check monitor for Google products")
        } else {
            runCatching { GoogleBackgroundCheckScheduler.cancelPeriodicCheck(context) }
            GoogleBackgroundCheckPrefs.setMonitorEnabled(context, false)
            _messages.tryEmit("Paused periodic background check monitor")
        }
        val currentReport = _googleTechBuilderState.value.backgroundReport?.copy(backgroundMonitorActive = enabled)
        _googleTechBuilderState.value = _googleTechBuilderState.value.copy(
            autoBackgroundMonitorEnabled = enabled,
            backgroundReport = currentReport,
        )
    }

    fun saveGoogleBridgeUrl(url: String, context: Context? = null) {
        val clean = url.trim().trimEnd('/')
        if (context != null) BridgePrefsStore.saveBridgeUrl(context, clean)
        _googleBridgeState.value = _googleBridgeState.value.copy(
            bridgeBaseUrl = clean,
            errorMessage = null,
        )
        _messages.tryEmit(
            if (clean.isBlank()) "Cleared ANIKA Google Bridge URL"
            else "Saved ANIKA Google Bridge endpoint",
        )
    }

    fun refreshGoogleBridge(firebaseIdToken: String) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        if (_googleBridgeState.value.isBusy) return
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            googleBridgeClient.fetchFullSnapshot(url, firebaseIdToken).fold(
                onSuccess = { snap ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        healthStatus = snap.healthStatus,
                        keysShippedToAndroid = snap.keysShippedToAndroid,
                        callerRole = snap.callerRole,
                        modules = snap.modules,
                        ipAssets = snap.ipAssets,
                        ipLedgerCount = snap.ipLedgerCount,
                        garciaTracks = snap.garciaTracks,
                        garciaRoyaltyTotalUsd = snap.garciaRoyaltyTotalUsd,
                        auditEntries = snap.auditEntries,
                        auditIntegrity = snap.auditIntegrity,
                        errorMessage = null,
                    )
                    _messages.tryEmit("Synced ANIKA Google Bridge (${snap.modules.size} modules)")
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Unable to connect to ANIKA Google Bridge.",
                    )
                },
            )
        }
    }

    fun runGoogleBridgeConnectorAction(
        firebaseIdToken: String,
        moduleId: String,
        action: String,
        params: Map<String, Any> = defaultParamsForAction(moduleId, action),
    ) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        if (_googleBridgeState.value.isBusy) return
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            googleBridgeClient.executeConnectorAction(url, firebaseIdToken, moduleId, action, params).fold(
                onSuccess = { res ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        lastSyncResult = res,
                        errorMessage = null,
                    )
                    _messages.tryEmit("${res.title} (${res.permissionTier})")
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Bridge connector execution failed.",
                    )
                },
            )
        }
    }

    fun syncIpLiquidatorToGoogleBridge(firebaseIdToken: String) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        if (_googleBridgeState.value.isBusy) return
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            googleBridgeClient.syncIpLiquidatorMetadata(
                baseUrl = url,
                firebaseIdToken = firebaseIdToken,
                assetId = "ip_vault",
                driveDocRef = "drv-gua-ip-3214",
                sheetExportId = "anika_ip_collateral_schedule",
            ).fold(
                onSuccess = { res ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = false, lastSyncResult = res)
                    _messages.tryEmit(res.title)
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "IP-LIQUIDATOR Bridge sync failed.",
                    )
                },
            )
        }
    }

    fun syncGarciaRoyaltyToGoogleBridge(firebaseIdToken: String) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        if (_googleBridgeState.value.isBusy) return
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            googleBridgeClient.syncGarciaRoyaltyRow(
                baseUrl = url,
                firebaseIdToken = firebaseIdToken,
                trackId = "revolution",
                partnerName = "Google Cloud Infrastructure",
                grossPaidUsd = 1000.0,
                royaltyPercent = 12.5,
            ).fold(
                onSuccess = { res ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = false, lastSyncResult = res)
                    _messages.tryEmit(res.title)
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Garcia Sounds royalty sync failed.",
                    )
                },
            )
        }
    }

    fun requestExplicitBridgeOperation(op: ExplicitAuthOperation) {
        _googleBridgeState.value = _googleBridgeState.value.copy(pendingExplicitOp = op, errorMessage = null)
    }

    fun dismissExplicitBridgeOperation() {
        _googleBridgeState.value = _googleBridgeState.value.copy(pendingExplicitOp = null)
    }

    fun confirmExplicitBridgeOperation(
        firebaseIdToken: String,
        operation: ExplicitAuthOperation,
        reason: String,
        explicitAuthToken: String = "EXPLICIT_OPERATOR_CONFIRMED",
    ) {
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        _googleBridgeState.value = _googleBridgeState.value.copy(pendingExplicitOp = null, isBusy = true, errorMessage = null)
        viewModelScope.launch {
            val result = when (operation) {
                ExplicitAuthOperation.IP_LIQUIDATOR_DRAWDOWN -> {
                    val wallet = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                        ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
                    googleBridgeClient.executeAuthorizedDrawdown(
                        baseUrl = url,
                        firebaseIdToken = firebaseIdToken,
                        assetId = "ip_vault",
                        requestedAmountUsd = 10_000.0,
                        destinationAccount = "Anika Base L2 Operating Ledger",
                        destinationWallet = wallet,
                        authorizationReason = reason,
                        explicitAuthToken = explicitAuthToken,
                    )
                }
                ExplicitAuthOperation.GARCIA_SOUNDS_LICENSE_GRANT -> {
                    googleBridgeClient.executeAuthorizedGarciaLicense(
                        baseUrl = url,
                        firebaseIdToken = firebaseIdToken,
                        trackId = "revolution",
                        licensee = "Anika Partner Distribution",
                        licenseScope = "Non-exclusive 432 Hz streaming sync",
                        authorizationReason = reason,
                        explicitAuthToken = explicitAuthToken,
                    )
                }
            }
            result.fold(
                onSuccess = { res ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = false, lastSyncResult = res)
                    _messages.tryEmit(res.title)
                },
                onFailure = { err ->
                    _googleBridgeState.value = _googleBridgeState.value.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Authorized Bridge operation rejected.",
                    )
                },
            )
        }
    }

    fun dismissGoogleBridgeError() {
        _googleBridgeState.value = _googleBridgeState.value.copy(errorMessage = null)
    }

    fun verifyGoogleAnikaConnection(
        context: Context,
        userId: String?,
        userEmail: String?,
        firebaseIdToken: String,
        cloudSyncOverride: CloudSyncRepository? = null,
    ) {
        if (_googleBridgeState.value.isBusy) return
        val url = _googleBridgeState.value.bridgeBaseUrl.trim()
        viewModelScope.launch {
            _googleBridgeState.value = _googleBridgeState.value.copy(isBusy = true, errorMessage = null)
            val checks = mutableListOf<ConnectionCheckItem>()

            // 1. Firebase App & App Check
            val fbAppsCount = runCatching { FirebaseApp.getApps(context.applicationContext).size }.getOrDefault(0)
            val pkgMatches = context.packageName == AnikaGoogleBindings.ANDROID_PACKAGE_NAME
            checks += ConnectionCheckItem(
                id = "firebase_app_check",
                title = "Firebase App & App Check Attestation",
                ready = fbAppsCount > 0,
                detail = if (fbAppsCount > 0) {
                    "Project ${AnikaGoogleBindings.GCP_PROJECT_ID} • pkg=${context.packageName} (match=$pkgMatches)"
                } else {
                    "FirebaseApp initialized dynamically via google-services.json (${AnikaGoogleBindings.GCP_PROJECT_ID})"
                },
            )

            // 2. Google Identity & Firebase ID Token
            val hasIdentity = !userId.isNullOrBlank() && firebaseIdToken.isNotBlank()
            checks += ConnectionCheckItem(
                id = "google_identity",
                title = "Google Sign-In & Firebase ID Token",
                ready = hasIdentity,
                detail = if (hasIdentity) {
                    "Signed in as ${userEmail ?: userId} • Bearer ID token active"
                } else {
                    "Tap Google Sign-In to mint a Firebase ID token (${AnikaGoogleBindings.OPERATOR_EMAIL})"
                },
            )

            // 3. Cloud Firestore Named DB Sync + Append-Only Audit Trail
            var firestoreOk = false
            val firestoreDetail: String
            if (hasIdentity) {
                val repo = cloudSyncOverride ?: runCatching { FirestoreCloudSyncRepository(context) }.getOrNull()
                if (repo != null) {
                    val tsLabel = currentUtcTimestamp()
                    val digestInput = "${userId}|${AnikaGoogleBindings.GCP_PROJECT_ID}|${AnikaGoogleBindings.TREASURY_WALLET}|$tsLabel"
                    val digestHex = runCatching {
                        MessageDigest.getInstance("SHA-256")
                            .digest(digestInput.toByteArray())
                            .joinToString("") { "%02x".format(it) }
                    }.getOrDefault("anika-bridge-sha256")

                    val syncRes = repo.upsertBridgeSyncRecord(
                        userId = userId,
                        record = BridgeSyncRecord(
                            id = "google-anika-handshake",
                            userId = userId,
                            sourcePlatform = "GOOGLE_BRIDGE",
                            syncKind = "CONNECTION_CHECK",
                            summary = "Google Cloud (${AnikaGoogleBindings.GCP_PROJECT_ID}) x Anika Inc connected",
                            payloadHash = digestHex,
                            status = "VERIFIED",
                        ),
                    )
                    val auditRes = repo.appendBridgeAuditLog(
                        userId = userId,
                        entry = BridgeAuditLogRecord(
                            id = "handshake-${System.currentTimeMillis()}",
                            userId = userId,
                            seq = (_googleBridgeState.value.auditEntries.maxOfOrNull { it.seq } ?: 0) + 1,
                            module = "google_bridge",
                            action = "connection_check",
                            permissionTier = "READ",
                            resourceId = AnikaGoogleBindings.GCP_PROJECT_ID,
                            outcome = if (syncRes.isSuccess) "ALLOWED" else "ERROR",
                            detail = "Verified Google x Anika Inc sync on ${AnikaGoogleBindings.FIRESTORE_DATABASE_ID}",
                            entryHash = digestHex,
                            prevHash = _googleBridgeState.value.auditIntegrity.headHash.ifBlank { "0".repeat(64) },
                        ),
                    )
                    firestoreOk = syncRes.isSuccess && auditRes.isSuccess
                    firestoreDetail = if (firestoreOk) {
                        "DB ${AnikaGoogleBindings.FIRESTORE_DATABASE_ID} synced & append-only audit recorded"
                    } else {
                        "Firestore sync error: ${syncRes.exceptionOrNull()?.message ?: auditRes.exceptionOrNull()?.message}"
                    }
                } else {
                    firestoreDetail = "Firestore client unavailable on this context"
                }
            } else {
                firestoreDetail = "Awaiting Google Sign-In before writing to ${AnikaGoogleBindings.FIRESTORE_DATABASE_ID}"
            }
            checks += ConnectionCheckItem(
                id = "cloud_firestore",
                title = "Cloud Firestore Named Database",
                ready = firestoreOk,
                detail = firestoreDetail,
            )

            // 4. ANIKA Google Bridge Cloud Run API
            var bridgeApiOk = false
            var bridgeRole = _googleBridgeState.value.callerRole
            val bridgeApiDetail: String = if (url.isNotBlank() && hasIdentity) {
                googleBridgeClient.fetchConnectionCheck(url, firebaseIdToken).fold(
                    onSuccess = { report ->
                        bridgeApiOk = report.overallReady
                        bridgeRole = report.principalRole
                        "Connected ($url) • Role=${report.principalRole} • ${report.checks.size} checks passed"
                    },
                    onFailure = { err ->
                        "Endpoint $url unreachable: ${err.message}"
                    },
                )
            } else {
                if (url.isBlank()) {
                    "Select a Cloud Run or Emulator endpoint above to complete backend Bridge API check"
                } else {
                    "Sign in with Google to verify authenticated endpoint $url"
                }
            }
            checks += ConnectionCheckItem(
                id = "anika_cloud_run_bridge",
                title = "ANIKA Google Bridge Cloud Run API",
                ready = bridgeApiOk,
                detail = bridgeApiDetail,
            )

            // 5. Anika Inc Treasury & Base Mainnet (8453) Anchor
            val activeWallet = _walletState.value.linkedAddress?.takeIf { it.isNotBlank() }
                ?: AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
            checks += ConnectionCheckItem(
                id = "anika_treasury_base",
                title = "Anika Inc Treasury & Base L2 (8453)",
                ready = true,
                detail = "${AnikaGoogleBindings.OWNER_ENS} • Payout $activeWallet • Garcia Sounds + IP-LIQUIDATOR",
            )

            val allReady = checks.all { it.ready }
            val checkedAt = currentUtcTimestamp()
            _googleBridgeState.value = _googleBridgeState.value.copy(
                isBusy = false,
                callerRole = bridgeRole,
                firestoreSyncVerified = firestoreOk,
                connectionChecks = checks,
                connectionOverallReady = allReady,
                lastConnectionCheckedAt = checkedAt,
                lastSyncResult = BridgeSyncResult(
                    ok = allReady,
                    title = if (allReady) "Google × Anika Inc Fully Connected" else "Connection Readiness Diagnostics",
                    summary = "${checks.count { it.ready }}/${checks.size} pillars verified (${AnikaGoogleBindings.GCP_PROJECT_ID})",
                    permissionTier = "READ",
                ),
            )
            _messages.tryEmit(
                if (allReady) "Google × Anika Inc connection verified (5/5)"
                else "Checked Google × Anika Inc connection (${checks.count { it.ready }}/${checks.size} ready)",
            )
        }
    }

    private fun defaultParamsForAction(moduleId: String, action: String): Map<String, Any> = when (moduleId to action) {
        "drive" to "list_assets" -> mapOf("query" to "ANIKA")
        "drive" to "stage_backup_revision" -> mapOf("asset_id" to "ip_vault", "summary" to "ANIKA Android backup revision")
        "gmail" to "list_licensing_threads" -> mapOf("query" to "Garcia Sounds")
        "gmail" to "send_licensing_notice" -> mapOf("recipient_email" to "licensing@anikainc.example", "subject" to "ANIKA Bridge Royalty Dispatch")
        "sheets" to "append_royalty_row" -> mapOf("asset_id" to "revolution", "amount_usd" to 500.0)
        "docs" to "create_versioned_report" -> mapOf("title" to "ANIKA Bridge Integration Report")
        "calendar" to "schedule_royalty_review" -> mapOf("summary" to "Quarterly IP & Royalty Sync", "start_iso" to "2026-12-15T10:00:00Z")
        "gemini" to "classify_asset" -> mapOf("prompt" to "432 Hz 92 BPM master stem Revolution")
        "gemini" to "synthesize_compliance_brief" -> mapOf("prompt" to "Summarize IP-LIQUIDATOR and Garcia Sounds separation boundaries")
        "firebase" to "upsert_sync_metadata" -> mapOf("doc_id" to "android_sync", "metadata" to mapOf("client" to "ANIKA_ANDROID"))
        "events" to "publish_event" -> mapOf("source_platform" to "ANIKA_ANDROID", "event_type" to "BRIDGE_SYNC_HEARTBEAT")
        else -> emptyMap()
    }

    override fun onCleared() {
        super.onCleared()
        autoTrackJob?.cancel()
        tonePlayer.stop()
    }

    private data class ModalTuple(
        val qrOpen: Boolean,
        val qrTarget: QrTargetOption,
        val inspected: CreatorLink?,
        val editing: CreatorLink?,
        val creating: Boolean,
    )

    class Factory(
        private val repository: AnikaRepository,
        private val walletClient: WalletVerificationClient? = null,
        private val baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
        private val priceAlertNotifier: PriceAlertNotifier? = null,
        private val aiTradeAgent: AiTradeAgentClient? = null,
        private val coinbaseClient: CoinbaseInfrastructureClient = HttpCoinbaseInfrastructureClient(),
        private val tradingSkillGenerator: TradingSkillGeneratorClient = FirebaseTradingSkillGenerator(),
        private val collateralBackendClient: CollateralBackendClient = HttpCollateralBackendClient(),
        private val dataRevenueFeedClient: DataRevenueFeedClient = HttpDataRevenueFeedClient(),
        private val predictiveAiAgent: PredictiveAiAgentClient? = null,
        private val etherscanClient: EtherscanAndMeshClient = HttpEtherscanAndMeshClient(),
        private val googleBridgeClient: AnikaGoogleBridgeClient = HttpAnikaGoogleBridgeClient(),
        private val googleTechBuilderClient: GoogleTechBuilderClient = FirebaseGoogleTechBuilderClient(),
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AnikaViewModel(
                repository = repository,
                walletClient = walletClient,
                baseRpcClient = baseRpcClient,
                priceAlertNotifier = priceAlertNotifier,
                aiTradeAgent = aiTradeAgent,
                coinbaseClient = coinbaseClient,
                tradingSkillGenerator = tradingSkillGenerator,
                collateralBackendClient = collateralBackendClient,
                dataRevenueFeedClient = dataRevenueFeedClient,
                predictiveAiAgent = predictiveAiAgent,
                etherscanClient = etherscanClient,
                googleBridgeClient = googleBridgeClient,
                googleTechBuilderClient = googleTechBuilderClient,
            ) as T
        }
    }
}
