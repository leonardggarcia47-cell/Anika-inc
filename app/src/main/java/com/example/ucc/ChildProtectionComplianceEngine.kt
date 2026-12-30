package com.example.ucc

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class ChildProtectionTab(val label: String, val tag: String) {
    FUNDING_AUDIT("Funding Audit", "cp_tab_funding"),
    REGULATION_CHECK("Regulation Check", "cp_tab_controls"),
    PENALTIES_REMEDIES("Penalties", "cp_tab_penalties"),
    REPORT_CHANNELS("Report Channels", "cp_tab_report"),
}

enum class FederalAwardFilter(val label: String, val codes: List<String>) {
    CONTRACTS_AND_GRANTS("Contracts & Grants", listOf("A", "B", "C", "D", "02", "03", "04", "05")),
    CONTRACTS_ONLY("Contracts", listOf("A", "B", "C", "D")),
    GRANTS_ONLY("Grants", listOf("02", "03", "04", "05")),
}

enum class ChildControlStatus(val label: String) {
    PENDING("Pending"),
    COMPLIANT("Compliant"),
    VIOLATION_FLAG("Flagged"),
    NOT_APPLICABLE("N/A"),
}

enum class ChildLaborPenaltyTier(
    val label: String,
    val tag: String,
    val perViolationUsd: Double,
    val citation: String,
) {
    STANDARD(
        label = "Standard Violation",
        tag = "cp_tier_standard",
        perViolationUsd = 16_035.0,
        citation = "29 U.S.C. § 216(e)(1)(A)(i); 29 CFR § 579.1(a)(1)(i)(A) (2025/2026)",
    ),
    SERIOUS_INJURY_OR_DEATH(
        label = "Serious Injury / Death",
        tag = "cp_tier_serious",
        perViolationUsd = 72_876.0,
        citation = "29 U.S.C. § 216(e)(1)(A)(ii); 29 CFR § 579.1(a)(1)(i)(B) (2025/2026)",
    ),
    WILLFUL_OR_REPEATED_INJURY(
        label = "Willful / Repeated (Injury/Death)",
        tag = "cp_tier_willful",
        perViolationUsd = 145_752.0,
        citation = "29 U.S.C. § 216(e)(1)(A)(ii) doubled cap; 29 CFR § 579.1 (2025/2026)",
    ),
}

data class FederalAwardRecord(
    val awardId: String,
    val recipientName: String,
    val awardAmountUsd: Double,
    val awardType: String,
    val awardingAgency: String,
    val startDate: String,
    val triggersFar5222250PlanThreshold: Boolean,
    val isGrantAward: Boolean,
)

data class FederalAwardSearchResult(
    val success: Boolean,
    val httpStatusCode: Int,
    val query: String,
    val checkedAtUtc: String,
    val awards: List<FederalAwardRecord> = emptyList(),
    val totalAwardAmountUsd: Double = 0.0,
    val summary: String,
    val errorMessage: String? = null,
)

data class ChildProtectionControl(
    val id: String,
    val code: String,
    val title: String,
    val citation: String,
    val requirement: String,
    val federalConsequence: String,
)

data class ChildControlEvaluation(
    val status: ChildControlStatus = ChildControlStatus.PENDING,
    val evidenceNote: String = "",
)

data class ChildLaborPenaltyEstimate(
    val tier: ChildLaborPenaltyTier,
    val violationCount: Int,
    val perViolationCapUsd: Double,
    val estimatedMaxTotalUsd: Double,
    val federalFundingAtRiskUsd: Double,
    val remediesTriggered: List<String>,
    val disclaimer: String,
)

data class ReportingChannelEntry(
    val id: String,
    val name: String,
    val category: String,
    val phoneDisplay: String? = null,
    val phoneDial: String? = null,
    val description: String,
    val portalUrl: String,
)

object ChildProtectionComplianceEngine {

    const val FAR_COMPLIANCE_PLAN_THRESHOLD_USD = 700_000.0
    const val USASPENDING_AWARD_SEARCH_URL = "https://api.usaspending.gov/api/v2/search/spending_by_award/"

    const val DISCLAIMER =
        "INDEPENDENT FEDERAL FUNDING & ANTI-TRAFFICKING COMPLIANCE MONITOR — Private apps cannot cancel federal contracts, revoke incentives, or impose penalties directly. This tool screens live USAspending.gov public awards against FAR 52.222-50, TVPA, FLSA, Tariff Act § 307, and TVPRA rules, calculates statutory penalty maximums, and builds SHA-256 referral drafts for official enforcement agencies."

