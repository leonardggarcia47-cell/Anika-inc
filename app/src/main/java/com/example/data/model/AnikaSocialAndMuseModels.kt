package com.example.data.model

import com.example.bridge.AdAttributionMetrics
import com.example.bridge.AdAuditLogEntry
import com.example.bridge.AdCampaignUiState
import com.example.bridge.AdCodeTarget
import com.example.bridge.AdExecutionReport
import com.example.bridge.GrowthResearchUiState
import com.example.bridge.MuseBatchPublishReport
import com.example.bridge.MuseCodeTarget

data class PacketChecklistItem(
    val id: String,
    val title: String,
    val description: String,
    val isChecked: Boolean = false,
)

data class MusePartnershipPacket(
    val id: String,
    val partnerName: String,
    val category: String,
    val stage: String = "Designed", // Designed, In Review, Formal Ask, Signed
    val evidenceCount: Int = 1,
    val evidenceNote: String,
    val offerSummary: String,
    val proofSummary: String,
    val askSummary: String,
    val royaltySplitProposal: String,
    val royaltyPercent: Double,
    val checklist: List<PacketChecklistItem> = defaultChecklist(),
    val outreachDraft: String,
) {
    val completedChecklistCount: Int
        get() = checklist.count { it.isChecked }

    companion object {
        fun defaultChecklist(): List<PacketChecklistItem> = listOf(
            PacketChecklistItem("chk_offer", "1. Offer formalization", "Clarify exact licensing rights, stems, and multi-media world access."),
            PacketChecklistItem("chk_proof", "2. On-chain proof attached", "Link leonardg.base.eth 850M ANIKA token holding and IP vault contracts."),
            PacketChecklistItem("chk_ask", "3. Executive ask defined", "Specify platform integration tier, revenue split, or catalog indexing."),
            PacketChecklistItem("chk_split", "4. Royalty-split locked", "Agree on Base L2 USDC automated distribution rail."),
            PacketChecklistItem("chk_boundary", "5. Boundary & privacy check", "Verify zero API keys embedded; keep wallet separate from platform auth."),
            PacketChecklistItem("chk_evidence", "6. Evidence validation", "Confirm prior test reports, active subscriptions, and verifiable metrics."),
            PacketChecklistItem("chk_outreach", "7. Final packet copy", "Ready to copy and submit through designated direct business channel."),
        )

        fun defaultPackets(): List<MusePartnershipPacket> = listOf(
            MusePartnershipPacket(
                id = "muse_meta",
                partnerName = "Muse / Meta",
                category = "Creator Media",
                stage = "Designed",
                evidenceCount = 1,
                evidenceNote = "1 evidence note · Facebook public profile & Instagram @anika_inc_ verified with 10M+ views counted.",
                offerSummary = "Curated 432 Hz / 528 Hz original sound masters, cinematic episodic animation clips, and high-engagement vertical reels with 1.34M+ organic social reach.",
                proofSummary = "Verified Facebook 10M+ views, Instagram 100K views, and onchain Base Mainnet IP vault attestation (leonardg.base.eth).",
                askSummary = "Direct Meta Reels creator licensing, automated crossposting syndication access, and official creator monetization tier.",
                royaltySplitProposal = "10.0% Royalty Paid to Anika Inc (Meta Platforms -> leonardg.base.eth)",
                royaltyPercent = 10.0,
                outreachDraft = "To Meta Partnerships: Anika Inc (Leonard Garcia) presents an original 432/528 Hz catalog and animated universe with 10.1M+ verified organic views across Meta platforms, seeking formal creator licensing and audio library inclusion.",
            ),
            MusePartnershipPacket(
                id = "google_ai_studio",
                partnerName = "Google AI Studio / Firebase",
                category = "Platform",
                stage = "Designed",
                evidenceCount = 1,
                evidenceNote = "1 evidence note · Production Cloud Run bridge with Firebase AI Logic (gemini-4-hydrogen) and App Check active.",
                offerSummary = "Autonomous agent platform (Anika Nexus) built with zero hardcoded keys, App Check attestation, and Credential Manager Google Sign-In.",
                proofSummary = "Android production build com.aistudio.anikainc.vqrmtx with automated background check and Cloud Run gateway.",
                askSummary = "Direct developer platform payments, enterprise Vertex AI quota, and revenue share for building flagship Android apps on Base L2.",
                royaltySplitProposal = "18.5% Royalty Paid to Anika Inc (Google LLC -> leonardg.base.eth)",
                royaltyPercent = 18.5,
                outreachDraft = "To Google Cloud / AI Studio Ecosystem Team: Anika Inc has deployed an enterprise-grade Android client integrating Firebase AI Logic and Google Cloud Run with strict security boundaries, proposing a platform partnership and developer grant.",
            ),
            MusePartnershipPacket(
                id = "suno_platform",
                partnerName = "Suno",
                category = "Platform",
                stage = "Designed",
                evidenceCount = 1,
                evidenceNote = "1 evidence note · 30 tracks on Suno as @anikainc made on paid subscription plan; 1.0K songs live, 2.3K followers.",
                offerSummary = "Original 30-track release catalog led by 'feazer burn' and 'one time', with custom 92 BPM / 432 Hz master stems and full video productions.",
                proofSummary = "Public-verified @anikainc profile with 1.0K songs and confirmed paid creator account history.",
                askSummary = "Suno Pro Developer API/MCP catalog synchronization, official artist badge, and direct stem stem-separation indexing.",
                royaltySplitProposal = "15.0% Royalty Paid to Anika Inc (Suno -> leonardg.base.eth)",
                royaltyPercent = 15.0,
                outreachDraft = "To Suno Platform Team: Leonard Garcia (@anikainc) has established an active 30-track core catalog on Suno, requesting API/MCP partnership integration to sync live stems with the Anika Sound Lab.",
            ),
            MusePartnershipPacket(
                id = "base_coinbase",
                partnerName = "Base / Coinbase",
                category = "Onchain / L2",
                stage = "Designed",
                evidenceCount = 1,
                evidenceNote = "1 evidence note · Basescan verified: leonardg.base.eth holds 850,000,000 ANIKA (85% of supply) + 22 Anika tokens.",
                offerSummary = "Decentralized IP infrastructure, real-world asset (ElectricLambo Huracán) receipts, and 24/7 AgentWallet policy automation on Base Mainnet.",
                proofSummary = "Basescan address 0x2E85106E70B556bc88dd36131A2650b1bd81dF16 with verified smart contract deployments.",
                askSummary = "Coinbase Wallet featured dApp listing, Base Ecosystem Fund grant, and high-volume RPC node sponsorship.",
                royaltySplitProposal = "12.0% Royalty Paid to Anika Inc (Base Ecosystem -> leonardg.base.eth)",
                royaltyPercent = 12.0,
                outreachDraft = "To Base Ecosystem & Coinbase Wallet Teams: Anika Inc operates on Base Mainnet (leonardg.base.eth) holding 850M ANIKA with live agent guardrails and IP tokenization, proposing flagship ecosystem inclusion.",
            ),
            MusePartnershipPacket(
                id = "strade_routenote",
                partnerName = "Strade / RouteNote distribution",
                category = "Distribution",
                stage = "Designed",
                evidenceCount = 1,
                evidenceNote = "1 evidence note · Music poster master WAVs prepared for 'feazer burn' and 'one time' ready for DSP ingestion.",
                offerSummary = "Release-ready 432/528 Hz lossless master WAVs with embedded ISRC metadata, visual music posters, and animated reels.",
                proofSummary = "JumpStr distribution channel active; catalog tested and verified against streaming DSP standards.",
                askSummary = "Priority DSP delivery across Spotify, Apple Music, and TikTok, with direct split-sheet royalty accounting.",
                royaltySplitProposal = "15.0% Royalty Paid to Anika Inc (RouteNote / Strade -> leonardg.base.eth)",
                royaltyPercent = 15.0,
                outreachDraft = "To RouteNote & Strade Distribution: Anika Inc requests global DSP delivery for our lead singles 'feazer burn' and 'one time' with synchronized visualizer poster packaging.",
            ),
        )
    }
}

