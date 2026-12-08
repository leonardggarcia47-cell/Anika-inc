package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.MusicArrangementEntity
import com.example.data.model.MusicAssetEntity
import com.example.data.model.MusicContributorCreditEntity
import com.example.data.model.MusicRevisionHistoryEntity
import com.example.data.model.MusicRoyaltyRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicAssetDao {

    @Query("SELECT * FROM music_assets ORDER BY createdAtEpochMs DESC")
    fun observeMusicAssets(): Flow<List<MusicAssetEntity>>

    @Query("SELECT * FROM music_assets")
    suspend fun getMusicAssetsOnce(): List<MusicAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMusicAsset(asset: MusicAssetEntity)

    @Query("SELECT * FROM music_arrangements ORDER BY isSourceOriginal DESC, createdAtEpochMs ASC")
    fun observeAllArrangements(): Flow<List<MusicArrangementEntity>>

    @Query("SELECT * FROM music_arrangements WHERE assetId = :assetId ORDER BY isSourceOriginal DESC, createdAtEpochMs ASC")
    suspend fun getArrangementsForAssetOnce(assetId: String): List<MusicArrangementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArrangement(arrangement: MusicArrangementEntity)

    @Query("SELECT * FROM music_contributor_credits ORDER BY royaltySplitPercent DESC")
    fun observeAllContributorCredits(): Flow<List<MusicContributorCreditEntity>>

    @Query("SELECT * FROM music_contributor_credits WHERE assetId = :assetId")
    suspend fun getContributorCreditsForAssetOnce(assetId: String): List<MusicContributorCreditEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContributorCredit(credit: MusicContributorCreditEntity)

    @Query("SELECT * FROM music_revision_history ORDER BY timestampEpochMs DESC")
    fun observeAllRevisions(): Flow<List<MusicRevisionHistoryEntity>>

    @Query("SELECT * FROM music_revision_history WHERE assetId = :assetId ORDER BY timestampEpochMs DESC")
    suspend fun getRevisionsForAssetOnce(assetId: String): List<MusicRevisionHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRevision(revision: MusicRevisionHistoryEntity)

    @Query("SELECT * FROM music_royalty_records ORDER BY recordedAtEpochMs DESC")
    fun observeAllRoyalties(): Flow<List<MusicRoyaltyRecordEntity>>

    @Query("SELECT * FROM music_royalty_records WHERE assetId = :assetId ORDER BY recordedAtEpochMs DESC")
    suspend fun getRoyaltiesForAssetOnce(assetId: String): List<MusicRoyaltyRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoyaltyRecord(record: MusicRoyaltyRecordEntity)
}
