package com.example.bridge

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.PowerManager
import android.provider.CalendarContract
import android.provider.Settings
import android.view.Display
import android.view.Surface
import androidx.core.net.toUri
import androidx.work.WorkManager
import com.example.BuildConfig
import com.example.wallet.GoogleWeeklySettlementEngine
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class RawHttpResponse(
    val code: Int,
    val body: String,
    val latencyMs: Long,
    val error: String? = null,
)

interface ConnectionHttpTransport {
    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): RawHttpResponse
    suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String> = emptyMap()): RawHttpResponse
}

class OkHttpConnectionTransport(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build(),
) : ConnectionHttpTransport {
    override suspend fun get(url: String, headers: Map<String, String>): RawHttpResponse =
        withContext(Dispatchers.IO) {
            val start = System.currentTimeMillis()
            try {
                val rb = Request.Builder().url(url).get()
                headers.forEach { (k, v) -> rb.addHeader(k, v) }
                client.newCall(rb.build()).execute().use { resp ->
                    RawHttpResponse(
                        code = resp.code,
                        body = resp.body?.string().orEmpty().take(32_000),
                        latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                    )
                }
            } catch (e: Exception) {
                RawHttpResponse(
                    code = -1,
                    body = "",
                    latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                    error = e.localizedMessage ?: e.javaClass.simpleName,
                )
            }
        }

    override suspend fun postJson(
        url: String,
        jsonBody: String,
        headers: Map<String, String>,
    ): RawHttpResponse = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        try {
            val rb = Request.Builder()
                .url(url)
                .post(jsonBody.toRequestBody("application/json".toMediaType()))
                .addHeader("Accept", "application/json, text/event-stream")
            headers.forEach { (k, v) -> rb.addHeader(k, v) }
            client.newCall(rb.build()).execute().use { resp ->
                RawHttpResponse(
                    code = resp.code,
                    body = resp.body?.string().orEmpty().take(32_000),
                    latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                )
            }
        } catch (e: Exception) {
            RawHttpResponse(
                code = -1,
                body = "",
                latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                error = e.localizedMessage ?: e.javaClass.simpleName,
            )
        }
    }
}

data class McpProbeResult(
    val endpointUrl: String,
    val reachable: Boolean,
    val httpStatus: Int,
    val latencyMs: Long,
    val serverName: String,
    val toolNames: List<String>,
    val summary: String,
    val checkedAtUtc: String,
)

data class A2aDiscoveryResult(
    val agentCardUrl: String,
    val reachable: Boolean,
    val httpStatus: Int,
    val latencyMs: Long,
    val agentName: String,
    val version: String,
    val skills: List<String>,
    val streamingSupported: Boolean,
    val summary: String,
    val checkedAtUtc: String,
)

data class GoogleConnectorEntry(
    val id: String,
    val name: String,
    val category: String,
    val protocolOrScope: String,
    val statusLabel: String,
    val consoleUrl: String,
)

object ConnectionsHubEngine {

    val presetMcpEndpoints: List<Pair<String, String>> = listOf(
        "Anika Cloud Run Bridge" to "${CloudBridgeClient.DEFAULT_CLOUD_RUN_URL}/mcp",
        "Local Dev MCP" to "http://10.0.2.2:8080/mcp",
    )

    val presetA2aHosts: List<Pair<String, String>> = listOf(
        "Anika Cloud Run A2A" to CloudBridgeClient.DEFAULT_CLOUD_RUN_URL,
        "Local Dev A2A" to "http://10.0.2.2:8080",
    )

