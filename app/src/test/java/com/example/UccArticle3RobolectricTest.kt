package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.data.model.BusinessContractEntity
import com.example.data.model.OnchainDeploymentRecord
import com.example.nexus.UccArticle3DraftInput
import com.example.nexus.UccArticle3Engine
import com.example.nexus.UccArticle3InstrumentType
import com.example.nexus.UccBillSubtype
import com.example.nexus.UccPromissoryNoteTemplate
import com.example.ui.screens.UccArticle3Panel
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
class UccArticle3RobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun promissoryNoteEvaluatesAllNegotiabilityElementsAndDraftText() {
        val eval = UccArticle3Engine.evaluateInstrument(
            UccArticle3DraftInput(
                instrumentType = UccArticle3InstrumentType.PROMISSORY_NOTE,
                makerOrDrawer = "ANIKA INCORPORATED",
                payeeName = "Horizon Capital LLC",
                principalAmountUsd = "25000.00",
                interestRatePct = "6.50",
                termMonths = "12",
            ),
        )

        assertTrue(eval.isNegotiableArt3Candidate)
        assertFalse(eval.isExcludedMoneyRecord)
        assertEquals(25000.0, eval.principalUsd, 0.01)
        assertNotNull(eval.amortization)
        assertEquals(12, eval.amortization?.termMonths)
        assertTrue(eval.checklist.all { it.satisfied })
        assertTrue(eval.fullDraftText.contains("UCC ARTICLE 3"))
        assertTrue(eval.fullDraftText.contains("UCC § 3-412"))

