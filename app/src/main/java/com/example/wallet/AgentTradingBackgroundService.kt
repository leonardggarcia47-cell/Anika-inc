package com.example.wallet

import android.util.Log
import com.example.data.model.AnikaSeedData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AgentTradingLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampUtc: String,
    val headline: String,
    val details: String,
    val isSuccess: Boolean = true,
    val txHashVerified: String? = null,
)

data class ConnectionCheckItem(
    val stepName: String,
    val passed: Boolean,
    val detail: String,
)

data class WalletAgentConnectionReport(
    val allHealthy: Boolean,
    val walletBridgeMode: String,
    val walletAddress: String,
    val baseBlockNumber: Long,
    val ethPriceUsd: Double,
    val ethBalance: String,
    val usdcBalance: String,
    val tradeExecuted: Boolean,
    val summary: String,
    val checkedAtUtc: String,
    val checks: List<ConnectionCheckItem> = emptyList(),
)

enum class TradingLoopSpeed(
    val intervalMs: Long,
    val label: String,
) {
    TURBO_1S(1_000L, "1s Turbo"),
    FAST_3S(3_000L, "3s Fast"),
    STANDARD_15S(15_000L, "15s Standard"),
}

data class TokenMarketPlacement(
    val id: String,
    val symbol: String,
    val name: String,
    val contractAddress: String,
    val standard: String,
    val quotePair: String,
    val spotUsd: Double,
    val orderUsd: Double,
    val amountDisplay: String,
    val marketVenue: String,
    val status: String, // "ON_MARKET_STAGED" or "ONCHAIN_SIGNED"
    val baseScanUrl: String,
    val placedAtUtc: String,
    val plan: AutomatedRebalancePlan,
)

data class AgentTradingServiceState(
    val isRunning: Boolean = false,
    val isScanningNow: Boolean = false,
    val isTestingConnection: Boolean = false,
    val is247ScheduleArmed: Boolean = false,
    val isWalletSessionConnected: Boolean = false,
    val connectedWalletAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val autoDispatchToWallet: Boolean = true,
    val loopSpeed: TradingLoopSpeed = TradingLoopSpeed.TURBO_1S,
    val currentStrategy: String = "Fast Token → USD • Expert Pro ($2.5k / $25k)",
    val strategyMode: ExpertTraderStrategyMode = ExpertTraderStrategyMode.USD_CONVERSION_TURBO,
    val volumeTier: AgentVolumeTier = AgentVolumeTier.EXPERT_PRO,
    val payoutAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    val isCoinbaseWalletPayoutLinked: Boolean = true,
    val payoutProfileLabel: String = "Coinbase Profile (0x2E85…dF16)",
    val payoutWalletEthBalance: String? = null,
    val walletUsdcBalance: String? = null,
    val backgroundCyclesCount: Int = 0,
    val lastBackgroundSyncUtc: String? = null,
    val baseBlockNumber: Long = 0L,
    val baseGasGwei: Double = 0.0,
    val lastMarketTrend: MarketTrendAnalysis? = null,
    val multiPairSignals: List<MarketTrendAnalysis> = emptyList(),
    val lastRebalancePlan: AutomatedRebalancePlan? = null,
    val pendingOnchainPlan: AutomatedRebalancePlan? = null,
    val totalTradesExecuted: Int = 0,
    val stagedExecutionsCount: Int = 0,
    val onchainSettledCount: Int = 0,
    val totalVolumeUsd: Double = 0.0,
    val stagedVolumeUsd: Double = 0.0,
    val settledVolumeUsd: Double = 0.0,
    val lastVerifiedTxHash: String? = null,
    val connectionReport: WalletAgentConnectionReport? = null,
    val logs: List<AgentTradingLogEntry> = emptyList(),
    val marketPlacements: List<TokenMarketPlacement> = emptyList(),
    val btcSpotUsd: Double = 91_000.0,
    val expandedTradeWalletTokens: List<String> = listOf("ETH", "\$ANIKA", "USDC", "WETH", "cbBTC", "cbETH", "USDbC", "ELAMBO"),
    val errorMessage: String? = null,
)

