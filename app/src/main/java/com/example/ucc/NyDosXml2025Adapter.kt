package com.example.ucc

import com.example.data.model.UccOperationType
import com.example.data.model.UccProviderClass
import com.example.data.model.UccProviderConnectionStatus
import java.time.LocalDate
import java.util.Base64

/**
 * New York Department of State (NY DOS) — 2025 UCC XML Implementation Guide Adapter.
 * Uses authenticated XML web service transmissions with 2025 schema validation,
 * filing responses, and tracking queries.
 */
class NyDosXml2025Adapter : UccProviderAdapter {

    companion object {
        const val PROVIDER_ID = "NY_DOS_UCC_XML_2025"
    }

    override val capabilities: UccProviderCapabilities = UccProviderCapabilities(
        providerId = PROVIDER_ID,
        officialIdentity = "New York Department of State — Division of Corporations, State Records & UCC",
        providerClass = UccProviderClass.GOVERNMENT,
        jurisdictionsSupported = listOf("US-NY"),
        supportsUcc1Submission = true,
        supportsUcc3Submission = true,
        supportsSearchAndDocumentRetrieval = false,
        supportsStatusAndAcknowledgment = true,
        protocolFormat = "XML 2025 Authenticated Web Service (NY DOS UCC XML Guide)",
        authAndCredentialRequirements = "NY DOS Production XML Account + Basic/WS Credentials (`NY_DOS_UCC_USERNAME`, `NY_DOS_UCC_PASSWORD` via Secrets panel).",
        sandboxEndpoint = "https://ucc-ws-test.dos.ny.gov/xml2025/filing",
        productionEndpoint = "https://ucc-ws.dos.ny.gov/xml2025/filing",
        paymentAndFeeRequirements = "NY DOS statutory XML filing fee ($20.00 electronic UCC-1/UCC-3) charged via registered NY DOS drawdown account.",
        rateLimitsAndRestrictions = "US-NY governed filings; 2025 XML guide covers authenticated submission, validation, response & tracking; bulk public debtor search uses separate DOS index.",
        documentationUrls = listOf(
            "https://dos.ny.gov/uniform-commercial-code",
            "https://dos.ny.gov/system/files/documents/2025/ucc-xml-implementation-guide.pdf",
        ),
        supportedOperations = setOf(
            UccOperationType.TEST_CONNECTION,
            UccOperationType.VALIDATE_FILING,
            UccOperationType.SUBMIT_UCC1,
            UccOperationType.SUBMIT_UCC3,
            UccOperationType.GET_FILING_STATUS,
            UccOperationType.RETRIEVE_ACKNOWLEDGMENT,
            UccOperationType.MONITOR_CONTINUATION,
        ),
        onboardingNotes = "Published 2025 NY DOS XML specification; production credentials & drawdown account onboarding required before live transmission.",
        initialConnectionStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
    )

    private fun endpoint(useSandbox: Boolean): String =
        if (useSandbox) capabilities.sandboxEndpoint else capabilities.productionEndpoint

    fun build2025XmlTransmission(
        request: UccFilingSubmissionRequest,
        username: String,
        isUcc3: Boolean,
    ): String = """
        <?xml version="1.0" encoding="UTF-8"?>
        <NydosUcc2025Transmission xmlns="https://dos.ny.gov/ucc/xml/2025">
            <AuthenticationHeader>
                <AccountUsername>${escapeXml(username.ifBlank { "UNCONFIGURED_NY_DOS" })}</AccountUsername>
                <GuideVersion>2025.1</GuideVersion>
                <CorrelationId>${escapeXml(request.filingId)}</CorrelationId>
            </AuthenticationHeader>
            <Packet>
                <FilingType>${if (isUcc3) "UCC3" else "UCC1"}</FilingType>
                <FilingJurisdiction>${escapeXml(request.debtorJurisdictionCode)}</FilingJurisdiction>
                ${if (isUcc3) "<OriginalFilingNumber>${escapeXml(request.originalInitialFilingNumber)}</OriginalFilingNumber><AmendmentType>${escapeXml(request.amendmentType.ifBlank { "CONTINUATION" })}</AmendmentType>" else ""}
                <DebtorParty>
                    <PartyClassification>${escapeXml(request.debtorEntityType)}</PartyClassification>
                    <LegalName>${escapeXml(request.debtorName)}</LegalName>
                    <Address>${escapeXml(request.debtorMailingAddress)}</Address>
                </DebtorParty>
                <SecuredParty>
                    <LegalName>${escapeXml(request.securedPartyName)}</LegalName>
                    <Address>${escapeXml(request.securedPartyMailingAddress)}</Address>
                </SecuredParty>
                <CollateralDescription>${escapeXml(request.collateralDescription)}</CollateralDescription>
                <AssetAuditTag>${escapeXml(request.universalAssetId)}</AssetAuditTag>
            </Packet>
        </NydosUcc2025Transmission>
    """.trimIndent()

