package com.example.ucc

import android.content.Context
import com.example.bridge.ConnectionHttpTransport
import com.example.bridge.sha256Hex
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

private const val LE_AUDIT_PREFS = "anika_law_enforcement_audit"
private const val KEY_LE_CONTROLS = "le_audit_controls_json"
private const val KEY_LE_PACKETS = "le_incident_packets_json"
private const val KEY_LE_REQUESTS = "le_records_requests_json"

enum class LeControlStatus(val label: String) {
    PENDING("PENDING"),
    PASS("PASS"),
    DEFICIENT("DEFICIENT"),
}

enum class LeAuditDomain(val label: String) {
    USE_OF_FORCE("Use of Force"),
    STOPS_SEIZURES("Stops & Seizures"),
    BRADY_GIGLIO("Brady / Giglio"),
    BWC_EVIDENCE("BWC & Evidence"),
    ACCOUNTABILITY("IA & Oversight"),
    TRAINING_EIS("Training & EIS"),
}

enum class LeAuditGrade(val label: String) {
    EXEMPLARY("EXEMPLARY"),
    SATISFACTORY("SATISFACTORY"),
    MONITORING_RECOMMENDED("MONITORING_RECOMMENDED"),
    SYSTEMIC_RISK("SYSTEMIC_RISK"),
}

data class LeAuditControl(
    val id: String,
    val domain: LeAuditDomain,
    val title: String,
    val authority: String,
    val requirement: String,
    val weight: Int,
    val status: LeControlStatus,
    val updatedAtUtc: String,
)

data class LeAuditScoreSummary(
    val passCount: Int,
    val deficientCount: Int,
    val pendingCount: Int,
    val totalCount: Int,
    val weightedScorePct: Int,
    val grade: LeAuditGrade,
    val monellExposureNote: String,
)

enum class LeEncounterType(val label: String) {
    TRAFFIC_STOP("Traffic Stop"),
    TERRY_STOP("Terry Stop / Frisk"),
    CUSTODIAL_ARREST("Custodial Arrest"),
    USE_OF_FORCE("Use of Force"),
    SEARCH_WARRANT("Search / Seizure"),
}

data class LeIncidentEvaluationInput(
    val agencyName: String,
    val incidentRef: String,
    val encounterType: LeEncounterType,
    val reasonableSuspicionOrProbableCause: Boolean,
    val mirandaWarningGivenWhenCustodial: Boolean,
    val bwcActivatedAsRequired: Boolean,
    val forceUsed: Boolean,
    val severeCrimeAlleged: Boolean,
    val immediateSafetyThreat: Boolean,
    val activeResistanceOrFlight: Boolean,
    val deEscalationAttempted: Boolean,
    val medicalAidRenderedIfNeeded: Boolean,
    val supervisoryReviewCompleted: Boolean,
    val bradyGiglioDisclosureRequired: Boolean,
    val bradyGiglioDisclosedToProsecutor: Boolean,
)

data class LeIncidentAuditPacket(
    val id: String,
    val agencyName: String,
    val incidentRef: String,
    val encounterType: LeEncounterType,
    val verdict: String, // CONSTITUTIONALLY_SOUND, POLICY_REVIEW_NEEDED, POTENTIAL_VIOLATION_FLAGGED
    val monellRiskPoints: Int, // 0..100
    val findings: List<String>,
    val citations: List<String>,
    val createdAtUtc: String,
    val packetText: String,
    val sha256: String,
)

data class LeDepartmentMetricsInput(
    val departmentName: String,
    val swornOfficers: Int,
    val annualBudgetUsd: Double,
    val totalStops: Int,
    val totalSearches: Int,
    val totalArrests: Int,
    val useOfForceIncidents: Int,
    val bwcEligibleEvents: Int,
    val bwcRecordedEvents: Int,
    val citizenComplaints: Int,
    val sustainedComplaints: Int,
    val civilSettlementPayoutUsd: Double,
    val comparisonGroupStopSharePct: Double,
    val comparisonGroupPopulationSharePct: Double,
)

data class LeMetricAssessment(
    val label: String,
    val valueText: String,
    val thresholdNote: String,
    val status: String, // WITHIN_NORM, ELEVATED_WATCH, AUDIT_TRIGGER
)

data class LeDepartmentMetricsReport(
    val departmentName: String,
    val useOfForcePer100Arrests: Double,
    val bwcCompliancePct: Double,
    val complaintSustainmentPct: Double,
    val forcePerOfficer: Double,
    val searchRatePct: Double,
    val payoutShareOfBudgetPct: Double,
    val disparityRatio: Double?,
    val overallStatus: String,
    val metrics: List<LeMetricAssessment>,
    val sha256: String,
)