    val complianceControls: List<ChildProtectionControl> = listOf(
        ChildProtectionControl(
            id = "cp_far_zero_tol",
            code = "FAR-50",
            title = "Zero-Tolerance Anti-Trafficking Policy",
            citation = "FAR 52.222-50 (48 CFR § 52.222-50)",
            requirement = "Zero tolerance for severe forms of trafficking, forced labor, commercial sex acts, document confiscation, fraudulent recruitment, or recruitment fees by contractors, subcontractors, or agents.",
            federalConsequence = "Removal of personnel, subcontractor termination, payment suspension, default termination, or SDO suspension/debarment.",
        ),
        ChildProtectionControl(
            id = "cp_far_plan",
            code = "FAR-56",
            title = "Compliance Plan & Annual Certification",
            citation = "FAR 52.222-50(h) & FAR 52.222-56",
            requirement = "Required for non-COTS foreign-performed contracts/services exceeding \$700,000: employee awareness, non-retaliatory reporting hotline, recruitment/wage plan, and annual pre-/post-award certification.",
            federalConsequence = "Ineligibility for award, contract breach, and potential False Claims Act exposure for false certifications.",
        ),
        ChildProtectionControl(
            id = "cp_tvpa_grant",
            code = "TVPA-7104",
            title = "Federal Grant & Cooperative Agreement Bar",
            citation = "22 U.S.C. § 7104(g) (TVPA)",
            requirement = "All federal grants, contracts, and cooperative agreements must authorize unilateral termination without penalty if recipient or subrecipient engages in trafficking or forced labor.",
            federalConsequence = "Unilateral termination of federal grant/cooperative agreement and withholding of funds.",
        ),
        ChildProtectionControl(
            id = "cp_flsa_child",
            code = "FLSA-212",
            title = "Oppressive Child Labor Prohibition",
            citation = "29 U.S.C. § 212 & § 203(l)",
            requirement = "Prohibits interstate shipment of goods produced using oppressive child labor (under 16 in most non-ag roles, or hazardous work under 18) within 30 days prior to removal.",
            federalConsequence = "DOL WHD 'hot goods' injunctions and FLSA CMPs up to \$16,035 (standard) or \$145,752 (willful injury/death).",
        ),
        ChildProtectionControl(
            id = "cp_tariff_307",
            code = "CBP-307",
            title = "Import Ban — Forced / Indentured Child Labor",
            citation = "19 U.S.C. § 1307 (Tariff Act § 307)",
            requirement = "Prohibits importing merchandise mined, produced, or manufactured wholly or in part by forced or indentured child labor.",
            federalConsequence = "CBP Withhold Release Orders (WROs), port detention, exclusion, or seizure.",
        ),
        ChildProtectionControl(
            id = "cp_1589",
            code = "USC-1589",
            title = "Forced Labor Criminal Prohibition",
            citation = "18 U.S.C. § 1589 (TVPRA)",
            requirement = "Prohibits obtaining labor/services by force, threats, restraint, serious harm, or abuse of legal process.",
            federalConsequence = "DOJ criminal prosecution, restitution, and forfeiture.",
        ),
        ChildProtectionControl(
            id = "cp_1591",
            code = "USC-1591",
            title = "Child Sex Trafficking Prohibition",
            citation = "18 U.S.C. § 1591 (TVPRA)",
            requirement = "Strict federal criminal prohibition on recruiting, harboring, transporting, advertising, or benefiting from commercial sex involving any minor under 18.",
            federalConsequence = "Mandatory federal criminal referral to FBI / HSI / NCMEC.",
        ),
        ChildProtectionControl(
            id = "cp_1595",
            code = "USC-1595",
            title = "Financial-Benefit Civil Liability",
            citation = "18 U.S.C. § 1595 (TVPRA)",
            requirement = "Any company or organization that knowingly benefits financially from participating in a venture it knew or should have known engaged in trafficking faces civil liability.",
            federalConsequence = "Private civil action in U.S. District Court for damages and attorneys' fees.",
        ),
        ChildProtectionControl(
            id = "cp_2cfr_113",
            code = "CFR-200",
            title = "Mandatory Grant Criminal/Fraud Disclosure",
            citation = "2 CFR § 200.113 & FAR 52.222-50(d)",
            requirement = "Credible evidence of trafficking, forced labor, or criminal violations connected to a federal award must be promptly disclosed to the agency IG and Contracting Officer.",
            federalConsequence = "Mandatory routing to agency Suspension & Debarment Official (SDO).",
        ),
        ChildProtectionControl(
            id = "cp_sam_excl",
            code = "SAM-EXCL",
            title = "SAM.gov Exclusions & Debarment Check",
            citation = "2 CFR Part 180; FAR Subpart 9.4",
            requirement = "Verify recipient and subcontractors are not actively suspended, debarred, or excluded from receiving federal contracts, grants, or incentives.",
            federalConsequence = "Federal funding disqualification and improper-payment recovery.",
        ),
    )

