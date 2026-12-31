package com.example.ucc

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class GovSpendTab(val label: String, val tag: String) {
    LIVE_AUDIT("Live Spend Audit", "gsr_tab_live"),
    SPEND_RULES("Spend Rules", "gsr_tab_rules"),
    CAP_OVERRUN("Cap & Overrun", "gsr_tab_calc"),
    ACTION_WRITER("Action Writer", "gsr_tab_writer"),
    AUDIT_TRAIL("Audit Trail", "gsr_tab_trail"),
}

enum class SpendRuleCategory(val label: String) {
    APPROPRIATIONS("Appropriations Clause"),
    ANTI_DEFICIENCY("Anti-Deficiency & Caps"),
    COMPETITION("Competition & Procurement"),
    DISCLOSURE("Public Accounting"),
    AUDIT_OVERSIGHT("IG & GAO Oversight"),
}

enum class SpendActionType(val label: String, val recipientOffice: String, val portalUrl: String) {
    GAO_FRAUDNET(
        label = "GAO FraudNet Waste Referral",
        recipientOffice = "U.S. Government Accountability Office — FraudNet",
        portalUrl = "https://www.gao.gov/about/what-gao-does/fraud",
    ),
    AGENCY_IG(
        label = "Inspector General Deficiency Notice",
        recipientOffice = "Agency Office of Inspector General (Oversight.gov)",
        portalUrl = "https://www.oversight.gov",
    ),
    FOIA_LINE_ITEM(
        label = "FOIA Line-Item Accounting Request",
        recipientOffice = "Agency FOIA Public Liaison / Chief FOIA Officer",
        portalUrl = "https://www.foia.gov",
    ),
    CONGRESSIONAL_PETITION(
        label = "Appropriations Petition (Amend. I)",
        recipientOffice = "House & Senate Appropriations Committees",
        portalUrl = "https://www.congress.gov/committees",
    ),
}

data class SpendRegulationRule(
    val id: String,
    val code: String,
    val title: String,
    val citation: String,
    val category: SpendRuleCategory,
    val requirement: String,
    val thresholdLabel: String,
    val remedy: String,
    val isEnabled: Boolean = true,
    val isBaseline: Boolean = true,
    val updatedAtUtc: String = "",
)

data class AgencyBudgetRecord(
    val agencyName: String,
    val abbreviation: String,
    val budgetAuthorityUsd: Double,
    val obligatedUsd: Double,
    val outlayUsd: Double,
    val obligationRatePct: Double,
    val flagNote: String?,
)

data class SpendFlaggedAward(
    val awardId: String,
    val recipientName: String,
    val awardingAgency: String,
    val amountUsd: Double,
    val awardType: String,
    val startDate: String,
    val flags: List<String>,
)

data class TreasuryMtsOutlayRow(
    val recordDate: String,
    val classification: String,
    val currentMonthOutlayUsd: Double,
    val fytdOutlayUsd: Double,
)

data class LiveSpendAuditSnapshot(
    val success: Boolean,
    val sourceLabel: String,
    val checkedAtUtc: String,
    val agencies: List<AgencyBudgetRecord> = emptyList(),
    val awards: List<SpendFlaggedAward> = emptyList(),
    val mtsRows: List<TreasuryMtsOutlayRow> = emptyList(),
    val summary: String,
    val errorMessage: String? = null,
)

data class SpendEvaluationInput(
    val programName: String,
    val agencyName: String,
    val enactedAppropriationUsd: Double,
    val obligationsUsd: Double,
    val outlaysUsd: Double,
    val soleSourceSharePct: Double,
    val q4SurgeSharePct: Double,
    val maxSoleSourcePct: Double = 25.0,
    val maxQ4SurgePct: Double = 35.0,
    val missingPublicStatement: Boolean = false,
)

data class SpendEvaluationResult(
    val evaluationId: String,
    val programName: String,
    val agencyName: String,
    val status: String,
    val flags: List<String>,
    val appropriationVarianceUsd: Double,
    val utilizationPct: Double,
    val antiDeficiencyTriggered: Boolean,
    val activeRuleCount: Int,
    val summary: String,
    val evaluatedAtUtc: String,
    val payloadSha256: String,
)

data class SpendAuditLogEntry(
    val seq: Int,
    val entryId: String,
    val programName: String,
    val agencyName: String,
    val status: String,
    val enactedUsd: Double,
    val obligatedUsd: Double,
    val flags: List<String>,
    val prevHash: String,
    val entryHash: String,
    val recordedAtUtc: String,
)

data class SpendChainVerification(
    val valid: Boolean,
    val checkedCount: Int,
    val headHash: String,
    val detail: String,
)

data class SpendEnforcementPacket(
    val packetId: String,
    val actionType: SpendActionType,
    val agencyOrRecipient: String,
    val amountAtIssueUsd: Double,
    val documentText: String,
    val sha256Digest: String,
    val createdAtUtc: String,
)

data class SpendDossierBundle(
    val jsonExport: String,
    val htmlExport: String,
    val sha256Digest: String,
    val generatedAtUtc: String,
)

