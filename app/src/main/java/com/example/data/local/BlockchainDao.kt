package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.BlockchainNetworkEntity
import com.example.data.model.BlockchainSecurityAlertEntity
import com.example.data.model.CrossChainTransferEntity
import com.example.data.model.SmartContractEntity
import com.example.data.model.TokenizedAssetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockchainDao {

    @Query("SELECT * FROM blockchain_networks ORDER BY isPrimary DESC, chainId ASC")
    fun observeNetworks(): Flow<List<BlockchainNetworkEntity>>

    @Query("SELECT * FROM blockchain_networks")
    suspend fun getNetworksOnce(): List<BlockchainNetworkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNetwork(network: BlockchainNetworkEntity)

    @Query("SELECT * FROM tokenized_assets ORDER BY updatedAtEpochMs DESC")
    fun observeTokenizedAssets(): Flow<List<TokenizedAssetEntity>>

    @Query("SELECT * FROM tokenized_assets")
    suspend fun getTokenizedAssetsOnce(): List<TokenizedAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTokenizedAsset(asset: TokenizedAssetEntity)

    @Query("SELECT * FROM smart_contracts ORDER BY deploymentTimestampEpochMs DESC")
    fun observeSmartContracts(): Flow<List<SmartContractEntity>>

    @Query("SELECT * FROM smart_contracts")
    suspend fun getSmartContractsOnce(): List<SmartContractEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSmartContract(contract: SmartContractEntity)

    @Query("SELECT * FROM cross_chain_transfers ORDER BY timestampEpochMs DESC")
    fun observeCrossChainTransfers(): Flow<List<CrossChainTransferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCrossChainTransfer(transfer: CrossChainTransferEntity)

    @Query("SELECT * FROM blockchain_security_alerts ORDER BY timestampEpochMs DESC")
    fun observeSecurityAlerts(): Flow<List<BlockchainSecurityAlertEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSecurityAlert(alert: BlockchainSecurityAlertEntity)
}
