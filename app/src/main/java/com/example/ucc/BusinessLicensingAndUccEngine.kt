package com.example.ucc

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val BIZ_LIC_PREFS = "anika_business_licensing_ucc"
private const val KEY_BIZ_CONTROLS = "biz_lic_controls_json"
private const val KEY_BIZ_LICENSES = "biz_lic_agreements_json"

enum class BizLicenseControlStatus(val label: String) {
    PENDING("PENDING"),
    PASS("PASS"),
    DEFICIENT("DEFICIENT"),
}

data class BizLicenseControl(
    val id: String,
    val title: String,
    val authority: String,
    val requirement: String,
    val status: BizLicenseControlStatus,
    val updatedAtUtc: String,
)

enum class CommercialLicenseGrantType(val label: String) {
    NON_EXCLUSIVE("Non-Exclusive"),
    EXCLUSIVE("Exclusive"),
    SOLE("Sole (Licensor + Licensee)"),
}

data class CommercialLicenseDraftInput(
    val licensorName: String,
    val licenseeName: String,
    val ipOrBusinessAsset: String,
    val grantType: CommercialLicenseGrantType,
    val territory: String,
    val termMonths: Int,
    val upfrontFeeUsd: Double,
    val royaltyRatePct: Double,
    val governingState: String,
    val includeUcc9321OrdinaryCourse: Boolean,
    val includeUcc9408CarveOut: Boolean,
    val includeUcc2316WarrantyNotice: Boolean,
    val includeBankruptcy365n: Boolean,
)

data class CommercialLicenseAgreement(
    val id: String,
    val title: String,
    val grantType: CommercialLicenseGrantType,
    val royaltyRatePct: Double,
    val upfrontFeeUsd: Double,
    val termMonths: Int,
    val createdAtUtc: String,
    val agreementText: String,
    val sha256: String,
)

data class ConstitutionalBizLicenseInput(
    val businessName: String,
    val stateOrMunicipality: String,
    val treatsInStateAndOutOfStateEqually: Boolean,
    val providesNoticeAndHearingOnRevocation: Boolean,
    val involvesProtectedSpeechOrMedia: Boolean,
    val imposesPriorRestraintOrDiscretionaryVeto: Boolean,
    val federalPreemptionApplies: Boolean,
    val rationalHealthSafetyWelfarePurpose: Boolean,
)

data class ConstitutionalBizLicenseReview(
    val businessName: String,
    val verdict: String, // COMPLIANT, REVIEW_RECOMMENDED, CONSTITUTIONAL_FLAG
    val findings: List<String>,
    val citations: List<String>,
    val sha256: String,
)

data class OfficialBizLicensingLink(
    val title: String,
    val subtitle: String,
    val url: String,
)

object BusinessLicensingAndUccEngine {

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    val constitutionalPrinciples: List<ConstitutionalPrincipleCard> = listOf(
        ConstitutionalPrincipleCard(
            amendmentOrStatute = "10th Amendment · State Police Power",
            leadingAuthority = "Nebbia v. New York, 291 U.S. 502 (1934); Dent v. West Virginia, 129 U.S. 114 (1889)",
            dmvAndCommercialRule = "States and municipalities may require business and occupational licenses rationally related to public health, safety, and welfare.",
        ),
        ConstitutionalPrincipleCard(
            amendmentOrStatute = "14th Amendment · Due Process & Equal Protection",
            leadingAuthority = "Schware v. Board of Bar Examiners, 353 U.S. 232 (1957)",
            dmvAndCommercialRule = "License denials, qualifications, and revocations must be non-arbitrary and afford timely notice and opportunity to be heard.",
        ),
        ConstitutionalPrincipleCard(
            amendmentOrStatute = "Dormant Commerce Clause · Art. I, § 8, cl. 3",
            leadingAuthority = "Pike v. Bruce Church, Inc., 397 U.S. 137 (1970)",
            dmvAndCommercialRule = "State business licensing cannot discriminate against out-of-state commerce or impose burdens clearly excessive in relation to local benefits.",
        ),
        ConstitutionalPrincipleCard(
            amendmentOrStatute = "1st Amendment · Expressive Licensing",
            leadingAuthority = "Thomas v. Collins, 323 U.S. 516 (1945); Lovell v. City of Griffin, 303 U.S. 444 (1938)",
            dmvAndCommercialRule = "General business taxes/neutral regulations apply broadly, but prior restraints or unfettered official discretion over speech/media require strict scrutiny.",
        ),
        ConstitutionalPrincipleCard(
            amendmentOrStatute = "UCC §§ 9-321, 9-408 & 11 U.S.C. § 365(n)",
            leadingAuthority = "Uniform Commercial Code Art. 9 & Bankruptcy Code",
            dmvAndCommercialRule = "Protects licensees in ordinary course from licensor's secured creditors (§ 9-321), overrides anti-assignment bars for financing (§ 9-408), and protects IP rights in bankruptcy (§ 365(n)).",
        ),
    )

