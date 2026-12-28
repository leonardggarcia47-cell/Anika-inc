package com.example

import android.content.Context
import android.net.Uri
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.AnikaSeedData
import com.example.data.repository.AnikaRepository
import com.example.ui.MeshBrowserViewModel
import com.example.ui.WalletVerificationUiState
import com.example.ui.screens.BrowserWalletScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseMeshTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.ContractTemplateType
import com.example.wallet.ContractVerificationSnapshot
import com.example.wallet.EthPriceQuote
import com.example.wallet.EtherscanAndMeshClient
import com.example.wallet.EtherscanTxSummary
import com.example.wallet.IntegratedTokenSpec
import com.example.wallet.LeonardContractSpec
import com.example.wallet.LeonardGarciaRegistry
import com.example.wallet.LinkedWalletAccount
import com.example.wallet.MeshNodeConfig
import com.example.wallet.SmartContractDeploySkill
import com.example.wallet.SmartContractDeploySkillEngine
import com.example.wallet.SmartContractSkillGeneratorClient
import com.example.wallet.TokenBalanceSnapshot
import com.example.wallet.WalletVerificationClient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
@Config(sdk = [36])
class SmartContractDeploySkillRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository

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
        database.close()
    }

    @Test
    fun predictCreateAddress_matchesEthereumYellowPaperVectors() {
        val sender = "0x6ac7ea33f8831ea9dcc53393aaa88b25a785dbf0"
        val addrNonce0 = SmartContractDeploySkillEngine.predictCreateAddress(sender, 0L)
        val addrNonce1 = SmartContractDeploySkillEngine.predictCreateAddress(sender, 1L)
        assertTrue(addrNonce0.equals("0xcd234a471b72ba2f1ccf0a70fcaba648a5eecd8d", ignoreCase = true))
        assertTrue(addrNonce1.equals("0x343c43a37d37dff08ae8c4a11544c718abb4fcf8", ignoreCase = true))
    }

    @Test
    fun preflightEngine_validatesBytecodeGasGateAndCloudRoundTrip() {
        val skill = SmartContractDeploySkillEngine.fromTemplate(
            template = ContractTemplateType.GARCIA_AUDIO_IP_NFT,
            ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            userId = "uid-test-1",
        )
        val passReport = SmartContractDeploySkillEngine.runPreflight(
            skill = skill,
            deployerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            deployerNonce = 7L,
            currentGasGwei = 0.02,
            ethUsdPrice = 2600.0,
        )
        assertTrue(passReport.isReadyToDeploy)
        assertEquals("PREFLIGHT PASS", passReport.statusLabel)

        val badCodeReport = SmartContractDeploySkillEngine.runPreflight(
            skill = skill.copy(bytecodeHex = "0x60806"),
            deployerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            deployerNonce = 7L,
            currentGasGwei = 0.02,
            ethUsdPrice = 2600.0,
        )
        assertFalse(badCodeReport.isReadyToDeploy)
        assertEquals("BYTECODE INVALID", badCodeReport.statusLabel)

        val highGasReport = SmartContractDeploySkillEngine.runPreflight(
            skill = skill,
            deployerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            deployerNonce = 7L,
            currentGasGwei = 0.15,
            ethUsdPrice = 2600.0,
        )
        assertFalse(highGasReport.isReadyToDeploy)
        assertEquals("GAS GATE HOLD", highGasReport.statusLabel)

        val cloudSkill = SmartContractDeploySkillEngine.toCloudTradingSkill(
            skill = skill,
            userId = "uid-test-1",
            ethSpotUsd = 2600.0,
        )
        assertEquals("BASE/DEPLOY", cloudSkill.pair)
        assertTrue(SmartContractDeploySkillEngine.isContractDeploySkill(cloudSkill))

        val restored = SmartContractDeploySkillEngine.fromCloudTradingSkill(
            cloudSkill = cloudSkill,
            deployerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        )
        assertEquals(ContractTemplateType.GARCIA_AUDIO_IP_NFT, restored.templateType)
        assertEquals(skill.contractName, restored.contractName)
    }

    @Test
    fun viewModel_synthesizesPreflightsAndDeploysOrStagesInRoom() = runBlocking {
        var dispatchedToAddress: String? = "NOT_SET"
        var dispatchedChainId = 0L
        var walletInstalled = true

        val fakeWallet = object : WalletVerificationClient {
            override fun isCoinbaseWalletInstalled(): Boolean = walletInstalled
            override fun isConnected(): Boolean = true
            override fun handleDeepLinkResponse(uri: Uri): Boolean = false
            override fun connectWallet(onResult: (Result<LinkedWalletAccount>) -> Unit) {}
            override fun signPersonalMessage(
                address: String,
                message: String,
                onResult: (Result<String>) -> Unit,
            ) {}
            override fun sendTransaction(
                fromAddress: String,
                toAddress: String?,
                valueWeiHex: String,
                dataHex: String,
                chainId: Long,
                onResult: (Result<String>) -> Unit,
            ) {
                dispatchedToAddress = toAddress
                dispatchedChainId = chainId
                onResult(Result.success("0xaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"))
            }
            override fun disconnect() {}
        }

        val fakeRpc = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(
                address: String,
                customRpcUrl: String?,
            ): Result<BaseAddressRpcTelemetry> = Result.success(
                BaseAddressRpcTelemetry(
                    address = address,
                    ethBalanceFormatted = "1.2 ETH",
                    ethBalanceDecimal = BigDecimal("1.2"),
                    txCount = 42,
                    eip7702DelegatedTo = AnikaSeedData.EIP7702_DELEGATE_ADDRESS,
                    rpcEndpoint = "https://mainnet.base.org",
                )
            )
            override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> =
                Result.success(EthPriceQuote(2650.0, "1", 1796000000L, "Mock", "https://mainnet.base.org"))
        }

        val fakeEtherscan = object : EtherscanAndMeshClient {
            override suspend fun fetchMeshTelemetry(
                nodeId: String,
                customRpcUrl: String?,
                etherscanApiKey: String?,
            ): Result<BaseMeshTelemetry> = Result.success(
                BaseMeshTelemetry(
                    nodeId = nodeId,
                    blockNumber = 55000123L,
                    gasGwei = 0.015,
                    ethUsdPrice = 2650.0,
                    isLiveSynced = true,
                )
            )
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

        val fakeGenerator = object : SmartContractSkillGeneratorClient {
            override suspend fun generateDeploySkill(
                operatorGoal: String,
                templateHint: ContractTemplateType?,
                deployerAddress: String,
                telemetry: BaseMeshTelemetry,
                userId: String,
            ): Result<SmartContractDeploySkill> {
                return Result.success(
                    SmartContractDeploySkillEngine.fromTemplate(
                        template = ContractTemplateType.ANIKA_ROYALTY_SPLITTER,
                        ownerAddress = deployerAddress,
                        contractName = "GarciaPartnerSplitter",
                        symbolOrTag = "GSPLIT",
                        userId = userId,
                    ).copy(id = "cskill-ai-1", title = "Deploy GarciaPartnerSplitter (AI)")
                )
            }
        }

        val vm = MeshBrowserViewModel(
            repository = repository,
            walletClient = fakeWallet,
            etherscanClient = fakeEtherscan,
            baseRpcClient = fakeRpc,
            contractSkillGenerator = fakeGenerator,
        )

        vm.synthesizeContractDeploySkill(
            goal = "Create a Base 8453 royalty splitter for Garcia Sounds",
            ownerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            userId = "user-123",
        )
        repeat(5) {
            Thread.sleep(40)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }

        assertEquals("GarciaPartnerSplitter", vm.contractSkillState.value.activeSkill.contractName)
        vm.runContractSkillPreflight(LeonardGarciaRegistry.VALIDATOR_ADDRESS)
        repeat(5) {
            Thread.sleep(40)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
        assertEquals(42L, vm.contractSkillState.value.deployerNonce)
        val predicted42 = SmartContractDeploySkillEngine.predictCreateAddress(
            LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            42L,
        )
        assertEquals(predicted42, vm.contractSkillState.value.preflightReport.predictedContractAddress)

        vm.executeContractDeploySkill(LeonardGarciaRegistry.VALIDATOR_ADDRESS)
        repeat(5) {
            Thread.sleep(40)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
        assertNull(dispatchedToAddress)
        assertEquals(8453L, dispatchedChainId)

        walletInstalled = false
        vm.selectContractTemplate(ContractTemplateType.ANIKA_ERC20_TOKEN, LeonardGarciaRegistry.VALIDATOR_ADDRESS)
        vm.executeContractDeploySkill(LeonardGarciaRegistry.VALIDATOR_ADDRESS)
        repeat(5) {
            Thread.sleep(40)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }

        val records = repository.onchainDeploymentsFlow.first()
        assertTrue(records.any { it.status == "DISPATCHED_TO_COINBASE_WALLET" && it.contractOrTokenAddress == predicted42 })
        assertTrue(records.any { it.status == "STAGED_SKILL_DEPLOY" && it.recordType == "CONTRACT_DEPLOY_SKILL" })
    }

    @Test
    fun browserWalletContractsTab_rendersAndInteractsWithSmartContractSkillCard() {
        val fakeGenerator = object : SmartContractSkillGeneratorClient {
            override suspend fun generateDeploySkill(
                operatorGoal: String,
                templateHint: ContractTemplateType?,
                deployerAddress: String,
                telemetry: BaseMeshTelemetry,
                userId: String,
            ): Result<SmartContractDeploySkill> {
                return Result.success(
                    SmartContractDeploySkillEngine.fromTemplate(
                        template = ContractTemplateType.GARCIA_AUDIO_IP_NFT,
                        ownerAddress = deployerAddress,
                        contractName = "RevolutionMasterNFT",
                        symbolOrTag = "REV721",
                    )
                )
            }
        }
        val vm = MeshBrowserViewModel(
            repository = repository,
            contractSkillGenerator = fakeGenerator,
        )

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                val browserState = vm.browserWalletState.collectAsStateWithLifecycle().value
                val skillState = vm.contractSkillState.collectAsStateWithLifecycle().value
                val deployments = vm.onchainDeployments.collectAsStateWithLifecycle().value
                BrowserWalletScreen(
                    browserState = browserState,
                    walletState = WalletVerificationUiState(),
                    meshConfig = MeshNodeConfig(),
                    deployments = deployments,
                    onConnectCoinbaseWallet = {},
                    onDisconnectCoinbaseWallet = {},
                    onSwitchToBaseChain = {},
                    onRefreshPortfolio = {},
                    onIntegrateToken = {},
                    onIntegrateAllTokens = {},
                    onSendBaseTx = { _, _, _, _ -> },
                    onDeployContract = { _, _ -> },
                    onFetchEtherscanTxs = {},
                    onInspectContractAbi = {},
                    onDismissAbi = {},
                    onUpdateBrowserUrl = {},
                    onOpenInCoinbaseDappBrowser = {},
                    onCopyText = { _, _ -> },
                    onOpenExternalUrl = {},
                    contractSkillState = skillState,
                    isCloudSignedIn = true,
                    onSelectContractTemplate = { template ->
                        vm.selectContractTemplate(template, LeonardGarciaRegistry.VALIDATOR_ADDRESS)
                    },
                    onUpdateContractSkillDraft = { name, sym, code, goal, gas ->
                        vm.updateContractSkillDraft(name, sym, code, goal, gas, LeonardGarciaRegistry.VALIDATOR_ADDRESS)
                    },
                    onSynthesizeContractSkill = { goal ->
                        vm.synthesizeContractDeploySkill(goal, LeonardGarciaRegistry.VALIDATOR_ADDRESS, "u1")
                    },
                    onRunContractPreflight = {
                        vm.runContractSkillPreflight(LeonardGarciaRegistry.VALIDATOR_ADDRESS)
                    },
                    onExecuteContractSkillDeploy = {
                        vm.executeContractDeploySkill(LeonardGarciaRegistry.VALIDATOR_ADDRESS)
                    },
                    onSyncContractSkillToCloud = {},
                    onDismissContractSkillFeedback = vm::dismissContractSkillFeedback,
                )
            }
        }

        composeRule.onNodeWithTag("bw_tab_contracts").performClick()
        composeRule.onNodeWithTag("smart_contract_skill_card").assertIsDisplayed()
        composeRule.onNodeWithTag("contract_preflight_badge").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("contract_predicted_address_text").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("contract_skill_goal_input")
            .performScrollTo()
            .performTextReplacement("Deploy Revolution Audio Master IP NFT")
        composeRule.onNodeWithTag("synthesize_contract_skill_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals("RevolutionMasterNFT", vm.contractSkillState.value.activeSkill.contractName)
        composeRule.onNodeWithTag("execute_contract_skill_deploy_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
    }
}
