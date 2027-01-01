package com.example.bridge

import android.content.Context
import com.example.data.model.AnikaSeedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BridgeRegistrySnapshot(
    val healthStatus: String,
    val callerRole: String,
    val keysShippedToAndroid: Boolean,
    val modules: List<BridgeModuleCapability>,
    val ipAssets: List<BridgeIpAssetView>,
    val ipLedgerCount: Int,
    val garciaTracks: List<BridgeTrackView>,
    val garciaRoyaltyTotalUsd: Double,
    val auditEntries: List<BridgeAuditEntry>,
    val auditIntegrity: BridgeAuditIntegrity,
)

interface AnikaGoogleBridgeClient {
    suspend fun fetchFullSnapshot(
        baseUrl: String,
        firebaseIdToken: String,
    ): Result<BridgeRegistrySnapshot>

    suspend fun executeConnectorAction(
        baseUrl: String,
        firebaseIdToken: String,
        moduleId: String,
        action: String,
        params: Map<String, Any> = emptyMap(),
    ): Result<BridgeSyncResult>

    suspend fun syncIpLiquidatorMetadata(
        baseUrl: String,
        firebaseIdToken: String,
        assetId: String,
        driveDocRef: String,
        sheetExportId: String = "",
    ): Result<BridgeSyncResult>

    suspend fun executeAuthorizedDrawdown(
        baseUrl: String,
        firebaseIdToken: String,
        assetId: String,
        requestedAmountUsd: Double,
        destinationAccount: String,
        destinationWallet: String,
        authorizationReason: String,
        explicitAuthToken: String,
    ): Result<BridgeSyncResult>

    suspend fun syncGarciaRoyaltyRow(
        baseUrl: String,
        firebaseIdToken: String,
        trackId: String,
        partnerName: String,
        grossPaidUsd: Double,
        royaltyPercent: Double,
    ): Result<BridgeSyncResult>

    suspend fun executeAuthorizedGarciaLicense(
        baseUrl: String,
        firebaseIdToken: String,
        trackId: String,
        licensee: String,
        licenseScope: String,
        authorizationReason: String,
        explicitAuthToken: String,
    ): Result<BridgeSyncResult>

    suspend fun fetchConnectionCheck(
        baseUrl: String,
        firebaseIdToken: String,
    ): Result<BridgeConnectionReport> = Result.success(
        BridgeConnectionReport(
            overallReady = true,
            principalRole = "treasury_admin",
            checks = emptyList(),
        ),
    )

    suspend fun fetchBackendToolsCatalog(
        baseUrl: String,
        firebaseIdToken: String,
    ): Result<List<BackendToolSpec>> = Result.success(emptyList())

    suspend fun executeBackendTool(
        baseUrl: String,
        firebaseIdToken: String,
        toolId: String,
        params: Map<String, Any> = emptyMap(),
        authorizationReason: String = "",
        explicitAuthToken: String = "",
    ): Result<BackendToolExecutionResponse> = Result.failure(
        UnsupportedOperationException("Backend tool execution not implemented on this bridge client."),
    )
}

object BridgePrefsStore {
    private const val PREFS_NAME = "anika_google_bridge_prefs"
    private const val KEY_BRIDGE_URL = "bridge_base_url"

    fun loadBridgeUrl(context: Context?): String {
        if (context == null) return ""
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_BRIDGE_URL, "")
            ?.trim()
            .orEmpty()
    }

    fun saveBridgeUrl(context: Context?, url: String) {
        if (context == null) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BRIDGE_URL, url.trim())
            .apply()
    }
}

class HttpAnikaGoogleBridgeClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build(),
) : AnikaGoogleBridgeClient {

    override suspend fun fetchFullSnapshot(
        baseUrl: String,
        firebaseIdToken: String,
    ): Result<BridgeRegistrySnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateBridgeUrl(baseUrl)
            val token = requireBearerToken(firebaseIdToken)

            val healthJson = getJson("$cleanBase/health", token = null)
            val registryJson = getJson("$cleanBase/api/v1/bridge/registry", token = token)
            val ipJson = getJson("$cleanBase/api/v1/ip-liquidator/summary", token = token)
            val garciaJson = getJson("$cleanBase/api/v1/garcia-sounds/catalog", token = token)
            val auditJson = getJson("$cleanBase/api/v1/bridge/audit", token = token)

            val bridgeMeta = healthJson.optJSONObject("bridge") ?: JSONObject()
            val principal = registryJson.optJSONObject("principal") ?: JSONObject()

            BridgeRegistrySnapshot(
                healthStatus = healthJson.optString("status", "UNKNOWN"),
                callerRole = principal.optString("role", "reader"),
                keysShippedToAndroid = bridgeMeta.optBoolean("keys_shipped_to_android", false),
                modules = parseModules(registryJson.optJSONArray("modules")),
                ipAssets = parseIpAssets(ipJson.optJSONArray("assets")),
                ipLedgerCount = ipJson.optJSONArray("ledger_entries")?.length() ?: 0,
                garciaTracks = parseGarciaTracks(garciaJson.optJSONArray("tracks")),
                garciaRoyaltyTotalUsd = garciaJson.optDouble("total_creator_net_usd", 0.0),
                auditEntries = parseAuditEntries(auditJson.optJSONArray("entries")),
                auditIntegrity = parseAuditIntegrity(auditJson.optJSONObject("integrity")),
            )
        }
    }

    override suspend fun executeConnectorAction(
        baseUrl: String,
        firebaseIdToken: String,
        moduleId: String,
        action: String,
        params: Map<String, Any>,
    ): Result<BridgeSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateBridgeUrl(baseUrl)
            val token = requireBearerToken(firebaseIdToken)
            val safeModule = moduleId.trim().lowercase()
            require(safeModule.matches(Regex("^[a-z0-9_]+$"))) { "Invalid bridge module ID." }
            val body = JSONObject().apply {
                put("action", action)
                put("params", JSONObject(params))
            }
            val resp = postJson("$cleanBase/api/v1/connectors/$safeModule/execute", token, body)
            BridgeSyncResult(
                ok = true,
                title = "${resp.optString("module_id", moduleId)} • $action",
                summary = resp.optJSONObject("result")?.toString()?.take(220) ?: "Executed",
                permissionTier = resp.optString("permission_tier", "READ"),
            )
        }
    }

    override suspend fun syncIpLiquidatorMetadata(
        baseUrl: String,
        firebaseIdToken: String,
        assetId: String,
        driveDocRef: String,
        sheetExportId: String,
    ): Result<BridgeSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateBridgeUrl(baseUrl)
            val token = requireBearerToken(firebaseIdToken)
            val body = JSONObject().apply {
                put("asset_id", assetId)
                put("drive_doc_ref", driveDocRef)
                if (sheetExportId.isNotBlank()) put("sheet_export_id", sheetExportId)
            }
            val resp = postJson("$cleanBase/api/v1/ip-liquidator/sync", token, body)
            val rev = resp.optJSONObject("revision")
            val evt = resp.optJSONObject("event")
            BridgeSyncResult(
                ok = true,
                title = "IP-LIQUIDATOR Metadata Synced",
                summary = "Revision ${rev?.optString("revision_id")} appended (immutable ledger preserved).",
                permissionTier = "WRITE",
                eventId = evt?.optString("event_id"),
            )
        }
    }

    override suspend fun executeAuthorizedDrawdown(
        baseUrl: String,
        firebaseIdToken: String,
        assetId: String,
        requestedAmountUsd: Double,
        destinationAccount: String,
        destinationWallet: String,
        authorizationReason: String,
        explicitAuthToken: String,
    ): Result<BridgeSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateBridgeUrl(baseUrl)
            val token = requireBearerToken(firebaseIdToken)
            val body = JSONObject().apply {
                put("asset_id", assetId)
                put("requested_amount_usd", requestedAmountUsd)
                put("destination_account", destinationAccount)
                put("destination_wallet", destinationWallet.ifBlank { AnikaSeedData.VALIDATOR_TREASURY_ADDRESS })
                put("authorization_reason", authorizationReason)
            }
            val resp = postJson(
                url = "$cleanBase/api/v1/ip-liquidator/drawdown",
                token = token,
                payload = body,
                extraHeaders = mapOf("X-Anika-Explicit-Auth" to explicitAuthToken),
            )
            val entry = resp.optJSONObject("ledger_entry")
            val evt = resp.optJSONObject("event")
            BridgeSyncResult(
                ok = true,
                title = "Authorized Collateral Drawdown",
                summary = "Recorded ${entry?.optString("transaction_id")} • Remaining credit $${resp.optDouble("remaining_available_usd")}",
                permissionTier = "CRITICAL_FINANCIAL_OWNERSHIP",
                eventId = evt?.optString("event_id"),
            )
        }
    }

    override suspend fun syncGarciaRoyaltyRow(
        baseUrl: String,
        firebaseIdToken: String,
        trackId: String,
        partnerName: String,
        grossPaidUsd: Double,
        royaltyPercent: Double,
    ): Result<BridgeSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateBridgeUrl(baseUrl)
            val token = requireBearerToken(firebaseIdToken)
            val body = JSONObject().apply {
                put("track_id", trackId)
                put("partner_name", partnerName)
                put("gross_paid_usd", grossPaidUsd)
                put("royalty_percent", royaltyPercent)
                put("settlement_wallet", AnikaSeedData.VALIDATOR_TREASURY_ADDRESS)
            }
            val resp = postJson("$cleanBase/api/v1/garcia-sounds/royalties/sync", token, body)
            val rec = resp.optJSONObject("royalty_record")
            val evt = resp.optJSONObject("event")
            BridgeSyncResult(
                ok = true,
                title = "Garcia Sounds Royalty Appended",
                summary = "${rec?.optString("royalty_id")} • Creator Net $${rec?.optDouble("creator_net_usd")} (Provenance locked)",
                permissionTier = "WRITE",
                eventId = evt?.optString("event_id"),
            )
        }
    }

    override suspend fun executeAuthorizedGarciaLicense(
        baseUrl: String,
        firebaseIdToken: String,
        trackId: String,
        licensee: String,
        licenseScope: String,
        authorizationReason: String,
        explicitAuthToken: String,
    ): Result<BridgeSyncResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateBridgeUrl(baseUrl)
            val token = requireBearerToken(firebaseIdToken)
            val body = JSONObject().apply {
                put("track_id", trackId)
                put("licensee", licensee)
                put("license_scope", licenseScope)
                put("authorization_reason", authorizationReason)
            }
            val resp = postJson(
                url = "$cleanBase/api/v1/garcia-sounds/ownership/transfer",
                token = token,
                payload = body,
                extraHeaders = mapOf("X-Anika-Explicit-Auth" to explicitAuthToken),
            )
            val grant = resp.optJSONObject("license_grant")
            val evt = resp.optJSONObject("event")
            BridgeSyncResult(
                ok = true,
                title = "Garcia Sounds License Authorized",
                summary = "Grant ${grant?.optString("grant_id")} issued • Owner ${grant?.optString("preserved_creator_ens")} preserved",
                permissionTier = "CRITICAL_FINANCIAL_OWNERSHIP",
                eventId = evt?.optString("event_id"),
            )
        }
    }

    override suspend fun fetchConnectionCheck(
        baseUrl: String,
        firebaseIdToken: String,
    ): Result<BridgeConnectionReport> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateBridgeUrl(baseUrl)
            val token = requireBearerToken(firebaseIdToken)
            val resp = getJson("$cleanBase/api/v1/bridge/connection-check", token = token)
            val arr = resp.optJSONArray("checks")
            val parsed = if (arr == null) emptyList() else List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                ConnectionCheckItem(
                    id = obj.optString("id"),
                    title = obj.optString("title"),
                    ready = obj.optBoolean("ready", false),
                    detail = obj.optString("detail"),
                )
            }
            BridgeConnectionReport(
                overallReady = resp.optBoolean("overall_ready", false),
                principalRole = resp.optString("principal_role", "reader"),
                checks = parsed,
            )
        }
    }

    override suspend fun fetchBackendToolsCatalog(
        baseUrl: String,
        firebaseIdToken: String,
    ): Result<List<BackendToolSpec>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateBridgeUrl(baseUrl)
            val token = requireBearerToken(firebaseIdToken)
            val resp = getJson("$cleanBase/api/v1/backend-tools/catalog", token = token)
            val arr = resp.optJSONArray("tools") ?: return@runCatching emptyList()
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                BackendToolSpec(
                    toolId = obj.optString("tool_id"),
                    title = obj.optString("title"),
                    domain = obj.optString("domain"),
                    permissionTier = obj.optString("permission_tier", "READ"),
                    requiredScope = obj.optString("required_scope", "backend_tools:read"),
                    description = obj.optString("description"),
                    origin = obj.optString("origin", "BUILT_IN"),
                    artifactHash = obj.optString("artifact_hash", ""),
                )
            }
        }
    }

    override suspend fun executeBackendTool(
        baseUrl: String,
        firebaseIdToken: String,
        toolId: String,
        params: Map<String, Any>,
        authorizationReason: String,
        explicitAuthToken: String,
    ): Result<BackendToolExecutionResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = validateBridgeUrl(baseUrl)
            val token = requireBearerToken(firebaseIdToken)
            val body = JSONObject().apply {
                put("tool_id", toolId.trim())
                put("params", JSONObject(params))
                if (authorizationReason.isNotBlank()) put("authorization_reason", authorizationReason)
            }
            val headers = if (explicitAuthToken.isNotBlank()) {
                mapOf("X-Anika-Explicit-Auth" to explicitAuthToken)
            } else {
                emptyMap()
            }
            val resp = postJson(
                url = "$cleanBase/api/v1/backend-tools/execute",
                token = token,
                payload = body,
                extraHeaders = headers,
            )
            val resObj = resp.optJSONObject("result") ?: JSONObject()
            val evtObj = resp.optJSONObject("event")
            BackendToolExecutionResponse(
                toolId = resp.optString("tool_id", toolId),
                domain = resp.optString("domain", "BACKEND"),
                permissionTier = resp.optString("permission_tier", "READ"),
                scopeEnforced = resp.optString("scope_enforced", "backend_tools:read"),
                executionChannel = "LIVE_CLOUD_BRIDGE",
                resultJson = resObj.toString(2),
                summary = resObj.optString("recommendation")
                    .ifBlank { resObj.optString("status") }
                    .ifBlank { resObj.toString().take(180) },
                eventId = evtObj?.optString("event_id"),
                executedAtUtc = com.example.wallet.GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
            )
        }
    }

    private fun validateBridgeUrl(rawUrl: String): String {
        val clean = rawUrl.trim().trimEnd('/')
        val isLocal = clean.startsWith("http://127.0.0.1") ||
            clean.startsWith("http://localhost") ||
            clean.startsWith("http://10.0.2.2")
        require(clean.startsWith("https://") || isLocal) {
            "Configure a valid ANIKA Google Bridge Cloud Run URL (https://...) before connecting."
        }
        return clean
    }

    private fun requireBearerToken(token: String): String {
        val clean = token.trim()
        require(clean.isNotBlank()) {
            "Sign in with Google to authenticate against ANIKA Google Bridge via Firebase ID token."
        }
        return clean
    }

    private fun getJson(url: String, token: String?): JSONObject {
        val builder = Request.Builder()
            .url(url)
            .get()
            .addHeader("Accept", "application/json")
        if (!token.isNullOrBlank()) {
            builder.addHeader("Authorization", "Bearer $token")
        }
        return executeJson(builder.build(), url)
    }

    private fun postJson(
        url: String,
        token: String,
        payload: JSONObject,
        extraHeaders: Map<String, String> = emptyMap(),
    ): JSONObject {
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val builder = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(mediaType))
            .addHeader("Accept", "application/json")
            .addHeader("Authorization", "Bearer $token")
        extraHeaders.forEach { (k, v) -> builder.addHeader(k, v) }
        return executeJson(builder.build(), url)
    }

    private fun executeJson(request: Request, url: String): JSONObject {
        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            val json = runCatching { JSONObject(raw) }.getOrNull()
            if (!response.isSuccessful) {
                val msg = json?.optString("error")?.takeIf { it.isNotBlank() }
                    ?: "ANIKA Bridge HTTP ${response.code}: ${raw.take(180)}"
                throw IllegalStateException(msg)
            }
            return json ?: throw IllegalStateException("Unexpected non-JSON response from $url")
        }
    }

    private fun parseModules(arr: JSONArray?): List<BridgeModuleCapability> {
        if (arr == null) return AnikaGoogleBridgeUiState.defaultModuleDirectory()
        return List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            BridgeModuleCapability(
                moduleId = obj.optString("module_id"),
                title = obj.optString("title"),
                googleServices = obj.optJSONArray("google_services").toStringList(),
                readActions = obj.optJSONArray("read_actions").toStringList(),
                writeActions = obj.optJSONArray("write_actions").toStringList(),
                status = obj.optString("status", "READY"),
            )
        }
    }

    private fun parseIpAssets(arr: JSONArray?): List<BridgeIpAssetView> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            BridgeIpAssetView(
                assetId = obj.optString("asset_id"),
                title = obj.optString("title"),
                docketOrContract = obj.optString("docket_or_contract"),
                valuationUsd = obj.optDouble("valuation_usd", 0.0),
                borrowingBaseUsd = obj.optDouble("borrowing_base_usd", 0.0),
                drawnUsd = obj.optDouble("drawn_usd", 0.0),
                immutableDigest = obj.optString("immutable_digest"),
            )
        }
    }

    private fun parseGarciaTracks(arr: JSONArray?): List<BridgeTrackView> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            BridgeTrackView(
                trackId = obj.optString("track_id"),
                title = obj.optString("title"),
                frequencyHz = obj.optInt("frequency_hz", 432),
                bpm = obj.optInt("bpm", 92),
                creatorEns = obj.optString("creator_ens"),
                provenanceHash = obj.optString("provenance_hash"),
            )
        }
    }

    private fun parseAuditEntries(arr: JSONArray?): List<BridgeAuditEntry> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            BridgeAuditEntry(
                seq = obj.optInt("seq", 0),
                timestampUtc = obj.optString("timestamp_utc"),
                actorUid = obj.optString("actor_uid"),
                actorRole = obj.optString("actor_role"),
                module = obj.optString("module"),
                action = obj.optString("action"),
                permissionTier = obj.optString("permission_tier"),
                resourceId = obj.optString("resource_id"),
                outcome = obj.optString("outcome"),
                detail = obj.optString("detail"),
                entryHash = obj.optString("entry_hash"),
            )
        }
    }

    private fun parseAuditIntegrity(obj: JSONObject?): BridgeAuditIntegrity {
        if (obj == null) return BridgeAuditIntegrity()
        return BridgeAuditIntegrity(
            valid = obj.optBoolean("valid", true),
            checkedCount = obj.optInt("checked_count", 0),
            headHash = obj.optString("head_hash"),
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return List(length()) { idx -> optString(idx) }
    }
}