    val reportingChannels: List<ReportingChannelEntry> = listOf(
        ReportingChannelEntry(
            id = "ncmec",
            name = "NCMEC CyberTipline",
            category = "URGENT — CHILD EXPLOITATION",
            phoneDisplay = "1-800-THE-LOST (1-800-843-5678)",
            phoneDial = "18008435678",
            description = "Centralized U.S. clearinghouse for suspected child sexual exploitation, abuse, or child sex trafficking.",
            portalUrl = "https://report.cybertip.org",
        ),
        ReportingChannelEntry(
            id = "nht_hotline",
            name = "National Human Trafficking Hotline",
            category = "URGENT — 24/7 CONFIDENTIAL",
            phoneDisplay = "1-888-373-7888 (or text 233733)",
            phoneDial = "18883737888",
            description = "24/7 federally funded hotline for trafficking tips and victim support services.",
            portalUrl = "https://humantraffickinghotline.org",
        ),
        ReportingChannelEntry(
            id = "hsi_tips",
            name = "DHS / ICE Homeland Security Investigations",
            category = "FEDERAL LAW ENFORCEMENT",
            phoneDisplay = "1-866-347-2423",
            phoneDial = "18663472423",
            description = "Investigates forced labor, human trafficking, and cross-border exploitation of minors.",
            portalUrl = "https://www.ice.gov/tips",
        ),
        ReportingChannelEntry(
            id = "fbi_tips",
            name = "FBI Tips Portal",
            category = "FEDERAL LAW ENFORCEMENT",
            phoneDisplay = "1-800-CALL-FBI (1-800-225-5324)",
            phoneDial = "18002255324",
            description = "Federal investigation of child trafficking (18 U.S.C. § 1591) and forced labor (§ 1589).",
            portalUrl = "https://tips.fbi.gov",
        ),
        ReportingChannelEntry(
            id = "dol_whd",
            name = "DOL Wage & Hour Division (Child Labor)",
            category = "LABOR & CHILD LABOR CMPs",
            phoneDisplay = "1-866-487-9243",
            phoneDial = "18664879243",
            description = "Enforces FLSA oppressive child labor laws and assesses statutory civil money penalties.",
            portalUrl = "https://www.dol.gov/agencies/whd/contact/complaints",
        ),
        ReportingChannelEntry(
            id = "cbp_forced",
            name = "U.S. CBP Forced Labor / WRO Reporting",
            category = "IMPORTS & SUPPLY CHAIN",
            description = "Reports goods imported into the U.S. suspected of forced or indentured child labor under 19 U.S.C. § 1307.",
            portalUrl = "https://www.cbp.gov/trade/forced-labor",
        ),
        ReportingChannelEntry(
            id = "hhs_oig",
            name = "HHS Office of Inspector General",
            category = "FEDERAL GRANT FRAUD / OIG",
            description = "Independent oversight of HHS grants, child-welfare contracts, waste, fraud, and abuse.",
            portalUrl = "https://oig.hhs.gov/fraud/report-fraud/",
        ),
        ReportingChannelEntry(
            id = "sam_debar",
            name = "SAM.gov Exclusions & Debarment",
            category = "CONTRACT ELIGIBILITY",
            description = "Check whether any company or organization is actively suspended or debarred from federal awards.",
            portalUrl = "https://sam.gov",
        ),
    )

    fun buildUsaspendingRequestBody(
        recipientQuery: String,
        filter: FederalAwardFilter = FederalAwardFilter.CONTRACTS_AND_GRANTS,
        limit: Int = 10,
    ): String {
        val clean = recipientQuery.trim().ifBlank { "SERVICES" }
        val payload = JSONObject().apply {
            put(
                "filters",
                JSONObject().apply {
                    put("recipient_search_text", JSONArray().put(clean))
                    put("award_type_codes", JSONArray(filter.codes))
                },
            )
            put(
                "fields",
                JSONArray(
                    listOf(
                        "Award ID",
                        "Recipient Name",
                        "Award Amount",
                        "Award Type",
                        "Awarding Agency",
                        "Start Date",
                    ),
                ),
            )
            put("sort", "Award Amount")
            put("order", "desc")
            put("page", 1)
            put("limit", limit.coerceIn(1, 25))
        }
        return payload.toString()
    }

