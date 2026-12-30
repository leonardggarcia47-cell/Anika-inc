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
import com.example.ucc.CivicActionEngine
import com.example.ucc.FederalRegisterDocFilter
import com.example.ucc.FoiaAgencyTarget
import com.example.ucc.FoiaRequestInput
import com.example.ucc.PetitionLetterInput
import com.example.ucc.PetitionTopic
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.CivicActionPanel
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
class CivicActionRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeFedRegTransport(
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
    fun foiaPacketCalculatesExactBusinessDayDeadlinesAndDigest() {
        // 2026-12-29 is a Tuesday -> +20 business days = 2027-01-26 (Tuesday), +30 = 2027-02-09 (Tuesday)
        val input = FoiaRequestInput(
            agency = FoiaAgencyTarget.FED_BOARD,
            requesterName = "Leonard Garcia",
            requesterEmail = "citizen@example.com",
            filingDateIso = "2026-12-29",
            requestFeeWaiver = true,
        )
        val packet = CivicActionEngine.buildFoiaPacket(input)
        val repeat = CivicActionEngine.buildFoiaPacket(input)

        assertTrue(packet.validDate)
        assertEquals("2027-01-26", packet.statutoryDue20BusinessDaysIso)
        assertEquals("2027-02-09", packet.extendedDue30BusinessDaysIso)
        assertEquals(packet.digestSha256, repeat.digestSha256)
        assertTrue(packet.letterText.contains("5 U.S.C. § 552"))
        assertTrue(packet.letterText.contains("Fee Waiver Request"))
        assertFalse(packet.letterText.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun petitionPacketIncludesFirstAmendmentAndStatutoryAnchor() {
        val packet = CivicActionEngine.buildPetitionPacket(
            PetitionLetterInput(
                constituentName = "Leonard Garcia",
                constituentCityState = "Seattle, WA 98101",
                topic = PetitionTopic.EMERGENCY_LENDING_13_3,
                personalStatement = "Please prioritize transparent collateral disclosures.",
            ),
        )
        assertTrue(packet.letterText.contains("First Amendment"))
        assertTrue(packet.letterText.contains("12 U.S.C. § 343"))
        assertTrue(packet.letterText.contains("transparent collateral disclosures"))
        assertFalse(packet.letterText.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun federalRegisterClientBuildsExactUrlParsesDocketsAndReportsErrorsHonestly() = runTest {
        val url = CivicActionEngine.buildFederalRegisterUrl(
            FederalRegisterDocFilter.PROPOSED_RULES,
            "Regulation J",
        )
        assertTrue(url.contains("conditions[agencies][]=federal-reserve-system"))
        assertTrue(url.contains("conditions[type][]=PRORULE"))
        assertTrue(url.contains("conditions[term]=Regulation+J"))

        val sampleJson = """
            {"results":[{
              "title":"Collection of Checks and Other Items by Federal Reserve Banks (Reg J)",
              "type":"Proposed Rule",
              "publication_date":"2026-12-10",
              "comments_close_on":"2027-02-10",
              "abstract":"Proposed amendments updating FedNow settlement disclosures.",
              "html_url":"https://www.federalregister.gov/d/2026-12345",
              "comment_url":"https://www.federalregister.gov/d/2026-12345#open-comment",
              "docket_ids":["R-1899"]
            }]}
        """.trimIndent()

        val ok = CivicActionEngine.fetchFederalRegisterDocuments(
            FederalRegisterDocFilter.PROPOSED_RULES,
            "Reg J",
            FakeFedRegTransport(UccHttpResponse(statusCode = 200, body = sampleJson)),
        )
        assertTrue(ok.success)
        assertEquals(1, ok.documents.size)
        assertEquals("2027-02-10", ok.documents.first().commentsCloseOn)
        assertEquals("R-1899", ok.documents.first().docketIds)

        val fail = CivicActionEngine.fetchFederalRegisterDocuments(
            FederalRegisterDocFilter.ALL,
            "",
            FakeFedRegTransport(UccHttpResponse(statusCode = 500, body = "Server Error")),
        )
        assertFalse(fail.success)
        assertEquals(500, fail.httpStatusCode)
        assertTrue(fail.documents.isEmpty())
    }

    @Test
    fun allDirectPortalsUseHttpsAndAvoidProhibitedLanguage() {
        val portals = CivicActionEngine.directPortals
        assertEquals(7, portals.size)
        assertTrue(portals.all { it.url.startsWith("https://") })
        assertTrue(portals.none { it.name.contains("sovereign", ignoreCase = true) || it.description.contains("sovereign", ignoreCase = true) })
    }

    @Test
    fun civicActionPanelSwitchesTabsAndDisplaysLiveDockets() {
        val sampleJson = """
            {"results":[{
              "title":"Reg J Proposed Update",
              "type":"Proposed Rule",
              "publication_date":"2026-12-10",
              "comments_close_on":"2027-02-10",
              "abstract":"Public comment window open.",
              "html_url":"https://www.federalregister.gov/d/2026-12345",
              "comment_url":"https://www.federalregister.gov/d/2026-12345#open-comment",
              "docket_ids":["R-1899"]
            }]}
        """.trimIndent()

        composeRule.setContent {
            AnikaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    CivicActionPanel(
                        transport = FakeFedRegTransport(UccHttpResponse(statusCode = 200, body = sampleJson)),
                    )
                }
            }
        }

        composeRule.onNodeWithTag("civic_action_panel").assertIsDisplayed()
        composeRule.onNodeWithText("2027-01-26").assertExists()

        composeRule.onNodeWithTag("civic_tab_petition").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("petition_find_rep_btn").assertExists()

        composeRule.onNodeWithTag("civic_tab_comment").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fedreg_fetch_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fedreg_result_card").assertExists()
        composeRule.onNodeWithText("Reg J Proposed Update").assertExists()

        composeRule.onNodeWithTag("civic_tab_portals").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("civic_portal_fed_oig_hotline").assertExists()
    }
}
