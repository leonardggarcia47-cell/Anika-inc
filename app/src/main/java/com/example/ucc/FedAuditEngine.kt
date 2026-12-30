package com.example.ucc

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToLong

enum class FedAuditTab(val label: String, val tag: String) {
    SCORECARD("Scorecard", "audit_tab_scorecard"),
    LIVE_DATA("Live H.4.1 Data", "audit_tab_live_data"),
    MACRO_TESTS("Statutory Tests", "audit_tab_macro"),
    EXPORT_REPORT("Audit Report", "audit_tab_report"),
}

enum class FedAuditPillar(val label: String) {
    CONSTITUTION("U.S. Constitution"),
    FEDERAL_RESERVE_ACT("Federal Reserve Act"),
    CONGRESSIONAL_OVERSIGHT("Congress & GAO"),
}

enum class AuditControlStatus(val label: String) {
    PASS("PASS"),
    REVIEW_NEEDED("REVIEW"),
    FINDING("FINDING"),
    NOT_VERIFIED("UNVERIFIED"),
}

data class FedAuditControl(
    val id: String,
    val pillar: FedAuditPillar,
    val citation: String,
    val title: String,
    val benchmark: String,
    val defaultStatus: AuditControlStatus,
    val evidenceSourceUrl: String,
)

data class FredSeriesObservation(
    val seriesId: String,
    val label: String,
    val unit: String,
    val dateIso: String,
    val value: Double,
)

data class FredLiveAuditSnapshot(
    val success: Boolean,
    val requestUrl: String,
    val httpStatusCode: Int,
    val fetchedAtUtc: String,
    val observations: List<FredSeriesObservation> = emptyList(),
    val assetsToCurrencyRatioPct: Double? = null,
    val summary: String,
    val errorMessage: String? = null,
)

data class FedMacroAuditInput(
    val annualInflationPct: String = "2.7",
    val unemploymentPct: String = "4.1",
    val inflationTargetPct: String = "2.0",
    val naturalUnemploymentPct: String = "4.2",
    val fedTotalAssetsBillions: String = "6800.0",
    val currencyInCirculationBillions: String = "2350.0",
    val semiannualHearingsHeld: String = "2",
    val publicAuditReportsPosted: Boolean = true,
)

data class FedMacroAuditResult(
    val inflationGapPts: Double,
    val priceStabilityAligned: Boolean,
    val unemploymentGapPts: Double,
    val employmentAligned: Boolean,
    val assetToCurrencyCoveragePct: Double,
    val assetCoverageSufficient: Boolean,
    val congressionalTestimonyCompliant: Boolean,
    val publicAuditPageCompliant: Boolean,
    val checksPassed: Int,
    val checksTotal: Int,
)

data class FedAuditScorecard(
    val totalControls: Int,
    val passCount: Int,
    val reviewCount: Int,
    val findingCount: Int,
    val unverifiedCount: Int,
    val scorePct: Double,
    val pillarSummaries: Map<FedAuditPillar, String>,
    val findings: List<FedAuditControl>,
    val reportText: String,
    val digestSha256: String,
)

object FedAuditEngine {

    const val AUDIT_DISCLAIMER =
        "INDEPENDENT CIVIC & STATUTORY AUDIT WORKSHEET — Evaluates public Federal Reserve disclosures and H.4.1/FRED metrics against U.S. Constitutional, Federal Reserve Act, and Congressional/GAO oversight benchmarks. Not an official GAO or government audit report."

