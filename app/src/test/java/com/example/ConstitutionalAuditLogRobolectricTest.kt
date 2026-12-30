package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import com.example.ucc.AuditLogPillar
import com.example.ucc.AuditLogSeverity
import com.example.ucc.ConstitutionalAuditLogEngine
import com.example.ucc.ConstitutionalAuditLogRunner
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.ConstitutionalAuditLogScreen
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConstitutionalAuditLogRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class RoutingFakeTransport(
        private val forceErrorStatus: Int? = null,
    ) : UccHttpTransport {
        override suspend fun post(
            url: String,
            body: String,
            contentType: String,
            headers: Map<String, String>,
        ): UccHttpResponse = error("POST not expected")

        override suspend fun get(url: String, headers: Map<String, String>): UccHttpResponse {
            if (forceErrorStatus != null) {
                return UccHttpResponse(statusCode = forceErrorStatus, body = "Upstream unavailable")
            }
            return when {
                url.contains("debt_to_penny") -> UccHttpResponse(
                    200,
                    """{"data":[{"record_date":"2026-12-28","tot_pub_debt_out_amt":"36200000000000.00","debt_held_public_amt":"28900000000000.00","intragov_hold_amt":"7300000000000.00"}]}""",
                )
                url.contains("operating_cash_balance") -> UccHttpResponse(
                    200,
                    """{"data":[{"record_date":"2026-12-28","account_type":"Treasury General Account","open_today_bal":"710000","close_today_bal":"715000"}]}""",
                )
                url.contains("fredgraph.csv") -> UccHttpResponse(
                    200,
                    "observation_date,WALCL,WCURCIR,UNRATE,FEDFUNDS\n2026-12-15,6750000.0,2350.0,4.0,4.25",
                )
                url.contains("press_monetary.xml") -> UccHttpResponse(
                    200,
                    """<rss><channel><item><title>FOMC Statement</title><pubDate>Wed, 16 Dec 2026 19:00:00 GMT</pubDate><link>https://www.federalreserve.gov/a.htm</link><description>Dual mandate.</description></item></channel></rss>""",
                )
                url.contains("federalregister.gov") -> UccHttpResponse(
                    200,
                    """{"results":[{"title":"Reg J Notice","type":"Proposed Rule","publication_date":"2026-12-10","comments_close_on":"2027-02-10","abstract":"Open comment","html_url":"https://www.federalregister.gov/d/1","comment_url":"https://www.federalregister.gov/d/1#c","docket_ids":["R-1"]}]}""",
                )
                else -> UccHttpResponse(404, "Not found")
            }
        }
    }

    @Test
    fun complianceCycleGeneratesIntactHashChainAndDetectsTampering() = runTest {
        val runner = ConstitutionalAuditLogRunner(RoutingFakeTransport())
        runner.runComplianceCycle()

        val entries = runner.entries.value
        assertEquals(7, entries.size)
        assertTrue(runner.summary.value.chainIntact)
        assertEquals(1, runner.summary.value.totalCyclesRun)

        val chronological = entries.sortedBy { it.sequenceNumber }
        assertTrue(ConstitutionalAuditLogEngine.verifyChainIntegrity(chronological))

        val tampered = chronological.toMutableList().apply {
            this[0] = this[0].copy(measuredValue = "TAMPERED")
        }
        assertFalse(ConstitutionalAuditLogEngine.verifyChainIntegrity(tampered))

        val art1 = ConstitutionalAuditLogEngine.filterEntries(entries, AuditLogPillar.ART_1_SEC_8, AuditLogSeverity.ALL, "")
        assertEquals(3, art1.size)
        val gaps = ConstitutionalAuditLogEngine.filterEntries(entries, AuditLogPillar.ALL, AuditLogSeverity.GAP, "")
        assertEquals(1, gaps.size)
        assertEquals("OVS-714B", gaps.first().checkCode)

        val exported = ConstitutionalAuditLogEngine.exportLogText(entries, runner.summary.value.chainIntact)
        assertTrue(exported.contains("Hash Chain: INTACT"))
        assertFalse(exported.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun httpErrorsAreLoggedHonestlyAsErrorSeverity() = runTest {
        val runner = ConstitutionalAuditLogRunner(RoutingFakeTransport(forceErrorStatus = 503))
        runner.runComplianceCycle()

        val errors = runner.entries.value.filter { it.severity == AuditLogSeverity.ERROR }
        assertEquals(5, errors.size)
        assertTrue(errors.all { it.httpStatusCode == 503 })
        assertTrue(runner.summary.value.chainIntact)
    }

    @Test
    fun screenRunsLiveCycleFiltersClearsAndNavigatesBack() {
        var backPressed = false
        composeRule.setContent {
            AnikaTheme {
                ConstitutionalAuditLogScreen(
                    onNavigateBack = { backPressed = true },
                    transport = RoutingFakeTransport(),
                    autoRunOnOpen = true,
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("constitutional_audit_log_screen").assertIsDisplayed()
        composeRule.onNodeWithText("SHA-256 CHAIN VERIFIED").assertExists()

        composeRule.onNodeWithTag("audit_log_list").performScrollToKey("filters_section")
        composeRule.onNodeWithTag("audit_log_pillar_art_1_sec_8").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_log_list").performScrollToKey("LOG-0003")
        composeRule.onNodeWithTag("audit_log_entry_art1-s8-c18_3").assertExists()

        composeRule.onNodeWithTag("audit_log_list").performScrollToKey("filters_section")
        composeRule.onNodeWithTag("audit_log_pillar_all").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_log_list").performScrollToKey("status_strip")
        composeRule.onNodeWithTag("audit_log_clear_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_log_back_btn").performClick()
        assertTrue(backPressed)
    }
}
