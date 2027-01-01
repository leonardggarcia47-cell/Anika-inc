package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class FinOsDomainTab(val title: String) {
    EXECUTIVE("Executive"),
    BANKING_ENTITIES("Banking & Entities"),
    COMMERCE_BILLING("Commerce & Billing"),
    PAYMENTS_TX("Payments & Tx"),
    ACCOUNTING("Accounting"),
    TOKENIZATION_BASE("Base & \$ANIKA"),
    COLLATERAL_UCC("Collateral & UCC"),
    CAPITAL_IP_MUSE("Capital, IP & Muse"),
    BANK_RAILS("Banking & Rails"),
    AUTHORITY_AUDITION("Authority & Audition"),
    DISCOUNT_INSTRUMENTS("Discount & Notes"),
    IP_BANKING("IP Banking"),
    FED_RESERVE_AUDIT("Fed Audit & Charts"),
    FED_TAX_AUDIT("Fed Tax & UCC"),
    GEMINI_CAPABILITIES("Official Gemini Tools"),
    BANK_NOTES_PAYOUT("Payouts & Notes"),
    NOTE_EXCHANGE("Note Exchange"),
    AI_BANKING_CONNECTIONS("AI Banking & Connections"),
    FINANCIAL_CHARTER("Institution Charter"),
    MEDIA_STUDIO_PAYOUTS("Media & Payout Studio"),
    PUBLIC_IP_EXCHANGE("Public IP & Exchange"),
    TOKENIZATION_BANKING_BRIDGE("Tokenization & Banking"),
    PERMISSIONS_OCC_PLAY("Permissions, OCC & Play"),
    LEGAL_AI_FILING("Legal AI, Filing & Law"),
    OFFICIAL_ANDROID_TOOLS("Official Android Tools"),
    ROYALTY_PROFIT_EXPORT("Royalty & Profit Export"),
    INTELLIGENT_BUILD_TOOLS("AI Build & Tool Engine"),
    BASE_DEPLOY_AND_AUTO_BANK("Base Deploy & Auto Bank"),
    STAKING_TOKENIZATION_FED("IP Staking, SO & Fed"),
    SUNO_ROYALTY_SPLITS("Suno @anikainc Splits"),
    CARTOON_MOVIE_STUDIO("Cartoons & Movie Studio"),
}

enum class FinOsRailKind {
    INTERNAL_LEDGER,
    EXTERNAL_BANK_RAIL,
    BASE_CHAIN_8453,
    COINBASE_PAY_RAIL,
    EXTERNAL_FUNDING_RAIL,
}

enum class FinOsTxStatus {
    STAGED,
    AUTHORIZED,
    SUBMITTED_EXTERNAL,
    SETTLED,
    FAILED_RECOVERABLE,
    REVERSED,
}

@Entity(tableName = "finos_business_entities")
data class FinOsEntityAccountEntity(
    @PrimaryKey val entityId: String,
    val legalName: String,
    val entityType: String, // C-CORP, LLC, TRUST, DIVISION
    val parentEntityId: String,
    val jurisdictionCode: String,
    val taxIdStatus: String,
    val primaryTreasuryAddress: String,
    val functionalCurrency: String = "USD",
    val isActive: Boolean = true,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "finos_bank_treasury_accounts")
data class FinOsTreasuryAccountEntity(
    @PrimaryKey val accountId: String,
    val entityId: String,
    val accountName: String,
    val accountClass: String, // OPERATING_CASH, TREASURY_RESERVE, ESCROW_VAULT, CLEARING, EXTERNAL_BANK_LINK
    val railKind: String, // INTERNAL_LEDGER vs EXTERNAL_BANK_RAIL
    val externalProviderName: String,
    val maskedAccountRef: String,
    val currency: String = "USD",
    val balanceCents: Long,
    val reservedCents: Long = 0L,
    val connectionStatus: String, // INTERNAL_OPERATIONAL, CONFIGURATION_REQUIRED, CONNECTED, DEGRADED
    val lastSyncedUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "finos_commerce_customers")
data class FinOsCustomerEntity(
    @PrimaryKey val customerId: String,
    val entityId: String,
    val displayName: String,
    val email: String,
    val customerType: String, // ENTERPRISE_LICENSEE, SUBSCRIBER, BORROWER, COUNTERPARTY
    val status: String, // ACTIVE, SUSPENDED, ARCHIVED
    val lifetimeBilledCents: Long = 0L,
    val lifetimePaidCents: Long = 0L,
    val walletAddress: String = "",
    val createdAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "finos_commerce_subscriptions")
data class FinOsSubscriptionEntity(
    @PrimaryKey val subscriptionId: String,
    val entityId: String,
    val customerId: String,
    val customerName: String,
    val planName: String,
    val businessLine: String, // ANIKA_INC, GARCIA_SOUNDS, IP_LICENSING
    val billingInterval: String, // MONTHLY, ANNUAL, USAGE_HYBRID
    val basePriceCents: Long,
    val discountCents: Long = 0L,
    val creditBalanceCents: Long = 0L,
    val usageUnitLabel: String = "API/Stream Units",
    val meteredUnitsCurrentPeriod: Long = 0L,
    val perUnitCents: Long = 0L,
    val recognizedRevenueCents: Long = 0L,
    val deferredRevenueCents: Long = 0L,
    val status: String, // ACTIVE, PAST_DUE, CANCELED, RENEWED
    val nextRenewalUtc: String,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "finos_commerce_invoices")