object GovSpendRegulationEngine {

    const val USASPENDING_AGENCIES_URL = "https://api.usaspending.gov/api/v2/references/toptier_agencies/"
    const val USASPENDING_AWARDS_URL = "https://api.usaspending.gov/api/v2/search/spending_by_award/"
    const val TREASURY_MTS_TABLE5_URL =
        "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v1/accounting/mts/mts_table_5?format=json&sort=-record_date&page[size]=12"

    const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"
    const val CONSTITUTIONAL_ANCHOR =
        "U.S. Constitution Art. I, § 9, cl. 7 (Appropriations Clause): \"No Money shall be drawn from the Treasury, but in Consequence of Appropriations made by Law; and a regular Statement and Account of the Receipts and Expenditures of all public Money shall be published from time to time.\" Authority rests with We the People (Preamble; Amends. I, IX, X; Art. VI)."

    private const val PREFS_NAME = "anika_gov_spend_regulation_v1"
    private const val KEY_RULES_JSON = "spend_rules_json"
    private const val KEY_AUDIT_LOG_JSON = "spend_audit_log_json"
    private const val KEY_PACKETS_JSON = "spend_packets_json"

    val baselineRules: List<SpendRegulationRule> = listOf(
        SpendRegulationRule(
            id = "sr_appropriations_clause",
            code = "SPEND-01",
            title = "Enacted Appropriation Prerequisite",
            citation = "U.S. Const. Art. I, § 9, cl. 7",
            category = SpendRuleCategory.APPROPRIATIONS,
            requirement = "Every Treasury draw and executive expenditure must trace to a specific law enacted by Congress.",
            thresholdLabel = "100% statutory trace required",
            remedy = "Halt unappropriated disbursement; notify GAO and House/Senate Appropriations Committees.",
        ),
        SpendRegulationRule(
            id = "sr_public_statement_account",
            code = "SPEND-02",
            title = "Regular Public Statement & Account",
            citation = "U.S. Const. Art. I, § 9, cl. 7",
            category = SpendRuleCategory.DISCLOSURE,
            requirement = "Receipts and expenditures of all public money must be published transparently on a regular schedule.",
            thresholdLabel = "Zero dark/undisclosed ledgers",
            remedy = "File FOIA 5 U.S.C. § 552 line-item accounting demand; mark DEFICIENCY_NON_DISCLOSURE.",
        ),
        SpendRegulationRule(
            id = "sr_antideficiency_1341",
            code = "SPEND-03",
            title = "Anti-Deficiency Act Obligation Ceiling",
            citation = "31 U.S.C. §§ 1341, 1517",
            category = SpendRuleCategory.ANTI_DEFICIENCY,
            requirement = "Officers may not make or authorize expenditures or obligations exceeding enacted appropriations or apportionments.",
            thresholdLabel = "Obligations <= 100% of enacted budget",
            remedy = "Mandatory report to President, Congress, and Comptroller General; administrative/criminal sanctions (31 U.S.C. § 1350).",
        ),
        SpendRegulationRule(
            id = "sr_purpose_statute",
            code = "SPEND-04",
            title = "Purpose Statute Allocation Lock",
            citation = "31 U.S.C. § 1301(a)",
            category = SpendRuleCategory.APPROPRIATIONS,
            requirement = "Appropriations shall be applied only to the objects for which they were made unless otherwise provided by law.",
            thresholdLabel = "0% cross-program diversion",
            remedy = "GAO legal decision & account adjustment; disallow unauthorized reprogrammings.",
        ),
        SpendRegulationRule(
            id = "sr_bona_fide_needs",
            code = "SPEND-05",
            title = "Bona Fide Needs & Year-End Surge Cap",
            citation = "31 U.S.C. § 1502(a)",
            category = SpendRuleCategory.ANTI_DEFICIENCY,
            requirement = "Annual funds may only cover bona fide needs of that fiscal year; prohibits Q4 'use-it-or-lose-it' spend dumps.",
            thresholdLabel = "Q4 (Jul–Sep) share <= 35% baseline",
            remedy = "De-obligate unused fiscal balances to Treasury surplus; flag Q4 surge to Agency IG.",
        ),
        SpendRegulationRule(
            id = "sr_cica_competition",
            code = "SPEND-06",
            title = "Full & Open Competition Mandate",
            citation = "41 U.S.C. § 3301 (CICA) · FAR Part 6",
            category = SpendRuleCategory.COMPETITION,
            requirement = "Federal procurement requires full and open competitive bidding; sole-source awards need written J&A justification.",
            thresholdLabel = "Sole-source share <= 25% of program",
            remedy = "Challenge improper sole-source justification via GAO bid protest or IG procurement audit.",
        ),
        SpendRegulationRule(
            id = "sr_ffata_data_act",
            code = "SPEND-07",
            title = "FFATA & DATA Act Award Reporting",
            citation = "31 U.S.C. § 6101 note · P.L. 113-101",
            category = SpendRuleCategory.DISCLOSURE,
            requirement = "Prime awards >= $30,000 and subawards must be published on USAspending.gov with recipient UEI and agency codes.",
            thresholdLabel = "30-day publication SLA >= $30,000",
            remedy = "Escalate missing award data to OMB & Agency Senior Accountable Official.",
        ),
        SpendRegulationRule(
            id = "sr_two_year_military",
            code = "SPEND-08",
            title = "Two-Year Army Appropriation Limit",
            citation = "U.S. Const. Art. I, § 8, cl. 12",
            category = SpendRuleCategory.APPROPRIATIONS,
            requirement = "No appropriation of money to raise and support Armies shall be for a longer term than two years.",
            thresholdLabel = "Max 24-month obligation window",
            remedy = "Enforce expiration of unexpended multi-year defense authority.",
        ),
        SpendRegulationRule(
            id = "sr_single_audit_threshold",
            code = "SPEND-09",
            title = "Uniform Guidance Single Audit",
            citation = "31 U.S.C. § 7502 · 2 CFR § 200.501",
            category = SpendRuleCategory.AUDIT_OVERSIGHT,
            requirement = "Non-federal entities expending $1,000,000+ in federal awards must undergo an independent Single Audit.",
            thresholdLabel = "Audit required >= $1,000,000/yr",
            remedy = "Suspend grant drawdowns for delinquent or adverse Single Audit findings.",
        ),
        SpendRegulationRule(
            id = "sr_improper_payments",
            code = "SPEND-10",
            title = "Payment Integrity & Clawback Rule",
            citation = "31 U.S.C. §§ 3351–3358 (PIIA)",
            category = SpendRuleCategory.AUDIT_OVERSIGHT,
            requirement = "Agencies must identify programs susceptible to significant improper payments and pursue recapture audits.",
            thresholdLabel = "Improper payment rate < 1.5% / $10M",
            remedy = "Treasury Offset Program recovery and Office of Management & Budget high-priority corrective action.",
        ),
        SpendRegulationRule(
            id = "sr_trafficking_bar",
            code = "SPEND-11",
            title = "Anti-Trafficking Spend Prohibition",
            citation = "FAR 52.222-50 · 22 U.S.C. § 7104(g)",
            category = SpendRuleCategory.COMPETITION,
            requirement = "No public funds may go to contractors or grantees violating child labor or anti-trafficking statutes.",
            thresholdLabel = "Zero tolerance · $700K plan check",
            remedy = "Unilateral contract/grant termination and SAM.gov debarment referral.",
        ),
        SpendRegulationRule(
            id = "sr_gao_ig_access",
            code = "SPEND-12",
            title = "GAO & Inspector General Record Access",
            citation = "31 U.S.C. § 716 · 5 U.S.C. § 406",
            category = SpendRuleCategory.AUDIT_OVERSIGHT,
            requirement = "Comptroller General and Agency IGs are entitled to inspect all books, accounts, and records of federal spending.",
            thresholdLabel = "Full unredacted audit access",
            remedy = "Subpoena enforcement and public report to Congress on non-production.",
        ),
    )