enum class PublicRecordsLaw(
    val stateLabel: String,
    val citation: String,
    val responseBusinessDays: Int,
) {
    FEDERAL_FOIA("Federal FOIA", "5 U.S.C. § 552", 20),
    WASHINGTON_PRA("Washington (PRA)", "RCW 42.56", 5),
    CALIFORNIA_CPRA("California (CPRA)", "Cal. Gov. Code § 7920.000", 10),
    NEW_YORK_FOIL("New York (FOIL)", "N.Y. Pub. Off. Law § 84", 5),
    TEXAS_TPIA("Texas (TPIA)", "Tex. Gov. Code Ch. 552", 10),
    FLORIDA_SUNSHINE("Florida (Sunshine)", "Fla. Stat. Ch. 119", 5),
    COLORADO_CORA("Colorado (CORA)", "C.R.S. § 24-72-201", 3),
    GENERAL_STATE("General State Open Records", "Applicable State Sunshine Act", 10),
}

enum class LeRecordCategory(val label: String) {
    BWC_DASHCAM("Body-Worn / Dashcam Footage"),
    CAD_DISPATCH("CAD / 911 Dispatch Logs"),
    USE_OF_FORCE_REPORTS("Use-of-Force Reports & Audits"),
    SUSTAINED_IA("Sustained IA / Misconduct Files"),
    BRADY_GIGLIO_POLICY("Brady/Giglio Disclosure Policies & Logs"),
    SETTLEMENT_PAYOUTS("Civil Rights Settlement & Payout Ledgers"),
    GENERAL_ORDERS("Department General Orders / SOPs"),
    OVERTIME_GRANTS("Federal Grant / Overtime Audit Ledgers"),
}

data class LePublicRecordsRequestInput(
    val requesterName: String,
    val agencyName: String,
    val agencyRecordsAddress: String,
    val law: PublicRecordsLaw,
    val dateRangeLabel: String,
    val incidentOrCaseRef: String,
    val selectedCategories: Set<LeRecordCategory>,
    val requestFeeWaiverPublicInterest: Boolean,
)

data class LePublicRecordsRequest(
    val id: String,
    val agencyName: String,
    val law: PublicRecordsLaw,
    val createdAtUtc: String,
    val requestText: String,
    val sha256: String,
)

data class LeOversightLink(
    val title: String,
    val subtitle: String,
    val url: String,
)

data class LeEndpointProbeResult(
    val name: String,
    val url: String,
    val ok: Boolean,
    val httpCode: Int,
    val latencyMs: Long,
    val detail: String,
)

object LawEnforcementAuditEngine {

    const val INDEPENDENT_OVERSIGHT_NOTICE =
        "Independent civilian oversight & legal research tool. Not affiliated with, endorsed by, or acting as any government or law enforcement agency."

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    val officialOversightLinks: List<LeOversightLink> = listOf(
        LeOversightLink(
            title = "DOJ — Police Misconduct Enforcement (§ 12601)",
            subtitle = "Civil Rights Division pattern-or-practice authority & consent decrees",
            url = "https://www.justice.gov/crt/conduct-law-enforcement-agencies",
        ),
        LeOversightLink(
            title = "34 U.S.C. § 12601 — Cause of Action (Cornell LII)",
            subtitle = "Federal prohibition against pattern or practice depriving Constitutional rights",
            url = "https://www.law.cornell.edu/uscode/text/34/12601",
        ),
        LeOversightLink(
            title = "42 U.S.C. § 1983 — Civil Action (Cornell LII)",
            subtitle = "Deprivation of rights under color of law & Monell municipal liability",
            url = "https://www.law.cornell.edu/uscode/text/42/1983",
        ),
        LeOversightLink(
            title = "DOJ COPS Office — Resources & BWC Guidance",
            subtitle = "Federal community policing standards, audits & de-escalation toolkits",
            url = "https://cops.usdoj.gov/",
        ),
        LeOversightLink(
            title = "CALEA — Law Enforcement Accreditation",
            subtitle = "Independent agency standards for force, evidence, IA & Brady/Giglio",
            url = "https://www.calea.org/",
        ),
        LeOversightLink(
            title = "NACOLE — Civilian Oversight of Law Enforcement",
            subtitle = "National Association for Civilian Oversight audits & best practices",
            url = "https://www.nacole.org/",
        ),
        LeOversightLink(
            title = "FBI Crime Data Explorer (Open Data)",
            subtitle = "Public federal crime & law enforcement agency reporting portal",
            url = "https://cde.ucr.cjis.gov/",
        ),
        LeOversightLink(
            title = "FOIA.gov — Federal Public Records Portal",
            subtitle = "Official federal Freedom of Information Act guide & requests",
            url = "https://www.foia.gov/",
        ),
    )

