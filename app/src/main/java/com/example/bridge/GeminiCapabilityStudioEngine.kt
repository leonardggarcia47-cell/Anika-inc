package com.example.bridge

import android.content.Context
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
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

private const val CAP_TAG = "GeminiCapStudio"
private const val CAP_PRIMARY_TIMEOUT_MS = 25_000L
private const val CAP_FALLBACK_TIMEOUT_MS = 35_000L
private const val CAP_PREFS = "anika_gemini_capability_studio"
private const val KEY_SAVED_CAPS = "saved_capabilities_json"
private const val KEY_TOOL_LOGS = "tool_router_logs_json"

enum class GeminiCapabilityTarget(
    val label: String,
    val fileExt: String,
    val description: String,
) {
    APP_FUNCTION(
        label = "AppFunction",
        fileExt = "kt",
        description = "Android 16+ @AppFunction Kotlin spec & KDoc for system Gemini MCP exposure",
    ),
    FUNCTION_DECLARATION(
        label = "AI Tool Call",
        fileExt = "kt",
        description = "Firebase AI Logic FunctionDeclaration + Kotlin handler stub",
    ),
    MCP_TOOL(
        label = "MCP Server",
        fileExt = "json",
        description = "Remote Model Context Protocol JSON-RPC 2.0 tool schema",
    ),
    A2A_AGENT_CARD(
        label = "A2A Card",
        fileExt = "json",
        description = "Agent-to-Agent discovery manifest (.well-known/agent.json)",
    ),
    STRUCTURED_SCHEMA(
        label = "JSON Schema",
        fileExt = "kt",
        description = "Firebase.ai Schema.obj(...) + @Serializable Kotlin data contract",
    ),
}

data class GeneratedGeminiCapability(
    val id: String,
    val name: String,
    val target: GeminiCapabilityTarget,
    val objective: String,
    val codeArtifact: String,
    val integrationNotes: String,
    val modelUsed: String,
    val sha256Digest: String,
    val createdAtUtc: String,
)

data class LocalToolCallReceipt(
    val id: String,
    val toolName: String,
    val status: String,
    val latencyMs: Long,
    val responseJson: String,
    val sha256Digest: String,
    val executedAtUtc: String,
)

enum class LocalRouterTool(
    val toolName: String,
    val title: String,
    val description: String,
) {
    DEVICE_TELEMETRY(
        toolName = "get_device_telemetry",
        title = "Device Telemetry",
        description = "Returns live Android SDK, RAM, ABI, display refresh, network, and power state.",
    ),
    MANIFEST_POLICY_AUDIT(
        toolName = "get_manifest_policy_audit",
        title = "Play Policy Audit",
        description = "Audits declared AndroidManifest permissions against Play Creator Program rules.",
    ),
    GOOGLE_BINDINGS(
        toolName = "get_google_bindings",
        title = "Google Bindings",
        description = "Returns active GCP project IDs, Firestore DB ID, OAuth scope summary, and isolation rules.",
    ),
    ANIKA_A2A_CARD(
        toolName = "get_anika_a2a_card",
        title = "Anika A2A Card",
        description = "Builds the canonical /.well-known/agent.json discovery manifest for Anika Inc.",
    ),
    WORKMANAGER_STATUS(
        toolName = "get_workmanager_status",
        title = "WorkManager Jobs",
        description = "Inspects live periodic background worker queues on this device.",
    ),
}

fun sha256Hex(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}

interface GeminiCapabilityAiClient {
    suspend fun generateCapabilityStream(
        name: String,
        target: GeminiCapabilityTarget,
        objective: String,
        onPartial: (String) -> Unit,
    ): Result<GeneratedGeminiCapability>
}

class FirebaseGeminiCapabilityAiClient : GeminiCapabilityAiClient {

