package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.UccFilingRecordEntity
import com.example.data.model.UccProviderOperationLogEntity
import com.example.data.model.UccProviderRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UccProviderDao {

    @Query("SELECT * FROM ucc_providers ORDER BY providerClass DESC, providerId ASC")
    fun observeAllProviders(): Flow<List<UccProviderRecordEntity>>

    @Query("SELECT * FROM ucc_providers ORDER BY providerClass DESC, providerId ASC")
    suspend fun getAllProvidersSnapshot(): List<UccProviderRecordEntity>

    @Query("SELECT * FROM ucc_providers WHERE providerId = :providerId LIMIT 1")
    suspend fun getProviderById(providerId: String): UccProviderRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProvider(provider: UccProviderRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProviders(providers: List<UccProviderRecordEntity>)

    @Query("SELECT * FROM ucc_filings_records ORDER BY updatedAtEpochMs DESC")
    fun observeAllFilings(): Flow<List<UccFilingRecordEntity>>

    @Query("SELECT * FROM ucc_filings_records ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllFilingsSnapshot(): List<UccFilingRecordEntity>

    @Query("SELECT * FROM ucc_filings_records WHERE filingId = :filingId LIMIT 1")
    suspend fun getFilingById(filingId: String): UccFilingRecordEntity?

    @Query("SELECT * FROM ucc_filings_records WHERE universalAssetId = :assetId ORDER BY updatedAtEpochMs DESC")
    suspend fun getFilingsForAsset(assetId: String): List<UccFilingRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFiling(filing: UccFilingRecordEntity)

    @Query("SELECT * FROM ucc_provider_operations ORDER BY epochMs DESC")
    fun observeAllOperationLogs(): Flow<List<UccProviderOperationLogEntity>>

    @Query("SELECT * FROM ucc_provider_operations ORDER BY epochMs DESC")
    suspend fun getAllOperationLogsSnapshot(): List<UccProviderOperationLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOperationLog(log: UccProviderOperationLogEntity)
}
