package com.example

import android.content.Context
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.AnikaSeedData
import com.example.data.model.OnchainDeploymentRecord
import com.example.data.repository.AnikaRepository
import com.example.lending.BaseIpArchitectureBuilder
import com.example.transparency.AnikaMarketPriceStatus
import com.example.transparency.AnikaTokenValuationTelemetry
import com.example.transparency.ArchitectureLayer
import com.example.transparency.CommunityTransparencyAggregator
import com.example.transparency.CommunityTransparencyClient
import com.example.transparency.HttpCommunityTransparencyClient
import com.example.transparency.TransparencyTxCategory
import com.example.transparency.TransparencyTxSource
import com.example.ui.AnikaViewModel
import com.example.ui.components.IpCollateralUiState
import com.example.ui.screens.CommunityTransparencyScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseMeshTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.ContractVerificationSnapshot
import com.example.wallet.EthPriceQuote
import com.example.wallet.EtherscanAndMeshClient
import com.example.wallet.EtherscanTxSummary
import com.example.wallet.IntegratedTokenSpec
import com.example.wallet.LeonardContractSpec
import com.example.wallet.TokenBalanceSnapshot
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h1200dp")
class CommunityTransparencyRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository
    private val viewModelStores = mutableListOf<ViewModelStore>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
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
        runBlocking { repository.ensureSeeded() }
    }

    @After
    fun tearDown() {
        viewModelStores.forEach { it.clear() }
        viewModelStores.clear()
        repeat(3) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(25)
        }
        database.close()
    }

    private fun createViewModel(
        transparencyClient: CommunityTransparencyClient,
        baseRpcClient: BaseRpcClient = StubBaseRpcClient(),
        etherscanClient: EtherscanAndMeshClient = StubEtherscanClient(),
    ): AnikaViewModel {
        val store = ViewModelStore()
        viewModelStores.add(store)
        val factory = AnikaViewModel.Factory(
            repository = repository,
            baseRpcClient = baseRpcClient,
            etherscanClient = etherscanClient,
            communityTransparencyClient = transparencyClient,
        )
        return ViewModelProvider(store, factory)[AnikaViewModel::class.java]
    }

    @Test
    fun dexScreenerAndGeckoParser_selectsHighestLiquidityBasePair_andHandlesEmptyPools() {
        val dexJson = """
            {
              "pairs": [
                {
                  "chainId": "ethereum",
                  "dexId": "uniswap",
                  "priceUsd": "9.99",
                  "liquidity": { "usd": 999999.0 }
                },
                {
                  "chainId": "base",
                  "dexId": "aerodrome",
                  "priceUsd": "0.0025",
                  "fdv": 2500000.0,
                  "liquidity": { "usd": 48500.0 },
                  "quoteToken": { "symbol": "WETH" },
                  "url": "https://dexscreener.com/base/0xpair1"
                },
                {
                  "chainId": "base",
                  "dexId": "uniswap",
                  "priceUsd": "0.0020",
                  "liquidity": { "usd": 12000.0 }
                }
              ]
            }
        """.trimIndent()

        val parsed = HttpCommunityTransparencyClient.parseDexScreenerQuote(dexJson)!!
        assertEquals(0.0025, parsed.priceUsd, 0.000001)
        assertEquals(48500.0, parsed.liquidityUsd!!, 0.1)
        assertEquals("Aerodrome (\$ANIKA/WETH)", parsed.pairLabel)
        assertEquals("https://dexscreener.com/base/0xpair1", parsed.pairUrl)

        val emptyDex = """{ "pairs": [] }"""
        assertNull(HttpCommunityTransparencyClient.parseDexScreenerQuote(emptyDex))

        val geckoJson = """
            {
              "data": {
                "attributes": {
                  "price_usd": "0.0031",
                  "fdv_usd": "3100000",
                  "total_reserve_in_usd": "61200.5"
                }
              }
            }
        """.trimIndent()
        val geckoParsed = HttpCommunityTransparencyClient.parseGeckoTerminalQuote(geckoJson)!!
        assertEquals(0.0031, geckoParsed.priceUsd, 0.000001)
        assertEquals(61200.5, geckoParsed.liquidityUsd!!, 0.1)
    }

    @Test
    fun vaultAggregator_andTransactionClassification_workWithDeduplication() {
        val hierarchy = BaseIpArchitectureBuilder.buildSnapshot(
            verifiedAssets = AnikaSeedData.initialVerifiedAssetRecords,
            recipeDeeds = AnikaSeedData.initialRecipeDeedRegistry,
        )
        val vault = CommunityTransparencyAggregator.buildVaultSnapshot(
            ipCollateralState = IpCollateralUiState(),
            verifiedAssets = AnikaSeedData.initialVerifiedAssetRecords,
            baseIpHierarchy = hierarchy,
            vaultBytecodeVerified = true,
            vaultBytecodeBytes = 4210,
        )
        assertTrue(vault.vaultBytecodeVerified)
        assertEquals(4210, vault.vaultBytecodeBytes)
        assertTrue(vault.totalCollateralValuationUsd >= 24_500_000.0)
        assertEquals(vault.totalCollateralValuationUsd * 0.5, vault.totalBorrowingBaseUsd, 1.0)
        assertEquals("https://basescan.org/address/${AnikaSeedData.IP_VAULT_ADDRESS}", vault.baseScanVaultUrl)

        val sharedHash = "0x1111111111111111111111111111111111111111111111111111111111111111"
        val txs = CommunityTransparencyAggregator.aggregateTransactions(
            liveEtherscanTxs = listOf(
                EtherscanTxSummary(
                    hash = sharedHash,
                    from = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                    to = AnikaSeedData.IP_VAULT_ADDRESS,
                    valueEth = "0 ETH",
                    methodName = "encumber",
                    timestampEpochSec = 1760000000L,
                    isError = false,
                ),
            ),
            onchainDeployments = listOf(
                OnchainDeploymentRecord(
                    id = "dep-1",
                    recordType = "TX_DISPATCH",
                    title = "Mint ANIKA Batch",
                    contractOrTokenAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                    txHashOrSignature = sharedHash.uppercase(), // duplicate hash should be deduped
                    chainId = 8453L,
                    amountLabel = "0.01 ETH",
                    timestampUtc = "2026-10-17T12:00:00Z",
                    status = "CONFIRMED",
                    createdAtEpochMs = 1L,
                ),
                OnchainDeploymentRecord(
                    id = "dep-2",
                    recordType = "TX_DISPATCH",
                    title = "Transfer ANIKA Liquidity",
                    contractOrTokenAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                    txHashOrSignature = "0x2222222222222222222222222222222222222222222222222222222222222222",
                    chainId = 8453L,
                    amountLabel = "0 ETH",
                    timestampUtc = "2026-10-17T12:05:00Z",
                    status = "CONFIRMED",
                    createdAtEpochMs = 2L,
                ),
            ),
            ledgerEntries = AnikaSeedData.initialLedgerAuditEntries,
        )

        // Shared hash appears once from higher-priority LIVE_ETHERSCAN_V2 source
        assertEquals(1, txs.count { it.txHash.equals(sharedHash, ignoreCase = true) })
        val liveVaultTx = txs.first { it.txHash == sharedHash }
        assertEquals(TransparencyTxSource.LIVE_ETHERSCAN_V2, liveVaultTx.source)
        assertEquals(TransparencyTxCategory.VAULT, liveVaultTx.category)
        assertEquals("https://basescan.org/tx/$sharedHash", liveVaultTx.baseScanTxUrl)

        val tokenFiltered = CommunityTransparencyAggregator.filterTransactions(txs, TransparencyTxCategory.TOKEN)
        assertTrue(tokenFiltered.any { it.actionTitle.contains("ANIKA") })
    }

    @Test
    fun viewModelRefresh_andScreenInteractions_renderRealValuesAndLinks() {
        val testTxHash = "0xaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"
        val vm = createViewModel(
            transparencyClient = object : CommunityTransparencyClient {
                override suspend fun fetchLiveTokenValuation(
                    holderAddress: String,
                    customRpcUrl: String?,
                ): Result<AnikaTokenValuationTelemetry> = Result.success(
                    AnikaTokenValuationTelemetry(
                        treasuryAddress = holderAddress,
                        holderBalanceFormatted = "850,000,000 \$ANIKA",
                        holderBalanceDecimal = 850_000_000.0,
                        totalSupplyDecimal = 1_000_000_000.0,
                        treasurySupplySharePct = 85.0,
                        contractHasBytecode = true,
                        contractBytecodeBytes = 3102,
                        spotPriceUsd = null,
                        holdingValueUsd = null,
                        priceStatus = AnikaMarketPriceStatus.NO_ACTIVE_MARKET_FEED,
                        priceStatusMessage = "Verified 850,000,000 \$ANIKA on Base L2. No active USD DEX pool.",
                        blockNumber = 28_450_123L,
                    ),
                )

                override suspend fun verifyVaultBytecode(
                    vaultAddress: String,
                    customRpcUrl: String?,
                ): Result<Pair<Boolean, Int>> = Result.success(true to 5120)
            },
            baseRpcClient = StubBaseRpcClient(
                txResult = BaseTxVerificationResult(
                    txHash = testTxHash,
                    isIndexed = true,
                    statusLabel = "CONFIRMED",
                    blockNumber = 28_450_100L,
                    fromAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                    toAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                    valueEthFormatted = "0 ETH",
                    gasUsed = 48_210L,
                    baseScanUrl = "https://basescan.org/tx/$testTxHash",
                    rpcEndpoint = "https://mainnet.base.org",
                ),
            ),
        )

        vm.refreshCommunityTransparency(context)
        repeat(4) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(30)
        }

        val state = vm.communityTransparencyState.value
        assertEquals("850,000,000 \$ANIKA", state.tokenTelemetry.holderBalanceFormatted)
        assertEquals(85.0, state.tokenTelemetry.treasurySupplySharePct, 0.01)
        assertEquals(AnikaMarketPriceStatus.NO_ACTIVE_MARKET_FEED, state.tokenTelemetry.priceStatus)
        assertTrue(state.vaultSnapshot.vaultBytecodeVerified)
        assertEquals(5120, state.vaultSnapshot.vaultBytecodeBytes)

        val openedUrls = mutableListOf<String>()
        val verifiedHashes = mutableListOf<String>()
        var vaultNavClicks = 0

        composeRule.setContent {
            AnikaTheme {
                CommunityTransparencyScreen(
                    state = state,
                    onRefresh = {},
                    onSelectArchitectureLayer = vm::selectTransparencyArchitectureLayer,
                    onToggleArchitectureDiagram = vm::toggleTransparencyArchitectureDiagram,
                    onSelectTxFilter = vm::selectTransparencyTxFilter,
                    onVerifyTxReceipt = { hash -> verifiedHashes += hash },
                    onDismissVerifiedReceipt = vm::dismissTransparencyVerification,
                    onClearError = vm::clearTransparencyError,
                    onOpenExternalUrl = { url -> openedUrls += url },
                    onCopyText = { _, _ -> },
                    onOpenVaultManagement = { vaultNavClicks++ },
                    onOpenMeshKeysConfig = {},
                )
            }
        }

        composeRule.onNodeWithTag("community_transparency_screen").assertIsDisplayed()
        composeRule.onNodeWithText("850,000,000 \$ANIKA").assertIsDisplayed()
        composeRule.onNodeWithText("Unpriced (No DEX pool)").assertIsDisplayed()

        // Switch architecture layer
        composeRule.onNodeWithTag("arch_layer_2").performClick()

        // Scroll & trigger BaseScan VAULT link
        composeRule.onNodeWithTag("community_transparency_list")
            .performScrollToNode(hasTestTag("open_vault_basescan_btn"))
        composeRule.onNodeWithTag("open_vault_basescan_btn").performClick()
        assertTrue(openedUrls.contains("https://basescan.org/address/${AnikaSeedData.IP_VAULT_ADDRESS}"))

        composeRule.onNodeWithTag("manage_vault_collateral_btn").performClick()
        assertEquals(1, vaultNavClicks)

        // Scroll to recent transactions & tap BaseScan + Verify RPC
        composeRule.onNodeWithTag("community_transparency_list")
            .performScrollToNode(hasTestTag("verify_tx_rpc_0"))
        composeRule.onNodeWithTag("verify_tx_rpc_0").performClick()
        assertEquals(1, verifiedHashes.size)

        composeRule.onNodeWithTag("open_tx_basescan_0").performClick()
        assertTrue(openedUrls.any { it.startsWith("https://basescan.org/tx/0x") })
    }

    private class StubBaseRpcClient(
        private val txResult: BaseTxVerificationResult? = null,
    ) : BaseRpcClient {
        override suspend fun fetchAddressTelemetry(
            address: String,
            customRpcUrl: String?,
        ): Result<BaseAddressRpcTelemetry> = Result.success(
            BaseAddressRpcTelemetry(
                address = address,
                ethBalanceFormatted = "0.01 ETH",
                ethBalanceDecimal = BigDecimal("0.01"),
                txCount = 10,
                eip7702DelegatedTo = null,
                rpcEndpoint = "https://mainnet.base.org",
            ),
        )

        override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> =
            Result.success(EthPriceQuote(2650.0, "1", 1760000000L, "Stub", "https://mainnet.base.org"))

        override suspend fun verifyTransaction(
            txHash: String,
            customRpcUrl: String?,
        ): Result<BaseTxVerificationResult> = txResult?.let { Result.success(it) }
            ?: super.verifyTransaction(txHash, customRpcUrl)
    }

    private class StubEtherscanClient : EtherscanAndMeshClient {
        override suspend fun fetchMeshTelemetry(
            nodeId: String,
            customRpcUrl: String?,
            etherscanApiKey: String?,
        ): Result<BaseMeshTelemetry> = Result.success(BaseMeshTelemetry())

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
}
