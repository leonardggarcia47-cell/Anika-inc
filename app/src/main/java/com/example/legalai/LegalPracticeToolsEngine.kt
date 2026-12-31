package com.example.legalai

import android.content.Context
import com.example.bridge.sha256Hex
import com.example.permissionsbridge.AnikaPermissionsOccPlayContractsEngine
import com.example.permissionsbridge.ChainVerificationSummary
import com.example.wallet.GoogleWeeklySettlementEngine
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

private const val PRACTICE_PREFS = "anika_legal_practice_tools_v1"
private const val KEY_EVIDENCE = "evidence_custody_chain_json"
private const val KEY_TIMELINE = "case_chronology_json"
private const val KEY_TIME_LOG = "legal_time_log_json"

const val EVIDENCE_GENESIS_HASH = "0000000000000000000000000000000000000000000000000000000000000000"

enum class ConflictSeverity(val label: String) {
    CLEAR("Clear — No Existing Match"),
    POTENTIAL_CONFLICT("Potential Overlap — Review Manually"),
    DIRECT_MATCH("Direct Match Found — Rule 1.7/1.9 Check"),
}

data class ConflictMatchItem(
    val sourceModule: String,
    val recordId: String,
    val matchedField: String,
    val matchedText: String,
    val isExactMatch: Boolean,
)

data class ConflictCheckResult(
    val queriedParty: String,
    val severity: ConflictSeverity,
    val matches: List<ConflictMatchItem>,
    val totalRecordsScanned: Int,
    val guidance: String,
    val checkedAtUtc: String,
)

enum class EvidenceMediaType(val label: String) {
    ELECTRONIC_FILE("Electronic File / PDF"),
    PHOTO_VIDEO("Photo / Video"),
    AUDIO_RECORDING("Audio Recording"),
    PHYSICAL_ITEM("Physical Item / Record"),
    PUBLIC_RECORD("Certified Public Record"),
}

data class EvidenceCustodyRecord(
    val evidenceId: String,
    val itemLabel: String,
    val caseNumber: String,
    val mediaType: EvidenceMediaType,
    val custodian: String,
    val collectedLocation: String,
    val fileSha256: String,
    val sealNumber: String,
    val custodyNotes: String,
    val recordedAtUtc: String,
    val prevHash: String,
    val chainSha256: String,
)

data class ChronologyEventEntry(
    val eventId: String,
    val eventDateIso: String,
    val actorOrWitness: String,
    val summary: String,
    val exhibitRef: String,
    val createdAtUtc: String,
)

enum class LegalTimeCategory(val label: String) {
    LEGAL_RESEARCH("Legal Research"),
    DRAFTING_FILING("Drafting / Filing"),
    AI_VERIFICATION("AI Output Review (Op. 512)"),
    CLIENT_CONFER("Client / Witness Conference"),
    COURT_APPEARANCE("Court Hearing / Appearance"),
    DISCOVERY_REVIEW("Discovery / Evidence Review"),
}

data class LegalTimeLogEntry(
    val entryId: String,
    val matterId: String,
    val category: LegalTimeCategory,
    val description: String,
    val minutes: Int,
    val hourlyRateUsd: Double,
    val isProBono: Boolean,
    val recordedAtUtc: String,
)

data class LegalTimeSummary(
    val totalMinutes: Int,
    val totalHours: Double,
    val billableUsd: Double,
    val proBonoMinutes: Int,
    val aiVerificationCount: Int,
    val entryCount: Int,
)

data class StatuteWindowRef(
    val claimArea: String,
    val windowLabel: String,
    val authority: String,
    val note: String,
)

object LegalPracticeToolsEngine {

    const val NOTICE =
        "Everyday legal-practice tools: conflict screening (ABA Rules 1.7/1.9), FRE 902(14) evidence hash & chain of custody, " +
            "chronology timeline, federal limitation reference, and ABA Rule 1.5 / Op. 512 time log. Informational tools only — not legal advice."

    private val CORP_SUFFIXES = setOf("inc", "incorporated", "llc", "llp", "corp", "corporation", "co", "company", "ltd", "pc", "pllc")

