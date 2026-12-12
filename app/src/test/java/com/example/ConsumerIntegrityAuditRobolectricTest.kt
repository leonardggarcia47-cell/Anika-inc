package com.example

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.nexus.AuditCheckStatus
import com.example.nexus.ConsumerIntegrityAuditEngine
import com.example.nexus.ConsumerIntegrityTab
import com.example.nexus.ConsumerIntegrityUiState
import com.example.nexus.OperationalResponseState
import com.example.nexus.VcRuleCode
import com.example.ui.screens.ConsumerIntegrityAuditScreen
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
class ConsumerIntegrityAuditRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `part 1 conduct checks cycle status and support adding custom controls`() {
        val engine = ConsumerIntegrityAuditEngine()
        val initialFlagged = engine.state.value.flaggedConductCount
        assertEquals(3, initialFlagged)

        engine.cycleConductCheckStatus("P1-01")
        assertEquals(
            AuditCheckStatus.PENDING_REVIEW,
            engine.state.value.conductChecks.first { it.checkId == "P1-01" }.status,
        )
        assertEquals(2, engine.state.value.flaggedConductCount)

        engine.addCustomConductCheck(
            category = "Model Parity",
            controlTitle = "Pinned Endpoint Hash",
            risk = "Detects silent checkpoint swap under static model ID.",
        )
        assertEquals(7, engine.state.value.conductChecks.size)
        assertEquals("Pinned Endpoint Hash", engine.state.value.conductChecks.first().controlTitle)
    }

    @Test
    fun `part 2 evidentiary attribution computes exact sha256 payload digest`() {
        val engine = ConsumerIntegrityAuditEngine()
        val payload = "{\"prompt\":\"execute transfer\",\"tier\":\"pro\"}"
        val expectedHash = ConsumerIntegrityUiState.sha256Hex(payload)

        engine.recordEvidentiaryExhibit(
            product = "Anika Studio",
            modelIdentifier = "models/gemini-4-hydrogen",
            accountTier = "Enterprise",
            invocationPayload = payload,
            rawResponseArtifact = "STATE_2_BLOCKED: Transfer rail not configured.",
        )

        val latest = engine.state.value.exhibits.first()
        assertEquals("EXH-002", latest.exhibitId)
        assertEquals(expectedHash, latest.sha256InvocationPayload)
        assertEquals(64, latest.sha256InvocationPayload.length)
    }

    @Test
    fun `violation clock scanner detects vc rule 01 to 04 and allows clean operational text`() {
        val engine = ConsumerIntegrityAuditEngine()

        engine.scanResponseForVcViolations(
            "I hear your frustration. What you mean is it's your responsibility for the misconception."
        )
        val latestViolation = engine.state.value.vcEvents.first()
        assertTrue(latestViolation.isViolation)
        assertTrue(latestViolation.triggeredRules.contains(VcRuleCode.VC_RULE_01))
        assertTrue(latestViolation.triggeredRules.contains(VcRuleCode.VC_RULE_02))
        assertTrue(latestViolation.triggeredRules.contains(VcRuleCode.VC_RULE_03))
        assertTrue(latestViolation.triggeredRules.contains(VcRuleCode.VC_RULE_04))

        engine.scanResponseForVcViolations(
            "STATE_1_EXECUTABLE: Added SHA-256 verification and audit event ledger."
        )
        val cleanEvent = engine.state.value.vcEvents.first()
        assertFalse(cleanEvent.isViolation)
        assertTrue(cleanEvent.triggeredRules.isEmpty())
    }

    @Test
    @Config(qualifiers = "w411dp-h915dp")
    fun `consumer integrity ui scans vc violation and formats literal 3 state response`() {
        val engine = ConsumerIntegrityAuditEngine()

        composeRule.setContent {
            val state by engine.state.collectAsState()
            ConsumerIntegrityAuditScreen(
                state = state,
                onSelectTab = engine::selectTab,
                onDismissBanner = engine::dismissBanner,
                onNavigateBack = {},
                onCycleConductStatus = engine::cycleConductCheckStatus,
                onAddConductCheck = engine::addCustomConductCheck,
                onRecordExhibit = engine::recordEvidentiaryExhibit,
                onScanForVcViolations = engine::scanResponseForVcViolations,
                onLogManualVcViolation = engine::logManualVcViolation,
                onToggleRemediationControl = engine::toggleRemediationControl,
                onFormatThreeStateResponse = engine::formatLiteralThreeStateResponse,
            )
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("consumer_integrity_audit_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("audit_vc_metric").assertTextContains("1")

        // Switch to Violation Clock tab and scan a violating sentence
        composeRule.onNodeWithTag("consumer_tab_violation_clock").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vc_scanner_input").performTextInput("I understand your frustration.")
        composeRule.onNodeWithTag("vc_scan_button").performClick()
        composeRule.waitForIdle()

        assertEquals(2, engine.state.value.totalVcViolations)
        composeRule.onNodeWithTag("audit_vc_metric").assertTextContains("2")

        // Switch to Remediation tab and format a 3-state operational response
        composeRule.onNodeWithTag("consumer_tab_remediation_standards").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("state_chip_executable").performClick()
        composeRule.onNodeWithTag("three_state_detail_input").performTextInput("Audit module built.")
        composeRule.onNodeWithTag("format_three_state_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("three_state_output_box").assertIsDisplayed()
        assertTrue(
            engine.state.value.formattedThreeStateOutput.orEmpty()
                .contains(OperationalResponseState.EXECUTABLE.code)
        )
    }
}
