package com.example.finos

import android.content.Context
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val FED_AUDIT_PREFS = "anika_fed_reserve_audit"
private const val KEY_RESERVE_SNAPSHOTS = "fed_reserve_snapshots_json"
private const val KEY_FED_CONTROLS = "fed_audit_controls_json"
private const val KEY_NYFED_RATES = "fed_nyfed_rates_cache_json"

enum class FedAuditControlStatus(val label: String) {
    PENDING("PENDING"),
    PASS("PASS"),
    DEFICIENT("DEFICIENT"),
}

data class FedRatePoint(
    val effectiveDate: String,
    val type: String, // SOFR, EFFR
    val percentRate: Double,
    val volumeInBillions: Double,
)

data class FedRatesFetchResult(
    val ok: Boolean,
    val sofrPoints: List<FedRatePoint>,
    val effrPoints: List<FedRatePoint>,
    val message: String,
)

data class ReserveSnapshotInput(
    val institutionName: String,
    val snapshotDateIso: String,
    val hqlaUsd: Double,
    val netOutflows30dUsd: Double,
    val tier1CapitalUsd: Double,
    val totalExposureUsd: Double,
    val riskWeightedAssetsUsd: Double,
    val fedReserveBalanceUsd: Double,
    val totalDepositsUsd: Double,
    val nonPerformingLoansUsd: Double,
    val allowanceCreditLossUsd: Double,
    val totalLoansUsd: Double,
)

data class ReserveSnapshotRecord(
    val id: String,
    val institutionName: String,
    val snapshotDateIso: String,
    val hqlaUsd: Double,
    val netOutflows30dUsd: Double,
    val fedReserveBalanceUsd: Double,
    val tier1CapitalUsd: Double,
    val lcrPct: Double,
    val tier1RbcPct: Double,
    val tier1LeveragePct: Double,
    val reserveToDepositPct: Double,
    val nplRatioPct: Double,
    val aclCoveragePct: Double,
    val pcaCategory: String, // WELL_CAPITALIZED, ADEQUATELY_CAPITALIZED, UNDERCAPITALIZED, SIGNIFICANTLY_UNDERCAPITALIZED
    val createdAtUtc: String,
    val sha256: String,
)

data class CamelsRatingInput(
    val capital: Int,
    val assetQuality: Int,
    val management: Int,
    val earnings: Int,
    val liquidity: Int,
    val sensitivity: Int,
)

data class CamelsEvaluationResult(
    val compositeScore: Double,
    val compositeRating: Int, // 1..5
    val designation: String,
    val supervisoryAction: String,
    val sha256: String,
)

data class FedAuditControl(
    val id: String,
    val title: String,
    val authority: String,
    val requirement: String,
    val status: FedAuditControlStatus,
    val updatedAtUtc: String,
)

data class FedOfficialResource(
    val title: String,
    val subtitle: String,
    val url: String,
)

object FedReserveAuditEngine {

    const val INDEPENDENT_FED_NOTICE =
        "Independent banking analytics & Federal Reserve audit tool using public data. Not affiliated with or endorsed by the Federal Reserve System."

    const val NY_FED_SOFR_URL = "https://markets.newyorkfed.org/api/rates/secured/sofr/last/14.json"
    const val NY_FED_EFFR_URL = "https://markets.newyorkfed.org/api/rates/unsecured/effr/last/14.json"

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    val officialResources: List<FedOfficialResource> = listOf(
        FedOfficialResource(
            title = "Federal Reserve H.4.1 — Reserve Balances",
            subtitle = "Weekly balance sheet, SOMA holdings, TGA & depository reserves",
            url = "https://www.federalreserve.gov/releases/h41/",
        ),
        FedOfficialResource(
            title = "NY Fed Markets Data API (SOFR & EFFR)",
            subtitle = "Official zero-key REST API for reference rates & open market ops",
            url = "https://markets.newyorkfed.org/static/docs/markets-api.html",
        ),
        FedOfficialResource(
            title = "FFIEC Central Data Repository (Call Reports)",
            subtitle = "Public quarterly bank financial condition & ratio filings",
            url = "https://cdr.ffiec.gov/public/",
        ),
        FedOfficialResource(
            title = "12 U.S.C. § 1831o — Prompt Corrective Action",
            subtitle = "Statutory capital thresholds for FDIC-insured depository institutions",
            url = "https://www.law.cornell.edu/uscode/text/12/1831o",
        ),
        FedOfficialResource(
            title = "12 C.F.R. Part 249 — Liquidity Coverage Ratio",
            subtitle = "Federal Reserve Basel III HQLA & 30-day stressed outflow rule",
            url = "https://www.ecfr.gov/current/title-12/chapter-II/subchapter-A/part-249",
        ),
        FedOfficialResource(
            title = "12 C.F.R. Part 204 — Regulation D",
            subtitle = "Reserve requirements & depository institution definitions",
            url = "https://www.ecfr.gov/current/title-12/chapter-II/subchapter-A/part-204",
        ),
        FedOfficialResource(
            title = "FRED — Federal Reserve Economic Data",
            subtitle = "Public macroeconomic, monetary base & reserve time series",
            url = "https://fred.stlouisfed.org/",
        ),
    )

