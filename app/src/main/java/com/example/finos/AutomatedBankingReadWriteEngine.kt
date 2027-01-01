package com.example.finos

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.wallet.BASE_MAINNET_CHAIN_ID
import com.example.wallet.BaseIpRoyaltyContractEngine
import com.example.wallet.BaseWalletConnectionUtilities
import com.example.wallet.GoogleWeeklySettlementEngine
import com.example.wallet.LeonardGarciaRegistry
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.BigInteger
import java.util.Locale
import java.util.UUID

private const val AUTO_BANK_PREFS = "anika_automated_banking_rw_v1"
private const val KEY_AUTO_BANK_CHAIN = "auto_bank_exec_chain_json"
const val AUTO_BANK_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class AutoBankToolMode(val label: String) {
    READ("READ (Safe Telemetry)"),
    WRITE("WRITE (Permission-Gated)"),
}

enum class AutoBankToolKind(
    val mode: AutoBankToolMode,
    val shortLabel: String,
    val requiredScope: BankWriteScope?,
    val description: String,
) {
    READ_LIQUIDITY_CASHFLOW(
        mode = AutoBankToolMode.READ,
        shortLabel = "Liquidity & Cashflow",
        requiredScope = null,
        description = "Read-only consolidated FinOS operating cash, reserved escrow, external bank link cash, and payable royalty load.",
    ),
    READ_ROUTING_COMPLIANCE_DOSSIER(
        mode = AutoBankToolMode.READ,
        shortLabel = "Routing & OFAC Dossier",
        requiredScope = null,
        description = "Validate ABA 3-7-1 / IBAN mod-97 / BIC ISO 9362 and OFAC SDN country screening with zero balance mutation.",
    ),
    READ_CAMT053_RECONCILE_AUDIT(
        mode = AutoBankToolMode.READ,
        shortLabel = "CAMT.053 Reconcile",
        requiredScope = null,
        description = "Compare bank statement settlement lines against expected ledger totals and emit a SHA-256 reconciliation receipt.",
    ),
    READ_PAYMENT_RAIL_ROUTER(
        mode = AutoBankToolMode.READ,
        shortLabel = "Optimal Rail Router",
        requiredScope = null,
        description = "Rank FedNow, TCH RTP, Fedwire, Same-Day ACH, Standard ACH, and Base L2 USDC by fee, cap, and settlement finality.",
    ),
    WRITE_TREASURY_LIQUIDITY_SWEEP(
        mode = AutoBankToolMode.WRITE,
        shortLabel = "Auto Treasury Sweep",
        requiredScope = BankWriteScope.TREASURY_TRANSFER_WRITE,
        description = "Execute guarded internal entity liquidity sweep under an ACTIVE TREASURY_TRANSFER_WRITE grant and daily limit.",
    ),
    WRITE_FEDNOW_ISO20022_STAGE(
        mode = AutoBankToolMode.WRITE,
        shortLabel = "Auto FedNow pacs.008",
        requiredScope = BankWriteScope.FEDNOW_ISO_WRITE,
        description = "Run OFAC + routing gate and write a grant-stamped ISO 20022 pacs.008 transfer packet under FEDNOW_ISO_WRITE.",
    ),
    WRITE_NACHA_ACH_ROYALTY_BATCH(
        mode = AutoBankToolMode.WRITE,
        shortLabel = "Auto NACHA Batch",
        requiredScope = BankWriteScope.NACHA_ACH_WRITE,
        description = "Validate receiver ABA and write a 94-character NACHA CCD disbursement file gated by NACHA_ACH_WRITE.",
    ),
    WRITE_PROFIT_ROYALTY_WATERFALL(
        mode = AutoBankToolMode.WRITE,
        shortLabel = "Auto Royalty Waterfall",
        requiredScope = BankWriteScope.ROYALTY_DISBURSAL_WRITE,
        description = "Compute net profit/tax split and trigger permission-gated royalty lockbox disbursal under ROYALTY_DISBURSAL_WRITE.",
    ),
    WRITE_BASE_8453_USDC_INTENT(
        mode = AutoBankToolMode.WRITE,
        shortLabel = "Auto Base USDC Intent",
        requiredScope = BankWriteScope.BASE_USDC_WRITE,
        description = "Stage Base Mainnet (8453) USDC ERC-20 transfer calldata + EIP-681 URI gated by BASE_USDC_WRITE.",
    ),
}

