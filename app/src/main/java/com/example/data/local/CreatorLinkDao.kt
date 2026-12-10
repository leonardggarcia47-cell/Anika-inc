package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AgentTradeProposal
import com.example.data.model.ApprovalRecordEntity
import com.example.data.model.AudienceSnapshotEntity
import com.example.data.model.CampaignEntity
import com.example.data.model.ContentAssetEntity
import com.example.data.model.ContentDraftEntity
import com.example.data.model.CreatorLink
import com.example.data.model.DataRevenueDisclosure
import com.example.data.model.EngagementSnapshotEntity
import com.example.data.model.EthPriceAlert
import com.example.data.model.LedgerAuditEntry
import com.example.data.model.OnchainDeploymentRecord
import com.example.data.model.OwnershipAttestation
import com.example.data.model.PlatformCredentialReferenceEntity
import com.example.data.model.PublishedPostEntity
import com.example.data.model.PublishingAttemptEntity
import com.example.data.model.PublishingJobEntity
import com.example.data.model.RecipeDeedEntry
import com.example.data.model.RevenueAttributionEntity
import com.example.data.model.RpcNodePingStatus
import com.example.data.model.SocialAccountEntity
import com.example.data.model.SocialAuditEventEntity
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

    @Query("SELECT * FROM verified_asset_records ORDER BY sortOrder ASC")
    suspend fun getAllVerifiedAssetsOnce(): List<VerifiedAssetRecord>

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

    @Query("SELECT * FROM recipe_deed_registry ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllRecipeDeedsOnce(): List<RecipeDeedEntry>

    @Query("SELECT COUNT(*) FROM recipe_deed_registry")
    suspend fun countRecipeDeeds(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipeDeeds(entries: List<RecipeDeedEntry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipeDeed(deed: RecipeDeedEntry)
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

@Dao
interface MuseSocialDao {
    // 1. SocialAccountEntity
    @Query("SELECT * FROM social_accounts ORDER BY platform ASC")
    fun observeSocialAccounts(): Flow<List<SocialAccountEntity>>

    @Query("SELECT * FROM social_accounts ORDER BY platform ASC")
    suspend fun getSocialAccountsOnce(): List<SocialAccountEntity>

    @Query("SELECT COUNT(*) FROM social_accounts")
    suspend fun countSocialAccounts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSocialAccount(account: SocialAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSocialAccounts(accounts: List<SocialAccountEntity>)

    // 2. ContentAssetEntity
    @Query("SELECT * FROM social_content_assets ORDER BY createdAtEpochMs DESC")
    fun observeContentAssets(): Flow<List<ContentAssetEntity>>

    @Query("SELECT COUNT(*) FROM social_content_assets")
    suspend fun countContentAssets(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContentAssets(assets: List<ContentAssetEntity>)

    // 3. ContentDraftEntity
    @Query("SELECT * FROM social_content_drafts ORDER BY updatedAtEpochMs DESC")
    fun observeContentDrafts(): Flow<List<ContentDraftEntity>>

    @Query("SELECT * FROM social_content_drafts ORDER BY updatedAtEpochMs DESC")
    suspend fun getContentDraftsOnce(): List<ContentDraftEntity>

    @Query("SELECT * FROM social_content_drafts WHERE id = :draftId LIMIT 1")
    suspend fun getContentDraftById(draftId: String): ContentDraftEntity?

    @Query("SELECT COUNT(*) FROM social_content_drafts WHERE contentHash = :hash AND platform = :platform AND id != :excludeId")
    suspend fun countDuplicateDraftHashes(hash: String, platform: String, excludeId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContentDraft(draft: ContentDraftEntity)

    // 4. CampaignEntity
    @Query("SELECT * FROM social_campaigns ORDER BY createdAtEpochMs DESC")
    fun observeCampaigns(): Flow<List<CampaignEntity>>

    @Query("SELECT * FROM social_campaigns ORDER BY createdAtEpochMs DESC")
    suspend fun getCampaignsOnce(): List<CampaignEntity>

    @Query("SELECT COUNT(*) FROM social_campaigns")
    suspend fun countCampaigns(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCampaign(campaign: CampaignEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCampaigns(campaigns: List<CampaignEntity>)

    // 5. PublishingJobEntity
    @Query("SELECT * FROM social_publishing_jobs ORDER BY scheduledEpochMs ASC, createdAtEpochMs DESC")
    fun observePublishingJobs(): Flow<List<PublishingJobEntity>>

    @Query("SELECT * FROM social_publishing_jobs ORDER BY scheduledEpochMs ASC")
    suspend fun getPublishingJobsOnce(): List<PublishingJobEntity>

    @Query("SELECT * FROM social_publishing_jobs WHERE id = :jobId LIMIT 1")
    suspend fun getPublishingJobById(jobId: String): PublishingJobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPublishingJob(job: PublishingJobEntity)

    // 6. PublishingAttemptEntity
    @Query("SELECT * FROM social_publishing_attempts ORDER BY attemptedEpochMs DESC")
    fun observePublishingAttempts(): Flow<List<PublishingAttemptEntity>>

    @Query("SELECT * FROM social_publishing_attempts WHERE jobId = :jobId ORDER BY attemptNumber DESC")
    suspend fun getAttemptsForJob(jobId: String): List<PublishingAttemptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPublishingAttempt(attempt: PublishingAttemptEntity)

    // 7. ApprovalRecordEntity
    @Query("SELECT * FROM social_approval_records ORDER BY decidedEpochMs DESC")
    fun observeApprovalRecords(): Flow<List<ApprovalRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApprovalRecord(record: ApprovalRecordEntity)

    // 8. PublishedPostEntity
    @Query("SELECT * FROM social_published_posts ORDER BY publishedEpochMs DESC")
    fun observePublishedPosts(): Flow<List<PublishedPostEntity>>

    @Query("SELECT * FROM social_published_posts WHERE idempotencyKey = :key LIMIT 1")
    suspend fun getPublishedPostByIdempotencyKey(key: String): PublishedPostEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPublishedPostIfAbsent(post: PublishedPostEntity): Long

    // 9. EngagementSnapshotEntity
    @Query("SELECT * FROM social_engagement_snapshots ORDER BY capturedEpochMs DESC")
    fun observeEngagementSnapshots(): Flow<List<EngagementSnapshotEntity>>

    @Query("SELECT * FROM social_engagement_snapshots ORDER BY capturedEpochMs DESC")
    suspend fun getEngagementSnapshotsOnce(): List<EngagementSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEngagementSnapshot(snapshot: EngagementSnapshotEntity)

    // 10. AudienceSnapshotEntity
    @Query("SELECT * FROM social_audience_snapshots ORDER BY capturedEpochMs DESC")
    fun observeAudienceSnapshots(): Flow<List<AudienceSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAudienceSnapshot(snapshot: AudienceSnapshotEntity)

    // 11. RevenueAttributionEntity
    @Query("SELECT * FROM social_revenue_attributions ORDER BY recordedEpochMs DESC")
    fun observeRevenueAttributions(): Flow<List<RevenueAttributionEntity>>

    @Query("SELECT * FROM social_revenue_attributions ORDER BY recordedEpochMs DESC")
    suspend fun getRevenueAttributionsOnce(): List<RevenueAttributionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRevenueAttribution(attribution: RevenueAttributionEntity)

    // 12. PlatformCredentialReferenceEntity
    @Query("SELECT * FROM social_credential_refs ORDER BY platform ASC")
    fun observeCredentialRefs(): Flow<List<PlatformCredentialReferenceEntity>>

    @Query("SELECT * FROM social_credential_refs WHERE platform = :platform LIMIT 1")
    suspend fun getCredentialRefByPlatform(platform: String): PlatformCredentialReferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCredentialRef(ref: PlatformCredentialReferenceEntity)

    // 13. SocialAuditEventEntity
    @Query("SELECT * FROM social_audit_events ORDER BY createdAtEpochMs DESC")
    fun observeSocialAuditEvents(): Flow<List<SocialAuditEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSocialAuditEvent(event: SocialAuditEventEntity)
}