    val statuteReferenceList: List<StatuteWindowRef> = listOf(
        StatuteWindowRef("42 U.S.C. § 1983 (Civil Rights)", "State PI SOL (often 2–3 yrs)", "Wilson v. Garcia, 471 U.S. 261", "Borrows forum state's personal-injury statute of limitations."),
        StatuteWindowRef("FTCA Federal Tort Claim", "2 yrs admin claim / 6 mos suit", "28 U.S.C. § 2401(b)", "Written SF-95 notice to agency required before suing."),
        StatuteWindowRef("Copyright Infringement", "3 years from accrual", "17 U.S.C. § 507(b)", "Separate-accrual rule applies to ongoing infringements."),
        StatuteWindowRef("Patent Damages Lookback", "6 years prior to complaint", "35 U.S.C. § 286", "Statutory cap on backward damages recovery."),
        StatuteWindowRef("Title VII / ADA Employment", "180 or 300 days (EEOC)", "42 U.S.C. § 2000e-5(e)", "90 days to sue after receiving Right-to-Sue letter."),
        StatuteWindowRef("AEDPA Federal Habeas", "1 year from final judgment", "28 U.S.C. § 2244(d)", "Verify statutory & equitable tolling immediately."),
        StatuteWindowRef("FOIA Agency Determination", "20 business days", "5 U.S.C. § 552(a)(6)(A)(i)", "Excludes weekends and federal holidays."),
        StatuteWindowRef("Federal Notice of Appeal", "30d civil / 60d US / 14d crim", "Fed. R. App. P. 4(a)–(b)", "Strict jurisdictional deadlines — verify exact entry date."),
    )

    private fun nowIso(): String = GoogleWeeklySettlementEngine.currentUtcTimestampIso()