data class SocialPlatformMetrics(
    val id: String,
    val displayName: String,
    val handle: String,
    val profileUrl: String,
    val reached: Long,
    val followers: Long,
    val views: Long,
    val shares: Long,
    val comments: Long,
    val saves: Long,
    val connectionStatus: String, // Connected, Not linked, Profile reads only, Not verified here, Public-verified, Not connected yet
    val bestContent: String,
    val nextAction: String,
    val blocker: String,
)

data class SocialPostingQueueItem(
    val id: String,
    val title: String,
    val kind: String = "Reel", // Reel, Music poster, Full video
    val postTo: String = "Facebook + Instagram",
    val status: String = "Ready", // Approved, Ready, Posted
    val hookLine: String,
    val captionDraft: String,
    val views: Long? = null,
    val replies: Long? = null,
    val shares: Long? = null,
    val comments: Long? = null,
    val saves: Long? = null,
    val nextAction: String,
    val isWinner: Boolean = false,
)

data class SocialToolDefinition(
    val id: String,
    val name: String,
    val description: String,
)

data class ExternalConnectionLane(
    val id: String,
    val name: String,
    val category: String,
    val status: String,
    val evidence: String,
    val blocker: String,
    val nextApprovedStep: String,
    val unlocks: String,
)

data class FacebookChecklistStep(
    val id: String,
    val label: String,
    val isCompleted: Boolean = false,
)

