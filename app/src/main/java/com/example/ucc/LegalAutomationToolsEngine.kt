package com.example.ucc

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

enum class AutomationModuleTool(val label: String, val tag: String) {
    PLAYBOOKS("Playbooks", "law_auto_playbooks"),
    CITATIONS("Citations", "law_auto_citations"),
    CASCADE("Cascade .ics", "law_auto_cascade"),
    PRIVILEGE("Privilege Log", "law_auto_privilege"),
    REDACTOR("FRCP 5.2 Redact", "law_auto_redactor"),
    LEDES("LEDES 1998B", "law_auto_ledes"),
}

enum class PrivilegeBasis(val code: String, val label: String) {
    ATTORNEY_CLIENT("ACP", "Attorney-Client Privilege"),
    WORK_PRODUCT("WP", "Work Product (FRCP 26(b)(3))"),
    FRE_502_CLAWBACK("FRE502", "FRE 502(d) Clawback"),
    FOIA_EX5("FOIA-5", "FOIA Exemption 5 (Deliberative)"),
    FOIA_EX7("FOIA-7", "FOIA Exemption 7 (Law Enf.)"),
}

enum class UtbmsTaskCode(val code: String, val label: String) {
    L110("L110", "Fact Investigation / Dev"),
    L120("L120", "Analysis / Strategy"),
    L210("L210", "Pleadings"),
    L250("L250", "Other Written Motions"),
    L310("L310", "Written Discovery"),
    L320("L320", "Document Production / QC"),
    L330("L330", "Depositions"),
    L410("L410", "Fact Witnesses / Prep"),
    L510("L510", "Appellate Motions & Briefs"),
}

data class ExtractedCitation(
    val rawText: String,
    val type: String,
    val verifiedStatus: String = "PARSED_LOCAL",
    val courtListenerUrl: String? = null,
    val caseName: String? = null,
)

data class CitationAuditReport(
    val reportId: String,
    val citations: List<ExtractedCitation>,
    val liveVerified: Boolean,
    val summary: String,
    val sha256Digest: String,
    val checkedAtUtc: String,
)

data class PrivilegeLogEntry(
    val id: String,
    val batesBegin: String,
    val batesEnd: String,
    val docDate: String,
    val author: String,
    val recipients: String,
    val docType: String,
    val basis: PrivilegeBasis,
    val description: String,
    val deficiencyFlag: String?,
)

data class PiiRedactionHit(
    val type: String,
    val count: Int,
)

data class RedactionResult(
    val redactedText: String,
    val hits: List<PiiRedactionHit>,
    val totalRedactions: Int,
    val originalSha256: String,
    val redactedSha256: String,
    val compliantNotice: String,
)

data class CascadeMilestone(
    val code: String,
    val title: String,
    val citation: String,
    val dueDate: String,
    val rolledWeekend: Boolean,
)

data class LitigationCascadePacket(
    val packetId: String,
    val matterTitle: String,
    val triggerDate: String,
    val milestones: List<CascadeMilestone>,
    val icsCalendarContent: String,
    val sha256Digest: String,
)

data class LedesBillingEntry(
    val id: String,
    val invoiceNumber: String,
    val clientId: String,
    val matterId: String,
    val timekeeperId: String,
    val entryDate: String,
    val taskCode: UtbmsTaskCode,
    val hours: Double,
    val rateUsd: Double,
    val description: String,
) {
    val lineTotalUsd: Double get() = hours * rateUsd
}

data class LegalPlaybookSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val stepLabels: List<String>,
    val governingCitation: String,
)

data class LegalPlaybookExecutionReceipt(
    val receiptId: String,
    val playbookId: String,
    val title: String,
    val matterName: String,
    val summaryText: String,
    val stepOutputs: List<String>,
    val sha256Digest: String,
    val executedAtUtc: String,
)

object LegalAutomationToolsEngine {

    const val COURTLISTENER_CITATION_LOOKUP_URL = "https://www.courtlistener.com/api/rest/v4/citation-lookup/"

