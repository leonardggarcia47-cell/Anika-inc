package com.example.permissionsbridge

import android.content.Context
import com.example.BuildConfig
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val PREFS_NAME = "anika_permissions_occ_play_v1"
private const val KEY_PERMISSIONS = "writing_permissions_json"
private const val KEY_PLAY_APPS = "play_bridge_apps_json"
private const val KEY_CONTRACTS = "payment_payout_contracts_json"
private const val KEY_OCC_CHECKS = "occ_tprm_checked_ids_json"

const val BRIDGE_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class PermissionGrantType(
    val label: String,
    val primaryCitation: String,
    val requiresSignedWriting: Boolean,
    val requiresGoodwill: Boolean,
    val isLegalCapability: Boolean = false,
    val requiresConfidentialityReview: Boolean = false,
) {
    EXCLUSIVE_COPYRIGHT_LICENSE(
        label = "Exclusive Copyright License",
        primaryCitation = "17 U.S.C. § 204(a) · 15 U.S.C. § 7001",
        requiresSignedWriting = true,
        requiresGoodwill = false,
    ),
    NON_EXCLUSIVE_LICENSE(
        label = "Non-Exclusive License",
        primaryCitation = "Contract Law · UCC § 9-408",
        requiresSignedWriting = false,
        requiresGoodwill = false,
    ),
    WORK_MADE_FOR_HIRE(
        label = "Work Made for Hire Agreement",
        primaryCitation = "17 U.S.C. §§ 101, 201(b) · 15 U.S.C. § 7001",
        requiresSignedWriting = true,
        requiresGoodwill = false,
    ),
    FULL_COPYRIGHT_ASSIGNMENT(
        label = "Full Copyright Assignment",
        primaryCitation = "17 U.S.C. §§ 204(a), 205 · 15 U.S.C. § 7001",
        requiresSignedWriting = true,
        requiresGoodwill = false,
    ),
    PATENT_ASSIGNMENT(
        label = "Patent Rights Assignment",
        primaryCitation = "35 U.S.C. § 261 (3-month USPTO notice)",
        requiresSignedWriting = true,
        requiresGoodwill = false,
    ),
    TRADEMARK_GOODWILL_ASSIGNMENT(
        label = "Trademark + Goodwill Assignment",
        primaryCitation = "15 U.S.C. § 1060 (Lanham Act)",
        requiresSignedWriting = true,
        requiresGoodwill = true,
    ),
    SYNC_AND_MASTER_CLEARANCE(
        label = "Music Sync & Master Clearance",
        primaryCitation = "17 U.S.C. §§ 106, 115, 204(a)",
        requiresSignedWriting = true,
        requiresGoodwill = false,
    ),
    GOOGLE_PLAY_DISTRIBUTION_GRANT(
        label = "Google Play App Distribution Grant",
        primaryCitation = "17 U.S.C. § 204(a) · ESIGN 15 U.S.C. § 7001",
        requiresSignedWriting = true,
        requiresGoodwill = false,
    ),
    ATTORNEY_CLIENT_ENGAGEMENT_AUTH(
        label = "Limited-Scope Representation Auth",
        primaryCitation = "ABA Model Rules 1.2(c), 1.5(b) · ESIGN 15 U.S.C. § 7001",
        requiresSignedWriting = true,
        requiresGoodwill = false,
        isLegalCapability = true,
        requiresConfidentialityReview = true,
    ),
    PRO_HAC_VICE_CONSENT(
        label = "Local Counsel / Co-Counsel Consent",
        primaryCitation = "Local Court Rules · FRCP Rule 83",
        requiresSignedWriting = true,
        requiresGoodwill = false,
        isLegalCapability = true,
        requiresConfidentialityReview = true,
    ),
    LEGAL_AI_DATA_AUTH(
        label = "Legal AI Research & Confidentiality Auth",
        primaryCitation = "ABA Formal Op. 512 · Model Rule 1.6",
        requiresSignedWriting = true,
        requiresGoodwill = false,
        isLegalCapability = true,
        requiresConfidentialityReview = true,
    ),
    RECORDS_DISCOVERY_RELEASE(
        label = "Records & Discovery Release",
        primaryCitation = "FRCP 34 & 5.2 (Privacy Redaction)",
        requiresSignedWriting = true,
        requiresGoodwill = false,
        isLegalCapability = true,
        requiresConfidentialityReview = true,
    ),
    EFILING_SIGNER_AUTHORIZATION(
        label = "E-Filing / CM-ECF Signer Auth",
        primaryCitation = "Local CM/ECF Rules · ESIGN 15 U.S.C. § 7001",
        requiresSignedWriting = true,
        requiresGoodwill = false,
        isLegalCapability = true,
        requiresConfidentialityReview = true,
    ),
    CIVIL_RIGHTS_PRIVACY_WAIVER(
        label = "Limited Civil Rights Counsel Release",
        primaryCitation = "Model Rule 1.6 · Protective Order Notice",
        requiresSignedWriting = true,
        requiresGoodwill = false,
        isLegalCapability = true,
        requiresConfidentialityReview = true,
    ),
    WEB_PUBLISHING_DOMAIN_AUTH(
        label = "Website & Domain Publishing Auth",
        primaryCitation = "17 U.S.C. § 204(a) · ESIGN 15 U.S.C. § 7001",
        requiresSignedWriting = true,
        requiresGoodwill = false,
        isLegalCapability = false,
    ),
    SMART_CONTRACT_IP_MINT_AUTH(
        label = "Base 8453 Smart Contract IP Mint Auth",
        primaryCitation = "17 U.S.C. § 204(a) · ERC-721 / ERC-2981",
        requiresSignedWriting = true,
        requiresGoodwill = false,
        isLegalCapability = false,
    ),
    ONCHAIN_ROYALTY_SPLIT_AUTH(
        label = "On-Chain Royalty Split Mandate",
        primaryCitation = "UCC § 9-406 · ERC-2981 · 15 U.S.C. § 7001",
        requiresSignedWriting = true,
        requiresGoodwill = false,
        isLegalCapability = false,
    ),
    OPEN_LICENSE_CREATIVE_COMMONS(
        label = "Open / Creative Commons Web License",
        primaryCitation = "CC BY 4.0 · Contract Law · 17 U.S.C. § 106",
        requiresSignedWriting = false,
        requiresGoodwill = false,
        isLegalCapability = false,
    ),
    BANK_TREASURY_WRITE_MANDATE(
        label = "Bank & Treasury Write-Permission Mandate",
        primaryCitation = "UCC Article 4A · ESIGN 15 U.S.C. § 7001",
        requiresSignedWriting = true,
        requiresGoodwill = false,
        isLegalCapability = false,
    ),
    FEDNOW_NACHA_SIGNING_AUTH(
        label = "FedNow ISO 20022 & NACHA ACH Execution Auth",
        primaryCitation = "NACHA Rules · ISO 20022 pacs.008 · 15 U.S.C. § 7001",
        requiresSignedWriting = true,
        requiresGoodwill = false,
        isLegalCapability = false,
    ),
}