data class AutoBankExecutionRecord(
    val execId: String,
    val tool: AutoBankToolKind,
    val mode: AutoBankToolMode,
    val outcomeLabel: String,
    val grantId: String,
    val amountUsd: Double,
    val targetSummary: String,
    val artifactSha256: String,
    val createdAtUtc: String,
    val prevHash: String,
    val recordSha256: String,
)

data class AutoBankReadExecutionResult(
    val record: AutoBankExecutionRecord,
    val liquidityTotalUsd: Double = 0.0,
    val pendingRoyaltiesUsd: Double = 0.0,
    val complianceClear: Boolean = true,
    val routingValid: Boolean = true,
    val reconcileBalanced: Boolean = true,
    val railQuotes: List<PaymentRailQuote> = emptyList(),
    val summaryReport: String,
    val updatedHistory: List<AutoBankExecutionRecord>,
)

data class AutoBankWriteExecutionResult(
    val authorized: Boolean,
    val record: AutoBankExecutionRecord,
    val guardedMoveResult: GuardedMoneyMoveResult? = null,
    val eip681Uri: String? = null,
    val calldataHex: String? = null,
    val artifactBody: String,
    val updatedGrants: List<BankWritePermissionGrant>,
    val updatedHistory: List<AutoBankExecutionRecord>,
)

/**
 * Automated Banking Read & Write Tool Suite:
 * - READ tools execute non-mutating financial telemetry, compliance, reconciliation, and rail quotes.
 * - WRITE tools enforce ACTIVE SHA-256 BankWritePermissionGrant verification, OFAC clearing, and per-tx/daily limits.
 */
object AutomatedBankingReadWriteEngine {

    const val NOTICE =
        "Automated Banking Read & Write Tools: non-mutating READ analytics (liquidity, ABA/IBAN/BIC + OFAC dossier, " +
            "CAMT.053 reconcile, rail routing) paired with strict SHA-256 grant-gated WRITE automations."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    private fun canonicalRecordBody(
        execId: String,
        toolName: String,
        modeName: String,
        outcomeLabel: String,
        grantId: String,
        amountUsd: Double,
        targetSummary: String,
        artifactSha256: String,
        createdAtUtc: String,
        prevHash: String,
    ): String = listOf(
        execId,
        toolName,
        modeName,
        outcomeLabel,
        grantId,
        String.format(Locale.US, "%.2f", amountUsd),
        targetSummary,
        artifactSha256,
        createdAtUtc,
        prevHash,
    ).joinToString("|")

    private fun appendAuditRecord(
        context: Context,
        tool: AutoBankToolKind,
        outcomeLabel: String,
        grantId: String,
        amountUsd: Double,
        targetSummary: String,
        artifactPayload: String,
    ): Pair<AutoBankExecutionRecord, List<AutoBankExecutionRecord>> {
        val existing = loadExecutionHistory(context)
        val prevHash = existing.firstOrNull()?.recordSha256 ?: AUTO_BANK_GENESIS_HASH
        val id = "ABK-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()
        val artifactSha = sha256Hex(artifactPayload)
        val sha = sha256Hex(
            canonicalRecordBody(
                execId = id,
                toolName = tool.name,
                modeName = tool.mode.name,
                outcomeLabel = outcomeLabel,
                grantId = grantId,
                amountUsd = amountUsd,
                targetSummary = targetSummary,
                artifactSha256 = artifactSha,
                createdAtUtc = ts,
                prevHash = prevHash,
            ),
        )
        val record = AutoBankExecutionRecord(
            execId = id,
            tool = tool,
            mode = tool.mode,
            outcomeLabel = outcomeLabel,
            grantId = grantId,
            amountUsd = amountUsd,
            targetSummary = targetSummary,
            artifactSha256 = artifactSha,
            createdAtUtc = ts,
            prevHash = prevHash,
            recordSha256 = sha,
        )
        val updated = listOf(record) + existing
        val arr = JSONArray().apply {
            updated.forEach { r ->
                put(
                    JSONObject()
                        .put("execId", r.execId)
                        .put("tool", r.tool.name)
                        .put("mode", r.mode.name)
                        .put("outcomeLabel", r.outcomeLabel)
                        .put("grantId", r.grantId)
                        .put("amountUsd", r.amountUsd)
                        .put("targetSummary", r.targetSummary)
                        .put("artifactSha256", r.artifactSha256)
                        .put("createdAtUtc", r.createdAtUtc)
                        .put("prevHash", r.prevHash)
                        .put("recordSha256", r.recordSha256),
                )
            }
        }
        context.applicationContext.getSharedPreferences(AUTO_BANK_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_AUTO_BANK_CHAIN, arr.toString()).apply()
        return record to updated
    }

