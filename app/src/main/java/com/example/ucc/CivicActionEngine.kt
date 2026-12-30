package com.example.ucc

import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class CivicActionTab(val label: String, val tag: String) {
    FOIA_BUILDER("FOIA (5 USC 552)", "civic_tab_foia"),
    PETITION_BUILDER("1st Amend. Petition", "civic_tab_petition"),
    PUBLIC_COMMENT("Public Comment", "civic_tab_comment"),
    DIRECT_PORTALS("Direct Portals", "civic_tab_portals"),
}

enum class FoiaAgencyTarget(
    val label: String,
    val officeHeading: String,
    val portalUrl: String,
) {
    FED_BOARD(
        label = "Fed Board",
        officeHeading = "Freedom of Information Office\nBoard of Governors of the Federal Reserve System\n20th Street and Constitution Avenue NW, Washington, DC 20551",
        portalUrl = "https://www.federalreserve.gov/foia/request.htm",
    ),
    TREASURY(
        label = "U.S. Treasury",
        officeHeading = "FOIA/PA Request\nU.S. Department of the Treasury\nWashington, DC 20220",
        portalUrl = "https://home.treasury.gov/footer/freedom-of-information-act",
    ),
    CFPB(
        label = "CFPB",
        officeHeading = "Chief FOIA Officer\nConsumer Financial Protection Bureau\n1700 G Street NW, Washington, DC 20552",
        portalUrl = "https://www.consumerfinance.gov/foia-requests/",
    ),
    OCC(
        label = "OCC",
        officeHeading = "Disclosure Officer, Communications Division\nOffice of the Comptroller of the Currency\n400 7th Street SW, Washington, DC 20219",
        portalUrl = "https://www.occ.gov/about/contact-us/freedom-of-information-act/index-foia.html",
    ),
}

enum class PetitionTopic(
    val label: String,
    val statutoryAnchor: String,
    val requestedAction: String,
) {
    DUAL_MANDATE_OVERSIGHT(
        label = "Dual Mandate",
        statutoryAnchor = "12 U.S.C. § 225a (maximum employment, stable prices, moderate long-term interest rates)",
        requestedAction = "Request detailed committee questioning on inflation/employment trade-offs and accountability metrics at the next semi-annual 12 U.S.C. § 225b hearing.",
    ),
    EMERGENCY_LENDING_13_3(
        label = "§ 13(3) Lending",
        statutoryAnchor = "12 U.S.C. § 343 (Dodd-Frank restrictions on emergency lending and taxpayer protection)",
        requestedAction = "Request timely public disclosure and GAO review of collateral terms, borrower solvency standards, and broad-based eligibility for any emergency credit facility.",
    ),
    GAO_AUDIT_SCOPE(
        label = "Audit Scope",
        statutoryAnchor = "31 U.S.C. § 714 & 12 U.S.C. § 225b (GAO audit authority and public Audit repository)",
        requestedAction = "Evaluate statutory audit scope and reporting transparency to ensure citizens receive clear, timely oversight of Federal Reserve operations and financial statements.",
    ),
    NOTE_COLLATERAL_412(
        label = "Note Collateral",
        statutoryAnchor = "12 U.S.C. § 412 (100% eligible collateral requirement for Federal Reserve notes)",
        requestedAction = "Confirm public H.4.1 reporting clearly accounts for eligible collateral types, valuations, and statutory coverage ratios.",
    ),
    PAYMENT_SYSTEM_RULES(
        label = "Fedwire / FedNow",
        statutoryAnchor = "12 CFR Part 210 (Regulation J) & UCC Articles 4 / 4A",
        requestedAction = "Protect fair access, transparent finality rules, and consumer/small-business safeguards across Reserve Bank payment rails.",
    ),
}

enum class FederalRegisterDocFilter(
    val label: String,
    val typeParam: String?,
) {
    ALL("All Docs", null),
    PROPOSED_RULES("Open / Proposed", "PRORULE"),
    FINAL_RULES("Final Rules", "RULE"),
    NOTICES("Notices", "NOTICE"),
}

data class FoiaRequestInput(
    val agency: FoiaAgencyTarget = FoiaAgencyTarget.FED_BOARD,
    val requesterName: String = "",
    val requesterEmail: String = "",
    val filingDateIso: String = "2026-12-29",
    val dateRangeStart: String = "2025-01-01",
    val dateRangeEnd: String = "2026-12-29",
    val recordsDescription: String = "All public reports, finalized schedules, or policy correspondence regarding Section 13(3) facility disclosures or Regulation J updates.",
    val feeCapUsd: String = "25.00",
    val requestFeeWaiver: Boolean = true,
)

