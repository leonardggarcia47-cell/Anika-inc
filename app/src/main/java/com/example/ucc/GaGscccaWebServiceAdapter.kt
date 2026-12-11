package com.example.ucc

import com.example.data.model.UccOperationType
import com.example.data.model.UccProviderClass
import com.example.data.model.UccProviderConnectionStatus
import java.time.LocalDate

/**
 * Georgia Superior Court Clerks' Cooperative Authority (GSCCCA) — UCC e-Filing Web Service Adapter.
 * Implements GSCCCA SOAP/Web Service envelopes including vendor auth, payment authorization,
 * UCC-1/UCC-3 submission, status tracking, and document retrieval.
 */
class GaGscccaWebServiceAdapter : UccProviderAdapter {

    companion object {
        const val PROVIDER_ID = "GA_GSCCCA_UCC_API"
    }

    override val capabilities: UccProviderCapabilities = UccProviderCapabilities(
        providerId = PROVIDER_ID,
        officialIdentity = "Georgia Superior Court Clerks' Cooperative Authority (GSCCCA) — UCC e-Filing",
        providerClass = UccProviderClass.GOVERNMENT,
        jurisdictionsSupported = listOf("US-GA"),
        supportsUcc1Submission = true,
        supportsUcc3Submission = true,
        supportsSearchAndDocumentRetrieval = true,
        supportsStatusAndAcknowledgment = true,
        protocolFormat = "SOAP / Web Service (GSCCCA UCC e-Filing API)",
        authAndCredentialRequirements = "GSCCCA Vendor Registration + API Token (`GA_GSCCCA_VENDOR_ID`, `GA_GSCCCA_API_TOKEN` via Secrets panel).",
        sandboxEndpoint = "https://sandbox-efile.gsccca.org/ucc/webservice/UccService",
        productionEndpoint = "https://efile.gsccca.org/ucc/webservice/UccService",
        paymentAndFeeRequirements = "Georgia statutory filing fee ($25.00 UCC-1 / UCC-3 first 2 pages) via GSCCCA escrow/ACH payment token.",
        rateLimitsAndRestrictions = "US-GA central index; Vendor agreement, county indexing attribution, and payment token verification required.",
        documentationUrls = listOf(
            "https://www.gsccca.org/file/ucc-forms",
            "https://www.gsccca.org/efile/ucc",
        ),
        supportedOperations = setOf(
            UccOperationType.TEST_CONNECTION,
            UccOperationType.VALIDATE_FILING,
            UccOperationType.SUBMIT_UCC1,
            UccOperationType.SUBMIT_UCC3,
            UccOperationType.SEARCH_DEBTOR,
            UccOperationType.SEARCH_FILING_NUMBER,
            UccOperationType.RETRIEVE_FILING,
            UccOperationType.RETRIEVE_ACKNOWLEDGMENT,
            UccOperationType.GET_FILING_STATUS,
            UccOperationType.MONITOR_CONTINUATION,
            UccOperationType.RETRIEVE_SEARCH_REPORT,
        ),
        onboardingNotes = "Published GSCCCA web service contract; vendor registration, test account onboarding, and payment token setup required.",
        initialConnectionStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
    )

    private fun endpoint(useSandbox: Boolean): String =
        if (useSandbox) capabilities.sandboxEndpoint else capabilities.productionEndpoint

    fun buildSoapEnvelope(
        action: String,
        vendorId: String,
        bodyXml: String,
    ): String = """
        <?xml version="1.0" encoding="UTF-8"?>
        <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:gs="http://efile.gsccca.org/ucc/ws">
            <soapenv:Header>
                <gs:VendorAuthHeader>
                    <gs:VendorId>${escapeXml(vendorId.ifBlank { "UNCONFIGURED_VENDOR" })}</gs:VendorId>
                    <gs:Action>${escapeXml(action)}</gs:Action>
                </gs:VendorAuthHeader>
            </soapenv:Header>
            <soapenv:Body>
                $bodyXml
            </soapenv:Body>
        </soapenv:Envelope>
    """.trimIndent()