    /** READ TOOL 1: Liquidity & Cashflow Snapshot across FinOS Treasury & Royalty obligations. */
    fun readLiquidityAndCashflow(
        context: Context,
        finOsState: AnikaFinOsUiState,
    ): AutoBankReadExecutionResult {
        val internalCash = finOsState.statements.internalCashCents / 100.0
        val externalCash = finOsState.statements.externalConnectedCashCents / 100.0
        val totalLiquid = ((internalCash + externalCash) * 100.0).toLong() / 100.0
        val pendingRoyalties = finOsState.royaltyStatements
            .filter { !it.payoutStatus.equals("PAID", ignoreCase = true) }
            .sumOf { it.payableRoyaltyCents } / 100.0
        val runway = BankSkillsAndWritePermissionsEngine.computeTreasuryRunwayAndDscr(
            liquidCashUsd = totalLiquid.coerceAtLeast(0.0),
            monthlyOperatingBurnUsd = 18_500.0,
            monthlyDebtServiceUsd = 4_200.0,
            monthlyNetInflowUsd = (finOsState.statements.recognizedRevenueCents / 100.0).coerceAtLeast(22_000.0),
        )
        val report = JSONObject().apply {
            put("tool", AutoBankToolKind.READ_LIQUIDITY_CASHFLOW.name)
            put("internalCashUsd", internalCash)
            put("externalConnectedCashUsd", externalCash)
            put("totalLiquidUsd", totalLiquid)
            put("pendingRoyaltiesUsd", pendingRoyalties)
            put("healthStatus", runway.healthStatus)
            put("dscr", runway.debtServiceCoverageRatio)
            put("advisory", runway.advisory)
        }.toString(2)
        val (rec, all) = appendAuditRecord(
            context = context,
            tool = AutoBankToolKind.READ_LIQUIDITY_CASHFLOW,
            outcomeLabel = "READ_OK (${runway.healthStatus})",
            grantId = "READ_ONLY",
            amountUsd = totalLiquid,
            targetSummary = "Liquid=$${String.format(Locale.US, "%,.2f", totalLiquid)} • PendingRoyalties=$${String.format(Locale.US, "%,.2f", pendingRoyalties)}",
            artifactPayload = report,
        )
        return AutoBankReadExecutionResult(
            record = rec,
            liquidityTotalUsd = totalLiquid,
            pendingRoyaltiesUsd = pendingRoyalties,
            summaryReport = report,
            updatedHistory = all,
        )
    }

    /** READ TOOL 2: Unified ABA / IBAN / BIC + OFAC Compliance Read Dossier. */
    fun readRoutingAndComplianceDossier(
        context: Context,
        routingOrIbanOrBic: String,
        counterpartyName: String,
        countryCode: String = "US",
    ): AutoBankReadExecutionResult {
        val cleanCode = routingOrIbanOrBic.trim()
        val aba = if (cleanCode.all { it.isDigit() } && cleanCode.length == 9) {
            BankingConnectionsAndRailsEngine.validateAbaRouting(cleanCode)
        } else {
            null
        }
        val iban = if (cleanCode.length >= 15 && cleanCode.take(2).all { it.isLetter() }) {
            BankingConnectionsAndRailsEngine.validateIban(cleanCode)
        } else {
            null
        }
        val bic = if (aba == null && iban == null && cleanCode.length in 8..11) {
            BankingConnectionsAndRailsEngine.validateBicSwift(cleanCode)
        } else {
            null
        }
        val routingValid = (aba?.valid == true) || (iban?.valid == true) || (bic?.valid == true)
        val ofac = BankingConnectionsAndRailsEngine.screenOfacCounterparty(counterpartyName, countryCode)
        val report = JSONObject().apply {
            put("tool", AutoBankToolKind.READ_ROUTING_COMPLIANCE_DOSSIER.name)
            put("identifier", cleanCode)
            put("routingValid", routingValid)
            put("routingDetail", aba?.detail ?: iban?.detail ?: bic?.detail ?: "Unrecognized routing/IBAN/BIC length.")
            put("ofacClear", ofac.clear)
            put("ofacRiskLabel", ofac.riskLabel)
            put("ofacProofSha256", ofac.sha256Proof)
        }.toString(2)
        val status = if (routingValid && ofac.clear) "READ_PASS_COMPLIANT" else "READ_FLAG_REVIEW"
        val (rec, all) = appendAuditRecord(
            context = context,
            tool = AutoBankToolKind.READ_ROUTING_COMPLIANCE_DOSSIER,
            outcomeLabel = status,
            grantId = "READ_ONLY",
            amountUsd = 0.0,
            targetSummary = "$counterpartyName ($countryCode) • routingValid=$routingValid • OFAC=${ofac.riskLabel}",
            artifactPayload = report,
        )
        return AutoBankReadExecutionResult(
            record = rec,
            complianceClear = ofac.clear,
            routingValid = routingValid,
            summaryReport = report,
            updatedHistory = all,
        )
    }

