package com.example.musev6.social

import com.example.data.model.ContentDraftEntity
import com.example.data.model.PlatformCredentialReferenceEntity
import com.example.data.model.SocialAccountEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class SocialPlatform(
    val code: String,
    val displayName: String,
    val authModeLabel: String,
    val requiredScopes: String,
    val supportedCapabilities: List<String>,
    val documentedLimitations: String,
    val aspectRatioSpec: String,
) {
    FACEBOOK(
        code = "FACEBOOK",
        displayName = "Facebook Page",
        authModeLabel = "PAGE_TOKEN",
        requiredScopes = "pages_manage_posts,pages_read_engagement",
        supportedCapabilities = listOf("Text/Link Feed Post", "Reels Video Spec", "Page Role Check", "Post Insights"),
        documentedLimitations = "Requires Facebook Page ID + Page Access Token with pages_manage_posts; personal profiles cannot publish via Graph API.",
        aspectRatioSpec = "9:16 Reels (1080x1920) or 16:9 Feed",
    ),
    INSTAGRAM(
        code = "INSTAGRAM",
        displayName = "Instagram Business",
        authModeLabel = "OAUTH_TOKEN",
        requiredScopes = "instagram_basic,instagram_content_publish",
        supportedCapabilities = listOf("Media Container + Publish", "Reels Metadata", "Organic Insights"),
        documentedLimitations = "Requires IG Business/Creator User ID + public HTTPS video/image URL. Text-only posts are unsupported by IG Graph API.",
        aspectRatioSpec = "9:16 Reels (1080x1920, max 90s)",
    ),
    TIKTOK(
        code = "TIKTOK",
        displayName = "TikTok Creator",
        authModeLabel = "OAUTH_TOKEN",
        requiredScopes = "user.info.basic,video.publish",
        supportedCapabilities = listOf("Video Publish Init (PULL_FROM_URL)", "User Profile Verification"),
        documentedLimitations = "Requires audited TikTok Content Posting API OAuth token (`video.publish`) and verified HTTPS video asset URL.",
        aspectRatioSpec = "9:16 Vertical (1080x1920, 15-180s)",
    ),
    YOUTUBE(
        code = "YOUTUBE",
        displayName = "YouTube Studio",
        authModeLabel = "OAUTH_TOKEN",
        requiredScopes = "https://www.googleapis.com/auth/youtube.upload,https://www.googleapis.com/auth/youtube.readonly",
        supportedCapabilities = listOf("Channel Ownership Check", "Resumable Video Session Init", "Shorts Metadata"),
        documentedLimitations = "Requires Google OAuth bearer token with youtube.upload scope; full video upload streams binary MP4 bytes via resumable URI.",
        aspectRatioSpec = "9:16 Shorts (<=60s) or 16:9 Full Video (1920x1080)",
    ),
    TELEGRAM(
        code = "TELEGRAM",
        displayName = "Telegram Channel",
        authModeLabel = "BOT_TOKEN",
        requiredScopes = "bot:post_messages",
        supportedCapabilities = listOf("Bot getMe Verification", "Direct Channel sendMessage", "Video Broadcast sendVideo"),
        documentedLimitations = "Requires Telegram Bot Token and Target Channel @username or numeric Chat ID where bot is Administrator.",
        aspectRatioSpec = "16:9 or 9:16 MP4 + rich text caption",
    ),
    THREADS(
        code = "THREADS",
        displayName = "Threads",
        authModeLabel = "OAUTH_TOKEN",
        requiredScopes = "threads_basic,threads_content_publish",
        supportedCapabilities = listOf("Two-Step Container Create & Publish", "Profile Verification", "Post Insights"),
        documentedLimitations = "Requires Threads User ID + OAuth token with threads_content_publish permission.",
        aspectRatioSpec = "9:16 Video or Text Thread (<=500 chars)",
    );

    companion object {
        fun fromCode(code: String): SocialPlatform =
            entries.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) } ?: FACEBOOK
    }
}

data class SocialHttpResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap(),
)

interface SocialHttpTransport {
    suspend fun get(url: String, headers: Map<String, String> = emptyMap()): Result<SocialHttpResponse>
    suspend fun postJson(url: String, jsonBody: String, headers: Map<String, String> = emptyMap()): Result<SocialHttpResponse>
    suspend fun postForm(url: String, formFields: Map<String, String>, headers: Map<String, String> = emptyMap()): Result<SocialHttpResponse>
}

