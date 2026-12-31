package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.RawHttpResponse
import com.example.finos.BicSubmissionMode
import com.example.finos.DiscountCollateralClass
import com.example.finos.DiscountCreditProgram
import com.example.finos.DiscountWindowAndInstrumentsEngine
import com.example.finos.GoverningInstrumentRegime
import com.example.finos.IndorsementOrTransferType
import com.example.finos.InstrumentDiscountConvention
import com.example.finos.InstrumentExchangeEvalInput
import com.example.finos.Oc10ControlStatus
import com.example.ui.components.DiscountWindowAndInstrumentsSection
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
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
class DiscountWindowAndInstrumentsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private class FakeTreasuryTransport : ConnectionHttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse {
            return RawHttpResponse(
                code = 200,
                body = """{"data":[{"record_date":"2026-11-30","security_desc":"Treasury Bills","avg_interest_rate_amt":"4.125"}]}""",
                latencyMs = 19L,
            )
        }

        override suspend fun postJson(
            url: String,
            jsonBody: String,
            headers: Map<String, String>,
        ): RawHttpResponse = RawHttpResponse(code = 405, body = "", latencyMs = 1L, error = "Method Not Allowed")
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_discount_window_instruments", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun discountWindowCalc_enforcesMarginsSecondaryAddOnAndGroupDeposit() {
        // C&I Loan under Primary Credit + ALD (weighted avg 24%)
        val primaryAld = DiscountWindowAndInstrumentsEngine.calculateDiscountWindowDraw(
            collateralClass = DiscountCollateralClass.BIC_CI_LOAN,
            program = DiscountCreditProgram.PRIMARY_CREDIT,
            bicMode = BicSubmissionMode.AUTOMATED_LOAN_DETAIL,
            fairMarketValueUsd = 1_000_000.0,
            requestedDrawUsd = 700_000.0,
            annualRatePct = 4.25,
            termDays = 30,
        )
        assertEquals(24.0, primaryAld.effectiveHaircutPct, 0.001)
        assertEquals(760_000.0, primaryAld.lendableCollateralUsd, 0.01)
        assertTrue(primaryAld.isCollateralSufficient)
        assertEquals(700_000.0 * 0.0425 * (30.0 / 360.0), primaryAld.interestAct360Usd, 0.01)
        assertEquals(64, primaryAld.packetSha256.length)

        // C&I Loan under Secondary Credit + Group Deposit (max 35% + 5% add-on = 40%)
        val secondaryGd = DiscountWindowAndInstrumentsEngine.calculateDiscountWindowDraw(
            collateralClass = DiscountCollateralClass.BIC_CI_LOAN,
            program = DiscountCreditProgram.SECONDARY_CREDIT,
            bicMode = BicSubmissionMode.GROUP_DEPOSIT,
            fairMarketValueUsd = 1_000_000.0,
            requestedDrawUsd = 700_000.0,
            annualRatePct = 4.75,
            termDays = 30,
        )
        assertEquals(40.0, secondaryGd.effectiveHaircutPct, 0.001)
        assertEquals(600_000.0, secondaryGd.lendableCollateralUsd, 0.01)
        assertFalse(secondaryGd.isCollateralSufficient)

        // US Treasury is exempt from Secondary Credit supervisory haircut add-on
        val treasurySecondary = DiscountWindowAndInstrumentsEngine.calculateDiscountWindowDraw(
            collateralClass = DiscountCollateralClass.US_TREASURY_SHORT,
            program = DiscountCreditProgram.SECONDARY_CREDIT,
            bicMode = BicSubmissionMode.AUTOMATED_LOAN_DETAIL,
            fairMarketValueUsd = 1_000_000.0,
            requestedDrawUsd = 500_000.0,
            annualRatePct = 4.75,
            termDays = 10,
        )
        assertEquals(0.0, treasurySecondary.secondaryAddOnPct, 0.001)
        assertEquals(1.5, treasurySecondary.effectiveHaircutPct, 0.001)
    }

    @Test
    fun oc10ChecklistAndTreasuryProbe_workProperly() = runBlocking {
        val controls = DiscountWindowAndInstrumentsEngine.loadOc10Controls(context)
        assertEquals(8, controls.size)
        val updated = DiscountWindowAndInstrumentsEngine.cycleOc10ControlStatus(context, controls.first().id)
        assertEquals(Oc10ControlStatus.PASS, updated.first().status)

        val probe = DiscountWindowAndInstrumentsEngine.probeTreasuryAverageRates(FakeTreasuryTransport())
        assertTrue(probe.ok)
        assertTrue(probe.summary.contains("4.125%"))
    }

    @Test
    fun instrumentDiscountAndArt3VsArt12Evaluation_areAccurate() {
        val bankDisc = DiscountWindowAndInstrumentsEngine.calculateInstrumentDiscount(
            faceValueUsd = 50_000.0,
            annualRatePct = 6.0,
            daysToMaturity = 90,
            convention = InstrumentDiscountConvention.BANK_DISCOUNT_ACT_360,
        )
        assertEquals(750.0, bankDisc.discountAmountUsd, 0.01)
        assertEquals(49_250.0, bankDisc.netProceedsUsd, 0.01)
        assertTrue(bankDisc.effectiveAnnualYieldPct > 6.0)

        val truePv = DiscountWindowAndInstrumentsEngine.calculateInstrumentDiscount(
            faceValueUsd = 50_000.0,
            annualRatePct = 6.0,
            daysToMaturity = 90,
            convention = InstrumentDiscountConvention.TRUE_PRESENT_VALUE_ACT_360,
        )
        assertTrue(truePv.netProceedsUsd > bankDisc.netProceedsUsd)

        // Paper UCC Art. 3 HDC
        val paperEval = DiscountWindowAndInstrumentsEngine.evaluateExchangeAndHdc(
            InstrumentExchangeEvalInput(
                instrumentTitle = "Paper Note",
                isPhysicalSignedWriting = true,
                hasUnconditionalPromiseOrOrder = true,
                fixedAmountOfMoney = true,
                payableOrderOrBearer = true,
                includesChoiceOfLawOrForum = true,
                hasElectronicControl = false,
                paidForValue = true,
                inGoodFaith = true,
                withoutNoticeOfDefects = true,
                accountDebtorWaivedDefenses = false,
            ),
        )
        assertEquals(GoverningInstrumentRegime.UCC_ARTICLE_3_PAPER, paperEval.regime)
        assertTrue(paperEval.qualifiesForHdcOrTakeFree)

        // Electronic 2022 UCC Art. 12 CER requires waiver of defenses for take-free
        val cerNoWaiver = DiscountWindowAndInstrumentsEngine.evaluateExchangeAndHdc(
            InstrumentExchangeEvalInput(
                instrumentTitle = "eNote Token",
                isPhysicalSignedWriting = false,
                hasUnconditionalPromiseOrOrder = true,
                fixedAmountOfMoney = true,
                payableOrderOrBearer = false,
                includesChoiceOfLawOrForum = true,
                hasElectronicControl = true,
                paidForValue = true,
                inGoodFaith = true,
                withoutNoticeOfDefects = true,
                accountDebtorWaivedDefenses = false,
            ),
        )
        assertEquals(GoverningInstrumentRegime.UCC_ARTICLE_12_CER_ELECTRONIC, cerNoWaiver.regime)
        assertFalse(cerNoWaiver.qualifiesForHdcOrTakeFree)

        val cerWithWaiver = DiscountWindowAndInstrumentsEngine.evaluateExchangeAndHdc(
            InstrumentExchangeEvalInput(
                instrumentTitle = "eNote Token",
                isPhysicalSignedWriting = false,
                hasUnconditionalPromiseOrOrder = true,
                fixedAmountOfMoney = true,
                payableOrderOrBearer = false,
                includesChoiceOfLawOrForum = true,
                hasElectronicControl = true,
                paidForValue = true,
                inGoodFaith = true,
                withoutNoticeOfDefects = true,
                accountDebtorWaivedDefenses = true,
            ),
        )
        assertTrue(cerWithWaiver.qualifiesForHdcOrTakeFree)
    }

    @Test
    fun transferChain_detectsTampering() {
        val e1 = DiscountWindowAndInstrumentsEngine.appendTransferEvent(
            context = context,
            instrumentRef = "NOTE-2026-001",
            transferType = IndorsementOrTransferType.SPECIAL,
            fromParty = "Maker Corp",
            toParty = "Anika Inc.",
            considerationUsd = 50_000.0,
            memo = "Initial issue",
        )
        assertTrue(e1.isSuccess)
        val e2 = DiscountWindowAndInstrumentsEngine.appendTransferEvent(
            context = context,
            instrumentRef = "NOTE-2026-001",
            transferType = IndorsementOrTransferType.BLANK,
            fromParty = "Anika Inc.",
            toParty = "IgnoredForBlank",
            considerationUsd = 49_250.0,
            memo = "Blank indorsement",
        )
        assertTrue(e2.isSuccess)
        assertEquals("Bearer", e2.getOrNull()?.toParty)
        assertTrue(DiscountWindowAndInstrumentsEngine.verifyTransferChain(context).isIntact)

        // Tamper entry 0
        val prefs = context.getSharedPreferences("anika_discount_window_instruments", Context.MODE_PRIVATE)
        val arr = JSONArray(prefs.getString("instrument_exchange_chain_json", "[]"))
        arr.getJSONObject(0).put("considerationUsd", 999999.0)
        prefs.edit().putString("instrument_exchange_chain_json", arr.toString()).commit()

        val broken = DiscountWindowAndInstrumentsEngine.verifyTransferChain(context)
        assertFalse(broken.isIntact)
        assertEquals(0, broken.brokenAtIndex)
    }

    @Test
    fun discountWindowSection_navigatesAndPerformsActionsAcrossAllTabs() {
        var copiedJson = ""
        composeRule.setContent {
            AnikaTheme {
                DiscountWindowAndInstrumentsSection(
                    onCopyText = { _, text -> copiedJson = text },
                    onOpenUrl = {},
                    transport = FakeTreasuryTransport(),
                )
            }
        }

        // Window Calc tab
        composeRule.onNodeWithTag("discount_instruments_section").assertIsDisplayed()
        composeRule.onNodeWithTag("discount_instruments_section").performScrollToKey("dw_calc_result")
        composeRule.onNodeWithTag("dw_save_packet_button").performClick()
        composeRule.onNodeWithTag("dw_copy_packet_button").performClick()
        assertTrue(copiedJson.contains("anika.discountwindow.draft/v1"))

        // OC-10 / BIC tab
        composeRule.onNodeWithTag("discount_instruments_section").performScrollToKey("dw_header")
        composeRule.onNodeWithTag("dw_sub_bic").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dw_probe_rates_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dw_status_banner").assertIsDisplayed()

        // Note Exchange tab
        composeRule.onNodeWithTag("discount_instruments_section").performScrollToKey("dw_header")
        composeRule.onNodeWithTag("dw_sub_exchange").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("inst_discount_result").assertIsDisplayed()
        composeRule.onNodeWithTag("discount_instruments_section").performScrollToKey("dw_hdc_evaluator_card")
        composeRule.onNodeWithTag("dw_hdc_evaluator_card").assertIsDisplayed()

        // Chain Ledger tab
        composeRule.onNodeWithTag("discount_instruments_section").performScrollToKey("dw_header")
        composeRule.onNodeWithTag("dw_sub_ledger").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tx_append_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tx_verify_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dw_status_banner").assertIsDisplayed()
    }
}
