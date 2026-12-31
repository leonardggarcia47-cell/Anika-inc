package com.example.legalai

import android.content.Context
import android.util.Log
import com.example.bridge.sha256Hex
import com.example.permissionsbridge.AiWritePermissionsEngine
import com.example.permissionsbridge.AiWriteScope
import com.example.wallet.GoogleWeeklySettlementEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

private const val SKILLS_TAG = "CourtFilingSkills"
private const val REVIEW_PRIMARY_TIMEOUT_MS = 25_000L
private const val REVIEW_FALLBACK_TIMEOUT_MS = 35_000L

enum class DeadlineRulePreset(
    val label: String,
    val baseDays: Int,
    val isBusinessDays: Boolean,
    val citation: String,
    val note: String,
) {
    CIVIL_ANSWER("Civil Answer (21 Days)", 21, false, "FRCP Rule 12(a)(1)(A)(i)", "Standard defendant answer deadline after service of summons/complaint."),
    MOTION_RESPONSE_TEMPLATE("Motion Response (14 Days)", 14, false, "Local Civil Rules Template", "Verify specific district court local rule (commonly 14 or 21 days)."),
    RULE_59E_ALTER("Rule 59(e) Alter/Amend (28 Days)", 28, false, "FRCP Rule 59(e)", "Non-extendable deadline to move to alter or amend civil judgment."),
    CIVIL_APPEAL("Civil Notice of Appeal (30 Days)", 30, false, "Fed. R. App. P. 4(a)(1)(A)", "30 days after entry of judgment/order appealed in civil cases."),
    CIVIL_APPEAL_US_PARTY("Civil Appeal — U.S. Party (60 Days)", 60, false, "Fed. R. App. P. 4(a)(1)(B)", "60 days when the United States, agency, or officer is a party."),
    CRIMINAL_APPEAL("Criminal Notice of Appeal (14 Days)", 14, false, "Fed. R. App. P. 4(b)(1)(A)", "14 days after entry of judgment or filing of government notice."),
    CRIMINAL_RULE_29_33("Post-Trial Motions Rule 29/33 (14 Days)", 14, false, "Fed. R. Crim. P. 29(c) / 33(b)", "14 days after guilty verdict for acquittal or new-trial motion."),
    FOIA_RESPONSE("FOIA Agency Response (20 Bus. Days)", 20, true, "5 U.S.C. § 552(a)(6)(A)(i)", "Federal agency statutory response window excluding weekends & holidays."),
    HABEAS_AEDPA("AEDPA Habeas Petition (365 Days)", 365, false, "28 U.S.C. § 2244(d)", "1-year baseline; statutory tolling may apply — verify immediately with counsel."),
}

data class DeadlineCalculationResult(
    val preset: DeadlineRulePreset,
    val triggerDateIso: String,
    val rawTargetDateIso: String,
    val finalDueDateIso: String,
    val finalDueEpochMs: Long,
    val rolledForwardDays: Int,
    val rolledReason: String,
    val explanation: String,
)

enum class PiiSeverity(val label: String) {
    CLEAN("Clean — No Patterns Found"),
    WARNING("Review Recommended"),
    HIGH_RISK("High Risk — Redact Before Filing/AI"),
}

data class PiiFinding(
    val category: String,
    val matchCount: Int,
    val ruleCitation: String,
    val sampleMasked: String,
    val guidance: String,
)

data class PiiScanReport(
    val severity: PiiSeverity,
    val totalFindings: Int,
    val findings: List<PiiFinding>,
    val redactedText: String,
)

enum class CitationVerificationStatus(val label: String) {
    VERIFIED_BUILTIN("Verified in Built-In Library"),
    FORMAT_VALID_STATUTE_RULE("Statute / Rule Format Valid"),
    UNVERIFIED_EXTERNAL("Verify Externally (Cornell / CourtListener)"),
}

data class ExtractedCitationResult(
    val citationText: String,
    val status: CitationVerificationStatus,
    val matchedLabel: String,
)

