package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.AndroidPlatformToolsEngine
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.ConnectionsHubEngine
import com.example.bridge.GeminiCapabilityAiClient
import com.example.bridge.GeminiCapabilityStudioEngine
import com.example.bridge.GeminiCapabilityTarget
import com.example.bridge.GeneratedGeminiCapability
import com.example.bridge.LocalRouterTool
import com.example.bridge.RawHttpResponse
import com.example.bridge.sha256Hex
import com.example.ui.components.AndroidPlatformToolsCard
import com.example.ui.components.ConnectionsHubCard
import com.example.ui.components.GeminiCapabilityStudioCard
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeminiGoogleAndroidUpgradeRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private class FakeTransport : ConnectionHttpTransport {
        override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse {
            if (url.contains(".well-known/agent.json")) {
                val body = ConnectionsHubEngine.buildAnikaAgentCardJson()
                return RawHttpResponse(code = 200, body = body, latencyMs = 14L)
            }
            return RawHttpResponse(code = 404, body = "", latencyMs = 8L, error = "Not Found")
        }

        override suspend fun postJson(
            url: String,
            jsonBody: String,
            headers: Map<String, String>,
        ): RawHttpResponse {
            val req = JSONObject(jsonBody)
            val method = req.optString("method")
            val body = if (method == "initialize") {
                """{"jsonrpc":"2.0","id":1,"result":{"serverInfo":{"name":"AnikaBridgeMCP"}}}"""
            } else {
                """{"jsonrpc":"2.0","id":2,"result":{"tools":[{"name":"audit_lookup"},{"name":"workspace_sync"}]}}"""
            }
            return RawHttpResponse(code = 200, body = body, latencyMs = 19L)
        }
    }

    private class FakeAiClient : GeminiCapabilityAiClient {
        override suspend fun generateCapabilityStream(
            name: String,
            target: GeminiCapabilityTarget,
            objective: String,
            onPartial: (String) -> Unit,
        ): Result<GeneratedGeminiCapability> {
            val artifact = "// Generated via Fake gemini-4-hydrogen\nclass $name"
            onPartial(artifact)
            return Result.success(
                GeneratedGeminiCapability(
                    id = "cap-test-ai",
                    name = name,
                    target = target,
                    objective = objective,
                    codeArtifact = artifact,
                    integrationNotes = "Test integration note.",
                    modelUsed = "gemini-4-hydrogen",
                    sha256Digest = sha256Hex(artifact),
                    createdAtUtc = "2026-12-30T16:15:00Z",
                ),
            )
        }
    }

    @Test
    fun capabilityStudioCompilesAllTargetsAndPersists() {
        val context: Context = ApplicationProvider.getApplicationContext()
        GeminiCapabilityTarget.entries.forEach { target ->
            val cap = GeminiCapabilityStudioEngine.compileDeterministicSpec(
                name = "AnikaVerify",
                target = target,
                objective = "Verify Google Bridge and audit hash integrity.",
            )
            assertTrue(cap.codeArtifact.isNotBlank())
            assertEquals(64, cap.sha256Digest.length)
            assertEquals(target, cap.target)
        }

        val first = GeminiCapabilityStudioEngine.compileDeterministicSpec(
            name = "AuditTool",
            target = GeminiCapabilityTarget.MCP_TOOL,
            objective = "Check audit trail.",
        )
        val saved = GeminiCapabilityStudioEngine.saveCapability(context, first)
        assertTrue(saved.any { it.id == first.id })
        val afterDelete = GeminiCapabilityStudioEngine.deleteCapability(context, first.id)
        assertFalse(afterDelete.any { it.id == first.id })
    }

    @Test
    fun localRouterToolsAndAndroidTelemetryAndPolicyAuditWork() {
        val context: Context = ApplicationProvider.getApplicationContext()
        LocalRouterTool.entries.forEach { tool ->
            val rec = GeminiCapabilityStudioEngine.executeLocalRouterTool(context, tool)
            assertEquals("OK", rec.status)
            assertEquals(64, rec.sha256Digest.length)
            assertTrue(rec.responseJson.trim().startsWith("{"))
        }

        val telemetry = AndroidPlatformToolsEngine.captureTelemetry(context)
        assertEquals(36, telemetry.sdkInt)
        assertTrue(telemetry.cpuCores >= 1)

        val audit = AndroidPlatformToolsEngine.auditManifestPermissions(context)
        assertTrue(audit.isCreatorCompliant)
        assertTrue(audit.prohibitedHits.isEmpty())
        assertEquals(64, audit.sha256Digest.length)
    }

    @Test
    fun mcpAndA2aProbesWorkWithTransport() = runBlocking {
        val transport = FakeTransport()
        val mcp = ConnectionsHubEngine.probeMcpServer(
            endpointUrl = "https://anika-google-bridge.example/mcp",
            transport = transport,
        )
        assertTrue(mcp.reachable)
        assertEquals("AnikaBridgeMCP", mcp.serverName)
        assertEquals(listOf("audit_lookup", "workspace_sync"), mcp.toolNames)

        val a2a = ConnectionsHubEngine.probeA2aAgentCard(
            baseUrl = "https://anika-google-bridge.example",
            transport = transport,
        )
        assertTrue(a2a.reachable)
        assertEquals("Anika Inc Orchestrator Agent", a2a.agentName)
        assertTrue(a2a.skills.isNotEmpty())
        assertTrue(ConnectionsHubEngine.googleConnectorMatrix().size >= 12)
    }

    @Test
    fun composeCardsRenderAndExecuteActionsEndToEnd() {
        var copiedLabel: String? = null
        var bgTriggered = false
        composeRule.setContent {
            AnikaTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    GeminiCapabilityStudioCard(
                        onCopyText = { label, _ -> copiedLabel = label },
                        aiClient = FakeAiClient(),
                    )
                    ConnectionsHubCard(
                        onCopyText = { label, _ -> copiedLabel = label },
                        onOpenExternalUrl = {},
                        transport = FakeTransport(),
                    )
                    AndroidPlatformToolsCard(
                        onCopyText = { label, _ -> copiedLabel = label },
                        onRunBackgroundCheck = { bgTriggered = true },
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gemini_capability_studio_card").assertIsDisplayed()

        composeRule.onNodeWithTag("cap_compile_instant_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cap_artifact_preview").assertExists()

        composeRule.onNodeWithTag("cap_generate_gemini_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("cap_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("router_tool_btn_google_bindings").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("router_tool_receipt").assertExists()

        composeRule.onNodeWithTag("mcp_probe_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mcp_probe_result").assertExists()

        composeRule.onNodeWithTag("a2a_probe_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("a2a_probe_result").assertExists()

        composeRule.onNodeWithTag("android_copy_audit_btn").performScrollTo().performClick()
        assertEquals("Play Creator Audit", copiedLabel)

        composeRule.onNodeWithTag("android_run_bg_check_btn").performScrollTo().performClick()
        assertTrue(bgTriggered)
    }
}
