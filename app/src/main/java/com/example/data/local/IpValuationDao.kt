package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.IpAppraiserEngagementEntity
import com.example.data.model.IpValuationAssetEntity
import com.example.data.model.IpValuationMethodEntity
import com.example.data.model.IpValuationReportEntity
import com.example.data.model.IpValueCreationPlanEntity
import com.example.data.model.MarketComparableTransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IpValuationDao {

    @Query("SELECT * FROM ip_valuation_assets ORDER BY createdAtEpochMs DESC")
    fun observeIpAssets(): Flow<List<IpValuationAssetEntity>>

    @Query("SELECT * FROM ip_valuation_assets")
    suspend fun getIpAssetsOnce(): List<IpValuationAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIpAsset(asset: IpValuationAssetEntity)

    @Query("SELECT * FROM ip_valuation_methods WHERE assetId = :assetId ORDER BY timestampEpochMs DESC")
    fun observeValuationMethodsForAsset(assetId: String): Flow<List<IpValuationMethodEntity>>

    @Query("SELECT * FROM ip_valuation_methods ORDER BY timestampEpochMs DESC")
    fun observeAllValuationMethods(): Flow<List<IpValuationMethodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertValuationMethod(method: IpValuationMethodEntity)

    @Query("SELECT * FROM market_comparable_transactions WHERE assetId = :assetId ORDER BY createdAtEpochMs DESC")
    fun observeComparableTransactionsForAsset(assetId: String): Flow<List<MarketComparableTransactionEntity>>

    @Query("SELECT * FROM market_comparable_transactions ORDER BY createdAtEpochMs DESC")
    fun observeAllComparableTransactions(): Flow<List<MarketComparableTransactionEntity>>

    @Query("SELECT * FROM market_comparable_transactions")
    suspend fun getComparableTransactionsOnce(): List<MarketComparableTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertComparableTransaction(transaction: MarketComparableTransactionEntity)

    @Query("SELECT * FROM ip_value_creation_plans WHERE assetId = :assetId")
    fun observeValueCreationPlansForAsset(assetId: String): Flow<List<IpValueCreationPlanEntity>>

    @Query("SELECT * FROM ip_value_creation_plans ORDER BY updatedAtEpochMs DESC")
    fun observeAllValueCreationPlans(): Flow<List<IpValueCreationPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertValueCreationPlan(plan: IpValueCreationPlanEntity)

    @Query("SELECT * FROM ip_appraiser_engagements")
    fun observeAppraiserEngagements(): Flow<List<IpAppraiserEngagementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppraiserEngagement(engagement: IpAppraiserEngagementEntity)

    @Query("SELECT * FROM ip_valuation_reports ORDER BY createdAtEpochMs DESC")
    fun observeValuationReports(): Flow<List<IpValuationReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertValuationReport(report: IpValuationReportEntity)
}
