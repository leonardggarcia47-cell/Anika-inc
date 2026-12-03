package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class LinkCategory(val title: String, val subtitle: String) {
    SOCIAL_COMMUNITY(
        title = "Social & Community Hubs",
        subtitle = "Official dispatches, reels & scannable identity",
    ),
    SOUND_CATALOG(
        title = "Sound & Frequency Catalog",
        subtitle = "92 BPM House • 432 Hz / 528 Hz",
    ),
    ONCHAIN_IP(
        title = "Onchain Systems & IP",
        subtitle = "Garcia Unified Architecture • Base Mainnet",
    ),
    VISUAL_WORLDS(
        title = "Visual Worlds & Story",
        subtitle = "Animated Series & Creative Projects",
    ),
}

enum class AccentRole {
    COBALT,
    CYAN,
    VIOLET,
    EMERALD,
    AMBER,
}

enum class LinkIconKey {
    INSTAGRAM,
    TIKTOK,
    FACEBOOK,
    MUSIC,
    SUNO,
    SPOTIFY,
    TOKEN,
    VAULT,
    WORLDS,
    CUSTOM,
}

@Entity(tableName = "creator_links")
data class CreatorLink(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String,
    val description: String,
    val badge: String,
    val url: String,
    val category: String,
    val iconKey: String,
    val accentRole: String,
    val isVisible: Boolean = true,
    val isPinned: Boolean = false,
    val sortOrder: Int = 0,
    val isDefault: Boolean = false,
)

data class CreatorProfile(
    val shortBrand: String = "ANIKA INC",
    val fullBrand: String = "Anika Incorporated",
    val creatorName: String = "Leonard Garcia",
    val handle: String = "@ANIKA_INC_",
    val statusText: String = "Active & Reinstated",
    val ensName: String = "leonardg.base.eth",
    val networkLabel: String = "Base",
    val bio: String = "Independent music producer, animated story creator, and onchain architect uniting sound frequencies, visual worlds, and Base IP infrastructure.",
    val whatAnikaIs: String = "releases, the Anika Nexus agent platform, and the Purple Monster Chronicles creative universe, run local- users connect to use supported tools and inspect public catalogs, operator, and",
    val musicCatalogSummary: String = "An original catalog of 30 tracks on Suno as @anikainc, led by feazer burn and one time — both release-ready and made while the account was on a paid plan. Full-length production videos are built per track; nothing posts without Leonard's approval.",
    val platformSummary: String = "Anika Nexus (com.anikainc.nexus.autonomous): a self-published agent platform built on AI Studio with zero-key Firebase AI Logic, App Check, and Credential Manager auth — no API secrets embedded. Its agent tools work under guardrails with a mandatory human-approval hold on live orders.",
    val onchainRecordSummary: String = "Verified on-chain via Basescan: leonardg.base.eth holds 850,000,000 ANIKA — 85% of the token's 1B max supply — plus 22 other Anika-named tokens (~178M combined).",
    val channels: String = "Suno @anikainc · Instagram @anika_inc_ · Spotify artist page · JumpStr (Anika Inc Distribution) · founder Instagram and Threads @leonardggarcia · Facebook garciaaudit.org",
    val contactLine: String = "Leonard Garcia, founder — Anika Inc",
)

data class FrequencyTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val bpm: Int,
    val frequencyHz: Int,
    val platform: String,
    val url: String,
)

data class WorldProject(
    val id: String,
    val title: String,
    val arcLabel: String,
    val synopsis: String,
    val medium: String,
)

data class ArchitectureModule(
    val id: String,
    val tag: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val network: String,
    val identifier: String,
    val explorerUrl: String,
)

data class BaseContractSpec(
    val name: String,
    val tag: String,
    val address: String,
    val description: String,
) {
    val baseScanUrl: String
        get() = "https://basescan.org/address/$address"
}

@Entity(tableName = "ledger_audit_entries")
data class LedgerAuditEntry(
    @PrimaryKey val transactionId: String,
    val seq: Int,
    val block: Long,
    val timestamp: String,
    val sourceNode: String,
    val targetNode: String,
    val amountUsd: Long,
    val rail: String,
    val category: String,
    val status: String,
    val txHash: String,
    val merkleProof: String,
)

@Entity(tableName = "verified_asset_records")
data class VerifiedAssetRecord(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val docketOrReceipt: String,
    val dateLabel: String,
    val valuationUsd: Long,
    val secondaryValueLabel: String,
    val anchorOrSigner: String,
    val referenceHash: String,
    val explorerUrl: String? = null,
    val statusBadge: String,
    val status: String = "Verified", // "Staged", "Verified", "Active", "Archived"
    val isVisible: Boolean = true,
    val sortOrder: Int = 0,
)

@Entity(tableName = "recipe_deed_registry")
data class RecipeDeedEntry(
    @PrimaryKey val id: String,
    val title: String,
    val category: String,
    val valuationUsd: Long,
    val considerationBorrowedUsd: Long,
    val settlementRail: String,
    val deedIdentifier: String,
    val grantee: String,
    val date: String,
    val sortOrder: Int = 0,
)

@Entity(tableName = "ownership_attestations")
data class OwnershipAttestation(
    @PrimaryKey val id: String,
    val assetTitle: String,
    val assetIdentifier: String,
    val signerAddress: String,
    val recoveredAddress: String,
    val signatureHex: String,
    val challengeMessage: String,
    val verifiedAtUtc: String,
    val matchesAnikaTreasury: Boolean,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "eth_price_alerts")
data class EthPriceAlert(
    @PrimaryKey val id: String,
    val direction: String, // "ABOVE" or "BELOW"
    val thresholdUsd: Double,
    val isEnabled: Boolean = true,
    val lastTriggeredPriceUsd: Double? = null,
    val lastTriggeredAtUtc: String? = null,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "agent_trade_proposals")
