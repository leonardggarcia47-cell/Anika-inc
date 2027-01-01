package com.example.finos

import android.content.Context
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.OkHttpConnectionTransport
import com.example.bridge.sha256Hex
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.tokenization.TokenStandardSpec
import com.example.wallet.BASE_MAINNET_CHAIN_ID
import com.example.wallet.BaseIpRoyaltyContractEngine
import com.example.wallet.GoogleWeeklySettlementEngine
import com.example.wallet.LeonardGarciaRegistry
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID

private const val TOK_SO_FED_PREFS = "anika_tok_so_fed_v1"
private const val KEY_SO_ORDERS = "so_standing_orders_json"
private const val KEY_TOK_FED_AUDIT_CHAIN = "tok_so_fed_audit_chain_json"
const val TOK_SO_FED_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class SoCadence(val label: String) {
    DAILY("Daily Sweep"),
    WEEKLY("Weekly Settlement"),
    MONTHLY("Monthly Allocation"),
}

enum class SoTargetRail(val label: String, val mappedTool: AutoBankToolKind) {
    TREASURY_SWEEP("Internal Treasury Sweep", AutoBankToolKind.WRITE_TREASURY_LIQUIDITY_SWEEP),
    FEDNOW_PACS008("FedNow ISO 20022 Instant", AutoBankToolKind.WRITE_FEDNOW_ISO20022_STAGE),
    NACHA_ACH("NACHA ACH Royalty Batch", AutoBankToolKind.WRITE_NACHA_ACH_ROYALTY_BATCH),
    BASE_8453_USDC("Base 8453 USDC Creator Drip", AutoBankToolKind.WRITE_BASE_8453_USDC_INTENT),
}

enum class SoSecurityOfferingRegime(
    val label: String,
    val secFilingRef: String,
    val accreditedOnly: Boolean,
    val summary: String,
) {
    REG_D_506C(
        label = "Reg D Rule 506(c)",
        secFilingRef = "17 C.F.R. § 230.506(c) • Form D",
        accreditedOnly = true,
        summary = "General solicitation permitted; requires verified accredited investors + 12-month Rule 144 legend.",
    ),
    REG_D_506B(
        label = "Reg D Rule 506(b)",
        secFilingRef = "17 C.F.R. § 230.506(b) • Form D",
        accreditedOnly = false,
        summary = "No general solicitation; unlimited accredited + up to 35 sophisticated non-accredited investors.",
    ),
    REG_CF(
        label = "Regulation Crowdfunding (Reg CF)",
        secFilingRef = "17 C.F.R. Part 227 • Form C",
        accreditedOnly = false,
        summary = "Up to \$5M/12mo raised via FINRA-registered funding portal with investor cap tiers.",
    ),
    REG_A_TIER2(
        label = "Regulation A+ Tier 2",
        secFilingRef = "17 C.F.R. § 230.251 • Form 1-A",
        accreditedOnly = false,
        summary = "Up to \$75M/12mo SEC-qualified mini-IPO with audited financials & blue-sky preemption.",
    ),
    NON_SECURITY_IP_LICENSE(
        label = "Pure IP License / Utility (Non-Security)",
        secFilingRef = "17 U.S.C. § 204(a) • UCC Art. 12 CER",
        accreditedOnly = false,
        summary = "Consumptive IP access / non-pooled license receipt without passive profit-expectation pooling.",
    ),
}

data class TokenCapAllocationLine(
    val bucketLabel: String,
    val shareBps: Int,
    val tokenUnits: Long,
    val impliedValueUsd: Double,
)

data class TokenCapTableResult(
    val assetTitle: String,
    val tokenSymbol: String,
    val standard: TokenStandardSpec,
    val totalSupply: Long,
    val valuationUsd: Double,
    val unitPriceUsd: Double,
    val cerControlHash: String,
    val isBalanced100Pct: Boolean,
    val allocations: List<TokenCapAllocationLine>,
    val manifestJson: String,
)

data class TokenTransferGateResult(
    val allowed: Boolean,
    val standard: TokenStandardSpec,
    val reason: String,
    val complianceScorePct: Int,
)

data class StandingOrderSpec(
    val orderId: String,
    val title: String,
    val cadence: SoCadence,
    val targetRail: SoTargetRail,
    val amountUsd: Double,
    val counterpartyName: String,
    val destinationRoutingOrWallet: String,
    val linkedGrantId: String,
    val active: Boolean,
    val executionCount: Int,
    val lastExecutedAtUtc: String,
    val createdAtUtc: String,
)

data class SoOfferingCheckResult(
    val regime: SoSecurityOfferingRegime,
    val targetRaiseUsd: Double,
    val withinStatutoryCap: Boolean,
    val readinessChecks: List<String>,
    val summary: String,
    val dossierJson: String,
)