    override fun validateFiling(request: UccFilingSubmissionRequest): UccValidationResult {
        val issues = mutableListOf<String>()
        if (request.debtorName.isBlank()) issues += "GSCCCA requires Debtor legal name."
        if (request.securedPartyName.isBlank()) issues += "GSCCCA requires Secured Party name."
        if (request.collateralDescription.isBlank()) issues += "GSCCCA requires collateral description."
        if (!request.debtorJurisdictionCode.uppercase().contains("GA")) {
            issues += "GSCCCA handles Georgia (US-GA) UCC index filings; debtor jurisdiction is ${request.debtorJurisdictionCode}."
        }
        val isUcc3 = request.filingType.equals("UCC-3", ignoreCase = true)
        if (isUcc3 && request.originalInitialFilingNumber.isBlank()) {
            issues += "GSCCCA UCC-3 amendment requires original Georgia filing number."
        }
        val body = buildSubmissionBody(request, isUcc3)
        return UccValidationResult(
            valid = issues.isEmpty(),
            formattedPayload = buildSoapEnvelope(if (isUcc3) "SubmitUCC3" else "SubmitUCC1", "PREVIEW", body),
            issues = issues,
            statutoryFeeUsd = 25.0,
        )
    }

    private fun buildSubmissionBody(request: UccFilingSubmissionRequest, isUcc3: Boolean): String =
        if (isUcc3) {
            """
            <gs:SubmitUCC3Request>
                <gs:ClientReference>${escapeXml(request.filingId)}</gs:ClientReference>
                <gs:OriginalFilingNumber>${escapeXml(request.originalInitialFilingNumber)}</gs:OriginalFilingNumber>
                <gs:AmendmentAction>${escapeXml(request.amendmentType.ifBlank { "CONTINUATION" })}</gs:AmendmentAction>
                <gs:DebtorName>${escapeXml(request.debtorName)}</gs:DebtorName>
                <gs:SecuredPartyName>${escapeXml(request.securedPartyName)}</gs:SecuredPartyName>
                <gs:PaymentEscrowRef>${escapeXml(request.paymentTokenRef.ifBlank { "GSCCCA_ESCROW_REQUIRED" })}</gs:PaymentEscrowRef>
                <gs:StatutoryFeeUsd>25.00</gs:StatutoryFeeUsd>
            </gs:SubmitUCC3Request>
            """.trimIndent()
        } else {
            """
            <gs:SubmitUCC1Request>
                <gs:ClientReference>${escapeXml(request.filingId)}</gs:ClientReference>
                <gs:DebtorType>${escapeXml(request.debtorEntityType)}</gs:DebtorType>
                <gs:DebtorName>${escapeXml(request.debtorName)}</gs:DebtorName>
                <gs:DebtorJurisdiction>${escapeXml(request.debtorJurisdictionCode)}</gs:DebtorJurisdiction>
                <gs:DebtorAddress>${escapeXml(request.debtorMailingAddress)}</gs:DebtorAddress>
                <gs:SecuredPartyName>${escapeXml(request.securedPartyName)}</gs:SecuredPartyName>
                <gs:SecuredPartyAddress>${escapeXml(request.securedPartyMailingAddress)}</gs:SecuredPartyAddress>
                <gs:CollateralText>${escapeXml(request.collateralDescription)}</gs:CollateralText>
                <gs:UniversalAssetId>${escapeXml(request.universalAssetId)}</gs:UniversalAssetId>
                <gs:PaymentEscrowRef>${escapeXml(request.paymentTokenRef.ifBlank { "GSCCCA_ESCROW_REQUIRED" })}</gs:PaymentEscrowRef>
                <gs:StatutoryFeeUsd>25.00</gs:StatutoryFeeUsd>
            </gs:SubmitUCC1Request>
            """.trimIndent()
        }

    override suspend fun testConnection(
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val soap = buildSoapEnvelope("GetServiceCapabilities", credentials.primaryId, "<gs:PingRequest />")
        if (!credentials.isConfigured) {
            return UccOperationResult(
                success = false,
                operationType = UccOperationType.TEST_CONNECTION,
                providerId = PROVIDER_ID,
                rawRequestPayload = soap,
                error = UccProviderError.MissingCredentials(PROVIDER_ID, capabilities.authAndCredentialRequirements),
                recommendedNextStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
            )
        }
        return postSoap(UccOperationType.TEST_CONNECTION, "GetServiceCapabilities", soap, credentials, useSandbox, transport, isHealthTest = true)
    }