data class ExhibitItem(
    val letter: String,
    val title: String,
    val sourceRef: String,
    val sha256Checksum: String,
)

data class StructuredFilingReview(
    val readinessScore: Int,
    val summaryAssessment: String,
    val missingElements: List<String>,
    val citationAlerts: List<String>,
    val redactionWarnings: List<String>,
    val suggestedEdits: List<String>,
    val recommendedNextSkill: String,
    val modelUsed: String,
    val grantIdUsed: String,
    val piiRedactedBeforeAi: Boolean,
    val generatedAtUtc: String,
)

object CourtFilingSkillsEngine {

    // API 24-safe regexes
    private val SSN_DASH_REGEX = Regex("\\b(\\d{3})-(\\d{2})-(\\d{4})\\b")
    private val EIN_REGEX = Regex("\\b\\d{2}-\\d{7}\\b")
    private val DOB_KEYWORD_REGEX = Regex("(?i)(dob|birth\\s*date|born)[:\\s]+(\\d{1,2})/(\\d{1,2})/(\\d{4})")
    private val ISO_DATE_DOB_REGEX = Regex("(?i)(dob|birth\\s*date|born)[:\\s]+(\\d{4})-(\\d{2})-(\\d{2})")
    private val EMAIL_REGEX = Regex("\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b")
    private val PHONE_REGEX = Regex("\\b(?:\\+?1[-.\\s]?)?\\(?\\d{3}\\)?[-.\\s]\\d{3}[-.\\s]\\d{4}\\b")
    private val ACCOUNT_REGEX = Regex("\\b\\d{13,19}\\b")

    private val US_CASE_CITE_REGEX = Regex("\\b\\d{1,3}\\s+U\\.S\\.\\s+\\d{1,4}\\b")
    private val FED_CASE_CITE_REGEX = Regex("\\b\\d{1,4}\\s+F\\.(?:2d|3d|4th|Supp\\.\\s*(?:2d|3d))\\s+\\d{1,5}\\b")
    private val USC_REGEX = Regex("\\b\\d{1,2}\\s+U\\.S\\.C\\.\\s+§§?\\s*[\\dA-Za-z().\\-]+")
    private val CFR_REGEX = Regex("\\b\\d{1,2}\\s+C\\.F\\.R\\.\\s+§§?\\s*[\\dA-Za-z().\\-]+")
    private val RULE_REGEX = Regex("\\b(?:FRCP|Fed\\.\\s*R\\.\\s*(?:Civ|Crim|App|Evid)\\.\\s*P\\.)\\s*(?:Rule\\s*)?\\d+[A-Za-z0-9().]*")

    private val reviewSchema = Schema.obj(
        properties = mapOf(
            "readinessScore" to Schema.integer(description = "0 to 100 readiness score for attorney review"),
            "summaryAssessment" to Schema.string(description = "Short neutral summary of draft completeness"),
            "missingElements" to Schema.array(items = Schema.string(), description = "Missing procedural or factual elements"),
            "citationAlerts" to Schema.array(items = Schema.string(), description = "Citations requiring attorney verification"),
            "redactionWarnings" to Schema.array(items = Schema.string(), description = "FRCP 5.2 privacy risks noticed"),
            "suggestedEdits" to Schema.array(items = Schema.string(), description = "Specific non-hallucinated drafting improvements"),
            "recommendedNextSkill" to Schema.string(description = "Next procedural tool/step to run"),
        ),
    )