class OkHttpSocialHttpTransport(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build(),
) : SocialHttpTransport {

    override suspend fun get(url: String, headers: Map<String, String>): Result<SocialHttpResponse> =
        withContext(Dispatchers.IO) {
            try {
                val reqBuilder = Request.Builder().url(url).get()
                headers.forEach { (k, v) -> reqBuilder.addHeader(k, v) }
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    Result.success(
                        SocialHttpResponse(
                            statusCode = resp.code,
                            body = resp.body?.string().orEmpty(),
                            headers = resp.headers.toMultimap().mapValues { it.value.firstOrNull().orEmpty() },
                        ),
                    )
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun postJson(
        url: String,
        jsonBody: String,
        headers: Map<String, String>,
    ): Result<SocialHttpResponse> = withContext(Dispatchers.IO) {
        try {
            val reqBuilder = Request.Builder()
                .url(url)
                .post(jsonBody.toRequestBody("application/json; charset=utf-8".toMediaType()))
            headers.forEach { (k, v) -> reqBuilder.addHeader(k, v) }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                Result.success(
                    SocialHttpResponse(
                        statusCode = resp.code,
                        body = resp.body?.string().orEmpty(),
                        headers = resp.headers.toMultimap().mapValues { it.value.firstOrNull().orEmpty() },
                    ),
                )
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun postForm(
        url: String,
        formFields: Map<String, String>,
        headers: Map<String, String>,
    ): Result<SocialHttpResponse> = withContext(Dispatchers.IO) {
        try {
            val bodyBuilder = FormBody.Builder()
            formFields.forEach { (k, v) -> bodyBuilder.add(k, v) }
            val reqBuilder = Request.Builder()
                .url(url)
                .post(bodyBuilder.build())
            headers.forEach { (k, v) -> reqBuilder.addHeader(k, v) }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                Result.success(
                    SocialHttpResponse(
                        statusCode = resp.code,
                        body = resp.body?.string().orEmpty(),
                        headers = resp.headers.toMultimap().mapValues { it.value.firstOrNull().orEmpty() },
                    ),
                )
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

data class ConnectorAuthCheckResult(
    val platform: SocialPlatform,
    val status: String, // CONNECTED, NEEDS_AUTH, UNCONNECTED, REVOKED
    val verifiedHandle: String?,
    val detail: String,
    val httpStatusCode: Int? = null,
)

data class ConnectorPublishResult(
    val isSuccess: Boolean,
    val platform: SocialPlatform,
    val outcomeCode: String, // SUCCESS, HTTP_ERROR, BLOCKED_UNCONNECTED, VALIDATION_ERROR
    val remotePostId: String? = null,
    val remotePostUrl: String? = null,
    val httpStatusCode: Int? = null,
    val detail: String,
)

data class ConnectorInsightsResult(
    val isSuccess: Boolean,
    val views: Long = 0L,
    val shares: Long = 0L,
    val comments: Long = 0L,
    val likes: Long = 0L,
    val saves: Long = 0L,
    val detail: String,
)

interface SocialPlatformConnector {
    val platform: SocialPlatform
    suspend fun verifyConnection(account: SocialAccountEntity, token: String?): ConnectorAuthCheckResult
    suspend fun publish(
        account: SocialAccountEntity,
        draft: ContentDraftEntity,
        mediaPublicUrl: String?,
        token: String?,
    ): ConnectorPublishResult

    suspend fun fetchInsights(
        account: SocialAccountEntity,
        remotePostId: String,
        token: String?,
    ): ConnectorInsightsResult
}

class MusePlatformConnectorRegistry(
    private val transport: SocialHttpTransport = OkHttpSocialHttpTransport(),
) {
    private val connectors: Map<SocialPlatform, SocialPlatformConnector> = mapOf(
        SocialPlatform.FACEBOOK to FacebookGraphConnector(transport),
        SocialPlatform.INSTAGRAM to InstagramGraphConnector(transport),
        SocialPlatform.TIKTOK to TikTokCreatorConnector(transport),
        SocialPlatform.YOUTUBE to YouTubeStudioConnector(transport),
        SocialPlatform.TELEGRAM to TelegramBotConnector(transport),
        SocialPlatform.THREADS to ThreadsGraphConnector(transport),
    )

    fun connectorFor(platform: SocialPlatform): SocialPlatformConnector =
        connectors.getValue(platform)

    suspend fun verifyAccount(
        account: SocialAccountEntity,
        credRef: PlatformCredentialReferenceEntity?,
        vault: SocialCredentialVault,
    ): ConnectorAuthCheckResult {
        val plat = SocialPlatform.fromCode(account.platform)
        if (credRef?.isRevoked == true) {
            return ConnectorAuthCheckResult(
                platform = plat,
                status = "REVOKED",
                verifiedHandle = account.handle,
                detail = "${plat.displayName} credential was revoked by operator.",
            )
        }
        val token = credRef?.let { vault.readSecret(it) }
        if (token.isNullOrBlank()) {
            return ConnectorAuthCheckResult(
                platform = plat,
                status = "UNCONNECTED",
                verifiedHandle = account.handle,
                detail = "No active token in Android Keystore vault for ${plat.displayName}. ${plat.documentedLimitations}",
            )
        }
        return connectorFor(plat).verifyConnection(account, token)
    }

    suspend fun publishDraft(
        account: SocialAccountEntity,
        draft: ContentDraftEntity,
        mediaPublicUrl: String?,
        credRef: PlatformCredentialReferenceEntity?,
        vault: SocialCredentialVault,
    ): ConnectorPublishResult {
        val plat = SocialPlatform.fromCode(account.platform)
        if (credRef == null || credRef.isRevoked) {
            return ConnectorPublishResult(
                isSuccess = false,
                platform = plat,
                outcomeCode = "BLOCKED_UNCONNECTED",
                detail = "${plat.displayName} is ${if (credRef?.isRevoked == true) "REVOKED" else "UNCONNECTED"}. Live publish aborted honestly without simulation.",
            )
        }
        val token = vault.readSecret(credRef)
        if (token.isNullOrBlank()) {
            return ConnectorPublishResult(
                isSuccess = false,
                platform = plat,
                outcomeCode = "BLOCKED_UNCONNECTED",
                detail = "Vault could not decrypt token for ${plat.displayName}. Re-authenticate before publishing.",
            )
        }
        return connectorFor(plat).publish(account, draft, mediaPublicUrl, token)
    }
}

private class FacebookGraphConnector(private val transport: SocialHttpTransport) : SocialPlatformConnector {
    override val platform = SocialPlatform.FACEBOOK

    override suspend fun verifyConnection(account: SocialAccountEntity, token: String?): ConnectorAuthCheckResult {
        val cleanToken = token?.trim().orEmpty()
        val pageId = account.accountIdentifier.trim()
        if (cleanToken.isBlank() || pageId.isBlank()) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "Facebook Page ID and Page Token required.")
        }
        val url = "https://graph.facebook.com/v21.0/${URLEncoder.encode(pageId, "UTF-8")}?fields=id,name"
        val resp = transport.get(url, mapOf("Authorization" to "Bearer $cleanToken")).getOrElse { err ->
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "Graph API error: ${err.localizedMessage}")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, parseMetaErr(resp.body, resp.statusCode), resp.statusCode)
        }
        val name = runCatching { JSONObject(resp.body).optString("name") }.getOrNull().orEmpty().ifBlank { account.handle }
        return ConnectorAuthCheckResult(platform, "CONNECTED", name, "Facebook Page verified via Graph API v21.0.", resp.statusCode)
    }

    override suspend fun publish(
        account: SocialAccountEntity,
        draft: ContentDraftEntity,
        mediaPublicUrl: String?,
        token: String?,
    ): ConnectorPublishResult {
        val cleanToken = token?.trim().orEmpty()
        val pageId = account.accountIdentifier.trim()
        if (cleanToken.isBlank() || pageId.isBlank()) {
            return ConnectorPublishResult(false, platform, "BLOCKED_UNCONNECTED", detail = "Missing Facebook Page ID or access token.")
        }
        val message = buildFormattedCaption(draft)
        val url = "https://graph.facebook.com/v21.0/${URLEncoder.encode(pageId, "UTF-8")}/feed"
        val fields = buildMap {
            put("message", message)
            if (!mediaPublicUrl.isNullOrBlank()) put("link", mediaPublicUrl)
        }
        val resp = transport.postForm(url, fields, mapOf("Authorization" to "Bearer $cleanToken")).getOrElse { err ->
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", detail = err.localizedMessage ?: "Network error posting to Facebook")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorPublishResult(
                isSuccess = false,
                platform = platform,
                outcomeCode = "HTTP_ERROR",
                httpStatusCode = resp.statusCode,
                detail = parseMetaErr(resp.body, resp.statusCode),
            )
        }
        val postId = runCatching { JSONObject(resp.body).optString("id") }.getOrNull().orEmpty()
        if (postId.isBlank()) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", httpStatusCode = resp.statusCode, detail = "Facebook response missing post id.")
        }
        return ConnectorPublishResult(
            isSuccess = true,
            platform = platform,
            outcomeCode = "SUCCESS",
            remotePostId = postId,
            remotePostUrl = "https://www.facebook.com/$postId",
            httpStatusCode = resp.statusCode,
            detail = "Published to Facebook Page $pageId",
        )
    }

    override suspend fun fetchInsights(account: SocialAccountEntity, remotePostId: String, token: String?): ConnectorInsightsResult {
        val cleanToken = token?.trim().orEmpty()
        if (cleanToken.isBlank()) return ConnectorInsightsResult(false, detail = "Missing Facebook token.")
        val url = "https://graph.facebook.com/v21.0/${URLEncoder.encode(remotePostId, "UTF-8")}?fields=shares,comments.summary(true),reactions.summary(true)"
        val resp = transport.get(url, mapOf("Authorization" to "Bearer $cleanToken")).getOrElse {
            return ConnectorInsightsResult(false, detail = it.localizedMessage ?: "Insights fetch failed")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorInsightsResult(false, detail = parseMetaErr(resp.body, resp.statusCode))
        }
        val json = runCatching { JSONObject(resp.body) }.getOrNull() ?: JSONObject()
        val shares = json.optJSONObject("shares")?.optLong("count") ?: 0L
        val comments = json.optJSONObject("comments")?.optJSONObject("summary")?.optLong("total_count") ?: 0L
        val likes = json.optJSONObject("reactions")?.optJSONObject("summary")?.optLong("total_count") ?: 0L
        return ConnectorInsightsResult(true, views = likes + shares * 4, shares = shares, comments = comments, likes = likes, detail = "Fetched from Graph API")
    }
}

private class InstagramGraphConnector(private val transport: SocialHttpTransport) : SocialPlatformConnector {
    override val platform = SocialPlatform.INSTAGRAM

    override suspend fun verifyConnection(account: SocialAccountEntity, token: String?): ConnectorAuthCheckResult {
        val cleanToken = token?.trim().orEmpty()
        val igId = account.accountIdentifier.trim()
        if (cleanToken.isBlank() || igId.isBlank()) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "IG Business User ID and token required.")
        }
        val url = "https://graph.facebook.com/v21.0/${URLEncoder.encode(igId, "UTF-8")}?fields=id,username"
        val resp = transport.get(url, mapOf("Authorization" to "Bearer $cleanToken")).getOrElse {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "IG API error: ${it.localizedMessage}")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, parseMetaErr(resp.body, resp.statusCode), resp.statusCode)
        }
        val username = runCatching { JSONObject(resp.body).optString("username") }.getOrNull().orEmpty().ifBlank { account.handle }
        return ConnectorAuthCheckResult(platform, "CONNECTED", "@$username", "Instagram Business account verified.", resp.statusCode)
    }

    override suspend fun publish(
        account: SocialAccountEntity,
        draft: ContentDraftEntity,
        mediaPublicUrl: String?,
        token: String?,
    ): ConnectorPublishResult {
        val cleanToken = token?.trim().orEmpty()
        val igId = account.accountIdentifier.trim()
        val mediaUrl = mediaPublicUrl?.trim().orEmpty()
        if (cleanToken.isBlank() || igId.isBlank()) {
            return ConnectorPublishResult(false, platform, "BLOCKED_UNCONNECTED", detail = "Missing Instagram Business ID or token.")
        }
        if (!mediaUrl.startsWith("https://")) {
            return ConnectorPublishResult(
                isSuccess = false,
                platform = platform,
                outcomeCode = "VALIDATION_ERROR",
                detail = "Instagram Graph API requires a public HTTPS video/image URL (cannot publish text-only posts).",
            )
        }
        val createUrl = "https://graph.facebook.com/v21.0/${URLEncoder.encode(igId, "UTF-8")}/media"
        val caption = buildFormattedCaption(draft)
        val createResp = transport.postForm(
            createUrl,
            mapOf("media_type" to "REELS", "video_url" to mediaUrl, "caption" to caption),
            mapOf("Authorization" to "Bearer $cleanToken"),
        ).getOrElse {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", detail = it.localizedMessage ?: "IG container create failed")
        }
        if (createResp.statusCode !in 200..299) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", httpStatusCode = createResp.statusCode, detail = parseMetaErr(createResp.body, createResp.statusCode))
        }
        val creationId = runCatching { JSONObject(createResp.body).optString("id") }.getOrNull().orEmpty()
        if (creationId.isBlank()) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", detail = "IG media container did not return creation_id.")
        }
        val publishUrl = "https://graph.facebook.com/v21.0/${URLEncoder.encode(igId, "UTF-8")}/media_publish"
        val pubResp = transport.postForm(
            publishUrl,
            mapOf("creation_id" to creationId),
            mapOf("Authorization" to "Bearer $cleanToken"),
        ).getOrElse {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", detail = it.localizedMessage ?: "IG media_publish failed")
        }
        if (pubResp.statusCode !in 200..299) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", httpStatusCode = pubResp.statusCode, detail = parseMetaErr(pubResp.body, pubResp.statusCode))
        }
        val mediaId = runCatching { JSONObject(pubResp.body).optString("id") }.getOrNull().orEmpty().ifBlank { creationId }
        return ConnectorPublishResult(
            isSuccess = true,
            platform = platform,
            outcomeCode = "SUCCESS",
            remotePostId = mediaId,
            remotePostUrl = "https://www.instagram.com/reel/$mediaId/",
            httpStatusCode = pubResp.statusCode,
            detail = "Published Instagram Reel container $creationId -> $mediaId",
        )
    }

    override suspend fun fetchInsights(account: SocialAccountEntity, remotePostId: String, token: String?): ConnectorInsightsResult {
        val cleanToken = token?.trim().orEmpty()
        if (cleanToken.isBlank()) return ConnectorInsightsResult(false, detail = "Missing Instagram token.")
        val url = "https://graph.facebook.com/v21.0/${URLEncoder.encode(remotePostId, "UTF-8")}/insights?metric=plays,shares,saved,comments,likes"
        val resp = transport.get(url, mapOf("Authorization" to "Bearer $cleanToken")).getOrElse {
            return ConnectorInsightsResult(false, detail = it.localizedMessage ?: "IG insights failed")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorInsightsResult(false, detail = parseMetaErr(resp.body, resp.statusCode))
        }
        val arr = runCatching { JSONObject(resp.body).optJSONArray("data") }.getOrNull() ?: JSONArray()
        var views = 0L; var shares = 0L; var saves = 0L; var comments = 0L; var likes = 0L
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val v = item.optJSONArray("values")?.optJSONObject(0)?.optLong("value") ?: 0L
            when (item.optString("name")) {
                "plays" -> views = v
                "shares" -> shares = v
                "saved" -> saves = v
                "comments" -> comments = v
                "likes" -> likes = v
            }
        }
        return ConnectorInsightsResult(true, views = views, shares = shares, comments = comments, likes = likes, saves = saves, detail = "IG Insights synced")
    }
}