data class AgentTradeProposal(
    @PrimaryKey val id: String,
    val instruction: String,
    val action: String,
    val tokenIn: String,
    val tokenOut: String,
    val amountIn: String,
    val routerTo: String,
    val slippageBps: Int,
    val reason: String,
    val estimatedUsd: Double,
    val status: String, // "DENIED", "HELD_FOR_APPROVAL", "SIMULATED_DRY_RUN", "APPROVED_LIVE", "REJECTED"
    val policyVerdict: String,
    val executionMode: String, // "DRY_RUN" or "LIVE"
    val agentSummary: String,
    val createdAtUtc: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "rpc_node_ping_status")
data class RpcNodePingStatus(
    @PrimaryKey val endpointUrl: String,
    val lastSuccessfulPingEpochMs: Long? = null,
    val lastSuccessfulPingUtc: String? = null,
    val lastAttemptEpochMs: Long = 0L,
    val lastAttemptUtc: String = "",
    val lastLatencyMs: Long = 0L,
    val lastHttpStatus: Int = 0,
    val gatewayTimeoutCount: Int = 0,
    val consecutiveFailures: Int = 0,
    val lastBlockNumber: Long? = null,
    val lastErrorMessage: String? = null,
    val isHealthy: Boolean = false,
)

@Entity(tableName = "data_revenue_disclosures")
data class DataRevenueDisclosure(
    @PrimaryKey val id: String,
    val partnerKey: String,
    val partnerName: String,
    val recipientEntity: String,
    val dataCategory: String,
    val dataVolumeMb: Double,
    val grossPaidUsd: Double,
    val userSharePercent: Double,
    val userShareUsd: Double,
    val settlementWalletAddress: String,
    val settlementRail: String,
    val agreementId: String,
    val disclosureSource: String,
    val txReference: String,
    val timestampUtc: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "onchain_deployments_intents")
data class OnchainDeploymentRecord(
    @PrimaryKey val id: String,
    val recordType: String, // "CONTRACT_DEPLOY", "TOKEN_WATCH", "AUTOMOTIVE_INTENT", "TX_DISPATCH"
    val title: String,
    val contractOrTokenAddress: String,
    val txHashOrSignature: String,
    val chainId: Long = 8453L,
    val amountLabel: String = "",
    val payloadJson: String = "",
    val status: String = "SUBMITTED",
    val timestampUtc: String,
    val createdAtEpochMs: Long,
)

data class VerifiableAssetOption(
    val id: String,
    val title: String,
    val identifier: String,
    val categoryLabel: String,
)

data class QrTargetOption(
    val label: String,
    val subtitle: String,
    val payload: String,
)

data class NexusEngineModule(
    val id: String,
    val name: String,
    val pillar: String,
    val roleSummary: String,
    val specLabel: String,
)

data class BaseScanAddressOverview(
    val address: String,
    val basename: String,
    val eip7702DelegatedTo: String?,
    val ethBalanceLabel: String,
    val ethValueLabel: String,
    val totalTransactions: Int,
    val latestTxAge: String,
    val firstTxAge: String,
    val fundedByLabel: String,
    val fundedByAge: String,
    val isLiveSynced: Boolean = false,
    val syncSourceLabel: String = "BaseScan Snapshot",
)

data class BaseScanTxEntry(
    val txHash: String,
    val action: String,
    val age: String,
    val fromLabel: String,
    val direction: String,
    val toAddressOrLabel: String,
    val amountLabel: String,
    val txnFeeEth: String,
    val isNamedTarget: Boolean = false,
) {
    val baseScanTxUrl: String
        get() = "https://basescan.org/tx/$txHash"
}

object AnikaSeedData {
    val profile = CreatorProfile()

    val qrTargets = listOf(
        QrTargetOption(
            label = "Anika Inc • Base Identity",
            subtitle = "leonardg.base.eth",
            payload = "https://www.base.org/name/leonardg",
        ),
        QrTargetOption(
            label = "Instagram — @ANIKA_INC_",
            subtitle = "Main Feed & Reels",
            payload = "https://www.instagram.com/ANIKA_INC_/",
        ),
        QrTargetOption(
            label = "Spotify — \"Revolution\"",
            subtitle = "Anika Inc • Streaming & Singles",
            payload = "https://open.spotify.com/search/Anika%20Inc%20Revolution",
        ),
        QrTargetOption(
            label = "Suno Catalog — @anikainc",
            subtitle = "@anikainc • @anikaai",
            payload = "https://suno.com/@anikainc",
        ),
        QrTargetOption(
            label = "Base Mainnet Address (Read-Only)",
            subtitle = "0x2E85...dF16",
            payload = VALIDATOR_TREASURY_ADDRESS,
        ),
        QrTargetOption(
            label = "Coinbase Wallet Profile",
            subtitle = "0x2e85...df16 • NRQ4W509",
            payload = COINBASE_WALLET_PROFILE_URL,
        ),
    )

    const val BASE_NAME_PROFILE_URL = "https://www.base.org/name/leonardg"
    const val COINBASE_WALLET_PROFILE_URL =
        "https://wallet.coinbase.com/profile/0x2e85106e70b556bc88dd36131a2650b1bd81df16?utm_source=base_app_share&utm_medium=referral&utm_content=profile&inviteCode=NRQ4W509"