data class FoiaRequestPacket(
    val validDate: Boolean,
    val filingDateIso: String,
    val statutoryDue20BusinessDaysIso: String,
    val extendedDue30BusinessDaysIso: String,
    val letterText: String,
    val digestSha256: String,
)

data class PetitionLetterInput(
    val recipientOffice: String = "U.S. Senate Committee on Banking, Housing, and Urban Affairs / Constituent Senator",
    val constituentName: String = "",
    val constituentCityState: String = "",
    val constituentEmail: String = "",
    val dateIso: String = "2026-12-29",
    val topic: PetitionTopic = PetitionTopic.DUAL_MANDATE_OVERSIGHT,
    val personalStatement: String = "",
)

data class PetitionLetterPacket(
    val letterText: String,
    val digestSha256: String,
)

data class FederalRegisterDocument(
    val title: String,
    val docType: String,
    val publicationDate: String,
    val commentsCloseOn: String,
    val abstractText: String,
    val htmlUrl: String,
    val commentUrl: String,
    val docketIds: String,
)

data class FederalRegisterFetchResult(
    val success: Boolean,
    val requestUrl: String,
    val httpStatusCode: Int,
    val checkedAtUtc: String,
    val documents: List<FederalRegisterDocument> = emptyList(),
    val summary: String,
    val errorMessage: String? = null,
)

data class CivicEscalationPortal(
    val id: String,
    val name: String,
    val legalBasis: String,
    val description: String,
    val url: String,
)

object CivicActionEngine {

    const val LEGAL_BASIS_BANNER =
        "CONSTITUTIONAL & STATUTORY CITIZEN RIGHTS — Tools grounded in the First Amendment (Right to Petition), FOIA (5 U.S.C. § 552), APA Notice-and-Comment (5 U.S.C. § 553), and federal complaint/OIG statutes."

    private const val ISO_PATTERN = "yyyy-MM-dd"
    private const val FED_REG_BASE = "https://www.federalregister.gov/api/v1/documents.json"

    val directPortals: List<CivicEscalationPortal> = listOf(
        CivicEscalationPortal(
            id = "fed_foia",
            name = "Federal Reserve Board FOIA Portal",
            legalBasis = "5 U.S.C. § 552",
            description = "Submit official Freedom of Information Act requests directly to the Board of Governors (20-business-day statutory deadline).",
            url = "https://www.federalreserve.gov/foia/request.htm",
        ),
        CivicEscalationPortal(
            id = "fed_consumer_help",
            name = "Federal Reserve Consumer Help",
            legalBasis = "Bank Supervision / Consumer Compliance",
            description = "File formal complaints against Federal Reserve-supervised state member banks and get case tracking.",
            url = "https://www.federalreserveconsumerhelp.gov",
        ),
        CivicEscalationPortal(
            id = "cfpb_complaint",
            name = "CFPB Formal Complaint Portal",
            legalBasis = "12 U.S.C. § 5534",
            description = "Submit documented banking, credit, or payment complaints; agencies require company responses (typically within 15 days).",
            url = "https://www.consumerfinance.gov/complaint/",
        ),
        CivicEscalationPortal(
            id = "fed_oig_hotline",
            name = "Federal Reserve OIG Hotline",
            legalBasis = "Inspector General Act (5 U.S.C. Ch. 4)",
            description = "Report suspected fraud, waste, abuse, or misconduct involving Federal Reserve or CFPB programs and staff.",
            url = "https://oig.federalreserve.gov/hotline.htm",
        ),
        CivicEscalationPortal(
            id = "house_find_rep",
            name = "Find Your U.S. Representative",
            legalBasis = "U.S. Const. Amend. I (Petition)",
            description = "Look up your House member by ZIP code to send oversight petitions directly to your elected official.",
            url = "https://www.house.gov/representatives/find-your-representative",
        ),
        CivicEscalationPortal(
            id = "senate_contact",
            name = "Contact Your U.S. Senators",
            legalBasis = "U.S. Const. Amend. I & Art. II § 2",
            description = "Contact both U.S. Senators regarding legislation, oversight hearings, and Federal Reserve Board confirmations.",
            url = "https://www.senate.gov/senators/senators-contact.htm",
        ),
        CivicEscalationPortal(
            id = "regulations_gov",
            name = "Regulations.gov Public Dockets",
            legalBasis = "5 U.S.C. § 553 (APA Rulemaking)",
            description = "Read public comments and submit legally recorded comments on proposed federal banking regulations.",
            url = "https://www.regulations.gov",
        ),
    )

