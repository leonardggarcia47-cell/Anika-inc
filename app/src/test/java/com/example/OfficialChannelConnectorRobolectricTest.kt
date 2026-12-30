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
import com.example.ucc.LiveChannelType
import com.example.ucc.OfficialChannelAccessMode
import com.example.ucc.OfficialChannelConnectorEngine
import com.example.ucc.UccHttpResponse
import com.example.ucc.UccHttpTransport
import com.example.ui.screens.OfficialChannelsPanel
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
class OfficialChannelConnectorRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeTransport(
        private val handler: (url: String, headers: Map<String, String>) -> UccHttpResponse,
    ) : UccHttpTransport {
        var lastUrl: String = ""
        var lastHeaders: Map<String, String> = emptyMap()

        override suspend fun post(
            url: String,
            body: String,
            contentType: String,
            headers: Map<String, String>,
        ): UccHttpResponse = error("POST not expected")

        override suspend fun get(url: String, headers: Map<String, String>): UccHttpResponse {
            lastUrl = url
            lastHeaders = headers
            return handler(url, headers)
        }
    }

    @Test
    fun requestBuildersEnforceProperOfficialEndpointsAndHeaders() {
        val (gleifByLei, _) = OfficialChannelConnectorEngine.buildRequest(
            LiveChannelType.GLEIF_LEI,
            "hwupkr0mpou8fgxbt394",
        )
        assertEquals("https://api.gleif.org/api/v1/lei-records/HWUPKR0MPOU8FGXBT394", gleifByLei)

        val (gleifByName, gleifHeaders) = OfficialChannelConnectorEngine.buildRequest(
            LiveChannelType.GLEIF_LEI,
            "Apple Inc",
        )
        assertTrue(gleifByName.contains("filter[entity.legalName]=Apple+Inc"))
        assertEquals("application/vnd.api+json", gleifHeaders["Accept"])

        val (secUrl, secHeaders) = OfficialChannelConnectorEngine.buildRequest(
            LiveChannelType.SEC_EDGAR,
            "320193",
        )
        assertEquals("https://data.sec.gov/submissions/CIK0000320193.json", secUrl)
        assertTrue(secHeaders["User-Agent"]?.contains("@") == true)

        val (coEntUrl, _) = OfficialChannelConnectorEngine.buildRequest(
            LiveChannelType.CO_SOS_ENTITIES,
            "O'Brien LLC",
        )
        assertTrue(coEntUrl.startsWith("https://data.colorado.gov/resource/4ykn-tg5h.json?"))
        assertTrue(coEntUrl.contains("O%27%27BRIEN"))

        val (coUccUrl, _) = OfficialChannelConnectorEngine.buildRequest(
            LiveChannelType.CO_SOS_UCC,
            "",
        )
        assertTrue(coUccUrl.startsWith("https://data.colorado.gov/resource/wffy-3uut.json?"))
    }

    @Test
    fun liveLookupsParseGleifSecAndColoradoResponsesAndNeverFakeErrors() = runTest {
        val gleifTransport = FakeTransport { _, _ ->
            UccHttpResponse(
                statusCode = 200,
                body = """
                    {"data":[{"id":"HWUPKR0MPOU8FGXBT394","attributes":{
                      "entity":{"legalName":{"name":"Apple Inc."},"status":"ACTIVE","jurisdiction":"US-CA","legalAddress":{"city":"Cupertino"}},
                      "registration":{"status":"ISSUED"}
                    }}]}
                """.trimIndent(),
            )
        }
        val gleifResult = OfficialChannelConnectorEngine.executeLiveLookup(
            LiveChannelType.GLEIF_LEI,
            "Apple Inc",
            gleifTransport,
        )
        assertTrue(gleifResult.success)
        assertEquals(1, gleifResult.records.size)
        assertEquals("Apple Inc.", gleifResult.records[0].title)
        assertEquals("LEI: HWUPKR0MPOU8FGXBT394", gleifResult.records[0].identifier)

        val secTransport = FakeTransport { _, _ ->
            UccHttpResponse(
                statusCode = 200,
                body = """
                    {"cik":"0000320193","name":"Apple Inc.","entityType":"operating","stateOfIncorporation":"CA","ein":"942404110","sicDescription":"Electronic Computers","fiscalYearEnd":"0926","filings":{"recent":{"form":["10-K","10-Q"]}}}
                """.trimIndent(),
            )
        }
        val secResult = OfficialChannelConnectorEngine.executeLiveLookup(
            LiveChannelType.SEC_EDGAR,
            "320193",
            secTransport,
        )
        assertTrue(secResult.success)
        assertEquals("CIK: 0000320193", secResult.records[0].identifier)
        assertEquals("US-CA", secResult.records[0].jurisdiction)

        val coEntTransport = FakeTransport { _, _ ->
            UccHttpResponse(
                statusCode = 200,
                body = """[{"entityid":"20201234567","entityname":"DENVER AUDIO LLC","entitystatus":"Good Standing","entitytype":"Limited Liability Company","entityformdate":"2020-05-01T00:00:00.000","principalcity":"Denver","principalstate":"CO"}]""",
            )
        }
        val coEntResult = OfficialChannelConnectorEngine.executeLiveLookup(
            LiveChannelType.CO_SOS_ENTITIES,
            "DENVER",
            coEntTransport,
        )
        assertTrue(coEntResult.success)
        assertEquals("DENVER AUDIO LLC", coEntResult.records[0].title)

        val coUccTransport = FakeTransport { _, _ ->
            UccHttpResponse(
                statusCode = 200,
                body = """[{"fileid":"20262001234","actiontype":"UCC-1","transactiontype":"Initial Financing Statement","recordstatus":"Active","filingdate":"2026-02-01T00:00:00.000","lapsedate":"2031-02-01T00:00:00.000"}]""",
            )
        }
        val coUccResult = OfficialChannelConnectorEngine.executeLiveLookup(
            LiveChannelType.CO_SOS_UCC,
            "20262001234",
            coUccTransport,
        )
        assertTrue(coUccResult.success)
        assertEquals("File ID: 20262001234", coUccResult.records[0].identifier)

        val errorTransport = FakeTransport { _, _ ->
            UccHttpResponse(statusCode = 403, body = "Forbidden: missing User-Agent")
        }
        val errResult = OfficialChannelConnectorEngine.executeLiveLookup(
            LiveChannelType.SEC_EDGAR,
            "320193",
            errorTransport,
        )
        assertFalse(errResult.success)
        assertEquals(403, errResult.httpStatusCode)
        assertTrue(errResult.records.isEmpty())
    }

    @Test
    fun officialChannelDirectoryIsVerifiedHttpsAndAccurateFor2026() {
        val dir = OfficialChannelConnectorEngine.officialChannelDirectory
        assertEquals(6, dir.size)
        assertTrue(dir.all { it.portalUrl.startsWith("https://") })
        assertTrue(dir.none { it.name.contains("sovereign", ignoreCase = true) || it.notes.contains("sovereign", ignoreCase = true) })

        val fincen = dir.first { it.id == "FINCEN_BOI_INFO" }
        assertEquals(OfficialChannelAccessMode.DOMESTIC_EXEMPT, fincen.accessMode)
        assertTrue(fincen.notes.contains("2026"))
    }

    @Test
    fun officialChannelsPanelExecutesLiveLookupAndRendersResults() {
        val transport = FakeTransport { _, _ ->
            UccHttpResponse(
                statusCode = 200,
                body = """
                    {"data":[{"id":"HWUPKR0MPOU8FGXBT394","attributes":{
                      "entity":{"legalName":{"name":"Apple Inc."},"status":"ACTIVE","jurisdiction":"US-CA","legalAddress":{"city":"Cupertino"}},
                      "registration":{"status":"ISSUED"}
                    }}]}
                """.trimIndent(),
            )
        }

        composeRule.setContent {
            AnikaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OfficialChannelsPanel(transport = transport)
                }
            }
        }

        composeRule.onNodeWithTag("official_channels_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("live_channel_run_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("live_channel_result_card").assertExists()
        composeRule.onNodeWithText("Apple Inc.").assertExists()
        composeRule.onNodeWithText("LEI: HWUPKR0MPOU8FGXBT394 · US-CA").assertExists()
        composeRule.onNodeWithTag("official_channel_card_ca_sos_bizfile").assertExists()
        composeRule.onNodeWithTag("official_channel_card_fincen_boi_info").assertExists()
    }
}
