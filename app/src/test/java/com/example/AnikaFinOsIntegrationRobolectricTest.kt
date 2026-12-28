package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.AnikaSeedData
import com.example.data.model.FinOsDomainTab
import com.example.data.model.FinOsRailKind
import com.example.data.model.FinOsTxStatus
import com.example.data.repository.AnikaRepository
import com.example.finos.AnikaFinOsUiState
import com.example.ui.screens.AnikaFinOsScreen
import com.example.ui.theme.AnikaTheme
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AnikaFinOsIntegrationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var repository: AnikaRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AnikaRepository(
            dao = db.creatorLinkDao(),
            ledgerDao = db.ledgerAuditDao(),
            verifiedAssetDao = db.verifiedAssetDao(),
            recipeDeedDao = db.recipeDeedDao(),
            ownershipAttestationDao = db.ownershipAttestationDao(),
            ethPriceAlertDao = db.ethPriceAlertDao(),
            agentTradeProposalDao = db.agentTradeProposalDao(),
            rpcNodePingDao = db.rpcNodePingDao(),
            dataRevenueDisclosureDao = db.dataRevenueDisclosureDao(),
            onchainDeploymentDao = db.onchainDeploymentDao(),
            museSocialDao = db.museSocialDao(),
            autonomousDao = db.autonomousDao(),
            museAcademyDao = db.museAcademyDao(),
            universalConnectDao = db.universalConnectDao(),
            movieStudioDao = db.movieStudioDao(),
            blockchainDao = db.blockchainDao(),
            securityIntelligenceDao = db.securityIntelligenceDao(),
            ipValuationDao = db.ipValuationDao(),
            musicAssetDao = db.musicAssetDao(),
            nftAgentDao = db.nftAgentDao(),
            coinbaseControlDao = db.coinbaseControlDao(),
            masterIpCatalogDao = db.masterIpCatalogDao(),
            nexusToolboxDao = db.nexusToolboxDao(),
            garciaExchangeDao = db.garciaExchangeDao(),
            aiDevPlatformDao = db.aiDevPlatformDao(),
            museBusinessOpsDao = db.museBusinessOpsDao(),
            universalAssetMobilityDao = db.universalAssetMobilityDao(),
            uccProviderDao = db.uccProviderDao(),
            anikaFinOsDao = db.anikaFinOsDao(),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun bankingAndMultiEntitySeparationPlusTrialBalanceHold() = runBlocking {
        repository.ensureFinOsSeeded()
        val accounts = repository.finOsAccountsFlow.first()
        val extBank = accounts.first { it.railKind == FinOsRailKind.EXTERNAL_BANK_RAIL.name }
        assertEquals("CONFIGURATION_REQUIRED", extBank.connectionStatus)
        assertEquals(0L, extBank.balanceCents)

        // Create subsidiary entity & execute internal transfer
        val entRes = repository.createFinOsEntity("ANIKA Media Labs LLC", "LLC", "US-WA")
        assertTrue(entRes.isSuccess)
        val beforeSrc = db.anikaFinOsDao().getTreasuryAccountById("ACCT-ANIKA-OP-INT")!!.balanceCents
        val beforeDst = db.anikaFinOsDao().getTreasuryAccountById("ACCT-GARCIA-ROY-INT")!!.balanceCents

        val trfRes = repository.executeFinOsTreasuryTransfer(
            sourceAccountId = "ACCT-ANIKA-OP-INT",
            destinationAccountId = "ACCT-GARCIA-ROY-INT",
            amountUsd = 1000.0,
            memo = "Q4 Sync Studio Transfer",
            idempotencyKey = "TEST-TRF-1000",
        )
        assertTrue(trfRes.isSuccess)
        assertEquals(beforeSrc - 100_000L, db.anikaFinOsDao().getTreasuryAccountById("ACCT-ANIKA-OP-INT")!!.balanceCents)
        assertEquals(beforeDst + 100_000L, db.anikaFinOsDao().getTreasuryAccountById("ACCT-GARCIA-ROY-INT")!!.balanceCents)

        // External bank transfer without secrets fails honestly & stays FAILED_RECOVERABLE (never SETTLED)
        val extFail = repository.executeFinOsPayment(
            direction = "PAYOUT",
            entityId = "ENT-ANIKA-INC",
            counterparty = "External Bank Wire",
            amountUsd = 250.0,
            railKind = FinOsRailKind.EXTERNAL_BANK_RAIL,
            accountId = "ACCT-EXT-FEDNOW-BANK",
            idempotencyKey = "TEST-EXT-FAIL-1",
        )
        assertTrue(extFail.isFailure)
        val failedTx = db.anikaFinOsDao().getUniversalTransactionByIdempotencyKey("TEST-EXT-FAIL-1")!!
        assertEquals(FinOsTxStatus.FAILED_RECOVERABLE.name, failedTx.settlementStatus)

        // Trial Balance strictly balanced & biz_tools 343 untouched
        repository.ensureMuseBusinessOpsSeeded()
        assertEquals(343, db.museBusinessOpsDao().getToolCount())
        val gl = db.museBusinessOpsDao().getAllAccountingEntriesSnapshot()
        val stmts = repository.finOsCoordinator.buildFinancialStatements(
            accounts = db.anikaFinOsDao().getTreasuryAccountsOnce(),
            subscriptions = db.anikaFinOsDao().getSubscriptionsOnce(),
            invoices = db.anikaFinOsDao().getInvoicesOnce(),
            pledges = db.anikaFinOsDao().getCollateralPledgesOnce(),
            facilities = db.anikaFinOsDao().getCapitalFacilitiesOnce(),
            royalties = db.anikaFinOsDao().getRoyaltyStatementsOnce(),
            glEntries = gl,
        )
        assertTrue(stmts.isTrialBalanceBalanced)
        assertEquals(stmts.trialBalanceDebitsCents, stmts.trialBalanceCreditsCents)
    }

    @Test
    fun universalTxIdempotencyFounderMfaAndRecoveryWorkEndToEnd() = runBlocking {
        repository.ensureFinOsSeeded()
        val txEngine = repository.finOsCoordinator.txEngine

        // Unverified MFA rejected
        val mfaBlocked = txEngine.executeTransaction(
            idempotencyKey = "TEST-MFA-FAIL",
            originatingEntityId = "ENT-ANIKA-INC",
            counterparty = "Test Counterparty",
            txCategory = "PAYMENT_PAYOUT",
            amountCents = 5_000L,
            requiresFounderGate = true,
            mfaVerified = false,
            debitAccountName = "Accounts Payable",
            creditAccountName = "Cash — ACCT-ANIKA-OP-INT",
        )
        assertTrue(mfaBlocked.isFailure)

        // Strict idempotency: executing same idempotencyKey twice returns same tx and only posts GL once
        val glCountBefore = db.museBusinessOpsDao().getAllAccountingEntriesSnapshot().size
        val first = txEngine.executeTransaction(
            idempotencyKey = "IDEMP-SINGLE-POST-01",
            originatingEntityId = "ENT-ANIKA-INC",
            counterparty = "Vendor A",
            txCategory = "PAYMENT_PAYOUT",
            amountCents = 25_000L,
            requiresFounderGate = true,
            mfaVerified = true,
            debitAccountName = "Operating Expense",
            creditAccountName = "Cash — ACCT-ANIKA-OP-INT",
        ).getOrThrow()
        val second = txEngine.executeTransaction(
            idempotencyKey = "IDEMP-SINGLE-POST-01",
            originatingEntityId = "ENT-ANIKA-INC",
            counterparty = "Vendor A",
            txCategory = "PAYMENT_PAYOUT",
            amountCents = 25_000L,
            requiresFounderGate = true,
            mfaVerified = true,
            debitAccountName = "Operating Expense",
            creditAccountName = "Cash — ACCT-ANIKA-OP-INT",
        ).getOrThrow()
        assertEquals(first.txId, second.txId)
        assertEquals(glCountBefore + 1, db.museBusinessOpsDao().getAllAccountingEntriesSnapshot().size)

        // Reconcile settled tx
        val rec = repository.reconcileFinOsTransaction(first.txId).getOrThrow()
        assertEquals("RECONCILED", rec.reconciliationStatus)
    }

    @Test
    fun commerceSubscriptionMeteringDeferredRevenueAndRefundFlow() = runBlocking {
        repository.ensureFinOsSeeded()
        repository.recordFinOsUsageUnits("SUB-ANK-IP-02", 100L).getOrThrow()

        // Bill as deferred revenue
        val inv = repository.issueAndSettleFinOsInvoice(
            subscriptionId = "SUB-ANK-IP-02",
            discountUsd = 25.0,
            recognizeImmediately = false,
        ).getOrThrow()
        assertTrue(inv.deferredRevenueCents > 0L)
        assertEquals(0L, inv.revenueRecognizedCents)

        // Recognize deferred revenue -> GL moves liability to Operating Revenue
        val recognized = repository.recognizeFinOsDeferredRevenue(inv.invoiceId).getOrThrow()
        assertEquals(0L, recognized.deferredRevenueCents)
        assertEquals(inv.totalCents, recognized.revenueRecognizedCents)

        // Partial refund
        val refunded = repository.refundFinOsInvoice(inv.invoiceId, 50.0).getOrThrow()
        assertEquals("PARTIAL_REFUND", refunded.status)
        assertEquals(5_000L, refunded.refundedCents)
    }

    @Test
    fun tokenizedIpCollateralUccCapitalAdvanceRepaymentAndReleaseLifecycle() = runBlocking {
        repository.ensureFinOsSeeded()

        // Tokenize new IP collateral without duplicating $ANIKA
        val pledge = repository.tokenizeFinOsIpCollateral(
            universalAssetId = "UA-FINOS-TEST-PATENT",
            assetTitle = "ANIKA Edge Acoustic Codec Patent",
            entityId = "ENT-ANIKA-INC",
            tokenStandard = "ERC-721",
            valuationUsd = 500_000.0,
        ).getOrThrow()
        assertEquals("UNPLEDGED", pledge.pledgeStatus)
        assertTrue(db.blockchainDao().getTokenizedAssetsOnce().any { it.assetName == "ANIKA Edge Acoustic Codec Patent" })

        val locked = repository.pledgeAndLockFinOsCollateral(pledge.pledgeId).getOrThrow()
        assertEquals("PLEDGED_LOCKED", locked.pledgeStatus)

        val linked = repository.linkUccFilingToFinOsCollateral(
            pledgeId = pledge.pledgeId,
            uccFilingId = "UCC-TEST-WA-99",
            uccFilingNumberOverride = "WA-2026-99001",
        ).getOrThrow()
        assertEquals("WA-2026-99001", linked.uccFilingNumber)

        // LTV violation rejected (60% > 50% cap)
        val overLtv = repository.createFinOsCapitalAssessment(
            borrowerName = "ANIKA Studio",
            collateralPledgeId = pledge.pledgeId,
            requestedPrincipalUsd = 300_000.0,
            maxLtvPercent = 50,
        )
        assertTrue(overLtv.isFailure)

        // Valid underwriting assessment starts as INTERNAL_ASSESSMENT_ONLY
        val fac = repository.createFinOsCapitalAssessment(
            borrowerName = "ANIKA Studio",
            collateralPledgeId = pledge.pledgeId,
            requestedPrincipalUsd = 100_000.0,
            aprPercent = 12.0,
            maxLtvPercent = 50,
        ).getOrThrow()
        assertEquals("INTERNAL_ASSESSMENT_ONLY", fac.creditAssessmentStatus)

        // Disbursement blocked before Founder approval
        assertTrue(repository.disburseFinOsCapitalFacility(fac.facilityId, 50_000.0).isFailure)

        val approved = repository.approveFinOsCapitalFacility(fac.facilityId).getOrThrow()
        assertEquals("FOUNDER_APPROVED", approved.creditAssessmentStatus)

        val disbursed = repository.disburseFinOsCapitalFacility(fac.facilityId, 50_000.0).getOrThrow()
        assertEquals("DISBURSED", disbursed.creditAssessmentStatus)
        assertTrue(disbursed.outstandingObligationCents >= 5_000_000L)

        // Collateral release blocked while debt unpaid
        assertTrue(repository.releaseFinOsCollateral(pledge.pledgeId).isFailure)

        // Full repayment clears debt and unlocks collateral release
        val repayUsd = disbursed.outstandingObligationCents / 100.0
        val repaid = repository.repayFinOsCapitalFacility(fac.facilityId, repayUsd).getOrThrow()
        assertEquals("REPAID", repaid.creditAssessmentStatus)
        assertEquals(0L, repaid.outstandingObligationCents)

        val released = repository.releaseFinOsCollateral(pledge.pledgeId).getOrThrow()
        assertEquals("RELEASED", released.pledgeStatus)
    }

    @Test
    fun garciaSoundsRoyaltiesAndUnifiedFinOsScreenRenderCorrectly() = runBlocking {
        repository.ensureFinOsSeeded()
        val stmt = repository.createGarciaSoundsRoyaltyStatement(
            assetTitle = "Pacific Bass 528Hz Master",
            licenseeName = "West Coast Cinema",
            meteredUsageCount = 5000L,
            grossRevenueUsd = 8000.0,
            royaltyRatePercent = 25.0,
        ).getOrThrow()
        assertEquals(200_000L, stmt.payableRoyaltyCents)
        val acctBefore = db.anikaFinOsDao().getTreasuryAccountById("ACCT-GARCIA-ROY-INT")!!.balanceCents
        val paid = repository.payGarciaSoundsRoyaltyStatement(stmt.statementId).getOrThrow()
        assertEquals("PAID", paid.payoutStatus)
        val acctAfter = db.anikaFinOsDao().getTreasuryAccountById("ACCT-GARCIA-ROY-INT")!!.balanceCents
        assertEquals(acctBefore + stmt.payableRoyaltyCents, acctAfter)
        assertTrue(db.musicAssetDao().getRoyaltiesForAssetOnce(stmt.musicOrIpAssetId).isNotEmpty())

        val entitiesList = db.anikaFinOsDao().getEntitiesOnce()
        val accountsList = db.anikaFinOsDao().getTreasuryAccountsOnce()
        val pledgesList = db.anikaFinOsDao().getCollateralPledgesOnce()
        val facilitiesList = db.anikaFinOsDao().getCapitalFacilitiesOnce()
        val royaltiesList = db.anikaFinOsDao().getRoyaltyStatementsOnce()
        val txsList = db.anikaFinOsDao().getUniversalTransactionsOnce()

        var selectedTab = FinOsDomainTab.EXECUTIVE
        composeRule.setContent {
            AnikaTheme {
                AnikaFinOsScreen(
                    state = AnikaFinOsUiState(
                        activeTab = selectedTab,
                        entities = entitiesList,
                        treasuryAccounts = accountsList,
                        collateralPledges = pledgesList,
                        capitalFacilities = facilitiesList,
                        royaltyStatements = royaltiesList,
                        universalTransactions = txsList,
                        anikaTokenAddress = AnikaSeedData.ANIKA_TOKEN_ADDRESS,
                        registeredFinOsToolsCount = 8,
                    ),
                    onSelectTab = { selectedTab = it },
                    onRefreshSeed = {},
                    onDismissBanner = {},
                    onNavigateBack = {},
                    onOpenUccConnect = {},
                    onOpenUniversalAssets = {},
                    onOpenSettlementLog = {},
                    onOpenBusinessOps = {},
                    onCreateEntity = { _, _, _ -> },
                    onExecuteTreasuryTransfer = { _, _, _, _ -> },
                    onCreateCustomer = { _, _, _ -> },
                    onRecordUsageAndSettle = { _, _, _ -> },
                    onRecognizeDeferred = {},
                    onRefundInvoice = { _, _ -> },
                    onExecutePayment = { _, _, _, _, _, _, _ -> },
                    onReconcileTx = {},
                    onRecoverTx = { _, _ -> },
                    onTokenizeIp = { _, _, _, _, _ -> },
                    onPledgeCollateral = {},
                    onLinkUccFiling = { _, _ -> },
                    onReleaseCollateral = {},
                    onCreateCapitalAssessment = { _, _, _, _ -> },
                    onApproveCapitalFacility = {},
                    onDisburseCapitalFacility = { _, _ -> },
                    onRepayCapitalFacility = { _, _ -> },
                    onCreateGarciaRoyalty = { _, _, _, _, _ -> },
                    onPayGarciaRoyalty = {},
                )
            }
        }
        composeRule.onNodeWithTag("anika_fin_os_screen").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("CONSOLIDATED FINANCIAL POSITION", substring = true).fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithTag("finos_tab_CAPITAL_IP_MUSE").performScrollTo().performClick()
        assertEquals(FinOsDomainTab.CAPITAL_IP_MUSE, selectedTab)
    }
}
