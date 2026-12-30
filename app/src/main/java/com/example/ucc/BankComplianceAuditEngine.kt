package com.example.ucc

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class BankAuditTab(val label: String, val tag: String) {
    BANK_LOOKUP("Bank Lookup", "bank_tab_lookup"),
    PENALTY_CALC("Penalty Calc", "bank_tab_penalty"),
    AUDIT_CHECKLIST("Audit Checklist", "bank_tab_checklist"),
    ENFORCEMENT("Enforcement", "bank_tab_enforcement"),
}

enum class PenaltyStatute(
    val id: String,
    val label: String,
    val citation: String,
    val regulator: String,
    val ruleNote: String,
) {
    FDIA_1818(
        id = "FDIA_1818",
        label = "FDIA § 1818(i)(2)",
        citation = "12 U.S.C. § 1818(i)(2) (2025/2026 inflation-adjusted)",
        regulator = "OCC / FDIC / Federal Reserve",
        ruleNote = "Daily maximums for violations, unsafe/unsound practices, or breaches of fiduciary duty. Tier 3 for institutions is capped at the lesser of \$2,513,215 or 1% of total assets per day.",
    ),
    CFPB_5565(
        id = "CFPB_5565",
        label = "CFPB § 5565(c)",
        citation = "12 U.S.C. § 5565(c) / 12 CFR Part 1083 (eff. Jan 15, 2025)",
        regulator = "Consumer Financial Protection Bureau",
        ruleNote = "Daily maximums for violations of federal consumer financial laws (UDAAP, Reg E, Reg Z, Reg DD, ECOA).",
    ),
    BSA_5321(
        id = "BSA_5321",
        label = "BSA § 5321",
        citation = "31 U.S.C. § 5321 / 31 CFR § 1010.821 (2025/2026)",
        regulator = "FinCEN (U.S. Treasury)",
        ruleNote = "Per-violation Bank Secrecy Act / AML penalties: Single Negligent (\$1,430), Pattern of Negligence (\$111,308), Willful (\$71,545 min – \$286,184 max).",
    ),
}

enum class PenaltyTier(val label: String, val tag: String) {
    TIER_1("Tier 1 / Negligent", "bank_tier_1"),
    TIER_2("Tier 2 / Pattern", "bank_tier_2"),
    TIER_3("Tier 3 / Willful", "bank_tier_3"),
}

enum class BankControlStatus(val label: String) {
    PENDING("Pending"),
    PASS("Pass"),
    DEFICIENCY("Deficiency"),
    NOT_APPLICABLE("N/A"),
}

data class BankControlItem(
    val id: String,
    val code: String,
    val title: String,
    val citation: String,
    val checkGuidance: String,
)

data class BankControlEvaluation(
    val status: BankControlStatus = BankControlStatus.PENDING,
    val evidenceNote: String = "",
)

data class FdicBankRecord(
    val cert: String,
    val name: String,
    val city: String,
    val state: String,
    val bkClass: String,
    val active: Boolean,
    val assetsThousandsUsd: Double,
    val depositsThousandsUsd: Double,
    val equityThousandsUsd: Double,
    val netIncomeThousandsUsd: Double,
    val roa: Double,
    val roe: Double,
    val equityToAssetsPct: Double,
    val screeningTier: String,
    val primaryRegulator: String,
    val regulatorUrl: String,
)

data class FdicLookupResult(
    val success: Boolean,
    val httpStatusCode: Int,
    val requestUrl: String,
    val checkedAtUtc: String,
    val banks: List<FdicBankRecord> = emptyList(),
    val summary: String,
    val errorMessage: String? = null,
)

data class CfpbComplaintRecord(
    val complaintId: String,
    val dateReceived: String,
    val product: String,
    val issue: String,
    val company: String,
    val companyResponse: String,
)

data class CfpbLookupResult(
    val success: Boolean,
    val httpStatusCode: Int,
    val totalMatches: Long,
    val complaints: List<CfpbComplaintRecord> = emptyList(),
    val summary: String,
    val errorMessage: String? = null,
)