    private const val PREFS_NAME = "anika_legal_automation_v1"
    private const val KEY_PRIV_LOG_JSON = "privilege_log_json"
    private const val KEY_LEDES_JSON = "ledes_entries_json"
    private const val KEY_PLAYBOOK_RECEIPTS_JSON = "playbook_receipts_json"

    val playbooks: List<LegalPlaybookSpec> = listOf(
        LegalPlaybookSpec(
            id = "pb_new_suit_intake",
            title = "New Suit Intake & Rule 26 Cascade",
            subtitle = "Runs conflict check, FRCP 12/26/34/56 deadline cascade, .ics export, and ESI hold draft.",
            stepLabels = listOf("Conflict Check", "FRCP Cascade + .ics", "Litigation Hold Draft", "SHA-256 Receipt"),
            governingCitation = "FRCP Rules 6, 12, 26, 33, 34, 37(e), 56",
        ),
        LegalPlaybookSpec(
            id = "pb_foia_wa_pra",
            title = "FOIA & WA PRA Escalation Pack",
            subtitle = "Calculates 5-day WA PRA and 20-day federal FOIA clocks, scrubs PII, drafts appeal letter.",
            stepLabels = listOf("5-Day WA Clock", "20-Day FOIA Clock", "FRCP 5.2 Scrub", "Appeal Packet"),
            governingCitation = "5 U.S.C. § 552 · RCW 42.56.520",
        ),
        LegalPlaybookSpec(
            id = "pb_discovery_priv_qc",
            title = "Discovery & Privilege Log QC",
            subtitle = "Audits FRCP 26(b)(5) privilege descriptions, flags boilerplate waivers, exports CSV manifest.",
            stepLabels = listOf("Bates Continuity", "Boilerplate Audit", "FRE 502 Check", "CSV Hash Export"),
            governingCitation = "FRCP Rule 26(b)(5) · FRE 502(d)",
        ),
        LegalPlaybookSpec(
            id = "pb_citation_brief_qc",
            title = "Brief Citation & Redaction Gate",
            subtitle = "Extracts U.S./F.3d/U.S.C./CFR citations, redacts FRCP 5.2 PII, writes filing readiness report.",
            stepLabels = listOf("Extract Citations", "FRCP 5.2 Redaction", "Anti-Hallucination Log", "Ready Digest"),
            governingCitation = "FRCP Rules 5.2, 11 · FRE 201",
        ),
    )

    private val caseCiteRegex = Regex("""\b\d{1,3}\s+(U\.S\.|S\.\s?Ct\.|L\.\s?Ed\.(?:\s?2d)?|F\.(?:2d|3d|4th)|F\.\s?Supp\.(?:\s?2d|\s?3d)?|P\.(?:2d|3d)|Wn\.(?:\s?2d|\s?App\.)?)\s+\d{1,5}\b""")
    private val uscCiteRegex = Regex("""\b\d{1,2}\s+U\.S\.C\.?\s*§{1,2}\s*[\w\-().]+""")
    private val cfrCiteRegex = Regex("""\b\d{1,2}\s+C\.F\.R\.?\s*§{1,2}\s*[\w\-().]+""")
    private val rcwCiteRegex = Regex("""\bRCW\s+\d{1,3}[A-Z]?\.\d{1,4}(?:\.\d{1,4})?\b""")
    private val ruleCiteRegex = Regex("""\b(?:FRCP|FRE|FRAP|Fed\.\s?R\.\s?(?:Civ\.|Evid\.|App\.)\s?P\.)\s*(?:Rule\s*)?\d{1,2}(?:\([a-zA-Z0-9]+\))*""")

    private val ssnRegex = Regex("""\b\d{3}-\d{2}-\d{4}\b""")
    private val emailRegex = Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
    private val phoneRegex = Regex("""\b(?:\+?1[-.\s]?)?\(?\d{3}\)?[-.\s]\d{3}[-.\s]\d{4}\b""")
    private val einRegex = Regex("""\b\d{2}-\d{7}\b""")
    private val dobRegex = Regex("""\b(0[1-9]|1[0-2])/(0[1-9]|[12]\d|3[01])/(19|20)\d{2}\b""")
    private val accountRegex = Regex("""\b\d{10,17}\b""")

