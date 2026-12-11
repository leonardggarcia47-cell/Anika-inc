package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Exact 7-state UCC Provider connection lifecycle status required by META MUSE 6.2.
 * Note: Registered/seeded adapters must NEVER claim CONNECTED, TESTED, or OPERATIONAL
 * without real credentials + connection test + operation verification evidence.
 */
enum class UccProviderConnectionStatus(val displayLabel: String) {
    UNCONNECTED("UNCONNECTED"),
    CONFIGURATION_REQUIRED("CONFIGURATION REQUIRED"),
    CONNECTED("CONNECTED"),
    TESTED("TESTED"),
    OPERATIONAL("OPERATIONAL"),
    DEGRADED("DEGRADED"),
    DISCONNECTED("DISCONNECTED"),
}

enum class UccProviderClass(val label: String) {
    GOVERNMENT("Government Filing Office"),
    COMMERCIAL("Commercial UCC Service Provider"),
}

enum class UccOperationType(val label: String) {
    TEST_CONNECTION("Connection & Auth Test"),
    VALIDATE_FILING("Validate Filing Payload"),
    SUBMIT_UCC1("Submit UCC-1 Financing Statement"),
    SUBMIT_UCC3("Submit UCC-3 Amendment / Continuation / Termination"),
    SEARCH_DEBTOR("Search Debtor Index"),
    SEARCH_FILING_NUMBER("Search by Filing Number"),
    RETRIEVE_FILING("Retrieve Official Filing Record"),
    RETRIEVE_ACKNOWLEDGMENT("Retrieve Filing Acknowledgment"),
    GET_FILING_STATUS("Get Filing Processing Status"),
    MONITOR_CONTINUATION("Monitor 5-Year Continuation Window"),
    RETRIEVE_SEARCH_REPORT("Retrieve Certified Search Report"),
}

@Entity(tableName = "ucc_providers")
data class UccProviderRecordEntity(
    @PrimaryKey val providerId: String,
    val officialIdentity: String,
    val providerClass: String,
    val jurisdictionsCsv: String,
    val supportsUcc1: Boolean,
    val supportsUcc3: Boolean,
    val supportsSearchAndDocRetrieval: Boolean,
    val supportsStatusAndAck: Boolean,
    val protocolFormat: String,
    val authAndCredentialRequirements: String,
    val sandboxEndpoint: String,
    val productionEndpoint: String,
    val activeEnvironment: String = "SANDBOX",
    val paymentAndFeeRequirements: String,
    val rateLimitsAndRestrictions: String,
    val connectionStatus: String,
    val lastConnectionTestUtc: String = "Never",
    val lastConnectionTestResult: String = "Not tested",
    val lastSuccessfulTxUtc: String = "Never",
    val errorHistoryJson: String = "[]",
    val retryCount: Int = 0,
    val documentationUrlsCsv: String = "",
    val supportedOperationsCsv: String = "",
    val testedOperationsCsv: String = "",
    val credentialsConfigured: Boolean = false,
    val onboardingNotes: String = "",
    val updatedAtEpochMs: Long = 0L,
)

@Entity(tableName = "ucc_filings_records")
data class UccFilingRecordEntity(
    @PrimaryKey val filingId: String,
    val universalAssetId: String,
    val assetTitle: String,
    val debtorName: String,
    val debtorEntityType: String,
    val debtorJurisdictionCode: String,
    val collateralJurisdictionCode: String,
    val recommendedJurisdictionCode: String,
    val jurisdictionRoutingSummary: String,
    val securedPartyName: String,
    val collateralScheduleSummary: String,
    val securityAgreementRef: String,
    val loanOrFinancingAccountId: String,
    val outstandingObligationUsd: Double,
    val providerId: String,
    val filingOffice: String,
    val filingType: String,
    val amendmentType: String = "",
    val filingNumber: String = "",
    val transactionId: String = "",
    val receiptReference: String = "",
    val continuationDateIso: String = "",
    val terminationDateIso: String = "",
    val releaseDocRef: String = "",
    val rawRequestPayload: String = "",
    val rawProviderResponse: String = "",
    val returnedDocumentsJson: String = "[]",
    // Seven strictly independent verification states:
    val ownershipStatus: String = "UNVERIFIED",
    val attachmentStatus: String = "UNATTACHED",
    val perfectionStatus: String = "UNPERFECTED",
    val priorityStatus: String = "UNESTABLISHED",
    val filingAcceptanceStatus: String = "DRAFT_PREPARED",
    val fundingStatus: String = "UNFUNDED",
    val releaseStatus: String = "NONE",
    val founderAuthorized: Boolean = false,
    val founderApprover: String = "",
    val approvalGateId: String = "",
    val retryCount: Int = 0,
    val lastError: String = "",
    val createdAtUtc: String = "",
    val updatedAtUtc: String = "",
    val updatedAtEpochMs: Long = 0L,
)

@Entity(tableName = "ucc_provider_operations")
data class UccProviderOperationLogEntity(
    @PrimaryKey val operationId: String,
    val providerId: String,
    val filingId: String = "",
    val universalAssetId: String = "",
    val operationType: String,
    val environment: String,
    val requestDigestSha256: String,
    val rawRequestSnippet: String,
    val rawResponseSnippet: String,
    val httpStatusCode: Int = 0,
    val outcome: String,
    val retryAttempt: Int = 0,
    val errorMessage: String = "",
    val timestampUtc: String = "",
    val epochMs: Long = 0L,
)