    fun buildFoiaPacket(input: FoiaRequestInput): FoiaRequestPacket {
        val baseCal = parseIsoDate(input.filingDateIso)
        val validDate = baseCal != null
        val due20 = baseCal?.let { addBusinessDays(it, 20) }?.let(::formatIsoDate) ?: "Invalid date"
        val due30 = baseCal?.let { addBusinessDays(it, 30) }?.let(::formatIsoDate) ?: "Invalid date"

        val requesterName = input.requesterName.trim().ifBlank { "[YOUR FULL NAME]" }
        val requesterEmail = input.requesterEmail.trim().ifBlank { "[YOUR EMAIL / MAILING ADDRESS]" }
        val feeCap = input.feeCapUsd.trim().ifBlank { "25.00" }
        val recordsDesc = input.recordsDescription.trim().ifBlank { "[DESCRIBE SPECIFIC PUBLIC RECORDS REQUESTED]" }

        val text = buildString {
            appendLine("Date: ${input.filingDateIso}")
            appendLine()
            appendLine(input.agency.officeHeading)
            appendLine()
            appendLine("RE: Freedom of Information Act Request (5 U.S.C. § 552)")
            appendLine()
            appendLine("Dear FOIA Officer:")
            appendLine()
            appendLine(
                "Pursuant to the Freedom of Information Act, 5 U.S.C. § 552, I hereby request copies of the following non-exempt agency records covering the period from ${input.dateRangeStart} through ${input.dateRangeEnd}:",
            )
            appendLine()
            appendLine(recordsDesc)
            appendLine()
            appendLine("Format & Delivery: Please provide responsive records in electronic format (PDF or structured CSV/text) via email to $requesterEmail.")
            appendLine()
            if (input.requestFeeWaiver) {
                appendLine(
                    "Fee Waiver Request (5 U.S.C. § 552(a)(4)(A)(iii)): I request a waiver of search and duplication fees because disclosure of the requested information is in the public interest, is likely to contribute significantly to public understanding of government operations or activities, and is not primarily in my commercial interest. If a waiver is denied, I agree to pay reasonable fees up to \$$feeCap and ask that you notify me before exceeding that amount.",
                )
            } else {
                appendLine("Fee Limit: I am willing to pay reasonable search and duplication fees up to \$$feeCap. Please contact me before incurring costs above this limit.")
            }
            appendLine()
            appendLine(
                "Statutory Response Window: Under 5 U.S.C. § 552(a)(6)(A)(i), please issue a determination within 20 business days of receipt (estimated target: $due20; maximum +10 business day extension for unusual circumstances under § 552(a)(6)(B)(i): $due30). If any portion is withheld, please cite each specific statutory exemption and release all reasonably segregable portions under § 552(b).",
            )
            appendLine()
            appendLine("Sincerely,")
            appendLine(requesterName)
            appendLine("Contact: $requesterEmail")
        }.trim()

        return FoiaRequestPacket(
            validDate = validDate,
            filingDateIso = input.filingDateIso,
            statutoryDue20BusinessDaysIso = due20,
            extendedDue30BusinessDaysIso = due30,
            letterText = text,
            digestSha256 = sha256Hex(text),
        )
    }

    fun buildPetitionPacket(input: PetitionLetterInput): PetitionLetterPacket {
        val name = input.constituentName.trim().ifBlank { "[YOUR FULL NAME]" }
        val cityState = input.constituentCityState.trim().ifBlank { "[CITY, STATE, ZIP]" }
        val email = input.constituentEmail.trim().ifBlank { "[YOUR EMAIL]" }
        val recipient = input.recipientOffice.trim().ifBlank { "Member of Congress" }
        val personal = input.personalStatement.trim()

        val text = buildString {
            appendLine("Date: ${input.dateIso}")
            appendLine("To: $recipient")
            appendLine("From: $name · $cityState")
            appendLine()
            appendLine("RE: Constituent Petition for Federal Reserve Oversight — ${input.topic.label}")
            appendLine()
            appendLine("Dear Representative / Senator:")
            appendLine()
            appendLine(
                "Exercising my right under the First Amendment to the United States Constitution to petition the Government for a redress of grievances, I am writing as a constituent to urge vigorous congressional oversight of the Federal Reserve System under Article I of the Constitution and federal law.",
            )
            appendLine()
            appendLine("Statutory Focus: ${input.topic.statutoryAnchor}")
            appendLine()
            appendLine("Requested Oversight Action: ${input.topic.requestedAction}")
            if (personal.isNotBlank()) {
                appendLine()
                appendLine("Additional Constituent Statement:")
                appendLine(personal)
            }
            appendLine()
            appendLine(
                "Please provide a written response outlining your office's position and any oversight hearings, inquiries, or legislation you support on this matter.",
            )
            appendLine()
            appendLine("Respectfully,")
            appendLine(name)
            appendLine("$cityState | $email")
        }.trim()

        return PetitionLetterPacket(
            letterText = text,
            digestSha256 = sha256Hex(text),
        )
    }

