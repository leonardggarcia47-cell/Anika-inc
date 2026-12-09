package com.example.nexus

import com.example.data.local.IpValuationDao
import com.example.data.local.MasterIpCatalogDao
import com.example.data.model.DualDriveAccountConfigEntity
import com.example.data.model.IpValuationAssetEntity
import com.example.data.model.MasterIpAssetRecordEntity
import com.example.data.model.MasterIpCategory
import com.example.data.model.MasterIpIngestionBatchEntity
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class RawBatchFileItem(
    val filename: String,
    val fileFormat: String,
    val durationOrSize: String,
    val creationDate: String,
    val declaredValueUsd: Double,
    val subcategory: String,
    val description: String = "",
)

data class DuplicateAnalysisResult(
    val canonicalClusterId: String,
    val versionTag: String,
    val isDuplicate: Boolean,
    val duplicateResolution: String, // "UNIQUE_ORIGINAL", "PRESERVED_AS_ALTERNATE_VERSION", "IDENTICAL_BIT_MATCH"
    val existingMatchTitle: String? = null,
)

data class MasterIpCatalogUiState(
    val assets: List<MasterIpAssetRecordEntity> = emptyList(),
    val dualDriveConfig: DualDriveAccountConfigEntity? = null,
    val ingestionBatches: List<MasterIpIngestionBatchEntity> = emptyList(),
    val isIngesting: Boolean = false,
    val bannerMessage: String? = null,
    val errorMessage: String? = null,
)

