package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.VerifiedAssetRecord
import com.example.nexus.CdpConnectionState
import com.example.nexus.NexusToolboxEngine
import com.example.nexus.NexusToolboxTab
import com.example.nexus.NexusToolboxUiState
import com.example.ui.screens.NexusToolboxScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.BaseTxVerificationResult
import com.example.wallet.ContractTemplateType
import com.example.wallet.EthPriceQuote
import com.example.wallet.LeonardGarciaRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NexusToolboxRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var engine: NexusToolboxEngine

    private val fakeIpAssets = listOf(
        VerifiedAssetRecord(
            id = "ip-test-anika",
            title = "Anika Token Registry (\$ANIKA)",
            subtitle = "Core Ecosystem Token",
            docketOrReceipt = "ANIKA-BASE-01",
            dateLabel = "2026",
            valuationUsd = 5_000_000L,
            secondaryValueLabel = "1B Supply",
            anchorOrSigner = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            referenceHash = "0xabc123",
            statusBadge = "Verified",
        ),
    )

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val fakeRpcClient = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(address: String, customRpcUrl: String?): Result<BaseAddressRpcTelemetry> {
                return Result.success(
                    BaseAddressRpcTelemetry(
                        address = address,
                        ethBalanceFormatted = "1.25 ETH",
                        ethBalanceDecimal = BigDecimal("1.25"),
                        txCount = 42,
                        eip7702DelegatedTo = null,
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
            }

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?): Result<EthPriceQuote> {
                return Result.success(EthPriceQuote(1690.29, "100", 1764000000L, "Chainlink", "https://mainnet.base.org"))
            }

            override suspend fun verifyTransaction(txHash: String, customRpcUrl: String?): Result<BaseTxVerificationResult> {
                return Result.success(
                    BaseTxVerificationResult(
                        txHash = txHash,
                        isIndexed = true,
                        statusLabel = "CONFIRMED",
                        blockNumber = 62297400L,
                        fromAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                        toAddress = NexusToolboxEngine.COINBASE_CREATE2_FACTORY_ADDRESS,
                        valueEthFormatted = "0.0",
                        gasUsed = 112_400L,
                        baseScanUrl = "https://basescan.org/tx/$txHash",
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )
            }
        }

        engine = NexusToolboxEngine(
            dao = db.nexusToolboxDao(),
            onchainDeploymentDao = db.onchainDeploymentDao(),
            baseRpcClient = fakeRpcClient,
            cdpCredentialProvider = { "CDP_API_KEY_NAME_PLACEHOLDER" to "CDP_API_KEY_SECRET_PLACEHOLDER" },
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun seeds12BaseWorkspaces_andReportsCdpNotConnectedWhenPlaceholder() {
        runBlocking {
            engine.ensureSeeded(fakeIpAssets)

            val workspaces = engine.workspacesFlow.first()
            assertEquals(12, workspaces.size)
            assertTrue(workspaces.all { it.chainId == 8453L && it.networkName == "Base Mainnet" })
            assertTrue(workspaces.all { it.factoryName == "Coinbase Smart Contract Factory" })
            assertEquals("Anika Token Registry (\$ANIKA)", workspaces.first().linkedIpAssetTitle)

            val (cdpState, cdpNote) = engine.evaluateCdpConnection()
            assertEquals(CdpConnectionState.NOT_CONNECTED, cdpState)
            assertTrue(cdpNote.contains("Not connected", ignoreCase = true))

            val ledger = engine.gasLedgerFlow.first()
            assertTrue(ledger.isNotEmpty())
            assertTrue(ledger.all { it.paymasterStatus == "CDP_CREDENTIALS_REQUIRED" })
        }
    }

    @Test
    fun fullWorkflow_contractCompile_securityLab_founderGate_factoryDeploy_andGasLedger() {
        runBlocking {
        engine.ensureSeeded(fakeIpAssets)
        val wsId = "nx-ws-01"

        // Founder approval MUST be blocked before compile + security pass
        val prematureApproval = engine.setFounderApproval(wsId, true)
        assertTrue(prematureApproval.isFailure)

        // 1. Contract Studio compile
        val compileRes = engine.compileAndValidateWorkspace(
            workspaceId = wsId,
            template = ContractTemplateType.ANIKA_ERC20_TOKEN,
            contractNameInput = "AnikaMainToken",
            symbolInput = "ANIKA",
            bytecodeInput = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
            maxGasGweiInput = 0.05,
            linkedIpAsset = fakeIpAssets.first(),
            deployerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            ethUsdPrice = 1690.29,
        )
        assertTrue(compileRes.isSuccess)
        val (compiledWs, report) = compileRes.getOrThrow()
        assertEquals("VERIFIED", compiledWs.compileStatus)
        assertTrue(report.isReadyToDeploy)

        // 2. Security Lab validation
        val secRes = engine.runSecurityValidation(wsId)
        assertTrue(secRes.isSuccess)
        val (secWs, checks) = secRes.getOrThrow()
        assertEquals(6, checks.size)
        assertTrue(checks.all { it.passed })
        assertEquals("VERIFIED", secWs.securityStatus)

        // 3. Deployment blocked without Founder approval
        val blockedDeploy = engine.stageFactoryDeployment(
            workspaceId = wsId,
            deployerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            currentGasGwei = 0.006,
            useSponsoredGasLedger = true,
        )
        assertTrue(blockedDeploy.isFailure)

        // 4. Grant Founder approval -> stage deployment -> record authorized wallet tx -> verify RPC
        val approvedRes = engine.setFounderApproval(wsId, true)
        assertTrue(approvedRes.isSuccess)
        assertTrue(approvedRes.getOrThrow().founderApproved)

        val stagedDep = engine.stageFactoryDeployment(
            workspaceId = wsId,
            deployerAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
            currentGasGwei = 0.006,
            useSponsoredGasLedger = true,
        ).getOrThrow()
        assertEquals("AWAITING_SIGNATURE", stagedDep.status)
        assertFalse(stagedDep.sponsoredByPaymaster) // CDP creds are placeholders

        val fakeSignedTx = "0x" + "ab".repeat(32)
        val submitted = engine.recordWalletDeploymentSignature(stagedDep.id, fakeSignedTx, null, 1690.29).getOrThrow()
        assertEquals("SUBMITTED", submitted.status)
        assertTrue(submitted.walletAuthorized)

        val verified = engine.verifyDeploymentOnBase(stagedDep.id).getOrThrow()
        assertEquals("CONFIRMED", verified.statusLabel)

        val updatedWs = db.nexusToolboxDao().getWorkspaceById(wsId)!!
        assertEquals("VERIFIED", updatedWs.deploymentStatus)

        // 5. Gasless Center ledger recorded deployment entry automatically
        val gasLedger = engine.gasLedgerFlow.first()
        assertTrue(gasLedger.any { it.txReference == fakeSignedTx && it.accountingStatus == "VERIFIED" })
        }
    }

    @Test
    fun nexusToolboxScreen_rendersAll4ModulesAnd12Workspaces() {
        val (seededWorkspaces, seededChecks, seededGas) = runBlocking {
            engine.ensureSeeded(fakeIpAssets)
            Triple(
                engine.workspacesFlow.first(),
                engine.securityChecksFlow.first(),
                engine.gasLedgerFlow.first(),
            )
        }
        val (cdpState, cdpNote) = engine.evaluateCdpConnection()

        var screenState by mutableStateOf(
            NexusToolboxUiState(
                activeTab = NexusToolboxTab.CONTRACT_STUDIO,
                workspaces = seededWorkspaces,
                selectedWorkspaceId = seededWorkspaces.first().id,
                securityChecks = seededChecks,
                gasLedger = seededGas,
                ipLiquidatorAssets = fakeIpAssets,
                cdpConnectionState = cdpState,
                cdpCredentialNote = cdpNote,
                baseBlockNumber = 62297386L,
                baseGasGwei = 0.006,
            ),
        )

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                NexusToolboxScreen(
                    state = screenState,
                    onSelectTab = { tab -> screenState = screenState.copy(activeTab = tab) },
                    onSelectWorkspace = { id -> screenState = screenState.copy(selectedWorkspaceId = id) },
                    onRefreshStatus = {},
                    onCompileWorkspace = { _, _, _, _, _, _, _ -> },
                    onRunSecurityScan = {},
                    onToggleFounderApproval = { _, _ -> },
                    onDeployViaFactory = { _, _ -> },
                    onVerifyDeploymentTx = {},
                    onRecordGasEstimate = { _, _, _, _ -> },
                    onConnectWallet = {},
                    onCopyText = { _, _ -> },
                    onDismissMessages = {},
                )
            }
        }

        composeRule.onNodeWithTag("nexus_toolbox_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Workspaces: 12").assertIsDisplayed()
        composeRule.onNodeWithText("CDP: NOT CONNECTED").assertIsDisplayed()
        composeRule.onNodeWithTag("nexus_toolbox_list")
            .performScrollToNode(hasTestTag("nexus_compile_contract_btn"))
        composeRule.onNodeWithTag("nexus_toolbox_list")
            .performTouchInput { swipeUp() }
        composeRule.onNodeWithTag("nexus_compile_contract_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("nexus_toolbox_list")
            .performScrollToNode(hasTestTag("nexus_tab_security_lab"))
        composeRule.onNodeWithTag("nexus_tab_security_lab").performClick()
        composeRule.onNodeWithTag("nexus_toolbox_list")
            .performScrollToNode(hasTestTag("nexus_run_security_scan_btn"))
        composeRule.onNodeWithTag("nexus_run_security_scan_btn").assertIsDisplayed()

        composeRule.onNodeWithTag("nexus_toolbox_list")
            .performScrollToNode(hasTestTag("nexus_tab_deployment_management"))
        composeRule.onNodeWithTag("nexus_tab_deployment_management").performClick()
        composeRule.onNodeWithTag("nexus_toolbox_list")
            .performScrollToNode(hasTestTag("nexus_cdp_requirement_banner"))
        composeRule.onNodeWithTag("nexus_cdp_requirement_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("nexus_toolbox_list")
            .performTouchInput { swipeUp() }
        composeRule.onNodeWithTag("nexus_founder_approval_switch").assertIsDisplayed()

        composeRule.onNodeWithTag("nexus_toolbox_list")
            .performScrollToNode(hasTestTag("nexus_tab_gasless_center"))
        composeRule.onNodeWithTag("nexus_tab_gasless_center").performClick()
        composeRule.onNodeWithTag("nexus_toolbox_list")
            .performScrollToNode(hasTestTag("nexus_record_gas_ledger_btn"))
        composeRule.onNodeWithTag("nexus_toolbox_list")
            .performTouchInput { swipeUp() }
        composeRule.onNodeWithTag("nexus_record_gas_ledger_btn").assertIsDisplayed()
    }
}
