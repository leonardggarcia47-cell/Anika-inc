package com.example.bridge

import android.util.Log
import com.example.data.model.FacebookPageBuildPackage
import com.example.data.model.SocialPlatformMetrics
import com.example.data.model.SocialPostingQueueItem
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

private const val MUSE_TAG = "MuseGrowthPublisher"
private const val MUSE_PRIMARY_TIMEOUT_MS = 25_000L
private const val MUSE_FALLBACK_TIMEOUT_MS = 35_000L

private val MUSE_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val MUSE_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val MUSE_TRANSIENT_PHRASES = listOf(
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

enum class MuseCodeTarget(val label: String, val fileName: String) {
    META_GRAPH_NODE("Muse Meta Graph JS", "muse-meta-autoposter.mjs"),
    PYTHON_BATCH_RUNNER("Muse Python Runner", "muse_autopublisher.py"),
    CLOUD_RUN_DISPATCHER("Cloud Scheduler YAML", "muse-cron-dispatcher.yaml"),
    ANIKA_QUEUE_MANIFEST("Live Queue JSON", "anika-muse-queue.json"),
}

data class GrowthResearchBlueprint(
    val headline: String,
    val modelUsed: String,
    val executiveThesis: String,
    val facebookPlaybook: List<String>,
    val instagramReelsPlaybook: List<String>,
    val messengerFunnelPlaybook: List<String>,
    val newFacebookConnectionTactics: List<String>,
    val dailyCadenceTargets: List<String>,
    val generatedAtUtc: String,
)

sealed interface GrowthResearchUiState {
    data object Idle : GrowthResearchUiState
    data class Streaming(val partialJson: String) : GrowthResearchUiState
    data class Success(val blueprint: GrowthResearchBlueprint) : GrowthResearchUiState
    data class Error(val message: String) : GrowthResearchUiState
}

data class MuseBatchPublishReport(
    val executedAtUtc: String,
    val modeLabel: String,
    val attemptedCount: Int,
    val publishedCount: Int,
    val blockedOrFailedCount: Int,
    val summary: String,
    val perPostLogs: List<String>,
)

interface GrowthResearchClient {
    suspend fun generate2MGrowthBlueprintStream(
        objective: String,
        followersCurrent: Long,
        viewsCurrent: Long,
        platforms: List<SocialPlatformMetrics>,
        queue: List<SocialPostingQueueItem>,
        onPartialJson: (String) -> Unit,
    ): Result<GrowthResearchBlueprint>
}

interface MetaGraphPublisherClient {
    suspend fun publishPostToFacebookPage(
        pageId: String,
        pageAccessToken: String,
        message: String,
        linkUrl: String?,
    ): Result<String>
}

class HttpMetaGraphPublisherClient : MetaGraphPublisherClient {
    override suspend fun publishPostToFacebookPage(
        pageId: String,
        pageAccessToken: String,
        message: String,
        linkUrl: String?,
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanPageId = pageId.trim()
        val cleanToken = pageAccessToken.trim()
        if (cleanPageId.isBlank() || cleanToken.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Enter a valid Facebook Page ID and Meta Page Access Token to execute a live Graph API post."),
            )
        }
        var conn: HttpURLConnection? = null
        try {
            val endpoint = URL("https://graph.facebook.com/v21.0/${URLEncoder.encode(cleanPageId, "UTF-8")}/feed")
            conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 20_000
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer $cleanToken")
            }
            val formBody = buildString {
                append("message=").append(URLEncoder.encode(message, "UTF-8"))
                if (!linkUrl.isNullOrBlank()) {
                    append("&link=").append(URLEncoder.encode(linkUrl, "UTF-8"))
                }
            }
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(formBody)
                writer.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code in 200..299) {
                val postId = runCatching { JSONObject(body).optString("id") }.getOrNull().orEmpty()
                Result.success(postId.ifBlank { "graph-http-$code" })
            } else {
                val errMsg = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message")
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Meta Graph API HTTP $code"
                Result.failure(IllegalStateException(errMsg))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.localizedMessage ?: "Meta Graph API request failed.", e))
        } finally {
            conn?.disconnect()
        }
    }
}

class FirebaseGrowthResearchClient : GrowthResearchClient {