    val standardControls: List<FedAuditControl> = listOf(
        FedAuditControl(
            id = "CONST-01",
            pillar = FedAuditPillar.CONSTITUTION,
            citation = "U.S. Const. Art. I, § 8, cl. 2/5/18",
            title = "Congressional Statutory Delegation",
            benchmark = "Verify monetary authorities trace to duly enacted federal statutes (12 U.S.C. § 221 et seq.).",
            defaultStatus = AuditControlStatus.PASS,
            evidenceSourceUrl = "https://www.federalreserve.gov/aboutthefed/fract.htm",
        ),
        FedAuditControl(
            id = "CONST-02",
            pillar = FedAuditPillar.CONSTITUTION,
            citation = "U.S. Const. Art. II, § 2, cl. 2",
            title = "Appointments Clause Confirmations",
            benchmark = "Confirm sitting Board Governors hold Presidential nomination and Senate advice-and-consent confirmation.",
            defaultStatus = AuditControlStatus.PASS,
            evidenceSourceUrl = "https://www.federalreserve.gov/aboutthefed/bios/board/default.htm",
        ),
        FedAuditControl(
            id = "CONST-03",
            pillar = FedAuditPillar.CONSTITUTION,
            citation = "U.S. Const. Art. I, § 10 & Art. VI, cl. 2",
            title = "Federal/State Monetary & Preemption Boundary",
            benchmark = "Verify federal regulations (Reg. J/CC) stay within statutory authority where preempting state UCC rules.",
            defaultStatus = AuditControlStatus.REVIEW_NEEDED,
            evidenceSourceUrl = "https://www.ecfr.gov/current/title-12/chapter-II/subchapter-A/part-210",
        ),
        FedAuditControl(
            id = "FRA-01",
            pillar = FedAuditPillar.FEDERAL_RESERVE_ACT,
            citation = "12 U.S.C. § 225a",
            title = "Dual Mandate — Stable Prices",
            benchmark = "Compare trailing inflation against the FOMC 2.0% long-run price stability objective.",
            defaultStatus = AuditControlStatus.REVIEW_NEEDED,
            evidenceSourceUrl = "https://www.federalreserve.gov/monetarypolicy/review-of-monetary-policy-strategy-tools-and-communications.htm",
        ),
        FedAuditControl(
            id = "FRA-02",
            pillar = FedAuditPillar.FEDERAL_RESERVE_ACT,
            citation = "12 U.S.C. § 225a",
            title = "Dual Mandate — Maximum Employment",
            benchmark = "Evaluate headline unemployment and labor participation against sustainable employment benchmarks.",
            defaultStatus = AuditControlStatus.PASS,
            evidenceSourceUrl = "https://www.federalreserve.gov/monetarypolicy.htm",
        ),
        FedAuditControl(
            id = "FRA-03",
            pillar = FedAuditPillar.FEDERAL_RESERVE_ACT,
            citation = "12 U.S.C. § 412 (FRA § 16)",
            title = "100% Note Collateral Backing",
            benchmark = "Verify eligible collateral tendered equals or exceeds 100% of outstanding Federal Reserve notes.",
            defaultStatus = AuditControlStatus.PASS,
            evidenceSourceUrl = "https://www.federalreserve.gov/releases/h41/",
        ),
        FedAuditControl(
            id = "FRA-04",
            pillar = FedAuditPillar.FEDERAL_RESERVE_ACT,
            citation = "12 U.S.C. § 343 (FRA § 13(3))",
            title = "Emergency Lending Guardrails",
            benchmark = "Confirm any active facility is broad-based (>=5 eligible), solvent-only, Treasury-approved, and collateralized.",
            defaultStatus = AuditControlStatus.NOT_VERIFIED,
            evidenceSourceUrl = "https://www.federalreserve.gov/regreform/reform-emergency.htm",
        ),
        FedAuditControl(
            id = "FRA-05",
            pillar = FedAuditPillar.FEDERAL_RESERVE_ACT,
            citation = "12 U.S.C. § 225b",
            title = "Public 'Audit' Webpage & Disclosures",
            benchmark = "Confirm public posting of GAO reports, independent financial statements, and § 13(3) disclosures (>=6 months).",
            defaultStatus = AuditControlStatus.PASS,
            evidenceSourceUrl = "https://www.federalreserve.gov/aboutthefed/audited-annual-financial-statements.htm",
        ),
        FedAuditControl(
            id = "OVS-01",
            pillar = FedAuditPillar.CONGRESSIONAL_OVERSIGHT,
            citation = "12 U.S.C. § 248(s) / § 225b",
            title = "Independent Annual Financial Audits",
            benchmark = "Verify unqualified annual independent CPA audit opinions for Board and all 12 Reserve Banks.",
            defaultStatus = AuditControlStatus.PASS,
            evidenceSourceUrl = "https://www.federalreserve.gov/aboutthefed/audited-annual-financial-statements.htm",
        ),
        FedAuditControl(
            id = "OVS-02",
            pillar = FedAuditPillar.CONGRESSIONAL_OVERSIGHT,
            citation = "12 U.S.C. § 225b",
            title = "Semi-Annual Congressional Testimony",
            benchmark = "Verify 2 formal Monetary Policy Reports and appearances before House/Senate banking committees per year.",
            defaultStatus = AuditControlStatus.PASS,
            evidenceSourceUrl = "https://www.federalreserve.gov/monetarypolicy/mpr_default.htm",
        ),
        FedAuditControl(
            id = "OVS-03",
            pillar = FedAuditPillar.CONGRESSIONAL_OVERSIGHT,
            citation = "31 U.S.C. § 714(a)/(e)/(f)",
            title = "GAO Operational & Emergency Audits",
            benchmark = "Verify GAO audit coverage of Reserve Bank controls and any Dodd-Frank emergency lending programs.",
            defaultStatus = AuditControlStatus.REVIEW_NEEDED,
            evidenceSourceUrl = "https://www.gao.gov/topics/banking-and-financial-markets",
        ),
        FedAuditControl(
            id = "OVS-04",
            pillar = FedAuditPillar.CONGRESSIONAL_OVERSIGHT,
            citation = "31 U.S.C. § 714(b)",
            title = "Monetary Policy Audit Exclusion Gap",
            benchmark = "Document statutory carve-outs: FOMC deliberations, open market ops, & foreign central bank transactions cannot be audited by GAO without new law.",
            defaultStatus = AuditControlStatus.FINDING,
            evidenceSourceUrl = "https://www.law.cornell.edu/uscode/text/31/714",
        ),
    )

