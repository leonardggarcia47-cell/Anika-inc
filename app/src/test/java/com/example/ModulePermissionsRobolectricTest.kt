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
import androidx.test.core.app.ApplicationProvider
import com.example.casino.InMemoryCasinoChipStore
import com.example.data.model.AnikaSeedData
import com.example.platform.AnikaPlatformHubScreen
import com.example.platform.AnikaPlatformHubViewModel
import com.example.platform.ConnectionStatus
import com.example.platform.InMemoryModulePermissionStore
import com.example.platform.ModulePermissionSnapshot
import com.example.platform.ModulePermissionState
import com.example.platform.PlatformDiagnosticsEngine
import com.example.platform.PlatformModuleId
import com.example.platform.PlatformTab
import com.example.platform.PrefsModulePermissionStore
import com.example.tokenization.ContractRegistryAuditItem
import com.example.tokenization.InMemoryTokenizationStore
import com.example.tokenization.LiveTokenStatusReport
import com.example.tokenization.TokenStatusRpcClient
import com.example.tokenization.TokenizationChain
import com.example.tokenization.TokenizationStudioViewModel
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
class ModulePermissionsRobolectricTest {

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

    private class FakeRpc : BaseRpcClient {
        override suspend fun fetchAddressTelemetry(address: String, customRpcUrl: String?) =
            Result.success(BaseAddressRpcTelemetry(address, "1 ETH", BigDecimal.ONE, 1, null, "https://mainnet.base.org"))
        override suspend fun fetchEthUsdPrice(customRpcUrl: String?) =
            Result.success(EthPriceQuote(3200.0, "1", 1700000000L, "fake", "https://mainnet.base.org"))
        override suspend fun fetchGasPriceWeiHex(customRpcUrl: String?) = Result.success("0x2faf080")
        override suspend fun verifyTransaction(txHash: String, customRpcUrl: String?) =
            Result.success(BaseTxVerificationResult(txHash, true, "CONFIRMED", 1L, "", "", "0 ETH", 21000L, "", ""))
        override suspend fun fetchContractAndTokenLiveTelemetry(contractAddress: String, ownerAddress: String, standard: String, defaultDecimals: Int, isNative: Boolean, customRpcUrl: String?) =
            Result.success(LiveContractTokenTelemetry(contractAddress, ownerAddress, 1L, true, 100, "1", "10", defaultDecimals, ""))
        override suspend fun verifyTokenCollateral(contractAddress: String, ownerAddress: String, tokenId: String, standard: String, customRpcUrl: String?) =
            Result.success(TokenCollateralCheckResult(contractAddress, ownerAddress, standard, tokenId, "1", true, ownerAddress, true, ""))
        override suspend fun pingEndpoint(rpcUrl: String) = RpcNodePingProbeResult(rpcUrl, true, 25L, 200, 1L)
    }

    private class FakeTokenRpc : TokenStatusRpcClient {
        override suspend fun inspectTokenStatus(chain: TokenizationChain, tokenAddress: String, walletAddress: String?, customRpcUrl: String?) =
            Result.success(LiveTokenStatusReport(chain.chainId, chain.displayName, tokenAddress, true, 100, "Anika", "ANIKA", 18, "1", "1 ANIKA", null, null, null, "", "", ""))
        override suspend fun auditContract(spec: LeonardContractSpec, chain: TokenizationChain) =
            Result.success(ContractRegistryAuditItem(spec, true, 100))
    }

    private class FakeWallet : WalletVerificationClient {
        override fun isCoinbaseWalletInstalled() = true
        override fun isConnected() = true
        override fun handleDeepLinkResponse(uri: Uri) = false
        override fun connectWallet(onResult: (Result<LinkedWalletAccount>) -> Unit) {
            onResult(Result.success(LinkedWalletAccount(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS, "eth", 8453L)))
        }
        override fun signPersonalMessage(address: String, message: String, onResult: (Result<String>) -> Unit) {
            onResult(Result.success("0x" + "11".repeat(65)))
        }
        override fun disconnect() {}
    }

    @Test
    fun prefsStore_autoActivatesOnStartupAndPersistsManualMode() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val store = PrefsModulePermissionStore(context)

        // Default startup: auto-activate ON, all 6 modules R/W ON
        val initial = store.ensureAutoActivated()
        assertTrue(initial.autoActivateOnLaunch)
        assertTrue(initial.allReadWriteActive)
        assertEquals(6, initial.fullAccessCount)

        // Manual restriction persists when autoActivateOnLaunch is false
        val restricted = initial.copy(
            autoActivateOnLaunch = false,
            permissions = initial.permissions.map {
                if (it.moduleId == PlatformModuleId.TOKENIZE) it.copy(canWrite = false) else it
            },
        )
        store.save(restricted)
        val reloadedRestricted = store.ensureAutoActivated()
        assertFalse(reloadedRestricted.autoActivateOnLaunch)
        assertFalse(reloadedRestricted.forModule(PlatformModuleId.TOKENIZE).canWrite)
        assertTrue(reloadedRestricted.forModule(PlatformModuleId.TOKENIZE).canRead)