    /** READ TOOL 3: CAMT.053 Statement Line Reconciliation Audit (Zero Mutation). */
    fun readCamt053ReconciliationAudit(
        context: Context,
        statementAmountsCsv: String,
        expectedTotalUsd: Double,
    ): AutoBankReadExecutionResult {
        val out = BankingConnectionsAndRailsEngine.reconcileCamt053Lines(statementAmountsCsv, expectedTotalUsd)
        val report = JSONObject().apply {
            put("tool", AutoBankToolKind.READ_CAMT053_RECONCILE_AUDIT.name)
            put("expectedUsd", out.expectedUsd)
            put("statementUsd", out.statementUsd)
            put("varianceUsd", out.varianceUsd)
            put("balanced", out.balanced)
            put("summary", out.summary)
            put("proofSha256", out.proofSha256)
        }.toString(2)
        val (rec, all) = appendAuditRecord(
            context = context,
            tool = AutoBankToolKind.READ_CAMT053_RECONCILE_AUDIT,
            outcomeLabel = if (out.balanced) "READ_RECONCILED" else "READ_VARIANCE",
            grantId = "READ_ONLY",
            amountUsd = out.statementUsd,
            targetSummary = out.summary,
            artifactPayload = report,
        )
        return AutoBankReadExecutionResult(
            record = rec,
            reconcileBalanced = out.balanced,
            summaryReport = report,
            updatedHistory = all,
        )
    }

    /** READ TOOL 4: Multi-Rail Fee, Eligibility & Finality Router Comparison. */
    fun readOptimalPaymentRailQuotes(
        context: Context,
        amountUsd: Double,
        urgent: Boolean,
    ): AutoBankReadExecutionResult {
        val quotes = BankingConnectionsAndRailsEngine.comparePaymentRails(amountUsd, urgent)
        val top = quotes.firstOrNull { it.recommended } ?: quotes.first()
        val arr = JSONArray().apply {
            quotes.forEach { q ->
                put(
                    JSONObject()
                        .put("id", q.id)
                        .put("railName", q.railName)
                        .put("feeUsd", q.estimatedFeeUsd)
                        .put("speed", q.speedLabel)
                        .put("eligible", q.eligible)
                        .put("recommended", q.recommended),
                )
            }
        }
        val report = JSONObject().apply {
            put("tool", AutoBankToolKind.READ_PAYMENT_RAIL_ROUTER.name)
            put("amountUsd", amountUsd)
            put("urgent", urgent)
            put("recommendedRail", top.railName)
            put("quotes", arr)
        }.toString(2)
        val (rec, all) = appendAuditRecord(
            context = context,
            tool = AutoBankToolKind.READ_PAYMENT_RAIL_ROUTER,
            outcomeLabel = "READ_ROUTED (${top.railName})",
            grantId = "READ_ONLY",
            amountUsd = amountUsd,
            targetSummary = "Best=${top.railName} ($${String.format(Locale.US, "%.3f", top.estimatedFeeUsd)} fee, ${top.speedLabel})",
            artifactPayload = report,
        )
        return AutoBankReadExecutionResult(
            record = rec,
            railQuotes = quotes,
            summaryReport = report,
            updatedHistory = all,
        )
    }

