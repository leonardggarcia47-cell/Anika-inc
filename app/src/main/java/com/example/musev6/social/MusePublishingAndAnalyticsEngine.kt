package com.example.musev6.social

import com.example.data.model.ApprovalRecordEntity
import com.example.data.model.AudienceSnapshotEntity
import com.example.data.model.CampaignEntity
import com.example.data.model.ContentAssetEntity
import com.example.data.model.ContentDraftEntity
import com.example.data.model.EngagementSnapshotEntity
import com.example.data.model.PlatformCredentialReferenceEntity
import com.example.data.model.PublishedPostEntity
import com.example.data.model.PublishingAttemptEntity
import com.example.data.model.PublishingJobEntity
import com.example.data.model.RevenueAttributionEntity
import com.example.data.model.SocialAccountEntity
import com.example.data.model.SocialAuditEventEntity
import com.example.data.repository.AnikaRepository
import com.example.wallet.GoogleWeeklySettlementEngine
import java.util.UUID

enum class SocialPublishingWorkflowStage(val step: Int, val label: String) {
    CONTENT_CREATION(1, "Content Creation"),
    MEDIA_VALIDATION(2, "Media Validation"),
    PLATFORM_ADAPTATION(3, "Platform Adaptation"),
    OPERATOR_REVIEW(4, "Operator Review"),
    APPROVAL(5, "Approval"),
    SCHEDULING(6, "Scheduling"),
    PUBLICATION(7, "Publication"),
    PERFORMANCE_COLLECTION(8, "Performance Collection"),
    REVENUE_ATTRIBUTION(9, "Revenue Attribution"),
}

data class EngagementSplitSummary(
    val organicViews: Long = 0L,
    val organicShares: Long = 0L,
    val organicSaves: Long = 0L,
    val organicComments: Long = 0L,
    val organicWatchHours: Double = 0.0,
    val paidViews: Long = 0L,
    val paidShares: Long = 0L,
    val paidClicks: Long = 0L,
    val paidWatchHours: Double = 0.0,
) {
    val totalViews: Long get() = organicViews + paidViews
    val organicPercent: Int
        get() = if (totalViews > 0) ((organicViews * 100.0) / totalViews).toInt().coerceIn(0, 100) else 100
}

data class RevenueAttributionSummary(
    val totalVerifiedConversions: Long = 0L,
    val totalGrossRevenueUsd: Double = 0.0,
    val totalApprovedAdSpendUsd: Double = 0.0,
    val organicRevenueUsd: Double = 0.0,
    val paidRevenueUsd: Double = 0.0,
) {
    val netContributionUsd: Double get() = totalGrossRevenueUsd - totalApprovedAdSpendUsd
}

sealed interface SocialPublishExecutionOutcome {
    data class Published(val post: PublishedPostEntity, val job: PublishingJobEntity) : SocialPublishExecutionOutcome
    data class Blocked(val reason: String, val job: PublishingJobEntity) : SocialPublishExecutionOutcome
    data class FailedRetryable(val reason: String, val job: PublishingJobEntity) : SocialPublishExecutionOutcome
}

/**
 * Coordinates durable scheduling, duplicate detection, approval enforcement,
 * idempotent publishing, retry recovery, organic vs paid analytics, revenue attribution,
 * and governance audit trails backed by Room v12.
 */
