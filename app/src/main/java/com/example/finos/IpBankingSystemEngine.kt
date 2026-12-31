package com.example.finos

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID
import kotlin.math.pow

private const val IP_BANK_PREFS = "anika_ip_banking_system"
private const val KEY_IP_BANK_CONTROLS = "ip_bank_controls_json"
private const val KEY_IP_TERM_SHEETS = "ip_bank_term_sheets_json"

const val IP_BANK_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class IpBankAssetClass(
    val label: String,
    val typicalLtvMinPct: Double,
    val typicalLtvMaxPct: Double,
    val defaultRoyaltyRatePct: Double,
    val requiresUscoRecordation: Boolean,
    val requiresUsptoRecordation: Boolean,
    val federalCitation: String,
    val perfectionSummary: String,
) {
    MUSIC_CATALOG(
        label = "Music Catalog / Masters",
        typicalLtvMinPct = 40.0,
        typicalLtvMaxPct = 65.0,
        defaultRoyaltyRatePct = 18.0,
        requiresUscoRecordation = true,
        requiresUsptoRecordation = false,
        federalCitation = "17 U.S.C. § 205 + UCC Art. 9",
        perfectionSummary = "USCO recordation (PA/SR copyrights) + UCC-1 (royalty accounts) + Distributor/PRO Letter of Direction (LOD).",
    ),
    REGISTERED_COPYRIGHT(
        label = "Registered Copyright",
        typicalLtvMinPct = 35.0,
        typicalLtvMaxPct = 55.0,
        defaultRoyaltyRatePct = 12.0,
        requiresUscoRecordation = true,
        requiresUsptoRecordation = false,
        federalCitation = "17 U.S.C. § 205",
        perfectionSummary = "MANDATORY U.S. Copyright Office recordation (state UCC-1 alone risks preemption/invalidation in bankruptcy) + UCC-1 for receivables.",
    ),
    UNREGISTERED_COPYRIGHT(
        label = "Unregistered Copyright",
        typicalLtvMinPct = 15.0,
        typicalLtvMaxPct = 30.0,
        defaultRoyaltyRatePct = 8.0,
        requiresUscoRecordation = false,
        requiresUsptoRecordation = false,
        federalCitation = "UCC § 9-310",
        perfectionSummary = "State UCC-1 financing statement (general intangibles). Register promptly with USCO to unlock higher institutional LTV.",
    ),
    PATENT(
        label = "Patent Portfolio",
        typicalLtvMinPct = 20.0,
        typicalLtvMaxPct = 45.0,
        defaultRoyaltyRatePct = 6.0,
        requiresUscoRecordation = false,
        requiresUsptoRecordation = true,
        federalCitation = "35 U.S.C. § 261 + UCC § 9-310",
        perfectionSummary = "DUAL PERFECTION: State UCC-1 (against lien creditors/bankruptcy) + USPTO Assignment Center recordation within 3 months (against BFP).",
    ),
    TRADEMARK(
        label = "Trademark / Brand",
        typicalLtvMinPct = 25.0,
        typicalLtvMaxPct = 50.0,
        defaultRoyaltyRatePct = 5.0,
        requiresUscoRecordation = false,
        requiresUsptoRecordation = true,
        federalCitation = "15 U.S.C. § 1060 + UCC § 9-310",
        perfectionSummary = "State UCC-1 legally perfects under Lanham Act; USPTO recordation strongly recommended as best practice against bona fide purchasers.",
    ),
    SOFTWARE_CODEBASE(
        label = "Software / SaaS Codebase",
        typicalLtvMinPct = 25.0,
        typicalLtvMaxPct = 45.0,
        defaultRoyaltyRatePct = 10.0,
        requiresUscoRecordation = true,
        requiresUsptoRecordation = false,
        federalCitation = "17 U.S.C. § 205 + UCC § 9-310",
        perfectionSummary = "USCO recordation (if registered) + State UCC-1 (general intangibles/accounts) + source-code escrow & access-control agreement.",
    ),
    TRADE_SECRET(
        label = "Trade Secret / Formula",
        typicalLtvMinPct = 10.0,
        typicalLtvMaxPct = 25.0,
        defaultRoyaltyRatePct = 7.0,
        requiresUscoRecordation = false,
        requiresUsptoRecordation = false,
        federalCitation = "DTSA 18 U.S.C. § 1836 + UCC § 9-310",
        perfectionSummary = "State UCC-1 filing + strict NDA/trade-secret escrow vault (do not publicly disclose secret contents in UCC-1 collateral text).",
    ),
}

