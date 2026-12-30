package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import com.example.contractwriter.ContractToolTab
import com.example.contractwriter.ContractWriterToolsuiteEngine
import com.example.contractwriter.SplitContributor
import com.example.data.model.LedgerAuditEntry
import com.example.ui.screens.ContractWriterToolsuiteScreen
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
class ContractWriterToolsuiteRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun allTenToolsGenerateAndWriteExpectedRecords() {
        // Tool 1: Smart contract sale creates valid LedgerAuditEntry settling to wallet
        val saleItem = ContractWriterToolsuiteEngine.catalogSaleItems.first()
        val saleAudit = ContractWriterToolsuiteEngine.createLedgerAuditEntryForSale(saleItem, "0xBuyerWallet123")
        assertTrue(saleAudit.transactionId.startsWith("TX-SALE-"))
        assertEquals("BASE_SMART_CONTRACT", saleAudit.rail)
        assertEquals("SETTLED_TO_WALLET", saleAudit.status)
        assertEquals(saleItem.priceUsd.toLong(), saleAudit.amountUsd)
        assertEquals(ContractWriterToolsuiteEngine.SALE_CONTRACT_ADDRESS, saleAudit.targetNode)

        // Tool 2: Contract payment QR payload
        val qrPayload = ContractWriterToolsuiteEngine.buildContractPaymentQrPayload(
            contractAddress = saleItem.contractAddress,
            amountEth = 0.05,
            itemId = saleItem.id,
        )
        assertTrue(qrPayload.startsWith("ethereum:${ContractWriterToolsuiteEngine.SALE_CONTRACT_ADDRESS}@8453/buy"))
        assertTrue(qrPayload.contains("beneficiary=${ContractWriterToolsuiteEngine.SETTLEMENT_WALLET}"))

        // Tool 3: Release Readiness & Split Sheet
        val contributors = listOf(
            SplitContributor("1", "Leonard Joseph Garcia", "Master Producer", 80.0, "BMI", ContractWriterToolsuiteEngine.SETTLEMENT_WALLET),
            SplitContributor("2", "Co-Writer", "Lyricist", 20.0, "ASCAP", "0xCoWriter"),
        )
        val (splitJson, splitHash) = ContractWriterToolsuiteEngine.generateSplitSheetReport("Test Release", "US-XYZ-26-00001", "123456789012", contributors)
        assertEquals(64, splitHash.length)
        assertTrue(splitJson.contains("totalSplitPercent\": 100"))
        assertTrue(splitJson.contains("readinessChecklist"))

        // Tool 4: Music Catalog Verifier
        val trackIssues = ContractWriterToolsuiteEngine.auditCatalogTracks(null)
        assertTrue(trackIssues.isNotEmpty())
        assertEquals("TRK-001", trackIssues.first().trackId)

        // Tool 5: Sanctions Screening
        val clearedReport = ContractWriterToolsuiteEngine.screenNameOrWallet("Compliant Buyer LLC")
        assertEquals("CLEARED_LOW_RISK", clearedReport.status)
        assertEquals(64, clearedReport.sha256Digest.length)

        val flaggedReport = ContractWriterToolsuiteEngine.screenNameOrWallet("0x7F367CC41522CE07553E823BF3BE79A889DEBE1B")
        assertEquals("FLAGGED_SANCTIONED", flaggedReport.status)
        assertTrue(flaggedReport.riskScore >= 90)

        // Tool 6: Washington Records Request Writer
        val waRequest = ContractWriterToolsuiteEngine.buildWaPublicRecordsRequest(
            agencyName = "Pierce County Auditor",
            requesterName = "Leonard Joseph Garcia",
            requesterAddress = "13617 NE 20th Street, Bellevue, WA",
            requesterEmail = "legal-ops@anika-inc.com",
            recordDescription = "UCC recordings",
            dateRange = "2020-2026",
        )
        assertTrue(waRequest.formalLetterText.contains("RCW 42.56"))
        assertEquals(5, waRequest.responseDeadlineDays)

        // Tool 7: Podcast RSS Builder
        val xmlFeed = ContractWriterToolsuiteEngine.buildPodcastRssFeedXml("Test Show", "Show Desc", emptyList())
        assertTrue(xmlFeed.contains("<itunes:author>Leonard Joseph Garcia</itunes:author>"))
        assertTrue(xmlFeed.contains("<rss version=\"2.0\""))