    fun defaultControls(): List<FedAuditControl> {
        val now = nowIso()
        return listOf(
            FedAuditControl("fed_reg_d", "Regulation D Reserve Reporting", "12 C.F.R. Part 204", "Reconcile FR 2900 / depository reserve balances against GL cash accounts.", FedAuditControlStatus.PENDING, now),
            FedAuditControl("fed_lcr_hqla", "Basel III LCR & HQLA Stress Audit", "12 C.F.R. Part 249", "Verify unencumbered Level 1/2A/2B HQLA eligibility and 30-day net cash outflows.", FedAuditControlStatus.PENDING, now),
            FedAuditControl("fed_call_report", "Call Report / FR Y-9C Reconciliation", "FFIEC 031/041 · FR Y-9C", "Tie quarterly regulatory schedules back to audited trial balance with sign-off.", FedAuditControlStatus.PENDING, now),
            FedAuditControl("fed_h41_recon", "Fed Master Account & H.4.1 Reconciliation", "Federal Reserve H.4.1", "Reconcile Federal Reserve master account sweeps, Fedwire, and interest on reserves.", FedAuditControlStatus.PENDING, now),
            FedAuditControl("fed_reg_w", "Regulation W Affiliate Transaction Limits", "12 U.S.C. § 371c · Part 223", "Enforce 10%/20% covered transaction caps, arm's-length pricing, and collateral rules.", FedAuditControlStatus.PENDING, now),
            FedAuditControl("fed_bsa_aml", "BSA / AML & OFAC Screening Audit", "31 U.S.C. § 5318 · 31 C.F.R. Ch. X", "Independent annual testing of SAR/CTR timeliness, CDD, and sanctions screening.", FedAuditControlStatus.PENDING, now),
            FedAuditControl("fed_sr11_7", "Model Risk Management (SR 11-7)", "Fed SR 11-7 / OCC 2011-12", "Maintain inventory, validation documentation, and backtesting for risk/ALM models.", FedAuditControlStatus.PENDING, now),
            FedAuditControl("fed_audit_indep", "Internal Audit Charter & Independence", "Interagency Policy · IIA", "Verify audit committee reporting line, unrestricted access, and issue remediation tracking.", FedAuditControlStatus.PENDING, now),
        )
    }

