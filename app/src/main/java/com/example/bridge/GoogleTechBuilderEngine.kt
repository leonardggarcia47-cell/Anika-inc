package com.example.bridge

import android.util.Log
import com.example.wallet.GoogleWeeklySettlementEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GoogleTechBuilder"

enum class IntegratedDashboardSection(val label: String) {
    ALL("All"),
    TECH_BUILDER("Tech Builder"),
    PRODUCTS_CHECK("Products & Check"),
    FRONTEND_BUILD("Frontend Build"),
    BRIDGE_AUDIT("Bridge & Audit"),
}

enum class GoogleProductHealthStatus {
    CONNECTED,
    CONFIGURED,
    NEEDS_AUTH,
    WARNING,
}

data class GoogleProductConnectionItem(
    val id: String,
    val productName: String,
    val category: String,
    val status: GoogleProductHealthStatus,
    val latencyMs: Long?,
    val detail: String,
)

data class GoogleBackgroundCheckReport(
    val checkedAtUtc: String,
    val triggerSource: String,
    val products: List<GoogleProductConnectionItem>,
    val passedCount: Int,
    val totalCount: Int,
    val backgroundMonitorActive: Boolean,
)

data class GoogleTechBuildPlan(
    val technologyTitle: String,
    val modelUsed: String,
    val architectureSummary: String,
    val googleProductsStack: List<String>,
    val backendCloudRunSpec: String,
    val frontendComposeSpec: String,
    val backgroundCheckGates: List<String>,
    val generatedAtUtc: String,
)

data class FrontendBuildModuleItem(
    val id: String,
    val title: String,
    val route: String,
    val stackSummary: String,
    val buildStatus: String,
)

data class GoogleTechBuilderUiState(
    val isBuilding: Boolean = false,
    val promptInput: String = DEFAULT_TECH_BUILD_PROMPT,
    val activePlan: GoogleTechBuildPlan? = null,
    val errorMessage: String? = null,
    val isCheckingBackground: Boolean = false,
    val backgroundReport: GoogleBackgroundCheckReport? = null,
    val autoBackgroundMonitorEnabled: Boolean = true,
) {
    companion object {
        const val DEFAULT_TECH_BUILD_PROMPT =
            "Build an integrated Google Cloud Run, Firebase AI Logic, Drive/Gmail/Sheets/Docs/Calendar Workspace connector, and Material 3 Android frontend dashboard for Anika Inc with continuous background verification."

        val BUILD_PRESETS: List<Pair<String, String>> = listOf(
            "Full Google Stack" to DEFAULT_TECH_BUILD_PROMPT,
            "Workspace Suite" to "Build direct Google Drive, Gmail, Sheets, Docs, and Calendar automation pipelines for Anika Inc royalty statements and IP provenance records.",
            "Frontend Compose UI" to "Design and wire a responsive Material 3 Jetpack Compose integrated dashboard linking Anika Inc assets, Base 8453 treasury, and Google telemetry.",
            "Background Audit" to "Architect a WorkManager + Cloud Pub/Sub + Secret Manager background verification agent checking Firebase Auth, App Check, and Firestore rules.",
        )

        fun defaultFrontendModules(): List<FrontendBuildModuleItem> = listOf(
            FrontendBuildModuleItem(
                id = "google_bridge_ui",
                title = "Google × Anika Dashboard",
                route = "google_bridge",
                stackSummary = "Compose M3 • App Check • CloudBridgeClient",
                buildStatus = "ACTIVE BUILD v86.0",
            ),
            FrontendBuildModuleItem(
                id = "marketplace_ui",
                title = "Anika Marketplace & Posted Products",
                route = "online_checkout",
                stackSummary = "Posted Catalog • Hub Sync • IP LTV",
                buildStatus = "COMPILED & LINKED",
            ),
            FrontendBuildModuleItem(
                id = "worlds_ip_ui",
                title = "IP-LIQUIDATOR & Garcia IP",
                route = "worlds_ip",
                stackSummary = "Room DB • Base RPC • IPCollateralVault",
                buildStatus = "COMPILED & LINKED",
            ),
            FrontendBuildModuleItem(
                id = "browser_wallet_ui",
                title = "Base 8453 Browser Wallet",
                route = "browser_wallet",
                stackSummary = "Coinbase SDK • Smart Contract Deploy",
                buildStatus = "COMPILED & LINKED",
            ),
            FrontendBuildModuleItem(
                id = "gen5_cloud_ui",
                title = "Gen-5 Cloud & Agreements",
                route = "gen5_cloud",
                stackSummary = "Firestore Sync • Google Sign-In",
                buildStatus = "COMPILED & LINKED",
            ),
            FrontendBuildModuleItem(
                id = "predictive_ai_ui",
                title = "Gemini Predictive AI",
                route = "predictive_ai",
                stackSummary = "Firebase.ai • gemini-3.8-flash",
                buildStatus = "COMPILED & LINKED",
            ),
            FrontendBuildModuleItem(
                id = "engineering_lab_ui",
                title = "Anika Build & Hardware Forge",
                route = "engineering_lab",
                stackSummary = "AI Agent Architect • 7-Stage CI • BOM Workbench",
                buildStatus = "ACTIVE BUILD v86.0",
            ),
        )
    }
}

