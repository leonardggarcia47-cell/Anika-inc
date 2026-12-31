package com.example.ucc

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class LawyerToolTab(val label: String, val tag: String) {
    LEGAL_RESEARCH("Legal Research", "law_tab_research"),
    CONNECTIONS("Official Connections", "law_tab_connections"),
    DEADLINES("Court Deadlines", "law_tab_deadlines"),
    CONFLICTS("Conflict Check", "law_tab_conflicts"),
    FILING_DRAFTER("Filing & Briefs", "law_tab_drafter"),
    AUTOMATION("Automation", "law_tab_automation"),
    ALL_SKILLS("All Skills", "law_tab_skills"),
}

enum class OfficialLegalCategory(val label: String) {
    ALL("All"),
    FEDERAL_COURTS("Federal Courts"),
    STATUTES_REGS("Statutes & CFR"),
    STATE_WA_BAR("WA Courts & Bar"),
    FILING_FOIA("FOIA & Rulemaking"),
}

enum class LegalRuleDeadlineType(
    val label: String,
    val citation: String,
    val countValue: Int,
    val businessDaysOnly: Boolean,
    val supportsFrcp6dMailAdd: Boolean,
) {
    FRCP_12_ANSWER("Civil Answer to Complaint", "FRCP Rule 12(a)(1)(A)", 21, false, true),
    FRCP_12_US_ANSWER("U.S. Gov / Officer Answer", "FRCP Rule 12(a)(2)", 60, false, true),
    FRCP_59_ALTER("Motion to Alter / Amend Judgment", "FRCP Rule 59(e) (Non-extendable)", 28, false, false),
    FRAP_4_APPEAL("Notice of Civil Appeal", "FRAP Rule 4(a)(1)(A)", 30, false, false),
    FRAP_4_US_APPEAL("Notice of Appeal (U.S. Party)", "FRAP Rule 4(a)(1)(B)", 60, false, false),
    FOIA_RESPONSE("FOIA Agency Determination", "5 U.S.C. § 552(a)(6)(A)(i)", 20, true, false),
    WA_PRA_RESPONSE("WA Public Records Initial Reply", "RCW 42.56.520", 5, true, false),
    WA_CR_12_ANSWER("WA Superior Court Answer", "WA CR 12(a)(1)", 20, false, true),
}

enum class LegalDocumentTemplate(val label: String, val citation: String) {
    PRE_SUIT_DEMAND("Pre-Suit Demand & Notice", "FRCP Rule 11 · U.S. Const. Art. VI"),
    LITIGATION_HOLD("ESI Litigation Hold Notice", "FRCP Rule 37(e) Preservation"),
    JUDICIAL_NOTICE("Motion for Judicial Notice", "Fed. R. Evid. 201(b)(2)"),
    FOIA_APPEAL("FOIA Appeal & Fee Waiver", "5 U.S.C. § 552(a)(6)(A)(ii)"),
    SUBPOENA_SCHEDULE("Rule 45 Document Schedule", "FRCP Rule 45(a)(1)(A)(iii)"),
}

data class OfficialLegalConnection(
    val id: String,
    val name: String,
    val authority: String,
    val category: OfficialLegalCategory,
    val portalUrl: String,
    val apiProbeUrl: String? = null,
    val authNote: String,
    val scope: String,
)

data class LegalConnectionProbeStatus(
    val connectionId: String,
    val name: String,
    val healthy: Boolean,
    val httpStatusCode: Int,
    val latencyMs: Long,
    val detail: String,
)

data class CaseLawOpinionHit(
    val id: String,
    val caseName: String,
    val court: String,
    val dateFiled: String,
    val citation: String,
    val docketNumber: String,
    val snippet: String,
    val url: String,
)

data class EcfrRegulationHit(
    val titleNumber: String,
    val sectionLabel: String,
    val heading: String,
    val hierarchy: String,
    val url: String,
)

data class FederalRegisterLegalHit(
    val documentNumber: String,
    val title: String,
    val docType: String,
    val agencies: String,
    val publicationDate: String,
    val htmlUrl: String,
)

