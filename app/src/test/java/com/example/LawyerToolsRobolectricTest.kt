package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ucc.CivicOversightPlatformEngine
import com.example.ucc.LawyerToolsAndConnectionsEngine
import com.example.ucc.LegalDocumentTemplate
import com.example.ucc.LegalRuleDeadlineType
import com.example.ucc.OfficialLegalCategory
import com.example.ucc.OfficialSiteAndConnectionHubEngine
import com.example.ucc.PlatformSearchDomain
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.LawyerToolsScreen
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
class LawyerToolsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeLegalTransport(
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
                return UccHttpResponse(forceErrorStatus, "Upstream unavailable")
            }
            return when {
                url.contains("courtlistener.com/api/rest/v4/search") -> UccHttpResponse(
                    200,
                    """
                    {
                      "results": [
                        {
                          "cluster_id": "998123",
                          "caseName": "Maine Community Health Options v. United States",
                          "court": "scotus",
                          "dateFiled": "2020-04-27",
                          "citation": ["590 U.S. 296"],
                          "docketNumber": "18-1023",
                          "snippet": "The Appropriations Clause and statutory payment obligations...",
                          "absolute_url": "/opinion/4748112/maine-community-health/"
                        }
                      ]
                    }
                    """.trimIndent(),
                )
                url.contains("courtlistener.com/api/rest/v4/courts") -> UccHttpResponse(
                    200,
                    """{"count":412,"results":[{"id":"scotus"}]}""",
                )
                url.contains("ecfr.gov/api/search") -> UccHttpResponse(
                    200,
                    """
                    {
                      "results": [
                        {
                          "headings": {"section": "Responsibility and Fair Dealing"},
                          "hierarchy": {"title": "48", "part": "9", "section": "9.104-1"}
                        }
                      ]
                    }
                    """.trimIndent(),
                )
                url.contains("ecfr.gov/api/versioner") -> UccHttpResponse(
                    200,
                    """{"titles":[{"number":12,"name":"Banks and Banking"}]}""",
                )
                url.contains("federalregister.gov/api/v1/documents") -> UccHttpResponse(
                    200,
                    """
                    {
                      "results": [
                        {
                          "document_number": "2026-21004",
                          "title": "FOIA Electronic Filing Rule Update",
                          "type": "Rule",
                          "publication_date": "2026-12-20",
                          "html_url": "https://www.federalregister.gov/d/2026-21004",
                          "agencies": [{"name": "Department of Justice"}]
                        }
                      ]
                    }
                    """.trimIndent(),
                )
                else -> UccHttpResponse(404, "Not found")
            }
        }
    }

    @Test
    fun parsersAndLiveSearchCoverCourtListenerEcfrFedRegAndProbes() = runTest {
        val okTransport = FakeLegalTransport()

        val clSnap = LawyerToolsAndConnectionsEngine.searchCourtListenerOpinions(okTransport, "appropriations")
        assertTrue(clSnap.success)
        assertEquals(1, clSnap.caseHits.size)
        assertEquals("590 U.S. 296", clSnap.caseHits[0].citation)
        assertTrue(clSnap.caseHits[0].url.startsWith("https://www.courtlistener.com/opinion/"))

        val ecfrSnap = LawyerToolsAndConnectionsEngine.searchEcfrRegulations(okTransport, "procurement")
        assertTrue(ecfrSnap.success)
        assertEquals(1, ecfrSnap.ecfrHits.size)
        assertTrue(ecfrSnap.ecfrHits[0].sectionLabel.contains("48 CFR"))

        val frSnap = LawyerToolsAndConnectionsEngine.searchFederalRegister(okTransport, "FOIA")
        assertTrue(frSnap.success)
        assertEquals(1, frSnap.fedRegHits.size)
        assertEquals("Department of Justice", frSnap.fedRegHits[0].agencies)

        val probes = LawyerToolsAndConnectionsEngine.probeOfficialConnections(okTransport)
        assertEquals(3, probes.size)
        assertTrue(probes.all { it.healthy && it.httpStatusCode == 200 })

        val errProbes = LawyerToolsAndConnectionsEngine.probeOfficialConnections(FakeLegalTransport(forceErrorStatus = 503))
        assertEquals(3, errProbes.size)
        assertTrue(errProbes.all { !it.healthy && it.httpStatusCode == 503 })
    }

    @Test
    fun deadlineCalculatorConflictCheckAndDrafterPersistDeterministically() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 2026-12-30 (Wed) + 21 days = 2027-01-20 (Wed); +3 FRCP 6(d) days = 2027-01-23 (Sat) -> rolls to 2027-01-25 (Mon)
        val dlMail = LawyerToolsAndConnectionsEngine.computeCourtDeadline(
            matterTitle = "Acme Answer",
            ruleType = LegalRuleDeadlineType.FRCP_12_ANSWER,
            triggerDateIso = "2026-12-30",
            addFrcp6dMailDays = true,
        )
        assertEquals(3, dlMail.appliedMailDays)
        assertTrue(dlMail.rolledWeekendNotice)
        assertEquals("2027-01-25", dlMail.dueDate)

        // FRCP 59(e) is non-extendable by mail even if checkbox passed
        val dl59 = LawyerToolsAndConnectionsEngine.computeCourtDeadline(
            matterTitle = "Rule 59 Motion",
            ruleType = LegalRuleDeadlineType.FRCP_59_ALTER,
            triggerDateIso = "2026-12-01",
            addFrcp6dMailDays = true,
        )
        assertEquals(0, dl59.appliedMailDays)
        assertEquals("2026-12-29", dl59.dueDate)

        // FOIA 20 business days from 2026-12-01 (Tue): 4 full weeks = 28 calendar days -> 2026-12-29 (Tue)
        val dlFoia = LawyerToolsAndConnectionsEngine.computeCourtDeadline(
            matterTitle = "Treasury FOIA",
            ruleType = LegalRuleDeadlineType.FOIA_RESPONSE,
            triggerDateIso = "2026-12-01",
        )
        assertEquals("2026-12-29", dlFoia.dueDate)

        val savedDls = LawyerToolsAndConnectionsEngine.saveDeadline(context, dlMail)
        assertTrue(savedDls.any { it.id == dlMail.id })
        assertTrue(LawyerToolsAndConnectionsEngine.loadDeadlines(context).any { it.id == dlMail.id })

        val matters = LawyerToolsAndConnectionsEngine.addConflictMatter(
            context = context,
            matterName = "Anika v. Pacific Clearing",
            clientName = "Anika Incorporated",
            adversePartiesRaw = "Pacific Clearing Corp, Apex Holdings",
            opposingCounsel = "Morgan & Vance LLP",
        )
        val hitReport = LawyerToolsAndConnectionsEngine.runConflictScreen("Pacific Clearing", matters)
        assertEquals("CONFLICT_ALERT_REVIEW_REQUIRED", hitReport.status)
        assertTrue(hitReport.matchedMatters.any { it.contains("Anika v. Pacific Clearing") })
        assertEquals(64, hitReport.sha256Digest.length)

        val clearReport = LawyerToolsAndConnectionsEngine.runConflictScreen("Unrelated Third Party", matters)
        assertEquals("CLEARED_NO_MATCH", clearReport.status)
        assertTrue(clearReport.matchedMatters.isEmpty())

        val doc = LawyerToolsAndConnectionsEngine.draftLegalInstrument(
            template = LegalDocumentTemplate.LITIGATION_HOLD,
            captionOrSubject = "Preservation Notice — Records Audit",
            recipientOrCourt = "Records Custodian",
            factsAndRelief = "Preserve all Q4 obligation ledgers.",
        )
        assertEquals(64, doc.sha256Digest.length)
        assertTrue(doc.bodyText.contains("FRCP 37(e)"))
        LawyerToolsAndConnectionsEngine.saveDraft(context, doc)
        assertTrue(LawyerToolsAndConnectionsEngine.loadDrafts(context).any { it.id == doc.id })
    }

    @Test
    fun officialConnectionsIntegrateIntoPlatformAndHub() {
        assertTrue(LawyerToolsAndConnectionsEngine.officialConnections.size >= 14)
        val waBar = LawyerToolsAndConnectionsEngine.filterConnections(OfficialLegalCategory.STATE_WA_BAR, "wsba")
        assertEquals(1, waBar.size)

        assertTrue(OfficialSiteAndConnectionHubEngine.masterChannels.any { it.id == "api_courtlistener_courts" })
        assertTrue(CivicOversightPlatformEngine.platformModules.any { it.route == "lawyer_tools_connections" })
        val hits = CivicOversightPlatformEngine.searchAll(PlatformSearchDomain.CHANNELS_APIS, "CourtListener")
        assertTrue(hits.isNotEmpty())
    }

    @Test
    fun screenRunsResearchProbesDeadlinesConflictsDrafterAndNavigatesBack() {
        var backCalled = false
        composeRule.setContent {
            AnikaTheme {
                LawyerToolsScreen(
                    onNavigateBack = { backCalled = true },
                    transport = FakeLegalTransport(),
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lawyer_tools_screen").assertIsDisplayed()

        // Tab 1: Case Law research
        composeRule.onNodeWithTag("law_search_cases_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_research_summary").assertExists()

        // Tab 2: Official Connections & live diagnostic probes
        composeRule.onNodeWithTag("law_list").performScrollToKey("law_tabs")
        composeRule.onNodeWithTag("law_tab_connections").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_probe_connections_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_probe_results").assertExists()
        composeRule.onNodeWithTag("law_conn_conn_courtlistener").assertExists()

        // Tab 3: Deadlines
        composeRule.onNodeWithTag("law_list").performScrollToKey("law_tabs")
        composeRule.onNodeWithTag("law_tab_deadlines").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_dl_compute_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_status_banner").assertExists()

        // Tab 4: Conflicts
        composeRule.onNodeWithTag("law_list").performScrollToKey("law_tabs")
        composeRule.onNodeWithTag("law_tab_conflicts").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_conflict_add_toggle_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("law_matter_name_input").performScrollTo().performTextInput("Test Suit")
        composeRule.onNodeWithTag("law_matter_adverse_input").performScrollTo().performTextInput("Adverse Corp")
        composeRule.onNodeWithTag("law_matter_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_conflict_query_input").performScrollTo().performTextInput("Adverse Corp")
        composeRule.onNodeWithTag("law_conflict_screen_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_conflict_report").assertExists()

        // Tab 5: Filing Drafter
        composeRule.onNodeWithTag("law_list").performScrollToKey("law_tabs")
        composeRule.onNodeWithTag("law_tab_drafter").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_draft_generate_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_draft_preview").assertExists()

        // Back button
        composeRule.onNodeWithTag("law_back_btn").performClick()
        assertTrue(backCalled)
    }
}
