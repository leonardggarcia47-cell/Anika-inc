package com.example

import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.AnikaPartnershipTemplates
import com.example.data.model.AnikaSeedData
import com.example.data.model.TradingSkill
import com.example.ui.CoinbaseInfraUiState
import com.example.ui.screens.SelfPublisherPortalScreen
import com.example.ui.theme.AnikaTheme
import com.example.wallet.AnikaWebPortalBuilder
import com.example.wallet.CoinbaseInfrastructureSnapshot
import com.example.wallet.CoinbasePairQuote
import com.example.wallet.SelfPublisherConfig
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SelfPublisherPortalRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testPortalHtml_hasFourZeroJsTabs_andLiveVsSnapshotDistinction() {
        val offlineHtml = AnikaWebPortalBuilder.buildPortalHtml(
            operatorName = "Leonard Garcia",
            ensName = "leonardg.base.eth",
            walletAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            coinbaseInfra = null,
            ethPriceUsd = 1690.29,
            agreements = emptyList(),
            skills = emptyList(),
        )

        assertTrue(offlineHtml.contains("NOT LIVE"))
        assertTrue(offlineHtml.contains("tab-overview"))
        assertTrue(offlineHtml.contains("tab-arch"))
        assertTrue(offlineHtml.contains("tab-agent"))
        assertTrue(offlineHtml.contains("tab-proposals"))
        assertTrue(offlineHtml.contains("5 PILLARS / 100% ALLOCATION"))
        assertTrue(offlineHtml.contains("Agent-tool platform vs. standard chatbox"))
        assertTrue(offlineHtml.contains("Publisher-submitted proposals; not independently verified agreements or endorsements"))
        assertTrue(offlineHtml.contains("GEMINI ANIKA INC 7.9"))
        assertFalse(offlineHtml.contains("<script>"))

        val liveHtml = AnikaWebPortalBuilder.buildPortalHtml(
            operatorName = "Leonard Garcia",
            ensName = "leonardg.base.eth",
            walletAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
            coinbaseInfra = CoinbaseInfrastructureSnapshot(
                ethQuote = CoinbasePairQuote(pair = "ETH-USD", baseSymbol = "ETH", spotUsd = 2540.75),
                btcSpotUsd = 60214.29,
                solSpotUsd = 70.35,
                baseBlockNumber = 62297386L,
                baseGasGwei = 0.006,
                fetchedAtUtc = "2026-12-08T12:00:00Z",
                sources = listOf("api.coinbase.com"),
            ),
            ethPriceUsd = 2540.75,
            agreements = AnikaPartnershipTemplates.defaultDrafts("op"),
            skills = listOf(
                TradingSkill(
                    id = "sk-1",
                    title = "ETH Dip Accumulator",
                    pair = "ETH-USD",
                    strategySummary = "Buy ETH dip on Base",
                    coinbaseTriggerRule = "spot < 2500",
                    baseChainCondition = "gas < 0.05 gwei",
                    suggestedInstruction = "Stage 50 USDC",
                    riskLevel = "CONSERVATIVE",
                    maxTradeUsd = 50.0,
                    maxSlippageBps = 50,
                    conveyedToPhone = true,
                )
            ),
        )

        assertTrue(liveHtml.contains("LIVE TELEMETRY"))
        assertTrue(liveHtml.contains("$2,540.75"))
        assertTrue(liveHtml.contains("$60,214.29"))
        assertTrue(liveHtml.contains("$70.35"))
        assertTrue(liveHtml.contains("#62297386"))
        assertTrue(liveHtml.contains("CONVEYED TO PHONE"))
    }

    @Test
    fun testSelfPublisherPortalScreen_switchesAllFourTabs_andShowsStatusAndDisclaimers() {
        var attestedDigest: String? = null
        var refreshClicked = false

        val snapshot = CoinbaseInfrastructureSnapshot(
            ethQuote = CoinbasePairQuote(pair = "ETH-USD", baseSymbol = "ETH", spotUsd = 1690.29),
            btcSpotUsd = 60214.29,
            solSpotUsd = 70.35,
            baseBlockNumber = 62297386L,
            baseGasGwei = 0.006,
            fetchedAtUtc = "2026-11-25T23:37:00Z",
            sources = listOf("api.coinbase.com/v2/prices"),
        )

        composeTestRule.setContent {
            AnikaTheme(darkTheme = true) {
                SelfPublisherPortalScreen(
                    operatorName = "Leonard Garcia",
                    ensName = "leonardg.base.eth",
                    walletAddress = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
                    publisherConfig = SelfPublisherConfig(),
                    coinbaseInfraState = CoinbaseInfraUiState(snapshot = snapshot),
                    ethPriceUsd = 1690.29,
                    agreements = emptyList(),
                    skills = emptyList(),
                    onRefreshCoinbaseInfra = { refreshClicked = true },
                    onAttestCharter = { digest -> attestedDigest = digest },
                )
            }
        }

        // Overview tab default assertions
        composeTestRule.onNodeWithTag("portal_telemetry_status_badge")
            .assertTextContains("LIVE TELEMETRY")
        composeTestRule.onNodeWithTag("portal_hero_card").assertExists()
        composeTestRule.onNodeWithText("ANIKA SELF-PUBLISHER / NEXUS AUTONOMOUS").assertExists()
        composeTestRule.onNodeWithTag("portal_lazy_list").performScrollToNode(hasText("$1,690.29"))
        composeTestRule.onNodeWithText("$1,690.29").assertExists()
        composeTestRule.onNodeWithText("$60,214.29").assertExists()
        composeTestRule.onNodeWithText("$70.35").assertExists()

        composeTestRule.onNodeWithTag("portal_refresh_market_btn").performClick()
        assertTrue(refreshClicked)

        // Architecture tab
        composeTestRule.onNodeWithTag("portal_tab_arch").performClick()
        composeTestRule.onNodeWithTag("portal_lazy_list").performScrollToNode(hasTestTag("portal_pillar_anika_core"))
        composeTestRule.onNodeWithTag("portal_pillar_anika_core").assertExists()
        composeTestRule.onNodeWithTag("portal_lazy_list").performScrollToNode(hasTestTag("portal_pillar_meta"))
        composeTestRule.onNodeWithTag("portal_pillar_meta").assertExists()
        composeTestRule.onNodeWithTag("portal_lazy_list").performScrollToNode(hasTestTag("portal_copy_charter_btn"))
        composeTestRule.onNodeWithTag("portal_copy_charter_btn").assertExists()

        // Agent platform tab
        composeTestRule.onNodeWithTag("portal_tab_agent").performClick()
        composeTestRule.onNodeWithTag("portal_lazy_list").performScrollToNode(hasText("1. Inference & API Access"))
        composeTestRule.onNodeWithText("1. Inference & API Access").assertExists()
        composeTestRule.onNodeWithTag("portal_lazy_list").performScrollToNode(hasText("5. Independent Self-Publishing"))
        composeTestRule.onNodeWithText("5. Independent Self-Publishing").assertExists()
        composeTestRule.onNodeWithTag("portal_lazy_list").performScrollToNode(hasTestTag("portal_skills_empty_card"))
        composeTestRule.onNodeWithTag("portal_skills_empty_card").assertExists()

        // Proposals tab
        composeTestRule.onNodeWithTag("portal_tab_proposals").performClick()
        composeTestRule.onNodeWithTag("portal_lazy_list").performScrollToNode(hasTestTag("portal_proposals_disclaimer"))
        composeTestRule.onNodeWithTag("portal_proposals_disclaimer").assertExists()
        composeTestRule.onNodeWithTag("portal_lazy_list").performScrollToNode(hasTestTag("portal_proposal_draft-google-cloud-firebase"))
        composeTestRule.onNodeWithTag("portal_proposal_draft-google-cloud-firebase").assertExists()
        composeTestRule.onNodeWithTag("portal_lazy_list").performScrollToNode(hasTestTag("portal_attest_charter_btn"))
        composeTestRule.onNodeWithTag("portal_attest_charter_btn").performClick()
        assertTrue(attestedDigest?.startsWith("0x") == true)
    }

    @Test
    fun testSelfPublisherPortalScreen_offlineState_showsNotLiveBadge() {
        composeTestRule.setContent {
            AnikaTheme(darkTheme = true) {
                SelfPublisherPortalScreen(
                    operatorName = "Leonard Garcia",
                    coinbaseInfraState = CoinbaseInfraUiState(snapshot = null),
                    ethPriceUsd = null,
                )
            }
        }

        composeTestRule.onNodeWithTag("portal_telemetry_status_badge")
            .assertTextContains("NOT LIVE", substring = true)
    }
}