data class WritingPermissionInput(
    val workTitle: String,
    val grantorName: String,
    val granteeName: String,
    val grantType: PermissionGrantType,
    val territory: String,
    val termYears: Int,
    val feeOrRoyaltySummary: String,
    val hasIntentToSign: Boolean,
    val hasLogicalAssociation: Boolean,
    val isRetrievableByParties: Boolean,
    val includesGoodwill: Boolean,
    val hasConfidentialityReview: Boolean = true,
    val linkedBaseContract: String = "",
    val linkedWebsiteDomain: String = "",
)

data class WritingPermissionRecord(
    val permissionId: String,
    val workTitle: String,
    val grantorName: String,
    val granteeName: String,
    val grantType: PermissionGrantType,
    val territory: String,
    val termYears: Int,
    val feeOrRoyaltySummary: String,
    val esignCompliant: Boolean,
    val statutoryCompliant: Boolean,
    val complianceNotes: String,
    val documentText: String,
    val issuedAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
    val linkedBaseContract: String = "",
    val linkedWebsiteDomain: String = "",
)

data class OccPublicEndpoint(
    val id: String,
    val name: String,
    val url: String,
    val citation: String,
    val purpose: String,
)

data class OccProbeResult(
    val endpointId: String,
    val name: String,
    val url: String,
    val isReachable: Boolean,
    val httpCode: Int,
    val latencyMs: Long,
    val detail: String,
    val checkedAtUtc: String,
)

data class OccTprmChecklistItem(
    val id: String,
    val stage: String,
    val title: String,
    val description: String,
    val citation: String,
)

data class PlayBridgeAppSpec(
    val appId: String,
    val displayTitle: String,
    val packageName: String,
    val versionName: String,
    val targetSdk: Int,
    val category: String,
    val sha256CertFingerprint: String,
    val privacyPolicyUrl: String,
    val playStoreUrl: String,
    val zeroProhibitedPermissions: Boolean,
    val roleSummary: String,
)

data class PlayBridgeValidation(
    val titleUnder30Chars: Boolean,
    val targetSdkCompliant: Boolean,
    val validPackageId: Boolean,
    val hasPrivacyPolicyHttps: Boolean,
    val zeroProhibitedPermissions: Boolean,
    val readyScore: Int,
)

data class PayoutPartyLine(
    val partyName: String,
    val role: String,
    val shareBps: Int, // 10000 = 100.00%
    val paymentRail: String,
    val taxFormHint: String,
)

data class ComputedPartyPayout(
    val partyName: String,
    val role: String,
    val shareBps: Int,
    val sharePct: Double,
    val payoutUsd: Double,
    val paymentRail: String,
    val taxFormHint: String,
)

data class PaymentPayoutContract(
    val contractId: String,
    val contractTitle: String,
    val grossAmountUsd: Double,
    val linkedPermissionId: String,
    val linkedPlayPackage: String,
    val totalBps: Int,
    val isBalanced: Boolean,
    val payouts: List<ComputedPartyPayout>,
    val contractText: String,
    val createdAtUtc: String,
    val prevHash: String,
    val contractSha256: String,
)

data class ChainVerificationSummary(
    val totalRecords: Int,
    val isIntact: Boolean,
    val brokenAtIndex: Int?,
    val headHash: String,
    val message: String,
)

object AnikaPermissionsOccPlayContractsEngine {

    const val NOTICE =
        "Writing Permissions (17 U.S.C. § 204(a) & ESIGN 15 U.S.C. § 7001), public OCC reference tools " +
            "(not affiliated with or endorsed by the OCC), Google Play App Link bridge specifications, " +
            "and multi-party payment contract templates. Informational templates only — consult licensed counsel before execution."