    suspend fun searchFederalAwards(
        recipientQuery: String,
        filter: FederalAwardFilter,
        transport: UccHttpTransport,
    ): FederalAwardSearchResult {
        val body = buildUsaspendingRequestBody(recipientQuery, filter)
        val resp = runCatching {
            transport.post(
                url = USASPENDING_AWARD_SEARCH_URL,
                body = body,
                contentType = "application/json",
                headers = mapOf("Accept" to "application/json", "User-Agent" to "AnikaChildProtectionAudit/1.0"),
            )
        }.getOrElse { err ->
            return FederalAwardSearchResult(
                success = false,
                httpStatusCode = 0,
                query = recipientQuery,
                checkedAtUtc = nowUtcIso(),
                summary = "USAspending lookup failed.",
                errorMessage = err.message ?: err.javaClass.simpleName,
            )
        }
        if (resp.statusCode !in 200..299) {
            return FederalAwardSearchResult(
                success = false,
                httpStatusCode = resp.statusCode,
                query = recipientQuery,
                checkedAtUtc = nowUtcIso(),
                summary = "USAspending API returned HTTP ${resp.statusCode}.",
                errorMessage = "Upstream HTTP ${resp.statusCode}",
            )
        }
        return parseUsaspendingResponse(resp.body, recipientQuery, resp.statusCode)
    }