    fun loadRules(context: Context): List<SpendRegulationRule> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RULES_JSON, null) ?: return baselineRules
        val parsed = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cat = runCatching { SpendRuleCategory.valueOf(o.optString("category")) }
                        .getOrDefault(SpendRuleCategory.APPROPRIATIONS)
                    add(
                        SpendRegulationRule(
                            id = o.optString("id"),
                            code = o.optString("code"),
                            title = o.optString("title"),
                            citation = o.optString("citation"),
                            category = cat,
                            requirement = o.optString("requirement"),
                            thresholdLabel = o.optString("thresholdLabel"),
                            remedy = o.optString("remedy"),
                            isEnabled = o.optBoolean("isEnabled", true),
                            isBaseline = o.optBoolean("isBaseline", false),
                            updatedAtUtc = o.optString("updatedAtUtc"),
                        ),
                    )
                }
            }
        }.getOrNull()
        return if (parsed.isNullOrEmpty()) baselineRules else parsed
    }

    fun saveRules(context: Context, rules: List<SpendRegulationRule>) {
        val arr = JSONArray().apply {
            rules.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("code", r.code)
                    put("title", r.title)
                    put("citation", r.citation)
                    put("category", r.category.name)
                    put("requirement", r.requirement)
                    put("thresholdLabel", r.thresholdLabel)
                    put("remedy", r.remedy)
                    put("isEnabled", r.isEnabled)
                    put("isBaseline", r.isBaseline)
                    put("updatedAtUtc", r.updatedAtUtc)
                })
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RULES_JSON, arr.toString())
            .apply()
    }

    fun upsertCustomRule(
        context: Context,
        current: List<SpendRegulationRule>,
        code: String,
        title: String,
        citation: String,
        category: SpendRuleCategory,
        requirement: String,
        thresholdLabel: String,
        remedy: String,
        existingId: String? = null,
    ): List<SpendRegulationRule> {
        val now = nowUtcIso()
        val updated = if (existingId != null && current.any { it.id == existingId }) {
            current.map { r ->
                if (r.id == existingId) {
                    r.copy(
                        code = code.trim(),
                        title = title.trim(),
                        citation = citation.trim(),
                        category = category,
                        requirement = requirement.trim(),
                        thresholdLabel = thresholdLabel.trim(),
                        remedy = remedy.trim(),
                        updatedAtUtc = now,
                    )
                } else {
                    r
                }
            }
        } else {
            val newRule = SpendRegulationRule(
                id = "sr_custom_" + UUID.randomUUID().toString().take(8),
                code = code.trim().ifBlank { "SPEND-CUST" },
                title = title.trim(),
                citation = citation.trim().ifBlank { "U.S. Const. Art. I, § 9, cl. 7" },
                category = category,
                requirement = requirement.trim(),
                thresholdLabel = thresholdLabel.trim().ifBlank { "Custom cap" },
                remedy = remedy.trim().ifBlank { "Escalate to GAO & Agency IG" },
                isEnabled = true,
                isBaseline = false,
                updatedAtUtc = now,
            )
            listOf(newRule) + current
        }
        saveRules(context, updated)
        return updated
    }

    fun toggleRule(
        context: Context,
        current: List<SpendRegulationRule>,
        ruleId: String,
    ): List<SpendRegulationRule> {
        val now = nowUtcIso()
        val updated = current.map { r ->
            if (r.id == ruleId) r.copy(isEnabled = !r.isEnabled, updatedAtUtc = now) else r
        }
        saveRules(context, updated)
        return updated
    }

    fun resetBaselineRules(context: Context): List<SpendRegulationRule> {
        saveRules(context, baselineRules)
        return baselineRules
    }

    suspend fun fetchTopTierAgencyBudgets(
        transport: UccHttpTransport,
        filterText: String = "",
    ): LiveSpendAuditSnapshot {
        val now = nowUtcIso()
        val resp = runCatching {
            transport.get(
                USASPENDING_AGENCIES_URL,
                mapOf("Accept" to "application/json", "User-Agent" to "AnikaSpendRegulator/1.0"),
            )
        }.getOrElse { err ->
            return LiveSpendAuditSnapshot(
                success = false,
                sourceLabel = "USAspending.gov Toptier Agencies",
                checkedAtUtc = now,
                summary = "Network error querying USAspending.gov.",
                errorMessage = err.message ?: err.javaClass.simpleName,
            )
        }
        if (resp.statusCode !in 200..299) {
            return LiveSpendAuditSnapshot(
                success = false,
                sourceLabel = "USAspending.gov Toptier Agencies",
                checkedAtUtc = now,
                summary = "USAspending HTTP ${resp.statusCode}",
                errorMessage = "Upstream returned HTTP ${resp.statusCode}",
            )
        }
        val agencies = parseTopTierAgenciesJson(resp.body, filterText)
        val flagged = agencies.count { it.flagNote != null }
        return LiveSpendAuditSnapshot(
            success = true,
            sourceLabel = "USAspending.gov Toptier Agencies",
            checkedAtUtc = now,
            agencies = agencies,
            summary = "Loaded ${agencies.size} federal agencies ($flagged spend anomaly flags).",
        )
    }

    fun parseTopTierAgenciesJson(rawJson: String, filterText: String = ""): List<AgencyBudgetRecord> {
        val needle = filterText.trim().lowercase(Locale.US)
        val arr = runCatching { JSONObject(rawJson).optJSONArray("results") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val name = o.optString("agency_name")
                val abbr = o.optString("abbreviation")
                if (needle.isNotBlank() &&
                    !name.lowercase(Locale.US).contains(needle) &&
                    !abbr.lowercase(Locale.US).contains(needle)
                ) {
                    continue
                }
                val budgetAuth = o.optDouble("budget_authority_amount", 0.0)
                val obligated = o.optDouble("obligated_amount", 0.0)
                val outlay = o.optDouble("outlay_amount", 0.0)
                val rate = if (budgetAuth > 0.0) (obligated / budgetAuth) * 100.0 else 0.0
                val flag = when {
                    budgetAuth > 0.0 && obligated > budgetAuth ->
                        "ANTI-DEFICIENCY ALERT: Obligated exceeds Budget Authority (${String.format(Locale.US, "%.1f", rate)}%)"
                    budgetAuth > 1_000_000_000.0 && rate < 30.0 ->
                        "LOW EXECUTION: <30% obligated on >\$1B authority"
                    else -> null
                }
                add(
                    AgencyBudgetRecord(
                        agencyName = name,
                        abbreviation = abbr,
                        budgetAuthorityUsd = budgetAuth,
                        obligatedUsd = obligated,
                        outlayUsd = outlay,
                        obligationRatePct = rate,
                        flagNote = flag,
                    ),
                )
            }
        }.sortedByDescending { it.budgetAuthorityUsd }.take(25)
    }

    suspend fun searchFlaggedAwards(
        transport: UccHttpTransport,
        keyword: String,
        minAmountUsd: Double = 500_000.0,
    ): LiveSpendAuditSnapshot {
        val now = nowUtcIso()
        val body = JSONObject().apply {
            put("fields", JSONArray(listOf(
                "Award ID",
                "Recipient Name",
                "Award Amount",
                "Award Type",
                "Awarding Agency",
                "Start Date",
            )))
            put("filters", JSONObject().apply {
                put("award_type_codes", JSONArray(listOf("A", "B", "C", "D", "02", "03", "04", "05")))
                if (keyword.isNotBlank()) {
                    put("keywords", JSONArray(listOf(keyword.trim())))
                }
            })
            put("page", 1)
            put("limit", 15)
            put("sort", "Award Amount")
            put("order", "desc")
        }.toString()

        val resp = runCatching {
            transport.post(
                url = USASPENDING_AWARDS_URL,
                body = body,
                contentType = "application/json",
                headers = mapOf("Accept" to "application/json", "User-Agent" to "AnikaSpendRegulator/1.0"),
            )
        }.getOrElse { err ->
            return LiveSpendAuditSnapshot(
                success = false,
                sourceLabel = "USAspending Award Screening",
                checkedAtUtc = now,
                summary = "Network error searching federal awards.",
                errorMessage = err.message ?: err.javaClass.simpleName,
            )
        }
        if (resp.statusCode !in 200..299) {
            return LiveSpendAuditSnapshot(
                success = false,
                sourceLabel = "USAspending Award Screening",
                checkedAtUtc = now,
                summary = "USAspending POST HTTP ${resp.statusCode}",
                errorMessage = "Upstream returned HTTP ${resp.statusCode}",
            )
        }
        val awards = parseAwardSearchJson(resp.body, minAmountUsd)
        return LiveSpendAuditSnapshot(
            success = true,
            sourceLabel = "USAspending Award Screening",
            checkedAtUtc = now,
            awards = awards,
            summary = "Screened ${awards.size} awards (${awards.count { it.flags.isNotEmpty() }} flagged).",
        )
    }

    fun parseAwardSearchJson(rawJson: String, minAmountUsd: Double = 500_000.0): List<SpendFlaggedAward> {
        val arr = runCatching { JSONObject(rawJson).optJSONArray("results") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val amount = o.optDouble("Award Amount", 0.0)
                val startDate = o.optString("Start Date")
                val awardType = o.optString("Award Type")
                val flags = buildList {
                    if (amount >= minAmountUsd) add("HIGH_DOLLAR_THRESHOLD")
                    if (startDate.contains("-08-") || startDate.contains("-09-")) add("Q4_YEAR_END_SURGE")
                    if (amount >= 700_000.0) add("FAR_52_222_50_REVIEW")
                    if (awardType.contains("Definitive", ignoreCase = true) || awardType.contains("Sole", ignoreCase = true)) {
                        add("CICA_COMPETITION_CHECK")
                    }
                }
                add(
                    SpendFlaggedAward(
                        awardId = o.optString("Award ID"),
                        recipientName = o.optString("Recipient Name"),
                        awardingAgency = o.optString("Awarding Agency"),
                        amountUsd = amount,
                        awardType = awardType,
                        startDate = startDate,
                        flags = flags,
                    ),
                )
            }
        }
    }

    suspend fun fetchTreasuryMtsOutlays(transport: UccHttpTransport): LiveSpendAuditSnapshot {
        val now = nowUtcIso()
        val resp = runCatching {
            transport.get(
                TREASURY_MTS_TABLE5_URL,
                mapOf("Accept" to "application/json", "User-Agent" to "AnikaSpendRegulator/1.0"),
            )
        }.getOrElse { err ->
            return LiveSpendAuditSnapshot(
                success = false,
                sourceLabel = "Treasury MTS Table 5 Outlays",
                checkedAtUtc = now,
                summary = "Network error querying Treasury MTS.",
                errorMessage = err.message ?: err.javaClass.simpleName,
            )
        }
        if (resp.statusCode !in 200..299) {
            return LiveSpendAuditSnapshot(
                success = false,
                sourceLabel = "Treasury MTS Table 5 Outlays",
                checkedAtUtc = now,
                summary = "Treasury API HTTP ${resp.statusCode}",
                errorMessage = "Upstream returned HTTP ${resp.statusCode}",
            )
        }
        val rows = parseTreasuryMtsJson(resp.body)
        return LiveSpendAuditSnapshot(
            success = true,
            sourceLabel = "Treasury MTS Table 5 Outlays",
            checkedAtUtc = now,
            mtsRows = rows,
            summary = "Loaded ${rows.size} Monthly Treasury Statement outlay lines.",
        )
    }

    fun parseTreasuryMtsJson(rawJson: String): List<TreasuryMtsOutlayRow> {
        val arr = runCatching { JSONObject(rawJson).optJSONArray("data") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val desc = o.optString("classification_desc")
                if (desc.isBlank()) continue
                val monthAmt = o.optString("current_month_gross_outly_amt").toDoubleOrNull() ?: 0.0
                val fytdAmt = o.optString("current_fytd_net_outly_amt").toDoubleOrNull() ?: 0.0
                add(
                    TreasuryMtsOutlayRow(
                        recordDate = o.optString("record_date"),
                        classification = desc,
                        currentMonthOutlayUsd = monthAmt,
                        fytdOutlayUsd = fytdAmt,
                    ),
                )
            }
        }
    }

    fun evaluateProgramSpend(
        input: SpendEvaluationInput,
        activeRules: List<SpendRegulationRule> = baselineRules,
    ): SpendEvaluationResult {
        val now = nowUtcIso()
        val enabledCodes = activeRules.filter { it.isEnabled }.map { it.code }.toSet()
        val flags = mutableListOf<String>()

        val overObligated = input.obligationsUsd > input.enactedAppropriationUsd
        val overOutlay = input.outlaysUsd > input.obligationsUsd

        if (overObligated && enabledCodes.contains("SPEND-03")) {
            flags.add("DEFICIENCY_ANTI_DEFICIENCY_RISK")
        }
        if (overOutlay && enabledCodes.contains("SPEND-03")) {
            flags.add("DEFICIENCY_OUTLAY_EXCEEDS_OBLIGATION")
        }
        if (input.missingPublicStatement && enabledCodes.contains("SPEND-02")) {
            flags.add("DEFICIENCY_NON_DISCLOSURE")
        }
        if (input.soleSourceSharePct > input.maxSoleSourcePct && enabledCodes.contains("SPEND-06")) {
            flags.add("FLAG_SOLE_SOURCE_CONCENTRATION")
        }
        if (input.q4SurgeSharePct > input.maxQ4SurgePct && enabledCodes.contains("SPEND-05")) {
            flags.add("FLAG_YEAR_END_SURGE")
        }

        val variance = input.enactedAppropriationUsd - input.obligationsUsd
        val utilization = if (input.enactedAppropriationUsd > 0.0) {
            (input.obligationsUsd / input.enactedAppropriationUsd) * 100.0
        } else {
            0.0
        }
        val status = flags.firstOrNull() ?: "SPEND_COMPLIANT"
        val evalId = "SPEV-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US)
        val summary = if (flags.isEmpty()) {
            "COMPLIANT: ${input.programName} (${input.agencyName}) obligations are ${String.format(Locale.US, "%.1f", utilization)}% of enacted budget with ${formatUsd(variance)} remaining."
        } else {
            "${flags.joinToString(", ")}: ${input.programName} (${input.agencyName}) triggered ${flags.size} spending regulation violation(s)."
        }

        val canonical = JSONObject().apply {
            put("evaluationId", evalId)
            put("programName", input.programName)
            put("agencyName", input.agencyName)
            put("enactedAppropriationUsd", input.enactedAppropriationUsd)
            put("obligationsUsd", input.obligationsUsd)
            put("outlaysUsd", input.outlaysUsd)
            put("soleSourceSharePct", input.soleSourceSharePct)
            put("q4SurgeSharePct", input.q4SurgeSharePct)
            put("status", status)
            put("flags", JSONArray(flags))
            put("evaluatedAtUtc", now)
        }.toString()

        return SpendEvaluationResult(
            evaluationId = evalId,
            programName = input.programName,
            agencyName = input.agencyName,
            status = status,
            flags = flags,
            appropriationVarianceUsd = variance,
            utilizationPct = utilization,
            antiDeficiencyTriggered = overObligated || overOutlay,
            activeRuleCount = activeRules.count { it.isEnabled },
            summary = summary,
            evaluatedAtUtc = now,
            payloadSha256 = sha256Hex(canonical),
        )
    }

    fun loadAuditTrail(context: Context): List<SpendAuditLogEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_AUDIT_LOG_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val flagsArr = o.optJSONArray("flags") ?: JSONArray()
                    val flags = buildList {
                        for (j in 0 until flagsArr.length()) add(flagsArr.optString(j))
                    }
                    add(
                        SpendAuditLogEntry(
                            seq = o.optInt("seq"),
                            entryId = o.optString("entryId"),
                            programName = o.optString("programName"),
                            agencyName = o.optString("agencyName"),
                            status = o.optString("status"),
                            enactedUsd = o.optDouble("enactedUsd"),
                            obligatedUsd = o.optDouble("obligatedUsd"),
                            flags = flags,
                            prevHash = o.optString("prevHash"),
                            entryHash = o.optString("entryHash"),
                            recordedAtUtc = o.optString("recordedAtUtc"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun appendAuditEntry(
        context: Context,
        eval: SpendEvaluationResult,
        enactedUsd: Double,
        obligatedUsd: Double,
    ): List<SpendAuditLogEntry> {
        val existing = loadAuditTrail(context)
        val seq = existing.size + 1
        val prevHash = existing.lastOrNull()?.entryHash ?: GENESIS_HASH
        val hash = computeEntryHash(
            seq = seq,
            entryId = eval.evaluationId,
            programName = eval.programName,
            agencyName = eval.agencyName,
            status = eval.status,
            enactedUsd = enactedUsd,
            obligatedUsd = obligatedUsd,
            flags = eval.flags,
            prevHash = prevHash,
            recordedAtUtc = eval.evaluatedAtUtc,
        )
        val newEntry = SpendAuditLogEntry(
            seq = seq,
            entryId = eval.evaluationId,
            programName = eval.programName,
            agencyName = eval.agencyName,
            status = eval.status,
            enactedUsd = enactedUsd,
            obligatedUsd = obligatedUsd,
            flags = eval.flags,
            prevHash = prevHash,
            entryHash = hash,
            recordedAtUtc = eval.evaluatedAtUtc,
        )
        val updated = existing + newEntry
        val arr = JSONArray().apply {
            updated.forEach { e ->
                put(JSONObject().apply {
                    put("seq", e.seq)
                    put("entryId", e.entryId)
                    put("programName", e.programName)
                    put("agencyName", e.agencyName)
                    put("status", e.status)
                    put("enactedUsd", e.enactedUsd)
                    put("obligatedUsd", e.obligatedUsd)
                    put("flags", JSONArray(e.flags))
                    put("prevHash", e.prevHash)
                    put("entryHash", e.entryHash)
                    put("recordedAtUtc", e.recordedAtUtc)
                })
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_AUDIT_LOG_JSON, arr.toString())
            .apply()
        return updated
    }

    fun verifyAuditChain(entries: List<SpendAuditLogEntry>): SpendChainVerification {
        var expectedPrev = GENESIS_HASH
        for ((index, entry) in entries.withIndex()) {
            val expectedSeq = index + 1
            if (entry.seq != expectedSeq) {
                return SpendChainVerification(false, index, expectedPrev, "Sequence break at index $expectedSeq")
            }
            if (entry.prevHash != expectedPrev) {
                return SpendChainVerification(false, index, expectedPrev, "Prev-hash mismatch at seq=${entry.seq}")
            }
            val recomputed = computeEntryHash(
                seq = entry.seq,
                entryId = entry.entryId,
                programName = entry.programName,
                agencyName = entry.agencyName,
                status = entry.status,
                enactedUsd = entry.enactedUsd,
                obligatedUsd = entry.obligatedUsd,
                flags = entry.flags,
                prevHash = entry.prevHash,
                recordedAtUtc = entry.recordedAtUtc,
            )
            if (entry.entryHash != recomputed) {
                return SpendChainVerification(false, index, expectedPrev, "Tamper detected at seq=${entry.seq}")
            }
            expectedPrev = entry.entryHash
        }
        return SpendChainVerification(
            valid = true,
            checkedCount = entries.size,
            headHash = expectedPrev,
            detail = if (entries.isEmpty()) "Genesis ready (0 entries)" else "Verified ${entries.size} hash-chained link(s)",
        )
    }

    fun generateEnforcementPacket(
        actionType: SpendActionType,
        agencyOrRecipient: String,
        amountAtIssueUsd: Double,
        findingSummary: String,
        citedRules: List<SpendRegulationRule>,
        requesterName: String = "We the People / Anika Public Oversight",
    ): SpendEnforcementPacket {
        val now = nowUtcIso()
        val packetId = "SPKT-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US)
        val ruleLines = citedRules.filter { it.isEnabled }.take(5).joinToString("\n") {
            "  - [${it.code}] ${it.title} (${it.citation}): ${it.remedy}"
        }
        val bodyText = buildString {
            appendLine("${actionType.label.uppercase(Locale.US)}")
            appendLine("Packet ID: $packetId")
            appendLine("Timestamp (UTC): $now")
            appendLine("TO: ${actionType.recipientOffice}")
            appendLine("SUBJECT ENTITY / AGENCY: ${agencyOrRecipient.ifBlank { "Unspecified Federal Agency" }}")
            appendLine("AMOUNT AT ISSUE: ${formatUsd(amountAtIssueUsd)}")
            appendLine()
            appendLine("CONSTITUTIONAL & STATUTORY AUTHORITY:")
            appendLine(CONSTITUTIONAL_ANCHOR)
            appendLine()
            appendLine("PUBLIC SPENDING REGULATION FINDINGS:")
            appendLine(findingSummary.ifBlank { "Variance / procurement concentration / disclosure audit triggered." })
            appendLine()
            appendLine("GOVERNING SPENDING RULES & DEMANDED REMEDIES:")
            appendLine(ruleLines)
            appendLine()
            appendLine("DEMANDED ACTION:")
            when (actionType) {
                SpendActionType.GAO_FRAUDNET -> appendLine("Audit obligations under 31 U.S.C. § 716 & § 1341, freeze unverified outlays, and report findings to Congress.")
                SpendActionType.AGENCY_IG -> appendLine("Open Inspector General spend audit under 5 U.S.C. § 406 and verify Anti-Deficiency compliance.")
                SpendActionType.FOIA_LINE_ITEM -> appendLine("Pursuant to 5 U.S.C. § 552 and U.S. Const. Art. I, § 9, cl. 7, produce unredacted line-item obligations and J&A files within 20 business days.")
                SpendActionType.CONGRESSIONAL_PETITION -> appendLine("Pursuant to Amendment I (Right to Petition), investigate budget overrun and rescind unobligated surplus balances.")
            }
            appendLine()
            appendLine("Submitted by: $requesterName")
        }
        val digest = sha256Hex(bodyText)
        return SpendEnforcementPacket(
            packetId = packetId,
            actionType = actionType,
            agencyOrRecipient = agencyOrRecipient,
            amountAtIssueUsd = amountAtIssueUsd,
            documentText = bodyText,
            sha256Digest = digest,
            createdAtUtc = now,
        )
    }

    fun loadSavedPackets(context: Context): List<SpendEnforcementPacket> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PACKETS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val type = runCatching { SpendActionType.valueOf(o.optString("actionType")) }
                        .getOrDefault(SpendActionType.GAO_FRAUDNET)
                    add(
                        SpendEnforcementPacket(
                            packetId = o.optString("packetId"),
                            actionType = type,
                            agencyOrRecipient = o.optString("agencyOrRecipient"),
                            amountAtIssueUsd = o.optDouble("amountAtIssueUsd"),
                            documentText = o.optString("documentText"),
                            sha256Digest = o.optString("sha256Digest"),
                            createdAtUtc = o.optString("createdAtUtc"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun savePacket(context: Context, packet: SpendEnforcementPacket): List<SpendEnforcementPacket> {
        val updated = (listOf(packet) + loadSavedPackets(context)).take(50)
        val arr = JSONArray().apply {
            updated.forEach { p ->
                put(JSONObject().apply {
                    put("packetId", p.packetId)
                    put("actionType", p.actionType.name)
                    put("agencyOrRecipient", p.agencyOrRecipient)
                    put("amountAtIssueUsd", p.amountAtIssueUsd)
                    put("documentText", p.documentText)
                    put("sha256Digest", p.sha256Digest)
                    put("createdAtUtc", p.createdAtUtc)
                })
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PACKETS_JSON, arr.toString())
            .apply()
        return updated
    }

    fun exportDossierBundle(
        rules: List<SpendRegulationRule>,
        auditTrail: List<SpendAuditLogEntry>,
        packets: List<SpendEnforcementPacket>,
    ): SpendDossierBundle {
        val now = nowUtcIso()
        val chainCheck = verifyAuditChain(auditTrail)
        val root = JSONObject().apply {
            put("title", "Anika Government Spend Regulation Dossier")
            put("constitutionalBasis", CONSTITUTIONAL_ANCHOR)
            put("generatedAtUtc", now)
            put("chainVerification", JSONObject().apply {
                put("valid", chainCheck.valid)
                put("checkedCount", chainCheck.checkedCount)
                put("headHash", chainCheck.headHash)
            })
            put("rulesCount", rules.size)
            put("activeRulesCount", rules.count { it.isEnabled })
            put("auditEntriesCount", auditTrail.size)
            put("packetsCount", packets.size)
            put("rules", JSONArray().apply {
                rules.forEach { r ->
                    put(JSONObject().apply {
                        put("code", r.code)
                        put("title", r.title)
                        put("citation", r.citation)
                        put("enabled", r.isEnabled)
                        put("threshold", r.thresholdLabel)
                    })
                }
            })
            put("auditTrail", JSONArray().apply {
                auditTrail.forEach { e ->
                    put(JSONObject().apply {
                        put("seq", e.seq)
                        put("entryId", e.entryId)
                        put("program", e.programName)
                        put("agency", e.agencyName)
                        put("status", e.status)
                        put("enactedUsd", e.enactedUsd)
                        put("obligatedUsd", e.obligatedUsd)
                        put("entryHash", e.entryHash)
                    })
                }
            })
        }
        val json = root.toString(2)
        val digest = sha256Hex(json)
        val html = """
<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"/><title>Government Spend Regulation Dossier</title></head>
<body style="font-family:sans-serif;background:#0b1220;color:#e5eefc;padding:20px;">
<h1>Government Spend Regulation Dossier</h1>
<p>${escapeHtml(CONSTITUTIONAL_ANCHOR)}</p>
<p>Generated: ${escapeHtml(now)} | SHA-256: ${escapeHtml(digest)}</p>
<p>Active Rules: ${rules.count { it.isEnabled }} / ${rules.size} | Audit Trail Entries: ${auditTrail.size} (Chain Valid: ${chainCheck.valid}) | Enforcement Packets: ${packets.size}</p>
</body></html>
        """.trimIndent()
        return SpendDossierBundle(json, html, digest, now)
    }

    private fun computeEntryHash(
        seq: Int,
        entryId: String,
        programName: String,
        agencyName: String,
        status: String,
        enactedUsd: Double,
        obligatedUsd: Double,
        flags: List<String>,
        prevHash: String,
        recordedAtUtc: String,
    ): String = sha256Hex(
        "$seq|$entryId|$programName|$agencyName|$status|$enactedUsd|$obligatedUsd|${flags.joinToString(",")}|$prevHash|$recordedAtUtc",
    )

    fun formatUsd(amount: Double): String =
        NumberFormat.getCurrencyInstance(Locale.US).apply {
            maximumFractionDigits = 0
        }.format(amount)

    private fun escapeHtml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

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
