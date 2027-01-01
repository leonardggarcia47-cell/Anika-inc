package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.androidtools.OfficialAndroidSuiteEngine
import com.example.bridge.AnikaGoogleBridgeClient
import com.example.bridge.BackendToolExecutionResponse
import com.example.bridge.BackendToolSpec
import com.example.bridge.BackendToolsOrchestratorEngine
import com.example.bridge.BridgeIpAssetView
import com.example.bridge.BridgeRegistrySnapshot
import com.example.bridge.BridgeSyncResult
import com.example.bridge.BridgeTrackView
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.RawHttpResponse
import com.example.finos.AnikaFinOsUiState
import com.example.finos.BankMoneySkill
import com.example.finos.BankSkillsAndWritePermissionsEngine
import com.example.finos.BankWritePermissionInput
import com.example.finos.BankWriteScope
import com.example.finos.BankingConnectionsAndRailsEngine
import com.example.finos.BuildTargetArtifact
import com.example.finos.EngineCapabilityScope
import com.example.finos.SuperIntelligentBuildToolEngine
import com.example.ui.components.BankingConnectionsToolsSection
import com.example.ui.components.SuperIntelligentEngineSection
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class IntelligentBuildToolsAndBackendBankingRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `backend tools catalog wires local sandbox fallback and live bridge dispatch`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val fakeBridge = object : AnikaGoogleBridgeClient {
            override suspend fun fetchFullSnapshot(baseUrl: String, firebaseIdToken: String): Result<BridgeRegistrySnapshot> =
                Result.failure(UnsupportedOperationException())

            override suspend fun executeConnectorAction(baseUrl: String, firebaseIdToken: String, moduleId: String, action: String, params: Map<String, Any>): Result<BridgeSyncResult> =
                Result.failure(UnsupportedOperationException())

            override suspend fun syncIpLiquidatorMetadata(baseUrl: String, firebaseIdToken: String, assetId: String, driveDocRef: String, sheetExportId: String): Result<BridgeSyncResult> =
                Result.failure(UnsupportedOperationException())

            override suspend fun executeAuthorizedDrawdown(baseUrl: String, firebaseIdToken: String, assetId: String, requestedAmountUsd: Double, destinationAccount: String, destinationWallet: String, authorizationReason: String, explicitAuthToken: String): Result<BridgeSyncResult> =
                Result.failure(UnsupportedOperationException())

            override suspend fun syncGarciaRoyaltyRow(baseUrl: String, firebaseIdToken: String, trackId: String, partnerName: String, grossPaidUsd: Double, royaltyPercent: Double): Result<BridgeSyncResult> =
                Result.failure(UnsupportedOperationException())

            override suspend fun executeAuthorizedGarciaLicense(baseUrl: String, firebaseIdToken: String, trackId: String, licensee: String, licenseScope: String, authorizationReason: String, explicitAuthToken: String): Result<BridgeSyncResult> =
                Result.failure(UnsupportedOperationException())

            override suspend fun fetchBackendToolsCatalog(baseUrl: String, firebaseIdToken: String): Result<List<BackendToolSpec>> =
                Result.success(BackendToolsOrchestratorEngine.builtInCatalog)

            override suspend fun executeBackendTool(
                baseUrl: String,
                firebaseIdToken: String,
                toolId: String,
                params: Map<String, Any>,
                authorizationReason: String,
                explicitAuthToken: String,
            ): Result<BackendToolExecutionResponse> = Result.success(
                BackendToolExecutionResponse(
                    toolId = toolId,
                    domain = "BANKING",
                    permissionTier = "READ",
                    scopeEnforced = "backend_tools:read",
                    executionChannel = "LIVE_CLOUD_BRIDGE",
                    resultJson = """{"status":"LIVE_BRIDGE_OK"}""",
                    summary = "Live bridge executed $toolId",
                    executedAtUtc = "2026-12-31T00:00:00Z",
                ),
            )
        }

        // Offline / empty URL -> transparent local mirror
        val localRes = BackendToolsOrchestratorEngine.dispatchTool(
            context = context,
            bridgeClient = fakeBridge,
            bridgeBaseUrl = "",
            firebaseIdToken = "",
            toolId = "inspect_bank_treasury_positions",
            params = mapOf("operating_cash_usd" to 400000.0, "reserve_cash_usd" to 50000.0),
        )
        assertEquals("LOCAL_SANDBOX_MIRROR", localRes.executionChannel)
        assertTrue(localRes.resultJson.contains("recommended_sweep_usd"))

        // Live Cloud Run URL + Firebase token -> live HTTPS bridge client dispatch
        val liveRes = BackendToolsOrchestratorEngine.dispatchTool(
            context = context,
            bridgeClient = fakeBridge,
            bridgeBaseUrl = "https://anika-google-bridge-706410201219.us-west2.run.app",
            firebaseIdToken = "fake-firebase-id-token",
            toolId = "inspect_bank_treasury_positions",
        )
        assertEquals("LIVE_CLOUD_BRIDGE", liveRes.executionChannel)
        assertTrue(liveRes.summary.contains("Live bridge executed"))
    }

    @Test
    fun `expanded banking connections probe ny fed sofr, treasury avg rates, ofac and camt053 skills`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val mockTransport = object : ConnectionHttpTransport {
            override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse = when {
                url.contains("newyorkfed.org") -> RawHttpResponse(
                    code = 200,
                    body = """{"refRates":[{"type":"SOFR","percentRate":4.33,"effectiveDate":"2026-12-30"},{"type":"EFFR","percentRate":4.33,"effectiveDate":"2026-12-30"}]}""",
                    latencyMs = 19L,
                )
                url.contains("avg_interest_rates") -> RawHttpResponse(
                    code = 200,
                    body = """{"data":[{"record_date":"2026-11-30","security_desc":"Treasury Bills","avg_interest_rate_amt":"4.41"}]}""",
                    latencyMs = 24L,
                )
                else -> RawHttpResponse(code = 404, body = "", latencyMs = 10L)
            }

            override suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String>): RawHttpResponse =
                RawHttpResponse(code = 200, body = "{}", latencyMs = 10L)
        }

        val sofrProbe = BankingConnectionsAndRailsEngine.probeNyFedReferenceRates(mockTransport)
        assertTrue(sofrProbe.reachable)
        assertTrue(sofrProbe.summary.contains("SOFR=4.33%"))

        val yieldsProbe = BankingConnectionsAndRailsEngine.probeTreasuryAvgInterestRates(mockTransport)
        assertTrue(yieldsProbe.reachable)
        assertTrue(yieldsProbe.summary.contains("4.41%"))

        val ofacClear = BankingConnectionsAndRailsEngine.screenOfacCounterparty("Garcia Sounds LLC", "US")
        assertTrue(ofacClear.clear)
        val ofacBlocked = BankingConnectionsAndRailsEngine.screenOfacCounterparty("SDN_TEST Corp", "KP")
        assertFalse(ofacBlocked.clear)

        val camtOk = BankingConnectionsAndRailsEngine.reconcileCamt053Lines("12000.00, 3500.00", 15500.0)
        assertTrue(camtOk.balanced)
        assertEquals(0.0, camtOk.varianceUsd, 0.001)

        // Issue grant with CROSS_BORDER_PACS008_FX & execute new skill
        val grant = BankSkillsAndWritePermissionsEngine.createWritePermission(
            context = context,
            input = BankWritePermissionInput(
                grantorName = "Leonard Garcia",
                granteeOrAgentName = "Treasury FX Agent",
                allowedScopes = setOf(BankWriteScope.OFAC_CLEARING_WIRE_WRITE, BankWriteScope.CAMT053_RECONCILE_SETTLE_WRITE),
                maxSingleTransferUsd = 50_000.0,
                dailyLimitUsd = 100_000.0,
                esignIntentConfirmed = true,
                dualControlRequired = true,
                memoNote = "Cross-border wire + CAMT.053",
            ),
        ).getOrThrow()

        val wireMove = BankSkillsAndWritePermissionsEngine.executeGuardedMoneyMove(
            context = context,
            grantId = grant.grantId,
            skill = BankMoneySkill.CROSS_BORDER_PACS008_FX,
            sourceLabel = "Operating Cash",
            destinationLabel = "London Vendor EUR",
            destinationRoutingOrBic = "121000358",
            counterpartyName = "Euro Audio Partner",
            amountUsd = 8_200.0,
            memo = "Q4 FX Settlement",
        )
        assertTrue(wireMove.authorized)
        assertTrue(wireMove.stagedPacket?.body?.contains("FIToFICstmrCdtTrf") == true)
    }

    @Test
    fun `super intelligent engine enforces read write permission gates, decision cycles, build rollback, and tool wiring`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // 1. Blocked before issuing write grant
        val blockedBuild = SuperIntelligentBuildToolEngine.applyBuildUpdate(
            context = context,
            grantId = null,
            targetArtifact = BuildTargetArtifact.PROGUARD_RULES,
        )
        assertTrue(blockedBuild.isFailure)

        // 2. Grant Read + Decide ONLY -> auto-execute blocks WRITE_BUILD_UPDATE & WRITE_TOOL_GENERATION cleanly
        val readOnlyGrant = SuperIntelligentBuildToolEngine.issueEnginePermissionGrant(
            context = context,
            operatorName = "Read-Only Auditor",
            allowedScopes = setOf(EngineCapabilityScope.READ_DIAGNOSTICS, EngineCapabilityScope.DECISION_EVALUATION),
            minConfidenceThreshold = 70,
        ).getOrThrow()

        val readCycle = SuperIntelligentBuildToolEngine.runAutonomousDecisionCycle(
            context = context,
            grantId = readOnlyGrant.grantId,
            objectivePrompt = "Audit and harden release build",
            executePermittedActions = true,
            tryRemoteAi = false,
        )
        assertEquals(1, readCycle.autoExecutedCount) // AUDIT_READ_ONLY succeeded
        assertTrue(readCycle.blockedReasons.any { it.contains("Write Build Patches") || it.contains("Generate & Wire Tools") })

        // 3. Grant full Read + Decide + Write Build + Write Tool -> autonomous cycle updates build AND generates + wires new tool
        val fullGrant = SuperIntelligentBuildToolEngine.issueEnginePermissionGrant(
            context = context,
            operatorName = "Leonard Garcia Autonomous Admin",
            allowedScopes = EngineCapabilityScope.entries.toSet(),
            minConfidenceThreshold = 70,
        ).getOrThrow()

        val fullCycle = SuperIntelligentBuildToolEngine.runAutonomousDecisionCycle(
            context = context,
            grantId = fullGrant.grantId,
            objectivePrompt = "Harden R8 keep rules and generate SOFR sweep sentinel",
            executePermittedActions = true,
            tryRemoteAi = false,
        )
        assertEquals(3, fullCycle.autoExecutedCount)
        assertTrue(fullCycle.updatedBuildPatches.isNotEmpty())
        assertTrue(fullCycle.updatedGeneratedTools.isNotEmpty())

        // Rollback preserves SHA-256 chain integrity while marking ROLLED_BACK
        val patchId = fullCycle.updatedBuildPatches.first().updateId
        val afterRb = SuperIntelligentBuildToolEngine.rollbackBuildUpdate(context, patchId)
        assertEquals("ROLLED_BACK", afterRb.first { it.updateId == patchId }.status)

        // Verify newly generated tool is wired into BackendToolsOrchestratorEngine & OfficialAndroidSuiteEngine audits all 15 ledgers intact
        val genToolId = fullCycle.updatedGeneratedTools.first().toolId
        assertTrue(BackendToolsOrchestratorEngine.listCatalog(context).any { it.toolId == genToolId })

        val audit = OfficialAndroidSuiteEngine.runFullSuiteAudit(context)
        assertEquals(23, audit.ledgers.size)
        assertTrue(audit.allChainsIntact)
    }

    @Test
    fun `intelligent engine and banking open banking compose ui work cleanly`() {
        composeRule.setContent {
            AnikaTheme {
                SuperIntelligentEngineSection(
                    finOsState = AnikaFinOsUiState(),
                    onCopyText = { _, _ -> },
                    tryRemoteAi = false,
                )
            }
        }

        // Issue grant in Read/Write Perms tab
        composeRule.onNodeWithTag("intel_engine_lazy_list").performScrollToNode(hasTestTag("intel_issue_grant_btn"))
        composeRule.onNodeWithTag("intel_issue_grant_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("intel_engine_lazy_list").performScrollToNode(hasTestTag("intel_banner_text"))
        composeRule.onNodeWithTag("intel_banner_text").assertIsDisplayed()

        // Switch to Decision Engine tab & run Decision Matrix
        composeRule.onNodeWithTag("intel_sub_decision").performClick()
        composeRule.onNodeWithTag("intel_engine_lazy_list").performScrollToNode(hasTestTag("intel_auto_execute_btn"))
        composeRule.onNodeWithTag("intel_auto_execute_btn").performScrollTo().performClick()
        composeRule.waitUntil(3_000) {
            runCatching {
                composeRule.onNodeWithTag("intel_engine_lazy_list").performScrollToNode(hasTestTag("intel_decision_summary_card"))
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("intel_decision_summary_card").assertIsDisplayed()

        // Switch to Build Updater tab & apply patch
        composeRule.onNodeWithTag("intel_sub_build").performClick()
        composeRule.onNodeWithTag("intel_engine_lazy_list").performScrollToNode(hasTestTag("intel_apply_build_btn"))
        composeRule.onNodeWithTag("intel_target_BASELINE_PROFILE").performClick()
        composeRule.onNodeWithTag("intel_apply_build_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Switch to Tools & Backend tab & generate + execute a dynamic tool
        composeRule.onNodeWithTag("intel_sub_tools").performClick()
        composeRule.onNodeWithTag("intel_engine_lazy_list").performScrollToNode(hasTestTag("intel_generate_tool_btn"))
        composeRule.onNodeWithTag("intel_tool_id_input").performScrollTo().performTextReplacement("custom_wire_sentinel")
        composeRule.onNodeWithTag("intel_generate_tool_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("intel_engine_lazy_list").performScrollToNode(hasTestTag("intel_exec_tool_custom_wire_sentinel"))
        composeRule.onNodeWithTag("intel_exec_tool_custom_wire_sentinel").performScrollTo().performClick()
        composeRule.waitUntil(3_000) {
            runCatching {
                composeRule.onNodeWithTag("intel_engine_lazy_list").performScrollToNode(hasTestTag("intel_backend_exec_result"))
                true
            }.getOrDefault(false)
        }
        composeRule.onNodeWithTag("intel_backend_exec_result").assertIsDisplayed()
    }

    @Test
    fun `banking open banking ui shows ofac and camt053 card alongside ny fed probes`() {
        composeRule.setContent {
            AnikaTheme {
                BankingConnectionsToolsSection(
                    onCopyText = { _, _ -> },
                    onOpenUrl = {},
                )
            }
        }

        composeRule.onNodeWithTag("bank_sub_fdx").performClick()
        composeRule.onNodeWithTag("bank_probe_nyfed_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("bank_probe_yields_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("bank_ofac_camt_card").performScrollTo().assertIsDisplayed()
    }
}
