package com.example.finos

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import java.util.UUID

private const val BANK_SKILLS_PREFS = "anika_bank_skills_write_perms_v1"
private const val KEY_WRITE_GRANTS = "bank_write_grants_chain_json"
private const val KEY_REVOKED_GRANTS = "bank_write_revoked_map_json"
private const val KEY_SPENT_GRANTS = "bank_write_spent_map_json"
private const val KEY_MONEY_MOVES = "bank_money_moves_chain_json"

const val BANK_SKILLS_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class BankWriteScope(
    val shortLabel: String,
    val legalAnchor: String,
    val description: String,
) {
    TREASURY_TRANSFER_WRITE(
        shortLabel = "Treasury Sweep",
        legalAnchor = "Corporate Treasury Mandate • FinOS GL",
        description = "Move funds between internal ANIKA corporate treasury entities and reserve vaults.",
    ),
    ROYALTY_DISBURSAL_WRITE(
        shortLabel = "Royalty Payout",
        legalAnchor = "17 U.S.C. § 204(a) • UCC § 9-406",
        description = "Authorize creator and Garcia Sounds royalty statement disbursements.",
    ),
    FEDNOW_ISO_WRITE(
        shortLabel = "FedNow ISO 20022",
        legalAnchor = "UCC Article 4A • ISO 20022 pacs.008",
        description = "Generate and authorize real-time FedNow / RTP bank credit transfer packets.",
    ),
    NACHA_ACH_WRITE(
        shortLabel = "NACHA ACH Batch",
        legalAnchor = "NACHA Operating Rules • ESIGN 15 U.S.C. § 7001",
        description = "Generate and authorize 94-character NACHA CCD/PPD/CTX batch disbursements.",
    ),
    ESCROW_ALLOCATE_WRITE(
        shortLabel = "Tax & Collateral Escrow",
        legalAnchor = "UCC § 9-104 Deposit Control • Reserve Policy",
        description = "Transfer operating cash into tax withholdings, escrow, and lending reserve accounts.",
    ),
    BASE_USDC_WRITE(
        shortLabel = "Base 8453 USDC Settle",
        legalAnchor = "Chain ID 8453 • Wallet Signature Gate",
        description = "Stage on-chain USDC royalty and revenue payouts requiring hardware/Coinbase signer approval.",
    ),
    OFAC_CLEARING_WIRE_WRITE(
        shortLabel = "OFAC Cross-Border Wire",
        legalAnchor = "OFAC 31 CFR Part 501 • SWIFT ISO 20022",
        description = "Stage OFAC-screened international pacs.008 wire transfers via BIC/IBAN or Fedwire.",
    ),
    CAMT053_RECONCILE_SETTLE_WRITE(
        shortLabel = "CAMT.053 Auto-Settle",
        legalAnchor = "ISO 20022 camt.053 • Treasury Reconciliation",
        description = "Execute zero-balance or post-reconciliation treasury sweeps verified against bank statements.",
    ),
}

