package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.legalai.FilingPacketInput
import com.example.legalai.FilingPacketType
import com.example.legalai.LawyerFilingAndCaseLawAiEngine
import com.example.legalai.LegalDomain
import com.example.ui.components.LawyerFilingAndCaseLawAiSection
import com.example.ui.theme.AnikaTheme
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
class LawyerFilingAndCaseLawAiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_legal_ai_filing_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun dictionaryAndCaseLaw_searchReturnsVerifiedCitations() {
        assertEquals(28, LawyerFilingAndCaseLawAiEngine.lawDictionary.size)
        assertEquals(25, LawyerFilingAndCaseLawAiEngine.landmarkCases.size)

        val bradyTerms = LawyerFilingAndCaseLawAiEngine.searchDictionary("Brady", LegalDomain.CRIMINAL_LAW)
        assertEquals(1, bradyTerms.size)
        assertTrue(bradyTerms.first().citation.contains("373 U.S. 83"))

        val cerTerms = LawyerFilingAndCaseLawAiEngine.searchDictionary("Controllable Electronic Record", LegalDomain.COMMERCIAL_IP)
        assertEquals(1, cerTerms.size)
        assertTrue(cerTerms.first().citation.contains("12-102"))

        val civilRights = LawyerFilingAndCaseLawAiEngine.searchCases("", LegalDomain.CIVIL_RIGHTS)
        assertEquals(15, civilRights.size)
        assertTrue(civilRights.any { it.caseName.contains("Brown") && it.citation == "347 U.S. 483" })
        assertTrue(civilRights.any { it.caseName.contains("Loving") && it.citation == "388 U.S. 1" })
        assertTrue(civilRights.any { it.caseName.contains("Obergefell") && it.citation == "576 U.S. 644" })

        val criminal = LawyerFilingAndCaseLawAiEngine.searchCases("", LegalDomain.CRIMINAL_LAW)
        assertEquals(10, criminal.size)
        assertTrue(criminal.any { it.caseName.contains("Miranda") && it.citation == "384 U.S. 436" })
        assertTrue(criminal.any { it.caseName.contains("Gideon") && it.citation == "372 U.S. 335" })
        assertTrue(criminal.any { it.caseName.contains("Strickland") && it.citation == "466 U.S. 668" })
    }

    @Test
    fun groundedPromptBuilder_includesCasesTermsAndDisclaimer() {
        val cases = LawyerFilingAndCaseLawAiEngine.searchCases("Miranda")
        val terms = LawyerFilingAndCaseLawAiEngine.searchDictionary("Miranda")
        val prompt = LawyerFilingAndCaseLawAiEngine.buildGroundedPrompt(
            userQuestion = "Explain Miranda warnings during custodial interrogation",
            matchedCases = cases,
            matchedTerms = terms,
        )
        assertTrue(prompt.contains("not legal advice"))
        assertTrue(prompt.contains("384 U.S. 436"))
        assertTrue(prompt.contains("Miranda Warning"))
    }

    @Test
    fun filingPacketsAndBriefs_buildsDraftsAndVerifiesHashChain() {
        val (pkt1, _) = LawyerFilingAndCaseLawAiEngine.createFilingPacket(
            context = context,
            input = FilingPacketInput(
                packetType = FilingPacketType.CIVIL_RIGHTS_1983_COMPLAINT,
                courtName = "U.S. District Court, W.D. Wash.",
                caseNumber = "2:26-CV-00123",
                plaintiffOrMovant = "Jane Doe",
                defendantOrRespondent = "City Agency",
                filingTitle = "Complaint for Civil Rights Violations",
                factualSummary = "Alleged Fourth Amendment seizure on May 1, 2026.",
                reliefRequested = "Declaratory and injunctive relief.",
                citedAuthorities = "42 U.S.C. § 1983; Graham v. Connor, 490 U.S. 386",
                attorneyOrFilerName = "Counsel of Record",
            ),
        )
        assertTrue(pkt1.documentText.contains("DRAFT FOR ATTORNEY REVIEW"))
        assertTrue(pkt1.checklist.isNotEmpty())
        assertEquals(64, pkt1.recordSha256.length)
        assertFalse(pkt1.documentText.contains("sovereign", ignoreCase = true))

        val (pkt2, all) = LawyerFilingAndCaseLawAiEngine.createFilingPacket(
            context = context,
            input = FilingPacketInput(
                packetType = FilingPacketType.MOTION_TO_SUPPRESS_CRIMINAL,
                courtName = "Superior Court",
                caseNumber = "26-CR-00456",
                plaintiffOrMovant = "State",
                defendantOrRespondent = "John Doe",
                filingTitle = "Motion to Suppress Physical Evidence",
                factualSummary = "Challenge warrantless vehicle search.",
                reliefRequested = "Order suppressing seized items.",
                citedAuthorities = "Mapp v. Ohio, 367 U.S. 643",
                attorneyOrFilerName = "Defense Counsel",
            ),
        )
        assertEquals(2, all.size)
        assertEquals(pkt1.recordSha256, pkt2.prevHash)

        val chain = LawyerFilingAndCaseLawAiEngine.verifyFilingChain(context)
        assertTrue(chain.isIntact)
        assertEquals(2, chain.totalRecords)

        val (brief, briefs) = LawyerFilingAndCaseLawAiEngine.createAttorneyBrief(
            context = context,
            matterTitle = "Civil Rights Intake Review",
            domain = LegalDomain.CIVIL_RIGHTS,
            jurisdiction = "W.D. Wash.",
            opposingParty = "City Agency",
            keyDeadline = "2027-01-31",
            linkedRefId = pkt1.packetId,
            summaryNotes = "Review § 1983 draft complaint before filing.",
        )
        assertEquals(1, briefs.size)
        assertTrue(brief.briefText.contains(pkt1.packetId))
        assertTrue(LawyerFilingAndCaseLawAiEngine.legalPortals.all { it.url.startsWith("https://") })
    }

    @Test
    fun lawyerAiSection_rendersAndSwitchesAllTabs() {
        composeRule.setContent {
            AnikaTheme {
                LawyerFilingAndCaseLawAiSection(
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("lawyer_ai_filing_section").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_lai_cases").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_lai_dict").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_lai_filing").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_lai_bridge").performClick()
        composeRule.waitForIdle()
    }
}
