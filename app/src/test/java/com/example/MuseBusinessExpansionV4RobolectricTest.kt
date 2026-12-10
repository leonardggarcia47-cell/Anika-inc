package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.BusinessDepartment
import com.example.data.model.BusinessHubSection
import com.example.data.model.BusinessLifecycleState
import com.example.data.model.ContractLifecycleStage
import com.example.data.model.ToolLifecycleStage
import com.example.nexus.BusinessAiBriefResult
import com.example.nexus.MuseBusinessAiClient
import com.example.nexus.MuseBusinessOperationsEngine
import com.example.nexus.MuseBusinessOpsUiState
import com.example.ui.screens.MuseBusinessOpsScreen
import com.example.ui.theme.AnikaTheme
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
class MuseBusinessExpansionV4RobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AnikaDatabase
    private lateinit var engine: MuseBusinessOperationsEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        val fakeAi = object : MuseBusinessAiClient {
            override suspend fun generateExecutiveDecisionBrief(
                topic: String,
                factualLedgerContext: String,
            ): Result<BusinessAiBriefResult> = Result.success(
                BusinessAiBriefResult(
                    title = "Executive Brief: $topic",
                    recommendation = "Maintain balanced GL and prioritize WA C-Corp portal filing after Owner approval.",
                    riskFlags = "Stripe, Bank Aggregator, and Intellgus partner credentials remain unconfigured.",
                    nextAction = "Approve FIL-WA-ARTICLES-01 and settle CON-LICENSING-001.",
                    modelUsed = "gemini-4-hydrogen",
                ),
            )
        }

        engine = MuseBusinessOperationsEngine(
            dao = db.museBusinessOpsDao(),
            verifiedAssetDao = db.verifiedAssetDao(),
            masterIpCatalogDao = db.masterIpCatalogDao(),
            securityIntelligenceDao = db.securityIntelligenceDao(),
            aiClient = fakeAi,
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun all343ToolsAnd15DepartmentsSeedAccuratelyAndTruthfully() = runBlocking {
        engine.ensureSeeded()
        val tools = db.museBusinessOpsDao().getAllToolsSnapshot()
        assertEquals(343, tools.size)

        BusinessDepartment.entries.forEach { dept ->
            val count = tools.count { it.department == dept.name }
            assertEquals(
                "Section ${dept.sectionNumber} (${dept.displayName}) count mismatch",
                dept.expectedToolCount,
                count,
            )
        }

        val bankStripe = tools.first { it.toolId == "bank_stripe_connector" }
        assertEquals(BusinessLifecycleState.BLOCKED_CREDENTIALS.name, bankStripe.lifecycleState)

        val devRepo = tools.first { it.toolId == "dev_repo_inspector" }
        assertEquals(BusinessLifecycleState.ALREADY_IMPLEMENTED.name, devRepo.lifecycleState)
        assertEquals("AiDeveloperEngineeringEngine", devRepo.reuseTargetEngine)

        val intellgusStatus = tools.first { it.toolId == "intl_provider_status" }
        assertEquals(BusinessLifecycleState.BLOCKED_PROVIDER.name, intellgusStatus.lifecycleState)
    }

    @Test
    fun discoveryEngineReusesExistingToolsAndEnforces11StepLifecycle() = runBlocking {
        engine.ensureSeeded()

        val (reusedTool, wasReused) = engine.discoverOrCreateTool(
            requestedName = "Tool Registry",
            description = "Index tools",
            department = BusinessDepartment.TOOL_CENTER,
        )
        assertTrue(wasReused)
        assertEquals("biz_tool_registry", reusedTool.toolId)
        assertEquals(343, db.museBusinessOpsDao().getToolCount())

        val (created, createdWasReused) = engine.discoverOrCreateTool(
            requestedName = "Maritime Charter Royalty Auditor",
            description = "Specialized maritime licensing audit ledger",
            department = BusinessDepartment.LEGAL_CONTRACTS,
        )
        assertFalse(createdWasReused)
        assertEquals(ToolLifecycleStage.REGISTER.name, created.lifecycleStage)
        assertEquals(344, db.museBusinessOpsDao().getToolCount())

        // Advance INSTALL -> CONFIGURE -> CONNECT -> TEST -> AUTHORIZE -> ACTIVATE
        var latest = created
        repeat(6) {
            latest = engine.advanceToolLifecycle(latest.toolId, ownerAuthorized = true).getOrThrow()
        }
        assertEquals(ToolLifecycleStage.ACTIVATE.name, latest.lifecycleStage)
        assertEquals(BusinessLifecycleState.TESTED_OPERATIONAL.name, latest.lifecycleState)

        // Blocked external tool cannot bypass missing credentials
        val blockedAdvance = engine.advanceToolLifecycle("bank_stripe_connector", ownerAuthorized = true)
        assertTrue(blockedAdvance.isFailure)
    }

    @Test
    fun formationAndRegulatoryFilingsEnforceApprovalSubmissionAndConfirmationSeparation() = runBlocking {
        engine.ensureSeeded()
        val filing = engine.createFormationFiling(
            entityName = "ANIKA INCORPORATED",
            entityStructure = "C-CORP",
            jurisdiction = "Delaware (DE)",
            agencyName = "Delaware Division of Corporations",
            filingType = "Certificate of Incorporation",
            filingFeeUsd = 109.0,
        )
        assertTrue(filing.documentPrepared)
        assertFalse(filing.ownerApproved)
        assertFalse(filing.submittedExternal)
        assertFalse(filing.agencyConfirmed)

        // Cannot submit before owner approves
        assertTrue(engine.recordExternalFilingSubmission(filing.filingId, "DE-REC-1").isFailure)

        val approved = engine.approveFormationFiling(filing.filingId).getOrThrow()
        assertTrue(approved.ownerApproved)

        // Cannot confirm agency receipt before submission
        assertTrue(engine.confirmAgencyFilingReceipt(filing.filingId, "DE-DOCK-1").isFailure)

        val submitted = engine.recordExternalFilingSubmission(filing.filingId, "DE-PORTAL-991").getOrThrow()
        assertTrue(submitted.submittedExternal)
        assertFalse(submitted.agencyConfirmed)
        assertEquals("SUBMITTED_AWAITING_AGENCY", submitted.apiOrPortalStatus)

        val confirmed = engine.confirmAgencyFilingReceipt(filing.filingId, "DE-SR-2026-8841").getOrThrow()
        assertTrue(confirmed.agencyConfirmed)
        assertEquals("OFFICIALLY_CONFIRMED", confirmed.apiOrPortalStatus)
    }

    @Test
    fun contractsAccountingBankingTaxProcurementAndIntellgusEnforceBusinessInvariants() = runBlocking {
        engine.ensureSeeded()

        // 1. Contract lifecycle requires owner approval before SIGN & produces SHA-256 digest
        val contract = engine.createContract(
            contractType = "Service Agreement",
            title = "Enterprise Studio Engineering MSA",
            counterpartyName = "Northwest Audio Labs",
            valueUsd = 10000.0,
            obligationsCsv = "Deliver Build,Monthly Maintenance",
        )
        var c = engine.advanceContractLifecycle(contract.contractId).getOrThrow() // REVIEW
        c = engine.advanceContractLifecycle(c.contractId).getOrThrow() // NEGOTIATE
        c = engine.advanceContractLifecycle(c.contractId).getOrThrow() // APPROVE
        assertTrue(engine.advanceContractLifecycle(c.contractId, grantOwnerApproval = false).isFailure)
        c = engine.advanceContractLifecycle(c.contractId, grantOwnerApproval = true).getOrThrow() // SIGN
        assertEquals(ContractLifecycleStage.SIGN.name, c.lifecycleStage)
        assertEquals(64, c.signedDigestSha256.length)

        // 2. Double-entry accounting rejects invalid postings and maintains Debits == Credits
        assertTrue(
            engine.postBalancedJournalEntry(
                entryCategory = "JOURNAL",
                debitAccount = "1010 Cash",
                creditAccount = "1010 Cash",
                amountUsd = 100.0,
                counterpartyName = "Self",
                memo = "Invalid same account",
            ).isFailure,
        )
        val gl = engine.postBalancedJournalEntry(
            entryCategory = "JOURNAL",
            debitAccount = "1010 · Operating Treasury Cash / Base ETH",
            creditAccount = "4010 · AI Advisory Revenue",
            amountUsd = 4000.0,
            counterpartyName = "Northwest Audio Labs",
            memo = "Advisory milestone paid",
            bankPermissionTier = "EXTERNAL_CREDENTIALS_REQUIRED",
        ).getOrThrow()
        // Cannot dispatch external bank payout without credentials
        assertTrue(engine.authorizeOrReconcilePaymentEntry(gl.entryId, attemptExternalBankDispatch = true).isFailure)

        val taxRes = engine.recordEstimatedTaxReserve(21.0).getOrThrow()
        assertEquals("ESTIMATED", taxRes.authorityClass)
        assertEquals("PREPARED", taxRes.status)

        val snapshot = engine.computeFinancialSnapshot(db.museBusinessOpsDao().getAllAccountingEntriesSnapshot())
        assertTrue(snapshot.isDoubleEntryBalanced)
        assertEquals(snapshot.trialBalanceDebitsCents, snapshot.trialBalanceCreditsCents)

        // 3. Procurement 3-Way Match blocks mismatch & posts AP on match
        assertTrue(engine.performProcurementThreeWayMatch("GearCo", 500.0, 450.0, 500.0).isFailure)
        assertTrue(engine.performProcurementThreeWayMatch("GearCo", 500.0, 500.0, 500.0).isSuccess)

        // 4. Intellgus strictly marked EXTERNAL_PROVIDER
        val intl = engine.createIntellgusServiceRequest(
            serviceCategory = "Tax & Virtual CFO",
            serviceTitle = "Intellgus Quarterly Review",
            scopeDescription = "External CPA verification",
            quotedPriceUsd = 750.0,
        )
        assertTrue(intl.isExternalService)
        assertEquals("PROVIDER_CREDENTIALS_REQUIRED", intl.providerAvailabilityStatus)
        val authIntl = engine.authorizeIntellgusOrder(intl.orderId, hasExternalApiCredentials = false).getOrThrow()
        assertTrue(authIntl.ownerAuthorized)
        assertEquals("PROVIDER_CREDENTIALS_REQUIRED", authIntl.providerAvailabilityStatus)
    }

    @Test
    fun workflows14StepFormationAnd13StepSaleSupportApprovalGateAndErrorRecovery() = runBlocking {
        engine.ensureSeeded()

        val wf = engine.startWorkflow("NEW_BUSINESS_FORMATION", "Delaware C-Corp Launch")
        assertEquals(14, wf.totalSteps)

        // Advance to step 5 (Owner Approval Gate)
        var curr = wf
        repeat(4) {
            curr = engine.advanceWorkflowStep(curr.workflowId, grantOwnerApproval = false).getOrThrow()
        }
        assertEquals(5, curr.currentStepIndex)

        // Blocked without owner approval at gate step 5
        assertTrue(engine.advanceWorkflowStep(curr.workflowId, grantOwnerApproval = false).isFailure)

        // Simulate transient recoverable error then recover
        assertTrue(engine.advanceWorkflowStep(curr.workflowId, grantOwnerApproval = true, simulateTransientError = true).isFailure)
        val recovered = engine.recoverWorkflowError(curr.workflowId).getOrThrow()
        assertEquals("RUNNING", recovered.status)
        assertEquals(1, recovered.retryCount)

        // Advance remaining steps cleanly to completion
        curr = recovered
        while (curr.status != "COMPLETED") {
            curr = engine.advanceWorkflowStep(curr.workflowId, grantOwnerApproval = true).getOrThrow()
        }
        assertEquals("COMPLETED", curr.status)
        assertEquals(14, curr.currentStepIndex)

        // AI Executive Decision Brief
        val brief = engine.generateExecutiveBriefWithAi("Q4 Readiness").getOrThrow()
        assertEquals("gemini-4-hydrogen", brief.modelUsed)
    }

    @Test
    fun composeScreenSwitchesHubsSearchesToolsAndExecutesActions() {
        runBlocking { engine.ensureSeeded() }
        val tools = runBlocking { db.museBusinessOpsDao().getAllToolsSnapshot() }
        val records = runBlocking { db.museBusinessOpsDao().getAllMasterRecordsSnapshot() }
        val filings = runBlocking { db.museBusinessOpsDao().getAllFilingsSnapshot() }
        val contracts = runBlocking { db.museBusinessOpsDao().getAllContractsSnapshot() }
        val entries = runBlocking { db.museBusinessOpsDao().getAllAccountingEntriesSnapshot() }
        val workflows = runBlocking { db.museBusinessOpsDao().getAllWorkflowsSnapshot() }
        val externalOrders = runBlocking { db.museBusinessOpsDao().getAllExternalServiceOrdersSnapshot() }
        val audits = runBlocking { db.museBusinessOpsDao().getAllAuditEventsSnapshot() }
        val kpis = runBlocking { engine.computeBiKpis() }
        val fin = engine.computeFinancialSnapshot(entries)

        var uiState by mutableStateOf(
            MuseBusinessOpsUiState(
                tools = tools,
                masterRecords = records,
                filings = filings,
                contracts = contracts,
                accountingEntries = entries,
                workflows = workflows,
                externalServiceOrders = externalOrders,
                auditEvents = audits,
                kpis = kpis,
                financials = fin,
            ),
        )

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                MuseBusinessOpsScreen(
                    state = uiState,
                    onSelectSection = { sec -> uiState = uiState.copy(activeSection = sec) },
                    onSelectDepartmentFilter = { d -> uiState = uiState.copy(selectedDepartmentFilter = d) },
                    onSelectLifecycleFilter = { l -> uiState = uiState.copy(selectedLifecycleFilter = l) },
                    onUpdateSearchQuery = { q -> uiState = uiState.copy(toolSearchQuery = q) },
                    onDiscoverOrCreateTool = { _, _, _ -> },
                    onAdvanceToolLifecycle = { _, _ -> },
                    onExecuteTool = { id, _ -> uiState = uiState.copy(bannerMessage = "Executed $id") },
                    onCreateFiling = { _, _, _, _, _, _, _ -> },
                    onApproveFiling = {},
                    onRecordFilingSubmission = { _, _ -> },
                    onConfirmAgencyReceipt = { _, _ -> },
                    onCreateContract = { _, _, _, _, _ -> },
                    onAdvanceContract = { _, _ -> },
                    onPostJournalEntry = { _, _, _, _, _, _ -> },
                    onUpdatePaymentEntry = { _, _, _ -> },
                    onRecordQuarterlyTaxEstimate = {},
                    onCreateCommercialSale = { _, _, _ -> },
                    onRunThreeWayMatch = { _, _, _, _ -> },
                    onOnboardWorkforce = { _, _, _ -> },
                    onCreateIntellgusOrder = { _, _, _, _ -> },
                    onAuthorizeIntellgusOrder = {},
                    onStartWorkflow = { _, _ -> },
                    onAdvanceWorkflow = { _, _, _ -> },
                    onRecoverWorkflow = {},
                    onGenerateAiBrief = {},
                    onDismissMessages = { uiState = uiState.copy(bannerMessage = null, errorMessage = null) },
                )
            }
        }

        composeRule.onNodeWithTag("muse_business_ops_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("biz_overview_kpi_card").assertIsDisplayed()

        // Navigate to Tool Center via top section chip & search for Trial Balance tool
        composeRule.onNodeWithTag("biz_hub_tab_tool_center").performScrollTo().performClick()
        composeRule.onNodeWithTag("biz_tool_search_input").performTextInput("Trial Balance")
        composeRule.onNodeWithTag("biz_hub_lazy_list").performScrollToNode(hasTestTag("biz_tool_card_acct_trial_balance"))
        composeRule.onNodeWithTag("biz_tool_card_acct_trial_balance").assertIsDisplayed()
        composeRule.onNodeWithTag("biz_exec_tool_acct_trial_balance").performScrollTo().performClick()
        composeRule.onNodeWithTag("biz_status_banner").assertIsDisplayed()

        // Navigate to Finance/Accounting hub
        composeRule.onNodeWithTag("biz_hub_tab_finance_bank_tax").performScrollTo().performClick()
        composeRule.onNodeWithTag("biz_trial_balance_card").assertIsDisplayed()

        // Navigate to Workflows & Shared Data hub
        composeRule.onNodeWithTag("biz_hub_tab_workflows_data").performScrollTo().performClick()
        composeRule.onNodeWithTag("biz_workflow_launcher_card").assertIsDisplayed()
    }
}
