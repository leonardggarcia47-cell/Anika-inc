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
import com.example.casino.CasinoViewModel
import com.example.casino.InMemoryCasinoChipStore
import com.example.data.model.AnikaSeedData
import com.example.platform.AnikaPlatformHubScreen
import com.example.platform.AnikaPlatformHubViewModel
import com.example.platform.ConnectionStatus
import com.example.platform.PlatformDiagnosticsEngine
import com.example.platform.PlatformResetEngine
import com.example.platform.PlatformResetOptions
import com.example.platform.PlatformTab
import com.example.tokenization.ClankerRightsAction
import com.example.tokenization.ContractRegistryAuditItem
import com.example.tokenization.InMemoryTokenizationStore
import com.example.tokenization.LiveTokenStatusReport
import com.example.tokenization.TokenStatusRpcClient
import com.example.tokenization.TokenizationChain
import com.example.tokenization.TokenizationStudioTab
import com.example.tokenization.TokenizationStudioViewModel
import com.example.tokenization.TokenizedAssetCategory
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
import com.example.web3.AutomationConfig
import com.example.web3.InMemoryIpCollateralWalletStore
import com.example.web3.IpCollateralCategory
import com.example.web3.IpTokenStandard
import com.example.web3.Web3IpCollateralViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class AnikaPlatformConsolidationRobolectricTest {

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

    private class FakeBaseRpc(
        private val reachable: Boolean = true,
    ) : BaseRpcClient {
        override suspend fun fetchAddressTelemetry(address: String, customRpcUrl: String?) =
            Result.success(
                BaseAddressRpcTelemetry(
                    address = address,
                    ethBalanceFormatted = "1.0 ETH",
                    ethBalanceDecimal = BigDecimal.ONE,
                    txCount = 12,
                    eip7702DelegatedTo = null,
                    rpcEndpoint = customRpcUrl ?: "https://mainnet.base.org",
                ),
            )

        override suspend fun fetchEthUsdPrice(customRpcUrl: String?) =
            Result.success(EthPriceQuote(3200.0, "1", 1700000000L, "fake", "https://mainnet.base.org"))

        override suspend fun fetchGasPriceWeiHex(customRpcUrl: String?) =
            Result.success("0x2faf080")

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
                bytecodeBytes = 1024,
                balanceRaw = "100",
                totalSupplyRaw = "1000",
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

        override suspend fun pingEndpoint(rpcUrl: String) = RpcNodePingProbeResult(
            endpointUrl = rpcUrl,
            isSuccess = reachable,
            latencyMs = 35L,
            httpStatus = if (reachable) 200 else 503,
            blockNumber = if (reachable) 28_450_000L else null,
            errorMessage = if (reachable) null else "Simulated outage",
        )
    }

    private class FakeTokenRpc(
        private val reachable: Boolean = true,
    ) : TokenStatusRpcClient {
        override suspend fun inspectTokenStatus(
            chain: TokenizationChain,
            tokenAddress: String,
            walletAddress: String?,
            customRpcUrl: String?,
        ): Result<LiveTokenStatusReport> = if (reachable) {
            Result.success(
                LiveTokenStatusReport(
                    chainId = chain.chainId,
                    chainName = chain.displayName,
                    tokenAddress = tokenAddress,
                    deployed = true,
                    bytecodeBytes = 2048,
                    name = "Anika Token",
                    symbol = "ANIKA",
                    decimals = 18,
                    totalSupplyRaw = "1000000",
                    totalSupplyFormatted = "1000000 ANIKA",
                    ownerAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                    walletBalanceRaw = "100",
                    walletBalanceFormatted = "100 ANIKA",
                    explorerUrl = "${chain.explorerBaseUrl}/token/$tokenAddress",
                    rpcEndpoint = chain.defaultRpcUrl,
                    checkedAtUtc = "2026-12-27T00:00:00Z",
                ),
            )
        } else {
            Result.failure(IllegalStateException("BSC unreachable"))
        }

        override suspend fun auditContract(
            spec: LeonardContractSpec,
            chain: TokenizationChain,
        ): Result<ContractRegistryAuditItem> = Result.success(
            ContractRegistryAuditItem(spec = spec, hasBytecode = true, bytecodeBytes = 1024),
        )
    }

    private class FakeWallet(
        private val installed: Boolean = true,
        private var connected: Boolean = true,
    ) : WalletVerificationClient {
        override fun isCoinbaseWalletInstalled(): Boolean = installed
        override fun isConnected(): Boolean = connected
        override fun handleDeepLinkResponse(uri: Uri): Boolean = false
        override fun connectWallet(onResult: (Result<LinkedWalletAccount>) -> Unit) {
            connected = true
            onResult(Result.success(LinkedWalletAccount(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, "eth", 8453L)))
        }
        override fun signPersonalMessage(address: String, message: String, onResult: (Result<String>) -> Unit) {
            onResult(Result.success("0x" + "11".repeat(65)))
        }
        override fun disconnect() {
            connected = false
        }
    }

    @Test
    fun diagnosticsEngine_checksAllConnectionsAndSurfacesFirebaseMismatch() = runTest {
        val context: Context = ApplicationProvider.getApplicationContext()
        val results = PlatformDiagnosticsEngine.runAllChecks(
            context = context,
            rpcClient = FakeBaseRpc(reachable = true),
            tokenRpcClient = FakeTokenRpc(reachable = true),
            walletClient = FakeWallet(installed = true, connected = true),
            collateralStore = InMemoryIpCollateralWalletStore(),
            tokenizationStore = InMemoryTokenizationStore(),
            chipStore = InMemoryCasinoChipStore(),
        )
        assertEquals(10, results.size)
        assertEquals(ConnectionStatus.OK, results.first { it.id == "base_primary_rpc" }.status)
        assertEquals(ConnectionStatus.OK, results.first { it.id == "base_failover_rpc" }.status)
        assertEquals(ConnectionStatus.OK, results.first { it.id == "bsc_mainnet_rpc" }.status)
        assertEquals(ConnectionStatus.OK, results.first { it.id == "coinbase_wallet_sdk" }.status)
        assertEquals(ConnectionStatus.OK, results.first { it.id == "local_storage_probe" }.status)
        assertEquals(ConnectionStatus.OK, results.first { it.id == "export_engine_invariant" }.status)
        assertEquals(ConnectionStatus.OK, results.first { it.id == "clanker_v5_calldata" }.status)
        assertEquals(ConnectionStatus.OK, results.first { it.id == "module_rw_permissions" }.status)

        val firebaseCheck = results.first { it.id == "firebase_config" }
        assertEquals(ConnectionStatus.WARN, firebaseCheck.status)
        assertTrue(firebaseCheck.detail.contains(PlatformDiagnosticsEngine.ANDROID_FIREBASE_PROJECT_ID))
        assertTrue(firebaseCheck.detail.contains(PlatformDiagnosticsEngine.ROOT_APPLET_FIREBASE_PROJECT_ID))

        // Outage check accurately reports FAIL
        val outageResults = PlatformDiagnosticsEngine.runAllChecks(
            context = context,
            rpcClient = FakeBaseRpc(reachable = false),
            tokenRpcClient = FakeTokenRpc(reachable = false),
            walletClient = FakeWallet(installed = false, connected = false),
            collateralStore = InMemoryIpCollateralWalletStore(),
            tokenizationStore = InMemoryTokenizationStore(),
            chipStore = null,
        )
        assertEquals(ConnectionStatus.FAIL, outageResults.first { it.id == "base_primary_rpc" }.status)
        assertEquals(ConnectionStatus.FAIL, outageResults.first { it.id == "base_failover_rpc" }.status)
        assertEquals(ConnectionStatus.FAIL, outageResults.first { it.id == "bsc_mainnet_rpc" }.status)
        assertEquals(ConnectionStatus.WARN, outageResults.first { it.id == "coinbase_wallet_sdk" }.status)
    }

    @Test
    fun resetEngine_clearsSelectedStoresAndSyncsViewModels() = runTest {
        val context: Context = ApplicationProvider.getApplicationContext()
        val web3Store = InMemoryIpCollateralWalletStore()
        val tokenStore = InMemoryTokenizationStore()
        val chipStore = InMemoryCasinoChipStore()

        val web3Vm = Web3IpCollateralViewModel(web3Store, FakeWallet(), FakeBaseRpc())
        val tokenVm = TokenizationStudioViewModel(tokenStore, FakeTokenRpc(), FakeWallet())
        val casinoVm = CasinoViewModel(chipStore)

        web3Vm.addIpCollateralAndVerify(
            title = "Test Patent",
            category = IpCollateralCategory.PATENT,
            contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            tokenStandard = IpTokenStandard.ERC721,
            tokenId = "1",
            symbol = "PAT",
            decimals = 0,
            valuationUsd = 50_000.0,
        )
        web3Store.saveAutomationConfig(AutomationConfig(autoReceiptPollingEnabled = true))
        tokenVm.stageCreatorRightsProposal(
            action = ClankerRightsAction.ACCEPT_TRANSFER,
            tokenAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
            newAdminAddress = "",
        )
        tokenVm.createTokenizedAssetDraft(
            title = "Draft Master",
            category = TokenizedAssetCategory.AUDIO_MASTER,
            standard = TokenizedAssetStandard.ERC721,
            contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
            tokenId = "2",
            symbol = "AUD",
            valuationUsd = 20_000.0,
            incomingRoyaltyPercent = 10.0,
        )
        casinoVm.claimDailyBonus()
        advanceUntilIdle()

        assertEquals(1, web3Store.loadRecords().size)
        assertEquals(1, tokenStore.loadProposals().size)
        assertEquals(1, tokenStore.loadTokenizedAssets().size)
        assertEquals(1500L, chipStore.load().chipBalance)

        val summary = PlatformResetEngine.resetLocalData(
            context = context,
            options = PlatformResetOptions(
                resetCollateralRecords = true,
                resetTokenizationDrafts = true,
                resetAutomationConfig = true,
                resetCasinoSession = true,
            ),
            collateralStore = web3Store,
            tokenizationStore = tokenStore,
            chipStore = chipStore,
        )
        web3Vm.reloadFromStore()
        tokenVm.reloadFromStore()
        casinoVm.reloadFromStore()

        assertTrue(summary.contains("IP collateral records"))
        assertTrue(web3Vm.state.value.records.isEmpty())
        assertFalse(web3Vm.state.value.automationConfig.autoReceiptPollingEnabled)
        assertTrue(tokenVm.state.value.rightsProposals.isEmpty())
        assertTrue(tokenVm.state.value.tokenizedAssets.isEmpty())
        assertEquals(1000L, casinoVm.state.value.chipBalance)
    }

    @Test
    fun consolidatedHub_navigatesAllFiveTabsRunsTestsHandsOffAndOpensCasino() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val web3Store = InMemoryIpCollateralWalletStore()
        val tokenStore = InMemoryTokenizationStore()
        val chipStore = InMemoryCasinoChipStore()

        val hubVm = AnikaPlatformHubViewModel(
            appContext = context,
            rpcClient = FakeBaseRpc(reachable = true),
            tokenRpcClient = FakeTokenRpc(reachable = true),
            walletClient = FakeWallet(installed = true, connected = true),
            collateralStore = web3Store,
            tokenizationStore = tokenStore,
            chipStore = chipStore,
        )
        val web3Vm = Web3IpCollateralViewModel(web3Store, FakeWallet(), FakeBaseRpc())
        val tokenVm = TokenizationStudioViewModel(tokenStore, FakeTokenRpc(), FakeWallet())
        val casinoVm = CasinoViewModel(chipStore)

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                AnikaPlatformHubScreen(
                    hubViewModel = hubVm,
                    web3ViewModel = web3Vm,
                    tokenizationViewModel = tokenVm,
                    casinoViewModel = casinoVm,
                )
            }
        }

        // Home screen rendered
        composeRule.onNodeWithTag("anika_platform_hub_screen").assertIsDisplayed()
        composeRule.onNodeWithText("ANIKA INC").assertIsDisplayed()

        // Tokenize tab -> create draft -> 1-tap handoff to Collateral tab
        composeRule.onNodeWithTag(PlatformTab.TOKENIZE.testTag).performClick()
        composeRule.onNodeWithTag("tokenization_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("token_tab_${TokenizationStudioTab.TOKENIZE_IP.name}").performClick()
        composeRule.onNodeWithTag("tokenize_title_input").performTextInput("Consolidated IP Deed")
        composeRule.onNodeWithTag("token_studio_list").performScrollToNode(hasTestTag("tokenize_create_btn"))
        composeRule.onNodeWithTag("tokenize_create_btn").performClick()
        composeRule.waitForIdle()

        val draftId = tokenVm.state.value.tokenizedAssets.first().id
        composeRule.onNodeWithTag("token_studio_list").performScrollToNode(hasTestTag("send_to_collateral_$draftId"))
        composeRule.onNodeWithTag("send_to_collateral_$draftId").performClick()
        composeRule.waitForIdle()

        assertEquals(PlatformTab.COLLATERAL, hubVm.state.value.activeTab)
        composeRule.onNodeWithTag("web3_ip_collateral_screen").assertIsDisplayed()
        assertEquals(1, web3Vm.state.value.records.size)

        // Export tab
        composeRule.onNodeWithTag(PlatformTab.EXPORT.testTag).performClick()
        composeRule.onNodeWithTag("platform_export_card").assertIsDisplayed()

        // Test tab -> run all connection tests
        composeRule.onNodeWithTag(PlatformTab.TEST.testTag).performClick()
        composeRule.onNodeWithTag("diag_run_all_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) { hubVm.state.value.hasRunChecks }
        composeRule.waitForIdle()
        assertTrue(hubVm.state.value.hasRunChecks)
        assertEquals(0, hubVm.state.value.failCount)
        assertEquals(8, hubVm.state.value.okCount)

        // Open optional Casino Lounge and return
        composeRule.onNodeWithTag("platform_diagnostics_list")
            .performScrollToNode(hasTestTag("diag_open_casino_btn"))
        composeRule.onNodeWithTag("diag_open_casino_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("casino_app_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("close_casino_lounge_btn").performClick()
        composeRule.waitForIdle()

        // Reset dialog from Test tab
        composeRule.onNodeWithTag("platform_diagnostics_list")
            .performScrollToNode(hasTestTag("diag_reset_btn"))
        composeRule.onNodeWithTag("diag_reset_btn").performClick()
        composeRule.onNodeWithTag("confirm_reset_platform_btn").performClick()
        composeRule.waitForIdle()

        assertEquals(PlatformTab.HOME, hubVm.state.value.activeTab)
        assertTrue(web3Vm.state.value.records.isEmpty())
        assertTrue(tokenVm.state.value.tokenizedAssets.isEmpty())
    }
}