    fun defaultControls(): List<LeAuditControl> {
        val now = nowIso()
        return listOf(
            LeAuditControl(
                id = "le_graham_uof",
                domain = LeAuditDomain.USE_OF_FORCE,
                title = "Objective-Reasonableness Use-of-Force Policy",
                authority = "4th Amend. · Graham v. Connor, 490 U.S. 386 (1989)",
                requirement = "Written policy defines force proportionality, duty to intervene, de-escalation, and post-force medical aid.",
                weight = 15,
                status = LeControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            LeAuditControl(
                id = "le_uof_review",
                domain = LeAuditDomain.USE_OF_FORCE,
                title = "Independent Force Review & Supervisory Sign-Off",
                authority = "34 U.S.C. § 12601 · CALEA Ch. 4",
                requirement = "Every reportable use of force reviewed by uninvolved supervisor with documented findings and trend tracking.",
                weight = 12,
                status = LeControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            LeAuditControl(
                id = "le_terry_stops",
                domain = LeAuditDomain.STOPS_SEIZURES,
                title = "Articulable-Suspicion Stop & Frisk Documentation",
                authority = "4th Amend. · Terry v. Ohio, 392 U.S. 1 (1968)",
                requirement = "Officers record specific articulable facts, duration, search basis, and disposition for stops and pat-downs.",
                weight = 10,
                status = LeControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            LeAuditControl(
                id = "le_miranda_custody",
                domain = LeAuditDomain.STOPS_SEIZURES,
                title = "Custodial Interrogation & Miranda Protocol",
                authority = "5th Amend. · Miranda v. Arizona, 384 U.S. 436 (1966)",
                requirement = "Recorded advisement and voluntary waiver required prior to custodial interrogation.",
                weight = 8,
                status = LeControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            LeAuditControl(
                id = "le_brady_giglio",
                domain = LeAuditDomain.BRADY_GIGLIO,
                title = "Brady / Giglio Exculpatory & Impeachment Tracking",
                authority = "14th Amend. · Brady (1963) · Giglio (1972)",
                requirement = "Sustained dishonesty, bias, or integrity findings formally flagged and disclosed to prosecutors.",
                weight = 12,
                status = LeControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            LeAuditControl(
                id = "le_bwc_audit",
                domain = LeAuditDomain.BWC_EVIDENCE,
                title = "Body-Worn Camera Activation & Random Audit",
                authority = "DOJ COPS BWC Standards",
                requirement = "Clear activation rules, tamper-evident retention schedule, and random monthly supervisor footage audits.",
                weight = 10,
                status = LeControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            LeAuditControl(
                id = "le_evidence_chain",
                domain = LeAuditDomain.BWC_EVIDENCE,
                title = "Property & Evidence Chain-of-Custody Audit",
                authority = "CALEA Ch. 84 · Due Process",
                requirement = "Annual unannounced inventory audit, dual-custody cash/narcotics logs, and disposal verification.",
                weight = 8,
                status = LeControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            LeAuditControl(
                id = "le_ia_intake",
                domain = LeAuditDomain.ACCOUNTABILITY,
                title = "Accessible Civilian Complaint & IA Process",
                authority = "34 U.S.C. § 12601 · NACOLE Principles",
                requirement = "Anonymous/online complaint intake, anti-retaliation rule, tracked investigation deadlines, and complainant notice.",
                weight = 10,
                status = LeControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            LeAuditControl(
                id = "le_public_records",
                domain = LeAuditDomain.ACCOUNTABILITY,
                title = "Public Records & Open-Data Transparency",
                authority = "5 U.S.C. § 552 / State Sunshine Laws",
                requirement = "Timely fulfillment of open-records requests and annual publication of stop, force, and complaint aggregates.",
                weight = 7,
                status = LeControlStatus.PENDING,
                updatedAtUtc = now,
            ),
            LeAuditControl(
                id = "le_eis_training",
                domain = LeAuditDomain.TRAINING_EIS,
                title = "Early Intervention System (EIS) & CIT Training",
                authority = "Monell v. DSS (1978) · 42 U.S.C. § 1983",
                requirement = "Automated risk thresholds for complaints/force/overtime paired with annual crisis-intervention & legal updates.",
                weight = 8,
                status = LeControlStatus.PENDING,
                updatedAtUtc = now,
            ),
        )
    }

    fun loadControls(context: Context): List<LeAuditControl> {
        val raw = context.getSharedPreferences(LE_AUDIT_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LE_CONTROLS, null) ?: return defaultControls()
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val domain = runCatching { LeAuditDomain.valueOf(obj.getString("domain")) }
                    .getOrDefault(LeAuditDomain.ACCOUNTABILITY)
                val status = runCatching { LeControlStatus.valueOf(obj.getString("status")) }
                    .getOrDefault(LeControlStatus.PENDING)
                LeAuditControl(
                    id = obj.getString("id"),
                    domain = domain,
                    title = obj.getString("title"),
                    authority = obj.optString("authority", "Constitutional Policing"),
                    requirement = obj.optString("requirement", ""),
                    weight = obj.optInt("weight", 10),
                    status = status,
                    updatedAtUtc = obj.optString("updatedAtUtc", nowIso()),
                )
            }
            if (parsed.isEmpty()) defaultControls() else parsed
        }.getOrDefault(defaultControls())
    }

    fun cycleControlStatus(context: Context, controlId: String): List<LeAuditControl> {
        val updated = loadControls(context).map { c ->
            if (c.id == controlId) {
                val next = when (c.status) {
                    LeControlStatus.PENDING -> LeControlStatus.PASS
                    LeControlStatus.PASS -> LeControlStatus.DEFICIENT
                    LeControlStatus.DEFICIENT -> LeControlStatus.PENDING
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
                    put("domain", c.domain.name)
                    put("title", c.title)
                    put("authority", c.authority)
                    put("requirement", c.requirement)
                    put("weight", c.weight)
                    put("status", c.status.name)
                    put("updatedAtUtc", c.updatedAtUtc)
                },
            )
        }
        context.getSharedPreferences(LE_AUDIT_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LE_CONTROLS, arr.toString())
            .apply()
        return updated
    }

    fun computeAuditScore(controls: List<LeAuditControl>): LeAuditScoreSummary {
        val totalWeight = controls.sumOf { it.weight }.coerceAtLeast(1)
        val passedWeight = controls.filter { it.status == LeControlStatus.PASS }.sumOf { it.weight }
        val pct = ((passedWeight * 100.0) / totalWeight).toInt().coerceIn(0, 100)
        val passCount = controls.count { it.status == LeControlStatus.PASS }
        val deficientCount = controls.count { it.status == LeControlStatus.DEFICIENT }
        val pendingCount = controls.count { it.status == LeControlStatus.PENDING }

        val grade = when {
            deficientCount >= 3 || (deficientCount >= 2 && pct < 50) -> LeAuditGrade.SYSTEMIC_RISK
            deficientCount >= 1 || pct < 75 -> LeAuditGrade.MONITORING_RECOMMENDED
            pct >= 90 -> LeAuditGrade.EXEMPLARY
            else -> LeAuditGrade.SATISFACTORY
        }
        val monellNote = when (grade) {
            LeAuditGrade.SYSTEMIC_RISK ->
                "Multiple policy/oversight deficiencies elevate pattern-or-practice (34 U.S.C. § 12601) and Monell failure-to-train/supervise exposure."
            LeAuditGrade.MONITORING_RECOMMENDED ->
                "Documented gaps warrant corrective action plans, supervisory verification, and follow-up audit review."
            LeAuditGrade.SATISFACTORY ->
                "Core controls are largely met; maintain periodic random audits and public reporting."
            LeAuditGrade.EXEMPLARY ->
                "High readiness across Constitutional, Brady/Giglio, BWC, and oversight controls."
        }
        return LeAuditScoreSummary(
            passCount = passCount,
            deficientCount = deficientCount,
            pendingCount = pendingCount,
            totalCount = controls.size,
            weightedScorePct = pct,
            grade = grade,
            monellExposureNote = monellNote,
        )
    }

    fun exportAuditDossierJson(
        departmentName: String,
        controls: List<LeAuditControl>,
    ): Pair<String, String> {
        val cleanDept = departmentName.trim().ifEmpty { "Local Police Department" }
        val summary = computeAuditScore(controls)
        val root = JSONObject().apply {
            put("schema", "anika.le.department.audit/v1")
            put("notice", INDEPENDENT_OVERSIGHT_NOTICE)
            put("departmentName", cleanDept)
            put("generatedAtUtc", nowIso())
            put("weightedScorePct", summary.weightedScorePct)
            put("grade", summary.grade.label)
            put("passCount", summary.passCount)
            put("deficientCount", summary.deficientCount)
            put("pendingCount", summary.pendingCount)
            put("monellExposureNote", summary.monellExposureNote)
            put(
                "controls",
                JSONArray().apply {
                    controls.forEach { c ->
                        put(
                            JSONObject().apply {
                                put("id", c.id)
                                put("domain", c.domain.label)
                                put("title", c.title)
                                put("authority", c.authority)
                                put("weight", c.weight)
                                put("status", c.status.label)
                                put("updatedAtUtc", c.updatedAtUtc)
                            },
                        )
                    }
                },
            )
        }
        val json = root.toString(2).replace("\\/", "/")
        return json to sha256Hex(json)
    }

    fun evaluateIncident(input: LeIncidentEvaluationInput): LeIncidentAuditPacket {
        val findings = mutableListOf<String>()
        val citations = mutableListOf<String>()
        var riskPoints = 0
        var constitutionalFlags = 0

        if (!input.reasonableSuspicionOrProbableCause) {
            constitutionalFlags++
            riskPoints += 30
            when (input.encounterType) {
                LeEncounterType.TRAFFIC_STOP, LeEncounterType.TERRY_STOP -> {
                    findings.add("4th Amendment seizure risk: Detaining without reasonable, articulable suspicion violates Terry/Prouse standards.")
                    citations.add("U.S. Const. amend. IV; Terry v. Ohio, 392 U.S. 1 (1968); Delaware v. Prouse, 440 U.S. 648 (1979)")
                }
                else -> {
                    findings.add("4th Amendment probable-cause risk: Arrest or search lacked documented probable cause or valid warrant exception.")
                    citations.add("U.S. Const. amend. IV; 42 U.S.C. § 1983")
                }
            }
        }

        if (input.encounterType == LeEncounterType.CUSTODIAL_ARREST && !input.mirandaWarningGivenWhenCustodial) {
            constitutionalFlags++
            riskPoints += 18
            findings.add("5th Amendment Miranda issue: Statements from custodial interrogation without warnings risk suppression.")
            citations.add("U.S. Const. amend. V; Miranda v. Arizona, 384 U.S. 436 (1966)")
        }

        if (!input.bwcActivatedAsRequired) {
            riskPoints += 12
            findings.add("BWC policy deviation: Required body-worn camera recording was not documented; review justification and retention audit.")
            citations.add("DOJ COPS BWC Standards; CALEA Policy Compliance")
        }

        if (input.forceUsed) {
            val grahamRisk = !input.immediateSafetyThreat && !input.activeResistanceOrFlight && !input.severeCrimeAlleged
            if (grahamRisk) {
                constitutionalFlags++
                riskPoints += 30
                findings.add("4th Amendment excessive-force flag: Force used without documented severe crime, immediate threat, or active resistance/flight.")
                citations.add("Graham v. Connor, 490 U.S. 386 (1989); 42 U.S.C. § 1983")
            } else if (!input.deEscalationAttempted) {
                riskPoints += 10
                findings.add("Policy review: De-escalation opportunity not documented prior to force application.")
                citations.add("DOJ § 12601 Best Practices; Graham v. Connor, 490 U.S. 386 (1989)")
            }
            if (!input.medicalAidRenderedIfNeeded) {
                constitutionalFlags++
                riskPoints += 15
                findings.add("Duty-of-care / 14th Amendment risk: Post-force medical assessment or aid not documented.")
                citations.add("U.S. Const. amend. XIV; Estelle / Revere Medical Care Duties")
            }
            if (!input.supervisoryReviewCompleted) {
                riskPoints += 12
                findings.add("Accountability gap: Use-of-force incident awaits uninvolved supervisory review and sign-off.")
                citations.add("34 U.S.C. § 12601; Monell v. Dept. of Social Services, 436 U.S. 658 (1978)")
            }
        }

        if (input.bradyGiglioDisclosureRequired && !input.bradyGiglioDisclosedToProsecutor) {
            constitutionalFlags++
            riskPoints += 25
            findings.add("14th Amendment Brady/Giglio violation risk: Potential exculpatory or officer-impeachment material not disclosed to prosecution.")
            citations.add("Brady v. Maryland, 373 U.S. 83 (1963); Giglio v. United States, 405 U.S. 150 (1972)")
        }

        val cappedRisk = riskPoints.coerceIn(0, 100)
        val verdict = when {
            constitutionalFlags > 0 -> "POTENTIAL_VIOLATION_FLAGGED"
            findings.isNotEmpty() -> "POLICY_REVIEW_NEEDED"
            else -> "CONSTITUTIONALLY_SOUND"
        }
        if (findings.isEmpty()) {
            findings.add("Recorded facts satisfy checked 4th, 5th, and 14th Amendment baselines and core policy documentation controls.")
            citations.add("Graham v. Connor, 490 U.S. 386 (1989); Terry v. Ohio, 392 U.S. 1 (1968)")
        }

        val id = "INC-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val agency = input.agencyName.trim().ifEmpty { "Local Police Department" }
        val ref = input.incidentRef.trim().ifEmpty { "UNSPECIFIED-REF" }
        val ts = nowIso()

        val text = buildString {
            appendLine("=== LAW ENFORCEMENT CONSTITUTIONAL & POLICY AUDIT PACKET ===")
            appendLine("Packet ID: $id | Created UTC: $ts")
            appendLine("Agency: $agency | Ref: $ref | Type: ${input.encounterType.label}")
            appendLine("Verdict: $verdict | Monell/Policy Risk Score: $cappedRisk/100")
            appendLine()
            appendLine("FINDINGS:")
            findings.forEach { appendLine("- $it") }
            appendLine()
            appendLine("LEGAL AUTHORITIES:")
            citations.distinct().forEach { appendLine("- $it") }
            appendLine()
            appendLine("NOTICE: $INDEPENDENT_OVERSIGHT_NOTICE Informational audit worksheet — consult licensed legal counsel before filing claims.")
        }

        return LeIncidentAuditPacket(
            id = id,
            agencyName = agency,
            incidentRef = ref,
            encounterType = input.encounterType,
            verdict = verdict,
            monellRiskPoints = cappedRisk,
            findings = findings,
            citations = citations.distinct(),
            createdAtUtc = ts,
            packetText = text,
            sha256 = sha256Hex(text),
        )
    }

    fun loadIncidentPackets(context: Context): List<LeIncidentAuditPacket> {
        val raw = context.getSharedPreferences(LE_AUDIT_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LE_PACKETS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val type = runCatching { LeEncounterType.valueOf(obj.getString("encounterType")) }
                    .getOrDefault(LeEncounterType.TRAFFIC_STOP)
                val findingsArr = obj.optJSONArray("findings") ?: JSONArray()
                val citationsArr = obj.optJSONArray("citations") ?: JSONArray()
                LeIncidentAuditPacket(
                    id = obj.getString("id"),
                    agencyName = obj.optString("agencyName", ""),
                    incidentRef = obj.optString("incidentRef", ""),
                    encounterType = type,
                    verdict = obj.optString("verdict", "POLICY_REVIEW_NEEDED"),
                    monellRiskPoints = obj.optInt("monellRiskPoints", 0),
                    findings = (0 until findingsArr.length()).map { findingsArr.optString(it) },
                    citations = (0 until citationsArr.length()).map { citationsArr.optString(it) },
                    createdAtUtc = obj.optString("createdAtUtc", nowIso()),
                    packetText = obj.optString("packetText", ""),
                    sha256 = obj.optString("sha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveIncidentPacket(context: Context, packet: LeIncidentAuditPacket): List<LeIncidentAuditPacket> {
        val updated = listOf(packet) + loadIncidentPackets(context).take(29)
        val arr = JSONArray()
        updated.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("agencyName", p.agencyName)
                    put("incidentRef", p.incidentRef)
                    put("encounterType", p.encounterType.name)
                    put("verdict", p.verdict)
                    put("monellRiskPoints", p.monellRiskPoints)
                    put("findings", JSONArray(p.findings))
                    put("citations", JSONArray(p.citations))
                    put("createdAtUtc", p.createdAtUtc)
                    put("packetText", p.packetText)
                    put("sha256", p.sha256)
                },
            )
        }
        context.getSharedPreferences(LE_AUDIT_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LE_PACKETS, arr.toString())
            .apply()
        return updated
    }

    fun analyzeDepartmentMetrics(input: LeDepartmentMetricsInput): LeDepartmentMetricsReport {
        val officers = input.swornOfficers.coerceAtLeast(1)
        val arrests = input.totalArrests.coerceAtLeast(1)
        val stops = input.totalStops.coerceAtLeast(1)
        val bwcEligible = input.bwcEligibleEvents.coerceAtLeast(1)
        val complaints = input.citizenComplaints.coerceAtLeast(1)
        val budget = input.annualBudgetUsd.coerceAtLeast(1.0)

        val uofPer100 = (input.useOfForceIncidents.coerceAtLeast(0) * 100.0) / arrests
        val bwcPct = ((input.bwcRecordedEvents.coerceAtLeast(0) * 100.0) / bwcEligible).coerceIn(0.0, 100.0)
        val sustainPct = ((input.sustainedComplaints.coerceAtLeast(0) * 100.0) / complaints).coerceIn(0.0, 100.0)
        val forcePerOfficer = input.useOfForceIncidents.coerceAtLeast(0).toDouble() / officers
        val searchRatePct = ((input.totalSearches.coerceAtLeast(0) * 100.0) / stops).coerceIn(0.0, 100.0)
        val payoutPct = (input.civilSettlementPayoutUsd.coerceAtLeast(0.0) * 100.0) / budget
        val disparityRatio = if (input.comparisonGroupPopulationSharePct > 0.0 && input.comparisonGroupStopSharePct >= 0.0) {
            input.comparisonGroupStopSharePct / input.comparisonGroupPopulationSharePct
        } else {
            null
        }

        val assessments = buildList {
            add(
                LeMetricAssessment(
                    label = "Use of Force / 100 Arrests",
                    valueText = String.format(Locale.US, "%.2f", uofPer100),
                    thresholdNote = "Watch ≥ 4.0 · Audit Trigger ≥ 8.0",
                    status = when {
                        uofPer100 >= 8.0 -> "AUDIT_TRIGGER"
                        uofPer100 >= 4.0 -> "ELEVATED_WATCH"
                        else -> "WITHIN_NORM"
                    },
                ),
            )
            add(
                LeMetricAssessment(
                    label = "BWC Recording Compliance",
                    valueText = String.format(Locale.US, "%.1f%%", bwcPct),
                    thresholdNote = "Target ≥ 95% · Audit Trigger < 85%",
                    status = when {
                        bwcPct < 85.0 -> "AUDIT_TRIGGER"
                        bwcPct < 95.0 -> "ELEVATED_WATCH"
                        else -> "WITHIN_NORM"
                    },
                ),
            )
            add(
                LeMetricAssessment(
                    label = "Force Incidents / Sworn Officer",
                    valueText = String.format(Locale.US, "%.2f", forcePerOfficer),
                    thresholdNote = "Watch ≥ 0.40 · Audit Trigger ≥ 0.80",
                    status = when {
                        forcePerOfficer >= 0.80 -> "AUDIT_TRIGGER"
                        forcePerOfficer >= 0.40 -> "ELEVATED_WATCH"
                        else -> "WITHIN_NORM"
                    },
                ),
            )
            add(
                LeMetricAssessment(
                    label = "Complaint Sustainment Rate",
                    valueText = String.format(Locale.US, "%.1f%%", sustainPct),
                    thresholdNote = "Low (<5%) may signal weak IA; high (≥25%) warrants training review",
                    status = when {
                        input.citizenComplaints >= 10 && sustainPct < 5.0 -> "ELEVATED_WATCH"
                        sustainPct >= 25.0 -> "AUDIT_TRIGGER"
                        else -> "WITHIN_NORM"
                    },
                ),
            )
            add(
                LeMetricAssessment(
                    label = "Civil Payout Share of Budget",
                    valueText = String.format(Locale.US, "%.2f%%", payoutPct),
                    thresholdNote = "Watch ≥ 0.50% · Audit Trigger ≥ 1.50%",
                    status = when {
                        payoutPct >= 1.50 -> "AUDIT_TRIGGER"
                        payoutPct >= 0.50 -> "ELEVATED_WATCH"
                        else -> "WITHIN_NORM"
                    },
                ),
            )
            add(
                LeMetricAssessment(
                    label = "Post-Stop Search Rate",
                    valueText = String.format(Locale.US, "%.1f%%", searchRatePct),
                    thresholdNote = "Watch ≥ 10% · Audit Trigger ≥ 20%",
                    status = when {
                        searchRatePct >= 20.0 -> "AUDIT_TRIGGER"
                        searchRatePct >= 10.0 -> "ELEVATED_WATCH"
                        else -> "WITHIN_NORM"
                    },
                ),
            )
            if (disparityRatio != null) {
                add(
                    LeMetricAssessment(
                        label = "Stop-to-Population Disparity Ratio",
                        valueText = String.format(Locale.US, "%.2fx", disparityRatio),
                        thresholdNote = "1.00x parity · Watch ≥ 1.25x · Audit Trigger ≥ 1.50x",
                        status = when {
                            disparityRatio >= 1.50 -> "AUDIT_TRIGGER"
                            disparityRatio >= 1.25 -> "ELEVATED_WATCH"
                            else -> "WITHIN_NORM"
                        },
                    ),
                )
            }
        }

        val overall = when {
            assessments.any { it.status == "AUDIT_TRIGGER" } -> "AUDIT_TRIGGER"
            assessments.any { it.status == "ELEVATED_WATCH" } -> "ELEVATED_WATCH"
            else -> "WITHIN_NORM"
        }
        val cleanName = input.departmentName.trim().ifEmpty { "Local Police Department" }
        val hashSource = "$cleanName|$overall|${assessments.joinToString("|") { "${it.label}=${it.valueText}" }}"
        return LeDepartmentMetricsReport(
            departmentName = cleanName,
            useOfForcePer100Arrests = uofPer100,
            bwcCompliancePct = bwcPct,
            complaintSustainmentPct = sustainPct,
            forcePerOfficer = forcePerOfficer,
            searchRatePct = searchRatePct,
            payoutShareOfBudgetPct = payoutPct,
            disparityRatio = disparityRatio,
            overallStatus = overall,
            metrics = assessments,
            sha256 = sha256Hex(hashSource),
        )
    }

    fun buildPublicRecordsRequest(input: LePublicRecordsRequestInput): LePublicRecordsRequest {
        val requester = input.requesterName.trim().ifEmpty { "Requester Name" }
        val agency = input.agencyName.trim().ifEmpty { "Public Records Officer — Local Police Department" }
        val address = input.agencyRecordsAddress.trim().ifEmpty { "[Agency Public Records Address / Portal]" }
        val range = input.dateRangeLabel.trim().ifEmpty { "Past 12 months" }
        val ref = input.incidentOrCaseRef.trim().ifEmpty { "Department-wide aggregate audit" }
        val categories = if (input.selectedCategories.isEmpty()) {
            listOf(LeRecordCategory.GENERAL_ORDERS, LeRecordCategory.USE_OF_FORCE_REPORTS)
        } else {
            input.selectedCategories.toList()
        }
        val id = "PRR-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val ts = nowIso()

        val text = buildString {
            appendLine("=== PUBLIC RECORDS / ACCOUNTABILITY REQUEST (DRAFT) ===")
            appendLine("Request ID: $id | Prepared UTC: $ts")
            appendLine("Authority: ${input.law.stateLabel} — ${input.law.citation}")
            appendLine("Expected Statutory Response Window: ${input.law.responseBusinessDays} business days")
            appendLine()
            appendLine("To: $agency")
            appendLine("Address/Portal: $address")
            appendLine("From: $requester")
            appendLine()
            appendLine("Dear Public Records Officer,")
            appendLine()
            appendLine("Pursuant to ${input.law.citation}, please provide electronic copies of the following non-exempt public records relating to \"$ref\" covering the period: $range.")
            appendLine()
            appendLine("REQUESTED RECORDS:")
            categories.forEachIndexed { idx, cat ->
                appendLine("${idx + 1}. ${cat.label}")
            }
            appendLine()
            appendLine("If any record or portion is withheld or redacted, please cite the specific statutory exemption for each redaction and produce all reasonably segregable non-exempt portions.")
            if (input.requestFeeWaiverPublicInterest) {
                appendLine("FEE WAIVER REQUEST: Disclosure is primarily in the public interest to support civic transparency and lawful government oversight; please waive or minimize duplication fees and provide records electronically.")
            }
            appendLine()
            appendLine("NOTICE: $INDEPENDENT_OVERSIGHT_NOTICE Confirm agency-specific exemptions and deadlines before submission.")
        }

        return LePublicRecordsRequest(
            id = id,
            agencyName = agency,
            law = input.law,
            createdAtUtc = ts,
            requestText = text,
            sha256 = sha256Hex(text),
        )
    }

    fun loadPublicRecordsRequests(context: Context): List<LePublicRecordsRequest> {
        val raw = context.getSharedPreferences(LE_AUDIT_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LE_REQUESTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val law = runCatching { PublicRecordsLaw.valueOf(obj.getString("law")) }
                    .getOrDefault(PublicRecordsLaw.GENERAL_STATE)
                LePublicRecordsRequest(
                    id = obj.getString("id"),
                    agencyName = obj.optString("agencyName", ""),
                    law = law,
                    createdAtUtc = obj.optString("createdAtUtc", nowIso()),
                    requestText = obj.optString("requestText", ""),
                    sha256 = obj.optString("sha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun savePublicRecordsRequest(
        context: Context,
        request: LePublicRecordsRequest,
    ): List<LePublicRecordsRequest> {
        val updated = listOf(request) + loadPublicRecordsRequests(context).take(29)
        val arr = JSONArray()
        updated.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("agencyName", r.agencyName)
                    put("law", r.law.name)
                    put("createdAtUtc", r.createdAtUtc)
                    put("requestText", r.requestText)
                    put("sha256", r.sha256)
                },
            )
        }
        context.getSharedPreferences(LE_AUDIT_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LE_REQUESTS, arr.toString())
            .apply()
        return updated
    }

    suspend fun runOversightEndpointProbes(
        transport: ConnectionHttpTransport,
    ): List<LeEndpointProbeResult> {
        val targets = listOf(
            "DOJ Civil Rights § 12601" to "https://www.justice.gov/crt/conduct-law-enforcement-agencies",
            "FBI Crime Data Explorer" to "https://cde.ucr.cjis.gov/",
            "Cornell LII (34 U.S.C. § 12601)" to "https://www.law.cornell.edu/uscode/text/34/12601",
        )
        return targets.map { (name, url) ->
            val res = runCatching { transport.get(url) }.getOrNull()
            if (res == null) {
                LeEndpointProbeResult(
                    name = name,
                    url = url,
                    ok = false,
                    httpCode = 0,
                    latencyMs = 0L,
                    detail = "Network failure reaching endpoint.",
                )
            } else {
                val ok = res.code in 200..399
                LeEndpointProbeResult(
                    name = name,
                    url = url,
                    ok = ok,
                    httpCode = res.code,
                    latencyMs = res.latencyMs,
                    detail = if (ok) "HTTP ${res.code} OK (${res.latencyMs} ms)" else "HTTP ${res.code}: ${res.error ?: "check connectivity"}",
                )
            }
        }
    }
}