data class IpYearlyCashFlow(
    val year: Int,
    val attributableRevenueUsd: Double,
    val afterTaxRoyaltySavingsUsd: Double,
    val presentValueUsd: Double,
)

data class IpValuationResult(
    val assetClass: IpBankAssetClass,
    val indicatedFairValueUsd: Double,
    val conservativeLtvPct: Double,
    val maxBankableLoanUsd: Double,
    val yearlyFlows: List<IpYearlyCashFlow>,
    val waccPct: Double,
    val royaltyRatePct: Double,
    val usefulLifeYears: Int,
    val valuationSha256: String,
)

data class RoyaltyWaterfallResult(
    val principalUsd: Double,
    val annualRatePct: Double,
    val termMonths: Int,
    val monthlyPaymentUsd: Double,
    val annualDebtServiceUsd: Double,
    val expectedAnnualRoyaltyUsd: Double,
    val dscrRatio: Double,
    val dscrRating: String,
    val monthlyServicingFeeUsd: Double,
    val monthlyInterestUsd: Double,
    val monthlyPrincipalUsd: Double,
    val monthlyReserveSweepUsd: Double,
    val monthlyBorrowerResidualUsd: Double,
    val waterfallSha256: String,
)

data class DualPerfectionAuditResult(
    val assetClass: IpBankAssetClass,
    val ucc1Filed: Boolean,
    val uscoRecorded: Boolean,
    val usptoRecorded: Boolean,
    val proLockboxLodExecuted: Boolean,
    val isFullyPerfected: Boolean,
    val riskRating: String,
    val missingSteps: List<String>,
    val recommendation: String,
    val auditSha256: String,
)

enum class IpBankControlStatus(val label: String) {
    PENDING("PENDING"),
    PASS("PASS"),
    DEFICIENT("DEFICIENT"),
}

data class IpBankControl(
    val id: String,
    val title: String,
    val standard: String,
    val requirement: String,
    val status: IpBankControlStatus,
    val updatedAtUtc: String,
)

data class IpTermSheetRecord(
    val index: Int,
    val id: String,
    val title: String,
    val assetClass: IpBankAssetClass,
    val fairValueUsd: Double,
    val maxLoanUsd: Double,
    val proposedFacilityUsd: Double,
    val dscrRatio: Double,
    val perfectionStatus: String,
    val createdAtUtc: String,
    val prevHash: String,
    val entryHash: String,
)

data class OfficialIpBankingLink(
    val title: String,
    val subtitle: String,
    val url: String,
)

object IpBankingSystemEngine {

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    val officialLinks: List<OfficialIpBankingLink> = listOf(
        OfficialIpBankingLink(
            title = "WIPO — Intellectual Property Finance",
            subtitle = "Global IP-backed lending guides, valuation standards & toolkits",
            url = "https://www.wipo.int/en/web/ip-finance",
        ),
        OfficialIpBankingLink(
            title = "U.S. Copyright Office Recordation System",
            subtitle = "Mandatory federal security-interest recordation for registered copyrights",
            url = "https://www.copyright.gov/recordation/",
        ),
        OfficialIpBankingLink(
            title = "USPTO Assignment Center",
            subtitle = "Record patent (35 U.S.C. § 261) and trademark security agreements",
            url = "https://assignmentcenter.uspto.gov/",
        ),
        OfficialIpBankingLink(
            title = "17 U.S.C. § 205 — Copyright Recordation Statute",
            subtitle = "Federal constructive notice & priority rule for registered copyrights",
            url = "https://www.law.cornell.edu/uscode/text/17/205",
        ),
        OfficialIpBankingLink(
            title = "35 U.S.C. § 261 — Patent Ownership & Assignments",
            subtitle = "3-month federal recordation window against subsequent bona fide purchasers",
            url = "https://www.law.cornell.edu/uscode/text/35/261",
        ),
    )

    // -------------------------------------------------------------------------
    // 1. ISO 10668 / WIPO Relief-from-Royalty DCF Valuation Engine
    // -------------------------------------------------------------------------