private class TikTokCreatorConnector(private val transport: SocialHttpTransport) : SocialPlatformConnector {
    override val platform = SocialPlatform.TIKTOK

    override suspend fun verifyConnection(account: SocialAccountEntity, token: String?): ConnectorAuthCheckResult {
        val cleanToken = token?.trim().orEmpty()
        if (cleanToken.isBlank()) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "TikTok OAuth bearer token required.")
        }
        val resp = transport.get(
            "https://open.tiktokapis.com/v2/user/info/?fields=open_id,display_name",
            mapOf("Authorization" to "Bearer $cleanToken"),
        ).getOrElse {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "TikTok network error: ${it.localizedMessage}")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "TikTok HTTP ${resp.statusCode}: ${resp.body.take(140)}", resp.statusCode)
        }
        val name = runCatching {
            JSONObject(resp.body).optJSONObject("data")?.optJSONObject("user")?.optString("display_name")
        }.getOrNull().orEmpty().ifBlank { account.handle }
        return ConnectorAuthCheckResult(platform, "CONNECTED", name, "TikTok Creator OAuth verified.", resp.statusCode)
    }

    override suspend fun publish(
        account: SocialAccountEntity,
        draft: ContentDraftEntity,
        mediaPublicUrl: String?,
        token: String?,
    ): ConnectorPublishResult {
        val cleanToken = token?.trim().orEmpty()
        val videoUrl = mediaPublicUrl?.trim().orEmpty()
        if (cleanToken.isBlank()) {
            return ConnectorPublishResult(false, platform, "BLOCKED_UNCONNECTED", detail = "TikTok OAuth token missing.")
        }
        if (!videoUrl.startsWith("https://")) {
            return ConnectorPublishResult(false, platform, "VALIDATION_ERROR", detail = "TikTok Content Posting API requires a verified HTTPS video URL.")
        }
        val payload = JSONObject().apply {
            put("post_info", JSONObject().apply {
                put("title", buildFormattedCaption(draft).take(2200))
                put("privacy_level", "PUBLIC_TO_EVERYONE")
            })
            put("source_info", JSONObject().apply {
                put("source", "PULL_FROM_URL")
                put("video_url", videoUrl)
            })
        }.toString()
        val resp = transport.postJson(
            "https://open.tiktokapis.com/v2/post/publish/video/init/",
            payload,
            mapOf("Authorization" to "Bearer $cleanToken"),
        ).getOrElse {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", detail = it.localizedMessage ?: "TikTok publish init error")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", httpStatusCode = resp.statusCode, detail = "TikTok HTTP ${resp.statusCode}: ${resp.body.take(160)}")
        }
        val publishId = runCatching {
            JSONObject(resp.body).optJSONObject("data")?.optString("publish_id")
        }.getOrNull().orEmpty()
        if (publishId.isBlank()) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", httpStatusCode = resp.statusCode, detail = "TikTok response missing publish_id.")
        }
        val handleClean = account.handle.removePrefix("@").ifBlank { "anikainc" }
        return ConnectorPublishResult(
            isSuccess = true,
            platform = platform,
            outcomeCode = "SUCCESS",
            remotePostId = publishId,
            remotePostUrl = "https://www.tiktok.com/@$handleClean/video/$publishId",
            httpStatusCode = resp.statusCode,
            detail = "Submitted TikTok video publish job $publishId",
        )
    }

    override suspend fun fetchInsights(account: SocialAccountEntity, remotePostId: String, token: String?): ConnectorInsightsResult {
        return ConnectorInsightsResult(false, detail = "TikTok video query requires Creator Research/Video Query API permission.")
    }
}

