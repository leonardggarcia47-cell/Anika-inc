package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.NftAgentRepoWorkflowEntity
import com.example.data.model.NftAuditOperationEntity
import com.example.data.model.NftBuilderConnectorEntity
import com.example.data.model.NftCollectionEntity
import com.example.data.model.NftDraftAssetEntity
import com.example.data.model.NftGitHubRepoPolicyEntity
import com.example.data.model.NftMarketplaceConnectorEntity
import com.example.data.model.NftMarketplaceListingEntity
import com.example.data.model.NftServiceAccountDelegationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NftAgentDao {
    @Query("SELECT * FROM nft_collections ORDER BY createdAtEpochMs DESC")
    fun observeCollections(): Flow<List<NftCollectionEntity>>

    @Query("SELECT * FROM nft_collections ORDER BY createdAtEpochMs DESC")
    suspend fun getCollectionsOnce(): List<NftCollectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollection(collection: NftCollectionEntity)

    @Query("SELECT * FROM nft_draft_assets ORDER BY updatedAtEpochMs DESC")
    fun observeDraftAssets(): Flow<List<NftDraftAssetEntity>>

    @Query("SELECT * FROM nft_draft_assets ORDER BY updatedAtEpochMs DESC")
    suspend fun getDraftAssetsOnce(): List<NftDraftAssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraftAsset(draft: NftDraftAssetEntity)

    @Query("SELECT * FROM nft_github_repo_policies ORDER BY createdAtEpochMs DESC")
    fun observeGitHubRepoPolicies(): Flow<List<NftGitHubRepoPolicyEntity>>

    @Query("SELECT * FROM nft_github_repo_policies ORDER BY createdAtEpochMs DESC")
    suspend fun getGitHubRepoPoliciesOnce(): List<NftGitHubRepoPolicyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGitHubRepoPolicy(policy: NftGitHubRepoPolicyEntity)

    @Query("SELECT * FROM nft_marketplace_connectors ORDER BY id ASC")
    fun observeMarketplaceConnectors(): Flow<List<NftMarketplaceConnectorEntity>>

    @Query("SELECT * FROM nft_marketplace_connectors ORDER BY id ASC")
    suspend fun getMarketplaceConnectorsOnce(): List<NftMarketplaceConnectorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMarketplaceConnector(connector: NftMarketplaceConnectorEntity)

    @Query("SELECT * FROM nft_builder_connectors ORDER BY id ASC")
    fun observeBuilderConnectors(): Flow<List<NftBuilderConnectorEntity>>

    @Query("SELECT * FROM nft_builder_connectors ORDER BY id ASC")
    suspend fun getBuilderConnectorsOnce(): List<NftBuilderConnectorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBuilderConnector(connector: NftBuilderConnectorEntity)

    @Query("SELECT * FROM nft_audit_operations ORDER BY timestampEpochMs DESC")
    fun observeAuditOperations(): Flow<List<NftAuditOperationEntity>>

    @Query("SELECT * FROM nft_audit_operations ORDER BY timestampEpochMs DESC")
    suspend fun getAuditOperationsOnce(): List<NftAuditOperationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditOperation(op: NftAuditOperationEntity)

    @Query("SELECT * FROM nft_service_delegations ORDER BY id ASC")
    fun observeServiceDelegations(): Flow<List<NftServiceAccountDelegationEntity>>

    @Query("SELECT * FROM nft_service_delegations ORDER BY id ASC")
    suspend fun getServiceDelegationsOnce(): List<NftServiceAccountDelegationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServiceDelegation(delegation: NftServiceAccountDelegationEntity)

    @Query("SELECT * FROM nft_marketplace_listings ORDER BY createdAtEpochMs DESC")
    fun observeMarketplaceListings(): Flow<List<NftMarketplaceListingEntity>>

    @Query("SELECT * FROM nft_marketplace_listings ORDER BY createdAtEpochMs DESC")
    suspend fun getMarketplaceListingsOnce(): List<NftMarketplaceListingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMarketplaceListing(listing: NftMarketplaceListingEntity)

    @Query("SELECT * FROM nft_agent_repo_workflows ORDER BY createdAtEpochMs DESC")
    fun observeAgentRepoWorkflows(): Flow<List<NftAgentRepoWorkflowEntity>>

    @Query("SELECT * FROM nft_agent_repo_workflows ORDER BY createdAtEpochMs DESC")
    suspend fun getAgentRepoWorkflowsOnce(): List<NftAgentRepoWorkflowEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAgentRepoWorkflow(workflow: NftAgentRepoWorkflowEntity)
}
