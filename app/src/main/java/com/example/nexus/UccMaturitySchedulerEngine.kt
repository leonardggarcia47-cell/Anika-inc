package com.example.nexus

import android.content.Intent
import android.provider.CalendarContract
import com.example.data.model.BusinessContractEntity
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil

enum class UccMaturityUrgency(val label: String) {
    OVERDUE("OVERDUE"),
    DUE_TODAY("DUE TODAY"),
    DUE_SOON("DUE SOON"),
    UPCOMING("SCHEDULED"),
    ARCHIVED("CLOSED"),
}

data class UccMaturityScheduleItem(
    val contractId: String,
    val instrumentKind: UccArticle3InstrumentType,
    val title: String,
    val counterpartyName: String,
    val valueUsd: Double,
    val maturityDateIso: String,
    val maturityEpochMs: Long,
    val daysRemaining: Long,
    val leadDaysBeforeNotice: Int,
    val isRecurringMonthly: Boolean,
    val recurrenceMonthsCount: Int,
    val urgency: UccMaturityUrgency,
    val lifecycleStage: String,
    val isCalendarSynced: Boolean = false,
)

data class UccCalendarEventSpec(
    val title: String,
    val description: String,
    val location: String,
    val beginTimeMs: Long,
    val endTimeMs: Long,
    val rrule: String?,
    val icsContent: String,
)

object UccMaturitySchedulerEngine {

    private const val ONE_DAY_MS = 86_400_000L

    fun computeDefaultMaturityIso(
        instrumentType: UccArticle3InstrumentType,
        noteTemplate: UccPromissoryNoteTemplate,
        billSubtype: UccBillSubtype,
        termMonthsText: String,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            timeInMillis = nowEpochMs
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (instrumentType) {
            UccArticle3InstrumentType.PROMISSORY_NOTE -> {
                val parsedMonths = termMonthsText.trim().toIntOrNull() ?: noteTemplate.defaultTermMonths
                if (parsedMonths > 0) {
                    cal.add(Calendar.MONTH, parsedMonths)
                } else {
                    cal.add(Calendar.DAY_OF_YEAR, 30)
                }
            }
            UccArticle3InstrumentType.BILL_OF_EXCHANGE -> {
                val daysOut = when (billSubtype) {
                    UccBillSubtype.SIGHT_DRAFT -> 3
                    UccBillSubtype.BANK_CHECK_DRAFT -> 7
                    UccBillSubtype.TIME_DRAFT_ACCEPTANCE -> 30
                }
                cal.add(Calendar.DAY_OF_YEAR, daysOut)
            }
            UccArticle3InstrumentType.FEDERAL_RESERVE_NOTE -> {
                // Legal tender settles immediately on presentment
            }
        }
        return formatIsoDate(cal.timeInMillis)
    }

