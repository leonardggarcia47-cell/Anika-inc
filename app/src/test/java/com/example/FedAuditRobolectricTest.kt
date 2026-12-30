package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ucc.AuditControlStatus
import com.example.ucc.FedAuditEngine
import com.example.ucc.FedAuditPillar
import com.example.ucc.FedMacroAuditInput
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.FedAuditPanel
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FedAuditRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeFredTransport(
        private val response: UccHttpResponse,
    ) : UccHttpTransport {
        override suspend fun post(
            url: String,
            body: String,
            contentType: String,
            headers: Map<String, String>,
        ): UccHttpResponse = error("POST not expected")

        override suspend fun get(url: String, headers: Map<String, String>): UccHttpResponse = response
    }

    @Test
    fun controlsCoverAllThreePillarsWithHttpsSourcesAndNoProhibitedTerms() {
        val controls = FedAuditEngine.standardControls
        assertEquals(12, controls.size)
        assertEquals(3, controls.count { it.pillar == FedAuditPillar.CONSTITUTION })
        assertEquals(5, controls.count { it.pillar == FedAuditPillar.FEDERAL_RESERVE_ACT })
        assertEquals(4, controls.count { it.pillar == FedAuditPillar.CONGRESSIONAL_OVERSIGHT })
        assertTrue(controls.all { it.evidenceSourceUrl.startsWith("https://") })
        assertTrue(
            controls.none {
                it.title.contains("sovereign", ignoreCase = true) ||
                    it.benchmark.contains("sovereign", ignoreCase = true)
            },
        )
    }

    @Test
    fun fredCsvParserHandlesMissingDotsCalculatesRatioAndNeverFakesErrors() = runTest {
        val csv = """
            observation_date,WALCL,WCURCIR,UNRATE,FEDFUNDS
            2026-12-01,6800000.0,2350.0,4.1,4.25
            2026-12-08,6790000.0,2360.0,.,4.25
        """.trimIndent()

        val ok = FedAuditEngine.fetchLiveFredAuditData(
            FakeFredTransport(UccHttpResponse(statusCode = 200, body = csv)),
        )
        assertTrue(ok.success)
        assertEquals(4, ok.observations.size)
        val unrate = ok.observations.first { it.seriesId == "UNRATE" }
        assertEquals("2026-12-01", unrate.dateIso)
        assertEquals(4.1, unrate.value, 0.001)
        assertNotNull(ok.assetsToCurrencyRatioPct)
        // 6790.0 / 2360.0 * 100 = 287.71%
        assertEquals(287.71, ok.assetsToCurrencyRatioPct ?: 0.0, 0.1)

        val fail = FedAuditEngine.fetchLiveFredAuditData(
            FakeFredTransport(UccHttpResponse(statusCode = 502, body = "Bad Gateway")),
        )
        assertFalse(fail.success)
        assertEquals(502, fail.httpStatusCode)
        assertTrue(fail.observations.isEmpty())
    }

    @Test
    fun macroBenchmarksAndScorecardDigestAreAccurateAndDeterministic() {
        val aligned = FedAuditEngine.evaluateMacroBenchmarks(
            FedMacroAuditInput(
                annualInflationPct = "2.1",
                unemploymentPct = "4.0",
                fedTotalAssetsBillions = "6800",
                currencyInCirculationBillions = "2350",
                semiannualHearingsHeld = "2",
                publicAuditReportsPosted = true,
            ),
        )
        assertTrue(aligned.priceStabilityAligned)
        assertTrue(aligned.employmentAligned)
        assertTrue(aligned.assetCoverageSufficient)
        assertTrue(aligned.congressionalTestimonyCompliant)
        assertEquals(5, aligned.checksPassed)

        val misaligned = FedAuditEngine.evaluateMacroBenchmarks(
            FedMacroAuditInput(
                annualInflationPct = "3.8",
                unemploymentPct = "5.5",
                fedTotalAssetsBillions = "1500",
                currencyInCirculationBillions = "2000",
                semiannualHearingsHeld = "1",
                publicAuditReportsPosted = false,
            ),
        )
        assertEquals(0, misaligned.checksPassed)
        assertEquals(75.0, misaligned.assetToCurrencyCoveragePct, 0.01)

        val map = FedAuditEngine.defaultStatusMap() + ("FRA-04" to AuditControlStatus.PASS)
        val sc1 = FedAuditEngine.buildScorecard(map, mapOf("OVS-04" to "Statutory exclusion confirmed."), "Leonard Garcia", "2026-12-29", aligned)
        val sc2 = FedAuditEngine.buildScorecard(map, mapOf("OVS-04" to "Statutory exclusion confirmed."), "Leonard Garcia", "2026-12-29", aligned)
        assertEquals(sc1.digestSha256, sc2.digestSha256)
        assertEquals(64, sc1.digestSha256.length)
        assertEquals(8, sc1.passCount)
        assertEquals(1, sc1.findingCount)
        assertTrue(sc1.reportText.contains("Statutory exclusion confirmed."))
        assertFalse(sc1.reportText.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun auditPanelPullsLiveFredDataAndAppliesToMacroTests() {
        val csv = """
            observation_date,WALCL,WCURCIR,UNRATE,FEDFUNDS
            2026-12-15,6750000.0,2350.0,4.0,4.25
        """.trimIndent()

        composeRule.setContent {
            AnikaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    FedAuditPanel(
                        transport = FakeFredTransport(UccHttpResponse(statusCode = 200, body = csv)),
                    )
                }
            }
        }

        composeRule.onNodeWithTag("fed_audit_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("audit_ctrl_ovs-04").assertExists()

        composeRule.onNodeWithTag("audit_tab_live_data").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_fetch_fred_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_fred_result_card").assertExists()
        composeRule.onNodeWithTag("audit_apply_fred_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_inflation_input").assertExists()
        composeRule.onNodeWithText("287%").assertExists()

        composeRule.onNodeWithTag("audit_tab_report").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_copy_btn").assertExists()
    }
}