    fun loadControls(context: Context): List<FedAuditControl> {
        val raw = context.getSharedPreferences(FED_AUDIT_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_FED_CONTROLS, null) ?: return defaultControls()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val status = runCatching { FedAuditControlStatus.valueOf(obj.getString("status")) }
                    .getOrDefault(FedAuditControlStatus.PENDING)
                FedAuditControl(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    authority = obj.optString("authority", "Fed Supervision"),
                    requirement = obj.optString("requirement", ""),
                    status = status,
                    updatedAtUtc = obj.optString("updatedAtUtc", nowIso()),
                )
            }
            if (parsed.isEmpty()) defaultControls() else parsed
        }.getOrDefault(defaultControls())
    }

    fun cycleControlStatus(context: Context, controlId: String): List<FedAuditControl> {
        val updated = loadControls(context).map { c ->
            if (c.id == controlId) {
                val next = when (c.status) {
                    FedAuditControlStatus.PENDING -> FedAuditControlStatus.PASS
                    FedAuditControlStatus.PASS -> FedAuditControlStatus.DEFICIENT
                    FedAuditControlStatus.DEFICIENT -> FedAuditControlStatus.PENDING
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
                    put("authority", c.authority)
                    put("requirement", c.requirement)
                    put("status", c.status.name)
                    put("updatedAtUtc", c.updatedAtUtc)
                },
            )
        }
        context.getSharedPreferences(FED_AUDIT_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FED_CONTROLS, arr.toString())
            .apply()
        return updated
    }

    fun computeReserveSnapshot(input: ReserveSnapshotInput): ReserveSnapshotRecord {
        val outflows = input.netOutflows30dUsd.coerceAtLeast(1.0)
        val exposure = input.totalExposureUsd.coerceAtLeast(1.0)
        val rwa = input.riskWeightedAssetsUsd.coerceAtLeast(1.0)
        val deposits = input.totalDepositsUsd.coerceAtLeast(1.0)
        val loans = input.totalLoansUsd.coerceAtLeast(1.0)
        val npl = input.nonPerformingLoansUsd.coerceAtLeast(0.0)

        val lcr = (input.hqlaUsd.coerceAtLeast(0.0) / outflows) * 100.0
        val tier1Rbc = (input.tier1CapitalUsd.coerceAtLeast(0.0) / rwa) * 100.0
        val leverage = (input.tier1CapitalUsd.coerceAtLeast(0.0) / exposure) * 100.0
        val reservePct = (input.fedReserveBalanceUsd.coerceAtLeast(0.0) / deposits) * 100.0
        val nplPct = (npl / loans) * 100.0
        val coverage = if (npl > 0.0) (input.allowanceCreditLossUsd.coerceAtLeast(0.0) / npl) * 100.0 else 0.0

        val pca = when {
            tier1Rbc >= 8.0 && leverage >= 5.0 -> "WELL_CAPITALIZED"
            tier1Rbc >= 6.0 && leverage >= 4.0 -> "ADEQUATELY_CAPITALIZED"
            tier1Rbc >= 4.0 && leverage >= 3.0 -> "UNDERCAPITALIZED"
            else -> "SIGNIFICANTLY_UNDERCAPITALIZED"
        }
        val inst = input.institutionName.trim().ifEmpty { "Member Bank Entity" }
        val date = input.snapshotDateIso.trim().ifEmpty { nowIso().take(10) }
        val id = "SNP-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()
        val canonical = String.format(
            Locale.US,
            "%s|%s|%s|%.2f|%.2f|%.2f|%.2f|%.2f|%.2f|%s",
            id, inst, date, lcr, tier1Rbc, leverage, reservePct, nplPct, coverage, pca,
        )
        return ReserveSnapshotRecord(
            id = id,
            institutionName = inst,
            snapshotDateIso = date,
            hqlaUsd = input.hqlaUsd.coerceAtLeast(0.0),
            netOutflows30dUsd = input.netOutflows30dUsd.coerceAtLeast(0.0),
            fedReserveBalanceUsd = input.fedReserveBalanceUsd.coerceAtLeast(0.0),
            tier1CapitalUsd = input.tier1CapitalUsd.coerceAtLeast(0.0),
            lcrPct = lcr,
            tier1RbcPct = tier1Rbc,
            tier1LeveragePct = leverage,
            reserveToDepositPct = reservePct,
            nplRatioPct = nplPct,
            aclCoveragePct = coverage,
            pcaCategory = pca,
            createdAtUtc = ts,
            sha256 = sha256Hex(canonical),
        )
    }

    fun loadReserveSnapshots(context: Context): List<ReserveSnapshotRecord> {
        val raw = context.getSharedPreferences(FED_AUDIT_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_RESERVE_SNAPSHOTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                ReserveSnapshotRecord(
                    id = obj.getString("id"),
                    institutionName = obj.optString("institutionName", "Member Bank"),
                    snapshotDateIso = obj.optString("snapshotDateIso", ""),
                    hqlaUsd = obj.optDouble("hqlaUsd", 0.0),
                    netOutflows30dUsd = obj.optDouble("netOutflows30dUsd", 0.0),
                    fedReserveBalanceUsd = obj.optDouble("fedReserveBalanceUsd", 0.0),
                    tier1CapitalUsd = obj.optDouble("tier1CapitalUsd", 0.0),
                    lcrPct = obj.optDouble("lcrPct", 0.0),
                    tier1RbcPct = obj.optDouble("tier1RbcPct", 0.0),
                    tier1LeveragePct = obj.optDouble("tier1LeveragePct", 0.0),
                    reserveToDepositPct = obj.optDouble("reserveToDepositPct", 0.0),
                    nplRatioPct = obj.optDouble("nplRatioPct", 0.0),
                    aclCoveragePct = obj.optDouble("aclCoveragePct", 0.0),
                    pcaCategory = obj.optString("pcaCategory", "UNDERCAPITALIZED"),
                    createdAtUtc = obj.optString("createdAtUtc", nowIso()),
                    sha256 = obj.optString("sha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveReserveSnapshot(context: Context, snapshot: ReserveSnapshotRecord): List<ReserveSnapshotRecord> {
        val existing = loadReserveSnapshots(context).filterNot { it.id == snapshot.id }
        val updated = (existing + snapshot).sortedBy { it.snapshotDateIso }.takeLast(30)
        persistSnapshots(context, updated)
        return updated
    }

    fun deleteReserveSnapshot(context: Context, snapshotId: String): List<ReserveSnapshotRecord> {
        val updated = loadReserveSnapshots(context).filterNot { it.id == snapshotId }
        persistSnapshots(context, updated)
        return updated
    }

    private fun persistSnapshots(context: Context, list: List<ReserveSnapshotRecord>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("institutionName", s.institutionName)
                    put("snapshotDateIso", s.snapshotDateIso)
                    put("hqlaUsd", s.hqlaUsd)
                    put("netOutflows30dUsd", s.netOutflows30dUsd)
                    put("fedReserveBalanceUsd", s.fedReserveBalanceUsd)
                    put("tier1CapitalUsd", s.tier1CapitalUsd)
                    put("lcrPct", s.lcrPct)
                    put("tier1RbcPct", s.tier1RbcPct)
                    put("tier1LeveragePct", s.tier1LeveragePct)
                    put("reserveToDepositPct", s.reserveToDepositPct)
                    put("nplRatioPct", s.nplRatioPct)
                    put("aclCoveragePct", s.aclCoveragePct)
                    put("pcaCategory", s.pcaCategory)
                    put("createdAtUtc", s.createdAtUtc)
                    put("sha256", s.sha256)
                },
            )
        }
        context.getSharedPreferences(FED_AUDIT_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RESERVE_SNAPSHOTS, arr.toString())
            .apply()
    }

    fun evaluateCamels(input: CamelsRatingInput): CamelsEvaluationResult {
        val c = input.capital.coerceIn(1, 5)
        val a = input.assetQuality.coerceIn(1, 5)
        val m = input.management.coerceIn(1, 5)
        val e = input.earnings.coerceIn(1, 5)
        val l = input.liquidity.coerceIn(1, 5)
        val s = input.sensitivity.coerceIn(1, 5)
        val avg = (c + a + m + e + l + s) / 6.0
        val composite = kotlin.math.round(avg).toInt().coerceIn(1, 5)

        val (designation, action) = when (composite) {
            1 -> "Strong" to "Standard supervisory examination cycle; maintain strong governance and capital buffers."
            2 -> "Satisfactory" to "Fundamentally sound; monitor minor noted weaknesses during regular examination cycles."
            3 -> "Less Than Satisfactory" to "Elevated supervisory attention; adopt board-monitored remediation milestones."
            4 -> "Deficient" to "Close supervisory monitoring; potential informal/formal enforcement action and capital restoration plan."
            else -> "Critically Deficient" to "Immediate supervisory intervention risk under 12 U.S.C. § 1831o Prompt Corrective Action."
        }
        val canonical = "CAMELS|$c|$a|$m|$e|$l|$s|$composite|$designation"
        return CamelsEvaluationResult(
            compositeScore = avg,
            compositeRating = composite,
            designation = designation,
            supervisoryAction = action,
            sha256 = sha256Hex(canonical),
        )
    }

    fun parseNyFedRatesJson(jsonBody: String, fallbackType: String): List<FedRatePoint> {
        return runCatching {
            val arr = JSONObject(jsonBody).optJSONArray("refRates") ?: return emptyList()
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val date = obj.optString("effectiveDate", "").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val rate = obj.optDouble("percentRate", Double.NaN)
                if (rate.isNaN()) return@mapNotNull null
                FedRatePoint(
                    effectiveDate = date,
                    type = obj.optString("type", fallbackType),
                    percentRate = rate,
                    volumeInBillions = obj.optDouble("volumeInBillions", 0.0),
                )
            }.sortedBy { it.effectiveDate }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchLiveNyFedRates(transport: ConnectionHttpTransport): FedRatesFetchResult {
        val sofrRes = runCatching { transport.get(NY_FED_SOFR_URL) }.getOrNull()
        val effrRes = runCatching { transport.get(NY_FED_EFFR_URL) }.getOrNull()
        val sofrPoints = if (sofrRes != null && sofrRes.code in 200..299) {
            parseNyFedRatesJson(sofrRes.body, "SOFR")
        } else {
            emptyList()
        }
        val effrPoints = if (effrRes != null && effrRes.code in 200..299) {
            parseNyFedRatesJson(effrRes.body, "EFFR")
        } else {
            emptyList()
        }
        val ok = sofrPoints.isNotEmpty() || effrPoints.isNotEmpty()
        val msg = when {
            sofrPoints.isNotEmpty() && effrPoints.isNotEmpty() ->
                "Synced NY Fed Markets API · ${sofrPoints.size} SOFR & ${effrPoints.size} EFFR points."
            ok ->
                "Partial NY Fed sync · ${sofrPoints.size} SOFR, ${effrPoints.size} EFFR points."
            else ->
                "Unable to reach NY Fed Markets API (SOFR HTTP ${sofrRes?.code ?: 0}, EFFR HTTP ${effrRes?.code ?: 0})."
        }
        return FedRatesFetchResult(
            ok = ok,
            sofrPoints = sofrPoints,
            effrPoints = effrPoints,
            message = msg,
        )
    }

    fun cacheNyFedRates(context: Context, sofr: List<FedRatePoint>, effr: List<FedRatePoint>) {
        val root = JSONObject().apply {
            put("sofr", encodeRateList(sofr))
            put("effr", encodeRateList(effr))
        }
        context.getSharedPreferences(FED_AUDIT_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_NYFED_RATES, root.toString())
            .apply()
    }

    fun loadCachedNyFedRates(context: Context): Pair<List<FedRatePoint>, List<FedRatePoint>> {
        val raw = context.getSharedPreferences(FED_AUDIT_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_NYFED_RATES, null) ?: return emptyList<FedRatePoint>() to emptyList()
        return runCatching {
            val obj = JSONObject(raw)
            decodeRateList(obj.optJSONArray("sofr")) to decodeRateList(obj.optJSONArray("effr"))
        }.getOrDefault(emptyList<FedRatePoint>() to emptyList())
    }

    private fun encodeRateList(points: List<FedRatePoint>): JSONArray = JSONArray().apply {
        points.forEach { p ->
            put(
                JSONObject().apply {
                    put("effectiveDate", p.effectiveDate)
                    put("type", p.type)
                    put("percentRate", p.percentRate)
                    put("volumeInBillions", p.volumeInBillions)
                },
            )
        }
    }

    private fun decodeRateList(arr: JSONArray?): List<FedRatePoint> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            FedRatePoint(
                effectiveDate = obj.optString("effectiveDate", ""),
                type = obj.optString("type", ""),
                percentRate = obj.optDouble("percentRate", 0.0),
                volumeInBillions = obj.optDouble("volumeInBillions", 0.0),
            )
        }.filter { it.effectiveDate.isNotBlank() }
    }

    fun exportFedAuditDossierJson(
        institutionName: String,
        snapshots: List<ReserveSnapshotRecord>,
        camels: CamelsEvaluationResult,
        controls: List<FedAuditControl>,
    ): Pair<String, String> {
        val root = JSONObject().apply {
            put("schema", "anika.fed.reserve.audit/v1")
            put("notice", INDEPENDENT_FED_NOTICE)
            put("institutionName", institutionName.trim().ifEmpty { "Member Bank Entity" })
            put("generatedAtUtc", nowIso())
            put("camelsCompositeRating", camels.compositeRating)
            put("camelsCompositeScore", String.format(Locale.US, "%.2f", camels.compositeScore))
            put("camelsDesignation", camels.designation)
            put(
                "controls",
                JSONArray().apply {
                    controls.forEach { c ->
                        put(
                            JSONObject().apply {
                                put("id", c.id)
                                put("title", c.title)
                                put("authority", c.authority)
                                put("status", c.status.label)
                            },
                        )
                    }
                },
            )
            put(
                "reserveSnapshots",
                JSONArray().apply {
                    snapshots.forEach { s ->
                        put(
                            JSONObject().apply {
                                put("id", s.id)
                                put("date", s.snapshotDateIso)
                                put("lcrPct", String.format(Locale.US, "%.2f", s.lcrPct))
                                put("tier1RbcPct", String.format(Locale.US, "%.2f", s.tier1RbcPct))
                                put("tier1LeveragePct", String.format(Locale.US, "%.2f", s.tier1LeveragePct))
                                put("reserveToDepositPct", String.format(Locale.US, "%.2f", s.reserveToDepositPct))
                                put("pcaCategory", s.pcaCategory)
                                put("sha256", s.sha256)
                            },
                        )
                    }
                },
            )
        }
        val json = root.toString(2).replace("\\/", "/")
        return json to sha256Hex(json)
    }
}
