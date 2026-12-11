package com.example.ucc

import com.example.data.model.UccOperationType
import com.example.data.model.UccProviderClass
import com.example.data.model.UccProviderConnectionStatus
import java.time.LocalDate

/**
 * Washington State Department of Licensing (WA DOL) — UCC Business-to-Government (B2G) XML Adapter.
 * Uses distinct WA DOL B2G XML transmission envelopes and XML acknowledgments.
 * Note: Production & sandbox machine access requires confirmed WA DOL B2G subscriber onboarding
 * and active subscriber credentials (`WA_DOL_UCC_SUBSCRIBER_ID` & `WA_DOL_UCC_API_KEY`).
 */
class WaDolXmlAdapter : UccProviderAdapter {

    companion object {
        const val PROVIDER_ID = "WA_DOL_UCC_XML"
    }

    override val capabilities: UccProviderCapabilities = UccProviderCapabilities(
        providerId = PROVIDER_ID,
        officialIdentity = "Washington State Department of Licensing — UCC Filing Office",
        providerClass = UccProviderClass.GOVERNMENT,
        jurisdictionsSupported = listOf("US-WA"),
        supportsUcc1Submission = true,
        supportsUcc3Submission = true,
        supportsSearchAndDocumentRetrieval = true,
        supportsStatusAndAcknowledgment = true,
        protocolFormat = "XML (WA DOL B2G XML Transmission over HTTPS)",
        authAndCredentialRequirements = "WA DOL B2G Subscriber Account onboarding + Subscriber ID + API Key (`WA_DOL_UCC_SUBSCRIBER_ID`, `WA_DOL_UCC_API_KEY` via Secrets panel).",
        sandboxEndpoint = "https://ucc-test.dol.wa.gov/b2g/xml/submit",
        productionEndpoint = "https://ucc.dol.wa.gov/b2g/xml/submit",
        paymentAndFeeRequirements = "WA DOL statutory XML filing fee ($23.00–$30.00 electronic UCC-1/UCC-3) settled via pre-funded WA DOL Subscriber Account.",
        rateLimitsAndRestrictions = "US-WA debtors only (RCW 62A.9A-501); synchronous XML batch/single packet size <= 5 MB; B2G onboarding approval required.",
        documentationUrls = listOf(
            "https://dol.wa.gov/professional-licenses/ucc-uniform-commercial-code",
            "https://dol.wa.gov/professional-licenses/ucc-uniform-commercial-code/ucc-bulk-and-xml-filings",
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
        onboardingNotes = "Documented WA DOL XML machine interface; confirm subscriber ID, endpoint URL, and test-environment onboarding before live use.",
        initialConnectionStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
    )

    private fun endpoint(useSandbox: Boolean): String =
        if (useSandbox) capabilities.sandboxEndpoint else capabilities.productionEndpoint

    private fun buildHealthCheckXml(subscriberId: String): String = """
        <?xml version="1.0" encoding="UTF-8"?>
        <WaDolUccEnvelope xmlns="urn:us:wa:dol:ucc:b2g:v1">
            <Header>
                <SubscriberId>${escapeXml(subscriberId)}</SubscriberId>
                <Operation>B2G_PING</Operation>
            </Header>
            <Body>
                <DiagnosticsRequest includeFeeTable="true" />
            </Body>
        </WaDolUccEnvelope>
    """.trimIndent()

    fun buildUcc1XmlPayload(request: UccFilingSubmissionRequest, subscriberId: String): String = """
        <?xml version="1.0" encoding="UTF-8"?>
        <WaDolUccEnvelope xmlns="urn:us:wa:dol:ucc:b2g:v1">
            <Header>
                <SubscriberId>${escapeXml(subscriberId.ifBlank { "UNCONFIGURED_SUBSCRIBER" })}</SubscriberId>
                <TransactionRef>${escapeXml(request.filingId)}</TransactionRef>
                <FormType>UCC1</FormType>
                <Jurisdiction>${escapeXml(request.debtorJurisdictionCode)}</Jurisdiction>
            </Header>
            <UCC1FinancingStatement>
                <Debtor>
                    <OrganizationOrIndividual>${escapeXml(request.debtorEntityType)}</OrganizationOrIndividual>
                    <LegalName>${escapeXml(request.debtorName)}</LegalName>
                    <JurisdictionOfOrganization>${escapeXml(request.debtorJurisdictionCode)}</JurisdictionOfOrganization>
                    <MailingAddress>${escapeXml(request.debtorMailingAddress)}</MailingAddress>
                </Debtor>
                <SecuredParty>
                    <LegalName>${escapeXml(request.securedPartyName)}</LegalName>
                    <MailingAddress>${escapeXml(request.securedPartyMailingAddress)}</MailingAddress>
                </SecuredParty>
                <CollateralStatement>${escapeXml(request.collateralDescription)}</CollateralStatement>
                <AssetLinkReference>
                    <UniversalAssetId>${escapeXml(request.universalAssetId)}</UniversalAssetId>
                    <SecurityAgreementRef>${escapeXml(request.securityAgreementRef)}</SecurityAgreementRef>
                </AssetLinkReference>
            </UCC1FinancingStatement>
        </WaDolUccEnvelope>
    """.trimIndent()

    fun buildUcc3XmlPayload(request: UccFilingSubmissionRequest, subscriberId: String): String = """
        <?xml version="1.0" encoding="UTF-8"?>
        <WaDolUccEnvelope xmlns="urn:us:wa:dol:ucc:b2g:v1">
            <Header>
                <SubscriberId>${escapeXml(subscriberId.ifBlank { "UNCONFIGURED_SUBSCRIBER" })}</SubscriberId>
                <TransactionRef>${escapeXml(request.filingId)}</TransactionRef>
                <FormType>UCC3</FormType>
            </Header>
            <UCC3Amendment>
                <InitialFinancingStatementNumber>${escapeXml(request.originalInitialFilingNumber)}</InitialFinancingStatementNumber>
                <ActionType>${escapeXml(request.amendmentType.ifBlank { "CONTINUATION" })}</ActionType>
                <DebtorName>${escapeXml(request.debtorName)}</DebtorName>
                <SecuredPartyName>${escapeXml(request.securedPartyName)}</SecuredPartyName>
                <CollateralAmendment>${escapeXml(request.collateralDescription)}</CollateralAmendment>
            </UCC3Amendment>
        </WaDolUccEnvelope>
    """.trimIndent()

    override fun validateFiling(request: UccFilingSubmissionRequest): UccValidationResult {
        val issues = mutableListOf<String>()
        if (request.debtorName.isBlank()) issues += "Debtor legal name is required."
        if (request.securedPartyName.isBlank()) issues += "Secured party name is required."
        if (request.collateralDescription.isBlank()) issues += "Collateral description is required."
        if (!request.debtorJurisdictionCode.uppercase().contains("WA")) {
            issues += "WA DOL B2G XML only accepts debtors governed by Washington (US-WA) under RCW 62A.9A-501."
        }
        val isUcc3 = request.filingType.equals("UCC-3", ignoreCase = true)
        if (isUcc3 && request.originalInitialFilingNumber.isBlank()) {
            issues += "UCC-3 requires originalInitialFilingNumber."
        }
        val payload = if (isUcc3) buildUcc3XmlPayload(request, "PREVIEW") else buildUcc1XmlPayload(request, "PREVIEW")
        return UccValidationResult(
            valid = issues.isEmpty(),
            formattedPayload = payload,
            issues = issues,
            statutoryFeeUsd = 23.0,
        )
    }

    override suspend fun testConnection(
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        if (!credentials.isConfigured) {
            return UccOperationResult(
                success = false,
                operationType = UccOperationType.TEST_CONNECTION,
                providerId = PROVIDER_ID,
                rawRequestPayload = buildHealthCheckXml("MISSING"),
                error = UccProviderError.MissingCredentials(PROVIDER_ID, capabilities.authAndCredentialRequirements),
                recommendedNextStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
            )
        }
        val xmlReq = buildHealthCheckXml(credentials.primaryId)
        val url = endpoint(useSandbox)
        return executeHttpAndMap(
            op = UccOperationType.TEST_CONNECTION,
            url = url,
            xmlBody = xmlReq,
            credentials = credentials,
            transport = transport,
            isHealthTest = true,
        )
    }

    override suspend fun submitUCC1(
        request: UccFilingSubmissionRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = submitFilingInternal(UccOperationType.SUBMIT_UCC1, request, credentials, useSandbox, transport)

    override suspend fun submitUCC3(
        request: UccFilingSubmissionRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = submitFilingInternal(UccOperationType.SUBMIT_UCC3, request, credentials, useSandbox, transport)

    private suspend fun submitFilingInternal(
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
        if (!credentials.isConfigured) {
            return UccOperationResult(
                success = false,
                operationType = op,
                providerId = PROVIDER_ID,
                rawRequestPayload = validation.formattedPayload,
                error = UccProviderError.MissingCredentials(PROVIDER_ID, capabilities.authAndCredentialRequirements),
                recommendedNextStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
            )
        }
        val xml = if (op == UccOperationType.SUBMIT_UCC3) {
            buildUcc3XmlPayload(request, credentials.primaryId)
        } else {
            buildUcc1XmlPayload(request, credentials.primaryId)
        }
        return executeHttpAndMap(op, endpoint(useSandbox), xml, credentials, transport, isHealthTest = false)
    }

    override suspend fun searchDebtor(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <WaDolUccEnvelope xmlns="urn:us:wa:dol:ucc:b2g:v1">
                <Header><SubscriberId>${escapeXml(credentials.primaryId)}</SubscriberId><Operation>SEARCH_DEBTOR</Operation></Header>
                <DebtorSearchRequest><DebtorName>${escapeXml(query.debtorName)}</DebtorName><IncludeLapsed>${query.includeLapsed}</IncludeLapsed></DebtorSearchRequest>
            </WaDolUccEnvelope>
        """.trimIndent()
        return executeAuthenticatedQuery(UccOperationType.SEARCH_DEBTOR, xml, credentials, useSandbox, transport)
    }

    override suspend fun searchFilingNumber(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <WaDolUccEnvelope xmlns="urn:us:wa:dol:ucc:b2g:v1">
                <Header><SubscriberId>${escapeXml(credentials.primaryId)}</SubscriberId><Operation>SEARCH_FILING_NUMBER</Operation></Header>
                <FilingNumberSearchRequest><FilingNumber>${escapeXml(query.filingNumber)}</FilingNumber></FilingNumberSearchRequest>
            </WaDolUccEnvelope>
        """.trimIndent()
        return executeAuthenticatedQuery(UccOperationType.SEARCH_FILING_NUMBER, xml, credentials, useSandbox, transport)
    }

    override suspend fun retrieveFiling(
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult = searchFilingNumber(UccSearchQueryRequest(filingNumber = filingNumber), credentials, useSandbox, transport)
        .copy(operationType = UccOperationType.RETRIEVE_FILING)

    override suspend fun retrieveAcknowledgment(
        transactionId: String,
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <WaDolUccEnvelope xmlns="urn:us:wa:dol:ucc:b2g:v1">
                <Header><SubscriberId>${escapeXml(credentials.primaryId)}</SubscriberId><Operation>RETRIEVE_ACK</Operation></Header>
                <AcknowledgmentQuery><TransactionId>${escapeXml(transactionId)}</TransactionId><FilingNumber>${escapeXml(filingNumber)}</FilingNumber></AcknowledgmentQuery>
            </WaDolUccEnvelope>
        """.trimIndent()
        return executeAuthenticatedQuery(UccOperationType.RETRIEVE_ACKNOWLEDGMENT, xml, credentials, useSandbox, transport)
    }

    override suspend fun getFilingStatus(
        transactionId: String,
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <WaDolUccEnvelope xmlns="urn:us:wa:dol:ucc:b2g:v1">
                <Header><SubscriberId>${escapeXml(credentials.primaryId)}</SubscriberId><Operation>GET_FILING_STATUS</Operation></Header>
                <StatusQuery><TransactionId>${escapeXml(transactionId)}</TransactionId><FilingNumber>${escapeXml(filingNumber)}</FilingNumber></StatusQuery>
            </WaDolUccEnvelope>
        """.trimIndent()
        return executeAuthenticatedQuery(UccOperationType.GET_FILING_STATUS, xml, credentials, useSandbox, transport)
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
        val windowOpenDate = lapseDate?.minusMonths(6)
        val note = if (lapseDate != null && windowOpenDate != null) {
            "WA UCC-1 continuation window under RCW 62A.9A-515: opens $windowOpenDate (6 months prior to lapse $lapseDate)."
        } else {
            "Filing date not yet confirmed; monitor begins upon accepted WA DOL FilingDate."
        }
        return if (!credentials.isConfigured) {
            UccOperationResult(
                success = false,
                operationType = UccOperationType.MONITOR_CONTINUATION,
                providerId = PROVIDER_ID,
                continuationDueIso = lapseDate?.toString().orEmpty(),
                searchSummaryText = note,
                error = UccProviderError.MissingCredentials(PROVIDER_ID, capabilities.authAndCredentialRequirements),
                recommendedNextStatus = UccProviderConnectionStatus.CONFIGURATION_REQUIRED,
            )
        } else {
            val statusResult = getFilingStatus("", filingNumber, credentials, useSandbox, transport)
            statusResult.copy(
                operationType = UccOperationType.MONITOR_CONTINUATION,
                continuationDueIso = lapseDate?.toString().orEmpty(),
                searchSummaryText = "$note Provider Status: ${statusResult.filingStatusLabel}",
            )
        }
    }

    override suspend fun retrieveSearchReport(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <WaDolUccEnvelope xmlns="urn:us:wa:dol:ucc:b2g:v1">
                <Header><SubscriberId>${escapeXml(credentials.primaryId)}</SubscriberId><Operation>CERTIFIED_SEARCH_REPORT</Operation></Header>
                <SearchReportRequest><DebtorName>${escapeXml(query.debtorName)}</DebtorName><FilingNumber>${escapeXml(query.filingNumber)}</FilingNumber></SearchReportRequest>
            </WaDolUccEnvelope>
        """.trimIndent()
        return executeAuthenticatedQuery(UccOperationType.RETRIEVE_SEARCH_REPORT, xml, credentials, useSandbox, transport)
    }

    private suspend fun executeAuthenticatedQuery(
        op: UccOperationType,
        xml: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult {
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
        return executeHttpAndMap(op, endpoint(useSandbox), xml, credentials, transport, isHealthTest = false)
    }

    private suspend fun executeHttpAndMap(
        op: UccOperationType,
        url: String,
        xmlBody: String,
        credentials: UccProviderCredentials,
        transport: UccHttpTransport,
        isHealthTest: Boolean,
    ): UccOperationResult {
        return try {
            val response = transport.post(
                url = url,
                body = xmlBody,
                contentType = "application/xml; charset=utf-8",
                headers = mapOf(
                    "X-WA-DOL-Subscriber-Id" to credentials.primaryId,
                    "Authorization" to "Bearer ${credentials.secretToken}",
                ),
            )
            when (response.statusCode) {
                in 200..299 -> {
                    val filingNo = extractXmlTag(response.body, "FilingNumber")
                    val txId = extractXmlTag(response.body, "TransactionId")
                    val receipt = extractXmlTag(response.body, "AcknowledgmentId").ifBlank { extractXmlTag(response.body, "ReceiptRef") }
                    val statusLabel = extractXmlTag(response.body, "FilingStatus").ifBlank { extractXmlTag(response.body, "Status") }
                    val ackText = extractXmlTag(response.body, "AcknowledgmentSummary").ifBlank { statusLabel }
                    UccOperationResult(
                        success = true,
                        operationType = op,
                        providerId = PROVIDER_ID,
                        httpStatusCode = response.statusCode,
                        transactionId = txId,
                        filingNumber = filingNo,
                        receiptReference = receipt,
                        filingStatusLabel = statusLabel.ifBlank { if (isHealthTest) "B2G_XML_AUTH_OK" else "ACCEPTED" },
                        acknowledgmentText = ackText,
                        searchSummaryText = extractXmlTag(response.body, "SearchMatches").ifBlank { ackText },
                        rawRequestPayload = xmlBody,
                        rawResponseBody = response.body,
                        recommendedNextStatus = if (isHealthTest) UccProviderConnectionStatus.TESTED else UccProviderConnectionStatus.OPERATIONAL,
                    )
                }
                401, 403 -> UccOperationResult(
                    success = false,
                    operationType = op,
                    providerId = PROVIDER_ID,
                    httpStatusCode = response.statusCode,
                    rawRequestPayload = xmlBody,
                    rawResponseBody = response.body,
                    error = UccProviderError.AuthRejected(PROVIDER_ID, response.statusCode, response.body.take(240)),
                    recommendedNextStatus = UccProviderConnectionStatus.DISCONNECTED,
                )
                else -> UccOperationResult(
                    success = false,
                    operationType = op,
                    providerId = PROVIDER_ID,
                    httpStatusCode = response.statusCode,
                    rawRequestPayload = xmlBody,
                    rawResponseBody = response.body,
                    error = UccProviderError.TransportOrServerFailure(PROVIDER_ID, response.statusCode, response.body.take(240)),
                    recommendedNextStatus = UccProviderConnectionStatus.DEGRADED,
                )
            }
        } catch (t: Exception) {
            UccOperationResult(
                success = false,
                operationType = op,
                providerId = PROVIDER_ID,
                rawRequestPayload = xmlBody,
                error = UccProviderError.TransportOrServerFailure(PROVIDER_ID, 0, t.localizedMessage ?: "Network failure"),
                recommendedNextStatus = UccProviderConnectionStatus.DEGRADED,
            )
        }
    }
}
