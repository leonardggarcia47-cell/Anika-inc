package com.example.bridge

import android.util.Log
import com.example.wallet.GoogleWeeklySettlementEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

private const val TAG = "GoogleTechBuilder"
private const val TECH_PRIMARY_TIMEOUT_MS = 25_000L
private const val TECH_FALLBACK_TIMEOUT_MS = 35_000L
private val TECH_TRANSIENT_HTTP = Regex("\\b(?:429|503|504)\\b")
private val TECH_NON_TRANSIENT_HTTP = Regex("\\b(?:400|401|403)\\b")
private val TECH_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class IntegratedDashboardSection(val label: String) {
    ALL("All"),
    GEMINI_STUDIO("Gemini Studio"),
    CONNECTIONS("Connections"),
    ANDROID_TOOLS("Android Tools"),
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
                stackSummary = "Firebase.ai • gemini-4-hydrogen (failover: 3.5-flash-lite)",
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

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = techBuildSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in msg || TECH_NON_TRANSIENT_HTTP.containsMatchIn(msg)) return false
            return TECH_TRANSIENT_HTTP.containsMatchIn(msg) || TECH_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (model: GenerativeModel, modelId: String) -> T,
    ): T {
        try {
            return withTimeout(TECH_PRIMARY_TIMEOUT_MS) {
                block(primaryModel, "gemini-4-hydrogen")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary gemini-4-hydrogen timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(TECH_FALLBACK_TIMEOUT_MS) {
            block(fallbackModel, "gemini-3.5-flash-lite")
        }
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
            - Android Package Name: $packageName (Jetpack Compose + Material 3 + WorkManager + OkHttp + AppFunctions)
            - Cloud Run Bridge: FastAPI service with Firebase ID token verification, MCP/A2A endpoints, and Secret Manager
            - Google Products: Firebase AI Logic (gemini-4-hydrogen -> gemini-3.5-flash-lite), Firebase Auth, App Check, Cloud Firestore, Drive, Gmail, Sheets, Docs, Calendar, Pub/Sub
            - Wallet Isolation: Base Mainnet (8453) / leonardg.base.eth cryptographic approvals stay strictly isolated from Google OAuth.
            Return structured JSON strictly matching the schema.
        """.trimIndent()

        return try {
            val (rawJson, usedModel) = runWithFallback { model, modelId ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString() to modelId
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response."))
            }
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
                    modelUsed = usedModel,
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