    fun extractCitationsLocal(text: String): List<ExtractedCitation> {
        val seen = LinkedHashSet<String>()
        val results = mutableListOf<ExtractedCitation>()
        fun collect(regex: Regex, type: String) {
            regex.findAll(text).forEach { m ->
                val clean = m.value.trim().replace(Regex("""\s+"""), " ")
                if (seen.add(clean.lowercase(Locale.US))) {
                    results.add(ExtractedCitation(rawText = clean, type = type))
                }
            }
        }
        collect(caseCiteRegex, "CASE_REPORTER")
        collect(uscCiteRegex, "U_S_CODE")
        collect(cfrCiteRegex, "CFR_REGULATION")
        collect(rcwCiteRegex, "WA_RCW")
        collect(ruleCiteRegex, "FEDERAL_RULE")
        return results
    }

    suspend fun verifyCitationsWithCourtListener(
        transport: UccHttpTransport,
        text: String,
    ): CitationAuditReport {
        val now = nowUtcIso()
        val reportId = "CIT-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US)
        val local = extractCitationsLocal(text)
        if (local.isEmpty()) {
            val digest = sha256Hex("$reportId|EMPTY|$now")
            return CitationAuditReport(reportId, emptyList(), false, "No case, statute, or rule citations detected.", digest, now)
        }
        val encoded = "text=" + URLEncoder.encode(text, "UTF-8")
        val resp = runCatching {
            transport.post(
                url = COURTLISTENER_CITATION_LOOKUP_URL,
                body = encoded,
                contentType = "application/x-www-form-urlencoded",
                headers = mapOf("Accept" to "application/json", "User-Agent" to "AnikaLawyerTools/2.0"),
            )
        }.getOrNull()

        if (resp != null && resp.statusCode in 200..299) {
            val merged = parseCitationLookupOverlay(resp.body, local)
            val verifiedCount = merged.count { it.verifiedStatus == "VERIFIED_COURTLISTENER" }
            val summary = "Extracted ${merged.size} citation(s); CourtListener verified $verifiedCount reporter match(es)."
            val digest = sha256Hex("$reportId|$summary|${merged.joinToString(",") { it.rawText + ":" + it.verifiedStatus }}|$now")
            return CitationAuditReport(reportId, merged, true, summary, digest, now)
        }

        val statusNote = if (resp == null) "offline" else "HTTP ${resp.statusCode}"
        val summary = "Extracted ${local.size} citation(s) locally (CourtListener Lookup $statusNote — verify reporter cites before filing)."
        val digest = sha256Hex("$reportId|$summary|${local.joinToString(",") { it.rawText }}|$now")
        return CitationAuditReport(reportId, local, false, summary, digest, now)
    }

