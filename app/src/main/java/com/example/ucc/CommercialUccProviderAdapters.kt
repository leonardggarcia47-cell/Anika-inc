package com.example.ucc

import com.example.data.model.UccOperationType
import com.example.data.model.UccProviderClass
import com.example.data.model.UccProviderConnectionStatus

/**
 * Commercial UCC Provider Adapters (CSC Global & CT Corporation / Wolters Kluwer).
 *
 * Truthful Boundary (META MUSE 6.2 Directive):
 * Public commercial web pages establish advertised services (UCC-1/UCC-3 filing,
 * searches, lien monitoring, online/electronic filing), but do NOT publish public API
 * schemas or sandbox endpoints sufficient to execute live requests without a commercial
 * partner agreement and proprietary API specification.
 *
 * Therefore, these adapters never fabricate endpoints or claim live execution.
 * Live operations return explicit CONFIGURATION_REQUIRED / UNCONNECTED errors until
 * vendor API specs and credentials (`CSC_GLOBAL_UCC_API_KEY` / `CT_CORP_WK_API_KEY`) are onboarded.
 */
class CscGlobalUccAdapter : UccProviderAdapter {

    companion object {
        const val PROVIDER_ID = "CSC_GLOBAL_UCC"
    }

    override val capabilities: UccProviderCapabilities = UccProviderCapabilities(
        providerId = PROVIDER_ID,
        officialIdentity = "CSC Global — Commercial UCC Filing, Search & Lien Monitoring",
        providerClass = UccProviderClass.COMMERCIAL,
        jurisdictionsSupported = listOf("US-MULTI (50 States Commercial Routing)"),
        supportsUcc1Submission = true,
        supportsUcc3Submission = true,
        supportsSearchAndDocumentRetrieval = true,
        supportsStatusAndAcknowledgment = true,
        protocolFormat = "Commercial REST API (Vendor Spec & Partner Contract Required)",
        authAndCredentialRequirements = "Commercial CSC Enterprise Agreement + proprietary API documentation + API Key (`CSC_GLOBAL_UCC_API_KEY`).",
        sandboxEndpoint = "VENDOR_API_SPEC_AND_ONBOARDING_REQUIRED",
        productionEndpoint = "VENDOR_API_SPEC_AND_ONBOARDING_REQUIRED",
        paymentAndFeeRequirements = "CSC commercial service fee + statutory jurisdiction pass-through fee per MSA billing schedule.",
        rateLimitsAndRestrictions = "Public pages do not disclose open API endpoints/schemas; partner onboarding required before any live traffic.",
        documentationUrls = listOf("https://www.cscglobal.com/service/ucc/"),
        supportedOperations = setOf(UccOperationType.VALIDATE_FILING),
        onboardingNotes = "Integration Assessment: Advertises UCC-1/UCC-3, searches, monitoring & API connectivity; blocked on private vendor API spec & commercial credentials.",
        initialConnectionStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
    )

    override fun validateFiling(request: UccFilingSubmissionRequest): UccValidationResult {
        val issues = mutableListOf<String>()
        if (request.debtorName.isBlank()) issues += "Debtor legal name is required."
        if (request.collateralDescription.isBlank()) issues += "Collateral description is required."
        val jsonPreview = """
            {
              "provider": "$PROVIDER_ID",
              "notice": "VENDOR_SPEC_PENDING_DRAFT_ONLY",
              "filingType": "${request.filingType}",
              "debtorName": "${request.debtorName}",
              "debtorJurisdiction": "${request.debtorJurisdictionCode}",
              "securedParty": "${request.securedPartyName}",
              "universalAssetId": "${request.universalAssetId}"
            }
        """.trimIndent()
        return UccValidationResult(valid = issues.isEmpty(), formattedPayload = jsonPreview, issues = issues, statutoryFeeUsd = 0.0)
    }

    private fun blockedResult(op: UccOperationType, credentials: UccProviderCredentials): UccOperationResult {
        val reason = if (!credentials.isConfigured) {
            "Commercial API credentials (`CSC_GLOBAL_UCC_API_KEY`) and private CSC API onboarding specification are not configured."
        } else {
            "CSC private endpoint URL & commercial API schema must be bound after partner onboarding; refusing to call fabricated endpoint."
        }
        return UccOperationResult(
            success = false,
            operationType = op,
            providerId = PROVIDER_ID,
            error = UccProviderError.MissingCredentials(PROVIDER_ID, reason),
            recommendedNextStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
        )
    }