    val nexusModules = listOf(
        NexusEngineModule("ai_nexus_brain", "AI Nexus Brain", "Intelligence", "Multi-model orchestration & narrative synthesis", "v14 • Core Engine"),
        NexusEngineModule("partnership_engine", "Partnership Engine", "Intelligence", "Institutional & creative partner dispatch indexing", "GUA • Dispatch"),
        NexusEngineModule("sparser", "Sparser", "Intelligence", "Structured ledger & CSV provenance parser", "12-Col • Verifier"),
        NexusEngineModule("base_music_ai", "BaseMusicAI", "Creation", "432 Hz / 528 Hz & 92 BPM harmonic audio studio", "92 BPM • Resonance"),
        NexusEngineModule("lyria_studio", "Lyria Studio", "Creation", "Generative stem & melodic composition reference", "Audio • Stems"),
        NexusEngineModule("zen_flow", "ZenFlow", "Creation", "Harmonic cadence & spatial mastering pipeline", "432 / 528 Hz"),
        NexusEngineModule("video_foundry", "Video Foundry", "Creation", "Episodic animation & multimodal visual worldbuilding", "Animated Arcs"),
        NexusEngineModule("smart_contract_forge", "SmartContract Forge", "Value", "7 verified Base Mainnet (8453) contract specifications", "Base L2 • 8453"),
        NexusEngineModule("artifact_appraiser", "Artifact Appraiser", "Value", "IP docket valuation & conveyance provenance catalog", "GUA-IP • Docket"),
        NexusEngineModule("lumina_pearl", "Lumina Pearl", "Value", "Design token & glassmorphism surface architecture", "M3 • Obsidian"),
        NexusEngineModule("anika_v11_os", "ANIKA v11 OS", "Value", "Unified creator hub navigation & Room persistence", "Room v4 • Offline"),
        NexusEngineModule("pierce_county_realty", "Pierce County Realty", "Physical Luxury", "Recorded statutory warranty real estate deed registry", "RCW 64.04.010"),
        NexusEngineModule("lamborghini_seattle", "Lamborghini Seattle", "Physical Luxury", "Verified Huracán EVO & Revuelto MSO conveyance records", "SR-0012347 • MSO"),
        NexusEngineModule("nexus_identity_anchor", "Base Identity Anchor", "Core", "Canonical leonardg.base.eth read-only explorer & QR handoff", "Read-Only • BaseScan"),
        NexusEngineModule("secure_vault_spec", "Secure Vault Spec", "Core", "Secrets isolation & BuildConfig environment hygiene", ".env • Zero-Key"),
    )

    val frequencyTracks = listOf(
        FrequencyTrack(
            id = "revolution",
            title = "Revolution",
            subtitle = "Anika Inc • Streaming & Singles",
            bpm = 92,
            frequencyHz = 432,
            platform = "Spotify",
            url = "https://open.spotify.com/search/Anika%20Inc%20Revolution",
        ),
        FrequencyTrack(
            id = "solstice_528",
            title = "Solstice Resonance (432 / 528 Hz)",
            subtitle = "92 BPM House • Harmonic Studio Drop",
            bpm = 92,
            frequencyHz = 528,
            platform = "Suno @anikainc",
            url = "https://suno.com/@anikainc",
        ),
        FrequencyTrack(
            id = "unified_pulse",
            title = "Unified Architecture Dub",
            subtitle = "92 BPM Deep Groove • Spatial Mastering",
            bpm = 92,
            frequencyHz = 432,
            platform = "Suno @anikaai",
            url = "https://suno.com/@anikaai",
        ),
    )

    val worldProjects = listOf(
        WorldProject(
            id = "citadel_arc",
            title = "The Resonance Citadel",
            arcLabel = "Episodic Animation • Arc I",
            synopsis = "An orbital sound-powered sanctuary suspended above an obsidian sea, where acoustic frequencies shape architecture and memory.",
            medium = "Animated Series & Score",
        ),
        WorldProject(
            id = "anika_characters",
            title = "Anika Inc Character Codex",
            arcLabel = "Original Character Concepts",
            synopsis = "Visual keyframes, kinetic silhouettes, and storyboards uniting character lore with 92 BPM rhythmic pacing.",
            medium = "Concept Art & Story",
        ),
        WorldProject(
            id = "multimedia_worlds",
            title = "Frequency Drift Worlds",
            arcLabel = "Multimedia Creative Projects",
            synopsis = "Cross-media storytelling linking animated vignettes, spatial audio stems, and verifiable creator provenance.",
            medium = "Multimedia Worldbuilding",
        ),
    )

    const val VALIDATOR_TREASURY_ADDRESS = "0x2E85106E70B556bc88dd36131A2650b1bd81dF16"
    const val VALIDATOR_BASESCAN_URL = "https://basescan.org/address/$VALIDATOR_TREASURY_ADDRESS"
    const val ANIKA_TOKEN_ADDRESS = "0x960B46d1c16445bc19d6113d22C1E60EAce55bAB"
    const val IP_VAULT_ADDRESS = "0x1acD283da5fA5B5f00921E3fdE0353aEB8015e55"

    val anikaBaseContracts = listOf(
        BaseContractSpec(
            name = "AnikaToken",
            tag = "\$ANIKA",
            address = ANIKA_TOKEN_ADDRESS,
            description = "Core Anika Incorporated ERC-20 ecosystem token on Base Mainnet.",
        ),
        BaseContractSpec(
            name = "IPCollateralVault",
            tag = "VAULT",
            address = IP_VAULT_ADDRESS,
            description = "Intellectual property collateralization & onchain lending vault.",
        ),
        BaseContractSpec(
            name = "AnikaTokenSale",
            tag = "SALE",
            address = "0xF36cC00aF2861Ed9527B6Ad8CF463fae64576E2c",
            description = "Onchain token distribution & treasury sale contract.",
        ),
        BaseContractSpec(
            name = "AnikaStaking",
            tag = "STAKING",
            address = "0xa5477418A1EEe946722d3B8C320E98DdB99224A2",
            description = "Yield and governance staking module for \$ANIKA holders.",
        ),
        BaseContractSpec(
            name = "AnikaNFT",
            tag = "NFT",
            address = "0x7b95cd086E6eF5920df160f3E0Fcc8D8887212cA",
            description = "Anika Incorporated creative & catalog media NFT contract.",
        ),
        BaseContractSpec(
            name = "AnikaRoyaltySplitter",
            tag = "ROYALTY",
            address = "0x4754cc66d555a6055CeB9D04f7Bb6261518AE0B3",
            description = "Automated onchain revenue and royalty distribution splitter.",
        ),
        BaseContractSpec(
            name = "ElectricLamborghini",
            tag = "ELAMBO",
            address = "0x7181cE8c3cA95825fcC66dcafB105d054A658C39",
            description = "Purple Monster Anika Edition electric Lamborghini asset contract.",
        ),
    )

