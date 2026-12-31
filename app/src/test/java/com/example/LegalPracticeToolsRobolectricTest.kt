package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.legalai.ConflictSeverity
import com.example.legalai.EvidenceMediaType
import com.example.legalai.FilingPacketInput
import com.example.legalai.FilingPacketType
import com.example.legalai.LawyerFilingAndCaseLawAiEngine
import com.example.legalai.LegalPracticeToolsEngine
import com.example.legalai.LegalTimeCategory
import com.example.ui.components.LawyerFilingAndCaseLawAiSection
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LegalPracticeToolsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        listOf(
            "anika_legal_practice_tools_v1",
            "anika_legal_ai_filing_v1",
            "anika_permissions_occ_play_v1",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun conflictScreener_normalizesCorporateSuffixesAndDetectsMatch() {
        LawyerFilingAndCaseLawAiEngine.createFilingPacket(
            context = context,
            input = FilingPacketInput(
                packetType = FilingPacketType.CIVIL_RIGHTS_1983_COMPLAINT,
                courtName = "U.S. District Court",
                caseNumber = "2:26-CV-101",
                plaintiffOrMovant = "Jane Doe",
                defendantOrRespondent = "Metro Security Corp.",
                filingTitle = "Draft § 1983 Complaint",
                factualSummary = "Incident summary",
                reliefRequested = "Damages",
                citedAuthorities = "42 U.S.C. § 1983",
                attorneyOrFilerName = "Counsel",
            ),
        )

        val direct = LegalPracticeToolsEngine.runConflictCheck(context, "Metro Security LLC")
        assertEquals(ConflictSeverity.DIRECT_MATCH, direct.severity)
        assertTrue(direct.matches.any { it.matchedText.contains("Metro Security") })

        val clear = LegalPracticeToolsEngine.runConflictCheck(context, "Unrelated Holdings")
        assertEquals(ConflictSeverity.CLEAR, clear.severity)
    }

    @Test
    fun evidenceChain_chronology_andTimeLogWorkCorrectly() {
        val fileHash = LegalPracticeToolsEngine.sha256OfBytes("bodycam-transcript".toByteArray())
        val (evd, _) = LegalPracticeToolsEngine.addEvidenceRecord(
            context = context,
            itemLabel = "Bodycam Transcript PDF",
            caseNumber = "2:26-CV-101",
            mediaType = EvidenceMediaType.ELECTRONIC_FILE,
            custodian = "Evidence Clerk",
            collectedLocation = "Records Intake",
            fileSha256 = fileHash,
            sealNumber = "SEAL-402",
            custodyNotes = "Verified SHA-256 on intake",
        )
        assertEquals(fileHash, evd.fileSha256)
        assertTrue(LegalPracticeToolsEngine.verifyEvidenceChain(context).isIntact)

        LegalPracticeToolsEngine.addChronologyEvent(context, "2026-03-10", "Witness B", "Later event", "EXH-B")
        val sorted = LegalPracticeToolsEngine.addChronologyEvent(context, "2026-01-05", "Witness A", "Earlier event", "EXH-A")
        assertEquals("2026-01-05", sorted.first().eventDateIso)
        assertEquals("2026-03-10", sorted.last().eventDateIso)

        LegalPracticeToolsEngine.addTimeEntry(context, "MAT-1", LegalTimeCategory.AI_VERIFICATION, "Checked citations", 30, 300.0, false)
        val entries = LegalPracticeToolsEngine.addTimeEntry(context, "MAT-1", LegalTimeCategory.CLIENT_CONFER, "Pro bono consult", 60, 300.0, true)
        val summary = LegalPracticeToolsEngine.summarizeTimeLog(entries)
        assertEquals(90, summary.totalMinutes)
        assertEquals(150.0, summary.billableUsd, 0.01)
        assertEquals(60, summary.proBonoMinutes)
        assertEquals(1, summary.aiVerificationCount)
    }

    @Test
    fun practiceToolsTab_rendersAndRunsConflictCheck() {
        composeRule.setContent {
            AnikaTheme {
                LawyerFilingAndCaseLawAiSection(onCopyText = { _, _ -> })
            }
        }
        composeRule.onNodeWithTag("tab_lai_practice").performClick()
        composeRule.onNodeWithTag("lawyer_ai_filing_section")
            .performScrollToNode(hasTestTag("input_lpt_conflict_query"))
        composeRule.onNodeWithTag("input_lpt_conflict_query").performTextInput("Acme Corp")
        composeRule.onNodeWithTag("btn_lpt_run_conflict").performClick()
        composeRule.onNodeWithTag("lawyer_ai_filing_section")
            .performScrollToNode(hasTestTag("card_lpt_conflict_result"))
        composeRule.onNodeWithTag("card_lpt_conflict_result").assertIsDisplayed()
    }
}
