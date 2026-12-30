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
import com.example.ucc.FedOversightEngine
import com.example.ucc.FedRssFeedType
import com.example.ucc.LawPillar
import com.example.ucc.PaymentInstrumentKind
import com.example.ucc.Section133Input
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.FedOversightPanel
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FedOversightRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeRssTransport(
        private val response: UccHttpResponse,
    ) : UccHttpTransport {
        override suspend fun post(
            url: String,
            body: String,
            contentType: String,
            headers: Map<String, String>,
        ): UccHttpResponse = error("POST not expected")

        override suspend fun get(url: String, headers: Map<String, String>): UccHttpResponse = response
    }

    @Test
    fun rulebookCoversAllThreePillarsWithHttpsSourcesAndNoProhibitedTerms() {
        val all = FedOversightEngine.statutoryRulebook
        assertTrue(all.any { it.pillar == LawPillar.CONSTITUTION })
        assertTrue(all.any { it.pillar == LawPillar.FEDERAL_RESERVE_ACT })
        assertTrue(all.any { it.pillar == LawPillar.UCC_REG_J })
        assertTrue(all.all { it.officialUrl.startsWith("https://") })
        assertTrue(
            all.none {
                it.title.contains("sovereign", ignoreCase = true) ||
                    it.summary.contains("sovereign", ignoreCase = true) ||
                    it.oversightScope.contains("sovereign", ignoreCase = true)
            },
        )
        assertTrue(FedOversightEngine.oversightPortals.all { it.url.startsWith("https://") })

        val gaoHits = FedOversightEngine.filterRulebook(LawPillar.FEDERAL_RESERVE_ACT, "714")
        assertEquals(1, gaoHits.size)
        assertEquals("gao_31_714", gaoHits.first().id)

        val regJHits = FedOversightEngine.filterRulebook(LawPillar.UCC_REG_J, "Fedwire")
        assertEquals(1, regJHits.size)
    }

    @Test
    fun section133And412EvaluatorFlagsBailoutAndCollateralShortfalls() {
        val compliant = FedOversightEngine.evaluateSection133And412(
            Section133Input(
                notesRequestedUsd = "1000000",
                eligibleCollateralUsd = "1050000",
            ),
        )
        assertTrue(compliant.all133ConditionsMet)
        assertTrue(compliant.failed133Items.isEmpty())
        assertTrue(compliant.collateralSufficient412)
        assertEquals(105.0, compliant.collateralCoveragePct, 0.01)
        assertEquals(50000.0, compliant.collateralDeltaUsd, 0.01)

        val singleFirmDeficit = FedOversightEngine.evaluateSection133And412(
            Section133Input(
                broadBasedFivePlusEligible = false,
                treasurySecretaryApproved = false,
                notesRequestedUsd = "2000000",
                eligibleCollateralUsd = "1500000",
            ),
        )
        assertFalse(singleFirmDeficit.all133ConditionsMet)
        assertEquals(2, singleFirmDeficit.failed133Items.size)
        assertFalse(singleFirmDeficit.collateralSufficient412)
        assertEquals(75.0, singleFirmDeficit.collateralCoveragePct, 0.01)
        assertEquals(-500000.0, singleFirmDeficit.collateralDeltaUsd, 0.01)
    }

    @Test
    fun paymentLawClassifierReflectsUccMoneyExclusionAndRegJPreemption() {
        val cash = PaymentInstrumentKind.FEDERAL_RESERVE_NOTE_CASH
        assertTrue(cash.uccInteraction.contains("EXCLUDED"))
        assertTrue(cash.uccInteraction.contains("3-102"))

        val fedwire = PaymentInstrumentKind.FEDWIRE_WHOLESALE
        assertTrue(fedwire.governingAuthority.contains("Regulation J Subpart B"))
        assertTrue(fedwire.preemptionRule.contains("4A-107"))

        val consumerEft = PaymentInstrumentKind.CONSUMER_EFT
        assertTrue(consumerEft.governingAuthority.contains("Regulation E"))
    }

    @Test
    fun rssFetcherParsesOfficialFeedXmlAndReportsHttpErrorsHonestly() = runTest {
        val sampleXml = """
            <?xml version="1.0" encoding="utf-8"?>
            <rss version="2.0"><channel>
              <item>
                <title>Federal Reserve issues FOMC statement</title>
                <pubDate>Wed, 16 Dec 2026 19:00:00 GMT</pubDate>
                <link>https://www.federalreserve.gov/newsevents/pressreleases/monetary20261216a.htm</link>
                <description><![CDATA[Committee maintains dual mandate focus on maximum employment &amp; stable prices.]]></description>
              </item>
            </channel></rss>
        """.trimIndent()

        val ok = FedOversightEngine.fetchOfficialRssFeed(
            FedRssFeedType.MONETARY_POLICY,
            FakeRssTransport(UccHttpResponse(statusCode = 200, body = sampleXml)),
        )
        assertTrue(ok.success)
        assertEquals(1, ok.items.size)
        assertEquals("Federal Reserve issues FOMC statement", ok.items.first().title)
        assertTrue(ok.items.first().description.contains("maximum employment & stable prices"))

        val fail = FedOversightEngine.fetchOfficialRssFeed(
            FedRssFeedType.ALL_RELEASES,
            FakeRssTransport(UccHttpResponse(statusCode = 503, body = "Service Unavailable")),
        )
        assertFalse(fail.success)
        assertEquals(503, fail.httpStatusCode)
        assertTrue(fail.items.isEmpty())
    }

    @Test
    fun fedOversightPanelSwitchesTabsAndFetchesLiveFeed() {
        val sampleXml = """
            <rss version="2.0"><channel><item>
              <title>FOMC Statement Test</title>
              <pubDate>Wed, 16 Dec 2026 19:00:00 GMT</pubDate>
              <link>https://www.federalreserve.gov/newsevents/pressreleases/monetary20261216a.htm</link>
              <description>Official test feed release.</description>
            </item></channel></rss>
        """.trimIndent()

        composeRule.setContent {
            AnikaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    FedOversightPanel(
                        transport = FakeRssTransport(UccHttpResponse(statusCode = 200, body = sampleXml)),
                    )
                }
            }
        }

        composeRule.onNodeWithTag("fed_oversight_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("fed_rule_const_art1_s8_c5").assertExists()

        composeRule.onNodeWithTag("fed_tab_compliance").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fed_133_status_card").assertExists()
        composeRule.onNodeWithText("105.0%").assertExists()

        composeRule.onNodeWithTag("fed_tab_payment_law").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fed_payment_law_result").assertExists()

        composeRule.onNodeWithTag("fed_tab_live_feeds").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fed_feed_fetch_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fed_feed_result_card").assertExists()
        composeRule.onNodeWithText("FOMC Statement Test").assertExists()
    }
}
