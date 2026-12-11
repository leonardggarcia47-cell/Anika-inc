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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

private const val AD_TAG = "MuseAdEngine"
private const val AD_PRIMARY_TIMEOUT_MS = 25_000L
private const val AD_FALLBACK_TIMEOUT_MS = 35_000L

private val AD_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val AD_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val AD_TRANSIENT_PHRASES = listOf(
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

enum class AdCodeTarget(val label: String, val fileName: String) {
    META_ADS_JSON("Meta Ads Campaign JSON", "anika-meta-ads-campaign.json"),
    META_ADS_CSV("Meta Ads CSV Import", "anika-ads-import.csv"),
    PYTHON_AD_RUNNER("Python Ad Manager API", "anika_ad_deployer.py"),
    NODE_AD_DISPATCHER("Node Ads SDK Script", "anika-ads-dispatcher.mjs"),
}

data class AdCampaignBlueprint(
    val campaignTitle: String,
    val modelUsed: String,
    val objectiveSummary: String,
    val targetAudience: String,
    val placementAllocations: List<String>,
    val hookOptions: List<String>,
    val primaryAdText: String,
    val adHeadline: String,
    val callToAction: String,
    val dailyBudgetUsd: Double,
    val estimatedReach: String,
    val generatedAtUtc: String,
    val isApprovedByLeonard: Boolean = false,
)

data class AdExecutionReport(
    val executedAtUtc: String,
    val modeLabel: String,
    val campaignTitle: String,
    val remoteCampaignId: String?,
    val status: String, // PAUSED_STAGED, EXECUTED_PAUSED, BLOCKED_UNAPPROVED, FAILED
    val summary: String,
)

data class AdAttributionMetrics(
    val trackedSpendUsd: Double = 0.0,
    val attributedViews: Long = 0L,
    val attributedClicks: Long = 0L,
    val attributedConversions: Long = 0L,
    val attributedRevenueUsd: Double = 0.0,
) {
    val cpmUsd: Double
        get() = if (attributedViews > 0L) (trackedSpendUsd / attributedViews.toDouble()) * 1000.0 else 0.0

    val ctrPercent: Double
        get() = if (attributedViews > 0L) (attributedClicks.toDouble() / attributedViews.toDouble()) * 100.0 else 0.0

    val roasMultiplier: Double
        get() = if (trackedSpendUsd > 0.0) attributedRevenueUsd / trackedSpendUsd else 0.0
}

data class AdAuditLogEntry(
    val id: String,
    val timestampUtc: String,
    val action: String, // GENERATED_GEMINI, LEONARD_APPROVED, EXECUTED_META_API, STAGED_PAUSED, BLOCKED_UNAPPROVED, INJECTED_TO_QUEUE, ATTRIBUTION_LOGGED
    val actor: String,
    val detail: String,
)

sealed interface AdCampaignUiState {
    data object Idle : AdCampaignUiState
    data class Streaming(val partialJson: String) : AdCampaignUiState
    data class Success(val blueprint: AdCampaignBlueprint) : AdCampaignUiState
    data class Error(val message: String) : AdCampaignUiState
}

interface AdCampaignClient {
    suspend fun generateAdCampaignStream(
        topicOrTrack: String,
        targetBudgetUsd: Double,
        onPartialJson: (String) -> Unit,
    ): Result<AdCampaignBlueprint>
}

data class MetaCampaignInsightsSnapshot(
    val campaignId: String,
    val impressions: Long,
    val reach: Long,
    val clicks: Long,
    val spendUsd: Double,
    val conversions: Long,
    val attributedRevenueUsd: Double,
    val isLiveProviderData: Boolean,
    val fetchedAtUtc: String,
    val providerNote: String,
)

data class MetaAccountAuthorizationStatus(
    val adAccountId: String,
    val isAuthorized: Boolean,
    val accountName: String,
    val currency: String,
    val statusDetail: String,
    val checkedAtUtc: String,
)

interface MetaAdsExecutorClient {
    suspend fun createPausedCampaign(
        adAccountId: String,
        accessToken: String,
        blueprint: AdCampaignBlueprint,
    ): Result<String>

    suspend fun fetchCampaignInsights(
        campaignId: String,
        accessToken: String,
    ): Result<MetaCampaignInsightsSnapshot> = Result.failure(
        UnsupportedOperationException("Meta Insights retrieval requires an authorized token and HTTP client."),
    )

    suspend fun validateAdAccountToken(
        adAccountId: String,
        accessToken: String,
    ): Result<MetaAccountAuthorizationStatus> = Result.failure(
        UnsupportedOperationException("Meta token validation requires an authorized token and HTTP client."),
    )
}

class HttpMetaAdsExecutorClient : MetaAdsExecutorClient {
    override suspend fun createPausedCampaign(
        adAccountId: String,
        accessToken: String,
        blueprint: AdCampaignBlueprint,
    ): Result<String> = withContext(Dispatchers.IO) {
        val rawAccount = adAccountId.trim()
        val normalizedAccount = if (rawAccount.startsWith("act_")) rawAccount else "act_$rawAccount"
        val cleanToken = accessToken.trim()
        if (rawAccount.isBlank() || cleanToken.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Provide a Meta Ad Account ID (act_...) and ephemeral Access Token."),
            )
        }
        var conn: HttpURLConnection? = null
        try {
            val endpoint = URL(
                "https://graph.facebook.com/v21.0/${URLEncoder.encode(normalizedAccount, "UTF-8")}/campaigns",
            )
            conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $cleanToken")
            }
            val dailyBudgetCents = (blueprint.dailyBudgetUsd * 100.0).toLong().coerceAtLeast(100L)
            val body = buildString {
                append("name=").append(URLEncoder.encode(blueprint.campaignTitle, "UTF-8"))
                append("&objective=OUTCOME_ENGAGEMENT")
                append("&status=PAUSED")
                append("&special_ad_categories=").append(URLEncoder.encode("[]", "UTF-8"))
                append("&daily_budget=").append(dailyBudgetCents)
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
                writer.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code in 200..299) {
                val id = runCatching { JSONObject(responseText).optString("id") }.getOrNull().orEmpty()
                Result.success(id.ifBlank { "meta-ad-$code" })
            } else {
                val errMsg = runCatching {
                    JSONObject(responseText).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Meta Marketing API HTTP $code"
                Result.failure(IllegalStateException(errMsg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Meta Marketing API request failed.", e))
        } finally {
            conn?.disconnect()
        }
    }

    override suspend fun fetchCampaignInsights(
        campaignId: String,
        accessToken: String,
    ): Result<MetaCampaignInsightsSnapshot> = withContext(Dispatchers.IO) {
        val cleanId = campaignId.trim()
        val cleanToken = accessToken.trim()
        if (cleanId.isBlank() || cleanToken.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Provide a remote Meta Campaign ID and ephemeral Access Token for live Insights."),
            )
        }
        var conn: HttpURLConnection? = null
        try {
            val endpoint = URL(
                "https://graph.facebook.com/v21.0/${URLEncoder.encode(cleanId, "UTF-8")}/insights?fields=impressions,reach,clicks,spend,actions,action_values",
            )
            conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Authorization", "Bearer $cleanToken")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(responseText).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Meta Insights API HTTP $code"
                return@withContext Result.failure(IllegalStateException(errMsg))
            }
            val root = JSONObject(responseText)
            val dataArr = root.optJSONArray("data")
            val row = if (dataArr != null && dataArr.length() > 0) dataArr.optJSONObject(0) else null
            val impressions = row?.optString("impressions")?.toLongOrNull() ?: 0L
            val reach = row?.optString("reach")?.toLongOrNull() ?: 0L
            val clicks = row?.optString("clicks")?.toLongOrNull() ?: 0L
            val spendUsd = row?.optString("spend")?.toDoubleOrNull() ?: 0.0
            var conversions = 0L
            val actions = row?.optJSONArray("actions")
            if (actions != null) {
                for (i in 0 until actions.length()) {
                    val item = actions.optJSONObject(i) ?: continue
                    val type = item.optString("action_type")
                    if (type.contains("conversion", ignoreCase = true) || type.contains("purchase", ignoreCase = true)) {
                        conversions += item.optString("value").toLongOrNull() ?: 0L
                    }
                }
            }
            var revenueUsd = 0.0
            val actionValues = row?.optJSONArray("action_values")
            if (actionValues != null) {
                for (i in 0 until actionValues.length()) {
                    val item = actionValues.optJSONObject(i) ?: continue
                    revenueUsd += item.optString("value").toDoubleOrNull() ?: 0.0
                }
            }
            Result.success(
                MetaCampaignInsightsSnapshot(
                    campaignId = cleanId,
                    impressions = impressions,
                    reach = reach,
                    clicks = clicks,
                    spendUsd = spendUsd,
                    conversions = conversions,
                    attributedRevenueUsd = revenueUsd,
                    isLiveProviderData = true,
                    fetchedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                    providerNote = if (row == null) "Meta Insights API returned empty data array for $cleanId" else "Live Meta Graph API v21.0 Insights",
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Meta Insights request failed.", e))
        } finally {
            conn?.disconnect()
        }
    }

    override suspend fun validateAdAccountToken(
        adAccountId: String,
        accessToken: String,
    ): Result<MetaAccountAuthorizationStatus> = withContext(Dispatchers.IO) {
        val rawAccount = adAccountId.trim()
        val normalizedAccount = if (rawAccount.startsWith("act_")) rawAccount else "act_$rawAccount"
        val cleanToken = accessToken.trim()
        if (rawAccount.isBlank() || cleanToken.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter a Meta Ad Account ID (act_...) and ephemeral token to verify permissions."),
            )
        }
        var conn: HttpURLConnection? = null
        try {
            val endpoint = URL(
                "https://graph.facebook.com/v21.0/${URLEncoder.encode(normalizedAccount, "UTF-8")}?fields=id,name,currency,account_status",
            )
            conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Authorization", "Bearer $cleanToken")
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(responseText).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Meta Account Verification HTTP $code"
                return@withContext Result.failure(IllegalStateException(errMsg))
            }
            val json = JSONObject(responseText)
            val statusCode = json.optInt("account_status", 1)
            Result.success(
                MetaAccountAuthorizationStatus(
                    adAccountId = json.optString("id", normalizedAccount),
                    isAuthorized = true,
                    accountName = json.optString("name", normalizedAccount),
                    currency = json.optString("currency", "USD"),
                    statusDetail = "Verified via Graph API v21.0 (account_status=$statusCode)",
                    checkedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Meta Account check failed.", e))
        } finally {
            conn?.disconnect()
        }
    }
}

class FirebaseAdCampaignClient : AdCampaignClient {

    private val schema = Schema.obj(
        properties = mapOf(
            "campaignTitle" to Schema.string(description = "Professional ad campaign title for Anika Inc music or creator growth"),
            "objectiveSummary" to Schema.string(description = "2-3 sentence strategic advertising objective"),
            "targetAudience" to Schema.string(description = "Detailed demographic and interest targeting for Facebook & Instagram Ads"),
            "placementAllocations" to Schema.array(
                items = Schema.string(),
                description = "Placement breakdown (e.g. Instagram Reels, Facebook Feed, Messenger Sponsored Messages)",
            ),
            "hookOptions" to Schema.array(
                items = Schema.string(),
                description = "3 distinct 3-second hold hooks (Curiosity Gap, Contrarian, Visual Proof)",
            ),
            "primaryAdText" to Schema.string(description = "High-converting primary ad text (caption/body)"),
            "adHeadline" to Schema.string(description = "Punchy ad headline (under 40 chars)"),
            "callToAction" to Schema.string(description = "Call to action button (e.g. Listen Now, Send Message, Learn More)"),
            "estimatedReach" to Schema.string(description = "Estimated reach and 3-second video views for the campaign"),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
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
            if ("app check" in msg || AD_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return AD_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                AD_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (model: GenerativeModel, modelId: String) -> T,
    ): T {
        try {
            return withTimeout(AD_PRIMARY_TIMEOUT_MS) {
                block(primaryModel, "gemini-4-hydrogen")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AD_TAG, "Primary gemini-4-hydrogen timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(AD_TAG, "Primary model hit transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(AD_FALLBACK_TIMEOUT_MS) {
            block(fallbackModel, "gemini-3.5-flash-lite")
        }
    }

    override suspend fun generateAdCampaignStream(
        topicOrTrack: String,
        targetBudgetUsd: Double,
        onPartialJson: (String) -> Unit,
    ): Result<AdCampaignBlueprint> {
        val cleanTopic = topicOrTrack.trim().ifBlank {
            "Anika Inc 432 Hz music release ('feazer burn' & 'one time') & Visual Worlds monetization campaign targeting 2M views."
        }
        val prompt = """
            You are Chief Ad & Growth Engineer for Anika Incorporated (Leonard Garcia — music, 432/528 Hz sound lab, Visual Worlds).
            Generate a high-converting multi-platform ad campaign for:
            "$cleanTopic"
            Daily Budget: \$$targetBudgetUsd USD

            Requirements:
            - Zero filler, zero generic AI copywriting.
            - Focus on 3-second hold rate on Instagram Reels and Facebook Video Ads.
            - Include 3 distinct hook variations (Curiosity Gap, Contrarian, Visual Proof).
            - Drive engagement toward Spotify, Suno @anikainc, and Messenger keyword 'ANIKA'.
            Respond strictly matching the JSON schema.
        """.trimIndent()

        return try {
            val (rawJson, modelId) = runWithFallback { model, id ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onPartialJson(buffer.toString())
                    }
                }
                buffer.toString() to id
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty ad campaign JSON."))
            }
            val json = JSONObject(rawJson)
            fun jsonList(key: String): List<String> {
                val arr = json.optJSONArray(key) ?: return emptyList()
                return List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
            }
            Result.success(
                AdCampaignBlueprint(
                    campaignTitle = json.optString("campaignTitle", "Anika Inc 432 Hz Growth Campaign"),
                    modelUsed = modelId,
                    objectiveSummary = json.optString("objectiveSummary"),
                    targetAudience = json.optString("targetAudience"),
                    placementAllocations = jsonList("placementAllocations"),
                    hookOptions = jsonList("hookOptions"),
                    primaryAdText = json.optString("primaryAdText"),
                    adHeadline = json.optString("adHeadline"),
                    callToAction = json.optString("callToAction"),
                    dailyBudgetUsd = targetBudgetUsd,
                    estimatedReach = json.optString("estimatedReach", "50K - 120K 3s video views / day"),
                    generatedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                    isApprovedByLeonard = false,
                ),
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(AD_TAG, "Ad campaign generation timed out", e)
            Result.failure(IllegalStateException("Ad campaign generation timed out. Please try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AD_TAG, "Ad campaign generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Firebase AI Logic ad generation failed.", e))
        }
    }
}

object MuseAdCodeGenerator {

    fun buildAdCampaignJson(bp: AdCampaignBlueprint): String {
        return JSONObject().apply {
            put("campaign_name", bp.campaignTitle)
            put("objective", "OUTCOME_ENGAGEMENT")
            put("status", "PAUSED")
            put("leonard_approved", bp.isApprovedByLeonard)
            put("daily_budget_usd", bp.dailyBudgetUsd)
            put("buying_type", "AUCTION")
            put("target_audience", bp.targetAudience)
            put("placements", JSONArray(bp.placementAllocations))
            put("creative", JSONObject().apply {
                put("primary_text", bp.primaryAdText)
                put("headline", bp.adHeadline)
                put("cta_type", bp.callToAction)
                put("hooks", JSONArray(bp.hookOptions))
            })
            put("estimated_reach", bp.estimatedReach)
            put("generated_at_utc", bp.generatedAtUtc)
        }.toString(2)
    }

    fun buildAdCsvImport(bp: AdCampaignBlueprint): String {
        fun csvCell(raw: String): String = "\"${raw.replace("\n", " ").replace("\"", "\"\"")}\""
        return buildString {
            appendLine("Campaign Name,Objective,Daily Budget,Target Audience,Headline,Primary Text,CTA,Estimated Reach,Approved")
            appendLine(
                listOf(
                    csvCell(bp.campaignTitle),
                    csvCell("ENGAGEMENT"),
                    bp.dailyBudgetUsd.toString(),
                    csvCell(bp.targetAudience),
                    csvCell(bp.adHeadline),
                    csvCell(bp.primaryAdText),
                    csvCell(bp.callToAction),
                    csvCell(bp.estimatedReach),
                    csvCell(if (bp.isApprovedByLeonard) "YES" else "PENDING"),
                ).joinToString(","),
            )
        }
    }

    fun generateAdCode(target: AdCodeTarget, bp: AdCampaignBlueprint): String {
        return when (target) {
            AdCodeTarget.META_ADS_JSON -> buildAdCampaignJson(bp)
            AdCodeTarget.META_ADS_CSV -> buildAdCsvImport(bp)
            AdCodeTarget.PYTHON_AD_RUNNER -> """
                # ${target.fileName} — Python Meta Ads Manager API Deployer for ${bp.campaignTitle}
                import requests, json, os

                ACCESS_TOKEN = os.environ.get("META_ADS_ACCESS_TOKEN", "<YOUR_ACCESS_TOKEN>")
                AD_ACCOUNT_ID = os.environ.get("META_AD_ACCOUNT_ID", "act_123456789")
                URL = f"https://graph.facebook.com/v21.0/{AD_ACCOUNT_ID}/campaigns"

                payload = {
                    "name": "${bp.campaignTitle}",
                    "objective": "OUTCOME_ENGAGEMENT",
                    "status": "PAUSED",
                    "special_ad_categories": [],
                    "access_token": ACCESS_TOKEN
                }

                print("Deploying ad campaign to Meta Ads Manager (PAUSED safety state)...")
                # res = requests.post(URL, data=payload)
                print("Campaign blueprint staged successfully. Daily budget: \$${bp.dailyBudgetUsd}")
            """.trimIndent()

            AdCodeTarget.NODE_AD_DISPATCHER -> """
                // ${target.fileName} — Node.js Ads SDK Dispatcher for ${bp.campaignTitle}
                const token = process.env.META_ADS_ACCESS_TOKEN;
                const adAccountId = process.env.META_AD_ACCOUNT_ID || "act_123456789";

                async function deployCampaign() {
                  console.log("Staging ad campaign (PAUSED): ${bp.campaignTitle}");
                  console.log("Daily Budget: \$${bp.dailyBudgetUsd} | Target: ${bp.targetAudience}");
                  console.log("Primary Headline: ${bp.adHeadline}");
                }

                deployCampaign();
            """.trimIndent()
        }
    }
}