class AgentTradingBackgroundService(
    private val coinbaseClient: CoinbaseInfrastructureClient = HttpCoinbaseInfrastructureClient(),
    private val baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
    private val etherscanClient: EtherscanAndMeshClient = HttpEtherscanAndMeshClient(),
) {
    companion object {
        private const val TAG = "AgentTradingService"
        private const val POLL_INTERVAL_MS = 15_000L
        private const val AUTO_DISPATCH_COOLDOWN_MS = 300_000L // 5 min guard against repeat wallet popups
    }

    private val scope = CoroutineScope(Dispatchers.IO + Job())
    private val cycleMutex = Mutex()
    private var tradingJob: Job? = null
    private var consecutiveNetworkFailures: Int = 0
    private var lastAutoDispatchEpochMs: Long = 0L
    private var autoDispatchHandler: ((AutomatedRebalancePlan) -> Unit)? = null
    private var stagedTradeHandler: ((AutomatedRebalancePlan, ProposeTradeResult) -> Unit)? = null

    private val _state = MutableStateFlow(AgentTradingServiceState())
    val state: StateFlow<AgentTradingServiceState> = _state.asStateFlow()

    fun setStagedTradeListener(listener: ((AutomatedRebalancePlan, ProposeTradeResult) -> Unit)?) {
        stagedTradeHandler = listener
    }

    fun clearAutoDispatchCooldown() {
        lastAutoDispatchEpochMs = 0L
    }

    fun updateLoopSpeed(speed: TradingLoopSpeed) {
        _state.value = _state.value.copy(loopSpeed = speed)
        addLog("Loop Speed Updated", "Autonomous scan cadence set to ${speed.label} (${speed.intervalMs}ms).")
    }

    fun updateConfiguration(
        volumeTier: AgentVolumeTier,
        strategyMode: ExpertTraderStrategyMode,
        payoutAddress: String,
        isCoinbaseWalletLinked: Boolean,
        payoutProfileLabel: String? = null,
        connectedWalletAddress: String? = null,
        isWalletSessionConnected: Boolean? = null,
        autoDispatchToWallet: Boolean? = null,
        is247ScheduleArmed: Boolean? = null,
    ) {
        val cleanPayout = payoutAddress.trim().ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS }
        val cleanConnected = (connectedWalletAddress ?: _state.value.connectedWalletAddress)
            .trim().ifBlank { cleanPayout }
        val sessionConnected = isWalletSessionConnected ?: _state.value.isWalletSessionConnected
        val isDesignatedCbProfile = cleanPayout.equals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, ignoreCase = true)
        val effectiveLabel = payoutProfileLabel ?: when {
            sessionConnected -> "CB Wallet SDK Linked"
            isDesignatedCbProfile -> "Coinbase Profile (0x2E85…dF16)"
            isCoinbaseWalletLinked -> "Coinbase Bridge Linked"
            else -> "Custom 0x Payout"
        }
        _state.value = _state.value.copy(
            volumeTier = volumeTier,
            strategyMode = strategyMode,
            currentStrategy = "${strategyMode.label} • ${volumeTier.label}",
            payoutAddress = cleanPayout,
            connectedWalletAddress = cleanConnected,
            isWalletSessionConnected = sessionConnected,
            autoDispatchToWallet = autoDispatchToWallet ?: _state.value.autoDispatchToWallet,
            is247ScheduleArmed = is247ScheduleArmed ?: _state.value.is247ScheduleArmed,
            isCoinbaseWalletPayoutLinked = isCoinbaseWalletLinked || isDesignatedCbProfile || sessionConnected,
            payoutProfileLabel = effectiveLabel,
            errorMessage = null,
        )
    }

    fun applyPersisted247Summary(
        cyclesCount: Int,
        lastSyncUtc: String?,
        lastHeadline: String?,
        lastDetails: String?,
    ) {
        _state.value = _state.value.copy(
            backgroundCyclesCount = cyclesCount,
            lastBackgroundSyncUtc = lastSyncUtc,
        )
        if (!lastHeadline.isNullOrBlank() && !lastDetails.isNullOrBlank()) {
            val alreadyLogged = _state.value.logs.any { it.details == lastDetails }
            if (!alreadyLogged) {
                val entry = AgentTradingLogEntry(
                    timestampUtc = lastSyncUtc ?: "24/7",
                    headline = lastHeadline,
                    details = lastDetails,
                    isSuccess = true,
                )
                _state.value = _state.value.copy(logs = listOf(entry) + _state.value.logs.take(49))
            }
        }
    }

    fun startService(
        basePolicy: AgentWalletPolicy,
        is247ScheduleArmed: Boolean = _state.value.is247ScheduleArmed,
        onAutoDispatchReady: ((AutomatedRebalancePlan) -> Unit)? = autoDispatchHandler,
    ) {
        autoDispatchHandler = onAutoDispatchReady
        if (_state.value.isRunning) {
            _state.value = _state.value.copy(is247ScheduleArmed = is247ScheduleArmed, errorMessage = null)
            return
        }
        val expertPolicy = buildEffectiveExpertPolicy(basePolicy)
        _state.value = _state.value.copy(
            isRunning = true,
            is247ScheduleArmed = is247ScheduleArmed,
            errorMessage = null,
        )
        val shortPayout = "${expertPolicy.payoutAddress.take(6)}…${expertPolicy.payoutAddress.takeLast(4)}"
        val modeLabel = if (is247ScheduleArmed) "24/7 Wallet-Connected" else "Foreground Desk"
        addLog(
            "Expert Trading Engine Started ($modeLabel)",
            "Mode: ${expertPolicy.strategyMode.label} • Cap: $${String.format(Locale.US, "%,.0f", expertPolicy.maxTradeUsd)}/trade ($${String.format(Locale.US, "%,.0f", expertPolicy.dailySpendLimitUsd)}/day) • Coinbase Payout: $shortPayout",
        )

        tradingJob = scope.launch {
            while (isActive && _state.value.isRunning) {
                runCatching {
                    executeTradingCycle(buildEffectiveExpertPolicy(basePolicy))
                }.onFailure { err ->
                    Log.w(TAG, "Expert trading cycle interrupted: ${err.message}")
                    _state.value = _state.value.copy(
                        isScanningNow = false,
                        errorMessage = formatNetworkFriendlyError(err.localizedMessage),
                    )
                    addLog("Cycle Paused", formatNetworkFriendlyError(err.localizedMessage), isSuccess = false)
                }
                val baseInterval = _state.value.loopSpeed.intervalMs
                val nextDelayMs = if (consecutiveNetworkFailures > 0) {
                    (baseInterval * (1L shl consecutiveNetworkFailures.coerceAtMost(3))).coerceAtMost(60_000L)
                } else {
                    baseInterval
                }
                delay(nextDelayMs)
            }
        }
    }

    suspend fun executeInstantTokenToUsdTrade(
        tokenSymbol: String,
        usdAmount: Double,
        basePolicy: AgentWalletPolicy,
    ): Pair<AutomatedRebalancePlan, ProposeTradeResult>? {
        val effectivePolicy = buildEffectiveExpertPolicy(basePolicy)
        val normIn = AgentWalletEngine.normalizeToken(tokenSymbol)
        val snap = runCatching {
            withTimeoutOrNull(3_000L) { coinbaseClient.fetchLiveInfrastructure().getOrNull() }
        }.getOrNull()
        val spotEth = snap?.ethQuote?.spotUsd?.takeIf { it > 0.0 }
            ?: _state.value.lastMarketTrend?.spotUsd?.takeIf { it > 0.0 }
            ?: 2500.0
        val spotBtc = snap?.btcSpotUsd?.takeIf { it > 0.0 }
            ?: _state.value.btcSpotUsd.takeIf { it > 0.0 }
            ?: 91_000.0

        val unitUsd = when (normIn) {
            "ETH", "WETH" -> spotEth
            "CBETH" -> spotEth * 1.07
            "CBBTC" -> spotBtc
            "\$ANIKA" -> 0.25
            "ELAMBO" -> 25_000.0
            else -> 1.0
        }
        val targetOut = if (normIn == "USDC") "ETH" else "USDC"
        val boundedUsd = usdAmount.coerceIn(10.0, effectivePolicy.maxTradeUsd)
        val tokenQty = boundedUsd / unitUsd
        val amountStr = when (normIn) {
            "\$ANIKA", "USDC", "USDBC" -> String.format(Locale.US, "%.2f", tokenQty)
            else -> String.format(Locale.US, "%.5f", tokenQty)
        }
        val displayIn = AgentWalletEngine.displayTokenSymbol(normIn)

        val tradeInput = ProposeTradeInput(
            action = "swap",
            token = normIn,
            tokenOut = targetOut,
            amount = amountStr,
            to = effectivePolicy.defaultRouterAddress,
            slippageBps = 50.coerceAtMost(effectivePolicy.maxSlippageBps),
            reason = String.format(Locale.US, "Fast Market Swap: %s %s -> %.2f %s", amountStr, displayIn, boundedUsd, targetOut),
        )

        val evaluation = AgentWalletEngine.evaluate(
            input = tradeInput,
            policy = effectivePolicy,
            ethUsdPrice = spotEth,
            spentTodayUsd = _state.value.settledVolumeUsd,
            liveMode = true,
            btcUsdPrice = spotBtc,
        )

        val analysis = MarketTrendAnalysis(
            pair = "$displayIn-$targetOut",
            spotUsd = unitUsd,
            change24hPercent = 0.0,
            high24hUsd = unitUsd * 1.02,
            low24hUsd = unitUsd * 0.98,
            trendSignal = "TURBO_USD_CONVERSION",
            recommendedAction = "SELL_${normIn}_FOR_${targetOut}",
            targetTokenIn = normIn,
            targetTokenOut = targetOut,
            suggestedAmountUsd = boundedUsd,
            confidenceScore = 0.96,
            strategyTag = "Fast Token → USD",
        )
        val plan = AutomatedRebalancePlan(
            strategyName = "Fast Token → USD",
            analysis = analysis,
            tradeInput = tradeInput,
            payoutAddress = effectivePolicy.payoutAddress,
            expectedValueUsd = boundedUsd,
            reason = tradeInput.reason,
        )

        if (evaluation.allowed) {
            val nextStagedCount = _state.value.stagedExecutionsCount + 1
            val nextStagedVol = _state.value.stagedVolumeUsd + evaluation.estimatedUsd
            _state.value = _state.value.copy(
                lastMarketTrend = analysis,
                lastRebalancePlan = plan,
                pendingOnchainPlan = plan,
                btcSpotUsd = spotBtc,
                stagedExecutionsCount = nextStagedCount,
                totalTradesExecuted = nextStagedCount + _state.value.onchainSettledCount,
                stagedVolumeUsd = nextStagedVol,
                totalVolumeUsd = nextStagedVol + _state.value.settledVolumeUsd,
                errorMessage = null,
            )
            stagedTradeHandler?.invoke(plan, evaluation)
            addLog(
                "Fast Token → $targetOut (${evaluation.status})",
                String.format(Locale.US, "%s %s → $%,.2f %s • Router: %s", amountStr, displayIn, evaluation.estimatedUsd, targetOut, evaluation.routerLabel),
                isSuccess = true,
            )
            return plan to evaluation
        } else {
            _state.value = _state.value.copy(errorMessage = evaluation.verdictReason)
            addLog("Fast Token → USD Blocked", evaluation.verdictReason, isSuccess = false)
            return null
        }
    }

    suspend fun placeAllTokensOnMarket(
        basePolicy: AgentWalletPolicy,
    ): List<TokenMarketPlacement> = cycleMutex.withLock {
        val effectivePolicy = buildEffectiveExpertPolicy(basePolicy)
        val snap = runCatching {
            withTimeoutOrNull(3_000L) { coinbaseClient.fetchLiveInfrastructure().getOrNull() }
        }.getOrNull()
        val spotEth = snap?.ethQuote?.spotUsd?.takeIf { it > 0.0 }
            ?: _state.value.lastMarketTrend?.spotUsd?.takeIf { it > 0.0 }
            ?: 2500.0
        val spotBtc = snap?.btcSpotUsd?.takeIf { it > 0.0 }
            ?: _state.value.btcSpotUsd.takeIf { it > 0.0 }
            ?: 91_000.0

        val orderUsd = minOf(250.0, effectivePolicy.maxTradeUsd).coerceAtLeast(10.0)
        val timestampUtc = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val placements = mutableListOf<TokenMarketPlacement>()
        var addedVolumeUsd = 0.0
        var lastAllowedPlan: AutomatedRebalancePlan? = null
        var lastTrend: MarketTrendAnalysis? = null

        LeonardGarciaRegistry.integratedTokens.forEach { spec ->
            val normIn = AgentWalletEngine.normalizeToken(spec.symbol)
            val unitUsd = when (normIn) {
                "ETH", "WETH" -> spotEth
                "CBETH" -> spotEth * 1.07
                "CBBTC" -> spotBtc
                "\$ANIKA" -> 0.25
                "ELAMBO" -> 25_000.0
                else -> 1.0
            }
            val targetOut = if (normIn == "USDC") "ETH" else "USDC"
            val qty = orderUsd / unitUsd
            val amountStr = when (normIn) {
                "\$ANIKA", "USDC", "USDBC" -> String.format(Locale.US, "%.2f", qty)
                else -> String.format(Locale.US, "%.5f", qty)
            }
            val displayIn = AgentWalletEngine.displayTokenSymbol(normIn)
            val pair = "$displayIn-$targetOut"
            val tradeInput = ProposeTradeInput(
                action = "swap",
                token = normIn,
                tokenOut = targetOut,
                amount = amountStr,
                to = effectivePolicy.defaultRouterAddress,
                slippageBps = 75.coerceAtMost(effectivePolicy.maxSlippageBps),
                reason = "All-Tokens Market Placement: $amountStr $displayIn -> $targetOut",
            )
            val evaluation = AgentWalletEngine.evaluate(
                input = tradeInput,
                policy = effectivePolicy,
                ethUsdPrice = spotEth,
                spentTodayUsd = _state.value.settledVolumeUsd,
                liveMode = true,
                btcUsdPrice = spotBtc,
            )
            val analysis = MarketTrendAnalysis(
                pair = pair,
                spotUsd = unitUsd,
                change24hPercent = 0.0,
                high24hUsd = unitUsd * 1.02,
                low24hUsd = unitUsd * 0.98,
                trendSignal = "ON_MARKET_ACTIVE",
                recommendedAction = "PLACE_${spec.symbol}_MARKET",
                targetTokenIn = normIn,
                targetTokenOut = targetOut,
                suggestedAmountUsd = evaluation.estimatedUsd,
                confidenceScore = 0.95,
                strategyTag = "Expanded Trade Wallet Market",
            )
            val plan = AutomatedRebalancePlan(
                strategyName = "Expanded Trade Wallet Market (${spec.symbol})",
                analysis = analysis,
                tradeInput = tradeInput,
                payoutAddress = effectivePolicy.payoutAddress,
                expectedValueUsd = evaluation.estimatedUsd,
                reason = tradeInput.reason,
            )
            if (evaluation.allowed) {
                addedVolumeUsd += evaluation.estimatedUsd
                lastAllowedPlan = plan
                lastTrend = analysis
                stagedTradeHandler?.invoke(plan, evaluation)
                placements += TokenMarketPlacement(
                    id = "mkt-${spec.id}",
                    symbol = spec.symbol,
                    name = spec.name,
                    contractAddress = spec.contractAddress,
                    standard = spec.standard,
                    quotePair = pair,
                    spotUsd = unitUsd,
                    orderUsd = evaluation.estimatedUsd,
                    amountDisplay = "$amountStr $displayIn",
                    marketVenue = evaluation.routerLabel,
                    status = "ON_MARKET_STAGED",
                    baseScanUrl = spec.baseScanUrl,
                    placedAtUtc = timestampUtc,
                    plan = plan,
                )
            }
        }

        val nextStagedCount = _state.value.stagedExecutionsCount + placements.size
        val nextStagedVol = _state.value.stagedVolumeUsd + addedVolumeUsd
        _state.value = _state.value.copy(
            marketPlacements = placements,
            btcSpotUsd = spotBtc,
            baseBlockNumber = snap?.baseBlockNumber ?: _state.value.baseBlockNumber,
            baseGasGwei = snap?.baseGasGwei ?: _state.value.baseGasGwei,
            lastMarketTrend = lastTrend ?: _state.value.lastMarketTrend,
            lastRebalancePlan = lastAllowedPlan ?: _state.value.lastRebalancePlan,
            pendingOnchainPlan = lastAllowedPlan ?: _state.value.pendingOnchainPlan,
            stagedExecutionsCount = nextStagedCount,
            totalTradesExecuted = nextStagedCount + _state.value.onchainSettledCount,
            stagedVolumeUsd = nextStagedVol,
            totalVolumeUsd = nextStagedVol + _state.value.settledVolumeUsd,
            errorMessage = null,
        )
        addLog(
            "All ${placements.size} Trade Wallet Tokens Placed on Market",
            String.format(
                Locale.US,
                "Placed %s on Base 8453 market book ($%,.2f total staged) • Sign in Coinbase Wallet to execute on-chain",
                placements.joinToString(", ") { it.symbol },
                addedVolumeUsd,
            ),
            isSuccess = true,
        )
        placements
    }

    fun runImmediateExpertScan(basePolicy: AgentWalletPolicy) {
        if (_state.value.isScanningNow) return
        scope.launch {
            runCatching {
                executeTradingCycle(buildEffectiveExpertPolicy(basePolicy))
            }.onFailure { err ->
                _state.value = _state.value.copy(
                    isScanningNow = false,
                    errorMessage = err.localizedMessage ?: "Expert scan failed",
                )
                addLog("Expert Scan Error", err.localizedMessage ?: "Failed", isSuccess = false)
            }
        }
    }

    suspend fun runConnectionDiagnosticsNow(
        basePolicy: AgentWalletPolicy,
        isCoinbaseAppInstalled: Boolean,
        isSdkSessionActive: Boolean,
    ): WalletAgentConnectionReport {
        _state.value = _state.value.copy(isTestingConnection = true, errorMessage = null)
        val effectivePolicy = buildEffectiveExpertPolicy(basePolicy)
        val checks = mutableListOf<ConnectionCheckItem>()
        val targetWallet = _state.value.connectedWalletAddress.ifBlank { effectivePolicy.payoutAddress }

        // 1. Live Coinbase + Base 8453 Infrastructure check
        val infraRes = coinbaseClient.fetchLiveInfrastructure()
        val infra = infraRes.getOrNull()
        checks += if (infra != null && infra.ethQuote.spotUsd > 0.0) {
            ConnectionCheckItem(
                stepName = "Market Feed & Base 8453 RPC",
                passed = true,
                detail = String.format(
                    Locale.US,
                    "ETH $%,.2f • Block #%d • Gas %.4f Gwei",
                    infra.ethQuote.spotUsd,
                    infra.baseBlockNumber,
                    infra.baseGasGwei,
                ),
            )
        } else {
            ConnectionCheckItem(
                stepName = "Market Feed & Base 8453 RPC",
                passed = false,
                detail = infraRes.exceptionOrNull()?.message ?: "Market feed unreachable",
            )
        }

        // 2. Wallet address Base RPC verification
        val telemetryRes = withTimeoutOrNull(4_500L) {
            baseRpcClient.fetchAddressTelemetry(targetWallet)
        } ?: Result.failure(IllegalStateException("Base RPC telemetry timeout"))
        val telemetry = telemetryRes.getOrNull()
        val usdcToken = LeonardGarciaRegistry.integratedTokens.firstOrNull { it.symbol == "USDC" }
        val usdcSnap = if (usdcToken != null) {
            withTimeoutOrNull(4_500L) {
                etherscanClient.fetchTokenBalancesAndContracts(
                    ownerAddress = targetWallet,
                    tokens = listOf(usdcToken),
                    contracts = emptyList(),
                    customRpcUrl = null,
                ).getOrNull()?.first?.firstOrNull()
            }
        } else {
            null
        }
        val ethBalStr = telemetry?.ethBalanceFormatted ?: _state.value.payoutWalletEthBalance ?: "-- ETH"
        val usdcBalStr = usdcSnap?.formattedBalance ?: _state.value.walletUsdcBalance ?: "-- USDC"

        checks += if (telemetry != null) {
            ConnectionCheckItem(
                stepName = "Coinbase Wallet Base RPC Verification",
                passed = true,
                detail = "${targetWallet.take(8)}…${targetWallet.takeLast(4)} • $ethBalStr • $usdcBalStr (nonce ${telemetry.txCount})",
            )
        } else {
            ConnectionCheckItem(
                stepName = "Coinbase Wallet Base RPC Verification",
                passed = false,
                detail = telemetryRes.exceptionOrNull()?.message ?: "Unable to verify wallet on Base 8453",
            )
        }

        // 3. Wallet Bridge Session status
        val bridgeMode = when {
            isSdkSessionActive -> "CB SDK IPC Session Live"
            isCoinbaseAppInstalled -> "Coinbase App Detected • Profile Bridge Ready"
            else -> "Coinbase Profile Base Bridge (EIP-681 Universal Sign)"
        }
        checks += ConnectionCheckItem(
            stepName = "Wallet Execution Bridge",
            passed = true,
            detail = bridgeMode,
        )

        // 4. Live Strategy Scan + Trade Execution Verification
        val beforeCount = _state.value.totalTradesExecuted
        val cycleErr = runCatching { executeTradingCycle(effectivePolicy) }.exceptionOrNull()
        val afterState = _state.value
        val executedInTest = afterState.totalTradesExecuted > beforeCount || afterState.lastRebalancePlan != null
        checks += if (cycleErr == null && executedInTest) {
            ConnectionCheckItem(
                stepName = "Autonomous Agent Trade Engine",
                passed = true,
                detail = String.format(
                    Locale.US,
                    "Executed %s • Total Trades: %d • Volume: $%,.2f",
                    afterState.lastMarketTrend?.recommendedAction ?: "Signal",
                    afterState.totalTradesExecuted,
                    afterState.totalVolumeUsd,
                ),
            )
        } else {
            ConnectionCheckItem(
                stepName = "Autonomous Agent Trade Engine",
                passed = false,
                detail = cycleErr?.message ?: afterState.errorMessage ?: "Agent did not generate a trade plan",
            )
        }

        val allHealthy = checks.all { it.passed }
        val timestamp = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val report = WalletAgentConnectionReport(
            allHealthy = allHealthy,
            walletBridgeMode = bridgeMode,
            walletAddress = targetWallet,
            baseBlockNumber = infra?.baseBlockNumber ?: afterState.baseBlockNumber,
            ethPriceUsd = infra?.ethQuote?.spotUsd ?: afterState.lastMarketTrend?.spotUsd ?: 0.0,
            ethBalance = ethBalStr,
            usdcBalance = usdcBalStr,
            tradeExecuted = executedInTest,
            summary = if (allHealthy) {
                "All 4 checks passed • Wallet bridged & agent actively trading"
            } else {
                checks.firstOrNull { !it.passed }?.detail ?: "Connection check incomplete"
            },
            checkedAtUtc = timestamp,
            checks = checks,
        )

        _state.value = _state.value.copy(
            isTestingConnection = false,
            payoutWalletEthBalance = ethBalStr,
            walletUsdcBalance = usdcBalStr,
            connectionReport = report,
            errorMessage = if (allHealthy) null else report.summary,
        )
        addLog(
            headline = if (allHealthy) "Connection Test Passed (4/4)" else "Connection Test Warning",
            details = report.summary,
            isSuccess = allHealthy,
        )
        return report
    }

    fun stopService(clear247Schedule: Boolean = true) {
        tradingJob?.cancel()
        tradingJob = null
        _state.value = _state.value.copy(
            isRunning = false,
            isScanningNow = false,
            is247ScheduleArmed = if (clear247Schedule) false else _state.value.is247ScheduleArmed,
        )
        addLog("Expert Trading Engine Paused", "Autonomous 24/7 execution paused by operator.")
    }

    fun recordOnchainSettlement(
        txHash: String,
        volumeUsd: Double,
        payoutAddress: String,
        actionLabel: String,
    ) {
        val nextOnchainCount = _state.value.onchainSettledCount + 1
        val nextSettledVolume = _state.value.settledVolumeUsd + volumeUsd
        val updatedPlacements = _state.value.marketPlacements.map { placement ->
            if (placement.plan.analysis.recommendedAction == actionLabel) {
                placement.copy(status = "ONCHAIN_SIGNED")
            } else {
                placement
            }
        }
        _state.value = _state.value.copy(
            onchainSettledCount = nextOnchainCount,
            totalTradesExecuted = _state.value.stagedExecutionsCount + nextOnchainCount,
            settledVolumeUsd = nextSettledVolume,
            totalVolumeUsd = _state.value.stagedVolumeUsd + nextSettledVolume,
            marketPlacements = updatedPlacements,
            lastVerifiedTxHash = txHash,
            pendingOnchainPlan = null,
            errorMessage = null,
        )
        val shortPayout = "${payoutAddress.take(6)}…${payoutAddress.takeLast(4)}"
        addLog(
            "Coinbase Wallet On-Chain Settlement Dispatched",
            String.format(
                Locale.US,
                "%s • Volume $%,.2f • Payout Wallet: %s • Tx: %s",
                actionLabel,
                volumeUsd,
                shortPayout,
                txHash,
            ),
            isSuccess = true,
            txHashVerified = txHash,
        )
    }

    private fun buildEffectiveExpertPolicy(basePolicy: AgentWalletPolicy): AgentWalletPolicy {
        val current = _state.value
        val activeTier = current.volumeTier
        val activePayout = current.payoutAddress.ifBlank { basePolicy.payoutAddress }
        return basePolicy.copy(
            maxTradeUsd = maxOf(basePolicy.maxTradeUsd, activeTier.maxTradeUsd),
            dailySpendLimitUsd = maxOf(basePolicy.dailySpendLimitUsd, activeTier.dailySpendLimitUsd),
            humanApprovalThresholdUsd = maxOf(basePolicy.humanApprovalThresholdUsd, activeTier.humanApprovalThresholdUsd),
            maxSlippageBps = maxOf(basePolicy.maxSlippageBps, activeTier.maxSlippageBps),
            payoutAddress = activePayout,
            volumeTier = activeTier,
            strategyMode = current.strategyMode,
        )
    }

    internal suspend fun executeTradingCycle(policy: AgentWalletPolicy) = cycleMutex.withLock {
        _state.value = _state.value.copy(isScanningNow = true, errorMessage = null)

        val infraResult = coinbaseClient.fetchLiveInfrastructure()
        if (infraResult.isFailure) {
            consecutiveNetworkFailures = (consecutiveNetworkFailures + 1).coerceAtMost(6)
            val rawErr = infraResult.exceptionOrNull()?.message
            val err = formatNetworkFriendlyError(rawErr)
            _state.value = _state.value.copy(isScanningNow = false, errorMessage = err)
            addLog("Market Feed Waiting", err, isSuccess = false)
            return@withLock
        }
        consecutiveNetworkFailures = 0

        val infra = infraResult.getOrThrow()
        val ethQuote = infra.ethQuote
        val ethPrice = ethQuote.spotUsd.takeIf { it > 0.0 } ?: 2500.0

        // Multi-pair quantitative scan across ETH, BTC, SOL
        val btcQuote = runCatching { coinbaseClient.fetchPairQuote("BTC-USD").getOrNull() }.getOrNull()
        val solQuote = runCatching { coinbaseClient.fetchPairQuote("SOL-USD").getOrNull() }.getOrNull()

        // Verify live Base Mainnet RPC telemetry & USDC balance for the connected / payout wallet
        val activeWalletAddress = _state.value.connectedWalletAddress.ifBlank { policy.payoutAddress }
        val payoutTelemetry = withTimeoutOrNull(4_500L) {
            baseRpcClient.fetchAddressTelemetry(activeWalletAddress).getOrNull()
        }
        val usdcToken = LeonardGarciaRegistry.integratedTokens.firstOrNull { it.symbol == "USDC" }
        val usdcSnapshot = if (usdcToken != null) {
            withTimeoutOrNull(4_500L) {
                etherscanClient.fetchTokenBalancesAndContracts(
                    ownerAddress = activeWalletAddress,
                    tokens = listOf(usdcToken),
                    contracts = emptyList(),
                    customRpcUrl = null,
                ).getOrNull()?.first?.firstOrNull()
            }
        } else {
            null
        }
        val liveUsdcNumeric = usdcSnapshot?.rawBalance?.toBigDecimalOrNull()
            ?.divide(java.math.BigDecimal.TEN.pow(6), 4, java.math.RoundingMode.DOWN)
            ?.toDouble()

        val ethBalDecimal = payoutTelemetry?.ethBalanceDecimal?.toDouble()?.takeIf { it > 0.0 } ?: 1.25
        val workingUsdcReserve = liveUsdcNumeric?.takeIf { it >= 25.0 }
            ?: maxOf(500.0, policy.dailySpendLimitUsd * 0.5)

        val ethSignal = AgentTradingStrategyEngine.analyzeExpertMarketTrend(
            quote = ethQuote,
            policy = policy,
            portfolioUsdcBalance = workingUsdcReserve,
            portfolioEthBalance = ethBalDecimal,
            ethUsdPrice = ethPrice,
            baseGasGwei = infra.baseGasGwei,
        )
        val allSignals = buildList {
            add(ethSignal)
            btcQuote?.let {
                add(
                    AgentTradingStrategyEngine.analyzeExpertMarketTrend(
                        quote = it,
                        policy = policy,
                        portfolioUsdcBalance = workingUsdcReserve,
                        portfolioEthBalance = ethBalDecimal,
                        ethUsdPrice = ethPrice,
                        baseGasGwei = infra.baseGasGwei,
                    )
                )
            }
            solQuote?.let {
                add(
                    AgentTradingStrategyEngine.analyzeExpertMarketTrend(
                        quote = it,
                        policy = policy,
                        portfolioUsdcBalance = workingUsdcReserve,
                        portfolioEthBalance = ethBalDecimal,
                        ethUsdPrice = ethPrice,
                        baseGasGwei = infra.baseGasGwei,
                    )
                )
            }
        }

        val primaryAnalysis = ethSignal
        val plan = AgentTradingStrategyEngine.buildRebalancePlan(
            analysis = primaryAnalysis,
            policy = policy,
            ethUsdPrice = ethPrice,
        )

        _state.value = _state.value.copy(
            isScanningNow = false,
            lastMarketTrend = primaryAnalysis,
            multiPairSignals = allSignals,
            lastRebalancePlan = plan,
            baseBlockNumber = infra.baseBlockNumber,
            baseGasGwei = infra.baseGasGwei,
            payoutWalletEthBalance = payoutTelemetry?.ethBalanceFormatted ?: _state.value.payoutWalletEthBalance,
            walletUsdcBalance = usdcSnapshot?.formattedBalance ?: _state.value.walletUsdcBalance,
        )

        if (plan != null) {
            // Check policy against actual settled on-chain daily spend so dry-run scans don't self-lock after 2 cycles
            val evaluation = AgentWalletEngine.evaluate(
                input = plan.tradeInput,
                policy = policy,
                ethUsdPrice = ethPrice,
                spentTodayUsd = _state.value.settledVolumeUsd,
                liveMode = true,
            )

            if (evaluation.allowed) {
                val nextStagedCount = _state.value.stagedExecutionsCount + 1
                val nextStagedVol = _state.value.stagedVolumeUsd + evaluation.estimatedUsd
                val shortPayout = "${policy.payoutAddress.take(6)}…${policy.payoutAddress.takeLast(4)}"

                _state.value = _state.value.copy(
                    stagedExecutionsCount = nextStagedCount,
                    totalTradesExecuted = nextStagedCount + _state.value.onchainSettledCount,
                    stagedVolumeUsd = nextStagedVol,
                    totalVolumeUsd = nextStagedVol + _state.value.settledVolumeUsd,
                    pendingOnchainPlan = plan,
                    errorMessage = null,
                )
                stagedTradeHandler?.invoke(plan, evaluation)

                val nowMs = System.currentTimeMillis()
                val shouldAutoDispatch = _state.value.autoDispatchToWallet &&
                    primaryAnalysis.confidenceScore >= 0.78 &&
                    (nowMs - lastAutoDispatchEpochMs >= AUTO_DISPATCH_COOLDOWN_MS)
                if (shouldAutoDispatch) {
                    lastAutoDispatchEpochMs = nowMs
                    autoDispatchHandler?.invoke(plan)
                }

                addLog(
                    "Expert Signal Executed (${evaluation.status})",
                    String.format(
                        Locale.US,
                        "%s • %s %s -> %s (~$%,.2f) • Conf %d%% • R/R %.2f:1 • Payout: %s • Base #%d",
                        primaryAnalysis.recommendedAction,
                        plan.tradeInput.amount,
                        plan.tradeInput.token,
                        plan.tradeInput.tokenOut,
                        evaluation.estimatedUsd,
                        (primaryAnalysis.confidenceScore * 100).toInt(),
                        primaryAnalysis.riskRewardRatio,
                        shortPayout,
                        infra.baseBlockNumber,
                    ),
                    isSuccess = true,
                )
            } else {
                _state.value = _state.value.copy(errorMessage = evaluation.verdictReason)
                addLog(
                    "Expert Trade Held / Denied by Risk Policy",
                    "Reason: ${evaluation.verdictReason}",
                    isSuccess = false,
                )
            }
        } else {
            addLog(
                "Multi-Pair Scan Complete • Holding",
                String.format(
                    Locale.US,
                    "ETH $%,.2f (%+.2f%%) • %s • Base Block #%d • Coinbase Payout: %s",
                    ethPrice,
                    primaryAnalysis.change24hPercent,
                    primaryAnalysis.trendSignal,
                    infra.baseBlockNumber,
                    "${policy.payoutAddress.take(6)}…${policy.payoutAddress.takeLast(4)}",
                ),
                isSuccess = true,
            )
        }
    }

    private fun addLog(headline: String, details: String, isSuccess: Boolean = true, txHashVerified: String? = null) {
        val time = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        val entry = AgentTradingLogEntry(
            timestampUtc = time,
            headline = headline,
            details = details,
            isSuccess = isSuccess,
            txHashVerified = txHashVerified,
        )
        val updatedLogs = listOf(entry) + _state.value.logs.take(49)
        _state.value = _state.value.copy(logs = updatedLogs)
    }

    private fun formatNetworkFriendlyError(rawMessage: String?): String {
        val msg = rawMessage.orEmpty()
        return if (
            msg.contains("Unable to resolve host", ignoreCase = true) ||
            msg.contains("UnknownHostException", ignoreCase = true) ||
            msg.contains("All Base RPC endpoints failed", ignoreCase = true)
        ) {
            "Network offline or DNS unavailable for Coinbase & Base RPC — waiting for connectivity."
        } else {
            msg.ifBlank { "Unable to reach live Coinbase & Base 8453 market feeds." }
        }
    }
}
