package com.example.finos

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.ipexchange.PublicConstitutionalIpExchangeEngine
import com.example.permissionsbridge.AnikaPermissionsOccPlayContractsEngine
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.wallet.BaseIpRoyaltyContractEngine
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val EXPORT_LOG_PREFS = "anika_royalty_profit_exports_v1"
private const val KEY_EXPORT_AUDIT_CHAIN = "export_audit_chain_json"
private const val EXPORT_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class RoyaltyProfitFilter(val label: String) {
    ALL("All Activity"),
    ROYALTIES("Royalties & IP"),
    COMMERCE_PROFIT("Commerce & Profit"),
    TREASURY_MOVES("Treasury & Bank Moves"),
}

data class UnifiedRevenueTxRow(
    val rowId: String,
    val sourceSystem: String,
    val filterBucket: RoyaltyProfitFilter,
    val title: String,
    val counterparty: String,
    val railLabel: String,
    val status: String,
    val grossUsd: Double,
    val royaltyOrFeeUsd: Double,
    val netProfitImpactUsd: Double,
    val timestampUtc: String,
    val referenceHash: String,
)

data class RailBreakdownSummary(
    val railLabel: String,
    val txCount: Int,
    val grossVolumeUsd: Double,
    val netImpactUsd: Double,
)

data class RoyaltyProfitSummaryReport(
    val reportId: String,
    val generatedAtUtc: String,
    val activeFilter: RoyaltyProfitFilter,
    val totalGrossRevenueUsd: Double,
    val totalRoyaltyRevenueUsd: Double,
    val totalRoyaltyPayableUsd: Double,
    val totalRoyaltyPaidUsd: Double,
    val totalRefundsUsd: Double,
    val totalFeesAndGasUsd: Double,
    val netProfitUsd: Double,
    val profitMarginPct: Double,
    val internalOperatingCashUsd: Double,
    val externalBankCashUsd: Double,
    val totalCollateralUsd: Double,
    val loansReceivableUsd: Double,
    val deferredRevenueUsd: Double,
    val trialBalanceBalanced: Boolean,
    val activeWriteGrantsCount: Int,
    val totalAuthorizedMovesUsd: Double,
    val blockedMoveAttemptsCount: Int,
    val totalRowsMatched: Int,
    val rows: List<UnifiedRevenueTxRow>,
    val railBreakdown: List<RailBreakdownSummary>,
    val reportSha256: String,
)