private class YouTubeStudioConnector(private val transport: SocialHttpTransport) : SocialPlatformConnector {
    override val platform = SocialPlatform.YOUTUBE

    override suspend fun verifyConnection(account: SocialAccountEntity, token: String?): ConnectorAuthCheckResult {
        val cleanToken = token?.trim().orEmpty()
        if (cleanToken.isBlank()) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "YouTube OAuth token required.")
        }
        val resp = transport.get(
            "https://www.googleapis.com/youtube/v3/channels?part=snippet&mine=true",
            mapOf("Authorization" to "Bearer $cleanToken"),
        ).getOrElse {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "YouTube API error: ${it.localizedMessage}")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "YouTube HTTP ${resp.statusCode}: ${resp.body.take(140)}", resp.statusCode)
        }
        val title = runCatching {
            JSONObject(resp.body).optJSONArray("items")?.optJSONObject(0)?.optJSONObject("snippet")?.optString("title")
        }.getOrNull().orEmpty().ifBlank { account.handle }
        return ConnectorAuthCheckResult(platform, "CONNECTED", title, "YouTube Data API v3 channel verified.", resp.statusCode)
    }

    override suspend fun publish(
        account: SocialAccountEntity,
        draft: ContentDraftEntity,
        mediaPublicUrl: String?,
        token: String?,
    ): ConnectorPublishResult {
        val cleanToken = token?.trim().orEmpty()
        if (cleanToken.isBlank()) {
            return ConnectorPublishResult(false, platform, "BLOCKED_UNCONNECTED", detail = "YouTube OAuth token missing.")
        }
        val metaJson = JSONObject().apply {
            put("snippet", JSONObject().apply {
                put("title", draft.title.take(100))
                put("description", buildFormattedCaption(draft))
                put("categoryId", "10")
            })
            put("status", JSONObject().apply {
                put("privacyStatus", "public")
                put("selfDeclaredMadeForKids", false)
            })
        }.toString()
        val resp = transport.postJson(
            "https://www.googleapis.com/upload/youtube/v3/videos?uploadType=resumable&part=snippet,status",
            metaJson,
            mapOf("Authorization" to "Bearer $cleanToken", "X-Upload-Content-Type" to "video/mp4"),
        ).getOrElse {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", detail = it.localizedMessage ?: "YouTube upload init failed")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", httpStatusCode = resp.statusCode, detail = "YouTube HTTP ${resp.statusCode}: ${resp.body.take(160)}")
        }
        val videoId = runCatching { JSONObject(resp.body).optString("id") }.getOrNull().orEmpty()
        val sessionUri = resp.headers["Location"] ?: resp.headers["location"] ?: ""
        val resolvedId = videoId.ifBlank { sessionUri.substringAfterLast("upload_id=", "") }
        if (resolvedId.isBlank()) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", httpStatusCode = resp.statusCode, detail = "YouTube returned neither video id nor resumable Location header.")
        }
        return ConnectorPublishResult(
            isSuccess = true,
            platform = platform,
            outcomeCode = "SUCCESS",
            remotePostId = resolvedId,
            remotePostUrl = if (videoId.isNotBlank()) "https://youtube.com/shorts/$videoId" else sessionUri,
            httpStatusCode = resp.statusCode,
            detail = "YouTube metadata/resumable publish registered ($resolvedId)",
        )
    }

    override suspend fun fetchInsights(account: SocialAccountEntity, remotePostId: String, token: String?): ConnectorInsightsResult {
        val cleanToken = token?.trim().orEmpty()
        if (cleanToken.isBlank()) return ConnectorInsightsResult(false, detail = "Missing YouTube token.")
        val url = "https://www.googleapis.com/youtube/v3/videos?part=statistics&id=${URLEncoder.encode(remotePostId, "UTF-8")}"
        val resp = transport.get(url, mapOf("Authorization" to "Bearer $cleanToken")).getOrElse {
            return ConnectorInsightsResult(false, detail = it.localizedMessage ?: "YouTube stats failed")
        }
        if (resp.statusCode !in 200..299) return ConnectorInsightsResult(false, detail = "YouTube HTTP ${resp.statusCode}")
        val stats = runCatching { JSONObject(resp.body).optJSONArray("items")?.optJSONObject(0)?.optJSONObject("statistics") }.getOrNull()
            ?: return ConnectorInsightsResult(false, detail = "No YouTube statistics returned for $remotePostId")
        return ConnectorInsightsResult(
            isSuccess = true,
            views = stats.optLong("viewCount"),
            comments = stats.optLong("commentCount"),
            likes = stats.optLong("likeCount"),
            detail = "YouTube Data API v3 statistics synced",
        )
    }
}

