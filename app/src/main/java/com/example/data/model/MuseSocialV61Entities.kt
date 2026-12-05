package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "social_accounts")
data class SocialAccountEntity(
    @PrimaryKey val id: String,
    val platform: String, // FACEBOOK, INSTAGRAM, TIKTOK, YOUTUBE, TELEGRAM, THREADS
    val handle: String,
    val displayName: String,
    val accountIdentifier: String, // Page ID, IG Business ID, Channel ID, Bot/Chat ID, Threads ID
    val connectionStatus: String, // UNCONNECTED, NEEDS_AUTH, CONNECTED, REVOKED
    val supportedCapabilitiesCsv: String,
    val unsupportedNotes: String,
    val credentialRefId: String?,
    val lastVerifiedAtUtc: String?,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "social_content_assets")
data class ContentAssetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val assetType: String, // SONG, VIDEO, REEL, MUSIC_POSTER, SHORT
    val songTitle: String,
    val frequencyHz: Int,
    val bpm: Int,
    val visualWorldId: String?,
    val mediaUrlOrPath: String,
    val aspectRatio: String,
    val durationSec: Int,
    val targetPlatformsCsv: String,
    val notes: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "social_content_drafts")
data class ContentDraftEntity(
    @PrimaryKey val id: String,
    val campaignId: String,
    val contentAssetId: String?,
    val platform: String,
    val brandOwner: String,
    val title: String,
    val caption: String,
    val hashtags: String,
    val callToAction: String,
    val hookLine: String,
    val mediaSpecSummary: String,
    val contentHash: String,
    val isDuplicateFlagged: Boolean = false,
    val modelUsed: String,
    val status: String, // DRAFT, MEDIA_VALIDATED, PLATFORM_ADAPTED, PENDING_REVIEW, APPROVED, SCHEDULED, PUBLISHED, REJECTED
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "social_campaigns")
data class CampaignEntity(
    @PrimaryKey val id: String,
    val name: String,
    val brandTemplate: String, // LEONARD_GARCIA, GARCIA_SOUND, ZEPLIN_RECORDS, ANIKA_INC
    val objective: String,
    val targetSongTitle: String,
    val targetVideoAssetId: String?,
    val targetPlatformsCsv: String,
    val dailyScheduleRule: String, // DAILY, HOURLY, RECURRING, ONE_TIME
    val status: String, // DRAFT, ACTIVE, PAUSED, COMPLETED
    val adSpendApproved: Boolean = false,
    val budgetLimitUsd: Double = 0.0,
    val createdAtUtc: String,
    val createdAtEpochMs: Long,
)

@Entity(
    tableName = "social_publishing_jobs",
    indices = [Index(value = ["idempotencyKey"], unique = true)],
)
data class PublishingJobEntity(
    @PrimaryKey val id: String,
    val correlationId: String,
    val idempotencyKey: String,
    val campaignId: String,
    val draftId: String,
    val platform: String,
    val accountId: String,
    val scheduleFrequency: String, // ONE_TIME, DAILY, HOURLY, RECURRING
    val scheduledAtUtc: String,
    val scheduledEpochMs: Long,
    val workflowStage: String, // CONTENT_CREATION..REVENUE_ATTRIBUTION
    val status: String, // PENDING_APPROVAL, APPROVED, SCHEDULED, RUNNING, PUBLISHED, FAILED, BLOCKED_UNCONNECTED, CANCELLED
    val attemptCount: Int = 0,
    val maxRetries: Int = 3,
    val nextRetryEpochMs: Long? = null,
    val lastError: String? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "social_publishing_attempts")
data class PublishingAttemptEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val correlationId: String,
    val idempotencyKey: String,
    val attemptNumber: Int,
    val platform: String,
    val outcome: String, // SUCCESS, HTTP_ERROR, BLOCKED_UNCONNECTED, BLOCKED_UNAPPROVED, BLOCKED_DUPLICATE, VALIDATION_ERROR
    val httpStatusCode: Int? = null,
    val remotePostId: String? = null,
    val remotePostUrl: String? = null,
    val errorMessage: String? = null,
    val attemptedAtUtc: String,
    val attemptedEpochMs: Long,
)

