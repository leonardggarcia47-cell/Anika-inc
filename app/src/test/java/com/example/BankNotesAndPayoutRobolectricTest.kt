package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.banknotes.BankNoteInstrument
import com.example.banknotes.BankNoteKind
import com.example.banknotes.BankNotesAndPayoutEngine
import com.example.banknotes.FedReserveDistrict
import com.example.banknotes.PayoutCategory
import com.example.banknotes.PayoutItem
import com.example.banknotes.PayoutRail
import com.example.banknotes.PayoutStatus
import com.example.bridge.sha256Hex
import com.example.ui.components.BankNotesAndPayoutSection
import com.example.ui.theme.AnikaTheme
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
class BankNotesAndPayoutRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_bank_notes_payout_prefs", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun bankNotesEngine_auditsAndPricesNotesCorrectly() {
        val notes = BankNotesAndPayoutEngine.loadBankNotes(context)
        assertEquals(4, notes.size)

        val frn = notes.first { it.noteKind == BankNoteKind.FEDERAL_RESERVE_DEMAND_NOTE }
        val frnAudit = BankNotesAndPayoutEngine.auditBankNote(frn)
        assertTrue(frnAudit.isLegallyNegotiable)
        assertTrue(frnAudit.statutoryCitations.any { it.contains("12 U.S.C. §") })
        assertTrue(frnAudit.statutoryCitations.any { it.contains("31 U.S.C. § 5103") })
        assertEquals(64, frnAudit.reportSha256.length)
        assertFalse(frnAudit.complianceFindings.joinToString(" ").contains("sovereign", ignoreCase = true))

        val comm = notes.first { it.noteKind == BankNoteKind.COMMERCIAL_BANK_PROMISSORY_NOTE }
        val commAudit = BankNotesAndPayoutEngine.auditBankNote(comm, discountRatePct = 5.0)
        assertTrue(commAudit.presentValueUsd < comm.faceValueUsd)
        assertTrue(commAudit.discountMarginUsd > 0.0)

        val customNote = BankNoteInstrument(
            id = "NOTE-CUSTOM-001",
            noteKind = BankNoteKind.COMMERCIAL_BANK_PROMISSORY_NOTE,
            seriesYear = "2026",
            serialNumber = "BNY-7711",
            district = FedReserveDistrict.NEW_YORK_2B,
            faceValueUsd = 300000.0,
            issuerBankName = "The Bank of New York Mellon",
            payeeOrBearer = "ANIKA INCORPORATED",
            annualInterestRatePct = 4.75,
            issueDateIso = "2026-12-30",
            maturityDateIso = "2027-12-30",
            isNegotiable = true,
            status = "ACTIVE",
            provenanceSha256 = sha256Hex("NOTE-CUSTOM-001|300000.0"),
        )
        val updatedNotes = BankNotesAndPayoutEngine.saveBankNote(context, customNote)
        assertEquals(5, updatedNotes.size)
        assertTrue(updatedNotes.any { it.id == "NOTE-CUSTOM-001" })
    }

    @Test
    fun payoutEngine_calculatesNetAndManagesBatches() {
        val (gross, withholding, net) = BankNotesAndPayoutEngine.calculateNetPayout(100000.0, 5.0)
        assertEquals(100000.0, gross, 0.001)
        assertEquals(5000.0, withholding, 0.001)
        assertEquals(95000.0, net, 0.001)

        val item1 = PayoutItem(
            id = "PAY-T1",
            batchId = "",
            recipientName = "Garcia Sounds Creator",
            recipientAccountOrAddress = "RTN: 021000021 / ACC: 991823",
            rail = PayoutRail.FEDNOW_INSTANT,
            category = PayoutCategory.CREATOR_ROYALTY,
            grossAmountUsd = 50000.0,
            withholdingUsd = 2500.0,
            netAmountUsd = 47500.0,
            purposeMemo = "Audio Track Royalties",
            iso20022MessageId = "ISO-T1",
            status = PayoutStatus.PENDING_APPROVAL,
            settledAtUtc = null,
            receiptSha256 = sha256Hex("PAY-T1|47500.0"),
        )

        val batch = BankNotesAndPayoutEngine.createPayoutBatch(
            context = context,
            title = "Test Settlement Run",
            fundingNoteId = "NOTE-FRN-2026-001",
            rail = PayoutRail.FEDNOW_INSTANT,
            items = listOf(item1),
            makerUserId = "maker@anikainc.com",
        )

        assertEquals(PayoutStatus.PENDING_APPROVAL, batch.status)
        assertEquals(50000.0, batch.totalGrossUsd, 0.001)
        assertEquals(47500.0, batch.totalNetUsd, 0.001)
        assertEquals(1, batch.itemCount)

        val (settledBatch, settledItems) = BankNotesAndPayoutEngine.authorizeAndSettleBatch(
            context = context,
            batchId = batch.batchId,
            checkerUserId = "checker@anikainc.com",
        )

        assertEquals(PayoutStatus.SETTLED, settledBatch.status)
        assertEquals("checker@anikainc.com", settledBatch.checkerUserId)
        assertEquals(1, settledItems.size)
        assertEquals(PayoutStatus.SETTLED, settledItems[0].status)
        assertNotNull(settledItems[0].settledAtUtc)
    }

    @Test
    fun iso20022_generatesCompliantPacs008Message() {
        val item = PayoutItem(
            id = "PAY-ISO-1",
            batchId = "BATCH-ISO",
            recipientName = "Leonard Garcia Trust",
            recipientAccountOrAddress = "RTN: 021000021 / ACC: 110022",
            rail = PayoutRail.FEDNOW_INSTANT,
            category = PayoutCategory.CREATOR_ROYALTY,
            grossAmountUsd = 120000.0,
            withholdingUsd = 6000.0,
            netAmountUsd = 114000.0,
            purposeMemo = "Master Sound Catalog Licensing",
            iso20022MessageId = "MSG-001",
            status = PayoutStatus.AUTHORIZED,
            settledAtUtc = null,
            receiptSha256 = sha256Hex("PAY-ISO-1"),
        )

        val iso = BankNotesAndPayoutEngine.generateIso20022Pacs008(item)
        assertTrue(iso.xmlPayloadSnippet.contains("urn:iso:std:iso:20022:tech:xsd:pacs.008.001.08"))
        assertTrue(iso.xmlPayloadSnippet.contains("<Dbtr><Nm>ANIKA INCORPORATED</Nm></Dbtr>"))
        assertTrue(iso.xmlPayloadSnippet.contains("<Cdtr><Nm>Leonard Garcia Trust</Nm></Cdtr>"))
        assertTrue(iso.xmlPayloadSnippet.contains("114000.00"))
        assertEquals(64, iso.sha256.length)
        assertFalse(iso.xmlPayloadSnippet.contains("sovereign", ignoreCase = true))
    }

    @Test
    fun bankNotesAndPayoutSection_rendersAndSwitchesTabs() {
        composeRule.setContent {
            AnikaTheme {
                BankNotesAndPayoutSection(
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("bank_notes_payout_section").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_payout_batches").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("tab_iso20022").performClick()
        composeRule.waitForIdle()
    }
}