data class LegalSearchSnapshot(
    val success: Boolean,
    val sourceLabel: String,
    val query: String,
    val checkedAtUtc: String,
    val caseHits: List<CaseLawOpinionHit> = emptyList(),
    val ecfrHits: List<EcfrRegulationHit> = emptyList(),
    val fedRegHits: List<FederalRegisterLegalHit> = emptyList(),
    val summary: String,
    val errorMessage: String? = null,
)

data class ComputedLegalDeadline(
    val id: String,
    val matterTitle: String,
    val ruleType: LegalRuleDeadlineType,
    val triggerDate: String,
    val dueDate: String,
    val appliedMailDays: Int,
    val rolledWeekendNotice: Boolean,
    val createdAtUtc: String,
)

data class ConflictMatterEntry(
    val id: String,
    val matterName: String,
    val clientName: String,
    val adverseParties: List<String>,
    val opposingCounsel: String,
    val notes: String,
    val createdAtUtc: String,
)

data class ConflictScreeningReport(
    val reportId: String,
    val queryParty: String,
    val status: String,
    val matchedMatters: List<String>,
    val checkedMatterCount: Int,
    val sha256Digest: String,
    val checkedAtUtc: String,
)

data class DraftedLegalInstrument(
    val id: String,
    val template: LegalDocumentTemplate,
    val captionOrSubject: String,
    val recipientOrCourt: String,
    val bodyText: String,
    val sha256Digest: String,
    val createdAtUtc: String,
)

object LawyerToolsAndConnectionsEngine {

    const val COURTLISTENER_SEARCH_URL = "https://www.courtlistener.com/api/rest/v4/search/"
    const val COURTLISTENER_COURTS_PROBE_URL = "https://www.courtlistener.com/api/rest/v4/courts/?page_size=2"
    const val ECFR_SEARCH_URL = "https://www.ecfr.gov/api/search/v1/results"
    const val ECFR_TITLES_PROBE_URL = "https://www.ecfr.gov/api/versioner/v1/titles.json"
    const val FEDREG_SEARCH_URL = "https://www.federalregister.gov/api/v1/documents.json"

    const val PROFESSIONAL_NOTICE =
        "ATTORNEY WORKFLOW, PUBLIC COURT APIS & OFFICIAL LEGAL CONNECTIONS — Connects directly to public federal court, eCFR, Federal Register, DOJ, and state bar portals. Calculations and drafted filings are deterministic practitioner aids and must be verified against controlling local court rules before filing."

    private const val PREFS_NAME = "anika_lawyer_tools_v1"
    private const val KEY_DEADLINES_JSON = "deadlines_json"
    private const val KEY_CONFLICT_MATTERS_JSON = "conflict_matters_json"
    private const val KEY_DRAFTS_JSON = "legal_drafts_json"