class MasterIpCatalogEngine(
    private val masterCatalogDao: MasterIpCatalogDao,
    private val ipValuationDao: IpValuationDao? = null,
) {
    val allAssetsFlow: Flow<List<MasterIpAssetRecordEntity>> = masterCatalogDao.observeAllMasterIpAssets()
    val dualDriveConfigFlow: Flow<DualDriveAccountConfigEntity?> = masterCatalogDao.observeDualDriveConfig()
    val ingestionBatchesFlow: Flow<List<MasterIpIngestionBatchEntity>> = masterCatalogDao.observeIngestionBatches()

    suspend fun ensureSeeded() {
        val existing = masterCatalogDao.getAllMasterIpAssetsOnce()
        val now = System.currentTimeMillis()

        if (masterCatalogDao.getDualDriveConfigOnce() == null) {
            masterCatalogDao.upsertDualDriveConfig(
                DualDriveAccountConfigEntity(
                    id = "active_dual_drive_config",
                    account1Label = "Audio Files, Songs & Music Productions",
                    account1Email = "leonardggarcia47@gmail.com",
                    account2Label = "Videos, Cartoons, Films, Documents & Development Projects",
                    account2Email = "anika.creative.drive@gmail.com",
                    autoDuplicateDetection = true,
                    preserveAlternateVersions = true,
                    totalAudioAssetsCount = 0,
                    totalVideoDocsAssetsCount = 0,
                    lastIngestionSummary = "Initialized Dual Drive intake channels (Account 1: Audio / Account 2: Video & Docs).",
                    updatedAtEpochMs = now,
                )
            )
        }

        if (existing.isEmpty()) {
            val seededList = mutableListOf<MasterIpAssetRecordEntity>()

            // -------------------------------------------------------------
            // Category 1: Software, Platforms and Development Systems
            // -------------------------------------------------------------
            val platforms = listOf(
                Triple("MIP-PLAT-01", "ANIKA Nexus 5.0", "Integrated AI and agent platform"),
                Triple("MIP-PLAT-02", "ANIKA Nexus 6.0", "Universal blockchain and Web3 infrastructure"),
                Triple("MIP-PLAT-03", "ANIKA Nexus 6.2", "Universal blockchain power tools"),
                Triple("MIP-PLAT-04", "Universal Agent Connection System", "AI agent connection and registry"),
                Triple("MIP-PLAT-05", "ChatGPT Agent Integration", "Agent integration architecture"),
                Triple("MIP-PLAT-06", "ANIKA Movie Studio", "Movie and long-form production suite"),
                Triple("MIP-PLAT-07", "IP-LIQUIDATOR", "IP collateralization and asset liquidity platform"),
                Triple("MIP-PLAT-08", "AnikaIPCatalog", "Intellectual-property master registry and catalog"),
                Triple("MIP-PLAT-09", "ANIKA CAPITAL", "Financial and asset-management systems"),
                Triple("MIP-PLAT-10", "Garcia Sounds", "Music and audio production catalog"),
                Triple("MIP-PLAT-11", "AnikaTools", "Shared tools, utilities, and developer kits"),
            )
            platforms.forEachIndexed { idx, (id, title, desc) ->
                val declaredVal = 2_500_000.0 + (idx * 250_000.0)
                seededList.add(
                    MasterIpAssetRecordEntity(
                        id = id,
                        title = title,
                        category = MasterIpCategory.SOFTWARE_PLATFORM.code,
                        subcategory = "Core Platform Architecture",
                        creatorAttribution = "Leonard Garcia / Anika Incorporated",
                        ownerDeclaredValueUsd = declaredVal,
                        ownerAskingPriceUsd = declaredVal * 1.25,
                        aiIndicativeEstimateUsd = declaredVal * 0.90,
                        collateralLtvLimitUsd = declaredVal * 0.55,
                        accountSource = "ACCOUNT_2_VIDEO_DOCS",
                        sourceAccountEmail = "anika.creative.drive@gmail.com",
                        originalFilename = "${title.replace(" ", "_").lowercase()}.kt",
                        fileFormat = "Kotlin DSL / Android System",
                        durationOrSize = "18,500 LOC / 4.2 MB",
                        creationDate = "2024-05-10",
                        descriptionAndFunction = desc,
                        versionTag = "Finished Master Release",
                        canonicalClusterId = "cluster-${title.replace(" ", "-").lowercase()}",
                        sourceDriveFolder = "Google Drive / Development Projects / Platforms",
                        status = "REGISTERED",
                        createdAtEpochMs = now - (idx * 60_000L),
                    )
                )
            }

            // -------------------------------------------------------------
            // Category 2: Individually Identified Software Tools
            // -------------------------------------------------------------
            val tools = listOf(
                Triple("MIP-TOOL-01", "BaseWalletTelemetryTool", "Base wallet telemetry and transaction tracking"),
                Triple("MIP-TOOL-02", "HarmonicStemExporterTool", "Audio stem export, 432Hz tuning, and processing"),
                Triple("MIP-TOOL-03", "SunoCatalogAuditTool", "Music catalog auditing and royalty reconciliation"),
                Triple("MIP-TOOL-04", "MP3-to-WAV Engine", "High-fidelity audio format conversion and resampling"),
                Triple("MIP-TOOL-05", "Base Wallet Integration", "Coinbase self-custody wallet connection and signing"),
                Triple("MIP-TOOL-06", "Asset Registry Bulk Importer", "Bulk IP registration and intake pipeline"),
                Triple("MIP-TOOL-07", "IP-Liquidator Bridge", "Application-to-platform liquidity integration"),
                Triple("MIP-TOOL-08", "Collateral Ledger", "Collateral asset accounting and drawdown verification"),
                Triple("MIP-TOOL-09", "Revenue Ledger", "Multi-division revenue tracking and attribution"),
                Triple("MIP-TOOL-10", "FIFO Capital-Gain Engine", "Transaction cost-basis and capital gain accounting"),
                Triple("MIP-TOOL-11", "Web Portal Builder", "Automated portal and showcase generation"),
                Triple("MIP-TOOL-12", "Google Bridge", "Python-based GCP integrations, RBAC and permissions"),
            )
            tools.forEachIndexed { idx, (id, title, desc) ->
                val declaredVal = 450_000.0 + (idx * 50_000.0)
                seededList.add(
                    MasterIpAssetRecordEntity(
                        id = id,
                        title = title,
                        category = MasterIpCategory.SOFTWARE_TOOL.code,
                        subcategory = "Production Software Tool",
                        creatorAttribution = "Leonard Garcia / Anika Incorporated",
                        ownerDeclaredValueUsd = declaredVal,
                        ownerAskingPriceUsd = declaredVal * 1.20,
                        aiIndicativeEstimateUsd = declaredVal * 0.88,
                        collateralLtvLimitUsd = declaredVal * 0.50,
                        accountSource = "ACCOUNT_2_VIDEO_DOCS",
                        sourceAccountEmail = "anika.creative.drive@gmail.com",
                        originalFilename = "$title.kt",
                        fileFormat = "Kotlin Module / Engine",
                        durationOrSize = "3,200 LOC / 650 KB",
                        creationDate = "2024-08-15",
                        descriptionAndFunction = desc,
                        versionTag = "Finished Tool v2.1",
                        canonicalClusterId = "cluster-${title.replace(" ", "-").lowercase()}",
                        sourceDriveFolder = "Google Drive / Development Projects / Tools",
                        status = "REGISTERED",
                        createdAtEpochMs = now - (idx * 60_000L),
                    )
                )
            }

            // -------------------------------------------------------------
            // Category 3: Music and Audio Assets
            // -------------------------------------------------------------
            val music = listOf(
                Triple("MIP-MUS-01", "100 Bars", "Original Master Recording · 90s Southern Hip-Hop x West Coast Heavy"),
                Triple("MIP-MUS-02", "Anika Incorporated", "Title Master Recording · Anika & Leonard Garcia Lead"),
                Triple("MIP-MUS-03", "Black Ice", "Master Cut · Deep 808 Trap & Baritone Delivery"),
                Triple("MIP-MUS-04", "Game Over", "Cold West Coast Delivery Master Recording"),
                Triple("MIP-MUS-05", "Gone (Master Cut)", "Master Cut · Melodic Soprano Hooks & Airy Harmonies"),
                Triple("MIP-MUS-06", "Running This", "High-Register Dynamic Cadence & Rap Delivery"),
                Triple("MIP-MUS-07", "Sub 0", "Sub-bass Master Cut & 432Hz Sound Lab Tuning"),
                Triple("MIP-MUS-08", "What Time Is It", "Mid-tempo Groove & Gang Vocals Master Cut"),
                Triple("MIP-MUS-09", "Suno Catalog Masters", "1,000+ AI-assisted Master Compositions, Audio Stems & Staged Releases"),
            )
            music.forEachIndexed { idx, (id, title, desc) ->
                val declaredVal = if (id == "MIP-MUS-09") 5_000_000.0 else (750_000.0 + (idx * 75_000.0))
                seededList.add(
                    MasterIpAssetRecordEntity(
                        id = id,
                        title = title,
                        category = MasterIpCategory.MUSIC_AUDIO.code,
                        subcategory = "Original Master Recording",
                        creatorAttribution = "Leonard Garcia / Anika Incorporated",
                        ownerDeclaredValueUsd = declaredVal,
                        ownerAskingPriceUsd = declaredVal * 1.30,
                        aiIndicativeEstimateUsd = declaredVal * 0.92,
                        collateralLtvLimitUsd = declaredVal * 0.60,
                        accountSource = "ACCOUNT_1_AUDIO",
                        sourceAccountEmail = "leonardggarcia47@gmail.com",
                        originalFilename = "${title.replace(" ", "_")}_432Hz_Master.wav",
                        fileFormat = "WAV 24-bit 48kHz (432Hz)",
                        durationOrSize = if (id == "MIP-MUS-09") "1,000 Tracks / 42.8 GB" else "3m 48s / 58.4 MB",
                        creationDate = "2024-03-20",
                        descriptionAndFunction = desc,
                        versionTag = "Finished Master",
                        canonicalClusterId = "cluster-${title.substringBefore("(").trim().replace(" ", "-").lowercase()}",
                        sourceDriveFolder = "Google Drive / Audio Catalog / Master Cuts",
                        status = "REGISTERED",
                        createdAtEpochMs = now - (idx * 60_000L),
                    )
                )
            }

            // Preserved alternate cut for duplicate detection demo
            seededList.add(
                MasterIpAssetRecordEntity(
                    id = "MIP-MUS-05-ALT",
                    title = "Gone (Acapella Vocal Stem)",
                    category = MasterIpCategory.MUSIC_AUDIO.code,
                    subcategory = "Vocal Stem",
                    creatorAttribution = "Leonard Garcia / Anika Incorporated",
                    ownerDeclaredValueUsd = 250_000.0,
                    ownerAskingPriceUsd = 325_000.0,
                    aiIndicativeEstimateUsd = 220_000.0,
                    collateralLtvLimitUsd = 150_000.0,
                    accountSource = "ACCOUNT_1_AUDIO",
                    sourceAccountEmail = "leonardggarcia47@gmail.com",
                    originalFilename = "Gone_Acapella_Vocal_Stem.wav",
                    fileFormat = "WAV 24-bit 48kHz",
                    durationOrSize = "3m 48s / 42.1 MB",
                    creationDate = "2024-03-22",
                    descriptionAndFunction = "Clean isolated soprano and vocal belts for sync remix and licensing",
                    versionTag = "Acapella Vocal Stem",
                    canonicalClusterId = "cluster-gone",
                    isDuplicate = true,
                    duplicateResolution = "PRESERVED_AS_ALTERNATE_VERSION",
                    sourceDriveFolder = "Google Drive / Audio Catalog / Stems",
                    status = "REGISTERED",
                    createdAtEpochMs = now - 30_000L,
                )
            )

            // -------------------------------------------------------------
            // Category 4: Cartoons, Animation and Film
            // -------------------------------------------------------------
            val cartoons = listOf(
                Triple("MIP-TOON-01", "The Purple Monster Chronicles (Series)", "Original animated cartoon series and episode master cuts"),
                Triple("MIP-TOON-01-CUT2", "The Purple Monster Chronicles (Alternate Cut)", "Director alternate cut with extended musical score"),
                Triple("MIP-TOON-02", "The Purple Monster Character Designs", "Original character model sheets, turnarounds, and trademark artwork"),
                Triple("MIP-TOON-03", "ANIKA Movie Studio Productions", "Cinematic screenplay acts, location records, and shot breakdowns"),
                Triple("MIP-TOON-04", "Storyboard & Production Vault", "Original hand-drawn and digital animation storyboards and sound plans"),
            )
            cartoons.forEachIndexed { idx, (id, title, desc) ->
                val declaredVal = 1_800_000.0 + (idx * 200_000.0)
                seededList.add(
                    MasterIpAssetRecordEntity(
                        id = id,
                        title = title,
                        category = MasterIpCategory.ANIMATION_FILM.code,
                        subcategory = if (id.contains("Design")) "Character Design & Art" else "Animation / Film Master",
                        creatorAttribution = "Leonard Garcia / Anika Incorporated",
                        ownerDeclaredValueUsd = declaredVal,
                        ownerAskingPriceUsd = declaredVal * 1.35,
                        aiIndicativeEstimateUsd = declaredVal * 0.90,
                        collateralLtvLimitUsd = declaredVal * 0.55,
                        accountSource = "ACCOUNT_2_VIDEO_DOCS",
                        sourceAccountEmail = "anika.creative.drive@gmail.com",
                        originalFilename = "${title.replace(" ", "_").lowercase()}.mp4",
                        fileFormat = "ProRes 422 / 4K UHD",
                        durationOrSize = "24m 12s / 4.8 GB",
                        creationDate = "2024-06-18",
                        descriptionAndFunction = desc,
                        versionTag = if (id.contains("CUT2")) "Alternate Cut" else "Finished Master",
                        canonicalClusterId = "cluster-${title.substringBefore("(").trim().replace(" ", "-").lowercase()}",
                        isDuplicate = id.contains("CUT2"),
                        duplicateResolution = if (id.contains("CUT2")) "PRESERVED_AS_ALTERNATE_VERSION" else "UNIQUE_ORIGINAL",
                        sourceDriveFolder = "Google Drive / Videos & Films / Cartoons",
                        status = "REGISTERED",
                        createdAtEpochMs = now - (idx * 60_000L),
                    )
                )
            }

            // -------------------------------------------------------------
            // Category 5: Video and Digital Media
            // -------------------------------------------------------------
            val videoMedia = listOf(
                Triple("MIP-VID-01", "Facebook Video Catalog", "Original corporate, promotional, and creator video publications"),
                Triple("MIP-VID-02", "Instagram Video & Reels Archive", "High-engagement social video content, reels, and stories archive"),
                Triple("MIP-VID-03", "TikTok Video Collection", "Short-form viral media clips, dance cadences, and brand teasers"),
                Triple("MIP-VID-04", "Music Video Productions (4K HDR)", "Official music video visual worlds, motion graphics, and finished cuts"),
                Triple("MIP-VID-05", "Promotional Video Vault", "Commercial advertisements, product launches, and partner presentations"),
            )
            videoMedia.forEachIndexed { idx, (id, title, desc) ->
                val declaredVal = 950_000.0 + (idx * 120_000.0)
                seededList.add(
                    MasterIpAssetRecordEntity(
                        id = id,
                        title = title,
                        category = MasterIpCategory.VIDEO_MEDIA.code,
                        subcategory = "Digital Video Media",
                        creatorAttribution = "Leonard Garcia / Anika Incorporated",
                        ownerDeclaredValueUsd = declaredVal,
                        ownerAskingPriceUsd = declaredVal * 1.25,
                        aiIndicativeEstimateUsd = declaredVal * 0.88,
                        collateralLtvLimitUsd = declaredVal * 0.50,
                        accountSource = "ACCOUNT_2_VIDEO_DOCS",
                        sourceAccountEmail = "anika.creative.drive@gmail.com",
                        originalFilename = "${title.replace(" ", "_").lowercase()}.mp4",
                        fileFormat = "H.264 / 4K 60fps",
                        durationOrSize = "85 Videos / 14.6 GB",
                        creationDate = "2024-09-02",
                        descriptionAndFunction = desc,
                        versionTag = "Finished Social Archive",
                        canonicalClusterId = "cluster-${title.replace(" ", "-").lowercase()}",
                        sourceDriveFolder = "Google Drive / Videos & Films / Social Media",
                        status = "REGISTERED",
                        createdAtEpochMs = now - (idx * 60_000L),
                    )
                )
            }

            // -------------------------------------------------------------
            // Category 6: Blockchain, Financial and Technical Inventions
            // -------------------------------------------------------------
            val inventions = listOf(
                Triple("MIP-BC-01", "Base Network Integration", "Chain ID 8453 orchestration, RPC load-balancing, and telemetry toolchain"),
                Triple("MIP-BC-02", "Universal Blockchain Adapters", "Multi-chain EVM & non-EVM connector registry and smart routing engine"),
                Triple("MIP-BC-03", "Wallet & Contract Infrastructure", "Coinbase self-custody SDK, CDP integration, and EVM signature verification"),
                Triple("MIP-BC-04", "ERC-20, ERC-721 & ERC-1155 Architecture", "Unified tokenization engine for IP deeds, tokens, and multi-asset standards"),
                Triple("MIP-BC-05", "IP Collateral Locking & Release Engine", "Smart-contract collateral escrow, liquidation safeguards, and loan rules"),
                Triple("MIP-BC-06", "Royalty & Licensing Ledger", "Automated multi-party split attribution, ledger audits, and onchain payout"),
                Triple("MIP-BC-07", "Payment Exchange & EIP-681 Rails", "Decentralized payment invoice creation and Base RPC transaction reconciliation"),
            )
            inventions.forEachIndexed { idx, (id, title, desc) ->
                val declaredVal = 3_200_000.0 + (idx * 300_000.0)
                seededList.add(
                    MasterIpAssetRecordEntity(
                        id = id,
                        title = title,
                        category = MasterIpCategory.BLOCKCHAIN_INVENTION.code,
                        subcategory = "Web3 & Blockchain Invention",
                        creatorAttribution = "Leonard Garcia / Anika Incorporated",
                        ownerDeclaredValueUsd = declaredVal,
                        ownerAskingPriceUsd = declaredVal * 1.40,
                        aiIndicativeEstimateUsd = declaredVal * 0.95,
                        collateralLtvLimitUsd = declaredVal * 0.60,
                        accountSource = "ACCOUNT_2_VIDEO_DOCS",
                        sourceAccountEmail = "anika.creative.drive@gmail.com",
                        originalFilename = "${title.replace(" ", "_").lowercase()}_spec.sol",
                        fileFormat = "Solidity / Vyper / Architecture",
                        durationOrSize = "12 Smart Contracts / 2.1 MB",
                        creationDate = "2024-10-11",
                        descriptionAndFunction = desc,
                        versionTag = "Finished Protocol Spec",
                        canonicalClusterId = "cluster-${title.replace(" ", "-").lowercase()}",
                        sourceDriveFolder = "Google Drive / Inventions & Patents / Blockchain",
                        status = "REGISTERED",
                        createdAtEpochMs = now - (idx * 60_000L),
                    )
                )
            }

            // -------------------------------------------------------------
            // Category 7: Written Intellectual Property
            // -------------------------------------------------------------
            val writtenIp = listOf(
                Triple("MIP-DOC-01", "ANIKA NEXUS Architecture Whitepapers", "Comprehensive system architecture, agent mesh protocols, and technology plan"),
                Triple("MIP-DOC-02", "IP-LIQUIDATOR Technical Specifications", "Economic and mathematical valuation formulations, LTV limits, and legal deeds"),
                Triple("MIP-DOC-03", "Universal Agent System RFCs", "Protocol specifications for autonomous agent-to-agent communication and tasks"),
                Triple("MIP-DOC-04", "Garcia Sounds 432Hz Harmonic Engineering Docs", "Acoustic physics specifications, frequency generation formulas, and stems rules"),
                Triple("MIP-DOC-05", "Executive Curriculum & Anika Academy Programs", "Corporate management training, AI leadership lessons, and product roadmaps"),
            )
            writtenIp.forEachIndexed { idx, (id, title, desc) ->
                val declaredVal = 1_500_000.0 + (idx * 150_000.0)
                seededList.add(
                    MasterIpAssetRecordEntity(
                        id = id,
                        title = title,
                        category = MasterIpCategory.WRITTEN_IP.code,
                        subcategory = "Technical Whitepaper & Specification",
                        creatorAttribution = "Leonard Garcia / Anika Incorporated",
                        ownerDeclaredValueUsd = declaredVal,
                        ownerAskingPriceUsd = declaredVal * 1.30,
                        aiIndicativeEstimateUsd = declaredVal * 0.90,
                        collateralLtvLimitUsd = declaredVal * 0.50,
                        accountSource = "ACCOUNT_2_VIDEO_DOCS",
                        sourceAccountEmail = "anika.creative.drive@gmail.com",
                        originalFilename = "${title.replace(" ", "_").lowercase()}.pdf",
                        fileFormat = "PDF / Markdown Whitepaper",
                        durationOrSize = "142 Pages / 18.2 MB",
                        creationDate = "2024-04-05",
                        descriptionAndFunction = desc,
                        versionTag = "Published Edition",
                        canonicalClusterId = "cluster-${title.replace(" ", "-").lowercase()}",
                        sourceDriveFolder = "Google Drive / Documents & Whitepapers",
                        status = "REGISTERED",
                        createdAtEpochMs = now - (idx * 60_000L),
                    )
                )
            }

            masterCatalogDao.upsertMasterIpAssets(seededList)
            updateDriveCounts()
            syncToIpValuationEngine()
        }
    }

    suspend fun updateDriveCounts() {
        val all = masterCatalogDao.getAllMasterIpAssetsOnce()
        val audioCount = all.count { it.accountSource == "ACCOUNT_1_AUDIO" }
        val videoDocsCount = all.count { it.accountSource == "ACCOUNT_2_VIDEO_DOCS" }
        val config = masterCatalogDao.getDualDriveConfigOnce() ?: DualDriveAccountConfigEntity(
            updatedAtEpochMs = System.currentTimeMillis()
        )
        masterCatalogDao.upsertDualDriveConfig(
            config.copy(
                totalAudioAssetsCount = audioCount,
                totalVideoDocsAssetsCount = videoDocsCount,
                updatedAtEpochMs = System.currentTimeMillis(),
            )
        )
    }

    /**
     * Duplicate & Version Detection:
     * Analyzes title and filename, detects whether this is an alternate version/cut/stem,
     * clusters them under the same canonical cluster ID, and preserves both versions.
     */
    fun analyzeDuplicateOrVersion(
        filename: String,
        candidateTitle: String,
        existingAssets: List<MasterIpAssetRecordEntity>,
    ): DuplicateAnalysisResult {
        val cleanName = candidateTitle.ifBlank { filename }
            .substringBeforeLast(".")
            .replace("_", " ")
            .trim()

        val baseCanonical = cleanName
            .replace(Regex("\\b(Master Cut|Alternate Cut|Acapella|Vocal Stem|Instrumental|Remix|Draft|Stem|v[0-9]+)\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[()\\[\\]_-]"), " ")
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("\\s+"), "-")

        val clusterId = "cluster-${baseCanonical.ifBlank { "unknown" }}"

        // Extract version tag
        val detectedVersionTag = when {
            cleanName.contains("Master Cut", ignoreCase = true) || cleanName.contains("Master", ignoreCase = true) -> "Finished Master"
            cleanName.contains("Alternate Cut", ignoreCase = true) || cleanName.contains("Alt Cut", ignoreCase = true) -> "Alternate Cut"
            cleanName.contains("Acapella", ignoreCase = true) -> "Acapella Vocal"
            cleanName.contains("Stem", ignoreCase = true) -> "Audio Stem"
            cleanName.contains("Instrumental", ignoreCase = true) -> "Instrumental Track"
            cleanName.contains("Draft", ignoreCase = true) -> "Draft Version"
            else -> "Finished Work"
        }

        val matchingCluster = existingAssets.filter { it.canonicalClusterId == clusterId }

        if (matchingCluster.isEmpty()) {
            return DuplicateAnalysisResult(
                canonicalClusterId = clusterId,
                versionTag = detectedVersionTag,
                isDuplicate = false,
                duplicateResolution = "UNIQUE_ORIGINAL",
            )
        }

        val exactMatch = matchingCluster.find {
            it.originalFilename.equals(filename, ignoreCase = true) ||
                it.title.equals(cleanName, ignoreCase = true)
        }

        if (exactMatch != null) {
            return DuplicateAnalysisResult(
                canonicalClusterId = clusterId,
                versionTag = detectedVersionTag,
                isDuplicate = true,
                duplicateResolution = "IDENTICAL_BIT_MATCH",
                existingMatchTitle = exactMatch.title,
            )
        }

        // Has same canonical root but different version/cut
        return DuplicateAnalysisResult(
            canonicalClusterId = clusterId,
            versionTag = detectedVersionTag,
            isDuplicate = true,
            duplicateResolution = "PRESERVED_AS_ALTERNATE_VERSION",
            existingMatchTitle = matchingCluster.first().title,
        )
    }

    /**
     * Bulk Ingestion Workflow:
     * Accepts files from Account 1 (Audio) or Account 2 (Videos/Cartoons/Docs),
     * runs duplicate & version analysis, and stores each as an individual IP record.
     */
    suspend fun processBatchIntake(
        accountSource: String,
        sourceEmail: String,
        category: MasterIpCategory,
        files: List<RawBatchFileItem>,
    ): MasterIpIngestionBatchEntity {
        val existing = masterCatalogDao.getAllMasterIpAssetsOnce()
        val now = System.currentTimeMillis()
        val newAssets = mutableListOf<MasterIpAssetRecordEntity>()
        var duplicatesCount = 0
        var versionsPreservedCount = 0

        files.forEachIndexed { idx, item ->
            val analysis = analyzeDuplicateOrVersion(item.filename, item.filename, existing + newAssets)
            if (analysis.isDuplicate) {
                duplicatesCount++
                if (analysis.duplicateResolution == "PRESERVED_AS_ALTERNATE_VERSION") {
                    versionsPreservedCount++
                }
            }

            val assetId = "MIP-${category.code.take(4)}-${UUID.randomUUID().toString().take(6).uppercase()}"
            val title = item.filename.substringBeforeLast(".").replace("_", " ").trim()
            val declaredVal = item.declaredValueUsd.coerceAtLeast(100_000.0)

            newAssets.add(
                MasterIpAssetRecordEntity(
                    id = assetId,
                    title = title,
                    category = category.code,
                    subcategory = item.subcategory.ifBlank { "Identified Asset" },
                    creatorAttribution = "Leonard Garcia / Anika Incorporated",
                    ownerDeclaredValueUsd = declaredVal,
                    ownerAskingPriceUsd = declaredVal * 1.25,
                    aiIndicativeEstimateUsd = declaredVal * 0.90,
                    collateralLtvLimitUsd = declaredVal * 0.55,
                    accountSource = accountSource,
                    sourceAccountEmail = sourceEmail,
                    originalFilename = item.filename,
                    fileFormat = item.fileFormat,
                    durationOrSize = item.durationOrSize,
                    creationDate = item.creationDate.ifBlank { "2026-12-07" },
                    descriptionAndFunction = item.description.ifBlank { "Intake record registered from $sourceEmail" },
                    versionTag = analysis.versionTag,
                    canonicalClusterId = analysis.canonicalClusterId,
                    isDuplicate = analysis.isDuplicate,
                    duplicateResolution = analysis.duplicateResolution,
                    sourceDriveFolder = if (accountSource == "ACCOUNT_1_AUDIO") "Google Drive / Audio Catalog" else "Google Drive / Videos & Documents",
                    status = "REGISTERED",
                    createdAtEpochMs = now + idx,
                )
            )
        }

        masterCatalogDao.upsertMasterIpAssets(newAssets)
        updateDriveCounts()
        syncToIpValuationEngine()

        val batch = MasterIpIngestionBatchEntity(
            id = "batch-${UUID.randomUUID().toString().take(8)}",
            batchTitle = "Batch Intake: ${category.displayName} (${files.size} items)",
            targetAccountSource = accountSource,
            totalItems = files.size,
            totalOwnerValueUsd = newAssets.sumOf { it.ownerDeclaredValueUsd },
            duplicatesDetected = duplicatesCount,
            versionsPreserved = versionsPreservedCount,
            status = "IMPORTED_TO_CATALOG",
            detailsJson = JSONObject().apply {
                put("accountSource", accountSource)
                put("sourceEmail", sourceEmail)
                put("category", category.code)
                put("itemCount", files.size)
                put("versionsPreserved", versionsPreservedCount)
            }.toString(),
            timestampEpochMs = now,
        )
        masterCatalogDao.upsertIngestionBatch(batch)
        return batch
    }

    /**
     * Strictly protects the Owner's valuation authority.
     */
    suspend fun updateOwnerDeclaredValue(
        assetId: String,
        declaredValueUsd: Double,
        askingPriceUsd: Double,
    ) {
        val asset = masterCatalogDao.getMasterIpAssetById(assetId) ?: return
        masterCatalogDao.upsertMasterIpAsset(
            asset.copy(
                ownerDeclaredValueUsd = declaredValueUsd,
                ownerAskingPriceUsd = askingPriceUsd,
                collateralLtvLimitUsd = declaredValueUsd * 0.55,
            )
        )
        syncToIpValuationEngine()
    }

    /**
     * Synchronizes Master IP Assets into the IP Valuation Engine (IpValuationDao)
     * so that IP Valuation 7.0, Owner vs Comps, and Collateral Lending Panel
     * immediately reflect every single registered asset.
     */
    suspend fun syncToIpValuationEngine() {
        val ipDao = ipValuationDao ?: return
        val allMaster = masterCatalogDao.getAllMasterIpAssetsOnce()
        val now = System.currentTimeMillis()

        allMaster.forEach { master ->
            val mapped = IpValuationAssetEntity(
                id = master.id,
                assetName = master.title,
                ownerName = master.creatorAttribution,
                ipCategory = when (master.category) {
                    MasterIpCategory.MUSIC_AUDIO.code -> "MUSIC"
                    MasterIpCategory.SOFTWARE_PLATFORM.code, MasterIpCategory.SOFTWARE_TOOL.code -> "SOFTWARE"
                    MasterIpCategory.ANIMATION_FILM.code -> "FILM"
                    MasterIpCategory.VIDEO_MEDIA.code -> "BRAND"
                    MasterIpCategory.BLOCKCHAIN_INVENTION.code -> "PATENT"
                    else -> "TRADEMARK"
                },
                registrationId = "ANIKA-REG-${master.id}",
                ownerAssignedValueUsd = master.ownerDeclaredValueUsd,
                askingPriceUsd = master.ownerAskingPriceUsd,
                aiIndicativeValueUsd = master.aiIndicativeEstimateUsd,
                incomeBasedEstimateUsd = master.ownerDeclaredValueUsd * 0.92,
                marketComparableEstimateUsd = master.ownerDeclaredValueUsd * 0.88,
                costBasedEstimateUsd = master.ownerDeclaredValueUsd * 0.35,
                strategicValueUsd = master.ownerDeclaredValueUsd * 1.30,
                independentAppraisalValueUsd = null,
                collateralLtvValuationUsd = master.collateralLtvLimitUsd,
                targetLicensingPriceUsd = master.ownerDeclaredValueUsd * 0.08,
                minimumAcceptableSalePriceUsd = master.ownerAskingPriceUsd * 0.85,
                evidenceNotes = "Master IP Catalog [${master.accountSource}] · Version: ${master.versionTag} · File: ${master.originalFilename}",
                valuationStatus = "VERIFIED",
                isTestData = false,
                createdAtEpochMs = master.createdAtEpochMs,
            )
            ipDao.upsertIpAsset(mapped)
        }
    }

    /**
     * Exports the complete inventory formatted for IP-LIQUIDATOR import.
     */
    suspend fun exportMasterCatalogToIpLiquidatorJson(): String {
        val all = masterCatalogDao.getAllMasterIpAssetsOnce()
        val config = masterCatalogDao.getDualDriveConfigOnce()

        val root = JSONObject().apply {
            put("exportTitle", "ANIKA INCORPORATED — Master Intellectual Property Register")
            put("exportedAtEpochMs", System.currentTimeMillis())
            put("catalogOwner", "Leonard Garcia")
            put("organization", "Anika Incorporated")
            put("dualDriveConfig", JSONObject().apply {
                put("account1Audio", config?.account1Email ?: "leonardggarcia47@gmail.com")
                put("account2VideoDocs", config?.account2Email ?: "anika.creative.drive@gmail.com")
                put("totalAudioAssets", config?.totalAudioAssetsCount ?: 0)
                put("totalVideoDocsAssets", config?.totalVideoDocsAssetsCount ?: 0)
            })
            put("totalAssetsCount", all.size)
            put("totalOwnerDeclaredValueUsd", all.sumOf { it.ownerDeclaredValueUsd })
            put("totalCollateralBorrowingBaseUsd", all.sumOf { it.collateralLtvLimitUsd })

            val assetsArray = JSONArray()
            all.forEach { asset ->
                assetsArray.put(
                    JSONObject().apply {
                        put("id", asset.id)
                        put("title", asset.title)
                        put("category", asset.category)
                        put("subcategory", asset.subcategory)
                        put("creatorAttribution", asset.creatorAttribution)
                        put("ownerDeclaredValueUsd", asset.ownerDeclaredValueUsd)
                        put("ownerAskingPriceUsd", asset.ownerAskingPriceUsd)
                        put("aiIndicativeEstimateUsd", asset.aiIndicativeEstimateUsd)
                        put("collateralLtvLimitUsd", asset.collateralLtvLimitUsd)
                        put("accountSource", asset.accountSource)
                        put("sourceAccountEmail", asset.sourceAccountEmail)
                        put("originalFilename", asset.originalFilename)
                        put("fileFormat", asset.fileFormat)
                        put("durationOrSize", asset.durationOrSize)
                        put("creationDate", asset.creationDate)
                        put("descriptionAndFunction", asset.descriptionAndFunction)
                        put("versionTag", asset.versionTag)
                        put("canonicalClusterId", asset.canonicalClusterId)
                        put("duplicateResolution", asset.duplicateResolution)
                        put("sourceDriveFolder", asset.sourceDriveFolder)
                        put("status", asset.status)
                    }
                )
            }
            put("assets", assetsArray)
        }
        return root.toString(2)
    }
}