    fun calculateReliefFromRoyalty(
        assetClass: IpBankAssetClass,
        annualAttributableRevenueUsd: Double,
        royaltyRatePct: Double,
        usefulLifeYears: Int,
        growthRatePct: Double,
        taxRatePct: Double,
        waccDiscountRatePct: Double,
        obsolescenceHaircutPct: Double,
    ): IpValuationResult {
        val baseRev = annualAttributableRevenueUsd.coerceAtLeast(0.0)
        val rRate = royaltyRatePct.coerceIn(0.1, 60.0) / 100.0
        val life = usefulLifeYears.coerceIn(1, 20)
        val g = growthRatePct.coerceIn(-30.0, 50.0) / 100.0
        val tax = taxRatePct.coerceIn(0.0, 50.0) / 100.0
        val wacc = waccDiscountRatePct.coerceIn(1.0, 45.0) / 100.0
        val obs = obsolescenceHaircutPct.coerceIn(0.0, 80.0) / 100.0

        val flows = mutableListOf<IpYearlyCashFlow>()
        var sumPv = 0.0
        for (yr in 1..life) {
            val rev = baseRev * (1.0 + g).pow(yr.toDouble())
            val preTaxRoyalty = rev * rRate
            val afterTaxRoyalty = preTaxRoyalty * (1.0 - tax)
            val pv = afterTaxRoyalty / (1.0 + wacc).pow(yr.toDouble())
            sumPv += pv
            flows.add(IpYearlyCashFlow(yr, rev, afterTaxRoyalty, pv))
        }

        val fairValue = sumPv * (1.0 - obs)
        val conservativeLtv = assetClass.typicalLtvMinPct
        val maxLoan = fairValue * (conservativeLtv / 100.0)
        val canonical = "IP_VAL|${assetClass.name}|${fmt2(fairValue)}|${fmt2(maxLoan)}|$life|${fmt2(wacc * 100)}|${fmt2(rRate * 100)}"
        return IpValuationResult(
            assetClass = assetClass,
            indicatedFairValueUsd = fairValue,
            conservativeLtvPct = conservativeLtv,
            maxBankableLoanUsd = maxLoan,
            yearlyFlows = flows,
            waccPct = wacc * 100.0,
            royaltyRatePct = rRate * 100.0,
            usefulLifeYears = life,
            valuationSha256 = sha256Hex(canonical),
        )
    }

    // -------------------------------------------------------------------------
    // 2. Royalty-Backed Credit Facility & Cash-Sweep Waterfall Simulator
    // -------------------------------------------------------------------------

    fun calculateRoyaltyFacilityWaterfall(
        principalUsd: Double,
        annualInterestRatePct: Double,
        termMonths: Int,
        expectedAnnualRoyaltyUsd: Double,
        servicingFeePctOfRoyalty: Double,
        reserveSweepPctOfExcess: Double,
    ): RoyaltyWaterfallResult {
        val p = principalUsd.coerceAtLeast(0.0)
        val rAnnual = annualInterestRatePct.coerceIn(0.0, 35.0) / 100.0
        val months = termMonths.coerceIn(6, 240)
        val rMonthly = rAnnual / 12.0

        val monthlyPmt = when {
            p <= 0.0 -> 0.0
            rMonthly == 0.0 -> p / months
            else -> p * (rMonthly * (1.0 + rMonthly).pow(months)) / ((1.0 + rMonthly).pow(months) - 1.0)
        }
        val annualDebtService = monthlyPmt * 12.0
        val annualRoyalty = expectedAnnualRoyaltyUsd.coerceAtLeast(0.0)
        val monthlyRoyalty = annualRoyalty / 12.0
        val feePct = servicingFeePctOfRoyalty.coerceIn(0.0, 20.0) / 100.0
        val sweepPct = reserveSweepPctOfExcess.coerceIn(0.0, 100.0) / 100.0

        val servicingFee = monthlyRoyalty * feePct
        val netAvailableForDebt = (monthlyRoyalty - servicingFee).coerceAtLeast(0.0)
        val dscr = if (annualDebtService <= 0.0) 0.0 else (netAvailableForDebt * 12.0) / annualDebtService

        val rating = when {
            annualDebtService <= 0.0 -> "N/A"
            dscr >= 1.50 -> "STRONG (>= 1.50x)"
            dscr >= 1.20 -> "ADEQUATE (1.20x-1.49x)"
            dscr >= 1.00 -> "WATCHLIST (1.00x-1.19x)"
            else -> "DEFICIENT (< 1.00x)"
        }

        val month1Interest = p * rMonthly
        val paidInterest = month1Interest.coerceAtMost(netAvailableForDebt)
        val afterInterest = (netAvailableForDebt - paidInterest).coerceAtLeast(0.0)
        val scheduledPrincipal = (monthlyPmt - month1Interest).coerceAtLeast(0.0)
        val paidPrincipal = scheduledPrincipal.coerceAtMost(afterInterest)
        val excess = (afterInterest - paidPrincipal).coerceAtLeast(0.0)
        val reserveSweep = excess * sweepPct
        val residual = excess - reserveSweep

        val canonical = "IP_WF|${fmt2(p)}|${fmt2(rAnnual * 100)}|$months|${fmt2(annualRoyalty)}|${fmt2(dscr)}"
        return RoyaltyWaterfallResult(
            principalUsd = p,
            annualRatePct = rAnnual * 100.0,
            termMonths = months,
            monthlyPaymentUsd = monthlyPmt,
            annualDebtServiceUsd = annualDebtService,
            expectedAnnualRoyaltyUsd = annualRoyalty,
            dscrRatio = dscr,
            dscrRating = rating,
            monthlyServicingFeeUsd = servicingFee,
            monthlyInterestUsd = paidInterest,
            monthlyPrincipalUsd = paidPrincipal,
            monthlyReserveSweepUsd = reserveSweep,
            monthlyBorrowerResidualUsd = residual,
            waterfallSha256 = sha256Hex(canonical),
        )
    }