@Entity(tableName = "social_approval_records")
data class ApprovalRecordEntity(
    @PrimaryKey val id: String,
    val correlationId: String,
    val targetType: String, // DRAFT, PUBLISHING_JOB, AD_SPEND, PLATFORM_CONNECTOR
    val targetId: String,
    val actionSummary: String,
    val approverName: String,
    val decision: String, // APPROVED, REJECTED, REVOKED
    val note: String,
    val decidedAtUtc: String,
    val decidedEpochMs: Long,
)

@Entity(
    tableName = "social_published_posts",
    indices = [Index(value = ["idempotencyKey"], unique = true)],
)
data class PublishedPostEntity(
    @PrimaryKey val id: String,
    val jobId: String,
    val idempotencyKey: String,
    val campaignId: String,
    val draftId: String,
    val platform: String,
    val accountId: String,
    val remotePostId: String,
    val remotePostUrl: String,
    val captionSnapshot: String,
    val publishedAtUtc: String,
    val publishedEpochMs: Long,
    val verificationNote: String,
)

@Entity(tableName = "social_engagement_snapshots")
data class EngagementSnapshotEntity(
    @PrimaryKey val id: String,
    val publishedPostId: String?,
    val campaignId: String,
    val platform: String,
    val trafficType: String, // ORGANIC or PAID
    val views: Long,
    val watchTimeSeconds: Long,
    val shares: Long,
    val saves: Long,
    val comments: Long,
    val likes: Long,
    val clicks: Long,
    val sourceLabel: String, // API_INSIGHTS or OPERATOR_RECORDED
    val capturedAtUtc: String,
    val capturedEpochMs: Long,
)

@Entity(tableName = "social_audience_snapshots")
data class AudienceSnapshotEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val followersTotal: Long,
    val followerDelta: Long,
    val viewsTotal: Long,
    val watchTimeHours: Double,
    val engagementRatePercent: Double,
    val topRegion: String,
    val capturedAtUtc: String,
    val capturedEpochMs: Long,
)

@Entity(tableName = "social_revenue_attributions")
data class RevenueAttributionEntity(
    @PrimaryKey val id: String,
    val campaignId: String,
    val publishedPostId: String?,
    val platform: String,
    val trafficSource: String, // ORGANIC, PAID, DIRECT_LINK, DSP_STREAM
    val conversionCount: Long,
    val grossRevenueUsd: Double,
    val adSpendUsd: Double,
    val attributionNote: String,
    val isConversionVerified: Boolean,
    val recordedAtUtc: String,
    val recordedEpochMs: Long,
)

@Entity(tableName = "social_credential_refs")
data class PlatformCredentialReferenceEntity(
    @PrimaryKey val id: String,
    val platform: String,
    val accountId: String,
    val keyAlias: String,
    val keystoreEncryptedBlobRef: String, // Reference key inside Keystore-backed prefs; NEVER plaintext secret
    val handleMasked: String,
    val grantedScopesCsv: String,
    val isRevoked: Boolean = false,
    val authMode: String, // OAUTH_TOKEN, BOT_TOKEN, PAGE_TOKEN, UNCONFIGURED
    val updatedAtUtc: String,
    val updatedEpochMs: Long,
)

@Entity(tableName = "social_audit_events")
data class SocialAuditEventEntity(
    @PrimaryKey val id: String,
    val correlationId: String,
    val agentName: String,
    val toolId: String,
    val eventType: String,
    val summary: String,
    val detail: String,
    val approvalRequired: Boolean,
    val isApproved: Boolean,
    val timestampUtc: String,
    val createdAtEpochMs: Long,
)