    override suspend fun testConnection(credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        blockedResult(UccOperationType.TEST_CONNECTION, credentials)

    override suspend fun submitUCC1(request: UccFilingSubmissionRequest, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        blockedResult(UccOperationType.SUBMIT_UCC1, credentials)

    override suspend fun submitUCC3(request: UccFilingSubmissionRequest, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        blockedResult(UccOperationType.SUBMIT_UCC3, credentials)

    override suspend fun searchDebtor(query: UccSearchQueryRequest, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        blockedResult(UccOperationType.SEARCH_DEBTOR, credentials)

    override suspend fun searchFilingNumber(query: UccSearchQueryRequest, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        blockedResult(UccOperationType.SEARCH_FILING_NUMBER, credentials)

    override suspend fun retrieveFiling(filingNumber: String, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        blockedResult(UccOperationType.RETRIEVE_FILING, credentials)

    override suspend fun retrieveAcknowledgment(transactionId: String, filingNumber: String, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        blockedResult(UccOperationType.RETRIEVE_ACKNOWLEDGMENT, credentials)

    override suspend fun getFilingStatus(transactionId: String, filingNumber: String, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        blockedResult(UccOperationType.GET_FILING_STATUS, credentials)

    override suspend fun monitorContinuation(filingNumber: String, filingDateIso: String, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        blockedResult(UccOperationType.MONITOR_CONTINUATION, credentials)

    override suspend fun retrieveSearchReport(query: UccSearchQueryRequest, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        blockedResult(UccOperationType.RETRIEVE_SEARCH_REPORT, credentials)
}

class CtCorpUccAdapter : UccProviderAdapter {

    companion object {
        const val PROVIDER_ID = "CT_CORP_WK_UCC"
    }

    override val capabilities: UccProviderCapabilities = UccProviderCapabilities(
        providerId = PROVIDER_ID,
        officialIdentity = "CT Corporation / Wolters Kluwer — Lien & Electronic UCC Services",
        providerClass = UccProviderClass.COMMERCIAL,
        jurisdictionsSupported = listOf("US-MULTI (50 States Commercial Electronic Filing)"),
        supportsUcc1Submission = true,
        supportsUcc3Submission = true,
        supportsSearchAndDocumentRetrieval = true,
        supportsStatusAndAcknowledgment = true,
        protocolFormat = "Commercial Electronic Portal / Partner API (Spec Required)",
        authAndCredentialRequirements = "Wolters Kluwer / CT Lien Solutions commercial contract + enterprise API spec + API Key (`CT_CORP_WK_API_KEY`).",
        sandboxEndpoint = "VENDOR_API_SPEC_AND_ONBOARDING_REQUIRED",
        productionEndpoint = "VENDOR_API_SPEC_AND_ONBOARDING_REQUIRED",
        paymentAndFeeRequirements = "CT Corporation commercial filing fees + jurisdiction statutory fees under enterprise invoice billing.",
        rateLimitsAndRestrictions = "Public pages describe iLien / online UCC filing services without open public API docs; integration remains UNCONNECTED.",
        documentationUrls = listOf("https://www.wolterskluwer.com/en/solutions/ct-corporation/ucc-services"),
        supportedOperations = setOf(UccOperationType.VALIDATE_FILING),
        onboardingNotes = "Integration Assessment: Electronic UCC filing & search service verified on public docs; API specification & enterprise credentials required before connection.",
        initialConnectionStatus = UccProviderConnectionStatus.UNCONNECTED,
    )

    override fun validateFiling(request: UccFilingSubmissionRequest): UccValidationResult {
        val issues = mutableListOf<String>()
        if (request.debtorName.isBlank()) issues += "Debtor legal name is required."
        if (request.collateralDescription.isBlank()) issues += "Collateral description is required."
        val jsonPreview = """
            {
              "provider": "$PROVIDER_ID",
              "notice": "VENDOR_SPEC_PENDING_DRAFT_ONLY",
              "filingType": "${request.filingType}",
              "debtorName": "${request.debtorName}",
              "debtorJurisdiction": "${request.debtorJurisdictionCode}",
              "universalAssetId": "${request.universalAssetId}"
            }
        """.trimIndent()
        return UccValidationResult(valid = issues.isEmpty(), formattedPayload = jsonPreview, issues = issues, statutoryFeeUsd = 0.0)
    }

    private fun unconnectedResult(op: UccOperationType): UccOperationResult = UccOperationResult(
        success = false,
        operationType = op,
        providerId = PROVIDER_ID,
        error = UccProviderError.UnsupportedCapability(
            PROVIDER_ID,
            op,
            "CT Corporation / Wolters Kluwer has not published an open API specification or configured endpoint; status remains UNCONNECTED.",
        ),
        recommendedNextStatus = UccProviderConnectionStatus.UNCONNECTED,
    )

    override suspend fun testConnection(credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        unconnectedResult(UccOperationType.TEST_CONNECTION)

    override suspend fun submitUCC1(request: UccFilingSubmissionRequest, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        unconnectedResult(UccOperationType.SUBMIT_UCC1)

    override suspend fun submitUCC3(request: UccFilingSubmissionRequest, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        unconnectedResult(UccOperationType.SUBMIT_UCC3)

    override suspend fun searchDebtor(query: UccSearchQueryRequest, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        unconnectedResult(UccOperationType.SEARCH_DEBTOR)

    override suspend fun searchFilingNumber(query: UccSearchQueryRequest, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        unconnectedResult(UccOperationType.SEARCH_FILING_NUMBER)

    override suspend fun retrieveFiling(filingNumber: String, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        unconnectedResult(UccOperationType.RETRIEVE_FILING)

    override suspend fun retrieveAcknowledgment(transactionId: String, filingNumber: String, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        unconnectedResult(UccOperationType.RETRIEVE_ACKNOWLEDGMENT)

    override suspend fun getFilingStatus(transactionId: String, filingNumber: String, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        unconnectedResult(UccOperationType.GET_FILING_STATUS)

    override suspend fun monitorContinuation(filingNumber: String, filingDateIso: String, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        unconnectedResult(UccOperationType.MONITOR_CONTINUATION)

    override suspend fun retrieveSearchReport(query: UccSearchQueryRequest, credentials: UccProviderCredentials, useSandbox: Boolean, transport: UccHttpTransport) =
        unconnectedResult(UccOperationType.RETRIEVE_SEARCH_REPORT)
}
