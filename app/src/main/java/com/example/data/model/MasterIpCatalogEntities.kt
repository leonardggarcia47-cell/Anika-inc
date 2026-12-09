package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Seven primary intellectual-property asset divisions of ANIKA INCORPORATED.
 */
enum class MasterIpCategory(val code: String, val displayName: String, val defaultAccountSource: String) {
    SOFTWARE_PLATFORM("SOFTWARE_PLATFORM", "Software, Platforms & Development Systems", "ACCOUNT_2_VIDEO_DOCS"),
    SOFTWARE_TOOL("SOFTWARE_TOOL", "Individually Identified Software Tools", "ACCOUNT_2_VIDEO_DOCS"),
    MUSIC_AUDIO("MUSIC_AUDIO", "Music & Audio Assets", "ACCOUNT_1_AUDIO"),
    ANIMATION_FILM("ANIMATION_FILM", "Cartoons, Animation & Film", "ACCOUNT_2_VIDEO_DOCS"),
    VIDEO_MEDIA("VIDEO_MEDIA", "Video & Digital Media", "ACCOUNT_2_VIDEO_DOCS"),
    BLOCKCHAIN_INVENTION("BLOCKCHAIN_INVENTION", "Blockchain, Financial & Technical Inventions", "ACCOUNT_2_VIDEO_DOCS"),
    WRITTEN_IP("WRITTEN_IP", "Written Intellectual Property", "ACCOUNT_2_VIDEO_DOCS");

    companion object {
        fun fromCode(code: String): MasterIpCategory =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: SOFTWARE_PLATFORM
    }
}

/**
 * Permanent registry record for every identifiable track, video, cartoon, tool, platform,
 * and technical invention in ANIKA INCORPORATED.
 *
 * Strict Authority Invariant:
 * - Creator attribution is owned by the creator (Leonard Garcia / Anika Inc).
 * - Owner-declared value is solely set by the owner; never overwritten by AI or defaulted to zero.
 * - AI indicative estimates are advisory only and clearly distinguished from certified appraisals.
 * - Collateral borrowing calculations are computed separately from declared value.
 */
@Entity(tableName = "master_ip_assets")
data class MasterIpAssetRecordEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String, // from MasterIpCategory code
    val subcategory: String, // e.g. "Master Recording", "Audio Stem", "Character Design", "CLI Tool", "Smart Contract"
    val creatorAttribution: String = "Leonard Garcia / Anika Incorporated",
    val ownerDeclaredValueUsd: Double,
    val ownerAskingPriceUsd: Double,
    val aiIndicativeEstimateUsd: Double = 0.0,
    val collateralLtvLimitUsd: Double = 0.0,
    val accountSource: String, // "ACCOUNT_1_AUDIO" or "ACCOUNT_2_VIDEO_DOCS" or custom email
    val sourceAccountEmail: String,
    val originalFilename: String,
    val fileFormat: String,
    val durationOrSize: String,
    val creationDate: String,
    val descriptionAndFunction: String,
    val versionTag: String = "Finished Master", // "Finished Master", "Alternate Cut", "Acapella", "Stem", "Draft"
    val canonicalClusterId: String, // Identifies related versions and alternate cuts
    val checksumOrSha256: String = "",
    val isDuplicate: Boolean = false,
    val duplicateResolution: String = "UNIQUE_ORIGINAL", // "UNIQUE_ORIGINAL", "PRESERVED_AS_ALTERNATE_VERSION", "IDENTICAL_BIT_MATCH"
    val sourceDriveFolder: String = "",
    val evidenceNotes: String = "",
    val status: String = "REGISTERED", // "REGISTERED", "INTAKE_STAGED", "COLLATERALIZED", "EXPORTED_TO_IP_LIQUIDATOR"
    val createdAtEpochMs: Long,
)

/**
 * Dual Google Drive account configuration tracking the separate audio vs video/document repositories.
 */
@Entity(tableName = "dual_drive_account_configs")
data class DualDriveAccountConfigEntity(
    @PrimaryKey val id: String = "active_dual_drive_config",
    val account1Label: String = "Audio Files, Songs & Music Productions",
    val account1Email: String = "leonardggarcia47@gmail.com",
    val account2Label: String = "Videos, Cartoons, Films, Documents & Development Projects",
    val account2Email: String = "anika.creative.drive@gmail.com",
    val autoDuplicateDetection: Boolean = true,
    val preserveAlternateVersions: Boolean = true,
    val totalAudioAssetsCount: Int = 0,
    val totalVideoDocsAssetsCount: Int = 0,
    val lastIngestionSummary: String = "Configured for Dual Google Drive Master Catalog Ingestion.",
    val updatedAtEpochMs: Long,
)

/**
 * Record of bulk ingestion batches processed from ZIP exports or drive folders.
 */
@Entity(tableName = "master_ip_ingestion_batches")
data class MasterIpIngestionBatchEntity(
    @PrimaryKey val id: String,
    val batchTitle: String,
    val targetAccountSource: String,
    val totalItems: Int,
    val totalOwnerValueUsd: Double,
    val duplicatesDetected: Int,
    val versionsPreserved: Int,
    val status: String, // "STAGED", "IMPORTED_TO_CATALOG", "EXPORTED_IP_LIQUIDATOR"
    val detailsJson: String = "",
    val timestampEpochMs: Long,
)