    private const val PLACEHOLDER_SHA256_FINGERPRINT =
        "REPLACE:WITH:PLAY:CONSOLE:APP:SIGNING:SHA256:FINGERPRINT:HEX:00:00:00"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    val occPublicEndpoints: List<OccPublicEndpoint> = listOf(
        OccPublicEndpoint(
            id = "occ_bulletin_2023_17",
            name = "OCC Bulletin 2023-17 (Third-Party Risk)",
            url = "https://www.occ.gov/news-events/bulletins/2023/bulletin-2023-17.html",
            citation = "OCC Bulletin 2023-17",
            purpose = "Interagency guidance for bank-fintech third-party relationship risk management.",
        ),
        OccPublicEndpoint(
            id = "ecfr_12_5_20",
            name = "eCFR 12 C.F.R. § 5.20 (Charters)",
            url = "https://www.ecfr.gov/current/title-12/chapter-I/part-5/section-5.20",
            citation = "12 C.F.R. § 5.20",
            purpose = "Federal rules for organizing a national bank or federal savings association.",
        ),
        OccPublicEndpoint(
            id = "occ_licensing",
            name = "OCC Charters & Licensing Portal",
            url = "https://www.occ.gov/topics/charters-and-licensing/index-charters-and-licensing.html",
            citation = "OCC Licensing Manual",
            purpose = "Public federal chartering, notices, and licensing reference manuals.",
        ),
        OccPublicEndpoint(
            id = "ffiec_cdr",
            name = "FFIEC Public Call Report Data (CDR)",
            url = "https://cdr.ffiec.gov/public/",
            citation = "FFIEC 031 / 041 / 051",
            purpose = "Public bank financial call reports and Uniform Bank Performance Reports.",
        ),
    )

    val occTprmChecklist: List<OccTprmChecklistItem> = listOf(
        OccTprmChecklistItem(
            id = "tprm_planning",
            stage = "1. Planning",
            title = "Business Case & Risk Scope Documented",
            description = "Define strategic purpose, data flows, customer impact, and critical-activity determination.",
            citation = "OCC Bulletin 2023-17 § III.A",
        ),
        OccTprmChecklistItem(
            id = "tprm_diligence",
            stage = "2. Due Diligence",
            title = "Security, Legal & Financial Verification",
            description = "Verify entity good standing, SOC 2/ISO 27001 controls, compliance history, and insurance.",
            citation = "OCC Bulletin 2023-17 § III.B",
        ),
        OccTprmChecklistItem(
            id = "tprm_contract",
            stage = "3. Contract Negotiation",
            title = "Written Contract, SLAs & Audit Rights",
            description = "Include ESIGN-compliant terms, cybersecurity notice windows, IP ownership, and right-to-audit clauses.",
            citation = "OCC Bulletin 2023-17 § III.C",
        ),
        OccTprmChecklistItem(
            id = "tprm_monitoring",
            stage = "4. Ongoing Monitoring",
            title = "KPI / Incident / Regulatory Drift Tracking",
            description = "Track uptime, chargeback/dispute rates, complaint logs, and periodic control attestations.",
            citation = "OCC Bulletin 2023-17 § III.D",
        ),
        OccTprmChecklistItem(
            id = "tprm_exit",
            stage = "5. Termination & Exit",
            title = "Data Return, Deletion & Continuity Plan",
            description = "Document transition timelines, customer fund return procedures, and IP record export.",
            citation = "OCC Bulletin 2023-17 § III.E",
        ),
        OccTprmChecklistItem(
            id = "tprm_governance",
            stage = "6. Governance",
            title = "Board Oversight & Immutable Record Retention",
            description = "Maintain board minutes, independent reviews, and tamper-evident compliance logs.",
            citation = "OCC Bulletin 2023-17 § IV",
        ),
    )

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    // --- 1. WRITING PERMISSIONS ---

    fun computePermissionHash(
        permissionId: String,
        workTitle: String,
        grantorName: String,
        granteeName: String,
        grantType: PermissionGrantType,
        termYears: Int,
        issuedAtUtc: String,
        prevHash: String,
    ): String = sha256Hex(
        "$permissionId|$workTitle|$grantorName|$granteeName|${grantType.name}|$termYears|$issuedAtUtc|$prevHash",
    )