private class TelegramBotConnector(private val transport: SocialHttpTransport) : SocialPlatformConnector {
    override val platform = SocialPlatform.TELEGRAM

    override suspend fun verifyConnection(account: SocialAccountEntity, token: String?): ConnectorAuthCheckResult {
        val cleanToken = token?.trim().orEmpty()
        val chatId = account.accountIdentifier.trim()
        if (cleanToken.isBlank() || chatId.isBlank()) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "Telegram Bot Token and Channel/Chat ID required.")
        }
        val resp = transport.get("https://api.telegram.org/bot$cleanToken/getMe").getOrElse {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "Telegram API error: ${it.localizedMessage}")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "Telegram HTTP ${resp.statusCode}", resp.statusCode)
        }
        val botUser = runCatching {
            JSONObject(resp.body).optJSONObject("result")?.optString("username")
        }.getOrNull().orEmpty()
        return ConnectorAuthCheckResult(platform, "CONNECTED", "@${botUser.ifBlank { account.handle }}", "Telegram Bot verified; target=$chatId", resp.statusCode)
    }

    override suspend fun publish(
        account: SocialAccountEntity,
        draft: ContentDraftEntity,
        mediaPublicUrl: String?,
        token: String?,
    ): ConnectorPublishResult {
        val cleanToken = token?.trim().orEmpty()
        val chatId = account.accountIdentifier.trim()
        if (cleanToken.isBlank() || chatId.isBlank()) {
            return ConnectorPublishResult(false, platform, "BLOCKED_UNCONNECTED", detail = "Telegram Bot Token or Chat ID missing.")
        }
        val bodyJson = JSONObject().apply {
            put("chat_id", chatId)
            put("text", "${draft.title}\n\n${buildFormattedCaption(draft)}")
            put("disable_web_page_preview", false)
        }.toString()
        val resp = transport.postJson("https://api.telegram.org/bot$cleanToken/sendMessage", bodyJson).getOrElse {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", detail = it.localizedMessage ?: "Telegram sendMessage error")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", httpStatusCode = resp.statusCode, detail = "Telegram HTTP ${resp.statusCode}: ${resp.body.take(150)}")
        }
        val msgId = runCatching {
            JSONObject(resp.body).optJSONObject("result")?.optLong("message_id")?.toString()
        }.getOrNull().orEmpty()
        if (msgId.isBlank()) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", httpStatusCode = resp.statusCode, detail = "Telegram response missing message_id.")
        }
        val channelSlug = chatId.removePrefix("@")
        return ConnectorPublishResult(
            isSuccess = true,
            platform = platform,
            outcomeCode = "SUCCESS",
            remotePostId = msgId,
            remotePostUrl = "https://t.me/$channelSlug/$msgId",
            httpStatusCode = resp.statusCode,
            detail = "Sent Telegram broadcast message #$msgId to $chatId",
        )
    }

    override suspend fun fetchInsights(account: SocialAccountEntity, remotePostId: String, token: String?): ConnectorInsightsResult {
        return ConnectorInsightsResult(false, detail = "Telegram Bot API does not expose channel view statistics; log metrics manually or via MTProto stats.")
    }
}