    fun defaultStatusMap(): Map<String, AuditControlStatus> =
        standardControls.associate { it.id to it.defaultStatus }

    fun buildFredAuditCsvUrl(lookbackDays: Int = 90): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            add(Calendar.DAY_OF_MONTH, -lookbackDays)
        }
        val startIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        return "https://fred.stlouisfed.org/graph/fredgraph.csv?id=WALCL,WCURCIR,UNRATE,FEDFUNDS&cosd=$startIso"
    }

    suspend fun fetchLiveFredAuditData(
        transport: UccHttpTransport = OkHttpUccHttpTransport(),
        lookbackDays: Int = 90,
    ): FredLiveAuditSnapshot {
        val url = buildFredAuditCsvUrl(lookbackDays)
        val fetchedAt = nowUtcIso()

        val response = try {
            transport.get(
                url = url,
                headers = mapOf("Accept" to "text/csv, text/plain"),
            )
        } catch (t: Throwable) {
            return FredLiveAuditSnapshot(
                success = false,
                requestUrl = url,
                httpStatusCode = 0,
                fetchedAtUtc = fetchedAt,
                summary = "Network error fetching FRED H.4.1 / macro CSV.",
                errorMessage = t.message ?: t::class.java.simpleName,
            )
        }

        if (response.statusCode !in 200..299) {
            return FredLiveAuditSnapshot(
                success = false,
                requestUrl = url,
                httpStatusCode = response.statusCode,
                fetchedAtUtc = fetchedAt,
                summary = "HTTP ${response.statusCode} from FRED CSV endpoint.",
                errorMessage = response.body.take(160).replace("\n", " ").ifBlank { "No body returned" },
            )
        }

        val obs = parseFredCsv(response.body)
        if (obs.isEmpty()) {
            return FredLiveAuditSnapshot(
                success = false,
                requestUrl = url,
                httpStatusCode = response.statusCode,
                fetchedAtUtc = fetchedAt,
                summary = "FRED CSV returned 0 valid numeric observations.",
                errorMessage = "Empty or unrecognized CSV format.",
            )
        }

        val walclMillions = obs.firstOrNull { it.seriesId == "WALCL" }?.value
        val wcurcirBillions = obs.firstOrNull { it.seriesId == "WCURCIR" }?.value
        val ratioPct = if (walclMillions != null && wcurcirBillions != null && wcurcirBillions > 0.0) {
            val walclBillions = walclMillions / 1000.0
            (walclBillions / wcurcirBillions) * 100.0
        } else {
            null
        }

        return FredLiveAuditSnapshot(
            success = true,
            requestUrl = url,
            httpStatusCode = response.statusCode,
            fetchedAtUtc = fetchedAt,
            observations = obs,
            assetsToCurrencyRatioPct = ratioPct,
            summary = "Live HTTP ${response.statusCode} · ${obs.size} official FRED series loaded.",
        )
    }

    internal fun parseFredCsv(csv: String): List<FredSeriesObservation> {
        val lines = csv.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
        if (lines.size < 2) return emptyList()
        val headers = lines.first().split(",").map { it.trim() }
        if (headers.size < 2) return emptyList()

        val meta = mapOf(
            "WALCL" to ("Total Fed Assets (H.4.1)" to "M USD"),
            "WCURCIR" to ("Currency in Circulation" to "B USD"),
            "UNRATE" to ("Unemployment Rate" to "%"),
            "FEDFUNDS" to ("Effective Fed Funds Rate" to "%"),
        )

        val latest = mutableMapOf<String, Pair<String, Double>>()
        for (row in lines.drop(1)) {
            val cols = row.split(",")
            val date = cols.firstOrNull()?.trim().orEmpty()
            if (date.isBlank()) continue
            for (i in 1 until headers.size) {
                val sid = headers[i]
                val raw = cols.getOrNull(i)?.trim().orEmpty()
                if (raw.isBlank() || raw == ".") continue
                val num = raw.toDoubleOrNull()?.takeIf { it.isFinite() } ?: continue
                latest[sid] = date to num
            }
        }

        return headers.drop(1).mapNotNull { sid ->
            val (date, value) = latest[sid] ?: return@mapNotNull null
            val (label, unit) = meta[sid] ?: (sid to "")
            FredSeriesObservation(
                seriesId = sid,
                label = label,
                unit = unit,
                dateIso = date,
                value = value,
            )
        }
    }

    fun evaluateMacroBenchmarks(input: FedMacroAuditInput): FedMacroAuditResult {
        val inflation = parseDouble(input.annualInflationPct)
        val inflTarget = parseDouble(input.inflationTargetPct)
        val unemp = parseDouble(input.unemploymentPct)
        val naturalUnemp = parseDouble(input.naturalUnemploymentPct)
        val assetsB = parseDouble(input.fedTotalAssetsBillions)
        val currencyB = parseDouble(input.currencyInCirculationBillions)
        val hearings = input.semiannualHearingsHeld.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0

        val inflGap = round2(inflation - inflTarget)
        val priceAligned = abs(inflGap) <= 0.5
        val unempGap = round2(unemp - naturalUnemp)
        val empAligned = unemp <= (naturalUnemp + 0.5)
        val coverage = if (currencyB > 0.0) round2((assetsB / currencyB) * 100.0) else 0.0
        val coverageOk = coverage >= 100.0
        val testimonyOk = hearings >= 2
        val auditPageOk = input.publicAuditReportsPosted

        val checks = listOf(priceAligned, empAligned, coverageOk, testimonyOk, auditPageOk)
        return FedMacroAuditResult(
            inflationGapPts = inflGap,
            priceStabilityAligned = priceAligned,
            unemploymentGapPts = unempGap,
            employmentAligned = empAligned,
            assetToCurrencyCoveragePct = coverage,
            assetCoverageSufficient = coverageOk,
            congressionalTestimonyCompliant = testimonyOk,
            publicAuditPageCompliant = auditPageOk,
            checksPassed = checks.count { it },
            checksTotal = checks.size,
        )
    }

    fun buildScorecard(
        statuses: Map<String, AuditControlStatus>,
        notesByControlId: Map<String, String> = emptyMap(),
        auditorName: String = "Citizen Reviewer",
        auditDateIso: String = "2026-12-29",
        macroResult: FedMacroAuditResult? = null,
    ): FedAuditScorecard {
        val passCount = standardControls.count { (statuses[it.id] ?: it.defaultStatus) == AuditControlStatus.PASS }
        val reviewCount = standardControls.count { (statuses[it.id] ?: it.defaultStatus) == AuditControlStatus.REVIEW_NEEDED }
        val findingCount = standardControls.count { (statuses[it.id] ?: it.defaultStatus) == AuditControlStatus.FINDING }
        val unverifiedCount = standardControls.count { (statuses[it.id] ?: it.defaultStatus) == AuditControlStatus.NOT_VERIFIED }
        val total = standardControls.size
        val scorePct = if (total > 0) round2((passCount.toDouble() / total.toDouble()) * 100.0) else 0.0

        val pillarSummaries = FedAuditPillar.entries.associateWith { pillar ->
            val group = standardControls.filter { it.pillar == pillar }
            val p = group.count { (statuses[it.id] ?: it.defaultStatus) == AuditControlStatus.PASS }
            val f = group.count { (statuses[it.id] ?: it.defaultStatus) == AuditControlStatus.FINDING }
            "$p/${group.size} PASS · $f FINDING"
        }

        val findings = standardControls.filter {
            val st = statuses[it.id] ?: it.defaultStatus
            st == AuditControlStatus.FINDING || st == AuditControlStatus.REVIEW_NEEDED
        }

        val report = buildString {
            appendLine(AUDIT_DISCLAIMER)
            appendLine("========================================")
            appendLine("FEDERAL RESERVE STATUTORY & CONSTITUTIONAL AUDIT WORKSHEET")
            appendLine("Audit Date: $auditDateIso | Reviewer: ${auditorName.ifBlank { "Citizen Reviewer" }}")
            appendLine("Score: $passCount/$total PASS (${String.format(Locale.US, "%.1f", scorePct)}%) | REVIEW: $reviewCount | FINDING: $findingCount | UNVERIFIED: $unverifiedCount")
            appendLine("----------------------------------------")
            FedAuditPillar.entries.forEach { pillar ->
                appendLine("[${pillar.label}] ${pillarSummaries[pillar]}")
                standardControls.filter { it.pillar == pillar }.forEach { ctrl ->
                    val st = statuses[ctrl.id] ?: ctrl.defaultStatus
                    val note = notesByControlId[ctrl.id].orEmpty().trim()
                    appendLine("  - ${ctrl.id} (${ctrl.citation}) => ${st.label}: ${ctrl.title}")
                    if (note.isNotBlank()) appendLine("      Note: $note")
                }
            }
            if (macroResult != null) {
                appendLine("----------------------------------------")
                appendLine("MACRO & STATUTORY BENCHMARKS (${macroResult.checksPassed}/${macroResult.checksTotal} aligned)")
                appendLine("  - § 225a Price Stability gap: ${macroResult.inflationGapPts}% pts (aligned=${macroResult.priceStabilityAligned})")
                appendLine("  - § 225a Employment gap: ${macroResult.unemploymentGapPts}% pts (aligned=${macroResult.employmentAligned})")
                appendLine("  - § 412 Balance-sheet/Currency coverage: ${macroResult.assetToCurrencyCoveragePct}% (sufficient=${macroResult.assetCoverageSufficient})")
                appendLine("  - § 225b Semi-annual hearings compliant: ${macroResult.congressionalTestimonyCompliant}")
                appendLine("  - § 225b Public Audit webpage compliant: ${macroResult.publicAuditPageCompliant}")
            }
            appendLine("========================================")
        }.trim()

        return FedAuditScorecard(
            totalControls = total,
            passCount = passCount,
            reviewCount = reviewCount,
            findingCount = findingCount,
            unverifiedCount = unverifiedCount,
            scorePct = scorePct,
            pillarSummaries = pillarSummaries,
            findings = findings,
            reportText = report,
            digestSha256 = sha256Hex(report),
        )
    }

    private fun parseDouble(raw: String): Double =
        raw.replace(",", "").replace("$", "").replace("%", "").trim().toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0

    private fun round2(v: Double): Double = (v * 100.0).roundToLong() / 100.0

    private fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    private fun sha256Hex(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
