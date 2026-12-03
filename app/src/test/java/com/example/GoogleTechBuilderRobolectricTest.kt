package com.example

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.bridge.GoogleBackgroundCheckCoordinator
import com.example.bridge.GoogleProductConnectionItem
import com.example.bridge.GoogleProductHealthStatus
import com.example.bridge.GoogleTechBuildPlan
import com.example.bridge.GoogleTechBuilderClient
import com.example.bridge.GoogleTechBuilderUiState
import com.example.bridge.IntegratedDashboardSection
import com.example.ui.components.AnikaFrontendBuildCard
import com.example.ui.components.GoogleProductsBackgroundCheckCard
import com.example.ui.components.GoogleTechBuilderCard
import com.example.ui.components.IntegratedDashboardHeaderStrip
import com.example.ui.theme.AnikaTheme
import com.example.wallet.BaseAddressRpcTelemetry
import com.example.wallet.BaseRpcClient
import com.example.wallet.EthPriceQuote
import com.example.wallet.RpcNodePingProbeResult
import kotlinx.coroutines.runBlocking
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
class GoogleTechBuilderRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun backgroundCheckCoordinator_evaluatesAllGoogleProducts() = runBlocking {
        val context: Context = ApplicationProvider.getApplicationContext()
        val mockRpc = object : BaseRpcClient {
            override suspend fun fetchAddressTelemetry(address: String, customRpcUrl: String?) =
                Result.success(
                    BaseAddressRpcTelemetry(
                        address = address,
                        ethBalanceFormatted = "1.500000 ETH",
                        ethBalanceDecimal = java.math.BigDecimal("1.5"),
                        txCount = 12,
                        eip7702DelegatedTo = null,
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )

            override suspend fun fetchEthUsdPrice(customRpcUrl: String?) =
                Result.success(
                    EthPriceQuote(
                        priceUsd = 2500.0,
                        roundId = "1001",
                        updatedAtEpochSec = System.currentTimeMillis() / 1000,
                        sourceLabel = "Base RPC",
                        rpcEndpoint = "https://mainnet.base.org",
                    ),
                )

            override suspend fun pingEndpoint(rpcUrl: String) = RpcNodePingProbeResult(
                endpointUrl = rpcUrl,
                isSuccess = true,
                latencyMs = 45L,
                blockNumber = 22_500_123L,
                httpStatus = 200,
            )
        }

        val report = GoogleBackgroundCheckCoordinator.runFullCheck(
            context = context,
            bridgeBaseUrl = "https://anika-google-bridge-706410201219.us-west2.run.app",
            isSignedIn = true,
            userEmail = "leonardggarcia47@gmail.com",
            firebaseIdToken = "mock-firebase-id-token",
            firestoreSyncVerified = true,
            auditValid = true,
            auditCount = 5,
            linkedWalletAddress = "0x2E85106E70B556bc88dd36131A2650b1bd81dF16",
            triggerSource = "UNIT_TEST",
            baseRpcClient = mockRpc,
        )

        assertNotNull(report)
        assertEquals(8, report.products.size)
        assertTrue(report.passedCount >= 6)
        val productIds = report.products.map { it.id }.toSet()
        assertTrue(productIds.contains("firebase_ai_logic"))
        assertTrue(productIds.contains("firebase_auth"))
        assertTrue(productIds.contains("cloud_firestore"))
        assertTrue(productIds.contains("google_workspace"))
        assertTrue(productIds.contains("pubsub_logging"))
        assertTrue(productIds.contains("secret_manager_gcs"))
        assertTrue(productIds.contains("base_l2_treasury"))
    }

    @Test
    fun googleIntegratedDashboard_rendersHeaderAndCards() {
        var selectedSection = IntegratedDashboardSection.ALL
        var builtPrompt: String? = null
        var openedRoute: String? = null

        val samplePlan = GoogleTechBuildPlan(
            technologyTitle = "Google Cloud Run & Compose Suite",
            modelUsed = "gemini-3.8-flash",
            architectureSummary = "Fully connected Android frontend with backend Cloud Run and Workspace pipelines.",
            googleProductsStack = listOf("Cloud Run", "Firebase AI Logic", "Google Drive", "Google Sheets"),
            backendCloudRunSpec = "FastAPI endpoint with Pub/Sub and Secret Manager",
            frontendComposeSpec = "Material 3 dashboard with responsive canonical layouts",
            backgroundCheckGates = listOf("Firebase ID Token", "App Check Attestation", "Base L2 Isolation"),
            generatedAtUtc = "2026-12-02T06:00:00Z",
        )

        val state = GoogleTechBuilderUiState(
            isBuilding = false,
            promptInput = "Build technology test",
            activePlan = samplePlan,
        )

        val frontendModules = GoogleTechBuilderUiState.defaultFrontendModules()

        composeRule.setContent {
            AnikaTheme(darkTheme = true) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    IntegratedDashboardHeaderStrip(
                        selectedSection = selectedSection,
                        onSelectSection = { selectedSection = it },
                        bgReport = null,
                        hasActivePlan = true,
                        frontendModuleCount = frontendModules.size,
                    )
                    GoogleTechBuilderCard(
                        state = state,
                        onPromptChange = {},
                        onBuildTechnology = {
                            builtPrompt = it
                        },
                        onSyncPlanToCloud = {},
                        onCopyText = { _, _ -> },
                        onDismissError = {},
                    )
                    AnikaFrontendBuildCard(
                        modules = frontendModules,
                        isBusy = false,
                        onOpenFrontendRoute = { openedRoute = it },
                        onQuickWorkspaceAction = { _, _ -> },
                    )
                }
            }
        }

        composeRule.onNodeWithTag("integrated_dashboard_header").assertIsDisplayed()
        composeRule.onNodeWithTag("google_tech_builder_card").assertIsDisplayed()
        composeRule.onNodeWithTag("google_tech_build_result_card").assertExists()
        composeRule.onNodeWithText("Google Cloud Run & Compose Suite", substring = true).assertExists()

        composeRule.onNodeWithTag("build_google_tech_btn").performScrollTo().performClick()
        assertEquals("Build technology test", builtPrompt)

        composeRule.onNodeWithTag("anika_frontend_build_card").assertExists()
        composeRule.onNodeWithTag("launch_frontend_module_worlds_ip_ui").performScrollTo().performClick()
        assertEquals("worlds_ip", openedRoute)
    }
}