    fun createWritingPermission(
        context: Context,
        input: WritingPermissionInput,
    ): Pair<WritingPermissionRecord, List<WritingPermissionRecord>> {
        val existing = loadWritingPermissions(context)
        val prevHash = existing.lastOrNull()?.recordSha256 ?: BRIDGE_GENESIS_HASH
        val id = "PRM-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val title = input.workTitle.trim().ifBlank { "Anika Inc. Protected Work" }
        val grantor = input.grantorName.trim().ifBlank { "Rights Holder / Creator" }
        val grantee = input.granteeName.trim().ifBlank { "Anika Incorporated" }
        val territory = input.territory.trim().ifBlank { "Worldwide" }
        val term = input.termYears.coerceIn(1, 120)
        val compensation = input.feeOrRoyaltySummary.trim().ifBlank { "Per executed Payout Contract" }
        val ts = nowIso()

        val esignOk = input.hasIntentToSign && input.hasLogicalAssociation && input.isRetrievableByParties
        val goodwillOk = !input.grantType.requiresGoodwill || input.includesGoodwill
        val confidentialityOk = !input.grantType.requiresConfidentialityReview || input.hasConfidentialityReview
        val statutoryOk = esignOk && goodwillOk && confidentialityOk

        val notes = buildList {
            if (!esignOk) add("ESIGN § 7001 incomplete: confirm intent to sign, logical association, and retrievability.")
            if (!goodwillOk) add("Lanham Act § 1060 warning: trademark assignment must convey associated business goodwill.")
            if (!confidentialityOk) add("Rule 1.6 / FRCP 5.2 warning: confirm confidentiality & PII redaction review before legal capability use.")
            if (statutoryOk) add("Satisfies written/ESIGN form criteria (${input.grantType.primaryCitation}).")
        }.joinToString(" ")

        val docText = buildString {
            appendLine(if (input.grantType.isLegalCapability) "LEGAL CAPABILITY WRITTEN AUTHORIZATION & PERMISSION" else "WRITTEN PERMISSION & RIGHTS CONVEYANCE INSTRUMENT")
            appendLine("Document ID: $id | Issued UTC: $ts")
            appendLine("Governing Basis: ${input.grantType.primaryCitation}")
            appendLine("------------------------------------------------------------")
            appendLine("Grant Type: ${input.grantType.label}")
            appendLine("Subject Matter / Asset: $title")
            appendLine("Grantor (Authorizing Party): $grantor")
            appendLine("Grantee (Authorized Party / Counsel): $grantee")
            appendLine("Jurisdiction / Territory: $territory | Term: $term year(s)")
            appendLine("Consideration / Terms: $compensation")
            val linkedContract = input.linkedBaseContract.trim()
            val linkedDomain = input.linkedWebsiteDomain.trim()
            if (linkedContract.isNotBlank()) {
                appendLine("Linked Base Mainnet (8453) Contract: $linkedContract")
            }
            if (linkedDomain.isNotBlank()) {
                appendLine("Linked Authorized Website / Domain: $linkedDomain")
            }
            if (input.grantType.requiresGoodwill) {
                appendLine("Goodwill Clause (15 U.S.C. § 1060): ${if (input.includesGoodwill) "INCLUDED with associated business goodwill." else "MISSING — REQUIRED BEFORE EXECUTION."}")
            }
            if (input.grantType.requiresConfidentialityReview) {
                appendLine("Confidentiality & Redaction Review (Rule 1.6 / FRCP 5.2): ${if (input.hasConfidentialityReview) "CONFIRMED — privileged/sensitive fields reviewed." else "PENDING — DO NOT SUBMIT UNTIL REVIEWED."}")
            }
            appendLine()
            appendLine("ESIGN & UETA ELECTRONIC EXECUTION ATTESTATION (15 U.S.C. § 7001):")
            appendLine("- Intent to Sign: ${if (input.hasIntentToSign) "Confirmed" else "Pending"}")
            appendLine("- Logical Association to Record: ${if (input.hasLogicalAssociation) "Confirmed" else "Pending"}")
            appendLine("- Accurate Retention & Retrievability: ${if (input.isRetrievableByParties) "Confirmed" else "Pending"}")
            appendLine()
            appendLine("SIGNATURES (Execute electronically or wet ink):")
            appendLine("Grantor: ________________________________  Date: ____________")
            appendLine("Grantee: ________________________________  Date: ____________")
            appendLine()
            append("NOTICE: Informational template only — review with licensed counsel prior to reliance.")
        }

        val sha = computePermissionHash(id, title, grantor, grantee, input.grantType, term, ts, prevHash)
        val record = WritingPermissionRecord(
            permissionId = id,
            workTitle = title,
            grantorName = grantor,
            granteeName = grantee,
            grantType = input.grantType,
            territory = territory,
            termYears = term,
            feeOrRoyaltySummary = compensation,
            esignCompliant = esignOk,
            statutoryCompliant = statutoryOk,
            complianceNotes = notes,
            documentText = docText,
            issuedAtUtc = ts,
            prevHash = prevHash,
            recordSha256 = sha,
            linkedBaseContract = input.linkedBaseContract.trim(),
            linkedWebsiteDomain = input.linkedWebsiteDomain.trim(),
        )
        val updated = existing + record
        savePermissions(context, updated)
        return record to updated
    }

    /** Formats a saved writing permission record as Markdown with YAML frontmatter for .md workflows. */
    fun formatPermissionMarkdown(record: WritingPermissionRecord): String = buildString {
        appendLine("---")
        appendLine("permission_id: \"${record.permissionId}\"")
        appendLine("grant_type: \"${record.grantType.name}\"")
        appendLine("citation: \"${record.grantType.primaryCitation}\"")
        appendLine("statutory_compliant: ${record.statutoryCompliant}")
        appendLine("esign_compliant: ${record.esignCompliant}")
        appendLine("issued_at_utc: \"${record.issuedAtUtc}\"")
        if (record.linkedBaseContract.isNotBlank()) {
            appendLine("base_mainnet_contract: \"${record.linkedBaseContract}\"")
            appendLine("chain_id: 8453")
        }
        if (record.linkedWebsiteDomain.isNotBlank()) {
            appendLine("authorized_website_domain: \"${record.linkedWebsiteDomain}\"")
        }
        appendLine("sha256: \"${record.recordSha256}\"")
        appendLine("---")
        appendLine()
        appendLine("# ${record.grantType.label}")
        appendLine()
        appendLine("**Permission ID:** `${record.permissionId}`  ")
        appendLine("**Work / Asset:** ${record.workTitle}  ")
        appendLine("**Grantor:** ${record.grantorName}  ")
        appendLine("**Grantee:** ${record.granteeName}  ")
        appendLine("**Territory / Term:** ${record.territory} · ${record.termYears} year(s)  ")
        appendLine("**Consideration:** ${record.feeOrRoyaltySummary}")
        if (record.linkedBaseContract.isNotBlank()) {
            appendLine("**Base 8453 Contract:** `${record.linkedBaseContract}`")
        }
        if (record.linkedWebsiteDomain.isNotBlank()) {
            appendLine("**Website Domain:** `${record.linkedWebsiteDomain}`")
        }
        appendLine()
        appendLine("## Compliance Status")
        appendLine(record.complianceNotes)
        appendLine()
        appendLine("## Full Instrument Text")
        appendLine("```text")
        appendLine(record.documentText)
        appendLine("```")
    }

