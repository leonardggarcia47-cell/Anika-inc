package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.ui.components.GoogleWeeklySettlementCard
import com.example.ui.theme.AnikaTheme
import com.example.wallet.GooglePartnershipConfig
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.math.BigDecimal

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GoogleWeeklySettlementRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun weeklySettlementEngine_calculatesShareAndBuildsSchemaPayload() {
        val shareUsd = GoogleWeeklySettlementEngine.calculateWeeklyShare(
            grossRevenueUsd = 12450.0,
            sharePercent = 18.5,
        )
        assertEquals(2303.25, shareUsd, 0.001)

        val eth = GoogleWeeklySettlementEngine.ethEquivalentFromUsd(shareUsd, 2500.0)
        assertEquals(BigDecimal("0.921300"), eth)

        val config = GooglePartnershipConfig()
        val payload = JSONObject(
            GoogleWeeklySettlementEngine.buildSettlementPayloadJson(
                config = config,
                payoutUsd = shareUsd,
                payoutEth = eth,
                timestampUtc = "2026-12-02T00:00:00.000Z",
            ),
        )
        assertEquals("anika.google.weekly.settlement.v1", payload.getString("schema"))
        assertEquals(GoogleWeeklySettlementEngine.GOOGLE_DEFAULT_TREASURY, payload.getString("destinationTreasury"))
        assertEquals(18.5, payload.getDouble("sharePercent"), 0.001)
        assertEquals(2303.25, payload.getDouble("netPayoutUsd"), 0.001)
        assertEquals("Weekly (7 Days)", payload.getString("cadence"))
    }

    @Test
    fun weeklySettlementCard_displaysTreasuryAndDispatchesWeeklyPayout() {
        var dispatchedEth: String? = null
        var dispatchedUsd: Double? = null
        var copiedLabel: String? = null
        var copiedValue: String? = null

        val config = GooglePartnershipConfig()

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                GoogleWeeklySettlementCard(
                    config = config,
                    ethPriceUsd = 2500.0,
                    isDispatching = false,
                    lastMessage = null,
                    onDispatchPayout = { eth, usd ->
                        dispatchedEth = eth
                        dispatchedUsd = usd
                    },
                    onCopyText = { label, value ->
                        copiedLabel = label
                        copiedValue = value
                    },
                    onDismissMessage = {},
                )
            }
        }

        composeRule.onNodeWithTag("google_weekly_settlement_card").assertIsDisplayed()
        composeRule.onNodeWithTag("google_weekly_payout_amount_text")
            .assertIsDisplayed()
            .assertTextContains("0.921300 ETH", substring = true)
        composeRule.onNodeWithTag("google_treasury_address_text")
            .assertIsDisplayed()
            .assertTextContains(config.googleTreasuryAddress, substring = true)
        composeRule.onNodeWithTag("google_weekly_schedule_text")
            .assertIsDisplayed()
            .assertTextContains("2026-12-02", substring = true)

        composeRule.onNodeWithTag("copy_google_treasury_btn").performClick()
        assertEquals("Google Developer Treasury Address", copiedLabel)
        assertEquals(config.googleTreasuryAddress, copiedValue)

        composeRule.onNodeWithTag("dispatch_google_weekly_payout_btn").performClick()
        assertEquals("0.921300", dispatchedEth)
        assertEquals(2303.25, dispatchedUsd ?: 0.0, 0.001)
        assertTrue(dispatchedEth != null)
    }
}