    fun buildFederalRegisterUrl(filter: FederalRegisterDocFilter, query: String): String {
        val params = mutableListOf(
            "conditions[agencies][]=federal-reserve-system",
            "per_page=8",
            "order=newest",
        )
        filter.typeParam?.let { params += "conditions[type][]=$it" }
        val trimmed = query.trim()
        if (trimmed.isNotBlank()) {
            params += "conditions[term]=${URLEncoder.encode(trimmed, "UTF-8")}"
        }
        return "$FED_REG_BASE?${params.joinToString("&")}"
    }

    suspend fun fetchFederalRegisterDocuments(
        filter: FederalRegisterDocFilter,
        query: String = "",
        transport: UccHttpTransport = OkHttpUccHttpTransport(),
    ): FederalRegisterFetchResult {
        val url = buildFederalRegisterUrl(filter, query)
        val timestamp = nowUtcIso()

        val response = try {
            transport.get(
                url = url,
                headers = mapOf("Accept" to "application/json"),
            )
        } catch (t: Throwable) {
            return FederalRegisterFetchResult(
                success = false,
                requestUrl = url,
                httpStatusCode = 0,
                checkedAtUtc = timestamp,
                summary = "Network error querying Federal Register API.",
                errorMessage = t.message ?: t::class.java.simpleName,
            )
        }

        if (response.statusCode !in 200..299) {
            return FederalRegisterFetchResult(
                success = false,
                requestUrl = url,
                httpStatusCode = response.statusCode,
                checkedAtUtc = timestamp,
                summary = "HTTP ${response.statusCode} from Federal Register API.",
                errorMessage = response.body.take(160).replace("\n", " ").ifBlank { "No body returned" },
            )
        }

        return try {
            val root = JSONObject(response.body)
            val arr = root.optJSONArray("results")
            val docs = if (arr == null) {
                emptyList()
            } else {
                (0 until arr.length()).mapNotNull { idx ->
                    val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val docketArr = obj.optJSONArray("docket_ids")
                    val dockets = if (docketArr == null) {
                        ""
                    } else {
                        (0 until docketArr.length()).mapNotNull { docketArr.optString(it).takeIf(String::isNotBlank) }.joinToString(", ")
                    }
                    FederalRegisterDocument(
                        title = obj.optString("title", "Untitled Document"),
                        docType = obj.optString("type", "Document"),
                        publicationDate = obj.optString("publication_date", ""),
                        commentsCloseOn = obj.optString("comments_close_on", "").takeUnless { it == "null" }.orEmpty(),
                        abstractText = obj.optString("abstract", "").takeUnless { it == "null" }.orEmpty(),
                        htmlUrl = obj.optString("html_url", ""),
                        commentUrl = obj.optString("comment_url", "").takeUnless { it == "null" }.orEmpty(),
                        docketIds = dockets,
                    )
                }
            }
            FederalRegisterFetchResult(
                success = true,
                requestUrl = url,
                httpStatusCode = response.statusCode,
                checkedAtUtc = timestamp,
                documents = docs,
                summary = "Live HTTP ${response.statusCode} · ${docs.size} Federal Reserve document(s) found.",
            )
        } catch (t: Throwable) {
            FederalRegisterFetchResult(
                success = false,
                requestUrl = url,
                httpStatusCode = response.statusCode,
                checkedAtUtc = timestamp,
                summary = "Parse error reading Federal Register JSON.",
                errorMessage = t.message ?: "Unexpected payload",
            )
        }
    }

    internal fun addBusinessDays(start: Calendar, businessDays: Int): Calendar {
        val cal = start.clone() as Calendar
        var added = 0
        while (added < businessDays) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            if (dow != Calendar.SATURDAY && dow != Calendar.SUNDAY) {
                added++
            }
        }
        return cal
    }

    private fun parseIsoDate(iso: String): Calendar? {
        val trimmed = iso.trim()
        if (!Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmed)) return null
        return runCatching {
            val sdf = SimpleDateFormat(ISO_PATTERN, Locale.US).apply { isLenient = false }
            val d = sdf.parse(trimmed) ?: return null
            Calendar.getInstance().apply { time = d }
        }.getOrNull()
    }

    private fun formatIsoDate(cal: Calendar): String = SimpleDateFormat(ISO_PATTERN, Locale.US).format(cal.time)

    private fun nowUtcIso(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }

    internal fun sha256Hex(text: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
