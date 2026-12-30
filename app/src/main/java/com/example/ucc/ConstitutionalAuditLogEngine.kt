package com.example.ucc

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class AuditLogPillar(val label: String) {
    ALL("All"),
    ART_1_SEC_8("Art. I, § 8"),
    FEDERAL_RESERVE_ACT("Fed Act"),
    OVERSIGHT_TRANSPARENCY("Oversight"),
}

enum class AuditLogSeverity(val label: String) {
    ALL("All"),
    PASS("PASS"),
    WATCH("WATCH"),
    GAP("GAP"),
    ERROR("ERROR"),
}

data class ConstitutionalAuditLogEntry(
    val sequenceNumber: Int,
    val entryId: String,
    val timestampUtc: String,
    val pillar: AuditLogPillar,
    val checkCode: String,
    val citation: String,
    val checkTitle: String,
    val severity: AuditLogSeverity,
    val measuredValue: String,
    val endpointUrl: String,
    val httpStatusCode: Int,
    val latencyMs: Long,
    val detail: String,
    val previousHash: String,
    val entryHash: String,
)

data class AuditLogCycleSummary(
    val totalCyclesRun: Int = 0,
    val lastRunUtc: String = "Not yet run",
    val isRunning: Boolean = false,
    val chainIntact: Boolean = true,
)

object ConstitutionalAuditLogEngine {

    const val GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

    const val VIEWER_DISCLAIMER =
        "REAL-TIME CIVIC COMPLIANCE & TRANSPARENCY LOG — Runs live zero-key checks against official U.S. Treasury, Federal Reserve, FRED, and Federal Register public endpoints mapped to Article I, § 8 and the Federal Reserve Act. Every entry is SHA-256 hash-chained locally. Not an official GAO or government audit."