    val verifiableAssetOptions = listOf(
        VerifiableAssetOption(
            id = "validator_ens",
            title = "leonardg.base.eth (Treasury)",
            identifier = VALIDATOR_TREASURY_ADDRESS,
            categoryLabel = "Base Identity",
        ),
        VerifiableAssetOption(
            id = "anika_token",
            title = "AnikaToken (\$ANIKA)",
            identifier = ANIKA_TOKEN_ADDRESS,
            categoryLabel = "ERC-20",
        ),
        VerifiableAssetOption(
            id = "ip_vault",
            title = "IPCollateralVault",
            identifier = IP_VAULT_ADDRESS,
            categoryLabel = "Vault",
        ),
        VerifiableAssetOption(
            id = "anika_nft",
            title = "AnikaNFT",
            identifier = "0x7b95cd086E6eF5920df160f3E0Fcc8D8887212cA",
            categoryLabel = "Media NFT",
        ),
        VerifiableAssetOption(
            id = "electric_lambo",
            title = "ElectricLamborghini (ELAMBO)",
            identifier = "0x7181cE8c3cA95825fcC66dcafB105d054A658C39",
            categoryLabel = "Asset Contract",
        ),
        VerifiableAssetOption(
            id = "gua_ip_docket",
            title = "GUA-IP-PATE-2026-3214",
            identifier = "GUA-IP-PATE-2026-3214 • \$24.5M IP Docket",
            categoryLabel = "IP Assignment",
        ),
    )

    val initialVerifiedAssetRecords = listOf(
        VerifiedAssetRecord(
            id = "gua-ip-2026-3214",
            title = "Anika Autonomous Algorithmic Engine & Neural Dispatch",
            subtitle = "Assigned 100% by Leonard Garcia to Anika Incorporated • Base L2 (Chain ID 8453)",
            docketOrReceipt = "GUA-IP-PATE-2026-3214",
            dateLabel = "2026-10-17",
            valuationUsd = 24_500_000L,
            secondaryValueLabel = "9,245.283 ETH (Base L2 Eq.)",
            anchorOrSigner = VALIDATOR_TREASURY_ADDRESS,
            referenceHash = "GUA-IP-PATE-2026-3214 • SHA-256 Anchored",
            explorerUrl = VALIDATOR_BASESCAN_URL,
            statusBadge = "ASSIGNED & ANCHORED",
            isVisible = true,
            sortOrder = 0,
        ),
        VerifiedAssetRecord(
            id = "bellevue-lambo-sr0012347",
            title = "2023 Lamborghini Huracán EVO / Tecnica LP 640-4",
            subtitle = "Open Road NW LLC dba Lamborghini Bellevue • VIN ZHWUT5ZFXPLA21504",
            docketOrReceipt = "SR-0012347",
            dateLabel = "2023-10-24T18:42:15Z",
            valuationUsd = 322_995L,
            secondaryValueLabel = "11.87 BTC",
            anchorOrSigner = "leonardg.base.eth / \$leonardgg100",
            referenceHash = "4a5e1e4baab89f3a32518a88c31bc87f618f76673e2cc77ab2127b7afdeda33b",
            explorerUrl = "https://mempool.space/tx/4a5e1e4baab89f3a32518a88c31bc87f618f76673e2cc77ab2127b7afdeda33b",
            statusBadge = "PAID IN FULL",
            isVisible = true,
            sortOrder = 1,
        ),
    )

    val architectureModules = listOf(
        ArchitectureModule(
            id = "anika_token",
            tag = "\$ANIKA",
            title = "\$ANIKA",
            subtitle = "Base Mainnet Token & Explorer",
            description = "Core creator ecosystem unit under Garcia Unified Architecture, anchored on Base Mainnet and resolved via leonardg.base.eth.",
            network = "Base Mainnet",
            identifier = ANIKA_TOKEN_ADDRESS,
            explorerUrl = "https://basescan.org/address/$ANIKA_TOKEN_ADDRESS",
        ),
        ArchitectureModule(
            id = "ip_vault",
            tag = "VAULT",
            title = "IPCollateralVault",
            subtitle = "Explorer & Lending Engine",
            description = "Intellectual property collateralization & onchain lending protocol specification built within Garcia Unified Architecture for creative works.",
            network = "Base Mainnet",
            identifier = IP_VAULT_ADDRESS,
            explorerUrl = "https://basescan.org/address/$IP_VAULT_ADDRESS",
        ),
    )