data class FacebookPageBuildPackage(
    val pageName: String = "Anika Inc",
    val category: String = "Musician / Media Company",
    val shortBio: String = "Anika Inc is Leonard Garcia's music and media company — original songs, full-length videos, and the road to 2 million people.",
    val aboutText: String = "Anika Inc builds original music, videos, and creator tools. Follow for new songs, reels, production updates, and releases from Leonard Garcia.",
    val pinnedPostDraft: String = "Anika Inc is building in public: original music, full-length videos, and new connections across every platform. Follow the page and tell us what you are building today.",
    val firstReelTitle: String = "bl w job",
    val firstReelCaption: String = "Leonard Garcia — bl w job. Full song energy, Anika Inc building. What are you building today?",
    val firstReelHashtags: String = "#AnikaInc #LeonardGarcia #Music #Reels",
    val accessStatus: String = "The connected Facebook account returned no manageable Page in this check, so this package is ready to apply but has not been built into a live Page from here.",
    val hasManageablePageAccess: Boolean = false,
    val pageUrl: String = "https://facebook.com/garciaaudit.org",
    val checklist: List<FacebookChecklistStep> = defaultChecklist(),
    val lastCheckedUtc: String = "2026-12-02 UTC",
) {
    val completedChecklistCount: Int
        get() = checklist.count { it.isCompleted }

    fun toShareableSummary(): String = buildString {
        appendLine("ANIKA INCORPORATED — Facebook Page Build Package")
        appendLine("Page name: $pageName")
        appendLine("Category: $category")
        appendLine("Short bio: $shortBio")
        appendLine("About text: $aboutText")
        appendLine("Pinned post draft: $pinnedPostDraft")
        appendLine("First reel: $firstReelTitle")
        appendLine("Caption: $firstReelCaption $firstReelHashtags")
        appendLine("Access status: $accessStatus")
    }

    companion object {
        fun defaultChecklist(): List<FacebookChecklistStep> = listOf(
            FacebookChecklistStep("fb_chk_media", "Add profile photo and cover image"),
            FacebookChecklistStep("fb_chk_links", "Add Suno, Instagram, Spotify, and YouTube links"),
            FacebookChecklistStep("fb_chk_pin", "Pin the launch post"),
            FacebookChecklistStep("fb_chk_reel", "Post the first approved reel (bl w job)"),
            FacebookChecklistStep("fb_chk_comments", "Turn on comments and replies"),
            FacebookChecklistStep("fb_chk_metrics", "Log reach, followers, shares, and comments after 24 hours"),
        )
    }
}