    /** WRITE TOOLS: Enforces active BankWritePermissionGrant + OFAC check + Base 8453 non-custodial gate. */
    fun executeAutomatedWriteTool(
        context: Context,
        tool: AutoBankToolKind,
        grantId: String?,
        amountUsd: Double,
        sourceLabel: String = "Anika Operating Cash",
        destinationLabel: String = "Anika Reserve Escrow",
        sourceRoutingAba: String = "021000021",
        destinationRoutingOrBic: String = "121000358",
        destinationAccountOrWallet: String = "000987654321",
        counterpartyName: String = "Garcia Sounds Escrow",
        countryCode: String = "US",
        memo: String = "Automated FinOS banking execution",
    ): AutoBankWriteExecutionResult {
        require(tool.mode == AutoBankToolMode.WRITE) { "Use READ helpers for READ-only tools." }

        val ofac = BankingConnectionsAndRailsEngine.screenOfacCounterparty(counterpartyName, countryCode)
        if (!ofac.clear) {
            val grants = BankSkillsAndWritePermissionsEngine.loadWritePermissions(context)
            val errMsg = "Blocked by automated OFAC compliance gate: ${ofac.riskLabel} for $counterpartyName."
            val (rec, history) = appendAuditRecord(
                context = context,
                tool = tool,
                outcomeLabel = "BLOCKED_OFAC_HOLD",
                grantId = grantId ?: "NONE",
                amountUsd = amountUsd,
                targetSummary = errMsg,
                artifactPayload = errMsg,
            )
            return AutoBankWriteExecutionResult(
                authorized = false,
                record = rec,
                artifactBody = errMsg,
                updatedGrants = grants,
                updatedHistory = history,
            )
        }

        val mappedSkill = when (tool) {
            AutoBankToolKind.WRITE_TREASURY_LIQUIDITY_SWEEP -> BankMoneySkill.INTERNAL_TREASURY_SWEEP
            AutoBankToolKind.WRITE_FEDNOW_ISO20022_STAGE -> BankMoneySkill.FEDNOW_INSTANT_PACS008
            AutoBankToolKind.WRITE_NACHA_ACH_ROYALTY_BATCH -> BankMoneySkill.NACHA_ACH_DISBURSEMENT
            AutoBankToolKind.WRITE_PROFIT_ROYALTY_WATERFALL -> BankMoneySkill.ROYALTY_WATERFALL_PAYOUT
            AutoBankToolKind.WRITE_BASE_8453_USDC_INTENT -> BankMoneySkill.BASE_8453_USDC_SETTLE
            else -> BankMoneySkill.INTERNAL_TREASURY_SWEEP
        }

        val guarded = BankSkillsAndWritePermissionsEngine.executeGuardedMoneyMove(
            context = context,
            grantId = grantId,
            skill = mappedSkill,
            sourceLabel = sourceLabel,
            destinationLabel = destinationLabel,
            sourceRoutingAba = sourceRoutingAba,
            destinationRoutingOrBic = destinationRoutingOrBic,
            destinationAccount = destinationAccountOrWallet,
            counterpartyName = counterpartyName,
            amountUsd = amountUsd,
            memo = memo,
        )

        var eip681: String? = null
        var calldata: String? = null
        val artifactBody = if (guarded.authorized) {
            when (tool) {
                AutoBankToolKind.WRITE_BASE_8453_USDC_INTENT -> {
                    val safeWallet = BaseIpRoyaltyContractEngine.normalizeAddress(
                        destinationAccountOrWallet.ifBlank { LeonardGarciaRegistry.VALIDATOR_ADDRESS },
                    )
                    val usdcUnits = BigDecimal.valueOf(amountUsd.coerceAtLeast(0.01))
                        .multiply(BigDecimal("1000000"))
                        .toBigInteger()
                    calldata = BaseIpRoyaltyContractEngine.encodeErc20TransferCalldata(safeWallet, usdcUnits)
                    eip681 = BaseWalletConnectionUtilities.buildEip681Uri(
                        targetContractOrRecipient = BaseWalletConnectionUtilities.BASE_NATIVE_USDC_ADDRESS,
                        chainId = BASE_MAINNET_CHAIN_ID,
                        erc20Recipient = safeWallet,
                        tokenAmountUnits = usdcUnits,
                    )
                    BaseIpRoyaltyContractEngine.buildWalletSendTxPayload(
                        fromAddress = LeonardGarciaRegistry.VALIDATOR_ADDRESS,
                        toAddress = BaseWalletConnectionUtilities.BASE_NATIVE_USDC_ADDRESS,
                        dataHex = calldata,
                    )
                }
                AutoBankToolKind.WRITE_PROFIT_ROYALTY_WATERFALL -> {
                    val wf = BankSkillsAndWritePermissionsEngine.computeNetProfitAndWithholding(
                        grossRevenueUsd = amountUsd,
                        operatingExpenseUsd = amountUsd * 0.15,
                        royaltyRateBps = 2000,
                        platformFeeBps = 300,
                        taxReserveBps = 2100,
                    )
                    JSONObject().apply {
                        put("moveId", guarded.record.moveId)
                        put("grantId", guarded.record.grantId)
                        put("disbursedUsd", amountUsd)
                        put("royaltyPoolUsd", wf.royaltyPoolUsd)
                        put("taxReserveUsd", wf.taxReserveUsd)
                        put("netDistributableProfitUsd", wf.netDistributableProfitUsd)
                        put("status", "AUTHORIZED_WATERFALL_EXECUTED")
                    }.toString(2)
                }
                else -> guarded.stagedPacket?.body ?: "${guarded.record.outcome.label}: ${guarded.record.reason}"
            }
        } else {
            "${guarded.record.outcome.label}: ${guarded.record.reason}"
        }

        val (rec, history) = appendAuditRecord(
            context = context,
            tool = tool,
            outcomeLabel = guarded.record.outcome.label,
            grantId = guarded.record.grantId,
            amountUsd = amountUsd,
            targetSummary = "$sourceLabel -> $counterpartyName (${guarded.record.moveId})",
            artifactPayload = artifactBody,
        )

        return AutoBankWriteExecutionResult(
            authorized = guarded.authorized,
            record = rec,
            guardedMoveResult = guarded,
            eip681Uri = eip681,
            calldataHex = calldata,
            artifactBody = artifactBody,
            updatedGrants = guarded.updatedGrants,
            updatedHistory = history,
        )
    }

