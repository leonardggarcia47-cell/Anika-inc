package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.analytics.LiveMainnetSettlementEngine
import com.example.analytics.MainnetRailType
import com.example.analytics.SettlementStatus
import com.example.ui.screens.LiveMainnetSettlementLogScreen
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveMainnetSettlementLogRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settlementEngine_computesCorrectMetricsAndRecords() {
        val records = LiveMainnetSettlementEngine.defaultSettlementRecords()
        assertTrue(records.isNotEmpty())

        records.forEach { r ->
            assertTrue(r.settlementId.isNotBlank())
            assertTrue(r.transactionHash.startsWith("0x"))
            assertTrue(r.receiptHash.isNotBlank())
            assertTrue(r.amountUsd > 0.0)
            assertTrue(r.gasFeeUsd >= 0.0)
        }

        val metrics = LiveMainnetSettlementEngine.computeMetrics(records)
        assertTrue(metrics.totalVolumeUsd > 100_000.0)
        assertTrue(metrics.totalGasFeesUsd > 0.0)
        assertTrue(metrics.verifiedReceiptCount > 0)
        assertTrue(metrics.averageGasGwei > 0.0)
    }

    @Test
    fun settlementLogScreen_rendersAndAllowsFilteringAndInspection() {
        var backClicked = false

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                LiveMainnetSettlementLogScreen(
                    onNavigateBack = { backClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("live_mainnet_settlement_log_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("settlement_metrics_card").assertIsDisplayed()
        composeRule.onNodeWithText("Mainnet Settlement & Payout Log").assertIsDisplayed()

        // Test filter chip
        composeRule.onNodeWithTag("rail_chip_BASE_MAINNET").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_chip_BASE_MAINNET").performClick()

        // Test search input
        composeRule.onNodeWithTag("settlement_search_input").assertIsDisplayed()

        // Scroll to and click an item to open inspection dialog
        composeRule.onNodeWithTag("settlement_log_list")
            .performScrollToNode(hasTestTag("settlement_item_tx-settle-01"))
        composeRule.onNodeWithTag("settlement_item_tx-settle-01").assertIsDisplayed()
        composeRule.onNodeWithTag("settlement_item_tx-settle-01").performClick()

        // Verify inspection dialog content
        composeRule.onNodeWithText("Mainnet Receipt & Settlement Proof").assertIsDisplayed()
        composeRule.onNodeWithTag("close_receipt_dialog_button").performClick()

        // Test back button
        composeRule.onNodeWithTag("settlement_log_back_button").performClick()
        assertTrue(backClicked)
    }
}
