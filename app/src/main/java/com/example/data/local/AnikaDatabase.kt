package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
import com.example.data.model.AutonomousTaskEntity
import com.example.data.model.AutonomousAgentEntity
import com.example.data.model.SystemIncidentEntity
import com.example.data.model.AgentAuditRecordEntity
import com.example.data.local.AutonomousV63Dao
import com.example.data.model.CorporateKnowledgeNodeEntity
import com.example.data.model.ExecutiveCurriculumLessonEntity
import com.example.data.model.FinancialIntelligenceMetricEntity
import com.example.data.model.CorporateProductPortfolioEntity
import com.example.data.model.SprintMilestoneEntity
import com.example.data.local.MuseAcademyV8Dao
import com.example.data.model.UniversalAgentEntity
import com.example.data.model.UniversalConnectionEntity
import com.example.data.model.AgentTaskDelegationEntity
import com.example.data.model.AgentPaymentRecordEntity
import com.example.data.model.NexusAuditLedgerEntity
import com.example.data.local.UniversalConnectDao
import com.example.data.model.MovieProjectEntity
import com.example.data.model.ScreenplayActEntity
import com.example.data.model.CharacterRecordEntity
import com.example.data.model.LocationRecordEntity
import com.example.data.model.ProductionScheduleEntity
import com.example.data.model.ShotBreakdownEntity
import com.example.data.model.SoundPlanEntity
import com.example.data.model.ProductionJobEntity
import com.example.data.local.MovieStudioDao
import com.example.data.local.BlockchainDao
import com.example.data.local.SecurityIntelligenceDao
import com.example.data.local.IpValuationDao
import com.example.data.model.IpValuationAssetEntity
import com.example.data.model.IpValuationMethodEntity
import com.example.data.model.IpValuationReportEntity
import com.example.data.model.IpValueCreationPlanEntity
import com.example.data.model.IpAppraiserEngagementEntity
import com.example.data.model.MarketComparableTransactionEntity
import com.example.data.model.ApiEndpointEntity
import com.example.data.model.SecurityVulnerabilityEntity
import com.example.data.model.ContractSecurityScanEntity
import com.example.data.model.SecurityAuditReportEntity
import com.example.data.model.BlockchainNetworkEntity
import com.example.data.model.TokenizedAssetEntity
import com.example.data.model.SmartContractEntity
import com.example.data.model.CrossChainTransferEntity
import com.example.data.model.BlockchainSecurityAlertEntity
import com.example.data.local.MusicAssetDao
import com.example.data.model.MusicAssetEntity
import com.example.data.model.MusicArrangementEntity
import com.example.data.model.MusicContributorCreditEntity
import com.example.data.model.MusicRevisionHistoryEntity
import com.example.data.model.MusicRoyaltyRecordEntity
import com.example.data.local.NftAgentDao
import com.example.data.model.NftCollectionEntity
import com.example.data.model.NftDraftAssetEntity
import com.example.data.model.NftGitHubRepoPolicyEntity
import com.example.data.model.NftMarketplaceConnectorEntity
import com.example.data.model.NftBuilderConnectorEntity
import com.example.data.model.NftAuditOperationEntity
import com.example.data.model.NftServiceAccountDelegationEntity
import com.example.data.model.NftMarketplaceListingEntity
import com.example.data.model.NftAgentRepoWorkflowEntity
import com.example.data.local.CoinbaseControlDao
import com.example.data.model.CbAccountOrderPreviewEntity
import com.example.data.model.CbBaseAssetLinkEntity
import com.example.data.model.CbPaymentInvoiceEntity
import com.example.data.model.CbAgentKitSecurityPolicyEntity
import com.example.data.model.CbAllowedDestinationEntity
import com.example.data.model.CbControlAuditEventEntity
import com.example.data.local.MasterIpCatalogDao
import com.example.data.model.MasterIpAssetRecordEntity
import com.example.data.model.DualDriveAccountConfigEntity
import com.example.data.model.MasterIpIngestionBatchEntity
import com.example.data.local.NexusToolboxDao
import com.example.data.model.NexusWorkspaceEntity
import com.example.data.model.NexusSecurityCheckEntity
import com.example.data.model.NexusDeploymentRecordEntity
import com.example.data.model.NexusGasSponsorshipLedgerEntity
import com.example.data.local.GarciaExchangeDao
import com.example.data.model.LiveBaseAssetQuoteEntity
import com.example.data.model.ExchangeAgentEntity
import com.example.data.model.ExchangeSkillEntity
import com.example.data.model.ExchangeExecutionRecordEntity
import com.example.data.model.AgentCommsMessageEntity
import com.example.data.model.BuiltAgentToolEntity
import com.example.data.local.AiDevPlatformDao
import com.example.data.model.DevWorkspaceFileEntity
import com.example.data.model.DevRepoCommitEntity
import com.example.data.model.DevToolRegistryEntity
import com.example.data.model.DevBuildTestReportEntity
import com.example.data.model.SmartContractArtifactEntity
import com.example.data.model.BaseBroadcastBatchEntity
import com.example.data.model.BaseBroadcastAssetItemEntity
import com.example.data.model.AgentDevCapabilityEntity
import com.example.data.model.AgentDevTaskEntity
import com.example.data.local.MuseBusinessOpsDao
import com.example.data.model.BusinessToolRegistryEntity
import com.example.data.model.BusinessMasterRecordEntity
import com.example.data.model.CorporateFormationFilingEntity
import com.example.data.model.BusinessContractEntity
import com.example.data.model.AccountingLedgerTransactionEntity
import com.example.data.model.BusinessWorkflowRunEntity
import com.example.data.model.ExternalServiceOrderEntity
import com.example.data.model.BusinessOpsAuditEntity
import com.example.data.model.EnterpriseRbacPolicyEntity
import com.example.data.model.SecurityAuthorizationGateEntity
import com.example.data.model.SecurityIncidentV4Entity
import com.example.data.model.ContinuityRecoveryPlanEntity
import com.example.data.local.UniversalAssetMobilityDao
import com.example.data.model.UniversalAssetRecordEntity
import com.example.data.model.UniversalAssetTransferRecordEntity
import com.example.data.model.UniversalTransferReceiptEntity
import com.example.data.local.UccProviderDao
import com.example.data.model.UccProviderRecordEntity
import com.example.data.model.UccFilingRecordEntity
import com.example.data.model.UccProviderOperationLogEntity
import com.example.data.local.AnikaFinOsDao
import com.example.data.model.FinOsEntityAccountEntity
import com.example.data.model.FinOsTreasuryAccountEntity
import com.example.data.model.FinOsCustomerEntity
import com.example.data.model.FinOsSubscriptionEntity
import com.example.data.model.FinOsInvoiceEntity
import com.example.data.model.FinOsCollateralPledgeEntity
import com.example.data.model.FinOsCapitalFacilityEntity
import com.example.data.model.FinOsRoyaltyStatementEntity
import com.example.data.model.UniversalTransactionEntity

@Database(
    entities = [
        CreatorLink::class,
        LedgerAuditEntry::class,
        VerifiedAssetRecord::class,
        RecipeDeedEntry::class,
        OwnershipAttestation::class,
        EthPriceAlert::class,
        AgentTradeProposal::class,
        RpcNodePingStatus::class,
        DataRevenueDisclosure::class,
        OnchainDeploymentRecord::class,
        SocialAccountEntity::class,
        ContentAssetEntity::class,
        ContentDraftEntity::class,
        CampaignEntity::class,
        PublishingJobEntity::class,
        PublishingAttemptEntity::class,
        ApprovalRecordEntity::class,
        PublishedPostEntity::class,
        EngagementSnapshotEntity::class,
        AudienceSnapshotEntity::class,
        RevenueAttributionEntity::class,
        PlatformCredentialReferenceEntity::class,
        SocialAuditEventEntity::class,
        AutonomousTaskEntity::class,
        AutonomousAgentEntity::class,
        SystemIncidentEntity::class,
        AgentAuditRecordEntity::class,
        CorporateKnowledgeNodeEntity::class,
        ExecutiveCurriculumLessonEntity::class,
        FinancialIntelligenceMetricEntity::class,
        CorporateProductPortfolioEntity::class,
        SprintMilestoneEntity::class,
        UniversalAgentEntity::class,
        UniversalConnectionEntity::class,
        AgentTaskDelegationEntity::class,
        AgentPaymentRecordEntity::class,
        NexusAuditLedgerEntity::class,
        MovieProjectEntity::class,
        ScreenplayActEntity::class,
        CharacterRecordEntity::class,
        LocationRecordEntity::class,
        ProductionScheduleEntity::class,
        ShotBreakdownEntity::class,
        SoundPlanEntity::class,
        ProductionJobEntity::class,
        BlockchainNetworkEntity::class,
        TokenizedAssetEntity::class,
        SmartContractEntity::class,
        CrossChainTransferEntity::class,
        BlockchainSecurityAlertEntity::class,
        ApiEndpointEntity::class,
        SecurityVulnerabilityEntity::class,
        ContractSecurityScanEntity::class,
        SecurityAuditReportEntity::class,
        IpValuationAssetEntity::class,
        IpValuationMethodEntity::class,
        IpValueCreationPlanEntity::class,
        IpAppraiserEngagementEntity::class,
        MarketComparableTransactionEntity::class,
        IpValuationReportEntity::class,
        MusicAssetEntity::class,
        MusicArrangementEntity::class,
        MusicContributorCreditEntity::class,
        MusicRevisionHistoryEntity::class,
        MusicRoyaltyRecordEntity::class,
        NftCollectionEntity::class,
        NftDraftAssetEntity::class,
        NftGitHubRepoPolicyEntity::class,
        NftMarketplaceConnectorEntity::class,
        NftBuilderConnectorEntity::class,
        NftAuditOperationEntity::class,
        NftServiceAccountDelegationEntity::class,
        NftMarketplaceListingEntity::class,
        NftAgentRepoWorkflowEntity::class,
        CbAccountOrderPreviewEntity::class,
        CbBaseAssetLinkEntity::class,
        CbPaymentInvoiceEntity::class,
        CbAgentKitSecurityPolicyEntity::class,
        CbAllowedDestinationEntity::class,
        CbControlAuditEventEntity::class,
        MasterIpAssetRecordEntity::class,
        DualDriveAccountConfigEntity::class,
        MasterIpIngestionBatchEntity::class,
        NexusWorkspaceEntity::class,
        NexusSecurityCheckEntity::class,
        NexusDeploymentRecordEntity::class,
        NexusGasSponsorshipLedgerEntity::class,
        LiveBaseAssetQuoteEntity::class,
        ExchangeAgentEntity::class,
        ExchangeSkillEntity::class,
        ExchangeExecutionRecordEntity::class,
        AgentCommsMessageEntity::class,
        BuiltAgentToolEntity::class,
        DevWorkspaceFileEntity::class,
        DevRepoCommitEntity::class,
        DevToolRegistryEntity::class,
        DevBuildTestReportEntity::class,
        SmartContractArtifactEntity::class,
        BaseBroadcastBatchEntity::class,
        BaseBroadcastAssetItemEntity::class,
        AgentDevCapabilityEntity::class,
        AgentDevTaskEntity::class,
        BusinessToolRegistryEntity::class,
        BusinessMasterRecordEntity::class,
        CorporateFormationFilingEntity::class,
        BusinessContractEntity::class,
        AccountingLedgerTransactionEntity::class,
        BusinessWorkflowRunEntity::class,
        ExternalServiceOrderEntity::class,
        BusinessOpsAuditEntity::class,
        EnterpriseRbacPolicyEntity::class,
        SecurityAuthorizationGateEntity::class,
        SecurityIncidentV4Entity::class,
        ContinuityRecoveryPlanEntity::class,
        UniversalAssetRecordEntity::class,
        UniversalAssetTransferRecordEntity::class,
        UniversalTransferReceiptEntity::class,
        UccProviderRecordEntity::class,
        UccFilingRecordEntity::class,
        UccProviderOperationLogEntity::class,
        FinOsEntityAccountEntity::class,
        FinOsTreasuryAccountEntity::class,
        FinOsCustomerEntity::class,
        FinOsSubscriptionEntity::class,
        FinOsInvoiceEntity::class,
        FinOsCollateralPledgeEntity::class,
        FinOsCapitalFacilityEntity::class,
        FinOsRoyaltyStatementEntity::class,
        UniversalTransactionEntity::class,
    ],
    version = 33,
    exportSchema = false,
)
abstract class AnikaDatabase : RoomDatabase() {
    abstract fun creatorLinkDao(): CreatorLinkDao
    abstract fun ledgerAuditDao(): LedgerAuditDao
    abstract fun verifiedAssetDao(): VerifiedAssetDao
    abstract fun recipeDeedDao(): RecipeDeedDao
    abstract fun ownershipAttestationDao(): OwnershipAttestationDao
    abstract fun ethPriceAlertDao(): EthPriceAlertDao
    abstract fun agentTradeProposalDao(): AgentTradeProposalDao
    abstract fun rpcNodePingDao(): RpcNodePingDao
    abstract fun dataRevenueDisclosureDao(): DataRevenueDisclosureDao
    abstract fun onchainDeploymentDao(): OnchainDeploymentDao
    abstract fun museSocialDao(): MuseSocialDao
    abstract fun autonomousDao(): AutonomousV63Dao
    abstract fun museAcademyDao(): MuseAcademyV8Dao
    abstract fun universalConnectDao(): UniversalConnectDao
    abstract fun movieStudioDao(): MovieStudioDao
    abstract fun blockchainDao(): BlockchainDao
    abstract fun securityIntelligenceDao(): SecurityIntelligenceDao
    abstract fun ipValuationDao(): IpValuationDao
    abstract fun musicAssetDao(): MusicAssetDao
    abstract fun nftAgentDao(): NftAgentDao
    abstract fun coinbaseControlDao(): CoinbaseControlDao
    abstract fun masterIpCatalogDao(): MasterIpCatalogDao
    abstract fun nexusToolboxDao(): NexusToolboxDao
    abstract fun garciaExchangeDao(): GarciaExchangeDao
    abstract fun aiDevPlatformDao(): AiDevPlatformDao
    abstract fun museBusinessOpsDao(): MuseBusinessOpsDao
    abstract fun universalAssetMobilityDao(): UniversalAssetMobilityDao
    abstract fun uccProviderDao(): UccProviderDao
    abstract fun anikaFinOsDao(): AnikaFinOsDao

