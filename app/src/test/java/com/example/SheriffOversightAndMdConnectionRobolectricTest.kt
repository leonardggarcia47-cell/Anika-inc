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
import com.example.legalai.AuditScoreStatus
import com.example.legalai.EvidenceMediaType
import com.example.legalai.LegalPracticeToolsEngine
import com.example.legalai.MisconductCategory
import com.example.legalai.SheriffAuditCategory
import com.example.legalai.SheriffOversightAndMdConnectionEngine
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
class SheriffOversightAndMdConnectionRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        listOf(
            "anika_sheriff_oversight_md_v1",
            "anika_legal_practice_tools_v1",
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun connectedMdGraph_linksAuditCitationQiFoiaReferralAndEvidence() {
        // Seed FRE 902(14) evidence hash so citation auto-links it
        LegalPracticeToolsEngine.addEvidenceRecord(
            context = context,
            itemLabel = "Dispatch Audio Clip",
            caseNumber = "OVS-2026-01",
            mediaType = EvidenceMediaType.AUDIO_RECORDING,
            custodian = "Records Custodian",
            collectedLocation = "Public Records Release",
            fileSha256 = LegalPracticeToolsEngine.sha256OfBytes("dispatch-audio".toByteArray()),
            sealNumber = "S-1",
            custodyNotes = "Intake hash verified",
        )

        val scores = mapOf(
            SheriffAuditCategory.USE_OF_FORCE_POLICY to AuditScoreStatus.COMPLIANT,
            SheriffAuditCategory.BWC_RETENTION to AuditScoreStatus.PARTIAL,
            SheriffAuditCategory.IN_CUSTODY_DEATHS to AuditScoreStatus.DEFICIENT,
        )
        val (auditNode, _) = SheriffOversightAndMdConnectionEngine.createAuditReportNode(
            context = context,
            agencyName = "Example County Sheriff",
            countyState = "Example County, CO",
            scores = scores,
            notes = "Annual public-records review.",
        )
        assertEquals(15, auditNode.scorePercent) // (2 + 1) / 20 = 15%
        assertTrue(auditNode.markdownContent.contains("type: sheriff-audit"))

        val (citeNode, _) = SheriffOversightAndMdConnectionEngine.createMisconductCitationNode(
            context = context,
            agencyName = "Example County Sheriff",
            countyState = "Example County, CO",
            incidentDate = "2026-02-14",
            category = MisconductCategory.DEADLY_FORCE,
            involvedRoleOrUnit = "Patrol Unit TBD",
            factualSummary = "Unadjudicated summary for attorney review.",
            policyViolated = "General Order 300",
        )
        assertTrue(citeNode.linkedSlugs.contains(auditNode.slug))
        assertTrue(citeNode.markdownContent.contains("Tennessee v. Garner, 471 U.S. 1 (1985)"))
        assertTrue(citeNode.markdownContent.contains("Dispatch Audio Clip"))

        val (qiNode, _) = SheriffOversightAndMdConnectionEngine.createQiChallengeNode(
            context = context,
            agencyName = "Example County Sheriff",
            countyState = "Example County, CO",
            incidentDate = "2026-02-14",
            decedentOrVictimLabel = "Estate Placeholder",
            threatAnalysis = "Document proportionality and threat facts.",
            factualIndicators = mapOf("Unarmed" to true, "Prior precedent cited" to true, "Policy gap" to false),
            priorCaseAnalogy = "Hope v. Pelzer, 536 U.S. 730 (2002)",
            countyPolicyGap = "Missing de-escalation refreshers",
        )
        assertEquals(66, qiNode.scorePercent)
        assertTrue(qiNode.linkedSlugs.contains(auditNode.slug))
        assertTrue(qiNode.linkedSlugs.contains(citeNode.slug))
        assertTrue(qiNode.markdownContent.contains("unilaterally remove"))
        assertTrue(qiNode.markdownContent.contains("18 U.S.C. § 242"))
        assertTrue(qiNode.markdownContent.contains("34 U.S.C. § 12601"))
        assertTrue(qiNode.markdownContent.contains("C.R.S. § 13-21-131(2)(b)"))
        assertTrue(qiNode.markdownContent.contains("N.M. Stat. Ann. § 41-4A-4"))

        val (foiaNode, _) = SheriffOversightAndMdConnectionEngine.createPublicRecordsNode(
            context, "Example County Sheriff", "Example County, CO", "2026-02-14", "Counsel", "BWC unit 12",
        )
        val (refNode, allNodes) = SheriffOversightAndMdConnectionEngine.createReferralMemoNode(
            context, "Example County Sheriff", "Example County, CO", "Request independent review.", emptyList(),
        )
        assertEquals(5, allNodes.size)
        assertTrue(foiaNode.linkedSlugs.contains(qiNode.slug))
        assertTrue(refNode.linkedSlugs.contains(foiaNode.slug))
        assertTrue(SheriffOversightAndMdConnectionEngine.verifyMdChain(context).isIntact)

        val graph = SheriffOversightAndMdConnectionEngine.summarizeGraph(allNodes)
        assertEquals(5, graph.totalNodes)
        assertTrue(graph.totalDirectedLinks >= 6)
        assertTrue(graph.brokenLinkRefs.isEmpty())

        val indexMd = SheriffOversightAndMdConnectionEngine.buildMasterIndexMarkdown(context)
        assertTrue(indexMd.contains("```mermaid"))
        assertTrue(indexMd.contains("[[${auditNode.slug}]]"))

        val bundle = SheriffOversightAndMdConnectionEngine.buildConnectedBundleMarkdown(context)
        assertTrue(bundle.contains("<!-- FILE: INDEX.md -->"))
        assertTrue(bundle.contains("<!-- FILE: ${citeNode.fileName}"))
        assertFalse(bundle.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun importMarkdownNode_parsesFrontmatterAndWikilinksAndVerifiesChain() {
        val raw = """
            ---
            type: misconduct-citation
            title: "External Witness Memo"
            agency: "Test County Sheriff"
            county_state: "Test County, NM"
            ---
            # External Witness Memo
            See [[prior-audit-note]] and [Summary](summary-brief.md).
        """.trimIndent()

        val result = SheriffOversightAndMdConnectionEngine.importMarkdownNode(context, "external-witness.md", raw)
        assertTrue(result.isSuccess)
        val (node, _) = result.getOrThrow()
        assertTrue(node.isImported)
        assertEquals("Test County Sheriff", node.agencyName)
        assertTrue(node.linkedSlugs.contains("prior-audit-note"))
        assertTrue(node.linkedSlugs.contains("summary-brief"))
        assertTrue(SheriffOversightAndMdConnectionEngine.verifyMdChain(context).isIntact)
    }

    @Test
    fun sheriffOversightTab_rendersAuditCreatesMdAndShowsInGraph() {
        composeRule.setContent {
            AnikaTheme {
                LawyerFilingAndCaseLawAiSection(onCopyText = { _, _ -> })
            }
        }
        composeRule.onNodeWithTag("tab_lai_sheriff_md").performClick()
        composeRule.onNodeWithTag("lawyer_ai_filing_section")
            .performScrollToNode(hasTestTag("input_so_agency"))
        composeRule.onNodeWithTag("input_so_agency").performTextInput("Sample County Sheriff")
        composeRule.onNodeWithTag("lawyer_ai_filing_section")
            .performScrollToNode(hasTestTag("btn_so_create_audit"))
        composeRule.onNodeWithTag("btn_so_create_audit").performClick()
        composeRule.waitForIdle()

        val saved = SheriffOversightAndMdConnectionEngine.loadNodes(context)
        assertEquals(1, saved.size)
        assertEquals("Sample County Sheriff", saved.first().agencyName)
        assertTrue(SheriffOversightAndMdConnectionEngine.verifyMdChain(context).isIntact)

        composeRule.onNodeWithTag("lawyer_ai_filing_section")
            .performScrollToNode(hasTestTag("chip_so_graph"))
        composeRule.onNodeWithTag("chip_so_graph").performClick()
        composeRule.onNodeWithTag("lawyer_ai_filing_section")
            .performScrollToNode(hasTestTag("card_so_md_graph"))
        composeRule.onNodeWithTag("card_so_md_graph").assertIsDisplayed()
    }

    @Test
    fun constitutionalQiBrief_andMilitaryVsCivilianMatrix_linkAndVerifyChain() {
        val (auditNode, _) = SheriffOversightAndMdConnectionEngine.createAuditReportNode(
            context = context,
            agencyName = "Example County Sheriff",
            countyState = "Example County, WA",
            scores = emptyMap(),
            notes = "Baseline audit",
        )
        val selectedIds = setOf("cl_supremacy", "cl_4th", "cl_5th_14th", "cl_military_civilian", "cl_criminal_242")
        val (constNode, _) = SheriffOversightAndMdConnectionEngine.createConstitutionalQiBriefNode(
            context = context,
            agencyName = "Example County Sheriff",
            countyState = "Example County, WA",
            incidentDate = "2026-04-01",
            selectedClauseIds = selectedIds,
            preservationThesis = "Preserve Supremacy Clause & § 1983 original-text challenge for appellate review.",
        )

        assertEquals(71, constNode.scorePercent) // 5 / 7 = 71%
        assertTrue(constNode.linkedSlugs.contains(auditNode.slug))
        assertTrue(constNode.markdownContent.contains("U.S. Const. art. VI, cl. 2"))
        assertTrue(constNode.markdownContent.contains("18 U.S.C. § 1385"))
        assertTrue(constNode.markdownContent.contains("Screws v. United States, 325 U.S. 91 (1945)"))
        assertTrue(constNode.markdownContent.contains("**United States v. Lanier**, 520 U.S. 259 (1997)"))
        assertTrue(constNode.markdownContent.contains("Ziglar v. Abbasi, 582 U.S. 120 (2017)"))
        assertTrue(constNode.markdownContent.contains("Baxter v. Bracey, 140 S. Ct. 1862 (2020)"))
        assertTrue(constNode.markdownContent.contains("NO right to kill with immunity"))
        assertTrue(constNode.markdownContent.contains("NOT unlimited immunity"))
        assertTrue(SheriffOversightAndMdConnectionEngine.verifyMdChain(context).isIntact)
        assertFalse(constNode.markdownContent.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun constitutionalQiTab_rendersAndCreatesLinkedMdBrief() {
        composeRule.setContent {
            AnikaTheme {
                LawyerFilingAndCaseLawAiSection(onCopyText = { _, _ -> })
            }
        }
        composeRule.onNodeWithTag("tab_lai_sheriff_md").performClick()
        composeRule.onNodeWithTag("lawyer_ai_filing_section")
            .performScrollToNode(hasTestTag("chip_so_const_qi"))
        composeRule.onNodeWithTag("chip_so_const_qi").performClick()
        composeRule.onNodeWithTag("lawyer_ai_filing_section")
            .performScrollToNode(hasTestTag("btn_so_create_const_qi"))
        composeRule.onNodeWithTag("btn_so_create_const_qi").performClick()
        composeRule.waitForIdle()

        val saved = SheriffOversightAndMdConnectionEngine.loadNodes(context)
        assertEquals(1, saved.size)
        assertEquals(100, saved.first().scorePercent)
        assertTrue(SheriffOversightAndMdConnectionEngine.verifyMdChain(context).isIntact)
    }
}
