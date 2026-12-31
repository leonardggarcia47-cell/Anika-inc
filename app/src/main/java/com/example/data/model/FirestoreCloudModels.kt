package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudUserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val ensIdentity: String = AnikaSeedData.profile.ensName,
    val activeWalletAddress: String = AnikaSeedData.VALIDATOR_TREASURY_ADDRESS,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PartnershipAgreement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val partnerKey: String = "GOOGLE", // GOOGLE, META, CLAUDE, GEMINI, COINBASE, CUSTOM
    val partnerName: String = "",
    val beneficiary: String = "Leonard Garcia • Anika Incorporated",
    val servicesGranted: String = "",
    val royaltyPercent: Double = 0.0,
    val settlementRail: String = "Base L2 (8453) • USDC • leonardg.base.eth",
    val status: String = "DRAFT_PROPOSAL", // DRAFT_PROPOSAL, SELF_ATTESTED_EIP191, ARCHIVED
    val selfSignatureHex: String = "",
    val signerAddress: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class TradingSkill(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val pair: String = "ETH-USD",
    val strategySummary: String = "",
    val coinbaseTriggerRule: String = "",
    val baseChainCondition: String = "",
    val suggestedInstruction: String = "",
    val riskLevel: String = "BALANCED", // CONSERVATIVE, BALANCED, TACTICAL
    val maxTradeUsd: Double = 150.0,
    val maxSlippageBps: Int = 75,
    val conveyedToPhone: Boolean = false,
    val coinbaseSpotSnapshot: Double = 0.0,
    val modelId: String = "gemini-4-hydrogen",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BridgeSyncRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sourcePlatform: String = "GOOGLE_BRIDGE", // IP_LIQUIDATOR, GARCIA_SOUNDS, ANIKA_ANDROID, GOOGLE_BRIDGE
    val syncKind: String = "CONNECTION_CHECK",
    val summary: String = "",
    val payloadHash: String = "",
    val status: String = "VERIFIED", // VERIFIED, STAGED, CONFLICT_IMMUTABLE
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BridgeAuditLogRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val seq: Int = 0,
    val module: String = "google_bridge",
    val action: String = "connection_check",
    val permissionTier: String = "READ",
    val resourceId: String = "gen-lang-client-0783264732",
    val outcome: String = "ALLOWED", // ALLOWED, DENIED, CONFLICT_IMMUTABLE, ERROR
    val detail: String = "",
    val entryHash: String = "",
    val prevHash: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

object AnikaPartnershipTemplates {
    fun defaultDrafts(userId: String): List<PartnershipAgreement> = listOf(
        PartnershipAgreement(
            id = "draft-google-cloud-firebase",
            userId = userId,
            partnerKey = "GOOGLE",
            partnerName = "Google LLC (Platform Integration & App Building)",
            beneficiary = "Leonard Garcia • Anika Incorporated",
            servicesGranted = "Zero-key Firebase AI Logic proxy, App Check attestation, Firestore cloud sync, Google Sign-In, direct developer platform payments, and equity/revenue shares from Google for building Android apps on Base L2 (8453).",
            royaltyPercent = 18.5,
            settlementRail = "Base L2 (8453) • USDC • leonardg.base.eth",
            status = "DRAFT_PROPOSAL",
            notes = "Direct payment and revenue share framework with Google for unified Android app platform integration and app building.",
        ),
        PartnershipAgreement(
            id = "draft-meta-creator-media",
            userId = userId,
            partnerKey = "META",
            partnerName = "Meta Platforms (Reels & Creator Attribution)",
            beneficiary = "Leonard Garcia • Anika Incorporated",
            servicesGranted = "Cross-platform audiovisual IP attribution, 432 Hz / 528 Hz sound catalog licensing hooks, and creator audience syndication.",
            royaltyPercent = 10.0,
            settlementRail = "Base L2 (8453) • USDC • leonardg.base.eth",
            status = "DRAFT_PROPOSAL",
            notes = "Draft licensing & royalty framework for Anika Incorporated audio/visual worlds.",
        ),
        PartnershipAgreement(
            id = "draft-claude-agent-policy",
            userId = userId,
            partnerKey = "CLAUDE",
            partnerName = "Anthropic / Claude (AgentWallet Policy Spec)",
            beneficiary = "Leonard Garcia • Anika Incorporated",
            servicesGranted = "Deterministic propose_trade spend-cap guardrails, human-approval hold gates, and dry-run auditability integrated with Base routers.",
            royaltyPercent = 8.0,
            settlementRail = "Base L2 (8453) • USDC • leonardg.base.eth",
            status = "DRAFT_PROPOSAL",
            notes = "Draft technical & licensing terms for spend-limited Base AgentWallet policy engine.",
        ),
        PartnershipAgreement(
            id = "draft-gemini-gen5-coinbase",
            userId = userId,
            partnerKey = "GEMINI",
            partnerName = "Gemini Ecosystem (Anika Gen-5 Coinbase Skill Engine)",
            beneficiary = "Leonard Garcia • Anika Incorporated",
            servicesGranted = "Real-time Coinbase market intelligence synthesis, Base L2 telemetry skill generation, and cross-device mobile strategy conveyance.",
            royaltyPercent = 15.0,
            settlementRail = "Base L2 (8453) • USDC • leonardg.base.eth",
            status = "DRAFT_PROPOSAL",
            notes = "Draft ecosystem royalty structure for Gen-5 Coinbase skill orchestration powered by Firebase AI Logic.",
        ),
    )
}
