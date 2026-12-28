package com.example.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.data.model.FinOsRoyaltyStatementEntity
import com.example.finos.FinOsFinancialStatements
import com.example.wallet.RoyaltyAllocation
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class ExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
) {
    CSV(label = "CSV", extension = "csv", mimeType = "text/csv"),
    TXT(label = "Summary TXT", extension = "txt", mimeType = "text/plain"),
    JSON(label = "JSON", extension = "json", mimeType = "application/json"),
}

data class RoyaltySplitLogEntry(
    val id: String,
    val timestampUtc: String,
    val partnerName: String,
    val agreementRef: String,
    val assetOrScope: String,
    val grossBaseUsd: Double,
    val royaltyRatePercent: Double,
    val incomingRoyaltyUsd: Double,
    val creatorPaidOutUsd: Double = 0.0,
    val status: String,
    val notes: String = "",
)

data class ProfitLogEntry(
    val id: String,
    val timestampUtc: String,
    val source: String,
    val unitLabel: String, // e.g., "USD" or "Chips"
    val stakeOrCost: Double,
    val payoutOrRevenue: Double,
    val netProfit: Double,
    val status: String,
    val notes: String = "",
)

data class IpCollateralExportEntry(
    val id: String,
    val title: String,
    val category: String,
    val tokenStandard: String,
    val tokenId: String,
    val contractAddress: String,
    val walletAddress: String,
    val chainId: Long,
    val valuationUsd: Double,
    val borrowingBaseUsd: Double,
    val status: String,
    val verifiedHolder: Boolean,
    val signatureVerified: Boolean,
    val walletTxHash: String? = null,
    val txReceiptStatus: String? = null,
    val txBlockNumber: Long? = null,
    val txGasUsed: Long? = null,
    val gasPaymentMode: String = "ETH_NATIVE",
    val gasTokenSymbol: String = "ETH",
    val baseScanUrl: String = "",
)

data class RoyaltyProfitExportPayload(
    val reportTitle: String,
    val beneficiary: String = "Leonard Garcia / Anika Incorporated",
    val generatedAtUtc: String = RoyaltyProfitExportEngine.nowIsoUtc(),
    val profitUnitLabel: String = "USD",
    val totalGrossRevenueUsd: Double = 0.0,
    val totalIncomingRoyaltiesUsd: Double = 0.0,
    val totalCreatorPaidOutUsd: Double = 0.0,
    val totalProfitAmount: Double = 0.0,
    val totalLossAmount: Double = 0.0,
    val netProfitAmount: Double = totalProfitAmount - totalLossAmount,
    val royaltyLogs: List<RoyaltySplitLogEntry> = emptyList(),
    val profitLogs: List<ProfitLogEntry> = emptyList(),
    val ipCollateralLogs: List<IpCollateralExportEntry> = emptyList(),
    val gasPaymentNote: String = "",
    val disclosureNote: String = "Local record export only. No external bank transfer, payment, or on-chain settlement is executed by this file. Creator payout rate is 0.0% ($0.00 paid out by creator).",
)

data class RoyaltyProfitExportDocument(
    val format: ExportFormat,
    val fileName: String,
    val content: String,
)

object RoyaltyProfitExportEngine {