    // -------------------------------------------------------------------------
    // 3. Dual Perfection (UCC-1 vs. USCO / USPTO) Audit Engine
    // -------------------------------------------------------------------------

    fun evaluateDualPerfection(
        assetClass: IpBankAssetClass,
        ucc1Filed: Boolean,
        uscoRecorded: Boolean,
        usptoRecorded: Boolean,
        proLockboxLodExecuted: Boolean,
    ): DualPerfectionAuditResult {
        val missing = mutableListOf<String>()
        if (!ucc1Filed) {
            missing.add("State UCC-1 financing statement (covers general intangibles, accounts receivable & unregistered rights).")
        }
        if (assetClass.requiresUscoRecordation && !uscoRecorded) {
            missing.add("U.S. Copyright Office (USCO) recordation under 17 U.S.C. § 205 (CRITICAL: prevents federal preemption gap in bankruptcy).")
        }
        if (assetClass.requiresUsptoRecordation && !usptoRecorded) {
            missing.add("USPTO Assignment Center recordation (${assetClass.federalCitation}) to provide constructive notice against bona fide purchasers.")
        }
        if (assetClass == IpBankAssetClass.MUSIC_CATALOG && !proLockboxLodExecuted) {
            missing.add("Executed PRO/Distributor Letter of Direction (LOD) redirecting royalty payouts to lender lockbox.")
        }

        val perfected = missing.isEmpty()
        val risk = when {
            perfected -> "FULLY_PERFECTED"
            assetClass.requiresUscoRecordation && !uscoRecorded -> "HIGH_PREEMPTION_RISK"
            !ucc1Filed -> "UNPERFECTED_LIEN_RISK"
            else -> "PARTIAL_PERFECTION_GAP"
        }

        val rec = if (perfected) {
            "Dual-perfection stack verified for ${assetClass.label}. Retain stamped filing acknowledgments in collateral vault."
        } else {
            "Complete ${missing.size} missing perfection step(s) before funding facility under ${assetClass.federalCitation}."
        }
        val canonical = "IP_PERF|${assetClass.name}|$ucc1Filed|$uscoRecorded|$usptoRecorded|$proLockboxLodExecuted|$risk"
        return DualPerfectionAuditResult(
            assetClass = assetClass,
            ucc1Filed = ucc1Filed,
            uscoRecorded = uscoRecorded,
            usptoRecorded = usptoRecorded,
            proLockboxLodExecuted = proLockboxLodExecuted,
            isFullyPerfected = perfected,
            riskRating = risk,
            missingSteps = missing,
            recommendation = rec,
            auditSha256 = sha256Hex(canonical),
        )
    }

    // -------------------------------------------------------------------------
    // 4. IP Banking Due Diligence Checklist (Persisted)
    // -------------------------------------------------------------------------