    val officialLinks: List<OfficialBizLicensingLink> = listOf(
        OfficialBizLicensingLink("SBA — Apply for Licenses & Permits", "Federal and state business licensing guide by industry & jurisdiction", "https://www.sba.gov/business-guide/launch-your-business/apply-licenses-permits"),
        OfficialBizLicensingLink("IRS — Apply for an EIN (Free Official)", "Official federal Employer Identification Number portal", "https://www.irs.gov/businesses/small-businesses-self-employed/get-an-employer-identification-number"),
        OfficialBizLicensingLink("UCC § 9-321 — Licensee in Ordinary Course", "Protects non-exclusive licensees from licensor's prior security interests", "https://www.law.cornell.edu/ucc/9/9-321"),
        OfficialBizLicensingLink("UCC § 9-408 — Anti-Assignment Overrides", "Financing rules for general intangibles & IP license agreements", "https://www.law.cornell.edu/ucc/9/9-408"),
        OfficialBizLicensingLink("11 U.S.C. § 365(n) — IP Licensee Bankruptcy", "Allows licensee to retain IP rights if licensor enters bankruptcy", "https://www.law.cornell.edu/uscode/text/11/365"),
    )

    fun defaultControls(): List<BizLicenseControl> {
        val now = nowIso()
        return listOf(
            BizLicenseControl("bl_sos_entity", "State SOS Entity & Registered Agent", "State Corp. Code", "Active LLC/Corp articles filed with designated registered agent.", BizLicenseControlStatus.PENDING, now),
            BizLicenseControl("bl_irs_ein", "Federal EIN Verification", "IRS / IRC § 6109", "IRS CP 575 / 147C letter confirming federal Employer Identification Number.", BizLicenseControlStatus.PENDING, now),
            BizLicenseControl("bl_state_tax", "State Dept. of Revenue Tax Account", "State Tax Code", "Business & Occupation, excise, or state income tax account registered.", BizLicenseControlStatus.PENDING, now),
            BizLicenseControl("bl_city_license", "Municipal / Local Business License", "Local Ordinance", "City/county general business license current for operating address.", BizLicenseControlStatus.PENDING, now),
            BizLicenseControl("bl_industry_permit", "Regulated Industry / Professional Permit", "10th Amend. Police Power", "Sector-specific permits (e.g., finance, food, construction, audio/broadcast).", BizLicenseControlStatus.PENDING, now),
            BizLicenseControl("bl_sales_nexus", "Sales Tax / Economic Nexus Audit", "South Dakota v. Wayfair (2018)", "Track interstate sales thresholds and register where nexus attaches.", BizLicenseControlStatus.PENDING, now),
            BizLicenseControl("bl_ip_license_ucc", "IP / Commercial License UCC Audit", "UCC §§ 9-321, 9-408, 2-316", "Review anti-assignment clauses, warranty disclaimers & § 365(n) terms.", BizLicenseControlStatus.PASS, now),
            BizLicenseControl("bl_good_standing", "Annual Report & Good Standing", "State SOS Compliance", "Verify timely annual reports and current Certificate of Good Standing.", BizLicenseControlStatus.PASS, now),
        )
    }

