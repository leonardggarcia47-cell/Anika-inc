package com.example.bridge

import android.content.Context
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

private const val BACKEND_BRIDGE_MIRROR_PREFS = "anika_backend_tools_mirror_v1"
private const val KEY_CUSTOM_BACKEND_TOOLS = "custom_backend_tools_json"

/**
 * Mirrors ANIKA's Cloud Run Python backend tools on-device cleanly:
 * - When a Cloud Run Bridge URL + Firebase ID Token are configured, dispatches live HTTPS calls
 *   via [HttpAnikaGoogleBridgeClient.executeBackendTool].
 * - When operating offline or in unauthenticated preview, runs transparent local deterministic
 *   verification clearly tagged [LOCAL_SANDBOX_MIRROR] without faking remote HTTP delivery.
 */
object BackendToolsOrchestratorEngine {

    val builtInCatalog: List<BackendToolSpec> = listOf(
        BackendToolSpec(
            toolId = "inspect_bank_treasury_positions",
            title = "Treasury Liquidity & Zero-Balance Sweep Analyzer",
            domain = "BANKING",
            permissionTier = "READ",
            requiredScope = "backend_tools:read",
            description = "Analyzes inter-entity cash concentration, reserve coverage, and zero-balance pooling targets.",
        ),
        BackendToolSpec(
            toolId = "reconcile_camt053_bank_statement",
            title = "ISO 20022 CAMT.053 / CSV Statement Reconciler",
            domain = "BANKING",
            permissionTier = "READ",
            requiredScope = "backend_tools:read",
            description = "Matches inbound bank statement lines against expected ledger settlements with SHA-256 proofs.",
        ),
        BackendToolSpec(
            toolId = "evaluate_ofac_sanctions_screen",
            title = "OFAC SDN & Jurisdictional Compliance Pre-Screen",
            domain = "BANKING",
            permissionTier = "READ",
            requiredScope = "backend_tools:read",
            description = "Screens beneficiary name, jurisdiction country code, and wire metadata before clearing.",
        ),
        BackendToolSpec(
            toolId = "stage_bank_iso20022_clearing",
            title = "Protected ISO 20022 Clearing Batch Writer",
            domain = "BANKING",
            permissionTier = "CRITICAL_FINANCIAL_OWNERSHIP",
            requiredScope = "backend_tools:critical_write",
            description = "Validates ABA routing, screens OFAC, and stages immutable clearing batch requiring explicit operator auth.",
        ),
        BackendToolSpec(
            toolId = "analyze_android_build_manifest",
            title = "Android Gradle & R8 Build Manifest Inspector",
            domain = "BUILD_ORCHESTRATION",
            permissionTier = "READ",
            requiredScope = "backend_tools:read",
            description = "Scores compileSdk, targetSdk, R8 minification, and emits deterministic Gradle hardening diffs.",
        ),
        BackendToolSpec(
            toolId = "evaluate_autonomous_decision_matrix",
            title = "Super-Intelligent Read/Write Decision Matrix",
            domain = "INTELLIGENT_AGENT",
            permissionTier = "READ",
            requiredScope = "backend_tools:read",
            description = "Ranks recommended build updates, bank skills, and tool generation actions with utility & risk scores.",
        ),
        BackendToolSpec(
            toolId = "generate_backend_tool_blueprint",
            title = "Dynamic Tool Generator & Registry Writer",
            domain = "INTELLIGENT_AGENT",
            permissionTier = "WRITE",
            requiredScope = "backend_tools:write",
            description = "Synthesizes, SHA-256 signs, and registers a new backend + Android bridge tool into the catalog.",
        ),
    )