    val officialConnections: List<OfficialLegalConnection> = listOf(
        OfficialLegalConnection(
            id = "conn_courtlistener",
            name = "CourtListener / Free Law Project API v4",
            authority = "Free Law Project (RECAP & Federal/State Courts)",
            category = OfficialLegalCategory.FEDERAL_COURTS,
            portalUrl = "https://www.courtlistener.com",
            apiProbeUrl = COURTLISTENER_COURTS_PROBE_URL,
            authNote = "Open REST v4",
            scope = "Federal & state judicial opinions, PACER RECAP dockets, and federal judges directory.",
        ),
        OfficialLegalConnection(
            id = "conn_uscourts_finder",
            name = "U.S. Courts Federal Court Finder",
            authority = "Administrative Office of the U.S. Courts",
            category = OfficialLegalCategory.FEDERAL_COURTS,
            portalUrl = "https://www.uscourts.gov/federal-court-finder/search",
            authNote = "Official Judiciary",
            scope = "Locate U.S. District, Bankruptcy, and Circuit Courts of Appeals by ZIP or jurisdiction.",
        ),
        OfficialLegalConnection(
            id = "conn_pacer_pcl",
            name = "PACER Case Locator (PCL) & CM/ECF",
            authority = "U.S. Judiciary PACER Service Center",
            category = OfficialLegalCategory.FEDERAL_COURTS,
            portalUrl = "https://pcl.uscourts.gov",
            authNote = "PACER Account",
            scope = "Nationwide index of federal appellate, district, and bankruptcy civil & criminal dockets.",
        ),
        OfficialLegalConnection(
            id = "conn_scotus",
            name = "Supreme Court of the United States",
            authority = "U.S. Supreme Court",
            category = OfficialLegalCategory.FEDERAL_COURTS,
            portalUrl = "https://www.supremecourt.gov",
            authNote = "Official Judiciary",
            scope = "Slip opinions, docket search, oral argument audio, and Supreme Court Rules.",
        ),
        OfficialLegalConnection(
            id = "conn_ecfr_api",
            name = "eCFR Official Code of Federal Regulations",
            authority = "Office of the Federal Register (GPO)",
            category = OfficialLegalCategory.STATUTES_REGS,
            portalUrl = "https://www.ecfr.gov",
            apiProbeUrl = ECFR_TITLES_PROBE_URL,
            authNote = "Zero-Key Live API",
            scope = "Live codified federal regulations across all 50 CFR titles with historical point-in-time diffs.",
        ),
        OfficialLegalConnection(
            id = "conn_fedreg_api",
            name = "Federal Register v1 Legal API",
            authority = "National Archives & GPO",
            category = OfficialLegalCategory.FILING_FOIA,
            portalUrl = "https://www.federalregister.gov",
            apiProbeUrl = "$FEDREG_SEARCH_URL?per_page=1",
            authNote = "Zero-Key Live API",
            scope = "Official daily federal notices, executive orders, proposed rules, and APA § 553 comment periods.",
        ),
        OfficialLegalConnection(
            id = "conn_constitution_annotated",
            name = "U.S. Constitution Annotated (CONAN)",
            authority = "Library of Congress / U.S. Congress",
            category = OfficialLegalCategory.STATUTES_REGS,
            portalUrl = "https://constitution.congress.gov/",
            authNote = "Official Congress",
            scope = "Clause-by-clause constitutional annotations, Supreme Court precedent, and Art. I–VI index.",
        ),
        OfficialLegalConnection(
            id = "conn_cornell_lii",
            name = "U.S. Code & UCC Reference (Cornell LII)",
            authority = "Cornell Legal Information Institute",
            category = OfficialLegalCategory.STATUTES_REGS,
            portalUrl = "https://www.law.cornell.edu/uscode/text",
            authNote = "Public Open Law",
            scope = "Full United States Code (Title 1–54), FRCP, FRE, FRAP, and Uniform Commercial Code.",
        ),
        OfficialLegalConnection(
            id = "conn_govinfo",
            name = "GovInfo Authentic Federal Law Archive",
            authority = "U.S. Government Publishing Office",
            category = OfficialLegalCategory.STATUTES_REGS,
            portalUrl = "https://www.govinfo.gov",
            authNote = "Official GPO",
            scope = "Digitally signed PDFs of Public Laws, U.S. Statutes at Large, and U.S. Courts Opinions.",
        ),
        OfficialLegalConnection(
            id = "conn_wa_courts",
            name = "Washington State Courts & Odyssey Portal",
            authority = "Washington Administrative Office of the Courts",
            category = OfficialLegalCategory.STATE_WA_BAR,
            portalUrl = "https://www.courts.wa.gov",
            authNote = "State Judiciary",
            scope = "WA Supreme Court, Court of Appeals, Superior & District court rules, patterns, and dockets.",
        ),
        OfficialLegalConnection(
            id = "conn_wa_rcw",
            name = "Washington Legislature RCW & WAC",
            authority = "Washington Office of the Code Reviser",
            category = OfficialLegalCategory.STATE_WA_BAR,
            portalUrl = "https://app.leg.wa.gov/rcw/",
            authNote = "Official State Code",
            scope = "Revised Code of Washington (including RCW 42.56 PRA & Title 62A UCC) and WAC rules.",
        ),
        OfficialLegalConnection(
            id = "conn_wsba",
            name = "Washington State Bar Association (WSBA)",
            authority = "Washington State Bar Association",
            category = OfficialLegalCategory.STATE_WA_BAR,
            portalUrl = "https://www.mywsba.org",
            authNote = "Official Bar Registry",
            scope = "Verify licensed attorney standing, disciplinary notices, and Ethics Opinions.",
        ),
        OfficialLegalConnection(
            id = "conn_foia_gov",
            name = "FOIA.gov National Agency Intake Portal",
            authority = "U.S. Department of Justice OIP",
            category = OfficialLegalCategory.FILING_FOIA,
            portalUrl = "https://www.foia.gov",
            authNote = "Official DOJ",
            scope = "Submit and track Freedom of Information Act requests across all federal executive agencies.",
        ),
        OfficialLegalConnection(
            id = "conn_doj",
            name = "U.S. Department of Justice Portal",
            authority = "U.S. Department of Justice",
            category = OfficialLegalCategory.FILING_FOIA,
            portalUrl = "https://www.justice.gov",
            authNote = "Official Federal",
            scope = "DOJ Civil, Antitrust, Criminal, Civil Rights divisions, and U.S. Attorney offices.",
        ),
    )