interface GoogleTechBuilderClient {
    suspend fun buildTechnologyBlueprint(
        objective: String,
        projectId: String,
        packageName: String,
    ): Result<GoogleTechBuildPlan>
}

class FirebaseGoogleTechBuilderClient : GoogleTechBuilderClient {

    private val techBuildSchema = Schema.obj(
        properties = mapOf(
            "technologyTitle" to Schema.string(description = "Concise title of the Google + Anika Inc technology build"),
            "architectureSummary" to Schema.string(description = "2-3 sentence overview of how Google Cloud, Firebase, Workspace, and Android connect"),
            "googleProductsStack" to Schema.array(
                items = Schema.string(),
                description = "List of connected Google products (e.g., Firebase AI Logic, Cloud Run, Firestore, Drive, Gmail, Sheets, Calendar, Secret Manager)",
            ),
            "backendCloudRunSpec" to Schema.string(description = "Concrete FastAPI/Cloud Run endpoint, Pub/Sub, and Secret Manager implementation plan"),
            "frontendComposeSpec" to Schema.string(description = "Concrete Jetpack Compose Material 3 frontend component, state, and dashboard wiring plan"),
            "backgroundCheckGates" to Schema.array(
                items = Schema.string(),
                description = "Verification checks for Auth, App Check, Workspace OAuth scopes, Firestore, and Base wallet isolation",
            ),
        ),
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = techBuildSchema
            },
        )
    }

    override suspend fun buildTechnologyBlueprint(
        objective: String,
        projectId: String,
        packageName: String,
    ): Result<GoogleTechBuildPlan> {
        val cleanObjective = objective.trim().ifBlank { GoogleTechBuilderUiState.DEFAULT_TECH_BUILD_PROMPT }
        val prompt = """
            You are Google's Lead Platform Architect partnering with Anika Incorporated (Garcia Sounds & IP-LIQUIDATOR).
            Produce an implementation blueprint for this objective:
            "$cleanObjective"

            Context constraints:
            - GCP / Firebase Project ID: $projectId
            - Android Package Name: $packageName (Jetpack Compose + Material 3 + WorkManager + OkHttp)
            - Cloud Run Bridge: FastAPI service with Firebase ID token verification and Secret Manager
            - Google Products: Firebase AI Logic (gemini-3.8-flash), Firebase Auth, App Check, Cloud Firestore, Drive, Gmail, Sheets, Docs, Calendar, Pub/Sub
            - Wallet Isolation: Base Mainnet (8453) / leonardg.base.eth cryptographic approvals stay strictly isolated from Google OAuth.
            Return structured JSON strictly matching the schema.
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                model.generateContent(prompt)
            }
            val rawJson = response.text
                ?: return Result.failure(IllegalStateException("Gemini returned an empty response."))
            val json = JSONObject(rawJson)
            val productsArr = json.optJSONArray("googleProductsStack")
            val gatesArr = json.optJSONArray("backgroundCheckGates")

            val products = if (productsArr == null) emptyList() else List(productsArr.length()) { i ->
                productsArr.optString(i)
            }.filter { it.isNotBlank() }

            val gates = if (gatesArr == null) emptyList() else List(gatesArr.length()) { i ->
                gatesArr.optString(i)
            }.filter { it.isNotBlank() }

            Result.success(
                GoogleTechBuildPlan(
                    technologyTitle = json.optString("technologyTitle", "Anika × Google Integrated Platform"),
                    modelUsed = "gemini-3.8-flash",
                    architectureSummary = json.optString("architectureSummary"),
                    googleProductsStack = products,
                    backendCloudRunSpec = json.optString("backendCloudRunSpec"),
                    frontendComposeSpec = json.optString("frontendComposeSpec"),
                    backgroundCheckGates = gates,
                    generatedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                ),
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Google technology build timed out", e)
            Result.failure(IllegalStateException("Google Gemini build timed out after 60 seconds. Please retry.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google technology build failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Google Gemini technology build failed.", e))
        }
    }
}
