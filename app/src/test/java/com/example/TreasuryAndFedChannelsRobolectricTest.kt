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
import androidx.compose.ui.test.performTextReplacement
import com.example.ucc.TreasuryAndFedChannelsEngine
import com.example.ucc.TreasuryFiscalEndpoint
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.TreasuryAndFedChannelsPanel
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
class TreasuryAndFedChannelsRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeTreasuryTransport(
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
    fun channelRouterAndDistrictBanksAreCompleteHttpsAndClean() {
        val routes = TreasuryAndFedChannelsEngine.properChannelRoutes
        assertEquals(9, routes.size)
        assertTrue(routes.all { it.officialUrl.startsWith("https://") })
        assertTrue(routes.any { it.branch.contains("Article I") })
        assertTrue(routes.any { it.branch.contains("Article II") })
        assertTrue(routes.any { it.branch.contains("Article III") })
        assertTrue(routes.none { it.officialOffice.contains("sovereign", ignoreCase = true) || it.authorizedScope.contains("sovereign", ignoreCase = true) })

        val banks = TreasuryAndFedChannelsEngine.fedDistrictBanks
        assertEquals(12, banks.size)
        assertTrue(banks.all { it.officialUrl.startsWith("https://") })

        assertEquals(listOf(12), TreasuryAndFedChannelsEngine.findDistrictsForState("wa").map { it.districtNumber })
        assertEquals(listOf(2), TreasuryAndFedChannelsEngine.findDistrictsForState("NY").map { it.districtNumber })
        assertEquals(listOf(11), TreasuryAndFedChannelsEngine.findDistrictsForState("TX").map { it.districtNumber })
        assertEquals(listOf(6), TreasuryAndFedChannelsEngine.findDistrictsForState("GA").map { it.districtNumber })
    }

    @Test
    fun treasuryFiscalDataParsersHandleTgaDebtAndErrorsHonestly() = runTest {
        val tgaJson = """
            {"data":[{"record_date":"2026-12-28","account_type":"Treasury General Account (TGA) Closing Balance","open_today_bal":"720000","close_today_bal":"725400"}]}
        """.trimIndent()
        val tgaRes = TreasuryAndFedChannelsEngine.fetchTreasuryFiscalData(
            TreasuryFiscalEndpoint.TGA_OPERATING_CASH,
            FakeTreasuryTransport(UccHttpResponse(statusCode = 200, body = tgaJson)),
        )
        assertTrue(tgaRes.success)
        assertEquals(1, tgaRes.records.size)
        assertEquals("$725400M", tgaRes.records.first().valueText)

        val debtJson = """
            {"data":[{"record_date":"2026-12-28","tot_pub_debt_out_amt":"36200000000000.00","debt_held_public_amt":"28900000000000.00","intragov_hold_amt":"7300000000000.00"}]}
        """.trimIndent()
        val debtRes = TreasuryAndFedChannelsEngine.fetchTreasuryFiscalData(
            TreasuryFiscalEndpoint.DEBT_TO_PENNY,
            FakeTreasuryTransport(UccHttpResponse(statusCode = 200, body = debtJson)),
        )
        assertTrue(debtRes.success)
        assertEquals("$36.20T", debtRes.records.first().valueText)

        val errRes = TreasuryAndFedChannelsEngine.fetchTreasuryFiscalData(
            TreasuryFiscalEndpoint.DEBT_TO_PENNY,
            FakeTreasuryTransport(UccHttpResponse(statusCode = 500, body = "Upstream failure")),
        )
        assertFalse(errRes.success)
        assertEquals(500, errRes.httpStatusCode)
        assertTrue(errRes.records.isEmpty())
    }

    @Test
    fun panelFetchesTreasuryDataRoutesChannelsAndFiltersDistricts() {
        val tgaJson = """
            {"data":[{"record_date":"2026-12-28","account_type":"Treasury General Account (TGA)","open_today_bal":"710000","close_today_bal":"715000"}]}
        """.trimIndent()

        composeRule.setContent {
            AnikaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TreasuryAndFedChannelsPanel(
                        transport = FakeTreasuryTransport(UccHttpResponse(statusCode = 200, body = tgaJson)),
                    )
                }
            }
        }

        composeRule.onNodeWithTag("treasury_fed_channels_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("treasury_fetch_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("treasury_result_card").assertExists()
        composeRule.onNodeWithText("$715000M").assertExists()

        composeRule.onNodeWithTag("fedch_tab_router").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fedch_route_legislation").assertExists()
        composeRule.onNodeWithTag("fedch_route_judicial").assertExists()

        composeRule.onNodeWithTag("fedch_tab_districts").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fedch_state_filter").performTextReplacement("WA")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fedch_district_12").assertExists()
        composeRule.onNodeWithTag("fedch_district_1").assertDoesNotExist()
    }
}