    fun filterConnections(category: OfficialLegalCategory, query: String): List<OfficialLegalConnection> {
        val q = query.trim().lowercase(Locale.US)
        return officialConnections.filter { conn ->
            val catOk = category == OfficialLegalCategory.ALL || conn.category == category
            val txtOk = q.isBlank() ||
                conn.name.lowercase(Locale.US).contains(q) ||
                conn.authority.lowercase(Locale.US).contains(q) ||
                conn.scope.lowercase(Locale.US).contains(q)
            catOk && txtOk
        }
    }

    suspend fun probeOfficialConnections(transport: UccHttpTransport): List<LegalConnectionProbeStatus> {
        val probeTargets = officialConnections.filter { !it.apiProbeUrl.isNullOrBlank() }
        return probeTargets.map { conn ->
            val url = conn.apiProbeUrl!!
            val start = System.currentTimeMillis()
            val resp = runCatching {
                transport.get(url, mapOf("Accept" to "application/json", "User-Agent" to "AnikaLawyerTools/1.0"))
            }.getOrElse { err ->
                val ms = (System.currentTimeMillis() - start).coerceAtLeast(0L)
                return@map LegalConnectionProbeStatus(
                    connectionId = conn.id,
                    name = conn.name,
                    healthy = false,
                    httpStatusCode = 0,
                    latencyMs = ms,
                    detail = "Network error: ${err.message ?: err.javaClass.simpleName}",
                )
            }
            val ms = (System.currentTimeMillis() - start).coerceAtLeast(0L)
            val ok = resp.statusCode in 200..299
            LegalConnectionProbeStatus(
                connectionId = conn.id,
                name = conn.name,
                healthy = ok,
                httpStatusCode = resp.statusCode,
                latencyMs = ms,
                detail = if (ok) "LIVE HTTP ${resp.statusCode} · ${resp.body.length} bytes" else "HTTP ${resp.statusCode}",
            )
        }
    }

    suspend fun searchCourtListenerOpinions(transport: UccHttpTransport, query: String): LegalSearchSnapshot {
        val now = nowUtcIso()
        val encoded = java.net.URLEncoder.encode(query.trim().ifBlank { "appropriations" }, "UTF-8")
        val url = "$COURTLISTENER_SEARCH_URL?q=$encoded&type=o"
        val resp = runCatching {
            transport.get(url, mapOf("Accept" to "application/json", "User-Agent" to "AnikaLawyerTools/1.0"))
        }.getOrElse { err ->
            return LegalSearchSnapshot(false, "CourtListener v4 Opinions", query, now, summary = "Network error querying CourtListener.", errorMessage = err.message)
        }
        if (resp.statusCode !in 200..299) {
            return LegalSearchSnapshot(false, "CourtListener v4 Opinions", query, now, summary = "CourtListener HTTP ${resp.statusCode}", errorMessage = "Upstream returned HTTP ${resp.statusCode}")
        }
        val hits = parseCourtListenerJson(resp.body)
        return LegalSearchSnapshot(
            success = true,
            sourceLabel = "CourtListener v4 Opinions",
            query = query,
            checkedAtUtc = now,
            caseHits = hits,
            summary = "Found ${hits.size} judicial opinion(s) matching '$query'.",
        )
    }

