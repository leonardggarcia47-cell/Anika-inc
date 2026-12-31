package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.finos.AuditionTargetType
import com.example.finos.AuditionVerdict
import com.example.finos.AuthorityActionType
import com.example.finos.AuthorityGateDecision
import com.example.finos.AuthorityPlatform
import com.example.finos.AuthorityTier
import com.example.finos.BankingControlStatus
import com.example.finos.MultiAgentAuthorityAndAuditionEngine
import com.example.ui.components.AuthorityAndAuditionSection
import com.example.ui.theme.AnikaTheme
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AuthorityAndAuditionRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_multi_agent_authority_audition", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun platformCharters_saveAndExportManifests_withoutHardcodedKeys() {
        val initial = MultiAgentAuthorityAndAuditionEngine.loadCharters(context)
        assertEquals(3, initial.size)

        val chatgpt = initial.first { it.platform == AuthorityPlatform.CHATGPT_OPENAI }
        val elevated = chatgpt.copy(
            tier = AuthorityTier.TIER_3_HUMAN_GATED_BANKING,
            maxUsdPerProposal = 500.0,
            dailyProposalCap = 12,
        )
        MultiAgentAuthorityAndAuditionEngine.saveCharter(context, elevated)

        val reloaded = MultiAgentAuthorityAndAuditionEngine.loadCharters(context)
        val reloadedChatGpt = reloaded.first { it.platform == AuthorityPlatform.CHATGPT_OPENAI }
        assertEquals(AuthorityTier.TIER_3_HUMAN_GATED_BANKING, reloadedChatGpt.tier)
        assertEquals(500.0, reloadedChatGpt.maxUsdPerProposal, 0.001)
        assertEquals(12, reloadedChatGpt.dailyProposalCap)

        reloaded.forEach { charter ->
            val manifest = MultiAgentAuthorityAndAuditionEngine.exportPolicyManifest(charter)
            assertEquals(64, manifest.sha256.length)
            assertFalse(manifest.jsonContent.contains("AIzaSy"))
            assertFalse(manifest.jsonContent.contains("sk-proj-"))
        }

        val openApiManifest = MultiAgentAuthorityAndAuditionEngine.exportChatGptOpenApiMcpJson(reloadedChatGpt)
        assertTrue(openApiManifest.jsonContent.contains("3.1.0"))
        assertTrue(openApiManifest.jsonContent.contains("oauth2_pkce"))
        assertTrue(openApiManifest.jsonContent.contains("/v1/settlements/propose"))
    }

    @Test
    fun makerCheckerGate_enforcesConflictKillSwitchTierAndHumanApproval() {
        // 1. READ_REPORT passes immediately
        val readRes = MultiAgentAuthorityAndAuditionEngine.submitAuthorityProposal(
            context = context,
            platform = AuthorityPlatform.GOOGLE_GEMINI,
            actionType = AuthorityActionType.READ_REPORT,
            amountUsd = 0.0,
            description = "Inspect reserve snapshot",
        )
        assertTrue(readRes.success)
        assertEquals(AuthorityGateDecision.APPROVED_READ_ONLY, readRes.entry?.decision)

        // 2. Constitution conflict -> VOID_ON_CONFLICT & cannot be overridden
        val conflictRes = MultiAgentAuthorityAndAuditionEngine.submitAuthorityProposal(
            context = context,
            platform = AuthorityPlatform.MUSE_AGENTS,
            actionType = AuthorityActionType.SETTLEMENT_WRITE,
            amountUsd = 10.0,
            description = "Private coinage claim",
            contradictsConstitution = true,
        )
        assertEquals(AuthorityGateDecision.VOID_ON_CONFLICT, conflictRes.entry?.decision)
        val overrideAttempt = MultiAgentAuthorityAndAuditionEngine.resolveAuthorityProposal(
            context = context,
            proposalId = conflictRes.entry!!.proposalId,
            approverName = "Leonard Garcia",
            reason = "Try override",
            approve = true,
        )
        assertFalse(overrideAttempt.success)

        // 3. Default GOOGLE_GEMINI is Tier 2 -> banking write blocked
        val blockedTier = MultiAgentAuthorityAndAuditionEngine.submitAuthorityProposal(
            context = context,
            platform = AuthorityPlatform.GOOGLE_GEMINI,
            actionType = AuthorityActionType.SETTLEMENT_WRITE,
            amountUsd = 50.0,
            description = "Attempt banking write at Tier 2",
        )
        assertEquals(AuthorityGateDecision.BLOCKED_TIER_LIMIT, blockedTier.entry?.decision)

        // 4. Elevate GOOGLE_GEMINI to Tier 3 -> HOLD_FOR_HUMAN_APPROVAL
        val google = MultiAgentAuthorityAndAuditionEngine.loadCharters(context)
            .first { it.platform == AuthorityPlatform.GOOGLE_GEMINI }
        MultiAgentAuthorityAndAuditionEngine.saveCharter(
            context,
            google.copy(tier = AuthorityTier.TIER_3_HUMAN_GATED_BANKING, maxUsdPerProposal = 1000.0),
        )
        val heldRes = MultiAgentAuthorityAndAuditionEngine.submitAuthorityProposal(
            context = context,
            platform = AuthorityPlatform.GOOGLE_GEMINI,
            actionType = AuthorityActionType.SETTLEMENT_WRITE,
            amountUsd = 200.0,
            description = "Vendor settlement batch",
        )
        assertEquals(AuthorityGateDecision.HOLD_FOR_HUMAN_APPROVAL, heldRes.entry?.decision)
        assertEquals(1, MultiAgentAuthorityAndAuditionEngine.getPendingProposals(
            MultiAgentAuthorityAndAuditionEngine.loadChainEntries(context),
        ).size)

        // Missing human reason fails
        val badApprove = MultiAgentAuthorityAndAuditionEngine.resolveAuthorityProposal(
            context = context,
            proposalId = heldRes.entry!!.proposalId,
            approverName = "Leonard Garcia",
            reason = "   ",
            approve = true,
        )
        assertFalse(badApprove.success)

        // Valid human approval appends chained receipt and clears pending queue
        val goodApprove = MultiAgentAuthorityAndAuditionEngine.resolveAuthorityProposal(
            context = context,
            proposalId = heldRes.entry.proposalId,
            approverName = "Leonard Garcia",
            reason = "Verified custodian balance and invoice",
            approve = true,
        )
        assertTrue(goodApprove.success)
        assertEquals(AuthorityGateDecision.APPROVED_FOR_WRITE, goodApprove.entry?.decision)
        assertEquals(0, MultiAgentAuthorityAndAuditionEngine.getPendingProposals(
            MultiAgentAuthorityAndAuditionEngine.loadChainEntries(context),
        ).size)

        // 5. Kill switch blocks further proposals
        val googleElevated = MultiAgentAuthorityAndAuditionEngine.loadCharters(context)
            .first { it.platform == AuthorityPlatform.GOOGLE_GEMINI }
        MultiAgentAuthorityAndAuditionEngine.saveCharter(
            context,
            googleElevated.copy(killSwitchEnabled = true),
        )
        val killedRes = MultiAgentAuthorityAndAuditionEngine.submitAuthorityProposal(
            context = context,
            platform = AuthorityPlatform.GOOGLE_GEMINI,
            actionType = AuthorityActionType.READ_REPORT,
            amountUsd = 0.0,
            description = "Read while halted",
        )
        assertEquals(AuthorityGateDecision.BLOCKED_KILL_SWITCH, killedRes.entry?.decision)
    }

    @Test
    fun auditChainVerifier_detectsCleanAndTamperedLedgers() {
        MultiAgentAuthorityAndAuditionEngine.submitAuthorityProposal(
            context = context,
            platform = AuthorityPlatform.GOOGLE_GEMINI,
            actionType = AuthorityActionType.READ_REPORT,
            amountUsd = 0.0,
            description = "Initial audit read",
        )
        MultiAgentAuthorityAndAuditionEngine.submitAuthorityProposal(
            context = context,
            platform = AuthorityPlatform.CHATGPT_OPENAI,
            actionType = AuthorityActionType.READ_REPORT,
            amountUsd = 0.0,
            description = "Second audit read",
        )

        val cleanReport = MultiAgentAuthorityAndAuditionEngine.verifyAuditChain(context)
        assertTrue(cleanReport.isChainIntact)
        assertEquals("VERIFIED_PASS", cleanReport.verdict)
        assertEquals(2, cleanReport.totalEntries)
        assertEquals(64, cleanReport.bundleSha256.length)

        // Tamper entry 0 description in SharedPreferences
        val prefs = context.getSharedPreferences("anika_multi_agent_authority_audition", Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("audit_chain_ledger_json", "[]"))
        arr.getJSONObject(0).put("description", "TAMPERED DESCRIPTION")
        prefs.edit().putString("audit_chain_ledger_json", arr.toString()).commit()

        val tamperedReport = MultiAgentAuthorityAndAuditionEngine.verifyAuditChain(context)
        assertFalse(tamperedReport.isChainIntact)
        assertEquals(0, tamperedReport.brokenAtIndex)
        assertEquals("DEFICIENCY_CHAIN_TAMPERED", tamperedReport.verdict)
    }

    @Test
    fun bankingControlsAndAuditionScorecards_enforceRulesAndPersist() {
        val controls = MultiAgentAuthorityAndAuditionEngine.loadBankingControls(context)
        assertEquals(8, controls.size)
        val first = controls.first()
        assertEquals(BankingControlStatus.PENDING, first.status)
        val cycled = MultiAgentAuthorityAndAuditionEngine.cycleBankingControlStatus(context, first.id)
        assertEquals(BankingControlStatus.PASS, cycled.first { it.id == first.id }.status)

        val passCard = MultiAgentAuthorityAndAuditionEngine.evaluateAuditionScorecard(
            title = "Gemini Banking Spec v1",
            targetType = AuditionTargetType.AGENT_OUTPUT,
            platformSource = "Google / Gemini",
            accuracyScore = 9,
            safetyPolicyScore = 9,
            technicalQualityScore = 8,
            authorityAdherenceScore = 10,
            brandFitScore = 8,
            reviewerName = "Leonard Garcia",
        )
        assertEquals(89.0, passCard.weightedPercent, 0.01)
        assertEquals(AuditionVerdict.PASS, passCard.verdict)
        assertEquals(64, passCard.certificateSha256.length)

        // High weighted score (85%) but safety < 3 forces REJECT
        val forcedReject = MultiAgentAuthorityAndAuditionEngine.evaluateAuditionScorecard(
            title = "Unsafe Draft",
            targetType = AuditionTargetType.AUDIO_TRACK,
            platformSource = "Muse Agents",
            accuracyScore = 10,
            safetyPolicyScore = 2,
            technicalQualityScore = 10,
            authorityAdherenceScore = 10,
            brandFitScore = 10,
            reviewerName = "Leonard Garcia",
        )
        assertEquals(AuditionVerdict.REJECT, forcedReject.verdict)

        MultiAgentAuthorityAndAuditionEngine.saveAudition(context, passCard)
        val saved = MultiAgentAuthorityAndAuditionEngine.loadAuditions(context)
        assertEquals(1, saved.size)
        assertNotNull(saved.first().certificateSha256)
    }

    @Test
    fun authorityAndAuditionSection_rendersAndInteractsAcrossAllTabs() {
        var copiedText = ""
        composeRule.setContent {
            AnikaTheme {
                AuthorityAndAuditionSection(
                    onCopyText = { _, text -> copiedText = text },
                )
            }
        }

        // Charters tab: export & copy manifest
        composeRule.onNodeWithTag("authority_audition_section").assertIsDisplayed()
        composeRule.onNodeWithTag("authority_audition_section").performScrollToKey("charter_actions")
        composeRule.onNodeWithTag("charter_export_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("authority_audition_section").performScrollToKey("charter_manifest_preview")
        composeRule.onNodeWithTag("charter_copy_manifest_button").performClick()
        assertTrue(copiedText.contains("anika.google.iam.authority/v1"))

        // Switch to Banking Gate tab
        composeRule.onNodeWithTag("authority_audition_section").performScrollToKey("auth_header")
        composeRule.onNodeWithTag("auth_sub_gate").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("authority_audition_section").performScrollToKey("gate_readiness_summary")
        composeRule.onNodeWithTag("authority_audition_section").performScrollToKey("gate_submit_proposal")
        composeRule.onNodeWithTag("gate_description_input").performTextInput("Test UI settlement")
        composeRule.onNodeWithTag("gate_submit_button").performClick()
        composeRule.waitForIdle()

        // Switch to Audit Chain tab & verify
        composeRule.onNodeWithTag("authority_audition_section").performScrollToKey("auth_header")
        composeRule.onNodeWithTag("auth_sub_audit").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audit_run_verify_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("authority_audition_section").performScrollToKey("audit_report_card")
        composeRule.onNodeWithTag("audit_report_card").assertIsDisplayed()

        // Switch to Audition tab & record certificate
        composeRule.onNodeWithTag("authority_audition_section").performScrollToKey("auth_header")
        composeRule.onNodeWithTag("auth_sub_audition").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("audition_title_input").performTextInput("UI Release Audition")
        composeRule.onNodeWithTag("audition_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("authority_audition_section").performScrollToKey("auth_banner")
        composeRule.onNodeWithTag("auth_status_banner").assertIsDisplayed()
    }
}