data class FinOsInvoiceEntity(
    @PrimaryKey val invoiceId: String,
    val entityId: String,
    val customerId: String,
    val subscriptionId: String,
    val invoiceNumber: String,
    val description: String,
    val subtotalCents: Long,
    val discountOrCreditCents: Long = 0L,
    val taxCents: Long = 0L,
    val totalCents: Long,
    val refundedCents: Long = 0L,
    val revenueRecognizedCents: Long = 0L,
    val deferredRevenueCents: Long = 0L,
    val status: String, // ISSUED, PAID, PARTIAL_REFUND, REFUNDED, VOID
    val universalTxId: String = "",
    val issuedAtUtc: String,
    val dueAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "finos_tokenized_collateral_pledges")
data class FinOsCollateralPledgeEntity(
    @PrimaryKey val pledgeId: String,
    val entityId: String,
    val universalAssetId: String,
    val assetTitle: String,
    val ownershipEvidenceRef: String,
    val ownerValuationUsd: Double,
    val tokenContractAddress: String,
    val tokenStandard: String, // ERC-721, ERC-1155, ERC-20 ($ANIKA)
    val tokenId: String,
    val chainId: Long = 8453L,
    val escrowContractAddress: String,
    val securityAgreementRef: String,
    val uccFilingId: String = "",
    val uccFilingNumber: String = "",
    val facilityId: String = "",
    val pledgedValueUsd: Double,
    val pledgeStatus: String, // UNPLEDGED, PLEDGED_LOCKED, RELEASE_REQUESTED, RELEASED
    val founderAuthorized: Boolean = false,
    val approvalGateId: String = "",
    val lastTxId: String = "",
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "finos_capital_facilities")
data class FinOsCapitalFacilityEntity(
    @PrimaryKey val facilityId: String,
    val lenderEntityId: String,
    val borrowerEntityOrCustomer: String,
    val universalAssetId: String,
    val collateralPledgeId: String,
    val uccFilingId: String,
    val requestedPrincipalCents: Long,
    val approvedLimitCents: Long,
    val disbursedPrincipalCents: Long = 0L,
    val accruedInterestCents: Long = 0L,
    val repaidTotalCents: Long = 0L,
    val aprBps: Int, // e.g. 950 = 9.50%
    val maxLtvPercent: Int,
    val underwritingRuleSummary: String,
    val fundingRailKind: String, // INTERNAL_LEDGER vs EXTERNAL_FUNDING_RAIL
    val creditAssessmentStatus: String, // INTERNAL_ASSESSMENT_ONLY, FOUNDER_APPROVED, DISBURSED, REPAID, EXTERNAL_LENDER_PENDING
    val repaymentScheduleSummary: String,
    val approvalGateId: String = "",
    val lastTxId: String = "",
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
) {
    val outstandingObligationCents: Long
        get() = (disbursedPrincipalCents + accruedInterestCents - repaidTotalCents).coerceAtLeast(0L)
}

@Entity(tableName = "finos_garcia_royalty_statements")
data class FinOsRoyaltyStatementEntity(
    @PrimaryKey val statementId: String,
    val entityId: String,
    val musicOrIpAssetId: String,
    val assetTitle: String,
    val licenseeName: String,
    val agreementRef: String,
    val meteredUsageCount: Long,
    val grossRevenueCents: Long,
    val royaltyRateBps: Int,
    val payableRoyaltyCents: Long,
    val payoutStatus: String, // CALCULATED, AUTHORIZED, PAID
    val universalTxId: String = "",
    val periodLabel: String,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "finos_universal_transactions",
    indices = [Index(value = ["idempotencyKey"], unique = true)],
)
data class UniversalTransactionEntity(
    @PrimaryKey val txId: String,
    val idempotencyKey: String,
    val originatingEntityId: String,
    val counterparty: String,
    val txCategory: String,
    val currency: String = "USD",
    val amountCents: Long,
    val sourceAccountId: String = "",
    val destinationAccountId: String = "",
    val authorizationGateId: String = "",
    val founderAuthorized: Boolean = false,
    val executionProvider: String,
    val executionReference: String = "",
    val settlementStatus: String, // STAGED, AUTHORIZED, SUBMITTED_EXTERNAL, SETTLED, FAILED_RECOVERABLE, REVERSED
    val accountingPosted: Boolean = false,
    val accountingEntryIdsCsv: String = "",
    val reconciliationStatus: String = "UNRECONCILED", // UNRECONCILED, RECONCILED, DISCREPANCY
    val retryCount: Int = 0,
    val lastError: String = "",
    val auditSummary: String = "",
    val linkedRecordIdsCsv: String = "",
    val createdAtUtc: String,
    val updatedAtUtc: String,
    val updatedAtEpochMs: Long,
)