    fun parseCourtListenerJson(rawJson: String): List<CaseLawOpinionHit> {
        val arr = runCatching { JSONObject(rawJson).optJSONArray("results") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until minOf(arr.length(), 15)) {
                val o = arr.optJSONObject(i) ?: continue
                val caseName = o.optString("caseName").ifBlank { o.optString("case_name") }
                if (caseName.isBlank()) continue
                val citationsArr = o.optJSONArray("citation")
                val citation = if (citationsArr != null && citationsArr.length() > 0) {
                    citationsArr.optString(0)
                } else {
                    o.optString("citation")
                }
                val relUrl = o.optString("absolute_url")
                val fullUrl = if (relUrl.startsWith("http")) relUrl else "https://www.courtlistener.com$relUrl"
                add(
                    CaseLawOpinionHit(
                        id = o.optString("cluster_id").ifBlank { "cl_$i" },
                        caseName = caseName,
                        court = o.optString("court").ifBlank { o.optString("court_id") },
                        dateFiled = o.optString("dateFiled").ifBlank { o.optString("date_filed") },
                        citation = citation.ifBlank { "Unreported / Docket" },
                        docketNumber = o.optString("docketNumber").ifBlank { o.optString("docket_number") },
                        snippet = o.optString("snippet").replace(Regex("<[^>]*>"), ""),
                        url = fullUrl,
                    ),
                )
            }
        }
    }

    suspend fun searchEcfrRegulations(transport: UccHttpTransport, query: String): LegalSearchSnapshot {
        val now = nowUtcIso()
        val encoded = java.net.URLEncoder.encode(query.trim().ifBlank { "procurement" }, "UTF-8")
        val url = "$ECFR_SEARCH_URL?query=$encoded&per_page=10"
        val resp = runCatching {
            transport.get(url, mapOf("Accept" to "application/json", "User-Agent" to "AnikaLawyerTools/1.0"))
        }.getOrElse { err ->
            return LegalSearchSnapshot(false, "eCFR Official Search", query, now, summary = "Network error querying eCFR.", errorMessage = err.message)
        }
        if (resp.statusCode !in 200..299) {
            return LegalSearchSnapshot(false, "eCFR Official Search", query, now, summary = "eCFR HTTP ${resp.statusCode}", errorMessage = "Upstream returned HTTP ${resp.statusCode}")
        }
        val hits = parseEcfrSearchJson(resp.body)
        return LegalSearchSnapshot(
            success = true,
            sourceLabel = "eCFR Official Search",
            query = query,
            checkedAtUtc = now,
            ecfrHits = hits,
            summary = "Loaded ${hits.size} federal CFR section(s) for '$query'.",
        )
    }

    fun parseEcfrSearchJson(rawJson: String): List<EcfrRegulationHit> {
        val arr = runCatching { JSONObject(rawJson).optJSONArray("results") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until minOf(arr.length(), 15)) {
                val o = arr.optJSONObject(i) ?: continue
                val h = o.optJSONObject("headings")
                val hierarchy = o.optJSONObject("hierarchy")
                val titleNum = hierarchy?.optString("title").orEmpty()
                val sec = hierarchy?.optString("section").orEmpty()
                val part = hierarchy?.optString("part").orEmpty()
                val heading = h?.optString("section").orEmpty().ifBlank { h?.optString("part").orEmpty() }
                if (heading.isBlank() && sec.isBlank()) continue
                add(
                    EcfrRegulationHit(
                        titleNumber = titleNum,
                        sectionLabel = "${titleNum} CFR § $sec".trim(),
                        heading = heading,
                        hierarchy = "Title $titleNum · Part $part",
                        url = "https://www.ecfr.gov/current/title-$titleNum/part-$part",
                    ),
                )
            }
        }
    }

    suspend fun searchFederalRegister(transport: UccHttpTransport, query: String): LegalSearchSnapshot {
        val now = nowUtcIso()
        val encoded = java.net.URLEncoder.encode(query.trim().ifBlank { "rule" }, "UTF-8")
        val url = "$FEDREG_SEARCH_URL?per_page=10&conditions[term]=$encoded"
        val resp = runCatching {
            transport.get(url, mapOf("Accept" to "application/json", "User-Agent" to "AnikaLawyerTools/1.0"))
        }.getOrElse { err ->
            return LegalSearchSnapshot(false, "Federal Register Legal API", query, now, summary = "Network error querying Federal Register.", errorMessage = err.message)
        }
        if (resp.statusCode !in 200..299) {
            return LegalSearchSnapshot(false, "Federal Register Legal API", query, now, summary = "Federal Register HTTP ${resp.statusCode}", errorMessage = "Upstream returned HTTP ${resp.statusCode}")
        }
        val hits = parseFederalRegisterJson(resp.body)
        return LegalSearchSnapshot(
            success = true,
            sourceLabel = "Federal Register Legal API",
            query = query,
            checkedAtUtc = now,
            fedRegHits = hits,
            summary = "Loaded ${hits.size} Federal Register document(s) for '$query'.",
        )
    }

    fun parseFederalRegisterJson(rawJson: String): List<FederalRegisterLegalHit> {
        val arr = runCatching { JSONObject(rawJson).optJSONArray("results") }.getOrNull() ?: return emptyList()
        return buildList {
            for (i in 0 until minOf(arr.length(), 15)) {
                val o = arr.optJSONObject(i) ?: continue
                val agenciesArr = o.optJSONArray("agencies")
                val agencyNames = if (agenciesArr != null) {
                    (0 until agenciesArr.length()).mapNotNull { idx ->
                        agenciesArr.optJSONObject(idx)?.optString("name")?.takeIf { it.isNotBlank() }
                    }.joinToString(", ")
                } else {
                    ""
                }
                add(
                    FederalRegisterLegalHit(
                        documentNumber = o.optString("document_number"),
                        title = o.optString("title"),
                        docType = o.optString("type"),
                        agencies = agencyNames.ifBlank { "Federal Agency" },
                        publicationDate = o.optString("publication_date"),
                        htmlUrl = o.optString("html_url").ifBlank { "https://www.federalregister.gov" },
                    ),
                )
            }
        }
    }

    fun computeCourtDeadline(
        matterTitle: String,
        ruleType: LegalRuleDeadlineType,
        triggerDateIso: String,
        addFrcp6dMailDays: Boolean = false,
    ): ComputedLegalDeadline {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val parsed = runCatching { parser.parse(triggerDateIso.trim()) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = parsed }

        val appliedMail = if (addFrcp6dMailDays && ruleType.supportsFrcp6dMailAdd) 3 else 0
        if (ruleType.businessDaysOnly) {
            var remaining = ruleType.countValue
            while (remaining > 0) {
                cal.add(Calendar.DAY_OF_MONTH, 1)
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY) {
                    remaining--
                }
            }
        } else {
            cal.add(Calendar.DAY_OF_MONTH, ruleType.countValue + appliedMail)
        }

        var rolled = false
        while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
            rolled = true
        }

        return ComputedLegalDeadline(
            id = "DL-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US),
            matterTitle = matterTitle.trim().ifBlank { "Untitled Matter" },
            ruleType = ruleType,
            triggerDate = parser.format(parsed),
            dueDate = parser.format(cal.time),
            appliedMailDays = appliedMail,
            rolledWeekendNotice = rolled,
            createdAtUtc = nowUtcIso(),
        )
    }

    fun loadDeadlines(context: Context): List<ComputedLegalDeadline> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DEADLINES_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val rt = runCatching { LegalRuleDeadlineType.valueOf(o.optString("ruleType")) }
                        .getOrDefault(LegalRuleDeadlineType.FRCP_12_ANSWER)
                    add(
                        ComputedLegalDeadline(
                            id = o.optString("id"),
                            matterTitle = o.optString("matterTitle"),
                            ruleType = rt,
                            triggerDate = o.optString("triggerDate"),
                            dueDate = o.optString("dueDate"),
                            appliedMailDays = o.optInt("appliedMailDays"),
                            rolledWeekendNotice = o.optBoolean("rolledWeekendNotice"),
                            createdAtUtc = o.optString("createdAtUtc"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveDeadline(context: Context, deadline: ComputedLegalDeadline): List<ComputedLegalDeadline> {
        val updated = (listOf(deadline) + loadDeadlines(context)).take(60)
        val arr = JSONArray().apply {
            updated.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("matterTitle", d.matterTitle)
                    put("ruleType", d.ruleType.name)
                    put("triggerDate", d.triggerDate)
                    put("dueDate", d.dueDate)
                    put("appliedMailDays", d.appliedMailDays)
                    put("rolledWeekendNotice", d.rolledWeekendNotice)
                    put("createdAtUtc", d.createdAtUtc)
                })
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DEADLINES_JSON, arr.toString())
            .apply()
        return updated
    }

    fun loadConflictMatters(context: Context): List<ConflictMatterEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CONFLICT_MATTERS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val advArr = o.optJSONArray("adverseParties") ?: JSONArray()
                    val advList = (0 until advArr.length()).map { advArr.optString(it) }.filter { it.isNotBlank() }
                    add(
                        ConflictMatterEntry(
                            id = o.optString("id"),
                            matterName = o.optString("matterName"),
                            clientName = o.optString("clientName"),
                            adverseParties = advList,
                            opposingCounsel = o.optString("opposingCounsel"),
                            notes = o.optString("notes"),
                            createdAtUtc = o.optString("createdAtUtc"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addConflictMatter(
        context: Context,
        matterName: String,
        clientName: String,
        adversePartiesRaw: String,
        opposingCounsel: String,
        notes: String = "",
    ): List<ConflictMatterEntry> {
        val entry = ConflictMatterEntry(
            id = "MAT-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US),
            matterName = matterName.trim(),
            clientName = clientName.trim(),
            adverseParties = adversePartiesRaw.split(",", ";").map { it.trim() }.filter { it.isNotBlank() },
            opposingCounsel = opposingCounsel.trim(),
            notes = notes.trim(),
            createdAtUtc = nowUtcIso(),
        )
        val updated = (listOf(entry) + loadConflictMatters(context)).take(100)
        val arr = JSONArray().apply {
            updated.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("matterName", m.matterName)
                    put("clientName", m.clientName)
                    put("adverseParties", JSONArray(m.adverseParties))
                    put("opposingCounsel", m.opposingCounsel)
                    put("notes", m.notes)
                    put("createdAtUtc", m.createdAtUtc)
                })
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONFLICT_MATTERS_JSON, arr.toString())
            .apply()
        return updated
    }

    fun runConflictScreen(queryParty: String, matters: List<ConflictMatterEntry>): ConflictScreeningReport {
        val needle = queryParty.trim().lowercase(Locale.US)
        val now = nowUtcIso()
        val matches = if (needle.isBlank()) {
            emptyList()
        } else {
            matters.filter { m ->
                m.clientName.lowercase(Locale.US).contains(needle) ||
                    m.matterName.lowercase(Locale.US).contains(needle) ||
                    m.opposingCounsel.lowercase(Locale.US).contains(needle) ||
                    m.adverseParties.any { it.lowercase(Locale.US).contains(needle) }
            }.map { "${it.matterName} (Client: ${it.clientName})" }
        }
        val status = if (matches.isEmpty()) "CLEARED_NO_MATCH" else "CONFLICT_ALERT_REVIEW_REQUIRED"
        val reportId = "CNF-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US)
        val digest = sha256Hex("$reportId|$queryParty|$status|${matches.joinToString(",")}|$now")
        return ConflictScreeningReport(
            reportId = reportId,
            queryParty = queryParty.trim(),
            status = status,
            matchedMatters = matches,
            checkedMatterCount = matters.size,
            sha256Digest = digest,
            checkedAtUtc = now,
        )
    }

    fun draftLegalInstrument(
        template: LegalDocumentTemplate,
        captionOrSubject: String,
        recipientOrCourt: String,
        factsAndRelief: String,
        senderSignature: String = "Counsel / Authorized Representative — Anika Incorporated",
    ): DraftedLegalInstrument {
        val now = nowUtcIso()
        val id = "DOC-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US)
        val body = buildString {
            appendLine(template.label.uppercase(Locale.US))
            appendLine("Governing Authority: ${template.citation}")
            appendLine("Instrument ID: $id · Date (UTC): ${now.take(10)}")
            appendLine()
            appendLine("TO / COURT / AGENCY: ${recipientOrCourt.ifBlank { "Designated Recipient / Clerk of Court" }}")
            appendLine("RE / CAPTION: ${captionOrSubject.ifBlank { "Official Legal Notice & Demand" }}")
            appendLine()
            when (template) {
                LegalDocumentTemplate.PRE_SUIT_DEMAND -> appendLine("TAKE NOTICE that formal demand is hereby made under controlling federal and constitutional law. Failure to cure or respond in writing may result in judicial or regulatory enforcement.")
                LegalDocumentTemplate.LITIGATION_HOLD -> appendLine("PRESERVATION NOTICE (FRCP 37(e)): You are hereby directed to immediately suspend routine deletion or alteration of all electronically stored information (ESI), emails, ledgers, contracts, and backups relevant to this matter.")
                LegalDocumentTemplate.JUDICIAL_NOTICE -> appendLine("MOTION FOR JUDICIAL NOTICE (FRE 201(b)(2)): Movant respectfully requests judicial notice of official public government records whose accuracy cannot reasonably be questioned from sources such as USAspending, eCFR, SEC EDGAR, and state Secretary of State filings.")
                LegalDocumentTemplate.FOIA_APPEAL -> appendLine("ADMINISTRATIVE APPEAL & PUBLIC INTEREST FEE WAIVER (5 U.S.C. § 552): Appellant challenges any improper withholding/redaction and requests expedited public-interest disclosure.")
                LegalDocumentTemplate.SUBPOENA_SCHEDULE -> appendLine("SCHEDULE A — DESIGNATED CATEGORIES FOR PRODUCTION (FRCP 45): Produce all unredacted primary ledgers, audit logs, communications, and contract modifications described below.")
            }
            appendLine()
            appendLine("STATEMENT OF FACTS & SPECIFIC DEMAND:")
            appendLine(factsAndRelief.ifBlank { "Specify material dates, statutory citations, and requested relief." })
            appendLine()
            appendLine("Respectfully submitted,")
            appendLine(senderSignature)
        }
        return DraftedLegalInstrument(
            id = id,
            template = template,
            captionOrSubject = captionOrSubject,
            recipientOrCourt = recipientOrCourt,
            bodyText = body,
            sha256Digest = sha256Hex(body),
            createdAtUtc = now,
        )
    }

    fun loadDrafts(context: Context): List<DraftedLegalInstrument> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_DRAFTS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val tmpl = runCatching { LegalDocumentTemplate.valueOf(o.optString("template")) }
                        .getOrDefault(LegalDocumentTemplate.PRE_SUIT_DEMAND)
                    add(
                        DraftedLegalInstrument(
                            id = o.optString("id"),
                            template = tmpl,
                            captionOrSubject = o.optString("captionOrSubject"),
                            recipientOrCourt = o.optString("recipientOrCourt"),
                            bodyText = o.optString("bodyText"),
                            sha256Digest = o.optString("sha256Digest"),
                            createdAtUtc = o.optString("createdAtUtc"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveDraft(context: Context, draft: DraftedLegalInstrument): List<DraftedLegalInstrument> {
        val updated = (listOf(draft) + loadDrafts(context)).take(50)
        val arr = JSONArray().apply {
            updated.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("template", d.template.name)
                    put("captionOrSubject", d.captionOrSubject)
                    put("recipientOrCourt", d.recipientOrCourt)
                    put("bodyText", d.bodyText)
                    put("sha256Digest", d.sha256Digest)
                    put("createdAtUtc", d.createdAtUtc)
                })
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DRAFTS_JSON, arr.toString())
            .apply()
        return updated
    }

    internal fun sha256Hex(input: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    internal fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}