    fun buildAnikaAgentCardJson(): String = JSONObject().apply {
        put("name", "Anika Inc Orchestrator Agent")
        put("description", "Android-native Google Workspace, Gemini 4 Hydrogen, Legal Automation, and Base 8453 read-only audit agent.")
        put("url", CloudBridgeClient.DEFAULT_CLOUD_RUN_URL)
        put("version", BuildConfig.VERSION_NAME)
        put("provider", JSONObject().put("organization", "Anika Incorporated").put("url", "https://anika-inc.example"))
        put(
            "capabilities",
            JSONObject()
                .put("streaming", true)
                .put("pushNotifications", false)
                .put("stateTransitionHistory", true),
        )
        put("authentication", JSONObject().put("schemes", JSONArray().put("Bearer")))
        put(
            "skills",
            JSONArray()
                .put(JSONObject().put("id", "google_bridge_health").put("name", "Google Bridge Health"))
                .put(JSONObject().put("id", "android_policy_audit").put("name", "Play Creator Policy Audit"))
                .put(JSONObject().put("id", "legal_citation_verify").put("name", "CourtListener Citation Check"))
                .put(JSONObject().put("id", "ucc_registry_search").put("name", "UCC & Corporate Search")),
        )
    }.toString(2)

    suspend fun probeMcpServer(
        endpointUrl: String,
        bearerToken: String? = null,
        transport: ConnectionHttpTransport = OkHttpConnectionTransport(),
    ): McpProbeResult {
        val cleanUrl = endpointUrl.trim()
        val now = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
            return McpProbeResult(cleanUrl, false, 0, 0L, "", emptyList(), "Enter a valid http(s):// MCP endpoint URL.", now)
        }
        val headers = if (!bearerToken.isNullOrBlank()) mapOf("Authorization" to "Bearer $bearerToken") else emptyMap()
        val initPayload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "initialize")
            put(
                "params",
                JSONObject()
                    .put("protocolVersion", "2025-03-26")
                    .put("capabilities", JSONObject())
                    .put("clientInfo", JSONObject().put("name", "AnikaAndroid").put("version", BuildConfig.VERSION_NAME)),
            )
        }.toString()

        val resp = transport.postJson(cleanUrl, initPayload, headers)
        if (resp.code !in 200..299) {
            return McpProbeResult(
                endpointUrl = cleanUrl,
                reachable = false,
                httpStatus = resp.code,
                latencyMs = resp.latencyMs,
                serverName = "",
                toolNames = emptyList(),
                summary = resp.error ?: "HTTP ${resp.code} from MCP endpoint.",
                checkedAtUtc = now,
            )
        }

        val parsed = runCatching { JSONObject(resp.body) }.getOrNull()
        val serverName = parsed?.optJSONObject("result")?.optJSONObject("serverInfo")?.optString("name").orEmpty()
            .ifBlank { "MCP Server" }

        val listPayload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 2)
            put("method", "tools/list")
            put("params", JSONObject())
        }.toString()
        val toolsResp = transport.postJson(cleanUrl, listPayload, headers)
        val tools = mutableListOf<String>()
        if (toolsResp.code in 200..299) {
            runCatching {
                val arr = JSONObject(toolsResp.body).optJSONObject("result")?.optJSONArray("tools")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val name = arr.optJSONObject(i)?.optString("name").orEmpty()
                        if (name.isNotBlank()) tools.add(name)
                    }
                }
            }
        }
        return McpProbeResult(
            endpointUrl = cleanUrl,
            reachable = true,
            httpStatus = resp.code,
            latencyMs = resp.latencyMs,
            serverName = serverName,
            toolNames = tools,
            summary = "Connected to $serverName (${resp.latencyMs}ms) • ${tools.size} tools listed.",
            checkedAtUtc = now,
        )
    }

    suspend fun probeA2aAgentCard(
        baseUrl: String,
        transport: ConnectionHttpTransport = OkHttpConnectionTransport(),
    ): A2aDiscoveryResult {
        val cleanBase = baseUrl.trim().trimEnd('/')
        val cardUrl = if (cleanBase.endsWith("/.well-known/agent.json")) cleanBase else "$cleanBase/.well-known/agent.json"
        val now = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        if (!cardUrl.startsWith("https://") && !cardUrl.startsWith("http://")) {
            return A2aDiscoveryResult(cardUrl, false, 0, 0L, "", "", emptyList(), false, "Enter a valid http(s):// host URL.", now)
        }
        val resp = transport.get(cardUrl)
        if (resp.code !in 200..299) {
            return A2aDiscoveryResult(
                agentCardUrl = cardUrl,
                reachable = false,
                httpStatus = resp.code,
                latencyMs = resp.latencyMs,
                agentName = "",
                version = "",
                skills = emptyList(),
                streamingSupported = false,
                summary = resp.error ?: "HTTP ${resp.code} fetching agent.json.",
                checkedAtUtc = now,
            )
        }
        val json = runCatching { JSONObject(resp.body) }.getOrNull()
            ?: return A2aDiscoveryResult(cardUrl, false, resp.code, resp.latencyMs, "", "", emptyList(), false, "Endpoint returned non-JSON body.", now)
        val agentName = json.optString("name", "Unnamed Agent")
        val version = json.optString("version", "0.0.0")
        val streaming = json.optJSONObject("capabilities")?.optBoolean("streaming", false) ?: false
        val skills = mutableListOf<String>()
        val skillsArr = json.optJSONArray("skills")
        if (skillsArr != null) {
            for (i in 0 until skillsArr.length()) {
                val label = skillsArr.optJSONObject(i)?.optString("name")
                    ?.takeIf { it.isNotBlank() }
                    ?: skillsArr.optJSONObject(i)?.optString("id").orEmpty()
                if (label.isNotBlank()) skills.add(label)
            }
        }
        return A2aDiscoveryResult(
            agentCardUrl = cardUrl,
            reachable = true,
            httpStatus = resp.code,
            latencyMs = resp.latencyMs,
            agentName = agentName,
            version = version,
            skills = skills,
            streamingSupported = streaming,
            summary = "Discovered $agentName v$version (${skills.size} skills, streaming=$streaming).",
            checkedAtUtc = now,
        )
    }

    fun googleConnectorMatrix(): List<GoogleConnectorEntry> = listOf(
        GoogleConnectorEntry("ai_logic", "Firebase AI Logic (Gemini)", "AI Engine", "gemini-4-hydrogen LOW → gemini-3.5-flash-lite", "ACTIVE SDK", "https://console.firebase.google.com/project/${AnikaGoogleBindings.GCP_PROJECT_ID}"),
        GoogleConnectorEntry("app_check", "Firebase App Check", "Zero-Key Security", "Debug / reCAPTCHA Enterprise Attestation", "ACTIVE", "https://console.firebase.google.com/project/${AnikaGoogleBindings.GCP_PROJECT_ID}/appcheck"),
        GoogleConnectorEntry("firestore", "Cloud Firestore Named DB", "Persistence", AnikaGoogleBindings.FIRESTORE_DATABASE_ID, "CONFIGURED", "https://console.firebase.google.com/project/${AnikaGoogleBindings.GCP_PROJECT_ID}/firestore"),
        GoogleConnectorEntry("cloud_run", "Cloud Run Bridge", "API Gateway", "Firebase ID Token Bearer • FastAPI + MCP", "ENDPOINT READY", "https://console.cloud.google.com/run?project=${AnikaGoogleBindings.GCP_PROJECT_ID}"),
        GoogleConnectorEntry("drive", "Google Drive API", "Workspace", "drive.file / drive.metadata.readonly", "BRIDGE OAUTH", "https://drive.google.com"),
        GoogleConnectorEntry("gmail", "Gmail API", "Workspace", "gmail.readonly / gmail.send (approval gated)", "BRIDGE OAUTH", "https://mail.google.com"),
        GoogleConnectorEntry("sheets", "Google Sheets API", "Workspace", "spreadsheets (ledger & royalty export)", "BRIDGE OAUTH", "https://sheets.google.com"),
        GoogleConnectorEntry("docs", "Google Docs API", "Workspace", "documents (contracts & legal briefs)", "BRIDGE OAUTH", "https://docs.google.com"),
        GoogleConnectorEntry("calendar", "Google Calendar API", "Workspace", "calendar.events (FRCP deadline sync)", "BRIDGE OAUTH", "https://calendar.google.com"),
        GoogleConnectorEntry("secret_mgr", "Secret Manager", "Zero-Key Security", "Server-side only — never in APK", "CLOUD ONLY", "https://console.cloud.google.com/security/secret-manager?project=${AnikaGoogleBindings.GCP_PROJECT_ID}"),
        GoogleConnectorEntry("pubsub", "Cloud Pub/Sub", "Events", "Topic: anika-bridge-events", "CONFIGURED", "https://console.cloud.google.com/cloudpubsub?project=${AnikaGoogleBindings.GCP_PROJECT_ID}"),
        GoogleConnectorEntry("app_functions", "Android AppFunctions", "On-Device MCP", "Android 16+ @AppFunction schema ready", "SPEC READY", "https://developer.android.com/ai/appfunctions"),
    )
}

