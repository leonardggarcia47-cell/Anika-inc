package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import com.example.ucc.BankComplianceAuditEngine
import com.example.ucc.BankControlEvaluation
import com.example.ucc.BankControlStatus
import com.example.ucc.PenaltyStatute
import com.example.ucc.PenaltyTier
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.BankComplianceAuditScreen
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
class BankComplianceAuditRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeBankTransport(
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
                return UccHttpResponse(forceErrorStatus, "Upstream error")
            }
            return when {
                url.contains("fdic.gov") -> UccHttpResponse(
                    200,
                    """{"data":[{"data":{"CERT":628,"NAME":"JPMorgan Chase Bank, National Association","CITY":"Columbus","STALP":"OH","BKCLASS":"N","ACTIVE":1,"ASSET":3500000000,"DEP":2400000000,"EQ":315000000,"NETINC":45000000,"ROA":1.29,"ROE":14.2}}]}""",
                )
                url.contains("consumerfinance.gov") -> UccHttpResponse(
                    200,
                    """{"hits":{"total":{"value":12450},"hits":[{"_source":{"complaint_id":"998877","date_received":"2026-12-20T00:00:00-05:00","product":"Checking or savings account","issue":"Managing an account","company":"JPMORGAN CHASE & CO.","company_response":"Closed with explanation"}}]}}""",
                )
                else -> UccHttpResponse(404, "Not found")
            }
        }
    }

    @Test
    fun fdicAndCfpbParsingAndErrorHandlingWorkHonestly() = runTest {
        val fdic = BankComplianceAuditEngine.searchFdicBanks("Chase", FakeBankTransport())
        assertTrue(fdic.success)
        assertEquals(1, fdic.banks.size)
        val bank = fdic.banks.first()
        assertEquals("628", bank.cert)
        assertEquals(9.0, bank.equityToAssetsPct, 0.01)
        assertTrue(bank.primaryRegulator.contains("OCC"))
        assertEquals("Adequate Proxy (6%-10%)", bank.screeningTier)

        val cfpb = BankComplianceAuditEngine.searchCfpbComplaints("Chase", FakeBankTransport())
        assertTrue(cfpb.success)
        assertEquals(12450L, cfpb.totalMatches)
        assertEquals(1, cfpb.complaints.size)

        val err = BankComplianceAuditEngine.searchFdicBanks("Chase", FakeBankTransport(forceErrorStatus = 503))
        assertFalse(err.success)
        assertEquals(503, err.httpStatusCode)

        assertTrue(BankComplianceAuditEngine.mapRegulatorForClass("SM").first.contains("Federal Reserve"))
        assertTrue(BankComplianceAuditEngine.mapRegulatorForClass("NM").first.contains("FDIC"))
    }

    @Test
    fun statutoryPenaltyCalculatorComputesExact2026CapsAndAssetCap() {
        val fdiaT1 = BankComplianceAuditEngine.computePenaltyEstimate(PenaltyStatute.FDIA_1818, PenaltyTier.TIER_1, 10)
        assertEquals(125_670.0, fdiaT1.estimatedMaxTotalUsd, 0.01)
        assertFalse(fdiaT1.assetCapApplied)

        // Small bank ($100M assets => 1% is $1,000,000/day, lower than $2,513,215/day Tier 3 cap)
        val fdiaT3Capped = BankComplianceAuditEngine.computePenaltyEstimate(
            statute = PenaltyStatute.FDIA_1818,
            tier = PenaltyTier.TIER_3,
            unitCount = 5,
            institutionTotalAssetsUsd = 100_000_000.0,
        )
        assertTrue(fdiaT3Capped.assetCapApplied)
        assertEquals(1_000_000.0, fdiaT3Capped.effectiveUnitCapUsd, 0.01)
        assertEquals(5_000_000.0, fdiaT3Capped.estimatedMaxTotalUsd, 0.01)

        val cfpbT2 = BankComplianceAuditEngine.computePenaltyEstimate(PenaltyStatute.CFPB_5565, PenaltyTier.TIER_2, 2)
        assertEquals(72_166.0, cfpbT2.estimatedMaxTotalUsd, 0.01)

        val bsaWillful = BankComplianceAuditEngine.computePenaltyEstimate(PenaltyStatute.BSA_5321, PenaltyTier.TIER_3, 3)
        assertEquals(858_552.0, bsaWillful.estimatedMaxTotalUsd, 0.01)

        val packet = BankComplianceAuditEngine.exportReferralPacket(
            bankName = "Test National Bank",
            fdicCert = "1234",
            primaryRegulator = "OCC",
            evaluations = mapOf("ctl_rege" to BankControlEvaluation(BankControlStatus.DEFICIENCY, "Late credit")),
            penaltyEstimate = fdiaT1,
        )
        assertTrue(packet.contains("SHA-256 Digest:"))
        assertTrue(packet.contains("1 flagged deficiency / 10 total controls"))
        assertFalse(packet.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun screenRunsLookupSwitchesTabsAndNavigatesBack() {
        var backPressed = false
        composeRule.setContent {
            AnikaTheme {
                BankComplianceAuditScreen(
                    onNavigateBack = { backPressed = true },
                    transport = FakeBankTransport(),
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bank_compliance_audit_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("bank_fdic_search_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bank_audit_list").performScrollToKey("fdic_628")
        composeRule.onNodeWithTag("bank_result_628").assertExists()

        composeRule.onNodeWithTag("bank_audit_list").performScrollToKey("bank_tabs")
        composeRule.onNodeWithTag("bank_tab_penalty").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bank_audit_list").performScrollToKey("penalty_calc_card")
        composeRule.onNodeWithTag("bank_penalty_output").assertExists()

        composeRule.onNodeWithTag("bank_audit_list").performScrollToKey("bank_tabs")
        composeRule.onNodeWithTag("bank_tab_checklist").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("10-Control Banking Audit & Regulatory Referral Packet").assertExists()

        composeRule.onNodeWithTag("bank_audit_list").performScrollToKey("bank_tabs")
        composeRule.onNodeWithTag("bank_tab_enforcement").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bank_audit_list").performScrollToKey("occ")
        composeRule.onNodeWithTag("bank_portal_occ").assertExists()

        composeRule.onNodeWithTag("bank_audit_back_btn").performClick()
        assertTrue(backPressed)
    }
}