    companion object {
        @Volatile
        private var INSTANCE: AnikaDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ledger_audit_entries` (
                        `transactionId` TEXT NOT NULL,
                        `seq` INTEGER NOT NULL,
                        `block` INTEGER NOT NULL,
                        `timestamp` TEXT NOT NULL,
                        `sourceNode` TEXT NOT NULL,
                        `targetNode` TEXT NOT NULL,
                        `amountUsd` INTEGER NOT NULL,
                        `rail` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `txHash` TEXT NOT NULL,
                        `merkleProof` TEXT NOT NULL,
                        PRIMARY KEY(`transactionId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `verified_asset_records` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `docketOrReceipt` TEXT NOT NULL,
                        `dateLabel` TEXT NOT NULL,
                        `valuationUsd` INTEGER NOT NULL,
                        `secondaryValueLabel` TEXT NOT NULL,
                        `anchorOrSigner` TEXT NOT NULL,
                        `referenceHash` TEXT NOT NULL,
                        `explorerUrl` TEXT,
                        `statusBadge` TEXT NOT NULL,
                        `isVisible` INTEGER NOT NULL DEFAULT 1,
                        `sortOrder` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_deed_registry` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `valuationUsd` INTEGER NOT NULL,
                        `considerationBorrowedUsd` INTEGER NOT NULL,
                        `settlementRail` TEXT NOT NULL,
                        `deedIdentifier` TEXT NOT NULL,
                        `grantee` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ownership_attestations` (
                        `id` TEXT NOT NULL,
                        `assetTitle` TEXT NOT NULL,
                        `assetIdentifier` TEXT NOT NULL,
                        `signerAddress` TEXT NOT NULL,
                        `recoveredAddress` TEXT NOT NULL,
                        `signatureHex` TEXT NOT NULL,
                        `challengeMessage` TEXT NOT NULL,
                        `verifiedAtUtc` TEXT NOT NULL,
                        `matchesAnikaTreasury` INTEGER NOT NULL DEFAULT 0,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `eth_price_alerts` (
                        `id` TEXT NOT NULL,
                        `direction` TEXT NOT NULL,
                        `thresholdUsd` REAL NOT NULL,
                        `isEnabled` INTEGER NOT NULL DEFAULT 1,
                        `lastTriggeredPriceUsd` REAL,
                        `lastTriggeredAtUtc` TEXT,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `agent_trade_proposals` (
                        `id` TEXT NOT NULL,
                        `instruction` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `tokenIn` TEXT NOT NULL,
                        `tokenOut` TEXT NOT NULL,
                        `amountIn` TEXT NOT NULL,
                        `routerTo` TEXT NOT NULL,
                        `slippageBps` INTEGER NOT NULL,
                        `reason` TEXT NOT NULL,
                        `estimatedUsd` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `policyVerdict` TEXT NOT NULL,
                        `executionMode` TEXT NOT NULL,
                        `agentSummary` TEXT NOT NULL,
                        `createdAtUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `rpc_node_ping_status` (
                        `endpointUrl` TEXT NOT NULL,
                        `lastSuccessfulPingEpochMs` INTEGER,
                        `lastSuccessfulPingUtc` TEXT,
                        `lastAttemptEpochMs` INTEGER NOT NULL,
                        `lastAttemptUtc` TEXT NOT NULL,
                        `lastLatencyMs` INTEGER NOT NULL,
                        `lastHttpStatus` INTEGER NOT NULL,
                        `gatewayTimeoutCount` INTEGER NOT NULL DEFAULT 0,
                        `consecutiveFailures` INTEGER NOT NULL DEFAULT 0,
                        `lastBlockNumber` INTEGER,
                        `lastErrorMessage` TEXT,
                        `isHealthy` INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(`endpointUrl`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `data_revenue_disclosures` (
                        `id` TEXT NOT NULL,
                        `partnerKey` TEXT NOT NULL,
                        `partnerName` TEXT NOT NULL,
                        `recipientEntity` TEXT NOT NULL,
                        `dataCategory` TEXT NOT NULL,
                        `dataVolumeMb` REAL NOT NULL,
                        `grossPaidUsd` REAL NOT NULL,
                        `userSharePercent` REAL NOT NULL,
                        `userShareUsd` REAL NOT NULL,
                        `settlementWalletAddress` TEXT NOT NULL,
                        `settlementRail` TEXT NOT NULL,
                        `agreementId` TEXT NOT NULL,
                        `disclosureSource` TEXT NOT NULL,
                        `txReference` TEXT NOT NULL,
                        `timestampUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `onchain_deployments_intents` (
                        `id` TEXT NOT NULL,
                        `recordType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `contractOrTokenAddress` TEXT NOT NULL,
                        `txHashOrSignature` TEXT NOT NULL,
                        `chainId` INTEGER NOT NULL DEFAULT 8453,
                        `amountLabel` TEXT NOT NULL DEFAULT '',
                        `payloadJson` TEXT NOT NULL DEFAULT '',
                        `status` TEXT NOT NULL DEFAULT 'SUBMITTED',
                        `timestampUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `verified_asset_records` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'Verified'")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_accounts` (
                        `id` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `handle` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `accountIdentifier` TEXT NOT NULL,
                        `connectionStatus` TEXT NOT NULL,
                        `supportedCapabilitiesCsv` TEXT NOT NULL,
                        `unsupportedNotes` TEXT NOT NULL,
                        `credentialRefId` TEXT,
                        `lastVerifiedAtUtc` TEXT,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_content_assets` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `assetType` TEXT NOT NULL,
                        `songTitle` TEXT NOT NULL,
                        `frequencyHz` INTEGER NOT NULL,
                        `bpm` INTEGER NOT NULL,
                        `visualWorldId` TEXT,
                        `mediaUrlOrPath` TEXT NOT NULL,
                        `aspectRatio` TEXT NOT NULL,
                        `durationSec` INTEGER NOT NULL,
                        `targetPlatformsCsv` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_content_drafts` (
                        `id` TEXT NOT NULL,
                        `campaignId` TEXT NOT NULL,
                        `contentAssetId` TEXT,
                        `platform` TEXT NOT NULL,
                        `brandOwner` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `caption` TEXT NOT NULL,
                        `hashtags` TEXT NOT NULL,
                        `callToAction` TEXT NOT NULL,
                        `hookLine` TEXT NOT NULL,
                        `mediaSpecSummary` TEXT NOT NULL,
                        `contentHash` TEXT NOT NULL,
                        `isDuplicateFlagged` INTEGER NOT NULL,
                        `modelUsed` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_campaigns` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `brandTemplate` TEXT NOT NULL,
                        `objective` TEXT NOT NULL,
                        `targetSongTitle` TEXT NOT NULL,
                        `targetVideoAssetId` TEXT,
                        `targetPlatformsCsv` TEXT NOT NULL,
                        `dailyScheduleRule` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `adSpendApproved` INTEGER NOT NULL,
                        `budgetLimitUsd` REAL NOT NULL,
                        `createdAtUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_publishing_jobs` (
                        `id` TEXT NOT NULL,
                        `correlationId` TEXT NOT NULL,
                        `idempotencyKey` TEXT NOT NULL,
                        `campaignId` TEXT NOT NULL,
                        `draftId` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `scheduleFrequency` TEXT NOT NULL,
                        `scheduledAtUtc` TEXT NOT NULL,
                        `scheduledEpochMs` INTEGER NOT NULL,
                        `workflowStage` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `attemptCount` INTEGER NOT NULL,
                        `maxRetries` INTEGER NOT NULL,
                        `nextRetryEpochMs` INTEGER,
                        `lastError` TEXT,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_social_publishing_jobs_idempotencyKey` ON `social_publishing_jobs` (`idempotencyKey`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_publishing_attempts` (
                        `id` TEXT NOT NULL,
                        `jobId` TEXT NOT NULL,
                        `correlationId` TEXT NOT NULL,
                        `idempotencyKey` TEXT NOT NULL,
                        `attemptNumber` INTEGER NOT NULL,
                        `platform` TEXT NOT NULL,
                        `outcome` TEXT NOT NULL,
                        `httpStatusCode` INTEGER,
                        `remotePostId` TEXT,
                        `remotePostUrl` TEXT,
                        `errorMessage` TEXT,
                        `attemptedAtUtc` TEXT NOT NULL,
                        `attemptedEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_approval_records` (
                        `id` TEXT NOT NULL,
                        `correlationId` TEXT NOT NULL,
                        `targetType` TEXT NOT NULL,
                        `targetId` TEXT NOT NULL,
                        `actionSummary` TEXT NOT NULL,
                        `approverName` TEXT NOT NULL,
                        `decision` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `decidedAtUtc` TEXT NOT NULL,
                        `decidedEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_published_posts` (
                        `id` TEXT NOT NULL,
                        `jobId` TEXT NOT NULL,
                        `idempotencyKey` TEXT NOT NULL,
                        `campaignId` TEXT NOT NULL,
                        `draftId` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `remotePostId` TEXT NOT NULL,
                        `remotePostUrl` TEXT NOT NULL,
                        `captionSnapshot` TEXT NOT NULL,
                        `publishedAtUtc` TEXT NOT NULL,
                        `publishedEpochMs` INTEGER NOT NULL,
                        `verificationNote` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_social_published_posts_idempotencyKey` ON `social_published_posts` (`idempotencyKey`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_engagement_snapshots` (
                        `id` TEXT NOT NULL,
                        `publishedPostId` TEXT,
                        `campaignId` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `trafficType` TEXT NOT NULL,
                        `views` INTEGER NOT NULL,
                        `watchTimeSeconds` INTEGER NOT NULL,
                        `shares` INTEGER NOT NULL,
                        `saves` INTEGER NOT NULL,
                        `comments` INTEGER NOT NULL,
                        `likes` INTEGER NOT NULL,
                        `clicks` INTEGER NOT NULL,
                        `sourceLabel` TEXT NOT NULL,
                        `capturedAtUtc` TEXT NOT NULL,
                        `capturedEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_audience_snapshots` (
                        `id` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `followersTotal` INTEGER NOT NULL,
                        `followerDelta` INTEGER NOT NULL,
                        `viewsTotal` INTEGER NOT NULL,
                        `watchTimeHours` REAL NOT NULL,
                        `engagementRatePercent` REAL NOT NULL,
                        `topRegion` TEXT NOT NULL,
                        `capturedAtUtc` TEXT NOT NULL,
                        `capturedEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_revenue_attributions` (
                        `id` TEXT NOT NULL,
                        `campaignId` TEXT NOT NULL,
                        `publishedPostId` TEXT,
                        `platform` TEXT NOT NULL,
                        `trafficSource` TEXT NOT NULL,
                        `conversionCount` INTEGER NOT NULL,
                        `grossRevenueUsd` REAL NOT NULL,
                        `adSpendUsd` REAL NOT NULL,
                        `attributionNote` TEXT NOT NULL,
                        `isConversionVerified` INTEGER NOT NULL,
                        `recordedAtUtc` TEXT NOT NULL,
                        `recordedEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_credential_refs` (
                        `id` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `keyAlias` TEXT NOT NULL,
                        `keystoreEncryptedBlobRef` TEXT NOT NULL,
                        `handleMasked` TEXT NOT NULL,
                        `grantedScopesCsv` TEXT NOT NULL,
                        `isRevoked` INTEGER NOT NULL,
                        `authMode` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `social_audit_events` (
                        `id` TEXT NOT NULL,
                        `correlationId` TEXT NOT NULL,
                        `agentName` TEXT NOT NULL,
                        `toolId` TEXT NOT NULL,
                        `eventType` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `detail` TEXT NOT NULL,
                        `approvalRequired` INTEGER NOT NULL,
                        `isApproved` INTEGER NOT NULL,
                        `timestampUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `autonomous_tasks` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `division` TEXT NOT NULL,
                        `autonomyLevel` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `priority` TEXT NOT NULL,
                        `payload` TEXT NOT NULL,
                        `assignedAgentId` TEXT NOT NULL,
                        `verificationEvidence` TEXT NOT NULL,
                        `requiresApproval` INTEGER NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `completedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `autonomous_agents` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `division` TEXT NOT NULL,
                        `roleDescription` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `activeTaskId` TEXT,
                        `tasksCompletedCount` INTEGER NOT NULL,
                        `successRate` REAL NOT NULL,
                        `lastUpdatedEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `system_incidents` (
                        `id` TEXT NOT NULL,
                        `subsystem` TEXT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `recoveryEvidence` TEXT NOT NULL,
                        `detectedAtEpochMs` INTEGER NOT NULL,
                        `resolvedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `agent_audit_records` (
                        `id` TEXT NOT NULL,
                        `agentId` TEXT NOT NULL,
                        `taskId` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `verificationEvidence` TEXT NOT NULL,
                        `epochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `corporate_knowledge_nodes` (
                        `id` TEXT NOT NULL,
                        `area` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `source` TEXT NOT NULL,
                        `verificationStatus` INTEGER NOT NULL,
                        `responsibleDivision` TEXT NOT NULL,
                        `dependencies` TEXT NOT NULL,
                        `financialImplications` TEXT NOT NULL,
                        `operationalStatus` TEXT NOT NULL,
                        `relatedProjects` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `executive_curriculum_lessons` (
                        `id` TEXT NOT NULL,
                        `level` INTEGER NOT NULL,
                        `levelTitle` TEXT NOT NULL,
                        `topic` TEXT NOT NULL,
                        `learningObjectives` TEXT NOT NULL,
                        `practicalAssignment` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `competencyScore` INTEGER NOT NULL,
                        `evidenceSummary` TEXT NOT NULL,
                        `completedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `financial_intelligence_metrics` (
                        `id` TEXT NOT NULL,
                        `metricName` TEXT NOT NULL,
                        `metricCategory` TEXT NOT NULL,
                        `amountUsd` REAL NOT NULL,
                        `period` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `evidenceSource` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `corporate_product_portfolio` (
                        `id` TEXT NOT NULL,
                        `productName` TEXT NOT NULL,
                        `stage` TEXT NOT NULL,
                        `customerProblem` TEXT NOT NULL,
                        `marketDemand` TEXT NOT NULL,
                        `techStack` TEXT NOT NULL,
                        `revenueModel` TEXT NOT NULL,
                        `monthlyRecurringRevenueUsd` REAL NOT NULL,
                        `customerCount` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sprint_milestones` (
                        `id` TEXT NOT NULL,
                        `dateRange` TEXT NOT NULL,
                        `phaseTitle` TEXT NOT NULL,
                        `focusAreas` TEXT NOT NULL,
                        `deliverable` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `verificationNotes` TEXT NOT NULL,
                        `epochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `universal_agents` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `platformType` TEXT NOT NULL,
                        `protocol` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `capabilities` TEXT NOT NULL,
                        `assignedDivision` TEXT NOT NULL,
                        `activeWalletAddress` TEXT,
                        `spendingBudgetUsd` REAL NOT NULL,
                        `spentAmountUsd` REAL NOT NULL,
                        `requiresApprovalForPayments` INTEGER NOT NULL,
                        `lastActiveEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `universal_connections` (
                        `id` TEXT NOT NULL,
                        `providerName` TEXT NOT NULL,
                        `connectionType` TEXT NOT NULL,
                        `endpointUrl` TEXT NOT NULL,
                        `authStatus` TEXT NOT NULL,
                        `scopes` TEXT NOT NULL,
                        `lastSyncEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `agent_task_delegations` (
                        `id` TEXT NOT NULL,
                        `sourceAgentId` TEXT NOT NULL,
                        `targetAgentId` TEXT NOT NULL,
                        `taskTitle` TEXT NOT NULL,
                        `payload` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `resultSummary` TEXT NOT NULL,
                        `usdcCost` REAL NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `completedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `agent_payment_records` (
                        `id` TEXT NOT NULL,
                        `agentId` TEXT NOT NULL,
                        `recipientService` TEXT NOT NULL,
                        `paymentProtocol` TEXT NOT NULL,
                        `amountUsd` REAL NOT NULL,
                        `assetSymbol` TEXT NOT NULL,
                        `txHash` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `verificationEvidence` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nexus_audit_ledger` (
                        `id` TEXT NOT NULL,
                        `agentId` TEXT NOT NULL,
                        `actionCategory` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `verificationEvidence` TEXT NOT NULL,
                        `epochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `movie_projects` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `logline` TEXT NOT NULL,
                        `synopsis` TEXT NOT NULL,
                        `directorAgent` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `targetReleaseDate` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `screenplay_acts` (
                        `id` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `actNumber` INTEGER NOT NULL,
                        `actTitle` TEXT NOT NULL,
                        `actContent` TEXT NOT NULL,
                        `wordCount` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `character_records` (
                        `id` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `characterName` TEXT NOT NULL,
                        `roleType` TEXT NOT NULL,
                        `castActor` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `backstory` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `location_records` (
                        `id` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `locationName` TEXT NOT NULL,
                        `setType` TEXT NOT NULL,
                        `requirements` TEXT NOT NULL,
                        `estimatedCost` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `production_schedules` (
                        `id` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `phaseName` TEXT NOT NULL,
                        `scheduledDate` TEXT NOT NULL,
                        `assignedAgentOrCrew` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shot_breakdowns` (
                        `id` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `sceneNumber` INTEGER NOT NULL,
                        `shotNumber` INTEGER NOT NULL,
                        `cameraAngle` TEXT NOT NULL,
                        `lens` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `estimatedDurationSec` INTEGER NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sound_plans` (
                        `id` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `cueNumber` INTEGER NOT NULL,
                        `cueTitle` TEXT NOT NULL,
                        `audioType` TEXT NOT NULL,
                        `frequencyHzBpm` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `production_jobs` (
                        `id` TEXT NOT NULL,
                        `projectId` TEXT NOT NULL,
                        `jobType` TEXT NOT NULL,
                        `jobStatus` TEXT NOT NULL,
                        `progressPercent` INTEGER NOT NULL,
                        `outputUri` TEXT,
                        `errorDetails` TEXT,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `blockchain_networks` (
                        `id` TEXT NOT NULL,
                        `chainId` INTEGER NOT NULL,
                        `networkName` TEXT NOT NULL,
                        `rpcEndpointUrl` TEXT NOT NULL,
                        `nativeCurrency` TEXT NOT NULL,
                        `isPrimary` INTEGER NOT NULL,
                        `healthStatus` TEXT NOT NULL,
                        `lastBlockNumber` INTEGER NOT NULL,
                        `lastLatencyMs` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `tokenized_assets` (
                        `id` TEXT NOT NULL,
                        `assetCategory` TEXT NOT NULL,
                        `assetName` TEXT NOT NULL,
                        `ownerController` TEXT NOT NULL,
                        `valuationUsd` REAL NOT NULL,
                        `tokenStandard` TEXT NOT NULL,
                        `contractAddress` TEXT NOT NULL,
                        `chainId` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `documentationRef` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `smart_contracts` (
                        `id` TEXT NOT NULL,
                        `contractName` TEXT NOT NULL,
                        `contractType` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `chainId` INTEGER NOT NULL,
                        `abiSummary` TEXT NOT NULL,
                        `isVerified` INTEGER NOT NULL,
                        `deploymentTimestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cross_chain_transfers` (
                        `id` TEXT NOT NULL,
                        `sourceChainId` INTEGER NOT NULL,
                        `destChainId` INTEGER NOT NULL,
                        `assetSymbol` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `bridgeProvider` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `txHash` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `blockchain_security_alerts` (
                        `id` TEXT NOT NULL,
                        `alertLevel` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `recommendation` TEXT NOT NULL,
                        `resolved` INTEGER NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `api_endpoints` (
                        `id` TEXT NOT NULL,
                        `endpointName` TEXT NOT NULL,
                        `method` TEXT NOT NULL,
                        `url` TEXT NOT NULL,
                        `authRequired` INTEGER NOT NULL,
                        `rateLimitPerMin` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `lastScannedEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `security_vulnerabilities` (
                        `id` TEXT NOT NULL,
                        `vulnerabilityTitle` TEXT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `remediationProposal` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `detectedTimestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `contract_security_scans` (
                        `id` TEXT NOT NULL,
                        `contractName` TEXT NOT NULL,
                        `toolName` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `findingsSummary` TEXT NOT NULL,
                        `scanTimestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `security_audit_reports` (
                        `id` TEXT NOT NULL,
                        `reportTitle` TEXT NOT NULL,
                        `auditorAgent` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `evidenceHash` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ip_valuation_assets` (
                        `id` TEXT NOT NULL,
                        `assetName` TEXT NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `ipCategory` TEXT NOT NULL,
                        `registrationId` TEXT NOT NULL,
                        `ownerAssignedValueUsd` REAL NOT NULL,
                        `askingPriceUsd` REAL NOT NULL,
                        `aiIndicativeValueUsd` REAL NOT NULL,
                        `valuationStatus` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ip_valuation_methods` (
                        `id` TEXT NOT NULL,
                        `assetId` TEXT NOT NULL,
                        `methodType` TEXT NOT NULL,
                        `valuationAmountUsd` REAL NOT NULL,
                        `methodologySummary` TEXT NOT NULL,
                        `confidenceScore` REAL NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ip_value_creation_plans` (
                        `id` TEXT NOT NULL,
                        `assetId` TEXT NOT NULL,
                        `strategyTitle` TEXT NOT NULL,
                        `targetMetric` TEXT NOT NULL,
                        `projectedValueIncreaseUsd` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ip_appraiser_engagements` (
                        `id` TEXT NOT NULL,
                        `assetId` TEXT NOT NULL,
                        `appraiserName` TEXT NOT NULL,
                        `specialization` TEXT NOT NULL,
                        `engagementStatus` TEXT NOT NULL,
                        `reportDate` TEXT NOT NULL,
                        `deliverables` TEXT NOT NULL,
                        `verifiedCredentials` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `ip_valuation_assets` ADD COLUMN `incomeBasedEstimateUsd` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `ip_valuation_assets` ADD COLUMN `marketComparableEstimateUsd` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `ip_valuation_assets` ADD COLUMN `costBasedEstimateUsd` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `ip_valuation_assets` ADD COLUMN `strategicValueUsd` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `ip_valuation_assets` ADD COLUMN `independentAppraisalValueUsd` REAL")
                db.execSQL("ALTER TABLE `ip_valuation_assets` ADD COLUMN `collateralLtvValuationUsd` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `ip_valuation_assets` ADD COLUMN `targetLicensingPriceUsd` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `ip_valuation_assets` ADD COLUMN `minimumAcceptableSalePriceUsd` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `ip_valuation_assets` ADD COLUMN `evidenceNotes` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `ip_valuation_assets` ADD COLUMN `isTestData` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `universal_agents` ADD COLUMN `builderCode` TEXT")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `market_comparable_transactions` (
                        `id` TEXT NOT NULL,
                        `assetId` TEXT NOT NULL,
                        `comparableAssetTitle` TEXT NOT NULL,
                        `ipCategory` TEXT NOT NULL,
                        `transactionType` TEXT NOT NULL,
                        `transactionPriceUsd` REAL NOT NULL,
                        `currency` TEXT NOT NULL,
                        `sourceName` TEXT NOT NULL,
                        `transactionDate` TEXT NOT NULL,
                        `adjustmentsApplied` TEXT NOT NULL,
                        `comparabilityLimitations` TEXT NOT NULL,
                        `isTestData` INTEGER NOT NULL DEFAULT 0,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ip_valuation_reports` (
                        `id` TEXT NOT NULL,
                        `assetId` TEXT NOT NULL,
                        `assetName` TEXT NOT NULL,
                        `valuationPurpose` TEXT NOT NULL,
                        `ownerAssignedValueUsd` REAL NOT NULL,
                        `askingPriceUsd` REAL NOT NULL,
                        `incomeBasedEstimateUsd` REAL NOT NULL,
                        `marketComparableEstimateUsd` REAL NOT NULL,
                        `aiIndicativeValueUsd` REAL NOT NULL,
                        `independentAppraisalValueUsd` REAL,
                        `reportJson` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `music_assets` (
                        `id` TEXT NOT NULL,
                        `trackTitle` TEXT NOT NULL,
                        `artistCredits` TEXT NOT NULL,
                        `catalogOwner` TEXT NOT NULL,
                        `organization` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `releaseType` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `bpm` INTEGER NOT NULL,
                        `musicalKey` TEXT NOT NULL,
                        `frequencyReferences` TEXT NOT NULL,
                        `productionElements` TEXT NOT NULL,
                        `productionDirection` TEXT NOT NULL,
                        `ipClassification` TEXT NOT NULL,
                        `compositionOwnership` TEXT NOT NULL,
                        `masterRecordingOwnership` TEXT NOT NULL,
                        `ownershipChainNote` TEXT NOT NULL,
                        `isrcCode` TEXT NOT NULL,
                        `upcCode` TEXT NOT NULL,
                        `publishingIdentifier` TEXT NOT NULL,
                        `coverArtUrl` TEXT NOT NULL,
                        `musicVideoUrl` TEXT NOT NULL,
                        `audioMasterUri` TEXT NOT NULL,
                        `audioFormat` TEXT NOT NULL,
                        `digitalProvenanceSha256` TEXT NOT NULL,
                        `blockchainProvenanceRef` TEXT,
                        `isBlockchainRecorded` INTEGER NOT NULL DEFAULT 0,
                        `isCopyrightRegistered` INTEGER NOT NULL DEFAULT 0,
                        `isValuationCertified` INTEGER NOT NULL DEFAULT 0,
                        `technologyPositioningSummary` TEXT NOT NULL,
                        `sourceTrackReference` TEXT NOT NULL,
                        `integrationSummary` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `music_arrangements` (
                        `id` TEXT NOT NULL,
                        `assetId` TEXT NOT NULL,
                        `arrangementTitle` TEXT NOT NULL,
                        `arrangementType` TEXT NOT NULL,
                        `isSourceOriginal` INTEGER NOT NULL,
                        `performers` TEXT NOT NULL,
                        `lyricsText` TEXT NOT NULL,
                        `productionNotes` TEXT NOT NULL,
                        `versionTag` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `music_contributor_credits` (
                        `id` TEXT NOT NULL,
                        `assetId` TEXT NOT NULL,
                        `contributorName` TEXT NOT NULL,
                        `roleTitle` TEXT NOT NULL,
                        `vocalRegisterOrSpecialty` TEXT NOT NULL,
                        `contributionScope` TEXT NOT NULL,
                        `royaltySplitPercent` REAL NOT NULL,
                        `creditStatus` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `music_revision_history` (
                        `id` TEXT NOT NULL,
                        `assetId` TEXT NOT NULL,
                        `versionLabel` TEXT NOT NULL,
                        `changeSummary` TEXT NOT NULL,
                        `author` TEXT NOT NULL,
                        `provenanceDigestSha256` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `music_royalty_records` (
                        `id` TEXT NOT NULL,
                        `assetId` TEXT NOT NULL,
                        `recipientName` TEXT NOT NULL,
                        `revenueSource` TEXT NOT NULL,
                        `amountUsd` REAL NOT NULL,
                        `payoutStatus` TEXT NOT NULL,
                        `txReference` TEXT NOT NULL,
                        `recordedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nft_collections` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `symbol` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `chainName` TEXT NOT NULL,
                        `chainId` INTEGER NOT NULL,
                        `contractAddress` TEXT,
                        `creatorAddress` TEXT NOT NULL,
                        `royaltyBps` INTEGER NOT NULL,
                        `standard` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nft_draft_assets` (
                        `id` TEXT NOT NULL,
                        `collectionId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `artPrompt` TEXT NOT NULL,
                        `imageLocalPath` TEXT NOT NULL,
                        `imageModelUsed` TEXT NOT NULL,
                        `attributesJson` TEXT NOT NULL,
                        `tokenMetadataJson` TEXT NOT NULL,
                        `provenanceSha256` TEXT NOT NULL,
                        `creatorAttribution` TEXT NOT NULL,
                        `ownerAttribution` TEXT NOT NULL,
                        `mintStatus` TEXT NOT NULL,
                        `preparedTxTo` TEXT,
                        `preparedTxDataHex` TEXT,
                        `preparedTxValueWeiHex` TEXT,
                        `preparedChainId` INTEGER NOT NULL,
                        `signedTxHash` TEXT,
                        `marketplacePublishStatus` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nft_github_repo_policies` (
                        `id` TEXT NOT NULL,
                        `owner` TEXT NOT NULL,
                        `repo` TEXT NOT NULL,
                        `defaultBranch` TEXT NOT NULL,
                        `installationId` TEXT NOT NULL,
                        `authMode` TEXT NOT NULL,
                        `isAllowlisted` INTEGER NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nft_marketplace_connectors` (
                        `id` TEXT NOT NULL,
                        `providerKey` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `docsUrl` TEXT NOT NULL,
                        `apiBaseUrl` TEXT NOT NULL,
                        `supportedChainsCsv` TEXT NOT NULL,
                        `adapterStatus` TEXT NOT NULL,
                        `capabilitiesCsv` TEXT NOT NULL,
                        `lastDiscoverySummary` TEXT NOT NULL,
                        `lastCheckedEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nft_builder_connectors` (
                        `id` TEXT NOT NULL,
                        `connectorName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `endpointOrPackage` TEXT NOT NULL,
                        `authModel` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `lastPingUtc` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nft_audit_operations` (
                        `id` TEXT NOT NULL,
                        `draftId` TEXT,
                        `operationType` TEXT NOT NULL,
                        `actorAgent` TEXT NOT NULL,
                        `networkOrPlatform` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `txOrPrReference` TEXT NOT NULL,
                        `detailSummary` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `nft_draft_assets` ADD COLUMN `assetMediaType` TEXT NOT NULL DEFAULT 'ARTWORK'")
                db.execSQL("ALTER TABLE `nft_draft_assets` ADD COLUMN `tokenStandard` TEXT NOT NULL DEFAULT 'ERC-721'")
                db.execSQL("ALTER TABLE `nft_draft_assets` ADD COLUMN `tokenIdOrSupply` TEXT NOT NULL DEFAULT '1'")
                db.execSQL("ALTER TABLE `nft_draft_assets` ADD COLUMN `sourceMusicAssetId` TEXT")
                db.execSQL("ALTER TABLE `nft_draft_assets` ADD COLUMN `onchainVerificationStatus` TEXT NOT NULL DEFAULT 'UNVERIFIED'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nft_service_delegations` (
                        `id` TEXT NOT NULL,
                        `agentName` TEXT NOT NULL,
                        `serviceAccountId` TEXT NOT NULL,
                        `scopeCsv` TEXT NOT NULL,
                        `requiresOperatorAuthorization` INTEGER NOT NULL,
                        `isDelegationActive` INTEGER NOT NULL,
                        `delegatedBy` TEXT NOT NULL,
                        `lastExecutedSummary` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nft_marketplace_listings` (
                        `id` TEXT NOT NULL,
                        `draftId` TEXT NOT NULL,
                        `assetName` TEXT NOT NULL,
                        `marketplaceKey` TEXT NOT NULL,
                        `tokenStandard` TEXT NOT NULL,
                        `listPriceEth` TEXT NOT NULL,
                        `currencySymbol` TEXT NOT NULL,
                        `royaltyBps` INTEGER NOT NULL,
                        `listingStatus` TEXT NOT NULL,
                        `externalOrderOrUrl` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nft_agent_repo_workflows` (
                        `id` TEXT NOT NULL,
                        `assignedAgent` TEXT NOT NULL,
                        `targetRepoFullName` TEXT NOT NULL,
                        `workflowType` TEXT NOT NULL,
                        `generatedFilePath` TEXT NOT NULL,
                        `generatedCodeOrPlan` TEXT NOT NULL,
                        `modelUsed` TEXT NOT NULL,
                        `executionStatus` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cb_account_orders` (
                        `id` TEXT NOT NULL,
                        `orderType` TEXT NOT NULL,
                        `productPair` TEXT NOT NULL,
                        `side` TEXT NOT NULL,
                        `amountLabel` TEXT NOT NULL,
                        `estimatedUsdValue` REAL NOT NULL,
                        `quotePriceUsd` REAL NOT NULL,
                        `status` TEXT NOT NULL,
                        `authBoundaryNote` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cb_base_asset_links` (
                        `id` TEXT NOT NULL,
                        `assetSymbol` TEXT NOT NULL,
                        `assetName` TEXT NOT NULL,
                        `standard` TEXT NOT NULL,
                        `contractAddress` TEXT NOT NULL,
                        `ownerAddress` TEXT NOT NULL,
                        `balanceLabel` TEXT NOT NULL,
                        `linkedDivision` TEXT NOT NULL,
                        `linkedProjectOrIpTitle` TEXT NOT NULL,
                        `verificationStatus` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cb_payment_invoices` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `assetSymbol` TEXT NOT NULL,
                        `amountDecimal` TEXT NOT NULL,
                        `estimatedUsd` REAL NOT NULL,
                        `recipientAddress` TEXT NOT NULL,
                        `contractAddress` TEXT,
                        `eip681Uri` TEXT NOT NULL,
                        `calldataHex` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `txHash` TEXT,
                        `verifiedBlockNumber` INTEGER,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cb_agentkit_policies` (
                        `id` TEXT NOT NULL,
                        `maxTxUsd` REAL NOT NULL,
                        `dailySpendLimitUsd` REAL NOT NULL,
                        `spentTodayUsd` REAL NOT NULL,
                        `requireHumanApproval` INTEGER NOT NULL,
                        `enforceAllowlist` INTEGER NOT NULL,
                        `separateAccountAndWalletAuth` INTEGER NOT NULL,
                        `zeroPrivateKeysStored` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cb_allowed_destinations` (
                        `id` TEXT NOT NULL,
                        `address` TEXT NOT NULL,
                        `label` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `chainId` INTEGER NOT NULL,
                        `isAllowed` INTEGER NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cb_control_audit_events` (
                        `id` TEXT NOT NULL,
                        `sourceLayer` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `targetOrPair` TEXT NOT NULL,
                        `amountOrValue` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `detailSummary` TEXT NOT NULL,
                        `txOrOrderRef` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `master_ip_assets` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `subcategory` TEXT NOT NULL,
                        `creatorAttribution` TEXT NOT NULL,
                        `ownerDeclaredValueUsd` REAL NOT NULL,
                        `ownerAskingPriceUsd` REAL NOT NULL,
                        `aiIndicativeEstimateUsd` REAL NOT NULL,
                        `collateralLtvLimitUsd` REAL NOT NULL,
                        `accountSource` TEXT NOT NULL,
                        `sourceAccountEmail` TEXT NOT NULL,
                        `originalFilename` TEXT NOT NULL,
                        `fileFormat` TEXT NOT NULL,
                        `durationOrSize` TEXT NOT NULL,
                        `creationDate` TEXT NOT NULL,
                        `descriptionAndFunction` TEXT NOT NULL,
                        `versionTag` TEXT NOT NULL,
                        `canonicalClusterId` TEXT NOT NULL,
                        `checksumOrSha256` TEXT NOT NULL,
                        `isDuplicate` INTEGER NOT NULL,
                        `duplicateResolution` TEXT NOT NULL,
                        `sourceDriveFolder` TEXT NOT NULL,
                        `evidenceNotes` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dual_drive_account_configs` (
                        `id` TEXT NOT NULL,
                        `account1Label` TEXT NOT NULL,
                        `account1Email` TEXT NOT NULL,
                        `account2Label` TEXT NOT NULL,
                        `account2Email` TEXT NOT NULL,
                        `autoDuplicateDetection` INTEGER NOT NULL,
                        `preserveAlternateVersions` INTEGER NOT NULL,
                        `totalAudioAssetsCount` INTEGER NOT NULL,
                        `totalVideoDocsAssetsCount` INTEGER NOT NULL,
                        `lastIngestionSummary` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `master_ip_ingestion_batches` (
                        `id` TEXT NOT NULL,
                        `batchTitle` TEXT NOT NULL,
                        `targetAccountSource` TEXT NOT NULL,
                        `totalItems` INTEGER NOT NULL,
                        `totalOwnerValueUsd` REAL NOT NULL,
                        `duplicatesDetected` INTEGER NOT NULL,
                        `versionsPreserved` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `detailsJson` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nexus_toolbox_workspaces` (
                        `id` TEXT NOT NULL,
                        `workspaceNumber` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `division` TEXT NOT NULL,
                        `linkedIpAssetId` TEXT NOT NULL,
                        `linkedIpAssetTitle` TEXT NOT NULL,
                        `templateKey` TEXT NOT NULL,
                        `contractName` TEXT NOT NULL,
                        `symbolOrTag` TEXT NOT NULL,
                        `ownerTreasuryAddress` TEXT NOT NULL,
                        `bytecodeHex` TEXT NOT NULL,
                        `solidityPreview` TEXT NOT NULL,
                        `abiJson` TEXT NOT NULL,
                        `networkName` TEXT NOT NULL,
                        `chainId` INTEGER NOT NULL,
                        `factoryName` TEXT NOT NULL,
                        `factoryAddress` TEXT NOT NULL,
                        `maxGasGwei` REAL NOT NULL,
                        `compileStatus` TEXT NOT NULL,
                        `securityStatus` TEXT NOT NULL,
                        `founderApproved` INTEGER NOT NULL,
                        `founderApprovedBy` TEXT NOT NULL,
                        `founderApprovedAtUtc` TEXT NOT NULL,
                        `deploymentStatus` TEXT NOT NULL,
                        `predictedAddress` TEXT NOT NULL,
                        `deployedAddress` TEXT NOT NULL,
                        `lastTxHash` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nexus_security_checks` (
                        `id` TEXT NOT NULL,
                        `workspaceId` TEXT NOT NULL,
                        `contractName` TEXT NOT NULL,
                        `checkCode` TEXT NOT NULL,
                        `checkTitle` TEXT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `passed` INTEGER NOT NULL,
                        `details` TEXT NOT NULL,
                        `verifiedAtUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nexus_deployment_records` (
                        `id` TEXT NOT NULL,
                        `workspaceId` TEXT NOT NULL,
                        `workspaceName` TEXT NOT NULL,
                        `contractName` TEXT NOT NULL,
                        `templateKey` TEXT NOT NULL,
                        `factoryName` TEXT NOT NULL,
                        `factoryAddress` TEXT NOT NULL,
                        `chainId` INTEGER NOT NULL,
                        `deployerAddress` TEXT NOT NULL,
                        `predictedAddress` TEXT NOT NULL,
                        `deployedAddress` TEXT NOT NULL,
                        `txHash` TEXT NOT NULL,
                        `founderApproved` INTEGER NOT NULL,
                        `founderApprovedBy` TEXT NOT NULL,
                        `walletAuthorized` INTEGER NOT NULL,
                        `cdpStatusAtDeploy` TEXT NOT NULL,
                        `estimatedGasUnits` INTEGER NOT NULL,
                        `gasPriceGwei` REAL NOT NULL,
                        `sponsoredByPaymaster` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `timestampUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nexus_gas_sponsorship_ledger` (
                        `id` TEXT NOT NULL,
                        `workspaceId` TEXT NOT NULL,
                        `workspaceName` TEXT NOT NULL,
                        `operationType` TEXT NOT NULL,
                        `chainId` INTEGER NOT NULL,
                        `estimatedGasUnits` INTEGER NOT NULL,
                        `gasPriceGwei` REAL NOT NULL,
                        `sponsoredEthAmount` REAL NOT NULL,
                        `sponsoredUsdAmount` REAL NOT NULL,
                        `paymasterStatus` TEXT NOT NULL,
                        `accountingStatus` TEXT NOT NULL,
                        `txReference` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `timestampUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `garcia_live_base_assets` (
                        `id` TEXT NOT NULL,
                        `symbol` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `assetClass` TEXT NOT NULL,
                        `standard` TEXT NOT NULL,
                        `contractAddress` TEXT NOT NULL,
                        `decimals` INTEGER NOT NULL,
                        `deploymentStatus` TEXT NOT NULL,
                        `bytecodeBytes` INTEGER NOT NULL,
                        `ownerAddress` TEXT NOT NULL,
                        `walletBalanceDecimal` REAL NOT NULL,
                        `totalSupplyFormatted` TEXT NOT NULL,
                        `unitPriceUsd` REAL NOT NULL,
                        `holdingValueUsd` REAL NOT NULL,
                        `priceSource` TEXT NOT NULL,
                        `tradeRouteTarget` TEXT NOT NULL,
                        `baseScanUrl` TEXT NOT NULL,
                        `lastSyncedBlock` INTEGER NOT NULL,
                        `lastSyncedUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `garcia_exchange_agents` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `systemPrompt` TEXT NOT NULL,
                        `assignedSkillIdsCsv` TEXT NOT NULL,
                        `maxTradeUsd` REAL NOT NULL,
                        `autoStopDrawdownPct` REAL NOT NULL,
                        `isAutoStopArmed` INTEGER NOT NULL,
                        `isKillSwitchTripped` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `lastTestSummary` TEXT NOT NULL,
                        `runCount` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `garcia_exchange_skills` (
                        `id` TEXT NOT NULL,
                        `skillKey` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `inputSchemaSummary` TEXT NOT NULL,
                        `executionPromptTemplate` TEXT NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `executionCount` INTEGER NOT NULL,
                        `lastOutputSummary` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `garcia_execution_records` (
                        `id` TEXT NOT NULL,
                        `orderOrSwapType` TEXT NOT NULL,
                        `pairOrRoute` TEXT NOT NULL,
                        `side` TEXT NOT NULL,
                        `amountInLabel` TEXT NOT NULL,
                        `amountOutLabel` TEXT NOT NULL,
                        `estimatedUsd` REAL NOT NULL,
                        `commissionOrGasUsd` REAL NOT NULL,
                        `slippageBps` INTEGER NOT NULL,
                        `routerOrExchangeTarget` TEXT NOT NULL,
                        `calldataHex` TEXT NOT NULL,
                        `txHashOrOrderId` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `baseBlockNumber` INTEGER NOT NULL,
                        `createdAtUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `garcia_agent_comms` (
                        `id` TEXT NOT NULL,
                        `fromAgentId` TEXT NOT NULL,
                        `fromAgentName` TEXT NOT NULL,
                        `toAgentId` TEXT NOT NULL,
                        `toAgentName` TEXT NOT NULL,
                        `topic` TEXT NOT NULL,
                        `messagePayload` TEXT NOT NULL,
                        `verificationHash` TEXT NOT NULL,
                        `taskStatus` TEXT NOT NULL,
                        `timestampUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `garcia_built_tools` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `specSummary` TEXT NOT NULL,
                        `actionInstruction` TEXT NOT NULL,
                        `generatedImplementation` TEXT NOT NULL,
                        `testStatus` TEXT NOT NULL,
                        `isPublishedToLauncher` INTEGER NOT NULL,
                        `createdByAgent` TEXT NOT NULL,
                        `runCount` INTEGER NOT NULL,
                        `lastRunResult` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_dev_workspace_files` (
                        `id` TEXT NOT NULL,
                        `relativePath` TEXT NOT NULL,
                        `moduleCategory` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `previousContent` TEXT NOT NULL,
                        `branchName` TEXT NOT NULL,
                        `versionNumber` INTEGER NOT NULL,
                        `isSandboxEditable` INTEGER NOT NULL,
                        `isReadOnlyProjectRef` INTEGER NOT NULL,
                        `sha256Digest` TEXT NOT NULL,
                        `lastModifiedByAgent` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_dev_repo_history` (
                        `id` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `branchName` TEXT NOT NULL,
                        `releaseTag` TEXT NOT NULL,
                        `commitHash` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `diffSummary` TEXT NOT NULL,
                        `affectedPathsCsv` TEXT NOT NULL,
                        `authorAgent` TEXT NOT NULL,
                        `remoteRepoStatus` TEXT NOT NULL,
                        `isRolledBack` INTEGER NOT NULL,
                        `createdAtUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_dev_tool_registry` (
                        `toolId` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `interfaceSignature` TEXT NOT NULL,
                        `implementationSource` TEXT NOT NULL,
                        `inputSchemaJson` TEXT NOT NULL,
                        `outputSchemaJson` TEXT NOT NULL,
                        `permissionTier` TEXT NOT NULL,
                        `versionTag` TEXT NOT NULL,
                        `createdByAgent` TEXT NOT NULL,
                        `unitTestStatus` TEXT NOT NULL,
                        `securityReviewStatus` TEXT NOT NULL,
                        `isCustomCreated` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `executionCount` INTEGER NOT NULL,
                        `avgLatencyMs` INTEGER NOT NULL,
                        `lastOutputSummary` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`toolId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_dev_build_reports` (
                        `id` TEXT NOT NULL,
                        `toolId` TEXT NOT NULL,
                        `reportType` TEXT NOT NULL,
                        `targetScope` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `findingsCount` INTEGER NOT NULL,
                        `summary` TEXT NOT NULL,
                        `detailLog` TEXT NOT NULL,
                        `triggeredByAgent` TEXT NOT NULL,
                        `durationMs` INTEGER NOT NULL,
                        `createdAtUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_dev_smart_contracts` (
                        `id` TEXT NOT NULL,
                        `contractName` TEXT NOT NULL,
                        `contractType` TEXT NOT NULL,
                        `symbolOrTag` TEXT NOT NULL,
                        `soliditySource` TEXT NOT NULL,
                        `interfaceSource` TEXT NOT NULL,
                        `deployScriptSource` TEXT NOT NULL,
                        `upgradePlanSource` TEXT NOT NULL,
                        `testSuiteSource` TEXT NOT NULL,
                        `abiJson` TEXT NOT NULL,
                        `bytecodeHex` TEXT NOT NULL,
                        `ownerTreasuryAddress` TEXT NOT NULL,
                        `existingContractRef` TEXT NOT NULL,
                        `testingLabScore` INTEGER NOT NULL,
                        `testingLabStatus` TEXT NOT NULL,
                        `gateResultsJson` TEXT NOT NULL,
                        `securityAuditNotes` TEXT NOT NULL,
                        `predictedAddress` TEXT NOT NULL,
                        `deployedAddress` TEXT NOT NULL,
                        `deployTxHash` TEXT NOT NULL,
                        `estimatedGasUnits` INTEGER NOT NULL,
                        `estimatedCostEth` TEXT NOT NULL,
                        `deploymentStatus` TEXT NOT NULL,
                        `createdByAgent` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_dev_broadcast_batches` (
                        `id` TEXT NOT NULL,
                        `batchTitle` TEXT NOT NULL,
                        `targetContractName` TEXT NOT NULL,
                        `targetContractAddress` TEXT NOT NULL,
                        `contractStandard` TEXT NOT NULL,
                        `assetCount` INTEGER NOT NULL,
                        `totalDeclaredValueUsd` REAL NOT NULL,
                        `metadataBundleDigestSha256` TEXT NOT NULL,
                        `ipfsPinStatus` TEXT NOT NULL,
                        `simulatedCalldataHex` TEXT NOT NULL,
                        `estimatedGasUnits` INTEGER NOT NULL,
                        `gasPriceGwei` REAL NOT NULL,
                        `estimatedCostUsd` REAL NOT NULL,
                        `walletApprovalStatus` TEXT NOT NULL,
                        `txHash` TEXT NOT NULL,
                        `verifiedBlockNumber` INTEGER NOT NULL,
                        `ledgerReconciliationId` TEXT NOT NULL,
                        `createdAtUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_dev_broadcast_items` (
                        `id` TEXT NOT NULL,
                        `batchId` TEXT NOT NULL,
                        `sourceRegistry` TEXT NOT NULL,
                        `sourceAssetId` TEXT NOT NULL,
                        `assetTitle` TEXT NOT NULL,
                        `assetCategory` TEXT NOT NULL,
                        `ownerDeclaredValueUsd` REAL NOT NULL,
                        `lockStatusInvariant` TEXT NOT NULL,
                        `metadataJson` TEXT NOT NULL,
                        `contentDigestSha256` TEXT NOT NULL,
                        `cidReference` TEXT NOT NULL,
                        `matchedContractAddress` TEXT NOT NULL,
                        `broadcastStatus` TEXT NOT NULL,
                        `onchainTokenOrProofRef` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_dev_agent_profiles` (
                        `id` TEXT NOT NULL,
                        `agentName` TEXT NOT NULL,
                        `roleTitle` TEXT NOT NULL,
                        `specialty` TEXT NOT NULL,
                        `devSandboxAccess` TEXT NOT NULL,
                        `prodWalletAccess` TEXT NOT NULL,
                        `assignedToolsCsv` TEXT NOT NULL,
                        `currentStage` TEXT NOT NULL,
                        `tasksCompleted` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `lastActionSummary` TEXT NOT NULL,
                        `lastActiveEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_dev_agent_tasks` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `objective` TEXT NOT NULL,
                        `assignedAgentName` TEXT NOT NULL,
                        `currentCycleStage` TEXT NOT NULL,
                        `stageIndex` INTEGER NOT NULL,
                        `requiresOwnerWalletApproval` INTEGER NOT NULL,
                        `ownerApproved` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `evidenceLog` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_tools` (
                        `toolId` TEXT NOT NULL,
                        `sectionNumber` INTEGER NOT NULL,
                        `toolOrderInSection` INTEGER NOT NULL,
                        `department` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `inputSchemaJson` TEXT NOT NULL,
                        `outputSchemaJson` TEXT NOT NULL,
                        `requiredPermission` TEXT NOT NULL,
                        `dependenciesCsv` TEXT NOT NULL,
                        `integrationMethod` TEXT NOT NULL,
                        `reuseTargetEngine` TEXT NOT NULL,
                        `lifecycleStage` TEXT NOT NULL,
                        `lifecycleState` TEXT NOT NULL,
                        `installed` INTEGER NOT NULL,
                        `configured` INTEGER NOT NULL,
                        `connected` INTEGER NOT NULL,
                        `tested` INTEGER NOT NULL,
                        `authorized` INTEGER NOT NULL,
                        `lastTestResult` TEXT NOT NULL,
                        `executionCount` INTEGER NOT NULL,
                        `lastExecutedUtc` TEXT NOT NULL,
                        `lastOutputSummary` TEXT NOT NULL,
                        `version` TEXT NOT NULL,
                        `versionHistoryJson` TEXT NOT NULL,
                        `ownerMaintainer` TEXT NOT NULL,
                        `operationalStatus` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`toolId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_master_records` (
                        `recordId` TEXT NOT NULL,
                        `recordType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `department` TEXT NOT NULL,
                        `linkedRecordIdsCsv` TEXT NOT NULL,
                        `sourceOrigin` TEXT NOT NULL,
                        `authorityClass` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `version` INTEGER NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`recordId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_formation_filings` (
                        `filingId` TEXT NOT NULL,
                        `domainCategory` TEXT NOT NULL,
                        `entityName` TEXT NOT NULL,
                        `entityStructure` TEXT NOT NULL,
                        `jurisdiction` TEXT NOT NULL,
                        `agencyName` TEXT NOT NULL,
                        `agencyUrl` TEXT NOT NULL,
                        `filingType` TEXT NOT NULL,
                        `submissionMethod` TEXT NOT NULL,
                        `authRequirement` TEXT NOT NULL,
                        `apiOrPortalStatus` TEXT NOT NULL,
                        `filingFeeUsd` REAL NOT NULL,
                        `deadlineUtc` TEXT NOT NULL,
                        `documentPrepared` INTEGER NOT NULL,
                        `ownerReviewed` INTEGER NOT NULL,
                        `ownerApproved` INTEGER NOT NULL,
                        `submittedExternal` INTEGER NOT NULL,
                        `agencyConfirmed` INTEGER NOT NULL,
                        `evidenceRef` TEXT NOT NULL,
                        `rejectionOrCorrectionNote` TEXT NOT NULL,
                        `linkedRecordIdsCsv` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`filingId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_contracts` (
                        `contractId` TEXT NOT NULL,
                        `contractType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `counterpartyName` TEXT NOT NULL,
                        `counterpartyVerified` INTEGER NOT NULL,
                        `effectiveDateUtc` TEXT NOT NULL,
                        `expirationDateUtc` TEXT NOT NULL,
                        `valueUsd` REAL NOT NULL,
                        `paymentTerms` TEXT NOT NULL,
                        `clausesSummary` TEXT NOT NULL,
                        `obligationsCsv` TEXT NOT NULL,
                        `riskScore` INTEGER NOT NULL,
                        `riskNotes` TEXT NOT NULL,
                        `lifecycleStage` TEXT NOT NULL,
                        `ownerApproved` INTEGER NOT NULL,
                        `eSignatureProviderStatus` TEXT NOT NULL,
                        `signedDigestSha256` TEXT NOT NULL,
                        `amendmentCount` INTEGER NOT NULL,
                        `linkedRecordIdsCsv` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`contractId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_accounting_entries` (
                        `entryId` TEXT NOT NULL,
                        `entryCategory` TEXT NOT NULL,
                        `debitAccount` TEXT NOT NULL,
                        `creditAccount` TEXT NOT NULL,
                        `amountCents` INTEGER NOT NULL,
                        `authorityClass` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `bankPermissionTier` TEXT NOT NULL,
                        `isBankReconciled` INTEGER NOT NULL,
                        `counterpartyName` TEXT NOT NULL,
                        `dueDateUtc` TEXT NOT NULL,
                        `periodLabel` TEXT NOT NULL,
                        `sourceDocRef` TEXT NOT NULL,
                        `linkedRecordId` TEXT NOT NULL,
                        `memo` TEXT NOT NULL,
                        `timestampUtc` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`entryId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_workflow_runs` (
                        `workflowId` TEXT NOT NULL,
                        `workflowType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `currentStepIndex` INTEGER NOT NULL,
                        `totalSteps` INTEGER NOT NULL,
                        `currentStepLabel` TEXT NOT NULL,
                        `stepsSummaryJson` TEXT NOT NULL,
                        `assignedAgentsCsv` TEXT NOT NULL,
                        `approvalGateRequired` INTEGER NOT NULL,
                        `ownerApproved` INTEGER NOT NULL,
                        `linkedRecordIdsCsv` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `lastError` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`workflowId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_external_service_orders` (
                        `orderId` TEXT NOT NULL,
                        `providerName` TEXT NOT NULL,
                        `serviceCategory` TEXT NOT NULL,
                        `serviceTitle` TEXT NOT NULL,
                        `scopeDescription` TEXT NOT NULL,
                        `isExternalService` INTEGER NOT NULL,
                        `providerAvailabilityStatus` TEXT NOT NULL,
                        `quotedPriceUsd` REAL NOT NULL,
                        `onboardingRequirements` TEXT NOT NULL,
                        `contractTermsSummary` TEXT NOT NULL,
                        `ownerAuthorized` INTEGER NOT NULL,
                        `deliverableRef` TEXT NOT NULL,
                        `linkedRecordIdsCsv` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`orderId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_audit_events` (
                        `auditId` TEXT NOT NULL,
                        `correlationId` TEXT NOT NULL,
                        `department` TEXT NOT NULL,
                        `actor` TEXT NOT NULL,
                        `actionType` TEXT NOT NULL,
                        `targetId` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `detail` TEXT NOT NULL,
                        `sourceOrigin` TEXT NOT NULL,
                        `timestampUtc` TEXT NOT NULL,
                        `epochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`auditId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_29_30 = object : Migration(29, 30) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_rbac_policies` (
                        `principalId` TEXT NOT NULL,
                        `principalName` TEXT NOT NULL,
                        `roleCategory` TEXT NOT NULL,
                        `departmentScope` TEXT NOT NULL,
                        `allowedToolLevelsCsv` TEXT NOT NULL,
                        `allowedRecordTypesCsv` TEXT NOT NULL,
                        `allowedActionsCsv` TEXT NOT NULL,
                        `allowedToolIdsCsv` TEXT NOT NULL,
                        `jurisdictionScope` TEXT NOT NULL,
                        `amountThresholdUsd` REAL NOT NULL,
                        `sensitivityCeiling` TEXT NOT NULL,
                        `isStandingPrivilegeAllowed` INTEGER NOT NULL,
                        `lastAccessReviewUtc` TEXT NOT NULL,
                        `accessReviewStatus` TEXT NOT NULL,
                        `expiresAtEpochMs` INTEGER NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`principalId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_security_gates` (
                        `gateId` TEXT NOT NULL,
                        `gateType` TEXT NOT NULL,
                        `targetRecordId` TEXT NOT NULL,
                        `department` TEXT NOT NULL,
                        `requestedByActor` TEXT NOT NULL,
                        `requestedActionSummary` TEXT NOT NULL,
                        `amountUsd` REAL NOT NULL,
                        `requiresMfa` INTEGER NOT NULL,
                        `mfaVerified` INTEGER NOT NULL,
                        `requiresDualControl` INTEGER NOT NULL,
                        `firstApproverActor` TEXT NOT NULL,
                        `secondApproverActor` TEXT NOT NULL,
                        `justificationNote` TEXT NOT NULL,
                        `credentialVaultChecked` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `expiresAtEpochMs` INTEGER NOT NULL,
                        `linkedWorkflowId` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`gateId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_security_incidents_v4` (
                        `incidentId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `severity` TEXT NOT NULL,
                        `stage` TEXT NOT NULL,
                        `detectionSource` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `containmentActionsCsv` TEXT NOT NULL,
                        `investigationTimelineJson` TEXT NOT NULL,
                        `linkedRecordIdsCsv` TEXT NOT NULL,
                        `recoveryVerified` INTEGER NOT NULL,
                        `lessonsLearned` TEXT NOT NULL,
                        `accessReviewTriggered` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `detectedAtUtc` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`incidentId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `biz_continuity_plans` (
                        `planId` TEXT NOT NULL,
                        `planCategory` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `criticalityTier` TEXT NOT NULL,
                        `targetSystemOrDept` TEXT NOT NULL,
                        `rtoMinutes` INTEGER NOT NULL,
                        `rpoMinutes` INTEGER NOT NULL,
                        `retentionPolicy` TEXT NOT NULL,
                        `backupChecksumSha256` TEXT NOT NULL,
                        `lastValidatedUtc` TEXT NOT NULL,
                        `restoreTestPassed` INTEGER NOT NULL,
                        `permissionsVerified` INTEGER NOT NULL,
                        `secretsVerified` INTEGER NOT NULL,
                        `auditTrailVerified` INTEGER NOT NULL,
                        `operationalToolsVerified` INTEGER NOT NULL,
                        `recoveryVerificationStatus` TEXT NOT NULL,
                        `ownerRunbookNotes` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`planId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_30_31 = object : Migration(30, 31) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `universal_assets` (
                        `universalAssetId` TEXT NOT NULL,
                        `assetName` TEXT NOT NULL,
                        `assetType` TEXT NOT NULL,
                        `owner` TEXT NOT NULL,
                        `creator` TEXT NOT NULL,
                        `originApplication` TEXT NOT NULL,
                        `originalSource` TEXT NOT NULL,
                        `storageLocation` TEXT NOT NULL,
                        `fileOrContractRef` TEXT NOT NULL,
                        `version` TEXT NOT NULL,
                        `ownershipEvidence` TEXT NOT NULL,
                        `ownerDeclaredValuationUsd` REAL NOT NULL,
                        `otherValuationRecords` TEXT NOT NULL,
                        `transferabilityClassification` TEXT NOT NULL,
                        `currentCustodyLocation` TEXT NOT NULL,
                        `currentTransferStatus` TEXT NOT NULL,
                        `relatedAgreementsCsv` TEXT NOT NULL,
                        `marketplaceListingStatus` TEXT NOT NULL,
                        `marketplacePriceUsd` REAL NOT NULL,
                        `contentDigestSha256` TEXT NOT NULL,
                        `transactionHistoryJson` TEXT NOT NULL,
                        `auditHistoryJson` TEXT NOT NULL,
                        `isAutoRegistered` INTEGER NOT NULL,
                        `isVaultLocked` INTEGER NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`universalAssetId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `universal_asset_transfers` (
                        `transferId` TEXT NOT NULL,
                        `universalAssetId` TEXT NOT NULL,
                        `assetName` TEXT NOT NULL,
                        `movementCategory` TEXT NOT NULL,
                        `sourceApplication` TEXT NOT NULL,
                        `destinationApplicationOrWallet` TEXT NOT NULL,
                        `sourceCustody` TEXT NOT NULL,
                        `targetCustody` TEXT NOT NULL,
                        `transferType` TEXT NOT NULL,
                        `initiatorActor` TEXT NOT NULL,
                        `ownerAuthorized` INTEGER NOT NULL,
                        `authorizationGateId` TEXT NOT NULL,
                        `transferStatus` TEXT NOT NULL,
                        `txHashOrReceiptRef` TEXT NOT NULL,
                        `networkChainId` INTEGER NOT NULL,
                        `legalAgreementRef` TEXT NOT NULL,
                        `signedLegalDigestSha256` TEXT NOT NULL,
                        `reconciliationStatus` TEXT NOT NULL,
                        `errorDetails` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `timestampUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`transferId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `universal_transfer_receipts` (
                        `receiptId` TEXT NOT NULL,
                        `transferId` TEXT NOT NULL,
                        `universalAssetId` TEXT NOT NULL,
                        `assetTitle` TEXT NOT NULL,
                        `movementCategory` TEXT NOT NULL,
                        `sourceNode` TEXT NOT NULL,
                        `destinationNode` TEXT NOT NULL,
                        `transferDigestSha256` TEXT NOT NULL,
                        `blockOrTimestampUtc` TEXT NOT NULL,
                        `verifiedSigner` TEXT NOT NULL,
                        `receiptJson` TEXT NOT NULL,
                        `issuedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`receiptId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_31_32 = object : Migration(31, 32) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ucc_providers` (
                        `providerId` TEXT NOT NULL,
                        `officialIdentity` TEXT NOT NULL,
                        `providerClass` TEXT NOT NULL,
                        `jurisdictionsCsv` TEXT NOT NULL,
                        `supportsUcc1` INTEGER NOT NULL,
                        `supportsUcc3` INTEGER NOT NULL,
                        `supportsSearchAndDocRetrieval` INTEGER NOT NULL,
                        `supportsStatusAndAck` INTEGER NOT NULL,
                        `protocolFormat` TEXT NOT NULL,
                        `authAndCredentialRequirements` TEXT NOT NULL,
                        `sandboxEndpoint` TEXT NOT NULL,
                        `productionEndpoint` TEXT NOT NULL,
                        `activeEnvironment` TEXT NOT NULL,
                        `paymentAndFeeRequirements` TEXT NOT NULL,
                        `rateLimitsAndRestrictions` TEXT NOT NULL,
                        `connectionStatus` TEXT NOT NULL,
                        `lastConnectionTestUtc` TEXT NOT NULL,
                        `lastConnectionTestResult` TEXT NOT NULL,
                        `lastSuccessfulTxUtc` TEXT NOT NULL,
                        `errorHistoryJson` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `documentationUrlsCsv` TEXT NOT NULL,
                        `supportedOperationsCsv` TEXT NOT NULL,
                        `testedOperationsCsv` TEXT NOT NULL,
                        `credentialsConfigured` INTEGER NOT NULL,
                        `onboardingNotes` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`providerId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ucc_filings_records` (
                        `filingId` TEXT NOT NULL,
                        `universalAssetId` TEXT NOT NULL,
                        `assetTitle` TEXT NOT NULL,
                        `debtorName` TEXT NOT NULL,
                        `debtorEntityType` TEXT NOT NULL,
                        `debtorJurisdictionCode` TEXT NOT NULL,
                        `collateralJurisdictionCode` TEXT NOT NULL,
                        `recommendedJurisdictionCode` TEXT NOT NULL,
                        `jurisdictionRoutingSummary` TEXT NOT NULL,
                        `securedPartyName` TEXT NOT NULL,
                        `collateralScheduleSummary` TEXT NOT NULL,
                        `securityAgreementRef` TEXT NOT NULL,
                        `loanOrFinancingAccountId` TEXT NOT NULL,
                        `outstandingObligationUsd` REAL NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `filingOffice` TEXT NOT NULL,
                        `filingType` TEXT NOT NULL,
                        `amendmentType` TEXT NOT NULL,
                        `filingNumber` TEXT NOT NULL,
                        `transactionId` TEXT NOT NULL,
                        `receiptReference` TEXT NOT NULL,
                        `continuationDateIso` TEXT NOT NULL,
                        `terminationDateIso` TEXT NOT NULL,
                        `releaseDocRef` TEXT NOT NULL,
                        `rawRequestPayload` TEXT NOT NULL,
                        `rawProviderResponse` TEXT NOT NULL,
                        `returnedDocumentsJson` TEXT NOT NULL,
                        `ownershipStatus` TEXT NOT NULL,
                        `attachmentStatus` TEXT NOT NULL,
                        `perfectionStatus` TEXT NOT NULL,
                        `priorityStatus` TEXT NOT NULL,
                        `filingAcceptanceStatus` TEXT NOT NULL,
                        `fundingStatus` TEXT NOT NULL,
                        `releaseStatus` TEXT NOT NULL,
                        `founderAuthorized` INTEGER NOT NULL,
                        `founderApprover` TEXT NOT NULL,
                        `approvalGateId` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `lastError` TEXT NOT NULL,
                        `createdAtUtc` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`filingId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ucc_provider_operations` (
                        `operationId` TEXT NOT NULL,
                        `providerId` TEXT NOT NULL,
                        `filingId` TEXT NOT NULL,
                        `universalAssetId` TEXT NOT NULL,
                        `operationType` TEXT NOT NULL,
                        `environment` TEXT NOT NULL,
                        `requestDigestSha256` TEXT NOT NULL,
                        `rawRequestSnippet` TEXT NOT NULL,
                        `rawResponseSnippet` TEXT NOT NULL,
                        `httpStatusCode` INTEGER NOT NULL,
                        `outcome` TEXT NOT NULL,
                        `retryAttempt` INTEGER NOT NULL,
                        `errorMessage` TEXT NOT NULL,
                        `timestampUtc` TEXT NOT NULL,
                        `epochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`operationId`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_32_33 = object : Migration(32, 33) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `finos_business_entities` (
                        `entityId` TEXT NOT NULL,
                        `legalName` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `parentEntityId` TEXT NOT NULL,
                        `jurisdictionCode` TEXT NOT NULL,
                        `taxIdStatus` TEXT NOT NULL,
                        `primaryTreasuryAddress` TEXT NOT NULL,
                        `functionalCurrency` TEXT NOT NULL,
                        `isActive` INTEGER NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`entityId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `finos_bank_treasury_accounts` (
                        `accountId` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `accountName` TEXT NOT NULL,
                        `accountClass` TEXT NOT NULL,
                        `railKind` TEXT NOT NULL,
                        `externalProviderName` TEXT NOT NULL,
                        `maskedAccountRef` TEXT NOT NULL,
                        `currency` TEXT NOT NULL,
                        `balanceCents` INTEGER NOT NULL,
                        `reservedCents` INTEGER NOT NULL,
                        `connectionStatus` TEXT NOT NULL,
                        `lastSyncedUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`accountId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `finos_commerce_customers` (
                        `customerId` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `email` TEXT NOT NULL,
                        `customerType` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `lifetimeBilledCents` INTEGER NOT NULL,
                        `lifetimePaidCents` INTEGER NOT NULL,
                        `walletAddress` TEXT NOT NULL,
                        `createdAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`customerId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `finos_commerce_subscriptions` (
                        `subscriptionId` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `customerId` TEXT NOT NULL,
                        `customerName` TEXT NOT NULL,
                        `planName` TEXT NOT NULL,
                        `businessLine` TEXT NOT NULL,
                        `billingInterval` TEXT NOT NULL,
                        `basePriceCents` INTEGER NOT NULL,
                        `discountCents` INTEGER NOT NULL,
                        `creditBalanceCents` INTEGER NOT NULL,
                        `usageUnitLabel` TEXT NOT NULL,
                        `meteredUnitsCurrentPeriod` INTEGER NOT NULL,
                        `perUnitCents` INTEGER NOT NULL,
                        `recognizedRevenueCents` INTEGER NOT NULL,
                        `deferredRevenueCents` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `nextRenewalUtc` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`subscriptionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `finos_commerce_invoices` (
                        `invoiceId` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `customerId` TEXT NOT NULL,
                        `subscriptionId` TEXT NOT NULL,
                        `invoiceNumber` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `subtotalCents` INTEGER NOT NULL,
                        `discountOrCreditCents` INTEGER NOT NULL,
                        `taxCents` INTEGER NOT NULL,
                        `totalCents` INTEGER NOT NULL,
                        `refundedCents` INTEGER NOT NULL,
                        `revenueRecognizedCents` INTEGER NOT NULL,
                        `deferredRevenueCents` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `universalTxId` TEXT NOT NULL,
                        `issuedAtUtc` TEXT NOT NULL,
                        `dueAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`invoiceId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `finos_tokenized_collateral_pledges` (
                        `pledgeId` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `universalAssetId` TEXT NOT NULL,
                        `assetTitle` TEXT NOT NULL,
                        `ownershipEvidenceRef` TEXT NOT NULL,
                        `ownerValuationUsd` REAL NOT NULL,
                        `tokenContractAddress` TEXT NOT NULL,
                        `tokenStandard` TEXT NOT NULL,
                        `tokenId` TEXT NOT NULL,
                        `chainId` INTEGER NOT NULL,
                        `escrowContractAddress` TEXT NOT NULL,
                        `securityAgreementRef` TEXT NOT NULL,
                        `uccFilingId` TEXT NOT NULL,
                        `uccFilingNumber` TEXT NOT NULL,
                        `facilityId` TEXT NOT NULL,
                        `pledgedValueUsd` REAL NOT NULL,
                        `pledgeStatus` TEXT NOT NULL,
                        `founderAuthorized` INTEGER NOT NULL,
                        `approvalGateId` TEXT NOT NULL,
                        `lastTxId` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`pledgeId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `finos_capital_facilities` (
                        `facilityId` TEXT NOT NULL,
                        `lenderEntityId` TEXT NOT NULL,
                        `borrowerEntityOrCustomer` TEXT NOT NULL,
                        `universalAssetId` TEXT NOT NULL,
                        `collateralPledgeId` TEXT NOT NULL,
                        `uccFilingId` TEXT NOT NULL,
                        `requestedPrincipalCents` INTEGER NOT NULL,
                        `approvedLimitCents` INTEGER NOT NULL,
                        `disbursedPrincipalCents` INTEGER NOT NULL,
                        `accruedInterestCents` INTEGER NOT NULL,
                        `repaidTotalCents` INTEGER NOT NULL,
                        `aprBps` INTEGER NOT NULL,
                        `maxLtvPercent` INTEGER NOT NULL,
                        `underwritingRuleSummary` TEXT NOT NULL,
                        `fundingRailKind` TEXT NOT NULL,
                        `creditAssessmentStatus` TEXT NOT NULL,
                        `repaymentScheduleSummary` TEXT NOT NULL,
                        `approvalGateId` TEXT NOT NULL,
                        `lastTxId` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`facilityId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `finos_garcia_royalty_statements` (
                        `statementId` TEXT NOT NULL,
                        `entityId` TEXT NOT NULL,
                        `musicOrIpAssetId` TEXT NOT NULL,
                        `assetTitle` TEXT NOT NULL,
                        `licenseeName` TEXT NOT NULL,
                        `agreementRef` TEXT NOT NULL,
                        `meteredUsageCount` INTEGER NOT NULL,
                        `grossRevenueCents` INTEGER NOT NULL,
                        `royaltyRateBps` INTEGER NOT NULL,
                        `payableRoyaltyCents` INTEGER NOT NULL,
                        `payoutStatus` TEXT NOT NULL,
                        `universalTxId` TEXT NOT NULL,
                        `periodLabel` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`statementId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `finos_universal_transactions` (
                        `txId` TEXT NOT NULL,
                        `idempotencyKey` TEXT NOT NULL,
                        `originatingEntityId` TEXT NOT NULL,
                        `counterparty` TEXT NOT NULL,
                        `txCategory` TEXT NOT NULL,
                        `currency` TEXT NOT NULL,
                        `amountCents` INTEGER NOT NULL,
                        `sourceAccountId` TEXT NOT NULL,
                        `destinationAccountId` TEXT NOT NULL,
                        `authorizationGateId` TEXT NOT NULL,
                        `founderAuthorized` INTEGER NOT NULL,
                        `executionProvider` TEXT NOT NULL,
                        `executionReference` TEXT NOT NULL,
                        `settlementStatus` TEXT NOT NULL,
                        `accountingPosted` INTEGER NOT NULL,
                        `accountingEntryIdsCsv` TEXT NOT NULL,
                        `reconciliationStatus` TEXT NOT NULL,
                        `retryCount` INTEGER NOT NULL,
                        `lastError` TEXT NOT NULL,
                        `auditSummary` TEXT NOT NULL,
                        `linkedRecordIdsCsv` TEXT NOT NULL,
                        `createdAtUtc` TEXT NOT NULL,
                        `updatedAtUtc` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`txId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_finos_universal_transactions_idempotencyKey` ON `finos_universal_transactions` (`idempotencyKey`)"
                )
            }
        }

        fun getInstance(context: Context): AnikaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AnikaDatabase::class.java,
                    "anika_inc_hub.db",
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17,
                        MIGRATION_17_18,
                        MIGRATION_18_19,
                        MIGRATION_19_20,
                        MIGRATION_20_21,
                        MIGRATION_21_22,
                        MIGRATION_22_23,
                        MIGRATION_23_24,
                        MIGRATION_24_25,
                        MIGRATION_25_26,
                        MIGRATION_26_27,
                        MIGRATION_27_28,
                        MIGRATION_28_29,
                        MIGRATION_29_30,
                        MIGRATION_30_31,
                        MIGRATION_31_32,
                        MIGRATION_32_33,
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