    override fun validateFiling(request: UccFilingSubmissionRequest): UccValidationResult {
        val issues = mutableListOf<String>()
        if (request.debtorName.isBlank()) issues += "NY DOS 2025 guide requires Debtor LegalName."
        if (request.securedPartyName.isBlank()) issues += "NY DOS 2025 guide requires SecuredParty LegalName."
        if (request.collateralDescription.isBlank()) issues += "NY DOS 2025 guide requires CollateralDescription."
        if (!request.debtorJurisdictionCode.uppercase().contains("NY")) {
            issues += "NY DOS accepts New York (US-NY) central filings; selected debtor jurisdiction is ${request.debtorJurisdictionCode}."
        }
        val isUcc3 = request.filingType.equals("UCC-3", ignoreCase = true)
        if (isUcc3 && request.originalInitialFilingNumber.isBlank()) {
            issues += "NY DOS UCC-3 requires OriginalFilingNumber."
        }
        return UccValidationResult(
            valid = issues.isEmpty(),
            formattedPayload = build2025XmlTransmission(request, "PREVIEW", isUcc3),
            issues = issues,
            statutoryFeeUsd = 20.0,
        )
    }

    override suspend fun testConnection(
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <NydosUcc2025Transmission xmlns="https://dos.ny.gov/ucc/xml/2025">
                <AuthenticationHeader><AccountUsername>${escapeXml(credentials.primaryId)}</AccountUsername><GuideVersion>2025.1</GuideVersion></AuthenticationHeader>
                <ValidateEndpointPing />
            </NydosUcc2025Transmission>
        """.trimIndent()
        if (!credentials.isConfigured) {
            return UccOperationResult(
                success = false,
                operationType = UccOperationType.TEST_CONNECTION,
                providerId = PROVIDER_ID,
                rawRequestPayload = xml,
                error = UccProviderError.MissingCredentials(PROVIDER_ID, capabilities.authAndCredentialRequirements),
                recommendedNextStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
            )
        }
        return post2025Xml(UccOperationType.TEST_CONNECTION, xml, credentials, useSandbox, transport, isHealthTest = true)
    }

    override suspend fun submitUCC1(
        request: UccFilingSubmissionRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = submitInternal(UccOperationType.SUBMIT_UCC1, request, credentials, useSandbox, transport)

    override suspend fun submitUCC3(
        request: UccFilingSubmissionRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = submitInternal(UccOperationType.SUBMIT_UCC3, request, credentials, useSandbox, transport)

    private suspend fun submitInternal(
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
        val xml = build2025XmlTransmission(request, credentials.primaryId, op == UccOperationType.SUBMIT_UCC3)
        if (!credentials.isConfigured) {
            return UccOperationResult(
                success = false,
                operationType = op,
                providerId = PROVIDER_ID,
                rawRequestPayload = xml,
                error = UccProviderError.MissingCredentials(PROVIDER_ID, capabilities.authAndCredentialRequirements),
                recommendedNextStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
            )
        }
        return post2025Xml(op, xml, credentials, useSandbox, transport, isHealthTest = false)
    }

    override suspend fun searchDebtor(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = unsupportedOp(UccOperationType.SEARCH_DEBTOR, "NY DOS 2025 XML submission web service does not provide certified public debtor search API.")

    override suspend fun searchFilingNumber(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = unsupportedOp(UccOperationType.SEARCH_FILING_NUMBER, "Use getFilingStatus/tracking for XML filings submitted under your NY DOS account.")

    override suspend fun retrieveFiling(
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = unsupportedOp(UccOperationType.RETRIEVE_FILING, "Certified image retrieval requires NY DOS public portal order.")

    override suspend fun retrieveSearchReport(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = unsupportedOp(UccOperationType.RETRIEVE_SEARCH_REPORT, "Certified search report ordering is not exposed in NY DOS 2025 XML guide.")

    override suspend fun retrieveAcknowledgment(
        transactionId: String,
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <NydosUcc2025Transmission xmlns="https://dos.ny.gov/ucc/xml/2025">
                <AuthenticationHeader><AccountUsername>${escapeXml(credentials.primaryId)}</AccountUsername><GuideVersion>2025.1</GuideVersion></AuthenticationHeader>
                <TrackingQuery><TrackingId>${escapeXml(transactionId)}</TrackingId><FilingNumber>${escapeXml(filingNumber)}</FilingNumber></TrackingQuery>
            </NydosUcc2025Transmission>
        """.trimIndent()
        if (!credentials.isConfigured) {
            return UccOperationResult(
                success = false,
                operationType = UccOperationType.RETRIEVE_ACKNOWLEDGMENT,
                providerId = PROVIDER_ID,
                rawRequestPayload = xml,
                error = UccProviderError.MissingCredentials(PROVIDER_ID, capabilities.authAndCredentialRequirements),
                recommendedNextStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
            )
        }
        return post2025Xml(UccOperationType.RETRIEVE_ACKNOWLEDGMENT, xml, credentials, useSandbox, transport, isHealthTest = false)
    }