data class AndroidDeviceTelemetry(
    val manufacturer: String,
    val model: String,
    val sdkInt: Int,
    val releaseVersion: String,
    val supportedAbis: String,
    val cpuCores: Int,
    val totalRamMb: Long,
    val availRamMb: Long,
    val isLowMemory: Boolean,
    val refreshRateHz: Float,
    val rotationLabel: String,
    val networkTransport: String,
    val isMetered: Boolean,
    val isPowerSaveMode: Boolean,
    val firebaseAppCount: Int,
    val appVersion: String,
)

data class PlayCreatorPermissionAudit(
    val packageName: String,
    val targetSdk: Int,
    val minSdk: Int,
    val declaredPermissions: List<String>,
    val prohibitedHits: List<String>,
    val sensitiveHits: List<String>,
    val isCreatorCompliant: Boolean,
    val sha256Digest: String,
    val checkedAtUtc: String,
)

data class WorkManagerJobSnapshot(
    val uniqueName: String,
    val stateLabel: String,
    val runAttemptCount: Int,
)

object AndroidPlatformToolsEngine {

    private val CREATOR_PROHIBITED_PERMISSIONS = setOf(
        "android.permission.BIND_ACCESSIBILITY_SERVICE",
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE",
        "android.permission.READ_CALL_LOG",
        "android.permission.WRITE_CALL_LOG",
        "android.permission.PROCESS_OUTGOING_CALLS",
        "android.permission.READ_SMS",
        "android.permission.SEND_SMS",
        "android.permission.WRITE_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.RECEIVE_WAP_PUSH",
        "android.permission.RECEIVE_MMS",
    )