    fun defaultLinks(): List<CreatorLink> = listOf(
        CreatorLink(
            title = "Instagram — @ANIKA_INC_",
            subtitle = "Main Feed & Reels",
            description = "Studio drops, visual snippets, behind-the-scenes & community updates",
            badge = "QR Card",
            url = "https://www.instagram.com/ANIKA_INC_/",
            category = LinkCategory.SOCIAL_COMMUNITY.name,
            iconKey = LinkIconKey.INSTAGRAM.name,
            accentRole = AccentRole.VIOLET.name,
            isVisible = true,
            isPinned = true,
            sortOrder = 0,
            isDefault = true,
        ),
        CreatorLink(
            title = "TikTok Hub",
            subtitle = "Short hooks & momentum clips",
            description = "Daily beat previews, animation clips, and live studio hooks",
            badge = "TT",
            url = "https://www.tiktok.com/@ANIKA_INC_",
            category = LinkCategory.SOCIAL_COMMUNITY.name,
            iconKey = LinkIconKey.TIKTOK.name,
            accentRole = AccentRole.CYAN.name,
            isVisible = true,
            isPinned = false,
            sortOrder = 1,
            isDefault = true,
        ),
        CreatorLink(
            title = "Facebook Hub",
            subtitle = "Community & partner dispatches",
            description = "Release announcements, creative notes, and partner updates",
            badge = "FB",
            url = "https://www.facebook.com/",
            category = LinkCategory.SOCIAL_COMMUNITY.name,
            iconKey = LinkIconKey.FACEBOOK.name,
            accentRole = AccentRole.COBALT.name,
            isVisible = true,
            isPinned = false,
            sortOrder = 2,
            isDefault = true,
        ),
        CreatorLink(
            title = "Music Releases",
            subtitle = "92 BPM House • 432 Hz / 528 Hz",
            description = "Harmonic house productions tuned to 432 Hz and 528 Hz resonance",
            badge = "432 / 528 Hz",
            url = "https://open.spotify.com/search/Anika%20Inc",
            category = LinkCategory.SOUND_CATALOG.name,
            iconKey = LinkIconKey.MUSIC.name,
            accentRole = AccentRole.CYAN.name,
            isVisible = true,
            isPinned = true,
            sortOrder = 3,
            isDefault = true,
        ),
        CreatorLink(
            title = "Suno Catalog",
            subtitle = "@anikainc • @anikaai",
            description = "Dual studio feeds exploring generative soundscapes and vocal hooks",
            badge = "SUNO",
            url = "https://suno.com/@anikainc",
            category = LinkCategory.SOUND_CATALOG.name,
            iconKey = LinkIconKey.SUNO.name,
            accentRole = AccentRole.AMBER.name,
            isVisible = true,
            isPinned = false,
            sortOrder = 4,
            isDefault = true,
        ),
        CreatorLink(
            title = "Spotify — \"Revolution\"",
            subtitle = "Anika Inc • Streaming & Singles",
            description = "Featured single and curated streaming catalog on Spotify",
            badge = "SPOTIFY",
            url = "https://open.spotify.com/search/Anika%20Inc%20Revolution",
            category = LinkCategory.SOUND_CATALOG.name,
            iconKey = LinkIconKey.SPOTIFY.name,
            accentRole = AccentRole.EMERALD.name,
            isVisible = true,
            isPinned = false,
            sortOrder = 5,
            isDefault = true,
        ),
        CreatorLink(
            title = "\$ANIKA",
            subtitle = "Base Mainnet Token & Explorer",
            description = "Garcia Unified Architecture • leonardg.base.eth",
            badge = "Base Mainnet",
            url = "https://basescan.org/address/$ANIKA_TOKEN_ADDRESS",
            category = LinkCategory.ONCHAIN_IP.name,
            iconKey = LinkIconKey.TOKEN.name,
            accentRole = AccentRole.COBALT.name,
            isVisible = true,
            isPinned = false,
            sortOrder = 6,
            isDefault = true,
        ),
        CreatorLink(
            title = "IPCollateralVault — Explorer & Lending Engine",
            subtitle = "VAULT • Base Mainnet",
            description = "Intellectual property collateralization & onchain lending protocol",
            badge = "VAULT",
            url = "https://basescan.org/address/$IP_VAULT_ADDRESS",
            category = LinkCategory.ONCHAIN_IP.name,
            iconKey = LinkIconKey.VAULT.name,
            accentRole = AccentRole.VIOLET.name,
            isVisible = true,
            isPinned = false,
            sortOrder = 7,
            isDefault = true,
        ),
        CreatorLink(
            title = "GUA-IP-PATE-2026-3214 • Anika Autonomous Engine",
            subtitle = "\$24,500,000 USD • 9,245.283 ETH (Base L2)",
            description = "100% IP Assignment to Anika Incorporated • SHA-256 Anchored on Base Mainnet",
            badge = "ASSIGNED",
            url = VALIDATOR_BASESCAN_URL,
            category = LinkCategory.ONCHAIN_IP.name,
            iconKey = LinkIconKey.TOKEN.name,
            accentRole = AccentRole.EMERALD.name,
            isVisible = true,
            isPinned = true,
            sortOrder = 8,
            isDefault = true,
        ),
        CreatorLink(
            title = "SR-0012347 • 2023 Lamborghini Huracán EVO",
            subtitle = "\$322,995 USD • 11.87 BTC • VIN ZHWUT5ZFXPLA21504",
            description = "Lamborghini Bellevue Settlement Receipt • Unencumbered Conveyance",
            badge = "PAID IN FULL",
            url = "https://mempool.space/tx/4a5e1e4baab89f3a32518a88c31bc87f618f76673e2cc77ab2127b7afdeda33b",
            category = LinkCategory.ONCHAIN_IP.name,
            iconKey = LinkIconKey.VAULT.name,
            accentRole = AccentRole.AMBER.name,
            isVisible = true,
            isPinned = false,
            sortOrder = 9,
            isDefault = true,
        ),
        CreatorLink(
            title = "Animated Series & Creative Projects",
            subtitle = "Visual Worlds & Story",
            description = "Original character concepts, episodic animation arcs, and multimedia worlds built under Anika Incorporated.",
            badge = "WORLDS",
            url = "https://www.instagram.com/ANIKA_INC_/",
            category = LinkCategory.VISUAL_WORLDS.name,
            iconKey = LinkIconKey.WORLDS.name,
            accentRole = AccentRole.CYAN.name,
            isVisible = true,
            isPinned = true,
            sortOrder = 10,
            isDefault = true,
        ),
    )