    fun loadControls(context: Context): List<BizLicenseControl> {
        val raw = context.getSharedPreferences(BIZ_LIC_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_BIZ_CONTROLS, null) ?: return defaultControls()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val status = runCatching { BizLicenseControlStatus.valueOf(obj.getString("status")) }
                    .getOrDefault(BizLicenseControlStatus.PENDING)
                BizLicenseControl(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    authority = obj.optString("authority", "Business Law"),
                    requirement = obj.optString("requirement", ""),
                    status = status,
                    updatedAtUtc = obj.optString("updatedAtUtc", nowIso()),
                )
            }
            if (parsed.isEmpty()) defaultControls() else parsed
        }.getOrDefault(defaultControls())
    }

    fun cycleControlStatus(context: Context, controlId: String): List<BizLicenseControl> {
        val updated = loadControls(context).map { c ->
            if (c.id == controlId) {
                val next = when (c.status) {
                    BizLicenseControlStatus.PENDING -> BizLicenseControlStatus.PASS
                    BizLicenseControlStatus.PASS -> BizLicenseControlStatus.DEFICIENT
                    BizLicenseControlStatus.DEFICIENT -> BizLicenseControlStatus.PENDING
                }
                c.copy(status = next, updatedAtUtc = nowIso())
            } else {
                c
            }
        }
        val arr = JSONArray()
        updated.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("title", c.title)
                    put("authority", c.authority)
                    put("requirement", c.requirement)
                    put("status", c.status.name)
                    put("updatedAtUtc", c.updatedAtUtc)
                },
            )
        }
        context.getSharedPreferences(BIZ_LIC_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BIZ_CONTROLS, arr.toString())
            .apply()
        return updated
    }

    fun buildLicenseAgreement(input: CommercialLicenseDraftInput): CommercialLicenseAgreement {
        val licensor = input.licensorName.trim().ifEmpty { "Anika Inc." }
        val licensee = input.licenseeName.trim().ifEmpty { "Licensee Entity" }
        val asset = input.ipOrBusinessAsset.trim().ifEmpty { "Licensed IP / Business System" }
        val territory = input.territory.trim().ifEmpty { "United States" }
        val state = input.governingState.trim().ifEmpty { "Washington" }
        val term = input.termMonths.coerceIn(1, 240)
        val upfront = input.upfrontFeeUsd.coerceAtLeast(0.0)
        val royalty = input.royaltyRatePct.coerceIn(0.0, 90.0)
        val id = "LIC-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()

        val text = buildString {
            appendLine("=== COMMERCIAL & IP LICENSE TERM SHEET (DRAFT) ===")
            appendLine("Agreement ID: $id | Created UTC: $ts")
            appendLine("Licensor: $licensor")
            appendLine("Licensee: $licensee")
            appendLine("Licensed Asset: $asset")
            appendLine("Grant Type: ${input.grantType.label} | Territory: $territory | Term: $term months")
            appendLine("Consideration: Upfront ${String.format(Locale.US, "$%,.2f", upfront)} + ${String.format(Locale.US, "%.2f%%", royalty)} net royalty")
            appendLine("Governing Law: State of $state (and applicable federal IP/Constitutional law)")
            appendLine()
            appendLine("STATUTORY & COMMERCIAL CLAUSES:")
            if (input.includeUcc9321OrdinaryCourse) {
                appendLine("- UCC § 9-321 Ordinary-Course Protection: Non-exclusive rights taken in good faith in the ordinary course of business take free of security interests created by Licensor.")
            }
            if (input.includeUcc9408CarveOut) {
                appendLine("- UCC § 9-408 Financing Notice: Nothing restricts attachment of a lender's security interest in payment intangibles/royalty proceeds as permitted by law, without transferring operational control without consent.")
            }
            if (input.includeUcc2316WarrantyNotice) {
                appendLine("- UCC § 2-316 Warranty Disclaimer (where goods/hybrid apply): EXCEPT AS EXPRESSLY STATED, LICENSED MATERIALS ARE PROVIDED 'AS IS' WITHOUT IMPLIED WARRANTIES OF MERCHANTABILITY OR FITNESS FOR A PARTICULAR PURPOSE.")
            }
            if (input.includeBankruptcy365n) {
                appendLine("- Bankruptcy Protection (11 U.S.C. § 365(n)): Parties affirm this grant licenses 'intellectual property' protected under § 365(n), preserving Licensee's right to retain licensed rights upon Licensor rejection in bankruptcy.")
            }
            appendLine()
            appendLine("COMPLIANCE NOTE: This agreement does not replace required state/municipal business licenses, tax registrations, or regulated-industry permits. Review final terms with licensed counsel.")
        }

        return CommercialLicenseAgreement(
            id = id,
            title = "$asset (${input.grantType.label})",
            grantType = input.grantType,
            royaltyRatePct = royalty,
            upfrontFeeUsd = upfront,
            termMonths = term,
            createdAtUtc = ts,
            agreementText = text,
            sha256 = sha256Hex(text),
        )
    }

    fun loadSavedLicenses(context: Context): List<CommercialLicenseAgreement> {
        val raw = context.getSharedPreferences(BIZ_LIC_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_BIZ_LICENSES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val grant = runCatching { CommercialLicenseGrantType.valueOf(obj.getString("grantType")) }
                    .getOrDefault(CommercialLicenseGrantType.NON_EXCLUSIVE)
                CommercialLicenseAgreement(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    grantType = grant,
                    royaltyRatePct = obj.optDouble("royaltyRatePct", 0.0),
                    upfrontFeeUsd = obj.optDouble("upfrontFeeUsd", 0.0),
                    termMonths = obj.optInt("termMonths", 12),
                    createdAtUtc = obj.optString("createdAtUtc", nowIso()),
                    agreementText = obj.optString("agreementText", ""),
                    sha256 = obj.optString("sha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveLicenseAgreement(
        context: Context,
        agreement: CommercialLicenseAgreement,
    ): List<CommercialLicenseAgreement> {
        val updated = listOf(agreement) + loadSavedLicenses(context).take(29)
        val arr = JSONArray()
        updated.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("grantType", a.grantType.name)
                    put("royaltyRatePct", a.royaltyRatePct)
                    put("upfrontFeeUsd", a.upfrontFeeUsd)
                    put("termMonths", a.termMonths)
                    put("createdAtUtc", a.createdAtUtc)
                    put("agreementText", a.agreementText)
                    put("sha256", a.sha256)
                },
            )
        }
        context.getSharedPreferences(BIZ_LIC_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BIZ_LICENSES, arr.toString())
            .apply()
        return updated
    }

    fun evaluateConstitutionalBizLicense(input: ConstitutionalBizLicenseInput): ConstitutionalBizLicenseReview {
        val findings = mutableListOf<String>()
        val citations = mutableListOf<String>()
        var flags = 0

        if (!input.treatsInStateAndOutOfStateEqually) {
            flags++
            findings.add("Dormant Commerce Clause risk: Licensing rule favors in-state businesses over out-of-state competitors.")
            citations.add("U.S. Const. art. I, § 8, cl. 3; Pike v. Bruce Church, Inc., 397 U.S. 137 (1970)")
        }
        if (!input.providesNoticeAndHearingOnRevocation) {
            flags++
            findings.add("14th Amendment Due Process risk: Denial/revocation lacks fair notice and hearing opportunity.")
            citations.add("U.S. Const. amend. XIV; Schware v. Board of Bar Examiners, 353 U.S. 232 (1957)")
        }
        if (input.involvesProtectedSpeechOrMedia && input.imposesPriorRestraintOrDiscretionaryVeto) {
            flags++
            findings.add("1st Amendment prior-restraint risk: Expressive/media business faces discretionary official veto before operating.")
            citations.add("U.S. Const. amend. I; Thomas v. Collins, 323 U.S. 516 (1945)")
        }
        if (input.federalPreemptionApplies) {
            findings.add("Supremacy Clause note: Verify federal statutory licensing (e.g., banking, FCC, interstate carriers) preempts conflicting local conditions.")
            citations.add("U.S. Const. art. VI, cl. 2")
        }
        if (!input.rationalHealthSafetyWelfarePurpose) {
            findings.add("10th Amendment police-power note: Restriction lacks stated rational relation to health, safety, or welfare.")
            citations.add("Nebbia v. New York, 291 U.S. 502 (1934)")
        }

        val verdict = when {
            flags > 0 -> "CONSTITUTIONAL_FLAG"
            findings.isNotEmpty() -> "REVIEW_RECOMMENDED"
            else -> "COMPLIANT"
        }
        if (findings.isEmpty()) {
            findings.add("Neutral business-licensing regulation satisfies checked 1st/10th/14th Amendment and Commerce Clause baselines.")
            citations.add("Dent v. West Virginia, 129 U.S. 114 (1889); Nebbia v. New York, 291 U.S. 502 (1934)")
        }
        val cleanName = input.businessName.trim().ifEmpty { "Business Applicant" }
        val canonical = "$cleanName|${input.stateOrMunicipality}|$verdict|${findings.joinToString(";")}"
        return ConstitutionalBizLicenseReview(
            businessName = cleanName,
            verdict = verdict,
            findings = findings,
            citations = citations.distinct(),
            sha256 = sha256Hex(canonical),
        )
    }
}