    internal fun parseCitationLookupOverlay(rawJson: String, local: List<ExtractedCitation>): List<ExtractedCitation> {
        val arr = runCatching { JSONArray(rawJson) }.getOrNull() ?: return local
        val lookupMap = mutableMapOf<String, Pair<String, String?>>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val citeStr = o.optString("citation").trim().replace(Regex("""\s+"""), " ")
            val status = o.optInt("status", 0)
            if (citeStr.isBlank() || status !in 200..299) continue
            val clusters = o.optJSONArray("clusters")
            val firstCluster = if (clusters != null && clusters.length() > 0) clusters.optJSONObject(0) else null
            val caseName = firstCluster?.optString("case_name")?.ifBlank { firstCluster.optString("caseName") }
            val absUrl = firstCluster?.optString("absolute_url")?.takeIf { it.isNotBlank() }?.let {
                if (it.startsWith("http")) it else "https://www.courtlistener.com$it"
            }
            lookupMap[citeStr.lowercase(Locale.US)] = (caseName.orEmpty().ifBlank { "Verified Cluster" }) to absUrl
        }
        return local.map { item ->
            val match = lookupMap[item.rawText.lowercase(Locale.US)]
            if (match != null) {
                item.copy(
                    verifiedStatus = "VERIFIED_COURTLISTENER",
                    caseName = match.first,
                    courtListenerUrl = match.second,
                )
            } else {
                item
            }
        }
    }

    fun redactPiiFrcp52(input: String): RedactionResult {
        var out = input
        val hits = mutableListOf<PiiRedactionHit>()
        fun apply(label: String, regex: Regex, token: String) {
            val count = regex.findAll(out).count()
            if (count > 0) {
                hits.add(PiiRedactionHit(label, count))
                out = regex.replace(out, token)
            }
        }
        apply("SSN", ssnRegex, "[REDACTED:SSN]")
        apply("EIN", einRegex, "[REDACTED:EIN]")
        apply("DOB", dobRegex, "[REDACTED:DOB]")
        apply("EMAIL", emailRegex, "[REDACTED:EMAIL]")
        apply("PHONE", phoneRegex, "[REDACTED:PHONE]")
        apply("ACCOUNT_NUM", accountRegex, "[REDACTED:ACCT]")

        val total = hits.sumOf { it.count }
        val notice = if (total == 0) {
            "No FRCP 5.2 / PII patterns detected — still inspect manually for minor names and sealed exhibits."
        } else {
            "Redacted $total sensitive item(s) across ${hits.size} category(ies). Verify minor initials and full financial account rules under FRCP 5.2."
        }
        return RedactionResult(
            redactedText = out,
            hits = hits,
            totalRedactions = total,
            originalSha256 = sha256Hex(input),
            redactedSha256 = sha256Hex(out),
            compliantNotice = notice,
        )
    }

    fun generateLitigationCascade(
        matterTitle: String,
        triggerDateIso: String,
        isUsParty: Boolean = false,
    ): LitigationCascadePacket {
        val cleanMatter = matterTitle.trim().ifBlank { "Untitled Federal Action" }
        val answerDays = if (isUsParty) 60 else 21
        val appealDays = if (isUsParty) 60 else 30

        data class Spec(val code: String, val title: String, val citation: String, val offsetDays: Int, val businessDays: Boolean = false)
        val specs = listOf(
            Spec("ANS", if (isUsParty) "U.S. Gov Answer / Rule 12" else "Answer / Rule 12 Motion", if (isUsParty) "FRCP 12(a)(2)" else "FRCP 12(a)(1)(A)", answerDays),
            Spec("R26F", "Rule 26(f) Meet & Confer", "FRCP 26(f)(1)", answerDays + 69),
            Spec("R26A", "Initial Disclosures Due", "FRCP 26(a)(1)(C)", answerDays + 83),
            Spec("RFP", "Written Discovery / RFP Response", "FRCP 33/34(b)(2)", answerDays + 113),
            Spec("PRIV", "Privilege Log QC & Service", "FRCP 26(b)(5)(A)", answerDays + 120),
            Spec("R45", "Non-Party Subpoena Notice Window", "FRCP 45(a)(4)", 10, businessDays = false),
            Spec("WA-PRA", "WA PRA Initial 5-Day Ack", "RCW 42.56.520", 5, businessDays = true),
            Spec("FOIA", "Federal FOIA Determination", "5 U.S.C. § 552(a)(6)(A)", 20, businessDays = true),
            Spec("MSJ", "Post-Discovery Dispositive Window", "FRCP 56(b)", answerDays + 180),
            Spec("APP", "Notice of Appeal (from Trigger Ref)", if (isUsParty) "FRAP 4(a)(1)(B)" else "FRAP 4(a)(1)(A)", appealDays),
        )

        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val baseDate = runCatching { fmt.parse(triggerDateIso.trim()) }.getOrNull() ?: Date()
        val normalizedTrigger = fmt.format(baseDate)

        val milestones = specs.map { sp ->
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { time = baseDate }
            if (sp.businessDays) {
                var rem = sp.offsetDays
                while (rem > 0) {
                    cal.add(Calendar.DAY_OF_MONTH, 1)
                    val dow = cal.get(Calendar.DAY_OF_WEEK)
                    if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY) rem--
                }
            } else {
                cal.add(Calendar.DAY_OF_MONTH, sp.offsetDays)
            }
            var rolled = false
            while (cal.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY || cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                cal.add(Calendar.DAY_OF_MONTH, 1)
                rolled = true
            }
            CascadeMilestone(sp.code, sp.title, sp.citation, fmt.format(cal.time), rolled)
        }.sortedBy { it.dueDate }

        val packetId = "CAS-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US)
        val ics = buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//Anika Inc//Lawyer Automation Suite//EN")
            appendLine("CALSCALE:GREGORIAN")
            milestones.forEach { m ->
                val ymd = m.dueDate.replace("-", "")
                appendLine("BEGIN:VEVENT")
                appendLine("UID:$packetId-${m.code}@anikainc.local")
                appendLine("DTSTART;VALUE=DATE:$ymd")
                appendLine("SUMMARY:${m.code}: $cleanMatter - ${m.title}")
                appendLine("DESCRIPTION:Citation: ${m.citation}${if (m.rolledWeekend) " (Rolled to business day per FRCP 6(a)(1)(C))" else ""}")
                appendLine("END:VEVENT")
            }
            appendLine("END:VCALENDAR")
        }
        val digest = sha256Hex(ics)
        return LitigationCascadePacket(packetId, cleanMatter, normalizedTrigger, milestones, ics, digest)
    }

    fun flagPrivilegeDeficiency(description: String): String? {
        val clean = description.trim()
        val lower = clean.lowercase(Locale.US)
        if (clean.length < 24) return "DEFICIENCY: Description under 24 chars (risks motion to compel under FRCP 26(b)(5))."
        val boilerplate = listOf("privileged communication", "legal advice only", "attorney client", "work product only")
        if (boilerplate.any { lower == it || (lower.contains(it) && clean.length < 40) }) {
            return "DEFICIENCY: Generic boilerplate — state subject matter & why privilege applies."
        }
        return null
    }

    fun nextBatesNumber(existing: List<PrivilegeLogEntry>, prefix: String = "ANIKA"): String {
        val maxNum = existing.mapNotNull { entry ->
            entry.batesEnd.substringAfterLast("-").toIntOrNull()
        }.maxOrNull() ?: 0
        return String.format(Locale.US, "%s-%06d", prefix, maxNum + 1)
    }

    fun loadPrivilegeLog(context: Context): List<PrivilegeLogEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PRIV_LOG_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val basis = runCatching { PrivilegeBasis.valueOf(o.optString("basis")) }
                        .getOrDefault(PrivilegeBasis.ATTORNEY_CLIENT)
                    val desc = o.optString("description")
                    add(
                        PrivilegeLogEntry(
                            id = o.optString("id"),
                            batesBegin = o.optString("batesBegin"),
                            batesEnd = o.optString("batesEnd"),
                            docDate = o.optString("docDate"),
                            author = o.optString("author"),
                            recipients = o.optString("recipients"),
                            docType = o.optString("docType"),
                            basis = basis,
                            description = desc,
                            deficiencyFlag = o.optString("deficiencyFlag").takeIf { it.isNotBlank() } ?: flagPrivilegeDeficiency(desc),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addPrivilegeEntry(
        context: Context,
        docDate: String,
        author: String,
        recipients: String,
        docType: String,
        basis: PrivilegeBasis,
        description: String,
        batesPrefix: String = "ANIKA",
    ): List<PrivilegeLogEntry> {
        val existing = loadPrivilegeLog(context)
        val bates = nextBatesNumber(existing, batesPrefix)
        val entry = PrivilegeLogEntry(
            id = "PRV-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US),
            batesBegin = bates,
            batesEnd = bates,
            docDate = docDate.trim().ifBlank { nowUtcIso().take(10) },
            author = author.trim().ifBlank { "Counsel" },
            recipients = recipients.trim().ifBlank { "Client" },
            docType = docType.trim().ifBlank { "Email / Memo" },
            basis = basis,
            description = description.trim(),
            deficiencyFlag = flagPrivilegeDeficiency(description),
        )
        val updated = (listOf(entry) + existing).take(150)
        val arr = JSONArray().apply {
            updated.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("batesBegin", e.batesBegin)
                    put("batesEnd", e.batesEnd)
                    put("docDate", e.docDate)
                    put("author", e.author)
                    put("recipients", e.recipients)
                    put("docType", e.docType)
                    put("basis", e.basis.name)
                    put("description", e.description)
                    put("deficiencyFlag", e.deficiencyFlag.orEmpty())
                })
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_PRIV_LOG_JSON, arr.toString()).apply()
        return updated
    }

    fun exportPrivilegeLogCsv(entries: List<PrivilegeLogEntry>): Pair<String, String> {
        val csv = buildString {
            appendLine("BATES_BEGIN,BATES_END,DOC_DATE,AUTHOR,RECIPIENTS,DOC_TYPE,BASIS,DESCRIPTION,QC_FLAG")
            entries.forEach { e ->
                fun esc(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
                appendLine(
                    listOf(
                        esc(e.batesBegin), esc(e.batesEnd), esc(e.docDate), esc(e.author),
                        esc(e.recipients), esc(e.docType), esc(e.basis.code),
                        esc(e.description), esc(e.deficiencyFlag ?: "OK"),
                    ).joinToString(","),
                )
            }
        }
        return csv to sha256Hex(csv)
    }

    fun loadLedesEntries(context: Context): List<LedesBillingEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LEDES_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val task = runCatching { UtbmsTaskCode.valueOf(o.optString("taskCode")) }
                        .getOrDefault(UtbmsTaskCode.L120)
                    add(
                        LedesBillingEntry(
                            id = o.optString("id"),
                            invoiceNumber = o.optString("invoiceNumber"),
                            clientId = o.optString("clientId"),
                            matterId = o.optString("matterId"),
                            timekeeperId = o.optString("timekeeperId"),
                            entryDate = o.optString("entryDate"),
                            taskCode = task,
                            hours = o.optDouble("hours", 1.0),
                            rateUsd = o.optDouble("rateUsd", 350.0),
                            description = o.optString("description"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addLedesEntry(
        context: Context,
        clientId: String,
        matterId: String,
        timekeeperId: String,
        taskCode: UtbmsTaskCode,
        hours: Double,
        rateUsd: Double,
        description: String,
    ): List<LedesBillingEntry> {
        val entry = LedesBillingEntry(
            id = "LED-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US),
            invoiceNumber = "INV-" + nowUtcIso().take(7).replace("-", ""),
            clientId = clientId.trim().ifBlank { "ANIKA-001" },
            matterId = matterId.trim().ifBlank { "MATTER-01" },
            timekeeperId = timekeeperId.trim().ifBlank { "TK-01" },
            entryDate = nowUtcIso().take(10).replace("-", ""),
            taskCode = taskCode,
            hours = hours.coerceAtLeast(0.1),
            rateUsd = rateUsd.coerceAtLeast(0.0),
            description = description.trim().ifBlank { taskCode.label },
        )
        val updated = (listOf(entry) + loadLedesEntries(context)).take(120)
        val arr = JSONArray().apply {
            updated.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("invoiceNumber", e.invoiceNumber)
                    put("clientId", e.clientId)
                    put("matterId", e.matterId)
                    put("timekeeperId", e.timekeeperId)
                    put("entryDate", e.entryDate)
                    put("taskCode", e.taskCode.name)
                    put("hours", e.hours)
                    put("rateUsd", e.rateUsd)
                    put("description", e.description)
                })
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_LEDES_JSON, arr.toString()).apply()
        return updated
    }

    fun exportLedes1998B(entries: List<LedesBillingEntry>): Pair<String, String> {
        val total = entries.sumOf { it.lineTotalUsd }
        val payload = buildString {
            appendLine("LEDES1998B[]")
            appendLine("INVOICE_DATE|INVOICE_NUMBER|CLIENT_ID|LAW_FIRM_MATTER_ID|INVOICE_TOTAL|LINE_ITEM_NUMBER|EXP/FEE/INV_ADJ_TYPE|LINE_ITEM_NUMBER_OF_UNITS|LINE_ITEM_TOTAL|LINE_ITEM_DATE|LINE_ITEM_TASK_CODE|LINE_ITEM_UNIT_COST|TIMEKEEPER_ID|LINE_ITEM_DESCRIPTION[]")
            entries.forEachIndexed { idx, e ->
                val cleanDesc = e.description.replace("|", "/").replace("\n", " ")
                appendLine(
                    listOf(
                        e.entryDate, e.invoiceNumber, e.clientId, e.matterId,
                        String.format(Locale.US, "%.2f", total),
                        (idx + 1).toString(), "F",
                        String.format(Locale.US, "%.2f", e.hours),
                        String.format(Locale.US, "%.2f", e.lineTotalUsd),
                        e.entryDate, e.taskCode.code,
                        String.format(Locale.US, "%.2f", e.rateUsd),
                        e.timekeeperId, "$cleanDesc[]",
                    ).joinToString("|"),
                )
            }
        }
        return payload to sha256Hex(payload)
    }

    fun executePlaybook(
        context: Context,
        playbook: LegalPlaybookSpec,
        matterName: String,
        inputText: String,
        triggerDateIso: String = nowUtcIso().take(10),
    ): LegalPlaybookExecutionReceipt {
        val now = nowUtcIso()
        val cleanMatter = matterName.trim().ifBlank { "Anika Legal Matter" }
        val steps = mutableListOf<String>()
        when (playbook.id) {
            "pb_new_suit_intake" -> {
                val matters = LawyerToolsAndConnectionsEngine.loadConflictMatters(context)
                val conflict = LawyerToolsAndConnectionsEngine.runConflictScreen(cleanMatter, matters)
                steps.add("1. Conflict Screen: ${conflict.status} (${conflict.checkedMatterCount} matters)")
                val cascade = generateLitigationCascade(cleanMatter, triggerDateIso)
                steps.add("2. Cascade Generated: ${cascade.milestones.size} milestones + .ics (${cascade.sha256Digest.take(12)}…)")
                val hold = LawyerToolsAndConnectionsEngine.draftLegalInstrument(
                    LegalDocumentTemplate.LITIGATION_HOLD,
                    "Litigation Hold — $cleanMatter",
                    "Records Custodian",
                    inputText.ifBlank { "Preserve all ESI, ledgers, contracts, and communications." },
                )
                LawyerToolsAndConnectionsEngine.saveDraft(context, hold)
                steps.add("3. ESI Hold Saved: ${hold.id} (SHA-256 ${hold.sha256Digest.take(12)}…)")
                steps.add("4. Playbook Sealed at $now")
            }
            "pb_foia_wa_pra" -> {
                val wa = LawyerToolsAndConnectionsEngine.computeCourtDeadline(cleanMatter, LegalRuleDeadlineType.WA_PRA_RESPONSE, triggerDateIso)
                val foia = LawyerToolsAndConnectionsEngine.computeCourtDeadline(cleanMatter, LegalRuleDeadlineType.FOIA_RESPONSE, triggerDateIso)
                LawyerToolsAndConnectionsEngine.saveDeadline(context, wa)
                LawyerToolsAndConnectionsEngine.saveDeadline(context, foia)
                steps.add("1. WA PRA 5-Day Due: ${wa.dueDate} (${wa.ruleType.citation})")
                steps.add("2. Federal FOIA 20-Day Due: ${foia.dueDate} (${foia.ruleType.citation})")
                val red = redactPiiFrcp52(inputText)
                steps.add("3. FRCP 5.2 Scrub: ${red.totalRedactions} redaction(s)")
                val appeal = LawyerToolsAndConnectionsEngine.draftLegalInstrument(
                    LegalDocumentTemplate.FOIA_APPEAL,
                    "FOIA / PRA Appeal — $cleanMatter",
                    "Agency FOIA Public Liaison / Public Records Officer",
                    red.redactedText.ifBlank { "Appeal of improper withholding or missed statutory clock." },
                )
                LawyerToolsAndConnectionsEngine.saveDraft(context, appeal)
                steps.add("4. Appeal Draft Saved: ${appeal.id}")
            }
            "pb_discovery_priv_qc" -> {
                val entries = loadPrivilegeLog(context)
                val flagged = entries.count { it.deficiencyFlag != null }
                val (_, csvHash) = exportPrivilegeLogCsv(entries)
                steps.add("1. Bates Entries Indexed: ${entries.size} total")
                steps.add("2. Boilerplate / Deficiency Flags: $flagged item(s)")
                steps.add("3. FRE 502(d) Basis Check: ${entries.count { it.basis == PrivilegeBasis.FRE_502_CLAWBACK }} clawback entries")
                steps.add("4. CSV Export Digest: ${csvHash.take(16)}…")
            }
            else -> {
                val cites = extractCitationsLocal(inputText)
                val red = redactPiiFrcp52(inputText)
                steps.add("1. Citations Extracted: ${cites.size} (${cites.joinToString(", ") { it.rawText }.ifBlank { "none" }})")
                steps.add("2. FRCP 5.2 PII Redacted: ${red.totalRedactions} item(s)")
                steps.add("3. Anti-Hallucination Gate: verify reporter cites via CourtListener Lookup v4")
                steps.add("4. Filing Readiness Hash: ${red.redactedSha256.take(16)}…")
            }
        }
        val summary = "${playbook.title} completed (${steps.size} steps) for '$cleanMatter'."
        val receiptId = "PLB-" + UUID.randomUUID().toString().take(8).uppercase(Locale.US)
        val digest = sha256Hex("$receiptId|${playbook.id}|$cleanMatter|${steps.joinToString("|")}|$now")
        val receipt = LegalPlaybookExecutionReceipt(receiptId, playbook.id, playbook.title, cleanMatter, summary, steps, digest, now)
        persistPlaybookReceipt(context, receipt)
        return receipt
    }

    fun loadPlaybookReceipts(context: Context): List<LegalPlaybookExecutionReceipt> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PLAYBOOK_RECEIPTS_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val sArr = o.optJSONArray("stepOutputs") ?: JSONArray()
                    add(
                        LegalPlaybookExecutionReceipt(
                            receiptId = o.optString("receiptId"),
                            playbookId = o.optString("playbookId"),
                            title = o.optString("title"),
                            matterName = o.optString("matterName"),
                            summaryText = o.optString("summaryText"),
                            stepOutputs = (0 until sArr.length()).map { sArr.optString(it) },
                            sha256Digest = o.optString("sha256Digest"),
                            executedAtUtc = o.optString("executedAtUtc"),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistPlaybookReceipt(context: Context, receipt: LegalPlaybookExecutionReceipt) {
        val updated = (listOf(receipt) + loadPlaybookReceipts(context)).take(40)
        val arr = JSONArray().apply {
            updated.forEach { r ->
                put(JSONObject().apply {
                    put("receiptId", r.receiptId)
                    put("playbookId", r.playbookId)
                    put("title", r.title)
                    put("matterName", r.matterName)
                    put("summaryText", r.summaryText)
                    put("stepOutputs", JSONArray(r.stepOutputs))
                    put("sha256Digest", r.sha256Digest)
                    put("executedAtUtc", r.executedAtUtc)
                })
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_PLAYBOOK_RECEIPTS_JSON, arr.toString()).apply()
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