data class FederalReserveDistrictSpec(
    val districtNumber: Int,
    val districtLetter: String,
    val cityName: String,
    val bankName: String,
    val routingPrefixes: List<String>,
    val fedwireCutoffUtc: String,
    val notes: String,
)

data class FedAbaDistrictLookupResult(
    val routingNumber: String,
    val validChecksum: Boolean,
    val district: FederalReserveDistrictSpec?,
    val detail: String,
)

data class FedReserveIorbAnalysis(
    val fedReserveBalanceUsd: Double,
    val iorbRatePct: Double,
    val sofrRatePct: Double,
    val effrRatePct: Double,
    val discountPrimaryPct: Double,
    val dailyIorbInterestUsd: Double,
    val annualIorbInterestUsd: Double,
    val sofrMinusIorbBps: Int,
    val discountSpreadBps: Int,
    val advisory: String,
    val snapshotJson: String,
)

data class FedApiEndpointSpec(
    val id: String,
    val title: String,
    val category: String,
    val url: String,
    val standard: String,
)

data class FedEndpointProbeOutcome(
    val endpointId: String,
    val title: String,
    val reachable: Boolean,
    val httpCode: Int,
    val latencyMs: Long,
    val liveMetricSummary: String,
    val checkedAtUtc: String,
)

