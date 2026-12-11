package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.analytics.BaseIpTokenAnalyticsEngine
import com.example.analytics.TokenChartTimeframe
import com.example.analytics.TokenMetricType
import com.example.bridge.AnikaToolsInfraUiState
import com.example.ui.screens.BaseIpTokenAnalyticsScreen
import com.example.ui.theme.AnikaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BaseIpTokenAnalyticsAndBadgeRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tokenAnalyticsEngine_generatesConsistentMetricsAndSeries() {
        val summary = BaseIpTokenAnalyticsEngine.defaultTokenSummary()
        assertEquals("ANIKA", summary.tokenSymbol)
        assertEquals(3.42, summary.currentPriceUsd, 0.01)
        assertTrue(summary.marketCapUsd > 10_000_000.0)
        assertTrue(summary.volume24hUsd > 1_000_000.0)
        assertTrue(summary.liquidityPoolUsd > 1_000_000.0)
        assertTrue(summary.network.contains("Base Mainnet"))

        TokenChartTimeframe.entries.forEach { tf ->
            val series = BaseIpTokenAnalyticsEngine.generateTimeSeries(tf, summary.currentPriceUsd)
            assertEquals(tf.pointsCount, series.size)
            series.forEach { pt ->
                assertTrue(pt.value > 0.0)
                assertTrue(pt.volume >= 0.0)
                assertTrue(pt.txCount >= 0)
                assertTrue(pt.timestampLabel.isNotBlank())
            }
        }

        val txFeed = BaseIpTokenAnalyticsEngine.generateLiveTransactionFeed()
        assertTrue(txFeed.isNotEmpty())
        txFeed.forEach { tx ->
            assertTrue(tx.txHash.startsWith("0x"))
            assertTrue(tx.amountTokens > 0.0)
            assertTrue(tx.amountUsd > 0.0)
            assertTrue(tx.verifiedStatus == "VERIFIED" || tx.verifiedStatus == "CONFIRMED")
        }

        val breakdown = BaseIpTokenAnalyticsEngine.calculateBreakdown(txFeed)
        assertTrue(breakdown.buyCount > 0)
        assertTrue(breakdown.sellCount > 0)
        assertTrue(breakdown.buyVolumeUsd > 0.0)
        assertTrue(breakdown.sellVolumeUsd > 0.0)
        assertTrue(breakdown.buyPressureRatio in 0.0..1.0)
    }

    @Test
    fun tokenAnalyticsEngine_generatesRechartsHtmlWithSvgFallback() {
        val summary = BaseIpTokenAnalyticsEngine.defaultTokenSummary()
        val series = BaseIpTokenAnalyticsEngine.generateTimeSeries(TokenChartTimeframe.TWENTY_FOUR_HOURS)
        val html = BaseIpTokenAnalyticsEngine.generateRechartsHtml(
            summary = summary,
            dataPoints = series,
            metric = TokenMetricType.PRICE,
            timeframe = TokenChartTimeframe.TWENTY_FOUR_HOURS,
        )

        assertTrue(html.contains("<!DOCTYPE html>"))
        assertTrue(html.contains("recharts/2.12.7/Recharts.min.js"))
        assertTrue(html.contains("recharts-root"))
        assertTrue(html.contains("<svg class=\"chart-svg\""))
        assertTrue(html.contains("anikaGradient"))
        assertTrue(html.contains("strokeGradient"))
        assertTrue(html.contains("Market Capitalization"))
        assertTrue(html.contains("Liquidity Pool Depth"))
        assertTrue(html.contains("pulse-dot"))
    }

    @Test
    fun agentToolsRegistration_includesAllNewToolsAndSkills() {
        val tools = AnikaToolsInfraUiState.defaultAgentTools()
        val toolIds = tools.map { it.id }.toSet()

        assertTrue("Base wallet codec inspector missing", toolIds.contains("tool_base_wallet_codec_inspector"))
        assertTrue("WAV master DSP tool missing", toolIds.contains("tool_wav_master_dsp"))
        assertTrue("Video production maker tool missing", toolIds.contains("tool_video_production_maker"))
        assertTrue("Base IP token analytics tool missing", toolIds.contains("tool_base_ip_token_analytics"))

        val codecTool = tools.first { it.id == "tool_base_wallet_codec_inspector" }
        assertEquals("READ", codecTool.permissionTier)
        assertTrue(codecTool.isEnabled)

        val dspTool = tools.first { it.id == "tool_wav_master_dsp" }
        assertEquals("SAFE_BUILD", dspTool.permissionTier)
        assertTrue(dspTool.isEnabled)

        val videoTool = tools.first { it.id == "tool_video_production_maker" }
        assertEquals("SAFE_BUILD", videoTool.permissionTier)
        assertTrue(videoTool.isEnabled)

        val analyticsTool = tools.first { it.id == "tool_base_ip_token_analytics" }
        assertEquals("READ", analyticsTool.permissionTier)
        assertTrue(analyticsTool.isEnabled)

        val skills = AnikaToolsInfraUiState.defaultAgentSkills()
        val skillIds = skills.map { it.id }.toSet()
        assertTrue("Token analytics skill missing", skillIds.contains("skill_base_token_analytics"))
        assertTrue("Video mastering skill missing", skillIds.contains("skill_video_mastering"))

        val tokenSkill = skills.first { it.id == "skill_base_token_analytics" }
        assertTrue(tokenSkill.requiredTools.contains("Base IP Token Analytics Engine"))

        val videoSkill = skills.first { it.id == "skill_video_mastering" }
        assertTrue(videoSkill.requiredTools.contains("Video Production Maker Engine"))
    }

    @Test
    fun baseIpTokenAnalyticsScreen_rendersAndInteractsCleanly() {
        var backClicked = false
        var inspectClicked = false

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                BaseIpTokenAnalyticsScreen(
                    onNavigateBack = { backClicked = true },
                    onInspectContract = { inspectClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("base_ip_token_analytics_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("token_analytics_hero_card").assertIsDisplayed()
        composeRule.onNodeWithText("Base IP Token Analytics").assertIsDisplayed()
        composeRule.onNodeWithTag("token_analytics_gain_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("token_analytics_chart_container").assertIsDisplayed()

        // Verify chips
        composeRule.onNodeWithTag("timeframe_chip_7D").assertIsDisplayed()
        composeRule.onNodeWithTag("timeframe_chip_7D").performClick()

        composeRule.onNodeWithTag("metric_chip_VOLUME").assertIsDisplayed()
        composeRule.onNodeWithTag("metric_chip_VOLUME").performClick()

        // Toggle chart mode to Native Compose and back
        composeRule.onNodeWithTag("chart_mode_toggle").assertIsDisplayed()
        composeRule.onNodeWithTag("chart_mode_toggle").performClick()
        composeRule.onNodeWithTag("chart_mode_toggle").performClick()

        // Check breakdown card
        composeRule.onNodeWithTag("token_analytics_list")
            .performScrollToNode(hasTestTag("token_analytics_breakdown_card"))
        composeRule.onNodeWithTag("token_analytics_breakdown_card").assertIsDisplayed()
        composeRule.onNodeWithText("Transaction Flow Breakdown").assertIsDisplayed()

        // Back button
        composeRule.onNodeWithTag("token_analytics_back_button").performClick()
        assertTrue(backClicked)
    }
}
