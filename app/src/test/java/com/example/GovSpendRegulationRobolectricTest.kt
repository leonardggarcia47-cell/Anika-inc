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
import com.example.ucc.GovSpendRegulationEngine
import com.example.ucc.GovSpendTab
import com.example.ucc.SpendActionType
import com.example.ucc.SpendEvaluationInput
import com.example.ucc.SpendRuleCategory
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.GovSpendRegulationScreen
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class GovSpendRegulationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeGovSpendTransport : UccHttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>): UccHttpResponse = when {
            url.contains("toptier_agencies") -> UccHttpResponse(
                200,
                """
                {"results":[
                  {"agency_name":"Department of Defense","abbreviation":"DOD","budget_authority_amount":900000000.0,"obligated_amount":950000000.0,"outlay_amount":800000000.0},
                  {"agency_name":"Department of Education","abbreviation":"ED","budget_authority_amount":2000000000.0,"obligated_amount":400000000.0,"outlay_amount":350000000.0}
                ]}
                """.trimIndent(),
            )
            url.contains("mts_table_5") -> UccHttpResponse(
                200,
                """
                {"data":[
                  {"record_date":"2026-09-30","classification_desc":"Department of Treasury Outlays","current_month_gross_outly_amt":"125000000.0","current_fytd_net_outly_amt":"1400000000.0"}
                ]}
                """.trimIndent(),
            )
            else -> UccHttpResponse(404, "{}")
        }

        override suspend fun post(
            url: String,
            body: String,
            contentType: String,
            headers: Map<String, String>,
        ): UccHttpResponse =
            UccHttpResponse(
                200,
                """
                {"results":[
                  {"Award ID":"CONT-2026-99","Recipient Name":"Beltway Sole Consulting","Awarding Agency":"General Services Administration","Award Amount":2500000.0,"Award Type":"Sole Source Definitive Contract","Start Date":"2026-09-25"}
                ]}
                """.trimIndent(),
            )
    }

    @Test
    fun parsersEvaluatorsPersistenceAndChainVerificationWorkDeterministically() {
        val context: Context = ApplicationProvider.getApplicationContext()
        GovSpendRegulationEngine.resetBaselineRules(context)

        // 1. USAspending & Treasury MTS parsing
        val agencies = GovSpendRegulationEngine.parseTopTierAgenciesJson(
            """
            {"results":[
              {"agency_name":"Test Over-Obligated Agency","abbreviation":"TOA","budget_authority_amount":1000.0,"obligated_amount":1200.0,"outlay_amount":900.0},
              {"agency_name":"Idle Agency","abbreviation":"IDL","budget_authority_amount":2000000000.0,"obligated_amount":200000000.0,"outlay_amount":100000000.0}
            ]}
            """.trimIndent(),
        )
        assertEquals(2, agencies.size)
        assertTrue(agencies.any { it.flagNote?.contains("ANTI-DEFICIENCY ALERT") == true })
        assertTrue(agencies.any { it.flagNote?.contains("LOW EXECUTION") == true })

        val awards = GovSpendRegulationEngine.parseAwardSearchJson(
            """
            {"results":[
              {"Award ID":"A1","Recipient Name":"Corp X","Awarding Agency":"DOD","Award Amount":1500000.0,"Award Type":"Sole Source","Start Date":"2026-09-20"}
            ]}
            """.trimIndent(),
        )
        assertEquals(1, awards.size)
        assertTrue(awards.first().flags.containsAll(listOf("HIGH_DOLLAR_THRESHOLD", "Q4_YEAR_END_SURGE", "FAR_52_222_50_REVIEW", "CICA_COMPETITION_CHECK")))

        val mts = GovSpendRegulationEngine.parseTreasuryMtsJson(
            """{"data":[{"record_date":"2026-09-30","classification_desc":"Defense Military","current_month_gross_outly_amt":"500.0","current_fytd_net_outly_amt":"5000.0"}]}""",
        )
        assertEquals(1, mts.size)
        assertEquals(500.0, mts.first().currentMonthOutlayUsd, 0.01)

        // 2. Program spend evaluation
        val compliant = GovSpendRegulationEngine.evaluateProgramSpend(
            SpendEvaluationInput("Clean Program", "Treasury", 1_000_000.0, 800_000.0, 750_000.0, 10.0, 20.0, missingPublicStatement = false),
        )
        assertEquals("SPEND_COMPLIANT", compliant.status)
        assertFalse(compliant.antiDeficiencyTriggered)

        val violation = GovSpendRegulationEngine.evaluateProgramSpend(
            SpendEvaluationInput("Overrun Program", "DOD", 1_000_000.0, 1_250_000.0, 1_300_000.0, 45.0, 60.0, missingPublicStatement = true),
        )
        assertEquals("DEFICIENCY_ANTI_DEFICIENCY_RISK", violation.status)
        assertTrue(violation.antiDeficiencyTriggered)
        assertTrue(violation.flags.contains("DEFICIENCY_NON_DISCLOSURE"))
        assertTrue(violation.flags.contains("FLAG_SOLE_SOURCE_CONCENTRATION"))
        assertTrue(violation.flags.contains("FLAG_YEAR_END_SURGE"))

        // 3. Rule CRUD persistence
        val updatedRules = GovSpendRegulationEngine.upsertCustomRule(
            context = context,
            current = GovSpendRegulationEngine.loadRules(context),
            code = "SPEND-99",
            title = "Zero No-Bid IT Cap",
            citation = "U.S. Const. Art. I, § 9, cl. 7",
            category = SpendRuleCategory.COMPETITION,
            requirement = "Prohibit uncompeted IT contracts over $250K.",
            thresholdLabel = "<= $250,000",
            remedy = "GAO Protest",
        )
        assertEquals(13, updatedRules.size)
        assertEquals("SPEND-99", GovSpendRegulationEngine.loadRules(context).first().code)

        // 4. Hash-chained audit trail & tamper detection
        val log1 = GovSpendRegulationEngine.appendAuditEntry(context, compliant, 1_000_000.0, 800_000.0)
        val log2 = GovSpendRegulationEngine.appendAuditEntry(context, violation, 1_000_000.0, 1_250_000.0)
        val verified = GovSpendRegulationEngine.verifyAuditChain(log2)
        assertTrue(verified.valid)
        assertEquals(log1.size + 1, verified.checkedCount)

        val tampered = log2.mapIndexed { idx, e -> if (idx == 0) e.copy(obligatedUsd = 1.0) else e }
        val tamperResult = GovSpendRegulationEngine.verifyAuditChain(tampered)
        assertFalse(tamperResult.valid)

        // 5. Enforcement packet writer & dossier export
        val packet = GovSpendRegulationEngine.generateEnforcementPacket(
            actionType = SpendActionType.GAO_FRAUDNET,
            agencyOrRecipient = "Department of Defense",
            amountAtIssueUsd = 250_000.0,
            findingSummary = "Anti-Deficiency overrun",
            citedRules = updatedRules,
        )
        assertTrue(packet.documentText.contains("GAO FRAUDNET"))
        assertEquals(64, packet.sha256Digest.length)
        val saved = GovSpendRegulationEngine.savePacket(context, packet)
        assertTrue(saved.any { it.packetId == packet.packetId })

        val dossier = GovSpendRegulationEngine.exportDossierBundle(updatedRules, log2, saved)
        assertTrue(dossier.jsonExport.contains("Appropriations Clause"))
        assertTrue(dossier.htmlExport.contains("Government Spend Regulation Dossier"))
    }

    @Test
    fun screenNavigatesAllFiveSpendRegulationTabs() {
        var backPressed = false

        composeRule.setContent {
            AnikaTheme {
                GovSpendRegulationScreen(
                    onNavigateBack = { backPressed = true },
                    transport = FakeGovSpendTransport(),
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gov_spend_regulation_screen").assertIsDisplayed()

        // Tab 1: Live Spend Audit
        composeRule.onNodeWithTag("gsr_fetch_agencies_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gsr_live_summary").assertExists()

        composeRule.onNodeWithTag("gsr_search_awards_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gsr_live_summary").assertExists()

        // Tab 2: Spend Rules Editor
        composeRule.onNodeWithTag("gsr_list").performScrollToKey("gsr_tabs")
        composeRule.onNodeWithTag(GovSpendTab.SPEND_RULES.tag).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gsr_add_rule_toggle_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gsr_rule_title_input").performTextInput("No Unapportioned Transfers")
        composeRule.onNodeWithTag("gsr_rule_req_input").performTextInput("Require public Treasury ledger trace.")
        composeRule.onNodeWithTag("gsr_rule_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Tab 3: Cap & Overrun Calculator
        composeRule.onNodeWithTag("gsr_list").performScrollToKey("gsr_tabs")
        composeRule.onNodeWithTag(GovSpendTab.CAP_OVERRUN.tag).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gsr_calc_run_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gsr_calc_result").assertExists()

        // Tab 4: Action Writer
        composeRule.onNodeWithTag("gsr_list").performScrollToKey("gsr_tabs")
        composeRule.onNodeWithTag(GovSpendTab.ACTION_WRITER.tag).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gsr_writer_generate_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gsr_writer_preview").assertExists()

        // Tab 5: Audit Trail
        composeRule.onNodeWithTag("gsr_list").performScrollToKey("gsr_tabs")
        composeRule.onNodeWithTag(GovSpendTab.AUDIT_TRAIL.tag).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gsr_trail_summary_card").assertExists()
        composeRule.onNodeWithTag("gsr_trail_entry_1").assertExists()

        composeRule.onNodeWithTag("gsr_back_btn").performClick()
        assertTrue(backPressed)
    }
}
