package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import com.example.ucc.ChildControlEvaluation
import com.example.ucc.ChildControlStatus
import com.example.ucc.ChildLaborPenaltyTier
import com.example.ucc.ChildProtectionComplianceEngine
import com.example.ucc.FederalAwardFilter
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.ChildProtectionComplianceScreen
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
class ChildProtectionComplianceRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeUsaspendingTransport(
        private val forceErrorStatus: Int? = null,
    ) : UccHttpTransport {
        var lastPostBody: String = ""

        override suspend fun get(url: String, headers: Map<String, String>): UccHttpResponse =
            error("GET not expected")

        override suspend fun post(
            url: String,
            body: String,
            contentType: String,
            headers: Map<String, String>,
        ): UccHttpResponse {
            lastPostBody = body
            if (forceErrorStatus != null) {
                return UccHttpResponse(forceErrorStatus, "Service unavailable")
            }
            return UccHttpResponse(
                200,
                """{"results":[
                    {"Award ID":"CONT-1001","Recipient Name":"EXAMPLE SERVICES CORP","Award Amount":1500000.0,"Award Type":"Delivery Order","Awarding Agency":"Department of Defense","Start Date":"2026-01-10"},
                    {"Award ID":"GRNT-2002","Recipient Name":"EXAMPLE SERVICES CORP","Award Amount":250000.0,"Award Type":"Project Grant","Awarding Agency":"Department of Health and Human Services","Start Date":"2026-02-15"}
                ]}""",
            )
        }
    }

    @Test
    fun usaspendingScreeningFlagsFarThresholdAndHandlesErrorsHonestly() = runTest {
        val fake = FakeUsaspendingTransport()
        val result = ChildProtectionComplianceEngine.searchFederalAwards(
            recipientQuery = "EXAMPLE SERVICES",
            filter = FederalAwardFilter.CONTRACTS_AND_GRANTS,
            transport = fake,
        )
        assertTrue(result.success)
        assertEquals(2, result.awards.size)
        assertEquals(1_750_000.0, result.totalAwardAmountUsd, 0.01)
        assertTrue(result.awards[0].triggersFar5222250PlanThreshold)
        assertFalse(result.awards[1].triggersFar5222250PlanThreshold)
        assertTrue(result.awards[1].isGrantAward)
        assertTrue(fake.lastPostBody.contains("EXAMPLE SERVICES"))

        val err = ChildProtectionComplianceEngine.searchFederalAwards(
            recipientQuery = "TEST",
            filter = FederalAwardFilter.CONTRACTS_ONLY,
            transport = FakeUsaspendingTransport(forceErrorStatus = 503),
        )
        assertFalse(err.success)
        assertEquals(503, err.httpStatusCode)
    }

    @Test
    fun flsaPenaltyCalculatorAndReferralPacketAreAccurateAndClean() {
        val std = ChildProtectionComplianceEngine.computeChildLaborPenalty(ChildLaborPenaltyTier.STANDARD, 3, 0.0)
        assertEquals(48_105.0, std.estimatedMaxTotalUsd, 0.01)

        val serious = ChildProtectionComplianceEngine.computeChildLaborPenalty(ChildLaborPenaltyTier.SERIOUS_INJURY_OR_DEATH, 2, 1_000_000.0)
        assertEquals(145_752.0, serious.estimatedMaxTotalUsd, 0.01)
        assertTrue(serious.remediesTriggered.any { it.contains("FAR 52.222-50(e)") })
        assertTrue(serious.remediesTriggered.any { it.contains("FAR 52.222-56") })

        val willful = ChildProtectionComplianceEngine.computeChildLaborPenalty(ChildLaborPenaltyTier.WILLFUL_OR_REPEATED_INJURY, 1, 0.0)
        assertEquals(145_752.0, willful.estimatedMaxTotalUsd, 0.01)

        val packet = ChildProtectionComplianceEngine.exportEnforcementReferralPacket(
            organizationName = "Test Corp",
            awards = emptyList(),
            evaluations = mapOf("cp_far_zero_tol" to ChildControlEvaluation(ChildControlStatus.VIOLATION_FLAG, "Reported incident")),
            penaltyEstimate = serious,
        )
        assertTrue(packet.contains("SHA-256 Digest:"))
        assertTrue(packet.contains("1 flagged / 10 total controls"))
        assertTrue(packet.contains("NCMEC CyberTipline"))
        assertFalse(packet.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun screenRunsAwardSearchSwitchesAllTabsAndNavigatesBack() {
        var backPressed = false
        composeRule.setContent {
            AnikaTheme {
                ChildProtectionComplianceScreen(
                    onNavigateBack = { backPressed = true },
                    transport = FakeUsaspendingTransport(),
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("child_protection_compliance_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("cp_list").performScrollToKey("cp_search_card")
        composeRule.onNodeWithTag("cp_org_input").performTextInput("EXAMPLE")
        composeRule.onNodeWithTag("cp_search_btn").performClick()
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("cp_list").performScrollToKey("award_CONT-1001")
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("cp_award_CONT-1001").assertExists()

        composeRule.onNodeWithTag("cp_list").performScrollToKey("cp_tabs")
        composeRule.onNodeWithTag("cp_tab_controls").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("10-Control Anti-Trafficking & Child Labor Audit").assertExists()

        composeRule.onNodeWithTag("cp_list").performScrollToKey("cp_tabs")
        composeRule.onNodeWithTag("cp_tab_penalties").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cp_list").performScrollToKey("cp_penalty_card")
        composeRule.onNodeWithTag("cp_penalty_output").assertExists()

        composeRule.onNodeWithTag("cp_list").performScrollToKey("cp_tabs")
        composeRule.onNodeWithTag("cp_tab_report").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cp_list").performScrollToKey("ncmec")
        composeRule.onNodeWithTag("cp_report_ncmec").assertExists()

        composeRule.onNodeWithTag("cp_back_btn").performClick()
        assertTrue(backPressed)
    }
}