    fun nowIsoUtc(epochMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(epochMs))
    }

    fun fileTimestampSlug(epochMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(epochMs))
    }

    fun buildDocument(
        payload: RoyaltyProfitExportPayload,
        format: ExportFormat,
        slugPrefix: String = "royalty_profit_summary",
    ): RoyaltyProfitExportDocument {
        val cleanSlug = slugPrefix
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9_]+"), "_")
            .trim('_')
            .ifBlank { "royalty_profit_summary" }
        val fileName = "${cleanSlug}_${fileTimestampSlug()}.${format.extension}"
        val content = when (format) {
            ExportFormat.CSV -> formatCsv(payload)
            ExportFormat.TXT -> formatTextSummary(payload)
            ExportFormat.JSON -> formatJson(payload)
        }
        return RoyaltyProfitExportDocument(
            format = format,
            fileName = fileName,
            content = content,
        )
    }

    fun fromFinOs(
        statements: FinOsFinancialStatements,
        royalties: List<FinOsRoyaltyStatementEntity>,
        title: String = "ANIKA FinOS Royalty Split & Profit Summary",
    ): RoyaltyProfitExportPayload {
        val royaltyLogs = royalties.map { stmt ->
            RoyaltySplitLogEntry(
                id = stmt.statementId,
                timestampUtc = stmt.updatedAtUtc,
                partnerName = stmt.licenseeName,
                agreementRef = stmt.agreementRef,
                assetOrScope = stmt.assetTitle,
                grossBaseUsd = stmt.grossRevenueCents / 100.0,
                royaltyRatePercent = stmt.royaltyRateBps / 100.0,
                incomingRoyaltyUsd = stmt.payableRoyaltyCents / 100.0,
                creatorPaidOutUsd = 0.0,
                status = if (stmt.payoutStatus == "PAID") "COLLECTED_LOCAL" else stmt.payoutStatus,
                notes = "${stmt.meteredUsageCount} uses • Period ${stmt.periodLabel}" +
                    if (stmt.universalTxId.isNotBlank()) " • Ref ${stmt.universalTxId}" else "",
            )
        }

        val collectedUsd = statements.royaltyRevenueCollectedCents / 100.0
        val recognizedRevUsd = statements.recognizedRevenueCents / 100.0
        val refundUsd = statements.refundExpenseCents / 100.0
        val totalGross = (royalties.sumOf { it.grossRevenueCents } / 100.0) + recognizedRevUsd

        val profitLogs = buildList {
            add(
                ProfitLogEntry(
                    id = "REV-SUB-REC",
                    timestampUtc = nowIsoUtc(),
                    source = "Recognized Subscription & Invoice Revenue",
                    unitLabel = "USD",
                    stakeOrCost = refundUsd,
                    payoutOrRevenue = recognizedRevUsd,
                    netProfit = recognizedRevUsd - refundUsd,
                    status = if (statements.isTrialBalanceBalanced) "TRIAL_BALANCE_BALANCED" else "REVIEW_REQUIRED",
                    notes = "Internal ledger summary",
                ),
            )
            add(
                ProfitLogEntry(
                    id = "REV-ROY-COL",
                    timestampUtc = nowIsoUtc(),
                    source = "Garcia Sounds Incoming Royalties Collected",
                    unitLabel = "USD",
                    stakeOrCost = 0.0,
                    payoutOrRevenue = collectedUsd,
                    netProfit = collectedUsd,
                    status = "INCOMING_TO_CREATOR",
                    notes = "Creator paid out: $0.00",
                ),
            )
        }

        return RoyaltyProfitExportPayload(
            reportTitle = title,
            profitUnitLabel = "USD",
            totalGrossRevenueUsd = totalGross,
            totalIncomingRoyaltiesUsd = royaltyLogs.sumOf { it.incomingRoyaltyUsd },
            totalCreatorPaidOutUsd = 0.0,
            totalProfitAmount = recognizedRevUsd + collectedUsd,
            totalLossAmount = refundUsd,
            netProfitAmount = (recognizedRevUsd + collectedUsd) - refundUsd,
            royaltyLogs = royaltyLogs,
            profitLogs = profitLogs,
        )
    }

    fun fromCalculatorAllocations(
        grossBaseUsd: Double,
        allocations: List<RoyaltyAllocation>,
        profitLogs: List<ProfitLogEntry> = emptyList(),
        title: String = "Anika Inc Incoming Royalty Split Calculator Summary",
    ): RoyaltyProfitExportPayload {
        val nowUtc = nowIsoUtc()
        val logs = allocations.map { alloc ->
            RoyaltySplitLogEntry(
                id = "CALC-${alloc.partnerKey}",
                timestampUtc = nowUtc,
                partnerName = alloc.partnerName,
                agreementRef = alloc.partnerKey,
                assetOrScope = alloc.settlementRail,
                grossBaseUsd = grossBaseUsd,
                royaltyRatePercent = alloc.royaltyPercent,
                incomingRoyaltyUsd = alloc.allocationUsd,
                creatorPaidOutUsd = 0.0,
                status = "CALCULATED_INCOMING",
                notes = "Paid by partner to creator (0% paid by creator)",
            )
        }
        val totalIncoming = logs.sumOf { it.incomingRoyaltyUsd }
        return RoyaltyProfitExportPayload(
            reportTitle = title,
            profitUnitLabel = "USD",
            totalGrossRevenueUsd = grossBaseUsd,
            totalIncomingRoyaltiesUsd = totalIncoming,
            totalCreatorPaidOutUsd = 0.0,
            totalProfitAmount = totalIncoming,
            totalLossAmount = 0.0,
            netProfitAmount = totalIncoming,
            royaltyLogs = logs,
            profitLogs = profitLogs,
        )
    }

    fun formatCsv(payload: RoyaltyProfitExportPayload): String = buildString {
        appendLine("record_type,id,timestamp_utc,party_or_source,reference_or_unit,asset_or_scope,gross_or_cost,rate_percent,incoming_or_payout,creator_paid_out,net_amount,status,notes")

        payload.royaltyLogs.forEach { r ->
            appendCsvRow(
                listOf(
                    "ROYALTY_SPLIT",
                    r.id,
                    r.timestampUtc,
                    r.partnerName,
                    r.agreementRef,
                    r.assetOrScope,
                    formatDecimal(r.grossBaseUsd),
                    formatDecimal(r.royaltyRatePercent),
                    formatDecimal(r.incomingRoyaltyUsd),
                    formatDecimal(r.creatorPaidOutUsd),
                    formatDecimal(r.incomingRoyaltyUsd - r.creatorPaidOutUsd),
                    r.status,
                    r.notes,
                ),
            )
        }

        payload.profitLogs.forEach { p ->
            appendCsvRow(
                listOf(
                    "PROFIT_RECORD",
                    p.id,
                    p.timestampUtc,
                    p.source,
                    p.unitLabel,
                    p.source,
                    formatDecimal(p.stakeOrCost),
                    "",
                    formatDecimal(p.payoutOrRevenue),
                    "0.00",
                    formatDecimal(p.netProfit),
                    p.status,
                    p.notes,
                ),
            )
        }

        payload.ipCollateralLogs.forEach { ip ->
            val details = buildString {
                append("contract=${ip.contractAddress}; wallet=${ip.walletAddress}; chain=${ip.chainId}")
                append("; holderVerified=${ip.verifiedHolder}; eip191Verified=${ip.signatureVerified}")
                append("; gasMode=${ip.gasPaymentMode} (${ip.gasTokenSymbol})")
                if (!ip.walletTxHash.isNullOrBlank()) append("; tx=${ip.walletTxHash}")
                if (!ip.txReceiptStatus.isNullOrBlank()) append("; receipt=${ip.txReceiptStatus}")
                if (ip.txBlockNumber != null) append("; block=${ip.txBlockNumber}")
                if (ip.txGasUsed != null) append("; gasUsed=${ip.txGasUsed}")
                if (ip.baseScanUrl.isNotBlank()) append("; explorer=${ip.baseScanUrl}")
            }
            appendCsvRow(
                listOf(
                    "IP_COLLATERAL",
                    ip.id,
                    payload.generatedAtUtc,
                    ip.title,
                    "${ip.tokenStandard}#${ip.tokenId}",
                    ip.category,
                    formatDecimal(ip.valuationUsd),
                    "50.00",
                    formatDecimal(ip.borrowingBaseUsd),
                    "0.00",
                    formatDecimal(ip.borrowingBaseUsd),
                    ip.status,
                    details,
                ),
            )
        }

        appendCsvRow(
            listOf(
                "SUMMARY_TOTALS",
                "TOTAL",
                payload.generatedAtUtc,
                payload.beneficiary,
                payload.profitUnitLabel,
                payload.reportTitle,
                formatDecimal(payload.totalGrossRevenueUsd),
                "0.00",
                formatDecimal(payload.totalIncomingRoyaltiesUsd),
                formatDecimal(payload.totalCreatorPaidOutUsd),
                formatDecimal(payload.netProfitAmount),
                "LOCAL_EXPORT_ONLY",
                payload.disclosureNote,
            ),
        )
    }.trimEnd()

    fun formatTextSummary(payload: RoyaltyProfitExportPayload): String = buildString {
        val bar = "=".repeat(64)
        val sep = "-".repeat(64)
        appendLine(bar)
        appendLine(payload.reportTitle.uppercase(Locale.US))
        appendLine("Beneficiary: ${payload.beneficiary}")
        appendLine("Generated (UTC): ${payload.generatedAtUtc}")
        appendLine(bar)
        appendLine()
        appendLine("SUMMARY TOTALS")
        appendLine(sep)
        appendLine("Gross Revenue Base (USD):      $${formatMoney(payload.totalGrossRevenueUsd)}")
        appendLine("Incoming Royalties Owed (USD): $${formatMoney(payload.totalIncomingRoyaltiesUsd)}")
        appendLine("Creator Paid Out (USD):        $${formatMoney(payload.totalCreatorPaidOutUsd)} (0.0%)")
        appendLine("Total Gains (${payload.profitUnitLabel}):           ${formatUnitAmount(payload.totalProfitAmount, payload.profitUnitLabel)}")
        appendLine("Total Losses (${payload.profitUnitLabel}):          ${formatUnitAmount(payload.totalLossAmount, payload.profitUnitLabel)}")
        appendLine("Net Profit (${payload.profitUnitLabel}):            ${formatUnitAmount(payload.netProfitAmount, payload.profitUnitLabel)}")
        appendLine()
        appendLine("ROYALTY SPLIT LOGS (${payload.royaltyLogs.size} entries)")
        appendLine(sep)
        if (payload.royaltyLogs.isEmpty()) {
            appendLine("No royalty split entries recorded yet.")
        } else {
            payload.royaltyLogs.forEachIndexed { idx, r ->
                appendLine(
                    "${idx + 1}. [${r.status}] ${r.partnerName} (${r.agreementRef})",
                )
                appendLine(
                    "   Asset/Scope: ${r.assetOrScope}",
                )
                appendLine(
                    "   Base: $${formatMoney(r.grossBaseUsd)} | Rate: ${formatDecimal(r.royaltyRatePercent)}% -> Incoming: $${formatMoney(r.incomingRoyaltyUsd)} | Creator Paid: $${formatMoney(r.creatorPaidOutUsd)}",
                )
                if (r.notes.isNotBlank()) {
                    appendLine("   Notes: ${r.notes}")
                }
                appendLine("   Logged: ${r.timestampUtc} | ID: ${r.id}")
            }
        }
        appendLine()
        appendLine("PROFIT & OUTCOME RECORDS (${payload.profitLogs.size} entries)")
        appendLine(sep)
        if (payload.profitLogs.isEmpty()) {
            appendLine("No profit records logged yet.")
        } else {
            payload.profitLogs.forEachIndexed { idx, p ->
                val sign = if (p.netProfit >= 0) "+" else ""
                appendLine(
                    "${idx + 1}. [${p.status}] ${p.source} | Cost: ${formatUnitAmount(p.stakeOrCost, p.unitLabel)} | Return: ${formatUnitAmount(p.payoutOrRevenue, p.unitLabel)} | Net: $sign${formatUnitAmount(p.netProfit, p.unitLabel)}",
                )
                if (p.notes.isNotBlank()) {
                    appendLine("   Notes: ${p.notes}")
                }
                appendLine("   Logged: ${p.timestampUtc} | ID: ${p.id}")
            }
        }
        if (payload.ipCollateralLogs.isNotEmpty()) {
            appendLine()
            appendLine("WEB3 IP COLLATERAL & GAS RECORDS (${payload.ipCollateralLogs.size} entries)")
            appendLine(sep)
            val totalVal = payload.ipCollateralLogs.sumOf { it.valuationUsd }
            val totalBase = payload.ipCollateralLogs.sumOf { it.borrowingBaseUsd }
            appendLine("Total Declared IP (USD):       $${formatMoney(totalVal)}")
            appendLine("Total 50% Borrowing Base:      $${formatMoney(totalBase)}")
            if (payload.gasPaymentNote.isNotBlank()) {
                appendLine("Gas Payment Config:            ${payload.gasPaymentNote}")
            }
            payload.ipCollateralLogs.forEachIndexed { idx, ip ->
                appendLine(
                    "${idx + 1}. [${ip.status}] ${ip.title} (${ip.tokenStandard} #${ip.tokenId} • ${ip.category})",
                )
                appendLine(
                    "   Value: $${formatMoney(ip.valuationUsd)} | 50% Line: $${formatMoney(ip.borrowingBaseUsd)} | Gas Mode: ${ip.gasPaymentMode} (${ip.gasTokenSymbol})",
                )
                appendLine(
                    "   Contract: ${ip.contractAddress} | Wallet: ${ip.walletAddress}",
                )
                appendLine(
                    "   Holder Verified: ${ip.verifiedHolder} | EIP-191 Signed: ${ip.signatureVerified}" +
                        (ip.txReceiptStatus?.let { " | Receipt: $it" } ?: "") +
                        (ip.txBlockNumber?.let { " (block $it)" } ?: "") +
                        (ip.txGasUsed?.let { " [gasUsed=$it]" } ?: ""),
                )
                if (ip.baseScanUrl.isNotBlank()) {
                    appendLine("   BaseScan: ${ip.baseScanUrl}")
                }
            }
        }
        appendLine()
        appendLine("TRANSPARENCY DISCLOSURE")
        appendLine(sep)
        appendLine(payload.disclosureNote)
        appendLine(bar)
    }.trimEnd()

    fun formatJson(payload: RoyaltyProfitExportPayload): String {
        val root = JSONObject()
        root.put("schema", "anika.royalty_profit_summary.v1")
        root.put("reportTitle", payload.reportTitle)
        root.put("beneficiary", payload.beneficiary)
        root.put("generatedAtUtc", payload.generatedAtUtc)
        root.put("disclosureNote", payload.disclosureNote)

        val totals = JSONObject()
        totals.put("profitUnit", payload.profitUnitLabel)
        totals.put("totalGrossRevenueUsd", round2(payload.totalGrossRevenueUsd))
        totals.put("totalIncomingRoyaltiesUsd", round2(payload.totalIncomingRoyaltiesUsd))
        totals.put("totalCreatorPaidOutUsd", round2(payload.totalCreatorPaidOutUsd))
        totals.put("totalProfitAmount", round2(payload.totalProfitAmount))
        totals.put("totalLossAmount", round2(payload.totalLossAmount))
        totals.put("netProfitAmount", round2(payload.netProfitAmount))
        root.put("totals", totals)

        val royaltiesArr = JSONArray()
        payload.royaltyLogs.forEach { r ->
            royaltiesArr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("timestampUtc", r.timestampUtc)
                    put("partnerName", r.partnerName)
                    put("agreementRef", r.agreementRef)
                    put("assetOrScope", r.assetOrScope)
                    put("grossBaseUsd", round2(r.grossBaseUsd))
                    put("royaltyRatePercent", round2(r.royaltyRatePercent))
                    put("incomingRoyaltyUsd", round2(r.incomingRoyaltyUsd))
                    put("creatorPaidOutUsd", round2(r.creatorPaidOutUsd))
                    put("status", r.status)
                    put("notes", r.notes)
                },
            )
        }
        root.put("royaltySplitLogs", royaltiesArr)

        val profitsArr = JSONArray()
        payload.profitLogs.forEach { p ->
            profitsArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("timestampUtc", p.timestampUtc)
                    put("source", p.source)
                    put("unitLabel", p.unitLabel)
                    put("stakeOrCost", round2(p.stakeOrCost))
                    put("payoutOrRevenue", round2(p.payoutOrRevenue))
                    put("netProfit", round2(p.netProfit))
                    put("status", p.status)
                    put("notes", p.notes)
                },
            )
        }
        root.put("profitRecords", profitsArr)

        if (payload.ipCollateralLogs.isNotEmpty() || payload.gasPaymentNote.isNotBlank()) {
            root.put("gasPaymentNote", payload.gasPaymentNote)
            val ipArr = JSONArray()
            payload.ipCollateralLogs.forEach { ip ->
                ipArr.put(
                    JSONObject().apply {
                        put("id", ip.id)
                        put("title", ip.title)
                        put("category", ip.category)
                        put("tokenStandard", ip.tokenStandard)
                        put("tokenId", ip.tokenId)
                        put("contractAddress", ip.contractAddress)
                        put("walletAddress", ip.walletAddress)
                        put("chainId", ip.chainId)
                        put("valuationUsd", round2(ip.valuationUsd))
                        put("borrowingBaseUsd", round2(ip.borrowingBaseUsd))
                        put("status", ip.status)
                        put("verifiedHolder", ip.verifiedHolder)
                        put("signatureVerified", ip.signatureVerified)
                        put("walletTxHash", ip.walletTxHash ?: JSONObject.NULL)
                        put("txReceiptStatus", ip.txReceiptStatus ?: JSONObject.NULL)
                        put("txBlockNumber", ip.txBlockNumber ?: JSONObject.NULL)
                        put("txGasUsed", ip.txGasUsed ?: JSONObject.NULL)
                        put("gasPaymentMode", ip.gasPaymentMode)
                        put("gasTokenSymbol", ip.gasTokenSymbol)
                        put("baseScanUrl", ip.baseScanUrl)
                    },
                )
            }
            root.put("ipCollateralRecords", ipArr)
        }
        return root.toString(2)
    }

    fun writeDocumentToUri(context: Context, uri: Uri, content: String): Result<Unit> = runCatching {
        val stream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Could not open selected file destination.")
        stream.use { out ->
            out.write(content.toByteArray(Charsets.UTF_8))
            out.flush()
        }
    }

    fun shareDocument(context: Context, doc: RoyaltyProfitExportDocument): Result<Unit> = runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = doc.format.mimeType
            putExtra(Intent.EXTRA_SUBJECT, doc.fileName)
            putExtra(Intent.EXTRA_TEXT, doc.content)
        }
        val chooser = Intent.createChooser(intent, "Share ${doc.format.label} Summary").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun StringBuilder.appendCsvRow(values: List<String>) {
        appendLine(values.joinToString(",") { escapeCsv(it) })
    }

    fun escapeCsv(raw: String): String {
        val needsQuotes = raw.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"" + raw.replace("\"", "\"\"") + "\""
        } else {
            raw
        }
    }

    private fun formatDecimal(value: Double): String = String.format(Locale.US, "%.2f", value)

    private fun formatMoney(value: Double): String = String.format(Locale.US, "%,.2f", value)

    private fun formatUnitAmount(value: Double, unit: String): String =
        if (unit.equals("USD", ignoreCase = true)) {
            "$${formatMoney(value)}"
        } else {
            "${String.format(Locale.US, "%,.0f", value)} $unit"
        }

    private fun round2(value: Double): Double = Math.round(value * 100.0) / 100.0
}
