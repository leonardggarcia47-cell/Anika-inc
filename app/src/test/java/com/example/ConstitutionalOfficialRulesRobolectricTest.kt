package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.example.ucc.ConstitutionalOfficialRulesEngine
import com.example.ucc.DiffLineKind
import com.example.ucc.OfficialAuditSubject
import com.example.ucc.OfficialBranch
import com.example.ucc.RuleAuditFinding
import com.example.ucc.RuleDraft
import com.example.ucc.RuleLifecycleStatus
import com.example.ucc.RuleSeverity
import com.example.ui.screens.ConstitutionalOfficialRulesScreen
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ConstitutionalOfficialRulesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun baselineCrudRedlineRevertAndHashChainWorkCleanly() {
        var state = ConstitutionalOfficialRulesEngine.initialState()
        assertEquals(18, state.rules.size)
        assertTrue(ConstitutionalOfficialRulesEngine.verifyRevisionChain(state.revisions))

        // Validation catches missing/duplicate fields
        val badDraft = RuleDraft(code = "CONST-OATH-01", title = "Bad", citation = "x")
        val (_, badRes) = ConstitutionalOfficialRulesEngine.saveOrUpdateRule(state, badDraft, editingRuleId = null)
        assertFalse(badRes.isValid)
        assertTrue(badRes.errors.isNotEmpty())

        // Create custom rule
        val newDraft = RuleDraft(
            code = "CONST-CUST-01",
            title = "Mandatory Public Record Preservation",
            branch = OfficialBranch.EXECUTIVE,
            citation = "U.S. Const. Amend. I; Art. I, § 9, cl. 7",
            implementingStatute = "44 U.S.C. § 3101",
            requirement = "All officials must preserve official communications and fiscal records for public oversight and audit.",
            violationTrigger = "Using auto-deleting private channels to conceal official government decisions.",
            accountabilityRemedy = "FOIA litigation, NARA referral, Inspector General complaint, and congressional oversight.",
            severity = RuleSeverity.HIGH,
            status = RuleLifecycleStatus.ACTIVE,
            revisionNote = "Added public record rule",
        )
        val (createdState, createdRes) = ConstitutionalOfficialRulesEngine.saveOrUpdateRule(state, newDraft, editingRuleId = null)
        assertTrue(createdRes.isValid)
        state = createdState
        assertEquals(19, state.rules.size)
        assertTrue(state.rules.any { it.code == "CONST-CUST-01" && it.isCustom })

        // Edit baseline rule and verify redline diff + revert
        val oath = state.rules.first { it.id == "rule_oath_supremacy" }
        val editedDraft = RuleDraft.fromRule(oath).copy(
            requirement = oath.requirement + " Officials must publicly post their signed oath record.",
            revisionNote = "Require public posting of signed oath",
        )
        val (editedState, editRes) = ConstitutionalOfficialRulesEngine.saveOrUpdateRule(state, editedDraft, editingRuleId = oath.id)
        assertTrue(editRes.isValid)
        state = editedState
        val modified = state.rules.first { it.id == oath.id }
        assertTrue(modified.isModifiedFromBaseline)

        val diff = ConstitutionalOfficialRulesEngine.computeRedlineDiff(modified)
        assertTrue(diff.any { it.kind == DiffLineKind.REMOVED && it.field == "Requirement" })
        assertTrue(diff.any { it.kind == DiffLineKind.ADDED && it.field == "Requirement" })

        // Revert baseline rule
        state = ConstitutionalOfficialRulesEngine.revertRuleToBaseline(state, oath.id)
        assertFalse(state.rules.first { it.id == oath.id }.isModifiedFromBaseline)

        // Attempt deleting baseline rule must be ignored
        val afterBaselineDeleteAttempt = ConstitutionalOfficialRulesEngine.deleteCustomRule(state, oath.id)
        assertEquals(state.rules.size, afterBaselineDeleteAttempt.rules.size)

        // Clone and delete custom rule
        val (clonedState, cloned) = ConstitutionalOfficialRulesEngine.cloneRuleAsDraft(state, "rule_exec_take_care")
        assertNotNull(cloned)
        state = ConstitutionalOfficialRulesEngine.deleteCustomRule(clonedState, cloned!!.id)

        // Verify SHA-256 chain integrity and tamper detection
        assertTrue(ConstitutionalOfficialRulesEngine.verifyRevisionChain(state.revisions))
        val tampered = state.revisions.mapIndexed { i, e -> if (i == 1) e.copy(summary = "Tampered") else e }
        assertFalse(ConstitutionalOfficialRulesEngine.verifyRevisionChain(tampered))

        // Serialization round-trip & export bundle
        state = state.copy(
            auditSubject = OfficialAuditSubject("Example Official", "Sample Agency", "Federal", "Record review"),
        )
        state = ConstitutionalOfficialRulesEngine.setRuleFinding(state, "rule_exec_take_care", RuleAuditFinding.VIOLATION_FLAGGED, "Missed statutory deadline")
        val raw = ConstitutionalOfficialRulesEngine.serializeState(state)
        val restored = ConstitutionalOfficialRulesEngine.deserializeState(raw)
        assertEquals(state.rules.size, restored.rules.size)
        assertEquals(RuleAuditFinding.VIOLATION_FLAGGED, restored.findings["rule_exec_take_care"])

        val bundle = ConstitutionalOfficialRulesEngine.exportBundle(restored)
        assertEquals(64, bundle.sha256Digest.length)
        assertTrue(bundle.noticeDraftText.contains("FLAGGED CONSTITUTIONAL RULE VIOLATIONS (1)"))
        assertFalse(bundle.htmlReport.contains("<script", ignoreCase = true))
        assertFalse(bundle.jsonManifest.contains("sovereign", ignoreCase = true))
        assertFalse(bundle.htmlReport.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun screenEditsCreatesAuditsAndExportsCleanly() {
        var backPressed = false
        composeRule.setContent {
            AnikaTheme {
                ConstitutionalOfficialRulesScreen(
                    onNavigateBack = { backPressed = true },
                    persistState = false,
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("constitutional_official_rules_screen").assertIsDisplayed()

        // Create a new rule via the Editor tab
        composeRule.onNodeWithTag("cor_list").performScrollToKey("cor_filters")
        composeRule.onNodeWithTag("cor_new_rule_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("cor_list").performScrollToKey("cor_editor")
        composeRule.onNodeWithTag("cor_input_code").performTextInput("CONST-NEW-99")
        composeRule.onNodeWithTag("cor_input_citation").performTextInput("U.S. Const. Art. VI")
        composeRule.onNodeWithTag("cor_input_title").performTextInput("Transparent Ledger Rule")
        composeRule.onNodeWithTag("cor_input_requirement").performTextInput("Every officer must publish accurate public expenditure ledgers quarterly.")
        composeRule.onNodeWithTag("cor_input_trigger").performTextInput("Publishing incomplete or altered public budget records.")
        composeRule.onNodeWithTag("cor_input_remedy").performTextInput("GAO audit referral, FOIA request, and Inspector General filing.")
        composeRule.onNodeWithTag("cor_save_rule_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Flag a violation on the Official Audit tab
        composeRule.onNodeWithTag("cor_list").performScrollToKey("cor_tabs")
        composeRule.onNodeWithTag("cor_tab_audit").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cor_list").performScrollToKey("audit_rule_oath_supremacy")
        composeRule.onNodeWithTag("cor_find_rule_oath_supremacy_violation_flagged").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Check History & Export tab
        composeRule.onNodeWithTag("cor_list").performScrollToKey("cor_tabs")
        composeRule.onNodeWithTag("cor_tab_history").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cor_list").performScrollToKey("cor_export_card")
        composeRule.onNodeWithTag("cor_save_json_btn").assertExists()

        // Filter search sanity in Rulebook
        composeRule.onNodeWithTag("cor_list").performScrollToKey("cor_tabs")
        composeRule.onNodeWithTag("cor_tab_rulebook").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cor_list").performScrollToKey("cor_filters")
        composeRule.onNodeWithTag("cor_search_input").performTextClearance()
        composeRule.onNodeWithTag("cor_search_input").performTextInput("CONST-NEW-99")
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("cor_back_btn").performClick()
        assertTrue(backPressed)
    }
}
