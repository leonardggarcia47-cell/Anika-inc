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
import com.example.casino.CasinoAppScreen
import com.example.casino.CasinoViewModel
import com.example.casino.InMemoryCasinoChipStore
import com.example.data.model.AnikaSeedData
import com.example.export.RoyaltyProfitExportEngine
import com.example.export.RoyaltyProfitExportPayload
import com.example.export.ExportFormat
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.EthPriceQuote
import com.example.wallet.LinkedWalletAccount
import com.example.wallet.LiveContractTokenTelemetry
import com.example.wallet.RpcNodePingProbeResult
import com.example.wallet.TokenCollateralCheckResult
import com.example.wallet.WalletVerificationClient
import com.example.web3.AutomationConfig
import com.example.web3.Eip7677UserOpBuilder
import com.example.web3.GasPaymentEngine
import com.example.web3.GasPaymentMode
import com.example.web3.GasRailAutoSelector
import com.example.web3.InMemoryIpCollateralWalletStore
import com.example.web3.IpCollateralCategory
import com.example.web3.IpCollateralWalletRecord
import com.example.web3.IpCollateralWalletStatus
import com.example.web3.IpTokenStandard
import com.example.web3.MultiRpcFailoverEngine
import com.example.web3.PaymasterProbeResult
import com.example.web3.PipelineStepState
import com.example.web3.PrefsIpCollateralWalletStore
import com.example.web3.Web3CollateralAutoSyncCoordinator
import com.example.web3.Web3IpCollateralProtocol
import com.example.web3.Web3IpCollateralScreen
import com.example.web3.Web3IpCollateralViewModel
import com.example.web3.Web3WalletConnectorRouter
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.web3j.crypto.Credentials
import org.web3j.crypto.Keys
import org.web3j.crypto.Sign
import org.web3j.utils.Numeric
import java.math.BigDecimal
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class Web3IpCollateralRobolectricTest {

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

    private class FakeBaseRpcClient(
        private val hasBytecode: Boolean = true,
        private val balanceRaw: String = "1",
        private val isVerifiedHolder: Boolean = true,
        private val txStatusLabel: String = "CONFIRMED",
        private val txBlockNumber: Long? = 28_450_123L,
        private val txGasUsed: Long? = 48_900L,
    ) : BaseRpcClient {
        override suspend fun fetchAddressTelemetry(
            address: String,
            customRpcUrl: String?,
        ): Result<BaseAddressRpcTelemetry> = Result.success(
            BaseAddressRpcTelemetry(
                address = address,
                ethBalanceFormatted = "1.2500 ETH",
                ethBalanceDecimal = BigDecimal("1.2500"),
                txCount = 42,
                eip7702DelegatedTo = null,
                rpcEndpoint = "https://mainnet.base.org",
            ),
        )

        override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> =
            Result.success(
                EthPriceQuote(
                    priceUsd = 3200.0,
                    roundId = "1",
                    updatedAtEpochSec = 1700000000L,
                    sourceLabel = "fake",
                    rpcEndpoint = "https://mainnet.base.org",
                ),
            )

        override suspend fun fetchGasPriceWeiHex(customRpcUrl: String?): Result<String> =
            Result.success("0x2faf080") // 0.05 gwei

        override suspend fun verifyTransaction(
            txHash: String,
            customRpcUrl: String?,
        ): Result<BaseTxVerificationResult> = Result.success(
            BaseTxVerificationResult(
                txHash = txHash,
                isIndexed = txStatusLabel == "CONFIRMED" || txStatusLabel == "REVERTED",
                statusLabel = txStatusLabel,
                blockNumber = txBlockNumber,
                fromAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                toAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                valueEthFormatted = "0 ETH",
                gasUsed = txGasUsed,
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
        ): Result<LiveContractTokenTelemetry> = Result.success(
            LiveContractTokenTelemetry(
                contractAddress = contractAddress,
                ownerAddress = ownerAddress,
                blockNumber = 28_450_123L,
                hasBytecode = true,
                bytecodeBytes = 3200,
                balanceRaw = if (defaultDecimals == 6) "125500000" else "500000000000000000000",
                totalSupplyRaw = "1000000000",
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
        ): Result<TokenCollateralCheckResult> = Result.success(
            TokenCollateralCheckResult(
                contractAddress = contractAddress,
                ownerAddress = ownerAddress,
                standard = standard,
                tokenId = tokenId,
                balanceRaw = balanceRaw,
                isVerifiedHolder = isVerifiedHolder,
                ownerOfTokenAddress = if (isVerifiedHolder) ownerAddress else null,
                contractHasBytecode = hasBytecode,
                rpcEndpoint = "https://mainnet.base.org",
            ),
        )

        override suspend fun pingEndpoint(rpcUrl: String): RpcNodePingProbeResult =
            RpcNodePingProbeResult(
                endpointUrl = rpcUrl,
                isSuccess = true,
                latencyMs = if (rpcUrl.contains("custom-fast")) 12L else 85L,
                httpStatus = 200,
                blockNumber = 28_450_123L,
            )
    }

    private class FakeWalletClient(
        private val installed: Boolean = true,
        private val credentials: Credentials = Credentials.create(Keys.createEcKeyPair()),
        private val fakeTxHash: String = "0x" + "ab".repeat(32),
    ) : WalletVerificationClient {
        var connected = false
        var lastWatchedAddress: String? = null
        var lastTxDataHex: String? = null

        override fun isCoinbaseWalletInstalled(): Boolean = installed
        override fun isConnected(): Boolean = connected
        override fun handleDeepLinkResponse(uri: Uri): Boolean = false

        override fun connectWallet(onResult: (Result<LinkedWalletAccount>) -> Unit) {
            connected = true
            onResult(
                Result.success(
                    LinkedWalletAccount(
                        address = Keys.toChecksumAddress(credentials.address),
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
            val sig = Sign.signPrefixedMessage(
                message.toByteArray(StandardCharsets.UTF_8),
                credentials.ecKeyPair,
            )
            val bytes = ByteArray(65)
            System.arraycopy(sig.r, 0, bytes, 0, 32)
            System.arraycopy(sig.s, 0, bytes, 32, 32)
            bytes[64] = sig.v[0]
            onResult(Result.success(Numeric.toHexString(bytes)))
        }

        override fun sendTransaction(
            fromAddress: String,
            toAddress: String?,
            valueWeiHex: String,
            dataHex: String,
            chainId: Long,
            onResult: (Result<String>) -> Unit,
        ) {
            lastTxDataHex = dataHex
            onResult(Result.success(fakeTxHash))
        }

        override fun watchAsset(
            contractAddress: String,
            symbol: String,
            decimals: Int,
            imageUrl: String?,
            onResult: (Result<Boolean>) -> Unit,
        ) {
            lastWatchedAddress = contractAddress
            onResult(Result.success(true))
        }

        override fun disconnect() {
            connected = false
        }
    }

    @Test
    fun protocolHelpersProduceCanonicalValues() {
        assertNull(Web3IpCollateralProtocol.normalizeAddress("not-an-address"))
        val checksummed = Web3IpCollateralProtocol.normalizeAddress(AnikaSeedData.IP_VAULT_ADDRESS.lowercase())
        assertEquals(Keys.toChecksumAddress(AnikaSeedData.IP_VAULT_ADDRESS), checksummed)

        val record = IpCollateralWalletRecord(
            id = "IPW-TEST1234",
            title = "Studio Master Patent #77",
            category = IpCollateralCategory.PATENT,
            walletAddress = Keys.toChecksumAddress(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS),
            contractAddress = Keys.toChecksumAddress(AnikaSeedData.IP_VAULT_ADDRESS),
            tokenStandard = IpTokenStandard.ERC1155,
            tokenId = "77",
            symbol = "ANIKA-IP",
            valuationUsd = 200_000.0,
            updatedAtUtc = "2026-12-27T12:00:00Z",
        )
        val msg = Web3IpCollateralProtocol.buildCollateralAttestationMessage(record)
        assertTrue(msg.contains("IP Asset: Studio Master Patent #77"))
        assertTrue(msg.contains("50% Borrowing Base (USD): 100000.00"))

        val calldata = Web3IpCollateralProtocol.buildAnchorCalldataHex(record)
        assertTrue(calldata.startsWith("0x"))
        assertEquals(66, calldata.length)

        val uri = Web3IpCollateralProtocol.buildEip681AnchorUri(record)
        assertEquals("ethereum:${record.walletAddress}@8453?value=0&data=$calldata", uri)
    }

    @Test
    fun prefsStoreRoundTripsRecordsAndWatchAddress() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PrefsIpCollateralWalletStore(context)
        val addr = Keys.toChecksumAddress(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
        store.saveWatchAddress(addr)
        assertEquals(addr, store.loadWatchAddress())

        val record = IpCollateralWalletRecord(
            id = "IPW-STORE1",
            title = "Audio Master Catalog",
            category = IpCollateralCategory.AUDIO_MASTER,
            walletAddress = addr,
            contractAddress = Keys.toChecksumAddress(AnikaSeedData.ANIKA_TOKEN_ADDRESS),
            tokenStandard = IpTokenStandard.ERC20,
            tokenId = "0",
            symbol = "ANIKA",
            decimals = 18,
            valuationUsd = 50_000.0,
            status = IpCollateralWalletStatus.RPC_VERIFIED,
            contractHasBytecode = true,
            onChainBalanceRaw = "1000000",
            isVerifiedHolder = true,
            updatedAtUtc = "2026-12-27T12:00:00Z",
        )
        store.saveRecords(listOf(record))
        val loaded = store.loadRecords()
        assertEquals(1, loaded.size)
        assertEquals("IPW-STORE1", loaded.first().id)
        assertEquals(IpCollateralWalletStatus.RPC_VERIFIED, loaded.first().status)
        assertEquals(true, loaded.first().contractHasBytecode)
        assertEquals(25_000.0, loaded.first().borrowingBaseUsd, 0.01)
    }

    @Test
    fun viewModelValidatesInputAndTracksRpcVerification() = runTest {
        val vm = Web3IpCollateralViewModel(
            store = InMemoryIpCollateralWalletStore(),
            walletClient = FakeWalletClient(),
            rpcClient = FakeBaseRpcClient(hasBytecode = true, balanceRaw = "5"),
        )
        assertFalse(vm.addIpCollateralAndVerify("", IpCollateralCategory.PATENT, AnikaSeedData.IP_VAULT_ADDRESS, IpTokenStandard.ERC1155, "1", "IP", 0, 1000.0))
        assertFalse(vm.addIpCollateralAndVerify("Bad Addr", IpCollateralCategory.PATENT, "0x123", IpTokenStandard.ERC1155, "1", "IP", 0, 1000.0))
        assertFalse(vm.addIpCollateralAndVerify("Zero Val", IpCollateralCategory.PATENT, AnikaSeedData.IP_VAULT_ADDRESS, IpTokenStandard.ERC1155, "1", "IP", 0, 0.0))

        assertTrue(vm.addIpCollateralAndVerify("IP Vault Deed", IpCollateralCategory.VAULT_CONTRACT, AnikaSeedData.IP_VAULT_ADDRESS, IpTokenStandard.ERC1155, "1", "ANIKA-IP", 0, 100_000.0))
        advanceUntilIdle()

        val rec = vm.state.value.records.single()
        assertEquals(IpCollateralWalletStatus.RPC_VERIFIED, rec.status)
        assertEquals(true, rec.contractHasBytecode)
        assertEquals("5", rec.onChainBalanceRaw)
        assertEquals(50_000.0, rec.borrowingBaseUsd, 0.01)

        val vmNoCode = Web3IpCollateralViewModel(
            store = InMemoryIpCollateralWalletStore(),
            walletClient = FakeWalletClient(),
            rpcClient = FakeBaseRpcClient(hasBytecode = false, balanceRaw = "0", isVerifiedHolder = false),
        )
        assertTrue(vmNoCode.addIpCollateralAndVerify("Unverified Contract", IpCollateralCategory.COPYRIGHT, AnikaSeedData.IP_VAULT_ADDRESS, IpTokenStandard.ERC721, "9", "CPY", 0, 20_000.0))
        advanceUntilIdle()
        assertEquals(IpCollateralWalletStatus.RPC_NO_CODE, vmNoCode.state.value.records.single().status)
    }

    @Test
    fun viewModelConnectsSignsWatchesAndAnchorsTransaction() = runTest {
        val wallet = FakeWalletClient()
        val vm = Web3IpCollateralViewModel(
            store = InMemoryIpCollateralWalletStore(),
            walletClient = wallet,
            rpcClient = FakeBaseRpcClient(hasBytecode = true),
        )
        vm.connectCoinbaseWallet()
        advanceUntilIdle()
        assertTrue(vm.state.value.isWalletConnected)
        assertEquals("1.2500 ETH", vm.state.value.ethBalanceFormatted)

        assertTrue(
            vm.addIpCollateralAndVerify(
                title = "ANIKA Token Collateral",
                category = IpCollateralCategory.BRAND_DEED,
                contractAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                tokenStandard = IpTokenStandard.ERC20,
                tokenId = "0",
                symbol = "ANIKA",
                decimals = 18,
                valuationUsd = 80_000.0,
            ),
        )
        advanceUntilIdle()
        val id = vm.state.value.records.single().id

        vm.watchAssetInCoinbaseWallet(id)
        assertEquals(IpCollateralWalletStatus.WATCHED_IN_WALLET, vm.state.value.records.single().status)
        assertEquals(Keys.toChecksumAddress(AnikaSeedData.ANIKA_TOKEN_ADDRESS), wallet.lastWatchedAddress)

        vm.signCollateralAttestation(id)
        val signed = vm.state.value.records.single()
        assertTrue(signed.signatureVerified)
        assertEquals(IpCollateralWalletStatus.SIGNED_ATTESTATION, signed.status)
        assertNotNull(signed.eip191SignatureHex)

        vm.sendAnchorTxToWallet(id)
        val anchored = vm.state.value.records.single()
        assertEquals(IpCollateralWalletStatus.TX_SUBMITTED, anchored.status)
        assertNotNull(anchored.walletTxHash)
        assertTrue(wallet.lastTxDataHex?.startsWith("0x") == true)
    }

    @Test
    fun casinoLobbyOpensWeb3IpCollateralScreenAndAddsPreset() {
        val casinoVm = CasinoViewModel(InMemoryCasinoChipStore())
        val web3Vm = Web3IpCollateralViewModel(
            store = InMemoryIpCollateralWalletStore(),
            walletClient = FakeWalletClient(),
            rpcClient = FakeBaseRpcClient(hasBytecode = true),
        )

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                CasinoAppScreen(
                    viewModel = casinoVm,
                    web3ViewModel = web3Vm,
                )
            }
        }

        composeRule.onNodeWithTag("lobby_open_web3_ip_btn").performClick()
        composeRule.onNodeWithTag("web3_ip_collateral_screen").assertIsDisplayed()

        composeRule.onNodeWithTag("web3_ip_list")
            .performScrollToNode(hasTestTag("web3_preset_preset_ip_vault"))
        composeRule.onNodeWithTag("web3_preset_preset_ip_vault").performClick()

        composeRule.onNodeWithTag("web3_ip_list")
            .performScrollToNode(hasTestTag("web3_add_verify_btn"))
        composeRule.onNodeWithTag("web3_add_verify_btn").performClick()
        composeRule.waitForIdle()

        val rec = web3Vm.state.value.records.single()
        assertEquals("IPCollateralVault Deed", rec.title)
        composeRule.onNodeWithTag("web3_ip_list")
            .performScrollToNode(hasTestTag("web3_record_${rec.id}"))
        composeRule.onNodeWithText("ON-CHAIN VERIFIED").assertIsDisplayed()

        composeRule.onNodeWithTag("web3_ip_list")
            .performScrollToNode(hasTestTag("web3_gas_mode_SPONSORED_PAYMASTER"))
        composeRule.onNodeWithTag("web3_gas_mode_SPONSORED_PAYMASTER").performClick()
        composeRule.onNodeWithTag("web3_ip_list")
            .performScrollToNode(hasTestTag("web3_paymaster_url_input"))
        composeRule.onNodeWithTag("web3_paymaster_url_input").assertIsDisplayed()

        composeRule.onNodeWithTag("web3_ip_list")
            .performScrollToNode(hasTestTag("web3_export_card"))
        composeRule.onNodeWithTag("web3_export_card").assertIsDisplayed()
    }

    @Test
    fun gasPaymentEngineComputesComparisonsAndEncodesApprove() {
        val cmp = GasPaymentEngine.calculateGasComparison(
            rawGasPriceWeiHex = "0x2faf080", // 0.05 gwei
            ethPriceUsd = 3200.0,
            estimatedGasUnits = 65_000L,
            paymasterBufferPercent = 5.0,
        )
        assertEquals(0.05, cmp.gasPriceGwei, 0.0001)
        assertEquals("MODERATE", cmp.congestionLevel)
        assertTrue(cmp.usdcCostWithBuffer > cmp.usdCost)
        assertEquals("125.5 USDC", GasPaymentEngine.formatTokenBalance("125500000", 6, "USDC"))
        assertEquals("500 ANIKA", GasPaymentEngine.formatTokenBalance("500000000000000000000", 18, "ANIKA"))

        val calldata = GasPaymentEngine.encodeErc20ApproveCalldata(
            GasPaymentEngine.ENTRY_POINT_V07_ADDRESS,
            java.math.BigInteger.valueOf(250_000L),
        )
        assertTrue(calldata.startsWith("0x095ea7b3"))
        assertEquals(138, calldata.length)

        val approveUri = GasPaymentEngine.buildErc20ApproveEip681Uri(
            tokenContractAddress = GasPaymentEngine.BASE_USDC_ADDRESS,
            spenderAddress = GasPaymentEngine.ENTRY_POINT_V07_ADDRESS,
            rawAmount = java.math.BigInteger.valueOf(250_000L),
        )
        assertTrue(approveUri.startsWith("ethereum:${GasPaymentEngine.BASE_USDC_ADDRESS}@8453/approve?"))
    }

    @Test
    fun viewModelChecksTxReceiptsSignsGasPermitAndExportsBundle() = runTest {
        val wallet = FakeWalletClient()
        val vm = Web3IpCollateralViewModel(
            store = InMemoryIpCollateralWalletStore(),
            walletClient = wallet,
            rpcClient = FakeBaseRpcClient(
                hasBytecode = true,
                txStatusLabel = "CONFIRMED",
                txBlockNumber = 28_450_123L,
                txGasUsed = 48_900L,
            ),
        )
        vm.connectCoinbaseWallet()
        advanceUntilIdle()

        assertEquals("125.5 USDC", vm.state.value.usdcBalanceFormatted)
        assertEquals("500 ANIKA", vm.state.value.anikaBalanceFormatted)
        assertNotNull(vm.state.value.gasComparison)

        vm.selectGasMode(GasPaymentMode.USDC_PAYMASTER)
        vm.signGasPermitAuthorization()
        assertTrue(vm.state.value.gasPermitSignatureVerified)
        assertNotNull(vm.state.value.gasPermitSignatureHex)

        assertTrue(
            vm.addIpCollateralAndVerify(
                title = "Patent #880 Gasless",
                category = IpCollateralCategory.PATENT,
                contractAddress = AnikaSeedData.IP_VAULT_ADDRESS,
                tokenStandard = IpTokenStandard.ERC1155,
                tokenId = "880",
                symbol = "ANIKA-IP",
                decimals = 0,
                valuationUsd = 150_000.0,
            ),
        )
        advanceUntilIdle()
        val id = vm.state.value.records.single().id

        vm.sendAnchorTxToWallet(id)
        assertEquals(GasPaymentMode.USDC_PAYMASTER, vm.state.value.records.single().gasPaymentMode)
        assertEquals("USDC", vm.state.value.records.single().gasTokenSymbol)

        vm.verifyTransactionReceipt(id)
        advanceUntilIdle()
        val confirmed = vm.state.value.records.single()
        assertEquals(IpCollateralWalletStatus.TX_CONFIRMED, confirmed.status)
        assertEquals("CONFIRMED", confirmed.txReceiptStatus)
        assertEquals(28_450_123L, confirmed.txBlockNumber)
        assertEquals(48_900L, confirmed.txGasUsed)

        val baseRoyalty = RoyaltyProfitExportPayload(
            reportTitle = "Royalty Base",
            totalIncomingRoyaltiesUsd = 420.0,
            totalProfitAmount = 420.0,
            netProfitAmount = 420.0,
        )
        val combined = vm.buildCombinedExportPayload(baseRoyalty)
        assertEquals(1, combined.ipCollateralLogs.size)
        val csv = RoyaltyProfitExportEngine.buildDocument(combined, ExportFormat.CSV).content
        val txt = RoyaltyProfitExportEngine.buildDocument(combined, ExportFormat.TXT).content
        val json = RoyaltyProfitExportEngine.buildDocument(combined, ExportFormat.JSON).content

        assertTrue(csv.contains("IP_COLLATERAL"))
        assertTrue(csv.contains("USDC_PAYMASTER"))
        assertTrue(txt.contains("WEB3 IP COLLATERAL & GAS RECORDS"))
        assertTrue(txt.contains("block 28450123"))
        assertTrue(json.contains("\"ipCollateralRecords\""))
        assertTrue(json.contains("\"txGasUsed\": 48900"))
    }

    @Test
    fun automationHelpersSelectBestGasRailRpcFailoverAndWalletLinks() = runTest {
        val cmp = GasPaymentEngine.calculateGasComparison("0x2faf080", 3200.0)
        val probeOk = PaymasterProbeResult("https://pm.example", true, "0x2105", true, "ok", "now")

        assertEquals(
            GasPaymentMode.SPONSORED_PAYMASTER,
            GasRailAutoSelector.chooseBestMode("1 ETH", "10 USDC", "50 ANIKA", "0", "TOK", cmp, probeOk).mode,
        )
        assertEquals(
            GasPaymentMode.USDC_PAYMASTER,
            GasRailAutoSelector.chooseBestMode("0 ETH", "10 USDC", "50 ANIKA", "0", "TOK", cmp, null).mode,
        )
        assertEquals(
            GasPaymentMode.ANIKA_GAS_TANK,
            GasRailAutoSelector.chooseBestMode("0 ETH", "0 USDC", "50 ANIKA", "0", "TOK", cmp, null).mode,
        )
        assertEquals(
            GasPaymentMode.CUSTOM_ERC20,
            GasRailAutoSelector.chooseBestMode("0 ETH", "0 USDC", "0 ANIKA", "5 DAI", "DAI", cmp, null).mode,
        )
        assertEquals(
            GasPaymentMode.ETH_NATIVE,
            GasRailAutoSelector.chooseBestMode("0.5 ETH", "0 USDC", "0 ANIKA", "0", "TOK", cmp, null).mode,
        )
        assertEquals(
            GasPaymentMode.EIP2612_PERMIT_RELAY,
            GasRailAutoSelector.chooseBestMode("0 ETH", "0 USDC", "0 ANIKA", "0", "TOK", cmp, null).mode,
        )

        val failover = MultiRpcFailoverEngine.selectFastestHealthyRpc(
            rpcClient = FakeBaseRpcClient(),
            customRpcUrl = "https://custom-fast.base.example",
        )
        assertEquals("https://custom-fast.base.example", failover.bestEndpoint)
        assertEquals(12L, failover.bestLatencyMs)

        val url = "https://basescan.org/address/${AnikaSeedData.IP_VAULT_ADDRESS}"
        assertTrue(Web3WalletConnectorRouter.coinbaseDappUrl(url).startsWith("https://go.cb-w.com/dapp?"))
        assertTrue(Web3WalletConnectorRouter.metamaskDappUrl(url).startsWith("https://metamask.app.link/dapp/"))
        assertTrue(Web3WalletConnectorRouter.trustWalletDappUrl(url).startsWith("https://link.trustwallet.com/open_url?"))
    }

    @Test
    fun headlessAutoSyncAndFullPipelineOrchestrateEndToEnd() = runTest {
        val store = InMemoryIpCollateralWalletStore(
            initialRecords = listOf(
                IpCollateralWalletRecord(
                    id = "IPW-AUTO1",
                    title = "Auto Synced Patent",
                    category = IpCollateralCategory.PATENT,
                    walletAddress = Keys.toChecksumAddress(AnikaSeedData.VALIDATOR_TREASURY_ADDRESS),
                    contractAddress = Keys.toChecksumAddress(AnikaSeedData.IP_VAULT_ADDRESS),
                    tokenStandard = IpTokenStandard.ERC1155,
                    tokenId = "1",
                    valuationUsd = 100_000.0,
                    walletTxHash = "0x" + "cd".repeat(32),
                    status = IpCollateralWalletStatus.TX_SUBMITTED,
                    txReceiptStatus = "PENDING_MEMPOOL",
                    updatedAtUtc = "2026-12-27T12:00:00Z",
                ),
            ),
        )
        store.saveAutomationConfig(AutomationConfig(customRpcUrl = "https://custom-fast.base.example", autoSelectGasRail = true))

        val syncSummary = Web3CollateralAutoSyncCoordinator.runHeadlessSync(store, FakeBaseRpcClient())
        assertEquals("https://custom-fast.base.example", syncSummary.rpcEndpointUsed)
        assertEquals(1, syncSummary.newlyConfirmedCount)
        assertEquals(IpCollateralWalletStatus.TX_CONFIRMED, store.loadRecords().single().status)

        val vm = Web3IpCollateralViewModel(
            store = store,
            walletClient = FakeWalletClient(),
            rpcClient = FakeBaseRpcClient(),
        )
        vm.runFullAutomationPipeline()
        advanceUntilIdle()

        val state = vm.state.value
        assertEquals(8, state.pipelineSteps.size)
        assertEquals(PipelineStepState.DONE, state.pipelineSteps.first { it.id == "rpc" }.state)
        assertEquals(PipelineStepState.DONE, state.pipelineSteps.first { it.id == "gas_rail" }.state)
        assertEquals(PipelineStepState.AWAITING_WALLET, state.pipelineSteps.first { it.id == "userop" }.state)
        assertNotNull(state.userOpDraftJson)
        assertTrue(state.userOpDraftJson!!.contains("\"unsigned\": true"))

        val draft = Eip7677UserOpBuilder.buildUnsignedUserOpJson(
            record = state.records.single(),
            gasComparison = state.gasComparison,
            paymasterUrl = "",
        )
        assertTrue(draft.contains("erc4337.v0.7.unsigned_draft"))
    }
}