    fun defaultControls(): List<IpBankControl> {
        val now = nowIso()
        return listOf(
            IpBankControl("ipb_chain_title", "Chain-of-Title & Assignments", "WIPO / Copyright Act", "Verified uninterrupted creator-to-borrower assignments & work-made-for-hire deeds.", IpBankControlStatus.PENDING, now),
            IpBankControl("ipb_dual_perfection", "Dual Perfection (UCC-1 + USCO/USPTO)", "17 U.S.C. § 205 / 35 U.S.C. § 261", "Stamped filings across state SOS and applicable federal IP registries.", IpBankControlStatus.PENDING, now),
            IpBankControl("ipb_iso10668", "ISO 10668 Independent Appraisal", "ISO 10668 / IVS 210", "Documented Relief-from-Royalty or Income Approach valuation report.", IpBankControlStatus.PASS, now),
            IpBankControl("ipb_lockbox_lod", "Royalty Lockbox & LOD Executed", "Cash-Control Covenant", "Irrevocable Letter of Direction routing DSP/licensee cash into DACA account.", IpBankControlStatus.PENDING, now),
            IpBankControl("ipb_lien_search", "UCC / USPTO / USCO Lien Search", "Priority Clearance", "Clear federal & state lien search confirming first-priority collateral position.", IpBankControlStatus.PENDING, now),
            IpBankControl("ipb_insurance", "IP Infringement & Key-Creator Insurance", "Risk Mitigation", "Active policy or reserve covering defense/validity/loss of royalty income.", IpBankControlStatus.PENDING, now),
            IpBankControl("ipb_basel_rw", "Bank Capital / Risk-Weight Treatment", "Basel III / OCC / FDIC", "Confirm intangible collateral haircut and supervisory capital disclosure.", IpBankControlStatus.PASS, now),
            IpBankControl("ipb_dscr_covenant", "DSCR & Cure Covenant Monitoring", "Credit Agreement", "Quarterly royalty reporting with 1.20x minimum DSCR trigger and cash sweep.", IpBankControlStatus.PASS, now),
        )
    }

