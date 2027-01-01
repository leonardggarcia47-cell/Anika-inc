package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.androidtools.OfficialAndroidSuiteEngine
import com.example.data.model.AnikaSeedData
import com.example.data.model.FinOsDomainTab
import com.example.data.model.FinOsRoyaltyStatementEntity
import com.example.data.model.FinOsTreasuryAccountEntity
import com.example.finos.AnikaFinOsUiState
import com.example.finos.AutoBankToolKind
import com.example.finos.AutomatedBankingReadWriteEngine
import com.example.finos.BankSkillsAndWritePermissionsEngine
import com.example.finos.BankWritePermissionInput
import com.example.finos.BankWriteScope
import com.example.finos.FinOsFinancialStatements
import com.example.ui.components.BaseDeployAndAutoBankSection
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BASE_MAINNET_CHAIN_ID
import com.example.wallet.BaseIpContractKind
import com.example.wallet.BaseIpRoyaltyContractEngine
import com.example.wallet.BaseWalletConnectionUtilities
import com.example.wallet.LeonardGarciaRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.web3j.crypto.Keys
import org.web3j.crypto.Sign
import org.web3j.utils.Numeric
import java.math.BigInteger
import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BaseDeployWalletAndAutoBankingRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_base_ip_royalty_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("anika_base_wallet_connections_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("anika_automated_banking_rw_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("anika_bank_skills_write_perms_v1", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("anika_banking_connections_suite", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun baseIpDeploymentTools_create2CalldataAndFeeEstimate_workAndChainIntact() {
        val owner = LeonardGarciaRegistry.VALIDATOR_ADDRESS
        val initCode = BaseIpRoyaltyContractEngine.appendOwnerRoyaltyConstructorArgs(
            baseInitCodeHex = LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE,
            ownerAddress = owner,
            royaltyBps = 1000,
        )
        assertTrue(initCode.startsWith("0x"))
        assertTrue(initCode.length > LeonardGarciaRegistry.ANIKA_RWA_DEPLOY_BYTECODE.length)

        val pred1 = BaseIpRoyaltyContractEngine.predictCreate2Address(owner, "anika-ip-salt-1", initCode)
        val pred2 = BaseIpRoyaltyContractEngine.predictCreate2Address(owner, "anika-ip-salt-1", initCode)
        assertEquals(pred1.predictedAddress, pred2.predictedAddress)
        assertTrue(BaseIpRoyaltyContractEngine.isValidAddress(pred1.predictedAddress))

        val cost = BaseIpRoyaltyContractEngine.estimateDeploymentCost(initCode, baseFeeGwei = 0.01, priorityFeeGwei = 0.002, ethUsdPrice = 2500.0)
        assertTrue(cost.withinEip170Limit)
        assertTrue(cost.estimatedGasUnits > 53_000L)

        // Calldata encoders
        val approveCd = BaseIpRoyaltyContractEngine.encodeErc20ApproveCalldata(owner, BigInteger.TEN)
        assertTrue(approveCd.startsWith(BaseIpRoyaltyContractEngine.functionSelector("approve(address,uint256)")))
        val distCd = BaseIpRoyaltyContractEngine.encodeDistributeRoyaltiesCalldata()
        assertEquals(BaseIpRoyaltyContractEngine.functionSelector("distribute()"), distCd)
        val releaseCd = BaseIpRoyaltyContractEngine.encodeReleasePullRoyaltyCalldata(owner)
        assertTrue(releaseCd.startsWith(BaseIpRoyaltyContractEngine.functionSelector("release(address)")))

        // Deployment bundle export JSON
        val pkgJson = BaseIpRoyaltyContractEngine.buildBaseDeploymentPackageJson(
            kind = BaseIpContractKind.ERC721_IP_ROYALTY,
            contractName = "AnikaIpMaster8453",
            symbol = "ANIKAIP",
            deployerAddress = owner,
            nonce = 4L,
            saltLabel = "anika-ip-salt-1",
            royaltyBps = 1000,
            recipients = BaseIpRoyaltyContractEngine.defaultRoyaltyRecipients(owner),
        )
        val parsed = JSONObject(pkgJson)
        assertEquals(BASE_MAINNET_CHAIN_ID, parsed.getLong("chainId"))
        assertEquals(pred1.predictedAddress, parsed.getString("predictedCreate2Address"))
        assertEquals(64, parsed.getString("soliditySha256").length)
    }

    @Test
    fun baseWalletUtilities_siweEip191VerificationEip681AndSessionChain_workCorrectly() {
        // Generate ephemeral ECDSA secp256k1 keypair using Web3j Keys
        val ecKeys = Keys.createEcKeyPair()
        val address = Keys.toChecksumAddress("0x" + Keys.getAddress(ecKeys.publicKey))

        val readiness = BaseWalletConnectionUtilities.evaluateWalletSessionReadiness(
            walletAddress = address,
            connectedChainId = 8453L,
            coinbaseWalletInstalled = true,
            walletConnected = true,
            ethBalanceEth = 0.25,
        )
        assertTrue(readiness.isOnBaseMainnet)
        assertEquals(100, readiness.readyScorePct)

        val siweMsg = BaseWalletConnectionUtilities.buildEip4361SiweMessage(
            walletAddress = address,
            nonce = "nonce8453abc",
            chainId = 8453L,
        )
        assertTrue(siweMsg.contains("Chain ID: 8453"))
        assertTrue(siweMsg.contains(address))

        // Sign EIP-191 personal message with ECKeyPair and verify recovery
        val sigData = Sign.signPrefixedMessage(siweMsg.toByteArray(Charsets.UTF_8), ecKeys)
        val sigBytes = ByteArray(65)
        System.arraycopy(sigData.r, 0, sigBytes, 0, 32)
        System.arraycopy(sigData.s, 0, sigBytes, 32, 32)
        sigBytes[64] = sigData.v[0]
        val sigHex = Numeric.toHexString(sigBytes)

        val verify = BaseWalletConnectionUtilities.verifySiwePersonalSignature(
            message = siweMsg,
            signatureHex = sigHex,
            expectedAddress = address,
        )
        assertTrue(verify.isValid)
        assertEquals(address, verify.recoveredAddress)

        // EIP-681 URI & Switch Chain JSON & Watch Asset
        val eip681 = BaseWalletConnectionUtilities.buildEip681TransferOrCallUriCheckHelper(address)
        assertTrue(eip681.startsWith("ethereum:${AnikaSeedData.ANIKA_TOKEN_ADDRESS}@8453/transfer?address=$address&uint256=500"))

        val switchJson = JSONObject(BaseWalletConnectionUtilities.buildSwitchOrAddBaseChainRpcJson())
        assertEquals("wallet_switchEthereumChain", switchJson.getJSONObject("switchChain").getString("method"))
        assertEquals("0x2105", switchJson.getJSONObject("switchChain").getJSONArray("params").getJSONObject(0).getString("chainId"))

        val callbackDiag = BaseWalletConnectionUtilities.parseWalletCallbackUri("anikainc://wallet-callback?address=$address&chainId=8453")
        assertTrue(callbackDiag.isValidCallback)
        assertEquals(8453L, callbackDiag.chainId)

        // Record audit events & verify SHA-256 chain
        BaseWalletConnectionUtilities.recordWalletConnectionEvent(
            context = context,
            eventType = com.example.wallet.WalletConnectionEventType.SIWE_VERIFIED,
            walletAddress = address,
            chainId = 8453L,
            detail = "SIWE Base 8453 session verified",
        )
        val chain = BaseWalletConnectionUtilities.verifyWalletConnectionChain(context)
        assertTrue(chain.isIntact)
        assertEquals(1, chain.totalRecords)
    }

    private fun BaseWalletConnectionUtilities.buildEip681TransferOrCallUriCheckHelper(address: String): String =
        buildEip681Uri(
            targetContractOrRecipient = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
            chainId = 8453L,
            erc20Recipient = address,
            tokenAmountUnits = BigInteger("500"),
        )

    @Test
    fun automatedBankingReadAndWriteTools_enforceWriteGrantsOfacAndMaintain17AuditLedgers() {
        val sampleState = sampleFinOsState()

        // 1. All 4 READ tools execute cleanly with zero mutation
        val liqRead = AutomatedBankingReadWriteEngine.readLiquidityAndCashflow(context, sampleState)
        assertEquals(75_000.0, liqRead.liquidityTotalUsd, 0.01)
        assertEquals(8_500.0, liqRead.pendingRoyaltiesUsd, 0.01)

        val compRead = AutomatedBankingReadWriteEngine.readRoutingAndComplianceDossier(
            context = context,
            routingOrIbanOrBic = "021000021",
            counterpartyName = "Garcia Sounds Distribution",
            countryCode = "US",
        )
        assertTrue(compRead.routingValid)
        assertTrue(compRead.complianceClear)

        val camtRead = AutomatedBankingReadWriteEngine.readCamt053ReconciliationAudit(
            context = context,
            statementAmountsCsv = "10000.00, 5000.00",
            expectedTotalUsd = 15_000.00,
        )
        assertTrue(camtRead.reconcileBalanced)

        val railRead = AutomatedBankingReadWriteEngine.readOptimalPaymentRailQuotes(context, 12_000.0, urgent = true)
        assertTrue(railRead.railQuotes.first { it.recommended }.id == "fednow")

        // 2. WRITE tool WITHOUT grant must be BLOCKED
        val blockedNoGrant = AutomatedBankingReadWriteEngine.executeAutomatedWriteTool(
            context = context,
            tool = AutoBankToolKind.WRITE_FEDNOW_ISO20022_STAGE,
            grantId = null,
            amountUsd = 2_500.0,
        )
        assertFalse(blockedNoGrant.authorized)
        assertTrue(blockedNoGrant.record.outcomeLabel.contains("BLOCKED"))

        // 3. Issue active grant covering Treasury, FedNow, NACHA, Royalty, Base USDC
        val grant = BankSkillsAndWritePermissionsEngine.createWritePermission(
            context = context,
            input = BankWritePermissionInput(
                grantorName = "Leonard Garcia (CEO)",
                granteeOrAgentName = "ANIKA Auto Banking Engine",
                allowedScopes = setOf(
                    BankWriteScope.TREASURY_TRANSFER_WRITE,
                    BankWriteScope.FEDNOW_ISO_WRITE,
                    BankWriteScope.NACHA_ACH_WRITE,
                    BankWriteScope.ROYALTY_DISBURSAL_WRITE,
                    BankWriteScope.BASE_USDC_WRITE,
                ),
                maxSingleTransferUsd = 10_000.0,
                dailyLimitUsd = 25_000.0,
                esignIntentConfirmed = true,
                dualControlRequired = false,
                memoNote = "Automated banking R/W test grant",
            ),
        ).getOrThrow()

        // 4. OFAC-blocked country must fail even with active grant
        val blockedOfac = AutomatedBankingReadWriteEngine.executeAutomatedWriteTool(
            context = context,
            tool = AutoBankToolKind.WRITE_FEDNOW_ISO20022_STAGE,
            grantId = grant.grantId,
            amountUsd = 1_000.0,
            countryCode = "KP",
        )
        assertFalse(blockedOfac.authorized)
        assertEquals("BLOCKED_OFAC_HOLD", blockedOfac.record.outcomeLabel)

        // 5. Authorized WRITE tools execute & emit packets/EIP-681
        val fednowWrite = AutomatedBankingReadWriteEngine.executeAutomatedWriteTool(
            context = context,
            tool = AutoBankToolKind.WRITE_FEDNOW_ISO20022_STAGE,
            grantId = grant.grantId,
            amountUsd = 2_500.0,
            destinationRoutingOrBic = "121000358",
            counterpartyName = "Garcia Audio Studio LLC",
        )
        assertTrue(fednowWrite.authorized)
        assertTrue(fednowWrite.artifactBody.contains("pacs.008"))

        val baseUsdcWrite = AutomatedBankingReadWriteEngine.executeAutomatedWriteTool(
            context = context,
            tool = AutoBankToolKind.WRITE_BASE_8453_USDC_INTENT,
            grantId = grant.grantId,
            amountUsd = 500.0,
            destinationAccountOrWallet = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
        )
        assertTrue(baseUsdcWrite.authorized)
        assertTrue(baseUsdcWrite.eip681Uri.orEmpty().contains("@8453/transfer"))

        // 6. Revoke grant & confirm subsequent write is blocked
        BankSkillsAndWritePermissionsEngine.revokeWritePermission(context, grant.grantId)
        val blockedRevoked = AutomatedBankingReadWriteEngine.executeAutomatedWriteTool(
            context = context,
            tool = AutoBankToolKind.WRITE_TREASURY_LIQUIDITY_SWEEP,
            grantId = grant.grantId,
            amountUsd = 500.0,
        )
        assertFalse(blockedRevoked.authorized)

        // 7. Verify automated banking chain & 17-ledger suite integrity
        val autoChain = AutomatedBankingReadWriteEngine.verifyAutomatedBankingChain(context)
        assertTrue(autoChain.isIntact)
        assertEquals(9, autoChain.totalRecords)

        val suite = OfficialAndroidSuiteEngine.runFullSuiteAudit(context)
        assertEquals(23, suite.ledgers.size)
        assertTrue(suite.allChainsIntact)
        assertTrue(suite.ledgers.any { it.ledgerId == "base_wallet_sessions" })
        assertTrue(suite.ledgers.any { it.ledgerId == "automated_banking_tools" })
    }

    @Test
    fun baseDeployAndAutoBankSection_allFourTabsInteractiveEndToEnd() {
        var sweepCalls = 0
        composeRule.setContent {
            AnikaTheme {
                BaseDeployAndAutoBankSection(
                    finOsState = sampleFinOsState(),
                    onCopyText = { _, _ -> },
                    onOpenUrl = {},
                    onExecuteTreasuryTransfer = { _, _, _, _ -> sweepCalls++ },
                    onExecutePayment = { _, _, _, _, _, _, _ -> },
                    onPayGarciaRoyalty = {},
                )
            }
        }

        // Tab 1: Stage Base 8453 Deploy Bundle
        composeRule.onNodeWithTag("bdab_lazy_list").performScrollToNode(hasTestTag("bdab_deploy_stage_btn"))
        composeRule.onNodeWithTag("bdab_deploy_stage_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bdab_lazy_list").performScrollToNode(hasTestTag("bdab_deploy_bundle_card"))
        composeRule.onNodeWithTag("bdab_deploy_bundle_card").assertIsDisplayed()

        // Tab 2: Wallet Connect utilities
        composeRule.onNodeWithTag("bdab_tab_wallet").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bdab_lazy_list").performScrollToNode(hasTestTag("bdab_wallet_siwe_eip681_btn"))
        composeRule.onNodeWithTag("bdab_wallet_siwe_eip681_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bdab_lazy_list").performScrollToNode(hasTestTag("bdab_wallet_siwe_card"))
        composeRule.onNodeWithTag("bdab_wallet_siwe_card").assertIsDisplayed()

        // Tab 3: Auto Bank READ tools
        composeRule.onNodeWithTag("bdab_tab_read").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bdab_lazy_list").performScrollToNode(hasTestTag("bdab_read_liquidity_btn"))
        composeRule.onNodeWithTag("bdab_read_liquidity_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bdab_lazy_list").performScrollToNode(hasTestTag("bdab_read_report_card"))
        composeRule.onNodeWithTag("bdab_read_report_card").assertIsDisplayed()

        // Tab 4: Auto Bank WRITE tools (Authorize Grant + Execute Treasury Sweep)
        composeRule.onNodeWithTag("bdab_tab_write").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bdab_lazy_list").performScrollToNode(hasTestTag("bdab_write_quick_grant_btn"))
        composeRule.onNodeWithTag("bdab_write_quick_grant_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bdab_lazy_list").performScrollToNode(hasTestTag("bdab_write_execute_btn"))
        composeRule.onNodeWithTag("bdab_write_execute_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bdab_lazy_list").performScrollToNode(hasTestTag("bdab_write_outcome_card"))
        composeRule.onNodeWithTag("bdab_write_outcome_card").assertIsDisplayed()
        assertEquals(1, sweepCalls)
    }

    private fun sampleFinOsState(): AnikaFinOsUiState {
        return AnikaFinOsUiState(
            activeTab = FinOsDomainTab.BASE_DEPLOY_AND_AUTO_BANK,
            statements = FinOsFinancialStatements(
                internalCashCents = 5_000_000L, // $50,000
                externalConnectedCashCents = 2_500_000L, // $25,000
                recognizedRevenueCents = 3_000_000L, // $30,000
            ),
            treasuryAccounts = listOf(
                FinOsTreasuryAccountEntity(
                    accountId = "acct_operating",
                    entityId = "anika_operating",
                    accountName = "ANIKA Operating Checking",
                    accountClass = "OPERATING_CASH",
                    railKind = "INTERNAL_LEDGER",
                    externalProviderName = "ANIKA Internal Treasury",
                    maskedAccountRef = "****0001",
                    balanceCents = 5_000_000L,
                    connectionStatus = "INTERNAL_OPERATIONAL",
                    lastSyncedUtc = "2026-12-31T00:00:00Z",
                    updatedAtEpochMs = 1L,
                ),
                FinOsTreasuryAccountEntity(
                    accountId = "acct_reserve",
                    entityId = "anika_reserve",
                    accountName = "ANIKA Reserve Escrow",
                    accountClass = "ESCROW_VAULT",
                    railKind = "INTERNAL_LEDGER",
                    externalProviderName = "ANIKA Reserve",
                    maskedAccountRef = "****0002",
                    balanceCents = 2_500_000L,
                    connectionStatus = "INTERNAL_OPERATIONAL",
                    lastSyncedUtc = "2026-12-31T00:00:00Z",
                    updatedAtEpochMs = 1L,
                ),
            ),
            royaltyStatements = listOf(
                FinOsRoyaltyStatementEntity(
                    statementId = "roy_001",
                    entityId = "anika_operating",
                    musicOrIpAssetId = "asset_01",
                    assetTitle = "Garcia Master Catalog",
                    licenseeName = "Leonard Garcia",
                    agreementRef = "GARCIA-MASTER-2026",
                    meteredUsageCount = 100_000L,
                    grossRevenueCents = 1_000_000L,
                    royaltyRateBps = 8500,
                    payableRoyaltyCents = 850_000L,
                    payoutStatus = "CALCULATED",
                    periodLabel = "Q4 2026",
                    updatedAtUtc = "2026-12-31T00:00:00Z",
                    updatedAtEpochMs = 1L,
                ),
            ),
        )
    }
}
