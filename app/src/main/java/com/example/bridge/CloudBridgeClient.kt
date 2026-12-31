package com.example.bridge

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class CloudBridgeHealthResponse(
    val status: String,
    val version: String,
    val projectId: String,
    val region: String,
    val keysShippedToAndroid: Boolean,
)

data class CloudGeminiAnalysisResponse(
    val result: String,
    val modelId: String,
    val permissionTier: String,
    val scopeEnforced: String,
    val rawJson: String,
)

interface CloudBridgeClient {
    suspend fun healthCheck(
        baseUrl: String = DEFAULT_CLOUD_RUN_URL,
    ): Result<CloudBridgeHealthResponse>

    suspend fun analyzeWithGemini(
        baseUrl: String = DEFAULT_CLOUD_RUN_URL,
        firebaseIdToken: String = "",
        prompt: String,
        modelId: String = "gemini-4-hydrogen",
        extraParams: Map<String, Any> = emptyMap(),
    ): Result<CloudGeminiAnalysisResponse>

    suspend fun executeConnectorAction(
        baseUrl: String = DEFAULT_CLOUD_RUN_URL,
        firebaseIdToken: String = "",
        moduleId: String,
        action: String,
        params: Map<String, Any> = emptyMap(),
    ): Result<JSONObject>

    companion object {
        const val DEFAULT_CLOUD_RUN_URL = "https://anika-google-bridge-706410201219.us-west2.run.app"
        const val DEFAULT_PROJECT_ID = "gen-lang-client-0783264732"
        const val DEFAULT_REGION = "us-west2"
    }
}

class HttpClientCloudBridgeClient(
    private val tokenProvider: (() -> String?)? = null,
    customHttpClient: OkHttpClient? = null,
) : CloudBridgeClient {

    private val httpClient: OkHttpClient = customHttpClient ?: OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val original = chain.request()
            val token = tokenProvider?.invoke()?.trim()
            if (!token.isNullOrBlank() && original.header("Authorization") == null) {
                val authorized = original.newBuilder()
                    .addHeader("Authorization", "Bearer $token")
                    .build()
                chain.proceed(authorized)
            } else {
                chain.proceed(original)
            }
        }
        .build()

    private val mediaTypeJson = "application/json; charset=utf-8".toMediaType()

    override suspend fun healthCheck(baseUrl: String): Result<CloudBridgeHealthResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(baseUrl)
            val request = Request.Builder()
                .url("$cleanBase/health")
                .get()
                .addHeader("User-Agent", "AnikaAndroid/CloudBridgeClient")
                .build()

            httpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Cloud Run bridge health check failed HTTP ${response.code}: $bodyStr")
                }
                val json = JSONObject(bodyStr)
                val bridgeMeta = json.optJSONObject("bridge") ?: JSONObject()
                CloudBridgeHealthResponse(
                    status = json.optString("status", "HEALTHY"),
                    version = json.optString("version", "0.2.0"),
                    projectId = bridgeMeta.optString("gcp_project_id", CloudBridgeClient.DEFAULT_PROJECT_ID),
                    region = bridgeMeta.optString("cloud_run_region", CloudBridgeClient.DEFAULT_REGION),
                    keysShippedToAndroid = bridgeMeta.optBoolean("keys_shipped_to_android", false),
                )
            }
        }
    }

    override suspend fun analyzeWithGemini(
        baseUrl: String,
        firebaseIdToken: String,
        prompt: String,
        modelId: String,
        extraParams: Map<String, Any>,
    ): Result<CloudGeminiAnalysisResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(baseUrl)
            val explicitToken = firebaseIdToken.trim()
            val providedToken = tokenProvider?.invoke()?.trim().orEmpty()
            val effectiveToken = if (explicitToken.isNotBlank()) explicitToken else providedToken
            require(effectiveToken.isNotBlank()) { "Firebase authentication ID token required for Cloud Run bridge execution." }
            require(prompt.isNotBlank()) { "Prompt cannot be blank." }

            val actionParams = mutableMapOf<String, Any>(
                "prompt" to prompt.trim(),
                "model_id" to modelId,
            ).apply {
                putAll(extraParams)
            }

            val payload = JSONObject().apply {
                put("action", "research")
                put("params", JSONObject(actionParams))
            }

            val requestBuilder = Request.Builder()
                .url("$cleanBase/api/v1/connectors/gemini/execute")
                .post(payload.toString().toRequestBody(mediaTypeJson))
                .addHeader("User-Agent", "AnikaAndroid/CloudBridgeClient")
                .addHeader("X-Anika-Bridge-Agent", "Gemini-Cloud-Run")

            if (effectiveToken.isNotBlank() && requestBuilder.build().header("Authorization") == null) {
                requestBuilder.addHeader("Authorization", "Bearer $effectiveToken")
            }

            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Gemini bridge invocation failed HTTP ${response.code}: $bodyStr")
                }
                val json = JSONObject(bodyStr)
                val resultObj = json.opt("result")
                val resultText = when (resultObj) {
                    is JSONObject -> resultObj.optString("text") ?: resultObj.toString()
                    is String -> resultObj
                    null -> bodyStr
                    else -> resultObj.toString()
                }

                CloudGeminiAnalysisResponse(
                    result = resultText,
                    modelId = modelId,
                    permissionTier = json.optString("permission_tier", "WRITE"),
                    scopeEnforced = json.optString("scope_enforced", "gemini:analyze"),
                    rawJson = bodyStr,
                )
            }
        }
    }

    override suspend fun executeConnectorAction(
        baseUrl: String,
        firebaseIdToken: String,
        moduleId: String,
        action: String,
        params: Map<String, Any>,
    ): Result<JSONObject> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = normalizeBaseUrl(baseUrl)
            val explicitToken = firebaseIdToken.trim()
            val providedToken = tokenProvider?.invoke()?.trim().orEmpty()
            val effectiveToken = if (explicitToken.isNotBlank()) explicitToken else providedToken
            require(effectiveToken.isNotBlank()) { "Firebase authentication ID token required." }
            val safeModule = moduleId.trim().lowercase()
            require(safeModule.matches(Regex("^[a-z0-9_]+$"))) { "Invalid module ID." }

            val payload = JSONObject().apply {
                put("action", action)
                put("params", JSONObject(params))
            }

            val requestBuilder = Request.Builder()
                .url("$cleanBase/api/v1/connectors/$safeModule/execute")
                .post(payload.toString().toRequestBody(mediaTypeJson))
                .addHeader("User-Agent", "AnikaAndroid/CloudBridgeClient")

            if (effectiveToken.isNotBlank() && requestBuilder.build().header("Authorization") == null) {
                requestBuilder.addHeader("Authorization", "Bearer $effectiveToken")
            }

            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException("Connector execution failed HTTP ${response.code}: $bodyStr")
                }
                JSONObject(bodyStr)
            }
        }
    }

    private fun normalizeBaseUrl(url: String): String {
        val trimmed = url.trim().ifEmpty { CloudBridgeClient.DEFAULT_CLOUD_RUN_URL }
        return if (trimmed.endsWith("/")) trimmed.dropLast(1) else trimmed
    }
}
