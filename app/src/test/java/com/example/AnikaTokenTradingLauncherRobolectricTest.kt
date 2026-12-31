package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import com.example.ui.AnikaApp
import com.example.ui.AnikaViewModel
import com.example.ui.screens.AgentTradingScreen
import com.example.ui.screens.AppLauncherHubScreen
import com.example.wallet.AgentTradingBackgroundService
import com.example.wallet.AgentTradingServiceState
import com.example.wallet.AgentWalletPolicy
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseMeshTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.CoinbaseInfrastructureClient
import com.example.wallet.CoinbaseInfrastructureSnapshot
import com.example.wallet.CoinbasePairQuote
import com.example.wallet.ContractVerificationSnapshot
import com.example.wallet.EthPriceQuote
import com.example.wallet.EtherscanAndMeshClient
import com.example.wallet.EtherscanTxSummary
import com.example.wallet.ExpertTraderStrategyMode
import com.example.wallet.IntegratedTokenSpec
import com.example.wallet.LeonardContractSpec
import com.example.wallet.TokenBalanceSnapshot
import com.example.wallet.TradingLoopSpeed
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
@Config(sdk = [36])
class AnikaTokenTradingLauncherRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private var viewModelStore: androidx.lifecycle.ViewModelStore? = null

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        repository = AnikaRepository(
            dao = database.creatorLinkDao(),
            ledgerDao = database.ledgerAuditDao(),
            verifiedAssetDao = database.verifiedAssetDao(),
            recipeDeedDao = database.recipeDeedDao(),
            ownershipAttestationDao = database.ownershipAttestationDao(),
            ethPriceAlertDao = database.ethPriceAlertDao(),
            agentTradeProposalDao = database.agentTradeProposalDao(),
            rpcNodePingDao = database.rpcNodePingDao(),
            dataRevenueDisclosureDao = database.dataRevenueDisclosureDao(),
            onchainDeploymentDao = database.onchainDeploymentDao(),
        )
    }

    @After
    fun teardown() {
        viewModelStore?.clear()
        viewModelStore = null
        database.close()
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `hub launcher exposes start trading tokens cta and navigates to agent trading desk`() {
        var started = false
        composeRule.setContent {
            AppLauncherHubScreen(
                is247AgentActive = false,
                onStartTokenTrading = { started = true },
                onLaunchApp = {},
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_token_trading_card").assertIsDisplayed()
        composeRule.onNodeWithText("Start Trading Tokens").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_start_token_trading_button").performClick()

        assertTrue(started)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `clicking start trading tokens in anika app arms 24_7 trading loop and opens agent trading screen`() {
        val store = androidx.lifecycle.ViewModelStore().also { viewModelStore = it }
        val viewModel = androidx.lifecycle.ViewModelProvider(
            store,
            AnikaViewModel.Factory(repository = repository),
        )[AnikaViewModel::class.java]

        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_list").performScrollToNode(hasTestTag("hub_quick_apps"))
        composeRule.onNodeWithTag("hub_quick_apps").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_start_token_trading_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertTrue(viewModel.agentTradingState.value.isRunning)
        assertTrue(viewModel.agentTradingState.value.is247ScheduleArmed)
        assertEquals(TradingLoopSpeed.TURBO_1S, viewModel.agentTradingState.value.loopSpeed)
        assertEquals(ExpertTraderStrategyMode.USD_CONVERSION_TURBO, viewModel.agentTradingState.value.strategyMode)
        composeRule.onNodeWithTag("agent_trading_screen").assertIsDisplayed()
        viewModel.stopAgentTradingService(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun `zero api secret fields are generated on BuildConfig`() {
        val fieldNames = BuildConfig::class.java.fields.map { it.name }.toSet()
        listOf(
            "ETHERSCAN_API_KEY",
            "CDP_API_KEY_NAME",
            "CDP_API_KEY_SECRET",
            "WA_DOL_SUBSCRIBER_ID",
            "GA_GSCCCA_ACCOUNT_ID",
            "ANIKA_BANK_API_KEY",
            "ANIKA_PAYMENT_API_KEY",
            "ANIKA_CAPITAL_API_KEY",
        ).forEach { removedSecret ->
            assertFalse("Removed secret $removedSecret should not be in BuildConfig", fieldNames.contains(removedSecret))
        }
    }

    @Test
    fun `turbo usd trading defaults to 1s speed and stages token to usdc swaps without api keys`() = runBlocking {
        val fakeCoinbase = object : CoinbaseInfrastructureClient {
            override suspend fun fetchLiveInfrastructure(): Result<CoinbaseInfrastructureSnapshot> =
                Result.success(
                    CoinbaseInfrastructureSnapshot(
                        ethQuote = CoinbasePairQuote(
                            pair = "ETH-USD",
                            baseSymbol = "ETH",
                            spotUsd = 2500.0,
                            open24hUsd = 2460.0,
                            high24hUsd = 2550.0,
                            low24hUsd = 2440.0,
                            volume24hBase = 50_000.0,
                            change24hPercent = 1.6,
                        ),
                        btcSpotUsd = 91_000.0,
                        solSpotUsd = 195.0,
                        baseBlockNumber = 28_000_000L,
                        baseGasGwei = 0.005,
                        fetchedAtUtc = "12:00:00",
                        sources = listOf("api.coinbase.com", "https://mainnet.base.org"),
                    ),
                )
        }
        val fakeBaseRpc = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(address: String, customRpcUrl: String?) = Result.success(
                BaseAddressRpcTelemetry(
                    address = address,
                    ethBalanceFormatted = "0.5 ETH",
                    ethBalanceDecimal = BigDecimal("0.5"),
                    txCount = 1,
                    eip7702DelegatedTo = null,
                    rpcEndpoint = "https://mainnet.base.org",
                ),
            )

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?) = Result.success(
                EthPriceQuote(
                    priceUsd = 2500.0,
                    roundId = "1",
                    updatedAtEpochSec = 1_760_000_000L,
                    sourceLabel = "Public Base Feed",
                    rpcEndpoint = "https://mainnet.base.org",
                ),
            )
        }
        val fakeEtherscan = object : EtherscanAndMeshClient {
            override suspend fun fetchMeshTelemetry(
                nodeId: String,
                customRpcUrl: String?,
                etherscanApiKey: String?,
            ): Result<BaseMeshTelemetry> = Result.success(BaseMeshTelemetry(nodeId = nodeId, isLiveSynced = true))

            override suspend fun fetchTokenBalancesAndContracts(
                ownerAddress: String,
                tokens: List<IntegratedTokenSpec>,
                contracts: List<LeonardContractSpec>,
                customRpcUrl: String?,
            ): Result<Pair<List<TokenBalanceSnapshot>, List<ContractVerificationSnapshot>>> =
                Result.success(emptyList<TokenBalanceSnapshot>() to emptyList())

            override suspend fun fetchEtherscanV2TxHistory(
                address: String,
                etherscanApiKey: String,
                limit: Int,
            ): Result<List<EtherscanTxSummary>> = Result.success(emptyList())

            override suspend fun fetchEtherscanV2ContractAbi(
                contractAddress: String,
                etherscanApiKey: String,
            ): Result<String> = Result.success("[]")
        }

        val service = AgentTradingBackgroundService(
            coinbaseClient = fakeCoinbase,
            baseRpcClient = fakeBaseRpc,
            etherscanClient = fakeEtherscan,
        )

        assertEquals(TradingLoopSpeed.TURBO_1S, service.state.value.loopSpeed)
        assertEquals(1_000L, service.state.value.loopSpeed.intervalMs)
        assertEquals(ExpertTraderStrategyMode.USD_CONVERSION_TURBO, service.state.value.strategyMode)

        service.updateLoopSpeed(TradingLoopSpeed.FAST_3S)
        assertEquals(TradingLoopSpeed.FAST_3S, service.state.value.loopSpeed)
        service.updateLoopSpeed(TradingLoopSpeed.TURBO_1S)

        val result = service.executeInstantTokenToUsdTrade(
            tokenSymbol = "WETH",
            usdAmount = 250.0,
            basePolicy = AgentWalletPolicy(),
        )
        assertNotNull(result)
        val (plan, evaluation) = result!!
        assertEquals("WETH", plan.tradeInput.token)
        assertEquals("USDC", plan.tradeInput.tokenOut)
        assertTrue(evaluation.allowed)
        assertEquals(1, service.state.value.stagedExecutionsCount)
        assertEquals(250.0, service.state.value.stagedVolumeUsd, 0.01)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `agent trading screen turbo usd card dispatches speed and instant token to usd actions`() {
        var selectedSpeed: TradingLoopSpeed? = null
        var tradedToken: String? = null
        var tradedUsd: Double? = null

        composeRule.setContent {
            AgentTradingScreen(
                serviceState = AgentTradingServiceState(),
                linkedWalletAddress = null,
                onConnectWalletAndStart247 = {},
                onStartService = {},
                onStopService = {},
                onRunScanNow = {},
                onToggleAutoDispatch = {},
                onSelectVolumeTier = {},
                onSelectStrategyMode = {},
                onSetPayoutAddress = {},
                onUseCoinbaseProfilePayout = {},
                onOpenCoinbaseProfile = {},
                onConnectOrSyncCoinbasePayout = {},
                onExecuteViaCoinbaseWallet = {},
                onSelectLoopSpeed = { selectedSpeed = it },
                onTradeTokenForUsdNow = { token, usd ->
                    tradedToken = token
                    tradedUsd = usd
                },
            )
        }

        composeRule.onNodeWithTag("agent_trading_screen")
            .performScrollToNode(hasTestTag("turbo_usd_trading_card"))
        composeRule.onNodeWithTag("turbo_usd_trading_card").assertIsDisplayed()
        composeRule.onNodeWithTag("loop_speed_FAST_3S").performClick()
        assertEquals(TradingLoopSpeed.FAST_3S, selectedSpeed)

        composeRule.onNodeWithTag("usd_sell_token_WETH").performClick()
        composeRule.onNodeWithTag("usd_sell_amt_250").performClick()
        composeRule.onNodeWithTag("instant_trade_for_usd_btn").performClick()

        assertEquals("WETH", tradedToken)
        assertEquals(250.0, tradedUsd ?: 0.0, 0.01)
    }

    @Test
    fun `expanded trade wallet allows all 8 Base tokens and places all 8 on market`() = runBlocking {
        val fakeCoinbase = object : CoinbaseInfrastructureClient {
            override suspend fun fetchLiveInfrastructure(): Result<CoinbaseInfrastructureSnapshot> =
                Result.success(
                    CoinbaseInfrastructureSnapshot(
                        ethQuote = CoinbasePairQuote(
                            pair = "ETH-USD",
                            baseSymbol = "ETH",
                            spotUsd = 2600.0,
                            open24hUsd = 2500.0,
                            high24hUsd = 2650.0,
                            low24hUsd = 2480.0,
                            volume24hBase = 40_000.0,
                            change24hPercent = 2.0,
                        ),
                        btcSpotUsd = 92_000.0,
                        solSpotUsd = 195.0,
                        baseBlockNumber = 29_000_000L,
                        baseGasGwei = 0.004,
                        fetchedAtUtc = "12:05:00",
                        sources = listOf("api.coinbase.com", "https://mainnet.base.org"),
                    ),
                )
        }
        val service = AgentTradingBackgroundService(coinbaseClient = fakeCoinbase)
        val policy = AgentWalletPolicy().withVolumeTier(com.example.wallet.AgentVolumeTier.MARKET_MAKER_PRO)

        assertTrue(policy.allowedTokens.containsAll(setOf("ETH", "WETH", "USDC", "USDBC", "CBETH", "CBBTC", "\$ANIKA", "ELAMBO")))
        assertEquals(50_000.0, policy.maxTradeUsd, 0.01)

        val placements = service.placeAllTokensOnMarket(policy)
        assertEquals(8, placements.size)
        val symbols = placements.map { it.symbol }.toSet()
        assertEquals(setOf("ETH", "ANIKA", "USDC", "WETH", "cbBTC", "cbETH", "USDbC", "ELAMBO"), symbols)

        val cbBtcPlacement = placements.first { it.symbol == "cbBTC" }
        assertEquals("cbBTC-USDC", cbBtcPlacement.quotePair)
        assertEquals(92_000.0, cbBtcPlacement.spotUsd, 0.01)

        val elamboPlacement = placements.first { it.symbol == "ELAMBO" }
        assertEquals("ELAMBO-USDC", elamboPlacement.quotePair)
        assertEquals(25_000.0, elamboPlacement.spotUsd, 0.01)

        assertEquals(8, service.state.value.marketPlacements.size)
        assertEquals(8, service.state.value.stagedExecutionsCount)
        assertEquals(2_000.0, service.state.value.stagedVolumeUsd, 5.0)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `agent trading screen expanded wallet market card triggers place all tokens and sign swap`() = runBlocking {
        val service = AgentTradingBackgroundService()
        val placements = service.placeAllTokensOnMarket(AgentWalletPolicy())
        var placeAllClicked = false
        var signedSymbol: String? = null

        composeRule.setContent {
            AgentTradingScreen(
                serviceState = service.state.value.copy(marketPlacements = placements),
                linkedWalletAddress = null,
                onConnectWalletAndStart247 = {},
                onStartService = {},
                onStopService = {},
                onRunScanNow = {},
                onToggleAutoDispatch = {},
                onSelectVolumeTier = {},
                onSelectStrategyMode = {},
                onSetPayoutAddress = {},
                onUseCoinbaseProfilePayout = {},
                onOpenCoinbaseProfile = {},
                onConnectOrSyncCoinbasePayout = {},
                onExecuteViaCoinbaseWallet = { signedSymbol = it.tradeInput.token },
                onPlaceAllTokensOnMarket = { placeAllClicked = true },
            )
        }

        composeRule.onNodeWithTag("agent_trading_screen")
            .performScrollToNode(hasTestTag("expanded_trade_wallet_market_card"))
        composeRule.onNodeWithTag("expanded_trade_wallet_market_card").assertIsDisplayed()
        composeRule.onNodeWithTag("place_all_tokens_market_btn").performClick()
        assertTrue(placeAllClicked)

        composeRule.onNodeWithTag("market_placement_row_cbBTC").assertIsDisplayed()
        composeRule.onNodeWithTag("sign_market_placement_cbBTC").performClick()
        assertEquals("CBBTC", signedSymbol)
    }
}