    fun loadControls(context: Context): List<IpBankControl> {
        val raw = context.getSharedPreferences(IP_BANK_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_IP_BANK_CONTROLS, null) ?: return defaultControls()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val status = runCatching { IpBankControlStatus.valueOf(obj.getString("status")) }
                    .getOrDefault(IpBankControlStatus.PENDING)
                IpBankControl(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    standard = obj.optString("standard", "WIPO"),
                    requirement = obj.optString("requirement", ""),
                    status = status,
                    updatedAtUtc = obj.optString("updatedAtUtc", nowIso()),
                )
            }
            if (parsed.isEmpty()) defaultControls() else parsed
        }.getOrDefault(defaultControls())
    }

    fun cycleControlStatus(context: Context, controlId: String): List<IpBankControl> {
        val updated = loadControls(context).map { c ->
            if (c.id == controlId) {
                val next = when (c.status) {
                    IpBankControlStatus.PENDING -> IpBankControlStatus.PASS
                    IpBankControlStatus.PASS -> IpBankControlStatus.DEFICIENT
                    IpBankControlStatus.DEFICIENT -> IpBankControlStatus.PENDING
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
                    put("standard", c.standard)
                    put("requirement", c.requirement)
                    put("status", c.status.name)
                    put("updatedAtUtc", c.updatedAtUtc)
                },
            )
        }
        context.getSharedPreferences(IP_BANK_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_IP_BANK_CONTROLS, arr.toString())
            .apply()
        return updated
    }

    // -------------------------------------------------------------------------
    // 5. Hash-Chained IP Term Sheet Ledger
    // -------------------------------------------------------------------------

    fun computeTermSheetHash(
        index: Int,
        id: String,
        title: String,
        assetClass: IpBankAssetClass,
        fairValueUsd: Double,
        maxLoanUsd: Double,
        proposedFacilityUsd: Double,
        dscrRatio: Double,
        perfectionStatus: String,
        createdAtUtc: String,
        prevHash: String,
    ): String {
        val canonical = listOf(
            "idx=$index",
            "id=$id",
            "title=$title",
            "class=${assetClass.name}",
            "fv=${fmt2(fairValueUsd)}",
            "max=${fmt2(maxLoanUsd)}",
            "fac=${fmt2(proposedFacilityUsd)}",
            "dscr=${fmt2(dscrRatio)}",
            "perf=$perfectionStatus",
            "ts=$createdAtUtc",
            "prev=$prevHash",
        ).joinToString("|")
        return sha256Hex(canonical)
    }

    fun loadTermSheets(context: Context): List<IpTermSheetRecord> {
        val raw = context.getSharedPreferences(IP_BANK_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_IP_TERM_SHEETS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val ac = runCatching { IpBankAssetClass.valueOf(obj.getString("assetClass")) }
                    .getOrDefault(IpBankAssetClass.MUSIC_CATALOG)
                IpTermSheetRecord(
                    index = obj.getInt("index"),
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    assetClass = ac,
                    fairValueUsd = obj.optDouble("fairValueUsd", 0.0),
                    maxLoanUsd = obj.optDouble("maxLoanUsd", 0.0),
                    proposedFacilityUsd = obj.optDouble("proposedFacilityUsd", 0.0),
                    dscrRatio = obj.optDouble("dscrRatio", 0.0),
                    perfectionStatus = obj.optString("perfectionStatus", "UNVERIFIED"),
                    createdAtUtc = obj.optString("createdAtUtc", nowIso()),
                    prevHash = obj.getString("prevHash"),
                    entryHash = obj.getString("entryHash"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveTermSheet(
        context: Context,
        title: String,
        valuation: IpValuationResult,
        waterfall: RoyaltyWaterfallResult,
        perfection: DualPerfectionAuditResult,
    ): List<IpTermSheetRecord> {
        val entries = loadTermSheets(context).toMutableList()
        val index = entries.size
        val prev = entries.lastOrNull()?.entryHash ?: IP_BANK_GENESIS_HASH
        val id = "IPTS-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()
        val cleanTitle = title.trim().ifEmpty { "${valuation.assetClass.label} Term Sheet" }
        val hash = computeTermSheetHash(
            index = index,
            id = id,
            title = cleanTitle,
            assetClass = valuation.assetClass,
            fairValueUsd = valuation.indicatedFairValueUsd,
            maxLoanUsd = valuation.maxBankableLoanUsd,
            proposedFacilityUsd = waterfall.principalUsd,
            dscrRatio = waterfall.dscrRatio,
            perfectionStatus = perfection.riskRating,
            createdAtUtc = ts,
            prevHash = prev,
        )
        entries.add(
            IpTermSheetRecord(
                index = index,
                id = id,
                title = cleanTitle,
                assetClass = valuation.assetClass,
                fairValueUsd = valuation.indicatedFairValueUsd,
                maxLoanUsd = valuation.maxBankableLoanUsd,
                proposedFacilityUsd = waterfall.principalUsd,
                dscrRatio = waterfall.dscrRatio,
                perfectionStatus = perfection.riskRating,
                createdAtUtc = ts,
                prevHash = prev,
                entryHash = hash,
            ),
        )
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("index", e.index)
                    put("id", e.id)
                    put("title", e.title)
                    put("assetClass", e.assetClass.name)
                    put("fairValueUsd", e.fairValueUsd)
                    put("maxLoanUsd", e.maxLoanUsd)
                    put("proposedFacilityUsd", e.proposedFacilityUsd)
                    put("dscrRatio", e.dscrRatio)
                    put("perfectionStatus", e.perfectionStatus)
                    put("createdAtUtc", e.createdAtUtc)
                    put("prevHash", e.prevHash)
                    put("entryHash", e.entryHash)
                },
            )
        }
        context.getSharedPreferences(IP_BANK_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_IP_TERM_SHEETS, arr.toString())
            .apply()
        return entries
    }

    fun verifyTermSheetChain(context: Context): Pair<Boolean, String> {
        val entries = loadTermSheets(context)
        var expectedPrev = IP_BANK_GENESIS_HASH
        for ((i, e) in entries.withIndex()) {
            if (e.index != i || e.prevHash != expectedPrev) {
                return false to "BROKEN LINK at index $i (${e.id})."
            }
            val recomputed = computeTermSheetHash(
                e.index, e.id, e.title, e.assetClass, e.fairValueUsd, e.maxLoanUsd,
                e.proposedFacilityUsd, e.dscrRatio, e.perfectionStatus, e.createdAtUtc, e.prevHash,
            )
            if (recomputed != e.entryHash) {
                return false to "TAMPER DETECTED at index $i (${e.id})."
            }
            expectedPrev = e.entryHash
        }
        return true to "VERIFIED INTACT — ${entries.size} IP term sheet(s) validated."
    }

    private fun fmt2(v: Double): String = String.format(Locale.US, "%.2f", v)
}
