package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.AnikaSeedData
import com.example.nexus.AiAgentTestEvaluation
import com.example.nexus.AiExchangeTradePlan
import com.example.nexus.AiSynthesizedToolSpec
import com.example.nexus.CoinbaseControlCenterEngine
import com.example.nexus.GarciaExchangeAgentEngine
import com.example.nexus.GarciaExchangeAiClient
import com.example.nexus.GarciaExchangeTab
import com.example.nexus.GarciaExchangeUiState
import com.example.ui.screens.GarciaExchangeScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.CoinbaseCandlePoint
import com.example.wallet.CoinbaseInfrastructureClient
import com.example.wallet.CoinbaseInfrastructureSnapshot
import com.example.wallet.CoinbaseOrderBookSnapshot
import com.example.wallet.CoinbasePairQuote
import com.example.wallet.EthPriceQuote
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.LiveContractTokenTelemetry
import com.example.wallet.TokenCollateralCheckResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GarciaExchangeAgentRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var cbEngine: CoinbaseControlCenterEngine
    private lateinit var gxEngine: GarciaExchangeAgentEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val fakeCoinbaseClient = object : CoinbaseInfrastructureClient {
            override suspend fun fetchLiveInfrastructure(): Result<CoinbaseInfrastructureSnapshot> {
                val eth = CoinbasePairQuote("ETH-USD", "ETH", 3200.0, 3100.0, 3250.0, 3050.0, 12000.0, 3.22)
                return Result.success(
                    CoinbaseInfrastructureSnapshot(
                        ethQuote = eth,
                        btcSpotUsd = 96000.0,
                        solSpotUsd = 200.0,
                        baseBlockNumber = 25_000_000L,
                        baseGasGwei = 0.005,
                        fetchedAtUtc = "2026-12-08T00:00:00Z",
                        sources = listOf("api.coinbase.com/v2/prices"),
                    ),
                )
            }

            override suspend fun fetchPairQuote(pair: String): Result<CoinbasePairQuote> {
                val clean = pair.trim().uppercase()
                val price = when (clean) {
                    "ETH-USD", "ETH-USDC" -> 3200.0
                    "BTC-USD" -> 96000.0
                    "CBETH-USD" -> 3400.0
                    "USDC-USD" -> 1.0
                    else -> 25.0
                }
                return Result.success(CoinbasePairQuote(clean, clean.substringBefore("-"), price, change24hPercent = 2.0))
            }

            override suspend fun fetchOrderBook(pair: String): Result<CoinbaseOrderBookSnapshot> {
                return Result.success(
                    CoinbaseOrderBookSnapshot(
                        pair = pair,
                        bestBidUsd = 3199.5,
                        bestBidSize = 4.2,
                        bestAskUsd = 3200.5,
                        bestAskSize = 3.8,
                        spreadUsd = 1.0,
                        sequence = 123456L,
                        sourceEndpoint = "api.exchange.coinbase.com",
                    ),
                )
            }

            override suspend fun fetchCandles(pair: String, granularitySec: Int): Result<List<CoinbaseCandlePoint>> {
                return Result.success(
                    listOf(
                        CoinbaseCandlePoint(1700000000L, 3180.0, 3220.0, 3190.0, 3200.0, 420.5),
                    ),
                )
            }
        }

        val fakeBaseRpc = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(address: String, customRpcUrl: String?): Result<BaseAddressRpcTelemetry> {
                return Result.success(
                    BaseAddressRpcTelemetry(
                        address = address,
                        ethBalanceFormatted = "2.00 ETH",
                        ethBalanceDecimal = BigDecimal("2.00"),
                        txCount = 42,
                        eip7702DelegatedTo = null,
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
            }

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> {
                return Result.success(EthPriceQuote(3200.0, "10", 1700000000L, "Chainlink", "https://mainnet.base.org"))
            }

            override suspend fun verifyTokenCollateral(
                contractAddress: String,
                ownerAddress: String,
                tokenId: String,
                standard: String,
                customRpcUrl: String?,
            ): Result<TokenCollateralCheckResult> {
                return Result.success(
                    TokenCollateralCheckResult(
                        contractAddress = contractAddress,
                        ownerAddress = ownerAddress,
                        standard = standard,
                        tokenId = tokenId,
                        balanceRaw = "1000000",
                        isVerifiedHolder = true,
                        ownerOfTokenAddress = null,
                        contractHasBytecode = true,
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
            }

            override suspend fun fetchContractAndTokenLiveTelemetry(
                contractAddress: String,
                ownerAddress: String,
                standard: String,
                defaultDecimals: Int,
                isNative: Boolean,
                customRpcUrl: String?,
            ): Result<LiveContractTokenTelemetry> {
                val rawBal = when {
                    isNative -> "2000000000000000000"
                    defaultDecimals == 6 -> "500000000"
                    defaultDecimals == 8 -> "10000000"
                    else -> "1000000000000000000"
                }
                return Result.success(
                    LiveContractTokenTelemetry(
                        contractAddress = contractAddress,
                        ownerAddress = ownerAddress,
                        blockNumber = 25_000_555L,
                        hasBytecode = true,
                        bytecodeBytes = if (isNative) 0 else 4280,
                        balanceRaw = rawBal,
                        totalSupplyRaw = "1000000000000000000000000",
                        decimals = defaultDecimals,
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
            }

            override suspend fun verifyTransaction(txHash: String, customRpcUrl: String?): Result<BaseTxVerificationResult> {
                return Result.success(
                    BaseTxVerificationResult(
                        txHash = txHash,
                        isIndexed = true,
                        statusLabel = "CONFIRMED",
                        blockNumber = 25_000_600L,
                        fromAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                        toAddress = GarciaExchangeAgentEngine.UNISWAP_V3_SWAP_ROUTER_02,
                        valueEthFormatted = "0 ETH",
                        gasUsed = 128_000L,
                        baseScanUrl = "https://basescan.org/tx/$txHash",
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
            }
        }

        val fakeAiClient = object : GarciaExchangeAiClient {
            override suspend fun planTradingAction(
                agentName: String,
                agentPrompt: String,
                objective: String,
                liveAssetsSummary: String,
                marketOrderBookSummary: String,
                maxTradeUsd: Double,
            ): Result<AiExchangeTradePlan> {
                return Result.success(
                    AiExchangeTradePlan(
                        marketThesis = "ETH-USD tight $1 spread; stage bounded accumulation on Base SwapRouter02.",
                        recommendedPair = "USDC/WETH",
                        recommendedSide = "SWAP",
                        suggestedAmountUsd = 50.0,
                        slippageBps = 50,
                        executionSteps = listOf("Verify USDC balance", "Stage SwapRouter02 calldata", "Human wallet signature"),
                        riskVerdict = "Within $maxTradeUsd AgentKit cap; auto-stop armed.",
                        modelUsed = "gemini-4-hydrogen",
                    ),
                )
            }

            override suspend fun testAgentConfiguration(
                agentName: String,
                role: String,
                systemPrompt: String,
                assignedSkills: String,
                testScenario: String,
            ): Result<AiAgentTestEvaluation> {
                return Result.success(
                    AiAgentTestEvaluation(
                        passed = true,
                        diagnosticSummary = "All Base 8453 & AgentKit safety assertions passed.",
                        verifiedCapabilities = listOf("Base RPC", "SwapRouter02", "Auto-Stop"),
                        recommendedGuardrailNote = "Enforce $250/tx limit.",
                        modelUsed = "gemini-4-hydrogen",
                    ),
                )
            }

            override suspend fun synthesizeApplicationTool(
                prompt: String,
                category: String,
                creatorAgentName: String,
                connectedCapabilitiesSummary: String,
            ): Result<AiSynthesizedToolSpec> {
                return Result.success(
                    AiSynthesizedToolSpec(
                        title = "ANIKA Spread Sentinel",
                        category = category,
                        specSummary = "Monitors ANIKA/WETH Base liquidity and Coinbase spreads.",
                        actionInstruction = "Query Coinbase spot + Base RPC",
                        generatedImplementation = "GarciaExchangeAgentEngine.syncAllLiveBaseAssets",
                        verificationTestSummary = "Passed preflight against Base Mainnet 8453 schema.",
                        modelUsed = "gemini-4-hydrogen",
                    ),
                )
            }
        }

        cbEngine = CoinbaseControlCenterEngine(
            dao = db.coinbaseControlDao(),
            coinbaseClient = fakeCoinbaseClient,
            baseRpcClient = fakeBaseRpc,
        )
        gxEngine = GarciaExchangeAgentEngine(
            dao = db.garciaExchangeDao(),
            coinbaseControlDao = db.coinbaseControlDao(),
            nexusToolboxDao = db.nexusToolboxDao(),
            baseRpcClient = fakeBaseRpc,
            coinbaseClient = fakeCoinbaseClient,
            aiClient = fakeAiClient,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun syncAllLiveBaseAssets_populatesAllTokensAndContractsWithZeroDraftsAndLiveUsd() = runBlocking {
        cbEngine.ensureSeeded()
        gxEngine.ensureSeeded()

        val result = gxEngine.syncAllLiveBaseAssets(selectedPair = "ETH-USD")
        assertTrue(result.isSuccess)
        val (assets, book, candles) = result.getOrThrow()

        assertNotNull(book)
        assertEquals(1, candles.size)
        // Verify zero DRAFT statuses and every tradable Base token is present with contract address
        assertTrue(assets.none { it.deploymentStatus.contains("DRAFT", ignoreCase = true) })
        val symbols = assets.map { it.symbol }.toSet()
        listOf("ETH", "ANIKA", "USDC", "WETH", "cbBTC", "cbETH", "USDbC", "ELAMBO").forEach { sym ->
            assertTrue("Missing Base token $sym", symbols.contains(sym))
        }
        val anikaAsset = assets.first { it.symbol == "ANIKA" }
        assertEquals(AnikaSeedData.ANIKA_TOKEN_ADDRESS.lowercase(), anikaAsset.contractAddress.lowercase())
        assertEquals("LIVE_DEPLOYED", anikaAsset.deploymentStatus)
        assertTrue(anikaAsset.unitPriceUsd > 0.0)
        assertTrue(assets.sumOf { it.holdingValueUsd } > 0.0)
    }

    @Test
    fun swapLifecycle_enforcesAgentKitCap_autoStopDrawdown_editCancel_andBaseVerify() = runBlocking {
        cbEngine.ensureSeeded()
        gxEngine.ensureSeeded()
        gxEngine.syncAllLiveBaseAssets()

        // 1. Policy block above $250
        val blockedCap = gxEngine.stageBaseSwapOrOrder("USDC", "WETH", "500.0", 50, 0.0)
        assertTrue(blockedCap.isFailure)

        // 2. Valid staged swap + edit + verify + cancel
        val staged = gxEngine.stageBaseSwapOrOrder("USDC", "WETH", "50.0", 50, 0.0).getOrThrow()
        assertEquals("STAGED_HUMAN_APPROVAL", staged.status)
        assertTrue(staged.calldataHex.startsWith(GarciaExchangeAgentEngine.EXACT_INPUT_SINGLE_SELECTOR))

        val edited = gxEngine.editExecutionRecord(staged.id, "40.0", 75).getOrThrow()
        assertEquals("ORDER_EDIT", edited.orderOrSwapType)
        assertEquals(75, edited.slippageBps)

        val verified = gxEngine.verifySwapTxOnBase(staged.id, "0x" + "a".repeat(64)).getOrThrow()
        assertEquals("CONFIRMED", verified.statusLabel)

        val stagedToCancel = gxEngine.stageBaseSwapOrOrder("USDC", "WETH", "20.0", 50, 0.0).getOrThrow()
        val cancelled = gxEngine.cancelExecutionRecord(stagedToCancel.id).getOrThrow()
        assertEquals("CANCELLED", cancelled.status)

        // 3. Auto-stop drawdown circuit breaker
        val stopTripped = gxEngine.stageBaseSwapOrOrder("USDC", "WETH", "25.0", 50, estimatedDrawdownPct = 6.0)
        assertTrue(stopTripped.isFailure)
        val alphaAfterTrip = gxEngine.agentsFlow.first().first { it.id == "agent-trading-alpha" }
        assertTrue(alphaAfterTrip.isKillSwitchTripped)
        assertEquals("STOP_LOSS_TRIPPED", alphaAfterTrip.status)

        // Reset auto-stop
        val resetAgent = gxEngine.toggleAgentAutoStopReset("agent-trading-alpha").getOrThrow()
        assertFalse(resetAgent.isKillSwitchTripped)
        assertEquals("LIVE", resetAgent.status)
    }

    @Test
    fun skillsRegistry_agentDevCenter_commsNetwork_andAppBuilderWorkEndToEnd() = runBlocking {
        cbEngine.ensureSeeded()
        gxEngine.ensureSeeded()

        val skillRes = gxEngine.executeSkill("coinbase-cdp-onchain-developer", AnikaSeedData.ANIKA_TOKEN_ADDRESS).getOrThrow()
        assertTrue(skillRes.executionCount >= 2)
        assertTrue(skillRes.lastOutputSummary.contains("Verified", ignoreCase = true))

        val (newAgent, eval) = gxEngine.createAndTestAgent(
            name = "Base Arbitrage Sentinel",
            role = "Liquidity Monitor",
            systemPrompt = "Check BaseSwap & Coinbase quotes.",
            assignedSkillsCsv = "coinbase-agent-trading",
            maxTradeUsd = 200.0,
            autoStopDrawdownPct = 3.0,
        ).getOrThrow()
        assertEquals("LIVE", newAgent.status)
        assertTrue(eval?.passed == true)

        val built = gxEngine.buildAndTestAppTool(
            prompt = "Build ANIKA/WETH spread sentinel",
            category = "TRADING_INTEL",
            publishImmediately = true,
        ).getOrThrow()
        assertEquals("PASSED", built.testStatus)
        assertTrue(built.isPublishedToLauncher)

        val ran = gxEngine.runBuiltTool(built.id).getOrThrow()
        assertEquals(1, ran.runCount)

        val comms = gxEngine.agentCommsFlow.first()
        assertTrue(comms.any { it.topic.contains("SKILL_EXECUTED") })
        assertTrue(comms.any { it.topic == "AGENT_DEPLOYED" })
        assertTrue(comms.any { it.topic == "APP_TOOL_BUILT" })
        assertTrue(comms.all { it.verificationHash.startsWith("0x") })
    }

    @Test
    fun garciaExchangeScreen_rendersAllFourConnectedTabs() {
        runBlocking {
            cbEngine.ensureSeeded()
            gxEngine.ensureSeeded()
            gxEngine.syncAllLiveBaseAssets()
        }
        val initialAssets = runBlocking { db.garciaExchangeDao().getLiveBaseAssetsOnce() }
        val initialAgents = runBlocking { db.garciaExchangeDao().getExchangeAgentsOnce() }
        val initialSkills = runBlocking { db.garciaExchangeDao().getExchangeSkillsOnce() }
        val initialComms = runBlocking { db.garciaExchangeDao().getAgentCommsOnce() }
        val initialTools = runBlocking { db.garciaExchangeDao().getBuiltToolsOnce() }

        var activeTab by mutableStateOf(GarciaExchangeTab.LIVE_ASSETS_SWAP)

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                GarciaExchangeScreen(
                    state = GarciaExchangeUiState(
                        activeTab = activeTab,
                        liveAssets = initialAssets,
                        agents = initialAgents,
                        skills = initialSkills,
                        agentComms = initialComms,
                        builtTools = initialTools,
                        selectedMarketPair = "ETH-USD",
                        baseBlockNumber = 25_000_555L,
                    ),
                    onSelectTab = { activeTab = it },
                    onSelectMarketPair = {},
                    onSyncLiveAssets = {},
                    onRunTradingAgent = { _, _ -> },
                    onStageBaseSwap = { _, _, _, _, _ -> },
                    onEditOrder = { _, _, _ -> },
                    onCancelOrder = {},
                    onSignSwapInWallet = {},
                    onVerifySwapOnBase = { _, _ -> },
                    onToggleAutoStop = {},
                    onCreateAndTestAgent = { _, _, _, _, _, _ -> },
                    onTestAgent = {},
                    onExecuteSkill = { _, _ -> },
                    onSendAgentComms = { _, _, _, _ -> },
                    onBuildAppTool = { _, _, _ -> },
                    onToggleToolPublished = {},
                    onRunBuiltTool = {},
                    onConnectWallet = {},
                    onOpenCoinbaseControl = {},
                    onOpenNexusToolbox = {},
                    onCopyText = { _, _ -> },
                    onOpenUrl = {},
                    onDismissMessages = {},
                )
            }
        }

        composeRule.onNodeWithTag("garcia_exchange_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("gx_tab_trading_agent_exec").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gx_trading_agent_card").assertIsDisplayed()

        composeRule.onNodeWithTag("gx_tab_agent_dev_skills").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gx_agent_dev_center_card").assertIsDisplayed()

        composeRule.onNodeWithTag("gx_tab_cdp_tools_app_builder").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gx_25_tools_matrix_card").assertIsDisplayed()
        composeRule.onNodeWithText("COINBASE 25-TOOL CAPABILITY MATRIX").assertIsDisplayed()
    }
}