data class PenaltyEstimateResult(
    val statute: PenaltyStatute,
    val tier: PenaltyTier,
    val unitLabel: String,
    val unitCount: Int,
    val baseUnitCapUsd: Double,
    val effectiveUnitCapUsd: Double,
    val assetCapApplied: Boolean,
    val estimatedMaxTotalUsd: Double,
    val citationDetail: String,
    val disclaimer: String,
)

data class RegulatorPortalEntry(
    val id: String,
    val agency: String,
    val scope: String,
    val enforcementUrl: String,
    val complaintUrl: String,
)

object BankComplianceAuditEngine {

    const val LEGAL_AUTHORITY_DISCLAIMER =
        "INDEPENDENT OVERSIGHT, AUDIT & STATUTORY PENALTY REFERENCE — Private citizens and apps cannot legally regulate banks or levy binding fines. Only authorized agencies (OCC, FDIC, Federal Reserve, CFPB, FinCEN, and state regulators) may impose Civil Money Penalties. Capital ratios shown here are indicative Call-Report screening proxies, not official supervisory CAMELS ratings."

    // 2025/2026 inflation-adjusted maximums (OMB freeze kept 2025 rates active in 2026)
    const val FDIA_TIER_1_DAILY = 12_567.0
    const val FDIA_TIER_2_DAILY = 62_829.0
    const val FDIA_TIER_3_DAILY_MAX = 2_513_215.0

    const val CFPB_TIER_1_DAILY = 7_217.0
    const val CFPB_TIER_2_DAILY = 36_083.0
    const val CFPB_TIER_3_DAILY = 1_443_275.0

    const val BSA_NEGLIGENT_SINGLE = 1_430.0
    const val BSA_NEGLIGENT_PATTERN = 111_308.0
    const val BSA_WILLFUL_MAX = 286_184.0
    const val BSA_WILLFUL_MIN = 71_545.0

    val auditControls: List<BankControlItem> = listOf(
        BankControlItem("ctl_bsa", "BSA-01", "Bank Secrecy Act & AML Program", "31 U.S.C. § 5318(h); 31 CFR § 1020.210", "Verify written AML controls, CDD/beneficial ownership, CTR/SAR filing timeliness, and independent testing."),
        BankControlItem("ctl_rege", "REG-E", "Electronic Fund Transfers & Error Resolution", "15 U.S.C. § 1693; 12 CFR Part 1005", "Check 10-business-day error investigation, provisional credit, and unauthorized transfer liability limits."),
        BankControlItem("ctl_regz", "REG-Z", "Truth in Lending (APR & Fee Disclosures)", "15 U.S.C. § 1601; 12 CFR Part 1026", "Verify clear APR calculation, finance charge disclosure, and billing dispute rights."),
        BankControlItem("ctl_regcc", "REG-CC", "Funds Availability & Check Holds", "12 U.S.C. § 4001; 12 CFR Part 229", "Verify next-day / statutory hold timelines, exception-hold notices, and interest accrual."),
        BankControlItem("ctl_regdd", "REG-DD", "Truth in Savings (APY & Overdraft)", "12 U.S.C. § 4301; 12 CFR Part 1030", "Verify accurate APY disclosures, fee schedules, and periodic statement transparency."),
        BankControlItem("ctl_ecoa", "ECOA-1", "Fair Lending & Non-Discrimination", "15 U.S.C. § 1691; 12 CFR Part 1002", "Verify adverse action notices within 30 days and prohibition on prohibited-basis discrimination."),
        BankControlItem("ctl_pca", "PCA-01", "Prompt Corrective Action Capital Proxy", "12 U.S.C. § 1831o", "Screen public FDIC equity-to-assets proxy ratio (note: official PCA uses risk-based CET1 & leverage ratios)."),
        BankControlItem("ctl_udaap", "UDAAP", "Unfair, Deceptive, or Abusive Acts", "12 U.S.C. § 5531", "Screen for junk fees, hidden account restrictions, misleading marketing, or blocked redemptions."),
        BankControlItem("ctl_call", "CALL-1", "Public Call Report & Financial Accuracy", "12 U.S.C. § 161 / § 1817", "Reconcile publicly reported assets, deposits, equity, and net income against FDIC BankFind snapshots."),
        BankControlItem("ctl_glba", "GLBA-1", "Data Security & Safeguards Rule", "15 U.S.C. § 6801; 12 CFR Part 30 App. B", "Verify privacy notice delivery, incident response readiness, and breach notification procedures."),
    )

