package com.example

import android.content.Context
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.RawHttpResponse
import com.example.ucc.LawEnforcementAuditEngine
import com.example.ucc.LeAuditGrade
import com.example.ucc.LeControlStatus
import com.example.ucc.LeDepartmentMetricsInput
import com.example.ucc.LeEncounterType
import com.example.ucc.LeIncidentEvaluationInput
import com.example.ucc.LePublicRecordsRequestInput
import com.example.ucc.LeRecordCategory
import com.example.ucc.PublicRecordsLaw
import com.example.ui.components.LawEnforcementAuditPanel
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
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
@Config(sdk = [36])
class LawEnforcementAuditRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private class FakeOversightTransport(
        private val failOne: Boolean = false,
    ) : ConnectionHttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse {
            return if (failOne && url.contains("cde.ucr.cjis.gov")) {
                RawHttpResponse(code = 502, body = "", latencyMs = 22L, error = "Bad Gateway")
            } else {
                RawHttpResponse(code = 200, body = "<html>ok</html>", latencyMs = 15L)
            }
        }

        override suspend fun postJson(
            url: String,
            jsonBody: String,
            headers: Map<String, String>,
        ): RawHttpResponse = RawHttpResponse(code = 405, body = "", latencyMs = 1L, error = "Method Not Allowed")
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_law_enforcement_audit", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun departmentControls_cyclePersistScoreAndExportTamperEvidentDossier() {
        val initial = LawEnforcementAuditEngine.loadControls(context)
        assertEquals(10, initial.size)
        assertEquals(LeControlStatus.PENDING, initial.first().status)

        val afterPass = LawEnforcementAuditEngine.cycleControlStatus(context, initial.first().id)
        assertEquals(LeControlStatus.PASS, afterPass.first().status)
        assertEquals(LeControlStatus.PASS, LawEnforcementAuditEngine.loadControls(context).first().status)

        // Make 3 controls deficient to trigger SYSTEMIC_RISK (initial[0] is already PASS)
        var current = LawEnforcementAuditEngine.cycleControlStatus(context, initial[0].id) // DEFICIENT
        repeat(2) { current = LawEnforcementAuditEngine.cycleControlStatus(context, initial[1].id) } // DEFICIENT
        repeat(2) { current = LawEnforcementAuditEngine.cycleControlStatus(context, initial[2].id) } // DEFICIENT
        val score = LawEnforcementAuditEngine.computeAuditScore(current)
        assertEquals(3, score.deficientCount)
        assertEquals(LeAuditGrade.SYSTEMIC_RISK, score.grade)
        assertTrue(score.monellExposureNote.contains("12601"))

        val (json, sha) = LawEnforcementAuditEngine.exportAuditDossierJson("City Police Dept", current)
        assertEquals(64, sha.length)
        assertFalse(json.contains("\\/"))
        assertTrue(json.contains("anika.le.department.audit/v1"))
        assertTrue(json.contains("City Police Dept"))
    }

    @Test
    fun incidentEvaluator_flagsFourthFifthFourteenthAndBradyViolations() {
        val sound = LawEnforcementAuditEngine.evaluateIncident(
            LeIncidentEvaluationInput(
                agencyName = "Metro PD",
                incidentRef = "INC-100",
                encounterType = LeEncounterType.TRAFFIC_STOP,
                reasonableSuspicionOrProbableCause = true,
                mirandaWarningGivenWhenCustodial = true,
                bwcActivatedAsRequired = true,
                forceUsed = false,
                severeCrimeAlleged = false,
                immediateSafetyThreat = false,
                activeResistanceOrFlight = false,
                deEscalationAttempted = true,
                medicalAidRenderedIfNeeded = true,
                supervisoryReviewCompleted = true,
                bradyGiglioDisclosureRequired = false,
                bradyGiglioDisclosedToProsecutor = false,
            ),
        )
        assertEquals("CONSTITUTIONALLY_SOUND", sound.verdict)
        assertEquals(0, sound.monellRiskPoints)

        val flagged = LawEnforcementAuditEngine.evaluateIncident(
            LeIncidentEvaluationInput(
                agencyName = "Metro PD",
                incidentRef = "INC-200",
                encounterType = LeEncounterType.CUSTODIAL_ARREST,
                reasonableSuspicionOrProbableCause = false,
                mirandaWarningGivenWhenCustodial = false,
                bwcActivatedAsRequired = false,
                forceUsed = true,
                severeCrimeAlleged = false,
                immediateSafetyThreat = false,
                activeResistanceOrFlight = false,
                deEscalationAttempted = false,
                medicalAidRenderedIfNeeded = false,
                supervisoryReviewCompleted = false,
                bradyGiglioDisclosureRequired = true,
                bradyGiglioDisclosedToProsecutor = false,
            ),
        )
        assertEquals("POTENTIAL_VIOLATION_FLAGGED", flagged.verdict)
        assertEquals(100, flagged.monellRiskPoints)
        assertTrue(flagged.citations.any { it.contains("Graham v. Connor") })
        assertTrue(flagged.citations.any { it.contains("Miranda v. Arizona") })
        assertTrue(flagged.citations.any { it.contains("Brady v. Maryland") })
        assertTrue(flagged.citations.any { it.contains("Giglio v. United States") })
        assertEquals(64, flagged.sha256.length)

        LawEnforcementAuditEngine.saveIncidentPacket(context, flagged)
        assertEquals(1, LawEnforcementAuditEngine.loadIncidentPackets(context).size)
    }

    @Test
    fun metricsEngine_computesRatesDisparityAndAuditTriggers() {
        val triggered = LawEnforcementAuditEngine.analyzeDepartmentMetrics(
            LeDepartmentMetricsInput(
                departmentName = "Test PD",
                swornOfficers = 100,
                annualBudgetUsd = 20_000_000.0,
                totalStops = 10_000,
                totalSearches = 2_500,
                totalArrests = 1_000,
                useOfForceIncidents = 95,
                bwcEligibleEvents = 1_000,
                bwcRecordedEvents = 780,
                citizenComplaints = 50,
                sustainedComplaints = 15,
                civilSettlementPayoutUsd = 400_000.0,
                comparisonGroupStopSharePct = 36.0,
                comparisonGroupPopulationSharePct = 20.0,
            ),
        )
        assertEquals("AUDIT_TRIGGER", triggered.overallStatus)
        assertEquals(9.5, triggered.useOfForcePer100Arrests, 0.01)
        assertEquals(78.0, triggered.bwcCompliancePct, 0.01)
        assertEquals(30.0, triggered.complaintSustainmentPct, 0.01)
        assertEquals(2.0, triggered.payoutShareOfBudgetPct, 0.01)
        assertEquals(1.8, triggered.disparityRatio ?: 0.0, 0.01)
        assertEquals(64, triggered.sha256.length)
    }

    @Test
    fun publicRecordsBuilderAndProbes_generateHashedRequestsAndProbePortals() = runBlocking {
        val req = LawEnforcementAuditEngine.buildPublicRecordsRequest(
            LePublicRecordsRequestInput(
                requesterName = "Alex Auditor",
                agencyName = "Pierce County Sheriff",
                agencyRecordsAddress = "records@example.gov",
                law = PublicRecordsLaw.WASHINGTON_PRA,
                dateRangeLabel = "2026-01-01 to 2026-12-30",
                incidentOrCaseRef = "Annual Audit",
                selectedCategories = setOf(LeRecordCategory.BWC_DASHCAM, LeRecordCategory.SUSTAINED_IA),
                requestFeeWaiverPublicInterest = true,
            ),
        )
        assertEquals(64, req.sha256.length)
        assertTrue(req.requestText.contains("RCW 42.56"))
        assertTrue(req.requestText.contains("5 business days"))
        assertTrue(req.requestText.contains("Body-Worn / Dashcam Footage"))
        assertTrue(req.requestText.contains("FEE WAIVER REQUEST"))

        LawEnforcementAuditEngine.savePublicRecordsRequest(context, req)
        assertEquals(1, LawEnforcementAuditEngine.loadPublicRecordsRequests(context).size)

        val probes = LawEnforcementAuditEngine.runOversightEndpointProbes(FakeOversightTransport(failOne = true))
        assertEquals(3, probes.size)
        assertEquals(2, probes.count { it.ok })
    }

    @Test
    fun lawEnforcementPanel_navigatesAllFiveSubTabsAndPersistsActions() {
        var copiedLabel: String? = null
        lateinit var scrollState: ScrollState

        composeRule.setContent {
            AnikaTheme {
                scrollState = rememberScrollState()
                Column(modifier = Modifier.verticalScroll(scrollState)) {
                    LawEnforcementAuditPanel(
                        onCopyText = { label, _ -> copiedLabel = label },
                        onOpenUrl = {},
                        transport = FakeOversightTransport(),
                    )
                }
            }
        }

        composeRule.onNodeWithTag("le_audit_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("le_export_dossier_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("le-department-audit.json", copiedLabel)
        composeRule.onNodeWithTag("le_status_banner").performScrollTo().assertIsDisplayed()

        composeRule.runOnIdle { runBlocking { scrollState.scrollTo(0) } }
        composeRule.onNodeWithTag("le_sub_incident").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("le_incident_verdict").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("le_incident_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.runOnIdle { runBlocking { scrollState.scrollTo(0) } }
        composeRule.onNodeWithTag("le_sub_metrics").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("le_metrics_status").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("le_metrics_copy_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("le-metrics-report.txt", copiedLabel)

        composeRule.runOnIdle { runBlocking { scrollState.scrollTo(0) } }
        composeRule.onNodeWithTag("le_sub_records").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("le_records_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("le_status_banner").performScrollTo().assertIsDisplayed()

        composeRule.runOnIdle { runBlocking { scrollState.scrollTo(0) } }
        composeRule.onNodeWithTag("le_sub_links").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("le_probe_portals_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("le_status_banner").performScrollTo().assertIsDisplayed()
    }
}
