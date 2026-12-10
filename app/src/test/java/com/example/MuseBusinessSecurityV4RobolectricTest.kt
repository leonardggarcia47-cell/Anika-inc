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
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AnikaDatabase
import com.example.data.model.BusinessDepartment
import com.example.data.model.BusinessHubSection
import com.example.data.model.BusinessRecordType
import com.example.data.model.HighRiskGateType
import com.example.data.model.IncidentLifecycleStage
import com.example.data.model.IncidentSeverity
import com.example.data.model.RbacAction
import com.example.data.model.RbacRoleCategory
import com.example.data.model.SecuritySensitivityLevel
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MuseBusinessSecurityV4RobolectricTest {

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
                    title = topic,
                    recommendation = "Enforce least privilege.",
                    riskFlags = "None",
                    nextAction = "Certify quarterly access.",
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
    fun rbacEnforces8RoleCategoriesLeastPrivilegeAgentBoundsAndSeparationOfDuties() = runBlocking {
        engine.ensureSeeded()
        val sec = engine.securityEngine
        val policies = db.museBusinessOpsDao().getAllRbacPoliciesSnapshot()
        assertEquals(8, policies.size)
        RbacRoleCategory.entries.forEach { cat ->
            assertTrue("Missing role $cat", policies.any { it.roleCategory == cat.name })
        }

        // Agent cannot hold Owner override or standing payment initiation
        val agentPayment = sec.evaluateRbacAccess(
            principalId = "RBAC-AGENT-ORCHESTRATOR",
            department = BusinessDepartment.BANKING_PAYMENTS,
            recordType = BusinessRecordType.ORGANIZATION,
            action = RbacAction.INITIATE_PAYMENT,
        )
        assertFalse(agentPayment.allowed)
        assertEquals(HighRiskGateType.AGENT_PRIVILEGE_ELEVATION, agentPayment.requiresHighRiskGate)

        // Auditor read-only blocked from CREATE/UPDATE
        val auditorWrite = sec.evaluateRbacAccess(
            principalId = "RBAC-AUDITOR-CPA",
            department = BusinessDepartment.ACCOUNTING,
            recordType = BusinessRecordType.DOCUMENT,
            action = RbacAction.CREATE,
        )
        assertFalse(auditorWrite.allowed)

        // Owner high-risk payment requires mandatory HighRiskGate (no standing privilege)
        val ownerPayment = sec.evaluateRbacAccess(
            principalId = "RBAC-OWNER-LEONARD",
            department = BusinessDepartment.BANKING_PAYMENTS,
            recordType = BusinessRecordType.ORGANIZATION,
            action = RbacAction.INITIATE_PAYMENT,
            sensitivity = SecuritySensitivityLevel.RESTRICTED_OWNER_ONLY,
        )
        assertTrue(ownerPayment.allowed)
        assertEquals(HighRiskGateType.PAYMENT_INITIATION, ownerPayment.requiresHighRiskGate)

        // Separation of duties: preparer != approver != submitter
        assertTrue(sec.checkSeparationOfDuties("OP-PREP", "OP-PREP", "SEC-SUB").isFailure)
        assertTrue(sec.checkSeparationOfDuties("OP-PREP", "OWNER-APP", "SEC-SUB").isSuccess)

        // Certify access review
        val certified = sec.certifyPrincipalAccessReview("RBAC-LEAD-FINANCE").getOrThrow()
        assertEquals("CERTIFIED", certified.accessReviewStatus)
    }

    @Test
    fun highRiskGatesEnforceDualControlMfaVaultAndEmergencyOverrideIncident() = runBlocking {
        engine.ensureSeeded()
        val sec = engine.securityEngine

        // Payment gate requires dual control & MFA
        val payGate = sec.requestHighRiskGate(
            gateType = HighRiskGateType.PAYMENT_INITIATION,
            targetRecordId = "GL-2026-0002",
            department = BusinessDepartment.BANKING_PAYMENTS,
            requestedByActor = "RBAC-LEAD-FINANCE",
            actionSummary = "Wire treasury settlement",
            amountUsd = 15_000.0,
        ).getOrThrow()
        assertTrue(payGate.requiresDualControl)
        assertTrue(sec.authorizeHighRiskGate(payGate.gateId, "RBAC-OWNER-LEONARD", "RBAC-OWNER-LEONARD").isFailure)
        assertTrue(sec.authorizeHighRiskGate(payGate.gateId, "RBAC-OWNER-LEONARD", "RBAC-OFFICER-CORP", mfaVerified = false).isFailure)
        val authorizedPay = sec.authorizeHighRiskGate(payGate.gateId, "RBAC-OWNER-LEONARD", "RBAC-OFFICER-CORP", mfaVerified = true).getOrThrow()
        assertEquals("AUTHORIZED", authorizedPay.status)

        // Mass export override requires non-blank justification
        assertTrue(
            sec.requestHighRiskGate(
                gateType = HighRiskGateType.MASS_EXPORT_DLP_OVERRIDE,
                targetRecordId = "ORG-ANIKA-INC",
                department = BusinessDepartment.SECURITY_CONTINUITY,
                requestedByActor = "RBAC-LEAD-FINANCE",
                actionSummary = "Mass export",
                justificationNote = "",
            ).isFailure,
        )

        // Emergency override is Owner-only & creates an immediate Security Incident
        val emergency = sec.requestHighRiskGate(
            gateType = HighRiskGateType.EMERGENCY_OVERRIDE,
            targetRecordId = "FIL-WA-ARTICLES-01",
            department = BusinessDepartment.GOV_REGULATORY,
            requestedByActor = "RBAC-OWNER-LEONARD",
            actionSummary = "Urgent statutory deadline override",
            justificationNote = "Statutory SOS window closes in 1 hour",
        ).getOrThrow()
        assertTrue(sec.authorizeHighRiskGate(emergency.gateId, "RBAC-LEAD-FINANCE").isFailure)
        val emergencyAuth = sec.authorizeHighRiskGate(emergency.gateId, "RBAC-OWNER-LEONARD").getOrThrow()
        assertEquals("AUTHORIZED", emergencyAuth.status)

        val incidents = db.museBusinessOpsDao().getAllSecurityIncidentsV4Snapshot()
        assertTrue(incidents.any { it.detectionSource == "EMERGENCY_OVERRIDE" })
    }

    @Test
    fun incidentLifecycleAndContinuityVerificationExecuteCleanly() = runBlocking {
        engine.ensureSeeded()
        val sec = engine.securityEngine

        var inc = sec.createSecurityIncident(
            title = "Suspicious Credential Reveal Attempt",
            severity = IncidentSeverity.HIGH,
            detectionSource = "SESSION_MONITOR",
            summary = "Unrecognized session requested vault secret.",
        )
        assertEquals(IncidentLifecycleStage.DETECTION.name, inc.stage)

        repeat(5) {
            inc = sec.advanceIncidentStage(inc.incidentId).getOrThrow()
        }
        assertEquals(IncidentLifecycleStage.POST_INCIDENT.name, inc.stage)
        assertEquals("CLOSED", inc.status)
        assertTrue(inc.recoveryVerified)
        assertTrue(inc.accessReviewTriggered)

        // Validate SHA-256 Backup & Recovery Verification Engine
        val validated = sec.runBackupIntegrityValidation("BCP-CRIT-LEDGER-01").getOrThrow()
        assertTrue(validated.restoreTestPassed)
        assertEquals(64, validated.backupChecksumSha256.length)

        val entries = db.museBusinessOpsDao().getAllAccountingEntriesSnapshot()
        val verified = sec.runRecoveryVerificationEngine("BCP-CRIT-LEDGER-01", entries).getOrThrow()
        assertEquals("VERIFIED_READY", verified.recoveryVerificationStatus)
        assertTrue(verified.permissionsVerified && verified.auditTrailVerified && verified.operationalToolsVerified)

        // Tool security metadata
        val hrTool = db.museBusinessOpsDao().getToolById("hr_employee_records")!!
        val meta = sec.computeToolSecurityMetadata(hrTool)
        assertEquals(SecuritySensitivityLevel.CONFIDENTIAL, meta.sensitivityLevel)
        assertNotNull(meta.lastAccessReviewUtc)
    }

    @Test
    fun composeSecurityGovernanceTabRendersAndExecutesControls() {
        runBlocking { engine.ensureSeeded() }
        val dao = db.museBusinessOpsDao()
        val sec = engine.securityEngine
        var uiState by mutableStateOf(
            MuseBusinessOpsUiState(
                activeSection = BusinessHubSection.SECURITY_GOVERNANCE,
                tools = runBlocking { dao.getAllToolsSnapshot() },
                accountingEntries = runBlocking { dao.getAllAccountingEntriesSnapshot() },
                rbacPolicies = runBlocking { dao.getAllRbacPoliciesSnapshot() },
                securityGates = runBlocking { dao.getAllSecurityGatesSnapshot() },
                securityIncidents = runBlocking { dao.getAllSecurityIncidentsV4Snapshot() },
                continuityPlans = runBlocking { dao.getAllContinuityPlansSnapshot() },
                securityPosture = runBlocking { sec.computeSecurityPosture() },
                kpis = runBlocking { engine.computeBiKpis() },
                financials = engine.computeFinancialSnapshot(runBlocking { dao.getAllAccountingEntriesSnapshot() }),
            ),
        )

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                MuseBusinessOpsScreen(
                    state = uiState,
                    onSelectSection = { uiState = uiState.copy(activeSection = it) },
                    onSelectDepartmentFilter = {},
                    onSelectLifecycleFilter = {},
                    onUpdateSearchQuery = {},
                    onDiscoverOrCreateTool = { _, _, _ -> },
                    onAdvanceToolLifecycle = { _, _ -> },
                    onExecuteTool = { _, _ -> },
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
                    onDismissMessages = {},
                    onEvaluateRbac = { pId, dept, recType, act ->
                        val res = runBlocking { sec.evaluateRbacAccess(pId, dept, recType, act) }
                        uiState = uiState.copy(lastRbacCheckResult = res)
                    },
                    onVerifyRecovery = { planId ->
                        val res = runBlocking { sec.runRecoveryVerificationEngine(planId, uiState.accountingEntries) }.getOrThrow()
                        uiState = uiState.copy(
                            continuityPlans = runBlocking { dao.getAllContinuityPlansSnapshot() },
                            bannerMessage = "Verified ${res.planId}",
                        )
                    },
                )
            }
        }

        composeRule.onNodeWithTag("biz_sec_posture_card").assertIsDisplayed()
        composeRule.onNodeWithTag("biz_hub_lazy_list").performScrollToNode(hasTestTag("biz_rbac_eval_btn"))
        composeRule.onNodeWithTag("biz_rbac_eval_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("biz_rbac_eval_result").assertIsDisplayed()

        composeRule.onNodeWithTag("biz_hub_lazy_list").performScrollToNode(hasTestTag("biz_continuity_card_BCP-CRIT-LEDGER-01"))
        composeRule.onNodeWithTag("biz_verify_recovery_BCP-CRIT-LEDGER-01").performScrollTo().performClick()
        composeRule.onNodeWithTag("biz_status_banner").assertIsDisplayed()
    }
}
