package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import com.example.ucc.MasterChannelCategory
import com.example.ucc.OfficialConnectionProbeRunner
import com.example.ucc.OfficialSiteAndConnectionHubEngine
import com.example.ucc.ProbeStatus
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.OfficialWebsiteHubScreen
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
class OfficialWebsiteHubRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeMultiChannelTransport(
        private val forceErrorStatus: Int? = null,
    ) : UccHttpTransport {
        override suspend fun post(
            url: String,
            body: String,
            contentType: String,
            headers: Map<String, String>,
        ): UccHttpResponse = error("POST not expected")

        override suspend fun get(url: String, headers: Map<String, String>): UccHttpResponse {
            if (forceErrorStatus != null) {
                return UccHttpResponse(forceErrorStatus, "Service unavailable")
            }
            return when {
                url.contains("ecfr.gov") -> UccHttpResponse(
                    200,
                    """{"titles":[{"number":12,"name":"Banks and Banking","up_to_date_as_of":"2026-12-27"}]}""",
                )
                url.contains("fdic.gov") -> UccHttpResponse(
                    200,
                    """{"data":[{"data":{"CERT":628,"NAME":"JPMorgan Chase Bank","STALP":"OH"}}]}""",
                )
                url.contains("usaspending.gov") -> UccHttpResponse(
                    200,
                    """{"results":[{"abbreviation":"TREAS","active_fy":"2027","agency_name":"Department of the Treasury"}]}""",
                )
                url.contains("consumerfinance.gov") -> UccHttpResponse(
                    200,
                    """{"hits":{"total":{"value":5432100}}}""",
                )
                url.contains("operating_cash_balance") -> UccHttpResponse(
                    200,
                    """{"data":[{"record_date":"2026-12-28","close_today_bal":"715000"}]}""",
                )
                url.contains("debt_to_penny") -> UccHttpResponse(
                    200,
                    """{"data":[{"record_date":"2026-12-28","tot_pub_debt_out_amt":"36200000000000.00"}]}""",
                )
                url.contains("fredgraph.csv") -> UccHttpResponse(
                    200,
                    "observation_date,WALCL,WCURCIR,UNRATE,FEDFUNDS\n2026-12-15,6750000.0,2350.0,4.0,4.25",
                )
                url.contains("press_monetary.xml") -> UccHttpResponse(
                    200,
                    """<rss><channel><item><title>FOMC Release</title></item></channel></rss>""",
                )
                url.contains("federalregister.gov") -> UccHttpResponse(
                    200,
                    """{"results":[{"title":"Regulation J Amendment"}]}""",
                )
                url.contains("gleif.org") -> UccHttpResponse(
                    200,
                    """{"data":[{"attributes":{"entity":{"legalName":{"name":"Apple Inc."}}}}]}""",
                )
                url.contains("data.sec.gov") -> UccHttpResponse(
                    200,
                    """{"cik":"0000320193","name":"Apple Inc."}""",
                )
                url.contains("data.colorado.gov") -> UccHttpResponse(
                    200,
                    """[{"entityname":"DENVER TEST LLC"}]""",
                )
                url.contains("courtlistener.com") -> UccHttpResponse(
                    200,
                    """{"count":412,"results":[{"id":"scotus","full_name":"Supreme Court of the United States"}]}""",
                )
                else -> UccHttpResponse(404, "Not found")
            }
        }
    }

    @Test
    fun registryAndWebsiteBundleAreCompleteCleanAndZeroJs() {
        val channels = OfficialSiteAndConnectionHubEngine.masterChannels
        assertTrue(channels.size >= 30)
        assertTrue(OfficialSiteAndConnectionHubEngine.probeableChannels().size >= 12)

        val fedData = OfficialSiteAndConnectionHubEngine.filterChannels(MasterChannelCategory.FEDERAL_DATA_APIS, "fdic")
        assertEquals(1, fedData.size)

        val bundle = OfficialSiteAndConnectionHubEngine.buildUnifiedOfficialWebsiteHtml()
        assertTrue(bundle.indexHtml.contains("<!DOCTYPE html>"))
        assertFalse(bundle.indexHtml.contains("<script", ignoreCase = true))
        assertFalse(bundle.indexHtml.contains("sovereign", ignoreCase = true))
        assertEquals(64, bundle.htmlSha256.length)
        assertTrue(bundle.channelsJson.contains("api_ecfr_titles"))
        assertTrue(bundle.channelsJson.contains("api_fdic_bankfind"))
        assertTrue(bundle.channelsJson.contains("api_usaspending_agencies"))
        assertTrue(bundle.channelsJson.contains("api_cfpb_complaints"))
        assertTrue(bundle.sitemapXml.contains("<urlset"))
        assertTrue(bundle.robotsTxt.contains("Sitemap:"))
    }

    @Test
    fun probeRunnerVerifiesAllZeroKeyApisAndReportsErrorsHonestly() = runTest {
        val okRunner = OfficialConnectionProbeRunner(FakeMultiChannelTransport())
        okRunner.probeAll()
        val okResults = okRunner.results.value
        assertEquals(OfficialSiteAndConnectionHubEngine.probeableChannels().size, okResults.size)
        assertTrue(okResults.values.all { it.status == ProbeStatus.PASS })
        assertTrue(okResults["api_ecfr_titles"]!!.preview.contains("Title 12"))
        assertTrue(okResults["api_fdic_bankfind"]!!.preview.contains("JPMorgan"))
        assertTrue(okResults["api_usaspending_agencies"]!!.preview.contains("FY2027"))
        assertTrue(okResults["api_cfpb_complaints"]!!.preview.contains("5432100"))

        val errRunner = OfficialConnectionProbeRunner(FakeMultiChannelTransport(forceErrorStatus = 503))
        errRunner.probeAll()
        assertTrue(errRunner.results.value.values.all { it.status == ProbeStatus.ERROR && it.httpStatusCode == 503 })
    }

    @Test
    fun screenSwitchesTabsProbesChannelsAndNavigatesBack() {
        var backPressed = false
        composeRule.setContent {
            AnikaTheme {
                OfficialWebsiteHubScreen(
                    onNavigateBack = { backPressed = true },
                    transport = FakeMultiChannelTransport(),
                    showWebViewPreview = false,
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("official_website_hub_screen").assertIsDisplayed()
        composeRule.onNodeWithText("STATIC HTML5 · ZERO JS · SHA-256 DIGEST").assertExists()

        composeRule.onNodeWithTag("owh_tab_connections").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("owh_content_list").performScrollToKey("owh_conn_filters")
        composeRule.onNodeWithTag("owh_cat_data").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("owh_content_list").performScrollToKey("api_ecfr_titles")
        composeRule.onNodeWithTag("owh_channel_api_ecfr_titles").assertExists()

        composeRule.onNodeWithTag("owh_content_list").performScrollToKey("owh_tab_bar")
        composeRule.onNodeWithTag("owh_tab_probe").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("owh_probe_all_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("owh_content_list").performScrollToKey("probe_api_ecfr_titles")
        composeRule.onNodeWithTag("owh_probe_row_api_ecfr_titles").assertExists()

        composeRule.onNodeWithTag("owh_content_list").performScrollToKey("owh_tab_bar")
        composeRule.onNodeWithTag("owh_tab_publish").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("GitHub Pages (Recommended)").assertExists()

        composeRule.onNodeWithTag("owh_back_btn").performClick()
        assertTrue(backPressed)
    }
}
