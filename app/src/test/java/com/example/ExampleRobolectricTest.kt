package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.FrequencyTonePlayer
import com.example.data.local.AnikaDatabase
import com.example.data.repository.AnikaRepository
import android.net.Uri
import com.example.data.model.PartnershipAgreement
import com.example.data.model.TradingSkill
import com.example.data.repository.CloudSyncRepository
import com.example.ui.AnikaApp
import com.example.ui.AnikaViewModel
import com.example.ui.screens.CloudAuthUserInfo
import com.example.wallet.AgentEvaluatedCall
import com.example.wallet.AgentExecutionOutcome
import com.example.wallet.AgentWalletEngine
import com.example.wallet.AgentWalletPolicy
import com.example.wallet.AiTradeAgentClient
import com.example.wallet.AnikaOperatorTools
import com.example.wallet.AnikaWebPortalBuilder
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.CoinbaseInfrastructureClient
import com.example.wallet.CoinbaseInfrastructureSnapshot
import com.example.wallet.CoinbasePairQuote
import com.example.wallet.EthPriceQuote
import com.example.wallet.PayRailMode
import com.example.wallet.EvmSignatureVerifier
import com.example.wallet.FirebaseAiTradeAgentClient
import com.example.wallet.FirebaseTradingSkillGenerator
import com.example.wallet.HttpBaseRpcClient
import com.example.wallet.HttpCoinbaseInfrastructureClient
import com.example.wallet.LinkedWalletAccount
import com.example.wallet.PriceAlertNotifier
import com.example.wallet.ProposeTradeInput
import com.example.wallet.SelfPublisherConfig
import com.example.wallet.SelfPublisherEngine
import com.example.wallet.TradingSkillGeneratorClient
import com.example.wallet.WalletVerificationClient
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.wallet.AnikaIntegrationToolkit
import com.example.wallet.BaseRpcPingCoordinator
import com.example.wallet.BaseRpcPingWorker
import com.example.wallet.IntegrationStackTarget
import com.example.wallet.RpcNodePingProbeResult
import com.example.wallet.TokenUsageSummary
import com.example.wallet.ToolSmokeTestReport
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertNotNull
import org.web3j.crypto.Credentials
import org.web3j.crypto.Keys
import org.web3j.crypto.Sign
import org.web3j.utils.Numeric
import java.io.ByteArrayInputStream
import java.math.BigDecimal
import java.math.BigInteger
import com.example.data.model.AnikaSeedData
import com.example.lending.BaseIpArchitectureBuilder
import com.example.lending.BaseIpCategory
import com.example.lending.CollateralLedgerManager
import com.example.lending.CollateralLedgerState
import com.example.lending.IpExchangeRuntimeConfig
import com.example.lending.IpValuationEngine
import com.example.ui.MeshBrowserViewModel
import com.example.wallet.BaseMeshTelemetry
import com.example.wallet.BellevueLamborghiniVehicle
import com.example.wallet.ContractVerificationSnapshot
import com.example.wallet.DataRevenueEngine
import com.example.wallet.DataRevenueFeedClient
import com.example.wallet.EtherscanAndMeshClient
import com.example.wallet.EtherscanTxSummary
import com.example.wallet.HttpEtherscanAndMeshClient
import com.example.wallet.IntegratedTokenSpec
import com.example.wallet.LeonardContractSpec
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.MeshAiConciergeClient
import com.example.wallet.MeshKeyPrefsStore
import com.example.wallet.TokenBalanceSnapshot
import com.example.wallet.TokenCollateralCheckResult
import org.json.JSONObject

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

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

    private fun createViewModel(
        walletClient: WalletVerificationClient? = null,
        baseRpcClient: BaseRpcClient = HttpBaseRpcClient(),
        priceAlertNotifier: PriceAlertNotifier? = null,
        aiTradeAgent: AiTradeAgentClient = FirebaseAiTradeAgentClient(),
        coinbaseClient: CoinbaseInfrastructureClient = HttpCoinbaseInfrastructureClient(),
        tradingSkillGenerator: TradingSkillGeneratorClient = FirebaseTradingSkillGenerator(),
        dataRevenueFeedClient: DataRevenueFeedClient = com.example.wallet.HttpDataRevenueFeedClient(),
    ): AnikaViewModel {
        val store = androidx.lifecycle.ViewModelStore().also { viewModelStore = it }
        return androidx.lifecycle.ViewModelProvider(
            store,
            AnikaViewModel.Factory(
                repository = repository,
                walletClient = walletClient,
                baseRpcClient = baseRpcClient,
                priceAlertNotifier = priceAlertNotifier,
                aiTradeAgent = aiTradeAgent,
                coinbaseClient = coinbaseClient,
                tradingSkillGenerator = tradingSkillGenerator,
                dataRevenueFeedClient = dataRevenueFeedClient,
            ),
        )[AnikaViewModel::class.java]
    }

    @After
    fun teardown() {
        viewModelStore?.clear()
        viewModelStore = null
        database.close()
    }

    @Test
    fun `read app name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Anika Inc", appName)
    }

    @Test
    fun `hub renders identity and navigates across tabs`() {
        val viewModel = createViewModel()
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Anika Incorporated").assertIsDisplayed()
        composeRule.onNodeWithText("leonardg.base.eth").assertIsDisplayed()

        // Open QR Card modal
        composeRule.onNodeWithTag("qr_card_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ANIKA INC • QR CARD").assertIsDisplayed()
        composeRule.onNodeWithTag("qr_copy_button").performScrollTo().assertIsDisplayed()

        viewModel.closeQrCard()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_tab_sound").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("432 Hz Resonance Lab").assertIsDisplayed()

        composeRule.onNodeWithTag("freq_528_chip").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("528 Hz Resonance Lab").assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Animated Series & Creative Projects").assertIsDisplayed()
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasText("Onchain Systems & IP"))
        composeRule.onNodeWithText("Onchain Systems & IP").assertIsDisplayed()
    }

    @Test
    fun `edit mode allows adding a new custom link`() {
        val viewModel = createViewModel()
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("edit_links_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_link_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("editor_title_input").performTextInput("Bandcamp Vault")
        composeRule.onNodeWithTag("editor_subtitle_input").performTextInput("Lossless 432 Hz Masters")
        composeRule.onNodeWithTag("editor_url_input").performTextInput("bandcamp.com")
        composeRule.onNodeWithTag("editor_save_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Bandcamp Vault").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `worlds and ip screen displays nexus ledger audit and expands proofs`() {
        val viewModel = createViewModel()
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasText("6 records • $4,583,008,000 USD"))
        composeRule.onNodeWithText("6 records • $4,583,008,000 USD").assertIsDisplayed()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("audit_card_TX-ANIKA-181"))
        composeRule.onNodeWithTag("audit_card_TX-ANIKA-181").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("copy_merkle_TX-ANIKA-181"))
        composeRule.onNodeWithTag("copy_txhash_TX-ANIKA-181").assertIsDisplayed()
        composeRule.onNodeWithTag("copy_merkle_TX-ANIKA-181").assertIsDisplayed()
    }

    @Test
    fun `csv parser parses quoted 12 column ledger audit export`() {
        val sampleCsv = """
            Seq,TransactionID,Block,Timestamp,Source,Target,AmountUSD,Rail,Category,Status,TxHash,MerkleProof
            189,TX-ANIKA-9001,50385000,2026-09-04 10:00:00,node-anika,node-jpm,"250,000,000",BASE_L2_ROLLUP,IP_COLLATERAL,VERIFIED_AUDIT,0xabc123,0xdef456
        """.trimIndent()

        val parsed = repository.parseAndImportLedgerCsv(ByteArrayInputStream(sampleCsv.toByteArray()))
        assertEquals(1, parsed.size)
        assertEquals("TX-ANIKA-9001", parsed.first().transactionId)
        assertEquals(189, parsed.first().seq)
        assertEquals(250_000_000L, parsed.first().amountUsd)
        assertEquals("BASE_L2_ROLLUP", parsed.first().rail)
    }

    @Test
    fun `worlds and ip screen renders all 7 base mainnet smart contracts with basescan urls`() {
        assertEquals(7, com.example.data.model.AnikaSeedData.anikaBaseContracts.size)
        assertEquals(
            "https://basescan.org/address/0x960B46d1c16445bc19d6113d22C1E60EAce55bAB",
            com.example.data.model.AnikaSeedData.anikaBaseContracts.first().baseScanUrl,
        )

        val viewModel = createViewModel()
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasText("Base Mainnet Smart Contracts"))
        composeRule.onNodeWithTag("open_validator_basescan").assertIsDisplayed()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("contract_card_ElectricLamborghini"))
        composeRule.onNodeWithText("ElectricLamborghini").assertIsDisplayed()
        composeRule.onNodeWithTag("open_contract_ElectricLamborghini").assertIsDisplayed()
    }

    @Test
    fun `hub and worlds display gua ip docket and lamborghini receipt with room toggle`() {
        val viewModel = createViewModel()
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_list").performScrollToNode(hasText("GUA-IP-PATE-2026-3214 • Anika Autonomous Engine"))
        composeRule.onNodeWithText("GUA-IP-PATE-2026-3214 • Anika Autonomous Engine")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("hub_list").performScrollToNode(hasText("SR-0012347 • 2023 Lamborghini Huracán EVO"))
        composeRule.onNodeWithText("SR-0012347 • 2023 Lamborghini Huracán EVO")
            .assertIsDisplayed()

        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasText("IP Dockets & Conveyance Records"))
        composeRule.onNodeWithText("2 instruments • $24,822,995 USD").assertIsDisplayed()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("asset_card_bellevue-lambo-sr0012347"))
        composeRule.onNodeWithText("SR-0012347").assertIsDisplayed()
        composeRule.onNodeWithText("PAID IN FULL").assertIsDisplayed()

        // Toggle visibility via Room edit mode
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("manage_assets_button"))
        composeRule.onNodeWithTag("manage_assets_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("toggle_asset_bellevue-lambo-sr0012347"))
        composeRule.onNodeWithTag("toggle_asset_bellevue-lambo-sr0012347").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("manage_assets_button"))
        composeRule.onNodeWithTag("manage_assets_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("1 instruments • $24,500,000 USD").assertIsDisplayed()
    }

    @Test
    fun `worlds displays room v4 gua recipe deed registry with featured items prioritized and filters`() {
        val viewModel = createViewModel()
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("recipe_deed_header"))
        composeRule.onNodeWithText("GUA Recipe Deed Registry (2026)").assertIsDisplayed()
        composeRule.onNodeWithText("16 records • $38,501,004,363,000 USD Valuation").assertIsDisplayed()
        composeRule.onNodeWithText("Consideration/Borrowed: $15,401,005,091,000 USD").assertIsDisplayed()

        // Featured real estate, supercar MSO, and credit facility entries appear at the top
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("recipe_card_RECIPE-SEABECK-412"))
        composeRule.onNodeWithText("412 Seabeck Holly Rd W").assertIsDisplayed()
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("recipe_card_RECIPE-LAMBO-REVUELTO"))
        composeRule.onNodeWithText("2026 Lamborghini Revuelto V12 HPEV").assertIsDisplayed()
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("recipe_card_RECIPE-CREDIT-FACILITY-1B"))
        composeRule.onNodeWithText("Anika Non-Dilutive \$1B Master Credit Facility").assertIsDisplayed()

        // Filter to Featured Deeds & Credit (excludes the 12 IP & Patent Asset rows)
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("recipe_deed_header"))
        composeRule.onNodeWithTag("recipe_filter_FEATURED").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("4 records • $1,004,363,000 USD Valuation").assertIsDisplayed()
        composeRule.onNodeWithText("Consideration/Borrowed: $1,005,091,000 USD").assertIsDisplayed()

        // Filter to IP & Patent Asset (all 12 rows)
        composeRule.onNodeWithTag("recipe_filter_IP & Patent Asset").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("recipe_deed_header"))
        composeRule.onNodeWithText("12 records • $38,500,000,000,000 USD Valuation").assertIsDisplayed()
    }

    @Test
    fun `worlds displays read only base identity card and nexus engine 4 pillar modules`() {
        val viewModel = createViewModel()
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("public_base_identity_card"))
        composeRule.onNodeWithText("PUBLIC BASE IDENTITY • READ-ONLY").assertIsDisplayed()
        composeRule.onNodeWithText("0x2E85106E70B556bc88dd36131A2650b1bd81dF16").assertIsDisplayed()

        composeRule.onNodeWithTag("open_base_qr_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Base Mainnet Address (Read-Only)").assertIsDisplayed()
        viewModel.closeQrCard()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("nexus_engine_header"))
        composeRule.onNodeWithText("15 of 15 modules • leonardg.base.eth").assertIsDisplayed()

        composeRule.onNodeWithTag("nexus_pillar_Physical Luxury").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("nexus_card_lamborghini_seattle"))
        composeRule.onNodeWithText("Lamborghini Seattle").assertIsDisplayed()
    }

    @Test
    fun `evm signature verifier validates genuine eip191 personal_sign and rejects wrong signer`() {
        val ecKeyPair = Keys.createEcKeyPair()
        val credentials = Credentials.create(ecKeyPair)
        val otherCredentials = Credentials.create(Keys.createEcKeyPair())

        val challenge = EvmSignatureVerifier.buildOwnershipChallenge(
            assetTitle = "IPCollateralVault",
            assetIdentifier = "0x1acD283da5fA5B5f00921E3fdE0353aEB8015e55",
            walletAddress = credentials.address,
            nonce = "testnonce123",
            timestampIso = "2026-11-21T06:00:00Z",
        )
        val sig = Sign.signPrefixedMessage(challenge.toByteArray(Charsets.UTF_8), credentials.ecKeyPair)
        val sigBytes = ByteArray(65).apply {
            System.arraycopy(sig.r, 0, this, 0, 32)
            System.arraycopy(sig.s, 0, this, 32, 32)
            this[64] = sig.v[0]
        }
        val sigHex = Numeric.toHexString(sigBytes)

        val validResult = EvmSignatureVerifier.verifyPersonalSign(
            message = challenge,
            signatureHex = sigHex,
            expectedAddress = credentials.address,
        )
        assertTrue(validResult.isValid)
        assertEquals(Keys.toChecksumAddress(credentials.address), validResult.recoveredAddress)

        val mismatchResult = EvmSignatureVerifier.verifyPersonalSign(
            message = challenge,
            signatureHex = sigHex,
            expectedAddress = otherCredentials.address,
        )
        assertFalse(mismatchResult.isValid)
        assertEquals(Keys.toChecksumAddress(credentials.address), mismatchResult.recoveredAddress)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `coinbase wallet link and personal sign verifies ecdsa ownership proof in room v5`() {
        val credentials = Credentials.create(Keys.createEcKeyPair())
        val checksumAddress = Keys.toChecksumAddress(credentials.address)
        var signCallCount = 0
        val testWalletClient = object : WalletVerificationClient {
            private var connected = false
            override fun isCoinbaseWalletInstalled(): Boolean = true
            override fun isConnected(): Boolean = connected
            override fun handleDeepLinkResponse(uri: Uri): Boolean = false
            override fun connectWallet(onResult: (Result<LinkedWalletAccount>) -> Unit) {
                connected = true
                onResult(
                    Result.success(
                        LinkedWalletAccount(
                            address = checksumAddress,
                            chain = "eth",
                            networkId = 8453L,
                        )
                    )
                )
            }
            override fun signPersonalMessage(
                address: String,
                message: String,
                onResult: (Result<String>) -> Unit,
            ) {
                signCallCount++
                val sig = Sign.signPrefixedMessage(message.toByteArray(Charsets.UTF_8), credentials.ecKeyPair)
                val sigBytes = ByteArray(65).apply {
                    System.arraycopy(sig.r, 0, this, 0, 32)
                    System.arraycopy(sig.s, 0, this, 32, 32)
                    this[64] = sig.v[0]
                }
                onResult(Result.success(Numeric.toHexString(sigBytes)))
            }
            override fun disconnect() {
                connected = false
            }
        }

        val viewModel = createViewModel(walletClient = testWalletClient)
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("coinbase_wallet_verification_card"))
        composeRule.onNodeWithTag("link_coinbase_wallet_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("LINKED").assertIsDisplayed()
        composeRule.onNodeWithTag("verify_asset_chip_ip_vault").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("nexus_engine_header"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sign_ownership_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("signPersonalMessage should have been called; state=${viewModel.walletState.value}", 1, signCallCount)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.ownershipAttestations.value.isNotEmpty() ||
                viewModel.walletState.value.lastError != null
        }
        assertEquals(null, viewModel.walletState.value.lastError)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasText("VERIFIED • ECDSA"))
        composeRule.onNodeWithText("VERIFIED • ECDSA").assertIsDisplayed()
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasText("Signer: $checksumAddress"))
        composeRule.onNodeWithText("Signer: $checksumAddress").assertIsDisplayed()
    }

    @Test
    fun `http base rpc client parses eip7702 delegate bytecode prefix`() {
        val delegate = HttpBaseRpcClient.parseEip7702Delegate(
            "0xef01007702cb554e6bfb442cb743a7df23154544a7176c"
        )
        assertEquals("0x7702cb554e6bFb442cb743A7dF23154544a7176C", delegate)
        assertEquals(null, HttpBaseRpcClient.parseEip7702Delegate("0x"))
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `worlds displays basescan address overview with eip7702 delegation latest 25 txs and live rpc sync`() {
        assertEquals(25, com.example.data.model.AnikaSeedData.baseScanLatest25Txs.size)
        val fakeRpcClient = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(
                address: String,
                customRpcUrl: String?,
            ): Result<BaseAddressRpcTelemetry> {
                return Result.success(
                    BaseAddressRpcTelemetry(
                        address = address,
                        ethBalanceFormatted = "0.000146014992788754 ETH",
                        ethBalanceDecimal = BigDecimal("0.000146014992788754"),
                        txCount = 112,
                        eip7702DelegatedTo = "0x7702cb554e6bFb442cb743A7dF23154544a7176C",
                        rpcEndpoint = customRpcUrl ?: "https://mainnet.base.org",
                    )
                )
            }

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> {
                return Result.success(
                    EthPriceQuote(
                        priceUsd = 2500.0,
                        roundId = "100",
                        updatedAtEpochSec = 1790000000L,
                        sourceLabel = "Base RPC • Chainlink ETH/USD",
                        rpcEndpoint = customRpcUrl ?: "https://mainnet.base.org",
                    )
                )
            }
        }

        val viewModel = createViewModel(baseRpcClient = fakeRpcClient)
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("basescan_explorer_card"))
        composeRule.onNodeWithText("leonardg.base.eth (BaseScan Snapshot)").assertIsDisplayed()
        composeRule.onNodeWithText("0.000146014992788754 ETH").assertIsDisplayed()
        composeRule.onNodeWithText("110 total txs").assertIsDisplayed()
        composeRule.onNodeWithText("0x7702cb554e6bFb442cb743A7dF23154544a7176C").assertIsDisplayed()
        composeRule.onNodeWithText("Funded By: Fake_Phishing4734884 (333 days ago)").assertIsDisplayed()

        // Filter to Named / Tokens -> highlights VaderAI: VADER Token
        composeRule.onNodeWithTag("basescan_tx_filter_NAMED").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("To: VaderAI: VADER Token").assertIsDisplayed()

        // Trigger live Base RPC refresh
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("sync_base_rpc_button"))
        composeRule.onNodeWithTag("sync_base_rpc_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.baseScanOverview.value.isLiveSynced
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("leonardg.base.eth (Live Base RPC)").assertIsDisplayed()
        composeRule.onNodeWithText("112 total txs").assertIsDisplayed()
    }

    @Test
    fun `http base rpc client decodes chainlink eth usd latestRoundData abi response`() {
        // 5 * 64 hex chars:
        // roundId = 18446744073709551617 (0x...1 -> pad64)
        // answer = 2500_00000000 = 250000000000 = 0x3a35294400
        // startedAt = 1790000000 = 0x6ab12380
        // updatedAt = 1790000100 = 0x6ab123e4
        // answeredInRound = 1
        val roundIdHex = 42L.toString(16).padStart(64, '0')
        val answerHex = 250_000_000_000L.toString(16).padStart(64, '0') // 2500.00000000
        val startedAtHex = 1790000000L.toString(16).padStart(64, '0')
        val updatedAtHex = 1790000100L.toString(16).padStart(64, '0')
        val answeredInRoundHex = 42L.toString(16).padStart(64, '0')

        val quote = HttpBaseRpcClient.parseChainlinkLatestRoundData(
            resultHex = "0x$roundIdHex$answerHex$startedAtHex$updatedAtHex$answeredInRoundHex",
            rpcEndpoint = "https://base-mainnet.g.alchemy.com/v2/demo",
        )

        assertEquals(2500.0, quote.priceUsd, 0.0001)
        assertEquals("42", quote.roundId)
        assertEquals(1790000100L, quote.updatedAtEpochSec)
        assertEquals("Base RPC • Chainlink ETH/USD", quote.sourceLabel)
        assertEquals("https://base-mainnet.g.alchemy.com/v2/demo", quote.rpcEndpoint)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `eth price tracker fetches chainlink price from base rpc and alerts on threshold crossing`() {
        var fetchIndex = 0
        val prices = listOf(2400.00, 2625.50)
        val recordedNotifications = mutableListOf<Triple<String, String, String>>()

        val fakeRpcClient = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(
                address: String,
                customRpcUrl: String?,
            ): Result<BaseAddressRpcTelemetry> {
                return Result.success(
                    BaseAddressRpcTelemetry(
                        address = address,
                        ethBalanceFormatted = "0.000146014992788754 ETH",
                        ethBalanceDecimal = BigDecimal("0.000146014992788754"),
                        txCount = 110,
                        eip7702DelegatedTo = "0x7702cb554e6bFb442cb743A7dF23154544a7176C",
                        rpcEndpoint = customRpcUrl ?: HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
                    )
                )
            }

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> {
                val price = prices[minOf(fetchIndex, prices.lastIndex)]
                fetchIndex++
                return Result.success(
                    EthPriceQuote(
                        priceUsd = price,
                        roundId = (9000 + fetchIndex).toString(),
                        updatedAtEpochSec = 1790000200L + fetchIndex,
                        sourceLabel = "Base RPC • Chainlink ETH/USD",
                        rpcEndpoint = customRpcUrl ?: HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
                    )
                )
            }
        }

        val recordingNotifier = object : PriceAlertNotifier {
            override fun notifyThresholdCrossed(title: String, body: String, alertId: String) {
                recordedNotifications += Triple(title, body, alertId)
            }
        }

        val viewModel = createViewModel(
            baseRpcClient = fakeRpcClient,
            priceAlertNotifier = recordingNotifier,
        )
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()

        // Scroll to ETH Price Tracker card and bring threshold controls into clear view
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("eth_price_tracker_card"))
        composeRule.onNodeWithText("ETH/USD Price & Threshold Alerts").assertIsDisplayed()
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("agent_wallet_trade_card"))
        composeRule.waitForIdle()

        // Configure ABOVE $2500 threshold alert
        composeRule.onNodeWithTag("threshold_direction_ABOVE").performScrollTo().performClick()
        composeRule.onNodeWithTag("threshold_usd_input").performScrollTo().performTextInput("2500")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_threshold_button").performScrollTo().assertIsDisplayed().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("save_threshold_button").assertIsNotEnabled()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.ethPriceAlerts.value.size == 1
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("ABOVE ≥ $2,500.00").assertIsDisplayed()

        // First fetch: $2,400.00 (below threshold -> does not trigger alert)
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("eth_price_tracker_card"))
        composeRule.onNodeWithTag("fetch_eth_price_button").assertIsDisplayed().performClick()
        try {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                !viewModel.ethPriceState.value.isLoading &&
                    viewModel.ethPriceState.value.currentPriceUsd == 2400.0
            }
        } catch (t: Throwable) {
            throw AssertionError(
                "First fetch failed: fetchIndex=$fetchIndex, state=${viewModel.ethPriceState.value}, alerts=${viewModel.ethPriceAlerts.value}",
                t,
            )
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("$2,400.00").assertIsDisplayed()
        assertEquals(0, recordedNotifications.size)

        // Second fetch: $2,625.50 (crosses above $2,500.00 -> triggers alert + notification + Room update)
        composeRule.onNodeWithTag("fetch_eth_price_button").assertIsDisplayed().assertIsEnabled().performClick()
        composeRule.waitForIdle()
        try {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                !viewModel.ethPriceState.value.isLoading &&
                    viewModel.ethPriceState.value.currentPriceUsd == 2625.50 &&
                    viewModel.ethPriceAlerts.value.firstOrNull()?.lastTriggeredAtUtc != null
            }
        } catch (t: Throwable) {
            throw AssertionError(
                "Second fetch failed: fetchIndex=$fetchIndex, notifs=${recordedNotifications.size}, state=${viewModel.ethPriceState.value}, alerts=${viewModel.ethPriceAlerts.value}",
                t,
            )
        }
        assertEquals(
            "Expected banner after crossing 2500; state=${viewModel.ethPriceState.value}, alerts=${viewModel.ethPriceAlerts.value}",
            true,
            viewModel.ethPriceState.value.activeAlertBanner != null,
        )
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("eth_price_alert_banner").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("ETH/USD crossed above $2,500.00 — Now $2,625.50").assertIsDisplayed()
        assertEquals(1, recordedNotifications.size)
        assertEquals("ETH/USD Threshold Crossed", recordedNotifications.first().first)
        assertTrue(viewModel.baseScanOverview.value.ethValueLabel.contains("$2,625.50/ETH"))
        assertEquals(2625.50, viewModel.ethPriceAlerts.value.first().lastTriggeredPriceUsd ?: 0.0, 0.01)
    }

    @Test
    fun `agent wallet policy engine enforces tokens, spenders, slippage, caps, and holds`() {
        val policy = AgentWalletPolicy()
        val settler = policy.defaultRouterAddress

        // 1. Valid dry-run swap under autonomous threshold ($50 <= $100)
        val dryRunResult = AgentWalletEngine.evaluate(
            input = ProposeTradeInput("swap", "USDC", "ETH", "50", settler, 50, "Small rebalance"),
            policy = policy,
            ethUsdPrice = 2500.0,
            spentTodayUsd = 0.0,
            liveMode = false,
        )
        assertEquals("SIMULATED_DRY_RUN", dryRunResult.status)
        assertTrue(dryRunResult.allowed)
        assertFalse(dryRunResult.heldForHumanApproval)

        // 2. High-value dry-run swap ($180 > $100 hold threshold, <= $250 max trade)
        val holdResult = AgentWalletEngine.evaluate(
            input = ProposeTradeInput("swap", "USDC", "WETH", "180", settler, 50, "Treasury WETH buy"),
            policy = policy,
            ethUsdPrice = 2500.0,
            spentTodayUsd = 0.0,
            liveMode = false,
        )
        assertEquals("HELD_FOR_APPROVAL", holdResult.status)
        assertTrue(holdResult.allowed)
        assertTrue(holdResult.heldForHumanApproval)

        // 3. Disallowed token (DOGE)
        val badToken = AgentWalletEngine.evaluate(
            input = ProposeTradeInput("swap", "USDC", "DOGE", "50", settler, 50, "Unlisted token"),
            policy = policy,
        )
        assertEquals("DENIED", badToken.status)
        assertFalse(badToken.allowed)

        // 4. Disallowed router
        val badRouter = AgentWalletEngine.evaluate(
            input = ProposeTradeInput(
                action = "swap",
                token = "USDC",
                tokenOut = "ETH",
                amount = "50",
                to = "0x000000000000000000000000000000000000dead",
                slippageBps = 50,
                reason = "Untrusted router",
            ),
            policy = policy,
        )
        assertEquals("DENIED", badRouter.status)
        assertTrue(badRouter.verdictReason.contains("allowed_spenders"))

        // 5. Slippage above 100 bps
        val badSlippage = AgentWalletEngine.evaluate(
            input = ProposeTradeInput("swap", "USDC", "ETH", "50", settler, 250, "High slippage"),
            policy = policy,
        )
        assertEquals("DENIED", badSlippage.status)
        assertTrue(badSlippage.verdictReason.contains("max_slippage_bps"))

        // 6. Per-trade cap exceeded ($500 > $250)
        val overCap = AgentWalletEngine.evaluate(
            input = ProposeTradeInput("swap", "USDC", "ETH", "500", settler, 50, "Over cap"),
            policy = policy,
        )
        assertEquals("DENIED", overCap.status)
        assertTrue(overCap.verdictReason.contains("per-trade cap"))
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `agent wallet trade card runs propose_trade loop, reports denials, and persists human approval`() {
        val fakeAiAgent = object : AiTradeAgentClient {
            override suspend fun runTradeInstruction(
                instruction: String,
                policy: AgentWalletPolicy,
                ethUsdPrice: Double,
                spentTodayUsd: Double,
                liveMode: Boolean,
            ): Result<AgentExecutionOutcome> {
                val input = if (instruction.contains("DOGE", ignoreCase = true)) {
                    ProposeTradeInput(
                        action = "swap",
                        token = "USDC",
                        tokenOut = "DOGE",
                        amount = "500",
                        to = policy.defaultRouterAddress,
                        slippageBps = 300,
                        reason = instruction,
                    )
                } else {
                    ProposeTradeInput(
                        action = "swap",
                        token = "USDC",
                        tokenOut = "ETH",
                        amount = "50",
                        to = policy.defaultRouterAddress,
                        slippageBps = 50,
                        reason = instruction,
                    )
                }
                val result = AgentWalletEngine.evaluate(
                    input = input,
                    policy = policy,
                    ethUsdPrice = ethUsdPrice,
                    spentTodayUsd = spentTodayUsd,
                    liveMode = liveMode,
                )
                return Result.success(
                    AgentExecutionOutcome(
                        finalSummary = "${result.status}: ${result.verdictReason}",
                        evaluatedCalls = listOf(AgentEvaluatedCall(input = input, result = result)),
                        modelId = FirebaseAiTradeAgentClient.MODEL_ID,
                        toolsUsed = listOf(
                            "get_coinbase_market_quote",
                            "check_base_wallet_status",
                            "propose_trade",
                        ),
                    )
                )
            }
        }

        val viewModel = createViewModel(aiTradeAgent = fakeAiAgent)
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("agent_wallet_trade_card"))
        composeRule.onNodeWithText("AI Trade Agent (propose_trade)").assertIsDisplayed()
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("coinbase_wallet_verification_card"))
        composeRule.waitForIdle()

        // 1. Run denied trade preset -> persists DENIED proposal & reports reason
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("agent_wallet_trade_card"))
        composeRule.onNodeWithTag("agent_preset_denied_swap").performScrollTo().performClick()
        composeRule.onNodeWithTag("run_trade_agent_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.agentTradeProposals.value.any { it.status == "DENIED" }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("agent_last_summary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("agent_tools_used_row").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("tool:get_coinbase_market_quote").assertIsDisplayed()
        composeRule.onNodeWithText("DENIED").performScrollTo().assertIsDisplayed()

        // 2. Toggle --live mode and run small swap -> HELD_FOR_APPROVAL -> Approve -> APPROVED_LIVE
        composeRule.onNodeWithTag("agent_live_mode_switch").performScrollTo().performClick()
        composeRule.onNodeWithTag("agent_preset_small_swap").performScrollTo().performClick()
        composeRule.onNodeWithTag("run_trade_agent_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.agentTradeProposals.value.any { it.status == "HELD_FOR_APPROVAL" }
        }
        composeRule.waitForIdle()

        val heldId = viewModel.agentTradeProposals.value.first { it.status == "HELD_FOR_APPROVAL" }.id
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("coinbase_wallet_verification_card"))
        composeRule.onNodeWithTag("approve_proposal_$heldId").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.agentTradeProposals.value.any { it.id == heldId && it.status == "APPROVED_LIVE" }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("APPROVED_LIVE").performScrollTo().assertIsDisplayed()
        assertEquals(50.0, viewModel.agentWalletState.value.spentTodayUsd, 0.01)
    }

    @Test
    fun `coinbase infrastructure parsers and web portal html builder format cleanly`() {
        val spot = HttpCoinbaseInfrastructureClient.parseSpotAmount(
            """{"data":{"amount":"2540.75","base":"ETH","currency":"USD"}}"""
        )
        assertEquals(2540.75, spot, 0.001)

        val stats = HttpCoinbaseInfrastructureClient.parseExchangeStatsJson(
            """{"open":"2500.00","high":"2610.00","low":"2475.50","last":"2540.75","volume":"128450.25"}"""
        )
        assertEquals(2500.0, stats.openUsd, 0.001)
        assertEquals(2610.0, stats.highUsd, 0.001)
        assertEquals(128450.25, stats.volumeBase, 0.001)

        val gasGwei = HttpCoinbaseInfrastructureClient.parseGasPriceGwei("0x1312d00") // 20,000,000 wei = 0.02 gwei
        assertEquals(0.02, gasGwei, 0.0001)

        val infra = CoinbaseInfrastructureSnapshot(
            ethQuote = CoinbasePairQuote(pair = "ETH-USD", baseSymbol = "ETH", spotUsd = 2540.75),
            btcSpotUsd = 89500.0,
            solSpotUsd = 185.5,
            baseBlockNumber = 50500123L,
            baseGasGwei = 0.02,
            fetchedAtUtc = "2026-11-25T09:00:00Z",
            sources = listOf("api.coinbase.com"),
        )
        val html = AnikaWebPortalBuilder.buildPortalHtml(
            operatorName = "Leonard Garcia <script>",
            ensName = "leonardg.base.eth",
            walletAddress = "0x2E85106E70B556bc88dd36131A2650b1bd81dF16",
            coinbaseInfra = infra,
            ethPriceUsd = 2540.75,
            agreements = listOf(
                PartnershipAgreement(
                    id = "ag-1",
                    partnerKey = "GOOGLE",
                    partnerName = "Google LLC",
                    royaltyPercent = 12.5,
                    servicesGranted = "Zero-key Firestore & AI Logic",
                )
            ),
            skills = listOf(
                TradingSkill(
                    id = "sk-1",
                    title = "Gen-5 Momentum",
                    pair = "USDC/ETH",
                    strategySummary = "Buys dips on Base",
                    conveyedToPhone = true,
                )
            ),
        )
        assertTrue(html.contains("$2,540.75"))
        assertTrue(html.contains("#50500123"))
        assertTrue(html.contains("Google LLC"))
        assertTrue(html.contains("CONVEYED TO PHONE"))
        assertFalse(html.contains("<script>"))
        assertTrue(html.contains("&lt;script&gt;"))
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `gen5 cloud portal gates firestore by auth, seeds partner drafts, and auto conveys coinbase skill to phone`() {
        val fakeCloudRepo = object : CloudSyncRepository {
            val agreementsFlow = MutableStateFlow<List<PartnershipAgreement>>(emptyList())
            val skillsFlow = MutableStateFlow<List<TradingSkill>>(emptyList())

            override suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> = Result.success(Unit)
            override fun observePartnershipAgreements(userId: String): Flow<List<PartnershipAgreement>> = agreementsFlow
            override suspend fun upsertPartnershipAgreement(userId: String, agreement: PartnershipAgreement): Result<Unit> {
                val updated = agreementsFlow.value.filterNot { it.id == agreement.id } + agreement
                agreementsFlow.value = updated
                return Result.success(Unit)
            }
            override suspend fun deletePartnershipAgreement(userId: String, agreementId: String): Result<Unit> {
                agreementsFlow.value = agreementsFlow.value.filterNot { it.id == agreementId }
                return Result.success(Unit)
            }
            override fun observeTradingSkills(userId: String): Flow<List<TradingSkill>> = skillsFlow
            override suspend fun upsertTradingSkill(userId: String, skill: TradingSkill): Result<Unit> {
                val updated = skillsFlow.value.filterNot { it.id == skill.id } + skill
                skillsFlow.value = updated
                return Result.success(Unit)
            }
            override suspend fun setSkillConveyedToPhone(userId: String, skillId: String, conveyed: Boolean): Result<Unit> {
                skillsFlow.value = skillsFlow.value.map {
                    if (it.id == skillId) it.copy(conveyedToPhone = conveyed) else it
                }
                return Result.success(Unit)
            }
            override suspend fun deleteTradingSkill(userId: String, skillId: String): Result<Unit> {
                skillsFlow.value = skillsFlow.value.filterNot { it.id == skillId }
                return Result.success(Unit)
            }
        }

        val fakeCoinbase = object : CoinbaseInfrastructureClient {
            override suspend fun fetchLiveInfrastructure(): Result<CoinbaseInfrastructureSnapshot> = Result.success(
                CoinbaseInfrastructureSnapshot(
                    ethQuote = CoinbasePairQuote(
                        pair = "ETH-USD",
                        baseSymbol = "ETH",
                        spotUsd = 2590.0,
                        high24hUsd = 2640.0,
                        low24hUsd = 2510.0,
                        change24hPercent = 2.15,
                    ),
                    btcSpotUsd = 91000.0,
                    solSpotUsd = 192.0,
                    baseBlockNumber = 50501000L,
                    baseGasGwei = 0.015,
                    fetchedAtUtc = "2026-11-25T09:50:00Z",
                    sources = listOf("api.coinbase.com"),
                )
            )
        }

        val fakeSkillGen = object : TradingSkillGeneratorClient {
            override suspend fun generateCoinbaseTradingSkill(
                operatorGoal: String,
                infrastructure: CoinbaseInfrastructureSnapshot?,
                fallbackEthUsdPrice: Double,
                userId: String,
            ): Result<TradingSkill> = Result.success(
                TradingSkill(
                    id = "skill-gen5-alpha",
                    userId = userId,
                    title = "Gen-5 Coinbase Dip Buyer",
                    pair = "USDC/ETH",
                    strategySummary = "Accumulates ETH when Coinbase Spot dips under $2,600 and Base gas < 0.05 gwei.",
                    coinbaseTriggerRule = "Coinbase ETH-USD <= 2600",
                    baseChainCondition = "Base L2 Block #${infrastructure?.baseBlockNumber ?: 0}",
                    suggestedInstruction = "Swap 50 USDC for ETH via 0x Settler with 50 bps slippage",
                    riskLevel = "BALANCED",
                    maxTradeUsd = 175.0,
                    maxSlippageBps = 60,
                    conveyedToPhone = false,
                    coinbaseSpotSnapshot = infrastructure?.ethQuote?.spotUsd ?: fallbackEthUsdPrice,
                    modelId = FirebaseTradingSkillGenerator.MODEL_ID,
                )
            )
        }

        val notifications = mutableListOf<Triple<String, String, String>>()
        val notifier = object : PriceAlertNotifier {
            override fun notifyThresholdCrossed(title: String, body: String, alertId: String) {
                notifications += Triple(title, body, alertId)
            }
        }

        val viewModel = createViewModel(
            priceAlertNotifier = notifier,
            coinbaseClient = fakeCoinbase,
            tradingSkillGenerator = fakeSkillGen,
        )

        val authState = androidx.compose.runtime.mutableStateOf<CloudAuthUserInfo?>(null)
        composeRule.setContent {
            AnikaApp(
                viewModel = viewModel,
                authUserOverride = authState.value,
                useAuthOverride = true,
                cloudRepositoryFactory = { fakeCloudRepo },
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_gen5_cloud").performClick()
        composeRule.waitForIdle()

        // Signed-out state shows Google Sign-In button and keeps Firestore collections hidden
        composeRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
        composeRule.onNodeWithTag("gen5_skills_card").assertDoesNotExist()
        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasTestTag("anika_web_portal_card"))
        composeRule.onNodeWithTag("anika_web_portal_card").assertIsDisplayed()

        // Switch to authenticated Google operator session -> key(uid) mounts Gen5CloudViewModel
        authState.value = CloudAuthUserInfo(
            uid = "uid-leonard-1",
            displayName = "Leonard Garcia",
            email = "leonardggarcia47@gmail.com",
        )
        composeRule.waitForIdle()

        // Fetch real Coinbase Infrastructure
        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasTestTag("sync_coinbase_feed_cta"))
        composeRule.onNodeWithTag("sync_coinbase_feed_cta").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.coinbaseInfraState.value.snapshot != null
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("$2,590.00").assertIsDisplayed()

        // Synthesize Gen-5 Coinbase Skill & convey to phone
        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasTestTag("gen5_skills_card"))
        composeRule.onNodeWithTag("skill_preset_momentum").performScrollTo().performClick()
        composeRule.onNodeWithTag("synthesize_skill_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            fakeCloudRepo.skillsFlow.value.any { it.id == "skill-gen5-alpha" }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Gen-5 Coinbase Dip Buyer").performScrollTo().assertIsDisplayed()

        // Convey to phone -> scroll next item so Switch is clear of bottom NavigationBar, then toggle
        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasTestTag("partnership_agreements_card"))
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("convey_skill_switch_skill-gen5-alpha").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.agentWalletState.value.policy.maxTradeUsd == 175.0 &&
                notifications.isNotEmpty()
        }
        assertEquals(60, viewModel.agentWalletState.value.policy.maxSlippageBps)
        assertTrue(notifications.first().first.contains("Gen-5 Skill Conveyed"))

        // Load Google, Meta, Claude, Gemini partnership royalty drafts
        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasTestTag("partnership_agreements_card"))
        composeRule.onNodeWithTag("seed_partnerships_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            fakeCloudRepo.agreementsFlow.value.size == 4
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Google LLC (Android & Firebase Infrastructure)").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Meta Platforms (Reels & Creator Attribution)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `base rpc parseTxVerification handles confirmed and unindexed hashes`() {
        val txJson = JSONObject(
            """
            {
              "hash": "0x41c7f844e9f5f58c6e60c5c4aa904922fe61cc060857e52783e07d8d92ddbc8f",
              "blockNumber": "0x3029a80",
              "from": "0x2E85106E70B556bc88dd36131A2650b1bd81dF16",
              "to": "0x5EbAB8A5868DD6FF60Db5E24b435F996F338477F",
              "value": "0x16345785d8a0000"
            }
            """.trimIndent()
        )
        val receiptJson = JSONObject(
            """
            {
              "status": "0x1",
              "gasUsed": "0x5208"
            }
            """.trimIndent()
        )

        val confirmed = HttpBaseRpcClient.parseTxVerification(
            txHash = "0x41c7f844e9f5f58c6e60c5c4aa904922fe61cc060857e52783e07d8d92ddbc8f",
            txJson = txJson,
            receiptJson = receiptJson,
        )
        assertTrue(confirmed.isIndexed)
        assertEquals("CONFIRMED", confirmed.statusLabel)
        assertEquals(50502272L, confirmed.blockNumber)
        assertEquals(21000L, confirmed.gasUsed)
        assertEquals("0.1 ETH", confirmed.valueEthFormatted)

        val unindexed = HttpBaseRpcClient.parseTxVerification(
            txHash = AnikaOperatorTools.DEFAULT_PROTOCOL_TX_HASH,
            txJson = null,
            receiptJson = null,
        )
        assertFalse(unindexed.isIndexed)
        assertEquals("NOT_INDEXED", unindexed.statusLabel)
        assertEquals(null, unindexed.blockNumber)
    }

    @Test
    fun `anika operator tools compute swap gas estimates, royalty splits, and pay qr uris`() {
        val lanUri = AnikaOperatorTools.buildSameWifiPayUri(
            hostIp = "10.0.0.245",
            recipientTag = "\$leonardgg100",
            amountUsd = 500.0,
            mode = PayRailMode.LAN_WIFI,
        )
        assertEquals(
            "http://10.0.0.245:8080/pay?to=\$leonardgg100&amount=500&ens=leonardg.base.eth",
            lanUri,
        )

        val baseUri = AnikaOperatorTools.buildSameWifiPayUri(
            hostIp = "10.0.0.245",
            recipientTag = "\$leonardgg100",
            amountUsd = 2500.0,
            mode = PayRailMode.BASE_PAY,
            ethPriceUsd = 2500.0,
        )
        assertTrue(baseUri.startsWith("ethereum:0x2E85106E70B556bc88dd36131A2650b1bd81dF16@8453?value="))
        assertTrue(baseUri.endsWith("1000000000000000000"))

        val swap = AnikaOperatorTools.estimateSwapConversionAndGas(
            usdAmount = 500.0,
            ethPriceUsd = 2500.0,
            gasGwei = 0.02,
        )
        assertEquals(0.2, swap.ethEquivalent, 0.0001)
        assertEquals(21_000.0, swap.anikaEquivalent, 0.01)
        assertTrue(swap.estimatedGasUsd < 0.01)

        val splits = AnikaOperatorTools.computeRoyaltyBreakdown(1000.0, emptyList())
        assertEquals(4, splits.size)
        assertEquals(125.0, splits.first { it.partnerKey == "GOOGLE" }.allocationUsd, 0.01)
        assertEquals(150.0, splits.first { it.partnerKey == "GEMINI" }.allocationUsd, 0.01)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `anika tools deck verifies base tx, updates wifi qr pay uri, and calculates swap and royalty splits`() {
        val fakeRpc = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(
                address: String,
                customRpcUrl: String?,
            ): Result<BaseAddressRpcTelemetry> = Result.success(
                BaseAddressRpcTelemetry(
                    address = address,
                    ethBalanceFormatted = "0.25 ETH",
                    ethBalanceDecimal = BigDecimal("0.25"),
                    txCount = 110,
                    eip7702DelegatedTo = null,
                    rpcEndpoint = HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
                )
            )

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> =
                Result.success(
                    EthPriceQuote(
                        priceUsd = 2500.0,
                        roundId = "100",
                        updatedAtEpochSec = 1764000000L,
                        sourceLabel = "Base RPC • Chainlink ETH/USD",
                        rpcEndpoint = HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
                    )
                )

            override suspend fun verifyTransaction(
                txHash: String,
                customRpcUrl: String?,
            ): Result<BaseTxVerificationResult> = Result.success(
                BaseTxVerificationResult(
                    txHash = txHash,
                    isIndexed = true,
                    statusLabel = "CONFIRMED",
                    blockNumber = 50502272L,
                    fromAddress = "0x2E85106E70B556bc88dd36131A2650b1bd81dF16",
                    toAddress = "0x5EbAB8A5868DD6FF60Db5E24b435F996F338477F",
                    valueEthFormatted = "0.1 ETH",
                    gasUsed = 21000L,
                    baseScanUrl = "https://basescan.org/tx/$txHash",
                    rpcEndpoint = HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
                )
            )
        }

        val viewModel = createViewModel(baseRpcClient = fakeRpc)
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_gen5_cloud").performClick()
        composeRule.waitForIdle()

        // 1. Verify Base Tx Verifier tab
        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasTestTag("tools_deck_card"))
        composeRule.onNodeWithTag("tx_preset_latest").performScrollTo().performClick()
        composeRule.onNodeWithTag("verify_base_tx_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.txVerifierState.value.result != null
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tx_verify_result_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("CONFIRMED").assertIsDisplayed()
        composeRule.onNodeWithText("Block #50502272").assertIsDisplayed()

        // 2. Switch to Wi-Fi QR Pay tab and select Cash App rail
        composeRule.onNodeWithTag("tool_tab_qr").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("wifi_qr_canvas").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("qr_mode_cash_app").performScrollTo().performClick()
        composeRule.onNodeWithTag("wifi_qr_amount_input").performScrollTo().performTextReplacement("750")
        composeRule.waitForIdle()
        composeRule.onNodeWithText("https://cash.app/\$leonardgg100/750").performScrollTo().assertIsDisplayed()

        // 3. Switch to Swap & Royalty tab and verify live splits
        composeRule.onNodeWithTag("tool_tab_calc").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("calc_usd_input").performScrollTo().performTextReplacement("1000")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("swap_estimate_summary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("0.40000 ETH").assertIsDisplayed()
        composeRule.onNodeWithTag("royalty_breakdown_list").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("$150.00").assertIsDisplayed()
    }

    @Test
    fun `self publisher engine computes charter digest, 100 percent 5-pillar ownership, and standalone bundle kit`() {
        val totalPct = SelfPublisherEngine.ownershipPillars.sumOf { it.royaltyPercent }
        assertEquals(100.0, totalPct, 0.01)
        assertEquals(5, SelfPublisherEngine.architectureLayers.size)

        val customConfig = SelfPublisherConfig(
            publisherCredentialId = "ANIKA-PARTNER-CRED-999",
            independentBundleId = "com.anikainc.autonomous.v5",
            keyAlias = "anika-release-alias",
            independentDomain = "https://anika.onchain.eth.limo",
        )
        val report1 = SelfPublisherEngine.buildBundleReport(
            context = null,
            config = customConfig,
            agreements = emptyList(),
            skills = emptyList(),
            walletAddress = "0x2E85106E70B556bc88dd36131A2650b1bd81dF16",
            attestationSignatureHex = "0xdeadbeef",
        )
        val report2 = SelfPublisherEngine.buildBundleReport(
            context = null,
            config = customConfig,
            agreements = emptyList(),
            skills = emptyList(),
            walletAddress = "0x2E85106E70B556bc88dd36131A2650b1bd81dF16",
            attestationSignatureHex = "0xdeadbeef",
        )

        assertEquals(report1.charterSha256Digest, report2.charterSha256Digest)
        assertTrue(report1.charterSha256Digest.startsWith("0x"))
        assertTrue(report1.manifestJson.contains("com.anikainc.autonomous.v5"))
        assertTrue(report1.manifestJson.contains("ANIKA-PARTNER-CRED-999"))
        assertTrue(report1.manifestJson.contains("get_coinbase_market_quote"))
        assertTrue(report1.standaloneGradleSnippet.contains("anika-release-alias"))
        assertTrue(report1.ownershipCharterText.contains("54.5%"))

        val masterDraft = SelfPublisherEngine.createMasterOwnershipAgreement(
            userId = "uid-1",
            config = customConfig,
            charterDigest = report1.charterSha256Digest,
            attestationSignatureHex = "0xdeadbeef",
        )
        assertEquals("ANIKA_CHARTER", masterDraft.partnerKey)
        assertEquals("SELF_ATTESTED_EIP191", masterDraft.status)
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `self publisher card updates custom credentials, locks digest, syncs charter to cloud, and displays architecture`() {
        val fakeCloudRepo = object : CloudSyncRepository {
            val agreementsFlow = MutableStateFlow<List<PartnershipAgreement>>(emptyList())
            val skillsFlow = MutableStateFlow<List<TradingSkill>>(emptyList())

            override suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> = Result.success(Unit)
            override fun observePartnershipAgreements(userId: String): Flow<List<PartnershipAgreement>> = agreementsFlow
            override suspend fun upsertPartnershipAgreement(userId: String, agreement: PartnershipAgreement): Result<Unit> {
                agreementsFlow.value = agreementsFlow.value.filterNot { it.id == agreement.id } + agreement
                return Result.success(Unit)
            }
            override suspend fun deletePartnershipAgreement(userId: String, agreementId: String): Result<Unit> = Result.success(Unit)
            override fun observeTradingSkills(userId: String): Flow<List<TradingSkill>> = skillsFlow
            override suspend fun upsertTradingSkill(userId: String, skill: TradingSkill): Result<Unit> = Result.success(Unit)
            override suspend fun setSkillConveyedToPhone(userId: String, skillId: String, conveyed: Boolean): Result<Unit> = Result.success(Unit)
            override suspend fun deleteTradingSkill(userId: String, skillId: String): Result<Unit> = Result.success(Unit)
        }

        val viewModel = createViewModel()
        val authUser = CloudAuthUserInfo(
            uid = "uid-leonard-pub",
            displayName = "Leonard Garcia",
            email = "leonardggarcia47@gmail.com",
        )
        composeRule.setContent {
            AnikaApp(
                viewModel = viewModel,
                authUserOverride = authUser,
                useAuthOverride = true,
                cloudRepositoryFactory = { fakeCloudRepo },
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_gen5_cloud").performClick()
        composeRule.waitForIdle()

        // 1. Scroll to Self-Publisher card and update credentials
        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasTestTag("self_publisher_card"))
        composeRule.onNodeWithTag("apk_signing_sha256_text").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("publisher_cred_id_input").performScrollTo()
            .performTextReplacement("ANIKA-INDEP-PARTNER-2026")
        composeRule.onNodeWithTag("publisher_bundle_id_input").performScrollTo()
            .performTextReplacement("com.anikainc.selfpub.portal")
        composeRule.waitForIdle()
        assertEquals("ANIKA-INDEP-PARTNER-2026", viewModel.publisherConfig.value.publisherCredentialId)
        assertEquals("com.anikainc.selfpub.portal", viewModel.publisherConfig.value.independentBundleId)

        // 2. Lock credential charter digest and sync Master Ownership Charter to Firestore
        composeRule.onNodeWithTag("attest_publisher_charter_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(viewModel.publisherAttestationHex.value?.startsWith("SHA256-LOCKED:") == true)

        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasTestTag("anika_web_portal_card"))
        composeRule.onNodeWithTag("sync_master_charter_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            fakeCloudRepo.agreementsFlow.value.any { it.id == "master-anika-ownership-charter" }
        }

        // 3. Switch to Ownership Charter tab and verify 5-pillar breakdown
        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasTestTag("self_publisher_card"))
        composeRule.onNodeWithTag("pub_tab_ownership").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ownership_charter_pillars").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Anika Incorporated • Leonard Garcia (Principal Owner)").assertIsDisplayed()
        composeRule.onNodeWithText("54.5%").assertIsDisplayed()

        // 4. Switch to Agent vs Chat Arch tab and verify comparison map
        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasTestTag("pub_tab_architecture"))
        composeRule.onNodeWithTag("pub_tab_architecture").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasText("2. Autonomous Tool Belt"))
        composeRule.waitForIdle()
        composeRule.onNodeWithText("2. Autonomous Tool Belt").assertIsDisplayed()
        composeRule.onNodeWithTag("agent_architecture_map").assertIsDisplayed()
    }

    @Test
    fun `base rpc ping coordinator persists last successful timestamp in room and tracks 504 timeouts`() = runBlocking {
        var simulateTimeout = false
        val fakeRpc = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(
                address: String,
                customRpcUrl: String?,
            ): Result<BaseAddressRpcTelemetry> = Result.failure(UnsupportedOperationException())

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> =
                Result.failure(UnsupportedOperationException())

            override suspend fun pingEndpoint(rpcUrl: String): RpcNodePingProbeResult {
                return if (!simulateTimeout) {
                    RpcNodePingProbeResult(
                        endpointUrl = rpcUrl,
                        isSuccess = true,
                        latencyMs = 42L,
                        httpStatus = 200,
                        blockNumber = 50509999L,
                        errorMessage = null,
                    )
                } else {
                    RpcNodePingProbeResult(
                        endpointUrl = rpcUrl,
                        isSuccess = false,
                        latencyMs = 10005L,
                        httpStatus = 504,
                        blockNumber = null,
                        errorMessage = "HTTP 504 Gateway Timeout",
                    )
                }
            }
        }

        val endpoints = listOf("https://mainnet.base.org", "https://base.llamarpc.com")
        val firstRun = BaseRpcPingCoordinator.pingAllNodesAndPersist(
            rpcClient = fakeRpc,
            pingDao = database.rpcNodePingDao(),
            endpoints = endpoints,
        )
        assertEquals(2, firstRun.size)
        val firstSuccessUtc = firstRun.first().lastSuccessfulPingUtc
        assertNotNull(firstSuccessUtc)
        assertTrue(firstRun.all { it.isHealthy && it.gatewayTimeoutCount == 0 && it.lastBlockNumber == 50509999L })

        // Now simulate HTTP 504 gateway timeout — previous lastSuccessfulPingUtc must be preserved
        simulateTimeout = true
        val secondRun = BaseRpcPingCoordinator.pingAllNodesAndPersist(
            rpcClient = fakeRpc,
            pingDao = database.rpcNodePingDao(),
            endpoints = endpoints,
        )
        val persisted = database.rpcNodePingDao().getAllPingStatusesOnce()
        assertEquals(2, persisted.size)
        val primary = persisted.first { it.endpointUrl == "https://mainnet.base.org" }
        assertFalse(primary.isHealthy)
        assertEquals(504, primary.lastHttpStatus)
        assertEquals(1, primary.gatewayTimeoutCount)
        assertEquals(1, primary.consecutiveFailures)
        assertEquals(firstSuccessUtc, primary.lastSuccessfulPingUtc)
        assertEquals(50509999L, primary.lastBlockNumber)
        assertEquals(2, secondRun.size)
    }

    @Test
    fun `workmanager test builder constructs BaseRpcPingWorker cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val worker = TestListenableWorkerBuilder<BaseRpcPingWorker>(context).build()
        assertNotNull(worker)
    }

    @Test
    fun `gemini tool schema validation and integration toolkit validate arguments and generate adapters`() {
        val agent = FirebaseAiTradeAgentClient()
        assertTrue(agent.validateToolArguments("get_coinbase_market_quote", mapOf("pair" to JsonPrimitive("ETH-USD"))).first)
        assertFalse(agent.validateToolArguments("get_coinbase_market_quote", mapOf("pair" to JsonPrimitive("INVALID"))).first)

        assertTrue(agent.validateToolArguments("check_base_wallet_status", mapOf("address" to JsonPrimitive("leonardg.base.eth"))).first)
        assertFalse(agent.validateToolArguments("check_base_wallet_status", mapOf("address" to JsonPrimitive("not_an_address"))).first)

        assertTrue(
            agent.validateToolArguments(
                "verify_base_transaction",
                mapOf("tx_hash" to JsonPrimitive(AnikaOperatorTools.DEFAULT_PROTOCOL_TX_HASH)),
            ).first
        )
        assertFalse(agent.validateToolArguments("verify_base_transaction", mapOf("tx_hash" to JsonPrimitive("0x1234"))).first)

        assertTrue(
            agent.validateToolArguments(
                "propose_trade",
                mapOf(
                    "action" to JsonPrimitive("swap"),
                    "token" to JsonPrimitive("USDC"),
                    "token_out" to JsonPrimitive("ETH"),
                    "amount" to JsonPrimitive("50"),
                    "to" to JsonPrimitive(AgentWalletPolicy().defaultRouterAddress),
                    "slippage_bps" to JsonPrimitive(50),
                ),
            ).first
        )
        assertFalse(
            agent.validateToolArguments(
                "propose_trade",
                mapOf("action" to JsonPrimitive("transfer"), "token" to JsonPrimitive("USDC")),
            ).first
        )

        val py = AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.PYTHON_FASTAPI)
        val node = AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.NODE_JS)
        val schemas = AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.TOOL_SCHEMAS)
        val android = AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.ANDROID_FIREBASE_AI)
        assertTrue(py.contains("google-genai") && py.contains("FunctionDeclaration"))
        assertTrue(node.contains("@google/genai") && node.contains("Ajv"))
        assertTrue(schemas.contains("anika-tools-v0.2") && schemas.contains("get_coinbase_market_quote"))
        assertTrue(android.contains("Firebase.ai.generativeModel"))
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `admin diagnostic screen pings base rpc nodes into room, runs read-only smoke test, and switches adapters`() {
        val fakeRpc = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(
                address: String,
                customRpcUrl: String?,
            ): Result<BaseAddressRpcTelemetry> = Result.failure(UnsupportedOperationException())

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> =
                Result.failure(UnsupportedOperationException())

            override suspend fun pingEndpoint(rpcUrl: String): RpcNodePingProbeResult {
                return RpcNodePingProbeResult(
                    endpointUrl = rpcUrl,
                    isSuccess = !rpcUrl.contains("drpc"),
                    latencyMs = 55L,
                    httpStatus = if (rpcUrl.contains("drpc")) 504 else 200,
                    blockNumber = if (rpcUrl.contains("drpc")) null else 50512345L,
                    errorMessage = if (rpcUrl.contains("drpc")) "Gateway Timeout 504" else null,
                )
            }
        }

        val fakeAgent = object : AiTradeAgentClient {
            override suspend fun runTradeInstruction(
                instruction: String,
                policy: AgentWalletPolicy,
                ethUsdPrice: Double,
                spentTodayUsd: Double,
                liveMode: Boolean,
            ): Result<AgentExecutionOutcome> = Result.failure(UnsupportedOperationException())

            override suspend fun runReadOnlySmokeTest(): Result<ToolSmokeTestReport> = Result.success(
                ToolSmokeTestReport(
                    modelId = FirebaseAiTradeAgentClient.MODEL_ID,
                    toolsInvoked = listOf("get_coinbase_market_quote", "check_base_wallet_status"),
                    schemaValidationPassed = true,
                    validationDetails = listOf(
                        "VALID get_coinbase_market_quote: pair=ETH-USD validated against string schema",
                        "VALID check_base_wallet_status: address validated against EVM address schema",
                    ),
                    usageMetadata = TokenUsageSummary(promptTokens = 412, candidateTokens = 68, totalTokens = 480),
                    roundTripFinalAnswer = "ETH-USD Spot is \$2,540.00 and Base Treasury holds 0.000146 ETH.",
                    readOnlyEnforced = true,
                )
            )
        }

        val viewModel = createViewModel(baseRpcClient = fakeRpc, aiTradeAgent = fakeAgent)
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_gen5_cloud").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("gen5_cloud_list").performScrollToNode(hasTestTag("open_admin_diagnostics_btn"))
        composeRule.onNodeWithTag("open_admin_diagnostics_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // 1. Trigger Ping & Save Room
        composeRule.onNodeWithTag("ping_rpc_btn").assertIsDisplayed().performClick()
        try {
            composeRule.waitUntil(timeoutMillis = 5_000) {
                viewModel.rpcPingStatuses.value.isNotEmpty()
            }
        } catch (t: Throwable) {
            val dbRows = runBlocking { database.rpcNodePingDao().getAllPingStatusesOnce().size }
            throw AssertionError(
                "Ping timeout: isPinging=${viewModel.isPingingRpcNodes.value}, flowSize=${viewModel.rpcPingStatuses.value.size}, dbRows=$dbRows",
                t,
            )
        }
        composeRule.waitForIdle()
        assertEquals(4, viewModel.rpcPingStatuses.value.size)
        assertNotNull(viewModel.rpcPingStatuses.value.first { it.endpointUrl == "https://mainnet.base.org" }.lastSuccessfulPingUtc)
        composeRule.onNodeWithTag("admin_diagnostics_list").performScrollToNode(hasText("https://mainnet.base.org"))
        composeRule.onAllNodesWithText("https://mainnet.base.org").onFirst().assertIsDisplayed()
        composeRule.onNodeWithTag("admin_diagnostics_list").performScrollToNode(hasText("50512345"))
        composeRule.onAllNodesWithText("50512345").onFirst().assertIsDisplayed()

        // 2. Run Read-Only Smoke Test
        composeRule.onNodeWithTag("admin_diagnostics_list").performScrollToNode(hasTestTag("run_smoke_test_btn"))
        composeRule.onNodeWithTag("run_smoke_test_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.geminiSmokeTestState.value.report != null
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("admin_diagnostics_list").performScrollToNode(hasText("usage_metadata: prompt=412, candidates=68, total=480"))
        composeRule.onNodeWithText("usage_metadata: prompt=412, candidates=68, total=480").assertIsDisplayed()
        composeRule.onNodeWithText("Tools Invoked: get_coinbase_market_quote, check_base_wallet_status").assertIsDisplayed()

        // 3. Switch Integration Toolkit stack to Python/FastAPI and Node.js
        composeRule.onNodeWithTag("admin_diagnostics_list").performScrollToNode(hasTestTag("integration_toolkit_card"))
        composeRule.onNodeWithTag("stack_chip_PYTHON_FASTAPI").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.PYTHON_FASTAPI)).assertExists()
        composeRule.onNodeWithTag("stack_chip_NODE_JS").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.NODE_JS)).assertExists()
    }

    @Test
    fun `ip valuation engine enforces 8_5x multiplier and strict 50 percent borrowing base ledger limits`() {
        val valResult = IpValuationEngine.computeValuation(
            assetId = "ip_vault",
            assetTitle = "IPCollateralVault (GUA-IP)",
            annualRevenueUsd = 1_000_000.0,
            riskMultiplier = IpValuationEngine.DEFAULT_RISK_MULTIPLIER,
            existingLiensUsd = 0.0,
        ).getOrThrow()

        assertEquals(8_500_000.0, valResult.assetValuationUsd, 0.01)
        assertEquals(50, valResult.advanceRatePercent)
        assertEquals(4_250_000.0, valResult.borrowingBaseLimitUsd, 0.01)
        assertEquals(4_250_000.0, valResult.availableCollateralUsd, 0.01)

        var ledger = CollateralLedgerManager.updateCreditLimit(
            current = CollateralLedgerState(),
            assetId = "ip_vault",
            assetTitle = "IPCollateralVault (GUA-IP)",
            borrowingBaseLimitUsd = valResult.borrowingBaseLimitUsd,
        )
        assertEquals(4_250_000.0, ledger.creditLimitUsd, 0.01)
        assertEquals(4_250_000.0, ledger.activeCreditUsd, 0.01)

        // Draw $2,000,000 -> Allowed
        ledger = CollateralLedgerManager.validateAndRecordDrawdown(
            current = ledger,
            requestedAmountUsd = 2_000_000.0,
            destinationAccount = "Treasury Prime Operating ACH",
        ).getOrThrow()
        assertEquals(2_000_000.0, ledger.drawnAmountUsd, 0.01)
        assertEquals(2_250_000.0, ledger.activeCreditUsd, 0.01)
        assertEquals(1, ledger.activeLiensCount)

        // Draw $3,000,000 -> Rejected (exceeds remaining $2,250,000 collateral)
        val rejected = CollateralLedgerManager.validateAndRecordDrawdown(
            current = ledger,
            requestedAmountUsd = 3_000_000.0,
            destinationAccount = "Treasury Prime Operating ACH",
        )
        assertTrue(rejected.isFailure)
        assertTrue(rejected.exceptionOrNull()?.message?.contains("exceeds 50% borrowing base") == true)
    }

    @Test
    fun `abi helpers categorize ip hierarchy and generate modular express lending blueprint`() {
        val owner = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS
        val erc20Calldata = HttpBaseRpcClient.encodeBalanceOfCalldata(owner)
        assertTrue(erc20Calldata.startsWith("0x70a08231"))
        assertEquals(74, erc20Calldata.length)

        val erc1155Calldata = HttpBaseRpcClient.encodeErc1155BalanceOfCalldata(owner, BigInteger.ONE)
        assertTrue(erc1155Calldata.startsWith("0x00fdd58e"))
        assertEquals(138, erc1155Calldata.length)

        val ownerOfCalldata = HttpBaseRpcClient.encodeOwnerOfCalldata(BigInteger.valueOf(7))
        assertTrue(ownerOfCalldata.startsWith("0x6352211e"))
        assertTrue(ownerOfCalldata.endsWith("7"))

        val paddedOwnerWord = "0x000000000000000000000000" + owner.removePrefix("0x").lowercase()
        assertEquals(owner.lowercase(), HttpBaseRpcClient.parseAddressFromAbiWord(paddedOwnerWord)?.lowercase())

        val snapshot = BaseIpArchitectureBuilder.buildSnapshot(
            verifiedAssets = AnikaSeedData.initialVerifiedAssetRecords,
            recipeDeeds = AnikaSeedData.initialRecipeDeedRegistry,
        )
        assertEquals(4, snapshot.groups.size)
        assertTrue(snapshot.groups.map { it.category }.containsAll(BaseIpCategory.entries))
        assertTrue(snapshot.totalAssetCount >= 12)
        assertEquals(snapshot.totalValuationUsd * 0.5, snapshot.totalBorrowingBaseUsd, 1.0)

        val modules = AnikaIntegrationToolkit.generateLendingEngineModules()
        assertEquals(6, modules.size)
        assertTrue(modules.containsKey("/services/ip-registry/ipValuation.js"))
        assertTrue(modules.containsKey("/services/ledger/ledgerManager.js"))
        assertTrue(modules.containsKey("/services/disbursement/baasGateway.js"))
        assertTrue(modules.containsKey("/services/web3-ai-auth/blockchainConnector.js"))
        assertTrue(modules.containsKey("/middleware/routerHandler.js"))
        assertTrue(modules.containsKey("app.js"))

        val combined = AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.LENDING_ENGINE_NODE_JS)
        assertTrue(combined.contains("process.env.BAAS_API_KEY"))
        assertTrue(combined.contains("process.env.RPC_URL"))
        assertTrue(combined.contains("/api/v1/blockchain/auth"))
        assertTrue(combined.contains("/api/v1/lending/withdraw"))
        assertTrue(combined.contains("AUTO_FIX_ROUTE_MAP"))
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `base ip hierarchy card expands nested tiers, verifies onchain rpc, computes valuation, and guards ledger`() {
        val fakeRpc = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(
                address: String,
                customRpcUrl: String?,
            ): Result<BaseAddressRpcTelemetry> = Result.failure(UnsupportedOperationException())

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> =
                Result.failure(UnsupportedOperationException())

            override suspend fun verifyTokenCollateral(
                contractAddress: String,
                ownerAddress: String,
                tokenId: String,
                standard: String,
                customRpcUrl: String?,
            ): Result<TokenCollateralCheckResult> = Result.success(
                TokenCollateralCheckResult(
                    contractAddress = contractAddress,
                    ownerAddress = ownerAddress,
                    standard = standard,
                    tokenId = tokenId,
                    balanceRaw = "5",
                    isVerifiedHolder = true,
                    ownerOfTokenAddress = ownerAddress,
                    contractHasBytecode = true,
                    rpcEndpoint = HttpBaseRpcClient.BASE_MAINNET_RPC_URL,
                )
            )
        }

        val viewModel = createViewModel(baseRpcClient = fakeRpc)
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()

        // Scroll to nested Base IP Architecture Hierarchy Card
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("base_ip_hierarchy_card"))
        composeRule.onNodeWithTag("base_ip_hierarchy_card").assertIsDisplayed()
        composeRule.onNodeWithTag("ip_category_card_ONCHAIN_CONTRACTS").assertExists()
        composeRule.onNodeWithTag("ip_category_card_PATENTS_ALGORITHMS").assertExists()

        // Expand Patents & Algorithms tier and inspect nested child card
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("ip_category_toggle_PATENTS_ALGORITHMS"))
        composeRule.onNodeWithTag("ip_category_toggle_PATENTS_ALGORITHMS").performScrollTo().performClick()
        composeRule.waitForIdle()

        val firstPatentAsset = viewModel.baseIpHierarchy.value.groups
            .first { it.category == BaseIpCategory.PATENTS_ALGORITHMS }
            .assets.first()
        composeRule.onNodeWithTag("ip_asset_node_${firstPatentAsset.id}").performScrollTo().assertIsDisplayed()

        // Verify Token Collateral via live Base RPC mock
        val vaultAsset = viewModel.baseIpHierarchy.value.groups
            .first { it.category == BaseIpCategory.ONCHAIN_CONTRACTS }
            .assets.first()
        composeRule.onNodeWithTag("verify_collateral_btn_${vaultAsset.id}").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.ipCollateralState.value.tokenCheckResult != null
        }
        // Scroll LazyColumn to Collateral Lending Panel
        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("collateral_lending_panel"))
        composeRule.onNodeWithTag("onchain_collateral_result_banner").performScrollTo().assertIsDisplayed()

        // Compute IP Valuation ($1,000,000 * 8.5 = $8,500,000, 50% base = $4,250,000)
        composeRule.onNodeWithTag("ip_annual_revenue_input").performScrollTo().performTextReplacement("1000000")
        composeRule.onNodeWithTag("compute_ip_valuation_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(
            "state=${viewModel.ipCollateralState.value}",
            4_250_000.0,
            viewModel.ipCollateralState.value.ledgerState.creditLimitUsd,
            0.01,
        )
        composeRule.onNodeWithTag("ip_valuation_result_card").performScrollTo().assertIsDisplayed()

        // Reject over-limit drawdown ($5,000,000 > $4,250,000)
        composeRule.onNodeWithTag("drawdown_amount_input").performScrollTo().performTextReplacement("5000000")
        composeRule.onNodeWithTag("validate_drawdown_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("collateral_error_banner").performScrollTo().assertIsDisplayed()

        // Approve valid drawdown ($2,000,000 <= $4,250,000)
        composeRule.onNodeWithTag("drawdown_amount_input").performScrollTo().performTextReplacement("2000000")
        composeRule.onNodeWithTag("validate_drawdown_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2_000_000.0, viewModel.ipCollateralState.value.ledgerState.drawnAmountUsd, 0.01)
        assertEquals(2_250_000.0, viewModel.ipCollateralState.value.ledgerState.activeCreditUsd, 0.01)
    }

    @Test
    fun `ip exchange runtime config enforces aes gcm 256 zk envelope and gemini anika inc 7_9 build`() {
        assertEquals("Gemini Anika Inc 7.9", IpExchangeRuntimeConfig.SYSTEM_BUILD_ID)
        assertEquals("7.9", IpExchangeRuntimeConfig.BUILD_SERIES)
        assertEquals("Production-Ready / Institutional Grade", IpExchangeRuntimeConfig.EXECUTION_ENV)
        assertEquals("AES-GCM-256", IpExchangeRuntimeConfig.MASTER_KEY_CIPHER)
        assertTrue(IpExchangeRuntimeConfig.ZK_SECURITY_ENVELOPE_ACTIVE)
        assertEquals("Google GenAI (@google/genai) • Gemini Anika Inc 7.9", IpExchangeRuntimeConfig.AI_PROVIDER)
        assertEquals(
            listOf(
                "Gemini Anika Inc 7.9 Engine (gemini-3.8-flash)",
                "Multimodal 9-Pocket Asset Scanner",
                "Automated Title/Receipt OCR",
            ),
            IpExchangeRuntimeConfig.AI_MODELS_ACTIVE,
        )
        assertTrue(IpExchangeRuntimeConfig.AI_TELEMETRY_LOGGING)
        assertEquals(8.5, IpExchangeRuntimeConfig.DEFAULT_RISK_MULTIPLIER, 0.001)
        assertEquals(0.50, IpExchangeRuntimeConfig.DEFAULT_ADVANCE_RATE, 0.001)
        assertTrue(IpExchangeRuntimeConfig.BAAS_GATEWAY_INTEGRATION)

        val masterKey = IpExchangeRuntimeConfig.generateAes256MasterKey()
        val secretPayload = "anika_ip_vault|0x389cC9023f7b9D1128A7F68fCf3D6014910E3f33"
        val envelope = IpExchangeRuntimeConfig.sealZkPayloadEnvelope(secretPayload, masterKey)
        assertEquals("AES-GCM-256", envelope.cipherAlgorithm)
        assertFalse(envelope.ciphertextBase64.contains("anika_ip_vault"))
        val decrypted = IpExchangeRuntimeConfig.openZkPayloadEnvelope(envelope, masterKey)
        assertEquals(secretPayload, decrypted)

        val envManifest = AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.RUNTIME_CONFIG)
        assertTrue(envManifest.contains("SYSTEM_BUILD_ID=\"Gemini Anika Inc 7.9\""))
        assertTrue(envManifest.contains("BUILD_SERIES=\"7.9\""))
        assertTrue(envManifest.contains("MASTER_KEY_CIPHER=\"AES-GCM-256\""))
        assertTrue(envManifest.contains("ZK_SECURITY_ENVELOPE_ACTIVE=true"))
        assertTrue(envManifest.contains("DEFAULT_RISK_MULTIPLIER=8.5"))
        assertTrue(envManifest.contains("DEFAULT_ADVANCE_RATE=0.50"))
        assertTrue(envManifest.contains("BAAS_GATEWAY_INTEGRATION=true"))

        assertEquals("7.9.0-gemini-anika-inc", SelfPublisherConfig().versionLabel)
        val portalHtml = AnikaWebPortalBuilder.buildPortalHtml(
            operatorName = "Leonard Garcia",
            ensName = "leonardg.base.eth",
            walletAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            coinbaseInfra = null,
            ethPriceUsd = null,
            agreements = emptyList(),
            skills = emptyList(),
        )
        assertTrue(portalHtml.contains("GEMINI ANIKA INC 7.9"))
        assertTrue(portalHtml.contains("7.9.0-gemini-anika-inc"))

        val schemasJson = AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.TOOL_SCHEMAS)
        assertTrue(schemasJson.contains("\"build\": \"Gemini Anika Inc 7.9\""))
        assertTrue(
            AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.NODE_JS)
                .contains("Gemini Anika Inc 7.9"),
        )
        assertTrue(
            AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.PYTHON_FASTAPI)
                .contains("Gemini Anika Inc 7.9"),
        )
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `base ip hierarchy card connects coinbase wallet sdk, signs ip proof, and disconnects`() {
        val ecKeyPair = Keys.createEcKeyPair()
        val credentials = Credentials.create(ecKeyPair)
        val checksumAddress = Keys.toChecksumAddress(credentials.address)
        var signCallCount = 0

        val testWalletClient = object : WalletVerificationClient {
            private var connected = false
            override fun isCoinbaseWalletInstalled(): Boolean = true
            override fun isConnected(): Boolean = connected
            override fun handleDeepLinkResponse(uri: Uri): Boolean = false
            override fun connectWallet(onResult: (Result<LinkedWalletAccount>) -> Unit) {
                connected = true
                onResult(
                    Result.success(
                        LinkedWalletAccount(
                            address = checksumAddress,
                            chain = "eth",
                            networkId = 8453L,
                        )
                    )
                )
            }
            override fun signPersonalMessage(
                address: String,
                message: String,
                onResult: (Result<String>) -> Unit,
            ) {
                signCallCount++
                val sig = Sign.signPrefixedMessage(message.toByteArray(Charsets.UTF_8), credentials.ecKeyPair)
                val sigBytes = ByteArray(65).apply {
                    System.arraycopy(sig.r, 0, this, 0, 32)
                    System.arraycopy(sig.s, 0, this, 32, 32)
                    this[64] = sig.v[0]
                }
                onResult(Result.success(Numeric.toHexString(sigBytes)))
            }
            override fun disconnect() {
                connected = false
            }
        }

        val viewModel = createViewModel(walletClient = testWalletClient)
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_worlds").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("worlds_list").performScrollToNode(hasTestTag("base_ip_hierarchy_card"))
        composeRule.onNodeWithTag("ip_arch_connect_wallet_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(checksumAddress, viewModel.walletState.value.linkedAddress)
        composeRule.onNodeWithTag("ip_arch_sign_proof_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        assertEquals(1, signCallCount)
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.ownershipAttestations.value.isNotEmpty()
        }
        val attestation = viewModel.ownershipAttestations.value.first()
        assertEquals(checksumAddress, attestation.recoveredAddress)
        assertTrue(attestation.challengeMessage.contains("Gemini Anika Inc 7.9"))
        assertTrue(attestation.challengeMessage.contains("AES-GCM-256"))

        // Disconnect Coinbase Wallet from Base IP architecture card
        composeRule.onNodeWithTag("ip_arch_disconnect_wallet_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(null, viewModel.walletState.value.linkedAddress)
        composeRule.onNodeWithTag("ip_arch_connect_wallet_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `suno mcp gemini client exports package json and mjs in toolkit and sound lab`() {
        val pkgJson = AnikaIntegrationToolkit.sunoMcpPackageJson()
        val mjsScript = AnikaIntegrationToolkit.sunoMcpScriptMjs()
        val combined = AnikaIntegrationToolkit.generateSnippet(IntegrationStackTarget.SUNO_MCP_NODE_JS)

        assertTrue(pkgJson.contains("\"name\": \"anika-suno-mcp-gemini\""))
        assertTrue(pkgJson.contains("\"@google/genai\""))
        assertTrue(pkgJson.contains("\"@modelcontextprotocol/sdk\""))
        assertTrue(mjsScript.contains("https://api.suno.com/mcp"))
        assertTrue(mjsScript.contains("mcpToTool(mcpClient)"))
        assertTrue(mjsScript.contains("FileOAuthProvider"))
        assertTrue(combined.contains("export GEMINI_API_KEY="))

        val viewModel = createViewModel()
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_tab_sound").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sound_lab_list").performScrollToNode(hasTestTag("suno_dual_card"))
        composeRule.onNodeWithTag("copy_suno_mcp_pkg_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("copy_suno_mcp_mjs_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("toggle_suno_mcp_code_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Install & Run:\nnpm install\nexport GEMINI_API_KEY=\"your_ai_studio_api_key\"\nnpm start")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `data to revenue counter widget enforces zero mock baseline and credits verified partnership disclosures`() {
        val feedClient = object : DataRevenueFeedClient {
            override suspend fun fetchDisclosuresFromFeed(
                feedUrl: String,
                activeAgreement: PartnershipAgreement,
                walletAddress: String,
            ) = DataRevenueEngine.parseDisclosureJson(
                jsonText = """
                    {
                      "transactions": [
                        {
                          "id": "feed-tx-901",
                          "recipient": "Partner Ad Exchange DSP",
                          "dataMb": 60.0,
                          "grossPaidUsd": 200.0,
                          "dataCategory": "Ad Attribution Signal",
                          "txReference": "GGL-SETTLE-901"
                        }
                      ]
                    }
                """.trimIndent(),
                activeAgreement = activeAgreement,
                walletAddress = walletAddress,
                disclosureSource = "Partner Webhook Feed",
            )
        }

        val viewModel = createViewModel(dataRevenueFeedClient = feedClient)
        composeRule.setContent {
            AnikaApp(viewModel = viewModel)
        }

        composeRule.waitForIdle()
        // Scroll to widget on Hub: baseline must have zero fabricated sales and show API transparency banner
        composeRule.onNodeWithTag("hub_list").performScrollToNode(hasTestTag("data_revenue_widget_card"))
        composeRule.onNodeWithTag("data_revenue_transparency_notice").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("data_revenue_empty_state").performScrollTo().assertIsDisplayed()
        assertEquals(0.0, viewModel.dataRevenueWalletState.value.totalUserShareUsd, 0.001)
        assertEquals(12.5, viewModel.dataRevenueWalletState.value.activeRoyaltyPercent, 0.001)

        // Sync custom Google partnership agreement (20% user royalty share)
        viewModel.syncAgreementsSnapshotForRevenue(
            listOf(
                PartnershipAgreement(
                    id = "google-custom-20",
                    partnerKey = "GOOGLE",
                    partnerName = "Google LLC (Android & Firebase Infrastructure)",
                    royaltyPercent = 20.0,
                    status = "SELF_ATTESTED_EIP191",
                ),
            ),
        )
        composeRule.waitForIdle()

        // Record a verified disclosure via UI dialog ($100 gross * 20% = $20.00 user share)
        composeRule.onNodeWithTag("record_data_disclosure_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("disclosure_recipient_input").performScrollTo().performTextReplacement("Google Display Partner")
        composeRule.onNodeWithTag("disclosure_mb_input").performScrollTo().performTextReplacement("42.5")
        composeRule.onNodeWithTag("disclosure_gross_usd_input").performScrollTo().performTextReplacement("100.0")
        composeRule.onNodeWithTag("disclosure_tx_ref_input").performScrollTo().performTextReplacement("GGL-REV-2026-01")
        composeRule.onNodeWithTag("save_disclosure_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.dataRevenueWalletState.value.transactionCount == 1
        }
        assertEquals(20.0, viewModel.dataRevenueWalletState.value.totalUserShareUsd, 0.01)
        assertEquals(42.5, viewModel.dataRevenueWalletState.value.totalDisclosedDataMb, 0.01)
        composeRule.onNodeWithText("Went To: Google Display Partner").performScrollTo().assertIsDisplayed()

        // Configure HTTPS partner feed URL & sync live webhook transaction ($200 gross * 20% = $40.00 -> $60.00 total)
        composeRule.onNodeWithTag("configure_data_feed_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("partner_feed_url_input")
            .performTextReplacement("https://partner.anikainc.example/disclosures.json")
        composeRule.onNodeWithTag("save_partner_feed_url_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("sync_data_feed_btn").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            viewModel.dataRevenueWalletState.value.transactionCount == 2
        }
        assertEquals(60.0, viewModel.dataRevenueWalletState.value.totalUserShareUsd, 0.01)
        assertEquals(102.5, viewModel.dataRevenueWalletState.value.totalDisclosedDataMb, 0.01)
        assertEquals(300.0, viewModel.dataRevenueWalletState.value.totalGrossPaidUsd, 0.01)
        composeRule.onNodeWithText("Went To: Partner Ad Exchange DSP").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `leonard garcia registry exposes 8 tokens, 10 contracts, 6 bellevue lamborghinis, and payload json`() {
        assertEquals(8, LeonardGarciaRegistry.integratedTokens.size)
        val symbols = LeonardGarciaRegistry.integratedTokens.map { it.symbol }.toSet()
        assertTrue(symbols.containsAll(setOf("ETH", "ANIKA", "USDC", "WETH", "cbBTC", "cbETH", "USDbC", "ELAMBO")))

        assertEquals(10, LeonardGarciaRegistry.allContracts.size)
        val contractNames = LeonardGarciaRegistry.allContracts.map { it.name }.toSet()
        assertTrue(
            contractNames.containsAll(
                setOf(
                    "AnikaToken",
                    "IPCollateralVault",
                    "AnikaTokenSale",
                    "AnikaStaking",
                    "AnikaNFT",
                    "AnikaRoyaltySplitter",
                    "ElectricLamborghini.sol",
                    "CoordinateRegistry.sol",
                )
            )
        )

        assertEquals(6, LeonardGarciaRegistry.bellevueInventory.size)
        assertEquals("BELLEVUE-REV-26", LeonardGarciaRegistry.bellevueInventory.first().stockTag)
        assertEquals(749_088L, LeonardGarciaRegistry.bellevueInventory.first().msrpUsd)

        val payloadJson = LeonardGarciaRegistry.buildAutomotiveIntentJson(
            vehicle = LeonardGarciaRegistry.bellevueInventory.first(),
            depositEth = "0.005",
            targetContractOrTreasury = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            electricLamborghiniContract = LeonardGarciaRegistry.ELECTRIC_LAMBORGHINI_DEFAULT,
            coordinateRegistryContract = LeonardGarciaRegistry.COORDINATE_REGISTRY_DEFAULT,
            buyerNote = "Bellevue Allocation Test",
        )
        val parsed = JSONObject(payloadJson)
        assertEquals("anika.automotive.intent.v1", parsed.getString("schema"))
        assertEquals("BELLEVUE-REV-26", parsed.getJSONObject("vehicleAllocation").getString("stockTag"))
        assertEquals("0.005", parsed.getJSONObject("onchainSettlement").getString("depositEth"))

        // 0.005 ETH = 5000000000000000 wei = 0x11c37937e08000
        assertEquals("0x11c37937e08000", LeonardGarciaRegistry.ethDecimalToWeiHex("0.005"))
        assertEquals("SYNTH1...9999", MeshKeyPrefsStore.maskApiKey("SYNTH123456789999"))
        assertEquals("1.5", HttpEtherscanAndMeshClient.formatTokenAmount(BigInteger("1500000000000000000"), 18, 4))
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `menu sidebar, mesh config, browser wallet tokens & deploy, automotive rwa, and sidebar ai work end to end`() {
        val watchedTokens = mutableListOf<String>()
        val sentTxs = mutableListOf<Triple<String?, String, String>>()
        val fakeWalletClient = object : WalletVerificationClient {
            override fun isCoinbaseWalletInstalled(): Boolean = true
            override fun isConnected(): Boolean = true
            override fun handleDeepLinkResponse(uri: Uri): Boolean = false
            override fun connectWallet(onResult: (Result<LinkedWalletAccount>) -> Unit) {
                onResult(
                    Result.success(
                        LinkedWalletAccount(
                            address = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                            chain = "eth",
                            networkId = 8453L,
                        )
                    )
                )
            }
            override fun signPersonalMessage(
                address: String,
                message: String,
                onResult: (Result<String>) -> Unit,
            ) {
                onResult(Result.success("0xsig"))
            }
            override fun sendTransaction(
                fromAddress: String,
                toAddress: String?,
                valueWeiHex: String,
                dataHex: String,
                chainId: Long,
                onResult: (Result<String>) -> Unit,
            ) {
                sentTxs += Triple(toAddress, valueWeiHex, dataHex)
                onResult(Result.success("0xdeadbeef00000000000000000000000000000000000000000000000000008453"))
            }
            override fun watchAsset(
                contractAddress: String,
                symbol: String,
                decimals: Int,
                imageUrl: String?,
                onResult: (Result<Boolean>) -> Unit,
            ) {
                watchedTokens += "$symbol:$contractAddress"
                onResult(Result.success(true))
            }
            override fun switchToBaseChain(onResult: (Result<Boolean>) -> Unit) {
                onResult(Result.success(true))
            }
            override fun disconnect() {}
        }

        val fakeEtherscanClient = object : EtherscanAndMeshClient {
            override suspend fun fetchMeshTelemetry(
                nodeId: String,
                customRpcUrl: String?,
                etherscanApiKey: String?,
            ): Result<BaseMeshTelemetry> = Result.success(
                BaseMeshTelemetry(
                    nodeId = nodeId,
                    blockNumber = 63_473_583L,
                    gasGwei = 0.0060,
                    ethUsdPrice = 3250.0,
                    isLiveSynced = true,
                )
            )

            override suspend fun fetchTokenBalancesAndContracts(
                ownerAddress: String,
                tokens: List<IntegratedTokenSpec>,
                contracts: List<LeonardContractSpec>,
                customRpcUrl: String?,
            ): Result<Pair<List<TokenBalanceSnapshot>, List<ContractVerificationSnapshot>>> {
                val tokenSnaps = tokens.map { spec ->
                    TokenBalanceSnapshot(
                        spec = spec,
                        rawBalance = "1000",
                        formattedBalance = "10.0 ${spec.symbol}",
                        usdValue = if (spec.symbol == "USDC") 10.0 else null,
                        contractHasBytecode = !spec.isNative,
                    )
                }
                val contractSnaps = contracts.map { c ->
                    ContractVerificationSnapshot(
                        spec = c,
                        hasBytecode = true,
                        bytecodeBytesCount = 1280,
                        statusLabel = "LIVE BYTECODE",
                    )
                }
                return Result.success(tokenSnaps to contractSnaps)
            }

            override suspend fun fetchEtherscanV2TxHistory(
                address: String,
                etherscanApiKey: String,
                limit: Int,
            ): Result<List<EtherscanTxSummary>> = Result.success(emptyList())

            override suspend fun fetchEtherscanV2ContractAbi(
                contractAddress: String,
                etherscanApiKey: String,
            ): Result<String> = Result.success("[{\"type\":\"function\",\"name\":\"reserveAllocation\"}]")
        }

        val fakeAiClient = object : MeshAiConciergeClient {
            override suspend fun askConcierge(
                userPrompt: String,
                meshTelemetry: BaseMeshTelemetry,
                linkedWalletAddress: String?,
                tokenSnapshots: List<TokenBalanceSnapshot>,
                selectedVehicle: BellevueLamborghiniVehicle?,
            ): Result<String> = Result.success(
                "Gemini Confirmed: Block #${meshTelemetry.blockNumber}, node ${meshTelemetry.nodeId}, vehicle ${selectedVehicle?.stockTag}."
            )
        }

        val mainVm = createViewModel(walletClient = fakeWalletClient)
        val meshStore = androidx.lifecycle.ViewModelStore()
        val meshVm = androidx.lifecycle.ViewModelProvider(
            meshStore,
            MeshBrowserViewModel.Factory(
                repository = repository,
                walletClient = fakeWalletClient,
                etherscanClient = fakeEtherscanClient,
                aiConciergeClient = fakeAiClient,
            ),
        )[MeshBrowserViewModel::class.java]

        try {
            composeRule.setContent {
                AnikaApp(viewModel = mainVm, meshViewModel = meshVm)
            }
            composeRule.waitForIdle()

            // 1. Configure Mesh & Keys dialog
            composeRule.onNodeWithTag("configure_mesh_keys_btn").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("etherscan_v2_key_input").performTextReplacement("TESTKEY9876543210ABCD")
            composeRule.onNodeWithTag("save_mesh_keys_btn").performClick()
            composeRule.waitForIdle()
            assertEquals("TESTKE...ABCD", meshVm.meshNodeConfig.value.etherscanKeyMasked)

            // 2. Open Menu & Wallet Sidebar -> Browser Wallet
            composeRule.onNodeWithTag("menu_wallet_sidebar_btn").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("sidebar_browser_wallet").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("browser_wallet_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("browser_wallet_screen")
                .performScrollToNode(hasTestTag("watch_token_anika_token"))
            composeRule.onNodeWithTag("watch_token_anika_token").performScrollTo().performClick()
            composeRule.waitForIdle()
            assertTrue(watchedTokens.any { it.startsWith("ANIKA:") })

            composeRule.onNodeWithTag("browser_wallet_screen")
                .performScrollToNode(hasTestTag("bw_tab_contracts"))
            composeRule.onNodeWithTag("bw_tab_contracts").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("browser_wallet_screen")
                .performScrollToNode(hasTestTag("deploy_elambo_btn"))
            composeRule.onNodeWithTag("deploy_elambo_btn").performScrollTo().performClick()
            composeRule.waitForIdle()
            assertTrue(sentTxs.any { it.first == null && it.third.startsWith("0x60806040") })

            // 3. Open Sidebar -> Automotive RWA Mesh (Bellevue Lamborghinis)
            composeRule.onNodeWithTag("menu_wallet_sidebar_btn").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("sidebar_automotive_rwa").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("automotive_rwa_screen")
                .performScrollToNode(hasTestTag("reserve_vehicle_BELLEVUE-SVJ-20"))
            composeRule.onNodeWithTag("reserve_vehicle_BELLEVUE-SVJ-20").performScrollTo().performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("automotive_rwa_screen")
                .performScrollToNode(hasTestTag("bind_rwa_contracts_btn"))
            composeRule.onNodeWithTag("bind_rwa_contracts_btn").performScrollTo().performClick()
            composeRule.onNodeWithTag("log_onchain_intent_btn").performScrollTo().performClick()
            composeRule.onNodeWithTag("ask_rwa_gemini_btn").performScrollTo().performClick()
            composeRule.waitForIdle()

            assertTrue(meshVm.automotiveRwaState.value.livePayloadJson.contains("BELLEVUE-SVJ-20"))
            assertTrue(
                meshVm.automotiveRwaState.value.aiConciergeDispatchText
                    ?.contains("BELLEVUE-SVJ-20") == true
            )

            // 4. Open Sidebar -> Sidebar AI Tab
            composeRule.onNodeWithTag("menu_wallet_sidebar_btn").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("sidebar_ai_studio").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("sidebar_ai_prompt_input").performTextReplacement("Verify Bellevue telemetry")
            composeRule.onNodeWithTag("sidebar_ai_send_btn").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Gemini Confirmed: Block #63473583, node ANIKA-GAR-SEA-01, vehicle BELLEVUE-SVJ-20.")
                .assertIsDisplayed()
        } finally {
            meshStore.clear()
        }
    }
}