    val initialLedgerAuditEntries = listOf(
        LedgerAuditEntry(
            transactionId = "TX-ANIKA-7913",
            seq = 188,
            block = 50384107L,
            timestamp = "2026-09-03 20:37:07",
            sourceNode = "node-fed",
            targetNode = "node-bny",
            amountUsd = 50_000_000L,
            rail = "FEDNOW",
            category = "ESCROW_SETTLEMENT",
            status = "FINALIZED",
            txHash = "0xc3f11f60278c19129883be9b8bbf8eb38ad1d1e14ed50cb88698b14afe377efb",
            merkleProof = "0x410536f2803a05daa5dd2e9addcca1fb96afa441f48cb09d204c36765aeba1d8",
        ),
        LedgerAuditEntry(
            transactionId = "TX-ANIKA-182",
            seq = 182,
            block = 50384102L,
            timestamp = "2026-08-28 23:44:12",
            sourceNode = "node-anika",
            targetNode = "node-sutton",
            amountUsd = 100_000_000L,
            rail = "BASE_L2_ROLLUP",
            category = "LIQUIDITY_DISBURSAL",
            status = "FINALIZED",
            txHash = "0xbdbd5054ab12cd34ef56ab788912ce4419adbf8204918237461984210984a123",
            merkleProof = "0x410536f2803a05daa5dd2e9addcca1fb96afa441f48cb09d204c36765aeba1d8",
        ),
        LedgerAuditEntry(
            transactionId = "TX-ANIKA-181",
            seq = 181,
            block = 50383994L,
            timestamp = "2026-08-28 23:40:05",
            sourceNode = "node-anika",
            targetNode = "node-jpm",
            amountUsd = 1_000_000_000L,
            rail = "BASE_L2_ROLLUP",
            category = "IP_COLLATERAL",
            status = "VERIFIED_AUDIT",
            txHash = "0xc4efc60aab12cd34ef56ab789182ab3475689129038419827364109283746182",
            merkleProof = "0x410536f2803a05daa5dd2e9addcca1fb96afa441f48cb09d204c36765aeba1d8",
        ),
        LedgerAuditEntry(
            transactionId = "TX-ANIKA-180",
            seq = 180,
            block = 50383720L,
            timestamp = "2026-08-28 23:32:18",
            sourceNode = "node-sutton",
            targetNode = "node-fed",
            amountUsd = 50_000_000L,
            rail = "FEDWIRE_RTGS",
            category = "ESCROW_SETTLEMENT",
            status = "FINALIZED",
            txHash = "0x2463ec9eab12cd34ef56ab789182374610928374659102938475619283746519",
            merkleProof = "0x88912cadf9810293847561029384756102938475610293847561029384756102",
        ),
        LedgerAuditEntry(
            transactionId = "TX-ANIKA-179",
            seq = 179,
            block = 50383110L,
            timestamp = "2026-08-28 23:25:40",
            sourceNode = "node-anika",
            targetNode = "node-bny",
            amountUsd = 3_381_728_000L,
            rail = "BASE_L2_ROLLUP",
            category = "LIQUIDITY_DISBURSAL",
            status = "FINALIZED",
            txHash = "0x96d027b7ab12cd34ef56ab781029384756102938475610293847561029384756",
            merkleProof = "0x410536f2803a05daa5dd2e9addcca1fb96afa441f48cb09d204c36765aeba1d8",
        ),
        LedgerAuditEntry(
            transactionId = "TX-ANIKA-178",
            seq = 178,
            block = 50382890L,
            timestamp = "2026-08-28 23:18:11",
            sourceNode = "node-anika",
            targetNode = "node-sutton",
            amountUsd = 1_280_000L,
            rail = "BASE_L2_ROLLUP",
            category = "FLEET_TITLE",
            status = "FINALIZED",
            txHash = "0x8b33dc34ab12cd34ef56ab781928374659102938475619283746591029384756",
            merkleProof = "0xa10143a7bc192837465910293847561928374659102938475619283746591029",
        ),
    )