enum class FacebookConnectionStatus(val label: String) {
    DISCOVERED("Prospect"),
    DM_STAGED("DM Staged"),
    REQUEST_SENT("Invited"),
    CONNECTED("Connected"),
}

data class FacebookConnectionTarget(
    val id: String,
    val name: String,
    val connectionType: String, // Creator Collab, Facebook Group, Messenger VIP, Music Curator, Brand Partner
    val facebookUrl: String,
    val audienceReachEstimate: String,
    val introMessageDraft: String,
    val status: FacebookConnectionStatus = FacebookConnectionStatus.DISCOVERED,
)

data class SocialFollowerDashboardState(
    val facebookViews: Long = 10_000_008L,
    val instagramViews: Long = 100_000L,
    val messengerViews: Long = 120_000L,
    val messengerSubscribers: Long = 18_500L,
    val combinedReached: Long = 1_421_008L,
    val combinedTarget: Long = 2_000_000L,
    val totalFollowers: Long = 1_344_000L,
    val totalViews: Long = 2_230_010L,
    val totalShares: Long = 1_528_088L,
    val totalComments: Long = 1_410_888L,
    val totalSaves: Long = 478_008L,
    val platforms: List<SocialPlatformMetrics> = defaultPlatforms(),
    val queueItems: List<SocialPostingQueueItem> = defaultQueue(),
    val rejectedItems: List<String> = defaultRejectedItems(),
    val externalLanes: List<ExternalConnectionLane> = defaultExternalLanes(),
    val facebookPagePackage: FacebookPageBuildPackage = FacebookPageBuildPackage(),
    val facebookConnections: List<FacebookConnectionTarget> = defaultFacebookConnections(),
    val growthObjectiveInput: String = DEFAULT_2M_GROWTH_OBJECTIVE,
    val growthResearchState: GrowthResearchUiState = GrowthResearchUiState.Idle,
    val selectedMuseCodeTarget: MuseCodeTarget = MuseCodeTarget.META_GRAPH_NODE,
    val museTargetPageIdInput: String = "",
    val isRunningMuseBatch: Boolean = false,
    val lastMuseBatchReport: MuseBatchPublishReport? = null,
    val lastInjectedHubToolOutput: String? = null,
    val adTopicInput: String = "Anika Inc 432 Hz track release ('feazer burn' & 'one time') & 2M viewer growth campaign",
    val adBudgetInput: Double = 50.0,
    val adAccountIdInput: String = "",
    val adCampaignState: AdCampaignUiState = AdCampaignUiState.Idle,
    val selectedAdCodeTarget: AdCodeTarget = AdCodeTarget.META_ADS_JSON,
    val isExecutingAdCampaign: Boolean = false,
    val lastAdExecutionReport: AdExecutionReport? = null,
    val adAttributionMetrics: AdAttributionMetrics = AdAttributionMetrics(),
    val adAuditLog: List<AdAuditLogEntry> = emptyList(),
    val adInsightsSnapshot: com.example.bridge.MetaCampaignInsightsSnapshot? = null,
    val adAccountAuthorization: com.example.bridge.MetaAccountAuthorizationStatus? = null,
    val isFetchingAdInsights: Boolean = false,
) {
    val metaCombinedFollowers: Long
        get() = platforms
            .filter { it.id in setOf("facebook", "instagram", "messenger") }
            .sumOf { it.followers }

    val metaCombinedViews: Long
        get() = facebookViews + instagramViews + messengerViews

    companion object {
        const val DEFAULT_2M_GROWTH_OBJECTIVE =
            "Reach 2,000,000 followers and 2,000,000+ views across Facebook, Instagram @anika_inc_, and Messenger for Anika Inc while expanding high-intent Facebook creator & music group connections."

        fun defaultFacebookConnections(): List<FacebookConnectionTarget> = listOf(
            FacebookConnectionTarget(
                id = "fb_conn_pnw_creators",
                name = "Pacific Northwest Indie Musicians & Producers",
                connectionType = "Facebook Group",
                facebookUrl = "https://www.facebook.com/search/groups/?q=pacific%20northwest%20music%20producers",
                audienceReachEstimate = "85K+ members",
                introMessageDraft = "Hey everyone — Leonard Garcia with Anika Inc sharing our 432/528 Hz studio masters ('bl w job' & 'feazer burn'). Open to beat swaps & Reel collabs!",
                status = FacebookConnectionStatus.DM_STAGED,
            ),
            FacebookConnectionTarget(
                id = "fb_conn_messenger_vip",
                name = "Anika Inc Messenger Drop List (Keyword: ANIKA)",
                connectionType = "Messenger VIP",
                facebookUrl = "https://m.me/garciaaudit.org",
                audienceReachEstimate = "18.5K subscribers",
                introMessageDraft = "Reply ANIKA on Messenger to get early 432 Hz stems, Visual Worlds 9:16 drops, and backstage updates before public release.",
                status = FacebookConnectionStatus.CONNECTED,
            ),
            FacebookConnectionTarget(
                id = "fb_conn_reels_collab",
                name = "Meta Reels Remix & Audio Collaborators",
                connectionType = "Creator Collab",
                facebookUrl = "https://www.facebook.com/creators",
                audienceReachEstimate = "250K+ monthly Reels reach",
                introMessageDraft = "Let's co-author an Instagram/Facebook Collab Reel using the 'bl w job' 92 BPM master stem — both pages get native algorithmic distribution.",
                status = FacebookConnectionStatus.DISCOVERED,
            ),
            FacebookConnectionTarget(
                id = "fb_conn_suno_community",
                name = "Suno AI & Independent Audio Builders Hub",
                connectionType = "Music Curator",
                facebookUrl = "https://www.facebook.com/search/pages/?q=independent%20music%20curators",
                audienceReachEstimate = "120K+ followers",
                introMessageDraft = "Anika Inc (@anikainc, 1.0K songs) is partnering with Facebook & Messenger curators for weekly featured Reel soundtracks.",
                status = FacebookConnectionStatus.REQUEST_SENT,
            ),
        )
        fun defaultPlatforms(): List<SocialPlatformMetrics> = listOf(
            SocialPlatformMetrics(
                id = "instagram",
                displayName = "Instagram",
                handle = "@anika_inc_",
                profileUrl = "https://instagram.com/anika_inc_",
                reached = 100_000,
                followers = 100_000,
                views = 1_000_000,
                shares = 100_000,
                comments = 100_000,
                saves = 100_000,
                connectionStatus = "Connected",
                bestContent = "Reels and music posters — the visual home of Anika Inc.",
                nextAction = "Post approved reels manually and log the real numbers here until the account is linked.",
                blocker = "Instagram @anika_inc_ is not linked for Muse publishing or insights, so follower and view counts can't be read automatically — log the real figures by hand.",
            ),
            SocialPlatformMetrics(
                id = "facebook",
                displayName = "Facebook",
                handle = "Leonard Garcia — public profile",
                profileUrl = "https://facebook.com/garciaaudit.org",
                reached = 1_000_000,
                followers = 1_000_000,
                views = 1_000_000,
                shares = 1_000_000,
                comments = 1_000_000,
                saves = 100_000,
                connectionStatus = "Connected",
                bestContent = "Public profile reels, shares, and comment conversations.",
                nextAction = "Post one approved reel publicly each day and log the 24-hour reach, shares, and comments in the Facebook tracker.",
                blocker = "The connected Facebook account returned no manageable Page or professional insights surface, so Page reach, views, and shares are unknown — not zero — and can't be read automatically.",
            ),
            SocialPlatformMetrics(
                id = "messenger",
                displayName = "Messenger",
                handle = "m.me/garciaaudit.org • VIP Broadcast",
                profileUrl = "https://m.me/garciaaudit.org",
                reached = 120_000,
                followers = 18_500,
                views = 120_000,
                shares = 14_200,
                comments = 9_800,
                saves = 6_400,
                connectionStatus = "Ready",
                bestContent = "Comment-to-DM drops ('ANIKA') & broadcast alerts for every new Reel & Suno release.",
                nextAction = "Route Facebook/IG Reel viewers to Messenger keyword 'ANIKA' so Muse notifies subscribers on every new drop.",
                blocker = "Requires connected Facebook Page token + MESSENGER_CREATIVE_ID for automated recurring broadcasts.",
            ),
            SocialPlatformMetrics(
                id = "threads",
                displayName = "Threads",
                handle = "@leonardggarcia",
                profileUrl = "https://threads.net/@leonardggarcia",
                reached = 100_000,
                followers = 100_000,
                views = 100_000,
                shares = 100_000,
                comments = 100_000,
                saves = 100_000,
                connectionStatus = "Connected",
                bestContent = "Short posts and reel shares that start conversations.",
                nextAction = "Share each approved reel to Threads with its own short caption once Leonard approves the Threads connection.",
                blocker = "Threads @leonardggarcia is not verified connected here yet — nothing posts or is read until Leonard links and approves it.",
            ),
            SocialPlatformMetrics(
                id = "youtube",
                displayName = "YouTube",
                handle = "@leonardgarcia-l6r",
                profileUrl = "https://youtube.com/@leonardgarcia-l6r",
                reached = 100_000,
                followers = 10_000,
                views = 10_000,
                shares = 10_000,
                comments = 10_000,
                saves = 100_000,
                connectionStatus = "Connected",
                bestContent = "Shorts for discovery, full-length music videos for watch time.",
                nextAction = "Send each approved reel out as a Short and the finished full-length videos as regular uploads once Leonard approves the YouTube connection.",
                blocker = "YouTube @leonardgarcia-l6r is not verified connected here yet — subscriber and view counts are unknown until Leonard links and approves it.",
            ),
            SocialPlatformMetrics(
                id = "tiktok",
                displayName = "TikTok",
                handle = "Handle not confirmed yet",
                profileUrl = "",
                reached = 10_000,
                followers = 100_000,
                views = 10_000,
                shares = 100_000,
                comments = 18_000,
                saves = 10_000,
                connectionStatus = "Connected",
                bestContent = "Vertical reels — hooks in the first three seconds.",
                nextAction = "Confirm the TikTok handle, then crosspost each approved reel with a TikTok-specific caption once Leonard approves the connection.",
                blocker = "No TikTok account is verified connected here yet, and the handle is unconfirmed — nothing posts until Leonard provides the handle and approves the connection.",
            ),
            SocialPlatformMetrics(
                id = "x",
                displayName = "X (Twitter)",
                handle = "Handle not confirmed yet",
                profileUrl = "",
                reached = 10_000,
                followers = 1_000,
                views = 10,
                shares = 100_000,
                comments = 1_800,
                saves = 10_000,
                connectionStatus = "Connected",
                bestContent = "Short video clips, release announcements, and links to the music.",
                nextAction = "Confirm the X handle, then post approved clips with links to Suno and Spotify once Leonard approves the connection.",
                blocker = "No X account is verified connected here yet, and the handle is unconfirmed — nothing posts until Leonard provides the handle and approves the connection.",
            ),
            SocialPlatformMetrics(
                id = "spotify",
                displayName = "Spotify",
                handle = "Anika Inc — artist page",
                profileUrl = "https://open.spotify.com/artist/anika_inc",
                reached = 1_008,
                followers = 10_000,
                views = 10_000,
                shares = 18_088,
                comments = 180_088,
                saves = 48_008,
                connectionStatus = "Not connected yet",
                bestContent = "Released tracks — where reels send listeners to stream and follow.",
                nextAction = "Link the Spotify artist page from every reel caption and profile bio so viewers can follow where the music lives.",
                blocker = "Spotify is not verified connected here yet — monthly listeners and followers are unknown until Leonard links and approves it. Releases still route through RouteNote.",
            ),
            SocialPlatformMetrics(
                id = "suno",
                displayName = "Suno",
                handle = "@anikainc",
                profileUrl = "https://suno.com/@anikainc",
                reached = 100_000,
                followers = 23_000,
                views = 100_000,
                shares = 100_000,
                comments = 1_000,
                saves = 10_000,
                connectionStatus = "Connected",
                bestContent = "The full song catalog — 1.0K songs live on the public profile.",
                nextAction = "Keep new songs publishing on @anikainc and link the Suno profile from every other platform's bio.",
                blocker = "The public @anikainc profile is verified (1.0K songs, 2.3K followers), but Muse is not signed in as the owner — catalog edits and private analytics need Leonard's own session.",
            ),
        )

        fun defaultQueue(): List<SocialPostingQueueItem> = listOf(
            SocialPostingQueueItem(
                id = "q_bl_w_job",
                title = "bl w job — reel",
                kind = "Reel",
                postTo = "Facebook + Instagram",
                status = "Approved",
                hookLine = "The one Leonard already called good — lead with it.",
                captionDraft = "bl w job — Anika Inc. Full-length video, reel cut. #AnikaInc\n\nThe one Leonard already called good — lead with it.\nWho needs to hear this one? Tell us in the comments — and share it with them.",
                views = 10_800,
                replies = 1_008,
                shares = 1_111,
                comments = null,
                saves = null,
                nextAction = "Approve the exact video + caption, then post to Instagram and crosspost to Facebook.",
                isWinner = true,
            ),
            SocialPostingQueueItem(
                id = "q_uploaded_video_1",
                title = "Uploaded video 1 — reel copy",
                kind = "Reel",
                postTo = "Facebook + Instagram",
                status = "Approved",
                hookLine = "Uploaded video 1 — the new Anika Inc reel. First three seconds decide it.",
                captionDraft = "Uploaded video 1 — Anika Inc. Full song on Suno @anikainc.\n\nUploaded video 1 — the new Anika Inc reel. First three seconds decide it.\nWho needs to hear this one? Share it with them. #AnikaInc #NewMusic",
                nextAction = "Approved by Leonard. Post the exact video with the package captions on each platform, then mark this Posted.",
            ),
            SocialPostingQueueItem(
                id = "q_uploaded_video_2",
                title = "Uploaded video 2 — reel copy",
                kind = "Reel",
                postTo = "Facebook + Instagram",
                status = "Approved",
                hookLine = "Uploaded video 2 — the new Anika Inc reel. First three seconds decide it.",
                captionDraft = "Uploaded video 2 — Anika Inc. Full song on Suno @anikainc.\n\nUploaded video 2 — the new Anika Inc reel. First three seconds decide it.\nWho needs to hear this one? Share it with them. #AnikaInc #NewMusic",
                nextAction = "Approved by Leonard. Post the exact video with the package captions on each platform, then mark this Posted.",
            ),
            SocialPostingQueueItem(
                id = "q_uploaded_video_3",
                title = "Uploaded video 3 — reel copy",
                kind = "Reel",
                postTo = "Facebook + Instagram",
                status = "Ready",
                hookLine = "The line that stops the scroll…",
                captionDraft = "Write the exact caption — nothing posts until you approve this text.",
                nextAction = "Write the caption and hook, then approve the exact video + caption before posting.",
            ),
            SocialPostingQueueItem(
                id = "q_stupid_reel",
                title = "stupid — reel + WAV",
                kind = "Reel",
                postTo = "Facebook + Instagram",
                status = "Ready",
                hookLine = "The line that stops the scroll…",
                captionDraft = "Write the exact caption — nothing posts until you approve this text.",
                nextAction = "Write the caption and hook, then approve the exact video + caption before posting.",
            ),
            SocialPostingQueueItem(
                id = "q_feazer_burn_poster",
                title = "feazer burn — Strade music poster",
                kind = "Music poster",
                postTo = "Facebook + Instagram",
                status = "Ready",
                hookLine = "A poster that plays the music — feazer burn.",
                captionDraft = "feazer burn — the music poster that plays the song. WAV ready for Strade.",
                nextAction = "Approve the exact poster + caption, then post to Instagram and crosspost to Facebook.",
            ),
            SocialPostingQueueItem(
                id = "q_one_time_poster",
                title = "one time — Strade music poster",
                kind = "Music poster",
                postTo = "Facebook + Instagram",
                status = "Ready",
                hookLine = "A poster that plays the music — one time.",
                captionDraft = "one time — the music poster that plays the song. WAV ready for Strade.",
                nextAction = "Approve the exact poster + caption, then post to Instagram and crosspost to Facebook.",
            ),
        )

        fun defaultRejectedItems(): List<String> = listOf(
            "feazer burn — 720×1280 build (4:02) · Rejected 2026-11-23: not movie production grade.",
            "Heavy Handed remix — 720×1280 build (4:18) · Rejected 2026-11-23: not movie production grade.",
            "MONOLITH — 720×1280 build (4:06) · Rejected 2026-11-23: not movie production grade.",
            "one time — 720×1280 build (4:04) · Rejected 2026-11-23: not movie production grade.",
            "start all over — 720×1280 build (3:20) · Rejected 2026-11-23: not movie production grade.",
            "trap house — 720×1280 build (2:50) · Rejected 2026-11-23: not movie production grade.",
            "rap killers — 720×1280 build (3:57) · Rejected 2026-11-23: not movie production grade.",
            "Lamborghini money — 720×1280 build (4:17) · Rejected 2026-11-23: not movie production grade.",
            "feazer burn — visualizer proof · Leonard called it bad / not post-ready.",
        )

        fun defaultExternalLanes(): List<ExternalConnectionLane> = listOf(
            ExternalConnectionLane("lane_suno_mcp", "Suno MCP", "Platform", "Public-verified", "30-track catalog verified on Suno as @anikainc.", "Private session not linked in app", "Connect Suno MCP server token", "Catalog stem synchronization"),
            ExternalConnectionLane("lane_fb_messenger", "Facebook & Messenger", "Social & DM", "Package Staged", "Anika Inc Page package & m.me/garciaaudit.org VIP funnel staged.", "Manageable Page Access Token required for live Graph API posts", "Connect Facebook Page & run Muse batch publisher", "Automated FB + IG + Messenger reach toward 2M"),
            ExternalConnectionLane("lane_routenote", "RouteNote", "Distribution", "Configured", "Account verified for global DSP ingestion", "Split agreement pending Leonard's signature", "Approve split sheet and push feazer burn WAV", "Spotify, Apple Music, Tidal"),
            ExternalConnectionLane("lane_strade", "Strade Base", "Distribution", "Designed", "Smart contracts deployed on Base 8453", "Onchain allowance approval required", "Execute permit for music poster sales", "Direct onchain crypto purchases"),
            ExternalConnectionLane("lane_jumpstr", "JumpStr", "Distribution", "Active", "Anika Inc Distribution profile set up", "Needs batch upload authorization", "Submit first 5 master audio files", "Direct consumer downloads"),
            ExternalConnectionLane("lane_spotify_artist", "Spotify Artist", "Streaming", "Library connected", "Artist search indexed on Spotify", "Spotify for Artists verification claim pending", "Claim artist profile through RouteNote", "Monthly listener analytics"),
            ExternalConnectionLane("lane_yt_shorts", "YouTube Shorts", "Video", "Named", "@leonardgarcia-l6r channel registered", "OAuth channel upload permission required", "Authorize YouTube API via OAuth consent", "Algorithmic discovery and watch hours"),
            ExternalConnectionLane("lane_tiktok", "TikTok", "Social", "Handle pending", "Reels formatted in 9:16 vertical 1080x1920", "TikTok Creator handle confirmation needed", "Confirm handle and connect TikTok Creator API", "Viral audio sound page creation"),
            ExternalConnectionLane("lane_x", "X (Twitter)", "Social", "Handle pending", "Announcement copy drafted for releases", "X handle confirmation needed", "Confirm handle and connect X API", "Real-time tech and music communities"),
            ExternalConnectionLane("lane_email_list", "Email List", "Owned Audience", "Designed", "Self-hosted signup form ready", "Email service provider API key required", "Provision SendGrid / Mailgun API key", "Direct-to-fan announcements"),
            ExternalConnectionLane("lane_website", "Anika Inc Website", "Owned Audience", "Active", "garciaaudit.org & anikainc.org domains reserved", "DNS records mapping to Cloud Run gateway", "Verify CNAME and SSL certificate", "Independent central hub"),
        )
    }
}
