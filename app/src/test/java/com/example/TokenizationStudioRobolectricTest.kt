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
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.casino.CasinoAppScreen
import com.example.casino.CasinoViewModel
import com.example.casino.InMemoryCasinoChipStore
import com.example.data.model.AnikaSeedData
import com.example.tokenization.ClankerRightsAction
import com.example.tokenization.ContractRegistryAuditItem
import com.example.tokenization.CreatorRightsProposalRecord
import com.example.tokenization.GovernanceProposalStatus
import com.example.tokenization.InMemoryTokenizationStore
import com.example.tokenization.LiveTokenStatusReport
import com.example.tokenization.PrefsTokenizationStore
import com.example.tokenization.TokenStatusRpcClient
import com.example.tokenization.TokenizationChain
import com.example.tokenization.TokenizationGovernanceEngine
import com.example.tokenization.TokenizationStudioTab
import com.example.tokenization.TokenizationStudioViewModel
import com.example.tokenization.TokenizedAssetCategory
import com.example.tokenization.TokenizedAssetDraft
import com.example.tokenization.TokenizedAssetStandard
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.EthPriceQuote
import com.example.wallet.LeonardContractSpec
import com.example.wallet.LinkedWalletAccount
import com.example.wallet.LiveContractTokenTelemetry
import com.example.wallet.RpcNodePingProbeResult
import com.example.wallet.TokenCollateralCheckResult
import com.example.wallet.WalletVerificationClient
import com.example.web3.InMemoryIpCollateralWalletStore
import com.example.web3.Web3IpCollateralViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal
import java.math.BigInteger
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class TokenizationStudioRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeTokenStatusRpcClient(
        private val deployed: Boolean = true,
        private val auditDeployed: Boolean = true,
    ) : TokenStatusRpcClient {
        override suspend fun inspectTokenStatus(
            chain: TokenizationChain,
            tokenAddress: String,
            walletAddress: String?,
            customRpcUrl: String?,
        ): Result<LiveTokenStatusReport> = Result.success(
            LiveTokenStatusReport(
                chainId = chain.chainId,
                chainName = chain.displayName,
                tokenAddress = tokenAddress,
                deployed = deployed,
                bytecodeBytes = if (deployed) 4096 else 0,
                name = if (deployed) "Anika Token" else null,
                symbol = if (deployed) "ANIKA" else null,
                decimals = if (deployed) 18 else null,
                totalSupplyRaw = if (deployed) "1000000000000000000000000" else null,
                totalSupplyFormatted = if (deployed) "1000000 ANIKA" else null,
                ownerAddress = if (deployed) AnikaSeedData.VALIDATOR_TREASURY_ADDRESS else null,
                walletBalanceRaw = if (deployed) "250000000000000000000" else null,
                walletBalanceFormatted = if (deployed) "250 ANIKA" else null,
                explorerUrl = "${chain.explorerBaseUrl}/${if (deployed) "token" else "address"}/$tokenAddress",
                rpcEndpoint = chain.defaultRpcUrl,
                checkedAtUtc = "2026-12-27T00:00:00Z",
            ),
        )

        override suspend fun auditContract(
            spec: LeonardContractSpec,
            chain: TokenizationChain,
        ): Result<ContractRegistryAuditItem> = Result.success(
            ContractRegistryAuditItem(
                spec = spec,
                hasBytecode = auditDeployed,
                bytecodeBytes = if (auditDeployed) 2048 else 0,
                ownerAddress = if (auditDeployed) AnikaSeedData.VALIDATOR_TREASURY_ADDRESS else null,
                lastCheckedUtc = "2026-12-27T00:00:00Z",
            ),
        )
    }

    private class FakeTokenWalletClient(
        private val installed: Boolean = true,
        private var connected: Boolean = true,
        private val txHash: String = "0x" + "cd".repeat(32),
    ) : WalletVerificationClient {
        var lastToAddress: String? = null
        var lastDataHex: String? = null
        var lastChainId: Long? = null

        override fun isCoinbaseWalletInstalled(): Boolean = installed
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
                    ),
                ),
            )
        }

        override fun signPersonalMessage(
            address: String,
            message: String,
            onResult: (Result<String>) -> Unit,
        ) {
            onResult(Result.success("0x" + "11".repeat(65)))
        }

        override fun sendTransaction(
            fromAddress: String,
            toAddress: String?,
            valueWeiHex: String,
            dataHex: String,
            chainId: Long,
            onResult: (Result<String>) -> Unit,
        ) {
            lastToAddress = toAddress
            lastDataHex = dataHex
            lastChainId = chainId
            onResult(Result.success(txHash))
        }

        override fun watchAsset(
            contractAddress: String,
            symbol: String,
            decimals: Int,
            imageUrl: String?,
            onResult: (Result<Boolean>) -> Unit,
        ) {
            onResult(Result.success(true))
        }

        override fun disconnect() {
            connected = false
        }
    }

    private class FakeWeb3BaseRpcClient : BaseRpcClient {
        override suspend fun fetchAddressTelemetry(address: String, customRpcUrl: String?) =
            Result.success(
                BaseAddressRpcTelemetry(
                    address = address,
                    ethBalanceFormatted = "1.0000 ETH",
                    ethBalanceDecimal = BigDecimal("1.0000"),
                    txCount = 10,
                    eip7702DelegatedTo = null,
                    rpcEndpoint = "https://mainnet.base.org",
                ),
            )

        override suspend fun fetchEthUsdPrice(customRpcUrl: String?) =
            Result.success(EthPriceQuote(3200.0, "1", 1700000000L, "fake", "https://mainnet.base.org"))

        override suspend fun verifyTransaction(txHash: String, customRpcUrl: String?) =
            Result.success(
                BaseTxVerificationResult(
                    txHash = txHash,
                    isIndexed = true,
                    statusLabel = "CONFIRMED",
                    blockNumber = 28_000_000L,
                    fromAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                    toAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                    valueEthFormatted = "0 ETH",
                    gasUsed = 42_000L,
                    baseScanUrl = "https://basescan.org/tx/$txHash",
                    rpcEndpoint = "https://mainnet.base.org",
                ),
            )

        override suspend fun fetchContractAndTokenLiveTelemetry(
            contractAddress: String,
            ownerAddress: String,
            standard: String,
            defaultDecimals: Int,
            isNative: Boolean,
            customRpcUrl: String?,
        ) = Result.success(
            LiveContractTokenTelemetry(
                contractAddress = contractAddress,
                ownerAddress = ownerAddress,
                blockNumber = 28_000_000L,
                hasBytecode = true,
                bytecodeBytes = 2048,
                balanceRaw = "100",
                totalSupplyRaw = "10000",
                decimals = defaultDecimals,
                rpcEndpoint = "https://mainnet.base.org",
            ),
        )

        override suspend fun verifyTokenCollateral(
            contractAddress: String,
            ownerAddress: String,
            tokenId: String,
            standard: String,
            customRpcUrl: String?,
        ) = Result.success(
            TokenCollateralCheckResult(
                contractAddress = contractAddress,
                ownerAddress = ownerAddress,
                standard = standard,
                tokenId = tokenId,
                balanceRaw = "1",
                isVerifiedHolder = true,
                ownerOfTokenAddress = ownerAddress,
                contractHasBytecode = true,
                rpcEndpoint = "https://mainnet.base.org",
            ),
        )

        override suspend fun pingEndpoint(rpcUrl: String) =
            RpcNodePingProbeResult(rpcUrl, true, 40L, 200, 28_000_000L)
    }

    @Test
    fun governanceEngine_encodesSelectorsCalldataAndBlocksZeroAddress() {
        val token = AnikaSeedData.ANIKA_TOKEN_ADDRESS
        val admin = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS

        assertEquals("0x18160ddd", TokenizationGovernanceEngine.functionSelectorHex("totalSupply()"))

        ClankerRightsAction.entries.forEach { action ->
            val data = TokenizationGovernanceEngine.buildCreatorRightsCalldata(
                action = action,
                tokenAddress = token,
                newAdminAddress = if (action.requiresNewAdmin) admin else "",
            )
            val expectedSelector = TokenizationGovernanceEngine.functionSelectorHex(action.functionSignature)
            assertTrue("Missing selector for $action", data.startsWith(expectedSelector))
            val expectedLength = if (action.requiresNewAdmin) 10 + 128 else 10 + 64
            assertEquals("Unexpected calldata length for $action", expectedLength, data.length)
        }

        val threwForZeroToken = runCatching {
            TokenizationGovernanceEngine.buildCreatorRightsCalldata(
                ClankerRightsAction.ACCEPT_TRANSFER,
                TokenizationGovernanceEngine.ZERO_ADDRESS,
            )
        }.isFailure
        assertTrue(threwForZeroToken)

        val threwForZeroAdmin = runCatching {
            TokenizationGovernanceEngine.buildCreatorRightsCalldata(
                ClankerRightsAction.PROPOSE_TRANSFER,
                token,
                TokenizationGovernanceEngine.ZERO_ADDRESS,
            )
        }.isFailure
        assertTrue(threwForZeroAdmin)
    }

    @Test
    fun governanceEngine_buildsProvenanceHashMetadataAndDecoders() {
        val sha = TokenizationGovernanceEngine.computeProvenanceSha256(
            title = "Anika Master #1",
            category = TokenizedAssetCategory.AUDIO_MASTER,
            standard = TokenizedAssetStandard.ERC721,
            contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            tokenId = "1",
            ownerWallet = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            valuationUsd = 100_000.0,
            royaltyBps = 1000,
        )
        assertTrue(sha.startsWith("0x") && sha.length == 66)

        val metaJson = TokenizationGovernanceEngine.buildMetadataJson(
            title = "Anika Master #1",
            category = TokenizedAssetCategory.AUDIO_MASTER,
            standard = TokenizedAssetStandard.ERC721,
            contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            tokenId = "1",
            symbol = "ANIKA-IP",
            ownerWallet = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            valuationUsd = 100_000.0,
            incomingRoyaltyBps = 1000,
            provenanceSha256 = sha,
            notes = "Signed docket",
        )
        val json = JSONObject(metaJson)
        assertEquals(1000, json.getInt("seller_fee_basis_points"))
        assertEquals(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, json.getString("fee_recipient"))
        val attrs = json.getJSONArray("attributes")
        var creatorPaidOut: String? = null
        for (i in 0 until attrs.length()) {
            val attr = attrs.getJSONObject(i)
            if (attr.getString("trait_type") == "Creator Paid Out (%)") {
                creatorPaidOut = attr.getString("value")
            }
        }
        assertEquals("0.00", creatorPaidOut)

        // ABI dynamic string decoding ("ANIKA")
        val textBytes = "ANIKA".toByteArray(StandardCharsets.UTF_8)
        val offsetWord = "0000000000000000000000000000000000000000000000000000000000000020"
        val lengthWord = textBytes.size.toString(16).padStart(64, '0')
        val contentWord = textBytes.joinToString("") { "%02x".format(it) }.padEnd(64, '0')
        assertEquals("ANIKA", TokenizationGovernanceEngine.decodeAbiString("0x$offsetWord$lengthWord$contentWord"))

        // ABI address decoding
        val paddedAddr = "0x" + AnikaSeedData.ANIKA_TOKEN_ADDRESS.removePrefix("0x").padStart(64, '0')
        assertTrue(
            AnikaSeedData.ANIKA_TOKEN_ADDRESS.equals(
                TokenizationGovernanceEngine.decodeAbiAddress(paddedAddr),
                ignoreCase = true,
            ),
        )
        assertNull(TokenizationGovernanceEngine.decodeAbiAddress("0x" + "0".repeat(64)))

        assertEquals(
            "123.45 ANIKA",
            TokenizationGovernanceEngine.formatRawUnits(BigInteger("123450000000000000000"), 18, "ANIKA"),
        )
        assertEquals("0 ANIKA", TokenizationGovernanceEngine.formatRawUnits(BigInteger.ZERO, 18, "ANIKA"))
    }

    @Test
    fun prefsStore_roundTripsProposalsAndDrafts() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val store = PrefsTokenizationStore(context)

        val proposal = CreatorRightsProposalRecord(
            id = "CRV5-TEST01",
            action = ClankerRightsAction.PROPOSE_TRANSFER,
            chainId = 8453L,
            tokenAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
            newAdminAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            calldataHex = "0xabcdef",
            eip681Uri = "ethereum:${AnikaSeedData.ANIKA_TOKEN_ADDRESS}@8453?value=0&data=0xabcdef",
            status = GovernanceProposalStatus.STAGED_LOCAL,
            createdAtUtc = "2026-12-27T00:00:00Z",
            notes = "Round-trip test",
        )
        store.saveProposals(listOf(proposal))
        val loadedProposals = store.loadProposals()
        assertEquals(1, loadedProposals.size)
        assertEquals("CRV5-TEST01", loadedProposals.first().id)
        assertEquals(ClankerRightsAction.PROPOSE_TRANSFER, loadedProposals.first().action)

        val draft = TokenizedAssetDraft(
            id = "TOK-TEST01",
            title = "Patent Docket #99",
            category = TokenizedAssetCategory.PATENT_DOCKET,
            standard = TokenizedAssetStandard.ERC1155,
            contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            tokenId = "99",
            symbol = "ANIKA-PAT",
            ownerWallet = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            valuationUsd = 250_000.0,
            borrowingBaseUsd = 125_000.0,
            incomingRoyaltyBps = 750,
            provenanceSha256 = "0x" + "aa".repeat(32),
            metadataJson = "{\"name\":\"Patent Docket #99\"}",
            sentToCollateralWallet = true,
            createdAtUtc = "2026-12-27T00:00:00Z",
            notes = "Saved",
        )
        store.saveTokenizedAssets(listOf(draft))
        val loadedDrafts = store.loadTokenizedAssets()
        assertEquals(1, loadedDrafts.size)
        assertEquals("TOK-TEST01", loadedDrafts.first().id)
        assertTrue(loadedDrafts.first().sentToCollateralWallet)
        assertEquals(750, loadedDrafts.first().incomingRoyaltyBps)
    }

    @Test
    fun viewModel_inspectsAuditsStagesSubmitsAndCreatesDraft() = runTest {
        val fakeWallet = FakeTokenWalletClient()
        val vm = TokenizationStudioViewModel(
            store = InMemoryTokenizationStore(),
            rpcClient = FakeTokenStatusRpcClient(deployed = true, auditDeployed = true),
            walletClient = fakeWallet,
        )

        vm.inspectLiveToken()
        advanceUntilIdle()
        val report = vm.state.value.liveTokenReport
        assertNotNull(report)
        assertTrue(report!!.deployed)
        assertEquals("ANIKA", report.symbol)

        val undeployedVm = TokenizationStudioViewModel(
            store = InMemoryTokenizationStore(),
            rpcClient = FakeTokenStatusRpcClient(deployed = false),
            walletClient = fakeWallet,
        )
        undeployedVm.inspectLiveToken()
        advanceUntilIdle()
        assertFalse(undeployedVm.state.value.liveTokenReport!!.deployed)

        vm.auditAllRegistryContracts()
        advanceUntilIdle()
        assertTrue(vm.state.value.registryAudits.isNotEmpty())
        assertTrue(vm.state.value.registryAudits.all { it.hasBytecode == true })

        val stagedOk = vm.stageCreatorRightsProposal(
            action = ClankerRightsAction.PROPOSE_TRANSFER,
            tokenAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
            newAdminAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            notes = "Migrate admin",
        )
        assertTrue(stagedOk)
        val proposalId = vm.state.value.rightsProposals.first().id
        vm.submitProposalToWallet(proposalId)
        val submitted = vm.state.value.rightsProposals.first { it.id == proposalId }
        assertEquals(GovernanceProposalStatus.TX_SUBMITTED, submitted.status)
        assertEquals("0x" + "cd".repeat(32), submitted.walletTxHash)
        assertEquals(8453L, fakeWallet.lastChainId)

        val draftOk = vm.createTokenizedAssetDraft(
            title = "Studio Master Alpha",
            category = TokenizedAssetCategory.AUDIO_MASTER,
            standard = TokenizedAssetStandard.ERC721,
            contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            tokenId = "7",
            symbol = "ANIKA-IP",
            valuationUsd = 100_000.0,
            incomingRoyaltyPercent = 12.5,
            notes = "Original master",
        )
        assertTrue(draftOk)
        val draft = vm.state.value.tokenizedAssets.first()
        assertEquals(1250, draft.incomingRoyaltyBps)
        assertEquals(50_000.0, draft.borrowingBaseUsd, 0.01)

        vm.markSentToCollateralWallet(draft.id)
        assertTrue(vm.state.value.tokenizedAssets.first().sentToCollateralWallet)
    }

    @Test
    fun composeFlow_opensFromLobbySwitchesTabsAndHandsOffToCollateralWallet() {
        val casinoVm = CasinoViewModel(chipStore = InMemoryCasinoChipStore())
        val web3Vm = Web3IpCollateralViewModel(
            store = InMemoryIpCollateralWalletStore(),
            walletClient = FakeTokenWalletClient(),
            rpcClient = FakeWeb3BaseRpcClient(),
        )
        val tokenVm = TokenizationStudioViewModel(
            store = InMemoryTokenizationStore(),
            rpcClient = FakeTokenStatusRpcClient(deployed = true, auditDeployed = true),
            walletClient = FakeTokenWalletClient(),
        )

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                CasinoAppScreen(
                    viewModel = casinoVm,
                    web3ViewModel = web3Vm,
                    tokenizationViewModel = tokenVm,
                )
            }
        }

        composeRule.onNodeWithTag("casino_lobby_screen")
            .performScrollToNode(hasTestTag("lobby_open_tokenization_btn"))
        composeRule.onNodeWithTag("lobby_open_tokenization_btn").performClick()
        composeRule.onNodeWithTag("tokenization_studio_screen").assertIsDisplayed()

        // Inspect live token
        composeRule.onNodeWithTag("token_inspect_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("token_live_report_panel").assertIsDisplayed()
        composeRule.onNodeWithText("DEPLOYED CONTRACT (4096 bytes)").assertIsDisplayed()

        // Registry tab
        composeRule.onNodeWithTag("token_tab_${TokenizationStudioTab.REGISTRY.name}").performClick()
        composeRule.onNodeWithTag("token_audit_all_btn").assertIsDisplayed()

        // Clanker V5 Rights tab
        composeRule.onNodeWithTag("token_tab_${TokenizationStudioTab.CLANKER_RIGHTS.name}").performClick()
        composeRule.onNodeWithTag("clanker_admin_input").performTextInput(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
        composeRule.onNodeWithTag("clanker_stage_btn").performClick()
        composeRule.waitForIdle()
        val stagedProposalId = tokenVm.state.value.rightsProposals.first().id
        composeRule.onNodeWithTag("token_studio_list")
            .performScrollToNode(hasTestTag("clanker_proposal_$stagedProposalId"))
        composeRule.onNodeWithTag("clanker_proposal_$stagedProposalId").assertIsDisplayed()

        // Tokenize IP tab & handoff to Web3 IP Collateral Wallet
        composeRule.onNodeWithTag("token_tab_${TokenizationStudioTab.TOKENIZE_IP.name}").performClick()
        composeRule.onNodeWithTag("tokenize_title_input").performTextInput("Electric Lambo Deed")
        composeRule.onNodeWithTag("token_studio_list")
            .performScrollToNode(hasTestTag("tokenize_create_btn"))
        composeRule.onNodeWithTag("tokenize_create_btn").performClick()
        composeRule.waitForIdle()

        val draftId = tokenVm.state.value.tokenizedAssets.first().id
        composeRule.onNodeWithTag("token_studio_list")
            .performScrollToNode(hasTestTag("send_to_collateral_$draftId"))
        composeRule.onNodeWithTag("send_to_collateral_$draftId").performClick()
        composeRule.waitForIdle()

        // Should have routed into Web3 IP Collateral Wallet with the new asset added
        composeRule.onNodeWithTag("web3_ip_collateral_screen").assertIsDisplayed()
        assertEquals(1, web3Vm.state.value.records.size)
        assertEquals("Electric Lambo Deed", web3Vm.state.value.records.first().title)
        assertTrue(tokenVm.state.value.tokenizedAssets.first().sentToCollateralWallet)
    }
}