    private val schema = Schema.obj(
        properties = mapOf(
            "codeArtifact" to Schema.string(description = "Complete, ready-to-use Kotlin or JSON artifact matching the requested target format."),
            "integrationNotes" to Schema.string(description = "2-3 concise sentences explaining wiring, security boundaries, and testing."),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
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

    private fun isTransient(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val m = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in m || Regex("\\b(?:400|401|403)\\b").containsMatchIn(m)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(m) ||
                listOf("unavailable", "overloaded", "high demand", "quota", "rate limit", "resource exhausted").any { it in m }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T,
    ): T {
        try {
            return withTimeout(CAP_PRIMARY_TIMEOUT_MS) { block(primaryModel, "gemini-4-hydrogen") }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(CAP_TAG, "Primary timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransient(e)) throw e
            Log.w(CAP_TAG, "Primary transient failure; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(CAP_FALLBACK_TIMEOUT_MS) { block(fallbackModel, "gemini-3.5-flash-lite") }
    }

    override suspend fun generateCapabilityStream(
        name: String,
        target: GeminiCapabilityTarget,
        objective: String,
        onPartial: (String) -> Unit,
    ): Result<GeneratedGeminiCapability> {
        val cleanName = name.trim().ifBlank { "AnikaCapability" }
        val cleanObj = objective.trim().ifBlank { "Expose Anika Inc read-only audit lookup to Gemini." }
        val prompt = """
            You are a Principal Android & Gemini Platform Engineer for Anika Inc (package ${AnikaGoogleBindings.ANDROID_PACKAGE_NAME}).
            Generate a clean, production-grade ${target.label} (${target.description}) artifact named "$cleanName".
            Objective: $cleanObj

            Requirements:
            - Zero hardcoded API keys (use Firebase AI Logic via App Check or Firebase ID token Bearer auth).
            - Enforce Play Creator Program compliance (zero prohibited permissions).
            - Keep wallet/signing operations strictly behind explicit human approval gates.
            - Return raw JSON strictly matching the schema.
        """.trimIndent()

        return try {
            val (raw, modelId) = runWithFallback { model, id ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onPartial(sb.toString())
                    }
                }
                sb.toString() to id
            }
            if (raw.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty capability artifact."))
            }
            val json = JSONObject(raw)
            val artifact = json.optString("codeArtifact").ifBlank { raw }
            val notes = json.optString("integrationNotes", "Generated via Firebase AI Logic with App Check.")
            Result.success(
                GeneratedGeminiCapability(
                    id = "cap-${UUID.randomUUID().toString().take(8)}",
                    name = cleanName,
                    target = target,
                    objective = cleanObj,
                    codeArtifact = artifact,
                    integrationNotes = notes,
                    modelUsed = modelId,
                    sha256Digest = sha256Hex("$cleanName|${target.name}|$artifact"),
                    createdAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                ),
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Gemini generation timed out. Try again or use Instant Compiler.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(CAP_TAG, "Gemini capability build failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Gemini generation failed.", e))
        }
    }
}

object GeminiCapabilityStudioEngine {

    private fun toCamelCase(raw: String): String {
        val parts = raw.trim().split(Regex("[^A-Za-z0-9]+")).filter { it.isNotBlank() }
        if (parts.isEmpty()) return "anikaCapability"
        return parts.mapIndexed { idx, p ->
            val low = p.lowercase(Locale.US)
            if (idx == 0) low else low.replaceFirstChar { it.uppercaseChar() }
        }.joinToString("")
    }

    private fun toPascalCase(raw: String): String =
        toCamelCase(raw).replaceFirstChar { it.uppercaseChar() }

    private fun toSnakeCase(raw: String): String =
        raw.trim().lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "anika_capability" }

    fun compileDeterministicSpec(
        name: String,
        target: GeminiCapabilityTarget,
        objective: String,
    ): GeneratedGeminiCapability {
        val cleanName = name.trim().ifBlank { "AnikaAuditLookup" }
        val cleanObj = objective.trim().ifBlank { "Query Anika Inc verified status, audit hashes, and Google Bridge health." }
        val fnName = toCamelCase(cleanName)
        val clsName = toPascalCase(cleanName)
        val snakeName = toSnakeCase(cleanName)

        val artifact = when (target) {
            GeminiCapabilityTarget.APP_FUNCTION -> """
                package com.example.appfunctions

                import androidx.appfunctions.AppFunction
                import androidx.appfunctions.AppFunctionContext

                /**
                 * $cleanObj
                 * Exposed to Gemini on Android 16+ via AppFunctions (zero API key required).
                 */
                class ${clsName}Functions {
                    @AppFunction(isDescribedByKdoc = true)
                    suspend fun $fnName(
                        appFunctionContext: AppFunctionContext,
                        query: String,
                        includeSha256: Boolean = true,
                    ): ${clsName}Result {
                        val safeQuery = query.trim()
                        require(safeQuery.isNotEmpty()) { "Query cannot be blank." }
                        return ${clsName}Result(
                            query = safeQuery,
                            status = "VERIFIED_READ_ONLY",
                            requiresHumanApproval = false,
                            sha256Included = includeSha256,
                        )
                    }
                }

                data class ${clsName}Result(
                    val query: String,
                    val status: String,
                    val requiresHumanApproval: Boolean,
                    val sha256Included: Boolean,
                )
            """.trimIndent()

            GeminiCapabilityTarget.FUNCTION_DECLARATION -> """
                import com.google.firebase.ai.type.FunctionDeclaration
                import com.google.firebase.ai.type.FunctionResponsePart
                import com.google.firebase.ai.type.Schema
                import com.google.firebase.ai.type.Tool
                import kotlinx.serialization.json.JsonObject
                import kotlinx.serialization.json.buildJsonObject
                import kotlinx.serialization.json.put

                // Firebase AI Logic Tool Declaration — zero hardcoded API keys
                val ${fnName}Declaration = FunctionDeclaration(
                    name = "$snakeName",
                    description = "${cleanObj.replace("\"", "\\\"")}",
                    parameters = mapOf(
                        "query" to Schema.string(description = "Operator query or record ID"),
                        "dryRun" to Schema.boolean(description = "Keep true for read-only verification"),
                    ),
                )

                val ${fnName}Tool = Tool.functionDeclarations(listOf(${fnName}Declaration))

                fun handle${clsName}Call(args: JsonObject): FunctionResponsePart {
                    val query = args["query"]?.toString()?.trim('"').orEmpty()
                    return FunctionResponsePart(
                        name = "$snakeName",
                        response = buildJsonObject {
                            put("status", "OK")
                            put("query", query)
                            put("approvalGate", "HUMAN_REQUIRED_FOR_WRITES")
                        },
                    )
                }
            """.trimIndent()

            GeminiCapabilityTarget.MCP_TOOL -> JSONObject().apply {
                put("jsonrpc", "2.0")
                put("protocolVersion", "2025-03-26")
                put(
                    "tool",
                    JSONObject().apply {
                        put("name", "anika.$snakeName")
                        put("description", cleanObj)
                        put(
                            "inputSchema",
                            JSONObject().apply {
                                put("type", "object")
                                put(
                                    "properties",
                                    JSONObject().apply {
                                        put("query", JSONObject().put("type", "string").put("description", "Search term or entity ID"))
                                        put("includeAuditHash", JSONObject().put("type", "boolean").put("default", true))
                                    },
                                )
                                put("required", JSONArray().put("query"))
                            },
                        )
                        put("annotations", JSONObject().put("readOnlyHint", true).put("destructiveHint", false))
                    },
                )
            }.toString(2)

            GeminiCapabilityTarget.A2A_AGENT_CARD -> JSONObject().apply {
                put("name", "Anika $cleanName Agent")
                put("description", cleanObj)
                put("url", CloudBridgeClient.DEFAULT_CLOUD_RUN_URL)
                put("version", "1.0.0")
                put("capabilities", JSONObject().put("streaming", true).put("pushNotifications", false).put("stateTransitionHistory", true))
                put("authentication", JSONObject().put("schemes", JSONArray().put("Bearer")))
                put(
                    "skills",
                    JSONArray().put(
                        JSONObject().apply {
                            put("id", snakeName)
                            put("name", cleanName)
                            put("description", cleanObj)
                            put("tags", JSONArray().put("anika").put("android").put("gemini"))
                        },
                    ),
                )
            }.toString(2)

            GeminiCapabilityTarget.STRUCTURED_SCHEMA -> """
                import com.google.firebase.ai.type.Schema
                import kotlinx.serialization.Serializable

                @Serializable
                data class ${clsName}Output(
                    val title: String,
                    val status: String,
                    val findings: List<String>,
                    val confidenceScore: Double,
                    val requiresApproval: Boolean,
                )

                val ${fnName}Schema = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Concise title for $cleanName"),
                        "status" to Schema.enumeration(values = listOf("VERIFIED", "WARNING", "BLOCKED"), description = "Verification status"),
                        "findings" to Schema.array(items = Schema.string(), description = "Concrete evidence-backed findings"),
                        "confidenceScore" to Schema.double(description = "0.0 to 1.0 confidence score"),
                        "requiresApproval" to Schema.boolean(description = "True if any write or spend needs operator approval"),
                    ),
                )
            """.trimIndent()
        }

        val notes = when (target) {
            GeminiCapabilityTarget.APP_FUNCTION ->
                "Add androidx.appfunctions + KSP when targeting Android 16+ system Gemini discovery. Keep write actions behind explicit confirmation."
            GeminiCapabilityTarget.FUNCTION_DECLARATION ->
                "Register ${fnName}Tool on Firebase.ai.generativeModel(modelName = \"gemini-4-hydrogen\") with ThinkingLevel.LOW and gemini-3.5-flash-lite failover."
            GeminiCapabilityTarget.MCP_TOOL ->
                "Serve behind Cloud Run FastAPI with Firebase ID token verification. Never expose client secrets or private keys in MCP tool responses."
            GeminiCapabilityTarget.A2A_AGENT_CARD ->
                "Publish at /.well-known/agent.json on your Cloud Run Bridge host so external A2A orchestrators can discover read-only skills."
            GeminiCapabilityTarget.STRUCTURED_SCHEMA ->
                "Pair with responseMimeType = \"application/json\", maxOutputTokens = 4096, and generateContentStream() for reliable raw JSON output."
        }

        return GeneratedGeminiCapability(
            id = "cap-${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            target = target,
            objective = cleanObj,
            codeArtifact = artifact,
            integrationNotes = notes,
            modelUsed = "deterministic-compiler-v1",
            sha256Digest = sha256Hex("$cleanName|${target.name}|$artifact"),
            createdAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
        )
    }

    fun executeLocalRouterTool(context: Context, tool: LocalRouterTool): LocalToolCallReceipt {
        val start = System.currentTimeMillis()
        val payload: String = when (tool) {
            LocalRouterTool.DEVICE_TELEMETRY -> {
                val t = AndroidPlatformToolsEngine.captureTelemetry(context)
                JSONObject().apply {
                    put("tool", tool.toolName)
                    put("manufacturer", t.manufacturer)
                    put("model", t.model)
                    put("sdkInt", t.sdkInt)
                    put("abis", t.supportedAbis)
                    put("cpuCores", t.cpuCores)
                    put("totalRamMb", t.totalRamMb)
                    put("availRamMb", t.availRamMb)
                    put("displayHz", t.refreshRateHz)
                    put("network", t.networkTransport)
                    put("metered", t.isMetered)
                    put("powerSave", t.isPowerSaveMode)
                    put("firebaseApps", t.firebaseAppCount)
                }.toString(2)
            }
            LocalRouterTool.MANIFEST_POLICY_AUDIT -> {
                val a = AndroidPlatformToolsEngine.auditManifestPermissions(context)
                JSONObject().apply {
                    put("tool", tool.toolName)
                    put("packageName", a.packageName)
                    put("creatorEligible", a.isCreatorCompliant)
                    put("declaredCount", a.declaredPermissions.size)
                    put("prohibitedFound", JSONArray(a.prohibitedHits))
                    put("sensitiveFound", JSONArray(a.sensitiveHits))
                    put("targetSdk", a.targetSdk)
                    put("auditSha256", a.sha256Digest)
                }.toString(2)
            }
            LocalRouterTool.GOOGLE_BINDINGS -> JSONObject().apply {
                put("tool", tool.toolName)
                put("gcpProjectId", AnikaGoogleBindings.GCP_PROJECT_ID)
                put("workspaceProjectId", AnikaGoogleBindings.WORKSPACE_PROJECT_ID)
                put("firestoreDb", AnikaGoogleBindings.FIRESTORE_DATABASE_ID)
                put("primaryModel", "gemini-4-hydrogen (LOW)")
                put("fallbackModel", "gemini-3.5-flash-lite (MINIMAL)")
                put("appCheckEnforced", true)
                put("walletIsolation", "Base 8453 signing isolated from Google OAuth")
            }.toString(2)
            LocalRouterTool.ANIKA_A2A_CARD -> ConnectionsHubEngine.buildAnikaAgentCardJson()
            LocalRouterTool.WORKMANAGER_STATUS -> {
                val jobs = AndroidPlatformToolsEngine.inspectWorkManagerJobs(context)
                JSONObject().apply {
                    put("tool", tool.toolName)
                    put(
                        "queues",
                        JSONArray().apply {
                            jobs.forEach { j ->
                                put(
                                    JSONObject()
                                        .put("name", j.uniqueName)
                                        .put("state", j.stateLabel)
                                        .put("runAttemptCount", j.runAttemptCount),
                                )
                            }
                        },
                    )
                }.toString(2)
            }
        }
        val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
        val receipt = LocalToolCallReceipt(
            id = "call-${UUID.randomUUID().toString().take(8)}",
            toolName = tool.toolName,
            status = "OK",
            latencyMs = latency,
            responseJson = payload,
            sha256Digest = sha256Hex(payload),
            executedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
        )
        saveToolReceipt(context, receipt)
        return receipt
    }

    fun saveCapability(context: Context, cap: GeneratedGeminiCapability): List<GeneratedGeminiCapability> {
        val current = loadSavedCapabilities(context).toMutableList()
        current.add(0, cap)
        val trimmed = current.take(25)
        val arr = JSONArray().apply {
            trimmed.forEach { c ->
                put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("target", c.target.name)
                        put("objective", c.objective)
                        put("codeArtifact", c.codeArtifact)
                        put("integrationNotes", c.integrationNotes)
                        put("modelUsed", c.modelUsed)
                        put("sha256Digest", c.sha256Digest)
                        put("createdAtUtc", c.createdAtUtc)
                    },
                )
            }
        }
        context.applicationContext.getSharedPreferences(CAP_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAVED_CAPS, arr.toString())
            .apply()
        return trimmed
    }

