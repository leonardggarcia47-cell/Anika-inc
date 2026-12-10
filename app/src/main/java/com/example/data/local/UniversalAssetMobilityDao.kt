package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.UniversalAssetRecordEntity
import com.example.data.model.UniversalAssetTransferRecordEntity
import com.example.data.model.UniversalTransferReceiptEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UniversalAssetMobilityDao {

    @Query("SELECT * FROM universal_assets ORDER BY updatedAtEpochMs DESC")
    fun observeAllAssets(): Flow<List<UniversalAssetRecordEntity>>

    @Query("SELECT * FROM universal_assets ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllAssetsSnapshot(): List<UniversalAssetRecordEntity>

    @Query("SELECT * FROM universal_assets WHERE universalAssetId = :assetId LIMIT 1")
    suspend fun getAssetById(assetId: String): UniversalAssetRecordEntity?

    @Query("SELECT COUNT(*) FROM universal_assets")
    suspend fun getAssetCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAsset(asset: UniversalAssetRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAssets(assets: List<UniversalAssetRecordEntity>)

    @Query("SELECT * FROM universal_asset_transfers ORDER BY updatedAtEpochMs DESC")
    fun observeAllTransfers(): Flow<List<UniversalAssetTransferRecordEntity>>

    @Query("SELECT * FROM universal_asset_transfers ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllTransfersSnapshot(): List<UniversalAssetTransferRecordEntity>

    @Query("SELECT * FROM universal_asset_transfers WHERE transferId = :transferId LIMIT 1")
    suspend fun getTransferById(transferId: String): UniversalAssetTransferRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransfer(transfer: UniversalAssetTransferRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransfers(transfers: List<UniversalAssetTransferRecordEntity>)

    @Query("SELECT * FROM universal_transfer_receipts ORDER BY issuedAtEpochMs DESC")
    fun observeAllReceipts(): Flow<List<UniversalTransferReceiptEntity>>

    @Query("SELECT * FROM universal_transfer_receipts ORDER BY issuedAtEpochMs DESC")
    suspend fun getAllReceiptsSnapshot(): List<UniversalTransferReceiptEntity>

    @Query("SELECT * FROM universal_transfer_receipts WHERE receiptId = :receiptId LIMIT 1")
    suspend fun getReceiptById(receiptId: String): UniversalTransferReceiptEntity?

    @Query("SELECT * FROM universal_transfer_receipts WHERE transferId = :transferId LIMIT 1")
    suspend fun getReceiptByTransferId(transferId: String): UniversalTransferReceiptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipt(receipt: UniversalTransferReceiptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReceipts(receipts: List<UniversalTransferReceiptEntity>)
}