data class RoyaltyExportAuditRecord(
    val exportId: String,
    val formatLabel: String,
    val filterLabel: String,
    val rowCount: Int,
    val netProfitUsd: Double,
    val reportSha256: String,
    val exportedAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

object RoyaltyAndProfitExportEngine {

    const val NOTICE =
        "Royalty & Profit Export Center: consolidates FinOS Room commerce, Garcia Sounds royalties, IP Exchange settlements, " +
            "Base 8453 ERC-2981 splits, and permission-gated bank movements into deterministic CSV, JSON, Markdown, and PDF audits."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    private fun roundCents(v: Double): Double = Math.round(v * 100.0) / 100.0

    fun buildConsolidatedReport(
        context: Context,
        finOsState: AnikaFinOsUiState,
        filter: RoyaltyProfitFilter = RoyaltyProfitFilter.ALL,
        searchQuery: String = "",
    ): RoyaltyProfitSummaryReport {
        val allRows = mutableListOf<UnifiedRevenueTxRow>()

        // 1. Garcia Sounds & IP Royalty Statements (Room)
        var royaltyGrossUsd = 0.0
        var royaltyPayableUsd = 0.0
        var royaltyPaidUsd = 0.0
        finOsState.royaltyStatements.forEach { st ->
            val gross = st.grossRevenueCents / 100.0
            val royaltyDue = st.payableRoyaltyCents / 100.0
            val netHouse = (gross - royaltyDue).coerceAtLeast(0.0)
            royaltyGrossUsd += gross
            if (st.payoutStatus.equals("PAID", ignoreCase = true)) {
                royaltyPaidUsd += royaltyDue
            } else {
                royaltyPayableUsd += royaltyDue
            }
            allRows += UnifiedRevenueTxRow(
                rowId = st.statementId,
                sourceSystem = "FinOS Royalty",
                filterBucket = RoyaltyProfitFilter.ROYALTIES,
                title = "${st.assetTitle} (${st.periodLabel})",
                counterparty = st.licenseeName,
                railLabel = if (st.universalTxId.isNotBlank()) "INTERNAL_LEDGER" else "PENDING_PAYOUT",
                status = st.payoutStatus,
                grossUsd = roundCents(gross),
                royaltyOrFeeUsd = roundCents(royaltyDue),
                netProfitImpactUsd = roundCents(netHouse),
                timestampUtc = st.updatedAtUtc,
                referenceHash = st.universalTxId.ifBlank { st.agreementRef },
            )
        }

        // 2. Commerce Invoices & Refunds (Room)
        var commerceRecognizedUsd = 0.0
        var refundsUsd = 0.0
        finOsState.invoices.forEach { inv ->
            val gross = inv.totalCents / 100.0
            val refund = inv.refundedCents / 100.0
            val recognized = inv.revenueRecognizedCents / 100.0
            commerceRecognizedUsd += recognized
            refundsUsd += refund
            allRows += UnifiedRevenueTxRow(
                rowId = inv.invoiceId,
                sourceSystem = "FinOS Invoice",
                filterBucket = RoyaltyProfitFilter.COMMERCE_PROFIT,
                title = "${inv.invoiceNumber}: ${inv.description}",
                counterparty = inv.customerId,
                railLabel = "INTERNAL_LEDGER",
                status = inv.status,
                grossUsd = roundCents(gross),
                royaltyOrFeeUsd = roundCents(refund),
                netProfitImpactUsd = roundCents(recognized - refund),
                timestampUtc = inv.issuedAtUtc,
                referenceHash = inv.universalTxId.ifBlank { inv.invoiceNumber },
            )
        }

        // 3. Universal FinOS Transactions (Treasury Transfers, Payments, Capital)
        finOsState.universalTransactions.forEach { utx ->
            val amt = utx.amountCents / 100.0
            val bucket = when {
                utx.txCategory.contains("ROYALTY", ignoreCase = true) -> RoyaltyProfitFilter.ROYALTIES
                utx.txCategory.contains("TRANSFER", ignoreCase = true) ||
                    utx.txCategory.contains("TREASURY", ignoreCase = true) ||
                    utx.txCategory.contains("CAPITAL", ignoreCase = true) -> RoyaltyProfitFilter.TREASURY_MOVES
                else -> RoyaltyProfitFilter.COMMERCE_PROFIT
            }
            allRows += UnifiedRevenueTxRow(
                rowId = utx.txId,
                sourceSystem = "FinOS Universal Tx",
                filterBucket = bucket,
                title = "${utx.txCategory} (${utx.executionProvider})",
                counterparty = utx.counterparty,
                railLabel = utx.executionProvider,
                status = utx.settlementStatus,
                grossUsd = roundCents(amt),
                royaltyOrFeeUsd = 0.0,
                netProfitImpactUsd = roundCents(if (bucket == RoyaltyProfitFilter.COMMERCE_PROFIT) amt else 0.0),
                timestampUtc = utx.updatedAtUtc,
                referenceHash = utx.executionReference.ifBlank { utx.idempotencyKey },
            )
        }

        // 4. Multi-Party Payout Contracts (SharedPreferences ledger)
        val payoutContracts = AnikaPermissionsOccPlayContractsEngine.loadPaymentContracts(context)
        payoutContracts.forEach { c ->
            allRows += UnifiedRevenueTxRow(
                rowId = c.contractId,
                sourceSystem = "Payout Contract",
                filterBucket = RoyaltyProfitFilter.ROYALTIES,
                title = c.contractTitle,
                counterparty = "${c.payouts.size} Parties (${c.totalBps} bps)",
                railLabel = c.payouts.firstOrNull()?.paymentRail ?: "MULTI_RAIL",
                status = if (c.isBalanced) "BALANCED_STAGED" else "UNBALANCED",
                grossUsd = roundCents(c.grossAmountUsd),
                royaltyOrFeeUsd = roundCents(c.grossAmountUsd),
                netProfitImpactUsd = 0.0,
                timestampUtc = c.createdAtUtc,
                referenceHash = c.contractSha256.take(16),
            )
        }

        // 5. Public Constitutional IP Exchange Settlements (SharedPreferences ledger)
        var ipSettlementFeesUsd = 0.0
        var ipSettlementGrossUsd = 0.0
        val ipSettlements = PublicConstitutionalIpExchangeEngine.loadSettlements(context)
        ipSettlements.forEach { s ->
            ipSettlementGrossUsd += s.grossPriceUsd
            ipSettlementFeesUsd += s.clearingFeeUsd
            allRows += UnifiedRevenueTxRow(
                rowId = s.settlementId,
                sourceSystem = "IP Exchange",
                filterBucket = RoyaltyProfitFilter.ROYALTIES,
                title = "${s.assetTitle} (${s.dealType.label})",
                counterparty = "${s.buyerName} -> ${s.sellerName}",
                railLabel = "IP_EXCHANGE",
                status = "SETTLED",
                grossUsd = roundCents(s.grossPriceUsd),
                royaltyOrFeeUsd = roundCents(s.clearingFeeUsd),
                netProfitImpactUsd = roundCents(s.netToSellerUsd),
                timestampUtc = s.settledAtUtc,
                referenceHash = s.settlementSha256.take(16),
            )
        }

        // 6. Base 8453 Smart Contract Deployments & ERC-2981 Splits
        val baseDeploys = BaseIpRoyaltyContractEngine.loadDeploymentRecords(context)
        baseDeploys.forEach { d ->
            allRows += UnifiedRevenueTxRow(
                rowId = d.recordId,
                sourceSystem = "Base 8453 Contract",
                filterBucket = RoyaltyProfitFilter.ROYALTIES,
                title = "${d.contractName} (${d.kind.standardLabel}, ${d.royaltyBps} bps)",
                counterparty = d.deployerAddress.take(14) + "…",
                railLabel = "BASE_CHAIN_8453",
                status = if (d.deployedAddress.isNotBlank()) "DEPLOYED" else "PREDICTED_CREATE",
                grossUsd = 0.0,
                royaltyOrFeeUsd = 0.0,
                netProfitImpactUsd = 0.0,
                timestampUtc = d.createdAtUtc,
                referenceHash = d.recordSha256.take(16),
            )
        }

        // 7. Permission-Gated Bank Money Movements
        val bankMoves = BankSkillsAndWritePermissionsEngine.loadMoneyMoves(context)
        val grants = BankSkillsAndWritePermissionsEngine.loadWritePermissions(context)
        var authorizedMoveVolume = 0.0
        var bankFeesUsd = 0.0
        var blockedCount = 0
        bankMoves.forEach { m ->
            if (m.outcome.isAuthorized) {
                authorizedMoveVolume += m.amountUsd
                bankFeesUsd += m.estimatedFeeUsd
            } else {
                blockedCount += 1
            }
            allRows += UnifiedRevenueTxRow(
                rowId = m.moveId,
                sourceSystem = "Bank Move Guard",
                filterBucket = RoyaltyProfitFilter.TREASURY_MOVES,
                title = "${m.skill.title} (${m.sourceLabel} -> ${m.destinationLabel})",
                counterparty = "${m.counterpartyName} [Grant ${m.grantId}]",
                railLabel = m.railLabel,
                status = m.outcome.label,
                grossUsd = roundCents(m.amountUsd),
                royaltyOrFeeUsd = roundCents(m.estimatedFeeUsd),
                netProfitImpactUsd = roundCents(if (m.outcome.isAuthorized) -m.estimatedFeeUsd else 0.0),
                timestampUtc = m.executedAtUtc,
                referenceHash = m.recordSha256.take(16),
            )
        }

        val stmt = finOsState.statements
        val statementRecognizedUsd = stmt.recognizedRevenueCents / 100.0
        val statementRoyaltyCollectedUsd = stmt.royaltyRevenueCollectedCents / 100.0
        val statementRefundsUsd = stmt.refundExpenseCents / 100.0
        val statementRoyaltyExpenseUsd = stmt.royaltyExpenseCents / 100.0

        val effectiveCommerceGross = maxOf(commerceRecognizedUsd, statementRecognizedUsd)
        val effectiveRoyaltyGross = maxOf(royaltyGrossUsd, statementRoyaltyCollectedUsd) + ipSettlementGrossUsd
        val totalGrossRevenue = roundCents(effectiveCommerceGross + effectiveRoyaltyGross)
        val totalRoyaltyOut = roundCents(maxOf(royaltyPaidUsd + royaltyPayableUsd, statementRoyaltyExpenseUsd))
        val effectiveRefunds = roundCents(maxOf(refundsUsd, statementRefundsUsd))
        val totalFeesAndGas = roundCents(ipSettlementFeesUsd + bankFeesUsd)
        val netProfit = roundCents(totalGrossRevenue - totalRoyaltyOut - effectiveRefunds - totalFeesAndGas)
        val marginPct = if (totalGrossRevenue > 0.0) {
            roundCents((netProfit / totalGrossRevenue) * 100.0)
        } else {
            0.0
        }

        val queryLower = searchQuery.trim().lowercase(Locale.US)
        val filteredRows = allRows.filter { r ->
            val matchesFilter = filter == RoyaltyProfitFilter.ALL || r.filterBucket == filter
            val matchesQuery = queryLower.isBlank() ||
                r.title.lowercase(Locale.US).contains(queryLower) ||
                r.counterparty.lowercase(Locale.US).contains(queryLower) ||
                r.sourceSystem.lowercase(Locale.US).contains(queryLower) ||
                r.railLabel.lowercase(Locale.US).contains(queryLower)
            matchesFilter && matchesQuery
        }.sortedByDescending { it.timestampUtc }

        val railBreakdown = filteredRows
            .groupBy { it.railLabel.ifBlank { "OTHER" } }
            .map { (rail, items) ->
                RailBreakdownSummary(
                    railLabel = rail,
                    txCount = items.size,
                    grossVolumeUsd = roundCents(items.sumOf { it.grossUsd }),
                    netImpactUsd = roundCents(items.sumOf { it.netProfitImpactUsd }),
                )
            }
            .sortedByDescending { it.grossVolumeUsd }

        val reportId = "RPE-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val now = nowIso()
        val digestPayload = listOf(
            reportId,
            now,
            filter.name,
            String.format(Locale.US, "%.2f", totalGrossRevenue),
            String.format(Locale.US, "%.2f", totalRoyaltyOut),
            String.format(Locale.US, "%.2f", netProfit),
            filteredRows.size.toString(),
            filteredRows.joinToString(",") { "${it.rowId}:${it.referenceHash}" },
        ).joinToString("|")

        return RoyaltyProfitSummaryReport(
            reportId = reportId,
            generatedAtUtc = now,
            activeFilter = filter,
            totalGrossRevenueUsd = totalGrossRevenue,
            totalRoyaltyRevenueUsd = roundCents(effectiveRoyaltyGross),
            totalRoyaltyPayableUsd = roundCents(royaltyPayableUsd),
            totalRoyaltyPaidUsd = roundCents(royaltyPaidUsd),
            totalRefundsUsd = effectiveRefunds,
            totalFeesAndGasUsd = totalFeesAndGas,
            netProfitUsd = netProfit,
            profitMarginPct = marginPct,
            internalOperatingCashUsd = roundCents(stmt.internalCashCents / 100.0),
            externalBankCashUsd = roundCents(stmt.externalConnectedCashCents / 100.0),
            totalCollateralUsd = roundCents(stmt.totalCollateralValueCents / 100.0),
            loansReceivableUsd = roundCents(stmt.loansReceivableCents / 100.0),
            deferredRevenueUsd = roundCents(stmt.deferredRevenueLiabilityCents / 100.0),
            trialBalanceBalanced = stmt.isTrialBalanceBalanced,
            activeWriteGrantsCount = grants.count { it.status == "ACTIVE" },
            totalAuthorizedMovesUsd = roundCents(authorizedMoveVolume),
            blockedMoveAttemptsCount = blockedCount,
            totalRowsMatched = filteredRows.size,
            rows = filteredRows,
            railBreakdown = railBreakdown,
            reportSha256 = sha256Hex(digestPayload),
        )
    }

    private fun csvEscape(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(',') || clean.contains('"')) {
            "\"" + clean.replace("\"", "\"\"") + "\""
        } else {
            clean
        }
    }

    fun toCsvReport(report: RoyaltyProfitSummaryReport): String = buildString {
        appendLine("ANIKA_INC_ROYALTY_AND_PROFIT_EXPORT_V1")
        appendLine("ReportId,${csvEscape(report.reportId)},GeneratedAtUtc,${csvEscape(report.generatedAtUtc)},Filter,${csvEscape(report.activeFilter.label)},SHA256,${report.reportSha256}")
        appendLine("TotalGrossRevenueUsd,${String.format(Locale.US, "%.2f", report.totalGrossRevenueUsd)},RoyaltyRevenueUsd,${String.format(Locale.US, "%.2f", report.totalRoyaltyRevenueUsd)},RoyaltyObligationsUsd,${String.format(Locale.US, "%.2f", report.totalRoyaltyPayableUsd + report.totalRoyaltyPaidUsd)},NetProfitUsd,${String.format(Locale.US, "%.2f", report.netProfitUsd)},MarginPct,${String.format(Locale.US, "%.2f", report.profitMarginPct)}")
        appendLine("row_id,source_system,category,title,counterparty,rail,status,gross_usd,royalty_or_fee_usd,net_profit_impact_usd,timestamp_utc,ref_hash")
        report.rows.forEach { r ->
            appendLine(
                listOf(
                    csvEscape(r.rowId),
                    csvEscape(r.sourceSystem),
                    csvEscape(r.filterBucket.label),
                    csvEscape(r.title),
                    csvEscape(r.counterparty),
                    csvEscape(r.railLabel),
                    csvEscape(r.status),
                    String.format(Locale.US, "%.2f", r.grossUsd),
                    String.format(Locale.US, "%.2f", r.royaltyOrFeeUsd),
                    String.format(Locale.US, "%.2f", r.netProfitImpactUsd),
                    csvEscape(r.timestampUtc),
                    csvEscape(r.referenceHash),
                ).joinToString(","),
            )
        }
    }.trimEnd()

    fun toJsonReport(report: RoyaltyProfitSummaryReport): String {
        val root = JSONObject().apply {
            put("schema", "anika.royalty_profit_export.v1")
            put("reportId", report.reportId)
            put("generatedAtUtc", report.generatedAtUtc)
            put("filter", report.activeFilter.name)
            put("reportSha256", report.reportSha256)
            put(
                "summary",
                JSONObject().apply {
                    put("totalGrossRevenueUsd", report.totalGrossRevenueUsd)
                    put("totalRoyaltyRevenueUsd", report.totalRoyaltyRevenueUsd)
                    put("totalRoyaltyPayableUsd", report.totalRoyaltyPayableUsd)
                    put("totalRoyaltyPaidUsd", report.totalRoyaltyPaidUsd)
                    put("totalRefundsUsd", report.totalRefundsUsd)
                    put("totalFeesAndGasUsd", report.totalFeesAndGasUsd)
                    put("netProfitUsd", report.netProfitUsd)
                    put("profitMarginPct", report.profitMarginPct)
                    put("internalOperatingCashUsd", report.internalOperatingCashUsd)
                    put("externalBankCashUsd", report.externalBankCashUsd)
                    put("totalCollateralUsd", report.totalCollateralUsd)
                    put("loansReceivableUsd", report.loansReceivableUsd)
                    put("deferredRevenueUsd", report.deferredRevenueUsd)
                    put("trialBalanceBalanced", report.trialBalanceBalanced)
                    put("activeWriteGrantsCount", report.activeWriteGrantsCount)
                    put("totalAuthorizedMovesUsd", report.totalAuthorizedMovesUsd)
                    put("blockedMoveAttemptsCount", report.blockedMoveAttemptsCount)
                },
            )
            put(
                "railBreakdown",
                JSONArray().apply {
                    report.railBreakdown.forEach { rb ->
                        put(
                            JSONObject()
                                .put("railLabel", rb.railLabel)
                                .put("txCount", rb.txCount)
                                .put("grossVolumeUsd", rb.grossVolumeUsd)
                                .put("netImpactUsd", rb.netImpactUsd),
                        )
                    }
                },
            )
            put(
                "transactions",
                JSONArray().apply {
                    report.rows.forEach { r ->
                        put(
                            JSONObject()
                                .put("rowId", r.rowId)
                                .put("sourceSystem", r.sourceSystem)
                                .put("category", r.filterBucket.name)
                                .put("title", r.title)
                                .put("counterparty", r.counterparty)
                                .put("railLabel", r.railLabel)
                                .put("status", r.status)
                                .put("grossUsd", r.grossUsd)
                                .put("royaltyOrFeeUsd", r.royaltyOrFeeUsd)
                                .put("netProfitImpactUsd", r.netProfitImpactUsd)
                                .put("timestampUtc", r.timestampUtc)
                                .put("referenceHash", r.referenceHash),
                        )
                    }
                },
            )
        }
        return root.toString(2)
    }

    fun toMarkdownReport(report: RoyaltyProfitSummaryReport): String = buildString {
        appendLine("# ANIKA INC — Royalty & Profit Export Report")
        appendLine("- **Report ID:** `${report.reportId}`")
        appendLine("- **Generated (UTC):** `${report.generatedAtUtc}`")
        appendLine("- **Filter:** ${report.activeFilter.label}")
        appendLine("- **SHA-256 Checksum:** `${report.reportSha256}`")
        appendLine()
        appendLine("## Executive Profit & Royalty Summary")
        appendLine("| Metric | Amount (USD) |")
        appendLine("|---|---:|")
        appendLine("| Gross Revenue (Commerce + Royalties + IP) | $${String.format(Locale.US, "%,.2f", report.totalGrossRevenueUsd)} |")
        appendLine("| Royalty Revenue Pool | $${String.format(Locale.US, "%,.2f", report.totalRoyaltyRevenueUsd)} |")
        appendLine("| Royalties Payable (Unpaid) | $${String.format(Locale.US, "%,.2f", report.totalRoyaltyPayableUsd)} |")
        appendLine("| Royalties Disbursed (Paid) | $${String.format(Locale.US, "%,.2f", report.totalRoyaltyPaidUsd)} |")
        appendLine("| Refunds & Adjustments | $${String.format(Locale.US, "%,.2f", report.totalRefundsUsd)} |")
        appendLine("| Clearing Fees & Rail Costs | $${String.format(Locale.US, "%,.2f", report.totalFeesAndGasUsd)} |")
        appendLine("| **Net Profit** | **$${String.format(Locale.US, "%,.2f", report.netProfitUsd)}** (${String.format(Locale.US, "%.2f", report.profitMarginPct)}%) |")
        appendLine("| Internal Operating Cash | $${String.format(Locale.US, "%,.2f", report.internalOperatingCashUsd)} |")
        appendLine("| Authorized Bank Move Volume | $${String.format(Locale.US, "%,.2f", report.totalAuthorizedMovesUsd)} (${report.activeWriteGrantsCount} active grant(s)) |")
        appendLine()
        appendLine("## Transaction & Revenue Ledger (${report.totalRowsMatched} rows)")
        appendLine("| Source | Title | Counterparty | Rail | Status | Gross | Royalty/Fee | Net Impact |")
        appendLine("|---|---|---|---|---|---:|---:|---:|")
        report.rows.forEach { r ->
            appendLine(
                "| ${r.sourceSystem} | ${r.title.replace("|", "/")} | ${r.counterparty.replace("|", "/")} | " +
                    "${r.railLabel} | ${r.status} | $${String.format(Locale.US, "%,.2f", r.grossUsd)} | " +
                    "$${String.format(Locale.US, "%,.2f", r.royaltyOrFeeUsd)} | $${String.format(Locale.US, "%,.2f", r.netProfitImpactUsd)} |",
            )
        }
    }.trimEnd()

    fun toPdfBodyText(report: RoyaltyProfitSummaryReport): String = buildString {
        appendLine("ANIKA INCORPORATED - ROYALTY & PROFIT AUDIT EXPORT")
        appendLine("Report ID: ${report.reportId} | UTC: ${report.generatedAtUtc}")
        appendLine("Filter: ${report.activeFilter.label} | Trial Balance: ${if (report.trialBalanceBalanced) "BALANCED" else "CHECK"}")
        appendLine("--------------------------------------------------------------------")
        appendLine("Gross Revenue: $${String.format(Locale.US, "%,.2f", report.totalGrossRevenueUsd)}")
        appendLine("Royalty Revenue: $${String.format(Locale.US, "%,.2f", report.totalRoyaltyRevenueUsd)} | Payable: $${String.format(Locale.US, "%,.2f", report.totalRoyaltyPayableUsd)} | Paid: $${String.format(Locale.US, "%,.2f", report.totalRoyaltyPaidUsd)}")
        appendLine("Refunds: $${String.format(Locale.US, "%,.2f", report.totalRefundsUsd)} | Fees & Gas: $${String.format(Locale.US, "%,.2f", report.totalFeesAndGasUsd)}")
        appendLine("NET PROFIT: $${String.format(Locale.US, "%,.2f", report.netProfitUsd)} (${String.format(Locale.US, "%.2f", report.profitMarginPct)}% margin)")
        appendLine("Internal Cash: $${String.format(Locale.US, "%,.2f", report.internalOperatingCashUsd)} | Collateral: $${String.format(Locale.US, "%,.2f", report.totalCollateralUsd)}")
        appendLine("Write-Permission Bank Moves: $${String.format(Locale.US, "%,.2f", report.totalAuthorizedMovesUsd)} (${report.activeWriteGrantsCount} active grants, ${report.blockedMoveAttemptsCount} blocked)")
        appendLine("--------------------------------------------------------------------")
        appendLine("TRANSACTIONS (${report.rows.size}):")
        report.rows.take(80).forEachIndexed { idx, r ->
            appendLine("${idx + 1}. [${r.sourceSystem}] ${r.title} | ${r.counterparty} | ${r.railLabel} | ${r.status} | Gross $${String.format(Locale.US, "%,.2f", r.grossUsd)} | Fee/Roy $${String.format(Locale.US, "%,.2f", r.royaltyOrFeeUsd)} | Net $${String.format(Locale.US, "%,.2f", r.netProfitImpactUsd)}")
        }
    }.trimEnd()

    fun recordExportAudit(
        context: Context,
        formatLabel: String,
        report: RoyaltyProfitSummaryReport,
    ): RoyaltyExportAuditRecord {
        val existing = loadExportAudits(context)
        val prevHash = existing.firstOrNull()?.recordSha256 ?: EXPORT_GENESIS_HASH
        val exportId = "EXP-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val now = nowIso()
        val payload = listOf(
            exportId,
            formatLabel,
            report.activeFilter.name,
            report.totalRowsMatched.toString(),
            String.format(Locale.US, "%.2f", report.netProfitUsd),
            report.reportSha256,
            now,
            prevHash,
        ).joinToString("|")
        val rec = RoyaltyExportAuditRecord(
            exportId = exportId,
            formatLabel = formatLabel,
            filterLabel = report.activeFilter.label,
            rowCount = report.totalRowsMatched,
            netProfitUsd = report.netProfitUsd,
            reportSha256 = report.reportSha256,
            exportedAtUtc = now,
            prevHash = prevHash,
            recordSha256 = sha256Hex(payload),
        )
        val updated = listOf(rec) + existing
        val arr = JSONArray().apply {
            updated.forEach { e ->
                put(
                    JSONObject()
                        .put("exportId", e.exportId)
                        .put("formatLabel", e.formatLabel)
                        .put("filterLabel", e.filterLabel)
                        .put("rowCount", e.rowCount)
                        .put("netProfitUsd", e.netProfitUsd)
                        .put("reportSha256", e.reportSha256)
                        .put("exportedAtUtc", e.exportedAtUtc)
                        .put("prevHash", e.prevHash)
                        .put("recordSha256", e.recordSha256),
                )
            }
        }
        context.applicationContext.getSharedPreferences(EXPORT_LOG_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_EXPORT_AUDIT_CHAIN, arr.toString())
            .apply()
        return rec
    }

    fun loadExportAudits(context: Context): List<RoyaltyExportAuditRecord> {
        val raw = context.applicationContext.getSharedPreferences(EXPORT_LOG_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_EXPORT_AUDIT_CHAIN, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                RoyaltyExportAuditRecord(
                    exportId = o.optString("exportId"),
                    formatLabel = o.optString("formatLabel"),
                    filterLabel = o.optString("filterLabel"),
                    rowCount = o.optInt("rowCount", 0),
                    netProfitUsd = o.optDouble("netProfitUsd", 0.0),
                    reportSha256 = o.optString("reportSha256"),
                    exportedAtUtc = o.optString("exportedAtUtc"),
                    prevHash = o.optString("prevHash"),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun verifyExportAuditChain(context: Context): ChainVerificationSummary {
        val records = loadExportAudits(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(0, true, null, EXPORT_GENESIS_HASH, "No export snapshots recorded yet.")
        }
        val chrono = records.reversed()
        var expectedPrev = EXPORT_GENESIS_HASH
        for (idx in chrono.indices) {
            val r = chrono[idx]
            val filterName = RoyaltyProfitFilter.entries.firstOrNull { it.label == r.filterLabel }?.name ?: r.filterLabel
            val recomputed = sha256Hex(
                listOf(
                    r.exportId,
                    r.formatLabel,
                    filterName,
                    r.rowCount.toString(),
                    String.format(Locale.US, "%.2f", r.netProfitUsd),
                    r.reportSha256,
                    r.exportedAtUtc,
                    r.prevHash,
                ).joinToString("|"),
            )
            if (r.prevHash != expectedPrev || r.recordSha256 != recomputed) {
                return ChainVerificationSummary(records.size, false, idx, records.first().recordSha256, "Export audit chain broken at index $idx.")
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.first().recordSha256,
            message = "${records.size} royalty/profit export audit(s) verified intact.",
        )
    }
}