    val regulatorPortals: List<RegulatorPortalEntry> = listOf(
        RegulatorPortalEntry(
            id = "occ",
            agency = "OCC — Office of the Comptroller of the Currency",
            scope = "National banks (`N`) and federal savings associations (`SA` federal).",
            enforcementUrl = "https://www.occ.gov/topics/laws-and-regulations/enforcement-actions/index-enforcement-actions.html",
            complaintUrl = "https://www.helpwithmybank.gov/",
        ),
        RegulatorPortalEntry(
            id = "fdic",
            agency = "FDIC — Federal Deposit Insurance Corporation",
            scope = "State-chartered nonmember banks (`NM`) and state savings banks (`SB`/`SI`).",
            enforcementUrl = "https://orders.fdic.gov/s/",
            complaintUrl = "https://ask.fdic.gov/fdicinformationandsupportcenter/",
        ),
        RegulatorPortalEntry(
            id = "fed",
            agency = "Federal Reserve Board",
            scope = "State-chartered member banks (`SM`) and bank holding companies.",
            enforcementUrl = "https://www.federalreserve.gov/supervisionreg/enforcementactions.htm",
            complaintUrl = "https://forms.federalreserveconsumerhelp.gov/",
        ),
        RegulatorPortalEntry(
            id = "cfpb",
            agency = "CFPB — Consumer Financial Protection Bureau",
            scope = "Consumer financial law enforcement (banks >\$10B assets) & nationwide complaints.",
            enforcementUrl = "https://www.consumerfinance.gov/enforcement/actions/",
            complaintUrl = "https://www.consumerfinance.gov/complaint/",
        ),
        RegulatorPortalEntry(
            id = "fincen",
            agency = "FinCEN — Financial Crimes Enforcement Network",
            scope = "Bank Secrecy Act (BSA) / AML enforcement & whistleblower tips.",
            enforcementUrl = "https://www.fincen.gov/news-room/enforcement-actions",
            complaintUrl = "https://www.fincen.gov/fincen-whistleblower-program",
        ),
        RegulatorPortalEntry(
            id = "csbs",
            agency = "CSBS — State Banking Regulators Directory",
            scope = "All 50 state banking commissioners overseeing state-chartered banks.",
            enforcementUrl = "https://www.csbs.org/state-banking-regulators",
            complaintUrl = "https://www.csbs.org/state-banking-regulators",
        ),
    )

    fun mapRegulatorForClass(bkClass: String): Pair<String, String> = when (bkClass.trim().uppercase(Locale.US)) {
        "N" -> "OCC (National Bank Charter)" to "https://www.helpwithmybank.gov/"
        "SM" -> "Federal Reserve + State Regulator" to "https://forms.federalreserveconsumerhelp.gov/"
        "NM", "SB", "SI", "SL" -> "FDIC + State Regulator" to "https://ask.fdic.gov/fdicinformationandsupportcenter/"
        "SA" -> "OCC (Federal Savings Assoc.)" to "https://www.helpwithmybank.gov/"
        else -> "Verify Charter (FDIC / OCC / Fed / State)" to "https://www.usa.gov/complaints-lender"
    }

    fun classifyEquityProxy(equityToAssetsPct: Double): String = when {
        equityToAssetsPct >= 10.0 -> "Strong Equity Proxy (>=10%)"
        equityToAssetsPct >= 6.0 -> "Adequate Proxy (6%-10%)"
        equityToAssetsPct >= 4.0 -> "Watch Proxy (4%-6%)"
        equityToAssetsPct > 0.0 -> "Thin Equity Alert (<4%)"
        else -> "Unavailable"
    }

