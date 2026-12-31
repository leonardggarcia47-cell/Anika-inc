package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.test.core.app.ApplicationProvider
import com.example.finos.IpBankAssetClass
import com.example.finos.IpBankControlStatus
import com.example.finos.IpBankingSystemEngine
import com.example.ui.components.IpBankingSystemSection
import com.example.ui.theme.AnikaTheme
import org.json.JSONArray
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
class IpBankingSystemRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_ip_banking_system", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun reliefFromRoyaltyValuation_computesPresentValueAndMaxLoan() {
        val result = IpBankingSystemEngine.calculateReliefFromRoyalty(
            assetClass = IpBankAssetClass.MUSIC_CATALOG,
            annualAttributableRevenueUsd = 200_000.0,
            royaltyRatePct = 18.0,
            usefulLifeYears = 7,
            growthRatePct = 3.0,
            taxRatePct = 21.0,
            waccDiscountRatePct = 12.0,
            obsolescenceHaircutPct = 10.0,
        )
        assertEquals(7, result.yearlyFlows.size)
        assertTrue(result.indicatedFairValueUsd > 100_000.0)
        assertEquals(result.indicatedFairValueUsd * 0.40, result.maxBankableLoanUsd, 0.01)
        assertEquals(64, result.valuationSha256.length)
    }

    @Test
    fun royaltyWaterfall_computesDscrAndAllocatesCashSweep() {
        val strong = IpBankingSystemEngine.calculateRoyaltyFacilityWaterfall(
            principalUsd = 100_000.0,
            annualInterestRatePct = 9.5,
            termMonths = 60,
            expectedAnnualRoyaltyUsd = 50_000.0,
            servicingFeePctOfRoyalty = 3.0,
            reserveSweepPctOfExcess = 25.0,
        )
        assertTrue(strong.dscrRatio >= 1.50)
        assertTrue(strong.dscrRating.startsWith("STRONG"))
        assertTrue(strong.monthlyReserveSweepUsd > 0.0)
        assertTrue(strong.monthlyBorrowerResidualUsd > 0.0)

        val deficient = IpBankingSystemEngine.calculateRoyaltyFacilityWaterfall(
            principalUsd = 100_000.0,
            annualInterestRatePct = 12.0,
            termMonths = 24,
            expectedAnnualRoyaltyUsd = 20_000.0,
            servicingFeePctOfRoyalty = 5.0,
            reserveSweepPctOfExcess = 25.0,
        )
        assertTrue(deficient.dscrRatio < 1.0)
        assertTrue(deficient.dscrRating.startsWith("DEFICIENT"))
    }

    @Test
    fun dualPerfectionAudit_flagsCopyrightPreemptionPatentUsptoAndMusicLod() {
        val copyPreempt = IpBankingSystemEngine.evaluateDualPerfection(
            assetClass = IpBankAssetClass.REGISTERED_COPYRIGHT,
            ucc1Filed = true,
            uscoRecorded = false,
            usptoRecorded = false,
            proLockboxLodExecuted = false,
        )
        assertFalse(copyPreempt.isFullyPerfected)
        assertEquals("HIGH_PREEMPTION_RISK", copyPreempt.riskRating)

        val musicComplete = IpBankingSystemEngine.evaluateDualPerfection(
            assetClass = IpBankAssetClass.MUSIC_CATALOG,
            ucc1Filed = true,
            uscoRecorded = true,
            usptoRecorded = false,
            proLockboxLodExecuted = true,
        )
        assertTrue(musicComplete.isFullyPerfected)
        assertEquals("FULLY_PERFECTED", musicComplete.riskRating)

        val patentGap = IpBankingSystemEngine.evaluateDualPerfection(
            assetClass = IpBankAssetClass.PATENT,
            ucc1Filed = true,
            uscoRecorded = false,
            usptoRecorded = false,
            proLockboxLodExecuted = false,
        )
        assertFalse(patentGap.isFullyPerfected)
        assertEquals("PARTIAL_PERFECTION_GAP", patentGap.riskRating)
    }

    @Test
    fun controlsAndTermSheetHashChain_persistAndDetectTamper() {
        val controls = IpBankingSystemEngine.loadControls(context)
        assertEquals(8, controls.size)
        val cycled = IpBankingSystemEngine.cycleControlStatus(context, controls.first().id)
        assertEquals(IpBankControlStatus.PASS, cycled.first().status)

        val valRes = IpBankingSystemEngine.calculateReliefFromRoyalty(
            IpBankAssetClass.MUSIC_CATALOG, 250_000.0, 18.0, 7, 3.0, 21.0, 12.0, 10.0,
        )
        val wfRes = IpBankingSystemEngine.calculateRoyaltyFacilityWaterfall(
            100_000.0, 9.5, 60, 45_000.0, 3.0, 25.0,
        )
        val perfRes = IpBankingSystemEngine.evaluateDualPerfection(
            IpBankAssetClass.MUSIC_CATALOG, true, true, false, true,
        )
        IpBankingSystemEngine.saveTermSheet(context, "Garcia Sounds Senior Facility", valRes, wfRes, perfRes)
        assertTrue(IpBankingSystemEngine.verifyTermSheetChain(context).first)

        // Tamper entry 0
        val prefs = context.getSharedPreferences("anika_ip_banking_system", Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("ip_bank_term_sheets_json", "[]"))
        arr.getJSONObject(0).put("proposedFacilityUsd", 999999.0)
        prefs.edit().putString("ip_bank_term_sheets_json", arr.toString()).commit()
        assertFalse(IpBankingSystemEngine.verifyTermSheetChain(context).first)
    }

    @Test
    fun ipBankingSection_navigatesAcrossAllTabsAndSavesTermSheet() {
        composeRule.setContent {
            AnikaTheme {
                IpBankingSystemSection(
                    onCopyText = { _, _ -> },
                    onOpenUrl = {},
                )
            }
        }

        composeRule.onNodeWithTag("ip_banking_section").assertIsDisplayed()
        composeRule.onNodeWithTag("ip_banking_section").performScrollToKey("ipb_val_result")
        composeRule.onNodeWithTag("ipb_val_result_card").assertIsDisplayed()

        composeRule.onNodeWithTag("ip_banking_section").performScrollToKey("ipb_header")
        composeRule.onNodeWithTag("ipb_sub_waterfall").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ip_banking_section").performScrollToKey("ipb_wf_result")
        composeRule.onNodeWithTag("ipb_wf_result_card").assertIsDisplayed()

        composeRule.onNodeWithTag("ip_banking_section").performScrollToKey("ipb_header")
        composeRule.onNodeWithTag("ipb_sub_perfection").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ipb_perfection_card").assertIsDisplayed()

        composeRule.onNodeWithTag("ip_banking_section").performScrollToKey("ipb_header")
        composeRule.onNodeWithTag("ipb_sub_ledger").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ipb_save_termsheet_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ipb_verify_chain_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ip_banking_section").performScrollToKey("ipb_banner")
        composeRule.onNodeWithTag("ipb_status_banner").assertIsDisplayed()
    }
}