    fun loadExecutionHistory(context: Context): List<AutoBankExecutionRecord> {
        val raw = context.applicationContext.getSharedPreferences(AUTO_BANK_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_AUTO_BANK_CHAIN, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val tool = runCatching { AutoBankToolKind.valueOf(o.optString("tool")) }
                    .getOrDefault(AutoBankToolKind.READ_LIQUIDITY_CASHFLOW)
                val mode = runCatching { AutoBankToolMode.valueOf(o.optString("mode")) }
                    .getOrDefault(tool.mode)
                AutoBankExecutionRecord(
                    execId = o.optString("execId"),
                    tool = tool,
                    mode = mode,
                    outcomeLabel = o.optString("outcomeLabel"),
                    grantId = o.optString("grantId"),
                    amountUsd = o.optDouble("amountUsd", 0.0),
                    targetSummary = o.optString("targetSummary"),
                    artifactSha256 = o.optString("artifactSha256"),
                    createdAtUtc = o.optString("createdAtUtc"),
                    prevHash = o.optString("prevHash", AUTO_BANK_GENESIS_HASH),
                    recordSha256 = o.optString("recordSha256"),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun verifyAutomatedBankingChain(context: Context): ChainVerificationSummary {
        val records = loadExecutionHistory(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(
                totalRecords = 0,
                isIntact = true,
                brokenAtIndex = null,
                headHash = AUTO_BANK_GENESIS_HASH,
                message = "No automated banking read/write runs recorded yet (genesis state intact).",
            )
        }
        val chrono = records.reversed()
        var expectedPrev = AUTO_BANK_GENESIS_HASH
        for (idx in chrono.indices) {
            val r = chrono[idx]
            val recomputed = sha256Hex(
                canonicalRecordBody(
                    execId = r.execId,
                    toolName = r.tool.name,
                    modeName = r.mode.name,
                    outcomeLabel = r.outcomeLabel,
                    grantId = r.grantId,
                    amountUsd = r.amountUsd,
                    targetSummary = r.targetSummary,
                    artifactSha256 = r.artifactSha256,
                    createdAtUtc = r.createdAtUtc,
                    prevHash = r.prevHash,
                ),
            )
            if (r.prevHash != expectedPrev || r.recordSha256 != recomputed) {
                return ChainVerificationSummary(
                    totalRecords = records.size,
                    isIntact = false,
                    brokenAtIndex = idx,
                    headHash = records.first().recordSha256,
                    message = "Automated banking chain broken at index $idx (${r.execId}).",
                )
            }
            expectedPrev = r.recordSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.first().recordSha256,
            message = "${records.size} automated banking read/write run(s) verified intact.",
        )
    }
}