data class TokSoFedAuditRecord(
    val auditId: String,
    val domainCategory: String, // TOKENIZATION, SO_STANDING_ORDER, SO_OFFERING, FED_RESERVE
    val summary: String,
    val payloadSha256: String,
    val createdAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

/**
 * Tokenization Tools, SO (Standing Orders & Security Offering) Capabilities,
 * and 12-District Federal Reserve Bank Tools & Live Public API Connections.
 */
object TokenizationSoAndFedReserveEngine {

    const val INDEPENDENT_NOTICE =
        "Tokenization, SO (Standing Orders & Security Offering Compliance), and Federal Reserve Bank tools using " +
            "public NY Fed / Treasury / Federal Reserve directories. Independent financial engineering suite — not a Federal Reserve Bank."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    val federalReserveDistricts: List<FederalReserveDistrictSpec> = listOf(
        FederalReserveDistrictSpec(1, "A", "Boston", "Federal Reserve Bank of Boston", listOf("01", "21", "61"), "23:00 UTC (6:00 PM ET)", "New England states (CT excl. Fairfield, MA, ME, NH, RI, VT)"),
        FederalReserveDistrictSpec(2, "B", "New York", "Federal Reserve Bank of New York", listOf("02", "22", "62"), "23:00 UTC (6:00 PM ET)", "NY, Northern NJ, Fairfield CT, PR, USVI • SOMA & SOFR Administrator"),
        FederalReserveDistrictSpec(3, "C", "Philadelphia", "Federal Reserve Bank of Philadelphia", listOf("03", "23", "63"), "23:00 UTC (6:00 PM ET)", "Eastern PA, Southern NJ, DE"),
        FederalReserveDistrictSpec(4, "D", "Cleveland", "Federal Reserve Bank of Cleveland", listOf("04", "24", "64"), "23:00 UTC (6:00 PM ET)", "OH, Western PA, Eastern KY, Northern Panhandle WV"),
        FederalReserveDistrictSpec(5, "E", "Richmond", "Federal Reserve Bank of Richmond", listOf("05", "25", "65"), "23:00 UTC (6:00 PM ET)", "DC, MD, VA, NC, SC, most of WV"),
        FederalReserveDistrictSpec(6, "F", "Atlanta", "Federal Reserve Bank of Atlanta", listOf("06", "26", "66"), "23:00 UTC (6:00 PM ET)", "AL, FL, GA, Eastern TN, Southern LA, Southern MS"),
        FederalReserveDistrictSpec(7, "G", "Chicago", "Federal Reserve Bank of Chicago", listOf("07", "27", "67"), "23:00 UTC (6:00 PM ET)", "IA, Northern IL/IN, Lower MI, Southern WI"),
        FederalReserveDistrictSpec(8, "H", "St. Louis", "Federal Reserve Bank of St. Louis", listOf("08", "28", "68"), "23:00 UTC (6:00 PM ET)", "AR, Eastern MO, Southern IL/IN, Western KY/TN, Northern MS • FRED Host"),
        FederalReserveDistrictSpec(9, "I", "Minneapolis", "Federal Reserve Bank of Minneapolis", listOf("09", "29", "69"), "23:00 UTC (6:00 PM ET)", "MN, MT, ND, SD, NW WI, Upper MI"),
        FederalReserveDistrictSpec(10, "J", "Kansas City", "Federal Reserve Bank of Kansas City", listOf("10", "30", "70"), "23:00 UTC (6:00 PM ET)", "CO, KS, NE, OK, WY, Northern NM, Western MO"),
        FederalReserveDistrictSpec(11, "K", "Dallas", "Federal Reserve Bank of Dallas", listOf("11", "31", "71"), "23:00 UTC (6:00 PM ET)", "TX, Northern LA, Southern NM"),
        FederalReserveDistrictSpec(12, "L", "San Francisco", "Federal Reserve Bank of San Francisco", listOf("12", "32", "72"), "23:00 UTC (6:00 PM ET)", "AK, AZ, CA, HI, ID, NV, OR, UT, WA • West Coast Reserve & FedNow Hub"),
    )

    val officialFedEndpoints: List<FedApiEndpointSpec> = listOf(
        FedApiEndpointSpec(
            id = "nyfed_ref_rates",
            title = "NY Fed SOFR / EFFR / OBFR Rates API",
            category = "Central Bank Benchmarks",
            url = "https://markets.newyorkfed.org/api/rates/all/latest.json",
            standard = "Public JSON REST (No API Key)",
        ),
        FedApiEndpointSpec(
            id = "nyfed_repo_ops",
            title = "NY Fed Repo & Standing Repo Operations",
            category = "Open Market Operations",
            url = "https://markets.newyorkfed.org/api/rp/all/all/results/last/5.json",
            standard = "NY Fed Markets Data JSON",
        ),
        FedApiEndpointSpec(
            id = "treasury_tga_dts",
            title = "U.S. Treasury General Account (TGA / DTS)",
            category = "Federal Reserve H.4.1 Cash",
            url = "https://api.fiscaldata.treasury.gov/services/api/fiscal_service/v1/accounting/dts/operating_cash_balance?page[size]=3",
            standard = "FiscalData REST v1",
        ),
        FedApiEndpointSpec(
            id = "fed_h41_release",
            title = "Federal Reserve H.4.1 Reserve Balances",
            category = "Master Account & SOMA",
            url = "https://www.federalreserve.gov/releases/h41/",
            standard = "Board of Governors H.4.1",
        ),
        FedApiEndpointSpec(
            id = "frb_discount_window",
            title = "FRB Discount Window & Collateral Margins",
            category = "OC-10 & Liquidity Backup",
            url = "https://www.frbdiscountwindow.org/",
            standard = "Federal Reserve Discount Window",
        ),
        FedApiEndpointSpec(
            id = "frb_fednow",
            title = "Federal Reserve FedNow ISO 20022 Hub",
            category = "Real-Time Reserve Settlement",
            url = "https://www.frbservices.org/financial-services/fednow",
            standard = "pacs.008 / ISO 20022",
        ),
    )

    // -------------------- 1. TOKENIZATION TOOLS --------------------

    fun buildIpTokenizationCapTable(
        context: Context,
        assetTitle: String,
        tokenSymbol: String,
        standard: TokenStandardSpec,
        totalSupply: Long,
        valuationUsd: Double,
        creatorBps: Int = 3500,
        stakingRewardsBps: Int = 2500,
        treasuryReserveBps: Int = 2500,
        ecosystemPublicBps: Int = 1500,
    ): TokenCapTableResult {
        val safeTitle = assetTitle.trim().ifBlank { "Anika IP Master Asset" }
        val safeSymbol = tokenSymbol.trim().uppercase(Locale.US).ifBlank { "ANIKAIP" }
        val safeSupply = totalSupply.coerceAtLeast(1L)
        val safeVal = valuationUsd.coerceAtLeast(1.0)
        val buckets = listOf(
            "Creator / Rights Holder Lockbox" to creatorBps.coerceAtLeast(0),
            "Base 8453 IP Staking Rewards Pool" to stakingRewardsBps.coerceAtLeast(0),
            "Anika Corporate Treasury Reserve" to treasuryReserveBps.coerceAtLeast(0),
            "Ecosystem & Licensee Liquidity" to ecosystemPublicBps.coerceAtLeast(0),
        )
        val totalBps = buckets.sumOf { it.second }
        val unitPrice = safeVal / safeSupply.toDouble()
        val lines = buckets.map { (name, bps) ->
            val units = (BigDecimal.valueOf(safeSupply)
                .multiply(BigDecimal.valueOf(bps.toLong()))
                .divide(BigDecimal.valueOf(10_000L), 0, RoundingMode.HALF_UP))
                .toLong()
            val valueUsd = ((units.toDouble() * unitPrice) * 100.0).toLong() / 100.0
            TokenCapAllocationLine(name, bps, units, valueUsd)
        }
        val cerHash = sha256Hex("$safeTitle|$safeSymbol|${standard.code}|$safeSupply|$safeVal|${LeonardGarciaRegistry.VALIDATOR_ADDRESS}")
        val manifest = JSONObject().apply {
            put("schema", "anika.tokenization.captable.v1")
            put("chainId", BASE_MAINNET_CHAIN_ID)
            put("assetTitle", safeTitle)
            put("symbol", safeSymbol)
            put("standard", standard.code)
            put("uccClassification", standard.uccClassification)
            put("totalSupply", safeSupply)
            put("valuationUsd", safeVal)
            put("unitPriceUsd", ((unitPrice * 10000.0).toLong()) / 10000.0)
            put("cerControlHash", cerHash)
            put("balanced10000Bps", totalBps == 10_000)
            put(
                "allocations",
                JSONArray().apply {
                    lines.forEach { l ->
                        put(
                            JSONObject()
                                .put("bucket", l.bucketLabel)
                                .put("shareBps", l.shareBps)
                                .put("units", l.tokenUnits)
                                .put("impliedUsd", l.impliedValueUsd),
                        )
                    }
                },
            )
        }.toString(2)

        recordAudit(
            context = context,
            domainCategory = "TOKENIZATION",
            summary = "CapTable $safeSymbol (${standard.code}) supply=$safeSupply val=$${String.format(Locale.US, "%,.0f", safeVal)}",
            payload = manifest,
        )

        return TokenCapTableResult(
            assetTitle = safeTitle,
            tokenSymbol = safeSymbol,
            standard = standard,
            totalSupply = safeSupply,
            valuationUsd = safeVal,
            unitPriceUsd = ((unitPrice * 10000.0).toLong()) / 10000.0,
            cerControlHash = cerHash,
            isBalanced100Pct = totalBps == 10_000,
            allocations = lines,
            manifestJson = manifest,
        )
    }

    fun evaluateTokenTransferGate(
        standard: TokenStandardSpec,
        kycIdentityVerified: Boolean,
        accreditedOrExempt: Boolean,
        holdingPeriodDays: Int,
        jurisdictionCode: String,
    ): TokenTransferGateResult {
        val cleanJur = jurisdictionCode.trim().uppercase(Locale.US).ifBlank { "US" }
        val embargoed = setOf("KP", "IR", "SY", "CU", "RU", "BY")
        if (cleanJur in embargoed) {
            return TokenTransferGateResult(false, standard, "BLOCKED: OFAC embargoed jurisdiction ($cleanJur).", 0)
        }
        if (standard == TokenStandardSpec.ERC_3643 && !kycIdentityVerified) {
            return TokenTransferGateResult(false, standard, "BLOCKED: ERC-3643 ONCHAINID requires verified identity claim before transfer.", 35)
        }
        if (standard == TokenStandardSpec.ERC_3643 && !accreditedOrExempt) {
            return TokenTransferGateResult(false, standard, "BLOCKED: Transferee lacks accredited/exempt status for Reg D / ERC-3643 pool.", 55)
        }
        val lockOk = standard != TokenStandardSpec.ERC_3643 || holdingPeriodDays >= 365 || accreditedOrExempt
        val score = listOf(kycIdentityVerified, accreditedOrExempt, lockOk, true).count { it } * 25
        val msg = if (lockOk) {
            "PASS (${standard.code}): Identity & UCC Art. 12 / OFAC ($cleanJur) checks satisfied."
        } else {
            "HOLD: Rule 144 365-day restricted holding period active."
        }
        return TokenTransferGateResult(lockOk, standard, msg, score)
    }

    // -------------------- 2. "SO" CAPABILITIES (STANDING ORDERS & SECURITY OFFERING) --------------------

    fun createStandingOrder(
        context: Context,
        title: String,
        cadence: SoCadence,
        targetRail: SoTargetRail,
        amountUsd: Double,
        counterpartyName: String,
        destinationRoutingOrWallet: String,
        linkedGrantId: String,
    ): Pair<StandingOrderSpec, List<StandingOrderSpec>> {
        val existing = loadStandingOrders(context)
        val spec = StandingOrderSpec(
            orderId = "SO-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
            title = title.trim().ifBlank { "${cadence.label} • ${targetRail.label}" },
            cadence = cadence,
            targetRail = targetRail,
            amountUsd = amountUsd.coerceAtLeast(1.0),
            counterpartyName = counterpartyName.trim().ifBlank { "Garcia Sounds Creator Pool" },
            destinationRoutingOrWallet = destinationRoutingOrWallet.trim().ifBlank { "121000358" },
            linkedGrantId = linkedGrantId.trim(),
            active = true,
            executionCount = 0,
            lastExecutedAtUtc = "",
            createdAtUtc = nowIso(),
        )
        val updated = listOf(spec) + existing
        persistStandingOrders(context, updated)
        recordAudit(
            context = context,
            domainCategory = "SO_STANDING_ORDER",
            summary = "Created SO ${spec.orderId} (${spec.cadence.name} / ${spec.targetRail.name} $${String.format(Locale.US, "%,.2f", spec.amountUsd)})",
            payload = spec.toString(),
        )
        return spec to updated
    }

    fun toggleStandingOrderActive(context: Context, orderId: String): List<StandingOrderSpec> {
        val updated = loadStandingOrders(context).map {
            if (it.orderId == orderId) it.copy(active = !it.active) else it
        }
        persistStandingOrders(context, updated)
        return updated
    }

    fun executeStandingOrderRun(
        context: Context,
        orderId: String,
        overrideGrantId: String? = null,
    ): AutoBankWriteExecutionResult {
        val orders = loadStandingOrders(context)
        val spec = orders.firstOrNull { it.orderId == orderId }
            ?: return AutomatedBankingReadWriteEngine.executeAutomatedWriteTool(
                context = context,
                tool = AutoBankToolKind.WRITE_TREASURY_LIQUIDITY_SWEEP,
                grantId = overrideGrantId,
                amountUsd = 0.0,
                memo = "Standing Order $orderId not found",
            )
        val grant = overrideGrantId?.takeIf { it.isNotBlank() } ?: spec.linkedGrantId.ifBlank { null }
        val res = if (!spec.active) {
            AutomatedBankingReadWriteEngine.executeAutomatedWriteTool(
                context = context,
                tool = spec.targetRail.mappedTool,
                grantId = null, // Force block when SO is paused
                amountUsd = spec.amountUsd,
                counterpartyName = spec.counterpartyName,
                memo = "Standing Order ${spec.orderId} is PAUSED",
            )
        } else {
            AutomatedBankingReadWriteEngine.executeAutomatedWriteTool(
                context = context,
                tool = spec.targetRail.mappedTool,
                grantId = grant,
                amountUsd = spec.amountUsd,
                destinationRoutingOrBic = spec.destinationRoutingOrWallet,
                destinationAccountOrWallet = spec.destinationRoutingOrWallet,
                counterpartyName = spec.counterpartyName,
                memo = "SO ${spec.orderId} (${spec.cadence.label})",
            )
        }
        if (res.authorized) {
            val next = orders.map {
                if (it.orderId == spec.orderId) {
                    it.copy(executionCount = it.executionCount + 1, lastExecutedAtUtc = nowIso())
                } else {
                    it
                }
            }
            persistStandingOrders(context, next)
            recordAudit(
                context = context,
                domainCategory = "SO_STANDING_ORDER",
                summary = "Executed SO ${spec.orderId} -> ${res.record.outcomeLabel}",
                payload = res.artifactBody,
            )
        }
        return res
    }

    fun evaluateSecurityOfferingCompliance(
        context: Context,
        regime: SoSecurityOfferingRegime,
        targetRaiseUsd: Double,
        hasAuditedFinancials: Boolean,
        usesKycAccreditationGate: Boolean,
    ): SoOfferingCheckResult {
        val safeRaise = targetRaiseUsd.coerceAtLeast(0.0)
        val withinCap = when (regime) {
            SoSecurityOfferingRegime.REG_CF -> safeRaise <= 5_000_000.0
            SoSecurityOfferingRegime.REG_A_TIER2 -> safeRaise <= 75_000_000.0
            else -> true
        }
        val checks = mutableListOf<String>()
        checks += if (withinCap) "PASS: Offering amount within ${regime.label} statutory cap." else "ALERT: Exceeds ${regime.label} 12-month offering limit."
        checks += if (!regime.accreditedOnly || usesKycAccreditationGate) "PASS: Investor eligibility / KYC gate aligned." else "REQUIRED: Enable KYC/Accredited verification for ${regime.label}."
        checks += if (regime != SoSecurityOfferingRegime.REG_A_TIER2 || hasAuditedFinancials) "PASS: Financial disclosure requirement met." else "REQUIRED: Audited GAAP financials needed for Reg A+ Tier 2."

        val dossier = JSONObject().apply {
            put("schema", "anika.so.security_offering_check.v1")
            put("regime", regime.name)
            put("secCitation", regime.secFilingRef)
            put("targetRaiseUsd", safeRaise)
            put("withinStatutoryCap", withinCap)
            put("checks", JSONArray(checks))
        }.toString(2)

        recordAudit(
            context = context,
            domainCategory = "SO_OFFERING",
            summary = "Evaluated ${regime.label} ($${String.format(Locale.US, "%,.0f", safeRaise)})",
            payload = dossier,
        )

        return SoOfferingCheckResult(
            regime = regime,
            targetRaiseUsd = safeRaise,
            withinStatutoryCap = withinCap,
            readinessChecks = checks,
            summary = "${regime.label} (${regime.secFilingRef}) • ${checks.count { it.startsWith("PASS") }}/${checks.size} checks passed.",
            dossierJson = dossier,
        )
    }

    // -------------------- 3. FEDERAL RESERVE BANK TOOLS & CONNECTIONS --------------------

    fun lookupFederalReserveDistrict(abaRoutingRaw: String): FedAbaDistrictLookupResult {
        val abaCheck = BankingConnectionsAndRailsEngine.validateAbaRouting(abaRoutingRaw)
        val digits = abaCheck.normalized
        val prefix = digits.take(2)
        val district = federalReserveDistricts.firstOrNull { prefix in it.routingPrefixes }
        val detail = when {
            !abaCheck.valid -> abaCheck.detail
            district != null -> "Valid ABA ($digits) -> District ${district.districtNumber} (${district.districtLetter}): ${district.bankName}"
            else -> "Valid ABA ($digits), non-district prefix ($prefix)."
        }
        return FedAbaDistrictLookupResult(
            routingNumber = digits,
            validChecksum = abaCheck.valid,
            district = district,
            detail = detail,
        )
    }

    fun calculateFedReserveIorbMetrics(
        context: Context,
        fedReserveBalanceUsd: Double,
        iorbRatePct: Double = 4.40,
        sofrRatePct: Double = 4.33,
        effrRatePct: Double = 4.33,
        discountPrimaryPct: Double = 4.50,
    ): FedReserveIorbAnalysis {
        val bal = fedReserveBalanceUsd.coerceAtLeast(0.0)
        val iorb = iorbRatePct.coerceIn(0.0, 25.0)
        val sofr = sofrRatePct.coerceIn(0.0, 25.0)
        val effr = effrRatePct.coerceIn(0.0, 25.0)
        val dw = discountPrimaryPct.coerceIn(0.0, 25.0)
        val annualIorb = BigDecimal.valueOf(bal)
            .multiply(BigDecimal.valueOf(iorb / 100.0))
            .setScale(2, RoundingMode.HALF_UP).toDouble()
        val dailyIorb = BigDecimal.valueOf(annualIorb)
            .divide(BigDecimal.valueOf(360L), 2, RoundingMode.HALF_UP).toDouble()
        val sofrSpreadBps = Math.round((sofr - iorb) * 100.0).toInt()
        val dwSpreadBps = Math.round((dw - iorb) * 100.0).toInt()
        val advisory = if (sofr <= iorb) {
            "SOFR (${sofr}%) trades ${kotlin.math.abs(sofrSpreadBps)} bps below IORB (${iorb}%): holding Master Account reserves earns positive Fed floor spread."
        } else {
            "SOFR (${sofr}%) exceeds IORB (${iorb}%) by +$sofrSpreadBps bps: repo lending outperforms idle Master Account balance."
        }
        val json = JSONObject().apply {
            put("schema", "anika.fed_reserve.iorb_analysis.v1")
            put("fedReserveBalanceUsd", bal)
            put("iorbRatePct", iorb)
            put("sofrRatePct", sofr)
            put("effrRatePct", effr)
            put("discountPrimaryPct", dw)
            put("dailyIorbInterestUsd", dailyIorb)
            put("annualIorbInterestUsd", annualIorb)
            put("sofrMinusIorbBps", sofrSpreadBps)
            put("discountSpreadBps", dwSpreadBps)
            put("advisory", advisory)
        }.toString(2)

        recordAudit(
            context = context,
            domainCategory = "FED_RESERVE",
            summary = "Fed IORB Calc bal=$${String.format(Locale.US, "%,.0f", bal)} IORB=${iorb}% daily=$${String.format(Locale.US, "%,.2f", dailyIorb)}",
            payload = json,
        )

        return FedReserveIorbAnalysis(
            fedReserveBalanceUsd = bal,
            iorbRatePct = iorb,
            sofrRatePct = sofr,
            effrRatePct = effr,
            discountPrimaryPct = dw,
            dailyIorbInterestUsd = dailyIorb,
            annualIorbInterestUsd = annualIorb,
            sofrMinusIorbBps = sofrSpreadBps,
            discountSpreadBps = dwSpreadBps,
            advisory = advisory,
            snapshotJson = json,
        )
    }

    fun buildFedwireIso20022TransferPacket(
        context: Context,
        originatorName: String,
        originatingAba: String,
        beneficiaryName: String,
        beneficiaryAba: String,
        beneficiaryAccount: String,
        amountUsd: Double,
        imadMemo: String,
    ): PaymentPacketOutput {
        val origLookup = lookupFederalReserveDistrict(originatingAba)
        val beneLookup = lookupFederalReserveDistrict(beneficiaryAba)
        val ofac = BankingConnectionsAndRailsEngine.screenOfacCounterparty(beneficiaryName, "US")
        val packet = BankingConnectionsAndRailsEngine.buildIso20022Xml(
            type = Iso20022MessageType.PACS_008_08,
            debtorName = originatorName,
            debtorRoutingOrBic = originatingAba,
            debtorAccount = "FEDMASTER-${origLookup.district?.districtLetter ?: "X"}",
            creditorName = beneficiaryName,
            creditorRoutingOrBic = beneficiaryAba,
            creditorAccount = beneficiaryAccount,
            amountUsd = amountUsd,
            remittanceMemo = "FEDWIRE[${origLookup.district?.cityName ?: "ABA"}->${beneLookup.district?.cityName ?: "ABA"}] $imadMemo",
        ).let { base ->
            val ok = origLookup.validChecksum && beneLookup.validChecksum && ofac.clear
            base.copy(
                formatLabel = "Fedwire ISO 20022 (pacs.008 • FWF)",
                validationPassed = ok,
                validationNote = "Orig=${origLookup.district?.bankName ?: "Invalid ABA"} | Bene=${beneLookup.district?.bankName ?: "Invalid ABA"} | OFAC=${ofac.riskLabel}",
                gateStatus = if (ok) "FEDWIRE_BANK_SPONSOR_READY" else "HOLD_ABA_OR_OFAC_REVIEW",
            )
        }
        BankingConnectionsAndRailsEngine.saveDraftPacket(context, packet)
        recordAudit(
            context = context,
            domainCategory = "FED_RESERVE",
            summary = "Fedwire Packet ${packet.id} $${String.format(Locale.US, "%,.2f", amountUsd)} (${packet.gateStatus})",
            payload = packet.body,
        )
        return packet
    }

    suspend fun probeFedEndpoint(
        spec: FedApiEndpointSpec,
        transport: ConnectionHttpTransport = OkHttpConnectionTransport(),
    ): FedEndpointProbeOutcome {
        val now = nowIso()
        val resp = transport.get(spec.url)
        if (resp.code !in 200..299) {
            return FedEndpointProbeOutcome(
                endpointId = spec.id,
                title = spec.title,
                reachable = false,
                httpCode = resp.code,
                latencyMs = resp.latencyMs,
                liveMetricSummary = resp.error ?: "HTTP ${resp.code} from ${spec.title}",
                checkedAtUtc = now,
            )
        }
        val metricSummary = when (spec.id) {
            "nyfed_ref_rates" -> runCatching {
                val arr = JSONObject(resp.body).optJSONArray("refRates") ?: JSONArray()
                val items = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val t = o.optString("type")
                    if (t in setOf("SOFR", "EFFR", "OBFR")) "$t=${o.optDouble("percentRate", 0.0)}%" else null
                }
                if (items.isNotEmpty()) items.joinToString(" • ") else "NY Fed Rates OK (${resp.latencyMs}ms)"
            }.getOrDefault("NY Fed Rates OK (${resp.latencyMs}ms)")
            "treasury_tga_dts" -> runCatching {
                val row = JSONObject(resp.body).optJSONArray("data")?.optJSONObject(0)
                val bal = row?.optString("open_today_bal").orEmpty()
                val dt = row?.optString("record_date").orEmpty()
                if (bal.isNotBlank()) "Treasury TGA balance=$bal M as of $dt" else "Treasury DTS OK (${resp.latencyMs}ms)"
            }.getOrDefault("Treasury DTS OK (${resp.latencyMs}ms)")
            else -> "Live HTTPS ${resp.code} in ${resp.latencyMs}ms"
        }
        return FedEndpointProbeOutcome(
            endpointId = spec.id,
            title = spec.title,
            reachable = true,
            httpCode = resp.code,
            latencyMs = resp.latencyMs,
            liveMetricSummary = metricSummary,
            checkedAtUtc = now,
        )
    }

    // -------------------- PERSISTENCE & SHA-256 AUDIT CHAIN --------------------

    private fun persistStandingOrders(context: Context, list: List<StandingOrderSpec>) {
        val arr = JSONArray().apply {
            list.forEach { s ->
                put(
                    JSONObject()
                        .put("orderId", s.orderId)
                        .put("title", s.title)
                        .put("cadence", s.cadence.name)
                        .put("targetRail", s.targetRail.name)
                        .put("amountUsd", s.amountUsd)
                        .put("counterpartyName", s.counterpartyName)
                        .put("destinationRoutingOrWallet", s.destinationRoutingOrWallet)
                        .put("linkedGrantId", s.linkedGrantId)
                        .put("active", s.active)
                        .put("executionCount", s.executionCount)
                        .put("lastExecutedAtUtc", s.lastExecutedAtUtc)
                        .put("createdAtUtc", s.createdAtUtc),
                )
            }
        }
        context.applicationContext.getSharedPreferences(TOK_SO_FED_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_SO_ORDERS, arr.toString()).apply()
    }

    fun loadStandingOrders(context: Context): List<StandingOrderSpec> {
        val raw = context.applicationContext.getSharedPreferences(TOK_SO_FED_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SO_ORDERS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                StandingOrderSpec(
                    orderId = o.optString("orderId"),
                    title = o.optString("title"),
                    cadence = runCatching { SoCadence.valueOf(o.optString("cadence")) }.getOrDefault(SoCadence.WEEKLY),
                    targetRail = runCatching { SoTargetRail.valueOf(o.optString("targetRail")) }.getOrDefault(SoTargetRail.FEDNOW_PACS008),
                    amountUsd = o.optDouble("amountUsd", 0.0),
                    counterpartyName = o.optString("counterpartyName"),
                    destinationRoutingOrWallet = o.optString("destinationRoutingOrWallet"),
                    linkedGrantId = o.optString("linkedGrantId"),
                    active = o.optBoolean("active", true),
                    executionCount = o.optInt("executionCount", 0),
                    lastExecutedAtUtc = o.optString("lastExecutedAtUtc"),
                    createdAtUtc = o.optString("createdAtUtc"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun canonicalAuditBody(
        auditId: String,
        domainCategory: String,
        summary: String,
        payloadSha256: String,
        createdAtUtc: String,
        prevHash: String,
    ): String = listOf(auditId, domainCategory, summary, payloadSha256, createdAtUtc, prevHash).joinToString("|")

    private fun recordAudit(
        context: Context,
        domainCategory: String,
        summary: String,
        payload: String,
    ): TokSoFedAuditRecord {
        val existing = loadAuditHistory(context)
        val prevHash = existing.firstOrNull()?.recordSha256 ?: TOK_SO_FED_GENESIS_HASH
        val id = "TSF-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()
        val pSha = sha256Hex(payload)
        val sha = sha256Hex(canonicalAuditBody(id, domainCategory, summary, pSha, ts, prevHash))
        val rec = TokSoFedAuditRecord(id, domainCategory, summary, pSha, ts, prevHash, sha)
        val updated = listOf(rec) + existing
        val arr = JSONArray().apply {
            updated.forEach { a ->
                put(
                    JSONObject()
                        .put("auditId", a.auditId)
                        .put("domainCategory", a.domainCategory)
                        .put("summary", a.summary)
                        .put("payloadSha256", a.payloadSha256)
                        .put("createdAtUtc", a.createdAtUtc)
                        .put("prevHash", a.prevHash)
                        .put("recordSha256", a.recordSha256),
                )
            }
        }
        context.applicationContext.getSharedPreferences(TOK_SO_FED_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_TOK_FED_AUDIT_CHAIN, arr.toString()).apply()
        return rec
    }

    fun loadAuditHistory(context: Context): List<TokSoFedAuditRecord> {
        val raw = context.applicationContext.getSharedPreferences(TOK_SO_FED_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_TOK_FED_AUDIT_CHAIN, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TokSoFedAuditRecord(
                    auditId = o.optString("auditId"),
                    domainCategory = o.optString("domainCategory"),
                    summary = o.optString("summary"),
                    payloadSha256 = o.optString("payloadSha256"),
                    createdAtUtc = o.optString("createdAtUtc"),
                    prevHash = o.optString("prevHash", TOK_SO_FED_GENESIS_HASH),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun verifyTokenizationSoAndFedChain(context: Context): ChainVerificationSummary {
        val records = loadAuditHistory(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(
                totalRecords = 0,
                isIntact = true,
                brokenAtIndex = null,
                headHash = TOK_SO_FED_GENESIS_HASH,
                message = "No tokenization, SO, or Fed Reserve operations logged yet (genesis state intact).",
            )
        }
        val chrono = records.reversed()
        var expectedPrev = TOK_SO_FED_GENESIS_HASH
        for (idx in chrono.indices) {
            val r = chrono[idx]
            val recomputed = sha256Hex(
                canonicalAuditBody(r.auditId, r.domainCategory, r.summary, r.payloadSha256, r.createdAtUtc, r.prevHash),
            )
            if (r.prevHash != expectedPrev || r.recordSha256 != recomputed) {
                return ChainVerificationSummary(
                    totalRecords = records.size,
                    isIntact = false,
                    brokenAtIndex = idx,
                    headHash = records.first().recordSha256,
                    message = "Tokenization/SO/Fed audit chain broken at index $idx (${r.auditId}).",
                )
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.first().recordSha256,
            message = "${records.size} Tokenization, SO & Fed Reserve operation(s) verified intact.",
        )
    }
}