    private fun normalizeEntity(raw: String): String =
        raw.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it !in CORP_SUFFIXES }
            .joinToString(" ")

    private fun tokensOf(raw: String): Set<String> =
        normalizeEntity(raw).split(" ").filter { it.length >= 3 }.toSet()

    /**
     * Screens a prospective party or entity name against all stored court filings,
     * attorney briefs, writing permissions, and payout contracts (ABA Rules 1.7 / 1.9 / 1.10).
     */
    fun runConflictCheck(context: Context, partyQuery: String): ConflictCheckResult {
        val cleanQuery = partyQuery.trim()
        val normQuery = normalizeEntity(cleanQuery)
        val qTokens = tokensOf(cleanQuery)
        val matches = mutableListOf<ConflictMatchItem>()
        var scanned = 0

        fun checkField(module: String, id: String, field: String, value: String) {
            if (value.isBlank() || normQuery.isBlank()) return
            scanned++
            val normVal = normalizeEntity(value)
            if (normVal.isBlank()) return
            val exact = normVal == normQuery || normVal.contains(normQuery) || normQuery.contains(normVal)
            val overlap = qTokens.isNotEmpty() && tokensOf(value).intersect(qTokens).isNotEmpty()
            if (exact || overlap) {
                matches.add(ConflictMatchItem(module, id, field, value, isExactMatch = exact))
            }
        }

        LawyerFilingAndCaseLawAiEngine.loadFilingPackets(context).forEach { p ->
            checkField("Court Filings", p.packetId, "Plaintiff/Movant", p.plaintiffOrMovant)
            checkField("Court Filings", p.packetId, "Defendant/Respondent", p.defendantOrRespondent)
        }
        LawyerFilingAndCaseLawAiEngine.loadAttorneyBriefs(context).forEach { b ->
            checkField("Attorney Briefs", b.briefId, "Opposing Party", b.opposingParty)
            checkField("Attorney Briefs", b.briefId, "Matter Title", b.matterTitle)
        }
        AnikaPermissionsOccPlayContractsEngine.loadWritingPermissions(context).forEach { perm ->
            checkField("Writing Permissions", perm.permissionId, "Grantor", perm.grantorName)
            checkField("Writing Permissions", perm.permissionId, "Grantee", perm.granteeName)
        }
        AnikaPermissionsOccPlayContractsEngine.loadPaymentContracts(context).forEach { c ->
            c.payouts.forEach { pay ->
                checkField("Payout Contracts", c.contractId, "Payee", pay.partyName)
            }
        }
        loadChronology(context).forEach { ev ->
            checkField("Case Chronology", ev.eventId, "Actor/Witness", ev.actorOrWitness)
        }

        val severity = when {
            matches.any { it.isExactMatch } -> ConflictSeverity.DIRECT_MATCH
            matches.isNotEmpty() -> ConflictSeverity.POTENTIAL_CONFLICT
            else -> ConflictSeverity.CLEAR
        }
        val guidance = when (severity) {
            ConflictSeverity.DIRECT_MATCH -> "Direct match detected across stored records. Review ABA Model Rules 1.7/1.9 and obtain informed written waiver or decline representation."
            ConflictSeverity.POTENTIAL_CONFLICT -> "Partial name overlap detected. Verify corporate affiliates, DBAs, and former client relationships before proceeding."
            ConflictSeverity.CLEAR -> "No matches found in local app records. Confirm against external firm-wide conflict databases before engagement."
        }
        return ConflictCheckResult(cleanQuery, severity, matches, scanned, guidance, nowIso())
    }

    // --- 2. FRE 902(14) EVIDENCE & CHAIN OF CUSTODY ---

    fun sha256OfBytes(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun computeEvidenceChainHash(
        evidenceId: String,
        itemLabel: String,
        mediaType: EvidenceMediaType,
        custodian: String,
        fileSha256: String,
        recordedAtUtc: String,
        prevHash: String,
    ): String = sha256Hex("$evidenceId|$itemLabel|${mediaType.name}|$custodian|$fileSha256|$recordedAtUtc|$prevHash")

    fun addEvidenceRecord(
        context: Context,
        itemLabel: String,
        caseNumber: String,
        mediaType: EvidenceMediaType,
        custodian: String,
        collectedLocation: String,
        fileSha256: String,
        sealNumber: String,
        custodyNotes: String,
    ): Pair<EvidenceCustodyRecord, List<EvidenceCustodyRecord>> {
        val existing = loadEvidenceRecords(context)
        val prevHash = existing.lastOrNull()?.chainSha256 ?: EVIDENCE_GENESIS_HASH
        val id = "EVD-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}"
        val cleanLabel = itemLabel.trim().ifBlank { "Untitled Evidence Item" }
        val cleanCustodian = custodian.trim().ifBlank { "Unassigned Custodian" }
        val cleanFileHash = fileSha256.trim().lowercase(Locale.US).ifBlank { sha256Hex("$id|$cleanLabel|$caseNumber") }
        val ts = nowIso()
        val chainHash = computeEvidenceChainHash(id, cleanLabel, mediaType, cleanCustodian, cleanFileHash, ts, prevHash)

        val record = EvidenceCustodyRecord(
            evidenceId = id,
            itemLabel = cleanLabel,
            caseNumber = caseNumber.trim().ifBlank { "UNASSIGNED" },
            mediaType = mediaType,
            custodian = cleanCustodian,
            collectedLocation = collectedLocation.trim().ifBlank { "Not specified" },
            fileSha256 = cleanFileHash,
            sealNumber = sealNumber.trim().ifBlank { "N/A" },
            custodyNotes = custodyNotes.trim(),
            recordedAtUtc = ts,
            prevHash = prevHash,
            chainSha256 = chainHash,
        )
        val updated = existing + record
        val arr = JSONArray()
        updated.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("evidenceId", e.evidenceId)
                    put("itemLabel", e.itemLabel)
                    put("caseNumber", e.caseNumber)
                    put("mediaType", e.mediaType.name)
                    put("custodian", e.custodian)
                    put("collectedLocation", e.collectedLocation)
                    put("fileSha256", e.fileSha256)
                    put("sealNumber", e.sealNumber)
                    put("custodyNotes", e.custodyNotes)
                    put("recordedAtUtc", e.recordedAtUtc)
                    put("prevHash", e.prevHash)
                    put("chainSha256", e.chainSha256)
                },
            )
        }
        context.getSharedPreferences(PRACTICE_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_EVIDENCE, arr.toString()).apply()
        return record to updated
    }

    fun loadEvidenceRecords(context: Context): List<EvidenceCustodyRecord> {
        val raw = context.getSharedPreferences(PRACTICE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_EVIDENCE, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val mt = runCatching { EvidenceMediaType.valueOf(o.getString("mediaType")) }
                    .getOrDefault(EvidenceMediaType.ELECTRONIC_FILE)
                EvidenceCustodyRecord(
                    evidenceId = o.getString("evidenceId"),
                    itemLabel = o.optString("itemLabel", ""),
                    caseNumber = o.optString("caseNumber", ""),
                    mediaType = mt,
                    custodian = o.optString("custodian", ""),
                    collectedLocation = o.optString("collectedLocation", ""),
                    fileSha256 = o.optString("fileSha256", ""),
                    sealNumber = o.optString("sealNumber", ""),
                    custodyNotes = o.optString("custodyNotes", ""),
                    recordedAtUtc = o.optString("recordedAtUtc", ""),
                    prevHash = o.optString("prevHash", EVIDENCE_GENESIS_HASH),
                    chainSha256 = o.optString("chainSha256", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun verifyEvidenceChain(context: Context): ChainVerificationSummary {
        val records = loadEvidenceRecords(context)
        if (records.isEmpty()) {
            return ChainVerificationSummary(0, true, null, EVIDENCE_GENESIS_HASH, "No evidence logs yet — genesis state intact.")
        }
        var expectedPrev = EVIDENCE_GENESIS_HASH
        for (i in records.indices) {
            val r = records[i]
            if (r.prevHash != expectedPrev) {
                return ChainVerificationSummary(records.size, false, i, r.chainSha256, "Evidence chain break at index $i.")
            }
            val computed = computeEvidenceChainHash(
                r.evidenceId, r.itemLabel, r.mediaType, r.custodian, r.fileSha256, r.recordedAtUtc, r.prevHash,
            )
            if (computed != r.chainSha256) {
                return ChainVerificationSummary(records.size, false, i, r.chainSha256, "Evidence SHA-256 mismatch at index $i.")
            }
            expectedPrev = r.chainSha256
        }
        return ChainVerificationSummary(
            totalRecords = records.size,
            isIntact = true,
            brokenAtIndex = null,
            headHash = records.last().chainSha256,
            message = "Verified ${records.size} evidence custody record(s) — chain intact.",
        )
    }

    fun formatEvidenceLogDocument(records: List<EvidenceCustodyRecord>, caseFilter: String = ""): String = buildString {
        appendLine("EVIDENCE & CHAIN OF CUSTODY LOG (FRE 901 / 902(14) DRAFT)")
        if (caseFilter.isNotBlank()) appendLine("Case / Matter: $caseFilter")
        appendLine("Generated UTC: ${nowIso()}")
        appendLine("------------------------------------------------------------")
        if (records.isEmpty()) {
            appendLine("No evidence items logged.")
        } else {
            records.forEachIndexed { idx, e ->
                appendLine("${idx + 1}. [${e.evidenceId}] ${e.itemLabel} (${e.mediaType.label})")
                appendLine("   Case: ${e.caseNumber} | Custodian: ${e.custodian} | Seal: ${e.sealNumber}")
                appendLine("   Location: ${e.collectedLocation} | Logged: ${e.recordedAtUtc}")
                appendLine("   File SHA-256: ${e.fileSha256}")
                appendLine("   Chain SHA-256: ${e.chainSha256}")
                if (e.custodyNotes.isNotBlank()) appendLine("   Notes: ${e.custodyNotes}")
            }
        }
    }

    // --- 3. WITNESS & FACT CHRONOLOGY TIMELINE ---

    fun addChronologyEvent(
        context: Context,
        eventDateIso: String,
        actorOrWitness: String,
        summary: String,
        exhibitRef: String,
    ): List<ChronologyEventEntry> {
        val existing = loadChronology(context)
        val entry = ChronologyEventEntry(
            eventId = "CHR-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
            eventDateIso = eventDateIso.trim().ifBlank { nowIso().take(10) },
            actorOrWitness = actorOrWitness.trim().ifBlank { "Party / Witness" },
            summary = summary.trim().ifBlank { "[Describe factual event]" },
            exhibitRef = exhibitRef.trim(),
            createdAtUtc = nowIso(),
        )
        val sorted = (existing + entry).sortedBy { it.eventDateIso }
        val arr = JSONArray()
        sorted.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("eventId", e.eventId)
                    put("eventDateIso", e.eventDateIso)
                    put("actorOrWitness", e.actorOrWitness)
                    put("summary", e.summary)
                    put("exhibitRef", e.exhibitRef)
                    put("createdAtUtc", e.createdAtUtc)
                },
            )
        }
        context.getSharedPreferences(PRACTICE_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_TIMELINE, arr.toString()).apply()
        return sorted
    }

    fun loadChronology(context: Context): List<ChronologyEventEntry> {
        val raw = context.getSharedPreferences(PRACTICE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_TIMELINE, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                ChronologyEventEntry(
                    eventId = o.getString("eventId"),
                    eventDateIso = o.optString("eventDateIso", ""),
                    actorOrWitness = o.optString("actorOrWitness", ""),
                    summary = o.optString("summary", ""),
                    exhibitRef = o.optString("exhibitRef", ""),
                    createdAtUtc = o.optString("createdAtUtc", ""),
                )
            }.sortedBy { it.eventDateIso }
        }.getOrDefault(emptyList())
    }

    fun formatChronologyText(events: List<ChronologyEventEntry>): String = buildString {
        appendLine("CASE FACT & WITNESS CHRONOLOGY")
        appendLine("------------------------------------------------------------")
        events.forEachIndexed { idx, e ->
            val ref = if (e.exhibitRef.isNotBlank()) " [Ref: ${e.exhibitRef}]" else ""
            appendLine("${idx + 1}. ${e.eventDateIso} — ${e.actorOrWitness}: ${e.summary}$ref")
        }
    }

    // --- 4. ABA RULE 1.5 / OP. 512 TIME & FEE LOG ---

    fun addTimeEntry(
        context: Context,
        matterId: String,
        category: LegalTimeCategory,
        description: String,
        minutes: Int,
        hourlyRateUsd: Double,
        isProBono: Boolean,
    ): List<LegalTimeLogEntry> {
        val existing = loadTimeEntries(context)
        val entry = LegalTimeLogEntry(
            entryId = "TIM-${UUID.randomUUID().toString().take(8).uppercase(Locale.US)}",
            matterId = matterId.trim().ifBlank { "GENERAL" },
            category = category,
            description = description.trim().ifBlank { category.label },
            minutes = minutes.coerceIn(1, 2400),
            hourlyRateUsd = hourlyRateUsd.coerceAtLeast(0.0),
            isProBono = isProBono,
            recordedAtUtc = nowIso(),
        )
        val updated = listOf(entry) + existing
        val arr = JSONArray()
        updated.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("entryId", t.entryId)
                    put("matterId", t.matterId)
                    put("category", t.category.name)
                    put("description", t.description)
                    put("minutes", t.minutes)
                    put("hourlyRateUsd", t.hourlyRateUsd)
                    put("isProBono", t.isProBono)
                    put("recordedAtUtc", t.recordedAtUtc)
                },
            )
        }
        context.getSharedPreferences(PRACTICE_PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_TIME_LOG, arr.toString()).apply()
        return updated
    }

    fun loadTimeEntries(context: Context): List<LegalTimeLogEntry> {
        val raw = context.getSharedPreferences(PRACTICE_PREFS, Context.MODE_PRIVATE)
            .getString(KEY_TIME_LOG, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val cat = runCatching { LegalTimeCategory.valueOf(o.getString("category")) }
                    .getOrDefault(LegalTimeCategory.LEGAL_RESEARCH)
                LegalTimeLogEntry(
                    entryId = o.getString("entryId"),
                    matterId = o.optString("matterId", ""),
                    category = cat,
                    description = o.optString("description", ""),
                    minutes = o.optInt("minutes", 0),
                    hourlyRateUsd = o.optDouble("hourlyRateUsd", 0.0),
                    isProBono = o.optBoolean("isProBono", false),
                    recordedAtUtc = o.optString("recordedAtUtc", ""),
                )
            }
        }.getOrDefault(emptyList())
    }

    fun summarizeTimeLog(entries: List<LegalTimeLogEntry>): LegalTimeSummary {
        val totalMin = entries.sumOf { it.minutes }
        val proBonoMin = entries.filter { it.isProBono }.sumOf { it.minutes }
        val billable = entries.filter { !it.isProBono }.sumOf { (it.minutes / 60.0) * it.hourlyRateUsd }
        val aiCount = entries.count { it.category == LegalTimeCategory.AI_VERIFICATION }
        return LegalTimeSummary(
            totalMinutes = totalMin,
            totalHours = totalMin / 60.0,
            billableUsd = billable,
            proBonoMinutes = proBonoMin,
            aiVerificationCount = aiCount,
            entryCount = entries.size,
        )
    }

    fun formatTimeStatement(entries: List<LegalTimeLogEntry>): String {
        val s = summarizeTimeLog(entries)
        return buildString {
            appendLine("LEGAL TASK & FEE STATEMENT (ABA RULE 1.5 / OP. 512 DRAFT)")
            appendLine("Generated UTC: ${nowIso()}")
            appendLine(String.format(Locale.US, "Total Hours: %.2f | Billable Total: $%,.2f | Pro Bono: %.2f hrs", s.totalHours, s.billableUsd, s.proBonoMinutes / 60.0))
            appendLine("------------------------------------------------------------")
            entries.forEach { t ->
                val hrs = t.minutes / 60.0
                val amt = if (t.isProBono) "PRO BONO" else String.format(Locale.US, "$%,.2f", hrs * t.hourlyRateUsd)
                appendLine("• [${t.matterId}] ${t.category.label} (${t.minutes}m / $amt) — ${t.description}")
            }
            appendLine()
            append("NOTICE: Per ABA Formal Op. 512, AI-assisted entries reflect actual attorney review/verification time only.")
        }
    }
}