    override suspend fun getFilingStatus(
        transactionId: String,
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = retrieveAcknowledgment(transactionId, filingNumber, credentials, useSandbox, transport)
        .copy(operationType = UccOperationType.GET_FILING_STATUS)

    override suspend fun monitorContinuation(
        filingNumber: String,
        filingDateIso: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val parsed = runCatching { LocalDate.parse(filingDateIso.take(10)) }.getOrNull()
        val lapseDate = parsed?.plusYears(5)
        val note = if (lapseDate != null) "NY UCC § 9-515 continuation window opens ${lapseDate.minusMonths(6)} (lapse $lapseDate)." else "Awaiting confirmed NY filing date."
        val res = getFilingStatus("", filingNumber, credentials, useSandbox, transport)
        return res.copy(
            operationType = UccOperationType.MONITOR_CONTINUATION,
            continuationDueIso = lapseDate?.toString().orEmpty(),
            searchSummaryText = if (res.success) "$note Status: ${res.filingStatusLabel}" else note,
        )
    }

    private fun unsupportedOp(op: UccOperationType, reason: String) = UccOperationResult(
        success = false,
        operationType = op,
        providerId = PROVIDER_ID,
        error = UccProviderError.UnsupportedCapability(PROVIDER_ID, op, reason),
    )

    private suspend fun post2025Xml(
        op: UccOperationType,
        xml: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
        isHealthTest: Boolean,
    ): UccOperationResult {
        return try {
            val basicToken = Base64.getEncoder().encodeToString("${credentials.primaryId}:${credentials.secretToken}".toByteArray(Charsets.UTF_8))
            val resp = transport.post(
                url = endpoint(useSandbox),
                body = xml,
                contentType = "application/xml; charset=utf-8",
                headers = mapOf("Authorization" to "Basic $basicToken"),
            )
            when (resp.statusCode) {
                in 200..299 -> {
                    val filingNo = extractXmlTag(resp.body, "FilingNumber")
                    val txId = extractXmlTag(resp.body, "TrackingId").ifBlank { extractXmlTag(resp.body, "TransactionId") }
                    val ackRef = extractXmlTag(resp.body, "AcknowledgmentCode").ifBlank { extractXmlTag(resp.body, "ReceiptRef") }
                    val status = extractXmlTag(resp.body, "ValidationStatus").ifBlank { extractXmlTag(resp.body, "Status") }
                    UccOperationResult(
                        success = true,
                        operationType = op,
                        providerId = PROVIDER_ID,
                        httpStatusCode = resp.statusCode,
                        transactionId = txId,
                        filingNumber = filingNo,
                        receiptReference = ackRef,
                        filingStatusLabel = status.ifBlank { if (isHealthTest) "NY_DOS_2025_XML_VALIDATED" else "ACCEPTED" },
                        acknowledgmentText = extractXmlTag(resp.body, "ResponseMessage").ifBlank { status },
                        rawRequestPayload = xml,
                        rawResponseBody = resp.body,
                        recommendedNextStatus = if (isHealthTest) UccProviderConnectionStatus.TESTED else UccProviderConnectionStatus.OPERATIONAL,
                    )
                }
                401, 403 -> UccOperationResult(
                    success = false,
                    operationType = op,
                    providerId = PROVIDER_ID,
                    httpStatusCode = resp.statusCode,
                    rawRequestPayload = xml,
                    rawResponseBody = resp.body,
                    error = UccProviderError.AuthRejected(PROVIDER_ID, resp.statusCode, resp.body.take(240)),
                    recommendedNextStatus = UccProviderConnectionStatus.DISCONNECTED,
                )
                else -> UccOperationResult(
                    success = false,
                    operationType = op,
                    providerId = PROVIDER_ID,
                    httpStatusCode = resp.statusCode,
                    rawRequestPayload = xml,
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
                rawRequestPayload = xml,
                error = UccProviderError.TransportOrServerFailure(PROVIDER_ID, 0, t.localizedMessage ?: "Network error"),
                recommendedNextStatus = UccProviderConnectionStatus.DEGRADED,
            )
        }
    }
}
