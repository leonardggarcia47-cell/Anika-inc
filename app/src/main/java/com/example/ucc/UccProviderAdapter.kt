package com.example.ucc

import com.example.BuildConfig
import com.example.data.model.UccOperationType
import com.example.data.model.UccProviderClass
import com.example.data.model.UccProviderConnectionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

data class UccProviderCredentials(
    val primaryId: String,
    val secretToken: String,
    val sourceLabel: String,
) {
    val isConfigured: Boolean
        get() = UccCredentialVaultProvider.isRealCredential(primaryId) &&
            UccCredentialVaultProvider.isRealCredential(secretToken)
}

object UccCredentialVaultProvider {

    fun isRealCredential(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        val upper = value.trim().uppercase(Locale.US)
        if (upper.contains("PLACEHOLDER") || upper.startsWith("YOUR_") || upper == "CHANGEME") {
            return false
        }
        return upper.length >= 6
    }

    fun resolveCredentials(providerId: String): UccProviderCredentials {
        return when (providerId) {
            WaDolXmlAdapter.PROVIDER_ID -> UccProviderCredentials(
                primaryId = BuildConfig.WA_DOL_UCC_SUBSCRIBER_ID,
                secretToken = BuildConfig.WA_DOL_UCC_API_KEY,
                sourceLabel = "AI Studio Secrets (WA_DOL_UCC_SUBSCRIBER_ID / WA_DOL_UCC_API_KEY)",
            )
            GaGscccaWebServiceAdapter.PROVIDER_ID -> UccProviderCredentials(
                primaryId = BuildConfig.GA_GSCCCA_VENDOR_ID,
                secretToken = BuildConfig.GA_GSCCCA_API_TOKEN,
                sourceLabel = "AI Studio Secrets (GA_GSCCCA_VENDOR_ID / GA_GSCCCA_API_TOKEN)",
            )
            NyDosXml2025Adapter.PROVIDER_ID -> UccProviderCredentials(
                primaryId = BuildConfig.NY_DOS_UCC_USERNAME,
                secretToken = BuildConfig.NY_DOS_UCC_PASSWORD,
                sourceLabel = "AI Studio Secrets (NY_DOS_UCC_USERNAME / NY_DOS_UCC_PASSWORD)",
            )
            CscGlobalUccAdapter.PROVIDER_ID -> UccProviderCredentials(
                primaryId = "CSC_COMMERCIAL_ACCOUNT",
                secretToken = BuildConfig.CSC_GLOBAL_UCC_API_KEY,
                sourceLabel = "AI Studio Secrets (CSC_GLOBAL_UCC_API_KEY)",
            )
            CtCorpUccAdapter.PROVIDER_ID -> UccProviderCredentials(
                primaryId = "CT_CORP_COMMERCIAL_ACCOUNT",
                secretToken = BuildConfig.CT_CORP_WK_API_KEY,
                sourceLabel = "AI Studio Secrets (CT_CORP_WK_API_KEY)",
            )
            else -> UccProviderCredentials("", "", "Unmapped Provider")
        }
    }
}

data class UccHttpResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, String> = emptyMap(),
)

interface UccHttpTransport {
    suspend fun post(
        url: String,
        body: String,
        contentType: String,
        headers: Map<String, String> = emptyMap(),
    ): UccHttpResponse

    suspend fun get(
        url: String,
        headers: Map<String, String> = emptyMap(),
    ): UccHttpResponse
}

class OkHttpUccHttpTransport(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) : UccHttpTransport {

    override suspend fun post(
        url: String,
        body: String,
        contentType: String,
        headers: Map<String, String>,
    ): UccHttpResponse = withContext(Dispatchers.IO) {
        val builder = Request.Builder()
            .url(url)
            .post(body.toRequestBody(contentType.toMediaType()))
        headers.forEach { (k, v) -> builder.header(k, v) }
        client.newCall(builder.build()).execute().use { resp ->
            val hdrs = resp.headers.names().associateWith { resp.header(it).orEmpty() }
            UccHttpResponse(
                statusCode = resp.code,
                body = resp.body?.string().orEmpty(),
                headers = hdrs,
            )
        }
    }

    override suspend fun get(
        url: String,
        headers: Map<String, String>,
    ): UccHttpResponse = withContext(Dispatchers.IO) {
        val builder = Request.Builder().url(url).get()
        headers.forEach { (k, v) -> builder.header(k, v) }
        client.newCall(builder.build()).execute().use { resp ->
            val hdrs = resp.headers.names().associateWith { resp.header(it).orEmpty() }
            UccHttpResponse(
                statusCode = resp.code,
                body = resp.body?.string().orEmpty(),
                headers = hdrs,
            )
        }
    }
}