    internal fun parseUsaspendingResponse(
        body: String,
        query: String,
        statusCode: Int,
    ): FederalAwardSearchResult {
        return runCatching {
            val arr = JSONObject(body).optJSONArray("results") ?: JSONArray()
            val awards = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val amount = obj.optDouble("Award Amount", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val type = obj.optString("Award Type").ifBlank { "Award" }
                    val isGrant = type.contains("grant", ignoreCase = true) ||
                        type.contains("cooperative", ignoreCase = true)
                    add(
                        FederalAwardRecord(
                            awardId = obj.optString("Award ID").ifBlank { "UNKNOWN-$i" },
                            recipientName = obj.optString("Recipient Name").ifBlank { "Unnamed Recipient" },
                            awardAmountUsd = amount,
                            awardType = type,
                            awardingAgency = obj.optString("Awarding Agency").ifBlank { "Federal Agency" },
                            startDate = obj.optString("Start Date").take(10),
                            triggersFar5222250PlanThreshold = !isGrant && amount >= FAR_COMPLIANCE_PLAN_THRESHOLD_USD,
                            isGrantAward = isGrant,
                        ),
                    )
                }
            }
            val total = awards.sumOf { it.awardAmountUsd }
            val thresholdCount = awards.count { it.triggersFar5222250PlanThreshold }
            FederalAwardSearchResult(
                success = true,
                httpStatusCode = statusCode,
                query = query,
                checkedAtUtc = nowUtcIso(),
                awards = awards,
                totalAwardAmountUsd = total,
                summary = "Found ${awards.size} federal award(s) totaling ${formatUsd(total)} · $thresholdCount >= \$700K FAR threshold.",
            )
        }.getOrElse { err ->
            FederalAwardSearchResult(
                success = false,
                httpStatusCode = statusCode,
                query = query,
                checkedAtUtc = nowUtcIso(),
                summary = "Could not parse USAspending response.",
                errorMessage = err.message,
            )
        }
    }

    fun computeChildLaborPenalty(
        tier: ChildLaborPenaltyTier,
        violationCount: Int,
        federalFundingAtRiskUsd: Double = 0.0,
    ): ChildLaborPenaltyEstimate {
        val safeCount = violationCount.coerceIn(1, 10_000)
        val total = tier.perViolationUsd * safeCount
        val remedies = buildList {
            add("DOL WHD civil money penalty assessment (${tier.citation})")
            add("FLSA § 12 'hot goods' interstate shipment injunction")
            if (federalFundingAtRiskUsd > 0.0) {
                add("FAR 52.222-50(e) contract payment suspension / default termination")
                add("Mandatory SDO referral for federal suspension & debarment (SAM.gov)")
            }
            if (federalFundingAtRiskUsd >= FAR_COMPLIANCE_PLAN_THRESHOLD_USD) {
                add("Audit of FAR 52.222-56 compliance plan & annual certification accuracy")
            }
            if (tier != ChildLaborPenaltyTier.STANDARD) {
                add("Potential criminal / civil referral under 18 U.S.C. §§ 1589, 1591 & 1595")
            }
        }
        return ChildLaborPenaltyEstimate(
            tier = tier,
            violationCount = safeCount,
            perViolationCapUsd = tier.perViolationUsd,
            estimatedMaxTotalUsd = total,
            federalFundingAtRiskUsd = federalFundingAtRiskUsd.coerceAtLeast(0.0),
            remediesTriggered = remedies,
            disclaimer = "Statutory maximum reference estimate only. Only authorized federal agencies (DOL, DOJ, DHS/CBP, agency OIG/SDOs) may impose penalties, seize imports, terminate contracts, or debar organizations.",
        )
    }

    fun exportEnforcementReferralPacket(
        organizationName: String,
        awards: List<FederalAwardRecord>,
        evaluations: Map<String, ChildControlEvaluation>,
        penaltyEstimate: ChildLaborPenaltyEstimate?,
    ): String {
        val flagged = complianceControls.filter { evaluations[it.id]?.status == ChildControlStatus.VIOLATION_FLAG }
        val totalAwards = awards.sumOf { it.awardAmountUsd }
        val body = buildString {
            appendLine(DISCLAIMER)
            appendLine("========================================")
            appendLine("FEDERAL FUNDING & ANTI-TRAFFICKING ENFORCEMENT REFERRAL DRAFT")
            appendLine("Timestamp (UTC): ${nowUtcIso()}")
            appendLine("Subject Organization: ${organizationName.ifBlank { "Unspecified Organization" }}")
            appendLine("Linked Public Federal Awards: ${awards.size} (Total: ${formatUsd(totalAwards)})")
            awards.take(10).forEach { a ->
                appendLine("  - ${a.awardId} | ${a.awardType} | ${a.awardingAgency} | ${formatUsd(a.awardAmountUsd)}${if (a.triggersFar5222250PlanThreshold) " [>= \$700K FAR THRESHOLD]" else ""}")
            }
            appendLine("----------------------------------------")
            appendLine("STATUTORY CONTROL REVIEW: ${flagged.size} flagged / ${complianceControls.size} total controls")
            complianceControls.forEach { ctl ->
                val ev = evaluations[ctl.id] ?: ChildControlEvaluation()
                appendLine("[${ev.status.label.uppercase(Locale.US)}] ${ctl.code} — ${ctl.title} (${ctl.citation})")
                if (ev.evidenceNote.isNotBlank()) {
                    appendLine("  Note: ${ev.evidenceNote.trim()}")
                }
            }
            if (penaltyEstimate != null) {
                appendLine("----------------------------------------")
                appendLine("FLSA CHILD LABOR PENALTY ESTIMATE (${penaltyEstimate.tier.label})")
                appendLine("Estimated Max CMP: ${formatUsd(penaltyEstimate.estimatedMaxTotalUsd)} (${penaltyEstimate.violationCount} × ${formatUsd(penaltyEstimate.perViolationCapUsd)})")
                if (penaltyEstimate.federalFundingAtRiskUsd > 0.0) {
                    appendLine("Federal Awards Potentially Subject to Termination/Debarment: ${formatUsd(penaltyEstimate.federalFundingAtRiskUsd)}")
                }
            }
            appendLine("----------------------------------------")
            appendLine("OFFICIAL REPORTING ROUTES:")
            appendLine("- NCMEC CyberTipline: https://report.cybertip.org | 1-800-843-5678")
            appendLine("- National Human Trafficking Hotline: 1-888-373-7888 | Text 233733")
            appendLine("- DHS/ICE HSI Tips: https://www.ice.gov/tips | 1-866-347-2423")
            appendLine("- DOL Wage & Hour (Child Labor): 1-866-487-9243")
            appendLine("- SAM.gov Exclusions / Debarment: https://sam.gov")
            appendLine("========================================")
        }.trim()
        val digest = sha256Hex(body)
        return "$body\nSHA-256 Digest: $digest"
    }

    fun formatUsd(amount: Double): String {
        val fmt = NumberFormat.getCurrencyInstance(Locale.US)
        fmt.maximumFractionDigits = 0
        return fmt.format(amount)
    }

    internal fun sha256Hex(input: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    internal fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}