enum class BankMoneySkill(
    val skillId: String,
    val title: String,
    val subtitle: String,
    val requiredScope: BankWriteScope,
    val railName: String,
    val finalityLabel: String,
    val defaultMaxSingleUsd: Double,
    val estimatedFlatFeeUsd: Double,
    val feeBps: Int,
    val complianceFramework: String,
) {
    INTERNAL_TREASURY_SWEEP(
        skillId = "skill_internal_sweep",
        title = "Multi-Entity Treasury Sweep",
        subtitle = "Move liquidity across ANIKA Operating, Capital & Garcia Sounds internal GL accounts",
        requiredScope = BankWriteScope.TREASURY_TRANSFER_WRITE,
        railName = "INTERNAL_LEDGER",
        finalityLabel = "Instant (< 1s GL Close)",
        defaultMaxSingleUsd = 250_000.0,
        estimatedFlatFeeUsd = 0.0,
        feeBps = 0,
        complianceFramework = "Double-Entry GL • Intercompany Sweep",
    ),
    FEDNOW_INSTANT_PACS008(
        skillId = "skill_fednow_pacs008",
        title = "FedNow ISO 20022 Instant Credit",
        subtitle = "Build & authorize signed ISO 20022 pacs.008 real-time bank transfer instructions",
        requiredScope = BankWriteScope.FEDNOW_ISO_WRITE,
        railName = "EXTERNAL_BANK_RAIL",
        finalityLabel = "Instant (< 20s) • 24/7/365",
        defaultMaxSingleUsd = 500_000.0,
        estimatedFlatFeeUsd = 0.045,
        feeBps = 0,
        complianceFramework = "UCC Art. 4A • ISO 20022 pacs.008",
    ),
    NACHA_ACH_DISBURSEMENT(
        skillId = "skill_nacha_ach",
        title = "NACHA ACH Vendor / Creator Batch",
        subtitle = "Stage & authorize 94-char CCD/PPD/CTX NACHA disbursement packets",
        requiredScope = BankWriteScope.NACHA_ACH_WRITE,
        railName = "EXTERNAL_BANK_RAIL",
        finalityLabel = "Same-Day / 1–2 Business Days",
        defaultMaxSingleUsd = 100_000.0,
        estimatedFlatFeeUsd = 1.00,
        feeBps = 0,
        complianceFramework = "NACHA Rules • ODFI Upload Batch",
    ),
    ROYALTY_WATERFALL_PAYOUT(
        skillId = "skill_royalty_payout",
        title = "Royalty Lockbox Disbursement",
        subtitle = "Settle payable Garcia Sounds & IP royalty balances under active write mandate",
        requiredScope = BankWriteScope.ROYALTY_DISBURSAL_WRITE,
        railName = "INTERNAL_LEDGER",
        finalityLabel = "Instant Royalty Close",
        defaultMaxSingleUsd = 150_000.0,
        estimatedFlatFeeUsd = 0.0,
        feeBps = 0,
        complianceFramework = "17 U.S.C. § 204(a) • Royalty Ledger",
    ),
    RESERVE_ESCROW_ALLOCATION(
        skillId = "skill_reserve_escrow",
        title = "Tax & Collateral Reserve Allocation",
        subtitle = "Ring-fence net profit taxes, litigation reserves, and lending escrow funds",
        requiredScope = BankWriteScope.ESCROW_ALLOCATE_WRITE,
        railName = "INTERNAL_LEDGER",
        finalityLabel = "Instant Ring-Fence",
        defaultMaxSingleUsd = 500_000.0,
        estimatedFlatFeeUsd = 0.0,
        feeBps = 0,
        complianceFramework = "Treasury Policy • Reserve Segregation",
    ),
    BASE_8453_USDC_SETTLE(
        skillId = "skill_base_usdc",
        title = "Base 8453 USDC Split Settlement",
        subtitle = "Stage on-chain Base Mainnet payout intent for non-custodial wallet review",
        requiredScope = BankWriteScope.BASE_USDC_WRITE,
        railName = "BASE_CHAIN_8453",
        finalityLabel = "~2s On-Chain Finality",
        defaultMaxSingleUsd = 50_000.0,
        estimatedFlatFeeUsd = 0.01,
        feeBps = 0,
        complianceFramework = "Chain 8453 • Non-Custodial Signer Gate",
    ),
    SOFR_TREASURY_YIELD_SWEEP(
        skillId = "skill_sofr_yield_sweep",
        title = "NY Fed SOFR Treasury Yield Sweep",
        subtitle = "Auto-sweep idle operating liquidity into high-yield Treasury reserve under SOFR spread gate",
        requiredScope = BankWriteScope.TREASURY_TRANSFER_WRITE,
        railName = "INTERNAL_LEDGER",
        finalityLabel = "Instant SOFR Policy Sweep",
        defaultMaxSingleUsd = 500_000.0,
        estimatedFlatFeeUsd = 0.0,
        feeBps = 0,
        complianceFramework = "NY Fed SOFR Benchmark • Treasury Policy",
    ),
    CROSS_BORDER_PACS008_FX(
        skillId = "skill_cross_border_pacs008",
        title = "OFAC-Screened Cross-Border Wire (pacs.008)",
        subtitle = "Screen counterparty via OFAC SDN check and stage BIC/SWIFT pacs.008 settlement instruction",
        requiredScope = BankWriteScope.OFAC_CLEARING_WIRE_WRITE,
        railName = "EXTERNAL_BANK_RAIL",
        finalityLabel = "Same-Day SWIFT gpi / Fedwire",
        defaultMaxSingleUsd = 250_000.0,
        estimatedFlatFeeUsd = 25.00,
        feeBps = 5,
        complianceFramework = "31 CFR § 501 OFAC • ISO 20022 pacs.008",
    ),
    CAMT053_RECONCILED_SETTLEMENT(
        skillId = "skill_camt053_settle",
        title = "CAMT.053 Statement Reconciled Settle",
        subtitle = "Match bank statement cash receipts and release net vendor/royalty batch disbursement",
        requiredScope = BankWriteScope.CAMT053_RECONCILE_SETTLE_WRITE,
        railName = "INTERNAL_LEDGER",
        finalityLabel = "Atomic Close + Proof Hash",
        defaultMaxSingleUsd = 300_000.0,
        estimatedFlatFeeUsd = 0.0,
        feeBps = 0,
        complianceFramework = "ISO 20022 camt.053 • Dual-Control GL",
    ),
}

data class ProfitWaterfallResult(
    val grossRevenueUsd: Double,
    val operatingExpenseUsd: Double,
    val royaltyPoolUsd: Double,
    val platformFeeUsd: Double,
    val preTaxProfitUsd: Double,
    val taxReserveUsd: Double,
    val netDistributableProfitUsd: Double,
    val profitMarginPct: Double,
)

