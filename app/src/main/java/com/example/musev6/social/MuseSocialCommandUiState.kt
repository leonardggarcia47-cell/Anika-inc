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

enum class SocialCommandTab(val label: String) {
    POST_STUDIO("Post Studio & Promo"),
    CALENDAR_QUEUE("Calendar & Queue"),
    PLATFORMS_VAULT("6 Platforms & Vault"),
    VIDEO_AUDIENCE_REVENUE("Video, Analytics & Revenue"),
    GOVERNANCE_AUDIT("10 Agents & Audit"),
}

data class MuseSocialCommandCenterUiState(
    val activeTab: SocialCommandTab = SocialCommandTab.POST_STUDIO,
    val selectedBrand: BrandCampaignTemplate = BrandCampaignTemplate.LEONARD_GARCIA,
    val selectedAssetId: String = "asset_feazer_burn",
    val topicPromptInput: String = "Launch 432 Hz studio reel & lossless WAV release with direct fan discovery CTA",
    val selectedTargetPlatforms: Set<SocialPlatform> = setOf(
        SocialPlatform.FACEBOOK,
        SocialPlatform.INSTAGRAM,
        SocialPlatform.TIKTOK,
        SocialPlatform.YOUTUBE,
        SocialPlatform.TELEGRAM,
        SocialPlatform.THREADS,
    ),
    val customPostTitle: String = "",
    val customHookLine: String = "",
    val customCaption: String = "",
    val customHashtags: String = "",
    val customCallToAction: String = "",
    val isGeneratingContent: Boolean = false,
    val isPublishingOrVerifying: Boolean = false,
    val lastBannerMessage: String? = null,
    val lastErrorMessage: String? = null,
    val accounts: List<SocialAccountEntity> = MuseCampaignManager.defaultAccountsSeed(),
    val assets: List<ContentAssetEntity> = MuseCampaignManager.defaultAssetsSeed(),
    val campaigns: List<CampaignEntity> = MuseCampaignManager.defaultCampaignTemplatesSeed(),
    val drafts: List<ContentDraftEntity> = emptyList(),
    val publishingJobs: List<PublishingJobEntity> = emptyList(),
    val publishingAttempts: List<PublishingAttemptEntity> = emptyList(),
    val approvals: List<ApprovalRecordEntity> = emptyList(),
    val publishedPosts: List<PublishedPostEntity> = emptyList(),
    val engagementSnapshots: List<EngagementSnapshotEntity> = emptyList(),
    val audienceSnapshots: List<AudienceSnapshotEntity> = emptyList(),
    val revenueAttributions: List<RevenueAttributionEntity> = emptyList(),
    val credentialRefs: List<PlatformCredentialReferenceEntity> = emptyList(),
    val auditEvents: List<SocialAuditEventEntity> = emptyList(),
) {
    val selectedCampaign: CampaignEntity
        get() = campaigns.firstOrNull { it.brandTemplate == selectedBrand.code }
            ?: campaigns.firstOrNull()
            ?: MuseCampaignManager.defaultCampaignTemplatesSeed().first()

    val selectedAsset: ContentAssetEntity?
        get() = assets.firstOrNull { it.id == selectedAssetId } ?: assets.firstOrNull()

    val videoDistributionSpecs: List<VideoDistributionSpec>
        get() {
            val asset = selectedAsset ?: return emptyList()
            return SocialPlatform.entries.map { plat ->
                MuseVideoDistribution.adaptSpecForPlatform(
                    assetId = asset.id,
                    assetTitle = asset.title,
                    songTitle = asset.songTitle,
                    mediaUrl = asset.mediaUrlOrPath,
                    durationSec = asset.durationSec,
                    platform = plat,
                )
            }
        }

    val engagementSplit: EngagementSplitSummary
        get() = MuseSocialCommandEngine.computeEngagementSplit(engagementSnapshots)

    val revenueSummary: RevenueAttributionSummary
        get() = MuseSocialCommandEngine.computeRevenueSummary(revenueAttributions)

    val connectedPlatformCount: Int
        get() = accounts.count { it.connectionStatus.equals("CONNECTED", ignoreCase = true) }

    val pendingApprovalCount: Int
        get() = publishingJobs.count { it.status == "PENDING_APPROVAL" }

    val duplicateDraftCount: Int
        get() = drafts.count { it.isDuplicateFlagged }
}
