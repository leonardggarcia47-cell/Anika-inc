package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "music_assets")
data class MusicAssetEntity(
    @PrimaryKey val id: String,
    val trackTitle: String,
    val artistCredits: String,
    val catalogOwner: String,
    val organization: String,
    val label: String,
    val genre: String,
    val releaseType: String, // Single, Album, EP
    val status: String,
    val bpm: Int,
    val musicalKey: String,
    val frequencyReferences: String, // e.g. "432 Hz / 528 Hz"
    val productionElements: String,
    val productionDirection: String,
    val ipClassification: String,
    val compositionOwnership: String,
    val masterRecordingOwnership: String,
    val ownershipChainNote: String,
    val isrcCode: String,
    val upcCode: String,
    val publishingIdentifier: String,
    val coverArtUrl: String,
    val musicVideoUrl: String,
    val audioMasterUri: String,
    val audioFormat: String, // WAV, MP3, Pending Upload
    val digitalProvenanceSha256: String,
    val blockchainProvenanceRef: String?,
    val isBlockchainRecorded: Boolean = false,
    val isCopyrightRegistered: Boolean = false,
    val isValuationCertified: Boolean = false,
    val technologyPositioningSummary: String,
    val sourceTrackReference: String,
    val integrationSummary: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "music_arrangements")
data class MusicArrangementEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val arrangementTitle: String,
    val arrangementType: String, // SOURCE_ORIGINAL, INTEGRATED_ARRANGEMENT, REMIX, INSTRUMENTAL
    val isSourceOriginal: Boolean,
    val performers: String,
    val lyricsText: String,
    val productionNotes: String,
    val versionTag: String,
    val createdAtEpochMs: Long,
)

@Entity(tableName = "music_contributor_credits")
data class MusicContributorCreditEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val contributorName: String,
    val roleTitle: String,
    val vocalRegisterOrSpecialty: String,
    val contributionScope: String, // Composition, Master, Performance, Visual Direction, Engineering
    val royaltySplitPercent: Double,
    val creditStatus: String,
)

@Entity(tableName = "music_revision_history")
data class MusicRevisionHistoryEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val versionLabel: String,
    val changeSummary: String,
    val author: String,
    val provenanceDigestSha256: String,
    val timestampEpochMs: Long,
)

@Entity(tableName = "music_royalty_records")
data class MusicRoyaltyRecordEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val recipientName: String,
    val revenueSource: String,
    val amountUsd: Double,
    val payoutStatus: String, // PENDING_VERIFICATION, RECORDED_LOCAL, SETTLED
    val txReference: String,
    val recordedAtEpochMs: Long,
)