    private val CREATOR_SENSITIVE_PERMISSIONS = setOf(
        "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.MANAGE_EXTERNAL_STORAGE",
        "android.permission.QUERY_ALL_PACKAGES",
        "android.permission.SYSTEM_ALERT_WINDOW",
    )

    fun captureTelemetry(context: Context): AndroidDeviceTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val dm = context.getSystemService(DisplayManager::class.java)
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val hz = runCatching { display?.refreshRate ?: 60f }.getOrDefault(60f)
        val rotLabel = when (display?.rotation ?: Surface.ROTATION_0) {
            Surface.ROTATION_90 -> "90°"
            Surface.ROTATION_180 -> "180°"
            Surface.ROTATION_270 -> "270°"
            else -> "0°"
        }

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val caps = runCatching { cm?.getNetworkCapabilities(cm.activeNetwork) }.getOrNull()
        val transport = when {
            caps == null -> "OFFLINE / UNKNOWN"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELLULAR"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETHERNET"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "OTHER"
        }
        val metered = runCatching { cm?.isActiveNetworkMetered ?: false }.getOrDefault(false)
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val powerSave = runCatching { pm?.isPowerSaveMode ?: false }.getOrDefault(false)
        val fbCount = runCatching { FirebaseApp.getApps(context.applicationContext).size }.getOrDefault(0)