    fun buildFdicSearchUrl(query: String): String {
        val clean = query.trim().ifBlank { "Bank" }
        val encoded = URLEncoder.encode(clean, "UTF-8")
        return "https://banks.data.fdic.gov/api/institutions?search=$encoded&filters=ACTIVE:1&fields=CERT,NAME,CITY,STALP,BKCLASS,ACTIVE,ASSET,DEP,EQ,NETINC,ROA,ROE&sort_by=ASSET&sort_order=DESC&limit=8&format=json"
    }

    suspend fun searchFdicBanks(
        query: String,
        transport: UccHttpTransport,
    ): FdicLookupResult {
        val url = buildFdicSearchUrl(query)
        val resp = runCatching {
            transport.get(url, mapOf("Accept" to "application/json", "User-Agent" to "AnikaBankAuditMonitor/1.0"))
        }.getOrElse { err ->
            return FdicLookupResult(
                success = false,
                httpStatusCode = 0,
                requestUrl = url,
                checkedAtUtc = nowUtcIso(),
                summary = "FDIC lookup failed.",
                errorMessage = err.message ?: err.javaClass.simpleName,
            )
        }
        if (resp.statusCode !in 200..299) {
            return FdicLookupResult(
                success = false,
                httpStatusCode = resp.statusCode,
                requestUrl = url,
                checkedAtUtc = nowUtcIso(),
                summary = "FDIC API returned HTTP ${resp.statusCode}.",
                errorMessage = "Upstream HTTP ${resp.statusCode}",
            )
        }
        return parseFdicResponse(resp.body, url, resp.statusCode)
    }

