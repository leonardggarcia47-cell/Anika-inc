package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.nexus.AiPortfolioValuationReport
import com.example.nexus.AiTxAnalysisReport
import com.example.nexus.CoinbaseAiAnalystClient
import com.example.nexus.CoinbaseControlCenterEngine
import com.example.nexus.CoinbaseControlTab
import com.example.nexus.CoinbaseControlUiState
import com.example.ui.screens.CoinbaseControlCenterScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.CoinbaseInfrastructureClient
import com.example.wallet.CoinbaseInfrastructureSnapshot
import com.example.wallet.CoinbasePairQuote
import com.example.wallet.EthPriceQuote
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.TokenCollateralCheckResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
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
class CoinbaseControlCenterRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var engine: CoinbaseControlCenterEngine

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
                        btcSpotUsd = 98000.0,
                        solSpotUsd = 210.0,
                        baseBlockNumber = 24_500_000L,
                        baseGasGwei = 0.005,
                        fetchedAtUtc = "2026-12-07T00:00:00Z",
                        sources = listOf("api.coinbase.com/v2/prices"),
                    ),
                )
            }

            override suspend fun fetchPairQuote(pair: String): Result<CoinbasePairQuote> {
                val clean = pair.trim().uppercase()
                val price = when (clean) {
                    "ETH-USD", "ETH-USDC" -> 3200.0
                    "BTC-USD" -> 98000.0
                    "SOL-USD" -> 210.0
                    "USDC-USD" -> 1.0
                    else -> 25.0
                }
                return Result.success(
                    CoinbasePairQuote(
                        pair = clean,
                        baseSymbol = clean.substringBefore("-"),
                        spotUsd = price,
                        change24hPercent = 2.5,
                    ),
                )
            }
        }

        val fakeBaseRpc = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(address: String, customRpcUrl: String?): Result<BaseAddressRpcTelemetry> {
                return Result.success(
                    BaseAddressRpcTelemetry(
                        address = address,
                        ethBalanceFormatted = "1.75 ETH",
                        ethBalanceDecimal = BigDecimal("1.75"),
                        txCount = 18,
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
                val rawBal = when {
                    contractAddress.equals(CoinbaseControlCenterEngine.BASE_USDC_ADDRESS, true) -> "250000000"
                    else -> "850000000000000000000"
                }
                return Result.success(
                    TokenCollateralCheckResult(
                        contractAddress = contractAddress,
                        ownerAddress = ownerAddress,
                        standard = standard,
                        tokenId = tokenId,
                        balanceRaw = rawBal,
                        isVerifiedHolder = true,
                        ownerOfTokenAddress = null,
                        contractHasBytecode = true,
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
                        blockNumber = 24_500_123L,
                        fromAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                        toAddress = CoinbaseControlCenterEngine.BASE_USDC_ADDRESS,
                        valueEthFormatted = "0 ETH",
                        gasUsed = 46_200L,
                        baseScanUrl = "https://basescan.org/tx/$txHash",
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
            }
        }

        val fakeAiAnalyst = object : CoinbaseAiAnalystClient {
            override suspend fun analyzeTransactionBeforeApproval(
                txLabel: String,
                toAddress: String,
                ethValueDecimal: String,
                calldataHex: String,
                chainId: Long,
                isAllowlisted: Boolean,
                estimatedUsd: Double,
                policyMaxTxUsd: Double,
            ): Result<AiTxAnalysisReport> {
                return Result.success(
                    AiTxAnalysisReport(
                        summary = "Reviewed $txLabel to $toAddress on Base Mainnet.",
                        estimatedFeeAssessment = "Estimated Base L2 fee < $0.02.",
                        networkCheck = "Base Mainnet (Chain ID $chainId) verified.",
                        destinationRisk = if (isAllowlisted) "Allowlisted Base contract." else "Unlisted contract.",
                        transactionEffects = listOf("Transfers $ethValueDecimal ETH / ERC-20 calldata $calldataHex"),
                        riskLevel = "LOW",
                        requiresHumanApproval = true,
                        modelUsed = "gemini-4-hydrogen",
                    ),
                )
            }

            override suspend fun analyzePortfolioAndIpValuation(
                marketQuotesSummary: String,
                linkedAssetsSummary: String,
                ipValuationsSummary: String,
            ): Result<AiPortfolioValuationReport> {
                return Result.success(
                    AiPortfolioValuationReport(
                        executiveSummary = "Indicative ANIKA Base & IP portfolio synergy report.",
                        portfolioSignals = listOf("ETH-USD spot active alongside Base USDC liquidity"),
                        ipSynergyNotes = listOf("85% ANIKA supply paired with Music Asset Registry"),
                        riskNotes = listOf("Keep Coinbase Account OAuth isolated from self-custody wallet"),
                        disclaimerNote = "AI-generated indicative analysis only — NOT an independent certified appraisal.",
                        modelUsed = "gemini-4-hydrogen",
                    ),
                )
            }
        }

        engine = CoinbaseControlCenterEngine(
            dao = db.coinbaseControlDao(),
            coinbaseClient = fakeCoinbaseClient,
            baseRpcClient = fakeBaseRpc,
            aiAnalystClient = fakeAiAnalyst,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun dualIntegrationSeedsPolicyAllowlistAndHonestPortfolioGate() {
        runBlocking {
            engine.ensureSeeded()

            val policy = db.coinbaseControlDao().getSecurityPolicyOnce()
            assertNotNull(policy)
            assertEquals(250.0, policy!!.maxTxUsd, 0.01)
            assertTrue(policy.requireHumanApproval)
            assertTrue(policy.separateAccountAndWalletAuth)
            assertTrue(policy.zeroPrivateKeysStored)

            val allowlist = db.coinbaseControlDao().getAllowedDestinationsOnce()
            assertTrue(allowlist.size >= 5)

            val portfolioSnap = engine.probeAccountPortfolio(null)
            assertEquals("CREDENTIALS_REQUIRED", portfolioSnap.authStatus)
            assertTrue(portfolioSnap.accountRows.isEmpty())

            val quotes = engine.fetchMarketPairs(listOf("ETH-USD", "ETH-USDC")).getOrThrow()
            assertEquals(2, quotes.size)
            assertEquals(3200.0, quotes.first().spotUsd, 0.01)
        }
    }

    @Test
    fun agentKitEnforcesSpendingCapsAllowlistAndCannotDisableHumanApproval() {
        runBlocking {
            engine.ensureSeeded()

            val overCap = engine.stageAccountOrderPreview(
                pair = "ETH-USD",
                side = "BUY",
                baseAmountDecimal = "0.5",
                optionalBearerToken = null,
            )
            assertTrue(overCap.isFailure)
            assertTrue(overCap.exceptionOrNull() is SecurityException)

            val staged = engine.stageAccountOrderPreview("ETH-USD", "BUY", "0.05", null).getOrThrow()
            assertEquals("PREVIEW_STAGED", staged.status)
            val conv = engine.stageUsdUsdcConversion("40.0", usdToUsdc = true).getOrThrow()
            assertEquals("USD_USDC_CONVERSION", conv.orderType)
            val cancelled = engine.cancelAccountOrderPreview(staged.id).getOrThrow()
            assertEquals("CANCELLED", cancelled.status)

            val blockedPayment = engine.createPaymentInvoice(
                title = "Unlisted Address Test",
                assetSymbol = "USDC",
                amountDecimal = "10.0",
                recipientAddress = "0x1111111111111111111111111111111111111111",
            )
            assertTrue(blockedPayment.isFailure)
            assertTrue(blockedPayment.exceptionOrNull() is SecurityException)

            val updatedPolicy = engine.updateAgentKitPolicy(300.0, 1200.0, enforceAllowlist = true).getOrThrow()
            assertTrue(updatedPolicy.requireHumanApproval)
            assertTrue(updatedPolicy.zeroPrivateKeysStored)
            assertTrue(updatedPolicy.separateAccountAndWalletAuth)
        }
    }

    @Test
    fun baseWalletSyncPaymentsContractsAndAiAnalystWorkEndToEnd() {
        runBlocking {
            engine.ensureSeeded()

            val tel = engine.syncBaseWalletBalances(LeonardGarciaRegistry.VALIDATOR_ADDRESS).getOrThrow()
            assertEquals("1.75 ETH", tel.ethBalanceFormatted)
            val links = db.coinbaseControlDao().getBaseAssetLinksOnce()
            assertTrue(links.any { it.assetSymbol == "USDC" && it.verificationStatus == "RPC_VERIFIED" })

            val inv = engine.createPaymentInvoice(
                title = "Master Split Payment",
                assetSymbol = "USDC",
                amountDecimal = "25.0",
                recipientAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            ).getOrThrow()
            assertTrue(inv.calldataHex.startsWith("0xa9059cbb"))
            assertTrue(inv.eip681Uri.contains("@8453/transfer"))

            val fakeHash = "0x" + "a".repeat(64)
            val verified = engine.reconcilePaymentTxOnBase(inv.id, fakeHash).getOrThrow()
            assertEquals("CONFIRMED", verified.statusLabel)
            val reloadedInv = db.coinbaseControlDao().getPaymentInvoicesOnce().first { it.id == inv.id }
            assertEquals("CONFIRMED_ONCHAIN", reloadedInv.status)
            assertEquals(24_500_123L, reloadedInv.verifiedBlockNumber)

            val contractCheck = engine.inspectSmartContract(
                contractAddress = CoinbaseControlCenterEngine.BASE_USDC_ADDRESS,
                ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            ).getOrThrow()
            assertTrue(contractCheck.contractHasBytecode)

            val txPreview = engine.constructWalletTxPreview(
                label = "Approve Base USDC Transfer",
                toAddress = CoinbaseControlCenterEngine.BASE_USDC_ADDRESS,
                ethValueDecimal = "0",
                calldataHex = inv.calldataHex,
                estimatedUsd = 25.0,
            ).getOrThrow()
            assertTrue(txPreview.requiresHumanApproval)

            val aiTx = engine.analyzeStagedTransaction(txPreview).getOrThrow()
            assertEquals("LOW", aiTx.riskLevel)
            assertTrue(aiTx.requiresHumanApproval)

            val aiPortfolio = engine.analyzePortfolioAndIpValuation("ETH=$3200", "1.75 ETH", "Owner $1M").getOrThrow()
            assertTrue(aiPortfolio.disclaimerNote.contains("NOT an independent certified appraisal"))
        }
    }

    @Test
    fun composeCoinbaseControlCenterScreenRendersAllFiveTabs() {
        runBlocking {
            engine.ensureSeeded()
            val orders = db.coinbaseControlDao().observeAccountOrders().first()
            val links = db.coinbaseControlDao().observeBaseAssetLinks().first()
            val invoices = db.coinbaseControlDao().observePaymentInvoices().first()
            val policy = db.coinbaseControlDao().getSecurityPolicyOnce()
            val allowlist = db.coinbaseControlDao().observeAllowedDestinations().first()

            var uiState by mutableStateOf(
                CoinbaseControlUiState(
                    accountOrders = orders,
                    baseAssetLinks = links,
                    paymentInvoices = invoices,
                    securityPolicy = policy,
                    allowedDestinations = allowlist,
                    connectedWalletAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                ),
            )

            composeRule.setContent {
                AnikaTheme(darkTheme = true) {
                    CoinbaseControlCenterScreen(
                        state = uiState,
                        onSelectTab = { tab -> uiState = uiState.copy(activeTab = tab) },
                        onRefreshMarkets = {},
                        onProbeAccountPortfolio = {},
                        onStageOrderPreview = { _, _, _, _ -> },
                        onStageUsdUsdcConversion = { _, _ -> },
                        onStageInternalTransfer = { _, _, _, _ -> },
                        onCancelOrder = {},
                        onConnectWallet = {},
                        onDisconnectWallet = {},
                        onSwitchToBase = {},
                        onSyncBaseBalances = {},
                        onLinkBaseAsset = { _, _, _, _, _, _, _ -> },
                        onOpenNftStudio = {},
                        onCreateInvoice = { _, _, _, _ -> },
                        onPayInvoiceInWallet = {},
                        onAnalyzeInvoiceWithAi = {},
                        onReconcileInvoiceTx = { _, _ -> },
                        onInspectContract = { _, _, _ -> },
                        onBuildTxPreview = { _, _, _, _, _ -> },
                        onRunAiTxAnalysis = {},
                        onRunAiPortfolioAnalysis = {},
                        onSignStagedTx = {},
                        onUpdatePolicy = { _, _, _ -> },
                        onAddAllowedDestination = { _, _, _ -> },
                        onToggleAllowedDestination = {},
                        onCopyText = { _, _ -> },
                        onDismissMessages = {},
                    )
                }
            }

            composeRule.onNodeWithTag("coinbase_control_center_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("cb_account_portfolio_card").assertIsDisplayed()

            composeRule.onNodeWithTag("cb_tab_wallet_registry").performClick()
            composeRule.onNodeWithTag("cb_wallet_manager_card").assertIsDisplayed()

            composeRule.onNodeWithTag("cb_tab_nft_marketplaces").performClick()
            composeRule.onNodeWithTag("cb_nft_marketplace_card").assertIsDisplayed()

            composeRule.onNodeWithTag("cb_control_lazy_list")
                .performScrollToNode(hasText(CoinbaseControlTab.PAYMENTS_CONTRACTS.title))
            composeRule.onNodeWithText(CoinbaseControlTab.PAYMENTS_CONTRACTS.title).performClick()
            composeRule.onNodeWithTag("cb_payment_engine_card").assertIsDisplayed()

            composeRule.onNodeWithTag("cb_control_lazy_list")
                .performScrollToNode(hasText(CoinbaseControlTab.AI_SECURITY.title))
            composeRule.onNodeWithText(CoinbaseControlTab.AI_SECURITY.title).performClick()
            composeRule.onNodeWithTag("cb_ai_analyst_card").assertIsDisplayed()
        }
    }
}
