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
import com.example.ucc.AnikaSkillDomain
import com.example.ucc.AnikaUniversalSkillsEngine
import com.example.ucc.CivicOversightPlatformEngine
import com.example.ucc.LegalAutomationToolsEngine
import com.example.ucc.PlatformSearchDomain
import com.example.ucc.PrivilegeBasis
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ucc.UtbmsTaskCode
import com.example.ui.screens.LawyerToolsScreen
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LegalAutomationAndSkillsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeCitationLookupTransport : UccHttpTransport {
        override suspend fun post(
            url: String,
            body: String,
            contentType: String,
            headers: Map<String, String>,
        ): UccHttpResponse {
            return if (url.contains("citation-lookup")) {
                UccHttpResponse(
                    200,
                    """
                    [
                      {
                        "citation": "590 U.S. 296",
                        "status": 200,
                        "clusters": [
                          {
                            "case_name": "Maine Community Health Options v. United States",
                            "absolute_url": "/opinion/4748112/maine-community-health/"
                          }
                        ]
                      }
                    ]
                    """.trimIndent(),
                )
            } else {
                UccHttpResponse(404, "Not found")
            }
        }

        override suspend fun get(url: String, headers: Map<String, String>): UccHttpResponse =
            UccHttpResponse(200, "{}")
    }

    @Test
    fun citationExtractorAndCourtListenerVerifierWork() = runTest {
        val sample = "See 590 U.S. 296, 5 U.S.C. § 552, 48 C.F.R. § 9.104-1, RCW 42.56.520, and FRCP Rule 37(e)."
        val local = LegalAutomationToolsEngine.extractCitationsLocal(sample)
        assertTrue(local.any { it.rawText == "590 U.S. 296" && it.type == "CASE_REPORTER" })
        assertTrue(local.any { it.type == "U_S_CODE" })
        assertTrue(local.any { it.type == "CFR_REGULATION" })
        assertTrue(local.any { it.type == "WA_RCW" })
        assertTrue(local.any { it.type == "FEDERAL_RULE" })

        val verified = LegalAutomationToolsEngine.verifyCitationsWithCourtListener(FakeCitationLookupTransport(), sample)
        assertTrue(verified.liveVerified)
        val scotus = verified.citations.first { it.rawText == "590 U.S. 296" }
        assertEquals("VERIFIED_COURTLISTENER", scotus.verifiedStatus)
        assertTrue(scotus.caseName?.contains("Maine Community Health") == true)
        assertEquals(64, verified.sha256Digest.length)
    }

    @Test
    fun redactorCascadePrivilegeLogLedesAndPlaybooksWorkDeterministically() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val raw = "SSN 123-45-6789, EIN 12-3456789, DOB 04/12/1988, acct 123456789012, email a@b.com, tel 206-555-0199."
        val red = LegalAutomationToolsEngine.redactPiiFrcp52(raw)
        assertEquals(6, red.totalRedactions)
        assertTrue(red.redactedText.contains("[REDACTED:SSN]"))
        assertTrue(red.redactedText.contains("[REDACTED:EIN]"))
        assertTrue(red.redactedText.contains("[REDACTED:DOB]"))
        assertTrue(red.redactedText.contains("[REDACTED:ACCT]"))
        assertTrue(red.redactedText.contains("[REDACTED:EMAIL]"))
        assertTrue(red.redactedText.contains("[REDACTED:PHONE]"))
        assertNotEquals(red.originalSha256, red.redactedSha256)

        val cascade = LegalAutomationToolsEngine.generateLitigationCascade("Anika v. Test", "2026-12-30", isUsParty = false)
        assertEquals(10, cascade.milestones.size)
        assertTrue(cascade.icsCalendarContent.contains("BEGIN:VCALENDAR"))
        assertTrue(cascade.icsCalendarContent.contains("END:VCALENDAR"))
        val usCascade = LegalAutomationToolsEngine.generateLitigationCascade("Anika v. Agency", "2026-12-30", isUsParty = true)
        assertTrue(usCascade.milestones.any { it.code == "ANS" && it.citation == "FRCP 12(a)(2)" })

        assertNotNull(LegalAutomationToolsEngine.flagPrivilegeDeficiency("legal advice only"))
        assertNull(LegalAutomationToolsEngine.flagPrivilegeDeficiency("Confidential legal opinion analyzing Art. I § 9 appropriation compliance."))
        val privList = LegalAutomationToolsEngine.addPrivilegeEntry(
            context = context,
            docDate = "2026-12-30",
            author = "GC",
            recipients = "Board",
            docType = "Email",
            basis = PrivilegeBasis.ATTORNEY_CLIENT,
            description = "Confidential legal memo regarding FOIA administrative appeal strategy.",
        )
        assertTrue(privList.first().batesBegin.startsWith("ANIKA-"))
        val (csv, csvHash) = LegalAutomationToolsEngine.exportPrivilegeLogCsv(privList)
        assertTrue(csv.contains("BATES_BEGIN"))
        assertEquals(64, csvHash.length)

        val ledes = LegalAutomationToolsEngine.addLedesEntry(
            context = context,
            clientId = "ANIKA-001",
            matterId = "MAT-1",
            timekeeperId = "TK-01",
            taskCode = UtbmsTaskCode.L310,
            hours = 2.0,
            rateUsd = 400.0,
            description = "Drafted FRCP 34 requests",
        )
        val (ledesTxt, ledesHash) = LegalAutomationToolsEngine.exportLedes1998B(ledes)
        assertTrue(ledesTxt.startsWith("LEDES1998B[]"))
        assertTrue(ledesTxt.contains("|L310|"))
        assertTrue(ledesTxt.contains("800.00"))
        assertEquals(64, ledesHash.length)

        val pb = LegalAutomationToolsEngine.playbooks.first { it.id == "pb_new_suit_intake" }
        val receipt = LegalAutomationToolsEngine.executePlaybook(context, pb, "Anika Intake Test", "Preserve Q4 ledgers.", "2026-12-30")
        assertEquals(4, receipt.stepOutputs.size)
        assertTrue(LegalAutomationToolsEngine.loadPlaybookReceipts(context).any { it.receiptId == receipt.receiptId })
    }

    @Test
    fun universalSkillsRegistryCoversAllDomainsAndExecutes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val builtIns = AnikaUniversalSkillsEngine.builtInSkills
        assertEquals(26, builtIns.size)
        AnikaSkillDomain.entries.filter { it != AnikaSkillDomain.ALL }.forEach { dom ->
            assertTrue("Domain $dom missing skills", builtIns.any { it.domain == dom })
        }

        val splitRes = AnikaUniversalSkillsEngine.executeSkill(context, builtIns.first { it.id == "sk_doc_split_sheet" }, "50,30,20")
        assertEquals("OK", splitRes.status)
        val gateRes = AnikaUniversalSkillsEngine.executeSkill(context, builtIns.first { it.id == "sk_fin_settlement_gate" }, "WIRE")
        assertEquals("HOLD_FOR_HUMAN_APPROVAL", gateRes.status)
        val ratioRes = AnikaUniversalSkillsEngine.executeSkill(context, builtIns.first { it.id == "sk_fin_reserve_ratio" }, "1000 / 1000")
        assertEquals("SOLVENT_VERIFIED", ratioRes.status)
        val isrcRes = AnikaUniversalSkillsEngine.executeSkill(context, builtIns.first { it.id == "sk_aud_isrc_check" }, "US-ANK-26-00001")
        assertEquals("OK", isrcRes.status)
        val adRes = AnikaUniversalSkillsEngine.executeSkill(context, builtIns.first { it.id == "sk_ops_ftc_disclosure" }, "Sponsored post #ad")
        assertEquals("OK", adRes.status)

        val updated = AnikaUniversalSkillsEngine.createCustomSkill(
            context = context,
            name = "WA Appellate Brief Checklist",
            domain = AnikaSkillDomain.LEGAL_AUTOMATION,
            description = "Verifies RAP 10.3 sections and word count.",
            citation = "WA RAP 10.3",
        )
        assertEquals(27, updated.size)

        val (json, hash) = AnikaUniversalSkillsEngine.exportCatalogJson(context)
        assertTrue(json.contains("WA Appellate Brief Checklist"))
        assertEquals(64, hash.length)

        val searchHits = CivicOversightPlatformEngine.searchAll(PlatformSearchDomain.CHANNELS_APIS, "LEDES")
        assertTrue(searchHits.isNotEmpty())
    }

    @Test
    fun lawyerToolsScreenRendersAutomationAndAllSkillsTabs() {
        var openedRoute: String? = null
        composeRule.setContent {
            AnikaTheme {
                LawyerToolsScreen(
                    onNavigateBack = {},
                    transport = FakeCitationLookupTransport(),
                    onOpenRoute = { openedRoute = it },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("lawyer_tools_screen").assertIsDisplayed()

        // Switch to Automation tab and run a Playbook + Citation Verifier + PII Redactor
        composeRule.onNodeWithTag("law_tab_automation").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_pb_run_pb_new_suit_intake").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_list").performScrollToKey("law_banner")
        composeRule.onNodeWithTag("law_status_banner").assertExists()

        composeRule.onNodeWithTag("law_auto_citations").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_cite_verify_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_cite_report").assertExists()

        composeRule.onNodeWithTag("law_auto_redactor").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_redact_run_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("law_redact_result").assertExists()

        // Switch to All Skills tab and create + run a skill
        composeRule.onNodeWithTag("law_list").performScrollToKey("law_tabs")
        composeRule.onNodeWithTag("law_tab_skills").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skills_header_card").assertExists()
        composeRule.onNodeWithTag("skills_create_toggle_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("skills_new_name_input").performScrollTo().performTextInput("Custom Discovery QC")
        composeRule.onNodeWithTag("skills_new_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skill_run_sk_law_cite_verify").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("skills_last_receipt").assertExists()
        assertNull(openedRoute)
    }
}
