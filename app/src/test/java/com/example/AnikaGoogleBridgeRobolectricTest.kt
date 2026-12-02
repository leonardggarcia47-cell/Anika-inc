package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.AnikaGoogleBridgeClient
import com.example.bridge.AnikaGoogleBridgeUiState
import com.example.bridge.BridgeAuditEntry
import com.example.bridge.BridgeAuditIntegrity
import com.example.bridge.BridgeIpAssetView
import com.example.bridge.BridgeRegistrySnapshot
import com.example.bridge.BridgeSyncResult
import com.example.bridge.BridgeTrackView
import com.example.bridge.ExplicitAuthOperation
import com.example.bridge.HttpAnikaGoogleBridgeClient
import com.example.data.local.AnikaDatabase
import com.example.data.model.AnikaSeedData
import com.example.data.repository.AnikaRepository
import com.example.ui.AnikaViewModel
import com.example.ui.screens.GoogleBridgeScreen
import com.example.ui.theme.AnikaTheme
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AnikaGoogleBridgeRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: AnikaDatabase
    private lateinit var repository: AnikaRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AnikaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AnikaRepository(
            dao = database.creatorLinkDao(),
            ledgerDao = database.ledgerAuditDao(),
            verifiedAssetDao = database.verifiedAssetDao(),
            recipeDeedDao = database.recipeDeedDao(),
            ownershipAttestationDao = database.ownershipAttestationDao(),
            ethPriceAlertDao = database.ethPriceAlertDao(),
            agentTradeProposalDao = database.agentTradeProposalDao(),
            rpcNodePingDao = database.rpcNodePingDao(),
            dataRevenueDisclosureDao = database.dataRevenueDisclosureDao(),
            onchainDeploymentDao = database.onchainDeploymentDao(),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun httpClient_enforcesHttpsAndFirebaseBearerAuthWithoutApiKeys() = runBlocking {
        val capturedHeaders = mutableListOf<Map<String, String>>()
        val fakeHttp = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val req = chain.request()
                val headerMap = req.headers.toMultimap().mapValues { it.value.joinToString(",") }
                capturedHeaders.add(headerMap)
                val bodyJson = when {
                    req.url.encodedPath == "/health" -> """
                        {"status":"HEALTHY","bridge":{"keys_shipped_to_android":false}}
                    """.trimIndent()
                    req.url.encodedPath == "/api/v1/bridge/registry" -> """
                        {"principal":{"role":"treasury_admin"},"modules":[{"module_id":"drive","title":"Drive Bridge","google_services":["Drive"],"read_actions":["list_assets"],"write_actions":["stage_backup_revision"],"status":"CONFIGURED_LIVE"}]}
                    """.trimIndent()
                    req.url.encodedPath == "/api/v1/ip-liquidator/summary" -> """
                        {"assets":[{"asset_id":"ip_vault","title":"IPCollateralVault","docket_or_contract":"0x1acD","valuation_usd":24500000,"borrowing_base_usd":12250000,"drawn_usd":0,"immutable_digest":"abc"}],"ledger_entries":[{}]}
                    """.trimIndent()
                    req.url.encodedPath == "/api/v1/garcia-sounds/catalog" -> """
                        {"tracks":[{"track_id":"revolution","title":"Revolution","frequency_hz":432,"bpm":92,"creator_ens":"leonardg.base.eth","provenance_hash":"def"}],"total_creator_net_usd":8750.0}
                    """.trimIndent()
                    req.url.encodedPath == "/api/v1/bridge/audit" -> """
                        {"entries":[{"seq":1,"timestamp_utc":"2026-12-02T00:00:00Z","actor_uid":"u1","actor_role":"treasury_admin","module":"google_bridge","action":"view_registry","permission_tier":"READ","resource_id":"registry","outcome":"ALLOWED","detail":"ok","entry_hash":"hash123"}],"integrity":{"valid":true,"checked_count":1,"head_hash":"hash123"}}
                    """.trimIndent()
                    else -> "{}"
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(bodyJson.toResponseBody())
                    .build()
            }
            .build()

        val client = HttpAnikaGoogleBridgeClient(httpClient = fakeHttp)

        // Reject unencrypted external http:// URL
        val insecure = client.fetchFullSnapshot("http://bridge.example.com", "fb-id-token-123")
        assertTrue(insecure.isFailure)

        // Accept Cloud Run https:// URL with Bearer Firebase ID token and NO API keys in headers
        val res = client.fetchFullSnapshot("https://anika-bridge.run.app", "fb-id-token-123")
        assertTrue(res.isSuccess)
        val snap = res.getOrThrow()
        assertEquals("HEALTHY", snap.healthStatus)
        assertFalse(snap.keysShippedToAndroid)
        assertEquals("treasury_admin", snap.callerRole)
        assertEquals(8750.0, snap.garciaRoyaltyTotalUsd, 0.01)
        assertTrue(snap.auditIntegrity.valid)

        val authHeaders = capturedHeaders.drop(1)
        assertTrue(authHeaders.all { (it["authorization"] ?: it["Authorization"]) == "Bearer fb-id-token-123" })
        assertTrue(authHeaders.none { h -> h.keys.any { k -> k.equals("x-goog-api-key", true) || k.equals("X-API-Key", true) } })
    }

    @Test
    fun googleBridgeScreen_requiresExplicitAuthorizationDialogForFinancialAndOwnershipActions() {
        var drawdownCalledWithReason: String? = null
        val fakeBridgeClient = object : AnikaGoogleBridgeClient {
            override suspend fun fetchFullSnapshot(baseUrl: String, firebaseIdToken: String) = Result.success(
                BridgeRegistrySnapshot(
                    healthStatus = "HEALTHY",
                    callerRole = "treasury_admin",
                    keysShippedToAndroid = false,
                    modules = AnikaGoogleBridgeUiState.defaultModuleDirectory(),
                    ipAssets = listOf(
                        BridgeIpAssetView("ip_vault", "IPCollateralVault", "0x1acD", 24_500_000.0, 12_250_000.0, 0.0, "digest"),
                    ),
                    ipLedgerCount = 2,
                    garciaTracks = listOf(
                        BridgeTrackView("revolution", "Revolution", 432, 92, "leonardg.base.eth", "provhash"),
                    ),
                    garciaRoyaltyTotalUsd = 8750.0,
                    auditEntries = listOf(
                        BridgeAuditEntry(1, "2026-12-02T00:00:00Z", "uid1", "treasury_admin", "google_bridge", "sync", "READ", "registry", "ALLOWED", "Verified", "sha256abc"),
                    ),
                    auditIntegrity = BridgeAuditIntegrity(valid = true, checkedCount = 1, headHash = "sha256abc"),
                ),
            )

            override suspend fun executeConnectorAction(baseUrl: String, firebaseIdToken: String, moduleId: String, action: String, params: Map<String, Any>) =
                Result.success(BridgeSyncResult(true, "$moduleId • $action", "ok", "READ"))

            override suspend fun syncIpLiquidatorMetadata(baseUrl: String, firebaseIdToken: String, assetId: String, driveDocRef: String, sheetExportId: String) =
                Result.success(BridgeSyncResult(true, "IP-LIQUIDATOR Metadata Synced", "Appended revision", "WRITE", "evt-1"))

            override suspend fun executeAuthorizedDrawdown(
                baseUrl: String,
                firebaseIdToken: String,
                assetId: String,
                requestedAmountUsd: Double,
                destinationAccount: String,
                destinationWallet: String,
                authorizationReason: String,
                explicitAuthToken: String,
            ): Result<BridgeSyncResult> {
                drawdownCalledWithReason = "$explicitAuthToken:$authorizationReason"
                return Result.success(
                    BridgeSyncResult(true, "Authorized Collateral Drawdown", "Recorded tx", "CRITICAL_FINANCIAL_OWNERSHIP", "evt-2"),
                )
            }

            override suspend fun syncGarciaRoyaltyRow(baseUrl: String, firebaseIdToken: String, trackId: String, partnerName: String, grossPaidUsd: Double, royaltyPercent: Double) =
                Result.success(BridgeSyncResult(true, "Garcia Sounds Royalty Appended", "Recorded row", "WRITE", "evt-3"))

            override suspend fun executeAuthorizedGarciaLicense(baseUrl: String, firebaseIdToken: String, trackId: String, licensee: String, licenseScope: String, authorizationReason: String, explicitAuthToken: String) =
                Result.success(BridgeSyncResult(true, "Garcia Sounds License Authorized", "Issued grant", "CRITICAL_FINANCIAL_OWNERSHIP", "evt-4"))
        }

        val vm = AnikaViewModel(repository = repository, googleBridgeClient = fakeBridgeClient)
        vm.saveGoogleBridgeUrl("https://anika-bridge.run.app")
        vm.refreshGoogleBridge("test-firebase-id-token")

        composeRule.setContent {
            val state by vm.googleBridgeState.collectAsStateWithLifecycle()
            AnikaTheme(darkTheme = true) {
                GoogleBridgeScreen(
                    state = state,
                    isSignedIn = true,
                    userEmail = "leonard@anikainc.example",
                    onSaveBridgeUrl = { vm.saveGoogleBridgeUrl(it) },
                    onRefreshBridge = { vm.refreshGoogleBridge("test-firebase-id-token") },
                    onRunConnectorAction = { m, a -> vm.runGoogleBridgeConnectorAction("test-firebase-id-token", m, a) },
                    onSyncIpMetadata = { vm.syncIpLiquidatorToGoogleBridge("test-firebase-id-token") },
                    onSyncGarciaRoyalty = { vm.syncGarciaRoyaltyToGoogleBridge("test-firebase-id-token") },
                    onRequestExplicitOperation = vm::requestExplicitBridgeOperation,
                    onDismissExplicitDialog = vm::dismissExplicitBridgeOperation,
                    onConfirmExplicitOperation = { op, reason ->
                        vm.confirmExplicitBridgeOperation("test-firebase-id-token", op, reason)
                    },
                    onDismissError = vm::dismissGoogleBridgeError,
                    onSignInClick = {},
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("google_bridge_screen")
            .performScrollToNode(hasTestTag("ip_liquidator_drawdown_gate_btn"))

        // Tapping Auth Drawdown MUST open the explicit confirmation dialog first, NOT execute immediately
        composeRule.onNodeWithTag("ip_liquidator_drawdown_gate_btn").performClick()
        assertNull(drawdownCalledWithReason)
        composeRule.onNodeWithTag("explicit_auth_reason_input").assertIsDisplayed()
        composeRule.onNodeWithTag("explicit_auth_reason_input")
            .performTextReplacement("Operator approved Base L2 working capital release")
        composeRule.onNodeWithTag("confirm_explicit_auth_btn").performClick()
        composeRule.waitForIdle()

        assertTrue(drawdownCalledWithReason?.startsWith("EXPLICIT_OPERATOR_CONFIRMED:") == true)
        composeRule.onNodeWithTag("google_bridge_screen")
            .performScrollToNode(hasTestTag("bridge_last_sync_banner"))
        composeRule.onNodeWithTag("bridge_last_sync_banner").assertIsDisplayed()
    }
}