    fun listCatalog(context: Context): List<BackendToolSpec> {
        val raw = context.applicationContext
            .getSharedPreferences(BACKEND_BRIDGE_MIRROR_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_BACKEND_TOOLS, null)
            ?: return builtInCatalog
        val custom = runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                BackendToolSpec(
                    toolId = o.optString("toolId"),
                    title = o.optString("title"),
                    domain = o.optString("domain"),
                    permissionTier = o.optString("permissionTier", "READ"),
                    requiredScope = o.optString("requiredScope", "backend_tools:read"),
                    description = o.optString("description"),
                    origin = o.optString("origin", "DYNAMIC_GENERATED"),
                    artifactHash = o.optString("artifactHash", ""),
                )
            }
        }.getOrDefault(emptyList())
        return builtInCatalog + custom
    }

    fun registerDynamicBackendTool(
        context: Context,
        toolId: String,
        title: String,
        domain: String,
        permissionTier: String,
        description: String,
    ): BackendToolSpec {
        val cleanId = toolId.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_]"), "_")
            .trim('_')
            .ifBlank { "custom_tool_${System.currentTimeMillis() % 10000}" }
        val mode = if (permissionTier.equals("WRITE", ignoreCase = true)) "WRITE" else "READ"
        val scope = if (mode == "WRITE") "backend_tools:write" else "backend_tools:read"
        val hash = sha256Hex("$cleanId|$title|$domain|$mode|$description")
        val spec = BackendToolSpec(
            toolId = cleanId,
            title = title.trim().ifBlank { cleanId },
            domain = domain.trim().uppercase(Locale.US).ifBlank { "INTELLIGENT_AGENT" },
            permissionTier = mode,
            requiredScope = scope,
            description = description.trim().ifBlank { "Generated dynamic backend tool" },
            origin = "DYNAMIC_GENERATED",
            artifactHash = hash,
        )
        val prefs = context.applicationContext.getSharedPreferences(BACKEND_BRIDGE_MIRROR_PREFS, Context.MODE_PRIVATE)
        val existing = runCatching {
            JSONArray(prefs.getString(KEY_CUSTOM_BACKEND_TOOLS, "[]") ?: "[]")
        }.getOrDefault(JSONArray())
        val updated = JSONArray()
        for (i in 0 until existing.length()) {
            val o = existing.optJSONObject(i) ?: continue
            if (o.optString("toolId") != cleanId) updated.put(o)
        }
        updated.put(
            JSONObject()
                .put("toolId", spec.toolId)
                .put("title", spec.title)
                .put("domain", spec.domain)
                .put("permissionTier", spec.permissionTier)
                .put("requiredScope", spec.requiredScope)
                .put("description", spec.description)
                .put("origin", spec.origin)
                .put("artifactHash", spec.artifactHash),
        )
        prefs.edit().putString(KEY_CUSTOM_BACKEND_TOOLS, updated.toString()).apply()
        return spec
    }

    suspend fun dispatchTool(
        context: Context,
        bridgeClient: AnikaGoogleBridgeClient,
        bridgeBaseUrl: String,
        firebaseIdToken: String,
        toolId: String,
        params: Map<String, Any> = emptyMap(),
        authorizationReason: String = "",
        explicitAuthToken: String = "",
    ): BackendToolExecutionResponse {
        val hasLiveConfig = bridgeBaseUrl.trim().isNotBlank() && firebaseIdToken.trim().isNotBlank()
        if (hasLiveConfig) {
            val remote = bridgeClient.executeBackendTool(
                baseUrl = bridgeBaseUrl,
                firebaseIdToken = firebaseIdToken,
                toolId = toolId,
                params = params,
                authorizationReason = authorizationReason,
                explicitAuthToken = explicitAuthToken,
            )
            if (remote.isSuccess) {
                return remote.getOrThrow()
            }
        }
        return executeLocalMirror(context, toolId, params, hasLiveConfig)
    }

    private fun executeLocalMirror(
        context: Context,
        toolId: String,
        params: Map<String, Any>,
        attemptedRemote: Boolean,
    ): BackendToolExecutionResponse {
        val catalog = listCatalog(context)
        val spec = catalog.firstOrNull { it.toolId == toolId }
            ?: BackendToolSpec(toolId, toolId, "INTELLIGENT_AGENT", "READ", "backend_tools:read", "Custom dynamic tool", "DYNAMIC_GENERATED")
        val now = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        val resObj = JSONObject()
        when (toolId) {
            "inspect_bank_treasury_positions" -> {
                val op = (params["operating_cash_usd"] as? Number)?.toDouble() ?: 250000.0
                val res = (params["reserve_cash_usd"] as? Number)?.toDouble() ?: 125000.0
                val total = op + res
                val delta = (total * 0.30) - res
                resObj.put("total_liquidity_usd", total)
                resObj.put("recommended_sweep_usd", String.format(Locale.US, "%.2f", delta).toDouble())
                resObj.put(
                    "recommendation",
                    if (delta > 0) "Sweep $${String.format(Locale.US, "%,.2f", delta)} to reserve vault"
                    else "Reserve buffer compliant (+$${String.format(Locale.US, "%,.2f", -delta)})",
                )
            }
            "analyze_android_build_manifest" -> {
                val minify = (params["is_minify_enabled"] as? Boolean) ?: false
                val targetSdk = (params["target_sdk"] as? Number)?.toInt() ?: 36
                val score = 65 + (if (targetSdk >= 35) 15 else 0) + (if (minify) 15 else 0)
                resObj.put("compile_sdk", (params["compile_sdk"] as? Number)?.toInt() ?: 36)
                resObj.put("target_sdk", targetSdk)
                resObj.put("readiness_score", score)
                resObj.put("status", if (score >= 90) "OPTIMIZED" else "PATCH_RECOMMENDED")
            }
            "evaluate_ofac_sanctions_screen" -> {
                val name = params["counterparty_name"]?.toString().orEmpty().ifBlank { "Vendor LLC" }
                val country = params["country_code"]?.toString().orEmpty().uppercase(Locale.US).ifBlank { "US" }
                val blockedCountry = country in setOf("KP", "IR", "SY", "CU", "RU", "BY")
                val blockedName = listOf("sdn_test", "sanctioned", "ofac_blocked").any { name.lowercase(Locale.US).contains(it) }
                resObj.put("counterparty_name", name)
                resObj.put("country_code", country)
                resObj.put("screen_passed", !blockedCountry && !blockedName)
                resObj.put("status", if (!blockedCountry && !blockedName) "CLEAR" else "BLOCK_ESCALATE")
            }
            "generate_backend_tool_blueprint" -> {
                val reg = registerDynamicBackendTool(
                    context = context,
                    toolId = params["tool_id"]?.toString().orEmpty().ifBlank { "auto_tool_${System.currentTimeMillis() % 1000}" },
                    title = params["title"]?.toString().orEmpty(),
                    domain = params["domain"]?.toString().orEmpty(),
                    permissionTier = params["permission_tier"]?.toString().orEmpty(),
                    description = params["description"]?.toString().orEmpty(),
                )
                resObj.put("tool_id", reg.toolId)
                resObj.put("artifact_hash", reg.artifactHash)
                resObj.put("status", "REGISTERED_LOCAL_AND_BRIDGE_READY")
            }
            else -> {
                resObj.put("tool_id", spec.toolId)
                resObj.put("origin", spec.origin)
                resObj.put("status", "EXECUTED_LOCAL_MIRROR")
                resObj.put("params", JSONObject(params))
            }
        }
        val channel = if (attemptedRemote) "LOCAL_SANDBOX_FALLBACK" else "LOCAL_SANDBOX_MIRROR"
        resObj.put("channel", channel)
        resObj.put("executed_at_utc", now)
        return BackendToolExecutionResponse(
            toolId = spec.toolId,
            domain = spec.domain,
            permissionTier = spec.permissionTier,
            scopeEnforced = spec.requiredScope,
            executionChannel = channel,
            resultJson = resObj.toString(2),
            summary = resObj.optString("recommendation")
                .ifBlank { resObj.optString("status") }
                .ifBlank { "Executed ${spec.toolId}" },
            executedAtUtc = now,
        )
    }
}