data class UccProviderCapabilities(
    val providerId: String,
    val officialIdentity: String,
    val providerClass: UccProviderClass,
    val jurisdictionsSupported: List<String>,
    val supportsUcc1Submission: Boolean,
    val supportsUcc3Submission: Boolean,
    val supportsSearchAndDocumentRetrieval: Boolean,
    val supportsStatusAndAcknowledgment: Boolean,
    val protocolFormat: String,
    val authAndCredentialRequirements: String,
    val sandboxEndpoint: String,
    val productionEndpoint: String,
    val paymentAndFeeRequirements: String,
    val rateLimitsAndRestrictions: String,
    val documentationUrls: List<String>,
    val supportedOperations: Set<UccOperationType>,
    val onboardingNotes: String,
    val initialConnectionStatus: UccProviderConnectionStatus,
)

data class UccFilingSubmissionRequest(
    val filingId: String,
    val universalAssetId: String,
    val debtorName: String,
    val debtorEntityType: String,
    val debtorJurisdictionCode: String,
    val debtorMailingAddress: String,
    val securedPartyName: String,
    val securedPartyMailingAddress: String,
    val collateralDescription: String,
    val filingType: String = "UCC-1",
    val amendmentType: String = "",
    val originalInitialFilingNumber: String = "",
    val securityAgreementRef: String = "",
    val loanAccountId: String = "",
    val obligationAmountUsd: Double = 0.0,
    val paymentTokenRef: String = "",
    val feeAuthorizedUsd: Double = 0.0,
)

data class UccSearchQueryRequest(
    val debtorName: String = "",
    val filingNumber: String = "",
    val jurisdictionCode: String = "US-WA",
    val includeLapsed: Boolean = false,
)

data class UccValidationResult(
    val valid: Boolean,
    val formattedPayload: String,
    val issues: List<String>,
    val statutoryFeeUsd: Double,
)

data class UccOperationResult(
    val success: Boolean,
    val operationType: UccOperationType,
    val providerId: String,
    val httpStatusCode: Int = 0,
    val transactionId: String = "",
    val filingNumber: String = "",
    val receiptReference: String = "",
    val filingStatusLabel: String = "",
    val acknowledgmentText: String = "",
    val searchSummaryText: String = "",
    val continuationDueIso: String = "",
    val rawRequestPayload: String = "",
    val rawResponseBody: String = "",
    val error: UccProviderError? = null,
    val recommendedNextStatus: UccProviderConnectionStatus? = null,
)

sealed class UccProviderError(val code: String, val message: String) {
    class UnsupportedCapability(providerId: String, op: UccOperationType, reason: String) :
        UccProviderError("UNSUPPORTED_CAPABILITY", "$providerId does not support ${op.name}: $reason")

    class MissingCredentials(providerId: String, detail: String) :
        UccProviderError("MISSING_CREDENTIALS", "$providerId requires valid credentials: $detail")

    class SchemaValidationError(providerId: String, issues: List<String>) :
        UccProviderError("SCHEMA_VALIDATION_ERROR", "$providerId validation failed: ${issues.joinToString("; ")}")

    class AuthRejected(providerId: String, statusCode: Int, detail: String) :
        UccProviderError("AUTH_REJECTED", "$providerId rejected auth (HTTP $statusCode): $detail")

    class TransportOrServerFailure(providerId: String, statusCode: Int, detail: String) :
        UccProviderError("TRANSPORT_FAILURE", "$providerId error (HTTP $statusCode): $detail")

    class JurisdictionMismatch(selectedProviderId: String, expectedJurisdiction: String, actualJurisdictions: List<String>) :
        UccProviderError(
            "JURISDICTION_MISMATCH",
            "$selectedProviderId covers ${actualJurisdictions.joinToString()}, which does not cover UCC Art. 9 debtor jurisdiction $expectedJurisdiction.",
        )
}

data class JurisdictionRoutingDecision(
    val debtorJurisdictionCode: String,
    val debtorEntityType: String,
    val collateralClass: String,
    val recommendedFilingJurisdiction: String,
    val recommendedProviderId: String,
    val statutoryBasis: String,
    val isCompatibleWithProvider: Boolean,
    val mismatchWarning: String?,
)