        // Tool 8: Prior-Art Evidence Writer
        val artPacket = ContractWriterToolsuiteEngine.createPriorArtEvidencePacket("Audio Frequency Patent", "https://anika-inc.com/audio", "Claims 1-10")
        assertEquals(64, artPacket.sha256Digest.length)
        assertTrue(artPacket.waybackUrl.contains("web.archive.org"))

        // Tool 9: Pool Monitor
        val poolReport = ContractWriterToolsuiteEngine.generatePoolReport(1_000_000.0, 500_000.0, 0.40)
        assertEquals(0.50, poolReport.anikaPriceUsd, 0.001)
        assertTrue(poolReport.statusSummary.contains("HEALTHY"))

        // Tool 10: Treasury Watch & Receipt
        val (receipt, receiptAudit) = ContractWriterToolsuiteEngine.recordTreasuryReceipt(
            payerAddress = "0xPayerWallet99",
            amountUsd = 1200.0,
            assetSymbol = "USDC",
            purpose = "IP Catalog License",
        )
        assertTrue(receipt.receiptId.startsWith("REC-2026-"))
        assertEquals("SETTLED_TO_WALLET", receiptAudit.status)
        assertEquals(1200L, receiptAudit.amountUsd)
    }

    @Test
    fun screenNavigatesToolsAndWritesToLedger() {
        var backPressed = false
        val writtenEntries = mutableListOf<LedgerAuditEntry>()

        composeRule.setContent {
            AnikaTheme {
                ContractWriterToolsuiteScreen(
                    onNavigateBack = { backPressed = true },
                    onWriteLedgerEntry = { writtenEntries.add(it) },
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("contract_writer_toolsuite_screen").assertIsDisplayed()

        // Tool 1: Purchase and write ledger
        composeRule.onNodeWithTag("cw_list").performScrollToKey("cw_tool_content")
        composeRule.onNodeWithTag("cw_buy_btn_sale_track_01").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(1, writtenEntries.size)
        assertTrue(writtenEntries.first().transactionId.startsWith("TX-SALE-"))

        // Tool 2: Payment Request & QR tab
        composeRule.onNodeWithTag("cw_list").performScrollToKey("cw_tabs")
        composeRule.onNodeWithTag(ContractToolTab.PAY_QR.tag).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cw_list").performScrollToKey("cw_tool_content")
        composeRule.onNodeWithTag("cw_qr_canvas").assertExists()
        composeRule.onNodeWithTag("cw_qr_record_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(2, writtenEntries.size)

        // Tool 3: Splits tab (writes both artifact and IP ledger entry)
        composeRule.onNodeWithTag("cw_list").performScrollToKey("cw_tabs")
        composeRule.onNodeWithTag(ContractToolTab.RELEASE_SPLITS.tag).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cw_list").performScrollToKey("cw_tool_content")
        composeRule.onNodeWithTag("cw_splits_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(3, writtenEntries.size)
        assertTrue(writtenEntries.last().transactionId.startsWith("TX-IP-SPLIT-"))

        // Tool 6: WA Records tab
        composeRule.onNodeWithTag("cw_list").performScrollToKey("cw_tabs")
        composeRule.onNodeWithTag(ContractToolTab.WA_RECORDS.tag).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cw_list").performScrollToKey("cw_tool_content")
        composeRule.onNodeWithTag("cw_wa_write_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cw_wa_letter_preview").assertExists()

        // Tool 10: Treasury Watch tab
        composeRule.onNodeWithTag("cw_list").performScrollToKey("cw_tabs")
        composeRule.onNodeWithTag(ContractToolTab.TREASURY_WATCH.tag).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cw_list").performScrollToKey("cw_tool_content")
        composeRule.onNodeWithTag("cw_treasury_write_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(4, writtenEntries.size)

        composeRule.onNodeWithTag("cw_list").performScrollToKey("cw_saved_artifacts")
        composeRule.onNodeWithTag("cw_saved_artifacts_card").assertExists()

        composeRule.onNodeWithTag("cw_back_btn").performClick()
        assertTrue(backPressed)
    }
}
