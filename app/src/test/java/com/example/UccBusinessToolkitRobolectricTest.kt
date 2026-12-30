package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ucc.Article2SalesInput
import com.example.ucc.Article9ChecklistInput
import com.example.ucc.BattleOfFormsOutcome
import com.example.ucc.BusinessDocsInput
import com.example.ucc.TradeCreditInput
import com.example.ucc.UccBusinessToolkitEngine
import com.example.ucc.UccDeliveryTerm
import com.example.ui.screens.UccBusinessToolkitPanel
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UccBusinessToolkitRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun article2StatuteOfFraudsAndBattleOfFormsEvaluateAccurately() {
        val underThreshold = UccBusinessToolkitEngine.evaluateArticle2Sales(
            Article2SalesInput(orderTotalUsd = "499.99", signedWritingConfirmed = false),
        )
        assertFalse(underThreshold.statuteOfFraudsTriggered)
        assertTrue(underThreshold.statuteOfFraudsSatisfied)
        assertEquals(BattleOfFormsOutcome.CLEAN_AGREEMENT, underThreshold.battleOfFormsOutcome)

        val overThresholdUnsigned = UccBusinessToolkitEngine.evaluateArticle2Sales(
            Article2SalesInput(orderTotalUsd = "500.00", signedWritingConfirmed = false),
        )
        assertTrue(overThresholdUnsigned.statuteOfFraudsTriggered)
        assertFalse(overThresholdUnsigned.statuteOfFraudsSatisfied)

        val merchantExtra = UccBusinessToolkitEngine.evaluateArticle2Sales(
            Article2SalesInput(
                bothMerchants = true,
                acceptanceHasAdditionalTerms = true,
                materiallyAltersRisk = false,
            ),
        )
        assertEquals(BattleOfFormsOutcome.ADDITIONAL_TERMS_ENTER, merchantExtra.battleOfFormsOutcome)

        val merchantMaterialAlter = UccBusinessToolkitEngine.evaluateArticle2Sales(
            Article2SalesInput(
                bothMerchants = true,
                acceptanceHasAdditionalTerms = true,
                materiallyAltersRisk = true,
            ),
        )
        assertEquals(BattleOfFormsOutcome.ADDITIONAL_TERMS_EXCLUDED, merchantMaterialAlter.battleOfFormsOutcome)

        val conditionalAcceptance = UccBusinessToolkitEngine.evaluateArticle2Sales(
            Article2SalesInput(
                acceptanceHasAdditionalTerms = true,
                acceptanceExpresslyConditional = true,
                deliveryTerm = UccDeliveryTerm.FOB_ORIGIN,
                includeAsIsClause = true,
            ),
        )
        assertEquals(BattleOfFormsOutcome.NO_CONTRACT_WITHOUT_ASSENT, conditionalAcceptance.battleOfFormsOutcome)
        assertTrue(conditionalAcceptance.warrantyDisclaimerText.contains("MERCHANTABILITY"))
        assertTrue(conditionalAcceptance.warrantyDisclaimerText.contains("AS IS"))
        assertTrue(conditionalAcceptance.draftText.contains("UCC § 2-319(1)(a)"))
        assertFalse(conditionalAcceptance.draftText.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun article9PerfectionLinterAndDateWindowsWorkCorrectly() {
        val clean = UccBusinessToolkitEngine.evaluateArticle9Checklist(
            Article9ChecklistInput(
                debtorLegalName = "ANIKA INCORPORATED",
                collateralDescription = "All studio audio hardware, master recording drives, and proceeds thereof.",
                filingDateIso = "2026-01-15",
                possessionDateIso = "2026-01-10",
                isPmsiNonInventory = true,
            ),
        )
        assertTrue(clean.attachmentReady)
        assertTrue(clean.debtorNameIssues.isEmpty())
        assertTrue(clean.securityAgreementSufficient)
        assertTrue(clean.financingStatementSufficient)
        assertEquals("2031-01-15", clean.lapseDateIso)
        assertEquals("2030-07-15", clean.continuationOpensIso)
        assertEquals("2026-01-30", clean.pmsiDeadlineIso)
        assertFalse(clean.draftText.contains("sovereign", ignoreCase = true))

        val superGeneric = UccBusinessToolkitEngine.evaluateArticle9Checklist(
            Article9ChecklistInput(
                debtorLegalName = "Anika  DBA Studio & Co",
                collateralDescription = "All assets of debtor wherever located",
                valueGiven = true,
                debtorHasRights = false,
                authenticatedAgreement = true,
            ),
        )
        assertFalse(superGeneric.attachmentReady)
        assertTrue(superGeneric.debtorNameIssues.isNotEmpty())
        assertFalse(superGeneric.securityAgreementSufficient)
        assertTrue(superGeneric.financingStatementSufficient)
    }

    @Test
    fun tradeCreditCalculatorComputesStandard210Net30AprAndLateFee() {
        val eval = UccBusinessToolkitEngine.evaluateTradeCredit(
            TradeCreditInput(
                invoiceAmountUsd = "10000.00",
                discountPct = "2.0",
                discountDays = "10",
                netDays = "30",
                invoiceDateIso = "2026-03-01",
                lateFeeAprPct = "18.0",
                daysPastDue = "30",
            ),
        )
        // (2 / 98) * (365 / 20) * 100 = 37.244897...%
        assertEquals(37.24, eval.effectiveDiscountAprPct, 0.02)
        assertEquals(200.00, eval.discountAmountUsd, 0.01)
        assertEquals(9800.00, eval.discountedPayoffUsd, 0.01)
        assertEquals("2026-03-11", eval.discountDeadlineIso)
        assertEquals("2026-03-31", eval.netDueDateIso)
        // 10000 * 0.18 * (30 / 365) = 147.95
        assertEquals(147.95, eval.lateFeeAccruedUsd, 0.02)
        assertEquals(10147.95, eval.totalBalanceDueUsd, 0.02)
        assertEquals("2/10 Net 30", eval.termsNotation)
        assertFalse(eval.clauseDraft.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun businessDocsResolutionAndDigestAreDeterministic() {
        val input = BusinessDocsInput(
            entityLegalName = "ANIKA INCORPORATED",
            homeState = "WA",
            targetQualificationState = "CA",
            hasOutOfStateEmployees = true,
            hasRecurringInStateRevenue = true,
        )
        val first = UccBusinessToolkitEngine.evaluateBusinessDocs(input)
        val second = UccBusinessToolkitEngine.evaluateBusinessDocs(input)

        assertEquals(first.digestSha256, second.digestSha256)
        assertEquals(64, first.digestSha256.length)
        assertTrue(first.foreignQualLikelyRequired)
        assertEquals(2, first.foreignQualScore)
        assertEquals(4, first.vendorReadyCount)
        assertEquals(6, first.vendorTotalCount)
        assertFalse(first.resolutionDraftText.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun toolkitPanelSwitchesTabsAndStagesArticle2Draft() {
        var stagedTitle: String? = null
        var stagedCounterparty: String? = null
        var stagedValue: Double? = null

        composeRule.setContent {
            AnikaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    UccBusinessToolkitPanel(
                        onStageContract = { _, title, counterparty, valueUsd, _ ->
                            stagedTitle = title
                            stagedCounterparty = counterparty
                            stagedValue = valueUsd
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("ucc_business_toolkit_panel").assertIsDisplayed()

        composeRule.onNodeWithTag("ucc_biz_tab_art9").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Article 9 · Perfection, Name & Continuation Linter").assertExists()
        composeRule.onNodeWithText("2031-01-15").assertExists()

        composeRule.onNodeWithTag("ucc_biz_tab_credit").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Trade Credit & Commercial Invoice Terms").assertExists()
        composeRule.onNodeWithText("37.24%").assertExists()

        composeRule.onNodeWithTag("ucc_biz_tab_docs").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Doing Business · Authority, Vendor & Nexus Checklist").assertExists()
        composeRule.onNodeWithText("4/6").assertExists()

        composeRule.onNodeWithTag("ucc_biz_tab_art2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("art2_stage_contract_btn").performScrollTo().performClick()
        assertTrue(stagedTitle?.startsWith("Art. 2 PO:") == true)
        assertEquals("Pacific Media Partners LLC", stagedCounterparty)
        assertEquals(2500.0, stagedValue ?: 0.0, 0.01)
    }
}
