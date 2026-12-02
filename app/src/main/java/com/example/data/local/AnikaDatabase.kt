package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
    ],
    version = 11,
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
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
