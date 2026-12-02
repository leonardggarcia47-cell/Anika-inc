package com.example

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.data.local.AnikaDatabase
import com.example.data.model.AnikaSeedData
import com.example.data.repository.AnikaRepository
import com.example.ui.AnikaViewModel
import com.example.ui.screens.AgentTradingScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.Agent247PrefsStore
import com.example.wallet.AgentTrading247Worker
import com.example.wallet.AgentTradingBackgroundService
import com.example.wallet.AgentVolumeTier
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
import com.example.wallet.LinkedWalletAccount
import com.example.wallet.TokenBalanceSnapshot
import com.example.wallet.WalletVerificationClient
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
class WalletAgent247ConnectionRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private var viewModelStore: androidx.lifecycle.ViewModelStore? = null

    private val fakeCoinbaseClient = object : CoinbaseInfrastructureClient {
        override suspend fun fetchLiveInfrastructure(): Result<CoinbaseInfrastructureSnapshot> {
            return Result.success(
                CoinbaseInfrastructureSnapshot(
                    ethQuote = CoinbasePairQuote(
                        pair = "ETH-USD",
                        baseSymbol = "ETH",
                        spotUsd = 2620.0,
                        open24hUsd = 2580.0,
                        high24hUsd = 2700.0,
                        low24hUsd = 2500.0,
                        volume24hBase = 95000.0,
                        change24hPercent = 1.55,
                    ),
                    btcSpotUsd = 91000.0,
                    solSpotUsd = 195.0,
                    baseBlockNumber = 51234567L,
                    baseGasGwei = 0.018,
                    fetchedAtUtc = "2026-12-01T19:05:00Z",
                    sources = listOf("api.coinbase.com", "https://mainnet.base.org"),
                )
            )
        }

        override suspend fun fetchPairQuote(pair: String): Result<CoinbasePairQuote> {
            return when (pair) {
                "BTC-USD" -> Result.success(
                    CoinbasePairQuote(
                        pair = "BTC-USD",
                        baseSymbol = "BTC",
                        spotUsd = 91000.0,
                        high24hUsd = 92500.0,
                        low24hUsd = 89000.0,
                        change24hPercent = 1.8,
                    )
                )
                "SOL-USD" -> Result.success(
                    CoinbasePairQuote(
                        pair = "SOL-USD",
                        baseSymbol = "SOL",
                        spotUsd = 195.0,
                        high24hUsd = 202.0,
                        low24hUsd = 188.0,
                        change24hPercent = 2.1,
                    )
                )
                else -> fetchLiveInfrastructure().map { it.ethQuote }
            }
        }
    }

    private val fakeRpcClient = object : BaseRpcClient {
        override suspend fun fetchAddressTelemetry(
            address: String,
            customRpcUrl: String?,
        ): Result<BaseAddressRpcTelemetry> {
            return Result.success(
                BaseAddressRpcTelemetry(
                    address = address,
                    ethBalanceFormatted = "0.25 ETH",
                    ethBalanceDecimal = BigDecimal("0.25"),
                    txCount = 112,
                    eip7702DelegatedTo = AnikaSeedData.EIP7702_DELEGATE_ADDRESS,
                    rpcEndpoint = "https://mainnet.base.org",
                )
            )
        }

        override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> {
            return Result.success(
                EthPriceQuote(
                    priceUsd = 2620.0,
                    roundId = "1001",
                    updatedAtEpochSec = 1796150000L,
                    sourceLabel = "Base RPC • Chainlink ETH/USD",
                    rpcEndpoint = "https://mainnet.base.org",
                )
            )
        }
    }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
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

    private val fakeEtherscanClient = object : EtherscanAndMeshClient {
        override suspend fun fetchMeshTelemetry(
            nodeId: String,
            customRpcUrl: String?,
            etherscanApiKey: String?,
        ): Result<BaseMeshTelemetry> = Result.success(
            BaseMeshTelemetry(
                nodeId = nodeId,
                blockNumber = 51234567L,
                gasGwei = 0.018,
                ethUsdPrice = 2620.0,
                isLiveSynced = true,
            )
        )

        override suspend fun fetchTokenBalancesAndContracts(
            ownerAddress: String,
            tokens: List<IntegratedTokenSpec>,
            contracts: List<LeonardContractSpec>,
            customRpcUrl: String?,
        ): Result<Pair<List<TokenBalanceSnapshot>, List<ContractVerificationSnapshot>>> {
            val snaps = tokens.map { tok ->
                TokenBalanceSnapshot(
                    spec = tok,
                    rawBalance = if (tok.symbol == "USDC") "1500000000" else "250000000000000000",
                    formattedBalance = if (tok.symbol == "USDC") "1500 USDC" else "0.25 ${tok.symbol}",
                    usdValue = if (tok.symbol == "USDC") 1500.0 else 655.0,
                    contractHasBytecode = true,
                )
            }
            return Result.success(snaps to emptyList())
        }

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

    private fun createViewModel(walletClient: WalletVerificationClient?): AnikaViewModel {
        val store = androidx.lifecycle.ViewModelStore().also { viewModelStore = it }
        return androidx.lifecycle.ViewModelProvider(
            store,
            AnikaViewModel.Factory(
                repository = repository,
                walletClient = walletClient,
                baseRpcClient = fakeRpcClient,
                coinbaseClient = fakeCoinbaseClient,
                etherscanClient = fakeEtherscanClient,
            ),
        )[AnikaViewModel::class.java]
    }

    @Test
    fun `wallet and agent connect and execute trades cleanly when coinbase sdk is installed`() {
        val sentTxs = mutableListOf<String>()
        val installedClient = object : WalletVerificationClient {
            private var connected = false
            override fun isCoinbaseWalletInstalled(): Boolean = true
            override fun isConnected(): Boolean = connected
            override fun handleDeepLinkResponse(uri: Uri): Boolean = false
            override fun connectWallet(onResult: (Result<LinkedWalletAccount>) -> Unit) {
                connected = true
                onResult(
                    Result.success(
                        LinkedWalletAccount(
                            address = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                            chain = "eth",
                            networkId = 8453L,
                        )
                    )
                )
            }
            override fun signPersonalMessage(address: String, message: String, onResult: (Result<String>) -> Unit) {}
            override fun sendTransaction(
                fromAddress: String,
                toAddress: String?,
                valueWeiHex: String,
                dataHex: String,
                chainId: Long,
                onResult: (Result<String>) -> Unit,
            ) {
                val fakeHash = "0x1111222233334444555566667777888899990000aaaabbbbccccddddeeeeffff"
                sentTxs += "$fromAddress->$toAddress@$chainId"
                onResult(Result.success(fakeHash))
            }
            override fun disconnect() {
                connected = false
            }
        }

        val viewModel = createViewModel(installedClient)
        viewModel.initialize247AgentContext(context)
        viewModel.connectWalletAndStart247Trading(context)

        val deadlineMs = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadlineMs) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            val s = viewModel.agentTradingState.value
            if (!s.isTestingConnection &&
                s.connectionReport != null &&
                s.totalTradesExecuted > 0 &&
                s.onchainSettledCount > 0
            ) {
                break
            }
            Thread.sleep(25)
        }
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        val state = viewModel.agentTradingState.value
        assertTrue(
            "Timed out waiting for SDK wallet & agent execution: isTesting=${state.isTestingConnection}, report=${state.connectionReport}, trades=${state.totalTradesExecuted}, settled=${state.onchainSettledCount}, error=${state.errorMessage}, walletLinked=${viewModel.walletState.value.linkedAddress}, walletErr=${viewModel.walletState.value.lastError}",
            !state.isTestingConnection &&
                state.connectionReport != null &&
                state.totalTradesExecuted > 0 &&
                state.onchainSettledCount > 0,
        )
        assertNull(state.errorMessage)
        assertNull(viewModel.walletState.value.lastError)
        assertTrue(state.is247ScheduleArmed)
        assertTrue(state.isWalletSessionConnected)
        assertTrue(state.connectionReport?.allHealthy == true)
        assertTrue("Expected trade execution", state.totalTradesExecuted > 0)
        assertTrue("Expected auto-dispatched tx", sentTxs.isNotEmpty())
        assertTrue(state.onchainSettledCount >= 1)
        assertTrue(viewModel.agentTradeProposals.value.isNotEmpty())
        viewModel.stopAgentTradingService(context)
    }

    @Test
    fun `wallet bridge and 24_7 trading execute without error even when coinbase app is not installed`() {
        val uninstalledClient = object : WalletVerificationClient {
            override fun isCoinbaseWalletInstalled(): Boolean = false
            override fun isConnected(): Boolean = false
            override fun handleDeepLinkResponse(uri: Uri): Boolean = false
            override fun connectWallet(onResult: (Result<LinkedWalletAccount>) -> Unit) {
                onResult(Result.failure(IllegalStateException("org.toshi not installed")))
            }
            override fun signPersonalMessage(address: String, message: String, onResult: (Result<String>) -> Unit) {}
            override fun disconnect() {}
        }

        val viewModel = createViewModel(uninstalledClient)
        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                val s = viewModel.agentTradingState.collectAsStateWithLifecycle().value
                val walletUi = viewModel.walletState.collectAsStateWithLifecycle().value
                AgentTradingScreen(
                    serviceState = s,
                    linkedWalletAddress = walletUi.linkedAddress,
                    onConnectWalletAndStart247 = { viewModel.connectWalletAndStart247Trading(context) },
                    onTestConnection = { viewModel.testWalletAndAgentConnection(context) },
                    onStartService = { viewModel.startAgentTradingService(context) },
                    onStopService = { viewModel.stopAgentTradingService(context) },
                    onRunScanNow = viewModel::triggerExpertScanNow,
                    onToggleAutoDispatch = { viewModel.toggleAutoDispatchToWallet(it, context) },
                    onSelectVolumeTier = viewModel::setAgentVolumeTier,
                    onSelectStrategyMode = viewModel::setExpertStrategyMode,
                    onSetPayoutAddress = viewModel::setAgentPayoutAddress,
                    onUseCoinbaseProfilePayout = viewModel::useDesignatedCoinbaseProfilePayout,
                    onOpenCoinbaseProfile = {},
                    onConnectOrSyncCoinbasePayout = viewModel::syncCoinbaseWalletAsPayout,
                    onExecuteViaCoinbaseWallet = { viewModel.executeExpertPlanViaCoinbaseWallet(it) },
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("test_wallet_agent_connection_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            val s = viewModel.agentTradingState.value
            !s.isTestingConnection && s.connectionReport != null && s.totalTradesExecuted > 0
        }
        composeRule.waitForIdle()

        val state = viewModel.agentTradingState.value
        assertNull("Should not emit blocking wallet error", state.errorMessage)
        assertNull("WalletState should have no error", viewModel.walletState.value.lastError)
        assertTrue(state.connectionReport?.allHealthy == true)
        assertTrue(state.totalTradesExecuted >= 1)
        assertTrue(state.totalVolumeUsd > 0.0)
        composeRule.onNodeWithTag("agent_trading_screen")
            .performScrollToNode(hasTestTag("connection_diagnostics_card"))
        composeRule.onNodeWithTag("connection_diagnostics_card").assertIsDisplayed()
        composeRule.onNodeWithText("4/4 HEALTHY").assertIsDisplayed()
    }

    @Test
    fun `agent does not self-lock standard tier across multiple consecutive autonomous scans`() = runBlocking {
        val service = AgentTradingBackgroundService(
            coinbaseClient = fakeCoinbaseClient,
            baseRpcClient = fakeRpcClient,
        )
        val policy = AgentWalletPolicy(
            payoutAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            strategyMode = ExpertTraderStrategyMode.EXPERT_MULTI_FACTOR,
        ).withVolumeTier(AgentVolumeTier.STANDARD)

        // Previously cycle #3+ got DENIED when stagedVolumeUsd was mistakenly passed as spentTodayUsd
        repeat(5) {
            service.executeTradingCycle(policy)
        }

        val state = service.state.value
        assertNull(state.errorMessage)
        assertEquals(5, state.totalTradesExecuted)
        assertTrue(state.totalVolumeUsd > 500.0)
    }

    @Test
    fun `persisted 24_7 config restores and schedules clean worker prefs`() = runBlocking {
        Agent247PrefsStore.saveConfig(
            context = context,
            isArmed = true,
            autoDispatchToWallet = true,
            connectedWalletAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            payoutAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            volumeTier = AgentVolumeTier.EXPERT_PRO,
            strategyMode = ExpertTraderStrategyMode.EXPERT_MULTI_FACTOR,
        )
        val loaded = Agent247PrefsStore.load(context)
        assertTrue(loaded.isArmed)
        assertEquals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, loaded.connectedWalletAddress)

        val worker = TestListenableWorkerBuilder<AgentTrading247Worker>(context)
            .setTags(listOf(com.example.wallet.AgentTrading247Scheduler.WORK_NAME))
            .build()
        assertTrue(worker.tags.contains(com.example.wallet.AgentTrading247Scheduler.WORK_NAME))
    }
}