    fun loadSavedCapabilities(context: Context): List<GeneratedGeminiCapability> {
        val raw = context.applicationContext.getSharedPreferences(CAP_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SAVED_CAPS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                GeneratedGeminiCapability(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    target = runCatching { GeminiCapabilityTarget.valueOf(o.optString("target")) }
                        .getOrDefault(GeminiCapabilityTarget.APP_FUNCTION),
                    objective = o.optString("objective"),
                    codeArtifact = o.optString("codeArtifact"),
                    integrationNotes = o.optString("integrationNotes"),
                    modelUsed = o.optString("modelUsed"),
                    sha256Digest = o.optString("sha256Digest"),
                    createdAtUtc = o.optString("createdAtUtc"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun deleteCapability(context: Context, id: String): List<GeneratedGeminiCapability> {
        val filtered = loadSavedCapabilities(context).filterNot { it.id == id }
        val arr = JSONArray().apply {
            filtered.forEach { c ->
                put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("target", c.target.name)
                        put("objective", c.objective)
                        put("codeArtifact", c.codeArtifact)
                        put("integrationNotes", c.integrationNotes)
                        put("modelUsed", c.modelUsed)
                        put("sha256Digest", c.sha256Digest)
                        put("createdAtUtc", c.createdAtUtc)
                    },
                )
            }
        }
        context.applicationContext.getSharedPreferences(CAP_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAVED_CAPS, arr.toString())
            .apply()
        return filtered
    }

    private fun saveToolReceipt(context: Context, receipt: LocalToolCallReceipt) {
        val current = loadToolReceipts(context).toMutableList()
        current.add(0, receipt)
        val arr = JSONArray().apply {
            current.take(20).forEach { r ->
                put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("toolName", r.toolName)
                        put("status", r.status)
                        put("latencyMs", r.latencyMs)
                        put("responseJson", r.responseJson)
                        put("sha256Digest", r.sha256Digest)
                        put("executedAtUtc", r.executedAtUtc)
                    },
                )
            }
        }
        context.applicationContext.getSharedPreferences(CAP_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TOOL_LOGS, arr.toString())
            .apply()
    }

    fun loadToolReceipts(context: Context): List<LocalToolCallReceipt> {
        val raw = context.applicationContext.getSharedPreferences(CAP_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_TOOL_LOGS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                LocalToolCallReceipt(
                    id = o.optString("id"),
                    toolName = o.optString("toolName"),
                    status = o.optString("status"),
                    latencyMs = o.optLong("latencyMs"),
                    responseJson = o.optString("responseJson"),
                    sha256Digest = o.optString("sha256Digest"),
                    executedAtUtc = o.optString("executedAtUtc"),
                )
            }
        }.getOrDefault(emptyList())
    }
}