    override suspend fun submitUCC1(
        request: UccFilingSubmissionRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = submitSoapFiling(UccOperationType.SUBMIT_UCC1, request, credentials, useSandbox, transport)

    override suspend fun submitUCC3(
        request: UccFilingSubmissionRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = submitSoapFiling(UccOperationType.SUBMIT_UCC3, request, credentials, useSandbox, transport)

    private suspend fun submitSoapFiling(
        op: UccOperationType,
        request: UccFilingSubmissionRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val validation = validateFiling(request)
        if (!validation.valid) {
            return UccOperationResult(
                success = false,
                operationType = op,
                providerId = PROVIDER_ID,
                rawRequestPayload = validation.formattedPayload,
                error = UccProviderError.SchemaValidationError(PROVIDER_ID, validation.issues),
            )
        }
        val action = if (op == UccOperationType.SUBMIT_UCC3) "SubmitUCC3" else "SubmitUCC1"
        val soap = buildSoapEnvelope(action, credentials.primaryId, buildSubmissionBody(request, op == UccOperationType.SUBMIT_UCC3))
        if (!credentials.isConfigured) {
            return UccOperationResult(
                success = false,
                operationType = op,
                providerId = PROVIDER_ID,
                rawRequestPayload = soap,
                error = UccProviderError.MissingCredentials(PROVIDER_ID, capabilities.authAndCredentialRequirements),
                recommendedNextStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
            )
        }
        return postSoap(op, action, soap, credentials, useSandbox, transport, isHealthTest = false)
    }

    override suspend fun searchDebtor(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val soap = buildSoapEnvelope("SearchDebtor", credentials.primaryId, "<gs:SearchDebtorRequest><gs:DebtorName>${escapeXml(query.debtorName)}</gs:DebtorName></gs:SearchDebtorRequest>")
        return queryIfConfigured(UccOperationType.SEARCH_DEBTOR, "SearchDebtor", soap, credentials, useSandbox, transport)
    }

    override suspend fun searchFilingNumber(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val soap = buildSoapEnvelope("SearchFilingNumber", credentials.primaryId, "<gs:SearchFilingNumberRequest><gs:FilingNumber>${escapeXml(query.filingNumber)}</gs:FilingNumber></gs:SearchFilingNumberRequest>")
        return queryIfConfigured(UccOperationType.SEARCH_FILING_NUMBER, "SearchFilingNumber", soap, credentials, useSandbox, transport)
    }

    override suspend fun retrieveFiling(
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val soap = buildSoapEnvelope("RetrieveFilingDocument", credentials.primaryId, "<gs:RetrieveFilingDocumentRequest><gs:FilingNumber>${escapeXml(filingNumber)}</gs:FilingNumber></gs:RetrieveFilingDocumentRequest>")
        return queryIfConfigured(UccOperationType.RETRIEVE_FILING, "RetrieveFilingDocument", soap, credentials, useSandbox, transport)
    }

    override suspend fun retrieveAcknowledgment(
        transactionId: String,
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val soap = buildSoapEnvelope("RetrieveReceiptAndAck", credentials.primaryId, "<gs:RetrieveAckRequest><gs:TransactionId>${escapeXml(transactionId)}</gs:TransactionId><gs:FilingNumber>${escapeXml(filingNumber)}</gs:FilingNumber></gs:RetrieveAckRequest>")
        return queryIfConfigured(UccOperationType.RETRIEVE_ACKNOWLEDGMENT, "RetrieveReceiptAndAck", soap, credentials, useSandbox, transport)
    }

    override suspend fun getFilingStatus(
        transactionId: String,
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val soap = buildSoapEnvelope("GetFilingStatus", credentials.primaryId, "<gs:GetFilingStatusRequest><gs:TransactionId>${escapeXml(transactionId)}</gs:TransactionId><gs:FilingNumber>${escapeXml(filingNumber)}</gs:FilingNumber></gs:GetFilingStatusRequest>")
        return queryIfConfigured(UccOperationType.GET_FILING_STATUS, "GetFilingStatus", soap, credentials, useSandbox, transport)
    }

    override suspend fun monitorContinuation(
        filingNumber: String,
        filingDateIso: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val parsed = runCatching { LocalDate.parse(filingDateIso.take(10)) }.getOrNull()
        val lapseDate = parsed?.plusYears(5)
        val note = if (lapseDate != null) "GA O.C.G.A. § 11-9-515 continuation window opens ${lapseDate.minusMonths(6)} for lapse $lapseDate." else "Awaiting confirmed filing date."
        val res = getFilingStatus("", filingNumber, credentials, useSandbox, transport)
        return res.copy(
            operationType = UccOperationType.MONITOR_CONTINUATION,
            continuationDueIso = lapseDate?.toString().orEmpty(),
            searchSummaryText = if (res.success) "$note Status: ${res.filingStatusLabel}" else note,
        )
    }

    override suspend fun retrieveSearchReport(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val soap = buildSoapEnvelope("RetrieveSearchReport", credentials.primaryId, "<gs:SearchReportRequest><gs:DebtorName>${escapeXml(query.debtorName)}</gs:DebtorName><gs:FilingNumber>${escapeXml(query.filingNumber)}</gs:FilingNumber></gs:SearchReportRequest>")
        return queryIfConfigured(UccOperationType.RETRIEVE_SEARCH_REPORT, "RetrieveSearchReport", soap, credentials, useSandbox, transport)
    }

    private suspend fun queryIfConfigured(
        op: UccOperationType,
        action: String,
        soap: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        if (!credentials.isConfigured) {
            return UccOperationResult(
                success = false,
                operationType = op,
                providerId = PROVIDER_ID,
                rawRequestPayload = soap,
                error = UccProviderError.MissingCredentials(PROVIDER_ID, capabilities.authAndCredentialRequirements),
                recommendedNextStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
            )
        }
        return postSoap(op, action, soap, credentials, useSandbox, transport, isHealthTest = false)
    }

    private suspend fun postSoap(
        op: UccOperationType,
        action: String,
        soapEnvelope: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
        isHealthTest: Boolean,
    ): UccOperationResult {
        return try {
            val resp = transport.post(
                url = endpoint(useSandbox),
                body = soapEnvelope,
                contentType = "text/xml; charset=utf-8",
                headers = mapOf(
                    "SOAPAction" to "\"http://efile.gsccca.org/ucc/ws/$action\"",
                    "X-GSCCCA-Api-Token" to credentials.secretToken,
                ),
            )
            when (resp.statusCode) {
                in 200..299 -> {
                    val filingNo = extractXmlTag(resp.body, "FilingNumber")
                    val txId = extractXmlTag(resp.body, "TransactionId")
                    val receipt = extractXmlTag(resp.body, "PaymentReceiptId").ifBlank { extractXmlTag(resp.body, "ReceiptNumber") }
                    val status = extractXmlTag(resp.body, "Status")
                    UccOperationResult(
                        success = true,
                        operationType = op,
                        providerId = PROVIDER_ID,
                        httpStatusCode = resp.statusCode,
                        transactionId = txId,
                        filingNumber = filingNo,
                        receiptReference = receipt,
                        filingStatusLabel = status.ifBlank { if (isHealthTest) "GSCCCA_WS_ONLINE" else "ACCEPTED" },
                        acknowledgmentText = extractXmlTag(resp.body, "AcknowledgmentMessage").ifBlank { status },
                        searchSummaryText = extractXmlTag(resp.body, "ResultSummary").ifBlank { status },
                        rawRequestPayload = soapEnvelope,
                        rawResponseBody = resp.body,
                        recommendedNextStatus = if (isHealthTest) UccProviderConnectionStatus.TESTED else UccProviderConnectionStatus.OPERATIONAL,
                    )
                }
                401, 403 -> UccOperationResult(
                    success = false,
                    operationType = op,
                    providerId = PROVIDER_ID,
                    httpStatusCode = resp.statusCode,
                    rawRequestPayload = soapEnvelope,
                    rawResponseBody = resp.body,
                    error = UccProviderError.AuthRejected(PROVIDER_ID, resp.statusCode, resp.body.take(240)),
                    recommendedNextStatus = UccProviderConnectionStatus.DISCONNECTED,
                )
                else -> UccOperationResult(
                    success = false,
                    operationType = op,
                    providerId = PROVIDER_ID,
                    httpStatusCode = resp.statusCode,
                    rawRequestPayload = soapEnvelope,
                    rawResponseBody = resp.body,
                    error = UccProviderError.TransportOrServerFailure(PROVIDER_ID, resp.statusCode, resp.body.take(240)),
                    recommendedNextStatus = UccProviderConnectionStatus.DEGRADED,
                )
            }
        } catch (t: Exception) {
            UccOperationResult(
                success = false,
                operationType = op,
                providerId = PROVIDER_ID,
                rawRequestPayload = soapEnvelope,
                error = UccProviderError.TransportOrServerFailure(PROVIDER_ID, 0, t.localizedMessage ?: "Network error"),
                recommendedNextStatus = UccProviderConnectionStatus.DEGRADED,
            )
        }
    }
}