        return AndroidDeviceTelemetry(
            manufacturer = Build.MANUFACTURER ?: "Android",
            model = Build.MODEL ?: "Device",
            sdkInt = Build.VERSION.SDK_INT,
            releaseVersion = Build.VERSION.RELEASE ?: "?",
            supportedAbis = runCatching { Build.SUPPORTED_ABIS?.joinToString(", ") }.getOrNull().orEmpty().ifBlank { "arm64-v8a" },
            cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availRamMb = memInfo.availMem / (1024L * 1024L),
            isLowMemory = memInfo.lowMemory,
            refreshRateHz = hz,
            rotationLabel = rotLabel,
            networkTransport = transport,
            isMetered = metered,
            isPowerSaveMode = powerSave,
            firebaseAppCount = fbCount,
            appVersion = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        )
    }

    @Suppress("DEPRECATION")
    fun auditManifestPermissions(context: Context): PlayCreatorPermissionAudit {
        val pm = context.packageManager
        val pkgName = context.packageName
        val info = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()))
            } else {
                pm.getPackageInfo(pkgName, PackageManager.GET_PERMISSIONS)
            }
        }.getOrNull()

        val declared = info?.requestedPermissions?.toList()?.sorted().orEmpty()
        val prohibited = declared.filter { it in CREATOR_PROHIBITED_PERMISSIONS }
        val sensitive = declared.filter {
            it in CREATOR_SENSITIVE_PERMISSIONS || it.startsWith("android.permission.health.")
        }
        val targetSdk = info?.applicationInfo?.targetSdkVersion ?: Build.VERSION.SDK_INT
        val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            info?.applicationInfo?.minSdkVersion ?: 24
        } else {
            24
        }
        val canonical = "pkg=$pkgName|target=$targetSdk|min=$minSdk|perms=${declared.joinToString(",")}|prohibited=${prohibited.joinToString(",")}"
        return PlayCreatorPermissionAudit(
            packageName = pkgName,
            targetSdk = targetSdk,
            minSdk = minSdk,
            declaredPermissions = declared,
            prohibitedHits = prohibited,
            sensitiveHits = sensitive,
            isCreatorCompliant = prohibited.isEmpty(),
            sha256Digest = sha256Hex(canonical),
            checkedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
        )
    }

    fun inspectWorkManagerJobs(context: Context): List<WorkManagerJobSnapshot> {
        val names = listOf(
            GoogleBackgroundCheckScheduler.PERIODIC_WORK_NAME,
            "anika_base_rpc_periodic_ping",
        )
        val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
            ?: return names.map { WorkManagerJobSnapshot(it, "UNAVAILABLE", 0) }
        return names.map { uniqueName ->
            val info = runCatching { wm.getWorkInfosForUniqueWork(uniqueName).get(2, TimeUnit.SECONDS).firstOrNull() }.getOrNull()
            if (info == null) {
                WorkManagerJobSnapshot(uniqueName, "NOT_ENQUEUED", 0)
            } else {
                WorkManagerJobSnapshot(uniqueName, info.state.name, info.runAttemptCount)
            }
        }
    }

    fun launchSystemIntent(context: Context, action: String): Boolean = runCatching {
        val intent = when (action) {
            "app_details" -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = "package:${context.packageName}".toUri()
            }
            "notifications" -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            "wifi" -> Intent(Settings.ACTION_WIRELESS_SETTINGS)
            "calendar_event" -> Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, "Anika Inc Compliance & Gemini Review")
                putExtra(CalendarContract.Events.DESCRIPTION, "Created via zero-permission Android system intent.")
            }
            "share_summary" -> Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Anika Inc Android & Gemini Report")
                putExtra(Intent.EXTRA_TEXT, "Anika Inc v${BuildConfig.VERSION_NAME} • Package: ${context.packageName} • Model: gemini-4-hydrogen (failover: gemini-3.5-flash-lite)")
            }
            else -> return false
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val chooser = if (action == "share_summary") {
            Intent.createChooser(intent, "Share Anika Report").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            intent
        }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)
}