    fun loadWritingPermissions(context: Context): List<WritingPermissionRecord> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PERMISSIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val type = runCatching { PermissionGrantType.valueOf(o.getString("grantType")) }
                    .getOrDefault(PermissionGrantType.EXCLUSIVE_COPYRIGHT_LICENSE)
                WritingPermissionRecord(
                    permissionId = o.getString("permissionId"),
                    workTitle = o.optString("workTitle", ""),
                    grantorName = o.optString("grantorName", ""),
                    granteeName = o.optString("granteeName", ""),
                    grantType = type,
                    territory = o.optString("territory", "Worldwide"),
                    termYears = o.optInt("termYears", 5),
                    feeOrRoyaltySummary = o.optString("feeOrRoyaltySummary", ""),
                    esignCompliant = o.optBoolean("esignCompliant", false),
                    statutoryCompliant = o.optBoolean("statutoryCompliant", false),
                    complianceNotes = o.optString("complianceNotes", ""),
                    documentText = o.optString("documentText", ""),
                    issuedAtUtc = o.optString("issuedAtUtc", ""),
                    prevHash = o.optString("prevHash", BRIDGE_GENESIS_HASH),
                    recordSha256 = o.optString("recordSha256", ""),
                    linkedBaseContract = o.optString("linkedBaseContract", ""),
                    linkedWebsiteDomain = o.optString("linkedWebsiteDomain", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun savePermissions(context: Context, list: List<WritingPermissionRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("permissionId", r.permissionId)
                    put("workTitle", r.workTitle)
                    put("grantorName", r.grantorName)
                    put("granteeName", r.granteeName)
                    put("grantType", r.grantType.name)
                    put("territory", r.territory)
                    put("termYears", r.termYears)
                    put("feeOrRoyaltySummary", r.feeOrRoyaltySummary)
                    put("esignCompliant", r.esignCompliant)
                    put("statutoryCompliant", r.statutoryCompliant)
                    put("complianceNotes", r.complianceNotes)
                    put("documentText", r.documentText)
                    put("issuedAtUtc", r.issuedAtUtc)
                    put("prevHash", r.prevHash)
                    put("recordSha256", r.recordSha256)
                    put("linkedBaseContract", r.linkedBaseContract)
                    put("linkedWebsiteDomain", r.linkedWebsiteDomain)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PERMISSIONS, arr.toString())
            .apply()
    }

    fun verifyPermissionsChain(context: Context): ChainVerificationSummary {
        val records = loadWritingPermissions(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(0, true, null, BRIDGE_GENESIS_HASH, "No writing permissions yet — genesis state intact.")
        }
        var expectedPrev = BRIDGE_GENESIS_HASH
        for (i in records.indices) {
            val r = records[i]
            if (r.prevHash != expectedPrev) {
                return ChainVerificationSummary(records.size, false, i, r.recordSha256, "Permission chain break at index $i.")
            }
            val computed = computePermissionHash(
                r.permissionId, r.workTitle, r.grantorName, r.granteeName,
                r.grantType, r.termYears, r.issuedAtUtc, r.prevHash,
            )
            if (computed != r.recordSha256) {
                return ChainVerificationSummary(records.size, false, i, r.recordSha256, "Permission SHA-256 mismatch at index $i.")
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.last().recordSha256,
            message = "Verified ${records.size} writing permission record(s) — chain intact.",
        )
    }

    // --- 2. OCC PUBLIC CONNECTION TOOLS ---

    suspend fun probeOccEndpoint(endpoint: OccPublicEndpoint): OccProbeResult =
        withContext(Dispatchers.IO) {
            val started = System.nanoTime()
            val ts = nowIso()
            runCatching {
                val req = Request.Builder()
                    .url(endpoint.url)
                    .get()
                    .header("User-Agent", "AnikaAndroid/${BuildConfig.VERSION_NAME}")
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    val latency = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
                    val code = res.code
                    val detail = if (res.isSuccessful) {
                        "Live HTTPS $code (${res.header("Content-Type") ?: "ok"}) in ${latency} ms"
                    } else {
                        "Server reachable (HTTP $code — automated browser protection or redirect)"
                    }
                    OccProbeResult(endpoint.id, endpoint.name, endpoint.url, code in 200..499, code, latency, detail, ts)
                }
            }.getOrElse { err ->
                val latency = ((System.nanoTime() - started) / 1_000_000L).coerceAtLeast(1L)
                OccProbeResult(
                    endpoint.id, endpoint.name, endpoint.url, false, 0, latency,
                    "Unavailable: ${err.javaClass.simpleName}", ts,
                )
            }
        }

    fun loadOccCheckedIds(context: Context): Set<String> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_OCC_CHECKS, null) ?: return setOf("tprm_planning", "tprm_contract")
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optString(it, null) }.toSet()
        }.getOrDefault(emptySet())
    }

    fun saveOccCheckedIds(context: Context, checkedIds: Set<String>) {
        val arr = JSONArray().apply { checkedIds.forEach { put(it) } }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_OCC_CHECKS, arr.toString())
            .apply()
    }

    // --- 3. GOOGLE PLAY STORE APPLICATIONS BRIDGE ---

    fun defaultPlayBridgeApps(): List<PlayBridgeAppSpec> = listOf(
        PlayBridgeAppSpec(
            appId = "play_anika_core",
            displayTitle = "ANIKA FinOS Core",
            packageName = BuildConfig.APPLICATION_ID,
            versionName = BuildConfig.VERSION_NAME,
            targetSdk = 36,
            category = "Business & Productivity",
            sha256CertFingerprint = PLACEHOLDER_SHA256_FINGERPRINT,
            privacyPolicyUrl = "https://anika-inc.github.io/public-ip-exchange/privacy.html",
            playStoreUrl = "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}",
            zeroProhibitedPermissions = true,
            roleSummary = "Primary hub bridging IP Exchange, FinOS, Permissions, and Partner Payouts.",
        ),
        PlayBridgeAppSpec(
            appId = "play_garcia_sounds",
            displayTitle = "Garcia Sounds Studio",
            packageName = "com.aistudio.garciasounds.audio",
            versionName = "1.0.0",
            targetSdk = 36,
            category = "Music & Audio",
            sha256CertFingerprint = PLACEHOLDER_SHA256_FINGERPRINT,
            privacyPolicyUrl = "https://anika-inc.github.io/public-ip-exchange/privacy.html",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.aistudio.garciasounds.audio",
            zeroProhibitedPermissions = true,
            roleSummary = "Companion audio player & licensing catalog bridged to Anika Inc. royalty splits.",
        ),
        PlayBridgeAppSpec(
            appId = "play_anika_media",
            displayTitle = "Anika Media & Cartoons",
            packageName = "com.aistudio.anikamedia.stream",
            versionName = "1.0.0",
            targetSdk = 36,
            category = "Entertainment",
            sha256CertFingerprint = PLACEHOLDER_SHA256_FINGERPRINT,
            privacyPolicyUrl = "https://anika-inc.github.io/public-ip-exchange/privacy.html",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.aistudio.anikamedia.stream",
            zeroProhibitedPermissions = true,
            roleSummary = "Animated series, music videos & movie streaming companion linked to creator payouts.",
        ),
        PlayBridgeAppSpec(
            appId = "play_anika_contracts",
            displayTitle = "Anika Rights & Contracts",
            packageName = "com.aistudio.anikarights.desk",
            versionName = "1.0.0",
            targetSdk = 36,
            category = "Business",
            sha256CertFingerprint = PLACEHOLDER_SHA256_FINGERPRINT,
            privacyPolicyUrl = "https://anika-inc.github.io/public-ip-exchange/privacy.html",
            playStoreUrl = "https://play.google.com/store/apps/details?id=com.aistudio.anikarights.desk",
            zeroProhibitedPermissions = true,
            roleSummary = "ESIGN writing permissions, UCC/Constitutional filings & party payout records.",
        ),
    )

    fun loadPlayBridgeApps(context: Context): List<PlayBridgeAppSpec> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PLAY_APPS, null) ?: return defaultPlayBridgeApps()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val pkg = o.getString("packageName")
                PlayBridgeAppSpec(
                    appId = o.getString("appId"),
                    displayTitle = o.optString("displayTitle", "Anika Companion"),
                    packageName = pkg,
                    versionName = o.optString("versionName", "1.0.0"),
                    targetSdk = o.optInt("targetSdk", 36),
                    category = o.optString("category", "Business"),
                    sha256CertFingerprint = o.optString("sha256CertFingerprint", PLACEHOLDER_SHA256_FINGERPRINT),
                    privacyPolicyUrl = o.optString("privacyPolicyUrl", ""),
                    playStoreUrl = o.optString("playStoreUrl", "https://play.google.com/store/apps/details?id=$pkg"),
                    zeroProhibitedPermissions = o.optBoolean("zeroProhibitedPermissions", true),
                    roleSummary = o.optString("roleSummary", ""),
                )
            }
            if (parsed.isEmpty()) defaultPlayBridgeApps() else parsed
        }.getOrDefault(defaultPlayBridgeApps())
    }

    fun registerPlayBridgeApp(
        context: Context,
        displayTitle: String,
        packageName: String,
        category: String,
        roleSummary: String,
        sha256Fingerprint: String,
    ): Pair<PlayBridgeAppSpec, List<PlayBridgeAppSpec>> {
        val current = loadPlayBridgeApps(context)
        val cleanPkg = packageName.trim().lowercase(Locale.US)
            .ifBlank { "com.aistudio.anikabridge.app${current.size + 1}" }
        val app = PlayBridgeAppSpec(
            appId = "play_${UUID.randomUUID().toString().take(8)}",
            displayTitle = displayTitle.trim().ifBlank { "Anika Bridge App" }.take(30),
            packageName = cleanPkg,
            versionName = "1.0.0",
            targetSdk = 36,
            category = category.trim().ifBlank { "Business" },
            sha256CertFingerprint = sha256Fingerprint.trim().ifBlank { PLACEHOLDER_SHA256_FINGERPRINT },
            privacyPolicyUrl = "https://anika-inc.github.io/public-ip-exchange/privacy.html",
            playStoreUrl = "https://play.google.com/store/apps/details?id=$cleanPkg",
            zeroProhibitedPermissions = true,
            roleSummary = roleSummary.trim().ifBlank { "Bridged Google Play companion app for Anika Inc." },
        )
        val updated = current + app
        val arr = JSONArray()
        updated.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("appId", a.appId)
                    put("displayTitle", a.displayTitle)
                    put("packageName", a.packageName)
                    put("versionName", a.versionName)
                    put("targetSdk", a.targetSdk)
                    put("category", a.category)
                    put("sha256CertFingerprint", a.sha256CertFingerprint)
                    put("privacyPolicyUrl", a.privacyPolicyUrl)
                    put("playStoreUrl", a.playStoreUrl)
                    put("zeroProhibitedPermissions", a.zeroProhibitedPermissions)
                    put("roleSummary", a.roleSummary)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PLAY_APPS, arr.toString())
            .apply()
        return app to updated
    }

    fun validatePlayBridgeApp(app: PlayBridgeAppSpec): PlayBridgeValidation {
        val titleOk = app.displayTitle.isNotBlank() && app.displayTitle.length <= 30
        val sdkOk = app.targetSdk >= 36
        val pkgOk = Regex("^[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+$").matches(app.packageName)
        val privacyOk = app.privacyPolicyUrl.startsWith("https://")
        val permsOk = app.zeroProhibitedPermissions
        val checks = listOf(titleOk, sdkOk, pkgOk, privacyOk, permsOk)
        val score = ((checks.count { it }.toDouble() / checks.size) * 100).toInt()
        return PlayBridgeValidation(titleOk, sdkOk, pkgOk, privacyOk, permsOk, score)
    }

    /**
     * Generates a valid Android App Links Digital Asset Links JSON array (`assetlinks.json`)
     * to be hosted at `https://<domain>/.well-known/assetlinks.json`.
     */
    fun generateAssetLinksJson(apps: List<PlayBridgeAppSpec>): String {
        val arr = JSONArray()
        apps.forEach { app ->
            arr.put(
                JSONObject().apply {
                    put("relation", JSONArray().put("delegate_permission/common.handle_all_urls"))
                    put(
                        "target",
                        JSONObject().apply {
                            put("namespace", "android_app")
                            put("package_name", app.packageName)
                            put("sha256_cert_fingerprints", JSONArray().put(app.sha256CertFingerprint))
                        },
                    )
                },
            )
        }
        return arr.toString(2)
    }

    // --- 4. PAYMENT AGREEMENTS & MULTI-PARTY PAYOUT CONTRACTS ---

    fun defaultPayoutParties(): List<PayoutPartyLine> = listOf(
        PayoutPartyLine("Google Play Commerce", "Platform Service Fee (15% Small-Biz Tier)", 1500, "Google Play Settlement", "N/A (Platform)"),
        PayoutPartyLine("Lead Creator / Rights Holder", "Author / Artist / Inventor Royalty", 3500, "ACH / Direct Deposit", "IRS W-9 / 1099-NEC"),
        PayoutPartyLine("Production & Engineering Team", "Studio, Audio & Android Delivery", 2000, "ACH / Direct Deposit", "IRS W-9 / 1099-NEC"),
        PayoutPartyLine("Anika Incorporated Treasury", "Publisher & Platform Operator", 1500, "Corporate Treasury", "Corp. Form 1120"),
        PayoutPartyLine("Federal/State Tax Reserve", "Withholding Escrow Allocation", 1000, "Dedicated Tax Reserve", "EFTPS / Quarterly"),
        PayoutPartyLine("Dispute & Refund Reserve", "Chargeback & Clearing Cushion", 500, "Escrow Reserve Account", "Reconciled Monthly"),
    )

    fun computeContractHash(
        contractId: String,
        contractTitle: String,
        grossAmountUsd: Double,
        totalBps: Int,
        linkedPermissionId: String,
        linkedPlayPackage: String,
        createdAtUtc: String,
        prevHash: String,
    ): String = sha256Hex(
        "$contractId|$contractTitle|$grossAmountUsd|$totalBps|$linkedPermissionId|$linkedPlayPackage|$createdAtUtc|$prevHash",
    )

    fun createPaymentPayoutContract(
        context: Context,
        contractTitle: String,
        grossAmountUsd: Double,
        parties: List<PayoutPartyLine>,
        linkedPermissionId: String,
        linkedPlayPackage: String,
    ): Pair<PaymentPayoutContract, List<PaymentPayoutContract>> {
        val existing = loadPaymentContracts(context)
        val prevHash = existing.lastOrNull()?.contractSha256 ?: BRIDGE_GENESIS_HASH
        val id = "PAY-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val safeTitle = contractTitle.trim().ifBlank { "Anika Inc. Multi-Party Payout Agreement" }
        val safeGross = grossAmountUsd.coerceAtLeast(0.0)
        val totalBps = parties.sumOf { it.shareBps.coerceAtLeast(0) }
        val balanced = totalBps == 10_000
        val ts = nowIso()

        val computed = parties.map { p ->
            val bps = p.shareBps.coerceAtLeast(0)
            ComputedPartyPayout(
                partyName = p.partyName,
                role = p.role,
                shareBps = bps,
                sharePct = bps / 100.0,
                payoutUsd = (safeGross * bps) / 10_000.0,
                paymentRail = p.paymentRail,
                taxFormHint = p.taxFormHint,
            )
        }

        val text = buildString {
            appendLine("MULTI-PARTY PAYMENT AGREEMENT & PAYOUT CONTRACT")
            appendLine("Contract ID: $id | Created UTC: $ts")
            appendLine("Linked Writing Permission: ${linkedPermissionId.ifBlank { "NONE" }}")
            appendLine("Bridged Google Play App: ${linkedPlayPackage.ifBlank { BuildConfig.APPLICATION_ID }}")
            appendLine("Governing Framework: 17 U.S.C. § 204(a) · ESIGN 15 U.S.C. § 7001 · UCC §§ 9-406, 9-408")
            appendLine("------------------------------------------------------------")
            appendLine("Title: $safeTitle")
            appendLine(String.format(Locale.US, "Gross Distributable Pool: $%,.2f USD", safeGross))
            appendLine(String.format(Locale.US, "Total Allocation Check: %d / 10000 bps (%s)", totalBps, if (balanced) "BALANCED 100.00%" else "UNBALANCED — ADJUST BEFORE SIGNING"))
            appendLine()
            appendLine("ITEMIZED PAYOUT SCHEDULE:")
            computed.forEachIndexed { idx, line ->
                appendLine(
                    String.format(
                        Locale.US,
                        "%d. %s — %s | %.2f%% (%d bps) = $%,.2f | Rail: %s | Tax: %s",
                        idx + 1, line.partyName, line.role, line.sharePct, line.shareBps, line.payoutUsd, line.paymentRail, line.taxFormHint,
                    ),
                )
            }
            appendLine()
            appendLine("AUDIT & EXECUTION TERMS:")
            appendLine("1. Distributions occur net of verified store refunds, taxes, and chargebacks.")
            appendLine("2. Each payee agrees to submit required tax documentation (W-9/W-8BEN) prior to payout.")
            appendLine("3. Electronic signatures satisfy writing requirements under 15 U.S.C. § 7001.")
            appendLine()
            appendLine("SIGNATURE BLOCKS:")
            computed.forEach { line ->
                appendLine("${line.partyName}: _______________________  Date: __________")
            }
            appendLine()
            append("NOTICE: Template draft only — review with licensed legal & tax advisors prior to execution.")
        }

        val sha = computeContractHash(
            id, safeTitle, safeGross, totalBps, linkedPermissionId, linkedPlayPackage, ts, prevHash,
        )
        val contract = PaymentPayoutContract(
            contractId = id,
            contractTitle = safeTitle,
            grossAmountUsd = safeGross,
            linkedPermissionId = linkedPermissionId,
            linkedPlayPackage = linkedPlayPackage,
            totalBps = totalBps,
            isBalanced = balanced,
            payouts = computed,
            contractText = text,
            createdAtUtc = ts,
            prevHash = prevHash,
            contractSha256 = sha,
        )
        val updated = existing + contract
        saveContracts(context, updated)
        return contract to updated
    }

    fun loadPaymentContracts(context: Context): List<PaymentPayoutContract> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CONTRACTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val pArr = o.optJSONArray("payouts") ?: JSONArray()
                val payouts = (0 until pArr.length()).mapNotNull { pi ->
                    val po = pArr.optJSONObject(pi) ?: return@mapNotNull null
                    ComputedPartyPayout(
                        partyName = po.optString("partyName", ""),
                        role = po.optString("role", ""),
                        shareBps = po.optInt("shareBps", 0),
                        sharePct = po.optDouble("sharePct", 0.0),
                        payoutUsd = po.optDouble("payoutUsd", 0.0),
                        paymentRail = po.optString("paymentRail", ""),
                        taxFormHint = po.optString("taxFormHint", ""),
                    )
                }
                PaymentPayoutContract(
                    contractId = o.getString("contractId"),
                    contractTitle = o.optString("contractTitle", ""),
                    grossAmountUsd = o.optDouble("grossAmountUsd", 0.0),
                    linkedPermissionId = o.optString("linkedPermissionId", ""),
                    linkedPlayPackage = o.optString("linkedPlayPackage", ""),
                    totalBps = o.optInt("totalBps", 0),
                    isBalanced = o.optBoolean("isBalanced", false),
                    payouts = payouts,
                    contractText = o.optString("contractText", ""),
                    createdAtUtc = o.optString("createdAtUtc", ""),
                    prevHash = o.optString("prevHash", BRIDGE_GENESIS_HASH),
                    contractSha256 = o.optString("contractSha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun saveContracts(context: Context, list: List<PaymentPayoutContract>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("contractId", c.contractId)
                    put("contractTitle", c.contractTitle)
                    put("grossAmountUsd", c.grossAmountUsd)
                    put("linkedPermissionId", c.linkedPermissionId)
                    put("linkedPlayPackage", c.linkedPlayPackage)
                    put("totalBps", c.totalBps)
                    put("isBalanced", c.isBalanced)
                    put(
                        "payouts",
                        JSONArray().apply {
                            c.payouts.forEach { p ->
                                put(
                                    JSONObject().apply {
                                        put("partyName", p.partyName)
                                        put("role", p.role)
                                        put("shareBps", p.shareBps)
                                        put("sharePct", p.sharePct)
                                        put("payoutUsd", p.payoutUsd)
                                        put("paymentRail", p.paymentRail)
                                        put("taxFormHint", p.taxFormHint)
                                    },
                                )
                            }
                        },
                    )
                    put("contractText", c.contractText)
                    put("createdAtUtc", c.createdAtUtc)
                    put("prevHash", c.prevHash)
                    put("contractSha256", c.contractSha256)
                },
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONTRACTS, arr.toString())
            .apply()
    }

    fun verifyContractsChain(context: Context): ChainVerificationSummary {
        val records = loadPaymentContracts(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(0, true, null, BRIDGE_GENESIS_HASH, "No payment contracts yet — genesis state intact.")
        }
        var expectedPrev = BRIDGE_GENESIS_HASH
        for (i in records.indices) {
            val c = records[i]
            if (c.prevHash != expectedPrev) {
                return ChainVerificationSummary(records.size, false, i, c.contractSha256, "Contract chain break at index $i.")
            }
            val computed = computeContractHash(
                c.contractId, c.contractTitle, c.grossAmountUsd, c.totalBps,
                c.linkedPermissionId, c.linkedPlayPackage, c.createdAtUtc, c.prevHash,
            )
            if (computed != c.contractSha256) {
                return ChainVerificationSummary(records.size, false, i, c.contractSha256, "Contract SHA-256 mismatch at index $i.")
            }
            expectedPrev = c.contractSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.last().contractSha256,
            message = "Verified ${records.size} payment agreement contract(s) — chain intact.",
        )
    }
}