        // Turning autoActivateOnLaunch back ON restores full R/W automatically
        store.save(reloadedRestricted.copy(autoActivateOnLaunch = true))
        val restored = store.ensureAutoActivated()
        assertTrue(restored.allReadWriteActive)
        assertEquals(6, restored.fullAccessCount)
    }

    @Test
    fun diagnostics_reportsOkWhenAllActiveAndWarnWhenModuleRestricted() = runTest {
        val context: Context = ApplicationProvider.getApplicationContext()
        val restrictedStore = InMemoryModulePermissionStore(
            ModulePermissionSnapshot(
                autoActivateOnLaunch = false,
                permissions = PlatformModuleId.entries.map {
                    if (it == PlatformModuleId.COLLATERAL) {
                        ModulePermissionState(it, canRead = true, canWrite = false)
                    } else {
                        ModulePermissionState(it, canRead = true, canWrite = true)
                    }
                },
            ),
        )
        val warnResults = PlatformDiagnosticsEngine.runAllChecks(
            context = context,
            rpcClient = FakeRpc(),
            tokenRpcClient = FakeTokenRpc(),
            walletClient = FakeWallet(),
            collateralStore = InMemoryIpCollateralWalletStore(),
            tokenizationStore = InMemoryTokenizationStore(),
            chipStore = InMemoryCasinoChipStore(),
            modulePermissionStore = restrictedStore,
        )
        assertEquals(ConnectionStatus.WARN, warnResults.first { it.id == "module_rw_permissions" }.status)

        restrictedStore.activateAll(keepAutoActivateSetting = false)
        val okResults = PlatformDiagnosticsEngine.runAllChecks(
            context = context,
            rpcClient = FakeRpc(),
            tokenRpcClient = FakeTokenRpc(),
            walletClient = FakeWallet(),
            collateralStore = InMemoryIpCollateralWalletStore(),
            tokenizationStore = InMemoryTokenizationStore(),
            chipStore = InMemoryCasinoChipStore(),
            modulePermissionStore = restrictedStore,
        )
        assertEquals(ConnectionStatus.OK, okResults.first { it.id == "module_rw_permissions" }.status)
    }

    @Test
    fun composeFlow_togglesModulePermissionsShowsGuardBannerAndReenablesInOneTap() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val permStore = InMemoryModulePermissionStore()
        val hubVm = AnikaPlatformHubViewModel(
            appContext = context,
            rpcClient = FakeRpc(),
            tokenRpcClient = FakeTokenRpc(),
            walletClient = FakeWallet(),
            collateralStore = InMemoryIpCollateralWalletStore(),
            tokenizationStore = InMemoryTokenizationStore(),
            chipStore = InMemoryCasinoChipStore(),
            modulePermissionStore = permStore,
        )
        val web3Vm = Web3IpCollateralViewModel(InMemoryIpCollateralWalletStore(), FakeWallet(), FakeRpc())
        val tokenVm = TokenizationStudioViewModel(InMemoryTokenizationStore(), FakeTokenRpc(), FakeWallet())

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                AnikaPlatformHubScreen(
                    hubViewModel = hubVm,
                    web3ViewModel = web3Vm,
                    tokenizationViewModel = tokenVm,
                )
            }
        }

        // Home displays 6/6 R/W ON badge automatically on launch
        composeRule.onNodeWithText("6/6 R/W ON").assertIsDisplayed()

        // Navigate to Test tab -> scroll to permissions card -> turn off Export Write
        composeRule.onNodeWithTag(PlatformTab.TEST.testTag).performClick()
        composeRule.onNodeWithTag("platform_diagnostics_list")
            .performScrollToNode(hasTestTag("module_permissions_card"))
        composeRule.onNodeWithTag("platform_diagnostics_list")
            .performScrollToNode(hasTestTag("perm_write_${PlatformModuleId.EXPORT.name}"))
        composeRule.onNodeWithTag("perm_write_${PlatformModuleId.EXPORT.name}").performClick()
        composeRule.waitForIdle()
        assertFalse(hubVm.state.value.modulePermissions.forModule(PlatformModuleId.EXPORT).canWrite)

        // Open Export tab -> guard banner is displayed -> tap Turn On R/W
        composeRule.onNodeWithTag(PlatformTab.EXPORT.testTag).performClick()
        composeRule.onNodeWithTag("perm_guard_banner_${PlatformModuleId.EXPORT.name}").assertIsDisplayed()
        composeRule.onNodeWithTag("perm_guard_enable_${PlatformModuleId.EXPORT.name}").performClick()
        composeRule.waitForIdle()
        assertTrue(hubVm.state.value.modulePermissions.forModule(PlatformModuleId.EXPORT).isFullAccess)
        assertTrue(hubVm.state.value.modulePermissions.allReadWriteActive)
    }
}