data class TreasuryRunwayResult(
    val liquidCashUsd: Double,
    val monthlyNetBurnUsd: Double,
    val runwayMonths: Double,
    val debtServiceCoverageRatio: Double,
    val healthStatus: String,
    val advisory: String,
)

data class BankWritePermissionInput(
    val grantorName: String,
    val granteeOrAgentName: String,
    val allowedScopes: Set<BankWriteScope>,
    val maxSingleTransferUsd: Double,
    val dailyLimitUsd: Double,
    val esignIntentConfirmed: Boolean,
    val dualControlRequired: Boolean,
    val memoNote: String,
)

data class BankWritePermissionGrant(
    val grantId: String,
    val grantorName: String,
    val granteeOrAgentName: String,
    val allowedScopes: Set<BankWriteScope>,
    val allowedRailsCsv: String,
    val maxSingleTransferUsd: Double,
    val dailyLimitUsd: Double,
    val spentTodayUsd: Double,
    val esignIntentConfirmed: Boolean,
    val dualControlRequired: Boolean,
    val status: String, // ACTIVE or REVOKED
    val memoNote: String,
    val issuedAtUtc: String,
    val revokedAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
) {
    val remainingDailyUsd: Double
        get() = (dailyLimitUsd - spentTodayUsd).coerceAtLeast(0.0)
}

enum class MoneyMoveOutcome(val isAuthorized: Boolean, val label: String) {
    AUTHORIZED_EXECUTED(true, "AUTHORIZED & EXECUTED"),
    BLOCKED_NO_PERMISSION(false, "BLOCKED: NO WRITE PERMISSION"),
    BLOCKED_REVOKED(false, "BLOCKED: PERMISSION REVOKED"),
    BLOCKED_SCOPE_MISMATCH(false, "BLOCKED: SCOPE NOT GRANTED"),
    BLOCKED_OVER_SINGLE_CAP(false, "BLOCKED: EXCEEDS SINGLE TX CAP"),
    BLOCKED_OVER_DAILY_CAP(false, "BLOCKED: EXCEEDS DAILY LIMIT"),
    BLOCKED_INVALID_AMOUNT(false, "BLOCKED: INVALID AMOUNT"),
}