        val invalidMakerEval = UccArticle3Engine.evaluateInstrument(
            UccArticle3DraftInput(
                instrumentType = UccArticle3InstrumentType.PROMISSORY_NOTE,
                makerOrDrawer = "",
                principalAmountUsd = "0",
            ),
        )
        assertFalse(invalidMakerEval.isNegotiableArt3Candidate)
    }

    @Test
    fun promissoryNoteTemplatesComputeAmortizationAndNegotiabilityFlags() {
        val balloonEval = UccArticle3Engine.evaluateInstrument(
            UccArticle3DraftInput(
                instrumentType = UccArticle3InstrumentType.PROMISSORY_NOTE,
                noteTemplate = UccPromissoryNoteTemplate.BALLOON_MATURITY,
                principalAmountUsd = "12000.00",
                interestRatePct = "6.00",
                termMonths = "6",
            ),
        )
        assertTrue(balloonEval.isNegotiableArt3Candidate)
        val balloonAmort = balloonEval.amortization!!
        // 12000 * 6% / 12 = $60/mo interest-only; total interest = $360; total repayment = $12360
        assertEquals(60.0, balloonAmort.monthlyPaymentUsd, 0.01)
        assertEquals(360.0, balloonAmort.totalInterestUsd, 0.01)
        assertEquals(12360.0, balloonAmort.totalScheduledRepaymentUsd, 0.01)

        val demandEval = UccArticle3Engine.evaluateInstrument(
            UccArticle3DraftInput(
                instrumentType = UccArticle3InstrumentType.PROMISSORY_NOTE,
                noteTemplate = UccPromissoryNoteTemplate.UNSECURED_DEMAND,
                principalAmountUsd = "5000.00",
                interestRatePct = "0.00",
                termMonths = "0",
            ),
        )
        assertTrue(demandEval.isNegotiableArt3Candidate)
        assertEquals(5000.0, demandEval.amortization?.totalScheduledRepaymentUsd ?: 0.0, 0.01)

        val securedIpEval = UccArticle3Engine.evaluateInstrument(
            UccArticle3DraftInput(
                instrumentType = UccArticle3InstrumentType.PROMISSORY_NOTE,
                noteTemplate = UccPromissoryNoteTemplate.SECURED_IP_COLLATERAL,
                principalAmountUsd = "10000.00",
                interestRatePct = "5.50",
                termMonths = "12",
            ),
        )
        assertTrue(securedIpEval.isNegotiableArt3Candidate)
        assertTrue(securedIpEval.fullDraftText.contains("SECURED IP COLLATERAL"))

        // Convertible note carries a non-monetary conversion undertaking flagged under UCC § 3-106
        val convertibleEval = UccArticle3Engine.evaluateInstrument(
            UccArticle3DraftInput(
                instrumentType = UccArticle3InstrumentType.PROMISSORY_NOTE,
                noteTemplate = UccPromissoryNoteTemplate.CONVERTIBLE_REVENUE,
                principalAmountUsd = "50000.00",
                interestRatePct = "4.00",
                termMonths = "24",
            ),
        )
        assertFalse(convertibleEval.isNegotiableArt3Candidate)
        assertTrue(convertibleEval.checklist.any { it.citation.contains("3-106") && !it.satisfied })
    }

    @Test
    fun billOfExchangeEnforcesDraweeAndAcceptanceRule() {
        val eval = UccArticle3Engine.evaluateInstrument(
            UccArticle3DraftInput(
                instrumentType = UccArticle3InstrumentType.BILL_OF_EXCHANGE,
                makerOrDrawer = "ANIKA INCORPORATED",
                draweeName = "JPMorgan Chase Bank, N.A.",
                payeeName = "Studio Partner LLC",
                principalAmountUsd = "15000.00",
                billSubtype = UccBillSubtype.TIME_DRAFT_ACCEPTANCE,
            ),
        )

        assertTrue(eval.isNegotiableArt3Candidate)
        assertTrue(eval.fullDraftText.contains("BILL OF EXCHANGE / DRAFT"))
        assertTrue(eval.fullDraftText.contains("3-409"))
        assertTrue(eval.legalStatusNotice.contains("Acceptance"))

        val missingDrawee = UccArticle3Engine.evaluateInstrument(
            UccArticle3DraftInput(
                instrumentType = UccArticle3InstrumentType.BILL_OF_EXCHANGE,
                draweeName = "",
            ),
        )
        assertFalse(missingDrawee.isNegotiableArt3Candidate)
    }

    @Test
    fun federalReserveNoteDistinguishesLegalTenderAndUcc3102Exclusion() {
        val eval = UccArticle3Engine.evaluateInstrument(
            UccArticle3DraftInput(
                instrumentType = UccArticle3InstrumentType.FEDERAL_RESERVE_NOTE,
                principalAmountUsd = "5000.00",
            ),
        )

        assertTrue(eval.isExcludedMoneyRecord)
        assertFalse(eval.isNegotiableArt3Candidate)
        assertTrue(eval.fullDraftText.contains("12 U.S.C. § 411"))
        assertTrue(eval.fullDraftText.contains("31 U.S.C. § 5103"))
        assertTrue(eval.fullDraftText.contains("UCC § 3-102(a)"))
        assertTrue(eval.fullDraftText.contains("UCC § 3-310"))
    }

    @Test
    fun buildLiveSettlementTxSpecEncodesPromissoryNoteAndBillAndValidatesInputs() {
        val noteSpecResult = UccArticle3Engine.buildLiveSettlementTxSpec(
            input = UccArticle3DraftInput(
                instrumentType = UccArticle3InstrumentType.PROMISSORY_NOTE,
                noteTemplate = UccPromissoryNoteTemplate.FIXED_TERM_INSTALLMENT,
                makerOrDrawer = "ANIKA INCORPORATED",
                payeeName = "Counterparty LLC",
                principalAmountUsd = "10000.00",
            ),
            recipientAddress = "0x1111111111111111111111111111111111111111",
            ethAmountDecimal = "0.01",
            ethUsdPrice = 3000.0,
        )
        assertTrue(noteSpecResult.isSuccess)
        val noteSpec = noteSpecResult.getOrThrow()
        assertEquals("0x1111111111111111111111111111111111111111", noteSpec.targetAddress)
        assertEquals(30.0, noteSpec.estimatedUsd, 0.01)
        assertTrue(noteSpec.calldataHex.startsWith("0x"))
        assertTrue(noteSpec.valueWeiHex.startsWith("0x"))

        val billSpecResult = UccArticle3Engine.buildLiveSettlementTxSpec(
            input = UccArticle3DraftInput(
                instrumentType = UccArticle3InstrumentType.BILL_OF_EXCHANGE,
                billSubtype = UccBillSubtype.SIGHT_DRAFT,
                makerOrDrawer = "ANIKA INCORPORATED",
                draweeName = "Mercury Bank",
                payeeName = "Vendor Corp",
                principalAmountUsd = "2500.00",
            ),
            recipientAddress = "0x2222222222222222222222222222222222222222",
            ethAmountDecimal = "0.0",
            ethUsdPrice = 2500.0,
        )
        assertTrue(billSpecResult.isSuccess)
        assertEquals("0x0", billSpecResult.getOrThrow().valueWeiHex)

        val invalidAddr = UccArticle3Engine.buildLiveSettlementTxSpec(
            input = UccArticle3DraftInput(instrumentType = UccArticle3InstrumentType.PROMISSORY_NOTE),
            recipientAddress = "not-an-address",
            ethAmountDecimal = "0.01",
            ethUsdPrice = 2500.0,
        )
        assertTrue(invalidAddr.isFailure)

        val frnRejected = UccArticle3Engine.buildLiveSettlementTxSpec(
            input = UccArticle3DraftInput(instrumentType = UccArticle3InstrumentType.FEDERAL_RESERVE_NOTE),
            recipientAddress = "0x1111111111111111111111111111111111111111",
            ethAmountDecimal = "0.01",
            ethUsdPrice = 2500.0,
        )
        assertTrue(frnRejected.isFailure)
    }

    @Test
    fun uccArticle3PanelSelectsTemplatesDisplaysTrackingLedgerAndDispatchesLiveTxs() {
        var stagedType: String? = null
        var stagedTitle: String? = null
        val dispatchedInstruments = mutableListOf<UccArticle3InstrumentType>()
        val dispatchedTemplates = mutableListOf<UccPromissoryNoteTemplate>()
        val dispatchedRecipients = mutableListOf<String>()

        val sampleContract = BusinessContractEntity(
            contractId = "c_ucc_1",
            contractType = "UCC Art. 3 — Promissory Note",
            title = "UCC Art. 3 Balloon Maturity ($10,000.00)",
            counterpartyName = "Apex Treasury",
            counterpartyVerified = true,
            effectiveDateUtc = "2026-12-10T00:00:00Z",
            expirationDateUtc = "2027-06-10T00:00:00Z",
            valueUsd = 10000.0,
            paymentTerms = "Definite Time",
            clausesSummary = "Balloon note",
            obligationsCsv = "Principal:$10000",
            riskScore = 15,
            riskNotes = "Standard UCC Art. 3 terms",
            lifecycleStage = "DRAFT",
            ownerApproved = false,
            eSignatureProviderStatus = "LOCAL_SIGNED_DIGEST",
            signedDigestSha256 = "abc123",
            amendmentCount = 0,
            linkedRecordIdsCsv = "",
            updatedAtUtc = "2026-12-10T00:00:00Z",
            updatedAtEpochMs = 1L,
        )
        val sampleTx = OnchainDeploymentRecord(
            id = "ucc3_tx_1",
            recordType = "UCC_ART3_SETTLEMENT",
            title = "Promissory Note: Horizon Note",
            contractOrTokenAddress = "0x3333333333333333333333333333333333333333",
            txHashOrSignature = "0xdeadbeef1234567890",
            chainId = 8453L,
            amountLabel = "0.005 ETH",
            status = "SUBMITTED_ONCHAIN",
            timestampUtc = "2026-12-10T00:00:00Z",
            createdAtEpochMs = 1L,
        )

        composeRule.setContent {
            AnikaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    UccArticle3Panel(
                        onStageUccContract = { contractType, title, _, _, _ ->
                            stagedType = contractType
                            stagedTitle = title
                        },
                        trackedContracts = listOf(sampleContract),
                        trackedOnchainTxs = listOf(sampleTx),
                        linkedWalletAddress = "0x9999999999999999999999999999999999999999",
                        ethUsdPrice = 3000.0,
                        onDispatchLiveTx = { draft, recipient, _, _, _, _, _ ->
                            dispatchedInstruments.add(draft.instrumentType)
                            dispatchedTemplates.add(draft.noteTemplate)
                            dispatchedRecipients.add(recipient)
                        },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("ucc_article_3_panel").assertIsDisplayed()

        // 1. Select Balloon Maturity template and verify amortization summary
        composeRule.onNodeWithTag("ucc3_template_balloon_maturity").performScrollTo().performClick()
        composeRule.onNodeWithTag("ucc3_amortization_summary").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("balloon at maturity", substring = true).onFirst().assertIsDisplayed()

        // 2. Dispatch live tx using Promissory Note
        composeRule.onNodeWithTag("ucc3_live_tx_recipient_input").performScrollTo()
            .performTextReplacement("0x4444444444444444444444444444444444444444")
        composeRule.onNodeWithTag("ucc3_run_live_tx_btn").performScrollTo().performClick()
        assertEquals(listOf(UccArticle3InstrumentType.PROMISSORY_NOTE), dispatchedInstruments)
        assertEquals(listOf(UccPromissoryNoteTemplate.BALLOON_MATURITY), dispatchedTemplates)
        assertEquals(listOf("0x4444444444444444444444444444444444444444"), dispatchedRecipients)

        // 3. Switch to Bill of Exchange and dispatch live tx
        composeRule.onNodeWithText("UCC ARTICLE 3 — NEGOTIABLE INSTRUMENTS", substring = true).performScrollTo()
        composeRule.onNodeWithTag("ucc3_tab_bill_of_exchange").performScrollTo().performClick()
        composeRule.onNodeWithTag("ucc3_drawee_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ucc3_run_live_tx_btn").performScrollTo().performClick()
        assertEquals(
            listOf(UccArticle3InstrumentType.PROMISSORY_NOTE, UccArticle3InstrumentType.BILL_OF_EXCHANGE),
            dispatchedInstruments,
        )

        // 4. Verify tracking ledger displays persisted contracts and live tx hashes
        composeRule.onNodeWithTag("ucc3_tracked_tx_ucc3_tx_1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ucc3_tracked_contract_c_ucc_1").performScrollTo().assertIsDisplayed()

        // 5. Switch to Federal Reserve Note and stage classification record
        composeRule.onNodeWithText("UCC ARTICLE 3 — NEGOTIABLE INSTRUMENTS", substring = true).performScrollTo()
        composeRule.onNodeWithTag("ucc3_tab_federal_reserve_note").performScrollTo().performClick()
        composeRule.onNodeWithTag("ucc3_frn_district_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ucc3_toggle_draft_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("ucc3_draft_preview").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ucc3_stage_draft_btn").performScrollTo().performClick()
        assertEquals("UCC Art. 3 / 31 U.S.C. § 5103 — FRN Settlement", stagedType)
        assertTrue(stagedTitle?.contains("31 U.S.C. § 5103") == true)
    }
}