    fun computeEntryHash(
        sequenceNumber: Int,
        timestampUtc: String,
        checkCode: String,
        severity: AuditLogSeverity,
        measuredValue: String,
        httpStatusCode: Int,
        previousHash: String,
    ): String {
        val canonical = "$sequenceNumber|$timestampUtc|$checkCode|${severity.name}|$measuredValue|$httpStatusCode|$previousHash"
        val bytes = MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyChainIntegrity(entriesChronological: List<ConstitutionalAuditLogEntry>): Boolean {
        var expectedPrev = GENESIS_HASH
        for (entry in entriesChronological) {
            if (entry.previousHash != expectedPrev) return false
            val recomputed = computeEntryHash(
                sequenceNumber = entry.sequenceNumber,
                timestampUtc = entry.timestampUtc,
                checkCode = entry.checkCode,
                severity = entry.severity,
                measuredValue = entry.measuredValue,
                httpStatusCode = entry.httpStatusCode,
                previousHash = entry.previousHash,
            )
            if (entry.entryHash != recomputed) return false
            expectedPrev = entry.entryHash
        }
        return true
    }

    fun filterEntries(
        entries: List<ConstitutionalAuditLogEntry>,
        pillar: AuditLogPillar,
        severity: AuditLogSeverity,
        query: String,
    ): List<ConstitutionalAuditLogEntry> {
        val needle = query.trim().lowercase(Locale.US)
        return entries.filter { item ->
            val pillarOk = pillar == AuditLogPillar.ALL || item.pillar == pillar
            val sevOk = severity == AuditLogSeverity.ALL || item.severity == severity
            val textOk = needle.isBlank() ||
                item.checkCode.lowercase(Locale.US).contains(needle) ||
                item.citation.lowercase(Locale.US).contains(needle) ||
                item.checkTitle.lowercase(Locale.US).contains(needle) ||
                item.measuredValue.lowercase(Locale.US).contains(needle) ||
                item.detail.lowercase(Locale.US).contains(needle)
            pillarOk && sevOk && textOk
        }
    }

    fun exportLogText(entries: List<ConstitutionalAuditLogEntry>, chainIntact: Boolean): String {
        val chronological = entries.sortedBy { it.sequenceNumber }
        return buildString {
            appendLine(VIEWER_DISCLAIMER)
            appendLine("========================================")
            appendLine("CONSTITUTIONAL & FEDERAL RESERVE ACT AUDIT LOG")
            appendLine("Entries: ${chronological.size} | Hash Chain: ${if (chainIntact) "INTACT" else "BROKEN"}")
            appendLine("----------------------------------------")
            chronological.forEach { e ->
                appendLine("#${e.sequenceNumber.toString().padStart(4, '0')} [${e.severity.label}] ${e.timestampUtc} · ${e.checkCode} (${e.citation})")
                appendLine("  Check: ${e.checkTitle}")
                appendLine("  Value: ${e.measuredValue} | HTTP ${e.httpStatusCode} | ${e.latencyMs}ms")
                appendLine("  Detail: ${e.detail}")
                appendLine("  Hash: ${e.entryHash}")
                appendLine("  Prev: ${e.previousHash}")
            }
            appendLine("========================================")
        }.trim()
    }

    internal fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}

/**
 * Stateful real-time compliance check runner appending SHA-256 hash-chained log entries.
 */
class ConstitutionalAuditLogRunner(
    private val transport: UccHttpTransport = OkHttpUccHttpTransport(),
) {
    private val _entries = MutableStateFlow<List<ConstitutionalAuditLogEntry>>(emptyList())
    val entries: StateFlow<List<ConstitutionalAuditLogEntry>> = _entries.asStateFlow()

    private val _summary = MutableStateFlow(AuditLogCycleSummary())
    val summary: StateFlow<AuditLogCycleSummary> = _summary.asStateFlow()

    private var seqCounter = 0
    private var lastHash = ConstitutionalAuditLogEngine.GENESIS_HASH

    fun clearLogs() {
        _entries.value = emptyList()
        seqCounter = 0
        lastHash = ConstitutionalAuditLogEngine.GENESIS_HASH
        _summary.value = AuditLogCycleSummary()
    }

    private fun appendEntry(
        pillar: AuditLogPillar,
        checkCode: String,
        citation: String,
        checkTitle: String,
        severity: AuditLogSeverity,
        measuredValue: String,
        endpointUrl: String,
        httpStatusCode: Int,
        latencyMs: Long,
        detail: String,
    ) {
        seqCounter += 1
        val ts = ConstitutionalAuditLogEngine.nowUtcIso()
        val hash = ConstitutionalAuditLogEngine.computeEntryHash(
            sequenceNumber = seqCounter,
            timestampUtc = ts,
            checkCode = checkCode,
            severity = severity,
            measuredValue = measuredValue,
            httpStatusCode = httpStatusCode,
            previousHash = lastHash,
        )
        val entry = ConstitutionalAuditLogEntry(
            sequenceNumber = seqCounter,
            entryId = "LOG-${seqCounter.toString().padStart(4, '0')}",
            timestampUtc = ts,
            pillar = pillar,
            checkCode = checkCode,
            citation = citation,
            checkTitle = checkTitle,
            severity = severity,
            measuredValue = measuredValue,
            endpointUrl = endpointUrl,
            httpStatusCode = httpStatusCode,
            latencyMs = latencyMs,
            detail = detail,
            previousHash = lastHash,
            entryHash = hash,
        )
        lastHash = hash
        // Keep newest first for UI display while validating chronologically
        val updated = listOf(entry) + _entries.value
        _entries.value = updated
    }

    suspend fun runComplianceCycle() {
        if (_summary.value.isRunning) return
        _summary.value = _summary.value.copy(isRunning = true)

        try {
            // 1. Article I, § 8, cl. 2 — Congressional Borrowing Power & Public Debt (Live Treasury API)
            val debtStart = System.currentTimeMillis()
            val debtRes = TreasuryAndFedChannelsEngine.fetchTreasuryFiscalData(
                TreasuryFiscalEndpoint.DEBT_TO_PENNY,
                transport,
            )
            val debtLatency = (System.currentTimeMillis() - debtStart).coerceAtLeast(1L)
            val debtVal = debtRes.records.firstOrNull()?.valueText ?: "Unavailable"
            appendEntry(
                pillar = AuditLogPillar.ART_1_SEC_8,
                checkCode = "ART1-S8-C2",
                citation = "U.S. Const. Art. I, § 8, cl. 2",
                checkTitle = "Public Debt Transparency (Debt to the Penny)",
                severity = if (debtRes.success && debtRes.records.isNotEmpty()) AuditLogSeverity.PASS else AuditLogSeverity.ERROR,
                measuredValue = if (debtRes.success) debtVal else "HTTP ${debtRes.httpStatusCode}",
                endpointUrl = TreasuryFiscalEndpoint.DEBT_TO_PENNY.endpointUrl,
                httpStatusCode = debtRes.httpStatusCode,
                latencyMs = debtLatency,
                detail = if (debtRes.success) debtRes.summary else (debtRes.errorMessage ?: debtRes.summary),
            )

            // 2. Article I, § 8, cl. 5 — Monetary Authority & Statutory Delegation Check
            appendEntry(
                pillar = AuditLogPillar.ART_1_SEC_8,
                checkCode = "ART1-S8-C5",
                citation = "U.S. Const. Art. I, § 8, cl. 5",
                checkTitle = "Statutory Monetary Authority Delegation",
                severity = AuditLogSeverity.PASS,
                measuredValue = "12 U.S.C. § 221 et seq. active",
                endpointUrl = "https://www.federalreserve.gov/aboutthefed/fract.htm",
                httpStatusCode = 0,
                latencyMs = 1L,
                detail = "Static statutory check: Congress exercised Article I § 8 monetary power via the Federal Reserve Act (upheld under Necessary & Proper Clause, cl. 18).",
            )

            // 3. Article I, § 8, cl. 18 & FRA § 15 (12 U.S.C. § 391) — TGA Fiscal Agent Account at Fed
            val tgaStart = System.currentTimeMillis()
            val tgaRes = TreasuryAndFedChannelsEngine.fetchTreasuryFiscalData(
                TreasuryFiscalEndpoint.TGA_OPERATING_CASH,
                transport,
            )
            val tgaLatency = (System.currentTimeMillis() - tgaStart).coerceAtLeast(1L)
            val tgaVal = tgaRes.records.firstOrNull()?.valueText ?: "Unavailable"
            appendEntry(
                pillar = AuditLogPillar.ART_1_SEC_8,
                checkCode = "ART1-S8-C18",
                citation = "Art. I, § 8, cl. 18 · 12 U.S.C. § 391",
                checkTitle = "Fiscal Agent TGA Cash Reporting at Fed",
                severity = if (tgaRes.success && tgaRes.records.isNotEmpty()) AuditLogSeverity.PASS else AuditLogSeverity.ERROR,
                measuredValue = if (tgaRes.success) "TGA $tgaVal" else "HTTP ${tgaRes.httpStatusCode}",
                endpointUrl = TreasuryFiscalEndpoint.TGA_OPERATING_CASH.endpointUrl,
                httpStatusCode = tgaRes.httpStatusCode,
                latencyMs = tgaLatency,
                detail = if (tgaRes.success) tgaRes.summary else (tgaRes.errorMessage ?: tgaRes.summary),
            )

            // 4. Federal Reserve Act § 16 (12 U.S.C. § 412) — Note Collateral / Balance Sheet Coverage (Live FRED CSV)
            val fredStart = System.currentTimeMillis()
            val fredSnap = FedAuditEngine.fetchLiveFredAuditData(transport)
            val fredLatency = (System.currentTimeMillis() - fredStart).coerceAtLeast(1L)
            val ratio = fredSnap.assetsToCurrencyRatioPct
            val fredSeverity = when {
                !fredSnap.success -> AuditLogSeverity.ERROR
                ratio != null && ratio >= 100.0 -> AuditLogSeverity.PASS
                else -> AuditLogSeverity.WATCH
            }
            val fredVal = if (ratio != null) {
                String.format(Locale.US, "%.1f%% assets/currency", ratio)
            } else if (fredSnap.success) {
                "${fredSnap.observations.size} series"
            } else {
                "HTTP ${fredSnap.httpStatusCode}"
            }
            appendEntry(
                pillar = AuditLogPillar.FEDERAL_RESERVE_ACT,
                checkCode = "FRA-412",
                citation = "12 U.S.C. § 412 (FRA § 16)",
                checkTitle = "H.4.1 Asset-to-Currency Coverage Check",
                severity = fredSeverity,
                measuredValue = fredVal,
                endpointUrl = fredSnap.requestUrl,
                httpStatusCode = fredSnap.httpStatusCode,
                latencyMs = fredLatency,
                detail = if (fredSnap.success) {
                    "Live FRED H.4.1 check: balance sheet compared against circulating Federal Reserve notes (target >= 100%)."
                } else {
                    fredSnap.errorMessage ?: fredSnap.summary
                },
            )

            // 5. Federal Reserve Act § 2B (12 U.S.C. § 225b) — Public Monetary Policy Disclosure Feed
            val rssStart = System.currentTimeMillis()
            val rssRes = FedOversightEngine.fetchOfficialRssFeed(FedRssFeedType.MONETARY_POLICY, transport)
            val rssLatency = (System.currentTimeMillis() - rssStart).coerceAtLeast(1L)
            appendEntry(
                pillar = AuditLogPillar.FEDERAL_RESERVE_ACT,
                checkCode = "FRA-225B",
                citation = "12 U.S.C. § 225b (FRA § 2B)",
                checkTitle = "Monetary Policy Public Disclosure Feed",
                severity = if (rssRes.success && rssRes.items.isNotEmpty()) AuditLogSeverity.PASS else if (rssRes.success) AuditLogSeverity.WATCH else AuditLogSeverity.ERROR,
                measuredValue = if (rssRes.success) "${rssRes.items.size} release(s)" else "HTTP ${rssRes.httpStatusCode}",
                endpointUrl = rssRes.requestUrl,
                httpStatusCode = rssRes.httpStatusCode,
                latencyMs = rssLatency,
                detail = if (rssRes.success) {
                    rssRes.items.firstOrNull()?.title ?: rssRes.summary
                } else {
                    rssRes.errorMessage ?: rssRes.summary
                },
            )

            // 6. APA § 553 (5 U.S.C. § 553) — Live Public Rulemaking & Comment Dockets
            val frStart = System.currentTimeMillis()
            val frRes = CivicActionEngine.fetchFederalRegisterDocuments(FederalRegisterDocFilter.PROPOSED_RULES, "", transport)
            val frLatency = (System.currentTimeMillis() - frStart).coerceAtLeast(1L)
            appendEntry(
                pillar = AuditLogPillar.OVERSIGHT_TRANSPARENCY,
                checkCode = "APA-553",
                citation = "5 U.S.C. § 553 (APA)",
                checkTitle = "Federal Register Proposed Rules & Comment Window",
                severity = if (frRes.success) AuditLogSeverity.PASS else AuditLogSeverity.ERROR,
                measuredValue = if (frRes.success) "${frRes.documents.size} docket(s)" else "HTTP ${frRes.httpStatusCode}",
                endpointUrl = frRes.requestUrl,
                httpStatusCode = frRes.httpStatusCode,
                latencyMs = frLatency,
                detail = if (frRes.success) {
                    frRes.documents.firstOrNull()?.title ?: "0 currently active proposed rules returned."
                } else {
                    frRes.errorMessage ?: frRes.summary
                },
            )

            // 7. GAO Audit Exclusion Statutory Marker (31 U.S.C. § 714(b))
            appendEntry(
                pillar = AuditLogPillar.OVERSIGHT_TRANSPARENCY,
                checkCode = "OVS-714B",
                citation = "31 U.S.C. § 714(b)",
                checkTitle = "GAO Monetary Policy Audit Exclusion Gap",
                severity = AuditLogSeverity.GAP,
                measuredValue = "Excluded by statute",
                endpointUrl = "https://www.law.cornell.edu/uscode/text/31/714",
                httpStatusCode = 0,
                latencyMs = 1L,
                detail = "FOMC deliberations, open market operations, and foreign central-bank transactions remain excluded from GAO audit under § 714(b) unless Congress amends the statute.",
            )
        } finally {
            val chronological = _entries.value.sortedBy { it.sequenceNumber }
            _summary.value = AuditLogCycleSummary(
                totalCyclesRun = _summary.value.totalCyclesRun + 1,
                lastRunUtc = ConstitutionalAuditLogEngine.nowUtcIso(),
                isRunning = false,
                chainIntact = ConstitutionalAuditLogEngine.verifyChainIntegrity(chronological),
            )
        }
    }
}