data class MoneyMoveExecutionRecord(
    val moveId: String,
    val skill: BankMoneySkill,
    val grantId: String,
    val grantorName: String,
    val operatorName: String,
    val sourceLabel: String,
    val destinationLabel: String,
    val counterpartyName: String,
    val amountUsd: Double,
    val estimatedFeeUsd: Double,
    val netDeliveredUsd: Double,
    val railLabel: String,
    val outcome: MoneyMoveOutcome,
    val reason: String,
    val artifactPacketId: String,
    val artifactSha256: String,
    val executedAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

data class GuardedMoneyMoveResult(
    val authorized: Boolean,
    val record: MoneyMoveExecutionRecord,
    val stagedPacket: PaymentPacketOutput?,
    val updatedGrants: List<BankWritePermissionGrant>,
    val updatedMoves: List<MoneyMoveExecutionRecord>,
)

object BankSkillsAndWritePermissionsEngine {

    const val NOTICE =
        "Bank Skills, Financial Calculators & Write-Permission Guard: every automated or operator-initiated " +
            "money movement requires an ACTIVE SHA-256-chained Write Permission Grant matching rail scope, per-tx cap, " +
            "and daily limit (ESIGN 15 U.S.C. § 7001 & UCC Art. 4A)."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    private fun roundUsd(bd: BigDecimal): Double =
        bd.setScale(2, RoundingMode.HALF_UP).toDouble()

    fun computeNetProfitAndWithholding(
        grossRevenueUsd: Double,
        operatingExpenseUsd: Double,
        royaltyRateBps: Int,
        platformFeeBps: Int,
        taxReserveBps: Int,
    ): ProfitWaterfallResult {
        val gross = BigDecimal.valueOf(grossRevenueUsd.coerceAtLeast(0.0))
        val opex = BigDecimal.valueOf(operatingExpenseUsd.coerceAtLeast(0.0))
        val tenK = BigDecimal("10000")

        val royalty = gross.multiply(BigDecimal.valueOf(royaltyRateBps.coerceIn(0, 10000).toLong()))
            .divide(tenK, 4, RoundingMode.HALF_UP)
        val platformFee = gross.multiply(BigDecimal.valueOf(platformFeeBps.coerceIn(0, 10000).toLong()))
            .divide(tenK, 4, RoundingMode.HALF_UP)
        val preTax = gross.subtract(opex).subtract(royalty).subtract(platformFee)
        val taxReserve = if (preTax > BigDecimal.ZERO) {
            preTax.multiply(BigDecimal.valueOf(taxReserveBps.coerceIn(0, 10000).toLong()))
                .divide(tenK, 4, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }
        val netProfit = preTax.subtract(taxReserve)
        val marginPct = if (gross > BigDecimal.ZERO) {
            netProfit.multiply(BigDecimal("100"))
                .divide(gross, 2, RoundingMode.HALF_UP)
                .toDouble()
        } else {
            0.0
        }

        return ProfitWaterfallResult(
            grossRevenueUsd = roundUsd(gross),
            operatingExpenseUsd = roundUsd(opex),
            royaltyPoolUsd = roundUsd(royalty),
            platformFeeUsd = roundUsd(platformFee),
            preTaxProfitUsd = roundUsd(preTax),
            taxReserveUsd = roundUsd(taxReserve),
            netDistributableProfitUsd = roundUsd(netProfit),
            profitMarginPct = marginPct,
        )
    }

    fun computeTreasuryRunwayAndDscr(
        liquidCashUsd: Double,
        monthlyOperatingBurnUsd: Double,
        monthlyDebtServiceUsd: Double,
        monthlyNetInflowUsd: Double,
    ): TreasuryRunwayResult {
        val safeCash = liquidCashUsd.coerceAtLeast(0.0)
        val totalOutflow = monthlyOperatingBurnUsd.coerceAtLeast(0.0) + monthlyDebtServiceUsd.coerceAtLeast(0.0)
        val netBurn = (totalOutflow - monthlyNetInflowUsd.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        val runwayMonths = if (netBurn <= 0.01) 999.0 else ((safeCash / netBurn) * 10.0).toLong() / 10.0
        val ebitdaApprox = (monthlyNetInflowUsd - monthlyOperatingBurnUsd).coerceAtLeast(0.0)
        val dscr = if (monthlyDebtServiceUsd <= 0.01) {
            if (ebitdaApprox >= 0.0) 99.0 else 0.0
        } else {
            ((ebitdaApprox / monthlyDebtServiceUsd) * 100.0).toLong() / 100.0
        }
        val status = when {
            netBurn <= 0.01 -> "CASH-FLOW SURPLUS"
            runwayMonths >= 18.0 -> "HEALTHY (18+ MO)"
            runwayMonths >= 6.0 -> "WATCH (6–18 MO)"
            else -> "CRITICAL (< 6 MO)"
        }
        val advisory = if (netBurn <= 0.01) {
            "Operating inflows exceed monthly burn + debt service; sweep excess liquidity to Reserve Escrow."
        } else {
            "At $${String.format(Locale.US, "%,.2f", netBurn)}/mo net burn, runway is ${runwayMonths} months (DSCR=${dscr}x)."
        }
        return TreasuryRunwayResult(
            liquidCashUsd = safeCash,
            monthlyNetBurnUsd = netBurn,
            runwayMonths = runwayMonths,
            debtServiceCoverageRatio = dscr,
            healthStatus = status,
            advisory = advisory,
        )
    }

    private fun canonicalGrantBody(
        grantId: String,
        grantorName: String,
        granteeOrAgentName: String,
        scopesCsv: String,
        allowedRailsCsv: String,
        maxSingleTransferUsd: Double,
        dailyLimitUsd: Double,
        esignIntentConfirmed: Boolean,
        dualControlRequired: Boolean,
        memoNote: String,
        issuedAtUtc: String,
        prevHash: String,
    ): String = listOf(
        grantId,
        grantorName,
        granteeOrAgentName,
        scopesCsv,
        allowedRailsCsv,
        String.format(Locale.US, "%.2f", maxSingleTransferUsd),
        String.format(Locale.US, "%.2f", dailyLimitUsd),
        esignIntentConfirmed.toString(),
        dualControlRequired.toString(),
        memoNote,
        issuedAtUtc,
        prevHash,
    ).joinToString("|")

    fun createWritePermission(
        context: Context,
        input: BankWritePermissionInput,
    ): Result<BankWritePermissionGrant> {
        val grantor = input.grantorName.trim()
        val grantee = input.granteeOrAgentName.trim()
        if (grantor.isBlank() || grantee.isBlank()) {
            return Result.failure(IllegalArgumentException("Grantor and authorized operator/agent names are required."))
        }
        if (!input.esignIntentConfirmed) {
            return Result.failure(IllegalArgumentException("Explicit ESIGN 15 U.S.C. § 7001 write-permission confirmation is required."))
        }
        if (input.allowedScopes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Select at least one banking write-permission scope."))
        }
        if (input.maxSingleTransferUsd <= 0.0 || input.dailyLimitUsd < input.maxSingleTransferUsd) {
            return Result.failure(IllegalArgumentException("Daily limit must be >= single-transaction cap and > $0.00."))
        }

        val prefs = context.applicationContext.getSharedPreferences(BANK_SKILLS_PREFS, Context.MODE_PRIVATE)
        val existingRaw = loadRawImmutableGrants(context)
        val prevHash = existingRaw.firstOrNull()?.recordSha256 ?: BANK_SKILLS_GENESIS_HASH
        val grantId = "BWP-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val now = nowIso()
        val sortedScopes = input.allowedScopes.sortedBy { it.name }
        val scopesCsv = sortedScopes.joinToString(",") { it.name }
        val railsCsv = BankMoneySkill.entries
            .filter { it.requiredScope in input.allowedScopes }
            .map { it.railName }
            .distinct()
            .joinToString(",")
        val note = input.memoNote.trim().ifBlank { "Authorized corporate treasury & royalty banking write mandate." }

        val sha = sha256Hex(
            canonicalGrantBody(
                grantId = grantId,
                grantorName = grantor,
                granteeOrAgentName = grantee,
                scopesCsv = scopesCsv,
                allowedRailsCsv = railsCsv,
                maxSingleTransferUsd = input.maxSingleTransferUsd,
                dailyLimitUsd = input.dailyLimitUsd,
                esignIntentConfirmed = true,
                dualControlRequired = input.dualControlRequired,
                memoNote = note,
                issuedAtUtc = now,
                prevHash = prevHash,
            ),
        )

        val newRecord = BankWritePermissionGrant(
            grantId = grantId,
            grantorName = grantor,
            granteeOrAgentName = grantee,
            allowedScopes = input.allowedScopes.toSet(),
            allowedRailsCsv = railsCsv,
            maxSingleTransferUsd = input.maxSingleTransferUsd,
            dailyLimitUsd = input.dailyLimitUsd,
            spentTodayUsd = 0.0,
            esignIntentConfirmed = true,
            dualControlRequired = input.dualControlRequired,
            status = "ACTIVE",
            memoNote = note,
            issuedAtUtc = now,
            revokedAtUtc = "",
            prevHash = prevHash,
            recordSha256 = sha,
        )

        val updated = listOf(newRecord) + existingRaw
        val arr = JSONArray().apply {
            updated.forEach { g ->
                put(
                    JSONObject()
                        .put("grantId", g.grantId)
                        .put("grantorName", g.grantorName)
                        .put("granteeOrAgentName", g.granteeOrAgentName)
                        .put("scopesCsv", g.allowedScopes.sortedBy { it.name }.joinToString(",") { it.name })
                        .put("allowedRailsCsv", g.allowedRailsCsv)
                        .put("maxSingleTransferUsd", g.maxSingleTransferUsd)
                        .put("dailyLimitUsd", g.dailyLimitUsd)
                        .put("esignIntentConfirmed", g.esignIntentConfirmed)
                        .put("dualControlRequired", g.dualControlRequired)
                        .put("memoNote", g.memoNote)
                        .put("issuedAtUtc", g.issuedAtUtc)
                        .put("prevHash", g.prevHash)
                        .put("recordSha256", g.recordSha256),
                )
            }
        }
        prefs.edit().putString(KEY_WRITE_GRANTS, arr.toString()).apply()
        return Result.success(newRecord)
    }

    fun revokeWritePermission(context: Context, grantId: String): List<BankWritePermissionGrant> {
        val prefs = context.applicationContext.getSharedPreferences(BANK_SKILLS_PREFS, Context.MODE_PRIVATE)
        val obj = runCatching {
            JSONObject(prefs.getString(KEY_REVOKED_GRANTS, "{}") ?: "{}")
        }.getOrDefault(JSONObject())
        obj.put(grantId, nowIso())
        prefs.edit().putString(KEY_REVOKED_GRANTS, obj.toString()).apply()
        return loadWritePermissions(context)
    }

    private fun recordSpentForGrant(context: Context, grantId: String, deltaUsd: Double) {
        val prefs = context.applicationContext.getSharedPreferences(BANK_SKILLS_PREFS, Context.MODE_PRIVATE)
        val obj = runCatching {
            JSONObject(prefs.getString(KEY_SPENT_GRANTS, "{}") ?: "{}")
        }.getOrDefault(JSONObject())
        val current = obj.optDouble(grantId, 0.0)
        obj.put(grantId, ((current + deltaUsd) * 100.0).toLong() / 100.0)
        prefs.edit().putString(KEY_SPENT_GRANTS, obj.toString()).apply()
    }

    private fun loadRawImmutableGrants(context: Context): List<BankWritePermissionGrant> {
        val raw = context.applicationContext.getSharedPreferences(BANK_SKILLS_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_WRITE_GRANTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val scopes = o.optString("scopesCsv")
                    .split(',')
                    .mapNotNull { name -> runCatching { BankWriteScope.valueOf(name.trim()) }.getOrNull() }
                    .toSet()
                BankWritePermissionGrant(
                    grantId = o.optString("grantId"),
                    grantorName = o.optString("grantorName"),
                    granteeOrAgentName = o.optString("granteeOrAgentName"),
                    allowedScopes = scopes,
                    allowedRailsCsv = o.optString("allowedRailsCsv"),
                    maxSingleTransferUsd = o.optDouble("maxSingleTransferUsd", 0.0),
                    dailyLimitUsd = o.optDouble("dailyLimitUsd", 0.0),
                    spentTodayUsd = 0.0,
                    esignIntentConfirmed = o.optBoolean("esignIntentConfirmed", false),
                    dualControlRequired = o.optBoolean("dualControlRequired", true),
                    status = "ACTIVE",
                    memoNote = o.optString("memoNote"),
                    issuedAtUtc = o.optString("issuedAtUtc"),
                    revokedAtUtc = "",
                    prevHash = o.optString("prevHash"),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun loadWritePermissions(context: Context): List<BankWritePermissionGrant> {
        val prefs = context.applicationContext.getSharedPreferences(BANK_SKILLS_PREFS, Context.MODE_PRIVATE)
        val revokedMap = runCatching { JSONObject(prefs.getString(KEY_REVOKED_GRANTS, "{}") ?: "{}") }.getOrDefault(JSONObject())
        val spentMap = runCatching { JSONObject(prefs.getString(KEY_SPENT_GRANTS, "{}") ?: "{}") }.getOrDefault(JSONObject())
        return loadRawImmutableGrants(context).map { g ->
            val revTime = revokedMap.optString(g.grantId, "")
            val spent = spentMap.optDouble(g.grantId, 0.0)
            g.copy(
                spentTodayUsd = spent,
                status = if (revTime.isNotBlank()) "REVOKED" else "ACTIVE",
                revokedAtUtc = revTime,
            )
        }
    }

    fun verifyWritePermissionChain(context: Context): ChainVerificationSummary {
        val records = loadRawImmutableGrants(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(
                totalRecords = 0,
                isIntact = true,
                brokenAtIndex = null,
                headHash = BANK_SKILLS_GENESIS_HASH,
                message = "No banking write permissions issued yet (genesis state intact).",
            )
        }
        val chrono = records.reversed()
        var expectedPrev = BANK_SKILLS_GENESIS_HASH
        for (idx in chrono.indices) {
            val r = chrono[idx]
            val scopesCsv = r.allowedScopes.sortedBy { it.name }.joinToString(",") { it.name }
            val recomputed = sha256Hex(
                canonicalGrantBody(
                    grantId = r.grantId,
                    grantorName = r.grantorName,
                    granteeOrAgentName = r.granteeOrAgentName,
                    scopesCsv = scopesCsv,
                    allowedRailsCsv = r.allowedRailsCsv,
                    maxSingleTransferUsd = r.maxSingleTransferUsd,
                    dailyLimitUsd = r.dailyLimitUsd,
                    esignIntentConfirmed = r.esignIntentConfirmed,
                    dualControlRequired = r.dualControlRequired,
                    memoNote = r.memoNote,
                    issuedAtUtc = r.issuedAtUtc,
                    prevHash = r.prevHash,
                ),
            )
            if (r.prevHash != expectedPrev || r.recordSha256 != recomputed) {
                return ChainVerificationSummary(
                    totalRecords = records.size,
                    isIntact = false,
                    brokenAtIndex = idx,
                    headHash = records.first().recordSha256,
                    message = "Bank write-permission chain broken at index $idx (${r.grantId}).",
                )
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.first().recordSha256,
            message = "${records.size} banking write-permission grant(s) verified intact.",
        )
    }

    private fun canonicalMoveBody(
        moveId: String,
        skillName: String,
        grantId: String,
        operatorName: String,
        sourceLabel: String,
        destinationLabel: String,
        counterpartyName: String,
        amountUsd: Double,
        outcomeName: String,
        artifactSha256: String,
        executedAtUtc: String,
        prevHash: String,
    ): String = listOf(
        moveId,
        skillName,
        grantId,
        operatorName,
        sourceLabel,
        destinationLabel,
        counterpartyName,
        String.format(Locale.US, "%.2f", amountUsd),
        outcomeName,
        artifactSha256,
        executedAtUtc,
        prevHash,
    ).joinToString("|")

    fun executeGuardedMoneyMove(
        context: Context,
        grantId: String?,
        skill: BankMoneySkill,
        sourceLabel: String,
        destinationLabel: String,
        sourceRoutingAba: String = "021000021",
        destinationRoutingOrBic: String = "121000358",
        destinationAccount: String = "000987654321",
        counterpartyName: String,
        amountUsd: Double,
        memo: String,
    ): GuardedMoneyMoveResult {
        val grants = loadWritePermissions(context)
        val grant = grants.firstOrNull { it.grantId == grantId }
        val feeUsd = skill.estimatedFlatFeeUsd + (amountUsd.coerceAtLeast(0.0) * skill.feeBps / 10_000.0)
        val netUsd = (amountUsd - feeUsd).coerceAtLeast(0.0)

        val (outcome, reason) = when {
            amountUsd <= 0.0 -> MoneyMoveOutcome.BLOCKED_INVALID_AMOUNT to "Transfer amount must exceed $0.00."
            grant == null -> MoneyMoveOutcome.BLOCKED_NO_PERMISSION to "Select or issue an ACTIVE Write Permission Grant before moving money."
            grant.status != "ACTIVE" -> MoneyMoveOutcome.BLOCKED_REVOKED to "Grant ${grant.grantId} was REVOKED at ${grant.revokedAtUtc}."
            skill.requiredScope !in grant.allowedScopes ->
                MoneyMoveOutcome.BLOCKED_SCOPE_MISMATCH to "Grant ${grant.grantId} does not include scope ${skill.requiredScope.shortLabel}."
            amountUsd > grant.maxSingleTransferUsd ->
                MoneyMoveOutcome.BLOCKED_OVER_SINGLE_CAP to "Amount $${String.format(Locale.US, "%,.2f", amountUsd)} exceeds per-tx cap $${String.format(Locale.US, "%,.2f", grant.maxSingleTransferUsd)}."
            grant.spentTodayUsd + amountUsd > grant.dailyLimitUsd + 0.001 ->
                MoneyMoveOutcome.BLOCKED_OVER_DAILY_CAP to "Remaining daily cap is $${String.format(Locale.US, "%,.2f", grant.remainingDailyUsd)}; requested $${String.format(Locale.US, "%,.2f", amountUsd)}."
            else ->
                MoneyMoveOutcome.AUTHORIZED_EXECUTED to "Authorized by grant ${grant.grantId} (${grant.grantorName} -> ${grant.granteeOrAgentName})."
        }

        var packet: PaymentPacketOutput? = null
        if (outcome.isAuthorized) {
            packet = when (skill) {
                BankMoneySkill.FEDNOW_INSTANT_PACS008, BankMoneySkill.CROSS_BORDER_PACS008_FX -> {
                    val built = BankingConnectionsAndRailsEngine.buildIso20022Xml(
                        type = Iso20022MessageType.PACS_008_08,
                        debtorName = grant?.grantorName ?: "Anika Incorporated",
                        debtorRoutingOrBic = sourceRoutingAba,
                        debtorAccount = sourceLabel,
                        creditorName = counterpartyName.ifBlank { destinationLabel },
                        creditorRoutingOrBic = destinationRoutingOrBic,
                        creditorAccount = destinationAccount,
                        amountUsd = amountUsd,
                        remittanceMemo = memo.ifBlank { "Authorized via ${grant?.grantId}" },
                    ).copy(gateStatus = "AUTHORIZED_WRITE_GRANT_${grant?.grantId}")
                    BankingConnectionsAndRailsEngine.saveDraftPacket(context, built)
                    built
                }
                BankMoneySkill.NACHA_ACH_DISBURSEMENT -> {
                    val built = BankingConnectionsAndRailsEngine.buildNachaBatchFile(
                        originRouting = sourceRoutingAba,
                        originCompanyName = grant?.grantorName ?: "ANIKA INC",
                        originCompanyId = "1000000001",
                        receiverRouting = destinationRoutingOrBic,
                        receiverAccount = destinationAccount,
                        receiverName = counterpartyName.ifBlank { destinationLabel },
                        amountUsd = amountUsd,
                        secCode = NachaSecCode.CCD,
                        entryDescription = "ROYALTIES",
                    ).copy(gateStatus = "AUTHORIZED_WRITE_GRANT_${grant?.grantId}")
                    BankingConnectionsAndRailsEngine.saveDraftPacket(context, built)
                    built
                }
                else -> null
            }
            if (grant != null) {
                recordSpentForGrant(context, grant.grantId, amountUsd)
            }
        }

        val existingMoves = loadMoneyMoves(context)
        val prevHash = existingMoves.firstOrNull()?.recordSha256 ?: BANK_SKILLS_GENESIS_HASH
        val moveId = "MMV-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val now = nowIso()
        val artifactId = packet?.id ?: ""
        val artifactSha = packet?.sha256Digest ?: sha256Hex("$moveId|${skill.name}|$amountUsd|$reason")
        val operatorName = grant?.granteeOrAgentName ?: "UNPERMITTED_CALLER"

        val sha = sha256Hex(
            canonicalMoveBody(
                moveId = moveId,
                skillName = skill.name,
                grantId = grant?.grantId ?: "NONE",
                operatorName = operatorName,
                sourceLabel = sourceLabel,
                destinationLabel = destinationLabel,
                counterpartyName = counterpartyName,
                amountUsd = amountUsd,
                outcomeName = outcome.name,
                artifactSha256 = artifactSha,
                executedAtUtc = now,
                prevHash = prevHash,
            ),
        )

        val record = MoneyMoveExecutionRecord(
            moveId = moveId,
            skill = skill,
            grantId = grant?.grantId ?: "NONE",
            grantorName = grant?.grantorName ?: "NONE",
            operatorName = operatorName,
            sourceLabel = sourceLabel,
            destinationLabel = destinationLabel,
            counterpartyName = counterpartyName.ifBlank { destinationLabel },
            amountUsd = amountUsd,
            estimatedFeeUsd = ((feeUsd * 100.0).toLong()) / 100.0,
            netDeliveredUsd = ((netUsd * 100.0).toLong()) / 100.0,
            railLabel = skill.railName,
            outcome = outcome,
            reason = reason,
            artifactPacketId = artifactId,
            artifactSha256 = artifactSha,
            executedAtUtc = now,
            prevHash = prevHash,
            recordSha256 = sha,
        )

        val updatedMoves = listOf(record) + existingMoves
        val arr = JSONArray().apply {
            updatedMoves.forEach { m ->
                put(
                    JSONObject()
                        .put("moveId", m.moveId)
                        .put("skill", m.skill.name)
                        .put("grantId", m.grantId)
                        .put("grantorName", m.grantorName)
                        .put("operatorName", m.operatorName)
                        .put("sourceLabel", m.sourceLabel)
                        .put("destinationLabel", m.destinationLabel)
                        .put("counterpartyName", m.counterpartyName)
                        .put("amountUsd", m.amountUsd)
                        .put("estimatedFeeUsd", m.estimatedFeeUsd)
                        .put("netDeliveredUsd", m.netDeliveredUsd)
                        .put("railLabel", m.railLabel)
                        .put("outcome", m.outcome.name)
                        .put("reason", m.reason)
                        .put("artifactPacketId", m.artifactPacketId)
                        .put("artifactSha256", m.artifactSha256)
                        .put("executedAtUtc", m.executedAtUtc)
                        .put("prevHash", m.prevHash)
                        .put("recordSha256", m.recordSha256),
                )
            }
        }
        context.applicationContext.getSharedPreferences(BANK_SKILLS_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MONEY_MOVES, arr.toString())
            .apply()

        return GuardedMoneyMoveResult(
            authorized = outcome.isAuthorized,
            record = record,
            stagedPacket = packet,
            updatedGrants = loadWritePermissions(context),
            updatedMoves = updatedMoves,
        )
    }

    fun loadMoneyMoves(context: Context): List<MoneyMoveExecutionRecord> {
        val raw = context.applicationContext.getSharedPreferences(BANK_SKILLS_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_MONEY_MOVES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val skill = runCatching { BankMoneySkill.valueOf(o.optString("skill")) }
                    .getOrDefault(BankMoneySkill.INTERNAL_TREASURY_SWEEP)
                val outcome = runCatching { MoneyMoveOutcome.valueOf(o.optString("outcome")) }
                    .getOrDefault(MoneyMoveOutcome.BLOCKED_NO_PERMISSION)
                MoneyMoveExecutionRecord(
                    moveId = o.optString("moveId"),
                    skill = skill,
                    grantId = o.optString("grantId"),
                    grantorName = o.optString("grantorName"),
                    operatorName = o.optString("operatorName"),
                    sourceLabel = o.optString("sourceLabel"),
                    destinationLabel = o.optString("destinationLabel"),
                    counterpartyName = o.optString("counterpartyName"),
                    amountUsd = o.optDouble("amountUsd", 0.0),
                    estimatedFeeUsd = o.optDouble("estimatedFeeUsd", 0.0),
                    netDeliveredUsd = o.optDouble("netDeliveredUsd", 0.0),
                    railLabel = o.optString("railLabel"),
                    outcome = outcome,
                    reason = o.optString("reason"),
                    artifactPacketId = o.optString("artifactPacketId"),
                    artifactSha256 = o.optString("artifactSha256"),
                    executedAtUtc = o.optString("executedAtUtc"),
                    prevHash = o.optString("prevHash"),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun verifyMoneyMoveChain(context: Context): ChainVerificationSummary {
        val records = loadMoneyMoves(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(
                totalRecords = 0,
                isIntact = true,
                brokenAtIndex = null,
                headHash = BANK_SKILLS_GENESIS_HASH,
                message = "No permission-gated money movements recorded yet (genesis state intact).",
            )
        }
        val chrono = records.reversed()
        var expectedPrev = BANK_SKILLS_GENESIS_HASH
        for (idx in chrono.indices) {
            val r = chrono[idx]
            val recomputed = sha256Hex(
                canonicalMoveBody(
                    moveId = r.moveId,
                    skillName = r.skill.name,
                    grantId = r.grantId,
                    operatorName = r.operatorName,
                    sourceLabel = r.sourceLabel,
                    destinationLabel = r.destinationLabel,
                    counterpartyName = r.counterpartyName,
                    amountUsd = r.amountUsd,
                    outcomeName = r.outcome.name,
                    artifactSha256 = r.artifactSha256,
                    executedAtUtc = r.executedAtUtc,
                    prevHash = r.prevHash,
                ),
            )
            if (r.prevHash != expectedPrev || r.recordSha256 != recomputed) {
                return ChainVerificationSummary(
                    totalRecords = records.size,
                    isIntact = false,
                    brokenAtIndex = idx,
                    headHash = records.first().recordSha256,
                    message = "Money-movement chain broken at index $idx (${r.moveId}).",
                )
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.first().recordSha256,
            message = "${records.size} permission-gated money movement(s) verified intact.",
        )
    }
}
