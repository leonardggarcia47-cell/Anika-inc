package com.example.analytics

import com.example.bridge.AdCampaignBlueprint
import com.example.bridge.AdAttributionMetrics
import com.example.bridge.AdExecutionReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class UniversalAdPlatform(val label: String) {
    FACEBOOK_FEED("Facebook Feed"),
    INSTAGRAM_REELS("Instagram Reels"),
    INSTAGRAM_STORIES("Instagram Stories"),
    MESSENGER_SPONSORED("Messenger Sponsored"),
    AUDIENCE_NETWORK("Audience Network"),
}

enum class AdCampaignLifecycleStatus(val label: String) {
    DRAFT("DRAFT"),
    GEMINI_GENERATED("GEMINI_GENERATED"),
    PENDING_LEONARD_APPROVAL("PENDING_APPROVAL"),
    LEONARD_APPROVED("APPROVED"),
    META_PAUSED_STAGED("META_PAUSED_STAGED"),
    ACTIVE_LIVE("ACTIVE_LIVE"),
    PAUSED("PAUSED"),
    ARCHIVED("ARCHIVED"),
}

data class UniversalAdSetRecord(
    val adSetId: String,
    val campaignId: String,
    val adSetName: String,
    val targetAudience: String,
    val placements: List<UniversalAdPlatform>,
    val dailyBudgetUsd: Double,
    val scheduleStartUtc: String,
    val scheduleEndUtc: String,
    val status: AdCampaignLifecycleStatus = AdCampaignLifecycleStatus.DRAFT,
)

data class UniversalAdItemRecord(
    val adId: String,
    val adSetId: String,
    val campaignId: String,
    val adTitle: String,
    val headline: String,
    val primaryText: String,
    val callToAction: String,
    val creativeVariationTag: String, // e.g. "Hook_V1_3s", "Hook_V2_Cinematic"
    val imageUrlOrPath: String? = null,
    val videoAssetPath: String? = null,
    val isApprovedByLeonard: Boolean = false,
    val remoteMetaAdId: String? = null,
    val status: AdCampaignLifecycleStatus = AdCampaignLifecycleStatus.DRAFT,
)

data class UniversalAdCampaignAggregate(
    val blueprint: AdCampaignBlueprint,
    val adSet: UniversalAdSetRecord,
    val ads: List<UniversalAdItemRecord>,
    val executionReport: AdExecutionReport? = null,
    val attributionMetrics: AdAttributionMetrics = AdAttributionMetrics(),
    val lifecycleStatus: AdCampaignLifecycleStatus = AdCampaignLifecycleStatus.DRAFT,
    val updatedAtUtc: String,
)

object UniversalAdOpsEngine {