    private val schema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Short campaign title for hitting 2M followers and 2M views across Facebook, Instagram, and Messenger"),
            "executiveThesis" to Schema.string(description = "2-3 sentence growth thesis connecting Reels hooks, Messenger comment-to-DM loops, and Facebook Page/Group connections"),
            "facebookPlaybook" to Schema.array(
                items = Schema.string(),
                description = "Concrete Facebook Page & public profile growth actions",
            ),
            "instagramReelsPlaybook" to Schema.array(
                items = Schema.string(),
                description = "Concrete Instagram @anika_inc_ Reels growth actions",
            ),
            "messengerFunnelPlaybook" to Schema.array(
                items = Schema.string(),
                description = "Concrete Messenger Broadcast & comment-keyword DM automation steps",
            ),
            "newFacebookConnectionTactics" to Schema.array(
                items = Schema.string(),
                description = "Concrete tactics for building new Facebook creator, music group, and brand connections",
            ),
            "dailyCadenceTargets" to Schema.array(
                items = Schema.string(),
                description = "Measurable daily posting & conversion targets toward 2,000,000 followers and 2,000,000 views",
            ),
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
            if ("app check" in msg || MUSE_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return MUSE_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                MUSE_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (model: GenerativeModel, modelId: String) -> T,
    ): T {
        try {
            return withTimeout(MUSE_PRIMARY_TIMEOUT_MS) {
                block(primaryModel, "gemini-4-hydrogen")
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(MUSE_TAG, "Primary gemini-4-hydrogen timed out after ${MUSE_PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(MUSE_TAG, "Primary model hit transient error; falling back to gemini-3.5-flash-lite", e)
        }
        return withTimeout(MUSE_FALLBACK_TIMEOUT_MS) {
            block(fallbackModel, "gemini-3.5-flash-lite")
        }
    }

    override suspend fun generate2MGrowthBlueprintStream(
        objective: String,
        followersCurrent: Long,
        viewsCurrent: Long,
        platforms: List<SocialPlatformMetrics>,
        queue: List<SocialPostingQueueItem>,
        onPartialJson: (String) -> Unit,
    ): Result<GrowthResearchBlueprint> {
        val cleanObjective = objective.trim().ifBlank {
            "Reach 2,000,000 followers and 2,000,000+ views across Facebook, Instagram @anika_inc_, and Messenger for Anika Inc while adding new Facebook creator and community connections."
        }
        val channelLines = platforms
            .filter { it.id in setOf("facebook", "instagram", "messenger", "threads", "youtube") }
            .joinToString("\n") {
                "- ${it.displayName} (${it.handle}): followers=${it.followers}, views=${it.views}, shares=${it.shares}, status=${it.connectionStatus}"
            }
        val queueLines = queue.take(6).joinToString("\n") {
            "- ${it.title} [${it.kind} -> ${it.postTo} | status=${it.status}] hook='${it.hookLine}'"
        }
        val prompt = """
            You are Chief Growth & Audience Architect for Anika Incorporated (Leonard Garcia — music, 432/528 Hz sound lab, Visual Worlds, and creator tech).
            Objective:
            "$cleanObjective"

            Current Verified Baseline:
            - Total Tracked Followers: $followersCurrent / 2,000,000 target
            - Total Tracked Views: $viewsCurrent / 2,000,000 target
            Channels:
            $channelLines

            Active Posting Queue:
            $queueLines

            Design a crisp, non-spammy, policy-compliant 2M growth plan across Facebook, Instagram (@anika_inc_), and Messenger, plus concrete tactics for creating high-value new connections on Facebook (collaborator tagging, music/creator groups, Messenger keyword opt-in 'ANIKA', crossposting workflows).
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
                return Result.failure(IllegalStateException("Gemini returned an empty 2M growth blueprint."))
            }
            val json = JSONObject(rawJson)
            fun jsonList(key: String): List<String> {
                val arr = json.optJSONArray(key) ?: return emptyList()
                return List(arr.length()) { i -> arr.optString(i) }.filter { it.isNotBlank() }
            }
            Result.success(
                GrowthResearchBlueprint(
                    headline = json.optString("headline", "Anika Inc 2M Meta & Messenger Blueprint"),
                    modelUsed = modelId,
                    executiveThesis = json.optString("executiveThesis"),
                    facebookPlaybook = jsonList("facebookPlaybook"),
                    instagramReelsPlaybook = jsonList("instagramReelsPlaybook"),
                    messengerFunnelPlaybook = jsonList("messengerFunnelPlaybook"),
                    newFacebookConnectionTactics = jsonList("newFacebookConnectionTactics"),
                    dailyCadenceTargets = jsonList("dailyCadenceTargets"),
                    generatedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                ),
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(MUSE_TAG, "2M growth blueprint timed out after fallback", e)
            Result.failure(IllegalStateException("2M growth research timed out. Check connection and retry.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(MUSE_TAG, "2M growth blueprint generation failed", e)
            Result.failure(IllegalStateException(e.localizedMessage ?: "Firebase AI Logic growth research failed.", e))
        }
    }
}

object MuseAutoPostCodeGenerator {

    fun buildLiveQueueManifestJson(
        pkg: FacebookPageBuildPackage,
        queue: List<SocialPostingQueueItem>,
        onlyApproved: Boolean = true,
    ): String {
        val selected = if (onlyApproved) {
            queue.filter { it.status.equals("Approved", ignoreCase = true) }
        } else {
            queue
        }
        val postsArray = JSONArray()
        selected.forEach { item ->
            postsArray.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("kind", item.kind)
                    put("status", item.status)
                    put("channels", JSONArray(listOf("facebook", "instagram", "messenger")))
                    put("hook", item.hookLine)
                    put("caption", "${item.captionDraft}\n${pkg.firstReelHashtags}")
                    put("messengerBroadcast", "New from ${pkg.pageName}: ${item.title} — ${item.hookLine} Listen on Suno @anikainc")
                    put("ctaUrl", pkg.pageUrl)
                },
            )
        }
        return JSONObject().apply {
            put("brand", pkg.pageName)
            put("category", pkg.category)
            put("pageUrl", pkg.pageUrl)
            put("postCount", selected.size)
            put("approvalRequired", true)
            put("generatedAtUtc", GoogleWeeklySettlementEngine.currentUtcTimestampIso())
            put("posts", postsArray)
        }.toString(2)
    }

    fun generateMuseCode(
        target: MuseCodeTarget,
        pkg: FacebookPageBuildPackage,
        queue: List<SocialPostingQueueItem>,
        pageIdHint: String = "<YOUR_FB_PAGE_ID>",
    ): String {
        val approvedCount = queue.count { it.status.equals("Approved", ignoreCase = true) }
        val resolvedPageId = pageIdHint.trim().ifBlank { "<YOUR_FB_PAGE_ID>" }
        return when (target) {
            MuseCodeTarget.ANIKA_QUEUE_MANIFEST -> buildLiveQueueManifestJson(pkg, queue, onlyApproved = false)

            MuseCodeTarget.META_GRAPH_NODE -> """
                // ${target.fileName} — Muse Multi-Channel Auto-Poster for ${pkg.pageName}
                // Live Approved Queue Posts: $approvedCount | Channels: Facebook + Instagram + Messenger
                // Reads secrets strictly from environment variables (never hardcode Meta tokens).
                import fs from "node:fs";

                const GRAPH_BASE = "https://graph.facebook.com/v21.0";
                const FB_PAGE_ID = process.env.FB_PAGE_ID || "$resolvedPageId";
                const FB_PAGE_TOKEN = process.env.FB_PAGE_ACCESS_TOKEN;
                const IG_USER_ID = process.env.IG_BUSINESS_ACCOUNT_ID;
                const MESSENGER_BROADCAST_ID = process.env.MESSENGER_CREATIVE_ID;

                if (!FB_PAGE_TOKEN) {
                  throw new Error("Missing FB_PAGE_ACCESS_TOKEN env var. Export token before running Muse.");
                }

                const manifest = JSON.parse(fs.readFileSync("./anika-muse-queue.json", "utf8"));
                const approvedPosts = manifest.posts.filter((p) => p.status === "Approved");

                async function postToFacebook(post) {
                  const res = await fetch(`${'$'}{GRAPH_BASE}/${'$'}{FB_PAGE_ID}/feed`, {
                    method: "POST",
                    headers: { "Content-Type": "application/json", Authorization: `Bearer ${'$'}{FB_PAGE_TOKEN}` },
                    body: JSON.stringify({ message: `${'$'}{post.hook}\n\n${'$'}{post.caption}`, link: post.ctaUrl }),
                  });
                  if (!res.ok) throw new Error(`Facebook HTTP ${'$'}{res.status}: ${'$'}{await res.text()}`);
                  return res.json();
                }

                async function postToInstagram(post) {
                  if (!IG_USER_ID || !post.mediaUrl) return { skipped: "Requires IG_BUSINESS_ACCOUNT_ID + mediaUrl" };
                  const container = await fetch(`${'$'}{GRAPH_BASE}/${'$'}{IG_USER_ID}/media`, {
                    method: "POST",
                    headers: { "Content-Type": "application/json", Authorization: `Bearer ${'$'}{FB_PAGE_TOKEN}` },
                    body: JSON.stringify({ media_type: "REELS", video_url: post.mediaUrl, caption: post.caption }),
                  }).then((r) => r.json());
                  return fetch(`${'$'}{GRAPH_BASE}/${'$'}{IG_USER_ID}/media_publish`, {
                    method: "POST",
                    headers: { "Content-Type": "application/json", Authorization: `Bearer ${'$'}{FB_PAGE_TOKEN}` },
                    body: JSON.stringify({ creation_id: container.id }),
                  }).then((r) => r.json());
                }

                async function sendMessengerUpdate(post) {
                  if (!MESSENGER_BROADCAST_ID) return { skipped: "Set MESSENGER_CREATIVE_ID for fan broadcasts" };
                  return fetch(`${'$'}{GRAPH_BASE}/me/broadcast_messages`, {
                    method: "POST",
                    headers: { "Content-Type": "application/json", Authorization: `Bearer ${'$'}{FB_PAGE_TOKEN}` },
                    body: JSON.stringify({ message_creative_id: MESSENGER_BROADCAST_ID, notification_type: "REGULAR", tag: "POST_UPDATE" }),
                  }).then((r) => r.json());
                }

                for (const post of approvedPosts) {
                  const fb = await postToFacebook(post);
                  const ig = await postToInstagram(post);
                  const msg = await sendMessengerUpdate(post);
                  console.log("[MUSE PUBLISHED]", post.id, { fb, ig, msg });
                }
            """.trimIndent()

            MuseCodeTarget.PYTHON_BATCH_RUNNER -> """
                # ${target.fileName} — Muse Batch Poster for ${pkg.pageName} ($approvedCount Approved posts queued)
                import json, os, time, urllib.request, urllib.parse

                FB_PAGE_ID = os.environ.get("FB_PAGE_ID", "$resolvedPageId")
                FB_TOKEN = os.environ["FB_PAGE_ACCESS_TOKEN"]
                GRAPH = "https://graph.facebook.com/v21.0"

                with open("anika-muse-queue.json", "r", encoding="utf-8") as f:
                    manifest = json.load(f)

                approved = [p for p in manifest["posts"] if p.get("status") == "Approved"]
                print(f"Muse executing {len(approved)} approved posts for {manifest['brand']}...")

                for item in approved:
                    payload = urllib.parse.urlencode({
                        "message": f"{item['hook']}\n\n{item['caption']}",
                        "link": item["ctaUrl"],
                    }).encode("utf-8")
                    req = urllib.request.Request(
                        f"{GRAPH}/{FB_PAGE_ID}/feed",
                        data=payload,
                        headers={"Authorization": f"Bearer {FB_TOKEN}"},
                        method="POST",
                    )
                    with urllib.request.urlopen(req, timeout=20) as resp:
                        print("Posted:", item["id"], resp.read().decode("utf-8"))
                    time.sleep(2)
            """.trimIndent()

            MuseCodeTarget.CLOUD_RUN_DISPATCHER -> """
                # ${target.fileName} — Muse Scheduled Auto-Publisher Gateway
                service: anika-muse-autoposter
                project: gen-lang-client-0783264732
                region: us-west2
                schedule: "0 11,17 * * *" # 2 daily waves synced with peak Facebook/IG/Messenger windows
                governance:
                  approval_gate_required: true
                  signer: "Leonard Garcia (leonardg.base.eth)"
                  channels:
                    - facebook_page: "${pkg.pageName}"
                    - instagram_business: "@anika_inc_"
                    - messenger_broadcast: "ANIKA_VIP_OPT_IN"
                  approved_posts_staged: $approvedCount
                  secret_env_vars:
                    - FB_PAGE_ACCESS_TOKEN
                    - IG_BUSINESS_ACCOUNT_ID
            """.trimIndent()
        }
    }
}
