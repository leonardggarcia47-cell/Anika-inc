package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.androidtools.AndroidDocumentExportHelper
import com.example.androidtools.OfficialAndroidSuiteEngine
import com.example.legalai.CitationVerificationStatus
import com.example.legalai.CourtFilingSkillsEngine
import com.example.legalai.DeadlineRulePreset
import com.example.legalai.FilingPacketType
import com.example.legalai.PiiSeverity
import com.example.permissionsbridge.AiGrantStatus
import com.example.permissionsbridge.AiWritePermissionInput
import com.example.permissionsbridge.AiWritePermissionsEngine
import com.example.permissionsbridge.AiWriteScope
import com.example.ui.components.AnikaPermissionsOccPlayContractsSection
import com.example.ui.components.LawyerFilingAndCaseLawAiSection
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CourtFilingSkillsAndAiWritePermissionsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @org.junit.Before
    fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        ctx.getSharedPreferences("anika_ai_write_permissions_v1", android.content.Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun federalDeadlineCalculator_rollsOverMemorialDay2026AndComputesFoia() {
        val holidays2026 = CourtFilingSkillsEngine.federalHolidaysForYear(2026)
        assertEquals(11, holidays2026.size)
        assertTrue(holidays2026.containsKey("2026-07-03")) // July 4 Saturday observed Friday
        assertTrue(holidays2026.containsKey("2026-05-25")) // Memorial Day

        // 2026-05-04 + 21 calendar days = 2026-05-25 (Memorial Day) -> rolls to 2026-05-26
        val answerDeadline = CourtFilingSkillsEngine.computeFederalDeadline(
            triggerDateIso = "2026-05-04",
            preset = DeadlineRulePreset.CIVIL_ANSWER,
        ).getOrThrow()
        assertEquals("2026-05-25", answerDeadline.rawTargetDateIso)
        assertEquals("2026-05-26", answerDeadline.finalDueDateIso)
        assertEquals(1, answerDeadline.rolledForwardDays)

        // FOIA 20 business days skips weekends & holidays
        val foiaDeadline = CourtFilingSkillsEngine.computeFederalDeadline(
            triggerDateIso = "2026-05-01",
            preset = DeadlineRulePreset.FOIA_RESPONSE,
        ).getOrThrow()
        assertTrue(foiaDeadline.finalDueDateIso > "2026-05-29")
    }

    @Test
    fun piiRedactionAndCitationVerifier_detectAndMaskProperly() {
        val sample = "SSN: 123-45-6789, EIN 12-3456789, DOB: 04/12/1988, Acct 4111111111111234, test@example.org, 555-234-5678. " +
            "Citing Graham v. Connor, 490 U.S. 386, Fake v. State, 999 U.S. 123, 42 U.S.C. § 1983, and FRCP Rule 8."

        val report = CourtFilingSkillsEngine.scanAndRedactPii(sample)
        assertEquals(PiiSeverity.HIGH_RISK, report.severity)
        assertTrue(report.redactedText.contains("XXX-XX-6789"))
        assertTrue(report.redactedText.contains("XX-XXX6789"))
        assertTrue(report.redactedText.contains("DOB: 1988"))
        assertTrue(report.redactedText.contains("****1234"))
        assertTrue(report.redactedText.contains("[REDACTED-EMAIL]"))
        assertTrue(report.redactedText.contains("[REDACTED-PHONE]"))
        assertFalse(report.redactedText.contains("123-45-6789"))

        val cites = CourtFilingSkillsEngine.verifyCitationsInText(sample)
        assertTrue(cites.any { it.citationText == "490 U.S. 386" && it.status == CitationVerificationStatus.VERIFIED_BUILTIN })
        assertTrue(cites.any { it.citationText == "999 U.S. 123" && it.status == CitationVerificationStatus.UNVERIFIED_EXTERNAL })
        assertTrue(cites.any { it.citationText.contains("42 U.S.C.") && it.status == CitationVerificationStatus.FORMAT_VALID_STATUTE_RULE })
        assertTrue(cites.any { it.citationText.contains("FRCP Rule 8") && it.status == CitationVerificationStatus.FORMAT_VALID_STATUTE_RULE })
    }

    @Test
    fun aiWritePermissionsEngine_enforcesGateChainsAndRevocation() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()

        val blockedInitially = AiWritePermissionsEngine.checkAiWriteGate(context, AiWriteScope.STRUCTURED_FILING_REVIEW)
        assertFalse(blockedInitially.allowed)

        val (grant, all) = AiWritePermissionsEngine.createAiWritePermission(
            context = context,
            input = AiWritePermissionInput(
                authorizedUserOrRole = "Lead Litigation Counsel",
                matterId = "CIV-2026-001",
                scopes = setOf(AiWriteScope.STRUCTURED_FILING_REVIEW, AiWriteScope.DRAFT_FILING_OUTLINE),
                autoRedactPiiBeforeAi = true,
                humanAttorneyReviewRequired = true,
                noAutoCourtFilingLock = true,
                zeroUnverifiedCitationCheck = true,
                clientConsentAcknowledged = true,
                modelRetentionNoticeRead = true,
            ),
        )
        assertTrue(grant.abaCompliant)
        assertEquals(1, all.size)
        assertTrue(AiWritePermissionsEngine.verifyAiPermissionsChain(context).isIntact)

        val allowed = AiWritePermissionsEngine.checkAiWriteGate(context, AiWriteScope.STRUCTURED_FILING_REVIEW)
        assertTrue(allowed.allowed)
        assertTrue(allowed.requiresRedaction)

        val afterRevoke = AiWritePermissionsEngine.revokeAiWritePermission(context, grant.grantId)
        assertEquals(AiGrantStatus.REVOKED, afterRevoke.first().status)
        assertTrue(AiWritePermissionsEngine.verifyAiPermissionsChain(context).isIntact)
        assertFalse(AiWritePermissionsEngine.checkAiWriteGate(context, AiWriteScope.STRUCTURED_FILING_REVIEW).allowed)
    }

    @Test
    fun officialAndroidSuiteAndPdfExport_includeSixLedgersAndValidPdfHeader() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val audit = OfficialAndroidSuiteEngine.runFullSuiteAudit(context)

        assertEquals(23, audit.ledgers.size)
        assertTrue(audit.ledgers.any { it.ledgerId == "ai_write_permissions" })
        assertTrue(audit.ledgers.any { it.ledgerId == "evidence_custody" })
        assertTrue(audit.ledgers.any { it.ledgerId == "sheriff_oversight_md" })
        assertTrue(audit.ledgers.any { it.ledgerId == "base_ip_contracts" })
        assertTrue(audit.ledgers.any { it.ledgerId == "bank_write_permissions" })
        assertTrue(audit.ledgers.any { it.ledgerId == "bank_money_moves" })
        assertTrue(audit.ledgers.any { it.ledgerId == "royalty_profit_exports" })
        assertTrue(audit.allChainsIntact)
        assertEquals(8, OfficialAndroidSuiteEngine.officialAndroidDocs.size)
        assertEquals(10, FilingPacketType.entries.size)

        val pdfBytes = AndroidDocumentExportHelper.renderTextToPdfBytes(
            title = "ANIKA Audit Test",
            bodyText = audit.exportJson,
            footerHash = audit.reportSha256,
        )
        assertTrue(pdfBytes.size > 200)
        val header = String(pdfBytes.copyOfRange(0, 5), Charsets.US_ASCII)
        assertEquals("%PDF-", header)
    }

    @Test
    fun legalAiFilingSkillsTab_andAiWritePermsTab_renderAndInteract() {
        composeRule.setContent {
            AnikaTheme {
                LawyerFilingAndCaseLawAiSection(onCopyText = { _, _ -> })
            }
        }
        composeRule.onNodeWithTag("tab_lai_skills").performClick()
        composeRule.onNodeWithTag("lawyer_ai_filing_section")
            .assertIsDisplayed()
            .performScrollToNode(hasTestTag("btn_cfs_calc_deadline"))
        composeRule.onNodeWithTag("btn_cfs_calc_deadline").performClick()
        composeRule.onNodeWithTag("lawyer_ai_filing_section")
            .performScrollToNode(hasTestTag("card_cfs_deadline_result"))
        composeRule.onNodeWithTag("card_cfs_deadline_result").assertIsDisplayed()
    }

    @Test
    fun permissionsSection_aiWritePermsTabCreatesGrant() {
        composeRule.setContent {
            AnikaTheme {
                AnikaPermissionsOccPlayContractsSection(onCopyText = { _, _ -> })
            }
        }
        composeRule.onNodeWithTag("tab_pop_ai_write").performClick()
        composeRule.onNodeWithTag("pop_bridge_section")
            .assertIsDisplayed()
            .performScrollToNode(hasTestTag("btn_ai_grant_create"))
        composeRule.onNodeWithTag("btn_ai_grant_create").performClick()
        composeRule.waitForIdle()
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertEquals(1, AiWritePermissionsEngine.loadGrants(ctx).size)
        assertTrue(AiWritePermissionsEngine.verifyAiPermissionsChain(ctx).isIntact)
        assertTrue(AiWritePermissionsEngine.checkAiWriteGate(ctx, AiWriteScope.STRUCTURED_FILING_REVIEW).allowed)
    }
}