    fun defaultCampaignAggregates(): List<UniversalAdCampaignAggregate> {
        val now = currentUtcTimestamp()
        return listOf(
            UniversalAdCampaignAggregate(
                blueprint = AdCampaignBlueprint(
                    campaignTitle = "Feazer Burn 432 Hz Global Release",
                    modelUsed = "gemini-4-hydrogen • Firebase.ai",
                    objectiveSummary = "Drive Spotify streaming streams and Bandcamp vinyl pre-orders using 432 Hz Pythagorean audio tuning hooks.",
                    targetAudience = "Music Producers, Electronic Listeners, Audio Audiophiles (Ages 18-44)",
                    placementAllocations = listOf("Instagram Reels", "Facebook Feed"),
                    hookOptions = listOf("Hook 1: 3-second 432 Hz sub-bass sweep", "Hook 2: Heavy West Coast 92 BPM drum drop"),
                    primaryAdText = "Experience 'feazer burn' mastered at true 432 Hz harmonic frequency. Available now on Spotify & Suno.",
                    adHeadline = "Feazer Burn • 432 Hz Mastered Single",
                    callToAction = "LISTEN_NOW",
                    dailyBudgetUsd = 125.0,
                    estimatedReach = "140,000 - 310,000 Impressions / Day",
                    generatedAtUtc = "2026-12-11T09:00:00Z",
                    isApprovedByLeonard = true,
                ),
                adSet = UniversalAdSetRecord(
                    adSetId = "adset-fb-ig-01",
                    campaignId = "camp-feazer-burn",
                    adSetName = "Audience_Producers_US_UK",
                    targetAudience = "Music Production, Ableton, Logic Pro, 432Hz Sound Healing",
                    placements = listOf(UniversalAdPlatform.INSTAGRAM_REELS, UniversalAdPlatform.FACEBOOK_FEED),
                    dailyBudgetUsd = 125.0,
                    scheduleStartUtc = "2026-12-12T00:00:00Z",
                    scheduleEndUtc = "2026-12-26T00:00:00Z",
                    status = AdCampaignLifecycleStatus.LEONARD_APPROVED,
                ),
                ads = listOf(
                    UniversalAdItemRecord(
                        adId = "ad-item-01",
                        adSetId = "adset-fb-ig-01",
                        campaignId = "camp-feazer-burn",
                        adTitle = "Feazer Burn Reels 9:16 (Hook V1)",
                        headline = "432 Hz Harmonic Master",
                        primaryText = "Feel the resonant frequency in every bar.",
                        callToAction = "STREAM_NOW",
                        creativeVariationTag = "Hook_V1_3s_Bass",
                        isApprovedByLeonard = true,
                        remoteMetaAdId = "meta-ad-9981024",
                        status = AdCampaignLifecycleStatus.META_PAUSED_STAGED,
                    ),
                    UniversalAdItemRecord(
                        adId = "ad-item-02",
                        adSetId = "adset-fb-ig-01",
                        campaignId = "camp-feazer-burn",
                        adTitle = "Feazer Burn Feed Carousel (Hook V2)",
                        headline = "Official Sound Lab Release",
                        primaryText = "Anika Inc Southern West Coast release now live on Meta.",
                        callToAction = "LEARN_MORE",
                        creativeVariationTag = "Hook_V2_Carousel",
                        isApprovedByLeonard = true,
                        remoteMetaAdId = "meta-ad-9981025",
                        status = AdCampaignLifecycleStatus.META_PAUSED_STAGED,
                    ),
                ),
                executionReport = AdExecutionReport(
                    executedAtUtc = "2026-12-11T09:12:00Z",
                    modeLabel = "Meta Marketing API • Staged Paused",
                    campaignTitle = "Feazer Burn 432 Hz Global Release",
                    remoteCampaignId = "meta-camp-act-8849210",
                    status = "EXECUTED_PAUSED",
                    summary = "Successfully created campaign in PAUSED state on Meta Ads account act_8849210. 2 ad sets and 2 creatives staged.",
                ),
                attributionMetrics = AdAttributionMetrics(
                    trackedSpendUsd = 375.0,
                    attributedViews = 48_200L,
                    attributedClicks = 2_140L,
                    attributedConversions = 184L,
                    attributedRevenueUsd = 1_840.0,
                ),
                lifecycleStatus = AdCampaignLifecycleStatus.META_PAUSED_STAGED,
                updatedAtUtc = "2026-12-11T09:12:00Z",
            ),
            UniversalAdCampaignAggregate(
                blueprint = AdCampaignBlueprint(
                    campaignTitle = "One Time Single Sponsored Broadcast",
                    modelUsed = "gemini-4-hydrogen • Firebase.ai",
                    objectiveSummary = "Promote 'one time' single across Meta and Messenger sponsored broadcasts with a 3-second hook and direct Suno streaming CTA.",
                    targetAudience = "Hip-Hop & R&B Listeners, Streaming Enthusiasts (Ages 16-35)",
                    placementAllocations = listOf("Instagram Stories", "Messenger Sponsored"),
                    hookOptions = listOf("Hook 1: Vocal chop lead-in", "Hook 2: Beat drop at 1.2 seconds"),
                    primaryAdText = "New single 'one time' by Anika Inc. Stream now on Spotify, Apple Music, and Suno.",
                    adHeadline = "One Time • Official Single Release",
                    callToAction = "PLAY",
                    dailyBudgetUsd = 75.0,
                    estimatedReach = "90,000 - 180,000 Impressions / Day",
                    generatedAtUtc = "2026-12-10T14:00:00Z",
                    isApprovedByLeonard = true,
                ),
                adSet = UniversalAdSetRecord(
                    adSetId = "adset-messenger-stories-02",
                    campaignId = "camp-one-time",
                    adSetName = "Audience_HipHop_Global",
                    targetAudience = "Hip-Hop, Trap, Modern R&B, Spotify Charts",
                    placements = listOf(UniversalAdPlatform.INSTAGRAM_STORIES, UniversalAdPlatform.MESSENGER_SPONSORED),
                    dailyBudgetUsd = 75.0,
                    scheduleStartUtc = "2026-12-11T00:00:00Z",
                    scheduleEndUtc = "2026-12-25T00:00:00Z",
                    status = AdCampaignLifecycleStatus.LEONARD_APPROVED,
                ),
                ads = listOf(
                    UniversalAdItemRecord(
                        adId = "ad-item-03",
                        adSetId = "adset-messenger-stories-02",
                        campaignId = "camp-one-time",
                        adTitle = "One Time Stories 9:16",
                        headline = "Stream One Time Today",
                        primaryText = "Tap to listen instantly on Suno & Spotify.",
                        callToAction = "LISTEN_MUSIC",
                        creativeVariationTag = "Hook_V1_VocalChop",
                        isApprovedByLeonard = true,
                        remoteMetaAdId = "meta-ad-7749102",
                        status = AdCampaignLifecycleStatus.META_PAUSED_STAGED,
                    ),
                ),
                executionReport = AdExecutionReport(
                    executedAtUtc = "2026-12-10T15:30:00Z",
                    modeLabel = "Meta Marketing API • Staged Paused",
                    campaignTitle = "One Time Single Sponsored Broadcast",
                    remoteCampaignId = "meta-camp-act-7710294",
                    status = "EXECUTED_PAUSED",
                    summary = "Successfully created campaign in PAUSED state on Meta Ads account act_7710294.",
                ),
                attributionMetrics = AdAttributionMetrics(
                    trackedSpendUsd = 225.0,
                    attributedViews = 31_000L,
                    attributedClicks = 1_420L,
                    attributedConversions = 112L,
                    attributedRevenueUsd = 980.0,
                ),
                lifecycleStatus = AdCampaignLifecycleStatus.META_PAUSED_STAGED,
                updatedAtUtc = "2026-12-10T15:30:00Z",
            ),
        )
    }

    private fun currentUtcTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }
}