    private fun reviewConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reviewSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryReviewModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = reviewConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackReviewModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = reviewConfig(ThinkingLevel.MINIMAL),
        )
    }

    private fun utcDateFormat(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }

    private fun newUtcCal(year: Int, monthZeroBased: Int, day: Int): GregorianCalendar =
        GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, monthZeroBased, day, 12, 0, 0)
        }

    private fun observedDateKey(year: Int, monthZeroBased: Int, day: Int): String {
        val cal = newUtcCal(year, monthZeroBased, day)
        when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> cal.add(Calendar.DAY_OF_MONTH, -1)
            Calendar.SUNDAY -> cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return utcDateFormat().format(cal.time)
    }

    private fun nthWeekdayOfMonthKey(year: Int, monthZeroBased: Int, dayOfWeek: Int, nth: Int): String {
        val cal = newUtcCal(year, monthZeroBased, 1)
        var count = 0
        while (true) {
            if (cal.get(Calendar.DAY_OF_WEEK) == dayOfWeek) {
                count++
                if (count == nth) return utcDateFormat().format(cal.time)
            }
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
    }

    private fun lastWeekdayOfMonthKey(year: Int, monthZeroBased: Int, dayOfWeek: Int): String {
        val cal = newUtcCal(year, monthZeroBased, 1)
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        while (cal.get(Calendar.DAY_OF_WEEK) != dayOfWeek) {
            cal.add(Calendar.DAY_OF_MONTH, -1)
        }
        return utcDateFormat().format(cal.time)
    }

    /**
     * Generates the 11 official U.S. federal legal holidays (FRCP 6(a)(6)) for any year,
     * applying observed Friday/Monday shifts under 5 U.S.C. § 6103.
     */
    fun federalHolidaysForYear(year: Int): Map<String, String> = mapOf(
        observedDateKey(year, Calendar.JANUARY, 1) to "New Year's Day",
        nthWeekdayOfMonthKey(year, Calendar.JANUARY, Calendar.MONDAY, 3) to "Martin Luther King Jr. Day",
        nthWeekdayOfMonthKey(year, Calendar.FEBRUARY, Calendar.MONDAY, 3) to "Washington's Birthday",
        lastWeekdayOfMonthKey(year, Calendar.MAY, Calendar.MONDAY) to "Memorial Day",
        observedDateKey(year, Calendar.JUNE, 19) to "Juneteenth",
        observedDateKey(year, Calendar.JULY, 4) to "Independence Day",
        nthWeekdayOfMonthKey(year, Calendar.SEPTEMBER, Calendar.MONDAY, 1) to "Labor Day",
        nthWeekdayOfMonthKey(year, Calendar.OCTOBER, Calendar.MONDAY, 2) to "Columbus Day",
        observedDateKey(year, Calendar.NOVEMBER, 11) to "Veterans Day",
        nthWeekdayOfMonthKey(year, Calendar.NOVEMBER, Calendar.THURSDAY, 4) to "Thanksgiving Day",
        observedDateKey(year, Calendar.DECEMBER, 25) to "Christmas Day",
    )

    fun computeFederalDeadline(
        triggerDateIso: String,
        preset: DeadlineRulePreset,
    ): Result<DeadlineCalculationResult> {
        val fmt = utcDateFormat()
        val parsed = runCatching { fmt.parse(triggerDateIso.trim()) }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("Use YYYY-MM-DD format (e.g., 2026-05-04)."))

        val holidayCache = mutableMapOf<Int, Map<String, String>>()
        fun holidayName(cal: Calendar): String? {
            val yr = cal.get(Calendar.YEAR)
            val map = holidayCache.getOrPut(yr) {
                federalHolidaysForYear(yr) + federalHolidaysForYear(yr + 1)
            }
            return map[fmt.format(cal.time)]
        }

        val startCal = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            time = parsed
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val cleanTrigger = fmt.format(startCal.time)

        val workCal = startCal.clone() as GregorianCalendar
        if (preset.isBusinessDays) {
            var counted = 0
            while (counted < preset.baseDays) {
                workCal.add(Calendar.DAY_OF_MONTH, 1)
                val dow = workCal.get(Calendar.DAY_OF_WEEK)
                if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY && holidayName(workCal) == null) {
                    counted++
                }
            }
        } else {
            workCal.add(Calendar.DAY_OF_MONTH, preset.baseDays)
        }

        val rawIso = fmt.format(workCal.time)
        var rolled = 0
        val reasons = mutableListOf<String>()
        while (true) {
            val dow = workCal.get(Calendar.DAY_OF_WEEK)
            val hol = holidayName(workCal)
            if (dow == Calendar.SATURDAY) {
                reasons.add("Saturday")
                workCal.add(Calendar.DAY_OF_MONTH, 1)
                rolled++
            } else if (dow == Calendar.SUNDAY) {
                reasons.add("Sunday")
                workCal.add(Calendar.DAY_OF_MONTH, 1)
                rolled++
            } else if (hol != null) {
                reasons.add("Federal Holiday ($hol)")
                workCal.add(Calendar.DAY_OF_MONTH, 1)
                rolled++
            } else {
                break
            }
        }

        val finalIso = fmt.format(workCal.time)
        val rolledReason = if (rolled == 0) {
            "Falls on a regular court business day."
        } else {
            "Extended +$rolled day(s) under FRCP Rule 6(a)(1)(C) due to ${reasons.distinct().joinToString(", ")}."
        }
        val explanation = buildString {
            append("${preset.citation}: Excluding trigger date $cleanTrigger, ")
            if (preset.isBusinessDays) {
                append("counting ${preset.baseDays} federal business days yields $finalIso.")
            } else {
                append("counting ${preset.baseDays} calendar days reaches $rawIso. $rolledReason")
            }
        }

        return Result.success(
            DeadlineCalculationResult(
                preset = preset,
                triggerDateIso = cleanTrigger,
                rawTargetDateIso = rawIso,
                finalDueDateIso = finalIso,
                finalDueEpochMs = workCal.timeInMillis,
                rolledForwardDays = rolled,
                rolledReason = rolledReason,
                explanation = explanation,
            ),
        )
    }

    fun scanAndRedactPii(inputText: String): PiiScanReport {
        val findings = mutableListOf<PiiFinding>()
        var redacted = inputText

        val ssnMatches = SSN_DASH_REGEX.findAll(inputText).toList()
        if (ssnMatches.isNotEmpty()) {
            val last4 = ssnMatches.first().groupValues[3]
            findings.add(
                PiiFinding(
                    category = "Social Security Number (SSN)",
                    matchCount = ssnMatches.size,
                    ruleCitation = "FRCP Rule 5.2(a)(1)",
                    sampleMasked = "XXX-XX-$last4",
                    guidance = "Show only the last four digits in public filings.",
                ),
            )
            redacted = SSN_DASH_REGEX.replace(redacted) { "XXX-XX-${it.groupValues[3]}" }
        }

        val einMatches = EIN_REGEX.findAll(inputText).toList()
        if (einMatches.isNotEmpty()) {
            val last4 = einMatches.first().value.takeLast(4)
            findings.add(
                PiiFinding(
                    category = "Taxpayer ID / EIN",
                    matchCount = einMatches.size,
                    ruleCitation = "FRCP Rule 5.2(a)(1)",
                    sampleMasked = "XX-XXX$last4",
                    guidance = "Redact taxpayer identification numbers to last four digits.",
                ),
            )
            redacted = EIN_REGEX.replace(redacted) { "XX-XXX${it.value.takeLast(4)}" }
        }

        val dobSlashMatches = DOB_KEYWORD_REGEX.findAll(inputText).toList()
        val dobIsoMatches = ISO_DATE_DOB_REGEX.findAll(inputText).toList()
        val dobCount = dobSlashMatches.size + dobIsoMatches.size
        if (dobCount > 0) {
            findings.add(
                PiiFinding(
                    category = "Full Date of Birth",
                    matchCount = dobCount,
                    ruleCitation = "FRCP Rule 5.2(a)(2)",
                    sampleMasked = "[YEAR ONLY]",
                    guidance = "Include only the year of birth, never month/day.",
                ),
            )
            redacted = DOB_KEYWORD_REGEX.replace(redacted) { "${it.groupValues[1]}: ${it.groupValues[4]}" }
            redacted = ISO_DATE_DOB_REGEX.replace(redacted) { "${it.groupValues[1]}: ${it.groupValues[2]}" }
        }

        val acctMatches = ACCOUNT_REGEX.findAll(inputText).toList()
        if (acctMatches.isNotEmpty()) {
            findings.add(
                PiiFinding(
                    category = "Financial Account / Card Number",
                    matchCount = acctMatches.size,
                    ruleCitation = "FRCP Rule 5.2(a)(4)",
                    sampleMasked = "****${acctMatches.first().value.takeLast(4)}",
                    guidance = "Use only the last four digits of financial accounts.",
                ),
            )
            redacted = ACCOUNT_REGEX.replace(redacted) { "****${it.value.takeLast(4)}" }
        }

        val emailMatches = EMAIL_REGEX.findAll(inputText).toList()
        if (emailMatches.isNotEmpty()) {
            findings.add(
                PiiFinding(
                    category = "Email Address",
                    matchCount = emailMatches.size,
                    ruleCitation = "Model Rule 1.6 Data Minimization",
                    sampleMasked = "[REDACTED-EMAIL]",
                    guidance = "Optional redaction for client confidentiality before AI queries.",
                ),
            )
            redacted = EMAIL_REGEX.replace(redacted, "[REDACTED-EMAIL]")
        }

        val phoneMatches = PHONE_REGEX.findAll(inputText).toList()
        if (phoneMatches.isNotEmpty()) {
            findings.add(
                PiiFinding(
                    category = "Phone Number",
                    matchCount = phoneMatches.size,
                    ruleCitation = "Model Rule 1.6 / Local Rules",
                    sampleMasked = "[REDACTED-PHONE]",
                    guidance = "Remove personal phone numbers from public drafts unless required.",
                ),
            )
            redacted = PHONE_REGEX.replace(redacted, "[REDACTED-PHONE]")
        }

        val hasHigh = findings.any {
            it.category.startsWith("Social") || it.category.startsWith("Taxpayer") ||
                it.category.startsWith("Full Date") || it.category.startsWith("Financial")
        }
        val severity = when {
            hasHigh -> PiiSeverity.HIGH_RISK
            findings.isNotEmpty() -> PiiSeverity.WARNING
            else -> PiiSeverity.CLEAN
        }
        return PiiScanReport(
            severity = severity,
            totalFindings = findings.sumOf { it.matchCount },
            findings = findings,
            redactedText = redacted,
        )
    }

    fun verifyCitationsInText(text: String): List<ExtractedCitationResult> {
        val results = mutableListOf<ExtractedCitationResult>()
        val seen = mutableSetOf<String>()

        fun addUnique(cite: String, status: CitationVerificationStatus, match: String) {
            val key = cite.trim().replace(Regex("\\s+"), " ")
            if (seen.add(key)) results.add(ExtractedCitationResult(key, status, match))
        }

        US_CASE_CITE_REGEX.findAll(text).forEach { m ->
            val cite = m.value.trim().replace(Regex("\\s+"), " ")
            val matchedCase = LawyerFilingAndCaseLawAiEngine.landmarkCases.find {
                it.citation.replace(Regex("\\s+"), " ").equals(cite, ignoreCase = true)
            }
            if (matchedCase != null) {
                addUnique(cite, CitationVerificationStatus.VERIFIED_BUILTIN, "${matchedCase.caseName} (${matchedCase.year})")
            } else {
                addUnique(cite, CitationVerificationStatus.UNVERIFIED_EXTERNAL, "Not in built-in 20-case index — verify on SCOTUS / CourtListener.")
            }
        }

        FED_CASE_CITE_REGEX.findAll(text).forEach { m ->
            addUnique(m.value, CitationVerificationStatus.UNVERIFIED_EXTERNAL, "Federal reporter cite — verify holding & pinpoint on CourtListener.")
        }

        USC_REGEX.findAll(text).forEach { m ->
            addUnique(m.value, CitationVerificationStatus.FORMAT_VALID_STATUTE_RULE, "U.S. Code citation format valid — verify current text on Cornell LII.")
        }

        CFR_REGEX.findAll(text).forEach { m ->
            addUnique(m.value, CitationVerificationStatus.FORMAT_VALID_STATUTE_RULE, "C.F.R. citation format valid — verify current text on eCFR.")
        }

        RULE_REGEX.findAll(text).forEach { m ->
            addUnique(m.value, CitationVerificationStatus.FORMAT_VALID_STATUTE_RULE, "Federal procedural rule format valid.")
        }

        return results
    }

    fun buildExhibitIndexAndService(
        caseNumber: String,
        courtName: String,
        filerName: String,
        opposingParty: String,
        exhibitTitles: List<String>,
        serviceMethod: String = "CM/ECF Electronic Filing System",
    ): Pair<List<ExhibitItem>, String> {
        val ts = GoogleWeeklySettlementEngine.currentUtcTimestampIso()
        val items = exhibitTitles
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapIndexed { idx, title ->
                val letter = ('A' + (idx % 26)).toString()
                ExhibitItem(
                    letter = letter,
                    title = title,
                    sourceRef = "EXH-$letter-${caseNumber.ifBlank { "DRAFT" }.take(12)}",
                    sha256Checksum = sha256Hex("$caseNumber|$letter|$title|$ts"),
                )
            }
        val doc = buildString {
            appendLine("EXHIBIT INDEX & CERTIFICATE OF SERVICE (DRAFT)")
            appendLine("Court: ${courtName.ifBlank { "[Court Name]" }} | Case No.: ${caseNumber.ifBlank { "UNASSIGNED" }}")
            appendLine("Generated UTC: $ts")
            appendLine("------------------------------------------------------------")
            if (items.isEmpty()) {
                appendLine("No exhibits listed yet.")
            } else {
                items.forEach { e ->
                    appendLine("Exhibit ${e.letter}: ${e.title}")
                    appendLine("   Ref: ${e.sourceRef} | Integrity SHA-256: ${e.sha256Checksum.take(24)}…")
                }
            }
            appendLine()
            appendLine("CERTIFICATE OF SERVICE (FRCP Rule 5(d))")
            appendLine("I certify that on ${ts.take(10)}, a true and correct copy of the foregoing document")
            appendLine("and indexed exhibits was served via $serviceMethod upon:")
            appendLine("  ${opposingParty.ifBlank { "[Opposing Counsel / Party Name & Address]" }}")
            appendLine()
            appendLine("Signed: /s/ ${filerName.ifBlank { "[Authorized Attorney Name]" }}")
            append("NOTICE: Verify local rule exhibit-labeling and electronic service requirements prior to filing.")
        }
        return items to doc
    }

    private fun isTransientReviewError(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val m = e.message.orEmpty().lowercase(Locale.US)
            if ("app check" in m || Regex("\\b(?:400|401|403)\\b").containsMatchIn(m)) return false
            return Regex("\\b(?:429|503|504)\\b").containsMatchIn(m) ||
                listOf("unavailable", "overloaded", "high demand", "quota", "rate limit", "resource exhausted").any { it in m }
        }
        return false
    }

    suspend fun runStructuredFilingReview(
        context: Context,
        draftTitle: String,
        draftText: String,
    ): Result<StructuredFilingReview> {
        if (draftText.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter or select filing draft text to review."))
        }
        val gate = AiWritePermissionsEngine.checkAiWriteGate(context, AiWriteScope.STRUCTURED_FILING_REVIEW)
        if (!gate.allowed || gate.activeGrant == null) {
            return Result.failure(SecurityException(gate.reason))
        }

        val piiReport = scanAndRedactPii(draftText)
        val payloadText = if (gate.requiresRedaction) piiReport.redactedText else draftText
        val citeAudit = verifyCitationsInText(payloadText)

        val prompt = buildString {
            appendLine("You are a U.S. litigation filing readiness checker. Provide informational QA only — NOT legal advice.")
            appendLine("Evaluate this draft filing outline for procedural completeness, missing FRCP/local-rule items, Rule 5.2 privacy risks, and citation verification needs.")
            appendLine("Do NOT invent fake citations.")
            appendLine("Draft Title: $draftTitle")
            appendLine("Local Citation Check Summary: ${citeAudit.joinToString("; ") { "${it.citationText} [${it.status.label}]" }.ifBlank { "No formal citations detected." }}")
            appendLine("Local PII Redaction Summary: ${piiReport.severity.label} (${piiReport.totalFindings} pattern(s) masked before transmission).")
            appendLine("DRAFT TEXT:")
            append(payloadText.take(6000))
        }

        suspend fun streamJson(model: GenerativeModel, timeoutMs: Long): String = withTimeout(timeoutMs) {
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        var usedModel = "gemini-4-hydrogen"
        val rawJson = try {
            streamJson(primaryReviewModel, REVIEW_PRIMARY_TIMEOUT_MS)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(SKILLS_TAG, "Primary structured review timed out; falling back", e)
            usedModel = "gemini-3.5-flash-lite"
            try {
                streamJson(fallbackReviewModel, REVIEW_FALLBACK_TIMEOUT_MS)
            } catch (fe: TimeoutCancellationException) {
                return Result.failure(IllegalStateException("Filing review timed out. Please try again."))
            } catch (fe: CancellationException) {
                throw fe
            } catch (fe: Exception) {
                return Result.failure(fe)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientReviewError(e)) {
                Log.e(SKILLS_TAG, "Structured review failed", e)
                return Result.failure(e)
            }
            Log.w(SKILLS_TAG, "Primary review hit transient error; falling back", e)
            usedModel = "gemini-3.5-flash-lite"
            try {
                streamJson(fallbackReviewModel, REVIEW_FALLBACK_TIMEOUT_MS)
            } catch (fe: CancellationException) {
                throw fe
            } catch (fe: Exception) {
                return Result.failure(fe)
            }
        }

        if (rawJson.isBlank()) {
            return Result.failure(IllegalStateException("Model returned empty structured review."))
        }

        return runCatching {
            val o = JSONObject(rawJson)
            fun jsonStrings(key: String): List<String> {
                val arr = o.optJSONArray(key) ?: return emptyList()
                return (0 until arr.length()).mapNotNull { arr.optString(it, null)?.takeIf { s -> s.isNotBlank() } }
            }
            val result = StructuredFilingReview(
                readinessScore = o.optInt("readinessScore", 50).coerceIn(0, 100),
                summaryAssessment = o.optString("summaryAssessment", ""),
                missingElements = jsonStrings("missingElements"),
                citationAlerts = jsonStrings("citationAlerts"),
                redactionWarnings = jsonStrings("redactionWarnings"),
                suggestedEdits = jsonStrings("suggestedEdits"),
                recommendedNextSkill = o.optString("recommendedNextSkill", "Verify citations & review with licensed counsel."),
                modelUsed = usedModel,
                grantIdUsed = gate.activeGrant.grantId,
                piiRedactedBeforeAi = gate.requiresRedaction,
                generatedAtUtc = GoogleWeeklySettlementEngine.currentUtcTimestampIso(),
            )
            AiWritePermissionsEngine.recordAiExecutionEvent(
                context = context,
                grantId = gate.activeGrant.grantId,
                scope = AiWriteScope.STRUCTURED_FILING_REVIEW,
                actionLabel = "Structured Review: ${draftTitle.take(40)}",
                redactionApplied = gate.requiresRedaction,
                modelUsed = usedModel,
                payloadSummary = "$draftTitle|${payloadText.take(200)}",
            )
            result
        }
    }
}
