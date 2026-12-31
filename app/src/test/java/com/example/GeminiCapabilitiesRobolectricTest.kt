package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.RawHttpResponse
import com.example.finos.GeminiCapabilityDomain
import com.example.finos.GeminiCapabilitiesUpgradeEngine
import com.example.ui.components.GeminiCapabilitiesUpgradeSection
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeminiCapabilitiesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private val fakeTransport = object : ConnectionHttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse {
            val body = when {
                url.contains("markets.newyorkfed.org") ->
                    """{"refRates":[{"rateType":"SOFR","percentRate":4.32,"effectiveDate":"2026-12-30"}]}"""
                url.contains("openid-configuration") ->
                    """{"issuer":"https://accounts.google.com","authorization_endpoint":"https://accounts.google.com/o/oauth2/v2/auth"}"""
                url.contains("generativelanguage.googleapis.com") ->
                    """{"name":"Google Generative Language API","status":"ACTIVE"}"""
                else ->
                    """{"status":"HEALTHY","bridge":"AnikaCloudRun"}"""
            }
            return RawHttpResponse(code = 200, body = body, latencyMs = 28L)
        }

        override suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String>): RawHttpResponse {
            return RawHttpResponse(code = 200, body = """{"result":"SUCCESS"}""", latencyMs = 35L)
        }
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("anika_gemini_official_caps", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun geminiCapabilitiesEngine_executesOfficialActionsAcrossDomains() = runBlocking {
        val execLive = GeminiCapabilitiesUpgradeEngine.executeOfficialCapabilityAction(
            context = context,
            domain = GeminiCapabilityDomain.MULTIMODAL_LIVE,
            customPrompt = "Live stream session init",
            transport = fakeTransport,
        )
        assertEquals(GeminiCapabilityDomain.MULTIMODAL_LIVE, execLive.domain)
        assertTrue(execLive.officialOutput.contains("WEBSOCKET_BIDI_STREAM"))
        assertTrue(execLive.officialOutput.contains("gemini-2.0-flash-exp"))
        assertEquals(64, execLive.sha256.length)
        assertFalse(execLive.officialOutput.contains("sovereign", ignoreCase = true))

        val execFunction = GeminiCapabilitiesUpgradeEngine.executeOfficialCapabilityAction(
            context = context,
            domain = GeminiCapabilityDomain.FUNCTION_CALLING,
            customPrompt = "Audit federal reserve tax exemption under 12 U.S.C. § 531",
            transport = fakeTransport,
        )
        assertEquals(GeminiCapabilityDomain.FUNCTION_CALLING, execFunction.domain)
        assertTrue(execFunction.officialOutput.contains("auditFedTaxExemption"))
        assertTrue(execFunction.officialOutput.contains("12 U.S.C. § 531"))
        assertFalse(execFunction.officialOutput.contains("sovereign", ignoreCase = true))

        val execSandbox = GeminiCapabilitiesUpgradeEngine.executeOfficialCapabilityAction(
            context = context,
            domain = GeminiCapabilityDomain.PYTHON_SANDBOX,
            customPrompt = "Compute reserve capital ratio",
            transport = fakeTransport,
        )
        assertEquals(GeminiCapabilityDomain.PYTHON_SANDBOX, execSandbox.domain)
        assertTrue(execSandbox.officialOutput.contains("compute_reserve_metrics"))
        assertTrue(execSandbox.officialOutput.contains("PASSED_SYNTAX_VALID"))

        val records = GeminiCapabilitiesUpgradeEngine.loadExecutionRecords(context)
        assertEquals(3, records.size)
    }

    @Test
    fun geminiCapabilitiesEngine_probesOfficialEndpoints() = runBlocking {
        val probe = GeminiCapabilitiesUpgradeEngine.probeEndpoint("GEMINI_API", fakeTransport)
        assertTrue(probe.reachable)
        assertEquals(200, probe.httpStatus)
        assertTrue(probe.statusBadge.contains("OFFICIAL_ONLINE"))
        assertEquals(64, probe.sha256.length)
        assertFalse(probe.details.contains("sovereign", ignoreCase = true))

        val all = GeminiCapabilitiesUpgradeEngine.probeAllOfficialEndpoints(context, fakeTransport)
        assertEquals(4, all.size)
        assertTrue(all.all { it.reachable })

        val loaded = GeminiCapabilitiesUpgradeEngine.loadProbeResults(context)
        assertEquals(4, loaded.size)
    }

    @Test
    fun geminiCapabilitiesSection_rendersAndExecutesAction() {
        composeRule.setContent {
            AnikaTheme {
                GeminiCapabilitiesUpgradeSection(
                    onCopyText = { _, _ -> },
                )
            }
        }

        composeRule.onNodeWithTag("gemini_capabilities_section").assertIsDisplayed()
        composeRule.onNodeWithTag("gem_run_sim_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gem_status_banner").assertIsDisplayed()
    }
}
