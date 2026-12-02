package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AgentTradeProposal
import com.example.data.model.CreatorLink
import com.example.data.model.DataRevenueDisclosure
import com.example.data.model.EthPriceAlert
import com.example.data.model.LedgerAuditEntry
import com.example.data.model.OnchainDeploymentRecord
import com.example.data.model.OwnershipAttestation
import com.example.data.model.RecipeDeedEntry
import com.example.data.model.RpcNodePingStatus
import com.example.data.model.VerifiedAssetRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface CreatorLinkDao {
    @Query("SELECT * FROM creator_links ORDER BY sortOrder ASC, id ASC")
    fun observeAllLinks(): Flow<List<CreatorLink>>

    @Query("SELECT * FROM creator_links ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllLinksOnce(): List<CreatorLink>

    @Query("SELECT COUNT(*) FROM creator_links")
    suspend fun countLinks(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM creator_links")
    suspend fun getMaxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLink(link: CreatorLink): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(links: List<CreatorLink>)

    @Update
    suspend fun updateLink(link: CreatorLink)

    @Update
    suspend fun updateLinks(links: List<CreatorLink>)

    @Query("UPDATE creator_links SET isVisible = :isVisible WHERE id = :id")
    suspend fun setVisibility(id: Long, isVisible: Boolean)

    @Query("DELETE FROM creator_links WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM creator_links")
    suspend fun deleteAll()
}

@Dao
interface LedgerAuditDao {
    @Query("SELECT * FROM ledger_audit_entries ORDER BY seq DESC")
    fun observeLedgerAuditEntries(): Flow<List<LedgerAuditEntry>>

    @Query("SELECT COUNT(*) FROM ledger_audit_entries")
    suspend fun countLedgerEntries(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLedgerAuditEntries(entries: List<LedgerAuditEntry>)
}

@Dao
interface VerifiedAssetDao {
    @Query("SELECT * FROM verified_asset_records ORDER BY sortOrder ASC")
    fun observeAllVerifiedAssets(): Flow<List<VerifiedAssetRecord>>

    @Query("SELECT COUNT(*) FROM verified_asset_records")
    suspend fun countVerifiedAssets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVerifiedAssets(records: List<VerifiedAssetRecord>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVerifiedAsset(record: VerifiedAssetRecord)

    @Query("UPDATE verified_asset_records SET isVisible = :isVisible WHERE id = :id")
    suspend fun setVisibility(id: String, isVisible: Boolean)

    @Query("UPDATE verified_asset_records SET status = :status, referenceHash = :txHash WHERE id = :id")
    suspend fun updateAssetStatusAndHash(id: String, status: String, txHash: String)
}

@Dao
interface RecipeDeedDao {
    @Query("SELECT * FROM recipe_deed_registry ORDER BY sortOrder ASC, id ASC")
    fun observeAllRecipeDeeds(): Flow<List<RecipeDeedEntry>>

    @Query("SELECT COUNT(*) FROM recipe_deed_registry")
    suspend fun countRecipeDeeds(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipeDeeds(entries: List<RecipeDeedEntry>)
}

@Dao
interface OwnershipAttestationDao {
    @Query("SELECT * FROM ownership_attestations ORDER BY createdAtEpochMs DESC")
    fun observeAllAttestations(): Flow<List<OwnershipAttestation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttestation(attestation: OwnershipAttestation)

    @Query("DELETE FROM ownership_attestations WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface EthPriceAlertDao {
    @Query("SELECT * FROM eth_price_alerts ORDER BY createdAtEpochMs DESC")
    fun observeAllAlerts(): Flow<List<EthPriceAlert>>

    @Query("SELECT * FROM eth_price_alerts ORDER BY createdAtEpochMs DESC")
    suspend fun getAllAlertsOnce(): List<EthPriceAlert>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlert(alert: EthPriceAlert)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlerts(alerts: List<EthPriceAlert>)

    @Query("UPDATE eth_price_alerts SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun setEnabled(id: String, isEnabled: Boolean)

    @Query("DELETE FROM eth_price_alerts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AgentTradeProposalDao {
    @Query("SELECT * FROM agent_trade_proposals ORDER BY createdAtEpochMs DESC")
    fun observeAllProposals(): Flow<List<AgentTradeProposal>>

    @Query("SELECT * FROM agent_trade_proposals ORDER BY createdAtEpochMs DESC")
    suspend fun getAllProposalsOnce(): List<AgentTradeProposal>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProposal(proposal: AgentTradeProposal)

    @Query("UPDATE agent_trade_proposals SET status = :status, policyVerdict = :policyVerdict WHERE id = :id")
    suspend fun updateStatus(id: String, status: String, policyVerdict: String)

    @Query("DELETE FROM agent_trade_proposals WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface RpcNodePingDao {
    @Query("SELECT * FROM rpc_node_ping_status ORDER BY lastAttemptEpochMs DESC, endpointUrl ASC")
    fun observeAllPingStatuses(): Flow<List<RpcNodePingStatus>>

    @Query("SELECT * FROM rpc_node_ping_status ORDER BY endpointUrl ASC")
    suspend fun getAllPingStatusesOnce(): List<RpcNodePingStatus>

    @Query("SELECT * FROM rpc_node_ping_status WHERE endpointUrl = :endpointUrl LIMIT 1")
    suspend fun getByUrl(endpointUrl: String): RpcNodePingStatus?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPingStatus(status: RpcNodePingStatus)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPingStatuses(statuses: List<RpcNodePingStatus>)
}

@Dao
interface DataRevenueDisclosureDao {
    @Query("SELECT * FROM data_revenue_disclosures ORDER BY createdAtEpochMs DESC")
    fun observeAllDisclosures(): Flow<List<DataRevenueDisclosure>>

    @Query("SELECT * FROM data_revenue_disclosures ORDER BY createdAtEpochMs DESC")
    suspend fun getAllDisclosuresOnce(): List<DataRevenueDisclosure>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDisclosure(disclosure: DataRevenueDisclosure)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDisclosures(disclosures: List<DataRevenueDisclosure>)

    @Query("DELETE FROM data_revenue_disclosures WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface OnchainDeploymentDao {
    @Query("SELECT * FROM onchain_deployments_intents ORDER BY createdAtEpochMs DESC")
    fun observeAllDeployments(): Flow<List<OnchainDeploymentRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: OnchainDeploymentRecord)

    @Query("DELETE FROM onchain_deployments_intents WHERE id = :id")
    suspend fun deleteById(id: String)
}