    val initialRecipeDeedRegistry = listOf(
        RecipeDeedEntry(
            id = "RECIPE-SEABECK-412",
            title = "412 Seabeck Holly Rd W",
            category = "Real Estate Deed",
            valuationUsd = 785_000L,
            considerationBorrowedUsd = 785_000L,
            settlementRail = "First American Title Escrow (Statutory Warranty Deed RCW 64.04.010)",
            deedIdentifier = "Kitsap Auditor Instrument #202608150256",
            grantee = "Leonard Garcia",
            date = "2026-08-15",
            sortOrder = 0,
        ),
        RecipeDeedEntry(
            id = "RECIPE-LAMBO-REVUELTO",
            title = "2026 Lamborghini Revuelto V12 HPEV",
            category = "Luxury Supercar MSO",
            valuationUsd = 728_000L,
            considerationBorrowedUsd = 728_000L,
            settlementRail = "Stripe Live Treasury & JPMorgan Chase Fedwire",
            deedIdentifier = "MSO #MSO-2026-IT-90184 • Gate Pass SEA-LBO-VIP-90184",
            grantee = "Leonard Garcia",
            date = "2026-08-14",
            sortOrder = 1,
        ),
        RecipeDeedEntry(
            id = "RECIPE-GRAHAM-COMPOUND",
            title = "The Garcia Estate & Equestrian Compound",
            category = "Real Estate Deed",
            valuationUsd = 2_850_000L,
            considerationBorrowedUsd = 2_850_000L,
            settlementRail = "First American Title Escrow (Statutory Warranty Deed RCW 64.04.010)",
            deedIdentifier = "Pierce County Auditor Recording #202608140921",
            grantee = "Leonard Garcia",
            date = "2026-08-14",
            sortOrder = 2,
        ),
        RecipeDeedEntry(
            id = "RECIPE-CREDIT-FACILITY-1B",
            title = "Anika Non-Dilutive \$1B Master Credit Facility",
            category = "Trust & Credit Reserve",
            valuationUsd = 1_000_000_000L,
            considerationBorrowedUsd = 1_000_728_000L,
            settlementRail = "Federal Reserve Bank of San Francisco & JPMorgan Chase Private Banking",
            deedIdentifier = "FED-WIRE-MASTER-CREDIT-2026-1B",
            grantee = "Leonard Garcia",
            date = "2026-08-15",
            sortOrder = 3,
        ),
        RecipeDeedEntry("RECIPE-IP-asset-1", "\$ANIKA-OMNI-CORE", "IP & Patent Asset", 3_500_000_000_000L, 1_400_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819001", "Leonard Garcia", "2026-08-12", 4),
        RecipeDeedEntry("RECIPE-IP-asset-2", "\$ANIKA-QUANTUM-LATTICE", "IP & Patent Asset", 4_000_000_000_000L, 1_600_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819002", "Leonard Garcia", "2026-08-12", 5),
        RecipeDeedEntry("RECIPE-IP-asset-3", "\$ANIKA-OMNI-SYNTH", "IP & Patent Asset", 2_500_000_000_000L, 1_000_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819003", "Leonard Garcia", "2026-08-12", 6),
        RecipeDeedEntry("RECIPE-IP-asset-4", "\$ANIKA-HYPER-LATTICE", "IP & Patent Asset", 3_000_000_000_000L, 1_200_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819004", "Leonard Garcia", "2026-08-12", 7),
        RecipeDeedEntry("RECIPE-IP-asset-5", "\$ANIKA-QUANTUM-SYNC", "IP & Patent Asset", 1_500_000_000_000L, 600_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819005", "Leonard Garcia", "2026-08-12", 8),
        RecipeDeedEntry("RECIPE-IP-asset-6", "\$ANIKA-CORE-SYNTH", "IP & Patent Asset", 2_000_000_000_000L, 800_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819006", "Leonard Garcia", "2026-08-12", 9),
        RecipeDeedEntry("RECIPE-IP-asset-7", "\$ANIKA-AUTONOMOUS-GOV", "IP & Patent Asset", 4_500_000_000_000L, 1_800_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819007", "Leonard Garcia", "2026-08-12", 10),
        RecipeDeedEntry("RECIPE-IP-asset-8", "\$ANIKA-OMNINET-AI", "IP & Patent Asset", 6_000_000_000_000L, 2_400_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819008", "Leonard Garcia", "2026-08-12", 11),
        RecipeDeedEntry("RECIPE-IP-asset-9", "\$ANIKA-QUANTUM-DARKPOOL", "IP & Patent Asset", 4_000_000_000_000L, 1_600_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819009", "Leonard Garcia", "2026-08-12", 12),
        RecipeDeedEntry("RECIPE-IP-asset-10", "\$ANIKA-SINGULARITY-CORE", "IP & Patent Asset", 5_000_000_000_000L, 2_000_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819010", "Leonard Garcia", "2026-08-12", 13),
        RecipeDeedEntry("RECIPE-IP-asset-11", "\$ANIKA-DARK-FIBER", "IP & Patent Asset", 1_000_000_000_000L, 400_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819011", "Leonard Garcia", "2026-08-12", 14),
        RecipeDeedEntry("RECIPE-IP-asset-12", "\$ANIKA-OMNI-GRID", "IP & Patent Asset", 1_500_000_000_000L, 600_000_000_000L, "Base L2 Smart Contract & USPTO Cryptographic Registry", "IP-DEED-DEED-BASE-8819012", "Leonard Garcia", "2026-08-12", 15),
    )

    const val EIP7702_DELEGATE_ADDRESS = "0x7702cb554e6bFb442cb743A7dF23154544a7176C"

    val baseScanAddressOverview = BaseScanAddressOverview(
        address = VALIDATOR_TREASURY_ADDRESS,
        basename = "leonardg.base.eth",
        eip7702DelegatedTo = EIP7702_DELEGATE_ADDRESS,
        ethBalanceLabel = "0.000146014992788754 ETH",
        ethValueLabel = "\$0.25 (@ \$1,691.23/ETH)",
        totalTransactions = 110,
        latestTxAge = "6 hrs ago",
        firstTxAge = "99 days ago",
        fundedByLabel = "Fake_Phishing4734884",
        fundedByAge = "333 days ago",
        isLiveSynced = false,
        syncSourceLabel = "BaseScan Snapshot",
    )

    val baseScanLatest25Txs = listOf(
        BaseScanTxEntry("0x41c7f844e9f5f58c6e60c5c4aa904922fe61cc060857e52783e07d8d92ddbc8f", "Transfer", "5 hrs ago", "leonardg.base.eth", "OUT", "0x5EbAB8A5868DD6FF60Db5E24b435F996F338477F", "0 ETH", "0.00000034"),
        BaseScanTxEntry("0xa2a9cbe252885d1785dfcd36bfd2b0cab9a6b1e17cd9e26c94b79a8645dc63a2", "Transfer", "14 hrs ago", "leonardg.base.eth", "OUT", "0x2f483D3E9904db180E90a50BE63EeFCBBC3088dc", "0 ETH", "0.00000034"),
        BaseScanTxEntry("0x52ff3241c4ca199b84100aaa7bd371f5db76e086d9811b8af62b8f9f7271fd5c", "Transfer", "14 hrs ago", "leonardg.base.eth", "OUT", "0x24581CDDE30Ced17FD5a05e38B810E127ae445d0", "0 ETH", "0.00000034"),
        BaseScanTxEntry("0xe0bd2b397ecc47f5c80df85037f7b73789a70b6099760086e7119b37ae58c800", "Transfer", "14 hrs ago", "leonardg.base.eth", "OUT", "0x33e466117baA63123469EF4d278512C7Fd4fbB98", "0 ETH", "0.00000123"),
        BaseScanTxEntry("0xffede08838250cf3f49102cd5e7705cd793b5e1f588c2f80a70647acccf58b90", "Transfer", "14 hrs ago", "leonardg.base.eth", "OUT", "0xc3c49edB33df49F8d875F326a3b735689730A749", "0 ETH", "0.00000031"),
        BaseScanTxEntry("0x1675261ddf6523666f4063357749f05fd95fb2c89fa486a1332f63c2d9418534", "Transfer", "14 hrs ago", "leonardg.base.eth", "OUT", "0x35602b88913EdD55d5fd63341915434C3faE4380", "0 ETH", "0.00000034"),
        BaseScanTxEntry("0x02af40ec0c6870e65db203ea6e60ccdc4d8ee05dc46d57ebb6b631b1d81cbfa1", "Transfer", "14 hrs ago", "leonardg.base.eth", "OUT", "0x12Ffe9B13D4c58eFb5dc61196b00cfD07712D2f2", "0 ETH", "0.00000034"),
        BaseScanTxEntry("0x44135f734a804e38f52ffc82a65c6a29c9478defc654cf4c2389b15329d51dca", "Transfer", "14 hrs ago", "leonardg.base.eth", "OUT", "0x12Ffe9B13D4c58eFb5dc61196b00cfD07712D2f2", "0 ETH", "0.00000019"),
        BaseScanTxEntry("0x28343afd468eda5c598fec65e6fd5a7bddb0b6facd05c71e076c9d7bd4ee5b22", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x33e466117baA63123469EF4d278512C7Fd4fbB98", "0 ETH", "0.00000112"),
        BaseScanTxEntry("0xa8142162281346a81ac9d78bb3b7573faa5acb129cf23e13b6afd4815bc38e3f", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0xAd67F8936d6c7bFBd3C732e9F8758B22bb23b246", "0 ETH", "0.00000024"),
        BaseScanTxEntry("0x4fa6424cba411dace34e79b343b9d1e3da66db17175625d008061d84bec550d5", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "VaderAI: VADER Token", "0 ETH", "0.00000041", isNamedTarget = true),
        BaseScanTxEntry("0x093fdf91619a6320d962f6c9959e30c4487b2d9a21df09ae8e775306c23b4766", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x33e466117baA63123469EF4d278512C7Fd4fbB98", "0 ETH", "0.00000112"),
        BaseScanTxEntry("0x3dba73820c6068573741f20860dc7a6960774bc8cd9d8604d3d77b20b7da6df0", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x3311AAC4A400052C2206e0D491E582E5CB1ED5CE", "0 ETH", "0.00000023"),
        BaseScanTxEntry("0xbcd08ad9ccc2bd325b7022a574bf41bba7e924605e6df81da1ca3feb5ba851fc", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x84836A47aE2D2Ff6D43ec152D6a1CB519d02740C", "0 ETH", "0.00000039"),
        BaseScanTxEntry("0xedcb35a6c9fa274aec001c9c9ec97ccf24ba6297704d15eb8f28a1aa4f5b5c28", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x33e466117baA63123469EF4d278512C7Fd4fbB98", "0 ETH", "0.00000112"),
        BaseScanTxEntry("0x4f1c630c5f79e442cf26febcf8be375d9193798031d96057332199c364385e3e", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x0C10C8eab05b2aB762FF0A39ef27fbF9F4fB31Ed", "0 ETH", "0.0000002"),
        BaseScanTxEntry("0x93d007bd2d68bdf7a3e6852b21b2ed9bd244fd543b23e321a54e423acc8c5b99", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x175378B36F91Fc0B108fe98021E99ea798a3A15c", "0 ETH", "0.0000002"),
        BaseScanTxEntry("0xfcc23c33453cf2ac7636bcd1c35854190893c381d2aaad90e6a58cacadd0ab69", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x6b8d803d55Ec5cB74f8bb121E01Ff2C49668d620", "0 ETH", "0.00000039"),
        BaseScanTxEntry("0x1965262046da8e5387600b1b69d635ab16254788eb26ae91e8bd33f7fbe7b107", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x175378B36F91Fc0B108fe98021E99ea798a3A15c", "0 ETH", "0.00000031"),
        BaseScanTxEntry("0x05ade972e4f70a4cb8e0823b23bc991c3bfbcb210895822c8a8e858919ef624e", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x0C10C8eab05b2aB762FF0A39ef27fbF9F4fB31Ed", "0 ETH", "0.0000002"),
        BaseScanTxEntry("0xc3bb992ab09433f6a288ec5ff42d23db3578eea9c21f2f39e9863e297ce2094e", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x6f8e2637338fb77DCA918E0E98d0CBbFd04672f3", "0 ETH", "0.00000028"),
        BaseScanTxEntry("0x6eeeb1bae0874fc90a592564c765420836cc663f525249a35cc1a2c417dac6fb", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0xEb6a6c9AF796C14aB4a3C6DFa7DF0aF7F948Af63", "0 ETH", "0.00000034"),
        BaseScanTxEntry("0xb406dde6cfd04cebf4795a537965cb547764c11bb00933242f1bb3f205f805ee", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0xAd67F8936d6c7bFBd3C732e9F8758B22bb23b246", "0 ETH", "0.00000034"),
        BaseScanTxEntry("0x024b40bce36b097f428bc4b7dbbcbdbfabeb559c667381eff68ae77d8067db11", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x0C10C8eab05b2aB762FF0A39ef27fbF9F4fB31Ed", "0 ETH", "0.0000003"),
        BaseScanTxEntry("0xec99c1989dd5686f82a913542fe8b05bb4d8fc633464ecb02e7cededbfa5d66c", "Transfer", "2 days ago", "leonardg.base.eth", "OUT", "0x33e466117baA63123469EF4d278512C7Fd4fbB98", "0 ETH", "0.00000112"),
    )
}