    fun formatIsoDate(epochMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(epochMs))
    }

    fun parseIsoDateToEpochMs(isoDate: String): Long? {
        val trimmed = isoDate.trim().take(10)
        if (!trimmed.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) return null
        return runCatching {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val parsed = fmt.parse(trimmed) ?: return null
            // Anchor to 09:00 UTC (business morning)
            parsed.time + (9L * 3_600_000L)
        }.getOrNull()
    }

    fun extractMaturityScheduleItems(
        contracts: List<BusinessContractEntity>,
        syncedContractIds: Set<String> = emptySet(),
        nowEpochMs: Long = System.currentTimeMillis(),
    ): List<UccMaturityScheduleItem> {
        val todayStartMs = startOfUtcDayMs(nowEpochMs)
        return contracts.mapNotNull { c ->
            val instrumentKind = when {
                c.contractType.contains("Promissory Note", ignoreCase = true) ->
                    UccArticle3InstrumentType.PROMISSORY_NOTE
                c.contractType.contains("Bill of Exchange", ignoreCase = true) ->
                    UccArticle3InstrumentType.BILL_OF_EXCHANGE
                else -> null
            } ?: return@mapNotNull null

            val tokens = parseObligationKeyValues(c.obligationsCsv)
            val rawDate = tokens["MaturityDate"]?.take(10)
                ?: c.expirationDateUtc.take(10)
            val maturityEpochMs = parseIsoDateToEpochMs(rawDate)
                ?: parseIsoDateToEpochMs(c.expirationDateUtc.take(10))
                ?: (todayStartMs + 30L * ONE_DAY_MS + 9L * 3_600_000L)
            val resolvedIso = formatIsoDate(maturityEpochMs)

            val maturityDayMs = startOfUtcDayMs(maturityEpochMs)
            val daysRemaining = ((maturityDayMs - todayStartMs).toDouble() / ONE_DAY_MS.toDouble())
                .let { ceil(it).toLong() }

            val leadDays = tokens["LeadDays"]?.toIntOrNull()?.coerceIn(1, 90) ?: 7
            val termMonths = tokens["TermMonths"]?.toIntOrNull()?.coerceIn(0, 360) ?: 0
            val isArchived = c.lifecycleStage.equals("ARCHIVE", ignoreCase = true)

            val urgency = when {
                isArchived -> UccMaturityUrgency.ARCHIVED
                daysRemaining < 0L -> UccMaturityUrgency.OVERDUE
                daysRemaining == 0L -> UccMaturityUrgency.DUE_TODAY
                daysRemaining <= leadDays.toLong() -> UccMaturityUrgency.DUE_SOON
                else -> UccMaturityUrgency.UPCOMING
            }

            UccMaturityScheduleItem(
                contractId = c.contractId,
                instrumentKind = instrumentKind,
                title = c.title,
                counterpartyName = c.counterpartyName,
                valueUsd = c.valueUsd,
                maturityDateIso = resolvedIso,
                maturityEpochMs = maturityEpochMs,
                daysRemaining = daysRemaining,
                leadDaysBeforeNotice = leadDays,
                isRecurringMonthly = instrumentKind == UccArticle3InstrumentType.PROMISSORY_NOTE && termMonths > 1,
                recurrenceMonthsCount = termMonths,
                urgency = urgency,
                lifecycleStage = c.lifecycleStage,
                isCalendarSynced = syncedContractIds.contains(c.contractId),
            )
        }.sortedBy { it.maturityEpochMs }
    }

    fun filterDueAlertItems(
        items: List<UccMaturityScheduleItem>,
        minimumWindowDays: Int = 0,
    ): List<UccMaturityScheduleItem> = items.filter { item ->
        if (item.urgency == UccMaturityUrgency.ARCHIVED) return@filter false
        val effectiveLead = item.leadDaysBeforeNotice.coerceAtLeast(minimumWindowDays).toLong()
        item.daysRemaining <= effectiveLead
    }

    fun buildCalendarEventSpec(item: UccMaturityScheduleItem): UccCalendarEventSpec {
        val currencyFmt = NumberFormat.getCurrencyInstance(Locale.US)
        val formattedValue = currencyFmt.format(item.valueUsd)
        val eventTitle = "UCC Art. 3 Maturity: ${item.instrumentKind.shortTitle} ($formattedValue) — ${item.counterpartyName}"
        val rrule = if (item.isRecurringMonthly && item.recurrenceMonthsCount > 1) {
            "FREQ=MONTHLY;COUNT=${item.recurrenceMonthsCount}"
        } else {
            null
        }
        val description = buildString {
            appendLine("Instrument: ${item.title}")
            appendLine("Classification: ${item.instrumentKind.statutoryTitle}")
            appendLine("Citations: ${item.instrumentKind.primaryCitations}")
            appendLine("Counterparty / Payee: ${item.counterpartyName}")
            appendLine("Principal Sum: $formattedValue")
            appendLine("Maturity Date (UTC): ${item.maturityDateIso}")
            appendLine("Lifecycle Stage: ${item.lifecycleStage}")
            appendLine("Reminder Lead Window: ${item.leadDaysBeforeNotice} days prior")
            if (rrule != null) {
                appendLine("Installment Recurrence: $rrule")
            }
        }.trim()

        val beginMs = item.maturityEpochMs
        val endMs = beginMs + 3_600_000L // 1-hour business settlement block
        val ics = buildIcsContent(
            uid = "ucc3-${item.contractId}@anika.inc",
            title = eventTitle,
            description = description,
            location = "Base Mainnet 8453 / ANIKA INC Legal Treasury",
            beginMs = beginMs,
            endMs = endMs,
            rrule = rrule,
            alarmLeadDays = item.leadDaysBeforeNotice,
        )
        return UccCalendarEventSpec(
            title = eventTitle,
            description = description,
            location = "Base Mainnet 8453 / ANIKA INC Legal Treasury",
            beginTimeMs = beginMs,
            endTimeMs = endMs,
            rrule = rrule,
            icsContent = ics,
        )
    }

    fun buildCalendarEventSpecFromDraft(
        input: UccArticle3DraftInput,
        evaluation: UccArticle3Evaluation,
        maturityDateIso: String,
        leadDays: Int,
        nowEpochMs: Long = System.currentTimeMillis(),
    ): UccCalendarEventSpec {
        val cleanIso = maturityDateIso.trim().ifBlank {
            computeDefaultMaturityIso(
                instrumentType = input.instrumentType,
                noteTemplate = input.noteTemplate,
                billSubtype = input.billSubtype,
                termMonthsText = input.termMonths,
                nowEpochMs = nowEpochMs,
            )
        }
        val epochMs = parseIsoDateToEpochMs(cleanIso)
            ?: (startOfUtcDayMs(nowEpochMs) + 30L * ONE_DAY_MS + 9L * 3_600_000L)
        val termMonths = input.termMonths.trim().toIntOrNull() ?: input.noteTemplate.defaultTermMonths
        val syntheticItem = UccMaturityScheduleItem(
            contractId = "draft_${epochMs}",
            instrumentKind = input.instrumentType,
            title = evaluation.formalSummaryTitle,
            counterpartyName = input.payeeName.ifBlank { "Bearer / Designated Holder" },
            valueUsd = evaluation.principalUsd,
            maturityDateIso = formatIsoDate(epochMs),
            maturityEpochMs = epochMs,
            daysRemaining = ((startOfUtcDayMs(epochMs) - startOfUtcDayMs(nowEpochMs)) / ONE_DAY_MS),
            leadDaysBeforeNotice = leadDays.coerceIn(1, 90),
            isRecurringMonthly = input.instrumentType == UccArticle3InstrumentType.PROMISSORY_NOTE && termMonths > 1,
            recurrenceMonthsCount = termMonths,
            urgency = UccMaturityUrgency.UPCOMING,
            lifecycleStage = "DRAFT",
        )
        return buildCalendarEventSpec(syntheticItem)
    }

    /**
     * Zero-permission Android Calendar Intent (Google Play Policy compliant — requires no READ/WRITE_CALENDAR).
     */
    fun buildCalendarInsertIntent(spec: UccCalendarEventSpec): Intent {
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, spec.beginTimeMs)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, spec.endTimeMs)
            putExtra(CalendarContract.Events.TITLE, spec.title)
            putExtra(CalendarContract.Events.DESCRIPTION, spec.description)
            putExtra(CalendarContract.Events.EVENT_LOCATION, spec.location)
            putExtra(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
            if (!spec.rrule.isNullOrBlank()) {
                putExtra(CalendarContract.Events.RRULE, spec.rrule)
            }
        }
    }

    fun buildIcsShareIntent(spec: UccCalendarEventSpec): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/calendar"
            putExtra(Intent.EXTRA_SUBJECT, spec.title)
            putExtra(Intent.EXTRA_TEXT, spec.icsContent)
        }
    }

    private fun buildIcsContent(
        uid: String,
        title: String,
        description: String,
        location: String,
        beginMs: Long,
        endMs: Long,
        rrule: String?,
        alarmLeadDays: Int,
    ): String {
        val dtFmt = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val escapedDesc = description
            .replace("\\", "\\\\")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
            .replace(",", "\\,")
            .replace(";", "\\;")
        val escapedTitle = title.replace(",", "\\,").replace(";", "\\;")
        return buildString {
            appendLine("BEGIN:VCALENDAR")
            appendLine("VERSION:2.0")
            appendLine("PRODID:-//Anika Inc//UCC Article 3 Maturity Scheduler//EN")
            appendLine("CALSCALE:GREGORIAN")
            appendLine("BEGIN:VEVENT")
            appendLine("UID:$uid")
            appendLine("DTSTAMP:${dtFmt.format(Date(System.currentTimeMillis()))}")
            appendLine("DTSTART:${dtFmt.format(Date(beginMs))}")
            appendLine("DTEND:${dtFmt.format(Date(endMs))}")
            if (!rrule.isNullOrBlank()) {
                appendLine("RRULE:$rrule")
            }
            appendLine("SUMMARY:$escapedTitle")
            appendLine("DESCRIPTION:$escapedDesc")
            appendLine("LOCATION:$location")
            appendLine("BEGIN:VALARM")
            appendLine("ACTION:DISPLAY")
            appendLine("DESCRIPTION:UCC Article 3 Maturity Notice")
            appendLine("TRIGGER:-P${alarmLeadDays.coerceIn(1, 90)}D")
            appendLine("END:VALARM")
            appendLine("END:VEVENT")
            appendLine("END:VCALENDAR")
        }
    }

    private fun startOfUtcDayMs(epochMs: Long): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun parseObligationKeyValues(csv: String): Map<String, String> {
        if (csv.isBlank()) return emptyMap()
        return csv.split(",").mapNotNull { part ->
            val idx = part.indexOf(':')
            if (idx <= 0) null else part.substring(0, idx).trim() to part.substring(idx + 1).trim()
        }.toMap()
    }
}