class MuseSocialCommandEngine(
    private val repository: AnikaRepository,
    private val vault: SocialCredentialVault,
    private val connectorRegistry: MusePlatformConnectorRegistry = MusePlatformConnectorRegistry(),
) {

    suspend fun ensureSeeded() {
        repository.ensureSocialSeeded(
            defaultAccounts = MuseCampaignManager.defaultAccountsSeed(),
            defaultAssets = MuseCampaignManager.defaultAssetsSeed(),
            defaultCampaigns = MuseCampaignManager.defaultCampaignTemplatesSeed(),
        )
    }

    suspend fun saveDraftWithDuplicateCheck(
        campaign: CampaignEntity,
        asset: ContentAssetEntity?,
        platform: SocialPlatform,
        title: String,
        hookLine: String,
        caption: String,
        hashtags: String,
        callToAction: String,
        modelUsed: String,
    ): ContentDraftEntity {
        val hash = MuseCampaignManager.computeContentHash(platform.code, title, caption)
        val duplicateCount = repository.countDuplicateDraftHashes(hash, platform.code, "")
        val draft = MuseCampaignManager.buildDraftEntity(
            campaign = campaign,
            asset = asset,
            platform = platform,
            title = title,
            hookLine = hookLine,
            caption = caption,
            hashtags = hashtags,
            callToAction = callToAction,
            modelUsed = modelUsed,
            isDuplicate = duplicateCount > 0,
        )
        repository.upsertContentDraft(draft)
        recordAudit(
            correlationId = "corr-draft-${draft.id}",
            agentName = "Muse Content Creator",
            toolId = "muse.post.studio",
            eventType = if (draft.isDuplicateFlagged) "DUPLICATE_CONTENT_FLAGGED" else "DRAFT_CREATED",
            summary = "Saved ${platform.displayName} draft '${draft.title}'",
            detail = if (draft.isDuplicateFlagged) "Duplicate hash detected ($hash); requires operator edit or explicit override." else "Adapted for ${platform.aspectRatioSpec}.",
            approvalRequired = true,
            isApproved = false,
        )
        return draft
    }

    suspend fun scheduleDraftForApproval(
        draft: ContentDraftEntity,
        scheduleFrequency: String = "DAILY",
        scheduledAtUtc: String = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
        scheduledEpochMs: Long = System.currentTimeMillis(),
        maxRetries: Int = 3,
    ): Result<PublishingJobEntity> {
        val cleanFreq = scheduleFrequency.trim().uppercase().ifBlank { "DAILY" }
        val correlationId = "corr-pub-${UUID.randomUUID().toString().take(8)}"
        val idempotencyKey = "idem-${draft.id}-${draft.platform}-${draft.contentHash.take(12)}"

        val existingJobs = repository.getPublishingJobsOnce()
        val existingDuplicate = existingJobs.firstOrNull {
            it.idempotencyKey == idempotencyKey && it.status !in setOf("CANCELLED", "REJECTED")
        }
        if (existingDuplicate != null) {
            return Result.failure(IllegalStateException("Duplicate schedule prevented: job ${existingDuplicate.id} already queued for this exact draft & platform."))
        }

        val accounts = repository.getSocialAccountsOnce()
        val account = accounts.firstOrNull { it.platform.equals(draft.platform, ignoreCase = true) }
            ?: SocialAccountEntity(
                id = "acct_${draft.platform.lowercase()}",
                platform = draft.platform,
                handle = "@anika_inc_",
                displayName = draft.platform,
                accountIdentifier = "",
                connectionStatus = "UNCONNECTED",
                supportedCapabilitiesCsv = "",
                unsupportedNotes = "",
                credentialRefId = null,
                lastVerifiedAtUtc = null,
                updatedAtEpochMs = System.currentTimeMillis(),
            )

        val nowMs = System.currentTimeMillis()
        val job = PublishingJobEntity(
            id = "job-${UUID.randomUUID().toString().take(8)}",
            correlationId = correlationId,
            idempotencyKey = idempotencyKey,
            campaignId = draft.campaignId,
            draftId = draft.id,
            platform = draft.platform,
            accountId = account.id,
            scheduleFrequency = cleanFreq,
            scheduledAtUtc = scheduledAtUtc,
            scheduledEpochMs = scheduledEpochMs,
            workflowStage = SocialPublishingWorkflowStage.OPERATOR_REVIEW.name,
            status = "PENDING_APPROVAL",
            attemptCount = 0,
            maxRetries = maxRetries.coerceIn(1, 5),
            nextRetryEpochMs = null,
            lastError = if (draft.isDuplicateFlagged) "Duplicate content warning — inspect before approving." else null,
            createdAtEpochMs = nowMs,
            updatedAtEpochMs = nowMs,
        )
        repository.upsertContentDraft(draft.copy(status = "PENDING_REVIEW", updatedAtEpochMs = nowMs))
        repository.upsertPublishingJob(job)
        recordAudit(
            correlationId = correlationId,
            agentName = "Muse Scheduler",
            toolId = "muse.social.calendar",
            eventType = "JOB_QUEUED_FOR_APPROVAL",
            summary = "Queued ${draft.platform} job '${draft.title}' ($cleanFreq)",
            detail = "Idempotency=$idempotencyKey • Awaiting explicit operator approval before publication.",
            approvalRequired = true,
            isApproved = false,
        )
        return Result.success(job)
    }

    suspend fun approvePublishingJob(
        jobId: String,
        approverName: String = "Leonard Garcia",
        note: String = "Approved via Meta Muse v6.1 Social Governance",
    ): Result<PublishingJobEntity> {
        val job = repository.getPublishingJobById(jobId)
            ?: return Result.failure(IllegalArgumentException("Publishing job $jobId not found."))
        val nowMs = System.currentTimeMillis()
        val nowUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        val approval = ApprovalRecordEntity(
            id = "appr-${UUID.randomUUID().toString().take(8)}",
            correlationId = job.correlationId,
            targetType = "PUBLISHING_JOB",
            targetId = job.id,
            actionSummary = "Approve ${job.platform} publishing job (${job.scheduleFrequency})",
            approverName = approverName,
            decision = "APPROVED",
            note = note,
            decidedAtUtc = nowUtc,
            decidedEpochMs = nowMs,
        )
        repository.insertApprovalRecord(approval)
        repository.getContentDraftById(job.draftId)?.let { draft ->
            repository.upsertContentDraft(draft.copy(status = "APPROVED", updatedAtEpochMs = nowMs))
        }
        val approvedJob = job.copy(
            status = "APPROVED",
            workflowStage = SocialPublishingWorkflowStage.SCHEDULING.name,
            lastError = null,
            updatedAtEpochMs = nowMs,
        )
        repository.upsertPublishingJob(approvedJob)
        recordAudit(
            correlationId = job.correlationId,
            agentName = "Muse Compliance",
            toolId = "muse.social.governance",
            eventType = "OPERATOR_APPROVED_JOB",
            summary = "$approverName approved ${job.platform} job ${job.id}",
            detail = note,
            approvalRequired = true,
            isApproved = true,
        )
        return Result.success(approvedJob)
    }

    suspend fun rejectPublishingJob(
        jobId: String,
        approverName: String = "Leonard Garcia",
        reason: String = "Rejected by operator review",
    ): Result<PublishingJobEntity> {
        val job = repository.getPublishingJobById(jobId)
            ?: return Result.failure(IllegalArgumentException("Publishing job $jobId not found."))
        val nowMs = System.currentTimeMillis()
        val nowUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        repository.insertApprovalRecord(
            ApprovalRecordEntity(
                id = "appr-${UUID.randomUUID().toString().take(8)}",
                correlationId = job.correlationId,
                targetType = "PUBLISHING_JOB",
                targetId = job.id,
                actionSummary = "Reject ${job.platform} publishing job",
                approverName = approverName,
                decision = "REJECTED",
                note = reason,
                decidedAtUtc = nowUtc,
                decidedEpochMs = nowMs,
            ),
        )
        repository.getContentDraftById(job.draftId)?.let { draft ->
            repository.upsertContentDraft(draft.copy(status = "REJECTED", updatedAtEpochMs = nowMs))
        }
        val cancelled = job.copy(
            status = "CANCELLED",
            lastError = reason,
            updatedAtEpochMs = nowMs,
        )
        repository.upsertPublishingJob(cancelled)
        recordAudit(
            correlationId = job.correlationId,
            agentName = "Muse Compliance",
            toolId = "muse.social.governance",
            eventType = "OPERATOR_REJECTED_JOB",
            summary = "Rejected ${job.platform} job ${job.id}",
            detail = reason,
            approvalRequired = true,
            isApproved = false,
        )
        return Result.success(cancelled)
    }

    /**
     * Executes an approved job safely with idempotency, retry bounds, and truthful error handling.
     * NEVER simulates success when platform credentials or HTTP transport fail.
     */
    suspend fun executePublishingJob(jobId: String): SocialPublishExecutionOutcome {
        val job = repository.getPublishingJobById(jobId)
            ?: throw IllegalArgumentException("Publishing job $jobId not found.")
        val nowMs = System.currentTimeMillis()
        val nowUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

        // 1. Idempotency protection: never double-publish if already committed
        val alreadyPublished = repository.getPublishedPostByIdempotencyKey(job.idempotencyKey)
        if (alreadyPublished != null) {
            val syncedJob = job.copy(
                status = "PUBLISHED",
                workflowStage = SocialPublishingWorkflowStage.PERFORMANCE_COLLECTION.name,
                updatedAtEpochMs = nowMs,
            )
            repository.upsertPublishingJob(syncedJob)
            return SocialPublishExecutionOutcome.Published(alreadyPublished, syncedJob)
        }

        // 2. Governance approval gate
        if (job.status == "PENDING_APPROVAL" || job.status == "CANCELLED") {
            val reason = "Blocked: explicit operator approval is required before publishing (${job.status})."
            repository.insertPublishingAttempt(
                PublishingAttemptEntity(
                    id = "att-${UUID.randomUUID().toString().take(8)}",
                    jobId = job.id,
                    correlationId = job.correlationId,
                    idempotencyKey = job.idempotencyKey,
                    attemptNumber = job.attemptCount + 1,
                    platform = job.platform,
                    outcome = "BLOCKED_UNAPPROVED",
                    errorMessage = reason,
                    attemptedAtUtc = nowUtc,
                    attemptedEpochMs = nowMs,
                ),
            )
            val blocked = job.copy(lastError = reason, updatedAtEpochMs = nowMs)
            repository.upsertPublishingJob(blocked)
            recordAudit(
                correlationId = job.correlationId,
                agentName = "Muse Compliance",
                toolId = "muse.social.governance",
                eventType = "PUBLISH_BLOCKED_UNAPPROVED",
                summary = "Blocked unapproved ${job.platform} job ${job.id}",
                detail = reason,
                approvalRequired = true,
                isApproved = false,
            )
            return SocialPublishExecutionOutcome.Blocked(reason, blocked)
        }

        // 3. Retry limit protection
        if (job.attemptCount >= job.maxRetries) {
            val reason = "Retry limit (${job.maxRetries}) reached for ${job.platform} job ${job.id}."
            val exhausted = job.copy(status = "FAILED", lastError = reason, updatedAtEpochMs = nowMs)
            repository.upsertPublishingJob(exhausted)
            return SocialPublishExecutionOutcome.Blocked(reason, exhausted)
        }

        val draft = repository.getContentDraftById(job.draftId)
            ?: return SocialPublishExecutionOutcome.Blocked("Draft ${job.draftId} missing", job)
        val account = repository.getSocialAccountsOnce().firstOrNull {
            it.id == job.accountId || it.platform.equals(job.platform, ignoreCase = true)
        } ?: return SocialPublishExecutionOutcome.Blocked("Platform account for ${job.platform} missing", job)
        val credRef = repository.getCredentialRefByPlatform(job.platform)
        val asset = draft.contentAssetId?.let { assetId ->
            null // asset URL retrieved below if needed
        }
        val mediaUrl = assetMediaUrlForDraft(draft)

        val attemptNum = job.attemptCount + 1
        val result = connectorRegistry.publishDraft(
            account = account,
            draft = draft,
            mediaPublicUrl = mediaUrl,
            credRef = credRef,
            vault = vault,
        )

        repository.insertPublishingAttempt(
            PublishingAttemptEntity(
                id = "att-${UUID.randomUUID().toString().take(8)}",
                jobId = job.id,
                correlationId = job.correlationId,
                idempotencyKey = job.idempotencyKey,
                attemptNumber = attemptNum,
                platform = job.platform,
                outcome = result.outcomeCode,
                httpStatusCode = result.httpStatusCode,
                remotePostId = result.remotePostId,
                remotePostUrl = result.remotePostUrl,
                errorMessage = if (result.isSuccess) null else result.detail,
                attemptedAtUtc = nowUtc,
                attemptedEpochMs = nowMs,
            ),
        )

        if (result.isSuccess && !result.remotePostId.isNullOrBlank()) {
            val post = PublishedPostEntity(
                id = "post-${UUID.randomUUID().toString().take(8)}",
                jobId = job.id,
                idempotencyKey = job.idempotencyKey,
                campaignId = job.campaignId,
                draftId = job.draftId,
                platform = job.platform,
                accountId = account.id,
                remotePostId = result.remotePostId,
                remotePostUrl = result.remotePostUrl.orEmpty(),
                captionSnapshot = "${draft.hookLine}\n${draft.caption}".trim(),
                publishedAtUtc = nowUtc,
                publishedEpochMs = nowMs,
                verificationNote = "HTTP ${result.httpStatusCode ?: 200} • ${result.detail}",
            )
            repository.insertPublishedPostIfAbsent(post)
            repository.upsertContentDraft(draft.copy(status = "PUBLISHED", updatedAtEpochMs = nowMs))
            val completedJob = job.copy(
                status = "PUBLISHED",
                workflowStage = SocialPublishingWorkflowStage.PERFORMANCE_COLLECTION.name,
                attemptCount = attemptNum,
                nextRetryEpochMs = null,
                lastError = null,
                updatedAtEpochMs = nowMs,
            )
            repository.upsertPublishingJob(completedJob)
            recordAudit(
                correlationId = job.correlationId,
                agentName = "Muse Distribution",
                toolId = "muse.publishing.engine",
                eventType = "PUBLISHED_TO_PLATFORM",
                summary = "Published to ${job.platform}: ${post.remotePostUrl}",
                detail = post.verificationNote,
                approvalRequired = true,
                isApproved = true,
            )
            return SocialPublishExecutionOutcome.Published(post, completedJob)
        } else {
            val isUnconnected = result.outcomeCode == "BLOCKED_UNCONNECTED"
            val nextStatus = if (isUnconnected) "BLOCKED_UNCONNECTED" else "FAILED"
            val backoffMs = (15_000L shl (attemptNum - 1)).coerceAtMost(300_000L)
            val failedJob = job.copy(
                status = nextStatus,
                attemptCount = attemptNum,
                nextRetryEpochMs = if (attemptNum < job.maxRetries) nowMs + backoffMs else null,
                lastError = result.detail,
                updatedAtEpochMs = nowMs,
            )
            repository.upsertPublishingJob(failedJob)
            recordAudit(
                correlationId = job.correlationId,
                agentName = "Muse Distribution",
                toolId = "muse.publishing.engine",
                eventType = "PUBLISH_ATTEMPT_FAILED",
                summary = "${job.platform} attempt #$attemptNum failed ($nextStatus)",
                detail = result.detail,
                approvalRequired = true,
                isApproved = true,
            )
            return SocialPublishExecutionOutcome.FailedRetryable(result.detail, failedJob)
        }
    }

    private suspend fun assetMediaUrlForDraft(draft: ContentDraftEntity): String? {
        val assetId = draft.contentAssetId ?: return null
        return MuseCampaignManager.defaultAssetsSeed().firstOrNull { it.id == assetId }?.mediaUrlOrPath
            ?.takeIf { it.startsWith("https://") }
    }

    suspend fun connectAndVerifyPlatformCredential(
        platform: SocialPlatform,
        accountIdentifier: String,
        handle: String,
        secretToken: String,
    ): ConnectorAuthCheckResult {
        val cleanId = accountIdentifier.trim()
        val cleanHandle = handle.trim().ifBlank { platform.displayName }
        val existingAccounts = repository.getSocialAccountsOnce()
        val existing = existingAccounts.firstOrNull { it.platform == platform.code }
            ?: MuseCampaignManager.defaultAccountsSeed().first { it.platform == platform.code }

        val credRef: PlatformCredentialReferenceEntity = vault.storeSecret(
            platform = platform.code,
            accountId = existing.id,
            handle = cleanHandle,
            secretToken = secretToken,
            grantedScopesCsv = platform.requiredScopes,
            authMode = platform.authModeLabel,
        )
        repository.upsertCredentialRef(credRef)

        val updatedAccount = existing.copy(
            handle = cleanHandle,
            accountIdentifier = cleanId,
            credentialRefId = credRef.id,
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        val authResult = connectorRegistry.verifyAccount(updatedAccount, credRef, vault)
        val finalAccount = updatedAccount.copy(
            handle = authResult.verifiedHandle ?: cleanHandle,
            connectionStatus = authResult.status,
            lastVerifiedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        repository.upsertSocialAccount(finalAccount)
        recordAudit(
            correlationId = "corr-auth-${platform.code.lowercase()}",
            agentName = "Muse Compliance",
            toolId = "muse.social.governance",
            eventType = "PLATFORM_CREDENTIAL_VERIFIED",
            summary = "${platform.displayName} status -> ${authResult.status}",
            detail = authResult.detail,
            approvalRequired = true,
            isApproved = true,
        )
        return authResult
    }

    suspend fun revokePlatformCredential(platform: SocialPlatform): SocialAccountEntity? {
        val existingRef = repository.getCredentialRefByPlatform(platform.code)
        if (existingRef != null) {
            val revokedRef = vault.revokeSecret(existingRef)
            repository.upsertCredentialRef(revokedRef)
        }
        val acct = repository.getSocialAccountsOnce().firstOrNull { it.platform == platform.code }
        val updated = acct?.copy(
            connectionStatus = "REVOKED",
            updatedAtEpochMs = System.currentTimeMillis(),
        )
        if (updated != null) {
            repository.upsertSocialAccount(updated)
        }
        recordAudit(
            correlationId = "corr-revoke-${platform.code.lowercase()}",
            agentName = "Muse Compliance",
            toolId = "muse.social.governance",
            eventType = "PLATFORM_CREDENTIAL_REVOKED",
            summary = "Revoked ${platform.displayName} credential in Keystore Vault",
            detail = "Token blob deleted and status locked to REVOKED.",
            approvalRequired = false,
            isApproved = true,
        )
        return updated
    }

    suspend fun recordEngagementSnapshot(
        campaignId: String,
        publishedPostId: String?,
        platform: SocialPlatform,
        isPaidTraffic: Boolean,
        views: Long,
        watchTimeSeconds: Long,
        shares: Long,
        saves: Long,
        comments: Long,
        likes: Long,
        clicks: Long,
        sourceLabel: String = "OPERATOR_RECORDED",
    ): EngagementSnapshotEntity {
        val nowMs = System.currentTimeMillis()
        val snap = EngagementSnapshotEntity(
            id = "eng-${UUID.randomUUID().toString().take(8)}",
            publishedPostId = publishedPostId,
            campaignId = campaignId,
            platform = platform.code,
            trafficType = if (isPaidTraffic) "PAID" else "ORGANIC",
            views = views.coerceAtLeast(0L),
            watchTimeSeconds = watchTimeSeconds.coerceAtLeast(0L),
            shares = shares.coerceAtLeast(0L),
            saves = saves.coerceAtLeast(0L),
            comments = comments.coerceAtLeast(0L),
            likes = likes.coerceAtLeast(0L),
            clicks = clicks.coerceAtLeast(0L),
            sourceLabel = sourceLabel,
            capturedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
            capturedEpochMs = nowMs,
        )
        repository.upsertEngagementSnapshot(snap)
        repository.upsertAudienceSnapshot(
            AudienceSnapshotEntity(
                id = "aud-${UUID.randomUUID().toString().take(8)}",
                platform = platform.code,
                followersTotal = (shares + saves).coerceAtLeast(0L),
                followerDelta = (shares / 10L).coerceAtLeast(0L),
                viewsTotal = views.coerceAtLeast(0L),
                watchTimeHours = watchTimeSeconds / 3600.0,
                engagementRatePercent = if (views > 0) ((shares + saves + comments + likes) * 100.0) / views else 0.0,
                topRegion = "US / Global",
                capturedAtUtc = snap.capturedAtUtc,
                capturedEpochMs = nowMs,
            ),
        )
        recordAudit(
            correlationId = "corr-eng-${snap.id}",
            agentName = "Muse Engagement",
            toolId = "muse.audience.intelligence",
            eventType = "ENGAGEMENT_SNAPSHOT_RECORDED",
            summary = "Logged ${snap.trafficType} metrics for ${platform.displayName}: ${snap.views} views",
            detail = "Shares=${snap.shares}, Saves=${snap.saves}, Watch=${snap.watchTimeSeconds}s ($sourceLabel)",
            approvalRequired = false,
            isApproved = true,
        )
        return snap
    }

    /**
     * Records campaign-linked revenue & conversion attribution.
     * Enforces Section 4 governance rule: ZERO ad spending without explicit campaign.adSpendApproved == true.
     */
    suspend fun recordRevenueAttribution(
        campaignId: String,
        publishedPostId: String?,
        platform: SocialPlatform,
        trafficSource: String,
        conversionCount: Long,
        grossRevenueUsd: Double,
        adSpendUsd: Double,
        attributionNote: String,
        isConversionVerified: Boolean,
    ): Result<RevenueAttributionEntity> {
        val campaign = repository.getCampaignsOnce().firstOrNull { it.id == campaignId }
            ?: return Result.failure(IllegalArgumentException("Campaign $campaignId not found."))
        if (adSpendUsd > 0.0 && !campaign.adSpendApproved) {
            val msg = "Blocked: adSpendUsd ($adSpendUsd) requires explicit operator ad-spend authorization on campaign '${campaign.name}'."
            recordAudit(
                correlationId = "corr-spend-blk-$campaignId",
                agentName = "Muse Compliance",
                toolId = "muse.social.governance",
                eventType = "AD_SPEND_BLOCKED",
                summary = "Blocked unauthorized ad spend on ${campaign.name}",
                detail = msg,
                approvalRequired = true,
                isApproved = false,
            )
            return Result.failure(IllegalStateException(msg))
        }
        val nowMs = System.currentTimeMillis()
        val entry = RevenueAttributionEntity(
            id = "rev-${UUID.randomUUID().toString().take(8)}",
            campaignId = campaignId,
            publishedPostId = publishedPostId,
            platform = platform.code,
            trafficSource = trafficSource.uppercase().ifBlank { "ORGANIC" },
            conversionCount = conversionCount.coerceAtLeast(0L),
            grossRevenueUsd = grossRevenueUsd.coerceAtLeast(0.0),
            adSpendUsd = adSpendUsd.coerceAtLeast(0.0),
            attributionNote = attributionNote.trim(),
            isConversionVerified = isConversionVerified,
            recordedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
            recordedEpochMs = nowMs,
        )
        repository.upsertRevenueAttribution(entry)
        recordAudit(
            correlationId = "corr-rev-${entry.id}",
            agentName = "Muse Revenue Intelligence",
            toolId = "muse.revenue.attribution",
            eventType = "REVENUE_ATTRIBUTION_LOGGED",
            summary = "Attributed $${"%.2f".format(entry.grossRevenueUsd)} (${entry.conversionCount} conv) to ${campaign.name}",
            detail = "Source=${entry.trafficSource} • Spend=$${"%.2f".format(entry.adSpendUsd)} • Verified=$isConversionVerified",
            approvalRequired = adSpendUsd > 0.0,
            isApproved = adSpendUsd <= 0.0 || campaign.adSpendApproved,
        )
        return Result.success(entry)
    }

    suspend fun approveCampaignAdSpend(
        campaignId: String,
        budgetLimitUsd: Double,
        approverName: String = "Leonard Garcia",
    ): Result<CampaignEntity> {
        val campaign = repository.getCampaignsOnce().firstOrNull { it.id == campaignId }
            ?: return Result.failure(IllegalArgumentException("Campaign $campaignId not found."))
        val updated = campaign.copy(
            adSpendApproved = true,
            budgetLimitUsd = budgetLimitUsd.coerceAtLeast(0.0),
        )
        repository.upsertCampaign(updated)
        val nowMs = System.currentTimeMillis()
        repository.insertApprovalRecord(
            ApprovalRecordEntity(
                id = "appr-spend-${UUID.randomUUID().toString().take(8)}",
                correlationId = "corr-spend-$campaignId",
                targetType = "AD_SPEND",
                targetId = campaignId,
                actionSummary = "Approve ad spend cap $${"%.2f".format(budgetLimitUsd)} on ${campaign.name}",
                approverName = approverName,
                decision = "APPROVED",
                note = "Operator authorized bounded campaign ad spend.",
                decidedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                decidedEpochMs = nowMs,
            ),
        )
        recordAudit(
            correlationId = "corr-spend-$campaignId",
            agentName = "Muse Compliance",
            toolId = "muse.social.governance",
            eventType = "AD_SPEND_APPROVED",
            summary = "$approverName approved $${"%.2f".format(budgetLimitUsd)} spend limit on ${campaign.name}",
            detail = "Explicit operator sign-off recorded.",
            approvalRequired = true,
            isApproved = true,
        )
        return Result.success(updated)
    }

    suspend fun recordAudit(
        correlationId: String,
        agentName: String,
        toolId: String,
        eventType: String,
        summary: String,
        detail: String,
        approvalRequired: Boolean,
        isApproved: Boolean,
    ) {
        repository.insertSocialAuditEvent(
            SocialAuditEventEntity(
                id = "saud-${UUID.randomUUID().toString().take(8)}",
                correlationId = correlationId,
                agentName = agentName,
                toolId = toolId,
                eventType = eventType,
                summary = summary,
                detail = detail,
                approvalRequired = approvalRequired,
                isApproved = isApproved,
                timestampUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
                createdAtEpochMs = System.currentTimeMillis(),
            ),
        )
    }

    companion object {
        fun computeEngagementSplit(snapshots: List<EngagementSnapshotEntity>): EngagementSplitSummary {
            val organic = snapshots.filter { it.trafficType.equals("ORGANIC", ignoreCase = true) }
            val paid = snapshots.filter { it.trafficType.equals("PAID", ignoreCase = true) }
            return EngagementSplitSummary(
                organicViews = organic.sumOf { it.views },
                organicShares = organic.sumOf { it.shares },
                organicSaves = organic.sumOf { it.saves },
                organicComments = organic.sumOf { it.comments },
                organicWatchHours = organic.sumOf { it.watchTimeSeconds } / 3600.0,
                paidViews = paid.sumOf { it.views },
                paidShares = paid.sumOf { it.shares },
                paidClicks = paid.sumOf { it.clicks },
                paidWatchHours = paid.sumOf { it.watchTimeSeconds } / 3600.0,
            )
        }

        fun computeRevenueSummary(entries: List<RevenueAttributionEntity>): RevenueAttributionSummary {
            val verified = entries.filter { it.isConversionVerified }
            return RevenueAttributionSummary(
                totalVerifiedConversions = verified.sumOf { it.conversionCount },
                totalGrossRevenueUsd = verified.sumOf { it.grossRevenueUsd },
                totalApprovedAdSpendUsd = entries.sumOf { it.adSpendUsd },
                organicRevenueUsd = verified.filter { !it.trafficSource.equals("PAID", ignoreCase = true) }.sumOf { it.grossRevenueUsd },
                paidRevenueUsd = verified.filter { it.trafficSource.equals("PAID", ignoreCase = true) }.sumOf { it.grossRevenueUsd },
            )
        }
    }
}