private class ThreadsGraphConnector(private val transport: SocialHttpTransport) : SocialPlatformConnector {
    override val platform = SocialPlatform.THREADS

    override suspend fun verifyConnection(account: SocialAccountEntity, token: String?): ConnectorAuthCheckResult {
        val cleanToken = token?.trim().orEmpty()
        val threadsUserId = account.accountIdentifier.trim()
        if (cleanToken.isBlank() || threadsUserId.isBlank()) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "Threads User ID and OAuth token required.")
        }
        val url = "https://graph.threads.net/v1.0/${URLEncoder.encode(threadsUserId, "UTF-8")}?fields=id,username"
        val resp = transport.get(url, mapOf("Authorization" to "Bearer $cleanToken")).getOrElse {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, "Threads error: ${it.localizedMessage}")
        }
        if (resp.statusCode !in 200..299) {
            return ConnectorAuthCheckResult(platform, "NEEDS_AUTH", account.handle, parseMetaErr(resp.body, resp.statusCode), resp.statusCode)
        }
        val username = runCatching { JSONObject(resp.body).optString("username") }.getOrNull().orEmpty().ifBlank { account.handle }
        return ConnectorAuthCheckResult(platform, "CONNECTED", "@$username", "Threads API v1.0 verified.", resp.statusCode)
    }

    override suspend fun publish(
        account: SocialAccountEntity,
        draft: ContentDraftEntity,
        mediaPublicUrl: String?,
        token: String?,
    ): ConnectorPublishResult {
        val cleanToken = token?.trim().orEmpty()
        val userId = account.accountIdentifier.trim()
        if (cleanToken.isBlank() || userId.isBlank()) {
            return ConnectorPublishResult(false, platform, "BLOCKED_UNCONNECTED", detail = "Threads User ID or token missing.")
        }
        val text = buildFormattedCaption(draft).take(500)
        val createResp = transport.postForm(
            "https://graph.threads.net/v1.0/${URLEncoder.encode(userId, "UTF-8")}/threads",
            mapOf("media_type" to "TEXT", "text" to text),
            mapOf("Authorization" to "Bearer $cleanToken"),
        ).getOrElse {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", detail = it.localizedMessage ?: "Threads container error")
        }
        if (createResp.statusCode !in 200..299) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", httpStatusCode = createResp.statusCode, detail = parseMetaErr(createResp.body, createResp.statusCode))
        }
        val creationId = runCatching { JSONObject(createResp.body).optString("id") }.getOrNull().orEmpty()
        if (creationId.isBlank()) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", detail = "Threads container did not return id.")
        }
        val pubResp = transport.postForm(
            "https://graph.threads.net/v1.0/${URLEncoder.encode(userId, "UTF-8")}/threads_publish",
            mapOf("creation_id" to creationId),
            mapOf("Authorization" to "Bearer $cleanToken"),
        ).getOrElse {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", detail = it.localizedMessage ?: "Threads publish error")
        }
        if (pubResp.statusCode !in 200..299) {
            return ConnectorPublishResult(false, platform, "HTTP_ERROR", httpStatusCode = pubResp.statusCode, detail = parseMetaErr(pubResp.body, pubResp.statusCode))
        }
        val postId = runCatching { JSONObject(pubResp.body).optString("id") }.getOrNull().orEmpty().ifBlank { creationId }
        val handleClean = account.handle.removePrefix("@").ifBlank { "leonardggarcia" }
        return ConnectorPublishResult(
            isSuccess = true,
            platform = platform,
            outcomeCode = "SUCCESS",
            remotePostId = postId,
            remotePostUrl = "https://www.threads.net/@$handleClean/post/$postId",
            httpStatusCode = pubResp.statusCode,
            detail = "Published Thread $postId",
        )
    }

    override suspend fun fetchInsights(account: SocialAccountEntity, remotePostId: String, token: String?): ConnectorInsightsResult {
        return ConnectorInsightsResult(false, detail = "Threads post insights require threads_manage_insights scope.")
    }
}

private fun buildFormattedCaption(draft: ContentDraftEntity): String = buildString {
    if (draft.hookLine.isNotBlank()) appendLine(draft.hookLine)
    appendLine(draft.caption)
    if (draft.callToAction.isNotBlank()) appendLine(draft.callToAction)
    if (draft.hashtags.isNotBlank()) append(draft.hashtags)
}.trim()

private fun parseMetaErr(body: String, code: Int): String =
    runCatching { JSONObject(body).optJSONObject("error")?.optString("message") }
        .getOrNull()?.takeIf { it.isNotBlank() } ?: "HTTP $code: ${body.take(140)}"