object UccJurisdictionRouter {
    fun evaluateRouting(
        debtorEntityType: String,
        debtorJurisdictionCode: String,
        collateralClass: String,
        selectedProviderId: String,
        providerCapabilities: UccProviderCapabilities,
    ): JurisdictionRoutingDecision {
        val cleanJur = debtorJurisdictionCode.trim().uppercase(Locale.US).ifBlank { "US-WA" }
        val normalizedCollateral = collateralClass.trim().uppercase(Locale.US)
        val isRealEstateFixture = normalizedCollateral.contains("FIXTURE") ||
            normalizedCollateral.contains("TIMBER") ||
            normalizedCollateral.contains("AS_EXTRACTED")

        val statutoryBasis = when {
            isRealEstateFixture -> "UCC § 9-301(3)(A)/(4) & § 9-501(a)(1): Fixture / timber / as-extracted collateral must be filed in local county real-estate office where collateral is situated."
            debtorEntityType.equals("REGISTERED_ORG", ignoreCase = true) ->
                "UCC §§ 9-301(1), 9-307(e): Registered organization (Corp/LLC) central UCC-1 filing must occur in state of organization ($cleanJur), NOT automatically Washington unless organized in WA."
            debtorEntityType.equals("INDIVIDUAL", ignoreCase = true) ->
                "UCC §§ 9-301(1), 9-307(b)(1): Individual debtor central UCC-1 filing is governed by debtor principal residence ($cleanJur)."
            else ->
                "UCC §§ 9-301(1), 9-307(b)(2)-(3): Non-registered organization files at place of business / chief executive office ($cleanJur)."
        }

        val recommendedProvider = when (cleanJur) {
            "US-WA", "WA" -> WaDolXmlAdapter.PROVIDER_ID
            "US-GA", "GA" -> GaGscccaWebServiceAdapter.PROVIDER_ID
            "US-NY", "NY" -> NyDosXml2025Adapter.PROVIDER_ID
            else -> if (cleanJur in providerCapabilities.jurisdictionsSupported) {
                providerCapabilities.providerId
            } else {
                CscGlobalUccAdapter.PROVIDER_ID
            }
        }

        val canonicalJur = if (cleanJur.startsWith("US-")) cleanJur else "US-$cleanJur"
        val coversJurisdiction = providerCapabilities.jurisdictionsSupported.any {
            it.equals(canonicalJur, ignoreCase = true) || it.startsWith("US-MULTI")
        }

        val warning = when {
            isRealEstateFixture ->
                "Fixture/Timber/Minerals collateral requires county land-record filing under UCC § 9-501(a)(1), not a central SOS filing alone."
            !coversJurisdiction ->
                "Jurisdiction mismatch: Debtor is organized/located in $canonicalJur, whereas ${providerCapabilities.officialIdentity} serves ${providerCapabilities.jurisdictionsSupported.joinToString()}. Do NOT default out-of-state filings to Washington."
            else -> null
        }

        return JurisdictionRoutingDecision(
            debtorJurisdictionCode = canonicalJur,
            debtorEntityType = debtorEntityType,
            collateralClass = collateralClass,
            recommendedFilingJurisdiction = canonicalJur,
            recommendedProviderId = recommendedProvider,
            statutoryBasis = statutoryBasis,
            isCompatibleWithProvider = coversJurisdiction && !isRealEstateFixture,
            mismatchWarning = warning,
        )
    }
}

interface UccProviderAdapter {
    val capabilities: UccProviderCapabilities

    suspend fun testConnection(
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult

    fun validateFiling(request: UccFilingSubmissionRequest): UccValidationResult

    suspend fun submitUCC1(
        request: UccFilingSubmissionRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult

    suspend fun submitUCC3(
        request: UccFilingSubmissionRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult

    suspend fun searchDebtor(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult

    suspend fun searchFilingNumber(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult

    suspend fun retrieveFiling(
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult

    suspend fun retrieveAcknowledgment(
        transactionId: String,
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult

    suspend fun getFilingStatus(
        transactionId: String,
        filingNumber: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult

    suspend fun monitorContinuation(
        filingNumber: String,
        filingDateIso: String,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult

    suspend fun retrieveSearchReport(
        query: UccSearchQueryRequest,
        credentials: UccProviderCredentials,
        useSandbox: Boolean,
        transport: UccHttpTransport,
    ): UccOperationResult
}

internal fun escapeXml(raw: String): String = raw
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")
    .replace("\"", "&quot;")
    .replace("'", "&apos;")

internal fun extractXmlTag(xml: String, tagName: String): String {
    val regex = Regex("<(?:[a-zA-Z0-9_]+:)?$tagName[^>]*>(.*?)</(?:[a-zA-Z0-9_]+:)?$tagName>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    return regex.find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty()
}

internal fun sha256HexUcc(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
}