    internal fun parseFdicResponse(body: String, url: String, statusCode: Int): FdicLookupResult {
        return runCatching {
            val dataArr = JSONObject(body).optJSONArray("data") ?: JSONArray()
            val list = buildList {
                for (i in 0 until dataArr.length()) {
                    val obj = dataArr.optJSONObject(i)?.optJSONObject("data") ?: continue
                    val asset = obj.optDouble("ASSET", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val dep = obj.optDouble("DEP", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val eq = obj.optDouble("EQ", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val netInc = obj.optDouble("NETINC", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val roa = obj.optDouble("ROA", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val roe = obj.optDouble("ROE", 0.0).takeIf { !it.isNaN() } ?: 0.0
                    val eqRatio = if (asset > 0.0) (eq / asset) * 100.0 else 0.0
                    val bkClass = obj.optString("BKCLASS").ifBlank { "UNK" }
                    val (regName, regUrl) = mapRegulatorForClass(bkClass)
                    add(
                        FdicBankRecord(
                            cert = obj.opt("CERT")?.toString().orEmpty(),
                            name = obj.optString("NAME").ifBlank { "Unnamed Institution" },
                            city = obj.optString("CITY"),
                            state = obj.optString("STALP"),
                            bkClass = bkClass,
                            active = obj.optInt("ACTIVE", 1) == 1,
                            assetsThousandsUsd = asset,
                            depositsThousandsUsd = dep,
                            equityThousandsUsd = eq,
                            netIncomeThousandsUsd = netInc,
                            roa = roa,
                            roe = roe,
                            equityToAssetsPct = eqRatio,
                            screeningTier = classifyEquityProxy(eqRatio),
                            primaryRegulator = regName,
                            regulatorUrl = regUrl,
                        ),
                    )
                }
            }
            FdicLookupResult(
                success = true,
                httpStatusCode = statusCode,
                requestUrl = url,
                checkedAtUtc = nowUtcIso(),
                banks = list,
                summary = "Found ${list.size} active FDIC-insured institution(s).",
            )
        }.getOrElse { err ->
            FdicLookupResult(
                success = false,
                httpStatusCode = statusCode,
                requestUrl = url,
                checkedAtUtc = nowUtcIso(),
                summary = "Could not parse FDIC JSON response.",
                errorMessage = err.message,
            )
        }
    }

    suspend fun searchCfpbComplaints(
        bankName: String,
        transport: UccHttpTransport,
    ): CfpbLookupResult {
        val encoded = URLEncoder.encode(bankName.trim().ifBlank { "bank" }, "UTF-8")
        val url = "https://www.consumerfinance.gov/data-research/consumer-complaints/search/api/v1/?search_term=$encoded&size=5&sort=created_date_desc"
        val resp = runCatching {
            transport.get(url, mapOf("Accept" to "application/json", "User-Agent" to "AnikaBankAuditMonitor/1.0"))
        }.getOrElse { err ->
            return CfpbLookupResult(
                success = false,
                httpStatusCode = 0,
                totalMatches = 0L,
                summary = "CFPB complaint lookup failed.",
                errorMessage = err.message ?: err.javaClass.simpleName,
            )
        }
        if (resp.statusCode !in 200..299) {
            return CfpbLookupResult(
                success = false,
                httpStatusCode = resp.statusCode,
                totalMatches = 0L,
                summary = "CFPB API returned HTTP ${resp.statusCode}.",
                errorMessage = "Upstream HTTP ${resp.statusCode}",
            )
        }
        return parseCfpbResponse(resp.body, resp.statusCode)
    }

    internal fun parseCfpbResponse(body: String, statusCode: Int): CfpbLookupResult {
        return runCatching {
            val hitsObj = JSONObject(body).optJSONObject("hits") ?: JSONObject()
            val totalRaw = hitsObj.opt("total")
            val total = when (totalRaw) {
                is JSONObject -> totalRaw.optLong("value", 0L)
                is Number -> totalRaw.toLong()
                null -> 0L
                else -> 0L
            }
            val arr = hitsObj.optJSONArray("hits") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val src = arr.optJSONObject(i)?.optJSONObject("_source") ?: continue
                    add(
                        CfpbComplaintRecord(
                            complaintId = src.opt("complaint_id")?.toString().orEmpty(),
                            dateReceived = src.optString("date_received").take(10),
                            product = src.optString("product"),
                            issue = src.optString("issue"),
                            company = src.optString("company"),
                            companyResponse = src.optString("company_response"),
                        ),
                    )
                }
            }
            CfpbLookupResult(
                success = true,
                httpStatusCode = statusCode,
                totalMatches = total,
                complaints = list,
                summary = "Matched $total public CFPB complaint(s) (showing latest ${list.size}).",
            )
        }.getOrElse { err ->
            CfpbLookupResult(
                success = false,
                httpStatusCode = statusCode,
                totalMatches = 0L,
                summary = "Could not parse CFPB response.",
                errorMessage = err.message,
            )
        }
    }

    fun computePenaltyEstimate(
        statute: PenaltyStatute,
        tier: PenaltyTier,
        unitCount: Int,
        institutionTotalAssetsUsd: Double? = null,
    ): PenaltyEstimateResult {
        val safeUnits = unitCount.coerceIn(1, 3650)
        val unitLabel = if (statute == PenaltyStatute.BSA_5321) "violations" else "days"
        val baseCap = when (statute) {
            PenaltyStatute.FDIA_1818 -> when (tier) {
                PenaltyTier.TIER_1 -> FDIA_TIER_1_DAILY
                PenaltyTier.TIER_2 -> FDIA_TIER_2_DAILY
                PenaltyTier.TIER_3 -> FDIA_TIER_3_DAILY_MAX
            }
            PenaltyStatute.CFPB_5565 -> when (tier) {
                PenaltyTier.TIER_1 -> CFPB_TIER_1_DAILY
                PenaltyTier.TIER_2 -> CFPB_TIER_2_DAILY
                PenaltyTier.TIER_3 -> CFPB_TIER_3_DAILY
            }
            PenaltyStatute.BSA_5321 -> when (tier) {
                PenaltyTier.TIER_1 -> BSA_NEGLIGENT_SINGLE
                PenaltyTier.TIER_2 -> BSA_NEGLIGENT_PATTERN
                PenaltyTier.TIER_3 -> BSA_WILLFUL_MAX
            }
        }

        val onePercentAssets = institutionTotalAssetsUsd?.takeIf { it > 0.0 }?.times(0.01)
        val assetCapApplied = statute == PenaltyStatute.FDIA_1818 &&
            tier == PenaltyTier.TIER_3 &&
            onePercentAssets != null &&
            onePercentAssets < baseCap

        val effectiveCap = if (assetCapApplied) onePercentAssets else baseCap
        val total = effectiveCap * safeUnits

        val detail = buildString {
            append("${statute.citation} · ${tier.label}")
            if (assetCapApplied) {
                append(" · 1%-of-assets cap applied (${formatUsd(effectiveCap)}/day < ${formatUsd(baseCap)}/day)")
            } else if (statute == PenaltyStatute.BSA_5321 && tier == PenaltyTier.TIER_3) {
                append(" · Willful range floor ${formatUsd(BSA_WILLFUL_MIN)} to max ${formatUsd(BSA_WILLFUL_MAX)}/violation")
            }
        }

        return PenaltyEstimateResult(
            statute = statute,
            tier = tier,
            unitLabel = unitLabel,
            unitCount = safeUnits,
            baseUnitCapUsd = baseCap,
            effectiveUnitCapUsd = effectiveCap,
            assetCapApplied = assetCapApplied,
            estimatedMaxTotalUsd = total,
            citationDetail = detail,
            disclaimer = "Statutory maximum reference estimate only. Only authorized federal/state regulators may assess Civil Money Penalties after notice and hearing procedures.",
        )
    }

    fun exportReferralPacket(
        bankName: String,
        fdicCert: String,
        primaryRegulator: String,
        evaluations: Map<String, BankControlEvaluation>,
        penaltyEstimate: PenaltyEstimateResult?,
    ): String {
        val body = buildString {
            appendLine(LEGAL_AUTHORITY_DISCLAIMER)
            appendLine("========================================")
            appendLine("BANKING COMPLIANCE AUDIT & REGULATORY REFERRAL DRAFT")
            appendLine("Timestamp (UTC): ${nowUtcIso()}")
            appendLine("Institution: ${bankName.ifBlank { "Unspecified Institution" }}")
            if (fdicCert.isNotBlank()) appendLine("FDIC Cert #: $fdicCert")
            if (primaryRegulator.isNotBlank()) appendLine("Primary Regulator Route: $primaryRegulator")
            appendLine("----------------------------------------")
            val deficiencies = auditControls.filter { evaluations[it.id]?.status == BankControlStatus.DEFICIENCY }
            appendLine("CONTROL SUMMARY: ${deficiencies.size} flagged deficiency / ${auditControls.size} total controls")
            auditControls.forEach { ctl ->
                val eval = evaluations[ctl.id] ?: BankControlEvaluation()
                appendLine("[${eval.status.label.uppercase(Locale.US)}] ${ctl.code} — ${ctl.title} (${ctl.citation})")
                if (eval.evidenceNote.isNotBlank()) {
                    appendLine("  Evidence Note: ${eval.evidenceNote.trim()}")
                }
            }
            if (penaltyEstimate != null) {
                appendLine("----------------------------------------")
                appendLine("STATUTORY PENALTY REFERENCE (${penaltyEstimate.statute.label})")
                appendLine("Tier: ${penaltyEstimate.tier.label}")
                appendLine("Exposure Estimate: ${formatUsd(penaltyEstimate.estimatedMaxTotalUsd)} (${penaltyEstimate.unitCount} ${penaltyEstimate.unitLabel} @ ${formatUsd(penaltyEstimate.effectiveUnitCapUsd)})")
                appendLine("Note: ${penaltyEstimate.disclaimer}")
            }
            appendLine("========================================")
        }.trim()
        val hash = sha256Hex(body)
        return "$body\nSHA-256 Digest: $hash"
    }

    fun formatUsd(amount: Double): String {
        val fmt = NumberFormat.getCurrencyInstance(Locale.US)
        fmt.maximumFractionDigits = 0
        return fmt.format(amount)
    }

    fun formatMillionsFromThousands(thousands: Double): String {
        return when {
            thousands >= 1_000_000.0 -> String.format(Locale.US, "\$%.2fB", thousands / 1_000_000.0)
            thousands >= 1_000.0 -> String.format(Locale.US, "\$%.1fM", thousands / 1_000.0)
            else -> String.format(Locale.US, "\$%.0fK", thousands)
        }
    }

    internal fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    internal fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}
