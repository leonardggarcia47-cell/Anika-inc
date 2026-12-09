package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.DualDriveAccountConfigEntity
import com.example.data.model.MasterIpAssetRecordEntity
import com.example.data.model.MasterIpIngestionBatchEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MasterIpCatalogDao {

    @Query("SELECT * FROM master_ip_assets ORDER BY createdAtEpochMs DESC")
    fun observeAllMasterIpAssets(): Flow<List<MasterIpAssetRecordEntity>>

    @Query("SELECT * FROM master_ip_assets WHERE category = :category ORDER BY createdAtEpochMs DESC")
    fun observeMasterIpAssetsByCategory(category: String): Flow<List<MasterIpAssetRecordEntity>>

    @Query("SELECT * FROM master_ip_assets WHERE accountSource = :accountSource ORDER BY createdAtEpochMs DESC")
    fun observeMasterIpAssetsByAccount(accountSource: String): Flow<List<MasterIpAssetRecordEntity>>

    @Query("SELECT * FROM master_ip_assets WHERE canonicalClusterId = :clusterId")
    fun observeClusterVariants(clusterId: String): Flow<List<MasterIpAssetRecordEntity>>

    @Query("SELECT * FROM master_ip_assets")
    suspend fun getAllMasterIpAssetsOnce(): List<MasterIpAssetRecordEntity>

    @Query("SELECT * FROM master_ip_assets WHERE id = :id LIMIT 1")
    suspend fun getMasterIpAssetById(id: String): MasterIpAssetRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMasterIpAsset(asset: MasterIpAssetRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMasterIpAssets(assets: List<MasterIpAssetRecordEntity>)

    @Query("DELETE FROM master_ip_assets WHERE id = :id")
    suspend fun deleteMasterIpAsset(id: String)

    @Query("DELETE FROM master_ip_assets")
    suspend fun clearAllMasterIpAssets()

    // Dual Drive Config
    @Query("SELECT * FROM dual_drive_account_configs WHERE id = 'active_dual_drive_config' LIMIT 1")
    fun observeDualDriveConfig(): Flow<DualDriveAccountConfigEntity?>

    @Query("SELECT * FROM dual_drive_account_configs WHERE id = 'active_dual_drive_config' LIMIT 1")
    suspend fun getDualDriveConfigOnce(): DualDriveAccountConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDualDriveConfig(config: DualDriveAccountConfigEntity)

    // Ingestion Batches
    @Query("SELECT * FROM master_ip_ingestion_batches ORDER BY timestampEpochMs DESC")
    fun observeIngestionBatches(): Flow<List<MasterIpIngestionBatchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIngestionBatch(batch: MasterIpIngestionBatchEntity)
}
